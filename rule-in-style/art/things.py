"""Land, works, wonders, towns and signs."""
from cord import *

GR, GD, GL = 0x4E8F42, 0x2F6A44, 0x8CBF52
STRAW, CLAY, SNOW, ROCK, ROCK2 = 0xE3A820, 0xB4603C, 0xF4EEE2, 0x7B6A78, 0x9A8893
DYES = [(0xC8262E, 0xF0605A), (0x23449C, 0x5E86E0), (0xE8A800, 0xFFE06A), (0x4C7A1E, 0x9CC84A), (0x6A3E22, 0xA8713E), (0x6A2C8C, 0xB478D8)]


def fir(d, x, y, h, c, w=6.4):
    q = [(x, y)]
    for i in range(4):
        r, yy = 17 - i * 3.6, y - 9 - i * h * .2
        q += [(x - r, yy), (x - r * .9, yy - 5), (x + r * .8, yy - h * .10), (x + r * .75, yy - h * .10 - 4)]
    d.line(q + [(x - 3, y - h * .86), (x, y - h)], c, w=w)


def leaf(d, x, y, r, c, w=6.4):
    """A round tree: a trunk whose cord ends in a coil."""
    d.line([(x, y), (x - 1, y - r)], BARK, w=w).fill(el(x, y - r * 1.9, r, r * 1.05), (x, y - r * .9), c, w=w)


for i, spec in enumerate((((24, 72, 56, GR), (76, 78, 58, GD), (50, 97, 66, GR)), ((72, 72, 62, GD), (28, 94, 68, GR)), ((30, 78, 64, GR), (70, 95, 62, GD), (92, 66, 40, GR)))):
    d = Draw('forest%d' % i)
    for q in spec: fir(d, *q)
d = Draw('forest3')
leaf(d, 28, 70, 17, GD); leaf(d, 74, 74, 18, GR); leaf(d, 50, 98, 19, 0x6FA83E)

for i, spec in enumerate((((76, 82, 48, 24), (38, 95, 78, 36)), ((26, 82, 50, 24), (62, 95, 82, 36)), ((50, 95, 88, 44),))):
    d = Draw('hill%d' % i)
    for x, y, h, r in spec:
        for j, c in enumerate((ROCK, ROCK2, ROCK, SNOW)[:4 if r > 40 else 3] if r > 30 else (ROCK2, SNOW)):
            k = 1 - j * (.24 if r > 40 else .30)
            if r <= 30: c, k = (ROCK, ROCK2)[j], 1 - j * .42
            d.line([(x - r * k, y), (x - r * k * .45, y - h * k * .52), (x, y - h * k), (x + r * k * .45, y - h * k * .52), (x + r * k, y)], c, w=8)
d = Draw('sand', 6)
for x, y in ((10, 40), (30, 84)): d.line([(x, y), (x + 20, y - 11), (x + 38, y - 2), (x + 56, y - 9)], 0xD9B878, w=6)
d = Draw('deep', 6)
for x, y in ((8, 34), (36, 78)): d.line([(x, y), (x + 13, y - 10), (x + 26, y), (x + 39, y - 10), (x + 52, y)], 0x2E6E96, w=6)

# ---- What the land offers ----------------------------------------------------------------------------------------------------------------------

d = Draw('fruit')
d.line([(50, 98), (49, 76), (24, 70), (12, 46), (26, 22), (50, 14), (76, 22), (88, 46), (74, 68), (54, 72)], GR).line([(50, 70), (48, 48), (38, 36)], GR, w=5)
for x, y in ((32, 42), (56, 32), (50, 57), (71, 50)): d.fill(el(x, y, 9), (x, y - 9), 0xD93A2A, w=6)


def sheep(d, x, y, f=1):
    d.line([(x - 9, y + 8), (x - 10, y + 21)], INK, w=5).line([(x + 7, y + 8), (x + 8, y + 21)], INK, w=5)
    d.line([(x + 17 * math.cos(t * .449) + 2.5 * math.cos(t * 2.2), y + 13 * math.sin(t * .449) + 2.5 * math.sin(t * 2.2)) for t in range(15)], IV, 0xE2D2B4, 7).fill(el(x, y, 11, 8), (x, y - 8), IV, 0xE2D2B4, 6)
    d.line([(x + f * 16, y - 7), (x + f * 24, y + 3)], INK, w=8.5)


d = Draw('sheep'); sheep(d, 34, 42); sheep(d, 60, 76, -1)
d = Draw('deer')
for x in (30, 40, 62, 70): d.line([(x, 66), (x - 2, 82), (x - 1, 96)], 0x9A5A2C, w=5.4)
d.fill(fat([(34, 60), (64, 58)], 13), (72, 50), 0xB8733A, 0xE3AC6E, 6.6).line([(68, 54), (76, 42), (80, 34)], 0xB8733A, 0xE3AC6E, 8).fill(poly([(72, 26), (84, 24), (97, 36), (92, 42), (76, 40)]).buffer(1), (76, 40), 0xB8733A, 0xE3AC6E, 6)
d.line([(78, 26), (70, 12), (60, 4)], BARK, w=4.4).line([(82, 24), (86, 10), (80, 0)], BARK, w=4.4).line([(72, 14), (76, 4)], BARK, w=4).bead(84, 32, 2.6)
d = Draw('fish')
for x, y, s in ((36, 36, 1), (62, 72, -1)):
    d.fill(el(x, y, 23, 12), (x - s * 22, y), 0xF08A4A, 0xFFD0A0, 6.4).bent([(x - s * 20, y), (x - s * 36, y - 12), (x - s * 33, y + 12), (x - s * 20, y)], 0xF08A4A, 0xFFD0A0, 5.6).bead(x + s * 14, y - 2, 2.8)
