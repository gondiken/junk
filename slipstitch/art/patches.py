"""Sews the lettering, the badges and the small parts of the menus, and packs them into one sheet."""
import math
import sys
import numpy as np
from PIL import Image, ImageDraw, ImageFont
from scipy.ndimage import distance_transform_edt, gaussian_filter, grey_dilation
from needle import dye, fill, hexc, sew, weave

Z1 = np.zeros((1, 1), np.float32)


class Piece:
    """Cloth to sew on: a colour picture and how much of it is there."""

    def __init__(self, w, h):
        self.w, self.h = w, h
        self.img = np.zeros((h, w, 3), np.float32)
        self.a = np.zeros((h, w), np.float32)

    def mask(self, draw, k=3):
        im = Image.new('L', (self.w * k, self.h * k), 0)
        draw(ImageDraw.Draw(im), k)
        return np.asarray(im.resize((self.w, self.h), Image.BOX)).astype(np.float32) / 255

    def sew(self, m, col, w=4.2, ang=None, L=26, vary=0.05, seed=1, shade=0.20, raise_=True, light=1.12):
        """Fills an area. ang None: threads run straight across the shape, as in satin stitch."""
        on = m > 0.5
        if not on.any():
            return
        if raise_:  # a little shadow round what is sewn on top
            sh = gaussian_filter(m, 3.0)
            sh = np.roll(np.roll(sh, 2, 0), 2, 1) * 0.42 * (self.a > 0)
            self.img *= (1 - sh)[..., None]
        ids = on.astype(np.int32)
        d = distance_transform_edt(on)
        if ang is None:
            s = gaussian_filter(np.where(on, d, 0), 1.6)
            gy, gx = np.gradient(s)
            # smooth directions, not signs
            c2, s2 = gaussian_filter(gx * gx - gy * gy, 4), gaussian_filter(2 * gx * gy, 4)
            a = 0.5 * np.arctan2(s2, c2)
            r = grey_dilation(d, size=(9, 9))
            r = gaussian_filter(r, 3)
            ln = np.clip(r * 2.3, 7, 60)
        else:
            a, ln = np.broadcast_to(ang, on.shape), np.full(on.shape, float(L))
        # stitches may only start on the shape
        base = np.where(on, 1.0, 0.0)
        c = hexc(col) if isinstance(col, str) else col
        colour = np.broadcast_to(c, on.shape + (3,)) * light if np.ndim(c) == 1 else c * light
        flat = colour * 0.80
        self.img += (flat - self.img) * m[..., None]
        st = np.concatenate([fill(ids, a, np.where(on, ln, 0), w, seed), fill(ids, a, np.where(on, ln, 0), w, seed + 9)])
        sew(self.img, Z1, dye(st, colour.astype(np.float32), vary, seed), shade=shade)
        self.a = np.maximum(self.a, np.clip(gaussian_filter(m, 0.7) * 1.25, 0, 1))
        dd = distance_transform_edt(~on)
        self.a = np.maximum(self.a, np.clip(1.8 - dd, 0, 1) * 0.9)

    def rim(self, m, col, w=5.0, reach=13, seed=5):
        """The thick overlocked edge of a badge."""
        on = m > 0.5
        d = distance_transform_edt(on) - distance_transform_edt(~on)
        s = gaussian_filter(d, 2.5)
        gy, gx = np.gradient(s)
        edge = (np.abs(d - reach * 0.42) < 0.8)
        yy, xx = np.nonzero(edge)
        rng = np.random.default_rng(seed)
        o = np.argsort(np.arctan2(yy - self.h / 2, xx - self.w / 2))
        yy, xx = yy[o], xx[o]
        keep = [0]
        for i in range(1, len(yy)):
            if math.hypot(yy[i] - yy[keep[-1]], xx[i] - xx[keep[-1]]) > w * 0.74:
                keep.append(i)
        c = hexc(col)
        st = []
        for i in keep:
            n = np.array([gx[yy[i], xx[i]], gy[yy[i], xx[i]]])
            n /= np.linalg.norm(n) + 1e-6
            n = n * math.cos(0.32) + np.array([-n[1], n[0]]) * math.sin(0.32)
            k = 1.10 * (1 + rng.normal(0, 0.04))
            st.append([xx[i] + 0.5 - n[0] * reach * 0.62, yy[i] + 0.5 - n[1] * reach * 0.62, xx[i] + 0.5 + n[0] * reach * 0.5,
                       yy[i] + 0.5 + n[1] * reach * 0.5, w * 1.18, *(c * k)])
        sew(self.img, Z1, np.array(st, np.float32), shade=0.4)
        self.a = np.maximum(self.a, np.clip(d + reach * 0.32, 0, 1))

    def rgba(self):
        return (np.clip(np.dstack([self.img, self.a]), 0, 1) * 255 + 0.5).astype(np.uint8)


