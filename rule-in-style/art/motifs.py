"""Every picture on the carpet. Writes assets/motifs.png and assets/motifs.txt (name x y width height). Usage: motifs.py assets [sheet.png]"""
import sys
import numpy as np
from PIL import Image
from knots import Grid, sheet

ALL = {}


def add(name, g):
    ALL[name] = g
    return g


# ---- Land -----------------------------------------------------------------------------------------------------------------------------

def cypress(g, x, top, bottom, half, dark='D', light='G'):
    for i in range(top, bottom):
        k = min(half, 1 + (i - top) // 3)
        g.rect(x - k, i, 2 * k + 1, 1, dark)
        if (i - top) % 4 == 2 and k > 1: g.rect(x - k + 1, i, 2 * k - 1, 1, light)
    g.rect(x, bottom, 1, 2, 'N')


def leafy(g, x, y, r, dark='D', light='G', dot=None):
    """A round tree built from stepped rows with leaves in fives."""
    for j in range(-r, r + 1):
        k = r - max(0, abs(j) - r // 2)
        g.rect(x - k, y + j, 2 * k + 1, 1, dark)
    for j in range(-r + 1, r, 3):
        for i in range(-r + 1, r, 3):
            if abs(i) + abs(j) < r + 1: g.px(x + i, y + j, light).px(x + i + 1, y + j, light)
    if dot:
        for i, j in ((-r // 2, -1), (r // 2, -r // 2 + 0), (0, r // 2)): g.rect(x + i, y + j, 2, 2, dot)
    g.rect(x, y + r + 1, 1, 3, 'N')


for v, spec in enumerate(([(9, 3, 25, 4), (26, 5, 27, 4), (18, 9, 32, 5)], [(8, 8, 30, 4), (18, 2, 24, 4), (28, 7, 31, 4)], [(10, 3, 27, 5), (22, 8, 31, 4), (30, 3, 22, 3)])):
    g = Grid()
    for x, a, b, k in spec: cypress(g, x, a, b, k)
    add('forest%d' % v, g.rim())


def peak(g, cx, top, bottom, half, body, snow, line):
    g.steps(cx, top, bottom, half, body, 2)
    h = bottom - top
    g.steps(cx, top, top + h // 3, half // 3, snow, 2)
    # Latch hooks run down the middle of the slope.
    for i in range(top + h // 2, bottom - 2, 5):
        g.rect(cx - 1, i, 3, 1, line).px(cx, i + 1, line).px(cx, i + 2, line)


for v, spec in enumerate(([(12, 6, 31, 12), (25, 13, 32, 9)], [(23, 4, 31, 12), (10, 14, 32, 8)], [(18, 4, 31, 15)])):
    g = Grid()
    for n, (x, a, b, k) in enumerate(spec): 
        p = Grid(); peak(p, x, a, b, k, 'n' if n == 0 else 'N', 'W', 'K'); g.put(p.rim())
    add('hill%d' % v, g)

# ---- What the land offers --------------------------------------------------------------------------------------------------------------

def pomegranate(g, x, y, big=True):
    g.rect(x - 2, y - 1, 5, 4, 'R').rect(x - 1, y - 2, 3, 6, 'R').px(x - 1, y - 1, 'P').px(x - 1, y - 3, 'Y').px(x + 1, y - 3, 'Y').px(x, y - 3, 'O')


g = Grid()
g.rect(17, 24, 2, 8, 'N').line(12, 20, 17, 26, 'N').line(23, 20, 18, 26, 'N')
for x, y in ((18, 8), (10, 13), (26, 13), (14, 18), (22, 18)):
    for s in (-1, 1): g.line(x, y + 3, x + s * 5, y - 1, 'G', 2)
g.oval(18, 14, 12, 9, 'D')
for x, y in ((9, 10), (15, 7), (21, 6), (26, 10), (12, 20), (24, 20), (18, 12)): g.rect(x, y, 3, 1, 'G').px(x + 1, y - 1, 'G')
for x, y in ((12, 13), (24, 14), (18, 18), (18, 8)): pomegranate(g, x, y)
add('fruit', g.rim())


def ram(c='W', horn='Y', leg='K', shade='c'):
    return Grid(24, 20).art(0, 0, '''
..................HH....
.................H..H...
...........wwww..H.HH...
...wwwwwwwwwwwwwwKKH....
..wwswwswwswwswwKKKK....
.wwwwwwwwwwwwwwwKWKKK...
.wswwswwswwswwswKKKKKK..
.wwwwwwwwwwwwwwwwKKKK...
.wwswwswwswwswwswwK.....
.wwwwwwwwwwwwwwwww......
..wswwswwswwswwsw.......
..wwwwwwwwwwwwwww.......
...wwwwwwwwwwwww........
...LL.LL....LL.LL.......
...LL.LL....LL.LL.......
...LL.LL....LL.LL.......
''').swap(w=c, s=shade, H=horn, L=leg)


g = Grid()
g.put(ram().rim(), 1, 3).put(ram('c', 'Y', 'K', 'C').rim(), 11, 17)
add('sheep', g)

STAG = '''
.........N....N...N....N
.........N.N..N...N..N.N
..........NNN.N...N.NNN.
............NNN...NNN...
..............NN.NN.....
...............NNN......
..............OOOOO.....
..............OKOOOOO...
..............OOOOOOK...
.............OOOO.......
...........OOOOOO.......
.OOOOOOOOOOOOOOO........
OOOWOOOWOOOWOOOO........
O.OOOOOOOOOOOOOO........
..OOWOOOWOOOWOO.........
..OOOOOOOOOOOOO.........
..OO.OO....OO.OO........
..OO..OO...OO..OO.......
..O....O...O....O.......
..O....O...O....O.......
..K....K...K....K.......
'''
g = Grid()
cypress(g, 30, 4, 28, 3)
cypress(g, 4, 8, 20, 3)
g.rim().put(Grid(26, 23).art(1, 1, STAG).rim(), 5, 11)
add('deer', g)

FISH = '''
.........BB........
.......SSSSSS......
SS...SSSSSSSSSS....
.SS.SSWSWSWSSKSS...
..SSSSSWSWSWSSSSS..
.SS.SSWSWSWSSSSS...
SS...SSSSSSSSSS....
.......SSSSSS......
.........BB........
'''
g = Grid()
g.put(Grid(21, 11).art(1, 1, FISH).rim(), 2, 5).put(Grid(21, 11).art(1, 1, FISH).swap(S='P').rim().flip(), 13, 19)
add('fish', g)


def ear(g, x, y, h, c='Y'):
    g.rect(x, y + 6, 1, h, 'G')
    for i in range(0, 8, 2): g.px(x - 1, y + i, c).px(x + 1, y + i, c).px(x, y + i, c).px(x, y + i + 1, 'O')
    g.px(x, y - 1, c)


g = Grid()
for x, y in ((8, 6), (18, 3), (28, 6), (13, 14), (23, 14)): ear(g, x, y, 12); 
g.rim()
add('wheat', g)

g = Grid()
p = Grid(); peak(p, 18, 3, 32, 15, 'M', 'W', 'K'); g.put(p.rim())
for x, y in ((12, 20), (22, 18), (17, 26), (26, 27), (8, 28)): g.rect(x, y, 4, 3, 'Y').rect(x + 1, y, 2, 1, 'y').px(x, y + 2, 'O')
add('stone', g)

# A spring: an eight-pointed star of water in a stone ring.
g = Grid()
g.poly([(18, 3), (33, 18), (18, 33), (3, 18)], 'W').rect(7, 7, 22, 22, 'W')
g.poly([(18, 6), (30, 18), (18, 30), (6, 18)], 'b').rect(9, 9, 18, 18, 'b')
g.poly([(18, 10), (26, 18), (18, 26), (10, 18)], 'S').poly([(18, 14), (22, 18), (18, 22), (14, 18)], 'W')
add('spring', g.rim())

g = Grid()
g.oval(18, 21, 12, 10, 'O')
for i in range(-10, 11, 4): g.line(18 + i, 12, 18 + i + 4, 30, 'Y')
b = Grid(); b.oval(18, 21, 12, 10, 'K'); g.a[b.a == '.'] = '.'
g.line(28, 27, 34, 31, 'O', 2)
add('bale', g.rim())

g = Grid()
g.rect(4, 9, 13, 20, 'W').rect(19, 9, 13, 20, 'W').rect(17, 10, 2, 20, 'c')
for y in range(12, 27, 4): g.rect(6, y, 9, 1, 'R').rect(21, y, 9, 1, 'B')
g.rect(6, 12, 4, 5, 'Y').rect(26, 20, 4, 5, 'G').rect(3, 28, 30, 2, 'R')
add('book', g.rim())

# ---- People -----------------------------------------------------------------------------------------------------------------------------

def head(g, x, y, hat='T', face='F'):
    """Seen a little from the side, so that everyone looks where they go."""
    g.rect(x, y, 6, 6, face).px(x + 4, y + 2, 'K').px(x + 2, y + 2, 'K').px(x + 6, y + 3, face).rect(x + 3, y + 4, 2, 1, 'r')
    g.rect(x - 1, y - 2, 8, 2, hat).rect(x + 1, y - 4, 4, 2, hat).px(x + 2, y - 5, 'Y').px(x + 3, y - 5, 'Y').rect(x - 1, y, 1, 4, 'K')


def coat(g, x, y, w, h, spread=2):
    """A stiff coat that widens towards the hem, with a woven front."""
    for i in range(h):
        k = i * spread // h
        g.rect(x - k, y + i, w + 2 * k, 1, 'T')
    m = x + w // 2
    for i in range(1, h - 2, 3): g.px(m, y + i, 'l').px(m - 1, y + i + 1, 'l').px(m + 1, y + i + 1, 'l')
    g.rect(x - spread, y + h - 2, w + 2 * spread, 1, 'l').rect(x - spread, y + h - 1, w + 2 * spread, 1, 't')


def boots(g, x, y, step):
    a, b = ((0, 5), (-1, 6))[step]
    g.rect(x + a, y, 2, 3, 'K').rect(x + a, y + 2, 3, 1, 'K').rect(x + b, y, 2, 3, 'K').rect(x + b, y + 2, 3, 1, 'K')


def walker(step):
    g = Grid()
    boots(g, 13, 29, step)
    coat(g, 12, 16, 9, 13)
    head(g, 14, 10)
    g.rect(20, 18, 5, 2, 'T').rect(25, 18, 2, 2, 'F').rect(9, 18, 3, 2, 'T').rect(8, 20, 2, 4, 'T').rect(8, 24, 2, 2, 'F')
    g.rim()
    s = Grid(); s.rect(27, 5, 1, 26, 'n').poly([(27.5, 0), (30, 4.6), (27.5, 8), (25, 4.6)], 'm'); s.rim()
    s.put(g)
    s.rect(27, 17, 1, 4, 'n').rect(26, 18, 3, 2, 'F')
    return s


def archer(step):
    g = Grid()
    boots(g, 12, 29, step)
    coat(g, 11, 16, 9, 13)
    head(g, 13, 10)
    g.rect(19, 18, 8, 2, 'T').rect(27, 18, 2, 2, 'F').rect(8, 17, 4, 2, 'T').rect(13, 19, 5, 2, 'T').rect(17, 18, 2, 2, 'F')
    q = Grid(); q.rect(6, 12, 4, 10, 'N').px(6, 10, 'W').px(8, 9, 'W').px(9, 11, 'W').px(6, 11, 'W').px(8, 10, 'W')
    q.put(g)
    b = Grid()
    for y, x in enumerate((26, 27, 28, 29, 30, 30, 31, 31, 31, 31, 31, 31, 30, 30, 29, 28, 27, 26)): b.rect(x, 10 + y, 2, 1, 'N')
    q.put(b)
    q.rim()
    for y in range(11, 28): q.px(26 if y in (11, 27) else 25 - (0 if abs(y - 19) > 6 else 1), y, 'W') if q.a[y, 25] in '.K' else None
    return q


def shield(step):
    g = Grid()
    boots(g, 12, 29, step)
    coat(g, 11, 16, 9, 13)
    head(g, 13, 10, 'm')
    g.rim()
    s = Grid(); s.poly([(16, 14), (31, 14), (31, 24), (23.5, 33), (16, 24)], 'T')
    s.poly([(18, 16), (29, 16), (29, 23.5), (23.5, 30), (18, 23.5)], 'l').poly([(23.5, 17), (28, 21.5), (23.5, 26), (19, 21.5)], 't').rect(23, 21, 1, 1, 'Y').rect(22, 20, 3, 3, 'Y')
    g.put(s.rim())
    return g


HORSE = '''
......................KK....
.....................HHHH...
....................KHHHHH..
...................KKHKHHHH.
..................KKHHHHHHHH
.................KKHHHHH.HHH
................KKHHHHH.....
...HHHHHHHHHHHHHKHHHHHH.....
KKHHHHHHHHHHHHHHHHHHHHH.....
K.HHHHHHHHHHHHHHHHHHHH......
K.HHHHHHHHHHHHHHHHHHHH......
K.HHHHHHHHHHHHHHHHHHH.......
K..HHHHHHHHHHHHHHHHH........
'''


def legs(g, y, step, c):
    for x, d in zip((5, 9, 19, 22), ((0, 0, 0, 0), (-2, 2, -1, 3))[step]): g.line(x, y, x + d, y + 5, c, 2).rect(x + d, y + 6, 2, 1, 'K')


def rider(step):
    g = Grid()
    g.art(3, 14, HORSE.replace('H', 'c'))
    legs(g, 26, step, 'c')
    g.rect(10, 20, 9, 6, 'T').rect(10, 25, 9, 1, 'l').rect(12, 22, 5, 1, 'l')
    g.rim()
    p = Grid()
    coat(p, 11, 12, 7, 9, 1)
    head(p, 12, 6)
    p.rect(17, 14, 6, 2, 'T').rect(22, 14, 2, 2, 'F').rect(15, 20, 3, 6, 't').rect(15, 25, 4, 2, 'K')
    p.rim()
    s = Grid(); s.line(17, 20, 33, 4, 'n', 1).rect(32, 2, 3, 3, 'm'); s.rim()
    g.put(s).put(p)
    return g


def elephant(step):
    g = Grid()
    g.oval(15, 18, 13, 9, 'M').rect(3, 18, 22, 8, 'M').oval(26, 14, 7, 7, 'M')
    for x, d in zip((4, 10, 17, 22), ((0, 0, 0, 0), (-1, 1, -1, 1))[step]): g.rect(x + d, 25, 4, 7, 'M').rect(x + d, 31, 4, 1, 'W')
    g.line(31, 16, 33, 22, 'M', 2).line(32, 22, 32, 28, 'M', 2).line(30, 29, 33, 29, 'M', 1)
    g.rect(29, 18, 2, 4, 'W').px(31, 21, 'W')
    g.rim()
    g.oval(22.5, 14, 4, 5, 'm').px(28, 12, 'K').px(28, 11, 'W')
    g.rect(7, 9, 12, 12, 'T').rect(7, 19, 12, 1, 'l').rect(7, 20, 12, 1, 't').poly([(13, 11), (17, 15), (13, 19), (9, 15)], 'l').rect(12, 14, 2, 2, 't')
    h = Grid(); h.rect(8, 1, 10, 2, 'T').rect(10, 0, 6, 1, 'T').rect(8, 3, 1, 6, 'N').rect(17, 3, 1, 6, 'N').rect(10, 4, 5, 5, 'F').px(12, 6, 'K').px(14, 6, 'K')
    g.put(h.rim())
    return g


for n, f in (('walker', walker), ('rider', rider), ('archer', archer), ('shield', shield), ('elephant', elephant)):
    for s in (0, 1): add('%s%d' % (n, s), f(s).rim('W'))

g = Grid()
g.poly([(2, 24), (34, 24), (29, 33), (7, 33)], 'N').rect(2, 24, 32, 2, 'Y').rect(8, 28, 20, 1, 'n').rect(9, 30, 18, 1, 'n')
g.poly([(2, 24), (6, 24), (1, 18)], 'N').poly([(30, 24), (34, 24), (35, 18)], 'N')
add('hull', g.rim())

# The friend who waits by the way.
g = Grid()
g.steps(18, 6, 30, 14, 'c', 2).rect(4, 29, 28, 2, 'c')
for y in range(12, 30, 5): g.rect(18 - (y - 6) // 2, y, (y - 6) // 2 * 2, 1, 'R')
g.poly([(18, 17), (24, 31), (12, 31)], 'K').rim()
h = Grid(); head(h, 15, 21, 'W'); h.rect(14, 27, 9, 5, 'W'); g.put(h.rim())
add('friend', g)

# ---- What people make --------------------------------------------------------------------------------------------------------------------

def fence(g, y=31, c='n'):
    g.rect(1, y, 34, 1, c)
    for x in range(2, 35, 4): g.rect(x, y - 2, 1, 4, c)


g = ALL['fruit'].copy(); f = Grid(); fence(f); g.put(f)
b = Grid(); b.poly([(24, 25), (34, 25), (32, 32), (26, 32)], 'Y').rect(26, 23, 2, 2, 'R').rect(29, 22, 3, 3, 'R').rect(24, 25, 10, 1, 'O'); g.put(b.rim())
add('orchard', g)

g = Grid(); f = Grid(); fence(f, 4); g.put(f)
g.put(ram().rim(), 0, 5).put(ram('W', 'Y', 'K', 'c').rim().flip(), 12, 14); f = Grid(); fence(f, 33); g.put(f)
add('pasture', g)

g = Grid()
cypress(g, 30, 3, 26, 3); g.rim()
h = Grid(); h.steps(14, 8, 20, 13, 'N', 2).rect(4, 20, 21, 11, 'c').rect(11, 23, 6, 8, 'K').rect(4, 25, 21, 1, 'n'); g.put(h.rim())
a = Grid(26, 24).art(9, 0, 'N.N...N.N\n.NN...NN.\n..NNNNN..\n...NWN...'); g.put(a, 0, 13)
add('lodge', g)

g = Grid()
g.rect(17, 4, 1, 20, 'N').poly([(18.5, 5), (31, 21), (18.5, 21)], 'W').rect(19, 13, 6, 1, 'T').rect(19, 17, 9, 1, 'T').poly([(16, 8), (16, 21), (7, 21)], 'c')
g.poly([(3, 23), (33, 23), (28, 31), (8, 31)], 'O').rect(3, 23, 30, 2, 'Y')
add('nets', g.rim())

g = Grid()
for y in range(1, 35, 7):
    g.rect(1, y, 34, 5, 'Y').rect(1, y + 5, 34, 2, 'N')
    for x in range(1, 35, 4): g.px(x + 1, y, 'y').px(x, y + 1, 'y').px(x + 2, y + 1, 'y').rect(x + 1, y + 2, 1, 3, 'O')
add('field', g)

g = Grid()
for y in range(1, 35, 7):
    g.rect(1, y + 4, 34, 2, 'N')
    for x in range(1, 34, 5): g.rect(x + 1, y + 1, 2, 3, 'D').rect(x, y, 4, 2, 'G').px(x + 1, y - 1, 'G')
add('plot', g)

g = Grid()
p = Grid(); peak(p, 18, 3, 33, 16, 'M', 'W', 'K'); g.put(p.rim())
g.rect(9, 20, 18, 4, 'm').rect(6, 24, 24, 4, 'c').rect(4, 28, 28, 5, 'm')
for x in range(6, 30, 6): g.rect(x, 29, 3, 3, 'Y')
g.rect(15, 21, 6, 12, 'K').rect(14, 20, 8, 1, 'N').rect(14, 20, 1, 13, 'N').rect(21, 20, 1, 13, 'N')
add('quarry', g)

g = Grid()
h = Grid(); h.poly([(12, 14), (24, 14), (28, 34), (8, 34)], 'W').rect(11, 18, 14, 1, 'R').rect(10, 24, 16, 1, 'R').rect(16, 27, 4, 7, 'K').steps(18, 7, 14, 8, 'R', 1); g.put(h.rim())
s = Grid()
for a, b in (((18, 13), (4, 3)), ((18, 13), (32, 3)), ((18, 13), (4, 24)), ((18, 13), (32, 24))):
    s.line(a[0], a[1], b[0], b[1], 'N', 2)
s.poly([(4, 2), (9, 2), (17, 10), (14, 12)], 'c').poly([(33, 3), (33, 8), (22, 13), (20, 10)], 'c').poly([(4, 24), (4, 19), (15, 12), (17, 15)], 'c').poly([(32, 25), (27, 25), (19, 16), (22, 14)], 'c').rect(17, 12, 3, 3, 'Y')
g.put(s.rim())
add('mill', g)

g = Grid()
for x, c in ((2, 'R'), (19, 'B')):
    h = Grid(); h.rect(x + 1, 17, 13, 14, 'c').rect(x + 1, 24, 13, 2, 'N')
    for i in range(15): h.rect(x + i, 9, 1, 7 + (1 if i // 3 % 2 == 0 else 0), c if i // 3 % 2 == 0 else 'W')
    h.rect(x + 2, 6, 11, 3, c)
    for i, k in enumerate('YOPG'): h.rect(x + 2 + i * 3, 21, 2, 3, k)
    g.put(h.rim())
add('bazaar', g)

g = Grid()
g.rect(2, 2, 32, 32, 'W').rect(4, 4, 28, 28, 'D')
g.rect(16, 4, 4, 28, 'S').rect(4, 16, 28, 4, 'S').poly([(18, 11), (25, 18), (18, 25), (11, 18)], 'W').poly([(18, 13.4), (22.6, 18), (18, 22.6), (13.4, 18)], 'b').rect(17, 17, 2, 2, 'W')
for x in (9, 26):
    for y in (9, 26):
        g.rect(x - 2, y, 5, 1, 'P').rect(x, y - 2, 1, 5, 'P').px(x, y, 'Y').px(x - 1, y - 1, 'R').px(x + 1, y - 1, 'R').px(x - 1, y + 1, 'R').px(x + 1, y + 1, 'R')
add('garden', g.rim())

# ---- Towns ---------------------------------------------------------------------------------------------------------------------------------

def house(g, x, y, w, h, roof='T', wall='W'):
    p = Grid()
    p.rect(x, y, w, h, wall).rect(x - 1, y - 1, w + 2, 1, 't')
    for i in range(min(4, w // 2)): p.rect(x + i, y - 2 - i, w - 2 * i, 1, roof)
    p.rect(x + w // 2 - 1, y + h - 4, 2, 4, 'K')
    if w >= 9: p.rect(x + 1, y + 2, 2, 2, 'b').rect(x + w - 3, y + 2, 2, 2, 'b')
    g.put(p.rim())


def dome(g, x, y, w, h, top='T'):
    p = Grid()
    p.rect(x, y, w, h, 'W')
    m = x + w / 2
    for i in range(w // 2 + 1):
        k = int(((w / 2 + .5) ** 2 - i * i) ** .5)
        p.rect(int(m - k), y - 1 - i, 2 * k + (w % 2), 1, top)
    p.rect(int(m) - 1, y - w // 2 - 1, 1 + w % 2, 1, 'l').rect(int(m), y - w // 2 - 5, 1, 3, 'Y')
    p.rect(int(m) - 1, y + h - 5, 3, 5, 'K').rect(x, y, w, 1, 'l')
    g.put(p.rim())


def tower(g, x, y, h):
    p = Grid()
    p.rect(x, y, 5, h, 'W').rect(x - 1, y - 1, 7, 2, 'T').steps(x + 2, y - 7, y - 1, 3, 'T', 2).rect(x + 2, y - 8, 1, 1, 'Y').rect(x + 2, y + 4, 1, 3, 'K').rect(x + 2, y + 10, 1, 3, 'K').rect(x, y + 8, 5, 1, 'l')
    g.put(p.rim())


def town(n):
    g = Grid()
    if n == 1: house(g, 12, 18, 13, 11)
    if n == 2: house(g, 4, 14, 11, 10); house(g, 18, 18, 13, 12)
    if n == 3: house(g, 3, 11, 10, 9); house(g, 22, 11, 10, 9); dome(g, 11, 20, 13, 11)
    if n == 4: tower(g, 3, 11, 18); house(g, 23, 12, 10, 9); dome(g, 11, 17, 13, 12); house(g, 24, 24, 9, 8)
    if n == 5: tower(g, 2, 9, 20); tower(g, 29, 9, 20); dome(g, 9, 15, 17, 16); house(g, 2, 25, 9, 8); house(g, 24, 25, 9, 8)
    if n == 6: tower(g, 1, 9, 22); tower(g, 30, 9, 22); tower(g, 7, 11, 18); tower(g, 24, 11, 18); dome(g, 10, 17, 15, 9); dome(g, 13, 25, 9, 8, 'l'); house(g, 2, 26, 9, 8); house(g, 24, 26, 9, 8)
    return g


for n in range(1, 7): add('town%d' % n, town(n))

g = Grid()
for x in range(0, 36, 4): g.rect(x, 29, 3, 2, 'm')
g.rect(0, 31, 36, 4, 'm')
for x in range(1, 36, 6): g.rect(x, 32, 1, 1, 'N').px(x + 3, 34, 'N')
g.rect(15, 30, 6, 5, 'K').rect(14, 28, 8, 2, 'M')
add('wall', g.rim())

# ---- Wonders --------------------------------------------------------------------------------------------------------------------------------

def inn():
    g = Grid(); g.rect(2, 13, 32, 19, 'c').rect(2, 11, 32, 2, 'O')
    for x in range(2, 34, 4): g.rect(x, 9, 2, 2, 'O')
    for x in (5, 25): g.rect(x, 17, 6, 6, 'K').rect(x + 1, 16, 4, 1, 'K').rect(x + 1, 18, 4, 5, 'Y').rect(x, 26, 6, 6, 'K').rect(x + 1, 25, 4, 1, 'K')
    g.rect(13, 5, 10, 27, 'W').rect(12, 3, 12, 2, 'R').rect(15, 14, 6, 18, 'K').rect(16, 12, 4, 2, 'K').rect(17, 7, 2, 3, 'Y').rect(16, 24, 4, 8, 'R').rect(2, 24, 11, 1, 'O').rect(23, 24, 11, 1, 'O')
    return g.rim()


def startower():
    g = Grid(); g.poly([(13, 10), (23, 10), (26, 33), (10, 33)], 'W').rect(10, 8, 16, 3, 'B').steps(18, 0, 8, 7, 'B', 2)
    for y in (15, 22, 29): g.rect(12 - (y - 15) // 7, y, 12 + (y - 15) // 7 * 2, 1, 'B').px(18, y - 3, 'Y').px(17, y - 3, 'Y').px(18, y - 4, 'Y').px(18, y - 2, 'Y').px(19, y - 3, 'Y')
    for x, y in ((4, 5), (31, 4), (5, 17), (30, 15)): g.px(x, y, 'Y').px(x - 1, y, 'Y').px(x + 1, y, 'Y').px(x, y - 1, 'Y').px(x, y + 1, 'Y')
    return g.rim()


def gate():
    g = Grid(); g.rect(1, 14, 34, 19, 'b').rect(5, 6, 8, 27, 'b').rect(23, 6, 8, 27, 'b')
    for x in (5, 9, 23, 27): g.rect(x, 4, 3, 2, 'b')
    for x in range(1, 34, 4):
        if not 4 < x < 13 and not 22 < x < 31: g.rect(x, 12, 2, 2, 'b')
    g.rect(13, 17, 10, 16, 'Y').rect(14, 18, 8, 15, 'K').rect(15, 15, 6, 2, 'Y').rect(1, 27, 12, 1, 'Y').rect(23, 27, 12, 1, 'Y')
    for x in (6, 24): g.art(x, 9, 'YY...Y\nYYYYYY\n.YYYY.\n.Y..Y.')
    for x in (6, 24): g.rect(x, 19, 6, 4, 'W').rect(x + 2, 20, 2, 2, 'R')
    return g.rim()


def falls():
    g = Grid()
    for i, (y, k) in enumerate(((4, 6), (12, 11), (20, 16))):
        g.rect(18 - k, y + 3, 2 * k, 6, 'c').rect(18 - k, y + 2, 2 * k, 2, 'D')
        for x in range(18 - k, 18 + k, 4): g.rect(x + 1, y, 2, 2, 'G').px(x + 1, y - 1, 'P' if (x + i) % 8 < 4 else 'R')
    g.rect(2, 29, 32, 4, 'b').rect(16, 5, 4, 26, 'S').rect(17, 5, 1, 24, 'W')
    for x in range(4, 32, 6): g.rect(x, 30, 3, 1, 'S')
    return g.rim()


def stable():
    g = Grid(); g.rect(2, 16, 32, 17, 'c').steps(18, 6, 16, 18, 'A', 2).rect(1, 15, 34, 2, 'Y')
    for x in (4, 15, 26): g.rect(x, 20, 7, 13, 'K').rect(x + 1, 19, 5, 1, 'K')
    for x in (5, 16, 27): g.art(x, 21, '.C..\nCCC.\nCKCC\nCCCC\nCC..\nCC..').rect(x - 1, 28, 7, 1, 'N').rect(x - 1, 31, 7, 1, 'N')
    g.rect(17, 2, 1, 4, 'N').rect(18, 2, 5, 3, 'R')
    return g.rim()


def library():
    g = Grid(); g.rect(3, 29, 30, 4, 'm').rect(5, 14, 26, 15, 'W').steps(18, 4, 13, 16, 'O', 2).rect(3, 12, 30, 2, 'Y')
    for x in (6, 12, 21, 27): g.rect(x, 14, 3, 15, 'm').rect(x, 14, 1, 15, 'W')
    g.rect(16, 18, 4, 11, 'K').rect(14, 7, 8, 4, 'W').rect(18, 7, 1, 4, 'K').rect(3, 31, 30, 1, 'M')
    return g.rim()


def loom():
    g = Grid(); g.rect(3, 3, 3, 31, 'N').rect(30, 3, 3, 31, 'N').rect(1, 4, 34, 3, 'n').rect(1, 29, 34, 3, 'n')
    for x in range(7, 30, 2): g.rect(x, 7, 1, 11, 'W')
    g.rect(7, 18, 23, 11, 'R').rect(9, 20, 19, 7, 'B')
    for x in (12, 18, 24): g.poly([(x + .5, 20), (x + 4, 23.5), (x + .5, 27), (x - 3, 23.5)], 'Y').px(x, 23, 'R')
    return g.rim()


for i, f in enumerate((inn, startower, gate, falls, stable, library, loom)): add('wonder%d' % i, f())
HERE = __file__
exec(open(__file__.replace('motifs.py', 'signs.py')).read())

# ---- Packing ------------------------------------------------------------------------------------------------------------------------------------

if __name__ == '__main__':
    W, x, y, tall, place = 512, 0, 0, 0, {}
    for n, g in sorted(ALL.items(), key=lambda p: -p[1].h):
        if x + g.w > W: x, y, tall = 0, y + tall, 0
        place[n] = (x, y, g.w, g.h)
        x, tall = x + g.w, max(tall, g.h)
    out = np.zeros((y + tall, W, 4), np.uint8)
    for n, (x, y, w, h) in place.items(): out[y:y + h, x:x + w] = ALL[n].rgba()
    Image.fromarray(out).save(sys.argv[1] + '/motifs.png')
    open(sys.argv[1] + '/motifs.txt', 'w').write('\n'.join('%s %d %d %d %d' % ((n,) + p) for n, p in sorted(place.items())) + '\n')
    if len(sys.argv) > 2:
        pick = [n for n in ALL if len(sys.argv) < 4 or any(n.startswith(p) for p in sys.argv[3].split(','))]
        sheet(pick, [ALL[n] for n in pick], sys.argv[2], 6 if len(sys.argv) < 5 else int(sys.argv[4]), 9)
