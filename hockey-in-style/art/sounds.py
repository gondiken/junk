"""Cuts and tunes the recordings, makes the notes of the band (music.py) and packs everything into one file.
usage: sounds.py <folder with earshot's mp3 files> <assets folder> [folder for wav copies]"""
import math
import subprocess
import sys
import wave
import numpy as np
from scipy.signal import butter, sosfiltfilt
import music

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


# ---- The band ---------------------------------------------------------------------------------------------------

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


def note(name, long):
    x = load(name, 0, long * 2.5)
    f = tune_of(x)
    print('%s sounds at %.1f Hz' % (name, f))
    return x, f


def hit(name, long, lo=None, hi=None, rate=1, end=0.1, p=0.8):
    return norm(fade(filt(pitch(load(name, 0, long), rate), lo, hi), 0.001, end), p)


def kit():
    """Drums, all struck by someone."""
    s = {}
    s['kick'] = norm(mix((hit('kick-punch', 0.32), 0, 0.9), (hit('knock-wood', 0.1, 700, 5000, 1.2), 0, 0.16)))
    s['snare'] = norm(mix((hit('snare-fat', 0.35, 120), 0, 0.8), (hit('snare-tight', 0.25, 200), 0, 0.5)))
    s['hat'], s['open'] = hit('hat-closed', 0.09, 4000, p=0.6), hit('hat-open', 0.32, 4000, p=0.6)
    s['crash'] = hit('crash-bright', 1.7, 500, end=0.9, p=0.7)
    s['tamb'] = hit('tambourine-hit', 0.22, 2500, p=0.6)
    s['tomh'], s['tomm'], s['toml'] = hit('tom-high', 0.4, 60), hit('tom-mid', 0.45, 60), hit('tom-floor', 0.55, 45)
    # A stand full of hands: the same clap from several rows.
    c, g = hit('clap-hands', 0.25, 300), hit('clap-group', 0.3, 300)
    s['clap'] = norm(mix((c, 0, 0.6), (norm(pitch(c, 1.12)), 0.009, 0.45), (norm(pitch(c, 0.9)), 0.017, 0.4), (g, 0.004, 0.6)))
    return {'~' + k: v for k, v in s.items()}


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
    s.update(kit())
    s.update(music.notes(note))
    head, body, at = [], [], 0
    for n, x in s.items():
        k, b = squeeze(x)
        head.append('%s %d %d' % (n, k, at))
        body.append(b)
        at += len(b)
        if len(sys.argv) > 3:
            with wave.open('%s/%s.wav' % (sys.argv[3], n.strip('~')), 'wb') as w:
                w.setparams((1, 2, R, 0, 'NONE', ''))
                w.writeframes((np.clip(x, -1, 1) * 32767).astype('<i2').tobytes())
        print('%-8s %.2f s  peak %.2f  centre %5.0f Hz' % (n, len(x) / R, np.abs(x).max(), (lambda f: (f * np.arange(len(f))).sum() / f.sum() * R / 2 / len(f))(np.abs(np.fft.rfft(x)) ** 2)))
    t = '\n'.join(head).encode()
    with open(sys.argv[2] + '/sounds.bin', 'wb') as f:
        f.write(len(t).to_bytes(4, 'little') + t + b''.join(body))


main()
