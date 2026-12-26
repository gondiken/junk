# Rule in Style

A calm turn-based strategy game for one Android phone or tablet. The world is a hand-knotted carpet: land nobody has seen is bare warp, exploring
ties it in, and at the end the finished carpet, with a border that tells the story of the game, goes to a gallery.

- **One currency.** Every turn brings threads. Each tap weaves one thread into something on the carpet (a field, a road, a town, a soldier, a
  pattern to learn), and what is half done stays half woven. So something is always nearly finished.
- **A race for stars.** When somebody reaches the goal, everybody gets one last turn and most stars wins; or most stars when the carpet's rows run out (14 to 30 turns, about a quarter to half an hour). Stars come from the
  size of towns, gardens, wonders that only one people can finish, and four honours that go to whoever leads. There is no mopping up.
- **Rivals** play by the same rules, know only what they have seen, and have moods with reasons: presents and shared roads make friends.
- **Fights are exact**: small numbers of hearts, no chance, shown before you strike. A friend beside the enemy adds one, shelter takes one off.
- **A journey of twenty worlds**, each with a rule or a land of its own, and free games. Wins bring peoples and borders for the carpets.
- **The cat** guides the first world, gives a hint when asked, teaches ten short lessons that only their idea solves, and says after each game what
  made the difference. It can be switched off.
- No chance once a world is drawn, no timers, payments, missions or reasons to come back every day. A game is kept after every move.

## Build

`./build.sh` makes `build/rule-in-style.apk` with Ubuntu's own packages (listed in the script). Set `RULE_KEYSTORE` to the game's signing key; an
update must use the same key and a higher `VERSION_CODE`. The key is not in this repo. Needs Android 6 and OpenGL ES 3.

## Layout

- `core/src/rule/sim`: all rules (`World`), the map maker (`Land`), the computer players (`Mind`), a world as one line of text (`Store`).
- `core/src/rule/gfx`: a grid of knots (`Cloth`), the pictures tied into it (`Motifs`), the shaders that turn knots into wool (`Loom`), colours (`Look`).
- `core/src/rule/game`: pages (`App`), one game (`Table`, drawn by `Rug` and `Panel`, ended by `After`), lessons (`Lesson`), the twenty worlds (`Worlds`),
  all words (`Say`), buttons (`Ui`), what is kept (`Save`). `core/src/rule/audio`: mixer and tunes.
- `android`: the app around it. `desktop`: the same game without a window, for checks and pictures.
- `art`: makes everything in `assets`: `motifs.py`, `letters.py`, `sounds.py` (takes the mp3 folder of npm `@storytype/sounds-earshot` 1.6.1 and the
  assets folder); `icon.py` cuts the icon that `./run.sh Icon` knots. Needs numpy, scipy, pillow, ffmpeg.
- Peoples, borders and worlds are saved by their number: only add at the end.
- Sound credits: `assets/sound-credits.txt`. Lettering: Reem Kufi and Atkinson Hyperlegible Next (`art/fonts`, both OFL).

## Checks

- `./check.sh`: lessons (the idea wins, careless moves don't), random fingers with restarts and lost screens, robots of different skill on all twenty
  worlds, and a tournament between ways to play.
- `./run.sh Words 1 5`: everything the cat says in worlds 1 to 5, the last turn apart, and any words that do not fit their labels.
- `./run.sh Tour out.png 1080 2340 0.4 press play wait 1 shot cat 3 shot`: pictures of anything; the words are in `Tour.java`.
