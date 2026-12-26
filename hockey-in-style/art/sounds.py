"""Cuts and tunes the recordings, plays the music and packs everything into one file.
usage: sounds.py <folder with earshot's mp3 files> <assets folder> [folder for wav copies]"""
import math
import subprocess
import sys
import wave
import numpy as np
from scipy.signal import butter, sosfiltfilt

R = 32000
SRC = sys.argv[1]
rng = np.random.default_rng(12)


def load(n, start=0.0, length=None):
    r = subprocess.run(['ffmpeg', '-v', 'error', '-i', '%s/%s.mp3' % (SRC, n), '-ac', '1', '-ar', str(R), '-f', 'f32le', '-'], capture_output=True, check=True)
    x = np.frombuffer(r.stdout, np.float32).astype(np.float64)
    a = np.abs(x)
    x = x[max(0, int(np.argmax(a > a.max() * 0.02)) - 40) + int(start * R):]
    return x[:int(length * R)] if length else x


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
    n, m = max(1, int(a * R)), min(len(x), int(b * R))
    x[:n] *= np.linspace(0, 1, n)
    x[-m:] *= np.linspace(1, 0, m) ** 1.5
    return x


def norm(x, p=0.8):
    return x / np.abs(x).max() * p


def mix(*parts):
    """(sound, seconds, gain) laid over one another."""
    n = max(int(s * R) + len(x) for x, s, _ in parts)
    o = np.zeros(n)
    for x, s, g in parts:
        o[int(s * R):int(s * R) + len(x)] += x * g
    return o


# ---- Music ------------------------------------------------------------------------------------------------------

def tune_of(x):
    """The pitch of a recorded note, in hertz."""
    y = x[int(0.03 * R):int(0.03 * R) + 8192] * np.hanning(min(8192, len(x) - int(0.03 * R)))[:8192]
    n = 1 << 17
    f = np.abs(np.fft.rfft(y, n))
    k = np.arange(len(f)) * R / n
    f[(k < 60) | (k > 2500)] = 0
    # The lowest strong peak is the note itself.
    top = f.max()
    i = int(np.argmax(f > top * 0.35))
    while f[i + 1] > f[i]:
        i += 1
    return k[i]


class Voice:
    """One recorded note, played at any pitch."""

    def __init__(self, name, long, peak=0.8):
        self.x = norm(fade(load(name, 0, long), 0.001, 0.12), peak)
        self.f = tune_of(self.x)
        if abs(self.f / hz(72) - 1) < 0.04:
            # All of these were played as a C; a short note only measures a little off.
            self.f = hz(72)
        self.kept = {}
        print('%s sounds at %.1f Hz' % (name, self.f))

    def at(self, f):
        k = f / self.f
        if k not in self.kept:
            self.kept[k] = fade(pitch(self.x, k), 0.001, 0.05)
        return self.kept[k]


def hz(midi):
    return 440 * 2 ** ((midi - 69) / 12)


def pad(f, long):
    """A soft held note: a few overtones that open and close slowly, two voices drifting apart."""
    t = np.arange(int(long * R)) / R
    o = np.zeros(len(t))
    for k, g in ((1, 1.0), (2, 0.38), (3, 0.16), (4, 0.08)):
        for d in (-0.6, 0.7):
            o += g * np.sin(2 * np.pi * (f * k + d * k ** 0.5) * t + k)
    return fade(o * (0.8 + 0.2 * np.sin(2 * np.pi * t / long)), 0.30, 0.6) * 0.3


def bass(f, long):
    t = np.arange(int(long * R)) / R
    o = sum(g * np.sin(2 * np.pi * f * k * t) * np.exp(-t * (1.4 + 2.0 * k)) for k, g in ((1, 1.0), (2, 0.55), (3, 0.30), (4, 0.14)))
    return fade(o, 0.004, 0.06)


def lay(o, x, at, g):
    """Adds a note; what rings past the end comes round to the start, so the loop has no seam."""
    i = int(round(at * R)) % len(o)
    while len(x):
        n = min(len(x), len(o) - i)
        o[i:i + n] += x[:n] * g
        x = x[n:]
        i = 0



def hit(name, long, lo=None, hi=None, rate=1, end=0.1):
    return norm(fade(filt(pitch(load(name, 0, long), rate), lo, hi), 0.001, end))


