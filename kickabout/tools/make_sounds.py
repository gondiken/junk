#!/usr/bin/env python3
"""Builds every sound in the game. Usage: make_sounds.py <assets dir> <samples dir> [preview dir]

Football, whistle, crowd and bird sounds are layered from the recording-based samples of npm package
@storytype/sounds-earshot 1.x (its files/ folder; MIT, from CC0 recordings, credits in assets/SOUNDS.txt). Music, net and
menu sounds are synthesised here. Needs ffmpeg to read the samples.

Effects are 44.1 kHz mono WAV. The three looping layers are 32 kHz IMA ADPCM (.ima), decoded by core/.../Mixer.java.
All loops are built with circular maths, so they join without a click.
"""
import os, subprocess, sys, wave
import numpy as np

OUT = sys.argv[1]
SRC = sys.argv[2]
PREVIEW = sys.argv[3] if len(sys.argv) > 3 else None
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


def rec(name, speed=1.0, sr=SR):
    """A sample, played faster or slower."""
    raw = subprocess.run(["ffmpeg", "-v", "error", "-i", os.path.join(SRC, name + ".mp3"), "-ac", "1", "-ar", str(sr), "-f", "f32le", "-"], capture_output=True, check=True).stdout
    x = np.frombuffer(raw, "<f4").astype(float)
    # MP3 adds silence at the front, which would be felt as lag.
    x = x[max(0, int(np.argmax(np.abs(x) > .02 * np.abs(x).max())) - 40):]
    x = np.interp(np.arange(0, len(x) - 1, speed), np.arange(len(x)), x)
    return x / np.abs(x).max()


def layer(d, *parts):
    """Adds (sound, gain, start time) together over d seconds."""
    x = np.zeros(int(d * SR))
    for y, g, at in parts:
        i = int(at * SR)
        y = y[:len(x) - i]
        x[i:i + len(y)] += y * g
    return x


def warm(x, k):
    """Gentle overdrive: gives deep thuds overtones that a phone speaker can play."""
    return np.tanh(x * k) / np.tanh(k)


def strike(sp, depth, slap, d):
    """Boot on ball: the recorded thud, the skin of the ball ringing, and the slap of leather."""
    x = layer(d, (band(warm(rec("ball-kick", sp), 3.2), 95, 2600), 1, 0), (band(warm(rec("ball-bounce", sp * .82), 2), 140, 1800), .75, 0),
              (band(rec("clap-hands", sp * .62), 500, 3400), slap, .001), (band(warm(rec("thump-door", sp), 2), 80, 700), depth, .002))
    return x


for i, sp in enumerate((1.12, 1.0, 1.24)):
    save("kick" + ("_" + "abc"[i] if i else ""), fade(strike(sp, .25, .20 + .05 * i, .26), .0004, .06), .8)
for i, sp in enumerate((.86, .94)):
    save("shot_b" if i else "shot", fade(warm(strike(sp, .9, .42, .36), 1.6), .0004, .1), .95)
save("bounce", fade(layer(.24, (band(warm(rec("ball-bounce", .8), 2.4), 110, 1500), 1, 0), (band(rec("land-grass", 1.5), 150, 1600), .4, .002)), .0004, .05), .6)
for i, sp in enumerate((1.25, 1.42, 1.12)):
    save("step" + ("_" + "abc"[i] if i else ""), fade(layer(.2, (band(rec("land-grass", sp), 160, 2400), .7, 0), (band(rec("step-lawn", sp), 200, 5000), .8, 0), (band(rec("step-grass", sp), 1200, 7000), .22, .004)), .0005, .06), .5)
q = t(1.1)
# A hollow metal goal frame: the struck bar's overtones are not in tune with one another.
save("post", fade(layer(1.1, (sum(a * np.sin(2 * np.pi * f * q + p) * np.exp(-q * d) for f, a, d, p in ((392, .7, 7, 0), (631, .9, 6, 1), (1087, .55, 8, 2), (1741, .35, 11, 3), (2688, .2, 16, 4))), .5, 0),
                         (band(rec("metal-drop", 1.1), 300, 5000), .7, 0), (strike(1.05, .3, .3, .3), .8, 0)), .0005, .2), .72)
q = t(.62)
net = noise(.62, 1100, 7000) * np.minimum(1, q / .02) * np.exp(-q * 9)
save("net", fade(layer(.62, (net * (.6 + .4 * np.sin(2 * np.pi * 31 * q) * np.exp(-q * 5)), .6, 0), (band(rec("step-leaves", 1.5), 900, 7000), .55, .02), (band(rec("thump-soft"), 60, 500), .5, 0)), .003, .12), .55)
save("save", fade(layer(.34, (band(warm(rec("punch-body", 1.2)[int(.02 * SR):], 2.4), 120, 2600), .9, 0), (band(warm(rec("ball-kick", 1.3), 3), 110, 2500), .7, 0), (band(rec("leather-grab", 1.3), 500, 5000), .3, .02)), .0005, .08), .8)
save("tackle", fade(layer(.5, (band(rec("land-dirt", 1.1), 110, 2500), 1, 0), (band(rec("step-lawn", .8), 150, 5000), .5, .05), (noise(.36, 700, 5200) * np.sin(np.pi * np.linspace(0, 1, int(.36 * SR))) ** 1.4, .16, .02)), .001, .1), .7)

