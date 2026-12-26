"""Folk-style figures for the sand pictures: flat shapes in a few sands, drawn round (0, 0), about 100 across, standing on y = 0."""
import math
import skia


def col(h):
    return skia.Color(int(h[1:3], 16), int(h[3:5], 16), int(h[5:7], 16))


class Pen:
    def __init__(self, c):
        self.c = c

    def paint(self, h, w=0):
        p = skia.Paint(Color=col(h), AntiAlias=False)
        if w:
            p.setStyle(skia.Paint.kStroke_Style)
            p.setStrokeWidth(w)
            p.setStrokeCap(skia.Paint.kRound_Cap)
            p.setStrokeJoin(skia.Paint.kRound_Join)
        return p

    def path(self, d, h, w=0):
        self.c.drawPath(skia.Path(skia.ParsePath.FromSVGString(d)) if hasattr(skia, 'ParsePath') else svg(d), self.paint(h, w))

    def oval(self, x, y, rx, ry, h, w=0):
        self.c.drawOval(skia.Rect.MakeLTRB(x - rx, y - ry, x + rx, y + ry), self.paint(h, w))

    def poly(self, pts, h, w=0, close=True):
        p = skia.Path()
        p.moveTo(*pts[0])
        for q in pts[1:]:
            p.lineTo(*q)
        if close:
            p.close()
        self.c.drawPath(p, self.paint(h, w))

    def line(self, pts, h, w):
        self.poly(pts, h, w, False)

    def at(self, x, y, s=1, turn=0, flip=False):
        pen = self

        class Ctx:
            def __enter__(self):
                pen.c.save()
                pen.c.translate(x, y)
                pen.c.rotate(turn)
                pen.c.scale(-s if flip else s, s)
                return pen

            def __exit__(self, *a):
                pen.c.restore()
        return Ctx()


def svg(d):
    """The few path letters used here: M L C Q Z, absolute."""
    p = skia.Path()
    t = d.replace(',', ' ').split()
    i, cmd = 0, None
    while i < len(t):
        if t[i].isalpha():
            cmd = t[i]
            i += 1
            if cmd == 'Z':
                p.close()
                continue
        n = {'M': 2, 'L': 2, 'Q': 4, 'C': 6}[cmd]
        v = [float(a) for a in t[i:i + n]]
        i += n
        {'M': p.moveTo, 'L': p.lineTo, 'Q': p.quadTo, 'C': p.cubicTo}[cmd](*v)
        if cmd == 'M':
            cmd = 'L'
    return p


def camel(p, a, b, c):
    for x, f in ((-27, 0), (-17, 1), (19, 0), (29, 1)):
        p.path('M %f -42 L %f -42 L %f -20 L %f 0 L %f 0 L %f -20 Z' % (x - 6, x + 6, x + 2.5, x + 4 + f, x - 3 + f, x - 2.5), b if f else a)
    p.path('M -42 -44 C -46 -64 -34 -66 -26 -70 C -20 -88 -10 -88 -5 -70 C 0 -66 4 -68 8 -72 C 14 -90 24 -88 29 -66 C 36 -58 42 -52 46 -60 C 50 -70 50 -84 54 -92 C 58 -99 66 -99 72 -94 L 82 -89 C 84 -85 80 -82 75 -82 L 66 -82 C 62 -70 62 -52 52 -40 C 42 -30 -36 -28 -42 -44 Z', a)
    p.path('M -30 -66 L -6 -66 L 4 -66 L 26 -66 L 30 -40 L -28 -40 Z', c)
    for k in range(5):
        x = -23 + k * 12
        p.poly([(x, -60), (x + 5, -53), (x, -46), (x - 5, -53)], b)
    p.line([(-30, -38), (31, -38)], b, 3)
    for k in range(7):
        p.line([(-28 + k * 9.5, -38), (-28 + k * 9.5, -31)], c, 2.5)
    p.path('M -42 -54 C -52 -50 -50 -36 -47 -30', a, 3)
    p.path('M 55 -93 L 53 -101 L 60 -97 Z', a)
    p.oval(65, -91, 1.7, 1.7, b)


def palm(p, trunk, a, b, h=110):
    p.path('M -5 0 C -2 %f 4 %f 8 %f L 14 %f C 11 %f 7 %f 7 0 Z' % (-h * .3, -h * .7, -h, -h, -h * .7, -h * .3), trunk)
    for k in range(7):
        t = -180 + 30 * k
        x, y = math.cos(math.radians(t)), math.sin(math.radians(t))
        ex, ey = 11 + 52 * x, -h + 34 * y + 22
        p.path('M 11 %f Q %f %f %f %f Q %f %f 11 %f Z' % (-h - 3, 11 + 34 * x, -h + 34 * y - 14, ex, ey, 11 + 26 * x, -h + 24 * y + 4, -h + 5), a if k % 2 else b)
    p.oval(6, -h + 7, 4, 4, trunk)
    p.oval(16, -h + 8, 4, 4, trunk)


