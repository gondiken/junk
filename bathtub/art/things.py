"""The clues, before and after, and everything that goes missing. Each stands on y = 0 around x = 0."""
import numpy as np
from heat import *
from house import box, pot, lerp, frame

def solid(s, q, d, w=1.5, smooth=True, **k):
    z = blob(q) if smooth else poly(q); s.paper(z, .9); s.wash(z, d, **k); s.pen(q, w, closed=True, smooth=smooth)
def glow(s, x, y, r, a=.55): pass

# ---- Clues: 0 as it always is, 1 as somebody left it ----
def lamp(s, on):
    """Hangs from the ceiling at y = 0; the shade ends about 55 below."""
    s.push(0, 0, .42 if on else 0); s.pen([(0, 0), (0, 26)], 1.6); solid(s, [(-7, 26), (7, 26), (24, 50), (-24, 50)], .75, smooth=False); s.pen([(-25, 50), (25, 50)], 2.4); z = oval(0, 53, 6, 6); s.paper(z); s.wash(z, .08); s.pen(z, 1.3, closed=True)
    if on: s.pen([(9, 33), (4, 38), (10, 42), (5, 48)], 1.6)
    s.pop()
    if on: s.pen([[(-30, 30), (-37, 38), (-38, 47)], [(-23, 22), (-31, 28)], [(22, 62), (30, 58)], [(18, 70), (30, 66)]], 1.4, 1.4)
def board(s, on):
    if not on:
        # Loose: one end stands up, with its nails out.
        s.wash(blob([(-27, -2), (22, -6), (25, 1), (-27, 2)]), 1.5, wob=.3); solid(s, [(-28, -6), (24, -19), (26, -12), (-27, 0)], .1, smooth=False, w=1.8)
        s.pen([[(-18, -8), (-19, -15)], [(17, -17), (15, -25)]], 2.2); s.pen([[(-22, -15), (-16, -16)], [(12, -25), (18, -26)]], 2.4); s.pen([(-12, -5), (8, -10)], .8, .8); return
    s.wash(blob([(-24, -8), (24, -8), (23, 1), (-23, 1)]), 1.8, wob=.4)
    solid(s, [(-23, -5), (-18, -11), (4, -39), (8, -33), (-14, -3)], .28, smooth=False, w=1.7); solid(s, [(24, -5), (20, -11), (9, -25), (4, -21), (16, -2)], .28, smooth=False, w=1.7)
    s.pen([[(4, -39), (7, -45), (5, -36), (11, -40), (8, -33)], [(-16, -9), (1, -30)]], 1.2); s.pen([[(-30, -16), (-37, -22)], [(-27, -24), (-31, -33)], [(28, -20), (35, -27)]], 1.4, 1.4)
def picture(s, on):
    """Hangs from a nail at 0, 0."""
    s.fill(poly(oval(0, 0, 2, 2))); s.push(0, 0, 0 if on else -.30); s.pen([[(0, 0), (-17, 17)], [(0, 0), (17, 17)]], 1.1)
    solid(s, [(-26, 16), (26, 16), (26, 58), (-26, 58)], .7, smooth=False, w=1.8); q = rect(-20, 22, 20, 52); s.paper(q); s.wash(q, .12); s.wash(blob([(-20, 52), (-10, 38), (-1, 45), (8, 33), (20, 50)]), .75, wob=.4); s.wash(oval(9, 29, 3.4, 3.4), .5, wob=.2); s.pen(q, 1.1, closed=True, smooth=False)
    if on: s.pen([[(-34, 14), (-34, 4), (-24, 4)], [(34, 60), (34, 70), (24, 70)]], 1.5, 1.4, smooth=False)
    s.pop()
def clock(s, on):
    solid(s, [(-17, 0), (-17, -14), (-13, -18), (-13, -76), (-19, -82), (-19, -118), (0, -134), (19, -118), (19, -82), (13, -76), (13, -18), (17, -14), (17, 0)], .8, smooth=False, w=1.7)
    z = oval(0, -101, 13.5, 13.5); s.paper(z, 0); s.wash(z, .05); s.pen(z, 1.5, closed=True); a = [-1.2, .5] if on else [2.4, 2.0]
    s.pen([[(0, -101), (np.cos(a[0]) * 10, -101 + np.sin(a[0]) * 10)], [(0, -101), (np.cos(a[1]) * 7, -101 + np.sin(a[1]) * 7)]], 1.9)
    q = rect(-8, -70, 8, -24); s.paper(q, 0); s.wash(q, .3); s.pen(q, 1.2, closed=True, smooth=False); s.push(0, -70, .28 if on else 0); s.pen([(0, 0), (0, 34)], 1.3); s.fill(poly(oval(0, 36, 5, 5)), 1.9); s.pop()
    if on: s.pen([[(-26, -112), (-33, -116)], [(-26, -101), (-34, -101)], [(-26, -90), (-33, -86)], [(26, -112), (33, -116)], [(26, -101), (34, -101)], [(26, -90), (33, -86)]], 1.7, 1.6)
