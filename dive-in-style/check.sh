#!/bin/sh
# Desktop checks; needs a JDK, gcc and Mesa (libegl-dev libgles-dev). Takes about two minutes with four cores.
set -eu
cd "$(dirname "$0")"
# Test players of six skill levels in all forty dives: jumping only must stop working early, doing nothing must never win.
./run.sh Season 24
# No start may touch the rock; a partner keeps clear, goes in well and the bonus is true.
java -cp build/desk dive.desktop.Clip
java -cp build/desk dive.desktop.Pair
run() { java -Ddive.shim="$PWD/build/libglshim.so" "$@"; }
# A tap that sends a card on never leaps.
run -cp build/desk dive.desktop.Taps
# Random fingers on a phone's first start, on a tablet and in a finished game; blinking pictures; the sound.
run -cp build/desk dive.desktop.Tour build/monkey1.png 200 430 monkey:1:12000 still &
run -Ddone=40 -cp build/desk dive.desktop.Tour build/monkey2.png 320 480 monkey:2:12000 still &
run -cp build/desk dive.desktop.Glitch build/glitch1.png 4 8 15 7 &
run -cp build/desk dive.desktop.Glitch build/glitch2.png 4 28 15 27 &
run -cp build/desk dive.desktop.Listen build/listen.wav 0 60 play &
wait
