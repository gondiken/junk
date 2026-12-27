"""Grows every head, face part and piece of food, and packs them into assets: python3 art/fruit.py [name ...]   (names: only these, for a quick look)
Writes fruit.bin (meshes), parts-c.jpg and parts-n.jpg (colours and bumps of all small things), head-<name>-c.jpg and -n.jpg."""
import os, struct, sys
import numpy as np
from PIL import Image
from shapes import *

OUT = os.path.join(os.path.dirname(os.path.abspath(__file__)), '../assets')
PARTS = Atlas(2048, 2048)
MESHES = []
HEADS = {}

# ---- skins: colour by place, linear light ------------------------------------------------------------------------------


def skin(stops, scale=3, stretch=(1, 1, 1), streak=None):
    """Colour that wanders between stops."""
    n = len(stops)
    s = [(.28 + .44 * i / (n - 1), c) for i, c in enumerate(stops)]

    def f(U, V, P):
        return ramp(s, noise(P, scale, 5, stretch))
    return f


def of(f):
    """The same for blobs, which know directions."""
    return lambda D: f(None, None, D)


def plain(c):
    return lambda *a: np.broadcast_to(A(c, float), a[-1].shape)


APPLE = skin([(.50, .012, .012), (.62, .03, .02), (.75, .30, .05)], 2.2, (1, 1, .3))
PEAR = skin([(.42, .38, .05), (.62, .50, .08), (.55, .22, .04)], 2)
PEACH = skin([(.90, .42, .12), (.88, .26, .08), (.70, .06, .04)], 1.6)
TOMATO = skin([(.62, .02, .006), (.72, .045, .01)], 2)
PLUM = skin([(.10, .01, .10), (.18, .02, .16), (.30, .08, .28)], 2)
ORANGE = skin([(.85, .26, .012), (.92, .36, .02)], 3)
LEAF = skin([(.030, .10, .018), (.075, .20, .03), (.16, .28, .05)], 4)
LEAFD = skin([(.014, .055, .014), (.03, .10, .02)], 4)
CABB = skin([(.20, .36, .07), (.40, .55, .16), (.62, .70, .32)], 2)
STEM = skin([(.10, .075, .025), (.18, .16, .05)], 8)
MUSH = skin([(.28, .13, .055), (.48, .27, .12)], 3)
CARROT = skin([(.80, .20, .015), (.90, .32, .03)], 3, (1, 1, 6))
CHILI = plain((.62, .010, .006))
GCHILI = skin([(.03, .16, .012), (.07, .26, .02)], 2)
CORN = skin([(.88, .50, .04), (.93, .60, .10)], 2)
EGGPL = skin([(.10, .008, .07), (.05, .004, .045)], 2)
WHITE = plain((.85, .82, .74))
BLACK = plain((.012, .008, .008))
GARLIC = skin([(.60, .36, .42), (.80, .74, .62), (.88, .84, .76)], 2, (5, 5, .4))
HAIR = skin([(.02, .13, .035), (.05, .26, .05), (.20, .42, .06)], 3)
HAIR2 = skin([(.05, .20, .10), (.12, .36, .16)], 3)
RAD = skin([(.20, .008, .07), (.45, .03, .16), (.80, .55, .62)], 2.5)
WORM = skin([(.42, .60, .10), (.58, .72, .18)], 4)
LID = skin([(.62, .60, .60), (.88, .86, .86)], 3)
MAW = plain((.16, .008, .018))

