"""Cuts the recordings to length and writes the tunes: python3 tools/sounds.py <folder of earshot mp3 files>."""
import os, subprocess, struct, sys
import numpy as np

SRC, RATE = sys.argv[1], 32000
OUT = os.path.join(os.path.dirname(os.path.abspath(__file__)), '..', 'assets')


def load(n, speed=1.0, start=None, length=None, fade=.03):
    r = subprocess.run(['ffmpeg', '-v', 'error', '-i', f'{SRC}/{n}.mp3', '-f', 's16le', '-ac', '1', '-ar', str(int(RATE / speed)), '-'], capture_output=True, check=True)
    x = np.frombuffer(r.stdout, np.int16).astype(np.float64) / 32768
    if start is None:
        # Begins at the first real sound: a tap must be heard at once.
        start = np.argmax(np.abs(x) > np.abs(x).max() * .06) / RATE - .0015
    x = x[int(max(0, start) * RATE):]
    if length: x = x[:int(length * RATE)]
    k = min(len(x), int(fade * RATE))
    x[-k:] *= np.linspace(1, 0, k) ** 1.5
    return x / np.abs(x).max()


def mix(*parts):
    n = max(int(at * RATE) + len(x) for x, g, at in parts)
    o = np.zeros(n)
    for x, g, at in parts: o[int(at * RATE):int(at * RATE) + len(x)] += x * g
    return o / np.abs(o).max()


FX = {
    'flip': lambda: mix((load('lock-latch', 1.1, length=.2), .8, 0), (load('click-thock', 1.0), .9, 0), (load('tick-metal', .5, length=.3, fade=.2), .22, .012)),
    'locked': lambda: mix((load('tap-knuckle', 1.4), .8, 0), (load('tick-key', .8), .7, 0), (load('tick-key', .7), .6, .07)),
    'key': lambda: mix(*[(load('ratchet-wrench', .8, .43 + .02 * i, .05), .6 + .05 * i, i * .055) for i in range(6)], (load('clock-mechanical', .9), .8, .02)),
    'ratchet': lambda: mix((load('tick-key', .75), .8, 0), (load('ratchet-wrench', .7, .43, .04), .5, 0)),
    'whistle': lambda: load('train-horn', 1.7, length=.75, fade=.25),
    'wheel': lambda: mix((load('clock-tick', 1.5, length=.1), .8, 0), (load('click-tink', .55), .25, 0)),
    'wheel2': lambda: mix((load('clock-tick', 1.3, length=.1), .8, 0), (load('click-tink', .48), .22, 0)),
    'crash': lambda: mix((load('can-drop', 1.1), 1, 0), (load('pot-clang', 1.35), .6, .03), (load('metal-drop', 1.5), .5, .1)),
    'crash2': lambda: mix((load('cutlery-plate', 1.0), .5, .05), (load('coins-handful', 1.1), .5, .16), (load('can-drop', 1.5), .5, .3)),
    'bump': lambda: mix((load('step-metal', 1.6, length=.3), 1, 0), (load('click-thock', .8), .5, 0)),
    'spring': lambda: load('jump-spring', 1.5, length=.4, fade=.2),
    'couple': lambda: mix((load('lock-latch', .85), 1, 0), (load('hit-metal', 2.0, length=.35, fade=.25), .6, .015), (load('lock-latch', 1.2), .6, .11)),
    'gate': lambda: mix((load('toggle-latch', 1.1, .13), .8, 0), (load('tick-key', .9), .5, .08)),
    'bell': lambda: load('bell-desk', .9, length=1.7, fade=1.0),
    'stamp': lambda: mix((load('stamp-press'), .9, 0), (load('click-thock', .7), .8, 0)),
    'slide': lambda: load('slide-panel', 1.0),
    'prize': lambda: mix(*[(load('note-glockenspiel', 2 ** (s / 12), length=1.4, fade=1.0), .6, .09 * i) for i, s in enumerate((0, 4, 7, 12))]),
    'won': lambda: mix(*[(load('note-music_box', 2 ** (s / 12), length=1.5, fade=1.0), .6, t) for s, t in ((0, 0), (0, .14), (4, .28), (7, .42), (4, .63), (12, .77))], (load('note-triangle', 1, length=1.4, fade=1.2), .2, .77)),
}
# Name, recording, its note (MIDI), length.
BAND = [('box', 'note-music_box', 84, 1.5), ('glock', 'note-glockenspiel', 84, 1.6), ('xylo', 'note-xylophone', 84, .4), ('celesta', 'note-celesta', 72, 1.5),
        ('marimba', 'note-marimba', 72, .8), ('pizz', 'note-pizzicato', 72, .45), ('bass', 'note-upright_bass', None, .8), ('kalimba', 'note-kalimba', 72, 1.0),
        ('block', 'note-wood_block', 60, .2), ('tri', 'note-triangle', 60, 1.0), ('brush', 'snare-brush', 60, .2)]


