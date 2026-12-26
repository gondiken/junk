package dig.game;

import dig.audio.Sound;
import dig.gfx.*;
import dig.sim.*;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/** The whole game: the title bottle, the shelves, and the bottle that is being dug. */
public final class App {
    public static final int DOWN = 0, MOVE = 1, UP = 2, CANCEL = 3;
    public static final int TITLE = 0, SHELF = 1, PLAY = 2;
    private static final int W = Sim.W, H = Sim.H;

    /** The wall behind each shelf, and the light seen through its empty glass. */
    private static final int[] WALL = {0x86b8ac, 0xecc987, 0xdf9270, 0xe6a69a, 0xe8c07a, 0xa4bd97, 0x92bccd, 0xa9b6c4, 0xec957f, 0xe2b75a,
        0xb3c088, 0xe5a9a0, 0xb9a6d0, 0xe39a62, 0x9cc4c2, 0xe9bf72, 0x9fb0d6, 0xdd8f8a};
    private static final int[] LIGHT = {0xf6ead0, 0xf8eed6, 0xf8ead2, 0xf6ecd4, 0xf4ecdc, 0xf0ead6, 0xf8efd8, 0xf2e6d2, 0xf8eed0, 0xf4ecd8,
        0xf4f0d8, 0xf8ecdc, 0xf2ecde, 0xf6e8d0, 0xf2f0e2, 0xf8eed6, 0xf0ecdc, 0xf8ecd6};
    private static final String FIRST = "bottle 0 46\npic 0\npool 72 68 48 12 59\npot 104 250 420\nrub 112 70 132 92 132 226 112 238\n";

    private final Platform device;
    private final Sound sound;
    private final Save save;
    private final List<Level> levels;
    private final Level first;
    private Gl gl;
    private Bottle bottle;
    private Garden garden;
    private Parts parts, desk;
    private int wall, leaf, jars, glass, noise;
    private int picture, uSize, grainy, gSize, gGrain, plaster, pSize, pTint, pTime;
    private final Batch b = new Batch(), b2 = new Batch();
    private float w = 1080, h = 2100, u = 1, insetTop = 40, insetBottom = 30, time;
    private final Random rnd = new Random();

    private int screen = TITLE, nextScreen = -1, nextBottle;
    private float cover = 1;
    /** Taps and drags wait here for the drawing thread. */
    private final int[] qw = new int[512], qi = new int[512];
    private final float[] qx = new float[512], qy = new float[512];
    private int qn;

    public App(Platform device, Sound sound) {
        this.device = device;
        this.sound = sound;
        save = Save.read(device.load());
        sound.on = save.sound;
        sound.music = save.music;
        try {
            levels = Level.read(new String(device.asset("bottles.txt"), "UTF-8"));
        } catch (java.io.UnsupportedEncodingException e) {
            throw new RuntimeException(e);
        }
        first = Level.read(FIRST).get(0);
    }

    // ---- The device calls these ------------------------------------------------------------------------------------------------------

    public void created(Gl gl) {
        this.gl = gl;
        int[] z = new int[2];
        byte[] p = device.picture("parts.png", z);
        parts = new Parts(gl, p, z, text("parts.txt"));
        p = device.picture("desk.png", z);
        desk = new Parts(gl, p, z, text("desk.txt"));
        bottle = Tools.bottle(gl);
        garden = new Garden(gl, parts);
        wall = load("wall.jpg");
        gl.repeat(wall);
        leaf = load("leaf.png");
        gl.repeat(leaf);
        jars = load("jars.png");
        glass = load("glass.png");
        noise = gl.texture(256, 256, Noise.grains(), false);
        picture = Tools.picture(gl);
        uSize = gl.uniform(picture, "uSize");
        grainy = Tools.grainy(gl);
        gSize = gl.uniform(grainy, "uSize"); gGrain = gl.uniform(grainy, "uGrain");
        plaster = Tools.wall(gl);
        pSize = gl.uniform(plaster, "uSize"); pTint = gl.uniform(plaster, "uTint"); pTime = gl.uniform(plaster, "uTime");
        if (sim == null) enter(TITLE, 0);
        else fill();
    }
    private String text(String n) { return new String(device.asset(n)); }
    private int load(String n) { int[] z = new int[2]; byte[] p = device.picture(n, z); return gl.texture(z[0], z[1], p, true); }

    public void resized(int w, int h) { this.w = w; this.h = h; u = Math.min(w / 1080f, h / 1800f); }
    public void insets(float top, float bottom) { insetTop = top; insetBottom = bottom; }
    public boolean covered() { return cover >= 1; }
    public void touch(int what, int id, float x, float y) {
        synchronized (qx) {
            if (qn == qx.length) return;
            // Two moves that wait for the same frame stay apart: the path between them counts.
            qw[qn] = what; qi[qn] = id; qx[qn] = x; qy[qn++] = y;
        }
    }
    public void back() { touch(9, 0, 0, 0); }
    public void away() { touch(CANCEL, held, 0, 0); }

    // ---- For checks -----------------------------------------------------------------------------------------------------------------------

    public int screen() { return screen; }
    public int bottleNow() { return now; }
    public Sim sim() { return sim; }
    public Save saved() { return save; }
    public Bottle glassNow() { return bottle; }
    public boolean won() { return won >= 0; }
    public void go(int screen, int n) { enter(screen, n); cover = 0; nextScreen = -1; }
    public float[] button(String n) { for (Button k : buttons) if (k.name.equals(n)) return new float[]{k.x, k.y}; return null; }

    // ---- Going from place to place ----------------------------------------------------------------------------------------------------------

    private void want(int screen, int n) {
        if (nextScreen >= 0) return;
        nextScreen = screen;
        nextBottle = n;
    }

    private void enter(int to, int n) {
        screen = to;
        buttons.clear();
        held = -1;
        tray = false;
        motes.clear();
        if (to == SHELF) {
            now = n;
            glide = 0;
            scroll = clampScroll(jarY(n) - insetTop - 150 * u - 150 * u - jarH());
            sound.place(n / 6, false);
        } else begin(to == TITLE ? -1 : n);
    }

    // ---- The bottle --------------------------------------------------------------------------------------------------------------------------------

    private int now = -1;
    private Level level;
    private Sim sim;
    private byte[] pic;
    private float[] life = {}, open = {}, upset = {};
    private boolean[] sipped = {}, bloomed = {}, refused = {};
    /** How far each gate has drawn back. */
    private float[] away = {};
    private float steps, won = -1, since, idle, spin, spinTo, tubeShown, nudge, hint = -1, white, prizeAt;
    private int closed, stars, prize = -1, tries, undos, shown;
    /** How many rubs of the answer the lamp has shown: one more each time. */
    private int strokes;
    private boolean end, dry, failed, touched, labelGone;
    private float check, labelAge, refuse;
    private final ArrayList<Sim.Kept> past = new ArrayList<Sim.Kept>();
    private Sim.Kept before;
    /** The colours of the sand in the tube on top, which runs out as sand is dug. */
    private final int[] tube = new int[100];

    private void begin(int n) {
        now = n;
        level = n < 0 ? first : levels.get(n);
        pic = device.picture(n < 0 ? "title.png" : String.format(java.util.Locale.ROOT, "pic%02d.png", level.pic), new int[2]);
        tries = undos = strokes = 0;
        labelGone = false;
        labelAge = 0;
        since = 0;
        for (int i = 0; i < 100; i++) tube[i] = colorAt(20, level.top + 6 + (H - level.top - 14) * (99 - i) / 100f);
        // The brush and the sponge are taken up for one bottle at a time.
        tool = save.tool;
        renew();
        sound.place(n < 0 ? 0 : n / 6, n >= 0);
    }

    private void renew() {
        sim = level.build();
        life = new float[sim.plants.length]; open = new float[life.length]; sipped = new boolean[life.length]; bloomed = new boolean[life.length]; refused = new boolean[life.length];
        upset = new float[sim.foxes.length];
        away = new float[sim.gates.length];
        won = -1; closed = -1; prize = -1; idle = 0; hint = -1; spin = spinTo = 0; dry = failed = false; touched = false;
        past.clear();
        before = null;
        tubeShown = 0;
        quiet = 0;
        held = -1;
        if (gl != null) fill();
    }
    private void fill() { bottle.load(sim, level.kind, pic); if (closed > 0) bottle.whole(pic); }

    private float best() { return level.best; }
    /** Flowers for this much dug sand. */
    private int stars(int dug) { return level.stars(dug); }

