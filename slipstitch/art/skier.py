"""Sews the skier: soft shapes are blended together, turned into a mesh and tied to the bones that move it.
y is up, z is ahead, +x is the skier's left."""
import math
import struct
import sys
import zlib
import numpy as np
from skimage.measure import marching_cubes
import fast_simplification

BONES = ['pelvis', 'chest', 'head', 'uarmL', 'farmL', 'thighL', 'shinL', 'footL', 'poleL',
         'uarmR', 'farmR', 'thighR', 'shinR', 'footR', 'poleR']
J = {n: i for i, n in enumerate(BONES)}
A = 0.62  # arms rest this far from hanging, in radians
SH, UA, FA = np.array([0.185, 1.335, -0.01]), 0.27, 0.25
dirn = np.array([math.sin(A), -math.cos(A), 0.0])
EL = SH + dirn * UA
WR = EL + dirn * FA
HIP, KNEE, ANK = np.array([0.095, 0.90, 0]), np.array([0.105, 0.50, 0.012]), np.array([0.105, 0.105, -0.015])


def mir(p):
    return np.array([-p[0], p[1], p[2]])


SEG = {'pelvis': ((0, 0.86, 0), (0, 1.02, 0)), 'chest': ((0, 1.04, 0), (0, 1.36, 0)), 'head': ((0, 1.44, 0), (0, 1.68, 0))}
for s, f in (('L', lambda p: np.asarray(p, float)), ('R', mir)):
    SEG['uarm' + s] = (f(SH), f(EL))
    SEG['farm' + s] = (f(EL), f(WR))
    SEG['thigh' + s] = (f(HIP), f(KNEE))
    SEG['shin' + s] = (f(KNEE), f(ANK))
    SEG['foot' + s] = (f([0.105, 0.07, -0.08]), f([0.105, 0.05, 0.16]))
    SEG['pole' + s] = (f(WR + dirn * 0.06), f(WR + dirn * 0.06 + np.array([0, -1.0, 0])))
SEG = {k: (np.asarray(a, float), np.asarray(b, float)) for k, (a, b) in SEG.items()}


def cone(P, a, b, ra, rb, flat=None):
    """Distance to a rod between a and b whose thickness changes; flat squashes it: (scale x, y, z)."""
    a, b = np.asarray(a, float), np.asarray(b, float)
    if flat is not None:
        f = np.asarray(flat, float)
        P, a, b = P / f, a / f, b / f
    ab = b - a
    t = np.clip(((P - a) @ ab) / (ab @ ab), 0, 1)
    d = np.linalg.norm(P - a - t[..., None] * ab, axis=-1) - (ra + (rb - ra) * t)
    return d * (min(flat) if flat is not None else 1), t


def ball(P, c, r):
    r = np.broadcast_to(np.asarray(r, float), (3,))
    q = (P - np.asarray(c, float)) / r
    k = np.linalg.norm(q, axis=-1)
    return (k - 1) * r.min()


def join(a, b, k):
    h = np.clip(0.5 + 0.5 * (b - a) / k, 0, 1)
    return b + (a - b) * h - k * h * (1 - h)


def cut(a, b, k):
    return -join(-a, -b, k)


def puff(t, n, depth):
    """Padding between quilting lines along a rod."""
    return depth * (1 - np.abs(np.sin(t * n * math.pi)) ** 0.6)


def both(P, f):
    return np.minimum(f(P, 1), f(P * np.array([-1, 1, 1]), 1))


# ---- The clothes. Each gives a distance field; bones it may follow; how its threads lie ------------------------

def jacket(P):
    # A short padded jacket: broad shoulders, and a hem that stands out over the hips.
    d, t = cone(P, (0, 0.88, -0.005), (0, 1.29, -0.005), 0.196, 0.184, (1.0, 1, 0.84))
    d = d + puff(t, 4, 0.016)
    d2, _ = cone(P, (0, 1.31, -0.01), (0, 1.405, 0.0), 0.165, 0.098, (1.0, 1, 0.84))
    d = join(d, d2, 0.05)
    band, _ = cone(P, (0, 0.815, -0.004), (0, 0.852, -0.004), 0.207, 0.207, (1.0, 1, 0.86))
    d = join(d, band, 0.012)
    Q = P.copy()
    Q[..., 0] = np.abs(Q[..., 0])
    d = join(d, ball(Q, SH + [0.0, 0.0, 0.0], (0.094, 0.090, 0.092)), 0.05)
    a, t = cone(Q, SH, EL, 0.086, 0.076)
    a = a + puff(t, 3, 0.012)
    b, t = cone(Q, EL, WR - dirn * 0.015, 0.077, 0.064)
    b = b + puff(t, 3, 0.011)
    d = join(d, join(a, b, 0.025), 0.04)
    # open hem
    return cut(d, 0.782 - P[..., 1], 0.012)


