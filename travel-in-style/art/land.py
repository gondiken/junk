"""The country the bus drives through. Every region has a sky, two bands that slide by behind the bus and repeat, the ground with the
road, and one set: the place where the bus stops. Units are screen points at a width of 1080."""
import math
import sys
import random
from paint import *
from scipy.ndimage import gaussian_filter
from bus import words

FAR, MID, NEAR = (2160, 720), (2520, 800), (2160, 900)
SET = (1500, 1150)          # its ground line is at y 1060
R = random.Random()


class Band(Sheet):
    """A sheet whose right edge continues on its left."""
    def __init__(self, w, h, k):
        super().__init__(w, h, k)
        self.uw = w

    def each(self, x, reach, draw, y=0, z=1, seed=0):
        for o in (-self.uw, 0, self.uw):
            if x + o + reach * z < 0 or x + o - reach * z > self.uw: continue
            R.seed(seed * 7919 + int(x))
            self.seed = int(x) % 97 + seed
            self.put(x + o, y, z)
            draw(self)
        self.put()

    def ridge(self, y, amp, color, to, n=5, seed=1, ang=0, sharp=False, lit=None):
        r = random.Random(seed)
        pts = []
        wob = [(r.random() * 6.28, r.choice((1, 2, 3, 4)[:n]), r.random()) for _ in range(5)]
        m = 60 if not sharp else 26
        h = [sum(math.sin(2 * math.pi * f * i / m + p) * a / f for p, f, a in wob) for i in range(m)]
        lo, hi = min(h), max(h)
        h = [(v - lo) / (hi - lo) for v in h]
        if sharp: h = [v * (.55 if i % 2 else 1) + r.random() * .22 for i, v in enumerate(h)]
        pts = [(self.uw * i / m, y - amp * h[i % m]) for i in range(-3, m + 4)]
        p = skia.Path()
        p.addPoly([skia.Point(*q) for q in pts] + [skia.Point(self.uw * 1.1, self.h / self.k + 40), skia.Point(-self.uw * .1, self.h / self.k + 40)], True)
        if not sharp:
            q = blob(*pts, closed=False); q.lineTo(self.uw * 1.1, self.h / self.k + 40); q.lineTo(-self.uw * .1, self.h / self.k + 40); q.close(); p = q
        self.fill(p, color, to=to, ang=ang, rough=1.4)
        if lit is not None:
            if sharp:
                for i in range(-1, m + 1):
                    a, b, c = pts[i + 3], pts[min(i + 4, len(pts) - 1)], pts[max(0, i + 2)]
                    if a[1] < b[1] and a[1] < c[1]:
                        L, Q = (a[0] + (c[0] - a[0]) * .46, a[1] + (c[1] - a[1]) * .46), (a[0] + (b[0] - a[0]) * .46, a[1] + (b[1] - a[1]) * .46)
                        f = poly(a, Q, (a[0] + (Q[0] - a[0]) * .55, Q[1] - 2), (a[0] + 5, max(L[1], Q[1]) + amp * .07), (a[0] + (L[0] - a[0]) * .45, L[1] - 3), L)
                        self.fill(f, lit, ang=70, inside=p)
            else: self.dry(moved(p, 0, -amp * .15), lit, ang=ang - 6, much=.30, soft=26, inside=p)
        return lambda x: y - amp * h[int(x / self.uw * m) % m]


# ---- Things ---------------------------------------------------------------------------------------------------------------------------------
def pine(col, snow=None):
    def f(s):
        s.line([(0, 0), (0, -46)], 13, '#5b4038', soft=False)
        h = 190 + R.random() * 70
        for i in range(4):
            w, y = 62 - i * 13, -26 - i * h * .21
            p = poly((-w, y), (-w * .5, y + 9), (0, y + 3), (w * .5, y + 10), (w, y), (w * .16, y - h * .34), (-w * .1, y - h * .34)); s.fill(p, mix(col, light(col, .2), i / 6), ang=70); s.dry(moved(p, w * .5, 6), dark(col, .5), ang=70, much=.6, soft=7, inside=p)
            if snow: s.dry(moved(p, -w * .3, -8), snow, ang=20, much=.78, soft=6, inside=p)
    return f
def poplar(col):
    def f(s):
        h = 230 + R.random() * 90; s.line([(0, 0), (0, -50)], 10, '#6b4f42', soft=False); p = blob((-22, -34), (-30, -h * .45), (0, -h), (28, -h * .45), (22, -34), (0, -24)); s.fill(p, col, ang=86); s.dry(moved(p, 18, 5), dark(col, .5), ang=86, much=.6, soft=8, inside=p); s.dry(moved(p, -14, 0), light(col, .35), ang=86, much=.45, soft=8, inside=p)
    return f
def tree(col, fruit=None, trunk='#6b4f42'):
    def f(s):
        q = .85 + R.random() * .4; s.line([(0, 0), (4, -60 * q), (-3, -110 * q)], 19, trunk, 11); s.line([(2, -70 * q), (36, -112 * q)], 9, trunk, 5)
        p = join(oval(-34 * q, -132 * q, 52 * q, 44 * q), oval(30 * q, -138 * q, 56 * q, 46 * q), oval(-2, -176 * q, 58 * q, 48 * q)); s.fill(p, col, ang=-35, rough=1.6); s.dry(moved(p, 20, 24), dark(col, .5), ang=-35, much=.6, soft=13, inside=p); s.dry(moved(p, -20, -20), light(col, .35), ang=-35, much=.48, soft=13, inside=p)
        if fruit:
            for i in range(9): a = R.random() * 6.28; d = R.random() ** .5; s.fill(oval(math.cos(a) * 66 * q * d, -146 * q + math.sin(a) * 48 * q * d, 9, 8), fruit, rough=.5)
    return f
def trunk(col):
    def f(s):
        w = 26 + R.random() * 26; p = poly((-w - 14, 12), (-w, -60), (-w * .5, -560), (w * .5, -560), (w, -60), (w + 18, 12)); s.fill(p, col, ang=88); s.dry(moved(p, w * .9, 0), dark(col, .6), ang=88, much=.62, soft=9, inside=p); s.dry(moved(p, -w * .9, 0), light(col, .3), ang=88, much=.42, soft=8, inside=p)
        for i in range(2): y = -240 - R.random() * 160; d = R.choice((-1, 1)); s.line([(0, y), (d * 50, y - 34), (d * 104, y - 30)], 13, col, 5)
        q = join(oval(-60, -500, 92, 62), oval(70, -520, 96, 66), oval(0, -560, 90, 54)); c = '#28565a'; s.fill(q, c, ang=-30, rough=2); s.dry(moved(q, 26, 34), dark(c, .5), ang=-30, much=.6, soft=18, inside=q); s.dry(moved(q, -20, -26), light(c, .2), ang=-30, much=.45, soft=16, inside=q)
    return f
def bush(col, dots=None):
    def f(s):
        p = blob((-52, 6), (-46, -34), (-14, -52), (24, -48), (52, -22), (54, 6)); s.fill(p, col, ang=-30, rough=1.5); s.dry(moved(p, 14, 16), dark(col, .5), ang=-30, much=.55, soft=9, inside=p)
        if dots:
            for i in range(7): s.fill(oval(-38 + R.random() * 78, -8 - R.random() * 34, 6, 5.5), dots, rough=.5)
    return f
