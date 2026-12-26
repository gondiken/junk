#!/usr/bin/env python3
"""Turns recordings of people into assets/moves.bin. Usage: moves.py <checkout of github.com/una-dinosauria/cmu-mocap> <assets>

Every movement on court is a recording from the CMU motion capture database: subjects 6, 102 and 124 are playing basketball. Each is
fitted to one skeleton and stored as joint places, thirty a second, facing +z with the left at +x. Loops have their travel taken out
and begin with the right foot coming down; jumps have the height taken out, because the game decides how high somebody jumps."""
import struct, sys, zlib
import numpy as np
from bvh import J, bvh
ROOT, OUT = sys.argv[1], sys.argv[2]
FPS, I = 30, {n: i for i, n in enumerate(J)}
# child, parent, length in metres of a player 1.92 m tall with a slightly large head, hands and shoes
BONES = [('chest', 'hip', .27), ('neck', 'chest', .29), ('head', 'neck', .37), ('nose', 'neck', None), ('lsh', 'neck', None), ('rsh', 'neck', None), ('lel', 'lsh', .32), ('rel', 'rsh', .32), ('lwr', 'lel', .29), ('rwr', 'rel', .29),
         ('lfi', 'lwr', .2), ('rfi', 'rwr', .2), ('lhi', 'hip', .1), ('rhi', 'hip', .1), ('lkn', 'lhi', .48), ('rkn', 'rhi', .48), ('lan', 'lkn', .46), ('ran', 'rkn', .46), ('lto', 'lan', .2), ('rto', 'ran', .2)]
SWAP = [I[{'l': 'r', 'r': 'l'}[n[0]] + n[1:]] if n[0] in 'lr' else I[n] for n in J]
LOOP, ONCE = 1, 0
# name, recording, from, to (loops: the second the search starts, the length it looks near), kind, mirrored
TAKES = [
    ('walk', '06_02', 3.0, 1.1, LOOP, 0), ('run', '102_10', .10, .62, LOOP, 0), ('runball', '102_05', .12, .62, LOOP, 0),
    ('right', '102_27', .40, .50, LOOP, 0), ('left', '102_27', .40, .50, LOOP, 1), ('back', '06_06', .8, .75, LOOP, 0),
    ('stance', '102_24', 1.75, 2.7, ONCE, 0),
    ('dribble', '06_02', 0, 1.45, ONCE, 0), ('low', '06_13', 13.2, 15.2, ONCE, 0),
    ('shot', '124_05', 2.90, 4.35, ONCE, 0), ('set', '06_15', 2.5, 3.5, ONCE, 0), ('free', '124_04', 3.70, 5.25, ONCE, 0),
    ('fake', '102_20', 1.50, 3.05, ONCE, 0), ('layup', '124_06', 2.66, 4.2, ONCE, 0), ('drive', '102_30', .2, 1.0, ONCE, 0),
    ('spin', '102_12', .0, 1.2, ONCE, 0), ('jump', '13_39', 1.05, 2.15, ONCE, 0), ('stumble', '22_12', 0, 1.0, ONCE, 0),
    ('idle0', '137_41', 6, 14, ONCE, 0), ('idle1', '113_21', 0, 8, ONCE, 0), ('idle2', '111_28', 2, 10, ONCE, 0), ('idle3', '40_10', 13, 21, ONCE, 0), ('idle4', '40_11', 15, 23, ONCE, 0), ('idle5', '137_28', 13, 21, ONCE, 0),
    ('cheer0', '79_69', .6, 4.4, ONCE, 0), ('cheer1', '13_14', 9.4, 13.4, ONCE, 0), ('cheer2', '14_17', 2.6, 6.6, ONCE, 0), ('cheer3', '33_02', 4.9, 7.0, ONCE, 0), ('cheer4', '80_43', .8, 5.0, ONCE, 0), ('cheer5', '143_36', .6, 5.0, ONCE, 0), ('cheer6', '34_02', 0, 5.0, ONCE, 0),
    ('sulk0', '79_71', .8, 5, ONCE, 0), ('sulk1', '79_74', .8, 5, ONCE, 0), ('sulk2', '142_15', 9, 13, ONCE, 0)]


