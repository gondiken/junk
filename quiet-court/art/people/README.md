# How the people, clothes, rackets and leaves are made

These scripts write `assets/models.bin` and `assets/leaves.bin`. The game does not need them to run or build.

They start from the MakeHuman base mesh and its shape targets, which are public domain (CC0), and add a
style of their own: larger eyes and hands, stronger limbs, draped clothes, hair, shoes and a racket.

1. Make a Python environment with `numpy scipy pillow bpy`.
2. Unpack the PyPI wheel `anny` to `/tmp/anny`; the MakeHuman data is in `anny/data/mpfb2`.
3. Copy this folder to `/tmp/pp` and work there.
4. `python build.py male` and `python build.py female` (about 40 seconds each).
5. `python export.py <repo>/assets/models.bin`
6. `python leaves.py <repo>/assets/leaves.bin`

`build.py` drapes the shirts and shorts over the body, bakes soft shading into the corners and makes the seated
spectators. `person.py` holds the proportions and the face changes that `Look.face()` mixes for every rival.
