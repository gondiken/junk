package gilt.game;

import gilt.audio.Sound;
import gilt.gfx.*;
import gilt.sim.*;

/** The whole game: one long table of bowls, and the fight in the one the eye has moved to. */
public final class App {
    public static final int DOWN = 0, MOVE = 1, UP = 2, CANCEL = 3;
    private static final float LONG_PLACE = 2.4f, WIDE = 1.2f;

    final Coach coach;
    final Platform files;
    final Stage stage;
    final Save save;
    public final Sound sound = new Sound();
    int width = 1080, height = 2340;
    float insetTop, insetBottom;
    private boolean made;
    /** How far each place of the table has come to light. */
    private final float[] lit = new float[6];
    float time;
    final Soup soup = new Soup(), bands = new Soup(), signs = new Soup();

    // Touches come from another thread and are handled at the start of the next frame.
    private static final int Q = 512;
    private final float[] qx = new float[Q], qy = new float[Q];
    private final double[] qt = new double[Q];
    private final int[] qk = new int[Q], qi = new int[Q];
    private int head, tail;
    private boolean backAsked;

    // The table
    private float scroll, glide, shownBowl;
    private final Stage.Bowl[] small = new Stage.Bowl[31];
    private final int[][] drawn = new int[31][]; private final float[] since = new float[31];
    private final Camera far = new Camera(), near = new Camera();
    private final Match[] all = new Match[31];
    /** 0 over the table, 1 at the bowl. */
    private float zoom; boolean inBowl;
    private float title = 1; private boolean titleGoes;
    private float lift;

    // The bowl
    int at = -1;
    Bout bout; private Stage.Bowl bowl; private int[] trail; float bx, by;
    private final double[] angle = new double[8];
    private float slow = 1, wait, hintIn, ran; private boolean touched;
    private final float[] gx = new float[6], gy = new float[6], gz = new float[6]; private float glideT;
    private final float[] lastX = new float[6], lastY = new float[6]; private final boolean[] lastOn = new boolean[6];
    private float fadeIn; private final byte[] line = new byte[600]; private int lineN; private float lineWait;
    private int prize = -1; private float prizeT; private float px, py, pz; private boolean prizeRed;
    private float studFlash; private int arrivals, gains; private boolean toMap;
    private int focus; private float camX, camY, camZ = 1, pinch = 1;

    // The tops one can choose from
    private float pick; private boolean picking;

    // Fingers
    private int finger = -1, second = -1;
    private float downX, downY, fx, fy, sx2, sy2, spread; private double downAt; /** Set when the finger came down after a fall had ended. */
    private boolean ready;
    private boolean moved, struck, upward;
    private float[] hx = new float[16], hy = new float[16]; private double[] ht = new double[16]; private int hn;
    private float after, ring;

    public App(Platform p) {
        files = p; stage = new Stage(p); save = Save.read(p.load()); coach = new Coach(this);
        for (int i = 0; i < 30; i++) all[i] = Match.ROAD[i]; all[30] = Match.LONG;
        for (int i = 0; i < Sound.FILES.length; i++) sound.recording(i, p.file("sounds/" + Sound.FILES[i] + ".wav"));
        sound.on(save.sound, save.music);
        pick = save.top; shownBowl = save.won; for (int q = 0; q < 6; q++) lit[q] = save.won >= q * 6 ? 1 : 0;
        scroll = rowY(save.won);
        if (save.won == 0) { open(0); zoom = 1; }
    }

    // ---- Life ---------------------------------------------------------------------------------------------------------
    public void created(Gl g) {
        stage.created(g); made = true; trail = null; bowl = null;
        for (int i = 0; i < 31; i++) { small[i] = null; drawn[i] = null; }
    }
    public void resized(int w, int h) { width = w; height = h; }
    public void insets(float top, float bottom) { insetTop = top; insetBottom = bottom; }
    /** Set while something else covers the game: the tops wait. */
    private volatile boolean paused;
    public void background() { paused = true; sound.quiet(true); }
    public void foreground() { paused = false; sound.quiet(false); }
    void store() { files.save(save.write()); }
    public synchronized void touch(int kind, int id, float x, float y, double when) {
        int n = (head + 1) % Q; if (n == tail) return;
        qk[head] = kind; qi[head] = id; qx[head] = x; qy[head] = y; qt[head] = when; head = n;
    }
    /** The phone's back button. */
    public synchronized void back() { backAsked = true; }

    static float bowlX(int i) { return i == 30 ? 0 : i % 2 == 0 ? -0.285f : 0.285f; }
    static float bowlY(int i) { return i == 30 ? 5 * LONG_PLACE + 0.42f : i / 6 * LONG_PLACE + 0.35f + i % 6 * 0.37f; }
    private float rowY(int i) { return bowlY(i) - 0.10f; }
    private boolean open30() { return save.won >= 30; }
    private boolean canPlay(int i) { return i == 30 ? open30() : i <= save.won; }
    private static int ground(int design) { return 1 + design % 5; }

    // ---- Going in and out ---------------------------------------------------------------------------------------------
    void open(int i) {
        at = i; inBowl = true; bx = bowlX(i); by = bowlY(i); toMap = false;
        double ease = i == save.won && i < 30 ? Math.min(0.30, 0.06 * Math.max(0, save.lost - 1)) : 0;
        begin(new Bout(all[i], Design.ALL[save.top], System.nanoTime() & 0xffffff, ease));
        if (made && bowl != null) { stage.free(bowl); bowl = null; }
        if (zoom < 0.5f) { int n = all[i].tops.length; for (int k = 0; k < n; k++) { double r = n == 1 ? 0 : 0.055, a = 0.6 + k * 2 * Math.PI / n + time * 0.25, x = r * Math.cos(a), y = r * Math.sin(a); glideFrom(k + 1, (float) x, (float) y, (float) all[i].dish.height(x, y)); } gx[0] = gy[0] = gz[0] = 0; glideT = -0.6f; }
        sound.place(all[i].place); sound.scene(true);
    }

    /** From the table into a bowl: by way of a lesson when the coach has one. */
    private void enter(int i) { int k = coach.due(i); if (k < 0) open(i); else { coach.begin(k, i); titleGoes = true; } }
    /** A lesson in one of the bowls. */
    void practice(int i, Bout b) { titleGoes = true; at = i; inBowl = true; bx = bowlX(i); by = bowlY(i); toMap = false; dusk = 0; begin(b); if (made && bowl != null) { stage.free(bowl); bowl = null; } zoom = 1; scroll = rowY(i); sound.place(all[i].place); sound.scene(true); }
    /** The marks of a new try. */
    void fresh() { ran = 0; restT = 0; touched = false; wait = 0; focus = 0; wipe = true; lineN = 0; slow = 1; glideT = 1; for (int i = 0; i < 6; i++) lastOn[i] = false; for (int i = 0; i < 4; i++) glow[i] = 0; }

    private void begin(Bout b) {
        bout = b; coach.match(); goldNow = redNow = false; gold = 0; for (int i = 0; i < 4; i++) glow[i] = 0; played = 0; strikes = 0; restT = 0; prize = -1; owed = -1; taken = false; slow = 1; wait = 0; focus = 0; camZ = 1; pinch = 1; glideT = 1; arrivals = gains = 0; lineN = 0; wipe = true; hintIn = 0.6f; touched = false; fadeIn = 0;
        for (int i = 0; i < 6; i++) lastOn[i] = false;
        b.world.ear = ear;
    }
    private boolean wipe; private float fading;

    void leave() {
        coach.left();
        if (owed >= 0 && fresh) { save.top = Math.min(save.owned() - 1, owed); store(); if (owed == 30) paradeT = 0; }
        boolean won = owed >= 0; given = prize; owed = -1; fresh = false; asked = false; dusk = 0; inBowl = false; finger = -1; sound.scene(false); sound.hum(0, 0, 0, 0); sound.hum(1, 0, 0, 0); if (at >= 0 && at < 30) scroll = rowY(at); else if (at == 30) scroll = rowY(30); glide = 0; toMap = false; taken = won && at < 30; prize = -1; }
    /** The rival's top has become yours and lies in its bowl no more. */
    private boolean taken;

    private final World.Listener ear = new World.Listener() {
        double lastHit = -1, lastScrape = -1;
        public void hit(Top a, Top b, double x, double y, double z, double j, double rub) {
            float s = (float) Math.min(1, j / 0.075);
            if (time - lastHit > 0.045 || s > 0.4f) { sound.hit(s, (float) (x * 4), bout.design[a.id].shape, bout.design[b.id].shape); lastHit = time; if (a.id == 0 || b.id == 0) { if (s > 0.12f) files.tick(0.15f + 0.85f * s); } }
            if (s > 0.55f) { slowBy(0.045f * s); shake = Math.max(shake, s * 0.0045f); }
            // Gold flies off along the turning edges.
            int n = (int) (3 + 46 * s * s);
            for (int i = 0; i < n; i++) { Top o = i % 2 == 0 ? a : b; double t = o == a ? 1 : -1, nx = b.p[0] - a.p[0], ny = b.p[1] - a.p[1], l = Math.hypot(nx, ny) + 1e-9, w = 0.10 + 0.55 * r() * (0.4 + s);
                double tx = -ny / l * o.hand * t, ty = nx / l * o.hand * t, q = (r() - 0.5) * 0.35; dust(x + bx, y + by, z, tx * w + nx / l * q * w * 2, ty * w + ny / l * q * w * 2, 0.12 + 0.55 * r() * (0.3 + s), o.id == 0); }
        }
        public void scrape(Top a, double x, double y, double z, double s) {
            if (time - lastScrape > 0.05) { lastScrape = time; sound.scrape((float) Math.min(1, s * 0.9), (float) (x * 4), bout.gone(a.id)); }
            if (a.spin() * a.hand > 60) for (int i = 0; i < 2; i++) dust(x + bx, y + by, z, (r() - .5) * .3, (r() - .5) * .3, .1 + .2 * r(), a.id == 0);
        }
        public void gone(Top a) { sound.out(a.id == 0); slowFor(a); }
        public void fell(Top a) { sound.fell(a.id == 0); slowFor(a); }
    };
    private float hold, shake;
    private void slowBy(float s) { hold = Math.max(hold, s); }
    private void slowFor(Top a) { if (bout.state != Bout.RUN) return; slow = 0.30f; focus = a.id + 1; focusT = 0; }
    private float focusT;

