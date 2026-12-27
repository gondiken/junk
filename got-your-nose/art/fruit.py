"""Grows every head, face part and piece of food, and packs them into assets: python3 art/fruit.py
Writes fruit.bin (meshes), parts-c.jpg and parts-n.jpg (colours and bumps of all small things), head-<name>-c.jpg and -n.jpg."""
import os, struct
from concurrent.futures import ProcessPoolExecutor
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


def head(name, radius, colour, height=None, gloss=.5, grid=(150, 100), tex=(1024, 512), room=0):
    a = Atlas(tex[0] + 8, tex[1] + 8 + room)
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
    head('lemon', r, col, lambda D: pits(D, 30, .007) + .03 * noise(D, 5, 3), .5)


def simple(name, size, colour, height=None, gloss=.5, bend=None, grid=(120, 80), tex=(1024, 512), room=0):
    """A head that is a stretched ball, bent by a function of points and directions."""
    def r(D):
        V = D * A(size, float)
        return V if bend is None else bend(V, D)
    return head(name, r, colour, height, gloss, grid, tex, room)


def angle(D):
    return np.arctan2(D[..., 1], D[..., 0])


def potato():
    eyes_ = [A(d, float) / np.linalg.norm(d) for d in ((.9, -.6, .5), (-.8, -.7, -.45), (.35, -.8, .95), (-.95, -.3, .4), (.6, -.75, -.75), (-.3, -.7, 1.1), (.15, -.9, -.95))]

    def bend(V, D):
        V = V * (1 + .10 * np.sin(D[..., 2] * 2.5 + .6) + .07 * np.sin(D[..., 0] * 3 + D[..., 2] * 2))[..., None]
        V[..., 0] += .10 * np.sin(D[..., 2] * 2)
        return V

    def h(D):
        o = .035 * noise(D, 3, 4) + .006 * noise(D, 22, 3)
        for e in eyes_:
            a = np.arccos(np.clip(D @ e, -1, 1))
            o = o - .07 * np.exp(-(a / .07) ** 2) + .035 * np.exp(-((a - .15) / .05) ** 2)
        return o

    def col(D):
        c = ramp([(.2, (.30, .15, .05)), (.5, (.50, .29, .11)), (.8, (.62, .40, .18))], noise(D, 3.5, 6))
        spots = smooth(.62, .75, noise(D, 11, 3))
        c = c * (1 - .45 * spots)[..., None]
        for e in eyes_:
            c = c * (1 - .6 * np.exp(-(np.arccos(np.clip(D @ e, -1, 1)) / .08) ** 2))[..., None]
        return c
    simple('potato', (1.30, 1.08, 1.50), col, h, .22, bend)


def strawberry():
    def cell(D):
        a = angle(D) / TAU * 17
        v = np.arccos(np.clip(D[..., 2], -1, 1)) / np.pi * 12
        a = a + .5 * (np.floor(v) % 2)
        return np.hypot((a % 1) - .5, (v % 1) - .5)

    def bend(V, D):
        z = D[..., 2]
        V[..., :2] *= (1 - .30 * smooth(.2, -1, z) + .05 * smooth(0, .8, z))[..., None]
        return V
    simple('strawberry', (1.36, 1.15, 1.55), lambda D: np.where((cell(D) < .13)[..., None], A((.90, .60, .10)), ramp([(.2, (.52, .004, .012)), (.8, (.74, .02, .02))], noise(D, 2, 3)) * (1 - .35 * np.exp(-(cell(D) / .24) ** 2))[..., None]),
           lambda D: -.050 * np.exp(-(cell(D) / .20) ** 2) + .045 * np.exp(-(cell(D) / .10) ** 2), .85, bend)


def onion():
    def bend(V, D):
        z = D[..., 2]
        V[..., 2] += .55 * np.exp(-((1 - z) / .035)) - .12 * np.exp(-((1 + z) / .04))
        return V

    def col(D):
        a = angle(D)
        lines = .5 + .5 * np.sin(a * 34 + 1.5 * np.sin(D[..., 2] * 3 + a * 2))
        c = mix((.42, .035, .17), (.62, .12, .32), lines)
        c = mix(c, (.80, .58, .56), .75 * smooth(.55, 1, D[..., 2]) + .5 * smooth(-.75, -1, D[..., 2])) if False else c * (1 - (.7 * smooth(.6, 1, D[..., 2]))[..., None]) + A((.72, .50, .30)) * (.7 * smooth(.6, 1, D[..., 2]))[..., None]
        return c
    simple('onion', (1.42, 1.18, 1.32), col, lambda D: .010 * np.sin(angle(D) * 34 + 1.5 * np.sin(D[..., 2] * 3 + angle(D) * 2)) + .03 * noise(D, 2, 2), .8, bend)


