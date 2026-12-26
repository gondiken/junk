"""Trees, walls, houses, the stage and the signs, cut from the same hide as the puppets. Joints are where a thing stands on the ground."""
from puppets import *

P = 170


def blob(pts, r, amount, step): return rough(pts, amount, r, step)


def scales(s, step, l, w, turn, seed, keep=None, jitter=.12, bend=.35): scatter(s, lambda x, y, r: place(comma(l * r.uniform(.8, 1.15), w, bend), x, y, turn(x, y) + r.uniform(-.2, .2)), step, seed=seed, keep=keep, jitter=jitter, room=.012)


def cloudy(cx, cy, rx, ry, n, r, bump):
    p = oval(cx, cy, rx * .92, ry * .92)
    for i in range(n): a = i * 2 * math.pi / n; p = skia.Op(p, oval(cx + rx * .86 * math.cos(a), cy + ry * .86 * math.sin(a), bump * r.uniform(.85, 1.2)), skia.PathOp.kUnion_PathOp)
    return p


def trunk(s, x, w, y0, y1, col, bend=0):
    t = smooth([(x - w * .55 + bend, y0, 1), (x + w * .55 + bend, y0, 1), (x + w * .5, (y0 + y1) / 2), (x + w * .95, y1 - .02, 1), (x + w * .3, y1 + .03), (x - w * .95, y1 - .02, 1), (x - w * .5, (y0 + y1) / 2)])
    s.body(t); s.dye(t, col, .004)
    for i in range(3): s.cut(place(leaf(abs(y1 - y0) * .22, w * .12), x + (i - 1) * w * .28, y0 + (y1 - y0) * (.45 + .1 * (i % 2)), math.pi / 2))


def oak(i):
    r = random.Random(i + 40); s = Part('oak.%d' % i, (-1.15, -2.45, 1.15, .14), P); trunk(s, 0, .17, -1.1, 0, (86, 48, 32))
    for q in (-1, 1): b = poly((0, -.95), (q * .12, -1.0), (q * .52, -1.35), (q * .46, -1.42)); s.body(b); s.dye(b, (86, 48, 32), .004)
    greens = [(116, 128, 46), (138, 140, 50), (96, 116, 50)]; c = [(-.50, -1.40, .52, .38), (.52, -1.44, .50, .38), (0, -1.86, .60, .46)]
    for k, (x, y, rx, ry) in enumerate(c): p = cloudy(x, y, rx, ry, 9, r, .17); s.body(p); s.dye(p, greens[(k + i) % 3], .006); s.dye(oval(x, y - ry * .55, rx * .7, ry * .45), (196, 178, 72), .08, .55)
    crown = lambda x, y: any(((x - a) / b) ** 2 + ((y - e) / d) ** 2 < 1.1 for a, e, b, d in c)
    scales(s, .125, .078, .034, lambda x, y: math.atan2(y + 1.3, x) + .5, i, crown)
    for k in range(7): x, y = r.uniform(-.8, .8), r.uniform(-2.1, -1.2); f = oval(x, y, .036); s.dye(f, (190, 70, 40), .002)
    for x, y, rx, ry in c: s.ink(smooth([(x + rx * .92 * math.cos(a), y + ry * .92 * math.sin(a)) for a in [.3 + .24 * j for j in range(11)]], False), .012, colour=(62, 60, 30))
    return s


def willow(i):
    r = random.Random(i + 80); s = Part('willow.%d' % i, (-1.05, -2.2, 1.05, .14), P); trunk(s, .05, .15, -1.3, 0, (96, 62, 48), -.08)
    dome = cloudy(0, -1.68, .62, .38, 8, r, .16); s.body(dome); s.dye(dome, (70, 124, 104), .006)
    for k in range(13):
        x = -.82 + .137 * k; l = .95 + .35 * math.cos(x * 1.5) - .25 * r.random(); w = smooth([(x * .8 - .05, -1.72), (x * .8 + .06, -1.72), (x + .055, -1.2), (x + .012, -1.72 + l, 1), (x - .055, -1.2)]); s.body(w); s.dye(w, [(74, 130, 104), (98, 150, 112), (60, 112, 104)][k % 3], .003); s.ink(w, .008, colour=(30, 60, 56))
        for j in range(5): s.cut(place(leaf(.10, .017), x * (.86 + .035 * j), -1.55 + j * l * .155, math.pi / 2))
    return s