def pitch(x):
    x = x[int(.05 * RATE):int(.45 * RATE)]
    c = np.correlate(x, x, 'full')[len(x) - 1:]
    a, b = RATE // 1200, RATE // 45
    k = a + np.argmax(c[a:b])
    return 69 + 12 * np.log2(RATE / k / 440)


STEP = [7, 8, 9, 10, 11, 12, 13, 14, 16, 17, 19, 21, 23, 25, 28, 31, 34, 37, 41, 45, 50, 55, 60, 66, 73, 80, 88, 97, 107, 118, 130, 143, 157, 173, 190, 209, 230, 253, 279, 307, 337, 371, 408, 449, 494, 544, 598, 658, 724, 796, 876, 963, 1060, 1166, 1282, 1411, 1552, 1707, 1878, 2066, 2272, 2499, 2749, 3024, 3327, 3660, 4026, 4428, 4871, 5358, 5894, 6484, 7132, 7845, 8630, 9493, 10442, 11487, 12635, 13899, 15289, 16818, 18500, 20350, 22385, 24623, 27086, 29794, 32767]


def pack(x):
    """Four bits a sample (IMA ADPCM)."""
    v = i = 0
    out = bytearray((len(x) + 1) // 2)
    for k, s in enumerate(np.clip(x * 30000, -32768, 32767).astype(int).tolist()):
        step, d, c = STEP[i], s - v, 0
        if d < 0: c, d = 8, -d
        q = step >> 3
        if d >= step: c |= 4; d -= step; q += step
        if d >= step >> 1: c |= 2; d -= step >> 1; q += step >> 1
        if d >= step >> 2: c |= 1; q += step >> 2
        v = max(-32768, min(32767, v - q if c & 8 else v + q))
        i = max(0, min(88, i + (-1 if not c & 4 else ((c & 3) + 1) * 2)))
        out[k // 2] |= c << (4 * (k & 1))
    return bytes(out)


# ---- Tunes: bars of "degree length" pairs in eighths; ' raises and , lowers by an octave, r rests; chords per bar --------

MAJOR, DORIAN, MINOR, LYDIAN = (0, 2, 4, 5, 7, 9, 11), (0, 2, 3, 5, 7, 9, 10), (0, 2, 3, 5, 7, 8, 10), (0, 2, 4, 6, 7, 9, 11)
TUNES = [
    # name, tempo (quarters a minute), quarters in a bar, key, scale, feel, lead instruments, A, B, chords A, chords B
    ('meadow', 126, 2, 67, MAJOR, 'polka', ('box', 'xylo', 'glock'),
     '5 1 3 1 1\' 1 7 1|6 1 5 1 3 2|4 1 6 1 5 1 3 1|2 3 r 1|5 1 3 1 1\' 1 7 1|6 1 1\' 1 5 2|4 1 2 1 5, 1 7, 1|1 3 r 1',
     '6 2 4 1 6 1|1\' 1 7 1 6 2|5 2 3 1 5 1|1\' 1 7 1 5 2|4 1 5 1 6 1 4 1|3 1 4 1 5 1 3 1|2 1 3 1 4 1 2 1|5 4', 'I I IV V I I V I', 'IV IV I I IV I II V'),
    ('harbour', 108, 3, 65, MAJOR, 'waltz', ('marimba', 'box', 'xylo'),
     '5, 1 1 2 2 1 3 2|5 3 3 3|4 2 3 1 2 2 1 1|2 6|5, 1 1 2 2 1 3 2|5 3 6 3|5 2 4 1 2 2 7, 1|1 6',
     '6 3 5 3|4 2 5 1 6 3|5 3 3 3|1 6|6 3 5 3|4 2 3 1 2 3|3 2 2 1 6, 2 7, 1|2 6', 'I I IV V I I V I', 'IV IV I I IV II II V'),
    ('alps', 116, 3, 67, MAJOR, 'waltz', ('glock', 'box', 'xylo'),
     '1 2 3 2 5 2|1\' 4 5 2|6 2 5 2 3 2|2 6|2 2 4 2 5 2|7 4 5 2|4 2 2 2 7, 2|1 6',
     '3\' 2 1\' 2 5 2|3\' 2 1\' 2 5 2|2\' 2 7 2 5 2|2\' 2 7 2 5 2|3\' 2 1\' 2 5 2|6 2 1\' 2 6 2|5 2 7 2 2\' 2|1\' 6', 'I I IV V V V V I', 'I I V V I IV V I'),
    ('city', 138, 2, 65, MAJOR, 'rag', ('xylo', 'pizz', 'box'),
     '3 1 5 2 6 1|5 1 3 2 1 1|2 1 4 2 5 1|4 1 2 3|3 1 5 2 6 1|1\' 1 6 2 5 1|4 1 3 1 2 1 7, 1|1 3 r 1',
     '1\' 1 1\' 2 6 1|1\' 1 6 3|5 1 5 2 3 1|5 1 3 3|2 1 3 1 4 1 3 1|2 1 6 2 4 1|5 1 4 1 3 1 2 1|5 3 r 1', 'I I II V I IV V I', 'IV IV I I II II V V'),
    ('winter', 92, 2, 69, MAJOR, 'gentle', ('celesta', 'glock', 'box'),
     '3 2 5 2|1\' 3 7 1|6 2 4 2|5 4|4 2 6 2|5 3 3 1|2 2 5 2|3 4',
     '6 2 6 1 7 1|1\' 2 6 2|5 2 5 1 6 1|5 2 3 2|4 2 4 1 5 1|3 2 1 2|2 1 3 1 2 1 7, 1|1 4', 'I I IV V IV I V I', 'IV IV I I IV I V I'),
    ('fair', 144, 3, 70, MAJOR, 'waltz', ('xylo', 'glock', 'marimba'),
     '5 2 #4 1 5 1 6 1 5 1|3 4 1 2|4 2 3 1 4 1 5 1 4 1|2 6|7, 2 2 2 4 2|6 2 5 2 4 2|3 2 5 2 7, 2|1 6',
     '1\' 2 7 1 1\' 1 2\' 1 1\' 1|6 6|7 2 6 1 7 1 1\' 1 7 1|5 6|6 2 4 2 6 2|5 2 3 2 5 2|4 2 2 2 7, 2|1 6', 'I I V V V V V I', 'IV IV V I IV I V I'),
    ('night', 100, 2, 69, DORIAN, 'swing', ('marimba', 'celesta', 'pizz'),
     '1 1 3 1 5 2|4 1 3 1 1 2|1 1 3 1 5 1 7 1|6 4|5 1 7 1 1\' 2|7 1 5 1 4 2|3 1 4 1 3 1 7, 1|1 4',
     '1\' 2 7 1 5 1|6 2 4 2|7 2 5 1 4 1|5 2 3 2|6 2 4 1 3 1|4 1 5 1 3 2|2 1 3 1 4 1 7, 1|5 4', 'I I I IV I IV V I', 'I IV VII III IV I V V'),
    ('moon', 120, 2, 65, LYDIAN, 'bounce', ('kalimba', 'glock', 'celesta'),
     '1 1 5 1 3 1 5 1|#4 1 6 1 3 2|1 1 5 1 3 1 7 1|6 4|2 1 6 1 #4 1 6 1|5 1 7 1 3 2|2 1 3 1 #4 1 2 1|1 4',
     '1\' 2 7 2|6 1 5 1 3 2|7 2 6 2|5 1 #4 1 2 2|6 2 5 2|#4 1 3 1 1 2|2 1 #4 1 6 1 7 1|1\' 4', 'I II I II II I II I', 'VI I VII II VI I II I')]
ROMAN = {'I': 0, 'II': 1, 'III': 2, 'IV': 3, 'V': 4, 'VI': 5, 'VII': 6}


def line(s, bar, key, scale, ins, loud, start, up=0, third=0):
    ev, t = [], start
    for b, bars in enumerate(s.split('|')):
        w, at = bars.split(), 0
        for d, l in zip(w[::2], w[1::2]):
            if d != 'r':
                o = d.count("'") - d.count(','); sharp = 0
                n = d.strip("',")
                if n[0] == '#': n = n[1:]; sharp = 1 if scale is not LYDIAN else 0
                k = int(n) - 1 + third
                m = key + scale[k % 7] + 12 * (o + k // 7 + up) + (sharp if not third else 0)
                ev.append((t + b * bar + at / 2, ins, m, loud * (1.0 if at == 0 else .82)))
            at += int(l)
        assert at == bar * 2, (s, b, at)
    return ev


def band(chords, bar, key, scale, feel, start, full):
    ev = []
    for b, c in enumerate(chords.split()):
        r, t = ROMAN[c], start + b * bar
        tone = lambda k: key + scale[(r + k) % 7] + 12 * ((r + k) // 7)
        low = lambda k: (tone(k) - 24 - 40) % 12 + 40
        mid = [(tone(k) - 60) % 12 + 60 for k in (0, 2, 4)]
        def chord(at, g, ins='pizz'):
            for m in mid: ev.append((t + at, ins, m, g))
        if feel == 'polka':
            ev += [(t, 'bass', low(0), .8), (t + 1, 'bass', low(4), .7)]; chord(.5, .24); chord(1.5, .24)
            if full: ev += [(t, 'block', 60, .25), (t + .5, 'brush', 60, .14), (t + 1.5, 'brush', 60, .14)]
        elif feel == 'waltz':
            ev.append((t, 'bass', low(0 if b % 2 == 0 else 4), .8)); chord(1, .24); chord(2, .22)
            if full: ev += [(t, 'tri', 60, .06), (t + 1, 'brush', 60, .12), (t + 2, 'brush', 60, .1)]
        elif feel == 'rag':
            ev += [(t, 'bass', low(0), .8), (t + 1, 'bass', low(4), .75)]; chord(.5, .26); chord(1.5, .26)
            ev.append((t + 1.75, 'bass', low(2), .4)) if b % 2 else None
            if full: ev += [(t + .5, 'block', 64, .22), (t + 1.25, 'block', 67, .16), (t + 1.5, 'brush', 60, .16)]
        elif feel == 'gentle':
            ev.append((t, 'bass', low(0), .6))
            for i, k in enumerate((0, 1, 2, 1)): ev.append((t + i * .5, 'kalimba', mid[k], .28))
        elif feel == 'swing':
            ev += [(t, 'bass', low(0), .75), (t + .667, 'bass', low(0), .3), (t + 1, 'bass', low(4), .65)]; chord(1.667, .2)
            if full: ev += [(t + 1, 'brush', 60, .14), (t + .667, 'block', 65, .1)]
        else:
            ev += [(t, 'bass', low(0), .7), (t + 1.5, 'bass', low(4), .5)]
            for i, k in enumerate((0, 2, 1, 2)): ev.append((t + i * .5, 'marimba', mid[k], .24))
            if full: ev += [(t + 1, 'block', 72, .14), (t + 1.75, 'tri', 72, .04)]
    return ev


def tune(n, tempo, bar, key, scale, feel, leads, a, b, ca, cb):
    ev, t = [], 0
    for i, (part, ch) in enumerate(((a, ca), (a, ca), (b, cb), (a, ca), (b, cb), (a, ca))):
        lead = leads[(0, 0, 1, 1, 2, 0)[i]]
        up = 1 if lead in ('box', 'glock', 'xylo') else 0
        ev += line(part, bar, key, scale, lead, .55, t, up)
        if i in (1, 3, 5): ev += line(part, bar, key, scale, 'celesta' if lead != 'celesta' else 'box', .2, t, 0, 2)
        ev += band(ch, bar, key, scale, feel, t, i > 0)
        t += 8 * bar
    return 'piece %s %d %d\n' % (n, tempo, t) + ''.join('%.3f %s %d %.2f\n' % e for e in sorted(ev))


if __name__ == '__main__':
    clips = [(n, f(), 0) for n, f in FX.items()]
    for n, f, note, l in BAND:
        x = load(f, length=l, fade=l * .5)
        if note is None or n in ('banjo',): note = round(pitch(x))
        elif n not in ('block', 'tri', 'brush'): assert abs(((pitch(x) - note) + 6) % 12 - 6) < .5, (n, pitch(x))
        clips.append((n, x, note))
        if n == 'bass': print('bass is note', note)
    with open(OUT + '/sounds.bin', 'wb') as o:
        o.write(struct.pack('>i', len(clips)))
        for n, x, note in clips: o.write(struct.pack('>i', len(n)) + n.encode() + struct.pack('>ii', note, len(x)) + pack(x))
    open(OUT + '/music.txt', 'w').write(''.join(tune(*t) for t in TUNES))
    print(os.path.getsize(OUT + '/sounds.bin'))
