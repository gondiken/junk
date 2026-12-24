"""The six places, each cut from three sheets: far, middle, and the near one the flyers sit on. 100 dots to a unit; the picture starts one
unit left of the sky. The near sheet is level at 1.6 units under both flyers. Usage: places.py <assets folder>"""
import sys, math
import numpy as np
from cut import *
import cut

W, H = 1200, 360
SEAT = H - 160


def hills(pts, seed=0):
    return spline([(-40, H + 40, 1)] + [(-40, pts[0][1], 1)] + pts + [(W + 40, pts[-1][1], 1), (W + 40, H + 40, 1)])


def box(x, y, w, h): return poly((x, y), (x + w, y), (x + w, y + h), (x, y + h))
def arch(x, y, w, h): return cat(box(x, y + w / 2, w, h - w / 2), oval(x + w / 2, y + w / 2, w / 2))
def dome(x, y, r, tall=1.1): return cat(spline([(x - r, y, 1), (x - r * 1.02, y - r * .5), (x - r * .5, y - r * tall), (x, y - r * (tall + .45), 1), (x + r * .5, y - r * tall), (x + r * 1.02, y - r * .5), (x + r, y, 1)]))
def sheet(shape, rim=4): return Cut(W, H, shape, rim, .05)


def rooftops():
    parts = [box(-20, 250, W + 40, 200)]
    for x, r in ((140, 74), (520, 110), (980, 80)): parts += [dome(x, 200, r), box(x - r, 195, 2 * r, 200)]
    for x, y in ((290, 40), (742, 62), (1110, 90), (30, 110)): parts += [box(x - 13, y, 26, 400), box(x - 20, y + 60, 40, 14), poly((x - 17, y), (x, y - 52), (x + 17, y))]
    for x in (380, 640, 860): parts += [box(x - 60, 190, 90, 200)]
    far = sheet(cat(*parts), 3)
    for x, r in ((140, 74), (520, 110), (980, 80)):
        for i in range(-2, 3): far.glue(arch(x + i * r * .36 - 8, 214, 16, 34))
    shape, win, tops = [box(-20, 300, W + 40, 100)], [], []
    x = -30; i = 0
    while x < W:
        w = [150, 110, 180, 130, 160, 120][i % 6]; y = [150, 200, 120, 185, 160, 215][i % 6]
        shape += [box(x, y, w, 300), poly((x - 14, y + 4), (x + w * .5, y - [70, 44, 60, 80, 50, 54][i % 6]), (x + w + 14, y + 4)), box(x + w * .7, y - 78, 24, 80)]
        tops.append(poly((x - 14, y + 4), (x + w * .5, y - [70, 44, 60, 80, 50, 54][i % 6]), (x + w + 14, y + 4)))
        for a in range(2):
            for b in range(3): win.append((arch(x + w * (.2 + .4 * a), y + 26 + b * 62, 24, 36), (i + a + b) % 3 == 0))
        x += w + 8; i += 1
    mid = sheet(cat(*shape))
    for t in tops: mid.glue(t)
    for p, white in win: mid.glue(p, white)
    near = [poly((-60, H + 20), (-60, SEAT + 60), (60, SEAT), (430, SEAT), (640, H - 40), (640, H + 20)), poly((560, H + 20), (560, H - 40), (770, SEAT), (1140, SEAT), (1260, SEAT + 60), (1260, H + 20)), box(-20, H - 60, W + 40, 100),
            box(76, SEAT - 66, 44, 90), box(68, SEAT - 78, 60, 18), box(1082, SEAT - 50, 40, 80), box(1074, SEAT - 62, 56, 18)]
    n = sheet(cat(*near))
    for r in range(6):
        for c in range(26):
            x, y = c * 50 - 20 + r % 2 * 25, SEAT + 24 + r * 27; n.crease(line((x, y), (x + 6, y + 16), (x + 25, y + 22), (x + 44, y + 16), (x + 50, y)), .34)
    for x in (30, 760): n.glue(box(x if x > 100 else 60, SEAT, 372, 13))
    return far, mid, n


