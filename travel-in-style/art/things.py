"""Icons for what is on people's minds, lost property, paper, buttons and the other small pictures. Each returns a Sheet."""
from paint import *
from scipy.ndimage import gaussian_filter
from bus import words, TITLE
import people as P

I = 128
PAPER, INKC = '#f8eed6', '#2b2236'


def icon(f):
    def g():
        s = Sheet(I, I, 1.25); f(s); return s
    return g


def music(s): s.line([(48, 92), (48, 34), (92, 24), (92, 80)], 8, '#8a2a3a', soft=False); s.line([(48, 40), (92, 30)], 14, '#8a2a3a', soft=False); s.fill(oval(37, 94, 17, 13, -20), '#d8402f'); s.fill(oval(81, 83, 17, 13, -20), '#d8402f')
def letter(s): s.fill(box(16, 34, 112, 98, 5), '#fffaf0'); s.dry(box(16, 80, 112, 100), '#c9b49a', much=.5, soft=6); s.line([(18, 38), (64, 72), (110, 38)], 5, '#b08a6a', soft=False); s.fill(oval(64, 70, 12, 11), '#cf3a2b', rough=.8)
def glasses(s): [s.fill(cut(oval(x, 66, 27, 26), oval(x, 66, 19, 18)), '#c69a3a', rough=.6) for x in (34, 94)]; [s.fill(oval(x, 66, 19, 18), '#cfe6ea', a=.8, rough=.4) for x in (34, 94)]; s.line([(56, 62), (64, 57), (72, 62)], 7, '#c69a3a'); [s.line([(x, 72), (x + 12, 56)], 4, '#ffffff') for x in (28, 88)]
def sea(s):
    c = oval(64, 64, 50, 50); s.fill(c, '#8fd0dc'); s.fill(oval(84, 42, 13, 13), '#fbe08a')
    for y, k in ((62, '#4fa8c8'), (78, '#2f86ac'), (94, '#1f5f8a')): s.fill(blob((0, y + 6), (18, y - 6), (36, y + 6), (54, y - 6), (72, y + 6), (90, y - 6), (108, y + 6), (128, y - 4), (128, 140), (0, 140)), k, inside=c, ang=2); s.line([(16, y - 1), (22, y - 5), (30, y + 2)], 3, '#ffffff')
def ring(s): s.fill(cut(oval(64, 78, 36, 34), oval(64, 78, 25, 23)), '#e6b23c', rough=.6); s.dry(oval(48, 62, 16, 14), '#fff0b8', much=.6, soft=5, inside=cut(oval(64, 78, 36, 34), oval(64, 78, 25, 23))); s.fill(poly((44, 26), (84, 26), (96, 40), (64, 62), (32, 40)), '#8fd8e8', rough=.6); s.line([(34, 40), (94, 40)], 3, '#ffffff', soft=False); s.line([(54, 28), (64, 58), (76, 28)], 3, '#ffffff', soft=False)
def dance(s):
    for dx, a in ((0, 0), (44, 0)):
        p = blob((22 + dx, 88), (18 + dx, 62), (30 + dx, 40), (48 + dx, 34), (56 + dx, 48), (44 + dx, 66), (42 + dx, 92)); s.fill(p, '#cf3a2b', ang=60); s.dry(moved(p, 8, 4), '#6d1f2a', ang=60, much=.55, soft=5, inside=p)
    s.line([(18, 88), (18, 108)], 6, '#6d1f2a'); s.line([(62, 88), (62, 108)], 6, '#6d1f2a'); [s.line([(x, 24), (x + 8, 10)], 5, '#e6b23c', 2) for x in (54, 78, 100)]
def bus(s): s.fill(box(14, 20, 110, 104, 12), '#cf3a2b'); s.dry(box(14, 84, 112, 106), '#6d1f2a', much=.55, soft=6); [s.fill(box(x, y, x + 22, y + 22, 4), '#cfe6ea', rough=.6) for x in (22, 50, 78) for y in (30, 64)]; [s.fill(oval(x, 106, 14, 14), INKC) for x in (38, 88)]; [s.fill(oval(x, 106, 6, 6), '#f0dcb4', rough=.4) for x in (38, 88)]
def pencil(s):
    p = poly((22, 92), (84, 30), (102, 48), (40, 110)); s.fill(p, '#f0b43a', ang=-45); s.dry(moved(p, 7, 7), '#b9702a', ang=-45, much=.6, soft=4, inside=p); s.fill(poly((22, 92), (40, 110), (14, 118)), '#f3dcb8', rough=.6); s.fill(poly((18, 105), (27, 114), (14, 118)), INKC, rough=.4); s.fill(poly((84, 30), (94, 20), (112, 38), (102, 48)), '#e8705a')