class Band:
    def __init__(self):
        self.v = {k: Voice(n, l) for k, n, l in (('keys', 'note-electric_piano', 1.6), ('pluck', 'note-muted_pluck', 0.5), ('mallet', 'note-vibraphone', 1.6), ('kal', 'note-kalimba', 1.2),
                                                 ('gtr', 'note-muted_guitar', 0.4), ('bass', 'note-pluck_bass', 0.9), ('fm', 'note-fm_keys', 1.0), ('glass', 'note-glass_pluck', 1.4))}
        self.kick, self.kick2 = hit('kick-punch', 0.35), hit('kick-deep', 0.45)
        self.clap, self.snap, self.snare = hit('clap-electro', 0.3), hit('clap-group', 0.25), hit('snare-tight', 0.25)
        self.hat, self.open = hit('hat-closed', 0.09, 4000), hit('hat-open', 0.3, 4000)
        self.shake, self.rim, self.tick = hit('shaker-tick', 0.12, 2500), hit('rim-click', 0.12), hit('knock-wood', 0.19)
        # Skates on ice, cut short, keep the beat too.
        g = load('ice_skate-glide')
        self.blade = norm(fade(filt(g[int(0.9 * R):int(1.1 * R)], 2500, 11000), 0.01, 0.12))


def tune(b, bpm, chords, rounds, melody, lead, comp, bassline, drums, swing=0.0):
    """Three parts: ground (beat, bass, chords), melody, and the busy one on top."""
    beat = 60 / bpm
    ground, song, top = (np.zeros(int(round(rounds * 16 * beat * R))) for _ in range(3))
    for r in range(rounds):
        for c, (low, notes) in enumerate(chords[r % len(chords)]):
            t0 = (r * 4 + c) * 4 * beat
            at = lambda s: t0 + (s / 4 + (swing if s % 2 else 0)) * beat
            for m in notes:
                lay(ground, pad(hz(m), 4.2 * beat), t0, 0.10)
            for s in comp:
                for m in notes:
                    lay(ground, b.v['keys'].at(hz(m)), at(s), 0.13)
            for s, up, l in bassline:
                n = b.v['bass'].at(hz(low + up))[:int(l * beat / 4 * R)]
                lay(ground, fade(n, 0.001, 0.04), at(s), 0.52)
            for s in drums['kick']:
                lay(ground, b.kick, at(s), 0.50)
            for s in drums['clap']:
                lay(ground, b.clap, at(s), 0.26)
                lay(ground, b.snap, at(s), 0.16)
            for s in range(0, 16, 2):
                lay(ground, b.hat, at(s), 0.07 if s % 4 else 0.04)
            line = melody[(r % len(melody))][c]
            for s, m, g in line:
                lay(song, b.v[lead].at(hz(m)), at(s), 0.36 * g)
                lay(song, b.v[lead].at(hz(m)), at(s) + 0.75 * beat, 0.09 * g)
                if r % 2:
                    lay(song, b.v['glass'].at(hz(m + 12)), at(s), 0.10 * g)
            up = sorted(notes) + [min(notes) + 12]
            for s in range(16):
                m = up[[0, 2, 4, 1, 3, 0, 2, 4, 3, 1, 4, 2, 0, 3, 2, 1][(s + c * 3) % 16]] + 12
                lay(top, b.v['gtr' if r % 2 else 'pluck'].at(hz(m)), at(s), 0.20 if s % 4 == 2 else 0.12)
                lay(top, b.shake, at(s), 0.10 if s % 4 == 2 else 0.05)
            for s in drums['open']:
                lay(top, b.open, at(s), 0.13)
            for s in drums['blade']:
                lay(top, b.blade, at(s), 0.16)
            if c == 3 and r % 2:
                for i, s in enumerate((12, 13, 14, 15)):
                    lay(top, b.snare, at(s), 0.10 + 0.05 * i)
    return [ground, song, top]


def n(*q):
    """Notes as (sixteenth, pitch); every one a little different in weight."""
    return [(s, m, 1.0 if s % 4 == 0 else 0.82) for s, m in q]


