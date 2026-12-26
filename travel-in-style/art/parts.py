"""The small pictures (icons, things, tickets, buttons) and the lettering, all made of strips of tape. Writes assets/parts.* and assets/font.*"""
import math
import os
import sys
import numpy as np
import skia
from PIL import Image

HERE = os.path.dirname(os.path.abspath(__file__))
OUT = os.path.join(HERE, '..', 'assets')
K, W, Y, O, R, S, D, P, L, B, N, T, U, G, E, n, b, e, l = '#17132a #fbf7ea #ffc21a #ff7a1a #f0302f #ff74b1 #d0206f #6a35d0 #9a6cf5 #2f74ff #1d4fd0 #1fc7be #10908c #25b062 #138048 #b06a34 #7d4420 #8d93ad #d3c9ee'.split()
SKIN = '#f2b077'


def col(h, a=1.0): h = h.lstrip('#'); return skia.Color(int(h[0:2], 16), int(h[2:4], 16), int(h[4:6], 16), round(255 * a))


class Sheet:
    def __init__(s, w, h, k=1.0):
        s.w, s.h = w, h
        s.surface = skia.Surface.MakeRaster(skia.ImageInfo.Make(round(w * k), round(h * k), skia.kRGBA_8888_ColorType, skia.kPremul_AlphaType)); s.c = s.surface.getCanvas(); s.c.scale(k, k)
    def bar(s, x, y, w, h, c, r=3, a=0):
        s.c.save(); s.c.translate(x, y); s.c.rotate(a); s.c.drawRoundRect(skia.Rect(-w / 2, -h / 2, w / 2, h / 2), min(r, w / 2, h / 2), min(r, w / 2, h / 2), skia.Paint(AntiAlias=True, Color=col(c))); s.c.restore()
    def disc(s, x, y, r, c): s.c.drawCircle(x, y, r, skia.Paint(AntiAlias=True, Color=col(c)))
    def ring(s, x, y, r, w, c, a0=0, sw=360): s.c.drawArc(skia.Rect(x - r, y - r, x + r, y + r), a0, sw, False, skia.Paint(AntiAlias=True, Style=skia.Paint.kStroke_Style, StrokeWidth=w, Color=col(c)))
    def poly(s, pts, c): p = skia.Path(); p.addPoly([skia.Point(*q) for q in pts], True); s.c.drawPath(p, skia.Paint(AntiAlias=True, Color=col(c)))
    def line(s, pts, w, c, r=0, cap=False):
        p = skia.Path(); p.moveTo(*pts[0])
        for i in range(1, len(pts) - 1): p.arcTo(skia.Point(*pts[i]), skia.Point(*pts[i + 1]), r) if r else p.lineTo(*pts[i])
        p.lineTo(*pts[-1]); s.c.drawPath(p, skia.Paint(AntiAlias=True, Style=skia.Paint.kStroke_Style, StrokeWidth=w, Color=col(c), StrokeCap=skia.Paint.kRound_Cap if cap else skia.Paint.kButt_Cap, StrokeJoin=skia.Paint.kRound_Join if cap else skia.Paint.kMiter_Join))
    def pile(s, x, y, rows, h, gap=1.6, r=3):
        """Strips from the top down: (width, colour[, to the side])."""
        for i, q in enumerate(rows): s.bar(x + (q[2] if len(q) > 2 else 0), y + (i + .5) * h, q[0], h - gap, q[1], r)
    def text(s, t, x, y, size, c, font='title'):
        f = skia.Font(skia.Typeface.MakeFromFile(HERE + '/fonts/andika-latin-700-normal.ttf'), size); w = f.measureText(t); s.c.drawString(t, x - w / 2, y, f, skia.Paint(AntiAlias=True, Color=col(c)))
    def image(s): return Image.fromarray(np.asarray(s.surface.makeImageSnapshot().toarray(colorType=skia.kRGBA_8888_ColorType, alphaType=skia.kUnpremul_AlphaType)) if False else un(s.surface.toarray(colorType=skia.kRGBA_8888_ColorType)), 'RGBA')


def un(a):
    a = np.array(a).astype(np.float32); al = a[..., 3:4]; a[..., :3] = np.where(al > 0, a[..., :3] * 255 / np.maximum(al, 1), 0); return np.clip(a, 0, 255).astype(np.uint8)


# ---- Icons, 128 by 128 --------------------------------------------------------------------------------------------------------------------------

