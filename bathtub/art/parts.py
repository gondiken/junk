"""Clues, missing things, buttons, letters, paper and sky: parts.py OUT"""
import sys, skia
from multiprocessing import Pool
from things import *
from frames import cut, pack, hash_
from people import *
from PIL import Image

def smoke(s): lantern(s, 0); s.pen([[(0, 14), (-7, 2), (4, -10), (-5, -24), (3, -36)], [(8, 6), (14, -6), (8, -18)]], 2.4, .8); s.pen([[(-20, 20), (-29, 17)], [(-20, 32), (-29, 34)], [(20, 20), (29, 17)], [(20, 32), (29, 34)]], 1.4, 1)
def blotch(s, r, seed, a=.95):
    g = np.random.default_rng(seed); n = 14; t = np.linspace(0, 6.28, n, endpoint=False); q = np.stack([np.cos(t) * r * g.uniform(.8, 1.12, n), np.sin(t) * r * g.uniform(.8, 1.12, n)], 1)
    s.wash(blob(q), a, yellow=True, wob=2.2, edge=.5, pool=.7)
    for _ in range(0 if r > 60 else 5): b, d = g.uniform(0, 6.28), r * g.uniform(1.12, 1.4); s.wash(oval(np.cos(b) * d, np.sin(b) * d, *g.uniform(1, 3.6, 1).repeat(2)), a, yellow=True, wob=.2)
def disc(s, r, d, yellow=False, seed=1): 
    q = oval(0, 0, r, r, lop=.03, seed=seed); s.paper(q, 1.5); s.wash(oval(0, 0, r - 1, r - 1, lop=.03, seed=seed), d, yellow=yellow, pool=.8, wob=1.4); s.pen(q, 2.6, closed=True)
def panel(s, w, h, seed=2):
    g = np.random.default_rng(seed); P = lambda a, b, n: [(lerp(a[0], b[0], u) + g.normal(0, .9), lerp(a[1], b[1], u) + g.normal(0, .9)) for u in np.linspace(0, 1, n, endpoint=False)]
    c = [(0, 0), (w, 0), (w, h), (0, h)]; q = sum((P(c[i], c[(i + 1) % 4], 12) for i in range(4)), []); s.paper(poly(q), .5); s.pen(q, 2.2, closed=True); s.wash(poly(q), .05, edge=.8, wob=1)
