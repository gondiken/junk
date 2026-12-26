"""The printed ground of the launcher icon; the engine on it is the game's own (./run.sh Icon)."""
import sys
import numpy as np, skia
from PIL import Image
from litho import *
from boards import oval, box

N = 1024
s = Sheet(N, N, '#1f4a7d', 11)
c = N / 2
for i in range(20):
    a, b = i * np.pi / 10, (i + .5) * np.pi / 10
    s.shape(path([(c, c), (c + 900 * np.cos(a), c + 900 * np.sin(a)), (c + 900 * np.cos(b), c + 900 * np.sin(b))]), '#2f66a3', None)
s.shape(oval(c, c, 306), '#f7ebcd', INK, 9, .7)
s.shape(oval(c, c, 280), '#f2c12e', INK, 8, .9)
for i in range(40):
    a, b = i * np.pi / 20, (i + .5) * np.pi / 20
    s.shape(path([(c + r * np.cos(q), c + r * np.sin(q)) for r, q in ((238, a), (262, a), (262, b), (238, b))]), INK, None)
for i in range(24):
    a = i * np.pi / 12
    s.stroke(path([(c + 60 * np.cos(a), c + 60 * np.sin(a)), (c + 216 * np.cos(a), c + 216 * np.sin(a))], False), '#c98f1c', 5)
f = s.finish(dots=9, slip=1.2, wear=.35)
Image.fromarray(f['col']).save(sys.argv[1] + '/icon_ink.png')
Image.fromarray(np.stack([f['nx'], f['ny'], f['metal']], -1)).save(sys.argv[1] + '/icon_press.png')
