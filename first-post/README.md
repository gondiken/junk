# Football in Style

Called First Post up to version 1.7, Postcard FC in 1.8 and Football by Mail in 1.9; the folder, the app id and the signing key kept their names so that updates still install.

An Android football game about the last touch before the goal, and the two before that. You carry the mail between twelve islands
and play for each island's team. Draw a line from the ball and it follows it; your players run and pass by themselves until the move needs you.
Pinch to look closer or wider, move two fingers together to move the view, slide one finger in a circle to turn it round the ball.

- 120 story moves on twelve islands, plus 144 free-play moves in three strengths. Any goal can be watched again.
- The whole field is there, though every move attacks one goal: the other end (`Island.build2`, `Play.behind`) is only drawn while it is in the picture.
- The world waits while you draw. Lost balls are taken back for free, as often as you like.
- No timers, payments, adverts, missions, chance or network. Kits, boots, balls and ribbons come at fixed numbers of stamps.
- The look: a line-engraved postage stamp, printed live by `core/src/far/gfx/Shaders.java`. Each island has three inks (line, tint and
  one spot colour); only the players, the ball and your ribbon are in full colour. Lines belong to scenery, sky and shadows; the grass behind the players has few and
  faint ones, so that long play is easy on the eyes.
- The ball obeys gravity, drag, spin, turf and posts (`core/src/far/sim/Ball.java`); the line shown while drawing is the path it will take.

- A lost ball is not the end: defenders clear it when they are pressed and pass it when they are not, keepers punt or throw it out, and when it
  falls to your side the attack goes on (`core/src/far/sim/Field.java`, from `spill`).
- Every story match has a score and a minute; giving the ball away can end in a goal at the other end.
- Offside counts, judged from the picture in which the pass is drawn (`Field.call`). An orange line shows where it lies, a pennant on their head and a ring mark whoever is beyond it, and a linesman runs along; after an offside
  pass the game goes back to the moment it was played and looks along the line.
- Players choose how to touch the ball (`core/src/far/sim/Touch.java`): fourteen places on either foot, from the laces over the inside and the
  outside to the heel and the sole, picked by where they are heading, where the ball is to go, how far, how high, with what bend and who is near.
  They play it first time when they are pressed or in front of goal, and bring it under control with foot, thigh or chest when they are not.
- A touch from an awkward position is harder: less pace and bend, and a line that swings slowly about the finger, more so the more awkward it is. No chance in it.
- The band (`core/src/far/audio/Sound.java`) is computed from the songs in `Song.java`: eight for the menus, six for goals, each with its own groove
  and instruments, and played by others the next time round. Every visit to the menus and every goal has the next one. In a match there is only
  a quiet drum.
- Nothing goes through anybody (`Field.met`): a ball at somebody's feet or against their body is played by them or comes off them. Headers are
  fought for (`Field.above`): time to get under the ball, a run at it and a good leap win them, and a defender has the easier job. Legs push only
  so hard (`Man.weigh`).
- Forwards play to the offside line (`Field.mate`): they wait a step on their own side of it, check back, and burst past it as the pass is hit. They see the
  line move a moment late, so defenders who step up together can still catch them. Defenders hold one line, as high as real ones do for that place of the ball (`Field.stands`).
- A line from the ball says where; tapping the ball first says how: one tap and the next touch goes through the air (the ribbon stands up in an arch),
  one more and it stays on the ground. Untouched, whoever strikes it chooses (`Field.choose`).
- The ball is out when all of it is over all of the painted line, decided in one place (`Ball.out`) for every way it can get there. Nobody stands nearer than
  9.15 m to a free kick or a corner, nobody takes one to themselves, and offside is judged afresh at every touch.
