"""The house, cut open: three columns, seven floors. Each room is drawn in its own place, floor at y = 0, ceiling at -H."""
import numpy as np
from ink import *
FH, SLAB = 270, 14
H = FH - SLAB
COL = [(70, 400), (410, 670), (680, 1010)]
TOP = 130
def floor(r): return TOP + FH * (r + 1) - SLAB

def wall(s, w, d, fade=(1.35, .8), h=H, seed=0):
    s.paper(rect(0, -h, w, 0), 0); s.wash(rect(1, -h + 1, w - 1, 0), d * .74, edge=.25, pool=.8, wob=1.5, fade=(0, -h, w * .15, 0, *fade))
def floorline(s, w, d=.3, planks=True):
    s.wash(rect(0, -9, w, 0), d + .25, edge=.2, wob=.6); s.pen([(0, -9), (w, -9)], 1.2, 1.5)
    if planks: s.pen([[(x, -9), (x - 2, 0)] for x in np.arange(18, w, 37)], .8, 1.2)
def skirting(s, w): s.pen([(0, -20), (w, -20)], .9, 1.0)
def box(s, x0, y0, x1, y1, d=.4, w=1.5, **k): q = rect(x0, y0, x1, y1, .6, int(abs(x0 * 7 + y0))); s.paper(q, .8); s.wash(q, d, **k); s.pen(np.vstack([q, q[:1]]), w, smooth=False, taper=.1)
def window(s, x, y, w, h, night=1.1, curtain=True, bars=True):
    s.paper(rect(x - 5, y - 5, x + w + 5, y + h + 5), .5); s.pen(np.vstack([rect(x - 5, y - 5, x + w + 5, y + h + 5, .7)] * 1 + [[(x - 5, y - 5)]]), 1.5, smooth=False)
    s.wash(rect(x, y, x + w, y + h), night, pool=.9, edge=.2)
    if bars: s.paper(rect(x + w / 2 - 1.6, y, x + w / 2 + 1.6, y + h), 0); s.paper(rect(x, y + h * .45 - 1.6, x + w, y + h * .45 + 1.6), 0)
    s.pen([[(x - 11, y + h + 6), (x + w + 11, y + h + 6)], [(x - 9, y + h + 11), (x + w + 9, y + h + 11)]], 1.3)
    if curtain:
        for g, a in ((1, x - 10), (-1, x + w + 10)):
            c = [(a, y - 10), (a + g * w * .30, y - 10), (a + g * w * .25, y + h * .5), (a + g * w * .08, y + h * .8), (a + g * w * .14, y + h + 16), (a - g * 3, y + h + 16)]; z = poly(c); s.paper(z, .6); s.wash(z, .22, wob=1); s.pen(c, 1.3, closed=True, smooth=False)
            s.pen([[(a + g * w * u, y - 8), (a + g * w * u * .6, y + h * .7), (a + g * w * u * .5, y + h + 13)] for u in (.08, .18)], .8, 1)
        s.pen([(x - 18, y - 11), (x + w + 18, y - 11)], 2)
def bed(s, x, w, d=.3, quilt=None, high=0):
    """The bed without its owner; a turned-back blanket."""
    y = -34 - high
    for a in (x + 3, x + w - 4): s.pen([(a, y + 14), (a, -4)], 3)
    box(s, x - 5, y - 38, x + 3, y + 22, .7); box(s, x + w - 3, y - 16, x + w + 4, y + 22, .7)
    m = [(x + 2, y - 2), (x + w - 3, y - 2), (x + w - 3, y + 14), (x + 2, y + 14)]; s.paper(poly(m)); s.wash(poly(m), .1); s.pen(m, 1.2, closed=True, smooth=False)
    p = [(x + 5, y - 4), (x + 8, y - 17), (x + 30, y - 19), (x + 38, y - 10), (x + 35, y - 2)]; s.paper(blob(p)); s.wash(blob(p), .07); s.pen(p, 1.4, closed=True); s.pen([[(x + 14, y - 12), (x + 20, y - 9)], [(x + 28, y - 15), (x + 25, y - 10)]], .8)
    q = [(x + 46, y - 5), (x + 52, y - 15), (x + w * .6, y - 13), (x + w - 2, y - 9), (x + w + 1, y + 24), (x + w * .7, y + 27), (x + 44, y + 23)]; s.paper(blob(q)); s.wash(blob(q), d, pool=.8); s.pen(q, 1.5, closed=True)
    if quilt == 'check':
        s.pen([[(x + 46 + i * 16, y - 12), (x + 45 + i * 16, y + 24)] for i in range(1, int((w - 46) / 16))] + [[(x + 47, y + j), (x + w, y + j + 1)] for j in (-2, 10)], .8, 1)
    if quilt == 'stripe':
        for i in range(1, int((w - 46) / 14)): s.wash(s.stroke_path([(x + 46 + i * 14, y - 11), (x + 45 + i * 14, y + 24)], 5, taper=0), .5, wob=.3)
    if quilt == 'dots':
        for i in range(int((w - 60) / 13)): s.wash(oval(x + 60 + i * 13, y + (4 if i % 2 else 14) - 4, 2.6, 2.6), .8)
    s.pen([[(x + 60, y - 11), (x + 66, y + 2)], [(x + w - 22, y - 8), (x + w - 28, y + 8)]], .9, 1.1)
def table(s, x, w, h=52, d=.35, cloth=False):
    s.pen([[(x + 6, -h), (x + 4, -3)], [(x + w - 6, -h), (x + w - 4, -3)]], 2.6)
    if cloth:
        c = [(x - 3, -h - 4), (x + w + 3, -h - 4), (x + w + 5, -h + 20), (x + w * .75, -h + 15), (x + w * .5, -h + 22), (x + w * .25, -h + 15), (x - 5, -h + 20)]; s.paper(poly(c)); s.wash(poly(c), d * .5); s.pen(c, 1.4, closed=True, smooth=False)
    else: box(s, x, -h - 5, x + w, -h + 1, d)
