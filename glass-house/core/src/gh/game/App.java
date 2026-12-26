package gh.game;

import gh.audio.Sound;
import gh.gfx.*;
import gh.gfx.World.Cut;
import gh.sim.Ice;

/** The whole game: screens, touch, and what is drawn each frame. */
public final class App {
    public static final int DOWN = 0, MOVE = 1, UP = 2, CANCEL = 3;
    private static final int HOME = 0, MAP = 1, ROSE = 2, GEAR = 3, PLAY = 4, COACH = 5;

    final Platform files;
    final World world;
    final Ui ui;
    final Kit kit;
    final Save save;
    public final Sound sound = new Sound();
    int width = 1080, height = 2340;
    private float insetTop, insetBottom;
    private Gl gl;
    private int screen = HOME;
    Play play;
    private float t, time;
    /** Checks run without threads. */
    public boolean wait;

    // Touches come from another thread and are handled at the start of the next frame.
    private static final int Q = 512;
    private final float[] qx = new float[Q], qy = new float[Q];
    private final double[] qt = new double[Q];
    private final int[] qk = new int[Q], qi = new int[Q];
    private int head, tail;

    private int page;
    private float scroll, glide;
    private int finger = -1;
    private float downX, downY, px, py, drag;
    private int held = -1;
    private float fade = 1;
    private Runnable after;

    public App(Platform p) {
        files = p;
        world = new World(p);
        ui = new Ui(new Ui.Font(p.file("font.bin")));
        kit = new Kit(ui, world);
        save = Save.read(p.load());
        for (int i = 0; i < Sound.FILES.length; i++) sound.recording(i, p.file("sounds/" + Sound.FILES[i] + ".wav"));
        sound.on(save.sound, save.music);
        int n = save.next();
        page = n < 0 ? 5 : Math.min(5, n / 4);
        scroll = page;
        if (!save.taught) go(PLAY, new Play(this, Play.LESSON, 0));
    }

    public void created(Gl g) {
        gl = g;
        ui.lost();
        world.created(g);
        kit.created();
    }

    public void resized(int w, int h) { width = w; height = h; }
    public void insets(float top, float bottom) { insetTop = top; insetBottom = bottom; }
    public void background() { sound.quiet(true); }
    public void foreground() { sound.quiet(false); }

    public synchronized void touch(int kind, int id, float x, float y, double when) {
        int n = (head + 1) % Q;
        if (n == tail) return;
        qk[head] = kind; qi[head] = id; qx[head] = x; qy[head] = y; qt[head] = when;
        head = n;
    }

    private boolean backAsked;
    /** The phone's back button. */
    public synchronized void back() { backAsked = true; }

    void store() { files.save(save.write()); }

    private void go(int s, Play p) { screen = s; play = p; t = 0; held = -1; finger = -1; sound.inPlay = s == PLAY; }

    /** Changes screen through a moment of dark. */
    private void turn(final int s, final Play p) {
        if (after != null) return;
        after = new Runnable() { public void run() { go(s, p); } };
    }

    /** The match that waits behind a lesson, or -1. */
    private int then = -1;
    /** At most one lesson comes between two matches. */
    boolean lessonHad;

    void play(int mode, int which) {
        if (after != null) return;
        int k = mode == Play.MATCH ? due(which) : 0;
        then = k > 0 ? which : -1;
        if (k > 0) { lessonHad = true; turn(PLAY, new Play(this, Play.TEACH, k)); }
        else turn(PLAY, new Play(this, mode, which));
    }

    /** The lesson that comes before a match: the first new one, once enough rivals are beaten. */
    private int due(int match) {
        if (!save.coach || lessonHad || save.open.length > 4 && save.open[0] == match) return 0;
        int n = 0;
        for (boolean w : save.won) if (w) n++;
        for (int k = 1; k < Lessons.COUNT; k++) if (save.lessons[k] == 0) return n >= k ? k : 0;
        return 0;
    }

    /** A lesson from the coach's page. */
    void lesson(int k) { then = -1; turn(PLAY, k == 0 ? new Play(this, Play.LESSON, 0) : new Play(this, Play.TEACH, k)); }

