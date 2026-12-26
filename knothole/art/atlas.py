"""Letters and small signs as one distance-field picture, atlas.bin. Usage: atlas.py MarkoOne.ttf assets/atlas.bin"""
import struct
import sys
import zlib
import numpy as np
from PIL import Image, ImageDraw, ImageFont
from scipy.ndimage import distance_transform_edt
from inlay import smooth, ellipse

W, H, SIZE, UP, SPREAD = 1024, 528, 52, 8, 7
CHARS = "".join(chr(c) for c in range(32, 127)) + "\u2019\u2013\u00d7\u00b7"


def star(n, r0, r1, turn=-90):
    return [(np.cos(np.radians(turn + i * 180 / n)) * (r0 if i % 2 == 0 else r1), np.sin(np.radians(turn + i * 180 / n)) * (r0 if i % 2 == 0 else r1)) for i in range(2 * n)]


def shift(p, x, y, s=1):
    return [(a * s + x, b * s + y) for a, b in p]


# Each sign is a list of shapes from -1 to 1 (y down); a shape led by "-" cuts away.
SIGNS = {
    "back": [[(.35, -.75), (.62, -.48), (.12, 0), (.62, .48), (.35, .75), (-.45, 0)]],
    "flag": [[(-.42, -.9), (-.28, -.9), (-.28, .62), (-.42, .62)], smooth([(-.28, -.86), (.2, -.72), (.72, -.5), (.2, -.26), (-.28, -.12)], n=6), "-", ellipse(-.35, .72, .5, .12), "+", ellipse(-.35, .74, .42, .13)],
    "bag": [smooth([(-.42, -.25), (.42, -.25), (.5, .35), (.36, .88), (-.36, .88), (-.5, .35)], n=8), [(-.3, -.32), (-.38, -.86), (-.1, -.92), (-.14, -.32)], ellipse(.12, -.62, .17, .2), [(.08, -.5), (.2, -.5), (.2, -.32), (.08, -.32)], "-", [(-.44, -.02), (.44, -.02), (.45, .07), (-.45, .07)], ellipse(0, .45, .2, .2)],
    "map": [[(-.85, -.55), (-.3, -.75), (-.3, .55), (-.85, .75)], [(-.24, -.75), (.24, -.55), (.24, .75), (-.24, .55)], [(.3, -.55), (.85, -.75), (.85, .55), (.3, .75)], "-", ellipse(.0, .05, .13, .13), ellipse(.55, -.15, .1, .1), ellipse(-.55, .2, .1, .1)],
    "sound": [[(-.8, -.28), (-.45, -.28), (0, -.7), (0, .7), (-.45, .28), (-.8, .28)], ellipse(0, 0, .82, .82), "-", ellipse(0, 0, .66, .66), [(-1, -1), (.18, -1), (.18, 1), (-1, 1)], "+", [(-.8, -.28), (-.45, -.28), (0, -.7), (0, .7), (-.45, .28), (-.8, .28)], ellipse(.12, 0, .3, .34), "-", [(-1, -1), (.0, -1), (.0, 1), (-1, 1)], "+", [(-.8, -.28), (-.45, -.28), (0, -.7), (0, .7), (-.45, .28), (-.8, .28)]],
    "note": [ellipse(-.42, .55, .3, .22, -20), ellipse(.42, .38, .3, .22, -20), [(-.26, .5), (-.26, -.7), (.7, -.88), (.7, .35), (.56, .35), (.56, -.45), (-.12, -.32), (-.12, .5)]],
    "buzz": [[(-.34, -.7), (.34, -.7), (.34, .7), (-.34, .7)], [(-.66, -.42), (-.52, -.42), (-.52, .42), (-.66, .42)], [(.52, -.42), (.66, -.42), (.66, .42), (.52, .42)], [(-.94, -.22), (-.8, -.22), (-.8, .22), (-.94, .22)], [(.8, -.22), (.94, -.22), (.94, .22), (.8, .22)], "-", [(-.22, -.52), (.22, -.52), (.22, .36), (-.22, .36)]],
    "leaf": [smooth([(0, -.95), (.42, -.35), (.45, .2), (0, .72), (-.45, .2), (-.42, -.35)]), [(-.05, .6), (.05, .6), (.07, .98), (-.07, .98)], "-", [(-.03, -.6), (.03, -.6), (.045, .66), (-.045, .66)]],
    "feather": [smooth([(-.55, .75), (-.5, .1), (-.05, -.55), (.7, -.92), (.72, -.4), (.35, .15), (-.15, .5)]), [(-.62, .62), (-.52, .7), (-.78, .96), (-.88, .88)], "-", [(-.6, .7), (.5, -.72), (.54, -.68), (-.54, .74)], [(.1, .1), (.6, .1), (.18, -.02)], [(-.15, .35), (.3, .42), (-.05, .24)]],
    "check": [[(-.75, .05), (-.5, -.2), (-.18, .14), (.52, -.62), (.78, -.38), (-.18, .66)]],
    "again": [ellipse(0, .05, .78, .78), "-", ellipse(0, .05, .54, .54), [(0, 0), (.2, -1), (1, -1), (1, .0)], "+", [(.08, -1.0), (.62, -.62), (.08, -.24)]],
    "cross": [[(-.7, -.5), (-.5, -.7), (0, -.2), (.5, -.7), (.7, -.5), (.2, 0), (.7, .5), (.5, .7), (0, .2), (-.5, .7), (-.7, .5), (-.2, 0)]],
    "club0": [smooth([(-.78, .1), (-.5, -.38), (.1, -.42), (.52, -.2), (.6, .25), (.3, .55), (-.4, .55)]), [(.42, -.1), (.66, -.95), (.8, -.92), (.6, .1)], "-", [(-.3, .1), (.3, .1), (.3, .16), (-.3, .16)]],
    "club1": [[(-.62, .62), (-.56, -.05), (.44, .28), (.5, .62)], [(.32, .35), (.56, -.95), (.7, -.92), (.5, .5)], "-", [(-.44, .32), (.2, .42), (.2, .46), (-.44, .37)], [(-.44, .45), (.2, .52), (.2, .56), (-.44, .5)]],
    "club2": [smooth([(-.66, .55), (-.62, -.25), (-.3, -.42), (.2, .05), (.52, .4), (.4, .68), (-.3, .74)], n=8), [(.3, .4), (.52, -.95), (.66, -.92), (.5, .5)], "-", [(-.46, .1), (.0, .22), (.0, .26), (-.46, .15)], [(-.46, .26), (.12, .37), (.12, .41), (-.46, .31)], [(-.46, .42), (.2, .52), (.2, .56), (-.46, .47)]],
    "club3": [[(-.8, .3), (.6, .3), (.6, .62), (-.8, .62)], [(.3, .34), (.4, -.95), (.54, -.95), (.46, .34)], "-", ellipse(-.12, .3, .1, .1)],
    "ball": [ellipse(0, 0, .8, .8), "-"] + [ellipse(x, y, .1, .1) for x, y in ((0, 0), (.4, 0), (-.4, 0), (.2, .35), (-.2, .35), (.2, -.35), (-.2, -.35))],
    "crown": [[(-.75, .55), (-.85, -.4), (-.4, .02), (0, -.65), (.4, .02), (.85, -.4), (.75, .55)], ellipse(0, -.72, .12, .12), ellipse(-.86, -.48, .1, .1), ellipse(.86, -.48, .1, .1)],
    "level": [ellipse(-.55, .45, .22, .22), ellipse(0, .15, .27, .27), ellipse(.58, -.3, .34, .34)],
    "solo": [ellipse(0, -.5, .34, .34), smooth([(-.55, .85), (-.45, .15), (0, -.05), (.45, .15), (.55, .85)], n=8)],
}


