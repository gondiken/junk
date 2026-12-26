"""People as mosaics: every part of the body is laid separately, so the stones can travel with the bones."""
import numpy as np, cv2, colorsys
from tess import *

C = lambda s: [int(s[i:i + 2], 16) for i in (0, 2, 4)]
HIP, CHEST, HEAD, ARU, ARL, ALU, ALL, LRU, LRL, LLU, LLL, SKR, SKL, CLK, PROP, VEIL = range(16)
# rest pose: joints of a grown-up 2.3 units tall, facing slightly to the viewer's right
JOINT = {HIP: (0, 1.10), CHEST: (0, 1.25), HEAD: (0, 1.78), ARU: (.25, 1.66), ARL: (.36, 1.30), ALU: (-.25, 1.66), ALL: (-.36, 1.30),
         LRU: (.11, 1.05), LRL: (.12, .56), LLU: (-.11, 1.05), LLL: (-.12, .56), SKR: (.12, 1.05), SKL: (-.12, 1.05), CLK: (0, 1.62), PROP: (.42, .98), VEIL: (0, 1.95)}


def ramp(c, n=5, dark=.30, light=.62):
    """Shades of one colour the way glass comes: dark ones cooler and fuller, light ones warm."""
    r = np.array(c, float) / 255; h, l, s = colorsys.rgb_to_hls(*r); out = []
    for i in range(n):
        t = i / (n - 1) * 2 - 1
        if t < 0: q = np.array(colorsys.hls_to_rgb((h + .025 * -t) % 1, l * (1 + t * (1 - dark)), min(1, s * 1.15))) 
        else: q = r + (np.array([1, .96, .84]) - r) * t * light
        out.append((q * 255).clip(0, 255))
    return out


def ell(cx, cy, rx, ry, n=28, a0=0, a1=2 * np.pi):
    t = np.linspace(a0, a1, n, endpoint=(a1 - a0) < 6.28); return np.c_[cx + rx * np.cos(t), cy + ry * np.sin(t)]


SKIN = [C('f0c49a'), C('d9a074'), C('b87a50'), C('8a5638')]
GOLDS = [C('ffcc50'), C('f2b63c'), C('ffdc7c')]
WHITE = C('f4ead2')