def poly(p, *pts):
    return p.mask(lambda d, k: d.polygon([(x * k, y * k) for x, y in pts], fill=255))


def disc(p, x, y, r, r2=None):
    r2 = r2 or r
    return p.mask(lambda d, k: d.ellipse([(x - r) * k, (y - r2) * k, (x + r) * k, (y + r2) * k], fill=255))


def line(p, pts, w):
    def f(d, k):
        q = [(x * k, y * k) for x, y in pts]
        d.line(q, fill=255, width=int(w * k), joint='curve')
        for x, y in (q[0], q[-1]):
            d.ellipse([x - w * k / 2, y - w * k / 2, x + w * k / 2, y + w * k / 2], fill=255)
    return p.mask(f)


def arc(p, x, y, r, a0, a1, w):
    n = 40
    return line(p, [(x + r * math.cos(a0 + (a1 - a0) * i / n), y + r * math.sin(a0 + (a1 - a0) * i / n)) for i in range(n + 1)], w)


S = 240
C = S / 2


def round_badge(ground, rim, ang=0.5, shape=None):
    p = Piece(S, S)
    m = disc(p, C, C, C - 13) if shape is None else shape(p)
    p.sew(m, ground, w=4.2, ang=ang, L=34, vary=0.045, raise_=False)
    p.rim(m, rim)
    return p


def scurve(x0, y0, x1, y1, amp, turns, n=60):
    return [(x0 + (x1 - x0) * i / n + amp * math.sin(i / n * math.pi * 2 * turns) * (0.45 + 0.55 * i / n), y0 + (y1 - y0) * i / n) for i in range(n + 1)]


INK, CREAM, RED, GOLD, TEAL, SKY, SNOW, NAVY, ROSE, GREEN = '2a3350', 'f8eed8', 'dc4630', 'f2b93c', '2b8a90', '8fbcd4', 'fbf7ee', '27375f', 'e58a92', '3f8a5c'


def peaks(p):
    p.sew(poly(p, (34, 176), (92, 76), (128, 130), (146, 102), (206, 176), (196, 190), (46, 190)), 'c9d8e6', ang=1.1)
    p.sew(poly(p, (92, 74), (122, 128), (104, 116), (92, 130), (80, 114), (66, 122)), SNOW, ang=1.25)
    p.sew(poly(p, (92, 76), (128, 132), (150, 190), (104, 190), (100, 130)), '7f9cc0', ang=0.9)
    p.sew(poly(p, (146, 96), (206, 176), (196, 190), (156, 190)), '7f9cc0', ang=0.9)
    p.sew(poly(p, (92, 74), (118, 120), (104, 114), (98, 126)), 'dfe9f2', ang=0.9)


def flag(p, x, y, s=1.0, col=RED):
    p.sew(line(p, [(x, y), (x, y + 74 * s)], 7 * s), INK)
    p.sew(poly(p, (x + 3, y), (x + 52 * s, y + 17 * s), (x + 3, y + 36 * s)), col, ang=math.pi / 2)


def b_race():
    p = round_badge('4f9fc0', RED, 0.1)
    peaks(p)
    flag(p, 92, 34, 0.55)
    return p


def b_free():
    p = round_badge('f4ead6', TEAL, 1.2)
    pts = scurve(150, 34, 104, 200, 40, 1.15)
    p.sew(line(p, [(x - 9, y) for x, y in pts], 9), RED)
    p.sew(line(p, [(x + 9, y) for x, y in pts], 9), RED)
    for x, y, h in ((58, 60, 54), (188, 118, 58), (52, 134, 44)):
        fir(p, x, y, h)
    return p


