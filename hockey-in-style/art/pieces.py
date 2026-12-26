"""Carves the pieces: pages, knights, bishops, rooks, queens, kings, keepers, the coach and those who watch.
usage: pieces.py OUT.bin [name ...]   A piece is about one unit high, stands on y = 0 and looks along z."""
import sys
from concurrent.futures import ProcessPoolExecutor
import numpy as np
from sdf import *

S, C = np.sin, np.cos


def folds(n, deep, y0, y1, turn=0.0):
    """Hanging pleats, deeper towards the hem."""
    def f(a, y):
        t = np.clip((y1 - y) / (y1 - y0), 0, 1)
        w = np.abs(S(a * n / 2 + turn + 0.5 * S(y * 9)))
        return (deep * t * (w ** 0.7 - 0.6)).astype(F)
    return f


def runners(b, long, apart, y=0.0, back=0.0):
    """Two steel blades, curled up in front, under a carved foot."""
    for s in (-1, 1):
        x = s * apart
        pts = [(x, y + 0.012, -long + back), (x, y + 0.004, -long * 0.8 + back), (x, y + 0.004, long * 0.75), (x, y + 0.02, long * 0.98), (x, y + 0.055, long * 1.10), (x, y + 0.075, long * 1.04)]
        b.add(b.path(pts, 0.009), STEEL)
        for z in (-long * 0.55 + back, long * 0.5):
            b.add(b.box((x, y + 0.035, z), (0.008, 0.035, 0.03), 0.004), STEEL)


def foot(b, rx, rz, y=0.055, mat=ROBE):
    e = b.ball((0, y + 0.02, 0), (rx, 0.5, rz))
    b.add(np.maximum(np.sqrt((b.x / rx) ** 2 + (b.z / rz) ** 2) * min(rx, rz) - min(rx, rz), np.abs(b.y - y - 0.018) - 0.018) - 0.006, mat)
    q = (np.sqrt((b.x / rx) ** 2 + (b.z / rz) ** 2) - 1) * min(rx, rz)
    b.groove(np.sqrt(q ** 2 + (b.y - y - 0.02) ** 2) - 0.006, 0.006, 0.006, mat=INK)


def robe(b, w=0.2, flat=0.86, pleats=13, belt=True, top=0.655, cape=True, hem=0.085, belly=0.0):
    ys = [hem, hem + 0.03, 0.22, 0.40, 0.50, 0.58, 0.63, top, top + 0.03]
    k = w / 0.2
    rs = [0.205 * k, 0.2 * k, 0.178 * k, (0.150 + belly) * k, 0.158 * k, 0.172 * k, 0.158 * k, 0.110 * k, 0.05]
    b.add(b.turned(ys, rs, flat, fold=folds(pleats, 0.028, hem, 0.42)), ROBE, 0.012)
    # A band with a line of small drilled rings round the hem.
    r = np.sqrt(b.x ** 2 + (b.z / flat) ** 2)
    out = r > 0.10 * k
    b.groove(b.y - hem - 0.052, 0.005, 0.005, out & (b.y < 0.2), INK)
    if belt:
        b.add(b.turned([0.392, 0.40, 0.425, 0.432], [(0.150 + belly) * k, (0.164 + belly) * k, (0.164 + belly) * k, (0.150 + belly) * k], flat), TRIM, 0.004)
        a = np.arctan2(b.x, b.z / flat)
        b.groove(np.sqrt(((((a * 5 + 100 * np.pi) % (np.pi / 2)) - np.pi / 4) * 0.032) ** 2 + (b.y - 0.4125) ** 2) - 0.006, 0.006, 0.004, r > 0.12 * k, INK)
    if cape:
        # A short cape over the shoulders with a hem that waves.
        a = np.arctan2(b.x, b.z / flat)
        rim = 0.485 + 0.012 * np.abs(S(a * 7)) - 0.03 * C(a)
        c = b.turned([0.44, 0.50, 0.56, 0.62, top + 0.015, top + 0.045], [0.198 * k, 0.196 * k, 0.190 * k, 0.166 * k, 0.110 * k, 0.05], flat, fold=lambda a, y: (0.007 * np.abs(S(a * 7)) * np.clip((0.62 - y) / 0.14, 0, 1)).astype(F))
        c = np.maximum(c, rim - b.y)
        # Open in front.
        c = np.maximum(c, np.minimum(b.z, (0.030 + (0.60 - b.y) * 0.42) - np.abs(b.x)) * 0.9)
        b.add(c, TRIM, 0.006)
        b.groove(b.y - rim - 0.022, 0.006, 0.0045, c < 0.006, INK)
        b.add(b.ball((0, 0.612, 0.115 * k), (0.022, 0.022, 0.014)), GILT, 0.004)


def face(b, c, r, mood=0, beard=0, brow=1.0, nose=1.0, nobleman=False):
    """The wide-eyed face of the old ivory chessmen. mood: 0 watchful, 1 joyful, -1 glum."""
    cx, cy, cz = c
    b.add(b.ball(c, (r * 0.86, r * 1.08, r * 0.92)), SKIN, 0.01)
    b.add(b.ball((cx, cy - r * 0.55, cz + r * 0.22), (r * 0.60, r * 0.52, r * 0.62)), SKIN, 0.03)
    f = cz + r * 0.80
    for s in (-1, 1):
        # Cheeks, brow, the almond eye with its rim and a drilled pupil.
        b.add(b.ball((cx + s * r * 0.42, cy - r * (0.20 - 0.06 * mood), f - r * 0.16), (r * 0.30, r * 0.24, r * 0.2)), SKIN, 0.03)
        lift = 0.10 * mood if mood > 0 else 0
        tip = 0.18 * (mood < 0)
        b.add(b.path([(cx + s * r * 0.14, cy + r * (0.31 + lift + tip), f + r * 0.10), (cx + s * r * 0.42, cy + r * (0.42 + lift), f - r * 0.02), (cx + s * r * 0.70, cy + r * (0.26 + lift - tip), f - r * 0.32)], r * 0.075 * brow), SKIN, 0.012)
        e = (cx + s * r * 0.35, cy + r * 0.12, f - r * 0.055)
        b.add(b.ball(e, (r * 0.235, r * 0.17, r * 0.13)), SKIN, 0.003)
        q = np.sqrt(((b.x - e[0]) / (r * 0.235)) ** 2 + ((b.y - e[1]) / (r * 0.17)) ** 2)
        b.groove((q - 1.0) * r * 0.2, 0.0085, 0.0055, b.z > cz + r * 0.2)
        if mood > 0:
            # Laughing eyes: the lower lid pushes up.
            b.add(b.ball((e[0], e[1] - r * 0.15, e[2] + r * 0.03), (r * 0.25, r * 0.115, r * 0.11)), SKIN, 0.004)
        p = np.sqrt((b.x - e[0] + s * r * 0.03) ** 2 + (b.y - e[1] + r * (0.05 if mood < 0 else -0.02 * mood)) ** 2) - r * 0.066
        b.groove(np.maximum(p, 0), 0.007, 0.004, b.z > cz + r * 0.4, INK)
        b.add(b.ball((cx + s * r * 0.86, cy + r * 0.02, cz + r * 0.02), (r * 0.13, r * 0.24, r * 0.16)), SKIN, 0.01)
        b.groove(b.ball((cx + s * r * 0.93, cy + r * 0.02, cz + r * 0.06), (r * 0.06, r * 0.14, r * 0.1)), 0.006, 0.006)
    # A long straight nose.
    b.add(b.path([(cx, cy + r * 0.32, f + r * 0.02), (cx, cy - r * 0.02, f + r * 0.16 * nose), (cx, cy - r * 0.20, f + r * 0.24 * nose)], r * 0.085, r * 0.13), SKIN, 0.012)
    for s in (-1, 1):
        b.add(b.ball((cx + s * r * 0.13, cy - r * 0.23, f + r * 0.10), (r * 0.10, r * 0.085, r * 0.10)), SKIN, 0.008)
    my = cy - r * 0.50
    if beard < 2:
        if mood > 0:
            # A closed smile, corners high, pressed between the cheeks.
            b.add(b.path([(cx - r * 0.34, my + r * 0.13, f - r * 0.12), (cx - r * 0.18, my + r * 0.015, f - r * 0.005), (cx, my - r * 0.03, f + r * 0.03),
                          (cx + r * 0.18, my + r * 0.015, f - r * 0.005), (cx + r * 0.34, my + r * 0.13, f - r * 0.12)], r * 0.078), SKIN, 0.012)
            b.groove(b.y - my + r * 0.03 - 1.45 * (b.x - cx) ** 2 / r, 0.012, 0.0055, (np.abs(b.x - cx) < r * 0.36) & (b.z > cz + r * 0.3), INK)
            for s in (-1, 1):
                b.add(b.ball((cx + s * r * 0.46, cy - r * 0.17, f - r * 0.14), (r * 0.22, r * 0.17, r * 0.17)), SKIN, 0.02)
        else:
            bend = 0.35 if mood < 0 else -0.10
            line = b.y - my + bend * (b.x - cx) ** 2 / r
            b.add(b.path([(cx - r * 0.24, my - bend * r * 0.058, f - r * 0.06), (cx, my, f + r * 0.03), (cx + r * 0.24, my - bend * r * 0.058, f - r * 0.06)], r * 0.075), SKIN, 0.012)
            b.groove(line, 0.012, 0.0042, (np.abs(b.x - cx) < r * 0.27) & (b.z > cz + r * 0.3))
    if beard:
        n = 5 if beard > 1 else 3
        for i in range(-n, n + 1):
            k = i / n
            x0, x1 = cx + k * r * 0.66, cx + k * r * (0.42 if beard < 3 else 0.6)
            low = cy - r * (0.72 + (0.62 if beard > 1 else 0.22) * (1 - 0.5 * abs(k)))
            z0 = cz + r * 0.72 * np.sqrt(max(0, 1 - 0.8 * k * k))
            b.add(b.path([(x0, cy - r * (0.62 - 0.45 * abs(k)), z0), ((x0 + x1) / 2 + k * r * 0.1, (cy - r * 0.6 + low) / 2, z0 + r * 0.10), (x1, low, z0 - r * 0.02)], r * 0.10, r * 0.055), PLAIN, 0.006)
        if beard > 1:
            for s in (-1, 1):
                b.add(b.path([(cx, cy - r * 0.32, f + r * 0.10), (cx + s * r * 0.28, cy - r * 0.40, f + r * 0.02), (cx + s * r * 0.48, cy - r * 0.62, f - r * 0.10)], r * 0.085, r * 0.04), PLAIN, 0.005)
            if mood > 0:
                b.add(b.ball((cx, cy - r * 0.50, f + r * 0.07), (r * 0.20, r * 0.055, r * 0.06)), SKIN, 0.003)
                b.groove(b.y - cy + r * 0.52 - 1.6 * (b.x - cx) ** 2 / r, 0.010, 0.005, (np.abs(b.x - cx) < r * 0.20) & (b.z > cz + r * 0.5), INK)
            else:
                b.add(b.ball((cx, cy - r * 0.50, f + r * 0.07), (r * 0.15, r * 0.05, r * 0.06)), SKIN, 0.003)


