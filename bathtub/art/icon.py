"""The app's picture: icon.py ANDROID_RES. The bathtub, tiptoeing away on other people's feet."""
import sys, os
from things import *
from people import *
from PIL import Image, ImageDraw
def walking(s, k=1.0):
    """0, 0 is the floor under the middle of the tub."""
    s.push(0, 0, 0, k)
    for x, w in ((-44, 'otto'), (30, 'finn')):
        for d, f in ((-9, (x - 26, 0)), (9, (x + 28, -3))): leg(s, (x + d * .4, -52), f, 12, .1 if d > 0 else .35, 17, w, .5 if d < 0 else -.15, d < 0)
    s.push(0, -38, -.04, 1.55); THINGS['bathtub'](s); s.pop(); s.pop()
def icon():
    s = Sheet(256, 256, 4, 5, -128, -128); s.wash(rect(-140, -140, 140, 140), .95, pool=1.1, edge=0, wob=3); z = oval(2, -8, 60, 58, lop=.06, seed=4); s.paper(z, 0); s.wash(z, 1.0, yellow=True, pool=.9, wob=2.5); s.pen(z, 2.4, closed=True)
    s.push(-1, 46, 0, .69); walking(s); s.pop(); return s.image()
if __name__ == '__main__':
    full = icon(); full.save('../build/icon.png')
    for d, k in (('mdpi', 1), ('hdpi', 1.5), ('xhdpi', 2), ('xxhdpi', 3), ('xxxhdpi', 4)):
        f = '%s/mipmap-%s' % (sys.argv[1], d); os.makedirs(f, exist_ok=True); full.resize((int(108 * k), int(108 * k)), Image.LANCZOS).save(f + '/icon_back.png')
        # The older, round icon: what the launchers show of the big one, cut out.
        n = int(48 * k); c = full.crop((full.width // 6, full.width // 6, full.width * 5 // 6, full.width * 5 // 6)).resize((n * 4, n * 4), Image.LANCZOS); a = Image.new('L', (n * 4, n * 4), 0)
        ImageDraw.Draw(a).rounded_rectangle((n * .16, n * .16, n * 3.84, n * 3.84), n * .9, fill=255); c.putalpha(a); c.resize((n, n), Image.LANCZOS).save(f + '/icon.png')
