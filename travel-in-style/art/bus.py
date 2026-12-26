"""The bus, cut open towards us. Units are screen points at a width of 1080; the picture is 1080 by 1020, road at 1010."""
import math
import os
from paint import *

HERE = os.path.dirname(os.path.abspath(__file__))
TITLE = skia.Typeface.MakeFromFile(HERE + '/fonts/lilita-one-latin-400-normal.ttf')
RED, CREAM, WOOD = '#cf3a2b', '#f3e3c3', '#a9693a'
W, H = 1080, 1020
UP, LOW = (76, 462), (524, 872)     # ceiling and floor of the two decks
SEATU, SEATL = (182, 402, 622, 842), (318, 506, 694)


def words(t, x, y, size, face=TITLE, mid=True):
    f = skia.Font(face, size)
    p, w = skia.Path(), f.measureText(t)
    a = x - (w / 2 if mid else 0)
    for g, q in zip(f.textToGlyphs(t), f.getPos(f.textToGlyphs(t))):
        o = f.getPath(g)
        if o: p.addPath(o, a + q.x(), y)
    return p


def window(s, x0, y0, x1, y1, r=16):
    s.fill(box(x0 - 11, y0 - 11, x1 + 11, y1 + 11, r + 8), dark(CREAM, .22), rough=.7)
    s.fill(box(x0 - 7, y0 - 9, x1 + 9, y1 + 7, r + 6), light(CREAM, .3), rough=.7)
    s.erase(box(x0, y0, x1, y1, r))
    s.fill(poly((x0 + 24, y1), (x0 + 58, y1), (x0 + 96, y0), (x0 + 62, y0)), '#ffffff', a=.13, ang=-60, inside=box(x0, y0, x1, y1, r))


def bench(s, x, floor):
    """A seat from the side, for somebody at x who looks ahead: a high back, a deep cushion."""
    g, y = '#3f7f7a', floor - 96
    s.fill(box(x - 32, y + 22, x + 4, floor, 4), '#5b4038', ang=88, rough=.6); s.fill(box(x - 48, floor - 9, x + 22, floor, 4), '#5b4038', rough=.6)
    b = poly((x - 70, floor - 226), (x - 44, floor - 226), (x - 36, y + 26), (x - 62, y + 26))
    s.fill(b, dark(g, .16), ang=86); s.dry(poly((x - 56, floor - 220), (x - 44, floor - 220), (x - 36, y + 10), (x - 48, y + 10)), light(g, .3), ang=86, much=.55, soft=6, inside=b)
    s.fill(box(x - 74, floor - 234, x - 40, floor - 218, 7), WOOD, ang=2, rough=.6)
    c = box(x - 56, y - 6, x + 38, y + 28, 11)
    s.fill(c, g, ang=3); s.dry(box(x - 40, y - 8, x + 34, y + 6), light(g, .35), ang=3, much=.6, soft=6, inside=c); s.dry(box(x - 54, y + 16, x + 38, y + 32), dark(g, .6), ang=3, much=.7, soft=5, inside=c)


def back():
    s = Sheet(W, H)
    shell = box(40, 24, 1040, 884, 60)
    s.fill(shell, CREAM, ang=88, vary=.035)
    s.dry(box(60, 40, 1010, 130, 30), dark(CREAM, .35), ang=2, much=.5, soft=20, inside=shell)
    s.dry(box(60, 516, 1040, 580), dark(CREAM, .4), ang=2, much=.58, soft=16, inside=shell)
    s.fill(box(40, 350, 1040, 470), '#d8b98a', ang=2, inside=shell); s.fill(box(40, 762, 1040, 884), '#d8b98a', ang=2, inside=shell)
    for y0, y1 in ((352, 462), (764, 872)):
        for x in range(70, 1040, 46): s.line([(x, y0), (x, y1)], 2.4, '#b38a5a', a=.7)
    for x in (100, 324, 548, 772): window(s, x, 126, x + 164, 318)
    s.fill(box(950, 114, 1026, 330, 20), light(CREAM, .3)); s.erase(box(960, 126, 1014, 318, 12))
    for x in (242, 430, 618): window(s, x, 574, x + 152, 736)
    s.fill(box(836, 560, 1030, 748, 18), light(CREAM, .3)); s.erase(box(848, 572, 1016, 734, 12))
    for y in (100, 548): s.line([(80, y), (1000, y)], 5, '#c69a3a', soft=False)
    for x in (292, 516, 740): s.fill(oval(x, 114, 13, 9), '#ffe9a8', rough=.5); s.fill(box(x - 14, 98, x + 14, 109, 4), '#c69a3a', rough=.4)
    for x in (412, 600): s.fill(oval(x, 562, 12, 8), '#ffe9a8', rough=.5); s.fill(box(x - 13, 547, x + 13, 557, 4), '#c69a3a', rough=.4)
    for i in range(8): s.fill(box(58 + i * 17, 826 - i * 42, 58 + i * 17 + 44, 838 - i * 42, 3), WOOD, ang=2, rough=.6)
    for x in SEATU: bench(s, x, UP[1])
    for x in SEATL: bench(s, x, LOW[1])
    # The conductor's folding seat
    s.fill(box(84, 764, 190, 782, 7), WOOD, ang=2); s.line([(100, 782), (100, 872)], 8, '#5b4038', soft=False); s.line([(174, 782), (174, 872)], 8, '#5b4038', soft=False)
    s.fill(box(40, 456, 1040, 474), WOOD, ang=1); s.fill(box(40, 868, 1040, 888), WOOD, ang=1)
    s.dry(box(40, 470, 1040, 496), dark(CREAM, .7), ang=1, much=.6, soft=7)
    # The driver's place
    s.fill(box(850, 720, 966, 876, 14), dark('#3f7f7a', .2), ang=88); s.fill(box(842, 664, 866, 800, 10), '#3f7f7a', ang=88)
    s.fill(box(798, 560, 808, 870), WOOD, ang=88)
    return s


