package cut.game;

import cut.audio.Sound;
import cut.gfx.Art;
import cut.gfx.Beast;
import cut.gfx.Look;
import cut.gfx.Rope;
import cut.gfx.Sky;
import cut.sim.Duel;
import cut.sim.Kite;
import cut.sim.Pilot;
import cut.sim.Rhythm;

/** One match: kites go up, lines cross, one is cut, and the next goes up, until one side has cut enough. */
final class Match implements Duel.Ear {
    static final int RISE = 0, FIGHT = 1, FALL = 2, OVER = 3, LOOK = 4;
    final Duel d;
    final Look[] looks;
    final Beast[] beasts;
    final int n;
    /** Kites to cut, and how many each side has. */
    int need = 2;
    final int[] won = new int[2];
    /** Who cut the last kite. */
    int last;
    /** Gives the first instructions; null when there are none to give. */
    Coach coach;
    int state = RISE;
    /** A lesson instead of a match, or null. */
    Drill drill;
    /** Whether the coach explains how kites are cut. */
    boolean told;
    final Why why = new Why();
    /** Why the last kite was cut, all such reasons so far, and how many looks back there have been. */
    int reason;
    final int[] reasons = new int[Why.ALL];
    private int replays;
    private Film film;
    private float tapX, tapY;
    /** The look back: the moment shown, where it stops, and how long it has stood there. */
    float shownAt, stopAt, stood, decided = -1;
    private float tapped = -1;
    float time, calm;
    /** Slow motion after a cut, and how far the view leans in on it. */
    float slow, punch, punchX, punchY, shake;
    boolean humans;
    private final Pilot[] pilots;
    private final App app;
    private final Sky sky;
    private final Sound sound;
    private float tall;
    int losses;
    /** Seconds fought, and how many of them your kite was dizzy. */
    float fought, dizzy;
    /** The beat in your finger, if there is one, and the seconds the rival could read it. */
    final Rhythm beat = new Rhythm();
    float read;
    /** Your kite's usual height, how far it strays from it, and the seconds it hardly did. */
    private float level = 9, stray = 3;
    float same;

    // ---- The finger, one for each side ------------------------------------------------------------------------------------------------
    /** Where the finger leads the kite; the finger's id, and where it was. */
    private final int[] finger = {-1, -1};
    private final float[] leadX = new float[2], leadY = new float[2], lastX = new float[2], lastY = new float[2], moved = new float[2], held = new float[2], dash = new float[2];
    /** How far a kite's lead may run ahead of it, and how much further than the finger it goes. */
    private static final float LEASH = 3.2f, REACH = 1.9f;
    boolean touched;
    private float show;

    // ---- What flies about ----------------------------------------------------------------------------------------------------------------
    private static final int BITS = 90;
    private final float[] bx = new float[BITS], by = new float[BITS], bvx = new float[BITS], bvy = new float[BITS], ba = new float[BITS], bs = new float[BITS], bt = new float[BITS];
    private final int[] bc = new int[BITS];
    private int bit;
    private static final int DROPS = 24;
    private final float[] dropX = new float[DROPS], dropY = new float[DROPS], dropR = new float[DROPS], dropTo = new float[DROPS], dropWait = new float[DROPS];
    private final int[] dropOf = new int[DROPS];
    private int drop;
    private final Rope[] fallen = new Rope[3], trail = new Rope[3];
    private final float[] fade = new float[3], glassLow = new float[3], glassHigh = new float[3];
    private float seep, gustBits, crossed;
    private final boolean[] was;
    private int gustTurn = -1;

    Match(App app, Sky sky, Sound sound, int n, float tall) {
        this.app = app;
        this.sky = sky;
        this.sound = sound;
        this.n = n;
        this.tall = tall;
        d = new Duel(n);
        d.top = tall - 2.3f;
        d.ear = this;
        looks = new Look[n];
        beasts = new Beast[n];
        pilots = new Pilot[n];
        was = new boolean[n * n];
        for (int i = 0; i < n; i++) {
            looks[i] = new Look();
            beasts[i] = new Beast();
            pilots[i] = new Pilot(n, i * 31 + 7);
            fallen[i] = new Rope(26, 0.2f);
            trail[i] = new Rope(30, 0.2f);
            Kite k = d.kites[i];
            k.team = i == 0 ? 0 : 1;
            k.hx = i == 0 ? 2.35f : n == 2 ? 7.65f : i == 1 ? 8.2f : 6.45f;
            k.hy = 2.5f;
            beasts[i].x = k.hx;
            beasts[i].y = 1.6f;
            beasts[i].flip = i == 0 ? 1 : -1;
            if (n == 3 && i > 0) { beasts[i].size = 0.44f; k.hy = 2.25f; beasts[i].quirk = i - 1; }
        }
    }