def sun(p, a, b, r=40, rays=16):
    for k in range(rays):
        t = 2 * math.pi * k / rays
        q = t + math.pi / rays
        w = math.pi / rays * .8
        p.poly([(r * 1.18 * math.cos(t - w), r * 1.18 * math.sin(t - w)), (r * (1.62 if k % 2 else 1.9) * math.cos(t), r * (1.62 if k % 2 else 1.9) * math.sin(t)), (r * 1.18 * math.cos(t + w), r * 1.18 * math.sin(t + w))], b)
    p.oval(0, 0, r, r, a)
    p.oval(0, 0, r * .74, r * .74, b, r * .1)


def moon(p, a, r=40):
    q = skia.Path().addCircle(0, 0, r)
    q = skia.Op(q, skia.Path().addCircle(r * .45, -r * .2, r * .86), skia.PathOp.kDifference_PathOp)
    p.c.drawPath(q, p.paint(a))


def star(p, a, r=10, n=4, inner=.36):
    p.poly([((r if k % 2 == 0 else r * inner) * math.sin(math.pi * k / n), -(r if k % 2 == 0 else r * inner) * math.cos(math.pi * k / n)) for k in range(2 * n)], a)


def boat(p, hull, a, b, c):
    p.path('M -52 -16 Q -40 8 -20 8 L 28 8 Q 46 6 58 -20 Q 20 -12 -52 -16 Z', hull)
    p.line([(-48, -11), (52, -13)], c, 3)
    p.line([(-4, -14), (4, -112)], hull, 4)
    p.path('M 6 -110 Q 58 -62 44 -22 L 4 -22 Z', a)
    p.path('M 0 -100 Q -44 -58 -42 -22 L -2 -22 Z', b)
    p.path('M 6 -78 Q 34 -72 42 -66 L 46 -52 Q 28 -60 5 -62 Z', c)
    p.path('M 5 -112 L 24 -107 L 5 -101 Z', c)


def fish(p, a, b, c):
    p.path('M 34 0 L 62 -24 Q 54 0 62 24 Z', b)
    p.path('M -50 0 Q -14 -40 38 0 Q -14 40 -50 0 Z', a)
    p.path('M -14 -21 Q 4 -42 20 -14 Z', b)
    p.path('M -8 20 Q 6 34 14 14 Z', b)
    for x in (-16, 0, 16):
        p.path('M %f %f Q %f 0 %f %f' % (x, -15 + abs(x) * .2, x + 9, x, 15 - abs(x) * .2), c, 4)
    p.oval(-32, -5, 5, 5, c)
    p.oval(-33, -5, 2.4, 2.4, b)


def bird(p, a, b, c):
    """Flying, wings up."""
    p.path('M -56 4 Q -24 -4 -6 6 Q 18 14 40 4 L 62 14 Q 34 26 8 24 Q -20 22 -38 10 Z', a)
    p.path('M -14 8 Q -12 -40 14 -66 Q 26 -30 18 14 Z', b)
    p.path('M -6 8 Q -2 -26 12 -46 Q 18 -22 12 12 Z', c)
    p.path('M 4 10 Q 22 -30 52 -42 Q 46 -8 24 14 Z', a)
    p.path('M -54 3 L -68 9 L -50 10 Z', c)
    p.oval(-46, 4, 2, 2, c)


def pine(p, a, b, trunk, h=100):
    p.poly([(-4, 0), (4, 0), (4, -20), (-4, -20)], trunk)
    for k in range(4):
        y, w = -14 - k * h * .2, 34 - k * 7
        p.poly([(-w, y), (0, y - h * .36), (w, y)], a if k % 2 else b)


def house(p, wall, roof, door, k=1):
    p.poly([(-26, 0), (26, 0), (26, -42), (-26, -42)], wall)
    p.poly([(-33, -42), (0, -74), (33, -42)], roof)
    p.poly([(-7, 0), (7, 0), (7, -20), (-7, -20)], door)
    p.oval(0, -20, 7, 7, door)
    for x in (-17, 17):
        p.poly([(x - 5, -30), (x + 5, -30), (x + 5, -20), (x - 5, -20)], door)


def tower(p, wall, roof, dark, h=120):
    p.poly([(-16, 0), (16, 0), (13, -h), (-13, -h)], wall)
    p.poly([(-19, -h), (19, -h), (19, -h - 10), (-19, -h - 10)], roof)
    p.path('M -14 %f Q -16 %f 0 %f Q 16 %f 14 %f Z' % (-h - 10, -h - 30, -h - 48, -h - 30, -h - 10), roof)
    p.line([(0, -h - 46), (0, -h - 58)], dark, 3)
    for y in range(24, int(h) - 8, 26):
        p.path('M -5 %f L -5 %f Q 0 %f 5 %f L 5 %f Z' % (-y, -y - 10, -y - 18, -y - 10, -y), dark)


