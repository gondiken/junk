#!/bin/sh
# Desktop checks; needs a JDK, gcc and Mesa (libegl-dev libgles-dev). Two or three minutes with four cores.
# Every line shows rival:wins/games(seconds). Random taps should win most of the first three rivals, one lazy move (wiggle, circle) nothing
# after them, a beginner the first five and half of the next ten, a middling thumb most of the first seventeen, an able one nearly all.
set -eu
cd "$(dirname "$0")"
./run.sh Listen build/check.wav 0 5 fight
P="java -Dcut.shim=$PWD/build/libglshim.so -cp build/desk cut.desktop"
unset JAVA_TOOL_OPTIONS _JAVA_OPTIONS || true
# Heights: every fixed height should take 45 to 70 of 100 points on average, so that none always wins.
$P.Heights
$P.Season taps 0 6 6 & $P.Season wiggle 0 12 5 & $P.Season circle 0 12 5 & $P.Season beginner 0 14 6 &
wait
$P.Season middling 0 15 6 & $P.Season middling 15 30 6 & $P.Season able 15 30 6 & $P.Season low 0 12 5 &
wait
# Whole careers with won gear and help after losses: the beginner gets through all thirty, the mindless ones stay stuck early.
P="java -Dcut.shim=$PWD/build/libglshim.so -cp build/desk cut.game"
$P.Career beginner 1 90 & $P.Career taps 1 60 & $P.Career sides 1 60 & $P.Career circle 1 60 & $P.Career slow 1 60 & $P.Career strokes 1 45 & $P.Career eight 1 45 &
wait
# The coach: lessons for seven pupils, whether the reasons are true, and one idea repeated over a whole career.
$P.Pupil 1170 & $P.Obey 540 960 .5 6 & $P.Pupil 864 idea,human,slow & $P.Truth hold 0 30 3 & $P.Truth beginner 0 15 6 & $P.Truth middling 0 30 4 & $P.Career over4 1 45 &
wait
