"""Turns recordings of people into assets/clips.bin. Usage: clips.py <folder with data/NNN/NNN_MM.bvh> assets/clips.bin

The recordings are from the Carnegie Mellon University motion capture database (mocap.cs.cmu.edu, free for any use), in the bvh form made by
Bruce Hahne. Kept for each moment, seen from the way the person faces: how high the hips are, how pelvis, chest and head are turned, and which
way upper arms, forearms, thighs, shins and feet point, with the side their elbows and knees bend to.
"""
import struct, sys
import numpy as np

UNIT = .0564444
LOOPS = [('walk', '02_01'), ('jog', '16_35'), ('run', '09_01'), ('trudge', '142_15')]
CLIPS = [('idle0', '40_10', 13, 21), ('idle1', '137_28', 13, 22), ('idle2', '111_28', 2, 11), ('sulk', '79_71', 1, 7.5), ('cheer', '79_69', .8, 5.6),
         ('wave', '13_26', 1.2, 7.5), ('point', '13_27', 14, 20), ('laugh', '13_14', 2, 8), ('scoop', '02_06', .2, 2.6), ('ladder', '13_33', 1.6, 6.4), ('sit', '13_04', 5, 13),
         ('jump', '13_39', .8, 2.5), ('hop', '16_03', 1.0, 2.3), ('hang', '43_03', .8, 5.6)]


def rot(ax, d):
    a = np.radians(d); c, s = np.cos(a), np.sin(a); o = np.zeros(a.shape + (3, 3)); i, j = (ax + 1) % 3, (ax + 2) % 3
    o[..., ax, ax] = 1; o[..., i, i] = c; o[..., j, j] = c; o[..., i, j] = -s; o[..., j, i] = s
    return o


def load(path):
    L = open(path).read().split('\n'); names, par, off, ch, st, k, cur = [], [], [], [], [], 0, 0
    while not L[k].startswith('MOTION'):
        t = L[k].split(); k += 1
        if not t: continue
        if t[0] in ('ROOT', 'JOINT', 'End'): names.append(t[1] if t[0] != 'End' else names[-1] + 'End'); par.append(st[-1] if st else -1); off.append(None); ch.append(0); cur = len(names) - 1
        elif t[0] == '{': st.append(cur)
        elif t[0] == '}': st.pop()
        elif t[0] == 'OFFSET': off[cur] = [float(q) * UNIT for q in t[1:4]]
        elif t[0] == 'CHANNELS': ch[cur] = int(t[1])
    n = int(L[k + 1].split()[1]); ft = float(L[k + 2].split()[2]); M = np.array([np.array(x.split(), float) for x in L[k + 3:k + 3 + n]])[1:]; P, R, c = {}, {}, 0
    for i, nm in enumerate(names):
        if ch[i] == 6: P[nm] = M[:, :3] * UNIT; e = M[:, 3:6]; c = 6; R[nm] = rot(2, e[:, 0]) @ rot(1, e[:, 1]) @ rot(0, e[:, 2]); continue
        u = names[par[i]]; P[nm] = P[u] + R[u] @ np.array(off[i]); R[nm] = R[u]
        if ch[i] == 3: e = M[:, c:c + 3]; c += 3; R[nm] = R[u] @ rot(2, e[:, 0]) @ rot(1, e[:, 1]) @ rot(0, e[:, 2])
    return P, R, ft


unit = lambda v: v / np.maximum(1e-6, np.linalg.norm(v, axis=-1, keepdims=True))


def soft(v, n):
    k = np.hanning(2 * n + 3)[1:-1]; k /= k.sum(); p = np.concatenate([np.repeat(v[:1], n, 0), v, np.repeat(v[-1:], n, 0)]); return np.stack([np.convolve(p[:, c], k, 'valid') for c in range(v.shape[1])], 1)