def flower(p, a, b, stem, leaf, h=110, n=9):
    p.path('M 0 0 Q 8 %f 0 %f' % (-h * .5, -h), stem, 6)
    for s, y in ((-1, -.25), (1, -.4), (-1, -.55)):
        p.path('M 2 %f Q %f %f %f %f Q %f %f 2 %f Z' % (y * h, s * 18, y * h - 24, s * 42, y * h - 16, s * 26, y * h + 6, y * h), leaf)
    for k in range(n):
        with p.at(0, -h, 1, 360 * k / n):
            p.path('M 0 -8 Q -15 -26 0 -44 Q 15 -26 0 -8 Z', a if k % 2 or n % 2 else b)
            p.path('M 0 -10 L 0 -28', b, 3)
    p.oval(0, -h, 13, 13, b)
    p.oval(0, -h, 7, 7, stem)


def tulip(p, a, b, stem, h=90):
    p.path('M 0 0 Q -5 %f 0 %f' % (-h * .5, -h), stem, 5)
    p.path('M 0 -4 Q -34 -26 -28 -66 Q -6 -44 0 -4 Z', stem)
    p.path('M 0 -4 Q 32 -20 32 -52 Q 8 -38 0 -4 Z', stem)
    p.path('M -22 %f Q -26 %f -20 %f L -9 %f L 0 %f L 9 %f L 20 %f Q 26 %f 22 %f Q 12 %f 0 %f Q -12 %f -22 %f Z' % (-h - 8, -h - 28, -h - 44, -h - 26, -h - 46, -h - 26, -h - 44, -h - 28, -h - 8, -h + 8, -h + 8, -h + 8, -h - 8), a)
    p.path('M -8 %f Q 0 %f 8 %f Q 0 %f -8 %f Z' % (-h - 6, -h - 30, -h - 6, -h + 4, -h - 6), b)


def cactus(p, a, b, c, h=100):
    p.line([(0, -4), (0, -h)], a, 22)
    p.line([(0, -h * .4), (-28, -h * .4), (-28, -h * .7)], a, 14)
    p.line([(0, -h * .52), (28, -h * .52), (28, -h * .86)], a, 14)
    for x, y0, y1 in ((0, 8, h), (-28, h * .42, h * .7), (28, h * .54, h * .86)):
        p.line([(x, -y0), (x, -y1)], b, 3)
    for x, y in ((0, h + 11), (-28, h * .7 + 8), (28, h * .86 + 8)):
        star(shift(p, x, -y), c, 9, 5, .5)
        p.c.restore()


def shift(p, x, y):
    p.c.save()
    p.c.translate(x, y)
    return p


def fox(p, a, b, c):
    p.path('M -30 0 Q -36 -44 -8 -58 L -2 -60 Q 22 -50 24 0 Z', a)
    p.path('M 24 0 Q 66 4 68 -34 Q 68 -56 56 -66 Q 60 -34 40 -26 Q 26 -20 24 0 Z', a)
    p.path('M 56 -66 Q 74 -50 67 -28 Q 60 -34 55 -43 Q 58 -54 56 -66 Z', b)
    p.path('M -20 0 Q -26 -30 -8 -50 Q 6 -30 4 0 Z', b)
    p.path('M -40 -82 L -44 -118 L -20 -98 L 4 -98 L 26 -118 L 24 -82 Q 10 -60 -8 -52 Q -28 -60 -40 -82 Z', a)
    p.path('M -38 -86 L -40 -108 L -26 -96 Z', c)
    p.path('M 20 -86 L 22 -108 L 8 -96 Z', c)
    p.path('M -36 -78 Q -20 -76 -8 -60 Q 4 -76 20 -78 Q 8 -60 -8 -52 Q -26 -60 -36 -78 Z', b)
    p.oval(-20, -83, 3.4, 3.4, c)
    p.oval(5, -83, 3.4, 3.4, c)
    p.oval(-8, -57, 4.4, 3.4, c)


def owl(p, a, b, c):
    p.path('M -34 -20 Q -40 -86 -30 -104 L -16 -92 Q 0 -98 16 -92 L 30 -104 Q 40 -86 34 -20 Q 20 2 0 2 Q -20 2 -34 -20 Z', a)
    p.path('M -20 -16 Q -26 -56 0 -58 Q 26 -56 20 -16 Q 10 -4 0 -4 Q -10 -4 -20 -16 Z', b)
    for y in range(3):
        for x in range(-1, 2):
            p.path('M %f %f L %f %f L %f %f' % (x * 11 - 5, -46 + y * 13, x * 11, -40 + y * 13, x * 11 + 5, -46 + y * 13), a, 3)
    for x in (-13, 13):
        p.oval(x, -74, 13, 13, b)
        p.oval(x, -74, 6, 6, c)
    p.poly([(-5, -68), (5, -68), (0, -56)], c)
    p.line([(-12, 2), (-12, 7)], c, 5)
    p.line([(12, 2), (12, 7)], c, 5)


