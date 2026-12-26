"""Draws the wax patterns of the sails, hulls, shirts and hems, all tiling. usage: patterns.py <assets folder> [sheet.png]
Value 255 is wax, about 128 is the second dye, 0 the ground."""
import sys
import numpy as np
from PIL import Image
from pack import tile

N, S = 512, 2
M = N * S
v, u = np.mgrid[0:M, 0:M] / M
rng = np.random.default_rng(5)
AA = 1.6 / M


def cov(d):
    """Cover of a shape from its signed distance (inside is negative)."""
    return np.clip(0.5 - d / AA, 0, 1)


def over(a, d, val):
    c = cov(d)
    return a * (1 - c) + val * c


def rep(x, n):
    """Position within one of n repeats, -0.5..0.5 of a repeat."""
    return (x * n) % 1 - 0.5


def ell(x, y, a, b):
    k = np.sqrt((x / a) ** 2 + (y / b) ** 2) + 1e-9
    return (k - 1) * min(a, b)


def rot(x, y, t):
    c, s = np.cos(t), np.sin(t)
    return x * c + y * s, y * c - x * s


def torus(cx, cy):
    return (u - cx + 0.5) % 1 - 0.5, (v - cy + 0.5) % 1 - 0.5


def dots(a, n, r, val=1.0, shift=True):
    row = np.floor(v * n)
    x, y = rep(u + (0.5 / n) * (row % 2 if shift else 0), n), rep(v, n)
    return over(a, (np.hypot(x, y) - r) / n, val)


Z = np.zeros((M, M))


def plain():
    return dots(Z, 16, 0.10)


def parang():
    a = Z
    n = 4
    s, t = (u + v) * n, (u - v) * n
    b = s % 1 - 0.5
    # A row of leaning blades between beaded cords.
    k = (t * 1.0 + 0.32 * np.sin(b * 2 * np.pi)) % 1 - 0.5
    blade = np.maximum(np.abs(k) - 0.33 * np.cos(np.clip(b / 0.36, -1, 1) * np.pi / 2) ** 0.6, np.abs(b) - 0.36)
    a = over(a, blade / n / 1.5, 1.0)
    a = over(a, (blade + 0.10) / n / 1.5, 0.5)
    cord = 0.5 - np.abs(b)
    a = over(a, (cord - 0.055) / n / 1.5, 1.0)
    bead = np.hypot(cord, ((t * 4) % 1 - 0.5) / 4)
    return over(a, (bead - 0.03) / n / 1.5, 0.0)


def kawung():
    a, n = Z, 4
    for ox, oy in ((0, 0), (0.5, 0.5)):
        x, y = rep(u + ox / n, n), rep(v + oy / n, n)
        for q in range(4):
            p, r = rot(x, y, np.pi / 4 + q * np.pi / 2)
            d = ell(p - 0.335, r, 0.27, 0.165)
            a = over(a, d / n, 1.0)
            a = over(a, ell(p - 0.36, r, 0.17, 0.085) / n, 0.5)
            a = over(a, ell(p - 0.36, r, 0.10, 0.022) / n, 1.0)
        a = over(a, (np.hypot(x, y) - 0.045) / n, 1.0)
    return a


def cloud():
    a = Z
    f = np.full((M, M), 9.0)
    for i in range(3):
        cx, cy = [(0.28, 0.24), (0.76, 0.52), (0.26, 0.78)][i]
        for ox, oy, r in ((0, 0, 0.13), (0.12, 0.03, 0.10), (-0.13, 0.03, 0.10), (0.03, -0.09, 0.09), (0.21, 0.06, 0.06), (-0.21, 0.06, 0.055)):
            x, y = torus(cx + ox, cy + oy)
            f = np.minimum(f, np.hypot(x, y * 1.25) - r)
    for k, (d, val) in enumerate(((0.045, 1), (0.036, 0.0), (0.012, 1), (0.003, 0.5), (-0.030, 1), (-0.039, 0.5), (-0.068, 1))):
        a = over(a, f - d, val)
    return a


def tumpal():
    a, n = Z, 4
    x, y = rep(u, n) * 2, 1 - v
    for w, val in ((0.93, 1), (0.80, 0.5), (0.52, 1), (0.42, 0.0)):
        top = 0.90 - (0.93 - w) * 0.9
        d = np.maximum(np.abs(x) - w * np.clip(1 - y / top, 0, 1) ** 0.8, y - top)
        a = over(a, d / n * 0.45, val)
    for k in range(4):
        a = over(a, np.hypot(x * 0.5, (y - 0.12 - k * 0.11) * n / 2 * 0.9) / n - 0.007, 1.0)
    X = np.abs(rep(u + 0.5 / n, n))
    a = over(a, np.hypot(X / n, y - 0.80) - 0.016, 1.0)
    return a


