"""Draws embroidery: every stitch is a short length of twisted thread, laid over the ones before it and lit."""
import math
import numpy as np
from numba import njit


@njit(cache=True, fastmath=True)
def sew(img, height, st, light=(-0.55, -0.62, 0.56), ply=0.16, shade=0.55, wrap=False):
    """img: H x W x 3 float32 0..1, height: H x W float32 (relief so far), st: rows x0 y0 x1 y1 width r g b.
    Later rows lie on top. With wrap the picture tiles."""
    H, W = img.shape[0], img.shape[1]
    lx, ly, lz = light
    for k in range(st.shape[0]):
        x0, y0, x1, y1, w = st[k, 0], st[k, 1], st[k, 2], st[k, 3], st[k, 4]
        r, g, b = st[k, 5], st[k, 6], st[k, 7]
        dx, dy = x1 - x0, y1 - y0
        L = math.sqrt(dx * dx + dy * dy)
        if L < 0.5:
            continue
        dx /= L
        dy /= L
        hw = w * 0.5
        pad = hw * 1.9 + 1
        ax, bx = int(math.floor(min(x0, x1) - pad)), int(math.ceil(max(x0, x1) + pad))
        ay, by = int(math.floor(min(y0, y1) - pad)), int(math.ceil(max(y0, y1) + pad))
        if not wrap:
            ax, ay, bx, by = max(ax, 0), max(ay, 0), min(bx, W - 1), min(by, H - 1)
        # sheen: thread seen across the light shines, along it stays dull
        al = dx * lx + dy * ly
        sheen = 1 - al * al
        for yy in range(ay, by + 1):
            py = yy + 0.5 - y0
            for xx in range(ax, bx + 1):
                px = xx + 0.5 - x0
                t = px * dx + py * dy
                s = (-px * dy + py * dx) / hw
                over = max(-t, t - L, 0.0) / hw
                d = math.sqrt(s * s + over * over)
                if d >= 1.9:
                    continue
                i, j = yy % H, xx % W
                if d >= 1.0:
                    f = 1 - shade * 0.42 * (1.9 - d) / 0.9 * (1.25 if (s * (-dy * lx + dx * ly)) < 0 else 0.6)
                    img[i, j, 0] *= f
                    img[i, j, 1] *= f
                    img[i, j, 2] *= f
                    continue
                a = min(1.0, (1 - d) * hw * 1.3 + 0.15)
                nz = math.sqrt(max(0.0, 1 - s * s * 0.9))
                nx, ny = -dy * s, dx * s
                e = min(t, L - t) / (hw * 2.2)  # the ends dive into the cloth
                dip = 0.0
                if e < 1:
                    dip = 1 - max(e, 0.0)
                    sg = -1.0 if t < L * 0.5 else 1.0
                    nx += dx * sg * dip * 0.7
                    ny += dy * sg * dip * 0.7
                tw = math.sin((t / w * 2.6 + s * 1.5) * 3.14159)
                nx += dx * tw * ply
                ny += dy * tw * ply
                n = 1 / math.sqrt(nx * nx + ny * ny + nz * nz)
                lam = max(0.0, (nx * lx + ny * ly + nz * lz) * n)
                hz = max(0.0, (nx * lx * 0.5 + ny * ly * 0.5 + nz * (lz + 1) * 0.5) * n)
                sp = hz ** 14 * (0.10 + 0.30 * sheen)
                v = (0.44 + 0.70 * lam) * (1 - 0.20 * dip) * (0.94 + 0.12 * sheen) * (1 + 0.05 * tw)
                v = v * (1 - shade * 0.30 * s * s)
                img[i, j, 0] += (r * v + sp - img[i, j, 0]) * a
                img[i, j, 1] += (g * v + sp - img[i, j, 1]) * a
                img[i, j, 2] += (b * v + sp - img[i, j, 2]) * a


@njit(cache=True, fastmath=True)
def _fill(ids, ang, lens, seed, w, out):
    np.random.seed(seed)
    H, W = ids.shape
    n = 0
    m = out.shape[0]
    y = 0.0
    while y < H and n < m:
        x = 0.0
        while x < W and n < m:
            cx, cy = x + np.random.random() * w, y + np.random.random() * w
            ix, iy = int(cx), int(cy)
            if ix < W and iy < H:
                L = lens[iy, ix]
                # keep a stitch with the odds that make the cover even whatever its length
                if L > 0 and np.random.random() < 2.6 * w / L:
                    a = ang[iy, ix] + (np.random.random() - 0.5) * 0.16
                    L *= 0.72 + 0.56 * np.random.random()
                    dx, dy = math.cos(a), math.sin(a)
                    me = ids[iy, ix]
                    e0 = e1 = 0.0
                    while e0 < L * 0.5:
                        qx, qy = int(cx - dx * (e0 + 1)), int(cy - dy * (e0 + 1))
                        if qx < 0 or qy < 0 or qx >= W or qy >= H or ids[qy, qx] != me:
                            break
                        e0 += 1
                    while e1 < L * 0.5:
                        qx, qy = int(cx + dx * (e1 + 1)), int(cy + dy * (e1 + 1))
                        if qx < 0 or qy < 0 or qx >= W or qy >= H or ids[qy, qx] != me:
                            break
                        e1 += 1
                    if e0 + e1 > w * 1.2:
                        out[n, 0], out[n, 1] = cx - dx * e0, cy - dy * e0
                        out[n, 2], out[n, 3] = cx + dx * e1, cy + dy * e1
                        out[n, 4] = w * (0.85 + 0.3 * np.random.random())
                        out[n, 5], out[n, 6], out[n, 7] = cx, cy, me
                        n += 1
            x += w
        y += w
    return n


