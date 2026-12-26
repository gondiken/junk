#!/usr/bin/env python3
"""Sculpts everyone in the game: heads, hair, kit, boots and gloves are solid shapes blended together, then turned into meshes.
Usage: sculpt.py <assets dir> [only these parts...]     needs numpy, scikit-image, fast-simplification

Each part is a signed distance field (negative inside). Surfaces are found at fine detail, thinned out to a triangle budget,
and given normals straight from the field, so a few thousand triangles look smooth. Everything is modelled standing, arms
hanging DROOP below level, facing +z, left hand at +x. Matches the joints in Figure.java.
"""
import os, struct, sys, zlib
import numpy as np
from skimage.measure import marching_cubes
import fast_simplification
from scipy.spatial import cKDTree
from concurrent.futures import ProcessPoolExecutor

PELVIS, CHEST, HEAD, UARM, LARM, HAND, THIGH, SHIN, FOOT, TOE = 0, 1, 2, 3, 4, 5, 9, 10, 11, 15
SKIN, HAIR, SHIRT, TRIM, SHORTS, SOCKS, BOOTS, SOLE, DARK, SLEEVE, GLOVE, GLOVE2, EYE, LACE, BOOT2, BROW = range(16)
HY, HZ = 1.655, .012
SX, SY, UA, LA, HIPX, DROOP = .172, 1.388, .27, .25, .092, .80
AD = np.array([np.cos(DROOP), -np.sin(DROOP), 0.])          # along the left arm
AN = np.array([np.sin(DROOP), np.cos(DROOP), 0.])           # its outer side: the back of the hand
SH = np.array([SX, SY, 0.])
sm = lambda a, b, v: (lambda t: t * t * (3 - 2 * t))(np.clip((v - a) / (b - a), 0, 1))
V = lambda *a: np.array(a, float)


def smin(a, b, k):
    h = np.clip(.5 + .5 * (b - a) / k, 0, 1)
    return b * (1 - h) + a * h - k * h * (1 - h)


smax = lambda a, b, k: -smin(-a, -b, k)
cut = lambda a, b, k=.004: smax(a, -b, k)                   # a with b taken away
ln = lambda v: np.sqrt((v * v).sum(-1))


def ell(p, c, r):
    q = p - V(*c); r = V(*r)
    k0, k1 = ln(q / r), ln(q / (r * r))
    return k0 * (k0 - 1) / np.maximum(k1, 1e-9)


def cap(p, a, b, ra, rb=None, flat=None):
    """A tapered rod; flat = (axis, factor) squashes it."""
    a, b = V(*a), V(*b); rb = ra if rb is None else rb
    if flat is not None:
        s = np.ones(3); s[flat[0]] = flat[1]; p, a, b = p * s, a * s, b * s
    d = b - a; t = np.clip(((p - a) @ d) / (d @ d), 0, 1)
    return ln(p - a - t[..., None] * d) - (ra + (rb - ra) * t)


def loft(p, prof, axis=1, power=2.3):
    """Rounded cross-sections stacked along an axis: rows of along, half width, half depth, centre, centre."""
    prof = np.array(sorted(prof), float)
    o = [i for i in range(3) if i != axis]
    y = p[..., axis]
    from scipy.interpolate import PchipInterpolator
    f = PchipInterpolator(prof[:, 0], prof[:, 1:], extrapolate=False)
    yy = np.clip(y, prof[0, 0], prof[-1, 0])
    w = f(yy)
    a, b = np.abs(p[..., o[0]] - w[..., 2]) / w[..., 0], np.abs(p[..., o[1]] - w[..., 3]) / w[..., 1]
    k = (a ** power + b ** power) ** (1 / power)
    d = (k - 1) * np.minimum(w[..., 0], w[..., 1])
    return np.maximum(d, np.maximum(prof[0, 0] - y, y - prof[-1, 0]))


# Smooth value noise, for cloth and hair.
_G = np.random.default_rng(5).uniform(-1, 1, (32, 32, 32))


def noise(q):
    i = np.floor(q).astype(int); f = q - i; f = f * f * (3 - 2 * f); r = 0
    for a in (0, 1):
        for b in (0, 1):
            for c in (0, 1):
                r = r + _G[(i[..., 0] + a) & 31, (i[..., 1] + b) & 31, (i[..., 2] + c) & 31] * (f[..., 0] if a else 1 - f[..., 0]) * (f[..., 1] if b else 1 - f[..., 1]) * (f[..., 2] if c else 1 - f[..., 2])
    return r


def arm(p):
    """Arm coordinates on either side: along from the shoulder, outward, forward."""
    q = np.stack([np.abs(p[..., 0]), p[..., 1], p[..., 2]], -1) - SH
    return np.stack([q @ AD, q @ AN, q[..., 2]], -1)


mir = lambda p: np.stack([np.abs(p[..., 0]), p[..., 1], p[..., 2]], -1)

# ------------------------------------------------------------------ heads

FACES = [dict(jaw=1.0, chin=1.0, nose=1.0, lip=1.0, brow=1.0, cheek=1.0),
         dict(jaw=.80, chin=.78, nose=.78, lip=1.30, brow=.35, cheek=1.22),
         dict(jaw=1.20, chin=1.32, nose=1.22, lip=.85, brow=1.6, cheek=.86)]


def skull(q, f):
    m = mir(q)
    d = ell(q, (0, .032, -.012), (.106, .112, .121))
    d = smin(d, ell(q, (0, -.038, .022), (.078 * (.5 + .5 * f['jaw']), .088, .086)), .035)
    d = smin(d, ell(m, (.046 * f['jaw'], -.068, .014), (.036, .036, .046)), .035)
    d = smin(d, ell(q, (0, -.103, .060), (.037 * f['chin'], .024 * f['chin'], .028)), .030)
    return d


