"""Gouache: opaque flat colour laid on with a bristle brush. Edges break up along the stroke, forms are turned with dry strokes."""
import math
import numpy as np
import skia
from scipy.ndimage import gaussian_filter

_n = 1024
_r = np.random.default_rng(5)


def _rank(a):
    o = a.ravel().argsort().argsort().reshape(a.shape)
    return (o * 255.0 / o.size).astype(np.uint8)


def _tile(a):
    return skia.Image.fromarray(np.dstack([a, a, a, np.full_like(a, 255)]).copy(), colorType=skia.kRGBA_8888_ColorType)


STREAK = _tile(_rank(gaussian_filter(_r.normal(size=(_n, _n)), (1.3, 38), mode='wrap') * 1.0
                     + gaussian_filter(_r.normal(size=(_n, _n)), (3.5, 90), mode='wrap') * 2.6
                     + gaussian_filter(_r.normal(size=(_n, _n)), (.7, 3), mode='wrap') * .10))
CLOUD = _tile(_rank(gaussian_filter(_r.normal(size=(_n, _n)), 26, mode='wrap')))
TOOTH = _tile(_rank(gaussian_filter(_r.normal(size=(_n, _n)), 1.0, mode='wrap')))


def rgb(c):
    if isinstance(c, str):
        c = c.lstrip('#')
        return np.array([int(c[i:i + 2], 16) for i in (0, 2, 4)], np.float32) / 255
    return np.asarray(c, np.float32)


def mix(a, b, t): return rgb(a) * (1 - t) + rgb(b) * t
def dark(c, k=.25): return np.clip(rgb(c) * (1 - k) + np.array([.10, .06, .22], np.float32) * k * .55, 0, 1)
def light(c, k=.25): return np.clip(rgb(c) * (1 - k) + np.array([1, .95, .82], np.float32) * k, 0, 1)


def _smooth(a, b, x):
    t = np.clip((x - a) / (b - a), 0, 1)
    return t * t * (3 - 2 * t)


# ---- Shapes ---------------------------------------------------------------------------------------------------------------------
def blob(*p, closed=True):
    """A soft outline through the points."""
    n = len(p)
    s = skia.Path()
    s.moveTo(*p[0])
    for i in range(n if closed else n - 1):
        g = (lambda k: p[k % n]) if closed else (lambda k: p[max(0, min(n - 1, k))])
        a, b, c, d = g(i - 1), g(i), g(i + 1), g(i + 2)
        s.cubicTo(b[0] + (c[0] - a[0]) / 6, b[1] + (c[1] - a[1]) / 6, c[0] - (d[0] - b[0]) / 6, c[1] - (d[1] - b[1]) / 6, *c)
    if closed: s.close()
    return s


def poly(*p):
    s = skia.Path()
    s.moveTo(*p[0])
    for q in p[1:]: s.lineTo(*q)
    s.close()
    return s


def oval(x, y, rx, ry, a=0):
    s = skia.Path()
    s.addOval(skia.Rect(x - rx, y - ry, x + rx, y + ry))
    if a: s.transform(skia.Matrix().setRotate(a, x, y))
    return s


def box(x0, y0, x1, y1, r=0):
    s = skia.Path()
    s.addRoundRect(skia.Rect(x0, y0, x1, y1), r, r)
    return s


def svg(d): return skia.Path(skia.ParsePath.FromSVGString(d)) if hasattr(skia, 'ParsePath') else skia.Path.Make(d)


