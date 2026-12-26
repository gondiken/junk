#!/bin/sh
# Runs a check that needs no picture: ./simrun.sh gilt.game.Lab
cd "$(dirname "$0")"; unset JAVA_TOOL_OPTIONS _JAVA_OPTIONS; mkdir -p build/sim; unset JAVA_TOOL_OPTIONS _JAVA_OPTIONS
javac --release 8 -Xlint:-options -nowarn -d build/sim core/src/gilt/sim/*.java desktop/src/gilt/game/Lab.java desktop/src/gilt/game/Robot.java desktop/src/gilt/game/Duel.java desktop/src/gilt/game/Tune.java desktop/src/gilt/game/Tops.java desktop/src/gilt/game/Wall.java && exec java -cp build/sim "$@"