HOUSE = {'kick': (0, 4, 8, 12), 'clap': (4, 12), 'open': (2, 6, 10, 14), 'blade': (3, 11)}
BROKEN = {'kick': (0, 3, 8, 10), 'clap': (4, 12), 'open': (6, 14), 'blade': (2, 9)}
DRIVE = {'kick': (0, 6, 8, 11), 'clap': (4, 12, 15), 'open': (2, 10), 'blade': (7, 14)}
EASY = {'kick': (0, 7, 10), 'clap': (4, 12), 'open': (14,), 'blade': (6,)}


def songs():
    b = Band()
    s = {}
    # Black ice: E minor, straight ahead.
    A, B = [(40, (55, 59, 62, 66)), (36, (55, 59, 60, 64)), (43, (55, 59, 62, 69)), (38, (54, 57, 62, 64))], [(45, (55, 60, 64, 67)), (47, (54, 57, 62, 66)), (36, (55, 60, 64, 67)), (38, (54, 57, 62, 69))]
    M1 = [n((0, 71), (3, 74), (6, 76), (10, 74), (12, 71)), n((0, 72), (3, 71), (6, 67), (12, 69), (14, 71)), n((0, 74), (3, 78), (6, 79), (10, 78), (12, 74)), n((2, 76), (4, 74), (6, 71), (10, 69), (14, 71))]
    M2 = [n((0, 79), (4, 76), (6, 72), (10, 76), (14, 79)), n((0, 78), (4, 74), (6, 71), (12, 74)), n((0, 76), (3, 79), (6, 84), (10, 83), (12, 79)), n((0, 81), (4, 78), (8, 76), (10, 74), (14, 74))]
    s['play0'] = tune(b, 124, [A, A, B, A], 4, [M1, M1, M2, M1], 'kal', (3, 10), ((0, 0, 3), (3, 0, 2), (6, 12, 2), (8, 0, 3), (11, 7, 2), (14, 10, 2)), HOUSE)
    # Long stride: D dorian, rolling.
    A, B = [(38, (53, 57, 60, 64)), (43, (53, 59, 62, 65)), (46, (53, 57, 62, 65)), (36, (52, 55, 60, 64))], [(41, (57, 60, 64, 67)), (43, (59, 62, 65, 69)), (45, (60, 64, 67, 72)), (43, (59, 62, 65, 67))]
    M1 = [n((0, 69), (2, 72), (4, 74), (7, 72), (10, 69), (12, 67)), n((0, 71), (4, 74), (7, 77), (12, 74)), n((0, 74), (2, 77), (4, 81), (7, 79), (10, 77), (12, 74)), n((0, 76), (6, 72), (8, 67), (12, 69), (14, 72))]
    M2 = [n((0, 81), (3, 79), (6, 77), (8, 76)), n((0, 74), (3, 77), (6, 79), (10, 81), (14, 83)), n((0, 84), (3, 81), (6, 79), (8, 76), (12, 79)), n((0, 77), (4, 74), (8, 71), (12, 67))]
    s['play1'] = tune(b, 112, [A, A, B, A], 4, [M1, M1, M2, M1], 'mallet', (0, 6, 11), ((0, 0, 3), (4, 0, 1), (6, 7, 2), (8, 12, 2), (10, 10, 2), (13, 7, 2)), BROKEN, 0.03)
    # Last minute: B minor, quick.
    A, B = [(35, (54, 57, 62, 66)), (43, (55, 59, 62, 66)), (45, (57, 61, 64, 69)), (42, (54, 57, 61, 64))], [(40, (55, 59, 62, 67)), (42, (57, 61, 64, 66)), (43, (55, 59, 62, 66)), (45, (57, 61, 64, 67))]
    M1 = [n((0, 78), (2, 78), (3, 76), (6, 74), (8, 71)), n((0, 74), (2, 74), (3, 76), (6, 78), (10, 79)), n((0, 81), (3, 76), (6, 73), (8, 76), (12, 81)), n((0, 80 - 2), (4, 76), (6, 73), (10, 69))]
    M2 = [n((0, 83), (4, 79), (6, 76), (10, 79)), n((0, 81), (4, 78), (6, 73), (10, 78)), n((0, 79), (3, 78), (6, 74), (8, 71), (12, 74)), n((0, 76), (2, 78), (4, 79), (6, 81), (8, 85), (12, 81))]
    s['play2'] = tune(b, 132, [A, A, B, B], 4, [M1, M1, M2, M2], 'fm', (3, 7, 11), ((0, 0, 2), (2, 0, 1), (3, 12, 2), (6, 0, 2), (8, 0, 2), (10, 7, 2), (12, 12, 2), (14, 10, 2)), DRIVE)
    # Two for the pages: easy, but with a spring in it.
    A, B = [(36, (52, 55, 59, 64)), (45, (55, 60, 64, 67)), (41, (52, 57, 60, 64)), (43, (53, 57, 59, 62))], [(38, (53, 57, 60, 64)), (40, (55, 59, 62, 64)), (41, (57, 60, 64, 67)), (43, (55, 59, 62, 65))]
    M1 = [n((0, 76), (4, 79), (7, 76), (10, 74), (12, 71)), n((0, 72), (6, 76), (10, 69)), n((0, 72), (4, 76), (7, 79), (10, 81), (14, 79)), n((2, 77), (6, 74), (10, 71), (12, 67))]
    M2 = [n((0, 81), (4, 77), (8, 76), (12, 72)), n((0, 79), (4, 76), (8, 71)), n((0, 84), (3, 81), (6, 79), (10, 76), (12, 72)), n((0, 74), (4, 77), (8, 79), (12, 83))]
    x = tune(b, 100, [A, B, A, B], 4, [M1, M2, M1, M2], 'mallet', (0, 7), ((0, 0, 4), (7, 7, 2), (10, 12, 3), (14, 7, 2)), EASY, 0.05)
    s['menu0'] = [x[0] * 0.9 + x[1] * 0.8 + x[2] * 0.45]
    A, B = [(41, (57, 60, 64, 67)), (40, (55, 59, 62, 67)), (38, (53, 57, 60, 64)), (36, (55, 59, 62, 64))], [(46, (53, 57, 62, 65)), (45, (55, 60, 64, 67)), (43, (53, 58, 62, 65)), (36, (52, 58, 62, 67))]
    M1 = [n((0, 72), (3, 76), (6, 79), (12, 76)), n((0, 74), (3, 71), (6, 67), (12, 71)), n((0, 69), (3, 72), (6, 77), (12, 76)), n((0, 74), (6, 71), (10, 67))]
    M2 = [n((0, 77), (4, 74), (8, 70), (12, 74)), n((0, 76), (4, 79), (8, 84)), n((0, 82), (4, 79), (8, 77), (12, 74)), n((0, 76), (4, 74), (8, 72), (12, 70))]
    x = tune(b, 92, [A, A, B, A], 4, [M1, M1, M2, M1], 'kal', (0, 6, 10), ((0, 0, 4), (6, 12, 2), (10, 7, 3)), EASY, 0.06)
    s['menu1'] = [x[0] * 0.9 + x[1] * 0.85 + x[2] * 0.4]
    # Lamps on the canal: A flat, strolling, with a push on the off beat.
    A, B = [(44, (55, 60, 63, 67)), (41, (56, 60, 63, 67)), (46, (56, 61, 65, 68)), (39, (55, 58, 61, 65))], [(49, (56, 60, 63, 65)), (48, (55, 58, 63, 67)), (46, (56, 61, 65, 68)), (39, (55, 61, 63, 67))]
    M1 = [n((0, 75), (3, 72), (6, 70), (8, 67), (14, 68)), n((0, 70), (4, 72), (10, 75)), n((0, 77), (3, 75), (6, 73), (8, 70), (14, 72)), n((0, 73), (6, 70), (10, 67))]
    M2 = [n((0, 80), (6, 77), (8, 75), (12, 72)), n((0, 79), (4, 75), (6, 72), (12, 75)), n((0, 77), (4, 80), (8, 82), (12, 80)), n((0, 79), (6, 75), (10, 73), (14, 70))]
    x = tune(b, 106, [A, B, A, B], 4, [M1, M2, M1, M2], 'fm', (2, 6, 10), ((0, 0, 3), (6, 0, 2), (8, 7, 2), (11, 12, 2), (14, 10, 2)), BROKEN, 0.04)
    s['menu2'] = [x[0] * 0.9 + x[1] * 0.75 + x[2] * 0.4]
    # Morning on the pond: G, light on its feet.
    A, B = [(43, (55, 59, 62, 66)), (40, (55, 59, 62, 64)), (36, (55, 59, 60, 64)), (38, (54, 57, 60, 64))], [(45, (55, 60, 64, 67)), (38, (54, 60, 62, 66)), (47, (54, 57, 62, 66)), (40, (55, 59, 62, 67))]
    M1 = [n((0, 74), (2, 78), (4, 79), (10, 74)), n((0, 71), (4, 74), (6, 76), (12, 79)), n((0, 78), (4, 76), (6, 72), (12, 71)), n((2, 72), (4, 74), (8, 78), (12, 81))]
    M2 = [n((0, 83), (4, 81), (6, 79), (10, 76)), n((0, 78), (4, 81), (8, 74)), n((0, 74), (3, 78), (6, 81), (10, 83), (14, 81)), n((0, 79), (6, 76), (10, 74), (12, 71))]
    x = tune(b, 116, [A, A, B, A], 4, [M1, M1, M2, M1], 'mallet', (0, 6, 12), ((0, 0, 3), (4, 7, 2), (8, 12, 2), (12, 7, 3)), HOUSE)
    s['menu3'] = [x[0] * 0.85 + x[1] * 0.85 + x[2] * 0.35]
    # And four for winning.
    A = [(36, (55, 60, 64, 67)), (43, (55, 59, 62, 67)), (45, (57, 60, 64, 69)), (41, (57, 60, 65, 69))]
    M = [n((0, 79), (3, 79), (6, 84), (8, 83), (12, 79)), n((0, 74), (3, 79), (6, 83), (10, 86)), n((0, 84), (3, 81), (6, 76), (8, 81), (12, 84)), n((0, 81), (4, 84), (8, 88), (12, 86))]
    x = tune(b, 126, [A], 3, [M], 'mallet', (0, 3, 6, 10), ((0, 0, 3), (3, 0, 2), (6, 12, 2), (8, 0, 2), (11, 7, 2), (14, 12, 2)), HOUSE)
    s['party0'] = [x[0] * 0.9 + x[1] * 0.9 + x[2] * 0.7]
    A = [(38, (54, 57, 62, 66)), (45, (57, 61, 64, 69)), (43, (55, 59, 62, 67)), (45, (55, 61, 64, 69))]
    M = [n((0, 78), (4, 81), (6, 86), (10, 81)), n((0, 85), (4, 81), (8, 76), (12, 81)), n((0, 83), (3, 79), (6, 74), (8, 79), (12, 83)), n((0, 81), (3, 85), (6, 88), (10, 85), (12, 81))]
    x = tune(b, 118, [A], 3, [M], 'kal', (0, 6, 10), ((0, 0, 3), (4, 12, 2), (6, 0, 2), (8, 7, 2), (10, 12, 2), (14, 7, 2)), BROKEN, 0.03)
    s['party1'] = [x[0] * 0.9 + x[1] * 0.95 + x[2] * 0.7]
    A = [(41, (57, 60, 65, 69)), (38, (57, 60, 62, 65)), (46, (58, 62, 65, 70)), (36, (58, 60, 64, 67))]
    M = [n((0, 77), (2, 81), (4, 84), (8, 81), (12, 84)), n((0, 86), (4, 84), (6, 81), (10, 77)), n((0, 82), (4, 86), (8, 89), (12, 86)), n((0, 84), (3, 82), (6, 79), (8, 84), (12, 88))]
    x = tune(b, 132, [A], 3, [M], 'fm', (3, 7, 11), ((0, 0, 2), (3, 12, 2), (6, 0, 2), (8, 0, 2), (10, 7, 2), (14, 12, 2)), DRIVE)
    s['party2'] = [x[0] * 0.9 + x[1] * 0.85 + x[2] * 0.65]
    A = [(40, (56, 59, 64, 68)), (47, (54, 59, 63, 66)), (49, (56, 61, 64, 68)), (45, (57, 61, 64, 69))]
    M = [n((0, 80), (3, 83), (6, 88), (12, 83)), n((0, 87), (4, 83), (8, 78), (12, 83)), n((0, 85), (3, 80), (6, 76), (10, 80), (14, 85)), n((0, 81), (4, 85), (8, 88), (12, 85))]
    x = tune(b, 110, [A], 3, [M], 'mallet', (0, 3, 8, 11), ((0, 0, 3), (4, 7, 2), (6, 12, 2), (8, 0, 3), (12, 7, 2)), BROKEN, 0.05)
    s['party3'] = [x[0] * 0.9 + x[1] * 0.95 + x[2] * 0.7]
    return s