def plant(s, on):
    solid(s, [(-15, -22), (15, -22), (11, 0), (-11, 0)], .5, smooth=False); s.pen([(-17, -22), (17, -22)], 3)
    st = [(0, -23), (2, -48), (-1, -74), (1, -92)] if on else [(0, -23), (3, -48), (14, -60), (25, -52), (27, -38)]; s.pen(st, 2.6)
    lv = [((1, -46), -.9), ((1, -56), .8)] if on else [((2, -40), 2.0), ((5, -50), -2.3)]
    for (x, y), a in lv: s.push(x, y, a); q = curve([(0, 0), (8 if a > 0 else -8, -10), (0, -24), (-3 if a > 0 else 3, -10)], True); s.paper(poly(q), .3); s.wash(poly(q), .9, wob=.3); s.pen(q[::4], 1.2, closed=True); s.pop()
    x, y = st[-1]
    if on:
        for t in np.linspace(0, 6.28, 10)[:-1]: q = oval(x + np.cos(t) * 15, y + np.sin(t) * 15, 8.4, 5, t); s.paper(q, .3); s.wash(q, .15, wob=.3); s.pen(q, 1.2, closed=True)
        z = oval(x, y, 9.5, 9.5); s.paper(z, 0); s.wash(z, 1.3, wob=.4)
        for a, b in ((-21, -36), (22, -40), (-26, -60)): solid(s, [(a, b - 6), (a + 3.6, b + 1), (a, b + 4), (a - 3.6, b + 1)], .3, 1.2)
        s.wash(blob([(-22, -2), (0, -4), (24, -2), (18, 3), (-16, 3)]), .7, wob=.8)
    else:
        for t in np.linspace(.3, 2.9, 5): q = oval(x + np.cos(t) * 10, y + np.sin(t) * 12, 8, 3.8, t); s.paper(q, .3); s.wash(q, .4, wob=.3); s.pen(q, 1.1, closed=True)
        z = oval(x, y, 8, 7); s.paper(z, 0); s.wash(z, 1.2, wob=.4)
def tin(s, on):
    if not on:
        solid(s, [(-18, 0), (-18, -24), (18, -24), (18, 0)], .35, smooth=False); solid(s, [(-20, -24), (-20, -31), (20, -31), (20, -24)], .8, smooth=False); s.fill(poly(oval(0, -34, 3.4, 3.4))); z = oval(0, -12, 7, 7); s.paper(z, 0); s.pen(z, 1.2, closed=True); [s.fill(poly(oval(a, b, 1.2, 1.2))) for a, b in ((-2, -14), (3, -12), (-1, -9))]; return
    s.push(-4, 0, 0); solid(s, [(-18, 0), (-18, -24), (18, -24), (18, 0)], .35, smooth=False); z = oval(0, -24, 18, 5); s.paper(z); s.wash(z, 1.4); s.pen(z, 1.5, closed=True); s.pop()
    s.push(24, 0, -1.15); solid(s, [(-2, -4), (-2, 3), (32, 3), (32, -4)], .8, smooth=False); s.pop()
    g = np.random.default_rng(1); [s.fill(poly(oval(g.uniform(-34, 44), g.uniform(-4, 2), *g.uniform(1, 2.2, 2)))) for _ in range(16)]
    z = [(-34, -1), (-38, -9), (-30, -15), (-27, -9), (-23, -7), (-25, -1)]; solid(s, z, .22, 1.3); [s.fill(poly(oval(a, b, 1.2, 1.2))) for a, b in ((-33, -8), (-29, -5))]
def cat(s, on):
    b = [(-30, -2), (-32, -15), (32, -15), (30, -2)]
    if not on:
        z = [(-26, -12), (-22, -25), (-6, -31), (12, -28), (24, -18), (24, -10), (0, -7)]; solid(s, z, 1.5, pool=.9); s.wash(blob([(10, -25), (12, -34), (17, -27), (22, -30), (25, -20), (18, -14), (9, -17)]), 1.6); s.pen([[(14, -20), (17, -18.6), (20, -20)]], 1.1, 0); s.paper(s.stroke_path([(13, -19), (16, -17.4), (19, -19)], 1.1), 0); s.paper(s.stroke_path([(-18, -14), (-2, -10), (8, -14)], 1), 0)
    solid(s, b, .3, smooth=False); s.pen([[(-31 + i * 8, -14), (-29 + i * 7.6, -3)] for i in range(1, 8)] + [[(-31, -9), (31, -9)]], 1); s.pen([(-33, -15), (33, -15)], 3)
    if on:
        x = 0; body = [(x - 14, -14), (x - 17, -34), (x - 8, -54), (x + 6, -55), (x + 13, -36), (x + 15, -14)]; solid(s, body, 1.5, pool=.9)
        s.pen([(-12, -16), (-28, -22), (-34, -40), (-28, -54), (-22, -50)], 5.2, 1.9, taper=.5)
        h = [(-13, -58), (-14, -72), (-15, -86), (-7, -78), (5, -78), (13, -86), (13, -71), (11, -59), (0, -53)]; s.paper(blob(h), .8); s.wash(poly(curve(h, True, 5)), 1.5); s.pen([[(-15, -86), (-7, -77)], [(13, -86), (5, -77)]], 1.6, 2)
        for a in (-6, 5): z = oval(a, -68, 3.4, 3.8); s.paper(z, 0); s.fill(poly(oval(a + .6, -68, 1.1, 3)))
        s.paper(s.stroke_path([(-3, -61), (-.5, -59.5), (2, -61)], 1), 0); s.pen([[(-10, -63), (-25, -65)], [(-10, -61), (-24, -58)], [(9, -63), (24, -65)], [(9, -61), (23, -58)]], .9)
