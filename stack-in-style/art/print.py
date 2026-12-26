"""Plain print for the coach: print.py assets-dir. Writes the letters as distance fields in one picture, and where each lies in it."""
import sys, os, numpy as np, cv2
from PIL import Image, ImageDraw, ImageFont
HERE = os.path.dirname(os.path.abspath(__file__))
SET = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789.,!?:'-+×"
CELL, BIG, W = 64, 4, 1024
f = ImageFont.truetype(os.path.join(HERE, 'font', 'Andika-Bold.ttf'), 40 * BIG)
rows = -(-len(SET) // (W // CELL)); H = 512; out = np.zeros((H, W), np.uint8)
info = []
for i, c in enumerate(SET):
    im = Image.new('L', (CELL * BIG,) * 2)
    # Every letter stands 10 in from the left and 46 down, at 40 to the em.
    ImageDraw.Draw(im).text((10 * BIG, 46 * BIG), c, 255, f, anchor='ls'); a = (np.array(im) > 127).astype(np.uint8)
    d = cv2.distanceTransform(a, cv2.DIST_L2, 5) - cv2.distanceTransform(1 - a, cv2.DIST_L2, 5)
    s = cv2.resize(d.astype(np.float32), (CELL, CELL), interpolation=cv2.INTER_AREA) / BIG
    x, y = i % (W // CELL) * CELL, i // (W // CELL) * CELL
    out[y:y + CELL, x:x + CELL] = np.clip(128 + s * 24, 0, 255)
    info.append(f'{ord(c)} {f.getlength(c) / BIG / 40:.4f}')
info.append(f"32 {f.getlength(' ') / BIG / 40:.4f}")
Image.fromarray(out).convert('RGB').save(sys.argv[1] + '/art/print.png', optimize=True)
open(sys.argv[1] + '/art/print.txt', 'w').write('\n'.join(info) + '\n')