def fit(P):
    """The recorded directions with this skeleton's lengths; the hips follow at the scale of the legs."""
    leg = np.median(np.linalg.norm(P[:, I['lkn']] - P[:, I['lhi']], axis=1) + np.linalg.norm(P[:, I['lan']] - P[:, I['lkn']], axis=1)); k = .94 / leg
    o = np.zeros_like(P); floor = min(np.percentile(P[:, I[a], 1], 4) for a in ('lan', 'ran')); o[:, 0] = P[:, 0] * k; o[:, 0, 1] = (P[:, 0, 1] - floor) * k + .10
    sh = np.median(np.linalg.norm(P[:, I['lsh']] - P[:, I['rsh']], axis=1))
    for c, p, n in BONES:
        d = P[:, I[c]] - P[:, I[p]]; ln = np.linalg.norm(d, axis=1, keepdims=True)
        if n is None: d = d * (.40 / sh if c != 'nose' else 1.25)
        else: d = d / np.maximum(ln, 1e-6) * n
        o[:, I[c]] = o[:, I[p]] + d
    return o


def soft(v, n):
    k = np.hanning(2 * n + 3)[1:-1]; k /= k.sum(); p = np.concatenate([np.repeat(v[:1], n, 0), v, np.repeat(v[-1:], n, 0)]); s = p.reshape(len(p), -1)
    return np.stack([np.convolve(s[:, c], k, 'valid') for c in range(s.shape[1])], 1).reshape(v.shape)


def facing(P):
    s = P[:, I['lsh']] - P[:, I['rsh']] + P[:, I['lhi']] - P[:, I['rhi']]; return np.unwrap(np.arctan2(-s[:, 2], s[:, 0]))


def spin(P, a):
    c, s = np.cos(a), np.sin(a); a = np.asarray(a); c, s = (x[:, None] if a.ndim else x for x in (c, s)); o = P.copy()
    # Turns the way it faced to +z: ahead is (sin, cos) of the heading.
    o[..., 0] = P[..., 0] * c - P[..., 2] * s; o[..., 2] = P[..., 0] * s + P[..., 2] * c; return o


