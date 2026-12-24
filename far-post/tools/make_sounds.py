#!/usr/bin/env python3
"""Makes every sound in the game. Usage: make_sounds.py <assets dir> <earshot files dir> [preview dir]

Struck, blown and shouted things start from Leon Lin's earshot sounds (MIT, npm @storytype/sounds-earshot, unpacked "files" folder),
many of them made from public domain recordings; see assets/SOUND-CREDITS.txt. They are layered, tuned and given weight here.
Music and chimes are synthesised; the people, birds and sea behind the game are recordings, never filtered noise.

Effects are 44.1 kHz mono WAV. The four looping layers are 32 kHz IMA ADPCM (.ima), decoded by core/.../Mixer.java.
All loops are built with circular maths, so they join without a click.
"""
import os, subprocess, sys, wave
import numpy as np

OUT = sys.argv[1]
EAR, PREVIEW = sys.argv[2], sys.argv[3] if len(sys.argv) > 3 else None
SR, LR = 44100, 32000
rng = np.random.default_rng(23)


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


USED = set()


def ear(name, speed=1., start=0., d=None, sr=SR):
    """One of the earshot sounds as numbers, faster and higher or slower and lower, trimmed to where it begins."""
    USED.add(name)
    raw = subprocess.run(["ffmpeg", "-v", "error", "-i", os.path.join(EAR, name + ".mp3"), "-ac", "1", "-ar", str(sr), "-f", "f32le", "-"], capture_output=True, check=True).stdout
    x = np.frombuffer(raw, "<f4").astype(float)
    if start is None: start = max(0, np.argmax(np.abs(x) > np.abs(x).max() * .12) / sr - .003)
    x = x[int(start * sr):]
    x = np.interp(np.arange(0, len(x) - 1, speed), np.arange(len(x)), x)
    if d: x = x[:int(d * sr)]
    return x / np.abs(x).max()


def stack(d, *layers):
    """Adds (sound, level, starts at)."""
    out = np.zeros(int(d * SR))
    for x, g, at in layers:
        i = int(at * SR); n = min(len(x), len(out) - i); out[i:i + n] += x[:n] * g
    return out


def lift(x, lo, hi, db):
    """Turns a range of pitches up or down."""
    return x + band(x, lo, hi) * (10 ** (db / 20) - 1)


def die(x, dec, sr=SR): return x * np.exp(-np.arange(len(x)) / sr * dec)


# A struck ball: a real one, the slap of the boot on its skin, and the hollow note of the air inside. Phones say little below
# 200 Hz, so the weight is carried by that hollow note and the slap rather than by the thump alone.
hollow = lambda f, d, dec: die(band(rng.standard_normal(int(d * SR)), f * .8, f * 1.25, soft=.12), dec)
unit = lambda x: x / np.abs(x).max()
for n, (sp, f, sl) in enumerate(((1, 215, .62), (1.07, 232, .56), (.95, 204, .60))):
    ball, slap = ear("ball-kick", sp, None), band(ear("clap-hands", sl, None), 350, 3400)
    k = "" if n == 0 else str(n + 1)
    save("kick" + k, fade(stack(.26, (lift(ball, 300, 2600, 7), .8, 0), (unit(die(slap, 34)), .34, .001), (unit(hollow(f, .2, 30)), .42, .002)), .001, .06), .74)
    save("shot" + k, fade(np.tanh(1.5 * stack(.38, (lift(ear("ball-kick", sp * .86, None), 250, 3000, 9), .9, 0), (unit(die(band(ear("clap-hands", sl * .80, None), 300, 4200), 24)), .62, 0), (unit(hollow(f * .84, .3, 20)), .55, .002),
                                                 (unit(die(ear("impact-punch", 1.25, None, .3), 14)), .40, .002))), .001, .1), .95)
    grass = die(band(ear("step-grass", 1.1 + .1 * n, None), 900, 6500), 22)
    save("bounce" + k, fade(stack(.24, (lift(ear("ball-bounce", .92 + .06 * n, None), 380, 2400, 6), .8, 0), (unit(hollow(f * .92, .14, 38)), .30, .001), (grass, .16, .004)), .001, .05), .62)
    save("net" + k, fade(stack(.75, (band(ear("swipe-cloth", 1.15 + .12 * n, None), 250, 5000), .55, 0), (band(ear("cloth-rustle", 1.0 + .1 * n, None), 900, 9000), .60, .02), (die(noise(.7, 1600, 7000), 9), .22, .01), (unit(hollow(170, .16, 32)), .25, 0)), .004, .2), .60)