    void lessonOver(int k, boolean done) {
        if (after != null) return;
        save.lessons[k] = Math.max(save.lessons[k], done ? 2 : 1);
        store();
        int m = then;
        then = -1;
        if (m >= 0) turn(PLAY, new Play(this, Play.MATCH, m)); else coachPage();
    }

    void coachPage() { turn(COACH, null); }

    /** For checks. */
    public void demo(boolean mine) { if (play != null) play.demo(mine); }

    void leave() {
        // Whoever walks out of the first throws knows enough.
        if (play.mode == Play.LESSON && !save.taught) { save.taught = true; store(); }
        if (play.mode == Play.TEACH) { save.lessons[play.which] = Math.max(1, save.lessons[play.which]); store(); }
        if (play.mode == Play.TEACH && then < 0 || play.mode == Play.LESSON && play.again) { coachPage(); return; }
        then = -1;
        if (play.mode == Play.PUZZLE) turn(ROSE, null);
        else {
            if (play.mode == Play.MATCH) { int n = play.won ? save.next() : play.which; if (n >= 0) page = n / 4; scroll = page; }
            turn(play.mode == Play.MATCH ? MAP : HOME, null);
        }
    }

    void taught() { turn(PLAY, new Play(this, Play.MATCH, 0)); }

    // ---- Frame ---------------------------------------------------------------------------------------------------

    public void frame(float dt, double now) {
        dt = Math.min(dt, 0.05f);
        float s = width / 400f;
        while (true) {
            int k, i; float x, y; double w;
            synchronized (this) {
                if (tail == head) break;
                k = qk[tail]; i = qi[tail]; x = qx[tail] / s; y = qy[tail] / s; w = qt[tail];
                tail = (tail + 1) % Q;
            }
            if (after != null) continue;
            if (screen == PLAY) play.touch(k, i, x, y, w); else touched(k, i, x, y);
        }
        boolean b;
        synchronized (this) { b = backAsked; backAsked = false; }
        if (b && after == null) { if (screen == HOME) files.exit(); else if (screen == PLAY) { if (play.mode == Play.LESSON && !play.again) files.exit(); else leave(); } else turn(HOME, null); }

        t += dt; time += dt;
        if (after != null) {
            fade += dt * 5.5f;
            if (fade >= 1) { fade = 1; Runnable r = after; after = null; r.run(); }
        } else fade = Math.max(0, fade - dt * 3.2f);

        ui.begin(width, height);
        ui.top = insetTop / s;
        ui.bottom = insetBottom / s;
        if (screen == PLAY) { play.update(dt); play.draw(); }
        else menus(dt);
        if (fade > 0) ui.rect(0, 0, 400, ui.h, 0, 0x04060A, fade);
        ui.flush(gl, world.sh, world.noise());
        sound.menu = screen != PLAY;
    }

    // ---- Menus ---------------------------------------------------------------------------------------------------

    private static final int BLUE = 0x2A5C9C;

    private void menus(float dt) {
        if (screen == HOME) home();
        else if (screen == MAP) map(dt);
        else if (screen == ROSE) roses();
        else if (screen == COACH) coachScreen();
        else gear();
        if (screen != HOME) kit.button(Kit.BACK, 34, ui.top + 30, 21, BLUE, held == 99 ? 1 : 0);
    }

    private Cut mine() { return Data.cut(save.kit[Data.CUT], save.kit[Data.GLASS]); }

