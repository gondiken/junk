#!/bin/sh
# Runs the automatic checks on a desktop, using the same game code as the phone.
#   ./check.sh             rules, ball, touch, screens, saving, sound
#   ./check.sh career      plays the whole circuit with a simulated person and reports the difficulty
#   ./check.sh pupils      good, slow, wrong and idle pupils go through the coach's lessons
#   ./check.sh plans       one idea at a time against every rival: does good strategy win?
#   ./check.sh balance     computer against computer, for tuning
#   ./check.sh pictures    draws screens to build/pictures.png (needs gcc, libegl-dev, libgles-dev and Mesa)
#   ./check.sh font        remakes assets/font.bin (needs fonts-quicksand, and Barlow Semi Condensed in $BARLOW)
set -eu
cd "$(dirname "$0")"
D=build/desktop
mkdir -p $D
javac --release 8 -encoding UTF-8 -nowarn -Xlint:-options -d $D $(find core/src desktop/src -name '*.java')
case "${1:-checks}" in
  checks) java -cp $D qc.desktop.Checks ;;
  career) java -Dqc.plan=true -cp $D qc.desktop.Career 0.2 0.6 1.0 ;;
  pupils) java -cp $D qc.desktop.Pupils ;;
  plans) java -cp $D qc.desktop.Plans 8 ;;
  balance) java -cp $D qc.desktop.Balance 40 ;;
  font) java -cp $D qc.desktop.BakeFont "$BARLOW/BarlowSemiCondensed-Medium.ttf" /usr/share/fonts/truetype/quicksand/Quicksand-Bold.ttf "$BARLOW/BarlowSemiCondensed-Bold.ttf" assets/font.bin ;;
  pictures)
    J=$(dirname "$(dirname "$(readlink -f "$(command -v javac)")")")
    gcc -O2 -shared -fPIC -I"$J/include" -I"$J/include/linux" desktop/glshim.c -o build/libglshim.so -lEGL -lGLESv2
    java -Dqc.shim="$PWD/build/libglshim.so" -cp $D qc.desktop.Tour build/pictures.png 540 1170 \
      HOME CIRCUIT:1 RIVAL:6 PLAYER:0:3 PRACTICE MATCH:1:0:6 MATCH:12:0:9 MATCH:17:0:6 MATCH:27:0:8 MATCH:36:0:11 ;;
  *) echo "unknown: $1"; exit 2 ;;
esac
