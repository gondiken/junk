"""Embroiders the far country behind each mountain. 4096 x 1024 pixels cover 150 degrees; the horizon is at 62 %."""
import math
import sys
import numpy as np
from needle import dye, fbm, fill, hexc, save, sew, weave

W, H = 4096, 1024
HOR = int(H * 0.62)
y, x = np.mgrid[0:H, 0:W].astype(np.float32)


def grad(v, stops):
    """Colours along v: [(value, 'rrggbb'), ...]"""
    out = np.zeros(v.shape + (3,), np.float32)
    s = [(a, hexc(c)) for a, c in stops]
    for k in range(3):
        out[..., k] = np.interp(v, [a for a, _ in s], [c[k] for _, c in s])
    return out


class Cloth:
    def __init__(self, seed):
        self.col = np.zeros((H, W, 3), np.float32)
        self.ang = np.zeros((H, W), np.float32)
        self.ids = np.zeros((H, W), np.int32)
        self.len = np.full((H, W), 27, np.float32)
        self.rng = np.random.default_rng(seed)
        self.seed = seed
        self.extra = []

    def put(self, mask, col, ang, i, ln=None):
        self.col[mask] = col[mask] if isinstance(col, np.ndarray) and col.ndim == 3 else col
        self.ang[mask] = ang[mask] if isinstance(ang, np.ndarray) else ang
        self.ids[mask] = i[mask] if isinstance(i, np.ndarray) else i
        if ln is not None:
            self.len[mask] = ln

    def range(self, base, tall, count, lit, dark, snow, snowdark, line, i, sun=1, jag=26):
        """A row of peaks; each has a sunny and a shady side parted by a crooked ridge. line: how far down snow lies."""
        r = self.rng
        px = np.sort((np.arange(count) + r.uniform(-0.32, 0.32, count)) * W / (count - 1))
        ph = tall * r.uniform(0.55, 1.0, count)
        sl = r.uniform(0.62, 0.95, count)
        rough = fbm(H, W, 90, 4, self.seed + i)[0] * jag
        wob = fbm(H, W, 80, 4, self.seed + i + 50)
        top = np.full(W, 1e9, np.float32)
        own = np.zeros(W, int)
        for k in range(count):
            t = base - ph[k] + np.abs(x[0] - px[k]) * sl[k]
            m = t < top
            top[m] = t[m]
            own[m] = k
        # which peak a point belongs to, seen down the slope
        sky = top + rough * np.clip((base - top) / tall, 0.2, 1)
        mask = y > sky[None]
        best = np.full((H, W), 1e9, np.float32)
        who = np.zeros((H, W), int)
        for k in range(count):
            d = np.abs(x - px[k] - wob * 40) * sl[k] - ph[k]
            m = d < best
            best[m] = d[m]
            who[m] = k
        apex = px[who]
        depth = y - (base - ph[who])
        bend = wob * (14 + depth * 0.34)
        sunny = ((x - apex) * sun) > bend * sun
        # gullies: narrow shade on the sunny side, light on the other
        gull = np.sin((x - apex) / (26 + depth * 0.10) + depth * 0.03 * np.where(sunny, 1, -1) + wob * 3)
        sunny = np.where(gull > 0.80, ~sunny, sunny)
        sn = depth < line * (1 + 0.55 * wob + 0.25 * gull) * (ph[who] / tall)
        c = np.where(sunny[..., None], hexc(lit), hexc(dark))
        c = np.where((sn & sunny)[..., None], hexc(snow), c)
        c = np.where((sn & ~sunny)[..., None], hexc(snowdark), c)
        a = np.where((x - apex) > 0, 0.98, math.pi - 0.98) + wob * 0.25
        self.put(mask, c, a, i * 1000 + who * 8 + sunny * 2 + sn, 24)
        return sky

    def valley(self, top, cols, i, size=60):
        t = top + 9 * np.sin(x[0] / 210) + 6 * np.sin(x[0] / 77 + 1)
        m = y > t[None]
        dy = np.maximum(1, y - t[None])
        row = np.floor(np.log(dy / 14 + 1) * 3.4)
        off = (row * 0.37) % 1
        wd = size * (1 + row * 0.55)
        c = np.floor(x / wd + off + 0.10 * np.sin(y / 9))
        cell = (row * 131 + c * 17).astype(int)
        pal = np.array([hexc(q) for q in cols])
        k = (np.abs(np.sin(cell * 12.9898) * 43758.5) % 1)
        self.put(m, pal[(k * len(cols)).astype(int) % len(cols)], np.floor(k * 7) / 7 * math.pi * 0.5 - 0.4, i * 1000 + cell % 997, 24)

    def firs(self, base, tall, colours, i, step=17):
        """A far wood: a row of little trees."""
        for k, cx in enumerate(np.arange(0, W, step)):
            cx = cx + self.rng.uniform(-6, 6)
            h = tall * self.rng.uniform(0.6, 1.15)
            by = base + 8 * math.sin(cx / 150)
            a, b = int(max(0, cx - h)), int(min(W, cx + h))
            yy, xx = y[:, a:b], x[:, a:b]
            t = (yy - (by - h)) / h
            m = (t > 0) & (t < 1.1) & (np.abs(xx - cx) < h * 0.23 * t * (0.72 + 0.28 * ((t * 4) % 1)))
            self.col[:, a:b][m] = hexc(colours[k % len(colours)])
            self.ang[:, a:b][m] = np.where(xx > cx, 1.05, math.pi - 1.05)[m]
            self.ids[:, a:b][m] = i * 1000 + k * 2 + (xx > cx)[m]
            self.len[:, a:b][m] = 15

    def sew(self, path, cloth, light, shade=0.14, sheen=0.05, w=4.2, vary=0.04):
        img = weave(H, W, hexc(cloth))
        st = dye(fill(self.ids, self.ang, self.len, w, self.seed), self.col * light, vary)
        z = np.zeros((1, 1), np.float32)
        sew(img, z, st, shade=shade)
        for e in self.extra:
            sew(img, z, np.asarray(e, np.float32), shade=shade)
        save(path, img, 76)
        print(path, len(st))


