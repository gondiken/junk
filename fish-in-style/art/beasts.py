"""The two with arms, drawn by hand: octopus and squid. Same channels as fish.py, arms to the right. usage: beasts.py OUT_DIR"""
import sys
import numpy as np
from PIL import Image
from plants import Leaf, walk, SS
from fish import smooth


def finish(body, bones, soft, path):
    w, h = body.w // SS, body.h // SS
    def small(a):
        return Image.fromarray((np.clip(a, 0, 1) * 255).astype(np.uint8)).resize((w, h), Image.LANCZOS)
    d = 1 - body.clear
    Image.merge('RGBA', [small(d * (1 + 0.05 * body.rng.standard_normal(d.shape))), small(1 - bones.clear), small(1 - soft.clear), small(d * 2.4)]).save(path)


def suckers(L, p, w0, w1, side):
    n = len(p)
    for i in range(3, n - 1, 1):
        t = i / n
        d = p[i] - p[i - 1]
        nrm = np.array([-d[1], d[0]]) / max(1e-6, np.hypot(*d))
        w = w0 + (w1 - w0) * t
        c = p[i] + nrm * side * w * 0.28
        L.ring(c[0], c[1], max(1.4, w * 0.17), max(1, w * 0.06))
    L.lay(0.5, 0.4)


def octopus(path):
    W, H = 1024, 512
    L, B, F = Leaf(W, H, 'octopus'), Leaf(W, H, 'b'), Leaf(W, H, 'f')
    r = np.random.default_rng(8)
    ends = np.linspace(-1, 1, 8)
    for i, e in enumerate(ends[[0, 7, 2, 5, 1, 6, 3, 4]]):
        a = e * 0.75
        p = [np.array([520 + 10 * abs(e), 256 + e * 52])]
        n = 58
        curl = r.choice([-1, 1]) * (0.5 + r.random())
        for k in range(n):
            t = k / n
            a += (-e * 0.030) + curl * 0.20 * smooth(0.62, 1.0, t) + 0.03 * np.sin(t * 9 + i)
            p.append(p[-1] + (440 - 40 * abs(e)) / n * 1.12 * np.array([np.cos(a), np.sin(a)]) * (1 - 0.35 * t))
        p = np.array(p)
        L.stroke(p, 40, 4)
        L.lay(0.46, 0.7, 0.88 + 0.14 * L.noise(7).clip(-1.5, 1.5))
        F.stroke(p, 40, 4)
        suckers(L, p, 40, 4, 1 if e > 0 else -1)
    F.lay(0.8)
    t = np.linspace(0, 2 * np.pi, 80)
    m = np.stack([330 - 190 * np.cos(t) * (1 + 0.06 * np.sin(2 * t)), 246 + 128 * np.sin(t) * (1 - 0.12 * np.cos(t))], 1)
    L.poly(m)
    L.lay(0.55, 1.0, 0.86 + 0.18 * L.noise(11).clip(-1.5, 1.5))
    L.poly(np.array([(430, 190), (560, 196), (590, 256), (560, 316), (430, 322)]))
    L.lay(0.40, 5)
    for _ in range(70):
        x, y = 160 + 330 * r.random(), 150 + 190 * r.random()
        L.ring(x, y, 3 + 6 * r.random(), 1.5)
    L.lay(0.3, 0.5)
    L.dot(505, 196, 30)
    L.lay(0.8, 0.7)
    L.dot(509, 197, 17, 255, 8)
    L.cut(0.5)
    # What shines through: gill plumes, ink sac, beak.
    for q in (-1, 1):
        for k in range(14):
            B.stroke([(300 + k * 9, 246 + q * 18), (292 + k * 9, 246 + q * (62 - k * 2))], 4, 1.5)
        B.stroke([(296, 246 + q * 18), (424, 246 + q * 18)], 6, 3)
    B.lay(0.75, 0.8)
    B.dot(250, 250, 32, 255, 20)
    B.dot(575, 256, 13, 255, 16)
    B.lay(0.7, 2)
    finish(L, B, F, path + '/octopus.png')


