"""Clues, missing things, buttons, letters, paper and sky: parts.py OUT"""
import sys, skia
from multiprocessing import Pool
from things import *
from frames import cut, pack, hash_
from people import *
from PIL import Image

def smoke(s): lantern(s, 0); s.flesh([([(0, 12), (-8, 0), (5, -12), (-6, -27), (4, -40)], [7, 11, 13, 13, 6], .50, .34)])
def blotch(s, r, seed):
    """Nothing but warmth, added to whatever is there."""
    q = s.mask(rect(-r * 1.6, -r * 1.6, r * 1.6, r * 1.6))[1]; c = s._tm().mapXY(0, 0); y, x = np.mgrid[q]; d = np.hypot(x + .5 - c.x(), y + .5 - c.y()) / (s.k * r * 1.5); a = np.clip(1 - d, 0, 1) ** 1.5; s.T[q] = 1; s.A[q] = a
def disc(s, r, hot=False):
    if hot: s.body(oval(0, 0, r, r, n=90), 1.0, .52, 15, wob=0)
    else: s.body(oval(0, 0, r, r, n=90), .24, .38, 8, wob=0)
def panel(s, w, h):
    q = skia.Path(); q.addRRect(skia.RRect.MakeRectXY(skia.Rect.MakeXYWH(0, 0, w, h), 22, 22)); s.body(q, .10, .30, 9, wob=0)