    private void place() {
        float top = insetTop, foot = insetBottom;
        if (screen == TITLE) { top += 30 * u; foot += 300 * u; }
        else { top += 150 * u; foot += 190 * u; }
        float c = Math.min(w * (screen == TITLE ? 0.90f : 0.985f) / (W + 3), (h - top - foot) / (H - 8));
        float mid = top + (h - top - foot) / 2;
        // On a long screen the bottle stands lower, near the hand.
        if (screen == PLAY) mid = h - foot - (H / 2f - 5) * c;
        bottle.cx = w / 2; bottle.cy = screen == TITLE ? h - foot - (H / 2f - 5) * c : mid;
        float d = spinTo - spin, half = Math.abs((float) Math.sin(spin));
        // Turning, it draws back just far enough to stay whole.
        bottle.cell = Math.min(c, w * 0.97f / ((W + 4) * Math.abs((float) Math.cos(spin)) + H * half));
        bottle.turn = spin;
        base = c;
        floor = h - foot;
    }
    private float base, floor;
    private int quiet;

    /** Moves the bottle on by dt. */
    private void live(float dt) {
        place();
        if (Math.abs(spinTo - spin) > 0.001f) {
            spin += Math.min(spinTo - spin, dt * (2.2f + 5.5f * (float) Math.sin(Math.min(Math.PI, Math.max(0, spin % Math.PI)))));
            if (spinTo - spin <= 0.001f) {
                spin = spinTo = spinTo > 5 ? 0 : spinTo;
                sim.turnOver();
                sound.play(Sound.GLASS, 0.8f, 0.8f, 0);
                device.tick(0.5f);
            }
        } else if (closed < 0) {
            steps = Math.min(steps + dt * (sim.still > 90 ? 60 : 240), 9);
            int soak = sim.soaked, set = sim.set, fell = sim.fell, ran = sim.ran, hiss = sim.hissed, melt = sim.melted, crumb = sim.crumbled, n = 0;
            while (steps >= 1) { sim.step(); steps--; n++; }
            if (n > 0) noises(n, sim.fell - fell, sim.ran - ran, sim.hissed - hiss, sim.crumbled - crumb);
            if (sim.soaked - soak > 2 && since - lastSoak > 0.30f) { lastSoak = since; sound.play(Sound.SPONGE, 0.30f, 0.65f + rnd.nextFloat() * 0.15f, 0); }
            if (sim.set > set && since - lastSet > 0.16f) { lastSet = since; sound.play(Sound.CRACK, 0.35f, 1.5f + rnd.nextFloat() * 0.3f, 0); }
        }
        for (int i = 0; i < away.length; i++) {
            Sim.Gate q = sim.gates[i];
            float gx = (q.x0 + q.x1) / 2, gy = (q.y0 + q.y1) / 2;
            if (q.open && away[i] == 0) {
                sound.play(Sound.OPEN, 1, 0.8f, pan(gx));
                device.tick(0.8f);
                for (int k = 0; k < 14; k++) petal(sim.plants[q.plant].hue, gx, gy, k);
            }
            away[i] = q.open ? Math.min(1, away[i] + dt * 2.6f) : 0;
        }
        for (int i = 0; i < life.length; i++) {
            Sim.Plant p = sim.plants[i];
            float s = p.share(), was = life[i];
            life[i] += (s - life[i]) * Math.min(1, dt * 6);
            if (!sipped[i] && s > 0.03f) { sipped[i] = true; sound.play(Sound.SIP, 0.8f, 1, pan(p.x)); }
            if (p.full() && !bloomed[i]) {
                bloomed[i] = true;
                sound.play(Sound.BLOOM, 1, (float) Math.pow(2, i * 2 / 12f), pan(p.x));
                device.tick(0.6f);
                for (int k = 0; k < 16; k++) petal(p, k);
            }
            if (!p.full()) bloomed[i] = false;
            open[i] += ((p.full() ? 1 : 0) - open[i]) * Math.min(1, dt * 4.5f);
        }
        for (int i = 0; i < upset.length; i++) {
            if (sim.foxes[i].awake()) {
                if (upset[i] == 0) { sound.play(Sound.YELP, 1, 1 + 0.12f * i, pan(sim.foxes[i].x)); device.tick(1); for (int k = 0; k < 12; k++) splash(sim.foxes[i].x, sim.foxes[i].y - 14, 0x9fdcff); }
                upset[i] += dt;
            } else upset[i] = 0;
        }
        failed = sim.woken();
        if ((check -= dt) < 0) { check = 0.5f; dry = won < 0 && !sim.bloomed() && sim.dry(level.turns);
            boolean any = false;
            for (int i = 0; i < life.length; i++) {
                boolean bad = won < 0 && sim.wrong(sim.plants[i]) > 12;
                if (bad && !refused[i]) { sound.play(Sound.NO, 0.8f, 1.1f, pan(sim.plants[i].x)); device.tick(0.5f); }
                refused[i] = bad;
                any |= bad;
            }
            refuse = any ? refuse + 0.5f : 0;
            // A bowl full of the wrong water, and nothing moves any more.
            dry |= refuse > 2.5f && sim.still > 200;
        }
        if (won < 0 && !failed && sim.plants.length > 0 && sim.bloomed()) win();
        if (won >= 0) triumph(dt);
        // Once everything lies still the picture of the grid is up to date.
        quiet = sim.still > 200 && held < 0 && closed < 0 || won > 4 ? quiet + 1 : 0;
        if (quiet < 60) bottle.feed(sim);
        white += (0 - white) * Math.min(1, dt * 5);
        bottle.white = white;
        bottle.back = now < 0 ? 0xf6ead0 : LIGHT[now / 6];
        bottle.tint = Save.glass(save.glass, time);
        garden.paint(bottle.paint, sim, time, life, open, now < 0 ? 0 : level.pic, upset, refused, away);
        tubeShown += (sim.dug - tubeShown) * Math.min(1, dt * 7);
    }

    private float pan(float x) { return (x - 72) / 90; }
    private float ranFor, rubFor;

    private void noises(int n, int fell, int ran, int hissed, int crumbled) {
        ranFor += (Math.min(1, ran / (n * 30f)) - ranFor) * 0.2f;
        if (crumbled > 0 && since - lastFall > 0.12f) { lastFall = since; sound.play(Sound.POUR, Math.min(1, 0.3f + crumbled / 40f), 0.9f + rnd.nextFloat() * 0.2f, 0); }
        else if (fell > n * 8 && since - lastFall > 0.22f) { lastFall = since; sound.play(Sound.POUR, Math.min(0.7f, fell / (n * 90f)), 1 + rnd.nextFloat() * 0.25f, 0); }
        if (hissed > 0 && since - lastHiss > 0.5f) { lastHiss = since; sound.play(Sound.HISS, 0.7f, 0.95f + rnd.nextFloat() * 0.1f, 0); }
        for (Sim.Ball q : sim.balls) if (q.knock > 0) {
            float k = Math.min(1, q.knock / 14f);
            q.knock = 0;
            if (k > 0.12f) { sound.play(q.cork ? Sound.CORK : Sound.BUMP, q.cork ? k * 0.5f : k, 1.25f - q.r * 0.03f, pan(q.x)); if (k > 0.4f) device.tick(k * 0.6f); }
        }
    }
    private float lastFall, lastHiss, lastSoak, lastSet;

    // ---- A finished bottle ---------------------------------------------------------------------------------------------------------------------------

    private void win() {
        won = 0;
        sim.safe = true;
        stars = stars(sim.dug);
        hint = -1;
        tray = false;
        if (held >= 0) { held = -1; before = null; }
        if (now < 0) return;
        boolean had = save.shelf(now / 6), all = save.won() == Save.ALL;
        save.flowers[now] = Math.max(save.flowers[now], stars);
        if (!had && save.shelf(now / 6)) {
            prize = Save.PRIZE[now / 6];
            if (prize >= 100) save.glass = prize - 100; else newTool = true;
        }
        end = !all && save.won() == Save.ALL;
        device.save(save.write());
        prizeAt = level.turns ? 2.5f : 2.9f;
        shown = 0;
    }

    private void triumph(float dt) {
        float was = won;
        won += dt;
        // The sand pours back until the picture is whole.
        float from = 1.0f, take = 1.2f;
        if (won > from && closed < 0) { closed = 0; bottle.whole(pic); white = 0.22f; sound.play(Sound.POUR, 0.9f, 0.8f, 0); }
        if (closed >= 0) {
            int to = Math.min(H, (int) ((won - from) / take * H));
            for (; closed < to; closed++) sim.close(sim.down > 0 ? H - 1 - closed : closed, level.top);
            if (closed < H && rnd.nextInt(3) == 0) sound.play(Sound.POUR, 0.3f, 0.9f + rnd.nextFloat() * 0.3f, 0);
        }
        if (now < 0) {
            if (won > 6.5f) { sim = level.build(); renew(); titleAt = -1.5f; }
            return;
        }
        if (!level.turns && was < 2.45f && won >= 2.45f) { sound.play(Sound.CORK, 1, 1, 0); device.tick(1); }
        for (int k = 0; k < stars; k++) if (was < 1.2f + k * 0.28f && won >= 1.2f + k * 0.28f) { shown = k + 1; sound.play(Sound.LEAF, 0.9f, (float) Math.pow(2, new int[]{0, 4, 7}[k] / 12f), 0); device.tick(0.3f); }
        if (prize >= 0 && was < prizeAt && won >= prizeAt) { sound.play(Sound.PRIZE, 1, 1, 0); device.tick(1); }
    }