def pepper():
    def bend(V, D):
        a, z = angle(D), D[..., 2]
        lobes = 1 - .12 * (1 - np.abs(np.sin(a * 2 + np.pi / 4)) ** .7)
        V[..., :2] *= (lobes * (1 + .10 * smooth(-.3, .7, z) - .10 * smooth(-.2, -1, z)))[..., None]
        V[..., 2] -= .28 * np.exp(-((1 - z) / .10)) + .10 * np.exp(-((1 + z) / .10)) * -1
        return V
    simple('pepper', (1.38, 1.22, 1.52), lambda D: ramp([(.2, (.92, .46, .010)), (.75, (.95, .60, .02))], noise(D, 1.6, 3) - .42 * smooth(.2, 1.0, D[..., 2]) * noise(D, 2.4, 3)) * (1 - .30 * smooth(.6, 1, D[..., 2]) ** 2)[..., None] + A((-.30, .02, .01)) * smooth(-.55, -1, D[..., 2])[..., None], lambda D: .05 * noise(D, 1.8, 2), 1, bend)


def broccoli():
    simple('broccoli', (1.12, 1.0, 1.55), lambda D: ramp([(.2, (.30, .46, .12)), (.8, (.50, .64, .24))], noise(D, 2.5, 5, (3, 3, .6))) * (1 - .25 * smooth(.62, .8, noise(D, 9, 2, (2, 2, .5))))[..., None],
           lambda D: .05 * noise(D, 3, 3, (3, 3, .4)), .4, lambda V, D: V * np.stack([1 + .26 * smooth(-.1, .9, D[..., 2]) + .14 * smooth(-.4, -1, D[..., 2])] * 2 + [np.ones(D.shape[:-1])], -1))


def eggplant():
    def bend(V, D):
        z = D[..., 2]
        V[..., :2] *= (1 - .30 * smooth(-.15, .95, z) + .10 * smooth(.1, -.8, z))[..., None]
        V[..., 0] += .10 * smooth(.2, 1, z)
        return V
    simple('eggplant', (1.34, 1.18, 1.78), lambda D: ramp([(.2, (.075, .008, .060)), (.8, (.13, .014, .11))], noise(D, 1.5, 3)) + A((.12, .03, .10)) * smooth(-.6, -1, D[..., 2])[..., None], lambda D: .02 * noise(D, 1.5, 2), 1, bend)


def garlic():
    def lobes(D):
        return 1 - np.abs(np.sin(angle(D) * 3.5 + .4)) ** .55

    def bend(V, D):
        z = D[..., 2]
        V[..., :2] *= (1 - .13 * lobes(D) * smooth(.85, .2, np.abs(z)))[..., None]
        V[..., 2] += 1.0 * np.exp(-((1 - z) / .05)) + .25 * smooth(.5, 1, z)
        return V

    def col(D):
        streak = noise(D, 3, 4, (4, 4, .3))
        return ramp([(.25, (.56, .30, .42)), (.45, (.80, .72, .66)), (.8, (.88, .85, .78))], streak) * (1 - .35 * lobes(D) ** 3)[..., None]
    simple('garlic', (1.40, 1.20, 1.24), col, lambda D: .03 * noise(D, 4, 4, (3, 3, .4)), .35, bend)


def pumpkin():
    def rib(D):
        return 1 - np.abs(np.sin(angle(D) * 5.5)) ** .6

    def bend(V, D):
        z = D[..., 2]
        V[..., :2] *= (1 - .15 * rib(D) * (1 - np.abs(z) ** 6))[..., None]
        V[..., 2] -= .22 * np.exp(-((1 - z) / .07)) - .14 * np.exp(-((1 + z) / .08))
        return V
    simple('pumpkin', (1.56, 1.28, 1.34), lambda D: ramp([(.2, (.70, .14, .008)), (.8, (.90, .32, .03))], noise(D, 2.5, 4)) * (1 - .45 * rib(D) ** 2)[..., None], lambda D: .03 * noise(D, 4, 4), .5, bend, (150, 80))


def melon():
    def col(D):
        a = angle(D) + .16 * np.sin(D[..., 2] * 7) + .10 * np.sin(D[..., 2] * 17 + 1) + .16 * (noise(D, 5, 3) - .5)
        s = .5 + .5 * np.sin(a * 13)
        return mix((.28, .46, .10), (.018, .10, .02), smooth(.38, .62, s)) * (.85 + .3 * noise(D, 9, 3))[..., None]
    simple('melon', (1.48, 1.25, 1.50), col, lambda D: .012 * noise(D, 5, 3), .85)


def banana():
    def bend(V, D):
        z = D[..., 2]
        V[..., :2] *= (1 - .34 * smooth(.35, 1, z) - .22 * smooth(-.5, -1, z))[..., None]
        a = angle(D)
        V[..., :2] *= (1 + .035 * np.cos(a * 5 + .5))[..., None]
        V[..., 0] += .52 * z * z - .16
        V[..., 2] += .25 * np.exp(-((1 - z) / .03))
        return V

    def col(D):
        z = D[..., 2]
        c = ramp([(.3, (.90, .58, .03)), (.8, (.95, .70, .08))], noise(D, 2, 3))
        c = c * (1 - .75 * smooth(.66, .78, noise(D, 6, 4)))[..., None]
        g = smooth(.80, 1, z)[..., None]
        return (c * (1 - g) + A((.34, .40, .05)) * g) * (1 - .85 * np.maximum(smooth(.975, 1, z), smooth(-.95, -1, z)))[..., None]
    simple('banana', (1.10, 1.02, 1.90), col, lambda D: .012 * noise(D, 6, 3), .5, bend)