d = Draw('wheat')
q = []
for x in range(12, 88, 17): q += [(x, 96), (x, 40), (x + 4, 26), (x + 8.5, 40), (x + 8.5, 96)]
d.line(q, STRAW, 0xF7D772, 6)
for x in range(16, 90, 17): d.line([(x, 28), (x, 10)], 0xF7D772, STRAW, 8.5)
d = Draw('stone')
for x, y, r, s, c, e in ((30, 66, 24, 20, ROCK, ROCK2), (70, 72, 24, 18, 0x8C96A8, 0xB9C2CE), (52, 40, 21, 18, ROCK2, 0xC9BCC4)): d.fill(el(x, y, r, s), (x, y + s), c, e, 6.6)
d = Draw('pearl')
d.line([(12, 62), (20, 40), (50, 28), (80, 40), (88, 62)], 0xD988A0, 0xFFD6E0, 8).line([(22, 62), (32, 48), (50, 42), (68, 48), (78, 62)], 0xD988A0, 0xFFD6E0, 7).line([(12, 64), (30, 86), (50, 92), (70, 86), (88, 64)], 0xB4627E, 0xD988A0, 8).bead(50, 66, 14, 0xFFFFFF)
d = Draw('spring', 7)
for k, c in enumerate((0x2D86B8, 0xBFE8F0, 0x2D86B8)): d.line([(50 + (40 - k * 12) * math.cos(a * .5236), 66 + (26 - k * 8) * math.sin(a * .5236)) for a in range(13)], c, w=7)
for a, b in ((-1, 34), (1, 30)): d.line([(50 + a * 2, 62), (50 + a * 6, b), (50 + a * 20, b - 12), (50 + a * 27, b + 10)], 0xBFE8F0, 0x5CB4DC, 6.4)
d.line([(50, 62), (50, 14)], 0xBFE8F0, 0x5CB4DC, 6.4)
d = Draw('bale'); d.fill(el(50, 60, 34, 30), (50, 90), 0xF08030, 0xFFC070).line([(20, 44), (46, 54), (80, 42)], 0xFFC070, w=6).line([(26, 78), (52, 70), (78, 78)], 0xFFC070, w=6).line([(76, 80), (92, 90), (84, 98)], 0xF08030, 0xFFC070)
d = Draw('book')
for s in (-1, 1): d.bent([(50, 84), (50 + s * 40, 76), (50 + s * 40, 26), (50, 36)], 0x2E5AA8, 0x86AEEA, 8).line([(50 + s * 9, 50), (50 + s * 32, 43)], IV, w=6).line([(50 + s * 9, 64), (50 + s * 32, 57)], IV, w=6)
d.line([(50, 32), (50, 90)], GOLD, w=6)
d = Draw('friend'); d.stripes(poly([(6, 94), (50, 14), (94, 94)]), (8, 92), [0x7A8C3A, 0xB4C46A, 0x7A8C3A]).bent([(38, 96), (50, 66), (62, 96)], INK, w=6).line([(50, 16), (46, 4), (56, 0)], GOLD, w=5.4)
d = Draw('map'); d.bent([(10, 26), (36, 16), (64, 26), (90, 16), (90, 76), (64, 86), (36, 76), (10, 86), (10, 28)], 0xE6C890, 0xB98A4E, 7).line([(24, 66), (38, 48), (56, 58), (70, 40)], RED, w=5).bent([(66, 32), (78, 46)], RED, w=5).bent([(78, 32), (66, 46)], RED, w=5)
for i, (c, e) in enumerate(DYES):
    d = Draw('dye%d' % i, 7)
    # A plant of loops: six dyes, six ways of growing.
    n = (5, 4, 6, 3, 4, 5)[i]
    for k in range(n):
        a = -math.pi / 2 + (k - (n - 1) / 2) * (2.0 / n)
        x, y = 50 + 40 * math.cos(a), 70 + 50 * math.sin(a)
        nx, ny = -math.sin(a) * 9, math.cos(a) * 9
        d.line([(50, 92), ((50 + x) / 2 + nx, (80 + y) / 2 + ny), (x + nx * .7, y + ny * .7), (x - nx * .7, y - ny * .7), ((50 + x) / 2 - nx, (80 + y) / 2 - ny), (51, 92)], c, e, 6.6)
    d.fill(el(50, 88, 15, 11), (50, 99), e, c, 6)
    # Its colour as a hank, for signs.
    d = Draw('hank%d' % i, 9)
    d.line([(50, 12), (24, 24), (22, 60), (50, 76), (78, 60), (76, 24), (52, 12)], c, e, 13).line([(38, 40), (62, 44)], e, w=8).line([(48, 78), (42, 94)], c, e, 9).line([(54, 78), (62, 94)], c, e, 9)

# ---- Works -----------------------------------------------------------------------------------------------------------------------------------------

d = Draw('orchard')
for x, y in ((28, 60), (74, 56)):
    leaf(d, x, y, 19, GR)
    for a, b in ((-8, -30), (8, -38), (3, -22)): d.bead(x + a, y + b, 4.6, 0xE8402E)
