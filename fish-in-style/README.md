# Fish in Style

A fishing game for Android, printed like a cyanotype: white shapes on deep blue, as the first sun prints of seaweed were made.
Drop a lure in front of a fish you can see, tempt it, strike when it bites, then read where it will bolt and
swipe the other way before it gets there. No
timers, payments, adverts, luck or network.

- Tap the water to cast there, or flick: a faster flick flies further. Short tugs make the lure dance.
- When a fish bites, pull up. A pale print of it slides to where it will bolt: swipe the other way in time and side pressure turns
  its head. The rings over it fill with every turn. When it leaps, swipe down (bow to it). When it swims at you the line goes
  slack: swipe up to reel in.
- A strong fish makes long runs, shown by a long row of prints. In open water let it run, it tires itself; stopping it costs line.
  Near weeds or roots it makes for them: hold it there, or it tangles the line.
- Misses, tangles and forced stops fray the line, and it stays frayed for the next fish until it breaks. In solo waters each
  fight also scares other fish into hiding, so it matters which fish you hook, in what order and where.
- Three hooks for a water: one for winning, one if no lure was lost, one if nothing went wrong in a fight. A swipe before the bolt counts twice.
- Each kind has its own taste in lures and its own way of fighting. Snags cut lines, and some fish know where they are.
- 36 waters in six regions. Every sixth is a match against a rival boat, won by the heavier catch.
- Wins give rods, reels, boats, hats and clothes. Every new kind becomes a print in the album.

## Build

`./build.sh` makes `build/fish-in-style.apk` without Gradle or the Android SDK; the needed Ubuntu packages are named in it. Give
the signing key in `FISH_KEYSTORE` (it is not in this repository) and raise `VERSION_CODE` for every update.

## Check

`./check.sh` with its options lets test players fish every water, plays the whole game on the touch screen with a robot thumb,
throws random fingers at the app, looks for pictures that jump, and takes screenshots by script. It runs the same code as the
phone.

## Layout

- `core/src/fish/sim`: water, fish, tackle, rivals. No randomness.
- `core/src/fish/gfx`: every scene is drawn as density, then `Paper` prints it in one last step; fish, people, scenery.
- `core/src/fish/game`: waters (`Journey`), prizes (`Gear`, saved by position: only add at the end), pages (`App`), saving.
- `core/src/fish/audio`: mixer. `android`: the shell. `desktop`: checks and test players.
- `art`: scripts that made `assets` (fish, plants, people, letters, sounds).

Letters: IM Fell DW Pica (OFL, `assets/font-license.txt`). Sounds: `assets/sound-license.txt`.
