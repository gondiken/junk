"""Everything in the game is laid from cords. A drawing is a list of strokes; a shape is wound with one unbroken cord, from its edge to its middle.
Needs shapely (only for making the assets)."""
import math, struct
import numpy as np
from shapely.geometry import Polygon, LineString, Point
from shapely import affinity
from shapely.ops import unary_union

# Colour codes for whoever owns the thing: main cord, second ply, and the colour of tips, horns and shields.
A, B, TIP, PALE = 'A', 'B', 'TIP', 'PALE'
IV, INK, WOOD, BARK, STEEL, GOLD, RED = 0xFFF6DC, 0x241A2C, 0x8A5A34, 0x5E3A22, 0xB9C2CE, 0xF0B020, 0xD93A2A
ALL = {}


def poly(pts): return Polygon(pts).buffer(0)
def el(cx, cy, rx, ry=None): return affinity.scale(Point(cx, cy).buffer(1, 24), rx, ry or rx)
def fat(pts, r): return LineString(pts).buffer(r)


def curve(pts, n=8):
    """A smooth line through the points."""
    P = [pts[0]] + list(pts) + [pts[-1]]
    o = []
    for i in range(1, len(P) - 2):
        a, b, c, d = [np.array(p, float) for p in P[i - 1:i + 3]]
        for k in range(n):
            t = k / n
            o.append(tuple(.5 * ((2 * b) + (c - a) * t + (2 * a - 5 * b + 4 * c - d) * t * t + (3 * b - a - 3 * c + d) * t ** 3)))
    return o + [tuple(pts[-1])]


def _ring(g, d):
    q = g.buffer(-d)
    ps = [q] if q.geom_type == 'Polygon' else list(q.geoms)
    ps = [p for p in ps if not p.is_empty]
    if not ps: return None
    r = max(ps, key=lambda p: p.area).exterior
    return r if r.length > 1 else None


def wind(g, w, start, rows=99, back=False):
    """One cord round and round, from the edge near start to the middle."""
    o, d = [], w * .5
    r = _ring(g, d)
    if r is None: return [start, (start[0] + .1, start[1])]
    off, i = r.project(Point(start)), 0
    while r is not None and i < rows:
        nx, L = _ring(g, d + w), r.length
        n = max(8, int(L / 2.4))
        for k in range(n):
            t = k / n
            p = r.interpolate((off + (-1 if back else 1) * t * L) % L)
            if nx is not None:
                q = nx.interpolate(nx.project(p))
                o.append((p.x + (q.x - p.x) * t, p.y + (q.y - p.y) * t))
            else:
                if t > .8 and L > w * 2: break
                o.append((p.x, p.y))
        if nx is None: break
        off, r = nx.project(Point(o[-1])), nx
        d += w
        i += 1
    return o


def even(pts, s=2.6):
    a = np.array(pts, float)
    d = np.hypot(*np.diff(a, axis=0).T)
    a = a[np.r_[True, d > 1e-6]]
    if len(a) < 2: return [tuple(a[0]), (a[0][0] + .1, a[0][1])]
    d = np.hypot(*np.diff(a, axis=0).T)
    c = np.r_[0, np.cumsum(d)]
    n = max(2, int(c[-1] / s) + 1)
    t = np.linspace(0, c[-1], n)
    a = np.c_[np.interp(t, c, a[:, 0]), np.interp(t, c, a[:, 1])]
    b = a.copy()
    b[1:-1] = (a[:-2] + 2 * a[1:-1] + a[2:]) / 4
    # Straight stretches need few points.
    keep, last = [0], b[1] - b[0]
    for i in range(1, len(b) - 1):
        u, v = b[i] - b[keep[-1]], b[i + 1] - b[i]
        turn = abs(math.atan2(u[0] * v[1] - u[1] * v[0], u @ v))
        if turn > .10 or np.hypot(*u) > 14: keep.append(i)
    keep.append(len(b) - 1)
    return [tuple(b[i]) for i in keep]


