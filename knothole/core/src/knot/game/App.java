package knot.game;

import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.ThreadFactory;
import knot.audio.Sfx;
import knot.audio.Sound;
import knot.gfx.*;
import knot.sim.Courses;
import knot.sim.Hole;

/** The whole game: which screen is showing, matches from first hole to prize, and everything that can be tapped. */
public final class App {
    public static final int DOWN = 0, MOVE = 1, UP = 2, CANCEL = 3;
    private static final int PLAY = 0, RESULT = 1, MAP = 2, BAG = 3;
    /** What a tap can mean. Larger numbers carry a match, a hole or a piece of gear. */
    private static final int T_MAP = 1, T_BAG = 2, T_BACK = 3, T_CLUB = 4, T_NEXT = 5, T_AGAIN = 6, T_SOUND = 7, T_MUSIC = 8, T_BUZZ = 9, T_LEVEL = 10, T_MATCH = 100, T_SOLO = 200, T_GEAR = 1000;
    private static final float[] FELT = {0.20f, 0.13f, 0.09f}, PALE = {0.86f, 0.74f, 0.55f};

    private final Platform os;
    public final Sound sound;
    public final Save save = new Save();
    private Gl gl;
    private World world;
    Ui ui;
    World.Ware ballWare, rivalBall;
    final World.Ware[] rivalClub = new World.Ware[4];
    final World.Ware[] clubWare = new World.Ware[4];
    private World.Ware feather;
    private final World.Ware[][] shown = new World.Ware[3][];
    private int w = 400, h = 800;
    private float top, bottom;
    private final ExecutorService pool = Executors.newFixedThreadPool(2, new ThreadFactory() {
        public Thread newThread(Runnable r) { Thread t = new Thread(r, "caddie"); t.setDaemon(true); t.setPriority(Thread.MIN_PRIORITY + 1); return t; }
    });

    private int screen = PLAY;
    public Play play;
    /** The match being played, or -1 when playing alone. */
    private int match, solo = -1, holeNo;
    private boolean first, better;
    private float age, clock, hud, scroll, scrollV, press, bump;
    private int bumpAt = -1, pressed;

    // Shutters that close over one view and open on the next.
    private float shut = 1, shutTo;
    private Runnable behind;
    private Future<World.Built> coming;
    private int comingKey = -1, wantKey = -1, readyKey = -1;
    private World.Built ready;

    // Taps
    private final float[][] spots = new float[256][5];
    private int spotCount;
    private float downX, downY, lastY, moved;
    private int finger = -1;
    private boolean toPlay;

    public App(Platform os, Sound sound) {
        this.os = os;
        this.sound = sound;
        save.read(os.load());
    }

    // ---- Life ------------------------------------------------------------------------------------------------

    /** A fresh graphics context: everything on that side is made again. */
    public void created(Gl gl) {
        this.gl = gl;
        world = new World(gl, os);
        ui = new Ui(gl, os, world.woods());
        rivalBall = world.ball(new Gear.Piece("", 0, 0x3a78b0, 0, 0xd8e4e4, 1, 0xf4ead0, 2));
        for (int i = 0; i < 4; i++) rivalClub[i] = world.club(new Gear.Piece("", 0, 0x3f7090, 0, 0xe0cfa8, 1, 0xdca850, 0), i);
        for (int k = 0; k < 3; k++) shown[k] = null;
        ballWare = null;
        dress();
        sound.set(save.sound, save.music);
        if (play == null) {
            openMatch(save.match >= 0 ? save.match : save.next(), true, true);
        } else {
            // Come back to where we were.
            final Play old = play;
            world.show(World.build(old.hole));
            play = old.again(world);
        }
    }

    public void resized(int w, int h) { this.w = w; this.h = h; }
    public void insets(float top, float bottom) { this.top = top; this.bottom = bottom; }
    public void pause() { if (play != null) play.cancel(); finger = -1; store(); }
    private void store() { os.save(save.write()); }

    Gear.Piece gear(int kind) { return Gear.ALL[kind][save.wear[kind]]; }
    int rivalFace() { return Rival.face(match); }
    void tick(float s) { if (save.buzz) os.tick(s); }
    boolean teach() { return save.shots < 3; }

    /** Makes the worn gear. */
    private void dress() {
        if (ballWare != null) { world.drop(ballWare); world.drop(feather); for (World.Ware c : clubWare) world.drop(c); }
        ballWare = world.ball(gear(Gear.BALLS));
        for (int i = 0; i < 4; i++) clubWare[i] = world.club(gear(Gear.CLUBS), i);
        feather = world.feather(gear(Gear.FEATHERS));
        if (play != null) play.me.ware = ballWare;
    }

    // ---- Going from place to place ---------------------------------------------------------------------------

    private void go(Runnable then) {
        if (behind != null) return;
        behind = then;
        shutTo = 1;
        sound.play(Sfx.PLACE, 0.5f, 0.8f);
        finger = -1;
    }

    /** Starts shaping a hole on another thread. */
    private void fetch(int w, int n) {
        final int key = w * 10 + n;
        if (comingKey == key) return;
        comingKey = key;
        final int fw = w, fn = n;
        coming = pool.submit(new Callable<World.Built>() { public World.Built call() { return World.build(Courses.make(fw, fn)); } });
    }

    private void show(int w, int n) {
        fetch(w, n);
        World.Built b;
        try { b = coming.get(); } catch (Exception e) { throw new RuntimeException(e); }
        comingKey = -1;
        world.show(b);
    }

