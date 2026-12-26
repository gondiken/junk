"""Petals, leaves, pots and the fox: parts.py <assets folder> writes parts.png and parts.txt (name x y w h; the middle of each is its pivot)."""
import sys
import numpy as np
import skia
from motifs import col, svg

S = 1024
surf = skia.Surface(S, S)
c = surf.getCanvas()
names, cur = [], [4, 4, 0]


def put(name, w, h, draw):
    if cur[0] + w + 4 > S:
        cur[0], cur[1], cur[2] = 4, cur[1] + cur[2] + 6, 0
    x, y = cur[0], cur[1]
    names.append((name, x, y, w, h))
    c.save()
    c.clipRect(skia.Rect.MakeXYWH(x, y, w, h))
    c.translate(x + w / 2, y + h / 2)
    draw()
    c.restore()
    cur[0] += w + 6
    cur[2] = max(cur[2], h)


def fill(d, h):
    c.drawPath(svg(d), skia.Paint(Color=col(h), AntiAlias=True))


def line(d, h, w):
    p = skia.Paint(Color=col(h), AntiAlias=True, Style=skia.Paint.kStroke_Style, StrokeWidth=w)
    p.setStrokeCap(skia.Paint.kRound_Cap)
    p.setStrokeJoin(skia.Paint.kRound_Join)
    c.drawPath(svg(d), p)


def dot(x, y, r, h, ry=None):
    c.drawOval(skia.Rect.MakeLTRB(x - r, y - (ry or r), x + r, y + (ry or r)), skia.Paint(Color=col(h), AntiAlias=True))


W, M, D, DD = '#ffffff', '#d8d8d8', '#a8a8a8', '#707070'


# Petals point up; their foot is at the bottom of the box.
def round_():
    fill('M 0 60 C -52 30 -50 -56 0 -58 C 50 -56 52 30 0 60 Z', W)
    fill('M 0 60 C -26 30 -20 -14 0 -20 C 20 -14 26 30 0 60 Z', M)
    line('M 0 50 L 0 6', D, 6)


def pointed():
    fill('M 0 60 C -44 20 -34 -20 0 -62 C 34 -20 44 20 0 60 Z', W)
    fill('M 0 60 C 40 20 34 -18 0 -62 C 8 -20 8 20 0 60 Z', M)
    line('M 0 54 L 0 -6', D, 5)


def heart():
    fill('M 0 60 C -30 34 -60 -10 -46 -40 C -34 -62 -8 -60 0 -36 C 8 -60 34 -62 46 -40 C 60 -10 30 34 0 60 Z', W)
    fill('M 0 60 C -16 30 -22 0 -12 -12 C -4 -18 4 -18 12 -12 C 22 0 16 30 0 60 Z', D)


def thin():
    fill('M 0 60 C -20 20 -22 -36 0 -60 C 22 -36 20 20 0 60 Z', W)
    line('M 0 56 L 0 -30', M, 7)


def fringe():
    fill('M 0 60 C -40 34 -48 -14 -44 -40 L -28 -28 L -22 -54 L -8 -36 L 0 -62 L 8 -36 L 22 -54 L 28 -28 L 44 -40 C 48 -14 40 34 0 60 Z', W)
    fill('M 0 60 C -20 34 -18 4 0 -6 C 18 4 20 34 0 60 Z', M)


def scoop():
    fill('M 0 60 C -54 48 -58 -10 -34 -52 C -20 -30 -8 -34 0 -60 C 8 -34 20 -30 34 -52 C 58 -10 54 48 0 60 Z', W)
    fill('M 0 60 C 54 48 58 -10 34 -52 C 30 -10 26 34 0 60 Z', M)


for n, f in (('petal0', round_), ('petal1', pointed), ('petal2', heart), ('petal3', thin), ('petal4', fringe), ('petal5', scoop)):
    put(n, 124, 128, f)


# Leaves lie to the right, their foot at the left.
def leaf0():
    fill('M -62 0 C -30 -44 24 -40 62 -8 C 26 20 -28 26 -62 0 Z', W)
    fill('M -62 0 C -28 26 26 20 62 -8 C 20 -4 -20 -2 -62 0 Z', M)
    line('M -56 0 Q 0 -4 48 -8', D, 5)


