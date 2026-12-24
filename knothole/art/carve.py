"""Carves the players: the person's beaver and sixteen rivals. Usage: carve.py assets/figures.bin (needs scikit-image and
fast-simplification)

Each figure is put together from pieces, one for every colour of wood. A piece is modelled as soft shapes melted together, turned
into a net and then cut down to a few hundred flat facets, which is what a knife leaves on limewood. Figures are one unit tall,
stand at the origin and look along z. Every point follows one or two joints (see core/src/knot/gfx/Figure.java).
"""
import struct, sys, zlib
import numpy as np
from concurrent.futures import ProcessPoolExecutor
from skimage.measure import marching_cubes
import fast_simplification

PELVIS, CHEST, HEAD, UARM_L, FARM_L, HAND_L, UARM_R, FARM_R, HAND_R, THIGH_L, SHIN_L, FOOT_L, THIGH_R, SHIN_R, FOOT_R, TAIL = range(16)
# Joints at rest, left being +x. The arms hang half out, so that sleeves and sides stay apart.
SH, EL, WR = np.array((.112, .625, 0)), np.array((.205, .515, 0)), np.array((.297, .405, 0))
HIP, KNEE, ANK = np.array((.066, .355, 0)), np.array((.074, .205, .006)), np.array((.078, .052, -.004))
JOINT = {PELVIS: (0, .39, 0), CHEST: (0, .50, 0), HEAD: (0, .685, 0), UARM_L: SH, FARM_L: EL, HAND_L: WR, THIGH_L: HIP, SHIN_L: KNEE, FOOT_L: ANK, TAIL: (0, .37, -.08)}
MIR = {UARM_L: UARM_R, FARM_L: FARM_R, HAND_L: HAND_R, THIGH_L: THIGH_R, SHIN_L: SHIN_R, FOOT_L: FOOT_R}
for a, b in MIR.items(): JOINT[b] = np.array(JOINT[a]) * (-1, 1, 1)

H0, HS = np.array((0, .80, .012)), .128      # middle and size of the head

EBONY, WALNUT, CHERRY, OAK, MAPLE, HOLLY = (.13, .115, .11), (.36, .22, .13), (.62, .33, .18), (.68, .48, .27), (.86, .70, .47), (.95, .89, .76)
PADAUK, SATIN, ROSE, TEAL, JADE, BRASS, CORAL, BLUE = (.68, .22, .10), (.88, .62, .28), (.84, .52, .44), (.16, .42, .42), (.36, .52, .28), (.86, .62, .26), (.86, .29, .15), (.18, .38, .60)


# ---- Soft shapes ---------------------------------------------------------------------------------------------------------------

def ell(c, r, rx=0, ry=0, rz=0):
    """A stretched ball, turned by degrees about x, y, z."""
    c, r = np.array(c, float), np.array(r if np.ndim(r) else (r, r, r), float)
    a, b, g = np.radians((rx, ry, rz))
    X = np.array([[1, 0, 0], [0, np.cos(a), -np.sin(a)], [0, np.sin(a), np.cos(a)]]); Y = np.array([[np.cos(b), 0, np.sin(b)], [0, 1, 0], [-np.sin(b), 0, np.cos(b)]]); Z = np.array([[np.cos(g), -np.sin(g), 0], [np.sin(g), np.cos(g), 0], [0, 0, 1]])
    R = Z @ Y @ X
    def f(p):
        q = (p - c) @ R; k0 = np.linalg.norm(q / r, axis=-1); k1 = np.linalg.norm(q / (r * r), axis=-1) + 1e-9
        return k0 * (k0 - 1) / k1
    m = R @ np.diag(r); e = np.linalg.norm(m, axis=1)
    f.lo, f.hi = c - e, c + e
    return f


def cone(a, b, ra, rb, flat=1.0):
    """A round bar from a to b; flat squeezes it from front to back."""
    a, b = np.array(a, float), np.array(b, float); d = b - a; L = d @ d
    def f(p):
        t = np.clip(((p - a) @ d) / L, 0, 1); q = p - a - t[..., None] * d
        if flat != 1: q = q * (1, 1, 1 / flat)
        return (np.linalg.norm(q, axis=-1) - (ra + (rb - ra) * t)) * min(flat, 1)
    m = max(ra, rb); f.lo, f.hi = np.minimum(a, b) - m, np.maximum(a, b) + m
    return f


def path(pts, rs, flat=1.0): return [cone(pts[i], pts[i + 1], rs[i], rs[i + 1], flat) for i in range(len(pts) - 1)]


def flip(f):
    def g(p): return f(p * (-1, 1, 1))
    g.lo, g.hi = np.array((-f.hi[0], f.lo[1], f.lo[2])), np.array((-f.lo[0], f.hi[1], f.hi[2]))
    return g


def both(fs): return list(fs) + [flip(f) for f in fs]


