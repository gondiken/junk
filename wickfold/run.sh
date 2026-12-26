#!/bin/sh
# Compiles the desktop checks and runs one: ./run.sh Season
set -eu
cd "$(dirname "$0")"
unset JAVA_TOOL_OPTIONS _JAVA_OPTIONS || true
mkdir -p build/desk
J=$(dirname "$(dirname "$(readlink -f "$(command -v javac)")")")
if [ -f desktop/glshim.c ]; then [ build/libglshim.so -nt desktop/glshim.c ] || gcc -shared -fPIC -O2 -o build/libglshim.so desktop/glshim.c -I"$J/include" -I"$J/include/linux" -lEGL -lGLESv2; fi
javac --release 8 -encoding UTF-8 -nowarn -Xlint:-options -d build/desk $(find core/src desktop/src -name '*.java')
C=$1; shift
exec java ${JOPT:-} -Dwick.shim="$PWD/build/libglshim.so" -cp build/desk wick.desktop."$C" "$@"
