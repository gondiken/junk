"""The sheet of printed tin parts: wraps for engines and wagons, faces, stations, discs, emblems, little people."""
import os, sys
from multiprocessing import Pool
import numpy as np, skia
from PIL import Image
from litho import *
from boards import oval, box, blob, star, OUT

SIZE = 2048
WHITE = '#fbf6ea'
PLACE = {}


def region(name, x, y, w, h, f, *a, **k):
    PLACE[name] = (x, y, w, h, f, a, k)


# ---- Emblems: one for each train, drawn about 0,0 with a radius of 1 ---------------------------------------------------

def emblem(i):
    t = np.linspace(0, 2 * np.pi, 40, endpoint=False)
    if i == 0:
        return star(0, 0, 1, 5, .46)
    if i == 1:  # moon
        a = np.linspace(.62, 2 * np.pi - .62, 30)
        o = [(np.cos(q) * .95, np.sin(q) * .95) for q in a]
        b = np.linspace(2 * np.pi - .98, .98, 26)
        return path(o + [(.42 + np.cos(q) * .66, np.sin(q) * .66) for q in b])
    if i == 2:  # clover
        p = skia.Path()
        for q in (0, 1, 2):
            c = path([(np.sin(q * 2.094) * .5 + np.cos(v) * .47, -np.cos(q * 2.094) * .5 + .02 + np.sin(v) * .47) for v in t])
            p = c if q == 0 else skia.Op(p, c, skia.PathOp.kUnion_PathOp)
        return skia.Op(p, path([(-.07, 0), (.07, 0), (.24, .98), (-.02, .98)]), skia.PathOp.kUnion_PathOp)
    if i == 3:  # anchor
        p = box(-.13, -.62, .26, 1.4)
        for q in (box(-.5, -.42, 1.0, .22), path([(-.92, .12), (-.62, .2), (-.45, .5), (0, .66), (.45, .5), (.62, .2), (.92, .12), (.78, .66), (.35, .95), (0, 1.0), (-.35, .95), (-.78, .66)], True)):
            p = skia.Op(p, q, skia.PathOp.kUnion_PathOp)
        ring = skia.Op(oval(0, -.72, .29), oval(0, -.72, .12), skia.PathOp.kDifference_PathOp)
        return skia.Op(p, ring, skia.PathOp.kUnion_PathOp)
    if i == 4:  # crown
        p = path([(-.9, -.5), (-.45, 0), (0, -.78), (.45, 0), (.9, -.5), (.72, .62), (-.72, .62)])
        for x, y in ((-.9, -.56), (0, -.84), (.9, -.56)):
            p = skia.Op(p, oval(x, y, .14), skia.PathOp.kUnion_PathOp)
        return p
    p = path([(-.12, -.8), (.12, -.8), (.5, -.55), (.6, .1), (.88, .5), (-.88, .5), (-.6, .1), (-.5, -.55)], True, True)  # bell
    p = skia.Op(p, oval(0, .7, .22), skia.PathOp.kUnion_PathOp)
    return skia.Op(p, oval(0, -.88, .16), skia.PathOp.kUnion_PathOp)


def at(p, x, y, s):
    m = skia.Matrix()
    m.setScaleTranslate(s, s, x, y)
    q = skia.Path(p)
    q.transform(m)
    return q


def roundel(s, i):
    c = s.w / 2
    s.shape(box(-4, -4, s.w + 8, s.h + 8), WHITE, None, tint=1)
    if i == 5: s.shape(oval(c, c, c * .9), '#f3e6c4', INK, 5, .7)
    else: s.shape(oval(c, c, c * .9), '#f3e6c4' if i != 3 else '#f6ecd2', INK, 5, .7)
    s.shape(at(emblem(i), c, c + (3 if i == 0 else 0), c * (.68 if i != 3 else .66)), WHITE if i != 3 else INK, INK, 3, .85, tint=1 if i != 3 else 0, soft=2)


# ---- Wraps: the left side upside down on top, the roof across the middle, the right side below ---------------------------

SIDE = 100


def both(s, f):
    """Draws a side with 0,0 at its lower left, up being negative, on both flanks."""
    s.each(lambda c: (c.save(), c.translate(0, s.h)))
    f(s)
    s.each(lambda c: (c.restore(), c.save(), c.scale(1, -1)))
    f(s)
    s.each(lambda c: c.restore())


def rivets(s, x0, x1, y, gap=11, c=INK):
    for x in np.arange(x0 + gap / 2, x1, gap):
        s.shape(oval(x, y, 1.9), c, None, lift=.85)


