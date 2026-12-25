# promo-videos

Short vertical clips (1080 x 1920, 60 frames a second, 15 to 16 seconds) of five games in this repo, for TikTok, YouTube Shorts and
Instagram: Climb in Style (`high-umber/`), Ski in Style (`slipstitch/`), Football by Mail (`first-post/`), Rockpool Rumble (`tidefolk/`)
and Garden Rivals (`tilewort/`).

Everything on screen is the real game, played by a small robot in `record/` that touches the screen as a finger would. The round dot
shows where it touches. The game is stepped a sixtieth of a second at a time and drawn without a phone, so the film is smooth
however slowly it is drawn. The last shot of each clip is the game's own title screen.

## Making the clips again

Needs a JDK, gcc, Mesa (`libegl-dev libgles-dev`), ffmpeg, npm, and Python with Pillow, fonttools and brotli.

1. Check out each game's folder side by side in one folder, for example with `git worktree`. Some games are still on branches of their own.
2. `sounds/notes.sh` fetches the two instruments used in the music.
3. `takes.sh GAMES TAKES` films every take and the music. It is slow without a graphics card.
4. Unpack the npm packages `@fontsource/caveat-brush`, `caprasimo`, `yuji-boku` and `milonga` into `FONTS/<name>/`, and set `CHARTER` to
   `first-post/assets/charter/bold.pfb`.
5. `python3 edit.py TAKES TAKES FONTS OUT` cuts the clips as `clips.json` says: which seconds, which words, which music.

To look for new moments quickly, film small and only a few frames a second: `JOPT=-Dlook=30 record.sh ...`.

## Sound and lettering

- Hits, steps and crowds: the games' own effects, from npm `@storytype/sounds-earshot` (MIT, from CC0 recordings) or computed by the games.
- Music: the games' own tunes. In Climb in Style and Garden Rivals the harp and guitar notes are replaced by ones from the same MIT package,
  and the cello, birds, water and crickets are left out, because their licences ask for a credit or could not be confirmed.
- Captions: Caveat Brush, Caprasimo, Yuji Boku and Milonga (SIL Open Font License) and Charter (Bitstream's free licence).
