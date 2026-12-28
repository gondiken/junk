"""Makes assets/people.bin: every person of the game as a plain body with bones, the drawing on the face and how the face moves. The game paints over it.
Usage: people.py <folder with MakeHuman's CC0 data in mh/, and mh/coat_REST*.npz made by body/cloth.py> assets/people.bin [names]

Bodies come from MakeHuman's public-domain (CC0) base mesh and targets. Clothes are cut and draped once on the hero (body/cloth.py) and fitted to everybody else.
"""
import sys, struct, os
ROOT = os.path.abspath(sys.argv[1]); OUT = os.path.abspath(sys.argv[2]); sys.path.insert(0, os.path.join(os.path.dirname(os.path.abspath(__file__)), 'body')); os.chdir(ROOT)
import bpy, numpy as np, cv2, mh, face, mesh, hair, headpaint as hp
from scipy.spatial import cKDTree
from mathutils.bvhtree import BVHTree
from mathutils import Vector

BONES = ['pelvis', 'spine', 'chest', 'neck', 'head', 'clavL', 'armL', 'foreL', 'handL', 'fingL', 'clavR', 'armR', 'foreR', 'handR', 'fingR',
         'thighL', 'shinL', 'footL', 'thighR', 'shinR', 'footR', 'flapFL', 'flapFR', 'flapBL', 'flapBR', 'tail']
BI = {b: i for i, b in enumerate(BONES)}
HEAD = {'pelvis': 'spine05', 'spine': 'spine04', 'chest': 'spine02', 'neck': 'neck01', 'head': 'head', 'clavL': 'clavicle.L', 'armL': 'upperarm01.L',
        'foreL': 'lowerarm01.L', 'handL': 'wrist.L', 'fingL': 'finger3-1.L', 'clavR': 'clavicle.R', 'armR': 'upperarm01.R', 'foreR': 'lowerarm01.R', 'handR': 'wrist.R',
        'fingR': 'finger3-1.R', 'thighL': 'upperleg01.L', 'shinL': 'lowerleg01.L', 'footL': 'foot.L', 'thighR': 'upperleg01.R', 'shinR': 'lowerleg01.R', 'footR': 'foot.R'}
SKIN, EYE, HAIR, TOP, SCARF, GLOVE, LEGS, BOOT, BELT, HAT, PUPIL, METAL, LIP = range(13)
FACE = 512


def group(b):
    s = b[-1] if b[-2:] in ('.L', '.R') else ''
    if b.startswith('finger') and not b.startswith('finger1'): return 'fing' + s
    if b.startswith(('finger1', 'metacarpal', 'wrist')): return 'hand' + s
    if b.startswith('lowerarm'): return 'fore' + s
    if b.startswith('upperarm'): return 'arm' + s
    if b.startswith(('clavicle', 'shoulder')): return 'clav' + s
    if b.startswith('upperleg'): return 'thigh' + s
    if b.startswith('lowerleg'): return 'shin' + s
    if b.startswith(('foot', 'toe')): return 'foot' + s
    if b in ('root', 'spine05') or b.startswith('pelvis'): return 'pelvis'
    if b in ('spine04', 'spine03'): return 'spine'
    if b.startswith(('spine', 'breast')): return 'chest'
    if b.startswith('neck'): return 'neck'
    return 'head'


NV = len(face.V0); WM = np.zeros((NV, len(BONES)), 'f4')
for b, l in mh.W.items():
    if l: a = np.array(l); WM[a[:, 0].astype(int), BI[group(b)]] += a[:, 1]
WM /= np.maximum(WM.sum(1, keepdims=True), 1e-6)
FG = lambda n: face.F[face.G == n]
A = 'macrodetails/'


def body(sex, age, build, folk, **more):
    d = {}
    for f, w in folk.items(): d[f'{A}{f}-{sex}-{age}'] = w
    m = {'lean': 'averagemuscle-minweight', 'plain': 'averagemuscle-averageweight', 'strong': 'maxmuscle-averageweight', 'big': 'averagemuscle-maxweight', 'huge': 'maxmuscle-maxweight', 'frail': 'minmuscle-minweight'}[build]
    d[f'{A}universal-{sex}-{age}-{m}'] = 1.
    d.update(more); return d


CA, AF, AS = {'caucasian': 1.}, {'african': 1.}, {'asian': 1.}
MIX = {'caucasian': .5, 'african': .5}
def young(k, folk, **more):
    """a child: the net's own child, k of the way from the grown-up"""
    d = {}
    for age, q in (('child', k), ('young', 1 - k)):
        for f, w in folk.items(): d[f'{A}{f}-male-{age}'] = w * q
        d[f'{A}universal-male-{age}-averagemuscle-minweight'] = q
    d.update(more); return d


small = {'eyes/@-eye-scale-incr': .55, 'eyes/@-eye-height2-incr': .3, 'cheek/@-cheek-volume-incr': .5}
kid = {'eyes/@-eye-scale-incr': 1., 'eyes/@-eye-height2-incr': .4, 'head/head-age-decr': 1., 'cheek/@-cheek-volume-incr': .4}
# big clear eyes, a soft round face, a small nose and a mouth that would rather smile
NELL = {'eyes/@-eye-scale-incr': 1.55, 'eyes/@-eye-height2-incr': .55, 'eyes/@-eye-height1-incr': .3, 'eyes/@-eye-corner1-up': .45, 'head/head-age-decr': .55, 'head/head-oval': .45, 'head/head-invertedtriangular': .30, 'head/head-diamond': 0., 'head/head-scale-vert-incr': 0.,
        'head/head-fat-incr': .10, 'chin/chin-height-decr': .35, 'chin/chin-width-decr': .55, 'chin/chin-prominent-incr': .1, 'cheek/@-cheek-volume-decr': 0., 'cheek/@-cheek-volume-incr': .35, 'cheek/@-cheek-bones-incr': .35, 'nose/nose-hump-incr': 0., 'nose/nose-point-up': .45, 'nose/nose-scale-vert-incr': 0.,
        'nose/nose-scale-vert-decr': .25, 'nose/nose-volume-decr': .5, 'nose/nose-width1-decr': .5, 'nose/nose-width3-decr': .5, 'mouth/mouth-upperlip-volume-incr': .45, 'mouth/mouth-lowerlip-volume-incr': .5, 'mouth/mouth-scale-vert-decr': 0., 'mouth/mouth-scale-horiz-incr': 0., 'mouth/mouth-angles-up': .45,
        'eyebrows/eyebrows-trans-down': 0., 'eyebrows/eyebrows-trans-up': .25, 'eyebrows/eyebrows-angle-up': .25, 'neck/neck-scale-horiz-decr': .8,
        'torso/torso-scale-horiz-decr': .40, 'armslegs/@-upperarm-shoulder-muscle-decr': .3, 'armslegs/@-upperarm-fat-decr': .6, 'armslegs/@-upperarm-muscle-decr': .6, 'armslegs/@-lowerarm-fat-decr': .5}
