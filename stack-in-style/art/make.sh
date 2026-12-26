#!/bin/sh
# Bakes every figure, sign and word into assets/art. Needs gcc and python3 with numpy, pillow and opencv.
set -eu
cd "$(dirname "$0")"
B=../build/art; mkdir -p $B/baked $B/sdf
gcc -O3 -march=native -ffast-math -w -o $B/bake bake.c -lm -lpthread
python3 words.py $B/sdf
$B/bake ${1:-all} $B/baked
[ -n "${1:-}" ] || for w in $(cut -d= -f1 words.txt); do $B/bake $w $B/baked full $B/sdf; done
python3 pack.py $B/baked ../assets
python3 print.py ../assets