def shelf(s, x, y, w): box(s, x, y, x + w, y + 5, .55, 1.3); s.pen([[(x + 7, y + 5), (x + 7, y + 13), (x + 12, y + 5)], [(x + w - 7, y + 5), (x + w - 7, y + 13), (x + w - 12, y + 5)]], 1.2)
def books(s, x, y, w, seed=0, neat=False):
    g = np.random.default_rng(seed); a = x
    while a < x + w - 5:
        t = g.uniform(4, 8.5); h = 22 if neat else g.uniform(14, 25); d = g.choice([.12, .35, .6, 1.0]); q = np.array([(a, y - h), (a + t, y - h), (a + t, y), (a, y)], float)
        if not neat and g.random() < .15: q[:2, 0] += 5; t += 4
        s.paper(poly(q), .3); s.wash(poly(q), d, wob=.2); s.pen(np.vstack([q, q[:1]]), .9, smooth=False); a += t + .8
def pot(s, x, y, r=9, d=.45): c = [(x - r, y - r * 1.4), (x + r, y - r * 1.4), (x + r * .7, y), (x - r * .7, y)]; s.paper(poly(c)); s.wash(poly(c), d); s.pen(c, 1.3, closed=True, smooth=False); s.pen([(x - r * 1.15, y - r * 1.4), (x + r * 1.15, y - r * 1.4)], 2.4)
def leaves(s, x, y, h, n=7, d=.7, seed=0, kind='long'):
    g = np.random.default_rng(seed)
    for i in range(n):
        a = lerp(-1.1, 1.1, (i + .5) / n) + g.normal(0, .12); L = h * g.uniform(.7, 1.05) * (1 - .2 * abs(a)); tip = (x + np.sin(a) * L, y - np.cos(a) * L); m = (x + np.sin(a * .55) * L * .6, y - np.cos(a * .55) * L * .62)
        if kind == 'long':
            q = curve([(x, y), m, tip]); t = np.gradient(q, axis=0); t /= np.hypot(*t.T)[:, None]; w = np.sin(np.linspace(0, np.pi, len(q)) ** .9)[:, None] * h * .075; nn = np.stack([-t[:, 1], t[:, 0]], 1); s.paper(poly(np.vstack([q + nn * w, (q - nn * w)[::-1]])), .2); s.wash(poly(np.vstack([q + nn * w, (q - nn * w)[::-1]])), d * g.uniform(.6, 1.3), wob=.3); s.pen(q, .8)
        else:
            s.pen([(x, y), m, tip], 1.1)
            for u in (.45, .7, .95): p = np.array(m) * (1 - u) + np.array(tip) * u; s.wash(oval(p[0], p[1], h * .10, h * .06, a + g.normal(0, .8)), d * g.uniform(.6, 1.3), wob=.3)
def lerp(a, b, t): return a + (b - a) * t
def frame(s, x, y, w, h, seed=0):
    q = rect(x, y, x + w, y + h, .8, seed); s.paper(q, .5); s.pen(np.vstack([q, q[:1]]), 1.6, smooth=False)
    s.push(x + 4, y + 4); g = np.random.default_rng(seed); W, HH = w - 8, h - 8; s.wash(rect(0, 0, W, HH), .15); k = seed % 4
    if k == 0: s.wash(blob([(0, HH), (W * .3, HH * .45), (W * .6, HH * .8), (W * .85, HH * .35), (W, HH)]), .6)
    if k == 1: s.wash(oval(W / 2, HH * .42, W * .22, HH * .24), .5); s.wash(blob([(W * .1, HH), (W * .3, HH * .72), (W * .7, HH * .72), (W * .9, HH)]), .8)
    if k == 2: s.wash(rect(0, HH * .6, W, HH), .5); s.wash(blob([(W * .2, HH * .6), (W * .5, HH * .1), (W * .55, HH * .6)]), .3); s.pen([(W * .15, HH * .62), (W * .75, HH * .62)], 2)
    if k == 3: s.wash(oval(W * .5, HH * .5, W * .3, HH * .3), .7)
    s.pop()

def paper_pattern(s, w, kind, h=H, d=.16, seed=0):
    g = np.random.default_rng(seed)
    if kind == 'stripe':
        for x in np.arange(12, w, 26): s.wash(rect(x, -h + 2, x + 9, -20), d, edge=.4, wob=.6)
    if kind == 'dots':
        for j, y in enumerate(np.arange(-h + 16, -28, 24)):
            for x in np.arange(14 + 13 * (j % 2), w, 27): s.wash(oval(x, y, 2.6, 2.6), d * 1.8, wob=.3)
    if kind == 'sprig':
        for j, y in enumerate(np.arange(-h + 20, -30, 34)):
            for x in np.arange(18 + 19 * (j % 2), w, 38): s.pen([[(x, y + 7), (x + 1, y - 5)], [(x, y + 2), (x - 5, y - 2)], [(x, y), (x + 5, y - 5)]], .9, .8); s.wash(oval(x + 1, y - 7, 3, 3), d * 3, wob=.3)
    if kind == 'tile':
        for x in np.arange(0, w, 24): s.pen([(x, -92), (x, -20)], .7, .7)
        for y in (-92, -68, -44, -20): s.pen([(0, y), (w, y)], .7 if y > -92 else 1.4, .7 if y > -92 else 1.2)
    if kind == 'diamond':
        for x in np.arange(-h, w, 34):
            a = [(max(x, 0), -20 - (max(x, 0) - x)), (min(x + h - 20, w), -20 - (min(x + h - 20, w) - x))]; b = [(max(x, 0), -h + (max(x, 0) - x)), (min(x + h - 20, w), -h + (min(x + h - 20, w) - x))]
            if a[1][0] > a[0][0]: s.pen([a, b], .7, .5)
    if kind == 'plank':
        for y in np.arange(-h + 22, -10, 24): s.pen([(0, y), (w, y)], .9, .9)
        for _ in range(int(w / 16)): x, y = g.uniform(0, w), -h + 22 + 24 * g.integers(0, 9); s.pen([(x, y), (x, y + 24)], .9, .9)
    if kind == 'brick':
        for y in np.arange(-h + 8, -10, 15):
            for x in np.arange(g.uniform(0, 20), w, 32):
                if g.random() < .45: s.pen([[(x, y), (min(x + g.uniform(14, 28), w), y)], [(x, y), (x, y + 14)]], 1, 1.1)
                if g.random() < .18: s.wash(rect(x, y, min(x + 29, w), y + 13), .3, wob=.6)