    Pilot pilot(int i) { return pilots[i]; }

    private final boolean[] stays = new boolean[3];
    private final float[] fromX = new float[3], fromY = new float[3];
    private boolean again;

    /** Sends every kite that is down up again; one still in the air flies back to its place. */
    void launch() {
        state = RISE;
        if (coach != null) coach.clear();
        time = 0;
        why.fresh();
        if (film != null) film.clear();
        for (int i = 0; i < n; i++) {
            Kite k = d.kites[i];
            stays[i] = !k.cut && again;
            k.cut = false;
            k.strands = 3;
            k.stun = 0;
            k.spin = stays[i] ? k.spin * 0.8f : 0;
            k.hold = false;
            looks[i].mend();
            if (stays[i]) { fromX[i] = k.x; fromY[i] = k.y; continue; }
            k.x = k.hx + (i == 0 ? 0.3f : -0.3f);
            k.y = 2.9f;
            k.vx = k.vy = 0;
            k.a = 1.57f;
            k.taut = 1;
            k.lay();
            looks[i].reset(k.x, k.y - 0.8f);
        }
        again = true;
        sound.play(Sound.LAUNCH, 0.7f, 1, 0);
    }

    // ---- Touch -------------------------------------------------------------------------------------------------------------------------------

    /** x and y in units. */
    void touch(int what, int id, float x, float y) {
        int s = -1;
        for (int i = 0; i < 2; i++) if (finger[i] == id) s = i;
        // A quick tap goes on; a finger that is still flying does not.
        if (state == LOOK) {
            if (what == App.DOWN) { tapped = time > 0.4f ? time : -1; tapX = x; tapY = y; }
            else if (what == App.UP && tapped >= 0 && time - tapped < 0.3f && Math.abs(x - tapX) + Math.abs(y - tapY) < 0.3f) goOn();
        }
        if (what == App.DOWN) {
            s = humans && x > d.wide / 2 ? 1 : 0;
            // A second finger takes over from the first.
            finger[s] = id;
            Kite k = d.kites[s];
            touched = true;
            leadX[s] = k.x;
            leadY[s] = k.y;
            lastX[s] = x;
            lastY[s] = y;
            moved[s] = held[s] = dash[s] = 0;
            looks[s].hum = 1;
            return;
        }
        if (s < 0) return;
        Kite k = d.kites[s];
        if (what == App.MOVE) {
            float dx = x - lastX[s], dy = y - lastY[s];
            lastX[s] = x;
            lastY[s] = y;
            moved[s] += Math.abs(dx) + Math.abs(dy);
            leadX[s] += dx * REACH;
            leadY[s] += dy * REACH;
            leash(s, k);
        } else {
            finger[s] = -1;
            // A quick tap: the kite darts to where it was tapped.
            if (what == App.UP && moved[s] < 0.25f && held[s] < 0.3f) {
                leadX[s] = x;
                leadY[s] = y;
                dash[s] = 0.55f;
            }
        }
    }

    /** How well the rival knows your next move: only if you repeat yourself, and never the first rivals. */
    float known() { return humans || d.kites[0].steady ? 0 : beat.sure; }

    /** Whether a finger leads the first kite. */
    boolean held() { return finger[0] >= 0; }

    void letGo() { finger[0] = finger[1] = -1; dash[0] = dash[1] = 0; }

    /** The lead stays near the kite, so that turning the finger back turns the kite back at once. */
    private void leash(int s, Kite k) {
        float ax = leadX[s] - k.x, ay = leadY[s] - k.y, l = (float) Math.sqrt(ax * ax + ay * ay);
        if (l > LEASH) {
            leadX[s] = k.x + ax / l * LEASH;
            leadY[s] = k.y + ay / l * LEASH;
        }
        leadX[s] = Math.max(0.3f, Math.min(d.wide - 0.3f, leadX[s]));
        leadY[s] = Math.max(d.ground + 0.6f, Math.min(d.top + 0.5f, leadY[s]));
    }

    private void steer(int s, float dt) {
        Kite k = d.kites[s];
        boolean on = finger[s] >= 0;
        if (on) {
            held[s] += dt;
            leash(s, k);
        } else if (dash[s] > 0) {
            dash[s] -= dt;
            on = true;
        }
        k.hold = on;
        // A pull the rival saw coming meets a line already let out.
        k.firm = 1 - 0.85f * known();
        if (!on) { k.cx = k.cy = 0; return; }
        float ax = leadX[s] - k.x, ay = leadY[s] - k.y, l = (float) Math.sqrt(ax * ax + ay * ay), p = Math.min(1, Math.max(0, l - 0.08f) / 1.1f);
        // The kite arrives by itself: brake for the speed it already has.
        k.cx = l < 0.01f ? 0 : ax / l * p;
        k.cy = l < 0.01f ? 0 : ay / l * p;
        if (dash[s] > 0 && l < 0.4f) dash[s] = 0;
    }

