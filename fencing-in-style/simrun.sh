#!/bin/sh
# Runs a check that needs no picture: ./simrun.sh wire.game.Robot 40
cd "$(dirname "$0")"; unset JAVA_TOOL_OPTIONS _JAVA_OPTIONS; mkdir -p build/sim
javac --release 8 -encoding UTF-8 -Xlint:-options -nowarn -sourcepath core/src -d build/sim core/src/wire/sim/*.java desktop/src/wire/game/*.java && exec java -cp build/sim "$@"