def fir(p, x, y, h, col=TEAL):
    for i, (a, b, w) in enumerate(((0.44, 1.0, 0.36), (0.2, 0.68, 0.29), (0.0, 0.40, 0.21))):
        p.sew(poly(p, (x, y + h * a), (x + h * w, y + h * b), (x - h * w, y + h * b)), col, ang=1.4)


def jacket(p, col=RED, band=CREAM, x=0, y=0):
    q = lambda *pts: poly(p, *[(a + x, b + y) for a, b in pts])
    p.sew(q((84, 62), (156, 62), (212, 140), (182, 160), (162, 128), (162, 190), (78, 190), (78, 128), (58, 160), (28, 140)), col, ang=0.05)
    p.sew(q((78, 118), (162, 118), (162, 142), (78, 142)), band, ang=1.57)
    p.sew(q((96, 46), (144, 46), (150, 68), (120, 80), (90, 68)), band, ang=1.57)
    p.sew(line(p, [(120 + x, 80 + y), (120 + x, 188 + y)], 5), INK)


def b_dress():
    p = round_badge('f1c65a', NAVY, 0.6)
    jacket(p)
    return p


def b_tune():
    p = round_badge('a9c4b4', NAVY, 0.6)
    for i, (y, x) in enumerate(((80, 148), (120, 92), (160, 134))):
        p.sew(line(p, [(58, y), (182, y)], 9), INK)
        p.sew(disc(p, x, y, 17), (RED, GOLD, CREAM)[i])
    return p


def b_back():
    p = round_badge('f4ead6', NAVY, 0.6)
    p.sew(line(p, [(178, 120), (76, 120)], 21), NAVY)
    p.sew(line(p, [(118, 74), (70, 120), (118, 166)], 21), NAVY)
    return p


def b_next():
    p = round_badge(RED, CREAM, 0.6)
    p.sew(line(p, [(62, 120), (164, 120)], 23), CREAM)
    p.sew(line(p, [(122, 72), (172, 120), (122, 168)], 23), CREAM)
    return p


def b_again():
    p = round_badge('f1c65a', NAVY, 0.6)
    p.sew(arc(p, 120, 122, 52, -0.9, 4.0, 20), NAVY)
    p.sew(poly(p, (134, 38), (190, 72), (134, 108)), NAVY)
    return p


def b_home():
    p = round_badge('f4ead6', TEAL, 0.6)
    p.sew(poly(p, (72, 112), (168, 112), (168, 178), (72, 178)), 'b9834f', ang=0.02)
    p.sew(poly(p, (108, 134), (134, 134), (134, 178), (108, 178)), GOLD, ang=1.57)
    p.sew(poly(p, (120, 46), (194, 112), (180, 126), (120, 74), (60, 126), (46, 112)), RED)
    return p


def b_pause():
    p = round_badge('f4ead6', NAVY, 0.6)
    for x in (94, 146):
        p.sew(line(p, [(x, 80), (x, 160)], 25), NAVY)
    return p


def speaker(p):
    p.sew(poly(p, (52, 98), (80, 98), (118, 64), (118, 176), (80, 142), (52, 142)), NAVY, ang=1.57)


def b_sound(on):
    p = round_badge('8fc3cf' if on else 'c9c4b8', NAVY, 0.6)
    speaker(p)
    if on:
        p.sew(arc(p, 118, 120, 34, -0.8, 0.8, 11), CREAM)
        p.sew(arc(p, 118, 120, 62, -0.8, 0.8, 11), CREAM)
    else:
        p.sew(line(p, [(142, 98), (186, 142)], 11), RED)
        p.sew(line(p, [(186, 98), (142, 142)], 11), RED)
    return p


def b_music(on):
    p = round_badge('e9a6a0' if on else 'c9c4b8', NAVY, 0.6)
    p.sew(disc(p, 84, 164, 21, 17), NAVY)
    p.sew(disc(p, 156, 148, 21, 17), NAVY)
    p.sew(line(p, [(100, 160), (100, 74)], 11), NAVY)
    p.sew(line(p, [(172, 146), (172, 58)], 11), NAVY)
    p.sew(poly(p, (95, 66), (178, 48), (178, 76), (95, 94)), NAVY, ang=1.57)
    if not on:
        p.sew(line(p, [(62, 62), (180, 180)], 13), RED)
    return p