def coconut():
    def fibre(D):
        return noise(D, 7, 4, (3.2, 3.2, .5))
    simple('coconut', (1.42, 1.22, 1.40), lambda D: ramp([(.25, (.09, .04, .018)), (.5, (.23, .11, .045)), (.8, (.42, .24, .10))], fibre(D)), lambda D: .09 * fibre(D) + .04 * noise(D, 2, 2), .12, None, (160, 110))


def artichoke():
    def scale(D):
        a = angle(D) / TAU * 15
        v = (D[..., 2] * .5 + .5) * 8
        row = np.floor(v)
        a = a + .5 * (row % 2)
        u, w = (a % 1) - .5, v % 1
        tip = .5 - np.abs(u) * 1.1                # a scale is pointed on top
        return u, w, w < .45 + tip, row

    def h(D):
        u, w, on, _ = scale(D)
        return np.where(on, .02 + .13 * w * (1 - (u * 1.7) ** 2), .0)

    def col(D):
        u, w, on, row = scale(D)
        c = mix((.20, .32, .09), (.10, .22, .06), smooth(.1, .9, w))
        c = c * (1 - smooth(.72, .95, w)[..., None]) + A((.30, .06, .16)) * smooth(.72, .95, w)[..., None]
        return np.where(on[..., None], c * (.55 + .45 * smooth(0, .3, w))[..., None], A((.05, .10, .03)))
    simple('artichoke', (1.38, 1.18, 1.50), col, h, .4, None, (180, 128))


def grape():
    r = np.random.default_rng(5)
    P = []
    while len(P) < 74:                        # berries packed round a core
        d = r.normal(size=3)
        d /= np.linalg.norm(d)
        if all(d @ q < .925 for q in P):
            P.append(d)
        elif r.random() < .0005:
            break
    P = A(P)

    def near(D):
        a = np.arccos(np.clip(D @ P.T, -1, 1))
        i = a.argmin(-1)
        return a.min(-1), i

    def h(D):
        a, _ = near(D)
        return .26 * np.sqrt(np.maximum(0, 1 - (a / .27) ** 2)) - .10

    def col(D):
        a, i = near(D)
        c = ramp([(.0, (.09, .010, .07)), (1, (.20, .02, .13))], (i * .618) % 1)
        c = c + (A((.10, .09, .16)) * smooth(.45, .8, noise(D, 4, 3))[..., None])
        return c * (1 - .8 * smooth(.17, .26, a))[..., None]
    simple('grape', (1.30, 1.12, 1.48), col, h, .75, lambda V, D: V * np.stack([1 - .20 * smooth(0, -1, D[..., 2])] * 2 + [np.ones(D.shape[:-1])], -1), (190, 130))


