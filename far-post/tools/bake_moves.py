#!/usr/bin/env python3
"""Turns recorded movement into the game's poses. Usage: bake_moves.py <folder with humanoid3d_*.txt> <assets dir>

The recordings are the motion capture clips that come with DeepMimic (MIT) in pybullet_data/data/motions, PyPI package pybullet
(zlib licence). Each becomes a list of poses in the layout of core/.../Pose.java, 30 a second, with a flag for each foot that is on
the ground. Walking and running have their travel taken out and begin with the right foot coming down, so the game can mix them.
"""
import json, os, struct, sys, zlib
import numpy as np

SRC, OUT = sys.argv[1], sys.argv[2]
FPS = 30
OFF = {k: np.array(v) for k, v in dict(chest=(0, .236151, 0), neck=(0, .223894, 0), hip=(0, 0, .084887), knee=(0, -.421546, 0), ankle=(0, -.40987, 0), sh=(-.02405, .24350, .18311), elbow=(0, -.274788, 0), wrist=(0, -.258947, 0)).items()}
M = np.array([[0, 0, -1], [0, 1, 0], [1, 0, 0.]])   # recordings: x ahead, z to the right. Game: x to the left, z ahead.
N = 44
PX, PY, PZ, YAW, CYAW, HYAW, LH, RH, LF, RF, LFP, RFP, LTOE, RTOE, HROLL, EW, LE, RE, LK, RK = 0, 1, 2, 3, 6, 9, 11, 14, 17, 20, 23, 24, 25, 26, 34, 35, 36, 39, 42, 43
SHX, SHUP, ANKLE_UP, ARM = .172, .288, .027, .52 / .5337


def quat(q):
    w, x, y, z = np.array(q) / np.linalg.norm(q)
    return np.array([[1 - 2 * (y * y + z * z), 2 * (x * y - z * w), 2 * (x * z + y * w)], [2 * (x * y + z * w), 1 - 2 * (x * x + z * z), 2 * (y * z - x * w)], [2 * (x * z - y * w), 2 * (y * z + x * w), 1 - 2 * (x * x + y * y)]])


def rz(a): c, s = np.cos(a), np.sin(a); return np.array([[c, -s, 0], [s, c, 0], [0, 0, 1]])
def ry(a): c, s = np.cos(a), np.sin(a); return np.array([[c, 0, s], [0, 1, 0], [-s, 0, c]])
def angles(m): return np.arctan2(m[0, 2], m[2, 2]), np.arcsin(np.clip(-m[1, 2], -1, 1)), np.arctan2(m[1, 0], m[1, 1])


def body(f):
    """Joint places and the turn of each part, in the game's axes."""
    o, R = np.array(f[1:4]), quat(f[4:8]); C = R @ quat(f[8:12]); H = C @ quat(f[12:16]); J = {"hip": o}; T = {"hip": R, "chest": C, "head": H}; chest = o + R @ OFF["chest"]; i = 16
    for s, m in (("r", np.array((1, 1, 1))), ("l", np.array((1, 1, -1)))):
        a = R @ quat(f[i:i + 4]); h = o + R @ (OFF["hip"] * m); k = h + a @ OFF["knee"]; b = a @ rz(f[i + 4]); J[s + "ank"] = k + b @ OFF["ankle"]; J[s + "knee"], J[s + "hip"] = k, h; T[s + "foot"] = b @ quat(f[i + 5:i + 9]); i += 9
        a = C @ quat(f[i:i + 4]); h = chest + C @ (OFF["sh"] * m); k = h + a @ OFF["elbow"]; J[s + "wr"] = k + a @ rz(f[i + 4]) @ OFF["wrist"]; J[s + "elb"], J[s + "sh"] = k, h; i += 5
    return {k: M @ v for k, v in J.items()}, {k: M @ v @ M.T for k, v in T.items()}