def icon(s, n):
    W = 4.2
    if n == 'moon': s.wash(blob([(6, -24), (-14, -20), (-24, -2), (-16, 17), (4, 24), (20, 16), (4, 10), (-6, -4), (-3, -16)]), 1.3, yellow=True); s.pen([(6, -24), (-14, -20), (-24, -2), (-16, 17), (4, 24), (20, 16), (4, 10), (-6, -4), (-3, -16)], 2.6, closed=True)
    if n == 'book':
        for g in (1, -1): q = [(0, -16), (g * 12, -21), (g * 26, -17), (g * 26, 16), (g * 12, 12), (0, 18)]; s.paper(poly(curve(q)), 0); s.pen(q, 2.6, closed=True, smooth=False)
        s.pen([[(-19, -8), (-8, -9)], [(-19, 0), (-8, -1)], [(8, -9), (19, -8)], [(8, -1), (19, 0)]], 1.8)
    if n == 'list': [s.pen(oval(x, y, 5.5, 5.5), 2.2, closed=True) for x in (-16, 0, 16) for y in (-16, 0, 16)]; s.fill(poly(oval(-16, -16, 5, 5))); s.fill(poly(oval(0, -16, 5, 5)))
    if n == 'back': s.pen([[(18, 0), (-18, 0)], [(-4, -15), (-19, 0), (-4, 15)]], 4.6, smooth=False)
    if n == 'next': s.pen([[(-18, 0), (18, 0)], [(4, -15), (19, 0), (4, 15)]], 4.6, smooth=False)
    if n == 'play': s.fill(blob([(-10, -18), (18, 0), (-10, 18), (-12, 0)]))
    if n == 'hint': s.push(0, -30, 0, 1.15); lantern(s, 0); s.pop(); s.wash(oval(0, 3, 9, 11), 1.4, yellow=True, wob=.3)
    if n in ('sound', 'mute'):
        s.fill(poly([(-22, -7), (-12, -7), (0, -18), (0, 18), (-12, 7), (-22, 7)])); 
        if n == 'sound': s.pen([[(7, -8), (11, 0), (7, 8)], [(14, -15), (21, 0), (14, 15)]], 3)
        else: s.pen([[(8, -9), (22, 9)], [(22, -9), (8, 9)]], 3.4)
    if n in ('music', 'nomusic'):
        s.fill(poly(oval(-12, 14, 8, 6, -.3))); s.fill(poly(oval(12, 9, 8, 6, -.3))); s.pen([[(-5, 13), (-5, -16)], [(19, 8), (19, -21)]], 3.4); s.pen([(-5, -15), (19, -20)], 7)
        if n == 'nomusic': s.pen([(-24, -20), (26, 20)], 4)
    if n == 'head': s.fill(blob([(-8, 3), (-5, -4), (3, -6.5), (8, -3), (5, 4), (-3, 6.5)])); s.pen([(7, -2), (7.5, -34)], 2.6)
    if n == 'cross': s.pen([[(-15, -15), (15, 15)], [(15, -15), (-15, 15)]], 6)
    if n == 'tick': s.pen([(-16, 0), (-5, 13), (18, -16)], 6.5, smooth=False)
    if n == 'what': s.pen([(-10, -12), (-5, -21), (6, -21), (11, -11), (4, -2), (0, 7)], 5); s.fill(poly(oval(0, 17, 3.6, 3.6)))
    if n == 'basket':
        q = [(-18, -12), (18, -12), (13, 20), (-13, 20)]; s.paper(poly(q), 0); s.pen(q, 2.6, closed=True, smooth=False); s.pen([[(-9, -11), (-6, 19)], [(0, -11), (0, 19)], [(9, -11), (6, 19)], [(-16, 0), (16, 0)]], 1.6)
    if n == 'paperball': g = np.random.default_rng(4); q = [(np.cos(t) * g.uniform(8, 11), np.sin(t) * g.uniform(8, 11)) for t in np.linspace(0, 6.28, 9)[:-1]]; s.paper(poly(q)); s.wash(poly(q), .12); s.pen(q, 1.7, closed=True, smooth=False); s.pen([[q[0], (0, 1), q[3]], [q[5], (0, 1)], [(-4, -5), (3, -3)]], 1.2, smooth=False)
    if n == 'hand': q = [(0, -34), (6, -33), (8, -10), (13, -13), (17, -9), (22, -9), (25, -4), (28, 6), (24, 26), (2, 28), (-13, 8), (-18, -1), (-13, -5), (-4, 3), (-5, -30)]; s.paper(poly(curve(q, True, 4)), 2); s.pen(q, 3, closed=True); s.pen([[(8, -10), (9, 0)], [(17, -8), (17, 1)]], 1.8)
    if n == 'zzz': [s.pen([(x, y), (x + r, y), (x, y + r), (x + r, y + r)], w, smooth=False) for x, y, r, w in ((-14, 6, 10, 2.4), (-2, -8, 13, 2.8), (12, -27, 17, 3.2))]
    if n == 'eye': q = [(-24, 0), (0, -14), (24, 0), (0, 13)]; s.paper(blob(q), 0); s.pen(q, 2.8, closed=True); s.fill(poly(oval(2, 0, 7, 8)))
    if n == 'on': s.wash(oval(0, 0, 11, 11), 1.6, yellow=True); s.pen(oval(0, 0, 13, 13), 2.6, closed=True)
    if n == 'off': s.pen(oval(0, 0, 13, 13), 2.2, closed=True)
    if n == 'dab': s.wash(oval(0, 0, 13, 13, lop=.12), .85, yellow=True, wob=1.2, edge=.5, pool=.8)
    if n == 'arrow': s.wash(poly([(-16, -14), (18, 0), (-16, 14), (-8, 0)]), 1.5, yellow=True); s.pen([(-16, -14), (18, 0), (-16, 14), (-8, 0)], 2, closed=True, smooth=False)
    if n == 'star': q = [(np.cos(a) * r, np.sin(a) * r) for a, r in zip(np.linspace(-1.57, 4.71, 11)[:-1], [22, 9.5] * 5)]; s.paper(poly(q)); s.wash(poly(q), 1.4, yellow=True); s.pen(q, 2.2, closed=True, smooth=False)
    if n == 'nostar': q = [(np.cos(a) * r, np.sin(a) * r) for a, r in zip(np.linspace(-1.57, 4.71, 11)[:-1], [22, 9.5] * 5)]; s.pen(q, 1.8, 1, closed=True, smooth=False)
    if n == 'spill':
        g = np.random.default_rng(6); s.wash(blob([(-80, 3), (-50, -5), (0, -8), (55, -5), (85, 3), (0, 8)]), 1.3, pool=.8, wob=1.5)
        for _ in range(16): x = g.normal(0, 32); a = g.uniform(0, 6); r = g.uniform(3, 8); y = -2 - r * .6 - max(0, 10 - abs(x) * .3) * g.uniform(0, 1); k = [(x + np.cos(a + b) * r, y + np.sin(a + b) * r * .8) for b in (0, 1.2, 2.5, 3.8, 5)]; s.paper(poly(k), 0, .3); s.wash(poly(k), 1.4, wob=.2); s.pen(k[:3], 1, 2.3, smooth=False)
    if n == 'lit': lantern(s, 0); q = rect(-8, 19, 8, 39); s.paper(q, 0); s.wash(blob([(0, 20), (7, 31), (0, 39), (-7, 31)]), 1.5, yellow=True, wob=.2); s.pen([(0, 38), (0, 33)], 1.4)
    if n == 'ladder': s.pen([[(-12, -36), (-14, 36)], [(12, -36), (14, 36)]], 4); s.pen([[(-13, y), (13, y)] for y in range(-28, 36, 13)], 3)
    if n == 'hatch': box(s, -26, -30, 26, 30, .3, 3); s.pen([(-20, 0), (20, 0)], 2); s.pen([[(-8, -18), (0, -25), (8, -18)], [(0, -25), (0, -7)], [(-8, 18), (0, 25), (8, 18)], [(0, 25), (0, 7)]], 2.6)
    if n == 'cloud': q = [(-26, 4), (-28, -8), (-14, -16), (-2, -24), (12, -17), (26, -12), (26, 2), (0, 5)]; s.paper(blob(q)); s.wash(blob(q), .5); s.pen(q, 2, closed=True); s.pen([[(-15, 11), (-19, 21)], [(0, 11), (-4, 23)], [(15, 11), (11, 21)]], 2.4)
    if n == 'smear':
        for i in range(-2, 3): z = oval(i * 22, abs(i) * .6, 17, 7.5, lop=.2, seed=i + 5); s.paper(z, 1)
    if n == 'set': s.pen([[(-20, y), (20, y)] for y in (-13, 0, 13)], 3); [(s.paper(poly(oval(x, y, 6, 6)), 0), s.wash(oval(x, y, 5, 5), 1.2, yellow=True, wob=.1), s.pen(oval(x, y, 5.6, 5.6), 2.2, closed=True)) for x, y in ((8, -13), (-9, 0), (3, 13))]
    if n == 'notes':
        q = [(-17, -21), (9, -21), (18, -12), (18, 21), (-17, 21)]; s.paper(poly(q), 0); s.pen(q, 2.6, closed=True, smooth=False); s.pen([(9, -21), (9, -12), (18, -12)], 2, smooth=False); s.wash(s.stroke_path([(-10, -5), (11, -5)], 6, taper=0), 1.2, yellow=True, wob=.3); s.pen([[(-10, -5), (11, -5)], [(-10, 4), (11, 4)], [(-10, 12), (4, 12)]], 2)