def stroke(points, w, w2=None, soft=True):
    """A brush line of width w that may thin to w2."""
    if w2 is None: w2 = w
    if soft and len(points) > 2:
        q, n = [], len(points)
        for i in range(n - 1):
            a, b, c, d = points[max(0, i - 1)], points[i], points[i + 1], points[min(n - 1, i + 2)]
            for k in range(8):
                t = k / 8
                q.append(tuple(.5 * (2 * b[j] + (c[j] - a[j]) * t + (2 * a[j] - 5 * b[j] + 4 * c[j] - d[j]) * t * t + (3 * b[j] - a[j] - 3 * c[j] + d[j]) * t ** 3) for j in (0, 1)))
        q.append(points[-1])
    else: q = list(points)
    out = skia.Path()
    n = len(q)
    L, R = [], []
    for i, (x, y) in enumerate(q):
        a, b = q[max(0, i - 1)], q[min(n - 1, i + 1)]
        dx, dy = b[0] - a[0], b[1] - a[1]
        l = math.hypot(dx, dy) or 1
        h = (w + (w2 - w) * i / max(1, n - 1)) / 2
        L.append((x - dy / l * h, y + dx / l * h))
        R.append((x + dy / l * h, y - dx / l * h))
    out = poly(*(L + R[::-1]))
    for (x, y), r in ((q[0], w / 2), (q[-1], w2 / 2)):
        o = skia.Op(out, oval(x, y, r, r), skia.PathOp.kUnion_PathOp)
        if o: out = o
    return out


def join(*p):
    o = p[0]
    for q in p[1:]: o = skia.Op(o, q, skia.PathOp.kUnion_PathOp) or o
    return o


def cut(a, b): return skia.Op(a, b, skia.PathOp.kDifference_PathOp)
def both(a, b): return skia.Op(a, b, skia.PathOp.kIntersect_PathOp)
def moved(p, dx, dy, sx=1, sy=1):
    q = skia.Path(p)
    m = skia.Matrix().setScale(sx, sy)
    m.postTranslate(dx, dy)
    q.transform(m)
    return q


