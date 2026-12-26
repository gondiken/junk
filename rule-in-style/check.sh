#!/bin/sh
# Desktop checks; needs a JDK, gcc and Mesa (libegl-dev libgles-dev). A few minutes with four cores.
set -eu
cd "$(dirname "$0")"
./run.sh Listen build/check.wav play 5
export SKIP=1
lesson() { n=$1; want=$2; shift 2; ./run.sh Tour build/l.png 270 585 1 press lessons press teach$n wait 0.6 "$@" state | grep -q "$want" && echo "lesson $n $want: ok" || echo "lesson $n should be $want: FAULT"; }
lesson 0 GOOD tile 2 2 press weave press weave wait 1 tile 4 3 press weave press weave wait 1.5 press gift0 wait 1
lesson 1 GOOD tile 2 3 tile 3 2 wait 0.6 press weave press weave press weave press weave wait 1.5
lesson 1 FAILED tile 2 3 tile 2 2 wait 0.6
lesson 2 GOOD tile 2 4 press weave tile 3 3 press weave wait 1
lesson 2 FAILED tile 2 5 press weave tile 3 4 press weave wait 1
lesson 3 GOOD tile 4 4 tile 3 3 wait 0.5 tile 2 3 tile 3 2 press strike wait 2
lesson 3 FAILED tile 2 3 tile 3 2 press strike wait 2
lesson 4 GOOD tile 2 4 tile 3 3 wait 0.5 press end wait 6
lesson 4 FAILED press end wait 6
lesson 5 GOOD tile 2 2 press kind2 press weave press weave press weave press weave wait 1
lesson 6 GOOD press head1 press give wait 1
lesson 7 GOOD tile 1 4 tile 2 3 wait 0.5 tile 3 1 press strike wait 2 tile 4 4 tile 4 3 tile 3 1 press strike wait 2
lesson 8 GOOD tile 2 3 tile 3 2 press strike wait 1 press end wait 5
lesson 8 FAILED press end wait 5 press end wait 5 press end wait 5 press end wait 5
lesson 9 GOOD tile 3 2 tile 3 1 wait 1 press end wait 6
lesson 9 FAILED press end wait 6
# Each should end with "No fault"; no line may say that a button is off the screen or a game differs after a restart.
for r in "270 585 1" "400 640 2" "300 500 3"; do ./run.sh Monkey $r 7 & done
wait
# No line may begin with FIT: such words do not fit their labels. Also lists all the cat says.
for r in "1 6" "7 12" "13 16" "17 20"; do ./run.sh Words $r & done
wait
# Good players should win the first worlds always and the last ones about half the time; random tapping about half of the first two.
./run.sh Career 8
# Each world's own idea should happen: blows in the warlike worlds, none in the peaceful ones, boats on the islands.
./run.sh Ideas 12
# Each way to play should win about its even share; no line may say STORE differs or STUCK.
./run.sh Arena 120 11 14 3 28 28