def music(s): s.bar(46, 60, 9, 76, D); s.bar(94, 50, 9, 76, D); [s.bar(70, 22 + i * 13 + 0, 58, 11, c, 2, -11) for i, c in enumerate((D, O))]; [s.bar(34, 92 + i * 9, 36 - abs(i - 1) * 8, 8, c) for i, c in enumerate((R, D, R))]; [s.bar(82, 82 + i * 9, 36 - abs(i - 1) * 8, 8, c) for i, c in enumerate((R, D, R))]
def letter(s): s.pile(64, 32, [(104, N), (104, B), (104, l), (104, B), (104, l), (104, B), (104, N)], 10); s.line([(14, 34), (64, 76), (114, 34)], 9, K); s.disc(64, 76, 12, R)
def glasses(s): [s.ring(x, 66, 22, 11, K) for x in (34, 94)]; [s.bar(x, 58 + i * 9, 26 - abs(i - 1) * 4, 7, c) for x in (34, 94) for i, c in enumerate((T, B, T))]; s.bar(64, 62, 14, 9, K); s.line([(12, 60), (4, 40)], 8, K); s.line([(116, 60), (124, 40)], 8, K)
def sea(s):
    s.disc(86, 36, 20, O); s.disc(86, 36, 11, Y)
    for i, c in enumerate((T, B, N, P)):
        y = 58 + i * 16; p = skia.Path(); p.moveTo(8, y); [p.quadTo(8 + 28 * j + 14, y + (-15 if j % 2 == 0 else 15), 8 + 28 * (j + 1), y) for j in range(4)]; s.c.drawPath(p, skia.Paint(AntiAlias=True, Style=skia.Paint.kStroke_Style, StrokeWidth=13, Color=col(c)))
def ring(s): s.ring(64, 80, 30, 9, O); s.ring(64, 80, 39, 7, Y); s.pile(64, 6, [(30, T), (46, B), (30, T), (14, B)], 9)
def dance(s):
    for dx, c, d in ((-26, D, S), (28, P, L)): s.line([(64 + dx, 30), (64 + dx, 90), (64 + dx + 22, 90)], 15, c, 10); s.line([(64 + dx - 10, 30), (64 + dx - 10, 82)], 5, d); s.bar(64 + dx + 8, 104, 44, 11, d); 
    [s.bar(20 + i * 30, 14 + (i % 2) * 5, 14, 7, O, 2, -40 + i * 26) for i in range(4)]
def bus(s): s.pile(62, 16, [(80, R), (92, O), (96, Y), (96, K), (96, K), (96, W), (96, R), (96, K), (96, K), (96, R)], 9); [s.bar(x, 48, 15, 15, T, 3) for x in (28, 50, 72, 94)]; [s.bar(x, 84, 15, 15, T, 3) for x in (28, 50, 72, 94)]; [(s.disc(x, 110, 13, K), s.disc(x, 110, 6, Y)) for x in (36, 90)]
def pencil(s): [s.line([(98 - i * 7 + 10, 14 + 0 + i * 7 - 2), (38 - i * 7 + 10, 74 + i * 7 - 2)], 9, c) for i, c in enumerate((O, Y, O))]; s.poly([(26, 82), (54, 104), (14, 116)], SKIN); s.poly([(20, 100), (30, 108), (12, 118)], K); s.line([(88, 8), (112, 32)], 12, S)
def baby(s): s.pile(64, 26, [(44, S), (64, SKIN), (70, SKIN), (62, SKIN), (84, B), (92, W), (92, B), (84, W), (62, B)], 10); [s.bar(x, 50, 9, 4, K) for x in (52, 76)]; s.bar(64, 60, 14, 5, D)
def home(s): [s.line([(14 + i * 13, 64), (64, 16 + i * 13), (114 - i * 13, 64)], 11, c) for i, c in enumerate((R, O, R))]; s.pile(64, 66, [(84, Y), (84, W), (84, Y), (84, W), (84, Y)], 10); s.bar(64, 96, 22, 40, N)
def road(s): [s.line([(16 + i * 15, 118), (16 + i * 15, 76), (58 + i * 15, 48), (58 + i * 15, 8)], 13, c, 26) for i, c in enumerate((K, Y, W, Y, K))]; [s.line([(46, 118), (46, 76), (88, 48), (88, 8)], 13, W, 26)]
def storm(s): s.pile(64, 14, [(50, l, 8), (84, e, 4), (108, P), (100, e, -2)], 13); s.poly([(70, 66), (44, 96), (62, 96), (50, 122), (88, 86), (68, 86), (84, 66)], Y); [s.bar(x, 88, 6, 28, B, 2, 14) for x in (24, 106)]
def food(s): s.pile(64, 34, [(64, O), (92, n), (104, O), (108, W), (108, G), (104, O), (90, n)], 10); [s.bar(44 + i * 20, 18, 6, 20, l, 3, 12) for i in range(3)]
def brother(s):
    for x, c, d in ((36, N, B), (92, R, Y)): s.pile(x, 22, [(28, d), (44, c), (50, d), (50, SKIN), (50, SKIN), (46, n), (42, b), (28, n)], 11); [s.bar(x + q, 60, 6, 11, K) for q in (-11, 11)]