def icon(s, n):
    if n not in ('hint', 'cloud', 'ladder', 'hatch', 'spill', 'lit'): s.flat = .98
    else: s.lo, s.hi = .34, .82
    if n == 'moon': s.fill(blob([(6, -24), (-14, -20), (-24, -2), (-16, 17), (4, 24), (20, 16), (4, 10), (-6, -4), (-3, -16)]))
    if n == 'book': s.body(oval(-9, -11, 8, 8.5), .98, None, wob=0); s.body(blob([(-24, 20), (-22, 4), (-9, -.5), (4, 4), (6, 20), (-9, 21)]), .98, None, wob=0); s.body(oval(13, -7, 7.4, 7.8), .24, None, wob=0); s.body(oval(13, -7, 6.2, 6.6), .98, None, wob=0); s.body(blob([(9, 20), (8, 6), (14, 2), (24, 6), (25, 20)]), .98, None, wob=0)
    if n == 'list': [s.pen(oval(x, y, 5.5, 5.5), 2.2, closed=True) for x in (-16, 0, 16) for y in (-16, 0, 16)]; s.fill(poly(oval(-16, -16, 5, 5))); s.fill(poly(oval(0, -16, 5, 5)))
    if n == 'back': s.pen([[(18, 0), (-18, 0)], [(-4, -15), (-19, 0), (-4, 15)]], 4.6, smooth=False)
    if n == 'next': s.pen([[(-18, 0), (18, 0)], [(4, -15), (19, 0), (4, 15)]], 4.6, smooth=False)
    if n == 'play': s.fill(blob([(-10, -18), (18, 0), (-10, 18), (-12, 0)]))
    if n == 'fast': s.pen([[(-14, -13), (0, 0), (-14, 13)], [(3, -13), (17, 0), (3, 13)]], 5.2, smooth=False)
    if n == 'hint': s.push(0, -30, 0, 1.15); lantern(s, 0); s.pop(); s.body(oval(0, 2, 8.5, 11), 1, .7, 6)
    if n in ('sound', 'mute'):
        s.fill(poly([(-22, -7), (-12, -7), (0, -18), (0, 18), (-12, 7), (-22, 7)])); 
        if n == 'sound': s.pen([[(7, -8), (11, 0), (7, 8)], [(14, -15), (21, 0), (14, 15)]], 3)
        else: s.pen([[(8, -9), (22, 9)], [(22, -9), (8, 9)]], 3.4)
    if n in ('music', 'nomusic'):
        s.fill(poly(oval(-12, 14, 8, 6, -.3))); s.fill(poly(oval(12, 9, 8, 6, -.3))); s.pen([[(-5, 13), (-5, -16)], [(19, 8), (19, -21)]], 3.4); s.pen([(-5, -15), (19, -20)], 7)
        if n == 'nomusic': s.pen([(-24, -20), (26, 20)], 4)
    if n == 'head': s.fill(blob([(-8, 3), (-5, -4), (3, -6.5), (8, -3), (5, 4), (-3, 6.5)])); s.pen([(7, -2), (7.5, -34)], 2.6)
    if n == 'cross': s.flat = None; [s.body(stroke(q, w), v, None, wob=0) for w, v in ((14, .02), (7.5, 1.0)) for q in ([(-14, -14), (14, 14)], [(14, -14), (-14, 14)])]
    if n == 'tick': s.pen([(-16, 0), (-5, 13), (18, -16)], 6.5, smooth=False)
    if n == 'what': s.flat = None; [(s.body(stroke([(-10, -12), (-5, -21), (6, -21), (11, -11), (4, -2), (0, 6)], w), v, None, wob=0), s.body(oval(0, 17.5, r, r), v, None, wob=0)) for w, r, v in ((14, 8, .02), (7, 4.6, 1.0))]
    if n == 'basket':
        q = [(-18, -12), (18, -12), (13, 20), (-13, 20)]; s.paper(poly(q), 0); s.pen(q, 2.6, closed=True, smooth=False); s.pen([[(-9, -11), (-6, 19)], [(0, -11), (0, 19)], [(9, -11), (6, 19)], [(-16, 0), (16, 0)]], 1.6)
    if n == 'paperball': s.body(oval(0, 0, 9, 9), .60, None, wob=0)
    if n == 'hand': q = [(0, -34), (6, -33), (8, -10), (13, -13), (17, -9), (22, -9), (25, -4), (28, 6), (24, 26), (2, 28), (-13, 8), (-18, -1), (-13, -5), (-4, 3), (-5, -30)]; s.flat = None; s.body(blob([(x * 1.16 - .5, y * 1.12) for x, y in q]), .02, None, wob=0); s.body(blob(q), 1.0, .62, 8, wob=0)
    if n == 'zzz': [s.pen([(x, y), (x + r, y), (x, y + r), (x + r, y + r)], w, smooth=False) for x, y, r, w in ((-14, 6, 10, 2.4), (-2, -8, 13, 2.8), (12, -27, 17, 3.2))]
    if n == 'eye': q = [(-24, 0), (0, -14), (24, 0), (0, 13)]; s.paper(blob(q), 0); s.pen(q, 2.8, closed=True); s.fill(poly(oval(2, 0, 7, 8)))
    if n == 'on': s.flat = None; s.body(oval(0, 0, 13, 13), 1.0, .6, 9, wob=0)
    if n == 'off': s.pen(oval(0, 0, 13, 13), 2.2, closed=True)
    if n == 'dab': s.body(oval(0, 0, 13, 13), 1.0, .5, 9, wob=0)
    if n == 'arrow': s.wash(poly([(-16, -14), (18, 0), (-16, 14), (-8, 0)]), 1.5, yellow=True); s.pen([(-16, -14), (18, 0), (-16, 14), (-8, 0)], 2, closed=True, smooth=False)
    if n == 'star': q = [(np.cos(a) * r, np.sin(a) * r) for a, r in zip(np.linspace(-1.57, 4.71, 11)[:-1], [22, 9.5] * 5)]; s.flat = None; s.body(poly(q), 1.0, .66, 7, wob=0)
    if n == 'nostar': q = [(np.cos(a) * r, np.sin(a) * r) for a, r in zip(np.linspace(-1.57, 4.71, 11)[:-1], [22, 9.5] * 5)]; s.pen(q, 1.8, 1, closed=True, smooth=False)
    if n == 'spill':
        g = np.random.default_rng(6); s.wash(blob([(-80, 3), (-50, -5), (0, -8), (55, -5), (85, 3), (0, 8)]), 1.3, pool=.8, wob=1.5)
        for _ in range(16): x = g.normal(0, 32); a = g.uniform(0, 6); r = g.uniform(3, 8); y = -2 - r * .6 - max(0, 10 - abs(x) * .3) * g.uniform(0, 1); k = [(x + np.cos(a + b) * r, y + np.sin(a + b) * r * .8) for b in (0, 1.2, 2.5, 3.8, 5)]; s.paper(poly(k), 0, .3); s.wash(poly(k), 1.4, wob=.2); s.pen(k[:3], 1, 2.3, smooth=False)
    if n == 'lit': s.lo, s.hi = .3, .66; lantern(s, 1); s.body(blob([(0, 18), (9, 31), (0, 41), (-9, 31)]), 1, .8, 4)
    if n == 'ladder': s.pen([[(-12, -36), (-14, 36)], [(12, -36), (14, 36)]], 4); s.pen([[(-13, y), (13, y)] for y in range(-28, 36, 13)], 3)
    if n == 'hatch': box(s, -26, -30, 26, 30, .3, 3); s.pen([(-20, 0), (20, 0)], 2); s.pen([[(-8, -18), (0, -25), (8, -18)], [(0, -25), (0, -7)], [(-8, 18), (0, 25), (8, 18)], [(0, 25), (0, 7)]], 2.6)
    if n == 'cloud': q = [(-26, 4), (-28, -8), (-14, -16), (-2, -24), (12, -17), (26, -12), (26, 2), (0, 5)]; s.paper(blob(q)); s.wash(blob(q), .5); s.pen(q, 2, closed=True); s.pen([[(-15, 11), (-19, 21)], [(0, 11), (-4, 23)], [(15, 11), (11, 21)]], 2.4)
    if n == 'set': s.pen([[(-20, y), (20, y)] for y in (-13, 0, 13)], 3.4); [(s.body(oval(x, y, 9, 9), .24, None, wob=0), s.body(oval(x, y, 6.2, 6.2), .98, None, wob=0)) for x, y in ((8, -13), (-9, 0), (3, 13))]
    if n == 'notes': s.pen([(-17, -21), (9, -21), (18, -12), (18, 21), (-17, 21)], 3.2, closed=True, smooth=False); s.pen([[(-9, -8), (6, -8)], [(-9, 2), (10, 2)], [(-9, 12), (4, 12)]], 3)