    private void home() {
        int next = save.next(), hall = next < 0 ? 5 : next / 4;
        world.time = time; world.glow = 1; world.leadA = 0;
        world.cam.wide = 0.40f * Math.max(1, 1.9f * width / height);
        world.cam.set(0.12f * (float) Math.sin(time * 0.21f), 1.35f, 4.4f, 0.055f, -0.008f * (float) Math.sin(time * 0.21f));
        world.begin(hall, width, height);
        Cut a = mine(), b = Data.RIVALS[Math.max(0, next)].cut;
        float[][] st = {{-0.95f, 9.0f, 0, 0.5f}, {1.0f, 9.7f, 1, 2.2f}, {-0.35f, 12.6f, 1, 1}, {0.45f, 13.2f, 0, 4}};
        for (float[] q : st) world.shade(q[0], q[1], q[2] == 0 ? a : b, 1, 0);
        world.floor();
        for (int m = 0; m < 2; m++) { world.stones(m == 0); for (float[] q : st) world.stone(q[0], 0, q[1], q[3], 1, q[2] == 0 ? a : b, m == 0 ? 0.25f : 1, 1, m == 0); }
        world.lights();
        float lw = 292, lh = lw * 0.6f, ly = ui.top + 6;
        ui.soft(200 - lw * .5f, ly, lw, lh, 60, 0x04060A, 0.68f, 40);
        ui.picture(kit.logo, 200 - lw / 2, ly, lw, lh, 0, 0, 1, 1, 0xFFFFFF, 1, 1);
        float w = homeW(), cy = homeY(), pr = held == 0 ? 0.97f : 1 + 0.008f * (float) Math.sin(time * 2.2f);
        int show = next < 0 ? 23 : next;
        ui.soft(200 - w * .85f, cy - w * .9f, w * 1.7f, w * 1.8f, w * .85f, 0xFFDFA0, 0.16f, 70);
        kit.beast(Data.RIVALS[show].beast, 200, cy, w * pr, 1, 1);
        // The way in: a ruby pane with an arrow, set over the sill.
        kit.button(Kit.NEXT, 200, cy + w * 0.66f * pr, 31 * pr, Kit.RED, held == 0 ? 1 : 0);
        float y = lowY();
        ui.soft(0, y - 60, 400, 160, 0, 0x04060A, 0.35f, 40);
        for (int k = 1; k <= 5; k++) small(k, smallX(k), y);
        float sy = ui.top + 24;
        kit.button(!save.sound ? Kit.MUTE : save.music ? Kit.NOTE : Kit.SOUND, 372, sy, 15, BLUE, held == 5 ? 1 : 0);
    }

    private float homeW() { return Math.min(196, (ui.h - 420) * 0.46f); }
    private float homeY() { return ui.top + 172 + (lowY() - 60 - (ui.top + 172)) * 0.47f; }
    private float lowY() { return ui.h - ui.bottom - 74; }
    private float smallX(int k) { return 46 + (k - 1) * 77; }
    private static final String[] SMALL = {"", "Rivals", "Puzzles", "Gear", "2 players", "Coach"};

    /** A word under a button, in clear print. */
    private void label(String s, float x, float y, float size) {
        ui.print = true;
        kit.text(s, x, y, size, 0.5f, 0xFFFFFF, 1, false);
        ui.print = false;
    }

    /** The five small round windows: halls, puzzles, gear, two people, the coach. */
    private void small(int k, float x, float y) {
        float r = 32, p = held == 10 + k ? 0.84f : 0.9f;
        ui.soft(x - r, y - r + 3, 2 * r, 2 * r, r, 0x020306, 0.6f, 9);
        int[] c = {0, 0x1D4F9A, 0x5A3AA0, 0x147A6A, 0x9A4A16, 0x5C6A20};
        label(SMALL[k], x, y + 46, 14);
        ui.pane(20, x, y, r * p / 0.9f, r * p / 0.9f, c[k], held == 10 + k ? 0.75f : 1, 1);
        if (k == 1) for (int i = -1; i <= 1; i++) ui.pane(21, x + i * 16 * p, y + (i == 0 ? -2 : 3), 8 * p, (i == 0 ? 20 : 15) * p, i == 0 ? 0xF0B030 : i < 0 ? 0xE0304A : 0x4AA8E8, 1, 1);
        if (k == 2) {
            int[] w = {0xF0B030, 0xE8EEF4, 0xE0304A, 0xE8EEF4, 0x4AA8E8, 0xE8EEF4};
            for (int i = 0; i < 6; i++) { double a = i * Math.PI / 3 + time * 0.1; ui.pane(20, x + (float) Math.cos(a) * 16 * p, y + (float) Math.sin(a) * 16 * p, 8.5f * p, 8.5f * p, w[i], 1, 1); }
            ui.pane(20, x, y, 8.5f * p, 8.5f * p, 0xE8EEF4, 1, 1);
        }
        if (k == 3) { ui.gem(kit.stones, x - 5 * p, y + 1, 17 * p, mine(), time * 0.25f, 1); kit.broom(save.kit[Data.BROOM], x + 10, y - 3, 34 * p, 1, 1); }
        if (k == 4) { kit.head(save.kit[Data.PLAYER], x - 12, y - 3, 34 * p, 1, 1); kit.head(save.kit[Data.PLAYER] == 2 ? 6 : 2, x + 14, y + 3, 34 * p, 1, 1); }
        if (k == 5) kit.head(Kit.COACH, x, y - 3, 54 * p, save.coach ? 1 : 0.35f, 1);
    }

