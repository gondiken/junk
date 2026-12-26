#!/bin/sh
# Tries many seeds and proves each result: seeds.sh FROM TO. Good ones are in /tmp/n; copy the best to assets/nights.txt.
cd "$(dirname "$0")"; mkdir -p /tmp/n; rm -f /tmp/n/*; unset JAVA_TOOL_OPTIONS _JAVA_OPTIONS
seq $1 $2 | timeout 100 xargs -P 4 -I{} sh -c 'timeout 60 python3 compose.py /tmp/n/{} {} >/tmp/n/{}.log 2>&1'
cd ..; javac --release 8 -Xlint:-options -encoding UTF-8 -d build/desk core/src/tub/sim/*.java desktop/src/tub/desktop/Check.java
for f in /tmp/n/*.log; do s=${f%.log}; [ -f $s ] && echo $(basename $s) $(grep twice $f) $(java -cp build/desk tub.desktop.Check $s | grep -E "FAIR|UP|QUIET|faults|walk") || tail -1 $f; done
