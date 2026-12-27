"""Cuts the game's sounds from the recordings of earshot: python3 art/sounds.py <folder with the mp3 files of npm @storytype/sounds-earshot 1.6.1>
Writes assets/sounds.bin (names, lengths, then 16-bit mono at 32 kHz) and assets/sound-credits.txt."""
import sys, subprocess, struct, re, os
import numpy as np
from concurrent.futures import ThreadPoolExecutor
SRC = sys.argv[1]; R = 32000; used = set()
def rec(n):
    b = subprocess.run(['ffmpeg', '-v', 'error', '-i', f'{SRC}/{n}.mp3', '-ac', '1', '-ar', str(R), '-f', 'f32le', '-'], capture_output=True, check=True).stdout; used.add(n); return np.frombuffer(b, np.float32).copy()
def on(n, th=.03, pre=.002): a = rec(n); i = int(np.argmax(np.abs(a) > th * np.abs(a).max() + 1e-4)); return a[max(0, i - int(pre * R)):]
def pitch(a, r): x = np.arange(0, len(a) - 1, r); return np.interp(x, np.arange(len(a)), a).astype(np.float32)
def fade(a, out=.02, length=None):
    a = a[:int(length * R)] if length else a; a = a.copy(); n = min(len(a), int(out * R)); a[-n:] *= np.linspace(1, 0, n) ** 2; return a
def level(a, p): return a / np.abs(a).max() * p
def mix(*xs):
    o = np.zeros(max(int(t * R) + len(a) for a, t in xs), np.float32)
    for a, t in xs: o[int(t * R):int(t * R) + len(a)] += a
    return o
def stones(n, t0, dt, src, up=0., lv=.5, seed=1):
    """Many small stones, one after another."""
    r = np.random.default_rng(seed); q = []; t = t0
    for i in range(n): q.append((level(pitch(src[r.integers(len(src))], r.uniform(.85, 1.25) * (1 + up * i / n)), lv * r.uniform(.4, 1)), t)); t += dt * r.uniform(.4, 1.6)
    return mix(*q)
chalk = [fade(on('tap-soft'), .03, .08), fade(on('tick-wood'), .03, .08), fade(on('pen-click'), .03, .06)]
S = {}
# chalk on the board: short pieces of a real stroke, one after another while the finger moves
mk = rec('pencil-write'); wb = rec('marker-whiteboard')
def piece(a, t, l): i = int(t * R); q = a[i:i + int(l * R)].copy(); n = int(.012 * R); q[:n] *= np.linspace(0, 1, n); q[-n:] *= np.linspace(1, 0, n); return q
def loud(a, l):
    e = np.convolve(np.abs(a), np.ones(int(l * R)) / int(l * R), 'valid'); return np.argsort(-e)
def pieces(a, l, k):
    o = []; e = np.convolve(np.abs(a), np.ones(int(l * R)) / int(l * R), 'valid').copy()
    for _ in range(k): i = int(np.argmax(e)); o.append(i / R); e[max(0, i - int(l * R)):i + int(l * R)] = 0
    return o