def go(s): s.line([(18, 64), (92, 64)], 20, G); s.line([(66, 26), (106, 64), (66, 102)], 18, G)
def clock(s): s.disc(64, 64, 54, O); s.disc(64, 64, 43, W); s.disc(64, 64, 32, Y); s.disc(64, 64, 21, W); s.line([(64, 64), (64, 30)], 10, K); s.line([(64, 64), (90, 74)], 10, K); s.disc(64, 64, 8, R)
def moon(s):
    for i in range(11): y = -50 + i * 10 + 0; q = math.sqrt(max(0, 54 ** 2 - (y - 0) ** 2)); a = -q; z = min(q, 26 - math.sqrt(max(0, 46 ** 2 - (y + 8) ** 2))); z = max(a + 8, z); s.bar(74 + (a + z) / 2, 64 + y, z - a, 8.4, Y if i % 2 == 0 else O)
    s.bar(100, 38, 20, 5, P); s.bar(100, 38, 5, 20, P); s.bar(92, 82, 14, 5, P); s.bar(92, 82, 5, 14, P)
def hand_(s): [s.bar(36 + i * 18, 46 + [8, 0, 2, 12][i], 14, 62, SKIN, 7) for i in range(4)]; s.pile(63, 74, [(70, SKIN), (70, '#d8925a'), (66, SKIN), (54, '#d8925a')], 11); s.bar(104, 80, 14, 44, SKIN, 7, 34); s.bar(63, 122, 54, 9, T)
def cold(s):
    for i in range(3): s.bar(64, 64, 108, 11, B, 3, i * 60)
    for i in range(6): s.c.save(); s.c.translate(64, 64); s.c.rotate(i * 60); s.line([(34, -17), (52, 0), (34, 17)], 8, T); s.c.restore()
    
def lamp(s): s.pile(64, 12, [(40, U), (60, T), (80, U), (96, T)], 11); [s.bar(64, 64 + i * 12, 60 - i * 14, 9, c) for i, c in enumerate((Y, O, Y))]; s.bar(64, 106, 10, 32, K); s.bar(64, 120, 50, 9, K)
def child(s): s.pile(64, 20, [(50, O), (66, R), (76, O), (72, SKIN), (72, SKIN), (118, R), (66, SKIN), (124, O), (54, SKIN)], 10.5); [s.bar(x, 58, 8, 14, K) for x in (50, 78)]; s.bar(64, 90, 24, 6, K)
def punch_(s): s.line([(18, 24), (52, 78), (100, 92)], 15, e, 20); s.line([(42, 8), (62, 62), (106, 74)], 15, K, 20); s.disc(56, 72, 10, Y); s.pile(100, 84, [(38, R), (38, Y), (38, R)], 11)
def sleep(s):
    for x, y, r, w, c in ((22, 60, 40, 11, P), (60, 34, 30, 9, L), (92, 14, 22, 7, P)): s.bar(x + r / 2, y, r, w, c, 1); s.bar(x + r / 2, y + r, r, w, c, 1); s.line([(x + r - 3, y), (x + 3, y + r)], w, c)
def ear(s): s.ring(62, 54, 42, 13, SKIN, 150, 240); s.ring(62, 54, 24, 11, '#d8925a', 170, 230); s.line([(100, 72), (76, 96), (66, 118), (46, 112)], 13, SKIN, 14); [s.ring(112, 50, 14 + i * 0, 6, D, -40, 80) for i in range(1)]; s.ring(100, 50, 40, 6, D, -28, 56) if False else None


ICONS = dict(clock=clock, moon=moon, hand=hand_, cold=cold, lamp=lamp, child=child, punch=punch_, sleep=sleep, ear=ear, music=music, letter=letter, glasses=glasses, sea=sea, ring=ring, dance=dance, bus=bus, pencil=pencil, baby=baby, home=home, road=road, storm=storm, food=food, brother=brother, go=go)


# ---- Things ---------------------------------------------------------------------------------------------------------------------------------------