    // ---- The coach ---------------------------------------------------------------------------------------------------

    private float rowH() { return Math.min(56, (ui.h - ui.top - ui.bottom - 214) / Lessons.COUNT); }
    private float rowY(int i) { return ui.h - ui.bottom - 14 - (Lessons.COUNT - i) * rowH() + rowH() / 2; }

    private void coachScreen() {
        backdrop(Math.min(5, page), 0.8f);
        float top = ui.top + 16, w = Math.min(150, (rowY(0) - rowH() / 2 - 10 - top) / 1.32f), cy = top + w * 0.66f;
        kit.coach(130, cy, w, 1);
        // The switch: everything the coach says during matches.
        float sx = 292, sy = cy + 8;
        ui.print = true;
        kit.text("Coach in", sx, sy - 52, 17, 0.5f, 0xFFFFFF, 1, false);
        kit.text("matches", sx, sy - 31, 17, 0.5f, 0xFFFFFF, 1, false);
        ui.soft(sx - 50, sy - 14, 100, 46, 20, 0x020306, 0.5f, 7);
        ui.pane(22, sx, sy + 6, 48, 20, save.coach ? 0x1E9A50 : 0x4A5468, save.coach ? 1 : 0.4f, 1);
        float k = save.coach ? 1 : -1;
        ui.gem(kit.stones, sx + k * 28, sy + 6, 16, save.coach ? mine() : Kit.dark(mine(), 0.2f), 0, 1);
        ui.text(save.coach ? "On" : "Off", sx - k * 16, sy + 6, 17, 0.5f, 0xFFFFFF, 1, false);
        for (int i = 0; i < Lessons.COUNT; i++) {
            float y = rowY(i), h = rowH() - 7, x = held == i ? 27 : 24;
            kit.slab(x, y - h / 2, 400 - 2 * x, h, 1);
            ui.pane(20, 54, y, 15, 15, JEWEL[i % 6], 1, 1);
            ui.text("" + (i + 1), 54, y, 15, 0.5f, 0xFFFFFF, 1, false);
            ui.text(Lessons.NAMES[i], 82, y, 18, 0, Kit.INK, 1, false);
            if (save.lessons[i] == 2) { ui.line(340, y + 1, 346, y + 8, 4, 0x1E9A50, 1); ui.line(346, y + 8, 359, y - 8, 4, 0x1E9A50, 1); }
            else kit.sign(Kit.NEXT, 350, y, 10, 0x9A6A10, 1);
        }
        ui.print = false;
    }

    // ---- Halls and rivals ------------------------------------------------------------------------------------------

    private float gx(int i) { return 200 + (i % 2 == 0 ? -1 : 1) * 84; }
    private float gw() { return Math.min(132, (ui.h - ui.top - ui.bottom - 300) / 2 / 1.32f - 24); }
    private float gy(int i) { float w = gw(), h = w * 1.32f + 58; return ui.top + 122 + w * 0.66f + (i / 2) * h; }

    private void backdrop(int hall, float g) {
        world.time = time; world.glow = g; world.leadA = 0;
        world.cam.wide = 0.36f * Math.max(1, 1.9f * width / height);
        world.cam.set(0, 1.5f, 4.6f, -0.10f, 0);
        world.begin(hall, width, height);
        world.floor();
        ui.rect(0, 0, 400, ui.h, 0, 0x04060C, 0.45f);
    }

