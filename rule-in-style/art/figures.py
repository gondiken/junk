"""Soldiers, beasts and moths. Heads tell the people, bodies and tools tell the kind."""
from cord import *

FOLK = ['fox', 'ram', 'crane', 'turtle', 'wolf', 'peacock']
HEADS = {
    'fox': [(-12, 14), (-17, 0), (-15, -12), (-4, -15), (8, -14), (16, -7), (38, 8), (36, 12), (14, 14), (0, 16)],
    'ram': [(-10, 12), (-10, -12), (8, -14), (22, -2), (30, 10), (26, 18), (12, 18)],
    'crane': [(-13, 9), (-14, -7), (0, -14), (12, -8), (15, 3), (10, 10), (0, 12)],
    'turtle': [(-16, 14), (-18, -4), (-6, -16), (14, -16), (29, -5), (28, 6), (12, 13)],
    'wolf': [(-15, 15), (-20, 0), (-16, -13), (0, -16), (12, -12), (36, -6), (37, 2), (18, 4), (30, 9), (27, 15), (4, 15)],
    'peacock': [(-12, 11), (-13, -6), (-2, -14), (10, -9), (16, 0), (10, 9), (2, 13)],
}


def head(d, p, x, y, s=1, w=None, open_=False):
    w = w or d.w
    at = lambda *q: [(x + a * s, y + b * s) for a, b in q]
    if p == 'fox':
        d.bent(at((-13, -6), (-19, -31), (-3, -14)), A, w=w * .9).bent(at((4, -13), (13, -32), (15, -6)), A, w=w * .9)
    if p == 'wolf':
        d.bent(at((-15, -8), (-24, -25), (-6, -15)), A, w=w * .9).bent(at((-4, -14), (-2, -33), (9, -12)), A, w=w * .9)
        d.line(at((-16, 2), (-26, 8), (-24, 18)), B, w=w * .8)
    if p == 'crane':
        d.line(at((-6, -10), (-18, -20), (-34, -16)), RED, w=w * .8).bent(at((10, 0), (50, 9), (10, 6)), GOLD, w=w * .8)
    if p == 'peacock':
        for k in (-1, 0, 1):
            d.line(at((-2, -10), (k * 8 - 4, -22), (k * 14 - 5, -33)), TIP, w=w * .6).bead(x + (k * 14 - 5) * s, y - 34 * s, 3.6 * s, GOLD)
        d.bent(at((12, -2), (32, 6), (11, 6)), GOLD, w=w * .7)
    d.fill(poly(at(*HEADS[p])).buffer(1.5), (x - 10 * s, y + 14 * s), A, B, w)
    if p == 'ram':
        d.fill(el(x - 6 * s, y - 4 * s, 20 * s, 19 * s), (x + 8 * s, y + 12 * s), TIP, 0x8A5220, w, back=True).bead(x + 16 * s, y + 0 * s, 3.4 * s)
        return
    if p == 'fox': d.line(at((26, 11), (38, 10)), INK, w=w * .95).line(at((-2, -2), (4, -5), (10, 0)), INK, w=w * .5)
    elif p == 'wolf': d.bead(x + 6 * s, y - 4 * s, 4 * s, GOLD).bent(at((16, 3), (20, 8), (24, 4), (28, 9)), IV, w=w * .35).bead(x + 31 * s, y - 3 * s, 3.4 * s)
    elif p == 'turtle': d.line(at((4, -8), (10, -11), (18, -7)), TIP, w=w * .6).bead(x + 12 * s, y - 3 * s, 3.8 * s)
    else: d.bead(x + 4 * s, y - 3 * s, 3.8 * s)


def back(d, p, x, y, s=1):
    """What each people has behind it: tails, shells, fans."""
    at = lambda *q: [(x + a * s, y + b * s) for a, b in q]
    w = d.w
    if p == 'fox': d.fill(poly(at((-8, 0), (-26, -2), (-40, -20), (-46, -40), (-34, -32), (-20, -22), (-6, -14))).buffer(2), (x - 6 * s, y - 6 * s), A, B).line(at((-40, -26), (-45, -40)), TIP, w=w * 1.1)
    if p == 'wolf': d.line(at((-6, -8), (-24, -4), (-36, 10), (-34, 26)), A, B, w * 1.35)
    if p == 'ram': d.line(at((-8, -10), (-22, -14), (-24, -4)), B, w=w)
    if p == 'crane': d.line(at((-4, -10), (-24, -4), (-36, 6)), TIP).line(at((-4, -4), (-22, 6), (-28, 16)), TIP)
    if p == 'peacock':
        for i, (a, b) in enumerate(((-30, 6), (-40, -12), (-38, -32), (-24, -48))):
            d.line(at((0, 0), (a * .6 - 7, b * .8 + 3), (a - 4, b - 6), (a + 8, b - 7), (a * .5 + 6, b * .6), (0, -3)), [0x0F8F88, 0x2A5BD0][i % 2], GOLD, w * .8)
    if p == 'turtle': d.fill(el(x - 8 * s, y - 14 * s, 20 * s, 26 * s), (x, y + 8 * s), TIP, 0xB88A14)


