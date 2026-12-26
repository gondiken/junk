#!/bin/sh
# Desktop checks: every puzzle can be solved, and a robot with an unsteady finger plays every rival. Takes a few minutes.
set -eu
cd "$(dirname "$0")"
sh desk.sh
./run.sh gh.game.Maker check
./run.sh gh.game.Pupils
./run.sh gh.game.Robot 0.5 8 3 0 11 & A=$!
./run.sh gh.game.Robot 0.5 8 3 12 23 & B=$!
wait $A; wait $B
