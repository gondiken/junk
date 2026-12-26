"""Paints tube-lined tile motifs: pools of coloured glaze held between thin raised lines of clay.

A motif is a list of regions (an outline filled with one glaze) and lines, in units where the picture spans -1..1 with y
downwards. It is baked into two pictures: "paint" (colour and coverage, premultiplied) and "clay" (the surface slope in
red and green, and in blue the moment at which each spot appears while the motif grows).
"""
import numpy as np
from PIL import Image, ImageDraw
from scipy import ndimage as nd

SCALE = 3
rng = np.random.default_rng(7)
_big = {}


def noise(n, cells, seed):
    key = (n, cells, seed)
    if key not in _big:
        r = np.random.default_rng(seed).random((cells, cells)).astype(np.float32)
        k = np.arange(n) * cells / n
        z = nd.map_coordinates(r, np.meshgrid(k, k, indexing='ij'), order=3, mode='grid-wrap')
        _big[key] = (z - z.min()) / (z.max() - z.min())
    return _big[key]


def rgb(h):
    return np.array([int(h[i:i + 2], 16) for i in (1, 3, 5)], np.float32) / 255


def smooth(a, b, x):
    t = np.clip((x - a) / (b - a), 0, 1)
    return t * t * (3 - 2 * t)


class Motif:
    def __init__(self, size=256, line=0.026, clay='#f6ead0', zoom=1.):
        self.size, self.n = size, size * SCALE
        n = self.n
        self.colour = np.zeros((n, n, 3), np.float32)
        self.cover = np.zeros((n, n), bool)
        self.height = np.zeros((n, n), np.float32)
        self.time = np.ones((n, n), np.float32)
        self.line, self.clay, self.zoom = line, rgb(clay), zoom
        y, x = np.mgrid[0:n, 0:n].astype(np.float32)
        self.x, self.y = (x + .5) / n * 2 - 1, (y + .5) / n * 2 - 1
        self.r = np.hypot(self.x, self.y)
        self.seed = 1

    def px(self, pts):
        return [((p[0] * self.zoom + 1) * self.n / 2, (p[1] * self.zoom + 1) * self.n / 2) for p in pts]

    def mask(self, pts):
        im = Image.new('L', (self.n, self.n))
        ImageDraw.Draw(im).polygon(self.px(pts), fill=1)
        return np.asarray(im, bool)

    def region(self, pts, light, deep, veins=(), tip=None, time=None, line=None, clay=None, vein=0.5, flat=False):
        """Fills an outline. tip is a second colour that the glaze runs into away from the middle of the picture."""
        m = pts if isinstance(pts, np.ndarray) and pts.dtype == bool else self.mask(pts)
        if not m.any():
            return m
        n, w = self.n, (self.line if line is None else line)
        unit = 2 / n
        ys, xs = np.nonzero(m)
        pad = int(w / unit * 2) + 4
        y0, y1, x0, x1 = max(ys.min() - pad, 0), min(ys.max() + pad, n), max(xs.min() - pad, 0), min(xs.max() + pad, n)
        s = (slice(y0, y1), slice(x0, x1))
        mm = m[s]
        inside = nd.distance_transform_edt(mm) * unit
        outside = nd.distance_transform_edt(~mm) * unit
        d = np.where(mm, inside, -outside)
        self.seed += 1
        k = self.seed
        roll = lambda a: np.roll(a, (k * 131 % n, k * 217 % n), (0, 1))[s]
        cloud, fine = roll(noise(n, 9, 3)), roll(noise(n, 42, 4))
        deepest = max(inside.max(), 1e-3)
        # Glaze runs down before it sets, so it lies thickest against the lower lines.
        gy = nd.gaussian_filter(mm.astype(np.float32), .05 / unit, mode='constant')
        slope = np.gradient(gy, axis=0) / unit
        pool = np.exp(-np.maximum(d - w, 0) / (deepest * .34 + .012))
        thick = np.clip(.16 + .62 * pool + .34 * np.clip(-slope * .06, -.6, 1) + .40 * (cloud - .5) + .22 * (fine - .5), 0, 1)
        h = np.zeros_like(d)
        if veins:
            im = Image.new('L', (n, n))
            dr = ImageDraw.Draw(im)
            for v in veins:
                dr.line(self.px(v), fill=255, width=max(2, int(.013 / unit)), joint='curve')
            v = nd.gaussian_filter(np.asarray(im, np.float32)[s] / 255, 1.6)
            thick = np.clip(thick + vein * v, 0, 1.15)
            h -= v * .25
        c1, c2 = rgb(light), rgb(deep)
        col = c1 + (c2 - c1) * thick[..., None]
        if tip:
            r = self.r[s]
            rr = r[mm]
            t = smooth(np.quantile(rr, .35), np.quantile(rr, .97), r + (fine - .5) * .06)[..., None]
            col = col * (1 - t) + (rgb(tip) * (1.08 - .3 * thick[..., None])) * t
        if not flat:
            h += nd.gaussian_filter(.55 * (1 - np.exp(-np.maximum(d - w * .7, 0) / .045)), min(.03, deepest * .3) / unit)
        if w > 0:
            ridge = np.clip(1 - np.abs(d) / w, 0, 1)
            ridge = ridge * ridge * (3 - 2 * ridge)
            body = rgb(clay) if clay else self.clay
            lc = body * (1 - .10 * fine[..., None])
            a = smooth(.12, .5, ridge)[..., None]
            col = col * (1 - a) + lc * a
            h = np.maximum(h, 0) * (1 - ridge) + ridge * 1.0
        area = d > -w * .72
        self.colour[s] = np.where(area[..., None], col, self.colour[s])
        self.height[s] = np.where(area, h, self.height[s])
        tt = time[s] if time is not None else np.clip(self.r[s], 0, 1)
        self.time[s] = np.where(area, tt, self.time[s])
        self.cover[s] |= area
        return m

    def stroke(self, pts, width, light, deep, time=None, clay=None, line=None):
        """A tapering stem: width is a function of the way along, or a number."""
        pts = np.array(pts, float)
        way = np.concatenate([[0], np.cumsum(np.hypot(*np.diff(pts, axis=0).T))])
        even = np.linspace(0, way[-1], max(8, int(way[-1] * self.n / 5)))
        pts = np.column_stack([np.interp(even, way, pts[:, k]) for k in (0, 1)])
        im = Image.new('L', (self.n, self.n))
        dr = ImageDraw.Draw(im)
        q = np.array(self.px(pts))
        for i, p in enumerate(q):
            w = (width(i / (len(q) - 1)) if callable(width) else width) * self.zoom * self.n / 4
            dr.ellipse([p[0] - w, p[1] - w, p[0] + w, p[1] + w], fill=1)
        return self.region(np.asarray(im, bool), light, deep, time=time, clay=clay, line=line)

    def gold(self, pts):
        self.region(pts, '#ffe08a', '#c98a1e', clay='#fff0b0')

    def bake(self):
        k = SCALE
        n = self.size
        c = self.cover.astype(np.float32)
        a = c.reshape(n, k, n, k).mean((1, 3))
        col = (self.colour * c[..., None]).reshape(n, k, n, k, 3).mean((1, 3))
        h = nd.gaussian_filter(self.height, 1.1)
        gx = np.gradient(h, axis=1) / (2 / self.n) * .05
        gy = np.gradient(h, axis=0) / (2 / self.n) * .05
        gx, gy = [np.clip(g.reshape(n, k, n, k).mean((1, 3)), -1, 1) for g in (gx, gy)]
        # Spread the times past the edge so that filtering does not pull in "never".
        idx = nd.distance_transform_edt(~self.cover, return_distances=False, return_indices=True)
        t = self.time[tuple(idx)].reshape(n, k, n, k).mean((1, 3))
        paint = np.dstack([np.clip(col, 0, 1), a])
        clay = np.dstack([gx * .5 + .5, gy * .5 + .5, np.clip(t, 0, 1)])
        return (paint * 255 + .5).astype(np.uint8), (clay * 255 + .5).astype(np.uint8)


