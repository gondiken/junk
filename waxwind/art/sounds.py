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


# ---- Bronze ----------------------------------------------------------------------------------------------------

def bar(f, long, bright, beat=2.5):
    """A struck bronze bar over its tube, played as a pair tuned a little apart so that the tone shimmers."""
    t = np.arange(int(long * 1.6 * R)) / R
    o = np.zeros(len(t))
    for ratio, amp, die in ((1, 1.0, 1.0), (2.757, 0.34 * bright, 0.34), (5.404, 0.20 * bright, 0.15), (8.933, 0.09 * bright, 0.08)):
        for d in (0, beat):
            q = f * ratio + d * min(1, ratio) * 0.5 * (1 if d else 0)
            if q < R * 0.45:
                o += amp * np.sin(2 * np.pi * q * t) * np.exp(-t / (long * 0.33 * die))
    tap = filt(rng.standard_normal(int(0.012 * R)), 900, 7000) * np.exp(-np.arange(int(0.012 * R)) / (0.003 * R))
    o[:len(tap)] += tap * 0.16 * bright
    return fade(o, 0.0008, 0.05)


# Five steps to the octave as a guitar or a piano would play them.
STEPS = [0, 200, 400, 700, 900]


def tone(n, base):
    return base * 2 ** ((n // 5) + STEPS[n % 5] / 1200)


def pad(f, long):
    """A soft held note: a few overtones that open and close slowly, two voices drifting apart."""
    t = np.arange(int(long * R)) / R
    o = np.zeros(len(t))
    for k, g in ((1, 1.0), (2, 0.42), (3, 0.20), (4, 0.10), (6, 0.05)):
        for d in (-0.7, 0.8):
            o += g * np.sin(2 * np.pi * (f * k + d * k ** 0.5) * t + k)
    return fade(o * (0.8 + 0.2 * np.sin(2 * np.pi * t / long)), 0.35, 0.5) * 0.3


def bass(f, long):
    """A round plucked bass."""
    t = np.arange(int(long * R)) / R
    o = sum(g * np.sin(2 * np.pi * f * k * t) * np.exp(-t * (1.6 + 2.2 * k)) for k, g in ((1, 1.0), (2, 0.6), (3, 0.35), (4, 0.18), (5, 0.10)))
    return fade(o, 0.004, 0.06)


def lay(o, x, at, g):
    """Adds a note; what rings past the end comes round to the start, so the loop has no seam."""
    i = int(round(at * R)) % len(o)
    while len(x):
        n = min(len(x), len(o) - i)
        o[i:i + n] += x[:n] * g
        x = x[n:]
        i = 0


def race_tune():
    bpm, bars = 124, 24
    beat = 60 / bpm
    n = int(round(bars * 4 * beat * R))
    ground, melody, weave, top = (np.zeros(n) for _ in range(4))
    base = 146.8
    notes = {}

    def play(o, k, f0, long, bright, at, g):
        key = (k, f0, long, bright)
        if key not in notes:
            notes[key] = bar(tone(k, f0), long, bright)
        lay(o, notes[key], at + 0.004 * rng.standard_normal(), g * (0.9 + 0.2 * rng.random()))

    # The slow song, two notes a bar: a, a, b, a in phrases of four bars, then an answer.
    A = [0, 2, 3, 2, 4, 3, 2, 0]
    B = [5, 4, 3, 4, 2, 3, 1, 2]
    C = [3, 5, 4, 2, 3, 1, 2, 0]
    song = A + B + A + C + B + C
    kick, hat = norm(fade(load('kick-soft', 0, 0.35))), norm(fade(filt(load('hat-closed', 0, 0.10), 3000)))
    conga, bongo = norm(fade(load('conga-open', 0, 0.45))), norm(fade(load('bongo-high', 0, 0.3)))
    shake, clap = norm(fade(load('cabasa-hit', 0, 0.16))), norm(fade(load('clap-group', 0, 0.3), 0.001, 0.15))
    for b in range(bars):
        t0 = b * 4 * beat
        for h in range(2):
            k = song[b * 2 + h]
            for i in (0, 0.75, 1.5):
                lay(ground, bass(tone(k, base / 2), 0.55), t0 + (h * 2 + i) * beat, 0.42 if i == 0 else 0.30)
            for m in (k + 5, k + 7, k + 9):
                lay(ground, pad(tone(m, base / 2), 2.3 * beat), t0 + h * 2 * beat, 0.16)
            # The tune proper runs ahead of the slow note and lands on it.
            nx = song[(b * 2 + h + 1) % len(song)]
            line = [k + 5, None, k + 6, k + 5, None, nx + 6 if nx > k else nx + 4, nx + 5, None] if (b // 4) % 2 == 0 else [k + 5, k + 7, None, k + 6, k + 5, None, nx + 7, nx + 6]
            for i, m in enumerate(line):
                if m is not None:
                    play(melody, m, base, 0.9, 0.55, t0 + (h * 2 + i / 4) * beat, 0.21 if i % 4 else 0.27)
            # A light, fast figure runs over it.
            for i in range(8):
                m = k + 10 + [0, 1, 2, 1, 0, 2, 1, 2][i]
                if b % 8 != 7:
                    play(weave, m, base, 0.32, 0.6, t0 + (h * 2 + i / 4) * beat, 0.07 if i % 3 else 0.11)
        for i in range(4):
            lay(ground, kick, t0 + i * beat, 0.50)
            lay(top, hat, t0 + (i + 0.5) * beat, 0.16)
        for i in (1, 3):
            lay(top, clap, t0 + i * beat, 0.20)
        for i, d in enumerate('...h..L...h.L...' if b % 4 != 3 else '...h..L.h.hhL.Lh'):
            if d != '.':
                lay(top, conga if d == 'L' else bongo, t0 + i / 4 * beat + 0.003 * rng.standard_normal(), 0.24 if d == 'L' else 0.15)
        for i in range(16):
            lay(top, shake, t0 + i / 4 * beat, 0.09 if i % 4 == 2 else 0.05)
    return [ground, melody, weave, top]


def home_tune():
    bpm, bars = 84, 12
    beat = 60 / bpm
    o = np.zeros(int(round(bars * 4 * beat * R)))
    song = [0, 2, 3, 5, 4, 2, 3, 0, 5, 7, 6, 4, 5, 3, 2, 3, 0, 2, 4, 3, 5, 3, 2, 0]
    for b in range(bars):
        t0 = b * 4 * beat
        for h in range(2):
            k, nx = song[b * 2 + h], song[(b * 2 + h + 1) % len(song)]
            lay(o, bass(tone(k, 73.4), 1.6), t0 + h * 2 * beat, 0.34)
            for m in (k + 5, k + 7, k + 9):
                lay(o, pad(tone(m, 73.4), 2.4 * beat), t0 + h * 2 * beat, 0.20)
            for i, m in ((0, k + 5), (1.5, k + 7), (2, k + 6), (3, nx + 6 if nx > k else nx + 4), (3.5, nx + 5)):
                lay(o, bar(tone(m, 146.8), 1.5, 0.4), t0 + (h * 2 + i / 2) * beat, 0.17)
            for i in range(4):
                lay(o, bar(tone(k + 10 + [0, 2, 1, 2][i], 146.8), 0.5, 0.7), t0 + (h * 2 + i / 2 + 0.25) * beat, 0.055)
    return o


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
    # Canvas: a sail filling, flapping, and swinging over.
    flag, rustle = load('cloth-flag'), load('cloth-rustle')
    s['fill'] = mix((norm(fade(load('whoosh-cloth', 0, 0.5), 0.004, 0.2)), 0, 0.5), (norm(fade(filt(load('curtain-draw', 0, 0.35), None, 2500), 0.004, 0.2)), 0.02, 0.35))
    a = np.abs(filt(flag, 60, 4000))
    env = np.convolve(a, np.ones(800) / 800, 'same')
    for k in range(3):
        # The three loudest beats of the flag, each cut to one flap.
        i = int(np.argmax(env))
        cut = flag[max(0, i - 2200):i + 5200]
        s['flap%d' % k] = norm(fade(filt(cut, 80, 5200), 0.01, 0.09), 0.6)
        env[max(0, i - 6000):i + 6000] = 0
    s['tack'] = mix((norm(fade(load('whoosh-rope', 0, 0.45), 0.01, 0.2)), 0, 0.35), (norm(fade(load('cloth-rustle', 0, 0.4), 0.01, 0.15)), 0.10, 0.5), (norm(fade(load('leather-grab', 0, 0.3), 0.004, 0.1)), 0.32, 0.25))
    s['creak0'] = norm(fade(filt(load('bed-creak', 0, 0.7), 120, 3500), 0.01, 0.2), 0.5)
    s['creak1'] = norm(fade(filt(load('floor-creak', 0, 0.7), 120, 3500), 0.01, 0.2), 0.5)
    # Water: single laps and slaps against wood, never a steady wash.
    s['lap0'] = norm(fade(filt(load('splash-plunge', 0, 0.55), 90, 5000), 0.006, 0.25), 0.6)
    s['lap1'] = norm(fade(filt(pitch(load('step-puddle', 0, 0.5), 0.85), 90, 4200), 0.006, 0.2), 0.6)
    s['lap2'] = norm(fade(filt(load('water-plop', 0, 0.4), 70, 4000), 0.004, 0.15), 0.5)
    s['splash'] = norm(fade(load('splash-plunge', 0, 1.1), 0.004, 0.5), 0.75)
    s['bump'] = mix((norm(fade(load('land-wood', 0, 0.4), 0.001, 0.2)), 0, 0.7), (norm(fade(load('splash-plunge', 0, 0.6), 0.004, 0.3)), 0.05, 0.4))
    s['ground'] = mix((norm(fade(load('land-dirt', 0, 0.5), 0.002, 0.2)), 0, 0.6), (norm(fade(pitch(load('door-knock', 0, 0.3), 0.7), 0.001, 0.1)), 0, 0.6))
    # Signs, tuned to the music.
    s['beat'] = norm(fade(load('knock-hollow', 0, 0.3), 0.001, 0.12), 0.75)
    s['go'] = mix((norm(fade(load('tom-floor', 0, 0.8), 0.001, 0.4)), 0, 0.6), (bar(tone(5, 146.8), 1.6, 0.8), 0, 0.22), (bar(tone(10, 146.8), 1.6, 0.8), 0, 0.18), (bar(tone(8, 146.8), 1.6, 0.8), 0, 0.14))
    s['gate'] = norm(mix(*[(bar(tone(k, 146.8), 0.9, 0.9), i * 0.075, 0.3) for i, k in enumerate((5, 7, 8, 10))]), 0.7)
    s['win'] = norm(mix(*[(bar(tone(k, 146.8), 1.6, 0.9), i * 0.11, 0.3) for i, k in enumerate((5, 7, 8, 10, 8, 10, 12, 15))] + [(norm(fade(load('clap-group', 0, 0.6), 0.001, 0.3)), 0.88, 0.35)]), 0.8)
    s['done'] = norm(mix(*[(bar(tone(k, 146.8), 1.4, 0.6), i * 0.16, 0.3) for i, k in enumerate((8, 7, 5))]), 0.6)
    s['foul'] = norm(mix(*[(bar(tone(k, 73.4), 0.7, 0.8), i * 0.13, 0.3) for i, k in enumerate((4, 3))] + [(norm(fade(load('tom-floor', 0, 0.5))), 0, 0.3)]), 0.7)
    s['steal'] = norm(mix((bar(tone(12, 146.8), 0.9, 0.7), 0, 0.3), (bar(tone(13, 146.8), 0.9, 0.7), 0.07, 0.25)), 0.5)
    s['tap'] = norm(mix((norm(fade(load('door-knock', 0, 0.12), 0.001, 0.1)), 0, 0.5), (bar(tone(10, 146.8), 0.4, 0.6), 0, 0.12)), 0.6)
    s['drop'] = norm(fade(load('water-plop', 0, 0.4), 0.002, 0.15), 0.5)
    s['cloth'] = norm(fade(filt(rustle[:int(0.7 * R)], 100, 5000), 0.02, 0.25), 0.5)
    parts = race_tune()
    top = max(np.abs(sum(parts)).max(), 1e-9)
    # A phone's speaker gives little below 200 Hz: the low notes get overtones there and the rest steps forward.
    low = filt(parts[0], 75)
    warm = filt(np.tanh(low / np.abs(low).max() * 3.2), 190, 2600)
    parts[0] = low * 0.62 + warm * np.abs(low).max() * 0.30
    parts[1], parts[2], parts[3] = parts[1] * 1.35, parts[2] * 1.45, parts[3] * 1.6
    top = max(np.abs(sum(parts)).max(), 1e-9)
    for i, p in enumerate(parts):
        s['%%race%d' % i] = p / top * 0.95
    h = home_tune()
    low = filt(h, 75)
    h = low + filt(np.tanh(low / np.abs(low).max() * 3), 190, 2600) * np.abs(low).max() * 0.22
    s['%home0'] = h / np.abs(h).max() * 0.6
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