def bird(s, on):
    """A cage hanging from 0, 0."""
    s.pen([(0, 0), (0, 14)], 1.5); c = [(-24, 78), (-24, 40), (-17, 22), (0, 14), (17, 22), (24, 40), (24, 78)]; s.wash(poly(curve(c)), .10); z = [(-27, 78), (27, 78), (25, 85), (-25, 85)]
    s.pen([(-20, 62), (20, 62)], 2)
    if on:
        q = [(-8, 62), (-11, 48), (-5, 38), (4, 31), (12, 34), (11, 45), (6, 58)]; solid(s, q, .35); solid(s, [(-8, 58), (-19, 72), (-13, 74), (-3, 61)], .9, 1.2); s.fill(blob([(11, 33), (20, 28), (14, 36)])); s.fill(blob([(11, 37), (17, 41), (10, 41)])); s.fill(poly(oval(6, 37, 1.6, 1.6))); s.wash(blob([(-8, 46), (0, 45), (2, 55), (-6, 60)]), .8); s.pen([[(3, 31), (0, 23)], [(5, 31), (5, 22)]], 1.3)
    else: q = [(-9, 62), (-12, 50), (-4, 42), (7, 44), (10, 54), (6, 62)]; solid(s, q, .35); s.wash(blob([(-9, 48), (3, 44), (9, 54), (-2, 58)]), .8); s.pen([(-1, 50), (2, 51.5), (5, 50)], 1.1); solid(s, [(-7, 60), (-15, 72), (-10, 74), (-3, 62)], .9, 1.1)
    s.pen([c] + [[(x, 78), (x, 40), (x * .6, 21), (0, 14)] for x in (-14, -5, 5, 14)], 1.1); solid(s, z, .8, smooth=False)
    if on:
        for x, y, k in ((32, 26, 1), (44, 8, 1.25), (-34, 18, 1.1)): s.push(x, y, .12, k); s.fill(poly(oval(0, 0, 4.2, 3.2, -.3))); s.pen([(3.6, -1), (3.6, -17), (10, -13)], 1.8, smooth=False); s.pop()
def lantern(s, on):
    """Hangs on a wall hook at 0, 0."""
    s.pen([(-12, -4), (0, -6), (3, 1)], 2.4); s.pen([(-9, 12), (0, 1), (9, 12)], 1.3)
    if on: glow(s, 0, 27, 56, .42)
    solid(s, [(-11, 12), (11, 12), (8, 18), (-8, 18)], .9, smooth=False); q = rect(-9, 18, 9, 40); s.paper(q, 0); s.wash(q, .1 if on else .55); s.pen(q, 1.4, closed=True, smooth=False); solid(s, [(-12, 40), (12, 40), (12, 45), (-12, 45)], .9, smooth=False)
    if on: s.wash(blob([(0, 21), (5, 31), (0, 38), (-5, 31)]), 1.4, yellow=True, wob=.2); s.pen([[(-20, 18), (-28, 13)], [(-21, 29), (-31, 29)], [(20, 18), (28, 13)], [(21, 29), (31, 29)]], 1.6, 1.4)
    else: s.pen([(0, 38), (0, 33)], 1.4)
def chair(s, on):
    s.push(0, 0, 0 if not on else .0)
    s.pen([[(-11, -30), (-13, 0)], [(11, -30), (13, 0)], [(-11, -30), (-13, -72)]], 2.6); solid(s, [(-14, -34), (13, -34), (14, -28), (-14, -28)], .5, smooth=False); s.pen([[(-12, -50), (-12, -50)], [(-12, -13), (12, -13)]], 1.4); s.pop()
CLUES = dict(lamp=lamp, board=board, picture=picture, clock=clock, plant=plant, tin=tin, cat=cat, bird=bird, lantern=lantern)

def prints(s, shoe, n=6, kind='wet'):
    """Footprints seen from above on the floor strip, going right; length about 150. Wet ones are cold and blue, coal dust keeps warm, and so do bare feet."""
    s.acc = 1.0 if kind == 'wet' and shoe != 'bare' else 0; g = np.random.default_rng(3); hot = (.96, .74) if shoe == 'bare' else (.80, .52) if kind == 'soot' else (.80, .60)
    for i in range(n):
        x, y = -72 + i * 27, -2.6 if i % 2 else 3.2; s.push(x, y, 0, 1.12, .72); f = lambda q: s.body(blob(q) if len(q) < 9 else poly(q), *hot, 2.4, wob=0)
        if shoe == 'big': f(oval(5, 0, 7.5, 6)); f(oval(-8, 0, 4.6, 5))
        if shoe == 'long': f(oval(6, 0, 10.5, 3.7)); f(oval(-10, 0, 3.6, 3.3))
        if shoe == 'heel': f([(1, -3.6), (10, -2), (12, 0), (10, 2), (1, 3.6), (-1, 0)]); f(oval(-8, 0, 2.2, 2.6))
        if shoe == 'small': f(oval(3, 0, 4.4, 3.4)); f(oval(-4.5, 0, 2.8, 2.8))
        if shoe == 'bare':
            f(oval(3, 0, 5.5, 4.4)); f(oval(-6, 0, 3.6, 3.4))
            for j in range(5): f(oval(11 - abs(j - 1) * .7, -4.4 + j * 2.2, 1.7 if j else 2.1, 1.4 if j else 1.8))
        if kind == 'soot': [f(oval(g.uniform(-13, 15), g.uniform(-8, 8), 1.3, 1.5)) for _ in range(4)]
        s.pop()
    s.acc = 0