def hair(b, c, r, long=0.9, n=9, mat=PLAIN, back=True):
    """Locks that hang round the back of the head, each ending in a curl."""
    for i in range(n):
        a = np.pi * (0.40 + 1.2 * i / (n - 1))
        x, z = S(a) * r * 0.90, C(a) * r * 0.90
        p = [(c[0] + x * 0.75, c[1] + r * 0.7, c[2] + z * 0.75), (c[0] + x * 1.03, c[1] + r * 0.1, c[2] + z * 1.03), (c[0] + x * 1.08, c[1] - r * long * 0.6, c[2] + z * 1.08), (c[0] + x * 1.2, c[1] - r * long, c[2] + z * 1.2)]
        b.add(b.path(p, r * 0.17, r * 0.12), mat, 0.006)


def neck(b, c, r):
    b.add(b.rod((0, -0.05, 0), (c[0], c[1] - r * 0.5, c[2]), 0.062, 0.058), SKIN, 0.02)


def coif(b, c, r):
    """A page's round cap with a rolled brim and a button."""
    e = b.ball((c[0], c[1] + r * 0.36, c[2] - r * 0.06), (r * 0.98, r * 0.86, r * 1.02))
    e = np.maximum(e, (c[1] + r * 0.45) - b.y)
    b.add(e, ROBE, 0.004)
    a = np.arctan2(b.x - c[0], b.z - c[2])
    b.groove(np.abs(((a * 8 / 2 / np.pi + 0.5) % 1) - 0.5) * 0.07, 0.006, 0.005, (e < 0.01) & (b.y > c[1] + r * 0.62))
    t = b.y - c[1] - r * 0.50
    q = np.sqrt((b.x - c[0]) ** 2 + (b.z - c[2] + r * 0.06) ** 2) - r * 0.93
    b.add(np.sqrt(q * q + t * t) - r * 0.15, TRIM, 0.004)
    b.groove(np.abs(((a * 22 / 2 / np.pi + t * 8) % 1) - 0.5) * 0.03, 0.004, 0.004, np.sqrt(q * q + t * t) < r * 0.17)
    b.add(b.ball((c[0], c[1] + r * 1.24, c[2] - r * 0.06), r * 0.14), GILT, 0.004)


def crown(b, c, r, points, high, leaf=True, y=0.52):
    q = np.sqrt((b.x - c[0]) ** 2 + (b.z - c[2]) ** 2)
    t = b.y - c[1] - r * y
    rim = np.maximum(np.abs(q - r * (0.90 + 0.10 * t / r)) - r * 0.07, np.abs(t - r * 0.18) - r * 0.2) - 0.003
    b.add(rim, GILT, 0.003)
    a = np.arctan2(b.x - c[0], b.z - c[2])
    k = ((a * points / 2 / np.pi) % 1 - 0.5) * 2 * np.pi / points * r
    b.groove(np.sqrt(k * k + (t - r * 0.17) ** 2) - 0.010, 0.006, 0.004, rim < 0.008, INK)
    for i in range(points):
        w = 2 * np.pi * (i + 0.5) / points if points % 2 else 2 * np.pi * i / points
        x, z = S(w) * r, C(w) * r
        p = lambda k, y1: (c[0] + x * k, c[1] + r * y1, c[2] + z * k)
        b.add(b.rod(p(0.92, y + 0.3), p(1.0, y + 0.3 + high), r * 0.10, r * 0.07), GILT, 0.004)
        if leaf:
            top = p(1.03, y + 0.36 + high)
            b.add(b.ball(top, r * 0.12), GILT, 0.004)
            for s in (-1, 1):
                b.add(b.ball((top[0] + C(w) * s * r * 0.15, top[1] - r * 0.10, top[2] - S(w) * s * r * 0.15), r * 0.09), GILT, 0.004)
        else:
            b.add(b.ball(p(1.02, y + 0.34 + high), r * 0.11), GILT, 0.003)


def helm(b, c, r, nose=True, brim=False):
    """A pointed iron cap with a band and a nose guard."""
    ys = [c[1] + r * 0.34, c[1] + r * 0.62, c[1] + r * 0.95, c[1] + r * 1.30, c[1] + r * 1.62]
    e = b.turned(ys, [r * 1.0, r * 0.99, r * 0.82, r * 0.46, 0.004], 1.03, (c[0], c[2]))
    b.add(e, ROBE, 0.003)
    a = np.arctan2(b.x - c[0], b.z - c[2])
    for i in range(4):
        w = np.pi / 2 * i
        b.groove(np.abs((a - w + np.pi) % (2 * np.pi) - np.pi) * r * 0.9 - 0.011, 0.006, 0.004, (e < 0.02) & (b.y > c[1] + r * 0.64), INK)
    b.add(b.turned([c[1] + r * 0.32, c[1] + r * 0.36, c[1] + r * 0.58, c[1] + r * 0.62], [r * 1.0, r * 1.09, r * 1.09, r * 1.0], 1.03, (c[0], c[2])), TRIM, 0.003)
    k = ((a * 14 / 2 / np.pi) % 1 - 0.5) * 2 * np.pi / 14 * r
    b.add(np.sqrt(k * k + (b.y - c[1] - r * 0.47) ** 2 + (np.sqrt((b.x - c[0]) ** 2 + ((b.z - c[2]) / 1.03) ** 2) - r * 1.09) ** 2) - r * 0.055, GILT, 0.003)
    if nose:
        b.add(b.box((c[0], c[1] + r * 0.18, c[2] + r * 1.10), (r * 0.075, r * 0.36, r * 0.04), 0.004), TRIM, 0.003)
    if brim:
        q = np.sqrt((b.x - c[0]) ** 2 + ((b.z - c[2]) / 1.03) ** 2)
        b.add(np.maximum(np.abs(b.y - c[1] - r * 0.44 + (q - r) * 0.5) - r * 0.05, q - r * 1.42), TRIM, 0.004)


