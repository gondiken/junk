package hoop.game;

import hoop.M;
import hoop.audio.Sound;
import hoop.gfx.*;
import hoop.sim.*;

/** The pages of the game and what fingers do on them. All of it is painted paper, cut out and laid on the court. */
public final class App {
    public static final int DOWN = 0, MOVE = 1, UP = 2, CANCEL = 3;
    public static final int HOME = 0, ROAD = 1, VERSUS = 2, PLAY = 3, RESULT = 4, LOCKER = 5, COACH = 6, FREE = 7, LESSON = 8;
    /** What can be pressed. */
    static final int GO = 1, TO_ROAD = 2, TO_LOCKER = 3, TO_COACH = 4, TO_FREE = 5, BACK = 6, STOP = 7, SKIP = 8, PAUSE = 9, RESUME = 10, AGAIN = 11, LEAVE = 12, SOUND = 13, MUSIC = 14, TEACH = 15, TAB = 16, ITEM = 17, DRILL = 18, NEXT = 19, EASIER = 20, CHOICE = 21, WEAR = 22, LOOKS = 23, START = 24;

    private final Platform device;
    public final Sound sound = new Sound();
    public final Save save = new Save();
    private Gl gl;
    private Paper p;
    private Scene s;
    private Kit k;
    private int w = 2400, h = 1080;
    private float insetL = 0, insetR = 0, clock, since, lastDt;
    public int at = HOME;
    private boolean paused;
    public Play play;
    /** The stop being looked at, and whether this is a free match. */
    public int number;
    private boolean free;
    private Road.Stop freeStop;
    private final Look you = new Look();
    /** After a lesson: back to the coach's page, or on to the match. */
    private int afterLesson = HOME;

    public App(Platform device) {
        this.device = device;
        save.read(device.load());
        sound.soundOn = save.sound;
        sound.musicOn = save.music;
        Gear.wear(you, save);
        number = Math.min(save.next(), Road.COUNT - 1);
    }

    // ---- Called by the device -----------------------------------------------------------------------------------

    public synchronized void created(Gl g) {
        gl = g;
        Letters.load();
        Clip.load();
        p = new Paper(g);
        s = new Scene(p);
        k = new Kit(p);
        place(play != null && play.coach == null ? play.stop.place : number / Road.EACH);
        dressBall();
        if (play != null) { s.court(play.g.court); play.moved(s, k); paused = at == PLAY; }
        else go(HOME);
    }

    private final Place[] places = new Place[Place.COUNT];
    private void place(int i) { if (places[i] == null) places[i] = new Place(i); s.place = places[i]; }

    private void dressBall() { Gear.Item b = Gear.ALL[save.worn[Gear.BALL]]; s.ballColor = b.a; s.ballInk = b.b; }

    public synchronized void resized(int w, int h) {
        this.w = w;
        this.h = h;
        if (p == null) return;
        p.size(w, h);
        k.size(w, h);
        k.left = insetL / k.u;
        k.right = insetR / k.u;
    }

    /** Pixels taken by the camera hole on either side. */
    public synchronized void insets(float left, float right) {
        insetL = left;
        insetR = right;
        if (k != null && k.u > 0) { k.left = left / k.u; k.right = right / k.u; }
    }

    public synchronized void foreground() { sound.away = false; }

    public synchronized void background() {
        sound.away = true;
        if (at == PLAY && play != null && !play.over) { play.lift(); paused = true; }
        store();
    }

    private void store() { device.save(save.text()); }

    public synchronized void back() {
        if (gl == null) return;
        sound.play("tick", .5f, .9f, 0);
        switch (at) {
            case HOME: device.exit(); break;
            case PLAY: if (!play.over) { paused = !paused; play.lift(); } break;
            case LESSON: endLesson(); break;
            case VERSUS: go(free ? FREE : ROAD); break;
            default: go(HOME);
        }
    }

    private void go(int page) {
        at = page;
        since = 0;
        drag = false;
        if (k != null) k.down = null;
        paused = false;
        if (page != PLAY && page != LESSON) { if (page != RESULT) play = null; people(); }
        if (page == ROAD) { scroll = scrollTo = clampScroll(stopX(Math.min(save.next(), Road.COUNT - 1)) - k.wide * .42f); }
        sound.music(page == PLAY || page == LESSON ? Sound.PLAY : page == RESULT ? Sound.AFTER : Sound.MENU);
        if (gl != null) sound.play("page", .35f, 1, 0);
    }

    // ---- People standing on the pages -----------------------------------------------------------------------------

    private Match cast;
    private Body[] bodies = new Body[0];
    private float[][] stand;
    private boolean won;

    private void people() {
        Road.Stop st = free && freeStop != null ? freeStop : Road.STOPS[number];
        if (at == HOME || at == LOCKER || at == COACH || at == FREE) place(Math.min(save.next(), Road.COUNT - 1) / Road.EACH);
        if (at == FREE) place(save.free[0] % 6);
        if (at == VERSUS || at == RESULT) place(st.place);
        int n = at == VERSUS || at == RESULT ? st.side : 1;
        if (at == ROAD) { cast = null; return; }
        Man[] a = new Man[n], b = new Man[n];
        for (int i = 0; i < n; i++) { a[i] = new Man(0, i); b[i] = new Man(1, i + 3); }
        cast = new Match(new Court(at == VERSUS || at == RESULT ? st.court : Road.PLAIN, 0), a, b, 99, 0);
        cast.lesson = true;
        boolean both = at == VERSUS || at == RESULT;
        bodies = new Body[n * 2];
        stand = new float[n * 2][];
        float[] at0 = new float[n * 4];
        for (int i = 0; i < n * 2; i++) {
            int q = i % n;
            Man m = cast.men[i];
            m.brain.order = Brain.STILL;
            Look l = i == 0 ? you : i < n ? Road.look(q == 1 ? Road.LOLA : Road.SAM, you) : at == COACH ? Coach.look() : both ? rivalLook(st, q) : null;
            float x, z;
            if (both) { float g = n == 3 ? .62f + q * .66f : .80f + q * .80f; x = i < n ? -g : g; z = 6.4f - q * (n == 3 ? .70f : .55f); }
            else if (at == HOME) { x = -1.5f; z = 6.2f; }
            else if (at == LOCKER) { x = -1.9f; z = 6.2f; }
            else { x = i == 0 ? -40 : -2.0f; z = 6.2f; }
            if (!both && i >= n && at != COACH) { x = 40; }
            at0[i * 2] = x; at0[i * 2 + 1] = z;
            stand[i] = new float[]{x, z, M.PI - .25f * (x > 0 ? -1 : 1) * (both ? 1 : .4f)};
            if (l != null) bodies[i] = new Body(l, i * 3 + number);
        }
        cast.stage(0, false, at0);
        // The winners are glad, the others are not.
        won = at == RESULT && play != null && play.won();
        for (int i = 0; i < bodies.length; i++) if (bodies[i] != null) bodies[i].glad = at == RESULT ? (i < n) == won ? 1 : -.7f : at == VERSUS ? .45f : .5f;
        s.court(cast.court);
        rest = new float[bodies.length];
        for (int i = 0; i < rest.length; i++) rest[i] = at == RESULT ? .1f + .5f * M.hash(i, number) : 9;
        for (int i = 0; i < 30; i++) standing(1 / 30f);
    }