    // ---- Dust ---------------------------------------------------------------------------------------------------------
    private static final int D = 700;
    private final float[] dx = new float[D], dy = new float[D], dz = new float[D], du = new float[D], dv = new float[D], dw = new float[D], dl = new float[D]; private final boolean[] dm = new boolean[D]; private int dn;
    private int seed = 12345;
    private double r() { seed = seed * 1103515245 + 12345; return (seed >>> 8 & 0xffff) / 65536.0; }
    private void dust(double x, double y, double z, double u, double v, double w, boolean mine) { int i = dn++ % D; dx[i] = (float) x; dy[i] = (float) y; dz[i] = (float) z; du[i] = (float) u; dv[i] = (float) v; dw[i] = (float) w; dl[i] = 1; dm[i] = mine; }

    private final Soup marks = new Soup();
    private void moveDust(float dt) {
        for (int i = 0; i < D; i++) {
            if (dl[i] <= 0) continue;
            dl[i] -= dt * 0.7f; dw[i] -= 9.81f * 0.35f * dt; float k = 1 - dt * 1.4f; du[i] *= k; dv[i] *= k; dx[i] += du[i] * dt; dy[i] += dv[i] * dt; dz[i] += dw[i] * dt;
            if (bout == null) continue;
            double lx = dx[i] - bx, ly = dy[i] - by; boolean in = bout.match.dish.inside(lx, ly) > 0; double h = in ? bout.match.dish.height(lx, ly) : Dish.TABLE;
            if (dz[i] < h) { dl[i] = 0; if (in) { float s = 0.0035f + 0.003f * (float) r(), x = (float) lx / Stage.TRAIL, y = (float) ly / Stage.TRAIL; marks.color(dm[i] ? 1 : 0, dm[i] ? 0 : 1, 0, 0.8f).quad(x - s, y - s, x + s, y + s, 0, 0, 1, 1); } }
        }
    }

    // ---- Every frame --------------------------------------------------------------------------------------------------
    public void frame(float dt, double now) {
        dt = paused ? 0 : Math.min(dt, 0.05f); time += dt;
        touches();
        if (titleGoes) title = Math.max(0, title - dt * 1.3f);
        if (!inBowl) {
            if (finger < 0) { scroll += glide * dt; glide *= (float) Math.exp(-dt * 2.6); }
            float lo = 0.12f, hi = open30() ? rowY(30) : 4 * LONG_PLACE + 2.25f; parade(dt); if (scroll < lo) { scroll += (lo - scroll) * Math.min(1, dt * 12); glide = 0; } if (scroll > hi) { scroll += (hi - scroll) * Math.min(1, dt * 12); glide = 0; }
            zoom = Math.max(0, zoom - dt * 1.5f);
            if (zoom < 0.3f) for (int p = 0; p < 6; p++) if (save.won >= p * 6) lit[p] = Math.min(1, lit[p] + dt * 0.9f);
            if (zoom == 0 && bout != null) { bout = null; }
            shownBowl += (save.won - shownBowl) * Math.min(1, dt * (zoom > 0.1f ? 0 : 1.6f));
            if (given >= 0) { prizeT += dt; if (bout == null) given = -1; }
        } else { given = -1; zoom = Math.min(1, zoom + dt * 1.7f); play(dt); }
        if (!picking) pick += (save.top - pick) * Math.min(1, dt * 14);
        ring = Math.max(0, ring - dt * 3); coach.run(dt);
        moveDust(dt * Math.min(1, slow + 0.2f));
        sound.beat(bout != null && bout.state == Bout.RUN ? danger() : 0);
        if (made) draw();
    }

    /** After the last bowl the eye goes once along the whole table, over every line drawn on the way, up to the bowl that has just opened. */
    private float paradeT = -1;
    private void parade(float dt) {
        if (paradeT < 0 || zoom > 0) return;
        if (finger >= 0) { paradeT = -1; return; }
        paradeT += dt; float t = Math.min(1, paradeT / 14), a = Math.min(1, paradeT / 1.5f); t = t * t * (3 - 2 * t); glide = 0;
        scroll = paradeT < 1.5f ? rowY(29) + (rowY(0) - rowY(29)) * a * a * (3 - 2 * a) : rowY(0) + (rowY(30) - rowY(0)) * t;
        for (int i = 0; i < 4; i++) dust((r() - .5) * WIDE, scroll + r() * 1.6, 0.25 + 0.2 * r(), (r() - .5) * .1, (r() - .5) * .1, 0, r() < .7);
        if (paradeT > 15.5f) { paradeT = -1; sound.win(); }
    }

    private float danger() { double a = bout.world.tops[0].life(), b = 0; for (int i = 1; i < bout.world.tops.length; i++) b = Math.max(b, bout.world.tops[i].life()); return (float) (1 - 0.6 * Math.min(a, b)); }

    /** Whether the edge is lit behind the nearest rival, and behind the player's own top: the two signs of when to strike and when to get away. */
    boolean goldNow, redNow; float gold; private final float[] glow = new float[4], glowAt = new float[4]; private final double[] rimAt = new double[1];
    private void edges(float dt) {
        World w = bout.world; goldNow = redNow = false; float red = 0; gold = 0;
        for (int i = 1; i < w.tops.length; i++) {
            double v = bout.state == Bout.RUN && glideT >= 1 ? w.open(w.tops[0], w.tops[i], rimAt) : 0; if (v > 0) { goldNow = true; gold = Math.max(gold, (float) v); glowAt[i] = (float) rimAt[0]; } glow[i] += ((v > 0 ? 0.55f + 0.45f * (float) v : 0) - glow[i]) * Math.min(1, dt * (v > 0 ? 22 : 9));
            double q = bout.state == Bout.RUN && glideT >= 1 ? w.open(w.tops[i], w.tops[0], rimAt) : 0; if (q > 0) { redNow = true; if (q > red) { red = (float) q; glowAt[0] = (float) rimAt[0]; } }
        }
        glow[0] += ((redNow ? 0.55f + 0.45f * red : 0) - glow[0]) * Math.min(1, dt * (redNow ? 22 : 9));
    }
    /** The rim lights up: gold behind a rival that can be struck out, red behind the player's own top. */
    private void rims() {
        for (int i = 0; i < Math.min(4, bout.world.tops.length); i++) if (glow[i] > 0.02f) {
            float g = glow[i], p = 0.85f + 0.15f * (float) Math.sin(time * 16); double half = 0.40;
            for (int layer = 0; layer < 3; layer++) {
                float in = layer == 0 ? -0.020f : layer == 1 ? -0.006f : -0.003f, out = layer == 0 ? 0.030f : layer == 1 ? 0.012f : 0.007f, a = layer == 0 ? 0.55f : 1;
                if (i == 0) bands.color(1.0f, layer == 2 ? 0.34f : 0.09f, layer == 2 ? 0.24f : 0.04f, 1); else bands.color(1.0f, layer == 2 ? 0.86f : 0.60f, layer == 2 ? 0.50f : 0.12f, 1);
                rimBand(glowAt[i], half, in, out, a * g * p);
            }
        }
    }
    private void rimBand(double mid, double half, float in, float out, float k) {
        Dish d = bout.match.dish; int n = 16; float[] o = new float[12];
        for (int i = 0; i < n; i++) {
            for (int e = 0; e < 2; e++) for (int w = 0; w < 2; w++) { double a = mid + ((i + e) / (double) n * 2 - 1) * half, q = d.rim(a), r = q + (w == 0 ? in : out); int j = (e * 2 + w) * 3; o[j] = (float) (r * Math.cos(a)) + bx; o[j + 1] = (float) (r * Math.sin(a)) + by; o[j + 2] = (float) d.height(Math.min(q, r) * Math.cos(a), Math.min(q, r) * Math.sin(a)) + 0.005f; }
            float f0 = i / (float) n * 2 - 1, f1 = (i + 1) / (float) n * 2 - 1; bands.piece(o[0], o[1], o[2], o[3], o[4], o[5], o[6], o[7], o[8], o[9], o[10], o[11], i * 0.6f, (i + 1) * 0.6f, k * (1 - f0 * f0), k * (1 - f1 * f1));
        }
    }

