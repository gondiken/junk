"""Builds assets/sounds.bin: ball, racket, net, feet, air, people and places.

Usage: build.py <folder with the earshot mp3 files> <out> [folder for wav copies to listen to]

Strikes and bounces are layered: a real recording for the grain of it, the few resonances a racket or a court adds,
the short push of the ball itself, and the first reflections of an open-air court. Each comes in several versions,
because the ear notices a repeated strike at once. Needs numpy, scipy and miniaudio.
"""
import sys, struct, zlib, wave, os
import numpy as np, miniaudio
from scipy.signal import butter, sosfilt, resample_poly

SRC, OUT = sys.argv[1], sys.argv[2]
R = 48000
rng = np.random.default_rng(4)
clips = []


def rec(name, rate=R):
    d = miniaudio.decode_file('%s/%s.mp3' % (SRC, name), output_format=miniaudio.SampleFormat.FLOAT32, nchannels=1, sample_rate=rate)
    return np.array(d.samples, dtype=np.float64)


def band(x, lo=None, hi=None, order=2, rate=R):
    if lo: x = sosfilt(butter(order, lo, 'high', fs=rate, output='sos'), x)
    if hi: x = sosfilt(butter(order, hi, 'low', fs=rate, output='sos'), x)
    return x


def speed(x, k):
    """Plays faster (k above 1) or slower."""
    return np.interp(np.arange(0, len(x) - 1, k), np.arange(len(x)), x)


def cut(x, start, secs, fade=0.4, attack=0.0008):
    x = x[int(start * R):int((start + secs) * R)].copy()
    a = int(attack * R); x[:a] *= np.linspace(0, 1, a)
    f = int(len(x) * fade); x[-f:] *= 0.5 + 0.5 * np.cos(np.linspace(0, np.pi, f))
    return x


def time(secs): return np.arange(int(secs * R)) / R


def modes(secs, list_, bend=0.02):
    """Resonances that ring down: (frequency, seconds to fade to a third, strength)."""
    t = time(secs); o = 0
    for f, d, a in list_:
        o = o + a * np.sin(2 * np.pi * f * (t + bend * d * (1 - np.exp(-t / d))) + rng.uniform(-.3, .3)) * np.exp(-t / d)
    return o * np.minimum(1, t * 6000)


def push(secs, width, f):
    """The ball flattening and springing back: one soft push of air, then a trace of the opposite."""
    t = time(secs)
    return np.sin(np.pi * np.minimum(t / width, 1)) ** 2 * np.cos(np.pi * t / width * .5) + .35 * np.sin(2 * np.pi * f * t) * np.exp(-t / .016)


def noise(secs, lo, hi, decay, attack=0.0004):
    t = time(secs)
    x = band(rng.standard_normal(len(t)), lo, hi) * np.exp(-t / decay) * np.minimum(1, t / attack)
    return x / (np.abs(x).max() + 1e-9)


def mix(*parts):
    n = max(len(p) for _, p in parts); o = np.zeros(n)
    for g, p in parts: o[:len(p)] += g * p
    return o


def outdoors(x, near=0.16, far=0.05):
    """The court right below, then the fence and the trees behind it."""
    o = np.concatenate([x, np.zeros(int(.16 * R))]); dull = band(np.concatenate([x, np.zeros(int(.16 * R))]), 200, 2600)
    for ms, g in ((6.3, near), (11.7, near * .55), (41, far), (57, far * .8), (83, far * .6), (118, far * .35)):
        d = int(ms * rng.uniform(.94, 1.06) * R / 1000); o[d:] += g * dull[:-d]
    f = int(.08 * R); o[-f:] *= np.linspace(1, 0, f) ** 2
    return o


def level(x, peak): return x * peak / np.abs(x).max()


def add(name, x, peak=.9, rate=R, pack=False): clips.append((name, rate, pack, level(x, peak) if peak else x))


hit = rec('racket-hit'); ball = rec('ball-bounce')