    static Look rivalLook(Road.Stop st, int q, Look you) {
        Look first = Road.look(st.rivals[0], null);
        // Never the colour of our side, nor of the floor they play on.
        int own = first.shirt;
        for (int c : new int[]{own, first.trim, 0x2A1A3C, 0xF6EBD6, 0x23306B}) if (!Play.near(c, you.shirt) && !Place.floor(st.place, c)) { first.shirt = c; break; }
        if (first.shirt != own) { first.trim = Play.near(own, first.shirt) ? 0xF6EBD6 : own; first.stripe = first.trim; if (Play.near(first.trim, first.shirt)) first.trim = 0x2A1A3C; }
        Look l = Road.look(st.rivals[q], first);
        if (q == 0) l = first;
        return l;
    }
    private Look rivalLook(Road.Stop st, int q) { return rivalLook(st, q, you); }

    private float[] rest;

    private void standing(float dt) {
        if (cast == null) return;
        // One of them bounces the ball meanwhile, turned towards us.
        cast.step(dt);
        cast.events.clear();
        for (int i = 0; i < bodies.length; i++) {
            Man m = cast.men[i];
            m.x = stand[i][0];
            m.z = stand[i][1];
            m.face = stand[i][2];
            Body b = bodies[i];
            if (b == null) continue;
            b.lookX = at == VERSUS ? (i < bodies.length / 2 ? 3 : -3) * (M.drift(clock * .3f, i) > 0 ? 1 : 0) : 0;
            b.lookZ = 14;
            rest[i] -= dt;
            if (at == RESULT && rest[i] < 0) {
                boolean happy = (i < bodies.length / 2) == won;
                if (b.show == null) { b.show((happy ? "cheer" : "sulk") + (int) (M.hash((int) (clock * 10) + i * 7, 5) * (happy ? 6.99f : 2.99f))); rest[i] = 2.2f + 2 * M.hash((int) clock, i); }
            }
            b.update(dt, m, i == 0 && at != RESULT && at != VERSUS ? cast.ball : i == 0 && at == VERSUS ? cast.ball : null, false, false);
        }
    }

    // ---- Time ---------------------------------------------------------------------------------------------------

    public synchronized void frame(float dt) {
        if (gl == null) return;
        dt = Math.min(dt, .1f);
        clock += dt;
        since += dt;
        lastDt = dt;
        k.clock = clock;
        k.begin();
        if (at == PLAY || at == LESSON) {
            sound.hush(paused);
            if (!paused) {
                play.update(dt);
                if (play.buzz > 0) { device.tick(play.buzz); play.buzz = 0; }
                if (play.over) { if (at == LESSON) endLesson(); else finish(); }
            }
        } else { sound.hush(false); standing(dt); }
        if (at == PLAY || at == LESSON) { play.draw(); if (at == PLAY) pauseThings(); }
        else page();
        // A new page slides in under a sheet that is pulled away.
        if (since < .32f) { float f = M.smooth(0, .32f, since); k.sheet(k.wide / 2 + k.wide * 1.15f * f, 50, k.wide * 1.08f, 116 + 2 * k.top, s.place.sheet[3][0], .02f, 2, 91); }
        p.flush();
    }

    private void page() {
        if (at == ROAD) { road(); return; }
        s.clock = clock;
        s.cheer = at == RESULT && won ? .8f : 0;
        s.lineGlow = 0;
        s.stoodOn = -1;
        s.lookX = 0;
        boolean both = at == VERSUS || at == RESULT;
        float drift = .12f * M.sin(clock * .25f);
        if (both) { s.eye.fov = 31; s.eye.aim(drift, 1.9f, 12.9f, 0, 1.75f, 4); s.eye.shiftY = -.035f; }
        else { s.eye.fov = 27; s.eye.aim(drift, 1.75f, 11.9f, 0, 1.45f, 4); s.eye.shiftY = at == HOME ? .03f : 0; }
        s.eye.fov = 2 * (float) Math.toDegrees(Math.atan(Math.tan(Math.toRadians(s.eye.fov / 2)) * (1 + k.top / 50)));
        s.eye.ready(w, h);
        s.begin();
        Body[] b = at == FREE ? new Body[0] : bodies;
        Ball ball = at == RESULT || at == COACH || at == FREE ? null : cast.ball;
        s.shadows(b, ball);
        s.backdrop();
        s.players(b, cast.men, ball);
        s.eye.shiftY = 0;
        p.flush();
        switch (at) {
            case HOME: home(); break;
            case VERSUS: versus(); break;
            case RESULT: result(); break;
            case LOCKER: locker(); break;
            case COACH: coach(); break;
            default: free();
        }
    }

    // ---- Pieces used on many pages ------------------------------------------------------------------------------

    static void face(Kit k, Look l, float x, float y, float r) {
        float a = r * 1.62f, base = y + .80f * a;
        k.cut(Shapes.HEAD, x, base, a, a, 0, l.skin, .15f, 3);
        for (int i = -1; i <= 1; i += 2) k.cut(Kit.DISC, x + i * a * .066f, base - a * .78f, a * .021f, a * .030f, 0, 0x1d1424, 0, 2);
        k.cut(MOUTH, x, base - a * .655f, a * .055f, a * .05f, 0, 0x7a2030, 0, 2);
        if (l.beard > 0) k.cut(BEARD, x, base - a * .62f, a * .15f, a * .12f, 0, l.hair, 0, 5);
        if (l.cut != 5) { Cut c = l.cut == 1 || l.cut == 3 ? Shapes.TALL : Shapes.HAIR; k.cut(c, x, base, a, a, 0, l.hair, 0, 4); }
        if (l.band != 0) k.cut(Kit.RULE, x, base - a * .87f, a * .185f, a * .034f, 0, l.band, 0, 4);
    }
    private static final Cut MOUTH = Cut.curve(3, -1, .35f, 0, -.15f, 1, .35f, .5f, -.55f, -.5f, -.55f), BEARD = Cut.curve(2, -1, .5f, -.6f, .02f, 0, .14f, .6f, .02f, 1, .5f, .75f, -.45f, 0, -.95f, -.75f, -.45f);

    /** A big sheet that leads on; the triangle says so without words. */
    private void leads(int id, float x, float y, float ww, float hh, String s, int color) {
        float beat = 1 + .012f * M.sin(clock * 3.2f), d = k.button(id, 0, x, y, ww * beat, hh * beat, color, 21);
        k.cut(Kit.TRI, x - ww / 2 + hh * .42f, y + d, hh * .20f, hh * .20f, 0, Scene.ink(color), 0, 4);
        k.fit(Letters.BIG, s, x + hh * .22f, y + d, hh * .40f, .5f, ww - hh * .95f, Scene.ink(color), 0);
    }

