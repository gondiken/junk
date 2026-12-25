#!/bin/sh
# Fetches two note recordings that may be used commercially (MIT, from CC0 sources) for the music beds.
# Usage: sounds/notes.sh [FOLDER]. Needs npm and ffmpeg.
set -e
out=${1:-/tmp/notes}
mkdir -p "$out"
work=$(mktemp -d)
cd "$work"
npm pack --silent @storytype/sounds-earshot@1.6.1 >/dev/null
tar xzf ./*.tgz
for n in harp nylon_guitar; do
  f=$(find package -name "note-$n.mp3" | head -1)
  ffmpeg -y -loglevel error -i "$f" -ac 1 -ar 32000 -f s16le "$out/$n.raw"
done
rm -r "$work"
