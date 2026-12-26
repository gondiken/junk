# Freekick in Style

Called Far Post until version 1.5 and Top Corner in 1.5.1; the folder, package and app id keep the first name so that updates install over the old one.

A free-kick game for Android, made of coloured powder: swipe to bend the ball round the wall, then dive in goal when the other side kicks. It is an original game with its own players, grounds, art and sound, made for personal use. Native, offline, no ads, purchases, timers or chance.

- **Tour**: 32 rivals at eight grounds, each a little harder. Beating one wins a named piece of gear, shown beforehand.
- **Cups**: three knock-outs of eight. **Puzzles**: 48 set pieces to work out. **Targets**: ten balls, the same every time.
- **Practice**: free kicks from anywhere, or saves, with no score kept.
- **Locker**: your player, 39 kits, boots, balls and gloves. Gear helps a little; everything can be done with what you start with.

## Physics

Sizes are real: a 7.32 by 2.44 m goal, the true box, kicks from 18 to 27 m at 65 to 115 km/h. The ball carries spin, which bends it, makes it dip and changes how it leaves turf, posts and boards; air slows it as measured in wind tunnels. The keeper reads, shuffles, pushes off one foot and then only gravity moves them, so a good corner is out of reach and a central shot is not.

## Movement

Nobody plays fixed animations. Whoever is in charge (`World.pose`) says what is wanted, a pose from `Moves` or `Acts` or somewhere to go, and `Body` makes it bodily: feet stay planted until they step, one movement runs into the next, arms and head follow the trunk a little late, knees and elbows neither whip round nor go into the ground. Most of what people do is recorded from real people (`Clip`, `assets/moves.dat`): walking, running, jumping, getting up, waiting, celebrating, sulking and three real free kicks. A kick's run-up is played by the distance left to the ball, so it always meets it, and by the clock once the ball has gone. Only the keeper's dives, the wall's jump and a few gestures are written by hand. Feet have a toe joint, so soles bend, hands are kept outside the body, and loose cloth trails a little behind (`uSway`). `BodyTest` watches hundreds of kicks frame by frame for folding, skating, floating and sudden jumps; run it after any change to movement.

The person's keeper (`Keeper.steer`) follows the finger until the feet leave the grass, then only the arms do. `TouchTest` asks for a far save in eleven ways (press, slow drag, flick, tap, early press) at four frame rates; each must be a real dive to that side.

## Look

Everything is dry pigment on a pale floor, like the powder people throw at colour festivals. The material decides how things are drawn and how they move, so keep new parts in it:

- `Tone` holds the few pigments each ground is made of; scenery is mapped to the nearest one. Colours are laid on in a denser and a thinner shade (`lay` in `Shaders`), never lit smoothly, and thin out to the bare floor with distance. Two grounds are dark, and there the writing turns pale.
- The scene is drawn into one picture, and a last pass crumbles every edge by a grain or two. That is also what smooths edges, so no multisampling is asked for.
- `Powder` is loose pigment: bodies shed it from whatever moves fast (`World.shed`), the ball drags it, and kicks, saves, posts and goals throw it. A grain is sent to the graphics chip once, when it is thrown. What lands stays on the pitch until the match is over.
- Writing is dark ink; headlines are pressed pigment like the title; what to press first is a pile of yellow. No outlines except round the goal and the ball, which must stand out from the crowd.
- On a slow phone `App.lighter` draws a coarser picture and fewer grains.

People are carved figures, not copies of real ones: heads, hands and feet a little large, dark oval eyes, thick brows, a drawn mouth. That is on purpose, since half-real faces look eerie. `Face` gives each a mood, blinks and eyes that follow the ball; nobody holds one pose for long (`Acts.fidget`). After a goal the camera comes round to the scorer's face.

## Sound

Three tunes take turns in the menus and only a beat stays on during a match. They are played by `make_sounds.py` on recorded drums and synthesised notes.

## Build

```sh
sudo apt-get install default-jdk aapt apksigner zipalign dalvik-exchange libandroid-23-java
KEYSTORE=/path/to/signing.keystore ./build.sh    # makes build/far-post.apk
```

Always sign with the same key and raise `versionCode` in `android/AndroidManifest.xml`, or the phone will not install the new version over the old one. The key is not in this repository.

## Layout

- `core/`: the game in plain Java. `sim/` ball flight, wall and keeper; `game/` rules, menus, saving; `gfx/` drawing (OpenGL ES 3).
- `android/`: the thin part that knows about the phone: screen, touch, sound, vibration.
- `assets/`: made by the scripts in `tools/`: `sculpt.py` (people), `bake_moves.py` (recorded movement), `make_sounds.py`, `bake_font.py`, `make_icon.py` (icon, logo, pictures of gear).
- `test/`: runs on a desktop with the LWJGL 3 jars (core, opengles, egl and their natives) on the class path. `SimTest` ball and keeper, `TouchTest` the keeper's controls, `OddsTest` how often an ordinary thumb keeps a rival's kick out, `BodyTest` how people move, `PieceTest` every set piece can be done, `BotTest` plays whole duels and taps at random; `Tour`, `Look3D`, `Close` and `Pictures` draw stills; `Fit` follows one person closely through a kick.

New gear goes at the end of its list in `Gear.java`, because saves refer to it by position.

## Credits

Lettering: Jost (SIL Open Font Licence, `assets/JOST-OFL.txt`). Many sounds start from earshot by Leon Lin (MIT) and the public domain recordings behind it, listed in `assets/SOUND-CREDITS.txt`. The recorded movements are made from the DeepMimic motion clips that come with Bullet Physics' pybullet 3.2.7 (zlib licence), retargeted and altered here. Kicks, waiting, joy and frustration come from the Carnegie Mellon motion capture database, in Bruce Hahne's bvh conversion (`una-dinosauria/cmu-mocap`): the data used in this project was obtained from mocap.cs.cmu.edu; the database was created with funding from NSF EIA-0196217.

## Design rule

A new player should understand the game by looking and trying, not by reading. First launch opens on a pitch with an open goal; controls are shown by a moving ghost finger; modes, tasks and prizes are pictures.
