"""The pages between the nights: story.py OUT [name ...]. Each is 360 by 470 house units."""
import sys, os
from multiprocessing import Pool
from things import *
from people import *
from frames import dog, bed_
from house import *
from PIL import Image
W, G = 360, 452

def back(s, d=.5, seed=1, top=14, night=True):
    """One big wet wash with a loose edge, darker towards the top."""
    g = np.random.default_rng(seed); q = [(18, top + 10), (90, top), (190, top + 6), (300, top - 2), (344, top + 14), (350, 120), (342, 230), (350, 340), (340, G + 6), (240, G + 12), (120, G + 7), (16, G + 12), (10, 330), (18, 210), (9, 110)]
    z = blob([(x + g.normal(0, 3), y + g.normal(0, 3)) for x, y in q]); s.paper(z, 0); s.frame = s.A.copy(); s.wash(z, d, pool=1.0, wob=2.5, edge=.7, fade=(0, 0, 40, 460, 1.3, .55) if night else (0, 0, 0, 460, .6, 1))
def ground(s, y=G, d=.5, planks=True):
    z = blob([(16, y), (90, y - 2), (180, y), (270, y - 1), (345, y), (338, y + 14), (240, y + 17), (120, y + 15), (22, y + 16)]); s.wash(z, d, wob=1.4); s.pen([(14, y), (120, y - 1), (240, y + 1), (346, y)], 2.2)
    if planks: s.pen([[(x, y + 1), (x - 5, y + 12)] for x in range(40, 340, 44)], 1)
def light(s, x, y, r, a=.5): s.wash(oval(x, y, r, r, lop=.08, seed=abs(int(x))), a, edge=0, soft=r * .24, yellow=True, pool=.6)
def P(s, who, x, y=G, k=1.0, flip=False, **o): person(s, who, Pose(**o), x, y, k, flip)
def notes(s, pts, k=1.0, yellow=True):
    for i, (x, y) in enumerate(pts):
        s.push(x, y, .15 * (-1) ** i, k); s.fill(poly(oval(0, 0, 6, 4.4, -.3))); s.pen([(5, -1), (5, -26)], 2.2)
        if i % 3 == 0: s.pen([(5, -26), (13, -20), (12, -12)], 2.2)
        if i % 3 == 1: s.fill(poly(oval(20, -4, 6, 4.4, -.3))); s.pen([(25, -5), (25, -30)], 2.2); s.pen([(5, -26), (25, -30)], 4.4)
        if yellow: s.wash(oval(6, -10, 17, 20, lop=.12, seed=i), .8, yellow=True, wob=1.6)
        s.pop()
def organ(s, x, y, k=1.0, made=True, lid=False, play=False):
    """Mr. Bell's organ. Made: with everything that went missing in it, the bathtub as its wind chest."""
    s.push(x, y, 0, k)
    pipes = [(-88, 130), (-70, 158), (-52, 184), (-34, 206), (-14, 222), (8, 214), (28, 194), (46, 168), (64, 144), (82, 120)]
    for i, (px, h) in enumerate(pipes):
        w = 8.2 - abs(i - 4.5) * .35; box(s, px - w, -92 - h, px + w, -88, .25 + .2 * (i % 2), 1.7, pool=.8); s.wash(rect(px - w + 1, -92 - h, px - w + 5, -90), .35, edge=0, soft=1)
        q = [(px - w, -118), (px, -132), (px + w, -118), (px, -112)]; s.fill(blob(q)); s.pen([(px - w, -92 - h), (px, -96 - h), (px + w, -92 - h)], 2)
        if play: light(s, px, -104 - h, 15, .8)
    box(s, -102, -94, 98, -76, .75, 2)
    if made:
        s.push(-5, 0, 0, 1.75); THINGS['bathtub'](s); s.pop()
        for n, a, b, r, q in (('wheel', -122, -20, 0, .95), ('horn', 118, -92, .35, 1.0), ('bottle', 110, -2, 0, .8), ('funnel', 82, -212, 0, .75), ('umbrella', 126, -186, .3, .7), ('kettle', -112, -94, 0, .7)): s.push(a, b, r, q); THINGS[n](s); s.pop()
        s.pen([(104, -100), (112, -150), (126, -186)], 3)
    else: box(s, -96, -76, 92, 0, .6, 2, pool=.9); s.pen([[(-60, -66), (-60, -8)], [(56, -66), (56, -8)], [(-60, -66), (56, -66)], [(-60, -8), (56, -8)]], 1.2, smooth=False)
    box(s, -74, -66, 70, -54, .1, 2) if not lid else box(s, -80, -72, 76, -50, 1.0, 2)
    if not lid: s.pen([[(u, -65), (u, -55)] for u in range(-68, 68, 7)], 1); [s.fill(poly(rect(u, -65, u + 3.4, -59))) for u in range(-64, 64, 14)]
    s.pop()
