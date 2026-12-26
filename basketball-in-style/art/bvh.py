"""Reads recordings of the CMU motion capture database (mocap.cs.cmu.edu, free for any use) in Bruce Hahne's bvh form."""
import numpy as np
UNIT = .0564444
J = ['hip', 'chest', 'neck', 'head', 'nose', 'lsh', 'lel', 'lwr', 'lfi', 'rsh', 'rel', 'rwr', 'rfi', 'lhi', 'lkn', 'lan', 'lto', 'rhi', 'rkn', 'ran', 'rto']
FROM = {'chest': 'Spine1', 'neck': 'Neck1', 'lsh': 'LeftArm', 'lel': 'LeftForeArm', 'lwr': 'LeftHand', 'rsh': 'RightArm', 'rel': 'RightForeArm', 'rwr': 'RightHand',
        'lhi': 'LeftUpLeg', 'lkn': 'LeftLeg', 'lan': 'LeftFoot', 'lto': 'LeftToeBase', 'rhi': 'RightUpLeg', 'rkn': 'RightLeg', 'ran': 'RightFoot', 'rto': 'RightToeBase'}


def turn(ax, d):
    a = np.radians(d); c, s = np.cos(a), np.sin(a); o = np.zeros(a.shape + (3, 3)); i, j = (ax + 1) % 3, (ax + 2) % 3
    o[..., ax, ax] = 1; o[..., i, i] = c; o[..., j, j] = c; o[..., i, j] = -s; o[..., j, i] = s
    return o


def bvh(root, name):
    """Joint places in metres (frames, joints, 3), y up, 120 a second."""
    L = open(f"{root}/data/{int(name.split('_')[0]):03d}/{name}.bvh").read().split('\n'); names, par, off, ch, st, k = [], [], [], [], [], 0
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
    o = np.zeros((len(m), len(J), 3))
    for i, j in enumerate(J):
        if j in FROM: o[:, i] = P[FROM[j]]
    o[:, 0] = (o[:, J.index('lhi')] + o[:, J.index('rhi')]) / 2
    hd = P['Head']; o[:, 3] = hd + R['Head'] @ np.array([0, .16, 0]); o[:, 4] = hd + R['Head'] @ np.array([0, .06, .16])
    for s, S in (('l', 'Left'), ('r', 'Right')): o[:, J.index(s + 'fi')] = P[S + 'Hand'] + R[S + 'Hand'] @ np.array([.17 if s == 'l' else -.17, 0, 0])
    return o, ft
