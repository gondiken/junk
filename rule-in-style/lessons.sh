#!/bin/sh
# Plays every lesson the right way and the wrong ways, with real presses; each line should end in ok. Four at a time.
set -eu
cd "$(dirname "$0")"
export LP_NUM_THREADS=1
lesson() { n=$1; want=$2; shift 2; o=$(./run.sh Tour build/l$n$want.png 270 585 1 press lessons press teach$n wait 0.6 "$@" state 2>&1); echo "$o" | grep -q "$want" && echo "lesson $n $want: ok" || echo "lesson $n should be $want: FAULT $(echo "$o" | tail -3 | cut -c1-200)"; }
part() { case $1 in
0) lesson 0 GOOD tile 2 2 press weave wait 0.5 tile 4 3 press weave wait 1 press end wait 3 clear wait 1
   lesson 0 FAILED tile 2 2 press weave wait 0.5 press end wait 4
   lesson 1 GOOD tile 2 3 tile 4 2 wait 1 press found wait 1.5
   lesson 1 FAILED tile 2 3 tile 2 2 wait 1
   lesson 2 GOOD press book press p:6 press study wait 1
   lesson 2 FAILED press book press p:0 press study wait 1 ;;
1) lesson 3 GOOD tile 4 4 tile 4 3 wait 0.8 tile 2 3 tile 3 2 wait 1.5 tile 4 3 tile 3 2 wait 2
   lesson 3 FAILED tile 2 3 tile 3 2 wait 2 tile 4 4 tile 4 3 wait 0.8 tile 3 2 wait 2
   lesson 4 GOOD tile 2 4 tile 3 3 wait 0.8 press end wait 6
   lesson 4 FAILED press end wait 6
   lesson 5 GOOD tile 2 4 press weave wait 0.5 tile 3 3 press weave wait 1
   lesson 5 FAILED tile 2 5 press weave wait 0.5 tile 3 6 press weave wait 1 ;;
2) lesson 6 GOOD tile 2 2 press weave wait 1
   lesson 6 FAILED tile 4 4 press weave wait 1
   lesson 7 GOOD tile 2 6 tile 2 4 wait 0.8 press end wait 4 press end wait 5
   lesson 7 FAILED press end wait 4 press end wait 5
   lesson 8 GOOD tile 4 2 press givefolk wait 1.5
   lesson 8 open press menu press close wait 1 ;;
3) lesson 9 GOOD press head1 press give wait 1 press ask1 wait 1.5
   lesson 9 open press head1 wait 1
   lesson 10 GOOD tile 1 4 tile 1 3 wait 0.8 tile 3 1 wait 1.5 tile 4 4 tile 4 3 wait 0.8 tile 3 1 wait 2
   lesson 10 FAILED tile 1 4 tile 2 2 wait 0.8 tile 3 1 wait 2 tile 4 4 tile 4 2 wait 0.8 tile 3 1 wait 2
   lesson 11 GOOD tile 2 6 tile 3 3 wait 1.5 press end wait 4 tile 2 5 tile 3 3 wait 1.5 ends 4 wait 1
   lesson 11 FAILED ends 8 ;;
esac; }
for i in 0 1 2 3; do part $i & done
wait