def mitre(b, c, r):
    y0 = c[1] + r * 0.42
    b.add(b.turned([y0, y0 + r * 0.30], [r * 0.99, r * 1.02], 1.0, (c[0], c[2])), TRIM, 0.003)
    # Two pointed shields, front and back, with a valley between them.
    x, y = np.abs(b.x - c[0]), b.y - y0 - r * 0.2
    wide = r * (1.0 - np.clip(y / (r * 1.35), 0, 1) ** 1.6)
    lens = np.sqrt((b.x - c[0]) ** 2 + (b.z - c[2]) ** 2) - r * 1.0
    slab = np.abs(np.abs(b.z - c[2]) - np.clip(r * 0.80 * (1 - y / (r * 2.2)), 0, 9)) - r * 0.13
    e = np.maximum(np.maximum((x - wide) * 0.75, slab), np.maximum(-y, lens))
    b.add(e, ROBE, 0.01)
    b.add(np.maximum(b.ball((c[0], y0 + r * 0.1, c[2]), (r * 0.9, r * 0.75, r * 0.85)), y0 - b.y), ROBE, 0.01)
    b.groove(np.maximum(x - r * 0.07, 0), 0.006, 0.004, (e < 0.01) & (y > r * 0.1), INK)
    b.groove(y - r * 0.18, 0.006, 0.005, e < 0.01, INK)
    b.add(b.ball((c[0], y0 + r * 1.62, c[2] + r * 0.36), r * 0.09), GILT, 0.003)
    for s in (-1, 1):
        # Ribbons down the back.
        b.add(b.box((c[0] + s * r * 0.3, c[1] - r * 0.35, c[2] - r * 1.05), (r * 0.13, r * 0.85, r * 0.05), 0.006), TRIM, 0.004)


def veil(b, c, r):
    e = b.ball((c[0], c[1] + r * 0.08, c[2] - r * 0.10), (r * 1.10, r * 1.16, r * 1.06))
    a = np.arctan2(b.x - c[0], b.z - c[2] + r * 0.1)
    sk = b.turned([c[1] - r * 1.35, c[1] - r * 0.8, c[1]], [r * 1.42, r * 1.20, r * 1.10], 0.95, (c[0], c[2] - r * 0.1), fold=lambda a, y: (0.010 * np.abs(S(a * 6)) * np.clip((c[1] - y) / r, 0, 1)).astype(F))
    e = np.minimum(e, np.maximum(sk, -(b.turned([c[1] - r * 1.5, c[1] - r * 0.8, c[1] + 0.01], [r * 1.22, r * 1.02, r * 0.95], 0.95, (c[0], c[2] - r * 0.1)))))
    # The opening for the face.
    e = np.maximum(e, -np.maximum(b.ball((c[0], c[1] - r * 0.25, c[2] + r * 0.9), (r * 0.90, r * 1.18, r * 1.25)), -9))
    b.add(e, PLAIN, 0.004)
    b.groove(np.abs(((a * 10 / 2 / np.pi) % 1) - 0.5) * 0.06, 0.004, 0.006, (e < 0.008) & (b.z < c[2] + r * 0.2))


# ---- Arms and sticks -------------------------------------------------------------------------------------------

HEEL, TOE = (0.215, 0.045, 0.375), (0.425, 0.036, 0.425)


def stick(b, top, curl=False, heel=HEEL, toe=TOE, thick=0.0145):
    b.add(b.rod(top, heel, thick, thick * 1.05), STICK)
    n = 8
    p = []
    for i in range(n + 1):
        t = i / n
        p.append((heel[0] + (toe[0] - heel[0]) * t, heel[1] - 0.012 * S(t * np.pi), heel[2] + (toe[2] - heel[2]) * t + 0.035 * t * t))
    for i in range(n):
        for h in (0, 0.022, 0.042):
            k = 1 - 0.35 * (i / n) ** 3
            b.add(b.rod((p[i][0], p[i][1] - 0.012 + h * k, p[i][2]), (p[i + 1][0], p[i + 1][1] - 0.012 + h * k, p[i + 1][2]), 0.0115), STICK)
    # Bands bound round the blade.
    u = (b.x - heel[0]) / (toe[0] - heel[0])
    b.paint((b.m == STICK) & (b.y < 0.11) & (np.abs(u - 0.52) < 0.24), INK)
    b.paint((b.m == STICK) & (b.y < 0.11) & (np.abs(((u * 9) % 1) - 0.5) < 0.12), STICK)
    if curl:
        # A bishop's crook.
        d = v(*top) - v(*heel)
        d /= np.linalg.norm(d)
        side = v(d[1], -d[0], 0)
        side /= np.linalg.norm(side)
        c = v(*top) + d * 0.02 + side * 0.075
        q = []
        for i in range(34):
            a = np.pi - i / 33 * 4.1 * np.pi / 1.5
            r = 0.075 * (1 - 0.70 * i / 33)
            q.append(tuple(c + side * C(a) * r + d * S(a) * r))
        b.add(b.path([top] + q, 0.015, 0.010), GILT, 0.003)
        b.add(b.ball(tuple(c), 0.018), GILT, 0.004)
        b.add(b.ball(tuple(v(*top) - d * 0.03), 0.024), GILT, 0.004)
    else:
        b.add(b.ball(top, 0.020), STICK, 0.004)


def hand(b, at, along, side=1):
    """A fist round the shaft."""
    at, along = v(*at), v(*along)
    along = along / np.linalg.norm(along)
    b.add(b.ball(tuple(at), 0.034), SKIN, 0.004)
    out = v(0, 0, 1) - along * along[2]
    out /= np.linalg.norm(out)
    for i in range(4):
        c = at + along * (i - 1.5) * 0.0205 + out * 0.012
        x = np.cross(along, out)
        b.add(b.path([tuple(c + x * 0.034), tuple(c + out * 0.028 + x * 0.018), tuple(c + out * 0.030 - x * 0.016), tuple(c - x * 0.034)], 0.0120), SKIN, 0.0)
        if i:
            b.groove(np.abs((b.x - c[0]) * along[0] + (b.y - c[1]) * along[1] + (b.z - c[2]) * along[2] + 0.0102), 0.006, 0.0035, b.ball(tuple(at), 0.058) < 0)


def sleeve(b, shoulder, elbow, wrist, fat=0.056, mat=ROBE):
    b.add(b.ball(shoulder, fat * 1.12), mat)
    b.add(b.rod(shoulder, elbow, fat * 1.08, fat * 0.95), mat, 0.01)
    b.add(b.rod(elbow, wrist, fat * 0.95, fat * 0.92), mat, 0.02)
    # Creases at the elbow and a cuff.
    a, w = v(*elbow), v(*wrist)
    d = (w - a) / np.linalg.norm(w - a)
    t = (b.x - a[0]) * d[0] + (b.y - a[1]) * d[1] + (b.z - a[2]) * d[2]
    near = b.rod(elbow, wrist, fat * 1.05) < 0.012
    for k in (0.0, 0.028, 0.056):
        b.groove(t - k, 0.006, 0.006, near)
    cuff = np.maximum(b.rod(elbow, tuple(w + d * 0.01), fat * 1.0, fat * 1.02), np.abs(t - np.linalg.norm(w - a) + 0.012) - 0.013)
    b.add(cuff, TRIM, 0.003)


def on(a, b_, t):
    return tuple(v(*a) + (v(*b_) - v(*a)) * t)


