# Sunday Tennis

A calm tennis game for Android phones, played with one thumb. Swipe to hit, tap to move. It is a native app that
draws with OpenGL ES and reads touch directly, so a swipe counts on the very next frame.

It is an original game in the swipe-tennis genre: its own places, people, art, sound and rules of progress. It has
no purchases, currencies, chests, timers, streaks, notifications, ads or network access.

- **Circuit:** 8 places with 5 opponents each, all with their own way of playing. Beating three opens the next place.
  Each place also has a club day, three short matches in a row.
  People you have beaten keep practising, so rematches get a touch harder.
- **Matches:** first to 5 or 7 points, or a set to 3 or 6 games with real tennis scoring.
- **Practice:** 8 drills with a marked target, and a free rally with no score and no end.
- **Player:** 8 playing styles and 6 attributes to train. One practice point per finished match, win or lose.
- **Gear:** rackets, strings and shoes that each give something and take something, plus outfits and balls just for
  looks. Everything is earned by winning, the list always says how, and nothing is random or can be lost.
- **Comfort:** game pace, opponent strength, footwork help, line safety, landing marks, an option for opponents to wait
  for a tap, and separate volumes for play, place and music.

## Playing

- **Hit:** swipe where the ball should go. A longer swipe lands deeper, a faster one hits harder, a curved one bends,
  and a downward one slices.
- **Move:** tap the court.
- **Serve:** swipe towards the lit box. The circle under your player fills and empties; full gives the cleanest serve.

While the finger moves, a string of small balls shows the path the shot will take. In the first lesson the ball hangs in
the air until it is swiped, so there is nothing to read first.

## Look

Everything on the menus is painted on a court seen from above: white lines, stencil lettering, the yellow of a new ball for
what matters now, and leaf shadows moving over it. Each place lends its court colour. Gear is the same 3D model the
players carry, lying on the ground, and portraits are photographs of the real characters.

## Build

No Android Studio or SDK download is needed, only Ubuntu/Debian packages:

```sh
sudo apt-get install openjdk-21-jdk aapt apksigner zipalign dalvik-exchange libandroid-23-java zip
./build.sh     # makes build/quiet-court.apk
./check.sh     # automatic checks; see the file for the other modes
```

Copy the APK to the phone and open it to install (Android 6 or later). To update an installed copy and keep its
progress, sign with the same key: `QC_KEYSTORE=/path/to/key ./build.sh`, and raise `VERSION_CODE`. The key is not in
this repository.

The code keeps to Java 8 without lambdas, because of the packaged dex tool. Calls newer than Android 6 go through
reflection, because of the packaged platform library.

## Files

- `core/src/qc/sim`: ball flight, shots, players, scoring and the computer opponents. No drawing, fixed 120 steps a second
- `core/src/qc/gfx`: the renderer, characters and their animation, the 8 places, interface shapes and text
- `core/src/qc/game`: swipes, matches, screens, opponents, equipment and saving
- `core/src/qc/audio`: mixing, the sound of each place, and music
- `android`: the app shell
- `art/people`: makes the characters, clothes, rackets and leaves (`assets/models.bin`, `assets/leaves.bin`)
- `art/sounds`: cuts and tunes the recordings into strikes, bounces, steps and places (`assets/sounds.bin`)
- `desktop`: checks, tuning tools, off-screen pictures, and `Icon`, which draws the app icon with the game's own paint
- `assets/font.bin`: the two typefaces as distance fields

## Credits

- Body shapes start from the MakeHuman base mesh and targets (CC0), heavily restyled
- Sounds are recordings from Tennix (public domain), Freesound (CC0), sounds-for-focus and earshot (both MIT), see
  `assets/sound-license.txt`
- Stardos Stencil and Barlow Semi Condensed (SIL Open Font License), see `assets/font-license.txt`