    private void openMatch(final int m, final boolean fresh, boolean atOnce) {
        final boolean resume = save.match == m && !save.ended;
        fetch(Rival.world(m), Rival.hole(m, resume ? save.hole : 0));
        Runnable r = new Runnable() { public void run() {
            if (!resume) {
                save.match = -1; save.hole = 0; save.ended = false;
                java.util.Arrays.fill(save.marks, 0);
            }
            match = m; solo = -1;
            holeNo = save.hole;
            begin(fresh);
        } };
        if (atOnce) r.run(); else go(r);
    }

    private void openSolo(final int w, final int n) {
        fetch(w, n);
        go(new Runnable() { public void run() {
            solo = w * 6 + n;
            show(w, n);
            play = new Play(App.this, world, world.hole(), false, false, 0, 0, 1, pool, false);
            screen = PLAY; age = 0; hud = 0;
        } });
    }

    /** Sets out the hole of the match now due. */
    private void begin(boolean home) {
        int wd = Rival.world(match);
        show(wd, Rival.hole(match, holeNo));
        play = new Play(this, world, world.hole(), true, holeNo == 3, Rival.aim(match, save.level), Rival.power(match, save.level), match * 7919L + holeNo * 131 + save.tries * 17L + 5, pool, home);
        screen = PLAY; age = 0; hud = 0;
        if (holeNo < 2) fetch(wd, Rival.hole(match, holeNo + 1));
    }

    /** The first stroke of a match has been made. */
    void begun() {
        if (solo < 0 && save.match != match) { save.match = match; save.hole = holeNo; save.ended = false; store(); }
    }

    private int count(int who) { int n = 0; for (int q : save.marks) if (q == who) n++; return n; }

    void holeOver(Play p) {
        if (solo >= 0) {
            better = p.me.holed && (save.best[solo] == 0 || p.me.strokes < save.best[solo]);
            if (better) save.best[solo] = p.me.strokes;
            store();
            return;
        }
        save.marks[holeNo] = p.winner;
        int lead = count(1) - count(2), left = 2 - holeNo;
        boolean done = holeNo == 3 || Math.abs(lead) > left || left == 0 && lead != 0;
        save.tries++;
        if (done) {
            first = lead > 0 && !save.won[match];
            if (lead > 0) save.won[match] = true;
            save.ended = true;
            save.match = -1;
        } else {
            save.hole = holeNo + 1;
            fetch(Rival.world(match), Rival.hole(match, holeNo + 1));
        }
        store();
    }

    private void onward() {
        if (behind != null) return;
        if (solo >= 0 || save.ended) {
            screen = RESULT;
            age = 0;
            boolean won = solo < 0 && count(1) > count(2);
            if (won) sound.play(Sfx.WIN, 1, 1);
            if (first && won) {
                int c = Gear.prize(match);
                // A better piece goes straight into the hand.
                if (Gear.piece(c).good >= gear(c / 100).good) { save.wear[c / 100] = c % 100; dress(); store(); }
            }
        } else go(new Runnable() { public void run() { holeNo = save.hole; begin(false); } });
    }

    private void toHome() {
        openMatch(save.match >= 0 ? save.match : save.next(), true, false);
    }

    private void toMap(final int at) {
        go(new Runnable() { public void run() {
            screen = MAP; age = 0; scrollV = 0;
            scroll = clamp(rowY(at) - ui.height * 0.32f, 0, mapEnd());
        } });
    }

    /** The system's back gesture. */
    public void back() {
        if (behind != null) return;
        if (screen == PLAY && play.home) { store(); os.exit(); return; }
        if (screen == PLAY && solo >= 0) toMap(solo / 6); else toHome();
    }

    private void act(int a) {
        bump = 1; bumpAt = a;
        if (a >= T_GEAR) {
            int kind = (a - T_GEAR) / 100, i = (a - T_GEAR) % 100;
            if (save.has(kind, i)) { save.wear[kind] = i; dress(); store(); sound.play(Sfx.PLACE, 0.8f, 1.1f); tick(0.3f); }
            else { int m = Save.from(kind, i); if (m >= 0) toMap(m / 4); }
        } else if (a >= T_SOLO) {
            int n = a - T_SOLO;
            if (save.open(n / 6)) openSolo(n / 6, n % 6); else no();
        } else if (a >= T_MATCH) {
            int m = a - T_MATCH;
            if (save.open(m / 4)) { save.match = save.match == m ? m : -1; openMatch(m, false, false); } else no();
        } else switch (a) {
            case T_MAP: toMap(solo >= 0 ? solo / 6 : match / 4); break;
            case T_BAG: go(new Runnable() { public void run() { screen = BAG; age = 0; scroll = scrollV = 0; } }); break;
            case T_BACK: back(); break;
            case T_CLUB: play.change(); break;
            case T_NEXT: if (solo >= 0) { int n = (solo + 1) % 48; if (!save.open(n / 6)) n = 0; openSolo(n / 6, n % 6); } else openMatch(save.next(), false, false); break;
            case T_AGAIN: if (solo >= 0) openSolo(solo / 6, solo % 6); else openMatch(match, false, false); break;
            case T_SOUND: save.sound = !save.sound; setting(); break;
            case T_MUSIC: save.music = !save.music; setting(); break;
            case T_BUZZ: save.buzz = !save.buzz; setting(); tick(0.6f); break;
            case T_LEVEL: save.level = (save.level + 1) % 3; setting(); break;
            default:
        }
    }
    private void setting() { sound.set(save.sound, save.music); sound.play(Sfx.CLICK, 0.8f, 1); store(); }
    private void no() { sound.play(Sfx.KNOCK, 0.5f, 0.6f); tick(0.5f); }

    // ---- Fingers ---------------------------------------------------------------------------------------------

