# Sail in Style

First called Waxwind, which the folder and the app id still say.

A sailing race for Android, dyed like a batik cloth. You steer an outrigger with one finger: point where to go, read the
wind on the water (dark dotted clouds are gusts, pale crackled streaks are the slack air behind sails and islands), choose
when to turn, and lay your own slack air over the boats behind. Six seas with six races each; every win gives a sail, a hull
or clothes. No timers, payments, adverts, luck or network.

- One finger steers; two fingers zoom. Up the wind the boat keeps its own best angle, on the side of the finger.
- The first race opens by itself on the first start. Finishing in the front half opens the next race.
- A turtle gives ten short lessons, each before the race it helps in: it swims ahead, and a practice boat that lacks the one idea
  comes in behind whoever has it. The turtle's page repeats every lesson, and its words can be switched off there and in the pause.
- After a race the seconds gained and lost against the nearest boat are told by cause (dark water, turns, way, ...).
- Later seas add islands, right of way (with a penalty turn), running starts, tide, swinging wind and waves to surf.

## Build

`./build.sh` makes `build/waxwind.apk` without Gradle or the Android SDK; the needed Ubuntu packages are named in it. Give the
signing key in `WAX_KEYSTORE` (it is not in this repository) and raise `VERSION_CODE` for every update.

## Check

`./check.sh` with its options sails all races with test sailors, throws random fingers at the app, looks for pictures that jump,
and takes screenshots by script. It runs the same code as the phone.

## Layout

- `core/src/wax/sim`: wind, boat, course, rules, rivals, steering help, what good sailors read from the water (`Route`), and the
  count of seconds by cause (`Race.lost`). No randomness.
- `core/src/wax/gfx`: the dye bath (`Cloth`: every scene is drawn as amounts of three dyes and numbered areas, then waxed and
  dyed in one last step), solid shapes (`Ink`), flat marks and letters (`Paint`), boats, sailors, sea.
- `core/src/wax/game`: races (`Journey`), the turtle's lessons (`Lessons`), reasons and tips (`Reasons`), prizes (`Gear`, saved by position: only add at the end), pages (`App`), saving.
- `core/src/wax/audio`: mixer. `android`: the shell. `desktop`: checks.
- `art`: scripts that made `assets` (patterns, cloth, letters and signs, sounds).

Letters: Ribeye for the title and Andika, a font made for learning to read, for everything else (both OFL,
`assets/font-license.txt`). Sounds: `assets/sound-license.txt`.
