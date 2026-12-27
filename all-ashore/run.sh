#!/bin/sh
cd "$(dirname "$0")"
unset JAVA_TOOL_OPTIONS _JAVA_OPTIONS
exec java -Xmx${MEM:-3g} -Dashore.shim="$PWD/build/libglshim.so" -cp build/desk:lib/concentus-1.0.2.jar "$@"