ICONS = 'head moon book list back next fast play hint sound mute music nomusic cross tick what basket paperball hand zzz eye on off dab arrow star nostar spill cloud lit ladder hatch set notes'.split()
def porterchair(s):
    """The porter asleep on a chair, a lantern at the feet."""
    chair(s, 0); c = WHO['porter']
    s.flesh([([(-4, -36), (24, -37), (25, -8)], [14, 13, 9], .40, .18), ([(24, -4), (38, -4)], [9, 8], .36, .2)])
    s.body(blob([(-15, -30), (-18, -66), (-11, -92), (6, -96), (15, -84), (16, -56), (12, -30)]), .56, .30, 13); [s.body(oval(8, y, 3, 3), .96) for y in (-78, -64, -50)]
    s.push(6, -106, .42); p = Pose(eye='shut'); face(s, 'porter', p, c, 0); hair(s, 'porter', c, p, False); s.pop(); arm(s, (-2, -82), (20, 34), c, 'porter')
    s.push(54, -45, 0, .95); lantern(s, 1); s.pop()
def font(k=1.0, size=88):
    f = skia.Font(skia.Typeface.MakeFromFile('fonts/bricolage.ttf'), size); m = f.getMetrics(); out = []; h = int(-m.fAscent + m.fDescent) + 8
    for ch in ''.join(chr(c) for c in range(33, 127)) + '’‘“”…é':
        g = f.textToGlyphs(ch); w = f.getWidths(g)[0]; b = f.getBounds(g)[0]; W = int(b.right() - min(0, b.left())) + 14
        a = np.zeros((h, W), np.uint8); s = skia.Surface.MakeRasterDirect(skia.ImageInfo.MakeA8(W, h), a); s.getCanvas().drawString(ch, 5 - min(0, b.left()), 4 - m.fAscent, f, skia.Paint(AntiAlias=True)); s.flushAndSubmit()
        im = np.zeros((h, W, 4), np.uint8); im[..., :3] = 255; im[..., 3] = a; out.append(('g%d' % ord(ch), Image.fromarray(im, 'RGBA'), 5 - min(0, b.left()), w, float(size)))
    return out