def collar(P):
    d, t = cone(P, (0, 1.385, 0.0), (0, 1.445, 0.012), 0.105, 0.098, (1, 1, 0.95))
    return d


def trousers(P):
    # Loose cloth that hangs from the hips, folds behind the knee and gathers over the boot.
    Q = P.copy()
    Q[..., 0] = np.abs(Q[..., 0])
    d, _ = cone(P, (0, 0.90, -0.012), (0, 0.98, -0.005), 0.142, 0.130, (1, 1, 0.88))
    a, t = cone(Q, HIP + [0.002, -0.03, -0.004], KNEE, 0.098, 0.076)
    b, u = cone(Q, KNEE, ANK + [0, 0.13, 0], 0.076, 0.084)
    back = np.clip(-(Q[..., 2] - 0.0) / 0.05, 0, 1)
    a = a + 0.005 * np.sin(t * 26) * np.clip(t * 3 - 1.9, 0, 1) * back
    b = b + 0.006 * np.sin(u * 19) * np.clip(u * 3 - 1.2, 0, 1)
    d = join(d, join(a, b, 0.03), 0.040)
    return d


def boots(P):
    Q = P.copy()
    Q[..., 0] = np.abs(Q[..., 0])
    shaft, t = cone(Q, (0.105, 0.10, -0.03), (0.105, 0.285, 0.012), 0.074, 0.082, (0.95, 1, 1.08))
    foot, _ = cone(Q, (0.105, 0.078, -0.075), (0.105, 0.066, 0.125), 0.068, 0.056, (0.92, 1, 1))
    d = join(shaft, foot, 0.045)
    for y in (0.13, 0.19, 0.25):
        band = np.abs((Q[..., 1] - y) - 0.2 * Q[..., 2]) - 0.009
        d = np.where(band < 0.004, d - 0.006 * np.clip(1 - band / 0.004, 0, 1).clip(0, 1), d)
    d = cut(d, 0.028 - Q[..., 1], 0.012)
    return cut(d, Q[..., 1] - 0.30 - 0.1 * Q[..., 2], 0.012)


def mitts(P):
    Q = P.copy()
    Q[..., 0] = np.abs(Q[..., 0])
    h = WR + dirn * 0.055
    d, _ = cone(Q, WR - dirn * 0.02, WR + dirn * 0.02, 0.052, 0.054)
    d = join(d, ball(Q, h + [0, 0, 0.01], (0.066, 0.072, 0.068)), 0.03)
    t, _ = cone(Q, h + [-0.03, 0.02, 0.045], h + [-0.012, -0.022, 0.066], 0.022, 0.020)
    return join(d, t, 0.018)


HC = np.array([0, 1.575, 0.012])


BIG, NECK = 1.26, np.array([0, 1.43, 0.004])  # heads are drawn life-size below and then enlarged about the neck


def big(f):
    return lambda P: f((P - NECK) / BIG + NECK) * BIG


def head(P):
    d = ball(P, HC, (0.130, 0.150, 0.138))
    d = join(d, ball(P, HC + [0, -0.075, 0.035], (0.092, 0.075, 0.092)), 0.05)
    d = join(d, ball(P, HC + [0, -0.030, 0.142], (0.020, 0.023, 0.026)), 0.016)
    # ears
    Q = P.copy()
    Q[..., 0] = np.abs(Q[..., 0])
    d = join(d, ball(Q, HC + [0.130, -0.012, -0.012], (0.020, 0.034, 0.024)), 0.010)
    n, _ = cone(P, (0, 1.37, -0.01), (0, 1.48, 0), 0.056, 0.058)
    return join(d, n, 0.03)


