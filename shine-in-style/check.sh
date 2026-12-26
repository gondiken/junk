#!/bin/sh
# Checks on a desktop, with the same code as the phone. They need a JDK, gcc, libegl-dev, libgles-dev and Mesa.
#   ./check.sh players [tries] [first last]     test players in the rooms: tapping at random, lazy, thinking
#   ./check.sh lamps                            can every group of lamps be lit with one throw, with and without the pieces
#   ./check.sh reach                            can everything in every room be walked to or hit
#   ./check.sh fingers [minutes] [seed]         random fingers on every page
#   ./check.sh page out save home|road|folk|kit|lessons|taleN|room seconds...   pictures of a page (save: -, mid, end, g0..g5)
#   ./check.sh way out room|- give|keep seconds step [player]   plays on and on as a person would, in rows of pictures
#   ./check.sh card out.png room given player [x y]...   plays until a card shows, then presses on it
#   ./check.sh film out.png room given from step count [player seed]   pictures of a room being played
#   ./check.sh hear out.wav scene land seconds [m|fx]   writes down what a place sounds like
set -eu
cd "$(dirname "$0")"
W=${1:-players}; [ $# -gt 0 ] && shift
./desk.sh
case "$W" in
  players) ./run.sh shine.desktop.Career "${1:-4}" "${2:-0}" "${3:-50}" ;;
  lamps) ./run.sh shine.desktop.Lamps "$@" ;;
  reach) ./run.sh shine.sim.Reach "$@" ;;
  fingers) ./run.sh shine.desktop.Monkey "${1:-25}" "${2:-1}" ;;
  page) ./run.sh shine.desktop.Pages "$@" ;;
  way) ./run.sh shine.desktop.Way "$@" ;;
  card) ./run.sh shine.desktop.Cards "$@" ;;
  film) ./run.sh shine.desktop.Film "$@" ;;
  hear) ./run.sh shine.desktop.Hear "$@" ;;
  *) echo "unknown: $W"; exit 2 ;;
esac
