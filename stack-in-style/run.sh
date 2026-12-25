#!/bin/sh
cd "$(dirname "$0")"
unset JAVA_TOOL_OPTIONS _JAVA_OPTIONS
exec java -Xmx${MEM:-3g} -Dsis.shim="$PWD/build/libglshim.so" -cp build/desk "$@"
