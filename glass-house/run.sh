#!/bin/sh
cd "$(dirname "$0")"
exec java -Xmx3g -Dfar.shim="$PWD/build/libglshim.so" -Dgh.shim="$PWD/build/libglshim.so" -cp build/desk "$@"
