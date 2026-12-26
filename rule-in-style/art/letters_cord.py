"""The name of the game laid in rope, and faces of the peoples."""
import math
from cord import *
from figures import FOLK, head

for p in FOLK:
    d = Draw('head_' + p, 7)
    d.line([(34, 98), (38, 80), (44, 66)], A, B, 12)
    head(d, p, 44, 48, 1.35)

# Letters: strokes on a field 100 high, with small ends that show it is rope.
L = {
    'R': (62, [[(8, 100), (8, 4)], [(8, 6), (34, 2), (54, 14), (52, 38), (32, 50), (10, 50)], [(28, 50), (42, 72), (58, 100)]]),
    'u': (56, [[(8, 38), (8, 76), (18, 98), (36, 98), (48, 80)], [(48, 38), (48, 84), (54, 100)]]),
    'l': (24, [[(10, 0), (10, 82), (22, 99)]]),
    'e': (56, [[(8, 68), (48, 66), (46, 46), (28, 37), (11, 48), (6, 70), (14, 92), (32, 100), (50, 91)]]),
    'i': (20, [[(10, 40), (10, 100)]]),
    'n': (56, [[(8, 100), (8, 38)], [(8, 56), (22, 40), (40, 42), (48, 60), (48, 100)]]),
    'S': (58, [[(50, 16), (34, 3), (14, 8), (8, 26), (22, 44), (42, 56), (52, 76), (40, 96), (20, 100), (5, 86)]]),
    't': (40, [[(16, 14), (16, 82), (26, 100), (36, 96)], [(2, 40), (34, 38)]]),
    'y': (54, [[(6, 38), (28, 92)], [(50, 38), (30, 88), (18, 122), (2, 120)]]),
}


DARK = 0x2A1A30


def word(d, t, x, y, k, w, cols):
    # A dark cord below keeps it readable on any land.
    for a, c in zip([x + sum(30 * k if q == ' ' else (L[q][0] + 16) * k for q in t[:i]) for i in range(len(t))], t):
        if c == ' ': continue
        for s in L[c][1]: d.line([(a + p * k, y + q * k) for p, q in s], DARK, DARK, w * 1.36)
        if c == 'i': d.bead(a + 10 * k, y + 14 * k, w * .98, DARK)
    for i, c in enumerate(t):
        if c == ' ': x += 30 * k; continue
        wd, st = L[c]
        a, b = cols[i % len(cols)]
        for s in st:
            # A flat braid: three thin cords side by side, sewn on, the middle one bright.
            m = LineString([(x + p * k, y + q * k) for p, q in curve(s)])
            for o, q in ((-w * .36, a), (w * .36, a), (0, b)):
                g = m.offset_curve(o) if o else m
                if g.geom_type != 'LineString': g = max(g.geoms, key=lambda z: z.length)
                d.line(list(g.simplify(.4).coords), q, q, w * .37)
        if c == 'i': d.bead(x + 10 * k, y + 14 * k, w * .8, a); d.bead(x + 10 * k, y + 14 * k, w * .45, b)
        x += (wd + 16) * k
    return x


C = [(0xE23A1A, 0xFF9A5A), (0xF0A010, 0xFFD75A), (0x00857A, 0x3CCBB0), (0x3F56B0, 0x90A8F0), (0xC0248A, 0xF07AC0)]
d = Draw('title', 17)
word(d, 'Rule', 0, 0, 1, 19, C)
word(d, 'in Style', -12, 140, .56, 11.5, [(0xFFF6DC, 0xE8CF9C)])
d = Draw('mark', 15)
d.stripes(poly([(50 + (56 if i % 2 == 0 else 27) * math.sin(i * math.pi / 5), 54 - (56 if i % 2 == 0 else 27) * math.cos(i * math.pi / 5)) for i in range(10)]).buffer(4), (50, 0), [0xF0A800, 0xFFD75A, 0xFFF0A0], 11)
d = Draw('world', 9); d.fill(el(50, 50, 44), (50, 94), 0x3F8DB4, 0x7FC0DC).fill(el(38, 40, 20, 16), (38, 56), GR if False else 0x4E8F42, 0x8CBF52, 8).fill(el(66, 66, 14, 11), (66, 77), 0x4E8F42, 0x8CBF52, 8)
d = Draw('finger', 8); d.line([(46, 96), (30, 76), (24, 62), (34, 60), (42, 68), (42, 20), (50, 12), (58, 20), (58, 52)], IV, 0xE2D2B4).line([(58, 56), (66, 48), (74, 54), (74, 60), (82, 54), (90, 62), (88, 82), (80, 98)], IV, 0xE2D2B4)
d = Draw('undo', 13); d.line([(30, 30), (62, 28), (84, 48), (78, 76), (50, 88), (24, 80)], 0x5C5470).bent([(46, 6), (22, 30), (46, 52)], 0x5C5470)
d = Draw('fast', 14); d.bent([(12, 16), (44, 50), (12, 84)], IV).bent([(52, 16), (84, 50), (52, 84)], IV)
d = Draw('zzz', 10)
for x, y, k in ((10, 58, 1), (46, 26, .8), (74, 2, .62)): d.bent([(x, y), (x + 32 * k, y), (x, y + 34 * k), (x + 32 * k, y + 34 * k)], 0x3F56B0, 0x90A8F0, 10 * k + 1)
d = Draw('rich', 8)
d.line([(50 + 34 * math.sin(q * math.pi / 6), 52 - 32 * math.cos(q * math.pi / 6)) for q in range(13)], 0xF6B828, 0xFFE89A, 12)
for q in range(6):
    a = q * math.pi / 3 + .5
    d.bead(50 + 34 * math.cos(a), 52 + 32 * math.sin(a), 8, (0xE0482E, 0xFFF6DC)[q % 2])
d.line([(50, 38), (50, 66)], 0x3E8A3A, 0x9CD66A, 9).line([(36, 52), (64, 52)], 0x3E8A3A, 0x9CD66A, 9)
d = Draw('raft', 8)
for k, y in enumerate((82, 92)): d.line([(4 + k * 5, y), (30, y + 7), (70, y + 7), (96 - k * 5, y)], 0xC98A44, WOOD, 9)
d = Draw('head_folk', 8); d.fill(el(50, 58, 30, 32), (50, 90), 0xF2D27A, 0xFFF0C0).line([(22, 46), (34, 14), (50, 4), (66, 14), (78, 46)], 0x2F7FA8, 0x7FC0DC, 10).bead(50, 2, 8, 0xF25C8A).bead(40, 56, 4.6).bead(60, 56, 4.6).line([(42, 70), (50, 76), (58, 70)], INK, w=4)
if __name__ == '__main__':
    import sys
    show([n for n in ALL if n[:4] in ('head', 'titl', 'mark', 'worl', 'fing', 'undo', 'fast', 'zzz')], sys.argv[1], 150, 7)
