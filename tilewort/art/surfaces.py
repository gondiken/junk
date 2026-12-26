"""Shared surfaces: the hand-cut tile shape, crackled glaze, raw clay."""
import sys
import numpy as np
from PIL import Image, ImageDraw
from scipy import ndimage as nd
from scipy.spatial import cKDTree

out = sys.argv[1]
SPAN = 1.7     # the tile picture covers this many tile widths


def edge(gap=.0, wave=.030):
    pts = []
    for k in range(6):
        a, b = np.radians(60 * k - 90), np.radians(60 * k - 30)
        p, q = np.array([np.cos(a), np.sin(a)]) / 3 ** .5, np.array([np.cos(b), np.sin(b)]) / 3 ** .5
        nrm = np.array([np.cos((a + b) / 2), np.sin((a + b) / 2)])
        t = np.linspace(0, 1, 40, endpoint=False)[:, None]
        # Half a turn around an edge's middle maps the edge onto itself, so equal tiles always fit.
        pts.append(p + (q - p) * t + nrm * wave * np.sin(2 * np.pi * t))
    return np.vstack(pts)


def tile(n=512, k=4):
    m = n * k // 2
    im = Image.new('L', (m, m))
    ImageDraw.Draw(im).polygon([((x / SPAN + .5) * m, (y / SPAN + .5) * m) for x, y in edge()], fill=1)
    a = np.asarray(im, bool)
    unit = SPAN / m
    d = (nd.distance_transform_edt(a) - nd.distance_transform_edt(~a)) * unit
    d = nd.gaussian_filter(d, .006 / unit)
    # A soft shoulder, and a face that is very slightly hollow, as pressed clay dries.
    s = np.clip((d - .012) / .075, 0, 1)
    h = np.sqrt(1 - (1 - s) ** 2) * .032 - .010 * np.clip(d / .5, 0, 1)
    gy, gx = np.gradient(h, unit)
    c = lambda v: np.asarray(Image.fromarray(v.astype(np.float32)).resize((n, n), Image.BOX))
    r = np.dstack([c(gx) * .4 + .5, c(gy) * .4 + .5, c(d) * 2.5 + .5])
    Image.fromarray((np.clip(r, 0, 1) * 255 + .5).astype(np.uint8), 'RGB').save(f'{out}/tile.png')


def wrapped(n, sigma, seed):
    z = nd.gaussian_filter(np.random.default_rng(seed).normal(size=(n, n)), sigma, mode='wrap')
    return z / z.std()


def cracks(n, count, seed, width):
    """Crazing: straight-ish cracks that meet each other, broad cells split by finer ones."""
    r = np.random.default_rng(seed)
    p = r.random((count, 2)) * n
    for _ in range(2):     # even the cells out a little
        q = np.vstack([p + [i * n, j * n] for i in (-1, 0, 1) for j in (-1, 0, 1)])
        g = np.stack(np.meshgrid(np.arange(0, n, 4), np.arange(0, n, 4), indexing='ij'), -1).reshape(-1, 2)
        who = cKDTree(q).query(g)[1] % count
        # Points near the wrap are left alone: averaging across it would tear them away.
        for i in range(count):
            z = g[who == i]
            if len(z) and np.ptp(z[:, 0]) < n / 2 and np.ptp(z[:, 1]) < n / 2:
                p[i] = p[i] * .5 + z.mean(0) * .5
    q = np.vstack([p + [i * n, j * n] for i in (-1, 0, 1) for j in (-1, 0, 1)])
    yy, xx = np.mgrid[0:n, 0:n].astype(float)
    yy += 2.4 * wrapped(n, 9, seed + 1)
    xx += 2.4 * wrapped(n, 9, seed + 2)
    d, _ = cKDTree(q).query(np.stack([yy, xx], -1).reshape(-1, 2), k=2)
    gap = (d[:, 1] - d[:, 0]).reshape(n, n)
    v = np.clip(1.4 + .8 * wrapped(n, 14, seed + 3), .15, 2.2)
    return np.exp(-(gap / width) ** 2) * np.clip(v, 0, 1.3) / 1.3


def crackle(n=512):
    c = np.maximum(cracks(n, 46, 1, 1.15), .5 * cracks(n, 210, 9, 1.0))
    w = wrapped(n, 34, 5) * 1.0 + wrapped(n, 13, 6) * .22
    gy, gx = np.gradient(np.pad(w, 1, mode='wrap'))
    gx, gy = gx[1:-1, 1:-1], gy[1:-1, 1:-1]
    r = np.dstack([gx * 6 * .5 + .5, gy * 6 * .5 + .5, np.clip(c, 0, 1)])
    Image.fromarray((np.clip(r, 0, 1) * 255 + .5).astype(np.uint8), 'RGB').save(f'{out}/crackle.png')


def clay(n=512):
    """Unglazed clay with grog: matt, with scraper marks and small pits."""
    r = np.random.default_rng(3)
    drag = nd.gaussian_filter(r.normal(size=(n, n)), (1.2, 26), mode='wrap')
    h = drag / drag.std() * .5 + wrapped(n, 1.1, 8) * .5 + wrapped(n, 40, 2) * .4
    spots = np.zeros((n, n))
    for _ in range(520):
        y, x = r.integers(0, n, 2)
        spots[y, x] = r.choice([-1, 1], p=[.6, .4]) * r.uniform(8, 60)
    spots = nd.gaussian_filter(spots, 1.2, mode='wrap')
    h += np.minimum(spots, 0) * 1.4
    gy, gx = np.gradient(np.pad(h, 1, mode='wrap'))
    tone = .5 + .025 * wrapped(n, 50, 4) + .05 * wrapped(n, 2, 5) + .10 * np.clip(spots, -3, 3)
    p = np.dstack([gx[1:-1, 1:-1] * .3 + .5, gy[1:-1, 1:-1] * .3 + .5, tone])
    Image.fromarray((np.clip(p, 0, 1) * 255 + .5).astype(np.uint8), 'RGB').save(f'{out}/clay.png')


tile()
crackle()
clay()