def stool(s, x, y=G): box(s, x - 18, y - 44, x + 18, y - 37, .8, 1.7); s.pen([[(x - 13, y - 37), (x - 16, y)], [(x + 13, y - 37), (x + 16, y)]], 3.4)
def seated(s, x, y=G, k=1.0, eye='shut', flip=False, mouth='flat', hands=(46, 34)):
    """Mr. Bell on the stool, drawn as a walker cut at the hem, legs bent."""
    s.push(x, y, 0, -k if flip else k, k); c = WHO['bell']
    for d, o in ((.3, 5), (0, 0)):
        p = s.stroke_path([(-4, -46), (30 + o, -48), (30 + o, -4)], 10, taper=0); s.paper(p, .8); s.wash(p, .12 + d); s.pen([[(0, -53), (28 + o, -54), (36 + o, -46), (35 + o, -8)], [(26 + o, -40), (25 + o, -6)]], 1.4)
        f = [(22 + o, -8), (22 + o, 0), (50 + o, 0), (49 + o, -4), (34 + o, -9)]; s.paper(blob(f)); s.wash(blob(f), .12 + d); s.pen(f, 1.4, closed=True)
    b = [(-20, -42), (-24, -70), (-16, -112), (-6, -122), (10, -121), (18, -104), (24, -72), (24, -52), (34, -44), (30, -34), (-14, -32)]
    arm(s, (8, -110), (hands[0] - 4, hands[1] - 4), 10.5, .28, .12, 'bell', .85, far=True, grip=False)
    s.paper(blob(b)); s.wash(blob(b), .28, pool=.8); s.pen(b, 1.7, closed=True); s.pen([[(-22, -66), (0, -62), (23, -66)], [(-10, -106), (-13, -72)], [(6, -108), (10, -72)]], 1.3)
    s.push(6, -138, .06); p = Pose(eye=eye, mouth=mouth); hair(s, 'bell', c, p, True); face(s, 'bell', p, c); hair(s, 'bell', c, p, False); s.pop()
    arm(s, (-4, -110), hands, 10.5, .28, .12, 'bell', .85); s.pop()
def door(s, x, y, w=74, h=150, glow_=False, lock=False, d=.6):
    if glow_: light(s, x + w / 2, y, 70, .9)
    box(s, x - 7, y - h - 7, x + w + 7, y, .25, 1.8); box(s, x, y - h, x + w, y, d, 2, pool=1.0); s.pen([[(x + 10, y - h + 12), (x + w - 10, y - h + 12), (x + w - 10, y - h * .56), (x + 10, y - h * .56), (x + 10, y - h + 12)], [(x + 10, y - h * .48), (x + w - 10, y - h * .48), (x + w - 10, y - 12), (x + 10, y - 12), (x + 10, y - h * .48)]], 1.4, smooth=False)
    z = oval(x + w - 11, y - h * .5, 4, 4); s.paper(z); s.wash(z, .3); s.pen(z, 1.5, closed=True)
    if glow_: z = rect(x + 1, y - 5, x + w - 1, y + 1); s.paper(z); s.wash(z, 1.3, yellow=True); s.wash(rect(x - 9, y + 1, x + w + 14, y + 9), 1.0, yellow=True, wob=2)
    if lock: solid(s, [(x + w - 28, y - h * .42), (x + w - 6, y - h * .42), (x + w - 6, y - h * .30), (x + w - 28, y - h * .30)], .9, smooth=False); s.pen([(x + w - 24, y - h * .42), (x + w - 23, y - h * .50), (x + w - 11, y - h * .50), (x + w - 10, y - h * .42)], 3)