    public void touch(int kind, int id, float px, float py) {
        if (ui == null || play == null) return;
        float k = 400f / w, x = px * k, y = py * k;
        if (kind == CANCEL) { play.cancel(); finger = -1; pressed = 0; toPlay = false; return; }
        if (behind != null) return;
        if (kind == DOWN) {
            if (finger < 0) {
                finger = id;
                downX = x; downY = lastY = y; moved = 0; scrollV = 0;
                pressed = spot(x, y);
                toPlay = pressed == 0 && screen == PLAY && play.phase != Play.OVER;
                press = 0;
            }
            if (toPlay) play.down(id, x, y);
        } else if (kind == MOVE) {
            if (toPlay) { play.move(id, x, y); return; }
            if (id != finger) return;
            moved = Math.max(moved, Math.abs(x - downX) + Math.abs(y - downY));
            if (moved > 14) pressed = 0;
            if (screen == MAP || screen == BAG) { scroll -= y - lastY; scrollV = -(y - lastY) * 60; }
            lastY = y;
        } else {
            if (toPlay) { play.up(id, x, y); if (id == finger) { finger = -1; toPlay = false; } return; }
            if (id != finger) return;
            finger = -1;
            if (pressed != 0 && spot(x, y) == pressed) { act(pressed); pressed = 0; return; }
            pressed = 0;
            if (moved < 14 && screen == PLAY && play.phase == Play.OVER && play.time > 0.7f) onward();
        }
    }

    private void spot(int act, float x, float y, float w, float h) {
        if (spotCount >= spots.length) return;
        float[] s = spots[spotCount++];
        s[0] = act; s[1] = x; s[2] = y; s[3] = w; s[4] = h;
    }
    private int spot(float x, float y) {
        int best = 0;
        float near = 1e9f;
        for (int i = 0; i < spotCount; i++) {
            float[] s = spots[i];
            // A thumb may miss by a little.
            float dx = Math.max(0, Math.abs(x - s[1] - s[3] / 2) - s[3] / 2), dy = Math.max(0, Math.abs(y - s[2] - s[4] / 2) - s[4] / 2);
            float d = dx * dx + dy * dy;
            if (d < 10 * 10 && d < near) { near = d; best = (int) s[0]; }
        }
        return best;
    }

    // ---- Every frame -----------------------------------------------------------------------------------------

    public void frame(float dt) {
        dt = Math.min(dt, 0.05f);
        clock += dt; age += dt;
        bump = Math.max(0, bump - dt * 4);
        press += ((pressed != 0 ? 1 : 0) - press) * Math.min(1, dt * 22);
        // The shutters.
        if (behind != null) {
            shut = Math.min(1, shut + dt * 3.4f);
            if (shut >= 1 && (coming == null || comingKey < 0 || coming.isDone())) { Runnable r = behind; behind = null; r.run(); shutTo = 0; shut = 1; age = 0; }
        } else if (shut > 0) shut = Math.max(0, shut - Math.min(dt, 0.034f) * 2.6f);

        if (screen == PLAY || screen == RESULT) {
            // Wait for the shutters before flying over the hole.
            if (shut < 0.6f || behind != null) play.step(dt);
            hud += ((play.home ? 0 : 1) - hud) * Math.min(1, dt * 5);
            if (screen == PLAY && play.phase == Play.OVER && play.time > 3.0f) onward();
        } else {
            if (finger < 0) { scroll += scrollV * dt; scrollV *= Math.max(0, 1 - 3.5f * dt); }
            float end = screen == MAP ? mapEnd() : bagEnd();
            if (finger < 0) { if (scroll < 0) scroll += -scroll * Math.min(1, dt * 12); if (scroll > end) scroll += (end - scroll) * Math.min(1, dt * 12); }
        }
        sound.place(screen == PLAY || screen == RESULT ? world.hole().world : -1);

        spotCount = 0;
        ui.begin(w, h);
        if (shut >= 1 || screen == MAP || screen == BAG) { gl.viewport(0, 0, w, h); gl.clear(0.12f, 0.08f, 0.055f); }
        if (shut >= 1) { shutters(); ui.flush(); return; }
        if (screen == PLAY || screen == RESULT) {
            world.cam.aspect = w / (float) h;
            world.cam.tan = Math.max(0.40f, Math.min(0.62f, 0.27f * h / w));
            world.cam.update();
            play.note();
            gl.viewport(0, 0, w, h);
            gl.clear(0.12f, 0.08f, 0.055f);
            world.scene();
            play.draw();
            if (screen == PLAY) playing(); else result();
        } else if (screen == MAP) map(); else bag();
        if (shut > 0) shutters();
        ui.flush();
    }

    private static float clamp(float v, float a, float b) { return v < a ? a : v > b ? b : v; }
    private static float ease(float t) { t = clamp(t, 0, 1); return t * t * (3 - 2 * t); }
    /** Arrives a touch too far and settles, like a peg pushed home. */
    private static float pop(float t) { if (t <= 0) return 0; if (t >= 1) return 1; float u = t - 1; return 1 + 2.4f * u * u * u + 1.4f * u * u; }

    private void shutters() {
        int n = 9;
        float hh = ui.height / n + 1;
        for (int i = 0; i < n; i++) {
            float t = ease(clamp(shut * 1.7f - i * 0.7f / n, 0, 1)), x = i % 2 == 0 ? -412 * (1 - t) : 412 * (1 - t);
            if (t <= 0) continue;
            float[] c = i % 3 == 0 ? new float[]{0.42f, 0.27f, 0.17f} : i % 3 == 1 ? new float[]{0.36f, 0.22f, 0.14f} : new float[]{0.47f, 0.31f, 0.19f};
            ui.plaque(x - 6, i * ui.height / n - 1, 412, hh, 3, c, i % 2 == 0 ? 0 : 2, 1);
        }
    }

    // ---- Pieces every screen uses ----------------------------------------------------------------------------