class Sheet:
    """A picture in the making. Shapes are given in units; k is pixels per unit."""
    def __init__(self, w, h, k=1.0, ground=None):
        self.k, self.w, self.h = k, int(round(w * k)), int(round(h * k))
        self.c = np.zeros((self.h, self.w, 3), np.float32)
        self.a = np.zeros((self.h, self.w), np.float32)
        if ground is not None: self.c[:], self.a[:] = rgb(ground), 1
        self.seed = 1
        self.at = [0, 0, 1, 1, 0]

    def put(self, dx=0, dy=0, sx=1, sy=None, rot=0):
        """Everything after this is moved and scaled."""
        self.at = [dx, dy, sx, sx if sy is None else sy, rot]
        return self

    def _dev(self, path):
        q = skia.Path(path)
        dx, dy, sx, sy, r = self.at
        m = skia.Matrix().setScale(sx * self.k, sy * self.k)
        m.postRotate(r)
        m.postTranslate(dx * self.k, dy * self.k)
        q.transform(m)
        return q

    def _mask(self, path, pad):
        q = self._dev(path)
        b = q.getBounds()
        x0, y0 = max(0, int(b.left() - pad)), max(0, int(b.top() - pad))
        x1, y1 = min(self.w, int(b.right() + pad + 1)), min(self.h, int(b.bottom() + pad + 1))
        if x1 <= x0 or y1 <= y0: return None
        w, h = x1 - x0, y1 - y0
        s = skia.Surface.MakeRaster(skia.ImageInfo.Make(w, h, skia.kRGBA_8888_ColorType, skia.kPremul_AlphaType))
        c = s.getCanvas()
        c.translate(-x0, -y0)
        c.drawPath(q, skia.Paint(AntiAlias=True, Color=0xffffffff))
        return (x0, y0, x1, y1), s.toarray()[:, :, 3].astype(np.float32) / 255

    def _noise(self, im, box, ang, size, seed):
        x0, y0, x1, y1 = box
        s = skia.Surface.MakeRaster(skia.ImageInfo.Make(x1 - x0, y1 - y0, skia.kRGBA_8888_ColorType, skia.kPremul_AlphaType))
        m = skia.Matrix().setScale(size, size)
        m.postRotate(ang)
        m.postTranslate((seed * 211) % 977 - x0, (seed * 127) % 911 - y0)
        s.getCanvas().drawPaint(skia.Paint(Shader=im.makeShader(skia.TileMode.kRepeat, skia.TileMode.kRepeat, skia.SamplingOptions(skia.FilterMode.kLinear), m)))
        return s.toarray()[:, :, 0].astype(np.float32) / 255

    def _over(self, b, col, a):
        x0, y0, x1, y1 = b
        C, A = self.c[y0:y1, x0:x1], self.a[y0:y1, x0:x1]
        n = a + A * (1 - a)
        t = np.where(n > 1e-4, a / np.maximum(n, 1e-4), 0)[..., None]
        C += (col - C) * t
        A[:] = n

    def fill(self, path, color, ang=0, rough=1.0, vary=.05, to=None, inside=None, a=1.0, size=1.0):
        """Flat paint. to: a second colour the paint shades into, downwards. inside: a path it may not leave."""
        self.seed += 1
        r = 1.5 * rough * max(self.k, .5)
        got = self._mask(path, r * 3 + 2)
        if got is None: return self
        b, m = got
        st = self._noise(STREAK, b, ang, size * self.k, self.seed)
        cl = self._noise(CLOUD, b, 0, self.k * .7, self.seed + 3)
        if rough > 0:
            al = _smooth(.34, .66, gaussian_filter(m, r) + (st - .5) * .42)
        else: al = m
        if inside is not None: al = al * self._clip(inside, b)
        c = rgb(color)
        if to is not None:
            h = np.linspace(0, 1, b[3] - b[1], dtype=np.float32)[:, None] + (st - .5) * .25 + (cl - .5) * .1
            c = c + (rgb(to) - c) * np.clip(h, 0, 1)[..., None]
        else: c = np.broadcast_to(c, m.shape + (3,))
        c = np.clip(c * (1 + ((st - .5) * 1.5 + (cl - .5) * 1.4)[..., None] * vary), 0, 1)
        self._over(b, c, al * a)
        return self

    def erase(self, path):
        got = self._mask(path, 2)
        if got:
            (x0, y0, x1, y1), m = got
            self.a[y0:y1, x0:x1] *= 1 - m
        return self

    def _clip(self, path, b):
        got = self._mask(path, 1)
        o = np.zeros((b[3] - b[1], b[2] - b[0]), np.float32)
        if got is None: return o
        (x0, y0, x1, y1), m = got
        X0, Y0, X1, Y1 = max(x0, b[0]), max(y0, b[1]), min(x1, b[2]), min(y1, b[3])
        if X1 > X0 and Y1 > Y0: o[Y0 - b[1]:Y1 - b[1], X0 - b[0]:X1 - b[0]] = m[Y0 - y0:Y1 - y0, X0 - x0:X1 - x0]
        return o

    def dry(self, path, color, ang=0, much=.55, soft=10, inside=None, a=.9, size=1.0):
        """Half-dry paint dragged over the form: streaks that thin out towards the edge of the path."""
        self.seed += 1
        s = soft * self.k
        got = self._mask(path, s * 2 + 2)
        if got is None: return self
        b, m = got
        q = max(1, int(s // 4))
        if q > 1:
            small = gaussian_filter(m[::q, ::q], s / q)
            m = np.repeat(np.repeat(small, q, 0), q, 1)[:m.shape[0], :m.shape[1]]
            m = gaussian_filter(m, q * .7)
        else: m = gaussian_filter(m, s)
        st = self._noise(STREAK, b, ang, size * .62 * self.k, self.seed)
        to = self._noise(TOOTH, b, 0, max(.6, self.k * .8), self.seed)
        al = _smooth(0, .24, st * .86 + to * .14 + much * m * 1.25 - 1.0 + (m - 1) * .35) * _smooth(.03, .3, m)
        if inside is not None: al = al * self._clip(inside, b)
        self._over(b, rgb(color), al * a)
        return self

    def line(self, pts, w, color, w2=None, soft=True, rough=.4, a=1.0): return self.fill(stroke(pts, w, w2, soft), color, rough=rough, vary=.03, a=a)

    def image(self):
        """Colours bleed a little past the edge, so that scaling shows no dark rim."""
        from PIL import Image
        c, a = self.c, self.a
        if a.min() < .999:
            w = gaussian_filter(a, 3) + 1e-5
            bl = np.stack([gaussian_filter(c[..., i] * a, 3) / w for i in range(3)], -1)
            t = np.clip(a * 1.02, 0, 1)[..., None]
            c = np.where(a[..., None] > .02, c, np.where(w[..., None] > 1e-3, bl, c.mean((0, 1))))
        return Image.fromarray((np.dstack([np.clip(c, 0, 1), a]) * 255 + .5).astype(np.uint8), 'RGBA')