    /** Before the first touch a painted hand shows a drag, and the kite answers it. Returns the hand's place, or null. */
    float[] hint() {
        if (touched || state != FIGHT || humans || !app.save.seen && show < 0.6f || app.save.seen) return null;
        float t = (show - 0.6f) % 3.4f, f = Math.max(0, Math.min(1, t / 0.8f)), g = Math.max(0, Math.min(1, (t - 1.3f) / 0.8f));
        f = f * f * (3 - 2 * f);
        g = g * g * (3 - 2 * g);
        return new float[]{3.2f + 3.6f * (f - g), 4.6f + 0.5f * (float) Math.sin((f + g) * 3.14f), Math.min(1, t * 4) * Math.min(1, Math.max(0, (3.2f - t) * 4))};
    }

    private void demo(float dt) {
        float[] a = hint();
        show += dt;
        float[] b = hint();
        Kite k = d.kites[0];
        if (a == null || b == null || b[2] < 0.9f || Math.abs(b[0] - a[0]) > 1) { k.hold = false; leadX[0] = k.x; leadY[0] = k.y; return; }
        leadX[0] += (b[0] - a[0]) * REACH;
        leadY[0] += (b[1] - a[1]) * REACH;
        dash[0] = 0.05f;
        leash(0, k);
        steer(0, 0);
    }

    // ---- Time ------------------------------------------------------------------------------------------------------------------------------------