    /** The end of a turned peg with a sign let into it. */
    private void knob(int act, char sign, float x, float y, float r, float[] wood, float a) {
        float s = pressed == act ? 1 - 0.09f * press : bumpAt == act ? 1 + 0.10f * (float) Math.sin(bump * Math.PI) : 1, q = r * s;
        ui.shade(x - q, y - q + 3, q * 2, q * 2, q, 9, a * 0.7f);
        ui.disc(x, y, q, wood, 0, a);
        ui.ring(x, y, q - 1.2f, 2.2f, Ui.BRASS, a);
        ui.ring(x, y, q * 0.80f, 0.8f, Ui.DARK, a * 0.35f);
        boolean light = wood[0] + wood[1] + wood[2] > 1.7f;
        ui.sign(sign, x, y, q * 1.12f, light ? Ui.WALNUT : Ui.HOLLY, light ? 0 : 1, light ? 0 : 0.7f, a);
        if (a > 0.5f) spot(act, x - r, y - r, r * 2, r * 2);
    }

    private void medal(int face, float x, float y, float r, float[] rim, float a, float gone) {
        ui.shade(x - r, y - r + 3, r * 2, r * 2, r, 9, a * 0.65f);
        ui.disc(x, y, r + 3.5f, rim, 0, a);
        ui.face(face, x, y, r, a, gone);
        ui.ring(x, y, r, 1.6f, Ui.BRASS, a);
    }

    /** Who took a hole: coral, blue, one half each, or an empty socket. */
    private void mark(int who, float x, float y, float r, float a, boolean now) {
        ui.disc(x, y, r + 1.5f, Ui.DARK, 0, a);
        if (who == 1 || who == 2) ui.disc(x, y, r, who == 1 ? Ui.MINE : Ui.THEIRS, 1, a);
        else if (who == 3) { ui.disc(x - r * 0.30f, y, r * 0.62f, Ui.MINE, 1, a); ui.disc(x + r * 0.30f, y, r * 0.62f, Ui.THEIRS, 1, a); }
        ui.ring(x, y, r + 1.5f, now ? 2.2f : 1.3f, now ? Ui.HOLLY : Ui.BRASS, a);
    }

    /** Shows one piece of gear, larger things in the same frame. */
    private void ware(int code, World.Ware wr, float x, float y, float size, float turn, boolean dim) {
        ui.flush();
        world.above();
        int kind = code / 100;
        float dark = dim ? 0.78f : 0;
        if (kind == 0) world.display(wr, x, y, size * 0.40f, turn, 0.35f, 0.25f, 0, 0, 0, ui.height, dark);
        else if (kind == 1) world.display(wr, x, y, size * 0.98f, 2.6f + 0.45f * (float) Math.sin(turn), 0.18f, 0.30f, -0.12f, 0.36f, 0.2f, ui.height, dark);
        else world.display(wr, x, y, size * 0.62f, 0.35f * (float) Math.sin(turn), 0.1f, 0.35f, 0, 0.05f, 0, ui.height, dark);
    }
    private World.Ware wareOf(int code) {
        int k = code / 100, i = code % 100;
        if (shown[k] == null) shown[k] = new World.Ware[Gear.ALL[k].length];
        if (shown[k][i] == null) shown[k][i] = k == 0 ? world.ball(Gear.ALL[k][i]) : k == 1 ? world.stub(Gear.ALL[k][i], i % 2 == 0 ? 0 : 1) : world.feather(Gear.ALL[k][i]);
        return shown[k][i];
    }

    /** The name: the O of Golf is the moon, with the flag standing in one of its craters. */
    public static void logo(Ui u, float x, float y, float px, float a) {
        String l = "G", r = "lf", n = "in Style";
        float o = px * 0.66f, wl = u.width(l, px), all = wl + o + u.width(r, px), q = x - all / 2, s = px * 0.5f, base = y + s * 0.98f, wn = u.width(n, s);
        u.shade(q - 6, y - px * 0.72f, all + 12, px * 0.74f, 30, 46, a * 0.55f);
        u.text(l, q, y, px, -1, Ui.HOLLY, 1, 2.2f, a);
        q += wl;
        u.text(r, q + o, y, px, -1, Ui.HOLLY, 1, 2.2f, a);
        moon(u, q + o / 2, y - px * 0.27f, o * 0.47f, a);
        u.shade(x - wn / 2 - 4, base - s * 0.72f, wn + 8, s * 0.74f, 18, 34, a * 0.5f);
        u.text(n, x - wn / 2, base, s, -1, Ui.HOLLY, 1, 1.8f, a);
    }

    private static final float[] MOON = {0.97f, 0.95f, 0.86f}, CRATER = {0.80f, 0.79f, 0.76f}, NIGHT = {0.62f, 0.63f, 0.70f};
    /** Craters of the moon in the name: place and size as shares of its radius. */
    private static final float[] CRATERS = {-0.46f, -0.34f, 0.27f, 0.50f, 0.46f, 0.17f, 0.50f, -0.22f, 0.10f, -0.40f, 0.58f, 0.13f, -0.72f, 0.16f, 0.08f};

