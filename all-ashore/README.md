# All Ashore

A role-playing adventure for Android, painted in loose brushstrokes that never quite hold still. One night the sea vanished and left every ship
on the sand. Nell has a hook and a rope, and opens the way from wreck to wreck so that everybody can walk to land. No timers, payments,
adverts, luck or network.

- Drag to run; she jumps at edges by herself. Touch a thing to hook it, hold on to hang and swing, let go to fly.
- The one rule: you are tied to what you hook, and the heavier one stays. Light things come to you and can be thrown; you go to heavy ones.
- The water comes back again and again. Dark sand is the sign: be up high.
- 54 stretches in seven parts, six great creatures, eight short lessons, 41 pieces of a torn painting. A great creature can be torn or set
  free, people can be brought along or lost, and three times Nell is asked something that is hard to answer truthfully. All of it changes what
  she can do, who walks with her and how it ends.

The code (`Story`, `Levels`) gives the story away.

## Build

`./build.sh` makes `build/all-ashore.apk` without Gradle or the Android SDK; the needed Ubuntu packages are named in it. Give the signing key in
`ASHORE_KEYSTORE` (it is not in this repository) and raise the version code for every update.

## Check

`./desk.sh` compiles everything for the desktop, `./run.sh class arguments` runs a check without a phone:

- `ashore.desktop.Robots 0 53`: test players (good, late, slow, lazy) on every stretch.
- `ashore.game.Blows 0 9`: when the big two-colour frames come. `ashore.game.Script file`: everything that is said, which `art/voices.py` records.
- `ashore.game.Portrait /tmp/p 1080 24 .80 0`, then `art/icon.py /tmp/p android/res /tmp .53 .43 .74 .60`: the icon.
- `ashore.game.Faces out.jpg nell`: one face in six lights and moods.
- `ashore.game.Pupil`: a pupil who only follows the coach's hand. `ashore.game.Eyes 0 53`: how often something hides Nell.
- `ashore.game.Clip out.mp4 540 960 12 play 14 4 9 tear`: films a stretch from second 4 to 9 with its sound; `tale b 12 0 3` instead films a
  story picture. `SAVE=file` in the environment plays with that save, `COACH=1` shows the coach's words. `Duel folder 53 free 2`: a fight. `ashore.desktop.Tales folder b 12`: the story's pictures. `Desk`: play by typed touches.

## Layout

- `core/src/ashore/sim`: the world, the great ones, the stretches, a test player. No chance in it.
- `core/src/ashore/gfx`: the painter (`Paint`, `Shaders`). Every frame it draws the scene small and hidden, then paints over it with some 25,000
  brushstrokes in four layers, big to small, that follow the shapes and are redrawn a few at a time. `Rim` adds the rough outlines, `Wild` the
  glitches, `Lines` marks and effects. A slow phone gets fewer strokes. `People`, `Rig`: bodies, faces and joints.
- `core/src/ashore/game`: pages (`App`), camera and pictures (`Scene`), what is said (`Story`), its great sights (`Views`), saving (`Save`: only add at the end).
- `core/src/ashore/audio`: music and sounds. `android`: the shell. `desktop`: checks. `art`: scripts that make `assets`.

People: MakeHuman (CC0). Movement: mocap.cs.cmu.edu, made with funding from NSF EIA-0196217. Letters: Caveat Brush (OFL). Recorded
instruments and sounds: see the credits in `assets`.