def head(p, f, bare=False):
    """Plain, rounded and a little broad: eyes and brows are parts of their own, the mouth is painted on and can move."""
    q = p - V(0, HY, HZ); m = mir(q)
    d = skull(q, f)
    d = smin(d, ell(m, (.046, -.036, .064), (.036 * f['cheek'], .030, .030)), .040)
    d = smin(d, ell(q, (0, -.072, .070), (.042, .034, .034)), .040)                            # a soft muzzle for the mouth to sit on
    d = cut(d, ell(m, (.036, .004, .135), (.026, .024, .022)), .030)
    n = f['nose']
    nose = smin(cap(q, (0, .010, .100), (0, -.026, .118 + .006 * n), .0100, .0135 * n ** .5), ell(q, (0, -.031, .121 + .006 * n), (.0185 * n, .0145 * n ** .5, .0165)), .014)
    d = smin(d, nose, .014)
    if bare: return d
    e = np.stack([m[..., 0] - .110, (q[..., 1] + .012) * .97 - (q[..., 2] + .012) * .22, (q[..., 2] + .012) * .97 + (q[..., 1] + .012) * .22], -1)
    ear = ell(e, (0, 0, 0), (.0135, .031, .021)); ear = cut(ear, ell(e, (.016, .001, .004), (.0095, .019, .011)), .007)
    d = smin(d, ear, .010)
    neck = cap(q, (0, -.075, -.020), (0, -.235, -.022), .0440, .0540)
    return smin(d, neck, .030)


def eyes(p, f=None):
    """Two dark, slightly domed ovals that follow the face."""
    q = p - V(0, HY, HZ); m = mir(q)
    d = np.sqrt(((m[..., 0] - .0365) / .0122) ** 2 + ((q[..., 1] - .003) / .0178) ** 2)
    return np.maximum(smax(head(p, FACES[0]) - .0042 + .0026 * d * d, (d - 1) * .0122, .0025), .03 - q[..., 2])


def brows(p):
    q = p - V(0, HY, HZ); m = mir(q); t = (m[..., 0] - .0385) / .0215
    y = q[..., 1] - .0385 + .0050 * t * t - .0010 * t
    h = .0052 * np.sqrt(np.clip(1.06 - t ** 4, 0, 1)) * (1 - .22 * t)
    return np.maximum(smax(head(p, FACES[0]) - .0046, np.maximum(np.abs(y) - h, (np.abs(t) - 1) * .0215), .0030), .02 - q[..., 2])


# ------------------------------------------------------------------ hair

def scalp(p, thick, front, temple, ear, nape, soft=.010):
    """A shell over the skull, down to a hairline given by heights in front, at the temples, over the ears and behind."""
    q = p - V(0, HY, HZ)
    a = np.arctan2(np.abs(q[..., 0]), q[..., 2])           # 0 in front, pi behind
    line = np.interp(a, [0, .55, .95, 1.45, 1.75, 2.3, np.pi], [front, front - .004, temple, ear, ear, nape, nape])
    up = sm(-.004, .034, q[..., 1] - line)                  # thins out towards its edge
    HAIRLINE[0] = .15 + .85 * up
    d = skull(q, FACES[0]) - (.0022 + (thick - .0022) * (.12 + .88 * up))
    return smax(d, (line - q[..., 1] + noise(q * 60) * .003) * .75, min(soft, .004))


HAIRLINE = [1.]


def strands(p, along, across, amp, seed=0.):
    """Locks: ridges running one way, wandering a little."""
    q = p - V(0, HY, HZ)
    u, v = q @ V(*along), q @ V(*across)
    w = noise(q * 14 + seed) * 1.6
    k = HAIRLINE[0]
    return amp * k * (np.sin(v * 300 + w * 4 + u * 25) * .7 + np.sin(v * 130 + w * 6 + 1.3 + u * 14) * 1.25)


def hair(p, h):
    q = p - V(0, HY, HZ); m = mir(q)
    if h == 0:   # cropped
        d = scalp(p, .007, .082, .050, .004, -.070); return d + noise(q * 260) * .0009
    if h == 1:   # side parting, swept over
        d = scalp(p, .012, .080, .046, .002, -.072)
        s = ell(q, (.018, .120, .040), (.098, .040, .082)); s = smin(s, ell(q, (.062, .108, .058), (.050, .034, .056)), .03)
        s = cut(s, cap(q, (-.052, .150, .09), (-.056, .160, -.05), .009), .014)
        s = smax(s, (.080 - q[..., 1]) * .8, .012)
        return smin(d, s, .022) + strands(p, (.8, -.2, .5), (-.45, .2, .85), .0017)
    if h == 2:   # curls
        d = scalp(p, .020, .078, .044, .004, -.068)
        s = np.sin(q[..., 0] * 150 + noise(q * 30) * 3) * np.sin(q[..., 1] * 150 + noise(q * 30 + 7) * 3) * np.sin(q[..., 2] * 150 + noise(q * 30 + 3) * 3)
        return smin(d, smax(ell(q, (0, .060, -.012), (.126, .116, .138)), (.082 - q[..., 1] - np.maximum(0, -q[..., 2]) * 1.0) * .8, .02), .02) + s * .0085
    if h == 3:   # rounded afro
        d = ell(q, (0, .070, -.030), (.160, .140, .148)); d = smax(d, (.074 - q[..., 1] - np.maximum(0, .045 - q[..., 2]) * 1.5) * .7, .015)
        return smin(d, scalp(p, .012, .078, .045, .0, -.06), .02) + noise(q * 75) * .004 + noise(q * 160) * .002
    if h == 4:   # ponytail
        d = scalp(p, .010, .086, .050, .012, -.060) + strands(p, (0, .3, -1), (1, .0, .0), .0011)
        t = smin(ell(q, (0, .058, -.150), (.026, .026, .024)), cap(q, (0, .050, -.166), (0, -.040, -.196), .024, .030), .016)
        t = smin(t, cap(q, (0, -.040, -.196), (0, -.125, -.168), .030, .008), .016)
        return smin(d, t + strands(p, (0, 1, 0), (1, 0, .3), .0016), .008)
    if h == 5:   # quiff
        d = scalp(p, .008, .084, .052, .004, -.070)
        s = smin(ell(q, (0, .132, .052), (.070, .034, .060)), ell(q, (0, .150, .078), (.056, .028, .034)), .02)
        s = smin(s, ell(q, (0, .120, -.02), (.082, .036, .090)), .03)
        return smin(d, smax(s, (.088 - q[..., 1]) * .8, .01), .016) + strands(p, (0, .4, -1), (1, .1, 0), .0019)
    if h == 6:   # shoulder length
        d = scalp(p, .016, .084, .040, -.030, -.10)
        s = smin(cap(m, (.092, .030, -.020), (.100, -.120, -.030), .032, .030, flat=(0, 1.25)), cap(m, (.050, .010, -.085), (.052, -.140, -.085), .050, .044), .03)
        d = smin(d, s, .025); d = smin(d, ell(m, (.110, -.004, -.020), (.022, .055, .034)), .02); d = cut(d, ell(q, (0, -.04, .085), (.090, .105, .085)), .012)
        return d + strands(p, (0, 1, 0), (.8, 0, .6), .0018)
    if h == 7:   # shaved close
        return scalp(p, .0032, .076, .046, .004, -.066, .003)
    if h == 8:   # bun
        d = scalp(p, .010, .088, .050, .010, -.062) + strands(p, (0, .6, -.8), (1, 0, 0), .0011)
        b = ell(q, (0, .150, -.066), (.046, .042, .046))
        a = np.arctan2(q[..., 0], q[..., 2] + .066)
        return smin(d, b + .0022 * np.sin(a * 7 + q[..., 1] * 150), .009)
    if h == 10:  # headscarf
        d = np.minimum(np.minimum(head(p, FACES[0], True), head(p, FACES[1], True)), head(p, FACES[2], True)) - .012
        d = smin(d, cap(q, (0, -.08, -.03), (0, -.20, -.020), .070, .098), .05)
        d = smin(d, ell(m, (.108, -.012, -.004), (.034, .062, .050)), .03)
        d = smin(d, ell(q, (0, -.185, .015), (.100, .040, .088)), .03)
        face = np.stack([q[..., 0], q[..., 1] + .018, np.maximum(0, .02 - q[..., 2])], -1)
        d = cut(d, np.sqrt((face[..., 0] / .075) ** 2 + (face[..., 1] / .103) ** 2 + (face[..., 2] / .03) ** 2) * .08 - .08, .008)
        return d + noise(q * V(9, 26, 9)) * .0045 * sm(.02, -.10, q[..., 1]) + .0012 * np.sin(q[..., 1] * 120 + q[..., 2] * 90 + noise(q * 12) * 4)
    if h == 11:  # locs tied back
        d = scalp(p, .011, .084, .050, .010, -.060)
        a = np.arctan2(q[..., 0], q[..., 1] + .02)
        d = d + .0038 * np.sin(a * 17) * sm(.02, .06, q[..., 1])
        for i in range(9):
            t = (i - 4) / 4; o = V(0, 0, .016 if i % 2 else 0)
            d = smin(d, cap(q, (t * .040, .068 - abs(t) * .02, -.128), o + V(t * .074, -.050, -.172 + .02 * t * t), .0095, .0100), .0015)
            d = smin(d, cap(q, o + V(t * .074, -.050, -.172 + .02 * t * t), o + V(t * .084, -.150 + .02 * (i % 3), -.150), .0100, .0065), .0015)
        return smin(d, cap(q, (-.036, .060, -.134), (.036, .060, -.134), .017), .006)
    # 9: the hair that shows under a woollen hat
    return smax(scalp(p, .008, .060, .030, .0, -.072), q[..., 1] - .03, .004)


