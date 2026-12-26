"""The room round the bottles: desk.py <assets folder> writes wall.jpg, leaf.png, desk.png with desk.txt, jars.png, title.png."""
import math
import re
import subprocess
import sys
import numpy as np
import skia
from PIL import Image
from scipy import ndimage as nd
import motifs as m
import pictures

OUT = sys.argv[1]
rng = np.random.default_rng(4)
FACE = skia.Typeface.MakeFromFile('art/fonts/ranchers.ttf')


def cloud(h, w, s, seed=0):
    r = np.random.default_rng(seed)
    sy, sx = (s, s) if np.isscalar(s) else s
    a = nd.gaussian_filter(r.random((h, w)), (sy, sx), mode='wrap')
    return (a - a.min()) / (a.max() - a.min())


def save(a, f, **k):
    Image.fromarray(np.clip(a, 0, 255).astype(np.uint8)).save(OUT + '/' + f, **k)


# ---- The wall: rough plaster in grey, lit from the upper left; the game gives it its colour. ----
def wall():
    h, w = 1170, 540
    rough = cloud(h, w, 1.2, 1) * .5 + cloud(h, w, 4, 2) * .8 + cloud(h, w, 18, 3) * 1.4
    gx, gy = (np.roll(rough, -1, 1) - np.roll(rough, 1, 1)) / 2, (np.roll(rough, -1, 0) - np.roll(rough, 1, 0)) / 2
    y, x = np.mgrid[0:h, 0:w]
    lit = 188 + 340 * (-gx - gy) + 26 * (cloud(h, w, 60, 5) - .5) + 8 * np.cos(2 * math.pi * (x / w - .2))
    save(np.dstack([lit * 1.0, lit * .985, lit * .955]), 'wall.jpg', quality=84)


# ---- Shadows of palm leaves. ----
def leaf():
    s = skia.Surface(256, 512)
    c = s.getCanvas()
    c.clear(0xffffffff)
    p = skia.Paint(Color=0xff000000, AntiAlias=True)
    for ox, oy, turn, k in ((250, -20, 128, 1.25), (-10, 120, 28, 1.0), (268, 330, 160, 1.1), (30, 520, -52, .9)):
      for wx, wy in ((0, 0), (0, 512), (0, -512), (256, 0), (-256, 0)):
        c.save()
        c.translate(ox + wx, oy + wy)
        c.rotate(turn)
        c.scale(k, k)
        c.drawPath(m.svg('M 0 -2 Q 90 -14 190 22 Q 90 -8 0 2 Z'), p)
        for i in range(17):
            t = .1 + i * .054
            px, py = 190 * t, -24 * t * (1 - t) * 2 + 22 * t * t
            for sgn in (-1, 1):
                c.save()
                c.translate(px, py)
                c.rotate(sgn * (62 - 30 * t) + 6)
                l = 82 * math.sin(math.pi * min(1, .25 + t * .8))
                c.drawPath(m.svg('M 0 0 Q %f -7 %f 0 Q %f 6 0 0 Z' % (l * .4, l, l * .4)), p)
                c.restore()
        c.restore()
    a = s.makeImageSnapshot().toarray()[:, :, 0].astype(float)
    a = nd.gaussian_filter(a, 3.2, mode='wrap')
    save(np.dstack([a] * 3), 'leaf.png', optimize=True)


# ---- Cork and wood. ----
def cork(h, w, seed=1):
    a, b, c = cloud(h, w, 1.6, seed), cloud(h, w, 5, seed + 1), cloud(h, w, 1.0, seed + 2)
    base = np.array([205, 152, 98.0]) + (a[..., None] - .5) * np.array([70, 62, 48]) + (b[..., None] - .5) * np.array([44, 40, 34])
    pit = np.clip((cloud(h, w, 2.0, seed + 5) - .66) * 9, 0, 1)[..., None]
    base = base * (1 - pit * .55)
    fleck = np.clip((c - .80) * 12, 0, 1)[..., None]
    return base + fleck * 24


def wood(h, w, seed=1, tone=(150, 94, 54)):
    y, x = np.mgrid[0:h, 0:w]
    warp = cloud(h, w, (14, 90), seed) * 3.2
    g = np.sin((y / h * 9 + warp * 4) * 2 * math.pi) * .5 + .5
    fine = cloud(h, w, (.6, 26), seed + 3)
    k = .78 + .20 * g + .34 * (fine - .5)
    return np.dstack([k * t for t in tone])