def whale(p, a, b, c):
    p.path('M -66 -28 Q -66 -66 -16 -66 Q 34 -66 50 -30 Q 58 -40 56 -58 Q 38 -62 36 -80 Q 56 -84 64 -70 Q 72 -86 92 -84 Q 90 -64 72 -58 Q 76 -20 48 -4 Q 20 6 -30 2 Q -64 0 -66 -28 Z', a)
    p.path('M -66 -24 Q -20 -12 28 -10 Q 10 4 -30 2 Q -62 0 -66 -24 Z', b)
    for k in range(5):
        p.line([(-52 + k * 14, -17 + k * 2), (-48 + k * 13, -3)], a, 2.4)
    p.oval(-40, -34, 4, 4, c)
    p.path('M -4 -22 Q 6 4 24 6 Q 22 -14 14 -20 Z', c)
    p.path('M -18 -68 Q -18 -92 -36 -92 M -18 -68 Q -18 -96 0 -94', c, 4)


def turtle(p, a, b, c):
    p.path('M -44 -14 Q -72 -10 -74 -28 Q -70 -42 -52 -34 Z', b)
    for x in (-28, 26):
        p.path('M %f -14 L %f 0 L %f 0 L %f -14 Z' % (x - 9, x - 11, x + 6, x + 9), b)
    p.path('M 44 -12 L 58 -6 L 46 -18 Z', b)
    p.path('M -50 -12 Q -44 -60 0 -62 Q 44 -60 50 -12 Z', a)
    p.poly([(-15, -50), (15, -50), (22, -32), (12, -16), (-12, -16), (-22, -32)], c)
    p.poly([(-7, -44), (7, -44), (12, -33), (6, -22), (-6, -22), (-12, -33)], a)
    p.line([(-22, -32), (-44, -28)], c, 4)
    p.line([(22, -32), (44, -28)], c, 4)
    p.line([(-52, -12), (52, -12)], c, 5)
    p.oval(-64, -30, 2.4, 2.4, c)


def elephant(p, a, b, c):
    for x in (-32, -14, 16, 32):
        p.poly([(x - 8, -34), (x + 8, -34), (x + 7, 0), (x - 7, 0)], a if x in (-32, 32) else b)
    p.path('M -46 -34 Q -50 -88 0 -88 Q 26 -88 34 -80 Q 40 -100 62 -94 Q 86 -86 82 -54 Q 80 -24 84 -10 L 74 -8 Q 68 -30 68 -46 Q 56 -38 44 -30 Q 0 -22 -46 -34 Z', a)
    p.path('M 34 -84 Q 22 -60 38 -46 Q 54 -46 54 -70 Q 50 -88 34 -84 Z', b)
    p.poly([(-28, -90), (10, -90), (14, -52), (-32, -52)], c)
    for k in range(3):
        x = -22 + k * 13
        p.poly([(x, -78), (x + 6, -70), (x, -62), (x - 6, -70)], a)
    p.oval(65, -74, 2.6, 2.6, c)
    p.path('M 66 -48 Q 76 -42 88 -50', c, 4)
    p.path('M -46 -60 Q -56 -50 -52 -36', a, 4)


def butterfly(p, a, b, c):
    for s in (-1, 1):
        with p.at(0, 0, 1, 0, s < 0):
            p.path('M 3 -4 Q 14 -56 52 -50 Q 66 -28 40 -4 Q 20 4 3 -4 Z', a)
            p.path('M 3 2 Q 34 0 42 20 Q 40 46 20 42 Q 6 30 3 2 Z', b)
            p.oval(38, -32, 9, 9, c)
            p.oval(26, 22, 6, 6, a)
            p.path('M 2 -20 Q 8 -40 18 -44', c, 2.6)
    p.path('M 0 -22 Q 7 0 0 34 Q -7 0 0 -22 Z', c)


def volcano(p, a, b, c, d):
    p.path('M -90 0 Q -40 -30 -24 -100 L 24 -100 Q 40 -30 90 0 Z', a)
    p.path('M -24 -100 L 24 -100 Q 28 -86 32 -74 L 20 -84 L 14 -52 L 4 -80 L -6 -40 L -14 -82 L -26 -66 Q -26 -88 -24 -100 Z', b)
    for x, h in ((-22, 150), (-8, 178), (8, 168), (24, 146)):
        p.path('M %f -100 Q %f %f %f %f' % (x * .5, x * .8, -h, x * 2.6, -h + 14), c, 6)
    for x, y in ((-64, 138), (-34, 172), (36, 170), (70, 132), (0, 190)):
        p.oval(x, -y, 5, 5, b)


def balloon(p, a, b, c):
    p.path('M 0 -20 Q -52 -60 -46 -98 Q -38 -138 0 -138 Q 38 -138 46 -98 Q 52 -60 0 -20 Z', a)
    p.path('M 0 -20 Q -26 -60 -22 -98 Q -16 -138 0 -138 Q 16 -138 22 -98 Q 26 -60 0 -20 Z', b)
    p.path('M 0 -20 Q -8 -60 -7 -98 Q -5 -138 0 -138 Q 5 -138 7 -98 Q 8 -60 0 -20 Z', a)
    p.line([(-45, -96), (45, -96)], c, 7)
    p.line([(-8, -26), (-8, -10)], c, 2.5)
    p.line([(8, -26), (8, -10)], c, 2.5)
    p.poly([(-11, -12), (11, -12), (8, 4), (-8, 4)], c)


