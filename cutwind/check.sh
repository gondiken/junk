#!/bin/sh
# Desktop checks; needs a JDK, gcc and Mesa (libegl-dev libgles-dev). Under a minute with four cores.
# Every line shows rival:wins/games(seconds). Random taps should win the first three rivals, one lazy move (wiggle, circle) nothing
# after them, a beginner the first five and half of the next ten, a middling thumb most of the first seventeen, an able one nearly all.
set -eu
cd "$(dirname "$0")"
./run.sh Listen build/check.wav 0 5 fight
P="java -Dcut.shim=$PWD/build/libglshim.so -cp build/desk cut.desktop"
unset JAVA_TOOL_OPTIONS _JAVA_OPTIONS || true
$P.Season taps 0 6 6 & $P.Season wiggle 0 12 5 & $P.Season circle 0 12 5 & $P.Season beginner 0 14 6 &
wait
$P.Season middling 0 15 6 & $P.Season middling 15 30 6 & $P.Season able 15 30 6 & $P.Season low 0 12 5 &
wait
