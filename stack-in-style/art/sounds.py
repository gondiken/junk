"""Makes assets/sounds from recordings: sounds.py <earshot files folder> <out>. Needs ffmpeg and numpy."""
import sys, subprocess, wave, os, re
import numpy as np
SRC, OUT = sys.argv[1:3]; R = 44100
os.makedirs(OUT, exist_ok=True); used = []
def rec(name):
    used.append(name)
    b = subprocess.run(['ffmpeg', '-v', 'error', '-i', f'{SRC}/{name}.mp3', '-ac', '1', '-ar', str(R), '-f', 'f32le', '-'], capture_output=True, check=True).stdout
    a = np.frombuffer(b, np.float32).copy(); k = np.nonzero(np.abs(a) > 0.03 * np.abs(a).max())[0][0]; a = a[max(0, k - 40):]; return a / np.abs(a).max()
def pitch(a, k): n = int(len(a) / k); return np.interp(np.arange(n) * k, np.arange(len(a)), a).astype(np.float32)
def cut(a, sec, fade=.08):
    a = a[:int(sec * R)].copy(); n = min(len(a), int(fade * R)); a[-n:] *= np.linspace(1, 0, n) ** 1.5; return a
def mix(*parts):
    n = max(len(a) + int(s * R) for a, g, s in parts); o = np.zeros(n, np.float32)
    for a, g, s in parts: i = int(s * R); o[i:i + len(a)] += a * g
    return o
def low(a, hz):
    f = np.fft.rfft(a); x = np.fft.rfftfreq(len(a), 1 / R); return np.fft.irfft(f / (1 + (x / hz) ** 4) ** .5, len(a)).astype(np.float32)
def key(a):
    """The note a recording sounds, by how well it repeats itself."""
    b = a[int(.04 * R):int(.04 * R) + 16384]; b = b * np.hanning(len(b)); s = np.abs(np.fft.rfft(b, 1 << 18)); f = np.fft.rfftfreq(1 << 18, 1 / R); best = None
    for m in np.arange(28, 90, .05):
        h = 440 * 2 ** ((m - 69) / 12); v = sum(s[int(round(h * k * (1 << 18) / R))] / k ** .5 for k in (1, 2, 3, 4) if h * k < R / 2)
        if best is None or v > best[0]: best = (v, m)
    return best[1]
def save(name, a, peak=.9):
    a = a / np.abs(a).max() * peak
    with wave.open(f'{OUT}/{name}.wav', 'wb') as w: w.setnchannels(1); w.setsampwidth(2); w.setframerate(R); w.writeframes((a * 32767).astype('<i2').tobytes())
    print(f'{name:9s} {len(a) / R:.2f}s')
def tuned(name, src, want, sec, fade):
    a = rec(src); k = key(a); print(src, 'sounds', round(k, 1)); save(name, cut(pitch(a, 2 ** ((want - k) / 12)), sec, fade))
hollow, soft, thump, book, sack, card = rec('knock-hollow'), rec('knock-soft'), rec('thump-soft'), rec('thump-book'), rec('drop-sack'), rec('paper-card')
# Papier-mache is a hollow, dry shell: a light box knock with a little paper in it.
save('knock_a', cut(mix((low(hollow, 2600), 1, 0), (card, .25, 0)), .32)); save('knock_b', cut(mix((pitch(low(soft, 2400), .9), 1, 0), (pitch(card, 1.2), .22, .004)), .3)); save('knock_c', cut(mix((pitch(low(hollow, 2200), .84), 1, 0), (low(thump, 900), .5, 0)), .36))
save('base', cut(mix((low(rec('land-wood'), 1800), 1, 0), (low(thump, 700), .7, 0)), .4)); save('fell', cut(mix((sack, 1, 0), (book, .7, .02), (cut(rec('paper-crumple'), .5, .3), .35, .05), (pitch(hollow, .8), .5, .16)), .9, .3))
save('tap', cut(rec('tap-knuckle'), .2)); save('touch', cut(rec('tap-fingertip'), .12, .05)); save('pick', cut(rec('swipe-paper'), .3, .15)); save('turn', cut(mix((rec('flick-paper'), 1, 0), (pitch(soft, 1.5), .3, .02)), .25))
save('no', cut(mix((low(rec('knock-double'), 1500), 1, 0)), .4)); save('go', cut(rec('pop-mouth'), .2)); save('sheet', cut(rec('curtain-draw'), .6, .25)); save('spring', cut(rec('jump-spring'), .45, .2)); save('stick', cut(rec('velcro-rip'), .28, .12)); save('prick', cut(rec('balloon-burst'), .18, .1)); save('steps', cut(rec('fingers-drumming'), .5, .2)); save('paint', cut(rec('spray_can-spray'), .4, .2)); save('sit', cut(rec('sofa-sit'), .4, .2)); save('cheer', cut(rec('crowd-cheer'), 2.2, 1.1)); save('party', cut(rec('party_popper-pop'), .6, .3))
save('snore', cut(low(rec('snore-person'), 1800), 1.1, .4), .5); save('gasp', cut(rec('gasp-breath'), .4, .2))
for n, s, l in (('v_elephant', 'elephant-trumpet', 1.0), ('v_pig', 'pig-oink', .7), ('v_bear', 'bear-growl', .8), ('v_cat', 'cat-meow', .8), ('v_dachs', 'dog-small', .5), ('v_frog', 'frog-croak', .5), ('v_hen', 'chicken-cluck', .6), ('v_monkey', 'monkey-screech', .7), ('v_camel', 'donkey-bray', .9), ('v_toy', 'toy-squeak', .5), ('v_penguin', 'duck-quack', .5)): save(n, cut(rec(s), l, .15))
tuned('marimba', 'note-marimba', 60, .9, .4); tuned('steel', 'note-steel_drum', 60, 1.2, .6); tuned('guitar', 'note-nylon_guitar', 60, 1.4, .7); tuned('keys', 'note-electric_piano', 60, 1.8, .8); tuned('bass', 'note-round_bass', 36, .9, .3); tuned('pizz', 'note-pizzicato', 60, .7, .3); tuned('bell', 'note-hand_bell', 72, 1.6, .8)
save('kick', cut(rec('kick-soft'), .3, .15)); save('clap', cut(rec('clap-group'), .25, .12)); save('hat', cut(rec('shaker-tick'), .1, .05)); save('conga', cut(rec('conga-open'), .35, .2)); save('slap', cut(rec('conga-muted'), .2, .1))
with open(os.path.dirname(OUT.rstrip('/')) + '/sound-license.txt', 'w') as f:
    f.write('The sounds of Stack in Style were made by art/sounds.py from earshot by Leon Lin (MIT, https://github.com/Leonxlnx/earshot), as published in the npm\npackage @storytype/sounds-earshot. The tunes were written for this game.\n\nFiles used: ' + ', '.join(sorted(set(used))) + '\n\nPublic domain (CC0) recordings behind those files:\n\n')
    ids = {u.replace('-', '/', 1) for u in used}
    for l in open(SRC + '/CREDITS-RECORDINGS.md'):
        if l.startswith('- ') and ids & set(re.findall(r'`([^`]+)`', l)): f.write(l.rsplit(': `', 1)[0] + '\n')
    f.write('\n' + open(SRC + '/LICENSE-EARSHOT.md').read().split('## The earshot licence')[1].strip() + '\n')
