# Last Kite Flying

Formerly Cutwind; the folder, app id and signing key keep that name so that updates install over it.

A kite duel for one Android phone, on marbled paper. Two kites, two lines: where the lines cross they saw at each other, and the
first to part sends its kite off with the wind.

- **One finger.** Drag anywhere and the kite follows, faster for faster drags. Tap, and it darts there. Let go, and the line runs
  slack: it is hard to cut, and cuts nothing.
- **Color cuts pale.** The middle of every line is coloured and set with slivers of glass; both ends, below the kite and above the
  spool, are pale and bare. Where colour is pulled across pale, the pale line is cut. Nothing else cuts: colour on
  colour only gives a small white spark, and pale on pale does nothing. A faster pull cuts quicker. A burst at the crossing shows whose line is cutting, and only the line being cut trembles.
- **No best height.** Your colour reaches their pale from above or below, and theirs reaches yours, so it depends on where both kites
  are. Rivals look ahead with the same rules. `cut.desktop.Heights` checks that every fixed height loses to some other. Lost matches make
  the next try easier, but not when they were flown on a beat or at one height throughout.
- **The count** on top shows for each side its face, the kites it has left and the strands left in its line.
- **Look, then pull.** A long pull cuts, rubbing on the spot hardly does. Circling on and
  on makes the kite dizzy. Any movement repeated on a beat gets read: the rival shuts its eyes, smiles and lets your line slide by.
- **Three strands.** Each one lost takes a bow off the kite's tail and leaves a fray on the line.
- **The sky is the wind.** It is pigment floating on water: kites comb it, gusts draw it sideways, whirlwinds wind it up, and every
  cut drops ink into it. After a win a sheet of paper is laid on it and pulled off, and that print can be flown as a kite's paper.
- Six places with five rivals each. Every rival's prize hangs beside them beforehand: kites, lines, papers and tails. Kites and lines fly
  differently, and the shed lets you fly what you pick. After the last rival there is one long line of them, one kite each.
- Two people can play on one phone, each on their own half.
- No timers, chance, payments or missions. The only text: the title, a few words (`Coach.java`) until each has been followed once or twice, and
  how a round went.

## Build

`./build.sh` makes `build/cutwind.apk` with Ubuntu's own packages (listed in the script). Set `CUTWIND_KEYSTORE` to the game's signing
key; an update must use the same key and a higher `VERSION_CODE`. The key is not in this repo. Needs Android 6 and OpenGL ES 3.

## Layout

- `core/src/cut/sim`: flight, wind, sawing, and the rivals' minds (`Pilot` plays a few drags forward and takes the best).
- `core/src/cut/gfx`: `Sky` is the pigment, `Art` lays marbled sheets into cut shapes; kites, tails, lines and creatures.
- `core/src/cut/game`: pages, matches, shed, gear, rivals. `core/src/cut/audio`: mixer and tunes.
- `android`: the app around it. `desktop`: the same game without a window, for checks and pictures.
- `art`: makes everything in `assets`: `skies.py`, `papers.py`, `places.py`, `cut.py` (each takes the assets folder), and
  `sounds.py` (takes the mp3 folder of npm `@storytype/sounds-earshot` 1.6.1 too). Needs numpy, scipy, numba, skia-python, pillow and ffmpeg.
- Gear is saved by its place in the lists in `Gear.java`: only add at the end.
- Sound credits: `assets/sound-credits.txt`. The title is set in Rakkas (`art/rakkas-license.txt`).

## Checks

- `./check.sh`: robot thumbs play every rival through the touch screen; its first lines say what to expect. `cut.game.Career` plays from
  the first launch on, with won gear: mindless movements must stay stuck early, a clumsy beginner must finish.
- `./run.sh Tour out.png 540 1170 done:7 fly:7 play:4 shot`: pictures of anything; the words are listed in `Tour.java`.
- `./run.sh Monkey 270 585 1 300`: random fingers, for crashes. `./run.sh Glitch 8 30 out.png`: things that blink between frames
  (fluttering bows count too, so look at the pictures).