S = 2048
sheet = np.zeros((S, S, 4), float)
names, cur = [], [4, 4, 0]


def put(name, rgba):
    h, w = rgba.shape[:2]
    if cur[0] + w + 4 > S:
        cur[0], cur[1], cur[2] = 4, cur[1] + cur[2] + 6, 0
    x, y = cur[0], cur[1]
    assert y + h < S, name
    sheet[y:y + h, x:x + w] = rgba
    names.append((name, x, y, w, h))
    cur[0] += w + 6
    cur[2] = max(cur[2], h)


def draw(w, h, f, k=1):
    s = skia.Surface(int(w * k), int(h * k))
    c = s.getCanvas()
    c.clear(0)
    c.scale(k, k)
    c.translate(w / 2, h / 2)
    f(m.Pen(c))
    return s.makeImageSnapshot().toarray(colorType=skia.kRGBA_8888_ColorType).astype(float)


def disc(d=190, seed=1):
    """A slice of cork."""
    y, x = np.mgrid[0:d, 0:d] - (d - 1) / 2
    r = np.hypot(x, y) + (cloud(d, d, 7, seed + 9) - .5) * 3
    R = d / 2 - 8
    c = cork(d, d, seed)
    lit = np.clip((-x * .55 - y * .85) / R, -1, 1)
    bev = np.clip((r - (R - 9)) / 9, 0, 1)
    c = c * (1 + bev * lit * .55)[..., None] * (1.04 + .05 * lit)[..., None]
    c = c * (1 - .28 * np.exp(-((r - (R - 12)) / 2.0) ** 2))[..., None]
    a = np.clip(R - r + .5, 0, 1)
    sh = nd.gaussian_filter((np.hypot(x - 2, y - 5) < R - 1).astype(float), 3.2) * .5
    al = a + sh * (1 - a)
    return np.dstack([c * (a / np.maximum(al, 1e-4))[..., None], al * 255])


BURN = '#4a2412'


def icon(name, f, d=120):
    a = draw(d, d, f)[:, :, 3] / 255
    # Burnt in: dark, with a scorched halo and an uneven edge.
    n = cloud(d, d, 1.4, len(name))
    core = np.clip((nd.gaussian_filter(a, .9) - .38 - (n - .5) * .25) * 5, 0, 1)
    halo = nd.gaussian_filter(a, 4) * .42
    al = np.maximum(core * .93, halo)
    c = np.where(core[..., None] > .5, np.array([62, 28, 14.]) + (n[..., None] - .5) * 34, np.array([112, 58, 24.]))
    put(name, np.dstack([c, al * 255]))