def b_buzz(on):
    p = round_badge('bcd29a' if on else 'c9c4b8', NAVY, 0.6)
    p.sew(poly(p, (92, 62), (148, 62), (148, 178), (92, 178)), NAVY, ang=0)
    p.sew(poly(p, (101, 74), (139, 74), (139, 154), (101, 154)), CREAM, ang=0)
    if on:
        for s in (-1, 1):
            for k in (0, 1):
                x = 120 + s * (48 + k * 22)
                p.sew(line(p, [(x, 92 + k * 6), (x + s * 7, 106), (x - s * 3, 120), (x + s * 7, 134), (x, 148 - k * 6)], 8), RED)
    else:
        p.sew(line(p, [(62, 62), (180, 180)], 13), RED)
    return p


def square(p):
    return p.mask(lambda d, k: d.rounded_rectangle([18 * k, 18 * k, (S - 18) * k, (S - 18) * k], 30 * k, fill=255))


def b_level(n):
    p = round_badge(CREAM, NAVY, 0.6)
    if n == 0:
        p.sew(disc(p, C, C, 52), GREEN, ang=0.8, L=40)
    elif n == 1:
        p.sew(poly(p, (72, 72), (168, 72), (168, 168), (72, 168)), '2f6fb4', ang=0.8, L=40)
    else:
        p.sew(poly(p, (120, 50), (184, 120), (120, 190), (56, 120)), '20222c', ang=0.8, L=40)
    return p


def b_place(n):
    p = Piece(S, S)
    col = (GOLD, 'c3cbd6', 'cf8a52', '8fb0a4', '8fb0a4', '8fb0a4')[n - 1]
    for s in (-1, 1):
        p.sew(poly(p, (120 + s * 8, 130), (120 + s * 62, 122), (120 + s * 66, 226), (120 + s * 40, 206), (120 + s * 18, 230)), RED if n < 4 else TEAL, ang=1.57 + s * 0.1, raise_=False)
    n_p = 18
    for i in range(n_p):
        a, b = i * 2 * math.pi / n_p, (i + 1) * 2 * math.pi / n_p
        p.sew(poly(p, (120, 98), (120 + 90 * math.cos(a), 98 + 90 * math.sin(a)), (120 + 96 * math.cos((a + b) / 2), 98 + 96 * math.sin((a + b) / 2)), (120 + 90 * math.cos(b), 98 + 90 * math.sin(b))),
              hexc(col) * (1.0 if i % 2 else 0.84), ang=(a + b) / 2, L=60, raise_=False)
    p.sew(disc(p, 120, 98, 58), CREAM, ang=0.5)
    p.sew(text_mask(p, str(n), 92, 120, 98), NAVY)
    return p


def b_kind(n):
    """What sort of race: a pack, two lanes, woods, jumps."""
    p = round_badge(['e9eef2', 'e9eef2', 'dfeadf', 'e6ecf4'][n], ['dc4630', '2f6fb4', '3f8a5c', 'e08a2c'][n], 1.3)
    if n == 0:
        for i, c in enumerate((RED, GOLD, '2f6fb4', GREEN)):
            p.sew(line(p, scurve(66 + i * 34, 40, 74 + i * 32, 200, 13, 1.0), 12), c)
    if n == 1:
        for i, c in enumerate((RED, '2f6fb4')):
            pts = scurve(84 + i * 72, 38, 84 + i * 72, 202, 20, 1.6)
            p.sew(line(p, pts, 14), c)
    if n == 2:
        fir(p, 76, 52, 84)
        fir(p, 160, 34, 94)
        fir(p, 116, 104, 90, GREEN)
    if n == 3:
        p.sew(poly(p, (36, 178), (124, 130), (132, 178), (134, 196), (56, 196)), '9db6d2', ang=0.4)
        p.sew(poly(p, (150, 196), (208, 176), (190, 198)), '9db6d2', ang=0.4)
        pts = [(48 + i * 3.4, 158 - 34 * (i / 22) if i < 22 else 124 - 58 * math.sin((i - 22) / 24 * math.pi * 0.92) + (i - 22) * 1.6) for i in range(46)]
        p.sew(line(p, pts, 13), RED)
    return p


