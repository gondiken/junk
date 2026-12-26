#!/bin/sh
# Runs the game's checks on a desktop, using the same code as the phone.
#   ./check.sh                 all 36 races sail to the end, nobody gets stuck, saves survive
#   ./check.sh season 1 8      test sailors (tapper, lazy, steady, sharp) sail every race: level 0-2, tries each
#   ./check.sh careless 1 80   random fingers all over the glass: seed, seconds
#   ./check.sh glitches DIR 0 9  films pages and races and names pictures that jump
#   ./check.sh tour DIR 540 1200 wait:1 shot:first ...   plays by script and takes pictures (see Tour.java)
#   ./check.sh icon out.png 1024   dyes the launcher's picture
#   ./check.sh listen 9 1 1 f.wav  writes what one race sounds like: race, music, effects
# All but the first and season draw off-screen: they need gcc, libegl-dev, libgles-dev and Mesa.
set -eu
cd "$(dirname "$0")"
D=build/desktop
mkdir -p $D
javac --release 8 -encoding UTF-8 -nowarn -Xlint:-options -d $D $(find core/src desktop/src -name '*.java')
shim() {
  J=$(dirname "$(dirname "$(readlink -f "$(command -v javac)")")")
  gcc -O2 -shared -fPIC -I"$J/include" -I"$J/include/linux" desktop/glshim.c -o build/libglshim.so -lEGL -lGLESv2
}
W=${1:-checks}
[ $# -gt 0 ] && shift
run() { java -Dwax.shim="$PWD/build/libglshim.so" ${SAVE:+-Dsave="$SAVE"} -cp $D "$@"; }
case "$W" in
  checks) run wax.desktop.Checks rules ;;
  season) run wax.desktop.Season "${1:-1}" "${2:-8}" ;;
  careless) shim; run wax.desktop.Checks careless "${1:-1}" "${2:-80}" ;;
  glitches) shim; run wax.desktop.Checks glitches "${1:-build/glitches}" "${2:-0}" "${3:-9}" ;;
  tour) shim; run wax.desktop.Tour "$@" ;;
  icon) shim; run wax.desktop.Icon "$@" ;;
  listen) shim; run wax.desktop.Listen "$@" ;;
  *) echo "unknown: $W"; exit 2 ;;
esac
