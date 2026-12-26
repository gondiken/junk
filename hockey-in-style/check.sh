#!/bin/sh
# Runs every check that needs no phone, four at a time. Pictures go to the folder given (or none): ./check.sh /tmp/pictures
set -eu
cd "$(dirname "$0")"
OUT=${1:-}
L=build/check
rm -rf $L && mkdir -p $L
[ -z "$OUT" ] || mkdir -p "$OUT"
# The desktop's screen has depth and stencil because the game says so in Gl; the phone's has them only if it is asked there too.
grep -q 'EGL_DEPTH_SIZE, depth, EGL10.EGL_STENCIL_SIZE, Gl.SCREEN_STENCIL' android/src/bone/android/MainActivity.java || echo "FAILED: the phone's screen has no depth"
./sim.sh sim.Truth > $L/truth.txt
export KEEP=1
one() { n=$1; shift; "$@" > $L/$n.txt 2>&1 || { echo "FAILED: $n"; tail -5 $L/$n.txt; }; }
one passes ./sim.sh game.Passes 3
one lazy ./sim.sh game.Lazy 3
one stall ./sim.sh game.Stall 1
one reader ./sim.sh game.Reader 4
one gold ./sim.sh game.Gold 6
one dodge ./sim.sh game.Dodge
one past ./sim.sh sim.Past 20 &
one songs ./sim.sh audio.Songs
one listen ./sim.sh game.Listen 200 &
one hands ./sim.sh game.Hands 3 5 "${OUT:--}" &
one monkey ./sim.sh game.Monkey 7 6 &
wait
for i in 0 1 2 3; do one pupils$i ./sim.sh game.Pupils $i & done; wait
for i in 4 5 6 7; do one pupils$i ./sim.sh game.Pupils $i & done; wait
export JOPT=-Djava.util.concurrent.ForkJoinPool.common.parallelism=1
for w in planner learner shooter tapper; do one robot-$w ./sim.sh game.Robots 4 $w & done; wait
for w in swiper watcher; do one robot-$w ./sim.sh game.Robots 4 $w & done; wait
tail -n 40 $L/truth.txt $L/gold.txt $L/dodge.txt $L/passes.txt $L/stall.txt $L/reader.txt $L/lazy.txt $L/songs.txt $L/listen.txt $L/hands.txt $L/monkey.txt $L/robot-*.txt
grep -h "^[A-Z].* s  right" $L/pupils*.txt