d.stripes(poly([(24, 70), (76, 70), (68, 98), (32, 98)]), (26, 72), [0xC98A44, 0xE6C68C, 0xC98A44])
for x in (36, 50, 64): d.bead(x, 68, 7, 0xE8402E)
d = Draw('pasture')
d.line([(2, 88), (30, 94), (70, 94), (98, 88)], WOOD, 0xB07A44, 6)
for x in (6, 34, 66, 94): d.line([(x, 98), (x, 74)], WOOD, w=7)
s_ = Draw(None); sheep(s_, 30, 34); sheep(s_, 66, 54, -1); d.k = s_.k + d.k
d = Draw('lodge'); d.stripes(poly([(18, 96), (18, 58), (82, 58), (82, 96)]), (18, 94), [0x9A6438, 0x7C4C28, 0x9A6438]); d.bent([(4, 64), (50, 16), (96, 64)], GD, w=9).bent([(20, 62), (50, 32), (80, 62)], GR, w=8).line([(50, 98), (50, 76)], INK, w=12).line([(40, 46), (32, 34)], IV, w=4.5).line([(60, 46), (68, 34)], IV, w=4.5)
d = Draw('nets')
for x in (8, 92): d.line([(x, 98), (x, 18)], WOOD, BARK)
for k in range(4): d.line([(10, 28 + k * 17), (36, 40 + k * 17), (64, 40 + k * 17), (90, 28 + k * 17)], 0xDCEBEC, w=3.6)
for x in (26, 42, 58, 74): d.line([(x, 34), (x, 92)], 0xDCEBEC, w=3.6)
d.fill(el(50, 66, 17, 9), (34, 66), 0xF08A4A, 0xFFD0A0, 6).bead(60, 64, 2.4)
d = Draw('field')
for k, c in enumerate((STRAW, 0xF7D772, STRAW)): d.bent([(6 + k * 11, 96 - k * 10), (6 + k * 11, 14 + k * 10), (94 - k * 11, 14 + k * 10), (94 - k * 11, 92 - k * 10), (14 + k * 11, 92 - k * 10)], c, 0xC98A10 if k % 2 == 0 else STRAW, 7.5)
d = Draw('plot')
for y in (30, 52, 74, 94):
    d.line([(8, y), (92, y)], 0x8A5A34, 0x6A4022, 8)
    for x in (20, 42, 64, 84): d.line([(x - 5, y - 13), (x, y - 3), (x + 5, y - 13)], GL, w=4)
d = Draw('quarry')
for k, (r, c) in enumerate(((46, ROCK), (36, ROCK2), (26, ROCK), (16, INK))): d.line([(50 - r, 52 + k * 10), (50 - r * .8, 26 + k * 15), (50, 14 + k * 18), (50 + r * .8, 26 + k * 15), (50 + r, 52 + k * 10)], c, w=9)
d.line([(20, 96), (52, 62)], WOOD, w=6).line([(34, 54), (54, 60), (64, 78)], STEEL, w=6.4)
for x in (70, 86): d.fill(el(x, 88, 9, 8), (x, 96), 0xC9BCC4, w=5.6)
d = Draw('pearls'); d.add('pearl', 14, 34, .66).line([(10, 40), (30, 10), (72, 10), (90, 40)], WOOD, BARK, 7).line([(50, 10), (50, 40)], IV, w=4)
for i, (c, e) in enumerate(DYES):
    d = Draw('dyeworks%d' % i)
    for x in (10, 90): d.line([(x, 98), (x, 14)], WOOD, BARK, 6.5)
    d.line([(8, 18), (92, 18)], WOOD, BARK, 6)
    for x in (22, 42, 62): d.line([(x, 20), (x, 52), (x + 7, 58), (x + 14, 52), (x + 14, 20)], c, e, 7.5)
    d.stripes(el(50, 82, 30, 16), (50, 98), [0x8A5A34, c, e])
d = Draw('mill')
d.stripes(poly([(28, 98), (36, 46), (64, 46), (72, 98)]), (30, 96), [IV, 0xE2D2B4, 0xC9B48C]).line([(28, 48), (50, 30), (72, 48)], CLAY, w=8.5)
for a in range(4):
    t = a * math.pi / 2 + .5
    x, y, nx, ny = math.cos(t), math.sin(t), -math.sin(t), math.cos(t)
    d.line([(50 + x * 6, 44 + y * 6), (50 + x * 44, 44 + y * 44)], WOOD, w=4.6).line([(50 + x * 16, 44 + y * 16), (50 + x * 18 + nx * 12, 44 + y * 18 + ny * 12), (50 + x * 42 + nx * 12, 44 + y * 42 + ny * 12), (50 + x * 43, 44 + y * 43)], IV, STRAW, 5)
