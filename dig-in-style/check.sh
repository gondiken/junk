#!/bin/sh
# Desktop checks; needs a JDK, gcc and Mesa (libegl-dev libgles-dev). About forty minutes with four cores.
# If Java stops with "Illegal instruction", Mesa has misread the processor: set GALLIUM_OVERRIDE_CPU_CAPS=avx.
set -eu
cd "$(dirname "$0")"
./run.sh Listen build/check.wav 0 5 dig
export SKIP=1
# Every line should say ok, most answers survive a shaky hand 8 times in 10, and the lazy way fails.
for r in "1 27" "28 54" "55 81" "82 108"; do ./run.sh Check assets/bottles.txt build/b.png $r; done
# A robot that takes the shortest sensible way, in every order. From bottle 61 on it should rarely get three flowers.
./run.sh Naive assets/bottles.txt 1 108
# Three flowers for much less sand than the answer: no line from 61 on should say SHORT CUT.
./run.sh Cut assets/bottles.txt 61 108
# At the real screen: the answers, a little unsteady; random taps win the first bottle more often than not; random fingers never stop the game.
for r in "1 54" "55 108"; do ./run.sh Career answer $r 0.8 & done
wait
./run.sh Career taps 1 6 & ./run.sh Monkey 270 585 1 40 & ./run.sh Monkey 400 640 2 40 &
wait