    void step(float real) {
        if (state == LOOK) { look(real); return; }
        if (drill != null) {
            drill.step(this, finger[0] >= 0, real);
            real *= drill.pace;
        }
        slow -= real;
        float dt = real * (slow > 0 ? 0.28f : 1);
        time += dt;
        punch += ((slow > -0.15f && state == FALL ? 1 : 0) - punch) * Math.min(1, real * 7);
        shake *= (float) Math.exp(-real * 9);
        Kite me = d.kites[0];
        if (state == RISE) {
            for (int i = 0; i < n; i++) {
                Kite k = d.kites[i];
                k.hold = false;
                float f = Math.min(1, time / 1.15f);
                f = stays[i] ? f * f * (3 - 2 * f) : 1 - (1 - f) * (1 - f);
                float tx = i == 0 ? 2.6f : d.wide - 2.6f - (n == 3 && i == 2 ? 1.9f : 0), ty = d.top * (n == 3 && i == 2 ? 0.44f : 0.56f), sx = k.hx + (i == 0 ? 0.3f : -0.3f);
                float px = k.x, py = k.y;
                if (stays[i]) {
                    k.x = fromX[i] + (tx + (float) Math.sin(6) * 0.3f - fromX[i]) * f;
                    k.y = fromY[i] + (ty - fromY[i]) * f;
                } else {
                    k.x = sx + (tx - sx) * f + (float) Math.sin(f * 6) * 0.3f;
                    k.y = 2.9f + (ty - 2.9f) * f;
                }
                if (dt > 0) { k.vx = (k.x - px) / dt; k.vy = (k.y - py) / dt; }
                float to = 1.57f - Math.max(-0.7f, Math.min(0.7f, k.vx * 0.06f));
                if (stays[i]) { float q = to - k.a; q -= 6.2832f * Math.round(q / 6.2832f); k.a += q * Math.min(1, dt * 7); } else k.a = to;
                k.taut += (1 - k.taut) * Math.min(1, dt * 8);
                k.lay();
            }
            if (time > 1.15f) { state = FIGHT; calm = 0; }
        } else {
            if (state == FIGHT) {
                fought += dt;
                beat.hear(lastX[0], lastY[0], real);
                read += beat.sure * dt;
                if (me.dizzy() > 0.2f) dizzy += dt;
                level += (me.y - level) * Math.min(1, dt * 0.25f);
                stray += (Math.abs(me.y - level) - stray) * Math.min(1, dt * 0.25f);
                if (stray < 1.2f) same += dt;
                if (!touched && !app.save.seen && !humans) demo(real);
                else for (int s = 0; s < (humans ? 2 : 1); s++) steer(s, real);
                for (int i = humans ? 2 : 1; i < n; i++) if (!d.kites[i].cut) {
                    pilots[i].awake = known();
                    beasts[i].smug = known() > 0.5f;
                    if (drill == null || drill.kind == Drill.MOVES) pilots[i].fly(d, i, dt);
                }
                // A rival leaves a newcomer alone until the first touch.
                if (!touched && !app.save.seen && !humans) d.kites[1].hold = false;
            } else {
                steer(0, real);
                for (int i = 1; i < n; i++) {
                    // The winner flies a loop.
                    Kite k = d.kites[i];
                    if (humans && i == 1) { steer(1, real); continue; }
                    k.hold = true;
                    k.cx = 0.8f * (float) Math.cos(time * 5 + i);
                    k.cy = 0.8f * (float) Math.sin(time * 5 + i) + (k.y < 8 ? 0.4f : -0.2f);
                }
            }
            float left = dt;
            while (left > 1e-5f) {
                float h = Math.min(left, Duel.STEP);
                d.step(h);
                if (state == FIGHT && !humans && drill == null) why.step(d, finger[0] >= 0, known(), h);
                left -= h;
            }
            if (state == FIGHT && told) remember();
            if (state == FALL && time > (drill != null ? 1.5f : won[0] >= need || won[1] >= need ? 2.1f : 2.5f)) {
                if (worth()) back(); else if (won[0] >= need || won[1] >= need) state = OVER;
                else launch();
            }
        }
        air(dt);
        saws(dt);
        if (coach != null && state == FIGHT) {
            Kite o = nearest(0);
            coach.step(d, me, o, finger[0] >= 0 || dash[0] > 0 && touched, real);
        }
        for (int i = 1; i < n; i++) looks[i].glow += ((coach != null && state == FIGHT && coach.aim() ? 1 : 0) - looks[i].glow) * Math.min(1, real * 6);
        for (int i = 0; i < n; i++) {
            Kite k = d.kites[i];
            Look l = looks[i];
            Kite o = nearest(i);
            l.lookX = o == null ? me.vx : o.x - k.x;
            l.lookY = o == null ? me.vy : o.y - k.y;
            l.step(k, d.windX(k.x, k.y), d.windY(k.x, k.y), dt);
            // Whoever knows your moves can do it with eyes shut, kite and all.
            if (i > 0 && state == FIGHT && known() > 0.5f) l.blink = -0.05f;
            if (!k.cut) sky.drag(k.x, k.y, k.vx * dt, k.vy * dt, 0.34f);
            float reel = k.cut ? 9 : (k.vx * (k.x - k.hx) + k.vy * (k.y - k.hy)) / Math.max(1, k.length()) * 1.7f;
            beasts[i].step(dt, k.x, k.y, reel);
            if (fade[i] > 0) {
                fade[i] -= dt * 0.55f;
                Rope f = fallen[i], t = trail[i];
                f.step(k.hx, k.hy, d.windX(5, 9) + 2.5f * (float) Math.sin(time * 5), -26, 1.1f, dt, true);
                f.lie(1.72f);
                float s = Look.SIZE / 100 * 10;
                t.step(k.x, k.y - s, d.windX(5, 9) + 5 * (float) Math.sin(time * 4 + 1), -15, 1.5f, dt, true);
            }
            darts(i, k, dt);
        }
    }

    // ---- Looking back ----------------------------------------------------------------------------------------------------------------------------

    /** Keeps the last seconds. */
    private void remember() {
        if (film == null) film = new Film(n);
        film.keep(d, fought, burst, burstOf, force, clink, known() > 0.5f);
    }

    /** A look back is worth it while a reason is new, or when it has cost two kites in this match; twice in a match at most. */
    private boolean worth() {
        if (!told || film == null || reason == Why.NONE || replays >= 2 || humans) return false;
        boolean own = last == 1;
        if (app.save.told[reason] >= (own ? 2 : 1) && !(own && reasons[reason] == 2)) return false;
        decided = film.moment(reason);
        return decided >= 0;
    }

    private void back() {
        replays++;
        app.save.told[reason]++;
        state = LOOK;
        time = 0;
        stood = 0;
        slow = shake = 0;
        stopAt = decided;
        shownAt = Math.max(film.first(), stopAt - 1.5f);
        tapped = -1;
        for (int i = 0; i < n; i++) { fade[i] = 0; keepX[i] = d.kites[i].x; keepY[i] = d.kites[i].y; keepCut[i] = d.kites[i].cut; }
        film.show(d, shownAt, burst, burstOf, force, clink);
        for (int i = 0; i < n; i++) looks[i].reset(d.kites[i].x, d.kites[i].y - 0.8f);
        for (int i = 0; i < BITS; i++) bt[i] = 0;
    }