d.bead(50, 44, 5, GOLD)
d = Draw('spinnery')
d.line([(12, 98), (22, 66), (70, 66), (84, 98)], WOOD, BARK).line([(46 + 32 * math.cos(a * .5236), 46 + 32 * math.sin(a * .5236)) for a in range(13)], 0xB07A44, WOOD, 7)
for a in range(6): d.line([(46, 46), (46 + 28 * math.cos(a * 1.0472), 46 + 28 * math.sin(a * 1.0472))], 0xB07A44, w=4)
d.bead(46, 46, 5, GOLD).fill(el(86, 44, 12, 15), (86, 58), IV, 0xE86A4A, 6).line([(48, 14), (70, 20), (84, 30)], IV, w=3.4)
d = Draw('sawmill')
for x, y in ((24, 88), (50, 88), (76, 88), (37, 68), (63, 68)): d.stripes(el(x, y, 13, 12), (x, y + 12), [BARK, 0xE0B070, 0xC98A44], 6)
d.bent([(12, 54), (18, 42), (26, 54), (34, 42), (42, 54), (50, 42), (58, 54), (66, 42), (74, 54), (82, 42), (88, 54)], STEEL, w=5).line([(10, 40), (90, 40)], STEEL, w=7).line([(8, 40), (2, 28), (12, 22)], WOOD, w=7).line([(92, 40), (98, 28), (88, 22)], WOOD, w=7)
d = Draw('market')
for x in (12, 88): d.line([(x, 98), (x, 40)], WOOD, BARK)
for k in range(5): d.line([(10 + k * 17, 20), (6 + k * 18, 38), (14 + k * 18, 46), (22 + k * 18 - 2, 38), (24 + k * 17 - 4, 20)], (RED, IV)[k % 2], w=7.6)
d.line([(8, 18), (92, 18)], GOLD, w=6).fill(fat([(22, 84), (78, 84)], 9), (78, 92), 0xB07A44, WOOD, 6.4)
for x, c in ((26, 0xF08030), (42, GL), (58, 0x5E86E0), (74, GOLD)): d.fill(el(x, 68, 8), (x, 60), c, w=5.4)
d = Draw('school')
for x in (16, 39, 61, 84): d.line([(x, 90), (x, 50)], IV, 0xD9CDB8, 8)
d.stripes(poly([(2, 46), (50, 12), (98, 46)]), (4, 45), [0x2E5AA8, 0x86AEEA, IV], 7.5).line([(4, 95), (96, 95)], 0x86AEEA, 0x2E5AA8, 8)
d = Draw('harbour')
d.line([(4, 96), (96, 96)], WOOD, BARK, 8).line([(10, 84), (90, 84)], WOOD, BARK, 8)
for x in (16, 84): d.line([(x, 98), (x, 66)], BARK, w=8)
d.line([(50, 78), (50, 12)], 0x9FB0C0, STEEL, 8).line([(32, 28), (68, 28)], 0x9FB0C0, STEEL, 7).line([(22, 52), (26, 70), (50, 80), (74, 70), (78, 52)], 0x9FB0C0, STEEL, 8).line([(44, 12), (50, 2), (56, 12), (50, 16), (44, 12)], STEEL, w=5)
d = Draw('garden')
for k, (r, c, e) in enumerate(((44, GR, GL), (33, IV, 0xF59AB8), (22, GR, GL), (10, 0x5CB4DC, 0xBFE8F0))): d.line([(50 + r * math.cos(a * .3927) * (1 + .10 * math.cos(a * 3.1416)), 54 + r * .92 * math.sin(a * .3927) * (1 + .10 * math.cos(a * 3.1416))) for a in range(17)], c, e, 7.4)
for a in range(4): d.bead(50 + 28 * math.cos(a * 1.5708 + .785), 54 + 26 * math.sin(a * 1.5708 + .785), 5.4, (0xF25C8A, GOLD)[a % 2])
d = Draw('theatre')
for k, (r, c) in enumerate(((46, 0x8C2A5A), (36, 0xC94A7E), (26, 0x8C2A5A))): d.line([(50 - r, 90), (50 - r, 50), (50 - r * .6, 54 - r * .95), (50, 50 - r), (50 + r * .6, 54 - r * .95), (50 + r, 50), (50 + r, 90)], c, w=8.6)
d.line([(38, 60), (42, 72), (56, 72), (62, 60)], GOLD, w=5).bead(42, 50, 4, GOLD).bead(58, 50, 4, GOLD).line([(10, 96), (90, 96)], GOLD, 0xC98A10, 7)
d = Draw('fort')
d.stripes(poly([(14, 96), (14, 46), (86, 46), (86, 96)]), (14, 94), [ROCK, ROCK2, ROCK, ROCK2])
for x in (16, 39, 61, 84): d.line([(x, 46), (x, 30)], ROCK, w=11)
d.line([(50, 30), (50, -4)], WOOD, w=5).bent([(52, -2), (80, 8), (52, 18)], A, B, 6.4)
d = Draw('smithy')
d.stripes(poly([(16, 34), (84, 34), (96, 24), (84, 50), (60, 58), (62, 74), (78, 84), (78, 94), (22, 94), (22, 84), (38, 74), (40, 58), (18, 50)]), (18, 36), [0x5C5470, 0x8C84A4, 0x5C5470], 6.6)
d.line([(30, 24), (64, 2)], WOOD, w=6).line([(60, -8), (76, 12)], STEEL, w=13).line([(20, 24), (14, 10)], GOLD, w=4).line([(34, 18), (32, 4)], GOLD, w=4)
d = Draw('monument')
d.stripes(poly([(34, 90), (40, 18), (50, -2), (60, 18), (66, 90)]), (36, 88), [IV, 0xD9CDB8, IV]).line([(12, 96), (88, 96)], GOLD, 0xC98A10, 9).line([(24, 86), (76, 86)], IV, 0xD9CDB8, 7).bead(50, 30, 6, GOLD)
d = Draw('feast'); d.stripes(el(50, 72, 42, 22), (50, 94), [WOOD, IV, 0xE2D2B4]).fill(el(34, 60, 12, 10), (34, 50), 0xD93A2A, w=6).fill(el(58, 58, 14, 12), (58, 46), 0xD98A3A, 0xF5C070, 6).fill(el(72, 72, 8), (72, 64), 0x6A2C8C, w=5)
for x in (34, 56): d.line([(x, 38), (x + 6, 28), (x - 2, 18), (x + 6, 6)], IV, w=3.4)
d = Draw('wall')
d.line([(4, 72), (6, 94), (50, 102), (94, 94), (96, 72)], ROCK, ROCK2, 10)
for x, y in ((4, 66), (28, 90), (50, 92), (72, 90), (96, 66)): d.line([(x, y), (x, y - 8)], ROCK2, w=11)
d = Draw('road'); d.line([(4, 90), (34, 74), (40, 44), (70, 30), (96, 6)], 0xE6C890, 0xB98A4E, 17)