for k, t in enumerate(pieces(mk, .13, 4)): S[f'chalk{k}'] = level(piece(mk, t, .13), .6)
rb = rec('swipe-cloth'); bs = rec('broom-sweep')
for k, t in enumerate(pieces(bs, .16, 3)): S[f'rub{k}'] = level(piece(bs, t, .16), .5)
S['step_a'] = level(fade(on('tap-knuckle'), .04, .10), .5); S['step_b'] = level(fade(pitch(on('tap-table'), 1.2), .04, .10), .5)
S['hop'] = level(fade(on('swish-soft', .1), .08, .3), .5); S['land'] = level(fade(on('land-soft'), .06, .25), .6)
S['spring'] = level(fade(on('jump-spring'), .1, .6), .7); S['rush'] = level(fade(on('whoosh_fast-crisp', .1), .1, .5), .65); S['whee'] = level(fade(on('slide-paper'), .1, .5), .5)
S['got'] = level(fade(on('pop-soft'), .05, .15), .5); S['part'] = level(fade(mix((level(on('erase', .1) if os.path.exists(f'{SRC}/erase.mp3') else on('swipe-cloth', .1), .6), 0), (level(on('pop-bubble'), .5), .06)), .1, .5), .75)
S['gone'] = level(fade(mix((level(on('blow-puff'), .6), 0), (level(on('sparkle-burst'), .25), .05)), .3, 1.0), .75)
S['hit'] = level(fade(mix((level(on('hit-slap') if os.path.exists(f'{SRC}/hit-slap.mp3') else on('hit-punch'), .8), 0), (level(on('ui_pop-fall'), .3), .05)), .1, .5), .9)
S['fell'] = level(fade(mix((level(on('downlifter-synth_fall'), .22), 0), (level(on('splash-plunge'), .6), .15)), .3, 1.1), .8)
S['back'] = level(fade(mix((level(mk[int(pieces(mk, .3, 1)[0] * R):][:int(.45 * R)], .5), 0), (level(on('ui_pop-boop'), .4), .35)), .1, .6), .6)
S['growl'] = level(fade(on('bear-growl'), .15, .7), .7); S['caw'] = level(fade(pitch(on('parrot-squawk'), .85), .1, .6), .6); S['yelp'] = level(fade(on('puppy-whimper'), .1, .5), .5); S['creak'] = level(fade(on('door-creak'), .15, .7), .6)
S['bonk'] = level(fade(mix((level(on('knock-hollow'), .8), 0), (level(on('hit-wood'), .4), .005)), .06, .3), .85)
S['tick'] = level(fade(on('tick-wood'), .04, .12), .6); S['tock'] = level(fade(on('tock-wood'), .04, .14), .6)
S['stab'] = level(fade(mix((level(on('arrow-hit'), .7), 0), (level(on('hit-wood'), .5), 0)), .1, .4), .85); S['splash'] = level(fade(on('splash-small'), .2, .8), .7); S['drip'] = level(fade(on('water-plop'), .06, .3), .6)
S['gate'] = level(fade(mix((level(on('slide-panel'), .5), 0), (level(on('note-glockenspiel'), .3), .1)), .3, 1.0), .7)
S['no'] = level(fade(on('knock-soft'), .05, .2), .5); S['stomp'] = level(fade(on('impact-deep'), .3, .9), .9); S['big'] = level(fade(mix((level(on('stab-chord') if False else on('gong-hit'), .5), 0), (level(on('sparkle-magic'), .3), .05)), .5, 2.2), .85)
S['trumpet'] = level(fade(on('elephant-trumpet'), .2, 1.2), .75); S['clang'] = level(fade(on('note-grand_piano'), .3, 1.0), .7); S['whale'] = level(fade(pitch(on('brass-low'), .8), .3, 1.4), .7); S['hiss'] = level(fade(on('snake-rattle'), .15, .8), .6)
S['wipe'] = level(fade(on('swipe-velvet' ), .1, .5), .6); S['tap'] = level(fade(on('tap-table'), .04, .1), .55); S['yes'] = level(fade(mix((level(on('note-glockenspiel'), .5), 0), (level(on('tap-table'), .3), 0)), .2, .7), .6); S['crumble'] = level(fade(on('step-gravel'), .1, .35), .5); S['dizzy'] = level(fade(on('note-wind_chime') , .3, 1.4), .5); S['cheer'] = level(fade(on('win-chip') if False else on('clap-hands'), .1, .4), .5)
# instruments: name, recording, seconds, the note it was recorded at is measured below
def note(a):
    x = a[int(.03 * R):int(.03 * R) + 16384]; x = x * np.hanning(len(x)); f = np.abs(np.fft.rfft(x, 131072)); hz = np.arange(len(f)) * R / 131072; best = (0, 0)
    for k in range(28, 97):
        for c in (-.3, -.15, 0, .15, .3):
            h = 440 * 2 ** ((k + c - 69) / 12); s = sum(np.log1p(300 * f[max(0, int((h * m * .994) * 131072 / R)):int(h * m * 1.006 * 131072 / R) + 2].max() / f.max()) / m ** .6 for m in (1, 2, 3, 4) if h * m < R / 2 - 200); best = max(best, (s, k + c))
    return best[1]
