#!/bin/sh
# Compiles the game with its checks and runs one of them: ./run.sh Rules 40
set -eu
cd "$(dirname "$0")"
unset JAVA_TOOL_OPTIONS _JAVA_OPTIONS
D=build/desktop
mkdir -p $D
if [ -z "${KEEP:-}" ]; then javac --release 8 -encoding UTF-8 -nowarn -Xlint:-options -d $D $(find core/src desktop/src -name '*.java'); fi
W=$1; shift
exec java ${JOPT:-} -Dshim="$PWD/build/libglshim.so" -cp $D bone.desktop.$W "$@"
