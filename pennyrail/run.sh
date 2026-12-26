#!/bin/sh
# Runs one of the desktop checks: ./run.sh Tour ...
cd "$(dirname "$0")"
C=$1
shift
exec java -XX:+UseSerialGC -Djava.awt.headless=true -Djava.library.path=build/desk ${JOPT:-} -cp build/desk penny.desktop.$C "$@"