ICONS = 'head moon book list back next play hint sound mute music nomusic cross tick what basket paperball hand zzz eye on off dab arrow star nostar spill cloud lit ladder hatch smear set notes'.split()
def porterchair(s):
    chair(s, 0); s.push(-4, -30); c = WHO['porter']; s.pop()
    # The porter asleep on a chair, a lantern at their feet.
    for x, w in ((3, 9), (8, 9)):
        p = s.stroke_path([(-6, -34), (24, -36), (25, -4)], w, taper=0); s.paper(p, .6); s.wash(p, 1.2 if x == 8 else .9); s.pen(p_ := [(-6, -40), (22, -41), (29, -36), (29, -6)], 1.4); q = [(18, -6), (18, 0), (40, 0), (40, -5), (30, -9)]; s.paper(blob(q)); s.wash(blob(q), 1.5); s.pen(q, 1.3, closed=True)
    b = [(-15, -30), (-17, -66), (-10, -92), (6, -96), (14, -84), (15, -56), (11, -30)]; s.paper(blob(b)); s.wash(blob(b), 1.0, pool=.8); s.pen(b, 1.7, closed=True)
    for y in (-78, -64, -50): z = oval(8, y, 2.5, 2.5); s.paper(z, 0); s.wash(z, 1.2, yellow=True, wob=.1); s.pen(z, .9, closed=True)
    s.push(6, -106, .42); p = Pose(eye='shut'); face(s, 'porter', p, c); hair(s, 'porter', c, p); s.pop(); arm(s, (-2, -82), (20, 34), 10, 1.0, .22, 'porter', .85, 1)
    s.push(54, -45, 0, .95); glow(s, 0, 27, 40, .5); lantern(s, 1); s.pop()