clips = []
for name, rec, a, b, loop, mirror in TAKES:
    P, ft = bvh(ROOT, rec); P = soft(fit(P), 2); f = facing(P)
    f = np.arctan2(np.sin(f), np.cos(f))
    s = P[:, I['lsh']] - P[:, I['rsh']]; yaw = np.unwrap(np.arctan2(-(P[:, I['lsh'], 2] - P[:, I['rsh'], 2]), P[:, I['lsh'], 0] - P[:, I['rsh'], 0]))
    # The heading h where ahead = (sin h, cos h): left is +x when h = 0.
    h = yaw
    if b == 0: b = len(P) * ft - .02
    if loop:
        i0 = int(a / ft); best = None; Q = P - P[:, :1] * np.array([1, 0, 1]); V = np.gradient(Q, ft, axis=0)
        for i in range(i0, min(i0 + int(.25 / ft), len(P) - 10), 2):
            for n in range(int((b - .16) / ft), int((b + .16) / ft)):
                if i + n >= len(P) - 2: continue
                q = spin(Q[i:i + 1], h[i])[0]; r = spin(Q[i + n:i + n + 1], h[i + n])[0]; e = np.abs(q - r).mean() + .02 * np.abs(spin(V[i:i + 1], h[i])[0] - spin(V[i + n:i + n + 1], h[i + n])[0]).mean()
                if best is None or e < best[0]: best = (e, i, n)
        e, i, n = best; seg = P[i:i + n + 1].copy(); hh = h[i:i + n + 1].mean(); seg = spin(seg, hh); hip = seg[:, 0].copy(); go = (hip[-1] - hip[0]) * (1, 0, 1); T = n * ft
        seg -= (hip[0] * (1, 0, 1) + go * np.linspace(0, 1, n + 1)[:, None])[:, None]; seg[:, :, 0] -= seg[:, 0, 0].mean(); seg[:, :, 2] -= seg[:, 0, 2].mean()
        seg = seg - np.linspace(0, 1, n + 1)[:, None, None] * (seg[-1] - seg[0]); m = max(8, round(T * FPS)); g = np.linspace(0, n, m + 1)[:-1]
        lo = np.floor(g).astype(int); w = (g - lo)[:, None, None]; O = seg[lo] * (1 - w) + seg[np.minimum(lo + 1, n)] * w; vel = go / T
        if mirror: O = O[:, SWAP] * (-1, 1, 1); vel = vel * (-1, 1, 1)
        ra = O[:, I['ran'], 1]; la = O[:, I['lan'], 1]; low = ra < ra.min() + .03; k = next((i for i in range(len(O)) if low[i] and not low[i - 1]), 0); O = np.roll(O, -k, 0)
        note = f'err {e:.3f} vel {vel.round(2)} T {T:.2f}'
    else:
        t = np.clip(np.round((a + np.arange(int((b - a) * FPS)) / FPS) / ft).astype(int), 0, len(P) - 1); O = P[t]; hh = np.median(h[t]) if name.startswith(('idle', 'stance', 'cheer', 'sulk', 'dribble', 'low')) else h[t[:3]].mean(); O = spin(O, hh)
        hip = O[:, 0] * (1, 0, 1); T = len(t) / FPS
        # The game moves the player: take out the travel but keep the sway.
        path = soft(hip, 9) if name in ('spin', 'layup', 'drive', 'stumble', 'shot', 'jump') else np.repeat(hip.mean(0, keepdims=True), len(hip), 0) if name.startswith(('idle', 'stance', 'dribble', 'low')) else soft(hip, 14); O = O - path[:, None]
        lift = np.maximum(0, np.minimum(O[:, I['lan'], 1], O[:, I['ran'], 1]) - .13); lift = soft(lift[:, None], 1)[:, 0]
        if name in ('shot', 'layup', 'jump', 'set', 'stumble') or name.startswith('cheer'): 
            if not name.startswith('cheer'): O[:, :, 1] -= lift[:, None]
        ah = np.round(np.argmax(lift) / FPS, 2); note = f'lift {lift.max():.2f} at {ah} T {T:.2f}, wrists highest at {np.argmax(O[:, I["rwr"], 1] + lift) / FPS:.2f}'
        if name.startswith('idle') or name in ('stance', 'dribble', 'low'):
            m = min(FPS, len(O) // 3); e = np.arange(m)[:, None, None] / m; e = e * e * (3 - 2 * e); n = len(O); O[:m] = O[:m] * e + O[n - m:] * (1 - e); O = O[:-m]; loop = LOOP
        vel = np.zeros(3)
    down = ((O[:, [I['lan'], I['ran']], 1] < .135)).astype('u1'); clips.append((name, loop, vel, O, down)); print(name, len(O), note, 'hip', O[:, 0, 1].min().round(2), O[:, 0, 1].max().round(2), 'low foot', O[:, [I['lto'], I['rto']], 1].min().round(2))
out = struct.pack('>i', len(clips))
for name, loop, vel, O, down in clips:
    b = name.encode(); out += struct.pack('>b', len(b)) + b + struct.pack('>bhff', loop, len(O), vel[0], vel[2]) + np.clip(np.round(O * 8000), -32767, 32767).astype('>i2').tobytes() + down.tobytes()
open(f'{OUT}/moves.bin', 'wb').write(zlib.compress(out, 9)); print(len(zlib.compress(out, 9)))
np.save('/tmp/moves.npy', np.array([(n, o) for n, _, _, o, _ in clips], dtype=object), allow_pickle=True)
