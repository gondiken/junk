"""The title, laid in seaweed as Anna Atkins laid hers, the light of the paper, and the small print.
usage: letters.py OUT_DIR FONT.ttf"""
import sys
import numpy as np
from PIL import Image, ImageDraw, ImageFont
from scipy.ndimage import gaussian_filter
from scipy.interpolate import splprep, splev
from plants import Leaf, walk, SS
from fish import noise, smooth

OUT, FONT = sys.argv[1], sys.argv[2]


def bez(p, n=60):
    p = np.asarray(p, float)
    t, _ = splprep(p.T, s=0, k=min(3, len(p) - 1))
    return np.stack(splev(np.linspace(0, 1, n), t), 1)


# Strokes in a box one unit high from the base line (1) to the tops (0).
GLYPH = {
    'F': (0.62, [[(.16, 1.06), (.17, .7), (.14, .35), (.16, .02)], [(.10, .06), (.32, .035), (.62, .05)], [(.15, .50), (.34, .475), (.52, .49)]]),
    'i': (0.30, [[(.14, 1.02), (.15, .75), (.13, .42)]]),
    's': (0.50, [[(.45, .50), (.36, .41), (.20, .42), (.12, .54), (.24, .67), (.38, .75), (.42, .90), (.28, 1.01), (.08, .95)]]),
    'h': (0.58, [[(.12, 1.03), (.13, .6), (.11, -.02)], [(.13, .66), (.26, .45), (.41, .45), (.46, .62), (.45, .82), (.48, 1.02)]]),
    'n': (0.58, [[(.12, 1.02), (.13, .75), (.11, .43)], [(.13, .64), (.26, .45), (.41, .45), (.46, .62), (.45, .82), (.48, 1.02)]]),
    'S': (0.62, [[(.56, .15), (.44, .02), (.24, .02), (.10, .17), (.15, .36), (.36, .49), (.52, .64), (.50, .88), (.32, 1.02), (.08, .92)]]),
    't': (0.42, [[(.18, .16), (.17, .5), (.18, .86), (.26, 1.01), (.38, .96)], [(.03, .44), (.2, .425), (.38, .43)]]),
    'y': (0.54, [[(.08, .43), (.14, .68), (.27, .88)], [(.48, .42), (.38, .74), (.25, 1.05), (.12, 1.30), (.0, 1.30)]]),
    'l': (0.27, [[(.13, -.02), (.12, .4), (.13, .85), (.23, 1.01)]]),
    'e': (0.52, [[(.10, .72), (.30, .70), (.43, .66), (.40, .50), (.26, .42), (.12, .52), (.08, .74), (.16, .95), (.32, 1.02), (.47, .92)]]),
}


def frond(L, p, w, seed):
    """One stroke of a letter: a ribbon with a stem and fine hair."""
    r = np.random.default_rng(seed)
    n = len(p)
    d = np.gradient(p, axis=0)
    d /= np.maximum(1e-6, np.hypot(d[:, 0], d[:, 1]))[:, None]
    nr = np.stack([-d[:, 1], d[:, 0]], 1)
    t = np.linspace(0, 1, n)
    wd = w * (0.12 + 0.88 * np.sin(np.pi * np.clip(t * 0.96 + 0.02, 0, 1)) ** 0.42) * (1 + 0.10 * np.sin(t * 40 + seed))
    L.poly(np.concatenate([p + nr * wd[:, None] * 0.5, (p - nr * wd[:, None] * 0.5)[::-1]]))
    L.lay(0.74, 0.7, 0.93 + 0.10 * L.noise(9).clip(-1.5, 1.5))
    L.stroke(p, w * 0.14, w * 0.08)
    L.lay(0.6, 0.5)
    for i in range(2, n - 1):
        for s in (-1, 1):
            for q in range(2):
                a = np.arctan2(d[i][1], d[i][0]) + s * (0.75 + 0.35 * r.random())
                c, _ = walk(r, *(p[i] + nr[i] * s * wd[i] * 0.35), a, 7, w * (0.075 + 0.075 * r.random()), 0.10)
                L.stroke(c, w * 0.045, w * 0.018)
        if i % 8 == 0:
            L.lay(0.55, 0.5)
    L.lay(0.55, 0.5)