def shoe(s): s.pile(78, 30, [(70, D, -10), (76, S, -8), (84, D, -4), (128, S, 18), (146, D, 26), (150, K, 28)], 13); s.bar(30, 116, 14, 26, K); s.bar(128, 74, 26, 10, Y)
def trumpet(s): [s.bar(96, 62 + i * 10, 160, 8.4, c) for i, c in enumerate((Y, O, Y))]; [s.bar(178 + i * 10, 72, 8.4, 34 + i * 20, c) for i, c in enumerate((O, Y, O, Y))]; [(s.bar(76 + i * 24, 50, 9, 26, O), s.bar(76 + i * 24, 34, 18, 9, Y)) for i in range(3)]; s.line([(56, 80), (56, 112), (140, 112), (140, 80)], 9, O, 16); s.bar(14, 72, 11, 30, Y)
def postbag(s): s.ring(100, 62, 48, 12, b, 180, 180); s.pile(100, 58, [(150, n), (160, b), (164, n), (164, Y), (160, n), (156, b), (146, n), (130, b)], 14); s.bar(100, 107, 26, 30, K); [s.bar(80 + i * 26, 46, 36, 30, c, 2, -8 + i * 14) for i, c in enumerate((W, S))]
def blanket(s): s.pile(100, 36, [(150, B), (160, W), (164, S), (166, W), (164, B), (160, W), (150, S), (140, W)], 14); [s.bar(38 + i * 18, 152, 6, 10, W) for i in range(8)]
def parcel(s): s.pile(100, 38, [(160, n), (160, '#c98a4e'), (160, n), (160, '#c98a4e'), (160, n), (160, '#c98a4e'), (160, n), (160, '#c98a4e'), (160, n)], 13.5); s.bar(100, 99, 12, 124, W); s.bar(100, 92, 162, 12, W); s.ring(82, 26, 15, 8, W); s.ring(118, 26, 15, 8, W)
def suitcase(s): s.line([(84, 44), (84, 16), (146, 16), (146, 44)], 11, K, 10); s.pile(115, 42, [(190, n), (200, b), (204, n), (204, b), (204, n), (204, b), (204, n), (204, b), (200, n)], 15); [s.bar(x, 109, 13, 136, Y) for x in (56, 174)]; s.disc(115, 108, 27, Y); s.text('J', 115, 124, 44, K)
def photo(s): s.bar(100, 85, 168, 142, K, 6, -4); s.bar(100, 85, 154, 128, W, 3, -4); s.bar(100, 80, 130, 100, Y, 2, -4); s.pile(78, 48, [(26, n), (32, SKIN), (32, SKIN), (40, D), (44, W), (46, D)], 13); s.pile(124, 52, [(30, N), (30, SKIN), (30, SKIN), (42, B), (44, N), (46, B)], 13)
def pattern(s): s.bar(95, 85, 150, 138, W, 4, 3); [s.bar(38 + i * 16, 32 + j * 16, 13, 13, c, 2) for i in range(8) for j in range(8) for c in [R if (i + j) % 4 == 0 or i == 7 - j else l if (i + j) % 2 else S]]
def lunch(s): s.pile(110, 34, [(90, G), (130, R), (170, W), (184, R), (190, W), (186, R), (176, W), (150, R)], 14); s.line([(70, 34), (104, 20), (150, 34)], 12, R); s.bar(110, 28, 30, 20, O)
def nightcap(s): s.pile(96, 26, [(60, W, 34), (84, P, 22), (100, W, 14), (114, P, 6), (124, W, 2), (130, P)], 14); s.bar(94, 124, 156, 26, W, 13); s.line([(150, 36), (186, 44), (190, 84)], 14, P, 14); s.disc(190, 96, 19, S)


# ---- Tickets, buttons, tools --------------------------------------------------------------------------------------------------------------------------

def tail(s): s.poly([(10, 0), (80, 0), (28, 76)], K); s.poly([(20, 0), (70, 0), (32, 58)], W)
def cutout(s, x, y, r): s.c.drawCircle(x, y, r, skia.Paint(AntiAlias=True, BlendMode=skia.BlendMode.kClear))
def ticket(s): s.bar(55, 75, 98, 138, K, 9); s.bar(55, 75, 88, 128, W, 6); [s.bar(55, y, 76, 8, '#c9c2cf', 2) for y in (22, 34, 116, 128)]; cutout(s, 6, 75, 11); cutout(s, 104, 75, 11)
def hole(s): s.disc(20, 20, 14, K)
def slot(s): s.bar(55, 75, 98, 138, K, 9); [s.bar(55, 22 + i * 13.3, 84, 11.6, '#3a3262' if i % 2 == 0 else '#2f2852', 2) for i in range(9)]; cutout(s, 6, 75, 11); cutout(s, 104, 75, 11)
def punch(s):
    for f in (-1, 1): s.line([(115 + f * 78, 30), (115 + f * 56, 130), (115 + f * 4, 206)], 32, K, 60); s.line([(115 + f * 78, 36), (115 + f * 56, 130), (115 + f * 4, 206)], 10, R, 60); s.line([(115 + f * 66, 34), (115 + f * 45, 126), (115 - f * 2, 200)], 9, O, 60)
    s.disc(115, 164, 18, K); s.disc(115, 164, 10, Y); s.bar(115, 224, 48, 46, K, 7); s.pile(115, 208, [(36, Y), (36, O), (36, R)], 11)