# ---- Towns: six looks for twelve sizes -----------------------------------------------------------------------------------------------------------------


def house(d, x, y, r, h, n=3, roof=True):
    """Loops of cord stood on end, one inside the other."""
    for i in range(n):
        t = i * d.w * 1.02
        if r - t < 3: break
        q = [(x - r + t, y), (x - r + t, y - h * .58 + t * .15), (x - (r - t) * .45, y - h * .86 + t * .8), (x, y - h + t * 1.3), (x + (r - t) * .45, y - h * .86 + t * .8), (x + r - t, y - h * .58 + t * .15), (x + r - t, y)]
        d.line(q, *((A, B) if i == 0 and roof else (IV, 0xE2D2B4) if i % 2 else (A, B)))


def tower(d, x, y, r, h):
    d.stripes(poly([(x - r, y), (x - r, y - h), (x + r, y - h), (x + r, y)]), (x - r, y - 2), [IV, 0xE2D2B4, IV])
    d.bent([(x - r - 6, y - h + 2), (x, y - h - r * 2.1), (x + r + 6, y - h + 2)], A, B, 7.6)


TOWN = [lambda d: house(d, 50, 94, 27, 62), lambda d: (house(d, 30, 78, 20, 50), house(d, 66, 95, 25, 66)), lambda d: (house(d, 22, 80, 18, 48), house(d, 80, 82, 18, 50), house(d, 51, 96, 25, 86)),
        lambda d: (tower(d, 74, 70, 12, 42), house(d, 20, 78, 18, 50), house(d, 50, 84, 20, 74), house(d, 32, 98, 19, 46), house(d, 76, 98, 20, 50)),
        lambda d: (tower(d, 22, 72, 12, 46), tower(d, 80, 72, 12, 54), house(d, 51, 82, 24, 92), house(d, 20, 98, 18, 46), house(d, 80, 98, 18, 46), house(d, 50, 100, 18, 42)),
        lambda d: (tower(d, 12, 70, 11, 50), tower(d, 90, 70, 11, 50), tower(d, 34, 62, 12, 66), tower(d, 68, 62, 12, 66), house(d, 51, 84, 24, 96), house(d, 16, 98, 18, 48), house(d, 86, 98, 18, 48), house(d, 51, 101, 19, 44))]
for i, f in enumerate(TOWN):
    d = Draw('town%d' % i, 6.8 if i < 3 else 6)
    f(d)
    if i > 1: d.line([(51, (96, 96, 96, 14, -6, -10)[i] - (86 if i == 2 else 4)), (51, (96, 96, -8, -14, -28, -32)[i])], WOOD, w=4.6).bent([(52, (0, 0, -7, -14, -28, -32)[i]), (72, (0, 0, 0, -7, -20, -24)[i]), (52, (0, 0, 7, 1, -12, -16)[i])], TIP, w=5.4)

# ---- Wonders -----------------------------------------------------------------------------------------------------------------------------------------------

