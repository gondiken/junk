"""Turns the picture from desktop Icon into launcher icons: icon.py picture.png android/res [preview.png]"""
import os
import sys
from PIL import Image, ImageDraw

m = Image.open(sys.argv[1]).convert('RGB')
n = m.width
a, b = n * 11 // 72, n - n * 11 // 72


def cut(shape, s):
    q = m.crop((a, a, b, b)).resize((s * 2, s * 2), 3)
    k = Image.new('L', q.size, 0)
    d = ImageDraw.Draw(k)
    if shape == 'round':
        d.ellipse((0, 0, 2 * s - 1, 2 * s - 1), fill=255)
    else:
        d.rounded_rectangle((0, 0, 2 * s - 1, 2 * s - 1), s // 2, fill=255)
    q.putalpha(k)
    return q.resize((s, s), 3)


for d, s in (('xxhdpi', 324), ('xxxhdpi', 432)):
    os.makedirs('%s/mipmap-%s' % (sys.argv[2], d), exist_ok=True)
    m.resize((s, s), 3).save('%s/mipmap-%s/icon_print.png' % (sys.argv[2], d))
    # Older phones: the middle, with rounded corners.
    cut('square', s * 4 // 9).save('%s/mipmap-%s/icon.png' % (sys.argv[2], d))
if len(sys.argv) > 3:
    o = Image.new('RGB', (760, 520), 'white')
    for s, x, y in ((480, 20, 20), (96, 560, 60), (48, 580, 220)):
        q = cut('round', s)
        o.paste(q, (x, y), q)
    o.save(sys.argv[3])
