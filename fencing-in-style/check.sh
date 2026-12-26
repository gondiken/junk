#!/bin/sh
# Desktop checks, about three minutes: fair rivals, whole careers through the touch screen, random fingers, blinks and jumps, loudness.
set -eu
cd "$(dirname "$0")"
./desk.sh; rm -f build/failed
./simrun.sh wire.game.Robot career
./simrun.sh wire.game.Robot 60
export MEM=900m
for p in idea flick tap; do ./run.sh wire.desktop.Lessons $p || touch build/failed & done; wait; [ ! -e build/failed ]
./run.sh wire.desktop.Hands build/a.png 640 288 "" beginner 5 5000 0 0 3 & A=$!
./run.sh wire.desktop.Hands build/b.png 640 288 "" thinker 4 5000 0 0 3 & B=$!
./run.sh wire.desktop.Glitch play build/glitch 'seen=1;taught=7;offered=31;won=8' 20 & C=$!
wait $A; wait $B; wait $C
./run.sh wire.desktop.Glitch monkey 1 600 & A=$!
./run.sh wire.desktop.Glitch monkey 2 600 & B=$!
./run.sh wire.desktop.Glitch monkey 3 600 & C=$!
wait $A; wait $B; wait $C
./run.sh wire.desktop.Glitch elbows 'seen=1;taught=7;offered=31;won=12' 120
./run.sh wire.desktop.Listen build/listen