    private void backButton() {
        float d = k.button(BACK, 0, k.left + 10, 9, 13, 12, Kit.CREAM, 22);
        k.cut(Kit.HAND_ARROW, k.left + 10, 9 + d, 4, 4, M.PI, Kit.INK, 0, 2);
    }

    private void small(int id, int arg, float x, float y, float ww, float hh, String s, int color, float size) {
        float d = k.button(id, arg, x, y, ww, hh, color, 30 + id * 3 + arg);
        k.fit(Letters.SMALL, s, x, y + d, size, .5f, ww - 3, Scene.ink(color), 0);
    }

    // ---- Home ---------------------------------------------------------------------------------------------------

    private void home() {
        logo(k, s, k.left + 5, 15, Math.min(1, (k.wide - k.right - 84 - k.left - 5) / 116));
        int n = save.next();
        boolean first = save.games == 0;
        float x = k.wide - k.right - 43, y = 34;
        Road.Stop st = Road.STOPS[Math.min(n, Road.COUNT - 1)];
        float d = k.button(n >= Road.COUNT ? TO_ROAD : GO, 0, x, y, 76, 40, Kit.GOLD, 23);
        k.cut(Kit.TRI, x - 25, y + d, 9.5f, 9.5f, 0, Kit.INK, 0, 4);
        k.big("Play", x + 9, y - 7 + d, 14.5f, .5f, Kit.INK, 0);
        if (n < Road.COUNT) {
            Look r = rivalLook(st, 0);
            k.sheet(x + 9, y + 11 + d, 50, 12, Kit.CREAM, .01f, .5f, 24);
            face(k, r, x - 9, y + 10.5f + d, 6.5f);
            k.fit(Letters.SMALL, "Match " + (n + 1) + ": " + st.rivals[0].name + (st.side > 1 ? " + " + (st.side - 1) : ""), x + 14, y + 11 + d, 3.9f, .5f, 34, Kit.INK, 0);
        } else k.fit(Letters.SMALL, "You won all 36. Get every star!", x + 9, y + 11 + d, 3.9f, .5f, 46, Kit.INK, 0);
        if (!first) {
            float y1 = 66, y2 = 83;
            tile(TO_ROAD, x - 19.5f, y1, "The road", 0); tile(TO_LOCKER, x + 19.5f, y1, "Clothes", 1); tile(TO_COACH, x - 19.5f, y2, "Coach", 2); tile(TO_FREE, x + 19.5f, y2, "Free match", 3);
        }
        switches(k.left + 11, 90);
    }

    private void tile(int id, float x, float y, String t, int pic) {
        int[] c = {0x1F8A6B, 0x2B59B8, 0xE4502F, 0x6A3FA0};
        float d = k.button(id, 0, x, y, 37, 14, c[pic], 25 + pic);
        float px = x - 12.5f, py = y + d;
        if (pic == 0) for (int i = 0; i < 3; i++) k.cut(Kit.DISC, px - 3 + i * 3, py + 2.4f - i * 2.4f, 1.7f, 1.7f, 0, i < 2 ? Kit.GOLD : Kit.CREAM, .2f, i);
        if (pic == 1) k.item(s, Gear.ALL[save.worn[0]], px, py, 4.4f, 0);
        if (pic == 2) face(k, Coach.look(), px, py, 5);
        if (pic == 3) { k.cut(Kit.HOOP, px + 1, py + 1.6f, 3.6f, 3.2f, 0, Kit.CREAM, 0, 3); k.cut(Kit.DISC, px - 2.6f, py - 3.2f, 1.9f, 1.9f, 0, s.ballColor, .2f, 3); }
        k.fit(Letters.SMALL, t, x + 5.5f, y + d, 4.1f, .5f, 22, Kit.CREAM, 0);
        if (pic == 1 && save.fresh > 0) k.cut(Kit.STAR, x + 17, y - 6 + d, 3, 3, .2f, Kit.GOLD, .4f, 3);
    }

    private void switches(float x, float y) {
        for (int i = 0; i < 2; i++) {
            boolean on = i == 0 ? save.sound : save.music;
            float d = k.button(i == 0 ? SOUND : MUSIC, 0, x + i * 16, y, 13, 11, on ? Kit.CREAM : Kit.GREY, 28 + i);
            k.cut(i == 0 ? Kit.HORN : Kit.NOTE, x + i * 16 - (i == 0 ? .8f : 0), y + d, 3.2f, 3.4f, 0, Kit.INK, 0, 3);
            if (i == 0 && on) k.cut(Kit.RULE, x + 3.2f, y + d, .35f, 1.7f, 0, Kit.INK, 0, 3);
            if (!on) k.cut(Kit.RULE, x + i * 16, y + d, 4.6f, .5f, -.8f, Kit.RED, 0, 3);
        }
    }

    /** The name of the game: big snipped letters, the ball standing in for an a. */
    static void logo(Kit k, Scene s, float x, float y, float size) {
        String t = "Basketball";
        int[] c = {0xE4502F, 0xF7B51F, 0x2B59B8, 0x1F8A6B, 0xE4502F, 0xF07EA6, 0x2B59B8, 0xE4502F, 0x1F8A6B, 0xF7B51F};
        float at = x, z = 13 * size;
        for (int i = 0; i < t.length(); i++) {
            char ch = t.charAt(i);
            float ww = Letters.width(Letters.BIG, ch) * z, up = (M.hash(i, 6) - .5f) * 2.2f * size;
            k.sheet(at + ww / 2 - .3f * size, y + up + .5f * size, ww + 1.4f * size, z * 1.34f, 0xFBF1DC, (M.hash(i, 7) - .5f) * .10f, 1.1f * size, 100 + i);
            Letters.write(k.p, Letters.BIG, "" + ch, (at - .2f * size) * k.u, (y + up + k.top) * k.u, z * k.u, 0, c[i], .25f * k.u);
            at += ww + 1.1f * size;
        }
        k.sheet(x + 24 * size, y + 14.5f * size, 38 * size, 9.6f * size, 0x2A1A3C, -.025f, 1 * size, 112);
        k.big("in Style", x + 24 * size, y + 14.6f * size, 5.6f * size, .5f, 0xF7B51F, 0);
        // A ball hops along beside the words.
        float hop = Math.abs(M.sin(k.clock * 3.1f)), tt = k.clock * .9f;
        s.ball((x + 49.5f * size) * k.u, (y + k.top + (15.5f - 4.5f * hop) * size) * k.u, 4.6f * size * k.u, new float[]{M.cos(tt), 0, M.sin(tt), 0, 1, 0, -M.sin(tt), 0, M.cos(tt)}, 1);
    }

