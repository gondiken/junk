"""Cuts and tunes the recordings, plays the music with them and packs everything into one file.
usage: sounds.py <folder with earshot's mp3 files> <assets folder>"""
import math
import subprocess
import sys
import numpy as np
from numba import njit
from scipy.signal import butter, fftconvolve, sosfilt, sosfiltfilt

R = 32000
SRC = ''
rng = np.random.default_rng(12)


def load(n):
    r = subprocess.run(['ffmpeg', '-v', 'error', '-i', '%s/%s.mp3' % (SRC, n), '-ac', '1', '-ar', str(R), '-f', 'f32le', '-'], capture_output=True, check=True)
    x = np.frombuffer(r.stdout, np.float32).astype(np.float64)
    a = np.abs(x)
    s = int(np.argmax(a > a.max() * 0.02))
    return x[max(0, s - 40):]


def filt(x, lo=None, hi=None, order=2):
    if lo:
        x = sosfiltfilt(butter(order, lo, 'high', fs=R, output='sos'), x)
    if hi:
        x = sosfiltfilt(butter(order, hi, 'low', fs=R, output='sos'), x)
    return x


def pitch(x, k):
    n = int(len(x) / k)
    return np.interp(np.arange(n) * k, np.arange(len(x)), x)


def fade(x, a=0.002, b=0.03):
    x = x.copy()
    n, m = int(a * R), int(b * R)
    x[:n] *= np.linspace(0, 1, n)
    x[-m:] *= np.linspace(1, 0, m) ** 1.5
    return x


def norm(x, p=0.8):
    return x / np.abs(x).max() * p


def mix(*parts):
    """(sound, seconds, gain) laid over one another."""
    n = max(int(t * R) + len(x) for x, t, _ in parts)
    o = np.zeros(n)
    for x, t, g in parts:
        i = int(t * R)
        o[i:i + len(x)] += x * g
    return o


def room(x, secs=0.9, wet=0.18, seed=3, dark=3200):
    n = int(secs * R)
    r = np.random.default_rng(seed).normal(0, 1, n) * np.exp(-np.arange(n) / R * 6.9 / secs)
    r = filt(r, 250, dark)
    r /= np.sqrt((r * r).sum())
    return np.concatenate([x, np.zeros(n)]) + fftconvolve(np.concatenate([x, np.zeros(n)]), r)[:len(x) + n] * wet


def ring(x, cross):
    """Makes the end run into the beginning."""
    c = int(cross * R)
    t = np.linspace(0, math.pi / 2, c)
    y = x[:-c].copy()
    y[:c] = x[:c] * np.sin(t) + x[-c:] * np.cos(t)
    return y


# ---- Snow ----------------------------------------------------------------------------------------------------------

def edge():
    """An edge cutting packed snow: a skate's scrape brought down low, with footsteps' crunch broken over it."""
    s = pitch(load('ice_skate-glide'), 0.62)
    s = filt(s, 110, 1500)
    s = s[int(0.8 * R):int(8.2 * R)]
    env = np.sqrt(np.convolve(s * s, np.ones(6000) / 6000, 'same')) + 1e-4
    s = s / env
    crunch = filt(pitch(load('step-snow'), 0.55), 90, 1700)
    o = np.zeros(len(s))
    t = 0
    while t < len(s) - len(crunch):
        k = rng.uniform(0.8, 1.25)
        c = pitch(crunch, k)
        c = c[:min(len(c), len(o) - t)]
        o[t:t + len(c)] += c * rng.uniform(0.5, 1.0)
        t += int(rng.uniform(0.05, 0.12) * R)
    o /= np.sqrt((o * o).mean())
    return norm(ring(s * 0.45 + o * 0.75, 0.4), 0.7)


def slide():
    """Skis pushed sideways: the same snow, broader and rougher."""
    c0 = filt(load('step-powder'), 120, 2300)
    c1 = filt(load('step-snow'), 120, 2300)
    n = 4 * R
    o = np.zeros(n + R)
    t = 0
    while t < n:
        c = pitch(c0 if rng.random() < 0.5 else c1, rng.uniform(0.55, 0.85))
        c = c[:min(len(c), len(o) - t)]
        o[t:t + len(c)] += c * rng.uniform(0.4, 1.0)
        t += int(rng.uniform(0.02, 0.05) * R)
    return norm(ring(o[:n], 0.4), 0.7)


# ---- Music ---------------------------------------------------------------------------------------------------------