def dragon():
    def col(D):
        c = ramp([(.2, (.60, .010, .13)), (.8, (.80, .035, .22))], noise(D, 3, 4))
        return mix(c, (.74, .30, .10), .45 * smooth(.62, .8, noise(D, 5, 3)))
    m = simple('dragon', (1.36, 1.18, 1.50), col, lambda D: .05 * noise(D, 2.5, 3), .6, None, (150, 90), (1024, 512), 136)
    flap = lambda U, V, P: mix(mix((.78, .03, .20), (.70, .42, .10), smooth(.25, .6, V)), (.16, .42, .05), smooth(.50, .85, V))
    for row, z, n, l in ((0, -1.12, 7, .50), (1, -.62, 8, .62), (2, -.05, 8, .66), (3, .52, 8, .62), (4, 1.02, 7, .55)):
        for k in range(n):
            a = TAU * (k + .5 * (row % 2)) / n + .2
            x, y = np.cos(a), np.sin(a)
            if y < -.45 and -1.3 < z < 1.0:                      # the face stays free
                continue
            f = np.sqrt(max(.05, 1 - (z / 1.50) ** 2))
            m.leaf((x * 1.33 * f, y * 1.15 * f, z), (x * .95, y * .5, .55 + .35 * row / 4), (x * .35, -1, .25), l, .25, flap, -.25, .02, grid=(7, 10), tex=(48, 96), share='flap%d' % (k % 3), gloss=.6, swing=.25)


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
        m.blob(lambda D: D * A((k, .16, k)), of(BLACK), grid=(20, 14), tex=(8, 8), gloss=1, at=(0, -.21 if big else -.10, 0))
        m.blob(lambda D: D * .085, of(WHITE), grid=(10, 8), tex=(8, 8), gloss=1, at=(-.11, -.37 if big else -.25, .13))
    def rings(D):
        a = np.arccos(np.clip(-D[..., 1], -1, 1))
        return mix((.86, .80, .82), (.48, .05, .26), smooth(.72, .95, np.sin(a * 11)))
    mesh('ball-onion').blob(lambda D: D, rings, grid=(30, 22), tex=(256, 160), gloss=1)
    mesh('ball-egg').blob(lambda D: D * A((1.02, 1, 1.02)), of(plain((.88, .86, .80))), grid=(30, 22), tex=(16, 16), gloss=.7)
    m = mesh('iris-egg')
    m.blob(lambda D: D * A((.66, .30, .66)), of(skin([(.90, .45, .02), (.95, .58, .05)], 4)), grid=(28, 18), tex=(48, 32), gloss=.6)
    m.blob(lambda D: D * A((.30, .16, .30)), of(BLACK), grid=(20, 14), tex=(8, 8), gloss=1, at=(0, -.21, 0))
    m.blob(lambda D: D * .085, of(WHITE), grid=(10, 8), tex=(8, 8), gloss=1, at=(-.11, -.37, .13))
    # a blueberry looks out of its own little crown
    m = mesh('ball-berry')
    m.blob(lambda D: D * .74, of(skin([(.020, .028, .12), (.05, .08, .26), (.16, .22, .42)], 3)), grid=(28, 20), tex=(96, 64), gloss=.35)
    m = mesh('iris-berry')
    m.blob(lambda D: D * A((.46, .24, .46)), of(WHITE), grid=(24, 16), tex=(8, 8), gloss=1, at=(0, .26, 0))
    for k in range(6):
        a = k / 6 * TAU
        m.leaf((np.cos(a) * .36, .28, np.sin(a) * .36), (np.cos(a), -.9, np.sin(a)), (np.cos(a) * -1, -1, -np.sin(a)), .30, .17, skin([(.03, .04, .14), (.08, .11, .30)], 3), .1, 0, share='berry', gloss=.3, swing=0)
    m.blob(lambda D: D * A((.25, .14, .25)), of(BLACK), grid=(20, 14), tex=(8, 8), gloss=1, at=(0, .10, 0))
    m.blob(lambda D: D * .06, of(WHITE), grid=(10, 8), tex=(8, 8), gloss=1, at=(-.08, -.02, .09))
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
    m = mesh('nose-chili')
    m.lathe(CA, CHILI, wob=.05, grid=(20, 28), tex=(16, 32), gloss=1, size=.185, rot=turn(-1.2), at=(0, -.02, .05), squash=(1, 1, 1.15))
    m.tube([(0, .1, .09), (0, .02, .22), (.05, .06, .38)], [.13, .06, .05], GCHILI, grid=(10, 8), tex=(16, 16), gloss=.6)
    mesh('nose-garlic').lathe(GA, GARLIC, bumps(5, .05, (4, 4, .4)), ribs=7, deep=.12, grid=(48, 26), tex=(160, 96), gloss=.4, size=.31, rot=turn(.25))
    m = mesh('nose-carrot')
    ring = lambda U, V, P: -.05 * smooth(.75, 1, np.sin(V * 60 + 3 * noise(P, 2, 2)))
    m.lathe(CA, CARROT, ring, wob=.03, grid=(26, 40), tex=(96, 160), gloss=.5, size=.20, rot=turn(-1.42), at=(0, .02, .02))
    m = mesh('nose-mushroom')
    m.lathe([(.01, .62), (.45, .56), (.85, .30), (1.0, -.05), (.90, -.22), (.5, -.20), (.01, -.12)], skin([(.60, .02, .015), (.72, .05, .02)], 2), wob=.02, grid=(36, 22), tex=(96, 64), gloss=.8, size=.40, rot=turn(-1.45 + np.pi))
    R = turn(-1.45 + np.pi)
    for k in range(13):
        a, d = k * 2.4, .20 + .19 * k ** .60
        h = np.interp(d, (0, .45, .85, 1.0), (.62, .56, .30, -.05))
        at = R @ (A((np.cos(a) * d, np.sin(a) * d, h)) * .40)
        m.blob(lambda D: D * (.036 + .010 * (k % 3)), of(WHITE), grid=(12, 8), tex=(8, 8), gloss=.4, at=at * .985)


# ---- cheeks ---------------------------------------------------------------------------------------------------------------