    private final float[] keepX = new float[3], keepY = new float[3];
    private final boolean[] keepCut = new boolean[3];

    private void look(float real) {
        time += real;
        punch += (0 - punch) * Math.min(1, real * 7);
        if (shownAt < stopAt) shownAt = Math.min(stopAt, shownAt + real * 0.6f); else stood += real;
        film.show(d, shownAt, burst, burstOf, force, clink);
        for (int i = 0; i < n; i++) {
            looks[i].step(d.kites[i], 0, 0, stood > 0 ? real * 0.15f : real * 0.6f);
            if (i > 0) { beasts[i].smug = film.knew; if (film.knew) looks[i].blink = -0.05f; }
            beasts[i].step(real, d.kites[i].x, d.kites[i].y, 0);
        }
        sky.step(real, 0.1f, 0.01f);
        if (stood > 1.5f) goOn();
    }

    /** Ends the look back, by itself or by a touch. */
    void goOn() {
        if (state != LOOK) return;
        for (int i = 0; i < n; i++) { Kite k = d.kites[i]; k.x = keepX[i]; k.y = keepY[i]; k.cut = keepCut[i]; k.vx = k.vy = 0; }
        if (won[0] >= need || won[1] >= need) { state = OVER; for (Kite k : d.kites) if (k.cut) k.x = 99; } else launch();
    }

    /** Where the lines met at the moment shown, or null. */
    float[] met() {
        int q = -1;
        for (int j = 1; j < n; j++) if (d.cross[j] && (q < 0 || burst[j] > burst[q])) q = j;
        return q < 0 ? null : new float[]{d.atX[q], d.atY[q]};
    }

    private Kite nearest(int i) {
        Kite b = null;
        float r = 1e9f;
        for (Kite o : d.kites) {
            if (o.team == d.kites[i].team || o.cut) continue;
            float q = Math.abs(o.x - d.kites[i].x) + Math.abs(o.y - d.kites[i].y);
            if (q < r) { r = q; b = o; }
        }
        return b;
    }

    private final float[] quick = new float[3], wing = new float[3];

    /** Paper sounds: a rush when it darts off, a rattle in fast turns. */
    private void darts(int i, Kite k, float dt) {
        float v = k.speed(), loud = i == 0 ? 0.8f : 0.4f, pan = (k.x - 5) / 6;
        if (v > 8 && quick[i] <= 5.5f) sound.play(Sound.DART, loud * 0.7f, 0.9f + v * 0.02f, pan);
        if (v > 8) quick[i] = 9; else quick[i] = Math.min(quick[i], v);
        wing[i] -= dt * (0.6f + v * 0.35f);
        if (wing[i] < 0 && !k.cut) {
            wing[i] = 1.2f;
            if (v > 3) sound.play(Sound.FLUTTER, loud * Math.min(0.5f, v * 0.035f), 0.85f + v * 0.025f, pan);
        }
    }

    // ---- Wind you can see ------------------------------------------------------------------------------------------------------------------------

    private void air(float dt) {
        sky.step(dt, 0.35f + d.side * 0.12f, 0.022f);
        if (d.gusts > 0) {
            sky.band(d.gustY, d.gustTall * 0.8f, d.gust * dt * 0.28f);
            // Scraps run ahead of the gust.
            int turn = (int) Math.floor(d.time / 7);
            float in = d.time / 7 - turn;
            gustBits -= dt;
            if (gustBits < 0 && in < 0.5f) {
                gustBits = 0.07f;
                float dir = turn % 3 == 1 ? -1 : 1;
                float a = (hash(bit) - 0.5f) * 2;
                bit(dir > 0 ? -0.4f : d.wide + 0.4f, d.gustY + a * d.gustTall, dir * (7 + 5 * hash(bit + 5)), (hash(bit + 9) - 0.5f) * 1.4f, 0.16f + 0.14f * hash(bit + 3), 2.2f, 0xfff6e4);
            }
        }
        if (d.whirl != 0) {
            sky.whirl(d.whirlX, d.whirlY, d.whirl * dt * 0.42f, d.whirlWide * 0.8f);
            gustBits -= dt;
            if (gustBits < 0) {
                gustBits = 0.12f;
                float a = hash(bit) * 6.28f, r = d.whirlWide * (0.5f + 0.7f * hash(bit + 4));
                bit(d.whirlX + r * (float) Math.cos(a), d.whirlY + r * (float) Math.sin(a), -(float) Math.sin(a) * d.whirl * 0.45f, (float) Math.cos(a) * d.whirl * 0.45f, 0.13f + 0.12f * hash(bit + 3), 1.3f, 0xffe9c8);
            }
        }
        for (int i = 0; i < DROPS; i++) {
            if (dropR[i] >= dropTo[i] || (dropWait[i] -= dt) > 0) continue;
            float r = Math.min(dropTo[i], dropR[i] + (dropTo[i] - dropR[i]) * Math.min(1, dt * 7) + dt * 0.05f);
            sky.drop(dropX[i], dropY[i], dropR[i], r, dropOf[i]);
            dropR[i] = r;
        }
        for (int i = 0; i < BITS; i++) {
            if (bt[i] <= 0) continue;
            bt[i] -= dt;
            float wx = d.windX(bx[i], by[i]), wy = d.windY(bx[i], by[i]);
            bvx[i] += (wx * 1.1f - bvx[i] * 0.9f) * dt;
            bvy[i] += (wy * 1.1f - 1.1f - bvy[i] * 0.9f) * dt;
            if (d.whirl != 0) {
                // Held in by the whirl.
                float ax = d.whirlX - bx[i], ay = d.whirlY - by[i], q = ax * ax + ay * ay;
                if (q < d.whirlWide * d.whirlWide * 3) { bvx[i] += ax * 9 * dt; bvy[i] += ay * 9 * dt; }
            }
            bx[i] += bvx[i] * dt;
            by[i] += bvy[i] * dt;
            ba[i] += dt * (3 + bvx[i]);
        }
    }

