"""Bakes assets/sounds.bin from recordings: sounds.py <earshot files folder> <sounds-for-focus audio folder> assets

Layout: number of sounds, then for each its length and its samples; 44.1 kHz, 16 bits, one channel, highest byte first.
First the short sounds in the order of Sfx.java, then the ten instruments, then the voices of each landscape (Sound.java).
What was used and who recorded it is written to assets/sound-credits.txt."""
import re, struct, subprocess, sys
import numpy as np

EAR, FOCUS, OUT = sys.argv[1:4]
SR = 44100
used = []


def load(name, start=0, end=None, gain=1.0, pitch=1.0):
    p = f"{FOCUS}/{name[1:]}.mp3" if name[0] == "@" else f"{EAR}/{name}.mp3"
    if name not in used:
        used.append(name)
    x = np.frombuffer(subprocess.run(["ffmpeg", "-v", "quiet", "-i", p, "-ac", "1", "-ar", str(SR), "-f", "f32le", "-"], capture_output=True, check=True).stdout, np.float32).astype(float)
    x = x[int(start * SR):None if end is None else int(end * SR)]
    if pitch != 1:
        n = int(len(x) / pitch)
        x = np.interp(np.arange(n) * pitch, np.arange(len(x)), x)
    return x / max(1e-6, abs(x).max()) * gain


def band(x, lo=20, hi=20000):
    f = np.fft.rfftfreq(len(x), 1 / SR) + 1e-9
    return np.fft.irfft(np.fft.rfft(x) / (1 + (lo / f) ** 4) / (1 + (f / hi) ** 4), len(x))


def mix(*parts):
    n = max(int(at * SR) + len(x) for at, x in parts)
    o = np.zeros(n)
    for at, x in parts:
        i = int(at * SR)
        o[i:i + len(x)] += x
    return o


def done(x, peak=0.9, tail=0.03, head=0.001, decay=None):
    x = x.copy()
    if decay:
        x *= np.exp(-np.arange(len(x)) / SR / decay)
    a, b = int(head * SR), int(tail * SR)
    x[:a] *= np.linspace(0, 1, a)
    x[-b:] *= np.linspace(1, 0, b) ** 2
    return x / abs(x).max() * peak


def tune(ins, notes, gap, last=1.0, gains=None):
    """A short figure on a recorded instrument; notes in half steps from its own pitch."""
    parts = []
    for i, n in enumerate(notes):
        x = load(ins, 0, 2.2, 1, 2 ** (n / 12))
        parts.append((i * gap, x * (gains[i] if gains else 1)))
    return mix(*parts)