    // ---- The road -----------------------------------------------------------------------------------------------

    private float scroll, scrollTo, flick;
    private boolean drag;

    private float stopX(int n) { return 26 + n * 19 + n / Road.EACH * 6; }
    private float stopY(int n) { return 56 + 14 * M.sin(n * 1.25f + .4f); }
    private float clampScroll(float v) { return M.clamp(v, 0, Math.max(0, stopX(Road.COUNT - 1) + 30 - k.wide)); }

    private void road() {
        if (!drag) { scrollTo = clampScroll(scrollTo + flick / 60); flick *= .94f; }
        scroll += (scrollTo - scroll) * .35f;
        p.begin(places[0] == null ? 0xF4D9A0 : 0xF4D9A0);
        int next = save.next();
        for (int i = 0; i < 6; i++) {
            if (places[i] == null) places[i] = new Place(i);
            float x0 = stopX(i * 6) - 14 - scroll, ww = 6 * 19 + 6;
            if (x0 > k.wide + 5 || x0 + ww < -5) continue;
            land(i, x0, ww);
        }
        // Steps between the stops.
        for (int n = 0; n < Road.COUNT - 1; n++) {
            float xa = stopX(n) - scroll, xb = stopX(n + 1) - scroll;
            if (xb < -9 || xa > k.wide + 9) continue;
            for (int j = 1; j < 5; j++) { float f = j / 5f, x = M.lerp(xa, xb, f), y = M.lerp(stopY(n), stopY(n + 1), f); k.sheet(x, y, 2.0f, 1.0f, n < next ? Kit.GOLD : Kit.CREAM, M.atan2(stopY(n + 1) - stopY(n), xb - xa), .2f, j); }
        }
        for (int n = 0; n < Road.COUNT; n++) {
            float x = stopX(n) - scroll, y = stopY(n);
            if (x < -14 || x > k.wide + 14) continue;
            Road.Stop st = Road.STOPS[n];
            boolean won = (save.stars[n] & 1) != 0, now = n == next, shut = n > next;
            float r = now ? 8.4f + .4f * M.sin(clock * 4) : 6.6f;
            k.area(STOP, n, x - 9, y - 19, x + 9, y + 17);
            if (k.held(STOP, n)) r *= .94f;
            k.cut(NODE, x, y, r, r, 0, won ? Kit.GOLD : now ? Kit.RED : Kit.PALE, 1, n);
            k.big("" + (n + 1), x, y + .2f, now ? 6.6f : 5.4f, .5f, won ? Kit.INK : now ? Kit.CREAM : 0x8C7C6A, 0);
            Look l = rivalLook(st, 0);
            k.sheet(x, y - 13.2f, 11, 10.5f, shut ? 0xDCCDB0 : Kit.CREAM, (n % 2 - .5f) * .06f, .6f, 200 + n % 7);
            face(k, l, x, y - 13.4f, 6.4f);
            if (st.side > 1) { k.sheet(x + 5.6f, y - 9.4f, 5.4f, 4.4f, l.shirt, .05f, .3f, 5); k.text("+" + (st.side - 1), x + 5.6f, y - 9.3f, 3, .5f, Scene.ink(l.shirt)); }
            if (won) k.stars(save.stars[n], x, y + 10.4f, 2.4f, 5);
            else k.item(s, Gear.prize(n), x, y + 12, 4.2f, shut ? .55f : 0);
        }
        backButton();
        k.sheet(k.wide / 2, 8, 94, 11, Kit.CREAM, .006f, 1, 33);
        k.cut(Kit.STAR, k.wide / 2 - 41, 8, 3.4f, 3.4f, .1f, Kit.GOLD, .3f, 2);
        k.text(save.total() + " of " + Road.COUNT * 3, k.wide / 2 - 35, 8.1f, 4, 0, Kit.INK);
        k.text("Won " + Math.min(next, 36) + " of 36", k.wide / 2 + 42, 8.1f, 4, 1, Kit.INK);
        if (next < Road.COUNT) leads(GO, k.wide - k.right - 23, 91, 38, 13, "Match " + (next + 1), Kit.GOLD);
    }
    private static final Cut NODE = Cut.round(13, 1, 1, .06f, 4);

    /** Each place as a strip of cut paper behind its six stops. */
    private void land(int i, float x, float ww) {
        Place q = places[i];
        k.sheet(x + ww / 2, 50, ww + 2, 108 + 2 * k.top, q.sky, 0, 0, 120 + i);
        float mid = x + ww / 2;
        switch (i) {
            case 0: for (int j = 0; j < 4; j++) { k.cut(HOUSE, x + 14 + j * 30, 52, 26, 30 + j % 2 * 7, 0, j % 2 == 0 ? 0xE98A66 : 0xD9694E, .8f, j); k.sheet(x + 14 + j * 30, 36, 5, 7, 0x39224A, 0, 0, j); } break;
            case 1: k.cut(BSUN, x + 26, 34, 22, 22, 0, 0xF26B3A, .5f, 3); for (int j = 0; j < 3; j++) k.cut(SEA, mid + 3 * M.sin(clock * .5f + j), 56 + j * 7, ww + 14, 17, 0, new int[]{0x2F8FC4, 0x2272B0, 0x46B1C2}[j], .5f, j); k.cut(Shapes.sail(), x + 84, 40, 14, 17, 0, 0xE4502F, .6f, 3); break;
            case 2: for (int j = 0; j < 9; j++) { float hh = 22 + 24 * M.hash(j, 5); k.sheet(x + 8 + j * 13, 55 - hh / 2, 11, hh, j % 2 == 0 ? 0x7E3B86 : 0x4B2C72, 0, .6f, j); for (int m = 0; m < 3; m++) k.sheet(x + 6 + j * 13 + m % 2 * 4, 55 - hh + 5 + m * 5, 1.7f, 2.2f, 0xF9C74A, 0, 0, m); } break;
            case 3: for (int j = 0; j < 10; j++) k.cut(FROND[j % 3], x + 6 + j * 12, 62, 26, 34 + 8 * M.hash(j, 2), (M.hash(j, 3) - .5f) * .5f + .03f * M.sin(clock + j), new int[]{0x237A58, 0x2F9A62, 0x7FB64B, 0x0F4C52, 0xE2608F}[j % 5], .5f, j); break;
            case 4: k.cut(HILL, mid, 58, ww, 40, 0, 0x93B3D6, .5f, 3); k.cut(HILL, mid + 5, 60, -ww, 25, 0, 0xF4F7F7, .5f, 4); for (int j = 0; j < 4; j++) k.cut(HOUSE, x + 18 + j * 28, 58, 13, 15, 0, new int[]{0xD9363E, 0xF2B21B, 0x23306B, 0xE77B3A}[j], .5f, j); break;
            default: for (int j = 0; j < 16; j++) k.cut(Shapes.star(1), x + 5 + j * 7.2f, 44 - 26 * M.hash(j, 9), 3, 3, .2f * M.sin(clock + j), 0xF7C531, 0, j); k.cut(BSUN, x + 30, 60, 36, 36, clock * .1f, 0x4C3E9A, .5f, 3); for (int j = 0; j < 7; j++) k.cut(LAMP, x + 60 + j * 9, 34 + 3 * M.sin(j), 7, 8, .05f * M.sin(clock + j), new int[]{0xF7C531, 0xF05A3C, 0xF07EA6}[j % 3], .4f, j);
        }
        k.sheet(mid, 82 + k.top / 2, ww + 2, 56 + k.top, q.sheet[2][0], 0, .8f, 130 + i);
        k.sheet(mid, 101 + k.top / 2, ww + 2, 10 + k.top, q.sheet[3][0], .004f, .6f, 136 + i);
        k.sheet(x + 33, 21, Kit.wide(Letters.BIG, Place.NAMES[i], 5) + 8, 9, Kit.CREAM, -.012f, .8f, 140 + i);
        k.big(Place.NAMES[i], x + 33, 21.1f, 5, .5f, Kit.INK, 0);
    }
    private static final Cut HOUSE = Shapes.house(.25f), BSUN = Shapes.sun(17, .10f), SEA = Shapes.wave(9, .3f), HILL = Shapes.hill(5, .5f, 3), LAMP = Shapes.lantern();
    private static final Cut[] FROND = {Shapes.frond(5, .26f, .1f, 1), Shapes.frond(6, .24f, -.12f, 2), Shapes.leaf(.2f)};

