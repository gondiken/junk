#!/bin/sh
# Desktop checks; needs a JDK, gcc and Mesa (libegl-dev libgles-dev). Takes about two minutes with four cores.
set -eu
cd "$(dirname "$0")"
# Robots in every valley: a middling shepherd and a clumsy one should win most; chasing should win only the first few.
JOPT="-Dwho=mid_clumsy_chase_tap" ./run.sh Season
# Who does nothing must win nothing.
JOPT="-Dwho=idle -Druns=8" ./run.sh Season
# Every press moves the dog, no rival stands about, no valley wins itself.
./run.sh Answers
run() { java -Dwick.shim="$PWD/build/libglshim.so" -cp build/desk wick.desktop."$@"; }
# Random fingers on a phone's first start, a wide screen and a finished game; blinking pictures; the sound.
run Tour build/monkey1.png 200 430 monkey:1:8000 still &
JOPT= java -Ddone=36 -Dwick.shim="$PWD/build/libglshim.so" -cp build/desk wick.desktop.Tour build/monkey2.png 430 300 monkey:2:8000 still &
run Glitch build/glitch.png 17 15 16 &
run Listen build/listen.wav 0 60 play &
wait
