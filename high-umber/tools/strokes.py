"""Makes assets/strokes.bin: 32 palette-knife strokes as a 1024 x 1024 picture, 4 across and 8 down, each lying along +x.

Red and green hold the slope of the paint, blue says which of the stroke's two colours shows, alpha is where there is paint.
Usage: strokes.py out.bin [preview.png]. Needs numpy and scipy.
"""
import sys
import numpy as np
from scipy.ndimage import gaussian_filter as blur, gaussian_filter1d as blur1, zoom

rng = np.random.default_rng(11)
W, H, S = 256, 128, 3  # drawn three times as large, then shrunk
w, h = W * S, H * S
u = (np.arange(w) + .5)[None] / w * np.ones((h, 1))
v = ((np.arange(h) + .5)[:, None] / h * 2 - 1) * np.ones((1, w))


def smooth(a, b, x):
    t = np.clip((x - a) / (b - a), 0, 1)
    return t * t * (3 - 2 * t)


def line(n, size):
    """Soft random values along a line, about -1 to 1."""
    x = blur1(rng.standard_normal(n + 8 * int(size) + 8), size, mode='wrap')[:n]
    return x / (np.abs(x).max() + 1e-9)


def field(a, b):
    x = blur(rng.standard_normal((h, w)), (a, b), mode='wrap')
    return x / x.std()


def streaks(sizes, bend=5):
    """Lines dragged along the stroke, wandering a little."""
    at = (np.arange(h)[:, None] + blur1(rng.standard_normal(w), 90)[None] * bend * 12)
    o = 0
    for s, k in sizes:
        l = line(h, s)
        o = o + k * np.interp(at.ravel(), np.arange(h), l).reshape(h, w)
    return o


def finish(cover, height, tone, slope=1.0):
    height = blur(height, 1.2) * cover
    gy, gx = np.gradient(height)
    k = 26 * slope / S
    nx, ny = -gx * k * S / 3, -gy * k * S / 3
    f = lambda q: q.reshape(H, S, W, S).mean((1, 3))
    a = f(cover)
    d = np.sqrt(1 + nx ** 2 + ny ** 2)
    m = np.maximum(a, 1e-3)
    nx, ny, tone = f(nx / d * cover) / m, f(ny / d * cover) / m, f(tone * cover) / m
    # The empty part keeps neutral values so that shrinking never brings in dark rims.
    keep = a > .002
    o = np.stack([np.where(keep, nx * .5 + .5, .5), np.where(keep, ny * .5 + .5, .5), np.where(keep, tone, .5), a], -1)
    return np.clip(o * 255 + .5, 0, 255).astype(np.uint8)


def knife(top=.80, ragged=.16, thick=1., dry=0., start=.05, end=.93, taper=0., ridge=1.):
    """One pull of the knife: laid down cleanly, squeezed out at the sides, torn off at the end."""
    st = streaks([(4, .10), (14, .35), (40, .75)], 3)
    e1 = top + .06 * line(w, 60)[None] + .025 * line(w, 9)[None] - taper * smooth(.3, 1, u)
    e2 = top + .06 * line(w, 60)[None] + .025 * line(w, 9)[None] - taper * smooth(.3, 1, u)
    side = np.minimum(e1 - v, e2 + v)
    lift = end - ragged * (.5 + .5 * np.clip(st, -1, 1)) - .05 * v ** 2 + .006 * field(5, 10)
    lay = start + .025 * line(h, 30)[:, None] + .008 * line(h, 5)[:, None]
    c = smooth(0, .012, side) * smooth(0, .010, u - lay) * smooth(0, .014, lift - u)
    if dry: c = c * smooth(-.16, .05, .9 + st - dry * 2.3 * smooth(.1, .95, u) + .20 * field(2, 14))
    hgt = .42 + .11 * st + .018 * field(30, 90) + .0025 * field(5, 40)
    hgt += ridge * .40 * np.exp(-(side / .075) ** 2) * (.62 + .5 * line(w, 45)[None])
    hgt += ridge * .36 * np.exp(-((lift - u) / .038) ** 2) + .14 * np.exp(-((u - lay) / .02) ** 2)
    # Small steps where the hand shook.
    hgt += .012 * np.sin(u * 40 + 5 * line(w, 60)[None]) * smooth(.2, .5, u)
    tone = .5 + .55 * streaks([(5, .4), (18, .9)]) + .05 * field(8, 40)
    return finish(c, hgt * thick * 8, np.clip(tone, 0, 1))


