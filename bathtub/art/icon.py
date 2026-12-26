"""The app's picture: icon.py ANDROID_RES. The bathtub, tiptoeing away on other people's feet."""
import sys, os
from things import *
from people import *
from PIL import Image, ImageDraw
def walking(s, k=1.0):
    """0, 0 is the floor under the middle of the tub."""
    s.push(0, 0, 0, k); lo, hi = s.lo, s.hi
    for x, w in ((-40, 'otto'), (34, 'crumb')):
        c = dict(WHO[w]); c['heat'] = (.9, .5, .9, .9, .98); c['limb'] = 17
        for d, f in ((-9, (x - 27, 0)), (9, (x + 26, -9))): leg(s, V(x + d * .4, -58), f, c, w, .5 if d < 0 else -.25, d < 0, False)
    s.push(0, -40, -.05, 1.55); s.lo, s.hi = .30, 1.05; bathtub(s); s.lo, s.hi = lo, hi; s.pop(); s.pop()
def icon():
    s = Sheet(256, 256, 4, 5, -128, -128); s.body(rect(-140, -140, 140, 140), .10, None, wob=.01); s.glow(0, -4, 78, .44); s.push(-3, 47, 0, .70); walking(s); s.pop()
    return Image.fromarray((show(s.T) * 255 + .5).astype(np.uint8))
if __name__ == '__main__':
    full = icon(); full.save('../build/icon.png')
    for d, k in (('mdpi', 1), ('hdpi', 1.5), ('xhdpi', 2), ('xxhdpi', 3), ('xxxhdpi', 4)):
        f = '%s/mipmap-%s' % (sys.argv[1], d); os.makedirs(f, exist_ok=True); full.resize((int(108 * k), int(108 * k)), Image.LANCZOS).save(f + '/icon_back.png')
        # The older, round icon: what the launchers show of the big one, cut out.
        n = int(48 * k); c = full.crop((full.width // 6, full.width // 6, full.width * 5 // 6, full.width * 5 // 6)).resize((n * 4, n * 4), Image.LANCZOS); a = Image.new('L', (n * 4, n * 4), 0)
        ImageDraw.Draw(a).rounded_rectangle((n * .16, n * .16, n * 3.84, n * 3.84), n * .9, fill=255); c.putalpha(a); c.resize((n, n), Image.LANCZOS).save(f + '/icon.png')