def hat(p):
    q = p - V(0, HY, HZ)
    d = skull(q, FACES[0]) - .017
    d = smin(d, ell(q, (0, .090, -.02), (.108, .080, .118)), .02)
    d = smax(d, .040 - q[..., 1], .006)
    a = np.arctan2(q[..., 0], q[..., 2])
    return d + .0016 * np.sin(a * 30)


def brim(p):
    q = p - V(0, HY, HZ)
    d = np.abs(skull(q, FACES[0]) - .019) - .007
    a = np.arctan2(q[..., 0], q[..., 2])
    d = smax(d, np.abs(q[..., 1] - .052) - .021, .008) + .0013 * np.sin(a * 44)
    b = ell(q, (0, .178, -.018), (.031, .029, .031)) + noise(q * 170) * .004
    return np.minimum(d, b)


def beard(p):
    """Grows on the face itself, so that it follows every cheek, with a moustache of its own over a mouth left free."""
    q = p - V(0, HY, HZ); m = mir(q)
    x = np.abs(q[..., 0]); top = np.interp(x, [0, .026, .042, .058, .075, .1], [-.0985, -.0950, -.0740, -.0440, -.022, .004])
    d = head(p, FACES[2], True) - .0015 - .0085 * sm(.0, .030, top - q[..., 1])
    d = smin(d, ell(q, (0, -.114, .072), (.040, .032, .032)), .02)
    d = smax(d, (q[..., 1] - top) * .8, .006)
    d = smax(d, (-.030 - q[..., 2]) * .8, .01)
    lip = smin(cap(m, (.004, -.0530, .1120), (.022, -.0560, .1060), .0095, .0095), cap(m, (.022, -.0560, .1060), (.046, -.0760, .0840), .0095, .0080), .006)
    return smin(d, lip, .006) + noise(q * V(190, 80, 190)) * .0014


# ------------------------------------------------------------------ kit

TORSO = [(.780, .199, .143, 0, -.005), (.83, .197, .141, 0, -.004), (.90, .191, .135, 0, -.002), (.98, .180, .126, 0, .001), (1.06, .172, .120, 0, .003), (1.14, .169, .118, 0, .004), (1.23, .176, .121, 0, .002),
         (1.31, .186, .122, 0, -.002), (1.37, .180, .108, 0, -.006), (1.42, .146, .088, 0, -.010), (1.45, .106, .076, 0, -.011), (1.475, .076, .068, 0, -.010), (1.50, .067, .065, 0, -.009), (1.54, .066, .064, 0, -.008)]


def folds(p):
    """Creases: across the waist, from the armpits, and a gentle hang below the chest."""
    m = mir(p); y = p[..., 1]
    n = noise(np.stack([p[..., 0] * 7 + p[..., 2] * 3, y * 17 + np.abs(p[..., 0]) * 16, p[..., 2] * 8], -1))
    n2 = noise(np.stack([p[..., 0] * 17, y * 4.5, p[..., 2] * 15], -1) + 9)
    n3 = noise(np.stack([m[..., 0] * 16 - y * 14, y * 9 + m[..., 0] * 7, p[..., 2] * 9], -1) + 4)
    waist = np.exp(-((y - 1.03) / .09) ** 2); hem = sm(1.12, .90, y); pit = np.exp(-(((m[..., 0] - .150) / .06) ** 2 + ((y - 1.30) / .08) ** 2))
    return -.0040 * np.abs(n) * waist - .0028 * n2 * hem - .0050 * np.abs(n3) * pit + .002 * n3 * sm(1.0, 1.3, y)


def hem(p): return .814 + .018 * sm(.11, .20, np.abs(p[..., 0])) - .008 * sm(.0, -.10, p[..., 2])      # drops a little at the back, rises at the sides