# outlines, about radius 1
AP = [(.02, .62), (.12, .70), (.45, .92), (.85, .72), (1.0, .2), (.88, -.40), (.55, -.82), (.22, -.86), (.03, -.74)]
PE = [(.02, 1.62), (.18, 1.60), (.36, 1.30), (.46, .85), (.80, .30), (1.0, -.25), (.85, -.75), (.45, -1.0), (.03, -.95)]
GA = [(.02, 1.35), (.10, 1.3), (.13, .95), (.45, .62), (.95, .1), (.92, -.35), (.5, -.6), (.03, -.55)]
MU = [(.01, .70), (.4, .66), (.85, .35), (1.0, -.02), (.92, -.10), (.6, -.02), (.25, .0), (.22, -.5), (.27, -.95), (.02, -1.0)]
CA = [(.01, .10), (.6, .08), (1.0, -.1), (.95, -.5), (.72, -2.2), (.4, -3.9), (.12, -5.0), (.01, -5.3)]
EG = [(.01, 1.35), (.45, 1.30), (.72, 1.0), (.88, .2), (1.05, -.7), (.85, -1.35), (.4, -1.6), (.01, -1.62)]


def mesh(name):
    m = Mesh(name, PARTS)
    MESHES.append(m)
    return m


def bumps(scale, deep, stretch=(1, 1, 1)):
    return lambda U, V, P: deep * noise(P, scale, 3, stretch)


def pits(D, scale=20, deep=.012):
    """The pores of a citrus skin."""
    q = D * scale
    return -deep * smooth(.55, .95, .5 + .5 * np.sin(q[..., 0] * 3 + np.sin(q[..., 2] * 1.9) * 2) * np.sin(q[..., 2] * 2.9 + np.sin(q[..., 0] * 2.1) * 2))


# ---- heads: radius 1.3 or so, looking towards -y; the game knows where eyes and mouth go -------------------------------


def head(name, radius, colour, height=None, gloss=.5, grid=(150, 100), tex=(1024, 512), extra=None):
    a = Atlas(tex[0] + 8, tex[1] + 8)
    HEADS[name] = a
    m = Mesh('head-' + name, a)
    MESHES.append(m)
    m.blob(radius, colour, height, front=.45, grid=grid, tex=tex, gloss=gloss)
    m.radius = radius
    return m


def lattice(D, nu=15, nv=12.5):
    u = np.arctan2(D[..., 1], D[..., 0]) / TAU * nu
    v = np.arccos(np.clip(D[..., 2], -1, 1)) / np.pi * nv
    a, b = u + v * .5, u - v * .5
    fa, fb = a - np.floor(a), b - np.floor(b)
    e = np.minimum(np.minimum(fa, 1 - fa), np.minimum(fb, 1 - fb))
    return e, np.hypot(fa - .5, fb - .5), np.floor(a) * 7.3 + np.floor(b) * 3.1


def pineapple():
    def r(D):
        V = D * A((1.32, 1.18, 1.62)) * .965
        V[..., 0] *= 1 + .07 * np.sin(D[..., 2] * 2.2 + .8)
        return V

    def h(D):
        e, c, _ = lattice(D)
        return .115 * smooth(.0, .22, e) - .06 + .06 * np.exp(-(c / .11) ** 2)

    def col(D):
        e, c, k = lattice(D)
        q = .5 + .5 * np.sin(k * 12.9)
        o = mix((.16, .20, .02), (.90, .42, .025), smooth(.02, .20, e)) * (.82 + .30 * q)[..., None]
        top = smooth(.45, .95, D[..., 2])[..., None]
        o = o * (1 - top) + top * A((.30, .34, .03))
        return o * (1 - np.exp(-(c / .07) ** 2) * .8)[..., None] * (.55 + .45 * smooth(0, .14, e))[..., None]
    head('pineapple', r, col, h, .5, (180, 120))


def lemon():
    def r(D):
        z = D[..., 2]
        q = 1 + .16 * np.exp(-((1 - z) / .055)) + .05 * np.exp(-((1 + z) / .05))
        return D * A((1.0, .95, 1.14)) * q[..., None] * 1.25

    def col(D):
        return mix((.95, .60, .015), (.98, .72, .03), noise(D, 2.5, 3)) * (1 - .25 * smooth(.9, 1, np.abs(D[..., 2])))[..., None]
    head('lemon', r, col, lambda D: pits(D, 15, .016) + .03 * noise(D, 5, 3), .5)


# ---- eyes ---------------------------------------------------------------------------------------------------------------


