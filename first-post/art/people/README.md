# People

Makes `assets/people.bin`: a male and a female body, a football kit draped over each, boots and hair.

The bodies come from MakeHuman's base mesh and targets (CC0), which the PyPI package `anny` carries.

    pip install bpy numpy scipy pillow
    pip download --no-deps anny && unzip -d /tmp/anny anny-*.whl     # or set $MPFB to its data/mpfb2/ folder
    cd art/people
    python build.py male && python build.py female                   # into $OUT, by default /tmp/fp
    python export.py ../../assets/people.bin