def shirt(p):
    m = mir(p); a = arm(p)
    d = loft(p, TORSO, 1, 2.35)
    d = smin(d, ell(m, (.066, 1.300, .070), (.074, .058, .052)), .045)                         # chest
    d = smin(d, ell(m, (.075, 1.330, -.070), (.070, .080, .046)), .045)                       # shoulder blades
    d = cut(d, ell(p, (0, 1.17, -.150), (.018, .20, .040)), .05)                                  # the hollow of the back
    sl = cap(m, SH + AD * -.045 + AN * -.010, SH + AD * .235, .0665, .0645)
    n = noise(np.stack([a[..., 0] * 26 + a[..., 2] * 8, a[..., 1] * 11, a[..., 2] * 11], -1) + 2)
    sl = sl - .0048 * np.abs(n) * sm(.03, .10, a[..., 0]) * sm(.21, .17, a[..., 0]) - .003 * sm(.10, .15, a[..., 0]) * sm(.21, .17, a[..., 0]) * noise(np.stack([a[..., 0] * 5, a[..., 1] * 22, a[..., 2] * 22], -1))
    d = smin(d, sl, .026) + folds(p) * sm(.10, .02, a[..., 0] * sm(.12, .17, m[..., 0]))
    on = sm(.10, .16, m[..., 0]) * sm(-.17, -.11, a[..., 1])                                       # only the sleeve ends there, not the flank below it
    d = smax(d, (a[..., 0] - .222) * on - (1 - on), .003)
    d = cut(d, np.maximum(cap(m, SH + AD * .10, SH + AD * .5, .0515), .165 - a[..., 0]), .003)   # inside the sleeve
    d = smax(d, hem(p) - p[..., 1], .003)
    d = cut(d, np.maximum(loft(p, [(y, w - .015, z - .015, c, e) for y, w, z, c, e in TORSO], 1, 2.35), p[..., 1] - .860), .003)
    # Neckline: a slanted ring the collar sits in.
    line = p[..., 1] - 1.4855 + (p[..., 2] + .007) * .42
    return smax(d, np.minimum(line, np.maximum(line, np.abs(p[..., 0]) - .11) + 0), .004)


def collar(p):
    q = p - V(0, 1.4870, -.007)
    y = q[..., 1] + q[..., 2] * .42
    r = np.sqrt(q[..., 0] ** 2 + (q[..., 2] * 1.03) ** 2)
    d = np.sqrt((np.maximum(np.abs(y) - .0100, 0)) ** 2 + (r - (.0672 - y * .25)) ** 2) - .0052
    return d


def shorts(p):
    m = mir(p); y = p[..., 1]
    d = loft(p, [(.80, .150, .108, 0, -.002), (.86, .166, .112, 0, -.004), (.91, .156, .102, 0, -.003), (1.02, .140, .094, 0, 0)], 1, 2.3)
    d = smin(d, ell(m, (.062, .870, -.062), (.080, .066, .058)), .04)
    leg = loft(m, [(.575, .0935, .1040, .096, .002), (.66, .0945, .1065, .096, .002), (.76, .0960, .1070, .096, 0), (.86, .0860, .1000, .088, 0), (.93, .070, .085, .075, 0)], 1, 2.15)
    d = smin(d, leg, .030)
    n = noise(np.stack([p[..., 0] * 20, y * 5, p[..., 2] * 17], -1) + 3); n2 = noise(np.stack([p[..., 0] * 8, y * 19 + m[..., 0] * 22, p[..., 2] * 8], -1) + 8)
    d = d - .0068 * n * sm(.86, .62, y) - .006 * np.abs(n2) * np.exp(-((y - .80) / .07) ** 2)
    d = smax(d, np.minimum(loft(p, TORSO, 1, 2.35) + .021, .5) - 9 * np.maximum(0, .842 - y), .01)      # stays under the shirt
    d = smax(d, .582 - y, .003)
    return cut(d, np.maximum(loft(m, [(.50, .0860, .0965, .096, .002), (.72, .087, .096, .096, 0)], 1, 2.15), y - .70), .003)


def legs(p):
    m = mir(p)
    d = cap(m, (HIPX + .002, .67, .002), (HIPX, .545, .004), .072, .058)
    d = smin(d, ell(m, (HIPX, .60, .030), (.052, .085, .048)), .03)
    d = smin(d, ell(m, (HIPX, .500, .032), (.030, .038, .028)), .022)
    d = smin(d, cap(m, (HIPX, .53, -.004), (HIPX, .38, -.004), .055, .056), .03)
    return cut(d, ell(m, (HIPX, .505, -.070), (.034, .040, .018)), .03)


def socks(p):
    m = mir(p); y = p[..., 1]
    d = loft(m, [(.052, .0290, .0380, HIPX, -.002), (.085, .0335, .0405, HIPX, -.002), (.125, .0335, .0385, HIPX, -.005), (.17, .0385, .0425, HIPX, -.008), (.22, .0475, .0515, HIPX, -.012), (.28, .0560, .0610, HIPX, -.015), (.335, .0595, .0660, HIPX, -.015), (.39, .0580, .0630, HIPX, -.009), (.432, .0580, .0615, HIPX, -.005)], 1, 2.1)
    d = smin(d, ell(m, (HIPX, .275, .034), (.028, .085, .020)), .02)                       # shin guard
    ring = np.sqrt(np.maximum(np.abs(y - .417) - .010, 0) ** 2 + (np.sqrt(((m[..., 0] - HIPX) / .0585) ** 2 + ((p[..., 2] + .006) / .0620) ** 2) * .060 - .0605) ** 2) - .0045
    d = smin(d, ring, .003)
    n = noise(np.stack([m[..., 0] * 12, y * 38, p[..., 2] * 12], -1))
    return d - .0030 * np.abs(n) * np.exp(-((y - .135) / .025) ** 2) - .0012 * n


# Along the foot: half width, half height, and where the middle is.
LAST = [(-.079, .010, .014, 0, .043), (-.070, .0260, .0320, 0, .047), (-.048, .0350, .0450, 0, .055), (-.015, .0360, .0490, 0, .058), (.020, .0355, .0420, .001, .052), (.055, .0385, .0320, .003, .042),
        (.090, .0435, .0255, .005, .0355), (.122, .0440, .0215, .004, .0315), (.152, .0375, .0175, .000, .0280), (.175, .0235, .0120, -.005, .0235), (.186, .0090, .0060, -.007, .0210)]