def melt(fs, k):
    def f(p):
        d = fs[0](p)
        for q in fs[1:]:
            e = q(p); h = np.clip(.5 + .5 * (e - d) / k, 0, 1); d = e + (d - e) * h - k * h * (1 - h)
        return d
    return f


class Piece:
    """One colour of wood. cut takes shapes away again; bones are the joints its points may follow."""
    def __init__(self, col, shapes, bones, faces=300, k=.02, wood=1, cut=(), smooth=0):
        self.col, self.shapes, self.bones, self.faces, self.k, self.wood, self.cut, self.smooth = col, shapes, bones, faces, k, wood, cut, smooth
        # Heads are measured in their own size.
        if bones == [HEAD]: self.k *= HS
        if not smooth: self.faces = int(faces * .72)
    def sdf(self, p):
        d = melt(self.shapes, self.k)(p)
        for c in self.cut: d = np.maximum(d, -c(p))
        return d


def hd(x, y, z): return H0 + HS * np.array((x, y, z))
def he(c, r, *turn): return ell(hd(*c), HS * np.array(r if np.ndim(r) else (r, r, r)), *turn)
def hc(a, b, ra, rb, flat=1.0): return cone(hd(*a), hd(*b), ra * HS, rb * HS, flat)
def hpath(pts, rs, flat=1.0): return [hc(pts[i], pts[i + 1], rs[i], rs[i + 1], flat) for i in range(len(pts) - 1)]


def eyes(x, y, z, r, iris=None, lid=None, look=(.25, .02, 1), pupil=.55):
    """Turned beads let into the head, with an ebony pupil and a holly glint."""
    o = []; d = np.array(look, float); d /= np.linalg.norm(d); c = np.array((x, y, z))
    o.append(Piece(EBONY, both([he(c - d * r * .12, r * 1.14)]), [HEAD], 200, .001, 0, smooth=1))
    if iris is not None: o.append(Piece(iris, both([he(c, r)]), [HEAD], 260, .001, 1, smooth=1))
    p = c + d * r * (1 - pupil * .62)
    if iris is not None: o.append(Piece(EBONY, both([he(p, r * pupil * .92)]), [HEAD], 200, .001, 0, smooth=1))
    q = c + d * r * 1.02 + np.array((.22, .36, 0)) * r
    g = he(q, r * .19); g2 = he(q * (-1, 1, 1) + np.array((.44, 0, 0)) * r, r * .19)
    o.append(Piece((1, .97, .9), [g, g2], [HEAD], 60, .001, 1, smooth=1))
    if lid is not None:
        o.append(Piece(lid, both([he(c + np.array((0, r * .30, -r * .10)), (r * 1.26, r * .98, r * 1.16), -14)]), [HEAD], 160, .001, 1, cut=both([he(c + np.array((0, -r * 1.02, r * .7)), (r * 2, r * 1.15, r * 2))])))
    return o


# ---- Heads: looking along z, the skull about one unit across ---------------------------------------------------------------------

def beaver():
    f = (.50, .29, .15)
    return [Piece(f, [he((0, .1, 0), (.92, .95, .88)), he((0, -.35, .1), (.86, .62, .75))] + both([he((.42, -.35, .35), (.42, .38, .38))]), [HEAD], 420, .12),
        Piece(f, both([he((.72, .82, -.05), (.27, .29, .15), 0, 20)]), [HEAD], 120, .02), Piece(CHERRY, both([he((.75, .82, .06), (.15, .17, .09), 0, 20)]), [HEAD], 50, .02),
        Piece(MAPLE, both([he((.25, -.32, .78), (.36, .28, .30))]), [HEAD], 200, .06), Piece(EBONY, [he((0, -.03, 1.0), (.25, .17, .16))], [HEAD], 110, .02, 0),
        Piece(HOLLY, both([he((.095, -.68, .86), (.095, .25, .07))]), [HEAD], 60, .004, smooth=1)] + eyes(.37, .20, .77, .135)


def hare():
    f = (.70, .49, .29)
    return [Piece(f, [he((0, 0, 0), (.72, .82, .80)), he((0, -.28, .42), (.52, .48, .50))], [HEAD], 360, .12),
        Piece(f, both(hpath([(.28, .6, -.1), (.42, 1.15, -.2), (.50, 1.75, -.32), (.50, 2.0, -.40)], [.15, .22, .17, .04], .6)), [HEAD], 200, .05),
        Piece(ROSE, both(hpath([(.29, .85, .0), (.41, 1.2, -.06), (.48, 1.68, -.2)], [.07, .13, .07], .4)), [HEAD], 80, .04),
        Piece(HOLLY, both([he((.18, -.38, .74), (.24, .22, .24))]) + [he((0, -.58, .55), (.3, .2, .3))], [HEAD], 150, .06), Piece(PADAUK, [he((0, -.20, .98), (.11, .08, .08))], [HEAD], 50, .01),
        Piece(HOLLY, both([he((.055, -.66, .86), (.055, .13, .05))]), [HEAD], 40, .003, smooth=1)] + eyes(.48, .12, .60, .17, SATIN, look=(.75, .05, 1))


