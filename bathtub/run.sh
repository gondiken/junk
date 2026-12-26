#!/bin/sh
# Compiles the desktop checks and runs one: ./run.sh Tour ...
set -eu
cd "$(dirname "$0")"
unset JAVA_TOOL_OPTIONS _JAVA_OPTIONS || true
mkdir -p build/desk build/png
J=$(dirname "$(dirname "$(readlink -f "$(command -v javac)")")")
[ build/libglshim.so -nt desktop/glshim.c ] || gcc -shared -fPIC -O2 -o build/libglshim.so desktop/glshim.c -I"$J/include" -I"$J/include/linux" -lEGL -lGLESv2
if [ -z "${SKIP:-}" ]; then
  # Java on a desktop cannot read WebP, so the pictures are kept as PNG too.
  python3 -c "
import glob, os
from PIL import Image
for f in glob.glob('assets/*.webp'):
    o = 'build/png/' + os.path.basename(f)[:-5] + '.png'
    if not os.path.exists(o) or os.path.getmtime(o) < os.path.getmtime(f): Image.open(f).convert('RGBA').save(o, compress_level=1)"
  javac --release 8 -encoding UTF-8 -nowarn -Xlint:-options -d build/desk $(find core/src desktop/src -name '*.java')
fi
C=$1; shift
exec java ${JOPT:-} -Djava.awt.headless=true -Dtub.shim="$PWD/build/libglshim.so" -cp build/desk tub.desktop."$C" "$@"