    static float hash(int i) {
        i = (i ^ 0x5bd1e995) * 0x27d4eb2d;
        i ^= i >>> 15;
        i *= 0x85ebca6b;
        return (i >>> 9) / 8388608f;
    }

    private void bit(float x, float y, float vx, float vy, float size, float life, int colour) {
        int i = bit++ % BITS;
        bx[i] = x; by[i] = y; bvx[i] = vx; bvy[i] = vy; bs[i] = size; bt[i] = life; bc[i] = colour;
        ba[i] = hash(bit) * 6;
    }

    private void ink(float x, float y, float r, int whose) {
        int i = drop++ % DROPS;
        dropX[i] = x; dropY[i] = y; dropR[i] = 0.02f; dropWait[i] = 0; dropTo[i] = r; dropOf[i] = whose;
    }

    float heat;
    /** For each pair of lines: how plainly one is cutting the other just now, and whose it is. */
    private final float[] burst = new float[9];
    private final int[] burstOf = new int[9];
    private final float[] force = new float[9], clink = new float[9];
    final float[] shiver = new float[3], shiverAt = new float[3];

    private void saws(float dt) {
        float h = 0;
        for (int i = 0; i < n * n; i++) { burst[i] *= (float) Math.exp(-dt * (d.cross[i] ? 7 : 22)); clink[i] *= (float) Math.exp(-dt * 12); }
        for (int i = 0; i < n; i++) shiver[i] *= (float) Math.exp(-dt * 12);
        seep -= dt;
        for (int i = 0; i < n; i++) for (int j = i + 1; j < n; j++) {
            int p = i * n + j;
            if (!d.cross[p]) { was[p] = false; continue; }
            if (d.kites[i].team == d.kites[j].team) continue;
            float a = d.hurtA[p], b = d.hurtB[p], much = a + b;
            h = Math.max(h, much);
            float pan = (d.atX[p] - 5) / 6;
            if (!was[p]) {
                was[p] = true;
                sound.play(Sound.CROSS, 0.5f, 1, pan);
                if (i == 0) app.tick(0.25f);
            }
            // Only the line that is being cut trembles.
            if (a * 1.6f >= shiver[i]) { shiver[i] = Math.min(1, a * 1.6f); shiverAt[i] = d.fromA[p]; }
            if (b * 1.6f >= shiver[j]) { shiver[j] = Math.min(1, b * 1.6f); shiverAt[j] = d.fromB[p]; }
            if (much > 0.05f) { burst[p] = Math.min(1, burst[p] + dt * 14); force[p] += (Math.min(1, much / 2) - force[p]) * Math.min(1, dt * 10); burstOf[p] = b > a ? i : j; }
            // Glass on glass, or a pull the rival saw coming: a white spark, and nothing gives.
            boolean met = Duel.colour(d.kites[i], d.fromA[p]) > 0.5f && Duel.colour(d.kites[j], d.fromB[p]) > 0.5f, seen = i == 0 && known() > 0.5f;
            if ((met || seen) && much < 0.3f && Math.max(d.kites[i].speed(), d.kites[j].speed()) > 2.5f) clink[p] = Math.min(1, clink[p] + dt * 16);
            if (much > 0.35f && seep < 0) {
                // The line that is losing bleeds the other's colour; fibres fly.
                seep = 0.085f;
                int w = b > a ? 0 : 1;
                ink(d.atX[p] + (hash(bit) - 0.5f) * 0.3f, d.atY[p] + (hash(bit + 1) - 0.5f) * 0.3f, 0.05f + 0.04f * Math.min(2, much), w);
                Kite l = b > a ? d.kites[j] : d.kites[i];
                for (int q = 0; q < 2; q++) bit(d.atX[p], d.atY[p], (hash(bit + q) - 0.5f) * 7, (hash(bit + q + 7) - 0.3f) * 5, 0.13f, 0.45f, Duel.colour(l, l == d.kites[i] ? d.fromA[p] : d.fromB[p]) < 0.5f ? 0xcdb893 : looks[l == d.kites[i] ? i : j].line);
                sound.play(Sound.SAW, Math.min(1, 0.35f + much * 0.4f), 0.85f + 0.3f * Math.min(1.5f, much) + 0.12f * hash(bit), pan);
                if (i == 0) app.tick(Math.min(0.6f, 0.2f + much * 0.25f));
            }
        }
        heat += (Math.min(1, h) - heat) * Math.min(1, dt * (h > heat ? 8 : 0.7f));
    }

