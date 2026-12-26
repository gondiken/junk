"""The room's light as the lacquer sees it (assets/light.png) and the grain of the gold powder (assets/grain.png)."""
import sys
import numpy as np
from scipy.ndimage import gaussian_filter
from PIL import Image
out = sys.argv[1]; N = 256
# A mirror ball seen from above: middle is straight up, the edge is the horizon and what lies below it.
y, x = np.mgrid[0:N, 0:N]; u = (x + .5) / N * 2 - 1; v = 1 - (y + .5) / N * 2; r2 = u * u + v * v
z = (1 - r2) / (1 + r2); k = 1 + z; X, Y = u * k, v * k
az = np.arctan2(X, Y); el = np.arcsin(np.clip(z, -1, 1))
def pane(a0, a1, e0, e1, na, ne, bar):
    s = (az - a0) / (a1 - a0); t = (el - e0) / (e1 - e0); m = (s > 0) & (s < 1) & (t > 0) & (t < 1)
    fs, ft = (s * na) % 1, (t * ne) % 1
    return m * ((fs > bar) & (fs < 1 - bar) & (ft > bar * 1.2) & (ft < 1 - bar * 1.2)) * (0.75 + 0.25 * np.clip(t, 0, 1))
a = pane(-1.05, 0.15, .42, 1.02, 5, 4, .045) + .55 * pane(1.35, 2.2, .35, .85, 3, 3, .05) + .30 * pane(-2.9, -2.2, .3, .75, 3, 3, .05)
room = np.exp(-((el - .1) / .5) ** 2) * .05 + .02
sharp = np.clip(a + room, 0, 1)
soft = gaussian_filter(a + room, 13); soft = soft / soft.max()
lamp = np.exp(-(((az - 2.6 + np.pi) % (2 * np.pi) - np.pi) / .5) ** 2 - ((el - .75) / .28) ** 2)
o = np.stack([gaussian_filter(sharp, .7), soft, lamp, np.ones_like(soft)], -1)
Image.fromarray((np.clip(o, 0, 1) * 255).astype(np.uint8)).save(f'{out}/light.png')
# Grain: R even spread of thresholds with neighbours unlike each other, G a second one for each grain's own tilt, B slow cloudiness.
r = np.random.default_rng(7); M = 512
def even(a): o = np.empty(a.size); o[np.argsort(a.ravel())] = np.linspace(0, 1, a.size); return o.reshape(a.shape)
w = r.normal(size=(M, M)); g = even(gaussian_filter(w, .62, mode='wrap') - gaussian_filter(w, 1.8, mode='wrap'))
w2 = r.normal(size=(M, M)); g2 = even(gaussian_filter(w2, .75, mode='wrap')); c = even(gaussian_filter(r.normal(size=(M, M)), 22, mode='wrap'))
Image.fromarray((np.stack([g, g2, c, np.ones_like(c)], -1) * 255).astype(np.uint8)).save(f'{out}/grain.png')
