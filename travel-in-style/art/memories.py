"""Four pictures of that night, forty years ago. The game shows them without a word: storm, baby, walk, lantern."""
import math
import numpy as np
from paint import *

W, H = 960, 720
NIGHT, INKC, RED, WARM = '#2c3560', '#1d1a30', '#b8362c', '#ffd88a'


def sky(s, a, b, seed=3):
    s.fill(box(-10, -10, W + 10, H + 10), a, ang=2)
    s.dry(box(-10, -10, W + 10, 260), b, ang=3, much=.6, soft=40)
    for i in range(5): s.dry(blob(*[(120 + i * 190 + math.cos(k) * 170, 90 + (i * 53 + seed * 20) % 110 + math.sin(k) * 46) for k in np.linspace(0, 6.28, 9)[:-1]]), dark(a, .35), ang=4, much=.55, soft=18)


def hill(s, pts, col, ang=12):
    p = blob(*pts); s.fill(p, col, ang=ang); s.dry(moved(p, 0, 26), dark(col, .4), ang=ang, much=.55, soft=24, inside=p); s.dry(moved(p, -8, -14), light(col, .16), ang=ang, much=.35, soft=14, inside=p)


def rain(s, n=90, a=.55):
    for i in range(n):
        x, y = (i * 397) % (W + 200) - 60, (i * 211) % H; s.line([(x, y), (x - 26, y + 70)], 3, '#a9bbdd', a=a * (.5 + (i % 5) / 10))


def bus(s, x, y, k, lit=True, face=-1):
    """The double-decker from the side; its lamps to the left if face is -1."""
    f = lambda a, b: (x + face * a * k, y + b * k)
    def q(a, b, c, d, r=0): (x0, y0), (x1, y1) = f(a, b), f(c, d); return box(min(x0, x1), y0, max(x0, x1), y1, r * k)
    s.fill(q(-130, -210, 130, -10, 22), RED, ang=2); s.dry(q(-130, -60, 130, -10, 10), dark(RED, .5), ang=2, much=.6, soft=8); s.fill(q(-126, -116, 126, -104), '#f1dfb0')
    for r, t in ((-192, -124), (-96, -46)):
        for i in range(4): s.fill(q(-114 + i * 58, r, -66 + i * 58, t, 7), WARM if lit else INKC, ang=5, rough=.5)
    for c in (-78, 82): px, py = f(c, -8); s.fill(oval(px, py, 27 * k, 27 * k), INKC); s.fill(oval(px, py, 11 * k, 11 * k), '#8d949c')
    px, py = f(130, -34); s.fill(oval(px, py, 8 * k, 9 * k), '#fff4cc')
    return px, py


def beam(s, px, py, far, spread, a=.34):
    for k in range(3): s.fill(poly((px, py - 5), (px + far, py - spread * (1 - k * .27)), (px + far, py + spread * (1 - k * .27) + 24), (px, py + 5)), '#ffe9a8', a=a * .5, rough=.4)


def storm():
    s = Sheet(W, H); sky(s, NIGHT, '#46518a')
    hill(s, [(-60, 420), (160, 210), (330, 300), (520, 120), (760, 260), (1040, 160), (1040, 800), (-60, 800)], '#262c50', 60)
    hill(s, [(-60, 520), (260, 430), (560, 470), (1040, 330), (1040, 800), (-60, 800)], '#1f2442', 20)
    s.fill(poly((-20, 640), (1000, 500), (1000, 570), (-20, 730)), '#4a4a68', ang=-8); s.dry(poly((-20, 690), (1000, 540), (1000, 570), (-20, 730)), INKC, ang=-8, much=.6, soft=8)
    for x, y, h in ((90, 560, 150), (170, 530, 120), (850, 440, 140), (925, 430, 110)):
        for j in range(3): s.fill(poly((x - 34 + j * 7, y - j * h * .27), (x + 34 - j * 7, y - j * h * .27), (x - 14, y - h * .5 - j * h * .27)), '#161a30', ang=70)
    px, py = bus(s, 560, 594, 1.05); beam(s, px, py, -520, 104); rain(s); return s


