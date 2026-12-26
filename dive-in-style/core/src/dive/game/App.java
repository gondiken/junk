package dive.game;

import dive.audio.Sound;
import dive.gfx.*;
import dive.sim.*;

/** The whole game: the title, the road of dives, the wardrobe, the shelf of trophies, and play. */
public final class App {
    public static final int DOWN = 0, MOVE = 1, UP = 2, CANCEL = 3;
    public static final int HOME = 0, ROAD = 1, WARDROBE = 2, SHELF = 3, PLAY = 4;

    private final Platform device;
    private final Sound sound;
    public final Save save = new Save();
    private Gl gl;
    private Pen pen;
    private Pot pot;
    private int[] sheet, potSheet;
    private int w = 1, h = 1;
    private float insetTop, insetBottom;
    public Play play;
    public int screen = HOME;
    private float time;

    // Going from one screen to another behind the border.
    private float wipe = -1, wipeT;
    private int to, toLevel;
    private boolean swapped, early;

    public App(Platform device, Sound sound) {
        this.device = device;
        this.sound = sound;
        save.read(device.load());
        sound.on = save.sound;
        sound.music = save.music;
    }

    // ---- The device's calls ---------------------------------------------------------------------------------------------------------

    public void resized(int w, int h) {
        boolean same = this.w == w && this.h == h;
        this.w = Math.max(1, w);
        this.h = Math.max(1, h);
        if (gl != null && !same) sheets();
    }

    public void insets(float top, float bottom) {
        insetTop = top;
        insetBottom = bottom;
        if (play != null) {
            play.insetTop = top;
            play.insetBottom = bottom;
        }
    }

    private void sheets() {
        if (sheet != null) gl.deleteSheet(sheet);
        sheet = gl.sheet(w, h);
        pen.size(w, h);
        play.size(w, h);
        potsOld = true;
    }

    /** A new drawing surface: everything on the graphics chip is gone. */
    public void created(Gl gl) {
        this.gl = gl;
        pen = new Pen(gl);
        pot = new Pot(gl);
        sheet = null;
        potSheet = null;
        if (play == null) play = new Play(gl, pen, sound, device, save);
        else play.renew(gl, pen);
        play.insetTop = insetTop;
        play.insetBottom = insetBottom;
        sheets();
        demo = null;
        zones = null;
    }

    private static final int QUEUE = 256;
    private final float[] qx = new float[QUEUE], qy = new float[QUEUE];
    private final int[] qw = new int[QUEUE], qi = new int[QUEUE];
    private int qn;

    /** From the touch thread; taken up at the start of the next frame, a few thousandths of a second later. */
    public void touch(int what, int id, float x, float y) {
        synchronized (qx) {
            if (qn == QUEUE) return;
            qw[qn] = what;
            qi[qn] = id;
            qx[qn] = x;
            qy[qn++] = y;
        }
    }

    private volatile boolean backAsked;

    public void back() { backAsked = true; }

    /** Behind the border nothing else can be seen. */
    public boolean covered() { return wipe > 0.42f && wipe < 0.58f; }

    private void store() { device.save(save.write()); }

    // ---- Time ---------------------------------------------------------------------------------------------------------------------------

    public void frame(float dt) {
        dt = Math.min(dt, 0.05f);
        time += dt;
        synchronized (qx) {
            for (int i = 0; i < qn; i++) finger(qw[i], qi[i], qx[i], qy[i]);
            qn = 0;
        }
        // On the card before a dive it waits until the picture is clear.
        if (backAsked && wipe >= 0 && to == PLAY) wipeT = Math.max(wipeT, swapped ? 0.31f + rest() : 0);
        else if (backAsked) {
            backAsked = false;
            goBack();
        }
        if (wipe >= 0) {
            wipeT += dt;
            wipe = Coach.sweep(wipeT, rest());
            if (wipe >= 0.5f && !swapped) {
                swapped = true;
                enter(to);
            }
            if (wipe >= 1) {
                wipe = -1;
                if (screen == PLAY) play.cleared();
                if (early && !backAsked && screen == PLAY && !quit(downX, downY)) play.down(downX, downY);
                early = false;
            }
        }
        switch (screen) {
            case HOME: homeStep(dt); break;
            case ROAD: roadStep(dt); break;
            // Nobody dives behind the card.
            case PLAY: if (wipe < 0 || wipe > 0.55f) playStep(dt); break;
            default:
        }
        draw(dt);
    }

    private void go(int screen, int level) {
        if (wipe >= 0) return;
        to = screen;
        toLevel = level;
        wipe = wipeT = 0;
        swapped = false;
        finger = -1;
        sound.play(Sound.TURN, 0.6f, 1, 0);
    }

    /** A card stands in the middle of the way into a dive, long enough to be read; a touch sends it on. */
    private float rest() { return to == PLAY ? 1.5f : 0.03f; }

    /** Goes to a screen at once; for checks. */
    public void jump(int s, int level) {
        toLevel = level;
        enter(s);
    }

    private void enter(int s) {
        screen = s;
        t = 0;
        moved = 0;
        sound.air(false);
        sound.place(s == PLAY ? toLevel / Level.EACH : -1);
        if (s == PLAY) {
            told = false;
            play.begin(toLevel);
        }
        if (s == ROAD) scroll = target(toLevel >= 0 ? toLevel : Math.min(Level.COUNT - 1, save.next()));
        if (s == SHELF) {
            potsOld = true;
            painted = onward >= 0 ? 0 : 9;
            if (shown >= 0) shownT = 0;
        }
        if (s == HOME) demo = null;
        if (s == WARDROBE) for (int i = 0; i < Gear.KINDS; i++) slide[i] = Math.max(0, Math.min(slideMost(i), save.worn[i] * cell() - w * 0.4f));
    }

    private float t;
    private boolean told;

    private void playStep(float dt) {
        play.step(dt);
        if (play.over && !told) {
            // Kept at once, so that nothing is lost if the phone rings.
            told = true;
            int n = play.level.number;
            if (play.won) {
                save.done[n] = 1;
                save.lost[n] = 0;
            } else save.lost[n]++;
            Track b = save.best[play.level.place];
            if (play.top.points > b.points) b.copy(play.top);
            store();
        }
    }

    private void goBack() {
        if (wipe >= 0) return;
        if (screen == HOME) device.exit();
        else if (screen == PLAY) go(ROAD, play.level.number);
        else if (screen == SHELF && onward >= 0) {
            go(ROAD, onward);
            onward = -1;
        } else if (screen == SHELF && shown >= 0) shown = -1;
        else go(HOME, -1);
    }