def button(draw, c=W, ink=K):
    def f(s): s.disc(75, 80, 62, K); s.disc(75, 75, 61, K); s.disc(75, 75, 55, c); s.c.save(); q = skia.Path(); q.addCircle(75, 75, 55); s.c.clipPath(q, True); s.bar(75, 118, 120, 8, O if c == W else Y, 0); s.bar(75, 127, 120, 8, R if c == W else O, 0); s.c.restore(); s.c.translate(0, -5); draw(s, ink); s.c.translate(0, 5)
    return f
def d_back(s, k): s.line([(90, 48), (60, 75), (90, 102)], 15, k)
def d_next(s, k): s.line([(62, 48), (92, 75), (62, 102)], 15, k)
def d_pause(s, k): s.bar(61, 75, 15, 54, k); s.bar(89, 75, 15, 54, k)
def d_sound(s, k): [s.bar(46 + i * 10, 75, 8.4, 20 + max(0, i - 1) * 16, k, 1) for i in range(4)]; s.ring(80, 75, 14, 7, k, -45, 90); s.ring(80, 75, 28, 7, k, -45, 90)
def d_music(s, k): s.bar(62, 72, 7, 46, k); s.bar(96, 66, 7, 46, k); s.bar(79, 48, 40, 11, k, 1, -10); s.bar(54, 95, 24, 15, k, 7); s.bar(88, 89, 24, 15, k, 7)
def d_coach(s, k): s.pile(75, 38, [(52, B), (66, N), (62, R), (74, K, 8), (56, SKIN), (56, SKIN), (62, W), (44, SKIN)], 9); [s.bar(x, 78, 6, 9, K) for x in (68, 88)]
def d_cards(s, k): s.bar(66, 78, 60, 44, D, 3, -14); s.bar(84, 74, 62, 46, k, 3, 6); s.bar(84, 74, 52, 36, W, 2, 6); s.bar(96, 68, 14, 14, R, 1, 6); [s.bar(76, 70 + i * 9, 20, 5, B, 1, 6) for i in range(3)]
def d_close(s, k): s.line([(54, 54), (96, 96)], 15, k); s.line([(96, 54), (54, 96)], 15, k)
def d_again(s, k): s.ring(75, 77, 26, 13, k, -30, 300); s.poly([(78, 34), (78, 70), (108, 52)], k)
def slash(s): s.line([(36, 36), (114, 114)], 20, K); s.line([(38, 38), (112, 112)], 11, R)
def horn(s): [s.bar(54, 66 + i * 14, [58, 80, 88, 88, 80, 58][i], 12.4, c, 6) for i, c in enumerate((K, '#3a3262', K, '#3a3262', K, '#3a3262'))]; [s.bar(108 + i * 13, 102, 11, 22 + (i > 7) * (i - 7) ** 2 * 4.4, c, 2) for i, c in enumerate([Y, O] * 7 + [Y])]; s.bar(304, 102, 12, 178, R)
def gas(s): [s.bar(130, 26 + i * 25, 150 + i * 9, 22, c, 5) for i, c in enumerate((K, R, O, Y, O, R, K))]
def finger(s):
    for w, c in ((14, K), (0, '#ffd3b0')): s.line([(64, 34), (64, 130)], 32 + w, c, 0, True); [s.line([(64 + i * 28, 96 + i * 5), (64 + i * 28, 140)], 27 + w, c, 0, True) for i in (1, 2, 3)]; s.line([(28, 112), (54, 156)], 27 + w, c, 0, True); s.c.drawRoundRect(skia.Rect(46 - w / 2, 120 - w / 2, 164 + w / 2, 180 + w / 2), 26, 26, skia.Paint(AntiAlias=True, Color=col(c)))
    [s.bar(106, 184 + i * 11, 92 - i * 2, 9.4, c) for i, c in enumerate((B, W))]
def dot(s): s.disc(20, 20, 14, '#ffffff')
def dash(s): s.bar(60, 15, 100, 14, '#ffffff', 3)
def square(s): s.bar(16, 16, 40, 40, '#ffffff', 0)
def glow(s): [s.disc(128, 128, 120 - i * 26, c) for i, c in ()]
def bubble(s): s.bar(75, 78, 128, 126, K, 42); s.bar(75, 74, 122, 120, K, 40); s.bar(75, 74, 110, 108, '#ffffff', 34)
def crank(s): [s.disc(210, 210, 180 - i * 26, c) for i, c in enumerate((K, R, O, Y, K))]; [s.disc(210 + 128 * math.cos(i * math.pi / 4), 210 + 128 * math.sin(i * math.pi / 4), 12, W) for i in range(8)]
def handle(s): [s.bar(210 + (i - 1) * 14, 138, 12.4, 160, c) for i, c in enumerate((l, W, l))]; s.disc(210, 210, 32, K); s.disc(210, 210, 20, Y); s.disc(210, 60, 44, K); s.disc(210, 60, 35, B); s.disc(210, 60, 21, T); s.disc(210, 60, 9, B)
def rope(s): [s.bar(i * 24 + 12, 35, 14, 40, c, 4, 28) for i, c in [(i, (Y, O, W, O)[i % 4]) for i in range(-1, 21)]]
def chalk(d):
    def f(s): d(s)
    return f