    private void map(float dt) {
        if (finger < 0) scroll += (page - scroll) * Math.min(1, dt * 11);
        int near = Math.max(0, Math.min(5, Math.round(scroll)));
        backdrop(near, 0.6f - 0.8f * Math.abs(scroll - near));
        for (int h = 0; h < 6; h++) {
            float x = (h - scroll) * 400;
            if (Math.abs(x) >= 400) continue;
            ui.dx = x;
            boolean open = save.open(h);
            kit.text(Data.HALLS[h], 200, ui.top + 84, 33, 0.5f, open ? Kit.IVORY : Kit.DIM, 1, true);
            float w = gw();
            for (int i = 0; i < 4; i++) {
                int m = h * 4 + i;
                Data.Rival r = Data.RIVALS[m];
                float cx = gx(i), cy = gy(i), pr = held == m && h == page ? 0.96f : 1;
                boolean next = open && !save.won[m];
                if (next) ui.soft(cx - w * .62f, cy - w * .74f, w * 1.24f, w * 1.48f, 40, 0xFFD890, 0.16f + 0.06f * (float) Math.sin(time * 2.4f + i), 26);
                // Beaten rivals have the sun behind them; the next ones wait in dusk; the rest are night.
                kit.beast(r.beast, cx, cy, w * pr, save.won[m] ? 1 : open ? 0.74f : 0.0f, open ? 1 : 0.75f);
                float py = cy + w * 0.66f + 22;
                float lit = save.won[m] ? 1 : open ? 0.72f : 0.12f;
                kit.prize(m, cx, py, 14, save.kit[Data.GLASS], 1, lit);
                if (save.won[m]) { ui.line(cx + 19, py + 2, cx + 23, py + 7, 3, Kit.GOLD, 1); ui.line(cx + 23, py + 7, cx + 32, py - 6, 3, Kit.GOLD, 1); }
                if (save.open.length > 4 && save.open[0] == m) ui.ring(cx, py, 19, 2, 0xFFFFFF, 0.6f + 0.3f * (float) Math.sin(time * 4));
            }
            ui.dx = 0;
        }
        for (int h = 0; h < 6; h++) {
            int n = 0;
            for (int i = 0; i < 4; i++) if (save.won[h * 4 + i]) n++;
            float x = 200 + (h - 2.5f) * 34, y = ui.h - ui.bottom - 36;
            boolean on = h == page;
            ui.pane(21, x, y, on ? 13 : 10, on ? 20 : 15, new int[]{0x2F7FD8, 0x2FA060, 0x8A5AE0, 0x18A0A8, 0x9AB0C8, 0x40C0A0}[h], 0.12f + 0.22f * n, 1);
        }
    }

    // ---- Puzzles -----------------------------------------------------------------------------------------------------

    private float roseR() { return Math.min(178, (ui.h - ui.top - ui.bottom - 200) / 2); }
    private float roseY() { return ui.top + 70 + (ui.h - ui.top - ui.bottom - 70) / 2; }

    private static final int[] JEWEL = {0x2F7FD8, 0xE0304A, 0xF0B030, 0x2FA868, 0x8A5AE0, 0x18A8B0};

    /** Thirty-six round windows in three rings; each solved one lets the light in. */
    private void place(int i, float[] o) {
        float r = roseR();
        int ring = i < 6 ? 0 : i < 18 ? 1 : 2, n = ring == 0 ? 6 : ring == 1 ? 12 : 18, k = i - (ring == 0 ? 0 : ring == 1 ? 6 : 18);
        double a = -Math.PI / 2 + k * 2 * Math.PI / n;
        float d = r * (ring == 0 ? 0.30f : ring == 1 ? 0.59f : 0.88f);
        o[0] = 200 + (float) Math.cos(a) * d; o[1] = roseY() + (float) Math.sin(a) * d; o[2] = r * (ring == 0 ? 0.135f : 0.138f);
    }