    // ---- Specks that fly: grains to the tube, petals, drops --------------------------------------------------------------------------------------------

    private static final class Mote { float x, y, vx, vy, t, life, size, turn, vt; int color, kind; }
    private final ArrayList<Mote> motes = new ArrayList<Mote>();

    private Mote mote(int kind, float x, float y, int color, float life, float size) {
        if (motes.size() > 260) motes.remove(0);
        Mote m = new Mote();
        m.kind = kind; m.x = x; m.y = y; m.color = color; m.life = life; m.size = size;
        motes.add(m);
        return m;
    }
    private void petal(Sim.Plant p, int k) { petal(p.hue, p.x, p.y - 17 * p.up, k); }
    private static final int[][] PETAL = {{0xf2536b, 0xffc02e, 0xf59ac4, 0xffffff}, {0xf0355c, 0xffd34d}, {0xffd42a, 0xffffff}, {0xff8f2a, 0xfff0a0}, {0x7ed04a, 0xf2f6a8}, {0x9a4fe0, 0xf0c8ff}};
    private void petal(int hue, float gx, float gy, int k) {
        float x = bottle.px(gx, gy), y = bottle.py(gx, gy), a = k * 0.393f + rnd.nextFloat() * 0.3f, v = (260 + rnd.nextFloat() * 420) * u;
        int[] c = PETAL[hue];
        Mote m = mote(1, x, y, c[k % c.length], 1.2f + rnd.nextFloat() * 0.9f, (0.30f + rnd.nextFloat() * 0.25f) * u);
        m.vx = (float) Math.sin(a) * v; m.vy = -(float) Math.cos(a) * v - 160 * u; m.turn = a; m.vt = rnd.nextFloat() * 8 - 4;
    }
    private void confetti(float x, float y) {
        int[] c = {0xf2536b, 0xffc02e, 0xb566e0, 0xffffff, 0xff7a3c, 0xf59ac4};
        Mote m = mote(1, x, y, c[rnd.nextInt(c.length)], 4.5f, (0.34f + rnd.nextFloat() * 0.3f) * u);
        m.vx = (rnd.nextFloat() - 0.5f) * 300 * u; m.vy = (300 + rnd.nextFloat() * 300) * u; m.turn = rnd.nextFloat() * 6; m.vt = rnd.nextFloat() * 6 - 3;
    }
    private void splash(float gx, float gy, int color) {
        Mote m = mote(2, bottle.px(gx, gy), bottle.py(gx, gy), color, 0.6f, (7 + rnd.nextFloat() * 8) * u);
        m.vx = (rnd.nextFloat() - 0.5f) * 900 * u; m.vy = -(300 + rnd.nextFloat() * 500) * u;
    }
    private int colorAt(float gx, float gy) {
        int x = Math.max(0, Math.min(W * 4 - 1, (int) (gx * 4))), y = Math.max(0, Math.min(H * 4 - 1, (int) (gy * 4))), o = (y * W * 4 + x) * 4;
        return (pic[o] & 255) << 16 | (pic[o + 1] & 255) << 8 | pic[o + 2] & 255;
    }

    private void drift(float dt) {
        for (int i = motes.size() - 1; i >= 0; i--) {
            Mote m = motes.get(i);
            m.t += dt;
            if (m.t >= m.life) { motes.remove(i); continue; }
            m.vy += (m.kind == 1 ? 520 : 1900) * u * dt;
            if (m.kind == 1) { m.vx *= 1 - 1.6f * dt; m.vy *= 1 - 1.6f * dt; }
            m.x += m.vx * dt; m.y += m.vy * dt; m.turn += m.vt * dt;
        }
    }

    // ---- The finger -----------------------------------------------------------------------------------------------------------------------------------------

    private int held = -1;
    private Button pressed;
    private float fx, fy, sx, sy, lastScrape, carried;
    private boolean moved, scraping;

    private boolean digging() { return screen != SHELF && won < 0 && Math.abs(spinTo - spin) < 0.001f && nextScreen < 0; }

    private void down(int id, float x, float y) {
        if (held >= 0) return;
        Button k = hit(x, y);
        if (k != null) { held = id; pressed = k; k.push = 1; return; }
        if (tray) { if (y < trayTop()) { tray = false; sound.play(Sound.TAP, 0.6f, 0.9f, 0); } else tapTray(x, y); return; }
        held = id; pressed = null; moved = false;
        fx = sx = x; fy = sy = y;
        if (screen == SHELF) { glide = 0; return; }
        if (!digging()) { if (won >= 0 && now >= 0) nudge = 1; held = -1; return; }
        before = sim.keep();
        rub(x, y, x, y);
    }

    private void move(int id, float x, float y) {
        if (id != held) return;
        if (pressed != null) return;
        if (screen == SHELF) {
            if (Math.hypot(x - sx, y - sy) > 18 * u) moved = true;
            if (moved) { scroll = clampScroll(scroll - (y - fy)); pull += fy - y; }
            fx = x; fy = y;
            return;
        }
        if (digging()) rub(fx, fy, x, y);
        fx = x; fy = y;
    }

    private void up(int id, float x, float y, boolean gone) {
        if (id != held) return;
        held = -1;
        Button k = pressed;
        pressed = null;
        if (k != null) { if (!gone && hit(x, y) == k) press(k.name); return; }
        if (screen == SHELF) { if (!moved && !gone) tapShelf(x, y); return; }
        if (before != null && scraping) { past.add(before); if (past.size() > 40) past.remove(0); }
        before = null;
        scraping = false;
    }

    private void rub(float x0, float y0, float x1, float y1) {
        int[] hard = {0};
        int tool = now < 0 ? 0 : this.tool, wasDug = sim.dug, melted = sim.melted;
        float a = bottle.gx(x0, y0), c = bottle.gy(x0, y0), d = bottle.gx(x1, y1), e = bottle.gy(x1, y1);
        int got = sim.rub(a, c, d, e, Save.REACH[tool], Save.TAKES[tool], hard);
        if (got > 0 || sim.melted > melted) {
            scraping = true;
            touched = true;
            idle = 0;
            hint = -1;
            rubFor = Math.min(1, rubFor + got / 60f);
            carried += got;
            int color = Save.TAKES[tool] == Sim.SPONGE ? 0x6fc4f0 : Save.TAKES[tool] == Sim.BRUSH ? 0xf0d388 : colorAt(d, e);
            if (now >= 0 && sim.dug > wasDug && tubeShown < best() * level.third) {
                // What is dug runs out of the tube.
                float tx = tubeX(tubeShown);
                Mote m = mote(2, tx, tubeY() + 14 * u, tube[Math.max(0, Math.min(99, 99 - (int) (sim.dug / best() * 100 / level.third)))], 0.6f, (5 + rnd.nextFloat() * 5) * u);
                m.vx = (60 + rnd.nextFloat() * 120) * u; m.vy = 40 * u;
            }
            for (; carried > 26; carried -= 26) {
                float r = Save.REACH[tool] * bottle.cell, gx = x1 + (rnd.nextFloat() - 0.5f) * r, gy = y1 + (rnd.nextFloat() - 0.5f) * r;
                { Mote m = mote(2, gx, gy, Save.TAKES[tool] == Sim.FINGER ? colorAt(bottle.gx(gx, gy), bottle.gy(gx, gy)) : color, 0.5f, (4 + rnd.nextFloat() * 5) * u); m.vx = (rnd.nextFloat() - 0.5f) * 700 * u; m.vy = -(100 + rnd.nextFloat() * 400) * u; }
            }
            if (sim.melted > melted && since - lastCrack > 0.13f) { lastCrack = since; sound.play(Sound.CRACK, 0.6f, 0.9f + rnd.nextFloat() * 0.3f, pan(d)); }
            if (Save.TAKES[tool] == Sim.SPONGE && since - lastCrack > 0.2f) { lastCrack = since; sound.play(Sound.SPONGE, 0.6f, 0.9f + rnd.nextFloat() * 0.2f, pan(d)); }
        }
        else if (tool > 0 && Save.TAKES[tool] != Sim.FINGER && Math.hypot(x1 - x0, y1 - y0) > 2 * u && since - lastIdle > 0.8f) {
            // This tool takes nothing here.
            lastIdle = since;
            for (Button k : buttons) if (k.name.equals("tool")) k.shake = 1;
            sound.play(Sound.NO, 0.4f, 1.2f, 0);
        }
        if (hard[0] != 0 && since - lastScrape > 0.16f && Math.hypot(x1 - x0, y1 - y0) > 2 * u) {
            lastScrape = since;
            sound.play(Sound.BUMP, 0.32f, 1.35f + rnd.nextFloat() * 0.2f, pan(d));
            device.tick(0.25f);
            for (int i = 0; i < 2; i++) { Mote m = mote(2, x1, y1, 0xf0e4d0, 0.35f, (3 + rnd.nextFloat() * 4) * u); m.vx = (rnd.nextFloat() - 0.5f) * 800 * u; m.vy = -rnd.nextFloat() * 500 * u; }
        }
    }
    private float lastCrack, lastIdle;

