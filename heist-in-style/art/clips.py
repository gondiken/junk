"""Makes assets/clips.bin: recorded human movement. Usage: clips.py <clips.bin of all-ashore> <folder with humanoid3d_*.txt> assets/clips.bin

Walking, climbing, sitting and so on are the clips all-ashore/art/clips.py cut from the Carnegie Mellon University motion capture database (mocap.cs.cmu.edu,
created with funding from NSF EIA-0196217). Crawling and dancing are DeepMimic's motion clips, which come with pybullet 3.2.7 (zlib licence),
pybullet_data/data/motions. Both end up in the layout described there: 57 numbers for each of thirty moments a second."""
import json, struct, sys
import numpy as np
OFF = dict(chest=(0, .236151, 0), neck=(0, .223894, 0), rhip=(0, 0, .084887), knee=(0, -.421546, 0), ankle=(0, -.40987, 0), rsh=(-.02405, .24350, .18311), elbow=(0, -.274788, 0), wrist=(0, -.258947, 0))
M = np.array([[0, 0, -1], [0, 1, 0], [1, 0, 0.]])       # to the game's axes: x left, y up, z ahead


def qm(q):
    w, x, y, z = np.array(q) / np.linalg.norm(q); return np.array([[1 - 2 * (y * y + z * z), 2 * (x * y - z * w), 2 * (x * z + y * w)], [2 * (x * y + z * w), 1 - 2 * (x * x + z * z), 2 * (y * z - x * w)], [2 * (x * z - y * w), 2 * (y * z + x * w), 1 - 2 * (x * x + y * y)]])


def rz(a): c, s = np.cos(a), np.sin(a); return np.array([[c, -s, 0], [s, c, 0], [0, 0, 1]])


def fk(f):
    o = np.array(f[1:4]); R = qm(f[4:8]); C = R @ qm(f[8:12]); H = C @ qm(f[12:16]); J = {'hip': o, 'chest': o + R @ OFF['chest']}; T = {'hip': R, 'chest': C, 'head': H}; i = 16
    for s, g in (('r', 1), ('l', -1)):
        m = np.array((1, 1, g)); Q = R @ qm(f[i:i + 4]); h = o + R @ (OFF['rhip'] * m); k = h + Q @ OFF['knee']; S = Q @ rz(f[i + 4]); a = k + S @ OFF['ankle']; F = S @ qm(f[i + 5:i + 9]); J[s + 'hip'], J[s + 'knee'], J[s + 'ank'] = h, k, a; T[s + 'foot'] = F; T[s + 'thigh'] = Q; i += 9
        U = C @ qm(f[i:i + 4]); sh = J['chest'] + C @ (OFF['rsh'] * m); e = sh + U @ OFF['elbow']; L = U @ rz(f[i + 4]); w = e + L @ OFF['wrist']; J[s + 'sh'], J[s + 'elb'], J[s + 'wr'] = sh, e, w; i += 5
    return {k: M @ v for k, v in J.items()}, {k: M @ v @ M.T for k, v in T.items()}


unit = lambda v: v / max(1e-9, np.linalg.norm(v))


def quat(m):
    w = np.sqrt(max(0, 1 + m[0, 0] + m[1, 1] + m[2, 2])) / 2; x = np.sqrt(max(0, 1 + m[0, 0] - m[1, 1] - m[2, 2])) / 2 * np.sign(m[2, 1] - m[1, 2] + 1e-12); y = np.sqrt(max(0, 1 - m[0, 0] + m[1, 1] - m[2, 2])) / 2 * np.sign(m[0, 2] - m[2, 0] + 1e-12); z = np.sqrt(max(0, 1 - m[0, 0] - m[1, 1] + m[2, 2])) / 2 * np.sign(m[1, 0] - m[0, 1] + 1e-12); return unit(np.array([x, y, z, w]))


def clip(path, moving):
    d = json.load(open(path)); F = d['Frames']; ts = np.cumsum([0] + [f[0] for f in F])[:-1]; total = ts[-1]; n = max(2, int(total * 30)); X = np.array(F)[:, 1:]; P = []
    for t in np.linspace(0, total, n + 1)[:(-1 if moving else None)]:
        i = min(len(ts) - 2, int(np.searchsorted(ts, t, 'right') - 1)); u = (t - ts[i]) / max(1e-6, ts[i + 1] - ts[i]); a, b = X[i].copy(), X[i + 1].copy()
        for q in (3, 7, 11, 15, 20, 24, 29, 34, 38): b[q:q + 4] *= 1 if a[q:q + 4] @ b[q:q + 4] >= 0 else -1
        P.append(fk(np.r_[0, a * (1 - u) + b * u]))
    way = P[-1][0]['hip'] - P[0][0]['hip']; leg = .8314; hips = np.array([(j['lhip'] + j['rhip']) / 2 for j, _ in P]); f = way if moving else (P[0][1]['hip'] @ [0, 0, 1.]); y = np.arctan2(f[0], f[2]); H = np.array([[np.cos(y), 0, -np.sin(y)], [0, 1, 0], [np.sin(y), 0, np.cos(y)]]); out = []
    for k, (J, T) in enumerate(P):
        c = hips.mean(0) if not moving else hips[0] + (hips[-1] - hips[0]) * k / (len(P) - 1); v = [(H @ (hips[k] - c) * [1, 0, 1] + [0, hips[k][1] - leg - .06, 0]) / leg, quat(H @ T['hip']), quat(H @ T['chest']), quat(H @ T['head'])]
        for s in 'lr': u, g = H @ unit(J[s + 'elb'] - J[s + 'sh']), H @ unit(J[s + 'wr'] - J[s + 'elb']); e = g - u * (g @ u); b0 = H @ T['chest'] @ [-.25 if s == 'l' else .25, .1, 1.]; q = min(1, max(0, (np.linalg.norm(e) - .15) / .3)); w = unit(unit(e) * q + b0 * (1 - q)); v += [u, g, unit(w - u * (w @ u))]
        for s in 'lr': u, g = H @ unit(J[s + 'knee'] - J[s + 'hip']), H @ unit(J[s + 'ank'] - J[s + 'knee']); w = H @ T[s + 'thigh'] @ [0, 0, 1.]; v += [u, g, unit(w - u * (w @ u)), H @ T[s + 'foot'] @ [0, 0, 1.]]
        out.append(np.concatenate(v))
    V = np.array(out)
    for k in range(1, len(V)):
        for q in (3, 7, 11): V[k, q:q + 4] *= 1 if V[k, q:q + 4] @ V[k - 1, q:q + 4] >= 0 else -1
    return V, float(np.hypot(way[0], way[2]) / leg) if moving else 0., total


old = open(sys.argv[1], 'rb').read(); n = struct.unpack('>H', old[:2])[0]; new = []
for name, file, moving in (('crawl', 'crawl', True), ('dance', 'dance_a', False), ('dance2', 'dance_b', False)):
    v, way, sec = clip(f'{sys.argv[2]}/humanoid3d_{file}.txt', moving); print(name, len(v), round(way, 2), round(sec, 2)); new.append(name.encode().ljust(8) + struct.pack('>Hff', len(v), way, sec) + np.clip(np.round(v * 12000), -32767, 32767).astype('>i2').tobytes())
open(sys.argv[3], 'wb').write(struct.pack('>H', n + len(new)) + old[2:] + b''.join(new))