def kiwi(D):
    r = np.hypot(D[..., 0], D[..., 2])
    a = np.arctan2(D[..., 2], D[..., 0])
    c = mix((.62, .70, .30), (.13, .30, .025), smooth(.30, .55, r)) * (1 + .22 * np.sin(a * 26))[..., None]
    sd = (np.abs(((a / TAU * 22) % 1) - .5) < .17) & (np.abs(r - .60) < .085)
    c[sd] = (.01, .008, .005)
    return c * (1 - smooth(.93, .99, r) * .75)[..., None]


def eyes():
    mesh('eyeball').blob(lambda D: D, of(WHITE), grid=(30, 22), tex=(16, 16), gloss=1)
    # an iris is a flat dome in front of the ball, the pupil a black one in front of that
    for n, c in (('kiwi', kiwi), ('plain', of(BLACK))):
        big = n != 'plain'
        m = mesh('iris-' + n)
        if big:
            m.blob(lambda D: D * A((.60, .30, .60)), c, grid=(30, 20), tex=(192, 128), gloss=1, front=.4)
        k = .32 if big else .42
        m.blob(lambda D: D * A((k, .16, k)), of(BLACK), grid=(20, 14), tex=(8, 8), gloss=1, at=(0, -.21 if big else -.03, 0))
        m.blob(lambda D: D * .085, of(WHITE), grid=(10, 8), tex=(8, 8), gloss=1, at=(-.11, -.40 if big else -.22, .13))
    m = mesh('lid')                                      # the upper half of a shell a little larger than the eye

    def shell(U, V):
        a, b = U * np.pi, V * .5 * np.pi
        return np.stack([1.09 * np.cos(a), -1.09 * np.sin(a) * np.cos(b), 1.09 * np.sin(a) * np.sin(b)], -1)
    m.patch(shell, LID, bumps(6, .02), grid=(26, 9), tex=(64, 32), gloss=.9)
    rim = [(1.1 * np.cos(a), -1.1 * np.sin(a), 0) for a in np.linspace(0, np.pi, 14)]
    m.tube(rim, [.045] * 5, LID, grid=(8, 22), tex=(8, 8), gloss=.9)
    m = mesh('lashes')
    for j in range(7):
        a = np.pi * (.12 + .76 * j / 6)
        p = A((1.12 * np.cos(a), -1.12 * np.sin(a), 0.))
        d = A((np.cos(a) * .9, -.75 * np.sin(a), .55 + .3 * np.sin(a)))
        m.tube([p + d * .42 * t + A((0, 0, .16)) * t * t for t in np.linspace(0, 1, 5)], [.07, .05, .02, .002], BLACK, grid=(6, 7), tex=(8, 8), gloss=.8, share='black')


# ---- noses, looking towards -y, about .3 across -----------------------------------------------------------------------------


def seeds(D):
    a = np.arctan2(D[..., 1], D[..., 0]) / TAU * 13
    v = np.arccos(np.clip(D[..., 2], -1, 1)) / np.pi * 9
    a = a + .5 * (np.floor(v) % 2)
    return np.hypot((a % 1) - .5, ((v % 1) - .5) * 1.1)


def noses():
    mesh('nose-strawberry').blob(lambda D: D * A((.27, .27, .34)) * (1 - .30 * smooth(.1, -1, D[..., 2]))[..., None],
                                 lambda D: mix((.92, .62, .12), (.72, .012, .02), smooth(.13, .20, seeds(D))),
                                 lambda D: -.028 * np.exp(-(seeds(D) / .22) ** 2) + .018 * np.exp(-(seeds(D) / .10) ** 2), grid=(52, 36), tex=(256, 160), gloss=.85, rot=turn(.35))
    mesh('nose-pear').lathe(PE, PEAR, bumps(9, .02), wob=.02, tex=(128, 128), gloss=.45, size=.20, rot=turn(-.30))


# ---- cheeks ---------------------------------------------------------------------------------------------------------------


