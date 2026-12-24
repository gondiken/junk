"""Bakes the thread surfaces the game lights at run time: how each point of a stitch faces, how high it stands, which
thread it is, and where that stitch's middle lies (so that a colour can fill whole stitches)."""
import math
import struct
import sys
import zlib
import numpy as np
from numba import njit
from needle import fbm


@njit(cache=True, fastmath=True)
def sew_data(nrm, hgt, idm, off, dr, st, ply):
    H, W = hgt.shape
    for k in range(st.shape[0]):
        x0, y0, x1, y1, w, tid = st[k, 0], st[k, 1], st[k, 2], st[k, 3], st[k, 4], st[k, 5]
        dx, dy = x1 - x0, y1 - y0
        L = math.sqrt(dx * dx + dy * dy)
        dx /= L
        dy /= L
        hw = w * 0.5
        mx, my = (x0 + x1) * 0.5, (y0 + y1) * 0.5
        pad = hw * 1.7 + 1
        for yy in range(int(math.floor(min(y0, y1) - pad)), int(math.ceil(max(y0, y1) + pad)) + 1):
            for xx in range(int(math.floor(min(x0, x1) - pad)), int(math.ceil(max(x0, x1) + pad)) + 1):
                px, py = xx + 0.5 - x0, yy + 0.5 - y0
                t = px * dx + py * dy
                s = (-px * dy + py * dx) / hw
                over = max(-t, t - L, 0.0) / hw
                d = math.sqrt(s * s + over * over)
                i, j = yy % H, xx % W
                if d >= 1.7:
                    continue
                if d >= 1.0:
                    hgt[i, j] *= 1 - 0.40 * (1.7 - d) / 0.7
                    continue
                nx, ny = -dy * s * 0.95, dx * s * 0.95
                e = min(t, L - t) / (hw * 2.4)
                dip = 0.0
                if e < 1:
                    dip = 1 - max(e, 0.0)
                    sg = -1.0 if t < L * 0.5 else 1.0
                    nx += dx * sg * dip * 0.6
                    ny += dy * sg * dip * 0.6
                tw = math.sin((t / w * 2.2 + s * 1.4) * 3.14159)
                nx += dx * tw * ply
                ny += dy * tw * ply
                a = min(1.0, (1 - d) * hw * 1.2 + 0.2)
                h = math.sqrt(max(0.0, 1 - s * s)) * (1 - 0.45 * dip) * 0.45 + 0.55 - 0.18 * dip + 0.05 * tw
                nrm[i, j, 0] += (nx - nrm[i, j, 0]) * a
                nrm[i, j, 1] += (ny - nrm[i, j, 1]) * a
                hgt[i, j] += (h - hgt[i, j]) * a
                if a > 0.5:
                    idm[i, j] = tid
                    off[i, j, 0] = mx - (xx + 0.5)
                    off[i, j, 1] = my - (yy + 0.5)
                    dr[i, j, 0], dr[i, j, 1] = dx, dy


def blank(n):
    return (np.zeros((n, n, 2), np.float32), np.full((n, n), 0.35, np.float32), np.full((n, n), 0.5, np.float32),
            np.zeros((n, n, 2), np.float32), np.zeros((n, n, 2), np.float32))


def u8(v, lo=-1.0, hi=1.0):
    return np.clip((v - lo) / (hi - lo) * 255 + 0.5, 0, 255).astype(np.uint8)


def pack(n, h, i):
    return np.dstack([u8(n[..., 0]), u8(n[..., 1]), u8(h, 0, 1), u8(i, 0, 1)])


def write(path, layers):
    """Each channel by itself, as steps from pixel to pixel wherever that packs smaller. Assets.tile puts them back."""
    h, w, c = layers[0].shape
    flags, body = b'', b''
    for l in layers:
        for k in range(4):
            steps = np.diff(l[..., k], axis=1, prepend=np.uint8(0))
            tries = [zlib.compress(l[..., k].tobytes(), 9), zlib.compress(steps.tobytes(), 9)]
            k = int(len(tries[1]) < len(tries[0]))
            flags += struct.pack('<2i', k, len(tries[k]))
            body += tries[k]
    with open(path, 'wb') as f:
        f.write(struct.pack('<3i', w, h, len(layers)) + flags + body)
    print(path, w, h, len(layers))