def b_hat():
    p = round_badge('8fc3cf', NAVY, 0.6)
    m = np.minimum(disc(p, 120, 138, 62, 78), poly(p, (0, 0), (S, 0), (S, 146), (0, 146)))
    p.sew(m, RED, ang=1.57, L=22)
    p.sew(line(p, [(66, 154), (174, 154)], 30), CREAM, ang=1.57)
    p.sew(disc(p, 120, 54, 21), CREAM, ang=0.7)
    return p


def b_coat():
    p = round_badge('8fc3cf', NAVY, 0.6)
    jacket(p)
    return p


def b_skis():
    p = round_badge('8fc3cf', NAVY, 0.6)
    for s in (-1, 1):
        x = 120 + s * 22
        p.sew(line(p, [(x + s * 7, 46), (x + s * 2, 62), (x, 90), (x, 194)], 21), GOLD if s < 0 else GOLD, ang=0.05)
        for y in (92, 124, 156):
            p.sew(line(p, [(x - 7, y), (x + 7, y)], 11), RED)
    return p


def b_trousers():
    p = round_badge('8fc3cf', NAVY, 0.6)
    p.sew(poly(p, (76, 52), (164, 52), (180, 192), (132, 192), (120, 104), (108, 192), (60, 192)), NAVY, ang=0.05)
    p.sew(line(p, [(82, 60), (158, 60)], 15), GOLD, ang=1.57)
    return p


def b_scarf():
    p = round_badge('8fc3cf', NAVY, 0.6)
    p.sew(poly(p, (128, 92), (162, 84), (178, 190), (140, 196)), CREAM, ang=0.1)
    for y in (116, 148, 180):
        p.sew(line(p, [(136 + (y - 116) * 0.1, y), (164 + (y - 116) * 0.14, y - 4)], 13), RED)
    p.sew(line(p, [(62, 74), (92, 94), (148, 94), (178, 74)], 30), RED)
    return p


def b_spool():
    p = round_badge('8fc3cf', NAVY, 0.6)
    p.sew(line(p, [(78, 62), (162, 62)], 21), 'c08a54', ang=0.05)
    p.sew(line(p, [(78, 178), (162, 178)], 21), 'c08a54', ang=0.05)
    for i in range(8):
        p.sew(line(p, [(84, 78 + i * 12), (156, 82 + i * 12)], 13), RED, ang=0.06, L=80, seed=i)
    p.sew(line(p, [(156, 160), (182, 172), (176, 202), (150, 212)], 6), RED)
    return p


# ---- Lettering ---------------------------------------------------------------------------------------------------

FONT = None


def text_mask(p, s, size, cx, cy):
    f = ImageFont.truetype(FONT, size * 3)
    im = Image.new('L', (p.w * 3, p.h * 3), 0)
    ImageDraw.Draw(im).text((cx * 3, cy * 3), s, font=f, fill=255, anchor='mm')
    return np.asarray(im.resize((p.w, p.h), Image.BOX)).astype(np.float32) / 255


SIZE = 92
PAD = 8


def letter(ch):
    f = ImageFont.truetype(FONT, SIZE)
    l, t, r, b = f.getbbox(ch, anchor='ls')
    w, h = r - l + PAD * 2, b - t + PAD * 2
    p = Piece(w, h)
    f3 = ImageFont.truetype(FONT, SIZE * 3)
    im = Image.new('L', (w * 3, h * 3), 0)
    ImageDraw.Draw(im).text(((PAD - l) * 3, (PAD - t) * 3), ch, font=f3, fill=255, anchor='ls')
    m = np.asarray(im.resize((w, h), Image.BOX)).astype(np.float32) / 255
    p.sew(m, np.array([0.92, 0.92, 0.92], np.float32), w=4.0, vary=0.035, seed=ord(ch), shade=0.26)
    return p, l - PAD, t - PAD, f.getlength(ch)


# ---- Small parts, white so that the game can dye them ---------------------------------------------------------------

