"""Builds assets/sounds.bin: ball, racket, net, feet, air, people and places.

Usage: build.py <folder of source folders> <out> [folder for wav copies to listen to]

The ball, the racket and the places are real recordings, only cut, cleaned and tuned: anything built from noise ends up
sounding like noise. The source folder holds one folder for each source named in assets/sound-license.txt:
earshot, tennis, places and cc0. Needs numpy, scipy, miniaudio and ffmpeg.
"""
import sys, struct, zlib, wave, os, subprocess
import numpy as np, miniaudio
from scipy.signal import butter, sosfilt, sosfiltfilt, stft, istft
from scipy.ndimage import uniform_filter1d

SRC, OUT = sys.argv[1], sys.argv[2]
R = 48000
rng = np.random.default_rng(4)
clips = []


def rec(name, rate=R):
    d = miniaudio.decode_file('%s/earshot/%s.mp3' % (SRC, name), output_format=miniaudio.SampleFormat.FLOAT32, nchannels=1, sample_rate=rate)
    return np.array(d.samples, dtype=np.float64)


def real(path, rate=R, start=0., secs=None):
    """A recording, as two rows: left and right."""
    b = subprocess.run(['ffmpeg', '-v', 'error', '-i', '%s/%s' % (SRC, path), '-ac', '2', '-ar', str(rate), '-f', 'f32le', '-'], capture_output=True, check=True).stdout
    x = np.frombuffer(b, np.float32).reshape(-1, 2).T.astype(np.float64)[:, int(start * rate):]
    return x if secs is None else x[:, :int(secs * rate)]


def clean(x, rate, amount=1.6, floor=.06, hold=30):
    """Takes the steady hiss of the microphone out, leaving what rises above it."""
    f, t, z = stft(x, rate, nperseg=1024); m = np.abs(z)
    hiss = np.percentile(m, hold, axis=-1, keepdims=True)
    g = np.maximum(floor, 1 - (amount * hiss / (m + 1e-12)) ** 2)
    g = uniform_filter1d(uniform_filter1d(g, 3, axis=-1), 3, axis=-2)
    return istft(z * g, rate, nperseg=1024)[1][..., :x.shape[-1]]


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


