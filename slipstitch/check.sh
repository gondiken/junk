#!/bin/sh
# Runs the game's checks on a desktop, using the same code as the phone.
#   ./check.sh                 rules, saving, all 42 slopes, nobody gets stuck
#   ./check.sh season 1 3      robot thumbs, idle to sure, ski all 36 races: level 0-2, tries each
#   ./check.sh season 1 3 0 9  the same for races 0 to 8 only
#   ./check.sh fingers         taps, pushes, flicks, changing thumbs and the first hints
#   ./check.sh careless 1 600  random fingers all over the glass: seed, seconds
#   ./check.sh tour DIR 540 1200 wait:1 shot:first ...   plays by script and takes pictures (see Tour.java)
#   ./check.sh maps            draws the six mountain pictures again
#   ./check.sh listen 0 1 1 f.wav   writes what one race sounds like: race, music, effects
# All but the first, season and listen draw off-screen: they need gcc, libegl-dev, libgles-dev and Mesa.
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
run() { java -Dslip.shim="$PWD/build/libglshim.so" ${SAVE:+-Dsave="$SAVE"} -cp $D "$@"; }
case "$W" in
  checks) run slip.desktop.Checks ;;
  season) run slip.desktop.Season "${1:-1}" "${2:-3}" "${3:-0}" "${4:-36}" ;;
  fingers) shim; run slip.desktop.Fingers ;;
  careless) shim; run slip.desktop.Checks "${1:-1}" "${2:-600}" ;;
  tour) shim; run slip.desktop.Tour "$@" ;;
  maps) shim; run slip.desktop.Posters ;;
  listen) run slip.desktop.Listen "$@" ;;
  *) echo "unknown: $W"; exit 2 ;;
esac