def head(s, x, y, i):
    """A passenger printed in a window."""
    skin = ['#e9b48c', '#c98a5e', '#f0c7a0', '#8f5b3e'][i % 4]
    coat = [RED, '#46749c', '#5d8a5a', '#c79436', PLUM][i % 5]
    s.shape(path([(x - 11, y + 15), (x - 8, y + 5), (x + 8, y + 5), (x + 11, y + 15)]), coat, INK, 1.2)
    s.shape(oval(x, y - 1, 6.6, 7.6), skin, INK, 1.2)
    k = i % 5
    hair = ['#3b2620', '#7a4a26', '#c9963f', '#8d867e', '#2b211e'][(i * 3) % 5]
    if k == 0: s.shape(box(x - 6, y - 14, 12, 8), INK); s.shape(box(x - 9, y - 8, 18, 3), INK)
    elif k == 1: s.shape(path([(x - 8, y + 4), (x - 8, y - 5), (x, y - 10), (x + 8, y - 5), (x + 8, y + 4), (x + 5, y - 3), (x - 5, y - 3)]), hair, INK, 1)
    elif k == 2: s.shape(path([(x - 8, y - 4), (x - 5, y - 11), (x + 6, y - 11), (x + 8, y - 4)]), RED, INK, 1); s.shape(oval(x + 4, y - 12, 2.6), CREAM)
    elif k == 3: s.shape(path([(x - 7, y - 2), (x - 6, y - 9), (x + 5, y - 9.5), (x + 7, y - 2), (x + 3, y - 5), (x - 4, y - 5)]), hair, INK, 1)
    else: s.shape(oval(x, y - 7, 10, 3.6), MUSTARD, INK, 1); s.shape(oval(x, y - 9, 5, 4), MUSTARD, INK, 1)
    for d in (-2.6, 2.6): s.key.drawCircle(x + d, y - .5, 1.0, paint(INK))
    s.stroke(path([(x - 2.4, y + 3), (x, y + 4.3), (x + 2.4, y + 3)], False, True), '#7a3328', 1)
    s.col.drawCircle(x - 4, y + 2, 1.5, paint('#e08a72')); s.col.drawCircle(x + 4, y + 2, 1.5, paint('#e08a72'))


def window(s, x, y, w, h, who=-1, r=5, glass='#bcd3cf'):
    s.shape(box(x, y, w, h, r), glass, None, lift=.32, soft=1)
    if who >= 0:
        s.each(lambda c: (c.save(), c.clipPath(box(x, y, w, h, r), doAntiAlias=True)))
        head(s, x + w / 2 + (who % 3 - 1) * 2, y + h - 13, who)
        s.each(lambda c: c.restore())
    s.stroke(path([(x + w * .15, y + h * .55), (x + w * .5, y + 3)], False), '#eef4ea', 1.6)
    s.stroke(box(x, y, w, h, r), INK, 3)
    s.stroke(box(x - 2.5, y - 2.5, w + 5, h + 5, r + 2), '#d9a93f', 1.8)


def ground(s):
    s.shape(box(-9, -9, s.w + 18, s.h + 18), WHITE, None, tint=1)


def seams(s, *xs):
    for x in xs:
        s.shape(box(x - 2.5, -2, 5, s.h + 4), None, None, lift=.8, soft=1)
        s.stroke(path([(x - 3, 0), (x - 3, s.h)], False), INK, 1.4)
        s.dark(box(x + 1, 0, 8, s.h), .4, 2)


def roof(s, c=None, ribs=8, x0=0, x1=None):
    """The top; without a colour it is the train's own."""
    x1 = x1 or s.w
    b = box(x0, SIDE, x1 - x0, s.h - 2 * SIDE)
    if c: s.shape(b, c, None)
    for x in np.linspace(x0, x1, ribs + 1)[1:-1]:
        s.shape(box(x - 2, SIDE, 4, s.h - 2 * SIDE), None, None, lift=.72, soft=1)
        s.dark(box(x + 1, SIDE, 5, s.h - 2 * SIDE), .35, 1.5)
        s.stroke(path([(x - 2, SIDE), (x - 2, s.h - SIDE)], False), INK, .9)
    for y in (SIDE, s.h - SIDE):
        s.stroke(path([(x0, y), (x1, y)], False), '#f1e4c3', 6)
        s.stroke(path([(x0, y - 4), (x1, y - 4)], False), INK, 1.6)
        s.stroke(path([(x0, y + 4), (x1, y + 4)], False), INK, 1.6)


def skirt(s, y0=-20, c=INK, x0=0, x1=512):
    s.shape(box(x0, y0, x1 - x0, 24), c, None)
    s.stroke(path([(x0, y0), (x1, y0)], False), '#d9a93f', 3)
    rivets(s, x0, x1, y0 + 9, 14, '#8b7a63')


def coach(s, n, y=-84, h=42, who=0, gap=14, x0=16, x1=496):
    w = (x1 - x0 - gap * (n - 1)) / n
    for i in range(n): window(s, x0 + i * (w + gap), y, w, h, who + i * 7 if who >= 0 else -1)