def harbour():
    far = sheet(cat(hills([(0, 250), (140, 170), (260, 200), (420, 120), (580, 210), (760, 190), (900, 130), (1060, 200), (1200, 180)]), poly((880, 150), (892, 20), (928, 20), (940, 150)), box(884, 4, 52, 20), dome(910, 6, 18, .6)), 3)
    for y in (50, 90): far.glue(poly((888, y + 18), (890, y), (931, y), (934, y + 18)), True)
    parts = [box(-20, 290, W + 40, 100)]; sails = []
    for x, s, f in ((150, 1.1, 1), (470, .8, -1), (700, 1.25, 1), (1010, .95, -1)):
        q = lambda a, b: (x + a * s * f, 300 + b * s)
        parts += [spline([q(-90, -30) + (1,), q(-60, 0), q(60, 0), q(100, -40) + (1,)]), poly(q(-3, -30), q(-3, -220), q(3, -220), q(3, -30))]
        sails += [(spline([q(8, -210) + (1,), q(66, -120), q(84, -48) + (1,), q(8, -42) + (1,)]), 0), (spline([q(-8, -190) + (1,), q(-46, -110), q(-64, -46) + (1,), q(-8, -42) + (1,)]), 1)]
    m = sheet(cat(*(parts + [p for p, _ in sails])))
    for p, w in sails: m.glue(p, bool(w))
    for r in range(3):
        for c in range(14): m.crease(line((c * 90 + r * 30, 310 + r * 18), (c * 90 + 22 + r * 30, 302 + r * 18), (c * 90 + 50 + r * 30, 312 + r * 18)), .3)
    # Two moored boats with flat decks, and waves before them.
    hull = lambda x: spline([(x - 215, SEAT - 26, 1), (x - 180, SEAT, 1), (x + 165, SEAT, 1), (x + 225, SEAT - 40, 1), (x + 170, SEAT + 90), (x + 60, H + 60), (x - 100, H + 60), (x - 190, SEAT + 80)])
    wave = [(-40, H - 30)]; wave = spline([(-40, H + 40, 1)] + [(x, H - (62 if i % 2 else 36)) for i, x in enumerate(range(-40, W + 90, 52))] + [(W + 60, H + 40, 1)])
    n = sheet(cat(hull(300), hull(900), wave, *[cat(oval(x, SEAT + 50, 12)) for x in (1,)]))
    for x in (300, 900):
        n.glue(spline([(x - 206, SEAT + 6, 1), (x + 210, SEAT + 4, 1), (x + 196, SEAT + 30, 1), (x - 200, SEAT + 30, 1)]))
        for i in range(3): n.glue(oval(x - 110 + i * 110, SEAT + 62, 15), True)
    n.glue(wave)
    for c in range(16): n.crease(line((c * 80, H - 16), (c * 80 + 20, H - 26), (c * 80 + 46, H - 14)), .3)
    return far, m, n


def poplars():
    far = sheet(hills([(0, 200), (180, 130), (400, 190), (620, 110), (860, 180), (1040, 120), (1200, 170)]), 3)
    for i in range(5): far.crease(line(*[(x, 200 + i * 26 + 22 * math.sin(x / 130 + i)) for x in range(-20, W + 60, 80)]), .22)
    parts = [hills([(0, 280), (300, 250), (600, 290), (900, 255), (1200, 285)])]; core = []
    for i, x in enumerate((60, 130, 210, 420, 500, 560, 690, 780, 1000, 1080, 1160)):
        t = [230, 260, 200, 180, 240, 210, 170, 200, 250, 270, 220][i]; w = 24 + i % 3 * 5
        parts += [spline([(x, 290 - t, 1), (x - w, 290 - t * .55), (x - w * .8, 290 - t * .15), (x, 290 - t * .08), (x + w * .8, 290 - t * .15), (x + w, 290 - t * .55)]), box(x - 5, 250, 10, 60)]
        core.append(spline([(x + 3, 290 - t * .92, 1), (x - 2, 290 - t * .5), (x + 4, 290 - t * .14), (x + w * .62, 290 - t * .2), (x + w * .78, 290 - t * .5)]))
    m = sheet(cat(*parts))
    for p in core: m.glue(p)
    n = sheet(cat(hills([(0, SEAT + 30), (110, SEAT, 1), (420, SEAT, 1), (600, SEAT + 80), (780, SEAT, 1), (1090, SEAT, 1), (1200, SEAT + 30)]), *[box(x, SEAT - 4 + (abs(600 - x) < 130) * 54, 14, 90) for x in (480, 540, 600, 660, 720)], poly((470, SEAT + 40), (600, SEAT + 72), (734, SEAT + 40), (734, SEAT + 52), (600, SEAT + 84), (470, SEAT + 52))))
    r = np.random.default_rng(3)
    for _ in range(60):
        x, y = r.uniform(0, W), r.uniform(SEAT + 34, H - 10)
        if 440 < x < 760 and y < SEAT + 100: continue
        n.glue(oval(x, y, 7, 7), r.random() < .4, shadow=.1) if r.random() < .5 else n.crease(line((x, y), (x + 4, y - 14), (x + 12, y - 20)), .4)
    return far, m, n


