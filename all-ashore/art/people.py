"""Makes assets/people.bin: every person of the game as a plain body for the wash, the edges for the drawn outline, and the places
where brush strokes sit. Usage: people.py <folder with MakeHuman's CC0 data and mh.py, face.py, headpaint.py> assets/people.bin

Bodies come from MakeHuman's public-domain (CC0) base mesh and targets. Clothes are its own helper shapes, cut and recoloured.
"""
import sys, struct, pickle
ROOT = sys.argv[1]; sys.path.insert(0, ROOT + '/src')
import os; OUT = os.path.abspath(sys.argv[2]); os.chdir(ROOT)
import bpy, numpy as np, cv2, mh, face, headpaint as hp
from scipy.spatial import cKDTree

BONES = ['pelvis', 'spine', 'chest', 'neck', 'head', 'clavL', 'armL', 'foreL', 'handL', 'fingL', 'clavR', 'armR', 'foreR', 'handR', 'fingR',
         'thighL', 'shinL', 'footL', 'thighR', 'shinR', 'footR', 'flapFL', 'flapFR', 'flapBL', 'flapBR', 'tail']
BI = {b: i for i, b in enumerate(BONES)}
HEAD = {'pelvis': 'spine05', 'spine': 'spine04', 'chest': 'spine02', 'neck': 'neck01', 'head': 'head', 'clavL': 'clavicle.L', 'armL': 'upperarm01.L',
        'foreL': 'lowerarm01.L', 'handL': 'wrist.L', 'fingL': 'finger3-1.L', 'clavR': 'clavicle.R', 'armR': 'upperarm01.R', 'foreR': 'lowerarm01.R', 'handR': 'wrist.R',
        'fingR': 'finger3-1.R', 'thighL': 'upperleg01.L', 'shinL': 'lowerleg01.L', 'footL': 'foot.L', 'thighR': 'upperleg01.R', 'shinR': 'lowerleg01.R', 'footR': 'foot.R'}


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


NV = len(face.V0)
WM = np.zeros((NV, len(BONES)), 'f4')
for b, l in mh.W.items():
    if l:
        a = np.array(l); WM[a[:, 0].astype(int), BI[group(b)]] += a[:, 1]
WM /= np.maximum(WM.sum(1, keepdims=True), 1e-6)
FG = lambda n: face.F[face.G == n]
A = 'macrodetails/'
SKIN, EYE, HAIR, TOP, SCARF, GLOVE, LEGS, BOOT, BELT, HAT, PUPIL, LASH = range(12)


def body(sex, age, build, folk, **more):
    d = {}
    for f, w in folk.items(): d[f'{A}{f}-{sex}-{age}'] = w
    m = {'lean': 'averagemuscle-minweight', 'plain': 'averagemuscle-averageweight', 'strong': 'maxmuscle-averageweight', 'big': 'averagemuscle-maxweight', 'huge': 'maxmuscle-maxweight', 'frail': 'minmuscle-minweight'}[build]
    d[f'{A}universal-{sex}-{age}-{m}'] = 1.
    d.update({k: v for k, v in more.items()}); return d