# ---- The rooms -------------------------------------------------------------------------------------------------
def attic(s, w, side):
    """A room under the slope; side -1 left, 1 right."""
    pts = [(0, 0), (0, -76), (w + 11, -H - 34), (w + 11, 0)] if side < 0 else [(w, 0), (w, -76), (-11, -H - 34), (-11, 0)]
    s.paper(poly(pts), 0); s.wash(poly(pts), .5, pool=.8, fade=(0, -H, 0, 0, 1.4, .8))
    for u in (.25, .5, .75): x = w * u; y = -76 - (H - 42) * (u if side < 0 else 1 - u); s.pen([(x, y), (x, -9)], 1.6, 1.2); s.pen([(x + 7, y - (3.7 if side < 0 else -3.7)), (x + 7, -9)], 1, 1.1)
    s.pen([pts[1], pts[2]], 3); s.pen([(pts[1][0], pts[1][1] + 12), (pts[2][0], pts[2][1] + 12)], 1.2)
    floorline(s, w, .6)
def trunk(s, x, y, w, h, d=.5): box(s, x, y - h, x + w, y, d); s.pen([[(x, y - h * .62), (x + w, y - h * .62)], [(x + w * .2, y - h), (x + w * .2, y)], [(x + w * .8, y - h), (x + w * .8, y)]], 1.5); box(s, x + w * .44, y - h * .7, x + w * .56, y - h * .48, .1, 1)
def r00(s, w):
    attic(s, w, -1); trunk(s, 58, -9, 74, 40); trunk(s, 72, -49, 52, 28, .25); trunk(s, 140, -9, 48, 30, .8)
    # A dressmaker's dummy and a rolled rug.
    s.pen([[(262, -9), (262, -60)], [(246, -9), (262, -20), (278, -9)]], 2.4); d = [(247, -60), (240, -82), (250, -100), (244, -122), (256, -133), (268, -133), (280, -122), (274, -100), (284, -82), (277, -60)]; s.paper(blob(d)); s.wash(blob(d), .22); s.pen(d, 1.5, closed=True); s.pen([[(262, -132), (262, -62)], [(246, -100), (278, -100)]], .9); s.pen([(257, -134), (258, -143), (267, -143), (267, -134)], 2)
    q = [(205, -9), (214, -9), (236, -118), (226, -121)]; s.paper(poly(q)); s.wash(poly(q), .45); s.pen(q, 1.4, closed=True, smooth=False); s.wash(oval(231, -120, 6, 4), .9)
def r02(s, w):
    attic(s, w, 1)
def bellsheet(s, w): pass
def r10(s, w):
    wall(s, w, .22); paper_pattern(s, w, 'sprig', seed=1); skirting(s, w); window(s, 122, -196, 66, 84); floorline(s, w)
    bed(s, 24, 122, .22, 'dots'); shelf(s, 214, -150, 84)
    for i, x in enumerate((226, 252, 282)): pot(s, x, -150, 7, .5); leaves(s, x, -159, 32, 6, .8, i, 'round' if i % 2 else 'long')
    table(s, 212, 62, 48); pot(s, 228, -53, 9); leaves(s, 228, -65, 46, 9, .9, 5); box(s, 246, -72, 266, -53, .15); s.pen([[(266, -66), (276, -74)], [(276, -78), (280, -72)], [(248, -72), (256, -82), (264, -72)]], 1.5)
    s.pen([[(60, -256), (60, -226)]], 1); pot(s, 60, -214, 9); leaves(s, 60, -222, 24, 7, .8, 9, 'round'); s.pen([[(52 + i * 5, -224), (46 + i * 7, -200 + 6 * (i % 2)), (48 + i * 6, -186 + 5 * (i % 3))] for i in range(4)], 1.2)
def r12(s, w):
    wall(s, w, .30); paper_pattern(s, w, 'tile'); floorline(s, w, planks=False)
    # Where the bathtub was: a tap in the air, a mat, a pale patch and four marks on the floor.
    s.wash(blob([(28, -21), (34, -60), (150, -60), (156, -21)]), -.10, edge=-1.2, wob=1.5)
    s.pen([[(60, -62), (60, -92), (78, -92), (78, -84)], [(52, -94), (68, -94)], [(60, -92), (60, -100)]], 3); s.pen([(53, -100), (67, -100)], 3); s.pen([(78, -74), (78, -71)], 2)
    s.pen([[(37, -3), (47, -3)], [(42, -6), (42, -1)], [(139, -3), (149, -3)], [(144, -6), (144, -1)]], 1.6)
    box(s, 20, -150, 56, -118, .15); s.pen([[(26, -112), (26, -90)], [(48, -112), (47, -94)]], 1); s.pen([(18, -114), (62, -114)], 2); q = poly([(24, -114), (50, -114), (51, -78), (23, -79)]); s.paper(q); s.wash(q, .12); s.pen([(24, -114), (23, -79), (51, -78), (50, -114)], 1.3, smooth=False); s.pen([(24, -87), (50, -86)], 2.2)
    window(s, 98, -200, 50, 62, curtain=False)
    bed(s, 194, 124, .4, 'stripe'); frame(s, 214, -190, 44, 56, 1); shelf(s, 274, -150, 48); s.pen([(284, -150), (292, -182), (300, -150)], 1.6, smooth=False); s.pen([(292, -154), (298, -176)], 1.1); books(s, 304, -150, 18, 4)
    s.pen([(184, -5), (168, -5)], 1.2)