def baby(s): s.fill(oval(64, 84, 46, 27), '#f7ecd4'); s.fill(blob((20, 80), (40, 62), (70, 74), (108, 74), (106, 98), (64, 112), (24, 104)), '#8fb8d8', ang=20); [s.line([(40 + i * 18, 78 + i % 2 * 3), (34 + i * 18, 104)], 4, '#ffffff') for i in range(4)]; s.fill(oval(40, 58, 25, 24), '#e8b48c'); s.line([(28, 60), (33, 63), (38, 60)], 3, INKC); s.line([(46, 60), (51, 63), (56, 60)], 3, INKC); s.line([(38, 34), (44, 26), (50, 32)], 5, '#5b3423', 2); s.fill(oval(28, 68, 5, 3.6), '#e0705a', rough=.3); s.fill(oval(55, 68, 5, 3.6), '#e0705a', rough=.3)
def home(s): s.fill(box(28, 58, 100, 110), '#f3e0bc'); s.fill(poly((16, 62), (64, 18), (112, 62)), '#c8573a', ang=20); s.fill(box(54, 76, 76, 110, 4), '#3f7f6e'); s.fill(oval(71, 94, 2.6, 2.6), '#f6c453', rough=0); s.fill(box(84, 24, 96, 44), '#8a4a34')
def road(s): c = box(12, 14, 116, 114, 14); s.fill(c, '#8fae5a'); s.fill(box(12, 14, 116, 52), '#a9d0d4', inside=c); s.fill(blob((20, 120), (60, 84), (44, 66), (68, 48), (78, 48), (66, 66), (92, 84), (84, 120)), '#d9c7a4', inside=c); [s.line([(x, y), (x2, y2)], 4, '#ffffff') for x, y, x2, y2 in ((58, 108), (66, 98)) for _ in ()] if False else None; s.fill(poly((88, 60), (98, 34), (108, 60)), '#4f7a55')
def storm(s): p = join(oval(44, 48, 30, 23), oval(76, 42, 34, 27), oval(94, 54, 22, 17)); s.fill(p, '#6a6f98'); s.dry(moved(p, 4, 14), '#2f2a48', much=.6, soft=7, inside=p); s.fill(poly((66, 60), (48, 92), (62, 90), (54, 120), (86, 80), (70, 82), (80, 60)), '#fbd35e', rough=.6); [s.line([(x, 78), (x - 7, 98)], 5, '#4f8fc0', 2) for x in (32, 100)]
def food(s): p = blob((14, 80), (24, 50), (64, 36), (104, 50), (114, 80), (104, 98), (24, 98)); s.fill(p, '#d98f3f', ang=10); s.dry(oval(54, 54, 36, 13), '#f8dfa6', ang=10, much=.65, soft=8, inside=p); s.dry(box(14, 84, 114, 104), '#7b4a22', ang=4, much=.6, soft=6, inside=p); [s.line([(x, 48), (x + 13, 66)], 5, '#8a4f22', 3) for x in (36, 60, 84)]; [s.line([(x, 26), (x + 5, 18), (x, 10)], 4, '#c9b49a', 2) for x in (48, 76)]
def brother(s):
    for x, c, b in ((38, '#23395b', 1), (90, '#7a2f2a', 0)): s.fill(oval(x, 64, 24, 28), '#d9956e'); s.fill(blob((x - 25, 52), (x - 20, 30), (x, 22), (x + 20, 30), (x + 25, 52), (x, 47)), c); s.fill(oval(x - 8, 62, 3, 3.6), INKC, rough=0); s.fill(oval(x + 8, 62, 3, 3.6), INKC, rough=0); s.fill(blob((x - 24, 66), (x, 74), (x + 24, 66), (x + 17, 94), (x, 102), (x - 17, 94)) if b else blob((x - 14, 78), (x, 73), (x + 14, 78), (x, 80)), '#b9552b')
def go(s):
    s.fill(blob((10, 40), (24, 18), (52, 16), (66, 38), (52, 58), (34, 60), (18, 76), (20, 56)), '#fffaf0'); s.fill(blob((118, 82), (104, 60), (76, 58), (62, 80), (76, 100), (94, 102), (110, 118), (108, 98)), '#f6c453'); [s.fill(oval(24 + i * 14, 38, 4.4, 4.4), '#2f5f8a', rough=.2) for i in range(3)]; [s.fill(oval(76 + i * 14, 80, 4.4, 4.4), '#8a3a2a', rough=.2) for i in range(3)]


def clock(s): c = oval(64, 64, 50, 50); s.fill(c, '#c69a3a'); s.fill(oval(64, 64, 40, 40), '#fffaf0', rough=.5); s.dry(oval(76, 78, 30, 26), '#cdbfae', much=.4, soft=8, inside=oval(64, 64, 40, 40)); s.line([(64, 34), (64, 64), (84, 76)], 8, INKC, soft=False); s.fill(oval(64, 64, 6, 6), '#cf3a2b', rough=.3)
def moon(s): c = oval(64, 64, 52, 52); s.fill(c, '#33406f'); m = cut(oval(62, 64, 34, 34), oval(80, 54, 30, 30)); s.fill(m, '#fbe3a0', rough=.6); [s.fill(oval(x, y, r, r), '#fffaf0', rough=.2) for x, y, r in ((84, 40, 4), (98, 66, 3), (78, 88, 3.4))]
def hand_(s):
    [s.line([(64 + dx * .55, 76), (64 + dx, y)], 15, '#e2a47c', 12) for dx, y in ((-24, 34), (-8, 22), (10, 22), (25, 34))]; s.line([(44, 88), (22, 66)], 16, '#e2a47c', 12); b = blob((42, 66), (64, 60), (88, 66), (90, 92), (76, 112), (52, 112), (40, 92)); s.fill(b, '#e2a47c'); s.dry(moved(b, 12, 8), '#a8603f', much=.5, soft=8, inside=b)
