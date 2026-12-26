"""Stained glass, made the way a glazier would: panes of coloured glass, lead between them, paint fired on top, winter light behind.

A Window collects panes (later ones cover earlier ones) in its own units; render() returns an RGBA float picture.
"""
import numpy as np
from PIL import Image, ImageDraw
from scipy import ndimage as nd


def rgb(h):
    h = h.lstrip('#')
    return np.array([int(h[i:i + 2], 16) / 255 for i in (0, 2, 4)], np.float32) ** 2.2


def smooth(pts, closed=True, n=14):
    """A curve through points. A point given as (x, y, 1) stays a sharp corner."""
    P = [(p[0], p[1]) for p in pts]
    S = [len(p) > 2 and p[2] == 1 for p in pts]
    m = len(P)
    out = []
    for i in range(m if closed else m - 1):
        p1, p2 = np.array(P[i], float), np.array(P[(i + 1) % m], float)
        p0 = np.array(P[(i - 1) % m], float) if closed or i > 0 else p1
        p3 = np.array(P[(i + 2) % m], float) if closed or i + 2 < m else p2
        l = np.hypot(*(p2 - p1)) + 1e-9
        def tan(a, b, c):
            d = c - a
            return d / (np.hypot(*d) + 1e-9) * l
        t1 = (p2 - p1) if S[i] else tan(p0, p1, p2)
        t2 = (p2 - p1) if S[(i + 1) % m] else tan(p1, p2, p3)
        for k in range(n):
            t = k / n
            out.append(tuple((2 * t**3 - 3 * t**2 + 1) * p1 + (t**3 - 2 * t**2 + t) * t1 + (-2 * t**3 + 3 * t**2) * p2 + (t**3 - t**2) * t2))
    if not closed:
        out.append(P[-1])
    return out


def noise(h, w, cell, seed, octaves=4, stretch=(1, 1)):
    r = np.random.default_rng(seed)
    o = np.zeros((h, w), np.float32)
    amp = 1
    for k in range(octaves):
        cy, cx = max(1.5, cell * stretch[0] / 2**k), max(1.5, cell * stretch[1] / 2**k)
        gh, gw = int(h / cy) + 4, int(w / cx) + 4
        g = r.standard_normal((gh, gw)).astype(np.float32)
        yy = (np.arange(h, dtype=np.float32) / cy)[:, None] + 1
        xx = (np.arange(w, dtype=np.float32) / cx)[None, :] + 1
        big = nd.map_coordinates(g, np.broadcast_arrays(yy, xx), order=2, mode='nearest')
        o += amp * big
        amp *= 0.5
    return o / 1.4


def winter(h, w, seed=3, glow=(0.5, 0.35)):
    """What stands behind the window: a pale sun in haze over snow and bare trees, all out of focus."""
    y, x = np.mgrid[0:h, 0:w].astype(np.float32)
    s = max(h, w)
    d = np.hypot((x - glow[0] * w) / s, (y - glow[1] * h) / s)
    L = 0.62 + 0.75 * np.exp(-(d / 0.33) ** 2) - 0.18 * (y / h)
    n = noise(h, w, s / 7, seed, 3)
    return (L * (1 + 0.13 * n)).astype(np.float32)