def strike(power, k):
    """power 0 for a touch, 1 for a full swing."""
    j = lambda s: 1 + rng.uniform(-s, s)
    grain = cut(speed(hit, (0.93 + .12 * power) * j(.035)), .069, .20 - .04 * power, .75)
    grain = level(band(grain, 230, 3200 + 6500 * power), 1)
    bed = 470 + 95 * power + rng.uniform(-14, 14)
    ring = modes(.16, [(bed, .017, 1), (bed * 1.63 * j(.01), .012, .62), (bed * 2.27 * j(.01), .0085, .42 + .25 * power), (bed * 3.4 * j(.02), .005, .25 + .35 * power), (152 * j(.04), .026, .5)])
    snap = noise(.02, 1800, 5000 + 7000 * power, .0016 + .001 * power)
    thump = push(.09, .0056 - .0018 * power, 118 + 20 * power)
    o = mix((.62, grain), (.40, level(ring, 1)), (.10 + .26 * power, snap), (.52, level(thump, 1)))
    # Pressed a little, as a microphone close to the court hears it
    o = np.tanh(o * (1.1 + .9 * power))
    return outdoors(o, .15, .035 + .04 * power)


for k in range(5): add('hit_soft', strike(.12, k), .62)
for k in range(6): add('hit', strike(.5, k), .80)
for k in range(5): add('hit_hard', strike(1., k), .95)


def bounce(kind):
    j = lambda s: 1 + rng.uniform(-s, s)
    real = level(cut(speed(ball, 1.75 * j(.05)), .001, .10, .8), 1)
    if kind == 'hard':
        o = mix((.55, real), (.45, level(modes(.09, [(355 * j(.04), .011, 1), (610 * j(.04), .007, .6), (1120 * j(.05), .004, .4)]), 1)), (.22, noise(.03, 1500, 8000, .0028)))
    elif kind == 'clay':
        o = mix((.62, band(real, None, 1500)), (.30, level(modes(.08, [(250 * j(.05), .010, 1), (430 * j(.05), .006, .5)]), 1)), (.26, noise(.09, 900, 5200, .013)), (.10, noise(.14, 2500, 9000, .035, .004)))
    elif kind == 'grass':
        o = mix((.75, band(real, None, 900)), (.32, level(modes(.07, [(205 * j(.05), .010, 1), (330 * j(.05), .006, .4)]), 1)), (.13, noise(.07, 1800, 8000, .010, .002)))
    elif kind == 'wood':
        o = mix((.50, real), (.60, level(modes(.16, [(228 * j(.03), .026, 1), (392 * j(.03), .019, .7), (655 * j(.03), .012, .5), (1240 * j(.03), .006, .3)]), 1)), (.16, noise(.02, 1500, 7000, .002)))
    else:
        o = mix((.66, band(real, None, 2200)), (.36, level(modes(.08, [(300 * j(.04), .010, 1), (520 * j(.04), .006, .4)]), 1)), (.08, noise(.05, 1200, 5000, .007)))
    return outdoors(np.tanh(o * 1.3), .10, .03)


for kind in ('hard', 'clay', 'grass', 'wood', 'carpet'):
    for k in range(4): add('bounce_' + kind, bounce(kind), .8)

for k in range(2):  # into the net: cloth and cords give, then the ball drops
    t = time(.5); shake = noise(.5, 350, 3800, .07, .006) * (1 + .7 * np.sin(2 * np.pi * (23 + 5 * k) * t))
    add('net', mix((.5, level(shake, 1)), (.55, level(push(.12, .012, 82), 1)), (.2, level(modes(.2, [(190, .05, 1), (311, .03, .5)]), 1))), .7)
    add('cord', outdoors(mix((.6, level(modes(.2, [(172 + 8 * k, .045, 1), (268, .03, .7), (905, .01, .4)]), 1)), (.4, noise(.05, 700, 5000, .006)), (.4, level(push(.08, .006, 120), 1))), .1, .02), .75)