def r20(s, w):
    wall(s, w, .5); paper_pattern(s, w, 'plank', seed=4); floorline(s, w)
    for x, y, r in ((92, -170, 27),): s.paper(oval(x, y, r + 7, r + 7)); s.wash(oval(x, y, r + 7, r + 7), .3); s.wash(oval(x, y, r, r), 1.1); s.pen([oval(x, y, r, r), oval(x, y, r + 7, r + 7)], 1.6, closed=True); [s.fill(poly(oval(x + np.cos(a) * (r + 3.5), y + np.sin(a) * (r + 3.5), 1.4, 1.4)), 1.8) for a in np.linspace(0, 6.28, 8)]; s.pen([(x - 20, y + 10), (x - 6, y + 7), (x + 8, y + 11), (x + 20, y + 8)], 1.2)
    # A hammock.
    h = [(18, -112), (50, -72), (100, -56), (150, -72), (182, -112)]; z = np.vstack([curve(h), curve([(182, -112), (150, -86), (100, -73), (50, -86), (18, -112)])]); s.paper(poly(z)); s.wash(poly(z), .35); s.pen(h, 1.6); s.pen([[(4, -128), (18, -112)], [(196, -128), (182, -112)]], 1.8); s.pen([[(18, -112), (50, -86), (100, -73), (150, -86), (182, -112)]], 1.4); s.pen([[(x, -80 + abs(x - 100) * .06), (x + 4, -60 - abs(x - 100) * .16)] for x in range(46, 156, 11)], .8)
    trunk(s, 212, -9, 62, 38, .45); bottle = [(222, -49), (222, -66), (256, -66), (262, -60), (272, -60), (272, -54), (262, -54), (256, -49)]; s.paper(poly(bottle)); s.wash(poly(bottle), .08); s.pen(bottle, 1.4, closed=True, smooth=False); s.pen([[(230, -52), (250, -52)], [(240, -52), (240, -63)], [(233, -54), (240, -62), (247, -54)]], 1.2)
    s.pen([[(300, -9), (318, -150)], [(306, -9), (324, -148)]], 1.8); q = [(314, -150), (318, -186), (332, -196), (334, -150)]; s.pen([(26, -196), (26, -228), (50, -228), (50, -196)], 1.2); s.pen(oval(38, -214, 11, 13), 1.6, closed=True)
def r22(s, w):
    wall(s, w, .18); paper_pattern(s, w, 'stripe'); skirting(s, w); floorline(s, w)
    # Pigeon holes with letters.
    x0, y0 = 14, -176; box(s, x0, y0, x0 + 108, y0 + 84, .55)
    g = np.random.default_rng(3)
    for i in range(6):
        for j in range(4):
            a, b = x0 + 5 + i * 17, y0 + 5 + j * 19.5; s.wash(rect(a, b, a + 13, b + 15), .9, wob=.3)
            if g.random() < .7: q = [(a + 2, b + 15), (a + 1 + g.uniform(0, 2), b + 4), (a + 11, b + 3), (a + 12, b + 15)]; s.paper(poly(q), 0); s.pen(q, .9, smooth=False)
    table(s, 18, 96, 62); box(s, 30, -80, 58, -67, .1); s.pen([(30, -80), (44, -72), (58, -80)], 1); box(s, 66, -84, 84, -67, .8); s.pen([(75, -84), (75, -92)], 3)
    s.pen([[(140, -200), (140, -130)], [(134, -196), (150, -196)]], 2); q = [(142, -190), (160, -186), (164, -128), (138, -130)]; s.paper(poly(q)); s.wash(poly(q), .85); s.pen(q, 1.4, closed=True, smooth=False); s.pen([(140, -188), (150, -160), (163, -140)], 1.2, 2.2)
    window(s, 236, -204, 52, 72); bed(s, 196, 118, .28, 'check')
def r30(s, w):
    wall(s, w, .26); paper_pattern(s, w, 'diamond'); skirting(s, w); floorline(s, w)
    box(s, 206, -214, 318, -9, .5)
    for j in range(5): s.wash(rect(212, -209 + j * 39, 312, -175 + j * 39), .7, wob=.4); books(s, 214, -175 + j * 39, 96, 10 + j, True)
    bed(s, 8, 112, .75); table(s, 134, 62, 54, .4); box(s, 142, -66, 160, -59, .1, 1); box(s, 166, -80, 170, -59, .2, 1); box(s, 173, -76, 177, -59, .8, 1); box(s, 180, -83, 184, -59, .4, 1)
    window(s, 34, -200, 56, 76)
