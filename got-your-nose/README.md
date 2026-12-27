# Got Your Nose

A native Android duel between faces made of fruit and vegetables. They spit food at each other until parts fly off, and what flies off can be worn. No timers, payments, adverts, luck or network.

- Swipe up to spit: the end of the finger is where it lands, a faster finger spits faster, a curved one bends the throw. Tap to catch.
- A mouth that has just spat needs a moment before it can bite: never spit while a ring is closing.
- The one rule: what you catch stays in your cheeks and hits harder when spat back, but full cheeks can't catch, and every hit on a full face counts twice. It holds for both faces.
- A part that is knocked off flies to whoever hit it. Catch it and wear it: each of the 30 parts does something. Yours can be shot out of the air and won back.
- 16 rivals, 48 duels in four places (wind, pepper, a swing and palace manners change the later ones), an endless row, eight short lessons by a worm.

## Build

`./build.sh` makes `build/got-your-nose.apk` without Gradle or the Android SDK; the needed Ubuntu packages are named in it. Give the signing key in `NOSE_KEYSTORE` (it is not in this repository) and raise the version code for every update.

## Check

`./desk.sh` compiles everything for the desktop, `./run.sh class arguments` runs a check without a phone (`SMOOTH=4` smooths edges, `SAVE=file` plays with that save):

- `nose.desktop.Robots road 0 47 20` (or `bowl 1 60 20`): six kinds of test players, how often each wins and how long it takes. Random taps and the same swipe over and over must fail, a plan must beat quick hands without one.
- `nose.desktop.Pupil lessons`: a pupil that only follows the coach's hand must pass every lesson. `Pupil road 0 47`: ordinary hands play through real touches.
- `nose.desktop.Tour folder 540 1170 press:play wait:2 shot:a`: plays by touches and takes pictures; `-` instead of commands reads them from the keyboard.
- `nose.desktop.Zoo`: portraits. `nose.desktop.Icon`: the app icon, drawn by the game.

## Layout

- `core/src/nose/sim`: the rules (`Duel`), the rivals and the road (`Rivals`), parts and food. No chance in it.
- `core/src/nose/game`: pages (`App`), a duel as seen and heard (`Show`), faces that move (`Face`), the worm (`Coach`).
- `core/src/nose/gfx`, `core/src/nose/audio`: drawing with OpenGL ES 3, sound. `android`: the shell. `desktop`: checks.
- `art`: scripts that make `assets`: `fruit.py` grows heads, parts and food, `letters.py` the letters, `sounds.py` the effects, `songs.py` the eight songs.

Credits and licenses are in `assets/*.txt` and on the page "Thanks to".
