# Who Took the Bathtub?

A lively mystery for one Android phone or tablet, seen the way a heat camera sees: a cold dark house in which whatever is alive, or was touched
a moment ago, glows. You are the new night porter of a tall
house where things vanish at night. (This file does not tell the story. `assets/story.txt` and `assets/nights.txt` do.)

- **Reading traces.** Every neighbour has habits they never notice: one bumps the lamps, one straightens the pictures, one is followed by
  the cat. In the morning the traces are left. Pick up a neighbour, drag them through the rooms to the missing thing, and the
  night plays as you think it was. It is solved when it leaves exactly the traces that were found. What nobody touched is a clue too.
- **Every night opens with what happened.** The first shows all of it, the second only a glow with a question mark, later ones what was touched and
  how the thing vanished. Nights 8 and 9 show the walk again, because ladder, rain and soot are new. A tap skips it.
- **Tap a trace** and the neighbours who do such a thing light up; a question mark means nobody knows yet.
- **The right one, led the wrong way,** is told so, with what the way has to pass. Ladder and lift glow for whoever can use them.
- **43 nights in six chapters**, with a new idea every few nights, 18 story pages, and after the end any number of extra nights, each made
  on the device and checked to have one answer.
- **A wrong theory says what is wrong with it.** The lantern button helps one step at a time. A star is for the first try without help.
- **Notes** keep every rule the porter has learned, each with a night to play it again. Tips can be switched off in the settings.
- Every solved night brings back one note of a tune.
- **Nine tunes** for bass, drums and small instruments. By day the band fills up as the answer comes nearer; at night everybody plays.
- No timers, chance, payments or missions.

## Build

`./build.sh` makes `build/bathtub.apk` with Ubuntu's own packages (listed in the script). Set `TUB_KEYSTORE` to the game's signing key; an
update must use the same key and a higher `VERSION_CODE`. The key is not in this repo. Needs Android 6 and OpenGL ES 3.

## Layout

- `core/src/tub/sim`: the house (`House`), who does what (`Who`), a night and its traces (`Night`), the proof that a night has one answer
  (`Solver`) and the extra nights (`Maker`).
- `core/src/tub/game`: screens (`App`), a night on the screen (`Play`, `Walker`), what is kept (`Save`). `core/src/tub/gfx`: renderer.
  `core/src/tub/audio`: mixer and tunes.
- `android`: the app around it. `desktop`: the same game without a window, for checks and pictures.
- **The look**: no colours are drawn. Pictures hold warmth (red) and water (green); everything is first painted as warmth, then `Shaders.LOOK`
  gives the whole screen its colours from one scale of 16 steps, violet to cream now, green to gold eleven years ago.
- `art`: makes everything in `assets` on `heat.py`: `house.py`, `frames.py`, `parts.py`, `story.py`, `icon.py` (takes `android/res`) and `sounds.py`
  (takes the files of npm `@storytype/sounds-earshot` 1.6.1). Needs numpy, scipy, skia-python, pillow, ffmpeg.
- `tools/compose.py` chooses the nights by seed; `Later` (desktop) then chooses nights 30 to 42 anew. The order in `nights.txt` was
  touched up by hand after that.
- Nights are saved by their place in `nights.txt`, notes and pages by theirs: only add at the end.
- Sound credits: `assets/sound-credits.txt`. Lettering: Bricolage Grotesque and Chango (`art/fonts`, SIL Open Font License).

## Checks

- `./run.sh Check`: proves that every night can be solved as written, has one answer, and that the quiet nights need every hand they allow.
- `./run.sh Extra 60`: the same for extra nights. `./run.sh Lazy`: how far one gets without thinking.
- `./run.sh Career 1080 2340 0 12`: a robot plays nights 1 to 12 through the real buttons. `./run.sh Monkey 1080 2340 1 40`: random fingers.
- `./run.sh Tour out.png 1080 2340 0.4 title wait 1 shot night 1 wait 2 shot`: pictures of anything; the words are in `Tour.java`.
- `./run.sh First folder 9`: a first-time player, one picture a second, twelve on a sheet, wrong now and then.
