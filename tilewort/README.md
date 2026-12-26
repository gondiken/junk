# Garden Rivals

A native Android puzzle duel. Two gardeners take turns planting in one garden of glazed tiles. Nothing is hidden and
nothing is random: every move is visible to both, and the same position always gets the same answer from the rival.

## Rules

- Plant on a free tile up to two steps from your garden (the dots show where).
- A plant grows with the number of its own kind beside it, up to three. Three is full bloom.
- A new plant takes every rival plant it touches that is not bigger than itself. Full bloom cannot be taken.
- When nobody can plant, the larger garden wins. Tiles with a gold rim count three.
- Seeds work once a match and lie open for both sides: creeper (two in a row), drift (two anywhere away from the rival),
  bramble (takes everything it touches short of full bloom), evergreen (never taken, and drawn as a tree so that it stands out), graft (takes one plant), shears
  (cuts one plant of any size, and you go on), lily (grows on a pond).

A new player starts right in five tiny gardens, won in a few touches each, without passing a menu; they stay on the map
under the name. Tiles that win plants glow, plants in danger shiver, and in the first two gardens a rival who has just won
goes easier on you the next time.

The game teaches the rest without text too: holding a finger on a tile shows what the move will do before it is made, and every
seed plays its own small scene when touched on the shelf or before a match.

## The coach

A bee teaches the basic strategy in 13 short lessons (`assets/lessons.txt`): six ideas, and when to use each special plant.
Every lesson garden has one good answer, the rival really replies, and `./check.sh` proves the answers. A lesson comes before
a match when it is due, at most one at a time, and all can be played again on the coach's page.

- The ideas were measured first: a player who leaves nothing to take back beats one who does not in four of five matches,
  while always planting close together does not help.
- In matches, rings show plants the rival could take back, and buds mark tiles nobody else can get to.
- Afterwards the coach counts what was taken and shows the turn that could most clearly have been better. A better move is only
  named if reading ahead bears it out (`Review`).
- The switch is on the coach's page, in the settings and beside your flower during a match. Puzzles, two-player matches and
  the first five gardens stay without help.

There are 8 gardens with 40 matches, 48 end-of-match puzzles and two-player matches on one phone. Every match won brings
something: 19 flowers, 7 glazes, 7 tile faces, 7 seeds, each shown before the match. No timers, payments or chance.

## Build

    WORT_KEYSTORE=/path/to/signing.keystore ./build.sh     # build/tilewort.apk

`build.sh` lists the Ubuntu packages it needs. An update must be signed with the same key and have a higher
`VERSION_CODE`, or Android refuses to install it over the old one. The key is not in this repository.

`./check.sh` runs the checks, and its first lines list the others (difficulty, robot, icon).

## Layout

- `core/`: the game: `rules` (garden and rival), `gfx` (glaze shaders, painter), `game` (pages), `audio` (mixer, music)
- `android/`: the shell for the phone. `desktop/`: the same game off-screen, for checks and pictures
- `art/`: Python that paints the pictures (`build.sh`) and cuts the sounds (`sounds.py`)
- `assets/`: what ships in the app, with the licences of sounds and lettering

Plants, animals, signs and tiles are drawn by the scripts in `art/`. Sounds are recordings, credited in
`assets/sound-license.txt`.