def hedgehog():
    rng = np.random.RandomState(4); sp = []
    for i in range(64):
        y = 1 - 2 * (i + .5) / 64; a = i * 2.39996; r = np.sqrt(1 - y * y); d = np.array((r * np.cos(a), y, r * np.sin(a)))
        if d[2] > .42 or d[1] < -.72: continue
        c = np.array((0, .12, -.12)); sp.append(hc(c + d * .7, c + d * (1.28 + .12 * rng.rand()) + np.array((0, .06, -.14)), .17, .015))
    return [Piece(WALNUT, [he((0, .12, -.14), (.92, .92, .84))], [HEAD], 200, .05), Piece((.52, .33, .18), sp, [HEAD], 900, .004, 5),
        Piece(MAPLE, [he((0, -.08, .3), (.68, .66, .58)), he((0, -.24, .8), (.30, .27, .40))], [HEAD], 300, .14), Piece(CHERRY, both([he((.62, .42, .28), (.20, .21, .12), 0, 30)]), [HEAD], 90, .02),
        Piece(EBONY, [he((0, -.16, 1.2), .14)], [HEAD], 90, .01, 0, smooth=1)] + eyes(.30, .08, .80, .125)


def lizard():
    f = (.30, .47, .24)
    return [Piece(f, [he((0, .05, 0), (.74, .72, .80)), he((0, -.12, .62), (.58, .42, .66)), he((0, -.1, 1.0), (.36, .28, .4))] + both([he((.58, .3, .30), (.34, .34, .36))]), [HEAD], 460, .12, 4),
        Piece((.74, .74, .42), [he((0, -.38, .55), (.56, .24, .74))], [HEAD], 160, .02, 3), Piece(PADAUK, [hc((0, .6, .5 - i * .28), (0, 1.12 - abs(i - 1.6) * .16, .28 - i * .34), .17, .02, 1.5) for i in range(5)], [HEAD], 180, .03),
        Piece(EBONY, both([he((.13, .05, 1.33), .045)]), [HEAD], 30, .002, 0)] + eyes(.72, .36, .42, .25, SATIN, look=(.85, .05, .75), pupil=.5)


def ram():
    curls = [(0, .82, .25), (.32, .78, .1), (-.32, .78, .1), (.17, .95, -.1), (-.17, .95, -.1), (0, .62, .52), (.3, .56, .4), (-.3, .56, .4), (0, .8, -.45), (.4, .6, -.35), (-.4, .6, -.35)]
    t = np.linspace(0, 5.4, 15); r = .62 - .075 * t
    horn = [(.52 + .10 * i * .55, .30 + r[i] * np.cos(q - .2) * .9, -.18 - r[i] * np.sin(q - .2)) for i, q in enumerate(t)]
    return [Piece(HOLLY, [he((0, .05, 0), (.62, .76, .76)), he((0, -.32, .55), (.40, .42, .60))], [HEAD], 340, .14), Piece((.84, .74, .56), [he(c, .26) for c in curls], [HEAD], 420, .02, 4),
        Piece((.76, .54, .29), both(hpath(horn, np.linspace(.23, .05, 15))), [HEAD], 760, .02, 2), Piece((.90, .80, .62), both([hc((.55, .05, -.05), (1.0, -.12, .02), .14, .07, .6)]), [HEAD], 100, .02),
        Piece(ROSE, [he((0, -.26, 1.10), (.17, .11, .10))], [HEAD], 60, .02)] + eyes(.46, .12, .52, .15, SATIN, (.84, .72, .54), look=(.8, 0, 1))


def toad():
    f = (.42, .54, .25)
    return [Piece(f, [he((0, -.1, .1), (1.08, .62, .92))] + both([he((.55, .42, .22), (.40, .38, .38))]), [HEAD], 460, .10, 4), Piece((.86, .78, .50), [he((0, -.36, .22), (1.0, .36, .86))], [HEAD], 240, .02, 3),
        Piece((.62, .48, .22), [he(c, .10) for c in ((.2, .42, .55), (-.15, .5, .35), (.75, .1, .55), (-.8, .12, .5), (-.5, .15, .78), (.05, .48, .0))], [HEAD], 200, .01, 3),
        Piece(EBONY, both([he((.10, .12, 1.0), .04)]), [HEAD], 30, .002, 0)] + eyes(.58, .50, .44, .27, SATIN, (.35, .46, .20), look=(.45, .0, 1), pupil=.5)


