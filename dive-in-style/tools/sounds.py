"""Cuts the recordings into assets/sounds.bin. Usage: sounds.py <unpacked npm package @storytype/sounds-earshot> <out.bin>
Needs numpy and ffmpeg. The order here is the order of the numbers in Sound.java."""
import os, struct, subprocess, sys
import numpy as np

SRC, OUT = sys.argv[1], sys.argv[2]
out = []


def e(name, rate):
    b = subprocess.run(['ffmpeg', '-v', 'error', '-i', os.path.join(SRC, 'files', name + '.mp3'), '-ac', '1', '-ar', str(rate), '-f', 'f32le', '-'], capture_output=True, check=True).stdout
    return np.frombuffer(b, np.float32).astype(float)


def cut(x, rate, at, secs, fade):
    i = max(0, np.argmax(np.abs(x) > .04 * np.abs(x).max()) - int(.002 * rate)) + int(at * rate)
    x = x[i:i + int(secs * rate)].copy()
    f = int(len(x) * fade)
    x[len(x) - f:] *= .5 + .5 * np.cos(np.linspace(0, np.pi, f))
    a = min(len(x), int(.0015 * rate))
    x[:a] *= np.linspace(0, 1, a)
    return x


def add(name, src, secs, fade=.5, at=0., rate=32000, peak=.9, pitch=1.):
    """src may be several recordings with loudness and delay, laid over each other."""
    parts = src if isinstance(src, list) else [(src, 1, 0)]
    o = np.zeros(int(secs * rate) + 8)
    for s, k, wait in parts:
        x = e(s, rate)
        x = cut(x, rate, at, secs - wait, fade)
        x = x / (np.abs(x).max() + 1e-9) * k
        i = int(wait * rate)
        o[i:i + len(x)] += x[:len(o) - i]
    o = o / np.abs(o).max() * peak
    out.append((name, int(rate * pitch), (o * 32767).astype('<i2')))


# What happens
add('tap', 'tap-soft', .13, .4)
add('crouch', 'cloth-rustle', .32, .6, rate=24000)
add('curl', 'whoosh-soft', .36, .6)
add('twist', 'swish-fast', .5, .6)
add('leap', [('land-wood', .6, 0), ('swipe-cloth', .8, .02)], .45, .5)
add('plank', [('knock-hollow', .9, 0), ('whoosh-plank', .7, .02)], .5, .5)
add('open', 'swish-soft', .4, .6)
add('hoop', 'note-harp', 1.2, .7)
add('gull', 'wings-flap', .7, .5, rate=24000)
add('rise', 'splash-small', .5, .5)
add('turn', 'pot-clang', .5, .8, peak=.5)
# The splash, from a needle to a wall
add('rip', [('water-plop', 1, 0), ('drip-bubble', .4, .05)], .7, .5)
add('small', [('splash-small', 1, 0), ('water-plop', .5, .01)], .7, .4)
add('plunge', [('splash-plunge', 1, 0), ('water-plop', .3, 0)], .8, .4)
add('big', [('splash-big', 1, .02), ('hit-slap', .8, 0), ('splash-plunge', .6, .05)], 1.4, .4)
add('bubbles', 'bubble-rise', .85, .4)
# Those who watch
add('clap', 'applause-audience', 2.6, .6, rate=24000)
add('cheer', 'crowd-cheer', 3.2, .6, rate=24000)
add('laugh', 'laugh-crowd', 1.6, .6, rate=24000)
# The band: name, then the note as recorded
N = 24000
add('b28', 'note-round_bass', 1.1, .3, rate=N)
add('e60', 'note-electric_piano', 2.4, .5, rate=N)
add('m72', 'note-marimba', 1.0, .6, rate=N)
add('h72', 'note-harp', 2.0, .6, rate=N)
add('g57', 'note-nylon_guitar', 1.8, .5, rate=N)
add('u52', 'note-muted_guitar', .4, .4, rate=N)
add('p72', 'note-felt_piano', 2.2, .6, rate=N)
add('c72', 'note-hand_bell', 2.6, .7, rate=N)
add('kick', 'kick-soft', .35, .6, rate=N)
add('snare', 'snare-tight', .26, .6)
add('clapd', 'clap-group', .3, .6)
add('hat', 'hat-closed', .09, .6)
add('shaker', 'shaker-tick', .12, .6)
add('conga', 'conga-open', .4, .6, rate=N)
add('mute', 'conga-muted', .2, .6, rate=N)
add('drum', 'timpani-hit', 1.8, .7, rate=N)

with open(OUT, 'wb') as f:
    f.write(struct.pack('<i', len(out)))
    for n, r, x in out: f.write(struct.pack('<8sii', n.encode(), len(x), r))
    for n, r, x in out: f.write(x.tobytes())
print(len(out), os.path.getsize(OUT))
