#!/bin/sh
# Builds the desktop version and runs the checks, about two minutes on four cores.
#   apt-get install openjdk-21-jdk gcc libegl-dev libgles-dev libegl-mesa0
# check.sh quick   only the rules, saves and courses (seconds)
set -eu
cd "$(dirname "$0")"
mkdir -p build/desktop
J=$(dirname "$(dirname "$(readlink -f "$(command -v javac)")")")
gcc -O2 -shared -fPIC -I"$J/include" -I"$J/include/linux" desktop/glshim.c -o build/libglshim.so -lEGL -lGLESv2
javac --release 8 -encoding UTF-8 -nowarn -Xlint:-options -d build/desktop $(find core/src desktop/src -name '*.java')
run() { java -Dknot.shim="$PWD/build/libglshim.so" -cp build/desktop "knot.desktop.$@"; }
run Check
[ "${1:-}" = quick ] && exit 0
# How far the clubs carry, then every hole played by three skills.
run Flight
run Walk 0 8
# All 32 matches, played with an unsteady finger through real touches; each part stops with an error if a match gets stuck.
P=""
for p in "0 7" "8 15" "16 23" "24 31"; do run Season $p 9 1 & P="$P $!"; done
for p in $P; do wait "$p"; done