    private void play(float dt) {
        World w = bout.world; Top me = w.tops[0];
        ran += dt; hintIn -= dt; studFlash = Math.max(0, studFlash - dt);
        if (after > 0) { after -= dt; if (after <= 0 && finger < 0) me.steer = false; }
        if (finger >= 0 && bout.state == Bout.RUN && (second < 0 || !both())) lean();
        if (focus > 0 && bout.state == Bout.RUN && (focusT += dt) > 1.3f) { focus = 0; focusT = 0; }
        if (bout.gains != gains) {
            // Spin gained from a fallen rival: gold whirls up around the player's top.
            gains = bout.gains; sound.gain(); for (int i = 0; i < 70; i++) { double a = r() * 6.283, s = 0.25 + 0.25 * r(), q = me.radius * 1.3; dust(me.p[0] + bx + q * Math.cos(a), me.p[1] + by + q * Math.sin(a), me.p[2], -Math.sin(a) * s * me.hand, Math.cos(a) * s * me.hand, 0.2 + 0.4 * r(), true); }
        }
        if (bout.arrivals != arrivals) { arrivals = bout.arrivals; w.ear = ear; lastOn[1] = false; angle[1] = 0; sound.whoosh(0.8f); studFlash = 1; glideFrom(1, 0, (float) w.dish.rim(Math.PI / 2) + 0.07f, Dish.TABLE_F); }
        edges(dt); if (coach.lesson >= 0) { lessonPlay(dt); return; }
        if (bout.state == Bout.OVER && wait > 0.9f && coach.show(dt)) return;
        float t = dt; if (hold > 0) { hold -= dt; t *= 0.12f; }
        slow += ((bout.state == Bout.OVER ? (bout.time < 0.25 ? 0.30f : 1) : 1) - slow) * Math.min(1, dt * 3.5f);
        if (glideT < 1) glideT = Math.min(1, glideT + dt * 4.5f);
        if (asked && bout.state == Bout.READY && glideT >= 1 && zoom >= 0.9f) throwIt(askX, askY, askP);
        int was = bout.state;
        if (bout.chain && bout.beaten > save.best) { if (save.best < Save.LONG && bout.beaten >= Save.LONG) { owed = 31; fresh = true; } save.best = bout.beaten; store(); }
        bout.run(t * slow); if (bout.state != Bout.READY) coach.reel.add(bout, angle, t * slow); if (bout.state != Bout.READY) coach.watch(t * slow, was == Bout.RUN);
        if (was == Bout.RUN && bout.state == Bout.OVER) { wait = 0; me.steer = false; coach.fall(bout.lastWon); if (bout.finished() && bout.lastWon && !bout.chain) record(); if (bout.lastWon) sound.point(); else sound.miss(); }
        shake *= (float) Math.exp(-dt * 9);
        for (int i = 0; i < w.tops.length; i++) { double s = bout.state == Bout.READY ? (i == 0 ? 0.5 : 0.8 * Math.sin(time * 1.3 + i)) : w.tops[i].spin(), v = Math.signum(s) * 26 * (1 - Math.exp(-Math.abs(s) / 60)); angle[i] += v * dt * (hold > 0 ? 0.2 : slow); }
        for (int i = 0; i < 2 && i < w.tops.length; i++) { Top o = w.tops[i]; boolean on = bout.state != Bout.READY && !o.out; sound.hum(i, on ? (float) Math.abs(o.spin()) : 0, (float) o.lean(), (float) (o.p[0] * 4)); }
        if (bout.state != Bout.READY) lines(dt);
        if (bout.state == Bout.OVER) {
            wait += dt;
            boolean lostAll = bout.finished() && !bout.lastWon;
            if (lostAll && !bout.chain) dusk = Math.min(1, Math.max(0, (wait - 1.1f) / 0.7f)); if (lostAll && wait > 1.1f && !fell) { fell = true; sound.lose(); }
            if (prize < 0 && wait > (coach.on() ? 2.3f : bout.finished() ? 1.9f : 1.7f) && !(bout.finished() && coach.speaks(dt))) {
                if (!bout.finished()) { boolean a = asked; again(); asked = a; }
                else if (bout.lastWon && !bout.chain) { won(); }
                else if (owed == 31) { px = 0; py = 0.05f; pz = 0.5f; prizeT = 0; prizeRed = false; prize = 31; focus = 0; sound.win(); }
                else if (lostAll) { without[at] = strikes == 0 ? without[at] + 1 : 0; if (at == save.won && at < 30 && played > 1) { save.lost++; store(); } double ease = at == save.won && at < 30 ? Math.min(0.30, 0.06 * Math.max(0, save.lost - 1)) : 0; Bout b = new Bout(all[at], Design.ALL[save.top], System.nanoTime() & 0xffffff, ease); Bout old = bout; begin(b); fromOld(old); }
            }
        }
        else { fell = false; dusk = Math.max(0, dusk - dt * 1.6f); }
        if (prize >= 0) prizes(dt);
    }
    /** A lesson runs on the same tops and bowls, but nothing is won or lost. */
    private void lessonPlay(float dt) {
        World w = bout.world; float t = dt * coach.pace(); if (hold > 0) { hold -= dt; t *= 0.12f; }
        slow += ((bout.state == Bout.OVER && bout.time < 0.25 ? 0.30f : 1) - slow) * Math.min(1, dt * 3.5f); if (glideT < 1) glideT = Math.min(1, glideT + dt * 3.5f); if (glideT < 1) t = 0;
        int was = bout.state; if (bout.state != Bout.READY) bout.run(t * slow); coach.landed();
        if (was == Bout.RUN && bout.state == Bout.OVER) { w.tops[0].steer = false; coach.fell(bout.lastWon); if (!bout.lastWon) sound.miss(); }
        if (bout.state == Bout.OVER) wait += dt; shake *= (float) Math.exp(-dt * 9);
        for (int i = 0; i < w.tops.length; i++) { double s = w.tops[i].spin(), v = Math.signum(s) * 26 * (1 - Math.exp(-Math.abs(s) / 60)); angle[i] += v * dt * Math.max(0.12, coach.pace()); }
        for (int i = 0; i < 2 && i < w.tops.length; i++) { Top o = w.tops[i]; sound.hum(i, o.out ? 0 : (float) Math.abs(o.spin()), (float) o.lean(), (float) (o.p[0] * 4)); }
        lines(t);
    }
    /** How much the player has done in this match. Doing nothing, or later on never striking, brings no help after a loss. */
    private float played;
    /** A lost match ends in the dark, a lost fall does not. */
    private float dusk; private boolean fell;

    /** How much of the way from the old places is still to go, 1 to 0. */
    private float still() { float k = 1 - Math.max(0, Math.min(1, glideT)); return k * k; }
    void glideFrom(int i, float x, float y, float z) { Top t = bout.world.tops[i]; gx[i] = x - (float) t.p[0]; gy[i] = y - (float) t.p[1]; gz[i] = z + (float) t.low - (float) t.p[2]; glideT = 0; }
    private void again() { Bout b = bout; float[] x = new float[6], y = new float[6], z = new float[6]; int n = b.world.tops.length; for (int i = 0; i < n; i++) { x[i] = (float) b.world.tops[i].p[0]; y[i] = (float) b.world.tops[i].p[1]; z[i] = (float) (b.world.tops[i].p[2] - b.world.tops[i].low); } b.ready(); for (int i = 0; i < n; i++) glideFrom(i, x[i], y[i], z[i]); glideT = 0; focus = 0; fading = 0.45f; lineN = 0; hintIn = 2.5f; for (int i = 0; i < 6; i++) lastOn[i] = false; sound.gather(); }
    private void fromOld(Bout old) { for (int i = 0; i < Math.min(old.world.tops.length, bout.world.tops.length); i++) { Top t = old.world.tops[i]; glideFrom(i, (float) t.p[0], (float) t.p[1], (float) (t.p[2] - t.low)); } glideT = 0; hintIn = 2.5f; sound.gather(); }

    /** The rival's top becomes yours. */
    private void won() {
        Top o = bout.world.tops[1]; px = (float) o.p[0]; py = (float) o.p[1]; pz = (float) (o.p[2] - o.low); prizeT = 0; prizeRed = false; prize = bout.match.tops[0]; focus = 0; sound.win();
    }
    /** Keeps a won match at once; the show comes later and may be cut short. */
    private void record() {
        save.line[at] = java.util.Arrays.copyOf(line, lineN); drawn[at] = null; owed = bout.match.tops[0];
        fresh = at == save.won; if (fresh) { save.won++; save.lost = 0; save.top = owed; }
        store();
    }
    /** The won top on its way to the row, while the eye goes back to the table. */
    private int given = -1;
    /** The top this match has won, until it is handed over. */
    private int owed = -1;
    private boolean fresh;
    private void prizes(float dt) {
        prizeT += dt;
        if (!prizeRed && prizeT > 1.05f) { prizeRed = true; sound.gilt(); for (int i = 0; i < 90; i++) { double a = r() * 6.283, s = 0.10 + 0.35 * r(); dust(bx + 0.030 * Math.cos(a), by - 0.02 + 0.030 * Math.sin(a), 0.125, Math.cos(a) * s, Math.sin(a) * s, 0.1 + 0.4 * r(), true); } files.tick(0.5f); }
        if (prizeT > 2.95f) leave();
    }

    private boolean asked; private float askX, askY, askP;
    private void throwIt(float x, float y, float power) {
        // Too early: kept until the tops stand ready.
        if (bout.state == Bout.OVER) wait = 9;
        if (bout.state == Bout.OVER || glideT < 1 || zoom < 0.9f) { asked = true; askX = x; askY = y; askP = power; return; }
        asked = false; Top me = bout.world.tops[0]; int n = bout.world.tops.length; float[] ox = new float[6], oy = new float[6], oz = new float[6];
        for (int i = 0; i < n; i++) { ox[i] = (float) bout.world.tops[i].p[0]; oy[i] = (float) bout.world.tops[i].p[1]; oz[i] = (float) (bout.world.tops[i].p[2] - bout.world.tops[i].low); }
        bout.launch(x, y, power); wipe = true; lineN = 0; ran = 0; restT = 0; touched = false;
        for (int i = 0; i < n; i++) glideFrom(i, ox[i], oy[i], oz[i]);
        glideT = 0; finger = -1; titleGoes = true; if (!save.thrown) { save.thrown = true; store(); } sound.whoosh(power); files.tick(0.4f);
    }

    /** Draws what the feet leave behind. */
    private void lines(float dt) {
        World w = bout.world;
        for (int i = 0; i < w.tops.length; i++) {
            Top t = w.tops[i]; float x = (float) (t.p[0] - t.a[0] * t.low) / Stage.TRAIL, y = (float) (t.p[1] - t.a[1] * t.low) / Stage.TRAIL;
            boolean on = t.onFoot && !t.out && !t.down && glideT > 0.6f;
            if (on && lastOn[i]) {
                float ux = x - lastX[i], uy = y - lastY[i], l = (float) Math.sqrt(ux * ux + uy * uy);
                if (l > 0.004f) { marks.color(i == 0 ? 1 : 0, i == 0 ? 0 : 1, 0, 0.62f); stroke(marks, lastX[i], lastY[i], x, y, 0.0052f + (float) t.foot * 0.35f); lastX[i] = x; lastY[i] = y; }
            } else { lastX[i] = x; lastY[i] = y; }
            lastOn[i] = on;
        }
        lineWait -= dt; Top me = w.tops[0];
        if (lineWait <= 0 && lineN + 2 <= line.length && bout.state == Bout.RUN) { lineWait = 0.06f; line[lineN++] = (byte) (int) Math.max(0, Math.min(255, (me.p[0] / Stage.TRAIL * 0.5 + 0.5) * 255)); line[lineN++] = (byte) (int) Math.max(0, Math.min(255, (me.p[1] / Stage.TRAIL * 0.5 + 0.5) * 255)); }
        fadeIn += dt;
    }
    private static void stroke(Soup s, float x0, float y0, float x1, float y1, float w) {
        float ux = x1 - x0, uy = y1 - y0, l = (float) Math.sqrt(ux * ux + uy * uy) + 1e-9f, nx = -uy / l * w, ny = ux / l * w;
        s.strip(x0 - nx, y0 - ny, x0 + nx, y0 + ny, x1 - nx, y1 - ny, x1 + nx, y1 + ny);
    }

    // ---- Fingers ------------------------------------------------------------------------------------------------------
    private final float[] pt = new float[3];
    private void lean() { near(fx, fy); bout.world.tops[0].steer = true; bout.world.tops[0].tx = pt[0]; bout.world.tops[0].ty = pt[1]; ring = 1; ringX = pt[0]; ringY = pt[1]; touched = true; if (at < 6) played += 1 / 60f; }
    private float ringX, ringY;
    /** The place in the bowl under a finger. */
    private void near(float x, float y) {
        stage.cam.meet(x, y, 0.012f, pt); pt[0] -= bx; pt[1] -= by;
        double a = Math.atan2(pt[1], pt[0]), r = Math.hypot(pt[0], pt[1]), most = bout.match.dish.rim(a) * 0.90; if (r > most) { pt[0] *= most / r; pt[1] *= most / r; }
    }