def lantern_(s, x, y, r=60): light(s, x, y + 20, r, .85); s.push(x, y); lantern(s, 1); s.pop()
def moon(s, x, y, r=22): q = oval(x, y, r, r, lop=.03); s.paper(q, 1); s.wash(q, .9, yellow=True); s.pen(q, 1.6, closed=True)
def letter(s, x, y, words, k=1.0, a=-.05):
    s.push(x, y, a, k); q = rect(-92, -58, 92, 58, 1.2, 3); s.paper(q, 1); s.wash(q, .04, edge=.8); s.pen(np.vstack([q, q[:1]]), 2.2, smooth=False)
    f = skia.Font(skia.Typeface.MakeFromFile(os.path.join(os.path.dirname(os.path.abspath(__file__)), 'fonts/patrick-hand.ttf')), 30)
    for i, t in enumerate(words):
        g = f.textToGlyphs(t); x0 = -sum(f.getWidths(g)) / 2; path = skia.Path()
        for c, w in zip(g, f.getWidths(g)):
            o = f.getPath(c)
            if o is not None: o = skia.Path(o); o.offset(x0, (i - (len(words) - 1) / 2) * 36 + 10); path.addPath(o)
            x0 += w
        s.fill(path, 1.9, 0)
    s.pop()

# ---- The pages ---------------------------------------------------------------------------------------------------
def arrive(s):
    back(s, .95, 2); moon(s, 292, 66); b = [(26, G), (26, 120), (120, 40), (214, 120), (214, G)]; s.paper(poly(b)); s.wash(poly(b), .55, pool=1.1); s.pen(b, 2.4, smooth=False); s.pen([(10, 134), (120, 30), (230, 134)], 6, smooth=False)
    for y in (140, 210, 280):
        for x in (46, 100, 154): window(s, x, y, 34, 42, 1.3); 
    for x, y in ((100, 140), (154, 210)): s.paper(rect(x, y, x + 34, y + 42), 0); s.wash(rect(x, y, x + 34, y + 42), .9, yellow=True); s.pen([[(x + 17, y), (x + 17, y + 42)], [(x, y + 19), (x + 34, y + 19)]], 2)
    door(s, 88, G, 62, 96, d=.8); light(s, 119, 345, 34, .7); ground(s, planks=False); P(s, 'porter', 268, k=1.25, flip=True, look=-.18, arm=(8, 48)); s.push(306, G); THINGS['suitcase'](s); s.pop()
def gone(s):
    back(s, .3, 3); window(s, 236, 90, 62, 84, .9); s.push(96, 80, 0, 1.25); picture(s, 1); s.pop(); ground(s)
    z = [(40, G + 3), (70, G - 5), (150, G - 7), (214, G - 4), (238, G + 4), (150, G + 11)]; s.wash(blob(z), 1.0, yellow=True, wob=2); s.pen(z, 1.4, .9, closed=True)
    s.pen([[(52, 374 + (i % 2) * 2), (52, 374)] for i in range(1)], 1); d = [(54, 366), (222, 366), (206, 428), (70, 428)]
    for a, b in zip(d, d[1:] + d[:1]):
        n = 9
        for i in range(n):
            if i % 2 == 0: s.pen([(lerp(a[0], b[0], i / n), lerp(a[1], b[1], i / n)), (lerp(a[0], b[0], (i + .8) / n), lerp(a[1], b[1], (i + .8) / n))], 2.2, 1.0)
    icon_what(s, 138, 398); P(s, 'bell', 296, k=1.42, flip=True, eye='wide', mouth='sad', arm=(26, 40), look=.05); s.push(262, 352, .1, .8); q = [(-14, 0), (14, 0), (16, 54), (-12, 56)]; s.paper(poly(q)); s.wash(poly(q), .1); s.pen(q, 1.8, closed=True, smooth=False); s.wash(rect(-12, 40, 14, 47), .9); s.pop()
