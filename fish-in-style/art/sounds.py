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
        if abs(self.f / hz(72) - 1) < 0.03:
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


# Four bars of wide, open chords; the last round leans away and comes back.
CHORDS = [(38, (54, 57, 61, 64)), (35, (54, 57, 61, 66)), (43, (54, 59, 62, 66)), (45, (55, 59, 62, 64))]
TURN = [(40, (55, 59, 62, 66)), (42, (57, 61, 64, 69)), (43, (59, 62, 66, 69)), (45, (55, 59, 64, 67))]
SONG = [CHORDS, CHORDS, TURN, CHORDS, TURN, CHORDS]
# The tune, in eighths: (place, note), for each of the four bars.
TUNE = [[(0, 78), (3, 81), (4, 78), (6, 76)], [(0, 73), (3, 76), (6, 78), (7, 76)], [(0, 74), (2, 76), (3, 78), (6, 81)], [(0, 76), (3, 74), (5, 71)]]
TUNE2 = [[(0, 79), (3, 78), (5, 74)], [(0, 76), (2, 78), (3, 81), (6, 85)], [(0, 83), (3, 81), (4, 78), (6, 74)], [(1, 76), (3, 74), (4, 76), (7, 69)]]


def play_tune():
    bpm = 104
    beat = 60 / bpm
    bars = len(SONG) * 4
    ground, melody, weave, top = (np.zeros(int(round(bars * 4 * beat * R))) for _ in range(4))
    kal, mute, mar = Voice('note-harp', 1.3), Voice('note-pizzicato', 0.45), Voice('note-marimba', 0.8)
    kick, hat, open_ = norm(fade(load('kick-soft', 0, 0.35))), norm(fade(filt(load('hat-closed', 0, 0.09), 4000))), norm(fade(filt(load('shaker-tick', 0, 0.14), 2500)))
    snap, rim = norm(fade(load('clap-group', 0, 0.25), 0.001, 0.15)), norm(fade(load('rim-click', 0, 0.12)))
    for r, chords in enumerate(SONG):
        for c, (low, notes) in enumerate(chords):
            t0 = (r * 4 + c) * 4 * beat
            for m in notes:
                lay(ground, pad(hz(m), 4.3 * beat), t0, 0.17)
            for i, g, l in ((0, 0.44, 0.9), (1.5, 0.26, 0.5), (2.5, 0.34, 0.8)):
                lay(ground, bass(hz(low + (12 if i == 1.5 else 0)), l), t0 + i * beat, g)
            for i in (0, 2.5):
                lay(ground, kick, t0 + i * beat, 0.42)
            for i, m in (TUNE2 if chords is TURN else TUNE)[c]:
                if r % 2 == 1 and i > 5:
                    continue
                late = 0.02 if i % 2 else 0
                lay(melody, kal.at(hz(m)), t0 + i / 2 * beat + late, 0.34)
                lay(melody, kal.at(hz(m - 12)), t0 + i / 2 * beat + late, 0.12)
                # An echo, a little later and softer.
                lay(melody, kal.at(hz(m)), t0 + (i / 2 + 0.75) * beat, 0.09)
            for i in range(16):
                m = sorted(notes)[[0, 2, 1, 3, 2, 1, 3, 2][i % 8]] + (12 if i % 3 == 0 else 0)
                lay(weave, mute.at(hz(m)), t0 + i / 4 * beat, 0.15 if i % 4 else 0.22)
                if i in (3, 6, 11, 14):
                    lay(weave, mar.at(hz(low + 24)), t0 + i / 4 * beat, 0.24)
            for i in range(4):
                lay(weave, kick, t0 + i * beat, 0.36)
            for i in range(8):
                lay(top, hat, t0 + (i / 2 + (0.02 if i % 2 else 0)) * beat, 0.16 if i % 2 else 0.08)
            for i in range(16):
                lay(top, open_, t0 + i / 4 * beat, 0.10 if i % 4 == 2 else 0.05)
            for i in (1, 3):
                lay(top, snap, t0 + i * beat, 0.20)
            lay(top, rim, t0 + 3.75 * beat, 0.14)
    return [ground, melody, weave, top]