    private synchronized void touches() {
        if (backAsked) { backAsked = false; if (coach.back()) { } else if (inBowl) { if (save.won == 0 && bout.state == Bout.READY) files.exit(); else { sound.tap(); leave(); } } else files.exit(); }
        while (tail != head) { int i = tail; tail = (tail + 1) % Q; one(qk[i], qi[i], qx[i], qy[i], qt[i]); }
    }

    private float unit() { return Math.min(width, height * 0.62f); }

    private void one(int kind, int id, float x, float y, double when) {
        if (kind == CANCEL) { finger = second = -1; picking = false; if (bout != null) bout.world.tops[0].steer = false; return; }
        // A finger that already lay there when a try began leads the top from then on.
        if (kind == MOVE && finger < 0 && id != second && coach.takes()) kind = DOWN;
        if (kind == DOWN) {
            if (id == finger) finger = second = -1;
            // A finger that only rests there since the last fall makes way for the next.
            if (finger >= 0 && inBowl && bout.state != Bout.RUN && !ready && prize < 0) finger = -1;
            if (finger < 0 && coach.touch(x, y)) return;
            if (finger >= 0) { if (second < 0 && inBowl) { second = id; ready2 = bout.state != Bout.RUN; zoomed = false; sx2 = sx0 = x; sy2 = sy0 = y; fx0 = fx; fy0 = fy; twoStruck = false; spread = (float) Math.hypot(x - fx, y - fy); swap(); hn = 0; past(x, y, when); swap(); } return; }
            if (sign(x, y)) return;
            finger = id; downX = fx = x; downY = fy = y; downAt = when; moved = struck = upward = false; hn = 0; past(x, y, when); glide = 0;
            picking = false;
            if (inBowl && prize >= 0) { if (prizeT > 1.4f) prizeT = Math.max(prizeT, 2.7f); return; }
            ready = inBowl && bout.state != Bout.RUN;
            if (inBowl && bout.state == Bout.OVER && wait > 0.45f) wait = 9;
            if (inBowl && bout.state == Bout.RUN) lean();
            return;
        }
        if (id == second) {
            // One finger leads and the other flicks; only when both move is it a pinch.
            sx2 = x; sy2 = y; swap(); past(x, y, when); if (bout != null && bout.state == Bout.RUN && !both()) { boolean s = struck; struck = twoStruck; strike(when); twoStruck = struck; struck = s; } swap();
            if (kind == MOVE) { pinched(); return; }
            second = -1; if (zoomed || !ready2 || bout == null || prize >= 0 || Math.hypot(x - sx0, y - sy0) < unit() * 0.025f) return;
            // The other finger throws while the first one only rests there.
            swap(); float vx = speed(0, when), vy = speed(1, when); swap(); if (!picking && canThrow()) fling(x - sx0, y - sy0, vx, vy); return;
        }
        if (id != finger) return;
        float u = unit();
        if (kind == MOVE) {
            float ox = fx, oy = fy; fx = x; fy = y; past(x, y, when);
            if (second >= 0 && both()) { pinched(); return; }
            float mx = x - downX, my = y - downY; if (!moved && Math.hypot(mx, my) > u * 0.025f) { moved = true; upward = Math.abs(my) > Math.abs(mx) * (inBowl ? downY < rowTop() ? 0.10f : 0.36f : 0.8f); }
            if (!inBowl) {
                if (moved && !upward && downY > standTop()) { picking = true; pick = clampPick(pick - (x - ox) / (width * 0.26f)); }
                else if (moved && !picking) { titleGoes = true; scroll += (y - oy) / width * WIDE * 1.12f; }
            } else if (bout.state == Bout.READY) {
                if (moved && !upward) { picking = true; pick = Math.max(save.top - 2, Math.min(save.top + 2, clampPick(pick - (x - ox) / (width * 0.24f)))); }
            } else if (bout.state == Bout.RUN) strike(when);
            return;
        }
        if (second >= 0) {
            // The other finger goes on alone.
            finger = second; second = -1; fx = downX = sx2; fy = downY = sy2; moved = struck = upward = false; ready = ready2 && !zoomed; hn = 0; past(fx, fy, when); return;
        }
        // Lifted
        past(x, y, when); fx = x; fy = y; float vx = speed(0, when), vy = speed(1, when); finger = -1;
        if (picking) { picking = false; choose(Math.round(clampPick(pick - vx / width * 0.12f * 4))); return; }
        if (!inBowl) {
            if (moved) glide = vy / width * WIDE * 1.1f; else tapTable(x, y);
        } else if (canThrow() && (bout.state == Bout.READY || moved)) {
            // A finger still down from the fall before is not a throw.
            if (!ready) return;
            float mx = x - downX, my = y - downY;
            if (moved) fling(mx, my, vx, vy);
            else { int side = beside(x, y); if (side != 0) choose(Math.round(pick) + side); else { near(x, y); throwIt(pt[0], (float) (pt[1] + bout.match.dish.rim(-Math.PI / 2)), 0.5f); } }
        } else if (bout.state == Bout.RUN) { strike(when); after = moved ? 0.10f : 0.45f; }
    }

    private boolean canThrow() { return bout.state != Bout.RUN && prize < 0 && !bout.finished(); }
    private void fling(float mx, float my, float vx, float vy) { double v = Math.hypot(vx, vy) / unit(); float ux = mx, uy = -my; if (uy < Math.abs(ux) * 0.35f) uy = Math.abs(ux) * 0.35f + 1; throwIt(ux, uy, (float) Math.max(0.15, Math.min(1, v / 3.2))); }
    /** Whether the second finger came down between falls, and whether the two have zoomed since. */
    private boolean ready2, zoomed;
    private float sx0, sy0, fx0, fy0; private boolean twoStruck;
    private boolean both() { float w = unit() * 0.03f; return Math.hypot(sx2 - sx0, sy2 - sy0) > w && Math.hypot(fx - fx0, fy - fy0) > w; }
    /** Changes the notes kept of the first finger's way for those of the second's. */
    private void swap() { float[] a = hx; hx = gxx; gxx = a; a = hy; hy = gyy; gyy = a; double[] b = ht; ht = gtt; gtt = b; int n = hn; hn = gn; gn = n; }
    private float[] gxx = new float[16], gyy = new float[16]; private double[] gtt = new double[16]; private int gn;
    private void pinched() { if (!both()) { spread = (float) Math.hypot(sx2 - fx, sy2 - fy); return; } zoomed = true; float d = (float) Math.hypot(sx2 - fx, sy2 - fy); if (spread > 1) pinch = Math.max(1, Math.min(1.8f, pinch * d / spread)); spread = d; if (bout != null) bout.world.tops[0].steer = false; }

    private void past(float x, float y, double t) { if (hn == 16) { System.arraycopy(hx, 1, hx, 0, 15); System.arraycopy(hy, 1, hy, 0, 15); System.arraycopy(ht, 1, ht, 0, 15); hn = 15; } hx[hn] = x; hy[hn] = y; ht[hn++] = t; }
    /** Pixels a second over the last moments of the finger's way. */
    private float speed(int axis, double now) {
        int i = hn - 1; while (i > 0 && now - ht[i - 1] < 0.075) i--;
        if (i >= hn - 1) return 0; double dt = Math.max(0.008, now - ht[i]); float[] h = axis == 0 ? hx : hy; return (float) ((h[hn - 1] - h[i]) / dt);
    }

    /** A quick flick throws the top that way; a slow drag only leads it. */
    private void strike(double when) {
        float u = unit(), vx = speed(0, when) / u, vy = speed(1, when) / u, v = (float) Math.hypot(vx, vy);
        if (struck) { if (v < 0.9f) struck = false; return; }
        int i = hn - 1; while (i > 0 && when - ht[i - 1] < 0.10) i--; double way = Math.hypot(hx[hn - 1] - hx[i], hy[hn - 1] - hy[i]) / u;
        if (v < 1.9f || way < 0.055f) return;
        struck = true; Top me = bout.world.tops[0]; double p = Math.min(1, 0.58 + (v - 1.9) / 3.6 * 0.42), dirY = -vy / Math.sin(stage.cam.steep), l = Math.hypot(vx, dirY);
        double tx = vx / l, ty = dirY / l;
        // A thumb is not a ruler: a flick that nearly points at a rival goes at it.
        double best = 0.45; int hit = -1; for (int k = 1; k < bout.world.tops.length; k++) { if (bout.gone(k)) continue; Top o = bout.world.tops[k]; double ax = o.p[0] + o.v[0] * 0.08 - me.p[0], ay = o.p[1] + o.v[1] * 0.08 - me.p[1], d = Math.hypot(ax, ay), cr = Math.abs(Math.atan2(tx * ay - ty * ax, tx * ax + ty * ay)); if (d < 0.22 && cr < best) { best = cr; hit = k; } }
        if (hit > 0) { Top o = bout.world.tops[hit]; double ax = o.p[0] + o.v[0] * 0.08 - me.p[0], ay = o.p[1] + o.v[1] * 0.08 - me.p[1], d = Math.hypot(ax, ay); tx = tx * 0.35 + ax / d * 0.65; ty = ty * 0.35 + ay / d * 0.65; l = Math.hypot(tx, ty); tx /= l; ty /= l; }
        me.thrust = true; me.thrustX = tx * p; me.thrustY = ty * p; flicked = true; strikes++; played += 1;
        boolean at = false; for (int k = 1; k < Math.min(4, bout.world.tops.length); k++) if (glow[k] > 0.35f && !bout.gone(k)) { Top o = bout.world.tops[k]; double ax = o.p[0] + o.v[0] * 0.08 - me.p[0], ay = o.p[1] + o.v[1] * 0.08 - me.p[1]; at |= tx * ax + ty * ay > 0.8 * Math.hypot(ax, ay); }
        coach.flicked(goldNow || glowMax() > 0.35f, at); sound.whoosh((float) p * 0.7f); files.tick(0.25f);
        for (int k = 0; k < 14; k++) dust(me.p[0] + bx - tx * me.radius, me.p[1] + by - ty * me.radius, me.p[2], -tx * (0.1 + 0.3 * r()) + (r() - .5) * .2, -ty * (0.1 + 0.3 * r()) + (r() - .5) * .2, 0.05 + 0.2 * r(), true);
    }
    private boolean flicked;
    /** A flick begun while the edge was still lit counts as one on gold. */
    private float glowMax() { float m = 0; for (int i = 1; i < 4; i++) m = Math.max(m, glow[i]); return m; }