ROOT = {'nylon_guitar': 57, 'upright_bass': 38, 'vibraphone': 65, 'glockenspiel': 84, 'felt_piano': 72, 'pizzicato': 72.15, 'harp': 72, 'kalimba': 72,
        'celesta': 72, 'dulcimer': 69, 'marimba': 72, 'hand_bell': 60, 'music_box': 84,
        'steel_guitar': 57, 'xylophone': 84, 'handpan': 57}
CACHE = {}


def tone(name, midi, vel=1.0, hold=None):
    if name not in CACHE:
        CACHE[name] = norm(load('note-' + name), 1)
    key = (name, midi)
    if key not in CACHE:
        CACHE[key] = pitch(CACHE[name], 2 ** ((midi - ROOT[name]) / 12))
    x = CACHE[key]
    if hold:
        n = min(len(x), int(hold * R))
        x = x[:n] * np.concatenate([np.ones(max(0, n - 2400)), np.linspace(1, 0, min(n, 2400)) ** 1.3])
    return x * vel


class Tape:
    """One part of a tune; what rings past the end comes back at the beginning."""

    def __init__(self, secs):
        self.n = int(secs * R)
        self.x = np.zeros(self.n)

    def add(self, x, t, g=1.0, loose=0.006):
        i = int((t + rng.uniform(-loose, loose)) * R) % self.n
        while len(x):
            m = min(len(x), self.n - i)
            self.x[i:i + m] += x[:m] * g
            x, i = x[m:], 0

    def done(self, wet=0.16, secs=1.3):
        y = room(self.x, secs, wet)
        o = y[:self.n].copy()
        o[:len(y) - self.n] += y[self.n:]
        return o


