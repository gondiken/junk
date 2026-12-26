"""The puppets: sheep and their kin, dogs, wolf, shepherd. Each returns its parts; the joints are at 0,0 of each part."""
import math, random
from hide import *

RED = (176, 44, 32); UMBER = (62, 34, 30); BLACK = (40, 24, 34); AMBER = (214, 134, 48); INDIGO = (52, 56, 104); CREAM = (250, 230, 190)


def scatter(part, make, step, area=None, jitter=.18, seed=1, room=.014, keep=None):
    """Fills a piece with small cuts in offset rows, as pattern punches do."""
    r = random.Random(seed); x0, y0, x1, y1 = area or part.box; j = 0; y = y0
    while y < y1:
        x = x0 + (step / 2 if j % 2 else 0)
        while x < x1:
            X, Y = x + r.uniform(-jitter, jitter) * step, y + r.uniform(-jitter, jitter) * step
            if keep is None or keep(X, Y):
                p = make(X, Y, r)
                if p is not None and part.fits(p, room): part.cut(p)
            x += step
        y += step * .8; j += 1


def curl(x, y, r, a, turns=1.35, w=.010):
    """A lock of wool, as a spiral line."""
    n = 26; p = skia.Path()
    for i in range(n + 1):
        t = i / n; q = r * (1 - .82 * t); g = a + t * turns * 2 * math.pi
        (p.moveTo if i == 0 else p.lineTo)(x + q * math.cos(g), y + q * math.sin(g))
    return p


def fleece(name, dark=False, lamb=False, ram=False):
    """The woolly body: a scalloped cloud with spiral locks."""
    s = Part(name, (-.66, -.46, .66, .42)); r = random.Random(len(name) * 7 + 3)
    pts = []; n = 15 if not lamb else 12
    for i in range(n):
        a = 2 * math.pi * i / n; k = 1 + .10 * math.cos(2 * a)
        pts.append((.505 * math.cos(a) * k, .315 * math.sin(a) + (.02 if math.sin(a) > 0 else -.02 * math.cos(a))))
    core = smooth(pts); s.body(core)
    for i, (x, y) in enumerate(pts): s.body(oval(x * .93, y * .92, .093 + .016 * math.sin(i * 2.3)))
    s.base = (92, 58, 58) if dark else (255, 240, 206) if not ram else (238, 206, 150)
    if not dark:
        s.dye(oval(0, .30, .62, .20), (226, 178, 112), .07, .62)
        s.dye(oval(-.46, -.02, .2, .28), (236, 196, 134), .07, .5)
    else: s.dye(oval(.05, -.25, .5, .16), (150, 98, 82), .07, .7)
    line = (124, 78, 44) if not dark else (24, 12, 20)
    # Locks in offset rows.
    spots = [(-.36, -.17), (-.15, -.22), (.07, -.225), (.28, -.17), (-.45, .0), (-.25, -.02), (-.03, -.03), (.18, -.02), (.39, .0), (-.34, .16), (-.13, .17), (.08, .165), (.29, .15)]
    for i, (x, y) in enumerate(spots):
        R = .088 + .012 * r.random(); a = r.uniform(0, 6.28); s.ink(curl(x, y, R, a, 1.3), .0125, colour=line)
        c = crescent(R * 1.16, .024, a + 2.2, a + 3.9)
        c = place(c, x, y)
        if s.fits(c, .004): s.cut(c)
    return s


def sheephead(name, dark=False, lamb=False):
    """Head and neck; the joint is where the neck leaves the wool."""
    s = Part(name, (-.16, -.27, .40, .20)); skin = (74, 42, 36) if not dark else (216, 168, 104)
    face = smooth([(-.10, -.06), (-.02, -.15), (.08, -.175), (.17, -.135), (.265, -.045), (.335, .025), (.345, .07), (.31, .105), (.235, .10), (.14, .085), (.04, .10), (-.06, .11), (-.12, .04)])
    s.body(face); s.base = skin; s.mottle = .1
    wool = smooth([(-.12, -.08), (-.07, -.17), (.0, -.215), (.085, -.21), (.125, -.155), (.07, -.10), (.02, -.05), (.0, .05), (-.05, .12), (-.12, .06)])
    s.body(wool); s.dye(wool, (255, 238, 200) if not dark else (92, 58, 58), .003)
    s.ink(curl(.03, -.155, .042, 1, 1.2), .010, colour=(124, 78, 44)); s.ink(curl(-.055, -.05, .045, 3, 1.2), .010, colour=(124, 78, 44))
    s.dye(oval(.33, .06, .07, .06), tuple(min(255, int(c * 1.5 + 20)) for c in skin), .02, .7)
    e = smooth([(.095, -.045), (.13, -.078), (.175, -.062), (.185, -.035), (.14, -.022)])
    s.cut(e); s.over(oval(.147, -.050, .017))
    s.ink(smooth([(.315, .085), (.27, .072), (.235, .078)], False), .010, colour=(30, 14, 14) if not dark else (90, 50, 30))
    s.cut(oval(.318, .035, .010, .007))
    return s


def ear(name, base, inner=None, l=.17, w=.055, droop=0):
    s = Part(name, (-.03, -.09, l + .03, .09)); s.body(smooth([(-.012, -.018), (l * .45, -w), (l, -.004), (l * .5, w * .85), (-.012, .022)])); s.base = base; s.mottle = .1
    if inner: s.cut(place(leaf(l * .55, w * .45), l * .22, 0))
    return s


def limb(name, l, w0, w1, base, cut=True, scale=256, bow=0, sock=None):
    """A straight piece from the joint down to l, with room for the pins at both ends."""
    b = max(w0, w1) * 1.3 + abs(bow) + .03 + 0; s = Part(name, (-b, -w0 - .02, b, l + max(w1, .03) + .03), scale); s.base = base; s.mottle = .1
    s.body(smooth([(-w0, -.01), (-w0 * .5, -w0 * .95), (w0 * .5, -w0 * .95), (w0, -.01), ((w0 + w1) * .52 + bow, l * .5), (w1, l), (w1 * .5, l + w1 * .7), (-w1 * .5, l + w1 * .7), (-w1, l), (-(w0 + w1) * .48 + bow, l * .5)]))
    if sock: s.dye(oval(0, l, .1, .085), sock, .012)
    if cut:
        for i in range(3): s.cut(place(leaf(l * .16, w1 * .5), bow * .8, l * (.2 + i * .22), math.pi / 2))
    return s