    // ---- Buttons ---------------------------------------------------------------------------------------------------------------------------------------------

    private static final class Button { String name, icon; float x, y, r, push, show, wobble, shake; boolean big, here; }
    private final ArrayList<Button> buttons = new ArrayList<Button>();

    private void button(String name, String icon, float x, float y, float r, boolean big) {
        Button k = null;
        for (Button q : buttons) if (q.name.equals(name)) k = q;
        if (k == null) { k = new Button(); k.name = name; buttons.add(k); }
        k.icon = icon; k.x = x; k.y = y; k.r = r; k.big = big; k.here = true;
    }
    private Button hit(float x, float y) {
        Button best = null;
        float near = 9e9f;
        for (Button k : buttons) {
            if (!k.here) continue;
            float d = (float) Math.hypot(x - k.x, y - k.y);
            if (d < Math.max(k.r * 1.18f, 66 * u) && d < near) { near = d; best = k; }
        }
        return best;
    }

    private void lay() {
        for (Button k : buttons) k.here = false;
        float low = h - insetBottom - 92 * u, side = Math.max(92 * u, w / 2 - 620 * u);
        if (screen == TITLE) {
            low = h - insetBottom - 140 * u;
            button("play", "play", w / 2, low + 8 * u, 124 * u, true);
            button("shelf", "shelf", w / 2 - 290 * u, low + 10 * u, 78 * u, false);
            button("sound", save.sound ? "sound1" : "sound0", w / 2 + 290 * u, low + 10 * u, 78 * u, false);
        } else if (screen == SHELF) {
            float y = insetTop + 76 * u;
            button("back", "back", 84 * u, y, 60 * u, false);
            button("music", save.music ? "music1" : "music0", w - 84 * u, y, 60 * u, false);
            button("sound", save.sound ? "sound1" : "sound0", w - 218 * u, y, 60 * u, false);
        } else if (screen == PLAY) {
            if (won <= 1.25f) button("back", "shelf", side, insetTop + 76 * u, 60 * u, false);
            if (won < 0) {
                float gap = 150 * u;
                boolean lost = (failed || dry) && !past.isEmpty();
                if (lost) {
                    // Nothing more can be won this way: taking back steps forward.
                    button("undo", "undo", w / 2, low - 22 * u, 112 * u, false);
                    button("again", "again", w / 2 - 260 * u, low, 70 * u, false);
                    if (save.shelf(0)) button("tool", "tool" + tool, w - side, low, 70 * u, false);
                    return;
                }
                button("undo", "undo", side, low, 70 * u, false);
                button("again", "again", side + gap, low, 70 * u, false);
                if (level.turns) button("turn", "turn", w / 2, low, 82 * u, false);
                if (now >= 0 && (now < 12 ? tries + undos / 3 >= 2 || since > 60 : tries + undos / 4 >= 4 || since > 150)) button("hint", "lamp", w - side - gap, low, 70 * u, false);
                if (save.shelf(0)) button("tool", "tool" + tool, w - side, low, 70 * u, false);
            } else if (won > 1.25f) {
                button("next", "play", w / 2, low - 22 * u, 112 * u, true);
                button("again", "again", w / 2 - 260 * u, low, 70 * u, false);
                button("back", "shelf", w / 2 + 260 * u, low, 70 * u, false);
            }
        }
    }

    private void press(String n) {
        sound.play(Sound.TAP, 0.9f, 1, 0);
        device.tick(0.3f);
        if (n.equals("play")) want(PLAY, save.next());
        else if (n.equals("shelf")) want(SHELF, save.next());
        else if (n.equals("back")) leave();
        else if (n.equals("sound")) { save.sound = sound.on = !save.sound; device.save(save.write()); if (save.sound) sound.play(Sound.SIP, 0.8f, 1, 0); }
        else if (n.equals("music")) { save.music = sound.music = !save.music; device.save(save.write()); }
        else if (n.equals("next")) {
            int to = -1;
            for (int i = now + 1; i < Save.ALL && to < 0; i++) if (save.flowers[i] == 0 && save.open(i)) to = i;
            if (to < 0) to = save.won() == Save.ALL ? now + 1 < Save.ALL ? now + 1 : -1 : save.next();
            // A new shelf is worth seeing before its first bottle.
            if (end) want(TITLE, 0);
            else if (to < 0 || prize >= 0) want(SHELF, to < 0 ? now : to); else want(PLAY, to);
        } else if (n.equals("undo")) {
            if (past.isEmpty() || Math.abs(spinTo - spin) > 0.001f) { nudge = 1; sound.play(Sound.NO, 0.5f, 1, 0); return; }
            Sim.Kept k = past.remove(past.size() - 1);
            undos++;
            sim.back(k);
            spin = spinTo = sim.down > 0 ? 0 : (float) Math.PI;
            for (int i = 0; i < upset.length; i++) if (!sim.foxes[i].awake()) upset[i] = 0;
            failed = dry = false;
            white = 0.16f;
            quiet = 0;
            sound.play(Sound.BACK, 0.8f, 1, 0);
        } else if (n.equals("again")) {
            boolean waste = won < 0 && touched;
            if (waste) tries++;
            renew();
            white = 0.3f;
            sound.play(Sound.AGAIN, 0.8f, 1, 0);
        } else if (n.equals("turn")) {
            if (Math.abs(spinTo - spin) > 0.001f) return;
            past.add(sim.keep());
            spinTo = spin + (float) Math.PI;
            labelGone = true;
            touched = true;
            sound.play(Sound.TURN, 0.9f, 1, 0);
        } else if (n.equals("tool")) { tray = !tray; trayAt = 0; newTool = false; }
        else if (n.equals("hint")) { hint = 0; strokes++; }
    }

    private void leave() {
        if (tray) { tray = false; return; }
        if (screen == PLAY) want(SHELF, now);
        else if (screen == SHELF) want(TITLE, 0);
        else device.exit();
    }

    // ---- Tools and glasses ------------------------------------------------------------------------------------------------------------------------------------

    private boolean tray, newTool;
    /** The tool in hand in this bottle. */
    private int tool;
    private float trayAt;
    private final float[] shake = new float[32];
    private float trayTop() { return h - insetBottom - (190 + 830) * u; }
    private float[] spot(int i) {
        int row = i / 5, n = 5, k = i % 5;
        float span = Math.min(w, 1080 * u) - 150 * u;
        return new float[]{w / 2 + (k - (n - 1) / 2f) * span / n, trayTop() + (row == 0 ? 130 : 145 + row * 200) * u, span / n * 0.44f};
    }
    private void tapTray(float x, float y) {
        for (int i = 0; i < 5 + Save.GLASSES; i++) {
            float[] s = spot(i);
            if (Math.abs(x - s[0]) > s[2] * 1.1f || Math.abs(y - s[1]) > 95 * u) continue;
            boolean has = save.has(i < 5 ? i : 100 + i - 5);
            if (!has) { shake[i] = 1; sound.play(Sound.NO, 0.6f, 1, 0); return; }
            if (i < 5) { tool = i; if (Save.TAKES[i] == Sim.FINGER) save.tool = i; } else save.glass = i - 5;
            device.save(save.write());
            sound.play(i < 5 ? Sound.TAP : Sound.GLASS, 0.9f, 1.1f, 0);
            device.tick(0.4f);
            if (i < 5) tray = false;
            return;
        }
    }

    // ---- The shelves ----------------------------------------------------------------------------------------------------------------------------------------------

    private float scroll, glide, pull;
    private float jarW() { return Math.min(w * 0.245f, h * 0.17f); }
    private float jarH() { return jarW() * 272 / 144f; }
    private float pitch() { return jarH() + 178 * u; }
    /** Where the foot of a jar stands, before scrolling. */
    private float jarY(int n) { return insetTop + 190 * u + n / 3 * pitch() + (n / 6 + 1) * 116 * u + jarH(); }
    private float jarX(int n) { return w / 2 + (n % 3 - 1) * Math.min(w * 0.31f, jarW() * 1.5f); }
    private float clampScroll(float s) { return Math.max(0, Math.min(jarY(Save.ALL - 1) + 210 * u - h + insetBottom, s)); }
    private void tapShelf(float x, float y) {
        for (int i = 0; i < Save.ALL; i++) {
            float fy = jarY(i) - scroll;
            if (Math.abs(x - jarX(i)) > jarW() * 0.6f || y > fy + 60 * u || y < fy - jarH() - 20 * u) continue;
            if (y < insetTop + 150 * u) return;
            if (save.open(i)) { sound.play(Sound.GLASS, 0.9f, 1, 0); device.tick(0.3f); want(PLAY, i); }
            else { jarShake = i; jarShakeT = 1; sound.play(Sound.NO, 0.6f, 1, 0); }
            return;
        }
    }
    private int jarShake;
    private float jarShakeT;

