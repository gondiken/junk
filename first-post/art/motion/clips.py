"""Turns recordings of people into assets/clips.bin. Usage: clips.py <folder with the .bvh files, data/NNN/NNN_MM.bvh> assets/clips.bin

The recordings are from the Carnegie Mellon University motion capture database (mocap.cs.cmu.edu, free for any use), in the bvh form made
by Bruce Hahne. Every file says it holds 120 moments a second, but some people were recorded at 60: played by the file they move at twice
the speed anybody can, and their bodies come down with four times the pull of the earth. HALF names them. Each clip keeps, thirty times a second and seen from the way the person faces on the whole: where the hips are, how
pelvis, chest and head are turned, which way both upper arms, elbows and forearms point as seen from the chest, and where the feet are.
"""
import struct, sys
import numpy as np

UNIT, FPS = .0564444, 30
IDLE, READY, CHEER, RUNJOY, SULK, TRUDGE, KICK, LAUGH = range(8)
# Whose bodies fall at 30 metres a second squared and more, or whose laughing alone shakes them harder than gravity would let it.
HALF = {'33', '34', '79', '80', '143'}
# kind, recording, from, to (real seconds); for a kick the moment it is about
CLIPS = [
    (IDLE, '40_10', 13, 26), (IDLE, '40_11', 15, 26), (IDLE, '137_28', 13, 25), (IDLE, '137_41', 6, 18), (IDLE, '113_21', 0, 11), (IDLE, '111_28', 2, 15), (IDLE, '137_19', 11, 22), (IDLE, '40_10', 30, 42),
    (READY, '140_06', 1, 11), (READY, '140_07', 0, 10), (READY, '140_06', 14, 24),
    (CHEER, '79_69', 1.2, 11.8), (CHEER, '13_14', 9.4, 14.4), (CHEER, '14_17', 2.6, 8.8), (CHEER, '33_02', 9.8, 14), (CHEER, '80_43', 1.6, 14), (CHEER, '34_02', 0, 11.2), (CHEER, '142_09', .2, 3.4),
    (LAUGH, '79_70', 1.4, 10.8), (LAUGH, '80_44', 1.8, 13.8), (LAUGH, '143_25', 1, 9.6),
    (RUNJOY, '143_36', 1.2, 10), (RUNJOY, '142_09', 4, 11), (RUNJOY, '33_02', 0, 9.6), (RUNJOY, '104_12', .3, 3.3), (RUNJOY, '34_02', 11.2, 21),
    (SULK, '79_71', 1.6, 16), (SULK, '79_74', 1.6, 14), (SULK, '79_72', 1.6, 14), (SULK, '142_15', 9, 16), (SULK, '105_13', 10, 16),
    (TRUDGE, '142_15', 18, 26), (TRUDGE, '91_13', 17, 23),
    (KICK, '10_01', 4.95, 0), (KICK, '10_02', 2.9, 0), (KICK, '10_03', 1.0, 0), (KICK, '10_05', 2.4, 0), (KICK, '11_01', 3.3, 0)]


def rot(ax, d):
    a = np.radians(d); c, s = np.cos(a), np.sin(a); o = np.zeros(a.shape + (3, 3)); i, j = (ax + 1) % 3, (ax + 2) % 3
    o[..., ax, ax] = 1; o[..., i, i] = c; o[..., j, j] = c; o[..., i, j] = -s; o[..., j, i] = s
    return o


def load(path):
    """Places in metres and turns of every joint, y up, facing +z; and the seconds a frame takes."""
    L = open(path).read().split('\n'); names, par, off, ch, st, k = [], [], [], [], [], 0
    while not L[k].startswith('MOTION'):
        t = L[k].split(); k += 1
        if not t: continue
        if t[0] in ('ROOT', 'JOINT', 'End'): names.append(t[1] if t[0] != 'End' else names[-1] + 'End'); par.append(st[-1] if st else -1); off.append(None); ch.append(0); cur = len(names) - 1
        elif t[0] == '{': st.append(cur)
        elif t[0] == '}': st.pop()
        elif t[0] == 'OFFSET': off[cur] = [float(q) * UNIT for q in t[1:4]]
        elif t[0] == 'CHANNELS': ch[cur] = int(t[1])
    n = int(L[k + 1].split()[1]); ft = float(L[k + 2].split()[2]); M = np.array([np.array(x.split(), float) for x in L[k + 3:k + 3 + n]])[1:]
    P, R, c = {}, {}, 0
    for i, nm in enumerate(names):
        if ch[i] == 6: P[nm] = M[:, :3] * UNIT; e = M[:, 3:6]; c = 6; R[nm] = rot(2, e[:, 0]) @ rot(1, e[:, 1]) @ rot(0, e[:, 2]); continue
        u = names[par[i]]; P[nm] = P[u] + R[u] @ np.array(off[i]); R[nm] = R[u]
        if ch[i] == 3: e = M[:, c:c + 3]; c += 3; R[nm] = R[u] @ rot(2, e[:, 0]) @ rot(1, e[:, 1]) @ rot(0, e[:, 2])
    return P, R, ft