    // ---- Before a match -----------------------------------------------------------------------------------------

    private void versus() {
        Road.Stop st = free ? freeStop : Road.STOPS[number];
        boolean shut = !free && number > save.next();
        backButton();
        String t = free ? "Free match" : "Match " + (number + 1);
        k.sheet(k.wide / 2, 9, 54, 12, Kit.CREAM, .008f, 1, 34);
        k.big(t, k.wide / 2, 9.2f, 6.4f, .5f, Kit.INK, 0);
        // Whoever stands there says who they are.
        for (int i = 0; i < st.side; i++) {
            float x = k.wide - k.right - 32, step = st.side == 3 ? 12.4f : 14.5f, y = (st.side == 3 ? 21 : 24) + i * step;
            Look l = rivalLook(st, i);
            k.sheet(x, y, 56, step - 1.5f, Kit.CREAM, (i % 2 - .5f) * .015f, .9f, 35 + i);
            k.sheet(x - 26, y, 3, step - .5f, l.shirt, .02f, .4f, 38 + i);
            face(k, l, x - 18.5f, y - .3f, 6.6f);
            k.text(st.rivals[i].name, x - 11, y - 2.7f, 3.8f, 0, Kit.INK);
            k.fit(Letters.SMALL, st.rivals[i].says, x - 11, y + 2.9f, 3.5f, 0, 36, 0x6A5A6E, 0);
        }
        String r = "First to " + st.target;
        float lx = k.left + 31;
        k.sheet(lx, 24, 54, 13, Kit.CREAM, .01f, .9f, 39);
        k.text(r, lx, st.rule == null ? 24.1f : 21.3f, 4.2f, .5f, Kit.INK);
        if (st.rule != null) k.fit(Letters.SMALL, st.rule, lx, 27, 3.5f, .5f, 50, 0xC03A20, 0);
        if (!free) {
            k.sheet(lx, 43, 54, 22, Kit.CREAM, -.008f, .9f, 41);
            for (int i = 0; i < 3; i++) {
                boolean on = (save.stars[number] >> i & 1) != 0;
                k.cut(Kit.STAR, lx - 22.5f, 36.6f + i * 6.4f, 2.4f, 2.4f, .1f, on ? Kit.GOLD : Kit.PALE, .3f, i);
                k.fit(Letters.SMALL, i == 0 ? "Win" : Road.ask(st.star[i - 1], st.much[i - 1]), lx - 18, 36.7f + i * 6.4f, 3.3f, 0, 43, Kit.INK, 0);
            }
            Gear.Item g = Gear.prize(number);
            boolean own = save.owns(g);
            k.sheet(k.left + 30, 87, 52, 19, Kit.CREAM, -.01f, 1, 43);
            k.item(s, g, k.left + 14, 87, 6.6f, 0);
            k.text(own ? "You have it" : "Win this", k.left + 24, 84, 3.3f, 0, 0x6A5A6E);
            k.fit(Letters.SMALL, g.name, k.left + 24, 89.6f, 3.8f, 0, 30, Kit.INK, 0);
        }
        float x = k.wide - k.right - 32;
        if (shut) { k.sheet(x, 88, 56, 14, Kit.PALE, 0, .8f, 45); k.fit(Letters.SMALL, "First win match " + (save.next() + 1), x, 88, 4.2f, .5f, 50, Kit.INK, 0); }
        else leads(START, x, 87, 56, 19, "Play", Kit.GOLD);
        if (!free && !shut && save.lost[number] >= 2 && (save.stars[number] & 1) == 0) easier(k.left + 26, 70);
    }

    private void easier(float x, float y) {
        if (save.easier[number] >= 3) return;
        small(EASIER, 0, x, y, 42, 10, "A bit easier, please", 0x8AD3CC, 3.3f);
    }

    /** From a page to the match, by way of a lesson if there is something new to know. */
    private void start(boolean taught) {
        Road.Stop st = free ? freeStop : Road.STOPS[number];
        if (!free && !taught && save.coach && st.lesson >= 0 && save.taught[st.lesson] == 0) { lesson(st.lesson, PLAY); return; }
        place(st.place);
        float level = free ? new float[]{.04f, .25f, .5f, .75f, 1}[save.free[3] % 5] : Road.level(number, save.easier[number]);
        play = new Play(s, k, save, sound, st, null, you, level, free ? 0 : save.easier[number], save.games & 1);
        if (save.games == 0) play = new Play(s, k, save, sound, st, null, you, level, 0, 0);
        go(PLAY);
    }

    private void lesson(int n, int after) {
        afterLesson = after;
        play = new Play(s, k, save, sound, null, new Coach(n), you, .3f, 0, 0);
        go(LESSON);
    }

    private void endLesson() {
        int n = play.coach.lesson;
        save.taught[n]++;
        store();
        if (afterLesson == PLAY) start(true);
        else go(afterLesson);
    }

    // ---- During a match -----------------------------------------------------------------------------------------

