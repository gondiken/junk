# Rule in Style

A turn-based strategy game for one Android phone or tablet, in the spirit of the great civilization games. The world is laid in coloured cord on a
loom: land nobody has seen is bare strings, exploring lays it, everything built winds itself up from its first thread, and what is beaten comes undone.

- **One currency.** Every turn brings threads, and everything is made of them: 20 works, 14 kinds of figures, roads, 14 wonders. What is half paid stays
  half wound, so something is always nearly finished.
- **A race for stars.** When somebody reaches the goal, everybody gets one last turn and most stars wins; or most stars when the turns run out (30 to 100).
  Whoever is far ahead may call the last turn. Stars come from the size of towns, sights, wonders, honours, fairs, friends and dyes.
- **Choices that exclude each other**: 36 inventions in six lines of which only three can be followed to the end, three ages with three ways each, crafts
  for towns, founding (dearer every time) against growing into cities, wonders that open one after another and that only one people can finish.
- **Six peoples** with strengths and great beasts of their own. Rivals play by the same rules, know only what they have seen, and have moods with
  reasons: presents, dye swaps, alliances, demands, wars.
- **Fights are exact**: small numbers of hearts, no chance, shown before you strike.
- **A journey of twenty-four worlds** from 180 to 1,280 tiles, each with a rule or a land of its own, and free games.
- **The cat** guides the first worlds, gives a hint when asked, teaches twelve short lessons that only their idea solves, and says after each game what
  made the difference. It can be switched off.
- No chance once a world is drawn, no timers, payments, missions or reasons to come back every day. A game is kept after every move.

## Build

`./build.sh` makes `build/rule-in-style.apk` with Ubuntu's own packages (listed in the script). Set `RULE_KEYSTORE` to the game's signing key; an
update must use the same key and a higher `VERSION_CODE`. The key is not in this repo. Needs Android 6 and OpenGL ES 3.

## Layout

- `core/src/rule/sim`: all rules (`Rules` the numbers, `World` what they do), the map maker (`Land`), the computer players (`Mind`), a world as text (`Store`).
- `core/src/rule/gfx`: drawings as lengths of cord (`Cords`), how a figure of cord stands and moves (`Bend`), everything drawn (`Loom`), colours (`Look`).
- `core/src/rule/game`: pages (`App`), one game (`Table`, drawn with `Field` and `Panel`, ended by `After`), lessons (`Lesson`), the worlds (`Worlds`),
  all words (`Say`), buttons (`Ui`), what is kept (`Save`). `core/src/rule/audio`: mixer and tunes.
- `android`: the app around it. `desktop`: the same game without a window, for checks and pictures.
- `art`: makes everything in `assets`; `sounds.py` takes the files folder of npm `@storytype/sounds-earshot` 1.6.1 and the assets folder; `icon.py`
  cuts the icon that `./run.sh Icon` lays. Needs numpy, scipy, pillow, ffmpeg.
- Peoples, looms and worlds are saved by their number: only add at the end.
- Sound credits: `assets/sound-credits.txt`. Lettering is under the OFL (`art/fonts`).

## Checks

- `./check.sh`: everything below, a few minutes with four cores.
- `./lessons.sh`: in every lesson the idea wins and careless moves don't.
- `./run.sh Career 8 1 8`: how often good, fair, weak, random and one-sided players win worlds 1 to 8. `Tune` finds rivals or lands for a wished share.
- `./run.sh Arena 96 19 23 3 -1 60 160 [temper]`: ways to play, or peoples, against each other; `KINDS=0,1,2` picks the ways.
- `./run.sh Words 1 5`: everything the cat says in worlds 1 to 5, and any words that do not fit their labels.
- `./run.sh Tour out.png 1080 2340 0.4 press play wait 1 shot cat 3 shot`: pictures of anything; the words are in `Tour.java`.
