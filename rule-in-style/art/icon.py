"""Cuts the app's icon into the sizes Android wants: icon.py <picture from desktop Icon> <android/res folder>"""
import os
import sys
from PIL import Image, ImageDraw

full = Image.open(sys.argv[1]).convert('RGB')
for d, k in (('mdpi', 1), ('hdpi', 1.5), ('xhdpi', 2), ('xxhdpi', 3), ('xxxhdpi', 4)):
    f = '%s/mipmap-%s' % (sys.argv[2], d)
    os.makedirs(f, exist_ok=True)
    full.resize((int(108 * k), int(108 * k)), Image.LANCZOS).save(f + '/icon_back.png')
    # The older icon: what the launchers show of the big one, cut out.
    n = int(48 * k)
    c = full.crop((full.width // 6, full.width // 6, full.width * 5 // 6, full.width * 5 // 6)).resize((n * 4, n * 4), Image.LANCZOS)
    a = Image.new('L', (n * 4, n * 4), 0)
    ImageDraw.Draw(a).rounded_rectangle((n * .16, n * .16, n * 3.84, n * 3.84), n * .9, fill=255)
    c.putalpha(a)
    c.resize((n, n), Image.LANCZOS).save(f + '/icon.png')
