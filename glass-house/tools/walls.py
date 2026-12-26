"""The hall's stone walls with their lit windows: the end wall under the rose, and one bay of the side."""
import sys
from halls import *


def masonry(H, W, ppm, seed, courses=0.38):
    yy, xx = np.mgrid[0:H, 0:W].astype(np.float32)
    y, x = yy / ppm, xx / ppm
    row = np.floor(y / courses).astype(int)
    wd = 0.78
    sh = ((row * 53) % 13) / 13 * wd
    c = np.floor((x + sh) / wd).astype(int)
    fx, fy = (x + sh) / wd - c, y / courses - row
    j = np.minimum(np.minimum(fx, 1 - fx) * wd, np.minimum(fy, 1 - fy) * courses)
    r = np.random.default_rng(seed)
    tone = r.uniform(0.8, 1.15, (64, 64))[row % 64, c % 64]
    n = noise(H, W, 0.5 * ppm, seed, 5)
    s = 0.060 * tone * (1 + 0.18 * n)
    s *= 0.45 + 0.55 * np.clip(j / 0.02, 0, 1)
    s += 0.010 * np.exp(-((j - 0.03) / 0.012) ** 2)
    return s[..., None] * np.array([0.95, 0.97, 1.10], np.float32)


def put(img, glow, pic, cx, cy, hpx, reveal):
    """Sets a window (RGBA, straight colours) into the wall with a splayed stone reveal and lets it glow."""
    h = hpx
    w = int(round(pic.shape[1] * h / pic.shape[0]))
    p = np.stack([np.asarray(Image.fromarray(pic[..., i]).resize((w, h), Image.LANCZOS)) for i in range(4)], -1)
    a = np.clip(p[..., 3], 0, 1)
    lin = np.clip(p[..., :3], 0, 1) ** 2.2
    y0, x0 = int(cy - h / 2), int(cx - w / 2)
    H, W = img.shape[:2]
    m = np.zeros((H, W), np.float32)
    ys, xs = slice(max(0, y0), min(H, y0 + h)), slice(max(0, x0), min(W, x0 + w))
    sub = (slice(ys.start - y0, ys.stop - y0), slice(xs.start - x0, xs.stop - x0))
    m[ys, xs] = a[sub]
    d = nd.distance_transform_edt(m < 0.5)
    t = np.clip(d / reveal, 0, 1)
    gy, gx = np.gradient(d)
    ring = (d > 0) & (d < reveal)
    face = 0.5 + 0.5 * (-gy * 0.8 + gx * 0.3)
    col = lin[a > .5].mean(0)
    rv = (0.05 + 0.10 * np.clip(face, 0, 1))[..., None] * (0.3 + 1.5 * col / col.mean() * (1 - t[..., None]))
    img[ring] = rv[ring]
    img *= (1 - 0.6 * np.exp(-((d - reveal) / (reveal * .35)) ** 2) * (d >= reveal))[..., None]
    img[ys, xs] = img[ys, xs] * (1 - a[sub][..., None]) + lin[sub] * 1.05 * a[sub][..., None]
    glow[ys, xs] += lin[sub] * a[sub][..., None]


def finish(img, glow, ppm, amount):
    lit = np.clip(glow.max(-1, keepdims=True) * 40, 0, 1)
    q = 4
    H, W = img.shape[:2]
    s = glow.reshape(H // q, q, W // q, q, 3).mean((1, 3))
    b = sum(nd.gaussian_filter(s, (r * ppm / q, r * ppm / q, 0)) * k for r, k in ((.12, .35), (.5, .5), (1.4, .7)))
    b = np.stack([nd.zoom(b[..., i], q, order=1) for i in range(3)], -1)
    stone = img * 0.42 * (1 + 9 * b * amount) + b * 0.05 * amount
    out = stone * (1 - lit) + (glow ** 1.18 * 0.86 + b * 0.05) * lit
    return np.clip(out, 0, 1) ** (1 / 2.2)


def end_wall(h, i, folder):
    S = 1024
    ppm = S / 10
    img, glow = masonry(S, S, ppm, 3), np.zeros((S, S, 3), np.float32)
    r = np.asarray(Image.open(f'{folder}/rose{i}.jpg'), np.float32) / 255
    n = r.shape[0]
    y, x = np.mgrid[0:n, 0:n]
    a = (np.hypot(x - n / 2, y - n / 2) < n * 100.5 / 208).astype(np.float32)
    put(img, glow, np.dstack([r, a]), S / 2, S - 5.7 * ppm, int(5.6 * ppm * 1.04), int(.30 * ppm))
    for k in range(5):
        l = lancet(h, 20 + k).render(1.5, lead=1.7, seed=k, bloom=.2, solder=False, back=lambda a, b: np.ones((a, b), np.float32))
        put(img, glow, l, S / 2 + (k - 2) * 1.15 * ppm, S - 1.55 * ppm, int(1.75 * ppm), int(.10 * ppm))
    return finish(img, glow, ppm, 1.0)


def bay(h):
    """4.8 m of side wall, 10 m high: a tall window between two half columns."""
    W, H = 512, 1024
    ppm = H / 10
    img, glow = masonry(H, W, ppm, 8), np.zeros((H, W, 3), np.float32)
    l = lancet(h, 3).render(4, lead=1.2, seed=5, bloom=.25, solder=False, back=lambda a, b: np.ones((a, b), np.float32))
    put(img, glow, l, W / 2, H - 5.2 * ppm, int(6.4 * ppm), int(.28 * ppm))
    x = np.arange(W) / ppm
    e = np.minimum(x, x[-1] - x)
    for c, r in ((0.0, .30), (.36, .10)):
        t = (e - c) / r
        ok = np.abs(t) < 1
        nz = np.sqrt(np.clip(1 - t * t, 0, 1))
        side = np.where(np.arange(W) < W / 2, 1, -1)
        s = (0.018 + 0.055 * np.clip(t * .9 + nz * .25, 0, 1) + .012 * nz)
        img[:, ok] = (s[ok] * 1.0)[None, :, None] * np.array([.95, .97, 1.1]) * (0.9 + 0.1 * noise(H, W, 30, 4, 4)[:, ok])[..., None]
    return finish(img, glow, ppm, .8)


if __name__ == '__main__':
    out = sys.argv[1]
    for i in [int(x) for x in sys.argv[2:]] or range(6):
        jpg(end_wall(HALLS[i], i, out), f'{out}/end{i}.jpg', 88)
        jpg(bay(HALLS[i]), f'{out}/bay{i}.jpg', 86)