def hoof(name, col, k=1):
    s = Part(name, (-.07, -.05, .09, .06)); s.body(smooth([(-.026 * k, -.032, 1), (.026 * k, -.032, 1), (.056 * k, .026, 1), (.012 * k, .032), (-.036 * k, .028, 1)])); s.base = col; s.ink(smooth([(.02 * k, -.01), (.012 * k, .028)], False), .006, colour=(110, 70, 50)); return s


def sheep(prefix, dark=False, lamb=False):
    skin = (74, 42, 36) if not dark else (206, 156, 92)
    return [fleece(prefix + '.body', dark, lamb), sheephead(prefix + '.head', dark, lamb), ear(prefix + '.ear', skin, True),
        limb(prefix + '.up', .20, .050, .036, skin, cut=False), limb(prefix + '.low', .21, .036, .024, skin, cut=False), hoof(prefix + '.foot', (28, 14, 16)),
        tail(prefix + '.tail', dark)]


def tail(name, dark):
    s = Part(name, (-.17, -.07, .05, .20)); s.body(smooth([(.02, -.04), (-.07, -.045), (-.125, .02), (-.13, .11), (-.09, .165), (-.045, .12), (-.02, .04)])); s.base = (92, 58, 58) if dark else (250, 226, 180)
    s.ink(curl(-.075, .03, .04, 0, 1.1), .010, colour=(124, 78, 44)); return s


# ---- Dogs --------------------------------------------------------------------------------------------------------------------

class Breed:
    def __init__(self, **k):
        self.coat = BLACK; self.under = CREAM; self.points = (190, 112, 48); self.fluff = 1; self.ears = 'semi'; self.tail = 'plume'; self.muzzle = 1; self.thick = 1; self.leg = 1; self.spots = 0; self.ruff = True; self.blaze = True
        self.sock = True; self.pattern = 'fur'
        self.__dict__.update(k)


def rough(pts, amount, r, step=.05):
    """A furry edge: swept locks of uneven length, each a curve out and a curve back."""
    path = smooth(pts); m = skia.PathMeasure(path, True); L = m.getLength(); k = max(5, int(L / (step * 1.5)))
    at = [0]
    for i in range(k): at.append(at[-1] + r.uniform(.6, 1.4))
    P = [m.getPosTan(L * a / at[-1] % L) for a in at[:-1]]; o = skia.Path(); o.moveTo(P[0][0].x(), P[0][0].y())
    for i in range(k):
        (p, t), (q, u) = P[i], P[(i + 1) % k]
        nx, ny = t.y(), -t.x(); d = math.hypot(q.x() - p.x(), q.y() - p.y())
        # Hair lies back and down.
        fwd = 1 if (-t.x() + .5 * t.y()) > 0 else -1; h = amount * r.uniform(.7, 1.7)
        mid = ((p.x() + q.x()) / 2 + nx * h * .75, (p.y() + q.y()) / 2 + ny * h * .75)
        tip = (mid[0] + t.x() * fwd * d * .42 + nx * h * .55, mid[1] + t.y() * fwd * d * .42 + ny * h * .55 + h * .2)
        if fwd > 0:
            o.quadTo(p.x() + nx * h * 1.1 + t.x() * d * .3, p.y() + ny * h * 1.1 + t.y() * d * .3, *tip); o.quadTo(q.x() + nx * h * .3 - t.x() * d * .05, q.y() + ny * h * .3 - t.y() * d * .05, q.x(), q.y())
        else:
            o.quadTo(p.x() + nx * h * .3 + t.x() * d * .05, p.y() + ny * h * .3 + t.y() * d * .05, *tip); o.quadTo(q.x() + nx * h * 1.1 - t.x() * d * .3, q.y() + ny * h * 1.1 - t.y() * d * .3, q.x(), q.y())
    o.close(); return skia.Op(o, path, skia.PathOp.kUnion_PathOp)


def wheel(s, x, y, R, turn=0, n=6):
    """The cut wheel that puppet makers put over a joint."""
    for i in range(n): s.cut(place(comma(R * .82, R * .26, .5), x + R * .26 * math.cos(turn + i * 2 * math.pi / n), y + R * .26 * math.sin(turn + i * 2 * math.pi / n), turn + i * 2 * math.pi / n))
    s.cut(oval(x, y, R * .10))


def fur(s, seed, flow, step=.085, l=.052, keep=None, w=.014):
    scatter(s, lambda x, y, r: place(comma(l * r.uniform(.75, 1.2), w), x, y, flow(x, y) + r.uniform(-.15, .15)), step, seed=seed, keep=keep, room=.008)