# what the face is drawn with: brows, wrinkles, stubble, freckles, lips, scar
PEOPLE = [
    # name, body, height in metres, how much bigger the head, clothes, drawing on the face, how many triangles
    ('hero', dict(face.HERO, **NELL), 1.66, 1.0, dict(top='coat', short=.62, collar=1, scarf=1, gloves=1, boots=1, belt=1, hair='pony', slim=.7, buttons=1), dict(brow=.1, fair=1), 1.),
    ('captain', body('male', 'old', 'big', CA, **{'nose/nose-hump-incr': .7, 'nose/nose-volume-incr': .4, 'cheek/@-cheek-volume-incr': .3}), 1.80, 1.02, dict(top='coat', collar=1, boots=1, belt=1, hair='short', beard=1, hat='cap', buttons=1), dict(brow=1.5, old=1), .85),
    ('netwife', body('female', 'old', 'big', AS), 1.58, 1.06, dict(top='dress', belt=1, hair='bun', hat='kerchief', scarf=1), dict(brow=.7, old=.9), .75),
    ('diver', body('male', 'young', 'huge', AF, **{'chin/chin-width-incr': .4}), 1.92, 1.0, dict(top='jersey', scarf=1, gloves=1, boots=1, belt=1, hair='none'), dict(brow=1.3, stubble=.5), .75),
    ('bellgirl', young(.8, AF, **small), 1.16, 1.18, dict(top='coat', collar=1, boots=1, hair='puffs'), dict(brow=.8), .75),
    ('stoker', body('female', 'young', 'strong', CA, **{'chin/chin-width-incr': .3, 'nose/nose-width1-incr': .2}), 1.76, 1.02, dict(top='jersey', gloves=1, boots=1, belt=1, hair='short', hat='kerchief'), dict(brow=1.1, freckles=1, soot=1), .75),
    ('sailmaker', body('male', 'old', 'lean', AS, **{'cheek/@-cheek-volume-decr': .6}), 1.68, 1.04, dict(top='coat', scarf=1, hair='tail', beard=.6), dict(brow=1.2, old=1.), .75),
    ('fiddler', body('male', 'young', 'lean', MIX, **{'nose/nose-hump-incr': .5}), 1.80, 1.02, dict(top='coat', collar=1, scarf=1, boots=1, hair='mop'), dict(brow=1.2, stubble=.6), .75),
    ('keeper', body('female', 'old', 'lean', CA, **{'cheek/@-cheek-volume-decr': .7, 'nose/nose-hump-incr': .5}), 1.66, 1.03, dict(top='dress', collar=1, belt=1, hair='bun', gloves=1), dict(brow=.8, old=1.), .75),
    ('warden', body('male', 'old', 'lean', CA, **{'cheek/@-cheek-volume-decr': 1., 'nose/nose-hump-incr': .8, 'chin/chin-prominent-incr': .5}), 1.90, 1.0, dict(top='coat', collar=1, scarf=1, boots=1, belt=1, hair='short', hat='tall', gloves=1, buttons=1), dict(brow=1.6, old=.8), .85),
    ('man', body('male', 'young', 'plain', CA), 1.78, 1.02, dict(top='jersey', boots=1, hair='short', hat='cap'), dict(brow=1.2, stubble=.5), .42),
    ('woman', body('female', 'young', 'plain', MIX), 1.66, 1.03, dict(top='dress', hair='bun', scarf=1), dict(brow=.9), .42),
    ('bo', young(.8, MIX, **small), 1.12, 1.16, dict(top='jersey', boots=1, hair='mop', scarf=1), dict(brow=.75, freckles=.6), .8),
    ('cook', body('male', 'old', 'big', MIX, **{'cheek/@-cheek-volume-incr': .8, 'nose/nose-volume-incr': .7, 'nose/nose-width1-incr': .4, 'chin/chin-width-incr': .5}), 1.68, 1.08, dict(top='jersey', boots=1, belt=1, scarf=1, hair='short', hat='chef'), dict(brow=1.4, old=.35, stubble=.8), .8),
    ('child', young(.8, AS, **small), 1.05, 1.18, dict(top='jersey', boots=1, hair='mop', scarf=1), dict(brow=.8), .42),
]
EXPR = {'blink': ({'@UpperLidClosed': 1., '@LowerLidUp': .4}, None),
        'fear': ({'@UpperLidOpen': .4, 'JawDrop': .30}, {'eyebrows/eyebrows-trans-up': .7, 'eyebrows/eyebrows-angle-up': 1., 'mouth/mouth-angles-down': .45}),
        'anger': ({'@UpperLidClosed': .10, '@LowerLidUp': .65, 'NoseWrinkler': .35}, {'eyebrows/eyebrows-trans-down': .7, 'eyebrows/eyebrows-angle-down': .9, 'mouth/mouth-angles-down': .65}),
        'joy': ({'@UpperLidOpen': .22, '@LowerLidUp': .30, 'JawDrop': .07}, {'mouth/mouth-angles-up': 1.7, 'mouth/mouth-scale-horiz-incr': 1.15, 'cheek/@-cheek-volume-incr': .7, 'eyebrows/eyebrows-trans-up': .9}),
        'sad': ({'@UpperLidClosed': .35, '@LowerLidUp': .2}, {'mouth/mouth-angles-down': .9, 'eyebrows/eyebrows-angle-up': 1.1}),
        'talk': ({'JawDrop': .42}, None)}
sm = lambda a, b, x: (lambda t: t * t * (3 - 2 * t))(np.clip((x - a) / (b - a), 0, 1))
tri = lambda F: np.concatenate([F[:, [0, 1, 2]], F[:, [0, 2, 3]]])


def norms(P, T):
    n = np.zeros_like(P); f = np.cross(P[T[:, 1]] - P[T[:, 0]], P[T[:, 2]] - P[T[:, 0]])
    for i in range(3): np.add.at(n, T[:, i], f)
    return n / np.maximum(np.linalg.norm(n, axis=1, keepdims=True), 1e-9)


# ---- the drawing on the face, in front view on the hero's head; everybody's head is the same net, so it fits all
H0 = face.hero(); hid, hF, huv = hp.layout(); huv = huv.reshape(-1, 4, 2)
def front_map():
    """where on the hero's head each spot of the flat picture lies"""
    M = np.full((FACE, FACE, 3), np.nan, 'f4')
    for f, u in zip(hF, huv):
        p = H0[hid[f]]; q = u * FACE - .5
        for t in ((0, 1, 2), (0, 2, 3)):
            a, b, c = q[list(t)]; lo = np.maximum(np.floor(np.min([a, b, c], 0)).astype(int) - 1, 0); hi = np.minimum(np.ceil(np.max([a, b, c], 0)).astype(int) + 2, FACE); d = (b[0] - a[0]) * (c[1] - a[1]) - (c[0] - a[0]) * (b[1] - a[1])
            if abs(d) < 1e-9: continue
            X, Y = np.meshgrid(np.arange(lo[0], hi[0]), np.arange(lo[1], hi[1])); w1 = ((X - a[0]) * (c[1] - a[1]) - (c[0] - a[0]) * (Y - a[1])) / d; w2 = ((b[0] - a[0]) * (Y - a[1]) - (X - a[0]) * (b[1] - a[1])) / d; w0 = 1 - w1 - w2; k = (w0 > -.3) & (w1 > -.3) & (w2 > -.3)
            M[Y[k], X[k]] = w0[k][:, None] * p[t[0]] + w1[k][:, None] * p[t[1]] + w2[k][:, None] * p[t[2]]
    return M
FM = front_map(); MASK = ~np.isnan(FM[..., 0]); FM = np.nan_to_num(FM, nan=-9)


