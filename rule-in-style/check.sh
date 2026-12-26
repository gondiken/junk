#!/bin/sh
# Desktop checks; needs a JDK, gcc and Mesa (libegl-dev libgles-dev). Some minutes with four cores.
set -eu
cd "$(dirname "$0")"
./run.sh Listen build/check.wav peace 5
export SKIP=1 LP_NUM_THREADS=1
# Every line should end in ok.
./lessons.sh
# Each should end with "No fault"; no line may say that a button is off the screen or a game differs after a restart.
for r in "270 585 1" "400 640 2" "300 500 3"; do ./run.sh Monkey $r 7 & done
wait
# No line may begin with FIT: such words do not fit their labels. Also lists all the cat says.
for r in "1 6" "7 12" "13 18" "19 24"; do ./run.sh Words $r & done
wait
# Good players should win the first worlds always and the last ones about half the time; random tapping about half of the first.
./run.sh Career 6
# Each world's own idea should happen: blows in the warlike worlds, none in the peaceful ones, boats on the islands.
./run.sh Ideas 2
# Each way to play should win about its even share, and so should each people; no line may say STORE differs or STUCK.
./run.sh Arena 96 19 23 3 -1 60 160
./run.sh Arena 96 19 23 3 -1 60 160 temper