def ring(c, sx, sy, stops, swirl=0.28, seed=2):
    """A sky whose threads circle the sun."""
    d = np.hypot(x - sx, y - sy)
    n = fbm(H, W, 420, 3, seed)
    c.put(np.ones((H, W), bool), grad(d + n * 60, stops), np.arctan2(y - sy, x - sx) + math.pi / 2 + n * swirl, 0, 34)
    return d


def disc(c, d, sx, sy, r, col, i):
    m = d < r
    c.put(m, hexc(col), np.arctan2(y - sy, x - sx), i, 40)


def streaks(c, rows, col, strength, seed):
    """Long clouds laid over the sky."""
    n = fbm(H, W, 700, 4, seed)
    v = np.sin((y + n * 90) / rows + np.sin(x / 600) * 1.2)
    m = (v > 0.72) & (y < HOR)
    c.col[m] = c.col[m] * (1 - strength) + hexc(col) * strength
    c.ang[m] = 0.06 * np.cos(x[m] / 300) + n[m] * 0.2
    c.ids[m] += 1


def stars(c, n, cols, big=6):
    for _ in range(n):
        sx, sy, r = c.rng.uniform(0, W), c.rng.uniform(10, HOR - 210), c.rng.uniform(3, big) * (1.9 if c.rng.random() < 0.1 else 1)
        col = hexc(cols[c.rng.integers(len(cols))])
        k = 4 if r > 5 else 3
        e = []
        for j in range(k):
            a = j * math.pi / k + 0.2
            e.append([sx - math.cos(a) * r, sy - math.sin(a) * r, sx + math.cos(a) * r, sy + math.sin(a) * r, 3.0, *col])
        c.extra.append(e)


