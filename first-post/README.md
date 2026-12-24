# First Post

An Android football game about the last touch before the goal, and the two before that. You carry the mail between eight islands
and play for each island's team. Draw a line from the ball and it follows it; pinch to look closer or wider, drag to look about.

- 80 story moves on eight islands, plus 132 free-play moves in three strengths.
- The world waits while you draw. Lost balls are taken back for free, as often as you like.
- No timers, payments, adverts, missions, chance or network. Kits, boots, balls and ribbons come at fixed numbers of stamps.
- The look: a line-engraved postage stamp, printed live by `core/src/far/gfx/Shaders.java`. Each island has three inks (line, tint and
  one spot colour); only the players, the ball and your ribbon are in full colour.
- The ball obeys gravity, drag, spin, turf and posts (`core/src/far/sim/Ball.java`); the line shown while drawing is the path it will take.

## Build

    ./build.sh          # build/first-post.apk; the comment at the top lists the Ubuntu packages it needs
    ./check.sh          # desktop checks: rules, sounds, shaky lines, all moves drawn by touch on four screen shapes, random input

An update must be signed with the same key (`FIRSTPOST_KEYSTORE`) and have a higher `VERSION_CODE`, or the phone refuses it. The
key is not in this repository.

## Layout

- `core/` is the game in plain Java: `sim` (ball, players, outcome), `gfx`, `audio`, `game` (screens, story, gear).
- `android/` is the phone shell. `desktop/` runs the same renderer without a window:
  - `far.desktop.Tour out.png 400 867 tap:200:680 run:3 still ...` drives the app and takes pictures,
  - `far.desktop.Maker` designs the moves in `assets/moves.txt` and proves that each can be finished,
  - `far.game.Strip` lays the frames of one touch side by side, to judge movement,
  - `far.game.IconArt android/res preview.png` draws the icon, `far.desktop.Letters` bakes the typeface.
- `assets/sounds/SOUNDS.txt` and `assets/font-license.txt` hold the credits for the recordings and for Bitstream Charter.
- Gear is saved by its place in the lists in `Gear.java`: only add new pieces at the end.