# ---- What goes missing --------------------------------------------------------------------------------------------
def umbrella(s): s.pen([(0, -92), (0, -14), (3, -4), (11, -4), (13, -11)], 3); q = [(-46, -50), (-34, -74), (0, -92), (34, -74), (46, -50), (30, -56), (15, -50), (0, -57), (-15, -50), (-30, -56)]; solid(s, q, 1.0, pool=.8); s.pen([[(0, -91), (-15, -51)], [(0, -91), (15, -51)]], 1.1, 2.2); s.pen([(0, -92), (0, -100)], 2.4)
def kettle(s): solid(s, [(-30, 0), (-34, -30), (-20, -48), (20, -48), (34, -30), (30, 0)], .5); solid(s, [(30, -22), (50, -46), (56, -42), (36, -10)], .5); s.pen([(-20, -48), (-24, -74), (0, -84), (24, -74), (20, -48)], 4); solid(s, [(-16, -47), (0, -55), (16, -47)], .8); s.fill(poly(oval(0, -58, 4, 4))); s.paper(blob([(-22, -34), (-14, -40), (-18, -18), (-24, -16)]), 0)
def wheel(s):
    for r, w in ((42, 4.5), (36, 1.4), (6, 2)): s.pen(oval(0, -44, r, r), w, closed=True)
    s.pen([[(np.cos(a) * 6, -44 + np.sin(a) * 6), (np.cos(a) * 36, -44 + np.sin(a) * 36)] for a in np.linspace(0, 6.28, 15)[:-1]], 1)
def horn(s): solid(s, [(-6, -14), (-26, -58), (-44, -84), (0, -98), (46, -84), (26, -58), (7, -14)], .5, pool=.9); z = oval(0, -86, 45, 12); s.paper(z); s.wash(z, .9, pool=.9); s.pen(z, 1.7, closed=True); s.pen([[(-3, -20), (-16, -74)], [(3, -20), (16, -74)], [(0, -20), (0, -74)]], 1); s.pen([(0, -14), (0, -2), (12, 0)], 5)
def accordion(s):
    solid(s, [(-48, -4), (-52, -58), (-28, -62), (-26, -2)], .85, smooth=False); solid(s, [(28, -2), (30, -62), (52, -58), (48, -4)], .85, smooth=False); q = [(-27, -60)] + [(-27 + i * 5.7, -60 - (6 if i % 2 else 0)) for i in range(1, 10)] + [(29, -60), (27, -4)] + [(27 - i * 5.6, -4 + (6 if i % 2 else 0)) for i in range(1, 10)] + [(-26, -4)]; solid(s, q, .2, smooth=False); s.pen([[(-27 + i * 5.7, -60 - (6 if i % 2 else 0)), (-26 + i * 5.5, -4 + (6 if i % 2 else 0))] for i in range(1, 10)], 1.2)
    for i in range(5): z = rect(33, -54 + i * 10, 46, -48 + i * 10); s.paper(z, 0); s.pen(z, .9, closed=True, smooth=False); z = oval(-39, -50 + i * 10, 3, 3); s.paper(z, 0); s.pen(z, 1, closed=True)
def bellows(s): solid(s, [(-14, 0), (-34, -26), (-30, -60), (0, -74), (30, -60), (34, -26), (14, 0)], .55); s.pen([[(-10, -2), (-24, -28), (-20, -56), (0, -66), (20, -56), (24, -28), (10, -2)]], 1.2); solid(s, [(-6, 0), (-3, 20), (3, 20), (6, 0)], .9, smooth=False); s.pen([[(-12, -70), (-16, -96)], [(12, -70), (16, -96)]], 6)
def pipe(s): solid(s, [(-9, 0), (-9, -92), (9, -92), (9, 0)], .45, smooth=False, pool=.9); s.pen([[(-12, -92), (12, -92)], [(-12, -60), (12, -60)], [(-12, -8), (12, -8)]], 3.6); s.paper(rect(-5, -88, -2, -12), 0)
def stick(s): s.pen([(4, 0), (0, -78), (-3, -92), (-14, -96), (-20, -86)], 5); s.pen([(4, 0), (4.4, -6)], 6.5)
def teapot(s): solid(s, [(-28, 0), (-36, -26), (-18, -46), (18, -46), (36, -26), (28, 0)], .12); solid(s, [(34, -28), (52, -48), (58, -44), (38, -12)], .12); s.pen([(-33, -36), (-54, -38), (-52, -12), (-31, -10)], 4); solid(s, [(-18, -45), (0, -56), (18, -45)], .5); s.fill(poly(oval(0, -59, 4.4, 4.4))); [s.wash(oval(x, y, 5, 5), .8) for x, y in ((-14, -24), (2, -18), (16, -28), (0, -34))]
def bucket(s): solid(s, [(-20, 0), (-30, -52), (30, -52), (20, 0)], .4, smooth=False, pool=.9); z = oval(0, -52, 30, 7); s.paper(z); s.wash(z, 1.1); s.pen(z, 1.7, closed=True); s.pen([(-29, -52), (-20, -80), (0, -88), (20, -80), (29, -52)], 2); s.pen([(-26, -30), (0, -26), (26, -30)], 1.2)
def raincoat(s): solid(s, [(-10, -96), (10, -96), (26, -86), (42, -40), (30, -34), (22, -56), (26, 0), (-26, 0), (-22, -56), (-30, -34), (-42, -40), (-26, -86)], .45, smooth=False, pool=.9); s.pen([[(0, -92), (0, -2)], [(-10, -96), (0, -84), (10, -96)], [(-20, -30), (-8, -30), (-8, -14)], [(20, -30), (8, -30), (8, -14)]], 1.4, smooth=False); [s.fill(poly(oval(4, y, 2, 2))) for y in (-76, -56, -36)]; s.pen([(-6, -100), (0, -108), (8, -104)], 2.2)
def pin(s): s.push(0, -14, -.18); solid(s, [(-34, -11), (34, -11), (34, 11), (-34, 11)], .25, smooth=False); s.pen([[(-34, 0), (-54, 0)], [(34, 0), (54, 0)]], 7); s.pen([(-26, 4), (24, 5)], 1); s.pop()
def chess(s):
    for x, h, k in ((-28, 46, 0), (0, 62, 1), (28, 40, 2)): solid(s, [(x - 13, 0), (x - 11, -8), (x - 5, -14), (x - 5, -h + 14), (x + 5, -h + 14), (x + 5, -14), (x + 11, -8), (x + 13, 0)], (.1, 1.1, .1)[k]); z = oval(x, -h + 6, 8.5, 8.5); s.paper(z); s.wash(z, (.1, 1.1, .1)[k]); s.pen(z, 1.5, closed=True)
    s.pen([[(0, -65), (0, -76)], [(-5, -71), (5, -71)]], 2.6)