def icons():
    B = '#000000'
    icon('back', lambda p: (p.line([(12, -30), (-22, 0), (12, 30)], B, 15), p.line([(-18, 0), (32, 0)], B, 15)))

    def undo(p):
        p.path('M -24 -8 C -4 -38 38 -22 32 12 C 28 32 8 38 -8 32', B, 13)
        p.path('M -42 -20 L -8 -12 L -34 16 Z', B)
    icon('undo', undo)

    def again(p):
        a = skia.Path()
        a.addArc(skia.Rect.MakeLTRB(-30, -30, 30, 30), -50, 285)
        p.c.drawPath(a, p.paint(B, 13))
        p.path('M 4 -44 L 36 -34 L 14 -8 Z', B)
    icon('again', again)

    def turn(p):
        for k in range(2):
            with p.at(0, 0, 1, 180 * k):
                a = skia.Path()
                a.addArc(skia.Rect.MakeLTRB(-38, -38, 38, 38), 195, 118)
                p.c.drawPath(a, p.paint(B, 10))
                p.path('M 18 -46 L 45 -20 L 12 -14 Z', B)
        p.path('M -7 -24 L 7 -24 L 7 -14 Q 17 -8 17 2 L 17 20 L -17 20 L -17 2 Q -17 -8 -7 -14 Z', B)
    icon('turn', turn)
    icon('play', lambda p: p.path('M -22 -36 Q -24 -40 -18 -38 L 34 -4 Q 40 0 34 4 L -18 38 Q -24 40 -22 36 Z', B))

    def shelf(p):
        for y in (-6, 36):
            p.line([(-40, y), (40, y)], B, 8)
        for x, y in ((-26, -10), (0, -10), (26, -10), (-14, 32), (14, 32)):
            p.path('M %f %f L %f %f L %f %f Q %f %f %f %f L %f %f Q %f %f %f %f Z' % (x - 9, y, x + 9, y, x + 9, y - 14, x + 8, y - 19, x + 4, y - 21, x + 4, y - 29, x, y - 31, x - 4, y - 29), B)
            p.poly([(x - 9, y), (x - 9, y - 14), (x - 4, y - 21), (x - 4, y - 28), (x + 4, y - 28), (x + 4, y - 20)], B)
    icon('shelf', shelf)

    def speaker(p, on):
        p.path('M -40 -13 L -22 -13 L 0 -32 L 0 32 L -22 13 L -40 13 Z', B)
        if on:
            for r in (18, 33):
                a = skia.Path()
                a.addArc(skia.Rect.MakeLTRB(-r + 4, -r, r + 4, r), -48, 96)
                p.c.drawPath(a, p.paint(B, 8))
        else:
            p.line([(14, -14), (40, 14)], B, 9)
            p.line([(40, -14), (14, 14)], B, 9)
    icon('sound1', lambda p: speaker(p, True))
    icon('sound0', lambda p: speaker(p, False))

    def note(p, on):
        p.line([(-18, 24), (-18, -28), (24, -36), (24, 16)], B, 9)
        p.oval(-27, 25, 12, 9, B)
        p.oval(15, 17, 12, 9, B)
        if not on:
            p.c.drawLine(-40, -40, 40, 40, skia.Paint(Color=0, StrokeWidth=22, Style=skia.Paint.kStroke_Style, BlendMode=skia.BlendMode.kClear))
            p.line([(-36, -36), (36, 36)], B, 9)
    icon('music1', lambda p: note(p, True))
    icon('music0', lambda p: note(p, False))

    def finger(p):
        p.path('M -10 40 L -10 -28 Q -10 -40 0 -40 Q 10 -40 10 -28 L 10 0 Q 30 -2 34 12 Q 36 28 28 42 Z', B)
        p.path('M -12 38 Q -34 20 -34 8 Q -28 0 -12 14 Z', B)
    icon('tool0', finger)
    icon('tool1', lambda p: (p.path('M -34 42 Q -14 14 2 -4 Q 16 -20 22 -42', B, 9), p.path('M -4 4 Q 14 6 30 -2', B, 7), p.path('M 22 -4 Q 30 -22 48 -18 Q 44 0 22 -4 Z', B), p.path('M -12 14 Q -26 6 -30 -10', B, 6)))

    def brush(p):
        p.line([(34, -38), (4, -4)], B, 11)
        p.path('M -4 -14 L 14 4 L 0 16 L -16 0 Z', B)
        for k in range(5):
            p.line([(-14 + k * 4, 2 + k * 4), (-40 + k * 7, 22 + k * 5)], B, 5)
    icon('tool2', brush)
    icon('tool3', lambda p: (p.line([(36, -38), (4, 0)], B, 9), p.path('M 10 -8 Q 22 18 -4 34 Q -30 46 -38 34 Q -42 16 -24 -4 Q -6 -20 10 -8 Z', B)))

    def sponge(p):
        p.path('M -36 -16 Q -40 -28 -26 -28 L 26 -28 Q 40 -28 36 -14 Q 32 0 38 14 Q 42 28 26 28 L -26 28 Q -40 28 -36 14 Q -32 0 -36 -16 Z', B)
        for x, y, q in ((-20, -10, 6), (2, -14, 4), (18, -4, 7), (-6, 8, 7), (-24, 14, 4), (22, 16, 4)):
            p.c.drawCircle(x, y, q, skia.Paint(BlendMode=skia.BlendMode.kClear, AntiAlias=True))
    icon('tool4', sponge)

    def lamp(p):
        p.oval(0, -10, 24, 25, B)
        p.poly([(-13, 8), (13, 8), (11, 22), (-11, 22)], B)
        p.line([(-10, 30), (10, 30)], B, 7)
        for k in range(-2, 3):
            q = math.radians(k * 38 - 90)
            p.line([(34 * math.cos(q), -10 + 34 * math.sin(q)), (45 * math.cos(q), -10 + 45 * math.sin(q))], B, 7)
    icon('lamp', lamp)
    icon('lock', lambda p: (p.path('M -26 -4 L 26 -4 L 26 34 L -26 34 Z', B), p.path('M -16 -4 L -16 -18 Q -16 -36 0 -36 Q 16 -36 16 -18 L 16 -4', B, 9)))
    icon('jar', lambda p: (p.path('M -13 -40 L 13 -40 L 13 -26 Q 30 -18 30 -2 L 30 40 L -30 40 L -30 -2 Q -30 -18 -13 -26 Z', B, 8), p.path('M -26 8 Q -10 -4 4 8 Q 16 16 26 6 L 26 38 L -26 38 Z', B)))


