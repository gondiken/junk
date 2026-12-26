"""Engraves the sheets of bone that stand behind each rink: only lines, as on a whaler's scrimshaw.
usage: views.py ASSETS_DIR [name ...]"""
import sys
import numpy as np
from PIL import Image, ImageDraw
from scipy.ndimage import gaussian_filter

W, H, S = 2048, 512, 2
OUT = sys.argv[1]


class Sheet:
    def __init__(self, seed):
        self.im = Image.new('L', (W * S, H * S), 0)
        self.d = ImageDraw.Draw(self.im)
        self.r = np.random.default_rng(seed)

    def line(self, p, w=1.6, ink=230):
        """A cut that swells and thins; wraps round the sheet's ends."""
        p = np.asarray(p, float)
        for o in (-W, 0, W):
            q = p + (o, 0)
            if q[:, 0].max() < -20 or q[:, 0].min() > W + 20:
                continue
            for i in range(len(q) - 1):
                k = 0.75 + 0.35 * np.sin(i * 0.7 + p[0][0])
                self.d.line([tuple(q[i] * S), tuple(q[i + 1] * S)], fill=int(ink), width=max(1, int(round(w * 1.35 * k * S))))

    def clear(self, p):
        """Scrapes a shape clean, so that near things stand before far ones."""
        for o in (-W, 0, W):
            self.d.polygon([((x + o) * S, y * S) for x, y in p], fill=0)

    def hatch(self, inside, x0, y0, x1, y1, gap, slope, ink=170, w=1.1, broken=0.12):
        """Rows of short parallel cuts wherever inside(x, y) says so."""
        n = int((x1 - x0 + abs((y1 - y0) * slope)) / gap)
        for i in range(n):
            x = x0 - max(0, (y1 - y0) * slope) + i * gap
            pts = []
            for y in np.arange(y0, y1, 5.0):
                a = x + (y - y0) * slope + self.r.normal(0, 0.35)
                if x0 <= a <= x1 and inside(a, y) and self.r.random() > broken:
                    pts.append((a, y))
                else:
                    if len(pts) > 1:
                        self.line(pts, w, ink)
                    pts = []
            if len(pts) > 1:
                self.line(pts, w, ink)

    def ridge(self, y, high, seed, rough=1.0):
        r = np.random.default_rng(seed)
        x = np.arange(0, W + 1, 8)
        h = np.zeros(len(x))
        for k in range(1, 16):
            h += r.normal() * np.sin(2 * np.pi * k * x / W + r.random() * 6.28) / k ** (1.5 / rough)
        h = (h - h.min()) / (h.max() - h.min())
        return x, y - high * h

    def hills(self, y, high, seed, rough=1.0, gap=9, ink=150, slope=0.5, foot=None):
        x, t = self.ridge(y, high, seed, rough)
        foot = foot or H
        self.clear([(a, b) for a, b in zip(x, t)] + [(W, foot), (0, foot)])
        self.line(list(zip(x, t)), 2.4)
        f = lambda a: np.interp(a % W, x, t)
        g = np.gradient(t)
        steep = lambda a: np.interp(a % W, x, g)
        self.hatch(lambda a, b: f(a) + 3 < b < f(a) + 8 + 60 * np.clip(steep(a) * 0.35 + 0.35, 0, 1.2), 0, y - high, W, min(foot, y + 40), gap, slope, ink)
        return f

    def pine(self, x, y, h):
        self.clear([(x - h * 0.24, y), (x, y - h), (x + h * 0.24, y)])
        self.line([(x, y), (x, y - h)], 2.0)
        n = int(h / 7)
        for i in range(n):
            t = i / n
            w = h * 0.26 * (1 - t) ** 0.8 * (0.8 + 0.3 * self.r.random())
            yy = y - h * 0.10 - h * 0.86 * t
            for s in (-1, 1):
                self.line([(x, yy - w * 0.30), (x + s * w * 0.6, yy), (x + s * w, yy + w * 0.12)], 1.7)
                if s > 0:
                    self.line([(x, yy - w * 0.2), (x + s * w * 0.75, yy + w * 0.16)], 1.2, 190)

    def sky(self, y0, y1, seed=1):
        """Long clouds in curling lines."""
        r = np.random.default_rng(seed)
        for _ in range(9):
            x, y, l = r.random() * W, y0 + (y1 - y0) * r.random(), 140 + 240 * r.random()
            for k in range(4):
                t = np.linspace(0, 1, 40)
                yy = y + k * 9 - 16 * np.sin(np.pi * t) * (1 - k * 0.2) + 3 * np.sin(t * 25 + k)
                self.line(np.stack([x + l * (t * (1 - 0.13 * k) + 0.06 * k), yy], 1), 1.3, 120)
            t = np.linspace(0, 4.6, 26)
            self.line(np.stack([x + l + 16 * (1 - t / 6) * np.sin(t), y + 14 - 16 * (1 - t / 6) * np.cos(t)], 1), 1.3, 130)

    def sun(self, x, y, r):
        t = np.linspace(0, 2 * np.pi, 60)
        for k in (1, 0.86):
            self.line(np.stack([x + r * k * np.cos(t), y + r * k * np.sin(t)], 1), 2.2)
        for i in range(28):
            a = 2 * np.pi * i / 28
            l = 1.55 if i % 2 else 1.32
            self.line([(x + r * 1.12 * np.cos(a), y + r * 1.12 * np.sin(a)), (x + r * l * np.cos(a), y + r * l * np.sin(a))], 1.8)

    def moon(self, x, y, r):
        t = np.linspace(0.5, 2 * np.pi - 0.5, 60)
        self.line(np.stack([x + r * np.cos(t), y + r * np.sin(t)], 1), 2.4)
        self.line(np.stack([x + r * 0.42 + r * 0.72 * np.cos(t), y + r * 0.72 * np.sin(t)], 1), 2.0)
        for _ in range(60):
            a, b = self.r.random() * W, 20 + 230 * self.r.random()
            q = 2 + 3 * self.r.random()
            self.line([(a - q, b), (a + q, b)], 1.1, 170)
            self.line([(a, b - q), (a, b + q)], 1.1, 170)

    def box(self, x, y, w, h, roof=0.6, doors=True, lean=0.5):
        self.clear([(x, y), (x, y - h), (x + w / 2, y - h - w * roof), (x + w, y - h), (x + w, y)])
        self.line([(x, y), (x, y - h), (x + w / 2, y - h - w * roof), (x + w, y - h), (x + w, y)], 2.4)
        self.line([(x, y - h), (x + w, y - h)], 1.8)
        self.hatch(lambda a, b: True, x + w * 0.55, y - h, x + w, y, 5, 0.0, 170, 1.1)
        for i in range(1, 5):
            t = i / 5
            self.line([(x + w / 2 * t, y - h - w * roof * t), (x + w - w / 2 * t, y - h - w * roof * t)], 1.1, 170)
        if doors:
            self.line([(x + w * 0.2, y), (x + w * 0.2, y - h * 0.55), (x + w * 0.4, y - h * 0.55), (x + w * 0.4, y)], 1.9)

    def save(self, name):
        a = np.asarray(self.im.resize((W, H), Image.LANCZOS), np.float32)
        z = np.zeros((H, W), np.uint8)
        Image.fromarray(np.stack([a.astype(np.uint8), z, z, z + 255], -1), 'RGBA').save('%s/%s.png' % (OUT, name))