    private static void moon(Ui u, float x, float y, float r, float a) {
        u.disc(x, y, r + 2.2f, Ui.DARK, 0, a * 0.85f);
        // Lit from the upper left, with a rim of shade on the other side.
        u.disc(x, y, r, NIGHT, 6, a);
        u.disc(x - r * 0.08f, y - r * 0.08f, r * 0.89f, MOON, 6, a);
        for (int i = 0; i < CRATERS.length; i += 3) {
            float cx = x + r * CRATERS[i], cy = y + r * CRATERS[i + 1], c = r * CRATERS[i + 2];
            u.disc(cx, cy, c, CRATER, 6, a);
            u.disc(cx + c * 0.14f, cy + c * 0.14f, c * 0.80f, MOON, 6, a * 0.55f);
        }
        u.disc(x, y + r * 0.10f, r * 0.30f, Ui.BRASS, 7, a);
        u.disc(x, y + r * 0.10f, r * 0.23f, Ui.DARK, 0, a);
        u.line(x, y + r * 0.12f, x, y - r * 2.6f, r * 0.17f, Ui.DARK, 0, a * 0.55f);
        u.line(x, y + r * 0.10f, x, y - r * 2.6f, r * 0.12f, Ui.HOLLY, 1, a);
        for (int i = 0; i < 9; i++) { float t = i / 9f; u.line(x + r * (0.10f + 1.25f * t), y - r * (2.5f - 0.42f * t), x + r * (0.10f + 1.25f * t), y - r * (1.73f + 0.34f * t) - r * 0.02f, r * 0.17f, Ui.MINE, 0, a); }
    }

    // ---- On the course ---------------------------------------------------------------------------------------

    private void playing() {
        Ui u = ui;
        float home = clamp(1 - hud * 1.3f, 0, 1), game = clamp(hud * 1.3f - 0.3f, 0, 1);
        if (play.phase != Play.AIM) home = 0; else if (play.busy()) home *= clamp(1 - play.pull() * 6, 0, 1);
        if (game > 0) heads(game);
        play.overlay(u, game);
        if (home > 0) home(home);
        if (game > 0 && play.phase != Play.OVER) {
            float low = u.height - bottom - 44;
            float quiet = play.busy() ? 0.25f : 1;
            if (play.aiming()) knob(T_CLUB, (char) (Ui.CLUB + play.club), 356, low, 30, Ui.MAPLE, game * quiet);
            if (!play.busy() && (play.phase == Play.AIM || play.phase == Play.FLYOVER)) knob(T_BACK, Ui.BACK, 34, low + 10, 19, Ui.WALNUT, game * 0.9f);
            if (play.phase == Play.FLIGHT && play.club != 3 && play.me.ball.state == 1) {
                // Two feathers are two puffs of air.
                u.flush();
                for (int i = 0; i < 2; i++) if (i < play.puffs) { world.above(); world.display(feather, 200 + (i * 2 - 1) * 26, low, 34, 0.3f * (float) Math.sin(clock * 2 + i), 0, 0.3f * (i * 2 - 1) + 0.06f * (float) Math.sin(clock * 3 + i * 2), 0, 0.05f, 0, u.height, 0); }
            }
            wind(game);
        }
    }

    private void wind(float a) {
        Hole q = play.hole;
        float v = (float) Math.sqrt(q.windX * q.windX + q.windZ * q.windZ);
        if (v < 0.5f || play.phase == Play.FLYOVER) return;
        float x = 366, y = top + 118;
        ui.shade(x - 22, y - 22, 44, 58, 22, 14, a * 0.5f);
        float s = 1 + 0.03f * (float) Math.sin(clock * (2 + v * 0.4f));
        ui.turn(play.windTurn() + 0.06f * (float) Math.sin(clock * (1.5f + v * 0.3f)));
        // The sign points up when the wind blows down the hole.
        turned(Ui.LEAF, x, y, 34 * s, a);
        ui.turn(0);
        ui.text(String.valueOf(Math.round(v)), x, y + 36, 19, 0, Ui.HOLLY, 1, 0.8f, a);
    }
    private void turned(char sign, float x, float y, float px, float a) {
        ui.sign(sign, x, y, px, Ui.HOLLY, 1, 0.9f, a);
    }

    /** Both faces, a brass peg for each stroke, and who has taken which hole. */
    private void heads(float a) {
        Ui u = ui;
        boolean over = play.phase == Play.OVER;
        float o = over ? ease(play.time / 0.5f) : 0, y = top + 40 + o * u.height * 0.16f, r = 25 + 20 * o, spread = 1 - 0.30f * o;
        u.shade(-40, -60, 480, top + 128, 20, 60, a * 0.5f * (1 - o));
        if (solo >= 0) {
            medal(0, 200 - 158 * (1 - o), y, r, Ui.MINE, a, 0);
            pegs(play.me.strokes, 200 - 158 * (1 - o) + (r + 12) * (1 - o), y + (r + 16) * o, 1 - o * 0.5f, a, Ui.MINE, o);
            u.text(String.valueOf(solo % 6 + 1), 366, y + 8, 24, 0, Ui.HOLLY, 1, 0.9f, a * (1 - o));
            if (over && play.me.holed && play.time > 0.5f) u.sign(better ? Ui.CROWN : Ui.CHECK, 200, y - r - 20, 40 * pop((play.time - 0.5f) / 0.35f), Ui.BRASS, 7, 0.8f, a);
            return;
        }
        float ax = 200 - 162 * spread, bx = 200 + 162 * spread;
        boolean lostMine = over && play.winner == 2, lostTheirs = over && play.winner == 1;
        medal(0, ax, y, r * (lostMine ? 0.9f : 1), Ui.MINE, a, lostMine ? 0.6f * o : 0);
        medal(Rival.face(match), bx, y, r * (lostTheirs ? 0.9f : 1), Ui.THEIRS, a, lostTheirs ? 0.6f * o : 0);
        if (play.decider) {
            // One shot each, nearest wins: how near is all that matters.
            if (play.me.strokes > 0 && !play.me.ball.moving()) away(play.me, ax, y + r + 27, Ui.MINE, a);
            if (play.them.strokes > 0 && !play.them.ball.moving()) away(play.them, bx, y + r + 27, Ui.THEIRS, a);
        } else {
            pegs(play.me.strokes, ax + (r + 13) * (1 - o), y + (r + 17) * o, 1, a, Ui.MINE, o);
            pegs(play.them.strokes, bx - (r + 13) * (1 - o), y + (r + 17) * o, -1, a, Ui.THEIRS, o);
        }
        int n = holeNo == 3 ? 4 : 3;
        for (int i = 0; i < n; i++) {
            boolean fresh = over && i == holeNo;
            float s = fresh ? 1 + 0.6f * (1 - pop((play.time - 0.3f) / 0.4f)) : 1;
            mark(fresh && play.time < 0.3f ? 0 : save.marks[i], 200 + (i - (n - 1) / 2f) * 25, y - 9 * (1 - o), 7.5f * s, a, i == holeNo && !over);
        }
        if (over && play.winner != 3 && play.time > 0.45f) u.sign(Ui.CROWN, play.winner == 1 ? ax : bx, y - r - 20, 40 * pop((play.time - 0.45f) / 0.35f), Ui.BRASS, 7, 0.8f, a);
    }

