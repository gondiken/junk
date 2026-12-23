#!/usr/bin/env python3
"""Draws the launcher icon (adaptive: background and foreground). Usage: make_icon.py <android/res>"""
import os, sys
import numpy as np
from PIL import Image

N = 1296
y, x = np.mgrid[0:N, 0:N] / N * 108 - 54
back = np.zeros((N, N, 3))
d = x * .94 + y * .34
back[:] = np.where((np.floor(d / 12) % 2 == 0)[..., None], (110, 190, 86), (96, 176, 76))
r = np.hypot(x, y)
back = np.where((np.abs(r - 43) < 1.1)[..., None], (232, 246, 224), back)
c = np.array([0, -1.0]); R = 23
bx, by = (x - c[0]) / R, (y - c[1]) / R
rr = bx ** 2 + by ** 2
z = np.sqrt(np.clip(1 - rr, 0, 1))
v = np.stack([bx, -by, z], -1)
ax, ay = .52, -.42
Ry = np.array([[np.cos(ay), 0, np.sin(ay)], [0, 1, 0], [-np.sin(ay), 0, np.cos(ay)]])
Rx = np.array([[1, 0, 0], [0, np.cos(ax), -np.sin(ax)], [0, np.sin(ax), np.cos(ax)]])
q = np.abs(v @ (Ry @ Rx))
A, B = .5257311, .8506508
m = np.maximum.reduce([q @ (0, A, B), q @ (A, B, 0), q @ (B, 0, A)])
k = np.clip((m - .925) / .012 + .5, 0, 1)[..., None]
seam = np.clip(1 - np.abs(m - .795) / .012, 0, 1)[..., None] * .30
col = (np.array([252, 249, 240]) * (1 - seam) + np.array([90, 100, 120]) * seam) * (1 - k) + np.array([34, 42, 66]) * k
light = np.clip(v @ (np.array([-.45, .7, .56]) / np.linalg.norm([-.45, .7, .56])), 0, 1)[..., None]
col = col * (.62 + .42 * light)
a = np.clip((1 - np.sqrt(rr)) * R * 3, 0, 1)
sh = np.clip(1.25 - np.hypot((x - 7) / 23, (y - 24) / 6.5), 0, .32) * (1 - a)
alpha = a + sh
rgb = np.where(a[..., None] > 0, col * np.where(alpha > 0, a / np.maximum(alpha, 1e-6), 0)[..., None] + np.array([16, 50, 20]) * np.where(alpha > 0, sh / np.maximum(alpha, 1e-6), 1)[..., None], (16, 50, 20))
bk = Image.fromarray(np.clip(back, 0, 255).astype(np.uint8))
fr = Image.fromarray(np.dstack([np.clip(rgb, 0, 255), alpha * 255]).astype(np.uint8), "RGBA")
for name, px in (("mdpi", 108), ("hdpi", 162), ("xhdpi", 216), ("xxhdpi", 324), ("xxxhdpi", 432)):
    p = os.path.join(sys.argv[1], "mipmap-" + name)
    os.makedirs(p, exist_ok=True)
    bk.resize((px, px), Image.LANCZOS).save(os.path.join(p, "icon_back.png"))
    fr.resize((px, px), Image.LANCZOS).save(os.path.join(p, "icon_front.png"))
if len(sys.argv) > 2:
    o = bk.convert("RGBA"); o.alpha_composite(fr); o.crop((216, 216, 1080, 1080)).resize((432, 432)).save(sys.argv[2])