BODY = {'fox': (18, 22), 'ram': (23, 23), 'crane': (17, 19), 'turtle': (20, 22), 'wolf': (21, 21), 'peacock': (18, 21)}


def legs(d, p, x, y, gap=10, foot=97, w=None):
    c = GOLD if p == 'crane' else A
    e = GOLD if p == 'crane' else B
    for k in (-1, 1): d.line([(x + k * gap, y), (x + k * gap - 3, (y + foot) / 2 + 2), (x + k * gap - 2, foot), (x + k * gap + 9, foot)], c, e, (w or d.w) * (.75 if p == 'crane' else 1))


def upright(d, p, x=44, y=57, hx=50, hy=20):
    """Tail, legs, body and head of somebody who walks on two feet; returns where the shoulder is."""
    back(d, p, x - 8, y + 12)
    legs(d, p, x, y + 16)
    rx, ry = BODY[p]
    d.fill(el(x, y, rx, ry), (x + 6, y + ry), A, B)
    d.line([(x + 6, y - ry + 4), (hx - 10, hy + 22), (hx - 6, hy + 10)], A, B, d.w * 1.25)
    head(d, p, hx, hy)
    return x + rx - 3, y - 6


def runner(d, p, y=52, hx=80, hy=14, long=34):
    """Somebody who runs on four feet."""
    back(d, p, 22, y + 2, .85)
    c, e = (GOLD, GOLD) if p == 'crane' else (A, B)
    for pts in ([(28, y + 10), (20, y + 28), (8, 95), (17, 98)], [(66, y + 10), (78, y + 26), (92, 90), (99, 86)], [(38, y + 12), (38, y + 30), (46, 96), (55, 97)], [(56, y + 12), (60, y + 30), (70, 96), (79, 97)]): d.line(pts, c, e)
    d.fill(fat([(30, y), (30 + long, y - 2)], 19 if p != 'ram' else 21), (74, y - 12), A, B)
    d.line([(64, y - 10), (72, y - 22), (hx - 5, hy + 8)], A, B, d.w * 1.7)
    head(d, p, hx, hy, .95)


def spear(d, x, top=-8, foot=98, tip=IV):
    d.line([(x, foot), (x, top + 24)], WOOD, BARK, d.w * .8)
    d.bent([(x, top + 30), (x - 8, top + 15), (x, top), (x + 8, top + 15), (x, top + 30)], tip, w=d.w * .75)