def cold(s): c = oval(64, 64, 52, 52); s.fill(c, '#7fb0d6'); [s.line([(64 - math.cos(a) * 40, 64 - math.sin(a) * 40), (64 + math.cos(a) * 40, 64 + math.sin(a) * 40)], 7, '#ffffff', soft=False) for a in (0, math.pi / 3, 2 * math.pi / 3)]; [s.line([(64 + math.cos(a + e) * 38, 64 + math.sin(a + e) * 38), (64 + math.cos(a) * 24, 64 + math.sin(a) * 24)], 5, '#ffffff') for a in [k * math.pi / 3 for k in range(6)] for e in (-.42, .42)]
def lamp(s): s.fill(oval(64, 46, 46, 42), '#fbe08a', a=.8); s.line([(64, 62), (64, 120)], 9, '#2f3a4a', soft=False); s.fill(poly((44, 34), (84, 34), (76, 70), (52, 70)), '#fff3c4', rough=.5); s.line([(44, 34), (52, 70), (76, 70), (84, 34)], 5, '#2f3a4a', soft=False); s.fill(poly((40, 36), (64, 16), (88, 36)), '#2f3a4a'); s.fill(box(48, 112, 80, 122, 3), '#2f3a4a')
def child(s):
    [s.fill(oval(64 + sd * (42 + i * 4), 66 + i * 14, 11 - i, 10), '#d8632a') for sd in (-1, 1) for i in range(3)]; s.fill(oval(64, 64, 36, 38), '#f5cfae'); s.fill(blob((26, 58), (30, 30), (64, 18), (98, 30), (102, 58), (84, 42), (64, 36), (44, 42)), '#d8632a'); [s.fill(oval(x, 66, 4.4, 5), INKC, rough=0) for x in (50, 78)]; s.line([(52, 84), (64, 89), (76, 83)], 4, '#a8322d'); [s.fill(oval(x, 78, 7, 5), '#e8806a', rough=.4) for x in (42, 86)]
def punch_(s):
    [s.fill(stroke(q, 15, 11), '#98a0a6', ang=60) for q in ([(18, 26), (40, 74), (84, 100)], [(46, 12), (56, 66), (92, 84)])]; s.fill(oval(54, 74, 9, 9), '#e6b23c'); s.fill(box(76, 80, 110, 112, 6), '#6a727a'); s.fill(box(86, 24, 116, 64, 3), '#f0b43a'); s.fill(oval(101, 44, 7, 7), INKC, rough=.3)
def sleep(s): c = oval(64, 64, 52, 52); s.fill(c, '#5b5f98'); [s.line([(x, y), (x + r, y), (x, y + r), (x + r, y + r)], w, '#fffaf0', soft=False) for x, y, r, w in ((28, 62, 30, 8), (62, 40, 22, 7), (86, 26, 14, 5))]
def ear(s): s.fill(blob((50, 112), (38, 78), (28, 44), (52, 18), (86, 24), (96, 54), (82, 80), (74, 104)), '#e2a47c'); s.line([(46, 56), (56, 36), (76, 42), (74, 62), (60, 74), (60, 92)], 7, '#a8603f'); [s.line([(104 + i * 9, 40 - i * 7), (108 + i * 10, 56), (104 + i * 9, 72 + i * 7)], 5, '#cf3a2b', 3) for i in range(2)]


ICONS = dict(clock=clock, moon=moon, hand=hand_, cold=cold, lamp=lamp, child=child, punch=punch_, sleep=sleep, ear=ear, music=music, letter=letter, glasses=glasses, sea=sea, ring=ring, dance=dance, bus=bus, pencil=pencil, baby=baby, home=home, road=road, storm=storm, food=food, brother=brother, go=go)


# ---- Lost property ------------------------------------------------------------------------------------------------------------------------------
def shoe():
    s = Sheet(190, 150); p = blob((20, 104), (24, 66), (58, 52), (84, 76), (130, 84), (170, 104), (168, 118), (100, 116), (62, 106)); s.fill(p, '#b3262e', ang=15); s.dry(moved(p, 8, 14), '#5b1420', ang=15, much=.6, soft=8, inside=p); s.dry(oval(124, 90, 30, 8, 20), '#f09a8a', ang=20, much=.6, soft=5); s.fill(poly((22, 98), (38, 104), (34, 142), (24, 142)), '#5b1420'); s.fill(oval(122, 84, 11, 9), '#e6b23c'); s.line([(26, 70), (60, 60)], 6, '#b3262e'); return s
def trumpet():
    s = Sheet(230, 150); g = '#e0a82c'; s.line([(20, 66), (176, 66)], 13, g, soft=False); s.fill(poly((150, 60), (190, 40), (214, 22), (214, 112), (190, 92), (150, 74)), g, ang=5); s.dry(box(150, 74, 214, 112), '#8a5a1a', much=.6, soft=7); p = cut(box(54, 62, 146, 116, 26), box(66, 74, 134, 104, 18)); s.fill(p, g); [s.fill(box(x, 34, x + 13, 104, 5), '#f3cf7a') for x in (78, 97, 116)]; [s.fill(oval(x + 6, 32, 9, 6), '#fbf1dc') for x in (78, 97, 116)]; s.fill(box(8, 56, 24, 78, 5), '#c9ccc8'); s.line([(28, 61), (150, 61)], 3, '#fff0b8', soft=False); return s
