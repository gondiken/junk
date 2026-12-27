"""Cuts the game's sounds from the recordings of earshot: python3 art/sounds.py <folder with the mp3 files of npm @storytype/sounds-earshot 1.6.1>
Writes assets/sounds.bin (count; for each its name and length; then 16-bit mono at 32 kHz, big-endian numbers, little-endian samples) and assets/sound-credits.txt."""
import os, struct, subprocess, sys
import numpy as np
from scipy.signal import butter, sosfilt

SRC, R = sys.argv[1], 32000
OUT = os.path.join(os.path.dirname(os.path.abspath(__file__)), '../assets/')
used, S = set(), {}


def rec(n, th=.03):
    b = subprocess.run(['ffmpeg', '-v', 'error', '-i', '%s/%s.mp3' % (SRC, n), '-ac', '1', '-ar', str(R), '-f', 'f32le', '-'], capture_output=True, check=True).stdout
    used.add(n)
    a = np.frombuffer(b, np.float32).copy()
    i = int(np.argmax(np.abs(a) > th * np.abs(a).max() + 1e-4))
    return a[max(0, i - 60):]


def pitch(a, r):
    return np.interp(np.arange(0, len(a) - 1, r), np.arange(len(a)), a).astype(np.float32)


def lp(a, f):
    return sosfilt(butter(2, f, 'lp', fs=R, output='sos'), a).astype(np.float32)


def level(a, p):
    return a / (np.abs(a).max() + 1e-9) * p


def put(name, peak, length, *layers):
    """layers: (recording, gain, start in seconds)"""
    o = np.zeros(int(length * R), np.float32)
    for a, g, t in layers:
        i = int(t * R)
        a = level(a, g)[:max(0, len(o) - i)]
        o[i:i + len(a)] += a
    n = min(len(o), int(.25 * len(o)))
    o[-n:] *= np.linspace(1, 0, n) ** 2
    S[name] = level(o, peak)


# spitting and catching
put('spit', .55, .28, (pitch(rec('pop-mouth'), .8), .8, 0), (rec('blow-puff'), .35, .0))
put('spitbig', .7, .4, (pitch(rec('pop-mouth'), .55), .8, 0), (rec('cork-pop'), .5, 0), (pitch(rec('blow-puff'), .8), .5, .01))
put('chomp', .75, .4, (rec('apple-bite'), .9, 0), (pitch(rec('teeth-chatter')[:3000], .8), .3, 0))
put('gulp', .6, .4, (pitch(rec('drip-bloop'), .7), .8, 0), (pitch(rec('pop-mouth'), .5), .4, .04))
put('clack', .5, .2, (pitch(rec('click-thock'), 1.2), .7, 0), (pitch(rec('clave-click'), .7), .4, 0))
put('wear', .7, .6, (pitch(rec('cork-bottle'), .8), .7, 0), (rec('pop-mouth'), .5, .05), (pitch(rec('pluck-kalimba'), 1.2), .5, .08), (pitch(rec('pluck-kalimba'), 1.6), .5, .18))
# hits
for i, n in enumerate(('splash-small', 'step-mud', 'step-puddle')):
    put('splat%d' % i, .8, .42, (pitch(rec(n), .85), .8, 0), (rec('punch-body'), .5, 0), (pitch(rec('water-plop'), .8), .4, .02))