def arms(kind):
    b = Block((-0.36, -0.01, -0.16), (0.50, 0.92, 0.56), 0.0052)
    top = (-0.115, 0.575, 0.105)
    if kind == 'bishop':
        top = (-0.215, 0.80, 0.02)
    if kind in ('king',):
        top = (-0.13, 0.60, 0.10)
    stick(b, top, kind == 'bishop')
    dr = tuple(v(*HEEL) - v(*top))
    if kind in ('rook', 'keeper'):
        h = on(top, HEEL, 0.42)
        hand(b, h, dr)
        sleeve(b, (0.185, 0.575, 0.0), (0.245, 0.43, 0.06), tuple(v(*h) + v(0.035, 0.015, -0.03)))
    elif kind == 'queen':
        h = on(top, HEEL, 0.38)
        hand(b, h, dr)
        sleeve(b, (0.180, 0.575, 0.0), (0.225, 0.43, 0.05), tuple(v(*h) + v(0.035, 0.015, -0.03)), 0.050)
    else:
        lo, hi = (0.58, 0.16) if kind != 'bishop' else (0.72, 0.42)
        h1, h2 = on(top, HEEL, lo), on(top, HEEL, hi)
        fat = 0.062 if kind == 'king' else 0.055
        hand(b, h1, dr)
        hand(b, h2, dr)
        sleeve(b, (0.185, 0.575, 0.0), (0.235, 0.43, 0.09), tuple(v(*h1) + v(0.030, 0.022, -0.03)), fat)
        sleeve(b, (-0.185, 0.575, 0.0), (-0.215, 0.45, 0.11), tuple(v(*h2) + v(-0.036, 0.0, -0.012)), fat)
    return b


HEAD = {'page': 0.118, 'knight': 0.105, 'bishop': 0.112, 'rook': 0.118, 'queen': 0.110, 'king': 0.122, 'keeper': 0.120}


def head(kind, mood):
    """The head alone; its neck starts at y = 0."""
    r = HEAD[kind]
    c = (0, 0.115, 0.012)
    b = Block((-0.2, -0.08, -0.2), (0.2, 0.42, 0.2), 0.0030)
    neck(b, c, r)
    if kind == 'page':
        face(b, c, r, mood, nose=0.8)
        hair(b, c, r, 0.55, 9)
        coif(b, c, r)
    elif kind == 'knight':
        face(b, c, r, mood, beard=1)
        hair(b, c, r, 0.8, 9)
        helm(b, c, r, True, True)
    elif kind == 'bishop':
        face(b, c, r, mood, nose=1.15)
        hair(b, c, r, 0.55, 11)
        mitre(b, c, r)
    elif kind in ('rook', 'keeper'):
        face(b, c, r, mood, beard=2, brow=1.3)
        hair(b, c, r, 0.7, 9)
        helm(b, c, r, kind == 'keeper')
    elif kind == 'queen':
        face(b, c, r, mood, nose=0.8)
        veil(b, c, r)
        crown(b, c, r * 1.12, 8, 0.22, True, 0.42)
    elif kind == 'king':
        face(b, c, r, mood, beard=2, brow=1.2)
        hair(b, c, r, 1.25, 11)
        b.add(np.maximum(b.ball((c[0], c[1] + r * 0.2, c[2]), (r * 0.9, r * 0.95, r * 0.9)), c[1] + r * 0.4 - b.y), PLAIN, 0.004)
        crown(b, c, r, 6, 0.34, False)
    return b


def shield(b, c, w, h, turn, bite=False, tilt=0.0):
    """A kite shield with a boss, a border and a carved cross."""
    s, k = np.sin(turn), np.cos(turn)
    x, z = (b.x - c[0]) * k - (b.z - c[2]) * s, (b.x - c[0]) * s + (b.z - c[2]) * k
    y = b.y - c[1]
    z = z + x * x * 1.6 + y * tilt
    t = np.clip(y / h, -1, 1)
    wide = np.where(t > 0.35, np.sqrt(np.clip(1 - ((t - 0.35) / 0.65) ** 2, 0, 1)), 1 - 0.62 * np.clip((0.35 - t) / 1.35, 0, 1) ** 1.7) * w
    rim = np.maximum((np.abs(x) - wide) * 0.8, np.abs(y) - h)
    e = np.maximum(rim, np.abs(z) - 0.016) - 0.005
    b.add(e, TRIM)
    skin = (e < 0.007) & (z > 0)
    b.paint((rim > -0.028) & (e < 0.02), GILT)
    b.groove(rim + 0.030, 0.006, 0.005, skin, INK)
    for q in (np.abs(x) - 0.018, np.abs(y - 0.02) - 0.018):
        b.groove(q, 0.005, 0.0045, skin & (rim < -0.034), INK)
    # Little rings drilled in the four fields.
    for sx in (-1, 1):
        for sy, m in ((0.45, 0.5), (-0.38, 0.42)):
            b.groove(np.sqrt((x - sx * w * m) ** 2 + (y - 0.02 - sy * h * 0.8) ** 2) - w * 0.17, 0.006, 0.0045, skin, INK)
    bc = [c[0] + s * 0.02, c[1] + 0.02, c[2] + k * 0.02]
    b.add(b.ball(bc, 0.038), GILT, 0.004)


def body(kind):
    if kind == 'knight':
        return pony()
    wide = {'keeper': 0.27, 'rook': 0.205, 'king': 0.215}.get(kind, 0.19)
    b = Block((-0.42, -0.012, -0.36), (0.42, 0.80, 0.42), 0.0050)
    runners(b, 0.24, 0.085 if kind != 'keeper' else 0.14)
    foot(b, wide + 0.012, wide * 0.92 + 0.012)
    robe(b, wide, 0.86 if kind != 'keeper' else 0.72, {'queen': 17, 'king': 15, 'keeper': 19}.get(kind, 13), belly=0.015 if kind == 'king' else 0, cape=kind != 'page')
    if kind == 'page':
        # A plain tunic with a collar and three buttons.
        b.add(b.turned([0.635, 0.645, 0.69, 0.70], [0.085, 0.115, 0.095, 0.07], 0.9), TRIM, 0.006)
        for y in (0.58, 0.53, 0.48):
            b.add(b.ball((0, y, np.interp(y, [0.40, 0.50, 0.58, 0.63], [0.150, 0.158, 0.172, 0.158]) * 0.95 * 0.86), 0.013), GILT, 0.003)
        b.add(b.path([(0.10, 0.41, 0.115), (0.13, 0.33, 0.13), (0.12, 0.26, 0.15)], 0.017, 0.022), TRIM, 0.004)
    if kind == 'bishop':
        # The long stole down the front, with crosses.
        for s in (-1, 1):
            b.add(b.path([(s * 0.05, 0.60, 0.115), (s * 0.052, 0.42, 0.142), (s * 0.058, 0.17, 0.160)], 0.024), GILT, 0.004)
            for y in (0.20, 0.30):
                b.groove(np.minimum(np.maximum(np.abs(b.x - s * 0.056), np.abs(b.y - y) - 0.02), np.maximum(np.abs(b.y - y), np.abs(b.x - s * 0.056) - 0.014)), 0.006, 0.004, b.z > 0.1, INK)
    if kind == 'queen':
        b.add(b.ball((0, 0.53, 0.135), (0.026, 0.034, 0.012)), GILT, 0.004)
        # Her free hand rests on her cheek, as it has for eight hundred years.
        sleeve(b, (-0.180, 0.575, 0.0), (-0.170, 0.470, 0.150), (-0.108, 0.640, 0.172), 0.046)
        b.add(b.ball((-0.092, 0.700, 0.165), (0.024, 0.036, 0.022)), SKIN, 0.008)
        for i in range(4):
            b.add(b.path([(-0.108 + i * 0.014, 0.706, 0.176), (-0.102 + i * 0.013, 0.755, 0.158)], 0.0092, 0.0082), SKIN, 0.003)
    if kind == 'king':
        for s in (-1, 1):
            b.add(b.path([(s * 0.055, 0.60, 0.135), (s * 0.045, 0.42, 0.165), (s * 0.07, 0.16, 0.185)], 0.020), GILT, 0.004)
    if kind == 'rook':
        sleeve(b, (-0.185, 0.575, 0.0), (-0.24, 0.47, 0.08), (-0.17, 0.45, 0.17), 0.055)
        shield(b, (-0.115, 0.47, 0.215), 0.125, 0.225, -0.22)
    if kind == 'keeper':
        sleeve(b, (-0.235, 0.585, 0.0), (-0.31, 0.47, 0.07), (-0.24, 0.42, 0.17), 0.060)
        shield(b, (-0.20, 0.40, 0.25), 0.165, 0.30, -0.12)
        # Leg guards like two carved doors.
        for s in (-1, 1):
            e = b.box((s * 0.10, 0.215, 0.185), (0.078, 0.135, 0.022), 0.012)
            b.add(e, SKIN, 0.004)
            b.groove(np.abs(((b.y - 0.1) * 22 % 1) - 0.5) / 22, 0.007, 0.005, (e < 0.008) & (b.z > 0.19), INK)
    return b