def wrap_engine(s, k):
    ground(s)
    if k == 0:  # tank engine: boiler to 300, cab after
        seams(s, 40, 128, 216, 300)
        for x in (128, 216): s.shape(box(x - 9, 0, 18, s.h), '#d9a93f', INK, 1.4, .8)
        def f(s):
            s.shape(box(60, -78, 228, 60, 8), WHITE, INK, 2.6, .75, tint=1); s.stroke(box(67, -71, 214, 46, 5), '#f1e4c3', 3.4); rivets(s, 62, 286, -84, 10)
            s.shape(at(star(0, 0, 1), 174, -47, 17), '#f1e4c3', INK, 1.6)
            window(s, 352, -90, 60, 46, 3); s.stroke(box(326, -96, 176, 74, 6), '#f1e4c3', 3); s.shape(box(438, -90, 46, 64, 4), WHITE, INK, 2, .7, tint=1); skirt(s)
        both(s, f); roof(s, None, 5, 306)
    elif k == 1:  # tram
        def f(s):
            coach(s, 6, -88, 40, 2); s.shape(box(0, -44, 512, 10), '#f1e4c3', INK, 1.4); s.shape(box(0, -32, 512, 8), WHITE, INK, 1, tint=1); skirt(s)
            for x in (30, 440): s.shape(box(x - 14, -92, 50, 90, 4), WHITE, INK, 2, .6, tint=1); window(s, x - 6, -86, 34, 38)
        both(s, f); roof(s, '#efe0ba', 9)
    elif k == 2:  # streamliner
        def f(s):
            for i, h in enumerate((10, 6, 4)): s.shape(path([(0, -34 - i * 13), (380, -34 - i * 13), (512, -26 - i * 8), (512, -20 - i * 8), (380, -34 - i * 13 + h), (0, -34 - i * 13 + h)]), '#f1e4c3', INK, 1.3, .8)
            coach(s, 4, -92, 26, -1, 12, 22, 300); window(s, 334, -96, 62, 30, 5, 12); skirt(s, -16)
        both(s, f); seams(s, 100, 200, 312); s.shape(box(0, s.h / 2 - 9, 512, 18), '#f1e4c3', INK, 1.6, .7)
    elif k == 3:  # crocodile: nose, cab 170-342, nose
        seams(s, 170, 342)
        def f(s):
            for x0 in (14, 358):
                for i in range(6): s.shape(box(x0 + i * 23, -70, 15, 40, 3), mix(INK, '#6b5a4a', .3), INK, 1.3, .3)
                s.stroke(box(x0 - 7, -79, 152, 58, 5), '#f1e4c3', 2.6)
            window(s, 190, -90, 40, 44, 8); window(s, 282, -90, 40, 44, 11); s.shape(box(240, -92, 32, 72, 3), WHITE, INK, 2, .7, tint=1); skirt(s)
        both(s, f); roof(s, '#8d8a80', 5, 172, 340)
    elif k == 4:  # the old one: slatted barrel
        for i, y in enumerate(np.linspace(0, s.h, 23)[:-1]):
            s.shape(box(0, y, 330, s.h / 22), WHITE if i % 2 else '#d9cdb4', INK, 1.2, .66 if i % 2 else .5, tint=1)
        for x in (24, 118, 212, 306): s.shape(box(x - 8, 0, 16, s.h), '#d9a93f', INK, 1.8, .85); [s.shape(oval(x, y, 2.6), INK, None, lift=.9) for y in np.arange(12, s.h, 22)]
        def f(s): s.shape(box(330, -100, 190, 104), WHITE, INK, 2, tint=1); s.stroke(box(342, -88, 158, 64, 8), '#f1e4c3', 4); skirt(s, -18, INK, 330, 512)
        both(s, f); roof(s, '#a8774b', 8, 332)
    elif k == 5:  # diesel
        def f(s):
            for i in range(5): s.shape(box(30 + i * 52, -84, 38, 34, 3), '#4a4038', INK, 1.6, .3); [s.stroke(path([(33 + i * 52, y), (65 + i * 52, y)], False), '#a89a80', 1.6) for y in range(-78, -52, 6)]
            s.shape(path([(0, -44), (330, -44), (400, -58), (512, -58), (512, -30), (0, -30)]), '#f1e4c3', INK, 1.6, .7); window(s, 318, -94, 54, 34, 4); skirt(s, -20)
        both(s, f); roof(s, None, 9, 0, 390)
        for x in (70, 170, 270): s.shape(oval(x, s.h / 2, 26), '#4a4038', INK, 2.4, .3); [s.stroke(path([(x, s.h / 2), (x + 24 * np.cos(t), s.h / 2 + 24 * np.sin(t))], False), '#c9bb9a', 2.4) for t in np.arange(0, 6.2, .785)]
    elif k == 6:  # snow engine
        seams(s, 40, 150, 300)
        def f(s):
            for i in range(9): s.shape(path([(10 + i * 34, -24), (27 + i * 34, -24), (44 + i * 34, -78), (27 + i * 34, -78)]), '#f1e4c3' if i % 2 else INK)
            s.stroke(box(8, -80, 300, 58, 4), INK, 2.4); window(s, 350, -92, 58, 46, 13); s.shape(box(430, -92, 54, 70, 4), WHITE, INK, 2, .7, tint=1); skirt(s)
        both(s, f); roof(s, '#f7f3e4', 5, 306)
    else:  # moon rocket
        for x in range(0, 512, 64):
            seams(s, x + 32); [s.shape(oval(x + 32, y, 2.4), INK, None, lift=.9) for y in np.arange(8, s.h, 16)]
        s.shape(box(300, -5, 60, s.h + 10), '#f1e4c3', INK, 2)
        for i in range(14): s.shape(box(300 + (i % 2) * 30, i * s.h / 14, 30, s.h / 14), INK)
        def f(s):
            for x in (80, 160, 240): s.shape(oval(x, -56, 23), '#d9a93f', INK, 2.4, .85); s.shape(oval(x, -56, 16), '#bcd3cf', INK, 2, .3)
            head(s, 160, -55, 7)
        both(s, f)