def mill():
    s = Sheet(1)
    s.sky(30, 190, 2)
    s.sun(560, 150, 48)
    s.hills(330, 120, 4, 1.0, 10, 130)
    f = s.hills(385, 80, 5, 1.0, 9, 160)
    for x in np.arange(0, W, 58):
        x = x + s.r.normal(0, 18)
        if not 880 < x < 1220:
            s.pine(x, f(x) + 26, 46 + 44 * s.r.random())
    # The mill with its four sails.
    x, y = 1040, f(1040) + 34
    s.clear([(x - 44, y), (x - 27, y - 150), (x + 27, y - 150), (x + 44, y)])
    s.line([(x - 44, y), (x - 27, y - 150), (x, y - 180), (x + 27, y - 150), (x + 44, y)], 2.6)
    s.hatch(lambda a, b: a < x + 44 - 17 * (y - b) / 150, x + 4, y - 150, x + 44, y, 6, 0.0, 170)
    for k in range(4):
        a = 0.5 + k * np.pi / 2
        d, n = np.array([np.cos(a), np.sin(a)]), np.array([-np.sin(a), np.cos(a)])
        c = np.array([x, y - 150])
        s.line([c, c + d * 118], 2.4)
        s.line([c + d * 22 + n * 24, c + d * 118 + n * 24], 1.8)
        for t in np.linspace(22, 118, 11):
            s.line([c + d * t, c + d * t + n * 24], 1.3)
    s.box(1110, f(1130) + 32, 84, 40)
    s.box(330, f(350) + 30, 74, 36)
    s.box(1640, f(1660) + 30, 90, 40)
    s.hills(455, 34, 8, 0.8, 11, 110)
    s.save('mill')


