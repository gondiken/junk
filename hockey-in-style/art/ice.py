"""Paints the lake ice, the ivory grain and the carved friezes.
usage: ice.py ASSETS_DIR"""
import sys
import numpy as np
from PIL import Image, ImageDraw
from scipy.ndimage import gaussian_filter

OUT = sys.argv[1]
N = 1024


def cloud(n, scale, seed, sx=1.0, sy=1.0):
    g = np.random.default_rng(seed).standard_normal((n, n))
    ky, kx = np.meshgrid(np.fft.fftfreq(n), np.fft.fftfreq(n), indexing='ij')
    a = np.real(np.fft.ifft2(np.fft.fft2(g) * np.exp(-((kx * sx) ** 2 + (ky * sy) ** 2) * scale ** 2)))
    return a / a.std()


def walk(r, x, y, a, n, step, wander, jag):
    p = [(x, y)]
    t = 0
    for _ in range(n):
        t = t * 0.9 + r.normal(0, wander)
        a += t
        b = a + r.normal(0, jag)
        x += step * np.cos(b)
        y += step * np.sin(b)
        p.append((x, y))
    return p


def cracks(seed, count, long):
    """red: the crack itself; green: its wall going down into the ice, seen from the side."""
    S = 2
    r = np.random.default_rng(seed)
    line, wall = (Image.new('L', (N * S, N * S)) for _ in range(2))
    dl, dw = ImageDraw.Draw(line), ImageDraw.Draw(wall)
    todo = [(r.random() * N, r.random() * N, r.random() * 6.28, int(long * (0.6 + 0.8 * r.random())), 1.0) for _ in range(count)]
    while todo:
        x, y, a, n, w = todo.pop()
        p = walk(r, x, y, a, n, 9, 0.022, 0.16)
        side = r.choice((-1, 1)) * (0.6 + 0.8 * r.random()) * w
        for i in range(len(p) - 1):
            k = 1 - (i / len(p)) ** 2
            for ox in (-N, 0, N):
                for oy in (-N, 0, N):
                    q = [((p[j][0] + ox) * S, (p[j][1] + oy) * S) for j in (i, i + 1)]
                    if max(q[0][0], q[1][0]) < -90 or min(q[0][0], q[1][0]) > N * S + 90 or max(q[0][1], q[1][1]) < -90 or min(q[0][1], q[1][1]) > N * S + 90:
                        continue
                    dl.line(q, fill=int(255 * min(1, 0.35 + 0.75 * w * k)), width=max(1, int(round(3.4 * w * k * S / 2))))
                    h = 26 * side * k * S * (0.7 + 0.5 * np.sin(i * 0.31) * np.sin(i * 0.083 + 1))
                    dw.polygon([q[0], q[1], (q[1][0] + h * 0.5, q[1][1] + h), (q[0][0] + h * 0.5, q[0][1] + h)], fill=int(70 + 110 * k * w * (0.75 + 0.25 * np.sin(i * 0.17))))
            if w > 0.25 and r.random() < 0.055:
                b = np.arctan2(p[i + 1][1] - p[i][1], p[i + 1][0] - p[i][0]) + r.choice((-1, 1)) * (0.5 + 0.9 * r.random())
                todo.append((p[i][0], p[i][1], b, int(n * 0.35 * (0.4 + r.random())), w * 0.5))
    f = lambda im: np.asarray(im.resize((N, N), Image.LANCZOS), np.float32) / 255
    return f(line), gaussian_filter(f(wall), 2.2, mode='wrap')


def bubbles(seed):
    """White discs of gas frozen in stacks."""
    S = 2
    r = np.random.default_rng(seed)
    im = Image.new('L', (N * S, N * S))
    d = ImageDraw.Draw(im)
    for _ in range(26):
        cx, cy, n, spread = r.random() * N, r.random() * N, int(4 + 26 * r.random() ** 2), 20 + 60 * r.random()
        for _ in range(n):
            x, y, q = cx + r.normal(0, spread), cy + r.normal(0, spread), 1.5 + 13 * r.random() ** 3
            for ox in (-N, 0, N):
                for oy in (-N, 0, N):
                    b = [(x + ox - q) * S, (y + oy - q * 0.9) * S, (x + ox + q) * S, (y + oy + q * 0.9) * S]
                    if b[2] < 0 or b[3] < 0 or b[0] > N * S or b[1] > N * S:
                        continue
                    d.ellipse(b, fill=int(60 + 90 * r.random()), outline=int(150 + 90 * r.random()), width=2)
    return gaussian_filter(np.asarray(im.resize((N, N), Image.LANCZOS), np.float32) / 255, 0.6, mode='wrap')