    // ---- A frame --------------------------------------------------------------------------------------------------------------------------------------------------------

    private float titleAt = -1.2f;

    public void frame(float dt) {
        time += dt;
        since += dt;
        labelAge += dt;
        idle += dt;
        int n;
        lay();
        synchronized (qx) {
            n = qn;
            qn = 0;
            System.arraycopy(qw, 0, nw, 0, n); System.arraycopy(qi, 0, ni, 0, n); System.arraycopy(qx, 0, nx, 0, n); System.arraycopy(qy, 0, ny, 0, n);
        }
        if (screen != SHELF) place();
        for (int i = 0; i < n; i++) {
            if (nw[i] == 9) { if (nextScreen < 0) leave(); continue; }
            if (nextScreen >= 0 && nw[i] == DOWN) continue;
            if (nw[i] == DOWN) down(ni[i], nx[i], ny[i]);
            else if (nw[i] == MOVE) move(ni[i], nx[i], ny[i]);
            else up(ni[i], nx[i], ny[i], nw[i] == CANCEL);
        }
        if (nextScreen >= 0) {
            cover = Math.min(1, cover + dt * 6.5f);
            if (cover >= 1 && hold++ > 0) { int s = nextScreen; nextScreen = -1; hold = 0; enter(s, nextBottle); lay(); }
        } else cover = Math.max(0, cover - Math.min(dt, 0.034f) * 4.5f);
        nudge = Math.max(0, nudge - dt * 2.2f);
        rubFor = Math.max(0, rubFor - dt * 5);
        ranFor *= 1 - Math.min(1, dt * 2);
        trayAt = Math.min(1, trayAt + dt * 6);
        jarShakeT = Math.max(0, jarShakeT - dt * 2.5f);
        for (int i = 0; i < shake.length; i++) shake[i] = Math.max(0, shake[i] - dt * 2.5f);
        if (hint >= 0) { hint += dt; if (hint > 9) hint = -1; }
        sound.flow(screen == SHELF ? 0 : ranFor, rubFor);
        if (screen == TITLE) demo(dt);
        if (screen == SHELF) {
            if (held >= 0) { glide += (pull / Math.max(dt, 0.004f) - glide) * 0.35f; pull = 0; }
            else { scroll = clampScroll(scroll + glide * dt); glide *= Math.max(0, 1 - 3.2f * dt); pull = 0; }
        } else live(dt);
        drift(dt);
        gl.into(-1, 0, 0);
        gl.clear(0.2f, 0.12f, 0.08f, 1);
        if (screen == SHELF) shelves(); else scene();
        top(dt);
        if (cover > 0) { b.ink(0x2c1710, cover); solid(0, 0, w, h); flush(desk); }
    }
    private final int[] nw = new int[512], ni = new int[512];
    private final float[] nx = new float[512], ny = new float[512];
    private int hold;

    /** On the title the bottle digs itself after a while, which shows the whole game. */
    private void demo(float dt) {
        if (held >= 0) { titleAt = -4; return; }
        titleAt += dt;
        if (won >= 0 || titleAt < 0) return;
        if (sim.dry(false)) { renew(); titleAt = -1; return; }
        float[] p = path(0, titleAt * 74), q = path(0, (titleAt - dt) * 74);
        if (p == null || q == null) return;
        sim.rub(q[0], q[1], p[0], p[1], 6, null);
    }

    /** What the n-th press of the lamp shows: rubs from, up to, and 1 if the bottle is to be turned. Rubs side by side, for a stone's wide shaft, come together. */
    private int[] step(int n) {
        int from = 0, rubs = 0, steps = 0;
        String[] before = null;
        boolean wait = false;
        for (String[] a : level.answer) {
            if (a[0].equals("turn")) {
                if (steps == n) return new int[]{from, rubs, 0};
                if (++steps == n) return new int[]{rubs, rubs, 1};
                before = null;
                from = rubs;
            }
            else if (a[0].equals("settle")) wait = true;
            else if (a[0].equals("rub")) {
                boolean beside = before != null && Math.hypot(Float.parseFloat(a[1]) - Float.parseFloat(before[1]), Float.parseFloat(a[2]) - Float.parseFloat(before[2])) < 9;
                // The same rub once more, for a second helping of sand, is not a step of its own.
                if (wait) { beside = java.util.Arrays.equals(a, before); wait = false; }
                if (!beside) { if (steps == n) return new int[]{from, rubs, 0}; steps++; from = rubs; }
                rubs++;
                before = a;
            }
        }
        return new int[]{from, rubs, 0};
    }

    /** The point that lies this many cells along the k-th rub of the answer; null past its end. */
    private float[] path(int k, float far) {
        int n = 0;
        for (String[] a : level.answer) {
            if (!a[0].equals("rub") || n++ < k) continue;
            float x = Float.parseFloat(a[1]), y = Float.parseFloat(a[2]);
            if (far <= 0) return new float[]{x, y};
            for (int i = 3; i + 1 < a.length; i += 2) {
                float tx = Float.parseFloat(a[i]), ty = Float.parseFloat(a[i + 1]), d = (float) Math.hypot(tx - x, ty - y);
                if (far <= d) return new float[]{x + (tx - x) * far / d, y + (ty - y) * far / d};
                far -= d; x = tx; y = ty;
            }
            return null;
        }
        return null;
    }

    // ---- Drawing helpers --------------------------------------------------------------------------------------------------------------------------------------------------

    private void flush(Parts p) { flush(b, p.texture); }
    private void flush(Batch q, int texture) {
        if (q.n == 0) return;
        gl.use(picture);
        gl.set4(uSize, 2f / w, 2f / h, 1, 0);
        gl.bind(0, texture);
        q.draw(gl);
    }
    private void solid(float x0, float y0, float x1, float y1) { solid(b, x0, y0, x1, y1); }
    private void solid(Batch q, float x0, float y0, float x1, float y1) {
        float[] f = desk.get("dot");
        float a = (f[0] + f[2]) / 2, c = (f[1] + f[3]) / 2;
        q.box(x0, y0, x1, y1, a, c, a, c);
    }
    private void back(int shelf, float mix, int other) {
        int a = WALL[shelf], c = WALL[other];
        float[] t = new float[3];
        for (int i = 0; i < 3; i++) t[i] = ((a >> 16 - i * 8 & 255) * (1 - mix) + (c >> 16 - i * 8 & 255) * mix) / 255f * 1.10f;
        gl.use(plaster);
        gl.set4(pSize, 2f / w, 2f / h, 1, 0);
        gl.set4(pTint, t[0], t[1], t[2], 0);
        gl.set4(pTime, time, 0, 0, 0);
        gl.bind(0, wall);
        gl.bind(1, leaf);
        float k = h / w * 0.46f, v = screen == SHELF ? scroll / h * 0.6f : 0;
        b.box(0, 0, w, h, 0, v, 1, v + k * 1.0f);
        b.draw(gl);
    }
    private void plank(float y, float high) {
        float[] f = desk.get("plank");
        b.ink(0xffffff, 1);
        b.box(0, y, w, y + high, f[0], f[1], f[2], f[3]);
    }
    private static float ease(float t) { t = Math.max(0, Math.min(1, t)); return t * t * (3 - 2 * t); }
    private static float pop(float t) { if (t <= 0) return 0; if (t >= 1) return 1; float s = t - 1; return 1 + 2.7f * s * s * s + 1.7f * s * s; }

    // ---- Title and play --------------------------------------------------------------------------------------------------------------------------------------------------------

    private void scene() {
        back(now < 0 ? 0 : now / 6, 0, 0);
        plank(floor - 26 * u, h - floor + 40 * u);
        // The bottle's shadow, on the wood and on the wall.
        float half = 72 * base;
        b.ink(0x1c0c06, 0.55f * (1 - Math.abs((float) Math.sin(spin))));
        float[] f = desk.get("shade");
        b.box(w / 2 - half * 1.12f, floor - 30 * u, w / 2 + half * 1.2f, floor + 34 * u, f[0], f[1], f[2], f[3]);
        flush(desk);
        cork(true);
        bottle.draw(sim, time, (int) w, (int) h);
        cork(false);
        if (screen == PLAY && !level.turns || now >= 0) label();
        fly();
        if (now >= 0) tubeAndFlowers();
        guide();
        if (now < 0) garland();
        if (tray) board();
    }