def dab():
    """A round touch of thick paint with a peak pulled up where the knife left it."""
    r = np.sqrt(((u - .5) * 2.15) ** 2 + (v * 1.12) ** 2)
    a = np.arctan2(v, (u - .5) * 2)
    edge = .84 + .05 * np.sin(3 * a + rng.uniform(0, 6)) + .035 * np.sin(7 * a + rng.uniform(0, 6)) + .01 * field(20, 20)
    c = smooth(0, .03, edge - r)
    st = streaks([(16, .4), (40, .6)])
    px, py = rng.uniform(.52, .66), rng.uniform(-.2, .2)
    hgt = .75 * np.sqrt(np.clip(1 - (r / .95) ** 2, 0, 1)) + .15 * st + .22 * np.exp(-((u - px) ** 2 * 40 + (v - py) ** 2 * 8)) + .012 * field(26, 40)
    hgt += .2 * np.exp(-((edge - r) / .07) ** 2)
    return finish(c, hgt * 9, np.clip(.5 + .5 * st + .06 * field(16, 30), 0, 1), .8)


def spike():
    """A tapering line drawn with the edge of the knife."""
    wide = .62 * np.sin(np.pi * np.clip((u - .03) / .94, 0, 1)) ** .55 * (1 - .45 * u) + .03 * line(w, 20)[None]
    c = smooth(0, .03, wide - np.abs(v)) * smooth(.02, .05, u) * smooth(.98, .95, u)
    hgt = .5 + .5 * np.sqrt(np.clip(1 - (v / np.maximum(wide, .05)) ** 2, 0, 1)) + .06 * streaks([(12, .6), (30, .6)])
    return finish(c, hgt * 8, np.clip(.5 + .5 * streaks([(8, 1.)]), 0, 1), .8)


def ribbon():
    """Endless along x: for ropes, lines and letters."""
    def loop(n, s):
        x = blur1(rng.standard_normal(n), s, mode='wrap'); return x / np.abs(x).max()
    e = .82 + .05 * loop(w, 30)[None] + .02 * loop(w, 6)[None]
    e2 = .82 + .05 * loop(w, 30)[None] + .02 * loop(w, 6)[None]
    side = np.minimum(e - v, e2 + v)
    c = smooth(0, .03, side)
    l = line(h, 5) * .4 + line(h, 16) * .6
    st = l[:, None] * np.ones((1, w)) + .22 * blur(rng.standard_normal((h, w)), (5, 40), mode=('nearest', 'wrap')) * 5
    hgt = .5 + .10 * st + .3 * np.exp(-(side / .1) ** 2) * (.7 + .4 * loop(w, 40)[None])
    return finish(c, hgt * 8, np.clip(.5 + .4 * st, 0, 1))


def soft():
    r = np.sqrt(((u - .5) * 2) ** 2 + v ** 2)
    a = np.clip(1 - r, 0, 1) ** 1.5
    f = lambda q: q.reshape(H, S, W, S).mean((1, 3))
    a = f(a)
    return np.clip(np.stack([np.full_like(a, .5), np.full_like(a, .5), np.full_like(a, .5), a], -1) * 255 + .5, 0, 255).astype(np.uint8)


cells = [knife(ragged=.05 + .012 * i, thick=1 + .06 * i) for i in range(8)]
cells += [knife(top=.74, ragged=.10, ridge=1.5, thick=1.1, taper=.12) for _ in range(6)]
cells += [knife(top=.8, ragged=.3, dry=.45 + .05 * i, thick=.8, ridge=.5) for i in range(6)]
cells += [dab() for _ in range(6)]
cells += [spike() for _ in range(4)] + [ribbon(), soft()]
sheet = np.concatenate([np.concatenate(cells[r * 4:r * 4 + 4], 1) for r in range(8)], 0)
sheet.tofile(sys.argv[1])
if len(sys.argv) > 2:
    from PIL import Image
    n = sheet[..., :2] / 127.5 - 1
    a = sheet[..., 3:] / 255
    l = np.clip(.62 + .62 * (-n[..., :1] * .6 - n[..., 1:] * .8), 0, 1.4)
    col = np.array([200, 120, 60]) * (sheet[..., 2:3] / 255) + np.array([235, 190, 120]) * (1 - sheet[..., 2:3] / 255)
    Image.fromarray(np.clip(col * l * a + 60 * (1 - a), 0, 255).astype(np.uint8)).save(sys.argv[2])
