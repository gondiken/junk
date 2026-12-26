# Road to Cup

Called Kickabout until version 1.3. The folder, packages and app id (`kickabout.android`) keep that name so that updates install
over the old version with saves intact.

An offline 11-a-side football game for Android phones: a full, calm take on quick arcade football. Drag to run, one
thumb for pass, shoot and sprint, matches of a minute and a half to ten minutes against the computer.

There is nothing to buy or keep up with. No adverts, no accounts, no network permission. Every club, ground and setting
is open from the start, and every player can be edited.

- The Road: 40 matches that get slightly harder. Each win gives one named piece of gear (ball, boots, gloves, shirt
  design, ball trail or celebration) that is shown beforehand. No chance, timers, currency or missions, and losing costs
  nothing
- Quick match, a three-division league, a club cup, a nations cup, penalties, and an empty pitch to practise on
- Five levels (Gentle, Easy, Steady, Tough, Fierce) and three paces of play; the level never changes behind your back
- 30 invented clubs, 32 countries with invented players, and one club of your own (name, kit, line-up, abilities)
- Fouls, cards, free kicks, corners, penalties, golden goal and shootouts (fouls can be switched off)
- Goal replays, six grounds, recorded pitch sounds, own music, left-handed layout, three button sizes

Everything is drawn like a mid-century football poster: a few flat, grainy inks on cream paper, with menus laid out as a
printed match programme. `gfx/Shaders.java` holds the ink rules (grain, shine, overprinting, outlines), `ui/Ui.java` the
paper ones.

A coach teaches the basic strategy, and can be switched off on the Coach page or in the pause. Seven short lessons, one before some
matches of the Road and all of them on the Coach page, each set up a small situation that only the idea solves (`sim/Drill.java`,
`Coach.java`). `sim/Watch.java` keeps notes during a match: every goal gets a reason, and at half-time and the end the coach
says one thing. In play, the dots of a pass turn red from the point where someone will probably cut it out.

Beyond that the match explains itself with one colour rule, on the pitch and on the buttons: gold is the
player under your thumb, blue is the team-mate a button acts on, red is where a shot will go or the player to tackle.
Paths and targets show before a button is let go, and running with the stick is enough to kick off.

Code, art, names and music are original. Pitch and crowd sounds are layered from CC0 recordings (credits in
`assets/SOUNDS.txt`). The lettering is League Gothic and Barlow Semi Condensed (SIL Open Font Licence, texts in `assets/`).

## Build

No Gradle and no Android Studio. On Ubuntu or Debian:

    sudo apt install default-jdk aapt apksigner zipalign dalvik-exchange libandroid-23-java
    KEYSTORE=/path/to/signing.keystore ./build.sh      # writes build/kickabout.apk

The keystore is created on first use. **It is not in this repo; keep it**, because Android only installs an update over
the old version, saves included, when both are signed with the same key. Raise `versionCode` in
`android/AndroidManifest.xml` for each new release.

Needs Android 8 or newer with OpenGL ES 3.

## Layout

- `core/` the game, plain Java 8 with no Android in it
  - `sim/` the match: ball, players, rules, computer opponents, at a fixed 120 steps a second
  - `data/` clubs, league, cups, the Road and its gear, saving
  - `gfx/`, `ui/` drawing; every model and stadium is generated in code
- `android/` the thin phone layer: screen, touch, sound, files
- `assets/` sounds and the baked font; `tools/` the Python scripts that made them (numpy, scipy, pillow, fonttools)
  - `make_art.py` builds the app icon from renders made by `test/.../IconArt.java`, so it shows the game's own player
- `test/` runs on a desktop JVM

## Test

    javac -d /tmp/kb $(find core/src test/src -name '*.java' ! -name 'DeskGl.java' ! -name 'Look3D.java' ! -name 'IconArt.java' ! -name 'Tour.java')
    java -cp /tmp/kb kickabout.test.RuleTest   # 450 whole matches, leagues, cups and the Road, checked for impossible states
    java -cp /tmp/kb kickabout.test.SimTest    # score lines and statistics for each level

The coach has tests of its own. Run them after any change to the rules, because they check that what the coach says is still true:

    java -cp /tmp/kb kickabout.test.PlanTest   # does following the coach win matches? With everything, and without each idea
    java -cp /tmp/kb kickabout.test.DrillTest  # lessons taken by good, slow, idle and mistaken pupils; none may stall
    java -cp /tmp/kb kickabout.test.WhyTest    # the reason given for every goal, held against an outside record
    java -cp /tmp/kb kickabout.test.CutTest    # how often the line of dots is right about a pass

`Tour` opens every screen by touch, plays a match through the real touch controls and saves stills. It draws with a
real OpenGL ES 3 context, so it also needs the LWJGL 3.3 jars (core, opengles, egl and their natives) and Mesa:

    EGL_PLATFORM=surfaceless java -cp "/tmp/kb:lwjgl/*" kickabout.test.Tour out 1200 540 menus   # or play, pens, more, road, coach