def wrap_wagon(s, k):
    if k != 4: ground(s)
    if k == 0:  # coach
        def f(s): coach(s, 5, -88, 44, 0); s.shape(box(0, -38, 512, 7), '#f1e4c3', INK, 1.2); skirt(s)
        both(s, f); roof(s, None, 8)
    elif k == 1:  # goods van
        def f(s):
            for x in np.arange(0, 512, 25.6): s.stroke(path([(x, -100), (x, -20)], False), INK, 1.4); s.dark(box(x, -100, 6, 80), .3, 1)
            s.shape(box(186, -96, 140, 78), WHITE, INK, 3, .72, tint=1); s.stroke(path([(190, -92), (322, -22)], False), '#f1e4c3', 9); s.stroke(path([(322, -92), (190, -22)], False), '#f1e4c3', 9)
            s.shape(oval(94, -58, 26), '#f1e4c3', INK, 2.4); s.shape(blob(s.rng, 94, -55, 14, 13, 9, .08), RED, INK, 1.8); s.stroke(path([(94, -67), (98, -77)], False), INK, 3)
            s.shape(oval(418, -58, 26), '#f1e4c3', INK, 2.4); s.shape(blob(s.rng, 418, -55, 14, 13, 9, .08), '#7da04f', INK, 1.8); s.stroke(path([(418, -67), (422, -77)], False), INK, 3); skirt(s)
        both(s, f); roof(s, None, 12)
    elif k == 2:  # tank wagon
        seams(s, 24, 256, 488)
        for x in (130, 382): s.shape(box(x - 13, 0, 26, s.h), '#d9a93f', INK, 2, .8)
        def f(s): s.shape(path([(200, -58), (232, -84), (256, -92), (280, -84), (312, -58), (280, -32), (256, -26), (232, -32)], True, True), '#f1e4c3', INK, 2.4); s.shape(path([(256, -82), (270, -54), (256, -38), (242, -54)], True, True), '#5b8fb0', INK, 2)
        both(s, f)
    elif k == 3:  # circus
        def f(s):
            s.shape(box(20, -90, 472, 62, 8), '#5a3b3a', None, lift=.3)
            for j, x in enumerate((130, 370)): lion(s, x, -52) if j == 0 else bear(s, x, -52)
            for x in np.arange(20, 494, 21.5): s.stroke(path([(x, -90), (x, -28)], False), '#e7c15a', 4); s.stroke(path([(x + 2.5, -90), (x + 2.5, -28)], False), INK, 1)
            s.stroke(box(20, -90, 472, 62, 8), INK, 3); s.stroke(box(15, -95, 482, 72, 10), '#d9a93f', 3)
            for x in np.arange(0, 512, 32): s.shape(oval(x + 16, -20, 16, 11), '#f1e4c3' if x % 64 else RED, INK, 1.4)
            skirt(s, -16)
        both(s, f)
        for i in range(16): s.shape(box(i * 32, SIDE, 32, s.h - 2 * SIDE), '#f1e4c3', None) if i % 2 else None
        roof(s, None, 16)
    elif k == 4:  # open wagon: planks outside and a printed load on top
        ground(s)
        def f(s):
            for y in (-26, -48, -70, -92): s.stroke(path([(0, y), (512, y)], False), INK, 1.8); s.dark(box(0, y, 512, 6), .4, 1)
            for x in (6, 128, 256, 384, 500): s.shape(box(x - 6, -102, 13, 100), '#4a4038', INK, 1.4, .8); rivets(s, x - 5, x + 7, -80, 11, '#c9bb9a')
            s.shape(box(170, -66, 172, 34, 6), '#f1e4c3', INK, 2.2); rivets(s, 180, 334, -49, 26, INK); skirt(s)
        both(s, f)
    elif k == 5:  # observation car
        def f(s): coach(s, 3, -92, 52, 21, 18); s.shape(box(0, -34, 512, 8), '#d9a93f', INK, 1.2); skirt(s)
        both(s, f); roof(s, None, 6); [window(s, x, s.h / 2 - 20, 60, 40) for x in (60, 156, 296, 392)]
    elif k == 6:  # winter mail
        def f(s):
            s.shape(box(140, -88, 232, 58, 6), '#f1e4c3', INK, 2.6, .7); s.stroke(path([(140, -88), (256, -48), (372, -88)], False), INK, 2.6); s.shape(oval(256, -52, 11), RED, INK, 2)
            for x in (66, 446): window(s, x - 32, -88, 64, 44, int(x))
            skirt(s)
        both(s, f); roof(s, '#f7f3e4', 8)
    else:  # moon capsule
        seams(s, 60, 180, 332, 452)
        def f(s):
            for x in (120, 256, 392): s.shape(oval(x, -58, 27), '#d9a93f', INK, 2.4, .85); s.shape(oval(x, -58, 19), '#bcd3cf', INK, 2, .3); head(s, x, -56, x)
            skirt(s, -14)
        both(s, f); s.shape(box(0, s.h / 2 - 14, 512, 28), '#f1e4c3', INK, 2); [s.shape(at(star(0, 0, 1), x, s.h / 2, 10), INK) for x in range(32, 512, 64)]


