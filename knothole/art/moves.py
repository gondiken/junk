"""Turns recorded human movement into the figures' poses. Usage: moves.py <cmu-mocap/data> assets/moves.bin

The recordings are from the Carnegie Mellon University motion capture database (mocap.cs.cmu.edu, free for any use), in Bruce
Hahne's BVH edition as kept at github.com/una-dinosauria/cmu-mocap. Every clip becomes poses in the layout of
core/src/knot/gfx/Pose.java, in units of the figure's height, with left at +x and z ahead. The golfers' club follows the left hand.
"""
import struct, sys, zlib
import numpy as np

SRC, OUT = sys.argv[1], sys.argv[2]
S, ARM = .39 / 17.9, .298 / 8.34
BALL = np.array((0, .02, .36))          # where the ball lies from the golfer's feet


def rot(ax, d):
    a = np.radians(d); c, s = np.cos(a), np.sin(a); o = np.zeros(a.shape + (3, 3)); i, j = (ax + 1) % 3, (ax + 2) % 3
    o[..., ax, ax] = 1; o[..., i, i] = c; o[..., j, j] = c; o[..., i, j] = -s; o[..., j, i] = s
    return o


def load(name):
    L = open(f"{SRC}/{int(name[:-3]):03d}/{name}.bvh").read().split("\n"); names, par, off, ch, st, k = [], [], [], [], [], 0
    while not L[k].startswith("MOTION"):
        t = L[k].split(); k += 1
        if not t: continue
        if t[0] in ("ROOT", "JOINT", "End"): names.append(t[1] if t[0] != "End" else names[-1] + "End"); par.append(st[-1] if st else -1); off.append(None); ch.append(0); cur = len(names) - 1
        elif t[0] == "{": st.append(cur)
        elif t[0] == "}": st.pop()
        elif t[0] == "OFFSET": off[cur] = [float(q) for q in t[1:4]]
        elif t[0] == "CHANNELS": ch[cur] = int(t[1])
    n = int(L[k + 1].split()[1]); D = np.array([[float(q) for q in x.split()] for x in L[k + 3:k + 3 + n]])[1:]; P, R, c = {}, {}, 0
    for i, nm in enumerate(names):
        if ch[i] == 6: P[nm] = D[:, :3]; e = D[:, 3:6]; c = 6; R[nm] = rot(2, e[:, 0]) @ rot(1, e[:, 1]) @ rot(0, e[:, 2]); continue
        up = names[par[i]]; P[nm] = P[up] + R[up] @ np.array(off[i]); R[nm] = R[up]
        if ch[i] == 3: e = D[:, c:c + 3]; c += 3; R[nm] = R[up] @ rot(2, e[:, 0]) @ rot(1, e[:, 1]) @ rot(0, e[:, 2])
    return P, R


def quat(m):
    """Rows of w x y z, never jumping to the other sign."""
    w = np.sqrt(np.maximum(0, 1 + m[:, 0, 0] + m[:, 1, 1] + m[:, 2, 2])) / 2; x = np.sqrt(np.maximum(0, 1 + m[:, 0, 0] - m[:, 1, 1] - m[:, 2, 2])) / 2
    y = np.sqrt(np.maximum(0, 1 - m[:, 0, 0] + m[:, 1, 1] - m[:, 2, 2])) / 2; z = np.sqrt(np.maximum(0, 1 - m[:, 0, 0] - m[:, 1, 1] + m[:, 2, 2])) / 2
    q = np.stack([w, np.copysign(x, m[:, 2, 1] - m[:, 1, 2]), np.copysign(y, m[:, 0, 2] - m[:, 2, 0]), np.copysign(z, m[:, 1, 0] - m[:, 0, 1])], 1); q /= np.linalg.norm(q, axis=1)[:, None]
    for i in range(1, len(q)):
        if q[i] @ q[i - 1] < 0: q[i] *= -1
    return q


def unit(v): return v / (np.linalg.norm(v, axis=-1, keepdims=True) + 1e-9)


def plant(f, t, walking):
    """Puts a foot properly on the ground: no rolling over the edge, soles flat unless the heel is clearly lifted, never below it."""
    ahead = t[:, :, 2]; yaw = np.unwrap(np.arctan2(ahead[:, 0], ahead[:, 2])); down = -np.arcsin(np.clip(ahead[:, 1], -1, 1))
    if not walking: down = down * np.clip((f[:, 1] - .060) / .025, 0, 1)
    turn = rot(1, np.degrees(yaw)) @ rot(0, np.degrees(down)); f = f.copy()
    low = np.min([f[:, 1] + (turn @ np.array(v))[:, 1] for v in ((0, -.052, .10), (0, -.052, -.035))], 0); f[:, 1] -= np.minimum(low, .012)
    return f, turn