def pony():
    """A small shaggy horse on a sledge, its rider's legs hanging down."""
    b = Block((-0.24, -0.012, -0.50), (0.24, 0.80, 0.62), 0.0056)
    runners(b, 0.36, 0.085)
    b.add(b.box((0, 0.072, 0.0), (0.115, 0.016, 0.30), 0.012), TRIM)
    c = (0, 0.315, -0.02)
    b.add(b.ball(c, (0.135, 0.130, 0.265)), PLAIN, 0.01)
    b.add(b.ball((0, 0.33, -0.19), (0.128, 0.128, 0.115)), PLAIN, 0.04)
    b.add(b.ball((0, 0.33, 0.17), (0.118, 0.135, 0.110)), PLAIN, 0.04)
    for sx in (-1, 1):
        for z, w in ((0.19, 0.02), (-0.21, -0.02)):
            b.add(b.path([(sx * 0.075, 0.28, z), (sx * 0.078, 0.18, z + w), (sx * 0.078, 0.10, z + w * 0.4)], 0.056, 0.040), PLAIN, 0.02)
            b.add(b.ball((sx * 0.078, 0.098, z + w * 0.4 + 0.008), (0.046, 0.024, 0.052)), INK, 0.004)
            for k in range(-3, 4):
                a = k * 0.45 + (0 if sx > 0 else np.pi)
                b.add(b.rod((sx * 0.078 + S(a) * 0.030, 0.165, z + w * 0.6 + C(a) * 0.030), (sx * 0.078 + S(a) * 0.050, 0.105, z + w * 0.4 + C(a) * 0.052), 0.011, 0.008), PLAIN, 0.004)
    # Neck, head held low, a fringe over the eyes.
    b.add(b.path([(0, 0.38, 0.18), (0, 0.50, 0.27), (0, 0.565, 0.33)], 0.100, 0.066), PLAIN, 0.03)
    b.add(b.path([(0, 0.575, 0.335), (0, 0.50, 0.43), (0, 0.445, 0.487)], 0.070, 0.045), PLAIN, 0.02)
    b.add(b.ball((0, 0.432, 0.497), (0.047, 0.043, 0.042)), PLAIN, 0.01)
    for s in (-1, 1):
        b.add(b.rod((s * 0.045, 0.63, 0.31), (s * 0.062, 0.70, 0.325), 0.021, 0.006), PLAIN, 0.006)
        e = (s * 0.060, 0.548, 0.395)
        b.add(b.ball(e, (0.016, 0.022, 0.022)), PLAIN, 0.002)
        b.groove(np.abs(np.sqrt((b.y - e[1]) ** 2 + (b.z - e[2]) ** 2) - 0.020), 0.006, 0.0045, (s * b.x > 0.03) & (b.y > 0.5), INK)
        b.groove(np.maximum(np.sqrt((b.y - e[1]) ** 2 + (b.z - e[2]) ** 2) - 0.007, 0), 0.006, 0.004, (s * b.x > 0.03), INK)
        b.groove(np.maximum(np.sqrt((b.y - 0.445) ** 2 + (b.z - 0.522) ** 2 + (b.x - s * 0.026) ** 2) - 0.007, 0), 0.007, 0.004, None, INK)
        # Bridle.
        b.add(b.path([(s * 0.058, 0.478, 0.455), (s * 0.075, 0.560, 0.355), (s * 0.05, 0.635, 0.33)], 0.0085), GILT, 0.002)
        b.add(b.path([(s * 0.056, 0.478, 0.455), (s * 0.125, 0.45, 0.25), (s * 0.06, 0.52, 0.10)], 0.0075), GILT, 0.002)
        # Rider's leg, boot and stirrup.
        b.add(b.path([(s * 0.10, 0.44, 0.0), (s * 0.158, 0.37, 0.065), (s * 0.158, 0.23, 0.035)], 0.055, 0.036), ROBE, 0.01)
        b.add(b.path([(s * 0.158, 0.225, 0.02), (s * 0.160, 0.205, 0.095)], 0.032, 0.022), INK, 0.006)
        b.add(b.path([(s * 0.160, 0.36, 0.045), (s * 0.166, 0.185, 0.045)], 0.007), GILT)
        b.add(b.box((s * 0.160, 0.178, 0.05), (0.034, 0.006, 0.022), 0.003), GILT)
    b.add(np.sqrt((np.sqrt((b.x) ** 2 + ((b.y - 0.478) * 0.76 + (b.z - 0.455) * 0.65) ** 2) - 0.055) ** 2 + ((b.y - 0.478) * -0.65 + (b.z - 0.455) * 0.76) ** 2) - 0.0085, GILT, 0.002)
    for i in range(7):
        # Mane.
        t = i / 6
        y, z = 0.655 - 0.20 * t, 0.335 - 0.20 * t
        for s in (-1, 1):
            b.add(b.path([(0, y, z), (s * 0.06, y - 0.02, z + 0.0), (s * (0.085 + 0.02 * t), y - 0.11, z + 0.01)], 0.020, 0.010), PLAIN, 0.004)
    for x in (-0.03, 0, 0.03):
        b.add(b.path([(x * 0.5, 0.655, 0.335), (x, 0.63, 0.385), (x * 1.2, 0.565, 0.425)], 0.017, 0.007), PLAIN, 0.003)
    for i in range(5):
        x = (i - 2) * 0.014
        b.add(b.path([(x * 0.6, 0.40, -0.285), (x, 0.36, -0.345), (x * 1.8, 0.22, -0.355), (x * 1.5, 0.13, -0.335)], 0.020, 0.011), PLAIN, 0.004)
    # Saddle cloth with a fringe, then the rider down to the waist.
    cl = np.maximum(b.ball(c, (0.147, 0.142, 0.277)), np.abs(b.z + 0.01) - 0.13)
    cl = np.maximum(cl, 0.265 - b.y)
    b.add(cl, TRIM, 0.003)
    b.groove(b.y - 0.29, 0.005, 0.005, (cl < 0.006) & (b.y < 0.33), INK)
    b.groove(np.abs(np.abs(b.z + 0.01) - 0.108), 0.005, 0.005, cl < 0.006, INK)
    b.add(b.turned([0.40, 0.44, 0.52, 0.60, 0.66, 0.71, 0.735], [0.135, 0.130, 0.122, 0.140, 0.146, 0.10, 0.05], 0.82, fold=folds(11, 0.018, 0.40, 0.55)), ROBE, 0.012)
    b.add(b.turned([0.505, 0.515, 0.54, 0.55], [0.12, 0.136, 0.136, 0.12], 0.84), TRIM, 0.004)
    b.add(b.ball((0, 0.528, 0.115), (0.02, 0.02, 0.01)), GILT, 0.003)
    b.add(b.turned([0.685, 0.695, 0.735, 0.745], [0.075, 0.105, 0.088, 0.06], 0.9), TRIM, 0.006)
    return b


NECK = {'page': 0.665, 'knight': 0.715, 'bishop': 0.675, 'rook': 0.675, 'queen': 0.675, 'king': 0.680, 'keeper': 0.680}