def font(k=1.0, size=88):
    f = skia.Font(skia.Typeface.MakeFromFile('fonts/patrick-hand.ttf'), size); m = f.getMetrics(); out = []; h = int(-m.fAscent + m.fDescent) + 8
    for ch in ''.join(chr(c) for c in range(33, 127)) + '’‘“”…é':
        g = f.textToGlyphs(ch); w = f.getWidths(g)[0]; b = f.getBounds(g)[0]; W = int(b.right() - min(0, b.left())) + 14
        a = np.zeros((h, W), np.uint8); s = skia.Surface.MakeRasterDirect(skia.ImageInfo.MakeA8(W, h), a); s.getCanvas().drawString(ch, 5 - min(0, b.left()), 4 - m.fAscent, f, skia.Paint(AntiAlias=True)); s.flushAndSubmit()
        im = np.zeros((h, W, 4), np.uint8); im[..., :3] = 255; im[..., 3] = a; out.append(('g%d' % ord(ch), Image.fromarray(im, 'RGBA'), 5 - min(0, b.left()), w, float(size)))
    return out
def logo(s):
    """The name of the game in ink on a yellow wash."""
    f = skia.Font(skia.Typeface.MakeFromFile('fonts/patrick-hand.ttf'), 88); g = np.random.default_rng(11)
    def line(t, y, k):
        l = f.textToGlyphs(t); w = f.getWidths(l); x = -sum(w) * k / 2
        for c, a in zip(l, w):
            o = f.getPath(c)
            if o is not None: s.push(x, y + g.normal(0, 1.6), g.normal(0, .025), k); o = skia.Path(o); s.paper(o, 3.2); s.fill(o, 2.0, .1); s.pop()
            x += a * k
    z = [(-196, 44), (-150, 4), (-40, 12), (90, 2), (196, 22), (206, 70), (150, 104), (20, 96), (-110, 108), (-190, 90)]; s.paper(blob(z), 1); s.wash(blob(z), .95, yellow=True, wob=2.5, pool=.9, edge=.6)
    line('Who Took the', -34, .92); line('Bathtub?', 82, 1.35)
def tubwalk(s):
    from icon import walking; walking(s, .9)
def organ(s, made):
    import story; story.organ(s, 0, 0, .8, made=made)
