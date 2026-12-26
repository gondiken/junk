# Dizzy Duel

(First called Whirligilt; the folder and the app id keep that name so that updates install over it.)

A game of fighting tops for Android, played offline against the computer. Everything is black lacquer, sprinkled gold and shell inlay.

- Swipe up to throw your top into the bowl; a faster swipe throws harder.
- Hold a finger in the bowl and the top leans and runs towards it. Leaning costs spin, more the longer it goes on, so let go to rest.
- Flick towards a rival to strike it. Strikes cost spin as well, but the one that is struck loses more.
- While the edge close behind a rival is lit gold, a strike can carry it out; anywhere else a strike mostly wastes spin. A red edge behind your own top means the same for you.
- Knock the rival over the rim, most easily where the edge is low, or keep spinning longer. With two rivals, the first to go gives you spin back. The ring around a top is the spin it has left.
- Two fingers zoom.
- The owl is the coach: six short lessons (strike on gold, get away from red, let go to rest, low edges, all three together, two rivals), a reason for every fall, a slow look back at a strike that decided one, and one card after a match that lists what decided each fall, and one tip. Its sign on the table opens a page with all lessons and a switch; in a bowl the sign turns it on or off.

Thirty bowls in five places, and at the end a long bowl where one rival follows another: eight in one go win the last top. The top of the first rival in each bowl is won with it and
turns vermilion. The petals under a top show how long it spins, how fast it runs and how hard it strikes: a broad foot runs fast and tires soon, a sharp one spins long and hardly moves, a toothed edge hits hard. No ads,
payments, timers or chance.

## Build

    ./build.sh          # build/whirligilt.apk; the packages it needs are listed at its top

Set `GILT_KEYSTORE` to the release key. An update must be signed with the same key and have a higher `VERSION_CODE`.

## Check

    ./check.sh          # fairness, play through the touch screen, random fingers, awkward touches, blinks and jumps
    ./desk.sh && ./run.sh gilt.desktop.Tour out.png 540 1170 'save=won=9;top=6;thrown=1' go=9 wait=1 shot    # stills, see Tour.java
    ./simrun.sh gilt.game.Tune    # what to add to the rivals in Match.ROAD after a change to the physics

In the table that `Robot` prints, the lazy players (still, chase, flick, tap) should fail after the first bowls, `plan` (what the coach teaches) should
win most matches with a share that sinks slowly, and `thumb` and `wild` (strikes without a plan) clearly fewer. `Truth` replays falls without the blow
the coach blames and counts how often the top would have fallen anyway. `Pupils` sends careful, slow, wild and idle players through every lesson.

## Layout

- `core/` the game in plain Java: `sim` (tops, bowls, rivals), `game` (the table, fingers, saving), `gfx`, `audio`
- `android/` the thin Android shell, `desktop/` the same game on a computer for the checks
- `core/.../game/Coach.java` and `sim/Trainer.java` the lessons; `game/Words.java` the plain print (Andika) on cards, made by `tools/print.py`; `tools/owl.py` draws the coach
- `tools/` the Python that made the art and sounds; the icon is drawn by `desktop/.../Icon.java`
- `assets/sound-license.txt` and `assets/font-license.txt` name the sources of sounds and type

The physics is in `core/src/gilt/sim/World.java`: each top is a full rigid body at 2400 steps a second, so leaning, circling, rising and
falling over come from the forces at its foot and edge. Tops are saved by their place in `Design.ALL`: only add new ones at the end.