def synth(kind, midi, secs, bright=1.0):
    """Electronic voices, built from sine waves so that nothing in them turns harsh."""
    key = (kind, midi, round(secs, 3), bright)
    if key in CACHE:
        return CACHE[key]
    f, n = 440 * 2 ** ((midi - 69) / 12), int(secs * R)
    t = np.arange(n) / R
    x = np.zeros(n)
    top = int(min(9000, f * 40) / f)
    if kind == 'saw':
        # Three saws a little apart; the filter shuts as the note dies.
        for d, g in ((0, 1.0), (0.007, 0.7), (-0.006, 0.7)):
            for h in range(1, top + 1):
                fh = f * (1 + d) * h
                x += g / h * np.sin(2 * math.pi * fh * t + h * d * 300) * np.exp(-t * (1.2 + fh / (900 * bright)))
    elif kind == 'pad':
        for d in (0, 0.005, -0.005, 0.011):
            for h in range(1, min(top, 9) + 1):
                x += 1 / h ** 1.6 * np.sin(2 * math.pi * f * (1 + d) * h * t + h * d * 700)
        a = min(n // 3, int(0.06 * R))
        x[:a] *= np.linspace(0, 1, a)
    elif kind == 'bass':
        for h in range(1, 13):
            x += (0.6 if h == 1 else 1.3 / h) * np.sin(2 * math.pi * f * h * t) * np.exp(-t * (1.0 + 1.1 * h))
        x = np.tanh(1.6 * x)
    elif kind == 'pluck':
        for h in range(1, min(top, 15) + 1):
            x += 1 / h ** 1.15 * np.sin(2 * math.pi * f * h * t) * np.exp(-t * (4 + 5 * h / bright))
    m = min(n // 2, int(0.03 * R))
    x[-m:] *= np.linspace(1, 0, m)
    x[:48] *= np.linspace(0, 1, 48)
    CACHE[key] = norm(x, 1)
    return CACHE[key]


def pump(x, beat, deep=0.65):
    """The music ducks under each beat of the drum, as in a club."""
    t = (np.arange(len(x)) / R) % beat / beat
    return x * (1 - deep * np.exp(-t * 6.5))


def drive(beat, chords, hook, answer, swing, warm):
    """One lively tune in four parts: drum and bass, chords, melody, percussion. chords: (root, shape) per bar."""
    bar = 4 * beat
    total = bar * len(chords)
    low, bass, mid, pad, top, rhy = (Tape(total) for _ in range(6))
    for i, (r, q) in enumerate(chords):
        t = i * bar
        part = i // 8
        b0 = r if r < 46 else r - 12
        for k in range(4):
            low.add(BOOM, t + k * beat, 0.95, 0)
        if i % 8 == 7:
            for k in (3.5, 3.75):
                low.add(BOOM, t + k * beat, 0.6, 0)
        for k in (1, 3):
            low.add(SNARE, t + k * beat, 0.42, 0)
        # A bass that answers the drum.
        for k, n, v, l in ((0.5, 0, 1, 0.42), (1.5, 0, 0.9, 0.42), (2, 12, 0.6, 0.2), (2.5, 0, 1, 0.42), (3.25, 12, 0.6, 0.2), (3.5, 7 if i % 2 else 0, 0.95, 0.42)):
            bass.add(synth('bass', b0 + n, l * beat * 1.6), t + k * beat, 0.52 * v, 0)
        notes = [r + 12 + n for n in q] + [r + 24]
        notes = [p - 12 if p > 71 else p for p in notes]
        for k, l in ((0, 0.7), (0.75, 0.6), (1.5, 0.9), (2.75, 0.5), (3.5, 0.45)) if part % 2 == 0 else ((0, 0.9), (1, 0.5), (1.75, 0.6), (2.5, 0.9), (3.25, 0.6)):
            for p in notes:
                mid.add(synth('saw', p, l * beat * 1.3, warm), t + k * beat, 0.105, 0.002)
            mid.add(tone('steel_guitar', notes[1], 0.13, l * beat), t + k * beat)
        for p in notes[:3]:
            pad.add(synth('pad', p, bar * 0.98), t, 0.055, 0)
        # Sixteenths: a tick that swings, a clap to lean on, a fill at each corner.
        for k in range(16):
            late = swing * beat * 0.25 if k % 2 else 0
            rhy.add(TICK, t + k * beat / 4 + late, (0.20, 0.10, 0.34, 0.12)[k % 4], 0.001)
        for k in (1, 3):
            rhy.add(CLAP, t + k * beat, 0.30, 0.002)
        for k in (0.75, 2.25, 3.0) if part % 2 else (0.75, 1.5, 3.25):
            rhy.add(WOODY, t + k * beat, 0.22, 0.002)
        if i % 8 == 7:
            for k, d in ((2.5, 1.0), (2.75, 1.0), (3, 0.84), (3.25, 0.84), (3.5, 0.7), (3.75, 0.7)):
                rhy.add(pitch(TOM, d), t + k * beat, 0.34, 0)
    lines = hook + hook + answer + hook
    for i, b in enumerate(lines):
        t, first = i * bar, True
        for e in b.split():
            d, p = e.split(':')
            if int(p):
                g = 0.95 if first else 0.82
                top.add(synth('pluck', int(p), max(0.5, float(d) * beat * 1.6), 1.5), t, 0.30 * g, 0.001)
                top.add(synth('pluck', int(p) + 12, 0.4), t, 0.07 * g, 0.001)
                top.add(tone('marimba', int(p), 0.20 * g), t)
                # An echo three sixteenths later.
                top.add(synth('pluck', int(p), 0.4), t + 0.75 * beat, 0.09 * g, 0.001)
            first = False
            t += float(d) * beat
    a = low.done(0.04, 0.4) + pump(bass.done(0.03, 0.4), beat, 0.5)
    b = pump(mid.done(0.12, 0.9) + pad.done(0.10, 1.2), beat)
    # Phones have small speakers: less of the very low, more of what they can play.
    a = filt(a, 65)
    return [a * 0.72, b * 1.9, top.done(0.16, 1.1) * 1.65, rhy.done(0.07, 0.5) * 3.0], total


SUS = (0, 7, 14)
MAJ9, MIN7 = (0, 4, 7, 14), (0, 3, 7, 10)


def morning():
    """For the daylight mountains: bright and driving, in D."""
    BM, G, D, A, EM = (47, MIN7), (43, MAJ9), (50, MAJ9), (45, SUS), (40, MIN7)
    verse, lift = [BM, G, D, A] * 2, [G, A, BM, D, G, A, EM, A]
    hook = ['.75:78 .75:78 .5:81 .75:83 1.25:78', '.75:78 .75:78 .5:81 .5:83 .5:81 1:76', '.75:78 .75:78 .5:81 .75:86 1.25:85', '.75:83 .75:81 .5:78 1:76 1:0',
            '.75:78 .75:78 .5:81 .75:83 1.25:78', '.75:78 .75:78 .5:81 .5:83 .5:81 1:76', '.75:81 .75:83 .5:85 .75:86 1.25:90', '.75:88 .75:85 .5:81 2:0']
    answer = ['1.5:83 .5:86 1:86 1:90', '1.5:88 .5:85 2:81', '1.5:86 .5:85 1:83 1:78', '3:81 1:0', '1.5:83 .5:86 1:86 1:91', '1.5:90 .5:88 2:85', '.75:83 .75:79 .5:83 .75:86 1.25:91', '.75:90 .75:88 .5:85 2:0']
    return drive(60 / 126, verse + verse + lift + verse, hook, answer, 0.10, 1.0)


def neon():
    """For the two night mountains: a little darker and slower, in E minor."""
    EM, C, G, D, AM, B = (40, MIN7), (48, MAJ9), (43, MAJ9), (50, SUS), (45, MIN7), (47, MIN7)
    verse, lift = [EM, C, G, D] * 2, [AM, C, EM, D, AM, C, B, D]
    hook = ['.5:76 .5:79 .5:83 1:86 .5:83 1:79', '.5:76 .5:79 .5:84 1:83 .5:79 1:0', '.5:74 .5:79 .5:83 1:86 .5:88 1:86', '.5:81 .5:78 .5:81 1:83 1.5:0',
            '.5:76 .5:79 .5:83 1:86 .5:83 1:79', '.5:76 .5:79 .5:84 1:88 .5:86 1:83', '.5:91 .5:90 .5:86 1:83 .5:86 1:83', '.5:81 .5:83 .5:86 1:90 1.5:0']
    answer = ['1:84 1:88 1.5:91 .5:88', '1:88 1:86 2:83', '1:79 1:83 1.5:88 .5:86', '3:86 1:0', '1:84 1:88 1.5:91 .5:93', '1:91 1:88 2:84', '1:83 1:86 1.5:90 .5:86', '3:81 1:0']
    return drive(60 / 114, verse + verse + lift + verse, hook, answer, 0.22, 0.7)


def lounge():
    """For the menus: an easy beat under a felt piano."""
    beat = 60 / 88
    bar = 4 * beat
    ch = [(43, (0, 11, 16, 19, 26)), (45, (0, 10, 16, 19, 24)), (42, (0, 10, 15, 19, 24)), (47, (0, 10, 15, 19, 26))] * 2
    ch += [(40, (0, 10, 15, 19, 26)), (45, (0, 10, 16, 19, 26)), (50, (0, 11, 16, 19, 26)), (47, (0, 10, 15, 19, 24))]
    total = bar * len(ch)
    x, keys = Tape(total), Tape(total)
    for i, (r, q) in enumerate(ch):
        t = i * bar
        for k, g in ((0, 0.30), (1.75, 0.20), (2.5, 0.24)):
            for j, n in enumerate(q[1:]):
                keys.add(tone('felt_piano', r + n, g, 1.4 * beat), t + k * beat + j * 0.012)
        for k, n, v in ((0, 0, 1), (1.5, 0, 0.6), (2, 7, 0.7), (3.5, 12, 0.5)):
            x.add(tone('upright_bass', r + n if r + n < 54 else r + n - 12, 0.62 * v, 1.1 * beat), t + k * beat)
        for k, v in ((0, 0.6), (1.75, 0.34), (2.5, 0.5)):
            x.add(KICK, t + k * beat, v)
        for k in (1, 3):
            x.add(BRUSH, t + k * beat, 0.22)
        for k in range(8):
            x.add(TICK, t + (k / 2 + (0.09 if k % 2 else 0)) * beat, 0.12 if k % 2 else 0.07)
        for k, n in ((((0.5, 3), (1, 4), (3, 2)), ((2, 4), (2.5, 3)), ((0.75, 2), (1.25, 4), (3.25, 3)), ((1.5, 4),)))[i % 4]:
            keys.add(tone('vibraphone', r + 12 + q[n] if r + q[n] < 72 else r + q[n], 0.13), t + k * beat)
    return keys.done(0.20, 1.4) + x.done(0.08, 0.7), total


# ---- Packing -------------------------------------------------------------------------------------------------------

STEP = np.array([int(v) for v in """7 8 9 10 11 12 13 14 16 17 19 21 23 25 28 31 34 37 41 45 50 55 60 66 73 80 88 97 107 118 130 143 157 173 190 209 230 253
279 307 337 371 408 449 494 544 598 658 724 796 876 963 1060 1166 1282 1411 1552 1707 1878 2066 2272 2499 2749 3024 3327 3660 4026 4428 4871 5358 5894 6484 7132
7845 8630 9493 10442 11487 12635 13899 15289 16818 18500 20350 22385 24623 27086 29794 32767""".split()])


@njit(cache=True)
def ima(x, STEP):
    out = np.zeros((len(x) + 1) // 2, np.uint8)
    p, ix = 0, 0
    move = (-1, -1, -1, -1, 2, 4, 6, 8)
    for i in range(len(x)):
        st = STEP[ix]
        d = x[i] - p
        v = 0
        if d < 0:
            v, d = 8, -d
        q = st >> 3
        if d >= st:
            v |= 4
            d -= st
            q += st
        if d >= st >> 1:
            v |= 2
            d -= st >> 1
            q += st >> 1
        if d >= st >> 2:
            v |= 1
            q += st >> 2
        p = max(-32768, min(32767, p - q if v & 8 else p + q))
        ix = max(0, min(88, ix + move[v & 7]))
        out[i // 2] |= v << (4 * (i & 1))
    return out


def main():
    global SRC, BRUSH, KICK, CLAP, TICK, BOOM, SNARE, TOM, WOODY
    SRC, out = sys.argv[1], sys.argv[2]
    BRUSH = norm(filt(load('snare-brush'), 150, 4200), 0.8)
    KICK = norm(filt(load('kick-soft'), 45, 2500), 0.9)[:int(0.3 * R)]
    CLAP = norm(filt(load('clap-hands'), 300, 5000), 0.7)
    TICK = norm(filt(load('shaker-tick'), 2500, 7500), 0.6)[:int(0.07 * R)]
    TICK = TICK * np.linspace(1, 0, len(TICK))
    BOOM = norm(filt(load('kick-punch'), 38, 5000), 0.9)[:int(0.32 * R)]
    BOOM = BOOM * np.minimum(1, np.linspace(6, 0, len(BOOM)))
    SNARE = norm(filt(load('snare-tight'), 130, 5200), 0.8)[:int(0.22 * R)]
    SNARE = SNARE * np.minimum(1, np.linspace(3, 0, len(SNARE)))
    TOM = norm(filt(load('tom-mid'), 60, 4000), 0.8)[:int(0.4 * R)]
    WOODY = norm(filt(load('tock-wood'), 200, 5000), 0.6)[:int(0.15 * R)]
    cow = load('note-cowbell')
    snow, powder = load('step-snow'), load('step-powder')
    cloth, flag = load('swipe-cloth'), load('cloth-flag')
    s = {}
    s['~edge'] = edge()
    s['~slide'] = slide()
    s['~flap'] = norm(ring(filt(np.tile(pitch(flag[:int(0.9 * R)], 1.25), 4), 90, 1800), 0.2), 0.6)
    s['push'] = fade(mix((filt(pitch(snow, 0.8), 90, 2600), 0, 1.0), (filt(pitch(snow, 0.7), 90, 2600), 0.24, 0.8), (pitch(cloth, 1.1), 0.02, 0.6)))
    s['land'] = fade(mix((filt(pitch(powder, 0.62), 60, 1500), 0, 0.9), (pitch(load('thump-soft'), 0.8), 0, 0.9)))
    s['thump'] = fade(mix((pitch(load('hurt-thud'), 0.9), 0, 0.9), (filt(pitch(powder, 0.7), 80, 1800), 0.03, 0.7), (pitch(cloth, 0.8), 0.05, 0.7)))
    s['poof'] = fade(mix((pitch(load('blow-puff'), 0.8), 0, 0.7), (pitch(cloth, 0.75), 0, 0.8), (filt(pitch(powder, 0.75), 80, 2000), 0.04, 0.6)))
    s['brush'] = fade(pitch(load('whoosh-cloth'), 0.95))
    s['tree'] = fade(mix((filt(load('cloth-rustle'), 200, 4200), 0, 0.7), (filt(pitch(load('cloth-rustle'), 0.7), 200, 3600), 0.09, 0.5), (pitch(cloth, 0.9), 0, 0.8)))
    s['tap'] = fade(mix((filt(load('knock-soft')[:int(0.2 * R)], 80, 3600), 0, 0.8), (pitch(cloth, 1.5), 0.0, 0.35)))
    s['turn'] = fade(filt(pitch(cloth, 1.3), 80, 3000))
    s['pull'] = fade(filt(pitch(load('swish-soft'), 0.9), 120, 3000))
    s['note'] = fade(norm(tone('dulcimer', 74), 0.7)[:int(1.6 * R)], 0.001, 0.8)
    s['bell'] = fade(norm(tone('kalimba', 76), 0.7), 0.001, 0.3)
    # Fast pad: a quick swell of a chord under a passing rush of cloth.
    up = [(synth('saw', p, 0.5, 1.4), 0.035 * i, 0.20) for i, p in enumerate((62, 69, 74, 78, 81))]
    s['boost'] = fade(room(mix(*up, (filt(load('whoosh_fast-sleeve'), 150, 3800), 0, 0.55)), 0.7, 0.15)[:int(1.0 * R)], 0.002, 0.5)
    # Button: a sprung thud that bends upwards.
    n = int(0.5 * R)
    t = np.arange(n) / R
    bend = np.sin(2 * math.pi * np.cumsum(150 + 210 * (1 - np.exp(-t * 9)) + 22 * np.sin(t * 95) * np.exp(-t * 6)) / R) * np.exp(-t * 7)
    s['boing'] = fade(mix((bend, 0, 0.7), (pitch(load('tom-high'), 0.9)[:int(0.5 * R)], 0, 0.5), (pitch(cloth, 1.2), 0.03, 0.4)))
    s['rail'] = fade(mix((filt(load('land-wood'), 80, 4500), 0, 0.7), (filt(pitch(load('slide-panel'), 1.2), 200, 4200)[:int(0.7 * R)], 0.03, 0.5)), 0.001, 0.15)
    s['splash'] = fade(filt(load('splash-small'), 120, 6500), 0.001, 0.1)
    s['flip'] = fade(filt(load('whoosh-spin'), 120, 4500)[int(0.52 * R):int(1.15 * R)], 0.05, 0.25)
    s['squeak'] = fade(mix((pitch(load('toy-squeak'), 1.1), 0, 0.6), (pitch(cloth, 0.8), 0, 0.6)))
    herd = [(pitch(cow, rng.choice([0.66, 0.75, 0.84, 1.0, 1.12])), rng.uniform(0, 2.4), rng.uniform(0.12, 0.42)) for _ in range(34)]
    cheer = load('crowd-cheer')
    chord = [(tone('dulcimer', p), 0.10 * i, 0.34) for i, p in enumerate((62, 66, 69, 74, 78, 81, 86))]
    chord += [(tone('glockenspiel', 86), 0.62, 0.16), (tone('upright_bass', 38), 0, 0.5)]
    s['win'] = fade(norm(room(mix(*herd, (filt(cheer, 200, 4200), 0.1, 0.30), *chord), 1.2, 0.18), 0.85), 0.002, 1.0)
    herd = [(pitch(cow, rng.choice([0.66, 0.75, 0.84])), rng.uniform(0, 1.6), rng.uniform(0.08, 0.26)) for _ in range(14)]
    s['done'] = fade(norm(room(mix(*herd, *[(tone('dulcimer', p), 0.12 * i, 0.34) for i, p in enumerate((62, 69, 74, 78))], (tone('upright_bass', 38), 0, 0.5)), 1.2, 0.18), 0.7), 0.002, 1.0)
    s['prize'] = fade(norm(room(mix(*[(tone('harp', p), 0.075 * i, 0.3) for i, p in enumerate((62, 66, 69, 74, 78, 81, 86, 90))], (tone('glockenspiel', 98 - 12), 0.62, 0.22)), 1.4, 0.24), 0.7), 0.001, 1.0)
    for k in list(s):
        if k[0] != '~':
            s[k] = norm(s[k], 0.8)
    for name, f in (('day', morning), ('night', neon)):
        parts, total = f()
        peak = np.abs(sum(parts)).max()
        for i, p in enumerate(parts):
            s['%%%s%d' % (name, i)] = p / peak * 0.75
        print(name, round(total, 1), 's')
    p, total = lounge()
    s['%menu0'] = norm(p, 0.6)
    head, body = [], b''
    for k, x in s.items():
        q = np.clip(np.round(x * 32767), -32768, 32767).astype(np.int64)
        e = ima(q, STEP).tobytes()
        head.append('%s %d %d' % (k, len(q), len(body)))
        body += e
    h = '\n'.join(head).encode()
    with open(out + '/sounds.bin', 'wb') as f:
        f.write(len(h).to_bytes(4, 'little') + h + body)
    print('\n'.join(head))
    if len(sys.argv) > 3:
        import soundfile
        for k, x in s.items():
            soundfile.write('%s/%s.wav' % (sys.argv[3], k.strip('~%')), x, R)


if __name__ == '__main__':
    main()