def bottle(s): solid(s, [(-24, -4), (-26, -56), (-12, -68), (-7, -82), (7, -82), (12, -68), (26, -56), (24, -4), (0, 0)], .75, pool=.8); s.pen([[(-14, -52 + i * 8), (14, -52 + i * 8)] for i in range(6)], 1.2, 2.3); s.pen([(-9, -84), (9, -84)], 6)
def hose(s):
    for r in (36, 28, 20): z = oval(0, -30, r, r * .8); s.pen(z, 5.5, 1.5, closed=True)
    s.pen([(34, -26), (50, -12), (56, -34)], 5.5, 1.5); solid(s, [(52, -34), (60, -34), (62, -52), (50, -52)], .4, smooth=False)
def trumpet(s): s.push(0, -34, -.25); s.pen([(-52, 0), (34, 0)], 4); solid(s, [(26, -3), (48, -20), (54, 0), (48, 20), (26, 3)], .3); s.pen([(-20, 0), (-26, 16), (14, 18), (18, 0)], 3.2); s.pen([[(-8, -2), (-8, -18)], [(2, -2), (2, -18)], [(12, -2), (12, -18)]], 4.5); s.pen([(-52, -5), (-52, 5)], 4); s.pop()
def washboard(s): solid(s, [(-26, 0), (-26, -86), (26, -86), (26, 0)], .5, smooth=False); q = rect(-19, -68, 19, -16); s.paper(q, 0); s.wash(q, .2); s.pen([[(-19, -66 + i * 6), (19, -66 + i * 6)] for i in range(9)], 2); s.pen(q, 1.4, closed=True, smooth=False)
def bell(s): solid(s, [(-34, -6), (-24, -20), (-20, -54), (0, -70), (20, -54), (24, -20), (34, -6)], .5, pool=.9); s.pen([(-37, -5), (37, -5)], 4); s.fill(poly(oval(0, 3, 7, 7))); s.pen(oval(0, -77, 7, 7), 3, closed=True); s.paper(blob([(-13, -50), (-8, -56), (-12, -24), (-17, -22)]), 0)
def boot(s): solid(s, [(-18, -80), (14, -80), (12, -30), (40, -20), (46, -6), (44, 0), (-18, 0), (-16, -30)], 1.1, pool=.9); s.pen([(-20, -80), (16, -80)], 5); s.pen([(-18, -2), (45, -2)], 4)
def broom(s): s.pen([(-16, -104), (8, -36)], 4); q = [(2, -38), (14, -42), (34, -6), (22, 2), (4, 4), (-10, 2)]; solid(s, q, .4); s.pen([[(6 + i * 1.5, -34), (-6 + i * 8, 0)] for i in range(5)], 1.2); s.pen([(1, -30), (18, -36)], 2.6)
def can(s): solid(s, [(-24, 0), (-26, -44), (18, -44), (18, 0)], .5, smooth=False, pool=.8); s.pen([(18, -10), (46, -46)], 6); s.pen([(38, -52), (54, -40)], 6); s.pen([(-20, -44), (-14, -68), (8, -68), (14, -44)], 3.4); s.pen([[(-26, -30), (18, -30)]], 1.2)
def funnel(s): solid(s, [(-38, -76), (38, -76), (8, -34), (5, 0), (-5, 0), (-8, -34)], .35, smooth=False, pool=.9); z = oval(0, -76, 38, 8); s.paper(z); s.wash(z, .9); s.pen(z, 1.7, closed=True); s.pen([(38, -72), (50, -62), (40, -56)], 2.6)
def sewing(s): solid(s, [(-46, 0), (-46, -12), (46, -12), (46, 0)], .5, smooth=False); solid(s, [(20, -12), (20, -46), (-32, -44), (-36, -22), (-46, -22), (-46, -60), (24, -66), (40, -56), (40, -12)], 1.1, smooth=False); z = oval(47, -44, 8, 15); s.paper(z); s.wash(z, .5); s.pen(z, 1.6, closed=True); s.pen([(-41, -22), (-41, -12)], 2); s.pen([(0, -66), (0, -80)], 5)
def metronome(s): solid(s, [(-26, 0), (-12, -76), (12, -76), (26, 0)], .7, smooth=False, pool=.8); q = [(-14, -14), (-6, -66), (6, -66), (14, -14)]; s.paper(poly(q), 0); s.wash(poly(q), .1); s.pen(q, 1.2, closed=True, smooth=False); s.pen([(0, -14), (16, -84)], 2.4); solid(s, [(7, -56), (14, -54), (12, -44), (5, -46)], .9, smooth=False)
def mirror(s): z = oval(0, -52, 28, 40); s.paper(z, 1); s.wash(oval(0, -52, 28, 40), .8); s.pen(z, 2, closed=True); z = oval(0, -52, 21, 33); s.paper(z, 0); s.wash(z, .12, fade=(-20, -80, 20, -20, .3, 2)); s.pen(z, 1.4, closed=True); s.pen([[(-10, -62), (4, -78)], [(-10, -50), (10, -72)]], 1.4, .8); s.pen([(0, -12), (0, 0)], 7)
def rope(s):
    for i, r in enumerate((34, 32, 34)): z = oval(0, -10 - i * 11, r, 10); s.paper(z); s.wash(z, .35); s.pen(z, 1.6, closed=True); s.pen([[(np.cos(a) * r * .82, -10 - i * 11 + np.sin(a) * 8), (np.cos(a + .16) * r, -10 - i * 11 + np.sin(a + .16) * 10)] for a in np.linspace(.2, 3, 11)], 1)
    z = oval(0, -33, 19, 5); s.wash(z, 1.4); s.pen([(30, -26), (50, -20), (54, -2)], 5)
