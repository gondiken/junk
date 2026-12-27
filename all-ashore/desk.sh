#!/bin/sh
# Compiles the desktop checks. Needs a JDK, gcc and Mesa (libegl-dev libgles-dev).
set -eu
cd "$(dirname "$0")"
mkdir -p build/desk
J=$(dirname "$(dirname "$(readlink -f "$(command -v javac)")")")
[ build/libglshim.so -nt desktop/glshim.c ] || gcc -shared -fPIC -O2 -o build/libglshim.so desktop/glshim.c -I"$J/include" -I"$J/include/linux" -lEGL -lGLESv2
javac --release 8 -encoding UTF-8 -nowarn -Xlint:-options -cp lib/concentus-1.0.2.jar -d build/desk $(find core/src desktop/src -name '*.java') 2>&1 | grep -v Picked || true