for n, sp in enumerate((.92, .86)):
    q = t(1.25)
    tube = sum(a * np.sin(2 * np.pi * f * sp * q + p) * np.exp(-q * d) for f, a, d, p in ((412, .5, 7.5, 0), (661, .8, 6, 1), (1247, .42, 8, 2), (2086, .26, 11, 0), (3105, .13, 16, 1), (4390, .06, 24, 2)))
    save("post" + ("" if n == 0 else "2"), fade(stack(1.25, (ear("hit-metal", sp, None), .75, 0), (tube, .42, 0), (unit(die(band(ear("clap-hands", .7, None), 600, 4000), 60)), .25, 0)), .0005, .3), .72)
leather = ear("leather-grab", 1.1, .10)
save("gloves", fade(stack(.36, (lift(ear("punch-body", 1.12, None), 350, 2600, 8), .75, 0), (unit(die(band(ear("clap-hands", .52, None), 260, 2600), 26)), .62, 0), (band(leather, 700, 6000), .30, .03), (unit(hollow(190, .16, 30)), .35, .001)), .001, .1), .85)
save("body", fade(stack(.34, (lift(ear("land-grass", .95, None), 400, 2400, 8), .7, 0), (lift(ear("punch-body", .9, None), 300, 1800, 5), .6, .004), (unit(die(band(ear("swipe-cloth", 1.4, None), 300, 3000), 12)), .18, .02)), .001, .1), .75)
q = t(1.5)
save("ring", fade(sum(a * np.sin(2 * np.pi * f * q) * np.exp(-q * d) for f, a, d in ((784, 1, 3.6), (1176, .55, 4.4), (1568, .32, 6), (2352, .12, 9))) * np.minimum(1, q / .004), .003, .1), .45)
save("wood", fade(stack(.3, (lift(ear("hit-wood", 1.05, None), 400, 2500, 5), .8, 0), (ear("knock-wood", .8, None), .45, .001)), .001, .08), .75)
save("boards", fade(stack(.5, (lift(ear("hit-wood", .66, None), 250, 1600, 6), .8, 0), (die(ear("heavy_drop-floor", .8, None, .5), 9), .28, .003), (unit(hollow(150, .3, 16)), .4, 0)), .001, .15), .75)
w = ear("whistle-referee", 1, None)
save("whistle", fade(band(w, 1200, 11000), .004, .05), .50)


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


def swell(d, up, hold, dec):
    q = t(d); return np.minimum(1, (q / up)) ** 1.3 * np.exp(-np.maximum(0, q - hold) * dec)


def roll(x, d, at):
    """d seconds of a longer recording from at, wrapping round with a soft join."""
    n, f = int(d * SR), int(.12 * SR); m = len(x) - f
    y = x[:m].copy(); y[:f] = y[:f] * np.linspace(0, 1, f) + x[m:m + f] * np.linspace(1, 0, f)
    return y[(int(at * SR) + np.arange(n)) % m]


# The roar is there at once, then settles into applause.
for n, (a, b, c) in enumerate(((1.0, .94, 1.05), (.97, 1.06, .90))):
    d = 4.2; v = voices(d, 40, 235, .05)
    many = sum(roll(ear("crowd-cheer", s), d, at) * g for s, at, g in ((a, 2.55, .9), (b, .8, .7), (c, 3.3, .6)))
    hands = sum(roll(ear("applause-audience", s), d, at) for s, at in ((1, .4), (1.09, 1.7), (.93, 2.6)))
    save("cheer" + ("" if n == 0 else "2"), fade(np.tanh(1.2 * (unit(many) * swell(d, .16, .9, .95) + .35 * unit(v) * swell(d, .2, .8, 1.3) + .42 * unit(hands) * swell(d, .7, 2.0, .9))), .01, .7), .78)
d = 1.9; v = voices(d, 40, 225, -.26)
boo = ear("crowd-boo", 1, 1.6); g = np.cumsum(1.12 - .22 * np.minimum(1, t(d) / 1.1)); boo = np.interp(g, np.arange(len(boo)), boo)
save("aww", fade((unit(v) + .55 * unit(band(boo, 200, 2600))) * swell(d, .14, .38, 2.1), .01, .3), .58)
hands = sum(roll(ear("applause-audience", s), 2.8, at) for s, at in ((1, .9), (1.08, 2.1), (.94, .2)))
save("clap", fade(unit(hands) * swell(2.8, .12, .7, 1.2) + .25 * stack(2.8, (ear("clap-group", 1, None), 1, .02)), .004, .5), .62)

