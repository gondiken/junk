#!/bin/sh
# Compiles the game and its checks for the desktop. Needs openjdk-21-jdk, gcc, libegl-dev and libgles-dev.
set -e
cd "$(dirname "$0")"; B=build/desk; mkdir -p $B
J=$(dirname "$(dirname "$(readlink -f "$(which javac)")")")
[ $B/shim.so -nt desktop/glshim.c ] || gcc -O2 -shared -fPIC -I"$J/include" -I"$J/include/linux" desktop/glshim.c -o $B/shim.so -lEGL -lGLESv2
rm -rf $B/c; mkdir -p $B/c; javac --release 8 -encoding UTF-8 -nowarn -Xlint:-options -cp lib/concentus-1.0.2.jar -d $B/c $(find core/src desktop/src -name '*.java') 2>&1 | grep -v "^Picked up\|^Note" || true