def word(L, text, x, y, size, w, seed=1):
    for k, ch in enumerate(text):
        adv, strokes = GLYPH[ch]
        for j, s in enumerate(strokes):
            q = np.asarray(s) * size + [x, y]
            ln = np.hypot(*np.diff(bez(q), axis=0).T).sum()
            frond(L, bez(q, max(14, int(ln / (w * 0.22)))), w, seed + k * 7 + j)
        if ch == 'i':
            L.dot(x + .14 * size, y + .22 * size, w * 0.52)
            L.lay(0.85, 0.7)
            for a in np.linspace(0, 6.28, 16)[:-1]:
                L.stroke([(x + .14 * size, y + .22 * size), (x + .14 * size + w * .95 * np.cos(a), y + .22 * size + w * .95 * np.sin(a))], w * .05, w * .02)
            L.lay(0.6, 0.5)
        x += adv * size
    return x


def title():
    L = Leaf(1024, 830, "title")
    word(L, "Fish", 190, 40, 350, 50, 3)
    word(L, "in", 90, 520, 190, 30, 40)
    word(L, "Style", 330, 450, 262, 38, 60)
    L.out(0.05, fade=False).save(OUT + '/title.png')


def paper():
    """red: fibres and the unevenness of the wash, 512 square, repeats; green: brushed edge of the coat; blue: ripples of light."""
    rng = np.random.default_rng(77)
    n = 512
    def tile(scale, seed):
        g = np.random.default_rng(seed).standard_normal((n, n))
        f = np.fft.fft2(g)
        k = np.hypot(*np.meshgrid(np.fft.fftfreq(n), np.fft.fftfreq(n)))
        a = np.real(np.fft.ifft2(f * np.exp(-(k * scale) ** 2)))
        return a / a.std()
    fibre = np.zeros((n, n))
    im = Image.new('L', (n * 3, n * 3))
    d = ImageDraw.Draw(im)
    for i in range(1500):
        x, y, a = rng.random() * n, rng.random() * n, rng.random() * 6.28
        pts = [(x, y)]
        for _ in range(10):
            a += rng.normal(0, 0.25)
            pts.append((pts[-1][0] + 5 * np.cos(a), pts[-1][1] + 5 * np.sin(a)))
        for ox in range(3):
            for oy in range(3):
                d.line([(px + ox * n, py + oy * n) for px, py in pts], fill=int(60 + 120 * rng.random()), width=1)
    fibre = np.asarray(im, float)[n:2 * n, n:2 * n] / 255
    red = 0.5 + 0.055 * tile(1.6, 1) + 0.045 * tile(6, 2) + 0.05 * tile(60, 3) + 0.22 * (fibre - fibre.mean())
    # Streaks a wide brush leaves, along x.
    g = np.random.default_rng(5).standard_normal((n, n))
    ky, kx = np.meshgrid(np.fft.fftfreq(n), np.fft.fftfreq(n), indexing='ij')
    st = np.real(np.fft.ifft2(np.fft.fft2(g) * np.exp(-(kx * 90) ** 2 - (ky * 3.0) ** 2)))
    green = 0.5 + 0.17 * st / st.std()
    a = tile(26, 9)
    b = tile(17, 10)
    blue = np.exp(-np.abs(a) * 3.0) * 0.6 + np.exp(-np.abs(b) * 3.4) * 0.4
    blue = blue / blue.max()
    o = np.stack([red, green, blue, np.ones((n, n))], -1)
    Image.fromarray((np.clip(o, 0, 1) * 255).astype(np.uint8), 'RGBA').save(OUT + '/paper.png')


def small_print():
    chars = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789.,!?'-&:/"
    px = 84
    f = ImageFont.truetype(FONT, px)
    im, d, x, y, lines = Image.new('L', (1024, 640)), None, 6, 4, []
    d = ImageDraw.Draw(im)
    for c in chars:
        adv = f.getlength(c)
        l, t, r_, b = f.getbbox(c)
        w = int(max(r_, adv) - min(0, l)) + 10
        if x + w > 1018:
            x, y = 6, y + 124
        d.text((x - min(0, l) + 4, y), c, font=f, fill=255)
        lines.append('%s %d %d %d %.1f %.1f' % (c, x, y, w, adv, 4 - min(0, l)))
        x += w + 4
    a = np.asarray(im, float) / 255
    a = gaussian_filter(a, 0.6)
    z = np.zeros_like(a)
    Image.fromarray((np.stack([a * 0.96, z, z, a], -1) * 255).astype(np.uint8), 'RGBA').save(OUT + '/font.png')
    open(OUT + '/font.txt', 'w').write('\n'.join(lines))


title()
paper()
small_print()