    private void away(Play.Side s, float x, float y, float[] c, float a) {
        String t = s.holed || s.ball.state == 3 ? "0" : s.lost ? "\u2013" : String.valueOf(Math.round(play.toCup(s) * 10) / 10f);
        ui.text(t, x, y, 25, 0, Ui.HOLLY, 1, 0.9f, a);
    }

    /** Pegs in rows of five; side is which way they run, mid gathers them under the face. */
    private void pegs(int n, float x, float y, float side, float a, float[] c, float mid) {
        for (int i = 0; i < n; i++) {
            int col = i % 5, row = i / 5;
            float px = x + side * col * 10.5f, cx = x + (col - (Math.min(n, 5) - 1) / 2f) * 12, qx = px + (cx - px) * mid, qy = y + 9 + row * 11;
            ui.disc(qx, qy, 5.2f, Ui.DARK, 0, a);
            ui.disc(qx, qy, 4, Ui.BRASS, 7, a);
        }
    }

    // ---- The first page --------------------------------------------------------------------------------------

    private void home(float a) {
        Ui u = ui;
        float in = ease(age / 0.7f) * a;
        logo(u, 200, top + 96, 84, a);
        // Whom you meet next, what for, and how it stands.
        float y = top + 196;
        boolean started = count(1) + count(2) + count(3) > 0;
        u.shade(70, y - 48, 260, 96, 48, 40, in * 0.5f);
        medal(0, 126, y, 33, Ui.MINE, in, 0);
        medal(Rival.face(match), 274, y, 33, Ui.THEIRS, in, 0);
        for (int i = 0; i < 3; i++) mark(save.marks[i], 200 + (i - 1) * 23, started ? y + 20 : y + 20, 6.5f, in, i == holeNo);
        if (!save.won[match]) { ware(Gear.prize(match), wareOf(Gear.prize(match)), 200, y - 16, 44, clock * 0.8f, false); }
        else u.sign(Ui.CROWN, 200, y - 14, 34, Ui.BRASS, 7, 0.8f, in);
        float low = u.height - bottom - 50;
        knob(T_MAP, Ui.MAP, 50, low, 31, Ui.MAPLE, a);
        knob(T_BAG, Ui.BAG, 350, low, 31, Ui.MAPLE, a);
    }

    // ---- After a match ---------------------------------------------------------------------------------------

    private void result() {
        Ui u = ui;
        float t = ease(age / 0.45f), cy = u.height * 0.42f, hh = solo >= 0 ? 300 : 360, y = cy - hh / 2 + 40 * (1 - t);
        u.shade(-60, -60, 520, u.height + 120, 0, 10, 0.45f * t);
        board(30, y, 340, hh, t);
        if (solo >= 0) {
            boolean ok = play.me.holed;
            medal(0, 200, y + 6, 40, Ui.MINE, t, 0);
            if (better) u.sign(Ui.CROWN, 200, y - 54, 46 * pop((age - 0.3f) / 0.4f), Ui.BRASS, 7, 0.8f, t);
            u.text(String.valueOf(play.me.strokes), 200, y + 142, 84, 0, ok ? Ui.HOLLY : Ui.OAK, 1, 0, t);
            int best = save.best[solo];
            for (int i = 0; i < 6; i++) {
                int q = solo / 6 * 6 + i;
                hollow(100 + i * 40, y + 200, 15, save.best[q], q == solo, t);
            }
        } else {
            boolean won = count(1) > count(2);
            medal(0, 118, y + 62, won ? 44 : 36, Ui.MINE, t, 0);
            medal(Rival.face(match), 282, y + 62, won ? 36 : 44, Ui.THEIRS, t, won ? 0.45f : 0);
            u.sign(Ui.CROWN, won ? 118 : 282, y - 6, 46 * pop((age - 0.25f) / 0.4f), Ui.BRASS, 7, 0.8f, t);
            int n = save.marks[3] != 0 ? 4 : 3;
            for (int i = 0; i < n; i++) mark(save.marks[i], 200 + (i - (n - 1) / 2f) * 24, y + 62, 8, t, false);
            float py = y + 196;
            int prize = Gear.prize(match);
            if (won && first) {
                float s = pop((age - 0.55f) / 0.5f);
                // Rays of inlay behind the new piece.
                for (int i = 0; i < 16; i++) { double q = i * Math.PI / 8 + clock * 0.12; float c = (float) Math.cos(q), d = (float) Math.sin(q); u.line(200 + c * 50 * s, py + d * 50 * s, 200 + c * (i % 2 == 0 ? 78 : 68) * s, py + d * (i % 2 == 0 ? 78 : 68) * s, 5, i % 2 == 0 ? Ui.BRASS : Ui.MAPLE, 1, t * 0.8f * s); }
                u.disc(200, py, 50 * s, new float[]{0.26f, 0.17f, 0.11f}, 0, t);
                if (s > 0.02f) ware(prize, wareOf(prize), 200, py, 84 * s, clock * 1.2f, false);
                u.text(Gear.piece(prize).name, 200, py + 104, 22, 0, Ui.HOLLY, 1, 0, t);
            } else {
                u.disc(200, py, 46, new float[]{0.26f, 0.17f, 0.11f}, 0, t);
                ware(prize, wareOf(prize), 200, py, 74, clock * 0.7f, !save.won[match]);
                if (save.won[match]) u.sign(Ui.CHECK, 238, py + 32, 26, Ui.BRASS, 7, 0.8f, t);
            }
        }
        boolean won = solo >= 0 ? play.me.holed : count(1) > count(2);
        float b = y + hh + 8;
        knob(T_MAP, Ui.MAP, 100, b, 31, Ui.MAPLE, t);
        // The larger one is what most people want next.
        knob(won ? T_NEXT : T_AGAIN, won ? Ui.FLAG : Ui.AGAIN, 200, b + 8, 44, Ui.MINE, t);
        knob(won ? T_AGAIN : T_BAG, won ? Ui.AGAIN : Ui.BAG, 300, b, 31, Ui.MAPLE, t);
    }