CA, AF, AS = {'caucasian': 1.}, {'african': 1.}, {'asian': 1.}
MIX = {'caucasian': .5, 'african': .5}
eyes = {'eyes/@-eye-scale-incr': .9, 'eyes/@-eye-height2-incr': .3}
PEOPLE = [
    # name, body, height in metres, how much bigger the head, clothes
    ('hero', dict(face.HERO, **{'head/head-age-decr': .9, 'cheek/@-cheek-volume-decr': 0., 'cheek/@-cheek-volume-incr': .35, 'nose/nose-hump-incr': .1, 'chin/chin-prominent-incr': 0.}), 1.66, 1.13, dict(top='coat', skirt=.52, scarf=1, gloves=1, boots=1, belt=1, hair='curls')),
    ('brother', body('male', 'young', 'frail', MIX, **eyes, **{'head/head-age-decr': 1., 'cheek/@-cheek-volume-incr': .5}), 1.22, 1.30, dict(top='jersey', scarf=1, boots=1, hair='mop')),
    ('captain', body('male', 'old', 'big', CA), 1.80, 1.02, dict(top='coat', skirt=.40, boots=1, belt=1, hair='short', beard=1, hat='cap')),
    ('netwife', body('female', 'old', 'big', AS), 1.60, 1.04, dict(top='jersey', skirt=.95, belt=1, hair='bun', hat='kerchief', scarf=1)),
    ('diver', body('male', 'young', 'huge', AF), 1.92, .98, dict(top='jersey', gloves=1, boots=1, belt=1, hair='none', scarf=1)),
    ('bellgirl', body('female', 'young', 'frail', AF, **eyes, **{'head/head-age-decr': 1., 'cheek/@-cheek-volume-incr': .5}), 1.15, 1.32, dict(top='coat', skirt=.75, boots=1, hair='puffs')),
    ('stoker', body('female', 'young', 'strong', CA), 1.76, 1.02, dict(top='jersey', gloves=1, boots=1, belt=1, hair='short', hat='kerchief')),
    ('sailmaker', body('male', 'old', 'lean', AS), 1.68, 1.04, dict(top='coat', skirt=.30, scarf=1, hair='tail', beard=1)),
    ('fiddler', body('male', 'young', 'lean', MIX), 1.78, 1.02, dict(top='coat', skirt=.5, scarf=1, boots=1, hair='mop')),
    ('keeper', body('female', 'old', 'lean', CA), 1.66, 1.03, dict(top='coat', skirt=.95, belt=1, hair='bun', gloves=1)),
    ('man', body('male', 'young', 'plain', CA), 1.78, 1.0, dict(top='jersey', boots=1, hair='short', hat='cap')),
    ('woman', body('female', 'young', 'plain', MIX), 1.66, 1.02, dict(top='jersey', skirt=.95, hair='bun', scarf=1)),
    ('child', body('male', 'young', 'frail', AS, **eyes, **{'head/head-age-decr': 1.}), 1.05, 1.34, dict(top='jersey', boots=1, hair='mop', scarf=1)),
]
EXPR = {'blink': ({'@UpperLidClosed': 1., '@LowerLidUp': .4}, None),
        'fear': ({'@UpperLidOpen': .4, 'JawDrop': .30}, {'eyebrows/eyebrows-trans-up': .7, 'eyebrows/eyebrows-angle-up': 1., 'mouth/mouth-angles-down': .45}),
        'anger': ({'@UpperLidClosed': .10, '@LowerLidUp': .65, 'NoseWrinkler': .35}, {'eyebrows/eyebrows-trans-down': .7, 'eyebrows/eyebrows-angle-down': .9, 'mouth/mouth-angles-down': .65}),
        'joy': ({'@UpperLidClosed': .12, '@LowerLidUp': .55}, {'mouth/mouth-angles-up': 1.1, 'mouth/mouth-scale-horiz-incr': .75, 'cheek/@-cheek-volume-incr': .5, 'eyebrows/eyebrows-trans-up': .5}),
        'sad': ({'@UpperLidClosed': .35, '@LowerLidUp': .2}, {'mouth/mouth-angles-down': .9, 'eyebrows/eyebrows-angle-up': 1.1})}

# how dark and how red the painted face is, laid out flat; the same for everybody because the mesh is the same
hid, hF, huv = hp.layout(); huv = huv.reshape(-1, 4, 2)
alb = np.nan_to_num(pickle.load(open(ROOT + '/mh/hero_PORTRAIT_s.pkl', 'rb'))[0]['alb']).astype('f4')
lum = alb.mean(2); cov = (lum > .01).astype('f4'); blur = lambda a, s: cv2.GaussianBlur(a, (0, 0), s)
ref = blur(lum * cov, 60) / np.maximum(blur(cov, 60), 1e-3); DK = np.clip(1.12 - lum / np.maximum(ref, 1e-3), 0, 1) * cov; DK = np.clip((DK - .22) / .35, 0, 1)
rg = alb[..., 0] / np.maximum(alb[..., 1], 1e-3); RD = np.clip((rg / np.maximum(blur(rg * cov, 80) / np.maximum(blur(cov, 80), 1e-3), 1e-3) - 1.10) / .25, 0, 1) * cov


def norms(P, T):
    n = np.zeros_like(P); f = np.cross(P[T[:, 1]] - P[T[:, 0]], P[T[:, 2]] - P[T[:, 0]])
    for i in range(3): np.add.at(n, T[:, i], f)
    return n / np.maximum(np.linalg.norm(n, axis=1, keepdims=True), 1e-9)


tri = lambda F: np.concatenate([F[:, [0, 1, 2]], F[:, [0, 2, 3]]])


