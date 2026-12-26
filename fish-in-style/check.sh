#!/bin/sh
# Runs the game's checks on a desktop, using the same code as the phone.
#   ./check.sh                    waters can be won, saves and prizes survive
#   ./check.sh season 20 0 35     test players (idle, lazy, masher, clumsy, novice, good) fish every water: tries, from, to
#   ./check.sh journey 0 9        a robot thumb plays waters on the touch screen, pressing the signs a person would
#   ./check.sh careless 1 45      random fingers all over the glass: seed, seconds
#   ./check.sh glitches DIR 0 11  films pages and waters and names pictures that jump
#   ./check.sh tour DIR 540 1200 wait:1 shot:first ...   plays by script and takes pictures (see Tour.java)
#   ./check.sh icon out.png 1024  prints the launcher's picture
#   ./check.sh listen 9 1 1 f.wav writes what one water sounds like: water, music, effects
# They need a JDK, gcc, libegl-dev, libgles-dev and Mesa.
set -eu
cd "$(dirname "$0")"
W=${1:-checks}
[ $# -gt 0 ] && shift
case "$W" in
  checks) ./run.sh Checks rules ;;
  season) ./run.sh Season "${1:-10}" "${2:-0}" "${3:-35}" ;;
  journey) ./run.sh Checks journey "${1:-0}" "${2:-36}" ;;
  careless) ./run.sh Checks careless "${1:-1}" "${2:-45}" ;;
  glitches) ./run.sh Checks glitches "${1:-build/glitches}" "${2:-0}" "${3:-11}" ;;
  tour) ./run.sh Tour "$@" ;;
  icon) ./run.sh Icon "$@" ;;
  listen) ./run.sh Listen "$@" ;;
  *) echo "unknown: $W"; exit 2 ;;
esac
