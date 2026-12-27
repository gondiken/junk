"""What people do with their arms and legs, out of 1,242 recordings of the Carnegie Mellon University motion capture database (mocap.cs.cmu.edu,
free for any use; bvh by Bruce Hahne). Usage: people.py <folder with data/NNN/NNN_MM.bvh> desktop/people/limbs.bin assets/habit.bin

An attitude of a limb is nine numbers: the way its upper half points as seen from the trunk, the way its lower half points, and the hinge
between them, shorter the straighter the limb. Left limbs count as right ones in a mirror. Only what three recordings or more have in
common is kept, thinned out to a few thousand attitudes. The first file is the judge that desktop/People holds our players against, from
everybody; the second, which the game itself bends odd limbs back to, comes from every other person only.
"""
import glob, struct, sys
import numpy as np
from scipy.spatial import cKDTree


def rot(ax, d):
    a = np.radians(d); c, s = np.cos(a), np.sin(a); o = np.zeros(a.shape + (3, 3)); i, j = (ax + 1) % 3, (ax + 2) % 3
    o[..., ax, ax] = 1; o[..., i, i] = c; o[..., j, j] = c; o[..., i, j] = -s; o[..., j, i] = s
    return o


def limbs(path):
    L = open(path).read().split('\n'); names, par, off, ch, st, k = [], [], [], [], [], 0
    while not L[k].startswith('MOTION'):
        t = L[k].split(); k += 1
        if not t: continue
        if t[0] in ('ROOT', 'JOINT', 'End'): names.append(t[1] if t[0] != 'End' else names[-1] + 'End'); par.append(st[-1] if st else -1); off.append(None); ch.append(0); cur = len(names) - 1
        elif t[0] == '{': st.append(cur)
        elif t[0] == '}': st.pop()
        elif t[0] == 'OFFSET': off[cur] = [float(q) for q in t[1:4]]
        elif t[0] == 'CHANNELS': ch[cur] = int(t[1])
    n = int(L[k + 1].split()[1]); M = np.array([x.split() for x in L[k + 4:k + 3 + n:12]], float)
    P, R, c = {}, {}, 0
    for i, nm in enumerate(names):
        if ch[i] == 6: P[nm] = M[:, :3]; e = M[:, 3:6]; c = 6; R[nm] = rot(2, e[:, 0]) @ rot(1, e[:, 1]) @ rot(0, e[:, 2]); continue
        u = names[par[i]]; P[nm] = P[u] + R[u] @ np.array(off[i]); R[nm] = R[u]
        if ch[i] == 3: e = M[:, c:c + 3]; c += 3; R[nm] = R[u] @ rot(2, e[:, 0]) @ rot(1, e[:, 1]) @ rot(0, e[:, 2])
    unit = lambda v: v / (np.linalg.norm(v, axis=1, keepdims=True) + 1e-9); out = []
    for up, joint, low, end in (('Hips', 'UpLeg', 'Leg', 'Foot'), ('Spine1', 'Arm', 'ForeArm', 'Hand')):
        both = []
        for s, d in (('Right', 1), ('Left', -1)):
            # Ours looks the other way: x to the right, z backwards.
            v = [np.einsum('nji,nj->ni', R[up], unit(P[s + b] - P[s + a])) * [-1, 1, -1] * [d, 1, 1] for a, b in ((joint, low), (low, end))]
            h = np.cross(v[0], v[1]); l = np.linalg.norm(h, axis=1, keepdims=True)
            both.append(np.concatenate(v + [h / (l + 1e-6) * np.minimum(1, l * 1.4) * .8], 1))
        out.append(np.concatenate(both))
    return out


def thin(X, file, person, apart, rng):
    t = cKDTree(X); ok = np.zeros(len(X), bool)
    for i in range(0, len(X), 20000):
        D, I = t.query(X[i:i + 20000], k=60, distance_upper_bound=.30, workers=4)
        s = np.sort(np.where(I < len(X), file[np.minimum(I, len(X) - 1)], -1), 1); ok[i:i + 20000] = (np.diff(s, axis=1) > 0).sum(1) - (s[:, 0] == -1) + 1 >= 3
    Z = rng.permutation(X[ok]); t = cKDTree(Z); alive = np.ones(len(Z), bool); keep = []
    for i in range(len(Z)):
        if alive[i]: keep.append(i); alive[t.query_ball_point(Z[i], apart)] = False
    return Z[keep]


if __name__ == '__main__':
    files = sorted(glob.glob(sys.argv[1] + '/**/*.bvh', recursive=True)); got = [limbs(f) for f in files]; judge, habit = [], []
    for k in range(2):
        X = np.concatenate([g[k] for g in got]).astype('f4'); file = np.concatenate([np.full(len(g[k]), i) for i, g in enumerate(got)]); person = np.concatenate([np.full(len(g[k]), int(f.split('/')[-1].split('_')[0])) for f, g in zip(files, got)])
        a = person % 2 == 0
        judge.append(thin(X, file, person, .16 if k else .12, np.random.default_rng(1))); habit.append(thin(X[a], file[a], person[a], .24, np.random.default_rng(2)))
        print('leg arm'.split()[k], len(X), 'seen,', len(judge[-1]), 'for the judge,', len(habit[-1]), 'for the game')
    for path, sets in ((sys.argv[2], judge), (sys.argv[3], habit)):
        open(path, 'wb').write(b''.join(struct.pack('>I', len(c)) + np.clip(np.round(c * 120), -127, 127).astype('i1').tobytes() for c in sets))
