"""The app's icon: a bottle seen close, a flower of sand in it and the water that found it. icon.py <android/res folder>
Draws the picture, lets the game's own renderer pour it (desktop Icon), and cuts the sizes Android wants."""
import math
import os
import subprocess
import sys
import numpy as np
import skia
from PIL import Image, ImageDraw
import motifs as m
import pictures

RES = sys.argv[1]
s = skia.Surface(576, 1088)
p = m.Pen(s.getCanvas())
p.c.clear(m.col('#c4512b'))
for i, h in enumerate(['#d8642c', '#e88a38', '#f3b04c', '#f8c766', '#ee9a40', '#d4642c', '#a83c22', '#e08a3a', '#8c3020']):
    pictures.band(p, pictures.wave(380 + i * 78, 20, 1.3, i * 1.5), h)


def petals(r0, r1, wide, n, h, off=0.0):
    for i in range(n):
        with p.at(344, 640, 1, 360 / n * (i + off)):
            p.path('M 0 %f C %f %f %f %f 0 %f C %f %f %f %f 0 %f Z' % (-r0, -wide, -r0 - 20, -wide * 1.15, -r1, -r1, wide * 1.15, -r1, wide, -r0 - 20, -r0), h)


K, C = '#3a1e26', '#fbe6b8'
for w, h in ((58, C), (30, '#2f7f3a')):
    p.path('M 344 700 Q 356 800 344 930', h, w)
for w, h in ((26, C), (0, '#5cb03c')):
    q = 'M 350 850 Q 420 760 520 790 Q 470 880 350 872 Z'
    if w: p.path(q, h, w)
    p.path(q, h)
petals(20, 206, 84, 8, C)
petals(30, 188, 66, 8, '#e8304e')
petals(50, 150, 34, 8, '#b01c44')
p.oval(344, 640, 66, 66, C)
p.oval(344, 640, 54, 54, '#ffd23c')
p.oval(344, 640, 26, 26, '#e8902a')
p.poly([(226, 916), (462, 916), (448, 968), (240, 968)], C, )
p.poly([(236, 926), (452, 926), (440, 960), (248, 960)], '#c4562c')
p.poly([(250, 960), (438, 960), (420, 1060), (268, 1060)], C)
p.poly([(260, 966), (428, 966), (412, 1056), (276, 1056)], '#1ea0ee')
im = s.makeImageSnapshot().toarray(colorType=skia.kRGB_888x_ColorType)[:, :, :3]
Image.fromarray(np.ascontiguousarray(im)).save('build/icon_pic.png')
subprocess.run(['./run.sh', 'Icon', 'build/icon_pic.png', 'build/icon.png'], check=True)
full = Image.open('build/icon.png').convert('RGB')
for d, k in (('mdpi', 1), ('hdpi', 1.5), ('xhdpi', 2), ('xxhdpi', 3), ('xxxhdpi', 4)):
    f = '%s/mipmap-%s' % (RES, d)
    os.makedirs(f, exist_ok=True)
    full.resize((int(108 * k), int(108 * k)), Image.LANCZOS).save(f + '/icon_back.png')
    # The older, round icon: what the launchers show of the big one, cut out.
    n = int(48 * k)
    c = full.crop((full.width // 6, full.width // 6, full.width * 5 // 6, full.width * 5 // 6)).resize((n * 4, n * 4), Image.LANCZOS)
    a = Image.new('L', (n * 4, n * 4), 0)
    ImageDraw.Draw(a).rounded_rectangle((n * .16, n * .16, n * 3.84, n * 3.84), n * .9, fill=255)
    c.putalpha(a)
    c.resize((n, n), Image.LANCZOS).save(f + '/icon.png')
