"""Makes assets/sounds from recordings: sounds.py <earshot files folder> <FluidR3_GM.sf2> <out>. Needs ffmpeg, fluidsynth, mido."""
import sys, subprocess, wave, os, tempfile
import numpy as np, mido
SRC, SF, OUT = sys.argv[1:4]; R = 44100
os.makedirs(OUT, exist_ok=True)

def rec(name):
    b = subprocess.run(['ffmpeg', '-v', 'error', '-i', f'{SRC}/{name}.mp3', '-ac', '1', '-ar', str(R), '-f', 'f32le', '-'], capture_output=True, check=True).stdout
    a = np.frombuffer(b, np.float32).copy(); k = np.nonzero(np.abs(a) > 0.02 * np.abs(a).max())[0][0]; a = a[max(0, k - 40):]; return a / np.abs(a).max()
def pitch(a, k): n = int(len(a) / k); return np.interp(np.arange(n) * k, np.arange(len(a)), a).astype(np.float32)
def note(program, key, vel=100, sec=2.0, bank=0, drum=False):
    m = mido.MidiFile(); t = mido.MidiTrack(); m.tracks.append(t); ch = 9 if drum else 0
    t.append(mido.Message('program_change', program=program, channel=ch)); t.append(mido.Message('note_on', note=key, velocity=vel, channel=ch, time=0)); t.append(mido.Message('note_off', note=key, velocity=0, channel=ch, time=int(sec * 960)))
    f = tempfile.mktemp('.mid'); w = tempfile.mktemp('.raw'); m.save(f)
    subprocess.run(['fluidsynth', '-ni', '-g', '0.8', '-R', '0', '-C', '0', '-T', 'raw', '-O', 'float', '-r', str(R), '-F', w, SF, f], check=True, capture_output=True)
    a = np.fromfile(w, np.float32).reshape(-1, 2).mean(1); k = np.nonzero(np.abs(a) > 0.01 * np.abs(a).max())[0][0]; return a[k:] / np.abs(a).max()
def cut(a, sec, fade=0.08):
    a = a[:int(sec * R)].copy(); n = min(len(a), int(fade * R)); a[-n:] *= np.linspace(1, 0, n) ** 1.5; return a
def mix(*parts):
    """(sound, gain, start in seconds)"""
    n = max(len(a) + int(s * R) for a, g, s in parts); o = np.zeros(n, np.float32)
    for a, g, s in parts: i = int(s * R); o[i:i + len(a)] += a * g
    return o
def save(name, a, peak=0.9):
    a = a / np.abs(a).max() * peak
    with wave.open(f'{OUT}/{name}.wav', 'wb') as w: w.setnchannels(1); w.setsampwidth(2); w.setframerate(R); w.writeframes((a * 32767).astype('<i2').tobytes())
    print(f'{name:10s} {len(a) / R:.2f}s')

wood, tock, tick, metal, coin = rec('hit-wood'), rec('tock-wood'), rec('tick-wood'), rec('tick-metal'), rec('coin-soft')
# Lacquered wood with a metal hoop: a dry clack with a short bright ring on top.
save('clack_a', mix((wood, 1, 0), (cut(metal, .25), .30, 0)))
save('clack_b', mix((pitch(tock, 1.12), 1, 0), (cut(pitch(metal, 1.2), .2), .24, 0)))
save('clack_c', mix((pitch(wood, 1.25), .9, 0), (pitch(tick, .9), .6, .001), (cut(metal, .2), .18, 0)))
save('smash', mix((pitch(wood, .80), 1, 0), (cut(rec('hit-metal'), .55, .3), .42, 0), (cut(note(116, 48, 120), .5, .3), .55, 0)))
save('tick', cut(pitch(tick, 1.25), .10, .04))
# A top tips over: knocks on lacquer that come faster and fainter until it lies still.
t, gap, parts, k = 0, .135, [], 0
while gap > .016: parts.append((pitch(tock if k % 2 else wood, 1.18 + .05 * (k % 3)), .95 * (gap / .135) ** .55, t)); t += gap; gap *= .855; k += 1
save('topple', cut(mix(*parts), 1.25, .2))
table = rec('knock-table'); parts = [(table, 1, 0), (pitch(wood, .9), .7, .17), (pitch(table, 1.2), .55, .30)]; t, gap = .42, .10
while gap > .018: parts.append((pitch(tock, 1.05), .55 * (gap / .10) ** .6, t)); t += gap; gap *= .84
save('over', cut(mix(*parts), 1.3, .2))
save('throw', cut(rec('swish-stick'), .5, .2)); save('flick', cut(rec('swish-fast'), .35, .15))
save('tap', cut(pitch(tock, 1.5), .16, .08)); save('gather', mix((pitch(tock, 1.35), .7, 0), (pitch(tock, 1.6), .5, .09)))
# Instruments, one note each; the game plays the tunes.
save('koto', cut(note(107, 62, 105), 1.9, .5)); save('marimba', cut(note(12, 62, 100), .9, .3)); save('keys', cut(note(4, 62, 88, 2.4), 2.4, .9)); save('bass', cut(note(33, 38, 105, 1.2), 1.2, .3))
pad = cut(note(89, 62, 90, 5.0), 5.0, 2.2); pad[:int(.35 * R)] *= np.linspace(0, 1, int(.35 * R)); save('pad', pad)
save('kick', cut(note(25, 36, 118, .6, drum=True), .5, .2)); save('clap', cut(note(25, 39, 100, .5, drum=True), .35, .15)); save('hat', cut(note(25, 42, 90, .3, drum=True), .12, .06))
save('bell', cut(rec('note-hand_bell'), 1.8, .8)); save('bowl', cut(rec('note-singing_bowl'), 3.0, 1.5))
# The hum of a top at speed: a steady stretch of a rubbed glass, joined end to end.
g = rec('note-wine_glass'); a = g[int(.9 * R):int(.9 * R) + 40000]; x = 9000; loop = a[:-x].copy(); loop[:x] = a[:x] * np.sqrt(np.linspace(0, 1, x)) + a[-x:] * np.sqrt(np.linspace(1, 0, x)); save('hum', loop)
f = np.abs(np.fft.rfft(loop * np.hanning(len(loop)))); print('hum pitch', f.argmax() * R / len(loop))
