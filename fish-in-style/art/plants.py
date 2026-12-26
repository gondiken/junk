"""Pressed plants and other finds, as light prints them. usage: plants.py OUT_DIR [name ...]   red density, alpha cover; roots at the bottom centre."""
import sys
import zlib
import numpy as np
from PIL import Image, ImageDraw
from scipy.ndimage import gaussian_filter
from fish import noise, smooth

SS = 2


class Leaf:
    """Layers add up the way thin things do on light paper: two filaments crossing print brighter than one."""
    def __init__(self, w, h, name):
        self.w, self.h = w * SS, h * SS
        self.rng = np.random.default_rng(zlib.crc32(name.encode()))
        self.clear = np.ones((self.h, self.w), np.float32)
        self.new()

    def new(self):
        self.im = Image.new('L', (self.w, self.h))
        self.d = ImageDraw.Draw(self.im)

    def lay(self, density, blur=0.8, tex=None):
        a = np.asarray(self.im, np.float32) / 255
        if blur:
            a = gaussian_filter(a, blur * SS)
        if tex is not None:
            a = a * tex
        self.clear *= 1 - np.clip(a * density, 0, 1)
        self.new()

    def cut(self, blur=0.8, k=1.0):
        a = gaussian_filter(np.asarray(self.im, np.float32) / 255, blur * SS)
        self.clear = 1 - (1 - self.clear) * (1 - a * k)
        self.new()

    def stroke(self, p, w0, w1, v=255):
        p = np.asarray(p, float) * SS
        n = len(p)
        for i in range(n - 1):
            w = (w0 + (w1 - w0) * i / max(1, n - 2)) * SS
            self.d.line([tuple(p[i]), tuple(p[i + 1])], fill=int(v), width=max(1, int(round(w))))
            if w > 3:
                r = w / 2 - 0.3
                self.d.ellipse([p[i + 1][0] - r, p[i + 1][1] - r, p[i + 1][0] + r, p[i + 1][1] + r], fill=int(v))

    def poly(self, p, v=255):
        self.d.polygon([tuple(q) for q in (np.asarray(p, float) * SS).tolist()], fill=int(v))

    def dot(self, x, y, r, v=255, ry=None):
        ry = ry or r
        self.d.ellipse([(x - r) * SS, (y - ry) * SS, (x + r) * SS, (y + ry) * SS], fill=int(v))

    def ring(self, x, y, r, w, v=255, ry=None):
        ry = ry or r
        self.d.ellipse([(x - r) * SS, (y - ry) * SS, (x + r) * SS, (y + ry) * SS], outline=int(v), width=max(1, int(w * SS)))

    def noise(self, s):
        return noise(self.rng, s * SS, (self.h, self.w)).astype(np.float32)

    def out(self, grain=0.05, cover=2.2, fade=True):
        d = 1 - self.clear
        c = np.clip(d * cover, 0, 1)
        # Nothing ends at the edge of its picture.
        x = np.linspace(0, 1, self.w, dtype=np.float32)
        soft = 1 if not fade else np.minimum(smooth(0, 0.05, x), smooth(1, 0.95, x))[None] * (smooth(0, 0.03, np.linspace(0, 1, self.h, dtype=np.float32))[:, None] if self.h > self.w * 0.8 else 1)
        d, c = d * soft, c * soft
        d = np.clip(d * (1 + grain * self.rng.standard_normal(d.shape)), 0, 1)
        z = np.zeros_like(d)
        im = Image.fromarray((np.stack([d, z, z, c], -1) * 255).astype(np.uint8), 'RGBA')
        return Image.merge('RGBA', [q.resize((self.w // SS, self.h // SS), Image.LANCZOS) for q in im.split()])


def walk(rng, x, y, a, n, step, wob, pull=0.0, to=-np.pi / 2):
    p, w = [(x, y)], 0
    for _ in range(n):
        w = w * 0.8 + rng.normal(0, wob)
        a += w + pull * (to - a)
        x += np.cos(a) * step
        y += np.sin(a) * step
        p.append((x, y))
    return np.array(p), a


def plume(L, dense=1.0, lean=0.0):
    """A red seaweed: a stem with feathers of hair on both sides."""
    r = L.rng
    W, H = L.w / SS, L.h / SS
    stem, _ = walk(r, W / 2, H - 4, -np.pi / 2 + lean, 60, (H - 40) / 62, 0.011, 0.06)
    L.stroke(stem, 6, 1.4)
    L.lay(0.75)
    for i in range(4, 60, 1):
        k = i / 60
        for s in (-1, 1):
            if r.random() > 0.80 * dense:
                continue
            ln = W * 0.45 * (np.sin(np.pi * min(1, k * 0.88 + 0.13)) ** 0.7) * (0.55 + 0.45 * r.random())
            m = max(5, int(ln / 7))
            b, _ = walk(r, stem[i][0], stem[i][1], -np.pi / 2 + s * (1.05 - 0.45 * k), m, 7, 0.035, 0.03)
            L.stroke(b, 2.6, 0.8)
            for j in range(1, len(b) - 1):
                for q in (-1, 1):
                    if r.random() < 0.85:
                        d = np.arctan2(b[j][1] - b[j - 1][1], b[j][0] - b[j - 1][0]) + q * 0.75
                        c, _ = walk(r, b[j][0], b[j][1], d, 4, 2 + 5.0 * (1 - j / len(b)), 0.06)
                        L.stroke(c, 1.3, 0.6)
        if i % 6 == 0:
            L.lay(0.52)
    L.lay(0.52)


def ribbon(L):
    """A brown seaweed of flat ribbons that fork and fork again."""
    r = L.rng
    W, H = L.w / SS, L.h / SS

    def grow(x, y, a, w, depth):
        p, a2 = walk(r, x, y, a, 10, H * 0.0185 * (0.9 + 0.3 * r.random()), 0.03, 0.06)
        L.stroke(p, w, w * 0.92)
        if depth == 0 or p[-1][1] < 20:
            L.dot(p[-1][0], p[-1][1], w * 0.5)
            return
        for s in (-1, 1):
            grow(p[-1][0], p[-1][1], a2 + s * (0.24 + 0.1 * r.random()), w * 0.86, depth - 1)
    for q in range(5):
        grow(W / 2 + r.normal(0, 8), H - 3, -np.pi / 2 + (q - 2) * 0.10 + r.normal(0, 0.05), 11, 4)
        L.lay(0.40, 0.7, 0.8 + 0.2 * L.noise(14))


def kelp(L):
    """One long blade with a ruffled edge and a midrib."""
    r = L.rng
    W, H = L.w / SS, L.h / SS
    for q in range(3):
        mid, _ = walk(r, W / 2 + (q - 1) * 10, H - 3, -np.pi / 2 + (q - 1) * 0.12, 90, (H - 30) / 92 * (1 - 0.18 * abs(q - 1)), 0.009, 0.05)
        t = np.linspace(0, 1, len(mid))
        w = W * 0.115 * np.sin(np.pi * np.clip(t * 0.93 + 0.05, 0, 1)) ** 0.55 * smooth(0.02, 0.16, t)
        ph = r.random(2) * 6
        L.poly(np.concatenate([np.stack([mid[:, 0] - w * (1 + 0.16 * np.sin(t * 70 + ph[0])), mid[:, 1]], 1), np.stack([mid[:, 0] + w * (1 + 0.16 * np.sin(t * 64 + ph[1])), mid[:, 1]], 1)[::-1]]))
        rip = 0.84 + 0.16 * L.noise(18).clip(-1.5, 1.5) + 0.10 * np.sin(L.noise(30) * 3)
        L.lay(0.40, 0.8, rip)
        L.stroke(mid, 5, 1.2)
        L.lay(0.5)
        for s in (-1, 1):
            e = np.stack([mid[:, 0] + s * w * (1 + 0.16 * np.sin(t * (70 if s < 0 else 64) + ph[0 if s < 0 else 1])), mid[:, 1]], 1)
            L.stroke(e, 1.6, 1.2)
        L.lay(0.35)


def grass(L):
    """Eelgrass."""
    r = L.rng
    W, H = L.w / SS, L.h / SS
    for q in range(15):
        n = 60
        top = H * (0.45 + 0.52 * r.random())
        p, _ = walk(r, W / 2 + r.normal(0, W * 0.07), H - 2, -np.pi / 2 + r.normal(0, 0.13), n, top / n, 0.010, 0.05)
        L.stroke(p, 6.5, 2.4)
        L.lay(0.36, 0.7, 0.85 + 0.15 * L.noise(10))
        L.stroke(p, 1.2, 0.8)
        L.lay(0.35, 0.6)


def bladder(L):
    """Wrack with air bladders."""
    r = L.rng
    W, H = L.w / SS, L.h / SS

    def grow(x, y, a, w, depth):
        p, a2 = walk(r, x, y, a, 9, H * 0.0195, 0.05, 0.06)
        L.stroke(p, w, w)
        for i in (3, 7):
            if r.random() < 0.65:
                for s in (-1, 1):
                    L.dot(p[i][0] + s * w * 0.7 * np.sin(a2 + np.pi), p[i][1] + s * w * 0.4, w * 0.62)
        if depth == 0:
            L.dot(p[-1][0], p[-1][1], w * 0.9, 255, w * 1.3)
            return
        for s in (-1, 1):
            grow(p[-1][0], p[-1][1], a2 + s * (0.27 + 0.1 * r.random()), w * 0.92, depth - 1)
    for q in range(4):
        grow(W / 2, H - 3, -np.pi / 2 + (q - 1.5) * 0.14, 9, 4)
        L.lay(0.42, 0.7, 0.8 + 0.25 * L.noise(9))


def fern(L):
    r = L.rng
    W, H = L.w / SS, L.h / SS
    stem, _ = walk(r, W * 0.40, H - 4, -np.pi / 2 + 0.05, 70, (H - 30) / 71, 0.006, 0.0)
    L.stroke(stem, 5, 1.2)
    L.lay(0.8)
    for i in range(8, 70):
        k = i / 70
        ln = W * 0.44 * np.sin(np.pi * min(1, k * 0.80 + 0.22)) ** 0.9
        for s in (-1, 1):
            a = -np.pi / 2 + s * (1.25 - 0.35 * k)
            b, _ = walk(r, stem[i][0], stem[i][1], a, 16, ln / 16, 0.01, 0.012)
            L.stroke(b, 1.8, 0.7)
            for j in range(1, 16):
                for q in (-1, 1):
                    l2 = 8.5 * (1 - j / 17) * (0.5 + 0.7 * np.sin(np.pi * k))
                    d = np.arctan2(b[j][1] - b[j - 1][1], b[j][0] - b[j - 1][0]) + q * 1.1
                    e = b[j] + l2 * np.array([np.cos(d), np.sin(d)])
                    L.stroke([b[j], (b[j] + e) / 2, e], 3.4, 1.6)
        if i % 2:
            L.lay(0.48, 0.5)


def reeds(L):
    """Cat-tails, for the shore."""
    r = L.rng
    W, H = L.w / SS, L.h / SS
    for q in range(16):
        n = 50
        top = H * (0.5 + 0.45 * r.random())
        p, _ = walk(r, W / 2 + r.normal(0, W * 0.17), H, -np.pi / 2 + r.normal(0, 0.10), n, top / n, 0.007 + 0.006 * r.random(), 0.0)
        cat = q % 3 == 0
        L.stroke(p, 5 if not cat else 3, 1 if not cat else 2)
        L.lay(0.5, 0.6)
        if cat:
            a, b = p[-8], p[-2]
            L.stroke(np.linspace(a, b, 6), 11, 11)
            L.lay(0.85, 0.8, 0.9 + 0.15 * L.noise(3))


def lily(L):
    """Lily pads floating, seen from the side and a little above; one flower."""
    r = L.rng
    W, H = L.w / SS, L.h / SS
    for x, w in ((0.20, 0.19), (0.52, 0.24), (0.82, 0.16)):
        cx, cy, rx, ry = W * x, H * 0.34 + r.normal(0, 3), W * w, W * w * 0.17
        a = np.linspace(0.35, 2 * np.pi - 0.05, 60)
        L.poly(np.concatenate([[[cx, cy]], np.stack([cx + rx * np.cos(a), cy + ry * np.sin(a)], 1)]))
        L.lay(0.62, 0.8, 0.85 + 0.2 * L.noise(8))
        for t in np.linspace(0.5, 6.1, 15):
            L.stroke([(cx, cy), (cx + rx * 0.95 * np.cos(t), cy + ry * 0.95 * np.sin(t))], 1.6, 0.6)
        L.lay(0.45, 0.5)
        s, _ = walk(r, cx, cy + 3, np.pi / 2, 20, H * 0.6 / 20, 0.03, 0.0)
        L.stroke(s, 2.6, 2)
        L.lay(0.35, 0.8)
    cx, cy = W * 0.40, H * 0.30
    for a in np.linspace(-1.15, 1.15, 9):
        d = np.array([np.sin(a), -np.cos(a)])
        n = np.array([d[1], -d[0]])
        t = np.linspace(0, 1, 14)[:, None]
        ln = 40 * (1 - 0.12 * abs(a))
        c = np.array([cx, cy]) + d * ln * t
        ww = 8 * np.sin(np.pi * t ** 0.8)
        L.poly(np.concatenate([c - n * ww, (c + n * ww)[::-1]]))
        L.lay(0.42, 0.6)


def roots(L):
    """A sunken tree: bare branches from one side of the bed."""
    r = L.rng
    W, H = L.w / SS, L.h / SS

    def grow(x, y, a, w, depth):
        n = 10
        p, a2 = walk(r, x, y, a, n, H * 0.026 * (0.75 + 0.5 * r.random()) * (0.6 + 0.13 * depth), 0.10, 0.02)
        # Twigs that would leave the picture bend back into it.
        q = p.copy()
        q[:, 0] = W * (0.5 + 0.46 * np.tanh((p[:, 0] / W - 0.5) / 0.46))
        L.stroke(q, w, w * 0.62)
        if depth == 0:
            return
        for _ in range(2 if depth < 4 else 3):
            i = r.integers(4, n + 1)
            grow(p[i][0], p[i][1], a2 + r.choice([-1, 1]) * (0.35 + 0.55 * r.random()), w * (0.50 + 0.16 * r.random()), depth - 1)
    grow(W * 0.46, H + 4, -np.pi / 2 - 0.12, 34, 5)
    grow(W * 0.55, H + 4, -np.pi / 2 + 0.45, 26, 4)
    bark = 0.86 + 0.14 * L.noise(4).clip(-1.5, 1.5) + 0.08 * L.noise(1.5)
    L.lay(0.72, 0.8, bark)


def rock(L):
    """Stones let no light through, but their edges glow; barnacles and a shell sit on them."""
    r = L.rng
    W, H = L.w / SS, L.h / SS
    for cx, w, h in ((0.30, 0.27, 0.62), (0.70, 0.25, 0.48), (0.50, 0.22, 0.90)):
        a = np.linspace(np.pi, 2 * np.pi, 40)
        k = 1 + 0.06 * np.sin(a * 5 + r.random() * 6) + 0.05 * np.sin(a * 11 + r.random() * 6)
        L.poly(np.concatenate([np.stack([W * cx + W * w * np.cos(a) * k, H + H * h * np.sin(a) * k], 1), [[W * (cx + w), H + 5], [W * (cx - w), H + 5]]]))
        yy = np.mgrid[0:L.h, 0:L.w][0] / L.h
        L.lay(0.42, 1.2, 0.62 + 0.30 * L.noise(20).clip(-1, 1) + 0.25 * (1 - yy))
        L.stroke(np.stack([W * cx + W * w * np.cos(a) * k, H + H * h * np.sin(a) * k], 1), 2, 2)
        L.lay(0.35, 0.8)
    for _ in range(40):
        x, y = W * (0.12 + 0.76 * r.random()), H * (0.45 + 0.5 * r.random())
        L.ring(x, y, 3 + 3 * r.random(), 1.6)
    L.lay(0.30, 0.5)


def ruin(L):
    """A sunken arch of an old wreck: ribs and planks."""
    r = L.rng
    W, H = L.w / SS, L.h / SS
    for i in range(7):
        x = W * (0.14 + 0.12 * i)
        t = np.linspace(0, 1, 24)
        top = H * (0.18 + 0.05 * abs(i - 3) + 0.1 * r.random())
        L.stroke(np.stack([x + W * 0.10 * np.sin(t * 2.4) * (1 if i < 4 else 0.7), H - (H - top) * t], 1), 15, 7)
        L.lay(0.55, 0.8, 0.85 + 0.18 * L.noise(4).clip(-1.5, 1.5))
    for j in range(4):
        y = H * (0.50 + 0.13 * j)
        a, b = 0.06 + 0.1 * r.random(), 0.95 - 0.2 * r.random()
        t = np.linspace(a, b, 20)
        L.stroke(np.stack([W * t, y + 8 * np.sin(t * 5 + j)], 1), 17, 15)
        L.lay(0.38, 0.8, 0.8 + 0.2 * L.noise(4).clip(-1.5, 1.5))
    for _ in range(30):
        L.dot(W * (0.1 + 0.8 * r.random()), H * (0.48 + 0.45 * r.random()), 2.4)
    L.cut(0.5, 0.8)


def shells(L):
    """Litter of the bed: shells, a starfish, pebbles, in one strip."""
    r = L.rng
    W, H = L.w / SS, L.h / SS
    def fan(cx, cy, s, tilt):
        for a in np.linspace(-1.1, 1.1, 13):
            b = a + tilt
            p = [(cx, cy), (cx + s * 0.6 * np.sin(b), cy - s * 0.6 * np.cos(b)), (cx + s * np.sin(b) * (1 - 0.1 * a * a), cy - s * np.cos(b) * (1 - 0.1 * a * a))]
            L.stroke(p, 1.5, s * 0.15)
        L.lay(0.62, 0.6)
    def snail(cx, cy, s):
        t = np.linspace(0, 5.2 * np.pi, 120)
        q = s * np.exp(-t * 0.16)
        p = np.stack([cx + q * np.cos(t), cy - q * np.sin(t) * 0.9], 1)
        for i in range(len(p) - 1):
            L.stroke(p[i:i + 2], q[i] * 0.42, q[i] * 0.42)
        L.lay(0.6, 0.7, 0.8 + 0.2 * np.sin(L.noise(3) * 6))
    def star(cx, cy, s, rot):
        for i in range(5):
            a = rot + i * 2 * np.pi / 5
            p, _ = walk(r, cx, cy, a, 12, s / 12, 0.05)
            L.stroke(p, s * 0.34, s * 0.07)
        L.lay(0.62, 0.7, 0.75 + 0.35 * np.sin(L.noise(2.5) * 5))
    fan(W * 0.10, H * 0.90, 34, -0.3)
    snail(W * 0.28, H * 0.72, 22)
    star(W * 0.50, H * 0.66, 38, 0.3)
    fan(W * 0.70, H * 0.86, 26, 0.5)
    snail(W * 0.88, H * 0.76, 16)
    for _ in range(26):
        L.dot(W * r.random(), H * (0.84 + 0.12 * r.random()), 3 + 6 * r.random(), 255, 2 + 3 * r.random())
    L.lay(0.45, 0.8, 0.8 + 0.3 * L.noise(4))


def leaves(L):
    """Four drifting leaves in a row, for currents."""
    r = L.rng
    W, H = L.w / SS, L.h / SS
    for q in range(4):
        cx, cy, ln = W * (0.125 + 0.25 * q), H / 2, W * 0.105
        t = np.linspace(-1, 1, 30)
        wd = ln * (0.40 + 0.12 * (q % 2)) * (1 - t * t) ** 0.8 * (1 + 0.10 * np.sin(t * (18 if q % 2 else 1)))
        L.poly(np.concatenate([np.stack([cx + ln * t, cy - wd], 1), np.stack([cx + ln * t, cy + wd], 1)[::-1]]))
        L.lay(0.42, 0.6, 0.85 + 0.2 * L.noise(7))
        L.stroke([(cx - ln * 1.15, cy), (cx, cy), (cx + ln, cy)], 2.2, 1)
        for s in (-1, 1):
            for u in np.linspace(-0.7, 0.75, 7):
                w = ln * 0.38 * (1 - u * u)
                L.stroke([(cx + ln * u, cy), (cx + ln * (u + 0.16), cy + s * w)], 1.1, 0.7)
        L.lay(0.5, 0.5)


def jelly(L):
    r = L.rng
    W, H = L.w / SS, L.h / SS
    cx, cy, R = W / 2, H * 0.27, W * 0.38
    for i in range(18):
        a = (i - 8.5) / 8.5
        p, _ = walk(r, cx + a * R * 0.86, cy + 6, np.pi / 2, 40, H * (0.42 + 0.25 * r.random()) / 40, 0.09)
        L.stroke(p, 2.0, 0.8)
    L.lay(0.40, 0.6)
    for i in range(4):
        p, _ = walk(r, cx + (i - 1.5) * R * 0.22, cy, np.pi / 2, 40, H * 0.55 / 40, 0.13)
        for w in (11, 5):
            L.stroke(p, w, 2)
            L.lay(0.26, 0.8)
    a = np.linspace(np.pi, 2 * np.pi, 50)
    bell = np.concatenate([np.stack([cx + R * np.cos(a), cy + 8 + R * 0.86 * np.sin(a)], 1), [[cx + R * (1 - 2 * k), cy + 8 + 7 * abs(np.sin(k * 8 * np.pi))] for k in np.linspace(0, 1, 50)]])
    L.poly(bell)
    L.lay(0.36, 1.0, 0.9 + 0.12 * L.noise(14))
    for t in np.linspace(-0.92, 0.92, 15):
        q = np.linspace(0.1, 1, 14)
        L.stroke(np.stack([cx + R * t * np.sin(q * np.pi / 2), cy + 8 - R * 0.86 * np.cos(q * np.pi / 2) * np.sqrt(1 - 0.12 * t * t)], 1), 1.0, 2.2)
    L.lay(0.40, 0.6)
    for i in range(4):
        L.ring(cx + (i - 1.5) * R * 0.30, cy - R * 0.38, R * 0.13, 3.2, 255, R * 0.10)
    L.lay(0.5, 0.7)


def crab(L):
    r = L.rng
    W, H = L.w / SS, L.h / SS
    cx, cy = W / 2, H * 0.62
    for s in (-1, 1):
        for i in range(4):
            a = 0.10 + 0.27 * i
            k = np.array([cx + s * W * (0.27 + 0.03 * i), cy - H * (0.16 - 0.10 * i)])
            f = np.array([cx + s * W * (0.40 + 0.035 * (3 - abs(i - 1.2))), H * (0.93 + 0.012 * i)])
            L.stroke([(cx + s * W * 0.15, cy + i * 4), k], 8, 7)
            L.stroke([k, (k * 0.4 + f * 0.6) + np.array([s * 5, -5]), f], 7, 2)
        el, wr = np.array([cx + s * W * 0.26, cy - H * 0.16]), np.array([cx + s * W * 0.25, cy - H * 0.33])
        L.stroke([(cx + s * W * 0.15, cy - 8), el], 11, 11)
        L.stroke([el, wr], 12, 14)
        for q in (-1, 1):
            t = np.linspace(0, 1, 14)
            L.stroke(np.stack([wr[0] + q * W * 0.045 * np.sin(t * 2.7) - s * W * 0.03 * t, wr[1] - H * 0.24 * t], 1), 15 if q == s else 10, 3)
    L.lay(0.62, 0.8, 0.8 + 0.25 * L.noise(4))
    a = np.linspace(0, 2 * np.pi, 60)
    L.poly(np.stack([cx + W * 0.20 * np.cos(a) * (1 + 0.05 * np.cos(3 * a)), cy + H * 0.145 * np.sin(a) * (1 + 0.12 * np.sin(a))], 1))
    L.lay(0.70, 0.8, 0.85 + 0.2 * L.noise(6))
    for s in (-1, 1):
        L.stroke([(cx + s * W * 0.06, cy - H * 0.12), (cx + s * W * 0.075, cy - H * 0.22)], 4, 4)
        L.dot(cx + s * W * 0.075, cy - H * 0.235, 6)
    L.lay(0.85, 0.5)
    for s in (-1, 1):
        L.dot(cx + s * W * 0.075, cy - H * 0.235, 2.8)
        L.stroke([(cx + s * W * 0.05, cy + H * 0.02), (cx + s * W * 0.11, cy - H * 0.02)], 2.5, 1.5)
    L.cut(0.4)


ALL = dict(plume=(plume, 384, 768), plume2=(lambda L: plume(L, 0.8, 0.12), 320, 640), ribbon=(ribbon, 448, 640), kelp=(kelp, 320, 960), grass=(grass, 320, 640), bladder=(bladder, 448, 576),
           fern=(fern, 384, 768), reeds=(reeds, 384, 640), lily=(lily, 512, 256), roots=(roots, 640, 640), rock=(rock, 512, 288), ruin=(ruin, 640, 448), shells=(shells, 640, 128), leaves=(leaves, 512, 96),
           jelly=(jelly, 256, 448), crab=(crab, 288, 224))

if __name__ == '__main__':
    for n in sys.argv[2:] or list(ALL):
        fn, w, h = ALL[n]
        L = Leaf(w, h, n)
        fn(L)
        L.out().save('%s/%s.png' % (sys.argv[1], n))
        print(n, flush=True)
