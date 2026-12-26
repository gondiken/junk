# Rockpool Rumble

Its first name was Tidefolk, which the folder, the app id and the file names keep so that updates install over older copies.

A calm drafting and auto-battle game for Android phones, set in tide pools. You and a keeper take turns playing
creatures from two open hands, place them on the sand, and watch the battle play out by itself.

It is an original game in the drafting auto-battler genre: its own creatures, people, places, art, sound and rules.
It has no purchases, currencies, chests, timers, streaks, notifications, ads or network access, and nothing in the rules
is random.

It looks like gyotaku, the Japanese craft of printing fish with ink on paper: creatures are pressed ink, shores are ink
wash on eight kinds of handmade paper, and the interface is brush strokes, torn sheets and seals. Yours are printed in
vermilion, theirs in indigo. A creature that falls leaves its print on the paper.

- **The hand:** each side holds a few creatures, open to both, and plays two a round. All cards come back for the next.
  Hands start at three cards and grow to five by the third keeper.
- **Shown, not told:** the first visit opens in a match, and buttons there carry marks. What a win brings is pictured
  between the two scores and joins the crew at once. A card shows its whole group; whoever is carried, placed or tapped
  shows whom they will go for (drops for those who shoot, an arrow for those who walk, ties for helpers); gold rings mean
  grown; a round won fills a ring.
- **The one rule:** every creature beats some and loses to others, so bring and play those who beat theirs. Gold under a
  card means it beats whoever stands in the gold ring, blue that it loses. This is fought out by the real rules
  (`Duel`), never written down by hand. Simulated players who follow it win far more than those who play at random.
- **The coach:** an old octopus with six lessons (`Lesson`), each a few small positions that only its idea wins. One is
  offered before a keeper it helps against; all can be replayed under Lessons. After a battle a few words say what
  decided it (`Reason`), and after a lost match there is a round to try again or a creature to bring. The coach can be
  switched off in the pause, under Lessons and in the settings; then a match has no words at all. Words stay short,
  plain and large enough for a child, and `./check.sh` tests that they are true.
- **Creatures:** 21, each with its own behaviour. A second card on the same creature makes it grow.
- **Journey:** 8 shores with 6 keepers each. Four wins open the next shore. Every first win brings one thing that is
  named beforehand: 13 creatures, 12 keepsakes, gold leaf for all 21 creatures and 2 inks.
- **Puzzles:** 36 set problems: place a whole hand so that it wins. **Free match:** any keeper, any shore, six strengths.
- **Fair opponents:** they see what the player sees and use the same numbers; stronger ones only think further.
- **Comfort:** take back picks, gentle, even or keen opponents, three battle speeds, unfinished matches are kept.

## Build

No Android Studio or SDK download is needed, only Ubuntu/Debian packages:

```sh
sudo apt-get install openjdk-21-jdk aapt apksigner zipalign dalvik-exchange libandroid-23-java zip
TIDE_KEYSTORE=/path/to/key VERSION_CODE=9 VERSION_NAME=2.7 ./build.sh     # makes build/tidefolk.apk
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