def flat(name, w, h, f):
    put(name, draw(w, h, f))


def ideas():
    """What is new on each shelf, as a small sand picture."""
    O, R, Y, BL, G, K, W = '#d8702c', '#e0244e', '#f6c414', '#1ea0ee', '#5aa83a', '#3a2028', '#f6e6c4'

    def drop(p, x, y, k, h):
        with p.at(x, y, k):
            p.path('M 0 -50 C 14 -20 34 0 34 20 C 34 40 18 50 0 50 C -18 50 -34 40 -34 20 C -34 0 -14 -20 0 -50 Z', h)
            p.path('M -18 14 C -20 28 -8 38 4 38 C -6 30 -10 22 -8 10 Z', W)

    def bloom(p, x, y, k, a, b):
        with p.at(x, y, k):
            for i in range(8):
                with p.at(0, 0, 1, 45 * i):
                    p.path('M 0 -8 Q -18 -30 0 -48 Q 18 -30 0 -8 Z', a)
            p.oval(0, 0, 14, 14, b)
    flat('idea0', 130, 130, lambda p: drop(p, 0, 0, 1.05, BL))
    flat('idea1', 130, 130, lambda p: (p.path('M -58 44 Q -20 30 0 -20 Q 20 30 58 44 Z', '#f0d388'), p.line([(0, -52), (0, -20)], '#e9c878', 9), [p.oval(x, y, 4, 4, '#c8923e') for x, y in ((-20, 34), (4, 10), (18, 34), (-4, 34), (34, 40))]))
    flat('idea2', 130, 130, lambda p: (bloom(p, -30, 14, .72, '#f2536b', Y), bloom(p, 30, -14, .72, '#ffc02e', '#7a3418')))
    flat('idea3', 130, 130, lambda p: (p.oval(0, 0, 48, 48, '#5a5862'), p.path('M -44 -14 Q -10 -4 6 -22 Q 20 -36 40 -26', W, 5), p.path('M -30 34 Q -8 10 10 22 Q 30 34 44 14', W, 5)))
    flat('idea4', 130, 130, lambda p: (p.poly([(-40, -22), (4, -48), (46, -24), (42, 28), (0, 50), (-44, 26)], '#a9dcee'), p.poly([(-40, -22), (4, -48), (46, -24), (2, 0)], '#e6f8fd'), p.poly([(2, 0), (46, -24), (42, 28), (0, 50)], '#78bfd8')))

    def fox(p):
        with p.at(0, 78, 1.0):
            p.path('M -48 -84 L -54 -128 L -22 -106 L 22 -106 L 54 -128 L 48 -84 Q 28 -50 0 -40 Q -28 -50 -48 -84 Z', O)
            p.path('M -46 -80 Q -20 -78 0 -56 Q 20 -78 46 -80 Q 28 -50 0 -40 Q -28 -50 -46 -80 Z', W)
            p.path('M -34 -88 Q -24 -78 -14 -86', K, 5)
            p.path('M 34 -88 Q 24 -78 14 -86', K, 5)
            p.oval(0, -48, 8, 6, K)
    flat('idea5', 130, 130, fox)
    flat('idea6', 130, 130, lambda p: (drop(p, -26, -4, .82, R), drop(p, 26, 4, .82, Y)))

    def coal(p):
        p.path('M -52 30 Q -40 4 -18 12 Q 0 -6 20 10 Q 44 4 52 30 Q 40 50 0 48 Q -40 50 -52 30 Z', '#4a1612')
        p.path('M -40 30 Q -20 18 -10 30 Q 8 16 18 30 Q 32 22 42 32', '#ff8a24', 7)
        for x in (-24, 2, 28):
            p.path('M %f -4 Q %f -20 %f -32 Q %f -44 %f -56' % (x, x - 12, x, x + 12, x), W, 7)
    flat('idea7', 130, 130, coal)
    flat('idea8', 130, 130, lambda p: (p.oval(0, -10, 34, 34, '#d09a5e'), p.oval(-10, -18, 5, 4, '#7a4a26'), p.oval(12, -4, 6, 4, '#7a4a26'), p.oval(-2, -28, 4, 3, '#7a4a26'), p.path('M -58 14 Q -44 2 -29 14 Q -14 26 0 14 Q 14 2 29 14 Q 44 26 58 14 L 58 46 L -58 46 Z', BL), p.path('M -58 14 Q -44 2 -29 14 Q -14 26 0 14 Q 14 2 29 14 Q 44 26 58 14', W, 5)))

    def hour(p):
        p.path('M -32 -50 L 32 -50 Q 34 -20 7 0 Q 34 20 32 50 L -32 50 Q -34 20 -7 0 Q -34 -20 -32 -50 Z', W)
        p.path('M -25 -30 L 25 -30 Q 22 -14 0 0 Q -22 -14 -25 -30 Z', BL)
        p.path('M -27 46 L 27 46 Q 22 30 0 26 Q -22 30 -27 46 Z', BL)
        p.line([(-38, -52), (38, -52)], '#a05a2c', 8)
        p.line([(-38, 52), (38, 52)], '#a05a2c', 8)
    flat('idea9', 130, 130, hour)

    def moss(p):
        for i, (x, y, r) in enumerate(((-38, 26, 20), (-14, 14, 25), (16, 16, 25), (40, 28, 19), (0, 34, 26), (-26, 38, 18), (28, 40, 18))):
            p.oval(x, y, r, r, G if i % 2 else '#7cc04a')
        for x, y in ((-30, 22), (6, 10), (32, 26), (-4, 36)):
            p.oval(x, y, 5, 5, W)
        drop(p, 0, -36, .42, BL)
    flat('idea10', 130, 130, moss)

    def gate(p):
        for y in (30, 48):
            p.line([(-54, y), (54, y)], '#8a4f28', 9)
        for x in (-40, -14, 14, 40):
            p.line([(x - 7, 54), (x + 7, 24)], '#d89a54', 7)
        bloom(p, 0, -14, .92, '#f2536b', Y)
    flat('idea11', 130, 130, gate)
    flat('idea12', 130, 130, lambda p: (drop(p, -28, -10, .72, '#2fb04c'), drop(p, 28, 8, .72, '#8a3ed6')))

    def molten(p):
        p.path('M -54 -6 Q -30 -34 0 -18 Q 30 -34 54 -6 L 54 44 Q 0 58 -54 44 Z', '#e8481a')
        p.path('M -46 2 Q -20 -14 0 2 Q 24 18 46 0', '#ffc83e', 9)
        p.path('M -44 28 Q -16 14 8 28 Q 26 38 44 26', '#ff8a24', 7)
        p.poly([(4, -58), (34, -34), (22, -8), (-6, -16)], '#2f7f6c')
        p.poly([(4, -58), (34, -34), (10, -34)], '#a8dcc8')
    flat('idea13', 130, 130, molten)

    def climb(p):
        for x, y, r in ((0, -34, 20), (-22, -22, 16), (22, -20, 16), (0, -16, 18)):
            p.oval(x, y, r, r * .9, W)
        for x in (-24, 0, 24):
            p.path('M %d 50 Q %d 34 %d 22 Q %d 10 %d 0' % (x, x - 12, x, x + 12, x), W, 8)
        p.poly([(-12, -30), (0, -46), (12, -30)], BL)
        p.line([(0, -34), (0, -12)], BL, 8)
    flat('idea14', 130, 130, climb)

    def chain(p):
        bloom(p, -32, -26, .58, '#ffc02e', '#7a3418')
        p.path('M -6 -26 Q 34 -28 32 2', K, 7)
        p.poly([(18, -4), (46, -4), (32, 16)], K)
        bloom(p, 30, 36, .52, '#f2536b', Y)
    flat('idea15', 130, 130, chain)

    def floors(p):
        for y, x0, x1 in ((-22, -52, 20), (22, -20, 52)):
            p.line([(x0, y), (x1, y)], '#5a5862', 12)
        drop(p, -22, -46, .34, BL)
        p.path('M 36 -24 L 36 -4', BL, 9)
        bloom(p, 22, 0, .40, '#f2536b', Y)
        p.path('M -36 24 L -36 44', BL, 9)
        bloom(p, -8, 44, .34, '#ffc02e', '#7a3418')
    flat('idea16', 130, 130, floors)

    def every(p):
        for k, h in enumerate((BL, G, Y, '#ff8a24', R, '#8a3ed6')):
            with p.at(0, 0, 1, 60 * k):
                p.path('M 0 -10 Q -24 -34 0 -58 Q 24 -34 0 -10 Z', h)
        p.oval(0, 0, 13, 13, W)
    flat('idea17', 130, 130, every)


