# Fencing in Style

A sword duel for Android between two figures bent from wire, whose shadows fence along on the plaster wall behind them. Played offline against the
computer, or by two people on one screen.

- Drag to step. Flick forward to lunge, down and forward for a low lunge.
- Tap or hold still to parry, swipe down to parry low. A parry gives you a moment to strike back: touch again.
- Flick back to hop away. Flick forward and pull back to show a lunge that never comes.
- The coloured wire along the shelf shows how far your lunge reaches. A ring round the rival's bead means it would touch.
- First to five touches wins. Both at once counts for both. Stepping off the shelf loses a touch.

Thirty rivals in six rooms, each with its own way of fencing: some feint, some go low, some run, some fence on a rocking shelf, by a swinging lamp,
or behind a screen that shows only a shadow. Every rival leaves something to wear or to fence with. After five wins there is also an endless line of
rivals, one touch each. No ads, payments, timers or chance.

## Build

    ./build.sh          # build/fencing-in-style.apk; the packages it needs are listed at its top

Set `FENCE_KEYSTORE` to the release key. An update must be signed with the same key and have a higher `VERSION_CODE`.

## Check

    ./check.sh
    ./desk.sh && ./run.sh wire.desktop.Tour out 1200 540 'seen=1;won=8;taught=7' wait=1 tap=0.5,0.52 wait=4 shot    # pictures, see Tour.java
    ./run.sh wire.desktop.Icon android/res build/icon.png

In the tables that `Robot` prints, the players that repeat one move (still, tap, stab, walkstab, hopstab, mash, onlyparry, stabtap) should do worse and
worse, while thinker and good keep winning. In a career, `30(4@22)` means all thirty beaten, with at most 4 lost fights in a row, against rival 22.

## Layout

- `core/` the game in plain Java: `sim` (the duel, how rivals think), `gfx` (wire, light, figures), `game` (screens, fingers, saving), `audio`
- `android/` the thin Android shell, `desktop/` the same game on a computer for the checks
- `art/` the Python that made the surfaces and sounds; `assets/sound-credits.txt` names the sources of sounds and lettering
- Gear is saved by its place in `Gear.java`: only add new items at the end.