    private void pauseThings() {
        float x = k.wide - k.right - 7.5f;
        if (!paused) {
            if (play.g.phase == Match.OVER) return;
            k.shift = -.8f * k.top;
            float d = k.button(PAUSE, 0, x, 7.5f, 11, 10, Kit.CREAM, 46);
            for (int i = -1; i <= 1; i += 2) k.cut(Kit.BAR, x + i * 1.6f, 7.5f + d, 4.4f, 3, 0, Kit.INK, 0, 2);
            k.shift = 0;
            return;
        }
        k.p.alpha = .6f;
        k.sheet(k.wide / 2, 50, k.wide + 9, 112 + 2 * k.top, Kit.INK, 0, 0, 47);
        k.p.alpha = 1;
        float cx = k.wide / 2;
        k.sheet(cx, 50, 96, 78, Kit.CREAM, .006f, 2, 48);
        leads(RESUME, cx, 27, 70, 17, "Go on", Kit.GOLD);
        small(AGAIN, 0, cx - 18.5f, 45, 33, 12, "Start again", 0x2B59B8, 4);
        small(LEAVE, 0, cx + 18.5f, 45, 33, 12, "Leave", 0xE4502F, 4);
        coachSwitch(cx, 62, 70);
        switches(cx - 8, 79);
    }

    private void coachSwitch(float x, float y, float ww) {
        float d = k.button(TEACH, 0, x, y, ww, 12, save.coach ? 0x1F8A6B : Kit.GREY, 49);
        face(k, Coach.look(), x - ww / 2 + 7, y + d, 5.4f);
        k.fit(Letters.SMALL, save.coach ? "Coach helps: on" : "Coach helps: off", x + 6, y + .1f + d, 4, .5f, ww - 18, Kit.CREAM, 0);
    }

    // ---- After a match ------------------------------------------------------------------------------------------

    private int got, had, tip, prize;

    private void finish() {
        boolean w = play.won();
        save.games++;
        had = 0;
        got = 0;
        prize = -1;
        if (!free) {
            had = save.stars[number];
            if (w) {
                got = 1 | (play.earned(0) ? 2 : 0) | (play.earned(1) ? 4 : 0);
                if ((had & 1) == 0) { prize = number; save.fresh++; }
                save.stars[number] |= got;
                save.lost[number] = 0;
            } else save.lost[number]++;
        }
        tip = play.advice(save.advice);
        save.advice = tip;
        store();
        go(RESULT);
        sound.play(w ? "win" : "lose", .8f, 1, 0);
        if (prize == Road.COUNT - 1) sound.play("cheer", .9f, 1, 0);
    }

    private void result() {
        boolean w = play.won();
        float cx = k.wide / 2, sw = Math.min(62, k.wide / 2 - k.left - 40);
        k.sheet(cx, 9, 76, 14, w ? Kit.GOLD : Kit.CREAM, -.008f, 1.2f, 50);
        k.fit(Letters.BIG, !w ? play.stop.rivals[0].name + " won" : prize == Road.COUNT - 1 ? "Champion of the fair!" : "You won!", cx, 9.2f, 8, .5f, 70, Kit.INK, 0);
        // Both strips again, and below them what the points came from.
        for (int t = 0; t < 2; t++) {
            float x = t == 0 ? k.left + 4 : k.wide - k.right - 4;
            play.strip(t, x, 18.5f, sw, 1, false);
            int d = t == 0 ? 1 : -1, row = 0;
            float px = x + d * 29;
            int[] pt = play.points[t].clone();
            for (int n = 0; n < 3; n++) {
                int b = -1;
                for (int i = 0; i < pt.length; i++) if (pt[i] > 0 && (b < 0 || pt[i] > pt[b])) b = i;
                if (b < 0) break;
                float y = 33 + row++ * 8, hh = 7.2f;
                k.sheet(px, y, 52, hh, Kit.CREAM, (n - 1) * .006f, .6f, 53 + n + t * 3);
                k.sheet(px - 21.5f, y, 9, hh + .6f, play.color(t), 0, .3f, 56 + n);
                k.big("" + pt[b], px - 21.5f, y + .1f, 4.4f, .5f, Scene.ink(play.color(t)), 0);
                k.fit(Letters.SMALL, (t == 0 ? Why.OURS : Why.THEIRS)[b], px - 15.5f, y + .1f, 3.6f, 0, 39, Kit.INK, 0);
                pt[b] = 0;
            }
        }
        // The coach says one thing.
        if (save.coach) {
            float y = 88;
            k.sheet(k.left + 41, y - 1f, 74, 23, Kit.CREAM, .006f, 1.2f, 58);
            k.sheet(k.left + 10.5f, y - 1.8f, 14, 24, 0x1F8A6B, -.03f, .8f, 59);
            face(k, Coach.look(), k.left + 10.5f, y - 1, 9.5f);
            k.text(w ? "Next time, too:" : "Next time:", k.left + 20, y - 9.2f, 2.9f, 0, 0x6A5A6E);
            k.lines(Coach.ADVICE[tip], k.left + 20, y - 4.8f, 3.3f, 0, 38, Kit.INK);
            small(DRILL, tip, k.left + 67.5f, y + .5f, 18, 11, "Practise", 0x1F8A6B, 3.4f);
        }
        float x = k.wide - k.right - 26;
        if (!free) {
            // Stars and what they were for.
            float sx = k.left + 33.5f;
            k.sheet(sx, 64.5f, 57, 21, Kit.CREAM, .006f, 1.1f, 60);
            for (int i = 0; i < 3; i++) {
                boolean now = (got >> i & 1) != 0, ever = now || (had >> i & 1) != 0;
                if (now && since - .6f - i * .35f >= 0 && since - .6f - i * .35f < lastDt) sound.play("star", .5f, 1 + i * .12f, 0);
                float pop = now ? M.smooth(.5f + i * .35f, .75f + i * .35f, since) : 1, y = 58 + i * 6.4f;
                k.cut(Kit.STAR, sx - 23.5f, y, 2.9f, 2.9f, 0, Kit.PALE, 0, 1);
                if (ever) k.cut(Kit.STAR, sx - 23.5f, y, 3.1f * pop, 3.1f * pop, (1 - pop) * 2, now ? Kit.GOLD : 0xE0B868, .4f, 1);
                k.fit(Letters.SMALL, i == 0 ? "Win" : Road.ask(play.stop.star[i - 1], play.stop.much[i - 1]), sx - 18.5f, y + .1f, 3.4f, 0, 44, Kit.INK, 0);
            }
            if (prize >= 0) {
                Gear.Item g = Gear.prize(prize);
                float pop = M.smooth(1.5f, 1.9f, since);
                if (since >= 1.5f && since - 1.5f < lastDt) sound.play("prize", .6f, 1, 0);
                boolean on = worn(g);
                k.sheet(cx + 13, 81, 42 * Math.max(.05f, pop), 19, Kit.GOLD, .01f, 1.2f, 61);
                if (pop > .8f) {
                    k.item(s, g, cx + 1, 81, 7, 0);
                    k.fit(Letters.SMALL, g.name, cx + 9.5f, 76.6f, 3.4f, 0, 23, Kit.INK, 0);
                    small(WEAR, 0, cx + 21, 84, 21, 8.4f, on ? "Wearing it" : "Wear it", on ? 0xE9D9BC : 0x2B59B8, 3.3f);
                }
            }
        }
        boolean more = !free && w && number + 1 < Road.COUNT;
        if (more) { leads(NEXT, x, 86, 44, 18, "Next", Kit.GOLD); small(AGAIN, 0, x - 11.5f, 69, 21, 10, "Again", 0x2B59B8, 3.6f); small(TO_ROAD, 0, x + 11.5f, 69, 21, 10, "Road", 0x1F8A6B, 3.6f); }
        else { leads(AGAIN, x, 86, 44, 18, "Again", Kit.GOLD); small(free ? TO_FREE : TO_ROAD, 0, x + 11.5f, 69, 21, 10, free ? "Change" : "Road", 0x1F8A6B, 3.6f); small(BACK, 0, x - 11.5f, 69, 21, 10, "Home", 0x2B59B8, 3.6f); }
        if (!free && !w && save.lost[number] >= 2) easier(cx + 14, 81);
    }

