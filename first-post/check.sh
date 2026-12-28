#!/bin/sh
# Desktop checks; needs a JDK, gcc and Mesa (libegl-dev libgles-dev). Prints what failed; takes a few minutes.
set -eu
cd "$(dirname "$0")"
mkdir -p build/desk
J=$(dirname "$(dirname "$(readlink -f "$(command -v javac)")")")
gcc -shared -fPIC -O2 -o build/libglshim.so desktop/glshim.c -I"$J/include" -I"$J/include/linux" -lEGL -lGLESv2
javac --release 8 -encoding UTF-8 -nowarn -Xlint:-options -cp "lib/*" -d build/desk $(find core/src desktop/src -name '*.java')
run() { java -Dfar.shim="$PWD/build/libglshim.so" -cp "build/desk:lib/*" "$@"; }
P=""; for p in 0 1 2 3; do run far.game.Checks rules $p 4 & P="$P $!"; done; for p in $P; do wait "$p"; done
run far.game.Checks sound
# The songs: every note against its chord, and how loud each is.
run far.audio.Band
# Nothing goes through anybody, headers are fought for, and few go in from afar.
run far.desktop.Duel
run far.desktop.Limbs 0 120
run far.desktop.Shoves 0 120
# Every pass reaches the player it was meant for, and no ball bends in a way the foot that struck it could not.
P=""; for p in 0 1 2 3; do run far.desktop.Passes $p 4 & P="$P $!"; done; for p in $P; do wait "$p"; done
# No joint more than 15 degrees past its end, no leg or arm held as nobody in 1,242 recordings holds it, no limb through the body, no ball played by somebody who is not there.
P=""; for p in 0 1 2 3; do run -Dper=15 far.desktop.Bones $p 4 1 & P="$P $!"; done; for p in $P; do wait "$p"; done
# A referee who knows the laws of the game and nothing of its code, over thousands of attacks.
P=""; for p in 0 1 2 3; do run far.desktop.Referee $p 4 12 & P="$P $!"; done; for p in $P; do wait "$p"; done
# No skin stretched, no neck pulled out; nobody runs through anybody.
P=""; for p in 0 1 2 3; do run far.desktop.Skins $p 16 3 & P="$P $!"; done; for p in $P; do wait "$p"; done
P=""; for p in 0 1 2 3; do run far.desktop.Through $p 4 & P="$P $!"; done; for p in $P; do wait "$p"; done
P=""; for p in 0 1 2 3; do run far.desktop.Handball $p 16 & P="$P $!"; done; for p in $P; do wait "$p"; done
# Forwards wait onside, defenders keep a line as high as real ones do.
run far.desktop.Teams 0 1
# In front of goal the ball is played as it comes; rivals mark, and do not clear it to the feet of an attacker.
run far.desktop.Defence 0 1
# Lines drawn by a shaky finger, and two fingers on the view.
run far.game.Checks hand 540 1170
run far.game.Checks hand 1200 700
# Every story move, drawn with a finger, on a tall phone, a short one, a tablet and an unfolded phone.
for s in "540 1170" "540 960" "600 800" "1200 700"; do
  echo "Screen $s"
  P=""
  for r in "0 30" "30 60" "60 90" "90 120"; do run far.game.Checks touch $s $r & P="$P $!"; done
  for p in $P; do wait "$p"; done
done
run far.desktop.Tour build/end.png 200 430 monkey:1:400 still