def grass(col, n=7, h=38):
    def f(s):
        for i in range(n): x = (i - n / 2) * 8; s.line([(x, 4), (x + R.random() * 10 - 5, -h * .5), (x + R.random() * 26 - 13, -h * (.6 + R.random() * .5))], 6, mix(col, dark(col, .3), R.random()), 1.5)
    return f
def flower(stem, col):
    def f(s):
        h = 26 + R.random() * 26; s.line([(0, 4), (3, -h)], 4, stem); s.fill(oval(3, -h - 5, 10, 8.5), col, rough=.8, ang=30); s.fill(oval(3, -h - 5, 3, 3), '#f8d978', rough=.3)
    return f
def stone(col):
    def f(s): p = blob((-30, 8), (-24, -18), (4, -27), (30, -12), (34, 8)); s.fill(p, col, ang=15); s.dry(moved(p, 9, 11), dark(col, .5), ang=15, much=.6, soft=6, inside=p); s.dry(moved(p, -7, -8), light(col, .35), ang=15, much=.5, soft=6, inside=p)
    return f
def post(col):
    def f(s): s.fill(box(-7, -74, 7, 8, 3), col, ang=88); s.line([(0, -58), (150, -58)], 7, col, soft=False); s.line([(0, -28), (150, -28)], 7, col, soft=False)
    return f