    // ---- The finger ----------------------------------------------------------------------------------------------------------------------------

    private int finger = -1;
    private float downX, downY, lastX, lastY, moved, speed;

    private void finger(int what, int id, float x, float y) {
        if (wipe >= 0 && swapped && to == PLAY && wipe <= 0.55f && what == DOWN) {
            wipeT = Math.max(wipeT, 0.31f + rest());
        }
        if (wipe >= 0 && to == PLAY) {
            // A finger that stays down begins the dive when the picture is clear; a tap only sends the card on.
            if (what == DOWN && finger < 0) { finger = id; early = true; downX = lastX = x; downY = lastY = y; moved = 0; }
            else if (id == finger && what != MOVE) { finger = -1; early = false; }
            return;
        }
        if (wipe >= 0) {
            if (what != DOWN) finger = finger == id ? -1 : finger;
            return;
        }
        if (what == DOWN) {
            if (finger >= 0) return;
            finger = id;
            downX = lastX = x;
            downY = lastY = y;
            moved = speed = 0;
            if (screen == PLAY && play.state != Play.END) {
                if (quit(x, y)) return;
                play.down(x, y);
            }
            if (screen == WARDROBE) row = rowAt(y);
            return;
        }
        if (id != finger) return;
        if (what == MOVE) {
            moved = Math.max(moved, Math.abs(x - downX) + Math.abs(y - downY));
            if (screen == PLAY) play.move(x, y);
            if (screen == ROAD) {
                scroll = Math.max(scrollLeast(), Math.min(scrollMost(), scroll - (y - lastY)));
                speed = speed * 0.6f + (lastY - y) * 0.4f;
            }
            if (screen == WARDROBE && row >= 0) slide[row] = Math.max(0, Math.min(slideMost(row), slide[row] - (x - lastX)));
            lastX = x;
            lastY = y;
            return;
        }
        finger = -1;
        if (what == CANCEL) {
            if (screen == PLAY) play.cancel();
            return;
        }
        if (screen == PLAY && play.state != Play.END) {
            if (quit(downX, downY) && quit(x, y)) go(ROAD, play.level.number);
            else play.up();
            return;
        }
        if (moved < w * 0.045f) tap(downX, downY);
    }

    /** The way out of a dive: the player's own picture in the corner. */
    private boolean quit(float x, float y) { return x < w * 0.17f && y < insetTop + w * 0.20f; }

    private boolean near(float x, float y, float bx, float by, float r) { return (x - bx) * (x - bx) + (y - by) * (y - by) < r * r * 1.35f; }

    private float cornerX() { return w * 0.115f; }
    private float cornerY() { return h - insetBottom - w * 0.115f; }

    private void click() {
        sound.play(Sound.TAP, 0.9f, 1, 0);
        device.tick(0.3f);
    }

    private void tap(float x, float y) {
        switch (screen) {
            case HOME:
                if (near(x, y, w * 0.18f, homeY(), w * 0.10f)) { click(); shown = -1; go(SHELF, -1); }
                else if (near(x, y, w * 0.82f, homeY(), w * 0.10f)) { click(); go(WARDROBE, -1); }
                else if (near(x, y, w * 0.915f, insetTop + w * 0.085f, w * 0.075f)) hush();
                else if (save.next() == 0) { click(); go(PLAY, 0); }
                else { click(); go(ROAD, -1); }
                break;
            case ROAD: {
                if (y > h - foot()) {
                    if (x < w * 0.30f) { click(); go(HOME, -1); }
                    else if (x > w * 0.72f) { click(); shown = -1; go(SHELF, -1); }
                    else { click(); go(PLAY, nextStop()); }
                    return;
                }
                for (int i = 0; i < Level.COUNT; i++) if (near(x, y, stopX(i), stopY(i) - scroll, w * 0.105f)) {
                    if (save.open(i)) { click(); go(PLAY, i); } else { sound.play(Sound.TAP, 0.5f, 0.65f, 0); nudge = i; nudgeT = 0; }
                    return;
                }
                break;
            }
            case WARDROBE: {
                if (near(x, y, cornerX(), cornerY(), w * 0.085f)) { click(); go(HOME, -1); return; }
                int r = rowAt(y);
                if (r < 0) return;
                int i = (int) ((x + slide[r] - w * 0.03f) / cell());
                if (i < 0 || i >= Gear.COUNT[r]) return;
                if (!save.owns(r, i)) { sound.play(Sound.TAP, 0.5f, 0.65f, 0); return; }
                save.worn[r] = i;
                click();
                store();
                wearT = 0;
                break;
            }
            case SHELF:
                if (onward >= 0) { click(); go(ROAD, onward); onward = -1; return; }
                if (shown >= 0) { shown = -1; click(); return; }
                if (near(x, y, cornerX(), cornerY(), w * 0.085f)) { click(); go(HOME, -1); return; }
                for (int i = 0; i < Level.PLACES; i++) if (Math.abs(x - potX(i)) < w * 0.2f && y > potTop(i) && y < potTop(i) + potSize() * 1.05f && save.best[i].n > 1 && won(i)) {
                    shown = i;
                    shownT = 0;
                    click();
                    return;
                }
                break;
            default: {
                int b = play.button(x, y);
                if (b < 0) return;
                click();
                int n = play.level.number;
                if (b == Play.ROAD) go(ROAD, n);
                else if (b == Play.AGAIN) go(PLAY, n);
                else if (play.level.contest) { shown = play.level.place; onward = Math.min(Level.COUNT - 1, n + 1); go(SHELF, -1); }
                else if (n + 1 < Level.COUNT) go(PLAY, n + 1);
                else go(ROAD, n);
            }
        }
    }

    private boolean won(int place) { return save.done[place * Level.EACH + Level.EACH - 1] > 0; }

    /** All sound, then no music, then nothing. */
    private void hush() {
        if (save.music) save.music = false;
        else if (save.sound) save.sound = false;
        else save.sound = save.music = true;
        sound.on = save.sound;
        sound.music = save.music;
        click();
        store();
    }

    // ---- Drawing -----------------------------------------------------------------------------------------------------------------------------------

