"""Draws the letters as distance pictures: letters.py <TitanOne font file> <Baloo2 font file, extra bold>. Writes assets/letters.bin:
size of the picture; for each of the two fonts the count, and for each letter its code, place in the picture, offsets and step (in 1/1000 of the letter height); then the picture, one byte a dot."""
import os, struct, sys
import numpy as np
from PIL import Image, ImageDraw, ImageFont
from scipy.ndimage import distance_transform_edt

CHARS = [chr(c) for c in range(33, 127)] + list('ñÑéÉ’‘“”…×·–')
W, H, EM, UP, R = 1024, 1024, 64, 6, 8          # picture, dots a letter height, how much finer it is drawn, reach of the distance in dots
pic = np.zeros((H, W), 'u1')
x = y = row = 0
head = struct.pack('<ii', W, H)
for f in sys.argv[1:3]:
    font = ImageFont.truetype(f, EM * UP)
    space = font.getlength(' ')
    out = [struct.pack('<5h2h', 32, 0, 0, 0, 0, 0, 0) + struct.pack('<h', round(space / EM / UP * 1000))]
    for c in CHARS:
        l, t, r, b = font.getbbox(c, anchor='ls')
        w, h = (r - l) + 2 * R * UP, (b - t) + 2 * R * UP
        w, h = -(-w // UP) * UP, -(-h // UP) * UP
        im = Image.new('L', (w, h), 0)
        ImageDraw.Draw(im).text((R * UP - l, R * UP - t), c, 255, font, anchor='ls')
        a = np.asarray(im) > 127
        d = (distance_transform_edt(a) - distance_transform_edt(~a)) / UP
        d = d.reshape(h // UP, UP, w // UP, UP).mean((1, 3))
        q = np.clip(d / R * 127 + 128, 0, 255).astype('u1')
        h, w = q.shape
        if x + w > W:
            x, y, row = 0, y + row, 0
        assert y + h <= H, 'full'
        pic[y:y + h, x:x + w] = q
        out.append(struct.pack('<8h', ord(c), x, y, w, h, round((l / UP - R) / EM * 1000), round((t / UP - R) / EM * 1000), round(font.getlength(c) / EM / UP * 1000)))
        x, row = x + w, max(row, h)
    head += struct.pack('<i', len(out)) + b''.join(out)
open(os.path.join(os.path.dirname(os.path.abspath(__file__)), '../assets/letters.bin'), 'wb').write(head + pic.tobytes())
print('filled down to', y + row)