def mole():
    f = (.21, .185, .20)
    petals = [he((.17 * np.cos(a), -.18 + .17 * np.sin(a), 1.28), (.085, .085, .07)) for a in np.linspace(0, 2 * np.pi, 9)[:-1]]
    ring = lambda s: [hc((s * .36 + .24 * np.cos(a), .22 + .24 * np.sin(a), .80 - .1 * np.cos(a) * s), (s * .36 + .24 * np.cos(a + .45), .22 + .24 * np.sin(a + .45), .80 - .1 * np.cos(a + .45) * s), .045, .045) for a in np.arange(0, 6.28, .45)]
    return [Piece(f, [he((0, .02, -.05), (.84, .84, .84)), he((0, -.16, .6), (.42, .38, .62))], [HEAD], 400, .16, 0), Piece(ROSE, petals, [HEAD], 200, .01), Piece((.90, .62, .52), [he((0, -.18, 1.27), .11)], [HEAD], 60, .01, smooth=1),
        Piece(BRASS, ring(1) + ring(-1) + [hc((-.14, .24, .84), (.14, .24, .84), .04, .04)] + both([hc((.6, .24, .7), (.86, .26, .1), .035, .03)]), [HEAD], 700, .003, 7, smooth=1),
        Piece((.55, .72, .72), both([he((.36, .22, .75), (.23, .23, .06), 0, 18)]), [HEAD], 90, .004, 6, smooth=1), Piece(EBONY, both([he((.35, .2, .80), (.075, .085, .05))]), [HEAD], 50, .002, 0, smooth=1)]


def walrus():
    f = (.50, .30, .21)
    return [Piece(f, [he((0, .12, -.05), (.86, .88, .84)), he((0, -.4, .0), (.98, .6, .8))], [HEAD], 420, .14, 0), Piece((.80, .62, .43), both([he((.28, -.28, .72), (.40, .32, .36))]), [HEAD], 260, .04, 3),
        Piece(HOLLY, both(hpath([(.27, -.45, .85), (.30, -.95, .92), (.24, -1.38, .82)], [.12, .10, .02])), [HEAD], 150, .02, smooth=1), Piece(EBONY, [he((0, -.02, .98), (.17, .11, .12))], [HEAD], 70, .01, 0),
        Piece(EBONY, both([he((.2 + .13 * i, -.24 - .12 * j, 1.05 - .05 * i), .022) for i in range(3) for j in range(2)]), [HEAD], 110, .001, 0)] + eyes(.38, .26, .72, .115, None, (.44, .26, .18))


def puffin():
    beak = [((0, .0, .75), (.20, .40, .28), (.26, .38, .46)), ((0, -.04, .95), (.18, .36, .22), SATIN), ((0, -.09, 1.14), (.16, .30, .22), PADAUK), ((0, -.15, 1.32), (.13, .22, .20), (.86, .46, .18))]
    return [Piece((.15, .14, .165), [he((0, .08, -.06), (.82, .92, .86)), he((0, -.45, -.05), (.66, .5, .64))], [HEAD], 400, .14, 0), Piece(HOLLY, both([he((.36, .04, .36), (.46, .50, .46))]), [HEAD], 240, .02),
        ] + [Piece(c, [he(a, b)], [HEAD], 110, .01) for a, b, c in beak] + [Piece(PADAUK, both([hc((.5, .30, .72), (.52, .46, .62), .07, .01)]), [HEAD], 40, .01)] + eyes(.50, .16, .68, .12, look=(.7, 0, 1))


def camel():
    f = (.78, .56, .32)
    return [Piece(f, [he((0, .22, -.1), (.60, .66, .70)), he((0, -.10, .55), (.42, .40, .70)), he((0, -.22, 1.02), (.40, .34, .36))], [HEAD], 440, .14), Piece((.50, .29, .15), [he(c, .22) for c in ((0, .88, .1), (.26, .8, .05), (-.26, .8, .05), (.12, .92, -.2), (-.12, .92, -.2), (0, .72, .35), (.2, .62, -.5), (-.2, .62, -.5))], [HEAD], 300, .02, 4),
        Piece(CHERRY, both([hc((.5, .62, -.2), (.86, .84, -.24), .15, .06, .6)]), [HEAD], 90, .02), Piece(MAPLE, [he((0, -.30, 1.18), (.35, .26, .26))], [HEAD], 140, .02, 3), Piece(EBONY, both([he((.14, -.12, 1.36), (.05, .035, .05), 0, 0, 30)]), [HEAD], 30, .002, 0),
        Piece(WALNUT, both([hc((.05, -.40, 1.42), (.24, -.42, 1.26), .025, .02)]), [HEAD], 40, .004)] + eyes(.46, .32, .38, .16, (.55, .32, .15), (.66, .44, .24), look=(.75, .0, 1))


