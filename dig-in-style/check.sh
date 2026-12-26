#!/bin/sh
# Desktop checks; needs a JDK, gcc and Mesa (libegl-dev libgles-dev). About three minutes with four cores.
set -eu
cd "$(dirname "$0")"
./run.sh Listen build/check.wav 0 5 dig
export SKIP=1
# Every line should say ok, most answers survive a shaky hand 8 times in 10, and the lazy way fails.
./run.sh Check assets/bottles.txt build/a.png 1 15
for r in "16 30" "31 45" "46 60"; do ./run.sh Check assets/bottles.txt build/b.png $r; done
wait
# At the real screen: random taps win the first bottle more often than not; random fingers never stop the game.
./run.sh Career taps 1 6 & ./run.sh Monkey 270 585 1 40 & ./run.sh Monkey 400 640 2 40 &
wait