def leaf1():
    fill('M -62 0 L -40 -24 L -30 -20 L -14 -36 L -4 -28 L 18 -38 L 26 -26 L 62 -8 L 28 4 L 18 18 L 0 12 L -16 24 L -30 12 Z', W)
    line('M -56 0 Q 0 -4 48 -8', D, 5)


def leaf2():
    fill('M -62 0 C -50 -36 40 -56 60 -10 C 58 34 -40 34 -62 0 Z', W)
    line('M -56 0 Q 0 -4 40 -8', D, 5)
    line('M -20 -2 Q -8 -20 6 -24', M, 5)
    line('M -14 0 Q 0 14 14 14', M, 5)


for n, f in (('leaf0', leaf0), ('leaf1', leaf1), ('leaf2', leaf2)):
    put(n, 128, 80, f)


def disc():
    dot(0, 0, 44, W)
    dot(0, 0, 30, M)
    for k in range(12):
        a = k * np.pi / 6
        dot(36 * np.cos(a), 36 * np.sin(a), 4.5, D)
    for k in range(6):
        a = k * np.pi / 3
        dot(17 * np.cos(a), 17 * np.sin(a), 5, D)
    dot(0, 0, 5, D)


put('disc', 96, 96, disc)


def bud():
    fill('M 0 44 C -34 34 -34 -10 0 -46 C 34 -10 34 34 0 44 Z', W)
    fill('M 0 44 C 34 34 34 -10 0 -46 C 10 -10 10 30 0 44 Z', M)


def husk():
    fill('M -26 6 C -30 34 -14 46 0 46 C 14 46 30 34 26 6 L 14 20 L 0 -2 L -14 20 Z', W)


put('bud', 80, 96, bud)
put('husk', 80, 96, husk)
put('solid', 24, 24, lambda: c.drawRect(skia.Rect.MakeLTRB(-20, -20, 20, 20), skia.Paint(Color=col(W))))

# The pot: 24 cells wide and 14 high at 10 points a cell; the rim's middle is at the box's middle, 40 above it.
B, B2, B3 = '#b4552c', '#d37a44', '#7e3519'


def pot():
    fill('M -104 -46 L 104 -46 L 78 52 Q 74 58 66 58 L -66 58 Q -74 58 -78 52 Z', B)
    fill('M 40 -46 L 104 -46 L 78 52 Q 74 58 66 58 L 30 58 Z', B3)
    fill('M -104 -46 L -70 -46 L -54 58 L -66 58 Q -74 58 -78 52 Z', B2)
    fill('M -112 -60 L 112 -60 L 108 -34 L -108 -34 Z', B2)
    fill('M 40 -60 L 112 -60 L 108 -34 L 36 -34 Z', B)


def glaze():
    fill('M -96 -20 L 96 -20 L 84 26 L -84 26 Z', W)
    fill('M 38 -20 L 96 -20 L 84 26 L 32 26 Z', D)
    for k in range(6):
        x = -70 + k * 28
        fill('M %f 3 L %f -11 L %f 3 L %f 17 Z' % (x - 9, x, x + 9, x), B if k < 4 else B3)


put('pot', 240, 140, pot)
put('glaze', 240, 140, glaze)

O, O2, CR, K, P = '#d8702c', '#b4541e', '#f6e2bc', '#3a2028', '#f0a070'


def body():
    fill('M -118 62 C -128 -8 -70 -58 6 -58 C 84 -58 124 -14 118 34 C 116 56 100 62 84 62 Z', O)
    fill('M -118 62 C -124 24 -108 -10 -84 -32 C -70 20 -20 48 60 62 Z', O2)
    line('M 40 -36 Q 78 -24 88 8', O2, 5)
    line('M 20 -44 Q 34 -42 44 -34', O2, 5)


