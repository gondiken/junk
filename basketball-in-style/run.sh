#!/bin/sh
# Compiles the game with its checks and runs one of them: ./run.sh Tour ... ; KEEP=1 skips compiling.
set -eu
cd "$(dirname "$0")"
unset JAVA_TOOL_OPTIONS _JAVA_OPTIONS
D=build/desktop
mkdir -p $D
[ -f build/libglshim.so ] && [ build/libglshim.so -nt desktop/glshim.c ] || {
  J=$(dirname "$(dirname "$(readlink -f "$(command -v javac)")")")
  gcc -O2 -shared -fPIC -w -I"$J/include" -I"$J/include/linux" desktop/glshim.c -o build/libglshim.so -lEGL -lGLESv2
}
if [ -z "${KEEP:-}" ]; then javac --release 8 -encoding UTF-8 -nowarn -Xlint:-options -d $D $(find core/src desktop/src -name '*.java'); fi
W=$1; shift
exec java ${JOPT:-} -Djava.awt.headless=true -Dshim="$PWD/build/libglshim.so" -cp $D hoop.desktop.$W "$@"
