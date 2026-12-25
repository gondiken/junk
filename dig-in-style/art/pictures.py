"""The sixty sand pictures, 4 points to a grid cell: pictures.py <assets folder>. Flat sands only; the game draws the grains."""
import math
import os
import random
import sys
import numpy as np
import skia
from PIL import Image
import motifs as m

W, H = 576, 1088
# Sky from the top down, ground from the horizon down, then a, b, c, d for figures and patterns.
SHELVES = [
    dict(sky=['#c4512b', '#dc7434', '#e8963f', '#efb457'], land=['#b04a26', '#d9863c', '#8c3420', '#c9652f', '#e6a24a'], f=['#7a3a1c', '#3a1e26', '#1f7a78', '#f3dca4']),
    dict(sky=['#5b2b4c', '#8e3a58', '#c25560', '#e2836b'], land=['#a8434a', '#d9776a', '#6a2a44', '#c05a58', '#eda584'], f=['#f3c9a0', '#3c1830', '#f0a030', '#2f7d74']),
    dict(sky=['#e2a03c', '#e9bb5e', '#8fb08a', '#4f9488'], land=['#1f6f6a', '#2f8a7c', '#155450', '#3f9c86', '#1f6f6a'], f=['#d0482c', '#f6e2b2', '#152f38', '#eeb23a']),
    dict(sky=['#6f8f4a', '#9aae52', '#c9c066', '#e6c25a'], land=['#3f6a3a', '#5a8a42', '#2c4c30', '#7a9c48', '#3f6a3a'], f=['#c8452e', '#f5e4b8', '#2a241e', '#e8952f']),
    dict(sky=['#2b2450', '#44336e', '#6b4a86', '#9a6a94'], land=['#d9cfe0', '#a99ac0', '#7f6fa4', '#c4b6d4', '#8f7fb0'], f=['#f0e9ee', '#d2443a', '#1c1836', '#f0bd55']),
    dict(sky=['#201c3c', '#2e2a58', '#4a3a6c', '#7a4a6a'], land=['#a05a3c', '#c47a44', '#6e3a38', '#b4683c', '#dc9a54'], f=['#d8702c', '#f2dcae', '#17142c', '#f0c24e']),
    dict(sky=['#d8604c', '#e88a58', '#f0b066', '#f2cc7c'], land=['#4a7a3c', '#6a9a44', '#35602f', '#86ae50', '#4a7a3c'], f=['#c02c4a', '#f4c430', '#3a1c34', '#f7e6c0']),
    dict(sky=['#2a1a20', '#4c1f24', '#80292a', '#b8402a'], land=['#3a2226', '#5c2c2a', '#241519', '#7c3a2c', '#4a2426'], f=['#1d1216', '#e8542a', '#f7b733', '#f3dcb8']),
    dict(sky=['#e4b04a', '#d8c45c', '#9cb856', '#5e9c56'], land=['#2f6e48', '#4a8a4e', '#1f4f3a', '#6ca452', '#2f6e48'], f=['#d23c2e', '#17302a', '#f2a42c', '#f6e6b4']),
    dict(sky=['#17122e', '#2a1c4a', '#48245e', '#76306a'], land=['#a03c66', '#d05c5e', '#5e2258', '#e88a54', '#8a2f60'], f=['#f2e2c0', '#e2503a', '#f3b63c', '#2f8c86']),
]


def wave(y, amp, freq, phase, tilt=0):
    return [(x, y + amp * math.sin(x / W * 2 * math.pi * freq + phase) + tilt * (x / W - .5)) for x in range(-8, W + 9, 8)]


def band(p, top, h):
    p.poly(top + [(W + 8, H + 8), (-8, H + 8)], h)


def row(p, y, kind, a, b, r, size=20):
    """A strip of pattern, as sand pourers make it: bands with diamonds, teeth, scallops, drops."""
    n = max(4, round(W / (size * 2.1)))
    s = W / n
    p.poly([(-8, y), (W + 8, y), (W + 8, y + size * 2.3), (-8, y + size * 2.3)], a)
    c = y + size * 1.15
    for k in range(-1, n + 1):
        x = (k + .5) * s
        if kind == 0:
            p.poly([(x, c - size * .85), (x + s * .4, c), (x, c + size * .85), (x - s * .4, c)], b)
            p.poly([(x, c - size * .36), (x + s * .17, c), (x, c + size * .36), (x - s * .17, c)], a)
        elif kind == 1:
            p.poly([(x - s / 2, y + size * 2.3), (x, y + size * .3), (x + s / 2, y + size * 2.3)], b)
        elif kind == 2:
            p.path('M %f %f Q %f %f %f %f Z' % (x - s / 2, y, x, y + size * 4, x + s / 2, y), b)
            p.oval(x, y + size * .75, size * .3, size * .34, a)
        elif kind == 3:
            p.line([(x - s / 2, c + size * .6), (x, c - size * .6), (x + s / 2, c + size * .6)], b, size * .5)
        elif kind == 4:
            p.oval(x, c, size * .62, size * .62, b)
            p.oval(x, c, size * .26, size * .26, a)
        else:
            p.path('M %f %f Q %f %f %f %f Q %f %f %f %f Z' % (x - s * .42, c, x, c - size * 1.5, x + s * .42, c, x, c + size * 1.5, x - s * .42, c), b)
            p.line([(x - s * .2, c), (x + s * .2, c)], a, size * .2)


