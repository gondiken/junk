#!/usr/bin/env python3
"""Synthesises every sound in the game. Usage: make_sounds.py <assets dir> [preview dir]

Effects are 44.1 kHz mono WAV. The three looping layers are 32 kHz IMA ADPCM (.ima), decoded by core/.../Mixer.java.
All loops are built with circular maths, so they join without a click.
"""
import os, sys, wave
import numpy as np

OUT = sys.argv[1]
PREVIEW = sys.argv[2] if len(sys.argv) > 2 else None
SR, LR = 44100, 32000
rng = np.random.default_rng(7)


def t(d, sr=SR):
    return np.arange(int(d * sr)) / sr


def band(x, lo, hi, sr=SR, soft=0.25):
    f = np.fft.rfftfreq(len(x), 1 / sr) + 1e-9
    l = np.log2(f)
    g = 1 / (1 + np.exp(-(l - np.log2(lo)) / soft * 2)) / (1 + np.exp((l - np.log2(hi)) / soft * 2))
    return np.fft.irfft(np.fft.rfft(x) * g, len(x))


def noise(d, lo, hi, sr=SR):
    x = band(rng.standard_normal(int(d * sr)), lo, hi, sr)
    return x / np.abs(x).max()


def fade(x, a=0.002, b=0.02, sr=SR):
    n, m = int(a * sr), int(b * sr)
    x = x.copy()
    x[:n] *= np.linspace(0, 1, n)
    x[-m:] *= np.linspace(1, 0, m)
    return x


def save(name, x, peak):
    x = x / np.abs(x).max() * peak
    d = (np.clip(x, -1, 1) * 32767).astype("<i2")
    with wave.open(os.path.join(OUT, name + ".wav"), "wb") as w:
        w.setnchannels(1); w.setsampwidth(2); w.setframerate(SR); w.writeframes(d.tobytes())


def thump(f0, f1, d, dec):
    q = t(d)
    f = f1 + (f0 - f1) * np.exp(-q * 38)
    return np.sin(2 * np.pi * np.cumsum(f) / SR) * np.exp(-q * dec)


save("kick", fade(thump(210, 82, .16, 26) + .28 * noise(.16, 500, 2600) * np.exp(-t(.16) * 95)), .75)
save("shot", fade(thump(250, 66, .24, 17) + .45 * noise(.24, 350, 3200) * np.exp(-t(.24) * 60)), .92)
save("bounce", fade(thump(170, 95, .12, 34) + .12 * noise(.12, 400, 1800) * np.exp(-t(.12) * 80)), .6)
q = t(.9)
save("post", fade(sum(a * np.sin(2 * np.pi * f * q) * np.exp(-q * d) for f, a, d in ((523, 1, 6), (1318, .5, 9), (2093, .22, 14), (3170, .1, 20))) + .5 * thump(200, 90, .9, 30)), .6)
q = t(.55)
save("net", fade(noise(.55, 1400, 6500) * np.minimum(1, q / .03) * np.exp(-q * 8.5), .004, .1), .5)
save("save", fade(thump(260, 120, .16, 32) + .8 * noise(.16, 600, 3000) * np.exp(-t(.16) * 55)), .75)
q = t(.32)
save("tackle", fade(noise(.32, 250, 1900) * np.minimum(1, q / .015) * np.exp(-q * 13) + .5 * thump(150, 70, .32, 24)), .65)


def whistle(d):
    q = t(d)
    trill = .5 + .5 * np.sin(2 * np.pi * 27 * q)
    x = np.sin(2 * np.pi * (1960 + 45 * trill) * q) + .35 * np.sin(2 * np.pi * (2390 + 40 * trill) * q)
    return fade(x * (.62 + .38 * trill) + .05 * noise(d, 1500, 4000), .018, .07)


gap = np.zeros(int(.09 * SR))
save("whistle", whistle(.34), .42)
save("whistle_end", np.concatenate([whistle(.22), gap, whistle(.22), gap, whistle(.75)]), .42)


def voices(d, n, f0, bend, sr=SR):
    """A small crowd singing one open vowel."""
    q = t(d, sr)
    x = np.zeros(len(q))
    for _ in range(n):
        f = f0 * 2 ** rng.normal(0, .38) * (1 + bend * q / d) * (1 + .012 * np.sin(2 * np.pi * rng.uniform(3, 6) * q + rng.uniform(0, 6)))
        ph = 2 * np.pi * np.cumsum(f) / sr
        s = sum(np.sin(k * ph + rng.uniform(0, 6)) / k ** 1.15 for k in range(1, 9))
        st = rng.uniform(0, .25)
        x += s * np.clip((q - st) / .22, 0, 1) * rng.uniform(.4, 1)
    return band(x, 320, 1500, sr, .5) / n


