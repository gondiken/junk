# Tin Town Trains

A toy railway of old printed tin for Android. It was first called Pennyrail; the folder and the app id keep that name, so that updates install.

Wind the big key and every train sets off at once; none of them can be stopped. Turn
the yellow discs so that each one finds the station with its own emblem without meeting another.

Native Android (OpenGL ES 2, Java, no libraries), portrait, offline, about 9 MB. No timers, payments or chance.

## How it plays

- Tap a yellow disc: it flips over like a coin and the track on it goes the other way. A train that comes from a branch pushes the
  disc its way. A train on the disc holds it; the tap then waits until the train has passed.
- Tap the big key to start. Hold it to wind time back. After a crash time winds itself back a few seconds. Winding back is free,
  but the star of the layout stays grey instead of gold.
- A train that comes to a buffer or to somebody else's station bounces back.
- Eight sets of eight layouts, one new idea each: discs, crossings, bridges, discs joined by a rod, a wagon to fetch first, blue
  clockwork discs that turn by themselves, express trains, and all together on the moon. Every set also has an endless board.
- Three layouts of a set win a wagon, all eight win an engine, eight gold stars win a key. The prizes stand beside the layouts.
- Little tin signs of two to four words show the way in the first six layouts and with each new idea, until the layout is done.
- Two fingers zoom in. The bell turns off the music, then all sound.

## Build

    ./build.sh

makes `build/pennyrail.apk`; the needed Ubuntu packages are listed in the script. The signing key is not in this repository:
`PENNY_KEYSTORE=/path/to/key PENNY_KEYPASS=... VERSION_CODE=4 VERSION_NAME=1.3 ./build.sh`. An update must be signed with the same
key and needs a higher `VERSION_CODE`.

## Checks without a phone

`./desk.sh` builds the game for a computer without a screen (Mesa), `./check.sh` runs everything:

| Check | What it does |
|---|---|
| `check.sh proof` | solves every layout, and lets a careless, a random and an unsteady player try it |
| `check.sh endless` | the same for the endless boards |
| `check.sh hands` | wins all 64 layouts from an empty save by touch alone, prizes included |
| `check.sh wild` | touches anything anywhere, restarts, loses the drawing surface |
| `check.sh glitch` | compares every frame with its neighbours and reports sudden jumps, with pictures |
| `check.sh sound` | writes every sound and tune to wav files and measures them |

`./run.sh Tour out.png 540 1170 wait=1 shot tap=.5,.92 wait=2 shot` takes pictures; `Sheet`, `Look` and `Icon` draw all layouts,
all toys and the launcher icon.

## Where things are

- `core/`: the game. `sim` the rules in whole numbers, `gfx` the tin (meshes, shaders), `game` play, menus and touch, `audio` the mixer.
- `android/`: the thin shell. `desktop/`: the checks.
- `art/`: Python scripts (skia, numpy, scipy) that print the tin sheets: separate inks slightly out of register, halftone dots,
  varnish, wear. `atlas.py` parts, `boards.py` the eight landscapes, `extras.py` table and name plate, `icon.py` the icon's ground.
- `tools/choose.py` picks the layouts from what `Generate` made; `tools/unfair.txt` lists those that turned out unfair or too easy. 8.1 and the fifth endless board were put in by hand, so keep the files in `assets/` rather than making them again.
  `tools/order.py` puts them in order of difficulty. `tools/sounds.py` cuts the sounds.
- `assets/layouts.txt`: two characters for each cell. First the open sides as a hex digit (north 1, east 2, south 4, west 8), then a
  mark: `n e s w` a disc and the side of its single track (capital: clockwork), `a` to `f` a station, `#` a buffer, `o` a tunnel,
  `+` a crossing, `|` and `-` a bridge. Below: `train colour cars speed x y side`, `wagon`, `link` (rod), `set` (disc starts turned),
  `parade` (endless board), `world`.

Gear is saved by its place in the lists in `Toys.java`: only add at the end.

Sounds: recordings from earshot by Leon Lin (MIT) and those it credits, see `assets/SOUND-CREDITS.txt`. Lettering: Chango (OFL).
