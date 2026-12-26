#!/bin/sh
# Desktop checks; needs a JDK, gcc and Mesa (libegl-dev libgles-dev). About ten minutes with four cores.
set -eu
cd "$(dirname "$0")"
mkdir -p build
./run.sh Listen build/check.wav 20 0x57 1 1
export SKIP=1
# The rules: a planner always keeps the road open, a beginner mostly, random seats seldom.
./run.sh Robots 60 & ./run.sh Robots 60 2 & wait
# The real screen: no holes, nobody missing. The jumps are meant to be cards that open.
for p in 0 1; do for f in "0 4" "4 99"; do set -- $f; JOPT="-Dfrom=$1 -Dto=$2" ./run.sh Glitch build/look$p$1 $p ${WAYS:-5} beginner & done; done; wait
./run.sh Monkey 270 585 1 600 & ./run.sh Monkey 400 640 2 600 1 & ./run.sh Monkey 300 400 3 600 1 & wait
