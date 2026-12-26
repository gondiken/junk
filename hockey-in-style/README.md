# Hockey in Style

An ice hockey game for Android phones and tablets. The players are carved ivory chess pieces on skates, the rink is black
lake ice, and everything around it is engraved. Three against three with a keeper each, one finger, no internet, no ads,
no purchases, no chance.

- **Drag** to skate, **swipe** to pass or shoot (faster swipe, faster puck), **tap** a team-mate to pass or to change to him.
  Without the puck, a swipe is a lunge.
- **The rule that decides most goals:** a keeper covers the goal when he stands still, but he slides after the puck late.
  Pass across and shoot before he is there. The part of the net that is open turns gold, for both teams, and it is true.
- **The ice wears:** skates turn black ice white, and white ice slows the puck. Coach Tusk, a walrus, sweeps it between periods.
- 36 teams in six places. Each place adds something: planks, stones, wet pools, sloping ice, soft ice.
- Every win brings one thing you were shown before: six kinds of pieces to recruit, stains, sticks, pucks, shields.
- The coach teaches eight ideas on the ice, one before a match at most. All can be played again from his page, and he can be
  switched off there or in the pause.

Rules that differ from the real sport: three skaters, three periods of 45 seconds, seven goals end a match, next goal wins (and if nobody scores for one more period, the keepers go home)
after a draw, no offside and no icing on a pond, and lunging at someone when the puck is elsewhere costs 14 seconds off the ice.

## Build

`build.sh` says which Ubuntu packages it needs (no Android SDK, no Gradle).

    HOCKEY_KEYSTORE=/path/to/signing.keystore ./build.sh      # build/hockey-in-style.apk

An update needs the same key and a higher `VERSION_CODE`.

"Rivals: gentle" on the page before a match and after a loss makes every team slower, with the same prizes; it is always shown and never switched by the game itself.

## Look and check on a computer

    ./check.sh /tmp/pictures                    # everything below, a few minutes
    ./run.sh Tour OUT 540 1200 home road3 rival7 team2 coach lesson4 prize2 nets0@3 match12@8     # pictures of pages
    ./sim.sh game.Hands 3 5 OUT                 # a robot with fingers plays through the app and photographs it
    ./sim.sh game.Robots 8 planner              # goals and wins of robot players on all 36 matches
    JOPT=-Ddef=7 ./sim.sh game.Hold 20           # goals let in when getting in front of him and lunging (7, what the coach says), only staying there (3), standing in the pass (5), chasing (1), rushing carelessly (6), doing nothing (2)
    ./sim.sh game.Gold 6                         # shoots at every gold shown while carrying: does it keep its word, also from the side?
    ./sim.sh game.Dodge                          # does turning round when a rival leans back help, and how the puck is lost
    ./sim.sh game.Passes 3                       # does the red ring on a team-mate tell the truth, and what looking at it is worth
    ./sim.sh game.Lazy 3                         # do never passing, or blind shots from afar, get as far as playing properly?
    ./sim.sh game.Lines learner 8                # is every piece that can be won worth having?
    ./sim.sh game.Tune 0 6 10                    # wins against better and worse versions of teams 1 to 6, to set their levels
    ./sim.sh game.Human 60                       # wins of a player with ordinary, late and crooked hands on every match; the teams' levels were set with it
    ./sim.sh game.Human 24 12 24                 # the same for teams 13 to 24, made better and worse
    ./sim.sh game.Pupils 2                      # does lesson 2 let the right idea pass, and only that?
    ./sim.sh sim.Truth                          # is the gold in the net true?
    ./sim.sh sim.Past                           # how far from the keeper do goals go past?
    ./sim.sh game.Listen                        # levels and tunes in the real mixer
    ./sim.sh audio.Songs /tmp/songs             # wrong notes and loudness of every song; with a folder, writes them as WAV files
    ./sim.sh game.Reader 4                      # can somebody who only shoots 0.3 s after seeing gold win?
    ./sim.sh game.Across 6                      # how often rivals shoot, and after a pass across
    ./sim.sh game.Stall 4                       # does the puck ever get stuck, or a match never end?
    ./sim.sh game.Monkey 1 10                   # ten minutes of senseless presses

`run.sh` needs EGL and OpenGL ES 3 (Mesa's software renderer will do).

## Layout

- `core/src/bone/sim` the rules: puck, skaters, keepers, how teams think. No pictures, 120 steps a second.
- `core/src/bone/game` pages, match on the glass, coach, teams, gear, saving.
- `core/src/bone/gfx`, `core/src/bone/audio` drawing (OpenGL ES 3) and mixing. The songs are written as text in `audio/Song.java`, and `audio/Band.java` plays them while the game runs.
- `android` the phone around it, `desktop` the checks.
- `art` makes the assets: `pieces.py` carves the figures (needs Blender's `bpy`), `icon.py` the icon, `sounds.py` the sounds and drums, `music.py` the notes of the band.
- `assets/sound-credits.txt` where the sounds come from, and the licences of the fonts are next to them.
