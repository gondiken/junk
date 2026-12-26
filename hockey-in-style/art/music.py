"""Makes the notes of the rink band; the songs themselves are written in core/src/bone/audio/Song.java and played by Sound.java."""
import numpy as np
from scipy.signal import butter, sosfilt

R = 32000


def hz(midi):
    return 440 * 2 ** ((midi - 69) / 12)


def band(x, lo, hi, order=2):
    if lo:
        x = sosfilt(butter(order, lo, 'high', fs=R, output='sos'), x)
    if hi:
        x = sosfilt(butter(order, min(hi, R * 0.48), 'low', fs=R, output='sos'), x)
    return x


def end(x, a=0.002, b=0.05):
    x = x.copy()
    n, m = max(1, int(a * R)), int(b * R)
    x[:n] *= np.linspace(0, 1, n)
    x[-m:] *= np.linspace(1, 0, m)
    return x


def loud(x, r=0.16):
    """All notes of an instrument equally strong to the ear, not to the eye."""
    h = band(x, 250, 6000, 1)[:int(0.35 * R)]
    x = x * r / np.sqrt((h * h).mean())
    return x * min(1, 0.97 / np.abs(x).max())


def swept(f, amps):
    """A sum of overtones: f in hertz for every sample, amps(k, hertz) how loud each is, for every sample."""
    turn = 2 * np.pi * np.cumsum(f) / R
    o, k = np.zeros(len(f)), 1
    while k * f.max() < 13500 and k < 60:
        o += amps(k, k * f.mean()) * np.sin(k * turn + k * k * 0.7)
        k += 1
    return o


def organ(m, long=2.4):
    """Drawbars, a click of the key and a horn that turns."""
    f, t = hz(m), np.arange(int(long * R)) / R
    o = np.zeros(len(t))
    for mul, g in ((0.5, 0.55), (1, 1.0), (1.4983, 0.50), (2, 0.75), (2.9966, 0.35), (4, 0.42), (5.0397, 0.12), (5.9932, 0.16), (8, 0.20)):
        if f * mul > 12000:
            continue
        turn = 6.4
        o += g * np.sin(2 * np.pi * f * mul * t + 0.35 * mul ** 0.5 * np.sin(2 * np.pi * turn * t)) * (1 + 0.16 * np.sin(2 * np.pi * turn * t + 1.2 + mul * 0.2))
    o = np.tanh(o * 0.55)
    click = band(np.random.default_rng(m).normal(size=len(t)), 1500, 6000) * np.exp(-t / 0.004)
    return end(o + click * 0.25, 0.003)


def brass(m, long=1.8):
    """Three horns that don't quite agree."""
    t, o = np.arange(int(long * R)) / R, 0
    for i, (cents, late) in enumerate(((-7, 0.0), (0, 0.006), (8, 0.012))):
        s = np.maximum(t - late, 0)
        f = hz(m) * 2 ** (cents / 1200) * (1 - 0.03 * np.exp(-s / 0.022)) * (1 + 0.004 * np.minimum(1, s / 0.5) * np.sin(2 * np.pi * (5.2 + 0.3 * i) * s))
        # The brighter overtones come a little later and go a little sooner.
        bright = 700 + 3600 * (1 - np.exp(-s / 0.030)) * (0.55 + 0.45 * np.exp(-s / 0.28))
        o = o + swept(f, lambda k, h: k ** -0.55 / (1 + (h / bright) ** 3)) * (1 - np.exp(-s / 0.012))
    return end(band(np.tanh(o * 0.35), 160, 9000), 0.002)


def string(f, long, bright, damp, seed, pick=0.13):
    """A plucked steel string."""
    n = int(long * R)
    p = R / f
    size = int(p - 0.5)
    frac = p - 0.5 - size
    e = np.random.default_rng(seed).uniform(-1, 1, size)
    e = band(np.tile(e, 3), None, bright, 1)[size:2 * size]
    e -= np.roll(e, int(size * pick))
    e -= e.mean()
    o = np.zeros(n + size + 2)
    o[:size] = e
    ap, x1 = 0.0, 0.0
    c = (1 - frac) / (1 + frac)
    for i in range(size, n):
        v = damp * 0.5 * (o[i - size] + o[i - size - 1] if i > size else o[0])
        ap = c * v + x1 - c * ap
        x1 = v
        o[i] = ap
    return o[:n]


def cab(x):
    """The wooden box of a guitar amplifier."""
    x = band(x, 110, 4300)
    return x + 0.6 * band(x, 1400, 3000, 1)


