#!/bin/sh
# Runs the desktop checks, about a minute each: ./check.sh [proof|endless|hands|wild|glitch|sound]
set -eu
cd "$(dirname "$0")"
./desk.sh
OUT=${OUT:-build/checks}
mkdir -p "$OUT"
case ${1:-all} in
  proof|all) for i in 0 16 32 48; do ./run.sh Proof $i $((i + 16)) & done; wait ;;
esac
case ${1:-all} in
  endless|all) ./run.sh Proof endless ;;
esac
case ${1:-all} in
  hands|all) ./run.sh Hands plan 0 32 & ./run.sh Hands plan 32 64 & wait ;;
esac
case ${1:-all} in
  wild|all) ./run.sh Hands fine
    ./run.sh Hands wild 300 1 & ./run.sh Hands wild 300 2 & wait ;;
esac
case ${1:-all} in
  sound|all) ./run.sh Listen "$OUT" ;;
esac
case ${1:-all} in
  glitch|all) for k in play menu crash end zoom endless; do ./run.sh Glitch "$OUT" $k & done; wait ;;
esac