for p in FOLK:
    d = Draw('spear_' + p)
    s = upright(d, p)
    spear(d, 82)
    d.line([s, (72, 62), (84, 54)], A, B)

    d = Draw('scout_' + p, 6.8)
    upright(d, p, 42, 60, 48, 24)
    # A bundle on a stick over the shoulder, and a long step.
    d.line([(20, 30), (52, 48), (74, 62)], WOOD, BARK, 5.5).fill(el(16, 26, 13), (24, 34), IV, 0xE4CFA4, 6)

    d = Draw('rider_' + p)
    runner(d, p)

    d = Draw('lancer_' + p)
    runner(d, p)
    d.line([(10, 60), (54, 50), (104, 38)], WOOD, BARK, 6.5).bent([(100, 31), (126, 33), (102, 46)], IV, w=6).line([(92, 42), (86, 56), (76, 58)], TIP, w=6)
    d.line([(38, 32), (50, 28), (62, 34)], TIP, w=8)

    d = Draw('archer_' + p)
    upright(d, p, 40, 58, 44, 20)
    d.line([(64, 20), (60, 56), (64, 92)], IV, w=3).line([(60, 16), (74, 24), (87, 56), (74, 88), (60, 96)], WOOD, 0xE0A050, 7).line([(44, 56), (100, 56)], IV, w=4.6).bent([(92, 48), (106, 56), (92, 64)], IV, w=5)

    d = Draw('longbow_' + p)
    upright(d, p, 38, 58, 42, 22)
    d.line([(70, 0), (62, 50), (70, 104)], IV, w=3).line([(64, -6), (82, 8), (96, 50), (82, 94), (64, 110)], TIP, INK, 7.5)
    for k in (-7, 7): d.line([(46, 50 + k * .4), (106, 50 + k)], IV, w=4.4).bent([(99, 43 + k), (113, 50 + k), (99, 57 + k)], RED, w=4.6)

    d = Draw('shield_' + p)
    upright(d, p, 46, 58, 54, 14)
    d.stripes(el(50, 62, 32, 31), (78, 74), [TIP, TIP, A, A])

    d = Draw('sword_' + p)
    s = upright(d, p)
    d.line([s, (76, 50), (84, 44)], A, B).bent([(76, 38), (96, 50)], GOLD, w=6.5).bent([(82, 50), (100, -4), (96, 40)], STEEL, IV, 6.2)
    d.stripes(el(30, 62, 17, 18), (38, 78), [TIP, TIP, B])

    d = Draw('catapult_' + p)
    d.line([(18, 82), (84, 82)], WOOD, BARK, 9).line([(28, 80), (50, 44), (70, 80)], WOOD, BARK, 8)
    d.line([(16, 60), (50, 46), (92, 8)], 0xB07A44, WOOD, 8.5).fill(el(94, 6, 13), (88, 16), 0x7C7486, 0x5A5264, 6.5)
    for x in (26, 76): d.fill(el(x, 86, 14), (x, 72), BARK, WOOD, 6.5)
    head(d, p, 18, 44, .8, 6.4)

    d = Draw('elephant_' + p)
    for x in (12, 34, 58, 80): d.line([(x, 58), (x - 1, 82), (x - 1, 97), (x + 9, 97), (x + 10, 82), (x + 9, 60)], A, B)
    d.fill(el(46, 48, 45, 32), (88, 60), A, B)
    d.line([(76, 46), (82, 16), (102, 16), (112, 40), (108, 68), (114, 86), (125, 82), (118, 70)], A, B, 9.5)
    d.fill(el(82, 36, 18, 21), (96, 52), B, A).line([(98, 60), (114, 70), (127, 58)], IV, w=6.5).bead(104, 30, 3.8)
    d.stripes(fat([(28, 26), (56, 24)], 13), (40, 38), [TIP, A])
    head(d, p, 42, -4, .72, 6)

    d = Draw('mender_' + p)
    s = upright(d, p)
    d.line([(84, 98), (84, 10), (76, -4), (66, 4), (72, 14)], WOOD, BARK, 6)
    d.line([s, (72, 62), (84, 54)], A, B).fill(el(27, 72, 14, 13), (36, 62), 0x74B84E, 0xCBE89A, 6)

    d = Draw('founder_' + p)
    upright(d, p, 52, 58, 58, 20)
    # A whole rolled up mat on the back: the town that will be.
    d.fill(el(18, 52, 19, 19), (32, 64), IV, TIP, 7).line([(26, 34), (44, 42), (58, 56)], WOOD, w=5)

    for name, war in (('ship', 0), ('warship', 1)):
        d = Draw(name + '_' + p, 7.6)
        if war:
            d.line([(34, 66), (34, 2)], WOOD, BARK, 6.5).line([(66, 66), (66, -10)], WOOD, BARK, 6.5)
            d.stripes(poly([(14, 46), (20, 8), (52, 12), (48, 46)]), (20, 44), [TIP, A, TIP]).stripes(poly([(52, 44), (56, -4), (90, 4), (84, 46)]), (60, 42), [A, TIP, A])
            for x in (22, 40, 58, 76): d.line([(x, 84), (x - 8, 100)], WOOD, w=5)
        else:
            d.line([(48, 66), (48, -4)], WOOD, BARK, 6.5).stripes(poly([(20, 50), (28, 4), (76, 8), (68, 50)]), (28, 46), [A, TIP, A])
        d.line([(94, 60), (102, 42), (98, 28)], A, B, 9.5)
        head(d, p, 98, 18, .72, 6)
        d.fill(poly([(2, 62), (96, 62), (84, 88), (18, 88)]).buffer(4), (6, 62), WOOD, BARK, 8).line([(4, 62), (-6, 52), (-4, 40)], WOOD, BARK, 8)

# ---- The giant beasts: one for each people, twice as large as anybody else --------------------------------------------------------------------