def r32(s, w):
    wall(s, w, .42); paper_pattern(s, w, 'brick', seed=8); floorline(s, w)
    # Weights, a poster and a row of dumbbells.
    s.pen([(24, -26), (124, -26)], 3.6)
    for x, r in ((32, 24), (42, 18), (116, 24), (106, 18)): z = oval(x, -26 - 0 * r, 4, r); s.paper(z); s.wash(z, 1.1); s.pen(z, 1.4, closed=True)
    box(s, 34, -210, 96, -118, .12); s.wash(oval(65, -178, 9, 9), .5); s.wash(blob([(48, -164), (82, -164), (76, -128), (54, -128)]), .9); s.pen([[(50, -160), (42, -176), (46, -190)], [(80, -160), (88, -176), (84, -190)]], 3.2); s.pen([(36, -194), (94, -194)], 3.6); s.wash(oval(37, -194, 4, 8), 1.2); s.wash(oval(93, -194, 4, 8), 1.2)
    shelf(s, 124, -118, 62)
    for x in (134, 154, 172): s.pen([(x - 5, -124), (x + 5, -124)], 2.4); s.wash(oval(x - 5, -124, 4, 5.5), 1.2); s.wash(oval(x + 5, -124, 4, 5.5), 1.2)
    bed(s, 194, 126, .7); window(s, 236, -204, 52, 70)
    q = [(150, -9), (146, -32), (156, -48), (170, -48), (180, -32), (176, -9)]; s.paper(blob(q)); s.wash(blob(q), .75); s.pen(q, 1.5, closed=True); s.pen([(156, -48), (155, -58), (171, -58), (170, -48)], 3)
def r40(s, w):
    wall(s, w, .16); paper_pattern(s, w, 'dots'); skirting(s, w); window(s, 120, -204, 60, 74); floorline(s, w)
    bed(s, 8, 96, .2, 'dots')
    for i, (x, y) in enumerate(((18, -190), (58, -200), (40, -150), (84, -160))): frame_(s, x, y, i)
    # A tent of sheets, a rocking horse, blocks.
    t = [(206, -9), (254, -118), (304, -9)]; s.paper(poly(t)); s.wash(poly(t), .3, pool=.9); s.pen([(200, -9), (254, -118), (308, -9)], 1.7, smooth=False); s.wash(poly([(240, -9), (254, -100), (270, -9)]), 1.0); s.pen([(240, -9), (254, -104), (270, -9)], 1.3, smooth=False); s.pen([(254, -118), (254, -132), (270, -126), (254, -121)], 1.4, smooth=False)
    for x, y, l in ((120, -9, 'A'), (139, -9, 'B'), (130, -27, 'C')): box(s, x - 9, y - 18, x + 9, y, .12); s.pen([[(x - 4, y - 5), (x, y - 14), (x + 4, y - 5)], [(x - 2, y - 8), (x + 2, y - 8)]] if l == 'A' else [[(x - 3, y - 14), (x - 3, y - 5), (x + 3, y - 7), (x - 3, y - 10), (x + 2, y - 12), (x - 3, y - 14)]] if l == 'B' else [(x + 3, y - 13), (x - 3, y - 11), (x - 2, y - 6), (x + 3, y - 5)], 1.3)
def frame_(s, x, y, i):
    q = rect(x, y, x + 30, y + 24, 2, i + 3); s.paper(q); s.pen(np.vstack([q, q[:1]]), 1, smooth=False)
    if i == 0: s.pen([[(x + 6, y + 18), (x + 6, y + 10), (x + 15, y + 5), (x + 24, y + 10), (x + 24, y + 18), (x + 6, y + 18)]], 1.2, smooth=False)
    if i == 1: s.pen([oval(x + 15, y + 9, 4, 4)], 1.1, closed=True); s.pen([[(x + 15, y + 13), (x + 15, y + 18)], [(x + 9, y + 14), (x + 21, y + 14)]], 1.1)
    if i == 2: s.pen([[(x + 5, y + 14), (x + 14, y + 9), (x + 22, y + 14), (x + 14, y + 18), (x + 5, y + 14)], [(x + 22, y + 14), (x + 27, y + 9), (x + 27, y + 18), (x + 22, y + 14)]], 1.1)
    if i == 3: s.pen([[(x + 15, y + 12), (x + 15 + 8 * np.cos(a), y + 12 + 8 * np.sin(a))] for a in np.linspace(0, 6.28, 9)], 1); s.fill(poly(oval(x + 15, y + 12, 3.5, 3.5)), 1.5)
def r42(s, w):
    wall(s, w, .28); paper_pattern(s, w, 'sprig', d=.1, seed=7); skirting(s, w); window(s, 30, -200, 50, 70); floorline(s, w)
    # An armchair with a cover, a radio, wool.
    c = [(20, -9), (16, -48), (28, -54), (32, -98), (52, -108), (74, -98), (76, -54), (92, -48), (88, -9)]; s.paper(blob(c)); s.wash(blob(c), .5, pool=.8); s.pen(c, 1.7, closed=True); s.pen([[(33, -52), (36, -34), (72, -34), (75, -52)], [(28, -54), (34, -50)]], 1.4); q = [(36, -106), (68, -106), (66, -84), (52, -78), (38, -84)]; s.paper(blob(q)); s.pen(q, 1, closed=True); s.pen([[(42, -100), (62, -86)], [(62, -100), (42, -86)]], .7)
    s.wash(oval(108, -18, 10, 9), .5); s.pen([oval(108, -18, 10, 9)], 1.3, closed=True); s.pen([[(99, -21), (108, -13), (117, -19)], [(101, -25), (110, -19), (117, -22)], [(118, -14), (130, -10), (146, -12)]], .9); s.pen([[(104, -24), (92, -44)], [(110, -26), (122, -46)]], 1.6)
    table(s, 118, 62, 56, cloth=True); q = [(130, -61), (130, -86), (140, -96), (158, -96), (168, -86), (168, -61)]; s.paper(blob(q)); s.wash(blob(q), .7); s.pen(q, 1.5, closed=True); s.paper(oval(149, -82, 8, 7), 0); s.pen([oval(149, -82, 8, 7)], 1, closed=True); s.pen([[(143 + 3 * i, -88), (143 + 3 * i, -76)] for i in range(5)], .7); s.fill(poly(oval(140, -67, 2, 2)), 2); s.fill(poly(oval(158, -67, 2, 2)), 2)
    bed(s, 200, 116, .25, 'check'); frame(s, 124, -190, 30, 38, 5); frame(s, 162, -196, 30, 38, 1); shelf(s, 226, -140, 82)
