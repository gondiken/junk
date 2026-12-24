"""The players' badges: the carved heads before a sunburst of two woods. Run from the game's folder:
Heads heads.png (desktop) takes the pictures of the heads, then portraits.py heads.png assets/faces.jpg"""
import sys
import numpy as np
from concurrent.futures import ProcessPoolExecutor
from PIL import Image
from scipy.ndimage import gaussian_filter
from inlay import *

N, CELL = 640, 256

# The two woods of each back, and how far it is turned.
BACKS = [((.62, .74, .52), (.52, .66, .44), 5),
         ((.93, .80, .55), (.86, .68, .42), 8),
         ((.70, .72, .50), (.58, .60, .40), 0),
         ((.93, .72, .45), (.86, .56, .34), 4),
         ((.50, .70, .68), (.40, .60, .60), 0),
         ((.42, .52, .46), (.32, .43, .39), 0),
         ((.88, .62, .46), (.78, .48, .38), 0),
         ((.66, .82, .84), (.50, .70, .76), 0),
         ((.90, .84, .66), (.80, .74, .56), 0),
         ((.92, .60, .48), (.84, .46, .38), 0),
         ((.42, .55, .60), (.34, .46, .52), 0),
         ((.90, .66, .34), (.80, .52, .26), 0),
         ((.55, .68, .56), (.45, .58, .47), 0),
         ((.96, .78, .66), (.90, .64, .56), 0),
         ((.95, .74, .70), (.86, .60, .60), 0),
         ((.22, .21, .34), (.16, .15, .26), 0),
         ((.30, .30, .44), (.22, .22, .35), 6)]


def back(i):
    p = Panel(N); a, b, turn = BACKS[i]
    for k in range(14):
        t0, t1 = np.radians(turn + k * 360 / 14), np.radians(turn + (k + 1) * 360 / 14 + .5)
        p.piece([(0, .25), (3 * np.cos(t0), .25 + 3 * np.sin(t0)), (3 * np.cos(t1), .25 + 3 * np.sin(t1))], a if k % 2 else b, 1, np.degrees((t0 + t1) / 2), seam=.7)
    return p.out(CELL)


if __name__ == "__main__":
    im = Image.new("RGB", (CELL * 5, CELL * 4), (60, 40, 25)); heads = Image.open(sys.argv[1])
    with ProcessPoolExecutor(4) as ex:
        for i, q in enumerate(ex.map(back, range(len(BACKS)))):
            h = np.asarray(heads.crop((i * CELL, 0, i * CELL + CELL, CELL)), np.float32) / 255; a = h[..., 3:]
            b = np.asarray(q, np.float32) / 255; dark = gaussian_filter(np.pad(a[..., 0], ((0, 0), (6, 6)))[:, :-12], 7)[..., None]
            im.paste(Image.fromarray(((b * (1 - .5 * dark) * (1 - a) + h[..., :3]).clip(0, 1) * 255).astype(np.uint8)), (i % 5 * CELL, i // 5 * CELL))
    im.save(sys.argv[2], quality=92, subsampling=0)
