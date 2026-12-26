#!/bin/sh
# Builds the desktop checks into build/desk. Needs openjdk-21-jdk, gcc, libegl-dev and libgles-dev.
set -eu
cd "$(dirname "$0")"
J=${JAVA_HOME:-$(dirname "$(dirname "$(readlink -f "$(command -v javac)")")")}
mkdir -p build/desk
javac -nowarn -encoding UTF-8 -d build/desk $(find core/src desktop/src -name '*.java')
[ build/desk/libglshim.so -nt desktop/glshim.c ] || gcc -O2 -shared -fPIC -I"$J/include" -I"$J/include/linux" -o build/desk/libglshim.so desktop/glshim.c -lEGL -lGLESv2