def house(w, h, wall, roof, lit=None, chim=True, door=None, rows=1, tall=0):
    def f(s):
        b = box(-w / 2, -h, w / 2, 4); s.fill(b, wall, ang=88); s.dry(box(w * .12, -h, w / 2 + 10, 4), dark(wall, .42), ang=88, much=.55, soft=w * .1, inside=b)
        if chim: s.fill(box(w * .2, -h - 86 - tall, w * .32, -h - 20), dark(roof, .2), ang=88)
        r = poly((-w / 2 - 16, -h + 6), (-w * .3, -h - 74 - tall), (w * .3, -h - 74 - tall), (w / 2 + 16, -h + 6)); s.fill(r, roof, ang=3); s.dry(box(-w / 2, -h - 12, w / 2, -h + 10), dark(roof, .55), ang=3, much=.6, soft=7, inside=r)
        for j in range(3): s.line([(-w * .42, -h - 14 - j * 18), (w * .42, -h - 14 - j * 18)], 2.4, dark(roof, .3), a=.6)
        n = max(2, int(w / 74))
        for j in range(rows):
            for i in range(n):
                x, y = -w / 2 + w * (i + .5) / n, -h + 34 + j * (h - 60) / rows
                if door is not None and j == rows - 1 and i == n // 2: continue
                on = lit and R.random() < .72; s.fill(box(x - 18, y - 4, x + 18, y + 40, 3), '#fbf1dc', rough=.6); s.fill(box(x - 13, y, x + 13, y + 36, 2), lit if on else '#4a5a72', ang=60, rough=.5); s.line([(x, y), (x, y + 36)], 3, '#fbf1dc', soft=False)
        if door is not None: x = -w / 2 + w * (n // 2 + .5) / n; s.fill(box(x - 21, -72, x + 21, 4, 4), door, ang=88); s.fill(oval(x + 12, -32, 3, 3), '#f3cf7a', rough=.2)
    return f
def boat(hull, sailc=None):
    def f(s):
        p = blob((-90, -34), (0, -26), (96, -40), (70, 6), (-66, 6)); s.fill(p, hull, ang=3); s.dry(box(-90, -12, 90, 10), dark(hull, .5), ang=3, much=.6, soft=6, inside=p); s.line([(-88, -34), (0, -27), (94, -39)], 6, '#fbf1dc'); s.line([(4, -28), (4, -220)], 7, '#7b5a42', soft=False)
        if sailc: q = poly((12, -214), (12, -48), (88, -56)); s.fill(q, sailc, ang=70); s.dry(moved(q, 16, 0), dark(sailc, .35), ang=70, much=.5, soft=8, inside=q); s.fill(poly((-4, -190), (-4, -52), (-56, -52)), light(sailc, .4), ang=110)
    return f
def lamp(on=True):
    def f(s):
        if on: s.dry(oval(0, -262, 95, 95), '#ffdf8c', ang=40, much=.75, soft=30, a=.5)
        s.line([(0, 6), (0, -240)], 10, '#3a3346', soft=False); s.fill(poly((-15, -244), (15, -244), (21, -284), (-21, -284)), '#ffe9a8' if on else '#dfe3e0', rough=.5); s.fill(poly((-26, -284), (26, -284), (0, -306)), '#3a3346', rough=.5); s.fill(box(-14, -6, 14, 10, 3), '#3a3346')
    return f
def cloud(col, k=1):
    def f(s): p = join(oval(-60 * k, 0, 70 * k, 26 * k), oval(10 * k, -16 * k, 78 * k, 38 * k), oval(80 * k, 2, 66 * k, 24 * k)); s.fill(p, col, ang=4, rough=2.2, a=.9); s.dry(moved(p, 0, 20 * k), dark(col, .16), ang=4, much=.5, soft=14, inside=p)
    return f


def sky(cols, sun=None, stars=0, clouds=None, moon=None, seed=None):
    s = Sheet(1080, 1500, .5, cols[0])
    n = len(cols) - 1
    for i in range(n): s.fill(box(-60, 1500 * i / n - 40, 1140, 1500 * (i + 1) / n + 60), cols[i], to=cols[i + 1], ang=2, rough=1, vary=.05)
    r = random.Random(3)
    for i in range(16):
        y = r.random() * 1300; t = y / 1500 * n; c = mix(cols[int(t)], cols[int(t) + 1], t % 1)
        s.dry(oval(r.random() * 1080, y, 340, 36), light(c, .16) if i % 2 else dark(c, .10), ang=r.random() * 6 - 3, much=.52, soft=26, a=.55, size=1.4)
    if sun: x, y, q, c = sun; s.dry(oval(x, y, q * 2.3, q * 2.3), c, ang=20, much=.62, soft=60, a=.45); s.fill(oval(x, y, q, q), c, ang=20, rough=1.4)
    if moon: x, y, q = moon; s.dry(oval(x, y, q * 2.2, q * 2.2), '#dfe6e0', ang=20, much=.6, soft=50, a=.35); s.fill(oval(x, y, q, q), '#f7efcf', ang=20); s.dry(oval(x + q * .3, y + q * .2, q * .5, q * .4), '#d9cfae', ang=20, much=.6, soft=8)
    for i in range(stars): x, y, q = r.random() * 1080, r.random() ** 1.3 * 900, 2 + r.random() * 4; s.fill(oval(x, y, q, q), '#fdf3cf', rough=.4)
    if clouds:
        q = random.Random(int(rgb(cols[0]).sum() * 1e4))
        for i in range(5): x, y, k = 1080 * ((i * .37 + q.random() * .25) % 1), 200 + i * 105 + q.random() * 60, .75 + q.random() * .8; R.seed(int(x)); s.put(x, y); cloud(clouds, k)(s)
        s.put()
    return s


# ---- Regions ------------------------------------------------------------------------------------------------------------------------------------
def scatter(b, n, draw, y, z=(.8, 1.1), seed=1, reach=130, jitter=.7, skip=None):
    r = random.Random(seed)
    at = sorted((r.random() for _ in range(n)))
    items = []
    for i in range(n):
        x = b.uw * ((i + .5 + (r.random() - .5) * jitter) / n); q = z[0] + (z[1] - z[0]) * r.random(); items.append((q, x))
    for q, x in sorted(items):
        d = draw if callable(draw) else draw[r.randrange(len(draw))]
        b.each(x, reach, d, y(x) if callable(y) else y + (q - z[0]) * 60, q, seed)


def ground(verge, road, frontc, decor, line=None, seed=3):
    """The strip the bus drives on: verge behind, the road at y 340 to 470, verge in front."""
    b = Band(*NEAR, .75)
    b.ridge(190, 26, light(verge, .06), verge, seed=seed, lit=light(verge, .28))
    decor(b, 0)
    b.fill(box(-40, 322, 2200, 486), road, ang=0, rough=1.8); b.dry(box(-40, 330, 2200, 372), light(road, .25), ang=0, much=.42, soft=16); b.dry(box(-40, 440, 2200, 494), dark(road, .4), ang=0, much=.55, soft=14)
    if line:
        for i in range(9): b.each(2160 * (i + .5) / 9, 80, lambda s: s.fill(box(-58, -5, 58, 6, 3), line, rough=1.2), 408)
    b.ridge(520, 26, frontc, dark(frontc, .32), seed=seed + 4, lit=light(frontc, .22))
    decor(b, 1)
    return b


def fieldlines(b, y, col, n=9, seed=1):
    r = random.Random(seed)
    for i in range(n):
        x = b.uw * i / n + r.random() * 60; b.each(x, 240, lambda s: s.dry(poly((-20, 0), (30, 0), (170, 210), (-40, 210)), col, ang=68, much=.55, soft=9), y)


def far(cfg):
    b = Band(*FAR, .6)
    for c in cfg: b.ridge(**c)
    return b


def village():
    f = far([dict(y=330, amp=210, color='#a9bfc4', to='#c3cfc6', seed=2), dict(y=430, amp=170, color='#86a9a0', to='#a8bfa4', seed=5, lit='#c4d3b6')])
    m = Band(*MID, .75); g = m.ridge(400, 150, '#7f9c5f', '#9aae6a', seed=8, lit='#c2c98a'); fieldlines(m, 360, '#6c8a55', 10)
    scatter(m, 9, poplar('#4f7a55'), lambda x: g(x) + 40, (.8, 1.2), 3); scatter(m, 6, tree('#6f9150'), lambda x: g(x) + 90, (.9, 1.2), 9); scatter(m, 3, house(150, 90, '#f0dfc0', '#c05a3c', door='#5a7a8a'), lambda x: g(x) + 70, (.9, 1.1), 5)
    def d(b, z):
        if z == 0: scatter(b, 6, post('#a98a66'), 210, (.9, 1), 2, 180, .1); scatter(b, 16, grass('#6d8f4c'), 240, (.8, 1.2), 4); scatter(b, 14, flower('#5f8a4e', '#f7efdc'), 262, (.8, 1.1), 6)
        else: scatter(b, 20, grass('#587d42', 9, 56), 520, (1, 1.8), 7); scatter(b, 12, flower('#4f7a45', '#e8573f'), 560, (1.2, 1.9), 8); scatter(b, 9, flower('#4f7a45', '#f6c453'), 610, (1.4, 2), 9)
    n = ground('#8fa85c', '#c9b18c', '#6f9150', d)
    s = Sheet(*SET, .8); s.put(560, 1060, 1.0)          # the barn
    w = box(-330, -520, 330, 10); s.fill(w, '#b1452f', ang=88); 
    for x in range(-310, 330, 44): s.line([(x, -510), (x, 6)], 3, '#7a2a22', a=.7)
    s.dry(box(150, -520, 340, 10), '#6d2430', ang=88, much=.6, soft=40, inside=w); r = poly((-380, -500), (-230, -760), (230, -760), (380, -500)); s.fill(r, '#6f7f86', ang=2); s.dry(poly((-300, -640), (-220, -755), (220, -755), (300, -640)), '#a9b8b4', ang=2, much=.5, soft=20, inside=r)
    s.fill(box(-200, -400, 200, 8, 4), '#2f2433', ang=88); s.dry(box(-190, -390, 190, -200), '#5b4a5a', ang=70, much=.45, soft=40); s.fill(poly((-206, -404), (-330, -380), (-330, 14), (-206, 8)), '#c25a3c', ang=88); s.fill(poly((206, -404), (330, -380), (330, 14), (206, 8)), '#c25a3c', ang=88)
    for sd in (-1, 1): s.line([(sd * 212, -396), (sd * 324, 4)], 10, '#f0dfc0', soft=False); s.line([(sd * 324, -374), (sd * 212, 4)], 10, '#f0dfc0', soft=False)
    s.fill(oval(0, -580, 46, 46), '#2f2433'); s.put(1130, 1060); stop(s); return f, m, n, s, sky(['#8fb3bf', '#b9cfca', '#ecdcb8', '#f3d3a2'], sun=(790, 520, 62, '#fbe7b0'), clouds='#f0e6d2')


def stop(s, col='#cf3a2b', roof=True):
    """A bus stop: a small wooden shelter with a bench, and the sign."""
    if roof:
        s.fill(box(-150, -250, 120, 6), '#b98a5a', ang=88)
        for x in range(-140, 120, 36): s.line([(x, -246), (x, 4)], 2.6, '#7b5a42', a=.7)
        s.fill(poly((-180, -240), (-150, -300), (124, -300), (152, -240)), '#5f7f78', ang=2); s.dry(box(-180, -262, 150, -236), '#2f4a4a', ang=2, much=.6, soft=6); s.fill(box(-130, -74, 100, -54, 4), '#7b5a42', ang=1); s.fill(box(-116, -54, -102, 4), '#5b4038'); s.fill(box(72, -54, 86, 4), '#5b4038'); s.dry(box(-150, -240, 120, -190), '#5b4038', ang=1, much=.6, soft=16)
    s.line([(186, 8), (186, -300)], 11, '#3a3346', soft=False); s.fill(oval(186, -330, 50, 50), '#fbf1dc'); s.fill(oval(186, -330, 41, 41), col); s.fill(words('7', 186, -309, 60), '#fff4d8', rough=.3)


def mill():
    f = far([dict(y=360, amp=140, color='#c0c49a', to='#d8cf9c', seed=12), dict(y=440, amp=110, color='#c9b469', to='#dcc67a', seed=15, lit='#f0dd9a')])
    m = Band(*MID, .75); g = m.ridge(420, 110, '#d9b24c', '#e6c766', seed=18, lit='#f6e09a'); fieldlines(m, 390, '#b98a35', 12); scatter(m, 11, poplar('#6f8a48'), lambda x: g(x) + 40, (.8, 1.3), 13); scatter(m, 7, stack, lambda x: g(x) + 130, (.7, 1), 14)
    def d(b, z):
        if z == 0: scatter(b, 26, grass('#d2a63f', 9, 60), 250, (.9, 1.3), 4)
        else: scatter(b, 26, grass('#b98a2f', 10, 70), 540, (1.2, 2), 7); scatter(b, 12, flower('#7a8a3f', '#d8472f'), 590, (1.4, 2), 8); scatter(b, 8, flower('#7a8a3f', '#4f7fb8'), 630, (1.4, 2), 11)
    n = ground('#d2ad4f', '#cdb48c', '#c0953a', d)
    s = Sheet(*SET, .8); s.put(470, 1060); t = poly((-150, 8), (-96, -560), (96, -560), (150, 8)); s.fill(t, '#f3e6cc', ang=88); s.dry(moved(t, 110, 0), '#a8938c', ang=88, much=.6, soft=30, inside=t); s.fill(blob((-116, -548), (0, -670), (116, -548), (0, -530)), '#8a4a34'); s.fill(box(-34, -110, 34, 8, 6), '#4f7f8a', ang=88)
    for y in (-420, -270): s.fill(box(-24, y, 24, y + 56, 6), '#4a5a72')
    s.fill(blob((190, 8), (180, -150), (220, -190), (330, -190), (360, -150), (356, 8)), '#c98a5a', ang=88); s.fill(blob((222, 8), (222, -86), (270, -118), (318, -86), (318, 8)), '#2f2433'); s.fill(blob((236, 6), (240, -50), (270, -84), (300, -50), (304, 6)), '#f08a2e'); s.fill(blob((252, 6), (258, -34), (272, -54), (290, -30), (292, 6)), '#fbd35e'); s.fill(words('BREAD', 270, -206, 52), '#7a2a22')
    s.put(1150, 1060); stop(s); return f, m, n, s, sky(['#7fb0c0', '#a9ccc4', '#f0dfb0'], clouds='#fbf1dc')


def sails(s):
    s.put(320, 320)
    for i in range(4):
        a = i * 90 + 12; m = skia.Matrix().setRotate(a)
        for p, c in ((stroke([(0, 0), (0, -300)], 12, 9, False), '#6b4f42'), (poly((8, -70), (72, -80), (72, -296), (8, -296)), '#f7ecd4')): q = skia.Path(p); q.transform(m); s.fill(q, c, ang=a + 88)
        for j in range(5): q = stroke([(4, -90 - j * 48), (74, -92 - j * 48)], 4, 4, False); q.transform(m); s.fill(q, '#8a6a52', rough=.4)
    s.fill(oval(0, 0, 20, 20), '#6b4f42'); s.put()


def stack(s): p = blob((-60, 6), (-62, -40), (-30, -84), (6, -104), (36, -80), (62, -40), (60, 6)); s.fill(p, '#e2ae3e', ang=80, rough=1.6); s.dry(moved(p, 22, 6), '#8a5a24', ang=80, much=.6, soft=10, inside=p)


def water(b, y0, y1, col, seed=1, glints='#fbf1dc', n=60):
    b.fill(box(-60, y0, b.uw + 60, y1), col, ang=0, to=dark(col, .2), rough=1); r = random.Random(seed)
    for i in range(n): y = y0 + (y1 - y0) * r.random() ** 1.2; w = 20 + 90 * (y - y0) / (y1 - y0); c = light(col, .35) if i % 3 else rgb(glints); b.each(r.random() * b.uw, w, lambda s: s.fill(stroke([(-w, 0), (0, -2), (w, 0)], 5), c, rough=1.2, a=.8), y)


def lake():
    f = far([dict(y=360, amp=280, color='#8fa9bd', to='#b3c3c6', seed=22, sharp=True, lit='#eef0e6'), dict(y=470, amp=120, color='#6f949a', to='#8fada4', seed=25, lit='#b3c9bb')])
    m = Band(*MID, .75); water(m, 330, 640, '#5f9db0'); scatter(m, 4, boat('#c8573a', '#fbf1dc'), 420, (.6, .9), 24, 140); m.ridge(620, 40, '#8aa56a', '#9db274', seed=28); scatter(m, 5, tree('#7fa05c'), 640, (.8, 1.1), 27)
    def d(b, z):
        if z == 0: scatter(b, 22, grass('#7f9a5a', 7, 80), 250, (.8, 1.3), 4)
        else:
            scatter(b, 20, grass('#5f8a68', 8, 90), 560, (1.2, 2), 7)
            for i in range(9): b.each(120 + i * 240, 60, lambda s: (s.line([(0, 10), (4, -120)], 6, '#6f8a4a'), s.fill(box(-5, -160, 11, -108, 8), '#8a5a3a')), 600, 1.2)
    n = ground('#9ab06a', '#cbb793', '#7a9a68', d)
    s = Sheet(*SET, .8); s.put(520, 1060); house(300, 230, '#fbf3e4', '#5f7f9a', door='#c8402f', chim=False)(s); s.fill(box(-46, -480, 46, -290), '#fbf3e4', ang=88); s.fill(poly((-60, -470), (0, -620), (60, -470)), '#5f7f9a', ang=70); s.fill(oval(0, -390, 22, 26), '#4a3a34'); s.fill(blob((-14, -384), (0, -404), (14, -384), (18, -372), (-18, -372)), '#e6b23c'); s.line([(0, -616), (0, -660)], 7, '#c69a3a'); s.line([(-16, -642), (16, -642)], 7, '#c69a3a')
    for i in range(8): x = -230 + i * 66; s.fill(poly((x - 18, -206 - abs(i - 3.5) * 9), (x + 18, -206 - abs(i - 3.5) * 9), (x, -166 - abs(i - 3.5) * 9)), ('#c8402f', '#f6c453', '#f08a96', '#5f9db0')[i % 4], rough=.6)
    s.line([(-250, -244), (0, -206), (252, -244)], 4, '#6b4f42'); s.put(1130, 1060); stop(s, '#3f7fa8'); return f, m, n, s, sky(['#7fa9c4', '#b3cfd4', '#f0e3cc'], clouds='#ffffff')


def houses():
    f = far([dict(y=350, amp=150, color='#9fb3a6', to='#bcc6a8', seed=32), dict(y=440, amp=120, color='#7f9f6a', to='#9db27a', seed=35, lit='#c0cb94')])
    m = Band(*MID, .75); g = m.ridge(420, 90, '#8fa35a', '#a8b46a', seed=38, lit='#cdd08c'); scatter(m, 12, tree('#5f8a50', '#d8472f'), lambda x: g(x) + 70, (.7, 1), 33); scatter(m, 4, house(170, 100, '#f0dfc0', '#8a5a4a', door='#4f7f8a'), lambda x: g(x) + 130, (.9, 1), 35)
    def d(b, z):
        if z == 0: scatter(b, 9, bush('#6d8f4c', '#f08a96'), 235, (.8, 1.2), 4); scatter(b, 12, grass('#7a9a4c'), 262, (.8, 1.2), 5)
        else: scatter(b, 20, grass('#5f8040', 9, 56), 530, (1.1, 1.8), 7); scatter(b, 14, flower('#4f7a45', '#f08a96'), 580, (1.3, 2), 8)
    n = ground('#90a858', '#b9a68e', '#6f8f4c', d)
    s = Sheet(*SET, .8)
    for x, c, r, dr in ((250, '#8fb3c4', '#33527a', '#33527a'), (690, '#eab58c', '#9a4a30', '#9a4a30')): s.put(x, 1060); house(330, 330, c, r, door=dr, rows=2, tall=30)(s)
    s.put(470, 1060); s.fill(box(-9, -170, 9, 10), '#fbf1dc', ang=88); [s.fill(poly((-46 + i * 26, 8), (-46 + i * 26, -92), (-36 + i * 26, -112), (-26 + i * 26, -92), (-26 + i * 26, 8)), '#fbf1dc', ang=88) for i in range(-2, 6) if i != 1]
    s.put(1180, 1060); s.fill(box(-210, -300, 230, 6), '#d9a24a', ang=88); s.dry(box(80, -300, 240, 6), '#8a5a2a', ang=88, much=.55, soft=30); s.fill(box(-140, -210, 120, 6), '#3a3346', ang=88); s.fill(box(-240, -330, 260, -290, 5), '#8a4a34', ang=1); s.fill(box(-170, -404, 170, -326, 10), '#2f7f86'); s.fill(words('NADIA', 0, -344, 58), '#fff4d8', rough=.4)
    for x, y in ((170, -26), (196, -26), (184, -66)): s.fill(oval(x, y, 32, 32), '#2b2733'); s.fill(oval(x, y, 13, 13), '#8a7a6a')
    return f, m, n, s, sky(['#7fb3c0', '#b8d3c4', '#f3e3b8'], sun=(260, 360, 58, '#fbe7a0'), clouds='#fbf3e2')


def townhouse(seed):
    cols = ('#8a5f78', '#5f6f9a', '#a8695a', '#6a5a8a', '#4f7888')
    def f(s): c = cols[R.randrange(5)]; h = 330 + R.randrange(4) * 60; house(190 + R.randrange(3) * 26, h, c, dark(c, .55), lit='#ffd672', rows=h // 100, tall=R.randrange(50))(s)
    return f


def town():
    f = far([dict(y=330, amp=170, color='#4a4f82', to='#5f5f92', seed=42)]); [f.each(90 + i * 154, 110, townhouse(i), 560, .62, i) for i in range(14)]; f.dry(box(0, 380, 2160, 600), '#5a5a90', ang=2, much=.5, soft=60, a=.7)
    m = Band(*MID, .75); [m.each(110 + i * 210, 160, townhouse(i), 640, 1.0, i + 20) for i in range(12)]; m.fill(box(-30, 630, 2560, 810), '#4a4468', ang=0); scatter(m, 6, lamp(), 660, (.9, 1), 47, 110, .1)
    def d(b, z):
        if z == 0:
            b.fill(box(-30, 236, 2200, 330), '#6a6288', ang=0)
            for i in range(20): b.each(54 + i * 108, 10, lambda s: s.line([(0, 0), (-10, 86)], 3, '#4a4468'), 240)
            scatter(b, 4, lamp(), 300, (1, 1), 45, 110, .1)
        else:
            b.fill(box(-30, 506, 2200, 940), '#5b5480', ang=0)
            for j in range(6):
                for i in range(18): b.each(60 + i * 120 + (j % 2) * 60, 60, lambda s: s.fill(blob((-50, 0), (-40, -28), (40, -28), (50, 0), (36, 22), (-38, 22)), mix('#6f6798', '#534c78', R.random()), ang=5), 548 + j * 66)
            b.dry(oval(700, 640, 500, 60), '#f0b45a', ang=0, much=.5, soft=50, a=.5)
    n = ground('#5b5480', '#3f3a58', '#4a4468', d, line='#8a80a8')
    s = Sheet(*SET, .8); s.put(520, 1060); s.fill(box(-370, -640, 370, 6), '#7a3a5a', ang=88); s.dry(box(150, -640, 370, 6), '#3a2348', ang=88, much=.6, soft=50); s.fill(poly((-390, -630), (-250, -760), (250, -760), (390, -630)), '#4a2348', ang=2)
    s.fill(box(-330, -330, 330, -250, 8), '#ffe6a0'); s.fill(box(-318, -318, 318, -262, 5), '#fff6dc'); s.fill(words('LAST SHOW TONIGHT', 0, -270, 54), '#7a2a3a', rough=.4); s.dry(box(-340, -250, 340, -40), '#ffce6a', ang=88, much=.62, soft=50, a=.75)
    for i in range(17): s.fill(oval(-328 + i * 41, -342, 8, 8), '#fff3c4', rough=.4); s.fill(oval(-328 + i * 41, -240, 8, 8), '#fff3c4', rough=.4)
    s.fill(words('PALACE', 0, -430, 150), '#ffd672', ang=4); s.fill(box(-130, -200, 130, 6, 6), '#ffdf94', ang=88); [s.line([(x, -200), (x, 4)], 9, '#7a2a3a', soft=False) for x in (-130, -44, 44, 130)]
    for x in (-250, 250): s.fill(box(x - 60, -200, x + 60, -40, 4), '#c8a04a'); s.fill(box(x - 50, -190, x + 50, -50, 3), '#5b3a7a', ang=50); s.fill(oval(x, -120, 24, 30), '#f3d2b0'); s.fill(box(x - 22, -182, x + 22, -140, 3), '#231c2b')
    s.put(1150, 1060); stop(s); s.put(1400, 1060); lamp()(s); return f, m, n, s, sky(['#262a5c', '#3f4482', '#7a6498', '#c98a8a'], stars=70, moon=(850, 300, 58))


def forest():
    f = far([dict(y=300, amp=140, color='#2f4f68', to='#3f6a74', seed=52), dict(y=420, amp=90, color='#25455a', to='#2f5a62', seed=55)]); scatter(f, 34, pine('#24485a'), 520, (.7, 1.2), 51, 80)
    m = Band(*MID, .75); m.ridge(500, 60, '#244a4a', '#1f3f44', seed=58); scatter(m, 12, trunk('#4a4a62'), 640, (.8, 1.1), 53, 160); scatter(m, 14, bush('#2a5a52'), 650, (.9, 1.5), 54)
    def d(b, z):
        if z == 0: scatter(b, 20, grass('#2f6a58', 9, 54), 250, (.9, 1.3), 4); scatter(b, 8, fern('#3a7a60'), 262, (.8, 1.1), 6); scatter(b, 8, shroom, 280, (.7, 1.1), 5)
        else: scatter(b, 18, fern('#25584e'), 590, (1.3, 2.1), 7); scatter(b, 9, shroom, 610, (1.2, 1.8), 8)
    n = ground('#2f6354', '#5f5a68', '#234f48', d)
    s = Sheet(*SET, .8); s.put(140, 1080); trunk('#5b4a5e')(s); s.put(1330, 1080, 1.2); R.seed(4); trunk('#54465c')(s); s.put(640, 1060)
    s.dry(oval(0, -120, 420, 300), '#f0913a', ang=80, much=.62, soft=110, a=.5); s.dry(oval(0, -80, 220, 170), '#ffd26a', ang=80, much=.62, soft=60, a=.55); s.line([(-90, 6), (80, -36)], 30, '#6b4030'); s.line([(90, 6), (-80, -36)], 30, '#7b4a34')
    for p, c in ((blob((-74, -20), (-56, -120), (-20, -160), (0, -250), (30, -150), (62, -110), (72, -20), (0, -4)), '#e8562c'), (blob((-48, -20), (-34, -90), (-4, -170), (24, -96), (46, -20), (0, -8)), '#f79a35'), (blob((-26, -20), (-16, -64), (2, -104), (18, -60), (26, -20)), '#ffe08a')): s.fill(p, c, ang=84)
    for x in (-250, 250): s.line([(x - 90, -20), (x + 90, -12)], 46, '#6b4a42'); s.fill(oval(x + 92, -12, 22, 24), '#c99a6a'); s.fill(oval(x + 92, -12, 12, 13), '#a9774a')
    s.put(1000, 1060); p = poly((-190, 8), (0, -300), (190, 8)); s.fill(p, '#e8953f', ang=60); s.dry(moved(p, 90, 0), '#9a4a30', ang=60, much=.6, soft=30, inside=p); s.fill(poly((-44, 8), (0, -210), (44, 8)), '#4a2a34'); return f, m, n, s, sky(['#172a4a', '#24476a', '#3f7280', '#7fa08a'], stars=60, moon=(240, 260, 66))


def fern(col):
    def f(s):
        for i in range(5):
            a = -1.1 + i * .55; pts = [(0, 6), (math.sin(a) * 40, -46 * math.cos(a) - 10), (math.sin(a) * 92, -64 * math.cos(a) + 4)]; s.line(pts, 5, dark(col, .2), 2)
            for t in (.25, .4, .55, .7, .85): x, y = pts[2][0] * t, (pts[1][1] * 1.7 * t * (1 - t * .55)) + 3; s.line([(x, y), (x + 9, y - 17 * (1.2 - t))], 6, col, 2); s.line([(x, y), (x + 9, y + 15 * (1.2 - t))], 6, col, 2)
    return f
def shroom(s): s.line([(0, 6), (0, -28)], 13, '#f3e6cc'); p = blob((-32, -22), (-20, -50), (20, -50), (32, -22), (0, -16)); s.fill(p, '#d8402f'); [s.fill(oval(x, y, 4.5, 4), '#fbf1dc', rough=.3) for x, y in ((-14, -34), (4, -42), (18, -30))]


def hut():
    f = far([dict(y=330, amp=320, color='#7f8fb0', to='#a9b6c0', seed=62, sharp=True, lit='#f3f1ea'), dict(y=470, amp=150, color='#5f7f86', to='#7a9a90', seed=65, lit='#9db8a4')]); scatter(f, 26, pine('#4f7a74'), 540, (.6, .9), 61, 80)
    m = Band(*MID, .75); g = m.ridge(440, 110, '#6f8f6a', '#86a070', seed=68, lit='#aebc8a'); scatter(m, 17, pine('#3f6a5c'), lambda x: g(x) + 90, (.8, 1.3), 63, 90); scatter(m, 6, stone('#a49c9a'), 600, (1.2, 2), 64)
    def d(b, z):
        if z == 0: scatter(b, 9, stone('#b0a8a2'), 250, (.8, 1.2), 4); scatter(b, 14, grass('#6a8a5a'), 262, (.8, 1.2), 5)
        else: scatter(b, 9, stone('#948c92'), 570, (1.2, 2.1), 7); scatter(b, 16, grass('#557550', 8, 50), 540, (1, 1.7), 8); scatter(b, 9, flower('#4f7a55', '#8a7ac4'), 590, (1.2, 1.8), 9)
    n = ground('#7f9a68', '#a59a94', '#64835a', d)
    s = Sheet(*SET, .8); s.put(480, 1060); house(360, 250, '#a9774a', '#5f6f7a', lit='#ffd98a', door='#3f7f6e', tall=60)(s); [s.line([(-176, -230 + i * 34), (176, -230 + i * 34)], 4, '#6b4430', a=.5) for i in range(7)]
    s.put(860, 1060); s.fill(box(-24, -150, 24, 8, 4), '#fbf1dc'); s.fill(box(-24, -90, 24, -50), '#cf3a2b')
    p = stroke([(0, -128), (330, -330)], 26, 18, False); s.fill(p, '#fbf1dc'); [s.fill(stroke([(330 * t, -128 - 202 * t), (330 * (t + .1), -128 - 202 * (t + .1))], 27 - 8 * t, 26 - 8 * t, False), '#cf3a2b', inside=p) for t in (.1, .3, .5, .7, .9)]
    s.put(1220, 1060); s.line([(0, 8), (0, -210)], 12, '#6b4f42', soft=False); s.fill(poly((-90, -290), (80, -290), (112, -250), (80, -210), (-90, -210)), '#f3cf7a'); s.fill(words('SEA', -4, -230, 56), '#3a3346', rough=.4); return f, m, n, s, sky(['#7f9fc4', '#b3c6d0', '#f3dcc0'], clouds='#f7f3ea')


def snow():
    f = far([dict(y=360, amp=360, color='#8fa3c8', to='#c3cfe0', seed=72, sharp=True, lit='#ffffff'), dict(y=500, amp=220, color='#a9bad8', to='#d3dce8', seed=75, sharp=True, lit='#ffffff')])
    m = Band(*MID, .75); g = m.ridge(440, 130, '#dfe6ee', '#eef0f0', seed=78, lit='#ffffff'); scatter(m, 14, pine('#5f8088', '#f7f9f8'), lambda x: g(x) + 80, (.8, 1.3), 73, 90)
    def d(b, z):
        if z == 0: scatter(b, 9, pine('#4f7078', '#ffffff'), 250, (.5, .8), 4, 90); b.dry(box(0, 230, 2160, 320), '#b3c3dc', ang=0, much=.45, soft=16)
        else: scatter(b, 6, stone('#aab4cc'), 580, (1.2, 2), 7); b.dry(box(0, 700, 2160, 900), '#b9c6de', ang=2, much=.5, soft=40)
    n = ground('#eef1f3', '#b9c0d0', '#e8edf3', d)
    s = Sheet(*SET, .8); s.put(420, 1060); house(300, 190, '#8a5a42', '#f3f6f8', lit='#ffce6a', door='#c8402f', tall=70)(s); s.put(860, 1070); p = blob((-300, 10), (-220, -110), (-60, -190), (120, -170), (260, -90), (330, 10)); s.fill(p, '#f7f9fa'); s.dry(moved(p, 40, 40), '#a9bad8', ang=20, much=.55, soft=30, inside=p); s.put(1220, 1060); s.line([(0, 8), (0, -240)], 12, '#6b4f42', soft=False); s.fill(box(-70, -270, 80, -200, 5), '#cf3a2b'); s.fill(words('2000 m', 5, -220, 40), '#fff4d8', rough=.3); s.fill(blob((-74, -266), (-40, -292), (20, -286), (84, -266), (40, -260)), '#ffffff'); return f, m, n, s, sky(['#8fa9d0', '#c3d0e4', '#f3e3e0'], clouds='#ffffff')


def gorge():
    f = far([dict(y=300, amp=250, color='#d99a7a', to='#e3b48c', seed=82, sharp=True, lit='#f6d0a4'), dict(y=430, amp=180, color='#c8704f', to='#d98f63', seed=85, sharp=True, lit='#f0b084')])
    m = Band(*MID, .75); g = m.ridge(330, 190, '#b1563d', '#c8704c', seed=88, sharp=True, lit='#e09468'); [m.dry(box(0, 300 + i * 60, 2520, 330 + i * 60), '#8a3a34', ang=1, much=.42, soft=10) for i in range(4)]; water(m, 540, 800, '#4f9a94'); scatter(m, 8, bush('#7a8f4a'), lambda x: g(x) + 50, (.6, 1), 83)
    def d(b, z):
        if z == 0: scatter(b, 10, stone('#c8805a'), 250, (.8, 1.4), 4); scatter(b, 10, bush('#8a9a50'), 260, (.6, .9), 5)
        else: scatter(b, 10, stone('#a85f48'), 570, (1.2, 2.2), 7); scatter(b, 12, grass('#a8954a', 8, 56), 560, (1.1, 1.8), 8)
    n = ground('#cf8f63', '#d9b48c', '#b8704c', d)
    s = Sheet(*SET, .8); s.put(560, 1060); water_box = box(-560, -150, 560, 20); s.fill(water_box, '#4f9a94', ang=0); s.line([(-560, -330), (560, -300)], 6, '#6b4f42'); s.fill(box(-330, -90, 330, -34, 6), '#a9774a', ang=1); [s.line([(x, -88), (x, -36)], 4, '#6b4430') for x in range(-310, 330, 50)]; [s.line([(x, -40), (x, -190)], 12, '#6b4f42', soft=False) for x in (-316, 316)]; s.line([(-316, -180), (316, -180)], 7, '#d9b98a'); s.fill(box(-300, -30, 300, -4, 9), '#3a5a68'); s.put(980, 1060); house(180, 170, '#f0dfc0', '#4f7f8a', door='#c8573a')(s); s.put(1290, 1060); s.line([(0, 8), (0, -200)], 11, '#6b4f42'); s.fill(oval(0, -220, 34, 34), '#e6b23c'); s.fill(blob((-26, -196), (0, -250), (26, -196)), '#c69a3a'); return f, m, n, s, sky(['#6fb0c0', '#a9d0c4', '#fbe3b4'], sun=(300, 330, 60, '#fff0b4'))


def tunnel():
    f = far([dict(y=300, amp=300, color='#6a6f98', to='#8a8aa8', seed=92, sharp=True, lit='#c4c0cc'), dict(y=430, amp=240, color='#4f5478', to='#6a6a8a', seed=95, sharp=True, lit='#8f8ca8')])
    m = Band(*MID, .75); m.ridge(300, 220, '#4a4a6a', '#5f5a78', seed=98, sharp=True, lit='#827c98'); scatter(m, 9, pine('#33506a'), 560, (.9, 1.3), 93, 90); scatter(m, 9, stone('#6f6a88'), 620, (1.4, 2.4), 94)
    def d(b, z):
        if z == 0: scatter(b, 14, stone('#7a748e'), 250, (.8, 1.5), 4)
        else: scatter(b, 12, stone('#5f5a78'), 580, (1.2, 2.4), 7); scatter(b, 12, grass('#5a6a78', 7, 46), 560, (1.1, 1.7), 8)
    n = ground('#6f6a84', '#8a8494', '#544f6c', d)
    s = Sheet(*SET, .8); s.put(800, 1060); r = blob((-780, 20), (-640, -420), (-420, -760), (-120, -980), (260, -1010), (600, -860), (760, -400), (780, 20)); s.fill(r, '#5b567a', ang=60); s.dry(moved(r, 200, 100), '#2f2a4a', ang=60, much=.6, soft=90, inside=r); s.dry(moved(r, -200, -80), '#8f8aa4', ang=60, much=.45, soft=90, inside=r)
    a = blob((-390, 12), (-390, -560), (-230, -790), (0, -850), (230, -790), (390, -560), (390, 12)); s.fill(a, '#a8a0a4'); i = join(box(-310, -560, 310, 12), oval(0, -560, 310, 220)); s.fill(i, '#171428'); s.dry(box(-300, -400, 300, 0), '#2f2a48', ang=88, much=.5, soft=60, inside=i)
    for k in range(13): t = math.pi * k / 12; x, y = -350 * math.cos(t), -560 - 262 * math.sin(t); s.line([(x * .9, -560 + (y + 560) * .86), (x * 1.09, -560 + (y + 560) * 1.12)], 5, '#6a647c', soft=False)
    [s.line([(sd * 312, y), (sd * 388, y)], 5, '#6a647c', soft=False) for sd in (-1, 1) for y in range(-520, 0, 74)]; s.fill(box(-120, -880, 120, -800, 4), '#cfc6bc'); s.fill(words('1931', 0, -818, 62), '#4a4468', rough=.4); return f, m, n, s, sky(['#4a5580', '#7a7fa4', '#c4a9b0'], clouds='#8a8fb0')


def lemon():
    f = far([dict(y=350, amp=230, color='#8fb8c4', to='#b9d3c4', seed=102), dict(y=440, amp=170, color='#8fb070', to='#b3c47a', seed=105, lit='#dfe09a')])
    m = Band(*MID, .75); g = m.ridge(380, 130, '#a9b850', '#c4c860', seed=108, lit='#ecE08a'); [m.dry(box(0, 420 + i * 64, 2520, 440 + i * 64), '#e8d9b0', ang=1, much=.7, soft=6) for i in range(5)]; scatter(m, 14, tree('#4f8a4a', '#fbd63a'), lambda x: g(x) + 90, (.6, .9), 103); scatter(m, 11, tree('#5a9a50', '#fbd63a'), 610, (.8, 1.1), 104); scatter(m, 3, house(180, 120, '#fff6e4', '#e07a4a', door='#3f8fb0'), 520, (.9, 1.1), 107)
    def d(b, z):
        if z == 0: scatter(b, 9, bush('#6fa050', '#e8468a'), 236, (.8, 1.3), 4); scatter(b, 14, grass('#8fae4a'), 262, (.8, 1.2), 5)
        else: scatter(b, 16, flower('#4f8a45', '#e8468a'), 590, (1.3, 2), 8); scatter(b, 14, flower('#4f8a45', '#fbd63a'), 560, (1.3, 2), 9); scatter(b, 18, grass('#5f9040', 9, 60), 545, (1.1, 1.9), 7)
    n = ground('#b3bf58', '#ecd9ae', '#7fa84a', d)
    s = Sheet(*SET, .8); s.put(420, 1060); house(360, 280, '#fff6e4', '#e07a4a', door='#3f8fb0', tall=20)(s)
    for x in (-150, -90, -30, 60, 130): s.fill(oval(x, -270 + abs(x) * .1, 44, 30), '#e8468a', ang=x, rough=1.6); s.dry(oval(x + 8, -258, 36, 22), '#8a2a68', much=.5, soft=8)
    for x, z in ((800, 1.7), (1310, 1.5)): s.put(x, 1066, z); R.seed(int(x)); tree('#4f8f48', '#fbd63a')(s)
    s.put(1040, 1060); s.fill(box(-120, -92, 120, -72, 4), '#fbf1dc'); [s.line([(x, -76), (x * 1.1, 6)], 11, '#c8a070', soft=False) for x in (-96, 96)]; [s.fill(oval(-84 + i * 28, -104 - (i % 2) * 6, 15, 13), '#fbd63a') for i in range(7)]; return f, m, n, s, sky(['#4fa8c8', '#8fd0d0', '#fbeebc'], sun=(820, 300, 70, '#fff3b0'), clouds='#ffffff')


def harbour():
    f = far([dict(y=300, amp=90, color='#7fb0c4', to='#a9cfd0', seed=112)]); water(f, 300, 760, '#3f9ac0', n=70); scatter(f, 6, boat('#fbf1dc', '#ffffff'), 420, (.35, .55), 111, 120)
    m = Band(*MID, .75); water(m, 440, 820, '#2f8ab0', 5); scatter(m, 7, [boat('#cf3a2b'), boat('#2f7f86', '#f6c453'), boat('#f0a03a', '#fbf1dc')], 560, (1.1, 1.5), 113, 130)
    def d(b, z):
        if z == 0: b.fill(box(-30, 200, 2200, 330), '#d9c7a4', ang=0); [b.each(80 + i * 216, 30, lambda s: (s.fill(box(-17, -44, 17, 8, 6), '#3a4a68'), s.fill(oval(0, -46, 25, 10), '#3a4a68')), 236) for i in range(10)]; scatter(b, 5, crate, 290, (.8, 1.1), 5)
        else: b.fill(box(-30, 508, 2200, 940), '#c8b48e', ang=0); [b.line([(0, 580 + i * 62), (2160, 580 + i * 62)], 4, '#9a8468', soft=False) for i in range(5)]; scatter(b, 6, crate, 660, (1.4, 1.9), 8); scatter(b, 5, gull, 560, (1, 1.3), 9)
    n = ground('#d9c7a4', '#b9b3a8', '#c8b48e', d)
    s = Sheet(*SET, .8); cs = (('#f0a03a', '#7a3a4a'), ('#7fb8c4', '#33527a'), ('#e8705a', '#6d2f3a'))
    for i, (c, r) in enumerate(cs): s.put(200 + i * 250, 1060); R.seed(i); house(236, 420 + (i % 2) * 90, c, r, door='#2b4a68', rows=4)(s)
    s.put(1130, 1060); s.fill(box(-190, -40, 190, 8, 4), '#8a5a3a'); s.fill(blob((-230, -170), (0, -140), (250, -190), (190, -36), (-170, -36)), '#f7ecd4', ang=4); s.dry(box(-230, -90, 240, -30), '#a98a70', ang=4, much=.6, soft=18); s.line([(-226, -166), (0, -138), (246, -186)], 13, '#2f7f86'); s.line([(10, -144), (10, -560)], 13, '#8a5a3a', soft=False); return f, m, n, s, sky(['#4f9fc8', '#a3d8dc', '#fff0cc'], clouds='#ffffff')


def crate(s): p = box(-40, -62, 40, 6, 3); s.fill(p, '#b98350', ang=2); [s.line([(-38, y), (38, y)], 3, '#6b4430') for y in (-40, -18)]; [s.fill(oval(-24 + i * 16, -64, 12, 8), ('#f0913a', '#d8472f', '#fbd63a')[i % 3]) for i in range(4)]
def gull(s): p = blob((-30, -30), (-6, -44), (16, -56), (28, -50), (20, -34), (8, -20), (-16, -20)); s.fill(p, '#ffffff'); s.dry(blob((-36, -32), (-4, -38), (4, -24), (-20, -22)), '#8a9ab0', much=.8, soft=4); s.line([(27, -50), (38, -47)], 5, '#f0913a', 2); s.fill(oval(21, -52, 2.4, 2.4), '#2b2236', rough=0); s.line([(0, -20), (0, 4)], 3, '#f0913a')


def sea():
    f = Band(*FAR, .6); water(f, 250, 760, '#3f94bc', n=110); f.dry(box(0, 240, 2160, 330), '#f6d29a', ang=0, much=.62, soft=26, a=.8); scatter(f, 5, boat('#fbf1dc', '#fff6e4'), 380, (.3, .5), 121, 120)
    m = Band(*MID, .75); water(m, 470, 800, '#2f86ac', 7, n=70); m.ridge(690, 30, '#f0d9a4', '#f3dfb0', seed=128)
    def d(b, z):
        if z == 0: scatter(b, 16, grass('#b3a85a', 8, 66), 250, (.8, 1.3), 4)
        else: scatter(b, 18, grass('#a89a4e', 9, 80), 560, (1.2, 2), 7); scatter(b, 9, flower('#8a9a50', '#f08a96'), 590, (1.3, 1.8), 8); scatter(b, 6, shell, 700, (1.2, 1.7), 9)
    n = ground('#ecd3a0', '#d3c3a4', '#e3c68e', d)
    s = Sheet(*SET, .8); s.put(300, 1060)            # the lighthouse
    t = poly((-78, 6), (-50, -720), (50, -720), (78, 6)); s.fill(t, '#fff6e8', ang=88); [s.fill(box(-90, y, 90, y + 110), '#d8402f', ang=1, inside=t) for y in (-620, -400, -180)]; s.dry(moved(t, 62, 0), '#7a5a78', ang=88, much=.6, soft=20, inside=t); s.fill(box(-66, -736, 66, -716, 4), '#3a4a68'); s.fill(box(-36, -806, 36, -734, 3), '#fff0a8'); s.dry(oval(0, -770, 120, 90), '#fff0a8', ang=5, much=.65, soft=36, a=.6); s.fill(poly((-50, -802), (0, -860), (50, -802)), '#d8402f'); s.fill(box(-22, -80, 22, 6, 9), '#3a4a68')
    s.put(860, 1060); s.fill(box(-300, -240, 300, 6), '#fbe6c4', ang=88); s.fill(blob((-330, -236), (-250, -330), (0, -420), (250, -330), (330, -236), (0, -226)), '#3f9a9a', ang=10); s.dry(box(-300, -290, 320, -230), '#1f5a68', ang=3, much=.6, soft=14); s.fill(oval(0, -430, 15, 15), '#f6c453')
    [s.fill(blob((x - 38, 4), (x - 38, -130), (x, -180), (x + 38, -130), (x + 38, 4)), '#ffd98a' if x else '#d8573a', ang=88) for x in (-220, -110, 0, 110, 220)]; s.fill(words('SEA HALL', 0, -256, 62), '#fff4d8', rough=.4); s.put(1290, 1060); stop(s, roof=False); s.fill(box(20, -72, 150, -54, 4), '#7b5a42'); s.fill(box(20, -128, 150, -106, 4), '#7b5a42'); [s.fill(box(x, -126, x + 11, 4), '#5b4038') for x in (30, 130)]; return f, m, n, s, sky(['#5f9fc8', '#a9cfd4', '#fbd9a0', '#f8b98a'], sun=(420, 830, 80, '#fff0b8'), clouds='#ffe9cc')


def shell(s): p = blob((-26, 0), (-20, -26), (0, -36), (20, -26), (26, 0), (0, 8)); s.fill(p, '#f7c8b0'); [s.line([(0, 4), (x, -28 + abs(x) * .3)], 2.4, '#c8705a') for x in (-16, -8, 0, 8, 16)]


REGIONS = dict(village=village, mill=mill, lake=lake, houses=houses, town=town, forest=forest, hut=hut, snow=snow, gorge=gorge, tunnel=tunnel, lemon=lemon, harbour=harbour, sea=sea)

if __name__ == '__main__':
    from multiprocessing import Pool
    from PIL import Image
    def one(n):
        f, m, g, s, k = REGIONS[n]()
        im = Image.new('RGBA', (540, 1170)); z = lambda i, w, h: i.image().resize((int(w * .5), int(h * .5)), 1)
        im.alpha_composite(z(k, 1080, 1500), (0, 0))
        im.alpha_composite(z(f, *FAR).crop((0, 0, 540, 360)), (0, 310)); im.alpha_composite(z(m, *MID).crop((0, 0, 540, 400)), (0, 420)); im.alpha_composite(z(g, *NEAR).crop((0, 0, 540, 450)), (0, 720))
        im.alpha_composite(z(s, *SET).crop((0, 0, 540, 575)), (0, 338)); return im.convert('RGB')
    ns = sys.argv[2].split(',') if len(sys.argv) > 2 else list(REGIONS)
    with Pool(4) as p: ims = p.map(one, ns, 1)
    o = Image.new('RGB', (545 * len(ims), 1170))
    for i, im in enumerate(ims): o.paste(im, (545 * i, 0))
    if o.width > 2300: o = o.resize((o.width * 6 // 10, o.height * 6 // 10), 1)
    o.save(sys.argv[1], quality=88)