top = lambda z: np.interp(z, [r[0] for r in LAST], [r[4] + r[2] for r in LAST])


def foot(m): return loft(m - V(HIPX, 0, 0), [(z, w, h, x, y) for z, w, h, x, y in LAST], 2, 2.25)


ANKLE = [(.050, .0405, .0480, HIPX, -.004), (.080, .0400, .0470, HIPX, -.003), (.0985, .0405, .0470, HIPX, -.002), (.112, .0415, .0480, HIPX, -.002)]


def boots(p):
    m = mir(p); y, z = m[..., 1], m[..., 2]
    rim = .0960 + .010 * sm(.012, .044, z) + .007 * sm(-.030, -.050, z)                                # higher at the heel and the tongue
    d = smin(foot(m), smax(loft(m, ANKLE, 1, 2.1), y - rim, .005), .012)
    d = smin(d, cap(m, (HIPX + .001, .086, .030), (HIPX + .002, .064, .072), .0150, .0140), .010)      # tongue
    d = cut(d, np.maximum(loft(m, [(q, w - .0052, h - .0052, c, e) for q, w, h, c, e in ANKLE], 1, 2.1), .060 - y), .003)
    d = d + .0011 * np.sin(z * 420) * sm(.085, .11, z) * sm(.165, .145, z)                              # grip on the toe
    d = d + .0016 * (np.exp(-((z - .088) / .004) ** 2) + np.exp(-((z - .101) / .004) ** 2)) * sm(.045, .058, y)      # creases where it bends
    return smax(d, .0165 - y, .003)


def sole(p):
    m = mir(p); z = m[..., 2]
    q = np.stack([m[..., 0], np.interp(z, [r[0] for r in LAST], [r[4] for r in LAST]), z], -1)
    d = smax(foot(q) - .0006, np.abs(m[..., 1] - .0145) - .0050, .003)
    for x, z in ((-.021, -.052), (.021, -.052), (-.027, .072), (.034, .068), (-.024, .122), (.030, .118), (.002, .150)):
        d = smin(d, cap(m, (HIPX + x, .012, z), (HIPX + x, -.001, z), .0085, .0055), .004)
    return d


def laces(p):
    m = mir(p); d = np.full(m.shape[:-1], 9.)
    for i in range(5):
        z = .034 + i * .0110; y = max(top(z), np.interp(z, [.030, .072], [.1008, .0780])) + .0008
        d = np.minimum(d, cap(m, (HIPX - .015, y - .0052, z), (HIPX + .001, y, z + .003), .0026)); d = np.minimum(d, cap(m, (HIPX + .001, y, z + .003), (HIPX + .018, y - .0052, z), .0026))
    return np.minimum(d, np.minimum(cap(m, (HIPX, .1010, .034), (HIPX - .019, .0965, .031), .0024), cap(m, (HIPX, .1010, .034), (HIPX + .020, .0965, .033), .0024)))


def arms(p):
    a = arm(p); e, w = UA, UA + LA
    d = cap(a, (.02, 0, 0), (e, 0, -.002), .050, .0395)
    d = smin(d, ell(a, (.13, .008, .012), (.095, .0435, .0440)), .02)
    d = smin(d, cap(a, (e, 0, -.001), (e + .10, 0, .001), .0400, .0420), .02)
    d = smin(d, ell(a, (e + .080, .003, .004), (.092, .0490, .0480)), .03)
    d = smin(d, cap(a, (e + .10, 0, .001), (w + .02, 0, 0), .0380, .0270), .03)
    return smax(cut(d, ell(a, (e, -.050, .02), (.03, .014, .03)), .02), .105 - a[..., 0], .02)       # the rest is never seen, and would only push through the shirt


def rods(a, k, *segs):
    d = None
    for s in segs:
        n = cap(a, *s); d = n if d is None else smin(d, n, k)
    return d


def hands(p):
    a = arm(p); w = UA + LA
    b = a - V(w, 0, 0)
    d = smin(ell(b, (.045, .002, .002), (.050, .0165, .037)), cap(b, (-.02, 0, 0), (.02, 0, 0), .0215, .0225, flat=(1, 1.2)), .02)
    for i in range(4):
        z = .028 - i * .0183; l = (.082, .092, .086, .068)[i]; r = (.0092, .0097, .0092, .0080)[i]
        s, k, t = V(.070, .001, z), V(.070 + l * .50, -.003, z * 1.10), V(.070 + l, -.020, z * 1.12)
        f = smin(cap(b, s, k, r * 1.06, r), cap(b, k, t, r, r * .80), .004)
        d = smin(d, f, .0045)
    th = smin(cap(b, (.012, -.004, .022), (.044, -.010, .052), .0135, .0110), cap(b, (.044, -.010, .052), (.076, -.016, .062), .0108, .0088), .005)
    return smin(d, th, .010)


def fists(p):
    a = arm(p); b = a - V(UA + LA, 0, 0)
    d = smin(ell(b, (.045, -.002, .002), (.046, .0225, .038)), cap(b, (-.02, 0, 0), (.02, 0, 0), .0240, .0235, flat=(1, 1.15)), .02)
    for i in range(4):
        z = .0285 - i * .0185; r = (.0128, .0134, .0128, .0114)[i]
        d = smin(d, smin(cap(b, (.066, .008, z), (.092, -.004, z), r, r), cap(b, (.092, -.004, z), (.076, -.030, z), r, r * .95), .004), .0028)
    d = smin(d, cap(b, (.076, -.030, .026), (.052, -.030, -.024), .0105, .0095), .006)
    return smin(d, smin(cap(b, (.014, -.008, .030), (.050, -.022, .044), .0135, .0120), cap(b, (.050, -.022, .044), (.078, -.038, .016), .0118, .0100), .005), .006)


def gloves(p):
    a = arm(p); b = a - V(UA + LA, 0, 0)
    d = smin(ell(b, (.052, .003, .002), (.062, .026, .052)), cap(b, (-.01, 0, 0), (.03, 0, 0), .031, .036, flat=(1, 1.15)), .02)
    for i in range(4):
        z = .042 - i * .0272; l = (.098, .110, .104, .084)[i]; r = (.0148, .0152, .0148, .0132)[i]
        s, k, t = V(.080, .002, z), V(.080 + l * .5, 0, z * 1.10), V(.080 + l, -.018, z * 1.13)
        d = smin(d, smin(cap(b, s, k, r * 1.02, r), cap(b, k, t, r, r * .92), .006), .0055)
    th = smin(cap(b, (.012, -.004, .032), (.052, -.010, .072), .0195, .0170), cap(b, (.052, -.010, .072), (.090, -.018, .086), .0168, .0150), .006)
    d = smin(d, th, .012)
    # Pressed grooves across the fingers on the palm side.
    return d + .0010 * np.sin(b[..., 0] * 330) * sm(.004, -.010, b[..., 1]) * sm(.06, .085, b[..., 0])