def main(font, out):
    px = np.zeros((H, W), np.uint8)
    rec = []
    cx = cy = 1
    row = 0
    f = ImageFont.truetype(font, SIZE * UP)

    def place(big, ox, oy, adv, code):
        nonlocal cx, cy, row
        h, w = big.shape[0] // UP, big.shape[1] // UP
        m = big > 127
        d = np.where(m, distance_transform_edt(m), -distance_transform_edt(~m))[UP // 2::UP, UP // 2::UP][:h, :w] / UP
        if cx + w + 1 > W:
            cx, cy, row = 1, cy + row + 1, 0
        px[cy:cy + h, cx:cx + w] = np.clip((d / SPREAD * .5 + .5) * 255, 0, 255)
        rec.append((code, cx, cy, w, h, ox, oy, adv))
        cx += w + 1
        row = max(row, h)

    for c in CHARS:
        adv = f.getlength(c) / UP
        x0, y0, x1, y1 = f.getbbox(c, anchor="ls")
        if x1 <= x0:
            rec.append((ord(c), 0, 0, 0, 0, 0, 0, adv))
            continue
        ox, oy = int(np.floor(x0 / UP)) - SPREAD, int(np.floor(y0 / UP)) - SPREAD
        w, h = int(np.ceil(x1 / UP)) + SPREAD - ox, int(np.ceil(y1 / UP)) + SPREAD - oy
        im = Image.new("L", (w * UP, h * UP))
        ImageDraw.Draw(im).text((-ox * UP, -oy * UP), c, font=f, fill=255, anchor="ls")
        place(np.asarray(im), ox, oy, adv, ord(c))
    S = 84
    for i, (name, shapes) in enumerate(SIGNS.items()):
        im = Image.new("L", (S * UP, S * UP))
        dr, fill = ImageDraw.Draw(im), 255
        for s in shapes:
            if isinstance(s, str):
                fill = 0 if s == "-" else 255
                continue
            dr.polygon([((x * .42 + .5) * S * UP, (y * .42 + .5) * S * UP) for x, y in s], fill=fill)
        place(np.asarray(im), 0, 0, S, 0xE000 + i)
    with open(out, "wb") as o:
        o.write(zlib.compress(struct.pack(">iiii", W, H, SIZE, len(rec)) + b"".join(struct.pack(">i7f", *r) for r in rec) + px.tobytes(), 9))
    print("used", cy + row, "of", H, "signs", {n: hex(0xE000 + i) for i, n in enumerate(SIGNS)})
    Image.fromarray(px[:cy + row]).save("/tmp/atlas.png")


main(sys.argv[1], sys.argv[2])
