#!/bin/sh
# Films a game: record.sh GAMEFOLDER CLASS args...   GAMEFOLDER is a checkout of the game's folder (its branch may not be merged).
# Needs a JDK, gcc, Mesa (libegl-dev libgles-dev) and ffmpeg. NOTES is the folder that sounds/notes.sh makes.
set -eu
here=$(cd "$(dirname "$0")" && pwd)
cd "$1"; shift
unset JAVA_TOOL_OPTIONS _JAVA_OPTIONS || true
d=build/${BUILD:-promo}
if [ ! -d $d ] || [ -n "$(find "$here/record" core/src desktop/src -newer $d -name '*.java' | head -1)" ]; then
  mkdir -p $d
  J=$(dirname "$(dirname "$(readlink -f "$(command -v javac)")")")
  gcc -shared -fPIC -O2 -o build/libglshim.so desktop/glshim.c -I"$J/include" -I"$J/include/linux" -lEGL -lGLESv2
  p=$(basename "$(dirname "$(find core/src -name Sound.java | head -1 | xargs dirname)")")
  mine=$(grep -l "^import $p\.\|^package $p\." "$here"/record/*.java)
  javac --release 8 -encoding UTF-8 -nowarn -Xlint:-options -cp "lib/*" -d $d $(find core/src desktop/src -name '*.java') "$here/record/Film.java" $mine
  touch $d
fi
for p in umber slip far tide wort; do S="${S:-} -D$p.shim=$PWD/build/libglshim.so"; done
exec java ${JOPT:-} $S -Dnotes="${NOTES:-/tmp/notes}" -cp "$d:lib/*" "$@"