def glove_trim(p):
    a = arm(p); b = a - V(UA + LA, 0, 0)
    c = loft(b, [(-.072, .0420, .0455, 0, 0), (-.060, .0428, .0465, 0, 0), (-.02, .0385, .0440, 0, 0), (.004, .0360, .0430, 0, 0)], 0, 2.2)
    c = smin(c, loft(b, [(-.030, .0425, .0480, 0, 0), (-.026, .0440, .0498, 0, 0), (-.010, .0425, .0480, 0, 0), (-.006, .0405, .0465, 0, 0)], 0, 2.2), .003)      # strap
    d = ell(b, (.050, .026, .002), (.044, .0075, .036))
    for i in range(4):
        z = .042 - i * .0272; l = (.098, .110, .104, .084)[i]
        d = np.minimum(d, cap(b, (.092, .0145, z * 1.02), (.080 + l * .52, .0120, z * 1.10), .0085, .0080, flat=(1, 1.5)))
    return np.minimum(c, d)


# ------------------------------------------------------------------ which bones move what

def weight(kind, p):
    """Two bones and the share of the second."""
    x, y, z = p.T; left = x > 0
    n = len(p)
    if kind == 'head':
        return np.full(n, CHEST), np.full(n, HEAD), sm(1.455, 1.545, y)
    if kind == 'hair': return np.full(n, HEAD), np.full(n, HEAD), np.zeros(n)
    if kind == 'chest': return np.full(n, CHEST), np.full(n, CHEST), np.zeros(n)
    a = arm(p); U = np.where(left, UARM, UARM + 3)
    if kind == 'shirt':
        s = a[:, 0] + .25 * a[:, 1]
        w = sm(-.075, .085, s) * sm(.095, .165, np.abs(x)) * sm(1.215, 1.34, y + 4 * np.maximum(0, np.abs(x) - .188))
        t = sm(.93, 1.20, y)
        up = w > .02; low = y < .93                             # below the waist the shirt goes with the shorts under it
        T = np.where(left, THIGH, THIGH + 3); h = (1 - sm(.74, .93, y)) * (1 - sm(.80, .87, y) * (1 - sm(0, .05, np.abs(x))))
        return np.where(up, CHEST, PELVIS), np.where(up, U, np.where(low, T, CHEST)), np.where(up, (w - .02) / .98, np.where(low, h, t))
    if kind == 'arms':
        s = a[:, 0]; e, r = UA, UA + LA
        k = s > e + .11
        return np.where(k, U + 1, U), np.where(k, U + 2, U + 1), np.where(k, sm(r - .035, r + .02, s), sm(e - .055, e + .055, s))
    if kind == 'hands': s = a[:, 0] - UA - LA; return U + 1, U + 2, sm(-.03, .015, s)
    T = np.where(left, THIGH, THIGH + 3)
    if kind == 'shorts':
        w = 1 - sm(.74, .93, y); w = w * (1 - sm(.80, .87, y) * (1 - sm(0, .05, np.abs(x))))
        return np.full(n, PELVIS), T, w
    if kind == 'legs': return T, T + 1, sm(.565, .440, y)
    if kind == 'socks': return T + 1, T + 2, sm(.130, .075, y)
    return T + 2, np.where(left, TOE, TOE + 1), sm(.078, .118, z)                            # the sole bends across the ball of the foot


# ------------------------------------------------------------------ spectators, seated ones with the seat at height 0

def limb(p, pts, r):
    d = None
    for i in range(len(pts) - 1):
        n = cap(p, pts[i], pts[i + 1], r[i], r[i + 1]); d = n if d is None else smin(d, n, .03)
    return d


# Elbow and hand on each side, from the shoulder at (.20, 0): folded, by the side, clapping; on knees, clapping, one arm up.
ARMS = [[((.27, -.27, .02), (.03, -.24, .17)), ((.27, -.28, .03), (-.02, -.20, .20))], [((.27, -.28, -.03), (.25, -.55, .05)), ((.27, -.28, -.03), (.25, -.55, .05))], [((.29, -.24, .10), (.04, -.08, .30)), ((.29, -.24, .10), (.01, -.10, .30))],
        [((.29, -.25, .06), (.15, -.42, .34)), ((.29, -.25, .06), (.15, -.42, .34))], [((.29, -.22, .12), (.04, -.06, .32)), ((.29, -.22, .12), (.01, -.08, .32))], [((.36, .16, .04), (.28, .44, .08)), ((.29, -.25, .06), (.15, -.42, .34))]]


