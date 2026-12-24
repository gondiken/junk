# Cathedral Curling

The game was first called Glass House; the folder and the app id keep that name so that updates still install.

A curling game for Android, played offline against the computer or with a friend on one phone. The stones are cut glass, the target is a
rose window frozen into the ice, the players are robed animals thrown on it as coloured light.

- Swipe up from anywhere to aim: the path of light shows where the stone will go and what it will hit. Lift to throw.
- Tap to turn the handle, which bends the path the other way.
- Rub the ice while your stone slides: it runs further and straighter.
- Stones nearer the middle than the other side's nearest count. The ring in your colour shows who leads.

Six halls with four rivals each, 36 one-stone puzzles, and stones, glass, brooms and players to win, each shown before the match.
No ads, payments, timers or chance.

## Build

    ./build.sh          # build/glass-house.apk; the packages it needs are listed at its top

Set `GLASS_KEYSTORE` to the release key. An update must be signed with the same key and have a higher `VERSION_CODE`.

## Check

    ./check.sh          # solves every puzzle; a robot with an unsteady finger plays every rival
    ./desk.sh && ./run.sh gh.desktop.Tour out.png 540 1170 save=taught wait=1 shot    # stills, see Tour.java
    ./run.sh gh.game.Monkey 1 60    # random touches

## Layout

- `core/` the game in plain Java: `sim` (ice, stones, the rival's thinking), `game` (rules, screens), `gfx`, `audio`
- `android/` the thin Android shell
- `desktop/` the same game on a computer, for the checks
- `tools/` the Python that made the art, icon and sounds; `glass.py` is the stained glass renderer
- `assets/sounds/SOUNDS.txt` and `assets/font-license.txt` name the sources of sounds and type

Physics: the stone slows a little less the faster it goes and drifts sideways more as it slows, as on real pebbled ice; a soft throw
takes about 10 s and bends about 1.3 m. The numbers are in `core/src/gh/sim/Ice.java`.

Gear is saved by its place in the lists in `Data.java`: only add new items at the end.