    /** On the title one flower stands for every shelf, in bloom once the shelf is finished; all of them, and petals fall. */
    private void garland() {
        int n = 0;
        float wide = Math.min(w * 0.92f, 1100 * u);
        for (int i = 0; i < Save.SHELVES; i++) {
            boolean lit = save.shelf(i);
            if (lit) n++;
            int row = i % 2;
            bloom(w / 2 + (i - (Save.SHELVES - 1) / 2f) * wide / Save.SHELVES, floor + (row == 0 ? -4 : 20) * u, (lit ? 0.30f + 0.012f * (float) Math.sin(time * 2 + i) : 0.30f) * u, lit ? 1 : 0, i);
        }
        flush(b2, parts.texture);
        if (n == Save.SHELVES && rnd.nextInt(14) == 0) confetti(rnd.nextFloat() * w, -20 * u);
    }

    /** What a won tool does, shown in a round of sand: how wide its groove is, and what it takes. */
    private void show(int tool, float x, float y, float r, float t) {
        float far = (t * 0.55f) % 1.4f, reach = Save.REACH[tool] * 0.040f * r;
        int takes = Save.TAKES[tool];
        b.ink(0xfbe6b8, 1); desk.put(b, "dot", x, y, r * 1.74f / 32, 0);
        b.ink(0xe8963f, 1); desk.put(b, "dot", x, y, r * 1.60f / 32, 0);
        for (int i = 0; i < 90; i++) {
            float a = i * 2.4f, q = (float) Math.sqrt(i / 90f) * r * 0.76f;
            b.ink(i % 3 == 0 ? 0xc9652f : 0xf3b45a, 1); desk.put(b, "dot", x + (float) Math.cos(a) * q, y + (float) Math.sin(a) * q, r * 0.035f / 16, 0);
        }
        int all = 40, done = (int) (all * Math.min(1, far));
        float x0 = x - r * 0.56f, step = r * 1.12f / all;
        for (int k = 0; k < 2; k++) for (int i = 0; i <= all; i++) {
            boolean open = i <= done;
            if (k == 0 && takes == Sim.FINGER && !open) continue;
            // First what lies there, then what the tool has taken away.
            if (k == 0) b.ink(takes == Sim.SPONGE ? 0x1ea0ee : takes == Sim.BRUSH ? 0xf4dc98 : 0x8c3420, 1); else if (open) b.ink(0xfbf0d8, 1); else continue;
            float g = k == 0 ? reach * (takes == Sim.FINGER ? 1.12f : 1) : reach * (takes == Sim.FINGER ? 0.92f : 1.04f);
            desk.put(b, "dot", x0 + i * step, y, g * 2 / 32, 0);
        }
        if (takes == Sim.BRUSH) for (int i = done + 2; i <= all; i++) { b.ink(i % 2 == 0 ? 0xd8a860 : 0xfff2cc, 1); desk.put(b, "dot", x0 + i * step, y + (i * 7 % 11 - 5) * reach * 0.15f, r * 0.05f / 16, 0); }
        float tx = x0 + done * step;
        b.ink(0xffffff, 1);
        desk.put(b, "disc", tx, y + r * 0.34f, r * 0.80f / 174, 0);
        desk.put(b, "tool" + tool, tx, y + r * 0.34f, r * 0.56f / 120, 0);
    }

    /** The stopper falls into the neck when the picture is whole. */
    private void cork(boolean behind) {
        if (now < 0 || level.turns || won < 2.1f) return;
        float t = Math.min(1, (won - 2.1f) / 0.35f), y = (t * t - 1) * 420 * u, neck = dig.sim.Shape.half(level.kind)[8] * bottle.cell;
        float[] f = desk.get("stopper");
        float wide = neck * 0.985f, foot = bottle.py(72, 21) + y, high = 15 * bottle.cell + 40 * u;
        float bounce = t >= 1 ? (float) (Math.exp(-(won - 2.45f) * 9) * Math.sin((won - 2.45f) * 40)) * 5 * u : 0;
        if (!behind) return;
        b.ink(0xffffff, 1);
        b.box(w / 2 - wide * 1.05f, foot - high + bounce, w / 2 + wide * 1.05f, foot + bounce, f[0], f[1], f[2], f[3]);
        flush(desk);
    }

    private void label() {
        if (level.words.isEmpty() || won >= 0) return;
        if (!labelGone && touched && labelAge > 4.5f && sim.plants[0].had > 0) labelGone = true;
        float out = labelGone ? ease((labelAge - gone) * 2.5f) : 0;
        if (!labelGone) gone = labelAge;
        if (out >= 1) return;
        float in = pop((labelAge - 0.35f) * 2.6f);
        if (in <= 0) return;
        float[] f = desk.get("label"), t = desk.get("word" + level.words);
        float k = Math.min(1, 560f / t[4]), wide = t[4] * k + 90, x = w / 2, swing = (float) Math.sin(time * 1.6f) * 0.012f;
        float s = 1.12f * u * in, y = level.turns ? insetTop + 215 * u : bottle.py(72, 33);
        b.ink(0x1c0c06, 0.35f * (1 - out));
        b.spun(x + 5 * u, y + 9 * u, wide / 2 * s, 66 * s, swing, f[0], f[1], f[2], f[3]);
        b.ink(0xffffff, 1 - out);
        b.spun(x, y, wide / 2 * s, 66 * s, swing, f[0], f[1], f[2], f[3]);
        desk.put(b, "word" + level.words, x, y + 4 * s, k * s, swing);
        flush(desk);
    }
    private float gone;

    private float tubeLeft() { return Math.max(92 * u, w / 2 - 620 * u) + 92 * u; }
    private float tubeWide() { return Math.min(w - tubeLeft() - 60 * u, 900 * u); }
    private float tubeY() { return insetTop + 80 * u; }
    private float tubeX(float dug) { return tubeLeft() + tubeWide() * (0.02f + 0.96f * (1 - Math.min(1, dug / (best() * level.third)))); }

    private void tubeAndFlowers() {
        float x0 = tubeLeft(), wide = tubeWide(), y = tubeY(), hh = 27 * u, away = won < 0 ? 0 : ease((won - 2.0f) * 3);
        b.ink(0xffffff, 1);
        float[] f = desk.get("tubeback");
        b.box(x0, y - hh, x0 + wide, y + hh, f[0], f[1], f[2], f[3]);
        // The dug sand, in the colours it had.
        float x1 = tubeX(tubeShown), start = x0 + wide * 0.02f, one = wide * 0.96f / 100;
        for (int i = 0; i < 100 && start + i * one < x1; i++) {
            float a = start + i * one, c = Math.min(x1, a + one), edge = Math.min(1, Math.min(i + 1.2f, 100.2f - i) / 3.2f), tall = hh * 0.80f * (float) Math.sqrt(edge);
            for (int k = 0; k < 5; k++) {
                int q = i * 5 + k, shade = 86 + q * 7919 % 29;
                int col = tube[i], r = Math.min(255, (col >> 16 & 255) * shade / 96), g = Math.min(255, (col >> 8 & 255) * shade / 96), bl = Math.min(255, (col & 255) * shade / 96);
                b.ink(r << 16 | g << 8 | bl, 1);
                solid(a, y - tall + k * tall * 0.4f, c + 0.5f, y - tall + (k + 1) * tall * 0.4f);
            }
        }
        b.ink(0xffffff, 1);
        f = desk.get("tube");
        b.box(x0, y - hh, x0 + wide, y + hh, f[0], f[1], f[2], f[3]);
        // Afterwards it stays, and what was dug beyond the mark of the first lost flower blinks: that much less was possible.
        if (won > 1.2f && stars < 3) {
            float to = tubeX(best() * (stars == 2 ? 1 : level.second));
            b.ink(0xe0452e, (0.45f + 0.35f * (float) Math.sin(time * 5)) * away);
            solid(Math.max(x1, start), y - hh * 0.45f, to, y + hh * 0.45f);
        }
        flush(desk);
        int have = won >= 0 ? stars : stars(sim.dug);
        for (int k = 0; k < 3; k++) {
            float at = tubeX(best() * (k == 0 ? level.third * 0.97f : k == 1 ? level.second : 1)), fy = y - 16 * u, size = (0.40f + 0.07f * away) * u;
            boolean lit = k < have;
            keepFlower[k] += ((lit ? 1 : 0) - keepFlower[k]) * 0.14f;
            float o = keepFlower[k], beat = won >= 1.2f + k * 0.28f && lit ? 1 + 0.55f * Math.max(0, 1 - (won - 1.2f - k * 0.28f) * 2.4f) : 1;
            bloom(at, fy, size * beat, o, k);
        }
        flush(b2, parts.texture);
    }
    private final float[] keepFlower = {1, 1, 1};
    private static final int[][] FLOWER = {{0xf2536b, 0xc92f55, 0xffd34d}, {0xffc02e, 0xf08a1e, 0x7a3418}, {0xb566e0, 0x7f3cb4, 0xffd34d}};