def hand():
    def f(p):
        shape = 'M -14 70 Q -44 50 -46 14 Q -46 0 -34 2 Q -26 4 -22 20 L -22 -62 Q -22 -78 -8 -78 Q 6 -78 6 -62 L 6 -16 Q 20 -24 28 -10 Q 42 -16 48 -2 Q 60 -4 60 14 Q 60 50 42 72 Z'
        p.path(shape, '#3a1e26', 14)
        p.path(shape, '#f6dcb4')
        p.path('M -22 20 Q -20 30 -12 36', '#b8704a', 5)
        for x, y in ((6, -14), (28, -8), (48, 2)):
            p.line([(x, y), (x + 1, y + 24)], '#b8704a', 5)
        p.path('M -14 -66 Q -8 -72 -1 -66', '#b8704a', 4)
    flat('hand', 170, 190, f)


def text(name, s, size, ink, w=None):
    f = skia.Font(FACE, size)
    b = skia.Rect()
    f.measureText(s, bounds=b)
    ww, hh = int(b.width()) + 12, int(size * 1.25)
    surf = skia.Surface(ww, hh)
    c = surf.getCanvas()
    c.clear(0)
    c.drawString(s, 6 - b.left(), size * .92, f, skia.Paint(Color=m.col(ink), AntiAlias=True))
    put(name, surf.makeImageSnapshot().toarray(colorType=skia.kRGBA_8888_ColorType).astype(float))