def postbag():
    s = Sheet(200, 180); s.line([(40, 60), (70, 12), (130, 12), (160, 60)], 11, '#6b3f24'); b = blob((22, 56), (100, 46), (178, 56), (184, 150), (100, 166), (16, 150)); s.fill(poly((60, 60), (70, 26), (112, 34), (108, 62)), PAPER); s.fill(poly((104, 60), (118, 30), (152, 44), (144, 64)), '#e8d3b0'); s.fill(b, '#8f5a33', ang=8); s.dry(moved(b, 14, 30), '#4a2a1c', ang=8, much=.6, soft=14, inside=b); f = blob((18, 58), (100, 50), (182, 58), (170, 108), (100, 124), (30, 108)); s.fill(f, '#a96c3e', ang=8); s.fill(box(88, 104, 112, 134, 4), '#e6b23c'); return s
def blanket():
    s = Sheet(200, 160); b = blob((18, 60), (100, 44), (184, 58), (180, 136), (100, 148), (20, 136)); s.fill(b, '#8fb8d8', ang=5); [s.line([(22, 74 + i * 18), (100, 64 + i * 18), (180, 74 + i * 18)], 4, '#ffffff') for i in range(4)]; s.fill(box(74, 74, 128, 116, 8), '#cf3a2b'); [s.fill(box(x, y, x + 11, y + 10, 2), '#fbf1dc', rough=.4) for x in (81, 96, 111) for y in (80, 97)]; [s.fill(oval(x, 118, 6, 6), INKC, rough=.4) for x in (88, 114)]; [s.line([(26 + i * 15, 140), (24 + i * 15, 154)], 4, '#6a96ba', 2) for i in range(10)]; return s
def parcel():
    s = Sheet(200, 180); b = box(18, 36, 182, 164, 6); s.fill(b, '#c69a68', ang=4); s.dry(box(18, 120, 184, 168), '#7b4a22', ang=4, much=.55, soft=14, inside=b); s.line([(100, 36), (100, 164)], 7, '#f3e6cc', soft=False); s.line([(18, 84), (182, 84)], 7, '#f3e6cc', soft=False); s.line([(100, 84), (74, 58), (70, 78), (100, 84), (128, 56), (134, 78), (100, 84)], 6, '#f3e6cc'); s.fill(box(110, 102, 172, 146, 3), '#fffaf0'); s.fill(words('I + M', 141, 134, 25), INKC, rough=.2); return s
def suitcase():
    s = Sheet(230, 190); s.line([(84, 42), (90, 16), (140, 16), (146, 42)], 11, '#4a2a1c'); b = box(14, 38, 216, 176, 14); s.fill(b, '#7b5a42', ang=3); s.dry(box(14, 130, 218, 180), '#2f1b1a', ang=3, much=.6, soft=16, inside=b); s.dry(box(20, 40, 210, 66), '#c69a78', ang=3, much=.5, soft=9, inside=b)
    for x in (52, 164): s.fill(box(x, 36, x + 15, 178), '#4a2a1c', ang=88); s.fill(box(x - 3, 88, x + 18, 108, 3), '#e6b23c')
    s.fill(oval(115, 108, 25, 24), '#e6b23c'); s.fill(words('J', 115, 122, 40), '#4a2a1c', rough=.3); return s


def photo():
    s = Sheet(200, 170); b = poly((22, 26), (176, 14), (184, 146), (30, 156)); s.fill(b, '#f7ecd4'); s.fill(poly((36, 40), (164, 30), (169, 122), (42, 130)), '#b99a78', rough=.6)
    for x, c, d in ((78, '#6a4a3a', 0), (128, '#5a3f3a', 1)): s.fill(oval(x, 68, 13, 15), '#f0dcc0'); s.fill(blob((x - 15, 66), (x, 48), (x + 15, 66), (x, 58)), c); s.fill(blob((x - 20, 126), (x - 14, 88), (x + 14, 88), (x + 20, 124)), '#8f6a50' if d else '#efe0c4')
    s.line([(98, 104), (110, 104)], 6, '#f0dcc0'); return s
def pattern():
    s = Sheet(190, 170); s.fill(poly((24, 22), (160, 14), (172, 148), (34, 158)), '#fffaf0'); [s.fill(box(44 + i * 14, 36 + j * 14, 56 + i * 14, 48 + j * 14), '#c8402f' if (i + j) % 3 == 0 or i == 4 - abs(j - 4) else '#f0dcc4', rough=.5) for i in range(8) for j in range(8)]; return s
def lunch():
    s = Sheet(220, 160); b = blob((18, 64), (110, 40), (202, 64), (192, 136), (110, 148), (28, 136)); s.fill(b, '#cfe0d4', ang=5); s.dry(moved(b, 6, 40), '#7a9a8a', much=.5, soft=12, inside=b); [s.line([(30, 80 + i * 20), (190, 80 + i * 20)], 4, '#d8573a') for i in range(3)]; s.fill(blob((70, 52), (110, 30), (150, 52), (110, 66)), '#e8b060'); s.line([(110, 60), (110, 146)], 5, '#d8573a'); s.fill(blob((110, 60), (84, 38), (80, 60)), '#d8573a'); s.fill(blob((110, 60), (136, 38), (142, 60)), '#d8573a'); return s