def cheeks():
    m = mesh('cheek-apple')
    m.lathe(AP, APPLE, wob=.03, grid=(40, 26), tex=(256, 192), gloss=.75, size=.44, rot=turn(-1.15))
    P2 = [(.02, .66), (.12, .74), (.45, .90), (.86, .66), (1.0, .1), (.88, -.45), (.52, -.80), (.18, -.90), (.01, -.93)]
    cleft = lambda U, V, P: -.16 * np.exp(-((U - .5) * 13) ** 2) * np.sin(np.pi * V) + .012 * noise(P, 30, 2)
    mesh('cheek-peach').lathe(P2, PEACH, cleft, grid=(48, 26), tex=(192, 128), gloss=.12, size=.45, rot=turn(-.5))
    T = [(.02, .50), (.2, .58), (.6, .70), (.95, .35), (1.04, -.05), (.85, -.52), (.4, -.70), (.01, -.70)]
    m = mesh('cheek-tomato')
    m.lathe(T, TOMATO, wob=.02, ribs=5, deep=.05, grid=(44, 24), tex=(96, 64), gloss=1, size=.46, rot=turn(-.9))
    for k in range(5):
        a = k / 5 * TAU + .3
        m.leaf((0, -.24, .20), (np.cos(a), -.30, np.sin(a) * .7 + .1), (0, -1, .8), .28, .055, LEAF, .3, .01, share='leaf0', gloss=.4, swing=.1)
    fibre = lambda U, V, P: .10 * noise(P, 6, 4, (.6, 3, 3))
    mesh('cheek-coconut').lathe(P2, skin([(.09, .04, .018), (.23, .11, .045), (.42, .24, .10)], 6, (.6, 3, 3)), fibre, grid=(48, 30), tex=(192, 128), gloss=.12, size=.45, rot=turn(-.4))
    m = mesh('cheek-radish')
    m.lathe(P2, lambda U, V, P: mix((.72, .02, .16), (.90, .84, .82), smooth(.62, .86, V + .08 * noise(P, 5, 3))), wob=.02, grid=(44, 26), tex=(128, 128), gloss=.85, size=.42, rot=turn(.35))
    m.tube([(0, -.13, -.36), (.03, -.18, -.52), (-.04, -.22, -.70)], [.05, .02, .004], plain((.85, .74, .72)), grid=(8, 8), tex=(8, 8), gloss=.5, swing=.2)


# ---- teeth: one tooth, pointing up, about .09 ------------------------------------------------------------------------------


