"""Makes assets/people.bin: the bodies one sees through. Usage: people.py <male.json> <female.json> assets/people.bin
The json files hold every part of npm open-anatomy-3d (CC BY 4.0, after BodyParts3D, The Database Center for Life Science) as {name: {V, F}}; see README.
Kept for each corner: place, way out, stuff, half the thickness of the stuff behind it, and two bones with a weight. An X-ray darkens with the way through
the stuff, and half the thickness times how squarely one looks at the surface, added up over all surfaces, is just that way for anything round."""
import json, struct, sys
import numpy as np, trimesh, fast_simplification
from scipy.sparse import coo_matrix
from scipy.sparse.csgraph import connected_components

B = {n: i for i, n in enumerate('PELVIS SPINE CHEST NECK HEAD CLAV_L ARM_L FORE_L HAND_L FING_L CLAV_R ARM_R FORE_R HAND_R FING_R THIGH_L SHIN_L FOOT_L THIGH_R SHIN_R FOOT_R'.split())}
N = 21
FLESH, BONE, TOOTH, ORGAN, HEART, GUT, BLADDER, BRAIN = range(8)
# part: bone, stuff, triangles kept
PARTS = {'skull': ('HEAD', BONE, 1500), 'mandible': ('HEAD', BONE, 300), 'teeth': ('HEAD', TOOTH, 260), 'brain': ('HEAD', BRAIN, 200), 'spine_cervical': ('NECK', BONE, 360), 'spine_thoracic': ('CHEST', BONE, 620),
         'spine_lumbar': ('SPINE', BONE, 420), 'sternum': ('CHEST', BONE, 90), 'ribs_l': ('CHEST', BONE, 1150), 'ribs_r': ('CHEST', BONE, 1150), 'pelvis': ('PELVIS', BONE, 560),
         'heart': ('CHEST', HEART, 180), 'stomach': ('SPINE', GUT, 200), 'bladder': ('PELVIS', BLADDER, 120), 'lung_l': ('CHEST', ORGAN, 160), 'lung_r': ('CHEST', ORGAN, 160)}
for s in 'LR':
    k = '_' + s.lower()
    PARTS.update({'clavicle' + k: ('CLAV_' + s, BONE, 80), 'scapula' + k: ('CLAV_' + s, BONE, 200), 'humerus' + k: ('ARM_' + s, BONE, 200), 'forearm' + k: ('FORE_' + s, BONE, 260), 'hand' + k: ('HAND_' + s, BONE, 560),
                  'femur' + k: ('THIGH_' + s, BONE, 240), 'patella' + k: ('SHIN_' + s, BONE, 50), 'lower_leg' + k: ('SHIN_' + s, BONE, 260), 'foot' + k: ('FOOT_' + s, BONE, 480)})


def outer(V, F):
    """the outside of the skin, which comes as nested sheets: fill a grid from without and take what stays dry"""
    from scipy import ndimage as nd; from skimage.measure import marching_cubes
    g = .0035; m = trimesh.Trimesh(V, F, process=False); p, _ = trimesh.sample.sample_surface(m, 2500000, seed=1); lo = p.min(0) - 6 * g; n = np.ceil((p.max(0) - lo) / g).astype(int) + 7; S = np.zeros(n, bool); S[tuple(((p - lo) / g).round().astype(int).T)] = True
    w = nd.binary_dilation(S, iterations=1); l, _ = nd.label(~w); dry = l != l[0, 0, 0]; dry = nd.binary_erosion(dry, iterations=1); f = nd.gaussian_filter(dry.astype(np.float32), .9)
    v, t, _, _ = marching_cubes(f, .45); m = trimesh.Trimesh(v * g + lo, t); c = m.split(only_watertight=False); m = max(c, key=lambda q: len(q.faces)); return np.asarray(m.vertices), np.asarray(m.faces)


def small(V, F, n):
    u, ix = np.unique(np.round(V, 5), axis=0, return_inverse=True); F = ix.reshape(-1)[F]; F = F[(F[:, 0] != F[:, 1]) & (F[:, 1] != F[:, 2]) & (F[:, 0] != F[:, 2])]
    big = trimesh.Trimesh(u, F, process=False); trimesh.repair.fix_normals(big, multibody=True)
    if len(F) <= n: v, f = big.vertices, big.faces
    else: v, f = fast_simplification.simplify(np.asarray(big.vertices, np.float32), np.asarray(big.faces, np.int32), target_count=n, agg=4)
    m = trimesh.Trimesh(v, f, process=True); return m, big