def fennec():
    f = (.86, .60, .30)
    return [Piece(f, [he((0, .0, 0), (.70, .66, .66)), he((0, -.18, .62), (.26, .24, .52))], [HEAD], 340, .16), Piece(f, both(hpath([(.40, .35, -.08), (.78, .98, -.12), (.98, 1.55, -.18)], [.24, .36, .03], .45)), [HEAD], 220, .05),
        Piece(HOLLY, both(hpath([(.46, .5, .06), (.78, 1.0, .05), (.94, 1.38, -.04)], [.10, .24, .03], .35)), [HEAD], 110, .03), Piece(HOLLY, both([he((.34, -.22, .34), (.36, .32, .42))]) + [he((0, -.32, .66), (.2, .16, .42))], [HEAD], 200, .05),
        Piece(EBONY, [he((0, -.13, 1.16), .095)], [HEAD], 60, .01, 0, smooth=1)] + eyes(.33, .08, .56, .15, look=(.5, 0, 1))


def crow():
    f = (.17, .17, .215)
    return [Piece(f, [he((0, .08, -.06), (.78, .84, .84)), he((0, -.42, -.08), (.66, .52, .64))], [HEAD], 380, .14, 0), Piece((.12, .12, .16), [hc((0, .72, .1 - i * .2), (0, 1.34 - .1 * abs(i - 1), -.12 - i * .30), .17, .015, 1.4) for i in range(4)], [HEAD], 170, .02, 5),
        Piece((.34, .32, .32), hpath([(0, -.02, .62), (0, -.06, 1.1), (0, -.22, 1.62)], [.28, .20, .03]), [HEAD], 200, .02, 2)] + eyes(.44, .16, .60, .165, SATIN, look=(.65, 0, 1))


def badger():
    return [Piece(HOLLY, [he((0, 0, 0), (.76, .72, .76)), he((0, -.2, .62), (.36, .30, .60))], [HEAD], 400, .16), Piece(EBONY, both(hpath([(.40, .62, -.2), (.43, .34, .42), (.30, .0, .80), (.20, -.12, 1.04)], [.20, .24, .17, .08])), [HEAD], 300, .04, 0),
        Piece(HOLLY, both([he((.62, .58, -.12), (.21, .22, .13), 0, 20)]), [HEAD], 90, .02), Piece(EBONY, both([he((.65, .58, .0), (.12, .13, .07), 0, 20)]), [HEAD], 40, .02, 0), Piece(EBONY, [he((0, -.10, 1.22), (.15, .12, .11))], [HEAD], 70, .01, 0, smooth=1)] + eyes(.35, .14, .70, .095, HOLLY, look=(.5, 0, 1), pupil=.7)


def owl():
    f = (.46, .28, .16)
    disc = [he((.35 + .24 * np.cos(a), .08 + .24 * np.sin(a), .66 - .10 * np.cos(a)), (.19, .19, .09)) for a in np.linspace(0, 2 * np.pi, 10)[:-1]]
    return [Piece(f, [he((0, .05, -.05), (.94, .90, .82))], [HEAD], 360, .12, 5), Piece(f, both([hc((.52, .62, .05), (.80, 1.25, -.12), .24, .02, .7)]), [HEAD], 90, .03, 5), Piece(MAPLE, both(disc), [HEAD], 460, .02),
        Piece(CHERRY, hpath([(0, .86, .45), (0, .45, .82), (0, .18, .92)], [.10, .16, .05]), [HEAD], 90, .03), Piece(BRASS, [hc((0, .06, .92), (0, -.22, 1.04), .13, .02)], [HEAD], 60, .01, 7)] + eyes(.35, .10, .74, .21, SATIN, look=(.22, 0, 1), pupil=.6)


def heron():
    return [Piece(HOLLY, [he((0, .22, .0), (.50, .50, .62))] + hpath([(0, .1, -.1), (0, -.5, -.16), (0, -1.0, .0)], [.30, .24, .34]), [HEAD], 340, .10), Piece((.17, .20, .29), both(hpath([(.22, .52, .3), (.34, .60, -.1), (.36, .62, -.75), (.30, .5, -1.35)], [.13, .17, .11, .02], 1)), [HEAD], 220, .05, 5),
        Piece(SATIN, hpath([(0, .14, .52), (0, .08, 1.1), (0, .02, 1.9)], [.16, .10, .015]), [HEAD], 160, .02, 2)] + eyes(.36, .26, .36, .13, SATIN, look=(.7, 0, 1))


def moth():
    ant = []
    for i in range(7):
        t = i / 6; ant.append(he((.22 + .62 * t, .74 + .62 * np.sin(t * 1.5), .25 + .1 * t), (.15 * (1.1 - .5 * t), .055, .07), 0, 0, 50 - 60 * t))
    return [Piece(HOLLY, [he((0, 0, 0), (.72, .72, .70)), he((0, -.55, -.05), (.62, .36, .58))], [HEAD], 320, .1, 4), Piece(SATIN, both(ant + hpath([(.18, .6, .25), (.5, 1.16, .3), (.86, 1.36, .35)], [.05, .04, .03])), [HEAD], 420, .01, 2),
        Piece((.80, .72, .58), [he((0, -.30, .62), (.16, .12, .14))], [HEAD], 60, .02)] + eyes(.40, .06, .46, .30, (.24, .34, .48), look=(.45, 0, 1), pupil=.6)