class Part:
    def __init__(s, slot, P, T, W, dens=1., size=1., down=(0, -1, 0), delta=None, tint=None, tris=300, keep=False):
        s.slot, s.P, s.T, s.W, s.dens, s.size, s.down, s.delta, s.tint, s.tris, s.keep = slot, P.astype('f8'), T, W, dens, size, np.array(down, float), delta, tint, tris, keep


def cut(F, ok): return F[ok[F].all(1)]


def tube(C, r, W, n=10, squash=1.):
    """a pipe along points C with radii r; W the weights at each point"""
    C = np.array(C, float); m = len(C); r = np.broadcast_to(r, m); d = np.gradient(C, axis=0); d /= np.linalg.norm(d, axis=1, keepdims=True)
    u = np.cross(d, [0, 1., .01]); bad = np.linalg.norm(u, axis=1) < .2; u[bad] = np.cross(d[bad], [1., 0, 0]); u /= np.linalg.norm(u, axis=1, keepdims=True); v = np.cross(d, u); a = np.arange(n) * 2 * np.pi / n
    P = (C[:, None] + r[:, None, None] * (np.cos(a)[None, :, None] * u[:, None] + squash * np.sin(a)[None, :, None] * v[:, None])).reshape(-1, 3)
    F = np.array([(i * n + j, i * n + (j + 1) % n, (i + 1) * n + (j + 1) % n, (i + 1) * n + j) for i in range(m - 1) for j in range(n)])
    P = np.r_[P, C[:1], C[-1:]]; W = np.asarray(W, 'f4'); W = np.r_[np.repeat(W, n, 0), W[:1], W[-1:]]
    caps = [(m * n, (j + 1) % n, j) for j in range(n)] + [(m * n + 1, (m - 1) * n + j, (m - 1) * n + (j + 1) % n) for j in range(n)]
    T = np.r_[tri(F), np.array(caps)]
    f = np.cross(P[T[:, 1]] - P[T[:, 0]], P[T[:, 2]] - P[T[:, 0]]); out = (f * (P[T].mean(1) - C.mean(0))).sum()
    return P, (T if out > 0 else T[:, ::-1]), W


def ball(c, r, w, n=9):
    t = np.linspace(.02, np.pi - .02, n); C = np.array([(0, -np.cos(x), 0) for x in t]) * r + c; return tube(C, np.sin(t) * np.max(np.asarray(r)[[0, 2]]), np.repeat(w[None], n, 0), 10)


def one(b): w = np.zeros(len(BONES), 'f4'); w[BI[b]] = 1; return w


def hairline(rel): return np.interp(rel[:, 2], [-.6, -.1, .12, .3, .75], [-.42, -.05, .22, .42, .62])


