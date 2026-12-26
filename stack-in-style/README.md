# Stack in Style

An Android game: you and a rival take turns piling painted papier-mâché animals on something that rocks. An animal you make fall comes to sit beside you,
and whoever has three of them loses. The rocking lulls the pile to sleep. A hard drop wakes the animals it hits, and whoever is awake jumps after the next
player's turn: so drop gently, or wake one on purpose and leave the jump to your rival. An animal
set on or against one that is awake calms it down again. 36 stops in six places (a melon, a boat, a swing, a seesaw, a sled, a moon), with matches, ribbons to reach, piles to
finish and sleeping piles that nobody may wake. Winning brings new animals with habits of their own (the snail sticks, the frog hops, the penguin slides), new coats and new heads.
The first screen is the road itself: Play opens the next stop, whose number it carries, and won stops can be played again by tapping them. Your animals and heads
stand on a page of their own, and those still to be won show the number of the stop that gives them.
An owl with golden glasses coaches: six short lessons, one at a time before the stops they help with and all of them to play again on a page of their own (tap the owl). During a
match it says why an animal fell, shows some of those falls again slowly with a place that would have held, and ends with one piece of advice. Tap it at the top of a match, or on its
page, and it falls asleep and keeps quiet.

There is also a game for two on one phone, and one for as high as you can. Everything is offline; there are no timers, payments or luck-based rewards.

Drag an animal up from its stool, let go to drop it. Tap it on the stool to turn it; while it hangs, a second finger turns it too.

## Build

    ./build.sh          # build/stack-in-style.apk; the packages it needs are listed at the top

Set `STACK_KEYSTORE` to the signing key, and raise `VERSION_CODE` for every release, or phones will refuse the update. The key is not in this repository.

## Look at it and check it on a computer

    ./desk.sh                                                        # compiles; draws with Mesa, without a window
    ./run.sh sis.desktop.Tour out.png 540 1170 go=0 turns=4 shot     # plays from a list of steps and takes stills (see Tour.java)
    ./run.sh sis.desktop.Tour out.png 540 1170 save=won=9 home=-1 wait=2 shot den wait=1 shot   # the first screen and the animals
    ./run.sh sis.lab.Stops 8 0 5                                     # how often three kinds of player pass stops 0 to 5
    ./run.sh sis.game.Lessons                                        # proves the piles of the lessons by trying every drop
    ./run.sh sis.game.Pupils lessons 0 6                             # plays the lessons as six kinds of pupil: none may get stuck
    ./run.sh sis.game.Pupils matches 0 6                             # checks that the reasons the coach gives fit what happened
    ./run.sh sis.lab.Ideas 12 5,8                                    # what each taught idea is worth
    ./run.sh sis.desktop.Storm 1 40                                  # wild fingers for 40 seconds
    ./run.sh sis.desktop.Hear out.wav 30 won=8 7                     # what it sounds like
    ./run.sh sis.game.Icon android/res preview.png                   # draws the icon

## Layout

- `core/src/sis/sim`: the physics (`World`, `Body`, `Base`), the animals (`Kind`), the rules (`Pile`) and the rivals (`Brain`, which tries drops on a copy of the pile).
- `core/src/sis/game`: the first screen with the road (`Home`), the animals and heads (`Den`), the match (`Play`),
  the lessons (`Drill`, listed by `School`) and the reasons (`Why`, which tries the same drop again with one thing changed). `gfx`: drawing. `audio`: sound and music.
- `android`: the shell around it. `desktop`: the checks.
- `art`: the figures are modelled in C as solid shapes (`animals.h`, `people.h`, `bases.h`, `props.h`) and rendered to pictures holding colour, surface
  direction and outline, which the game lights again as they turn. The outline also gives the shape used by the physics. `art/make.sh` makes them all again.
- `art/sounds.py` makes the sounds from recordings; credits are in `assets/sound-license.txt`. The lettering is Chango, the coach's plain words are Andika (`assets/font-license.txt`).

Animals and rewards are saved by their place in the lists in `Kind.java` and `Road.java`: only add at the end.
