#!/bin/sh
# Runs the automatic checks on a desktop, using the same game code as the phone.
#   ./check.sh                  rules, gardens, puzzles (each proven to have one answer), saving
#   ./check.sh career           how often four sorts of player win each match
#   ./check.sh puzzles FILE     finds new puzzles on the boards in FILE (needed after a change to the rules)
#   ./check.sh robot            plays all lessons, matches and puzzles through the real screens, with an imprecise finger
#   ./check.sh icon             draws the app icon again
# robot and icon draw off-screen: they need gcc, libegl-dev, libgles-dev and Mesa.
set -eu
cd "$(dirname "$0")"
D=build/desktop
mkdir -p $D
javac --release 8 -encoding UTF-8 -nowarn -Xlint:-options -d $D $(find core/src desktop/src -name '*.java')
shim() {
  J=$(dirname "$(dirname "$(readlink -f "$(command -v javac)")")")
  gcc -O2 -shared -fPIC -I"$J/include" -I"$J/include/linux" desktop/glshim.c -o build/libglshim.so -lEGL -lGLESv2
}
play() { java -Dwort.shim="$PWD/build/libglshim.so" -cp $D "$@"; }
case "${1:-checks}" in
  checks) java -cp $D wort.desktop.Checks ;;
  career) java -cp $D wort.desktop.Career 8 1 0 40 ;;
  puzzles) java -cp $D wort.desktop.MakePuzzles "$2" 1 60 ;;
  robot) shim; play wort.game.Robot lessons -; play wort.game.Robot 0 40 540 1170; play wort.game.Robot 100 148 540 1170 ;;
  icon) shim; play wort.desktop.Icon build marigold ;;
  *) echo "unknown: $1"; exit 2 ;;
esac
