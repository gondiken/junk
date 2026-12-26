#!/usr/bin/env python3
"""Turns recorded movement into the game's poses. Usage: bake_moves.py <folder with humanoid3d_*.txt> <assets dir> <folder of cmu-mocap>

Free kicks, waiting, joy and frustration are from the Carnegie Mellon motion capture database (mocap.cs.cmu.edu, free for any use), in
Bruce Hahne's bvh form: data/NNN/NNN_MM.bvh in github.com/una-dinosauria/cmu-mocap.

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


# ------------------------------------------------------------------ Carnegie Mellon

IDLE, SET, CHEER, SULK, KICK = range(4, 9)
# kind, recording, from, to in seconds; for a kick, about when the ball is struck
TAKES = [
    (IDLE, '137_41', 6, 18), (IDLE, '113_21', 0, 11), (IDLE, '111_28', 2, 15), (IDLE, '137_28', 13, 25), (IDLE, '40_10', 13, 26), (IDLE, '40_11', 15, 26), (IDLE, '137_19', 11, 22), (IDLE, '40_10', 30, 42),
    (SET, '140_06', 1, 11), (SET, '140_07', 0, 10),
    (CHEER, '79_69', .6, 5.9), (CHEER, '13_14', 9.4, 14.4), (CHEER, '14_17', 2.6, 8.8), (CHEER, '33_02', 4.9, 7.0), (CHEER, '80_43', .8, 7.0), (CHEER, '34_02', 0, 5.6), (CHEER, '142_09', 1.7, 3.6), (CHEER, '143_36', .6, 5.0),
    (SULK, '79_71', .8, 8), (SULK, '79_74', .8, 7), (SULK, '142_15', 9, 16),
    (KICK, '10_05', 2.5, 0), (KICK, '10_06', 3.4, 0), (KICK, '11_01', 3.4, 0)]
UNIT, LEG, BESIDE = .0564444, .835, (0, -.11)      # bvh units to metres; the figure's leg; the kicking ankle from the ball at contact


def turn(ax, d):
    a = np.radians(d); c, s = np.cos(a), np.sin(a); o = np.zeros(a.shape + (3, 3)); i, j = (ax + 1) % 3, (ax + 2) % 3
    o[..., ax, ax] = 1; o[..., i, i] = c; o[..., j, j] = c; o[..., i, j] = -s; o[..., j, i] = s
    return o


def bvh(name):
    """Places in metres and turns of every joint, y up, left at +x when facing +z; and the seconds a frame takes."""
    L = open(f"{sys.argv[3]}/data/{int(name.split('_')[0]):03d}/{name}.bvh").read().split('\n'); names, par, off, ch, st, k = [], [], [], [], [], 0
    while not L[k].startswith('MOTION'):
        t = L[k].split(); k += 1
        if not t: continue
        if t[0] in ('ROOT', 'JOINT', 'End'): names.append(t[1] if t[0] != 'End' else names[-1] + 'End'); par.append(st[-1] if st else -1); off.append(None); ch.append(0); cur = len(names) - 1
        elif t[0] == '{': st.append(cur)
        elif t[0] == '}': st.pop()
        elif t[0] == 'OFFSET': off[cur] = [float(q) * UNIT for q in t[1:4]]
        elif t[0] == 'CHANNELS': ch[cur] = int(t[1])
    n = int(L[k + 1].split()[1]); ft = float(L[k + 2].split()[2]); m = np.array([np.array(x.split(), float) for x in L[k + 3:k + 3 + n]])[1:]
    P, R, c = {}, {}, 0
    for i, nm in enumerate(names):
        if ch[i] == 6: P[nm] = m[:, :3] * UNIT; e = m[:, 3:6]; c = 6; R[nm] = turn(2, e[:, 0]) @ turn(1, e[:, 1]) @ turn(0, e[:, 2]); continue
        u = names[par[i]]; P[nm] = P[u] + R[u] @ np.array(off[i]); R[nm] = R[u]
        if ch[i] == 3: e = m[:, c:c + 3]; c += 3; R[nm] = R[u] @ turn(2, e[:, 0]) @ turn(1, e[:, 1]) @ turn(0, e[:, 2])
    return P, R, ft


unit = lambda v: v / np.maximum(1e-6, np.linalg.norm(v, axis=-1, keepdims=True))


def soft(v, n):
    """Evens out the shake of the markers."""
    k = np.hanning(2 * n + 3)[1:-1]; k /= k.sum(); p = np.concatenate([np.repeat(v[:1], n, 0), v, np.repeat(v[-1:], n, 0)])
    return np.stack([np.convolve(p[:, c], k, 'valid') for c in range(v.shape[1])], 1)


def take(kind, name, a, b):
    P, R, ft = bvh(name); ln = lambda x, y: np.linalg.norm(P[x][0] - P[y][0])
    size = LEG / (ln('RightLeg', 'RightUpLeg') + ln('RightFoot', 'RightLeg')); arm = .52 / (ln('RightForeArm', 'RightArm') + ln('RightHand', 'RightForeArm')); P = {k: v * size for k, v in P.items()}; arm /= size
    hips = (P['RightUpLeg'] + P['LeftUpLeg']) / 2; hit = 0
    if kind == KICK:
        # The boot meets the ball when it is quickest.
        v = np.gradient(P['RightToeBase'], ft, axis=0); i0 = int((a - .5) / ft); at = i0 + int(np.argmax(np.linalg.norm(v, axis=1)[i0:int((a + .5) / ft)])); d = v[at - 2:at + 3].mean(0); face = np.arctan2(d[0], d[2]); a, b = 0, min(at * ft + 1.0, (len(hips) - 2) * ft)
        go = np.concatenate([[0], np.cumsum(np.linalg.norm(np.diff(soft(hips, 9)[:, [0, 2]], axis=0), axis=1))]); a = max(0, np.argmax(go > go[at] - 2.7) * ft); hit = round((at * ft - a) * FPS); a = at * ft - hit / FPS
    n = int((b - a) * FPS); t = np.clip((a + np.arange(n) / FPS) / ft, 0, len(hips) - 1).round().astype(int)
    if kind != KICK: f = R['Hips'][t if kind in (IDLE, SET) else t[:6]] @ np.array([0, 0, 1.]); face = np.arctan2(f[:, 0].mean(), f[:, 2].mean())
    low = {s: np.percentile(P[s + 'Foot'][:, 1], 8) for s in ('Right', 'Left')}; floor = np.mean(list(low.values()))
    origin = (hips[t].mean(0) if kind in (IDLE, SET) else hips[t[0]]) * (1, 0, 1); B = ry(face)
    if kind == KICK: origin = P['RightFoot'][at] * (1, 0, 1) - B @ (BESIDE[0], 0, BESIDE[1])
    place = lambda j: (P[j][t] - origin) @ B; spin = lambda j: B.T @ R[j][t]; o = np.zeros((n, N)); hip, che, hea = spin('Hips'), spin('Spine1'), spin('Head')
    o[:, PX:PX + 3] = (hips[t] - origin) @ B + hip @ np.array([0, .04, 0]); o[:, PY] += ANKLE - floor
    for i in range(n):
        o[i, YAW:YAW + 3] = angles(hip[i]); o[i, CYAW:CYAW + 3] = angles(hip[i].T @ che[i]); y, p, r = angles(che[i].T @ hea[i]); o[i, HYAW], o[i, HYAW + 1], o[i, HROLL] = y, p, r
    for c in (YAW, CYAW, HYAW): o[:, c] = np.unwrap(o[:, c])
    # The head band sat askew on some.
    o[:, HROLL] -= np.median(o[:, HROLL]); o[:, HYAW + 1] -= (np.median(o[:, HYAW + 1]) - .06) * .7
    if kind in (IDLE, SET): o[:, HYAW] -= np.median(o[:, HYAW])
    # People hold their heads level however the body leans; the big heads here make any tilt look bigger.
    o[:, HROLL] -= (.7 if kind in (IDLE, SET) else .35) * (o[:, YAW + 2] + o[:, CYAW + 2] + o[:, HROLL])
    o[:, EW] = 1; on = []
    for s, h, f, fp, toe, e, kn, side in (('Left', LH, LF, LFP, LTOE, LE, LK, 1), ('Right', RH, RF, RFP, RTOE, RE, RK, -1)):
        w = place(s + 'Hand') - place(s + 'Arm'); o[:, h:h + 3] = np.einsum('nji,nj->ni', che, w) * arm
        q = place(s + 'ForeArm') - place(s + 'Arm'); w = unit(w); q = q - w * (q * w).sum(1, keepdims=True)
        # A straight arm says little about its elbow: then it is where it hangs when somebody stands.
        q = np.einsum('nji,nj->ni', che, q); much = np.clip((np.linalg.norm(q, axis=1, keepdims=True) - .02) / .05, 0, 1); o[:, e:e + 3] = soft(unit(q) * much + unit(np.array([[side * .35, -.4, -.8]])) * (1 - much), 2)
        ank, to = place(s + 'Foot'), place(s + 'ToeBase'); d = to - ank; flat = np.hypot(d[:, 0], d[:, 2]); A, T = P[s + 'Foot'], P[s + 'ToeBase']; dd = T - A
        rest = np.median(np.arctan2(-dd[:, 1], np.hypot(dd[:, 0], dd[:, 2]))[A[:, 1] < low[s] + .02]); up = np.maximum(0, A[t, 1] - low[s]); tl = np.percentile(T[:, 1], 8)
        o[:, fp] = np.arctan2(-d[:, 1], flat) - rest; yaw = np.unwrap(np.arctan2(d[:, 0], d[:, 2])); o[:, toe] = yaw - o[:, YAW] * .5
        o[:, toe] -= round(o[0, toe] / (2 * np.pi)) * 2 * np.pi
        # On the ground the ball of the foot stays where it is.
        tv = np.linalg.norm(np.gradient(to[:, [0, 2]], 1 / FPS, axis=0), axis=1); g = (tv < .35) & (T[t, 1] < tl + .035); shift = np.full((n, 2), np.nan); i = 0
        while i < n:
            if not g[i]: i += 1; continue
            j = i
            while j < n and g[j]: j += 1
            if j - i > 3: shift[i:j] = to[i:j][:, [0, 2]].mean(0) - to[i:j][:, [0, 2]]; up[i:j] = np.where(up[i:j] < .02, 0, up[i:j])
            i = j
        ok = ~np.isnan(shift[:, 0]); x = np.arange(n); shift = np.stack([np.interp(x, x[ok], shift[ok, c]) for c in (0, 1)], 1) if ok.any() else np.zeros((n, 2))
        o[:, f] = ank[:, 0] + shift[:, 0]; o[:, f + 1] = ANKLE + up; o[:, f + 2] = ank[:, 2] + shift[:, 1]; on.append(g)
        k = place(s + 'Leg') - place(s + 'UpLeg'); w = unit(ank - place(s + 'UpLeg')); q = k - w * (k * w).sum(1, keepdims=True); q = np.einsum('nji,nj->ni', hip, q); q = unit(q)
        o[:, kn] = np.where(q[:, 2] > 0, np.clip(q[:, 0] / np.maximum(q[:, 2], .25), -1.2, 1.2) - side * .12 - np.sin(o[:, toe]) * .8, 0) * np.clip((np.linalg.norm(k - w * (k * w).sum(1, keepdims=True), axis=1) - .015) / .05, 0, 1)
    o = soft(o, 1); on = np.stack(on, 1)
    if kind in (IDLE, SET):
        # The end runs into the beginning.
        m = FPS; e = np.arange(m)[:, None] / m; e = e * e * (3 - 2 * e); o[:m] = o[:m] * e + o[n - m:] * (1 - e); o = o[:-m]; on = on[:-m]
    print(kind, name, len(o), 'poses, hit', hit, 'hips %.2f..%.2f' % (o[:, PY].min(), o[:, PY].max()), 'travel', np.round(o[-1, [PX, PZ]] - o[0, [PX, PZ]], 2), 'yaw %.1f..%.1f' % (o[:, YAW].min(), o[:, YAW].max()), 'heel %.2f' % o[:, [LFP, RFP]].max())
    return kind, hit, o, on


ANKLE = .085
clips = [clip("walk", True), clip("run", True), clip("jump", False), clip("getup_facedown", False, True)]
clips = [(i, speed, 0, P, on) for i, (_, speed, P, on) in enumerate(clips)] + [(k, 0, h, P, on) for k, h, P, on in (take(*t) for t in TAKES)]
out = struct.pack("<i", len(clips))
for kind, speed, hit, P, on in clips:
    q = np.clip(np.round(P * 4000), -32767, 32767).astype("<i2")
    out += struct.pack("<iifi", kind, len(P), speed, hit) + q.tobytes() + on.astype("u1").tobytes()
open(os.path.join(OUT, "moves.dat"), "wb").write(struct.pack("<i", len(out)) + zlib.compress(out, 9))
print(os.path.getsize(os.path.join(OUT, "moves.dat")), "bytes")
