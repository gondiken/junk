"""Draws lettering as distance fields for bake.c: words.py out-dir. One file a word: width, height, then distances in letter heights."""
import sys, os, numpy as np, cv2
from PIL import Image, ImageDraw, ImageFont
FONT = os.path.join(os.path.dirname(os.path.abspath(__file__)), 'font', 'Chango.ttf')
def field(text, out):
    size = 200; f = ImageFont.truetype(FONT, size); l, t, r, b = f.getbbox(text)
    asc, _ = f.getmetrics(); pad = 40; w = r - l + 2 * pad; h = 330
    im = Image.new('L', (w, h)); ImageDraw.Draw(im).text((pad - l, 240 - asc), text, 255, f)
    a = (np.array(im) > 127).astype(np.uint8)
    d = cv2.distanceTransform(1 - a, cv2.DIST_L2, 5) - cv2.distanceTransform(a, cv2.DIST_L2, 5)
    with open(out, 'wb') as o: np.array([w, h], np.int32).tofile(o); (d / size).astype(np.float32).tofile(o)
if __name__ == '__main__':
    out = sys.argv[1]
    for i, (name, text) in enumerate(l.rstrip('\n').split('=') for l in open(os.path.join(os.path.dirname(os.path.abspath(__file__)), 'words.txt'))): field(text, f'{out}/{name}.sdf')