def quat(m):
    w = np.sqrt(np.maximum(0, 1 + m[:, 0, 0] + m[:, 1, 1] + m[:, 2, 2])) / 2
    x = np.sqrt(np.maximum(0, 1 + m[:, 0, 0] - m[:, 1, 1] - m[:, 2, 2])) / 2 * np.sign(m[:, 2, 1] - m[:, 1, 2] + 1e-12)
    y = np.sqrt(np.maximum(0, 1 - m[:, 0, 0] + m[:, 1, 1] - m[:, 2, 2])) / 2 * np.sign(m[:, 0, 2] - m[:, 2, 0] + 1e-12)
    z = np.sqrt(np.maximum(0, 1 - m[:, 0, 0] - m[:, 1, 1] + m[:, 2, 2])) / 2 * np.sign(m[:, 1, 0] - m[:, 0, 1] + 1e-12)
    q = np.stack([w, x, y, z], 1); q /= np.linalg.norm(q, axis=1, keepdims=True)
    for i in range(1, len(q)):
        if q[i] @ q[i - 1] < 0: q[i] = -q[i]
    return q


unit = lambda v: v / np.maximum(1e-6, np.linalg.norm(v, axis=-1, keepdims=True))
OURS = np.diag([-1., 1, -1])      # their axes to ours: right +x, up y, forward -z


def soft(v, n):
    """Evens out the shake of the markers."""
    k = np.hanning(2 * n + 3)[1:-1]; k /= k.sum(); p = np.concatenate([np.repeat(v[:1], n, 0), v, np.repeat(v[-1:], n, 0)])
    return np.stack([np.convolve(p[:, c], k, 'valid') for c in range(v.shape[1])], 1)