def drawing(k):
    X, Y, Z = FM[..., 0], FM[..., 1] - .084, FM[..., 2]; ax = np.abs(X); front = sm(.0, .25, Z - .75) * sm(5.9, 6.2, Y); o = np.zeros(X.shape, 'f4'); old = k.get('old', 0); fair = k.get('fair', 0); C = hp.curve
    def put(w): np.maximum(o, np.clip(w, 0, 1) * front, out=o)
    line = lambda c, w: np.exp(-(hp.dist(ax, Y, C(c))[0] / w) ** 2)
    du, su = hp.dist(ax, Y, hp.UPLID); put(np.clip(1 - du / (.016 + .016 * su), 0, 1) ** .6 * (Z > .9) * (1 - .6 * fair))                 # upper lashes
    if fair: put(line([(.40, 7.125), (.455, 7.125), (.505, 7.160)], .013)); put(.8 * line([(.36, 7.150), (.42, 7.165), (.455, 7.195)], .009))         # longer at the outer corner
    dl, sl = hp.dist(ax, Y, hp.LOLID); put(np.exp(-((dl - .008) / .009) ** 2) * (.30 + .3 * sl))
    put(.42 * line([(.13, 7.105), (.18, 7.158), (.27, 7.190), (.36, 7.180), (.44, 7.135), (.475, 7.10)], .012))         # fold of the lid
    b = k.get('brow', 1); d, s = hp.dist(ax, Y, hp.BROW); th = np.interp(s, [0, .12, .5, .8, 1], [.022, .034, .034, .022, .008]) * (.55 + .45 * b); br = sm(1.2, .5, d / th)
    if k.get('scar'): br *= 1 - .95 * np.exp(-((X + .405 - (Y - 7.28) * .35) / .013) ** 2)
    put(br * min(1, .80 + .1 * b) * (1 - fair))
    ml = np.exp(-((Y - (6.470 - .05 * ax ** 2 + .006 * np.cos(X * 38))) / .0105) ** 2) * (ax < .222); put(ml * .95)                       # mouth
    up = C([(-.225, 6.457), (-.14, 6.515), (-.05, 6.562), (0, 6.548), (.05, 6.562), (.14, 6.515), (.225, 6.457)]); lo = C([(-.215, 6.452), (-.15, 6.385), (-.08, 6.347), (0, 6.337), (.08, 6.347), (.15, 6.385), (.215, 6.452)])
    yu = np.interp(X, up[:, 0], up[:, 1], left=0, right=0); yl = np.interp(X, lo[:, 0], lo[:, 1], left=99, right=99); lip = sm(-.012, .010, yu - Y) * sm(-.014, .014, Y - yl) * (ax < .222); put(lip * (.40 * sm(6.455, 6.49, Y) + .17) * (1 - .55 * fair) * (1 - .4 * old))
    put(.45 * np.exp(-(((X) / .09) ** 2 + ((Y - 6.318) / .014) ** 2)))                              # under the lip
    put(hp.g(ax, Y, .095, 6.715, .036, .020) * 1.0); put(.42 * line([(.150, 6.80), (.172, 6.745), (.150, 6.70)], .012))          # nostril and wing
    put(.20 * hp.g(ax, Y, .29, 7.185, .17, .035)); put((.13 + .16 * old) * (1 - fair) * hp.g(ax, Y, .27, 6.985, .13, .022))
    if old:
        put(old * .50 * line([(.175, 6.80), (.235, 6.66), (.275, 6.53), (.28, 6.44)], .016)); put(old * .42 * line([(.15, 6.965), (.24, 6.935), (.35, 6.955), (.42, 7.0)], .013))
        for q in (7.42, 7.50, 7.575): put(old * .34 * np.exp(-((Y - q - .012 * np.sin(X * 13 + q * 9)) / .010) ** 2) * (ax < .42))
        for q in (-.05, .0, .05): put(old * .40 * line([(.49, 7.09 + q * .5), (.58, 7.09 + q * 1.6)], .009))
        put(old * .40 * line([(.045, 7.22), (.05, 7.31)], .010))
    r = np.random.default_rng(5)
    if k.get('freckles'):
        for _ in range(60):
            x = r.normal(0, .20); y = 6.905 + r.normal(0, .055) - .10 * abs(x); q = r.uniform(.008, .013); put(np.exp(-(((X - x) / q) ** 2 + ((Y - y) / q) ** 2) ** 2) * r.uniform(.15, .34))
    if k.get('soot'): put(.5 * sm(.2, .7, np.sin(X * 9 + Y * 14) * .5 + np.sin(X * 23 - Y * 5) * .3) * hp.g(X, Y, -.33, 6.78, .20, .11)); put(.5 * hp.g(X, Y, .22, 7.50, .16, .05))
    if k.get('stubble'): put(k['stubble'] * .42 * sm(6.72, 6.50, Y + .5 * np.clip(ax - .22, 0, 1) * -1.2) * (1 - lip) * (.8 + .4 * r.random(X.shape)))
    o = o * MASK; return np.clip(np.round(cv2.GaussianBlur(o, (0, 0), .7) * 255), 0, 255).astype('u1')


# ---- clothes, cut once for the hero
def grid(f): return [list(dict.fromkeys(x)) for x in f]
def garment(n):
    d = np.load(f'mh/coat_REST{n}.npz'); r = mesh.subdiv(d['P'], grid(d['F'].tolist()), levels=1); return r['P'].astype('f8'), r['L'][r['T']]
def shell(F, off, vox, smooth):
    ids, G = np.unique(F, return_inverse=True); G = G.reshape(F.shape); N = mesh.vnorm(H0[ids], tri(G)); Q = H0[ids] + N * off; me = bpy.data.meshes.new('s'); me.from_pydata(Q.tolist(), [], G.tolist()); ob = bpy.data.objects.new('s', me); bpy.context.collection.objects.link(ob); bpy.context.view_layer.objects.active = ob
    import bmesh
    bm = bmesh.new(); bm.from_mesh(me); bmesh.ops.holes_fill(bm, edges=[e for e in bm.edges if e.is_boundary], sides=0); bm.to_mesh(me); bm.free(); me.remesh_voxel_size = vox; bpy.ops.object.select_all(action='DESELECT'); ob.select_set(True); bpy.ops.object.voxel_remesh(); m = ob.modifiers.new('m', 'SMOOTH'); m.factor = .5; m.iterations = smooth; r = mesh.tri(ob); bpy.data.objects.remove(ob); return r['P'].astype('f8'), r['L'][r['T']]
def tube(C, r, n=10, squash=1., closed=False, rfun=None):
    C = np.array(C, float); m = len(C); r = np.broadcast_to(r, m); d = (np.roll(C, -1, 0) - np.roll(C, 1, 0)) if closed else np.gradient(C, axis=0); d /= np.linalg.norm(d, axis=1, keepdims=True)
    u = np.cross(d, [0, 1., .01]); bad = np.linalg.norm(u, axis=1) < .2; u[bad] = np.cross(d[bad], [1., 0, 0]); u /= np.linalg.norm(u, axis=1, keepdims=True); v = np.cross(d, u); a = np.arange(n) * 2 * np.pi / n
    q = np.ones((m, n)) if rfun is None else rfun(np.linspace(0, 1, m)[:, None], a[None]); P = (C[:, None] + (r[:, None] * q)[..., None] * (np.cos(a)[None, :, None] * u[:, None] + squash * np.sin(a)[None, :, None] * v[:, None])).reshape(-1, 3)
    F = np.array([(i * n + j, i * n + (j + 1) % n, ((i + 1) % m) * n + (j + 1) % n, ((i + 1) % m) * n + j) for i in range(m if closed else m - 1) for j in range(n)]); T = tri(F)
    if not closed: P = np.r_[P, C[:1], C[-1:]]; T = np.r_[T, [(m * n, (j + 1) % n, j) for j in range(n)], [(m * n + 1, (m - 1) * n + j, (m - 1) * n + (j + 1) % n) for j in range(n)]]
    f = np.cross(P[T[:, 1]] - P[T[:, 0]], P[T[:, 2]] - P[T[:, 0]]); k = np.arange(len(T)) // max(1, 2 * n); c = C[np.minimum(k, m - 1)] if False else C[cKDTree(C).query(P[T].mean(1))[1]]
    return P, (T if (f * (P[T].mean(1) - c)).sum() > 0 else T[:, ::-1])
def join(L):
    P, T, b = [], [], 0
    for p, t in L: P.append(p); T.append(t + b); b += len(p)
    return np.concatenate(P), np.concatenate(T)
def blob(c, r, n=9, m=12, ridge=0.):
    t = np.linspace(.03, np.pi - .03, n); C = np.array([(0, -np.cos(x), 0) for x in t]) * r + c; return tube(C, np.sin(t) * r[0], m, r[2] / r[0], rfun=lambda s, a: 1 + ridge * np.sin(a * 5 + s * 9) + ridge * .6 * np.sin(a * 11 - s * 6))