def walrus(mood=0):
    """The coach: an old walrus with a scarf, a whistle and a great many opinions, most of them short."""
    b = Block((-0.42, -0.01, -0.5), (0.42, 1.0, 0.5), 0.0060)
    b.add(b.ball((0, 0.30, -0.05), (0.31, 0.32, 0.30)), PLAIN, 0.01)
    b.add(b.ball((0, 0.52, 0.02), (0.25, 0.27, 0.23)), PLAIN, 0.08)
    b.add(b.path([(0, 0.14, -0.25), (0, 0.08, -0.38), (0, 0.06, -0.44)], 0.13, 0.04), PLAIN, 0.06)
    for s in (-1, 1):
        b.add(b.path([(0, 0.055, -0.42), (s * 0.10, 0.045, -0.46)], 0.035, 0.022), PLAIN, 0.02)
        # Flippers.
        b.add(b.path([(s * 0.25, 0.38, 0.06), (s * 0.31, 0.20, 0.15), (s * 0.28, 0.045, 0.25), (s * 0.25, 0.03, 0.36)], 0.075, 0.032), PLAIN, 0.03)
        for k in (-1, 0, 1):
            b.groove(b.path([(s * (0.255 + 0.018 * k), 0.06, 0.30), (s * (0.25 + 0.026 * k), 0.04, 0.42)], 0.0), 0.012, 0.006, b.z > 0.29)
    hc = (0, 0.765, 0.07)
    b.add(b.ball(hc, (0.165, 0.155, 0.165)), PLAIN, 0.06)
    f = 0.235
    for s in (-1, 1):
        b.add(b.ball((s * 0.066, 0.715, f), (0.088, 0.078, 0.070)), SKIN, 0.012)
        for i in range(4):
            for j in range(3):
                x, y = s * (0.045 + 0.030 * j), 0.745 - 0.022 * i - 0.006 * j
                b.groove(np.sqrt((b.x - x) ** 2 + (b.y - y) ** 2) - 0.0015, 0.008, 0.0042, b.z > 0.24, INK)
                if i > 0 and j > 0:
                    b.add(b.path([(x, y, 0.285 - 0.01 * j), (x * 1.25, y - 0.05, 0.325 - 0.02 * j), (x * 1.35, y - 0.10, 0.315 - 0.02 * j)], 0.0055, 0.0045), PLAIN)
        b.add(b.path([(s * 0.062, 0.68, 0.245), (s * 0.074, 0.56, 0.278), (s * 0.066, 0.43, 0.262)], 0.027, 0.007), SKIN, 0.004)
        e = (s * 0.098, 0.815, 0.180)
        b.add(b.ball(e, (0.034, 0.032, 0.030)), SKIN, 0.004)
        b.groove(np.sqrt((b.x - e[0]) ** 2 + (b.y - e[1]) ** 2) - 0.034, 0.010, 0.006, b.z > 0.12, INK)
        b.groove(np.maximum(np.sqrt((b.x - e[0] + s * 0.004) ** 2 + (b.y - e[1]) ** 2) - 0.012, 0), 0.007, 0.004, b.z > 0.12, INK)
        up = 0.02 * mood
        b.add(b.path([(s * 0.050, 0.862 + up, 0.200), (s * 0.10, 0.875 + up, 0.185), (s * 0.145, 0.850 + up, 0.140)], 0.018, 0.012), SKIN, 0.006)
    b.add(b.ball((0, 0.772, 0.285), (0.038, 0.026, 0.026)), INK, 0.006)
    b.add(b.ball((0, 0.655, 0.225), (0.055, 0.035 + 0.02 * mood, 0.05)), INK if mood else PLAIN, 0.01)
    # A knitted cap and a scarf.
    e = np.maximum(b.ball((0, 0.86, 0.035), (0.145, 0.125, 0.145)), 0.872 - b.y - (b.z - 0.035) * 0.25)
    b.add(e, ROBE, 0.004)
    a = np.arctan2(b.x, b.z - 0.035)
    b.groove(np.abs(((a * 16 / 2 / np.pi) % 1) - 0.5) * 0.05, 0.007, 0.006, e < 0.01)
    t = b.y - 0.880 - (b.z - 0.035) * 0.25
    q = np.sqrt(b.x ** 2 + (b.z - 0.035) ** 2) - 0.142
    b.add(np.sqrt(q * q + t * t) - 0.026, TRIM, 0.003)
    b.add(b.ball((0, 0.99, 0.03), 0.036), TRIM, 0.004)
    t = b.y - 0.585 + b.z * 0.10
    q = np.sqrt((b.x / 1.05) ** 2 + (b.z - 0.03) ** 2) - 0.205
    b.add(np.sqrt(q * q * 1.4 + t * t) - 0.047, ROBE, 0.004)
    b.groove(np.abs(((np.arctan2(b.x, b.z - 0.03) * 22 / 2 / np.pi + t * 5) % 1) - 0.5) * 0.045, 0.005, 0.005, np.sqrt(q * q * 1.4 + t * t) < 0.05)
    b.add(b.path([(0.13, 0.56, 0.22), (0.145, 0.45, 0.265), (0.15, 0.33, 0.275)], 0.040, 0.045), ROBE, 0.006)
    b.groove(np.abs(((b.y * 26) % 1) - 0.5) / 26, 0.006, 0.006, (b.path([(0.13, 0.56, 0.22), (0.145, 0.45, 0.265), (0.15, 0.33, 0.275)], 0.05)) < 0, TRIM)
    b.add(b.path([(-0.05, 0.555, 0.25), (-0.075, 0.46, 0.262)], 0.006), INK)
    b.add(b.box((-0.082, 0.43, 0.268), (0.034, 0.018, 0.018), 0.008), GILT, 0.003)
    b.add(b.ball((-0.10, 0.43, 0.268), 0.025), GILT, 0.004)
    return b


def watcher(i):
    """Small ones round the rink: 0 and 1 pages in hoods, 2 a seal, 3 an owl."""
    b = Block((-0.26, -0.01, -0.30), (0.26, 0.86, 0.34), 0.0075)
    if i < 2:
        b.add(b.turned([0, 0.03, 0.2, 0.42, 0.52, 0.56], [0.19, 0.19, 0.165, 0.14, 0.11, 0.05], 0.9, fold=folds(9 + 2 * i, 0.03, 0, 0.45)), ROBE)
        c = (0, 0.62, 0.02)
        face(b, c, 0.115, 1 if i else 0)
        e = b.ball((0, 0.64, -0.01), (0.135, 0.15, 0.13))
        e = np.maximum(e, -b.ball((0, 0.60, 0.13), (0.105, 0.135, 0.13)))
        b.add(e, TRIM, 0.004)
        if i:
            b.add(b.rod((0, 0.75, -0.02), (0.03, 0.85, -0.08), 0.05, 0.012), TRIM, 0.01)
        for s in (-1, 1):
            b.add(b.path([(s * 0.13, 0.45, 0), (s * 0.16, 0.34, 0.08), (s * 0.03, 0.35, 0.16)], 0.045, 0.036), ROBE, 0.01)
    elif i == 2:
        b.add(b.path([(0, 0.09, -0.22), (0, 0.17, -0.05), (0, 0.32, 0.07), (0, 0.45, 0.10)], 0.07, 0.10), PLAIN, 0.06)
        b.add(b.ball((0, 0.18, -0.02), (0.16, 0.15, 0.18)), PLAIN, 0.05)
        b.add(b.ball((0, 0.48, 0.12), (0.10, 0.095, 0.11)), PLAIN, 0.03)
        for s in (-1, 1):
            b.add(b.ball((s * 0.026, 0.455, 0.215), (0.034, 0.028, 0.030)), PLAIN, 0.006)
            b.groove(np.maximum(np.sqrt((b.x - s * 0.052) ** 2 + (b.y - 0.51) ** 2) - 0.014, 0), 0.010, 0.006, b.z > 0.15, INK)
            b.add(b.path([(s * 0.13, 0.17, 0.05), (s * 0.20, 0.05, 0.12)], 0.045, 0.02), PLAIN, 0.02)
            b.add(b.path([(0, 0.07, -0.24), (s * 0.07, 0.05, -0.28)], 0.03, 0.02), PLAIN, 0.02)
        b.add(b.ball((0, 0.480, 0.232), (0.016, 0.012, 0.012)), INK)
    else:
        b.add(b.ball((0, 0.25, 0), (0.16, 0.25, 0.15)), PLAIN)
        b.add(b.ball((0, 0.50, 0.01), (0.15, 0.13, 0.14)), PLAIN, 0.03)
        for s in (-1, 1):
            q = np.sqrt((b.x - s * 0.062) ** 2 + (b.y - 0.51) ** 2)
            b.groove(q - 0.056, 0.012, 0.007, b.z > 0.05, INK)
            b.groove(np.maximum(q - 0.022, 0), 0.010, 0.006, b.z > 0.05, INK)
            b.add(b.rod((s * 0.08, 0.60, 0.02), (s * 0.11, 0.68, 0.02), 0.028, 0.005), PLAIN, 0.01)
            b.add(b.ball((s * 0.135, 0.25, -0.01), (0.05, 0.19, 0.12)), ROBE, 0.006)
        b.groove(np.abs(((b.y * 16 + np.abs(S(b.x * 45)) * 0.7) % 1) - 0.5) / 16, 0.006, 0.006, (b.y < 0.38) & (b.z > 0.02))
        b.add(b.rod((0, 0.49, 0.14), (0, 0.455, 0.175), 0.018, 0.005), GILT)
        b.add(b.box((0, 0.02, 0.0), (0.09, 0.02, 0.10), 0.01), PLAIN)
    return b