d = Draw('beast_fox', 9)
for i, (x, y) in enumerate(((-40, 20), (-34, -16), (-10, -42))): d.fill(poly([(14, 40), (x * .5, y + 14), (x, y - 14), (x + 12, y - 12), (24, 26)]).buffer(6), (16, 40), A, B).line([(x + 6, y - 4), (x + 4, y - 16)], TIP, w=11)
for q in ([(26, 60), (16, 80), (4, 98), (16, 100)], [(80, 56), (96, 76), (112, 92), (122, 86)], [(42, 64), (44, 84), (54, 99), (66, 99)], [(66, 64), (72, 84), (86, 99), (98, 99)]): d.line(q, A, B, 10)
d.fill(fat([(26, 44), (74, 38)], 25), (92, 26), A, B).line([(80, 24), (92, 6), (96, -6)], A, B, 17)
head(d, 'fox', 100, -14, 1.35, 9)

d = Draw('beast_ram', 9)
for x in (14, 36, 66, 88): d.line([(x, 60), (x - 2, 82), (x - 3, 98), (x + 9, 98)], TIP, 0x8A5220, 10)
for x, y in ((14, 40), (28, 18), (50, 10), (72, 16), (84, 38), (62, 60), (34, 62)): d.fill(el(x, y, 17), (x, y + 16), PALE, B, 7.5)
d.fill(el(48, 38, 26, 22), (70, 46), B, A)
d.fill(poly([(88, 2), (112, -4), (134, 24), (126, 42), (104, 34)]).buffer(4), (92, 26), A, B).fill(el(92, 6, 31, 30), (110, 28), TIP, 0x8A5220, 9, back=True).bead(119, 12, 5)

d = Draw('beast_crane', 8.4)
for x in (40, 58): d.line([(x, 60), (x + 4, 78), (x - 2, 98), (x + 14, 99)], GOLD, 0xD98410, 7)
for i, q in enumerate(([(40, 42), (0, 10), (-44, 0)], [(42, 36), (10, -10), (-32, -34)], [(48, 32), (30, -20), (-4, -58)], [(54, 32), (50, -24), (30, -66)])): d.line(q, A, B, 12).line([(q[2][0] * .55 + q[1][0] * .45, q[2][1] * .55 + q[1][1] * .45), q[2]], TIP, w=13)
d.fill(el(48, 48, 32, 22), (76, 40), A, B).line([(74, 42), (98, 28), (86, 2), (98, -18)], A, B, 12)
head(d, 'crane', 104, -24, 1.15, 8)

d = Draw('beast_turtle', 9.4)
for x in (6, 32, 66, 90): d.line([(x, 66), (x - 4, 86), (x - 6, 97), (x + 9, 98)], A, B, 13)
d.line([(88, 62), (106, 54), (116, 40)], A, B, 18)
d.stripes(poly([(-14, 66), (-6, 24), (24, -10), (62, -14), (94, 12), (106, 64), (50, 76)]).buffer(4), (-12, 66), [TIP, A, TIP, B, TIP, A, TIP])
head(d, 'turtle', 120, 26, 1.15, 9)

d = Draw('beast_wolf', 9)
d.line([(14, 34), (-16, 24), (-40, 40), (-48, 66)], A, B, 15)
for q in ([(24, 56), (6, 72), (10, 96), (-4, 100)], [(84, 52), (106, 70), (124, 80), (134, 74)], [(36, 60), (28, 80), (40, 99), (52, 99)], [(72, 60), (84, 80), (98, 98), (112, 98)]): d.line(q, A, B, 11)
d.fill(poly([(10, 52), (10, 18), (48, 10), (84, -4), (100, 20), (90, 54), (48, 60)]).buffer(5), (94, 44), A, B)
for x, y in ((22, 14), (42, 8), (62, 1), (80, -8)): d.bent([(x - 7, y + 4), (x - 10, y - 18), (x + 8, y + 1)], TIP, w=7.5)
head(d, 'wolf', 110, -2, 1.4, 9)

d = Draw('beast_peacock', 8.4)
for i in range(9):
    a = math.pi * (1.02 + i * .105)
    x, y, nx, ny = 44 + 86 * math.cos(a), 46 + 92 * math.sin(a), -math.sin(a), math.cos(a)
    d.line([(44, 46), (44 + (x - 44) * .7 + nx * 11, 46 + (y - 46) * .7 + ny * 11), (x + nx * 8, y + ny * 8), (x - nx * 8, y - ny * 8), (44 + (x - 44) * .7 - nx * 11, 46 + (y - 46) * .7 - ny * 11), (46, 44)], [0x0F8F88, 0x2A5BD0, B][i % 3], GOLD, 7.5)
    d.fill(el(44 + (x - 44) * .9, 46 + (y - 46) * .9, 7), (x, y), GOLD, w=5).bead(44 + (x - 44) * .9, 46 + (y - 46) * .9, 4, 0x1A2A8A)