WORDS = ['Rub the sand', 'Loose sand pours', 'Share the water', 'Stones roll', 'Rub to melt', 'Keep foxes dry', 'Match the colors', 'Hot coals make steam', 'Corks float', 'Turn it over',
         'Moss drinks first', 'Flowers open gates', 'Blue and yellow?', 'Glass melts and sets', 'Steam climbs']


def label():
    h, w = 150, 640
    y, x = np.mgrid[0:h, 0:w]
    n = cloud(h, w, 1.1, 7) * .5 + cloud(h, w, 14, 8) * .5
    c = np.array([246, 230, 192.]) * (.93 + .12 * n)[..., None]
    e = np.minimum(np.minimum(x, w - 1 - x), np.minimum(y, h - 1 - y)) + (cloud(h, w, 3, 9) - .5) * 5
    ring = (np.abs(e - 13) < 1.8) | (np.abs(e - 19) < .9)
    c[ring] = c[ring] * .35 + np.array([170, 74, 34.]) * .65
    c *= (1 - .16 * np.exp(-e / 5))[..., None]
    a = np.clip(e - 1, 0, 1)
    put('label', np.dstack([c, a * 255]))


def stopper():
    """The cork that closes a finished bottle, seen from the side, 10 points to a cell."""
    h, w = 260, 520
    y, x = np.mgrid[0:h, 0:w]
    half = 236 - y * .10
    u = (x - w / 2) / half
    c = cork(h, w, 21) * (1.10 - .16 * u - .55 * np.abs(u) ** 3)[..., None]
    top = np.exp(-((y - 8) / 7.) ** 2)
    c = c * (1 + .20 * top)[..., None]
    a = np.clip((1 - np.abs(u)) * half, 0, 1) * np.clip(y - 2, 0, 1) * np.clip(h - 3 - y, 0, 1)
    put('stopper', np.dstack([c, a * 255]))


def plank():
    h, w = 150, 1080
    c = wood(h, w, 3)
    y = np.arange(h)[:, None, None]
    lip = np.where(y < 46, 1.16 - y / 46 * .10, .74 - (y - 46) / 104 * .20)
    c = c * lip
    c[44:48] *= 1.25
    c[48:53] *= .8
    a = np.full((h, w), 255.)
    put('plank', np.dstack([c, a]))