def planet(p, a, b, c, r=40):
    p.oval(0, 0, r, r, a)
    p.c.save()
    p.c.clipPath(skia.Path().addCircle(0, 0, r))
    for k in range(-2, 3):
        p.path('M %f %f Q 0 %f %f %f' % (-r * 1.2, k * r * .42, k * r * .42 + r * .24, r * 1.2, k * r * .42 - 4), b, r * .16)
    p.c.restore()
    p.c.save()
    p.c.rotate(-18)
    q = skia.Path().addOval(skia.Rect.MakeLTRB(-r * 1.8, -r * .42, r * 1.8, r * .42))
    q = skia.Op(q, skia.Path().addOval(skia.Rect.MakeLTRB(-r * 1.42, -r * .22, r * 1.42, r * .22)), skia.PathOp.kDifference_PathOp)
    q = skia.Op(q, skia.Op(skia.Path().addCircle(0, 0, r), skia.Path().addRect(-r * 2, -r * 2, r * 2, 0), skia.PathOp.kIntersect_PathOp), skia.PathOp.kDifference_PathOp)
    p.c.drawPath(q, p.paint(c))
    p.c.restore()


def comet(p, a, b):
    for k, w in ((0, 9), (1, 6), (-1, 6)):
        p.path('M 0 0 Q 50 %f 110 %f' % (-10 + k * 9, -50 + k * 22), b, w)
    star(p, a, 24, 5, .45)


def rocket(p, a, b, c):
    p.path('M -14 0 L -30 14 L -26 -26 L -14 -40 Z', b)
    p.path('M 14 0 L 30 14 L 26 -26 L 14 -40 Z', b)
    p.path('M -18 0 Q -24 -60 0 -110 Q 24 -60 18 0 Z', a)
    p.path('M -9 -82 Q -6 -98 0 -110 Q 6 -98 9 -82 Z', b)
    p.oval(0, -56, 9, 9, b)
    p.oval(0, -56, 5, 5, c)
    p.path('M -13 4 Q -10 36 0 54 Q 10 36 13 4 Z', c)
    p.path('M -6 4 Q -5 20 0 32 Q 5 20 6 4 Z', b)


def parrot(p, a, b, c, d):
    p.path('M -4 -20 Q -14 30 -26 58 L -8 46 L 0 62 L 6 40 Q 10 10 12 -18 Z', b)
    p.path('M -24 -66 Q -26 -98 4 -98 Q 30 -96 28 -60 Q 28 -16 6 4 Q -14 -4 -20 -30 Z', a)
    p.path('M 4 -70 Q 34 -62 30 -28 Q 24 6 2 26 Q -4 -10 -2 -40 Z', c)
    p.path('M 8 -50 Q 24 -44 22 -24 Q 18 0 6 10 Q 4 -20 8 -50 Z', d)
    p.path('M -22 -84 Q -42 -84 -40 -62 Q -30 -64 -22 -66 Z', d)
    p.oval(-10, -82, 7, 7, d)
    p.oval(-11, -82, 3, 3, b)


def lizard(p, a, b, c):
    p.path('M -70 4 Q -50 -26 -20 -10 Q 14 10 36 -10 Q 60 -34 86 -18', a, 15)
    p.path('M 80 -20 Q 112 -10 110 18 Q 106 38 92 30', a, 7)
    p.path('M -66 -6 Q -96 -10 -98 8 Q -92 20 -66 14 Z', a)
    for x, y, t in ((-34, -14, -1), (-28, -8, 1), (36, -10, -1), (32, 0, 1)):
        p.line([(x, y), (x - 8, y + t * 20), (x - 18, y + t * 24)], a, 6)
    for x, y in ((-46, -12), (-28, -12), (-8, -4), (12, 0), (32, -6), (50, -18), (68, -22)):
        p.poly([(x, y - 5), (x + 5, y), (x, y + 5), (x - 5, y)], b)
    p.oval(-82, -1, 3.4, 3.4, c)


def bighorn(p, a, b, c):
    """A mountain goat."""
    for x in (-26, -16, 16, 26):
        p.poly([(x - 4, -36), (x + 5, -36), (x + 3, 0), (x - 3, 0)], a if x in (-26, 26) else b)
    p.path('M -36 -34 Q -40 -64 -6 -62 Q 16 -62 24 -78 Q 28 -90 42 -86 L 58 -74 Q 60 -66 48 -66 Q 40 -44 30 -34 Q 0 -24 -36 -34 Z', a)
    p.path('M 34 -86 Q 26 -122 -2 -112 Q -20 -100 -8 -84', c, 7)
    p.path('M -36 -56 L -46 -62 L -38 -46 Z', a)
    p.path('M 48 -66 L 46 -50 L 40 -62 Z', c)
    p.oval(44, -77, 2.2, 2.2, c)