def one(j):
    kind, n, k = j; s = Sheet(300, 300, k, hash_(n) % 89, -150, -150)
    if kind == 'clue': CLUES[n[:-1]](s, int(n[-1]))
    if kind == 'f': {'smoke': smoke, 'porter': porterchair, 'chair': lambda s: chair(s, 0)}[n](s)
    if kind == 'foot': sh, d = n.split('_')[1:]; s.push(0, 0, -.12, 1.5, 2.6); s.push(58.5, 0); prints(s, sh, 2, d); s.pop(); s.pop()
    if kind == 'print': sh, d = n.split('_')[1:]; s.stack.append(s.stack[-1]); prints(s, sh, 6, d)
    if kind == 'thing': s.push(0, 40); THINGS[n[6:]](s)
    if kind == 'icon': icon(s, n)
    if kind == 'blot': blotch(s, int(n[4:-1]), int(n[-1]))
    if kind == 'disc': disc(s, 50, .05 if n == 'disc' else 1.0, n == 'discy')
    if kind == 'logo': s = Sheet(520, 260, k, 4, -260, -130); logo(s)
    if kind == 'tubwalk': tubwalk(s)
    if kind == 'organ': s = Sheet(320, 340, k, 7, -160, -300); organ(s, n == 'organ')
    if kind == 'panel': s = Sheet(330, 330, k, 3, -15, -15); panel(s, 300, 300)
    im, x, y = cut(s)
    if kind == 'thing': y -= 40
    return n, im, x, y, k
if __name__ == '__main__':
    out = sys.argv[1]
    jobs = [('clue', n + str(o), 2) for n in CLUES for o in (0, 1)] + [('f', n, 2) for n in ('smoke', 'porter', 'chair')] + [('print', 'print_%s_%s' % (a, b), 2) for a in ('big', 'long', 'heel', 'small', 'bare') for b in ('wet', 'soot')] \
        + [('foot', 'foot_%s_%s' % (a, b), 2) for a in ('big', 'long', 'heel', 'small', 'bare') for b in ('wet', 'soot')] + [('thing', 'thing_' + n, 2.4) for n in THINGS] + [('icon', n, 2.4) for n in ICONS] + [('blot', 'blot%d%d' % (r, i), 2) for r, i in ((34, 1), (34, 2), (46, 3), (62, 4))] + [('disc', 'disc', 2), ('disc', 'discy', 2), ('panel', 'panel', 1), ('logo', 'logo', 1.9), ('tubwalk', 'tubwalk', 2), ('organ', 'organ', 2), ('organ', 'pipes', 2)]
    with Pool(4) as p: r = p.map(one, jobs, chunksize=3)
    r.append(('dot', Image.new('RGBA', (8, 8), (255, 255, 255, 255)), 0, 0, 1))
    pack(r, 2048, out + '/parts.webp', out + '/parts.txt', q=90)
    pack(font(), 1024, out + '/font.webp', out + '/font.txt', q=90)
    m = nd.gaussian_filter(np.random.default_rng(8).standard_normal((256, 256)), 9, mode='wrap'); m += nd.gaussian_filter(np.random.default_rng(9).standard_normal((256, 256)), 3, mode='wrap') * .12
    r = np.argsort(np.argsort(m.ravel())).reshape(256, 256) / 65535 * .96 + .02; Image.fromarray((np.dstack([r] * 3) * 255).astype(np.uint8)).save(out + '/noise.webp', lossless=True)
    # Paper that repeats, and the sky as one wash.
    y, x = np.mgrid[0:512, 0:512]; T = lambda t, k: t[(y * k) % N, (x * k) % N]
    g = 1 + T(GRAIN, 2) * .012 + T(LOW, 2) * .012; Image.fromarray((np.clip(PAPER * g[..., None], 0, 1) * 255).astype(np.uint8)).save(out + '/paper.webp', quality=88)
    s = Sheet(1080, 2700, 1, 9); s.D[:] = 0; s.wash(rect(-20, -20, 1100, 2720), .34, edge=0, pool=1.5, fade=(0, 0, 0, 2700, 1.35, .3), step=.32, gran=.09)
    for cx, cy, r in ((160, 250, 150), (900, 420, 190), (120, 900, 120), (980, 1300, 170)): s.wash(blob(oval(cx, cy, r, r * .4, lop=.35, seed=r)), .16, edge=.6, wob=5)
    s.image().save(out + '/sky.webp', quality=84)