def pose(f, root, heading):
    J, T = body(f); B = ry(heading).T; J = {k: B @ (v - root) for k, v in J.items()}; T = {k: B @ v for k, v in T.items()}; o = np.zeros(N)
    o[PX:PX + 3] = J["hip"] + (0, .03, 0); o[YAW:YAW + 3] = angles(T["hip"]); o[CYAW:CYAW + 3] = angles(T["hip"].T @ T["chest"]); y, p, r = angles(T["chest"].T @ T["head"]); o[HYAW], o[HYAW + 1], o[HROLL] = y, p, r; o[EW] = 1
    for s, h, a, fp, toe, e, kn, side in (("l", LH, LF, LFP, LTOE, LE, LK, 1), ("r", RH, RF, RFP, RTOE, RE, RK, -1)):
        o[h:h + 3] = T["chest"].T @ (J[s + "wr"] - J[s + "sh"]) * ARM
        o[a:a + 3] = J[s + "ank"] + (0, ANKLE_UP, 0)
        d = T[s + "foot"] @ (0, 0, 1); o[fp] = np.arcsin(np.clip(-d[1], -1, 1)); o[toe] = np.arctan2(d[0], d[2]) - o[YAW] * .5 if abs(d[1]) < .85 else 0
        w = J[s + "wr"] - J[s + "sh"]; w /= np.linalg.norm(w); q = J[s + "elb"] - J[s + "sh"]; q = q - w * (q @ w); q = T["chest"].T @ q; o[e:e + 3] = q / max(np.linalg.norm(q), .05)
        w = J[s + "ank"] - J[s + "hip"]; w /= np.linalg.norm(w); q = J[s + "knee"] - J[s + "hip"]; q = q - w * (q @ w); q = T["hip"].T @ q; q /= max(np.linalg.norm(q), .02)
        o[kn] = np.clip(q[0] / max(q[2], .25), -1.2, 1.2) - side * .12 - np.sin(o[toe]) * .8 if q[2] > 0 else 0
    return o


def clip(name, loop, still=False, cut=(0, None)):
    d = json.load(open(f"{SRC}/humanoid3d_{name}.txt")); F = d["Frames"][cut[0]:cut[1]]; T = np.cumsum([0] + [f[0] for f in F[:-1]]); end = T[-1]
    a, b = body(F[0])[0]["hip"], body(F[-1])[0]["hip"]; go = (b - a) * (1, 0, 1); P = []
    for f, t in zip(F, T):
        root = a * (1, 0, 1) + go * t / end if loop else (b if still else a) * (1, 0, 1); P.append(pose(f, root, 0))
    P = np.array(P); n = max(2, round(end * FPS)); g = np.linspace(0, end, n + 1)
    for c in (YAW, YAW + 1, YAW + 2, LTOE, RTOE): P[:, c] = np.unwrap(P[:, c])
    P = np.array([np.interp(g, T, P[:, c]) for c in range(N)]).T
    if loop:
        # The last pose is the first again; share out what is left between them, and look straight ahead on average.
        P = P[:-1] - np.linspace(0, 1, n + 1)[:-1, None] * (P[-1] - P[0]); P[:, PX] -= P[:, PX].mean(); P[:, YAW] -= P[:, YAW].mean(); P[:, HYAW + 1] -= (P[:, HYAW + 1] + P[:, YAW + 1] + P[:, CYAW + 1]).mean() - .06
        low = P[:, RF + 1] < P[:, RF + 1].min() + .035; down = max(range(len(P)), key=lambda i: low[i] * (1 + (not low[i - 1])) + low[i] * .1 * P[i, RF + 2]); P = np.roll(P, -down, 0)
    for c in (LF, RF): P[:, c + 1] = np.maximum(P[:, c + 1] - max(0, P[:, c + 1].min() - .085), .080)
    on = np.stack([(P[:, c + 1] < .115 + (.03 if name == "run" else 0)) for c in (LF, RF)], 1)
    speed = float(np.hypot(*go[[0, 2]]) / end) if loop else 0
    print(name, len(P), "poses", round(end, 2), "s", round(speed, 2), "m/s", "feet down", on.mean(0).round(2)); return name, speed, P, on


clips = [clip("walk", True), clip("run", True), clip("jump", False), clip("getup_facedown", False, True)]
out = struct.pack("<i", len(clips))
for name, speed, P, on in clips:
    q = np.clip(np.round(P * 4000), -32767, 32767).astype("<i2")
    out += struct.pack("<if", len(P), speed) + q.tobytes() + on.astype("u1").tobytes()
open(os.path.join(OUT, "moves.dat"), "wb").write(struct.pack("<i", len(out)) + zlib.compress(out, 9))
print(os.path.getsize(os.path.join(OUT, "moves.dat")), "bytes")
