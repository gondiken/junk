"""Printing on tin: separate plates for colour, outline and shading, put together slightly out of register, with dots, varnish,
wear and pressed relief. Everything is drawn at twice its final size."""
import numpy as np, skia
from scipy import ndimage as nd

CREAM, RED, BLUE, GREEN, MUSTARD, INK = '#f1e4c3', '#d23f2c', '#2b62a8', '#3d8a50', '#e3ae35', '#2b211e'
SKY, PINK, SAGE, PLUM, BROWN, TEAL = '#a8cfd2', '#e59a8c', '#b4c593', '#7a4a86', '#8a5a3a', '#2f8587'


def rgb(h):
    return tuple(int(h[i:i + 2], 16) for i in (1, 3, 5))


def mix(a, b, t):
    a, b = rgb(a), rgb(b)
    return '#%02x%02x%02x' % tuple(int(a[i] + (b[i] - a[i]) * t) for i in range(3))


def paint(c, a=255, w=0, blur=0, cap=True):
    p = skia.Paint(AntiAlias=True, Color=skia.Color(*rgb(c), a))
    if w:
        p.setStyle(skia.Paint.kStroke_Style)
        p.setStrokeWidth(w)
        if cap:
            p.setStrokeCap(skia.Paint.kRound_Cap)
            p.setStrokeJoin(skia.Paint.kRound_Join)
    if blur:
        p.setMaskFilter(skia.MaskFilter.MakeBlur(skia.kNormal_BlurStyle, blur))
    return p


def path(pts, close=True, curve=False):
    p = skia.Path()
    pts = [tuple(map(float, q)) for q in pts]
    if curve:
        n = len(pts)
        g = (lambda i: pts[i % n]) if close else (lambda i: pts[max(0, min(n - 1, i))])
        p.moveTo(*pts[0])
        for i in range(n if close else n - 1):
            a, b, c, d = g(i - 1), g(i), g(i + 1), g(i + 2)
            p.cubicTo(b[0] + (c[0] - a[0]) / 6, b[1] + (c[1] - a[1]) / 6, c[0] - (d[0] - b[0]) / 6, c[1] - (d[1] - b[1]) / 6, *c)
    else:
        p.moveTo(*pts[0])
        for q in pts[1:]:
            p.lineTo(*q)
    if close:
        p.close()
    return p


def noise(h, w, size, rng):
    """Smooth noise between about -1 and 1 with patches of roughly this many pixels."""
    gh, gw = int(h / size) + 4, int(w / size) + 4
    g = rng.standard_normal((gh, gw)).astype(np.float32)
    y = np.linspace(1, 1 + h / size, h, dtype=np.float32)
    x = np.linspace(1, 1 + w / size, w, dtype=np.float32)
    g = nd.map_coordinates(g, [np.repeat(y[:, None], gw, 1), np.repeat(np.arange(gw, dtype=np.float32)[None], h, 0)], order=1)
    return nd.map_coordinates(g, [np.repeat(np.arange(h, dtype=np.float32)[:, None], w, 1), np.repeat(x[None], h, 0)], order=1)


