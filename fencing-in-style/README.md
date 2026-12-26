# Fencing in Style

A sword duel for Android between two figures bent from wire, whose shadows fence along on the plaster wall behind them. Played offline against the
computer, or by two people on one screen.

- Drag to step. Flick forward to lunge, down and forward for a low lunge.
- Tap or hold still to parry, swipe down to parry low. A parry gives you a moment to strike back: touch again.
- Flick back to hop away. Flick forward and pull back to show a lunge that never comes.
- The coloured wire along the shelf shows how far your lunge reaches. A ring round the rival's bead means it would touch.
- A blade that is away can't parry, and turns golden: strike then. Blades go away after a parry, a miss, a fake that was believed, or a hop.
- First to five touches wins. Both at once counts for both. Stepping off the shelf loses a touch.

## How it teaches

One rule, strike while their blade is away, and four ways to get there. The parts are meant to be reused in other games.

- Lessons (`Drill`): the coach sets up one real situation and is always ready, so only the idea works. Help fades with success. Each lesson comes once,
  before the rival it helps against, and hangs on the road and on the coach's page (his head on the first screen) to be repeated, as do the first moves. One that has not worked after 75 seconds makes way for the fight.
- Reasons (`Duel.why`, `Why`): each touch is told in two to four words. A reason that is still new, or that keeps costing touches, is shown again slowly
  and stops where it was decided (`Replay`).
- Step back or parry? It depends on the distance: at the edge of a lunge a step back is enough, further in only a parry helps. The rival's wire along the shelf
  shows how far its lunge would go past you, and the lesson "Far or close?" (`Drill.WHEN`) trains it.
- The coach can be turned off, on his page or in the pause: no lessons on the road, no reasons, looks back or advice in a fight; the count after it stays. Everything on his page still works.
- All words but the title are plain print on pale cards (`Letters` with `print.txt`, `Coach.card`), so that a child can read them.
- After a fight the touches are counted by reason; gold rings are the ones the player earned with an idea. The coach says one thing: after a win, whether it
  was well fenced; after a loss, what would have helped most, with the lesson for it, and not the same thing twice running.
- The words must be true. Before changing a rule or a rival, check which reasons come up (`Robot`) and whether the taught ideas still win.

Thirty rivals in six rooms, each with its own way of fencing: some feint, some go low, some run, some fence on a rocking shelf, by a swinging lamp,
or behind a screen that shows only a shadow. Every rival leaves something to wear or to fence with. After five wins there is also an endless line of
rivals, one touch each. No ads, payments, timers or chance.

## Build

    ./build.sh          # build/fencing-in-style.apk; the packages it needs are listed at its top

Set `FENCE_KEYSTORE` to the release key. An update must be signed with the same key and have a higher `VERSION_CODE`.

## Check

    ./check.sh
    ./desk.sh && ./run.sh wire.desktop.Tour out 1200 540 'seen=1;won=8;taught=7' wait=1 tap=0.5,0.52 wait=4 shot    # pictures, see Tour.java
    ./run.sh wire.desktop.Bout build/again.png 'seen=1;won=2;offered=63' thinker 5 again 900 405    # how a touch is explained; also told, end, lost
    ./run.sh wire.desktop.Lessons build/lesson.png 0 0.5    # one lesson in 24 pictures
    ./run.sh wire.desktop.Icon android/res build/icon.png

In the tables that `Robot` prints, the players that repeat one move (still, tap, stab, walkstab, hopstab, mash, onlyparry, stabtap) should do worse and
worse, while thinker and good keep winning. The players with one idea of the coach's (misser, faker, presser) should beat the first rivals it helps against. In a career, `30(4@22)` means all thirty beaten, with at most 4 lost fights in a row, against rival 22.

## Layout

- `core/` the game in plain Java: `sim` (the duel, how rivals think), `gfx` (wire, light, figures), `game` (screens, fingers, saving), `audio`
- `android/` the thin Android shell, `desktop/` the same game on a computer for the checks
- `art/` the Python that made the surfaces and sounds; `assets/sound-credits.txt` names the sources of sounds and lettering
- Gear is saved by its place in `Gear.java`: only add new items at the end.