CH = '#f3efe6'
def c1(s): s.line([(120, 115), (470, 115)], 17, CH); s.line([(400, 54), (470, 115), (400, 176)], 17, CH)
def c2(s): s.line([(230, 115), (520, 115)], 17, CH); s.line([(456, 60), (520, 115), (456, 170)], 17, CH); s.line([(168, 48), (168, 150), (150, 176), (112, 170), (104, 146)], 17, CH, 16); s.line([(130, 52), (186, 52)], 15, CH)
def words(s, t, y, z): s.text(t, 310, y, z, CH)
def c3(s): words(s, 'OUT AT LAST.', 74, 72); words(s, 'TELL THE BOY', 146, 66); words(s, 'HE WAS RIGHT.', 216, 66)
def c4(s): words(s, 'THANK YOU, J.', 134, 78)
def c5(s): s.line([(310, 214), (196, 110), (200, 44), (262, 26), (310, 66), (358, 26), (420, 44), (424, 110), (310, 214)], 12, CH); words(s, 'R + B', 134, 60)
def c6(s): words(s, 'COME BACK', 104, 80); words(s, 'SOON', 194, 80)
def stamp(s): s.bar(65, 75, 112, 132, W, 2); [cutout(s, 9 + i * 14, y, 5) for i in range(9) for y in (9, 141)]; [cutout(s, x, 9 + i * 14.7, 5) for i in range(10) for x in (9, 121)]; s.pile(65, 24, [(84, T), (84, B), (84, T), (84, R), (84, W), (84, R), (84, Y)], 14); [(s.disc(x, 122, 9, K), s.disc(x, 122, 4, Y)) for x in (42, 88)]
def postmark(s): s.ring(56, 60, 44, 7, P); s.text('LATE', 56, 70, 30, P); [s.bar(148, 34 + i * 17, 88, 6, P, 3) for i in range(4)]
def rack(s): s.bar(540, 50, 1100, 12, O, 0); s.bar(540, 64, 1100, 12, R, 0); s.bar(540, 78, 1100, 12, K, 0)


THINGS = {'shoe': (190, 150), 'trumpet': (230, 150), 'postbag': (200, 180), 'blanket': (200, 160), 'parcel': (200, 180), 'suitcase': (230, 190), 'photo': (200, 170), 'pattern': (190, 170), 'lunch': (220, 160), 'nightcap': (230, 170), 'tail': (90, 80), 'ticket': (110, 150), 'hole': (40, 40), 'slot': (110, 150), 'punch': (230, 260), 'slash': (150, 150), 'horn': (330, 200), 'gas': (260, 200), 'finger': (180, 210), 'dot': (40, 40), 'dash': (120, 30), 'square': (32, 32), 'bubble': (150, 150), 'crank': (420, 420), 'handle': (420, 420), 'rope': (480, 70), 'stamp': (130, 150), 'postmark': (200, 120), 'rack': (1080, 120)}


# ---- Lettering: every capital is one ribbon with a stripe inside -------------------------------------------------------------------------------------