def logo(s):
    """The name of the game, glowing like the ring of a stove."""
    f = skia.Font(skia.Typeface.MakeFromFile('fonts/chango.ttf'), 88); f.setSubpixel(True)
    def line(t, y, k, core, edge, reach, tilt=0):
        l = f.textToGlyphs(t); w = f.getWidths(l); x = -sum(w) * k / 2
        for i, (c, a) in enumerate(zip(l, w)):
            o = f.getPath(c)
            if o is not None: s.push(x, y + (tilt * (-1) ** i), 0, k); s.body(skia.Path(o), core, edge, reach, wob=0); s.pop()
            x += a * k
    line('Who Took the', -42, .56, .80, .56, 7); line('Bathtub?', 50, 1.06, 1.04, .40, 13, 2.5)
def tubwalk(s):
    from icon import walking; walking(s, .9)
def organ(s, made):
    import story; story.organ(s, 0, 0, .8, made=made)
def one(j):
    kind, n, k = j; s = Sheet(300, 300, k, hash_(n) % 89, -150, -150); s.lo, s.hi = .30, .66
    if kind == 'clue': CLUES[n[:-1]](s, int(n[-1]))
    if kind == 'f': {'smoke': smoke, 'porter': porterchair, 'chair': lambda s: chair(s, 0)}[n](s)
    if kind == 'foot': sh, d = n.split('_')[1:]; s.push(0, 0, -.12, 1.5, 2.6); s.push(58.5, 0); prints(s, sh, 2, d); s.pop(); s.pop()
    if kind == 'print': sh, d = n.split('_')[1:]; s.stack.append(s.stack[-1]); prints(s, sh, 6, d)
    if kind == 'thing': s.push(0, 40); THINGS[n[6:]](s)
    if kind == 'icon': icon(s, n)
    if kind == 'blot': blotch(s, int(n[4:-1]), int(n[-1]))
    if kind == 'disc': disc(s, 50, n == 'discy')
    if kind == 'logo': s = Sheet(620, 260, k, 4, -310, -150); logo(s)
    if kind == 'tubwalk': tubwalk(s)
    if kind == 'organ': s = Sheet(320, 340, k, 7, -160, -300); organ(s, n == 'organ')
    if kind == 'panel': s = Sheet(330, 330, k, 3, -15, -15); panel(s, 300, 300)
    im, x, y = cut(s)
    if kind == 'thing': y -= 40
    return n, im, x, y, k
if __name__ == '__main__':
    out = sys.argv[1]
    jobs = [('clue', n + str(o), 2) for n in CLUES for o in (0, 1)] + [('f', n, 2) for n in ('smoke', 'porter', 'chair')] + [('print', 'print_%s_%s' % (a, b), 2) for a in ('big', 'long', 'heel', 'small', 'bare') for b in ('wet', 'soot')] \
        + [('foot', 'foot_%s_%s' % (a, b), 2) for a in ('big', 'long', 'heel', 'small', 'bare') for b in ('wet', 'soot')] + [('thing', 'thing_' + n, 2.4) for n in THINGS] + [('icon', n, 2.4) for n in ICONS] + [('disc', 'disc', 2), ('disc', 'discy', 2), ('panel', 'panel', 1), ('logo', 'logo', 1.9), ('tubwalk', 'tubwalk', 2), ('organ', 'organ', 2), ('organ', 'pipes', 2)]
    with Pool(4) as p: r = p.map(one, jobs, chunksize=3)
    r.append(('dot', Image.new('RGBA', (8, 8), (255, 0, 255, 255)), 0, 0, 1))
    pack(r, 2048, out + '/parts.webp', out + '/parts.txt')
    pack(font(), 1024, out + '/font.webp', out + '/font.txt')
    m = nd.gaussian_filter(np.random.default_rng(8).standard_normal((256, 256)), 13, mode='wrap')
    r = np.argsort(np.argsort(m.ravel())).reshape(256, 256) / 65535 * .96 + .02; Image.fromarray((np.dstack([r] * 3) * 255).astype(np.uint8)).save(out + '/noise.webp', lossless=True)
    # The wall behind the lists, which repeats, and the night outside: cold air in slow layers.
    def flat(t, f): g = (np.clip(t, 0, 1) * 255 + .5).astype(np.uint8); Image.fromarray(np.dstack([g, g * 0, g])).save(out + f, lossless=True)
    t = nd.gaussian_filter(np.random.default_rng(12).standard_normal((512, 512)), 52, mode='wrap'); flat(.094 + 0 * t, '/paper.webp')