def person(s, x, y, k, coat, cap=None, back=False, skin='#d9a077', hair='#5a3a26'):
    """Somebody small and simple, as one remembers people."""
    s.line([(x - 11 * k, y - 60 * k), (x - 12 * k, y)], 17 * k, INKC); s.line([(x + 11 * k, y - 60 * k), (x + 13 * k, y)], 17 * k, INKC)
    b = blob((x - 24 * k, y - 142 * k), (x + 24 * k, y - 142 * k), (x + 34 * k, y - 46 * k), (x, y - 40 * k), (x - 34 * k, y - 46 * k)); s.fill(b, coat, ang=84); s.dry(moved(b, 14 * k, 0), dark(coat, .5), ang=84, much=.6, soft=8, inside=b)
    if back: s.fill(oval(x, y - 156 * k, 15 * k, 20 * k), skin); [s.fill(oval(x + d * k, y - 166 * k, 5 * k, 8 * k), skin) for d in (-22, 22)]
    s.fill(oval(x, y - 168 * k, 22 * k, 24 * k), hair if back else skin, rough=.6)
    if not back: s.fill(blob((x - 23 * k, y - 172 * k), (x, y - 198 * k), (x + 23 * k, y - 172 * k), (x, y - 180 * k)), hair); [s.fill(oval(x + d * k, y - 164 * k, 2.6 * k, 3.4 * k), INKC, rough=0) for d in (-8, 8)]
    if cap: s.fill(box(x - 25 * k, y - 198 * k, x + 25 * k, y - 178 * k, 9 * k), cap); s.fill(box(x - 27 * k, y - 182 * k, x + 27 * k, y - 174 * k, 3 * k), INKC)


def baby():
    s = Sheet(W, H); s.fill(box(-10, -10, W + 10, H + 10), '#8a4a32', ang=2); s.dry(box(-10, 480, W + 10, H), '#4a2a26', ang=1, much=.7, soft=30)
    s.fill(oval(480, 330, 470, 330), '#d98a4a', a=.55); s.fill(oval(480, 330, 330, 240), '#f0b45e', a=.6)
    for x in (30, 360, 690):
        s.fill(box(x, 60, x + 250, 330, 26), NIGHT, ang=4); s.line([(x + 4, 336), (x + 246, 336)], 11, '#f1dfb0', soft=False)
        for i in range(9): s.line([(x + 24 + i * 25, 80 + i * 37 % 90), (x + 12 + i * 25, 150 + i * 37 % 90)], 3, '#a9bbdd', a=.6)
    s.fill(box(-10, 560, W + 10, 620), '#2f7f78', ang=2); s.fill(box(250, 400, 720, 640, 30), '#2f7f78', ang=88); s.dry(box(250, 560, 720, 640), '#17403f', much=.6, soft=16)
    # The mother, with a bundle; beside her the young conductor, singing.
    m = blob((370, 380), (500, 372), (560, 620), (430, 660), (310, 630)); s.fill(m, '#a0415f', ang=80); s.dry(moved(m, 34, 0), '#4a1f34', ang=80, much=.6, soft=20, inside=m)
    s.fill(blob((374, 300), (440, 232), (506, 300), (512, 400), (366, 400)), '#3a2620', ang=80); s.fill(oval(442, 312, 48, 56), '#e8b48a'); s.line([(420, 314), (432, 319)], 4, INKC); s.line([(454, 320), (466, 316)], 4, INKC); s.line([(430, 340), (444, 347), (458, 339)], 5, '#8a3a34')
    b = blob((382, 470), (470, 436), (556, 458), (540, 530), (440, 552), (376, 520)); s.fill(b, '#fbeed2', ang=20); s.dry(moved(b, 6, 22), '#d8b88a', ang=20, much=.5, soft=10, inside=b); s.fill(box(420, 490, 460, 512, 5), RED, rough=.5); s.fill(oval(524, 470, 25, 23), '#f0bd98'); s.line([(516, 471), (521, 474)], 3, INKC); s.line([(530, 474), (535, 471)], 3, INKC)
    s.line([(350, 420), (360, 510), (420, 530)], 40, '#a0415f', 26); s.fill(oval(424, 530, 17, 14), '#e8b48a')
    c = blob((620, 370), (740, 372), (780, 660), (690, 690), (600, 660)); s.fill(c, '#2f3f78', ang=84); s.dry(moved(c, 40, 0), '#171f42', ang=84, much=.6, soft=20, inside=c); [s.fill(oval(676, 430 + i * 48, 7, 7), '#f0c45a', rough=.3) for i in range(4)]
    s.fill(oval(672, 300, 47, 56), '#f0c09a'); s.fill(blob((628, 280), (672, 250), (720, 284), (716, 254), (672, 236), (630, 252)), '#b87a3a'); s.fill(box(618, 214, 728, 256, 18), '#2f3f78'); s.fill(box(612, 246, 716, 262, 5), INKC); s.fill(oval(672, 234, 10, 10), '#f0c45a')
    s.fill(oval(652, 300, 4, 6), INKC, rough=0); s.fill(oval(686, 300, 4, 6), INKC, rough=0); s.fill(oval(664, 330, 9, 11), '#7a2a30', rough=.3); s.line([(640, 420), (600, 500), (560, 512)], 38, '#2f3f78', 24); s.fill(oval(552, 512, 16, 14), '#f0c09a')
    for x, y in ((590, 200), (560, 150), (612, 120)): s.fill(oval(x, y, 11, 8, -20), '#fff4cc', rough=.4); s.line([(x + 9, y - 2), (x + 9, y - 40)], 4, '#fff4cc')
    return s


