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
glass = [fade(on('tick-glass'), .03, .12), fade(on('glass-tap'), .05, .16), fade(on('tap-glass'), .04, .12)]; tile = [fade(on('step-tile'), .04, .10), fade(on('tick-key'), .03, .08), fade(on('chips-stack'), .04, .10)]
S = {}
S['throw'] = level(fade(mix((level(on('swish-fast'), .5), 0), (level(on('fire-whoosh', .1), .55), 0)), .15, .42), .6)
S['bounce'] = level(fade(mix((level(on('note-glass_pluck'), .6), 0), (level(on('glass-clink'), .35), 0)), .3, .8), .75)
S['hit'] = level(fade(mix((level(on('hit-wood'), .45), 0), (level(glass[1], .5), .004), (stones(6, .02, .022, glass, .4, .5), 0)), .06), .75)
S['free'] = level(fade(mix((stones(26, 0, .021, glass + tile, .9, .5, 3), 0), (level(on('sparkle-burst'), .22), .12)), .3, 1.1), .7)
S['back'] = level(fade(mix((level(on('tap-soft'), .5), 0), (level(on('match-light'), .22), .01)), .08, .25), .45)
S['hurt'] = level(fade(mix((level(on('hit-punch'), .8), 0), (level(on('plate-break'), .45), .01), (stones(9, .08, .04, tile, -.3, .5, 5), 0)), .2, .9), .9)
S['lamp'] = level(fade(mix((level(on('gas_stove-ignite', .1), .6), 0), (level(on('note-hand_bell'), .3), .03)), .3, .9), .6)
S['clang'] = level(fade(mix((level(on('knock-hollow'), .5), 0), (level(tile[0], .5), 0)), .05, .2), .5)
S['steal'] = level(fade(mix((level(on('whip-swish'), .6), 0), (level(on('ui_pop-boop'), .4), .08)), .1, .5), .7)
S['hop'] = level(fade(on('whoosh-cloth', .1), .08, .4), .55); S['shard'] = level(fade(mix((level(on('swish-flick'), .6), 0), (level(tile[2], .4), 0)), .06, .3), .55)
S['door'] = level(fade(mix((level(on('slide-panel'), .5), 0), (level(on('impact-deep'), .6), .35), (stones(10, .3, .03, tile, 0, .3), 0)), .4, 1.4), .8)
S['fall'] = level(fade(mix((level(on('break-glass'), .4), 0), (level(on('plate-break'), .5), .05), (stones(34, .1, .03, tile, -.5, .5, 9), 0)), .5, 1.7), .8)
S['step_a'] = level(fade(on('step-tile'), .04, .13), .5); S['step_b'] = level(fade(pitch(on('step-stone'), 1.15), .04, .13), .5)
S['bell'] = level(fade(on('note-hand_bell'), .4, 1.2), .6); S['toll'] = level(fade(on('note-church_bell'), .9, 2.4), .85)
S['slam'] = level(fade(mix((level(on('impact-deep'), .9), 0), (level(on('break-rock'), .6), .01), (stones(14, .06, .035, tile, -.4, .4, 2), 0)), .5, 1.5), .95)
S['guard'] = level(fade(on('shield-block'), .2, .7), .75); S['out'] = level(fade(on('blow-puff'), .1, .4), .5); S['turn'] = level(fade(on('ratchet-wrench'), .06, .28), .5)
S['break'] = level(fade(mix((level(on('break-rock'), .8), 0), (stones(16, .05, .03, tile, -.3, .5, 4), 0)), .3, 1.1), .8); S['hover'] = level(fade(on('whoosh_big-deep', .15), .2, .8), .6)
S['plate'] = level(fade(on('click-thock'), .06, .25), .7); S['rise'] = level(fade(mix((level(on('step-gravel'), .5), 0), (stones(12, .02, .04, tile, .3, .4, 7), 0)), .15, .7), .55)
S['net'] = level(fade(on('whoosh-rope', .1), .15, .6), .7); S['dash'] = level(fade(on('whoosh-heavy', .1), .15, .6), .7); S['big'] = level(fade(mix((level(on('gong-hit'), .5), 0), (stones(60, .1, .022, glass + tile, 1.2, .5, 8), 0), (level(on('sparkle-magic'), .3), .5)), .8, 2.6), .85)
S['tap'] = level(fade(mix((level(tile[1], .5), 0), (level(glass[0], .3), 0)), .03, .1), .5); S['steps'] = level(fade(on('rumble-quake', .1), .5, 1.6), .6)
# instruments: name, recording, seconds, the note it was recorded at is measured below
def note(a):
    x = a[int(.03 * R):int(.03 * R) + 16384]; x = x * np.hanning(len(x)); f = np.abs(np.fft.rfft(x, 131072)); hz = np.arange(len(f)) * R / 131072; best = (0, 0)
    for k in range(28, 97):
        for c in (-.3, -.15, 0, .15, .3):
            h = 440 * 2 ** ((k + c - 69) / 12); s = sum(np.log1p(300 * f[max(0, int((h * m * .994) * 131072 / R)):int(h * m * 1.006 * 131072 / R) + 2].max() / f.max()) / m ** .6 for m in (1, 2, 3, 4) if h * m < R / 2 - 200); best = max(best, (s, k + c))
    return best[1]