    // ---- Clothes ------------------------------------------------------------------------------------------------

    private int tab;

    private boolean worn(Gear.Item i) { return i.kind == Gear.EXTRA ? save.extra[i.a] == i.id : save.worn[i.kind] == i.id; }

    private void wear(Gear.Item i) {
        if (!save.owns(i)) return;
        if (i.kind == Gear.EXTRA) save.extra[i.a] = save.extra[i.a] == i.id ? 0 : i.id;
        else save.worn[i.kind] = i.id;
        Gear.wear(you, save);
        dressBall();
        store();
    }

    private void locker() {
        save.fresh = 0;
        backButton();
        float x0 = k.wide * .43f, x1 = k.wide - k.right - 5, mid = (x0 + x1) / 2, ww = x1 - x0;
        k.sheet(mid, 55, ww, 82, Kit.CREAM, .004f, 1.6f, 72);
        for (int i = 0; i < 6; i++) {
            float tw = ww / 6, x = x0 + tw * (i + .5f);
            float d = k.button(TAB, i, x, 9, tw - 1.5f, 11, tab == i ? Kit.GOLD : 0xE9D9BC, 73 + i);
            k.fit(Letters.SMALL, i < 5 ? Gear.TITLES[i] : "You", x, 9.1f + d, 3.5f, .5f, tw - 4, Kit.INK, 0);
        }
        if (tab == 5) { looks(x0, mid, ww); return; }
        int n = 0, count = 0;
        for (Gear.Item i : Gear.ALL) if (i.kind == tab) count++;
        int cols = count > 12 ? 5 : 4;
        float cw = (ww - 8) / cols, ch = count > 8 ? 24.5f : 34;
        for (Gear.Item i : Gear.ALL) {
            if (i.kind != tab) continue;
            float x = x0 + 4 + cw * (n % cols + .5f), y = 17 + ch * (n / cols + .5f) + 1;
            n++;
            boolean own = save.owns(i), on = worn(i) && own;
            float d = k.button(ITEM, i.id, x, y, cw - 2, ch - 2, on ? Kit.GOLD : own ? 0xF3E3C4 : 0xDACBAE, 80 + n);
            k.item(s, i, x, y + d - 2.4f, Math.min(ch * .27f, cw * .25f), own ? 0 : .6f);
            k.fit(Letters.SMALL, own ? i.name : "Win match " + (i.stop + 1), x, y + d + ch * .36f, own ? 2.9f : 3.3f, .5f, cw - 5, own ? Kit.INK : 0x54463E, 0);
        }
    }

    private void looks(float x0, float mid, float ww) {
        String[] t = {"Skin", "Hair", "Hair colour", "Number"};
        for (int r = 0; r < 4; r++) {
            float y = 27 + r * 18;
            k.text(t[r], x0 + 7, y, 4, 0, Kit.INK);
            if (r == 0 || r == 2) {
                int[] c = r == 0 ? Gear.SKIN : Gear.HAIR;
                float step = Math.min(8.6f, (ww - 50) / c.length);
                for (int i = 0; i < c.length; i++) {
                    float x = x0 + 44 + step * (i + .5f);
                    boolean on = (r == 0 ? save.skin : save.hair) == i;
                    k.area(LOOKS, r * 100 + i, x - step / 2, y - 6, x + step / 2, y + 6);
                    if (on) k.cut(Kit.DISC, x, y, step * .60f, step * .60f, 0, Kit.INK, 0, 3);
                    k.cut(Kit.DISC, x, y, step * .46f, step * .46f, 0, c[i], .4f, i);
                }
            } else {
                for (int i = 0; i < 2; i++) { float x = x0 + (i == 0 ? 50 : ww - 12), d = k.button(LOOKS, r * 100 + i, x, y, 11, 12, 0x2B59B8, 90 + r * 2 + i); k.cut(i == 0 ? Kit.LEFT : Kit.TRI, x, y + d, 2.6f, 2.6f, 0, Kit.CREAM, 0, 2); }
                float x = x0 + (50 + ww - 12) / 2;
                if (r == 1) face(k, you, x, y, 8.4f); else k.big("" + save.number, x, y, 9, .5f, Kit.INK, 0);
            }
        }
    }

    // ---- The coach's page ---------------------------------------------------------------------------------------

    private void coach() {
        backButton();
        float x0 = k.wide * .36f, x1 = k.wide - k.right - 4, cw = (x1 - x0) / 2;
        k.sheet((x0 + x1) / 2, 8.5f, x1 - x0, 11.5f, Kit.CREAM, .004f, 1, 95);
        k.fit(Letters.SMALL, "Tap a lesson to practise it with me", (x0 + x1) / 2, 8.6f, 4, .5f, x1 - x0 - 8, Kit.INK, 0);
        for (int i = 0; i < Coach.COUNT; i++) {
            float x = x0 + cw * (i % 2 + .5f), y = 23 + i / 2 * 15.7f;
            float d = k.button(DRILL, i, x, y, cw - 2, 14.2f, Kit.CREAM, 96 + i);
            k.sheet(x - cw / 2 + 6.5f, y + d, 9, 13, save.taught[i] > 0 ? Kit.GOLD : 0x1F8A6B, 0, .3f, 97 + i);
            k.big("" + (i + 1), x - cw / 2 + 6.5f, y + d, 5, .5f, save.taught[i] > 0 ? Kit.INK : Kit.CREAM, 0);
            k.text(Coach.TITLES[i], x - cw / 2 + 13, y - 3.2f + d, 4.1f, 0, Kit.INK);
            k.fit(Letters.SMALL, Coach.SHORT[i], x - cw / 2 + 13, y + 3.2f + d, 3.4f, 0, cw - 16, 0x5A4A60, 0);
        }
        coachSwitch(k.left + 31, 91, 56);
    }

    // ---- A free match -------------------------------------------------------------------------------------------

