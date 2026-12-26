# Shine in Style

An adventure for Android in which the whole world is a mosaic. You carry the only light, and you throw it. No timers, payments,
adverts, luck or network.

- Drag to walk. Tap or flick to throw the flame, tap again to call it home. Hold to aim along a dotted line.
- A picture stands still in the light. The hollow people only move in the dark, and while your flame is away, you are in the dark.
- Gold sends the flame on, and stronger. Dark walls send it home.
- A hollow person who is hit often enough fills up with stones again and walks home. Nobody is lost for good: whoever you missed
  is still there when you come back.
- 45 rooms in six lands, five great ones to meet, seven short lessons, and twelve hidden rooms that open as people come home. What you decide about the great ones changes what
  you can do, who walks with you and how it ends. The story is told by the pictures and by the play; words are few.

The code and `assets/rooms.txt` give the story away.

## Build

`./build.sh` makes `build/shine-in-style.apk` without Gradle or the Android SDK; the needed Ubuntu packages are named in it. Give
the signing key in `SHINE_KEYSTORE` (it is not in this repository) and raise `VERSION_CODE` for every update.

## Check

`./check.sh` lists its checks: test players for every room, lamps, reach, random fingers, pictures of any page and sounds.

## Layout

- `core/src/shine/sim`: rooms, people, flame, great ones. No randomness that decides anything.
- `core/src/shine/gfx`: every picture is a heap of separate stones; figures move their stones with 16 bones.
- `core/src/shine/game`: pages (`App`), what is said (`Story`), saving (`Save`, where people are kept by position: only add at the end).
- `core/src/shine/audio`: plays the tunes live and lets them grow with the danger. `android`: the shell. `desktop`: checks.
- `art`: scripts that lay the stones of `assets` from painted shapes, and cut the sounds.

Letters: Lilita One (OFL, `assets/font-license.txt`). Sounds: `assets/sound-credits.txt`.