def tail():
    fill('M 108 40 C 124 74 60 78 10 74 C -50 72 -92 66 -104 44 C -70 24 -10 40 40 34 C 70 30 100 22 108 40 Z', O)
    fill('M -104 44 C -92 66 -58 72 -26 72 C -38 62 -36 48 -26 38 C -56 32 -88 34 -104 44 Z', CR)
    line('M 0 56 Q 50 60 88 48', O2, 5)


def head():
    """Asleep, chin on its tail."""
    fill('M -30 -34 L -52 -92 Q -16 -84 2 -52 Z', O)
    fill('M 22 -46 L 52 -96 Q 74 -62 58 -24 Z', O)
    fill('M -26 -44 L -42 -80 Q -18 -72 -8 -54 Z', K)
    fill('M 34 -48 L 52 -82 Q 62 -60 52 -36 Z', K)
    fill('M -74 34 C -64 -22 -36 -58 12 -58 C 58 -56 72 -16 62 18 C 52 48 10 54 -30 48 Q -62 48 -74 34 Z', O)
    fill('M -74 34 C -60 6 -30 8 -6 22 C 18 8 44 6 63 14 C 52 48 10 54 -30 48 Q -62 48 -74 34 Z', CR)
    line('M -46 2 Q -34 14 -20 6', K, 6)
    line('M 14 2 Q 28 12 42 0', K, 6)
    dot(-66, 30, 10, K, 8)
    line('M -58 40 Q -46 46 -34 40', K, 4)


def awake():
    """Sitting up, not amused."""
    fill('M -52 116 Q -64 40 -30 10 L 40 10 Q 78 44 72 116 Z', O)
    fill('M 60 116 C 118 112 128 60 104 26 C 104 62 84 72 58 80 Z', O)
    fill('M 104 26 C 122 52 120 76 108 88 C 102 74 98 64 100 50 Z', CR)
    fill('M -30 116 Q -34 60 0 30 Q 34 60 30 116 Z', CR)
    fill('M -58 -34 L -70 -112 L -22 -76 L 24 -76 L 70 -112 L 60 -34 Q 36 12 0 26 Q -36 12 -58 -34 Z', O)
    fill('M -52 -50 L -60 -94 L -34 -72 Z', K)
    fill('M 52 -50 L 60 -94 L 34 -72 Z', K)
    fill('M -56 -28 Q -24 -24 0 6 Q 24 -24 56 -28 Q 34 14 0 26 Q -34 14 -56 -28 Z', CR)
    line('M -42 -50 L -14 -38', K, 8)
    line('M 42 -50 L 14 -38', K, 8)
    dot(-26, -33, 8, K)
    dot(26, -33, 8, K)
    dot(-28, -36, 2.6, W)
    dot(24, -36, 2.6, W)
    dot(0, 12, 9, K, 7)


put('foxbody', 256, 160, body)
put('foxtail', 256, 160, tail)
put('foxhead', 170, 200, head)
put('foxup', 256, 240, awake)


def drop():
    fill('M 0 -50 C 14 -20 34 0 34 20 C 34 40 18 50 0 50 C -18 50 -34 40 -34 20 C -34 0 -14 -20 0 -50 Z', W)
    fill('M -18 14 C -20 28 -10 38 2 40 C -8 32 -10 22 -10 10 Z', '#ffffff')


put('drop', 80, 110, drop)
im = surf.makeImageSnapshot().toarray(colorType=skia.kRGBA_8888_ColorType)
out = sys.argv[1]
from PIL import Image
# Colours run on under the clear parts, so that no dark rim shows.
im = np.ascontiguousarray(im)
from scipy import ndimage
a = im[:, :, 3] > 200
idx = ndimage.distance_transform_edt(~a, return_distances=False, return_indices=True)
rgb = im[:, :, :3][idx[0], idx[1]]
im = np.dstack([rgb, im[:, :, 3]])
Image.fromarray(im).crop((0, 0, S, S)).save(out + '/parts.png', optimize=True)
open(out + '/parts.txt', 'w').write('\n'.join('%s %d %d %d %d' % n for n in names) + '\n')
b = Image.new('RGB', (S, S), (90, 130, 120))
b.paste(Image.fromarray(im), (0, 0), Image.fromarray(im))
b.save('/tmp/parts.png')
print(cur)