class Window:
    def __init__(self, w, h):
        self.w, self.h = w, h
        self.panes = []      # (polygon, colour, streak angle)
        self.paint = []      # (polygon or line, darkness, width)

    def pane(self, pts, colour, curve=True, angle=None, alpha=1):
        poly = smooth(pts) if curve else [(p[0], p[1]) for p in pts]
        self.panes.append((poly, rgb(colour) if colour else None, angle, alpha))
        return self

    def circle(self, x, y, r, colour, n=48):
        a = np.linspace(0, 2 * np.pi, n, endpoint=False)
        return self.pane([(x + r * np.cos(t), y + r * np.sin(t)) for t in a], colour, False)

    def brush(self, pts, width, dark=0.92, closed=False):
        """A painted stroke, thin at its ends."""
        c = np.array(smooth(pts, closed, 10))
        n = len(c)
        d = np.gradient(c, axis=0)
        d /= np.hypot(d[:, 0], d[:, 1])[:, None] + 1e-9
        t = np.linspace(0, 1, n)
        wd = width * (np.ones(n) if closed else np.clip(np.sin(np.pi * np.clip(t * 0.94 + 0.04, 0, 1)), 0, 1) ** 0.6) / 2
        q = np.stack([-d[:, 1], d[:, 0]], 1) * wd[:, None]
        self.paint.append(([tuple(p) for p in np.concatenate([c + q, (c - q)[::-1]])], dark))
        return self

    def blot(self, pts, dark=0.95, curve=True):
        self.paint.append((smooth(pts) if curve else pts, dark))
        return self

    def render(self, scale, lead=1.1, seed=1, back=None, depth=1.0, bloom=0.3, outside=None, solder=True, edge_lead=True, light=1.35):
        """lead is half the width of the came, in the window's units. Returns RGBA in 0..1, clear where there is no glass."""
        SS = 2
        W, H = int(round(self.w * scale)), int(round(self.h * scale))
        w, h = W * SS, H * SS
        k = scale * SS
        ids = Image.new('I', (w, h), 0)
        dr = ImageDraw.Draw(ids)
        cols = [np.zeros(3, np.float32)]
        ang = [0.0]
        r = np.random.default_rng(seed)
        for i, (poly, c, a, al) in enumerate(self.panes):
            dr.polygon([(x * k, y * k) for x, y in poly], fill=i + 1 if c is not None else 0)
            cols.append(c if c is not None else np.zeros(3, np.float32))
            ang.append(a if a is not None else r.uniform(0, np.pi))
        ids = np.array(ids)
        # Lead follows every border between panes.
        edge = np.zeros((h, w), bool)
        edge[:, 1:] |= ids[:, 1:] != ids[:, :-1]
        edge[1:, :] |= ids[1:, :] != ids[:-1, :]
        d = nd.distance_transform_edt(~edge).astype(np.float32) / k
        d += 0.10 * lead * noise(h, w, 9 * k * lead, seed + 5, 2)
        inside = ids > 0
        came = np.clip((lead - d) * k * 0.8 + 0.5, 0, 1)
        if not edge_lead:
            came = came * inside
        # Glass: streaks along the sheet it was cut from, seeds, a slightly uneven surface.
        n1 = noise(h, w, 16 * k, seed + 11, 4, (0.35, 1.7))
        n2 = noise(h, w, 16 * k, seed + 12, 4, (1.7, 0.35))
        A = np.array(ang, np.float32)[ids]
        mix = 0.5 + 0.5 * np.cos(2 * A)
        st = n1 * mix + n2 * (1 - mix)
        jig = np.array([0] + list(r.uniform(-1, 1, len(self.panes))), np.float32)[ids]
        wav = noise(h, w, 5 * k, seed + 13, 3)
        if back is None:
            B = winter(h, w, seed + 20)
        else:
            B = back(h, w) if callable(back) else back
        # The scene behind is bent by each pane by its own amount.
        gy, gx = np.gradient(wav)
        yy, xx = np.mgrid[0:h, 0:w].astype(np.float32)
        off = 7 * k * depth
        B = nd.map_coordinates(B, [np.clip(yy + gy * off * 3 + jig * off, 0, h - 1), np.clip(xx + gx * off * 3 - jig * off * 0.7, 0, w - 1)], order=1)
        thick = np.clip(0.95 + 0.20 * st + 0.22 * jig, 0.45, 1.7)[..., None]
        C = np.array(cols, np.float32)
        base = np.clip(C[ids], 0.0015, 1)
        glass = base ** thick * (B * light)[..., None]
        # Thicker, slower light at the rim of each pane, and one bright line where the cut edge catches it.
        rim = np.exp(-np.clip(d - lead, 0, 9) / (0.9 * max(lead, .6)))
        glass *= (1 - 0.42 * rim)[..., None]
        dy, dx = np.gradient(nd.gaussian_filter(np.minimum(d, lead * 3), 1.2))
        facing = np.clip((dx * 0.55 + dy * 0.83) * k, -1, 1)
        line = np.exp(-((d - lead * 1.35) / (0.28 * lead)) ** 2)
        glass += (base * 0.8 + 0.12) * (line * np.clip(facing, 0, 1) * 0.55)[..., None]
        # Seeds: tiny bubbles.
        nb = int(w * h / (k * k) / 55)
        for _ in range(nb):
            bx, by, br = r.integers(3, w - 3), r.integers(3, h - 3), max(1.0, r.uniform(0.10, 0.30) * k)
            R = int(br * 2 + 2)
            y0, y1, x0, x1 = max(0, by - R), min(h, by + R + 1), max(0, bx - R), min(w, bx + R + 1)
            q = np.hypot(yy[y0:y1, x0:x1] - by, (xx[y0:y1, x0:x1] - bx) * 1.5) / br
            glass[y0:y1, x0:x1] *= (1 + 0.5 * np.exp(-(q / 0.6) ** 2) - 0.35 * np.exp(-((q - 1.1) / 0.3) ** 2))[..., None]
        # Paint.
        if self.paint:
            p = Image.new('L', (w, h), 0)
            pd = ImageDraw.Draw(p)
            for poly, dark in self.paint:
                pd.polygon([(x * k, y * k) for x, y in poly], fill=int(255 * dark))
            p = nd.gaussian_filter(np.asarray(p, np.float32) / 255, 0.6)
            grain = np.clip(0.93 + 0.10 * noise(h, w, 1.6 * k, seed + 31, 2), 0.6, 1)
            glass *= (1 - np.clip(p * grain, 0, 0.985))[..., None]
        # Lead: round-backed, dull, lit from the upper left; solder where strips meet.
        prof = np.sqrt(np.clip(1 - (d / lead) ** 2, 0, 1)).astype(np.float32)
        prof = nd.gaussian_filter(prof, 0.12 * k * lead) + 0.05 * noise(h, w, 1.2 * k, seed + 41, 2)
        if solder:
            e = nd.uniform_filter(edge.astype(np.float32), max(3, int(2.0 * lead * k)))
            thr = np.quantile(e[edge], 0.965) if edge.any() else 1
            s = nd.gaussian_filter((e > thr).astype(np.float32), 0.5 * lead * k)
            prof += 0.75 * s
        ly, lx = np.gradient(prof)
        s = 1.25 * lead * k
        nx, ny = -lx * s, -ly * s
        nz = 1 / np.sqrt(nx * nx + ny * ny + 1)
        dif = np.clip((-0.5 * nx - 0.68 * ny + 0.55) * nz, 0, 1)
        spec = np.clip((-0.33 * nx - 0.45 * ny + 0.83) * nz, 0, 1) ** 26
        metal = (0.012 + 0.060 * dif + 0.30 * spec)[..., None] * np.array([0.92, 0.98, 1.12], np.float32)
        # Light spills round the bars.
        gl = glass * inside[..., None]
        q = 4
        small = gl[:h // q * q, :w // q * q].reshape(h // q, q, w // q, q, 3).mean((1, 3))
        halo = sum(nd.gaussian_filter(small, (sg * k / q, sg * k / q, 0)) * wt for sg, wt in ((1.2, .5), (4, .35), (11, .25)))
        halo = np.stack([nd.zoom(halo[..., i], (h / halo.shape[0], w / halo.shape[1]), order=1) for i in range(3)], -1)
        out = gl * (1 - came[..., None]) + metal * came[..., None] + halo * bloom
        a = np.clip(np.maximum(inside.astype(np.float32), came), 0, 1)
        out = out[:H * SS, :W * SS].reshape(H, SS, W, SS, 3).mean((1, 3))
        a = a.reshape(H, SS, W, SS).mean((1, 3))
        out = 1 - np.exp(-out * 1.55)          # film-like shoulder
        out = np.clip(out, 0, 1) ** (1 / 2.2)
        return np.dstack([out, a]).astype(np.float32)


def save(img, path, bg=None):
    if bg is not None:
        a = img[..., 3:]
        img = img[..., :3] * a + np.array(bg, np.float32) * (1 - a)
    Image.fromarray((np.clip(img, 0, 1) * 255 + .5).astype(np.uint8)).save(path)
