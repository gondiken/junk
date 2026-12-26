"""Draws the letters and the stamped signs as distances to their edges, so that the game can wax and dye them at any size.
R is the shape, G the wax lines inside it. usage: stamps.py <Ribeye.ttf> <Andika-Bold.ttf> <assets folder> [picture.png]"""
import math
import sys
import numpy as np
from PIL import Image, ImageDraw, ImageFont
from scipy.ndimage import distance_transform_edt
from pack import tile

K = 4                      # drawing is done this much larger
SPREAD = 10                # pixels of the atlas from full inside to full outside, each way
W, H = 1024, 1536


def sdf(a):
    a = np.asarray(a) > 127
    d = distance_transform_edt(a) - distance_transform_edt(~a)
    h, w = a.shape
    d = d.reshape(h // K, K, w // K, K).mean((1, 3)) / K
    return np.clip(127.5 + d / SPREAD * 127.5, 0, 255).astype(np.uint8)


class Pen:
    """A square drawing board from -1 to 1, y up."""

    def __init__(self, px):
        self.n = px * K
        self.a = Image.new('L', (self.n, self.n))
        self.b = Image.new('L', (self.n, self.n))
        self.da, self.db = ImageDraw.Draw(self.a), ImageDraw.Draw(self.b)
        self.r = 0.86

    def p(self, pts):
        return [((x * self.r + 1) / 2 * self.n, (1 - y * self.r) / 2 * self.n) for x, y in pts]

    def fill(self, pts, v=255, line=False):
        (self.db if line else self.da).polygon(self.p(pts), fill=v)

    def blob(self, x, y, r, v=255, line=False, sy=None):
        self.fill([(x + r * math.cos(t), y + (sy or r) * math.sin(t)) for t in np.linspace(0, 2 * math.pi, 60)], v, line)

    def line(self, pts, w, v=255, line=False, taper=False):
        q = np.array(pts, float)
        n = 160
        s = np.concatenate([[0], np.cumsum(np.hypot(*np.diff(q, axis=0).T))])
        t = np.linspace(0, s[-1], n)
        x, y = np.interp(t, s, q[:, 0]), np.interp(t, s, q[:, 1])
        for i in range(n):
            k = w * (math.sin(math.pi * (0.12 + 0.88 * i / n)) if taper else 1)
            self.blob(x[i], y[i], max(k, 0.012), v, line)


def curve(*pts, n=40):
    """Smooth line through points."""
    p = np.array([pts[0]] + list(pts) + [pts[-1]], float)
    out = []
    for i in range(1, len(p) - 2):
        for t in np.linspace(0, 1, n, endpoint=False):
            a, b, c, d = p[i - 1:i + 3]
            out.append(tuple(0.5 * (2 * b + (c - a) * t + (2 * a - 5 * b + 4 * c - d) * t * t + (3 * b - a - 3 * c + d) * t ** 3)))
    return out + [tuple(p[-2])]


def closed(*pts, n=24):
    p = np.array(pts, float)
    m = len(p)
    out = []
    for i in range(m):
        a, b, c, d = p[(i - 1) % m], p[i], p[(i + 1) % m], p[(i + 2) % m]
        for t in np.linspace(0, 1, n, endpoint=False):
            out.append(tuple(0.5 * (2 * b + (c - a) * t + (2 * a - 5 * b + 4 * c - d) * t * t + (3 * b - a - 3 * c + d) * t ** 3)))
    return out


def arc(x, y, r, a, b, n=60):
    return [(x + r * math.cos(t), y + r * math.sin(t)) for t in np.linspace(math.radians(a), math.radians(b), n)]


def go(d):          # a bellied sail pushing on
    d.fill(curve((-0.62, 0.86), (0.1, 0.62), (0.86, 0.0), (0.1, -0.62), (-0.62, -0.86)) + curve((-0.62, -0.86), (-0.36, 0), (-0.62, 0.86)))
    d.line(curve((-0.36, 0.55), (0.12, 0.34), (0.50, 0.02)), 0.045, line=True)
    d.line(curve((-0.36, -0.55), (0.12, -0.34), (0.50, -0.02)), 0.045, line=True)


def again(d):
    d.line(arc(0, 0, 0.62, 60, 345), 0.15)
    d.fill([(0.18, 0.98), (0.86, 0.60), (0.12, 0.18)])


def cloths(d):      # cloths on a line
    d.line([(-0.98, 0.74), (0, 0.62), (0.98, 0.74)], 0.05)
    for x, h in ((-0.62, 1.25), (0, 1.45), (0.62, 1.15)):
        d.fill([(x - 0.26, 0.62), (x + 0.26, 0.62)] + curve((x + 0.25, 0.62 - h), (x, 0.55 - h), (x - 0.27, 0.62 - h)))
        d.blob(x, 0.25, 0.09, line=True)
        d.line([(x - 0.18, 0.02 - (h - 1.15) * 0.5), (x + 0.18, 0.02 - (h - 1.15) * 0.5)], 0.035, line=True)
        d.line([(x - 0.18, -0.2 - (h - 1.15) * 0.5), (x + 0.18, -0.2 - (h - 1.15) * 0.5)], 0.035, line=True)


def sail(d):
    d.fill(curve((-0.62, -0.62), (-0.1, 0.4), (0.30, 0.98)) + curve((0.30, 0.98), (0.44, 0.1), (0.84, -0.40)) + [(-0.62, -0.62)])
    d.fill(closed((-0.95, -0.62), (0, -0.78), (0.95, -0.60), (0.55, -0.98), (-0.55, -0.98)))
    d.line(curve((-0.3, -0.40), (0.12, -0.1), (0.36, 0.45)), 0.04, line=True)
    d.line(curve((0.0, -0.48), (0.30, -0.25), (0.46, 0.05)), 0.04, line=True)


def pause(d):
    for x in (-0.36, 0.36):
        d.fill(closed((x - 0.2, 0.8), (x + 0.2, 0.8), (x + 0.17, 0), (x + 0.2, -0.8), (x - 0.2, -0.8), (x - 0.17, 0)))


def back(d):
    d.fill(curve((-0.92, 0.0), (-0.45, 0.35), (-0.12, 0.85)) + [(-0.02, 0.30)] + curve((-0.02, 0.30), (0.5, 0.26), (0.95, 0.44)) + curve((0.95, -0.44), (0.5, -0.26), (-0.02, -0.30)) + curve((-0.12, -0.85), (-0.45, -0.35), (-0.92, 0.0)))


def bell(d):        # sound: a horn and what comes out of it
    d.fill([(-0.92, 0.26), (-0.55, 0.26), (0.02, 0.74), (0.02, -0.74), (-0.55, -0.26), (-0.92, -0.26)])
    d.line([(-0.50, 0.16), (-0.50, -0.16)], 0.035, line=True)
    d.line(arc(-0.05, 0, 0.48, -42, 42), 0.075)
    d.line(arc(-0.05, 0, 0.86, -46, 46), 0.075)


def note(d):        # music
    d.blob(-0.45, -0.60, 0.27, sy=0.21)
    d.blob(0.52, -0.42, 0.27, sy=0.21)
    d.line([(-0.24, -0.6), (-0.24, 0.62)], 0.065)
    d.line([(0.73, -0.42), (0.73, 0.82)], 0.065)
    d.fill([(-0.30, 0.72), (0.79, 0.94), (0.79, 0.62), (-0.30, 0.40)])


def buzz(d):        # a trembling leaf
    d.fill(closed((0, 0.85), (0.34, 0.2), (0.22, -0.55), (0, -0.85), (-0.22, -0.55), (-0.34, 0.2)))
    d.line([(0, 0.5), (0, -0.6)], 0.035, line=True)
    for s in (-1, 1):
        d.line(curve((s * 0.58, 0.45), (s * 0.68, 0.1), (s * 0.58, -0.3)), 0.055)
        d.line(curve((s * 0.86, 0.62), (s * 0.98, 0.1), (s * 0.86, -0.45)), 0.055)


def home(d):        # a house under a palm leaf roof
    d.fill([(0, 0.92), (0.98, 0.10), (0.80, -0.06), (-0.80, -0.06), (-0.98, 0.10)])
    d.fill([(-0.66, -0.02), (0.66, -0.02), (0.66, -0.88), (-0.66, -0.88)])
    d.fill([(-0.17, -0.30), (0.17, -0.30), (0.17, -0.90), (-0.17, -0.90)], line=True)
    d.line([(-0.78, 0.0), (0.78, 0.0)], 0.035, line=True)
    for x in (-0.42, 0.42):
        d.blob(x, -0.42, 0.10, line=True)
    for x in (-0.36, 0, 0.36):
        d.line([(x * 0.35, 0.62), (x, 0.16)], 0.03, line=True)


def hull(d):
    d.fill(curve((-0.98, 0.42), (-0.6, 0.0), (0, -0.12), (0.6, 0.0), (0.98, 0.42)) + curve((0.98, 0.42), (0.6, -0.38), (0, -0.52), (-0.6, -0.38), (-0.98, 0.42)))
    d.line(curve((-0.62, -0.16), (0, -0.32), (0.62, -0.16)), 0.045, line=True)


def hat(d):
    d.fill(curve((0, 0.62), (0.45, 0.12), (0.96, -0.32)) + curve((0.96, -0.32), (0, -0.60), (-0.96, -0.32)) + curve((-0.96, -0.32), (-0.45, 0.12), (0, 0.62)))
    d.line(curve((-0.62, -0.20), (0, -0.36), (0.62, -0.20)), 0.04, line=True)
    d.line(curve((-0.34, 0.08), (0, 0.0), (0.34, 0.08)), 0.04, line=True)


def chevron(d):
    d.fill([(-0.95, -0.80), (0, 0.10), (0.95, -0.80), (0.95, -0.05), (0, 0.95), (-0.95, -0.05)])


def finger(d):      # a pressed fingertip in wax
    d.blob(0, 0, 0.66, sy=0.88)
    for r in (0.70, 0.47, 0.24):
        for q in (0, 1):
            pass
        d.line(arc(0, -0.05, 1, 200, -20)[:0] + [(r * 0.75 * math.cos(t), -0.1 + r * math.sin(t)) for t in np.linspace(-0.5, math.pi + 0.5, 50)], 0.04, line=True)


def drop(d):
    d.fill(curve((0, 0.95), (0.18, 0.4), (0.55, -0.25)) + arc(0, -0.38, 0.57, 10, -190) + curve((-0.55, -0.25), (-0.18, 0.4), (0, 0.95)))


def star(d):
    d.fill([((0.95 if i % 2 == 0 else 0.5) * math.cos(math.pi * i / 8), (0.95 if i % 2 == 0 else 0.5) * math.sin(math.pi * i / 8)) for i in range(16)])
    d.blob(0, 0, 0.3, line=True)


def tick(d):
    d.line(curve((-0.75, 0.0), (-0.30, -0.55), (0.80, 0.65)), 0.17)


def people(d):      # rivals: three sails
    for x, y, s in ((-0.45, 0.02, 0.62), (0.45, 0.02, 0.62), (0, -0.2, 0.8)):
        d.fill([(x + p[0] * s, y + p[1] * s) for p in curve((-0.5, -0.9), (-0.05, 0.3), (0.25, 0.95)) + curve((0.25, 0.95), (0.35, 0.0), (0.68, -0.7))])


def fish(d):
    d.fill(closed((0.92, 0.02), (0.55, 0.34), (0.0, 0.42), (-0.42, 0.18), (-0.56, 0.10), (-0.95, 0.52), (-0.80, 0.0), (-0.95, -0.46), (-0.56, -0.08), (-0.40, -0.18), (0.05, -0.38), (0.55, -0.30)))
    d.fill(curve((0.30, 0.36), (0.0, 0.78), (-0.35, 0.62)) + [(-0.2, 0.25)])
    d.fill(curve((0.15, -0.34), (-0.1, -0.66), (-0.3, -0.55)) + [(-0.15, -0.25)])
    for k in range(5):
        x = 0.36 - k * 0.19
        d.line(arc(x - 0.16, 0, 0.27 - k * 0.022, -52, 52), 0.022, line=True)
    d.blob(0.68, 0.10, 0.055, line=True)
    d.line(curve((-0.60, 0.05), (-0.75, 0.20), (-0.88, 0.40)), 0.02, line=True)
    d.line(curve((-0.60, -0.02), (-0.75, -0.16), (-0.88, -0.36)), 0.02, line=True)


def turtle(d):
    d.blob(0, 0, 0.52, sy=0.62)
    d.blob(0, 0.78, 0.17, sy=0.20)
    for s in (-1, 1):
        d.fill(closed((s * 0.36, 0.42), (s * 0.72, 0.62), (s * 0.96, 0.22), (s * 0.90, 0.10), (s * 0.66, 0.30), (s * 0.44, 0.20)))
        d.fill(closed((s * 0.34, -0.42), (s * 0.56, -0.62), (s * 0.60, -0.90), (s * 0.40, -0.84), (s * 0.20, -0.56)))
    hexa = [(0.21 * math.cos(math.radians(60 * i)), 0.24 * math.sin(math.radians(60 * i))) for i in range(7)]
    d.line(hexa, 0.022, line=True)
    for i in range(6):
        c, s = math.cos(math.radians(60 * i)), math.sin(math.radians(60 * i))
        d.line([(0.21 * c, 0.24 * s), (0.44 * c, 0.53 * s)], 0.022, line=True)
    d.line([(0.43 * math.cos(t), 0.52 * math.sin(t)) for t in np.linspace(0, 2 * math.pi, 60)], 0.022, line=True)


def ray(d):
    d.fill(closed((0, 0.62), (0.22, 0.52), (0.95, 0.05), (0.50, -0.05), (0.16, -0.36), (0, -0.42), (-0.16, -0.36), (-0.50, -0.05), (-0.95, 0.05), (-0.22, 0.52)))
    d.line(curve((0, -0.38), (0.05, -0.65), (-0.04, -0.95)), 0.035)
    for s in (-1, 1):
        d.line(curve((s * 0.10, 0.40), (s * 0.36, 0.16), (s * 0.70, 0.07)), 0.022, line=True)
        d.line(curve((s * 0.06, 0.22), (s * 0.22, 0.02), (s * 0.42, -0.02)), 0.022, line=True)
        d.blob(s * 0.13, 0.47, 0.035, line=True)
    for k in range(4):
        d.blob(0, 0.18 - k * 0.13, 0.03, line=True)


def lotus(d):
    for t, L in ((1.35, 0.9), (-1.35, 0.9), (0.9, 1.0), (-0.9, 1.0), (0.45, 1.1), (-0.45, 1.1), (0, 1.2)):
        q = [(L * s, 0.24 * math.sin(math.pi * s ** 0.75)) for s in np.linspace(0, 1, 30)]
        q = q + [(a, -b) for a, b in q[::-1]]
        c, s = math.cos(math.pi / 2 - t), math.sin(math.pi / 2 - t)
        pts = [(a * c - b * s, -0.45 + a * s + b * c) for a, b in q]
        d.fill(pts, 0, True)
        d.fill(pts)
        d.line(pts, 0.02, line=True)


def bird(d):        # a heron in flight, seen from above
    d.fill(closed((0.02, 0.92), (0.08, 0.55), (0.13, 0.30), (0.45, 0.42), (0.95, 0.10), (0.60, 0.08), (0.42, -0.02), (0.14, -0.06), (0.10, -0.45), (0.22, -0.90), (0, -0.72), (-0.22, -0.90), (-0.10, -0.45), (-0.14, -0.06), (-0.42, -0.02), (-0.60, 0.08), (-0.95, 0.10), (-0.45, 0.42), (-0.13, 0.30), (-0.08, 0.55), n=12))
    for s in (-1, 1):
        for k in range(4):
            d.line([(s * (0.22 + k * 0.15), 0.26 - k * 0.02), (s * (0.24 + k * 0.17), 0.05 + k * 0.025)], 0.02, line=True)
    d.line([(0, 0.30), (0, -0.55)], 0.02, line=True)


def seal(d):        # a stamped sun, the ground of every button
    n = 20
    d.fill([((0.86 + 0.12 * abs(math.cos(n * t / 2)) ** 0.7) * math.cos(t), (0.86 + 0.12 * abs(math.cos(n * t / 2)) ** 0.7) * math.sin(t)) for t in np.linspace(0, 2 * math.pi, 400)])
    for i in range(n):
        t = 2 * math.pi * (i + 0.0) / n
        d.blob(0.84 * math.cos(t), 0.84 * math.sin(t), 0.035, line=True)
    d.line(arc(0, 0, 0.70, 0, 360, 200), 0.022, line=True)


def shell(d):       # the coach's back, seen from above
    d.fill(closed((0, 0.98), (0.50, 0.80), (0.78, 0.25), (0.72, -0.40), (0.34, -0.88), (0, -0.98), (-0.34, -0.88), (-0.72, -0.40), (-0.78, 0.25), (-0.50, 0.80)))
    rim = closed((0, 0.80), (0.40, 0.66), (0.61, 0.22), (0.56, -0.34), (0.27, -0.72), (0, -0.80), (-0.27, -0.72), (-0.56, -0.34), (-0.61, 0.22), (-0.40, 0.66))
    d.line(rim + rim[:1], 0.030, line=True)
    row = [(0, 0.56), (0, 0.10), (0, -0.36)]
    for x, y in row:
        h = [(x + 0.25 * math.cos(math.radians(60 * i)), y + 0.235 * math.sin(math.radians(60 * i))) for i in range(7)]
        d.line(h, 0.026, line=True)
        d.blob(x, y, 0.055, line=True)
    for s in (-1, 1):
        for y, x1, y1 in ((0.33, 0.57, 0.40), (-0.13, 0.62, -0.08), (-0.56, 0.38, -0.60)):
            d.line([(s * 0.13, y), (s * 0.25, y), (s * x1, y1)], 0.024, line=True)
            d.blob(s * 0.42, y - 0.20 if y > 0 else y + 0.22, 0.04, line=True)
    for i in range(22):
        t = 2 * math.pi * i / 22
        d.line([(0.63 * math.sin(t) * 1.05, 0.80 * math.cos(t) * 1.03), (0.70 * math.sin(t) * 1.08, 0.89 * math.cos(t) * 1.05)], 0.018, line=True)


def flipper(d):     # a front one, from the shoulder at the left to its tip
    d.fill(closed((-0.92, 0.10), (-0.40, 0.42), (0.30, 0.30), (0.95, -0.42), (0.55, -0.30), (0.05, -0.16), (-0.50, -0.28), (-0.92, -0.20)))
    for k, (x, y) in enumerate(((-0.62, 0.05), (-0.34, 0.14), (-0.05, 0.13), (0.23, 0.06), (0.48, -0.10))):
        d.blob(x, y, 0.085 - k * 0.010, line=True)


def paddle(d):      # a hind one
    d.fill(closed((-0.85, 0.16), (-0.2, 0.34), (0.55, 0.36), (0.88, 0.02), (0.50, -0.26), (-0.2, -0.24), (-0.85, -0.14)))
    for x, y in ((-0.45, 0.02), (-0.10, 0.06), (0.25, 0.07)):
        d.blob(x, y, 0.075, line=True)


def face(d):        # its head from above, the eyes at the sides
    d.fill(closed((0, 0.95), (0.40, 0.72), (0.56, 0.25), (0.46, -0.35), (0.40, -0.95), (-0.40, -0.95), (-0.46, -0.35), (-0.56, 0.25), (-0.40, 0.72)))
    for s in (-1, 1):
        d.line(curve((s * 0.10, -0.20), (s * 0.20, 0.10), (s * 0.12, 0.42)), 0.028, line=True)
        d.blob(s * 0.22, -0.60, 0.07, line=True)
    d.blob(0, -0.42, 0.07, line=True)
    for s in (-1, 1):
        d.blob(s * 0.09, 0.78, 0.03, line=True)


def seal2(d):       # a plain round stamp
    d.blob(0, 0, 0.98)


# Atlas places are counted by the order here: only add at the end. The name is what the game asks for.
SMALL = [go, again, cloths, sail, pause, back, bell, note, buzz, home, hull, hat, chevron, finger, drop, star, tick, people]
LARGE = [fish, turtle, ray, lotus, bird, seal]
PARTS = [shell, flipper, paddle, face, seal2]
PRINT = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789.,-+/!?:'"
CHARS = 'ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789.,-+/'


def main():
    r, g = np.zeros((H, W), np.uint8), np.zeros((H, W), np.uint8)
    lines = []
    f = ImageFont.truetype(sys.argv[1], 64 * K)
    x = y = 0
    row = 88
    for c in CHARS:
        l, t, rr, b = f.getbbox(c, anchor='ls')
        w = (int((rr - l) / K) + 2 * SPREAD + 3) // 1
        if x + w > W:
            x, y = 0, y + row
        im = Image.new('L', (w * K, row * K))
        ImageDraw.Draw(im).text((SPREAD * K - l, 60 * K), c, font=f, fill=255, anchor='ls')
        r[y:y + row, x:x + w] = sdf(im)
        # name, place in the atlas, offset of the pen, advance; in units of the letter height 64
        lines.append('%s %d %d %d %d %.3f %.3f' % (c, x, y, w, row, (SPREAD - l / K) / 64, f.getlength(c) / K / 64))
        x += w
    y += row
    x = 0
    for fn, px in [(q, 112) for q in SMALL] + [(q, 170) for q in LARGE]:
        if x + px > W:
            x, y = 0, y + last
        d = Pen(px)
        fn(d)
        r[y:y + px, x:x + px] = sdf(d.a)
        g[y:y + px, x:x + px] = sdf(d.b)
        lines.append('@%s %d %d %d %d 0 0' % (fn.__name__, x, y, px, px))
        x += px
        last = px
    # The plain print for everything that has to be read, under names that begin with ~, in units of its letter height 48.
    f = ImageFont.truetype(sys.argv[2], 48 * K)
    x, y, row = 0, y + last, 72
    for c in PRINT:
        l, t, rr, b = f.getbbox(c, anchor='ls')
        w = int((rr - l) / K) + 2 * SPREAD + 3
        if x + w > W:
            x, y = 0, y + row
        im = Image.new('L', (w * K, row * K))
        ImageDraw.Draw(im).text((SPREAD * K - l, 49 * K), c, font=f, fill=255, anchor='ls')
        r[y:y + row, x:x + w] = sdf(im)
        lines.append('~%s %d %d %d %d %.3f %.3f' % (c, x, y, w, row, (SPREAD - l / K) / 48, f.getlength(c) / K / 48))
        x += w
    x, y = 0, y + row
    for fn, px in [(q, 124) for q in PARTS]:
        d = Pen(px)
        fn(d)
        r[y:y + px, x:x + px] = sdf(d.a)
        g[y:y + px, x:x + px] = sdf(d.b)
        lines.append('@%s %d %d %d %d 0 0' % (fn.__name__, x, y, px, px))
        x += px
    last = 124
    assert y + last <= H, (y, last)
    a = np.stack([r, g, np.zeros_like(r), np.zeros_like(r)], -1)
    tile(sys.argv[3] + '/stamps.bin', a[None])
    open(sys.argv[3] + '/stamps.txt', 'w').write('\n'.join(lines) + '\n')
    if len(sys.argv) > 4:
        Image.fromarray(np.stack([(r > 127) * 90 + (r > 127) * (g > 127) * 160, r // 2, (r > 127) * 60], -1).astype(np.uint8)).save(sys.argv[4])


main()