for x in (42, 60): d.line([(x, 72), (x + 3, 86), (x - 2, 99), (x + 13, 99)], GOLD, 0xD98410, 7)
d.fill(el(54, 54, 28, 25), (74, 40), A, B).line([(74, 44), (92, 26), (86, 2)], A, B, 14)
head(d, 'peacock', 92, -12, 1.15, 8)

# ---- Moths and the small folk ----------------------------------------------------------------------------------------------------------------------

for name, k, c, e, spot in (('moth', 1, 0x9A8C7C, 0xE6DAC4, 0xC8502A), ('gmoth', 1.35, 0x55434E, 0xB39A8E, 0xF0B020)):
    for f in (0, 1):
        d, u = Draw(name + str(f), 6.6), (1, .55)[f]
        q = lambda x, y: (50 + (x - 50) * k * u, 56 + (y - 56) * k)
        r = lambda x, y: (50 + (x - 50) * k, 56 + (y - 56) * k)
        for s in (-1, 1):
            # Ragged wings: loops of a frayed cord, never quite the same on both sides.
            z = 5 * s
            d.line([r(50, 52), q(50 + s * 18, 22 + z), q(50 + s * 44, 8 - z), q(50 + s * 56, 20), q(50 + s * 44, 30 + z), q(50 + s * 52, 42), q(50 + s * 32, 50), r(50, 56)], c, e, 6.6 * k)
            d.line([r(50, 60), q(50 + s * 26, 60 - z), q(50 + s * 40, 76), q(50 + s * 26, 80 + z), q(50 + s * 22, 94), r(50, 70)], c, e, 6 * k)
            d.fill(el(*q(50 + s * 34, 28), 7.5 * k * (u + 1) / 2, 7.5 * k), q(50 + s * 34, 20), spot, w=5.4)
            d.line([r(50, 36), r(50 + s * 5, 20), r(50 + s * 15, 14 + z)], INK, w=3.4)
        d.fill(fat([r(50, 42), r(50, 80)], 7.5 * k), r(50, 86), 0x4A3A44, 0x7C6A72, 6)
        d.bead(*r(45, 38), 3.4 * k, GOLD).bead(*r(55, 38), 3.4 * k, GOLD)

d = Draw('nest', 6.6)
d.line([(8, 90), (30, 60), (12, 34), (44, 48), (40, 12), (62, 44), (92, 26), (74, 60), (98, 84), (58, 74), (34, 96), (26, 70)], 0x7A6C62, 0xB7A894)
d.fill(el(50, 60, 30, 27), (60, 84), 0x6A5A54, 0x988676).line([(20, 44), (50, 32), (84, 48), (80, 78)], 0xB7A894, w=4.6).fill(el(50, 60, 10, 11), (50, 50), INK, 0x3A2A3C, 6).bead(46, 58, 2.8, GOLD).bead(55, 58, 2.8, GOLD)

for i, (c, e) in enumerate(((0x5F8C4A, 0xF2D27A), (0x2F7FA8, 0xF2D27A), (0xA8563A, 0xF2D27A))):
    d = Draw('hut%d' % i, 7)
    # A round basket hut with a braided crown.
    d.stripes(poly([(10, 94), (8, 62), (26, 40), (74, 40), (92, 62), (90, 94)]).buffer(2), (12, 92), [0xCFA468, 0xB98A4E, 0xE6C68C, 0xB98A4E])
    d.fill(poly([(-2, 58), (24, 22), (50, 8), (76, 22), (102, 58), (50, 48)]).buffer(2), (0, 58), c, e)
    d.line([(50, 10), (42, -6), (52, -14), (60, -4), (50, 8)], e, w=6).fill(poly([(40, 96), (40, 76), (50, 66), (60, 76), (60, 96)]), (42, 94), INK, 0x4A3A50, 5.5)

if __name__ == '__main__':
    import sys
    pick = [n for n in ALL if any(n.startswith(q) for q in sys.argv[2].split(','))]
    show(pick, sys.argv[1], int(sys.argv[3]), int(sys.argv[4]))