def half(m, big, most):
    """half the way from each corner through the stuff to the other side"""
    o = m.vertices - m.vertex_normals * 2e-4; loc, ray, _ = big.ray.intersects_location(o, -m.vertex_normals, multiple_hits=True); d = np.full(len(o), np.nan)
    if len(loc):
        q = np.linalg.norm(loc - o[ray], axis=1); ok = q > 4e-4; q, ray = q[ok], ray[ok]
        for r, x in zip(ray[np.argsort(-q)], np.sort(q)[::-1]): d[r] = x
    d = np.where(np.isfinite(d), d, np.nanmedian(d) if np.isfinite(d).any() else .004); d = np.minimum(d, most) / 2
    a = m.vertex_adjacency_graph if False else None; e = m.edges_unique; w = np.ones(len(d)); s = d.copy()
    for _ in range(2):
        s2 = s.copy(); w = np.ones(len(d)); np.add.at(s2, e[:, 0], s[e[:, 1]]); np.add.at(s2, e[:, 1], s[e[:, 0]]); np.add.at(w, e[:, 0], 1); np.add.at(w, e[:, 1], 1); s = s2 / w
    return s


def joints(P, female):
    c = lambda n: P[n].mean(0); J = np.zeros((N, 3)); box = lambda n: (P[n].min(0), P[n].max(0))
    J[B['PELVIS']] = [0, box('pelvis')[0][1] + .115, -.03]; J[B['SPINE']] = [0, box('spine_lumbar')[0][1] + .05, -.03]; J[B['CHEST']] = [0, box('spine_thoracic')[0][1] + .01, -.045]
    J[B['NECK']] = [0, box('spine_cervical')[0][1] + .015, -.05]; J[B['HEAD']] = [0, box('spine_cervical')[1][1] - .012, -.03]
    for s in 'LR':
        k = '_' + s.lower(); g = 1 if s == 'L' else -1; end = lambda n, top, q=.012: P[n][(P[n][:, 1] > box(n)[1][1] - q) if top else (P[n][:, 1] < box(n)[0][1] + q)].mean(0)
        J[B['CLAV_' + s]] = [.03 * g, box('clavicle' + k)[0][1] + .01, .02]; J[B['ARM_' + s]] = end('humerus' + k, True, .03); J[B['FORE_' + s]] = end('humerus' + k, False, .015); J[B['HAND_' + s]] = end('forearm' + k, False, .008)
        h = P['hand' + k]; hh = box('hand' + k); q = hh[1][1] - .092 * (hh[1][1] - hh[0][1]) / .16; J[B['FING_' + s]] = h[np.abs(h[:, 1] - q) < .006].mean(0)
        f = P['femur' + k]; J[B['THIGH_' + s]] = [f[f[:, 1] > box('femur' + k)[1][1] - .03].mean(0)[0] * .9, box('femur' + k)[1][1] - .02, -.024]; J[B['SHIN_' + s]] = end('femur' + k, False, .02); J[B['FOOT_' + s]] = end('lower_leg' + k, False, .02)
    return J


SEG = [('PELVIS', 'SPINE'), ('SPINE', 'CHEST'), ('CHEST', 'NECK'), ('NECK', 'HEAD')] + [(a + s, b + s) for s in ('_L', '_R') for a, b in (('CLAV', 'ARM'), ('ARM', 'FORE'), ('FORE', 'HAND'), ('HAND', 'FING'), ('THIGH', 'SHIN'), ('SHIN', 'FOOT'))]


def trunk(V, F, J):
    """head, neck and body from the scan; arms and legs are cut off, they get round flesh of their own that bends well"""
    x, y = np.abs(V[:, 0]), V[:, 1]; sh = J[B['ARM_L']]; hip = J[B['THIGH_L']]; keep = (y > hip[1] - .05) & (x < np.where(y < sh[1] + .02, abs(sh[0]) - .012, abs(sh[0]) + .03)); f = F[keep[F].any(1) & (x[F] < abs(sh[0]) + .03).all(1)]; low = hip[1] - .05; V[(y < low) & np.isin(np.arange(len(V)), f), 1] = low; keep |= y < low
    e = np.sqrt(np.clip(1 - (np.clip(hip[1] + .055 - V[:, 1], 0, None) / .11) ** 2, .02, 1)); t = V[:, 1] < sh[1] - .3; V[t, 2] = -.03 + (V[t, 2] + .03) * e[t]     # and the seat is round
    return f[keep[f].all(1) & ~(V[f][:, :, 1] <= low).all(1)]     # the cut edge is pulled level


def trunk_weights(V, J):
    chain = ['PELVIS', 'SPINE', 'CHEST', 'NECK', 'HEAD']; h = [J[B[k]][1] for k in chain[1:]]; soft = [.05, .05, .03, .03]; i = np.zeros((len(V), 2), int); w = np.zeros((len(V), 2)); w[:, 0] = 1; y = V[:, 1]
    for k, (q, s) in enumerate(zip(h, soft)):
        up = y > q + s; mid = (y > q - s) & ~up; i[up] = B[chain[k + 1]]; f = np.clip((y - q + s) / (2 * s), 0, 1); i[mid, 0] = B[chain[k]]; i[mid, 1] = B[chain[k + 1]]; w[mid, 0] = 1 - f[mid]; w[mid, 1] = f[mid]
    return i, w


