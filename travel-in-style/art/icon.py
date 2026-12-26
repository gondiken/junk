"""The app's icon: the bus goes over a hill into the sun. icon.py [res folder]"""
import os
import sys
import skia
from PIL import Image
import people as P
import people2
from paint import Sheet, blob, box, cut, oval, poly

S = 1080     # 108 dp; the middle 720 is always seen


def back():
    s = Sheet(S, S)
    s.fill(box(-20, -20, S + 20, S + 20), '#f3b53f', ang=6, vary=.03)
    s.dry(box(-20, -20, S + 20, 420), '#e8763a', ang=8, much=.55, soft=120)
    s.fill(oval(790, 420, 170, 168), '#fff0c0', rough=1.5)
    s.fill(blob((-60, 1140), (-60, 640), (220, 560), (520, 640), (800, 560), (1140, 610), (1140, 1140)), '#3f8f93', ang=-6)
    s.dry(blob((-60, 1140), (-60, 700), (220, 620), (520, 700), (800, 620), (1140, 670), (1140, 1140)), '#8cc4ae', ang=-6, much=.4, soft=40)
    s.fill(blob((-60, 1160), (-60, 880), (300, 850), (700, 800), (1140, 700), (1140, 1160)), '#2c4a5c', ang=-9)
    s.dry(blob((-60, 1000), (-60, 890), (300, 860), (700, 812), (1140, 716), (1140, 800), (700, 890)), '#f0d9a8', ang=-9, much=.75, soft=24)
    return s.image()


def bus():
    s = Sheet(760, 720)
    s.fill(box(30, 20, 730, 610, 54), '#d63a2b', ang=2, vary=.04)
    s.dry(box(30, 500, 730, 612, 40), '#7d1f2a', ang=2, much=.55, soft=26, inside=box(30, 20, 730, 610, 54))
    s.dry(box(60, 24, 700, 70), '#ff9a72', ang=2, much=.6, soft=14)
    s.fill(box(30, 296, 730, 340), '#f6e3b4', ang=1)
    win = [box(x, 78, x + 186, 276, 22) for x in (66, 282, 498)] + [box(x, 366, x + 186, 548, 22) for x in (66, 282, 498)]
    for w in win: s.fill(w, '#2f5f74', rough=.8)
    im = s.image()
    k = im.width / 760
    for (x, y), n, m, t in (((66, 78), 'ruth', 'glad', 0), ((282, 78), 'sami', 'glad', 0), ((498, 78), 'ida', 'glad', 0), ((66, 366), 'emil', 'glad', 0), ((282, 366), 'goat', 'calm', 0), ((498, 366), 'you', 'glad', 1)):
        h = P.headof(n, t, m).image()
        b = h.getchannel('A').getbbox(); h = h.crop(b)
        z = min(196 * k / h.width, (222 if y < 300 else 186) * k / h.height)
        h = h.resize((round(h.width * z), round(h.height * z)), Image.LANCZOS)
        hh = 198 if y < 300 else 182
        layer = Image.new('RGBA', im.size)
        layer.paste(h, (round((x + 93) * k - h.width / 2), round((y + (18 if y < 300 else 8)) * k)), h)
        mask = Image.new('L', im.size, 0); mask.paste(255, (round((x + 5) * k), round((y + 5) * k), round((x + 181) * k), round((y + hh - 5) * k)))
        im.paste(layer, (0, 0), Image.composite(layer.getchannel('A'), Image.new('L', im.size, 0), mask))
    f = Sheet(760, 720)
    for x in (186, 574): f.fill(oval(x, 612, 88, 88), '#231d30', rough=1.2); f.fill(oval(x, 612, 42, 42), '#f0dcb4', rough=.8); f.fill(oval(x, 612, 16, 16), '#cf3a2b', rough=.4)
    f.fill(oval(716, 480, 24, 28), '#fff3c4', rough=.6)
    im.alpha_composite(f.image())
    return im


def main(res):
    o = back().convert('RGBA').resize((S, S), Image.LANCZOS)
    b = bus().resize((round(760 * .93), round(720 * .93)), Image.LANCZOS)
    big = Image.new('RGBA', (S, S)); big.alpha_composite(b, ((S - b.width) // 2 - 6, 196))
    o.alpha_composite(big.rotate(8, Image.BICUBIC, center=(S / 2, 560)))
    o = o.convert('RGB')
    for n, d in (('mdpi', 48), ('hdpi', 72), ('xhdpi', 96), ('xxhdpi', 144), ('xxxhdpi', 192)):
        f = '%s/mipmap-%s' % (res, n); os.makedirs(f, exist_ok=True)
        o.resize((d * 108 // 48, d * 108 // 48), Image.LANCZOS).save(f + '/icon_back.png')
        m = Image.new('L', (S, S), 0); m.paste(255, (0, 0, S, S))
        import PIL.ImageDraw as D
        m = Image.new('L', (S, S), 0); D.Draw(m).rounded_rectangle((180, 180, 900, 900), 150, fill=255)
        q = o.copy(); q.putalpha(m); q.crop((180, 180, 900, 900)).resize((d, d), Image.LANCZOS).save(f + '/icon.png')
    o.save('/tmp/g/icon.png')


if __name__ == '__main__': main(sys.argv[1] if len(sys.argv) > 1 else os.path.join(os.path.dirname(os.path.abspath(__file__)), '..', 'android', 'res'))
