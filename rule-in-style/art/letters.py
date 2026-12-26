"""Bakes the plain lettering: assets/letters.png (one channel, soft edges) and assets/letters.txt (code x y width height left top advance, for size 64)."""
import sys
import numpy as np
from PIL import Image, ImageDraw, ImageFont
F = ImageFont.truetype(__file__.replace('letters.py', 'fonts/plain.ttf'), 64)
W, x, y, tall, rows, pad = 1024, 0, 0, 0, [], 6
im = Image.new('L', (W, 1024), 0)
chars = [chr(c) for c in range(32, 127)] + list('–’“”×•…é')
for c in chars:
    l, t, r, b = F.getbbox(c)
    w, h = r - l + 2 * pad, b - t + 2 * pad
    if x + w > W: x, y, tall = 0, y + tall, 0
    ImageDraw.Draw(im).text((x + pad - l, y + pad - t), c, font=F, fill=255)
    rows.append('%d %d %d %d %d %d %d %d' % (ord(c), x, y, w, h, l - pad, t - pad, round(F.getlength(c) * 16)))
    x, tall = x + w, max(tall, h)
# A slightly soft edge lets one picture serve every size.
from PIL import ImageFilter
im = im.crop((0, 0, W, y + tall)).filter(ImageFilter.GaussianBlur(1.6))
a = np.asarray(im)
Image.fromarray(np.dstack([a, a, a, np.full_like(a, 255)])).save(sys.argv[1] + '/letters.png')
open(sys.argv[1] + '/letters.txt', 'w').write('\n'.join(rows) + '\n')
print(im.size)