def wolf():
    f = (.43, .44, .52)
    return [Piece(f, [he((0, .05, -.05), (.76, .72, .74)), he((0, -.18, .68), (.32, .28, .56))] + both([hc((.4, -.2, .1), (.86, -.45, -.05), .34, .05)]), [HEAD], 440, .14, 0), Piece((.31, .32, .40), both([hc((.44, .45, -.05), (.62, 1.24, -.14), .27, .02, .6)]), [HEAD], 120, .03, 0), Piece(ROSE, both([hc((.46, .55, .08), (.60, 1.02, .0), .14, .02, .5)]), [HEAD], 50, .02),
        Piece(HOLLY, both([he((.24, -.32, .56), (.28, .22, .48))]), [HEAD], 200, .05), Piece((.62, .62, .67), [hc((0, .66, .4), (0, .02, 1.04), .16, .12)], [HEAD], 100, .03), Piece(EBONY, [he((0, -.08, 1.26), (.13, .105, .10))], [HEAD], 60, .01, 0, smooth=1)] + eyes(.36, .16, .62, .125, SATIN, (.36, .37, .45), look=(.5, 0, 1))


# ---- Bodies ----------------------------------------------------------------------------------------------------------------------

def body(top, legs, shoes, hands, belly=1.0, limb=1.0, scarf=BLUE, trim=None, wood=1):
    """Sweater, trousers, shoes, hands and a neckerchief."""
    b = belly; m = limb
    o = [Piece(top, [ell((0, .565, 0), (.118 * b, .125, .092 * b)), ell((0, .45, .004), (.122 * b, .115, .104 * b))] + both([cone(SH, EL, .054 * m, .046 * m), cone(EL, EL + (WR - EL) * .72, .046 * m, .042 * m)]), [PELVIS, CHEST, UARM_L, FARM_L, UARM_R, FARM_R], 760, .035, wood),
        Piece(trim or tuple(c * .72 for c in top), both([cone(EL + (WR - EL) * .72, EL + (WR - EL) * .86, .049 * m, .049 * m)]), [FARM_L, FARM_R], 110, .004),
        Piece(legs, [ell((0, .365, 0), (.112 * b, .072, .094 * b))] + both([cone(HIP, KNEE, .064 * m, .052 * m), cone(KNEE, ANK + (0, .035, 0), .052 * m, .047 * m)]), [PELVIS, THIGH_L, SHIN_L, THIGH_R, SHIN_R], 520, .025, 5),
        Piece(shoes, both([ell(ANK + (.004, -.016, .032), (.050, .036, .084)), ell(ANK + (0, .01, -.012), (.042, .042, .046))]), [FOOT_L, FOOT_R], 260, .02, 0),
        Piece(EBONY, both([ell(ANK + (.004, -.044, .032), (.054, .010, .090))]), [FOOT_L, FOOT_R], 120, .004, 0),
        Piece(hands, both([ell(WR + (.018, -.022, 0), (.036, .040, .034), 0, 0, 40), ell(WR + (.008, -.012, .034), (.015, .026, .016), 20)]), [HAND_L, HAND_R], 240, .012),
        Piece(scarf, [ell((0 + .072 * np.cos(a), .672 + .012 * np.sin(a), .066 * np.sin(a)), (.034, .024, .034)) for a in np.linspace(0, 2 * np.pi, 11)[:-1]] + [cone((.012, .655, .078), (.034, .585, .108), .020, .030, .5), cone((-.006, .655, .080), (-.018, .60, .110), .018, .026, .5)], [CHEST], 420, .014)]
    return o


def tail(col, pts, rs, flat=1.0, faces=160, wood=0, k=.01): return Piece(col, path(pts, rs, flat), [PELVIS, TAIL], faces, k, wood)
def cap(col, z=0, y=.60, s=1.0):
    """A flat cap with a short peak."""
    return [Piece(col, [he((0, y + .20, -.10 + z), (.84 * s, .30, .86 * s), 8), he((0, y + .10, .55 + z), (.52 * s, .11, .46), 14)], [HEAD], 240, .05, 5), Piece(tuple(c * .7 for c in col), [he((0, y + .50, -.12 + z), .07)], [HEAD], 30, .004)]