class Man:
    """d: look (dict). q: size of the stones, smaller for pictures seen close."""
    def __init__(self, d, q=1.0, seed=1):
        self.d = d; self.q = q; self.parts = []; self.lines = []; self.rng = np.random.default_rng(seed); self.seed = seed
        self.draw()

    def part(self, bone, bone2=None, blend=None):
        p = Paint(-1.6, -.25, 1.6, 3.4, int(150 / min(1, self.q ** .5))); p.bone = bone; p.bone2 = bone if bone2 is None else bone2; p.blend = blend
        p.edge = []; self.parts.append(p); return p

    def shape(self, p, pts, col, size, tone, smooth=True, mat=GLASS, inside=None, sketch=True, **k):
        q = curve(pts) if smooth else np.asarray(pts, float)
        if sketch: self.lines.append((np.r_[q, q[:1]], p.bone, p.bone2, p.blend, len(self.parts) - 1))
        p.edge.append(q)
        return p.fill(q, col, size * self.q, mat, tone, inside=inside, **k)

    def inner(self, p, pts, col, w, size=None, mat=GLASS, inside=None, sketch=False):
        if sketch: self.lines.append((np.asarray(pts, float), p.bone, p.bone2, p.blend, len(self.parts) - 1))
        return p.line(pts, col, w, (size or w) * self.q, mat, inside=inside)

    def draw(self):
        d = self.d; w = d.get('wide', 1.); skin = ramp(d.get('skin', SKIN[0])); robe = ramp(d.get('robe', C('2f68c0'))); trim = d.get('trim'); long = d.get('long', True)
        hemy = d.get('hem', .16 if long else .62); arm = ramp(d.get('sleeve', d.get('robe', C('2f68c0')))); armL = ramp(d.get('sleeveL', d.get('sleeve', d.get('robe', C('2f68c0')))))
        shoe = ramp(d.get('shoe', C('6a3a24'))); shoeL = ramp(d.get('shoeL', d.get('shoe', C('6a3a24')))); S = .078; sh = lambda f, k=1: (lambda X, Y, D: f(X, Y, D))
        cloak = d.get('cloak')
        fold = d.get('fold', 1.)
        # the cloak behind everything
        if cloak:
            ck = ramp(cloak); p = self.part(CHEST, CLK, 'down')
            self.shape(p, [[-.24, 1.70], [.24, 1.70], [.40 * w, 1.3], [.52 * w, .60], [.44 * w, .42], [.1, .5], [-.2, .42], [-.54 * w, .5], [-.46 * w, 1.2]], ck, S, lambda X, Y, D: .7 + np.clip(D * 9, 0, 1) + 1.1 * np.sin(X * 15 + Y * 1.2))
        # the arm further away
        self.arm(-1, armL, skin, w, d.get('bareL', False))
        # legs
        for sx, bu, bl, sc in ((-1, LLU, LLL, shoeL), (1, LRU, LRL, shoe)):
            if hemy > .3:
                hose = ramp(d.get('hoseL' if sx < 0 else 'hose', d.get('hose', d.get('skin', SKIN[0]))))
                p = self.part(bu, bl, 'knee'); self.shape(p, np.array([[.02, 1.08], [.22, 1.08], [.20, .60], [.18, .12], [.06, .12], [.04, .60]]) * [sx, 1], hose, .068, lambda X, Y, D, sx=sx: 1.2 + D * 26 - (X * 1 - sx * .12) * 7)
            p = self.part(bl); self.shape(p, np.array([[.05, .17], [.19, .17], [.27 if sx > 0 else .21, .05], [.27 if sx > 0 else .22, -.03], [.03, -.03]]) * [sx, 1] + ([0, 0] if sx > 0 else [.05, 0]), sc, .06, lambda X, Y, D: 1.2 + D * 30)
        # skirt
        hw = (.40 if long else .34) * w * d.get('flare', 1.)
        p = self.part(HIP, SKR, 'skirt')
        pts = [[-.20 * w, 1.24], [.20 * w, 1.24], [.27 * w, .95], [hw, hemy + .04], [hw * .5, hemy - .02], [0, hemy + .03], [-hw * .5, hemy - .02], [-hw, hemy + .04], [-.27 * w, .95]]
        ph = self.rng.uniform(0, 6); nf = (13 if w > 1 else 16) * fold
        m = self.shape(p, pts, robe, S, lambda X, Y, D: 1.9 + 1.35 * np.sin(X / (.55 + .45 * (1.24 - Y) / 1.1) * nf + ph) - np.clip(.05 - D, 0, 1) * 24 - X * .9)
        if trim: p.fill([[-1, hemy - .2], [1, hemy - .2], [1, hemy + .10], [-1, hemy + .10]], ramp(trim), .066 * self.q, d.get('trimmat', GLASS), lambda X, Y, D: 2.2 - X * 1.5, inside=m)
        pat = d.get('pattern')
        if pat == 'dots':
            for yy in np.arange(hemy + .25, 1.05, .22):
                for k in range(-2, 3):
                    xx = (k + (int(round(yy / .22)) % 2) * .5) * .19
                    p.fill(ell(xx, yy, .042, .042, 10), [d['patcol']], .07 * self.q, inside=m)
        if pat == 'bands':
            for yy in np.arange(hemy + .24, 1.1, .24): self.inner(p, [[-1, yy], [0, yy - .03], [1, yy]], d['patcol'], .062, inside=m)
        if pat == 'clavi':
            for k in (-1, 1): self.inner(p, [[k * .10, 1.3], [k * .14, .8], [k * .2, hemy]], d['patcol'], .06, inside=m)
        if d.get('apron'): p.fill(curve([[-.15, 1.2], [.15, 1.2], [.2, .7], [.16, hemy + .16], [-.16, hemy + .16], [-.2, .7]]), ramp(d['apron']), .072 * self.q, tone=lambda X, Y, D: 1.6 + D * 9 - X * 3, inside=m)
        # chest
        p = self.part(CHEST, HIP, 'waist')
        m = self.shape(p, [[-.13, 1.80], [.13, 1.80], [.29 * w, 1.70], [.30 * w, 1.45], [.23 * w, 1.16], [0, 1.12], [-.23 * w, 1.16], [-.30 * w, 1.45], [-.29 * w, 1.70]], robe, S, lambda X, Y, D: 2.5 - X * 3.2 + .7 * np.sin(X * 19 + Y * 5) - np.clip(.05 - D, 0, 1) * 24)
        if pat == 'clavi':
            for k in (-1, 1): self.inner(p, [[k * .12, 1.8], [k * .10, 1.1]], d['patcol'], .06, inside=m)
        if d.get('apron'): p.fill([[-.13, 1.5], [.13, 1.5], [.15, 1.0], [-.15, 1.0]], ramp(d['apron']), .072 * self.q, tone=lambda X, Y, D: 2.2 - X * 3, inside=m)
        for c2, y0, y1, x0, x1 in d.get('patch', ()): p.fill([[x0, y0], [x1, y0 + .03], [x1 - .02, y1], [x0 + .03, y1 - .02]], ramp(c2), .07 * self.q, tone=lambda X, Y, D: 2 + D * 9, inside=m)
        self.inner(p, [[-.4, 1.20], [0, 1.16], [.4, 1.20]], d.get('belt', C('5a3018')), .062, mat=d.get('beltmat', GLASS), inside=m, sketch=True)
        if d.get('neck'): self.inner(p, curve([[-.15, 1.78], [-.08, 1.69], [.02, 1.66], [.12, 1.70], [.16, 1.78]], False), d['neck'], .07, mat=d.get('neckmat', GLASS), inside=m)
        else: p.fill(curve([[-.09, 1.82], [.10, 1.82], [.06, 1.72], [-.05, 1.72]]), skin, .06 * self.q, tone=lambda X, Y, D: 1)
        if d.get('sash'): self.inner(p, [[-.27, 1.76], [.05, 1.4], [.26, 1.15]], d['sash'], .11, .062, inside=m)
        if cloak:  # the part that lies on the shoulders
            self.shape(p, [[-.30 * w, 1.72], [-.12, 1.83], [.13, 1.83], [.31 * w, 1.70], [.30 * w, 1.58], [.10, 1.66], [-.08, 1.62], [-.33 * w, 1.40]], ck, S * .95, lambda X, Y, D: 1.6 + D * 18 - X * 2, sketch=False)
            if d.get('clasp'): p.fill(curve([[-.03, 1.70], [.07, 1.70], [.10, 1.58], [.13, 1.54], [-.09, 1.54], [-.06, 1.58]]), [d['clasp'], GOLDS[2]], .05 * self.q, GOLD)
        self.head(d, skin)
        self.prop(d)
        self.arm(1, arm, skin, w, d.get('bare', False))

    def arm(self, sx, col, skin, w, bare):
        d = self.d; o = np.array([(w - 1) * .26 * sx, 0]); wide = d.get('cuff', .10)
        lo = self.part(ARL if sx > 0 else ALL, None)
        self.shape(lo, np.array([[.32, 1.02], [.40, 1.03], [.45, .94], [.42, .83], [.34, .83], [.30, .93]]) * [sx, 1] + o, d.get('glove', skin) if sx > 0 else skin, .056, lambda X, Y, D: 1.6 + D * 26)
        p = self.part(ARU if sx > 0 else ALU, ARL if sx > 0 else ALL, 'elbow')
        c = skin if bare else col
        self.shape(p, np.array([[.17, 1.74], [.30, 1.70], [.40, 1.42], [.46 + wide * .3, 1.02], [.36 - wide * .75, .99], [.25, 1.35], [.17, 1.52]]) * [sx, 1] + o, c, .07, lambda X, Y, D: 1.1 + D * 22 - (X * sx - .3) * 3 * sx)
        if d.get('cufcol') is not None: m = p.lab > 0; self.inner(p, np.array([[.2, 1.07], [.6, 1.09]]) * [sx, 1] + o, d['cufcol'], .07, mat=d.get('cufmat', GLASS), inside=m.astype(np.uint8))

    def head(self, d, skin):
        s = d.get('head', 1.) * .60; x, y = .0, 1.78 + .235 * s / .5; hair = ramp(d.get('hair', C('4a2a1a')), 4); z = .05 * d.get('head', 1.); style = d.get('style', 'short'); q = self.q
        X_ = lambda a: np.array(a, float) * s + [x, y]
        wave = lambda X, Y, D: 1.3 + 1.4 * np.sin((X - x) * 26 / s * .6 + (Y - y) * 14)
        veil = d.get('veil')
        if veil:
            p = self.part(HEAD, VEIL, 'veil'); vr = ramp(veil)
            self.shape(p, X_([[0, .62], [.34, .52], [.50, .2], [.52, -.3], [.62, -.85], [.2, -.75], [-.2, -.75], [-.62, -.85], [-.52, -.3], [-.50, .2], [-.34, .52]]), vr, .068, lambda X, Y, D: 1.6 + 1.3 * np.sin((X - x) * 22 + (Y - y) * 3) - (X - x))
        elif style in ('long', 'braid'):
            p = self.part(HEAD, VEIL, 'veil'); self.shape(p, X_([[0, .60], [.36, .48], [.48, .1], [.50, -.4], [.40, -.8], [.1, -.7], [-.2, -.8], [-.46, -.75], [-.50, -.2], [-.46, .2], [-.32, .5]]), hair, .06, wave)
        p = self.part(HEAD)
        if not veil and style not in ('bald',):
            self.shape(p, X_([[.40, -.10], [.46, .14], [.40, .42], [.2, .60], [-.06, .63], [-.32, .54], [-.47, .28], [-.46, -.02], [-.38, -.2], [0, -.1]]), hair, .058, wave)
        f = X_([[.02, -.50], [.18, -.44], [.31, -.24], [.37, .0], [.35, .22], [.25, .40], [0, .46], [-.25, .40], [-.36, .2], [-.37, -.02], [-.30, -.26], [-.15, -.45]])
        self.shape(p, f, skin, z, lambda X, Y, D: 3.1 - ((X - x) / s + .05) * 2.6 - np.clip(.045 - D, 0, 1) * 30 + (Y - y) / s * .5)
        fm = (p.lab == len(p.reg) - 1).astype(np.uint8); dk = ramp(d.get('skin', SKIN[0]))[0]; ink = C('24161a')
        if d.get('beard'):
            bc = ramp(d['beard'], 4); L = d.get('beardlen', .62)
            self.shape(p, X_([[-.37, .02], [-.27, -.12], [-.12, -.16], [.02, -.13], [.18, -.16], [.31, -.10], [.37, .02], [.33, -.30], [.18, -L + .06], [.03, -L], [-.14, -L + .05], [-.32, -.32]]), bc, .055, lambda X, Y, D: 1.4 + 1.2 * np.sin((X - x) * 30 + (Y - y) * 6))
        e = d.get('eyes', C('3a2414')); el, er = d.get('eyeL', e), d.get('eyeR', e); g = d.get('gaze', .02)
        for sx, ec in ((-1, el), (1, er)):
            ex, ey = .02 + sx * .165, .04
            p.fill(curve(X_([[ex - .125, ey - .01], [ex - .05, ey + .075], [ex + .05, ey + .075], [ex + .125, ey - .01], [ex + .04, ey - .065], [ex - .05, ey - .065]])), [C('fff8ea')], z * .85 * q)
            c = X_([[ex + g, ey + .008]])[0]
            p.fill(ell(c[0], c[1], .060 * s, .074 * s, 14), [ec], z * .95 * q)
            p.fill(ell(c[0], c[1], .030 * s, .036 * s, 10), [C('100a10')], z * .6 * q)
            p.line(X_([[ex - .135, ey + .01], [ex - .05, ey + .10], [ex + .05, ey + .10], [ex + .14, ey + .005]]), ink, .034 * s, z * .85 * q)
            p.line(X_([[ex - .13, ey + .165 - .02 * sx], [ex, ey + .20], [ex + .13, ey + .165 + .02 * sx]]), hair[0] if style != 'bald' or d.get('beard') is None else ramp(d['beard'])[0], .040 * s, z * .9 * q)
        p.line(X_([[.055, .08], [.085, -.10], [.02, -.135]]), dk, .032 * s, z * .8 * q)
        if not d.get('beard') or d.get('beardlen', .62) < .9: p.line(X_([[-.055, -.265], [.03, -.28], [.11, -.262]]), d.get('lip', C('a8443c')), .045 * s, z * .85 * q)
        if d.get('cheek', 1): 
            for sx in (-1, 1): p.fill(ell(*X_([[.02 + sx * .22, -.13]])[0], .05 * s, .04 * s, 10), [(np.array(skin[2]) * [1.06, .80, .74]).clip(0, 255)], z * q)
        if veil: self.shape(p, X_([[-.40, -.05], [-.42, .3], [-.22, .56], [.05, .62], [.32, .5], [.44, .2], [.40, -.05], [.33, .2], [.2, .35], [0, .40], [-.2, .35], [-.33, .2]]), vr, .062, lambda X, Y, D: 2.4 - (X - x) * 2, sketch=False)
        elif style == 'short': self.shape(p, X_([[.38, .05], [.30, .24], [.10, .30], [-.12, .25], [-.33, .08], [-.44, .24], [-.24, .56], [.05, .62], [.32, .48]]), hair, .058, wave, sketch=False)
        elif style in ('long', 'braid', 'parted'): self.shape(p, X_([[-.38, -.15], [-.33, .16], [-.12, .33], [.0, .36], [.16, .32], [.34, .14], [.38, -.12], [.45, .2], [.26, .56], [-.05, .62], [-.36, .48], [-.46, .15]]), hair, .058, wave, sketch=False)
        elif style == 'curly':
            for a in np.linspace(-.35, np.pi + .35, 9): self.shape(p, ell(*X_([[.42 * np.cos(a), .16 + .38 * np.sin(a)]])[0], .13 * s, .13 * s, 12), hair, .052, lambda X, Y, D: .6 + D * 40, sketch=False)
        self.lines.append((X_([[-.1, .24], [0, .24]]), HEAD, HEAD, None, len(self.parts) - 1))
        hat = d.get('hat')
        if hat:
            k, c = hat; r = ramp(c)
            if k == 'band': self.inner(p, X_([[-.42, .26], [-.2, .36], [.1, .39], [.4, .30]]), c, .075, .055, mat=d.get('hatmat', GLASS))
            if k == 'cap': self.shape(p, X_([[-.43, .22], [-.46, .42], [-.25, .70], [.08, .76], [.36, .62], [.45, .30], [.1, .36]]), r, .062, lambda X, Y, D: 1.4 + D * 16 - (X - x) * 2)
            if k == 'cone': self.shape(p, X_([[-.42, .26], [-.38, .54], [-.12, .72], [.26, .70], [.58, .48], [.76, .10], [.70, -.06], [.56, .02], [.50, .22], [.43, .30], [.1, .38]]), r, .062, lambda X, Y, D: 1.4 + D * 16 - (X - x) * 2)
            if k == 'straw': self.shape(p, X_([[-.85, .20], [-.40, .40], [-.25, .72], [.2, .74], [.38, .42], [.85, .24], [.4, .24], [-.4, .22]]), r, .06, lambda X, Y, D: 1.5 + 1.3 * np.sin((Y - y) * 40))
            if k == 'helm': self.shape(p, X_([[-.45, .0], [-.46, .36], [-.22, .68], [.06, .74], [.34, .60], [.46, .30], [.43, .0], [.30, .22], [.02, .34], [-.30, .22]]), r, .062, lambda X, Y, D: 1.4 + D * 18 - (X - x) * 3, mat=SILVER)
            if k == 'crown':
                self.shape(p, X_([[-.42, .26], [-.48, .62], [-.26, .50], [-.12, .76], [.03, .52], [.18, .76], [.30, .50], [.50, .62], [.43, .28], [0, .38]]), GOLDS, .06, None, smooth=False, mat=GOLD)
                for k2 in (-.25, .03, .3): p.fill(ell(*X_([[k2, .44]])[0], .05 * s, .05 * s, 8), [C('c02838')], .06 * q)

    def prop(self, d):
        k = d.get('prop'); x = .42
        if not k: return
        p = self.part(PROP); wood = ramp(C('8a5a30'))
        P = lambda a: np.array(a, float) + [x, 0]
        if k == 'pole':
            self.shape(p, P([[-.028, .15], [.028, .15], [.028, 2.42], [-.028, 2.42]]), wood, .056, lambda X, Y, D: 1.6 + 1.2 * np.sin(Y * 11), smooth=False)
            self.shape(p, P([[-.13, 2.40], [.13, 2.40], [.17, 2.50], [.08, 2.56], [-.08, 2.56], [-.17, 2.50]]), GOLDS, .06, None, smooth=False, mat=GOLD)
        if k == 'staff': self.shape(p, P([[-.03, -.05], [.03, -.05], [.03, 2.1], [-.03, 2.1]]), wood, .058, lambda X, Y, D: 1.6 + 1.2 * np.sin(Y * 11), smooth=False)
        if k == 'spear':
            self.shape(p, P([[-.026, .0], [.026, .0], [.026, 2.4], [-.026, 2.4]]), wood, .055, lambda X, Y, D: 1.6 + 1.2 * np.sin(Y * 11), smooth=False)
            self.shape(p, P([[-.02, 2.36], [-.10, 2.52], [0, 2.86], [.10, 2.52], [.02, 2.36]]), [C('c8d4dc'), C('eef4f4'), C('8a9aa8')], .06, None, smooth=False, mat=SILVER)
        if k == 'basket':
            self.shape(p, P([[-.24, 1.02], [.24, 1.02], [.17, .72], [-.17, .72]]), ramp(C('c89a50')), .055, lambda X, Y, D: 1.5 + 1.4 * np.sin(X * 40) * np.sin(Y * 40), smooth=False)
            for i, c in enumerate(d.get('load', [C('d04038'), C('e8a030'), C('d04038')])): p.fill(ell(x - .14 + i * .14, 1.07, .08, .08, 12), ramp(c, 3), .05 * self.q, tone=lambda X, Y, D: D * 40)
        if k == 'jug': self.shape(p, P([[-.07, 1.06], [.07, 1.06], [.05, .98], [.17, .84], [.13, .62], [-.13, .62], [-.17, .84], [-.05, .98]]), ramp(d.get('propcol', C('b8583a'))), .055, lambda X, Y, D: 1 + D * 22)
        if k == 'fish': 
            self.shape(p, P([[0, 1.0], [.10, .84], [.07, .62], [.13, .46], [0, .52], [-.13, .46], [-.07, .62], [-.10, .84]]), ramp(C('6a98b8')), .05, lambda X, Y, D: 1 + D * 34)
            p.fill(ell(x + .03, .86, .02, .02, 8), [C('101018')], .03 * self.q)
        if k == 'hammer': self.shape(p, P([[-.03, .5], [.03, .5], [.03, 1.2], [-.03, 1.2]]), wood, .056, lambda X, Y, D: 2, smooth=False); self.shape(p, P([[-.18, 1.2], [.18, 1.2], [.18, 1.38], [-.18, 1.38]]), ramp(C('7a8894')), .06, lambda X, Y, D: 1 + D * 30, smooth=False, mat=SILVER)
        if k == 'harp':
            self.shape(p, P([[-.05, .75], [.3, .85], [.36, 1.6], [.2, 1.45], [.18, .98], [.02, .92], [-.02, 1.5], [-.12, 1.45]]), GOLDS, .055, None, mat=GOLD)
            for i in range(3): p.line([[x + .02 + i * .05, .94], [x + .02 + i * .055, 1.42]], WHITE, .018, .06 * self.q)
        if k == 'bird':
            self.shape(p, P([[-.16, 1.06], [-.02, 1.02], [.10, 1.10], [.16, 1.24], [.26, 1.28], [.14, 1.38], [.03, 1.30], [-.10, 1.20], [-.28, 1.22]]), ramp(d.get('propcol', C('3a9a8a'))), .05, lambda X, Y, D: 1 + D * 34)
            p.fill(ell(x + .13, 1.31, .02, .02, 8), [C('101018')], .03 * self.q)

    def out(self):
        """Pieces in drawing order: x, y, angle, w, h, r, g, b, material, bone, bone2, weight, order, group.
        Each part brings its bare plaster, the painter's red lines and then its stones."""
        res = []; r = self.rng; keep = self.d.get('left', self.seed % 3); gr = self.d.get('group', {})
        for i, p in enumerate(self.parts):
            def add(s, order, grp):
                w, b2 = self.weight(p, s[:, 0], s[:, 1]); res.append(np.c_[s[:, :9], np.full(len(s), p.bone), b2, w, np.broadcast_to(order, len(s)), np.broadcast_to(grp, len(s))])
            m = p.lab > 0; g = gr.get((p.bone, p.bone2), 0)
            f = cv2.distanceTransform(np.pad(m.astype(np.uint8), 1), cv2.DIST_L2, 5)[1:-1, 1:-1]
            t = rows(m, f, .10 * p.k, r); x = t[:, 0] / p.k + p.o[0]; y = p.o[1] - t[:, 1] / p.k
            add(np.c_[x, y, -t[:, 2], t[:, 3] / p.k * 1.22, t[:, 4] / p.k * 1.22, np.tile([206, 192, 166], (len(x), 1)) + r.normal(0, 3, (len(x), 1)), np.full(len(x), 5)], 0, g)
            for q, *_, k in self.lines:
                if k != i: continue
                d = np.r_[0, np.cumsum(np.hypot(*np.diff(q, axis=0).T))]
                if d[-1] < .02: continue
                u = np.arange(.02, d[-1], .055); qx = np.interp(u, d, q[:, 0]); qy = np.interp(u, d, q[:, 1]); q2x = np.interp(u + .03, d, q[:, 0]); q2y = np.interp(u + .03, d, q[:, 1])
                add(np.c_[qx, qy, np.arctan2(q2y - qy, q2x - qx), np.full(len(u), .080), .024 + .016 * abs(np.sin(u * 5 + i)), np.tile([150, 46, 34], (len(u), 1)), np.full(len(u), 6)], 0, g)
            s = p.stones(self.seed * 31 + i); o = .12 + .86 * r.random(len(s)); grp = np.full(len(s), g)
            if p.bone in (ARL, ALL) and p.blend is None and keep != 2: o[:] = .03
            if p.bone == HEAD:
                y0 = 1.78 + .235 * self.d.get('head', 1.) * .6 / .5; hs = self.d.get('head', 1.) * .6
                ey = (abs(s[:, 1] - y0 - .04 * hs) < .085 * hs) & (abs(s[:, 0] - .02 + .165 * hs) < .14 * hs); o[ey] = .03
                if keep == 1: o[(abs(s[:, 1] - y0 - .04 * hs) < .085 * hs) & (abs(s[:, 0] - .02 - .165 * hs) < .14 * hs)] = .03
                if 'eye' in gr: grp[ey] = gr['eye']
                if 'eyeR' in gr: grp[(abs(s[:, 1] - y0 - .04 * hs) < .085 * hs) & (abs(s[:, 0] - .02 - .165 * hs) < .14 * hs)] = gr['eyeR']
            if 'clasp' in gr and p.bone == CHEST and p.bone2 != CLK: grp[np.hypot(s[:, 0] - .02, s[:, 1] - 1.62) < .085] = gr['clasp']
            if p.bone == HIP and keep == 2: o[s[:, 1] < self.d.get('hem', .16) + .14] = .03
            add(s, o, grp)
        return np.concatenate(res)

    @staticmethod
    def weight(p, x, y):
        b2 = np.full(len(x), p.bone2); st = lambda e0, e1, v: (lambda t: t * t * (3 - 2 * t))(np.clip((v - e0) / (e1 - e0), 0, 1))
        k = p.blend
        if k is None: w = np.zeros(len(x))
        elif k == 'down': w = st(1.6, .5, y)
        elif k == 'knee': w = st(.66, .46, y)
        elif k == 'elbow': w = st(1.42, 1.18, y)
        elif k == 'waist': w = st(1.36, 1.14, y)
        elif k == 'veil': w = st(1.98, 1.4, y)
        elif k == 'skirt': w = st(1.12, .25, y) * np.clip(.25 + abs(x) * 3, 0, 1); b2 = np.where(x > 0, SKR, SKL)
        return w, b2