def tubes(lines, sides=6):
    """Thin cords and rods, straight from their middle lines: (points, radius, material)."""
    P, T, at = [], [], 0
    for pts, r, mat in lines:
        q = np.asarray(pts, F)
        d = np.gradient(q, axis=0)
        d /= np.linalg.norm(d, axis=1)[:, None] + 1e-9
        for i in range(len(q)):
            a = np.cross(d[i], (0, 1, 0) if abs(d[i][1]) < 0.9 else (1, 0, 0))
            a /= np.linalg.norm(a)
            b = np.cross(d[i], a)
            for j in range(sides):
                w = 2 * np.pi * j / sides
                n = a * C(w) + b * S(w)
                P.append([*(q[i] + n * r), *n, 0.9, 0.35, mat])
        for i in range(len(q) - 1):
            for j in range(sides):
                e, f = at + i * sides + j, at + i * sides + (j + 1) % sides
                T += [[e, f, e + sides], [f, f + sides, e + sides]]
        at += len(q) * sides
    return np.array(P, F), np.array(T, np.int32)


def goal(coarse):
    """The mouth opens towards z; the frame is turned bone, the net knotted cord."""
    W, H, D, t = 1.22, 1.35, 1.05, np.linspace(0, 1, 9)
    arc = lambda a, b: [tuple(v(*a) + (v(*b) - v(*a)) * k) for k in t]
    L = []
    for s in (-1, 1):
        L.append((arc((s * W, 0, 0), (s * W, H, 0)), 0.065, ROBE))
        for y in (0.10, 0.62, 1.16):
            L.append((arc((s * W, y, 0), (s * W, y + 0.07, 0)), 0.082, GILT))
        L.append((arc((s * W, 0.03, 0), (s * W * 0.86, 0.03, -D)), 0.040, PLAIN))
        L.append((arc((s * W, H, 0), (s * W * 0.90, H * 0.90, -D * 0.45)), 0.032, PLAIN))
        L.append((arc((s * W * 0.90, H * 0.90, -D * 0.45), (s * W * 0.86, 0.03, -D)), 0.032, PLAIN))
    L.append((arc((-W - 0.03, H, 0), (W + 0.03, H, 0)), 0.060, ROBE))
    L.append((arc((-W * 0.90, H * 0.90, -D * 0.45), (W * 0.90, H * 0.90, -D * 0.45)), 0.030, PLAIN))
    L.append((arc((-W * 0.86, 0.03, -D), (W * 0.86, 0.03, -D)), 0.040, PLAIN))

    def roof(u, w):
        """A point of the net: u -1..1 across, w 0..1 from the bar down the back."""
        if w < 0.35:
            k = w / 0.35
            y, z, x = H - 0.10 * H * k, -D * 0.45 * k, W * (1 - 0.10 * k)
        else:
            k = (w - 0.35) / 0.65
            y, z, x = H * 0.90 * (1 - k) + 0.03, -D * (0.45 + 0.55 * k), W * (0.90 - 0.04 * k)
        sag = 0.06 * (1 - u * u) * S(np.pi * w)
        return (u * x, y - sag, z - sag)
    if not coarse:
        n, m = 15, 11
        for i in range(n):
            L.append(([roof(-1 + 2 * i / (n - 1), j / 12) for j in range(13)], 0.0075, PLAIN))
        for j in range(1, m):
            L.append(([roof(-1 + 2 * i / 12, j / m) for i in range(13)], 0.0075, PLAIN))
        for s in (-1, 1):
            for i in range(1, 8):
                k = i / 8
                a = roof(s, 0.35 * min(1, k * 2.2)) if k < 0.45 else roof(s, 0.35 + 0.65 * (k - 0.45) / 0.55)
                L.append(([a, (s * W * (1 - 0.14 * k), 0.03, -D * k)], 0.0075, PLAIN))
            for i in range(1, 7):
                y = i / 7 * H * 0.9
                L.append(([(s * W, y, 0), roof(s, 0.35 + 0.65 * (1 - y / (H * 0.9)))], 0.0075, PLAIN))
    return tubes(L, 10 if not coarse else 4)


