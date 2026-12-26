# Dig in Style

A calm sand puzzle for one Android phone or tablet. Every bottle holds a picture poured in coloured sand, a pool of water and a thirsty
flower. Rub the sand away with a finger and lead the water to the flower. When it blooms, the sand pours back and the picture is whole.

- **One finger.** Rubbing takes away the sand under it. Packed sand holds its shape, though wide roofs crumble into arches; pale loose
  sand pours; water runs, fills up and levels out; stones roll; ice melts when rubbed; coal turns water to steam; corks float.
- **108 bottles on eighteen shelves.** The first ten shelves bring one idea each: digging, loose sand, sharing, stones, ice, sleeping foxes
  that must stay dry, coloured waters that mix, hot coals, corks, and bottles that can be turned over. The next five add moss that drinks
  first, gates that a flower opens, green and purple water, molten glass that sets where water meets it, and steam as a lift; they and the
  last three shelves are puzzles that mix two to five ideas. One bottle may be left for later.
- **The tube on top** is full of the picture's sand and runs out as you dig. Flowers it runs past wither: digging little keeps all three.
  In most of bottles 61 to 108 a robot that digs the shortest sensible way (`Naive`) wins no flower at all.
- **The lamp** comes after some tries and shows one stroke of an answer each time it is pressed.
- **Every stroke can be taken back.** When a bottle can no longer be won, the undo button moves to the middle.
- **Won, not bought:** a finished shelf gives a tool (twig, brush, spoon, sponge) or a tinted glass. Brush and sponge are picked up for one
  bottle at a time.
- No timers, chance, payments or missions. The only text is the title and two to four words where something new begins.

## Build

`./build.sh` makes `build/dig-in-style.apk` with Ubuntu's own packages (listed in the script). Set `DIG_KEYSTORE` to the game's signing
key; an update must use the same key and a higher `VERSION_CODE`. The key is not in this repo. Needs Android 6 and OpenGL ES 3.

## Layout

- `core/src/dig/sim`: the grid of sand and water (`Sim`), the bottles' outlines (`Shape`) and the reader of `assets/bottles.txt` (`Level`).
- `core/src/dig/gfx`: shaders that turn the grid into grains, water and glass (`Bottle`, `Shaders`); plants and foxes (`Garden`).
- `core/src/dig/game`: title, shelves and play (`App`), and what is kept (`Save`). `core/src/dig/audio`: mixer and tunes.
- `android`: the app around it. `desktop`: the same game without a window, for checks and pictures.
- `art`: makes everything in `assets`: `pictures.py`, `parts.py`, `desk.py` (each takes the assets folder), `sounds.py` (also takes the mp3
  folder of npm `@storytype/sounds-earshot` 1.6.1) and `icon.py` (takes `android/res`). Needs numpy, scipy, skia-python, pillow, ffmpeg.
- Tools and glasses are saved by their place in `Save.java`, bottles by their place in `bottles.txt` (`Save.ALL` is their number): only add at the end.
- Sound credits: `assets/sound-credits.txt`. The title is set in Ranchers (`art/fonts/ranchers-license.txt`).

## Checks

- `./check.sh`: plays every bottle's answer exactly and with a shaky hand, tries the lazy way (a straight line from water to flower, which
  should win few bottles after the first shelves), has a robot dig the shortest sensible way (`Naive`; it should rarely get three flowers), looks for short cuts past the ideas (`Cut`), and
  lets random fingers loose on the whole game.
- `./run.sh Tour out.png 1080 2340 0.4 title wait 1 shot play 7 wait 1 shot`: pictures of anything; the words are in `Tour.java`.