def canal():
    s = Sheet(2)
    s.sky(30, 170, 5)
    s.hills(350, 30, 3, 0.7, 12, 110)
    x = -10
    while x < W - 20:
        # Gabled town houses shoulder to shoulder, and two church towers.
        w, h = 52 + 40 * s.r.random(), 90 + 85 * s.r.random()
        s.box(x, 440, w, h, 0.45 + 0.4 * s.r.random(), True)
        for r in range(int(h // 34)):
            for c in range(2):
                a, b = x + w * (0.18 + 0.40 * c), 440 - h + 12 + r * 30
                if b < 440 - h * 0.6:
                    s.line([(a, b), (a + w * 0.2, b), (a + w * 0.2, b + 16), (a, b + 16), (a, b)], 1.5)
        x += w
    for x in (520, 1500):
        s.box(x, 440, 62, 240, 1.5, False)
        s.line([(x + 31, 440 - 240 - 93), (x + 31, 440 - 240 - 125)], 2.2)
        s.line([(x + 21, 440 - 240 - 112), (x + 41, 440 - 240 - 112)], 2.2)
    s.hills(470, 16, 8, 0.8, 12, 110)
    s.save('canal')


def reeds():
    s = Sheet(3)
    s.sky(30, 220, 8)
    s.sun(1500, 200, 60)
    s.hills(340, 60, 12, 0.9, 10, 130)
    s.hills(390, 40, 14, 0.8, 10, 140)
    for g in range(3):
        # Geese on their way south.
        cx, cy = 300 + g * 560, 90 + 50 * (g % 2)
        for i in range(-4, 5):
            x, y, q = cx + abs(i) * 30, cy + i * 13, 11
            s.line([(x - q, y - q * 0.7), (x - q * 0.3, y), (x + q * 1.1, y - 2)], 2.0)
            s.line([(x - q * 0.3, y), (x + q * 0.3, y - q * 0.9)], 1.8)
    for _ in range(420):
        x, h = s.r.random() * W, 70 + 130 * s.r.random()
        y, b = 480, s.r.normal(12, 14)
        p = [(x + b * t ** 2, y - h * t) for t in np.linspace(0, 1, 7)]
        s.line(p, 1.8)
        if s.r.random() < 0.4:
            s.line([p[-2], p[-1]], 7, 240)
        else:
            s.line([p[4], (p[4][0] + 22, p[4][1] - 8), (p[4][0] + 34, p[4][1] + 8)], 1.4)
    s.save('reeds')


def harbour():
    s = Sheet(4)
    s.sky(20, 120, 9)
    s.hills(330, 90, 21, 1.2, 9, 130)
    for i in range(26):
        y = 340 + i * 5
        x = s.r.random() * W
        s.line([(x + t * 200, y + 3 * np.sin(t * 9)) for t in np.linspace(0, 1, 14)], 1.2, 130)
    for x, k in ((200, 1.0), (760, 1.25), (1330, 0.9), (1780, 1.1)):
        # A longship frozen in, sail furled, shields along the side.
        y = 450
        q = lambda a, b: (x + a * k, y + b * k)
        hull = [q(-120, -64), q(-108, -30), q(-80, -6), q(0, 4), q(80, -6), q(108, -30), q(120, -64), q(84, -34), q(0, -26), q(-84, -34)]
        s.clear(hull)
        s.line(hull + [hull[0]], 2.4)
        for e in (0.35, 0.7):
            s.line([q(a, -26 * (1 - e) + 4 * e - 8 * (a / 100) ** 2 * (1 - e) * 1.4) for a in np.linspace(-95, 95, 16)], 1.3, 180)
        for sx in (-1, 1):
            t = np.linspace(0, 5, 22)
            s.line([q(sx * (120 - (13 - 2 * a) * np.sin(a)), -64 - 13 + (13 - 2 * a) * np.cos(a)) for a in t], 2.2)
        s.line([q(0, -26), q(0, -190)], 3.0)
        s.line([q(-70, -170), q(70, -170)], 4.5)
        s.line([q(0, -190), q(-112, -50)], 1.2, 170)
        s.line([q(0, -190), q(112, -50)], 1.2, 170)
        for i in range(8):
            c = q(-70 + 20 * i, -30 + 0.0 * i)
            t = np.linspace(0, 6.3, 16)
            s.clear([(c[0] + 9 * k * np.cos(a), c[1] + 9 * k * np.sin(a)) for a in t])
            s.line([(c[0] + 9 * k * np.cos(a), c[1] + 9 * k * np.sin(a)) for a in t], 1.9)
            s.line([(c[0] - 2, c[1]), (c[0] + 2, c[1])], 3)
    s.hills(485, 14, 28, 0.8, 11, 110)
    s.save('harbour')


def glacier():
    s = Sheet(5)
    s.sky(20, 110, 13)
    s.hills(330, 270, 31, 1.55, 8, 150, 0.8)
    s.hills(390, 190, 36, 1.45, 7, 180, 0.9)
    f = s.hills(430, 90, 38, 1.2, 9, 150, 0.6)
    for i in range(46):
        # Seracs: broken blocks of the glacier's edge.
        x, w, h = i * W / 46, 26 + 26 * s.r.random(), 30 + 60 * s.r.random()
        y = 486
        p = [(x, y), (x + w * 0.1, y - h), (x + w * 0.6, y - h * 1.15), (x + w, y - h * 0.8), (x + w * 1.05, y)]
        s.clear(p)
        s.line(p, 2.2)
        s.line([(x + w * 0.6, y - h * 1.15), (x + w * 0.62, y)], 1.6)
        s.hatch(lambda a, b: b > y - h * 0.8, x + w * 0.62, y - h, x + w, y, 5, 0.0, 170)
    s.save('glacier')


def castle():
    s = Sheet(6)
    s.moon(620, 120, 58)
    s.hills(360, 110, 41, 1.2, 9, 130)
    s.hills(420, 50, 44, 1.0, 9, 150)
    y = 440

    def tower(x, w, h, spire):
        s.clear([(x, y), (x, y - h), (x + w / 2, y - h - spire), (x + w, y - h), (x + w, y)])
        s.line([(x, y), (x, y - h), (x + w, y - h), (x + w, y)], 2.4)
        s.hatch(lambda a, b: True, x + w * 0.58, y - h, x + w, y, 5, 0, 180)
        for r in range(int(h // 14)):
            for c in range(3):
                a = x + w * (0.08 + 0.17 * c) + (r % 2) * 5
                s.line([(a, y - r * 14 - 6), (a + w * 0.12, y - r * 14 - 6)], 1.1, 150)
        if spire:
            s.line([(x - 6, y - h), (x + w / 2, y - h - spire), (x + w + 6, y - h), (x - 6, y - h)], 2.4)
            s.hatch(lambda a, b: abs(a - x - w / 2) < (b - y + h + spire) / spire * w / 2, x + w / 2, y - h - spire, x + w + 6, y - h, 5, 0.12, 190)
            f = y - h - spire
            s.line([(x + w / 2, f), (x + w / 2, f - 26)], 2)
            s.line([(x + w / 2, f - 26), (x + w / 2 + 26, f - 20), (x + w / 2, f - 13)], 2)
        else:
            for c in range(5):
                a = x + w * c / 5
                s.line([(a, y - h), (a, y - h - 10), (a + w / 10, y - h - 10), (a + w / 10, y - h)], 2)
        for r in range(2):
            a, b = x + w * 0.42, y - h * (0.45 + 0.3 * r)
            s.line([(a, b), (a, b - 16)], 6)
    for c in (1040, 1040 + W // 2):
        for x, w, h, p in ((-230, 60, 130, 80), (180, 60, 140, 80), (-170, 350, 84, 0), (-110, 74, 190, 100), (60, 74, 200, 100), (-32, 92, 250, 130)):
            tower(c + x, w, h, p)
    s.hills(484, 26, 48, 0.9, 10, 120)
    s.save('castle')


ALL = {'mill': mill, 'canal': canal, 'reeds': reeds, 'harbour': harbour, 'glacier': glacier, 'castle': castle}
for n in sys.argv[2:] or ALL:
    ALL[n]()