def bake(folder, kind, name, a, b):
    P, R, ft = load(f"{folder}/data/{int(name.split('_')[0]):03d}/{name}.bvh"); N = len(P['Hips']); step = 1 / FPS
    if name.split('_')[0] in HALF: ft *= 2
    toe = {s: P[s + 'ToeBase'] for s in ('Right', 'Left')}; hit = 0
    if kind == KICK:
        # The boot meets the ball when it is quickest, near the ground.
        v = np.linalg.norm(np.gradient(toe['Right'], ft, axis=0), axis=1); i0, i1 = int((a - .5) / ft), int((a + .5) / ft); at = i0 + int(np.argmax(v[i0:i1]))
        d = np.gradient(toe['Right'], ft, axis=0)[at - 2:at + 3].mean(0); base = np.arctan2(d[0], d[2]); peak = v[at]; a, b = at * ft - 0.62, at * ft + 0.75; hit = round(.62 * FPS)
        a = max(a, 0); hit = round((at * ft - a) * FPS)
    n = int((b - a) / step); t = np.clip(((a + np.arange(n) * step) / ft), 0, N - 1).round().astype(int)
    if kind != KICK:
        f = R['Hips'][t] @ np.array([0, 0, 1.]); base = np.arctan2(f[:, 0].mean(), f[:, 2].mean())
        if kind in (RUNJOY, TRUDGE): f = P['Hips'][t[-1]] - P['Hips'][t[0]]; base = np.arctan2(f[0], f[2]) if np.hypot(f[0], f[2]) > 1.5 else base
    H = OURS @ rot(1, np.degrees(-base))                      # world to ours
    turn = lambda j: H @ R[j][t] @ OURS.T; place = lambda j: P[j][t] @ H.T
    pel, che, hea = turn('Hips'), turn('Spine1'), turn('Head')
    # How high somebody of this size stands: hips over ankles, both straight.
    leg = np.linalg.norm(P['RightLeg'][0] - P['RightUpLeg'][0]) + np.linalg.norm(P['RightFoot'][0] - P['RightLeg'][0])
    low = {s: np.percentile(P[s + 'Foot'][:, 1], 8) for s in ('Right', 'Left')}; floor = np.mean(list(low.values()))
    hip = (place('RightUpLeg') + place('LeftUpLeg')) / 2; mid = hip.mean(0) if kind != KICK else None
    chan = []
    travel = kind in (RUNJOY, TRUDGE)
    way = soft(hip, 9) if travel else np.repeat(hip.mean(0)[None], n, 0)
    if kind == KICK: way = np.repeat(place('RightFoot')[hit][None], n, 0)
    root = (hip - way) / leg; root[:, 1] = (hip[:, 1] - floor - leg) / leg
    lean = pel
    if travel:
        # Laid over a run of our own that already turns with the player: only how the hips swing about the way they are heading.
        f = unit(soft((pel @ np.array([0, 0, -1.]))[:, [0, 2]], 7)); M = np.zeros((n, 3, 3)); M[:, 1, 1] = 1; M[:, 0, 0] = -f[:, 1]; M[:, 0, 2] = f[:, 0]; M[:, 2, 0] = -f[:, 0]; M[:, 2, 2] = -f[:, 1]
        lean = M @ pel
    chan += [root, quat(lean), quat(pel.transpose(0, 2, 1) @ che), quat(che.transpose(0, 2, 1) @ hea)]
    inv = che.transpose(0, 2, 1)
    for s in ('Right', 'Left'):
        u = unit(place(s + 'ForeArm') - place(s + 'Arm')); g = unit(place(s + 'Hand') - place(s + 'ForeArm'))
        # Which way the elbow bends; when it is straight, the way this upper arm is turned.
        full_u = unit(P[s + 'ForeArm'] - P[s + 'Arm']); full_g = unit(P[s + 'Hand'] - P[s + 'ForeArm']); e = full_g - (full_g * full_u).sum(1, keepdims=True) * full_u
        much = np.linalg.norm(e, axis=1); loc = np.einsum('nji,nj->ni', R[s + 'Arm'], unit(e)); axis = unit((loc * much[:, None])[much > .4].mean(0) if (much > .4).sum() > 9 else np.array([0, 0, 1.]))
        b0 = (R[s + 'Arm'][t] @ axis) @ H.T; e = g - (g * u).sum(1, keepdims=True) * u; w = np.clip((np.linalg.norm(e, axis=1, keepdims=True) - .15) / .35, 0, 1)
        bend = unit(unit(e) * w + b0 * (1 - w)); bend = unit(bend - (bend * u).sum(1, keepdims=True) * u)
        chan += [soft(np.einsum('nij,nj->ni', inv, x), 1) for x in (u, g, bend)]
    for s in ('Right', 'Left'):
        ank, to = place(s + 'Foot'), place(s + 'ToeBase'); d = to - ank; flat = np.hypot(d[:, 0], d[:, 2]); down = np.arctan2(-d[:, 1], flat)
        A = P[s + 'Foot']; T = P[s + 'ToeBase']; dd = T - A; rest = np.median(np.arctan2(-dd[:, 1], np.hypot(dd[:, 0], dd[:, 2]))[A[:, 1] < low[s] + .02])
        yaw = np.unwrap(np.arctan2(d[:, 0], -d[:, 2])); up = np.maximum(0, ank[:, 1] - low[s]); pit = down - rest
        # On the ground the ball of the foot stays where it is.
        tv = np.linalg.norm(np.gradient(to[:, [0, 2]], step, axis=0), axis=1); tl = np.percentile(T[:, 1], 8); on = (tv < .35) & (to[:, 1] < tl + .035)
        shift = np.full((n, 2), np.nan); i = 0
        while i < n:
            if not on[i]: i += 1; continue
            j = i
            while j < n and on[j]: j += 1
            if j - i > 3: shift[i:j] = to[i:j][:, [0, 2]].mean(0) - to[i:j][:, [0, 2]]; up[i:j] = np.where(up[i:j] < .02, 0, up[i:j])
            i = j
        ok = ~np.isnan(shift[:, 0]); x = np.arange(n)
        if ok.any(): shift = np.stack([np.interp(x, x[ok], shift[ok, c]) for c in (0, 1)], 1)
        else: shift = np.zeros((n, 2))
        o = ank - way
        chan += [np.stack([(o[:, 0] + shift[:, 0]) / leg, up / leg, (o[:, 2] + shift[:, 1]) / leg, yaw, pit], 1)]
    v = np.concatenate(chan, 1); assert v.shape[1] == W, v.shape
    v[:, 0:3] = soft(v[:, 0:3], 1)
    return v, hit, leg


W = 3 + 12 + 18 + 10

if __name__ == '__main__':
    out = [struct.pack('>H', len(CLIPS))]
    for kind, name, a, b in CLIPS:
        v, hit, leg = bake(sys.argv[1], kind, name, a, b)
        q = np.clip(np.round(v * 8000), -32767, 32767).astype('>i2')
        out.append(struct.pack('>BHB', kind, len(q), hit) + q.tobytes())
        print(kind, name, len(q), hit, 'leg %.2f up %.2f..%.2f' % (leg, v[:, 1].min(), v[:, 1].max()), 'feet up %.2f %.2f' % (v[:, 34].max(), v[:, 39].max()), 'root', np.round(np.ptp(v[:, 0]), 2), np.round(np.ptp(v[:, 2]), 2), 'pitch %.1f %.1f' % (v[:, 37].min(), v[:, 37].max()))
    open(sys.argv[2], 'wb').write(b''.join(out)); print(sum(map(len, out)) // 1024, 'KB')