def icon_what(s, x, y, k=1.5): s.push(x, y, 0, k); s.pen([(-10, -12), (-5, -21), (6, -21), (11, -11), (4, -2), (0, 7)], 5); s.fill(poly(oval(0, 17, 3.6, 3.6))); s.pop()
def nobody(s):
    back(s, .32, 4); ground(s); g = [('stork', 62, 1.12, False, dict(look=-.3)), ('finn', 126, 1.08, True, dict(look=-.2, eye='shut')), ('ruler', 186, 1.12, False, dict(look=-.35)), ('otto', 246, 1.1, True, dict(look=-.25)), ('rosa', 306, 1.12, False, dict(look=-.3, mouth='o'))]
    for w, x, k, f, o in g: P(s, w, x, G - 26, k, f, **o)
    s.wash(rect(20, G - 30, 340, G - 4), .1, soft=6, edge=0); P(s, 'crumb', 92, G + 4, 1.1, True, look=-.3, eye='shut'); P(s, 'pickle', 176, G + 6, 1.15, False, eye='shut', look=-.1); P(s, 'dot', 262, G + 6, 1.2, True, look=-.4, mouth='o')
def whisper(s):
    back(s, .62, 5); ground(s); window(s, 40, 70, 54, 76); moon(s, 67, 104, 13); hd = WHO['otto']['head']; P(s, 'porter', 176, k=1.32, eye='wide', mouth='o', look=.02)
    P(s, 'rosa', 70, k=1.3, arm=(20, -12), hold=1, eye='wide'); P(s, 'crumb', 288, k=1.3, flip=True, arm=(22, -12), hold=1, eye='wide'); s.push(140, G + 6); P(s, 'dot', 98, 0, 1.25, True, arm=(26, -5), hold=1, mouth='grin'); s.pop(); lantern_(s, 206, 320, 70)
def attic(s):
    back(s, 1.05, 6); door(s, 196, 300, 92, 170, True, True, .8); s.paper(poly([(176, 300), (344, 300), (344, 312), (176, 312)])); box(s, 170, 300, 346, 312, .5, 2)
    for i in range(7): x, y = 170 - 22 * i, 312 + 21 * i; box(s, x - 26, y, x + 4, y + 8, .4, 1.8); s.pen([(x - 24, y + 8), (x - 24, y + 21)], 1.6)
    s.pen([(168, 236), (20, 372)], 5); s.pen([[(150 - 33 * i, 254 + 30 * i), (150 - 33 * i, 318 + 31 * i)] for i in range(4)], 2.2); P(s, 'porter', 92, 396, 1.12, look=-.32, eye='wide', arm=(30, 8), hold=1); lantern_(s, 130, 296, 76); notes(s, [(196, 92), (250, 66), (308, 96)], .8, False)
def feet(s):
    back(s, .8, 7); s.push(150, 90, 0, 1.3); picture(s, 0); s.pop(); door(s, 250, 330, 70, 140); z = blob([(14, 330), (180, 326), (348, 330), (346, G + 12), (12, G + 14)]); s.paper(z); s.wash(z, .3); s.pen([(14, 330), (348, 330)], 2); s.pen([[(180 + (x - 180) * .6, 331), (x, G + 10)] for x in range(-60, 460, 58)], 1)
    for i in range(6):
        x, y = 282 - i * 36, 352 + i * 13; s.push(x, y + (9 if i % 2 else 0), -.35, -1.25 - i * .07, .8 + i * .05); q = [(-14, -4), (-4, -5), (6, -7), (13, -4), (12, 4), (4, 5), (-6, 3), (-14, 4)]; s.wash(blob(q), 1.5, yellow=True); s.wash(blob(q), .9); [s.fill(poly(oval(17, -6 + 3.2 * j, 2.4 - .25 * j, 1.7))) for j in range(5)]; s.pop()
    P(s, 'porter', 72, G + 2, 1.35, lean=.2, crouch=.5, look=.2, eye='wide', arm=(40, 22), hold=1); lantern_(s, 130, 326, 80)
def asleep(s):
    back(s, 1.0, 8); door(s, 230, G, 88, 190, True, True, .85); ground(s); lantern_(s, 60, 250, 50); P(s, 'porter', 52, k=1.22, eye='wide', mouth='o', arm=(8, 10), hold=1); P(s, 'bell', 168, k=1.42, eye='shut', arm=(50, 0), arm2=(54, 6), look=.02, mouth='smile')
    s.push(118, 180); [s.pen([(x, y), (x + r, y), (x, y + r), (x + r, y + r)], w, smooth=False) for x, y, r, w in ((14, 6, 11, 2.6), (30, -14, 15, 3), (52, -40, 20, 3.6))]; s.pop(); notes(s, [(214, 214), (246, 186)], .8)