def nitik():
    a, n = Z, 8
    x, y = rep(u, n), rep(v, n)
    for q in range(4):
        p, r = rot(x, y, q * np.pi / 2)
        a = over(a, (np.maximum(np.abs(p - 0.24) - 0.085, np.abs(r) - 0.05)) / n, 1.0)
        a = over(a, (np.maximum(np.abs(p - 0.40) - 0.03, np.abs(r) - 0.05)) / n, 0.5)
    a = over(a, (np.maximum(np.abs(x), np.abs(y)) - 0.07) / n, 0.5)
    X, Y = rep(u + 0.5 / n, n), rep(v + 0.5 / n, n)
    return over(a, (np.maximum(np.abs(X), np.abs(Y)) - 0.075) / n, 1.0)


def scales():
    a, n = Z, 6
    for k in range(-2, 3):
        row = np.floor(v * n * 2) + k
        x = rep(u + (0.5 / n) * (row % 2), n)
        y = v * n - row * 0.5
        r = np.hypot(x, y)
        for e, val in ((0.60, 1), (0.53, 0), (0.40, 0.5), (0.24, 1), (0.17, 0.5)):
            a = over(a, (r - e) / n, val)
    return a


def stars():
    a, n = dots(Z, 24, 0.07), 4
    for ox, oy, s in ((0, 0, 1), (0.5, 0.5, 0.8)):
        x, y = rep(u + ox / n, n), rep(v + oy / n, n)
        r, t = np.hypot(x, y), np.arctan2(y, x)
        e = s * (0.20 + 0.16 * np.abs(np.cos(t * 4)) ** 1.6)
        a = over(a, (r - e - 0.03) * 0.6 / n, 0)
        a = over(a, (r - e) * 0.6 / n, 1.0)
        a = over(a, (r - e * 0.62) * 0.6 / n, 0.5)
        a = over(a, (r - 0.07 * s) / n, 1.0)
    return a


def checks():
    a, n = Z, 4
    x, y = np.floor(u * n) % 2, np.floor(v * n) % 2
    a = np.where(x == y, 0.0, 1.0)
    a = np.where((x == y) & (x == 1), 0.5, a)
    X, Y = rep(u, n), rep(v, n)
    a = over(a, (0.47 - np.maximum(np.abs(X), np.abs(Y))) / n, 1.0)
    return over(a, (np.maximum(np.abs(X), np.abs(Y)) - 0.12) / n, 1.0)


def waves():
    a, n = Z, 5
    for k in range(-1, 3):
        row = np.floor(v * n * 3) + k
        x, y = rep(u + (0.5 / n) * (row % 2), n), v * n - row / 3
        r = np.hypot(x, y)
        for e, val in ((0.62, 1), (0.55, 0), (0.44, 1), (0.37, 0), (0.26, 1), (0.19, 0.5)):
            a = over(a, (r - e) / n, val)
    return a


def fern():
    a, n = Z, 4
    X = u * n
    col = np.floor(X)
    x = X - col - 0.5 + 0.07 * np.sin(v * 4 * np.pi + col * np.pi)
    a = over(a, (np.abs(x) - 0.022) / n, 1.0)
    for side in (-1, 1):
        y = v * 12 + side * 0.25 + col * 0.5
        y = y % 1 - 0.5
        p, r = rot(x * side - 0.03, y / 12 * n, -0.7)
        a = over(a, ell(p - 0.19, r, 0.19, 0.055) / n, 1.0)
        a = over(a, ell(p - 0.21, r, 0.12, 0.020) / n, 0.5)
    return a


def lurik():
    a = Z
    for c, w, val in ((0.10, 0.045, 1), (0.10, 0.022, 0.5), (0.22, 0.008, 1), (0.27, 0.008, 1), (0.50, 0.085, 0.5), (0.41, 0.006, 1), (0.59, 0.006, 1), (0.73, 0.008, 1), (0.78, 0.008, 1), (0.90, 0.03, 1)):
        a = over(a, np.abs(u - c) - w, val)
    y = (v * 32) % 1 - 0.5
    return over(a, np.hypot(u - 0.5, y / 32) - 0.007, 1.0)