    private void draw(float dt) {
        t += dt;
        if (screen == SHELF && onward >= 0 && shown >= 0 && painted < 5 && shownT > 0.75f + painted * 0.42f) {
            // The best dive appears moment by moment.
            painted++;
            potsOld = true;
            sound.turn(painted);
            device.tick(0.2f);
        }
        if (potsOld && (screen == SHELF)) paintPots();
        gl.onto(sheet, w, h);
        Look k = screen == HOME ? Look.DAY : screen == PLAY ? play.scene.k : screen == ROAD ? Look.DAY : screen == SHELF ? Look.NIGHT : Look.DAY;
        gl.clear((k.ground >> 16 & 255) / 255f, (k.ground >> 8 & 255) / 255f, (k.ground & 255) / 255f);
        pen.plain();
        pen.alpha = 1;
        float sx = 0, sy = 0;
        switch (screen) {
            case HOME: home(); sx = demoScene.camX * demoScene.scale; break;
            case ROAD: road(); sy = scroll; break;
            case WARDROBE: wardrobe(dt); break;
            case SHELF: shelf(dt); break;
            default: play.draw(); sx = play.slideX; sy = play.slideY;
        }
        pen.plain();
        pen.alpha = 1;
        boolean over = wipe >= 0;
        if (over && screen != SHELF) {
            Play.border(pen, k, wipe, w, h);
            if (to == PLAY) play.announce(wipe, toLevel);
        }
        pen.flush();
        gl.onto(null, w, h);
        pot.window = -0.50f;
        pot.fill(sheet, w, h, sx, sy, Math.max(0.6f, w / 720f));
        if (screen == SHELF) {
            standPots(dt);
            if (over) {
                // The border passes in front of the pots too.
                gl.onto(sheet, w, h);
                gl.clear(0, 0, 0);
                Play.border(pen, k, wipe, w, h);
                pen.flush();
                gl.onto(null, w, h);
                float e = wipe * wipe * (3 - 2 * wipe), x0 = w - e * w * 2.5f;
                pot.part(sheet, w, h, Math.max(0, x0), Math.min(w, x0 + w * 1.5f), Math.max(0.6f, w / 720f));
            }
        }
    }

    // ---- The title: a real diver, over and over -----------------------------------------------------------------------------------------------------------

    private Dive demo;
    private Pilot demoPilot;
    private Scene demoScene;
    private final Figure demoFigure = new Figure();
    private int demoN;

    private float homeY() { return h - insetBottom - w * 0.235f; }

    private void label(String s, float x, float y, float tall) { Coach.edged(pen, s, x, y, tall, w * 0.4f, Look.WHITE); }

    private void homeStep(float dt) {
        if (demoScene == null || demo == null) {
            Spot s = new Spot();
            s.high = 3.1f;
            demoScene = new Scene(gl, pen);
            demoScene.size(w, h);
            demoScene.set(0, s);
            demoScene.quiet = true;
            demo = new Dive(s);
            nextDemo();
        }
        demoScene.size(w, h);
        demoScene.time += dt;
        demoFigure.time += dt;
        float go = dt * (demo.state == Dive.AIR ? 0.6f : 1);
        demoScene.water.step(go);
        int was = demo.state;
        demoPilot.step(go);
        demo.step(go);
        demoFigure.face = demo.state == Dive.AIR && demo.hold ? Figure.EFFORT : demo.state == Dive.UP ? Figure.GLAD : Figure.CALM;
        if (was == Dive.AIR && demo.state == Dive.UNDER) demoScene.water.splash(demo.entryX, demo.entry, demo.entryV);
        if (was == Dive.UNDER && demo.state == Dive.UP) demoScene.water.stir(demo.x);
        demoFade = Math.max(0, demoFade - dt * 2.5f);
        if (demo.state == Dive.UP && demo.t > 2.2f) {
            demoFade += dt * 5;
            if (demoFade >= 1) nextDemo();
        }
    }

    private float demoFade;

    private void nextDemo() {
        float c = demo.clock;
        demo.begin(Spot.FRONT);
        demo.clock = c;
        demoPilot = new Pilot(demo);
        demoPilot.want = 1 + demoN++ % 3;
        demoPilot.power = 0.62f;
        demoPilot.wait = 0.8f;
        Play.dress(demoFigure, save);
    }

    private void home() {
        Scene s = demoScene;
        Look k = s.k;
        float span = 11.2f;
        s.scale = h / span;
        float wide = w / s.scale;
        s.camX = wide / 2 - Math.min(1.25f, wide * 0.27f);
        s.camY = -2.75f + span / 2;
        s.metres(0);
        s.back();
        s.tower(demo);
        // He goes down and comes up again on the rock between two breaths.
        pen.alpha = demo.state == Dive.UP ? 1 - Math.min(1, demoFade) : 1;
        s.diver(demoFigure, demo, false);
        pen.alpha = 1;
        s.water.draw(pen, k, s.left(), s.right(), s.bottom(), 0);
        if (demo.state >= Dive.UNDER || demo.y < 1.3f && demo.state == Dive.AIR) {
            s.under(demo.x);
            pen.alpha = demo.state == Dive.UP ? 1 - Math.min(1, demoFade) : 1;
            s.diver(demoFigure, demo, true);
            pen.alpha = 1;
            s.everywhere();
        }
        s.water.drawSplash(pen, k);
        pen.plain();
        title(pen, k, w, insetTop, time, Math.min(1, h * 0.50f / w));
        float r = w * 0.135f, beat = 1 + 0.035f * (float) Math.sin(time * 3.2f);
        Play.icon(pen, Play.NEXT, w * 0.5f, homeY(), r * beat, true);
        Play.icon(pen, Play.POTS, w * 0.18f, homeY(), w * 0.088f, false);
        Play.icon(pen, Play.HAT, w * 0.82f, homeY(), w * 0.088f, false);
        label("PLAY", w * 0.5f, homeY() + r + w * 0.062f, w * 0.050f);
        label("VASES", w * 0.18f, homeY() + w * 0.150f, w * 0.036f);
        label("CLOTHES", w * 0.82f, homeY() + w * 0.150f, w * 0.036f);
        float hx = w * 0.915f, hy = insetTop + w * 0.085f;
        Play.icon(pen, Play.SOUND, hx, hy, w * 0.048f, false);
        if (!save.music) pen.line(hx - w * 0.034f, hy + w * 0.034f, hx + w * 0.034f, hy - w * 0.034f, w * 0.010f, Look.WHITE);
        if (!save.sound) pen.line(hx - w * 0.034f, hy - w * 0.034f, hx + w * 0.034f, hy + w * 0.034f, w * 0.010f, Look.WHITE);
    }