def swan(p, a, b, c):
    p.path('M -50 -12 Q -46 14 0 14 Q 52 14 62 -34 Q 34 -20 20 -40 Q 0 -44 -14 -26 Q -34 -46 -20 -72 Q -14 -88 -28 -92 Q -40 -92 -42 -80 L -58 -74 L -40 -70 Q -34 -72 -34 -78 Q -28 -80 -32 -70 Q -56 -40 -50 -12 Z', a)
    p.path('M -10 -12 Q 16 -34 50 -22 Q 34 6 0 2 Z', b)
    p.path('M -42 -82 L -58 -74 L -40 -71 Z', c)
    p.oval(-34, -84, 2, 2, c)


def lighthouse(p, a, b, c):
    p.poly([(-24, 0), (24, 0), (14, -100), (-14, -100)], a)
    for y in (14, 48, 80):
        w0, w1 = 24 - y * .1, 24 - (y + 16) * .1
        p.poly([(-w0, -y), (w0, -y), (w1, -y - 16), (-w1, -y - 16)], b)
    p.poly([(-20, -100), (20, -100), (20, -106), (-20, -106)], c)
    p.poly([(-11, -106), (11, -106), (11, -124), (-11, -124)], a)
    p.path('M -16 -124 Q 0 -146 16 -124 Z', b)
    p.poly([(14, -122), (90, -142), (90, -96), (14, -110)], c)


def snowman(p, a, b, c):
    p.oval(0, -26, 30, 28, a)
    p.oval(0, -68, 22, 21, a)
    p.oval(0, -100, 16, 16, a)
    p.poly([(-20, -110), (20, -110), (20, -115), (-20, -115)], b)
    p.poly([(-12, -114), (12, -114), (11, -138), (-11, -138)], b)
    p.path('M -18 -86 Q 0 -78 18 -86 L 18 -80 Q 0 -72 -18 -80 Z', c)
    p.path('M 8 -82 L 14 -56 L 22 -58 L 16 -84 Z', c)
    p.path('M 0 -101 L 20 -96 L 0 -95 Z', c)
    for x, y in ((-6, -104), (7, -104), (0, -66), (0, -54), (0, -30), (0, -18)):
        p.oval(x, y, 2.6, 2.6, b)
    p.line([(-20, -70), (-46, -88)], b, 4)
    p.line([(20, -66), (46, -80)], b, 4)


def windmill(p, a, b, c):
    p.poly([(-26, 0), (26, 0), (16, -84), (-16, -84)], a)
    p.path('M -20 -84 Q 0 -112 20 -84 Z', b)
    p.path('M -8 0 L -8 -18 Q 0 -28 8 -18 L 8 0 Z', c)
    for k in range(4):
        with p.at(0, -88, 1, 90 * k + 22):
            p.line([(0, 0), (0, -62)], c, 4)
            p.poly([(2, -14), (17, -14), (17, -60), (2, -60)], b)
            for y in (-26, -38, -50):
                p.line([(2, y), (17, y)], c, 2.4)
    p.oval(0, -88, 5, 5, c)


def horse(p, a, b, c):
    for x, k in ((-28, -6), (-20, 5), (20, -3), (28, 10)):
        p.path('M %f -42 L %f -42 L %f -20 L %f 0 L %f 0 L %f -20 Z' % (x - 6, x + 6, x + 3 + k * .4, x + 4 + k, x - 3 + k, x - 3 + k * .4), a if x in (-28, 28) else b)
    p.path('M -38 -40 Q -44 -68 -18 -68 Q 8 -62 20 -70 Q 30 -92 44 -104 L 48 -113 L 53 -103 L 72 -84 Q 74 -74 66 -74 L 54 -82 Q 44 -66 40 -48 Q 34 -34 0 -36 Q -26 -34 -38 -40 Z', a)
    p.path('M 44 -108 Q 22 -100 16 -66 L 26 -70 Q 34 -88 48 -98 Z', b)
    p.path('M -38 -62 Q -62 -60 -58 -20 Q -48 -36 -36 -48 Z', b)
    p.poly([(-16, -70), (8, -68), (10, -46), (-16, -46)], c)
    p.oval(55, -93, 2.2, 2.2, c)


def snail(p, a, b, c):
    p.path('M -56 -2 Q -30 -10 10 -10 Q 34 -12 40 -34 Q 44 -54 58 -52 Q 72 -48 66 -28 Q 58 0 30 0 L -50 0 Z', b)
    p.line([(56, -48), (52, -68)], b, 4)
    p.line([(64, -46), (70, -66)], b, 4)
    p.oval(52, -70, 4, 4, c)
    p.oval(71, -68, 4, 4, c)
    p.oval(-6, -42, 38, 37, a)
    p.oval(-4, -40, 26, 25, c)
    p.oval(-2, -38, 18, 17, a)
    p.oval(-1, -36, 9, 9, c)
    p.oval(62, -36, 2.4, 2.4, c)


