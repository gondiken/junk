# Basketball in Style

A basketball game for Android on street courts of painted cut paper. The floor is laid with sheets that say what a basket
from there is worth. Whoever scores peels the sheet away and keeps it on the score strip; what lies below is worth less, so
the good places move all the time. No timers, payments, adverts, luck or network.

- Left thumb runs. Hold Shoot and let go when the closing ring is gold; with space the gold is wide, with somebody close it is thin.
- A tap on Shoot is a fake. Next to the hoop the same button lays the ball in or dunks it.
- Without the ball: stand close so that they have no gold, jump when their feet leave the ground, steal when the ball is on your side.
- With friends (2 against 2, 3 against 3) the arrow button passes to the one with the best space.
- Three rules differ from the street: sheets are used up, a caught miss must go out over the line first (as in half court games),
  and later courts change what the sheets do (grow back, corners are 4, only net is 1 more, slippery ground).
- 36 matches in six places, three stars each, and each first win gives one piece to wear. A coach has ten short lessons, can be
  replayed or switched off, and every basket says why it happened.

## Build

`./build.sh` makes `build/basketball-in-style.apk` without Gradle or the Android SDK; the needed Ubuntu packages are named in it.
Give the signing key in `BASKET_KEYSTORE` (it is not in this repository) and raise `VERSION_CODE` for every update.

## Check

All of these run the phone's code on a desktop (JDK, gcc, Mesa with EGL). `KEEP=1` skips compiling.

- `./run.sh Pupils 10 plan`: test players (tapper, rush, lazy, bomb, faker, plan, sharp, grabby) play every stop; prints wins and reasons.
- `./run.sh Lessons 12`: pupils who do the coach's idea, the usual mistake, nothing, or anything.
- `./run.sh Checks rules`, `./run.sh Checks careless 1 8`: saves, clothes, phone calls; random fingers for 8 minutes.
- `./run.sh Tour dir - "wait 1" "shot home" "tap 179 34"`: pictures by script, places in hundredths of the height.
- `./run.sh Hands dir stop kind seed from seconds every`: a robot plays with two thumbs on the glass and is filmed.
- `./run.sh Gold`: throws let go in the gold from every distance; all must go in.
- `./run.sh Listen out.wav stop kind seconds`, `./run.sh Cost stop`, `./run.sh Icon out.png 512`.

## Layout

- `core/src/hoop/sim`: ball, players, rules, rivals. Nothing random decides your throw: distance, space, timing and speed do.
- `core/src/hoop/gfx`: `Paper` cuts, shades and lays every sheet; figures, places, letters.
- `core/src/hoop/game`: the road, prizes (`Gear`, saved by position: only add at the end), coach, pages, saving.
- `core/src/hoop/audio`: mixer. `android`: the shell. `desktop`: checks and test players.
- `art`: scripts that made `assets`.

Movement: the CMU motion capture database (mocap.cs.cmu.edu), created with funding from NSF EIA-0196217. Letters: Darumadrop One
and Grandstander (OFL, `assets/font-license.txt`). Sounds: `assets/sound-credits.txt`.