def ice():
    l1, w1 = cracks(5, 7, 95)
    l2, w2 = cracks(9, 10, 26)
    line = np.clip(l1 + 0.6 * l2, 0, 1)
    wall = np.clip(0.9 * w1 + 0.5 * w2, 0, 1)
    b = bubbles(3)
    # Fine powder, for how scraped ice breaks up at its edges.
    c = 0.5 + 0.13 * cloud(N, 3, 1) + 0.10 * cloud(N, 9, 2) + 0.10 * cloud(N, 26, 3)
    Image.fromarray((np.clip(np.stack([line, wall, b, c], -1), 0, 1) * 255).astype(np.uint8), 'RGBA').save(OUT + '/ice.png')


def grain():
    """red: ivory grain, long fine lines; green: blotches of age; blue: clouds; alpha: sparkle."""
    n = 512
    a = 0.5 + 0.13 * cloud(n, 1, 4, 1.5, 60) + 0.10 * cloud(n, 1, 5, 6, 130)
    b = 0.5 + 0.17 * cloud(n, 22, 6)
    c = 0.5 + 0.17 * cloud(n, 60, 7)
    s = np.random.default_rng(8).random((n, n)) ** 24
    Image.fromarray((np.clip(np.stack([a, b, c, s], -1), 0, 1) * 255).astype(np.uint8), 'RGBA').save(OUT + '/grain.png')


def frieze():
    """Four bands of carving, one above the other, each repeating along x: height and ink."""
    W, H, S = 1024, 512, 2
    ink = Image.new('L', (W * S, H * S), 0)
    d = ImageDraw.Draw(ink)
    x = np.arange(-40, W + 41, 2.0)
    band = H // 4

    def rope(y0, amp, period, phase, width, over):
        """A strand that passes over and under the others."""
        y = y0 + amp * np.sin(2 * np.pi * x / period + phase)
        pts = [(float(a) * S, float(b) * S) for a, b in zip(x, y)]
        for i in range(len(pts) - 1):
            k = np.sin(4 * np.pi * x[i] / period + 2 * phase + over)
            if k > -0.15:
                d.line(pts[max(0, i - 1):i + 3], fill=255, width=int((width + 7) * S))
                d.line(pts[max(0, i - 1):i + 3], fill=0, width=int(width * S))

    def edges(j):
        for y in (8, 15, band - 15, band - 8):
            d.line([(0, (j * band + y) * S), (W * S, (j * band + y) * S)], fill=235, width=3 * S)

    # 1: plait of three strands
    for o in (0, np.pi):
        for ph in (0, 2 * np.pi / 3, 4 * np.pi / 3):
            rope(band * 0.5, 27, 256, ph, 13, o)
    edges(0)
    # 2: rings and dots
    y = band * 1.5
    for i in range(16):
        c = 32 + i * 64
        for r in (25, 17, 5):
            d.ellipse([(c - r) * S, (y - r) * S, (c + r) * S, (y + r) * S], outline=240, width=4 * S)
        d.polygon([((c + 32) * S, (y - 22) * S), ((c + 38) * S, y * S), ((c + 32) * S, (y + 22) * S), ((c + 26) * S, y * S)], outline=240, width=3 * S)
    edges(1)
    # 3: leaves on a wandering stem
    y = band * 2.5
    yy = y + 16 * np.sin(2 * np.pi * x / 256)
    d.line([(float(a) * S, float(b) * S) for a, b in zip(x, yy)], fill=245, width=5 * S)
    for i in range(16):
        c = i * 64 + 10
        up = 1 if (i % 4) < 2 else -1
        q = y + 16 * np.sin(2 * np.pi * c / 256)
        for k in range(3):
            a = -up * (0.5 + 0.5 * k)
            e = (c + 40 * np.cos(a), q + 40 * np.sin(a))
            m = ((c + e[0]) / 2 + 7 * np.sin(a), (q + e[1]) / 2 - 7 * np.cos(a))
            m2 = ((c + e[0]) / 2 - 7 * np.sin(a), (q + e[1]) / 2 + 7 * np.cos(a))
            d.line([(c * S, q * S), (m[0] * S, m[1] * S), (e[0] * S, e[1] * S), (m2[0] * S, m2[1] * S), (c * S, q * S)], fill=240, width=3 * S)
    edges(2)
    # 4: planks with pegs
    for i in range(8):
        c = i * 128
        d.line([(c * S, (3 * band + 2) * S), (c * S, (4 * band - 2) * S)], fill=255, width=5 * S)
        for yy in (30, band - 30):
            d.ellipse([(c + 14) * S, (3 * band + yy - 5) * S, (c + 24) * S, (3 * band + yy + 5) * S], fill=230)
            d.ellipse([(c + 104) * S, (3 * band + yy - 5) * S, (c + 114) * S, (3 * band + yy + 5) * S], fill=230)
    edges(3)
    a = np.asarray(ink.resize((W, H), Image.LANCZOS), np.float32) / 255
    high = 1 - gaussian_filter(a, 2.2, mode='wrap')
    z = np.zeros_like(a)
    Image.fromarray((np.clip(np.stack([a, high, z, z + 1], -1), 0, 1) * 255).astype(np.uint8), 'RGBA').save(OUT + '/frieze.png')


ice()
grain()
frieze()