    /** The name on its frieze; the I of DIVE is a diver. */
    static void title(Pen pen, Look k, int w, float top, float time, float size) {
        float tall = w * 0.255f * size, y = top + w * (size < 0.95f ? 0.36f : 0.47f) * size, x = w * 0.5f, gap = 0.10f;
        float all = (Letters.width("D") + Letters.width("V") + Letters.width("E") + 0.26f + gap * 3) * tall, at = x - all / 2;
        letter(pen, 'D', at, y, tall);
        at += (Letters.width("D") + gap) * tall;
        Body b = new Body();
        b.set(Body.HANDS);
        pen.push();
        pen.move(at + 0.13f * tall, y - tall * 0.52f);
        float s = tall * 0.50f;
        pen.scale(s, -s);
        pen.turn((float) Math.PI);
        pen.move(-b.cx, -b.cy);
        Figure f = new Figure();
        f.time = 1.2f;
        f.draw(pen, k, false, b, (float) Math.PI);
        pen.pop();
        at += (0.26f + gap) * tall;
        letter(pen, 'V', at, y, tall);
        at += (Letters.width("V") + gap) * tall;
        letter(pen, 'E', at, y, tall);
        Letters.draw(pen, "IN STYLE", x, y + tall * 0.56f, tall * 0.335f, 0.155f, Look.BLACK);
        float q = Letters.width("IN STYLE") * tall * 0.335f / 2 + w * 0.035f, ly = y + tall * 0.39f;
        for (int i = -1; i < 2; i += 2) {
            pen.push();
            pen.move(x + i * q, ly);
            pen.scale(i, 1);
            for (int j = 0; j < 4; j++) {
                pen.leaf(j * w * 0.026f, 0, -0.6f, w * 0.052f, w * 0.019f, k.red);
                pen.leaf(j * w * 0.026f, 0, 0.6f, w * 0.052f, w * 0.019f, k.red);
            }
            pen.pop();
        }
    }

    private static void letter(Pen pen, char c, float x, float y, float tall) { Letters.glyph(pen, c, x, y, tall, 0.165f, Look.BLACK); }

    // ---- The road ------------------------------------------------------------------------------------------------------------------------------------------

    private float scroll, nudgeT;
    private int nudge = -1;
    private Scene[] zones;

    private float zone() { return Math.max(w * 1.30f, h * 0.60f); }
    private float roadTop() { return insetTop + w * 0.05f; }
    /** The strip at the foot of the map, with the way back and the next dive. */
    private float foot() { return insetBottom + w * 0.37f; }
    private float goY() { return h - insetBottom - w * 0.205f; }
    private int nextStop() { return Math.min(Level.COUNT - 1, save.next()); }
    private static final float[] SX = {0.40f, 0.62f, 0.755f, 0.815f, 0.70f}, SY = {0.170f, 0.235f, 0.385f, 0.560f, 0.755f};

    private float stopX(int i) { return w * SX[i % Level.EACH]; }
    private float stopY(int i) { return roadTop() + (i / Level.EACH + SY[i % Level.EACH]) * zone(); }
    private float scrollLeast() { return 0; }
    private float scrollMost() { return Math.max(0, roadTop() + Level.PLACES * zone() + foot() - h); }
    private float target(int i) { return Math.max(scrollLeast(), Math.min(scrollMost(), stopY(i) - (h - foot()) * 0.52f)); }

    private void roadStep(float dt) {
        nudgeT += dt;
        if (finger < 0) {
            scroll = Math.max(scrollLeast(), Math.min(scrollMost(), scroll + speed * dt * 60));
            speed *= (float) Math.exp(-dt * 3.4f);
        }
    }

    private void road() {
        if (zones == null) {
            zones = new Scene[Level.PLACES];
            for (int i = 0; i < zones.length; i++) {
                Spot s = Level.of(i * Level.EACH + (i == 3 ? 1 : 0)).spot;
                s.swing = i == 3 ? 0.08f : 0;
                s.high = 5.2f;
                zones[i] = new Scene(gl, pen);
                zones[i].set(i, s);
            }
        }
        float z = zone(), band = w * 0.115f;
        for (int q = 0; q < Level.PLACES; q++) {
            float top = roadTop() + q * z - scroll, bottom = top + z;
            if (bottom < 0 || top > h) continue;
            Scene s = zones[q];
            Look k = s.k;
            pen.flush();
            gl.band(Math.max(0, Math.round(top)), Math.min(h, Math.max(0, Math.round(bottom))));
            pen.plain();
            pen.box(-2, top - 2, w + 2, bottom + 2, k.ground);
            // The place itself, with its water at the foot of the zone.
            s.size(w, h);
            s.scale = z / 9.6f;
            s.camX = w * 0.5f / s.scale - w * 0.25f / s.scale;
            s.camY = (bottom - h * 0.5f) / s.scale - 1.15f;
            s.time = time + q * 3;
            s.water.step(1 / 60f);
            s.metres(0);
            s.back();
            Dive d = still(s.spot);
            d.clock = time;
            s.tower(d);
            s.water.draw(pen, k, s.left(), s.right(), -1.3f, 0);
            pen.plain();
            // The frieze between two places: what this one is called, and the vase that is won here.
            pen.box(-2, top - 2, w + 2, top + band, Look.BLACK);
            int c = k.ground == Look.BLACK ? k.skin : k.ground, there = 0;
            pen.box(-2, top + band * 0.90f, w + 2, top + band * 0.94f, c);
            pen.box(-2, top + band * 0.05f, w + 2, top + band * 0.08f, c);
            for (int i = 0; i < Level.EACH; i++) there += save.done[q * Level.EACH + i];
            boolean been = save.open(q * Level.EACH) || there > 0;
            String name = Level.NAMES[q];
            Letters.draw(pen, name, w * 0.05f + Letters.width(name) * band * 0.20f, top + band * 0.69f, band * 0.40f, 0.15f, been ? Look.WHITE : 0xFF9A7A60);
            String sofar = there + "/" + Level.EACH;
            Letters.draw(pen, sofar, w * 0.80f, top + band * 0.66f, band * 0.34f, 0.15f, there == Level.EACH ? 0xFFFFD98A : 0xFFB08A70);
            smallVase(w * 0.92f, top + band * 0.49f, band * 0.80f, won(q) ? c : 0xFF7E4528, won(q));
            // The path a dive takes, from one round picture to the next.
            for (int i = q * Level.EACH; i < (q + 1) * Level.EACH; i++) {
                if (i % Level.EACH == Level.EACH - 1) continue;
                float ax = stopX(i), ay = stopY(i) - scroll, bx = stopX(i + 1), by = stopY(i + 1) - scroll;
                boolean on = save.done[i] > 0;
                for (int j = 1; j < 8; j++) {
                    float u = j / 8f, x = ax + (bx - ax) * u, y = ay + (by - ay) * (u * 0.8f + u * u * 0.2f);
                    pen.dot(x, y, w * 0.0085f, Look.BLACK);
                    pen.dot(x, y, w * 0.0058f, on ? Look.WHITE : 0xFF8A6A50);
                }
            }
            for (int i = q * Level.EACH; i < (q + 1) * Level.EACH; i++) stop(i, k);
            if (nextStop() / Level.EACH == q) me(nextStop(), k);
            pen.flush();
            gl.band(0, -1);
        }
        pen.plain();
        float y0 = h - foot();
        pen.box(-2, y0, w + 2, h + 2, Look.BLACK);
        pen.box(-2, y0, w + 2, y0 + w * 0.006f, Look.CLAY);
        Deco.meander(pen, 0, w, y0 + w * 0.014f, w * 0.026f, 0, Look.CLAY);
        Play.icon(pen, Play.HOME, w * 0.15f, goY(), w * 0.070f, false);
        Play.icon(pen, Play.POTS, w * 0.85f, goY(), w * 0.070f, false);
        Play.icon(pen, Play.NEXT, w * 0.5f, goY(), w * 0.105f * (1 + 0.03f * (float) Math.sin(time * 4)), true);
        label("LEVEL " + (nextStop() + 1), w * 0.5f, goY() + w * 0.170f, w * 0.050f);
        label("BACK", w * 0.15f, goY() + w * 0.170f, w * 0.036f);
        label("VASES", w * 0.85f, goY() + w * 0.170f, w * 0.036f);
    }