def teeth():
    mesh('tooth-corn').blob(lambda D: D * A((.92, .7, 1.15)) * (1 - .12 * D[..., 2])[..., None] * .086, of(CORN), grid=(14, 10), tex=(48, 32), gloss=.8)
    mesh('tooth-pea').blob(lambda D: D * .088, of(skin([(.16, .38, .04), (.30, .54, .09)], 5)), grid=(14, 10), tex=(32, 24), gloss=.7)
    ridge = lambda D: .010 * np.sin(angle(D) * 9 + 3 * noise(D, 2, 2))
    mesh('tooth-almond').blob(lambda D: D * A((.80, .50, 1.55)) * (1 - .35 * D[..., 2])[..., None] * .095, of(skin([(.36, .15, .05), (.55, .27, .10)], 6, (3, 3, .4))), ridge, grid=(18, 14), tex=(48, 48), gloss=.3)
    brain = lambda D: .035 * noise(D, 4, 3) - .03 * np.exp(-(D[..., 0] * 9) ** 2)
    mesh('tooth-walnut').blob(lambda D: D * A((1.05, .85, 1.1)) * .105, lambda D: ramp([(.25, (.24, .11, .04)), (.7, (.56, .33, .14))], noise(D, 4, 3)), brain, grid=(22, 16), tex=(64, 48), gloss=.3)
    mesh('tooth-melon').blob(lambda D: D * A((.62, .34, 1.35)) * (1 + .25 * D[..., 2])[..., None] * .100, of(plain((.022, .016, .014))), grid=(14, 12), tex=(8, 8), gloss=1)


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
    m.patch(shape, lambda U, V, P: colour(U, V, np.stack([U * .25 + rest, V * 1.1, V * 0], -1)),
            lambda U, V, P: .006 * np.sin(U * 13), grid=(8, 26), tex=(32, 128), gloss=.86, sway=lambda U, V: V ** 1.6, share=share, relief=False)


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
    m = mesh('hair-sprouts')
    white = skin([(.70, .62, .40), (.85, .80, .58), (.52, .50, .20)], 4)
    for x, l, t in ((-.34, .75, -.5), (-.05, 1.05, .1), (.26, .85, .55), (.10, .55, -.25)):
        p = [(x + t * l * q * q * .7 + .06 * np.sin(q * 7 + x * 9), -.05 + .1 * q, -.10 + l * q) for q in np.linspace(0, 1, 7)]
        m.tube(p, [.075, .06, .05, .045, .04], white, grid=(10, 18), tex=(16, 48), gloss=.5, swing=1)
        for s in (-1, 1):
            m.leaf(p[-1], (s * .8, -.2, .6), (0, -1, .2), .24, .09, HAIR, .3, .01, share='leaf1', swing=0, gloss=.5, grid=(5, 7), at_sway=1.)
    m = mesh('hair-chili')
    for i in range(13):
        q = (i - 6) / 6
        a = q * .95
        l = .20 * (1.15 - .35 * q * q)
        m.lathe(CA, CHILI if i % 3 else plain((.80, .22, .01)), wob=.05, grid=(14, 18), tex=(16, 32), gloss=1, size=l, squash=(1, 1, -1), rot=turn(-.10 - .15 * (i % 2), a), at=(q * .60, -.06 - .18 * (i % 2), -.22 * q * q - .02), sway=lambda U, V: V ** 1.5 * .5)
    m = mesh('hair-broccoli')
    r2 = np.random.default_rng(7)
    fl = [(np.sin(a) * rr, -.08 - .32 * np.cos(b), .18 + .52 * np.cos(a) * rr + .1 * np.sin(b)) for a, rr, b in ((-1.45, .95, 0), (-.95, .95, .8), (-.45, .92, -.4), (.05, 1.0, .5), (.55, .93, 0), (1.05, .95, .7), (1.5, .95, -.3), (-.7, .45, 1.5), (0, .45, 1.2), (.7, .45, 1.5), (-1.2, .5, 1.6), (1.2, .5, 1.6))]
    for i, c in enumerate(fl):
        nub = lambda D, k=i: .16 * noise(D + k, 5.5, 2) + .03 * noise(D, 24, 2)
        m.blob(lambda D: D * (.34 + .05 * (i % 3)), lambda D, k=i: ramp([(.25, (.012, .07, .012)), (.6, (.04, .20, .03)), (.85, (.12, .34, .06))], .5 * noise(D + k, 5.5, 2) + .5 * noise(D, 24, 2)), nub, grid=(34, 24), tex=(160, 96), gloss=.12, at=c, share='floret%d' % (i % 4), sway=lambda U, V: U * 0 + .35)
    m = mesh('hair-grapes')
    r3 = np.random.default_rng(3)
    P = []
    for _ in range(14000):
        a, t = r3.uniform(-1.75, 1.75), r3.uniform(0, 1)     # round the head from ear to ear, from the brow over the top
        p = A((np.sin(a) * (1.06 - .42 * t), -.72 * np.cos(a * .8) * (1 - t) - .02, -.30 + .52 * np.cos(a) + .44 * t + .10 * np.sin(a * 9)))
        if all(np.linalg.norm(p - q) > .25 for q in P):
            P.append(p)
    for i, p in enumerate(P):
        m.blob(lambda D: D * (.155 + .02 * (i % 3)), of(skin([(.09, .012, .07), (.18, .02, .13), (.26, .12, .28)], 2)), grid=(16, 11), tex=(32, 24), gloss=.8, at=p, share='grape%d' % (i % 3), sway=lambda U, V: U * 0 + .3 + .02 * (i % 9))
    for i, p in enumerate(((-.2, -.1, .62), (.25, -.05, .65))):
        m.leaf(p, (-.8 + 1.7 * i, -.3, .8), (0, -1, .4), .62, .30, LEAF, .4, .05, .25, share='leaf0', gloss=.5)
    m = mesh('hair-lettuce')
    for k in range(39):
        j = k // 13
        a = (k % 13 - 6) / 6 * (1.75 - .1 * j) + .1 * j
        m.leaf((np.sin(a) * (.55 - .06 * j), -.10 - .26 * j, -.16 + (.30 - .16 * j) * np.cos(a)), (np.sin(a) * 1.1, -.25 - .42 * j, np.cos(a) * (.9 - .36 * j) + .15), (0, -1, .25), .95 - .15 * j, .42, CABB, .55, .11, .10, seed=k * 1.3, share='cabb%d' % (k % 5), grid=(11, 16), gloss=.4)
    m = mesh('hair-artichoke')
    for row in range(4):
        n = 11 - row * 2
        for k in range(n):
            a = ((k + .5) / n * 2 - 1) * (1.75 - .1 * row)
            m.leaf((np.sin(a) * (.98 - .22 * row), -.30 * np.cos(a) - .15, -.28 + .20 * row + .18 * np.cos(a)), (np.sin(a) * .45, -.10, 1), (np.sin(a) * .5, -1, 0), .62, .27, skin([(.10, .22, .06), (.22, .34, .10), (.32, .10, .18)], 2.2), .30 * -1, .0, share='arti%d' % (k % 3), gloss=.5, swing=.15, height=lambda U, V, P: .03 * np.cos((U - .5) * 3))
    m = mesh('hair-banana')
    peel = lambda U, V, P: np.where((V < .06)[..., None], A((.10, .07, .02)), ramp([(.3, (.90, .58, .03)), (.8, (.95, .72, .09))], noise(P, 2, 3)))
    for k, a in enumerate((-1.5, -.75, 0, .75, 1.5)):
        w = lambda U, V: None
        p = [(np.sin(a) * (.10 + .95 * q), -.05 - .55 * np.cos(a) * q, .55 - .1 * q - .95 * q * q) for q in np.linspace(0, 1, 7)]
        m.tube(p, [.10, .24, .30, .26, .16, .05], peel, grid=(14, 20), tex=(48, 64), gloss=.5, flat=.28, swing=.8, share='peel')
    m.tube([(0, 0, .50), (.03, 0, .72), (.10, 0, .92)], [.13, .10, .085, .09], peel, grid=(12, 8), tex=(16, 16), gloss=.4, share='peel')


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
    for n, c1, c2, g in (('cabbage', CABB, LEAF, .45), ('leaf', LEAF, HAIR2, .5), ('gold', skin([(.55, .30, .03), (.82, .52, .06)], 3), skin([(.50, .12, .02), (.74, .22, .03)], 3), .5)):
        m = mesh('collar-' + n)
        for k in range(38):
            j = k // 19
            a = -1.6 + 3.2 * (k % 19) / 18 + .09 * j
            m.leaf((np.sin(a) * (.45 + .12 * j), -.20 - .35 * np.cos(a) - .18 * j, -.10 * j), (np.sin(a), -.5 * np.cos(a) - .05, -.30 - .35 * j), (0, -.4, 1), 1.30 - .1 * j, .40, c1 if (k + j) % 3 else c2, .45,
                   .11, .10, seed=k * 1.7, share='%s%d' % (n, k % 4 if (k + j) % 3 else 5), grid=(8, 12), gloss=g, swing=.25)
    mesh('shoulder-tomato').lathe([(.02, .85), (.2, .92), (.6, 1.0), (.98, .55), (1.06, -.05), (.85, -.72), (.4, -.95), (.01, -.95)], TOMATO, ribs=6, deep=.07, grid=(44, 26), tex=(64, 64), gloss=1, size=1.05)
    mesh('shoulder-pumpkin').lathe([(.02, .72), (.2, .82), (.6, .98), (1.0, .60), (1.12, 0), (1.0, -.6), (.5, -.92), (.01, -.9)], skin([(.70, .14, .008), (.90, .32, .03)], 2.5), ribs=11, deep=.13, grid=(66, 24), tex=(96, 64), gloss=.6, size=1.05)
    mesh('shoulder-pear').lathe(PE, PEAR, grid=(40, 28), tex=(128, 128), gloss=.5, size=1.0)
    mesh('shoulder-beet').lathe([(.02, .80), (.2, .86), (.6, .98), (1.0, .5), (1.05, 0), (.9, -.6), (.4, -1.0), (.12, -1.3), (.01, -1.6)], skin([(.16, .008, .045), (.30, .02, .09)], 3), bumps(6, .03), grid=(40, 28), tex=(128, 96), gloss=.5, size=1.02)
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

    ball = lambda name, size, colour, height=None, gloss=.8, grid=(24, 16), tex=(48, 32): mesh(name).blob(lambda D: D * A(size, float), colour, height, grid=grid, tex=tex, gloss=gloss)
    ball('food-pip', (.62, .45, 1.1), of(skin([(.80, .66, .36), (.90, .80, .55)], 4)), gloss=.7, grid=(16, 12))
    ball('food-seed', (.62, .40, 1.1), of(plain((.022, .016, .014))), gloss=1, grid=(16, 12), tex=(8, 8))
    ball('food-grape', (1, 1, 1.15), of(skin([(.09, .012, .07), (.20, .02, .13), (.26, .12, .28)], 2)), gloss=.85)
    ball('food-pea', (1, 1, 1), of(skin([(.16, .38, .04), (.30, .54, .09)], 3)))
    ball('food-plum', (1, .95, 1.12), of(PLUM), gloss=.6)
    ball('food-nut', (1.0, .92, 1.12), lambda D: ramp([(.25, (.24, .11, .04)), (.7, (.56, .33, .14))], noise(D, 4, 3)), lambda D: .14 * noise(D, 4, 3) - .10 * np.exp(-(D[..., 0] * 7) ** 2), .3, (36, 24), (128, 80))
    ball('food-coconut', (1, 1, 1.05), lambda D: ramp([(.25, (.09, .04, .018)), (.5, (.23, .11, .045)), (.8, (.42, .24, .10))], noise(D, 7, 4, (3.2, 3.2, .5))), lambda D: .12 * noise(D, 7, 4, (3.2, 3.2, .5)), .12, (44, 30), (160, 96))
    ball('food-egg', (.86, .86, 1.12), of(plain((.86, .72, .58))), gloss=.4)
    m = mesh('food-tomato')
    m.lathe([(.02, .72), (.2, .80), (.6, .86), (.95, .45), (1.04, -.05), (.85, -.62), (.4, -.85), (.01, -.85)], TOMATO, ribs=5, deep=.06, grid=(32, 18), tex=(32, 32), gloss=1)
    for k in range(5):
        a = k / 5 * TAU
        m.leaf((0, 0, .76), (np.cos(a), np.sin(a), .1), (0, 0, 1), .62, .13, LEAF, .3, .02, share='leaf0', gloss=.4, swing=0, grid=(5, 7))
    mesh('food-banana').tube([(-.95, 0, .34), (-.62, 0, -.02), (0, 0, -.22), (.62, 0, -.02), (.98, 0, .40)], [.05, .20, .30, .32, .30, .20, .07], lambda U, V, P: np.where((np.abs(V - .5) > .47)[..., None], A((.10, .07, .02)), ramp([(.3, (.90, .58, .03)), (.8, (.95, .70, .08))], noise(P, 2, 3))),
                              grid=(12, 26), tex=(32, 64), gloss=.5)
    # what is left of food: drops, bits of peel, and the flat splash that sticks to a face
    ball('drop', (1, 1, 1), of(WHITE), gloss=1, grid=(12, 9), tex=(8, 8))
    mesh('bit').leaf((0, 0, -.5), (0, 0, 1), (0, -1, 0), 1, .45, WHITE, .5, .1, share='bit', swing=0, grid=(5, 6), tex=(16, 16), gloss=.8)
    for s in range(3):
        q = np.random.default_rng(s + 20)
        k, w, ph = q.integers(5, 9), q.uniform(.12, .3), q.uniform(0, 6, 3)
        edge = lambda a: 1 + w * np.sin(a * k + ph[0]) + .16 * np.sin(a * (k + 4) + ph[1]) + .10 * np.sin(a * 3 + ph[2])
        mesh('splat%d' % s).patch(lambda U, V: np.stack([V * edge(TAU * U) * np.cos(TAU * U), -.20 * np.sqrt(np.maximum(0, 1 - V ** 3)) * (1 + .5 * np.sin(TAU * U * 3 + ph[1]) * V * V), V * edge(TAU * U) * np.sin(TAU * U)], -1), WHITE, None, grid=(56, 9), tex=(8, 8), gloss=1)
    m = mesh('stalk')                                       # what grapes leave behind
    for k in range(9):
        a = (k - 4) * .38
        m.tube([(0, 0, -.1), (np.sin(a) * .4, -.1, .25 * np.cos(a)), (np.sin(a) * .85, -.2, .62 * np.cos(a))], [.05, .035, .025], STEM, grid=(6, 8), tex=(16, 32), share='stem', gloss=.3, swing=.6)
    m = mesh('bubble')
    m.blob(lambda D: D * A((1, .12, .5)) / np.maximum(1e-3, (np.abs(D[..., 0:1]) ** 4 + np.abs(D[..., 2:3]) ** 4 + np.abs(D[..., 1:2]) ** 2) ** .25), of(WHITE), grid=(48, 24), tex=(8, 8), gloss=.5)