    /** A framed board of dark wood with a brass line let in. */
    private void board(float x, float y, float bw, float bh, float a) {
        ui.shade(x, y + 6, bw, bh, 22, 24, a * 0.8f);
        ui.plaque(x, y, bw, bh, 22, new float[]{0.50f, 0.32f, 0.20f}, 0, a);
        ui.plaque(x + 9, y + 9, bw - 18, bh - 18, 15, Ui.WALNUT, 2, a);
        ui.wire(x + 9, y + 9, bw - 18, bh - 18, 15, 1.8f, Ui.BRASS, a);
    }

    /** A knothole with the fewest strokes in it, or empty. */
    private void hollow(float x, float y, float r, int best, boolean on, float a) {
        ui.disc(x, y, r + 3, on ? Ui.MINE : Ui.OAK, 4, a);
        ui.disc(x, y, r, Ui.DARK, 0, a);
        ui.ring(x, y, r + 3, 1.2f, Ui.BRASS, a * (best > 0 ? 1 : 0.5f));
        if (best > 0) ui.text(String.valueOf(best), x, y + r * 0.38f, r * 1.15f, 0, Ui.HOLLY, 1, 0, a);
        else { ui.line(x, y + r * 0.45f, x, y - r * 0.5f, r * 0.13f, Ui.OAK, 1, a); ui.line(x + r * 0.05f, y - r * 0.38f, x + r * 0.42f, y - r * 0.26f, r * 0.26f, Ui.OAK, 1, a); }
    }

    // ---- The map ---------------------------------------------------------------------------------------------

    private static final float ROW = 356;
    private float rowY(int world) { return top + 76 + world * ROW; }
    private float mapEnd() { return Math.max(0, rowY(8) + 70 + bottom - ui.height); }

    private void floor() {
        float y = -(scroll % 240);
        for (int i = -1; y + i * 240 < ui.height + 240; i++) {
            ui.plaque(-10, y + i * 240, 212, 242, 1, FELT, 0, 1);
            ui.plaque(200, y + i * 240 - 120, 212, 242, 1, new float[]{0.18f, 0.115f, 0.08f}, 0, 1);
        }
    }

    private void map() {
        Ui u = ui;
        floor();
        float yy = -scroll;
        int next = save.match >= 0 ? save.match : save.next();
        // A brass line threads the landscapes together.
        u.line(200, rowY(0) + yy, 200, rowY(8) + yy - 60, 3, Ui.BRASS, 7, 0.8f);
        for (int i = 0; i < 8; i++) {
            float y = rowY(i) + yy;
            if (y > u.height + 20 || y + ROW < -20) continue;
            boolean open = save.open(i);
            u.shade(14, y + 5, 372, 186, 18, 16, 0.8f);
            u.plaque(14, y, 372, 186, 18, open ? new float[]{0.60f, 0.40f, 0.24f} : new float[]{0.34f, 0.23f, 0.15f}, 0, 1);
            u.panel(i, 24, y + 10, 352, 166, 11, 1, open ? 0 : 0.86f);
            u.wire(24, y + 10, 352, 166, 11, 2, Ui.BRASS, open ? 1 : 0.4f);
            if (open) {
                u.shade(40, y + 134, 320, 36, 18, 22, 0.6f);
                u.text(Courses.NAMES[i], 200, y + 163, 29, 0, Ui.HOLLY, 1, 1.4f, 1);
            } else {
                // Two sockets wait for two crowns from the landscape before.
                int got = 0;
                for (int k = 0; k < 4; k++) if (save.won[(i - 1) * 4 + k]) got++;
                for (int k = 0; k < 2; k++) {
                    float x = 200 + (k * 2 - 1) * 34;
                    u.disc(x, y + 93, 25, Ui.DARK, 0, 0.9f);
                    u.ring(x, y + 93, 25, 2, Ui.BRASS, 0.8f);
                    u.sign(Ui.CROWN, x, y + 92, 32, k < got ? Ui.BRASS : Ui.WALNUT, k < got ? 7 : 0, 0, 1);
                }
            }
            for (int k = 0; k < 4; k++) {
                int m = i * 4 + k;
                float x = 62 + k * 92, my = y + 226, shake = bumpAt == T_MATCH + m && !open ? 5 * bump * (float) Math.sin(bump * 25) : 0, r = m == next ? 33 + 1.3f * (float) Math.sin(clock * 3) : 30;
                if (pressed == T_MATCH + m) r *= 1 - 0.07f * press;
                medal(Rival.face(m), x + shake, my, r, m == next ? Ui.MINE : open ? Ui.THEIRS : Ui.WALNUT, 1, open ? 0 : 0.9f);
                if (save.won[m]) u.sign(Ui.CROWN, x, my - r - 5, 25, Ui.BRASS, 7, 1, 1);
                else {
                    // The prize sits on the rim.
                    u.disc(x + 26, my + 25, 17, Ui.DARK, 0, 1);
                    u.ring(x + 26, my + 25, 17, 1.4f, Ui.BRASS, open ? 1 : 0.5f);
                    ware(Gear.prize(m), wareOf(Gear.prize(m)), x + 26, my + 25, 27, clock * 0.7f + m, !open);
                }
                spot(T_MATCH + m, x - 34, my - 34, 68, 72);
            }
            for (int k = 0; k < 6; k++) {
                int q = i * 6 + k;
                hollow(55 + k * 58, y + 297, 17, save.best[q], false, open ? 1 : 0.35f);
                spot(T_SOLO + q, 55 + k * 58 - 22, y + 275, 44, 44);
            }
        }
        head();
        knob(T_BAG, Ui.BAG, 362, top + 34, 23, Ui.MAPLE, 1);
    }

