# Tidefolk

A calm drafting and auto-battle game for Android phones, set in tide pools. You and a keeper take turns picking
creatures from two visible lines, place them on the sand, and watch the battle play out by itself.

It is an original game in the drafting auto-battler genre: its own creatures, people, places, art, sound and rules.
It has no purchases, currencies, chests, timers, streaks, notifications, ads or network access, and nothing in the rules
is random.

It looks like gyotaku, the Japanese craft of printing fish with ink on paper: creatures are pressed ink, shores are ink
wash on eight kinds of handmade paper, and the interface is brush strokes, torn sheets and seals. Yours are printed in
vermilion, theirs in indigo. A creature that falls leaves its print on the paper.

- **The line:** six cards in a fixed order, three on offer. The one that is picked goes to the back.
- **Creatures:** 21, each with its own behaviour. A second card on the same creature makes it grow.
- **Journey:** 8 shores with 6 keepers each. Four wins open the next shore. Every first win brings one thing that is
  named beforehand: 13 creatures, 12 keepsakes, gold leaf for all 21 creatures and 2 inks.
- **Puzzles:** 36 set problems with few answers. **Free match:** any keeper, any shore, six strengths.
- **Fair opponents:** they see what the player sees and use the same numbers; stronger ones only think further.
- **Comfort:** take back picks, gentle, even or keen opponents, three battle speeds, unfinished matches are kept.

## Build

No Android Studio or SDK download is needed, only Ubuntu/Debian packages:

```sh
sudo apt-get install openjdk-21-jdk aapt apksigner zipalign dalvik-exchange libandroid-23-java zip
TIDE_KEYSTORE=/path/to/key VERSION_CODE=3 VERSION_NAME=2.1 ./build.sh     # makes build/tidefolk.apk
./check.sh     # automatic checks; see the file for the other modes
```

Android 6 or later. To update an installed copy and keep its progress, sign with the same key and raise `VERSION_CODE`.
The key is not in this repository.

The code keeps to Java 8 without lambdas, because of the packaged dex tool.

## Files

- `core/src/tide/sim`: creatures, keepsakes, the field and the battle, at a fixed 30 steps a second
- `core/src/tide/game`: match rules, opponents, journey, puzzles, screens, touch and saving
- `core/src/tide/gfx`: modelling, animation, shores, shaders, interface shapes and text
- `core/src/tide/audio`: effects, ambience and music, all synthesized
- `android`: the app shell. `desktop`: checks, balance tools, a robot that plays by touch, and the icon
- `assets/font.bin`: Zen Antique Soft, Kaisei Decol and Yuji Boku as one distance-field atlas, made by `BakeFont`
  (license in `assets/font-license.txt`)
- `assets/paper.bin`: the brush and paper textures, made by `BakeTextures`

After changing a creature's numbers, run `./check.sh balance` and `./check.sh career`, and make the puzzles again.
