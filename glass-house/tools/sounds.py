"""Makes assets/sounds from recordings. sounds.py <folder of @storytype/sounds-earshot files> assets/sounds (needs ffmpeg)"""
import re, subprocess, sys, wave
import numpy as np
from scipy import signal

SRC, OUT = sys.argv[1], sys.argv[2]
SR = 44100
used = set()


def load(n):
    used.add(n)
    b = subprocess.run(['ffmpeg', '-v', 'quiet', '-i', f'{SRC}/{n}.mp3', '-ac', '1', '-ar', str(SR), '-f', 'f32le', '-'], capture_output=True).stdout
    return np.frombuffer(b, np.float32).copy()


def pitch(x, r):
    n = int(len(x) / r)
    return np.interp(np.arange(n) * r, np.arange(len(x)), x).astype(np.float32)


def start(x, th=.04):
    """From the first moment it is heard."""
    i = np.argmax(np.abs(x) > th * np.abs(x).max())
    return x[max(0, i - 30):]


def filt(x, lo=None, hi=None, o=2):
    if lo: x = signal.sosfilt(signal.butter(o, lo, 'high', fs=SR, output='sos'), x)
    if hi: x = signal.sosfilt(signal.butter(o, hi, 'low', fs=SR, output='sos'), x)
    return x.astype(np.float32)


def fade(x, s, tail=.05):
    x = x[:int(s * SR)].copy()
    n = min(len(x), int(tail * SR))
    x[-n:] *= np.linspace(1, 0, n) ** 1.5
    return x


def mix(*p):
    n = max(len(a) for a, g in p)
    o = np.zeros(n, np.float32)
    for a, g in p:
        o[:len(a)] += a / (np.abs(a).max() + 1e-9) * g
    return o


def save(n, x, peak=.8):
    x = x / (np.abs(x).max() + 1e-9) * peak
    with wave.open(f'{OUT}/{n}.wav', 'wb') as w:
        w.setnchannels(1); w.setsampwidth(2); w.setframerate(SR)
        w.writeframes((np.clip(x, -1, 1) * 32767).astype('<i2').tobytes())


def loop(x, a, b, xf=.5):
    """A seamless piece from a to b seconds, evened out so no bump repeats."""
    n = int(xf * SR)
    y = x[int(a * SR):int(b * SR) + n].copy()
    e = np.sqrt(np.convolve(y ** 2, np.ones(8820) / 8820, 'same')) + 1e-4
    y /= e
    k = np.linspace(0, 1, n)
    y[:n] = y[:n] * np.sqrt(k) + y[-n:] * np.sqrt(1 - k)
    return y[:-n]


kw, tw, st = start(load('knock-wood')), start(load('tock-wood')), start(load('step-stone'))
gc, gs, br = start(load('glass-clink')), start(load('glass-set')), start(load('break-rock'))
# Granite-heavy glass meeting glass: a dull body first, then a short low ring.
save('clack', fade(mix((pitch(kw, .80), 1), (filt(st, None, 1800), .45), (pitch(gc, .62), .26), (pitch(tw, .8), .35)), .55, .3))
save('clack_hard', fade(mix((pitch(kw, .68), 1), (filt(br[:7000], 60, 2600), .6), (pitch(gc, .52), .32), (pitch(tw, .7), .5)), .7, .4), .92)
save('clack_soft', fade(mix((pitch(kw, .95), .6), (pitch(gs, .55), .5), (filt(tw, None, 2500), .4)), .4, .25), .6)
save('slide', filt(loop(mix((filt(load('office_chair-roll'), 70, 700), 1), (filt(load('skateboard-roll'), 120, 900)[:300000], .5)), 2.2, 4.8), 80, 1000), .5)
bs = filt(load('broom-sweep'), 420, 3000)
e = np.sqrt(np.convolve(bs ** 2, np.ones(2000) / 2000, 'same'))
k = int(e.argmax())
def stroke(c, r):
    y = pitch(bs[max(0, c - 1600):c + 4400], r)
    return y * np.minimum(1, np.arange(len(y)) / 500) * np.linspace(1, 0, len(y)) ** 1.6
save('sweep_a', stroke(k, 1.0), .5)
save('sweep_b', stroke(k - 3000, 1.16), .5)
save('turn', fade(mix((pitch(gs, .8), 1), (pitch(tw, 1.2), .3)), .3, .15), .5)
save('go', fade(mix((filt(load('leather-grab'), 100, 1800), .8), (pitch(gs, .5), .35)), .5, .3), .5)
save('out', fade(mix((start(load('hit-wood')), 1), (start(load('thump-soft')), .7)), .4, .2), .7)
save('stop', fade(pitch(gs, .7), .25, .2), .3)
save('tap', fade(mix((start(load('glass-tap')), .5), (pitch(tw, 1.1), .6)), .25, .15), .5)
save('rewind', fade(filt(load('swipe-glide'), 150, 4000), .7, .3), .5)
# Notes for the music, each brought to its named pitch by the game.
for n, s in (('note-wine_glass', 3.0), ('note-singing_bowl', 5.0), ('note-harp', 3.0), ('note-hand_bell', 3.6), ('note-dulcimer', 2.6)):
    save(n[5:], fade(start(load(n), .01), s, 1.0), .7)
for n, s in (('chirp-robin', 2.1), ('owl-hoot', 1.1), ('wings-flap', 1.9), ('note-church_bell', 6.0), ('geese-honk', 2.5)):
    save(n.replace('note-', '').split('-')[-1], fade(filt(load(n), 180, 5500), s, .4), .5)
lic = open(f'{SRC}/CREDITS-RECORDINGS.md').read().splitlines()
with open(f'{OUT}/SOUNDS.txt', 'w') as f:
    f.write('Sounds in this folder were made by tools/sounds.py from earshot by Leon Lin (MIT, https://github.com/Leonxlnx/earshot),\n'
            'as published in the npm package @storytype/sounds-earshot. Files used: ' + ', '.join(sorted(used)) + '.\n\n'
            'Public domain (CC0) recordings behind those files:\n\n')
    for l in lic:
        if l.startswith('- ') and any('`' + u.replace('-', '/', 1) + '`' in l for u in used):
            f.write(re.sub(r': `.*', '', l) + '\n')
    f.write('\n' + open(f'{SRC}/LICENSE-EARSHOT.md').read())