    // ---- Choosing -----------------------------------------------------------------------------------------------------
    private float clampPick(float p) { return Math.max(-0.3f, Math.min(save.owned() - 0.7f, p)); }
    private void choose(int i) {
        i = Math.max(0, Math.min(save.owned() - 1, i)); if (i == save.top) return; save.top = i; store(); sound.pick(); files.tick(0.2f);
        if (inBowl && bout != null && bout.state == Bout.READY) { int w = bout.won, l = bout.lost; Bout b = new Bout(all[at], Design.ALL[i], System.nanoTime() & 0xffffff, bout.ease); b.won = w; b.lost = l; bout = b; b.world.ear = ear; }
    }
    /** Above this height on the screen a swipe before a throw is never meant for the row of tops. */
    private float rowTop() { float[] o = new float[3]; stage.cam.project(bx, by - (float) bout.match.dish.rim(-Math.PI / 2) + 0.01f, Dish.TABLE_F, o); return o[1]; }
    private float standTop() { return height - insetBottom - width * 0.40f; }
    /** Did a tap land on the neighbour to the left or right? */
    private int beside(float x, float y) { float[] o = new float[3]; stage.cam.project(bx, by - (float) bout.match.dish.rim(-Math.PI / 2) - 0.045f, Dish.TABLE_F, o); if (Math.abs(y - o[1]) > width * 0.11f || save.owned() < 2) return 0; return x < o[0] - width * 0.13f ? -1 : x > o[0] + width * 0.13f ? 1 : 0; }

    boolean pressed() { return finger >= 0; }
    float signSize() { return width * 0.115f; }
    boolean backSign(float x, float y) { float s = signSize(); return inBowl && y <= insetTop + s * 1.5f && x < s * 1.5f; }
    private boolean sign(float x, float y) {
        float s = signSize(), top = insetTop + s * 0.25f; if (y > top + s * 1.25f) return false;
        if (inBowl) { if (x < s * 1.5f && (save.won > 0 || bout.state != Bout.READY)) { sound.tap(); if (prize >= 0) prizeT = 9; else leave(); return true; } return false; }
        if (x > width - s * 1.35f) { save.sound = !save.sound; sound.on(save.sound, save.music); sound.tap(); store(); return true; }
        if (x > width - s * 2.6f) { save.music = !save.music; sound.on(save.sound, save.music); sound.tap(); store(); return true; }
        return false;
    }

    private void tapTable(float x, float y) {
        if (y > standTop()) { float d = (x - width / 2f) / (width * 0.26f); if (Math.abs(d) > 0.5f) choose(Math.round(pick + d)); else { sound.tap(); enter(save.won); titleGoes = true; } return; }
        float[] o = new float[3]; int best = -1; float bd = width * 0.19f;
        for (int i = 0; i < 31; i++) { stage.cam.project(bowlX(i), bowlY(i), 0.02f, o); float d = (float) Math.hypot(o[0] - x, o[1] - y); if (d < bd) { bd = d; best = i; } }
        if (best < 0) return;
        titleGoes = true;
        if (canPlay(best)) { sound.tap(); enter(best); } else { sound.no(); shut = best; shutT = 0.4f; }
    }
    private int shut = -1; private float shutT;

    // ---- Drawing ------------------------------------------------------------------------------------------------------
    private void draw() {
        // Where the eye is
        float aspect = width / (float) height;
        far.x = 0; far.y = scroll + 0.42f; far.z = 0; far.far = 3.2f; far.steep = 1.12f; far.wide = Math.max(WIDE * 0.455f, aspect * 1.05f) / far.far;
        float half = 0.2f;
        if (bout != null) {
            Dish d = bout.match.dish; half = (float) Math.max(d.rim(0) + 0.020, aspect * 0.36); near.steep = 1.10f; near.far = 2.0f;
            // Follows the fight a little; when one goes over it, looks there.
            float mx = 0, my = 0, z = 1; Top me = bout.world.tops[0];
            if (bout.state == Bout.RUN) { mx = (float) me.p[0] * 0.10f; my = (float) me.p[1] * 0.10f; }
            if (focus > 0 && focus <= bout.world.tops.length && bout.state != Bout.READY) { Top t = bout.world.tops[focus - 1]; float k = focus == 1 ? 0.2f : 0.42f; mx = (float) t.p[0] * k; my = (float) t.p[1] * k; z = focus == 1 ? 1.03f : 1.12f; float l = (float) Math.hypot(mx, my); if (l > 0.030f) { mx *= 0.030f / l; my *= 0.030f / l; } }
            if (pinch > 1.01f) { Top t = me; mx += (float) t.p[0] * (pinch - 1); my += (float) t.p[1] * (pinch - 1); z *= pinch; }
            float k = 0.045f; camX += (mx - camX) * k; camY += (my - camY) * k; camZ += (z - camZ) * k;
            near.x = bx + camX + shake * (float) Math.sin(time * 71); near.y = by + camY + 0.018f - Math.max(0, (float) d.rim(Math.PI / 2) - 0.205f) * 0.9f + shake * (float) Math.cos(time * 63); near.z = 0; near.wide = half / near.far / camZ;
        }
        float e = zoom * zoom * (3 - 2 * zoom);
        stage.cam.mix(far, near, bout == null ? 0 : e);
        // Lines first, they are drawn into their own picture.
        if (trail == null) trail = stage.trail(1024);
        if (fading > 0 && !wipe) { fading -= 1 / 60f; stage.mark(trail, 1024, marks, 0.16f); if (fading <= 0) wipe = true; }
        else if (wipe) { stage.wipe(trail, 1024); wipe = false; fading = 0; marks.clear(); fadeIn = 0; }
        else { stage.mark(trail, 1024, marks, fadeIn > 0.25f ? 0.030f : 0); if (fadeIn > 0.25f) fadeIn = 0; }
        for (int i = 0; i < 31; i++) if (i < 30 && save.line[i] != null && drawn[i] == null && (i != at || bout == null) && visible(i)) { old(i); since[i] = time; }
        stage.begin(width, height, 0.02f, 0.015f, 0.012f); stage.noShade();
        if (bout != null) for (int i = 0; i < bout.world.tops.length && i < 4; i++) { stage.shadow(i, bout.world.tops[i], bx, by); if (glideT < 1) { float g = still(); stage.shade[i * 4] += gx[i] * g; stage.shade[i * 4 + 1] += gy[i] * g; } }
        float[] o = new float[3]; stage.cam.meet(width / 2f, height, 0, o); float y0 = o[1]; stage.cam.meet(width / 2f, 0, 0, o); float y1 = o[1];
        for (int p = -1; p < 6; p++) { float y = p * LONG_PLACE; if (y > y1 + 0.1f || y + LONG_PLACE < y0 - 0.1f) continue; float k = p < 0 ? 1 : lit[p]; stage.table(p < 0 ? 4 : p > 4 ? 0 : p, -WIDE / 2, y, WIDE, 0.45f + 0.47f * k, (0.70f + 0.30f * k) * (1 - (p == 5 ? 0.5f : 0.36f) * (bout == null ? 0 : e)), p == 5 ? k : 0); if (y > y0 && y < y1) seam(y); }
        // Wide screens show what lies beside the table's middle.
        for (int i = 0; i < 31; i++) {
            if (i == at && bout != null || !visible(i) || i == 30 && !open30()) continue;
            if (small[i] == null) small[i] = stage.bowl(all[i].dish, all[i].place, false);
            float b = light(i); stage.lines = Math.min(1, (time - since[i]) * 1.4f); stage.dish(small[i], bowlX(i), bowlY(i), drawn[i], (i == save.won ? 1.35f + 0.20f * (float) Math.sin(time * 2.6) : 0.9f) * b, 0.30f + 0.70f * b);
        }
        if (bout != null) { if (bowl == null) bowl = stage.bowl(all[at].dish, all[at].place, true); stage.lines = inBowl ? 1 : Math.min(1, zoom * 1.5f); stage.dish(bowl, bx, by, trail, 0.80f, 1); }
        boolean once = coach.reel.on(); if (once) { coach.reel.pose(angle); reelEdge(); }
        tops(); if (once) coach.reel.back(angle);
        stage.loose(bands, Stage.BANDS, false, false, time);
        for (int i = 0; i < D; i++) if (dl[i] > 0) { float g = 0.75f + 0.5f * (float) Math.abs(Math.sin(time * 19 + i * 1.7)); if (dm[i]) soup.color(1.0f * g, 0.76f * g, 0.34f * g, Math.min(1, dl[i] * 2)); else soup.color(0.66f * g, 0.95f * g, 0.90f * g, Math.min(1, dl[i] * 2)); soup.grain(dx[i], dy[i], dz[i], 0.0011f + 0.0006f * (i % 3), du[i] * 0.010f, dv[i] * 0.010f, dw[i] * 0.010f); }
        stage.loose(soup, Stage.GRAINS, false, false, time);
        over();
    }

    /** While a fall is shown again the edge lights up as it did then. */
    private void reelEdge() {
        World w = bout.world; for (int i = 0; i < 4; i++) glow[i] = 0; if (bout.lastWon) { for (int i = 1; i < w.tops.length; i++) { double v = w.open(w.tops[0], w.tops[i], rimAt); if (v > 0) { glow[i] = 1; glowAt[i] = (float) rimAt[0]; } } }
        else for (int i = 1; i < w.tops.length; i++) if (w.open(w.tops[i], w.tops[0], rimAt) > 0) { glow[0] = 1; glowAt[0] = (float) rimAt[0]; }
    }
    private void seam(float y) { float k = 1 - 0.75f * zoom; bands.color(k, 0.74f * k, 0.32f * k, 0.9f); bands.piece(-WIDE / 2, y - 0.0022f, Dish.TABLE_F + 0.0005f, -WIDE / 2, y + 0.0022f, Dish.TABLE_F + 0.0005f, WIDE / 2, y - 0.0022f, Dish.TABLE_F + 0.0005f, WIDE / 2, y + 0.0022f, Dish.TABLE_F + 0.0005f, 0, 30, 1, 1); }
    private boolean visible(int i) { float[] o = new float[3]; stage.cam.update(width, height); stage.cam.project(bowlX(i), bowlY(i), 0, o); float r = 0.26f / (stage.cam.wide * stage.cam.far) * width / 2; return o[0] > -r && o[0] < width + r && o[1] > -r && o[1] < height + r; }
    /** How brightly a bowl is lit: those won and the next one fully, those to come faintly. */
    private float light(int i) { if (i == 30) return 1; return Math.max(0.48f, Math.min(1, shownBowl - i + 1)); }