for n, f, l in (('bass', 'note-round_bass', .9), ('pbass', 'note-pluck_bass', .8), ('reese', 'note-reese_bass', .9), ('piano', 'note-grand_piano', 1.5), ('epiano', 'note-electric_piano', 1.4), ('glock', 'note-glockenspiel', 1.2), ('xylo', 'note-xylophone', .6), ('marimba', 'note-marimba', .8), ('kalimba', 'note-kalimba', 1.2), ('vibes', 'note-vibraphone', 1.4), ('nylon', 'note-nylon_guitar', 1.3), ('muted', 'note-muted_guitar', .4), ('square', 'note-square_lead', .8), ('saw', 'note-saw_lead', .8), ('steel', 'note-steel_drum', 1.0), ('box', 'note-music_box', 1.3), ('pizz', 'note-pizzicato', .5), ('celesta', 'note-celesta', 1.3), ('banjo', 'note-banjo', .8), ('warm', 'note-warm_keys', 1.5), ('reed', 'note-reed_piano', 1.2)):
    S[n] = level(fade(on(f, .02, .001), .25, l), .8)
for n, f, l in (('kick', 'kick-deep', .4), ('kick2', 'kick-electro', .35), ('snare', 'snare-tight', .3), ('snare2', 'snare-fat', .35), ('clap', 'clap-electro', .3), ('hat', 'hat-closed', .12), ('hat2', 'hat-electro', .12), ('open', 'hat-open', .35), ('frame', 'frame_drum-deep', .6), ('dar', 'darbuka-hit', .3), ('conga', 'conga-open', .4), ('cmute', 'conga-muted', .2), ('cajon', 'cajon-bass', .4), ('shake', 'shaker-tick', .12), ('tamb', 'tambourine-hit', .25), ('clave', 'clave-click', .15), ('tom', 'tom-low' if os.path.exists(f'{SRC}/tom-low.mp3') else 'tom-floor', .5), ('crash', 'crash-bright', 1.6), ('riser', 'riser-air', None), ('rim', 'rim-click', .12), ('snap', 'snap-finger', .2), ('ride', 'ride-ping', .4)):
    S[n] = level(fade(on(f, .02, .001), .04 if l else .1, l), .85)
if __name__ == '__main__':
    keys = {n: note(S[n]) for n in ('bass', 'pbass', 'reese', 'piano', 'epiano', 'glock', 'xylo', 'marimba', 'kalimba', 'vibes', 'nylon', 'muted', 'square', 'saw', 'steel', 'box', 'pizz', 'celesta', 'banjo', 'warm', 'reed', 'yes')}
    with open('assets/sounds.bin', 'wb') as f:
        f.write(struct.pack('>i', len(S)))
        for n, a in S.items(): b = n.encode(); d = (np.clip(a, -1, 1) * 32767).astype('<i2'); f.write(struct.pack('>i', len(b)) + b + struct.pack('>if', len(d), keys.get(n, 60)) + d.tobytes())
    root = SRC; 
    while not os.path.exists(f'{root}/CREDITS-RECORDINGS.md'): root = os.path.dirname(root)
    rows = []
    for l in open(f'{root}/CREDITS-RECORDINGS.md', encoding='utf8'):
        if l.startswith('- '):
            k = [u for u in used if f'`{u.split("-", 1)[0]}/{u.split("-", 1)[1]}`' in l]
            if k: rows.append(re.sub(r': `.*', '', l.strip()) + ' -> ' + ', '.join(sorted(k)))
    lic = open(f'{root}/LICENSE-EARSHOT.md', encoding='utf8').read(); lic = lic[lic.index('MIT License'):]
    open('assets/sound-credits.txt', 'w', encoding='utf8').write('SOUNDS OF DRAW IN STYLE\n\nMade by art/sounds.py from sounds of "earshot" by Leon Lin (https://github.com/Leonxlnx/earshot, MIT licence below), as published in the\nnpm package @storytype/sounds-earshot 1.6.1. The tunes were written for this game.\n\nUsed: ' + ', '.join(sorted(used)) + '\n\nThose made from recordings go back to these, in the public domain (CC0 1.0 or an explicit dedication):\n\n' + '\n'.join(rows) + '\n\nLETTERING\n\nLondrina Solid by Marcelo Magalhaes, SIL Open Font License 1.1 (art/fonts/Londrina-OFL.txt).\n\n' + lic)
    print({k: round(len(a) / R, 2) for k, a in S.items()}); print(keys, len(rows), os.path.getsize('assets/sounds.bin'))
