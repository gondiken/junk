#!/bin/sh
# Desktop checks; needs a JDK, gcc and Mesa (libegl-dev libgles-dev). Takes about five minutes with four cores.
set -eu
cd "$(dirname "$0")"
unset JAVA_TOOL_OPTIONS _JAVA_OPTIONS || true
mkdir -p build/desk
J=$(dirname "$(dirname "$(readlink -f "$(command -v javac)")")")
gcc -shared -fPIC -O2 -o build/libglshim.so desktop/glshim.c -I"$J/include" -I"$J/include/linux" -lEGL -lGLESv2
javac --release 8 -encoding UTF-8 -nowarn -Xlint:-options -d build/desk $(find core/src desktop/src -name '*.java')
run() { java -Dumber.shim="$PWD/build/libglshim.so" -cp build/desk umber.desktop."$@"; }
all() { for p in $P; do wait "$p"; done; P=""; }
P=""
# A shaky finger climbs all 54 climbs; every line should say "top".
for r in "0 14" "14 27" "27 40" "40 54"; do run Finger $r 0.1 & P="$P $!"; done
all
# Pulling and jumping alone should top no more than the first few.
java -cp build/desk umber.desktop.Lazy -1 0.2 | tail -1
# Random fingers on a phone, a wide screen and a phone on its first start, and the sound.
run Tour build/monkey1.png 200 430 monkey:1:8000 still & P="$P $!"
run Tour build/monkey2.png 430 300 monkey:2:8000 still & P="$P $!"
run Tour build/monkey3.png 200 356 monkey:3:8000 still & P="$P $!"
run Listen build/listen.wav 0 60 climb & P="$P $!"
all