G2 = 0xC98A10
d = Draw('wonder0'); house(d, 50, 96, 40, 96, 4)
d.dyed({A: 0xB0482C, B: 0xF08A4A}).line([(50, 6), (50, -8)], WOOD, w=5).bead(50, -10, 6, GOLD).bead(22, 44, 5, GOLD).bead(78, 44, 5, GOLD).line([(84, 60), (100, 60), (100, 74)], WOOD, w=5).fill(el(100, 80, 9), (100, 72), GOLD, 0xFFE08A, 5)
d = Draw('wonder1')
for k in range(7): d.line([(50 - 27 + k * 2.4, 96 - k * 15), (50, 101 - k * 15), (50 + 27 - k * 2.4, 96 - k * 15), (50, 88 - k * 15), (50 - 27 + k * 2.4, 95 - k * 15)], (0x2E5AA8, IV)[k % 2], (0x86AEEA, 0xE2D2B4)[k % 2], 7.6)
d.line([(50, -8), (50, -26)], GOLD, w=6).bead(50, -28, 7, GOLD)
d = Draw('wonder2')
for k, c in enumerate((GOLD, 0x8C2A2A, GOLD)): d.line([(6 + k * 9, 98), (6 + k * 9, 40), (24 + k * 5, 10 + k * 9), (50, 0 + k * 10), (76 - k * 5, 10 + k * 9), (94 - k * 9, 40), (94 - k * 9, 98)], c, G2 if c == GOLD else 0xC85040, 8.8)
for x in (38, 50, 62): d.line([(x, 98), (x, 42)], WOOD, w=5.5)
d = Draw('wonder3', 7.4)
for r, c, e in ((44, WOOD, 0xB07A44), (20, WOOD, 0xB07A44)): d.line([(50 + r * math.cos(a * .5236), 44 + r * math.sin(a * .5236)) for a in range(13)], c, e)
for a in range(8): d.line([(50 + 12 * math.cos(a * .7854), 44 + 12 * math.sin(a * .7854)), (50 + 50 * math.cos(a * .7854 + .15), 44 + 50 * math.sin(a * .7854 + .15))], WOOD, w=5.4)
d.bead(50, 44, 7, GOLD)
for y in (88, 98): d.line([(2, y), (18, y - 7), (34, y), (50, y - 7), (66, y), (82, y - 7), (98, y)], 0x2D86B8, 0xBFE8F0, 7)
d = Draw('wonder4'); d.line([(22, 96), (24, 66), (36, 52), (60, 52), (72, 66), (74, 96)], GOLD, G2, 9).fill(fat([(36, 54), (62, 50)], 15), (70, 42), GOLD, G2, 7.4).line([(64, 46), (74, 24), (72, 10)], GOLD, G2, 13).fill(poly([(62, -2), (80, -10), (100, 14), (92, 22), (72, 18)]).buffer(2), (66, 12), GOLD, G2, 7).line([(62, -6), (52, 10), (54, 30)], IV, w=7).line([(22, 52), (8, 60), (6, 78)], IV, w=8).bead(82, 4, 3.4).line([(8, 98), (92, 98)], 0x8C2A2A, 0xC85040, 8)
d = Draw('wonder5')
for k, (y, c, e) in enumerate(((94, 0x2E5AA8, 0x86AEEA), (78, RED, 0xF59A8A), (62, GR, GL), (46, GOLD, 0xFFE08A), (30, 0x6A2C8C, 0xB478D8))): d.bent([(14 + k * 4, y), (86 - k * 4, y), (86 - k * 4, y - 9), (14 + k * 4, y - 9), (14 + k * 4, y)], c, e, 6.6)
for s in (-1, 1): d.bent([(50, 16), (50 + s * 30, 8), (50 + s * 30, -20), (50, -12)], IV, 0xE2D2B4, 7)
d = Draw('wonder6')
for x in (8, 92): d.line([(x, 100), (x, -4)], WOOD, BARK, 9)
d.line([(6, 0), (94, 0)], WOOD, BARK, 9).line([(6, 86), (94, 86)], WOOD, BARK, 9)
for k in range(9): d.line([(18 + k * 8, 4), (18 + k * 8, 82)], (GOLD, RED, 0x2E5AA8)[min(k, 8 - k) % 3], w=6)
for k in range(3): d.line([(16, 30 + k * 18), (84, 30 + k * 18)], IV, w=5)
d = Draw('wonder7'); d.stripes(poly([(28, 96), (38, 16), (62, 16), (72, 96)]), (30, 94), [RED, IV, RED, IV]).line([(34, 14), (66, 14)], WOOD, w=7).fill(el(50, -2, 13), (50, 10), GOLD, 0xFFF0A0, 6.6)
for s in (-1, 1): d.line([(50 + s * 20, -4), (50 + s * 48, -14)], 0xFFE08A, w=5).line([(50 + s * 20, 2), (50 + s * 48, 6)], 0xFFE08A, w=5)
d.line([(6, 98), (24, 92), (50, 99), (76, 92), (94, 98)], 0x2D86B8, 0xBFE8F0, 7)
d = Draw('wonder8', 8)
d.line([(36, 62), (32, 80), (30, 98), (42, 98)], STEEL, 0x8C96A8, 11).line([(64, 62), (68, 80), (68, 98), (80, 98)], STEEL, 0x8C96A8, 11).stripes(poly([(24, 24), (76, 24), (66, 68), (34, 68)]).buffer(3), (30, 64), [STEEL, 0x8C96A8, GOLD, 0x8C96A8], 7.4)
d.line([(26, 28), (8, 44), (14, 64)], STEEL, 0x8C96A8, 10).line([(74, 28), (94, 14), (92, -14)], STEEL, 0x8C96A8, 10).fill(el(50, 4, 15, 16), (50, 20), STEEL, 0x8C96A8, 7).line([(40, 2), (60, 2)], INK, w=5).line([(92, -14), (92, -34)], GOLD, w=6)
d = Draw('wonder9')
for k in range(4):
    r, y = 46 - k * 11, 94 - k * 24
    d.bent([(50 - r, y), (50 + r, y)], 0xC98A5A, 0xE6B98A, 8.4)
    for x in range(int(50 - r + 5), int(50 + r), 14): d.line([(x, y - 6), (x - 4, y - 14), (x + 4, y - 16), (x + 4, y - 7)], GR, GL, 5.6)
    for s in (-1, 1): d.line([(50 + s * (r - 1), y), (50 + s * (r + 2), y + 13)], GL, w=4.6)
d.bead(50, 2, 6, 0xF25C8A).bead(24, 52, 4.4, 0xF25C8A).bead(74, 30, 4.4, GOLD).bead(38, 78, 4.4, GOLD)
d = Draw('wonder10')
for x, y, c, e, up in ((32, 46, IV, 0xE2D2B4, 1), (68, 58, 0x8C2A5A, 0xC94A7E, -1)):
    d.fill(poly([(x - 26, y - 34), (x, y - 40), (x + 26, y - 34), (x + 22, y + 12), (x, y + 34), (x - 22, y + 12)]).buffer(3), (x, y + 36), c, e, 7.2)
    k = INK if up == 1 else IV
    d.line([(x - 15, y - 15), (x - 9, y - 20), (x - 4, y - 14)], k, w=5).line([(x + 5, y - 14), (x + 10, y - 20), (x + 15, y - 15)], k, w=5).line([(x - 11, y + 10 - up * 5), (x, y + 10 + up * 5), (x + 11, y + 10 - up * 5)], k, w=5.4)
