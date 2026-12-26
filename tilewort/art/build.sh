#!/bin/sh
# Paints every picture again into assets/. Needs Python with numpy, scipy and Pillow, and for the letterings the font files.
#   art/build.sh milonga.ttf andika-bold.ttf
set -eu
cd "$(dirname "$0")"
python3 surfaces.py ../assets
python3 plants.py ../assets
python3 signs.py ../assets
[ $# -eq 0 ] || { python3 font.py "$1" ../assets; python3 font.py "$2" ../assets print; }