CAST = [
    lambda: beaver() + cap(CORAL, 0, .62) + body((.90, .82, .64), (.24, .34, .40), WALNUT, (.50, .29, .15), 1.08, 1.06, CORAL, CORAL) + [tail((.30, .19, .13), [(0, .34, -.09), (0, .22, -.17), (0, .10, -.27)], [.035, .085, .06], .35, 140)],
    lambda: hare() + body(PADAUK, (.80, .66, .42), WALNUT, (.70, .49, .29)) + [tail(HOLLY, [(0, .39, -.11), (0, .40, -.125)], [.042, .04], 1, 90, 4)],
    lambda: hedgehog() + body((.54, .58, .32), WALNUT, CHERRY, MAPLE, 1.12),
    lambda: lizard() + body((.13, .37, .38), (.72, .54, .30), PADAUK, (.30, .47, .24), .92, .92) + [tail((.30, .47, .24), [(0, .35, -.07), (0, .20, -.17), (0, .07, -.30), (.05, .045, -.46), (.12, .05, -.56)], [.06, .05, .036, .02, .006], 1, 200, 4)],
    lambda: ram() + body(CHERRY, (.30, .36, .34), EBONY, HOLLY, 1.05),
    lambda: toad() + cap((.70, .52, .26), .0, .56, .62) + body((.82, .70, .44), (.40, .26, .16), WALNUT, (.42, .54, .25), 1.24, 1.1),
    lambda: mole() + body(PADAUK, (.34, .30, .28), WALNUT, ROSE, 1.08),
    lambda: walrus() + body((.20, .32, .44), (.86, .78, .60), WALNUT, (.50, .30, .21), 1.30, 1.16, HOLLY),
    lambda: puffin() + body((.92, .85, .70), (.15, .14, .165), (.86, .46, .18), (.15, .14, .165), 1.10, .96) + [tail((.15, .14, .165), [(0, .36, -.08), (0, .27, -.17)], [.045, .03], .6, 80)],
    lambda: camel() + [Piece((.84, .32, .22), [he((0, 1.02, -.1), (.30, .24, .30))], [HEAD], 100, .02), Piece(BRASS, [he((0, 1.27, -.1), .06)], [HEAD], 30, .004, 7)] + body((.80, .42, .30), (.90, .80, .60), CHERRY, (.78, .56, .32)) + [tail((.50, .29, .15), [(0, .37, -.09), (0, .2, -.13), (0, .13, -.13)], [.014, .012, .03], 1, 70)],
    lambda: fennec() + body((.24, .40, .48), (.90, .80, .60), CHERRY, (.86, .60, .30), .90, .9) + [tail((.86, .60, .30), [(0, .35, -.07), (0, .23, -.18), (0, .22, -.30), (0, .32, -.38)], [.03, .06, .065, .012], 1, 170)],
    lambda: crow() + body((.74, .48, .20), (.20, .19, .22), EBONY, (.17, .17, .215)) + [tail((.12, .12, .16), [(0, .37, -.08), (0, .22, -.22)], [.05, .045], .35, 90, 5)],
    lambda: badger() + body((.22, .33, .42), (.62, .46, .28), WALNUT, EBONY, 1.12, 1.05, PADAUK) + [tail(HOLLY, [(0, .36, -.08), (0, .28, -.16)], [.04, .03], 1, 80)],
    lambda: owl() + body((.62, .30, .22), WALNUT, SATIN, (.46, .28, .16), 1.16, .98),
    lambda: heron() + body((.62, .65, .70), (.22, .25, .33), SATIN, HOLLY, .88, .80),
    lambda: moth() + [Piece((.66, .74, .70), both([ell((.17, .56, -.12), (.17, .20, .018), 0, 24, -38), ell((.13, .36, -.12), (.11, .15, .016), 0, 24, 28)]), [CHEST], 300, .02, 1), Piece(BRASS, both([ell((.22, .60, -.105), (.05, .05, .012), 0, 24)]), [CHEST], 70, .002, 7), Piece((.30, .36, .52), both([ell((.222, .60, -.098), (.028, .028, .012), 0, 24)]), [CHEST], 50, .002, 6)] + body((.88, .80, .64), (.44, .46, .60), (.30, .30, .42), HOLLY, .98, .86),
    lambda: wolf() + body((.26, .27, .40), (.60, .60, .66), EBONY, (.43, .44, .52), 1.06, 1.04, SATIN) + [tail((.43, .44, .52), [(0, .36, -.07), (0, .24, -.16), (0, .12, -.22), (0, .05, -.24)], [.03, .055, .06, .01], 1, 160)],
]


# ---- Cutting ---------------------------------------------------------------------------------------------------------------------

BONE = {PELVIS: ((0, .33, 0), (0, .46, 0)), CHEST: ((0, .52, 0), (0, .66, 0)), HEAD: ((0, .70, 0), (0, .95, 0)), UARM_L: (SH, EL), FARM_L: (EL, WR), HAND_L: (WR, WR + (.03, -.035, 0)), THIGH_L: (HIP, KNEE), SHIN_L: (KNEE, ANK), FOOT_L: (ANK, ANK + (0, -.02, .06)), TAIL: ((0, .30, -.13), (0, .15, -.30))}
for a, b in MIR.items(): BONE[b] = tuple(np.array(q) * (-1, 1, 1) for q in BONE[a])