F = {'A': ['0,6 0,2 2,0 4,2 4,6', '0,4 4,4'], 'B': ['0,3 3,3 4,2 4,0.9 3,0 0,0 0,6 3.2,6 4,5 4,4 3,3'], 'C': ['4,1.4 4,0 0,0 0,6 4,6 4,4.6'], 'D': ['0,0 4,0 4,6 0,6 0,-.5'], 'E': ['4,0 0,0 0,6 4,6', '0,3 3.2,3'], 'F': ['4,0 0,0 0,6.5', '0,3 3.2,3'], 'G': ['4,1.4 4,0 0,0 0,6 4,6 4,3.2 2,3.2'], 'H': ['0,-.5 0,6.5', '4,-.5 4,6.5', '0,3 4,3'], 'I': ['0,-.5 0,6.5'], 'J': ['3.4,-.5 3.4,6 0,6 0,4.4'], 'K': ['0,-.5 0,6.5', '4,-.5 4,1.4 0.6,3.1 4,4.6 4,6.5'], 'L': ['0,-.5 0,6 3.8,6'], 'M': ['0,6.5 0,0 2.6,0 2.6,4.4', '2.6,0 5.2,0 5.2,6.5'], 'N': ['0,6.5 0,-.5', '0,.3 4,5.7', '4,6.5 4,-.5'], 'O': ['2,0 4,0 4,6 0,6 0,0 2.1,0'], 'P': ['0,6.5 0,0 4,0 4,3.4 0,3.4'], 'Q': ['2,0 4,0 4,6 0,6 0,0 2.1,0', '2.6,4.4 4.4,6.9'], 'R': ['0,6.5 0,0 4,0 4,3.2 0.4,3.2', '1.8,3.2 4,4.6 4,6.5'], 'S': ['4,1.3 4,0 0,0 0,3 4,3 4,6 0,6 0,4.7'], 'T': ['-.4,0 4.4,0', '2,0 2,6.5'], 'U': ['0,-.5 0,6 4,6 4,-.5'], 'V': ['0,-.5 0,3.6 2,6 4,3.6 4,-.5'], 'W': ['0,-.5 0,6 2.6,6 2.6,1.6', '2.6,6 5.2,6 5.2,-.5'], 'X': ['0,-.5 0,1.2 4,4.8 4,6.5', '4,-.5 4,1.2 0,4.8 0,6.5'], 'Y': ['0,-.5 0,3 4,3 4,-.5', '2,3 2,6.5'], 'Z': ['-.4,0 4,0 4,1.4 0,4.6 0,6 4.4,6'],
     '0': ['2,0 4,0 4,6 0,6 0,0 2.1,0'], '1': ['0,1 1.4,0 1.4,6.5'], '2': ['0,1.4 0,0 4,0 4,2.6 0,4.2 0,6 4.4,6'], '3': ['0,0 4,0 4,3 1,3 4,3 4,6 0,6'], '4': ['3.2,6.5 3.2,0 0,3.4 0,4.4 4.4,4.4'], '5': ['4.2,0 0,0 0,2.6 4,2.6 4,6 -.2,6'], '6': ['4,0 0,0 0,6 4,6 4,2.9 0,2.9'], '7': ['-.4,0 4,0 4,1.4 1.6,4 1.6,6.5'], '8': ['2,3 4,3 4,0 0,0 0,6 4,6 4,3 0,3'], '9': ['4,3.1 0,3.1 0,0 4,0 4,6 0,6'],
     '-': ['0,3.2 2.6,3.2'], '+': ['0,3.2 3,3.2', '1.5,1.7 1.5,4.7'], '/': ['0,6.4 2.6,-.4'], '?': ['0,1.4 0,0 4,0 4,3 2,3 2,4.6'], '(': ['1.4,-.5 0,1 0,5 1.4,6.5'], ')': ['0,-.5 1.4,1 1.4,5 0,6.5']}
DOTS = {'.': [(0, 6)], ',': [(0, 6), (-.25, 6.7)], '!': [(0, 6)], ':': [(0, 2), (0, 5.4)], "’": [(0, 0), (-.25, .7)], '…': [(0, 6), (1.6, 6), (3.2, 6)], '?': [(2, 6)], '“': [(0, 0), (1.5, 0)], '”': [(0, 0), (1.5, 0)]}
F['!'] = ['0,-.5 0,4']


def title(c, ch, x, y, z):
    """Draws a capital with its base line at y; gives its width. z is how high it is."""
    u = z / 7.1; t = 1.42 * u; o = t * .5; x += o; far = 0
    q = ch.upper()
    for l in F.get(q, []):
        pts = [tuple(float(v) for v in w.split(',')) for w in l.split()]
        p = skia.Path(); P0 = [(x + a * u, y - z + o + v * u) for a, v in pts]; far = max(far, max(a for a, v in pts)); p.moveTo(*P0[0])
        for i in range(1, len(P0) - 1): p.arcTo(skia.Point(*P0[i]), skia.Point(*P0[i + 1]), 1.05 * u)
        p.lineTo(*P0[-1])
        c.drawPath(p, skia.Paint(AntiAlias=True, Style=skia.Paint.kStroke_Style, StrokeWidth=t, Color=0xffffffff))
    for a, v in DOTS.get(q, []): c.drawRoundRect(skia.Rect(x + a * u - o, y - z + v * u, x + a * u + o, y - z + v * u + t), 2, 2, skia.Paint(AntiAlias=True, Color=0xffffffff)); far = max(far, a)
    return far * u + t