# ---- Packing -----------------------------------------------------------------------------------------------------

INDEX = [-1, -1, -1, -1, 2, 4, 6, 8] * 2
STEP = [7, 8, 9, 10, 11, 12, 13, 14, 16, 17, 19, 21, 23, 25, 28, 31, 34, 37, 41, 45, 50, 55, 60, 66, 73, 80, 88, 97, 107, 118, 130, 143, 157, 173, 190, 209, 230, 253,
        279, 307, 337, 371, 408, 449, 494, 544, 598, 658, 724, 796, 876, 963, 1060, 1166, 1282, 1411, 1552, 1707, 1878, 2066, 2272, 2499, 2749, 3024, 3327, 3660,
        4026, 4428, 4871, 5358, 5894, 6484, 7132, 7845, 8630, 9493, 10442, 11487, 12635, 13899, 15289, 16818, 18500, 20350, 22385, 24623, 27086, 29794, 32767]


def squeeze(x):
    """Four bits a sample (IMA ADPCM)."""
    v = np.clip(np.round(x * 32767), -32767, 32767).astype(int).tolist()
    if len(v) % 2:
        v.append(0)
    out, p, ix = bytearray(len(v) // 2), 0, 0
    for i, s in enumerate(v):
        st = STEP[ix]
        d = s - p
        c = 8 if d < 0 else 0
        d = abs(d)
        q = st >> 3
        if d >= st:
            c |= 4
            d -= st
            q += st
        if d >= st >> 1:
            c |= 2
            d -= st >> 1
            q += st >> 1
        if d >= st >> 2:
            c |= 1
            q += st >> 2
        p = max(-32768, min(32767, p - q if c & 8 else p + q))
        ix = max(0, min(88, ix + INDEX[c]))
        out[i >> 1] |= c << (4 * (i & 1))
    return len(v), bytes(out)


def main():
    s = {}

    def cut(name, src, long, lo=60, hi=9000, a=0.003, b=0.12, p=0.8, rate=1, start=0):
        s[name] = norm(fade(filt(pitch(load(src, start, long), rate), lo, hi), a, b), p)

    def of(src, long, lo=None, hi=None, rate=1, a=0.001, b=0.1, start=0):
        return norm(fade(filt(pitch(load(src, start, long), rate), lo, hi), a, b))

    # Blades: single strides cut from a recording of skating.
    g = filt(load('ice_skate-glide'), 250, 9500)
    e = np.convolve(np.abs(g), np.ones(800) / 800, 'same')
    peaks = []
    for i in np.argsort(-e):
        if all(abs(i - q) > 0.45 * R for q in peaks) and 0.2 * R < i < len(g) - 0.4 * R:
            peaks.append(int(i))
        if len(peaks) == 3:
            break
    for k, i in enumerate(peaks):
        s['skate%d' % k] = norm(fade(g[i - int(0.12 * R):i + int(0.24 * R)], 0.05, 0.16), 0.5)
    s['scrape'] = norm(mix((norm(fade(pitch(g[peaks[0] - int(0.1 * R):peaks[0] + int(0.4 * R)], 0.8), 0.01, 0.3)), 0, 0.8), (of('step-powder', 0.35, 400, 9000), 0.02, 0.3)), 0.6)
    # Stick and puck: wood on something hard and small.
    wood, knock, land = of('hit-wood', 0.25, 120, 8000), of('knock-wood', 0.19, 150, 8000), of('land-wood', 0.3, 60, 4000)
    s['pass'] = norm(mix((norm(pitch(knock, 1.35)), 0, 0.7), (norm(pitch(wood, 1.5)), 0.001, 0.4)), 0.65)
    s['shot'] = norm(mix((wood, 0, 0.9), (norm(pitch(knock, 0.9)), 0.002, 0.5), (of('kick-punch', 0.2, 60, 2500), 0, 0.35), (of('ice-crack', 0.2, 900, 9000), 0.004, 0.16)), 0.9)
    s['catch'] = norm(mix((norm(pitch(knock, 1.1)), 0, 0.6), (of('footstep-chip', 0.12, 300, 6000), 0.004, 0.2)), 0.5)
    s['save'] = norm(mix((of('shield-block', 0.5, 150, 7000, 1, 0.001, 0.3), 0, 0.7), (land, 0, 0.6)), 0.85)
    s['post'] = norm(mix((of('hit-metal', 0.9, 300, 9000, 1.25, 0.001, 0.6), 0, 0.8), (of('impact-metal', 0.5, 400, 9000, 1.3, 0.001, 0.3), 0, 0.35)), 0.8)
    s['plank'] = norm(mix((of('land-wood', 0.35, 70, 5000, 0.9), 0, 0.9), (norm(pitch(wood, 0.75)), 0.003, 0.5)), 0.85)
    cut('snow', 'step-snow', 0.35, 150, 7000, 0.002, 0.2, 0.6)
    s['knock'] = norm(mix((norm(pitch(wood, 0.7)), 0, 0.8), (land, 0.004, 0.8), (of('clapperboard-clap', 0.15, 200, 6000, 0.8), 0, 0.25)), 0.9)
    s['net'] = norm(mix((of('bag-drop', 0.4, 200, 6000, 1.2, 0.002, 0.25), 0, 0.7), (of('shaker-roll', 0.35, 1500, 9000, 1, 0.01, 0.2), 0.03, 0.25)), 0.7)
    s['puck'] = norm(mix((norm(pitch(knock, 0.8)), 0, 0.8), (norm(pitch(knock, 1.0)), 0.09, 0.35), (norm(pitch(knock, 1.1)), 0.15, 0.18), (of('ice-crack', 0.3, 700, 9000), 0, 0.2)), 0.85)
    cut('whistle', 'whistle-referee', 0.8, 500, 11000, 0.004, 0.2, 0.6)
    cut('horn', 'ship_horn-blast', 1.3, 60, 3500, 0.03, 0.5, 0.7, 1.12)
    cheer, group, clap = load('crowd-cheer', 0, 3.2), load('crowd-boo', 0, 2.2), load('applause-audience', 0, 3.0)
    s['cheer'] = norm(mix((norm(fade(filt(cheer, 120, 9000), 0.02, 1.4)), 0, 0.9), (norm(fade(filt(clap, 200, 9000), 0.1, 1.5)), 0.1, 0.35)), 0.85)
    s['aww'] = norm(fade(filt(pitch(group, 0.95), 120, 3500), 0.05, 0.9), 0.6)
    s['ooh'] = norm(fade(filt(pitch(group[:int(1.1 * R)], 1.25), 200, 3500), 0.06, 0.6), 0.5)
    # Pages.
    s['tap'] = norm(mix((norm(pitch(knock, 1.6)), 0, 0.7), (of('dice-throw', 0.08, 500, 9000), 0, 0.12)), 0.5)
    cut('wood', 'knock-wood', 0.19, 120, 8000, 0.001, 0.1, 0.7, 0.9)
    for name, parts in songs().items():
        # A phone's speaker gives little below 200 Hz: the low notes get overtones there.
        low = filt(parts[0], 45)
        warm = filt(np.tanh(low / np.abs(low).max() * 3.0), 180, 2600)
        parts[0] = low * 0.78 + warm * np.abs(low).max() * 0.20
        top = np.abs(sum(parts)).max()
        for i, p in enumerate(parts):
            s['%%%s.%d' % (name, i)] = p / top * 0.92
    head, body, at = [], [], 0
    for n, x in s.items():
        k, b = squeeze(x)
        head.append('%s %d %d' % (n, k, at))
        body.append(b)
        at += len(b)
        if len(sys.argv) > 3:
            with wave.open('%s/%s.wav' % (sys.argv[3], n.strip('%')), 'wb') as w:
                w.setparams((1, 2, R, 0, 'NONE', ''))
                w.writeframes((np.clip(x, -1, 1) * 32767).astype('<i2').tobytes())
        print('%-8s %.2f s  peak %.2f  centre %5.0f Hz' % (n, len(x) / R, np.abs(x).max(), (lambda f: (f * np.arange(len(f))).sum() / f.sum() * R / 2 / len(f))(np.abs(np.fft.rfft(x)) ** 2)))
    t = '\n'.join(head).encode()
    with open(sys.argv[2] + '/sounds.bin', 'wb') as f:
        f.write(len(t).to_bytes(4, 'little') + t + b''.join(body))


main()
