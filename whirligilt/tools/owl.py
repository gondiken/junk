"""The coach, an owl whose eyes are whirling tops, and the pictures of the lessons: owl.py <assets>. Three owls (looking, speaking, glad), then six lesson pictures, then the coach's small sign, awake and asleep."""
import sys
from lacquer import *
from PIL import Image

def feather(s, x, y, w, h, a, ch, v): s.fill(turned(petal(h, w, 0, 0, .55), a, x, y), ch, v, None if ch == SHELL else ('r', x, y, h, v * .25, v))
def eye(s, x, y, r, turn, shut=False):
    s.dot(x, y, r * 1.22, GOLD, 0); s.fill(ring(r * 1.08, r * 1.22, x, y), GOLD, 1)
    if shut: s.brush(smooth([(x - r * .8, y - r * .05), (x, y + r * .5), (x + r * .8, y - r * .05)]), r * .24, GOLD); return
    s.dot(x, y, r, SHELL, 1); curl(s, x, y, r * .72, turn, 1.6, r * .20, 1, GOLD, 0); s.dot(x, y, r * .26, GOLD, 0); s.dot(x - r * .08, y - r * .1, r * .09, SHELL, 1)
def owl(s, mood):
    """Stands in a square of 340 with its middle at 0, 0."""
    up = mood == 'glad'
    # Wings first, they lie behind the body.
    for k in (-1, 1):
        lift = 1.05 if up else .0
        if mood == 'speak' and k > 0: lift = .85
        for i in range(5):
            a = math.pi - k * (.30 + i * .16) - k * lift * (1.0 + i * .06); feather(s, k * 62, -8 + i * 5, 34, 112 - i * 9, a, GOLD if i % 2 == 0 else RED, .95)
    # Tail and feet
    for i in (-1, 0, 1): feather(s, i * 13, 78, 28, 62, math.pi - i * .22, RED, .9)
    # Body
    body = skia.Path(); body.moveTo(0, -128); body.cubicTo(66, -128, 96, -84, 92, -20); body.cubicTo(90, 60, 52, 112, 0, 114); body.cubicTo(-52, 112, -90, 60, -92, -20); body.cubicTo(-96, -84, -66, -128, 0, -128); body.close()
    s.fill(body, GOLD, 0); s.fill(body, GOLD, .62, (0, -120, .95, 0, 110, .38))
    # Breast: rows of small scales
    chest = skia.Path(); chest.addOval(skia.Rect.MakeXYWH(-58, -18, 116, 122)); s.fill(chest, GOLD, 0)
    for r in range(5):
        n = [5, 5, 4, 4, 2][r]
        for i in range(n):
            x = (i - (n - 1) / 2) * 22; y = 2 + r * 20
            s.fill(ribbon(smooth([(x - 9, y - 4), (x, y + 8), (x + 9, y - 4)], 8), taper(5.5, .3, .3)), GOLD if (r + i) % 3 else SHELL, 1)
    for k in (-1, 1):
        for i in (-1, 0, 1): s.brush([(k * 24 + i * 9, 108), (k * 24 + i * 13, 128)], 7, GOLD)
    # Ears
    for k in (-1, 1): s.fill(poly([(k * 30, -112), (k * 88, -150), (k * 80, -72)]), GOLD, 1); s.fill(poly([(k * 48, -110), (k * 78, -132), (k * 74, -92)]), RED, 1)
    s.brush(smooth([(-84, -72), (-40, -98), (0, -70), (40, -98), (84, -72)], 14), 11, RED)
    for k in (-1, 1): eye(s, k * 40, -56, 33, .6 + k)
    # Beak
    if mood == 'look': s.fill(poly([(-12, -34), (12, -34), (0, -6)]), RED, 1); s.fill(poly([(-6, -31), (6, -31), (0, -16)]), GOLD, 1)
    else: s.fill(poly([(-13, -36), (13, -36), (0, -16)]), RED, 1); s.fill(poly([(-9, -10), (9, -10), (0, 4)]), RED, 1); s.fill(poly([(-7, -34), (7, -34), (0, -24)]), GOLD, 1)

def bowl(s, gold=None, red=None, dip=None):
    s.fill(ring(66, 72), GOLD, .55)
    def arc(a, ch, w): s.brush([(69 * math.cos(a + t / 10 * .55), 69 * math.sin(a + t / 10 * .55)) for t in range(-10, 11)], w, ch)
    if dip is not None: arc(dip, GOLD, 0.1); s.fill(ribbon([(69 * math.cos(dip + t / 10 * .5), 69 * math.sin(dip + t / 10 * .5)) for t in range(-10, 11)], 14), GOLD, 0)
    if gold is not None: arc(gold, GOLD, 17)
    if red is not None: arc(red, RED, 17)
def spin(s, x, y, r, mine, left=None):
    s.dot(x, y, r, RED if mine else SHELL, 1); s.fill(ring(r * .55, r * .68, x, y), GOLD, 1 if mine else 0); s.dot(x, y, r * .2, GOLD, 1 if mine else 0)
    if left is not None: s.brush([(x + r * 1.5 * math.sin(t / 30 * left * 6.283), y - r * 1.5 * math.cos(t / 30 * left * 6.283)) for t in range(31)], 6, GOLD if mine else SHELL)
def arrow(s, x0, y0, x1, y1, ch=GOLD):
    a = math.atan2(y1 - y0, x1 - x0); s.brush([(x0, y0), (x1, y1)], 8, ch); s.fill(poly([(x1 + 13 * math.cos(a), y1 + 13 * math.sin(a)), (x1 + 13 * math.cos(a + 2.2), y1 + 13 * math.sin(a + 2.2)), (x1 + 13 * math.cos(a - 2.2), y1 + 13 * math.sin(a - 2.2))]), ch, 1)
def lesson(s, k):
    if k == 0: bowl(s, gold=-.6); spin(s, -38, 26, 17, True); arrow(s, -17, 12, 8, -5); spin(s, 40, -27, 15, False)
    if k == 1: bowl(s, red=2.5); spin(s, -44, 33, 17, True); arrow(s, -22, 17, -4, 4); s.fill(ring(8, 12, 12, -8), GOLD, 1); spin(s, 24, 34, 13, False)
    if k == 2: bowl(s); spin(s, 0, 0, 20, True, .72)
    if k == 3: bowl(s, dip=-.75, gold=-.75); spin(s, -26, 24, 17, True); arrow(s, -6, 6, 34, -32); spin(s, 14, -12, 0.1, False); s.dot(52, -49, 11, SHELL)
    if k == 4: bowl(s, gold=-.6, red=2.6); spin(s, 0, 0, 17, True); spin(s, 38, -26, 13, False)
    if k == 5: bowl(s); spin(s, -8, 24, 17, True); spin(s, -32, -26, 14, False); spin(s, 34, -20, 14, False)
if __name__ == '__main__':
    s = Sheet(2048, 1024, 2)
    for i, m in enumerate(('look', 'speak', 'glad')): s.save(); s.move(170 + 340 * i, 176, 0, 1.06 if m == 'look' else 1.0); owl(s, m); s.restore()
    for k in range(6): s.save(); s.move(80 + 160 * k, 428); lesson(s, k); s.restore()
    Image.fromarray(s.array()).resize((1024, 512), Image.LANCZOS).save(sys.argv[1] + '/owl.png')