def lion(s, x, y):
    s.shape(box(x - 40, y - 8, 62, 27, 11), '#e0a848', INK, 2); s.stroke(path([(x - 40, y), (x - 56, y - 14), (x - 60, y - 22)], False, True), '#a8642c', 4)
    for d in (-32, -20, 6, 16): s.shape(box(x + d, y + 12, 8, 13, 2), '#e0a848', INK, 1.4)
    s.shape(star(x + 28, y - 8, 24, 11, .78), '#b86a2c', INK, 1.8); s.shape(oval(x + 28, y - 7, 13, 12), '#ecc070', INK, 1.4)
    for d in (-5, 5): s.key.drawCircle(x + 28 + d, y - 10, 1.8, paint(INK))
    s.shape(path([(x + 25, y - 5), (x + 31, y - 5), (x + 28, y - 1)]), INK); s.stroke(path([(x + 22, y), (x + 28, y + 2), (x + 34, y)], False, True), INK, 1.4)


def bear(s, x, y):
    s.shape(box(x - 34, y - 10, 58, 30, 14), '#7a5238', INK, 2)
    for d in (-28, -14, 6, 14): s.shape(box(x + d, y + 12, 9, 13, 2), '#7a5238', INK, 1.4)
    for d in (-11, 11): s.shape(oval(x + 26 + d, y - 22, 6), '#7a5238', INK, 1.6)
    s.shape(oval(x + 26, y - 9, 16, 15), '#7a5238', INK, 1.8); s.shape(oval(x + 26, y - 3, 8, 6), '#d9b48a', INK, 1.2); s.shape(oval(x + 26, y - 6, 3, 2.3), INK)
    for d in (-6, 6): s.key.drawCircle(x + 26 + d, y - 13, 1.8, paint(INK))


# ---- Faces -------------------------------------------------------------------------------------------------------------

def face(s, k):
    ground(s)
    c = 128
    s.shape(box(-5, 214, 266, 60), INK); s.shape(box(-5, 208, 266, 8), '#d9a93f', INK, 1.4)
    if k in (0, 4, 6):
        s.shape(oval(c, 112, 90), WHITE, INK, 5, .75, tint=1); s.shape(oval(c, 112, 72), '#4a4038', INK, 3, .6, soft=3); s.shape(oval(c, 112, 60), '#6b6056', INK, 2, .75, soft=3)
        for t in np.arange(0, 6.2, np.pi / 6): s.shape(oval(c + 81 * np.cos(t), 112 + 81 * np.sin(t), 4), '#d9a93f', INK, 1.2, .9)
        s.stroke(path([(c - 34, 112), (c + 34, 112)], False), '#d9a93f', 9); s.shape(oval(c, 112, 13), '#d9a93f', INK, 2.4, .9)
        if k == 6:
            for i in range(8): s.shape(path([(i * 64 - 128, 256), (i * 64 - 96, 256), (i * 64 - 32, 170), (i * 64 - 64, 170)]), '#f1e4c3')
    elif k == 1 or k == 3:
        for x in (22, 98, 174): window(s, x, 34, 60, 78, 4 if x == 98 else -1, 6)
        s.shape(box(-5, 128, 266, 16), '#f1e4c3', INK, 2); s.shape(oval(c, 176, 22), '#fff3c4', INK, 4, .85); s.stroke(oval(c, 176, 27), '#d9a93f', 4)
    elif k == 2 or k == 7:
        s.shape(oval(c, 150, 26), '#fff3c4', INK, 4, .85); s.stroke(oval(c, 150, 32), '#d9a93f', 5)
        for i in range(3): s.stroke(path([(20, 70 + i * 20), (c, 92 + i * 20), (236, 70 + i * 20)], False, True), '#f1e4c3', 7)
    else:
        for x in (26, 138): window(s, x, 26, 92, 62, 9 if x == 138 else -1, 8)
        s.shape(path([(-5, 110), (c, 160), (261, 110), (261, 138), (c, 190), (-5, 138)]), '#f1e4c3', INK, 3); s.shape(oval(c, 128, 18), '#fff3c4', INK, 3.4, .85)
    for x in (44, 212): s.shape(oval(x, 232, 15), '#8b8478', INK, 3, .85)


