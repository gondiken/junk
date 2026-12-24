"""Writes assets/sound-license.txt: credits.py <earshot files folder> <out>. Names every recording behind the sounds used in sounds.py."""
import re, sys
SRC, OUT = sys.argv[1:3]
used = sorted(set(re.findall(r"rec\('([^']+)'\)", open('sounds.py').read())))
ids = {u.replace('-', '/', 1) for u in used}
lines = [re.sub(r'(>): `.*', r'\1', l) for l in open(f'{SRC}/CREDITS-RECORDINGS.md').read().splitlines() if l.startswith('- ') and ids & set(re.findall(r'`([^`]+)`', l))]
mit = open(f'{SRC}/LICENSE-EARSHOT.md').read().split('## The earshot licence')[1].strip()
open(OUT, 'w').write(f"""The sounds of Whirligilt were made by tools/sounds.py from two sources.

1. Knocks, clacks, whooshes, bell, bowl and the hum: earshot by Leon Lin (MIT, https://github.com/Leonxlnx/earshot), as published in the npm
package @storytype/sounds-earshot. Files used: {', '.join(used)}.

Public domain (CC0) recordings behind those files:

{chr(10).join(lines)}

2. Koto, marimba, electric piano, bass, pad and drums: FluidR3 GM soundfont, copyright 2000-2002, 2008 Frank Wen, 2008 Toby Smithe, released
under the same MIT licence. The tunes were written for this game.

{mit}
""")