def fan_parts(pose):
    sit = pose >= 3; hip = .10 if sit else .92; sh = hip + .50; hd = hip + .74

    def sided(p, i): return p * V(1 if i == 0 else -1, 1, 1)

    def top(p):
        d = loft(p, [(hip - .06, .175, .13, 0, 0), (hip + .12, .165, .120, 0, .005), (hip + .32, .190, .130, 0, .005), (sh - .02, .180, .110, 0, 0), (sh + .06, .09, .08, 0, 0), (sh + .10, .055, .055, 0, 0)], 1, 2.3)
        for i in (0, 1):
            e, h = ARMS[pose][i]; s = V(.185, sh - .03, 0); q = sided(p, i); e, h = V(*e) + V(0, sh, 0), V(*h) + V(0, sh, 0)
            d = smin(d, limb(q, [s, e, e + (h - e) * .85], [.072, .058, .044]), .05)
        return d + .006 * noise(p * V(9, 22, 9))

    def skin(p):
        d = smin(ell(p, (0, hd, .012), (.098, .128, .112)), ell(p, (0, hd - .065, .035), (.062, .066, .066)), .03)
        d = smin(d, cap(p, (0, hd - .03, .115), (0, hd - .045, .122), .016), .015); d = smin(d, cap(p, (0, sh, -.005), (0, hd - .06, 0), .055), .02)
        for i in (0, 1):
            e, h = ARMS[pose][i]; e, h = V(*e) + V(0, sh, 0), V(*h) + V(0, sh, 0); u = (h - e) / np.linalg.norm(h - e)
            d = np.minimum(d, cap(sided(p, i), h - u * .06, h + u * .05, .036, .032))
        return d

    def locks(p):
        q = p - V(0, hd, .012)
        d = ell(q, (0, .014, -.012), (.112, .134, .122)) if pose % 2 else smin(ell(q, (0, .014, -.012), (.112, .134, .122)), cap(p, (.055, hd - .02, -.07), (.05, hd - .16, -.075), .06, .05), .05)
        return smax(d, .035 - q[..., 1] - np.maximum(0, .03 - q[..., 2]) * 1.7, .015)

    def scarf(p):
        q = p - V(0, sh + .085, .004)
        ring = np.sqrt((np.sqrt(q[..., 0] ** 2 + q[..., 2] ** 2) - .072) ** 2 + (q[..., 1] * .75) ** 2) - .030
        return np.minimum(ring, cap(p, (.045, sh + .07, .085), (.06, sh - .20, .135), .032, .036, flat=(2, 1.6)))

    def trousers(p):
        m = mir(p)
        if sit: return smin(smin(ell(p, (0, .06, .0), (.18, .10, .14)), limb(m, [V(.09, .06, .05), V(.13, .07, .42), V(.12, -.36, .40)], [.085, .068, .050]), .04), ell(p, (0, .05, .0), (.17, .08, .13)), .02)
        return smin(ell(p, (0, .90, 0), (.165, .11, .125)), limb(m, [V(.085, .86, 0), V(.10, .48, .01), V(.11, .08, 0)], [.088, .066, .054]), .05)

    def shoes(p):
        m = mir(p); return cap(m, (.12, -.40, .41), (.125, -.41, .52), .045, .040) if sit else cap(m, (.11, .045, -.01), (.125, .035, .12), .046, .040)
    return [(skin, 0, 130), (locks, 1, 60), (top, 2, 190), (trousers, 3, 110), (shoes, 4, 36), (scarf, 5, 70)]


def build_fan(name):
    pose = int(name[3:]); out = []
    lo, hi = (V(-.45, -.48, -.25), V(.45, 1.12, .62)) if pose >= 3 else (V(-.42, -.02, -.25), V(.42, 1.86, .42))
    c = .020
    g = np.stack(np.meshgrid(*[np.arange(lo[i], hi[i] + c, c) for i in range(3)], indexing='ij'), -1)
    parts = fan_parts(pose); solid = lambda q: np.min([f(q) for f, _, _ in parts], 0)
    for scale in (1, .26):
        recs, faces, k = [], [], 0
        for fn, slot, tris in parts:
            if scale < 1 and slot >= 4: continue
            v, f, _, _ = marching_cubes(fn(g).astype(np.float32), 0, spacing=(c,) * 3); v = (v + lo).astype(np.float32); t = max(12, int(tris * scale))
            if len(f) > t: v, f = fast_simplification.simplify(v, f.astype(np.int32), target_reduction=1 - t / len(f), agg=8)
            v = v.astype(float); e = .006 * np.eye(3); n = np.stack([fn(v + e[i]) - fn(v - e[i]) for i in range(3)], -1); n /= np.maximum(ln(n), 1e-9)[:, None]
            fc = np.cross(v[f[:, 1]] - v[f[:, 0]], v[f[:, 2]] - v[f[:, 0]])
            if (fc * (n[f[:, 0]] + n[f[:, 1]] + n[f[:, 2]])).sum() < 0: f = f[:, ::-1]
            ao = np.clip(solid(v + n * .05) / .05, 0, 1)
            rec = np.zeros(len(v), dtype=[('p', '<i2', 3), ('n', 'i1', 4), ('a', 'u1'), ('b', 'u1'), ('w', 'u1'), ('s', 'u1')])
            rec['p'] = np.round(v * 16000); rec['n'][:, :3] = np.round(n * 127); rec['n'][:, 3] = np.round(ao * 127); rec['s'] = slot
            recs.append(rec); faces.append(f.astype(int) + k); k += len(v)
        out.append((np.concatenate(recs), np.concatenate(faces)))
    return name, out


# name: field, slot, bones, box low, box high, cell, triangles close, triangles far
BODY = ((-.42, .78, -.22), (.42, 1.56, .24))
HB = ((-.20, HY - .27, -.26), (.20, HY + .25, .19))
PARTS = {}
for i, f in enumerate(FACES): PARTS['head%d' % i] = (lambda p, f=f: head(p, f), SKIN, 'head', (-.14, HY - .245, -.15), (.14, HY + .16, .17), .0021, 9000, 1500)
PARTS['eyes'] = (eyes, EYE, 'hair', (-.08, HY - .03, .05), (.08, HY + .04, .15), .0014, 700, 160)
PARTS['brows'] = (brows, BROW, 'hair', (-.08, HY + .01, .04), (.08, HY + .07, .15), .0014, 700, 160)
for i in range(12): PARTS['hair%d' % i] = (lambda p, i=i: hair(p, i), HAIR if i != 10 else TRIM, 'hair', HB[0], HB[1], .0033, 5200, 900)
PARTS['hat'] = (hat, TRIM, 'hair', HB[0], HB[1], .0033, 2600, 500)
PARTS['brim'] = (brim, SHIRT, 'hair', HB[0], HB[1], .0033, 3000, 500)
PARTS['beard'] = (beard, HAIR, 'hair', HB[0], HB[1], .0028, 2600, 500)
PARTS['shirt'] = (shirt, SHIRT, 'shirt', BODY[0], BODY[1], .0046, 9600, 1900)
PARTS['collar'] = (collar, TRIM, 'chest', (-.10, 1.42, -.10), (.10, 1.54, .10), .0024, 1500, 260)
PARTS['shorts'] = (shorts, SHORTS, 'shorts', (-.23, .56, -.17), (.23, 1.05, .17), .0050, 4200, 800)
PARTS['legs'] = (legs, SKIN, 'legs', (-.20, .36, -.11), (.20, .82, .12), .0050, 1800, 460)
PARTS['socks'] = (socks, SOCKS, 'socks', (-.17, .03, -.10), (.17, .45, .08), .0042, 3000, 520)
PARTS['boots'] = (boots, BOOTS, 'boots', (-.16, .0, -.10), (.16, .125, .22), .0028, 4400, 560)
PARTS['sole'] = (sole, SOLE, 'boots', (-.16, -.012, -.10), (.16, .03, .22), .0022, 2600, 260)
PARTS['laces'] = (laces, LACE, 'boots', (-.13, .055, .01), (.13, .105, .10), .0013, 1600, 0)
PARTS['arms'] = (arms, SKIN, 'arms', (-.62, .90, -.08), (.62, 1.46, .08), .0045, 2600, 560)
PARTS['hands'] = (hands, SKIN, 'hands', (-.70, .82, -.07), (.70, 1.10, .10), .0026, 4200, 420)
PARTS['fists'] = (fists, SKIN, 'hands', (-.70, .82, -.07), (.70, 1.10, .10), .0026, 3400, 380)
PARTS['gloves'] = (gloves, GLOVE, 'hands', (-.75, .78, -.10), (.75, 1.10, .13), .0032, 4200, 520)
PARTS['glovetrim'] = (glove_trim, GLOVE2, 'hands', (-.75, .78, -.10), (.75, 1.13, .13), .0032, 3200, 420)