    /** Draws the line of a fight won earlier into its bowl. */
    private void old(int i) {
        int[] t = stage.trail(512); byte[] l = save.line[i]; Soup s = new Soup(); int n = l.length / 2; float[] x = new float[n], y = new float[n];
        for (int k = 0; k < n; k++) { x[k] = (l[k * 2] & 255) / 127.5f - 1; y[k] = (l[k * 2 + 1] & 255) / 127.5f - 1; }
        s.color(1, 0, 0, 0.9f);
        for (int k = 0; k + 1 < n; k++) {
            float ax = x[Math.max(0, k - 1)], ay = y[Math.max(0, k - 1)], ex = x[Math.min(n - 1, k + 2)], ey = y[Math.min(n - 1, k + 2)], lx = x[k], ly = y[k];
            for (int q = 1; q <= 6; q++) { float u = q / 6f, u2 = u * u, u3 = u2 * u, nx = 0.5f * (2 * x[k] + (x[k + 1] - ax) * u + (2 * ax - 5 * x[k] + 4 * x[k + 1] - ex) * u2 + (3 * x[k] - ax - 3 * x[k + 1] + ex) * u3), ny = 0.5f * (2 * y[k] + (y[k + 1] - ay) * u + (2 * ay - 5 * y[k] + 4 * y[k + 1] - ey) * u2 + (3 * y[k] - ay - 3 * y[k + 1] + ey) * u3); stroke(s, lx, ly, nx, ny, 0.011f); lx = nx; ly = ny; }
        }
        stage.mark(t, 512, s, 0); drawn[i] = t;
    }

    private final double[] up = {0, 0, 1};
    private void tops() {
        for (int pass = 0; pass < 2; pass++) {
            for (int i = 0; i < 31; i++) {
                if (i == at && bout != null || !visible(i) || i < save.won) continue;
                Design d = i == 30 ? Design.ALL[31] : Design.ALL[all[i].tops[0]]; float b = light(i); if (i == 30) { if (!open30()) continue; b = 1; }
                Dish h = all[i].dish; int n = i == 30 ? 1 : all[i].tops.length;
                for (int k = 0; k < n; k++) {
                    Design q = i == 30 ? d : Design.ALL[all[i].tops[k]]; double r = n == 1 ? 0 : 0.055, a = 0.6 + k * 2 * Math.PI / n + time * 0.25, x = r * Math.cos(a) + (i == shut && shutT > 0 ? 0.006 * Math.sin(shutT * 40) : 0), y = r * Math.sin(a), wob = 0.10; double[] ax = {wob * Math.sin(time * 2.1 + i), wob * Math.cos(time * 2.1 + i), 0.995};
                    double z = h.height(x, y), turn = b > 0.5 ? time * 9 * q.hand : 0.4;
                    if (pass == 0) { double[] m = new double[3]; h.normal(x, y, m); stage.top(q, ground(q.id), bowlX(i) + x, bowlY(i) + y, z, ax, turn, 0, 1, false, m, 0.8f * b, 0.28f); }
                    else stage.top(q, ground(q.id), bowlX(i) + x, bowlY(i) + y, z, ax, turn, 40, 1, false, null, 0.16f + 0.84f * b, 1);
                }
            }
            if (bout == null) continue;
            World w = bout.world; float g = still(), arc = glideT >= 1 || glideT <= 0 ? 0 : 0.058f * 4 * glideT * (1 - glideT);
            for (int i = 0; i < w.tops.length; i++) {
                if (i == 1 && (prize >= 0 && prize != 31 || given >= 0 && given != 31 || taken)) continue; stage.size = inBowl ? 1 : Math.min(1, zoom * 1.6f);
                Top t = w.tops[i]; if (i == 0 && bout.state == Bout.READY) continue;
                double x = t.p[0], y = t.p[1], z = t.p[2]; t.p[0] += gx[i] * g; t.p[1] += gy[i] * g; t.p[2] += gz[i] * g + arc;
                if (bout.state == Bout.READY) { t.p[2] = Dish.TABLE + t.low + (z + gz[i] - Dish.TABLE - t.low) * g + arc; double s = 0.10 * Math.sin(time * 2.4 + i * 2); t.a[0] = s; t.a[1] = 0.05 * Math.cos(time * 1.9 + i); t.a[2] = Math.sqrt(1 - t.a[0] * t.a[0] - t.a[1] * t.a[1]); }
                boolean solo = i > 0;
                stage.top(bout.design[i], solo ? ground(bout.design[i].id) : 0, t, bx, by, angle[i], true, pass == 0 ? (bout.state == Bout.READY || glideT < 1 ? flat : w.dish) : null);
                t.p[0] = x; t.p[1] = y; t.p[2] = z;
            }
        }
        stage.size = 1;
        if (bout != null) { stand(true); if (bout.state != Bout.READY) { rims(); rings(); } if (coach.lesson < 0) studs(); hints(); if (prize >= 0 || given >= 0) prizeTop(); }
    }
    private final Dish flat = new Dish(); { flat.radius = 0.0001; flat.build(); }

    /** Your tops side by side: outside the near rim before a throw. */
    private void stand(boolean room) {
        boolean going = bout.state == Bout.RUN && glideT < 1 && ran < 1; if (bout.state != Bout.READY && !going) return;
        float y = by - (float) bout.match.dish.rim(-Math.PI / 2) - 0.045f, g = still();
        float back = 0, side = 0; if (finger >= 0 && moved && upward) { back = Math.max(-0.02f, Math.min(0.03f, (downY - fy) / width * 0.10f)); side = Math.max(-0.02f, Math.min(0.02f, (fx - downX) / width * 0.08f)); }
        for (int i = Math.max(0, (int) pick - 2); i <= Math.min(save.owned() - 1, (int) pick + 3); i++) {
            float d = i - pick, k = Math.max(0, 1 - Math.abs(d)), x = bx + d * 0.090f, yy = y - 0.012f * Math.min(1, Math.abs(d)); if (Math.abs(d) > 2.4f) continue;
            float s = 0.80f + 0.20f * k, z = Dish.TABLE_F, bright = 0.50f + 0.50f * k; if (going) { if (i == save.top) continue; s *= Math.max(0, 1 - glideT * 1.6f); if (s < 0.05f) continue; }
            s *= Math.min(1, 0.02f + zoom * 1.25f); if (i == save.top) { x += gx[0] * g + side; yy += gy[0] * g + back; Top me = bout.world.tops[0]; float arc = glideT >= 1 || glideT <= 0 ? 0 : 0.058f * 4 * glideT * (1 - glideT); z += ((float) (gz[0] + me.p[2] - me.low) - Dish.TABLE_F) * g + arc + 0.008f * k * (1 - g); } else if (!going && bout.won + bout.lost > 0) s *= Math.max(0.02f, Math.min(1, glideT));
            double[] a = {0.07 * Math.sin(time * 1.7 + i) * k, 0.05 * Math.cos(time * 1.5 + i) * k, 0.996}; double turn = i * 0.7 + time * 0.8 * k;
            stage.top(Design.ALL[i], 0, x, yy, 2 * Dish.TABLE - z, a, turn, 0, s, false, up, 0.8f * bright, 0.28f);
            stage.top(Design.ALL[i], 0, x, yy, z, a, turn, 0, s, true, null, bright, 1);
        }
    }

    /** What is left of each top's spin, as a ring lying in the bowl around it. */
    private void rings() {
        Dish d = bout.match.dish;
        for (int i = 0; i < bout.world.tops.length; i++) {
            if (bout.gone(i)) continue; Top t = bout.world.tops[i]; float life = (float) t.life(), g = still(); if (g > 0.4f) continue;
            float cx = (float) (t.p[0] - t.a[0] * t.low * 0.5) + gx[i] * g, cy = (float) (t.p[1] - t.a[1] * t.low * 0.5) + gy[i] * g, r = (float) t.radius * 1.34f, w = 0.0021f, pulse = life < 0.25f ? 0.65f + 0.35f * (float) Math.sin(time * 13) : 1; if (bout.state == Bout.OVER && prize < 0 && given < 0) pulse *= Math.max(0, Math.min(1, (1.6f - wait) / 0.4f)); if (prize >= 0 || given >= 0) continue;
            if (i == 0) bands.color(1.0f, 0.70f, 0.26f, 0.95f * pulse); else bands.color(0.62f, 0.93f, 0.88f, 0.95f * pulse);
            band(d, cx, cy, r, w, (float) Math.PI / 2, (float) (Math.PI * 2 * life) * -t.hand, 44, 0.0016f);
        }
        if (ring > 0 && bout.state == Bout.RUN) { bands.color(1.0f, 0.78f, 0.40f, 0.38f * ring); band(d, ringX, ringY, 0.030f + 0.004f * (float) Math.sin(time * 9), 0.0016f, 0, 6.2832f, 40, 0.0014f); }
    }
    private void band(Dish d, float cx, float cy, float r, float w, float from, float turn, int n, float lift) {
        float[] a = new float[3], b = new float[3], c = new float[3], e = new float[3];
        for (int k = 0; k < n; k++) {
            float t0 = from + turn * k / n, t1 = from + turn * (k + 1) / n;
            on(d, cx, cy, t0, r - w, lift, a); on(d, cx, cy, t0, r + w, lift, b); on(d, cx, cy, t1, r - w, lift, c); on(d, cx, cy, t1, r + w, lift, e);
            float l0 = t0 * r * 9, l1 = t1 * r * 9; bands.piece(a[0], a[1], a[2], b[0], b[1], b[2], c[0], c[1], c[2], e[0], e[1], e[2], l0, l1, 1, 1);
        }
    }
    private void on(Dish d, float cx, float cy, float t, float r, float lift, float[] o) { float x = cx + r * (float) Math.cos(t), y = cy + r * (float) Math.sin(t); boolean in = d.inside(x, y) > 0; o[0] = x + bx; o[1] = y + by; if (in) o[2] = (float) d.height(x, y) + lift; else { double a = Math.atan2(y, x), q = d.rim(a) * 0.995; o[2] = (float) d.height(q * Math.cos(a), q * Math.sin(a)) + lift; } }