def played(s):
    back(s, .55, 9); ground(s); s.wash(oval(230, 210, 120, 150), .9, yellow=True, wob=6, pool=.9); organ(s, 236, G - 20, 1.02, False, play=False); stool(s, 146, G - 6); seated(s, 142, G - 6, 1.12, 'shut', mouth='smile', hands=(52, 38)); notes(s, [(120, 116), (70, 160), (300, 110), (60, 84), (180, 66)], .9, False)
    P(s, 'rosa2', 44, G + 6, 1.0, mouth='o', eye='shut', look=-.15); P(s, 'otto2', 94, G + 12, .98, mouth='smile'); P(s, 'crumb2', 326, G + 10, .98, True, mouth='smile', eye='shut')
def stopped(s):
    back(s, .8, 10); ground(s); organ(s, 218, G - 10, 1.05, False, lid=True); s.pen([[(130 + 14 * i, 120 + 6 * i), (134 + 14 * i, 128 + 6 * i)] for i in range(3)], 1); z = [(118, 372), (180, 366), (300, 370), (316, 392), (300, 420), (220, 412), (130, 418), (112, 396)]; s.paper(blob(z)); s.wash(blob(z), .12, wob=1.4); s.pen(z, 1.7, closed=True); s.pen([[(150, 370), (146, 414)], [(210, 368), (214, 412)], [(270, 369), (276, 414)]], 1.2); P(s, 'bell', 66, k=1.32, flip=True, look=.3, eye='down', mouth='sad', lean=.05)
def oldnote(s):
    back(s, .5, 11); door(s, 206, 330, 100, 220, d=.8); ground(s, 330); z = blob([(16, 330), (348, 330), (344, G + 12), (14, G + 12)]); s.wash(z, .3); s.wash(oval(176, 392, 140, 74), .7, yellow=True, wob=4); s.pen([[(236, 338), (222, 352)], [(262, 338), (262, 352)]], 2); letter(s, 172, 384, ['Please stop.', 'We can’t sleep.'], 1.22); P(s, 'bell', 82, 322, 1.18, look=.4, eye='down', mouth='sad', arm=(20, 36))
def wrongdoor(s):
    back(s, 1.05, 12); s.pen([(186, 24), (184, G)], 5); door(s, 34, G, 82, 176, d=.85); door(s, 226, G, 82, 176, d=.75); ground(s); light(s, 270, 250, 60, .5)
    for x, n in ((75, 'score'), (267, 'bone')): z = rect(x - 28, 232, x + 28, 262); s.paper(z); s.wash(z, .08); s.pen(np.vstack([z, z[:1]]), 1.8, smooth=False); s.push(x, 256 if n == 'bone' else 259, 0, .62 if n == 'bone' else .4); THINGS[n](s); s.pop()
    s.push(256, G + 4, 0, 1.12); dog(s, 'bark'); s.pop(); P(s, 'stork', 152, G + 4, 1.22, True, eye='shut', arm=(44, 58), hold=1, lean=.06, look=.12); s.push(98, 346, .5, .8); THINGS['note'](s); s.pop(); s.wash(oval(100, 340, 32, 26), .7, yellow=True, wob=2)
def mended(s):
    back(s, .95, 13); light(s, 190, 230, 150, .55); ground(s); organ(s, 184, G - 22, .92); P(s, 'otto', 44, G + 6, 1.1, arm=(40, -20), hold=1, eye='down'); P(s, 'rosa', 318, G + 6, 1.08, True, eye='wide', arm=(20, -12), hold=1); P(s, 'dot', 98, G + 14, 1.1, arm=(18, -5), hold=1, mouth='grin'); P(s, 'pickle', 252, G + 14, 1.12, True, mouth='smile', arm=(18, -4), hold=1)
def lastone(s):
    back(s, .7, 14); ground(s); window(s, 240, 80, 60, 84); moon(s, 270, 116, 14); z = [(60, G + 3), (90, G - 5), (170, G - 7), (240, G - 4), (262, G + 4), (170, G + 11)]; s.wash(blob(z), 1.0, yellow=True, wob=2); s.pen(z, 1.4, .9, closed=True)
    P(s, 'porter', 92, k=1.5, look=.1, arm=(16, -12), hold=1, eye='open'); lantern_(s, 176, G - 52, 90); icon_what(s, 204, 250, 2.2)