def nightcap():
    s = Sheet(210, 170); p = blob((24, 120), (40, 62), (90, 28), (150, 40), (186, 96), (160, 84), (140, 118)); s.fill(p, '#5b7fb8', ang=30); [s.line([(44 + i * 26, 110 - i * 4), (64 + i * 22, 50 + i * 6)], 9, '#fffaf0') for i in range(4)]; s.fill(box(16, 108, 150, 138, 13), '#fffaf0'); s.fill(oval(186, 104, 19, 18), '#d8573a', rough=1.4); return s


# ---- Paper, buttons and the rest ------------------------------------------------------------------------------------------------------------------
def panel(c=PAPER, w=420, h=240, r=34):
    def f():
        s = Sheet(w, h, 1); b = box(12, 12, w - 12, h - 12, r); s.fill(moved(b, 4, 6), '#2b2236', a=.28, rough=2); s.fill(b, c, ang=3, vary=.02); return s
    return f
def tail(): s = Sheet(90, 80); s.fill(poly((14, 0), (74, 0), (30, 74)), PAPER, rough=.7, vary=.02); return s
def ticket(c='#f0b43a'):
    def f():
        s = Sheet(110, 150); b = cut(cut(box(10, 10, 100, 140, 7), oval(10, 75, 9, 9)), oval(100, 75, 9, 9)); s.fill(b, c, ang=86); s.fill(box(22, 26, 88, 34), dark(c, .4), rough=.6); s.fill(words('7', 55, 98, 58), dark(c, .55), rough=.4); s.fill(box(22, 112, 88, 118), dark(c, .4), rough=.6); return s
    return f
def hole(): s = Sheet(40, 40); s.fill(oval(20, 20, 14, 14), '#1f1a2c', rough=.8); return s
def slot(): s = Sheet(110, 150); s.fill(cut(box(10, 10, 100, 140, 7), box(16, 16, 94, 134, 4)), PAPER, a=.75, rough=1.4); return s
def punch(): 
    s = Sheet(230, 260); g = '#98a0a6'
    for p in ([(40, 40), (60, 130), (120, 210)], [(190, 40), (170, 130), (110, 210)]): q = stroke(p, 30, 22); s.fill(q, g, ang=70); s.dry(moved(q, 7, 0), '#4a5058', ang=70, much=.6, soft=5, inside=q); s.dry(moved(q, -7, 0), '#eef0ea', ang=70, much=.5, soft=4, inside=q)
    s.fill(oval(115, 160, 17, 17), '#e6b23c'); s.fill(box(94, 200, 136, 246, 8), g); return s
def button(draw, c=PAPER):
    def f(): s = Sheet(150, 150); s.fill(oval(79, 82, 60, 60), '#2b2236', a=.3, rough=2); s.fill(oval(75, 75, 60, 60), c, ang=8, vary=.02); draw(s); return s
    return f
def d_back(s): s.line([(92, 48), (58, 75), (92, 102)], 14, INKC, soft=False)
def d_pause(s): s.fill(box(54, 48, 68, 102, 4), INKC); s.fill(box(82, 48, 96, 102, 4), INKC)
def d_sound(s): s.fill(poly((44, 64), (58, 64), (76, 48), (76, 102), (58, 86), (44, 86)), INKC); s.line([(88, 62), (95, 75), (88, 88)], 7, INKC); s.line([(101, 52), (112, 75), (101, 98)], 7, INKC)
def d_music(s): s.line([(62, 98), (62, 50), (98, 42), (98, 90)], 7, INKC, soft=False); s.line([(62, 54), (98, 46)], 11, INKC, soft=False); s.fill(oval(53, 99, 13, 10, -20), INKC); s.fill(oval(89, 91, 13, 10, -20), INKC)
def d_coach(s): s.fill(blob((36, 62), (40, 42), (75, 34), (108, 42), (114, 62), (75, 70)), '#33456b'); s.fill(blob((40, 60), (75, 66), (110, 60), (104, 78), (75, 82), (46, 78)), '#262233'); s.fill(box(40, 54, 110, 62), '#a8322d'); s.fill(oval(75, 48, 6, 6), '#e6b23c'); s.fill(blob((75, 92), (52, 88), (38, 100), (60, 108), (75, 98), (90, 108), (112, 100), (98, 88)), '#e9e2d6')
def d_cards(s): s.fill(poly((38, 60), (84, 44), (100, 88), (54, 104)), '#8fb8d8'); s.fill(poly((52, 54), (108, 58), (104, 102), (48, 98)), '#fffaf0'); s.fill(box(88, 63, 101, 78, 2), '#cf3a2b'); [s.line([(58, y), (80, y + 1)], 3, '#a89c94', soft=False) for y in (72, 82, 91)]
def d_close(s): s.line([(54, 54), (96, 96)], 13, INKC, soft=False); s.line([(96, 54), (54, 96)], 13, INKC, soft=False)
def d_again(s): s.fill(cut(cut(oval(75, 77, 32, 32), oval(75, 77, 20, 20)), poly((75, 77), (118, 60), (100, 28), (72, 30))), INKC); s.fill(poly((72, 30), (72, 62), (98, 46)), INKC)
def d_next(s): s.line([(60, 48), (94, 75), (60, 102)], 14, '#fff4d8', soft=False)
def d_slash(s): s.line([(40, 40), (112, 112)], 12, '#cf3a2b', soft=False)
def slash(): s = Sheet(150, 150); d_slash(s); return s


