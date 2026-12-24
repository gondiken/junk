# Quiet Court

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
- **Serve:** swipe up as the ring around your player opens fully.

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
- `core/src/qc/audio`: effects, ambience and music, all synthesized
- `android`: the app shell
- `art`: the app icon as SVG, and the script that renders it into `android/res`
- `desktop`: checks, tuning tools and off-screen pictures
- `assets/font.bin`: Quicksand as a distance-field atlas (license in `assets/font-license.txt`)