def claps(d, rate, env, sr=SR):
    x = np.zeros(int(d * sr))
    for _ in range(int(d * rate)):
        at = rng.uniform(0, d - .06)
        n = int(.05 * sr)
        i = int(at * sr)
        x[i:i + n] += band(rng.standard_normal(n), 900, 3200, sr) * np.exp(-np.arange(n) / sr * 130) * rng.uniform(.3, 1) * env(at)
    return x


q = t(3.2)
env = np.minimum(1, q / .22) * np.exp(-np.maximum(0, q - .9) * 1.35)
c = voices(3.2, 46, 235, .05)
save("cheer", fade((c / np.abs(c).max() + .55 * noise(3.2, 380, 2200)) * env + .55 * claps(3.2, 150, lambda s: min(1, s / .5) * np.exp(-max(0, s - 1.2) * .9)), .02, .4), .7)
q = t(1.5)
c = voices(1.5, 34, 215, -.24)
save("aww", fade((c / np.abs(c).max() + .3 * noise(1.5, 300, 1300)) * np.minimum(1, q / .16) * np.exp(-np.maximum(0, q - .35) * 2.6), .02, .2), .55)
save("clap", fade(claps(1.9, 110, lambda s: min(1, s / .15) * np.exp(-s * 1.5)), .01, .3), .5)


def blip(f, d, dec):
    q = t(d)
    return fade((np.sin(2 * np.pi * f * q) + .25 * np.sin(4 * np.pi * f * q)) * np.exp(-q * dec), .003, .02)


save("tap", blip(660, .09, 48), .4)
save("back", blip(495, .1, 42), .4)
save("switch", blip(784, .07, 55), .35)

# ---------------------------------------------------------------- loops


def periodic(sec, lo, hi):
    n = int(sec * LR)
    f = np.fft.rfftfreq(n, 1 / LR) + 1e-9
    l = np.log2(f)
    g = 1 / (1 + np.exp(-(l - np.log2(lo)) * 7)) / (1 + np.exp((l - np.log2(hi)) * 7)) / np.sqrt(f)
    x = np.fft.irfft(g * np.exp(1j * rng.uniform(0, 2 * np.pi, len(f))), n)
    return x / x.std()


def wobble(sec, n, depth):
    q = np.arange(int(sec * LR)) / LR
    x = sum(np.sin(2 * np.pi * k * q / sec + rng.uniform(0, 6)) / np.sqrt(k) for k in range(1, n + 1))
    return 1 + depth * x / np.abs(x).max()


D = 16
crowd = sum(periodic(D, lo, hi) * wobble(D, 26, .55) * a for lo, hi, a in ((160, 420, .8), (330, 700, 1), (550, 1100, .8), (900, 1800, .35), (1500, 3000, .12)))

D = 24
birds = periodic(D, 180, 900) * wobble(D, 7, .7) * .10 + periodic(D, 1200, 3800) * wobble(D, 9, .8) * .02
n = len(birds)
for _ in range(15):
    at, base, reps = rng.uniform(0, D), rng.uniform(2500, 4300), rng.integers(2, 6)
    vol = rng.uniform(.10, .34)
    for r in range(reps):
        d = rng.uniform(.06, .13)
        q = t(d, LR)
        f = base * (1 + rng.uniform(-.1, .16) * np.sin(np.pi * q / d) + rng.uniform(-.05, .05))
        s = np.sin(2 * np.pi * np.cumsum(f) / LR) * np.sin(np.pi * q / d) ** 1.5 * vol
        i = (int((at + r * rng.uniform(.13, .19)) * LR) + np.arange(len(s))) % n
        birds[i] += s

# Music: slow, major, nothing that asks for attention.
BPM, BARS = 70, 16
beat = 60 / BPM
N = int(BARS * 4 * beat * LR)
dry = np.zeros((2, N))
hz = lambda m: 440 * 2 ** ((m - 69) / 12)


def add(at, x, pan, g):
    i = (int(at * LR) + np.arange(len(x))) % N
    np.add.at(dry[0], i, x * g * np.cos((pan + 1) * np.pi / 4))
    np.add.at(dry[1], i, x * g * np.sin((pan + 1) * np.pi / 4))


def keys(m, d, v):
    q = t(d, LR)
    f = hz(m)
    mod = np.sin(2 * np.pi * f * 2 * q) * 1.1 * v * np.exp(-q * 4) + .25 * np.sin(2 * np.pi * f * 7 * q) * np.exp(-q * 18)
    return np.sin(2 * np.pi * f * q + mod) * np.exp(-q * (1.0 + m / 90)) * np.minimum(1, q / .006) * np.clip((d - q) / .25, 0, 1) * v


def pad(m, d):
    q = t(d, LR)
    f = hz(m)
    x = sum(np.sin(2 * np.pi * f * c * k * q + rng.uniform(0, 6)) / k ** 2.1 for c in (.9975, 1, 1.0026) for k in (1, 2, 3))
    return x * np.sin(np.pi * np.clip(q / d, 0, 1)) ** .7