class Draw:
    """w is the thickness of the cord used where none is given."""
    def __init__(s, name, w=7.2):
        s.k, s.w = [], w
        if name: ALL[name] = s

    def line(s, pts, c, c2=None, w=None):
        """A cord laid along points, round at the bends."""
        s.k.append((even(curve(pts) if len(pts) > 2 else pts), w or s.w, c, c if c2 is None else c2))
        return s

    def bent(s, pts, c, c2=None, w=None):
        """A cord with sharp bends."""
        q = []
        for a, b in zip(pts, pts[1:]):
            n = max(1, int(math.dist(a, b) / 3))
            q += [(a[0] + (b[0] - a[0]) * i / n, a[1] + (b[1] - a[1]) * i / n) for i in range(n)]
        s.k.append((even(q + [pts[-1]]), w or s.w, c, c if c2 is None else c2))
        return s

    def fill(s, g, start, c, c2=None, w=None, rows=99, back=False, lead=()):
        """A shape wound with one cord; lead: where the cord comes from."""
        w = w or s.w
        g = max(g.geoms, key=lambda p: p.area) if g.geom_type == 'MultiPolygon' else g
        p = wind(g, w, start, rows, back)
        s.k.append((even((curve(list(lead) + [p[0]])[:-1] if lead else []) + p), w, c, c if c2 is None else c2))
        return s

    def stripes(s, g, start, cols, w=None):
        """A shape wound with a cord that changes colour from row to row."""
        w = w or s.w
        for i, c in enumerate(cols):
            q = g.buffer(-w * i)
            if q.is_empty: break
            if q.geom_type != 'Polygon': q = max(q.geoms, key=lambda p: p.area)
            last = i == len(cols) - 1
            s.k.append((even(wind(q, w, start, 99 if last else 1)), w, c, c))
        return s

    def bead(s, x, y, r, c=INK): s.k.append(([(x, y)], r * 2, c, c)); return s

    def add(s, o, dx=0, dy=0, k=1, flip=False):
        o = ALL[o] if isinstance(o, str) else o
        for p, w, a, b in o.k: s.k.append(([(dx + (100 - x if flip else x) * k, dy + y * k) for x, y in p], w * k, a, b))
        return s

    def dyed(s, m):
        """The same drawing in other colours."""
        s.k = [(p, w, m.get(a, a), m.get(b, b)) for p, w, a, b in s.k]
        return s


def save(path):
    def col(c): return {A: b'\1\0\0\0', B: b'\2\0\0\0', TIP: b'\3\0\0\0', PALE: b'\4\0\0\0'}.get(c) or bytes([0, c >> 16 & 255, c >> 8 & 255, c & 255])
    o = struct.pack('>H', len(ALL))
    for n, d in sorted(ALL.items()):
        o += bytes([len(n)]) + n.encode() + struct.pack('>H', len(d.k))
        for p, w, a, b in d.k:
            o += struct.pack('>HH', len(p), round(w * 32)) + col(a) + col(b)
            for x, y in p: o += struct.pack('>hh', round(x * 32), round(y * 32))
    open(path, 'wb').write(o)
    return len(o)


# ---- Looking at drawings while making them (skia) ------------------------------------------------------------------------------------------------

TEAMS = [(0xE23A1A, 0xFF7A4A, 0xFFF0DC, 0xF6B49A), (0xB86A00, 0xF5B21E, 0x5A2E0E, 0xF6DA94), (0xFFFBF0, 0xD9CDB8, 0x2A2436, 0xF2EADA), (0x00706A, 0x18B39C, 0xF2C230, 0xA6DCCB), (0x34365E, 0x6A72AC, 0xC4CEF4, 0xB4B8D8), (0x9E1270, 0xE04AAA, 0x18A9A0, 0xEDB4D6)]