    /** Falls won, as beads set on the rim: yours on the near side, the rival's on the far side. */
    private void studs() {
        Dish d = bout.match.dish; int n = bout.match.falls;
        if (bout.chain) {
            int show = Math.max(Save.LONG, Math.max(save.best, bout.beaten)); for (int i = 0; i < Math.min(60, show); i++) { double a = -Math.PI / 2 + (i + 1) * 2 * Math.PI / 60 ; stud(d, a, i < bout.beaten, true, i == Save.LONG - 1 ? 0.0072f : 0.0042f); } return; }
        if (n < 2) return;
        for (int s = 0; s < 2; s++) for (int i = 0; i < n; i++) { double a = (s == 0 ? -Math.PI / 2 : Math.PI / 2 + (bout.match.tops.length % 2 == 1 ? 0.44 : 0)) + (i - (n - 1) / 2.0) * 0.13 * (s == 0 ? 1 : -1); int have = s == 0 ? bout.won : bout.lost; stud(d, a, i < have, s == 0, 0.0078f + (i == have - 1 && bout.state == Bout.OVER ? 0.004f * (float) Math.sin(Math.min(3.14, bout.time * 6)) : 0)); }
    }
    private void stud(Dish d, double a, boolean full, boolean mine, float r) {
        double q = d.rim(a) + 0.0040; float x = (float) (Math.cos(a) * q) + bx, y = (float) (Math.sin(a) * q) + by, z = (float) d.height(Math.cos(a) * d.rim(a), Math.sin(a) * d.rim(a)) + 0.0050f;
        soup.color(0.02f, 0.012f, 0.01f, 1); disc(x, y, z, r * 1.3f); if (full) { if (mine) soup.color(0.95f, 0.20f, 0.10f, 1); else soup.color(0.62f, 0.95f, 0.90f, 1); disc(x, y, z + 0.0004f, r); soup.color(1, 0.95f, 0.85f, 0.85f); disc(x - r * 0.25f, y + r * 0.3f, z + 0.0008f, r * 0.28f); }
        else { soup.color(0.16f, 0.10f, 0.06f, 1); disc(x, y, z + 0.0004f, r * 0.85f); }
    }
    private void disc(float x, float y, float z, float r) { r *= 1.25f; soup.lying(x, y, z, r); }

    /** A gold glint wanders over the low places in the rim while the word speaks of them. */
    private void gaps() {
        Dish d = bout.match.dish; float p = 0.35f + 0.65f * (float) Math.abs(Math.sin(time * 3)); bands.color(1, 0.80f, 0.42f, 0.9f * p * wordT);
        for (int k = 0; k < d.gaps; k++) {
            double mid = d.first + k * 2 * Math.PI / d.gaps; int n = 10; float[] o = new float[12];
            for (int i = 0; i < n; i++) {
                for (int e = 0; e < 2; e++) for (int w = 0; w < 2; w++) { double a = mid + ((i + e) / (double) n - 0.5) * d.wide * 1.6, r = d.rim(a) + (w == 0 ? -0.0030 : 0.0030); int j = (e * 2 + w) * 3; o[j] = (float) (r * Math.cos(a)) + bx; o[j + 1] = (float) (r * Math.sin(a)) + by; o[j + 2] = (float) d.height(d.rim(a) * Math.cos(a), d.rim(a) * Math.sin(a)) + 0.004f; }
                bands.piece(o[0], o[1], o[2], o[3], o[4], o[5], o[6], o[7], o[8], o[9], o[10], o[11], i, i + 1, 1, 1);
            }
        }
    }
    private void hints() {
        if (word == GAPS && wordT > 0) gaps();
        if (coach.lesson >= 0) { teach(); return; }
        // Before the first throw a streak of gold shows the way; later a ring shows where a finger could go.
        float idle = -hintIn;
        if (bout.state == Bout.READY && finger < 0 && zoom > 0.95f && glideT >= 1 && (idle > 0 && !save.thrown || idle > 6)) {
            float y0 = -(float) bout.match.dish.rim(-Math.PI / 2) - 0.02f, y1 = 0.05f, t = (idle % 1.7f) / 1.25f; if (t < 1.25f) streak(0, y0, 0, y1, t);
        }
        if (bout.state == Bout.RUN && !touched && ran > 1.6f && save.won < 2 && finger < 0) {
            Top o = bout.world.tops[1]; if (!bout.gone(1)) { float p = (ran % 1.1f) / 1.1f; bands.color(1, 0.80f, 0.42f, 0.9f * (1 - p)); band(bout.match.dish, (float) o.p[0], (float) o.p[1], 0.052f - 0.022f * p, 0.0022f, 0, 6.2832f, 40, 0.002f); }
        }
        if (bout.state == Bout.RUN && coach.lesson < 0 && glowMax() > 0.3f && (save.won >= 1 && save.golds < 4 || dull())) {
            Top a = bout.world.tops[0], o = bout.world.tops[1]; double d = Math.hypot(o.p[0] - a.p[0], o.p[1] - a.p[1]); if (!bout.gone(1) && d < 0.16) { float t = (ran % 1.0f) / 0.7f; if (t < 1.25f) streak((float) a.p[0], (float) a.p[1], (float) (a.p[0] + (o.p[0] - a.p[0]) * 1.5), (float) (a.p[1] + (o.p[1] - a.p[1]) * 1.5), t); }
        }
    }
    /** In a lesson: a streak towards a rival that can be struck, or a ring in the middle to hold. */
    private void teach() {
        Top a = bout.world.tops[0]; if (bout.state != Bout.RUN || glideT < 1) return; float t = (time % 0.9f) / 0.65f;
        if (goldNow && coach.shows()) for (int i = 1; i < bout.world.tops.length; i++) if (glow[i] > 0.3f && !bout.gone(i) && t < 1.25f) { Top o = bout.world.tops[i]; streak((float) a.p[0], (float) a.p[1], (float) (a.p[0] + (o.p[0] - a.p[0]) * 1.5), (float) (a.p[1] + (o.p[1] - a.p[1]) * 1.5), t); break; }
        if (coach.points() && finger < 0) { float p = (time % 1.1f) / 1.1f; bands.color(1, 0.80f, 0.42f, 0.9f * (1 - p)); band(bout.match.dish, 0, 0, 0.052f - 0.022f * p, 0.0026f, 0, 6.2832f, 40, 0.002f); }
    }
    private void streak(float x0, float y0, float x1, float y1, float t) {
        Dish d = bout.match.dish; int n = 26; float ux = x1 - x0, uy = y1 - y0, l = (float) Math.hypot(ux, uy); ux /= l; uy /= l;
        for (int k = 0; k < n; k++) {
            float a = k / (float) n, b = (k + 1) / (float) n, w = 0.0065f; float ka = Math.max(0, 1 - Math.abs(a - t) * 3.2f), kb = Math.max(0, 1 - Math.abs(b - t) * 3.2f); if (a > t) ka = Math.max(0, 1 - (a - t) * 14); if (b > t) kb = Math.max(0, 1 - (b - t) * 14); if (ka + kb <= 0) continue;
            float ax = x0 + (x1 - x0) * a, ay = y0 + (y1 - y0) * a, cx = x0 + (x1 - x0) * b, cy = y0 + (y1 - y0) * b, za = z(d, ax, ay), zb = z(d, cx, cy), wa = w * (0.3f + 0.7f * ka), wb = w * (0.3f + 0.7f * kb);
            bands.color(1, 0.80f, 0.40f, 1); bands.piece(ax + bx + uy * wa, ay + by - ux * wa, za, ax + bx - uy * wa, ay + by + ux * wa, za, cx + bx + uy * wb, cy + by - ux * wb, zb, cx + bx - uy * wb, cy + by + ux * wb, zb, a * 2, b * 2, ka, kb);
        }
    }
    private float z(Dish d, float x, float y) { return (d.inside(x, y) > 0 ? (float) d.height(x, y) : (float) d.height(0, -d.rim(-Math.PI / 2)) + 0.004f) + 0.003f; }

    private void prizeTop() {
        float t = Math.min(1, prizeT / 0.9f); t = t * t * (3 - 2 * t); float q = Math.max(0, Math.min(1, (prizeT - 2.35f) / 0.6f)); q = q * q;
        float x = px * (1 - t), y = py * (1 - t) - 0.02f * t, z = pz + (0.10f - pz) * t, s = 1 + 1.35f * t; y += (-(float) bout.match.dish.rim(-Math.PI / 2) - 0.045f - y) * q; z += (Dish.TABLE_F - z) * q; s += (1.1f - s) * q; z += 0.24f * q * (1 - q);
        int top = prize >= 0 ? prize : given; if (prize < 0) { s *= Math.max(0, Math.min(1, zoom * 2.2f - 1)); if (s < 0.03f) return; }
        Top o = bout.world.tops[1]; double k = Math.min(1, prizeT * 2), ax = o.a[0] * (1 - k) + 0.10 * Math.sin(time * 1.8) * k, ay = o.a[1] * (1 - k) - 0.10 * k, az = Math.sqrt(Math.max(0.01, 1 - ax * ax - ay * ay));
        stage.top(Design.ALL[top], prizeRed ? 0 : ground(top), x + bx, y + by, z, new double[]{ax, ay, az}, angle[1] + prizeT * 2.6, 0, s, true, null, 1.08f, 1);
    }