def walk():
    s = Sheet(W, H); sky(s, '#28305a', '#3f4a80', 5)
    hill(s, [(-60, 330), (180, 120), (470, 30), (760, 130), (1040, 280), (1040, 800), (-60, 800)], '#343a62', 70)
    a = lambda k: poly(*[(480 + math.cos(t) * 178 * k, 520 - math.sin(t) * 250 * k) for t in np.linspace(0, math.pi, 25)]); s.fill(a(1.18), '#7a7a96', ang=88); [s.line([(480 + math.cos(t) * 182, 520 - math.sin(t) * 256), (480 + math.cos(t) * 206, 520 - math.sin(t) * 290)], 4, INKC, a=.7) for t in np.linspace(.1, 3.04, 15)]; s.fill(a(1), '#0e0c1a')
    s.fill(poly((330, 516), (630, 516), (1100, 760), (-140, 760)), '#5a5a78', ang=4); s.dry(poly((330, 516), (630, 516), (700, 560), (260, 560)), INKC, much=.7, soft=14, ang=2)
    s.fill(poly((400, 760), (560, 760), (500, 500), (462, 500)), '#ffe9a8', a=.30); s.fill(poly((250, 760), (710, 760), (540, 500), (424, 500)), '#ffe9a8', a=.20)
    person(s, 480, 560, .86, '#3b4a6e', '#31405f', True, hair='#4a342c')
    b = box(212, 612, 330, 700, 12); s.fill(b, '#8f5a33', ang=5); s.dry(moved(b, 8, 40), '#4a2a1c', much=.6, soft=10, inside=b); s.line([(250, 612), (254, 590), (290, 590), (294, 612)], 8, '#4a2a1c'); s.line([(236, 614), (236, 698)], 7, '#c69a3a'); s.line([(306, 614), (306, 698)], 7, '#c69a3a'); rain(s, 70, .5); return s


def lantern():
    s = Sheet(W, H); s.fill(box(-10, -10, W + 10, H + 10), '#0e0c1a', ang=2); s.dry(box(-10, -10, W + 10, H + 10), '#2a2440', ang=30, much=.4, soft=30)
    a = lambda k: poly(*([(610 + math.cos(t) * 150 * k, 520 - math.sin(t) * 260 * k) for t in np.linspace(0, math.pi, 25)])); s.fill(a(1), '#5a6aa0', ang=3); s.dry(a(1), '#e8a878', ang=2, much=.5, soft=30); s.fill(poly((462, 470), (560, 420), (680, 440), (758, 470), (758, 522), (462, 522)), '#39406a', ang=5)
    s.fill(poly((462, 518), (758, 518), (980, 760), (60, 760)), '#3a3450', ang=4); s.fill(poly((560, 520), (690, 520), (760, 760), (240, 760)), '#ffd88a', a=.24)
    s.fill(oval(588, 450, 120, 112), '#ffd88a', a=.26); s.fill(oval(588, 450, 64, 60), '#ffe9a8', a=.45)
    person(s, 640, 540, .58, '#c8402f', hair='#7a4a26'); s.line([(622, 478), (596, 440)], 13, '#c8402f'); s.line([(596, 440), (592, 420), (582, 420), (580, 440)], 3, '#c69a3a'); s.fill(box(574, 438, 604, 472, 6), '#c69a3a'); s.fill(box(579, 443, 599, 467, 4), '#fffbe0', rough=.3)
    person(s, 300, 742, 1.75, '#2b2f4e', '#252a48', True, hair='#4a342c'); s.line([(330, 520), (368, 610), (420, 590)], 40, '#2b2f4e', 28); s.fill(oval(430, 584, 17, 17), '#b8815e'); return s