def lens(P):
    d = ball(P, HC + [0, 0.018, 0.012], (0.140, 0.120, 0.150))
    y = P[..., 1] - HC[1] - 0.020
    d = cut(d, np.abs(y) - 0.040, 0.02)
    d = cut(d, 0.045 - (P[..., 2] - HC[2]) - 0.25 * np.abs(P[..., 0]) * 0, 0.02)
    # a dip over the nose
    d = cut(d, -(np.hypot(P[..., 0], y + 0.052) - 0.030), 0.012)
    return d


def strap(P):
    d = ball(P, HC + [0, 0.018, 0.0], (0.143, 0.145, 0.150))
    d = np.maximum(d, -ball(P, HC + [0, 0.018, 0.0], (0.128, 0.130, 0.135)))
    d = cut(d, np.abs(P[..., 1] - HC[1] - 0.024) - 0.018, 0.008)
    return cut(d, (P[..., 2] - HC[2]) - 0.08, 0.01)


def beanie(P):
    d = ball(P, HC + [0, 0.045, -0.012], (0.150, 0.150, 0.155))
    d = cut(d, (HC[1] + 0.062 + 0.10 * (P[..., 2] - HC[2])) - P[..., 1], 0.02)
    a = HC + np.array([0, 0.070, -0.004])
    q = P - a
    q[..., 1] -= 0.10 * q[..., 2]
    ring = np.hypot(np.hypot(q[..., 0], q[..., 2] * 0.97) - 0.142, q[..., 1] * 0.62) - 0.020
    return join(d, ring, 0.012)


def pompom(P):
    c = HC + [0, 0.225, -0.018]
    n = 0.007 * np.sin(P[..., 0] * 190) * np.sin(P[..., 1] * 190) * np.sin(P[..., 2] * 190)
    return ball(P, c, 0.056) + n


def flaps(P):
    """A trapper's hat."""
    d = ball(P, HC + [0, 0.050, -0.01], (0.152, 0.138, 0.156))
    d = cut(d, (HC[1] + 0.06) - P[..., 1], 0.02)
    Q = P.copy()
    Q[..., 0] = np.abs(Q[..., 0])
    e, _ = cone(Q, HC + [0.137, 0.06, -0.012], HC + [0.128, -0.07, 0.0], 0.046, 0.040, (0.5, 1, 1))
    d = join(d, e, 0.02)
    f, _ = cone(Q, HC + [0.0, 0.098, 0.135], HC + [0.075, 0.095, 0.112], 0.034, 0.030, (1, 1, 0.55))
    return join(d, f, 0.012)


def helmet(P):
    d = ball(P, HC + [0, 0.030, -0.014], (0.158, 0.160, 0.168))
    front = np.maximum(P[..., 2] - HC[2] - 0.045, -(P[..., 1] - HC[1] - 0.066))
    d = cut(d, (HC[1] - 0.065) - P[..., 1], 0.02)
    window = np.maximum(0.035 - (P[..., 2] - HC[2]), P[..., 1] - HC[1] - 0.068)
    d = cut(d, -window, 0.02)
    for s in (-0.045, 0.045):
        ridge = np.abs(P[..., 0] - s) - 0.010
        d = np.where((ridge < 0) & (P[..., 1] > HC[1] + 0.09), d + 0.007, d)
    return d


def tassel(P):
    """A long stocking cap that hangs back."""
    d = ball(P, HC + [0, 0.045, -0.012], (0.150, 0.150, 0.155))
    d = cut(d, (HC[1] + 0.062 + 0.10 * (P[..., 2] - HC[2])) - P[..., 1], 0.02)
    pts = [HC + [0, 0.14, -0.05], HC + [0, 0.18, -0.14], HC + [0, 0.13, -0.23], HC + [0, 0.02, -0.275]]
    rr = [0.105, 0.075, 0.050, 0.030]
    for i in range(3):
        c, _ = cone(P, pts[i], pts[i + 1], rr[i], rr[i + 1])
        d = join(d, c, 0.03)
    d = join(d, ball(P, HC + [0, -0.03, -0.28], 0.040), 0.008)
    return d