def tail(s, k):
    ground(s)
    s.shape(box(-5, 214, 266, 60), INK); s.shape(box(-5, 208, 266, 8), '#d9a93f', INK, 1.4)
    if k == 0:
        s.shape(box(84, 60, 88, 150, 6), WHITE, INK, 3.4, .7, tint=1); window(s, 98, 74, 60, 60, -1, 6); s.stroke(box(20, 24, 216, 180, 10), '#f1e4c3', 5); rivets(s, 14, 242, 14, 16)
    else:
        for r in (100, 70): s.stroke(oval(128, 112, r), INK, 3)
        s.shape(oval(128, 112, 20), '#d9a93f', INK, 3, .85)
        for t in np.arange(0, 6.2, np.pi / 4): s.shape(oval(128 + 85 * np.cos(t), 112 + 85 * np.sin(t), 5), '#d9a93f', INK, 1.4, .9)
    for x in (44, 212): s.shape(oval(x, 232, 15), '#8b8478', INK, 3, .85)


# ---- Stations ----------------------------------------------------------------------------------------------------------

def bricks(s, c, h=16, w=34):
    s.col.clear(skia.Color(*rgb(c)))
    for j in range(int(s.h / h) + 1):
        for i in range(int(s.w / w) + 2):
            x = i * w - (j % 2) * w / 2
            if s.rng.uniform() < .3: s.col.drawPath(box(x + 1, j * h + 1, w - 2, h - 2), paint(mix(c, ['#b5674c', CREAM][s.rng.integers(2)], .3)))
            s.key.drawPath(box(x, j * h, w, h), paint('#8f7a58', 150, w=1.4))


def station_front(s):
    bricks(s, '#ead7ac')
    s.shape(box(-5, 240, 266, 20), '#7a5a48', INK, 2)
    a = path([(46, 262), (46, 128)] + [(128 - 82 * np.cos(t), 128 - 82 * np.sin(t)) for t in np.linspace(0, np.pi, 24)] + [(210, 262)])
    s.key.drawPath(a, paint(INK, w=30)); s.key.drawPath(a, paint('#f1e4c3', w=24))
    for t in np.linspace(0, np.pi, 11): s.stroke(path([(128 - 70 * np.cos(t), 128 - 70 * np.sin(t)), (128 - 96 * np.cos(t), 128 - 96 * np.sin(t))], False), INK, 2)
    s.key.drawPath(a, paint('#1c1513')); s.shape(a, '#1c1513', None, lift=.3)
    s.shape(box(-5, -5, 266, 24), WHITE, INK, 3, .8, tint=1)


def station_side(s):
    bricks(s, '#ead7ac')
    for x in (22, 104, 186): window(s, x, 74, 50, 86, -1, 22, '#f0d684'); s.shape(box(x - 6, 162, 62, 12), '#7f9f62', INK, 2, .8); [s.shape(oval(x + 4 + i * 11, 160, 6), RED if i % 2 else MUSTARD, INK, 1) for i in range(5)]
    s.shape(box(-5, 216, 266, 60), '#7a5a48', INK, 2); s.shape(box(-5, -5, 266, 26), WHITE, INK, 3, .8, tint=1)
    for x in range(0, 256, 32): s.shape(path([(x, 21), (x + 32, 21), (x + 16, 40)]), '#f1e4c3', INK, 1.8)


def station_roof(s):
    ground(s)
    for j in range(9):
        y = j * 30
        for i in range(10):
            x = i * 28 - (j % 2) * 14
            p = path([(x, y - 4), (x + 28, y - 4), (x + 28, y + 16), (x + 14, y + 29), (x, y + 16)], True)
            s.shape(p, WHITE if (i * 7 + j * 3) % 5 else '#e4d8c0', INK, 1.7, .6 + .05 * (i % 2), tint=1); s.dark(path([(x, y + 14), (x + 28, y + 14), (x + 28, y + 17), (x + 14, y + 30), (x, y + 17)]), .4, 1)


def disc(s, k):
    c = 128
    base = ['#e9b93c', '#4d7f8c', '#e9b93c', '#e9b93c'][k]
    s.col.clear(skia.Color(*rgb(base)))
    s.shape(oval(c, c, 122), base, INK, 5, .6, soft=2)
    if k == 1:
        for t in np.arange(0, 6.28, np.pi / 12): s.shape(path([(c + r * np.cos(t + a), c + r * np.sin(t + a)) for r, a in ((96, -.07), (117, -.05), (117, .05), (96, .07))]), '#f1e4c3', INK, 1.6, .8)
        s.shape(oval(c, c, 92), '#3f6d7b', INK, 3, .45)
        for t in (0, np.pi / 2, np.pi, -np.pi / 2): s.stroke(path([(c + 74 * np.cos(t + a), c + 74 * np.sin(t + a)) for a in np.linspace(-.42, .42, 12)], False), '#8fb7ba', 7)
    else:
        ring = [None, None, '#c8452f', '#2f7f86'][k]
        for i in range(24):
            t = i * np.pi / 12
            q = path([(c + r * np.cos(t + a), c + r * np.sin(t + a)) for r, a in ((99, -.065), (117, -.065), (117, .065), (99, .065))])
            if ring is None: s.shape(path([(c + r * np.cos(t + a), c + r * np.sin(t + a)) for r, a in ((103, -.05), (113, -.05), (113, .05), (103, .05))]), INK)
        if ring:
            p = skia.Op(oval(c, c, 119), oval(c, c, 92), skia.PathOp.kDifference_PathOp)
            s.shape(p, ring, INK, 2.4, .7)
            for i in range(12): s.shape(oval(c + 105 * np.cos(i * np.pi / 6), c + 105 * np.sin(i * np.pi / 6), 6), '#f1e4c3', INK, 1.4, .85)
        s.stroke(oval(c, c, 90), INK, 2.4)
        for t in np.arange(0, 6.28, np.pi / 8): s.stroke(path([(c + 20 * np.cos(t), c + 20 * np.sin(t)), (c + 84 * np.cos(t), c + 84 * np.sin(t))], False), '#cf9a24', 3)