    /** A small jar: bare clay until its place is won, then painted. */
    private void smallVase(float x, float y, float tall, int col, boolean done) {
        pen.push();
        pen.move(x, y);
        pen.scale(tall * 0.80f, tall * 0.80f);
        pen.shape(0, 0, new float[]{-0.10f, 0.55f, -0.16f, 0.46f, -0.34f, 0.10f, -0.32f, -0.16f, -0.13f, -0.32f, -0.13f, -0.46f, -0.22f, -0.55f, 0.22f, -0.55f, 0.13f, -0.46f, 0.13f, -0.32f, 0.32f, -0.16f, 0.34f, 0.10f, 0.16f, 0.46f, 0.10f, 0.55f}, true, col);
        for (int q = -1; q < 2; q += 2) pen.stroke(new float[]{q * 0.12f, -0.46f, q * 0.38f, -0.42f, q * 0.32f, -0.12f}, 0.07f, 0.07f, 0.07f, col);
        if (done) {
            pen.box(-0.32f, -0.14f, 0.32f, -0.07f, Look.BLACK);
            pen.box(-0.33f, 0.16f, 0.33f, 0.22f, Look.BLACK);
            pen.line(-0.16f, -0.03f, 0.14f, 0.11f, 0.07f, Look.BLACK);
            pen.dot(0.19f, 0.13f, 0.05f, Look.BLACK);
        }
        pen.pop();
    }

    private final Figure walker = new Figure();
    private final Body walk = new Body();

    /** You, waiting at the next dive. */
    private void me(int i, Look k) {
        float r = w * (i % Level.EACH == Level.EACH - 1 ? 0.105f : 0.082f), s = w * 0.125f, x = stopX(i) - r * 1.16f - s * 0.38f, y = stopY(i) - scroll + r * 0.9f;
        // Clear of the name of the place.
        if (i % Level.EACH == 0) y += r * 0.85f;
        // Below the path where the round pictures stand close together.
        if (i % Level.EACH > 0 && i % Level.EACH < 4) { x = stopX(i) - r * 1.50f; y += r * 1.05f; }
        Play.dress(walker, save);
        walker.time = time;
        walk.go(time % 7 > 5.2f ? Body.WAVE : Body.STAND, 5, 1 / 60f);
        pen.box(x - s * 0.36f, y, x + s * 0.36f, y + w * 0.008f, k.ground == Look.BLACK ? k.skin : Look.BLACK);
        pen.push();
        pen.move(x, y);
        pen.scale(s, -s);
        pen.move(0, -walk.floor());
        walker.draw(pen, k, false, walk, 0);
        pen.pop();
    }

    private Dive stillDive;

    private Dive still(Spot s) {
        if (stillDive == null) stillDive = new Dive(s);
        return stillDive;
    }

    private final Figure rival = new Figure();

    private void stop(int i, Look k) {
        float x = stopX(i), y = stopY(i) - scroll, r = w * (i % Level.EACH == Level.EACH - 1 ? 0.105f : 0.082f);
        if (y < -r * 2 || y > h + r * 2) return;
        boolean done = save.done[i] > 0, open = save.open(i), now = i == save.next();
        if (nudge == i && nudgeT < 0.4f) x += (float) Math.sin(nudgeT * 45) * w * 0.012f * (1 - nudgeT / 0.4f);
        if (now) r *= 1 + 0.05f * (float) Math.sin(time * 4);
        int face = done ? Look.BLACK : open ? Look.CLAY : 0xFF5C4032, ink = done ? Look.CLAY : open ? Look.BLACK : 0xFF9A7A60;
        pen.dot(x, y, r * 1.16f, Look.BLACK);
        pen.dot(x, y, r * 1.09f, now ? Look.WHITE : done ? Look.CLAY : 0xFF9A7A60);
        pen.dot(x, y, r, face);
        Level l = level(i);
        if (l.contest) {
            rival.who = l.who;
            rival.hat = l.hat;
            rival.bandColour = l.band;
            rival.time = time + i;
            rival.face = done ? Figure.SAD : Figure.CALM;
            pen.push();
            pen.move(x + r * 0.04f, y + r * 0.22f);
            pen.scale(r * 4.4f, -r * 4.4f);
            rival.bust(pen, done || !open ? Look.NIGHT : Look.DAY, (float) Math.PI);
            pen.pop();
            if (!open) pen.dot(x, y, r, 0x99302018);
        } else {
            float tall = r * 0.92f;
            Letters.draw(pen, "" + (i + 1), x, y + tall * 0.5f, tall, 0.15f, ink);
        }
        if (done) {
            // Won: a branch on either side.
            for (int q = -1; q < 2; q += 2) for (int j = 0; j < 5; j++) {
                double a = Math.PI / 2 - q * (0.25 + j * 0.30);
                float px = x + (float) Math.cos(a) * r * 1.13f, py = y + (float) Math.sin(a) * r * 1.13f;
                pen.leaf(px, py, (float) a - q * 1.05f, r * 0.42f, r * 0.17f, Look.OCHRE);
                pen.leaf(px, py, (float) a - q * 2.0f, r * 0.38f, r * 0.15f, Look.OCHRE);
            }
        } else {
            // What can be won here, on a shard beside it.
            float s = w * 0.050f, side = x > w * 0.72f && !l.contest ? 1 : 1, px = Math.min(w - s * 1.25f, x + side * (r * 1.12f + s * 1.02f)), py = y - r * 0.55f - s * 0.35f;
            pen.dot(px, py, s * 1.10f, Look.BLACK);
            pen.dot(px, py, s, open ? Look.CREAM : 0xFF8A705C);
            Play.item(pen, px, py, s * 0.72f, Gear.PRIZE[i][0], Gear.PRIZE[i][1], Look.PALE, time);
            if (!open) pen.dot(px, py, s, 0x77302018);
        }
    }