- Two people on their way into each other step round (`Field.apart`). A wall jumps at a shot and breaks up at a pass.
- Players think for themselves: rivals press, cover, mark and lunge each at their own moment, team-mates overlap, drop deep and drag markers away.
- Their bodies are solid. `core/src/far/gfx/Flesh.java` moves every limb with [ODE4J](https://github.com/tzaeschke/ode4j), a Java version of the
  Open Dynamics Engine, so people push past, stumble and jostle instead of going through each other. Keepers in a dive and defenders in a slide are
  let go: gravity, the grass and their own muscles decide how they land, roll and stop, and they get up from there. It changes how they look, not where the ball goes.

## Build

    ./build.sh          # build/first-post.apk; the comment at the top lists the Ubuntu packages it needs
    # Runs on Android 8 or later.
    ./check.sh          # desktop checks: rules, sounds, shaky lines, all moves drawn by touch on four screen shapes, random input

An update must be signed with the same key (`FIRSTPOST_KEYSTORE`) and have a higher `VERSION_CODE`, or the phone refuses it. The
key is not in this repository.

## Layout

- `core/` is the game in plain Java: `sim` (ball, players, outcome), `gfx`, `audio`, `game` (screens, story, gear).
- `android/` is the phone shell. `desktop/` runs the same renderer without a window:
  - `far.desktop.Tour out.png 400 867 tap:200:680 run:3 still ...` drives the app and takes pictures,
  - `far.desktop.Maker` designs the moves in `assets/moves.txt` and proves that each can be finished,
  - `far.desktop.Scene` lays a whole move out as pictures, `far.desktop.Dive` follows one player of it closely, `far.desktop.Limbs` looks through every move for sliding feet and jerks,
    `far.desktop.Shoves` for limbs that go through somebody else, `far.desktop.Bones` for joints past their end, limbs held as no real person holds them and balls played by nobody, `far.desktop.Teams` sets where our forwards and defenders stand beside two real matches, `far.desktop.Defence` compares how fast attackers near goal play the ball on, how near defenders stay to them and where their clearances go, `far.desktop.Duel` counts balls that pass through people, headers won and goals by distance,
    `far.desktop.Passes` draws passes as a finger would and fails when the player a pass was promised to does not play it, or when a ball bends in a way the foot that struck it could not,
    `far.desktop.Referee` watches attacks with the laws of the game in hand: written from the laws, with its own measurements of the pitch, sharing no code with the rules it judges,
    `far.desktop.Skins` measures how far skin is stretched at every neck, shoulder, elbow, hip and knee, `far.desktop.Through` counts people who run through each other, `far.desktop.Handball` counts balls that lie in an arm or sink into a body,
    `far.audio.Band [folder]` checks the songs and writes them out to listen to,
  - `far.game.IconArt android/res preview.png` draws the icon, `far.desktop.Letters` bakes the typeface.
- A pass with more bow than grass allows, or one swung in from the wing, is lifted and curls (`Field.cross`). A ball in the air near goal
  may be volleyed, met with an overhead kick or, very rarely, a scorpion kick (`Field.trick`, drawn by `Motion.flung`); which one
  follows from height, position and room, never from chance. `core/src/far/gfx/Limits.java` keeps every joint within what people can do.
- The kicks are cut by `art/sounds/kicks.py`; `assets/sounds/SOUNDS.txt` says from what.
- `assets/people.bin` holds the two bodies with their kits. They are MakeHuman's (CC0), reshaped and dressed by `art/people`.
  How they walk and run comes from recordings of real people (the motion files of [pybullet](https://pypi.org/project/pybullet/), zlib licence),
  turned into the tables of `core/src/far/gfx/Gait.java` by `art/motion/strides.py`; how they celebrate, wait, sulk and kick follows
  recordings from the Carnegie Mellon motion capture database, packed into `assets/clips.bin` by `art/motion/clips.py`; `core/src/far/gfx/Motion.java` joins these up and computes the rest; `core/src/far/sim/Reel.java` films each move so it can be wound back and watched.
- Dives, landings, getting up, slides, blocks, volleys and overhead kicks are whole football movements (`core/src/far/gfx/Stunt.java`, `assets/stunts.bin`, packed by
  `art/motion/stunts.py`) from [Google Research Football](https://github.com/google-research/football), animated by Bastiaan Konings Schuiling for Gameplay Football; `assets/motion-license.txt` has the terms.
- How odd is a pose? `art/motion/people.py` gathers how people hold their legs and arms in 1,242 recordings. One half of the people is in `assets/habit.bin`: `core/src/far/gfx/Habit.java`
  bends limbs back that no one of them would hold that way. The check, `Bones`, uses all of them (`desktop/people/limbs.bin`) and shares no code with the game.
- `art/play/matches.py` measures real attacks from the [Metrica Sports sample data](https://github.com/metrica-sports/sample-data); only the resulting numbers are used here.
- `assets/sounds/SOUNDS.txt` and `assets/font-license.txt` hold the credits for the recordings and for Bitstream Charter, `lib/LICENSES.txt` those for the physics engine in `lib/`.
- The data used in this project was obtained from mocap.cs.cmu.edu. The database was created with funding from NSF EIA-0196217. (bvh files by Bruce Hahne)
- Gear is saved by its place in the lists in `Gear.java`: only add new pieces at the end.