def stripes(s):
    s.col.clear(skia.Color(*rgb('#f6ecd2')))
    for i in range(-2, 7): s.shape(path([(i * 64, -4), (i * 64 + 32, -4), (i * 64 + 32 - 60, s.h + 4), (i * 64 - 60, s.h + 4)]), RED, INK, 2)


def swatch(s, c):
    s.col.clear(skia.Color(*rgb(c)))


def token(s, done):
    c = s.w / 2
    s.col.clear(skia.Color(*rgb('#cfc3a8' if not done else WHITE)))
    if done: s.shape(box(-4, -4, s.w + 8, s.h + 8), WHITE, tint=1)
    s.shape(oval(c, c, c * .93), None, INK, 4, .7)
    s.stroke(oval(c, c, c * .8), '#f1e4c3' if done else '#8f8468', 4)


def number(s, n):
    s.shape(oval(32, 32, 30), '#f3e6c4', INK, 3, .7)
    f = skia.Font(skia.Typeface.MakeFromFile(os.path.join(os.path.dirname(os.path.abspath(__file__)), 'fonts/chango.ttf')), 40)
    p = f.getPath(f.textToGlyphs(str(n))[0])
    b = p.getBounds()
    m = skia.Matrix(); m.setTranslate(32 - b.centerX(), 32 - b.centerY()); p.transform(m)
    s.shape(p, INK, None, lift=.85)


def master(s, i):
    """A stationmaster, printed flat and cut out, with a flag raised in one hand."""
    x, r = 62, s.rng
    coat = ['#b8402f', '#2f5f97', '#3d7a4a', '#d8c9a0', '#6d4679', '#453d3c'][i]
    skin = ['#e9b48c', '#9a6444', '#f0c7a0', '#c98a5e', '#e9b48c', '#7a4c34'][i]
    hair = ['#8d867e', '#2b211e', '#b5652c', '#2b211e', '#c9963f', '#2b211e'][i]
    wide = [30, 25, 27, 32, 24, 28][i]
    p = path([(x - wide + 4, 218), (x - wide, 150), (x - wide + 5, 112), (x - 10, 104), (x + 10, 104), (x + wide - 5, 112), (x + wide, 150), (x + wide - 4, 218)], True)
    arm = path([(x + wide - 12, 116), (x + wide + 6, 92), (x + wide + 11, 62), (x + wide + 23, 64), (x + wide + 18, 100), (x + wide - 6, 136)], True)
    s.stroke(path([(x + wide + 17, 66), (x + wide + 17, 6)], False), INK, 6); s.stroke(path([(x + wide + 17, 66), (x + wide + 17, 6)], False), '#c08a2a', 2.6)
    s.shape(path([(x + wide + 15, 6), (x + wide - 32, 10), (x + wide - 24, 24), (x + wide - 34, 38), (x + wide + 15, 36)], True), '#f1e4c3', INK, 3.2, .8); s.shape(at(emblem(i), x + wide - 5, 22, 10), coat, INK, 1.2)
    s.shape(arm, coat, INK, 3.4, .75, soft=1); s.shape(oval(x + wide + 17, 58, 8), skin, INK, 2.8, .8)
    s.shape(box(x - 18, 206, 15, 16), INK); s.shape(box(x + 3, 206, 15, 16), INK)
    s.shape(p, coat, INK, 3.6, .75, soft=2); s.dark(path([(x + 6, 106), (x + wide, 112), (x + wide, 218), (x + 12, 218)]), .35, 2)
    s.shape(path([(x - wide + 4, 122), (x - wide - 3, 160), (x - wide + 7, 172), (x - wide + 16, 160), (x - wide + 16, 126)], True, True), coat, INK, 3, .8); s.shape(oval(x - wide + 7, 173, 7), skin, INK, 2.4)
    for y in (128, 146, 164, 182): s.shape(oval(x - 5, y, 3.2), MUSTARD, INK, 1.2, .9); s.shape(oval(x + 7, y, 3.2), MUSTARD, INK, 1.2, .9)
    s.shape(oval(x, 82, 21, 23), skin, INK, 3.4, .8, soft=2); s.shape(oval(x - 21, 84, 5, 6), skin, INK, 2.2); s.shape(oval(x + 21, 84, 5, 6), skin, INK, 2.2)
    for d in (-8, 8): s.key.drawCircle(x + d, 80, 2.7, paint(INK)); s.col.drawCircle(x + d * 1.6, 90, 4.4, paint('#de8268'))
    s.shape(oval(x, 87, 4, 3.4), mix(skin, '#c8643c', .35), INK, 1.6)
    if i in (0, 3): s.shape(path([(x - 16, 93), (x, 90), (x + 16, 93), (x + 9, 99), (x, 96), (x - 9, 99)], True), hair, INK, 2)
    elif i == 1: s.shape(path([(x - 21, 84), (x - 17, 108), (x, 114), (x + 17, 108), (x + 21, 84), (x + 10, 94), (x - 10, 94)], True), hair, INK, 2); s.stroke(path([(x - 5, 100), (x + 5, 100)], False), '#d98a78', 2.6)
    else: s.stroke(path([(x - 8, 95), (x, 99), (x + 8, 95)], False, True), '#7a3328', 2.6)
    if i in (2, 4): [s.shape(path([(x + d * 17, 72), (x + d * 27, 88), (x + d * 22, 106), (x + d * 17, 94)], True, True), hair, INK, 2) for d in (-1, 1)]
    s.shape(path([(x - 23, 68), (x - 21, 50), (x + 21, 50), (x + 23, 68)]), coat if i != 3 else '#453d3c', INK, 3.2, .85); s.shape(box(x - 23, 61, 46, 8), '#d9a93f', INK, 2); s.shape(path([(x - 26, 69), (x + 26, 69), (x + 18, 75), (x - 18, 75)]), INK)