d = Draw('wonder11'); d.stripes(poly([(18, 96), (24, 60), (76, 60), (82, 96)]), (20, 94), [IV, 0xD9CDB8, IV]).line([(16, 60), (22, 34), (50, 20), (78, 34), (84, 60)], 0x2A3F8C, 0x86AEEA, 9).line([(28, 58), (34, 42), (50, 34), (66, 42), (72, 58)], 0x2A3F8C, 0x86AEEA, 8).line([(48, 44), (84, 4)], GOLD, G2, 12)
for x, y in ((18, 10), (40, -8), (100, -14)): d.line([(x - 6, y), (x + 6, y)], 0xFFE08A, w=4).line([(x, y - 6), (x, y + 6)], 0xFFE08A, w=4)
d = Draw('wonder12'); d.stripes(poly([(12, 34), (88, 34), (78, 92), (22, 92)]).buffer(3), (16, 88), [RED, 0xF59A8A, RED, GOLD]).stripes(el(50, 32, 42, 14), (50, 45), [IV, 0xE2D2B4])
for x in (20, 40, 60, 80): d.bent([(x - 9, 46), (x, 86), (x + 9, 46)], IV, w=3.6)
d.line([(24, -8), (46, 22)], WOOD, w=6).bead(24, -8, 6, GOLD).line([(80, -12), (58, 20)], WOOD, w=6).bead(80, -12, 6, GOLD)
d = Draw('wonder13')
for y in (88, 98): d.line([(2, y), (18, y - 7), (34, y), (50, y - 7), (66, y), (82, y - 7), (98, y)], 0x2D86B8, 0xBFE8F0, 7)
for k, c in enumerate((0xE0A050, WOOD)): d.line([(-2, 78 + k * -2), (24, 50 + k * 11), (50, 40 + k * 11), (76, 50 + k * 11), (102, 78 - k * 2)], c, BARK if k else 0xF6DA94, 9)
for x, y in ((14, 58), (38, 38), (62, 38), (86, 58)): d.line([(x, y + 6), (x, y - 22)], WOOD, w=6)
d.line([(14, 36), (26, 28), (38, 16), (50, 22), (62, 16), (74, 28), (86, 36)], RED, IV, 5).bead(38, 13, 5, GOLD).bead(62, 13, 5, GOLD)

# ---- Signs -----------------------------------------------------------------------------------------------------------------------------------------------------