def cut_all():
    G = {n: garment(n) for n in ('coat', 'jersey', 'dress')}; BF = FG('body'); y = H0[:, 1]; w = WM; leg = w[:, [BI[x] for x in ('thighL', 'thighR', 'shinL', 'shinR', 'footL', 'footR', 'pelvis')]].sum(1)
    G['trousers'] = shell(BF[(leg[BF].min(1) > .5) & (y[BF].min(1) > -7.6)], .13, .16, 3)
    G['boots'] = join([shell(BF[(y[BF].max(1) < -4.9) & (H0[BF][:, :, 0].mean(1) * s > 0)], .20, .13, 8) for s in (1, -1)]); G['shoes'] = join([shell(BF[(y[BF].max(1) < -7.0) & (H0[BF][:, :, 0].mean(1) * s > 0)], .14, .12, 6) for s in (1, -1)])
    ang = np.radians(np.linspace(24, 336, 40)); prof = np.array([(.86, 5.25), (.76, 5.52), (.70, 5.80), (.72, 6.02), (.80, 6.12), (.92, 6.04), (1.05, 5.78), (1.2, 5.45), (1.24, 5.30)]); R = []      # a collar, up, over and down
    for k, (r, yy) in enumerate(prof): f = np.cos(ang); s = np.abs(np.sin(ang)) ** 3 * max(0, k - 5) / 3; R.append(np.c_[np.sin(ang) * (r * (1 + .05 * f) + .42 * s) * 1.06, yy - .30 * np.clip(f, 0, 1) ** 2 * (1 if k < 5 else .6) - .10 * s, np.cos(ang) * (r + .42 * s) * .98 - .10 + .05 * (k > 4)])
    C = np.array(R); m = len(ang); F = np.array([(i * m + j, i * m + j + 1, (i + 1) * m + j + 1, (i + 1) * m + j) for i in range(8) for j in range(m - 1)]); P = C.reshape(-1, 3); N = mesh.vnorm(P, tri(F)); G['collar'] = join([(P, tri(F)), (P - N * .05, tri(F)[:, ::-1])])
    sc = []
    for k, (yy, rr, th) in enumerate(((5.28, .74, .25), (5.62, .66, .22), (5.92, .57, .18))):
        a = np.linspace(0, 2 * np.pi, 40, endpoint=False); c = np.c_[np.sin(a) * rr, yy - (.20 if k == 0 else .12) * np.cos(a) + .04 * np.sin(3 * a + k * 2), np.cos(a) * rr + .05 * np.cos(a)]; sc.append(tube(c, th * (1 + .12 * np.sin(a * 4 + k)), 12, 1, True, lambda s, an, k=k: 1 + .10 * np.sin(an * 2 + s * (18 + 3 * k) + k * 2) + .05 * np.sin(s * 40 - an * 3 + k)))
    z = np.linspace(0, 1, 9); sc.append(tube(np.c_[.42 + .22 * z + .05 * np.sin(z * 7), 5.15 - 3.1 * z, -.78 - .42 * np.sin(np.clip(z * 2.4, 0, 1) * np.pi / 2) - .15 * z], .30 + .10 * z, 10, .30)); G['scarf'] = join(sc)
    P0, T0 = G['coat']; k = (np.abs(P0[:, 1] - 1.95) < .10) & (np.abs(P0[:, 0]) < 1.6); a = np.linspace(-np.pi, np.pi, 40, endpoint=False); b = np.arctan2(P0[k, 0], P0[k, 2] - .1); rad = np.hypot(P0[k, 0], P0[k, 2] - .1); R = np.array([np.percentile(rad[np.abs((b - q + np.pi) % (2 * np.pi) - np.pi) < .22], 95) if (np.abs((b - q + np.pi) % (2 * np.pi) - np.pi) < .22).any() else np.nan for q in a]); ok = ~np.isnan(R); R = np.interp(a, a[ok], R[ok], period=2 * np.pi); R = np.convolve(np.r_[R[-3:], R, R[:3]], np.ones(7) / 7, 'valid') + .05
    G['belt'] = tube(np.c_[np.sin(a) * R, np.full(40, 1.95), .1 + np.cos(a) * R], .13, 6, 1, True); G['buckle'] = blob(np.array([0, 1.95, .1 + R[20] + .12]), np.array([.17, .17, .06]), 7, 8)
    # locks of hair, each a bent strip
    Ps, Ts, bb = [], [], 0
    for P, N, w_, th in hair.clumps(H0, 7):
        n = len(P); t = np.linspace(0, n - 1, 6); P = np.stack([np.interp(t, np.arange(n), P[:, i]) for i in range(3)], 1); N = np.stack([np.interp(t, np.arange(n), N[:, i]) for i in range(3)], 1); d = np.gradient(P, axis=0); d /= np.linalg.norm(d, axis=1, keepdims=True); B = np.cross(d, N); B /= np.maximum(np.linalg.norm(B, axis=1, keepdims=True), 1e-6); s = np.linspace(0, 1, 6); p = np.minimum(1, .45 + s * 3) * np.sqrt(np.clip(1.02 - s ** 3, 0, 1))
        Q = np.stack([P - B * (w_ * .62 * p)[:, None] - N * .01, P + N * (th * 1.5 * p)[:, None], P + B * (w_ * .62 * p)[:, None] - N * .01], 1).reshape(-1, 3); F = np.array([(i * 3 + j, i * 3 + j + 1, i * 3 + j + 4, i * 3 + j + 3) for i in range(5) for j in range(2)]); T = tri(F); f = np.cross(Q[T[:, 1]] - Q[T[:, 0]], Q[T[:, 2]] - Q[T[:, 0]]).sum(0)
        if f @ N.mean(0) < 0: T = T[:, ::-1]
        Ps.append(Q); Ts.append(T + bb); bb += len(Q)
    G['locks'] = (np.concatenate(Ps), np.concatenate(Ts)); return G
CUT = cut_all(); BODY = np.unique(FG('body')); KD = cKDTree(H0[BODY])


def fit(P, V, soft=.12, k=14):
    """what sat on the hero sits the same way on this body"""
    d, i = KD.query(P, k=k); w = 1 / (d + soft) ** 2; w /= w.sum(1, keepdims=True); return P + ((V - H0)[BODY][i] * w[..., None]).sum(1)


def fewer(P, T, n):
    ids, t = np.unique(T, return_inverse=True); t = t.reshape(T.shape); P = P[ids]
    if len(t) <= n: return P, t, ids
    me = bpy.data.meshes.new('m'); me.from_pydata(P.tolist(), [], t.tolist()); o = bpy.data.objects.new('m', me); bpy.context.collection.objects.link(o); m = o.modifiers.new('d', 'DECIMATE'); m.ratio = n / len(t); m.use_collapse_triangulate = True; e = o.evaluated_get(bpy.context.evaluated_depsgraph_get()).to_mesh(); v = np.zeros(len(e.vertices) * 3, 'f4'); e.vertices.foreach_get('co', v); v = v.reshape(-1, 3).astype('f8').copy(); f = np.array([list(p.vertices) for p in e.polygons]); bpy.data.objects.remove(o); bpy.data.meshes.remove(me); return v, f, ids[cKDTree(P).query(v)[1]]


def one(b): w = np.zeros(len(BONES), 'f4'); w[BI[b]] = 1; return w
def four(W): o = np.argsort(-W, 1)[:, :4]; w = np.take_along_axis(W, o, 1); w = w / np.maximum(w.sum(1, keepdims=True), 1e-6); return o.astype('u1'), np.round(w * 255).astype('u1')