stone, gravel, lawn, snow = rec('step-stone'), rec('step-gravel'), rec('step-grass'), rec('step-snow')
for k in range(4):
    j = rng.uniform(.92, 1.1)
    add('step_hard', mix((.8, level(band(cut(speed(stone, 1.25 * j), .08, .10, .7), 160, 3800), 1)), (.25, noise(.05, 900, 4200, .009, .003))), .5)
    add('step_clay', mix((.7, level(band(cut(speed(gravel, 1.1 * j), .005, .16, .7), 200, 6000), 1)), (.4, level(push(.06, .010, 90), 1))), .5)
    add('step_grass', mix((.6, level(band(cut(speed(lawn, 1.0 * j), .005, .17, .7), 200, 5500), 1)), (.5, level(push(.06, .012, 80), 1))), .45)
    add('step_snow', level(band(cut(speed(snow, 1.05 * j), .005, .2, .7), 150, 6000), 1), .45)

sweep = rec('broom-sweep')
for k in range(2):
    add('slide', band(cut(speed(sweep, .8 + .15 * k), .04, .42, .7, .05), 400, 5200), .5)
for k in range(3):  # a rubber sole that grips: the same slip and stick, many times a second
    secs = .085 + .03 * k; t = time(secs); f = (980 + 170 * k) * (1 + .10 * np.sin(np.pi * t / secs) + .015 * np.cumsum(rng.standard_normal(len(t))) / 60)
    ph = 2 * np.pi * np.cumsum(f) / R; x = sum(np.sin(ph * n + n) / n ** 1.1 for n in range(1, 7))
    add('squeak', band(x * np.sin(np.pi * t / secs) ** .7 + .25 * noise(secs, 1500, 6000, .05, .01), 700, 6500), .4)

air = rec('swing-blade'); soft = rec('swish-soft')
for k in range(3): add('swing', mix((.7, level(band(cut(speed(soft, 1.35 + .2 * k), .02, .3, .6, .05), 200, 2600), 1)), (.4, level(band(cut(speed(air, .85 + .1 * k), 0, .28, .6, .04), 300, 5000), 1))), .5)

one = level(cut(rec('clap-hands'), .012, .2, .7), 1)


def crowd(people, secs):
    """A few people clapping, none of them together."""
    o = np.zeros(int((secs + .4) * R))
    for p in range(people):
        pitch, every, loud = rng.uniform(.75, 1.25), rng.uniform(.19, .27), rng.uniform(.35, 1)
        mine = band(speed(one, pitch), 250, rng.uniform(1800, 4200)); at = rng.uniform(0, .35); stop = secs * rng.uniform(.6, 1)
        while at < stop:
            i = int(at * R); g = loud * rng.uniform(.6, 1) * min(1, (stop - at) / .8)
            o[i:i + len(mine)] += g * mine[:len(o) - i]; at += every * rng.uniform(.93, 1.08)
    d = int(.031 * R); o[d:] += .25 * band(o, 300, 1800)[:-d]
    return o


add('clap', crowd(6, 1.7), .6); add('clap', crowd(7, 1.9), .6); add('clap_long', crowd(16, 4.2), .75)

# The menus: a ball tapped on the strings, and quiet wooden notes
for k in range(2): add('tap', mix((.6, level(modes(.09, [(520 + 30 * k, .012, 1), (860, .008, .4)]), 1)), (.4, level(push(.05, .005, 140), 1)), (.12, noise(.02, 1500, 6000, .002))), .5)
add('wood', cut(rec('note-marimba'), 0, 1.3, .6), .8)        # 523 Hz
add('felt', cut(rec('note-felt_piano'), 0, 3.2, .6), .8)     # 1047 Hz
add('harp', cut(rec('note-harp'), .015, 3.0, .6), .8)        # 523 Hz