d = Draw('star', 9.5)
d.stripes(poly([(50 + (48 if i % 2 == 0 else 23) * math.sin(i * math.pi / 5), 54 - (48 if i % 2 == 0 else 23) * math.cos(i * math.pi / 5)) for i in range(10)]).buffer(3), (50, 6), [0xF0A800, 0xFFD75A, 0xFFF0A0])
d = Draw('food', 11); d.fill(el(50, 60, 36, 33), (50, 92), 0xD9862E, 0xFFC878).line([(36, 40), (46, 54)], 0xFFF0D0, w=7).line([(54, 36), (64, 50)], 0xFFF0D0, w=7)
d = Draw('thread', 10); d.fill(el(48, 50, 40, 40), (56, 88), 0xE0502A, 0xFFA070).line([(56, 88), (76, 94), (94, 84)], 0xE0502A, 0xFFA070)
d = Draw('idea', 9); d.fill(el(50, 40, 32, 33), (50, 72), 0x2A6FD0, 0x9CCBFF).line([(38, 78), (62, 78)], GOLD, w=9).line([(42, 91), (58, 91)], GOLD, w=9)
d = Draw('heart', 12); d.fill(poly([(50, 92), (10, 50), (12, 26), (30, 14), (50, 28), (70, 14), (88, 26), (90, 50)]).buffer(3), (50, 90), 0xE0302A, 0xFF7A6A)
d = Draw('sword', 9); d.line([(12, 92), (30, 72)], WOOD, w=12).bent([(18, 60), (44, 86)], GOLD, w=10).bent([(32, 58), (88, 6), (92, 12), (42, 70)], STEEL, IV, 10)
d = Draw('gear', 12); d.line([(50 + 27 * math.cos(a * .5236), 50 + 27 * math.sin(a * .5236)) for a in range(13)], 0x5C5470, w=13)
for a in range(8): d.line([(50 + 32 * math.cos(a * .7854), 50 + 32 * math.sin(a * .7854)), (50 + 46 * math.cos(a * .7854), 50 + 46 * math.sin(a * .7854))], 0x5C5470, w=12)
d = Draw('back', 13); d.line([(26, 34), (58, 28), (86, 46), (80, 76), (48, 86)], 0x5C5470).bent([(44, 8), (18, 34), (46, 58)], 0x5C5470)
d = Draw('go', 14); d.bent([(34, 14), (72, 50), (34, 86)], IV)
d = Draw('cross', 14); d.line([(18, 18), (82, 82)], IV).line([(82, 18), (18, 82)], IV)
d = Draw('tick', 15); d.bent([(12, 54), (38, 82), (90, 16)], 0xF2FFD8, w=15)
d = Draw('lock', 11); d.line([(28, 46), (30, 20), (50, 10), (70, 20), (72, 46)], STEEL, 0x8C96A8).fill(poly([(18, 46), (82, 46), (82, 92), (18, 92)]).buffer(3), (18, 48), GOLD, G2)
d = Draw('sound', 11); d.fill(poly([(8, 36), (28, 36), (52, 12), (52, 88), (28, 64), (8, 64)]), (10, 60), IV).line([(66, 32), (74, 50), (66, 68)], IV, w=9).line([(80, 18), (94, 50), (80, 82)], IV, w=9)
d = Draw('note', 11); d.fill(el(26, 78, 16, 13), (36, 74), IV).line([(39, 74), (39, 14)], IV, w=9).fill(el(72, 68, 16, 13), (82, 62), IV).line([(85, 64), (85, 6)], IV, w=9).line([(39, 14), (85, 6)], IV, w=13)
d = Draw('eye', 9); d.line([(4, 50), (26, 26), (50, 18), (74, 26), (96, 50), (74, 74), (50, 82), (26, 74), (4, 50)], 0x5C5470).fill(el(50, 50, 17), (50, 34), 0x2A6FD0, 0x9CCBFF)
d = Draw('horn', 9); d.fill(poly([(8, 40), (50, 30), (92, 8), (92, 84), (50, 64), (8, 56)]), (10, 54), GOLD, G2).line([(26, 62), (32, 86), (46, 84)], WOOD)
d = Draw('gift', 10); d.fill(poly([(12, 40), (88, 40), (84, 94), (16, 94)]), (14, 90), 0xC94A7E, 0xF59AC0).line([(50, 38), (50, 94)], GOLD).line([(50, 38), (24, 28), (26, 8), (50, 38), (74, 8), (78, 28), (50, 38)], GOLD, w=9)
d = Draw('peace', 9); d.line([(8, 92), (40, 60), (86, 12)], GR)
for x, y in ((36, 64), (52, 48), (68, 32)): d.fill(el(x - 14, y - 10, 13, 8), (x, y), GL, GR, 7).fill(el(x + 12, y + 14, 8, 13), (x, y), GL, GR, 7)
d = Draw('flag', 10); d.line([(22, 98), (22, 4)], WOOD, BARK).stripes(poly([(28, 8), (90, 22), (28, 58)]), (30, 54), [A, B, A])
d = Draw('mat', 9); d.stripes(poly([(6, 14), (94, 14), (94, 86), (6, 86)]).buffer(2), (8, 84), [A, TIP, A, B])
d = Draw('hourglass', 9); d.line([(18, 6), (82, 6)], WOOD).line([(18, 94), (82, 94)], WOOD).line([(26, 10), (30, 34), (50, 50), (30, 66), (26, 90)], STEEL).line([(74, 10), (70, 34), (50, 50), (70, 66), (74, 90)], STEEL).fill(el(50, 82, 18, 9), (50, 90), GOLD)
d = Draw('deal', 10); d.line([(6, 40), (40, 22), (72, 40), (88, 58)], 0xF08A4A, 0xFFD0A0, 13).line([(94, 40), (62, 22), (34, 42), (14, 60)], 0x2E5AA8, 0x86AEEA, 13)
d = Draw('fair', 8)
for k in range(5): d.line([(50, 10), (10 + k * 20, 44)], (RED, IV)[k % 2], w=13)
for x in (12, 88): d.line([(x, 46), (x, 96)], WOOD)
d.line([(50, 12), (50, -6)], WOOD, w=6).bent([(52, -6), (74, 2), (52, 10)], GOLD, w=7).stripes(poly([(30, 96), (30, 66), (70, 66), (70, 96)]), (32, 94), [GOLD, 0xFFE08A, GOLD])
d = Draw('horseshoe', 11); d.line([(24, 90), (14, 50), (30, 16), (50, 8), (70, 16), (86, 50), (76, 90)], STEEL, 0x8C96A8, 14)

# The cat that explains things: one long red cord with a will of its own.
C1, C2 = 0xE0662A, 0xFFB070
for n in ('cat', 'catblink', 'cattalk', 'cathappy'):
    d = Draw(n, 7.4)
    d.line([(72, 92), (96, 88), (104, 66), (92, 50), (100, 36)], C1, C2, 9)
    d.fill(poly([(24, 98), (28, 62), (50, 50), (72, 62), (78, 98)]).buffer(4), (26, 96), C1, C2).line([(38, 98), (38, 80)], C2, C1).line([(62, 98), (62, 80)], C2, C1)
    d.bent([(22, 22), (18, -12), (40, 6)], C1, C2).bent([(60, 6), (82, -12), (78, 22)], C1, C2).fill(el(50, 28, 33, 28), (50, 55), C1, C2)
    if n == 'catblink' or n == 'cathappy':
        k = 4 if n == 'catblink' else -5
        for x in (36, 64): d.line([(x - 7, 26), (x, 26 + k), (x + 7, 26)], INK, w=4.6)
    else:
        for x in (36, 64): d.bead(x, 25, 6.4)
    d.line([(46, 36), (50, 40), (54, 36)], INK, w=4.6)
    if n == 'cattalk': d.fill(el(50, 47, 6, 5), (50, 42), 0x8C2A2A, w=5)
    else: d.line([(42, 45), (46, 48), (50, 42), (54, 48), (58, 45)], INK, w=3)
    for s in (-1, 1): d.line([(50 + s * 22, 38), (50 + s * 44, 34)], IV, w=2.6).line([(50 + s * 22, 42), (50 + s * 43, 46)], IV, w=2.6)

if __name__ == '__main__':
    import sys
    pick = [n for n in ALL if any(n.startswith(q) for q in sys.argv[2].split(','))]
    show(pick, sys.argv[1], int(sys.argv[3]), int(sys.argv[4]))