    /** Signs and the row of tops, laid over the picture. */
    private void over() {
        float s = signSize(), top = insetTop + s * 0.25f, m = 1 - (bout == null ? 0 : zoom);
        if (dusk > 0) { soup.color(0.012f, 0.008f, 0.007f, 0.92f * dusk); soup.shade(0, 0, width, height, 1, 1); stage.loose(soup, Stage.GRAINS, true, false, time); }
        if (m > 0.02f) {
            // Your tops at the near edge of the table.
            float y0 = standTop(), h = height; soup.color(0.012f, 0.008f, 0.007f, 0.94f * m);
            soup.shade(0, y0 - width * 0.10f, width, y0 + width * 0.06f, 0, 1); soup.shade(0, y0 + width * 0.06f, width, h, 1, 1); stage.loose(soup, Stage.GRAINS, true, false, time);
            float[] o = new float[3];
            for (int i = Math.max(0, (int) pick - 2); i <= Math.min(save.owned() - 1, (int) pick + 3); i++) {
                float d = i - pick, k = Math.max(0, 1 - Math.abs(d)); if (Math.abs(d) > 2.5f) continue; stage.cam.meet(width / 2f + d * width * 0.26f, y0 + width * 0.235f + (1 - m) * width * 0.5f, 0.30f, o);
                float size = (2.2f + 1.0f * k) * stage.cam.wide * stage.cam.far / (WIDE / 2) ; double[] a = {0.08 * Math.sin(time * 1.6 + i) * k, 0.06 * Math.cos(time * 1.3 + i) * k, 0.995};
                stage.top(Design.ALL[i], 0, o[0], o[1], 0.30, a, i * 0.7 + time * 1.4 * k, 0, size, true, null, 0.45f + 0.60f * k, 1);
            }
        }
        if (inBowl || zoom > 0.5f) { if (save.won > 0 || bout != null && bout.state != Bout.READY) { soup.color(0.012f, 0.008f, 0.007f, 0.6f * zoom); soup.quad(s * -0.1f, top - s * 0.45f, s * 1.7f, top + s * 1.35f, 0, 0, 1, 1); stage.loose(soup, Stage.GRAINS, true, false, time); icon(0, s * 0.30f, top, s, 0.75f * zoom); } }
        if (m > 0.02f && title <= 0.9f) { soup.color(0.012f, 0.008f, 0.007f, 0.80f * m); soup.shade(0, 0, width, top + s * 1.1f, 1, 0.9f); soup.shade(0, top + s * 1.1f, width, top + s * 2.2f, 0.9f, 0); stage.loose(soup, Stage.GRAINS, true, false, time); }
        if (m > 0.02f) { icon(save.sound ? 1 : 2, width - s * 1.25f, top, s, m); icon(save.music ? 3 : 4, width - s * 2.45f, top, s, m); }
        if (title > 0.01f) { float w = Math.min(width, (height - width) * 0.85f) * 0.86f, x = (width - w) / 2, y = insetTop + s * (1.7f - 0.9f * zoom), hh = w * 300 / 1024f; { soup.color(0.012f, 0.008f, 0.007f, 0.86f * title); soup.shade(0, 0, width, y + hh * 0.7f, 1, 1); soup.shade(0, y + hh * 0.7f, width, y + hh * 1.5f, 1, 0); stage.loose(soup, Stage.GRAINS, true, false, time); if (m > 0.02f) { icon(save.sound ? 1 : 2, width - s * 1.25f, top, s, m); icon(save.music ? 3 : 4, width - s * 2.45f, top, s, m); } } signs.color(1, 1, 1, Math.min(1, title)); signs.quad(x, y, x + w, y + hh, 0, 0, 1, 300 / 1024f); }
        gifts(m); words(); stage.loose(soup, Stage.GRAINS, true, false, time);
        stage.loose(signs, Stage.SIGNS, true, false, time);
        if (m > 0.02f) coach.sign(m); else if (inBowl) coach.sign(0.8f * zoom); coach.draw();
        shutT = Math.max(0, shutT - 0.016f);
    }
    /** Two or three words where they help: what to do and what to aim for in the first bowls, and how a fall and a match ended. */
    private static final String[] WORDS = {"Swipe up", "Hold to steer", "Knock it out", "Gold edge: flick!", "Let go to rest", "Or outlast it", "Aim for low edges", "First to two", "Your point", "Their point", "Spin ran out", "You're out", "You win", "You lose", "Beat eight"};
    static final int SWIPE = 0, HOLD = 1, KNOCK = 2, FLICK = 3, REST = 4, OUTLAST = 5, GAPS = 6, TWO = 7, MINE = 8, THEIRS = 9, RAN = 10, OUT = 11, WIN = 12, LOSE = 13, EIGHT = 14;
    private int word = -1; private float wordT;
    private int wanted() {
        if (bout == null || !inBowl || prize >= 0 || coach.talks()) return -1;
        Top me = bout.world.tops[0]; boolean first = at == save.won || bout.chain;
        if (bout.state == Bout.READY) {
            if (zoom < 0.95f || glideT < 1 || !first || bout.won + bout.lost > 0) return -1;
            return at == 0 ? SWIPE : at == 3 ? TWO : at == 6 ? GAPS : bout.chain ? EIGHT : -1;
        }
        if (bout.state == Bout.RUN) {
            if (dull() && glowMax() > 0.3f) return FLICK;
            // Rest is spoken of for two seconds in a fall, so that it does not hide the rest of the lesson.
            if (at <= 5 && restT < 2 && (restT > 0 || me.strain > 0.6 && finger >= 0 || me.tired > 1.2)) return REST;
            if (!first || at > 5 || ran < 0.3f) return -1;
            if (at < 2 && ran > 0.3f && ran < 2.4f) return at == 0 ? KNOCK : OUTLAST;
            if (at == 0 && !touched) return HOLD;
            return at > 0 && save.golds < 4 && glowMax() > 0.3f ? FLICK : -1;
        }
        if (bout.chain) return me.out ? OUT : RAN;
        if (bout.finished() && wait > 0.9f && !coach.on()) return bout.lastWon ? WIN : LOSE;
        if (coach.on()) return wait < 0.25f ? -1 : bout.lastWon ? bout.match.falls > 1 ? MINE : WIN : bout.match.falls > 1 ? THEIRS : LOSE;
        if (save.won > 8 || bout.match.falls < 2 && !bout.lastWon && wait > 0.9f) return -1;
        return bout.lastWon ? bout.match.falls > 1 && wait > 0.25f ? MINE : -1 : wait < 0.9f ? me.out ? OUT : RAN : THEIRS;
    }
    /** Matches lost in this bowl without a single strike, and the strikes in this match: after two the hint to strike comes back. */
    private int strikes; private final int[] without = new int[31];
    /** How long the word about resting has stood in this fall. */
    private float restT;
    private boolean dull() { return without[at] >= 2 && strikes == 0 && ran > 0.6f; }
    private void words() {
        if (coach.talks()) { wordT = 0; word = -1; return; }
        int w = wanted(); float step = 1 / 60f; if (word == REST) restT += step; if (w != word) { wordT -= step * 6; if (wordT <= 0) { word = w; wordT = 0; } } else wordT = Math.min(1, wordT + step * 5);
        if (word < 0 || wordT <= 0) return;
        float u = Math.min(width, height * 0.62f), size = u * 0.062f, y; float[] o = new float[3];
        if (word == TWO || word == GAPS || word == EIGHT) { stage.cam.project(bx, by - 0.01f, 0, o); y = o[1]; }
        else { stage.cam.project(bx, by - (float) bout.match.dish.rim(-Math.PI / 2) - (word == SWIPE ? 0.115f : 0.075f), Dish.TABLE_F, o); y = Math.min(o[1], height - insetBottom - size * 1.6f); }
        float a = wordT * wordT * (3 - 2 * wordT); String why = word == MINE || word == THEIRS || word == WIN || word == LOSE || word == OUT ? coach.reason() : null;
        coach.w.say(why == null ? WORDS[word] : WORDS[word] + "\n" + why, width / 2f, y, u * 0.92f, size, a); stage.loose(coach.w.soup, Stage.PRINT, true, false, time);
    }
    /** What the chosen top is good at, in gold petals: how long it spins, how fast it runs, how hard it strikes. */
    private void gifts(float m) {
        float show = bout == null ? m : bout.state == Bout.READY ? Math.min(1, zoom * 1.4f - 0.4f) * Math.max(0, Math.min(1, glideT)) : bout.state == Bout.RUN && ran < 0.5f && inBowl ? Math.max(0, 1 - glideT) : m; if (show < 0.03f || title > 0.5f && save.won == 0 || save.owned() < 2) return;
        Design d = Design.ALL[Math.max(0, Math.min(save.owned() - 1, Math.round(pick)))]; float near = 1 - 2 * Math.abs(pick - Math.round(pick)), u = width * 0.040f, y; float[] o = new float[3];
        if (bout != null && zoom > 0.5f) { stage.cam.project(bx, by - (float) bout.match.dish.rim(-Math.PI / 2) - 0.112f, Dish.TABLE_F, o); y = Math.min(o[1], height - insetBottom - u * 1.4f); } else y = standTop() + width * 0.045f;
        float w = width, q = show * 0.85f; soup.color(0.012f, 0.008f, 0.007f, 1); if (bout != null && zoom > 0.5f) { soup.shade(0, y - u * 2.4f, w, y - u * 1.2f, 0, q); soup.shade(0, y - u * 1.2f, w, y + u * 1.2f, q, q); soup.shade(0, y + u * 1.2f, w, y + u * 2.4f, q, 0); }
        for (int k = 0; k < 3; k++) {
            float x = width * (0.5f + (k - 1) * 0.285f) - u * 2.9f; int n = d.gift(k); signs.color(1, 1, 1, show * (0.35f + 0.65f * near));
            icon(5 + k, x - u * 1.0f, y - u * 1.2f, u * 2.4f, show * (0.35f + 0.65f * near));
            coach.w.line(GIFT[k], x + u * 3.8f, y - u * 1.02f, u * 0.92f, 1, 0.82f, 0.46f, show * (0.35f + 0.65f * near));
            for (int i = 0; i < 5; i++) { float r = u * 0.42f, px = x + u * (1.95f + i * 0.92f); soup.color(i < n ? 1.0f : 0.20f, i < n ? 0.74f : 0.14f, i < n ? 0.32f : 0.08f, show * (0.35f + 0.65f * near)); soup.quad(px - r, y - r, px + r, y + r, 0, 0, 1, 1); }
        }
        stage.loose(soup, Stage.GRAINS, true, false, time); stage.loose(coach.w.soup, Stage.PRINT, true, false, time);
    }
    private static final String[] GIFT = {"Spin", "Speed", "Power"};
    void icon(int i, float x, float y, float s, float a) { signs.color(1, 1, 1, a); signs.quad(x, y, x + s, y + s, i * 0.125f, 0.375f, (i + 1) * 0.125f, 0.5f); }

    // ---- For checks ---------------------------------------------------------------------------------------------------
    public String where() { return coach.where().length() > 0 ? coach.where() : !inBowl ? "table " + save.won : prize >= 0 ? "prize" : (bout.state == Bout.READY ? "ready" : bout.state == Bout.RUN ? "run" : "over") + " bowl " + (at + 1) + " " + bout.won + ":" + bout.lost; }
    Match match() { return bout == null ? null : bout.match; }
    /** The place on the screen of a top (or, for -1, of the bowl's middle). */
    public float[] spot(int i) { float[] o = new float[3]; if (bout == null) return o; if (i < 0) stage.cam.project(bx, by, 0, o); else { Top t = bout.world.tops[i]; stage.cam.project((float) t.p[0] + bx, (float) t.p[1] + by, (float) t.p[2], o); } return o; }
    public boolean lit() { return goldNow; }
    public Bout fight() { return bout; }
    public void go(int bowl) { titleGoes = true; if (bowl < 0) leave(); else { open(bowl); zoom = 1; } }
}