    /** A small flower as a mark; o 0: withered. */
    private void bloom(float x, float y, float k, float o, int kind) {
        int[] c = FLOWER[kind % 3];
        for (int i = 0; i < 7; i++) {
            float a = (float) (i * Math.PI * 2 / 7), r = 58 * k * (0.45f + 0.55f * o);
            b2.ink(0x3a1e26, 0.9f);
            parts.put(b2, "petal0", x + (float) Math.sin(a) * r, y - (float) Math.cos(a) * r, k * (0.55f + 0.65f * o) * 1.16f, k * (0.6f + 0.45f * o) * 1.12f, a);
        }
        for (int i = 0; i < 7; i++) {
            float a = (float) (i * Math.PI * 2 / 7), r = 58 * k * (0.45f + 0.55f * o);
            b2.ink(mix(0xb09a78, i % 2 == 0 ? c[0] : mix(c[0], c[1], 0.4f), o), 1);
            parts.put(b2, "petal0", x + (float) Math.sin(a) * r, y - (float) Math.cos(a) * r, k * (0.5f + 0.6f * o), k * (0.55f + 0.45f * o), a);
        }
        b2.ink(mix(0x7a6448, c[2], o), 1);
        parts.put(b2, "disc", x, y, k * 0.6f, 0);
    }
    private static int mix(int a, int c, float t) {
        int o = 0;
        for (int s = 0; s <= 16; s += 8) o |= Math.round((a >> s & 255) + ((c >> s & 255) - (a >> s & 255)) * t) << s;
        return o;
    }

    private void fly() {
        for (Mote m : motes) {
            float t = m.t / m.life;
            if (m.kind == 1) {
                b2.ink(m.color, Math.min(1, (1 - t) * 3));
                parts.put(b2, "petal0", m.x, m.y, m.size, m.size * (0.4f + 0.6f * Math.abs((float) Math.sin(m.turn * 1.7f))), m.turn);
            } else { b.ink(m.color, Math.min(1, (1 - t) * 3)); desk.put(b, "dot", m.x, m.y, m.size / 14, 0); }
        }
        flush(desk);
        flush(b2, parts.texture);
    }

    /** The hand that shows the first rub, and the dots that show the way when asked. */
    private void guide() {
        if (now == 0 && !touched && won < 0 || now < 0 && titleAt >= 0 && won < 0 && held < 0 && !sim.plants[0].full()) {
            float t = now == 0 ? (since - 0.8f) % 3f : titleAt, len = now == 0 ? 74 : 74;
            float[] p = t < 0 ? null : path(0, now == 0 ? ease(t / 1.4f) * 34 : t * len);
            if (now == 0 && t >= 0 && p == null) p = path(0, 33.9f);
            if (p != null) {
                float a = now == 0 ? Math.min(1, Math.min(t * 4, (3 - t) * 2.2f)) : Math.min(1, t * 4), x = bottle.px(p[0], p[1]), y = bottle.py(p[0], p[1]);
                if (now == 0) for (int i = 0; i < 9; i++) { float[] q = path(0, ease((t - i * 0.05f) / 1.4f) * 34); if (q == null) continue; b.ink(0xfff6dc, a * 0.5f * (1 - i / 9f)); desk.put(b, "glow", bottle.px(q[0], q[1]), bottle.py(q[0], q[1]), 1.15f * u, 0); }
                b.ink(0xffffff, a);
                desk.put(b, "hand", x + 12 * u, y + 74 * u, 0.95f * u, -0.12f);
            }
        }
        if (hint >= 0) {
            float a = Math.min(1, Math.min(hint * 3, (9 - hint) * 2));
            int[] step = step(strokes);
            for (int k = 0; k < step[1]; k++) {
                // The newest rub draws itself; the ones before it lie there already.
                float shown = k < step[0] ? 9999 : hint * 90;
                for (float len = 0; len < Math.min(shown, 700); len += 9) {
                    float[] p = path(k, len);
                    if (p == null) break;
                    float beat = 0.75f + 0.25f * (float) Math.sin(time * 5 - len * 0.12f), size = k < step[0] ? 0.75f : 1;
                    b.ink(0x3a1e26, a * 0.75f * size); desk.put(b, "dot", bottle.px(p[0], p[1]), bottle.py(p[0], p[1]), 1.05f * u * beat * size, 0);
                    b.ink(0xfff2c4, a * size); desk.put(b, "dot", bottle.px(p[0], p[1]), bottle.py(p[0], p[1]), 0.72f * u * beat * size, 0);
                }
            }
            // A hand goes along the newest rub, over and over, so that it is plain where to begin.
            if (step[2] == 0 && step[1] > step[0]) {
                float len = 0;
                while (len < 700 && path(step[0], len) != null) len += 9;
                float[] p = path(step[0], Math.max(0, len - 9) * ease(Math.min(1, hint * 90 / len % 1.35f)));
                if (p != null) { b.ink(0xffffff, a); desk.put(b, "hand", bottle.px(p[0], p[1]) + 12 * u, bottle.py(p[0], p[1]) + 74 * u, 0.95f * u, -0.12f); }
            }
        }
        flush(desk);
    }

    private void board() {
        float top = trayTop() + (1 - ease(trayAt)) * 260 * u, d = top - trayTop();
        b.ink(0x1c0c06, 0.45f * ease(trayAt)); solid(0, 0, w, h);
        plank(top, h - top + 10);
        for (int i = 0; i < 5 + Save.GLASSES; i++) {
            float[] s = spot(i);
            boolean has = save.has(i < 5 ? i : 95 + i), on = i < 5 ? tool == i : save.glass == i - 5;
            float x = s[0] + (float) Math.sin(shake[i] * 22) * shake[i] * 10 * u, y = s[1] + d, r = Math.min(s[2], 84 * u);
            if (on) { b.ink(0xffe9a8, 0.9f); desk.put(b, "glow", x, y, r * 2.9f / 128, 0); b.ink(0xfff0c0, 1); desk.put(b, "dot", x, y, r * 2.22f / 32, 0); }
            if (i < 5) {
                b.ink(has ? 0xffffff : 0x9a8068, has ? 1 : 0.7f);
                desk.put(b, "disc", x, y, r * 2 / 174, 0);
                b.ink(0xffffff, has ? 1 : 0.35f);
                desk.put(b, "tool" + i, x, y, r * 1.30f / 120, 0);
                // How wide it digs, and what it takes.
                float g = Save.REACH[i] * 1.9f * u, gy = y + r + 22 * u;
                b.ink(Save.TAKES[i] == Sim.SPONGE ? 0x1ea0ee : Save.TAKES[i] == Sim.BRUSH ? 0xf4dc98 : 0xfbe6b8, has ? 1 : 0.35f);
                for (int k = -6; k <= 6; k++) desk.put(b, "dot", x + k * 6 * u, gy, g * 2 / 32, 0);
            } else {
                flush(desk);
                int kind = (i - 5) * 3 % Shape.KINDS;
                float jw = r * 0.98f;
                if (has) for (int k = 0; k < 4; k++) jar(x, y + r, jw, 0, kind, 0, Save.glass(i - 5, time), true, 1);
                else for (int k = 0; k < 3; k++) jar(x, y + r, jw, 0, kind, 0, 0xc4a684, true, 0.9f);
            }
            if (!has) { float q = r * 0.62f; b.ink(0xffffff, 1); desk.put(b, "disc", x, y + r * 0.1f, q * 1.9f / 174, 0); desk.put(b, "idea" + Save.where(i < 5 ? i : 95 + i), x, y + r * 0.1f, q * 1.2f / 130, 0); }
        }
        flush(desk);
    }

    // ---- What lies on top of everything ----------------------------------------------------------------------------------------------------------------------------------------------