def quat(m):
    w = np.sqrt(np.maximum(0, 1 + m[:, 0, 0] + m[:, 1, 1] + m[:, 2, 2])) / 2; s = lambda v: np.sign(v + 1e-12)
    x = np.sqrt(np.maximum(0, 1 + m[:, 0, 0] - m[:, 1, 1] - m[:, 2, 2])) / 2 * s(m[:, 2, 1] - m[:, 1, 2]); y = np.sqrt(np.maximum(0, 1 - m[:, 0, 0] + m[:, 1, 1] - m[:, 2, 2])) / 2 * s(m[:, 0, 2] - m[:, 2, 0]); z = np.sqrt(np.maximum(0, 1 - m[:, 0, 0] - m[:, 1, 1] + m[:, 2, 2])) / 2 * s(m[:, 1, 0] - m[:, 0, 1])
    q = np.stack([x, y, z, w], 1); q /= np.linalg.norm(q, axis=1, keepdims=True)
    for i in range(1, len(q)):
        if q[i] @ q[i - 1] < 0: q[i] = -q[i]
    return q if q[len(q) // 2, 3] > 0 else -q


def channels(name, a, b, moving, folder):
    """n x 57, thirty times a second, and the way made over the ground"""
    P, R, ft = load(f"{folder}/data/{int(name.split('_')[0]):03d}/{name}.bvh"); N = len(P['Hips']); b = b or N * ft; n = int((b - a) * 30); t = np.clip((a + np.arange(n) / 30) / ft, 0, N - 1).round().astype(int)
    f = P['Hips'][t[-1]] - P['Hips'][t[0]] if moving else (R['Hips'][t] @ np.array([0, 0, 1.])).mean(0); H = rot(1, np.degrees(-np.arctan2(f[0], f[2])))
    pl = lambda j: P[j][t] @ H.T; tn = lambda j: H @ R[j][t]; leg = np.linalg.norm(P['LeftLeg'][0] - P['LeftUpLeg'][0]) + np.linalg.norm(P['LeftFoot'][0] - P['LeftLeg'][0])
    floor = np.percentile(np.minimum(P['LeftFoot'][:, 1], P['RightFoot'][:, 1]), 6); hip = (pl('LeftUpLeg') + pl('RightUpLeg')) / 2; way = soft(hip, 9); c = [np.stack([(hip - way)[:, 0], hip[:, 1] - floor - leg, (hip - way)[:, 2]], 1) / leg, quat(tn('Hips')), quat(tn('Spine1')), quat(tn('Head'))]
    for s in ('Left', 'Right'):
        u, g = unit(pl(s + 'ForeArm') - pl(s + 'Arm')), unit(pl(s + 'Hand') - pl(s + 'ForeArm')); e = g - (g * u).sum(1, keepdims=True) * u; m = np.linalg.norm(e, axis=1, keepdims=True); b0 = tn('Spine1') @ np.array([-.25 if s == 'Left' else .25, .1, 1.]); w = np.clip((m - .15) / .3, 0, 1); d = unit(unit(e) * w + b0 * (1 - w)); d = unit(d - (d * u).sum(1, keepdims=True) * u); c += [soft(x, 1) for x in (u, g, d)]
    for s in ('Left', 'Right'):
        u, g = unit(pl(s + 'Leg') - pl(s + 'UpLeg')), unit(pl(s + 'Foot') - pl(s + 'Leg')); d = tn(s + 'UpLeg') @ np.array([0, 0, 1.]); d = unit(d - (d * u).sum(1, keepdims=True) * u); to = unit(pl(s + 'ToeBase') - pl(s + 'Foot')); c += [soft(x, 1) for x in (u, g, d, to)]
    v = np.concatenate(c, 1); assert v.shape[1] == 57, v.shape; return v, hip, leg


def loop(name, folder):
    """one stride, from left foot forward to left foot forward, made to close on itself"""
    v, hip, leg = channels(name, *((0, None) if name != '142_15' else (18, 26)), True, folder); x = v[:, 15:]; n = len(v); best = (9e9, 0, 0)
    for p in range(17 if name != '142_15' else 28, min(n - 3, 48)):
        for i in range(1, n - p - 1):
            e = np.abs(x[i:i + 2] - x[i + p:i + p + 2]).mean() + .001 * abs(p - 34 if 'trudge' == name else 0)
            if e < best[0]: best = (e, i, p)
    e, i, p = best; w = np.linspace(0, 1, p + 1)[:, None]; c = v[i:i + p + 1].copy(); c += (c[:1] - c[-1:]) * (w - .5); c = c[:-1]; j = int(np.argmax(c[:, 41 - 8])); j = int(np.argmax(c[:, 33 + 2])); c = np.roll(c, -j, 0); way = np.linalg.norm((hip[i + p] - hip[i])[[0, 2]]) / leg
    u = np.arange(32) / 32 * p; k = u.astype(int); f = (u - k)[:, None]; return c[k] * (1 - f) + c[(k + 1) % p] * f, way, p / 30, e


if __name__ == '__main__':
    o = []; F = sys.argv[1]
    for n, r in LOOPS: v, way, sec, e = loop(r, F); print(n, 'stride', round(way, 2), 'legs in', round(sec, 2), 's, seam', round(e, 3)); o.append((n, v, way, sec))
    for n, r, a, b in CLIPS: v, _, _ = channels(r, a, b, False, F); o.append((n, v, 0, len(v) / 30))
    B = [struct.pack('>H', len(o))]
    for n, v, way, sec in o: B.append(n.encode().ljust(8, b' ') + struct.pack('>Hff', len(v), way, sec) + np.clip(np.round(v * 12000), -32767, 32767).astype('>i2').tobytes())
    open(sys.argv[2], 'wb').write(b''.join(B)); print(sum(len(b) for b in B))