def wait():
    """She waits at a stop, he looks out of a ship: the same moon over both."""
    s = Sheet(W, H); sky(s, '#28305a', '#4a5590', 7); s.fill(oval(480, 150, 74, 74), '#ffe9a8', a=.25); s.fill(oval(480, 150, 50, 50), '#fff4cc')
    hill(s, [(-60, 430), (180, 360), (430, 440), (560, 800), (-60, 800)], '#2f4a4c', 14); s.fill(poly((-10, 640), (500, 600), (520, 730), (-10, 730)), '#4a4a68', ang=-3)
    s.line([(86, 640), (86, 350)], 10, INKC, soft=False); s.fill(oval(86, 346, 40, 40), RED); s.fill(oval(86, 346, 26, 26), '#fdf6ea'); s.line([(78, 334), (96, 334), (84, 360)], 6, INKC, soft=False)
    s.fill(oval(260, 560, 190, 110), '#ffd88a', a=.16)
    b = box(196, 560, 330, 640, 10); s.fill(b, '#8f5a33', ang=4); s.dry(moved(b, 6, 36), '#4a2a1c', much=.6, soft=10, inside=b); [s.line([(x, 562), (x, 638)], 7, '#c69a3a') for x in (222, 304)]
    k = blob((214, 470), (296, 470), (330, 560), (350, 600), (300, 622), (226, 600), (200, 560)); s.fill(k, '#8a2f4a', ang=80); s.dry(moved(k, 20, 6), '#3a1626', ang=80, much=.6, soft=12, inside=k)
    [s.line([(x, 606), (x + 6, 668)], 12, '#e8b48a') for x in (290, 318)]; [s.fill(blob((x - 8, 676), (x + 2, 660), (x + 22, 672), (x + 24, 680)), RED, rough=.4) for x in (292, 320)]
    s.fill(oval(256, 424, 34, 40), '#f0c09a'); s.fill(blob((218, 430), (222, 386), (258, 376), (294, 390), (288, 402), (240, 408), (234, 452)), '#4a2a1c'); s.fill(blob((206, 396), (222, 366), (262, 350), (298, 372), (308, 394)), '#8a2f4a'); s.fill(oval(286, 366, 8, 8), RED); s.line([(262, 424), (274, 420)], 4, INKC); s.line([(262, 446), (274, 447)], 4, '#8a3a34')
    q = blob((560, 520), (1000, 480), (1000, 800), (540, 800), (520, 640)); s.fill(poly((470, 800), (560, 430), (1000, 400), (1000, 800)), '#3a4f7a', ang=3); s.dry(poly((470, 800), (540, 560), (1000, 540), (1000, 800)), '#8fb0d8', ang=2, much=.45, soft=18)
    h = poly((560, 440), (1000, 400), (1000, 690), (640, 690)); s.fill(h, '#e8e0d0', ang=2); s.dry(moved(h, 0, 90), '#8a7f88', ang=2, much=.6, soft=24, inside=h); s.fill(poly((640, 660), (1000, 660), (1000, 720), (660, 720)), RED, ang=2)
    s.fill(oval(780, 545, 112, 112), '#c69a3a'); s.fill(oval(780, 545, 92, 92), '#ffd88a'); [s.fill(oval(780 + math.cos(i * .785) * 102, 545 + math.sin(i * .785) * 102, 5, 5), '#6b4a1a', rough=.2) for i in range(8)]
    s.fill(blob((720, 612), (736, 584), (780, 572), (824, 584), (840, 612), (780, 636)), '#4a5a8a', ang=80)
    s.fill(oval(780, 532, 36, 42), '#d9a077'); s.fill(blob((742, 524), (752, 486), (790, 480), (820, 500), (816, 520), (780, 504)), '#3a2620'); s.line([(758, 530), (768, 527)], 4, INKC); s.line([(786, 527), (796, 530)], 4, INKC); s.line([(768, 556), (786, 555)], 4, '#8a3a34'); s.fill(poly((752, 494), (806, 488), (800, 462), (758, 466)), '#fdf6ea', rough=.5)
    return s


ALL = dict(wait=wait, storm=storm, baby=baby, walk=walk, lantern=lantern)
if __name__ == '__main__':
    from PIL import Image
    o = Image.new('RGB', (W, H))
    for i, f in enumerate(list(ALL.values())[:4]): o.paste(f().image().convert('RGB').resize((W // 2, H // 2), 1), (i % 2 * W // 2, i // 2 * H // 2))
    o.save('/tmp/mem.jpg', quality=90)