    // ---- What the fight tells ---------------------------------------------------------------------------------------------------------------------

    @Override
    public void crash(Kite k) {
        sound.play(Sound.BUMP, 0.8f, 1, (k.x - 5) / 6);
        if (k == d.kites[0]) { app.tick(0.6f); shake = 0.12f; }
        for (int q = 0; q < 8; q++) bit(k.x, k.y - 0.6f, (hash(bit) - 0.5f) * 6, 2 + 3 * hash(bit + 3), 0.18f, 0.9f, 0xf2e2c4);
    }

    @Override
    public void strand(Kite k, Kite by, float x, float y, int left) {
        int i = 0, o = 0;
        for (int q = 0; q < n; q++) { if (d.kites[q] == k) i = q; if (d.kites[q] == by) o = q; }
        // Never a strand without its burst.
        int pair = Math.min(i, o) * n + Math.max(i, o);
        burst[pair] = 1;
        burstOf[pair] = o;
        Look l = looks[i];
        float from = (float) Math.sqrt((x - k.x) * (x - k.x) + (y - k.y) * (y - k.y));
        if (drill != null) drill.strand(i == 0, by.y > k.y + 0.3f, left);
        if (left > 0) {
            l.wound[2 - left] = from;
            ink(x, y, 0.27f, by.team);
            sound.play(Sound.STRAND, 0.9f, 1.15f - 0.12f * left, (x - 5) / 6);
            // The bow drops from the tail.
            int b = 4 + left * 4;
            bit(l.rope.x[b], l.rope.y[b], k.vx * 0.3f, 1, 0.5f, 1.3f, l.line);
            for (int q = 0; q < 6; q++) bit(x, y, (hash(bit) - 0.5f) * 9, (hash(bit + 7) - 0.4f) * 8, 0.16f, 0.6f, l.line);
            app.tick(0.7f);
            shake = Math.max(shake, 0.07f);
            return;
        }
        // Cut: the line falls, the kite sails off, and ink opens in the sky.
        ink(x, y, 0.95f, by.team);
        for (int q = 0; q < 5; q++) {
            float a = q * 1.257f + 0.4f;
            ink(x + 1.75f * (float) Math.cos(a), y + 1.75f * (float) Math.sin(a), 0.22f, by.team);
            // They fall once the big one has spread.
            dropWait[(drop - 1) % DROPS] = 0.22f + 0.05f * q;
        }
        for (int q = 0; q < 16; q++) bit(x, y, (hash(bit) - 0.5f) * 15, (hash(bit + 7) - 0.4f) * 13, 0.22f, 1.1f, q % 2 == 0 ? l.line : 0xfff6e4);
        int s = Kite.N - 1;
        while (s > 1 && k.ll[Kite.N - 1] - k.ll[s] < from) s--;
        fallen[i].take(k.lx, k.ly, 0, s);
        trail[i].take(k.lx, k.ly, Kite.N - 1, Math.min(s, Kite.N - 2));
        glassLow[i] = k.length() - k.glassEnd();
        glassHigh[i] = k.length() - k.glassTop();
        fade[i] = 1;
        sound.play(Sound.SNAP, 1, 1, (x - 5) / 6);
        app.tick(1);
        slow = 0.5f;
        shake = 0.2f;
        punchX = x;
        punchY = y;
        beasts[i].mood = -1;
        // A pair must both go before the point is made.
        boolean gone = true;
        for (Kite q : d.kites) if (q.team == k.team && !q.cut) gone = false;
        if (!gone && state == FIGHT) app.cut(by.team);
        if (!gone || state != FIGHT) return;
        won[by.team]++;
        reason = humans || drill != null ? Why.NONE : by.team == 0 ? why.won() : why.lost();
        reasons[reason]++;
        last = by.team;
        for (int q = 0; q < n; q++) if (d.kites[q].team == by.team) beasts[q].mood = 1;
        state = FALL;
        time = 0;
        if (by.team == 0 || humans) sound.win(won[by.team] >= need); else sound.lose();
        if (by.team == 1) losses++;
        app.cut(by.team);
    }