def linen(out):
    c = Cloth(1)
    sx, sy = 2900, 330
    d = ring(c, sx, sy, [(0, 'fff0cc'), (240, 'fbe6c8'), (800, 'd9e2dc'), (1700, 'a9c9d6'), (3000, '8fb8cc')])
    streaks(c, 60, 'fff8ea', 0.7, 4)
    disc(c, d, sx, sy, 84, 'f7c869', 5)
    c.range(640, 330, 11, 'c3cfda', '8ea6c2', 'fdf6ea', 'b9cadd', 230, 2)
    c.range(672, 200, 15, 'a4bccb', '6f90b0', 'f6f1e8', 'a7bfd6', 110, 3)
    c.firs(690, 46, ['5f8f94', '4f8088', '74a09c'], 4)
    c.valley(676, ['e9ece4', 'd5e2df', 'f4efe2', 'c2d8d4', 'ece0c8', 'dbe6ea'], 6)
    c.sew(out + '/sky0.webp', 'e9dcc6', 1.12)


def indigo(out):
    c = Cloth(2)
    sx, sy = 1300, 230
    d = ring(c, sx, sy, [(0, '6f8fc4'), (150, '4a6aa8'), (500, '2f4c88'), (1300, '22386c'), (3000, '1a2c58')], 0.4, 6)
    v = np.sin(d / 34 + fbm(H, W, 300, 3, 8) * 1.2) > 0.86
    c.col[v] = c.col[v] * 0.72 + hexc('b9cdf0') * 0.28
    disc(c, d, sx, sy, 74, 'f7eccb', 5)
    c.range(640, 330, 9, '4c6aa6', '2c4680', 'c9d8f2', '6f8cc4', 200, 2, -1)
    c.range(676, 200, 13, '3b5894', '223a70', '9db5e0', '5472ae', 90, 3, -1)
    c.firs(694, 48, ['1d3263', '27407a', '1a2c58'], 4)
    c.valley(680, ['2c4680', '35528f', '263e74', '416099', '2f4b88'], 6)
    r = c.rng
    for _ in range(26):  # lit windows down in the valley
        px, py = r.uniform(0, W), r.uniform(705, 760)
        c.extra.append([[px - 4, py + j * 3.2, px + 4, py + j * 3.2, 3.4, 1.0, 0.80, 0.42] for j in range(3)])
    stars(c, 190, ['ffffff', 'dfe9ff', 'ffe9b8'])
    c.sew(out + '/sky1.webp', '1d2f5c', 1.12)


def rose(out):
    c = Cloth(3)
    sx, sy = 1500, 520
    d = ring(c, sx, sy, [(0, 'ffd98a'), (170, 'ffbf7d'), (480, 'f79a80'), (1000, 'd97f98'), (1700, '9f72a6'), (2900, '6f64a0')], 0.3, 7)
    streaks(c, 46, 'ffd9b0', 0.6, 9)
    disc(c, d, sx, sy, 118, 'fff0b8', 5)
    c.range(640, 300, 10, 'c98fae', '8a6a9e', 'ffd9c4', 'c79abf', 190, 2, -1)
    c.range(676, 180, 16, 'a9749c', '6c5388', 'fbc4b8', 'a880ae', 80, 3, -1)
    c.firs(692, 44, ['5d4676', '6d5084', '523d6a'], 4)
    c.valley(676, ['f0b9b0', 'dca0b0', 'f7cdb4', 'c592b2', 'e8a898', 'f3d6c4'], 6)
    c.sew(out + '/sky2.webp', 'c98a98', 1.10)


