"""The strip under the rails, the table, the room that shines in the tin, and the name plate."""
import numpy as np, skia
from PIL import Image
from litho import *
from boards import oval, box, OUT
import os


def save(name, f, q=88, mask=False):
    # Sides in powers of two, so that phones can make smaller copies of them.
    if mask: f = {k: np.array(Image.fromarray(v).resize((1024, 512), Image.LANCZOS)) for k, v in f.items()}
    Image.fromarray(f['col']).save(f'{OUT}/{name}.jpg', quality=q, subsampling=0)
    Image.fromarray(np.stack([f['nx'], f['ny'], f['metal']], -1)).save(f'{OUT}/{name}_press.jpg', quality=85, subsampling=0)
    if mask: Image.fromarray(np.stack([f['alpha']] * 3, -1)).save(f'{OUT}/{name}_mask.jpg', quality=85)


def bed():
    s = Sheet(256, 128, '#4a3a33', 3)
    for i in range(420):
        x, y = s.rng.uniform(0, 256), s.rng.uniform(14, 114)
        s.col.drawPath(oval(x, y, s.rng.uniform(1.5, 3.2)), paint(['#5f4c40', '#3b2d28', '#6f5a4a'][i % 3]))
    for i in range(-1, 5):
        s.shape(box(i * 64 + 18, 20, 28, 88, 3), '#8a6544', INK, 2.6, .72)
        s.dark(box(i * 64 + 38, 20, 8, 88), .5)
        for y in (34, 94): s.shape(oval(i * 64 + 32, y, 3.4), '#c9b48a', INK, 1.3, .9)
    for y in (0, 116): s.shape(box(-5, y, 270, 12), '#f3e6c6', None, lift=.62)
    for y in (13, 115): s.stroke(path([(-5, y), (261, y)], False), INK, 3)
    f = s.finish(dots=4, slip=.4, wear=.3)
    # Both ends must meet.
    for k in ('col', 'nx', 'ny', 'metal'):
        a = f[k].astype(np.float32); w = np.linspace(0, 1, 16)[:, None] if a.ndim == 3 else np.linspace(0, 1, 16)
        a[:, -16:] = a[:, -16:] * (1 - w) + a[:, :16][:, ::-1] * w; f[k] = a.astype(np.uint8)
    save('bed', f)


def table():
    s = Sheet(1024, 1024, '#5b3b2a', 5)
    r = s.rng
    for i in range(6):
        x = i * 171
        c = mix('#6a452f', '#4c3022', r.uniform(0, 1))
        s.shape(box(x, -5, 171, 1040), c, '#23130d', 4, .55, soft=2)
        for k in range(46):
            a = x + r.uniform(3, 168); w = r.uniform(2, 14)
            s.key.drawPath(path([(a + w * np.sin(t * .8 + k), t * 128 - 60) for t in range(10)], False, True), paint('#2f1b13', int(r.uniform(18, 70)), w=r.uniform(.8, 3)))
    save('table', s.finish(dots=5, slip=.3, wear=0, relief=.6), 80)


def room():
    s = skia.Surface(512, 256); c = s.getCanvas()
    c.clear(skia.Color(60, 50, 44))
    c.drawRect(skia.Rect.MakeXYWH(0, 0, 512, 128), skia.Paint(Shader=skia.GradientShader.MakeLinear([(0, 0), (0, 128)], [skia.Color(150, 142, 130), skia.Color(98, 80, 66)])))
    c.drawRect(skia.Rect.MakeXYWH(0, 128, 512, 128), skia.Paint(Shader=skia.GradientShader.MakeLinear([(0, 128), (0, 256)], [skia.Color(74, 54, 42), skia.Color(40, 28, 22)])))
    for x, w in ((96, 74), (330, 40)):
        c.drawRect(skia.Rect.MakeXYWH(x - 5, 24, w + 10, 74), paint('#c9b79a'))
        for i in range(2):
            for j in range(2): c.drawRect(skia.Rect.MakeXYWH(x + i * w / 2 + 2, 28 + j * 34, w / 2 - 4, 30), paint('#fffdf4' if x == 96 else '#dfe8ee'))
    c.drawCircle(250, 26, 20, paint('#ffe9b8', blur=5)); c.drawCircle(250, 26, 11, paint('#ffffff'))
    for x, h, k in ((200, 40, '#3a2c28'), (430, 60, '#4c3930'), (20, 52, '#5a3f36')): c.drawRect(skia.Rect.MakeXYWH(x, 128 - h, 60, h), paint(k))
    a = np.array(s.makeImageSnapshot().toarray(colorType=skia.kRGBA_8888_ColorType))[..., :3]
    Image.fromarray(nd.gaussian_filter(a, (1.1, 1.1, 0))).save(f'{OUT}/room.jpg', quality=88)


