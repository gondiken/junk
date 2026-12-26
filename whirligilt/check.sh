#!/bin/sh
# Desktop checks, about six minutes: how fair the bowls and tops are, whether the coach tells the truth, whether pupils of all kinds get through its lessons, play through the touch screen, random fingers, blinks and jumps.
set -eu
cd "$(dirname "$0")"
./desk.sh
./simrun.sh gilt.game.Robot 16
./simrun.sh gilt.game.Tops 6
./simrun.sh gilt.game.Wall 6000
java -cp build/desk gilt.game.Truth 10
export MEM=1200m
./run.sh gilt.desktop.Play each 0 0 9 4 & A=$!
./run.sh gilt.desktop.Play each 1 10 19 4 & B=$!
./run.sh gilt.desktop.Play each 2 20 29 4 & C=$!
wait $A; wait $B; wait $C
./run.sh gilt.game.Pupils 3 1 2 & A=$!
./run.sh gilt.game.Pupils 3 3 4 & B=$!
./run.sh gilt.game.Pupils 3 5 6 & C=$!
wait $A; wait $B; wait $C
./run.sh gilt.desktop.Hands
./run.sh gilt.desktop.Play monkey 3 8 & A=$!
./run.sh gilt.desktop.Play monkey 6 8 & B=$!
./run.sh gilt.desktop.Glitch build/glitch 'won=8;top=8;thrown=1' & C=$!
wait $A; wait $B; wait $C
