# Shadow Shepherd

A sheepdog game for one Android phone, played as a lamplit shadow theatre. Draw a line and the dog runs it; the flock keeps away from
the dog, keeps together, and has a mind of its own. Bring them through the land and into the fold.

- 36 valleys in 6 regions, with something new in almost every one: cliffs, stubborn rams, bridges, lambs, wolves, two folds, two dogs, a
  ram that charges the dog, valleys in the dark, geese and goats, a bell sheep that all follow, thunder, and gates that one dog must hold. Every sixth valley is a contest
  against another shepherd's dog for the same flock; in some a golden sheep counts three.
- Animals decide for themselves 60 times a second. A dog that creeps moves them; a dog that rushes scatters them. By a gorge that costs
  sheep, and strays are what the wolves wait for.
- Draw a line, or press and hold, and the dog runs straight there. A tap sends it carefully round the flock instead. Two fingers look around and zoom.
- No timers, chance, payments or missions. Each valley gives one thing to wear for dog, sheep, lamp or theatre, shown beside it on the road.
- Hardly any words: its name (called Wickfold until 1.0; folder, app id and code keep that), and two or three where something new begins, until that valley is won.

## Build

`./build.sh` makes `build/wickfold.apk` with Ubuntu's own packages (listed in the script). Set `WICK_KEYSTORE` to the game's signing
key; an update must use the same key and a higher `VERSION_CODE`. The key is not in this repo.

## Layout

- `core/src/wick/sim`: the land (distance grids, ways home), animals, dogs, wolves, and `Herder`, which plays the rivals and the tests.
- `core/src/wick/gfx`: the puppets (planted feet, joints), the shepherd, scenery, and the dyed land, all behind one lamp.
- `core/src/wick/game`: curtain, road, puppet box, play, touch. `core/src/wick/audio`: mixer and the seven tunes.
- `android`: the app around it. `desktop`: the same game without a window, for checks and pictures.
- `assets/lands.txt`: every valley, by hand; the words are explained in `Land.java`.
- `assets/art.*` and `tile.png` come from `tools/make_art.py`, `assets/sounds.bin` from `tools/sounds.py`. Credits: `assets/SOUND-CREDITS.txt`.
- Gear is saved by its place in the lists in `Gear.java`: only add at the end.

## Checks

`./check.sh` runs them all. `./run.sh Season` lets robots play every valley (`JOPT=-Dwho=mid_clumsy_rough_chase_tap`);
`./run.sh Maps out.png` draws the valleys, `JOPT="-Dwho=mid -Donly=5_15"` with a robot's tracks; `./run.sh Glitch out.png 17 15 16` looks for
anything that blinks or jumps; `./run.sh Tour out.png 540 1170 run:3 still` takes pictures, see the words in `Tour.java`;
`./run.sh Icon android/res` makes the icon.
