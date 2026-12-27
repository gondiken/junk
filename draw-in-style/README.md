# Chalk in Style

(1.0 was called Draw in Style; the folder and the app id keep the old name.)

A story game for Android that happens on a blackboard. The drawings are alive, and the girl's hair is the chalk. No timers,
payments, adverts, luck or network.

- Tap to run, or hold a finger and she keeps running. Drag over empty board and you draw a line out of her hair; she can run on it when you tap there.
- Take the cloth in the corner and a swipe rubs out instead: what you rub flies back into her hair. That goes for lines, legs, heads and
  whole creatures. Chalk only ever draws, the cloth only ever rubs. A second finger may hold the cloth for one stroke. Quicker still: rest the
  finger on a line or a creature and the cloth comes to it. A dizzy great one puts it in her hand by itself.
- White holds, pink springs, blue throws you the way you drew it, yellow lights and lures.
- 37 levels in six lands, eight lessons, and five great creatures. Each can be rubbed out for longer hair or drawn whole again as a friend who
  comes when called. That decides which endings are open.
- Every level hides three green curls and has a star for getting through with little chalk.

The code and `assets/levels.txt` give the story away.

## Build

`./build.sh` makes `build/draw-in-style.apk` without Gradle or the Android SDK; the needed Ubuntu packages are named in it. Give
the signing key in `DRAW_KEYSTORE` (it is not in this repository) and raise `VERSION_CODE` for every update.

## Check

`./desk.sh` compiles the game for the desktop, `./run.sh chalk.desktop.NAME` starts one of its tools:

- `Glass 11 12` walks the written way of each level through real touches (`-Djitter=.1` for an unsteady hand, `-Dless=2` for less chalk).
- `Lazy` only taps towards the door; no level may let that through. `Duel 17 friend` fights a great creature.
- `Stuck` plays clumsily from anywhere in every level and tells where she would run on the spot or sit out of sight. `Dawdle 22 34` counts jumps between moving platforms that miss.
- `Play` lets somebody play by typed touches and pictures, `Film` and `Pages` make pictures, `Hear` writes the music to files.

## Layout

- `core/src/chalk/sim`: the rules. `World` holds one level, `Girl`, `Nav`, `Foe` and `Great` move in it. Nothing is random.
- `core/src/chalk/gfx`: chalk strokes on slate. `core/src/chalk/game`: pages (`App`), a level on the screen (`Stage`), the girl (`Kid`).
- `core/src/chalk/audio`: plays the tunes live. `android`: the shell. `desktop`: checks. `art`: what wrote the files in `assets`.