    private void roses() {
        float r = roseR(), y = roseY();
        // The puzzle window hangs exactly in front of the hall's own rose, whose rim glows round it.
        world.time = time; world.glow = 0.75f; world.leadA = 0;
        float dist = 17.6f - 4.6f;
        world.cam.wide = 2.8f * 200 / (dist * 1.13f * r);
        float t = world.cam.wide * ui.h / 400, down = (y / ui.h * 2 - 1) * t;
        world.cam.set(0, 5.7f + down * dist, 4.6f, 0, 0);
        world.begin(Math.min(5, page), width, height);
        world.floor();
        ui.rect(0, 0, 400, ui.h, 0, 0x04060C, 0.18f);
        int n = 0;
        float[] p = new float[3];
        for (int i = 0; i < Puzzles.COUNT; i++) if (save.solved[i]) n++;
        ui.soft(200 - r, y - r, 2 * r, 2 * r, r, 0xFFE0A0, 0.05f + 0.20f * n / 36f, 60);
        ui.pane(20, 200, y, r * 1.06f, r * 1.06f, 0x24407E, 0.40f, 1);
        ui.ring(200, y, r * 0.445f, 4, 0x20242E, 1); ui.ring(200, y, r * 0.735f, 4, 0x20242E, 1);
        for (int i = 0; i < Puzzles.COUNT; i++) {
            place(i, p);
            boolean next = !save.solved[i] && playable(i);
            if (next) ui.soft(p[0] - p[2], p[1] - p[2], 2 * p[2], 2 * p[2], p[2], 0xFFFFFF, 0.35f + 0.25f * (float) Math.sin(time * 3 + i), 7);
            ui.pane(20, p[0], p[1], p[2] * (held == i ? 0.92f : 1), p[2] * (held == i ? 0.92f : 1), JEWEL[Puzzles.hall(i)], save.solved[i] ? 1 : next ? 0.34f : 0.0f, 1);
            if (next || save.solved[i]) kit.number("" + (i + 1), p[0], p[1], p[2] * 0.95f, 0.5f, 0xFFFFFF, save.solved[i] ? 0.95f : 0.8f);
        }
        ui.pane(20, 200, y, r * 0.13f, r * 0.13f, 0xFFF0C8, n / 36f, 1);
    }

    /** Always a few to choose from: the first four not yet solved. */
    private boolean playable(int i) {
        if (save.solved[i]) return true;
        int n = 0;
        for (int k = 0; k < i; k++) if (!save.solved[k]) n++;
        return n < 4;
    }

    // ---- Gear ------------------------------------------------------------------------------------------------------

    private void gear() {
        // Your stone stands on the ice in the evening light; everything won lies below it.
        int hall = Math.min(5, Math.max(0, page));
        world.time = time; world.glow = 1; world.leadA = 0;
        world.cam.wide = 0.2f * Math.max(1, 1.9f * width / height);
        float s = height / (float) width;
        world.cam.set(0, 1.15f, 11.15f, 0.62f + (s - 1.7f) * 0.10f, 0);
        world.begin(hall, width, height);
        Cut c = mine();
        float turn = time * 0.45f;
        // The curve of light it leaves on the ice shows how far this cut bends.
        float[] way = new float[24];
        float k = 0.35f + (Data.CUT_BEND[save.kit[Data.CUT]] - 1) * 4.2f;
        for (int i = 0; i < 12; i++) { float u = i / 11f; way[i * 2] = k * u * u * 1.35f; way[i * 2 + 1] = 13f + 1.75f * u; }
        world.onLight();
        world.ribbon(3, way, 12, 0.16f, 0.16f, c.main, 0.5f, 0.35f, 1, 1f);
        world.ribbon(0, way, 12, 0.055f, 0.055f, Kit.mix(c.main, 0xFFFFFF, 0.5f), 0.95f, 0.8f, 1.2f, 0.3f);
        world.shade(0, 13f, c, 1, 0);
        world.floor();
        world.stones(true); world.stone(0, 0, 13f, turn, 1.9f, c, 0.25f, 1, true);
        world.stones(false); world.stone(0, 0, 13f, turn, 1.9f, c, 1, 1, false);
        world.lights();
        float y0 = gearY();
        ui.soft(24, y0 - 78, 352, 34, 14, 0x05080F, 0.72f, 8);
        label(told(), 200, y0 - 61, 16);
        ui.soft(-20, y0 - 34, 440, ui.h - y0 + 80, 30, 0x05080F, 0.80f, 16);
        for (int i = 0; i < 12; i++) {
            float x = 47 + (i % 6) * 61.2f, y = y0 + (i / 6) * 58;
            boolean has = save.has(Data.CUT, i);
            chosen(x, y, 25, save.kit[Data.CUT] == i);
            if (has) ui.gem(kit.stones, x, y, 23, Data.cut(i, save.kit[Data.GLASS]), save.kit[Data.CUT] == i ? turn : 0.3f, 1);
            else ui.pane(20, x, y, 21, 21, 0x3A4A68, 0, 0.8f);
        }
        float y1 = y0 + 122;
        for (int i = 0; i < 8; i++) {
            float x = 38 + i * 46.3f;
            boolean has = save.has(Data.GLASS, i);
            chosen(x, y1, 19, save.kit[Data.GLASS] == i);
            ui.pane(20, x, y1, 17, 17, has ? Data.GLASS_COLOURS[i][0] : 0x3A4A68, has ? 1 : 0, has ? 1 : 0.8f);
            if (has) ui.pane(20, x, y1, 7.5f, 7.5f, Data.GLASS_COLOURS[i][1], 1, 1);
        }
        float y2 = y1 + 56;
        for (int i = 0; i < 7; i++) {
            float x = 44 + i * 52;
            boolean has = save.has(Data.BROOM, i);
            chosen(x, y2, 24, save.kit[Data.BROOM] == i);
            ui.pane(20, x, y2, 22, 22, has ? 0x24406E : 0x3A4A68, has ? 0.8f : 0, has ? 1 : 0.8f);
            if (has) kit.broom(i, x, y2, 34, 1, 1);
        }
        float y3 = y2 + 62;
        for (int i = 0; i < 12; i++) {
            float x = 47 + (i % 6) * 61.2f, y = y3 + (i / 6) * 56;
            boolean has = save.has(Data.PLAYER, i);
            chosen(x, y, 25, save.kit[Data.PLAYER] == i);
            ui.pane(20, x, y, 23, 23, has ? 0x5A3A20 : 0x3A4A68, has ? 0.75f : 0, has ? 1 : 0.8f);
            if (has) kit.head(i, x, y - 5, 40, 1, 1);
        }
    }