def fuzz(m, long=1.8):
    """A lead guitar: a string driven hard, singing after a moment."""
    f = hz(m)
    t = np.arange(int(long * R)) / R
    bend = f * (1 - 0.025 * np.exp(-t / 0.03)) * (1 + 0.007 * np.clip((t - 0.22) / 0.3, 0, 1) * np.sin(2 * np.pi * 5.6 * t))
    x = swept(bend, lambda k, h: abs(np.sin(np.pi * k * 0.17)) / k * np.exp(-t * (0.25 + 0.16 * k)))
    x = x * 0.3 + band(x, 700, None, 1)
    x = np.tanh(x * 9 + 0.3) - np.tanh(0.3)
    return end(cab(x) + 0.5 * band(x, 1800, 4500, 1), 0.002, 0.15)


def twang(m, long=1.6):
    x = band(string(hz(m), long, 7000, 1 - 0.5 / hz(m), m, 0.09), 150, 6500)
    t = np.arange(len(x)) / R
    x = np.tanh(x * 1.6 / np.abs(x).max())
    # A tank of springs behind it.
    w = np.zeros(len(x) + R)
    for i, (d, g) in enumerate(((0.031, 0.30), (0.043, -0.26), (0.067, 0.20), (0.089, -0.16), (0.121, 0.12), (0.157, -0.09))):
        k = int(d * R)
        w[k:k + len(x)] += band(x, 500, 3500) * g
    return end((x + w[:len(x)]) * (0.86 + 0.14 * np.cos(2 * np.pi * 7 * t)), 0.001, 0.2)


def power(m, long=1.7, choked=False):
    """Two strings and the octave through one amplifier, played by two people."""
    o = 0
    for take in range(2):
        d = 0.9 if choked else 0.998
        x = sum(string(hz(m + a) * (1 + 0.0015 * (take * 2 - 1)), long, 1800 if choked else 5000, d, m * 7 + a + take * 100) * g for a, g in ((0, 1.0), (7, 0.9), (12, 0.7)))
        x = x / np.abs(x).max()
        o = o + cab(np.tanh(x * (5 if choked else 9)))
    t = np.arange(len(o)) / R
    return end(o * (np.exp(-t / 0.05) if choked else np.exp(-t / 1.6)), 0.001, 0.06 if choked else 0.25)


def bass(m, long=1.2):
    t = np.arange(int(long * R)) / R
    f = np.full(len(t), hz(m)) * (1 + 0.01 * np.exp(-t / 0.01))
    x = swept(f, lambda k, h: abs(np.sin(np.pi * k * 0.21)) / k ** 0.9 * np.exp(-t * (0.8 + 0.55 * k)))
    click = band(np.random.default_rng(m).normal(size=len(t)), 900, 4000) * np.exp(-t / 0.005)
    x = np.tanh(x * 1.5) + 0.12 * click
    # Phones give little below 200 Hz: the overtones carry the line there.
    return end(band(x, 35, 5000) + 0.5 * band(np.tanh(x * 3), 250, 2500, 1), 0.001, 0.08)


def notes(sample):
    """All notes by name; sample(name, seconds) gives a recorded one, played as a C, with its pitch in hertz."""
    s = {}

    def every(name, make, low, high, step, r):
        for m in range(low, high + 1, step):
            s['~%s.%d' % (name, m)] = loud(make(m), r)

    every('organ', organ, 48, 88, 4, 0.13)
    every('brass', brass, 48, 88, 4, 0.13)
    every('fuzz', fuzz, 50, 86, 4, 0.13)
    every('twang', twang, 48, 88, 4, 0.13)
    every('pow', power, 36, 54, 3, 0.15)
    every('chug', lambda m: power(m, 0.22, True), 36, 54, 3, 0.15)
    every('bass', bass, 28, 52, 4, 0.15)

    def struck(name, long, detune):
        x, f = sample(name, long)

        def make(m):
            o = 0
            for c in detune:
                k = hz(m) * 2 ** (c / 1200) / f
                n = min(int(long * R), int((len(x) - 2) / k))
                y = np.zeros(int(long * R))
                y[:n] = np.interp(np.arange(n) * k, np.arange(len(x)), x)
                o = o + y
            return end(o, 0.0005, 0.2)
        return make
    # An upright in a warm-up room, a hair out of tune.
    every('piano', struck('note-grand_piano', 1.5, (-6, 6)), 48, 88, 4, 0.13)
    every('bell', struck('note-glockenspiel', 1.2, (0,)), 72, 96, 6, 0.10)
    return s