def button(n):
    """A real sewing button with four holes."""
    y, x = np.mgrid[0:n, 0:n].astype(np.float32) + 0.5
    c = n / 2
    r = np.hypot(x - c, y - c) / (c - 5)
    h = np.where(r < 0.70, 0.50 + 0.10 * (r / 0.70) ** 2, 0.62 + 0.30 * np.sqrt(np.clip(1 - ((r - 0.85) / 0.15) ** 2, 0, 1)))
    hole = np.zeros_like(r)
    for sx in (-1, 1):
        for sy in (-1, 1):
            hole = np.maximum(hole, np.clip((n * 0.062 - np.hypot(x - c - sx * n * 0.105, y - c - sy * n * 0.105)) + 0.5, 0, 1))
    h = gaussian_filter(h - hole * 0.3, 1.0)
    gy, gx = np.gradient(h * n * 0.16)
    nz = 1 / np.sqrt(gx ** 2 + gy ** 2 + 1)
    l = np.clip((gx * 0.55 + gy * 0.62 + 0.56) * nz, 0, 1)
    sp = np.clip((gx * 0.3 + gy * 0.36 + 0.88) * nz, 0, 1) ** 40
    v = (0.52 + 0.55 * l) * (1 - 0.72 * hole) + 0.25 * sp
    a = np.clip((1 - r) * (c - 5) + 0.5, 0, 1)
    img = np.repeat(np.clip(v, 0, 1)[..., None], 3, 2).astype(np.float32)
    return (np.dstack([img, a]) * 255).astype(np.uint8)


def bead(n):
    y, x = np.mgrid[0:n, 0:n].astype(np.float32) + 0.5
    c = n / 2
    r = np.hypot(x - c, y - c) / (c - 2)
    z = np.sqrt(np.clip(1 - r * r, 0, 1))
    l = np.clip(-(x - c) / c * 0.45 - (y - c) / c * 0.55 + z * 0.65, 0, 1)
    v = 0.42 + 0.62 * l + 0.5 * np.clip(l, 0, 1) ** 22
    a = np.clip((1 - r) * (c - 2) + 0.5, 0, 1)
    return (np.clip(np.dstack([v, v, v, a]), 0, 1) * 255).astype(np.uint8)


def soft(n):
    y, x = np.mgrid[0:n, 0:n].astype(np.float32) + 0.5
    r = np.hypot(x - n / 2, y - n / 2) / (n / 2)
    a = np.clip(1 - r, 0, 1) ** 1.6
    return (np.dstack([np.ones_like(a)] * 3 + [a]) * 255).astype(np.uint8)


def label(w, h):
    """A strip of linen, turned under and tacked round the edge."""
    p = Piece(w, h)
    m = p.mask(lambda d, k: d.rounded_rectangle([5 * k, 5 * k, (w - 5) * k, (h - 5) * k], 9 * k, fill=255))
    p.img = weave(h, w, np.array([0.95, 0.95, 0.95]), 3.2, 0.10)
    d = distance_transform_edt(m > 0.5)
    p.img *= (0.80 + 0.20 * np.clip(d / 7, 0, 1) - 0.10 * np.exp(-((d - 13) / 2.2) ** 2))[..., None]
    p.a = m.copy()
    st = []
    q = 15.0
    n = 17.0
    for x in np.arange(q + 8, w - q - 4, n):
        for y in (q, h - q):
            st.append([x, y, x + 9.5, y, 3.6, 0.40, 0.40, 0.42])
    for y in np.arange(q + 8, h - q - 6, n):
        for x in (q, w - q):
            st.append([x, y, x, y + 9.5, 3.6, 0.40, 0.40, 0.42])
    sew(p.img, Z1, np.array(st, np.float32), shade=0.4)
    return p.rgba()


def tacks(n, count):
    """A ring of loose stitches."""
    p = Piece(n, n)
    st = []
    c, r = n / 2, n / 2 - 9
    for i in range(count):
        a, b = i * 2 * math.pi / count, (i + 0.58) * 2 * math.pi / count
        st.append([c + r * math.cos(a), c + r * math.sin(a), c + r * math.cos(b), c + r * math.sin(b), 8, 0.95, 0.95, 0.95])
    st = np.array(st, np.float32)
    p.img[:] = 0.6
    sew(p.img, Z1, st, shade=0)
    a = np.zeros((n, n, 3), np.float32)
    sew(a, Z1, st + np.array([0, 0, 0, 0, 0, 9, 9, 9], np.float32), shade=0)
    p.a = np.clip(a[..., 0], 0, 1)
    return p.rgba()