# Buttons: soft, dry taps.
for n, sp in enumerate((1.12, 1.2)):
    save("tap" + ("" if n == 0 else "2"), fade(stack(.16, (lift(ear("stamp-press", sp, None), 300, 3000, 9), .8, 0), (ear("tick-wood", .72 * sp, None), .16, .001)), .001, .04), .42)
save("back", fade(lift(ear("paper-card", 1.1, .06, .26), 60, 300, -9), .004, .06), .36)
save("switch", fade(band(ear("page-turn", 1.25, .30, .30), 300, 9000), .01, .1), .30)


def string(f, d, v, sr):
    """A plucked nylon string: every higher partial fades sooner."""
    q = t(d, sr)
    x = sum(np.sin(2 * np.pi * f * k * (1 + .00012 * k * k) * q) * np.exp(-q * (1.1 + .75 * k * (f / 300) ** .5)) * np.sin(np.pi * k * .19) / k ** 1.05 for k in range(1, 13) if f * k < sr * .45)
    return x * np.minimum(1, q / .003) * np.clip((d - q) / .15, 0, 1) * v


# Four rising notes and a chord, for a duel won or a puzzle done.
x = np.zeros(int(2.4 * SR))
for at, m in ((0, 67), (.13, 71), (.26, 74), (.39, 79), (.62, 67), (.635, 74), (.65, 79), (.665, 83)):
    n = string(440 * 2 ** ((m - 69) / 12), 1.7, 1, SR)
    i = int(at * SR)
    x[i:i + len(n)] += n[:len(x) - i]
save("win", fade(x, .002, .3), .5)

# ---------------------------------------------------------------- loops


def bed(sec, takes, step):
    """A circular loop laid from overlapping recordings: a new take every step seconds, each rising out of the one before it."""
    n = int(sec * LR); out = np.zeros(n); m = round(sec / step)
    for k in range(m):
        name, speed, g = takes[k % len(takes)]
        x = ear(name, speed * rng.uniform(.97, 1.03), .05, None, sr=LR); x = x / x.std() * np.sin(np.pi * np.arange(len(x)) / len(x)) * g
        np.add.at(out, (int(k * sec / m * LR) + np.arange(len(x))) % n, x)
    return out