def packed(m):
    """A mesh as bytes: name, counts, scale of places, then for each corner place (3 x 16 bits), normal and tangent (8 bits), uv (16 bits), gloss, sway."""
    v, f = np.concatenate(m.v), np.concatenate(m.f)
    assert m.n < 65536, m.name
    n, big = m.name.encode(), np.abs(v[:, :3]).max()
    row = np.zeros(len(v), [('p', '<i2', 3), ('n', 'i1', 3), ('t', 'i1', 3), ('uv', '<u2', 2), ('g', 'u1'), ('s', 'u1')])
    row['p'] = np.round(v[:, :3] / big * 32767)
    row['n'] = np.round(v[:, 3:6] * 127)
    hand = np.linalg.norm(v[:, 6:9], axis=1) > 1.5
    row['t'] = np.round(v[:, 6:9] / np.where(hand, 2, 1)[:, None] * 126)
    row['uv'] = np.round(np.clip(v[:, 9:11], 0, 1) * 65535)
    row['g'] = np.round(np.clip(v[:, 11], 0, 1) * 127) + hand * 128
    row['s'] = np.round(np.clip(v[:, 12], 0, 2) * 127)
    return struct.pack('<B', len(n)) + n + struct.pack('<iif', len(v), f.size, big) + row.tobytes() + f.astype('<u2').tobytes()