def go_lever():
    """The horn: a brass bulb horn that is pressed to drive on."""
    s = Sheet(330, 200); s.fill(oval(66, 108, 52, 48), '#2b2236'); s.dry(oval(50, 88, 26, 20), '#8a80a8', ang=30, much=.6, soft=9); s.fill(box(108, 92, 134, 124, 5), '#c69a3a'); p = poly((130, 98), (210, 92), (262, 62), (296, 30), (306, 36), (306, 180), (296, 186), (262, 154), (210, 124), (130, 118)); s.fill(p, '#e6b23c', ang=2); s.dry(box(130, 118, 306, 190), '#8a5a1a', ang=2, much=.6, soft=14, inside=p); s.dry(box(140, 88, 290, 104), '#fff3c4', ang=-4, much=.55, soft=7, inside=p); s.fill(oval(302, 108, 14, 76), '#a9702a'); s.fill(oval(303, 108, 8, 64), '#5b3420'); return s
def finger(): 
    s = Sheet(170, 210); k = '#f0c8a0'; [s.line(p, w, k, w2) for p, w, w2 in (([(62, 20), (66, 120)], 32, 36), ([(94, 84), (98, 140)], 32, 32), ([(122, 94), (124, 144)], 29, 30), ([(146, 108), (144, 150)], 24, 26), ([(20, 100), (54, 150)], 27, 34))]; s.fill(blob((48, 110), (100, 104), (156, 120), (152, 180), (110, 200), (66, 192)), k, rough=.8); [s.line([(x, 118), (x + 1, 146)], 3, dark(k, .3)) for x in (80, 110, 134)]; s.fill(box(62, 188, 154, 208, 6), '#d9822b'); return s
def shadow(): 
    s = Sheet(256, 64, 1); s.fill(oval(128, 32, 100, 18), '#1f1a2c', rough=0); s.a = gaussian_filter(s.a, 8) ; s.c[:] = rgb('#1f1a2c'); return s
def glow(): 
    s = Sheet(256, 256, 1); y, x = np.mgrid[0:256, 0:256]; d = np.hypot(x - 127.5, y - 127.5) / 127.5; s.a = np.clip(1 - d, 0, 1).astype(np.float32) ** 1.6; s.c[:] = 1; return s
def dot(): s = Sheet(40, 40); s.fill(oval(20, 20, 14, 13), '#ffffff', rough=1); return s
def dash(): s = Sheet(120, 30); s.fill(stroke([(12, 15), (108, 15)], 13), '#ffffff', rough=1.2); return s
def square(): s = Sheet(32, 32, 1, '#ffffff'); return s
def lens():
    """Darkness with a hole of light."""
    s = Sheet(512, 512, 1); y, x = np.mgrid[0:512, 0:512]; d = np.hypot(x - 255.5, y - 255.5) / 255.5; t = np.clip((d - .30) / .62, 0, 1); s.a = (t * t * (3 - 2 * t)).astype(np.float32) * .97; s.c[:] = rgb('#0f0c1e'); return s
def crank():
    s = Sheet(420, 420); s.fill(oval(210, 210, 176, 176), '#4a5058'); s.dry(oval(170, 160, 130, 110), '#a9b0b4', ang=35, much=.5, soft=40, inside=oval(210, 210, 176, 176)); s.fill(oval(210, 210, 128, 128), '#2b2733'); [s.fill(oval(210 + 152 * math.cos(a), 210 + 152 * math.sin(a), 13, 13), '#c69a3a') for a in [i * math.pi / 4 for i in range(8)]]; s.fill(oval(210, 210, 44, 44), '#98a0a6'); return s
def handle(): s = Sheet(420, 420); s.line([(210, 210), (210, 66)], 38, '#cf3a2b', 32, soft=False); s.fill(oval(210, 210, 30, 30), '#c69a3a'); s.fill(oval(210, 60, 38, 38), '#a9693a'); s.dry(oval(202, 50, 22, 18), '#f0c89a', much=.6, soft=6); return s
def rope(): 
    s = Sheet(480, 70); s.fill(box(-10, 22, 490, 48), '#c9a06a', ang=0); [s.line([(i * 24 - 8, 47), (i * 24 + 12, 24)], 5, '#7b5a34', soft=False) for i in range(-1, 21)]; return s
def drift(): s = Sheet(1080, 760, .7); p = blob((-60, 780), (-60, 330), (120, 200), (320, 250), (520, 130), (760, 210), (940, 160), (1140, 300), (1140, 780)); s.fill(p, '#f6f8fa', ang=8, rough=2); s.dry(moved(p, 60, 130), '#a9bad8', ang=12, much=.5, soft=60, inside=p); s.dry(moved(p, 0, 330), '#8fa3c8', ang=5, much=.42, soft=70, inside=p); return s
def chalk(d):
    def f(): s = Sheet(620, 230); d(s); s.a *= .92; return s
    return f
