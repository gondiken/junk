"""The name and the few signs (assets/signs.png): 0 back, 1 bell, 2 bell silenced, 3 drum, 4 drum silenced, 5 spins long, 6 runs fast, 7 strikes hard. Below them the few words, see App.WORDS."""
import sys
from lacquer import *
from PIL import Image
TF = skia.Typeface.MakeFromFile('font/EagleLake.ttf')

def title(s, x, y, size):
    """Thick gold letters; the dots of the i's are shell."""
    f = skia.Font(TF, size); f.setEdging(skia.Font.Edging.kAntiAlias)
    word = 'Dizzy Duel'; at = x
    for ch in word:
        g = f.textToGlyphs('\u0131' if ch == 'i' and f.unicharToGlyph(0x131) else ch); p = f.getPath(g[0]); m = skia.Matrix(); m.setTranslate(at, y); p.transform(m)
        s.fill(p, GOLD, 1)
        w = f.getWidths(g)[0]
        if ch == 'i':
            if f.unicharToGlyph(0x131): s.dot(at + w * .46, y - size * .70, size * .085, SHELL)
        at += w
    return at - x

def signs(s):
    def at(i, f): s.save(); s.move(64 + 128 * i, 384 + 64); f(); s.restore()
    def back(): s.brush(smooth([(40, 26), (30, -14), (-6, -26), (-34, -4)], 16), lambda t: 6 + 10 * math.sin(t * 3.1), GOLD); s.fill(poly([(-50, 2), (-20, -30), (-16, 16)]), GOLD)
    def bell(on):
        p = skia.Path(); p.moveTo(-30, 26); p.cubicTo(-22, 10, -24, -34, 0, -38); p.cubicTo(24, -34, 22, 10, 30, 26); p.close(); v = 1 if on else .42
        s.fill(p, GOLD, v); s.fill(ribbon([(-36, 30), (36, 30)], 9), GOLD, v); s.dot(0, 42, 8, SHELL if on else GOLD, v); s.dot(0, -42, 6, GOLD, v)
        if not on: s.brush([(-44, 44), (44, -44)], 9, RED)
    def drum(on):
        v = 1 if on else .42
        s.fill(ring(0, 38), GOLD, v); s.fill(ring(0, 28), GOLD, 0); 
        for k in range(3): t = k * 2.094; curl(s, 11 * math.sin(t), -11 * math.cos(t), 11, t, .8, 8, 1, SHELL if on else GOLD, v)
        for k in range(12): t = k * .5236; s.dot(33 * math.sin(t), -33 * math.cos(t), 2.6, GOLD, 0)
        if not on: s.brush([(-44, 44), (44, -44)], 9, RED)
    def long(): curl(s, 0, 0, 40, .4, 2.3, 13, 1, GOLD, 1)
    def fast():
        for k, (y, x0) in enumerate([(-22, -14), (0, -44), (22, -20)]): s.brush([(x0, y), (6, y)], lambda t: 3 + 8 * t, GOLD)
        s.dot(24, 0, 23, GOLD)
    def hard():
        for k in range(8): t = k * .7854 + .39; r = 46 if k % 2 else 34; s.fill(poly([(r * math.sin(t), -r * math.cos(t)), (11 * math.sin(t + .5), -11 * math.cos(t + .5)), (11 * math.sin(t - .5), -11 * math.cos(t - .5))]), GOLD)
        s.dot(0, 0, 12, SHELL)
    at(5, long); at(6, fast); at(7, hard)
    at(0, back); at(1, lambda: bell(True)); at(2, lambda: bell(False)); at(3, lambda: drum(True)); at(4, lambda: drum(False))

WORDS = ['Swipe up', 'Hold to steer', 'Knock it out', 'Flick to strike', 'Let go to rest', 'Or outlast it', 'Aim for gaps', 'First to two',
         'Your point', 'Their point', 'Spin ran out', "You're out", 'You win', 'You lose',
         'Beat eight']
def words(s):
    for i, w in enumerate(WORDS):
        f = skia.Font(TF, 40); f.setEdging(skia.Font.Edging.kAntiAlias); g = f.textToGlyphs(w); p = skia.Path(); at = 0
        for c, wide in zip(g, f.getWidths(g)):
            q = f.getPath(c); m = skia.Matrix(); m.setTranslate(at, 0)
            if q is not None: q.transform(m); p.addPath(q)
            at += wide
        s.save(); s.move(256 + 512 * (i % 2) - at / 2, 544 + 58 * (i // 2) + 40); s.fill(p, SHELL if w in ('Their point', 'You lose', "You're out", 'Spin ran out') else GOLD, 1); s.restore()

if __name__ == '__main__':
    s = Sheet(2048, 2048, 2)
    t = Sheet(8, 8); w = title(t, 0, 0, 200)
    size = min(172, 200 * 960 / w); title(s, 512 - w * size / 400, 200, size); signs(s); a = s.array(); a[..., 2] = crackle(a[..., 2], 3, 24)
    t = Sheet(2048, 2048, 2); words(t); a = np.maximum(a, t.array())
    Image.fromarray(a).resize((1024, 1024), Image.LANCZOS).save(sys.argv[1] + '/signs.png'); print('title size', size)