    /** What the last thing touched does. */
    private String told() {
        if (lookedAt == Data.GLASS) return "Glass: only a new colour";
        if (lookedAt == Data.PLAYER) return Data.BEASTS[save.kit[Data.PLAYER]] + ": only a new look";
        int b = Math.round((Data.CUT_BEND[save.kit[Data.CUT]] - 1) * 100), q = Math.round((Data.BROOM_HELP[save.kit[Data.BROOM]] - 1) * 100);
        if (lookedAt == Data.BROOM) return q == 0 ? "Broom: the first one" : "Broom: sweeps " + q + "% better";
        return b == 0 ? "Stone: bends the least" : "Stone: bends " + b + "% more";
    }

    private int lookedAt = Data.CUT;

    private float gearY() { return ui.h - ui.bottom - 334; }

    private void chosen(float x, float y, float r, boolean on) {
        if (on) { ui.soft(x - r - 2, y - r - 2, 2 * r + 4, 2 * r + 4, r + 2, 0xFFE2A0, 0.75f, 7); ui.ring(x, y, r + 2.5f, 2.2f, 0xFFF4D0, 1); }
    }

    // ---- Menu touches ------------------------------------------------------------------------------------------------

    private int find(float x, float y) {
        if (screen != HOME && Math.hypot(x - 34, y - ui.top - 30) < 34) return 99;
        if (screen == HOME) {
            if (Math.hypot(x - 372, y - ui.top - 24) < 28) return 5;
            for (int k = 1; k <= 5; k++) if (Math.abs(x - smallX(k)) < 38 && Math.abs(y - lowY() - 8) < 46) return 10 + k;
            float w = homeW();
            if (Math.abs(x - 200) < w / 2 + 14 && Math.abs(y - homeY()) < w * 0.66f + 40) return 0;
        } else if (screen == MAP) {
            for (int i = 0; i < 4; i++) if (Math.abs(x - gx(i)) < gw() / 2 + 6 && Math.abs(y - gy(i) - 14) < gw() * 0.66f + 26) return save.open(page) ? page * 4 + i : -1;
            for (int h = 0; h < 6; h++) if (Math.abs(x - 200 - (h - 2.5f) * 34) < 17 && Math.abs(y - (ui.h - ui.bottom - 36)) < 30) return 100 + h;
        } else if (screen == ROSE) {
            float[] p = new float[3];
            for (int i = 0; i < Puzzles.COUNT; i++) { place(i, p); if (Math.hypot(x - p[0], y - p[1]) < p[2] + 3) return playable(i) ? i : -1; }
        } else if (screen == COACH) {
            for (int i = 0; i < Lessons.COUNT; i++) if (Math.abs(y - rowY(i)) < rowH() / 2) return i;
            if (x > 220 && y > ui.top + 50 && y < rowY(0) - rowH() / 2) return 50;
        } else if (screen == GEAR) {
            float y0 = gearY(), y1 = y0 + 122, y2 = y1 + 56, y3 = y2 + 62;
            if (y > y0 - 30 && y < y0 + 88) return cell(Data.CUT, Math.round((x - 47) / 61.2f), 6, y > y0 + 29 ? 6 : 0);
            if (Math.abs(y - y1) < 26) return cell(Data.GLASS, Math.round((x - 38) / 46.3f), 8, 0);
            if (Math.abs(y - y2) < 28) return cell(Data.BROOM, Math.round((x - 44) / 52), 7, 0);
            if (y > y3 - 28 && y < y3 + 86) return cell(Data.PLAYER, Math.round((x - 47) / 61.2f), 6, y > y3 + 28 ? 6 : 0);
        }
        return -1;
    }

