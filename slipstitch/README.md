# Ski in Style

First called Slipstitch; the folder, the app id and the code keep that name.

A one-finger skiing game for Android in which everything is sewn: the snow is quilted cloth, the mountains are
embroidery, the skiers are satin stitch and knitting, and your skis leave two lines of thread. Six mountains, 36 races
against computer rivals, free runs, and 36 pieces of kit to win. Personal use; no ads, payments, timers, luck or network.

Touch the glass to start, then keep a finger down: the skis turn towards it. Lift it and they follow the slope. A tap,
a flick up or a second finger jumps. Push the finger up to crouch and go faster (wider turns, harder falls), pull it down
to brake. In the air, swipe any way for a flip or a spin; landed after a big jump it gives speed.

In a race the packed track is fast and each pair of flags gives a push; loose snow beside it is slow. On the way are speed
mats, ramps, logs, buttons to bounce on, rails to slide along, streams, rolling wool, penguins and swinging pompoms: one
letter each in `Journey.PLAN`, new ones on every mountain.

## Build

Needs only Ubuntu/Debian packages, no Android Studio:

    apt-get install openjdk-21-jdk aapt apksigner zipalign dalvik-exchange libandroid-23-java
    SLIP_KEYSTORE=/path/to/signing.keystore VERSION_CODE=1 VERSION_NAME=1.0 ./build.sh

The result is `build/slipstitch.apk` (Android 6 or later, OpenGL ES 3). Updates must be signed with the same key and
have a higher version code (1.2 is 4). The key is not in this repository.

## Check

`./check.sh` runs the rules, the saving and all slopes; its head lists the other checks, among them robot thumbs that ski
every race (tapping about can win the first; one that only rests, always crouches without jumping or only
hops and spins must not get far), touches of every kind, and a scripted tour of the real screens that takes pictures.

## Layout

- `core/src/slip/sim` the slopes and the skiing: an 80 kg skier in metres and seconds. A lean draws an arc, asking for
  more than the snow can hold skids, and only skidding, snow and air cost speed. Rivals have the same body and rules.
- `core/src/slip/gfx` drawing, on a small OpenGL ES 3 interface. `core/src/slip/audio` the mixer.
- `core/src/slip/game` pages, races, prizes, camera, saving. `Gear.ALL` is saved by position: only add at the end.
- `android` the shell round it. `desktop` the checks, drawing off-screen through `glshim.c`.
- `art` Python (numpy, scipy, scikit-image, numba, Pillow, fonttools, soundfile, fast_simplification, ffmpeg) that sews
  the pictures and mixes the sounds in `assets`. The game needs none of it to build.

Making the art again, from `art/`: `tiles.py ../assets`, `quilts.py ../assets`, `skies.py ../assets`,
`skier.py ../assets/skier.bin`, `patches.py Caprasimo.ttf ../assets`, `sounds.py <earshot files> ../assets`, then
`./check.sh maps`; for the icon run `slip.desktop.IconArt skier.png -0.7 0.6`, then `icon.py skier.png ../android/res`.

Lettering: Caprasimo (OFL, `assets/font-license.txt`). Sounds: `assets/sound-license.txt`.