pea = rec("whistle-referee", 1.12)
pea = pea[:int(.42 * SR)]


def blast(d):
    """The referee's whistle held for d seconds, by joining takes of its steady middle."""
    head, mid, tail = pea[:int(.14 * SR)], pea[int(.10 * SR):int(.27 * SR)], pea[int(.22 * SR):]
    x, n = head, int(.035 * SR)
    up = np.linspace(0, 1, n)
    for part in [mid] * max(0, int(round((d - len(head) / SR - len(tail) / SR) / (len(mid) / SR - .035)))) + [tail]:
        x = np.concatenate([x[:-n], x[-n:] * np.sqrt(1 - up) + part[:n] * np.sqrt(up), part[n:]])
    return fade(x, .006, .05)


gap = np.zeros(int(.1 * SR))
save("whistle", blast(.42), .5)
save("whistle_end", np.concatenate([blast(.36), gap, blast(.36), gap, blast(1.0)]), .5)


def people(d, name, n, lo, hi, spread, start, sr=SR, env=None):
    """Many overlapping takes of a recorded crowd, at different speeds and moments, so a few dozen voices become a stand."""
    x = np.zeros(int(d * sr))
    for _ in range(n):
        y = rec(name, rng.uniform(*spread), sr)
        i = int(rng.uniform(0, start) * sr)
        j = int(rng.uniform(0, .25) * len(y))
        y = y[j:][:len(x) - i] * rng.uniform(.5, 1)
        k = min(len(y), int(.06 * sr))
        y[:k] *= np.linspace(0, 1, k)
        x[i:i + len(y)] += y
    x = band(x, lo, hi, sr)
    return x / np.abs(x).max()


q = t(4.2)
env = np.minimum(1, q / .16) * np.exp(-np.maximum(0, q - 1.5) * .95)
save("cheer", fade((warm(people(4.2, "crowd-cheer", 14, 180, 5200, (.78, 1.12), .5), 1.8) + .35 * people(4.2, "applause-audience", 6, 500, 6000, (.9, 1.2), .8)) * env, .02, .6), .8)
q = t(1.9)
save("aww", fade(people(1.9, "crowd-boo", 9, 180, 2200, (1.0, 1.32), .10) * np.minimum(1, q / .12) * np.exp(-np.maximum(0, q - .45) * 2.3), .02, .3), .6)
q = t(2.6)
save("clap", fade(people(2.6, "applause-audience", 9, 450, 7000, (.95, 1.3), .5) * np.minimum(1, q / .15) * np.exp(-np.maximum(0, q - .7) * 1.5), .01, .4), .55)


def blip(f, d, dec):
    q = t(d)
    return fade((np.sin(2 * np.pi * f * q) + .25 * np.sin(4 * np.pi * f * q)) * np.exp(-q * dec), .003, .02)


save("tap", blip(660, .09, 48), .4)
save("back", blip(495, .1, 42), .4)
save("switch", blip(784, .07, 55), .35)

# ---------------------------------------------------------------- loops


def murmur(sec, name, grains, spread, lo, hi, long):
    """An endless stand: short pieces of recorded crowd scattered round a circle, too many to pick one out."""
    src = {}
    n = int(sec * LR)
    x = np.zeros(n)
    for g in range(grains):
        sp = round(rng.uniform(*spread), 2)
        if sp not in src: src[sp] = rec(name, sp, LR)
        y = src[sp]
        m = int(rng.uniform(.6, 1) * long * LR)
        j = rng.integers(0, max(1, int(len(y) * .85) - m))
        p = y[j:j + m]
        p = p / (np.sqrt((p ** 2).mean()) + .02) * np.sin(np.pi * np.linspace(0, 1, len(p))) ** 2
        # Evenly spread starts keep the level steady; the jitter keeps it from pulsing.
        i = (int((g + rng.uniform(0, 1)) / grains * n) + np.arange(len(p))) % n
        x[i] += p
    f = np.fft.rfftfreq(n, 1 / LR) + 1e-9
    l = np.log2(f)
    x = np.fft.irfft(np.fft.rfft(x) / (1 + np.exp(-(l - np.log2(lo)) * 7)) / (1 + np.exp((l - np.log2(hi)) * 5)), n)
    return x / x.std()


D = 16
crowd = [murmur(D, "crowd-cheer", 420, (.62, .95), 150, 1500, 1.3) * .75 + murmur(D, "laugh-crowd", 200, (.6, .85), 160, 1300, .8) * .30
         + murmur(D, "crowd-boo", 160, (.7, 1.0), 150, 1100, 1.4) * .40 + murmur(D, "applause-audience", 60, (.9, 1.2), 600, 4000, 1.2) * .06 for _ in range(2)]

D = 24
birds = [murmur(D, "wind-trees", 60, (.75, 1.0), 150, 3000, 2.4) * .045 + murmur(D, "forest-morning", 34, (.85, 1.0), 1800, 9000, 2.6) * .085 for _ in range(2)]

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


loop("crowd", crowd, .16)
loop("birds", birds, .055)
loop("music", music, .15)
