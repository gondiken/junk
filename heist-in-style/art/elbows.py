"""Where people's elbows point while a hand is somewhere: elbows.py <first-post/assets/habit.bin> assets/elbows.bin
The attitudes come from the CMU recordings by way of first-post/art/motion/people.py, only from the half of the people that the check
(desktop/src/heist/game/Joints.java) is not judged by. The table is SIDE * SIDE * SIDE places of a hand as seen from the shoulder in arm's lengths,
x outwards, y up, z ahead, from -1 to 1, each with a direction for the elbow, as three signed bytes."""
import sys, struct, numpy as np
from scipy.spatial import cKDTree
SIDE = 13
b = open(sys.argv[1], 'rb').read(); n = struct.unpack('>I', b[:4])[0]; arms = np.frombuffer(b[8 + n * 9:], 'i1').reshape(-1, 9) / 120; tree = cKDTree(arms)
g = np.linspace(-1, 1, SIDE); P = np.array([(x, y, z) for x in g for y in g for z in g]); a, c = .53, .47; turn = np.radians(np.arange(0, 360, 10)); out = np.zeros((len(P), 3))
for i, p in enumerate(P):
    l = np.linalg.norm(p); d = np.clip(l, .12, .995); t = p / l if l > 1e-6 else np.array([0, 0, 1.]); ca = np.clip((a * a + d * d - c * c) / (2 * a * d), -1, 1); sa = np.sqrt(1 - ca * ca)
    e = np.cross(t, [0, 1, 0] if abs(t[1]) < .9 else [1, 0, 0]); e /= np.linalg.norm(e); h = np.cross(t, e); E = np.outer(np.cos(turn), e) + np.outer(np.sin(turn), h)
    u = t * ca + E * sa; f = t * d - u * a; f /= np.linalg.norm(f, axis=1, keepdims=True); m = [1, 1, -1]; u, f = u * m, f * m; k = np.cross(u, f); q = np.linalg.norm(k, axis=1, keepdims=True); D = tree.query(np.concatenate([u, f, k / (q + 1e-6) * np.minimum(1, q * 1.4) * .8], 1), k=4)[0].mean(1)
    w = np.exp(-((D - D.min()) / .06) ** 2); v = (E * w[:, None]).sum(0); out[i] = v / (np.linalg.norm(v) + 1e-9) if np.linalg.norm(v) > .15 * w.sum() else E[D.argmin()]
np.clip(np.round(out * 120), -127, 127).astype('i1').tofile(sys.argv[2])
