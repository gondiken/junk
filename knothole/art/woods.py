"""Makes the eight tileable material pictures in assets/ (wood0.jpg to wood7.jpg).

Red is the tone from dark to light, green the pores and scratches, blue how the fibres tilt, which is what makes real
veneer shimmer as you move past it. The grain runs along x.

Usage: woods.py Wood048_1K-JPG_Color.jpg assets   (Wood048 is by ambientCG, CC0)
"""
import sys
import numpy as np
from PIL import Image
from scipy.ndimage import gaussian_filter, map_coordinates

N = 1024
rng = np.random.default_rng(7)
Y, X = np.mgrid[0:N, 0:N].astype(np.float32)


def noise(sx, sy, seed=None):
    """Smooth periodic noise with the given feature sizes in pixels, about -1..1."""
    r = np.random.default_rng(seed) if seed is not None else rng
    n = gaussian_filter(r.standard_normal((N, N)).astype(np.float32), (sy, sx), mode="wrap")
    return n / (np.abs(n).max() + 1e-9)


def warp(a, dx, dy):
    return map_coordinates(a, [Y + dy, X + dx], order=1, mode="wrap")


def norm(a, lo=2, hi=98):
    p, q = np.percentile(a, [lo, hi])
    return np.clip((a - p) / (q - p), 0, 1)


def pores(length, density, seed):
    r = np.random.default_rng(seed)
    p = (r.random((N, N)) > 1 - density).astype(np.float32)
    return norm(gaussian_filter(p, (0.7, length), mode="wrap"), 5, 99.7)


def save(i, tone, fine, tilt, out):
    a = np.stack([tone, fine, tilt], -1)
    Image.fromarray((np.clip(a, 0, 1) * 255).astype(np.uint8)).save(f"{out}/wood{i}.jpg", quality=88, subsampling=0)


def rings(freq, wobble, seed):
    """Growth rings cut lengthways: stripes across y whose phase wanders slowly along x."""
    ph = Y / N * freq + wobble * noise(220, 60, seed) + wobble * 0.35 * noise(90, 18, seed + 1)
    f = ph - np.floor(ph)
    return np.where(f < 0.8, f / 0.8, (1 - f) / 0.2) ** 1.5


def main(photo, out):
    im = np.asarray(Image.open(photo).convert("L").resize((N, N)), np.float32)
    im -= gaussian_filter(im, 160, mode="wrap")
    crown = norm(im, 0.5, 99.5)
    save(0, 0.15 + 0.85 * crown, 1 - 0.5 * pores(9, 0.02, 1), norm(noise(70, 40, 2)), out)

    # 1: pale, close-grained, with a curl running across the grain (maple, sycamore, holly)
    curl = np.sin((X / N * 22 + 3.4 * noise(90, 70, 3) + 1.6 * noise(30, 34, 4)) * 2 * np.pi) * 0.5 + 0.5
    tone = 0.62 + 0.16 * noise(260, 14, 5) + 0.2 * noise(70, 1.1, 6) + 0.16 * (rings(17, 1.3, 41) - 0.4) + 0.1 * (curl - 0.5)
    save(1, tone, 1 - 0.25 * pores(5, 0.01, 7), 0.15 + 0.7 * curl, out)

    # 2: quarter-sawn oak: straight lines with bright flakes lying across them
    fl = norm(noise(7, 26, 8) + 0.3 * noise(3, 9, 9), 70, 99.5)
    tone = 0.5 + 0.38 * (rings(34, 1.1, 10) - 0.4) + 0.12 * noise(80, 1.2, 12) + 0.35 * fl
    save(2, tone, 1 - 0.75 * pores(14, 0.03, 13), 0.35 + 0.5 * fl, out)

    # 3: bird's-eye: straight grain that bends round small round eyes
    dx = np.zeros((N, N), np.float32); dy = dx.copy(); eye = dx.copy()
    r = np.random.default_rng(14)
    for _ in range(150):
        cx, cy, s = r.random() * N, r.random() * N, r.uniform(7, 15)
        ex = (X - cx + N / 2) % N - N / 2; ey = (Y - cy + N / 2) % N - N / 2
        g = np.exp(-(ex ** 2 * 0.6 + ey ** 2) / (2 * s * s))
        dy += ey * g * 0.95; eye += np.exp(-(ex ** 2 * 0.6 + ey ** 2) / (s * s * 0.5)) - 0.55 * np.exp(-(ex ** 2 * .6 + ey ** 2) / (s * s * 0.09))
    base = 0.6 + 0.5 * noise(150, 6, 15) + 0.35 * noise(120, 2.2, 16)
    save(3, warp(base, dx, -dy) + 0.02 - 0.28 * eye, 1 - 0.3 * pores(5, 0.01, 17), np.clip(0.4 + 0.5 * eye, 0, 1), out)

    # 4: burl: grain folded over itself again and again
    a, b = noise(38, 38, 18) * 150, noise(38, 38, 19) * 150
    q = warp(noise(16, 16, 20), a, b)
    s = np.sin((q * 5 + noise(60, 60, 21) * 5) * np.pi) * 0.5 + 0.5
    kn = norm(-noise(7, 7, 22), 97, 99.9)
    save(4, 0.25 + 0.6 * s + 0.15 * noise(3, 3, 23) - 0.5 * kn, 1 - 0.4 * pores(1.5, 0.02, 24), norm(warp(noise(24, 24, 25), a, b)), out)

    # 5: rosewood and zebrano: bold dark stripes of uneven width
    ph = Y / N * 21 + 1.7 * noise(260, 50, 26) + 0.6 * noise(130, 14, 27)
    st = norm(np.sin(ph * 2 * np.pi) + 0.9 * noise(300, 9, 28))
    save(5, 0.12 + 0.8 * st + 0.1 * noise(70, 1.3, 29), 1 - 0.8 * pores(11, 0.03, 30), norm(noise(90, 30, 31)), out)

    # 6: mother-of-pearl: contour bands like the layers in a shell; blue holds the phase of the colours
    p = 5 * noise(120, 70, 32) + 1.6 * noise(40, 26, 33)
    save(6, 0.72 + 0.2 * np.sin(p * 2 * np.pi * 1.5) + 0.1 * noise(14, 8, 34), 1 - 0.12 * pores(3, 0.01, 35), norm(np.sin(p * 2.1) + .4 * noise(30, 30, 36)), out)

    # 7: brushed brass
    save(7, 0.62 + 0.25 * noise(60, 0.7, 37) + 0.2 * noise(200, 90, 38), 1 - 0.2 * pores(30, 0.01, 39), 0.5 + 0.4 * noise(50, 1, 40), out)


main(sys.argv[1], sys.argv[2])
