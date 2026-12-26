#!/bin/sh
cd "$(dirname "$0")"; unset JAVA_TOOL_OPTIONS _JAVA_OPTIONS
javac --release 8 -Xlint:-options -d build/lab core/src/sis/sim/*.java desktop/src/sis/lab/*.java 2>&1; exec java -cp build/lab $O "$@"
