# Travel in Style

A calm story game for one Android phone or tablet, painted like a gouache picture book. An old red double-decker drives to the sea,
forty years late. You drive it, and you decide who sits next to whom.

- **One rule.** The bubble over a rider shows what is on their mind. Seat them next to somebody who knows about it, pull the horn, and they
  talk while the bus rolls. Two good talks finish a rider's story; the conductor punches the ticket. Eight tickets keep the road open on the way out, nine on the way home.
- **Seven seats**, and more people than that. A rider whose ticket is punched will step off to make room, but can't help anybody after that.
- **Lost property** from forty years ago lies on the rack. Each thing belongs to somebody.
- **Two chapters**, about fifteen minutes each: to the sea, and home again in the autumn. Four forks in the road and the choice of helper
  decide whom you meet and how each story ends. There are 102 postcards for the endings; a chapter shows about ten.
- The land has almost no colour at first. Every rider who is helped gives one back, and brings an instrument to the tune.
- No timers, chance, payments, missions or reasons to come back tomorrow. The journey is saved all the time; earlier stops can be tried again.
- The conductor explains each thing once, when it first matters. That can be switched off, and read again under his cap.

`assets/story.txt` and `assets/story2.txt` hold all the words. They give the whole story away.

## Build

`./build.sh` makes `build/travel-in-style.apk` with Ubuntu's own packages (listed in the script). Set `TRAVEL_KEYSTORE` to the game's
signing key; an update must use the same key and a higher `VERSION_CODE`. The key is not in this repo. Needs Android 6 and OpenGL ES 3.

## Layout

- `core/src/trip/story`: the reader of the story files (`Story`, which explains the format) and the rules of a journey (`Trip`).
- `core/src/trip/game`: everything on the screen, as a row of beats (`App`), the land, the bus and the people (`World`), and what is kept (`Save`).
- `core/src/trip/gfx`: drawing; `core/src/trip/audio`: mixer and tunes. `android`: the app around it.
- `desktop`: the same game without a window, for checks and pictures.
- `art`: paints everything in `assets`: `bake.py`, `sounds.py` (its first lines say what it needs) and `icon.py`. Needs numpy, scipy,
  skia-python, pillow, ffmpeg, fluidsynth.
- Sound credits: `assets/sound-credits.txt`. Letters: Andika and Lilita One, both under the SIL Open Font License (`art/fonts`).

## Checks

- `./check.sh`: robots play the rules, then the real game by touching it; every frame of whole journeys is searched for holes, missing
  people and jumps; random fingers, with the app closed and opened in between.
- `./run.sh Tour out 1080 2340 0.4 start 0 until Fork shot journey 5`: pictures of anything; the words are in `Tour.java`.