def make(name, spec, height, headbig, wear, draw, rich):
    V = mh.morph(face.V0, spec); D = {}; old = draw.get('old', 0)
    for e, (u, x) in EXPR.items(): q = mh.morph(V, x) if x else V.copy(); D[e] = mh.pose(q, mh.unit_rots(u))[0] - V
    base = mh.pose(V, mh.unit_rots({'@UpperLidClosed': .02 - .12 * old, '@LowerLidUp': .08 - .02 * old}))[0]; V = base
    J = mh.joints(V); B = mh.SK['bones']; H = {b: J[B[HEAD[b]]['head']] for b in HEAD}; foot = V[BODY][:, 1].min(); s = height / (V[BODY][:, 1].max() - foot)
    hw = WM[:, BI['head']] + .5 * WM[:, BI['neck']]; b0 = H['neck'].copy(); V = b0 + (V - b0) * (1 + (headbig - 1) * hw[:, None]); H['head'] = b0 + (H['head'] - b0) * headbig
    for e in D: D[e] = D[e] * headbig
    kd = cKDTree(V[BODY]); parts = []      # slot, places, corners, weights, triangles wanted, moves of the face, flat picture, ink
    def near(P, k=6): d, i = kd.query(P, k=k); w = 1 / (d + .05) ** 2; w /= w.sum(1, keepdims=True); return (WM[BODY][i] * w[..., None]).sum(1)
    def add(slot, P, T, W=None, n=99999, **k): parts.append(dict(slot=slot, P=P, T=T, W=near(P) if W is None else W, n=int(n * rich) if n < 99999 else n, **k))
    # the head: the net's own squares, with the flat picture on them
    hn = (WM[:, BI['head']] + WM[:, BI['neck']])[hid]; ok = hn[hF].min(1) > .30; hy = H0[hid][hF].mean(1); hl = np.interp(np.abs(hy[:, 0]), [0, .25, .42, .55, .62, .8], [7.80, 7.82, 7.72, 7.50, 7.20, 7.0]); bald = wear['hair'] == 'none'
    if not bald: ok &= ~((hy[:, 1] > hl + .12) & (hy[:, 2] < 1.2)) & ~((hy[:, 2] < -.2) & (hy[:, 1] > 6.6))
    if wear.get('scarf') or wear.get('collar'): ok &= hy[:, 1] > (4.9 if wear.get('slim') else 5.35)
    Fh = hF[ok]; key, inv = np.unique(np.c_[Fh.ravel(), np.round(huv[ok].reshape(-1, 2) * 8192)].astype(int), axis=0, return_inverse=True); inv = inv.reshape(-1, 4); P = V[hid][key[:, 0]]
    parts.append(dict(slot=SKIN, P=P, T=tri(inv), W=WM[hid][key[:, 0]], n=99999, D=np.stack([D[e][hid][key[:, 0]] for e in D], 1), uv=key[:, 1:] / 8192., N=norms(V[hid], tri(hF))[key[:, 0]]))
    if draw.get('fair'):        # lips in a colour of their own
        q = parts.pop(); c = H0[hid[key[:, 0]]][q['T']].mean(1); ax = np.abs(c[:, 0]); m = (ax < .235) & (c[:, 1] < 6.565 - .45 * ax ** 1.35) & (c[:, 1] > 6.375 + 1.7 * ax ** 2) & (c[:, 2] > .8)
        for slot, t in ((SKIN, q['T'][~m]), (LIP, q['T'][m])): u, i = np.unique(t, return_inverse=True); parts.append(dict(slot=slot, P=q['P'][u], T=i.reshape(-1, 3), W=q['W'][u], n=99999, D=q['D'][u], uv=q['uv'][u], N=q['N'][u]))
    for g in ('l', 'r'):        # eyes: a ball, and the coloured part drawn on it
        e = V[np.unique(FG(f'helper-{g}-eye'))]; c = e.mean(0); r = np.ptp(e[:, 1]) / 2 * .985; n, m = 11, 14; t = np.linspace(.02, np.pi * .62, n); a = np.arange(m) * 2 * np.pi / m; gaze = np.array([(-1 if g == 'l' else 1) * .05, -.02, 1]); gaze /= np.linalg.norm(gaze); ux = np.cross([0, 1, 0], gaze); ux /= np.linalg.norm(ux); uy = np.cross(gaze, ux)
        P = c + r * (np.cos(t)[:, None, None] * gaze + np.sin(t)[:, None, None] * (np.cos(a)[None, :, None] * ux + np.sin(a)[None, :, None] * uy)); F = np.array([(i * m + j, (i + 1) * m + j, (i + 1) * m + (j + 1) % m, i * m + (j + 1) % m) for i in range(n - 1) for j in range(m)]); P = P.reshape(-1, 3); tt = np.repeat(t, m); ink = 0 * tt; ink = np.maximum(ink, .30 * sm(.25, .9, (P[:, 1] - c[1]) / r)); parts.append(dict(slot=EYE, P=P, T=tri(F), W=np.repeat(one('head')[None], len(P), 0), n=99999, ink=ink, N=(P - c) / r))
        hk = np.array([.30, .34, 1.]); hk /= np.linalg.norm(hk)      # a dark iris and one light in it
        for q0, w0, k0, rr, slot, dark in ((gaze, None, .60, 1.02 if draw.get('fair') else 1.012, PUPIL if not draw.get('fair') else HAT, .7), *(((gaze - uy * .05, None, .50, 1.045, HAT, 0.), (gaze, None, .22, 1.07, PUPIL, .8)) if draw.get('fair') else ()), (gaze * hk[2] + ux * hk[0] * (1 if g == 'l' else 1) + uy * hk[1], None, .17, 1.095 if draw.get('fair') else 1.03, EYE, .3)):
            q0 = q0 / np.linalg.norm(q0); e1 = np.cross([0, 1, 0], q0); e1 /= np.linalg.norm(e1); e2 = np.cross(q0, e1); tk = np.linspace(.01, k0, 4); P = (c + r * rr * (np.cos(tk)[:, None, None] * q0 + np.sin(tk)[:, None, None] * (np.cos(a)[None, :, None] * e1 + np.sin(a)[None, :, None] * e2))).reshape(-1, 3); Fk = np.array([(i * m + j, (i + 1) * m + j, (i + 1) * m + (j + 1) % m, i * m + (j + 1) % m) for i in range(3) for j in range(m)])
            parts.append(dict(slot=slot, P=P, T=tri(Fk), W=np.repeat(one('head')[None], len(P), 0), n=99999, ink=np.clip((P[:, 1] - c[1]) / r * 1.6 + .1, 0, .7) if slot == HAT else np.full(len(P), dark if slot == PUPIL else 0.), N=(P - c) / r))
    # behind the lips it is dark, so that an open mouth is no hole through the head
    X = np.c_[H0[hid], np.ones(len(H0[hid]))]; k = WM[hid][:, BI['head']] > .5; M = np.linalg.lstsq(X[k], V[hid][k], rcond=None)[0]; n, m = 9, 16; t = np.linspace(.02, np.pi * .55, n); a = np.arange(m) * 2 * np.pi / m
    Q = np.stack([(.13 if wear.get('beard') else .25) * np.sin(t)[:, None] * np.cos(a), 6.43 + (.07 if wear.get('beard') else .17) * np.sin(t)[:, None] * np.sin(a), .72 + .12 * np.cos(t)[:, None] * np.ones(m)], 2).reshape(-1, 3); F = np.array([(i * m + j, (i + 1) * m + j, (i + 1) * m + (j + 1) % m, i * m + (j + 1) % m) for i in range(n - 1) for j in range(m)]); add(PUPIL, np.c_[Q, np.ones(len(Q))] @ M, tri(F), np.repeat(one('head')[None], len(Q), 0))
    # hands and what else is bare
    BF = FG('body'); hand = WM[:, [BI[x] for x in ('handL', 'handR', 'fingL', 'fingR', 'foreL', 'foreR')]].sum(1); hf = BF[hand[BF].min(1) > .5]; n0 = norms(V, tri(BF)); fore = WM[:, [BI['foreL'], BI['foreR']]].sum(1); hf = hf[fore[hf].mean(1) < .75]; add(GLOVE if wear.get('gloves') else SKIN, V + n0 * (.035 if wear.get('gloves') else .0), tri(hf), WM, 1500)
    # flaps of coat and skirt hang on bones of their own
    for i, (sx, sz) in enumerate(((1, 1), (-1, 1), (1, -1), (-1, -1))): H[('flapFL', 'flapFR', 'flapBL', 'flapBR')[i]] = np.array([sx * H['thighL'][0], H['thighL'][1] + .25, H['thighL'][2] + sz * .35])
    top = wear['top']; P, T = CUT[top]; P = fit(P, V)
    if wear.get('slim'): d_, i_ = kd.query(P, k=8); w_ = 1 / (d_ + .1) ** 2; w_ /= w_.sum(1, keepdims=True); S_ = (V[BODY][i_] * w_[..., None]).sum(1); g_ = np.linalg.norm(P - S_, axis=1); P = S_ + (P - S_) * (1 - wear['slim'] * np.clip((P[:, 1] - H['pelvis'][1]) / 1.2, 0, 1) * np.clip((g_ - .10) / .15, 0, 1))[:, None]; w_ = 1 - near(P, 10)[:, [BI[x] for x in ('armL', 'armR', 'foreL', 'foreR', 'handL', 'handR', 'fingL', 'fingR')]].sum(1); yq = np.interp(P[:, 1], [H['pelvis'][1] - .6, H['spine'][1] + .35, H['chest'][1] + .9], [0, 1, 0]); P[:, [0, 2]] = [0, H['spine'][2]] + (P[:, [0, 2]] - [0, H['spine'][2]]) * (1 - .20 * yq * np.clip(w_ * 2 - 1, 0, 1))[:, None]; zc = H['chest'][2] + .55; k_ = np.exp(-((P[:, 1] - H['chest'][1] - .55) / 1.1) ** 2) * np.clip(w_ * 2 - 1, 0, 1); P[:, 2] = np.where(P[:, 2] > zc, zc + (P[:, 2] - zc) * (1 - .55 * k_), P[:, 2])
    py = H['pelvis'][1]; P[:, 1] = np.where(P[:, 1] < py, py - (py - P[:, 1]) * wear.get('short', 1), P[:, 1]); W = near(P, 10); bodyish = 1 - W[:, [BI[x] for x in ('armL', 'armR', 'foreL', 'foreR', 'handL', 'handR', 'fingL', 'fingR')]].sum(1)
    d = (P - [0, 0, H['pelvis'][2]])[:, [0, 2]]; r = np.maximum(np.hypot(*d.T), 1e-3); lw = np.clip((H['thighL'][1] + .45 - P[:, 1]) / 1.1, 0, 1) * (bodyish > .5); fx = np.clip(d[:, 0] / r * .7 + .5, 0, 1); fz = np.clip(d[:, 1] / r * .7 + .5, 0, 1); W = W * (1 - lw)[:, None]
    for n_, u in (('flapFL', fx * fz), ('flapFR', (1 - fx) * fz), ('flapBL', fx * (1 - fz)), ('flapBR', (1 - fx) * (1 - fz))): W[:, BI[n_]] += u * lw
    leak = np.clip((H['thighL'][1] + .9 - P[:, 1]) / .8, 0, 1) * (bodyish > .5) * (1 - lw); th = W[:, [BI['thighL'], BI['thighR']]].sum(1) * leak; W[:, [BI['thighL'], BI['thighR']]] *= (1 - leak)[:, None]; W[:, 0] += th
    if top != 'coat': slot = np.where(P[T].mean(1)[:, 1] < fit(np.array([[0, 1.9, 1.]]), V)[0, 1], LEGS, TOP) if top == 'dress' else np.full(len(T), TOP)
    else: slot = np.full(len(T), TOP)
    for q in np.unique(slot): add(int(q), P, T[slot == q], W, 4200 if top != 'jersey' else 3000)
    if top != 'dress': P, T = CUT['trousers']; P = fit(P, V); add(LEGS, P, T, n=1300)
    P, T = CUT['boots' if wear.get('boots') else 'shoes']; add(BOOT, fit(P, V), T, n=1300 if wear.get('boots') else 600)
    if wear.get('belt'): P, T = CUT['belt']; P = fit(P, V); P[:, [0, 2]] = [0, H['spine'][2]] + (P[:, [0, 2]] - [0, H['spine'][2]]) * (.80 if wear.get('slim') else 1); add(BELT, P, T, np.repeat((one('spine') * .5 + one('pelvis') * .5)[None], len(P), 0), 480); P, T = CUT['buckle']; P = fit(P, V); P[:, 2] = H['spine'][2] + (P[:, 2] - H['spine'][2]) * (.82 if wear.get('slim') else 1); add(METAL, P, T, np.repeat((one('spine') * .5 + one('pelvis') * .5)[None], len(P), 0), 90)
    yn = P[:0]
    if wear.get('collar'): P, T = CUT['collar']; P = fit(P, V, .3); P[:, 1] -= .26 * bool(wear.get('slim')); h = np.clip((CUT['collar'][0][:, 1] - 5.3) / .8, 0, 1)[:, None] * .45; add(TOP, P, T, one('chest') * (1 - h) + one('neck') * h, 700)
    H['tail'] = H['neck'] + [0, -.2, -.9]
    if wear.get('scarf'):
        Q, T = CUT['scarf']; P = fit(Q, V, .3); P = b0 + (P - b0) * (1.03 + .10 * bool(wear.get('collar'))); P[:, 1] -= .24 * bool(wear.get('slim')) * np.clip((Q[:, 1] - 5.0) / .5, 0, 1); P[:, [0, 2]] = np.where((Q[:, 1:2] > 5.0) & bool(wear.get('slim')), [b0[0], b0[2]] + (P[:, [0, 2]] - [b0[0], b0[2]]) * 1.10, P[:, [0, 2]]); tail = (np.arange(len(P)) >= 3 * 40 * 12); h = np.clip((Q[:, 1] - 5.2) / .9, 0, 1)[:, None] * .6; W = one('chest') * (1 - h) + one('neck') * h; z = np.clip((5.1 - Q[:, 1]) / .8, 0, 1)[:, None]; W = np.where(tail[:, None], one('chest') * (1 - z) + one('tail') * z, W); H['tail'] = P[3 * 40 * 12 + 10]; add(SCARF, P, T, W, 1200)
    if wear.get('buttons'):
        for yy in (4.3, 3.5, 2.7):
            for sx in (.32, -.32): q = CUT['coat'][0]; i = np.argmin(np.hypot(q[:, 0] - sx, q[:, 1] - yy) - q[:, 2] * .2); c = fit(q[i][None], V)[0]; P, T = blob(c + [0, 0, .03], np.array([.09, .09, .05]), 5, 7); add(METAL, P, T, np.repeat(one('chest')[None], len(P), 0))
    # hair: the crown a little blown up, locks over it
    hv = WM[:, BI['head']] > .5; hs = wear['hair']; hat = wear.get('hat'); X = np.c_[H0[hv], np.ones(hv.sum())]; M = np.linalg.lstsq(X, V[hv], rcond=None)[0]; toP = lambda Q: np.c_[Q, np.ones(len(Q))] @ M; q0 = H0[BF].mean(1); hline = np.interp(np.abs(q0[:, 0]), [0, .25, .42, .55, .62, .8], [7.74, 7.76, 7.66, 7.42, 7.05, 6.9]); crown = BF[(WM[:, BI['head']][BF].min(1) > .8) & ((q0[:, 1] > hline) | ((q0[:, 2] < .18) & (q0[:, 1] > 6.45))) & ~((np.abs(q0[:, 0]) > .62) & (q0[:, 1] > 6.55) & (q0[:, 1] < 7.25) & (q0[:, 2] < .75) & (q0[:, 2] > -.1))]
    head = lambda P: np.repeat(one('head')[None], len(P), 0)
    if hs != 'none':
        off = {'back': .06, 'short': .05, 'bun': .07, 'mop': .10, 'puffs': .06, 'tail': .06, 'pony': .13}[hs]; add(HAIR, V + n0 * off, tri(crown), WM, 700); Q, T = CUT['locks']
        P = toP(Q); near_ = KD.query(Q, k=8); w = 1 / (near_[0] + .1) ** 2; w /= w.sum(1, keepdims=True); res = (V[BODY] - toP(H0[BODY]))[near_[1]]; P = P + (res * w[..., None]).sum(1) * np.clip(1.2 - near_[0][:, :1], 0, 1)
        if hs in ('back', 'pony'): r_ = np.random.default_rng(6); k = np.arange(len(P)) // 18; t = np.tile(np.repeat(np.linspace(0, 1, 6), 3), len(P) // 18); c = V[hv].mean(0); o_ = P - c; o_ /= np.linalg.norm(o_, axis=1, keepdims=True); lift = (.05 + .20 * r_.random(k.max() + 1) ** 1.5)[k]; wild = (r_.random(k.max() + 1) < (.16 if hs == 'back' else .05))[k]; P = P + o_ * (lift * np.sin(np.clip(t * 1.25, 0, 1) * np.pi * .62) + wild * .24 * t ** 2)[:, None] + np.c_[np.sin(k * 2.1), np.sin(k * 3.7) * .6, np.sin(k * 1.3)] * (.07 * t)[:, None]
        if hs == 'short': root = np.repeat(P[1::18], 18, 0); P = root + (P - root) * .55
        if hs == 'mop': r_ = np.random.default_rng(3); k = np.repeat(np.arange(len(P) // 18), 18); t = np.tile(np.repeat(np.linspace(0, 1, 6), 3), len(P) // 18); c = V[hv].mean(0); o_ = P - c; o_ /= np.linalg.norm(o_, axis=1, keepdims=True); P = P + o_ * (.05 + .30 * np.sin(t * np.pi * .8))[:, None] * (.6 + .8 * r_.random(len(P) // 18)[k])[:, None] + np.c_[np.sin(t * 7 + k) * .09, np.cos(t * 5 + k * 2) * .06, np.cos(t * 7 + k) * .09]
        if hat in ('cap', 'tall', 'chef'): cutoff = toP(np.array([[0, 7.72, 0]]))[0, 1]; T = T[P[T].max(1)[:, 1] < cutoff]
        if hat == 'kerchief': T = T[CUT['locks'][0][T].mean(1)[:, 2] > .78]
        r_ = np.random.default_rng(11); lock = np.arange(len(P)) // 18; across = np.arange(len(P)) % 3; along = (np.arange(len(P)) % 18) // 3 / 5.; ink = np.clip(r_.random(lock.max() + 1)[lock] * .34 + .30 * (across != 1) + .16 * (along < .1), 0, .75); add(HAIR, P, T, head(P), ink=ink)
        at = lambda x, y, z: toP(np.array([[x, y, z]]))[0]; sc = np.linalg.norm(M[0])
        def lump(x, y, z, a, b, c, ridge=.06): P, T = blob(at(x, y, z), np.array([a, b, c]) * sc, 11, 16, ridge); add(HAIR, P, T, head(P), 260)
        if hs == 'pony': lump(0, 6.62, -.30, .60, .75, .42, .05)
        if hs == 'pony':       # tied high, a thick bunch down the back; in front it is parted and falls round the face
            SN = norms(H0, tri(BF))
            def lay(C, off, n=9):
                C = hp.curve2(C, n); d, i = KD.query(C); i = BODY[i]; o = ((C - H0[i]) * SN[i]).sum(1); return C + SN[i] * np.maximum(0, off - o)[:, None]
            r_ = np.random.default_rng(4); taper = lambda w, n=9: w * np.array([np.interp(q, [0, .15, .6, 1], [.55, 1, .85, .10]) for q in np.linspace(0, 1, n)])
            def strand(C, w, off, ink): P, T = tube(lay(C, off), taper(w), 6, .55); add(HAIR, toP(P), T, head(P), ink=np.full(len(P), ink))
            for k in range(9):          # the long side, over her brow and down past the cheek
                q = k / 8; j = r_.normal(0, .03, 3); strand([(.22 - .12 * q, 7.90 + .06 * q, .80 - .1 * q), (-.08 - .16 * q, 7.88 - .02 * q, 1.02 - .06 * q), (-.38 - .10 * q, 7.60 + .03 * q, .98 - .1 * q), (-.62 - .06 * q, 7.22, .72 - .1 * q), (-.72 - .05 * q, 6.80, .58 - .14 * q), (-.70 - .04 * q + j[0], 6.36 + .20 * q, .60 - .20 * q), (-.52 - .14 * q, 5.98 + .30 * q, .66 - .25 * q)], .125, .08 + .05 * (k % 3), .12 * (k % 2) + .1 * r_.random())
            for k in range(7):          # the short side
                q = k / 6; strand([(.22 + .02 * q, 7.90 + .04 * q, .80 - .08 * q), (.46 + .05 * q, 7.70, .86 - .08 * q), (.66 + .04 * q, 7.26, .64 - .08 * q), (.74 + .03 * q, 6.82, .52 - .12 * q), (.66 + .06 * q, 6.36 + .22 * q, .56 - .2 * q)], .115, .08 + .05 * (k % 2), .12 * (k % 2) + .1 * r_.random())
            z = np.linspace(0, 1, 11); mid = np.c_[.10 * np.sin(z * 4.6), 8.02 + .22 * np.sin(np.clip(z * 5, 0, 1) * np.pi) - 3.15 * z ** 1.25, -.72 - .78 * np.sin(np.clip(z * 1.9, 0, 1) * np.pi / 2) + .18 * z]; h = np.clip(z * 1.5 - .25, 0, 1); keep = one('head') * (1 - h[:, None]) + one('tail') * h[:, None]
            for k in range(11):
                an = k * 2.4; ro = (.30 if k else 0) * (.65 + .35 * (k % 2)); w = (np.sin(np.clip(z * 1.15 + .10, 0, 1) * np.pi) ** .6) * ro; C = mid + np.c_[np.cos(an + z * 2.2) * w, np.sin(an) * w * .15 + .05 * np.sin(z * 9 + k), np.sin(an + z * 2.2) * w]; C[:, 1] += z * r_.normal(0, .22); P, T = tube(C, .20 * np.interp(z, [0, .12, .5, .85, 1], [.45, .9, 1, .55, .06]), 7, .8); W = np.r_[np.repeat(keep, 7, 0), keep[:1], keep[-1:]]; add(HAIR, toP(P), T, W, ink=np.full(len(P), .16 * (k % 3)))
            P, T = blob(at(0, 8.06, -.80), np.array([.17, .20, .20]) * sc, 8, 12); add(SCARF, P, T, head(P))
        if hs == 'bun': lump(0, 7.55, -.85, .46, .42, .40, .09)
        if hs == 'puffs': lump(.86, 8.05, .05, .56, .52, .54, .12); lump(-.86, 8.05, .05, .56, .52, .54, .12)
        if hs == 'tail': z = np.linspace(0, 1, 9); C = np.array([at(.05 * np.sin(q * 9), 7.3 - 2.5 * q, -.72 - .28 * np.sin(q * 3)) for q in z]); P, T = tube(C, .22 * (1 - .75 * z) * (1 + .2 * np.sin(z * 22)), 9); h = np.clip(z * 1.3, 0, 1); W = np.r_[np.repeat(one('head') * (1 - h[:, None]) + one('chest') * h[:, None], 9, 0), one('head')[None], one('chest')[None]]; add(HAIR, P, T, W, 200)
    if wear.get('beard'):       # a beard of locks from cheek to chin
        r_ = np.random.default_rng(9); L = []; full = wear['beard']; q = H0[BODY]; ok = (q[:, 1] < 6.95) & (q[:, 1] > 5.98) & (q[:, 2] > .22) & (np.abs(q[:, 0]) < .74) & (WM[BODY][:, BI['head']] > .5); ax = np.abs(q[:, 0]); ok &= (q[:, 1] < 6.32 + np.clip(ax - .22, 0, 1) * 1.5) | ((np.abs(q[:, 1] - 6.62) < .055) & (ax < .27)); c = np.nonzero(ok)[0]; nn = norms(H0, tri(BF))[BODY]
        for i in r_.permutation(c)[:170]:
            p = q[i]; n = nn[i]; l = (.34 + .25 * r_.random()) * full * (1.25 if p[1] < 6.35 and ax[i] < .4 else .7) * (.6 if p[1] > 6.55 and ax[i] < .3 else 1); d = np.array([np.sign(p[0]) * (.55 if p[1] > 6.5 and ax[i] < .3 else -.10), -1, .35]); t = np.linspace(0, 1, 4)[:, None]; C = p + n * .02 + d * l * t + n * .16 * np.sin(t * 2.6); L.append(tube(C, np.array([.055, .075, .06, .012]), 4))
        P, T = join(L); add(HAIR, toP(P), T, head(P), 3000)
        under = BF[(WM[:, BI['head']][BF].min(1) > .5) & (q0[:, 1] < 6.30 + np.clip(np.abs(q0[:, 0]) - .25, 0, 1) * 1.4) & (q0[:, 1] > 5.95) & (q0[:, 2] > .2)]; add(HAIR, V + n0 * .05, tri(under), WM, 200)
    if hat == 'kerchief':
        c2 = BF[(WM[:, BI['head']][BF].min(1) > .8) & ((q0[:, 1] > hline + .10) | ((q0[:, 2] < .25) & (q0[:, 1] > 6.35)))]; add(HAT, V + n0 * (.13 + .03 * np.sin(V[:, :1] * 9 + V[:, 1:2] * 7)), tri(c2), WM, 900); P, T = blob(toP(np.array([[0, 6.75, -.95]]))[0], np.array([.20, .16, .16]), 7, 9, .15); add(HAT, P, T, head(P))
        for sx in (1, -1): z = np.linspace(0, 1, 5); P, T = tube(np.array([toP(np.array([[sx * (.05 + .30 * k), 6.72 - .62 * k, -1.0 - .1 * k]]))[0] for k in z]), .05 + .11 * z, 6, .3); add(HAT, P, T, head(P))
    if hat in ('cap', 'tall'):
        c = lambda y, z: toP(np.array([[0, y, .28 + z]]))[0]; sc = np.linalg.norm(M[0]); h = 1.0 if hat == 'cap' else 1.5; P, T = tube([c(7.62, .02), c(7.75, .02), c(7.92, .0), c(7.94, .0), c(8.10 + .25 * (h - 1), -.02), c(8.28 + .8 * (h - 1), -.02), c(8.36 + .8 * (h - 1), -.02)], np.array([.90, .92, .93, 1.0, 1.16 / h ** .5, 1.12 / h ** .5, .55 / h ** .3]) * sc * 1.02, 22, 1.08); add(HAT, P, T, head(P), 500)
        P, T = tube([c(7.66, .02), c(7.90, .02)], .945 * sc, 22, 1.08); add(BELT, P, T, head(P), 200); a = np.linspace(-1.15, 1.15, 11); R = [np.stack([np.r_[toP(np.array([[np.sin(q) * k * .95, 7.70 - .26 * j - .10 * np.cos(q) * j * 0 - .05 * (1 - np.cos(q)), .30 + np.cos(q) * k * 1.03]]))[0]] for q in a]) for j, k in ((0, .90), (.5, 1.12), (1, 1.30))]; P = np.concatenate(R); F = np.array([(i * 11 + j, i * 11 + j + 1, (i + 1) * 11 + j + 1, (i + 1) * 11 + j) for i in range(2) for j in range(10)]); P, T = join([(P, tri(F)), (P - [0, .05, 0], tri(F)[:, ::-1])]); add(BELT, P, T, head(P)); P, T = blob(c(7.86, .99 * 1.03 * .97), np.array([.13, .15, .05]) * sc, 6, 8); add(METAL, P, T, head(P))
    if hat == 'chef':       # a band, and a soft white cloud above it
        c = lambda y, z: toP(np.array([[0, y, .28 + z]]))[0]; sc = np.linalg.norm(M[0]); P, T = tube([c(7.58, .02), c(7.80, .02), c(8.40, .0)], np.array([.92, .94, .95]) * sc * 1.02, 22, 1.08); add(HAT, P, T, head(P), 300)
        for k in range(8): a = k * .785; P, T = blob(toP(np.array([[np.sin(a) * .62, 8.62 + .10 * np.sin(k * 2.4), .24 + np.cos(a) * .62]]))[0], np.array([.46, .42, .46]) * sc, 8, 10, .1); add(HAT, P, T, head(P), 120)
        P, T = blob(c(8.90, .0), np.array([.74, .40, .74]) * sc, 9, 12, .12); add(HAT, P, T, head(P), 200)
    return finish(name, parts, H, foot, s, drawing(draw))


def finish(name, parts, H, foot, s, pic):
    place = lambda P: (P - [0, foot, 0]) * s; joints = np.array([place(H[b][None])[0] for b in BONES]); vp, vn, vs, vw, vu, vd, tr = [], [], [], [], [], [], []; base = 0; ne = len(EXPR)
    for q in parts:
        P, T, W = q['P'], q['T'], q['W']; full = norms(P, T) if 'N' not in q else q['N']; a, t, ids = fewer(P, T, q['n']); keep = len(a) == len(ids) and np.allclose(a, P[ids], atol=1e-4); an = full[ids] if keep else norms(a, t)
        uv = q['uv'][ids] if 'uv' in q else np.c_[-(q['ink'][ids] if 'ink' in q else np.zeros(len(a))), np.zeros(len(a))]
        vp.append(place(a)); vn.append(an); vs.append(np.full(len(a), q['slot'])); vw.append(W[ids]); vu.append(uv); tr.append(t + base); base += len(a)
        if 'D' in q: vd.append(q['D'][ids] * s)
    C = np.concatenate; vp, vn, vs, vw, vu, vd, tr = map(C, (vp, vn, vs, vw, vu, vd, tr)); nd = len(vd)
    # dark where little light gets in: under the collar, between arm and side, under the chin
    tree = BVHTree.FromPolygons(vp.tolist(), tr.tolist()); r = np.random.default_rng(1); rays = r.normal(0, 1, (22, 3)); rays /= np.linalg.norm(rays, axis=1, keepdims=True); occ = np.zeros(len(vp)); size = vp[:, 1].max() * .10
    for i in range(nd, len(vp)):
        if vu[i, 0] < 0 or vs[i] in (EYE, HAIR): continue
        n = vn[i]; o = Vector(vp[i] + n * .006); h = 0
        for d in rays:
            if d @ n < 0: d = -d
            if d @ n > .15 and tree.ray_cast(o, Vector(d), size)[0] is not None: h += 1
        occ[i] = h / 22
    k = occ > .02; vu[k, 0] = -np.clip((occ[k] - .28) * 1.1, 0, .62); print(name, 'corners', len(vp), 'triangles', len(tr), 'head', nd, 'tall', vp[:, 1].max().round(2), flush=True); assert len(vp) < 65000
    I16 = lambda x, k: np.clip(np.round(x * k), -32767, 32767).astype('>i2').tobytes(); I8 = lambda x: np.clip(np.round(x * 127), -127, 127).astype('i1').tobytes(); b, w = four(vw)
    return b''.join([name.encode().ljust(12, b' '), struct.pack('>4H', len(vp), len(tr), nd, FACE), joints.astype('>f4').tobytes(), I16(vp, 12000), I8(vn), vs.astype('u1').tobytes(), b.tobytes(), w.tobytes(), I16(vu, 30000), I16(vd, 100000), tr.astype('>u2').tobytes(), pic.tobytes()])


if __name__ == '__main__':
    only = sys.argv[3:]; L = [p for p in PEOPLE if not only or p[0] in only]; out = b''.join(make(*p) for p in L); open(OUT, 'wb').write(struct.pack('>3H', len(L), len(BONES), len(EXPR)) + out)