def wheel():
    s = Sheet(160, 160)
    s.fill(oval(80, 80, 72, 72), '#2b2733', rough=1.2); s.dry(oval(66, 60, 60, 60), '#6a6478', ang=40, much=.42, soft=14, inside=oval(80, 80, 72, 72))
    s.fill(oval(80, 80, 45, 45), '#f0dcb4'); s.fill(oval(80, 80, 36, 36), RED, ang=30); s.fill(oval(80, 80, 13, 13), '#f0dcb4', rough=.6)
    for i in range(6): a = i * math.pi / 3; s.fill(oval(80 + 24 * math.cos(a), 80 + 24 * math.sin(a), 4.5, 4.5), '#7a231c', rough=.3)
    return s


def front():
    """What is in front of the riders: roof edge, the band between the decks, the skirt, the nose, poles."""
    s = Sheet(W, H)
    # A frame round the whole bus with the two decks cut out of it
    whole = join(box(28, 8, 1046, 700, 74), box(28, 300, 1054, 940, 30))
    frame = cut(cut(whole, box(58, 44, 1018, 464, 46)), box(58, 520, 1026, 878, 22))
    frame = cut(frame, box(0, 520, 62, 872))
    s.fill(frame, RED, ang=1, rough=1.1)
    s.dry(box(110, 10, 760, 30, 8), light(RED, .5), ang=1, much=.6, soft=7, inside=frame)
    s.dry(box(40, 462, 1040, 480), light(RED, .5), ang=1, much=.5, soft=6, inside=frame); s.dry(box(40, 506, 1046, 526), dark(RED, .6), ang=1, much=.62, soft=6, inside=frame)
    s.dry(box(40, 878, 1050, 894), light(RED, .5), ang=1, much=.5, soft=6, inside=frame); s.dry(box(40, 920, 1060, 950), dark(RED, .6), ang=1, much=.65, soft=7, inside=frame)
    s.dry(box(1022, 100, 1056, 880), dark(RED, .5), ang=88, much=.5, soft=7, inside=frame)
    s.fill(box(296, 467, 784, 517, 11), '#2b2236', rough=.8); s.fill(words('7   TO THE SEA', 540, 508, 42), '#ffe9b8', ang=2, rough=.35)
    for x0, x1 in ((62, 282), (798, 1030)): s.line([(x0, 492), (x1, 492)], 4, '#f3cf7a', soft=False)
    s.line([(240, 908), (1040, 908)], 4, '#f3cf7a', soft=False)
    s.fill(box(26, 872, 226, 902, 8), WOOD, ang=1); s.fill(box(26, 898, 226, 914, 4), dark(WOOD, .5), ang=1)
    for x in (300, 900): s.fill(cut(oval(x, 944, 94, 94), box(x - 100, 942, x + 100, 1060)), '#4a1d22', ang=20)
    s.fill(oval(1050, 836, 20, 26), '#c69a3a', rough=.6); s.fill(oval(1055, 836, 14, 20), '#fff3c4', rough=.5)
    s.fill(box(1012, 900, 1070, 922, 9), '#98a0a6', ang=1)
    s.line([(222, 520), (222, 876)], 9, '#c69a3a', soft=False); s.line([(40, 516), (40, 876)], 9, '#c69a3a', soft=False)
    return s


if __name__ == '__main__':
    import sys
    from PIL import Image
    import people as P
    im = Image.new('RGBA', (1080, 1040), (150, 180, 190, 255))
    a = lambda t, x, y: im.alpha_composite(t, (int(x), int(y)))
    a(back().image(), 0, 0)
    k = .54
    def person(n, x, floor, t=0, m='calm', pose='sit', flip=False):
        c = Image.new('RGBA', (360, 720)); b = P.bodyof(n, pose).image(); h = P.headof(n, t, m).image()
        c.alpha_composite(b, (0, 150)); c.alpha_composite(h, (P.CX - P.HX, max(0, 150 + 62 - P.HY + 2)))
        if flip: c = c.transpose(0)
        c = c.resize((int(360 * k), int(720 * k)), 1); a(c, x - 180 * k, floor - (150 + (524 if pose == 'sit' else 664)) * k)
    for (n, t, m, p, f), x in zip((('ruth', 1, 'talk', 'up', 0), ('otto', 1, 'glad', 'sit', 1), ('goat', 0, 'calm', 'sit', 0), ('hana', 1, 'wow', 'sit', 1)), SEATU): person(n, x, 458, t, m, p, f)
    for (n, t, m, p, f), x in zip((('sami', 0, 'calm', 'sit', 0), ('ivo', 1, 'sad', 'sit', 0), ('leopold', 1, 'talk', 'up', 1)), SEATL): person(n, x, 868, t, m, p, f)
    person('emil', 134, 868); person('you', 906, 868, 1, 'calm')
    w = wheel().image()
    for x in (300, 900): a(w, x - 80, 868)
    a(front().image(), 0, 0)
    im.convert('RGB').save(sys.argv[1], quality=90)