    private final Level[] levels = new Level[Level.COUNT];

    private Level level(int i) {
        if (levels[i] == null) levels[i] = Level.of(i);
        return levels[i];
    }

    // ---- The wardrobe ----------------------------------------------------------------------------------------------------------------------------------------

    private final float[] slide = new float[Gear.KINDS];
    private int row = -1;
    private float wearT = 9;
    private final Body model = new Body();
    private final Figure worn = new Figure();

    private float cell() { return w * 0.205f; }
    private float slideMost(int r) { return Math.max(0, Gear.COUNT[r] * cell() + w * 0.06f - w); }
    private float rowsTop() { return h - insetBottom - w * 0.24f - Gear.KINDS * rowTall(); }
    private float rowTall() { return Math.min(w * 0.225f, h * 0.112f); }

    private int rowAt(float y) {
        float q = (y - rowsTop()) / rowTall();
        return q < 0 || q >= Gear.KINDS ? -1 : (int) q;
    }

    private void wardrobe(float dt) {
        Look k = Look.DAY;
        wearT += dt;
        float band = insetTop + w * 0.10f, top = rowsTop(), floor = top - w * 0.085f;
        pen.box(-2, -2, w + 2, band, Look.BLACK);
        Deco.palms(pen, 0, w, band - w * 0.088f, w * 0.078f, 0, Look.CLAY, Look.RED);
        // The model stands between two columns' worth of ornament, and tries things on.
        float tall = floor - band - w * 0.05f, s = Math.min(tall / 2.45f, w * 0.52f), x = w * 0.5f;
        Play.dress(worn, save);
        worn.time = time;
        float[] pose = wearT < 1.3f ? Body.CHEER : time % 11 > 8.5f ? Body.LOOK_ : Body.STAND;
        worn.face = wearT < 1.3f ? Figure.GLAD : Figure.CALM;
        model.go(pose, 6, dt);
        for (int i = -1; i < 2; i += 2) {
            Deco.palm(pen, x + i * w * 0.36f, floor, w * 0.17f, Look.BLACK, Look.RED);
            Deco.rosette(pen, x + i * w * 0.36f, floor - tall * 0.52f, w * 0.045f, Look.BLACK, Look.CLAY);
            Deco.rosette(pen, x + i * w * 0.27f, floor - tall * 0.80f, w * 0.030f, Look.RED, Look.CLAY);
        }
        for (int i = 0; i < 6; i++) Play.mote(up(pen), k, save.worn[Gear.TRAIL], x + w * (-0.36f + i * 0.072f) - w * 0.10f, -(floor - tall * (0.72f + 0.20f * (float) Math.sin(i * 0.62f + 0.2f))), i, w * 0.40f, time);
        pen.plain();
        pen.push();
        pen.move(x, floor);
        pen.scale(s, -s);
        pen.move(0, -model.floor());
        worn.draw(pen, k, false, model, 0.45f * (float) Math.sin(time * 0.5f));
        pen.pop();
        Deco.meander(pen, 0, w, floor, w * 0.05f, 0, Look.BLACK);
        pen.box(-2, floor + w * 0.066f, w + 2, h + 2, Look.BLACK);
        for (int r = 0; r < Gear.KINDS; r++) {
            float y0 = top + r * rowTall(), cy = y0 + rowTall() * 0.5f, rad = Math.min(rowTall(), cell()) * 0.42f;
            for (int i = 0; i < Gear.COUNT[r]; i++) {
                float cx = w * 0.03f + (i + 0.5f) * cell() - slide[r];
                if (cx < -cell() || cx > w + cell()) continue;
                boolean on = save.worn[r] == i, have = save.owns(r, i);
                if (on) pen.dot(cx, cy, rad * 1.12f, Look.WHITE);
                pen.dot(cx, cy, rad, have ? Look.CLAY : 0xFF2C1F18);
                Play.item(pen, cx, cy, rad * 0.70f, r, i, Look.DAY, time);
                if (!have) {
                    pen.dot(cx, cy, rad, 0xB81A110D);
                    // Where it is won.
                    int n = Gear.level(r, i) + 1;
                    pen.ring(cx, cy, rad * 0.94f, rad * 0.05f, 0xFF6A4A36);
                    Letters.draw(pen, "" + n, cx + rad * 0.62f, cy + rad * 0.98f, rad * 0.46f, 0.30f, 0xFF120D0B);
                    Letters.draw(pen, "" + n, cx + rad * 0.62f, cy + rad * 0.98f, rad * 0.46f, 0.15f, 0xFFD9A070);
                }
            }
            pen.line(0, y0 + rowTall(), w, y0 + rowTall(), w * 0.004f, 0xFF6A3A20);
        }
        Play.icon(pen, Play.HOME, cornerX(), cornerY(), w * 0.070f, false);
        Coach.text(pen, "TAP TO WEAR", w * 0.60f, cornerY() - w * 0.005f, w * 0.040f, w * 0.7f, Look.WHITE);
        Coach.text(pen, "NUMBERS SHOW THE LEVEL THAT WINS IT", w * 0.60f, cornerY() + w * 0.050f, w * 0.032f, w * 0.72f, 0xFFD9A070);
    }

    private static Pen up(Pen p) {
        p.plain();
        p.scale(1, -1);
        return p;
    }

    // ---- The shelf of trophies ----------------------------------------------------------------------------------------------------------------------------------

    private boolean potsOld = true;
    private int shown = -1;
    /** After a contest the new vase is shown, and then the road goes on to here. */
    private int onward = -1;
    private float shownT;
    private static final int ART = 2048, CW = 1024, CH = 512;