def make(name, spec, height, headbig, wear):
    V = mh.morph(face.V0, spec); D = {}
    for e, (u, x) in EXPR.items():
        q = mh.morph(V, x) if x else V.copy(); D[e] = mh.pose(q, mh.unit_rots(u))[0] - V
    J = mh.joints(V); B = mh.SK['bones']; H = {b: J[B[HEAD[b]]['head']] for b in HEAD}
    bodyV = np.unique(FG('body')); foot = V[bodyV][:, 1].min(); s = height / (V[bodyV][:, 1].max() - foot)
    hw = WM[:, BI['head']] + .5 * WM[:, BI['neck']]; base = H['neck'].copy()
    k = 1 + (headbig - 1) * hw[:, None]; V = base + (V - base) * k
    for e in D: D[e] = D[e] * headbig
    for b in ('head',): H[b] = base + (H[b] - base) * headbig
    parts = []; N = np.zeros_like(V); T = tri(FG('body')); N = norms(V, T); tw = norms(V, tri(FG('helper-tights'))); w = WM
    legs = w[:, [BI[x] for x in ('thighL', 'thighR', 'shinL', 'shinR', 'footL', 'footR', 'pelvis')]].sum(1)
    hand = w[:, [BI[x] for x in ('handL', 'handR', 'fingL', 'fingR')]].sum(1); ft = w[:, [BI['footL'], BI['footR']]].sum(1); shin = w[:, [BI['shinL'], BI['shinR']]].sum(1)
    headw = w[:, BI['head']] + w[:, BI['neck']]
    # face and neck, from the painted layout
    P = V[hid]; hdn = headw[hid]; ok = hdn[hF].min(1) > .35
    ey_, hj_, top__ = V[np.unique(FG('helper-l-eye'))].mean(0), H['head'], V[bodyV][:, 1].max(); hr = (P[hF].mean(1) - [0, ey_[1], hj_[2]]) / (top__ - hj_[1]); scalp = hr[:, 1] > hairline(hr) + .06; ok &= ~(scalp & (wear['hair'] != 'none')); Fh = hF[ok]; uvh = huv[ok]
    parts.append(('face', P, Fh, uvh, WM[hid], {e: D[e][hid] for e in D}, V[np.unique(FG('helper-l-eye'))].mean(0)[1]))
    t = FG('helper-tights'); hem = V[t].mean(1); yw = H['pelvis'][1]; kn = H['shinL'][1]; an = H['footL'][1]
    q = lambda F, off, slot, **kw: parts.append(Part(slot, V + tw * off, tri(F), WM, **kw))
    lw = legs[t].mean(1); hh = hand[t].mean(1); sh = V[t].mean(1)[:, 1]
    topf = t[(lw < .55) & (hh < .5) & ((w[:, BI['neck']] + w[:, BI['head']])[t].mean(1) < .25)]; q(topf, .13 if wear['top'] == 'coat' else .06, TOP, dens=1.1, tris=520)
    hands = FG('body'); hands = hands[hand[hands].min(1) > .4]
    parts.append(Part(GLOVE if wear.get('gloves') else SKIN, V + N * (.03 if wear.get('gloves') else 0), tri(hands), WM, dens=2.2, size=.55, tris=460))
    bt = wear.get('boots'); top_ = an + (kn - an) * .55; leg = t[(lw >= .5)]; ly = V[leg].mean(1)[:, 1]
    q(leg[ly > (top_ if bt else an - .1) - .25], .05, LEGS, tris=420)
    lo = leg[ly <= (top_ if bt else an + .15)]; parts.append(Part(BOOT, V + tw * (.12 if bt else .07), tri(lo), WM, dens=1.2, tris=300))
    # skirt or coat tails: flaps that swing by themselves
    for i, (sx, sz) in enumerate(((1, 1), (-1, 1), (1, -1), (-1, -1))): H[('flapFL', 'flapFR', 'flapBL', 'flapBR')[i]] = np.array([sx * H['thighL'][0] * 1.0, H['thighL'][1] + .25, H['thighL'][2] + sz * .35])
    if wear.get('skirt'):
        f = FG('helper-skirt'); y0 = H['thighL'][1] + 1.0; y1 = an; low = y0 - (y0 - y1) * wear['skirt']; f = f[V[f].mean(1)[:, 1] > low]; ids = np.unique(f); g = np.searchsorted(ids, f); S = V[ids].copy(); W = np.zeros((len(ids), len(BONES)), 'f4')
        c = np.array([0, 0, H['pelvis'][2]]); d = (S - c)[:, [0, 2]]; r = np.maximum(np.hypot(*d.T), 1e-3); lwv = np.clip((H['thighL'][1] + .35 - S[:, 1]) / 1.0, 0, 1); grow = 1 + .10 + .16 * np.clip((y0 - S[:, 1]) / 5, 0, 1); S[:, [0, 2]] = c[[0, 2]] + d * grow[:, None]
        fx = np.clip(d[:, 0] / r * 1.4 * .5 + .5, 0, 1); fz = np.clip(d[:, 1] / r * 1.4 * .5 + .5, 0, 1)
        for n_, u in (('flapFL', fx * fz), ('flapFR', (1 - fx) * fz), ('flapBL', fx * (1 - fz)), ('flapBR', (1 - fx) * (1 - fz))): W[:, BI[n_]] = u * lwv
        W[:, 0] = 1 - lwv; Tt = tri(g); inner = Tt[:, ::-1]; parts.append(Part(TOP if wear['top'] == 'coat' else LEGS, S, Tt, W, dens=1.1, tris=260)); parts.append(Part(LEGS, S * [.985, 1, .985], inner, W, dens=.35, tris=120))
    if wear.get('belt'):
        a = np.linspace(0, 2 * np.pi, 19); yy = H['spine'][1] - .1; ring = V[np.unique(t)]; ring = ring[(abs(ring[:, 1] - yy) < .3) & (abs(ring[:, 0]) < 2.2)]; rx, rz, cz = abs(ring[:, 0]).max(), np.ptp(ring[:, 2]) / 2, ring[:, 2].mean() * .5 + (ring[:, 2].max() + ring[:, 2].min()) * .25
        C = np.c_[np.sin(a) * (rx + .17), np.full(19, yy), cz + np.cos(a) * (rz + .17)]; P_, T_, W_ = tube(C, .13, np.repeat((one('spine') * .6 + one('pelvis') * .4)[None], 19, 0), 6); parts.append(Part(BELT, P_, T_, W_, down=(1, 0, 0), tris=140))
    nk = H['neck']; cz = nk[2] + .05
    if wear.get('scarf'):
        for r, y, th in ((1.12, .02, .32), (.98, .42, .27)):
            a = np.linspace(0, 2 * np.pi, 17); C = np.c_[np.sin(a) * r, nk[1] + y - .30 + .10 * np.sin(a * 2 + y * 9) - .16 * np.cos(a), cz + np.cos(a) * r * .95]; P_, T_, W_ = tube(C, th, np.repeat((one('neck') * .6 + one('chest') * .4)[None], 17, 0), 7); parts.append(Part(SCARF, P_, T_, W_, dens=2, size=.65, down=(1, .2, 0), tris=200))
        z = np.linspace(0, 1, 7); C = np.c_[.55 + .15 * z, nk[1] - .35 - 2.6 * z, np.full(7, cz - 1.15) - .25 * z]; ww = np.stack([one('chest') * (1 - x) + one('tail') * x for x in np.clip(z * 2.5, 0, 1)]); P_, T_, W_ = tube(C, .34 + .1 * z, ww, 7, .35); parts.append(Part(SCARF, P_, T_, W_, dens=1.2, tris=70)); H['tail'] = C[1]
    H.setdefault('tail', nk + [0, -.2, -.9])
    # hair: the crown of the head, blown up a little
    hb = FG('body'); hc = headw[hb].min(1) > .9; hb = hb[hc]; hy = V[hb].mean(1); hj = H['head']; top_y = V[bodyV][:, 1].max(); hgt = top_y - hj[1]; eye = V[np.unique(FG('helper-l-eye'))].mean(0); chin = V[np.unique(hb)][:, 1].min()
    rel = (hy - [0, eye[1], hj[2]]) / hgt; hs = wear['hair']; hat = wear.get('hat')
    line = hairline(rel); crown = hb[rel[:, 1] > line]
    ears = np.abs(rel[:, 0]) > 9
    if hs != 'none':
        th = {'bun': .12, 'short': .10, 'mop': .26, 'puffs': .13, 'tail': .12, 'curls': .16}[hs]; parts.append(Part(HAIR, V + N * th, tri(crown), WM, dens=2.4, size=.55, down=(0, -.5, -1), tris=260))
        def lump(c, r): P_, T_, W_ = ball(np.array(c), np.array(r), one('head')); parts.append(Part(HAIR, P_, T_, W_, dens=2.4, size=.5, down=(0, -.6, -1), tris=110))
        bk = V[np.unique(hb)][:, 2].min()
        if hs == 'bun': lump((0, eye[1] + .35 * hgt, bk - .25), (.62, .58, .55)); lump((.55, eye[1] + .56 * hgt, eye[2] - .55), (.40, .22, .50)); lump((-.45, eye[1] + .60 * hgt, eye[2] - .50), (.50, .20, .50))
        if hs == 'curls':  # a girl's thick hair: a knot behind, curls over the brow and down beside the cheeks
            lump((0, eye[1] + .72 * hgt, bk - .15), (.80, .74, .70))
            for x, y, z_, q in ((.10, .62, -.10, .44), (.62, .56, -.28, .42), (-.52, .60, -.22, .46), (.98, .25, -.75, .36), (-.98, .27, -.75, .36), (1.02, -.05, -.98, .33), (-1.02, -.03, -.98, .33), (.98, -.33, -1.02, .28), (-.98, -.31, -1.02, .28), (0, .85, -1.0, .60)): lump((x, eye[1] + y * hgt, eye[2] + z_), (q, q * .9, q))
        if hs == 'mop':
            for i in range(9): a = i * 2.4; lump((np.sin(a) * .62, top_y - .28 + .1 * np.cos(a * 3), hj[2] + .15 + np.cos(a) * .72), (.42, .36, .42))
        if hs == 'puffs': lump((1.0, eye[1] + .75 * hgt, hj[2] - .2), (.62, .6, .62)); lump((-1.0, eye[1] + .75 * hgt, hj[2] - .2), (.62, .6, .62))
        if hs == 'tail':
            z = np.linspace(0, 1, 6); C = np.c_[z * 0, eye[1] + .2 - 2.4 * z, bk - .15 - .3 * z]; P_, T_, W_ = tube(C, .3 - .2 * z, np.repeat((one('head') * .5 + one('chest') * .5)[None], 6, 0), 7); parts.append(Part(HAIR, P_, T_, W_, tris=70))
    if wear.get('beard'):
        fr = hb[(rel[:, 1] < -.38) & (rel[:, 2] > .15) & (hy[:, 1] > chin + .1)]; parts.append(Part(HAIR, V + N * .16 + np.array([0, -.05, .06]), tri(fr), WM, dens=2, size=.7, tris=120))
    if hat == 'kerchief':
        parts.append(Part(HAT, V + N * .22, tri(hb[rel[:, 1] > line - .06]), WM, dens=2, size=.6, down=(1, -.6, -.4), tris=240))
    if hat == 'cap':
        cy = eye[1] + .50 * hgt; c = np.array([0, cy, hj[2] + .12]); P_, T_, W_ = tube([c + (0, -.05, 0), c + (0, .30, 0), c + (0, .50, 0), c + (0, .62, 0)], [1.02, 1.08, 1.30, .9], np.repeat(one('head')[None], 4, 0), 14); parts.append(Part(HAT, P_, T_, W_, dens=2, size=.6, down=(1, 0, 0), tris=120))
        P_, T_, W_ = tube([c + (0, -.05, .75), c + (0, -.1, 1.05), c + (0, -.2, 1.35)], [.75, .72, .5], np.repeat(one('head')[None], 3, 0), 10, .12); parts.append(Part(BELT, P_, T_, W_, down=(1, 0, 0), tris=50))
    for g, sx in (('helper-l-eye', 1), ('helper-r-eye', -1)):
        f = FG(g); ids = np.unique(f); c = V[ids].mean(0); V = V.copy(); V[ids] = c + (V[ids] - c) * .95 - [0, 0, .015]; parts.append(Part(EYE, V, tri(f), WM, dens=22, size=.10, tris=70)); ids = np.unique(f); c = V[ids].mean(0); r = np.ptp(V[ids][:, 1]) / 2; P_, T_, W_ = tube([c + (0, 0, r * .80), c + (0, 0, r * .99)], [r * .60, r * .46], np.repeat(one('head')[None], 2, 0), 9); parts.append(Part(PUPIL, P_, T_, W_, dens=60, size=.10, tris=40))
    for g in ('l', 'r'):
        for k, z in (('1', .13), ('2', .08)): parts.append(Part(LASH, V, tri(FG(f'helper-{g}-eyelashes-{k}')), WM, dens=70 if k == '1' else 35, size=z, down=(1, 0, 0), tris=30))
    return finish(name, parts, H, D, foot, s, V)