def cheeks():
    m = mesh('cheek-apple')
    m.lathe(AP, APPLE, wob=.03, grid=(40, 26), tex=(256, 192), gloss=.75, size=.44, rot=turn(-1.15))


# ---- teeth: one tooth, pointing up, about .09 ------------------------------------------------------------------------------


def teeth():
    mesh('tooth-corn').blob(lambda D: D * A((.92, .7, 1.15)) * (1 - .12 * D[..., 2])[..., None] * .086, of(CORN), grid=(14, 10), tex=(48, 32), gloss=.8)


# ---- hair ----------------------------------------------------------------------------------------------------------------------


def ribbon(m, p0, d, l, w, curl, colour, side, share, rest):
    n = 40
    d = A(d, float)
    d /= np.linalg.norm(d)
    P = [A(p0, float)]
    a = np.arctan2(d[2], d[0])
    k = np.sign(np.cos(a)) if abs(np.cos(a)) > .03 else side
    for i in range(1, n):
        t = i / (n - 1)
        b = a - curl * k * t ** 1.8
        P.append(P[-1] + l / n * A((np.cos(b), d[1] * .6 - .12 * t, np.sin(b))))
    P = A(P)
    T = np.gradient(P, axis=0)
    N = np.cross(T, (0, 1, 0))
    N /= np.linalg.norm(N, axis=1)[:, None]
    X = np.linspace(0, 1, n)

    def shape(U, V):
        at = lambda a: np.stack([np.interp(V, X, a[:, c]) for c in range(3)], -1)
        q = U * 2 - 1
        ww = w * (1.0001 - V) ** .55 * np.minimum(1, .55 + V * 4)
        o = at(P) + at(N) * (ww * q)[..., None]
        o[..., 1] += .35 * ww * (1 - q * q) * -1 - .05 * np.sin(V * 9) * q
        return o
    m.patch(shape, lambda U, V, P: colour(U, V, np.stack([U * .7 + rest, V * 2, V * 0], -1)) * (1 - .35 * np.exp(-((U - .5) * 9) ** 2))[..., None],
            lambda U, V, P: .010 * np.sin(U * 26) + .004 * np.sin(V * 60 + U * 9), grid=(6, 24), tex=(32, 128), gloss=.62, sway=lambda U, V: V ** 1.6, share=share, relief=False)


def hair():
    r = np.random.default_rng(12)
    m = mesh('hair-pineapple')
    for i in range(46):
        u = (i % 23) / 22 * 2 - 1
        row = i // 23
        a = np.pi / 2 - u * (1.30 - .25 * row) + r.normal(0, .04)
        l = (2.15 - .75 * abs(u) ** 1.5) * (1 - .22 * row) * r.uniform(.88, 1.1)
        c = (i + row) % 3
        ribbon(m, (u * .50, -.05 - .42 * row - .10 * (1 - u * u), -.12 * abs(u)), (np.cos(a), 0, np.sin(a)), l, .155 - .02 * row,
               (1.6 + 2.6 * abs(u) ** .8) * r.uniform(.75, 1.25), HAIR if c else HAIR2, 1 if u > 0 else -1, 'rib%d%d' % (c, i % 4), i % 4 * 3.)
    m = mesh('hair-leaves')
    for k in range(7):
        m.leaf(((k - 3) * .05, .0, 0), ((k - 3) * .42, -.25, 1 - .12 * abs(k - 3)), (0, -1, .3), .80, .19, LEAF if k % 2 else HAIR, .5, .03, share='leaf%d' % (k % 2), gloss=.6)


# ---- everything else on a head -----------------------------------------------------------------------------------------------------