def scene(n):
    sh, k = n // 6, n % 6
    q = SHELVES[sh]
    r = random.Random(900 + n * 7)
    surf = skia.Surface(W, H)
    p = m.Pen(surf.getCanvas())
    a, b, c, d = q['f']
    p.c.clear(m.col(q['sky'][0]))
    horizon = 700 + r.randint(-50, 50)
    # The sky: wavy layers, the upper ones with a strip of pattern.
    for i, h in enumerate(q['sky']):
        y = 170 + i * (horizon - 170) / 4.0
        band(p, wave(y + r.uniform(-14, 14), r.uniform(8, 24), r.choice([1, 1.5, 2]), r.uniform(0, 6)), h)
    row(p, 246 + r.randint(0, 16), (n * 5 + sh) % 6, q['sky'][1] if k % 2 else c, d if k % 2 else q['sky'][3], r, 19 + k % 3 * 3)
    cx, cy = r.choice([130, 440]), 470 + r.randint(-30, 20)
    # The sun and the moon keep clear of what stands in front.
    if n not in (0, 6, 8, 12, 24, 27, 30, 33, 36): cx, cy = (112 if cx < 288 else 464), 352 + r.randint(0, 14)
    side = 1 if cx < 288 else -1
    X = 288 + side * 40
    dark = sh in (4, 5, 7, 9)
    if dark:
        for i in range(16):
            x, y = r.uniform(20, W - 20), r.uniform(310, horizon - 60)
            with p.at(x, y):
                m.star(p, d if i % 3 else q['f'][0], r.uniform(6, 13), 4)
    # The ground.
    hills = []
    for i, h in enumerate(q['land']):
        y = horizon + i * 62
        w = wave(y, 30 - i * 5, r.choice([.8, 1.1, 1.4]), r.uniform(0, 6))
        hills.append((w, h))

    def ground(x, i=0):
        w = hills[i][0]
        j = min(len(w) - 2, max(0, int((x + 8) / 8)))
        return w[j][1]

    def lay(i, j=99):
        for w, h in hills[i:j]:
            band(p, w, h)

    def on(f, x, s, i=0, dy=6, turn=0, flip=False):
        with p.at(x, ground(x, i) + dy, s, turn, flip):
            f()
    G1, G2 = q['land'][0], q['land'][3]
    if sh == 0:
        with p.at(cx, cy, 1.05):
            m.sun(p, d, c if k == 2 else a, 44)
        lay(0, 1)
        if k == 0: on(lambda: m.camel(p, a, b, c), X, 2.6)
        if k == 1: on(lambda: m.palm(p, b, c, '#4d9a6a'), X, 2.5); on(lambda: m.palm(p, b, c, '#4d9a6a'), X - side * 160, 1.6, flip=True)
        if k == 2: on(lambda: m.cactus(p, c, d, '#e8c04a'), X, 2.5); on(lambda: m.cactus(p, c, d, '#e8c04a'), X + side * 150, 1.3)
        if k == 3: on(lambda: m.lizard(p, c, d, b), 290, 2.3, dy=-40, turn=-6)
        if k == 4: on(lambda: m.horse(p, a, b, c), X, 2.7)
        if k == 5:
            for i, s in enumerate((1.2, 1.5, 1.8)): on(lambda: m.camel(p, a, b, c), 100 + i * 170, s)
        lay(1)
    elif sh == 1:
        with p.at(cx, cy, .9):
            m.sun(p, c, a, 40, 12)
        for x, s in ((60, 2.2), (520, 1.9)):
            p.poly([(x - 60 * s / 2, 900), (x + 60 * s / 2, 900), (x + 46 * s / 2, horizon - 150 * s / 2), (x - 40 * s / 2, horizon - 170 * s / 2)], q['land'][2])
        lay(0, 1)
        if k == 0: on(lambda: m.tower(p, a, d, b), X, 2.4); on(lambda: m.house(p, a, d, b), X - side * 130, 1.7)
        if k == 1: on(lambda: m.elephant(p, d, b, c), X, 2.5)
        if k == 2:
            for x, s in ((120, 1.6), (240, 2.0), (370, 1.7), (480, 1.3)): on(lambda: m.house(p, a, d if x < 300 else c, b), x, s)
        if k == 3: on(lambda: m.balloon(p, d, a, b), X, 2.5, dy=-90); on(lambda: m.house(p, a, c, b), X - side * 170, 1.2)
        if k == 4: on(lambda: m.windmill(p, a, d, b), X, 2.6)
        if k == 5: on(lambda: m.camel(p, a, b, d), X, 2.2); on(lambda: m.tower(p, a, d, b), X - side * 190, 1.6)
        lay(1)
    elif sh == 2:
        with p.at(cx, cy, .9):
            m.sun(p, a, b, 42)
        lay(0, 1)
        if k == 0: on(lambda: m.boat(p, c, b, a, d), X, 2.5, dy=16)
        if k == 1: on(lambda: m.whale(p, c, b, a), X - 20, 2.4, dy=20)
        if k == 2: on(lambda: m.lighthouse(p, b, a, d), 180, 2.3); on(lambda: m.boat(p, c, b, d, a), 440, 1.2, dy=12)
        if k == 3:
            on(lambda: m.fish(p, a, c, d), X, 2.7, dy=-90)
        if k == 4: on(lambda: m.swan(p, b, c, a), X, 2.6, dy=0)
        if k == 5:
            for x, s in ((110, 1.2), (290, 1.8), (470, 1.1)): on(lambda: m.boat(p, c, b, a if x != 290 else d, d), x, s, dy=14)
        lay(1)
        for i in range(3):
            with p.at(90 + i * 190, 905 + (i % 2) * 40, .6, 0, i % 2 == 0):
                m.fish(p, d, a, c)
    elif sh == 3:
        for x, hh, s in ((130, 300, 210), (430, 360, 240), (300, 220, 190)):
            y = horizon + 30
            p.poly([(x - s, y), (x, y - hh), (x + s, y)], q['land'][2])
            p.poly([(x - s * .27, y - hh * .73), (x, y - hh), (x + s * .27, y - hh * .73), (x + s * .1, y - hh * .64), (x, y - hh * .74), (x - s * .1, y - hh * .62)], b)
        lay(0, 1)
        if k == 0: on(lambda: m.bighorn(p, b, d, c), X, 2.7)
        if k == 1:
            for x, s in ((90, 1.9), (220, 2.5), (360, 2.1), (490, 2.6)): on(lambda: m.pine(p, G2, '#d9b84c', c), x, s)
        if k == 2: on(lambda: m.house(p, b, a, c), X, 2.4); on(lambda: m.pine(p, G2, d, c), X - side * 170, 2.3)
        if k == 3: on(lambda: m.balloon(p, a, b, c), X, 2.5, dy=-80)
        if k == 4: on(lambda: m.bird(p, a, c, b), 300, 2.5, dy=-150)
        if k == 5: on(lambda: m.windmill(p, b, a, c), X, 2.5); on(lambda: m.pine(p, G2, d, c), X - side * 180, 1.8)
        lay(1)
    elif sh == 4:
        with p.at(cx, cy):
            m.moon(p, d, 52)
        lay(0, 1)
        if k == 0: on(lambda: m.snowman(p, a, c, b), X, 2.3)
        if k == 1:
            for x, s in ((90, 2.2), (230, 2.8), (390, 2.4), (500, 1.9)): on(lambda: m.pine(p, '#3f7a74', '#2c5a62', c), x, s)
        if k == 2: on(lambda: m.house(p, b, a, d), X, 2.7); on(lambda: m.pine(p, '#3f7a74', '#2c5a62', c), X - side * 180, 2.2)
        if k == 3: on(lambda: m.owl(p, c, '#c9a9c8', d), X, 2.5)
        if k == 4: on(lambda: m.horse(p, a, c, b), X, 2.6)
        if k == 5: on(lambda: m.swan(p, a, q['sky'][2], b), X, 2.5)
        lay(1)
    elif sh == 5:
        with p.at(cx, cy):
            m.moon(p, d, 50)
        lay(0, 1)
        if k == 0: on(lambda: m.fox(p, a, b, c), X, 2.6)
        if k == 1: on(lambda: m.cactus(p, '#3f7f6a', c, d), X, 2.4); on(lambda: m.owl(p, a, b, c), X - side * 150, 1.2)
        if k == 2: on(lambda: m.camel(p, a, c, '#3f7f7a'), X, 2.5)
        if k == 3: on(lambda: m.owl(p, a, b, c), X, 2.6)
        if k == 4: on(lambda: m.lizard(p, '#3f8f7a', d, c), 290, 2.2, dy=-40, turn=5)
        if k == 5: on(lambda: m.fox(p, a, b, c), 200, 1.9); on(lambda: m.fox(p, '#e4964a', b, c), 410, 1.4, flip=True)
        lay(1)
    elif sh == 6:
        with p.at(cx, cy, .9):
            m.sun(p, d, b, 42)
        lay(0, 1)
        if k == 0: on(lambda: m.flower(p, a, b, c, G2), X, 2.6); on(lambda: m.flower(p, b, a, c, G2, 90, 7), X - side * 170, 1.6)
        if k == 1: on(lambda: m.butterfly(p, a, b, c), X, 2.9, dy=-130)
        if k == 2:
            for x, s in ((110, 2.0), (290, 2.6), (460, 2.1)): on(lambda: m.tulip(p, a if x != 290 else b, b if x != 290 else a, G2), x, s)
        if k == 3: on(lambda: m.turtle(p, '#c8782c', G2, c), X, 2.7)
        if k == 4: on(lambda: m.bird(p, c, a, b), 300, 2.6, dy=-140)
        if k == 5: on(lambda: m.flower(p, d, a, c, G2, 100, 12), 180, 2.2); on(lambda: m.butterfly(p, a, b, c), 420, 1.7, dy=-190)
        lay(1)
    elif sh == 7:
        lay(0, 1)
        if k == 0: on(lambda: m.volcano(p, a, b, c, d), 288, 2.5)
        if k == 1: on(lambda: m.lizard(p, b, c, a), 290, 2.3, dy=-40, turn=-5)
        if k == 2: on(lambda: m.elephant(p, '#8a4a3a', a, c), X, 2.5)
        if k == 3: on(lambda: m.bird(p, b, c, d), 300, 2.8, dy=-150)
        if k == 4: on(lambda: m.volcano(p, a, b, c, d), 180, 1.6); on(lambda: m.volcano(p, a, b, c, d), 420, 1.9)
        if k == 5: on(lambda: m.horse(p, b, c, a), X, 2.7)
        lay(1)
    elif sh == 8:
        with p.at(576 - cx, 350, .9):
            m.sun(p, a, c, 42)
        on(lambda: m.palm(p, b, G2, '#8fbf56'), 90 if side > 0 else 486, 2.6)
        lay(0, 1)
        if k == 0: on(lambda: m.parrot(p, a, b, '#2f7f8a', c), X, 2.6, dy=-120)
        if k == 1: on(lambda: m.turtle(p, c, a, b), X, 2.6)
        if k == 2: on(lambda: m.elephant(p, b, G2, a), X, 2.5)
        if k == 3: on(lambda: m.butterfly(p, c, a, b), X, 2.8, dy=-140)
        if k == 4: on(lambda: m.lizard(p, a, c, b), 290, 2.3, dy=-50, turn=6)
        if k == 5: on(lambda: m.parrot(p, c, b, a, d), 190, 1.9, dy=-130); on(lambda: m.parrot(p, a, b, c, d), 400, 1.9, dy=-90, flip=True)
        lay(1)
    else:
        lay(0, 1)
        if k == 0: on(lambda: m.rocket(p, a, b, c), X, 2.6, dy=-190, turn=14)
        if k == 1: on(lambda: m.planet(p, b, c, a), 290, 2.6, dy=-230)
        if k == 2: on(lambda: m.comet(p, c, b), 190, 2.6, dy=-170)
        if k == 3: on(lambda: m.sun(p, c, b, 44, 20), 290, 2.1, dy=-230)
        if k == 4: on(lambda: m.moon(p, c, 52), 300, 2.4, dy=-230); on(lambda: m.rocket(p, a, b, d), 130, 1.0, dy=-140, turn=30)
        if k == 5: on(lambda: m.planet(p, d, a, c), 390, 1.7, dy=-300); on(lambda: m.planet(p, b, c, a), 180, 1.6, dy=-150)
        lay(1)
    # The foot of the bottle: strips again.
    row(p, 948 + r.randint(-6, 6), (n * 5 + 2 + sh) % 6, q['land'][2], d if k % 2 else (c if sh not in (2, 3, 4, 5, 8) else a), r, 22)
    band(p, wave(1024, 7, 2, r.uniform(0, 6)), q['land'][1])
    band(p, wave(1052, 6, 1.5, r.uniform(0, 6)), q['land'][2])
    im = surf.makeImageSnapshot().toarray(colorType=skia.kRGB_888x_ColorType)[:, :, :3]
    return np.ascontiguousarray(im)


if __name__ == '__main__':
    out = sys.argv[1]
    sheet = Image.new('RGB', (12 * 146, 5 * 274))
    size = 0
    for n in range(60):
        im = Image.fromarray(scene(n)).quantize(48, dither=Image.Dither.NONE)
        f = '%s/pic%02d.png' % (out, n)
        im.save(f)
        size += os.path.getsize(f)
        sheet.paste(im.convert('RGB').resize((144, 272), Image.LANCZOS), (n % 12 * 146, n // 12 * 274))
    sheet.save('/tmp/pics.png')
    print(size)
