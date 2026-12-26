#!/bin/sh
# Desktop checks; needs a JDK, gcc and Mesa (libegl-dev libgles-dev). A few minutes with four cores.
set -eu
cd "$(dirname "$0")"
./run.sh Listen build/check.wav battle 5
export SKIP=1
# Every lesson must be PASSED by the pupil that follows, and never by the one that does nothing.
./run.sh Pupils
# Whoever only does what the finger shows must win the first battle: none lost, none stuck.
./run.sh Follow
# Each should end with "No exception"; a line that begins with FIT names words that overlap or leave the screen.
for r in "270 585 1" "400 640 2" "300 500 3" "360 720 4"; do ./run.sh Monkey $r 3 & done
wait
# A planner that is a little clumsy should get through; one that only runs at the nearest rust should not.
for h in 0 1 2; do ./run.sh Career $h 5 12 & done
wait