def bake(name, a, b, step, ahead, origin, club=None, loop=False):
    """Frames a to b, every step-th, turned so that ahead is z and origin (on the ground) is the middle."""
    P, R = load(name); ahead = unit(ahead * np.array((1, 0, 1.))); side = np.cross((0, 1, 0), ahead); B = np.stack([side, (0, 1, 0), ahead]); k = np.arange(a, b, step)
    if loop:
        go = (P["Hips"][b] - P["Hips"][a]) * (1, 0, 1); shift = np.outer((k - a) / (b - a), go) + P["Hips"][a] * (1, 0, 1)
    else: shift = origin * np.array((1, 0, 1.))
    J = {n: (v[k] - shift) @ B.T for n, v in P.items()}; T = {n: B @ v[k] for n, v in R.items()}
    low = min(np.percentile(J["LeftFoot"][:, 1], 5), np.percentile(J["RightFoot"][:, 1], 5)); o = [J["Hips"] * S * (1, 1, 1)]
    o[0][:, 1] += .052 - low * S
    o += [quat(T["Hips"]), quat(T["Spine1"]), quat(T["Head"])]
    C = np.swapaxes(T["Spine1"], 1, 2); H = np.swapaxes(T["Hips"], 1, 2); mul = lambda m, v: np.einsum("nij,nj->ni", m, v)
    for s in ("Left", "Right"): o.append(mul(C, J[s + "Hand"] - J[s + "Arm"]) * ARM)
    for s in ("Left", "Right"):
        w = unit(J[s + "Hand"] - J[s + "Arm"]); e = J[s + "ForeArm"] - J[s + "Arm"]; e = e - w * (e * w).sum(1)[:, None]; o.append(mul(C, unit(e + mul(T["Spine1"], np.tile((0, -.3, -.6), (len(k), 1))))))
    feet = []
    for s in ("Left", "Right"): f = J[s + "Foot"] * S; f[:, 1] += .052 - low * S; f, q = plant(f, T[s + "Foot"], loop); o.append(f); feet.append(quat(q))
    o += feet
    for s in ("Left", "Right"):
        w = unit(J[s + "Foot"] - J[s + "UpLeg"]); e = J[s + "Leg"] - J[s + "UpLeg"]; e = e - w * (e * w).sum(1)[:, None]; o.append(mul(H, unit(e + mul(T["Hips"], np.tile((0, 0, .8), (len(k), 1))))))
    c = np.tile((0, -1., 0), (len(k), 1))
    if club is not None:
        at = club - a; i = int(round(at / step)); h = (J["LeftHand"][i] + J["RightHand"][i]) / 2 * S; h[1] += .052 - low * S; loc = T["LeftHand"][i].T @ unit(BALL - h); c = np.einsum("nij,j->ni", T["LeftHand"], loc)
    o.append(c); v = np.concatenate(o, 1)
    if loop: v = v - np.linspace(0, 1, len(k) + 1)[:-1, None] * ((v[-1] + (v[-1] - v[-2])) - v[0])
    speed = float(np.linalg.norm(go) * S / ((b - a) / 120)) if loop else 0
    return v, 120 / step, speed


def golf(name, lead, tail):
    """A swing from standing still at the ball to the end: also which frames are the top and the strike."""
    P, R = load(name); h = (P["LeftHand"] + P["RightHand"]) / 2; v = np.r_[0, np.linalg.norm(np.diff(h, axis=0), axis=1) * 120]; hit = v.argmax(); top = hit - 60 + h[hit - 60:hit, 1].argmax(); a = top - 60
    while a > 6 and v[a - 6:a + 1].max() > 1.6: a -= 1
    f = lambda q: (P["LeftFoot"][q] + P["RightFoot"][q]) / 2
    t = unit((P["LeftFoot"][a] - P["RightFoot"][a]) * (1, 0, 1)); hit = top + 20 + np.argmin(np.abs((h[top + 20:top + 75] - f(a)) @ t - (h[a] - f(a)) @ t)); ahead = np.cross(t, (0, 1, 0)); end = min(len(h) - 1, hit + tail)
    m, fps, _ = bake(name, a - lead, end, 2, ahead, f(a), a); i = lambda q: int(round((q - a + lead) / 2))
    return m, fps, 0, (i(a), i(top), i(hit), 0)


def putt(name):
    P, R = load(name); h = (P["LeftHand"] + P["RightHand"]) / 2; v = np.r_[0, np.linalg.norm(np.diff(h, axis=0), axis=1) * 120]; hit = v.argmax(); a = max(10, hit - 150)
    t = unit((P["LeftFoot"][a] - P["RightFoot"][a]) * (1, 0, 1)); return bake(name, a, a + 90, 4, np.cross(t, (0, 1, 0)), (P["LeftFoot"][a] + P["RightFoot"][a]) / 2, a) + ((0, 0, 0, 0),)


def walk(name, a, b):
    P, _ = load(name); go = P["Hips"][b] - P["Hips"][a]
    # One full stride, from a left heel to the next.
    d = (P["LeftFoot"] - P["RightFoot"]) @ unit(go * (1, 0, 1)); i = a + np.argmax(d[a:a + 130]); j = i + 80 + np.argmax(d[i + 80:i + 180]); return bake(name, i, j, 4, P["Hips"][j] - P["Hips"][i], None, None, True) + ((0, 0, 0, 0),)


def act(name, a, b, step=4):
    P, R = load(name); b = min(b, len(P["Hips"]) - 1); f = R["Hips"][a][:, 2]; return bake(name, a, b, step, f, (P["LeftFoot"][a] + P["RightFoot"][a]) / 2) + ((0, 0, 0, 0),)


if __name__ == "__main__":
    import json, os
    CLIPS = [golf("64_10", 0, 170), putt("64_11"), walk("69_01", 40, 300)] + [act(*q) for q in json.load(open(os.path.join(os.path.dirname(os.path.abspath(__file__)), "acts.json")))]
    raw = struct.pack("<i", len(CLIPS))
    for m, fps, speed, marks in CLIPS:
        print(len(m), "poses", round(len(m) / fps, 2), "s", round(speed, 3), marks); raw += struct.pack("<iff4i", len(m), fps, speed, *marks) + np.round(np.clip(m, -3.2, 3.2) * 10000).astype("<i2").tobytes()
    open(OUT, "wb").write(struct.pack("<i", len(raw)) + zlib.compress(raw, 9))
