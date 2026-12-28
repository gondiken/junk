"""How long real players near goal keep the ball before they play it on, and how near the nearest defender stays to each of the
others. far.desktop.Defence sets this game beside these numbers.

    python3 -I art/play/touches.py <data folder of github.com/metrica-sports/sample-data>
"""
import csv
import os
import sys

import numpy as np

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import matches

GOAL = matches.FIELD[0] / 2


def main(root):
    waits, marks = [], []
    for game in (1, 2):
        half, home, ball, _ = matches.track(root, game, "Home")
        _, away, _, _ = matches.track(root, game, "Away")
        with open("%s/Sample_Game_%d/Sample_Game_%d_RawEventsData.csv" % (root, game, game)) as f:
            events = list(csv.reader(f))[1:]
        # Which way the home side plays in each half; everything is turned round so that the attack goes towards +x.
        way = {h: np.sign(np.nanmean(away[half == h][:200, :, 0]) - np.nanmean(home[half == h][:200, :, 0])) for h in (1, 2)}
        for e, n in zip(events, events[1:]):
            start, end = int(e[4]), int(e[6] or e[4])
            w = way[int(e[3])] * (1 if e[0] == "Home" else -1)
            us, them = (home, away) if e[0] == "Home" else (away, home)
            at = min(len(ball), end) - 1
            b = ball[at] * w
            if e[1] == "PASS" and n[0] == e[0] and n[8] == e[9]:
                o = them[at] * w
                waits.append((np.hypot(GOAL - b[0], b[1]), np.nanmin(np.hypot(*(o - b).T)), (int(n[4]) - end) / matches.HZ))
            if e[1] not in ("PASS", "SHOT"):
                continue
            for i in range(start - 1, at, 5):
                b, a, o = ball[i] * w, us[i] * w, them[i] * w
                if not np.hypot(GOAL - b[0], b[1]) < 20:
                    continue
                for m in a[(np.hypot(GOAL - a[:, 0], a[:, 1]) < 20) & (np.hypot(*(a - b).T) > 4)]:
                    marks.append(np.nanmin(np.hypot(*(o - m).T)))
    waits = np.array(waits)
    for near, far in ((0, 18), (18, 30)):
        for lo, hi in ((0, 2), (2, 4), (4, 99)):
            t = waits[(waits[:, 0] >= near) & (waits[:, 0] < far) & (waits[:, 1] >= lo) & (waits[:, 1] < hi), 2]
            print("%d to %d m from goal, rival %d to %d m away: %d, played on within 0.4 s %.0f%%" % (near, far, lo, hi, len(t), 100 * np.mean(t < 0.4)))
    print("nearest rival to each of the others in front of goal: " + matches.spread(np.array(marks)))


main(sys.argv[1])