def pose(st, A, root=(0, 0), scale=1., kid=None):
    """Moves stones with the bones. A: bone -> turn. Same sums as the phone's."""
    par = {CHEST: HIP, HEAD: CHEST, ARU: CHEST, ARL: ARU, ALU: CHEST, ALL: ALU, LRU: HIP, LRL: LRU, LLU: HIP, LLL: LLU, SKR: HIP, SKL: HIP, CLK: CHEST, PROP: ARL, VEIL: HEAD}
    T = {}
    def get(b):
        if b in T: return T[b]
        a = A.get(b, 0.); jx, jy = JOINT[b]
        if b in par: pa, px, py = get(par[b]); X = px + np.cos(pa) * jx - np.sin(pa) * jy; Y = py + np.sin(pa) * jx + np.cos(pa) * jy; a += pa
        else: X, Y = jx + A.get('dx', 0), jy + A.get('dy', 0)
        T[b] = (a, X - (np.cos(a) * jx - np.sin(a) * jy), Y - (np.sin(a) * jx + np.cos(a) * jy)); return T[b]
    M = np.array([get(b) for b in range(16)]); q = st.copy(); b1 = st[:, 9].astype(int); b2 = st[:, 10].astype(int); w = st[:, 11]
    def ap(b): a, X, Y = M[b].T; return np.cos(a) * st[:, 0] - np.sin(a) * st[:, 1] + X, np.sin(a) * st[:, 0] + np.cos(a) * st[:, 1] + Y
    x1, y1 = ap(b1); x2, y2 = ap(b2)
    q[:, 0] = (x1 * (1 - w) + x2 * w) * scale + root[0]; q[:, 1] = (y1 * (1 - w) + y2 * w) * scale + root[1]; q[:, 2] += M[b1, 0] * (1 - w) + M[b2, 0] * w; q[:, 3:5] *= scale
    return q