def title():
    s = Sheet(1024, 400, None, 9)
    p = skia.Path()
    p.moveTo(70, 96); p.quadTo(512, -40, 954, 96); p.quadTo(1010, 118, 1006, 190); p.lineTo(1000, 300); p.quadTo(992, 352, 940, 344); p.quadTo(512, 268, 84, 344); p.quadTo(32, 352, 24, 300); p.lineTo(18, 190); p.quadTo(14, 118, 70, 96); p.close()
    s.shape(p, '#23436e', INK, 9, .5)
    for d, c, w in ((0, '#e3ae35', 26), (0, INK, 5)):
        q = skia.Path(p); m = skia.Matrix(); m.setScale(.955, .9, 512, 200); q.transform(m)
        s.key.drawPath(q, paint(c, w=w)) if w == 26 else None
    m = skia.Matrix(); m.setScale(.93, .85, 512, 200); q = skia.Path(p); q.transform(m); s.stroke(q, INK, 4)
    m.setScale(.985, .965, 512, 200); q = skia.Path(p); q.transform(m); s.stroke(q, INK, 4)
    f = skia.Font(skia.Typeface.MakeFromFile(os.path.join(os.path.dirname(os.path.abspath(__file__)), 'fonts/chango.ttf')), 142)
    # Two lines that follow the bend of the plate: word, width, height of the middle, stretch.
    for word, wide, mid, tall in (('TIN TOWN', 430, 112, 1.0), ('TRAINS', 640, 212, 1.0)):
        adv = [f.measureText(ch) for ch in word]; track = -4
        k = wide / (sum(adv) + track * (len(word) - 1)); x = 512 - wide / 2
        for i, ch in enumerate(word):
            g = f.getPath(f.textToGlyphs(ch)[0])
            cx = x + adv[i] * k / 2; t = (cx - 512) / 415
            m = skia.Matrix(); m.setTranslate(-adv[i] / 2, 52)
            g.transform(m); m.setScale(k, k * tall); g.transform(m); m.setRotate(t * 12.5); g.transform(m); m.setTranslate(cx, mid + 40 * t * t); g.transform(m)
            for d in range(9, 0, -1):
                h = skia.Path(g); m.setTranslate(d * .8, d); h.transform(m); s.shape(h, '#a5301f', None)
            h = skia.Path(g); m.setTranslate(7.2, 9); h.transform(m); s.stroke(h, INK, 4)
            s.shape(g, '#f7ebcd', INK, 4, .95, soft=3)
            s.shade.save(); s.shade.clipPath(g); s.dark(box(cx - 80, mid + 10 + 40 * t * t, 160, 70), .32, 14); s.shade.restore()
            x += (adv[i] + track) * k
    for x, y in ((62, 150), (962, 150), (66, 290), (958, 290)): s.shape(oval(x, y, 11), '#e3ae35', INK, 4, .95)
    save('title', s.finish(dots=5, slip=.9, wear=.5), 90, True)


# In the order of Words in App.java.
WORDS = ['WIND THE KEY', 'TAP THE DISC', 'MATCH THE SIGNS', 'KEEP THEM APART', 'TRY THE LONG WAY', 'HOLD KEY: GO BACK', 'NO REWIND = GOLD STAR', 'CHANGE A DISC', 'MIND THE CROSSING',
         'BRIDGES ARE SAFE', 'LINKED DISCS', 'FETCH THE WAGON', 'BLUE TURNS ALONE', 'WINGS GO FAST', 'SEND MANY HOME']


def words():
    """Little tin signs of two to four words for the first layouts, one in each strip of 128."""
    s = Sheet(1024, 2048, None, 11)
    f = skia.Font(skia.Typeface.MakeFromFile(os.path.join(os.path.dirname(os.path.abspath(__file__)), 'fonts/chango.ttf')), 68)
    for i, word in enumerate(WORDS):
        y = i * 128 + 62
        wide = f.measureText(word); k = min(1, 900 / wide); half = wide * k / 2 + 50
        s.shape(box(512 - half, y - 54, half * 2, 108, 26), '#23436e', INK, 5, .5)
        s.stroke(box(512 - half + 9, y - 45, half * 2 - 18, 90, 19), '#e3ae35', 5)
        x = 512 - wide * k / 2
        for ch in word:
            g = f.getPath(f.textToGlyphs(ch)[0])
            m = skia.Matrix(); m.setScale(k, 1); g.transform(m); m.setTranslate(x, y + 24); g.transform(m)
            h = skia.Path(g); m.setTranslate(3, 4); h.transform(m); s.shape(h, INK, None)
            s.shape(g, '#f7ebcd', INK, 2, .7, soft=2)
            x += f.measureText(ch) * k
    f = s.finish(dots=5, slip=.6, wear=.3)
    Image.fromarray(f['col']).save(f'{OUT}/words.jpg', quality=88)
    Image.fromarray(np.stack([f['nx'], f['ny'], f['metal']], -1)).save(f'{OUT}/words_press.jpg', quality=80)
    Image.fromarray(np.stack([f['alpha']] * 3, -1)).save(f'{OUT}/words_mask.jpg', quality=80)


if __name__ == '__main__':
    import sys
    for f in (bed, table, room, title, words):
        if len(sys.argv) < 2 or f.__name__ in sys.argv: f()
