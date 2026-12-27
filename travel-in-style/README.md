# Travel in Style

A story game for one Android phone or tablet, in which everything is made of strips of coloured tape. An old red double-decker bursts out of
a barn and drives to the sea, forty years late. You drive it, and you decide who sits next to whom.

- **At the wheel.** Hold to drive, let go to roll. Hills, waves, ramps, and animals that jump aside for the horn. Rolls of tape hang in the air:
  let go over a ramp to glide and catch them. They make the next big jump longer, and seven of them tie two people together, over one seat at most,
  for one more talk; a hard landing shakes a roll off. While somebody talks, the road is smooth and the bus drives herself.
- **The big jump.** Between two stretches the bus takes off. Everybody floats out of their seat and can be put down in another one before she
  lands.
- **One rule.** Everybody has a job and a wish, said when they get on. The bubble over a rider shows what they need now; tap or lift them, and
  whoever can help lights up. Seat the two side by side, and they talk on the road: a question, an answer, and what came of it. Most riders have two
  wishes, each worth half a ticket; then the conductor punches it. A neighbour who can't help says so. Nine tickets keep the road open.
- **Seven seats**, and more people than that. A rider whose ticket is punched steps off to make room, but can't help anybody after that; the
  conductor says so once if somebody still needs them.
- **Lost property** from forty years ago lies on the rack. Each thing belongs to somebody.
- **Two chapters**, ten to fifteen minutes each: to the sea, and home again in the autumn. Four forks in the road and the choice of helper
  decide whom you meet and how each story ends. There are 102 postcards for the endings; a chapter shows about ten.
- Three pictures at the start of a chapter show what is at stake, what one does and how one wins (also in the pause, "What's it all about?"). A strip
  under the tickets keeps count, with the road, the stops and the barrier at its end.
- The stripes of the road are the riders one has helped.
- Balkan music: eight songs in two styles, a wedding brass band and a party beat, written and recorded for the game. While people talk the tune
  rests and the band plays on quietly; people talk through wind instruments.
- No waiting times, chance, payments, missions or reasons to come back tomorrow. The journey is saved at every stop, when the bus leaves it and after every stretch of road; earlier stops can be tried again.
- The conductor explains each thing once, when it first matters. That can be switched off, and read again under his cap.

`assets/story.txt` and `assets/story2.txt` hold all the words. They give the whole story away.

## Build

`./build.sh` makes `build/travel-in-style.apk` with Ubuntu's own packages (listed in the script). Set `TRAVEL_KEYSTORE` to the game's
signing key; an update must use the same key and a higher `VERSION_CODE`. The key is not in this repo. Needs Android 6 and OpenGL ES 3.

## Layout

- `core/src/trip/story`: the reader of the story files (`Story`, which explains the format) and the rules of a journey (`Trip`).
- `core/src/trip/game`: everything on the screen, as a row of beats (`App`), the bus, its springs and the road (`World`), how she drives (`Motor`),
  the people (`Folk`, from `assets/folk.txt`), the places (`Scenery`), pictures of long ago (`Past`), and what is kept (`Save`).
- `core/src/trip/gfx`: drawing. People, places and the bus are not pictures: `Ink` lays them of bars and ribbons, anew for every frame; `core/src/trip/audio`: mixer (`Sound`) and the reader of the songs (`Song`). `android`: the app around it.
- `desktop`: the same game without a window, for checks and pictures.
- `art`: makes the rest of `assets`: `parts.py` (small things, icons, letters), `songs.py` (the songs: scores and recording,
  with the players in `band.py`), `sounds.py` (everything else that is heard; their first lines say what they need), and `icon.py`. Needs numpy, scipy,
  skia-python, pillow, ffmpeg.
- `lib`: Concentus, an Opus decoder in Java, with its licence.
- Sound credits: `assets/sound-credits.txt`. Letters: Andika, under the SIL Open Font License (`art/fonts`).

## Checks

- `./check.sh`: robots play the rules, then the real game by touching it; every frame of whole journeys is searched for holes, missing
  people and jumps; random fingers, with the app closed and opened in between.
- `./run.sh Tour out 1080 2340 0.4 start 0 until Fork shot journey 5`: pictures of anything; the words are in `Tour.java`.
