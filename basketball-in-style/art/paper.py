#!/usr/bin/env python3
"""Paints assets/paper.png, a sheet that repeats without a seam. Red: fibres and tooth. Green: gouache laid on with a wide brush. Blue: slow blotches. Usage: paper.py assets"""
import sys
import numpy as np
from PIL import Image
N = 512; R = np.random.default_rng(7)


def noise(ax, ay, power=1.0):
    fx = np.fft.fftfreq(N)[None] * N; fy = np.fft.fftfreq(N)[:, None] * N; f = np.exp(-((fx / ax) ** 2 + (fy / ay) ** 2)) ; f[0, 0] = 0
    v = np.real(np.fft.ifft2(np.fft.fft2(R.standard_normal((N, N))) * f)); return v / v.std()


def norm(v, k): return np.clip(.5 + v / v.std() * k, 0, 1)


y, x = np.mgrid[0:N, 0:N].astype(float); paint = np.zeros((N, N))
for i in range(300):
    # One pull of the brush: a band with bristle marks along it that fades at both ends.
    a = R.normal(0, .16); cx, cy = R.uniform(0, N, 2); L, W = R.uniform(90, 210), R.uniform(14, 30)
    dx = (x - cx + N / 2) % N - N / 2; dy = (y - cy + N / 2) % N - N / 2; u = dx * np.cos(a) + dy * np.sin(a); v = -dx * np.sin(a) + dy * np.cos(a) + 3 * np.sin(u / 40 + i)
    m = np.clip((W - np.abs(v)) / 2.5, 0, 1) * np.clip((L - np.abs(u) + 14 * np.sin(v * .9 + i) + 10 * np.sin(v * 2.3)) / 26, 0, 1)
    k = R.normal(size=64); br = np.interp((v / W * 31.5 + 31.5), np.arange(64), k); tone = R.normal(0, 1) + .55 * br - .5 * np.exp(-((np.abs(v) - W + 2) / 1.8) ** 2) * -1
    paint = paint * (1 - m * .8) + tone * m * .8
grain = noise(160, 160) * .55 + noise(60, 200) * .35 + noise(200, 60) * .25
for i in range(420):
    cx, cy, a, L = R.uniform(0, N), R.uniform(0, N), R.uniform(0, np.pi), R.uniform(5, 16)
    t = np.linspace(-1, 1, 40); px = (cx + np.cos(a) * L * t + 3 * t * t).astype(int) % N; py = (cy + np.sin(a) * L * t).astype(int) % N; grain[py, px] += R.choice([-1.6, 1.8])
o = np.stack([norm(grain, .13), norm(paint, .19), norm(noise(3.2, 3.2), .2)], -1)
Image.fromarray((o * 255).astype('u1')).save(sys.argv[1] + '/paper.png'); print('ok')