    private void top(float dt) {
        if (screen == PLAY && end && won > 1.5f) {
            if (won < 9 && rnd.nextFloat() < dt * 26) confetti(rnd.nextFloat() * w, -20 * u);
            fly();
        }
        if (screen == PLAY && prize >= 0 && won > prizeAt) {
            float t = won - prizeAt, k = pop(t * 2.6f), x = w / 2, y = h * 0.46f, r = 190 * u * k;
            b.ink(0x2c1710, 0.55f * ease(t * 3)); solid(0, 0, w, h);
            b.ink(0xffe9a8, 0.8f); desk.put(b, "rays", x, y, r * 5.2f / 420, time * 0.35f);
            b.ink(0xffffff, 1); desk.put(b, "disc2", x, y, r * 2 / 284, 0);
            if (prize < 100) show(prize, x, y, r, t);
            else {
                flush(desk);
                float jw = r * 0.80f;
                jar(x, y + jw * 0.95f, jw, now, level.kind, 0, Save.glass(prize - 100, time), false, 1);
            }
            flush(desk);
        }
        for (Button k : buttons) {
            k.show += ((k.here ? 1 : 0) - k.show) * Math.min(1, dt * 14);
            if (k.show < 0.02f) continue;
            boolean call = k.name.equals("undo") && (failed || dry || refuse > 2.5f) && !past.isEmpty() && won < 0 || k.name.equals("again") && (failed || dry) && past.isEmpty() || k.name.equals("next") && won > 2.6f || k.name.equals("play") && screen == TITLE
                || k.name.equals("turn") && (!labelGone && !level.words.isEmpty() || hint >= 0 && step(strokes)[2] == 1) || k.name.equals("tool") && newTool || k.name.equals("hint") && hint < 0 && k.wobble < 4;
            k.wobble += dt;
            k.shake = Math.max(0, k.shake - dt * 2.2f);
            boolean dim = k.name.equals("undo") && past.isEmpty();
            float press = pressed == k ? 1 : 0;
            k.push += (press - k.push) * Math.min(1, dt * 22);
            float s = k.show * (1 - 0.10f * k.push) * (call ? 1 + 0.07f * (float) Math.sin(time * 7) : 1), x = k.x + (dim ? (float) Math.sin(nudge * 20) * nudge * 9 * u : (float) Math.sin(k.shake * 22) * k.shake * 11 * u), y = k.y + 3 * u * k.push;
            if (call) { b.ink(0xfff0b8, 0.85f); desk.put(b, "glow", x, y, k.r * 3.6f / 128 * s, 0); }
            b.ink(dim ? 0xd8c4a8 : 0xffffff, dim ? 0.75f * k.show : k.show);
            desk.put(b, k.big ? "disc2" : "disc", x, y, k.r * 2 / (k.big ? 284f : 174f) * s, 0);
            b.ink(0xffffff, dim ? 0.45f : k.show);
            desk.put(b, k.icon, x, y - 2 * u, k.r * 1.36f / 120 * s, 0);
        }
        flush(desk);
    }

    // ---- The shelves, drawn ----------------------------------------------------------------------------------------------------------------------------------------------------------------

    /** A small bottle: its sand, dry how far the colours are missing; its glass. */
    private void jar(float x, float foot, float wide, int n, int kind, float dry, int tint, boolean empty, float a) {
        float high = wide * 272 / 144f, x0 = x - wide / 2, y0 = foot - high * 268 / 272f, k = 1f / 12, v = 12f / Save.ALL;
        if (!empty) {
            gl.use(grainy);
            gl.set4(gSize, 2f / w, 2f / h, 1, 0);
            float g = Math.max(1.4f, 1.9f * u);
            gl.set4(gGrain, g, k / wide, v / high, dry);
            gl.bind(0, jars);
            gl.bind(1, noise);
            b.ink(0xffffff, a);
            b.box(x0, y0, x0 + wide, y0 + high, n % 12 * k, n / 12 * v, (n % 12 + 1) * k, (n / 12 + 1) * v);
            b.draw(gl);
        }
        gl.use(picture);
        gl.set4(uSize, 2f / w, 2f / h, 1, 0);
        gl.bind(0, glass);
        b.ink(tint, a);
        b.box(x0, y0, x0 + wide, y0 + high, kind / (float) Shape.KINDS, 0, (kind + 1) / (float) Shape.KINDS, 1);
        b.draw(gl);
    }

    private void shelves() {
        float at = Math.max(0, Math.min(Save.SHELVES - 1.001f, (scroll + h * 0.45f - insetTop - 306 * u) / (2 * pitch() + 116 * u) - 0.5f));
        int s0 = (int) at;
        back(s0, ease((at - s0 - 0.3f) / 0.4f), s0 + 1);
        float jw = jarW(), jh = jarH();
        int next = save.next();
        for (int r = 0; r < Save.ALL / 3; r++) {
            float y = jarY(r * 3) - scroll;
            if (y < -150 * u || y - jh > h + 60 * u) continue;
            plank(y - 14 * u, 118 * u);
            b.ink(0x1c0c06, 0.30f);
            float[] f = desk.get("shade");
            b.box(-w * 0.1f, y + 84 * u, w * 1.1f, y + 150 * u, f[0], (f[1] + f[3]) / 2, f[2], f[3]);
            for (int i = r * 3; i < r * 3 + 3; i++) {
                b.ink(0x1c0c06, 0.5f);
                b.box(jarX(i) - jw * 0.56f, y - 14 * u, jarX(i) + jw * 0.62f, y + 14 * u, f[0], f[1], f[2], f[3]);
                if (i == next) { b.ink(0xfff2c0, 0.75f + 0.25f * (float) Math.sin(time * 3)); desk.put(b, "glow", jarX(i), y - jh * 0.45f, jh * 1.75f / 128, 0); }
            }
            flush(desk);
            for (int i = r * 3; i < r * 3 + 3; i++) {
                Level l = levels.get(i);
                boolean done = save.flowers[i] > 0, can = save.open(i);
                float x = jarX(i) + (i == jarShake ? (float) Math.sin(jarShakeT * 22) * jarShakeT * 9 * u : 0);
                if (done && !l.turns) {
                    float neck = Shape.half(l.kind)[8] / 144f * jw;
                    float[] q = desk.get("stopper");
                    float hi = neck * 2 * q[5] / q[4] * 0.72f, foot = y - jh * 246 / 272f;
                    b.ink(0xffffff, 1);
                    b.box(x - neck * 1.05f, foot - hi, x + neck * 1.05f, foot, q[0], q[1], q[2], q[3]);
                    flush(desk);
                }
                jar(x, y, jw, i, l.kind, done ? 0 : can ? 0.55f : 1, done ? Save.glass(save.glass, time) : 0xffffff, !done && !can, done || can ? 1 : 0.8f);
                if (can && !done) { b.ink(0xffffff, 1); float q = jw * (i == next ? 0.27f + 0.012f * (float) Math.sin(time * 4) : 0.2f); desk.put(b, "disc", x, y - jh * 0.42f, q * 2 / 174, 0); desk.put(b, "play", x + q * 0.05f, y - jh * 0.42f, q * 1.25f / 120, 0); flush(desk); }
                if (done) for (int k = 0; k < 3; k++) bloom(x + (k - 1) * 58 * u, y + 62 * u, 0.215f * u, k < save.flowers[i] ? 1 : 0, k);
            }
            // The first plank of a shelf carries what is new there; the second what is won.
            float cx = w / 2, cy = y + 60 * u;
            if (r % 2 == 0) card(jarX(0) - jw * 0.0f, cy, r / 2, !save.open(r * 3));
            else if (!save.shelf(r / 2)) gift(jarX(2), cy, Save.PRIZE[r / 2]);
            flush(desk);
            flush(b2, parts.texture);
        }
        // The beam on top.
        plank(-60 * u, insetTop + 212 * u);
        float[] f = desk.get("shade");
        b.ink(0x1c0c06, 0.4f);
        b.box(-w * 0.1f, insetTop + 138 * u, w * 1.1f, insetTop + 178 * u, f[0], (f[1] + f[3]) / 2, f[2], f[3]);
        float x = w / 2 - 190 * u, y = insetTop + 78 * u;
        flush(desk);
        bloom(x, y, 0.36f * u, 1, 0);
        flush(b2, parts.texture);
        x = number(save.all(), x + 62 * u, y, 0.80f * u);
        float[] of = desk.get("of");
        b.ink(0xffffff, 1);
        desk.put(b, "of", x + (8 + of[4] / 2 * 0.62f) * u, y + 7 * u, 0.62f * u, 0);
        flush(desk);
    }

    private void card(float x, float y, int idea, boolean faint) {
        // Hangs above the first bottle of the shelf, on the wall.
        float cy = y - 60 * u - jarH() - 74 * u;
        float[] f = desk.get("disc");
        b.ink(0xffffff, 1);
        desk.put(b, "disc", w / 2, cy, 108 * u / 174, 0);
        desk.put(b, "idea" + idea, w / 2, cy, 66 * u / 130, 0);
    }
    private void gift(float x, float y, int prize) {
        x = Math.min(x + jarW() * 0.72f, w - 58 * u);
        float s = 1 + 0.03f * (float) Math.sin(time * 2.4f);
        b.ink(0xffe9a8, 0.75f);
        desk.put(b, "glow", x, y, 190 * u / 128, 0);
        b.ink(0xffffff, 1);
        desk.put(b, "disc", x, y, 104 * u / 174 * s, 0);
        if (prize < 100) desk.put(b, "tool" + prize, x, y, 74 * u / 120 * s, 0);
        else { desk.put(b, "jar", x, y, 74 * u / 120 * s, 0); b.ink(Save.glass(prize - 100, time), 1); desk.put(b, "dot", x + 3 * u, y + 14 * u, 30 * u / 32, 0); }
    }
    private float number(int n, float x, float y, float k) {
        String s = Integer.toString(n);
        for (int i = 0; i < s.length(); i++) {
            float[] f = desk.get("d" + s.charAt(i));
            b.ink(0xffffff, 1);
            desk.put(b, "d" + s.charAt(i), x + f[4] / 2 * k, y, k, 0);
            x += (f[4] - 6) * k;
        }
        return x;
    }
}
