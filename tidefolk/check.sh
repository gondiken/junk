#!/bin/sh
# Runs the automatic checks on a desktop, using the same game code as the phone.
#   ./check.sh             rules, journey, puzzles, saving, sound
#   ./check.sh balance     how much each creature adds to a crew
#   ./check.sh career      how the journey's difficulty climbs
#   ./check.sh puzzles     finds new puzzles (needed after any change to a creature's numbers)
#   ./check.sh robot       plays the journey through the real screens by touch (robot 0 48 coach: with the coach on)
#   ./check.sh lessons     does every lesson by touch, wrong ways first
#   ./check.sh icon        draws the app icon again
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
case "${1:-checks}" in
  checks) java -cp $D tide.desktop.Checks ;;
  balance) java -cp $D tide.desktop.Balance ;;
  career) java -cp $D tide.desktop.Career 12 | sort -n ;;
  puzzles) java -cp $D tide.desktop.MakePuzzles ;;
  robot) shim; java -Dtide.shim="$PWD/build/libglshim.so" -cp $D tide.game.Robot "${2:-0}" "${3:-48}" ${4:+"" "$4"} ;;
  lessons) shim; java -Dtide.shim="$PWD/build/libglshim.so" -cp $D tide.game.Robot lessons ;;
  icon) shim; java -Dtide.shim="$PWD/build/libglshim.so" -cp $D tide.desktop.Icon android/res build/icon.png ;;
  *) echo "unknown: $1"; exit 2 ;;
esac