    private void head() {
        ui.flush();
        ui.shade(-30, -70, 460, top + 110, 10, 30, 0.95f);
        spotCount = trim(top + 62);
        knob(T_BACK, Ui.BACK, 38, top + 34, 23, Ui.MAPLE, 1);
    }
    /** Nothing under the heading can be tapped. */
    private int trim(float y) {
        int n = 0;
        for (int i = 0; i < spotCount; i++) if (spots[i][2] + spots[i][4] > y) { float[] s = spots[i]; spots[i] = spots[n]; spots[n++] = s; }
        return n;
    }

    // ---- The bag ---------------------------------------------------------------------------------------------

    private float bagEnd() { return Math.max(0, bagLength() + 40 + bottom - ui.height); }
    private float bagLength() { return top + 84 + 3 * SHELF + 112; }
    private static final float SHELF = 330;

    private void bag() {
        Ui u = ui;
        floor();
        for (int k = 0; k < 3; k++) {
            float y = top + 84 + k * SHELF - scroll;
            int n = Gear.ALL[k].length, cols = 4;
            if (y > u.height || y + SHELF < 0) continue;
            board(14, y, 372, SHELF - 18, 1);
            for (int i = 0; i < n; i++) {
                float x = 71 + (i % cols) * 86, py = y + 60 + (i / cols) * 96;
                boolean has = save.has(k, i), on = save.wear[k] == i;
                float r = 35 * (pressed == T_GEAR + k * 100 + i ? 1 - 0.07f * press : 1);
                u.disc(x, py, r, on ? Ui.MINE : new float[]{0.27f, 0.17f, 0.11f}, 0, 1);
                if (on) u.disc(x, py, r - 4, new float[]{0.42f, 0.26f, 0.16f}, 0, 1);
                u.ring(x, py, r, on ? 2.4f : 1.3f, Ui.BRASS, has ? 1 : 0.35f);
                ware(k * 100 + i, wareOf(k * 100 + i), x, py, 56, clock * 0.6f + i, !has);
                int m = Save.from(k, i);
                if (!has && m >= 0) { u.ring(x + 24, py + 24, 15, 1.4f, Ui.BRASS, 0.9f); u.face(Rival.face(m), x + 24, py + 24, 14, 1, save.open(m / 4) ? 0 : 0.8f); }
                int good = Gear.ALL[k][i].good;
                for (int q = 0; q < good; q++) u.disc(x + (q - (good - 1) / 2f) * 9, py + 45, 3.1f, Ui.BRASS, 7, has ? 1 : 0.4f);
                spot(T_GEAR + k * 100 + i, x - 40, py - 40, 80, 84);
            }
        }
        float y = top + 84 + 3 * SHELF - scroll + 40;
        toggle(T_SOUND, Ui.SOUND, 62, y, save.sound);
        toggle(T_MUSIC, Ui.NOTE, 138, y, save.music);
        toggle(T_BUZZ, Ui.BUZZ, 214, y, save.buzz);
        // How keen the rivals are: one, two or three flags.
        float x = 316, q = pressed == T_LEVEL ? 1 - 0.05f * press : 1;
        u.plaque(x - 56 * q, y - 26 * q, 112 * q, 52 * q, 26 * q, Ui.MAPLE, 0, 1);
        u.wire(x - 56 * q, y - 26 * q, 112 * q, 52 * q, 26 * q, 2, Ui.BRASS, 1);
        for (int i = 0; i < 3; i++) u.sign(Ui.FLAG, x + (i - 1) * 31, y, 27, i <= save.level ? Ui.MINE : new float[]{0.72f, 0.58f, 0.40f}, 0, i <= save.level ? 0.5f : 0, 1);
        spot(T_LEVEL, x - 56, y - 26, 112, 52);
        head();
        knob(T_MAP, Ui.MAP, 362, top + 34, 23, Ui.MAPLE, 1);
    }

    private void toggle(int act, char sign, float x, float y, boolean on) {
        knob(act, sign, x, y, 28, on ? Ui.MAPLE : new float[]{0.30f, 0.20f, 0.14f}, 1);
        if (!on) ui.line(x - 17, y + 17, x + 17, y - 17, 3.4f, Ui.MINE, 0, 1);
    }

    // For checks on a desktop.
    public float clock() { return clock; }
    public World world() { return world; }
    public int screen() { return screen; }
    public float shut() { return shut; }
}