def rest():
    m = mesh('ear-mushroom')
    m.lathe(MU, MUSH, bumps(5, .02), grid=(28, 26), tex=(96, 96), gloss=.4, size=.36, rot=turn(0, 1.35))
    m = mesh('cherries')
    m.tube([(0, 0, .55), (.04, -.07, .33), (-.08, -.10, .1)], [.016], STEM, grid=(6, 10), tex=(16, 32), gloss=.2, share='stem')
    m.tube([(0, 0, .55), (.10, -.07, .35), (.18, -.10, .03)], [.016], STEM, grid=(6, 10), tex=(16, 32), gloss=.2, share='stem')
    for x, z in ((-.08, -.03), (.18, -.11)):
        m.blob(lambda D: D * .155 * (1 - .12 * smooth(.8, 1, D[..., 2]))[..., None], plain((.30, .004, .012)), grid=(24, 16), tex=(8, 8), gloss=1, at=(x, -.11, z))
    m = mesh('neck')
    for k in range(4):
        m.lathe([(.01, .5), (.6, .5), (1., .25), (1., -.25), (.6, -.5), (.01, -.5)], ORANGE if k % 2 == 0 else skin([(.80, .52, .02), (.88, .66, .05)]), grid=(40, 14), tex=(128, 48),
                gloss=.5, size=.52 + .05 * k, squash=(1, 1, .36), at=(0, 0, -.17 * k), rot=turn(0, .03 * (-1) ** k))
    m = mesh('collar-radicchio')
    for k in range(46):
        j = k // 23
        a = -1.6 + 3.2 * (k % 23) / 22 + .07 * j
        m.leaf((np.sin(a) * (.45 + .12 * j), -.20 - .35 * np.cos(a) - .18 * j, -.10 * j), (np.sin(a), -.5 * np.cos(a) - .05, -.30 - .35 * j), (0, -.4, 1), 1.30 - .1 * j, .34,
               RAD if (k + j) % 3 else LEAFD, .45, .09, .18, seed=k * 1.7, share='rad%d' % (k % 6 if (k + j) % 3 else 7), grid=(8, 12), gloss=.5, swing=.25)
    mesh('shoulder-eggplant').lathe(EG, EGGPL, grid=(40, 30), tex=(128, 128), gloss=1, size=.9)
    m = mesh('worm')                                     # comes out of its hole along z
    m.tube([(0, 0, 0), (-.03, -.26, .02), (-.17, -.40, .12), (-.24, -.44, .36)], list(.085 * (1 + .16 * np.sin(np.arange(34) * 1.5))), WORM, grid=(14, 40), tex=(32, 96), gloss=.6, swing=.4)
    h = A((-.24, -.46, .44))
    m.blob(lambda D: D * A((.15, .15, .1425)), of(WORM), grid=(24, 16), tex=(32, 32), gloss=.7, at=h, sway=lambda U, V: U * 0 + .4)
    s4 = lambda U, V: U * 0 + .4
    for s in (-1, 1):
        m.blob(lambda D: D * .062, of(WHITE), grid=(14, 10), tex=(8, 8), gloss=1, at=h + A((s * .062, -.115, .045)), sway=s4)
        m.blob(lambda D: D * .030, of(BLACK), grid=(10, 8), tex=(8, 8), gloss=1, at=h + A((s * .062 + .018, -.165, .035)), sway=s4)
        m.tube([h + A((s * .115, -.165, .135)), h + A((s * .065, -.18, .11)), h + A((s * .02, -.185, .088))], [.015], BLACK, grid=(6, 4), tex=(8, 8), share='black', sway=s4)
    m.tube([h + A((q * .06, -.142, -.062 - .022 * q * q)) for q in np.linspace(-1, 1, 7)], [.011], BLACK, grid=(6, 9), tex=(8, 8), share='black', sway=s4)
    for n, c in (('chili', CHILI), ('green', GCHILI)):   # a bent chilli as eyebrow, from -.5 to .5
        mesh('brow-' + n).tube([(q * .52, -.10 * (1 - q * q), .20 * (1 - q * q)) for q in np.linspace(-1, 1, 9)], [.006, .05, .075, .088, .088, .08, .05], c, grid=(14, 24), tex=(16, 32), gloss=.95)
    # the mouth: a hollow behind the hole that the head has there, a tongue, and skin for the lips
    mesh('maw').patch(lambda U, V: np.stack([V * np.cos(TAU * U), .62 * (1 - V ** 2.4), V * np.sin(TAU * U)], -1), lambda U, V, P: MAW(P) * (.35 + .65 * V)[..., None], grid=(32, 10),
                      tex=(16, 32), gloss=.35)
    mesh('tongue').blob(lambda D: D * A((.34, .46, .13)) * (1 - .15 * np.exp(-(D[..., 0] / .16) ** 2) * (D[..., 2] > 0))[..., None], plain((.66, .05, .07)), bump_d(9, .012), grid=(24, 18),
                        tex=(64, 48), gloss=.8, sway=lambda U, V: U * 0 + .15)
    mesh('lips').tube([(-1, 0, 0), (0, 0, 0), (1, 0, 0)], [.1], CHILI, grid=(4, 4), tex=(16, 16), gloss=1)