    private int cell(int kind, int col, int n, int add) { return col < 0 || col >= n || !save.has(kind, col + add) ? -1 : 200 + kind * 20 + col + add; }

    private void touched(int kind, int id, float x, float y) {
        if (kind == DOWN) {
            if (finger >= 0) return;
            finger = id; downX = px = x; downY = py = y; drag = 0;
            held = find(x, y);
        } else if (id != finger) return;
        else if (kind == MOVE) {
            drag = Math.max(drag, Math.abs(x - downX) + Math.abs(y - downY));
            if (screen == MAP && drag > 10) { held = -1; scroll = Math.max(-0.3f, Math.min(5.3f, scroll - (x - px) / 400)); }
            else if (drag > 24) held = -1;
            px = x; py = y;
        } else {
            finger = -1;
            if (screen == MAP && drag > 10) {
                float d = x - downX;
                if (d < -36) page = Math.min(5, page + 1); else if (d > 36) page = Math.max(0, page - 1);
                held = -1;
                return;
            }
            int h = held;
            held = -1;
            if (kind == UP && h >= 0) chose(h);
        }
    }

    private void chose(int h) {
        files.tick(0.25f);
        sound.play(Sound.TAP, 0.7f, 0, 1);
        if (h == 99) { turn(HOME, null); return; }
        if (screen == HOME) {
            int n = save.next();
            if (h == 0) play(Play.MATCH, n < 0 ? 23 : n);
            else if (h == 11) turn(MAP, null);
            else if (h == 12) turn(ROSE, null);
            else if (h == 13) turn(GEAR, null);
            else if (h == 15) turn(COACH, null);
            else if (h == 14) play(Play.PAIR, n < 0 ? 5 : n / 4);
            else {
                // One pane goes round: everything, no music, silence.
                if (save.sound && save.music) save.music = false;
                else if (save.sound) save.sound = false;
                else save.sound = save.music = true;
                sound.on(save.sound, save.music);
                store();
            }
        } else if (screen == MAP) { if (h >= 100) page = h - 100; else play(Play.MATCH, h); }
        else if (screen == ROSE) play(Play.PUZZLE, h);
        else if (screen == COACH) { if (h == 50) { save.coach = !save.coach; store(); } else lesson(h); }
        else if (h >= 200) { lookedAt = (h - 200) / 20; save.kit[(h - 200) / 20] = (h - 200) % 20; store(); }
    }

    // ---- For checks --------------------------------------------------------------------------------------------------

    public void show(int s) { go(s, null); fade = 0; }
    public String where() { return screen == PLAY ? "play " + play.mode + "/" + play.which + " " + play.state() : new String[]{"home", "map", "puzzles", "gear", "play", "coach"}[screen]; }
}
