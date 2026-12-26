"""Carves the tablets, tokens, signs, letters and the title.
usage: signs.py ASSETS_DIR"""
import math
import os
import sys
import numpy as np
from PIL import Image, ImageDraw, ImageFont
from scipy.ndimage import distance_transform_edt as edt, gaussian_filter as blur

OUT = sys.argv[1]
HERE = os.path.dirname(os.path.abspath(__file__))
TITLE, PRINT = HERE + '/fonts/Almendra-Bold.ttf', HERE + '/fonts/AlegreyaSans-Bold.ttf'


def noise(shape, sx, sy, seed):
    g = np.random.default_rng(seed).standard_normal(shape)
    a = blur(g, (sy, sx), mode='wrap')
    return a / a.std()


def slab(mask, colour, bevel, ink=None, seed=1, round_=0.8, line=None):
    """A slab of ivory cut to a mask (0..1, bigger than it will be shown), lit from the upper left. ink: how deep lines are cut."""
    h, w = mask.shape
    d = edt(mask > 0.5)
    t = np.clip(d / bevel, 0, 1)
    high = bevel * round_ * np.sqrt(1 - (1 - t) ** 2)
    high += 0.8 * noise((h, w), 18, 18, seed) * t
    if ink is not None:
        high = high - blur(ink, 1.6) * bevel * 0.35
    high = blur(high, 1.4)
    gy, gx = np.gradient(high)
    n = np.stack([-gx, -gy, np.ones_like(gx) * 1.0], -1)
    n /= np.linalg.norm(n, axis=-1, keepdims=True)
    l = np.array([-0.50, -0.62, 0.62])
    l = l / np.linalg.norm(l)
    dif = np.clip((n @ l + 0.25) / 1.25, 0, 1)
    half = l + np.array([0, 0, 1])
    half /= np.linalg.norm(half)
    spec = np.clip(n @ half, 0, 1) ** 40
    c = np.array(colour, float) / 255
    a = np.ones((h, w, 3)) * c
    a *= (1 + 0.045 * noise((h, w), 1.0, 60, seed + 1) + 0.05 * noise((h, w), 40, 40, seed + 2) + 0.03 * noise((h, w), 7, 26, seed + 3))[..., None]
    dirt = np.clip(1 - d / (bevel * 1.5), 0, 1) * 0.35
    a *= 1 - dirt[..., None] * np.array([0.35, 0.55, 0.75])
    if ink is not None:
        k = blur(ink, 0.6)[..., None]
        a = a * (1 - k * 0.88) + np.array([0.16, 0.09, 0.06]) * k * 0.88
    o = a * (0.30 + 0.95 * dif[..., None]) + spec[..., None] * 0.35
    return np.clip(o, 0, 1), np.clip(mask, 0, 1)


def rounded(w, h, m, r, seed, rough=2.0):
    """A rounded box with the slightly uneven outline of handwork."""
    y, x = np.mgrid[0:h, 0:w].astype(float)
    qx, qy = np.abs(x - w / 2 + 0.5) - (w / 2 - m - r), np.abs(y - h / 2 + 0.5) - (h / 2 - m - r)
    d = np.hypot(np.maximum(qx, 0), np.maximum(qy, 0)) + np.minimum(np.maximum(qx, qy), 0) - r
    return d + rough * noise((h, w), 26, 26, seed)


