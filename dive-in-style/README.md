# Dive in Style

A cliff-diving game for Android, painted like an ancient Greek vase. Press to crouch, let go to leap, hold to curl up and spin, let go to
open out and go in straight. Three dives, and a score to reach or a rival to beat. No network, no payments, no timers.

- The turn is real: the same push spins a curled-up body about four times faster than a stretched one, worked out from where the limbs are.
- The water shows a reflection of how the diver would go in if the finger let go now: bright is clean, dull rough, red flat.
- 10 points for every half turn; an extra for going backwards, off the hands, through a hoop, into the wreath, with a twist or in step with a
  partner. Straight in: half as much again. Crooked: half. Flat: nothing.
- 40 dives in 8 places, with something new in almost every one: wreaths, a springy plank, hoops, waves, rocks, standing backwards, twists, a
  swinging mast, dark water, handstands, gulls, a partner, wind. Every fifth is a contest against a rival; most of them then join you.
- Every dive gives one thing to wear or a diver to play, shown beside it on the road. Each place gives a vase with your own best dive painted on it.
- A trainer (`Coach.java`) says one short thing before a dive: what is new, what went wrong last time, or the plainest dive that would do.
  From level 16 he only speaks before the last dive, after a bad dive or after a loss.
- Everything explains itself: a card before each level and turn, every dive added up line by line, the sum of all dives at the end, a map that
  names each place, and the best dive painted on the vase moment by moment.

## Build

`./build.sh` makes `build/dive-in-style.apk` with Ubuntu's own packages (listed in the script). Set `DIVE_KEYSTORE` to the game's signing key;
an update must use the same key and a higher `VERSION_CODE`. The key is not in this repo.

## Layout

- `core/src/dive/sim`: the body (joints, weight, poses), the dive, and `Pilot`, whose finger dives for rivals, partners and the tests.
- `core/src/dive/gfx`: figures, places, water, ornaments and lettering, all drawn by code, then fired as a glossy pot by `Pot`.
- `core/src/dive/game`: title, road, wardrobe, shelf, play, the forty levels (`Level.java`), prizes (`Gear.java`: only add at the end).
- `core/src/dive/audio`: mixer and the four tunes. `android`: the app around it. `desktop`: the same game without a window, for checks.
- `assets/sounds.bin` comes from `tools/sounds.py`; credits in `assets/SOUND-CREDITS.txt`.

## Checks

`./check.sh` runs them all. `./run.sh Season 24` lets six kinds of test player dive everywhere (`JOPT=-Dlost=5` after five losses);
`./run.sh Lab` prints what can be done from each height; `./run.sh Tour out.png 540 1170 level:7 dive:2 rival:3:0.5` takes pictures, see the
words in `Tour.java` (`JOPT=-Ddone=20` starts with 20 dives won); `./run.sh Glitch out.png 4 8 15 7` looks for anything that blinks or
jumps; `./run.sh Icon android/res` makes the icon.