def c1(s): s.line([(120, 120), (470, 110)], 15, '#f3efe6', soft=False, rough=2); s.line([(400, 54), (478, 110), (404, 168)], 15, '#f3efe6', soft=False, rough=2)
def c2(s): s.line([(230, 120), (520, 112)], 15, '#f3efe6', soft=False, rough=2); s.line([(460, 62), (526, 112), (462, 164)], 15, '#f3efe6', soft=False, rough=2); s.fill(words('J', 140, 180, 170), '#f3efe6', rough=2)
def c4(s): s.fill(words('THANK YOU, J.', 310, 134, 82), '#f3efe6', rough=1.4)
def c5(s): s.line([(310, 214), (196, 110), (200, 44), (262, 26), (310, 66), (358, 26), (420, 44), (424, 110), (310, 214)], 12, '#d9d2c4', rough=2); s.fill(words('R + B', 310, 136, 70), '#d9d2c4', rough=2)
def c6(s): s.fill(words('COME BACK', 310, 104, 82), '#f3efe6', rough=1.4); s.fill(words('SOON', 310, 194, 82), '#f3efe6', rough=1.4)
def sign2(): s = Sheet(1080, 60); s.fill(box(296, 3, 784, 53, 11), '#2b2236', rough=.8); s.fill(words('7   GOING HOME', 540, 44, 42), '#ffe9b8', ang=2, rough=.35); return s
def c3(s): s.fill(words('OUT AT LAST.', 310, 78, 78), '#f3efe6', rough=1.4); s.fill(words('TELL THE BOY', 310, 148, 70), '#f3efe6', rough=1.4); s.fill(words('HE WAS RIGHT.', 310, 216, 70), '#f3efe6', rough=1.4)
def bike():
    """Felix's bicycle without its wheels; he, his legs and the wheels are put on by the game. Wheels turn about (96, 312) and (316, 312), the pedals about (190, 312)."""
    s = Sheet(420, 400)
    for a, b in (((96, 312), (190, 312)), ((190, 312), (140, 192)), ((96, 312), (148, 214)), ((190, 312), (284, 214)), ((148, 214), (284, 206)), ((276, 176), (316, 312))): s.line([a, b], 11, '#2f7f86', soft=False); s.line([(a[0] - 2, a[1] - 2), (b[0] - 2, b[1] - 2)], 3, '#7fc4c4', soft=False)
    s.line([(276, 178), (262, 166), (296, 160)], 9, INKC, soft=False); s.fill(blob((104, 190), (150, 180), (172, 186), (166, 198), (112, 202)), '#4a2a1c'); s.fill(oval(190, 312, 15, 15), '#c69a3a')
    s.fill(blob((296, 176), (352, 170), (346, 222), (302, 224)), '#a9693a', ang=5); s.dry(box(296, 196, 352, 226), '#5b3423', much=.6, soft=6); s.fill(blob((306, 172), (318, 154), (344, 152), (346, 172)), '#f0e6d6'); return s
def wheel2():
    s = Sheet(160, 160); s.fill(cut(oval(80, 80, 74, 74), oval(80, 80, 63, 63)), INKC, rough=.6); [s.line([(80, 80), (80 + 64 * math.cos(a), 80 + 64 * math.sin(a))], 2.4, '#8a80a8', soft=False) for a in [i * math.pi / 5 for i in range(10)]]; s.fill(oval(80, 80, 8, 8), '#aab2b8', rough=.3); return s
def cyclist():
    """Felix leaning over the handlebars; hips at (96, 200), neck at (186, 34)."""
    c = P.C['felix']; s = Sheet(320, 240); t = blob((66, 206), (74, 130), (124, 58), (176, 34), (206, 46), (202, 100), (140, 214)); s.fill(t, c['coat'], ang=70); s.dry(moved(t, -20, 14), dark(c['coat'], .5), ang=70, much=.6, soft=12, inside=t); s.dry(moved(t, 22, -14), light(c['coat'], .3), ang=70, much=.5, soft=10, inside=t)
    s.fill(poly((172, 40), (204, 44), (196, 92)), '#fdf6ea'); s.line([(184, 50), (190, 84)], 6, '#e8622c'); a = stroke([(166, 70), (198, 148), (262, 160)], 36, 24); s.fill(a, light(c['coat'], .10), ang=60); s.dry(moved(a, 6, 9), dark(c['coat'], .5), ang=60, much=.55, soft=6, inside=a); s.fill(oval(270, 160, 15, 13), c['skin'], rough=.5); return s
def limb(shoe):
    def f():
        c = P.C['felix']; s = Sheet(130, 160); p = stroke([(65, 24), (65, 128)], 42 if not shoe else 34, 34 if not shoe else 24); s.fill(p, c['coat'], ang=86); s.dry(moved(p, 11, 0), dark(c['coat'], .5), ang=86, much=.6, soft=6, inside=p); s.dry(moved(p, -9, 0), light(c['coat'], .28), ang=86, much=.5, soft=6, inside=p)
        if shoe: s.line([(52, 112), (78, 112)], 6, '#e8622c'); s.fill(blob((48, 138), (50, 122), (70, 120), (98, 132), (102, 144), (52, 146)), '#f0e6d6')
        return s
    return f
