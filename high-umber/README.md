# Climb in Style

(Called High Umber until 1.2; the folder and the app id keep that name, so that updates install over it.)

A climbing game for one Android phone. Drag a hand or a foot from hold to hold; the body follows with its own weight, leans, swings
and slips. Every mountain on the map is a pale sketch, and each climb paints more of it in thick oil paint.

- 9 mountains with 6 climbs each, and a 108 m wall through the colours of the first six that remembers how far you got.
- The last three mountains each bring something new. Crumbling holds (cracked and red) break after a few seconds under a hand and grow
  back. Gusts push the body and tire the arms: pennants and leaves stir first, and the rhythm never varies. Water makes holds slippery
  and leaves the hands wet for a while; the last climb has all three.
- Arms tire when they do the work: forearms redden, tremble and sweat, and pull with less strength. Standing well on the feet
  brings them back, without any clock. A jump costs strength and needs both feet.
- Falling is soft: the rope catches, and the climber is back at the last ring. No timers, chance, payments or missions.
- Each climb gives one piece of clothing or gear, shown beside it on the map beforehand. A climb without a fall gets a gold dab.
- Tap a hold instead of dragging to send the limb that suits it. Drag the body to lean. Two fingers look around and zoom.
- Tilting the phone moves the light over the ridges of the paint.

## Build

`./build.sh` makes `build/high-umber.apk` with Ubuntu's own packages (listed in the script). Set `UMBER_KEYSTORE` to the game's signing
key; an update must use the same key and a higher `VERSION_CODE`. The key is not in this repo.

## Layout

- `core/src/umber/sim`: the climber (forces shared over the holds, posture, leaps, rope), holds, and the routes' text format.
- `core/src/umber/gfx`: the paint. Every picture is made of knife strokes with relief, lit by one lamp; there are no other images.
- `core/src/umber/game`: map, wardrobe, climbing, touch. `core/src/umber/audio`: mixer and tunes.
- `android`: the app around it. `desktop`: the same game without a window, for checks and pictures.
- `assets/routes.txt` is made by `desktop/.../Routes`, which only keeps climbs that it has climbed with the real physics. **Make the
  routes again after changing the physics** (`./run.sh Routes assets/routes.txt`, then with a second argument for the big wall).
- `assets/strokes.bin` comes from `tools/strokes.py`, `assets/sounds.bin` from `tools/sounds.py`. Credits: `assets/SOUND-CREDITS.txt`.
- A route is one line: `height, seed, wind in cm/s²|middle and half width|holds|rests|streams`. The last number of a hold is its trait
  (0 firm, 1 crumbling, 2 wet). Wind and streams are left out where there are none.
- Gear is saved by its place in the lists in `Gear.java`: only add at the end.

## Checks

`./run.sh Glitch 4 3 600 out.png` compares each frame of a climb with the next, moved along with the view: anything that blinks or jumps
shows up as differing blocks (up to about 10 is normal movement). `JOPT=-Dlook=1` pinches and pushes the view, `JOPT=-Dbody=1` watches the joints.

`./run.sh Lazy` climbs like someone who only pulls and jumps for the highest hold. It should top the first two climbs and little else;
`Routes` keeps only climbs where it fails after that, and picks those that make the hardness rise from climb to climb. `-Dcare=true`
makes it a sensible beginner, who should top the first two mountains.

`Routes` takes `-Donly=" 4 35 "` to make only some climbs again and `-Dsalt=1` for other designs. Climbs with wind are played from two
moments of its rhythm.

`./check.sh` lets a shaky finger climb everything through the touch screen, and throws random touches at it.
`./run.sh Tour out.png 540 1170 run:2 still` takes pictures; see the words in `Tour.java`. `./run.sh Icon android/res` paints the icon.
