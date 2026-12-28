#!/bin/sh
# Runs a check: ./run.sh heist.desktop.Robots arguments
cd "$(dirname "$0")"; exec java -Xmx3g -Dheist.shim="$PWD/build/desk/shim.so" -cp build/desk/c:lib/concentus-1.0.2.jar "$@" 2>&1 | grep --line-buffered -v "^Picked up"