def r50(s, w):
    wall(s, w, .34); paper_pattern(s, w, 'tile'); floorline(s, w)
    # The porter's lodge: keys, a kettle, a desk under the lamp.
    box(s, 24, -206, 118, -130, .6)
    for i in range(5):
        for j in range(2): x, y = 38 + i * 17, -194 + j * 34; s.pen([[(x, y), (x, y + 4)]], 1.6); s.paper(oval(x, y + 8, 4, 4), 0); s.pen(oval(x, y + 8, 3.6, 3.6), 1.4, closed=True); s.pen([[(x, y + 12), (x, y + 23)], [(x, y + 19), (x + 4, y + 19)], [(x, y + 23), (x + 4, y + 23)]], 1.5)
    table(s, 14, 116, 56, .5); box(s, 26, -72, 60, -61, .15); s.pen([[(30, -68), (54, -67)], [(30, -65), (48, -64)]], .7)
    s.pen([(88, -61), (88, -84), (104, -96)], 2.2); q = [(94, -98), (104, -108), (118, -92), (108, -84)]; s.paper(blob(q)); s.wash(blob(q), 1.0); s.pen(q, 1.4, closed=True)
    box(s, 236, -70, 318, -9, .75); box(s, 246, -58, 282, -20, .25); s.pen([(290, -56), (306, -56)], 1.4); s.pen([(290, -46), (306, -46)], 1.4); s.pen([(312, -70), (312, -256)], 5, 1.4)
    q = [(252, -71), (248, -90), (258, -102), (278, -102), (286, -90), (282, -71)]; s.paper(blob(q)); s.wash(blob(q), .4); s.pen(q, 1.5, closed=True); s.pen([[(255, -102), (267, -118), (280, -102)], [(284, -88), (296, -98)]], 1.8)
    window(s, 152, -200, 62, 74)
def r51(s, w): pass
def r52(s, w):
    wall(s, w, .22); paper_pattern(s, w, 'brick', seed=3); floorline(s, w, planks=False)
    # The baker's oven and shelves of loaves.
    q = [(196, -9), (196, -120), (214, -156), (260, -170), (304, -156), (322, -120), (322, -9)]; s.paper(poly(q)); s.wash(poly(q), .35, pool=.9); s.pen(q, 1.8, smooth=False); s.wash(blob([(226, -62), (226, -98), (258, -116), (292, -98), (292, -62)]), 1.5); s.pen([(224, -60), (224, -100), (258, -120), (294, -100), (294, -60), (224, -60)], 1.8); s.pen([(246, -170), (246, -256)], 1.8); s.pen([(272, -170), (272, -256)], 1.8); s.pen([[(200 + (j % 2) * 9 + i * 20, -52 + j * 14), (214 + (j % 2) * 9 + i * 20, -52 + j * 14)] for i in range(6) for j in range(3)], .9)
    for y in (-190, -140): shelf(s, 14, y, 122)
    g = np.random.default_rng(5)
    for y in (-190, -140):
        x = 24
        while x < 124:
            r = g.uniform(9, 15); q = [(x - r * .2, y), (x, y - 11), (x + r, y - 14), (x + r * 2, y - 10), (x + r * 2.1, y)]
            if x + 2 * r < 134: s.paper(blob(q)); s.wash(blob(q), .3); s.pen(q, 1.3, closed=True); s.pen([[(x + r * u, y - 11), (x + r * u + 4, y - 5)] for u in (.5, 1, 1.5)], 1)
            x += r * 2.3
    table(s, 18, 130, 58, .5); q = [(34, -63), (40, -78), (62, -82), (82, -74), (84, -63)]; s.paper(blob(q)); s.wash(blob(q), .1); s.pen(q, 1.5, closed=True)
    q = [(150, -9), (146, -40), (154, -52), (176, -52), (186, -40), (182, -9)]; s.paper(blob(q)); s.wash(blob(q), .12); s.pen(q, 1.5, closed=True); s.pen([[(152, -46), (180, -46)], [(158, -52), (154, -60)], [(174, -52), (180, -60)]], 1.2)
def r60(s, w):
    wall(s, w, .8, (1.3, 1)); paper_pattern(s, w, 'brick', seed=9); floorline(s, w, .8, False)
    # A coal heap under its chute.
    q = [(10, -9), (30, -60), (80, -104), (120, -92), (170, -60), (214, -9)]; s.wash(blob(q), 1.6, pool=.9); g = np.random.default_rng(4)
    for _ in range(46): u = g.uniform(0, 1); x = 24 + u * 172; t = 1 - abs(u - .38) * 1.7; y = -9 - g.uniform(0, 1) * 84 * max(.1, t); a = g.uniform(0, 6); k = [(x + np.cos(a + b) * g.uniform(4, 9), y + np.sin(a + b) * g.uniform(3, 7)) for b in (0, 1.2, 2.5, 3.8, 5)]; s.paper(poly(k), 0, .25); s.wash(poly(k), 1.3, wob=.2); s.pen([k[0], k[1], k[2]], .9, 2.4, smooth=False)
    q = [(0, -236), (18, -244), (78, -130), (58, -122)]; s.paper(poly(q)); s.wash(poly(q), .4); s.pen(q, 1.6, closed=True, smooth=False); s.pen([(232, -9), (258, -128)], 3.4); q = [(222, -9), (218, -34), (240, -38), (248, -12)]; s.paper(blob(q)); s.wash(blob(q), 1); s.pen(q, 1.6, closed=True)
    q = [(272, -9), (268, -44), (312, -44), (308, -9)]; s.paper(poly(q)); s.wash(poly(q), .4); s.pen(q, 1.5, closed=True, smooth=False); s.pen([(268, -44), (290, -66), (312, -44)], 1.4)