def cord(w, h):
    """A length of thread, laid sideways; repeats along x."""
    p = Piece(w, h)
    y, x = np.mgrid[0:h, 0:w].astype(np.float32) + 0.5
    s = (y - h / 2) / (h / 2 - 3)
    t = np.sin((x / w * 8 + s * 0.9) * 2 * math.pi)
    l = np.clip(np.sqrt(np.clip(1 - s * s, 0, 1)) * 0.7 - s * 0.35 + 0.16 * t, 0, 1)
    v = 0.40 + 0.72 * l
    a = np.clip((1 - np.abs(s)) * (h / 2 - 3) + 0.5, 0, 1)
    return (np.clip(np.dstack([v, v, v, a]), 0, 1) * 255).astype(np.uint8)


def main(font, out):
    global FONT
    FONT = font
    bits = {}
    named = {'race': b_race, 'free': b_free, 'dress': b_dress, 'tune': b_tune, 'back': b_back, 'next': b_next, 'again': b_again, 'home': b_home,
             'pause': b_pause, 'hat': b_hat, 'coat': b_coat, 'skis': b_skis, 'trousers': b_trousers, 'scarf': b_scarf, 'spool': b_spool}
    for k, f in named.items():
        bits[k] = f().rgba()
    for i in range(2):
        bits['sound%d' % i], bits['music%d' % i], bits['buzz%d' % i] = b_sound(i).rgba(), b_music(i).rgba(), b_buzz(i).rgba()
    for i in range(3):
        bits['level%d' % i] = b_level(i).rgba()
    for i in range(4):
        bits['kind%d' % i] = b_kind(i).rgba()
    for i in range(6):
        bits['place%d' % (i + 1)] = b_place(i + 1).rgba()
    bits['button'], bits['bead'], bits['soft'], bits['label'] = button(150), bead(56), soft(96), label(420, 120)
    bits['card'] = label(272, 300)
    bits['ring'], bits['cord'] = tacks(200, 14), cord(128, 26)
    bits['white'] = np.full((8, 8, 4), 255, np.uint8)
    glyphs = {}
    for ch in "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789'&-.,/+!?":
        p, l, t, adv = letter(ch)
        bits['=' + ch] = p.rgba()
        glyphs[ch] = (l, t, adv)
    W = 2048
    order = sorted(bits, key=lambda k: -bits[k].shape[0])
    x = y = row = 0
    where = {}
    for k in order:
        h, w = bits[k].shape[:2]
        if x + w + 4 > W:
            x, y, row = 0, y + row + 4, 0
        where[k] = (x, y, w, h)
        x += w + 4
        row = max(row, h)
    H = 2048 if y + row > 1024 else 1024
    print('height used', y + row)
    sheet = np.zeros((H, W, 4), np.uint8)
    for k, (x, y, w, h) in where.items():
        b = bits[k].copy()
        # clear parts keep a neighbour's colour, so that edges stay clean when the sheet is drawn smaller
        a = b[..., 3] > 8
        if a.any() and not a.all():
            i = distance_transform_edt(~a, return_distances=False, return_indices=True)
            b[..., :3] = b[..., :3][i[0], i[1]]
        sheet[y:y + h, x:x + w] = b
    Image.fromarray(sheet).save(out + '/sheet.webp', quality=95, exact=True, alpha_quality=100, method=5)
    with open(out + '/sheet.txt', 'w') as f:
        f.write('%d %d %d\n' % (W, H, SIZE))
        for k, v in where.items():
            g = glyphs.get(k[1:]) if k[0] == '=' and len(k) == 2 else None
            f.write(' '.join([k] + [str(q) for q in v] + (['%.1f' % q for q in g] if g else [])) + '\n')


if __name__ == '__main__':
    main(sys.argv[1], sys.argv[2])
