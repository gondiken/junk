#!/bin/sh
# Compiles the desktop checks and runs one: ./run.sh Robots 40
set -eu
cd "$(dirname "$0")"
unset JAVA_TOOL_OPTIONS _JAVA_OPTIONS || true
mkdir -p build/desk
J=$(dirname "$(dirname "$(readlink -f "$(command -v javac)")")")
[ ! -f desktop/glshim.c ] || [ build/libglshim.so -nt desktop/glshim.c ] || gcc -shared -fPIC -O2 -o build/libglshim.so desktop/glshim.c -I"$J/include" -I"$J/include/linux" -lEGL -lGLESv2
[ -n "${SKIP:-}" ] || javac --release 8 -encoding UTF-8 -nowarn -Xlint:-options -cp lib/concentus-1.0.2.jar -d build/desk $(find core/src desktop/src -name '*.java')
C=$1; shift
case $C in *.*) ;; *) C=trip.desktop.$C;; esac
exec java ${JOPT:-} -Dtrip.shim="$PWD/build/libglshim.so" -cp build/desk:lib/concentus-1.0.2.jar "$C" "$@"
