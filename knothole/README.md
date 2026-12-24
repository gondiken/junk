# Golf to the Moon

It was first called Knothole; the folder, the app id and the file names keep that name so that updates install over it.

Golf across strange landscapes, all inlaid from wood: orchards, canyon shelves, a toadstool hollow, whales asleep in the
sea, long dunes, a meadow of clockwork, blossom cliffs and the moon. A native Android game, offline, for personal use.

- **Swing:** pull back from anywhere, let go. How far you pull is how hard; sideways is the direction. The line and the ring
  show where the ball comes down.
- **Shape the flight:** swipe while the ball is in the air and a puff of wind bends it. Two feathers, two puffs a shot.
- **Rivals:** eight worlds, sixteen carved opponents, 32 matches of three holes. Level after three means one shot each,
  nearest to the cup wins. Two wins in a world open the next one.
- **Gear:** every match gives one named ball, club set or feather, shown beforehand. Losing costs nothing. No chance, timers,
  money or missions.
- All 48 holes can also be played alone.
- Two fingers look around before a shot, the round button changes the club. The bag has sound, music, touch and the level of
  the rivals.

## Build

    KNOT_KEYSTORE=/path/to/signing.keystore VERSION_CODE=2 VERSION_NAME=1.1 ./build.sh

makes `build/knothole.apk` with packages from Ubuntu only (listed in the script). Android accepts an update only with the same
key and a higher version code. The key is not in this repository, and must not be.

## Check

`./check.sh` tests the rules and saves, plays every hole with three skills, and plays all matches with a robot that uses real
touches and an unsteady finger. `./check.sh quick` takes seconds. Pictures on a desktop without a screen or graphics card:

    java -Dknot.shim=$PWD/build/libglshim.so -cp build/desktop knot.desktop.Tour out.jpg 400 860 "wait 2;play 3 5 1"

## Layout

- `core/src/knot/sim`: ball flight and roll, courses, and the caddie that plans the rivals' shots. No graphics.
- `core/src/knot/gfx`: OpenGL ES 3 drawing. Land, sky and things are cut from eight wood materials in shaders.
- `core/src/knot/game`: a match (`Play`), the screens (`App`), rivals, gear, saving.
- `core/src/knot/audio`: mixer and the eight tunes.
- `android/`: the app around it: touch, screen, speaker.
- `desktop/`: the same game drawn offscreen, for checks and pictures.
- `art/`: scripts that made what is in `assets/` and the icon. `carve.py` cuts the players (needs scikit-image and
  fast-simplification), `moves.py` turns the recordings into their movements, `portraits.py` makes the badges from the heads.

Saves refer to gear by its place in `Gear.java`, so add new pieces only at the end of a list.

Sounds are recordings under open licences, listed in `assets/sound-credits.txt`. Lettering: Marko One (OFL,
`assets/font-license.txt`).

The players' swings, putts, walks and feelings are recordings from the Carnegie Mellon University motion capture database
(mocap.cs.cmu.edu, free for any use; created with funding from NSF EIA-0196217), in Bruce Hahne's BVH edition from
github.com/una-dinosauria/cmu-mocap.