put('tick', .45, .18, (rec('hit-slap'), .5, 0), (pitch(rec('ui_pop-soft'), .9), .5, 0))
put('knock', .85, .4, (rec('knock-hollow'), .8, 0), (rec('hit-wood'), .6, 0))
put('crunch', .8, .5, (rec('apple-bite'), .8, 0), (rec('twigs-snap'), .35, .02), (rec('punch-body'), .5, 0))
put('off', .9, .8, (rec('cork-pop'), .9, 0), (pitch(rec('jump-spring'), .9), .55, .03), (pitch(rec('zip_tie-pull'), .8), .2, 0))
put('offmine', .9, .8, (pitch(rec('cork-pop'), .7), .9, 0), (pitch(rec('jump-spring'), .65), .55, .03))
put('mush', .85, .7, (pitch(rec('splash-small'), .6), .8, 0), (rec('step-mud'), .7, .03), (pitch(rec('water-plop'), .6), .6, .08))
put('clash', .75, .4, (rec('hit-slap'), .6, 0), (pitch(rec('splash-small'), 1.2), .6, 0))
put('miss', .35, .4, (rec('whoosh-soft'), .7, 0))
put('soft', .5, .4, (rec('thump-soft'), .8, 0), (rec('step-leaves'), .5, 0))
put('bat', .8, .3, (rec('racket-hit'), .8, 0), (rec('hit-wood'), .4, 0))
put('popcorn', .75, .9, *[(pitch(rec('bubblewrap-pop'), .8 + .1 * (i % 5)), .5 + .1 * (i % 3), .03 + .075 * i + .01 * (i * 7 % 3)) for i in range(9)])
put('burn', .7, 1.0, (rec('water-sizzle'), .6, 0), (rec('fire-whoosh'), .5, 0))
put('sneeze', .85, 1.0, (pitch(rec('sneeze-person'), 1.15), .9, 0))
put('spill', .7, .8, (rec('bag-drop'), .6, 0), (pitch(rec('burp-person'), 1.3), .6, .0))
put('load', .6, 1.0, (rec('suck-in'), .8, 0), (pitch(rec('rise-breath'), 1.1), .4, 0))
put('full', .55, .35, (pitch(rec('hiccup-person'), 1.2), .8, 0))
put('layer', .7, .5, (rec('paper-crumple'), .6, 0), (rec('crisp_packet-rustle'), .5, 0))
put('shut', .7, .4, (rec('shield-block'), .5, 0), (rec('step-leaves'), .8, 0))
put('heal', .5, .7, (pitch(rec('note-kalimba'), 1.0), .6, 0), (pitch(rec('note-kalimba'), 1.33), .6, .09))
put('gold', .35, .5, (pitch(rec('note-glass_clink'), .9), .5, 0))
# voices; the game changes their height for each face
put('gasp', .6, .7, (rec('gasp-breath'), .9, 0))
put('laugh', .7, 1.5, (rec('laugh-person'), .9, 0))
put('scream', .7, 1.0, (rec('scream-person'), .9, 0))
put('cough', .6, .7, (rec('cough-person'), .9, 0))
put('sigh', .55, 1.3, (rec('sigh-person'), .9, 0))
put('burp', .7, .8, (rec('burp-person'), .9, 0))
put('yawn', .55, 1.6, (rec('yawn-person'), .9, 0))
put('kiss', .6, .5, (rec('kiss-lips'), .9, 0))
put('squeak', .5, .5, (rec('toy-squeak'), .9, 0))
# pages, wins
put('tap', .5, .2, (rec('pop-soft'), .8, 0))
put('peel', .5, .4, (rec('tape-peel'), .7, 0))
put('sticker', .5, .3, (rec('stamp-press'), .7, 0), (rec('pop-soft'), .4, 0))
put('cheer', .65, 3.2, (rec('crowd-cheer'), .8, 0), (rec('applause-audience'), .4, .2), (rec('party_popper-pop'), .8, 0))
put('boo', .45, 2.0, (rec('crowd-boo'), .8, 0))
put('ding', .5, .9, (rec('bell-desk'), .7, 0))

names = list(S)
with open(OUT + 'sounds.bin', 'wb') as f:
    f.write(struct.pack('>i', len(names)))
    for n in names:
        f.write(struct.pack('>i', len(n)) + n.encode() + struct.pack('>i', len(S[n])))
    for n in names:
        f.write((np.clip(S[n], -1, 1) * 32767).astype('<i2').tobytes())
open(OUT + 'sound-credits.txt', 'w').write('Sounds: cut from recordings of @storytype/sounds-earshot 1.6.1 (npm), whose maker lists the source and license of each:\n' + '\n'.join(sorted(used)) + '\n')
print(len(names), 'sounds', round(os.path.getsize(OUT + 'sounds.bin') / 1e6, 2), 'MB')