for i in range(8):
    region(f'engine{i}', (i % 4) * 512, (i // 4) * 288, 512, 288, wrap_engine, i)
    region(f'wagon{i}', (i % 4) * 512, 576 + (i // 4) * 288, 512, 288, wrap_wagon, i)
    region(f'face{i}', i * 256, 1152, 256, 256, face, i)
for i, (n, f, a) in enumerate((('front', station_front, ()), ('side', station_side, ()), ('roof', station_roof, ()), ('disc0', disc, (0,)), ('disc1', disc, (1,)), ('disc2', disc, (2,)), ('disc3', disc, (3,)), ('stripes', stripes, ()))):
    region(n, i * 256, 1408, 256, 256, f, *a)
for i in range(6): region(f'emblem{i}', i * 160, 1664, 160, 160, roundel, i)
for i in range(6): region(f'master{i}', i * 128, 1824, 128, 224, master, i, ground=None)
for i in range(10): region(f'num{(i + 1) % 10}', *((1792 + (i % 4) * 64, 1664 + (i // 4) * 64) if i < 8 else (1984, 1824 + (i - 8) * 64)), 64, 64, number, (i + 1) % 10)
region('tail0', 960, 1664, 256, 256, tail, 0)
region('tail1', 1216, 1664, 256, 256, tail, 1)
region('token0', 1472, 1664, 160, 160, token, 0)
region('token1', 1632, 1664, 160, 160, token, 1)
for i, (n, c) in enumerate((('ink', '#35302c'), ('cream', '#f1e4c3'), ('red', RED), ('wood', '#9a6b42'), ('brass', '#d9a93f'), ('gold', '#efc04a'), ('steel', '#a9a59a'), ('green', '#6f9a5c'))):
    region(n, 1472 + (i % 4) * 128, 1824 + (i // 4) * 112, 128, 112, swatch, c)


def work(n):
    x, y, w, h, f, a, k = PLACE[n]
    s = Sheet(w, h, seed=sum(map(ord, n)) * 7, ground=k.get('ground', CREAM))
    f(s, *a)
    return n, s.finish(dots=4.2, slip=.8, wear=.55 if n[:3] in ('eng', 'wag', 'roo') else .3)


if __name__ == '__main__':
    col, extra, rel = np.zeros((SIZE, SIZE, 3), np.uint8), np.zeros((SIZE, SIZE, 3), np.uint8), np.full((SIZE, SIZE, 3), 128, np.uint8)
    with Pool(3) as p:
        for n, f in p.imap_unordered(work, PLACE):
            x, y, w, h = PLACE[n][:4]
            sl = (slice(y, y + h), slice(x, x + w))
            col[sl] = f['col']
            extra[sl] = np.stack([f['tint'], f['alpha'], f['metal']], -1)
            rel[sl] = np.stack([f['nx'], f['ny'], f['metal']], -1)
    Image.fromarray(col).save(f'{OUT}/parts.jpg', quality=88, subsampling=0)
    Image.fromarray(extra).save(f'{OUT}/parts_mask.jpg', quality=80, subsampling=0)
    Image.fromarray(rel).save(f'{OUT}/parts_press.jpg', quality=84, subsampling=0)
    with open(f'{OUT}/parts.txt', 'w') as o:
        for n, v in PLACE.items(): o.write('%s %d %d %d %d\n' % ((n,) + v[:4]))
