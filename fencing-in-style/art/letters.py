#!/usr/bin/env python3
"""Writes assets/print.txt, the plain letters for everything that must be read quickly. Needs the Python package Hershey-Fonts.
(assets/letters.txt, the handwriting of the title, has the same form.)"""
from HersheyFonts import HersheyFonts

ALL = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789!?'.,-+:"
CAP, BASE = -12, 9
f = HersheyFonts(); f.load_default_font('futural')
out = ["# Hershey Sans Simplex, drawn by A. V. Hershey at the U.S. National Bureau of Standards (1967). glyph;width;strokes, 1 = height of a capital"]
size = float(BASE - CAP)
for c in ALL:
    g = next(iter(f.glyphs_for_text(c)))
    left = g.left_side if hasattr(g, 'left_side') else 0
    s = [[(x / size, (BASE - y) / size) for x, y in p] for p in f.strokes_for_text(c)]
    out.append("%s;%.3f;%s" % (c, g.char_width / size, "|".join(" ".join("%.3f,%.3f" % q for q in p) for p in s)))
open(__file__.rsplit('/', 2)[0] + "/assets/print.txt" if '/art/' in __file__ else "assets/print.txt", "w").write("\n".join(out) + "\n")
