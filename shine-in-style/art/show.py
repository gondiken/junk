"""Draws laid pictures flat, to look at them: show.py out.png a.bin b.bin ..."""
import sys, numpy as np, cv2
def flat(f, k=1000 / 500, z=44):
    b = np.frombuffer(open(f, 'rb').read(), dtype=[('x', '>i2'), ('y', '>i2'), ('a', '>i2'), ('w', 'u1'), ('h', 'u1'), ('r', 'u1'), ('g', 'u1'), ('b', 'u1'), ('m', 'u1'), ('q', 'u1', 4)]); x, y = b['x'] / 500., b['y'] / 500.; H = y.max() + .2; im = np.full((int(H * z), int((x.max() + .2) * z), 3), 40, np.uint8)
    for q, u, v in zip(b, x, y): cv2.fillPoly(im, [(cv2.boxPoints(((float(u * z), float((H - v) * z)), (float(q['w'] / 500 * z * .93), float(q['h'] / 500 * z * .93)), -np.degrees(q['a'] / 1e4))) * 8).astype(np.int32)], (int(q['b']), int(q['g']), int(q['r'])), cv2.LINE_AA, 3)
    return im
L = [flat(f) for f in sys.argv[2:]]; h = max(i.shape[0] for i in L); cv2.imwrite(sys.argv[1], np.hstack([cv2.copyMakeBorder(i, h - i.shape[0], 0, 0, 12, cv2.BORDER_CONSTANT) for i in L]))