def ground(n=1024, per_m=256, w=11.5, length=80, seed=4):
    """Long-and-short stitches running down the hill."""
    rng = np.random.default_rng(seed)
    count = int(n * n / (w * length) * 3.1)
    cx, cy = rng.uniform(0, n, count), rng.uniform(0, n, count)
    f = 2 * math.pi / n
    a = math.pi / 2 + 0.16 * np.sin(cx * f * 2 + 1) + 0.10 * np.sin(cy * f + cx * f) + rng.normal(0, 0.055, count)
    L = length * rng.uniform(0.7, 1.3, count) * 0.5
    st = np.stack([cx - np.cos(a) * L, cy - np.sin(a) * L, cx + np.cos(a) * L, cy + np.sin(a) * L,
                   w * rng.uniform(0.85, 1.2, count), rng.uniform(0, 1, count)], 1).astype(np.float32)
    N, h, i, o, d = blank(n)
    sew_data(N, h, i, o, d, st, 0.12)
    return pack(N, h, i), np.dstack([u8(o[..., 0] / 64), u8(o[..., 1] / 64), u8(d[..., 0]), u8(d[..., 1])])


def satin(n=256, rows=16, seed=2):
    """Threads laid side by side along u, each starting somewhere else."""
    rng = np.random.default_rng(seed)
    w = n / rows
    st = []
    for r in range(rows):
        x = rng.uniform(0, n)
        for k in range(2):
            L = n / 2
            st.append([x + k * L, (r + 0.5) * w, x + k * L + L - 2, (r + 0.5) * w, w * 1.12, rng.uniform()])
    rng.shuffle(st)
    N, h, i, o, d = blank(n)
    sew_data(N, h, i, o, d, np.array(st, np.float32), 0.16)
    return pack(N, h, i)


def knit(n=256, cols=8, seed=3):
    """Plain knitting: columns of Vs."""
    rng = np.random.default_rng(seed)
    c = n / cols
    rowh = n / 10
    st = []
    for r in range(10):
        for k in range(cols):
            t = rng.uniform(0.3, 0.7)
            x, y = (k + 0.5) * c, r * rowh
            for s in (-1, 1):
                st.append([x + s * c * 0.38, y - rowh * 0.62, x + s * c * 0.10, y + rowh * 0.62, c * 0.50, t])
    N, h, i, o, d = blank(n)
    sew_data(N, h, i, o, d, np.array(st, np.float32), 0.14)
    return pack(N, h, i)


def linen(n=256, k=16, seed=5):
    rng = np.random.default_rng(seed)
    w = n / k
    st = []
    for r in range(k):
        for c in range(k):
            x, y = (c + 0.5) * w, (r + 0.5) * w
            if (r + c) % 2:
                st.append([x - w * 0.62, y, x + w * 0.62, y, w * 0.86, 0.5 + 0.35 * math.sin(r * 2.4)])
            else:
                st.append([x, y - w * 0.62, x, y + w * 0.62, w * 0.86, 0.5 + 0.35 * math.sin(c * 3.1)])
    N, h, i, o, d = blank(n)
    sew_data(N, h, i, o, d, np.array(st, np.float32), 0.10)
    return pack(N, h, i)


def fleece(n=256, seed=6):
    """Short curly pile."""
    rng = np.random.default_rng(seed)
    st = []
    for _ in range(1500):
        x, y, a = rng.uniform(0, n), rng.uniform(0, n), rng.uniform(0, 6.28)
        t = rng.uniform()
        for _ in range(3):
            a += rng.uniform(-1.3, 1.3)
            x2, y2 = x + math.cos(a) * 9, y + math.sin(a) * 9
            st.append([x, y, x2, y2, 7, t])
            x, y = x2, y2
    N, h, i, o, d = blank(n)
    sew_data(N, h, i, o, d, np.array(st, np.float32), 0.05)
    return pack(N, h, i)


if __name__ == '__main__':
    out = sys.argv[1]
    a, b = ground()
    write(out + '/ground.bin', [a, b])
    write(out + '/cloth.bin', [satin(), knit(), linen(), fleece()])