def fill(ids, ang, lens, w, seed=1):
    """Long-and-short stitches that cover a picture: ids tells areas apart (stitches stop at their edges), ang is the
    direction in radians, lens the stitch length in pixels (0 leaves the cloth bare)."""
    H, W = ids.shape
    out = np.zeros((int(H * W / (w * w)) + 10, 8), np.float32)
    n = _fill(ids.astype(np.int32), np.broadcast_to(ang, ids.shape).astype(np.float32),
              np.broadcast_to(lens, ids.shape).astype(np.float32), seed, float(w), out)
    out = out[:n]
    rng = np.random.default_rng(seed)
    return out[rng.permutation(n)]


def dye(st, colour, vary=0.05, seed=3):
    """Colours stitches from a picture (H x W x 3), read at each stitch's middle; every thread differs a little."""
    H, W = colour.shape[:2]
    c = colour[np.clip(st[:, 6].astype(int), 0, H - 1), np.clip(st[:, 5].astype(int), 0, W - 1)]
    rng = np.random.default_rng(seed)
    o = st.copy()
    o[:, 5:8] = np.clip(c * (1 + rng.normal(0, vary, (len(st), 1))) + rng.normal(0, vary * 0.35, (len(st), 3)), 0, 1.2)
    return o


def weave(H, W, colour, scale=3.0, depth=0.10, seed=5):
    """Plain linen."""
    rng = np.random.default_rng(seed)
    y, x = np.mgrid[0:H, 0:W].astype(np.float32)
    u, v = x / scale, y / scale
    fu, fv = u % 1 - 0.5, v % 1 - 0.5
    over = ((np.floor(u) + np.floor(v)) % 2) == 0
    h = np.where(over, np.cos(fu * np.pi) * (0.6 + 0.4 * np.cos(fv * np.pi)), np.cos(fv * np.pi) * (0.6 + 0.4 * np.cos(fu * np.pi)))
    tone = np.where(over, rng.normal(0, 1, (1, int(W / scale) + 2))[0][np.floor(u).astype(int)],
                    rng.normal(0, 1, int(H / scale) + 2)[np.floor(v).astype(int)])
    s = 1 - depth + depth * 1.4 * h + 0.025 * tone
    return (np.asarray(colour, np.float32)[None, None] * s[..., None]).astype(np.float32)


def fbm(H, W, period, octaves=4, seed=0, px=False, gain=0.5):
    """Smooth noise about 0, roughly -1..1; px makes it repeat sideways."""
    rng = np.random.default_rng(seed)
    out = np.zeros((H, W), np.float32)
    amp = 1.0
    tot = 0.0
    for _ in range(octaves):
        gh, gw = int(math.ceil(H / period)) + 2, max(1, int(round(W / period)))
        g = rng.uniform(-1, 1, (gh, gw + 1)).astype(np.float32)
        if px:
            g[:, -1] = g[:, 0]
        yy, xx = np.arange(H) / period, np.arange(W) * gw / W
        y0, x0 = yy.astype(int), xx.astype(int)
        fy, fx = yy - y0, xx - x0
        fy, fx = (fy * fy * (3 - 2 * fy))[:, None], (fx * fx * (3 - 2 * fx))[None]
        a, b = g[y0][:, x0], g[y0][:, x0 + 1]
        c, d = g[y0 + 1][:, x0], g[y0 + 1][:, x0 + 1]
        out += amp * ((a * (1 - fx) + b * fx) * (1 - fy) + (c * (1 - fx) + d * fx) * fy)
        tot += amp
        amp *= gain
        period = max(2.0, period / 2)
    return out / tot * 1.6


def hexc(s):
    return np.array([int(s[i:i + 2], 16) / 255 for i in (0, 2, 4)], np.float32)


def save(path, img, q=86):
    from PIL import Image
    Image.fromarray((np.clip(img, 0, 1) * 255 + 0.5).astype(np.uint8)).save(path, quality=q, method=5)