def r61(s, w): pass
def r62(s, w):
    wall(s, w, .5, (1.3, .9)); paper_pattern(s, w, 'brick', seed=12); floorline(s, w, .5, False)
    # The laundry: a copper, a line of washing, baskets.
    s.pen([(0, -206), (90, -192), (200, -190), (330, -204)], 1.4)
    for i, (x, k) in enumerate(((26, 'shirt'), (92, 'sock'), (116, 'sock'), (150, 'sheet'), (250, 'pants'))):
        y = -196 + 3 * (i == 0) + 0 * x
        if k == 'shirt': q = [(x, y), (x + 40, y + 2), (x + 54, y + 24), (x + 42, y + 28), (x + 38, y + 20), (x + 38, y + 62), (x + 2, y + 60), (x + 2, y + 18), (x - 6, y + 26), (x - 14, y + 18)]
        if k == 'sock': q = [(x, y + 3), (x + 12, y + 3), (x + 12, y + 24), (x + 22, y + 32), (x + 14, y + 38), (x, y + 28)]
        if k == 'sheet': q = [(x, y + 5), (x + 80, y + 4), (x + 78, y + 78), (x + 40, y + 74), (x + 3, y + 80)]
        if k == 'pants': q = [(x, y), (x + 38, y - 2), (x + 42, y + 62), (x + 26, y + 62), (x + 19, y + 22), (x + 13, y + 62), (x - 3, y + 62)]
        s.paper(poly(q)); s.wash(poly(q), .12 if k != 'sock' else .7, wob=.6); s.pen(q, 1.4, closed=True, smooth=False); s.pen([[(q[0][0] + 3, y - 6), (q[0][0] + 3, y + 6)], [(q[1][0] - 3, y - 6), (q[1][0] - 3, y + 6)]], 2)
    q = [(22, -9), (16, -62), (102, -62), (96, -9)]; s.paper(poly(q)); s.wash(poly(q), .7); s.pen(q, 1.7, closed=True, smooth=False); z = oval(59, -62, 43, 9); s.paper(z); s.wash(z, .35); s.pen(z, 1.5, closed=True); s.pen([[(40, -70), (36, -84), (42, -96)], [(60, -72), (64, -86), (58, -100)], [(78, -70), (74, -82)]], 1, .7)
    q = [(238, -9), (230, -46), (314, -46), (306, -9)]; s.paper(poly(q)); s.wash(poly(q), .25); s.pen(q, 1.6, closed=True, smooth=False); s.pen([[(234 + i * 13, -46), (240 + i * 11, -9)] for i in range(1, 6)] + [[(233, -34), (311, -34)], [(236, -22), (309, -22)]], .9); q = [(236, -46), (246, -62), (268, -58), (288, -66), (308, -48)]; s.paper(blob(q)); s.wash(blob(q), .08); s.pen(q, 1.4)
ROOMS = {(0, 0): r00, (0, 2): r02, (1, 0): r10, (1, 2): r12, (2, 0): r20, (2, 2): r22, (3, 0): r30, (3, 2): r32, (4, 0): r40, (4, 2): r42, (5, 0): r50, (5, 2): r52, (6, 0): r60, (6, 2): r62}

def landing(s, r):
    w = 260; cellar = r == 6; h = H
    if r == 0:
        s.paper(rect(0, -h - 60, w, 0), 0); q = [(0, 0), (0, -H - 38), (130, -H - 112), (w, -H - 38), (w, 0)]; s.paper(poly(q), 0); s.wash(poly(q), .42, pool=.7, fade=(0, -h, 0, 0, 1.3, .8)); s.pen([(0, -h - 38), (130, -h - 112), (w, -h - 38)], 3, smooth=False); s.pen([[(24, -h - 40), (236, -h - 40)]], 4, 1.3); window(s, 106, -h + 6, 50, 48, curtain=False)
    else: wall(s, w, .62 if cellar else .30)
    if cellar: paper_pattern(s, w, 'brick', seed=20)
    elif r: s.pen([(0, -84), (w, -84)], 1.2, 1.1); s.wash(rect(0, -84, w, -9), .16, wob=.8); s.pen([[(x, -84), (x, -20)] for x in np.arange(16, w, 27)], .7, .8)
    if r == 5:
        box(s, 158, -150, 236, -9, .8)
    floorline(s, w, .35)
    # The stairs up, from the middle of the floor to the hole at the top right.
    if r > 0:
        n = 13; x0, x1 = 104, 244; pts = []
        for i in range(n): x = lerp(x0, x1, i / n); y = -9 - (FH - 9) * (i) / n; X = lerp(x0, x1, (i + 1) / n); Y = -9 - (FH - 9) * (i + 1) / n; pts += [(x, y), (x, Y)]
        pts += [(x1, -h - 6)]; under = pts + [(x1, -h + 30), (x0 + 24, -9)]; s.paper(poly(under), 0); s.wash(poly(under), .5, pool=.6, edge=.3); 
        s.wash(poly([(x0 + 24, -9), (x1, -h + 30), (x1, -h + 60), (x0 + 60, -9)]), .35, edge=0, wob=2)
        s.pen(pts, 1.5, smooth=False, taper=0); s.pen([(x0 + 24, -9), (x1, -h + 30)], 1.6)
        s.pen([[(lerp(x0, x1, (i + .4) / n), -9 - (FH - 9) * (i + 1) / n), (lerp(x0, x1, (i + .4) / n), -9 - (FH - 9) * (i + 1) / n - 44)] for i in range(0, n - 2, 1)], .9, 1.3); s.pen([(x0 - 2, -66), (x1 - 26, -h - 6 + 2)], 3.2); s.pen([(x0 - 1, -9), (x0 - 1, -72)], 4.4); s.fill(poly(oval(x0 - 1, -76, 5, 5)), 1.8)