    // ---- Drawing -------------------------------------------------------------------------------------------------------------------------------------

    void drawGround(Art art, Art.Paper plain, Art.Paper wood) {
        for (int i = n - 1; i >= 0; i--) beasts[i].draw(art, plain, wood, looks[i].line);
    }

    void drawSky(Art art, Art.Paper plain) {
        for (int i = n - 1; i >= 0; i--) {
            Kite k = d.kites[i];
            if (k.cut || i > 0 && false) continue;
            looks[i].shadow(art, k, 0.16f, -0.22f, 0.24f);
        }
        for (int i = n - 1; i >= 0; i--) {
            Kite k = d.kites[i];
            if (!k.cut) looks[i].line(art, k, plain, shiver[i], shiverAt[i]);
            else if (fade[i] > 0) {
                loose(art, plain, fallen[i], looks[i].line, Math.min(1, fade[i] * 2), glassLow[i], glassHigh[i]);
                loose(art, plain, trail[i], looks[i].line, Math.min(1, fade[i] * 2), k.glassTop(), k.glassEnd());
            }
        }
        // At the crossing, a burst in the colour of the line that cuts.
        for (int i = 0; i < n; i++) for (int j = i + 1; j < n; j++) {
            float f = burst[i * n + j], c = clink[i * n + j];
            if (c > 0.05f && f < 0.3f && (state == FIGHT || state == LOOK)) {
                float x = d.atX[i * n + j], y = d.atY[i * n + j], a = (float) Math.floor(time * 20) * 0.9f;
                art.shade(art.get("burst"), x + 0.04f, y - 0.05f, 0.3f * c, a, 1, 0x1c1420, 0.3f);
                art.lay(art.get("burst"), plain, x, y, 0.3f * c, a, 1, 0xffffff, 0xffffff, 1);
            }
            if (f < 0.05f || state != FIGHT && state != LOOK) continue;
            Look l = looks[burstOf[i * n + j]];
            float s = (0.55f + 0.5f * force[i * n + j]) * f * (1 + 0.14f * (float) Math.sin(time * 37)), x = d.atX[i * n + j], y = d.atY[i * n + j], a = (float) Math.floor(time * 16) * 0.7f;
            art.shade(art.get("burst"), x + 0.05f, y - 0.07f, s, a, 1, 0x1c1420, 0.3f);
            art.lay(art.get("burst"), plain, x, y, s, a, 1, l.line, l.line, 1);
        }
        Art.Cut scrap = art.get("scrap"), bow = art.get("bow");
        for (int i = 0; i < BITS; i++) if (bt[i] > 0)
            art.lay(bs[i] > 0.45f ? bow : scrap, plain, bx[i], by[i], bs[i], ba[i], 1, bc[i], bc[i], Math.min(1, bt[i] * 3));
        for (int i = n - 1; i >= 0; i--) {
            Kite k = d.kites[i];
            if (k.cut && (k.y > tall + 3 || k.x < -3 || k.x > 13)) continue;
            looks[i].draw(art, k, plain);
        }
    }

    private void loose(Art art, Art.Paper plain, Rope r, int colour, float alpha, float glassFrom, float glassTo) {
        Art.Cut glass = art.get("glass"), bare = art.get("thread");
        float along = 0;
        float at = 0;
        for (int i = 1; i < r.n; i++) {
            float dx = r.x[i] - r.x[i - 1], dy = r.y[i] - r.y[i - 1], l = (float) Math.sqrt(dx * dx + dy * dy) + 1e-5f, w = along >= glassFrom && along < glassTo ? 0.05f : 0.03f, nx = -dy / l * w, ny = dx / l * w;
            along += l;
            boolean g = w > 0.04f;
            art.strand(g ? glass : bare, plain, r.x[i - 1], r.y[i - 1], nx, ny, r.x[i], r.y[i], nx, ny, at, at + Math.min(1, l * 1.2f), g ? colour : 0xcdb893, alpha);
            at += l * 1.2f;
        }
    }
}