def net(s): s.pen([(-50, -4), (6, -48)], 4.5); s.pen(oval(24, -62, 23, 21), 3, closed=True); q = [(2, -58), (14, -20), (34, -14), (46, -54)]; s.wash(blob(q), .2); s.pen(q, 1.3); s.pen([[(6 + i * 7, -50), (16 + i * 4, -18)] for i in range(6)] + [[(6, -46 + i * 9), (42 - i * 2, -44 + i * 9)] for i in range(4)], .9)
def dumbbell(s):
    s.pen([(-30, -20), (30, -20)], 6)
    for x in (-34, 34): z = oval(x, -20, 15, 20); s.paper(z); s.wash(z, 1.3); s.pen(z, 1.8, closed=True); s.paper(oval(x - 5, -28, 3, 5), 0, .6)
def pillow(s): solid(s, [(-42, -4), (-38, -24), (-44, -46), (0, -42), (44, -46), (38, -24), (42, -4), (0, -8)], .1, pool=.8); [s.wash(s.stroke_path([(x, -42), (x + 1, -8)], 5, taper=0), .45) for x in (-22, 0, 22)]
def pegs(s):
    for i, x in enumerate((-32, -14, 4, 22)): s.push(x, 0, (i - 1.5) * .1); solid(s, [(-5, 0), (-6, -40), (-3, -50), (3, -50), (6, -40), (5, 0), (1.6, -4), (1, -28), (-1, -28), (-1.6, -4)], .25, smooth=False); s.pop()
def candlestick(s): solid(s, [(-24, 0), (-20, -8), (-5, -12), (-5, -36), (-13, -42), (13, -42), (5, -36), (5, -12), (20, -8), (24, 0)], .8); solid(s, [(-6, -42), (-6, -82), (6, -84), (6, -42)], .06, smooth=False); s.pen([(0, -84), (1, -92)], 1.8)
def clothhorn(s): horn(s)
def spoon(s): s.push(0, 0, .3); s.pen([(0, 0), (0, -62)], 5, 1.3); z = oval(0, -78, 13, 18); s.paper(z); s.wash(z, .5); s.pen(z, 1.8, closed=True); s.paper(oval(-4, -82, 3, 7), 0); s.pop()
def pramwheel(s):
    for x, r in ((-26, 24), (28, 24)):
        s.pen(oval(x, -r, r, r), 4, closed=True); s.pen(oval(x, -r, 4, 4), 2, closed=True); s.pen([[(x, -r), (x + np.cos(a) * r, -r + np.sin(a) * r)] for a in np.linspace(0, 6.28, 9)[:-1]], 1)
    s.pen([(-26, -24), (28, -24)], 4)
def tyre(s): z = oval(0, -40, 40, 40); s.paper(z); s.wash(z, 1.4); s.pen(z, 2, closed=True); z = oval(0, -40, 22, 22); s.paper(z, 0); s.wash(z, .3); s.pen(z, 1.8, closed=True); s.paper(poly(oval(0, -40, 31, 31)), 0, .15)
def saw(s): s.push(0, -14, -.2); solid(s, [(-50, -4), (34, -16), (34, 14), (-50, 6)] , .15, smooth=False); s.pen([(-50 + i * 7, 6 + i * .68 + (5 if i % 2 else 0)) for i in range(13)], 1.4, smooth=False); solid(s, [(32, -20), (56, -16), (58, 10), (34, 18)], .8); s.paper(oval(45, -2, 6, 8), 0); s.pop()
def hat(s): solid(s, [(-22, -14), (-20, -62), (0, -68), (20, -62), (22, -14)], 1.2, pool=.8); solid(s, [(-44, -8), (0, -18), (44, -8), (30, 2), (-30, 2)], 1.2); s.wash(rect(-22, -26, 22, -16), .5)
def tray(s): z = oval(0, -18, 48, 14); solid(s, z, .25, pool=.9); s.pen(oval(0, -19, 40, 10), 1.2, closed=True)
def score(s): q = [(-30, 0), (-34, -76), (28, -82), (32, -6)]; solid(s, q, .04, smooth=False); s.pen([[(-28, -66 + i * 16 + j * 2.6), (27, -70 + i * 16 + j * 2.6)] for i in range(4) for j in range(4)], .7, 1); [s.fill(poly(oval(-20 + (i * 17) % 44, -62 + i * 7.3, 3, 2.2, -.3))) for i in range(8)]
def bathtub(s):
    a, b = s.temp(0) + .06, s.temp(1.2)
    for x in (-42, 44): s.body(poly([(x - 6, -13), (x + 6, -13), (x + 9, 0), (x + 1, -2), (x - 9, 0)]), b, b - .1, 4)
    s.body(blob([(-66, -52), (-58, -20), (-40, -9), (0, -8), (44, -9), (62, -22), (70, -58), (0, -51)]), a, b, 17); s.body(stroke([(-60, -52), (-60, -74), (-48, -75), (-47, -66)], 5), s.temp(.3), None); s.body(stroke([(-72, -54), (-20, -50), (30, -52), (74, -62)], 7.4), s.temp(.15), s.temp(.7), 3)