def cliffs():
    r = np.random.default_rng(5)
    far = sheet(cat(hills([(0, 220), (300, 240), (700, 230), (1200, 225)]), *[poly((x - w, 400), (x - w * .7, 170 - t * .3), (x - w * .15, 170 - t), (x + w * .3, 175 - t * .8), (x + w * .62, 190 - t * .2), (x + w, 400)) for x, w, t in ((120, 150, 120), (400, 120, 60), (690, 170, 150), (1010, 150, 90))]), 3)
    far.glue(poly((590, 34), (664, 20), (741, 56), (712, 78), (676, 60), (640, 92), (600, 70))).glue(poly((46, 68), (98, 50), (165, 78), (120, 92), (80, 84), (50, 104)))
    m = sheet(less(cat(hills([(0, 300), (1200, 300)]), poly((-30, 400), (-30, 130), (40, 96), (170, 110), (250, 150), (262, 230), (330, 262), (340, 400)), poly((760, 400), (764, 200), (800, 120), (930, 80), (1080, 90), (1230, 60), (1230, 400)), poly((430, 400), (440, 230), (470, 160), (540, 150), (560, 220), (580, 400))), spline([(860, 330, 1), (866, 240), (920, 180), (980, 230), (990, 330, 1)])))
    for y0, x0, x1 in ((150, -30, 246), (196, -30, 256), (246, -30, 300), (140, 800, 1230), (190, 772, 850), (190, 990, 1230), (240, 768, 850), (240, 1000, 1230), (210, 446, 556), (260, 436, 566)): m.crease(line(*[(x, y0 + r.uniform(-7, 7)) for x in np.linspace(x0, x1, 7)]), .34)
    m.glue(poly((-30, 130), (40, 96), (170, 110), (250, 150), (180, 134), (60, 122), (-30, 156))).glue(poly((800, 120), (930, 80), (1080, 90), (1230, 60), (1230, 84), (1080, 112), (940, 104), (806, 146)))
    n = sheet(cat(poly((-30, 400), (-30, SEAT + 26), (70, SEAT), (440, SEAT), (470, SEAT + 40), (454, SEAT + 90), (510, H - 40), (520, 400)), poly((690, 400), (700, H - 30), (752, SEAT + 100), (736, SEAT + 44), (764, SEAT), (1130, SEAT), (1230, SEAT + 26), (1230, 400)), box(-20, H - 84, W + 40, 120)))
    n.glue(poly((-30, SEAT + 26), (70, SEAT), (440, SEAT), (456, SEAT + 18), (300, SEAT + 26), (120, SEAT + 18), (-30, SEAT + 50))).glue(poly((750, SEAT + 18), (764, SEAT), (1130, SEAT), (1230, SEAT + 26), (1230, SEAT + 50), (1080, SEAT + 18), (900, SEAT + 27)))
    for y0, x0, x1 in ((SEAT + 58, -30, 455), (SEAT + 100, -30, 460), (SEAT + 134, -30, 500), (SEAT + 58, 745, 1230), (SEAT + 100, 760, 1230), (SEAT + 134, 706, 1230)): n.crease(line(*[(x, y0 + r.uniform(-8, 8)) for x in np.linspace(x0, x1, 9)]), .34)
    return far, m, n