def house(k=2.0):
    s = Sheet(1080, TOP + FH * 7 + 22, k, 5)
    # The body of the walls first.
    out = [(58, floor(6) + 16), (58, floor(0) - 84), (30, floor(0) - 74), (540, 14), (1050, floor(0) - 74), (1066, floor(0) - 74), (1066, floor(6) + 16)]
    s.paper(poly(out), 1.5); s.wash(poly([(60, floor(6) + 14), (60, floor(0) - 84), (540, 22), (1064, floor(0) - 78), (1064, floor(6) + 14)]), .95, pool=.8, edge=.5)
    for r in range(7):
        y = floor(r)
        for c in (0, 2, 1):
            x0, x1 = COL[c]; s.push(x0, y)
            if c == 1: landing(s, r)
            else: ROOMS[r, c](s, x1 - x0)
            s.pop()
        # Doorways in the two inner walls.
        for x in (400, 670):
            if r == 0: s.paper(rect(x, y - 186, x + 10, y), .0); s.wash(rect(x, y - 186, x + 10, y), .5)
            else: s.paper(rect(x - 1, y - 192, x + 11, y), 0); s.wash(rect(x - 1, y - 192, x + 11, y), .22, edge=.2)
            s.pen([[(x - 3, y - 193), (x + 13, y - 193)], [(x - 1, y - 192), (x - 1, y)], [(x + 11, y - 192), (x + 11, y)]], 1.6); s.wash(rect(x - 1, y - 9, x + 11, y), .5)
        # Outer edges of the rooms.
        t = -H if r else -80
        s.pen([[(70, y + t), (70, y)], [(1010, y + t), (1010, y)]], 1.8)
        if r: s.pen([[(70, y - H), (400, y - H)], [(410, y - H), (590, y - H)], [(680, y - H), (1010, y - H)]], 1.8)
        s.pen([(70, y), (1010, y)], 2)
        # The hole the stairs come through.
        if r < 6: s.paper(rect(596, y - 9, 656, y + SLAB), 0); s.wash(rect(596, y - 9, 656, y + SLAB), .75); s.pen([[(596, y - 9), (596, y + SLAB)], [(656, y - 9), (656, y + SLAB)]], 1.5); s.pen([[(660, y - 52), (660, y - 9)], [(590, y - 52), (590, y - 9)], [(590, y - 52), (560, y - 52)]], 2, 1.4)
    # The food lift in its shaft on the right.
    x0, x1 = 1016, 1058; y0, y1 = floor(1) - 150, floor(6); s.paper(rect(x0, y0, x1, y1), 0); s.wash(rect(x0, y0, x1, y1), 1.2, pool=.8, ); s.pen([[(x0, y0), (x0, y1)], [(x1, y0), (x1, y1)], [(x0, y0), (x1, y0)]], 1.8)
    for r in range(1, 7): y = floor(r); s.paper(rect(1008, y - 66, 1018, y - 12), 0); s.wash(rect(1008, y - 66, 1018, y - 12), .6); s.pen([[(1006, y - 66), (1020, y - 66)], [(1006, y - 12), (1020, y - 12)]], 2)
    # The roof, gutters.
    s.pen([(24, floor(0) - 70), (540, 12), (1056, floor(0) - 70)], 5.5, 1.7, smooth=False); s.pen([(34, floor(0) - 62), (540, 24), (1046, floor(0) - 62)], 1.6, smooth=False)
    # The iron ladder up the outside on the left.
    y0, y1 = floor(1) - 190, floor(5) - 2
    s.pen([[(14, y0), (14, y1)], [(48, y0), (48, y1)]], 3); s.pen([[(14, y), (48, y)] for y in np.arange(y0 + 10, y1, 18)], 2); s.pen([[(48, floor(r) - 60), (62, floor(r) - 60)] for r in range(1, 6)], 2.4)
    for r in range(1, 6): y = floor(r); s.paper(rect(60, y - 128, 72, y - 22), 0); s.wash(rect(60, y - 128, 72, y - 22), .15); s.pen([[(57, y - 129), (75, y - 129)], [(57, y - 21), (75, y - 21)]], 2.2)
    # The ground.
    s.pen([(0, floor(5) + 5), (58, floor(5) + 5)], 2.4); s.pen([(1066, floor(5) + 5), (1080, floor(5) + 5)], 2.4)
    g = poly([(0, floor(5) + 6), (57, floor(5) + 6), (57, floor(6) + 24), (0, floor(6) + 24)]); s.wash(g, 1.0, pool=.9); s.wash(rect(1067, floor(5) + 6, 1080, floor(6) + 24), 1.0); s.wash(rect(0, floor(6) + 8, 1080, floor(6) + 24), 1.2)
    return s
if __name__ == '__main__':
    import sys; k = float(sys.argv[1]); im = house(k).sprite()
    # Clear sky above the roof, also where a room's corner stuck out.
    from PIL import Image, ImageChops, ImageDraw
    y = floor(0); m = Image.new('L', im.size, 255); ImageDraw.Draw(m).polygon([(a * k, b * k) for a, b in ((0, 0), (1080, 0), (1080, y - 78), (1062, y - 78), (540, 7), (18, y - 78), (0, y - 78))], fill=0)
    im.putalpha(ImageChops.multiply(im.getchannel('A'), m)); im.save(sys.argv[2])