# name: (field, bones, box, grid size, triangles, cloth, threads per metre around/along, part number)
SATIN, KNIT, LINEN, FLEECE = 0, 1, 2, 3
arms = ['uarmL', 'farmL', 'uarmR', 'farmR']
PARTS = [
    ('jacket', jacket, ['pelvis', 'chest'] + arms, 0.0115, 3000, SATIN, 0),
    ('collar', collar, ['chest'], 0.011, 220, KNIT, 1),
    ('trousers', trousers, ['pelvis', 'thighL', 'shinL', 'thighR', 'shinR'], 0.0115, 1900, LINEN, 2),
    ('boots', boots, ['footL', 'footR', 'shinL', 'shinR'], 0.010, 1000, SATIN, 3),
    ('mitts', mitts, ['farmL', 'farmR'], 0.009, 700, KNIT, 4),
    ('head', big(head), ['head', 'chest'], 0.0100, 1100, LINEN, 5),
    ('lens', big(lens), ['head'], 0.008, 320, SATIN, 6),
    ('strap', big(strap), ['head'], 0.0065, 380, SATIN, 7),
    ('beanie', big(beanie), ['head'], 0.0095, 700, KNIT, 8),
    ('pompom', big(pompom), ['head'], 0.0070, 700, FLEECE, 9),
    ('flaps', big(flaps), ['head'], 0.0095, 700, FLEECE, 8),
    ('helmet', big(helmet), ['head'], 0.0095, 800, SATIN, 8),
    ('tassel', big(tassel), ['head'], 0.0095, 800, KNIT, 8),
]
BOX = {'jacket': ((-0.62, 0.72, -0.25), (0.62, 1.50, 0.24)), 'trousers': ((-0.26, 0.10, -0.2), (0.26, 1.10, 0.2)),
       'boots': ((-0.22, 0.0, -0.2), (0.22, 0.36, 0.24)), 'mitts': ((-0.62, 0.78, -0.12), (0.62, 1.06, 0.13)),
       'collar': ((-0.15, 1.24, -0.15), (0.15, 1.58, 0.16))}


def field(f, p, h=8e-4):
    g = np.zeros_like(p)
    for k in range(3):
        e = np.zeros(3)
        e[k] = h
        g[:, k] = f((p + e).copy()) - f((p - e).copy())
    return g / np.maximum(np.linalg.norm(g, axis=1), 1e-9)[:, None]


def to_bone(p, name):
    a, b = SEG[name]
    ab = b - a
    t = np.clip(((p - a) @ ab) / (ab @ ab), 0, 1)
    return np.linalg.norm(p - a - t[:, None] * ab, axis=1)


def sew(name, f, bones, g, tris):
    lo, hi = BOX.get(name, ((-0.30, 1.28, -0.42), (0.30, 2.02, 0.30)))
    ax = [np.arange(l, h, g) for l, h in zip(lo, hi)]
    P = np.stack(np.meshgrid(*ax, indexing='ij'), -1)
    v, t, _, _ = marching_cubes(f(P), 0, spacing=(g, g, g))
    v = v + np.array(lo)
    r = 1 - tris / len(t)
    if r > 0:
        v, t = fast_simplification.simplify(v.astype(np.float32), t.astype(np.int32), target_reduction=r)
    v = v.astype(float)
    n = field(f, v)
    for _ in range(2):  # settle onto the true surface
        v -= n * f(v.copy())[:, None] * 0.7
        n = field(f, v)
    fn = np.cross(v[t[:, 1]] - v[t[:, 0]], v[t[:, 2]] - v[t[:, 0]])
    if (fn * n[t[:, 0]]).sum() < 0:
        t = t[:, ::-1]
    return v, n, t


def bind(v, bones, soft=0.028):
    d = np.stack([to_bone(v, b) for b in bones], 1)
    # what counts is how near the skin of a limb is: the trunk is twice as thick as an arm
    d -= np.array([0.165 if b in ('pelvis', 'chest') and 'uarmL' in bones else 0.08 for b in bones])
    # a limb never follows the other side
    for i, b in enumerate(bones):
        if b[-1] == 'L' and b != 'pelvis':
            d[v[:, 0] < -0.0, i] += 1
        if b[-1] == 'R':
            d[v[:, 0] > 0.0, i] += 1
    w = np.exp(-(d - d.min(1, keepdims=True)) / soft)
    o = np.argsort(-w, 1)[:, :3]
    if o.shape[1] < 3:
        o = np.concatenate([o, np.repeat(o[:, :1], 3 - o.shape[1], 1)], 1)
        ww = np.take_along_axis(w, o, 1)
        ww[:, len(bones):] = 0
    else:
        ww = np.take_along_axis(w, o, 1)
    ww /= ww.sum(1, keepdims=True)
    return np.array([J[b] for b in bones])[o], ww