def tube():
    """The glass that measures what was dug: 900 x 64, a hole in the middle."""
    w, h = 960, 76
    y, x = np.mgrid[0:h, 0:w].astype(float)
    r = h / 2 - 5
    cx = np.clip(x, h / 2, w - h / 2)
    d = np.hypot(x - cx, y - h / 2 + .5)
    v = (y - h / 2) / r
    edge = np.exp(-((d - r + 2) / 2.0) ** 2)
    shine = np.exp(-((v + .52) / .13) ** 2) * (d < r - 6)
    a = np.clip(edge * .85 + shine * .62 + .05 * (d < r), 0, 1) * np.clip(r + 2 - d, 0, 1)
    c = np.ones((h, w, 3)) * np.array([236, 246, 240.])
    c[(edge > .5) & (v > .2)] = np.array([120, 142, 138.])
    put('tube', np.dstack([c, a * 255]))
    back = np.ones((h, w, 3)) * np.array([250, 240, 214.]) * (1 - .24 * np.clip(-v, 0, 1) ** 2)[..., None]
    put('tubeback', np.dstack([back, (np.clip(r - 1 - d, 0, 1) * 235)]))


def soft(name, d, f):
    y, x = np.mgrid[0:d, 0:d] - (d - 1) / 2
    put(name, np.dstack([np.full((d, d, 3), 255.), np.clip(f(np.hypot(x, y) / (d / 2)), 0, 1) * 255]))


def rays():
    d = 420
    y, x = np.mgrid[0:d, 0:d] - (d - 1) / 2
    r, t = np.hypot(x, y) / (d / 2), np.arctan2(y, x)
    a = (np.cos(t * 12) > 0) * np.clip(1 - r, 0, 1) * .9
    put('rays', np.dstack([np.full((d, d, 3), 255.), nd.gaussian_filter(a, 1) * 255]))


# ---- The bottles as they stand on the shelf. ----
JW, JH = 200, 378


def outline(kind, java={}):
    if not java:
        t = subprocess.run(['./run.sh', 'Outline'], capture_output=True, text=True, check=True).stdout
        for i, l in enumerate(t.strip().split('\n')):
            java[i] = [float(v) for v in l.split()]
    return np.array(java[kind])


def jar_mask(kind):
    h = outline(kind)
    y, x = np.mgrid[0:JH, 0:JW]
    gy = np.clip(y / JH * 272, 6, 267)
    hw = np.interp(gy, np.arange(272), h)
    gx = np.abs((x + .5) / JW * 144 - 72) / 72 * 72
    sl = np.gradient(h[np.clip(np.arange(272), 7, 266)])
    d = (hw - gx) / np.sqrt(1 + np.interp(gy, np.arange(272), sl) ** 2)
    inside = (y / JH * 272 > 5) & (y / JH * 272 < 268)
    return np.where(inside, d, -9), (((x + .5) / JW * 144 - 72) / np.maximum(hw, 1)), y / JH * 272