def single(path, count, apart, before=.004):
    """The clearest separate knocks in a recording: where each begins."""
    x = real(path).mean(0); q = band(x, 150, 9000); e = uniform_filter1d(np.abs(q), int(.004 * R)); at = []
    left = e.copy(); left[-min(int(.3 * R), len(e) // 3):] = 0
    while len(at) < count and left.max() > 0:
        i = int(left.argmax()); left[max(0, i - int(apart * R)):i + int(apart * R)] = 0
        lead = np.nonzero(e[max(0, i - int(.03 * R)):i + 1] < .12 * e[i])[0]
        at.append(max(0, i - int(.03 * R)) + (lead[-1] if len(lead) else 0) - int(before * R))
    return x, sorted(max(0, i) for i in at)


def level(x, peak): return x * peak / np.abs(x).max()


def add(name, x, peak=.9, rate=R, pack=False): clips.append((name, rate, pack, level(x, peak) if peak else x))


def knocks(path, count, apart, secs):
    """Separate strikes out of one recording, loudest kept, each trimmed to where it begins."""
    x, at = single('tennis/' + path, count, apart, .002)
    return [level(cut(x, i / R, secs, .6, .0005), 1) for i in at]


# A racket meeting a ball, and a ball meeting the ground. Nothing is added but the court around them.
strikes = knocks('hits.mp3', 8, .45, .30) if os.path.exists(SRC + '/tennis/hits.mp3') else [
    level(mix((.7, speed(knocks('ground1.ogg', 1, 1, .2)[0], k)), (.6, speed(knocks('ground2.ogg', 1, 1, .11)[0], k * .72))), 1) for k in (.70, .74, .78, .82, .86)]
drops = knocks('bounce.mp3', 6, .30, .16) if os.path.exists(SRC + '/tennis/bounce.mp3') else [
    speed(knocks('ground2.ogg', 1, 1, .11)[0], k) for k in (.50, .53, .56, .59)]

for name, tune, top, loud in (('hit_soft', .92, 3600, .60), ('hit', 1., 9000, .82), ('hit_hard', 1.05, 15000, .97)):
    for x in strikes: add(name, outdoors(np.tanh(band(speed(x, tune), 90, top) * (1.6 if name == 'hit_hard' else 1.1)), .10, .03), loud)

# Each ground lets a different part of the bounce through
for kind, tune, top, loud in (('hard', 1.06, 7000, .8), ('clay', .94, 2600, .75), ('grass', .84, 1500, .7), ('wood', .90, 5000, .85), ('carpet', .96, 2200, .72)):
    for k, x in enumerate(drops):
        o = band(speed(x, tune), 80, top)
        if kind == 'clay': o = mix((1, level(o, 1)), (.22, level(band(cut(real('places/nature/walk-on-gravel.mp3').mean(0), 5.3 + 1.7 * k, .11, .8, .004), 900, 6000), 1)))
        if kind == 'grass': o = mix((1, level(o, 1)), (.16, level(band(cut(real('cc0/Effects/Footsteps/Footsteps-Grass-Boots.ogg').mean(0), .12 + .003 * k, .12, .8, .004), 900, 6000), 1)))
        add('bounce_' + kind, outdoors(o, .09, .025), loud)

for k in range(2):  # into the net: cloth and cords give, then the ball drops
    t = time(.5); shake = noise(.5, 350, 3800, .07, .006) * (1 + .7 * np.sin(2 * np.pi * (23 + 5 * k) * t))
    add('net', mix((.5, level(shake, 1)), (.55, level(push(.12, .012, 82), 1)), (.2, level(modes(.2, [(190, .05, 1), (311, .03, .5)]), 1))), .7)
    add('cord', outdoors(mix((.6, level(modes(.2, [(172 + 8 * k, .045, 1), (268, .03, .7), (905, .01, .4)]), 1)), (.4, noise(.05, 700, 5000, .006)), (.4, level(push(.08, .006, 120), 1))), .1, .02), .75)

for name, path, lo, hi, secs in (('step_hard', 'cc0/Effects/Footsteps/Footsteps-Concrete-Corridor.ogg', 140, 5000, .13), ('step_clay', 'places/nature/walk-on-gravel.mp3', 160, 6500, .17),
                                 ('step_grass', 'cc0/Effects/Footsteps/Footsteps-Grass-Boots.ogg', 110, 5000, .2), ('step_snow', 'places/nature/walk-in-snow.mp3', 120, 6000, .22)):
    x, at = single(path, 5, .4)
    for i in at: add(name, band(cut(x, i / R, secs, .7), lo, hi), .45)

sweep = rec('broom-sweep')
for k in range(2):
    add('slide', band(cut(speed(sweep, .8 + .15 * k), .04, .42, .7, .05), 400, 5200), .5)
for k in range(3):  # a rubber sole that grips: the same slip and stick, many times a second
    secs = .085 + .03 * k; t = time(secs); f = (980 + 170 * k) * (1 + .10 * np.sin(np.pi * t / secs) + .015 * np.cumsum(rng.standard_normal(len(t))) / 60)
    ph = 2 * np.pi * np.cumsum(f) / R; x = sum(np.sin(ph * n + n) / n ** 1.1 for n in range(1, 7))
    add('squeak', band(x * np.sin(np.pi * t / secs) ** .7 + .25 * noise(secs, 1500, 6000, .05, .01), 700, 6500), .4)

stick = real('cc0/Effects/Moments/Whoosh-Stick.ogg').mean(0)
for k in range(3): add('swing', band(cut(speed(stick, 1.0 + .13 * k), .03, .36, .6, .03), 180, 4200), .5)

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

HALF = 24000


def place(name, path, start, secs, loud, lo=None, hi=None, hiss=0., deep=1., stereo=True):
    """A stretch of a real place, joined end to start, with its own rise and fall kept.

    deep above 1 makes the quiet moments quieter still, so that a wave comes, breaks and is gone."""
    x = real(path, HALF, start, secs + 2)
    if not stereo: x = x.mean(0, keepdims=True)
    if lo: x = sosfiltfilt(butter(2, lo, 'high', fs=HALF, output='sos'), x)
    if hi: x = sosfiltfilt(butter(1, hi, 'low', fs=HALF, output='sos'), x)
    if hiss: x = clean(x, HALF, hiss)
    if deep != 1:
        e = np.sqrt(uniform_filter1d((x ** 2).mean(0), int(.5 * HALF))); e /= np.percentile(e, 95)
        x = x * np.minimum(1.3, e ** (deep - 1))
    f = 2 * HALF; w = np.linspace(0, 1, f); a = x[:, :-f].copy(); a[:, :f] = a[:, :f] * np.sqrt(w) + x[:, -f:] * np.sqrt(1 - w)
    a = a / np.percentile(np.abs(a), 99.7) * loud * 1.2; a /= (1 + (a / .8) ** 4) ** .25  # rounds off stray knocks on the microphone
    for side in a: add(name, side, None, HALF, True)


place('sea', 'places/nature/waves.mp3', 1.2, 58, .5, 60, 3600, deep=1.55)
place('birds', 'places/animals/birds.mp3', 44, 34, .5, 1400, 7000, 1.6)
place('stream', 'cc0/Soundscape/Bed/Bed-Stream.ogg', 2, 24, .5, 300, 3200, 2.2)
place('crickets', 'places/animals/crickets.mp3', 20, 18, .5, 3200, 5200, 1.8)
place('cars', 'places/urban/road.mp3', 36, 42, .5, 60, 700, deep=1.3, stereo=False)
place('chimes', 'places/things/wind-chimes.mp3', 16, 36, .5, 1500, 7000, 1.5)
place('drops', 'places/nature/droplets.mp3', 1, 34, .5, 500, 8000, 1.5, stereo=False)


def call(name, path, start, secs, lo, hi):
    x = clean(real(path, HALF, start, secs).mean(0), HALF); x = band(x, lo, hi, rate=HALF); f = int(.25 * HALF)
    x[:f] *= np.linspace(0, 1, f); x[-f:] *= np.linspace(1, 0, f); add(name, x, .5, HALF, True)


for at in (44.5, 59, 71.5): call('bird', 'places/animals/birds.mp3', at, 4.5, 1400, 8000)
call('owl', 'places/animals/owl.mp3', 3.0, 2.6, 250, 4000); call('owl', 'places/animals/owl.mp3', 9.9, 2.9, 250, 4000)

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
