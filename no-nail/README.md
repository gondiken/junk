# No Nail Left Behind

A native Android real-time strategy game. The kitchen shelf fell; what was left behind on the enamel is rusting. You lead
the iron things that still hold on, each with an army of iron filings.

- **One rule decides most.** Between two of your captains, tins or tacks that stand close enough, a chain of filings forms
  that rust can't pass. Close a ring of chains round rust and everything inside is won over. Plain fighting only wears down.
- **The story is in the battles.** Who you put where, whom you fetch first and whom you break decides who fights beside you
  later, who comes back as an enemy, and how it ends.
- 24 story battles, 8 captains with a trick and upgrades each, 8 places for free battles (clean up or hold out), 7 lessons
  that can be replayed. Drag a captain to move, tap them for their trick, two fingers zoom and scroll.
- No payments, no waiting, no chance: the same moves always give the same battle.

## Build

`./build.sh` makes `build/no-nail.apk` with Ubuntu packages only (see the top of the file). For a build that updates an
installed one, point `NAIL_KEYSTORE` at the release key, which is not in this repository, and raise `VERSION_CODE`.

## Layout

- `core/src/nail/sim`: the battle, 30 steps a second, no chance. `Field` has the rules, `Mind` steers rust.
- `core/src/nail/game`: levels, story, pages, coach lessons, drawing of the field. `Story` is what the game remembers.
- `core/src/nail/gfx`: OpenGL ES 3 drawing (enamel, filings, iron things). `core/src/nail/audio`: mixer and music.
- `android`: the app's shell. `desktop`: the same game on a computer, for checks and pictures.
- `art`: scripts that made `assets` (pictures of the iron things, letters, sounds). `desktop/.../Icon` draws the icon.

## Checks

`./check.sh` runs them all. `./run.sh Tour out.png 360 720 1 at 5 1 1 wait 4 shot` plays and takes pictures;
`Career`, `One`, `Monkey`, `Pupils`, `Listen` and `Links` are explained at the top of each file.

Sounds and lettering: see `assets/credits.txt`, also shown in the game.