def rosette():
    a, n = Z, 2
    for ox, oy, p, s in ((0, 0, 8, 1), (0.5, 0.5, 6, 0.72)):
        x, y = rep(u + ox / n, n), rep(v + oy / n, n)
        r, t = np.hypot(x, y), np.arctan2(y, x)
        for e, w, val in ((0.42, 0.055, 1), (0.375, 0.055, 0.5), (0.28, 0.04, 1), (0.235, 0.04, 0), (0.15, 0.02, 1), (0.10, 0.0, 0.5), (0.045, 0, 1)):
            a = over(a, (r - s * (e + w * np.cos(p * t))) / n * 0.85, val)
        k = (t / (2 * np.pi) * p * 3) % 1 - 0.5
        a = over(a, np.hypot(r - 0.335 * s, k * 2 * np.pi * 0.335 * s / (p * 3)) / n - 0.006, 1.0)
    return a


def fret():
    a, n = Z, 4
    x, y = u * n, v * n
    p = np.array([[1, 1, 1, 1, 1, 1, 1, 0], [1, 0, 0, 0, 0, 0, 1, 0], [1, 0, 1, 1, 1, 0, 1, 0], [1, 0, 1, 0, 1, 0, 1, 0], [1, 0, 1, 0, 0, 0, 1, 0],
                  [1, 0, 1, 1, 1, 1, 1, 0], [1, 0, 0, 0, 0, 0, 0, 0], [1, 1, 1, 1, 1, 1, 1, 1]], float)
    i, j = (np.floor(y * 8) % 8).astype(int), (np.floor(x * 8) % 8).astype(int)
    a = p[i, j]
    return np.where((a == 0) & (np.floor(y) % 2 == np.floor(x) % 2), 0.5, a)


def lotus():
    a, n = Z, 2
    for ox, oy in ((0, 0), (0.5, 0.5)):
        x, y = rep(u + ox / n, n), rep(v + oy / n, n) - 0.16
        for t in (1.25, -1.25, 0.85, -0.85, 0.45, -0.45, 0):
            p, r = rot(x, -y, np.pi / 2 - t)
            L = 0.38 - 0.05 * abs(t)
            q = np.clip(p / L, 0, 1)
            w = 0.105 * np.sin(np.pi * q ** 0.75)
            d = np.where((p > 0) & (p < L), np.abs(r) - w, 0.05 + np.abs(p - L * (p > 0)))
            a = over(a, d / n, 1.0)
            a = over(a, (d + 0.022) / n, 0.5)
            a = over(a, np.maximum(np.abs(r) - 0.008, np.abs(p - L * 0.5) - L * 0.25) / n, 1.0)
        a = over(a, ell(x, y - 0.02, 0.12, 0.03) / n, 1.0)
    return a


def fishes():
    a, n = Z, 3
    for ox, oy, f in ((0, 0, 1), (0.5, 0.5, -1)):
        x, y = rep(u + ox / n, n) * f, rep(v + oy / n, n)
        body = np.where(np.abs(x) < 0.30, np.abs(y) - 0.13 * np.cos(np.clip((x - 0.03) / 0.33, -1, 1) * np.pi / 2) ** 0.8, 9)
        body = np.where(np.abs(x) < 0.30, body, 0.2)
        tail = np.maximum(np.abs(y) - (0.02 + (-x - 0.24) * 0.9), np.maximum(-x - 0.40, x + 0.24))
        d = np.minimum(body, tail)
        a = over(a, d / n * 0.8, 1.0)
        a = over(a, (d + 0.022) / n * 0.8, 0.5)
        for k in (-0.12, -0.03, 0.06):
            g = np.abs(np.hypot(x - k + 0.08, y) - 0.10)
            a = np.where(body < -0.02, over(a, np.maximum(g - 0.007, k - 0.02 - x) / n, 1.0), a)
        a = over(a, (np.hypot(x - 0.2, y - 0.015) - 0.018) / n, 1.0)
    return a


def diamonds():
    a, n = Z, 4
    x, y = rep(u, n), rep(v, n)
    d = np.abs(x) + np.abs(y)
    for e, val in ((0.47, 1), (0.42, 0.5), (0.30, 1), (0.25, 0), (0.12, 1), (0.06, 0.5)):
        a = over(a, (d - e) / n * 0.7, val)
    X, Y = rep(u + .5 / n, n), rep(v + .5 / n, n)
    return over(a, (np.hypot(X, Y) - 0.05) / n, 1.0)


def spirals():
    a, n = Z, 3
    for ox, oy, f in ((0, 0, 1), (0.5, 0.5, -1)):
        x, y = rep(u + ox / n, n) * f, rep(v + oy / n, n)
        r, t = np.hypot(x, y), np.arctan2(y, x)
        k = (r / 0.115 - t / (2 * np.pi)) % 1 - 0.5
        band = np.maximum(np.abs(k) * 0.115 - 0.032, r - 0.34)
        a = over(a, band / n, 1.0)
        a = over(a, np.maximum(np.abs(k) * 0.115 - 0.010, r - 0.33) / n, 0.5)
    return dots_between(a, n)