def dog(prefix, b):
    S = 330; r = random.Random(prefix); T = b.thick; F = .020 * b.fluff; parts = []; dark = sum(b.coat) < 330
    deep = tuple(int(c * .55) for c in b.coat)
    # Front half: chest, shoulder, ruff. The joint is the middle of the back line of the body.
    s = Part(prefix + '.front', (-.26, -.36, .50, .36), S); s.base = b.coat; s.mottle = .14
    pts = [(-.17, -.135), (.02, -.17 * T), (.18, -.215), (.315, -.225), (.385, -.12), (.375, .0), (.32, .13 * T), (.2, .205 * T), (.06, .185 * T), (-.08, .155 * T), (-.18, .115), (-.215, .0)]
    s.body(rough(pts, F, r) if b.fluff > .5 else smooth(pts))
    if b.ruff:
        q = rough([(.20, -.20), (.33, -.25), (.42, -.10), (.40, .05), (.33, .19), (.22, .235 * T), (.16, .13), (.21, .0)], F * 1.3, r, .045); s.body(q); s.dye(q, b.under, .004)
        for i in range(8): s.ink(place(comma(.075, .006), .245 + .05 * (i % 2) + .01 * i * .5, -.15 + .042 * i, 1.75), .006, colour=(150, 100, 60))
    keep = (lambda x, y: not q.contains(x, y) and not q.contains(x + .05, y)) if b.ruff else None
    if b.pattern == 'fur': fur(s, 3, lambda x, y: math.pi - .25 + y * 1.2, .068, .05, keep=keep)
    marks(s, b, 5, keep)
    wheel(s, .06, .045, .095, .3) if b.pattern != 'fur' else None
    parts.append(s)
    # Hind half.
    s = Part(prefix + '.back', (-.42, -.28, .22, .30), S); s.base = b.coat; s.mottle = .14
    pts = [(.15, -.135), (.02, -.155), (-.14, -.165 * T), (-.27, -.13), (-.345, -.03), (-.33, .09), (-.24, .165 * T), (-.10, .125), (.06, .105), (.16, .11), (.185, .0)]
    s.body(rough(pts, F, r) if b.fluff > .5 else smooth(pts))
    if b.pattern == 'fur': fur(s, 4, lambda x, y: math.pi - .2 + y, .068, .05)
    marks(s, b, 6, None)
    parts.append(s)
    # Head: long level muzzle, a stop, the skull; the joint at the nape.
    m = b.muzzle; s = Part(prefix + '.head', (-.17, -.25, .27 + .16 * m, .20), S); s.base = b.coat; s.mottle = .1; X = .20 + .19 * m
    s.body(smooth([(-.13, -.05), (-.07, -.145), (.04, -.18), (.135, -.155), (.19, -.092), (X - .05, -.066), (X - .005, -.052), (X + .012, -.012), (X - .012, .026), (X - .07, .042), (.17, .078), (.08, .118), (-.03, .135), (-.12, .08)]))
    if b.fluff > .5: s.body(rough([(-.13, -.05), (-.06, -.10), (.03, -.02), (.06, .10), (-.03, .145), (-.12, .09)], .016 * b.fluff, r, .05))
    snout = smooth([(.185, -.12), (X - .06, -.085), (X + .03, -.07), (X + .03, .05), (X - .08, .06), (.17, .105), (.125, .035), (.165, -.035)])
    s.dye(snout, b.under if b.blaze else b.points, .006)
    if b.blaze: s.dye(smooth([(.03, -.22), (.11, -.20), (.215, -.10), (.20, -.055), (.135, -.118), (.05, -.15)]), b.under, .005)
    s.dye(oval(.095, -.115, .026, .015, -.35), b.points if not b.blaze or dark else b.under, .004)
    s.dye(oval(.085, .085, .085, .042, -.35), b.points, .010, .95)
    s.cut(smooth([(.082, -.058), (.112, -.094), (.158, -.088), (.176, -.060), (.13, -.040)])); s.over(oval(.137, -.068, .020, .0215)); s.over(oval(.143, -.076, .0055), LIGHT)
    s.ink(smooth([(X - .012, .012), (X - .06, .016), (.20, .032), (.165, .056)], False), .009)
    s.ink(smooth([(X - .032, -.062), (X + .004, -.056), (X + .014, -.022), (X - .018, -.012)]), fill=True)
    for i in range(3): s.ink(oval(X - .075 - .022 * i, -.012 + .012 * (i % 2), .0035), fill=True)
    if b.fluff > .5 and dark: fur(s, 9, lambda x, y: math.pi - .6, .055, .038, keep=lambda x, y: x < .06, w=.012)
    parts.append(s)
    s = Part(prefix + '.jaw', (-.04, -.04, X - .02, .10), S); q = X - .155; s.body(smooth([(-.02, -.018), (.08, -.006), (q - .01, -.012), (q + .004, .006), (q - .03, .026), (.05, .042), (.0, .038)])); s.base = b.under if b.blaze else b.points; s.mottle = .1
    s.dye(smooth([(.03, -.02), (q - .02, -.02), (q - .04, .006), (.04, .010)]), (206, 72, 60), .003); parts.append(s)
    # Ear, the joint at its root, pointing up.
    s = Part(prefix + '.ear', (-.13, -.24, .13, .15), S); s.base = deep if dark else tuple(int(c * .8) for c in b.coat); s.mottle = .1
    if b.ears == 'prick': s.body(smooth([(-.055, .02), (-.05, -.10), (.0, -.215, 1), (.045, -.10), (.055, .02)])); s.cut(smooth([(-.022, -.02), (-.018, -.09), (.002, -.15, 1), (.022, -.08), (.022, -.02)]))
    elif b.ears == 'big': s.body(smooth([(-.065, .02), (-.075, -.12), (-.01, -.225), (.05, -.12), (.06, .02)])); s.cut(smooth([(-.03, -.02), (-.035, -.11), (-.008, -.17), (.024, -.10), (.026, -.02)]))
    elif b.ears == 'drop': s.body(smooth([(-.05, -.03), (.02, -.05), (.06, .0), (.055, .08), (.01, .135), (-.045, .09), (-.075, .02)]))
    else: s.body(smooth([(-.055, .02), (-.05, -.09), (-.01, -.135), (.05, -.12), (.10, -.045), (.06, -.05), (.045, .02)])); s.cut(place(leaf(.05, .014), -.018, -.02, -1.45))
    parts.append(s)
    # Legs.
    L = b.leg; sock = b.under if b.sock else b.coat
    s = Part(prefix + '.paw', (-.06, -.09, .12, .05), S); s.body(smooth([(-.030, -.05), (.026, -.055), (.072, -.008), (.078, .022), (.0, .028), (-.036, .02)])); s.base = sock; s.mottle = .1
    for x in (.052, .028): s.ink(smooth([(x, .022), (x - .005, .004)], False), .006)
    parts.append(s)
    s = limb(prefix + '.foreup', .215 * L, .078 * T, .042, b.coat, cut=False, scale=S)
    if b.pattern == 'fur': fur(s, 7, lambda x, y: math.pi / 2 + .3, .07, .045)
    parts.append(s); parts.append(limb(prefix + '.forelow', .215 * L, .043, .028, b.coat if not b.sock else tuple((a + c) // 2 for a, c in zip(b.coat, b.points)), cut=False, scale=S, sock=sock))
    s = limb(prefix + '.hindup', .22 * L, .115 * T, .046, b.coat, cut=False, scale=S)
    wheel(s, 0, .0, .088, .2)
    if b.pattern == 'fur': fur(s, 8, lambda x, y: math.pi / 2 + .5, .075, .045)
    parts.append(s); parts.append(limb(prefix + '.hindlow', .245 * L, .047, .027, b.coat if not b.sock else tuple((a + c) // 2 for a, c in zip(b.coat, b.points)), cut=False, scale=S, bow=-.022, sock=sock))
    s = Part(prefix + '.tail', (-.52, -.16, .06, .22), S); s.base = b.coat; s.mottle = .12
    if b.tail == 'plume':
        s.body(rough([(.02, -.035), (-.10, -.05), (-.24, -.03), (-.36, -.03), (-.47, -.075), (-.45, .03), (-.36, .095), (-.24, .105), (-.12, .065), (.02, .035)], F * 1.2, r, .06)); s.dye(oval(-.45, -.03, .085, .11), b.under, .012)
        if dark: fur(s, 10, lambda x, y: math.pi - .1, .07, .05, keep=lambda x, y: x > -.36)
    elif b.tail == 'stump': s.body(rough([(.02, -.05), (-.06, -.07), (-.11, -.01), (-.07, .05), (.02, .05)], F, r, .04))
    else: s.body(smooth([(.02, -.03), (-.14, -.035), (-.28, -.055), (-.42, -.125), (-.45, -.11), (-.33, -.01), (-.16, .022), (.02, .03)]))
    parts.append(s)
    return parts


def marks(s, b, seed, keep):
    r = random.Random(seed)
    if b.pattern == 'speckle': scatter(s, lambda x, y, r: oval(x, y, r.uniform(.008, .017)), .055, seed=seed, jitter=.4, keep=keep, room=.006)
    if b.pattern == 'diamond': scatter(s, lambda x, y, r: place(poly((0, -.022), (.014, 0), (0, .022), (-.014, 0)), x, y), .075, jitter=.04, seed=seed, keep=keep, room=.006)
    if b.pattern == 'locks':
        for i in range(60):
            x, y = r.uniform(s.box[0], s.box[2]), r.uniform(s.box[1], s.box[3])
            if s.shape.contains(x, y) and s.shape.contains(x - .08, y + .05) and (keep is None or keep(x, y)): s.ink(smooth([(x, y), (x - .03, y + .035), (x - .075, y + .04)], False), .008, colour=tuple(int(c * .4) for c in b.coat))
    if b.pattern == 'scroll':
        scatter(s, lambda x, y, r: place(crescent(.032, .013, -1.7, 1.7), x, y, math.pi * .75), .088, jitter=.05, seed=seed, keep=keep, room=.004)


BREEDS = [
    ('collie', Breed()),
    ('pup', Breed(coat=(206, 118, 44), under=(255, 238, 204), points=(255, 238, 204), ears='big', tail='stump', leg=.62, fluff=.8, thick=1.02, pattern='fur', muzzle=.75)),
    ('kelpie', Breed(coat=(134, 50, 30), points=(226, 150, 66), ears='prick', tail='whip', fluff=0, ruff=False, blaze=False, sock=False, pattern='diamond', thick=.95)),
    ('shag', Breed(coat=(134, 138, 158), under=(255, 244, 222), points=(210, 200, 190), ears='drop', tail='stump', fluff=2.1, pattern='locks', thick=1.18, muzzle=.7)),
    ('heeler', Breed(coat=(56, 70, 120), under=(230, 190, 130), points=(206, 128, 56), ears='prick', tail='whip', fluff=.6, ruff=False, blaze=False, pattern='speckle', thick=1.15, leg=.88, muzzle=.8)),
    ('swift', Breed(coat=(228, 178, 96), under=(255, 240, 208), points=(150, 80, 40), ears='drop', tail='plume', fluff=.4, ruff=False, blaze=False, sock=False, pattern='scroll', thick=.82, leg=1.14, muzzle=1.3)),
    ('bear', Breed(coat=(250, 232, 196), under=(255, 246, 224), points=(220, 170, 110), ears='drop', tail='plume', fluff=1.7, blaze=False, pattern='locks', thick=1.3, leg=1.02, muzzle=.9)),
]


WOLF = Breed(coat=(70, 62, 98), under=(176, 160, 176), points=(120, 100, 130), ears='prick', tail='plume', fluff=1.6, thick=.98, leg=1.12, muzzle=1.2, ruff=False, blaze=False, sock=False, pattern='fur')


def wolf():
    P = {p.name: p for p in dog('wolf', WOLF)}
    h = P['wolf.head']; h.late = [(oval(.138, -.066, .012, .021), INK)]; h.dyes.append((oval(.13, -.07, .06, .04), (196, 84, 40), .01, .9))
    j = P['wolf.jaw']
    for i in range(4): j.body(poly((.09 + .045 * i, -.004), (.105 + .045 * i, -.036), (.12 + .045 * i, -.004)))
    for i in range(4): j.dye(poly((.085 + .045 * i, -.004), (.105 + .045 * i, -.04), (.125 + .045 * i, -.004)), (255, 246, 220), .001)
    return list(P.values())


def horn(name, big):
    """Curled for the ram, swept for the goat; the joint at its root."""
    s = Part(name, (-.30, -.26, .16, .24) if big else (-.30, -.30, .06, .06)); s.base = (196, 132, 66); r0, n = .135, 30; o, q = [], []
    if big:
        for i in range(n + 1):
            t = i / n; g = -1.5 - t * 5.4; r = r0 * (1 - .52 * t); w = .062 * (1 - .88 * t); cx, cy = -.045, .045
            o.append((cx + (r + w) * math.cos(g), cy + (r + w) * math.sin(g))); q.append((cx + (r - w) * math.cos(g), cy + (r - w) * math.sin(g)))
    else:
        for i in range(n + 1):
            t = i / n; g = -.15 - t * 1.5; w = .032 * (1 - .9 * t); r = .25; cx, cy = -.25, .0
            o.append((cx + (r + w) * math.cos(g), cy + (r + w) * math.sin(g))); q.append((cx + (r - w) * math.cos(g), cy + (r - w) * math.sin(g)))
    s.body(poly(*(o + q[::-1])))
    for i in range(2, n - 2, 2): s.ink(smooth([o[i], q[i]], False), .009, colour=(104, 58, 34))
    return s


def ram():
    P = sheep('ram')
    P[0] = fleece('ram.body', ram=True); P[1].name = 'ram.head'; P[1].dyes[0] = (P[1].dyes[0][0], (238, 206, 150), .003, 1)
    return P + [horn('ram.horn', True)]


def goat():
    col, patch = (232, 196, 150), (138, 66, 40); r = random.Random(4)
    s = Part('goat.body', (-.60, -.36, .60, .38)); s.base = col
    s.body(rough([(-.44, -.17), (-.2, -.20), (.1, -.17), (.36, -.22), (.47, -.08), (.40, .10), (.18, .17), (-.1, .20), (-.36, .14), (-.50, .0)], .03, r, .07))
    s.dye(smooth([(-.6, -.3), (-.12, -.32), (-.06, -.05), (-.2, .1), (-.38, .05), (-.6, .2)]), patch, .008); s.dye(smooth([(.22, -.05), (.34, .02), (.30, .2), (.1, .24), (.08, .08)]), patch, .008)
    scatter(s, lambda x, y, r: place(comma(.055, .012), x, y, math.pi - .6), .1, seed=5)
    h = Part('goat.head', (-.17, -.26, .40, .30)); h.base = col
    h.body(smooth([(-.13, .02), (-.08, -.10), (.02, -.165), (.11, -.15), (.18, -.09), (.29, .0), (.33, .055), (.30, .10), (.2, .095), (.11, .08), (.02, .13), (-.08, .17), (-.14, .12)]))
    h.body(smooth([(.17, .08), (.26, .09), (.235, .19), (.19, .275), (.175, .18)])); h.dye(smooth([(.0, -.2), (.1, -.18), (.32, .02), (.3, .06), (.12, -.04), (.02, -.09)]), patch, .006)
    h.cut(smooth([(.09, -.05), (.12, -.082), (.165, -.07), (.175, -.045), (.13, -.03)])); h.over(poly((.118, -.064), (.152, -.064), (.152, -.048), (.118, -.048)))
    h.ink(smooth([(.31, .078), (.25, .066), (.21, .07)], False), .009); h.over(oval(.305, .03, .008, .006))
    for i in range(3): h.ink(smooth([(.20 + .016 * i, .11), (.195 + .01 * i, .20)], False), .006, colour=(140, 90, 50))
    t = Part('goat.tail', (-.15, -.17, .05, .05)); t.base = patch; t.body(smooth([(.02, .02), (-.05, .01), (-.11, -.07), (-.12, -.14, 1), (-.05, -.10), (.02, -.03)]))
    return [s, h, ear('goat.ear', patch, True, .16, .04), limb('goat.up', .24, .055, .034, col, cut=False), limb('goat.low', .24, .034, .022, patch, cut=False), hoof('goat.foot', (40, 22, 20)), t, horn('goat.horn', False)]


def goose():
    s = Part('goose.body', (-.50, -.30, .42, .32)); s.base = (255, 246, 222)
    s.body(smooth([(-.46, -.17, 1), (-.28, -.13), (-.05, -.20), (.18, -.19), (.32, -.08), (.33, .07), (.2, .20), (-.02, .235), (-.22, .16), (-.36, .0)])); s.dye(oval(0, .22, .4, .13), (222, 180, 120), .05, .7)
    scatter(s, lambda x, y, r: place(crescent(.03, .012, -1.4, 1.4), x, y, .3), .085, seed=2, keep=lambda x, y: x > .1)
    w = Part('goose.wing', (-.42, -.14, .16, .20)); w.base = (232, 206, 160); w.body(smooth([(.12, -.02), (.02, -.10), (-.14, -.09), (-.37, -.07, 1), (-.28, .0), (-.34, .03, 1), (-.22, .07), (-.26, .11, 1), (-.08, .13), (.08, .09)]))
    for i in range(3):
        for k in range(4): w.cut(place(leaf(.075, .014), .02 - .085 * k, -.045 + .05 * i, math.pi))
    n = Part('goose.neck', (-.10, -.50, .16, .10)); n.base = (255, 246, 222); n.body(smooth([(-.075, .06), (-.055, -.08), (.0, -.20), (.0, -.32), (-.01, -.43), (.05, -.48), (.105, -.43), (.085, -.32), (.09, -.18), (.10, -.03), (.075, .07)])); n.dye(oval(-.04, -.05, .05, .15), (222, 180, 120), .02, .6)
    n.cut(*[place(crescent(.022, .009, -1.4, 1.4), .035, -.08 - .06 * i, -1.3) for i in range(4)])
    h = Part('goose.head', (-.10, -.12, .26, .10)); h.base = (255, 246, 222); h.body(smooth([(-.07, .02), (-.04, -.075), (.04, -.09), (.095, -.045), (.10, .02), (.03, .065), (-.04, .06)])); b = smooth([(.08, -.045), (.15, -.028), (.225, .005), (.215, .03), (.13, .035), (.08, .03)]); h.body(b); h.dye(b, (214, 104, 36), .003); h.ink(smooth([(.215, .014), (.1, .008)], False), .006)
    h.over(oval(.045, -.03, .017)); h.over(oval(.05, -.036, .005), LIGHT)
    leg = limb('goose.up', .10, .030, .02, (204, 96, 34), cut=False); low = limb('goose.low', .10, .02, .015, (204, 96, 34), cut=False)
    f = Part('goose.foot', (-.06, -.04, .13, .05)); f.base = (204, 96, 34); f.body(smooth([(-.03, .015, 1), (-.01, -.025), (.03, -.012), (.10, .012, 1), (.075, .03, 1), (.03, .024), (-.01, .03, 1)]))
    return [s, w, n, h, leg, low, f]


def shepherd():
    """The old shepherd at the gate: cloak, long moustache, tall felt hat, lantern and crook. Units are the same as the sheep's."""
    S = 256; cloth = (134, 46, 34); trim = (226, 158, 60)
    c = Part('man.cloak', (-.52, -.12, .50, 1.12), S); c.base = cloth
    c.body(smooth([(-.13, -.05), (.0, -.09), (.13, -.05), (.25, .12), (.33, .45), (.42, .98, 1), (.2, 1.03), (-.05, 1.0), (-.28, 1.05), (-.46, 1.0, 1), (-.36, .5), (-.25, .12)]))
    hem = smooth([(-.6, .90), (-.28, .95), (-.05, .89), (.2, .93), (.55, .88), (.55, 1.15), (-.6, 1.15)]); c.dye(hem, trim, .003)
    for i in range(8): c.cut(place(poly((0, -.035), (.024, 0), (0, .035), (-.024, 0)), -.35 + .1 * i, .975 - .012 * math.sin(i)))
    c.dye(smooth([(.02, -.09), (.12, -.05), (.10, .5), (.14, .95), (.03, .95), (.02, .5)]), INDIGO, .004)
    for i in range(7): c.cut(oval(.075 + .006 * i, .05 + .125 * i, .014))
    for i in range(3):
        for k in range(4): c.cut(place(comma(.10, .02, .45), -.12 - .055 * i - .02 * k, .18 + .17 * k, 1.75 + .12 * i))
    wheel(c, -.03, .12, .05)
    h = Part('man.head', (-.26, -.46, .32, .22), S); h.base = (232, 166, 104)
    h.body(smooth([(-.09, .10), (-.12, -.05), (-.10, -.16), (.10, -.17), (.13, -.09), (.145, -.055), (.215, .0), (.205, .03), (.15, .035), (.155, .07), (.135, .13), (.06, .16), (.0, .12), (-.02, .19), (-.10, .18)]))
    hat = smooth([(-.19, -.13), (-.13, -.17), (-.115, -.30), (-.08, -.42), (.03, -.44), (.085, -.38), (.11, -.24), (.135, -.17), (.22, -.135), (.21, -.10), (.0, -.13), (-.18, -.095)]); h.body(hat); h.dye(hat, (88, 60, 44), .003); h.dye(smooth([(-.14, -.23), (.12, -.225), (.14, -.165), (-.14, -.17)]), trim, .003)
    for i in range(6): h.cut(place(poly((0, -.016), (.012, 0), (0, .016), (-.012, 0)), -.10 + .04 * i, -.197))
    mou = smooth([(.17, .035), (.12, .025), (.05, .055), (-.02, .13, 1), (.05, .12), (.11, .085), (.165, .07), (.215, .10, 1)]); h.body(mou); h.dye(mou, (255, 242, 214), .002); h.ink(mou, .007)
    beard = smooth([(.05, .13), (.14, .12), (.13, .19), (.06, .215, 1), (.03, .17)]); h.body(beard); h.dye(beard, (255, 242, 214), .003)
    h.cut(smooth([(.045, -.055), (.075, -.082), (.115, -.07), (.125, -.05), (.08, -.038)])); h.over(oval(.095, -.060, .0135)); h.ink(smooth([(.03, -.095), (.08, -.118), (.135, -.10)], False), .014, colour=(250, 238, 214)); h.ink(crescent(.036, .010, 1.7, 4.4) if 0 else smooth([(-.035, -.05), (-.062, -.03), (-.045, .015), (-.02, .0)], False), .010)
    u = limb('man.up', .27, .068, .048, cloth, scale=S); l = limb('man.low', .24, .046, .030, (238, 214, 170), cut=False, scale=S); l.dye(oval(0, .0, .08, .10), cloth, .01)
    hand = Part('man.hand', (-.06, -.05, .09, .12), S); hand.base = (232, 166, 104); hand.body(smooth([(-.03, -.025), (.028, -.025), (.045, .03), (.03, .075), (-.012, .085), (-.036, .04)])); hand.ink(smooth([(.04, .03), (.004, .035)], False), .006); hand.ink(smooth([(.036, .052), (.002, .057)], False), .006)
    boot = Part('man.boot', (-.08, -.14, .19, .06), S); boot.base = (70, 38, 30); boot.body(smooth([(-.05, -.12), (.045, -.12), (.055, -.04), (.13, -.02), (.165, .02), (.12, .035), (-.05, .035)])); boot.cut(oval(.0, -.075, .012), oval(.02, -.045, .01))
    crook = Part('man.crook', (-.10, -.98, .20, .82), S); p = smooth([(.0, .78), (.0, -.6), (.01, -.80), (.07, -.90), (.14, -.86), (.145, -.77), (.10, -.735)], False); q = skia.Path(); skia.Paint(Style=skia.Paint.kStroke_Style, StrokeWidth=.036, StrokeCap=skia.Paint.kRound_Cap).getFillPath(p, q); crook.body(skia.Simplify(q)); crook.base = (150, 92, 48)
    return [c, h, u, l, hand, boot, crook]


def lantern(name, lit=1, S=256, gold=False):
    """Pierced paper lantern hanging from its joint at the top."""
    s = Part(name, (-.24, -.04, .24, .62), S); s.body(oval(0, .015, .024)); s.body(poly((-.012, .02), (.012, .02), (.012, .10), (-.012, .10)))
    s.body(smooth([(-.09, .09), (.09, .09), (.16, .16), (.19, .28), (.155, .41), (.09, .46), (-.09, .46), (-.155, .41), (-.19, .28), (-.16, .16)])); s.base = {0: (120, 84, 72), 1: (255, 196, 92), 2: (255, 226, 130)}[lit if not gold else 2]
    if lit: s.dye(oval(0, .30, .12, .14), (255, 238, 170), .05, .9)
    cap = smooth([(-.10, .075), (.10, .075), (.115, .115), (-.115, .115)]); s.body(cap); s.dye(cap, RED if lit else (74, 44, 44), .002); foot = smooth([(-.10, .44), (.10, .44), (.085, .485), (-.085, .485)]); s.body(foot); s.dye(foot, RED if lit else (74, 44, 44), .002)
    for x in (-.05, 0, .05): s.body(poly((x - .007, .48), (x + .007, .48), (x + .004, .59), (x - .004, .59)))
    for x in (-.11, -.04, .04, .11): s.ink(smooth([(x * .8, .115), (x * 1.55, .28), (x * .8, .445)], False), .008, colour=(150, 70, 36) if lit else (60, 36, 40))
    if lit:
        for i in range(5): s.cut(place(comma(.055, .017, .4), 0 + .032 * math.cos(i * 1.2566), .28 + .032 * math.sin(i * 1.2566), i * 1.2566))
    if gold:
        for i in range(10): s.cut(oval(.125 * math.cos(i * .6283) , .28 + .125 * math.sin(i * .6283), .010))
    return s


# ---- What dogs wear at the neck, and what the flock wears ------------------------------------------------------------------------

def neckwear():
    """The joint is the middle of the neck; the ruff lies to the lower left of the head."""
    S = 330; out = []
    band = smooth([(-.12, -.13), (-.05, -.155), (.06, -.05), (.15, .06), (.14, .12), (.07, .11), (-.03, .0)])
    def new(i, col, box=(-.22, -.24, .30, .40)):
        s = Part('neck.%d' % i, box, S); s.base = col; s.mottle = .1; out.append(s); return s
    def kerchief(i, col, pat):
        s = new(i, col); s.body(band); s.body(smooth([(-.02, -.04), (.13, .04), (.18, .12), (.14, .30, 1), (.03, .20), (-.05, .08)])); pat(s)
    dots = lambda s: scatter(s, lambda x, y, r: oval(x, y, .011), .06, seed=1)
    kerchief(0, RED, dots)
    kerchief(1, INDIGO, lambda s: scatter(s, lambda x, y, r: place(poly((0, -.018), (.012, 0), (0, .018), (-.012, 0)), x, y), .058, seed=1, jitter=.03))
    s = new(2, (150, 88, 40)); s.body(band); [s.cut(oval(-.06 + .036 * i, -.10 + .040 * i, .009)) for i in range(5)]
    bell = smooth([(.085, .10), (.13, .09), (.165, .13), (.185, .20), (.20, .225), (.05, .235), (.062, .20), (.065, .14)]); s.body(bell); s.dye(bell, (246, 196, 72), .002); s.body(oval(.125, .245, .02)); s.ink(smooth([(.06, .205), (.19, .197)], False), .008)
    s = new(3, (255, 246, 224)); s.body(band)
    for i in range(7): s.body(oval(-.085 + .035 * i, -.10 + .036 * i, .052))
    for i in range(7): s.cut(oval(-.085 + .035 * i + .018, -.10 + .036 * i - .018, .010), oval(-.085 + .035 * i - .022, -.10 + .036 * i + .022, .010)); s.ink(oval(-.085 + .035 * i, -.10 + .036 * i, .020), .006, colour=(180, 120, 60))
    s = new(4, (74, 110, 56)); s.body(band)
    for i in range(6):
        x, y = -.085 + .042 * i, -.105 + .043 * i; col = [(214, 60, 48), (250, 196, 76), (224, 110, 130)][i % 3]
        for k in range(5): f = place(leaf(.052, .024), x, y, k * 1.2566 + i); s.body(f); s.dye(f, col, .001)
        s.cut(oval(x, y, .010))
    s = new(5, (70, 128, 116)); s.body(smooth([(-.14, -.13), (-.05, -.18), (.08, -.05), (.18, .07), (.15, .15), (.06, .13), (-.05, .0)])); s.body(smooth([(.05, .05), (.14, .06), (.11, .20), (.12, .36, 1), (.01, .36, 1), (.02, .2)]))
    for i in range(4): st = poly((-.02 + 0, .16 + .055 * i), (.16, .16 + .055 * i), (.16, .185 + .055 * i), (-.02, .185 + .055 * i)); s.dye(st, (250, 220, 150), .002)
    for i in range(4): st = place(poly((-.012, -.09), (.012, -.09), (.012, .09), (-.012, .09)), -.07 + .06 * i, -.09 + .06 * i, .75); s.dye(st, (250, 220, 150), .002)
    s = new(6, (120, 48, 92)); s.body(band)
    for i in range(6):
        x, y = -.075 + .042 * i, -.055 + .043 * i; s.body(poly((x - .006, y), (x + .006, y), (x + .006, y + .06), (x - .006, y + .06))); t = smooth([(x - .012, y + .05), (x + .012, y + .05), (x + .020, y + .115), (x - .020, y + .115)]); s.body(t); s.dye(t, (240, 170, 60), .002)
    s = new(7, (96, 40, 40)); s.body(band); star = poly(*[((.075 if k % 2 == 0 else .034) * math.sin(k * math.pi / 5) + .13, -(.075 if k % 2 == 0 else .034) * math.cos(k * math.pi / 5) + .19) for k in range(10)]); s.body(star); s.dye(star, (250, 206, 84), .002); s.cut(oval(.13, .19, .016)); s.ink(star, .007)
    s = new(8, (216, 92, 110)); s.body(band)
    for q in (-1, 1): w = place(smooth([(0, 0), (.06, -.055), (.13, -.05), (.12, .0), (.13, .05), (.06, .045)]), .10, .10, .9 + (math.pi if q < 0 else 0)); s.body(w); s.cut(place(leaf(.05, .014), .10 + .045 * math.cos(.9 + (math.pi if q < 0 else 0)), .10 + .045 * math.sin(.9 + (math.pi if q < 0 else 0)), .9 + (math.pi if q < 0 else 0)))
    s.body(oval(.10, .10, .028)); s.ink(oval(.10, .10, .028), .007)
    s = new(9, (104, 66, 40)); s.body(band); k = lantern('x', 1); m = place(k.shape, .13, .08, 0, .46); s.body(m); s.dye(m, (255, 206, 100), .002); [s.cut(place(comma(.03, .010, .4), .13 + .018 * math.cos(i * 1.57), .21 + .018 * math.sin(i * 1.57), i * 1.57)) for i in range(4)]
    s = new(10, (222, 160, 50)); s.body(band); scatter(s, lambda x, y, r: place(crescent(.018, .009, -1.6, 1.6), x, y, 1.0), .042, seed=3, jitter=.05); moon = place(crescent(.085, .062, -2.0, 2.0), .10, .19, 1.57); s.body(moon); s.dye(moon, (255, 236, 170), .002); s.ink(moon, .006)
    return out


def flockwear():
    """Worn on the head (joint: top of the poll) or around the neck; tints are added in the game."""
    S = 256; out = []
    def new(i, col, box): s = Part('wear.%d' % i, box, S); s.base = col; s.mottle = .1; out.append(s); return s
    # 0 is bare. 1 bell
    s = new(1, (170, 60, 40), (-.16, -.14, .20, .26)); s.body(smooth([(-.10, -.10), (-.05, -.12), (.10, .06), (.08, .11), (.03, .09)])); b = smooth([(.045, .07), (.095, .07), (.125, .13), (.15, .175), (.0, .175), (.015, .13)]); s.body(b); s.dye(b, (248, 200, 80), .002); s.body(oval(.075, .185, .016))
    s = new(2, (90, 130, 70), (-.18, -.14, .18, .12))
    for i in range(7):
        x, y = -.10 + .034 * i, -.02 - .035 * math.sin(i / 6 * math.pi)
        for k in range(5): f = place(leaf(.042, .020), x, y, k * 1.2566 + i); s.body(f); s.dye(f, [(224, 70, 56), (255, 214, 96), (240, 130, 140)][i % 3], .001)
        s.over(oval(x, y, .009), (255, 240, 190))
    s = new(3, (62, 72, 128), (-.18, -.26, .20, .08)); s.body(smooth([(-.09, .02), (-.075, -.09), (.0, -.15), (.075, -.10), (.09, .02)])); s.body(oval(-.0, -.175, .036)); s.dye(oval(0, -.175, .036), (255, 240, 210), .002); r_ = smooth([(-.105, -.02), (.105, -.02), (.11, .035), (-.11, .035)]); s.body(r_); s.dye(r_, (255, 240, 210), .002); [s.cut(place(poly((0, -.016), (.012, 0), (0, .016), (-.012, 0)), -.045 + .045 * i, -.055)) for i in range(3)]
    s = new(4, (190, 48, 64), (-.18, -.16, .18, .14))
    for q in (-1, 1): s.body(place(smooth([(0, 0), (.05, -.05), (.12, -.055), (.105, .0), (.12, .055), (.05, .05)]), 0, -.03, 0 if q > 0 else math.pi)); s.cut(place(leaf(.05, .013), .045 * q, -.03, 0 if q > 0 else math.pi))
    s.body(oval(0, -.03, .026)); s.ink(oval(0, -.03, .026), .007)
    s = new(5, (236, 188, 98), (-.24, -.22, .24, .08)); s.body(smooth([(-.20, .0), (-.08, -.03), (-.07, -.11), (.0, -.15), (.07, -.11), (.08, -.03), (.20, .0), (.0, .035)])); s.ink(smooth([(-.08, -.03), (.0, -.012), (.08, -.03)], False), .022, colour=(170, 44, 36)); [s.ink(smooth([(x, .02), (x * .5, -.13)], False), .005, colour=(160, 100, 40)) for x in (-.06, -.02, .02, .06)]
    s = new(6, (244, 196, 70), (-.16, -.20, .16, .08)); s.body(poly((-.10, .02), (-.115, -.12), (-.055, -.05), (.0, -.155), (.055, -.05), (.115, -.12), (.10, .02))); [s.cut(oval(x, -.018, .012)) for x in (-.055, 0, .055)]; [s.body(oval(x, y, .016)) for x, y in ((-.115, -.125), (0, -.16), (.115, -.125))]
    s = new(7, (240, 222, 190), (-.20, -.14, .24, .26)); s.body(smooth([(-.12, -.10), (-.05, -.14), (.12, .06), (.09, .13), (.02, .10)])); s.body(smooth([(.02, .06), (.09, .06), (.10, .23, 1), (.02, .23, 1)])); [s.dye(place(poly((-.012, -.09), (.012, -.09), (.012, .09), (-.012, .09)), -.05 + .05 * i, -.06 + .055 * i, .75), (180, 50, 44), .002) for i in range(4)]; [s.dye(poly((0, .12 + .05 * i), (.12, .12 + .05 * i), (.12, .14 + .05 * i), (0, .14 + .05 * i)), (180, 50, 44), .002) for i in range(2)]
    s = new(8, (255, 214, 110), (-.14, -.24, .14, .06)); s.body(oval(0, -.09, .085)); s.body(poly((-.02, -.02), (.02, -.02), (.02, .03), (-.02, .03))); [s.cut(place(comma(.05, .017, .4), .03 * math.cos(i * 1.2566), -.09 + .03 * math.sin(i * 1.2566), i * 1.2566)) for i in range(5)]
    return out