def pan(s): z = oval(-14, -16, 34, 15); s.paper(z); s.wash(z, 1.2, pool=.8); s.pen(z, 2, closed=True); s.pen(oval(-14, -18, 27, 10), 1.2, .6, closed=True); s.pen([(18, -20), (62, -34)], 6)
def drum(s):
    solid(s, [(-34, -8), (-34, -46), (34, -46), (34, -8), (0, 0)], .4, smooth=False, pool=.8); z = oval(0, -47, 34, 10); s.paper(z); s.wash(z, .06); s.pen(z, 2, closed=True); s.pen([(-34, -40), (-22, -4), (-11, -38), (0, 0), (11, -38), (22, -4), (34, -40)], 1.6, smooth=False); s.pen([[(-30, -72), (6, -50)], [(34, -76), (8, -54)]], 4)
def jar(s): solid(s, [(-22, 0), (-24, -48), (-16, -58), (16, -58), (24, -48), (22, 0)], .15); solid(s, [(-18, -58), (-18, -68), (18, -68), (18, -58)], .9, smooth=False); s.wash(blob([(-20, -3), (-21, -34), (0, -37), (21, -34), (20, -3)]), .6); q = rect(-14, -30, 14, -12); s.paper(q, 0); s.pen(q, 1.2, closed=True, smooth=False)
def barrel(s): solid(s, [(-24, 0), (-34, -36), (-24, -72), (24, -72), (34, -36), (24, 0)], .5, pool=.9); s.pen([[(-31, -20), (0, -17), (31, -20)], [(-31, -54), (0, -51), (31, -54)]], 4.5); s.pen([[(-10, -71), (-13, -36), (-10, -1)], [(10, -71), (13, -36), (10, -1)]], 1.2)
def flute(s): s.push(0, -24, -.45); solid(s, [(-54, -5), (54, -5), (54, 5), (-54, 5)], .3, smooth=False); [s.fill(poly(oval(x, 0, 2.6, 2.6))) for x in (-34, -8, 4, 16, 28, 40)]; s.pen([[(-24, -6), (-24, 6)], [(-20, -6), (-20, 6)]], 1.6); s.pop()
def suitcase(s): solid(s, [(-40, 0), (-40, -46), (40, -46), (40, 0)], .55, smooth=False, pool=.9); s.pen([(-12, -46), (-12, -57), (12, -57), (12, -46)], 4, smooth=False); s.pen([[(-26, -46), (-26, 0)], [(26, -46), (26, 0)]], 3.4); box(s, -6, -36, 6, -26, .1)
def scarf(s): solid(s, [(-34, -70), (-14, -78), (10, -60), (4, -40), (18, -20), (12, 0), (-10, 0), (-4, -18), (-16, -40), (-10, -56), (-28, -56)], .3); [s.wash(s.stroke_path(q, 6, taper=0), .8) for q in ([(-14, -40), (4, -42)], [(-6, -20), (17, -20)], [(-14, -78), (-10, -58)])]; s.pen([[(x, 0), (x - 1, 9)] for x in (-8, -3, 2, 7, 11)], 1.6)
def fan(s): s.pen([(0, 0), (0, -30)], 6); s.pen([(-20, 0), (20, 0)], 6); z = oval(0, -60, 32, 32); s.paper(z); s.wash(z, .12); [solid(s, [(0, -60), (np.cos(a - .4) * 22, -60 + np.sin(a - .4) * 22), (np.cos(a + .3) * 26, -60 + np.sin(a + .3) * 26)], .8) for a in (.3, 2.4, 4.5)]; s.pen(z, 3, closed=True); s.pen([[(np.cos(a) * 8, -60 + np.sin(a) * 8), (np.cos(a) * 32, -60 + np.sin(a) * 32)] for a in np.linspace(0, 6.28, 13)[:-1]], .8)
def globe(s): s.pen([(-18, 0), (18, 0)], 5); s.pen([(0, -2), (0, -14)], 4); z = oval(0, -46, 29, 29); solid(s, z, .25); s.wash(blob([(-20, -58), (-6, -66), (2, -52), (-8, -40), (-18, -46)]), .9); s.wash(blob([(6, -40), (20, -48), (22, -34), (10, -24)]), .9); s.pen([(-14, -14), (-34, -34), (-30, -66), (-6, -82)], 3.4)
def key(s): s.pen(oval(0, -66, 17, 17), 6, closed=True); s.pen([(0, -48), (0, -2)], 7); s.pen([[(0, -6), (18, -6)], [(0, -20), (14, -20)]], 6)
def alarm(s): z = oval(0, -34, 28, 28); solid(s, z, .8); z = oval(0, -34, 21, 21); s.paper(z, 0); s.pen(z, 1.4, closed=True); s.pen([[(0, -34), (0, -49)], [(0, -34), (10, -30)]], 2.6); [solid(s, oval(x, -66, 12, 9, a), .6) for x, a in ((-18, -.6), (18, .6))]; s.pen([[(-16, -10), (-24, 0)], [(16, -10), (24, 0)], [(0, -62), (0, -74)]], 4)
def colander(s): solid(s, [(-38, -44), (38, -44), (26, -8), (0, 0), (-26, -8)], .4, pool=.8); [s.fill(poly(oval(x + (4 if j % 2 else 0), -34 + j * 10, 2, 2))) for j in range(3) for x in range(-22 + j * 5, 24 - j * 5, 9)]; s.pen([(-42, -44), (42, -44)], 5)
def skates(s): solid(s, [(-18, -62), (4, -62), (4, -34), (28, -26), (30, -14), (-18, -14)], .15); s.pen([(-16, -14), (-16, -4)], 3); s.pen([(20, -14), (20, -4)], 3); s.pen([(-28, -3), (30, -3), (36, -9)], 4); s.pen([[(-4, -54 + i * 8), (8, -52 + i * 8)] for i in range(3)], 1.6)
def fatbook(s): solid(s, [(-30, 0), (-30, -20), (30, -20), (30, 0)], .8, smooth=False); solid(s, [(-26, -20), (-24, -42), (34, -38), (32, -17)], .4, smooth=False); q = rect(-24, -16, 29, -4); s.paper(q, 0); s.pen([[(-22, y), (28, y)] for y in (-13, -10, -7)], .8)
def kite(s): solid(s, [(0, -92), (30, -58), (0, -18), (-30, -58)], .5, smooth=False); s.pen([[(0, -92), (0, -18)], [(-30, -58), (30, -58)]], 2); s.pen([(0, -18), (-12, -8), (4, -4), (24, 0), (44, -8)], 2); [solid(s, [(x - 7, y - 5), (x + 7, y + 5), (x + 7, y - 5), (x - 7, y + 5)], .8, smooth=False, w=1.4) for x, y in ((0, -5), (30, -3))]
def note(s): solid(s, [(-34, 0), (-36, -44), (34, -48), (36, -4)], .03, smooth=False, w=2); s.pen([(-36, -44), (2, -18), (34, -48)], 1.8, smooth=False); s.wash(oval(1, -20, 6, 6), 1.2)
def cake(s): solid(s, [(-36, -4), (-36, -30), (36, -30), (36, -4), (0, 3)], .55, smooth=False, pool=.7); z = oval(0, -31, 36, 9); s.paper(z); s.wash(z, .06); s.pen(z, 1.8, closed=True); s.pen([(-36, -30), (-28, -17), (-20, -26), (-10, -14), (0, -22), (11, -14), (20, -25), (28, -17), (36, -30)], 2); [solid(s, oval(x, -40, 5, 5), .9) for x in (-18, 0, 18)]; s.pen([(-46, 2), (46, 2)], 4)
def fish(s): solid(s, [(-44, -20), (-20, -36), (14, -32), (30, -20), (50, -34), (48, -4), (30, -16), (12, -4), (-20, -4)], .4, pool=.9); z = oval(-28, -23, 3.6, 3.6); s.paper(z, 0); s.fill(poly(oval(-28, -23, 1.8, 1.8))); s.pen([[(-14, -30), (-18, -20), (-14, -9)]] + [[(-4 + i * 9, -26), (-1 + i * 9, -20), (-4 + i * 9, -13)] for i in range(4)], 1.3)
def bone(s): s.pen([(-26, -16), (26, -16)], 11, .35); [solid(s, oval(x, y, 9, 8), .08) for x in (-30, 30) for y in (-23, -9)]; q = [(-28, -21), (28, -21), (28, -11), (-28, -11)]; s.paper(poly(q), 0); s.wash(poly(q), .08); s.pen([[(-24, -22), (24, -22)], [(-24, -10), (24, -10)]], 1.6)
THINGS = dict(umbrella=umbrella, kettle=kettle, wheel=wheel, horn=horn, accordion=accordion, bellows=bellows, pipe=pipe, stick=stick, teapot=teapot, bucket=bucket, raincoat=raincoat, pin=pin, chess=chess, bottle=bottle, hose=hose, trumpet=trumpet,
    washboard=washboard, bell=bell, boot=boot, broom=broom, can=can, funnel=funnel, sewing=sewing, metronome=metronome, mirror=mirror, rope=rope, net=net, dumbbell=dumbbell, pillow=pillow, pegs=pegs, candlestick=candlestick, spoon=spoon, pram=pramwheel, tyre=tyre, saw=saw, hat=hat, tray=tray, score=score, pan=pan, drum=drum, jar=jar, barrel=barrel, flute=flute, suitcase=suitcase, scarf=scarf, fan=fan, globe=globe, key=key, alarm=alarm, colander=colander, skates=skates, book=fatbook, note=note, kite=kite, cake=cake, fish=fish, bone=bone, bathtub=bathtub)
