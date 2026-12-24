# Far Post

A calm free-kick game for Android: swipe to bend the ball round the wall, then dive in goal when the other side kicks. It is an original game with its own players, grounds, art and sound, made for personal use. Native, offline, no ads, purchases, timers or chance.

- **Tour**: 32 rivals at eight grounds, each a little harder. Beating one wins a named piece of gear, shown beforehand.
- **Cups**: three knock-outs of eight. **Puzzles**: 48 set pieces to work out. **Targets**: ten balls, the same every time.
- **Practice**: free kicks from anywhere, or saves, with no score kept.
- **Locker**: your player, 39 kits, boots, balls and gloves. Gear helps a little; everything can be done with what you start with.

## Physics

Sizes are real: a 7.32 by 2.44 m goal, the true box, kicks from 18 to 27 m at 65 to 115 km/h. The ball carries spin, which bends it, makes it dip and changes how it leaves turf, posts and boards; air slows it as measured in wind tunnels. The keeper reads, shuffles, pushes off one foot and then only gravity moves them, so a good corner is out of reach and a central shot is not.

## Look

Low natural light, long shadows, haze and depth, seen as if through a camera. No outlines, paper or print textures: menus are set in light directly over the scene. Keep new screens in it.

## Build

```sh
sudo apt-get install default-jdk aapt apksigner zipalign dalvik-exchange libandroid-23-java
KEYSTORE=/path/to/signing.keystore ./build.sh    # makes build/far-post.apk
```

Always sign with the same key and raise `versionCode` in `android/AndroidManifest.xml`, or the phone will not install the new version over the old one. The key is not in this repository.

## Layout

- `core/`: the game in plain Java. `sim/` ball flight, wall and keeper; `game/` rules, menus, saving; `gfx/` drawing (OpenGL ES 3).
- `android/`: the thin part that knows about the phone: screen, touch, sound, vibration.
- `assets/`: made by the scripts in `tools/`: `sculpt.py` (people), `make_sounds.py`, `bake_font.py`, `make_icon.py` (icon, logo, pictures of gear).
- `test/`: runs on a desktop with the LWJGL 3 jars (core, opengles, egl and their natives) on the class path. `SimTest` ball and keeper, `PieceTest` every set piece can be done, `BotTest` plays whole duels and taps at random; `Tour`, `Look3D`, `Close` and `Pictures` draw stills.

New gear goes at the end of its list in `Gear.java`, because saves refer to it by position.

## Credits

Lettering: Jost (SIL Open Font Licence, `assets/JOST-OFL.txt`). Many sounds start from earshot by Leon Lin (MIT) and the public domain recordings behind it, listed in `assets/SOUND-CREDITS.txt`.

## Design rule

A new player should understand the game by looking and trying, not by reading. First launch opens on a pitch with an open goal; controls are shown by a moving ghost finger; modes, tasks and prizes are pictures.