def grain():
    """The tooth of the paper, laid over everything."""
    s = Sheet(512, 512, 1); n = s._noise(TOOTH, (0, 0, 512, 512), 0, 1, 3) if False else None
    r = np.random.default_rng(9); t = gaussian_filter(r.normal(size=(512, 512)), 1.1, mode='wrap'); t = t / t.std(); u = gaussian_filter(r.normal(size=(512, 512)), (1, 9), mode='wrap'); u = u / u.std(); t = (t * .8 + u * .6); s.a = np.clip(np.abs(t) * .035, 0, .14).astype(np.float32); s.c[:] = np.where(t > 0, 1, 0)[..., None]; return s
def logo():
    s = Sheet(1000, 420); b = box(30, 30, 970, 390, 40); s.fill(moved(b, 6, 10), '#1f1a2c', a=.35, rough=2); s.fill(b, '#cf3a2b', ang=1, rough=1.6); s.dry(box(30, 330, 970, 392), '#6d1f2a', ang=1, much=.6, soft=20, inside=b); s.fill(box(62, 62, 938, 358, 24), '#2b2236', ang=1); s.line([(100, 332), (900, 332)], 4, '#f3cf7a', soft=False); s.line([(100, 88), (900, 88)], 4, '#f3cf7a', soft=False)
    s.fill(words('TRAVEL', 500, 212, 146), '#ffe9b8', ang=2, rough=.7); s.fill(words('IN STYLE', 500, 312, 98), '#f0b43a', ang=2, rough=.7); return s
def stamp(): s = Sheet(130, 150); b = box(10, 10, 120, 140); [None]; s.fill(b, '#fffaf0'); [s.erase(oval(10 + i * 13.7, y, 4.6, 4.6)) for i in range(9) for y in (10, 140)]; [s.erase(oval(x, 10 + i * 13, 4.6, 4.6)) for i in range(11) for x in (10, 120)]; s.fill(box(24, 24, 106, 126), '#8fb8d8'); s.fill(box(36, 56, 94, 104, 8), '#cf3a2b'); [s.fill(box(x, y, x + 12, y + 12, 2), '#fbf1dc', rough=.5) for x in (43, 59, 75) for y in (62, 80)]; [s.fill(oval(x, 106, 7, 7), INKC, rough=.5) for x in (50, 80)]; return s
def postmark(): s = Sheet(200, 120); s.fill(cut(oval(56, 60, 46, 46), oval(56, 60, 41, 41)), '#4a4468', a=.7, rough=1.4); s.fill(words('LATE', 56, 70, 30), '#4a4468', a=.7, rough=.8); [s.line([(108, 34 + i * 17), (134, 28 + i * 17), (160, 40 + i * 17), (188, 34 + i * 17)], 4, '#4a4468', a=.7) for i in range(4)]; return s
def bubble(): s = Sheet(150, 150); s.fill(oval(79, 80, 62, 62), '#2b2236', a=.3, rough=2); s.fill(oval(75, 74, 62, 62), '#fffaf0', ang=8, vary=.02); return s
def rack():
    s = Sheet(1080, 120); s.fill(box(-10, 40, 1090, 74), '#a9693a', ang=1); s.dry(box(0, 62, 1080, 84), '#4a2a1c', ang=1, much=.6, soft=6); s.dry(box(0, 38, 1080, 50), '#e0a87a', ang=1, much=.5, soft=4); [s.fill(poly((x, 72), (x + 26, 72), (x + 13, 116)), '#7b4a2b') for x in (40, 527, 1014)]; return s


THINGS = dict(photo=photo, pattern=pattern, lunch=lunch, nightcap=nightcap, sign2=sign2, chalk4=chalk(c4), chalk5=chalk(c5), chalk6=chalk(c6), shoe=shoe, trumpet=trumpet, postbag=postbag, blanket=blanket, parcel=parcel, suitcase=suitcase, panel=panel(), dark=panel('#2b2236'), red=panel('#cf3a2b'), tail=tail, ticket=ticket(), hole=hole, slot=slot, punch=punch, bubble=bubble,
    b_back=button(d_back), b_pause=button(d_pause), b_sound=button(d_sound), b_music=button(d_music), b_coach=button(d_coach), b_cards=button(d_cards), b_close=button(d_close), b_again=button(d_again), b_next=button(d_next, '#cf3a2b'), slash=slash,
    horn=go_lever, finger=finger, shadow=shadow, glow=glow, dot=dot, dash=dash, square=square, crank=crank, handle=handle, rope=rope, chalk1=chalk(c1), chalk2=chalk(c2), chalk3=chalk(c3), bike=bike, wheel2=wheel2, cyclist=cyclist, thigh=limb(0), calf=limb(1), stamp=stamp, postmark=postmark, rack=rack, logo=logo, **{'i_' + k: icon(v) for k, v in ICONS.items()})
BIG = dict(drift=drift, lens=lens, grain=grain)

if __name__ == '__main__':
    import sys
    from PIL import Image
    o = Image.new('RGB', (1500, 1900), (120, 150, 160)); x = y = h = 0
    for n, f in THINGS.items():
        im = f().image()
        if im.width > 700: im = im.resize((im.width // 2, im.height // 2), 1)
        if x + im.width > 1500: x, y, h = 0, y + h, 0
        o.paste(im, (x, y), im); x += im.width; h = max(h, im.height)
    o.save(sys.argv[1], quality=88)