chords = [(50, [66, 69, 73, 76]), (47, [66, 69, 74, 76]), (43, [66, 71, 74, 78]), (45, [64, 69, 71, 76]),
          (52, [67, 71, 74, 78]), (43, [66, 69, 71, 74]), (50, [66, 69, 73, 78]), (45, [62, 67, 71, 76])]
scale = [74, 76, 78, 81, 83, 86, 88]
last = 3
for b in range(BARS):
    root, ch = chords[b % 8]
    s = b * 4 * beat
    add(s, keys(root, 4.2, .75), -.1, .42)
    add(s + 2.5 * beat, keys(root + 7, 2.4, .45), -.1, .28)
    for k, m in enumerate(ch):
        add(s, pad(m - 12 if k == 0 else m, 4 * beat * 1.35), (-.6, .5, -.3, .6)[k], .030)
        add(s + (.5 + .5 * k) * beat + rng.uniform(0, .015), keys(m, 2.6, rng.uniform(.3, .5)), (-.45, .1, .4, -.15)[k], .20)
        if b % 2:
            add(s + (2.5 + .5 * (3 - k)) * beat + rng.uniform(0, .015), keys(m, 2.2, rng.uniform(.2, .36)), (.35, -.2, .15, .5)[k], .16)
    if b % 8 not in (0, 7):
        for h in (1.5, 3.0) if b % 2 else (2.0,):
            last = int(np.clip(last + rng.integers(-2, 3), 0, 6))
            add(s + h * beat, keys(scale[last], 3.2, rng.uniform(.28, .42)), rng.uniform(-.3, .3), .20)
q = t(2.6, LR)
wet = []
for c in range(2):
    ir = np.zeros(N)
    ir[:len(q)] = band(rng.standard_normal(len(q)), 250, 3800, LR, .6) * np.exp(-q * 2.3) * np.minimum(1, q / .02)
    ir /= np.sqrt((ir ** 2).sum())
    wet.append(np.fft.irfft(np.fft.rfft(dry[c]) * np.fft.rfft(ir), N))
music = dry + .42 * np.array(wet)

STEP = [7, 8, 9, 10, 11, 12, 13, 14, 16, 17, 19, 21, 23, 25, 28, 31, 34, 37, 41, 45, 50, 55, 60, 66, 73, 80, 88, 97, 107, 118, 130, 143, 157, 173, 190, 209, 230, 253,
        279, 307, 337, 371, 408, 449, 494, 544, 598, 658, 724, 796, 876, 963, 1060, 1166, 1282, 1411, 1552, 1707, 1878, 2066, 2272, 2499, 2749, 3024, 3327, 3660, 4026,
        4428, 4871, 5358, 5894, 6484, 7132, 7845, 8630, 9493, 10442, 11487, 12635, 13899, 15289, 16818, 18500, 20350, 22385, 24623, 27086, 29794, 32767]
IDX = [-1, -1, -1, -1, 2, 4, 6, 8]


LEAD = 512


def adpcm(x):
    out, p, ix = bytearray(), 0, 0
    acc = 0
    x = x.tolist()
    for i, s in enumerate(x):
        st = STEP[ix]
        d = s - p
        n = 8 if d < 0 else 0
        d = abs(d)
        v = st >> 3
        if d >= st: n |= 4; d -= st; v += st
        if d >= st >> 1: n |= 2; d -= st >> 1; v += st >> 1
        if d >= st >> 2: n |= 1; v += st >> 2
        p = max(-32768, min(32767, p - v if n & 8 else p + v))
        ix = max(0, min(88, ix + IDX[n & 7]))
        if i & 1: out.append(acc | n << 4)
        else: acc = n
    if len(x) & 1: out.append(acc)
    return bytes(out)


def loop(name, chans, rms):
    a = np.array(chans)
    a = a / np.sqrt((a ** 2).mean()) * rms
    a = np.tanh(a)
    n = a.shape[1] // 2 * 2
    pcm = (a[:, :n] * 32000).astype(int)
    with open(os.path.join(OUT, name + ".ima"), "wb") as f:
        f.write(np.array([len(pcm), n], "<i4").tobytes())
        # The end of the loop goes first as a run-up, so the decoder is already in step when the loop begins.
        for c in pcm: f.write(adpcm(np.concatenate([c[-LEAD:], c])))
    if PREVIEW:
        with wave.open(os.path.join(PREVIEW, name + ".wav"), "wb") as w:
            w.setnchannels(len(pcm)); w.setsampwidth(2); w.setframerate(LR); w.writeframes(pcm.T.astype("<i2").tobytes())
    print(name, n / LR, "s")


loop("crowd", [crowd, np.roll(crowd, int(5.3 * LR))], .16)
loop("birds", [birds, np.roll(birds, int(.011 * LR))], .055)
loop("music", music, .15)