def bump_d(scale, deep):
    return lambda D: deep * noise(D, scale, 3)


# ---- food ----------------------------------------------------------------------------------------------------------------------------------


def food():
    for s in range(3):
        q = np.random.default_rng(s + 3)
        C = [A((0, 0, 0.))] + [v / np.linalg.norm(v) * q.uniform(.45, .75) for v in q.normal(size=(8, 3))]
        r = np.r_[.55, q.uniform(.34, .56, 8)]

        def rad(D):
            t = np.zeros(D.shape[:-1])
            for c, ri in zip(C, r):
                b = D @ c
                h = b * b - c @ c + ri * ri
                t = np.maximum(t, np.where(h > 0, b + np.sqrt(np.maximum(h, 0)), 0))
            return D * (np.maximum(t, .3) + .025 * np.sin(D[..., 0] * 17 + D[..., 2] * 13 + s))[..., None]

        def col(D):
            d = np.max([D @ (c / np.linalg.norm(c)) for c in C[1:]], 0)
            return mix((.80, .46, .08), (.93, .88, .74), smooth(.70, .88, d))
        mesh('popcorn%d' % s).blob(rad, col, bump_d(7, .05), grid=(40, 28), tex=(128, 96), gloss=.05)
    m = mesh('chili')
    m.lathe(CA, CHILI, wob=.05, grid=(20, 28), tex=(16, 32), gloss=1, size=.2, at=(0, 0, .5))
    m.tube([(0, 0, .5), (.02, 0, .62), (.08, 0, .74)], [.09, .05, .045, .06], GCHILI, grid=(10, 8), tex=(16, 16), gloss=.6)


def pack():
    b = [struct.pack('<i', len(MESHES))]
    total = 0
    for m in MESHES:
        v, f = np.concatenate(m.v).astype('<f4'), np.concatenate(m.f)
        assert m.n < 65536, m.name
        n = m.name.encode()
        b.append(struct.pack('<B', len(n)) + n + struct.pack('<ii', len(v), f.size) + v.tobytes() + f.astype('<u2').tobytes())
        total += len(f)
    open(OUT + '/fruit.bin', 'wb').write(b''.join(b))

    def store(a, name, q=90):
        c = np.where(a.col <= .0031308, a.col * 12.92, 1.055 * np.maximum(a.col, 1e-6) ** (1 / 2.4) - .055)
        Image.fromarray((np.clip(c, 0, 1) * 255 + .5).astype('u1')).save('%s/%s-c.jpg' % (OUT, name), quality=q, subsampling=0)
        Image.fromarray((np.clip(a.nrm * .5 + .5, 0, 1) * 255 + .5).astype('u1')).save('%s/%s-n.jpg' % (OUT, name), quality=q, subsampling=0)
    store(PARTS, 'parts')
    for n, a in HEADS.items():
        store(a, 'head-' + n)
    print(len(MESHES), 'meshes', total, 'triangles, atlas filled to', PARTS.y + PARTS.row)


if __name__ == '__main__':
    for f in (pineapple, lemon, eyes, noses, cheeks, teeth, hair, rest, food):
        f()
    pack()