for n, f, l in (('bass', 'note-pluck_bass', .8), ('reese', 'note-reese_bass', .9), ('sub', 'note-sub_bass', .8), ('marimba', 'note-marimba', .8), ('kalimba', 'note-kalimba', 1.2), ('koto', 'note-koto', 1.3), ('glassy', 'note-glass_pluck', 1.2), ('pluck', 'note-soft_pluck', .8), ('muted', 'note-muted_pluck', .4), ('fm', 'note-fm_keys', 1.4), ('steel', 'note-steel_drum', 1.0), ('dulci', 'note-dulcimer', 1.3), ('handpan', 'note-handpan', 1.6), ('saw', 'note-saw_lead', .8), ('celesta', 'note-celesta', 1.3), ('pizz', 'note-pizzicato', .5)):
    S[n] = level(fade(on(f, .02, .001), .25, l), .8)
for n, f, l in (('kick', 'kick-deep', .4), ('kick2', 'kick-electro', .35), ('snare', 'snare-tight', .3), ('snare2', 'snare-fat', .35), ('clap', 'clap-electro', .3), ('hat', 'hat-closed', .12), ('hat2', 'hat-electro', .12), ('open', 'hat-open', .35), ('frame', 'frame_drum-deep', .6), ('dar', 'darbuka-hit', .3), ('conga', 'conga-open', .4), ('cmute', 'conga-muted', .2), ('cajon', 'cajon-bass', .4), ('shake', 'shaker-tick', .12), ('tamb', 'tambourine-hit', .25), ('clave', 'clave-click', .15), ('tom', 'tom-low' if os.path.exists(f'{SRC}/tom-low.mp3') else 'tom-floor', .5), ('crash', 'crash-bright', 1.6), ('riser', 'riser-air', None), ('rim', 'rim-click', .12)):
    S[n] = level(fade(on(f, .02, .001), .04 if l else .1, l), .85)
if __name__ == '__main__':
    keys = {n: note(S[n]) for n in ('bass', 'reese', 'sub', 'marimba', 'kalimba', 'koto', 'glassy', 'pluck', 'muted', 'fm', 'steel', 'dulci', 'handpan', 'saw', 'celesta', 'pizz', 'bell', 'bounce', 'toll')}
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
    open('assets/sound-credits.txt', 'w', encoding='utf8').write('SOUNDS OF SHINE IN STYLE\n\nMade by art/sounds.py from sounds of "earshot" by Leon Lin (https://github.com/Leonxlnx/earshot, MIT licence below), as published in the\nnpm package @storytype/sounds-earshot 1.6.1. The tunes were written for this game.\n\nUsed: ' + ', '.join(sorted(used)) + '\n\nThose made from recordings go back to these, in the public domain (CC0 1.0 or an explicit dedication):\n\n' + '\n'.join(rows) + '\n\nLETTERING\n\nLilita One by Juan Montoreano, SIL Open Font License 1.1 (art/fonts/OFL.txt).\n\n' + lic)
    print({k: round(len(a) / R, 2) for k, a in S.items()}); print(keys, len(rows), os.path.getsize('assets/sounds.bin'))