def simple(P, T, W, n):
    """fewer triangles, by Blender"""
    ids, t = np.unique(T, return_inverse=True); t = t.reshape(T.shape); P = P[ids]; W = W[ids]
    if len(t) <= n: return P, t, W, ids
    me = bpy.data.meshes.new('m'); me.from_pydata(P.tolist(), [], t.tolist()); o = bpy.data.objects.new('m', me); bpy.context.collection.objects.link(o)
    m = o.modifiers.new('d', 'DECIMATE'); m.ratio = n / len(t); m.use_collapse_triangulate = True; e = o.evaluated_get(bpy.context.evaluated_depsgraph_get()).to_mesh(); v = np.zeros(len(e.vertices) * 3, 'f4'); e.vertices.foreach_get('co', v); v = v.reshape(-1, 3).astype('f8').copy(); f = np.array([list(p.vertices) for p in e.polygons]); bpy.data.objects.remove(o)
    q = cKDTree(P).query(v)[1]; return v, f, W[q], ids[q]


def four(W):
    o = np.argsort(-W, 1)[:, :4]; w = np.take_along_axis(W, o, 1); w = w / np.maximum(w.sum(1, keepdims=True), 1e-6); return o.astype('u1'), np.round(w * 255).astype('u1')


def finish(name, parts, H, D, foot, s, V):
    r = np.random.default_rng(7); place = lambda P: (P - [0, foot, 0]) * s; joints = np.array([place(H[b][None])[0] for b in BONES])
    vp, vn, vs, vw, vd, tr, eg = [], [], [], [], [], [], []; pf = []; pp, pn, pt, ps, pc, pz, pw, pd = [], [], [], [], [], [], [], []; base = 0; E = list(EXPR)
    for q in parts:
        tint = None
        if isinstance(q, tuple):
            _, P, F, uv, W, dd, ey = q; T = tri(F); UV = np.concatenate([uv[:, [0, 1, 2]], uv[:, [0, 2, 3]]]); slot, dens, size, down, tris = SKIN, 9., .27, np.array([0, -1., 0]), 1300; dl = np.stack([dd[e] for e in E], 1)
        else: P, T, W, slot, dens, size, down, tris = q.P, q.T, q.W, q.slot, q.dens, q.size, q.down, q.tris; UV = None; dl = np.stack([D[e] for e in E], 1) if len(P) == len(V) else None
        n = norms(P, T); a, t, w, src = simple(P, T, W, tris); an = norms(a, t); vp.append(place(a)); vn.append(an); vs.append(np.full(len(a), slot)); vw.append(w); vd.append((dl[src] * s) if dl is not None else np.zeros((len(a), len(E), 3))); tr.append(t + base)
        # edges between two triangles
        fn = np.cross(a[t[:, 1]] - a[t[:, 0]], a[t[:, 2]] - a[t[:, 0]]); fn /= np.maximum(np.linalg.norm(fn, axis=1, keepdims=True), 1e-9); m = {}
        if slot not in (EYE, PUPIL, LASH, HAIR) and UV is None:
            for i, x in enumerate(t):
                for j in range(3): m.setdefault(tuple(sorted((x[j], x[(j + 1) % 3]))), []).append(i)
            for (i, j), f in m.items(): eg.append((i + base, j + base, fn[f[0]], fn[f[1]] if len(f) > 1 else -fn[f[0]]))
        base += len(a)
        ar = np.linalg.norm(np.cross(P[T[:, 1]] - P[T[:, 0]], P[T[:, 2]] - P[T[:, 0]]), axis=1) / 2 * s * s; wt = ar * dens
        if UV is not None:
            c = UV.mean(1); h_ = DK.shape[0]; dk = blur(DK, 9)[np.clip((c[:, 1] * h_).astype(int), 0, h_ - 1), np.clip((c[:, 0] * h_).astype(int), 0, h_ - 1)]; front = np.clip(n[T].mean(1)[:, 2] + .3, .15, 1); wt = wt * (.6 + 3.5 * dk) * front
        cnt = r.poisson(wt * 1500 * (1.7 / np.ptp(V[np.unique(FG('body'))][:, 1]) / s) ** 2); fi = np.repeat(np.arange(len(T)), cnt); u = r.uniform(0, 1, (len(fi), 2)); fl = u.sum(1) > 1; u[fl] = 1 - u[fl]; b = np.c_[1 - u.sum(1), u]; tt = T[fi]; mixv = lambda X: (X[tt] * b.reshape(b.shape + (1,) * (X.ndim - 1))).sum(1)
        p = mixv(P); nn = mixv(n); nn /= np.maximum(np.linalg.norm(nn, axis=1, keepdims=True), 1e-9); w = mixv(W); d = np.tile(down, (len(p), 1))
        if not isinstance(q, tuple) and slot in (TOP, GLOVE, SKIN, LEGS, BOOT) and len(q.P) == len(V):
            for x, y in (('armL', 'foreL'), ('foreL', 'handL'), ('handL', 'fingL'), ('armR', 'foreR'), ('foreR', 'handR'), ('handR', 'fingR'), ('thighL', 'shinL'), ('shinL', 'footL'), ('thighR', 'shinR'), ('shinR', 'footR')): e = H[y] - H[x]; e = e / np.linalg.norm(e); d = d + (w[:, BI[x]] * 2)[:, None] * e
            for x in 'LR': d = d + (w[:, BI['fing' + x]] * 2)[:, None] * (H['fing' + x] - H['hand' + x]) + (w[:, BI['foot' + x]] * 3)[:, None] * np.array([0, 0, 1.])
        if UV is not None:
            uv = (UV[fi] * b[..., None]).sum(1); h_ = DK.shape[0]; yy, xx = np.clip((uv[:, 1] * h_).astype(int), 0, h_ - 1), np.clip((uv[:, 0] * h_).astype(int), 0, h_ - 1); m = np.clip(blur(DK, 5)[yy, xx] * 2.5, 0, 1)[:, None]; d = d * (1 - m) + np.array([1., 0, 0]) * m * 1.2 + np.array([.35, 0, 0]) * np.sign(p[:, :1])
        d = d - (d * nn).sum(1, keepdims=True) * nn; bad = np.linalg.norm(d, axis=1) < .1; d[bad] = np.cross(nn[bad], [1, 0, 0.]); d /= np.maximum(np.linalg.norm(d, axis=1, keepdims=True), 1e-9)
        c = np.ones((len(p), 3)) * (1 if slot != EYE else np.clip(.95 - .5 * np.abs(p[:, 0] - P[np.unique(T)][:, 0].mean()) / np.ptp(P[np.unique(T)][:, 0]), .5, 1)[:, None]); z = np.full(len(p), size)
        if UV is not None:
            uv = (UV[fi] * b[..., None]).sum(1); h_ = DK.shape[0]; yy, xx = np.clip((uv[:, 1] * h_).astype(int), 0, h_ - 1), np.clip((uv[:, 0] * h_).astype(int), 0, h_ - 1); dk = DK[yy, xx]; rd = RD[yy, xx]; near = blur(DK, 7)[yy, xx]; ok = np.clip((nn[:, 2] - .15) / .25, 0, 1) * np.clip((ey + .62 - p[:, 1]) / .15, 0, 1); dk = dk * ok; rd = rd * ok; near = near * ok; jaw = np.clip((np.abs(p[:, 0]) - .36) / .15, 0, 1) + np.clip((ey - .92 - p[:, 1]) / .1, 0, 1); dk = dk * (1 - .85 * np.clip(jaw, 0, 1) * (p[:, 1] < ey - .25)); nn = nn + np.c_[np.zeros(len(p)), .55 * np.clip((nn[:, 2] + .3) / .5, 0, 1) * (p[:, 1] < ey), np.zeros(len(p))]; nn /= np.linalg.norm(nn, axis=1, keepdims=True)
            c = c * (1 - .86 * dk[:, None]); c = c * (1 - rd[:, None] * np.array([-.12, .38, .20])); z = z * (1 - .55 * np.clip(near * 1.6, 0, 1))
        pf.append(np.full(len(p), UV is not None)); pp.append(place(p)); pn.append(nn); pt.append(d); ps.append(np.full(len(p), slot)); pc.append(c); pz.append(z); pw.append(w); pd.append((mixv(dl) * s) if dl is not None else np.zeros((len(p), len(E), 3)))
    C = np.concatenate; vp, vn, vs, vw, vd, tr = map(C, (vp, vn, vs, vw, vd, tr)); pp, pn, pt, ps, pc, pz, pw, pd = map(C, (pp, pn, pt, ps, pc, pz, pw, pd))
    pf = C(pf); lay = r.permutation(len(pp)); order = np.zeros(len(pp)); order[ps == HAIR] = .5; order[pf] = 1; order[pf & (pz < .2)] = 2; order[ps == EYE] = 3; order[ps == PUPIL] = 4; order[ps == LASH] = 5; lay = lay[np.argsort(order[lay], kind='stable')]; pp, pn, pt, ps, pc, pz, pw, pd = (x[lay] for x in (pp, pn, pt, ps, pc, pz, pw, pd))
    print(name, 'verts', len(vp), 'tris', len(tr), 'edges', len(eg), 'strokes', len(pp), 'tall', vp[:, 1].max().round(2)); assert len(vp) < 32000
    o = [name.encode().ljust(12, b' '), struct.pack('>4H', len(vp), len(tr), len(eg), len(pp)), joints.astype('>f4').tobytes()]
    I16 = lambda x, k: np.clip(np.round(x * k), -32767, 32767).astype('>i2').tobytes(); I8 = lambda x: np.clip(np.round(x * 127), -127, 127).astype('i1').tobytes()
    b, w = four(vw); o += [I16(vp, 12000), I8(vn), vs.astype('u1').tobytes(), b.tobytes(), w.tobytes(), I16(vd, 100000), tr.astype('>u2').tobytes()]
    o += [np.array([e[:2] for e in eg]).astype('>u2').tobytes(), I8(np.array([e[2] for e in eg])), I8(np.array([e[3] for e in eg]))]
    b, w = four(pw); o += [I16(pp, 12000), I8(pn), I8(pt), ps.astype('u1').tobytes(), np.clip(np.round(pc * 200), 0, 255).astype('u1').tobytes(), np.round(pz * 100).astype('u1').tobytes(), b.tobytes(), w.tobytes(), I16(pd, 100000)]
    return b''.join(o)


only = sys.argv[3:]; L = [p for p in PEOPLE if not only or p[0] in only]
open(OUT, 'wb').write(struct.pack('>2H', len(L), len(BONES)) + b''.join(make(*p) for p in L))