def sits(s):
    back(s, 1.0, 15); light(s, 214, 220, 150, .5); ground(s); organ(s, 224, G - 16, .84); stool(s, 122); seated(s, 118, G, 1.1, 'shut', hands=(50, 34)); P(s, 'porter', 34, G + 8, .95, eye='wide', mouth='o')
def plays(s):
    back(s, .5, 16); s.wash(blob([(30, 60), (180, 24), (330, 70), (346, 230), (300, 380), (180, 420), (60, 390), (16, 230)]), 1.0, yellow=True, wob=6, pool=1.1); ground(s); organ(s, 214, G - 16, .92, play=True); stool(s, 102); seated(s, 98, G, 1.18, 'shut', mouth='smile', hands=(52, 32)); notes(s, [(70, 210), (40, 130), (96, 80), (150, 120), (286, 70), (322, 140), (40, 270)], 1.15, False)
def wakes(s):
    back(s, .35, 17); s.wash(oval(180, 270, 150, 170), .75, yellow=True, wob=6, pool=1); ground(s, G - 20)
    for w, x, k, f in (('stork', 50, 1.0, False), ('ruler', 98, 1.0, False), ('finn', 262, 1.0, True), ('otto', 314, 1.0, True)): P(s, w, x, G - 34, k, f, mouth='smile')
    stool(s, 182, G); seated(s, 178, G, 1.45, 'wide', mouth='o', hands=(38, 40)); 
    for w, x, k, f in (('rosa', 38, 1.05, False), ('pickle', 104, 1.12, False), ('dot', 262, 1.15, True), ('crumb', 318, 1.02, True)): P(s, w, x, G + 10, k, f, mouth='smile', eye='shut' if w == 'rosa' else 'open')
def newnote(s):
    back(s, .3, 18); door(s, 206, 330, 100, 220, d=.55); ground(s, 330); z = blob([(16, 330), (348, 330), (344, G + 12), (14, G + 12)]); s.wash(z, .2); s.wash(oval(176, 392, 160, 84), 1.0, yellow=True, wob=4); letter(s, 172, 384, ['Please play.', 'We can’t sleep.'], 1.22, .04); P(s, 'bell', 82, 322, 1.18, look=.3, eye='down', mouth='smile', arm=(20, 36))
def pictures(): return dict(arrive=arrive, gone=gone, nobody=nobody, whisper=whisper, attic=attic, feet=feet, asleep=asleep, played=played, stopped=stopped, oldnote=oldnote, wrongdoor=wrongdoor, mended=mended, lastone=lastone, sits=sits, plays=plays, wakes=wakes, newnote=newnote, morning=morning)
def morning(s):
    back(s, .32, 19); window(s, 226, 60, 76, 110, .1); s.wash(rect(226, 60, 302, 170), .8, yellow=True); s.wash(poly([(226, 176), (302, 176), (250, G), (110, G)]), .35, yellow=True, edge=0, soft=8); box(s, 40, 80, 170, 190, .5); s.pen([[(56 + 38 * i, 100), (56 + 38 * i, 112)] for i in range(3)], 1.4)
    for i in range(3): s.push(56 + 38 * i, 112, 0, .5); THINGS['key'](s) if i != 1 else None; s.pop()
    ground(s); s.push(150, G, 0, 1.75); porterchair_(s); s.pop(); s.push(300, G, 0, 1.3); cat(s, 0); s.pop()
def porterchair_(s):
    from parts import porterchair; porterchair(s)
PAST = ('played', 'stopped', 'oldnote', 'wrongdoor')
def make(j):
    out, n = j; s = Sheet(W, 470, 3, sum(map(ord, n)) % 50); pictures()[n](s); s.Y *= np.clip(s.frame + (s.D > .9), 0, 1); im = s.sprite(BLUE if n in PAST else YELLOW); im.save(out + '/story_' + n + '.webp', quality=82, method=6); return n
if __name__ == '__main__':
    with Pool(4) as p: print(p.map(make, [(sys.argv[1], n) for n in (sys.argv[2:] or pictures())], chunksize=1))