def shrink(c, a, k):
    """Down to size, with cover."""
    h, w = a.shape
    im = np.concatenate([c * a[..., None], a[..., None]], -1)
    im = im.reshape(h // k, k, w // k, k, 4).mean((1, 3))
    im[..., :3] /= np.maximum(im[..., 3:], 1e-4)
    return Image.fromarray((np.clip(im, 0, 1) * 255).astype(np.uint8), 'RGBA')


def tablet(colour, seed, w=384, h=192):
    K = 3
    W, H = w * K, h * K
    d = rounded(W, H, 5 * K, 26 * K, seed)
    ink = np.exp(-((d + 13 * K) / (1.5 * K)) ** 2) * 0.8 + np.exp(-((d + 18 * K) / (0.8 * K)) ** 2) * 0.55
    ink[d > -4] = 0
    m = np.clip(0.5 - d, 0, 1)
    return shrink(*slab(m, colour, 7 * K, ink, seed), K)


def token(colour, seed, n=192):
    K = 3
    N = n * K
    y, x = np.mgrid[0:N, 0:N] - N / 2 + 0.5
    d = np.hypot(x, y) - (n / 2 - 5) * K + 2.0 * noise((N, N), 30, 30, seed)
    a = np.arctan2(y, x)
    ink = np.exp(-((d + 11 * K) / (1.4 * K)) ** 2) * 0.8
    k = ((a * 18 / 2 / np.pi) % 1 - 0.5) * 2 * np.pi / 18 * (n / 2 - 5) * K
    ink = np.maximum(ink, np.exp(-(np.hypot(k, d + 17.5 * K) / (1.5 * K)) ** 4) * 0.7)
    return shrink(*slab(np.clip(0.5 - d, 0, 1), colour, 7 * K, ink, seed), K)


# ---- Signs: drawn in a box of 100 --------------------------------------------------------------------------------

def sign(name, n=128, K=4):
    im = Image.new('L', (n * K, n * K), 0)
    d = ImageDraw.Draw(im)
    s = n * K / 100
    P = lambda p: [(x * s, y * s) for x, y in p]

    def ln(p, w=8):
        d.line(P(p), fill=255, width=int(w * s), joint='curve')
        for x, y in (p[0], p[-1]):
            d.ellipse([(x - w / 2) * s, (y - w / 2) * s, (x + w / 2) * s, (y + w / 2) * s], fill=255)

    def arc(x, y, r, a, b, w=8):
        ln([(x + r * math.cos(math.radians(a + (b - a) * i / 30)), y + r * math.sin(math.radians(a + (b - a) * i / 30))) for i in range(31)], w)

    def dot(x, y, r, f=255):
        d.ellipse([(x - r) * s, (y - r) * s, (x + r) * s, (y + r) * s], fill=f)

    def poly(p, f=255):
        d.polygon(P(p), fill=f)
    if name == 'play':
        poly([(30, 18), (82, 50), (30, 82)])
    elif name == 'pause':
        ln([(36, 24), (36, 76)], 15)
        ln([(64, 24), (64, 76)], 15)
    elif name == 'back':
        ln([(60, 20), (30, 50), (60, 80)], 13)
    elif name == 'next':
        ln([(40, 20), (70, 50), (40, 80)], 13)
    elif name == 'again':
        arc(50, 52, 28, -50, 235, 10)
        poly([(52, 8), (84, 26), (56, 46)])
    elif name in ('sound', 'mute'):
        poly([(16, 38), (32, 38), (52, 20), (52, 80), (32, 62), (16, 62)])
        if name == 'sound':
            arc(54, 50, 16, -45, 45, 7)
            arc(54, 50, 30, -45, 45, 7)
        else:
            ln([(64, 38), (88, 62)], 8)
            ln([(88, 38), (64, 62)], 8)
    elif name in ('music', 'hush'):
        dot(32, 72, 12)
        dot(70, 64, 12)
        ln([(41, 70), (41, 26), (79, 18), (79, 62)], 7)
        ln([(41, 32), (79, 24)], 10)
        if name == 'hush':
            ln([(14, 16), (88, 88)], 9)
    elif name in ('coach', 'coachoff'):
        # A walrus, all moustache and tusks.
        arc(50, 44, 30, 170, 370, 8)
        dot(39, 34, 5)
        dot(61, 34, 5)
        d.ellipse([22 * s, 44 * s, 52 * s, 68 * s], fill=255)
        d.ellipse([48 * s, 44 * s, 78 * s, 68 * s], fill=255)
        poly([(34, 66), (46, 66), (41, 94)])
        poly([(54, 66), (66, 66), (59, 94)])
        if name == 'coachoff':
            d.line(P([(10, 12), (92, 92)]), fill=0, width=int(18 * s))
            ln([(12, 14), (90, 90)], 8)
    elif name == 'road':
        ln([(28, 86), (28, 74), (70, 62), (70, 48), (32, 38), (32, 24), (62, 16)], 9)
        dot(28, 86, 9)
        dot(66, 15, 11)
    elif name == 'team':
        for x, y, k in ((24, 34, 0.8), (76, 34, 0.8), (50, 24, 1.0)):
            d.ellipse([(x - 17 * k) * s, (y - 14 * k) * s, (x + 17 * k) * s, (y + 34 * k) * s], fill=0)
            dot(x, y, 11 * k)
            poly([(x - 9 * k, y + 14 * k), (x + 9 * k, y + 14 * k), (x + 19 * k, y + 54 * k), (x - 19 * k, y + 54 * k)])
    elif name == 'lock':
        arc(50, 42, 17, 180, 360, 8)
        d.rounded_rectangle([26 * s, 42 * s, 74 * s, 82 * s], 6 * s, fill=255)
        dot(50, 58, 6, 0)
        d.line(P([(50, 58), (50, 72)]), fill=0, width=int(6 * s))
    elif name == 'tick':
        ln([(20, 52), (42, 74), (82, 26)], 13)
    elif name == 'crown':
        poly([(14, 74), (10, 28), (32, 50), (50, 18), (68, 50), (90, 28), (86, 74)])
        d.line(P([(16, 64), (84, 64)]), fill=0, width=int(4 * s))
        for x, y in ((10, 26), (50, 16), (90, 26)):
            dot(x, y, 6)
    elif name == 'puck':
        d.ellipse([12 * s, 26 * s, 88 * s, 62 * s], fill=255)
        d.ellipse([20 * s, 31 * s, 80 * s, 56 * s], outline=0, width=int(3 * s))
        p = [(12, 46)] + [(50 - 38 * math.cos(math.radians(a)), 60 + 18 * math.sin(math.radians(a))) for a in range(0, 181, 6)] + [(88, 46)]
        q = [(50 + 38 * math.cos(math.radians(a)), 47 + 18 * math.sin(math.radians(a))) for a in range(0, 181, 6)]
        poly(p + q)
    elif name == 'finger':
        # A pointing hand, carved like the others.
        d.rounded_rectangle([38 * s, 6 * s, 54 * s, 62 * s], 8 * s, fill=255)
        d.rounded_rectangle([28 * s, 44 * s, 86 * s, 88 * s], 14 * s, fill=255)
        for x in (60, 72):
            d.rounded_rectangle([(x - 6) * s, 36 * s, (x + 7) * s, 60 * s], 6 * s, fill=255)
            d.line(P([(x - 7, 44), (x - 7, 62)]), fill=0, width=int(2.5 * s))
        d.polygon(P([(30, 62), (12, 48), (18, 42), (36, 52)]), fill=255)
    elif name == 'swap':
        ln([(18, 36), (74, 36)], 9)
        poly([(66, 18), (92, 36), (66, 54)])
        ln([(82, 68), (26, 68)], 9)
        poly([(34, 50), (8, 68), (34, 86)])
    elif name == 'near':
        dot(42, 42, 25)
        dot(42, 42, 17, 0)
        ln([(60, 60), (84, 84)], 12)
        ln([(33, 42), (51, 42)], 5)
        ln([(42, 33), (42, 51)], 5)
    elif name == 'stick':
        ln([(72, 10), (38, 74), (16, 82)], 10)
        dot(74, 82, 9)
    elif name == 'home':
        poly([(50, 12), (90, 48), (78, 48), (78, 84), (22, 84), (22, 48), (10, 48)])
        d.rectangle([42 * s, 58 * s, 58 * s, 84 * s], fill=0)
    elif name == 'dot':
        dot(50, 50, 44)
    elif name == 'arrow':
        poly([(50, 6), (86, 50), (62, 50), (62, 94), (38, 94), (38, 50), (14, 50)])
    return im.resize((n, n), Image.LANCZOS)


SIGNS = ['play', 'pause', 'back', 'next', 'again', 'sound', 'mute', 'music', 'hush', 'coach', 'coachoff', 'road', 'team', 'lock', 'tick', 'crown', 'puck', 'finger', 'swap', 'near', 'stick', 'home', 'dot', 'arrow']


def atlas():
    A = Image.new('RGBA', (2048, 1152), (0, 0, 0, 0))
    lines = []

    def lay(name, im, x, y):
        A.paste(im, (x, y))
        lines.append('%s %d %d %d %d' % (name, x, y, im.size[0], im.size[1]))
    for i, (n, c) in enumerate((('bone', (236, 216, 176)), ('amber', (240, 168, 62)), ('dark', (92, 58, 40)), ('red', (176, 52, 38)))):
        lay('tablet.' + n, tablet(c, 11 + i), i * 388, 0)
        lay('token.' + n, token(c, 21 + i), i * 196, 196)
    white = lambda im: Image.merge('RGBA', [Image.new('L', im.size, 255)] * 3 + [im])
    for i, n in enumerate(SIGNS):
        lay('sign.' + n, white(sign(n)), 800 + (i % 9) * 132, 196 + (i // 9) * 132)
    # Letters: headings at 84 dots, print at 56.
    x, y = 4, 600
    for tag, path, px in (('h', TITLE, 88), ('p', PRINT, 62)):
        f = ImageFont.truetype(path, px)
        asc, desc = f.getmetrics()
        tall = asc + desc + 4
        for c in "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789.,!?'-&:/+":
            feat = ['lnum', '-liga', '-dlig', '-calt'] if ImageFont.Layout.RAQM and PIL_RAQM else None
            adv = f.getlength(c, features=feat)
            l, t, r, b = f.getbbox(c, features=feat)
            w = int(max(r, adv) - min(0, l)) + 8
            if x + w > 2044:
                x, y = 4, y + tall + 2
            im = Image.new('L', (w, tall), 0)
            ImageDraw.Draw(im).text((4 - min(0, l), 2), c, font=f, fill=255, features=feat)
            A.paste(white(im), (x, y))
            lines.append('letter.%s.%s %d %d %d %d %.2f %.2f %d' % (tag, c, x, y, w, tall, adv, 4 - min(0, l), px))
            x += w + 4
        x, y = 4, y + tall + 6
    print('atlas used to', y)
    A.save(OUT + '/signs.png')
    open(OUT + '/signs.txt', 'w').write('\n'.join(lines))


def title():
    """The name in letters sawn from a tusk, each with an inked line down its middle."""
    K, W, H = 2, 1024, 640
    im = Image.new('L', (W * K, H * K), 0)
    d = ImageDraw.Draw(im)
    big, mid = ImageFont.truetype(TITLE, 290 * K), ImageFont.truetype(TITLE, 262 * K)
    small = ImageFont.truetype(TITLE, 170 * K)
    w = d.textlength('Hockey', font=big)
    d.text(((W * K - w) / 2, -20 * K), 'Hockey', font=big, fill=255)
    a, b = d.textlength('in', font=small), d.textlength('Style', font=mid)
    x = (W * K - a - b - 40 * K) / 2
    d.text((x, 350 * K), 'in', font=small, fill=255)
    d.text((x + a + 40 * K, 280 * K), 'Style', font=mid, fill=255)
    m = np.asarray(blur(np.asarray(im, float), 1.5 * K)) / 255
    q = edt(m > 0.5)
    ink = np.exp(-((q - 8.0 * K) / (1.0 * K)) ** 2) * 0.75
    c, cover = slab(np.clip((m - 0.5) * 6 + 0.5, 0, 1), (238, 217, 174), 9 * K, ink, 5, 1.0)
    # A dark rim so that it stands off snow and sky.
    far = edt(m <= 0.5)
    rim = np.clip(1 - far / (7.0 * K), 0, 1)
    rim = blur(np.maximum(rim, 0), 2) * 0.85
    o = c * cover[..., None] + np.array([0.10, 0.07, 0.07]) * (rim * (1 - cover))[..., None]
    al = cover + rim * (1 - cover)
    shrink(o / np.maximum(al, 1e-3)[..., None], al, K).save(OUT + '/title.png')


try:
    from PIL import features
    PIL_RAQM = features.check('raqm')
except ImportError:
    PIL_RAQM = False
atlas()
title()