def font():
    d = HERE + '/fonts/'; chars = [chr(c) for c in range(32, 127)] + list('’“”…é×'); out = []
    s = skia.Surface.MakeRaster(skia.ImageInfo.Make(1024, 1024, skia.kRGBA_8888_ColorType, skia.kPremul_AlphaType)); c = s.getCanvas(); x, y, h = 4, 4, 0
    for i, (f, z) in enumerate((('andika-latin-400-normal', 58), ('andika-latin-700-normal', 58), (None, 76))):
        t = f and skia.Font(skia.Typeface.MakeFromFile(d + f + '.ttf'), z)
        if t: t.setEdging(skia.Font.Edging.kAntiAlias); t.setSubpixel(True)
        for ch in chars:
            if t:
                g = t.textToGlyphs(ch); b = t.getBounds(g)[0]; w = t.getWidths(g)[0]; a, e = int(np.floor(b.left())) - 2, int(np.floor(b.top())) - 2; w_, h_ = int(np.ceil(b.right())) + 2 - a, int(np.ceil(b.bottom())) + 2 - e
            else:
                if ch.upper() not in F and ch.upper() not in DOTS and ch != ' ': continue
                if ch.islower(): continue
                a, e, w_, h_ = -4, -58, 62, 72
            if x + w_ + 4 > 1024: x, y, h = 4, y + h + 4, 0
            if t: c.drawString(ch, x - a, y - e, t, skia.Paint(AntiAlias=True, Color=0xffffffff))
            elif ch == ' ': w, w_ = 22, 4
            else: w = title(c, ch, x - a, y - e, 54); w_ = int(w + 10); w += 7
            for q in ([ch] if t or not ch.isupper() else [ch, ch.lower()]): out.append('%d %d %d %d %d %d %d %d %.2f' % (i, ord(q), x, y, w_, h_, a, e, w))
            x += w_ + 4; h = max(h, h_)
    print('font', y + h); Image.fromarray(np.array(s.toarray())[:, :, 3]).convert('RGB').save(OUT + '/font.png'); open(OUT + '/font.txt', 'w').write('\n'.join(out))


# ---- One sheet ----------------------------------------------------------------------------------------------------------------------------------

def pack(items, width, name):
    todo = sorted(items.items(), key=lambda q: -q[1].size[1]); x = y = 2; h = 0; out = []; big = Image.new('RGBA', (width, 4096))
    for k, im in todo:
        z = im.getchannel('A').getbbox() or (0, 0, 1, 1); z = (max(0, z[0] - 1), max(0, z[1] - 1), min(im.width, z[2] + 1), min(im.height, z[3] + 1)); q = im.crop(z)
        if x + q.width + 3 > width: x, y, h = 2, y + h + 3, 0
        big.paste(q, (x, y)); out.append('%s %d %d %d %d %d %d %d %d' % (k, x, y, q.width, q.height, z[0], z[1], im.width, im.height)); x += q.width + 3; h = max(h, q.height)
    big = big.crop((0, 0, width, y + h + 2)); a = np.array(big)
    # Colour reaches a little beyond the edges, so that nothing dark shows there.
    from scipy.ndimage import distance_transform_edt as near
    i = near(a[..., 3] < 8, return_distances=False, return_indices=True); a[..., :3] = a[..., :3][i[0], i[1]]
    Image.fromarray(a[..., :3]).save(OUT + '/' + name + '.jpg', quality=93, subsampling=0); Image.fromarray(a[..., 3]).convert('L').save(OUT + '/' + name + '.png'); open(OUT + '/' + name + '.txt', 'w').write('\n'.join(out) + '\n'); print(name, big.size)


def everything():
    it = {}
    for k, z in THINGS.items(): s = Sheet(*z); globals()[k](s); it[k] = s.image()
    for k, f in ICONS.items(): s = Sheet(128, 128, 1.25); f(s); it['i_' + k] = s.image()
    for k, f in (('back', d_back), ('pause', d_pause), ('sound', d_sound), ('music', d_music), ('coach', d_coach), ('cards', d_cards), ('close', d_close), ('again', d_again)): s = Sheet(150, 150); button(f)(s); it['b_' + k] = s.image()
    s = Sheet(150, 150); button(d_next, R, W)(s); it['b_next'] = s.image()
    for i, f in enumerate((c1, c2, c3, c4, c5, c6)): s = Sheet(620, 230); f(s); it['chalk%d' % (i + 1)] = s.image()
    return it


if __name__ == '__main__':
    it = everything(); pack(it, 2048, 'parts'); font()
    if len(sys.argv) > 1:
        o = Image.new('RGB', (1500, 1500), (150, 140, 170)); x = y = h = 0
        for n_, im in it.items():
            if im.width > 500: im = im.resize((im.width // 3, im.height // 3), 1)
            if x + im.width > 1500: x, y, h = 0, y + h, 0
            o.paste(im, (x, y), im); x += im.width; h = max(h, im.height)
        o.save(sys.argv[1], quality=88)