    /** Outlines from the lip down: radius and height. */
    private static final float[][] SIDE = {
        {0.23f, 0, 0.25f, 0.02f, 0.25f, 0.05f, 0.17f, 0.08f, 0.145f, 0.16f, 0.16f, 0.25f, 0.25f, 0.31f, 0.36f, 0.39f, 0.415f, 0.50f, 0.405f, 0.62f, 0.33f, 0.76f, 0.22f, 0.87f, 0.13f, 0.93f, 0.12f, 0.95f, 0.21f, 0.965f, 0.22f, 1.0f},
        {0.41f, 0, 0.44f, 0.02f, 0.44f, 0.06f, 0.375f, 0.09f, 0.355f, 0.20f, 0.36f, 0.32f, 0.385f, 0.45f, 0.40f, 0.56f, 0.375f, 0.68f, 0.28f, 0.80f, 0.15f, 0.87f, 0.10f, 0.91f, 0.11f, 0.94f, 0.23f, 0.965f, 0.24f, 1.0f},
        {0.17f, 0, 0.19f, 0.02f, 0.17f, 0.06f, 0.10f, 0.11f, 0.075f, 0.18f, 0.08f, 0.24f, 0.22f, 0.28f, 0.29f, 0.32f, 0.30f, 0.38f, 0.29f, 0.55f, 0.265f, 0.70f, 0.20f, 0.83f, 0.10f, 0.90f, 0.09f, 0.94f, 0.19f, 0.965f, 0.20f, 1.0f},
    };
    private static final int[] SHAPE = {0, 1, 2, 0, 1, 1, 0, 0};

    /** How many moments of the dive on the new vase are there already. */
    private int painted = 9;

    private void paintPots() {
        potsOld = false;
        if (potSheet == null) potSheet = gl.sheet(ART, ART);
        pen.flush();
        gl.onto(potSheet, ART, ART);
        gl.clear(0.08f, 0.06f, 0.055f);
        pen.size(ART, ART);
        for (int i = 0; i < Level.PLACES; i++) {
            pen.plain();
            pen.move(i % 2 * CW, i / 2 * CH);
            jarArt(i, won(i) && save.best[i].n > 1);
        }
        pen.flush();
        pen.size(w, h);
    }

    /** The painting that goes round a trophy: bands above and below, and the best dive made at that place between them. */
    private void jarArt(int i, boolean have) {
        Look k = Look.PLACE[i];
        int ground = k.ground, ink = ground == Look.BLACK ? k.skin : Look.BLACK;
        float y0 = SHAPE[i] == 1 ? 0.13f : SHAPE[i] == 2 ? 0.345f : 0.345f, y1 = SHAPE[i] == 2 ? 0.80f : 0.76f;
        pen.box(0, 0, CW, CH, have ? Look.BLACK : 0xFF9A5A38);
        if (!have) {
            // Not yet painted: bare clay with the first guiding lines.
            pen.line(0, CH * y0, CW, CH * y0, 3, 0xFF7E4528);
            pen.line(0, CH * y1, CW, CH * y1, 3, 0xFF7E4528);
            return;
        }
        pen.box(0, CH * y0, CW, CH * y1, ground);
        float b = CH * 0.045f;
        if (SHAPE[i] == 1) Deco.palms(pen, 0, CW, CH * 0.012f, CH * 0.05f, 0, ground == Look.BLACK ? k.skin : ground, k.red);
        else Deco.palms(pen, 0, CW, CH * (SHAPE[i] == 2 ? 0.275f : 0.10f), CH * (SHAPE[i] == 2 ? 0.05f : 0.13f), 0, ground == Look.BLACK ? k.skin : ground, k.red);
        Deco.meander(pen, 0, CW, CH * y0 - b * 1.15f, b * 0.85f, 0, ground == Look.BLACK ? k.skin : ground);
        Deco.rays(pen, 0, CW, CH * 0.90f, CH * 0.075f, 0, ground == Look.BLACK ? k.skin : ground);
        Deco.meander(pen, 0, CW, CH * y1 + b * 0.25f, b * 0.85f, 0, ground == Look.BLACK ? k.skin : ground);
        Track t = save.best[i];
        float seaY = CH * y1 - CH * 0.035f, topY = CH * y0 + CH * 0.02f;
        float x0 = 9, x1 = -9, high = 0;
        for (int j = 0; j < t.n; j++) {
            x0 = Math.min(x0, t.at[j][0]);
            x1 = Math.max(x1, t.at[j][0]);
            high = Math.max(high, t.at[j][1]);
        }
        // Drawn wider than it was, so that each moment can be seen.
        int m = Math.min(5, t.n);
        float s = (seaY - topY) / 2.55f, left = CW * 0.25f, wide = CW * 0.50f;
        pen.box(0, seaY, CW, CH * y1, k.water);
        for (float x = -20; x < CW; x += 34) {
            pen.push();
            pen.move(x, seaY + 3);
            pen.scale(1, -1);
            Deco.curl(pen, 0, 0, 34, 24, 7, k.water);
            pen.pop();
        }
        // The rock he stood on.
        pen.shape(left - 60, seaY - 60, new float[]{left - 150, seaY + 4, left - 160, topY + s * 1.55f, left + 16, topY + s * 1.55f, left + 4, topY + s * 1.75f, left - 16, topY + s * 2.1f, left - 4, seaY + 4}, false, k.wall);
        Figure f = new Figure();
        Play.dress(f, save);
        f.time = 1;
        Body body = new Body();
        for (int j = 0; j < (i == shown ? Math.min(m, painted) : m); j++) {
            float[] o = t.at[m < 2 ? 0 : j * (t.n - 1) / (m - 1)];
            float u = j / (float) Math.max(1, m - 1), fall = Math.min(1, Math.max(0, o[1] / Math.max(1, high)));
            float px = left + wide * u, py = topY + s * 0.80f + (seaY - topY - s * 1.50f) * (1 - fall);
            float[] pose = new float[Body.N];
            System.arraycopy(o, 4, pose, 0, Body.N);
            body.set(pose);
            f.face = Figure.CALM;
            pen.push();
            pen.move(px, py);
            pen.scale(s * 0.86f, -s * 0.86f);
            pen.turn(-o[2]);
            pen.move(-body.cx * (float) Math.cos(o[3]), -body.cy);
            f.draw(pen, k, false, body, o[3]);
            pen.pop();
        }
    }