def pine(i):
    r = random.Random(i); s = Part('pine.%d' % i, (-.85, -2.5, .85, .12), P); trunk(s, 0, .11, -.6, 0, (70, 42, 36))
    for k in range(5):
        y = -.35 - .42 * k; w = .74 - .125 * k; h = .62; n = 5
        base = [(w - 2 * w * j / n, y + (.0 if j % 2 else -.07), 1) for j in range(n + 1)]; p = smooth([(0, y - h, 1)] + [(w * .45, y - h * .42)] + base + [(-w * .45, y - h * .42)]); s.body(p); s.dye(p, [(44, 72, 70), (56, 88, 78)][(k + i) % 2], .004); s.dye(oval(0, y - .05, w * .9, .10), (110, 128, 84), .05, .6); s.ink(p, .010, colour=(18, 28, 34))
        m = max(1, 4 - k // 1)
        for j in range(m): x = (j - (m - 1) / 2) * w * .42; s.cut(place(comma(.14, .034, .2), x, y - .26, math.pi / 2 + x * -.5))
    return s


def cypress(i):
    s = Part('cypress.%d' % i, (-.42, -2.5, .42, .12), P); trunk(s, 0, .09, -.4, 0, (84, 46, 34)); p = smooth([(0, -2.42, 1), (.17, -1.8), (.29, -1.0), (.24, -.42), (0, -.26), (-.24, -.42), (-.29, -1.0), (-.17, -1.8)]); s.body(p); s.dye(p, [(70, 98, 52), (86, 104, 48)][i % 2], .004)
    for k in range(9):
        y = -.5 - .2 * k; w = .20 * (1 - max(0, k - 3) * .13)
        for q in (-1, 0, 1): s.cut(place(comma(.11, .026, .3 * (q or 1)), q * w * .8, y + abs(q) * .05, -math.pi / 2 + q * .25))
    return s


def bare(i):
    r = random.Random(i + 7); s = Part('bare.%d' % i, (-1.0, -2.2, 1.0, .12), P); col = (92, 60, 84); st = lambda pts, w: _stroke(pts, w)
    def grow(x, y, a, l, w, d):
        x2, y2 = x + l * math.cos(a), y + l * math.sin(a); m = (x + (x2 - x) * .5 + .06 * l * r.uniform(-1, 1) * 2, y + (y2 - y) * .5); s.body(_stroke([(x, y), m, (x2, y2)], w))
        if d == 0:
            for q in (-.5, .1, .7): f = place(leaf(.13, .040), x2, y2, a + q); s.body(f); s.dye(f, (222, 190, 214), .002)
            return
        for q in ((-.5, .42) if d < 3 else (-.75, -.1, .62)): grow(x2, y2, a + q + r.uniform(-.12, .12), l * .72, w * .66, d - 1)
    trunk(s, 0, .15, -.7, 0, col); grow(0, -.62, -1.57, .42, .11, 3); s.base = col; return s


def _stroke(pts, w):
    q = skia.Path(); skia.Paint(Style=skia.Paint.kStroke_Style, StrokeWidth=w, StrokeCap=skia.Paint.kRound_Cap, StrokeJoin=skia.Paint.kRound_Join).getFillPath(smooth(pts, False), q); return skia.Simplify(q)


def reed():
    s = Part('reed', (-.45, -1.0, .45, .08), P); s.base = (92, 126, 88); r = random.Random(3)
    for k in range(7): x = -.27 + .09 * k; h = .62 + .22 * r.random(); b = x * .5; s.body(smooth([(x - .022, .02, 1), (x + .022, .02, 1), (x + .02 + b * .4, -h * .5), (x + b, -h, 1), (x - .02 + b * .3, -h * .5)]))
    for x, h in ((-.12, .80), (.10, .90), (.22, .70)): s.body(_stroke([(x * .7, 0), (x, -h)], .016)); o = oval(x, -h, .035, .10); s.body(o); s.dye(o, (128, 66, 36), .003)
    return s


def rock(i):
    r = random.Random(i + 3); s = Part('rock.%d' % i, (-.72, -.86, .72, .16), P); s.base = (150, 104, 84); pts = [(-.62, .02, 1), (-.56, -.28, 1), (-.30, -.58 - .12 * i, 1), (.02, -.74 + .1 * i, 1), (.34, -.55, 1), (.56, -.22, 1), (.62, .04, 1), (.2, .10, 1), (-.3, .09, 1)]; s.body(smooth(pts))
    s.dye(poly((-.30, -.62), (.02, -.76), (.34, -.55), (.06, -.34)), (206, 158, 112), .02); s.dye(poly((.62, .1), (.56, -.25), (.34, -.55), (.18, .1)), (106, 66, 66), .03)
    for k in range(4): s.cut(place(comma(.16, .028, .3), -.40 + .17 * k, -.12 - .06 * (k % 2), -.6))
    s.ink(smooth([(-.30, -.55), (.06, -.34), (.18, .06)], False), .012); s.ink(smooth([(.06, -.34), (.34, -.55)], False), .012); wheel(s, .33, -.17, .085); return s


def house():
    s = Part('house', (-1.45, -2.3, 1.45, .14), P); s.base = (236, 196, 134); s.body(poly((-1.05, .04), (-1.05, -1.0), (1.05, -1.0), (1.05, .04)))
    roof = smooth([(-1.36, -.92, 1), (-.78, -1.74, 1), (0, -1.70), (.78, -1.76, 1), (1.36, -.92, 1), (0, -.99)]); s.body(roof); s.dye(roof, (156, 58, 40), .003); ch = poly((.42, -1.65), (.42, -2.12), (.68, -2.12), (.68, -1.65)); s.body(ch); s.dye(ch, (110, 62, 58), .003)
    for j in range(4):
        for k in range(14 - j): s.cut(place(crescent(.065, .028, .5, 2.64), -1.05 + j * .10 + .163 * k, -1.16 - .16 * j, 0))
    d = smooth([(-.17, .0, 1), (-.17, -.46), (0, -.62), (.17, -.46), (.17, .0, 1)]); s.dye(d, (92, 52, 84), .003); s.ink(d, .014); wheel(s, 0, -.36, .075); [s.cut(oval(0, -.05 - .07 * i, .012)) for i in range(3)]
    for x in (-.65, .65):
        w = poly((x - .17, -.36), (x - .17, -.74), (x + .17, -.74), (x + .17, -.36)); s.ink(w, .03, colour=(120, 60, 44)); [s.cut(poly((x - .14 + .105 * a, -.40 - .115 * b), (x - .055 + .105 * a, -.40 - .115 * b), (x - .055 + .105 * a, -.49 - .115 * b), (x - .14 + .105 * a, -.49 - .115 * b))) for a in range(3) for b in range(3)]
    for k in range(16): s.cut(place(poly((0, -.028), (.02, 0), (0, .028), (-.02, 0)), -.94 + .125 * k, -.88))
    return s


def mill():
    s = Part('mill', (-1.0, -2.75, 1.0, .14), P); s.base = (240, 206, 148); s.body(smooth([(-.70, .04, 1), (-.42, -1.75, 1), (.42, -1.75, 1), (.70, .04, 1)])); cap = smooth([(-.56, -1.70, 1), (-.36, -2.18), (0, -2.44), (.36, -2.18), (.56, -1.70, 1)]); s.body(cap); s.dye(cap, (64, 72, 116), .003)
    for j in range(3):
        for k in range(5 - j): s.cut(place(crescent(.07, .028, .5, 2.64), -.32 + .08 * j + .16 * k, -1.92 - .15 * j))
    for y in (-.5, -1.1): b = poly((-.8, y), (.8, y), (.8, y + .07), (-.8, y + .07)); s.dye(b, (176, 70, 46), .003)
    d = smooth([(-.16, .0, 1), (-.16, -.32), (0, -.43), (.16, -.32), (.16, .0, 1)]); s.dye(d, (110, 54, 40), .003); s.ink(d, .013); wheel(s, 0, -.78, .10); wheel(s, 0, -1.33, .08)
    v = Part('sails', (-1.25, -1.25, 1.25, 1.25), P); v.base = (250, 226, 180)
    for k in range(4):
        a = k * math.pi / 2; b = place(poly((0, -.025), (1.2, -.018), (1.2, .018), (0, .025)), 0, 0, a); v.body(b); v.dye(b, (110, 60, 40), .002); f = place(smooth([(.22, .0, 1), (1.18, .0, 1), (1.16, .30, 1), (.30, .20, 1)]), 0, 0, a); v.body(f); v.dye(place(smooth([(.22, .14), (1.2, .22), (1.2, .4), (.2, .4)]), 0, 0, a), (190, 60, 44), .004)
        for j in range(5): v.cut(place(place(leaf(.12, .026), .32 + .16 * j, .09), 0, 0, a))
    o = oval(0, 0, .10); v.body(o); v.dye(o, (176, 60, 40), .002); v.cut(oval(0, 0, .03)); return [s, v]


def crow():
    """The scarecrow, arms wide."""
    s = Part('crow', (-.85, -1.75, .85, .12), P); s.base = (196, 140, 66); s.body(poly((-.035, .04), (.035, .04), (.03, -1.2), (-.03, -1.2)), poly((-.74, -1.02), (.74, -1.02), (.74, -.96), (-.74, -.96))); c = smooth([(-.66, -1.12, 1), (0, -1.16), (.66, -1.12, 1), (.70, -.78, 1), (.34, -.86, 1), (.30, -.30, 1), (.12, -.40, 1), (0, -.26, 1), (-.13, -.40, 1), (-.30, -.30, 1), (-.34, -.86, 1), (-.70, -.78, 1)]); s.body(c); s.dye(c, (60, 74, 120), .003)
    scatter(s, lambda x, y, r: place(poly((0, -.03), (.02, 0), (0, .03), (-.02, 0)), x, y), .115, seed=2, keep=lambda x, y: c.contains(x, y)); h = oval(0, -1.33, .17, .19); s.body(h); s.dye(h, (244, 208, 134), .003); hat = smooth([(-.36, -1.42), (-.14, -1.47), (-.05, -1.70), (.12, -1.66), (.16, -1.46), (.36, -1.40), (0, -1.38)]); s.body(hat); s.dye(hat, (150, 58, 40), .003)
    for x in (-.065, .065): s.cut(poly((x - .035, -1.36), (x, -1.40), (x + .035, -1.36), (x, -1.32)))
    s.cut(smooth([(-.09, -1.25), (0, -1.205), (.09, -1.25), (0, -1.235)]))
    for x in (-.70, .70):
        for k in range(4): b = poly((x - .06 + .035 * k, -.80), (x - .045 + .035 * k, -.80), (x - .05 + .04 * k, -.66)); s.body(b); s.dye(b, (240, 200, 90), .001)
    return s


def flower(i):
    s = Part('flower.%d' % i, (-.26, -.50, .26, .06), P); s.base = (96, 118, 56); r = random.Random(i); col = [(222, 74, 50), (244, 190, 70), (150, 86, 150), (236, 132, 130)][i]
    for x, h in ((-.12, .26), (.03, .38), (.14, .22)):
        s.body(_stroke([(x * .4, .02), (x, -h)], .018)); s.body(place(leaf(.12, .03), x * .5, -h * .3, -.5 if x > 0 else -2.6))
        for k in range(6): f = place(leaf(.075, .034), x, -h, k * 1.047 + x * 9); s.body(f); s.dye(f, col, .001)
        s.cut(oval(x, -h, .016))
    return s


def tuft(i):
    s = Part('tuft.%d' % i, (-.24, -.36, .24, .05), P); s.base = (255, 255, 255); s.mottle = .1
    for k in range(5): x = -.10 + .05 * k; s.body(smooth([(x - .018, .02, 1), (x + .018, .02, 1), (x * 1.5 + .012, -.14), (x * 2.1, -.30 + .05 * abs(k - 2) - .02 * i, 1), (x * 1.4 - .014, -.12)]))
    return s


def stone(i):
    r = random.Random(i * 3 + 1); s = Part('stone.%d' % i, (-.40, -.62, .40, .08), P); s.base = (176, 140, 116); cols = [(188, 150, 122), (156, 116, 104), (206, 172, 134), (138, 104, 100)]
    for j, (y, xs) in enumerate((( -.09, (-.24, .02, .25)), (-.27, (-.17, .11, .30)), (-.43, (-.22, .04, .24)))):
        for k, x in enumerate(xs):
            w = .145 + .02 * r.random(); p = smooth([(x - w, y + .07), (x - w * .9, y - .07), (x, y - .10 - .02 * r.random()), (x + w * .9, y - .075), (x + w, y + .06), (x, y + .095)]); s.body(p); s.dye(p, cols[(j * 3 + k + i) % 4], .003); s.ink(p, .013)
            if (j + k + i) % 2 == 0: s.cut(place(comma(.09, .02, .3), x - .04, y + .01, -.3))
    return s


def hedge(i):
    r = random.Random(i + 11); s = Part('hedge.%d' % i, (-.48, -.76, .48, .08), P); p = cloudy(0, -.32, .34, .30, 9, r, .12); s.body(p); s.body(poly((-.30, .03), (.30, .03), (.34, -.2), (-.34, -.2))); s.base = [(88, 104, 44), (104, 114, 48), (78, 96, 48)][i]; s.dye(oval(0, -.52, .32, .14), (176, 160, 64), .06, .6); scales(s, .10, .060, .025, lambda x, y: math.atan2(y + .3, x + .01), i + 5)
    for k in range(3): f = oval(r.uniform(-.26, .26), r.uniform(-.5, -.12), .026); s.dye(f, (206, 76, 48), .002)
    return s


def fence(i):
    s = Part('fence.%d' % i, (-.42, -.64, .42, .08), P); s.base = (178, 112, 60)
    for y in (-.20, -.41): s.body(smooth([(-.38, y - .035, 1), (0, y - .045), (.38, y - .032, 1), (.38, y + .03, 1), (0, y + .025), (-.38, y + .035, 1)]))
    for x in (-.2, .2): t = smooth([(x - .045, .03, 1), (x - .042, -.50), (x, -.59, 1), (x + .042, -.50), (x + .045, .03, 1)]); s.body(t); s.dye(t, (150, 86, 48), .002); s.ink(t, .010); s.cut(oval(x, -.20, .012), oval(x, -.41, .012), place(leaf(.10, .014), x, -.35, math.pi / 2))
    return s


def pen(i):
    """The fold's own fence: carved and gilded, so that home never looks like just another wall."""
    s = Part('pen.%d' % i, (-.42, -.78, .42, .08), P); s.base = (214, 138, 54); s.body(poly((-.40, .02), (.40, .02), (.40, -.07), (-.40, -.07)), poly((-.40, -.50), (.40, -.50), (.40, -.58), (-.40, -.58)))
    for x in (-.30, -.10, .10, .30): s.body(smooth([(x - .05, -.04, 1), (x - .05, -.18), (x - .025, -.28), (x - .055, -.40), (x - .04, -.54, 1), (x - .03, -.62), (x, -.72, 1), (x + .03, -.62), (x + .04, -.54, 1), (x + .055, -.40), (x + .025, -.28), (x + .05, -.18), (x + .05, -.04, 1)])); s.cut(place(leaf(.13, .022), x, -.22, math.pi / 2), place(leaf(.10, .022), x, -.47, math.pi / 2), oval(x, -.60, .012)); s.dye(oval(x, -.68, .05, .07), RED, .006)
    return s


def post():
    s = Part('post', (-.24, -2.05, .24, .10), P); s.base = (190, 84, 44); s.body(smooth([(-.13, .04, 1), (-.13, -.10, 1), (-.085, -.16), (-.075, -1.45), (-.12, -1.52, 1), (-.12, -1.60, 1), (.12, -1.60, 1), (.12, -1.52, 1), (.075, -1.45), (.085, -.16), (.13, -.10, 1), (.13, .04, 1)])); f = smooth([(-.10, -1.60, 1), (-.12, -1.74), (-.03, -1.84), (0, -2.0, 1), (.03, -1.84), (.12, -1.74), (.10, -1.60, 1)]); s.body(f); s.dye(f, (246, 192, 74), .003)
    for k in range(6): s.cut(place(comma(.13, .030, .35 * (-1) ** k), 0, -.28 - .20 * k, -math.pi / 2)); s.dye(poly((-.1, -.36 - .2 * k), (.1, -.36 - .2 * k), (.1, -.33 - .2 * k), (-.1, -.33 - .2 * k)), (246, 192, 74), .002)
    s.cut(oval(0, -1.72, .028)); return s


def lintel():
    """Joins the two posts; the lantern hangs from its middle."""
    s = Part('lintel', (-1.45, -.52, 1.45, .16), P); s.base = (176, 58, 40); s.body(smooth([(-1.42, .10, 1), (-1.30, -.10), (-.7, -.18), (0, -.42), (.7, -.18), (1.30, -.10), (1.42, .10, 1), (.9, .02), (0, -.06), (-.9, .02)])); wheel(s, 0, -.23, .10)
    for q in (-1, 1):
        for k in range(6): s.cut(place(comma(.13, .034, .35 * q), q * (.22 + .17 * k), -.18 + .028 * k, (0 if q > 0 else math.pi) + .12 * q))
        c = oval(q * 1.36, .07, .055); s.body(c); s.dye(c, (246, 192, 74), .002)
    return s


def banner(name, col, mark):
    """Hangs beside a fold that is only for some."""
    s = Part(name, (-.34, -.06, .34, 1.02), P); s.base = col; s.body(smooth([(-.29, -.03, 1), (.29, -.03, 1), (.27, .5), (.29, .84, 1), (0, .98, 1), (-.29, .84, 1), (-.27, .5)])); trim = (250, 206, 96)
    for x in (-.25, .25): s.ink(smooth([(x, .02), (x * .93, .5), (x, .80)], False), .022, colour=trim)
    for k in range(5): s.cut(oval(-.2 + .1 * k, .04, .014))
    mark(s); return s


def headmark(dark):
    def f(s):
        q = sheephead('x', dark); w = place(q.shape, -.12, .46, 0, 1.0); s.ink(place(q.shape, -.12, .46, 0, 1.12), fill=True, colour=(30, 14, 20) if not dark else (255, 236, 196)); s.dyes.append((w, (1, 1, 1), 0, 0)); s.late.append((w, q.base if not dark else (216, 168, 104))); s.late.append((place(q.dyes[0][0], -.12, .46), (255, 240, 206) if not dark else (84, 50, 54))); s.late.append((oval(.02, .412, .024), LIGHT)); s.late.append((oval(.024, .41, .012), INK))
    return f


def pawmark(s):
    s.cut(smooth([(-.11, .56), (0, .42), (.11, .56), (.07, .64), (0, .61), (-.07, .64)]));
    for x, y in ((-.135, .42), (-.05, .32), (.05, .32), (.135, .42)): s.cut(oval(x, y, .038, .052))


def plank():
    s = Part('plank', (-.5, -.12, .5, .12), P); s.base = (186, 124, 70); s.rim = 1.2; s.body(smooth([(-.49, -.10, 1), (0, -.105), (.49, -.095, 1), (.485, .10, 1), (0, .10), (-.485, .095, 1)])); [s.cut(oval(x, 0, .014)) for x in (-.43, .43)]; [s.cut(place(comma(.15, .020, .1), x, .0)) for x in (-.28, -.02, .20)]; return s


# ---- The stage ---------------------------------------------------------------------------------------------------------------------

CLOTHS = [((112, 30, 30), (142, 36, 32), (70, 14, 24), (206, 74, 48)), ((34, 50, 88), (44, 66, 116), (18, 24, 56), (92, 130, 178)), ((36, 74, 52), (44, 98, 66), (14, 40, 34), (120, 160, 88)),
          ((40, 28, 36), (58, 40, 50), (22, 12, 20), (120, 84, 84)), ((84, 38, 92), (110, 48, 118), (48, 16, 62), (190, 104, 170)), ((168, 104, 34), (208, 136, 44), (120, 60, 24), (252, 202, 98))]


def valance(i):
    """One width of the cloth above the screen; it repeats."""
    s = Part('valance.%d' % i, (-.5, 0, .5, .62), 256); s.base = CLOTHS[i][0]; s.rim = 0; s.mottle = 0; s.pool = 0; s.opaque = 1; s.body(poly((-.75, -.05), (.75, -.05), (.75, .40), (-.75, .40)))
    for k in range(4): x = -.375 + .25 * k; s.body(smooth([(x - .125, .36, 1), (x + .125, .36, 1), (x + .105, .47), (x, .54), (x - .105, .47)]))
    return s


def valance_tile(i):
    s = valance(i); s.cuts = []; g = (244, 190, 80)
    b = poly((-.6, .355), (.6, .355), (.6, .385), (-.6, .385)); s.dye(b, g, .002)
    for k in range(4):
        x = -.375 + .25 * k; s.ink(smooth([(x - .12, .385), (x - .10, .465), (x, .530), (x + .10, .465), (x + .12, .385)], False), .012, colour=g); s.cut(place(poly((0, -.038), (.026, 0), (0, .038), (-.026, 0)), x, .445)); s.body(oval(x, .56, .020)); s.dye(oval(x, .56, .022), g, .001)
    s.dye(poly((-.8, -.3), (.8, -.3), (.8, .12), (-.8, .12)), CLOTHS[i][2], .05, .75); return s


def plain(i):
    """The cloth above the fringe, to be stretched."""
    s = Part('cloth.%d' % i, (0, 0, .5, .5), 128); s.base = CLOTHS[i][0]; s.rim = 0; s.pool = 0; s.mottle = 0; s.opaque = 1; s.body(poly((-.2, -.2), (.7, -.2), (.7, .7), (-.2, .7))); s.dye(poly((-.2, -.2), (.7, -.2), (.7, .7), (-.2, .7)), CLOTHS[i][2], 0, .75); return s


def curtain(i):
    """Half of the curtain, in folds."""
    s = Part('curtain.%d' % i, (0, 0, 1.0, 2.2), 256); c = CLOTHS[i]; s.base = c[1]; s.opaque = 1; s.rim = 0; s.mottle = .1; s.body(poly((-.1, -.1), (1.0, -.1), (1.0, 2.3), (-.1, 2.3)))
    for k in range(7): x = .07 + .145 * k; s.dye(poly((x - .035, -.2), (x + .03, -.2), (x + .045, 2.4), (x - .05, 2.4)), c[2], .022, .85); s.dye(poly((x + .062, -.2), (x + .085, -.2), (x + .09, 2.4), (x + .06, 2.4)), c[3], .018, .6)
    b = poly((.955, -.2), (1.1, -.2), (1.1, 2.4), (.955, 2.4)); s.dye(b, (244, 190, 80), .003); s.ink(smooth([(.95, -.2), (.95, 2.4)], False), .010); [s.cut(place(poly((0, -.045), (.016, 0), (0, .045), (-.016, 0)), .978, .08 + .157 * k)) for k in range(14)]
    return s


def signs():
    """What the player touches: each is a small puppet on a rod."""
    S = 256; out = []
    def new(n, col=(236, 176, 74)): s = Part('sign.' + n, (-.56, -.56, .56, .60), S); s.base = col; out.append(s); return s
    s = new('go', (196, 62, 40)); s.body(smooth([(-.44, -.20, 1), (-.02, -.17), (-.06, -.44, 1), (.24, -.22), (.50, .0, 1), (.24, .22), (-.06, .44, 1), (-.02, .17), (-.44, .20, 1), (-.32, .0, 1)])); s.dye(smooth([(-.1, -.5), (.6, -.1), (.6, .1), (-.1, .5), (.1, .0)]), (244, 176, 66), .05, .9); wheel(s, .16, 0, .13); [s.cut(place(comma(.12, .034, .3), -.30 + .13 * k, 0)) for k in range(3)]
    s = new('again', (58, 104, 104)); n = 40; o = [(.40 * math.cos(-.9 - 4.9 * i / n), .40 * math.sin(-.9 - 4.9 * i / n)) for i in range(n + 1)]; q = [(.22 * math.cos(-.9 - 4.9 * i / n), .22 * math.sin(-.9 - 4.9 * i / n)) for i in range(n, -1, -1)]; s.body(poly(*(o + q))); a = -.9 - 4.9; s.body(poly((.53 * math.cos(a), .53 * math.sin(a)), (.10 * math.cos(a), .10 * math.sin(a)), (.34 * math.cos(a - .85), .34 * math.sin(a - .85)))); [s.cut(place(comma(.12, .040, .35), .31 * math.cos(-1.2 - .5 * k), .31 * math.sin(-1.2 - .5 * k), -1.2 - .5 * k - math.pi / 2)) for k in range(9)]
    s = new('map', (224, 176, 98)); s.body(smooth([(-.46, -.30, 1), (-.16, -.40, 1), (.16, -.30, 1), (.46, -.40, 1), (.46, .30, 1), (.16, .40, 1), (-.16, .30, 1), (-.46, .40, 1)])); [s.ink(smooth([(x, y0), (x, y1)], False), .014, colour=(130, 74, 40)) for x, y0, y1 in ((-.16, -.38, .29), (.16, -.29, .38))]; [s.cut(oval(-.34 + .085 * k, .18 - .20 * math.sin(k * .8), .024)) for k in range(8)]; l = place(lantern('x', 1).shape, .30, -.28, 0, .62); s.dye(l, (190, 56, 38), .002); s.ink(l, .010)
    s = new('box', (150, 72, 44)); s.body(smooth([(-.42, .36, 1), (-.42, -.08, 1), (.42, -.08, 1), (.42, .36, 1)])); lid = smooth([(-.46, -.10, 1), (-.40, -.36), (0, -.42), (.40, -.36), (.46, -.10, 1)]); s.body(lid); s.dye(lid, (178, 92, 50), .003); s.ink(poly((-.46, -.10), (.46, -.10), (.46, -.075), (-.46, -.075)), fill=True); s.dye(poly((-.08, -.14), (.08, -.14), (.08, .08), (-.08, .08)), (250, 206, 96), .002); s.over(oval(0, -.05, .022)); wheel(s, -.25, .15, .12); wheel(s, .25, .15, .12); [s.cut(place(crescent(.05, .02, 3.5, 5.9), -.24 + .16 * k, -.23)) for k in range(4)]
    s = new('bell', (240, 186, 70)); s.body(smooth([(-.36, .26, 1), (-.24, .10), (-.20, -.16), (0, -.34), (.20, -.16), (.24, .10), (.36, .26, 1), (0, .31)])); s.body(oval(0, .35, .07), oval(0, -.38, .06)); wheel(s, 0, -.04, .13); [s.cut(oval(-.21 + .105 * k, .22, .018)) for k in range(5)]
    s = new('lute', (178, 92, 46)); s.body(smooth([(-.38, .30), (-.36, .02), (-.14, -.10), (.06, .0), (.10, .22), (-.04, .42), (-.26, .44)])); neck = poly((-.02, .02), (.32, -.38), (.38, -.32), (.05, .09)); s.body(neck); s.dye(neck, (96, 48, 40), .002); h = smooth([(.28, -.36, 1), (.36, -.52), (.50, -.46), (.38, -.28, 1)]); s.body(h); s.dye(h, (96, 48, 40), .002); wheel(s, -.13, .17, .13); [s.ink(smooth([(-.24 + .03 * k, .32 + .02 * k), (.33 + .02 * k, -.36 + .02 * k)], False), .006, colour=(255, 236, 190)) for k in range(3)]
    s = new('shake', (222, 150, 96)); s.body(smooth([(-.16, .42), (-.20, .10), (-.32, -.04), (-.26, -.12), (-.13, -.04), (-.14, -.32), (-.07, -.36), (-.02, -.32), (.0, -.42), (.07, -.42), (.09, -.32), (.16, -.34), (.20, -.26), (.26, -.20), (.27, .05), (.20, .24), (.18, .42)])); wheel(s, .04, .10, .12); [s.body(place(crescent(r_, .045, -.6, .6), .13, -.10, q)) for r_ in (.31, .41) for q in (0,)]; [s.body(place(crescent(r_, .045, -.6, .6), -.10, -.10, math.pi)) for r_ in (.31, .41)]
    s = new('hand', (240, 196, 140)); s.body(smooth([(-.05, -.50), (.03, -.53), (.085, -.47), (.10, -.12), (.18, -.15), (.24, -.08), (.31, -.10), (.36, -.02), (.40, .02), (.40, .22), (.30, .40), (.27, .56, 1), (-.10, .56, 1), (-.14, .40), (-.30, .16), (-.38, .02), (-.32, -.05), (-.22, .0), (-.10, .14), (-.075, -.10)])); cuff = poly((-.14, .44), (.31, .44), (.31, .60), (-.14, .60)); s.dye(cuff, RED, .003); [s.cut(oval(-.06 + .08 * k, .515, .016)) for k in range(5)]; [s.ink(smooth([(x, y), (x + .005, y + .15)], False), .009) for x, y in ((.105, -.10), (.215, -.06), (.315, -.02))]; s.ink(smooth([(-.02, -.48), (.05, -.48)], False), .007)
    return out


def rod():
    s = Part('rod', (-.03, 0, .03, 1.0), 256); s.base = (60, 34, 28); s.rim = .6; s.body(poly((-.014, -.1), (.014, -.1), (.014, 1.1), (-.014, 1.1))); return s


def plaque():
    """A dark board for a word or two."""
    s = Part('plaque', (-1.02, -.22, 1.02, .22), 200); s.base = (92, 34, 32); s.opaque = 1; s.mottle = .08; g = (244, 190, 80)
    s.body(smooth([(-.94, -.17, 1), (0, -.185), (.94, -.17, 1), (.99, 0, 1), (.94, .17, 1), (0, .185), (-.94, .17, 1), (-.99, 0, 1)]))
    for q in (-1, 1): s.ink(smooth([(-.92, .145 * q), (0, .158 * q), (.92, .145 * q)], False), .008, colour=g)
    return s


def letters():
    """The name, cut from hide: broad knife strokes with flared ends."""
    out = []
    def bar(x0, y0, x1, y1, w, f=.035):
        a = math.atan2(y1 - y0, x1 - x0); l = math.hypot(x1 - x0, y1 - y0); return place(smooth([(-.02, -w / 2 - f, 1), (l * .16, -w / 2), (l * .84, -w / 2), (l + .02, -w / 2 - f, 1), (l, 0), (l + .02, w / 2 + f, 1), (l * .84, w / 2), (l * .16, w / 2), (-.02, w / 2 + f, 1), (0, 0)]), x0, y0, a)
    def bowl(cx, cy, rx, ry, w, a0, a1):
        n = 28; o = [(cx + rx * math.cos(a0 + (a1 - a0) * i / n), cy + ry * math.sin(a0 + (a1 - a0) * i / n)) for i in range(n + 1)]; k = lambda i: w * (.55 + .45 * abs(math.cos(a0 + (a1 - a0) * i / n))); q = [(cx + (rx - k(i)) * math.cos(a0 + (a1 - a0) * i / n), cy + (ry - k(i) * .8) * math.sin(a0 + (a1 - a0) * i / n)) for i in range(n, -1, -1)]; return poly(*(o + q))
    W = .17; g = {
        'W': (.98, [bar(.08, -.96, .28, -.02, W), bar(.50, -.80, .28, -.02, W * .7, .01), bar(.50, -.80, .72, -.02, W, .01), bar(.92, -.96, .72, -.02, W * .7)]),
        'I': (.34, [bar(.17, -.96, .17, 0, W)]), 'C': (.70, [bowl(.42, -.48, .37, .50, W, -.75, -5.45)]),
        'K': (.76, [bar(.15, -.96, .15, 0, W), bar(.62, -.96, .20, -.46, W * .65), bar(.28, -.54, .66, 0, W)]),
        'F': (.62, [bar(.15, -.96, .15, 0, W), bar(.12, -.89, .56, -.89, W * .72), bar(.18, -.50, .47, -.50, W * .6)]),
        'O': (.84, [bowl(.42, -.48, .38, .50, W, 0, 2 * math.pi)]), 'L': (.62, [bar(.15, -.96, .15, 0, W), bar(.12, -.07, .56, -.07, W * .72)]),
        'D': (.80, [bar(.15, -.96, .15, 0, W), bowl(.30, -.48, .44, .50, W, -1.75, 1.75)]),
        'A': (.86, [bar(.12, 0, .43, -.98, W * .7), bar(.74, 0, .43, -.98, W), bar(.24, -.32, .62, -.32, W * .55, .01)]),
        'B': (.72, [bar(.15, -.96, .15, 0, W), bowl(.28, -.72, .30, .26, W * .9, -1.75, 1.75), bowl(.28, -.25, .36, .27, W, -1.75, 1.75)]),
        'E': (.64, [bar(.15, -.96, .15, 0, W), bar(.12, -.89, .56, -.89, W * .72), bar(.18, -.50, .47, -.50, W * .6), bar(.12, -.07, .58, -.07, W * .72)]),
        'G': (.80, [bowl(.42, -.48, .37, .50, W, -.75, -5.6), bar(.68, -.40, .68, -.06, W * .85, .02), bar(.48, -.40, .74, -.40, W * .6, .02)]),
        'H': (.82, [bar(.15, -.96, .15, 0, W), bar(.67, -.96, .67, 0, W), bar(.18, -.49, .64, -.49, W * .6, .01)]),
        'M': (1.0, [bar(.16, -.96, .12, 0, W * .75), bar(.18, -.90, .50, -.18, W, .01), bar(.82, -.90, .50, -.18, W * .7, .01), bar(.84, -.96, .88, 0, W)]),
        'N': (.84, [bar(.15, -.96, .15, 0, W * .75), bar(.16, -.92, .69, -.04, W, .01), bar(.69, -.96, .69, 0, W * .75)]),
        'P': (.68, [bar(.15, -.96, .15, 0, W), bowl(.28, -.68, .34, .29, W, -1.75, 1.75)]),
        'R': (.76, [bar(.15, -.96, .15, 0, W), bowl(.28, -.70, .33, .27, W, -1.75, 1.75), bar(.30, -.46, .68, 0, W)]),
        'S': (.64, [bowl(.33, -.71, .26, .27, W * .9, -.55, -4.75), bowl(.31, -.25, .28, .27, W * .9, -1.6, 2.65)]),
        'T': (.74, [bar(.37, -.96, .37, 0, W), bar(.06, -.89, .68, -.89, W * .75)]),
        'U': (.82, [bar(.15, -.96, .15, -.30, W), bar(.67, -.96, .67, -.30, W * .8), bowl(.41, -.34, .345, .36, W, .0, math.pi)]),
        'V': (.82, [bar(.10, -.96, .41, 0, W), bar(.72, -.96, .41, 0, W * .7)]),
        'Y': (.80, [bar(.10, -.96, .40, -.44, W), bar(.70, -.96, .40, -.44, W * .7), bar(.40, -.50, .40, 0, W)])}
    for ch, (w, ps) in g.items():
        s = Part('letter.' + ch, (-.08, -1.12, w + .10, .12), 220); s.base = (250, 206, 110); s.body(*ps); s.dye(poly((-.2, -.5), (1.2, -.5), (1.2, .2), (-.2, .2)), (206, 72, 40), .16, .95); s.wide = w
        scatter(s, lambda x, y, r: place(comma(.075, .024, .3), x, y, -math.pi / 2 + .2), .10, seed=ord(ch), jitter=.06, room=.016); out.append(s)
    return out


def scenery():
    l = [oak(i) for i in range(3)] + [willow(i) for i in range(2)] + [pine(i) for i in range(3)] + [cypress(i) for i in range(2)] + [bare(i) for i in range(2)] + [reed()] + [rock(i) for i in range(2)] + [house()] + mill() + [crow()]
    l += [flower(i) for i in range(4)] + [tuft(i) for i in range(2)] + [stone(i) for i in range(3)] + [hedge(i) for i in range(3)] + [fence(i) for i in range(2)] + [pen(i) for i in range(2)] + [post(), lintel(), plank()]
    l += [banner('banner.pale', (74, 92, 96), headmark(False)), banner('banner.dark', (232, 168, 78), headmark(True)), banner('banner.mine', (190, 50, 36), pawmark), banner('banner.theirs', (62, 66, 124), pawmark)]
    return l + [valance_tile(i) for i in range(6)] + [curtain(i) for i in range(6)] + [plain(i) for i in range(6)] + [rod(), plaque()] + signs() + letters()