def frog(p, a, b, c):
    p.path('M -52 0 Q -66 -34 -34 -42 Q -30 -66 0 -66 Q 30 -66 34 -42 Q 66 -34 52 0 Z', a)
    p.path('M -26 0 Q -30 -34 0 -34 Q 30 -34 26 0 Z', b)
    for s in (-1, 1):
        p.oval(s * 20, -68, 13, 13, a)
        p.oval(s * 20, -69, 8, 8, b)
        p.oval(s * 20, -69, 3.6, 5, c)
        p.path('M %d 0 Q %d -14 %d -4 L %d 0 Z' % (s * 28, s * 46, s * 68, s * 70), a)
        for y in (-22, -12):
            p.oval(s * 44, y, 4, 4, c)
    p.path('M -22 -48 Q 0 -36 22 -48', c, 4)


def mushroom(p, a, b, c, h=70):
    p.path('M -11 0 Q -6 %f -9 %f L 9 %f Q 6 %f 11 0 Z' % (-h * .5, -h, -h, -h * .5), b)
    p.path('M -44 %f Q -40 %f 0 %f Q 40 %f 44 %f Q 0 %f -44 %f Z' % (-h + 4, -h - 44, -h - 46, -h - 44, -h + 4, -h - 8, -h + 4), a)
    for x, y, r in ((-20, -16, 6), (4, -30, 7), (24, -14, 5), (0, -12, 4)):
        p.oval(x, -h + y, r, r * .8, b)
    p.path('M -14 %f Q 0 %f 14 %f' % (-h + 10, -h + 16, -h + 10), c, 3)


def cat(p, a, b, c):
    p.path('M 30 -8 Q 70 -10 60 -52 Q 56 -66 48 -60', a, 11)
    p.path('M -30 0 Q -40 -60 -16 -78 L 16 -78 Q 40 -60 32 0 Z', a)
    p.path('M -14 0 Q -18 -40 0 -50 Q 18 -40 14 0 Z', b)
    p.path('M -30 -84 L -30 -122 L -12 -110 L 12 -110 L 30 -122 L 30 -84 Q 22 -66 0 -66 Q -22 -66 -30 -84 Z', a)
    for s in (-1, 1):
        p.oval(s * 12, -92, 5, 6, b)
        p.oval(s * 12, -92, 2, 5, c)
        p.line([(s * 10, -80), (s * 34, -84)], c, 2)
        p.line([(s * 10, -78), (s * 34, -76)], c, 2)
    p.path('M -4 -84 L 4 -84 L 0 -79 Z', c)
    for y in (-60, -46, -32):
        p.path('M -34 %d L -20 %d L -34 %d Z' % (y - 4, y, y + 4), c)
        p.path('M 34 %d L 20 %d L 34 %d Z' % (y - 4, y, y + 4), c)


def octopus(p, a, b, c):
    for k in range(6):
        x = -40 + k * 16
        s = -1 if k < 3 else 1
        p.path('M %f -34 C %f 0 %f 6 %f -10' % (x, x + s * 4, x + s * 22, x + s * 24), a, 11)
        p.oval(x + s * 5, -12, 3, 3, b)
    p.path('M -46 -28 Q -56 -100 0 -104 Q 56 -100 46 -28 Q 0 -16 -46 -28 Z', a)
    for s in (-1, 1):
        p.oval(s * 17, -56, 11, 12, b)
        p.oval(s * 15, -54, 5, 6, c)
    p.path('M -10 -34 Q 0 -28 10 -34', c, 4)
    for x, y in ((-20, -86), (0, -92), (20, -86)):
        p.oval(x, y, 5, 4, b)


def train(p, a, b, c, d):
    p.poly([(-52, -14), (50, -14), (50, -50), (-10, -50), (-10, -90), (-52, -90)], a)
    p.poly([(-60, -98), (-2, -98), (-2, -88), (-60, -88)], c)
    p.poly([(-42, -80), (-20, -80), (-20, -58), (-42, -58)], b)
    p.poly([(28, -50), (42, -50), (46, -84), (24, -84)], c)
    p.oval(8, -50, 9, 9, c)
    for x in (6, 24):
        p.line([(x, -48), (x, -16)], b, 4)
    p.poly([(50, -26), (68, -4), (50, -4)], c)
    for x, r in ((-36, 16), (-2, 13), (28, 13)):
        p.oval(x, -r, r, r, c)
        p.oval(x, -r, r * .62, r * .62, b)
        p.oval(x, -r, r * .25, r * .25, c)
    for x, y, r in ((40, -100, 11), (24, -118, 14), (0, -130, 17)):
        p.oval(x, y, r * 1.2, r, d)