robin = rec('chirp-robin', R)
for a, b in ((.03, .36), (.40, .86), (.88, 1.5)): add('bird', band(cut(robin, a, b - a, .2, .01), 1500, 9000), .5)


def loop(name, src, lo, hi, peak, k=1.):
    """Six seconds joined end to start, at half the rate."""
    x = band(rec(src), lo, hi); x = speed(x, k); x = resample_poly(x, 1, 2)
    f = 24000; a = x[:len(x) - f].copy(); w = np.linspace(0, 1, f)
    a[:f] = a[:f] * np.sqrt(w) + x[-f:] * np.sqrt(1 - w)
    # Even out sudden loud moments, which would give the loop away
    e = np.sqrt(np.convolve(np.concatenate([a, a, a]) ** 2, np.ones(9601) / 9601, 'same'))[len(a):2 * len(a)]; a *= (np.median(e) / (e + 1e-6)) ** .45
    a = np.clip(a / np.sqrt((a ** 2).mean()) * peak, -.95, .95)
    add(name, a, None, 24000, True)


loop('sea', 'waves-sand', 90, 5000, .12)
loop('leaves', 'wind-trees', 150, 5200, .10, .85)
loop('open', 'wind-open', 70, 2500, .12)
loop('peak', 'wind-mountain', 70, 2000, .12)
loop('city', 'city-distant', 60, 3000, .12)
loop('water', 'stream-trickle', 250, 6000, .10)
loop('crickets', 'night-crickets', 1500, 9000, .10)

STEP = [7, 8, 9, 10, 11, 12, 13, 14, 16, 17, 19, 21, 23, 25, 28, 31, 34, 37, 41, 45, 50, 55, 60, 66, 73, 80, 88, 97, 107, 118, 130, 143, 157, 173, 190, 209, 230, 253, 279, 307, 337, 371, 408, 449, 494, 544, 598, 658, 724, 796, 876, 963, 1060, 1166, 1282, 1411, 1552, 1707, 1878, 2066, 2272, 2499, 2749, 3024, 3327, 3660, 4026, 4428, 4871, 5358, 5894, 6484, 7132, 7845, 8630, 9493, 10442, 11487, 12635, 13899, 15289, 16818, 18500, 20350, 22385, 24623, 27086, 29794, 32767]


def adpcm(s):
    p = i = 0; o = bytearray(); hold = 0
    for n, v in enumerate(s.tolist()):
        st = STEP[i]; d = v - p; c = 8 if d < 0 else 0; d = abs(d); r = st >> 3
        if d >= st: c |= 4; d -= st; r += st
        if d >= st >> 1: c |= 2; d -= st >> 1; r += st >> 1
        if d >= st >> 2: c |= 1; r += st >> 2
        p = max(-32768, min(32767, p - r if c & 8 else p + r)); i = max(0, min(88, i + (-1, -1, -1, -1, 2, 4, 6, 8)[c & 7]))
        if n & 1: o.append(hold | c << 4)
        else: hold = c
    if len(s) & 1: o.append(hold)
    return bytes(o)


body = struct.pack('>i', len(clips))
for name, rate, pack, x in clips:
    s = np.round(np.clip(x, -1, 1) * 32767).astype('<i2'); data = adpcm(s) if pack else s.tobytes(); n = name.encode()
    body += struct.pack('>B', len(n)) + n + struct.pack('>i?i', rate, pack, len(s)) + data
    if len(sys.argv) > 3:
        os.makedirs(sys.argv[3], exist_ok=True)
        with wave.open('%s/%02d_%s.wav' % (sys.argv[3], [c[3] is x for c in clips].index(True), name), 'wb') as w:
            w.setnchannels(1); w.setsampwidth(2); w.setframerate(rate); w.writeframes(s.tobytes())
open(OUT, 'wb').write(zlib.compress(body, 9)); print(len(clips), 'clips', len(body), 'bytes,', os.path.getsize(OUT), 'packed')