def tube(pts, n=12):
    """flesh round a limb: rings of (place, half width across, half width front to back, bone, bone, share)"""
    P = np.array([p[0] for p in pts], float); V, I, W, H, Nn, F = [], [], [], [], [], []
    for k, (p, a, b, i, j, w) in enumerate(pts):
        d = P[min(k + 1, len(P) - 1)] - P[max(k - 1, 0)]; d /= np.linalg.norm(d); u = np.cross(d, [0, 0, 1.]); u /= np.linalg.norm(u); v = np.cross(u, d)
        for q in range(n):
            t = 2 * np.pi * q / n; c, s = np.cos(t), np.sin(t); V.append(np.array(p) + u * c * a + v * s * b); m = u * c / max(a, 1e-3) + v * s / max(b, 1e-3); Nn.append(m / np.linalg.norm(m)); I.append((i, j)); W.append((w, 1 - w)); H.append((a + b) / 2)
            if k: o = (k - 1) * n; r = (q + 1) % n; F += [(o + q, o + r, o + n + r), (o + q, o + n + r, o + n + q)]
    return np.array(V), np.array(Nn), np.array(H), np.array(I), np.array(W, float), np.array(F)


def limbs(J, k):
    """arms and legs; k: how slim"""
    o = []; mix = lambda a, b, t: J[B[a]] * (1 - t) + J[B[b]] * t
    for s in ('_L', '_R'):
        g = 1 if s == '_L' else -1; A, E, H, G = 'ARM' + s, 'FORE' + s, 'HAND' + s, 'FING' + s; b = B; tip = J[B[G]] + (J[B[G]] - J[B[H]]) * [.6, .85, .6]
        o.append(tube([(mix(A, E, -.14), .012, .014, b[A], b[A], 1), (mix(A, E, -.10), .036 * k, .040 * k, b[A], b[A], 1), (mix(A, E, .03), .052 * k, .056 * k, b[A], b[A], 1), (mix(A, E, .25), .049 * k, .052 * k, b[A], b[A], 1), (mix(A, E, .55), .044 * k, .050 * k, b[A], b[A], 1), (mix(A, E, .85), .038 * k, .040 * k, b[A], b[E], .8),
            (mix(A, E, 1), .037 * k, .038 * k, b[A], b[E], .5), (mix(E, H, .13), .040 * k, .042 * k, b[E], b[A], .85), (mix(E, H, .35), .040 * k, .042 * k, b[E], b[E], 1), (mix(E, H, .7), .031 * k, .031 * k, b[E], b[E], 1), (mix(E, H, .95), .026 * k, .024 * k, b[E], b[H], .8),
            (mix(H, G, .15), .024 * k, .033 * k, b[H], b[H], 1), (mix(H, G, .6), .020 * k, .043 * k, b[H], b[H], 1), (mix(H, G, 1), .017 * k, .043 * k, b[H], b[G], .5), (J[b[G]] * .5 + tip * .5, .013, .036 * k, b[G], b[G], 1), (tip, .006, .018, b[G], b[G], 1)]))
        T, S, X = 'THIGH' + s, 'SHIN' + s, 'FOOT' + s; bk = np.array([0, 0, -1.])
        o.append(tube([(mix(T, S, -.13), .016, .020, b[T], b['PELVIS'], .8), (mix(T, S, -.105) + bk * .006, .046 * k, .056 * k, b[T], b['PELVIS'], .85), (mix(T, S, -.05) + bk * .012, .068 * k, .084 * k, b[T], b['PELVIS'], .9), (mix(T, S, .05) + bk * .012, .078 * k, .092 * k, b[T], b[T], 1), (mix(T, S, .25), .076 * k, .085 * k, b[T], b[T], 1), (mix(T, S, .55), .066 * k, .072 * k, b[T], b[T], 1), (mix(T, S, .85), .055 * k, .057 * k, b[T], b[S], .85),
            (mix(T, S, 1) - bk * .008, .052 * k, .056 * k, b[T], b[S], .5), (mix(S, X, .12) + bk * .012, .050 * k, .054 * k, b[S], b[T], .85), (mix(S, X, .32) + bk * .022, .053 * k, .060 * k, b[S], b[S], 1), (mix(S, X, .6) + bk * .014, .041 * k, .046 * k, b[S], b[S], 1), (mix(S, X, .9), .032 * k, .036 * k, b[S], b[X], .85), (mix(S, X, 1.02), .033, .042, b[X], b[S], .7)]))
        f = J[B[X]]; q = [(f + [0, .02, -.055], .012, .015), (f + [0, .0, -.045], .028, .034), (f + [0, -.012, 0], .034, .042), (f + [.004 * g, -.026, .06], .040, .030), (f + [.006 * g, -.036, .115], .043, .021), (f + [.006 * g, -.044, .160], .036, .014), (f + [.004 * g, -.048, .185], .012, .006)]
        V, F = [], []; I = []; n = 12; Nn, H2 = [], []
        for r, (p, a, c) in enumerate(q):
            for t in range(n): u = 2 * np.pi * t / n; V.append(p + np.array([np.cos(u) * a, max(np.sin(u) * c, -(p[1] - .006)), 0])); m = np.array([np.cos(u) / a, np.sin(u) / c, 0]); Nn.append(m / np.linalg.norm(m)); H2.append((a + c) / 2); I.append((b[X], b[X]))
            if r: z = (r - 1) * n; F += [t for e in range(n) for t in ((z + e, z + (e + 1) % n, z + n + (e + 1) % n), (z + e, z + n + (e + 1) % n, z + n + e))]
        o.append((np.array(V), np.array(Nn), np.array(H2), np.array(I), np.tile([1., 0], (len(V), 1)), np.array(F)))
    return o