def far(x, hi):
    """Distance: the top of the sound is lost first."""
    return band(np.pad(x, (0, LR // 10)), 90, hi, LR, .5)


# People round a pitch: talk, a few laughs, now and then someone clapping or calling out.
D = 24
crowd = band(bed(D, (("cafe-busy", .92, 1), ("cafe-busy", 1.06, .9), ("cafe-busy", .84, .8)), 2.4), 140, 3400, LR); crowd /= crowd.std()
for name, count, hi, level in (("laugh-crowd", 2, 2200, .55), ("crowd-cheer", 3, 1700, .7), ("clap-group", 4, 2600, .5)):
    for k in range(count):
        x = far(ear(name, rng.uniform(.9, 1.08), None, None, sr=LR), hi); x = x / np.abs(x).max() * level * 2.2; x = fade(x, .25 if name != "clap-group" else .01, .5, LR)
        np.add.at(crowd, (int((k + rng.uniform(.1, .8)) * D / count * LR) + np.arange(len(x))) % len(crowd), x)

# Robins: one near, the others answering from further off, with quiet in between.
D = 32
birds = np.zeros(D * LR)
for k in range(11):
    near = k % 4 == 0; x = ear("chirp-robin", rng.uniform(.88, 1.14), rng.uniform(0, .5), None, sr=LR); x = fade(x if near else far(x, rng.uniform(3200, 5200)), .02, .25, LR)
    np.add.at(birds, (int((k + rng.uniform(0, .7)) * D / 11 * LR) + np.arange(len(x))) % len(birds), x * (rng.uniform(.7, 1) if near else rng.uniform(.12, .4)))

# The sea: recorded waves breaking one after another on sand and pebbles.
waves = bed(32, (("waves-sand", 1, 1), ("waves-pebbles", .95, .55), ("waves-sand", .88, .9)), 2.9)

# Music: a nylon guitar in an easy six-eight, a low string, and now and then a small tune over the top.
BARS, eighth = 24, .30
bar = 6 * eighth
N = int(BARS * bar * LR)
dry = np.zeros((2, N))
hz = lambda m: 440 * 2 ** ((m - 69) / 12)


def add(at, x, pan, g):
    i = (int(at * LR) + np.arange(len(x))) % N
    np.add.at(dry[0], i, x * g * np.cos((pan + 1) * np.pi / 4))
    np.add.at(dry[1], i, x * g * np.sin((pan + 1) * np.pi / 4))


def pad(m, d):
    q = t(d, LR)
    f = hz(m)
    x = sum(np.sin(2 * np.pi * f * c * k * q + rng.uniform(0, 6)) / k ** 2.3 for c in (.998, 1, 1.0021) for k in (1, 2, 3))
    return x * np.sin(np.pi * np.clip(q / d, 0, 1)) ** .8


def flute(m, d):
    q = t(d, LR)
    f = hz(m) * (1 + .004 * np.sin(2 * np.pi * 4.6 * q) * np.clip(q / .5, 0, 1))
    ph = 2 * np.pi * np.cumsum(f) / LR
    return (np.sin(ph) + .18 * np.sin(2 * ph) + .05 * np.sin(3 * ph)) * np.clip(q / .09, 0, 1) * np.clip((d - q) / .22, 0, 1) * (.8 + .2 * np.exp(-q * 3))


A = [(43, [59, 62, 67, 71]), (50, [57, 62, 66, 69]), (40, [59, 64, 67, 71]), (48, [60, 64, 67, 71])]
B = [(45, [60, 64, 67, 72]), (50, [60, 62, 66, 69]), (43, [59, 62, 67, 74]), (52, [59, 64, 67, 71])]
C = [(48, [60, 64, 67, 74]), (50, [62, 66, 69, 74]), (43, [59, 62, 67, 71]), (43, [59, 62, 67, 71])]
form = A + A + B + C + A + B[:2] + C[2:]
pattern = [(0, 0), (1, 1), (2, 2), (3, 3), (4, 2), (5, 1)]
other = [(0, 1), (1, 2), (2, 3), (3, 2), (4, 3), (5, 2)]
tune = {8: [(0, 76, 3), (3, 74, 2), (5, 72, 1)], 9: [(0, 74, 4)], 10: [(0, 71, 2), (2, 74, 1), (3, 79, 3)], 11: [(0, 76, 5)],
        12: [(0, 76, 2), (2, 79, 1), (3, 76, 3)], 13: [(0, 74, 3), (3, 69, 3)], 14: [(0, 71, 5)], 20: [(0, 72, 3), (3, 76, 3)], 21: [(0, 74, 3), (3, 69, 2)], 22: [(0, 67, 5)]}
for b in range(BARS):
    root, ch = form[b % len(form)]
    s = b * bar
    add(s, string(hz(root), 3.2, .9, LR), -.05, .42)
    if b % 2: add(s + 3 * eighth, string(hz(root + 7), 1.6, .6, LR), -.05, .30)
    for k, m in enumerate(ch): add(s, pad(m, bar * 1.5), (-.6, .5, -.3, .6)[k], .020)
    for e, k in (other if b % 4 == 3 else pattern):
        if b % 4 == 3 and e == 5: continue
        add(s + e * eighth + rng.uniform(0, .014), string(hz(ch[k]), 2.2, rng.uniform(.62, .9) * (1.15 if e in (0, 3) else 1), LR), (-.35, -.1, .15, .35)[k], .30)
    for e, m, d in tune.get(b, []): add(s + e * eighth + .02, flute(m, d * eighth + .12), .18, .085)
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
loop("birds", [birds, np.roll(birds, int(.011 * LR))], .036)
loop("music", music, .13)
loop("waves", [waves, np.roll(waves, int(3.7 * LR))], .10)

wanted = {u.replace("-", "/", 1) for u in USED}
credits = open(os.path.join(EAR, "CREDITS-RECORDINGS.md"), encoding="utf-8").read().splitlines()
import re
with open(os.path.join(OUT, "SOUND-CREDITS.txt"), "w", encoding="utf-8") as f:
    f.write("Sounds made from earshot by Leon Lin (https://github.com/Leonxlnx/earshot), MIT licence below, as packed in npm @storytype/sounds-earshot.\nUsed: " + ", ".join(sorted(wanted)) + "\n\nPublic domain (CC0) recordings behind them:\n")
    f.writelines(l[:l.index("`")] + ", ".join(sorted(wanted & set(re.findall(r"`([^`]+)`", l)))) + "\n" for l in credits if wanted & set(re.findall(r"`([^`]+)`", l)))
    lic = open(os.path.join(EAR, "LICENSE-EARSHOT.md"), encoding="utf-8").read(); f.write("\n" + lic[lic.index("MIT License"):].strip() + "\n")