def desert():
    far = sheet(cat(hills([(0, 260), (600, 240), (1200, 262)]), poly((40, 300), (80, 150), (110, 140), (330, 146), (350, 200), (400, 300)), poly((560, 300), (600, 176), (640, 90), (820, 84), (846, 150), (900, 300)), poly((980, 300), (1010, 160), (1190, 150), (1230, 300))), 3)
    for y in (180, 216, 250): far.crease(line(*[(x, y + 5 * math.sin(x / 40 + y)) for x in range(-20, W + 60, 60)]), .24)
    parts, caps, wins = [hills([(0, 300), (300, 284), (600, 306), (900, 280), (1200, 300)])], [], []
    for i, (x, t, w) in enumerate(((70, 210, 44), (170, 160, 38), (260, 240, 52), (470, 150, 36), (560, 200, 46), (800, 170, 40), (900, 250, 56), (1020, 190, 42), (1130, 230, 50))):
        y = 310 - t
        parts.append(spline([(x - w * 1.25, 320, 1), (x - w * .8, y + t * .5), (x - w * .5, y + 30, 1), (x + w * .5, y + 30, 1), (x + w * .8, y + t * .5), (x + w * 1.25, 320, 1)]))
        caps.append(spline([(x - w * .85, y + 36, 1), (x - w * .6, y + 6), (x, y - 26), (x + w * .6, y + 6), (x + w * .85, y + 36, 1), (x, y + 42)]))
        wins += [arch(x - 9, y + 66, 18, 30)] + ([arch(x + 8, y + 116, 16, 26), arch(x - 24, y + 126, 14, 24)] if t > 190 else [])
    m = sheet(cat(*(parts + caps)))
    for p in caps: m.glue(p)
    for p in wins: m.glue(p); m.ink(p, None, .55)
    n = sheet(hills([(0, SEAT + 20), (90, SEAT, 1), (430, SEAT, 1), (520, SEAT + 70), (600, SEAT + 96), (680, SEAT + 70), (770, SEAT, 1), (1110, SEAT, 1), (1200, SEAT + 20)]))
    for i in range(5): n.crease(line(*[(x, SEAT + 40 + i * 24 + (30 * math.exp(-((x - 600) / 90) ** 2)) + 5 * math.sin(x / 50 + i * 2)) for x in range(-20, W + 60, 50)]), .3)
    n.glue(spline([(-30, SEAT + 22, 1), (90, SEAT, 1), (430, SEAT, 1), (448, SEAT + 14, 1), (260, SEAT + 20), (90, SEAT + 16), (-30, SEAT + 44, 1)])).glue(spline([(752, SEAT + 14, 1), (770, SEAT, 1), (1110, SEAT, 1), (1230, SEAT + 24, 1), (1230, SEAT + 46, 1), (1110, SEAT + 16), (940, SEAT + 20)]))
    return far, m, n


def mountain():
    peaks = ((90, 190, 170), (330, 230, 250), (620, 210, 190), (870, 240, 280), (1130, 200, 220))
    far = sheet(cat(hills([(0, 280), (1200, 280)]), *[poly((x - w, 320), (x - w * .4, 320 - t * .55), (x, 320 - t), (x + w * .34, 320 - t * .66), (x + w, 320)) for x, w, t in peaks]), 3)
    for x, w, t in peaks: far.glue(poly((x - w * .3, 320 - t * .68), (x, 320 - t), (x + w * .28, 320 - t * .72), (x + w * .12, 320 - t * .64), (x + w * .02, 320 - t * .74), (x - w * .12, 320 - t * .6)), True)
    parts, snow = [hills([(0, 300), (400, 280), (800, 304), (1200, 284)])], []
    for i, x in enumerate((30, 110, 200, 290, 430, 520, 660, 760, 840, 960, 1050, 1150)):
        t = [220, 170, 240, 150, 180, 230, 160, 210, 140, 230, 180, 210][i]; b = 310
        for j in range(3):
            y, w = b - t + j * t * .26, 26 + j * 17 + t * .05
            parts.append(poly((x, y), (x + w, y + t * .38), (x - w, y + t * .38))); snow.append(poly((x, y), (x + w * .5, y + t * .19), (x + w * .18, y + t * .15), (x - w * .1, y + t * .2), (x - w * .5, y + t * .19)))
        parts.append(box(x - 6, b - 40, 12, 60))
    m = sheet(cat(*parts))
    for p in snow: m.glue(p)
    n = sheet(cat(hills([(0, SEAT + 16), (100, SEAT, 1), (430, SEAT, 1), (520, SEAT + 64), (600, SEAT + 80), (680, SEAT + 64), (770, SEAT, 1), (1100, SEAT, 1), (1200, SEAT + 16)])))
    n.glue(spline([(-30, SEAT + 18, 1), (100, SEAT, 1), (430, SEAT, 1), (490, SEAT + 44, 1), (440, SEAT + 40), (400, SEAT + 26), (340, SEAT + 42), (280, SEAT + 24), (210, SEAT + 44), (140, SEAT + 24), (60, SEAT + 46), (-30, SEAT + 34, 1)]), True)
    n.glue(spline([(710, SEAT + 44, 1), (770, SEAT, 1), (1100, SEAT, 1), (1230, SEAT + 18, 1), (1230, SEAT + 38, 1), (1150, SEAT + 46), (1090, SEAT + 24), (1020, SEAT + 44), (950, SEAT + 24), (880, SEAT + 42), (820, SEAT + 24), (760, SEAT + 42)]), True)
    return far, m, n


if __name__ == '__main__':
    from PIL import Image
    for i, f in enumerate((rooftops, harbour, poplars, cliffs, desert, mountain)):
        # Room between the three, so that their soft shadows do not mix.
        Image.fromarray(np.concatenate([np.pad(c.pixels(), ((0, 40), (0, 0), (0, 0))) for c in f()], 0)).save('%s/place%d.png' % (sys.argv[1], i))