def store(a, name, q=90):
    c = np.where(a.col <= .0031308, a.col * 12.92, 1.055 * np.maximum(a.col, 1e-6) ** (1 / 2.4) - .055)
    Image.fromarray((np.clip(c, 0, 1) * 255 + .5).astype('u1')).save('%s/%s-c.jpg' % (OUT, name), quality=q, subsampling=0)
    Image.fromarray((np.clip(a.nrm * .5 + .5, 0, 1) * 255 + .5).astype('u1')).save('%s/%s-n.jpg' % (OUT, name), quality=q, subsampling=0)


def grow(f):
    """One head, or all small things together: each can be made on its own."""
    MESHES.clear()
    HEADS.clear()
    if f == 'parts':
        for g in (eyes, noses, cheeks, teeth, hair, rest, food):
            g()
        store(PARTS, 'parts')
        print('small things fill the picture down to', PARTS.y + PARTS.row, 'of', PARTS.h)
    else:
        globals()[f]()
        store(HEADS[f], 'head-' + f)
    return [packed(m) for m in MESHES], sum(len(x) for m in MESHES for x in m.f)


if __name__ == '__main__':
    names = ['parts', 'grape', 'artichoke', 'dragon', 'pineapple', 'lemon', 'potato', 'strawberry', 'onion', 'pepper', 'broccoli', 'eggplant', 'garlic', 'pumpkin', 'melon', 'banana', 'coconut']
    with ProcessPoolExecutor(4) as e:
        o = list(e.map(grow, names))
    b = [x for m, _ in o for x in m]
    open(OUT + '/fruit.bin', 'wb').write(struct.pack('<i', len(b)) + b''.join(b))
    print(len(b), 'meshes', sum(n for _, n in o), 'triangles')