def larch(out):
    c = Cloth(4)
    sx, sy = 2600, 60
    d = ring(c, sx, sy, [(0, 'f4f3e6'), (500, 'cfe2e4'), (1300, '8fc0d2'), (2900, '5f9fc0')], 0.25, 12)
    streaks(c, 70, 'fbf8ee', 0.85, 14)
    c.range(640, 350, 8, 'b7b9b4', '7f8fa4', 'fffaf0', 'bccfe0', 260, 2)
    c.range(690, 170, 14, 'd9a552', 'a9743c', 'f3d9a0', 'c79a5c', 24, 3)
    c.firs(700, 56, ['e0a23c', 'c97f2e', 'efbd58', 'a8622c', '6f8a56'], 4, 14)
    c.valley(684, ['efe2c4', 'e3c98c', 'f4ecd8', 'cfd6b8', 'e0b870', 'dfe4d4'], 6)
    c.sew(out + '/sky3.webp', 'e6d9bc', 1.12)


def silk(out):
    c = Cloth(5)
    n = fbm(H, W, 500, 4, 21)
    c.put(np.ones((H, W), bool), grad(y + n * 70, [(0, '2f9fae'), (220, '6cc4c6'), (430, 'b9e4dc'), (640, 'eef6ea')]), n * 0.5 + 0.1, 0, 38)
    streaks(c, 40, 'f4fffb', 0.55, 22)
    c.range(650, 420, 7, 'a9dfe2', '4fa6b8', 'ffffff', 'a4d8e4', 420, 2)
    c.range(690, 240, 10, '8fd0d8', '3a8ea6', 'f2ffff', '86c6d6', 230, 3)
    c.valley(690, ['dff4f0', 'c4e8e8', 'f2fbf6', 'a8dce0', 'd4eef0'], 6, 90)
    c.sew(out + '/sky4.webp', 'bfe0dc', 1.12)


def aurora(out):
    c = Cloth(6)
    n = fbm(H, W, 520, 4, 31)
    c.put(np.ones((H, W), bool), grad(y + n * 60, [(0, '241a44'), (300, '3a2a64'), (640, '6a4a8c')]), n * 0.6, 0, 34)
    # curtains of light, hanging in folds
    for k, (cy, amp, a, b) in enumerate([(300, 80, '7df0b4', '2f8f8c'), (210, 60, 'd9f07a', '4fae7c'), (380, 50, 'f09ad0', '6a4fae')]):
        mid = cy + amp * np.sin(x / 330 + k * 2) + 34 * np.sin(x / 120 + k)
        t = (y - mid + 150) / 210
        fold = 0.80 + 0.20 * np.sin(x / 23 + 5 * np.sin(x / 240 + k)) - 0.55 * np.clip(fbm(H, W, 260, 2, 60 + k), 0, 1)
        m = (t > 0) & (t < 1) & (np.clip(1.15 - np.abs(t - 0.75) * 1.4, 0, 1) * fold > c.rng.random((1, W // 5 + 1)).repeat(5, 1)[:, :W] * 0.5 + 0.12)
        u = np.clip(t, 0, 1)[..., None] ** 1.4
        cc = hexc(a) * u + hexc(b) * (1 - u)
        c.put(m, cc, math.pi / 2 + 0.05, 40 + k, 60)
    c.range(640, 320, 9, '6f5a9c', '443470', 'e0ccf0', '8f78b8', 200, 2)
    c.range(676, 190, 14, '5a4688', '35285c', 'b8a0d8', '705a9c', 80, 3)
    c.firs(692, 46, ['33265a', '3e2f6a', '2b204c'], 4)
    c.valley(678, ['8a70b0', '7a62a4', '9c84c0', '6a5494', 'a890cc'], 6)
    stars(c, 150, ['fff2c4', 'ffffff', 'f7d37a'])
    c.sew(out + '/sky5.webp', '2c2050', 1.14)


if __name__ == '__main__':
    todo = [linen, indigo, rose, larch, silk, aurora]
    for i, f in enumerate(todo):
        if len(sys.argv) < 3 or str(i) in sys.argv[2:]:
            f(sys.argv[1])