def squid(path):
    W, H = 1024, 512
    L, B, F = Leaf(W, H, 'squid'), Leaf(W, H, 'b'), Leaf(W, H, 'f')
    r = np.random.default_rng(5)
    for i in range(8):
        e = (i - 3.5) / 3.5
        p, _ = walk(r, 700, 256 + e * 26, e * 0.42, 40, (165 + 30 * r.random()) / 40, 0.045, 0.03, 0)
        L.stroke(p, 15, 2.5)
        F.stroke(p, 15, 2.5)
        L.lay(0.46, 0.6)
        suckers(L, p, 15, 3, 1 if e > 0 else -1)
    for s in (-1, 1):
        p, _ = walk(r, 700, 256 + s * 10, s * 0.10, 60, 270 / 60, 0.03, 0.04, 0)
        L.stroke(p, 6, 5)
        q = np.linspace(0, 1, 12)[:, None]
        L.poly(np.concatenate([p[-1] + (q - .3) * np.array([54, 0]) + np.sin(q * np.pi) * np.array([0, 9]), (p[-1] + (q - .3) * np.array([54, 0]) - np.sin(q * np.pi) * np.array([0, 9]))[::-1]]))
        F.stroke(p, 6, 5)
        L.lay(0.6, 0.6)
    F.lay(0.8)
    # Mantle and fins.
    for s in (-1, 1):
        t = np.linspace(0, 1, 30)
        x = 70 + 250 * t
        y = 256 + s * (18 + 122 * np.sin(np.pi * t ** 0.85) ** 0.9)
        L.poly(np.concatenate([np.stack([x, y], 1), [[320, 256], [66, 256]]]))
        L.lay(0.34, 0.8, 0.85 + 0.15 * np.sin(np.mgrid[0:L.h, 0:L.w][1] / 11.0))
        F.poly(np.concatenate([np.stack([x, y], 1), [[320, 256], [66, 256]]]))
        F.lay(0.7)
    x = np.linspace(58, 612, 60)
    hw = 64 * np.sin(np.clip((x - 50) / 560, 0, 1) * 1.45) ** 0.55
    L.poly(np.concatenate([np.stack([x, 256 - hw], 1), np.stack([x, 256 + hw], 1)[::-1]]))
    L.lay(0.46, 0.9, 0.92 + 0.08 * L.noise(20).clip(-1, 1))
    for _ in range(330):
        a, b = 90 + 510 * r.random(), 256 + 112 * (r.random() - 0.5)
        L.dot(a, b, 1.5 + 3.4 * r.random() ** 2)
    L.cut(0.6, 0.55)
    L.stroke(np.stack([x, 256 - hw], 1), 2.4, 3.4)
    L.stroke(np.stack([x, 256 + hw], 1), 2.4, 3.4)
    L.lay(0.4, 0.5)
    L.poly(np.array([(604, 214), (660, 204), (716, 222), (724, 256), (716, 290), (660, 308), (604, 298)]))
    L.lay(0.50, 1.2)
    L.dot(664, 240, 28)
    L.lay(0.85, 0.6)
    L.dot(667, 241, 15)
    L.cut(0.5)
    L.dot(661, 234, 4.5)
    L.lay(0.95, 0.4)
    B.stroke([(80, 256), (340, 252), (600, 256)], 6, 15)
    B.lay(0.85, 1)
    for q in (-1, 1):
        for k in range(16):
            B.stroke([(420 + k * 9, 256 + q * 14), (412 + k * 9, 256 + q * (46 - k))], 3.4, 1.4)
    B.lay(0.6, 0.8)
    finish(L, B, F, path + '/squid.png')


octopus(sys.argv[1])
squid(sys.argv[1])
