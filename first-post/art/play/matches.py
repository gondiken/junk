"""How real attacks look, in numbers: where forwards stand against the offside line, how long anybody stays beyond it, and how
high defenders keep their line. far.desktop.Teams prints the same numbers for this game's moves.

    python3 -I art/play/matches.py <data folder of github.com/metrica-sports/sample-data>

Two anonymised matches, 25 positions a second for all 22 players and the ball. Nothing of the data is kept in this project.
"""
import csv
import sys

import numpy as np

FIELD = np.array([105.0, 68.0])
HZ = 25


def track(root, game, side):
    path = "%s/Sample_Game_%d/Sample_Game_%d_RawTrackingData_%s_Team.csv" % (root, game, game, side)
    with open(path) as f:
        head = [f.readline() for _ in range(3)][2].strip().split(",")
    names = [n for n in head[3:] if n and n != "Ball"]
    a = np.genfromtxt(path, delimiter=",", skip_header=3)
    n = len(names)
    men = (a[:, 3:3 + 2 * n].reshape(len(a), n, 2) - 0.5) * FIELD
    return a[:, 0], men, (a[:, 3 + 2 * n:5 + 2 * n] - 0.5) * FIELD, names


def events(root, game):
    with open("%s/Sample_Game_%d/Sample_Game_%d_RawEventsData.csv" % (root, game, game)) as f:
        return [(e[0], e[1], int(e[4]), int(e[6] or e[4]), e[9]) for e in list(csv.reader(f))[1:]]


def spread(x, points=(10, 50, 90)):
    return "  ".join("%d%% %.1f" % (p, v) for p, v in zip(points, np.nanpercentile(x, points)))


def main(root):
    lead, stays, lines, press, near, sent, beyond, frames = [], [], [], [], [], [], 0, 0
    for game in (1, 2):
        half, home, ball, hn = track(root, game, "Home")
        _, away, _, an = track(root, game, "Away")
        ev = events(root, game)
        owner = np.zeros(len(half), int)
        for i, e in enumerate(ev):
            end = ev[i + 1][2] if i + 1 < len(ev) else len(half)
            if e[1] in ("PASS", "SHOT", "RECOVERY", "SET PIECE") and end - e[2] < 12 * HZ:
                owner[e[2] - 1:end - 1] = 1 if e[0] == "Home" else 2
        for team, us, them, names in ((1, home, away, hn), (2, away, home, an)):
            for h in (1, 2):
                f = half == h
                first = np.where(f)[0][0]
                x, d, b = us[f], them[f], ball[f]
                # Turned round so that the attack always goes towards +x, where the goal line is at 52.5.
                way = np.sign(np.nanmean(d[:200, :, 0]) - np.nanmean(x[:200, :, 0]))
                x, d, b = x * way, d * way, b * way
                last = np.sort(np.where(np.isnan(d[:, :, 0]), -99, d[:, :, 0]), 1)[:, -2]
                off = np.maximum(np.maximum(last, b[:, 0]), 0)
                on = (owner[f] == team) & (b[:, 0] > 0)
                ahead = np.where(np.isnan(x[:, :, 0]), -99, x[:, :, 0]) - off[:, None]
                lead.append(ahead.max(1)[on])
                lines.append(np.c_[52.5 - b[on, 0], 52.5 - last[on]])
                out = (ahead > 0.3) & on[:, None]
                beyond += out.any(1).sum()
                frames += on.sum()
                for p in range(x.shape[1]):
                    e = np.diff(np.r_[0, out[:, p].astype(int), 0])
                    stays += list((np.where(e == -1)[0] - np.where(e == 1)[0]) / HZ)
                s = slice(None, None, HZ)
                to_ball = np.linalg.norm(d[s] - b[s, None], axis=2)
                press += list(np.nanmin(np.where(np.isnan(to_ball), 99, to_ball), 1)[on[s] & (b[s, 0] > 17)])
                apart = np.linalg.norm(x[s, :, None] - d[s, None], axis=3)
                apart = np.where(np.isnan(apart), 99, apart).min(2)
                near += list(apart[on[s, None] & (x[s, :, 0] > 25)])
                for side, kind, a, z, to in ev:
                    i, j = a - 1 - first, z - 1 - first
                    if side != ("Home" if team == 1 else "Away") or kind != "PASS" or to not in names:
                        continue
                    if i < 13 or j >= len(x) - 1 or not b[i, 0] >= 0:
                        continue
                    c = names.index(to)
                    if x[j, c, 0] - off[i] > 1:
                        sent.append((off[i] - x[i, c, 0], np.linalg.norm(x[i + 3, c] - x[i - 9, c]) * HZ / 12))
    print("minutes of attack in the other half: %.0f" % (frames / HZ / 60))
    print("foremost to the line, + is beyond:  ", spread(np.concatenate(lead)))
    print("somebody beyond it:                  %.1f%% of the time" % (100 * beyond / frames))
    print("how long they stay there, seconds:  ", spread(stays))
    sent = np.array(sent)
    print("sent in behind, metres to the line: ", spread(sent[:, 0]))
    print("sent in behind, speed at the kick:  ", spread(sent[:, 1]))
    lines = np.concatenate(lines)
    for lo, hi in ((0, 12), (12, 20), (20, 30), (30, 40), (40, 53)):
        w = (lines[:, 0] >= lo) & (lines[:, 0] < hi)
        print("ball %d to %d m out, their line at:  " % (lo, hi), spread(lines[w, 1]))
    print("nearest rival to the ball:          ", spread(press))
    print("nearest rival to each near goal:    ", spread(near))


if __name__ == "__main__":
    main(sys.argv[1])