def thing(name):
    if name == 'pine':
        # A tree as a carver makes one: tiers of notched boughs on a stem.
        b = Block((-0.95, -0.05, -0.95), (0.95, 2.75, 0.95), 0.022)
        b.add(b.rod((0, 0, 0), (0, 2.5, 0), 0.10, 0.03), INK)
        a = np.arctan2(b.x, b.z)
        q = np.sqrt(b.x ** 2 + b.z ** 2)
        for i in range(6):
            y, r = 0.45 + 0.36 * i, 0.80 * (1 - i / 6.6)
            w = r * (0.80 + 0.20 * np.abs(S(a * (5 - i // 3) + i * 1.3)))
            t = (b.y - y) / 0.52
            b.add(np.maximum(np.maximum((q - w * np.clip(1 - t, 0, 1) ** 0.85) * 0.55, y + 0.10 * (q / r) ** 2 * -1 - b.y), b.y - y - 0.52), ROBE, 0.01)
            b.groove(np.abs(((a * (10 - i) / np.pi + i * 0.3) % 1) - 0.5) * 0.28 * q, 0.016, 0.012, (t > 0) & (t < 0.8) & (q > 0.1))
            # Snow lying on the boughs.
            b.paint((t > 0.25) & (t < 1.05) & (S(a * 3 + i * 2) > -0.1) & (q < w * 0.8), PLAIN)
        return b
    if name == 'reed':
        b = Block((-0.62, -0.02, -0.62), (0.62, 1.5, 0.62), 0.012)
        r = np.random.default_rng(3)
        b.add(b.ball((0, -0.05, 0), (0.55, 0.20, 0.55)), PLAIN, 0.03)
        for i in range(15):
            w, k = r.random() * 6.28, 0.42 * np.sqrt(r.random())
            x, z = k * C(w), k * S(w)
            h, l = 0.75 + 0.65 * r.random(), 0.16
            top = (x + l * C(w), h, z + l * S(w))
            b.add(b.path([(x, 0, z), (x + l * 0.3 * C(w), h * 0.6, z + l * 0.3 * S(w)), top], 0.020, 0.013), TRIM)
            if i % 2 == 0:
                b.add(b.rod(on((x, 0, z), top, 0.80), top, 0.046, 0.040), INK, 0.004)
        return b
    if name == 'rock':
        b = Block((-0.65, -0.05, -0.65), (0.65, 0.75, 0.65), 0.012)
        b.add(b.ball((0, 0.12, 0), (0.52, 0.50, 0.50)), ROBE)
        b.add(b.ball((0.18, 0.10, 0.12), (0.36, 0.34, 0.34)), ROBE, 0.05)
        for k in range(5):
            w = k * 1.3
            b.cut(b.box((0.62 * C(w), 0.42, 0.62 * S(w)), (0.2, 0.5, 0.2), 0.02, -w, 0.3), 0.03)
        # A carved spiral, and snow on the head of it.
        a, q = np.arctan2(b.y - 0.27, b.x), np.sqrt((b.y - 0.27) ** 2 + b.x ** 2)
        b.groove(np.abs(((q / 0.075 - a / 2 / np.pi) % 1) - 0.5) * 0.075, 0.014, 0.011, (q < 0.24) & (b.z > 0), INK)
        b.paint(b.y > 0.46 + 0.05 * S(b.x * 9) * C(b.z * 7), PLAIN)
        return b
    if name == 'house':
        b = Block((-1.35, -0.05, -1.05), (1.35, 2.5, 1.05), 0.022)
        b.add(b.box((0, 0.62, 0), (1.05, 0.68, 0.75), 0.02), ROBE)
        roof = np.maximum((np.abs(b.z) * 0.80 + (b.y - 2.05) * 0.60), np.abs(b.x) - 1.24)
        b.add(np.maximum(roof, 1.12 - b.y), PLAIN, 0.01)
        b.groove(np.abs(((b.y * 5.5) % 1) - 0.5) / 5.5, 0.018, 0.016, (roof < 0.03) & (b.y > 1.15) & (np.abs(b.x) < 1.2))
        b.groove(np.abs(((b.y * 4.2) % 1) - 0.5) / 4.2, 0.018, 0.014, b.y < 1.2)
        b.add(b.box((0.55, 2.0, 0), (0.15, 0.42, 0.15), 0.02), TRIM)
        b.cut(b.box((-0.1, 0.45, 0.78), (0.22, 0.45, 0.08), 0.02), 0, INK)
        for x in (-0.68, 0.55):
            b.cut(b.box((x, 0.75, 0.78), (0.17, 0.19, 0.06), 0.01), 0, GILT)
            b.add(b.box((x, 0.75, 0.74), (0.012, 0.19, 0.02)), INK)
            b.add(b.box((x, 0.75, 0.74), (0.17, 0.012, 0.02)), INK)
        return b
    if name == 'tower':
        b = Block((-0.95, -0.05, -0.95), (0.95, 3.7, 0.95), 0.028)
        a = np.arctan2(b.x, b.z)
        b.add(b.turned([0, 0.2, 0.35, 2.6, 2.8, 3.0, 3.35], [0.88, 0.85, 0.72, 0.62, 0.74, 0.82, 0.82]), ROBE)
        b.cut(b.turned([3.0, 3.6], [0.62, 0.64]))
        b.cut(np.maximum(3.12 - b.y, np.abs(((a * 7 / 2 / np.pi) % 1) - 0.5) * 0.75 - 0.18))
        row = np.floor(b.y / 0.28)
        q = np.sqrt(b.x ** 2 + b.z ** 2)
        b.groove(np.minimum(np.abs(((b.y / 0.28) % 1) - 0.5) * 0.28, np.abs(((a * 6 / np.pi + 0.5 * (row % 2)) % 1) - 0.5) * 0.36), 0.020, 0.016, (q > 0.5) & (b.y < 2.7))
        for y, w in ((1.0, 0.3), (1.9, -0.5)):
            b.cut(b.box((0.66 * S(w), y, 0.66 * C(w)), (0.07, 0.22, 0.10), 0.02, -w), 0, GILT)
        b.paint((b.y > 3.32), PLAIN)
        return b
    if name == 'lantern':
        b = Block((-0.3, -0.05, -0.3), (0.3, 1.75, 0.3), 0.011)
        b.add(b.turned([0, 0.06, 0.12, 0.5, 0.62, 0.70, 1.02, 1.06], [0.16, 0.16, 0.07, 0.05, 0.10, 0.055, 0.055, 0.15]), ROBE)
        b.add(b.box((0, 1.22, 0), (0.115, 0.15, 0.115), 0.01), GILT)
        for sx in (-1, 1):
            for sz in (-1, 1):
                b.add(b.rod((sx * 0.12, 1.05, sz * 0.12), (sx * 0.12, 1.40, sz * 0.12), 0.018), INK)
        b.add(b.turned([1.38, 1.42, 1.60, 1.66], [0.20, 0.20, 0.03, 0.02]), TRIM)
        b.add(b.ball((0, 1.67, 0), 0.035), GILT)
        return b
    if name == 'boat':
        b = Block((-0.75, -0.05, -1.9), (0.75, 1.35, 1.9), 0.024)
        t = np.clip(np.abs(b.z) / 1.8, 0, 1)
        hull = b.ball((0, 0.62, 0), (0.62, 0.62, 1.75))
        up = 0.62 + 0.42 * t ** 3
        hull = np.maximum(hull, b.y - up)
        b.add(hull, ROBE)
        for s in (-1, 1):
            b.add(b.path([(0, 0.35, s * 1.45), (0, 0.75, s * 1.72), (0, 1.15, s * 1.66), (0, 1.25, s * 1.50)], 0.06, 0.04), TRIM, 0.03)
        b.cut(np.maximum(b.ball((0, 0.75, 0), (0.50, 0.42, 1.5)), 0.42 - b.y))
        b.groove(np.abs((((b.y - 0.40 * t ** 3) * 7) % 1) - 0.5) / 7, 0.018, 0.014, hull < 0.03)
        for z in (-0.7, 0, 0.7):
            b.add(b.box((0, 0.52, z), (0.50, 0.03, 0.10), 0.01), TRIM)
        b.paint((b.y < 0.55) & (b.y > 0.43) & (np.abs(b.x) < 0.4), PLAIN)
        return b
    if name == 'puck':
        # A slice of amber, coin sized for giants.
        b = Block((-1.2, -0.6, -1.2), (1.2, 0.6, 1.2), 0.03)
        b.add(b.turned([-0.36, -0.30, 0.30, 0.36], [0.90, 1.0, 1.0, 0.90]), GILT)
        q = np.sqrt(b.x ** 2 + b.z ** 2)
        b.groove(np.abs(q - 0.62), 0.05, 0.05, np.abs(b.y) > 0.2, INK)
        return b
    if name == 'bench':
        b = Block((-0.6, -0.05, -0.35), (0.6, 0.55, 0.35), 0.011)
        b.add(b.box((0, 0.34, 0), (0.52, 0.045, 0.24), 0.02), ROBE)
        for s in (-1, 1):
            b.add(b.box((s * 0.38, 0.16, 0), (0.05, 0.17, 0.18), 0.02), TRIM, 0.01)
        return b
    # Two walrus tusks crossed over a stone: the way in.
    b = Block((-1.0, -0.05, -0.3), (1.0, 2.1, 0.3), 0.016)
    for s in (-1, 1):
        b.add(b.path([(s * 0.75, 0, 0), (s * 0.80, 0.6, 0.02 * s), (s * 0.55, 1.25, 0.06 * s), (s * -0.12, 1.95, 0.10 * s)], 0.13, 0.03), SKIN)
        b.add(b.path([(s * 0.75, 0.30, 0), (s * 0.79, 0.42, 0.01 * s)], 0.145), GILT, 0.004)
    return b


THINGS = ['pine', 'reed', 'rock', 'house', 'tower', 'lantern', 'boat', 'puck', 'bench', 'tusks']
KINDS = ['page', 'knight', 'bishop', 'rook', 'queen', 'king', 'keeper']


def jobs():
    j = {}
    for k in KINDS:
        j[k + '.body'] = (body, (k,), 0.42 if k != 'knight' else 0.55)
        j[k + '.arms'] = (arms, (k,), 0.22)
        for m, n in ((0, 'calm'), (1, 'glad'), (-1, 'glum')):
            j[k + '.' + n] = (head, (k, m), 0.36)
    j['coach'] = (walrus, (0,), 1)
    for i, n in enumerate(('hood', 'cap', 'seal', 'owl')):
        j['watch.' + n] = (watcher, (i,), 0.10)
    j['thing.goal'] = (goal, (), 0)
    for n in THINGS:
        j['thing.' + n] = (thing, (n,), {'house': 0.10, 'tower': 0.12, 'puck': 0.07, 'boat': 0.10}.get(n, 0.09))
    return j


def make(name):
    fn, a, share = jobs()[name]
    if fn is goal:
        return name, [goal(False), goal(True)]
    b = fn(*a)
    full = 38000 * share
    counts = [int(full), int(full * 0.27)] if not name.startswith(('watch', 'thing')) else [int(full), int(full * 0.35)]
    return name, b.mesh(counts, seed=sum(map(ord, name)))


if __name__ == '__main__':
    names = [n for n in jobs() if len(sys.argv) < 3 or any(n.startswith(p) for p in sys.argv[2:])]
    with ProcessPoolExecutor(3) as ex, open(sys.argv[1], 'wb') as f:
        for name, ms in ex.map(make, names):
            for i, m in enumerate(ms):
                pack(f, '%s.%d' % (name, i), m)
            print(name, [(len(m[0]), len(m[1])) for m in ms], flush=True)