def away(p, bone):
    a, b = np.array(BONE[bone][0], float), np.array(BONE[bone][1], float); d = b - a; t = np.clip((p - a) @ d / (d @ d), 0, 1)
    return np.linalg.norm(p - a - t[:, None] * d, axis=1)


def cut(piece):
    lo = np.min([f.lo for f in piece.shapes], 0); hi = np.max([f.hi for f in piece.shapes], 0); s = (hi - lo).max() / 74; s = min(max(s, .0011), .0068); lo = lo - 3 * s - piece.k * .35; hi = hi + 3 * s + piece.k * .35
    g = [np.arange(lo[i], hi[i] + s, s) for i in range(3)]; P = np.stack(np.meshgrid(*g, indexing="ij"), -1); D = piece.sdf(P.reshape(-1, 3)).reshape(P.shape[:3])
    v, f, _, _ = marching_cubes(D, 0, spacing=(s, s, s)); v += lo
    n = max(40, piece.faces)
    if len(f) > n: v, f = fast_simplification.simplify(v.astype(np.float32), f.astype(np.int32), target_count=n, agg=3)
    # Outwards is where the soft shape grows.
    c = v[f]; m = c.mean(1); fn = np.cross(c[:, 1] - c[:, 0], c[:, 2] - c[:, 0]); L = np.linalg.norm(fn, axis=1) + 1e-12
    keep = L > 1e-9; f, c, m, fn, L = f[keep], c[keep], m[keep], fn[keep], L[keep]; e = .002
    out = piece.sdf(m + fn / L[:, None] * e) - piece.sdf(m - fn / L[:, None] * e); f[out < 0] = f[out < 0][:, ::-1]; fn[out < 0] *= -1
    vn = np.zeros_like(v, dtype=float)
    for k in range(3): np.add.at(vn, f[:, k], fn)
    vn /= np.linalg.norm(vn, axis=1)[:, None] + 1e-12
    return v.astype(float), vn, f


def figure(i):
    ps = CAST[i](); out = []; whole = lambda p: np.min([q.sdf(p) for q in ps], 0)
    for q in ps:
        v, n, f = cut(q); ao = np.ones(len(v))
        for h, w in ((.012, .9), (.03, .8), (.065, .7), (.12, .5)): ao -= w * np.clip(h - whole(v + n * h), 0, None) / h * .42
        ao = np.clip(ao, .12, 1); d = np.array([away(v, b) for b in q.bones])
        # The trunk is thick: its skin stays with it, not with an arm that hangs near.
        if CHEST in q.bones: d[[k for k, b in enumerate(q.bones) if b in (PELVIS, CHEST)]] -= .07
        a = np.argsort(d, 0); k = np.arange(len(v)); b0 = np.array(q.bones)[a[0]]
        if len(q.bones) > 1:
            d0, d1 = d[a[0], k], d[a[1], k]; b1 = np.array(q.bones)[a[1]]; w = np.clip(.5 + (d1 - d0) / .05, .5, 1)
            # Left never follows right.
            apart = np.array([(x in MIR and y in MIR.values()) or (y in MIR and x in MIR.values()) for x, y in zip(b0, b1)]); w[apart] = 1
            if TAIL in q.bones: w = np.clip((v[:, 2] + .06) / -.12, 0, 1); b0[:] = TAIL; b1[:] = PELVIS
        else: b1 = b0; w = np.ones(len(v))
        out.append((v, n, f, q.col, q.wood + (10 if q.smooth else 0), ao, b0, b1, w))
    b = b""; nv = sum(len(o[0]) for o in out); nf = sum(len(o[2]) for o in out); base = 0; V, F = [], []
    for v, n, f, col, wood, ao, b0, b1, w in out:
        r = np.zeros(len(v), np.dtype([("p", "<i2", 3), ("n", "i1", 3), ("c", "u1", 3), ("w", "u1"), ("a", "u1"), ("b", "u1", 2), ("k", "u1")]))
        r["p"] = np.round(v * 20000); r["n"] = np.round(n * 127); r["c"] = np.round(np.clip(col, 0, 1) * np.array(255)); r["w"] = wood; r["a"] = np.round(ao * 255); r["b"][:, 0] = b0; r["b"][:, 1] = b1; r["k"] = np.round(w * 255)
        V.append(r.tobytes()); F.append((f + base).astype("<u2").tobytes()); base += len(v)
    return struct.pack("<ii", nv, nf) + b"".join(V) + b"".join(F), nv, nf


if __name__ == "__main__":
    with ProcessPoolExecutor(4) as ex: got = list(ex.map(figure, range(len(CAST))))
    for i, g in enumerate(got): print(i, g[1], "points", g[2], "facets")
    raw = struct.pack("<i", len(got)) + b"".join(g[0] for g in got)
    open(sys.argv[1], "wb").write(struct.pack("<i", len(raw)) + zlib.compress(raw, 9))
