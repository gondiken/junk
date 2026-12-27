# Heist in Style

A native Android puzzle game drawn as X-ray film. You see through everything: walls, safes, suitcases, people. Draw a way for each thief with a
finger, press GO, and all of them move at once. Whoever is caught shows you where and why, and you change the plan.

- 48 story jobs in 8 buildings, each building with new tricks.
- Endless jobs: a stock made beforehand, then the phone makes its own. Every job is solved by the game before you see it.
- You're the guard: place guards and alarms, and the gang looks for a way through.
- Offline, without purchases, timers or chance.

## Build

`./build.sh` makes `build/heist-in-style.apk` with Ubuntu packages only (see the top of the script). Pass the signing key as `HEIST_KEYSTORE` and its
password as `HEIST_KEYPASS`; `VERSION_CODE` and `VERSION_NAME` set the version. The key is not in this repository. An update needs the same key.

## Layout

- `core/src/heist/sim/`: the rules. `Job` (a building), `State` (one quarter of a second), `Plan`, `Night` (plays plans), `Solver`, `Maker` (makes jobs).
- `core/src/heist/game/`: the game. `App` (screens), `Play` (planning and film), `Coach` (first words and the idea button), `Guarding`, `Scene` (houses),
  `Cast` (people), `Stage` (story), `Save`.
- `core/src/heist/gfx/`: X-ray drawing (`Xray`), handwriting (`Pen`), bones (`Rig`, `People`). `core/src/heist/audio/`: sound and songs.
- `android/`: the app around it. It draws at a lower resolution when a phone is too slow.
- `art/`: scripts that make `assets/`. `campaign.txt` holds the story jobs, `made/` the jobs found so far.
- `desktop/`: checks.

## Checks

`./desk.sh` compiles for the desktop, `./run.sh <class> <arguments>` runs. Jobs count from 0, endless ones from -1 down.

- `heist.desktop.Proof 0 48`: every job can be won by the strict rules.
- `heist.desktop.Ideas 0 48`: every job can be finished with the idea button alone.
- `heist.desktop.Robots 0 48`: plays jobs by touch. Jobs 11, 25, 36, 41 and 44 are beyond the robot, which draws one thief at a time and cannot wait inside a vent.
- `heist.game.Joints 0 48`: holds every arm and leg against recordings of real people that the game does not use. Needs `../first-post`.
- `heist.desktop.Bake 6`: makes jobs that are missing and writes `assets/jobs.txt`. Run it after changing `art/campaign.txt`.
- `heist.desktop.Retime`: after a change of the rules, times all made jobs again and removes those that cannot be won. `heist.desktop.Monkey 1 60`: random touches.
- `heist.game.Lazy 0 48`: which jobs need no plan at all.
- `heist.desktop.Hear`: how loud songs and scenes are. `heist.desktop.Pad`: plays by touches given in words and takes pictures.

## Credits

- Bodies: BodyParts3D, (c) The Database Center for Life Science, CC BY 4.0, by way of `open-anatomy-3d`, simplified here.
- Movement: CMU Graphics Lab Motion Capture Database (mocap.cs.cmu.edu, funded by NSF EIA-0196217), partly by way of DeepMimic and PyBullet.
  Where elbows point (`assets/elbows.bin`) comes from the same recordings by way of `first-post/`.
- Handwriting: Kalam, Indian Type Foundry, SIL Open Font License.
- Songs and sounds: `assets/sound-credits.txt` (tonejs-instruments CC BY 3.0, Versilian Community Sample Library CC0, earshot MIT and the recordings behind it).
- Opus decoder: Concentus, licence in `lib/`.