def calm_tune():
    bpm = 78
    beat = 60 / bpm
    rounds = [CHORDS, TURN, CHORDS]
    o = np.zeros(int(round(len(rounds) * 16 * beat * R)))
    kal, soft = Voice('note-harp', 2.0), Voice('note-felt_piano', 1.4)
    for r, chords in enumerate(rounds):
        for c, (low, notes) in enumerate(chords):
            t0 = (r * 4 + c) * 4 * beat
            for m in notes:
                lay(o, pad(hz(m), 4.4 * beat), t0, 0.20)
            lay(o, bass(hz(low), 2.0), t0, 0.36)
            lay(o, bass(hz(low + 7), 1.0), t0 + 2.5 * beat, 0.18)
            for i, m in (TUNE if chords is CHORDS else TUNE2)[c]:
                lay(o, kal.at(hz(m)), t0 + i / 2 * beat, 0.26)
                lay(o, kal.at(hz(m)), t0 + (i / 2 + 1) * beat, 0.06)
            for i in range(8):
                lay(o, soft.at(hz(notes[[0, 1, 2, 3, 2, 1, 2, 1][i]])), t0 + (i / 2 + 0.03) * beat, 0.10)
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

    def cut(name, src, long, lo=60, hi=9000, a=0.003, b=0.12, p=0.8, rate=1, start=0):
        s[name] = norm(fade(filt(pitch(load(src, start, long), rate), lo, hi), a, b), p)

    # The rod and the line.
    cut('cast', 'whip-swish', 0.7, 150, 8000, 0.004, 0.25)
    cut('plop', 'water-plop', 0.5, 80, 8000, 0.002, 0.2)
    cut('swish', 'splash-plunge', 0.5, 60, 1500, 0.03, 0.3, 0.7, 0.8)
    s['leap'] = norm(mix((norm(fade(filt(pitch(load('step-puddle', 0, 0.9), 1.1), 90, 9000), 0.003, 0.3)), 0, 0.7), (norm(fade(filt(pitch(load('splash-plunge', 0, 0.9), 1.25), 150, 9000), 0.003, 0.4)), 0.02, 0.6)))
    s['splash'] = norm(mix((norm(fade(filt(load('splash-plunge', 0, 1.4), 60, 9000), 0.003, 0.5)), 0, 0.9), (norm(fade(filt(pitch(load('step-puddle', 0, 0.8), 0.8), 60, 7000), 0.003, 0.4)), 0.05, 0.5)))
    ratchet = load('ratchet-wrench')
    a = np.abs(ratchet)
    i = int(np.argmax(a))
    s['click'] = norm(fade(filt(ratchet[max(0, i - 60):i + int(0.035 * R)], 500, 9000), 0.001, 0.02), 0.6)
    s['wind'] = norm(fade(filt(pitch(ratchet[max(0, i - 60):i + int(0.035 * R)], 1.3), 700, 9000), 0.001, 0.02), 0.5)
    s['creak0'] = norm(fade(filt(load('bed-creak', 0, 0.6), 150, 4500), 0.01, 0.2), 0.5)
    s['creak1'] = norm(fade(filt(load('swing-creak', 0, 0.6), 150, 4500), 0.01, 0.2), 0.5)
    twist = Voice('note-pizzicato', 0.35)
    s['strain'] = norm(mix((twist.at(hz(74)), 0, 0.5), (twist.at(hz(75)), 0.01, 0.4)), 0.5)
    crack = norm(fade(load('whip-crack', 0, 0.5), 0.001, 0.25))
    s['snap'] = norm(mix((crack, 0, 0.8), (norm(fade(load('twigs-snap', 0, 0.2), 0.001, 0.1)), 0, 0.4), (twist.at(hz(50)), 0.02, 0.4)), 0.85)
    s['snip'] = norm(mix((norm(fade(load('scissors-cut', 0, 0.3), 0.001, 0.1)), 0, 0.7), (twist.at(hz(52)), 0.05, 0.4)), 0.8)
    cut('slip', 'step-puddle', 0.5, 80, 3000, 0.004, 0.3, 0.6, 0.85)
    # The fish.
    s['bite'] = norm(mix((norm(fade(load('water-plop', 0, 0.3), 0.001, 0.12)), 0, 0.6), (norm(fade(pitch(load('water-plop', 0, 0.35), 0.7), 0.002, 0.15)), 0.06, 0.6)), 0.85)
    s['hook'] = norm(mix((norm(fade(load('knife-swish', 0, 0.3), 0.002, 0.12)), 0, 0.6), (norm(fade(filt(ratchet[:int(0.35 * R)], 250, 5200), 0.002, 0.1)), 0.04, 0.4)), 0.8)
    cut('land', 'splash-plunge', 0.8, 80, 9000, 0.003, 0.4, 0.8, 1.15)
    s['land'] = norm(mix((s['land'], 0, 0.6), (norm(fade(filt(load('land-wood', 0, 0.4), 60, 3000), 0.001, 0.2)), 0.35, 0.6)), 0.8)
    for k, (n, r) in enumerate((('water-plop', 0.7), ('step-puddle', 0.8), ('splash-plunge', 0.9))):
        cut('lap%d' % k, n, 0.5, 80, 3200, 0.01, 0.25, 0.5, r)
    # Pages.
    cut('tap', 'water-plop', 0.3, 200, 9000, 0.001, 0.1, 0.6, 1.7)
    cut('lure', 'glass-tap', 0.2, 400, 9000, 0.001, 0.1, 0.4)
    cut('print', 'page-turn', 0.8, 150, 9000, 0.005, 0.25, 0.6)
    cut('dive', 'straw-bubbles', 1.0, 80, 6000, 0.01, 0.4, 0.6)
    kal = Voice('note-harp', 1.8)
    # Signs, in the key of the music.
    ring = lambda notes, gap, g=0.35: norm(mix(*[(kal.at(hz(m)), i * gap, g) for i, m in enumerate(notes)]), 0.75)
    s['start'] = ring((62, 69, 74), 0.09)
    s['notice'] = ring((81,), 0.1)
    s['tired'] = ring((74, 78, 81), 0.08)
    s['win'] = ring((62, 66, 69, 74, 78, 81, 86), 0.10)
    s['prize'] = ring((74, 81, 78, 86), 0.13)
    s['lose'] = ring((69, 65, 62), 0.20)
    s['draw'] = ring((69, 74, 69, 74), 0.17)
    parts = play_tune()
    # A phone's speaker gives little below 200 Hz: the low notes get overtones there.
    low = filt(parts[0], 45)
    warm = filt(np.tanh(low / np.abs(low).max() * 3.0), 180, 2600)
    parts[0] = low * 0.75 + warm * np.abs(low).max() * 0.22
    top = max(np.abs(sum(parts)).max(), 1e-9)
    for i, p in enumerate(parts):
        s['%%play%d' % i] = p / top * 0.95
    h = calm_tune()
    low = filt(h, 45)
    h = low + filt(np.tanh(low / np.abs(low).max() * 3), 180, 2600) * np.abs(low).max() * 0.15
    s['%calm0'] = h / np.abs(h).max() * 0.65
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
