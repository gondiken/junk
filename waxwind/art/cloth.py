"""Bakes the cloth itself: R crackle veins, G blotches of dye, B billows for the cloud edges, A weave. Tiles.
usage: cloth.py <assets folder> [picture.png]"""
import sys
import numpy as np
from PIL import Image
from scipy.ndimage import distance_transform_edt, gaussian_filter
from scipy.spatial import cKDTree
from pack import tile

N = 1024
rng = np.random.default_rng(11)


def field(power, lo, hi):
    """Tiling noise with features between lo and hi waves per tile."""
    f = np.hypot(np.fft.fftfreq(N)[:, None], np.fft.fftfreq(N)[None]) * N
    a = np.where((f >= lo) & (f <= hi), 1 / np.maximum(f, 1) ** power, 0)
    x = np.fft.ifft2(np.fft.fft2(rng.standard_normal((N, N))) * a).real
    return x / x.std()


def cells(n, wx, wy):
    """Distance to the borders between n random cells, seen through a wobble."""
    p = rng.random((n, 2)) * N
    q = np.concatenate([p + (i * N, j * N) for i in (-1, 0, 1) for j in (-1, 0, 1)])
    y, x = np.mgrid[0:N, 0:N].astype(float)
    d, i = cKDTree(q).query(np.stack([y + wy, x + wx], -1).reshape(-1, 2), k=2, workers=-1)
    a, b = q[i[:, 0]], q[i[:, 1]]
    return ((d[:, 1] ** 2 - d[:, 0] ** 2) / (2 * np.linalg.norm(a - b, axis=1) + 1e-6)).reshape(N, N)


def main():
    # Cracked wax: long broken lines with finer ones between, each vein swelling and dying out.
    veins = np.zeros((N, N))
    for n, w, keep in ((42, 1.5, 0.1), (150, 1.0, 0.45), (420, 0.7, 0.9)):
        d = cells(n, 7 * field(1.6, 2, 60), 7 * field(1.6, 2, 60))
        live = np.clip((field(1.2, 2, 14) - keep + 0.6) * 1.4, 0, 1)
        width = w * (0.7 + 0.5 * np.clip(field(1.0, 4, 40), -1, 1))
        veins = np.maximum(veins, np.clip(1.3 - d / np.maximum(width, 0.2), 0, 1) * live)
        veins = np.maximum(veins, 0.35 * np.exp(-d / (3.5 * w)) * live)
    blot = field(1.5, 1, 90) * 0.6 + field(0.6, 30, 220) * 0.35
    bil = np.zeros((N, N))
    for k, (lo, hi, g) in enumerate(((3, 9, 1.0), (9, 22, 0.35))):
        bil += g * np.abs(field(0.8, lo, hi))
    y, x = np.mgrid[0:N, 0:N]
    # Plain weave, 256 threads each way with uneven thickness.
    tx, ty = field(0.4, 0, 512)[0] * 0.25, field(0.4, 0, 512)[:, 0] * 0.25
    a, b = np.cos(2 * np.pi * x / 4 + np.pi / 4), np.cos(2 * np.pi * y / 4 + np.pi / 4)
    over = ((x // 4 + y // 4) % 2 == 0)
    weave = np.where(over, 0.25 * a + tx[None], 0.25 * b + ty[:, None]) + 0.10 * field(0.2, 10, 400)
    c = np.stack([veins, 0.5 + blot * 0.17, np.clip(bil / 2.6, 0, 1), 0.5 + weave * 0.6], -1)
    c = (np.clip(c, 0, 1) * 255 + 0.5).astype(np.uint8)
    # The fine channels need few steps; fewer of them pack far smaller.
    c[..., 3] = c[..., 3] // 12 * 12
    c[..., 1:3] = c[..., 1:3] // 2 * 2
    c[..., 0] = np.where(c[..., 0] < 8, 0, c[..., 0] // 8 * 8)
    tile(sys.argv[1] + '/cloth.bin', c[None])
    if len(sys.argv) > 2:
        Image.fromarray(np.concatenate([np.concatenate([c[..., 0], c[..., 1]], 1), np.concatenate([c[..., 2], c[..., 3]], 1)], 0)[::2, ::2]).save(sys.argv[2])


main()