    private float potSize() { return Math.min((h - insetTop - insetBottom - w * 0.52f) / 4 * 0.80f, w * 0.52f); }
    private float potX(int i) { return w * (i % 2 == 0 ? 0.29f : 0.71f); }
    private float shelfY(int r) { return insetTop + w * 0.17f + (r + 1) * potSize() / 0.80f - potSize() * 0.13f; }
    private float potTop(int i) { return shelfY(i / 2) - potSize(); }

    private void shelf(float dt) {
        Look k = Look.NIGHT;
        float s = potSize();
        for (int r = 0; r < 4; r++) {
            float y = shelfY(r);
            pen.box(-2, y, w + 2, y + s * 0.070f, 0xFF9A5A34);
            pen.box(-2, y + s * 0.070f, w + 2, y + s * 0.095f, 0xFF4A2A1A);
            for (int i = 0; i < 2; i++) {
                int n = r * 2 + i;
                float tall = Math.min(w * 0.036f, s * 0.11f);
                Coach.text(pen, won(n) ? Level.NAMES[n] + "  " + save.best[n].points : "WIN LEVEL " + (n * Level.EACH + Level.EACH), potX(n), y + s * 0.105f + tall * 1.2f, tall, w * 0.38f, won(n) ? 0xFFFFD98A : 0xFFA98468);
            }
        }
        Coach.text(pen, "ONE VASE FOR EACH PLACE YOU WIN", w * 0.5f, insetTop + w * 0.095f, w * 0.046f, w * 0.88f, Look.WHITE);
        Coach.text(pen, "WITH YOUR BEST DIVE THERE PAINTED ON IT", w * 0.5f, insetTop + w * 0.150f, w * 0.032f, w * 0.84f, 0xFFD9A070);
        shownT += dt;
        if (shown >= 0) {
            float e = Math.min(1, shownT / 0.35f), y0 = insetTop + w * 0.03f;
            pen.box(-2, -2, w + 2, h + 2, (int) (0xF4 * e) << 24 | 0x14100F);
            pen.alpha = e;
            String name = Level.NAMES[shown];
            Coach.text(pen, onward >= 0 ? "YOU WON " + name : name, w * 0.5f, y0 + w * 0.11f, w * 0.075f, w * 0.88f, Look.WHITE);
            Coach.text(pen, onward >= 0 ? "YOUR BEST DIVE GOES ON THE VASE" : "YOUR BEST DIVE HERE", w * 0.5f, y0 + w * 0.185f, w * 0.044f, w * 0.88f, 0xFFFFD98A);
            pen.alpha = 1;
            float part = Math.min(1, painted / 5f), r = w * 0.075f, y = shownFoot() + w * 0.15f;
            Deco.wreath(pen, w * 0.5f, y, r * 1.5f * e, Look.OCHRE, k.red, 1);
            Letters.draw(pen, "" + Math.round(save.best[shown].points * part), w * 0.5f, y + r * 0.5f, r, 0.15f, 0xFFFFD98A);
            if (onward >= 0) {
                if (painted >= 5) Coach.text(pen, all() == Level.PLACES ? "ALL 8 VASES WON" : all() + " OF 8 VASES WON", w * 0.5f, y + w * 0.185f, w * 0.040f, w * 0.8f, 0xFFD9A070);
                Play.icon(pen, Play.NEXT, w * 0.84f, cornerY() - w * 0.05f, w * 0.095f * (1 + 0.03f * (float) Math.sin(time * 4)), true);
                label("NEXT", w * 0.84f, cornerY() + w * 0.105f, w * 0.040f);
            } else {
                Play.icon(pen, Play.HOME, cornerX(), cornerY(), w * 0.070f, false);
            }
        } else Play.icon(pen, Play.HOME, cornerX(), cornerY(), w * 0.070f, false);
    }

    private int all() {
        int n = 0;
        for (int i = 0; i < Level.PLACES; i++) if (won(i)) n++;
        return n;
    }

    private float shownTop() { return insetTop + w * 0.27f; }
    private float shownSize() { return Math.min(w * 1.02f, h - insetBottom - w * 0.42f - shownTop()); }
    private float shownFoot() { return shownTop() + shownSize(); }

    private final float[] rx = new float[12], ry = new float[12], rr = new float[12];

    private void standPots(float dt) {
        pot.shine = 0.95f;
        for (int i = 0; i < Level.PLACES; i++) if (shown != i && (shown < 0)) one(i, potX(i), potTop(i), potSize(), 0.05f * (float) Math.sin(time * 0.6f + i * 1.3f));
        pot.fire(potSheet, ART, ART, w, h, 1);
        if (shown >= 0) {
            float e = Math.min(1, shownT / 0.45f);
            e = 1 - (1 - e) * (1 - e);
            float s0 = potSize(), s1 = shownSize(), s = s0 + (s1 - s0) * e, x = potX(shown) + (w * 0.5f - potX(shown)) * e, y = potTop(shown) + (shownTop() - potTop(shown)) * e;
            one(shown, x, y, s, 0.09f * (float) Math.sin(time * 0.7f));
            pot.fire(potSheet, ART, ART, w, h, 1.4f);
        }
        pot.shine = 0.8f;
    }

    private void one(int i, float x, float top, float s, float spin) {
        float u0 = i % 2 * 0.5f, v0 = i / 2 * 0.25f;
        float hu = u0 + 0.004f, hv = v0 + 0.004f * 0.5f;
        float[] side = SIDE[SHAPE[i]];
        // Handles behind the body.
        for (int q = -1; q < 2; q += 2) {
            int m = 10;
            for (int j = 0; j < m; j++) {
                float t = j / (float) (m - 1), a, b;
                if (SHAPE[i] == 0) { a = 0.16f + 0.30f * (float) Math.sin(t * 2.6f) * (1 - 0.15f * t) + 0.03f; b = 0.075f + t * 0.33f - 0.06f * (float) Math.sin(t * 3.14f); }
                else if (SHAPE[i] == 1) { a = 0.36f + 0.17f * (float) Math.sin(t * 3.14f); b = 0.42f + t * 0.22f; }
                else { a = 0.09f + 0.17f * (float) Math.sin(t * 2.7f); b = 0.10f + t * 0.20f; if (q > 0) { a = 0.05f; } }
                rx[j] = x + q * a * s;
                ry[j] = top + b * s;
                rr[j] = s * 0.024f;
            }
            pot.rod(rx, ry, rr, m, hu, hv, 1);
        }
        pot.stand(side, x, top, s, u0, v0, u0 + 0.5f, v0 + 0.25f, 0.80f, spin, 1);
    }
}