def teapot(p, a, b, c, d):
    p.path('M 34 -30 Q 66 -28 62 -62 L 78 -70 Q 80 -6 30 -8 Z', a)
    p.path('M -34 -64 C -76 -76 -76 -10 -32 -18', a, 9)
    p.path('M -40 -44 Q -40 -82 0 -82 Q 40 -82 40 -44 Q 40 0 0 0 Q -40 0 -40 -44 Z', a)
    p.path('M -39 -52 Q 0 -40 39 -52 L 40 -34 Q 0 -22 -40 -34 Z', b)
    for k in range(5):
        p.oval(-28 + 14 * k, -38 + (2 - abs(k - 2)) * 3, 4, 4, c)
    p.path('M -24 -80 Q 0 -98 24 -80 Z', c)
    p.oval(0, -94, 6, 6, b)
    p.path('M 74 -76 C 60 -92 88 -100 74 -118', d, 7)
    p.path('M 92 -80 C 80 -96 106 -108 94 -128', d, 6)


def grapes(p, a, b, c, d):
    p.path('M 0 -108 Q 6 -122 -6 -130', d, 6)
    p.path('M 0 -106 Q 34 -132 56 -106 Q 40 -90 34 -94 Q 20 -82 0 -106 Z', c)
    p.path('M -2 -106 Q -30 -126 -48 -102 Q -30 -88 -2 -106 Z', c)
    for r, n in enumerate((5, 5, 4, 3, 2, 1)):
        for k in range(n):
            x, y = (k - (n - 1) / 2) * 20, -88 + r * 16
            p.oval(x, y, 11, 10.5, a if (k + r) % 2 else b)
            p.oval(x - 3, y - 4, 2.6, 2.6, '#ffffff')


def peacock(p, a, b, c, d):
    for k in range(9):
        t = math.radians(-164 + 18.5 * k)
        x, y = 78 * math.cos(t), -30 + 88 * math.sin(t)
        p.line([(0, -26), (x, y)], b, 9)
        p.oval(x, y, 15, 15, b)
        p.oval(x, y, 10, 10, c)
        p.oval(x, y, 5, 5, a)
    p.path('M -20 -4 Q -30 -40 -8 -54 Q -10 -84 4 -86 Q 18 -84 12 -56 Q 30 -36 20 -4 Z', a)
    p.path('M 14 -78 L 28 -72 L 14 -70 Z', c)
    p.oval(7, -78, 2.6, 2.6, d)
    for x in (-4, 4, 12):
        p.line([(4, -86), (x, -100)], a, 2.5)
        p.oval(x, -101, 3, 3, c)
    for x in (-7, 7):
        p.line([(x, -6), (x, 2)], c, 4)


def bee(p, a, b, c):
    p.oval(-10, -84, 16, 27, c)
    p.oval(20, -86, 15, 25, c)
    p.path('M -50 -40 Q -44 -70 4 -68 Q 40 -66 46 -40 Q 40 -14 4 -12 Q -44 -10 -50 -40 Z', a)
    for x in (-26, -4, 18):
        p.path('M %d -66 Q %d -40 %d -14' % (x, x - 8, x), b, 10)
    p.oval(44, -42, 18, 18, b)
    p.oval(50, -46, 4, 5, c)
    p.path('M 48 -58 Q 54 -74 66 -72', b, 3.5)
    p.path('M 40 -58 Q 42 -76 52 -80', b, 3.5)
    p.path('M -48 -44 L -64 -38 L -48 -34 Z', b)


def lantern(p, a, b, c):
    p.line([(0, -150), (0, -124)], c, 4)
    p.poly([(-22, -124), (22, -124), (26, -114), (-26, -114)], c)
    p.path('M -24 -114 Q -58 -66 -24 -18 L 24 -18 Q 58 -66 24 -114 Z', a)
    for x in (-24, 0, 24):
        p.path('M %f -114 Q %f -66 %f -18' % (x * .7, x * 1.4, x * .7), b, 4)
    p.oval(0, -66, 14, 18, b)
    p.poly([(-26, -18), (26, -18), (22, -8), (-22, -8)], c)
    for x in (-10, 0, 10):
        p.line([(x, -8), (x, 16)], b, 4)


def vase(p, a, b, c, h=110):
    p.path('M -16 %f L 16 %f Q 8 %f 14 %f Q 50 %f 34 %f Q 24 0 20 0 L -20 0 Q -24 0 -34 %f Q -50 %f -14 %f Q -8 %f -16 %f Z' % (-h, -h, -h * .9, -h * .8, -h * .6, -h * .26, -h * .26, -h * .6, -h * .8, -h * .9, -h), a)
    p.path('M -39 %f Q 0 %f 39 %f L 38 %f Q 0 %f -38 %f Z' % (-h * .56, -h * .46, -h * .56, -h * .36, -h * .26, -h * .36), b)
    for k in range(4):
        p.poly([(-24 + 16 * k, -h * .49), (-18 + 16 * k, -h * .42), (-24 + 16 * k, -h * .35), (-30 + 16 * k, -h * .42)], c)
    p.path('M -28 %f Q 0 %f 28 %f' % (-h * .16, -h * .1, -h * .16), b, 4)