class Sheet:
    """One printed piece. Draw in final pixels; s is the outline colour."""

    def __init__(self, w, h, ground=CREAM, seed=1, ss=2):
        self.w, self.h, self.ss = w, h, ss
        self.rng = np.random.default_rng(seed)
        self.surf = {}
        for n, c in (('col', None), ('key', None), ('shade', None), ('lift', None), ('tint', None)):
            f = skia.Surface(w * ss, h * ss)
            f.getCanvas().scale(ss, ss)
            self.surf[n] = f
            setattr(self, n, f.getCanvas())
        self.col.clear(skia.Color(*rgb(ground)) if ground else skia.ColorTRANSPARENT)
        self.key.clear(skia.ColorTRANSPARENT)
        self.shade.clear(skia.ColorBLACK)
        self.lift.clear(skia.Color(128, 128, 128))
        self.tint.clear(skia.ColorBLACK)

    def each(self, f):
        for n in self.surf:
            f(getattr(self, n))

    def shape(self, p, fill=None, line=None, lw=2, lift=None, tint=None, soft=0):
        """A filled shape with an outline; tint > 0 takes the train's colour, lift 0..1 presses it in or out."""
        if fill:
            self.col.drawPath(p, paint(fill))
            # What lies on top hides the outlines printed under it.
            self.key.drawPath(p, skia.Paint(AntiAlias=True, BlendMode=skia.BlendMode.kClear))
            self.tint.drawPath(p, paint('#000000' if not tint else '#%02x%02x%02x' % ((int(tint * 255),) * 3)))
        if line:
            self.key.drawPath(p, paint(line, w=lw))
        if lift is not None:
            v = int(lift * 255)
            self.lift.drawPath(p, paint('#%02x%02x%02x' % (v, v, v), blur=soft))

    def dark(self, p, a, blur=0):
        """Shading, later broken into dots."""
        self.shade.drawPath(p, paint('#ffffff', int(a * 255), blur=blur))

    def light(self, p, a=1, blur=0):
        self.shade.drawPath(p, paint('#000000', int(a * 255), blur=blur))

    def stroke(self, p, c, lw=2):
        self.key.drawPath(p, paint(c, w=lw))

    def array(self, n):
        return np.array(self.surf[n].makeImageSnapshot().toarray(colorType=skia.kRGBA_8888_ColorType))

    def finish(self, dots=5.0, slip=1.0, wear=.5, relief=1.0, ink='#3a1f1c', alpha=False):
        s, H, W, rng = self.ss, self.h * self.ss, self.w * self.ss, self.rng
        col, key = self.array('col'), self.array('key')
        a = col[..., 3].copy()
        c = col[..., :3].astype(np.float32)
        yy, xx = np.mgrid[0:H, 0:W].astype(np.float32)
        # Each plate sits a little off, and the paper stretch makes edges less than straight.
        wx, wy = noise(H, W, 46 * s, rng) * .5 * s * slip, noise(H, W, 46 * s, rng) * .5 * s * slip
        dx, dy = rng.uniform(-.9, .9, 2) * s * slip
        c = np.stack([nd.map_coordinates(c[..., i], [yy + wy, xx + wx], order=1, mode='nearest') for i in range(3)], -1)
        k = key.astype(np.float32)
        k = np.stack([nd.map_coordinates(k[..., i], [yy + wy + dy, xx + wx + dx], order=1, mode='nearest') for i in range(4)], -1)
        # Shading as a turned screen of dots in a warm dark ink.
        sh = self.array('shade')[..., 0].astype(np.float32) / 255
        if sh.max() > .02:
            t, p = np.radians(33), dots * s
            u, v = (xx * np.cos(t) + yy * np.sin(t)) / p, (yy * np.cos(t) - xx * np.sin(t)) / p
            scr = .5 + .25 * (np.cos(2 * np.pi * u) + np.cos(2 * np.pi * v))
            d = np.clip((sh - scr) * p * .55 + .5, 0, 1) * (sh > .02) * .55
            c = c * (1 - d[..., None]) + c * np.array(rgb(ink), np.float32) / 255 * d[..., None] * 1.25
        body = nd.gaussian_filter(rng.standard_normal((H, W)).astype(np.float32), .8 * s) * 1.6 * s
        c = c * (1 + .022 * np.clip(body, -2.5, 2.5) + .03 * noise(H, W, 30 * s, rng))[..., None]
        ka = k[..., 3:4] / 255 * np.clip(.94 + .05 * body, .6, 1)[..., None]
        c = c * (1 - ka) + k[..., :3] / np.maximum(k[..., 3:4], 1) * 255 * ka
        # Old varnish.
        v = .5 + .5 * np.clip(noise(H, W, 170 * s, rng), -1, 1)
        c = c * (1 - (1 - np.array([1, .965, .86], np.float32)) * (.45 + .55 * v[..., None]))
        # Bare metal: rubbed high edges, chips and fine scratches.
        L = nd.gaussian_filter(self.array('lift')[..., 0].astype(np.float32) / 255, .8 * s)
        gx, gy = nd.sobel(L, 1), nd.sobel(L, 0)
        edge = np.clip(np.hypot(gx, gy) * 1.5, 0, 1)
        spots = noise(H, W, 3.2 * s, rng) + .7 * noise(H, W, 11 * s, rng) + .8 * noise(H, W, 90 * s, rng)
        m = np.clip((spots + edge * 1.5 * wear - (3.75 - wear * .9)) * 2.2, 0, 1) * (wear > 0)
        scr = skia.Surface(W, H)
        sc = scr.getCanvas()
        sc.clear(skia.ColorBLACK)
        for _ in range(int(W * H / (s * s) / 26000 * wear * 2)):
            x, y, t, n = rng.uniform(0, W), rng.uniform(0, H), rng.uniform(0, np.pi), rng.uniform(8, 60) * s
            b = rng.uniform(-.2, .2) * n
            sc.drawPath(path([(x, y), (x + np.cos(t) * n / 2 + b, y + np.sin(t) * n / 2 - b), (x + np.cos(t) * n, y + np.sin(t) * n)], False, True),
                        paint('#ffffff', int(rng.uniform(40, 170)), w=rng.uniform(.4, 1.1) * s))
        m = np.maximum(m, np.array(scr.makeImageSnapshot().toarray())[..., 0] / 255 * .8)
        c = c * (1 - m[..., None]) + np.array([176, 170, 160], np.float32) * m[..., None]
        tint = self.array('tint')[..., 0].astype(np.float32)
        tint = nd.map_coordinates(tint, [yy + wy, xx + wx], order=1, mode='nearest') * (1 - m) * (1 - ka[..., 0])

        def down(z):
            return z.reshape(self.h, s, self.w, s, -1).mean((1, 3))
        dent = L + .012 * noise(H, W, 60 * s, rng)
        n = down(dent)[..., 0]
        nx, ny = -nd.sobel(n, 1) * 2.2 * relief, -nd.sobel(n, 0) * 2.2 * relief
        q = 1 / np.sqrt(1 + nx * nx + ny * ny)
        return {'col': np.clip(down(c), 0, 255).astype(np.uint8), 'tint': np.clip(down(tint)[..., 0], 0, 255).astype(np.uint8),
                'metal': np.clip(down(m)[..., 0] * 255, 0, 255).astype(np.uint8), 'nx': np.clip(nx * q * 127 + 128, 0, 255).astype(np.uint8),
                'ny': np.clip(ny * q * 127 + 128, 0, 255).astype(np.uint8), 'lift': np.clip(n * 255, 0, 255).astype(np.uint8),
                'alpha': down(a.astype(np.float32))[..., 0].astype(np.uint8)}