def hem(v, ids, w):
    """The lower edge of the jacket is carried along by the thighs, evenly from one to the other."""
    k = np.clip((0.98 - v[:, 1]) / 0.16, 0, 1)
    k = k * k * (3 - 2 * k) * 0.80 * (np.abs(v[:, 0]) < 0.27)
    left = np.clip(0.5 + v[:, 0] / 0.22, 0, 1)
    left = left * left * (3 - 2 * left)
    low = k > 0.01
    ids[low] = [J['pelvis'], J['thighL'], J['thighR']]
    w[low] = np.stack([1 - k, k * left, k * (1 - left)], 1)[low]
    return ids, w


def wrap(v, n, t, bones, cloth, k_round):
    """Threads run round the limb the cloth covers: u round it, v along it."""
    d = np.stack([to_bone(v, b) for b in bones], 1)
    fd = np.stack([d[t[:, k]] for k in range(3)]).mean(0)
    side = v[t].mean(1)[:, 0]
    for i, b in enumerate(bones):
        if b[-1] == 'L':
            fd[side < 0, i] += 1
        if b[-1] == 'R':
            fd[side > 0, i] += 1
    own = fd.argmin(1)
    out, index, tri = [], {}, []
    for f, face in enumerate(t):
        b = bones[own[f]]
        a, e = SEG[b]
        ax = (e - a) / np.linalg.norm(e - a)
        if b.startswith('foot'):
            ax = np.array([0, 1.0, 0])
        if ax[1] < 0:
            ax = -ax
        ref = np.array([0, 0, -1.0])
        ref = ref - ax * (ref @ ax)
        ref /= np.linalg.norm(ref)
        oth = np.cross(ax, ref)
        an = []
        for c in face:
            q = v[c] - a
            an.append(math.atan2(q @ oth, q @ ref) / (2 * math.pi))
        for k in (1, 2):
            while an[k] - an[0] > 0.5:
                an[k] -= 1
            while an[k] - an[0] < -0.5:
                an[k] += 1
        row = []
        for k, c in enumerate(face):
            al = (v[c] - a) @ ax
            T = np.cross(ax, n[c])
            L = np.linalg.norm(T)
            T = T / L if L > 0.15 else oth - n[c] * (oth @ n[c])
            T = T / max(1e-6, np.linalg.norm(T))
            key = (int(c), round(an[k], 3), b)
            if key not in index:
                index[key] = len(out)
                out.append((c, an[k] * k_round, al, T))
            row.append(index[key])
        tri.append(row)
    return out, np.array(tri)


def main(path):
    verts, tris, ranges = [], [], []
    for name, f, bones, g, count, cloth, part in PARTS:
        v, n, t = sew(name, f, bones, g, count)
        ids, w = bind(v, bones)
        if name == 'jacket':
            ids, w = hem(v, ids, w)
        around = {SATIN: 2, KNIT: 4, LINEN: 3, FLEECE: 3}[cloth]
        out, tr = wrap(v, n, t, bones, cloth, around)
        base = len(verts)
        first = sum(len(x) for x in tris) * 3
        for c, u, al, T in out:
            verts.append([*v[c], *n[c], *T, u, al, part + cloth * 16, ids[c][0] + ids[c][1] * 16 + ids[c][2] * 256,
                          w[c][0], w[c][1]])
        tris.append(tr + base)
        ranges.append((name, first, len(tr) * 3))
        print(name, len(v), len(tr))
    V, T = np.array(verts, '<f4'), np.concatenate(tris).astype('<i4')
    joints = np.array([SEG[b][0] for b in BONES], '<f4')
    txt = ';'.join('%s,%d,%d' % r for r in ranges).encode()
    raw = joints.tobytes() + V.tobytes() + T.tobytes()
    with open(path, 'wb') as o:
        o.write(struct.pack('<4i', len(V), T.size, len(txt), len(raw)) + txt + zlib.compress(raw, 9))
    print(len(V), 'corners', T.size // 3, 'triangles')


if __name__ == '__main__':
    main(sys.argv[1])
