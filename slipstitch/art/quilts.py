"""The quilting of each mountain's snow: seams, the padding that swells between them and which patch is which."""
import math
import sys
import numpy as np
from scipy.ndimage import distance_transform_edt, gaussian_filter
from tiles import u8, write

N = 1024
METRES = 10.0


def finish(edge, patch, running=True, soft=26, puff=1.0):
    """edge: True on the seam lines (one pixel wide), patch: a value 0..1 per area."""
    e3 = np.tile(edge, (3, 3))
    d, (iy, ix) = distance_transform_edt(~e3, return_indices=True)
    c = slice(N, 2 * N)
    d, iy, ix = d[c, c], iy[c, c], ix[c, c]
    h = 1 - np.exp(-d / soft)
    h = gaussian_filter(h, 1.2, mode='wrap')
    gy = (np.roll(h, -1, 0) - np.roll(h, 1, 0)) * 0.5
    gx = (np.roll(h, -1, 1) - np.roll(h, 1, 1)) * 0.5
    # Running stitch along the seam: dashes by where along the seam the nearest point lies.
    along = (np.sin((ix + iy) * 2 * math.pi / 26) > -0.35) if running else np.ones_like(h, bool)
    seam = np.clip(2.9 - d, 0, 1) * along
    seam = gaussian_filter(seam.astype(np.float32), 0.6, mode='wrap')
    s = 13.0 * puff
    return np.dstack([u8(-gx * s), u8(-gy * s), u8(seam, 0, 1), u8(patch, 0, 1)])


def edges(area):
    return (area != np.roll(area, 1, 0)) | (area != np.roll(area, 1, 1))


y, x = np.mgrid[0:N, 0:N].astype(np.float64) / N
rng = np.random.default_rng(8)


def table(area, n=4096):
    t = rng.uniform(0, 1, n)
    return t[area.astype(int) % n]


def diamonds():
    a, b = np.floor((x * 3 + y * 2) % 6), np.floor((x * 3 - y * 2) % 6)
    area = (np.floor(x * 3 + y * 2) % 6) * 7 + (np.floor(x * 3 - y * 2) % 6)
    return finish(edges(area), table(area))


def waves():
    """Rows of overlapping shells."""
    k = 4
    best = np.full((N, N), -1.0)
    ring = np.zeros((N, N))
    for r in range(-3, k * 2 + 2):
        off = 0.5 * (r % 2)
        cy = (r + 1) / (k * 2)
        for c in range(-1, k + 2):
            cx = (c + off) / k
            d = np.hypot(x - cx, (y - cy)) * k
            inside = (d < 0.5 * 1.16) & (y <= cy)
            ring[inside] = (r % (k * 2)) * 100 + (c % k) * 10 + np.floor(d[inside] / 0.195)
    return finish(edges(ring), table((ring // 10)), soft=16, puff=0.75)


def patches():
    """Squares and bars cut from different whites."""
    k = 4
    cx, cy = np.floor(x * k), np.floor(y * k)
    fx, fy = x * k % 1, y * k % 1
    kind = (cx + cy) % 2
    bars = np.floor(np.where((cx % 2) == 0, fx, fy) * 3)
    tri = (fx + fy > 1).astype(float)
    area = cx * 64 + cy * 8 + np.where(kind == 0, bars, 4 + tri)
    return finish(edges(area), table(area), soft=20)


def hexes():
    k = 4
    sx, sy = x * k, y * k * 7 / 8 * 8 / 7
    best, area = np.full((N, N), 9.0), np.zeros((N, N))
    rows = 4
    for r in range(-1, rows + 2):
        for c in range(-1, k + 2):
            px, py = (c + 0.5 * (r % 2)) / k, r / rows
            d = np.hypot(x - px, (y - py))
            m = d < best
            best[m] = d[m]
            area[m] = (r % rows) * 16 + (c % k)
    return finish(edges(area), table(area), soft=24)


def echo():
    """Wandering parallel lines, as in contour quilting."""
    f = 2 * math.pi
    v = x * 7 + 0.55 * np.sin(y * f + 0.6 * np.sin(x * f)) + 0.28 * np.sin(y * f * 2 + x * f)
    area = np.floor(v) % 7
    return finish(edges(area), table(area), soft=18, puff=0.8)


def stars():
    """Blue-cloth darning pattern: crossing dashes that make stars."""
    k = 3
    fx, fy = (x * k) % 1 - 0.5, (y * k) % 1 - 0.5
    ax, ay = np.abs(fx), np.abs(fy)
    area = (np.floor(x * k) * 8 + np.floor(y * k)) * 32
    area += np.where(ax > ay, 0, 1) * 16 + (np.abs(ax - ay) < 0.13) * 8 + (ax + ay < 0.42) * 4 + (fx > 0) * 2 + (fy > 0)
    return finish(edges(area), table(area), soft=12, puff=0.55)


if __name__ == '__main__':
    for i, f in enumerate([diamonds, waves, patches, hexes, stars, echo]):
        write('%s/quilt%d.bin' % (sys.argv[1], i), [f()])