def person(path, name):
    d = json.load(open(path)); P = {k: np.array(v['V']).reshape(-1, 3) for k, v in d.items()}; F = {k: np.array(v['F']).reshape(-1, 3) for k, v in d.items()}; J = joints(P, name == 'female')
    pos, nor, mat, hal, bi, bw, tri = [], [], [], [], [], [], []; o = 0
    def put(m, mt, h, i, w):
        nonlocal o; pos.append(m.vertices); nor.append(m.vertex_normals); mat.append(np.full(len(m.vertices), mt)); hal.append(h); bi.append(i); bw.append(w); tri.append(m.faces + o); o += len(m.vertices)
    V, f = outer(P['skin'], F['skin']); m, big = small(V, f, 5200); h = half(m, big, .30); m = trimesh.Trimesh(m.vertices, trunk(m.vertices, m.faces, J), process=False); u = np.unique(m.faces); h = h[u]; m = trimesh.Trimesh(m.vertices[u], np.searchsorted(u, m.faces), process=False); i, w = trunk_weights(m.vertices, J); put(m, FLESH, h, i, w)
    for v, nn, hh, i, w, t in limbs(J, .88 if name == 'female' else 1.): pos.append(v); nor.append(nn); mat.append(np.full(len(v), FLESH)); hal.append(hh); bi.append(i); bw.append(w); tri.append(t + o); o += len(v)
    for k, (b, mt, n) in PARTS.items():
        if k not in P: print('missing', k); continue
        m, big = small(P[k], F[k], n); c = len(m.vertices); i = np.full((c, 2), B[b]); w = np.tile([1., 0], (c, 1)); y = m.vertices[:, 1]
        if k[:5] == 'hand_': i[y < J[B['FING_' + k[-1].upper()]][1]] = B['FING_' + k[-1].upper()]
        if k == 'spine_lumbar': i[:, 1] = B['PELVIS']; q = np.clip((y - y.min()) / .05, 0, 1); w = np.stack([q, 1 - q], 1)
        if k == 'spine_thoracic': i[:, 1] = B['SPINE']; q = np.clip((y - y.min()) / .05, 0, 1); w = np.stack([q, 1 - q], 1)
        put(m, mt, half(m, big, .08 if mt == BONE else .06), i, w)
    pos, nor, mat, hal, bi, bw, tri = [np.concatenate(x) for x in (pos, nor, mat, hal, bi, bw, tri)]; nz = np.linalg.norm(nor, axis=1) > .5; nor[~nz] = [0, 0, 1]
    print(name, len(pos), 'corners', len(tri), 'triangles; half mm', {int(q): float(np.round(np.median(hal[mat == q]) * 1000, 1)) for q in np.unique(mat)}); print(np.round(J, 3).tolist())
    low = pos[:, 1].min(); pos = pos - [0, low, 0]; J = J - [0, low, 0]
    return name.encode().ljust(8, b' ') + struct.pack('>HH', len(pos), len(tri)) + J.astype('>f4').tobytes() + np.round(pos * 12000).astype('>i2').tobytes() + np.round(nor * 127).astype('i1').tobytes() + mat.astype('u1').tobytes() + np.minimum(65535, np.round(hal * 200000)).astype('>u2').tobytes() + bi.astype('u1').tobytes() + np.round(bw[:, 0] * 255).astype('u1').tobytes() + tri.astype('>u2').tobytes()


out = [person(sys.argv[1], 'male'), person(sys.argv[2], 'female')]
open(sys.argv[3], 'wb').write(struct.pack('>H', 2) + b''.join(out)); print(sum(map(len, out)))
