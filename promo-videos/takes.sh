#!/bin/sh
# Films every take that clips.json uses, in 1080 x 1920 at 60 frames a second.
# Usage: takes.sh GAMES OUT [climb|ski|football|rockpool|garden|beds ...]
# GAMES holds one checkout per game, named after its folder: high-umber, slipstitch, first-post, tidefolk, tilewort.
# Without a graphics card a second of film takes about half a minute to two minutes, so run games side by side.
set -eu
G=$1; T=$2; shift 2
R=$(cd "$(dirname "$0")" && pwd)/record.sh
mkdir -p "$T"
ones() { printf "$1 %.0s" $(seq "$2"); }

# Each helper takes: seconds to film, name of the take, then what the game's own film class wants.
# The long strings are saved games, so that every place is open and the gear looks good.
climb() { JOPT="-Dfps=60 -Dcut=$1" sh "$R" "$G/high-umber" umber.desktop.ClimbFilm "$T/$2" 1080 1920 $3 $4 $5 0.02 "umber 1;$(ones 1 21)$(ones 0 33);$6;1 0 0 0 0 50" 1 2400; }
ski() { JOPT="-Dfps=60 -Dcut=$1" sh "$R" "$G/slipstitch" slip.desktop.SkiFilm "$T/$2" 1080 1920 $3 $4 "slipstitch 2;best $(ones 1 36);worn $6;begun 1;knows 31" $5 0; }
football() { JOPT="-Dfps=60 -Dcut=$1" sh "$R" "$G/first-post" far.game.FootballFilm "$T/$2" 1080 1920 $3 "rules=7;openall=1;met0=1;met1=1;met2=1;met3=1;met4=1;met5=1;met6=1;met7=1;move0=1;move1=1;move11=1;move21=1;move31=1;move41=1;move51=1;move61=1;move71=1;${5:-}" $4; }
rockpool() { JOPT="-Dfps=60 -Dcut=$1" sh "$R" "$G/tidefolk" tide.game.RockpoolFilm "$T/$2" 1080 1920 $3 "version=1;${6:-beaten=111111110000;line=0,2,11,5,9,4}" $4 $5; }
garden() { JOPT="-Dfps=60 -Dcut=$1" sh "$R" "$G/tilewort" wort.game.GardenFilm "$T/$2" 1080 1920 $3 "won=${6:-255};seeds=254;sprouts=31;flower=${7:-0};tile=${8:-0};glaze=${9:-0}" $4 $5; }
bed() { sh "$R" "$G/$1" $2 bed "$T/bed-$1.wav" 0 40; }

for what in ${*:-climb ski football rockpool garden beds}; do case $what in
climb)
  climb 28.2-33.2 Cmoon 5 4 6 "5 0 0 0 0 0"
  climb 1.4-4.6,13.6-18.4 Cred 0 1 3 "0 0 0 0 0 0"
  climb 20.9-24.5 Cmap 0 1 3 "0 0 0 0 0 0"
  climb 9.2-13,29.5-34 Cgreen 3 3 4 "3 3 3 3 3 2" ;;
ski)
  ski 1-5.9,7.2-11 Spink 12 5 42 "6 13 20 21 16 17"
  ski 14-15.6,16.6-19.6 Snight 9 5 60 "0 1 2 3 4 5"
  ski 24.4-27 Saur 30 7 42 "15 31 12 30 34 28"
  ski 1-4.5 Shome -1 5 10 "15 31 12 30 34 28" ;;
football)
  football 0.2-5.2 Fmill 33 40
  football 16.6-20.6 Fvolc 24 30
  football 11.4-17.6 Fsnow 66 30
  football 1-4.5 Fhome -1 30 "ball=0" ;;
rockpool)
  rockpool 40-49.5,51.5-56.8 Rwin 32 70 4 "beaten=111111111111111111111111111111111100;line=9,14,11,16,12,15"
  rockpool 1-4.5 Rhome -1 20 3 ;;
garden)
  garden 0-4 Gone -2 5 14 0
  garden 0.6-5.2 Gtwo -3 5 14 0
  garden 30.6-36.6 Gfin 34 5 60 17179869183 14 6 5
  garden 1-4.5 Ghome -1 5 20 0 ;;
beds)
  bed high-umber umber.desktop.ClimbFilm
  bed slipstitch slip.desktop.SkiFilm
  bed first-post far.game.FootballFilm
  bed tidefolk tide.game.RockpoolFilm
  bed tilewort wort.game.GardenFilm ;;
esac; done
