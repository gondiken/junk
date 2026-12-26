"""Writes assets/cords.bin: every drawing of the game."""
import sys
import figures, things, letters_cord
from cord import ALL, save
print(len(ALL), 'drawings,', save((sys.argv[1] if len(sys.argv) > 1 else '../assets') + '/cords.bin'), 'bytes')