def show(names, path, size=150, across=8, ground=None):
    import skia
    G = [0xE39A7C, 0xE9C877, 0xD8CFBE, 0x8CC7B2, 0xA3A2C4, 0xD997BD]
    rows = (len(names) + across - 1) // across
    su = skia.Surface(across * size, rows * (size + 14))
    cv = su.getCanvas()
    cv.clear(skia.Color(163, 190, 134))
    rgb = lambda c, a=255: skia.Color(c >> 16 & 255, c >> 8 & 255, c & 255, a)
    mix = lambda a, b, k: sum(int((a >> s & 255) * (1 - k) + (b >> s & 255) * k) << s for s in (16, 8, 0))

    def pen(c, w, a=255, blur=0, butt=False):
        p = skia.Paint(AntiAlias=True, Style=skia.Paint.kStroke_Style, StrokeWidth=w, Color=rgb(c, a), StrokeCap=skia.Paint.kButt_Cap if butt else skia.Paint.kRound_Cap, StrokeJoin=skia.Paint.kRound_Join)
        if blur: p.setMaskFilter(skia.MaskFilter.MakeBlur(skia.kNormal_BlurStyle, blur))
        return p

    def path_(p):
        q = skia.Path()
        q.moveTo(*p[0])
        for a, b in zip(p[1:-1], p[2:]): q.quadTo(a[0], a[1], (a[0] + b[0]) / 2, (a[1] + b[1]) / 2)
        q.lineTo(*p[-1])
        return q
    D = 0x1A1026
    for i, n in enumerate(names):
        team = TEAMS[i % 6]
        real = lambda c: team[{A: 0, B: 1, TIP: 2, PALE: 3}[c]] if isinstance(c, str) else c
        cv.save()
        cv.translate(i % across * size + size * .14, i // across * (size + 14) + size * .16)
        cv.scale(size * .0072, size * .0072)
        cv.drawRect(skia.Rect.MakeXYWH(-10, -10, 120, 120), skia.Paint(Color=rgb(G[i % 6] if ground is None else ground)))
        for p, w, a, b in ALL[n].k:
            cv.save(); cv.translate(3, 4.5); cv.drawPath(path_(p), pen(D, w, 120, 2)); cv.restore()
        for p, w, a, b in ALL[n].k:
            a, b = real(a), real(b)
            if len(p) == 1:
                for r, c in ((w * .5, mix(a, D, .5)), (w * .42, a)): cv.drawCircle(p[0][0], p[0][1], r, skia.Paint(AntiAlias=True, Color=rgb(c)))
                cv.drawCircle(p[0][0] - w * .14, p[0][1] - w * .16, w * .11, skia.Paint(AntiAlias=True, Color=rgb(0xFFFFFF, 230)))
                continue
            q = path_(p)
            cv.drawPath(q, pen(mix(a, D, .55), w * 1.02)); cv.drawPath(q, pen(mix(a, D, .08), w * .86))
            m = skia.PathMeasure(q, False)
            L, t, s, d = m.getLength(), skia.Path(), w * (1.25 if a != b else .75), 0
            while d < L:
                pos, tan = m.getPosTan(d)
                x, y, tx, ty = pos.x(), pos.y(), tan.x(), tan.y()
                t.moveTo(x + ty * w * .36 - tx * w * .3, y - tx * w * .36 - ty * w * .3); t.quadTo(x, y, x - ty * w * .36 + tx * w * .3, y + tx * w * .36 + ty * w * .3)
                d += s
            cv.drawPath(t, pen(b, w * .46, 255, 0, True) if a != b else pen(mix(a, D, .35), w * .10, 150, 0, True))
            cv.save(); cv.translate(-w * .14, -w * .17); cv.drawPath(q, pen(0xFFFFFF, w * .26, 50)); cv.restore()
            cv.save(); cv.translate(w * .2, w * .24); cv.drawPath(q, pen(D, w * .3, 46)); cv.restore()
        cv.restore()
        cv.drawString(n, i % across * size + 4, i // across * (size + 14) + size + 10, skia.Font(None, 11), skia.Paint(Color=rgb(0x10201A)))
    su.makeImageSnapshot().save(path, skia.kPNG)