def dots_between(a, n):
    for ox, oy in ((0.5, 0), (0, 0.5)):
        x, y = rep(u + ox / n, n), rep(v + oy / n, n)
        a = over(a, (np.hypot(x, y) - 0.05) / n, 1.0)
        for q in range(6):
            a = over(a, (np.hypot(x - 0.11 * np.cos(q * np.pi / 3), y - 0.11 * np.sin(q * np.pi / 3)) - 0.022) / n, 1.0)
    return a


def rays():
    """Long flames running up the cloth."""
    a, n = Z, 6
    for w, val in ((0.40, 1), (0.30, 0.5), (0.08, 1)):
        x = rep(u + 0.022 * np.sin(v * 4 * np.pi), n)
        a = over(a, (np.abs(x) - w * (0.55 + 0.45 * np.cos(v * 4 * np.pi))) / n * 0.8, val)
    return a


def leaves():
    a, n = Z, 3
    k = np.sin(u * 2 * np.pi * n) * 0.12
    y = rep(v, n) + k
    a = over(a, (np.abs(y) - 0.018) / n * 0.8, 1.0)
    for i in range(2):
        X = (u * n * 2 + i * 0.5) % 1 - 0.5
        side = 1 if i else -1
        p, r = rot(X * 0.5 + 0.1, y * side, 0.95)
        a = over(a, ell(p - 0.19, r, 0.17, 0.075) / n, 1.0)
        a = over(a, ell(p - 0.19, r, 0.12, 0.042) / n, 0.5)
        a = over(a, np.maximum(np.abs(r) - 0.008, np.abs(p - 0.17) - 0.12) / n, 1.0)
    return a


def wood():
    g = np.zeros((M, M))
    for k in range(9):
        y0 = (k + 0.5) / 9
        w = 0.012 * np.sin(2 * np.pi * (u * (1 + k % 3) + k * 0.37))
        y = (v - y0 - w + 0.5) % 1 - 0.5
        g = over(g, np.abs(y) - 0.0045 * (1 + 0.6 * np.sin(2 * np.pi * (u * 2 + k * 0.21))), 0.75)
    return g


def straw():
    """Hat weave: v runs from the tip to the rim."""
    a = over(Z, np.abs(rep(u, 24)) / 24 - 0.0022, 0.55)
    return over(a, np.abs(rep(v, 7)) / 7 - 0.006, 0.9)


def bands():
    a = Z
    for c, w, val in ((0.5, 0.28, 0.5), (0.5 - 0.30, 0.02, 1), (0.5 + 0.30, 0.02, 1)):
        a = over(a, np.abs(v - c) - w, val)
    x = rep(u, 8)
    return over(a, (np.abs(x) + np.abs(v - 0.5) * 8 / 1.6 * 0.5 - 0.42) / 8, 1.0)


def nets():
    a, n = Z, 5
    p, q = rep(u + 0.02 * np.sin(v * 2 * np.pi * n), n), rep(v + 0.02 * np.sin(u * 2 * np.pi * n), n)
    d = np.minimum(np.abs(p), np.abs(q))
    a = over(a, (d - 0.035) / n, 1.0)
    X, Y = rep(u + .5 / n, n), rep(v + .5 / n, n)
    a = over(a, (np.hypot(X, Y) - 0.20) / n, 0.5)
    return over(a, (np.hypot(X, Y) - 0.07) / n, 1.0)


# The order is what Gear.java and Boats.java count on: only add at the end.
ALL = [plain, parang, kawung, cloud, tumpal, nitik, scales, stars, checks, waves, fern, lurik, rosette, fret, lotus, fishes, diamonds, spirals, rays, leaves,
       wood, straw, bands, nets]


def main():
    out = []
    for f in ALL:
        a = np.clip(f(), 0, 1).reshape(N, S, N, S).mean((1, 3))
        out.append((a * 255 + 0.5).astype(np.uint8))
    l = np.stack(out).reshape(-1, 4, N, N).transpose(0, 2, 3, 1)
    tile(sys.argv[1] + '/patterns.bin', l)
    if len(sys.argv) > 2:
        c = np.concatenate([np.concatenate(out[i:i + 6], 1) for i in range(0, 24, 6)], 0)
        Image.fromarray(c[::2, ::2]).save(sys.argv[2])


main()