def curve(p, n=24):
    """A smooth closed or open curve through points (Catmull-Rom)."""
    p = np.array(p, float)
    closed = np.allclose(p[0], p[-1])
    if closed:
        q = np.vstack([p[-2], p, p[1]])
    else:
        q = np.vstack([2 * p[0] - p[1], p, 2 * p[-1] - p[-2]])
    out = []
    for i in range(1, len(q) - 2):
        t = np.linspace(0, 1, n, endpoint=False)[:, None]
        a, b, c, d = q[i - 1], q[i], q[i + 1], q[i + 2]
        out.append(.5 * (2 * b + (c - a) * t + (2 * a - 5 * b + 4 * c - d) * t ** 2 + (3 * b - a - 3 * c + d) * t ** 3))
    out.append(p[-1:])
    return np.vstack(out)


def turn(p, a):
    p = np.array(p, float)
    c, s = np.cos(a), np.sin(a)
    return np.column_stack([p[:, 0] * c - p[:, 1] * s, p[:, 0] * s + p[:, 1] * c])


def petal(r0, r1, width, full=.62, tip='round', bend=0., n=40):
    """An outline pointing along +x. full says how far out it is widest."""
    u = np.linspace(0, 1, n)
    e = np.log(.5) / np.log(full)
    w = np.sin(np.pi * u ** e)
    w = np.maximum(w, 0) ** (.8 if tip == 'round' else .72 if tip in ('notch', 'frill') else 1.0)
    if tip == 'point':
        w = w * (1 - .42 * smooth(full, 1, u))
    if tip == 'spoon':
        w = w * (.32 + .68 * smooth(.25, .7, u))
    x = r0 + (r1 - r0) * u
    if tip == 'notch':
        x = x - 0
    top = np.column_stack([x, w * width / 2])
    bot = np.column_stack([x, -w * width / 2])[::-1]
    out = np.vstack([top, bot])
    if tip == 'notch':
        a = np.abs(out[:, 1]) / (width / 2)
        far = smooth(.72, 1., (out[:, 0] - r0) / (r1 - r0))
        out[:, 0] -= far * (1 - np.clip(a / .5, 0, 1)) ** 1.5 * (r1 - r0) * .20
    if tip == 'frill':
        far = smooth(.55, .9, (out[:, 0] - r0) / (r1 - r0))
        out[:, 0] += far * np.cos(out[:, 1] / width * 2 * np.pi * 3) * (r1 - r0) * .05
    out[:, 1] += bend * ((out[:, 0] - r0) / (r1 - r0)) ** 2 * (r1 - r0)
    return out


def veins(r0, r1, width, count=3, bend=0.):
    out = []
    for i in range(count):
        s = (i - (count - 1) / 2) / max(1, count - 1) * width * .5
        u = np.linspace(.12, .74 - .22 * abs(s) / width * 2, 14)
        x = r0 + (r1 - r0) * u
        y = s * np.sin(np.pi * np.minimum(u * .75 + .08, .5)) + bend * u ** 2 * (r1 - r0)
        out.append(np.column_stack([x, y]))
    return out