def jars():
    lv = re.split(r'(?m)^(?=bottle )', open(OUT + '/bottles.txt').read())[1:]
    a = np.zeros((9 * JH, 12 * JW, 4), np.uint8)
    for n, t in enumerate(lv):
        kind, top = [int(v) for v in t.split()[1:3]]
        d, u, gy = jar_mask(kind)
        im = np.asarray(Image.fromarray(pictures.scene(n)).resize((JW, JH), Image.LANCZOS)).astype(float)
        a[n // 12 * JH:(n // 12 + 1) * JH, n % 12 * JW:(n % 12 + 1) * JW] = np.dstack([im, 255. * ((d > 0) & (gy >= top))]).astype(np.uint8)
    Image.fromarray(a).quantize(255, method=Image.Quantize.FASTOCTREE, dither=Image.Dither.NONE).save(OUT + '/jars.png')
    a = np.zeros((JH, 11 * JW, 4), np.uint8)
    for k in range(11):
        d, u, gy = jar_mask(k)
        al = np.where(d > 0, .10 + .20 * np.abs(u) ** 4, 0)
        c = np.ones((JH, JW, 3)) * np.array([236, 246, 238.])
        for lo, hi, s in ((-.86, -.74, .62), (-.70, -.66, .34), (.84, .90, .34)):
            al = np.where((u > lo) & (u < hi) & (d > 3), np.maximum(al, s), al)
        rim = np.exp(-((d - .2) / 1.0) ** 2)
        al = np.maximum(al, rim * .85)
        dark = np.exp(-((d + 1.1) / .9) ** 2)
        c = np.where((dark > rim)[..., None], np.array([70, 92, 90.]), c)
        al = np.maximum(al, dark * .6)
        shade = np.clip(1 - d / 9, 0, 1) ** 2 * (d > 1) * .30
        c = np.where((shade > al)[..., None], np.array([30, 24, 30.]), c)
        al = np.maximum(al, shade)
        a[:, k * JW:(k + 1) * JW] = np.dstack([c, al * 255]).astype(np.uint8)
    Image.fromarray(a).save(OUT + '/glass.png')


def title():
    """The first picture: the name, poured in sand."""
    import random
    r = random.Random(3)
    s = skia.Surface(576, 1088)
    p = m.Pen(s.getCanvas())
    p.c.clear(m.col('#c4512b'))
    bands = ['#c4512b', '#dc7434', '#e8963f', '#efb457', '#e8963f', '#c9652f']
    for i, h in enumerate(bands):
        pictures.band(p, pictures.wave(150 + i * 140, 16, 1.5, i * 1.3), h)
    pictures.row(p, 1000, 0, '#1f7a78', '#f3dca4', r, 18)
    f1, f2, f3 = skia.Font(FACE, 330), skia.Font(FACE, 118), skia.Font(FACE, 236)
    for f in (f1, f2, f3):
        f.setEdging(skia.Font.Edging.kAlias)

    def word(t, f, x, y, ink):
        b = skia.Rect()
        f.measureText(t, bounds=b)
        px = x - b.width() / 2 - b.left()
        for w, h in ((34, '#3a1e26'), (18, '#f3dca4')):
            q = skia.Paint(Color=m.col(h), Style=skia.Paint.kStroke_Style, StrokeWidth=w, StrokeJoin=skia.Paint.kRound_Join)
            p.c.drawString(t, px, y, f, q)
        p.c.drawString(t, px, y, f, skia.Paint(Color=m.col(ink)))
    word('Dig', f1, 288, 600, '#c02c3a')
    word('Style', f3, 288, 880, '#1f7a78')
    word('in', f2, 176, 694, '#7a2a58')
    for i, h in enumerate(['#8c3420', '#d9863c', '#b04a26', '#e6a24a']):
        pictures.band(p, pictures.wave(935 + i * 44, 12 - i * 2, 1.2, i * 2.1), h)
    im = s.makeImageSnapshot().toarray(colorType=skia.kRGB_888x_ColorType)[:, :, :3]
    Image.fromarray(np.ascontiguousarray(im)).quantize(32, dither=Image.Dither.NONE).save(OUT + '/title.png')


if __name__ == '__main__':
    wall()
    leaf()
    title()
    jars()
    put('disc', disc())
    put('disc2', disc(300, 31))
    icons()
    ideas()
    hand()
    label()
    text('of', '/324', 60, '#d8b890')
    for i in range(10):
        text('d%d' % i, str(i), 96, '#ffeccb')
    for i, w in enumerate(WORDS):
        text('word%d' % i, w, 84, '#5a2614')
    stopper()
    plank()
    tube()
    soft('glow', 128, lambda r: np.exp(-r * r * 4) - .02)
    soft('dot', 32, lambda r: (1 - r) * 8)
    soft('shade', 128, lambda r: (np.exp(-r * r * 3) - .05))
    rays()
    a = sheet[..., 3] > 8
    idx = nd.distance_transform_edt(~a, return_distances=False, return_indices=True)
    rgb = sheet[..., :3][idx[0], idx[1]]
    used = cur[1] + cur[2] + 4
    print('used', used)
    size = 1024 if used <= 1024 else 2048
    Image.fromarray(np.clip(np.dstack([rgb, sheet[..., 3]]), 0, 255).astype(np.uint8)[:size]).save(OUT + '/desk.png', optimize=True)
    open(OUT + '/desk.txt', 'w').write('\n'.join('%s %d %d %d %d' % n for n in names) + '\n')
    v = Image.new('RGB', (2048, size), (90, 130, 120))
    q = Image.open(OUT + '/desk.png')
    v.paste(q, (0, 0), q)
    v.save('/tmp/desk.png')