    private static final String[] HOW = {"Very easy", "Easy", "Medium", "Hard", "Very hard"}, RULES = {"Plain", "Keep the ball", "Numbers grow back", "Only net: 1 more", "Slippery"}, SIDES = {"1 against 1", "2 against 2", "3 against 3"};

    private void free() {
        backButton();
        float cx = k.wide / 2;
        k.sheet(cx, 9, 60, 12, Kit.CREAM, .006f, 1, 98);
        k.big("Free match", cx, 9.2f, 6.2f, .5f, Kit.INK, 0);
        String[] now = {Place.NAMES[save.free[0] % 6], SIDES[save.free[1] % 3], RULES[save.free[2] % 5], HOW[save.free[3] % 5]};
        for (int i = 0; i < 4; i++) {
            float y = 26 + i * 14;
            k.sheet(cx, y, 80, 12, Kit.CREAM, (i % 2 - .5f) * .008f, 1, 99 + i);
            for (int d = 0; d < 2; d++) { float x = cx + (d == 0 ? -47 : 47), q = k.button(CHOICE, i * 2 + d, x, y, 12, 12, 0x2B59B8, 60 + i * 2 + d); k.cut(d == 0 ? Kit.LEFT : Kit.TRI, x, y + q, 2.7f, 2.7f, 0, Kit.CREAM, 0, 2); }
            k.fit(Letters.SMALL, now[i], cx, y + .1f, 4.8f, .5f, 72, Kit.INK, 0);
        }
        leads(GO, cx, 87, 62, 18, "Play", Kit.GOLD);
    }

    private void makeFree() {
        Road.Stop st = new Road.Stop();
        int[] f = save.free;
        st.place = f[0] % 6;
        st.side = f[1] % 3 + 1;
        st.target = 11;
        st.court = new float[][][]{Road.PLAIN, Road.CORNERS, Road.DEEP, Road.MIDDLE, Road.SIDES, Road.RICH}[st.place];
        int r = f[2] % 5;
        st.keep = r == 1; st.back = r == 2 ? 2 : 0; st.swish = r == 3; st.ice = r == 4 ? 1 : 0;
        st.rule = r == 0 ? null : RULES[r];
        Road.Player[] all = {Road.PIP, Road.TESS, Road.BRUNO, Road.KITO, Road.SUNNY, Road.JUNO, Road.OTTO, Road.RIO, Road.MINA, Road.DEV, Road.FAYE, Road.BO, Road.LUX, Road.NICO, Road.IVY, Road.ZED, Road.NORA, Road.BEAR, Road.VERA, Road.ACE};
        st.rivals = new Road.Player[st.side];
        // Another rival each time, in turn.
        for (int i = 0; i < st.side; i++) st.rivals[i] = all[(save.games * 3 + i * 7 + f[3] * 4) % all.length];
        st.n = 0;
        freeStop = st;
    }

    // ---- Fingers ------------------------------------------------------------------------------------------------

    private int finger = -1;
    private float downX, downY, lastX;

    public synchronized void touch(int kind, int id, float x, float y) {
        if (gl == null || since < .15f) return;
        boolean playing = (at == PLAY || at == LESSON) && !paused;
        if (kind == DOWN && finger < 0) {
            Kit.Area a = playing ? inside(x, y) : k.at(x, y);
            if (a != null) { finger = id; k.down = a; downX = lastX = x; downY = y; return; }
            if (!playing) { finger = id; downX = lastX = x; downY = y; return; }
        }
        if (id == finger) {
            if (kind == MOVE) {
                if (at == ROAD) {
                    if (!drag && Math.abs(x - downX) > 3 * k.u) { drag = true; k.down = null; }
                    if (drag) { float d = (lastX - x) / k.u; scrollTo = clampScroll(scrollTo + d); flick = flick * .6f + d * 60 * .4f; }
                    lastX = x;
                } else if (k.down != null && k.at(x, y) != null && k.at(x, y).id != k.down.id) k.down = null;
                return;
            }
            if (kind == UP || kind == CANCEL) {
                Kit.Area a = k.down;
                finger = -1;
                k.down = null;
                drag = false;
                if (kind == UP && a != null) act(a.id, a.arg);
                return;
            }
        }
        if (playing) play.touch(kind, id, x, y);
    }

    private Kit.Area inside(float px, float py) { Kit.Area a = k.at(px, py); if (a == null) return null; float x = px / k.u, y = py / k.u - k.top; return x >= a.x0 - 1 && x <= a.x1 + 4 && y >= a.y0 - 4 && y <= a.y1 + 1 ? a : null; }

    private void act(int id, int arg) {
        sound.play("tick", .5f, 1, 0);
        switch (id) {
            case GO:
                if (at == FREE) { free = true; makeFree(); go(VERSUS); break; }
                free = false; number = Math.min(save.next(), Road.COUNT - 1); go(VERSUS); break;
            case START: start(false); break;
            case STOP: free = false; number = arg; go(VERSUS); break;
            case TO_ROAD: go(ROAD); break;
            case TO_LOCKER: tab = 0; go(LOCKER); break;
            case TO_COACH: go(COACH); break;
            case TO_FREE: go(FREE); break;
            case BACK: back(); break;
            case SKIP: endLesson(); break;
            case PAUSE: play.lift(); paused = true; store(); break;
            case RESUME: paused = false; break;
            case AGAIN: if (at == RESULT && free) makeFree(); start(true); break;
            case LEAVE: go(free ? FREE : ROAD); break;
            case SOUND: save.sound = sound.soundOn = !save.sound; store(); break;
            case MUSIC: save.music = sound.musicOn = !save.music; store(); break;
            case TEACH: save.coach = !save.coach; store(); break;
            case TAB: tab = arg; break;
            case ITEM: if (save.owns(Gear.ALL[arg])) wear(Gear.ALL[arg]); else sound.play("no", .4f, 1, 0); break;
            case WEAR: wear(Gear.prize(prize)); break;
            case DRILL: lesson(arg, at == RESULT ? VERSUS : COACH); break;
            case NEXT: number++; go(VERSUS); break;
            case EASIER: save.easier[number] = Math.min(3, save.easier[number] + 1); save.lost[number] = 0; store(); start(true); break;
            case CHOICE: { int[] n = {6, 3, 5, 5}; int i = arg / 2; save.free[i] = (save.free[i] % n[i] + (arg % 2 == 0 ? n[i] - 1 : 1)) % n[i]; if (i == 0) place(save.free[0]); store(); break; }
            case LOOKS: {
                int r = arg / 100, i = arg % 100;
                if (r == 0) save.skin = i;
                if (r == 1) save.cut = (save.cut + (i == 0 ? 8 : 1)) % 9;
                if (r == 2) save.hair = i;
                if (r == 3) save.number = (save.number + (i == 0 ? 99 : 1)) % 100;
                Gear.wear(you, save);
                store();
                break;
            }
            default:
        }
    }
}