SFX = [
    # Struck by a wooden head, a brass blade, a small mallet.
    done(mix((0.004, load("golf-swing", 0.215, 0.42, 1.0, 0.92)), (0, load("tock-wood", gain=0.75, pitch=0.72)), (0, load("knock-wood", 0.008, gain=0.8, pitch=0.7)))),
    done(mix((0.002, load("golf-swing", 0.215, 0.42, 1.0, 1.12)), (0, load("click-thock", gain=0.55, pitch=1.2)), (0, band(load("note-hand_bell", 0, 0.25, 0.10, 2.4), 900)))),
    done(mix((0, load("knock-hollow", 0.004, gain=0.9, pitch=1.25)), (0, load("tick-wood", gain=0.35, pitch=0.9))), 0.7),
    done(band(load("swish-cane", 0.03, 0.34), 60, 5000), 0.55, 0.12, 0.03),
    done(band(mix((0, load("land-dirt", 0.018, 0.25)), (0, load("step-lawn", 0, 0.2, 0.6))), 30, 5200), 0.85, 0.08),
    done(band(load("step-grass", 0, 0.30), 60, 7000), 0.6, 0.14),
    done(band(mix((0, load("step-snow", 0, 0.38)), (0, load("land-dirt", 0.018, 0.2, 0.5))), 40, 8000), 0.8, 0.15),
    done(mix((0, load("knock-wood", 0.008)), (0, load("hit-wood", gain=0.7, pitch=1.1)), (0, load("knock-hollow", 0.004, gain=0.5)))),
    done(mix((0, load("bongo-low", 0, 0.5, 1, 1.2)), (0, band(load("jump-spring", 0, 0.6, 0.45), 40, 2600))), 0.8, 0.15),
    done(mix((0, load("note-hand_bell", 0.012, 1.4, 0.7, 1.5)), (0, load("tick-wood", gain=0.6))), 0.75, 0.5, decay=0.45),
    done(mix((0, load("splash-plunge", 0.1, 0.6)), (0.03, load("splash-small", 0, 0.5, 0.7)), (0.2, load("water-plop", 0.12, 0.6, 0.5))), 0.8, 0.2),
    done(band(load("blow-puff", 0.28, 0.72, 1, 0.7), 60, 2600), 0.6, 0.25, 0.02),
    # Into the cup: round the wall, down, and a last rattle.
    done(mix((0, load("knock-hollow", 0.004, gain=0.55, pitch=1.5)), (0.085, load("knock-hollow", 0.004, gain=1.0, pitch=1.05)), (0.085, load("cup-set", gain=0.3, pitch=0.9)), (0.21, load("knock-hollow", 0.004, gain=0.45, pitch=1.18)), (0.285, load("knock-hollow", 0.004, gain=0.28, pitch=1.27)), (0.335, load("knock-hollow", 0.004, gain=0.15, pitch=1.3)))),
    done(mix((0, load("rim-click", 0.012, 0.5)), (0, load("clave-click", 0, 0.4, 0.5, 0.8))), 0.7, 0.2),
    done(band(load("blow-puff", 0.30, 0.66), 80, 6000), 0.8, 0.16, 0.012),
    done(load("tick-wood", pitch=0.85), 0.5),
    done(mix((0, tune("note-marimba", [-5, -1, 2, 7], 0.085)), (0.255, load("pluck-kalimba_ring", 0, 2, 0.6, 2 ** (7 / 12)))), 0.75, 0.6),
    done(tune("note-marimba", [-5, -5], 0.16, gains=[1, 0.7]), 0.6, 0.6),
    done(tune("note-marimba", [-5, -8, -13], 0.15, gains=[1, 0.8, 0.9]), 0.55, 0.6),
    done(mix((0, tune("note-marimba", [-13, -8, -5, -1, 4, 7], 0.10)), (0.6, tune("note-harp", [-5, -1, 2, 7, 11, 14], 0.045)), (0.6, load("note-upright_bass", 0, 1.8, 0.8, 2 ** (5 / 12)))), 0.85, 0.9),
    done(tune("pluck-kalimba_ring", [2, 7, 11, 14], 0.07), 0.6, 0.9),
    done(mix((0, load("book-place", 0.07, 0.4)), (0.01, load("knock-soft", gain=0.6, pitch=0.8))), 0.6, 0.12),
]
NOTES = [("pluck-kalimba_ring", 2.6), ("note-marimba", 1.9), ("note-nylon_guitar", 2.5), ("note-harp", 3.0), ("note-celesta", 2.6), ("note-upright_bass", 1.7), ("note-vibraphone", 4.5), ("note-koto", 1.8), ("note-handpan", 2.1), ("note-dulcimer", 3.0)]
# What can be heard now and then: robin, woodpecker, owl, frog, whale, gull, clock, crow.
VOICES = [("chirp-robin", 0, 2.1, 4500), ("@animals/birds", 1.6, 4.6, 9000), ("owl-hoot", 0, 1.1, 5000), ("frog-croak", 0, 0.9, 5000), ("@animals/whale", 12.6, 17.2, 2500), ("@animals/seagulls", 2.7, 6.0, 5000), ("clock-ticktock", 2.6, 5.6, 7000), ("crow-caw", 0, 1.2, 5000)]

out = [np.asarray(x) for x in SFX]
for n, d in NOTES:
    x = load(n)
    i = max(0, int(np.argmax(abs(x) > 0.08)) - 40)
    out.append(done(x[i:i + int(d * SR)], 0.85, 0.5))
for n, a, b, top in VOICES:
    out.append(done(band(load(n, a, b), 150, top), 0.8, 0.35, 0.12))

with open(f"{OUT}/sounds.bin", "wb") as f:
    f.write(struct.pack(">i", len(out)))
    for x in out:
        q = np.clip(np.round(x * 32767), -32768, 32767).astype(">i2")
        f.write(struct.pack(">i", len(q)))
        f.write(q.tobytes())

rows = open(f"{EAR}/CREDITS-RECORDINGS.md", encoding="utf-8").read().split("\n")
with open(f"{OUT}/sound-credits.txt", "w", encoding="utf-8") as f:
    f.write("The sounds of Golf to the Moon are cut and layered from these recordings.\n\n"
            "earshot by Leon Lin (https://github.com/Leonxlnx/earshot), MIT licence, as packed in npm @storytype/sounds-earshot:\n  "
            + ", ".join(sorted(n for n in used if n[0] != "@")) + "\n\nRecordings behind them, all in the public domain (CC0 1.0):\n")
    keys = {n.replace("-", "/", 1) for n in used if n[0] != "@"}
    for r in rows:
        if r.startswith("- ") and keys & set(re.findall(r"`([^`]+)`", r)):
            f.write(r[:r.rindex(">") + 1] + "\n")
    f.write("\nsounds-for-focus by @planetabhi, MIT licence: " + ", ".join(n[1:] for n in used if n[0] == "@") + "\n\n")
    f.write(open(f"{EAR}/LICENSE-EARSHOT.md", encoding="utf-8").read())
    f.write("\n\n" + open(f"{FOCUS}/../LICENSE", encoding="utf-8").read())
for i, x in enumerate(out):
    s = np.abs(np.fft.rfft(x))
    c = (s * np.fft.rfftfreq(len(x), 1 / SR)).sum() / s.sum()
    print(i, f"{len(x) / SR:.2f}s rms {np.sqrt((x ** 2).mean()):.3f} centre {c:.0f} Hz")