for i in range(6): PARTS['fan%d' % i] = None


def field(fn, p, chunk=400000):
    s = p.reshape(-1, 3)
    return np.concatenate([fn(s[i:i + chunk]) for i in range(0, len(s), chunk)]).reshape(p.shape[:-1])


def build(name):
    if name.startswith('fan'): return build_fan(name)
    fn, slot, bones, lo, hi, cell, near, far = PARTS[name]
    lo, hi = V(*lo), V(*hi)
    both = name not in ('head0', 'head1', 'head2', 'shirt', 'shorts', 'collar') and not name.startswith('hair') and name not in ('hat', 'brim', 'beard')
    ax = [np.arange(lo[i], hi[i] + cell, cell) for i in range(3)]
    if both: ax[0] = np.arange(0.0, hi[0] + cell, cell)            # one side, then its mirror
    g = np.stack(np.meshgrid(*ax, indexing='ij'), -1)
    d = field(fn, g).astype(np.float32)
    v, f, _, _ = marching_cubes(d, 0, spacing=(cell,) * 3)
    v = v + np.array([a[0] for a in ax])
    # Drop stray crumbs.
    out = []
    for target in (near, far):
        if target == 0: out.append(None); continue
        t = target // 2 if both else target
        vv, ff = v.astype(np.float32), f.astype(np.int32)
        if len(ff) > t: vv, ff = fast_simplification.simplify(vv, ff, target_reduction=1 - t / len(ff), agg=4)
        vv = vv.astype(float)
        e = max(cell * .6, .0012); dv = np.eye(3) * e
        n = np.stack([fn(vv + dv[i]) - fn(vv - dv[i]) for i in range(3)], -1)
        # Settle on the true surface.
        vv = vv - n / np.maximum(ln(n)[:, None], 1e-9) * np.clip(fn(vv), -.003, .003)[:, None] * .8
        n = np.stack([fn(vv + dv[i]) - fn(vv - dv[i]) for i in range(3)], -1); n /= np.maximum(ln(n), 1e-9)[:, None]
        if name == 'shirt':
            # In low sun, small creases would break the edge of the shade into blots: light the broad shape instead.
            near_by = cKDTree(vv).query(vv, 90 if len(ff) > 4000 else 24)[1]; m = n[near_by]
            m = (m * np.maximum(0, (m * n[:, None]).sum(-1) - .2)[..., None]).sum(1); n = n * .25 + m / ln(m)[:, None] * .75; n /= ln(n)[:, None]
        # Hollows are darker: how soon the way out is blocked.
        ao = np.zeros(len(vv))
        for k, w in ((.008, .5), (.02, .3), (.045, .2)): ao += w * np.clip(fn(vv + n * k) / k, 0, 1)
        # Outward facing triangles.
        fc = np.cross(vv[ff[:, 1]] - vv[ff[:, 0]], vv[ff[:, 2]] - vv[ff[:, 0]])
        if (fc * (n[ff[:, 0]] + n[ff[:, 1]] + n[ff[:, 2]])).sum() < 0: ff = ff[:, ::-1]
        if both:
            M = V(-1, 1, 1); k = len(vv)
            vv, n, ao, ff = np.concatenate([vv, vv * M]), np.concatenate([n, n * M]), np.concatenate([ao, ao]), np.concatenate([ff, ff[:, ::-1] + k])
        a, b, w = weight(bones, vv)
        rec = np.zeros(len(vv), dtype=[('p', '<i2', 3), ('n', 'i1', 4), ('a', 'u1'), ('b', 'u1'), ('w', 'u1'), ('s', 'u1')])
        rec['p'] = np.round(vv * 16000); rec['n'][:, :3] = np.round(n * 127); rec['n'][:, 3] = np.round(np.clip(ao, 0, 1) * 127)
        rec['a'], rec['b'], rec['w'], rec['s'] = a, b, np.round(w * 255), slot
        out.append((rec, ff.astype(int)))
    return name, out


def main():
    want = sys.argv[2:] or list(PARTS)
    cache = os.path.join('/tmp', 'sculpt-cache'); os.makedirs(cache, exist_ok=True)
    import pickle
    with ProcessPoolExecutor(4) as ex:
        for name, out in ex.map(build, want): pickle.dump(out, open(os.path.join(cache, name), 'wb'))
    lines, vb, ib, nv, ni = [], [], [], 0, 0
    for name in PARTS:
        out = pickle.load(open(os.path.join(cache, name), 'rb'))
        for lod, o in enumerate(out):
            if o is None: lines.append(f"{name} {lod} 0 0"); continue
            rec, f = o
            lines.append(f"{name} {lod} {ni} {f.size}")
            ib.append((f + nv).reshape(-1)); vb.append(rec); nv += len(rec); ni += f.size
    v = np.concatenate(vb); i = np.concatenate(ib)
    dl = np.diff(i, prepend=0).astype('<i4')
    head = ("\n".join(lines) + "\n").encode()
    raw = struct.pack('<iii', len(head), nv, ni) + head + b"".join(v[c].tobytes() for c in v.dtype.names) + dl.tobytes()
    z = zlib.compress(raw, 9)
    open(os.path.join(sys.argv[1], 'people.dat'), 'wb').write(struct.pack('<i', len(raw)) + z)
    print(len(want), 'parts,', nv, 'corners,', ni // 3, 'triangles,', len(z) // 1024, 'KB')


if __name__ == '__main__': main()
