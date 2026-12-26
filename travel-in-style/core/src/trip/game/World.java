package trip.game;

import java.util.ArrayList;
import java.util.List;
import trip.gfx.Gl;
import trip.gfx.Ink;
import trip.gfx.Pic;
import trip.story.Story;

/** What is seen out of doors: the land sliding by, the road with its hills, the bus, and everybody on it or beside it. */
public final class World {
    public static final class Land { public final String name; final int n; Land(String s) { name = s; n = landOf(s); } }

    /** Somebody in the picture. x and y are where the feet are, on the bus or on the road. */
    public static final class Body {
        public final int who;
        public float x, y, tx, ty, size = 0.54f, tsize = 0.54f, face = 1, tface = 1, hop, lift, shown = 1;
        public String mood = "calm", act;
        public boolean sit = true, up, held, talking, side, out, dance, cycles;
        float blink = 2, flap, phase;
        Body(int who) { this.who = who; phase = who * 1.7f; blink = 1 + who * 0.37f; stiff = 60 + who * 13 % 50; for (int i = 0; i < 4; i++) hand[i] = 30; }
        /** Turns to the side: 1 right, -1 left, 0 to us. */
        public void look(int d) { side = d != 0; if (d != 0) tface = d; }
        /** Leaning towards somebody: 1 right, -1 left. */
        float lean, tlean;
        /** Changes with every line, so that the hands do something else. */
        int words;
        /** How long they have been doing it. */
        float acted;
        /** In the last dance: what they do, with whom, and how far that takes them from their place. */
        int role; Body mate; float dx, dy;
        /** The pile of strips: how far it is pushed aside, parted and bent, each on its own spring. */
        float shear, vshear, gap, vgap, bend, vbend, wave, glance; final float stiff;
        /** Front and back hand, from the shoulder. */
        final float[] hand = new float[4];
        /** 0 on the ground, 1 floating; steps; the beat of the dance; and what is only true of a few. */
        float air, stride, walk, beat;
        /** Below 1 while the pile is still being laid, strip by strip. */
        float made = 1; boolean trumpet, child;
        public void calm() { mood = "calm"; up = talking = false; tlean = 0; }
        /** How the feet of whoever sits move by themselves: everybody has a way of their own. */
        float idle(int i, float time) {
            float t = time + phase;
            if (child || held) return 24 * (float) Math.sin(t * (held ? 7 : 3.4f) + i * 2.4f);
            switch (who % 5) {
                case 1: return i == 0 ? 12 : -6 - 9 * Math.max(0, (float) Math.sin(t * 8)) * (Math.sin(t * 0.7f) > 0.2f ? 1 : 0);
                case 2: return i == 0 ? 30 : 0;
                case 3: return i == 0 ? -12 : 20;
                case 4: return i == 0 ? 4 : -16 + 5 * (float) Math.sin(t * 0.6f);
                default: return i == 0 ? 16 : 4;
            }
        }
    }

    static final int FREE = 0, COUPLE = 1, SIDE = 2, HORN = 3, STIFF = 4, JUMP = 5, CLAP = 6, WATCH = 7;
    static float ease(float u) { u = Math.max(0, Math.min(1, u)); return u * u * (3 - 2 * u); }
    void sortByDepth() { java.util.Collections.sort(bodies, new java.util.Comparator<Body>() { public int compare(Body a, Body b) { return Float.compare(a.y + a.dy, b.y + b.dy); } }); }

    final Platform platform;
    final Story story;
    public final Ink ink;
    public final Pic parts = new Pic("parts", true, false, true, true);
    final Folk folk;
    final Scenery land2;
    public static final String[] LANDS = {"village", "mill", "lake", "houses", "town", "forest", "hut", "snow", "gorge", "tunnel", "lemon", "harbour", "sea"};
    /** The light in each land, on the bus and those in it. */
    private static final int[] LIGHT = {0xffffff, 0xffffff, 0xffffff, 0xffffff, 0xdcd8ff, 0xdcf5e8, 0xffffff, 0xffffff, 0xffffff, 0xe4e0ff, 0xffffff, 0xffffff, 0xfff4e6};

    public Land land, next;
    /** How far the bus has come, its speed, and where along the way the present set stands. */
    public float travelled, speed, setAt = -9999, time, shake;
    /** 0 to 1 while the next country slides over this one. */
    public float wipe = -1;
    /** How far the barn has flown apart. */
    public float barn;
    /** Where the barn stands along the way. */
    float barnAt = -99999;
    /** Animals on the road. */
    List<Motor.Beast> herd = new ArrayList<Motor.Beast>();
    private int[] canvas;
    private int cw, ch;
    /** The road's line on the screen where it is flat. */
    public float road;
    /** The camera: how near, which point it looks at, and where on the screen that point is (as a share of the screen). */
    public float zoom = 1, fx = 540, fy = 1000, ax = 0.5f, ay = 0.52f, tzoom = 1, tfx = 540, tfy = 1000, tax = 0.5f, tay = 0.52f, pan, tpan;
    public final List<Body> bodies = new ArrayList<Body>();
    public final Body driver, emil;
    public boolean inCave, showBus = true;
    /** Snow on the bus: how much is left on each point of a grid. */
    public float[] cover;
    public String coverName;
    public static final int CX = 20, CY = 20;
    /** How high the bus is above the flat, how it is tilted (up is positive), and how far its strips have come apart. */
    public float high, tilt, loose, vloose;
    /** The stripes of the road: the colours of those who were helped. */
    public int[] stripes = {};
    public int slots = 8;

    World(Platform p, Story s, Ink ink) {
        platform = p; story = s; this.ink = ink;
        try { folk = new Folk(new String(p.asset("folk.txt"), "UTF-8")); } catch (java.io.UnsupportedEncodingException e) { throw new RuntimeException(e); }
        land2 = new Scenery(ink); past = new Past(ink, folk);
        driver = new Body(31); driver.x = driver.tx = 906; driver.y = driver.ty = 868; driver.look(1);
        emil = new Body(s.who("emil")); emil.x = emil.tx = 134; emil.y = emil.ty = 868;
    }
    private final Past past;
    void lost() { parts.lost(); canvas = null; shots.clear(); }

    /** Everybody in the picture, a bit each. */
    int mask() { int m = 0; for (Body b : bodies) if (b.who < 29) m |= 1 << b.who; if (emilShown) m |= 1; return m; }
    public String name(int w) { return w == 31 || w == Story.YOU ? "you" : story.id.get(w); }
    public Body body(int w) { if (w == Story.YOU) return driver; for (Body b : bodies) if (b.who == w) return b; return w == emil.who ? emil : null; }
    public Body add(int w) { Body b = body(w); if (b == null) { b = fresh(w); bodies.add(b); } return b; }
    Body fresh(int w) { Body b = new Body(w); b.trumpet = name(w).equals("otto"); b.child = name(w).equals("sami") || name(w).equals("pia"); return b; }
    /** Like add, also for the conductor on foot. */
    Body add2(int w) { for (Body b : bodies) if (b.who == w) return b; Body b = fresh(w); bodies.add(b); return b; }
    public static int landOf(String n) { for (int i = 0; i < 13; i++) if (LANDS[i].equals(n)) return i; return 0; }

    /** Shows a land at once. */
    public void put(String n) { if (land != null && land.name.equals(n)) return; land = new Land(n); next = null; wipe = -1; }
    public void prepare(String n) { if (next == null || !next.name.equals(n)) next = new Land(n); }
    public void change() { if (next != null && wipe < 0) wipe = 0; }

    // ---- Small pictures of the places --------------------------------------------------------------------------------------------------------------

    private final java.util.Map<Integer, int[]> shots = new java.util.HashMap<Integer, int[]>();
    private final java.util.TreeSet<Integer> asked = new java.util.TreeSet<Integer>();
    static final int SW = 640, SH = 640;
    /** A picture of a place, 0 while it isn't there yet; autumn for the way home. */
    int shot(int land, boolean autumn) { int k = land + (autumn ? 100 : 0); int[] t = shots.get(k); if (t == null) { asked.add(k); return 0; } return t[1]; }
    private static final String[] PAST = {"storm", "baby", "walk", "lantern", "wait"};
    /** A picture of long ago; 0 while it isn't there yet. */
    int memory(String n) { for (int i = 0; i < 5; i++) if (PAST[i].equals(n)) { int[] t = shots.get(1000 + i); if (t != null) return t[1]; asked.add(1000 + i); return 0; } throw new IllegalArgumentException(n); }
    private void take(Gl gl, int k) {
        if (k >= 1000) {
            int[] t = gl.target(Past.W, Past.H); int pw = ink.pw(), ph = ink.ph();
            ink.view(Past.W, Past.H, 1); ink.into(t[0], 0, 0, 0); flat(); past.draw(PAST[k - 1000]); ink.flush(); ink.size(pw, ph); shots.put(k, t); return;
        }
        int[] t = gl.target(SW, SH);
        int pw = ink.pw(), ph = ink.ph(); float r = road, U = climb, z = zoom, q = tzoom, X = fx, Y = fy, A = ax, C = ay, hi = high, T = travelled, S = setAt, P = pan; boolean h = homeward;
        ink.view(SW, SH, SW / 1700f);
        road = 1330; zoom = 1; fx = fy = ax = ay = 0; high = climb = 0; travelled = 5200; pan = 0; homeward = k >= 100; land2.time = 3; setAt = travelled + 90;
        ink.into(t[0], 0, 0, 0); camera();
        List<Bump> keep = new ArrayList<Bump>(bumps); bumps.clear(); float bk = barnAt; barnAt = -99999; scene(k % 100, true); ink.flush(); bumps.addAll(keep); barnAt = bk;
        ink.size(pw, ph); road = r; zoom = z; tzoom = q; fx = X; fy = Y; ax = A; ay = C; high = hi; climb = U; travelled = T; setAt = S; pan = P; homeward = h;
        shots.put(k, t);
    }

    /** Hands pictures over; true when there is all that is needed. */
    boolean load(Gl gl) {
        parts.ask(platform);
        if (parts.hand(gl)) return false;
        if (!parts.ready()) return false;
        if (!asked.isEmpty()) take(gl, asked.pollFirst());
        return true;
    }

    // ---- The road's hills --------------------------------------------------------------------------------------------------------------------------

    static final int HUMP = 0, RAMP = 1, HILL = 2, WAVES = 3, DIP = 4, SPRING = 5, WATER = 6, WIND = 7;
    /** Something in the road: where it starts, how long and how high. */
    static final class Bump { int kind; float x, len, high; boolean told; Bump(int k, float x, float l, float h) { kind = k; this.x = x; len = l; high = h; } }
    final List<Bump> bumps = new ArrayList<Bump>();
    /** How high the road lies at a point of the way. */
    float rise(float at) {
        float h = 0;
        for (int i = 0; i < bumps.size(); i++) {
            Bump b = bumps.get(i); float u = (at - b.x) / b.len;
            if (u <= 0 || u >= 1 || b.kind >= SPRING) continue;
            float s = (float) Math.sin(u * Math.PI);
            if (b.kind == HUMP || b.kind == HILL) h += b.high * s * s; else if (b.kind == DIP) h -= b.high * s * s;
            else if (b.kind == WAVES) h += b.high * s * (float) Math.pow(Math.sin(u * Math.PI * 4), 2);
            else h += u < 0.72f ? b.high * (float) Math.pow(u / 0.72f, 2.1f) : 0;      // a ramp ends in the air
        }
        return h;
    }
    /** The road's line in design points at this place of the picture. */
    float ground(float x) { return road - rise(x + travelled + pan); }

    // ---- Time -------------------------------------------------------------------------------------------------------------------------------------------

    private static float to(float a, float b, float q) { return a + (b - a) * Math.min(1, q); }
    private float was, jerk;
    public void step(float dt) {
        time += dt; land2.time = time;
        travelled += speed * dt;
        if (wipe >= 0 && next != null) { wipe += dt / 1.5f; if (wipe >= 1) { land = next; next = null; wipe = -1; setAt = -9999; } }
        for (int i = bumps.size() - 1; i >= 0; i--) if (bumps.get(i).x + bumps.get(i).len < travelled - 2600) bumps.remove(i);
        float q = dt * 3.6f;
        zoom = to(zoom, tzoom, q); fx = to(fx, tfx, q); fy = to(fy, tfy, q); ax = to(ax, tax, q); ay = to(ay, tay, q); pan = to(pan, tpan, dt * 3);
        // What the bus does to those in it.
        jerk = dt <= 0 ? 0 : Math.max(-3000, Math.min(3000, (speed - was) / dt)); was = speed;
        vloose += (-loose * 160 - vloose * 9) * dt; loose += vloose * dt;
        step(driver, dt); step(emil, dt);
        for (int i = bodies.size() - 1; i >= 0; i--) step(bodies.get(i), dt);
    }
    /** Everybody is thrown about: by is how hard, 1 for a proper bump. */
    void jolt(float by) { for (Body b : bodies) if (!b.out) jolt(b, by); if (emilShown) jolt(emil, by); jolt(driver, by); vloose += 60 * by; }
    private void jolt(Body b, float by) { b.vgap += (70 + b.who * 7 % 40) * by; b.vbend += (b.who % 2 == 0 ? 190 : -150) * by; b.vshear += (b.who % 3 - 1) * 26 * by; b.hop = Math.max(b.hop, 0.6f * by); }
    private void step(Body b, float dt) {
        b.shown = Math.min(1, b.shown + dt * 6); b.made = Math.min(1, b.made + dt * 1.5f);
        float px = b.x;
        if (!b.held) { float d = Math.abs(b.tx - b.x) + Math.abs(b.ty - b.y); b.x = to(b.x, b.tx, dt * 9); b.y = to(b.y, b.ty, dt * 9); if (d > 40 && !b.out) b.lift = Math.min(26, d * 0.12f); }
        float vx = dt > 0 ? (b.x - px) / dt : 0;
        b.lift = to(b.lift, b.held ? 14 : 0, dt * 8);
        b.size = to(b.size, b.tsize, dt * 9);
        b.lean = to(b.lean, b.tlean, dt * 5);
        if (b.hop > 0) b.hop = Math.max(0, b.hop - dt * 2.4f);
        // Turning: the face slides round the pile.
        float f = b.tface - b.face; b.face += Math.signum(f) * Math.min(Math.abs(f), dt * 11);
        b.blink -= dt; b.acted = b.act == null ? 0 : b.acted + dt;
        if (b.blink < -0.12f) b.blink = 2.2f + (float) (Math.sin(time * 7 + b.phase) + 1) * 1.6f;
        if (b.talking) b.flap += dt; else b.flap = 0;
        // Now and then everybody looks somewhere else, each at a time of their own.
        float g = (float) Math.sin(time * (0.31f + b.who % 5 * 0.03f) + b.phase * 2.3f), look = b.who == 31 ? 1 : g > 0.55f ? 1 : g < -0.65f ? -1 : 0.25f; b.glance += (look - b.glance) * Math.min(1, dt * 9);
        // The springs. Those standing outside don't feel the bus.
        float push = b.out ? 0 : -jerk * 0.014f + tilt * 60, st = b.stiff;
        float bend = push * 1.0f + b.lean * (b.talking ? 20 : 11) - vx * 0.02f + (b.held ? 16 * (float) Math.sin(time * 5 + b.who) : 0) + (b.dance ? 16 * (float) Math.sin(b.beat * Math.PI + b.who) : 0) + 2.5f * (float) Math.sin(time * 0.9f + b.phase);
        b.vbend += ((bend - b.bend) * st * 1.5f - b.vbend * 7) * dt; b.bend += b.vbend * dt; b.bend = Math.max(-60, Math.min(60, b.bend));
        float shear = push * 0.055f - vx * 0.0035f + b.lean * 0.5f + (b.dance ? 1.6f * (float) Math.sin(b.beat * Math.PI + 1.2f) : 0);
        b.vshear += ((shear - b.shear) * st * 1.8f - b.vshear * 8) * dt; b.shear += b.vshear * dt; b.shear = Math.max(-6, Math.min(6, b.shear));
        float gap = b.air * 5.5f + (b.held ? 3 : 0) + b.hop * 2.5f + (b.mood.equals("wow") ? 1.4f : 0) + (b.mood.equals("sad") ? -0.6f : 0);
        b.vgap += ((gap - b.gap) * st * 3.2f - b.vgap * 9) * dt; b.gap += b.vgap * dt; if (b.gap < -1.2f) { b.gap = -1.2f; b.vgap = Math.abs(b.vgap) * 0.4f; } b.gap = Math.min(11, b.gap);
        b.wave = to(b.wave, b.air * 7 + (b.held ? 5 : 0) + (b.dance ? 3 : 0), dt * 5);
        if (b.air > 0 && loose < 0.01f && high <= 0.01f) b.air = Math.max(0, b.air - dt * 3);
        // Walking.
        float w = b.sit ? 0 : Math.min(1, Math.abs(vx - (b.out ? 0 : 0)) / 160); b.walk = to(b.walk, w, dt * 10); b.stride += Math.min(1200, Math.abs(vx)) * dt * 0.024f; if (b.out && !b.held && Math.abs(vx) > 60 && !b.dance) b.face = b.tface = vx > 0 ? 1 : -1;
        hands(b, dt);
    }
    private void hands(Body b, float dt) {
        float t = time + b.phase, f = b.face < 0 ? -1 : 1, x0 = b.sit ? 58 : f * 26, y0 = b.sit ? 88 : 104, x1 = b.sit ? 44 : f * -22, y1 = b.sit ? 92 : 104;
        if (b.talking) {
            // Hands talk along, each with a few gestures of their own.
            int g = ((int) (b.flap / 0.55f) * 3 + b.who + b.words * 2) % 5; float q = (float) Math.sin(b.flap * 9);
            if (g == 1) { x0 = f * 86; y0 = 16 + q * 8; } else if (g == 2) { x0 = f * 72; y0 = -44 + q * 10; } else if (g == 3) { x0 = f * 74; y0 = 26; x1 = f * -52; y1 = 20 + q * 9; } else if (g == 4) { x0 = f * 50; y0 = -4 + q * 12; }
            if (b.up && g < 3) { x1 = f * -58; y1 = -52 + q * 12; }
        } else if (b.up) { x0 = f * 66; y0 = -58 + 8 * (float) Math.sin(t * 7); }
        else if (b.mood.equals("wow")) { x0 = f * 84; y0 = -30; x1 = f * -80; y1 = -22; }
        else if (b.mood.equals("glad")) { x0 = f * 64; y0 = -30 + 6 * (float) Math.sin(t * 6); }
        if (b.act != null) {
            if (b.act.equals("cheer")) { float q = (float) Math.sin(time * 11 + b.who); x0 = 64; y0 = -66 + 18 * q; x1 = -62; y1 = -66 - 18 * q; }
            else if (b.act.equals("read")) { x0 = 66; y0 = 30; x1 = 38; y1 = 34; }
            else if (b.act.equals("play") && b.trumpet) { x0 = f * 62; y0 = -26; x1 = f * 46; y1 = -22; }
            else if (b.act.equals("play") || b.act.equals("notes")) { x0 = 54 + 10 * (float) Math.sin(time * 9); y0 = 34; x1 = 30; y1 = 10; }
            else { x0 = f * 92; y0 = 4 + 5 * (float) Math.sin(t * 3); }
        }
        if (b.held) { x0 = 60; y0 = -74 + 10 * (float) Math.sin(time * 9); x1 = -58; y1 = -70 - 10 * (float) Math.sin(time * 9); }
        else if (b.air > 0.05f) { float a = b.air; x0 += (74 + 12 * (float) Math.sin(t * 2.7f) - x0) * a; y0 += (-64 + 16 * (float) Math.sin(t * 2.1f) - y0) * a; x1 += (-70 + 12 * (float) Math.sin(t * 2.3f) - x1) * a; y1 += (-54 + 16 * (float) Math.sin(t * 1.9f + 1) - y1) * a; }
        if (b.dance) {
            float q = (float) Math.sin(b.beat * Math.PI), r = (float) Math.sin(b.beat * Math.PI * 2 + b.who);
            if (b.role == COUPLE) { x0 = f * 84; y0 = 6 + 14 * q; x1 = f * 66; y1 = 34; }
            else if (b.role == HORN) { x0 = f * 62; y0 = -26; x1 = f * 46; y1 = -22; }
            else if (b.role == SIDE) { x0 = f * 78; y0 = -6; x1 = -f * 30; y1 = b.up ? -60 : 96; }
            else if (b.role == STIFF) { x0 = f * 30; y0 = 96 - 14 * Math.abs(q); x1 = -f * 28; y1 = 98; }
            else if (b.role == CLAP) { float c = 14 + 26 * Math.abs(q); x0 = f * (34 + c); y0 = 2; x1 = f * (34 - c); y1 = 2; }
            else if (b.role != WATCH) switch (b.who % 3) { case 0: x0 = 62; y0 = -60 + 26 * q; x1 = -60; y1 = -60 - 26 * q; break; case 1: x0 = 40 + 44 * q; y0 = 30 - 40 * r; x1 = -40 + 44 * q; y1 = 30 + 40 * r; break; default: x0 = 72; y0 = 20 - 74 * Math.max(0, q); x1 = -72; y1 = 20 - 74 * Math.max(0, -q); }
        }
        float k = Math.min(1, dt * (b.dance || b.act != null ? 16 : 11));
        b.hand[0] += (x0 - b.hand[0]) * k; b.hand[1] += (y0 - b.hand[1]) * k; b.hand[2] += (x1 - b.hand[2]) * k * 0.9f; b.hand[3] += (y1 - b.hand[3]) * k * 0.9f;
    }

    // ---- Where things are -------------------------------------------------------------------------------------------------------------------------

    /** The bus lies this far down; people on it are placed from here. */
    public float busX() { return -pan; }
    public float busY() { return road - 1012 - high + bob(); }
    private float bob() { return speed < 5 ? (float) Math.sin(time * 30) * 0.5f : (float) Math.sin(time * 21) * 1.6f * Math.min(1, speed / 900) + shake * (float) Math.sin(time * 60); }
    /** The tilt turns the bus about the middle of its wheels. */
    private float[] tilted(float x, float y) { if (tilt == 0) return new float[]{x, y}; float cx = busX() + 600, cy = busY() + 960, c = (float) Math.cos(-tilt), s = (float) Math.sin(-tilt); return new float[]{cx + c * (x - cx) - s * (y - cy), cy + s * (x - cx) + c * (y - cy)}; }

    /** How far somebody floats above their seat. */
    float drift(Body b) { return b.air <= 0 || b.out ? 0 : b.air * (34 + 14 * (float) Math.sin(time * 1.7f + b.phase * 2)); }
    /** Where a body's feet are in design points before the camera. */
    public float footX(Body b) { return b.out ? b.x - pan : b.x + busX() + (b.air > 0 ? b.air * 10 * (float) Math.sin(time * 1.3f + b.phase) : 0); }
    public float footY(Body b) { return b.out ? b.y + road : b.y + busY() - drift(b); }
    static final float BIG = 1.52f;
    /** The middle of a head, seen through the camera, and its half width. */
    public float[] head(Body b) {
        String n = name(b.who);
        float s = b.size * BIG * folk.size(n), x = footX(b) + (b.dance ? b.dx : 0), y = footY(b) + (b.dance ? b.dy : 0) - b.lift;
        boolean goat = n.equals("goat") && !b.sit;
        if (b.cycles) { x += 60 * s; y -= 300 * s; } else { x += (goat ? 100 * (b.face < 0 ? -1 : 1) : b.sit ? -30 + b.bend : b.bend) * s; y -= ((goat ? 172 : Folk.chin(b)) + 70) * s; }
        float[] p = b.out ? new float[]{x, y} : tilted(x, y);
        return new float[]{p[0] * zoom + camX(), p[1] * zoom + camY(), 62 * s * zoom};
    }
    /** How far the top of a head is above its middle. */
    float brow(Body b) { return (folk.high(name(b.who)) - 70) * b.size * BIG * folk.size(name(b.who)) * zoom; }
    public float camX() { return ax * ink.W - fx * zoom; }
    public float camY() { return ay * ink.H - (fy - climb * 1) * zoom; }
    /** The camera goes up with the bus, a little late. */
    public float climb;
    /** Back from the screen to design points. */
    public float inX(float x) { return (x - camX()) / zoom; }
    public float inY(float y) { return (y - camY()) / zoom; }
    public void wide() { tzoom = 1; tax = 0.5f; tay = 0.52f; tfx = ink.W / 2; tfy = 0.52f * ink.H; }
    /** On the road: far enough away to see what is coming. */
    public void ride(float z) { tzoom = z; tax = 0.03f; tay = 0.745f; tfx = 0; tfy = road; }
    public void close(Body a, Body b) {
        float x = b == null ? footX(a) : (footX(a) + footX(b)) / 2, d = b == null ? 0 : Math.abs(footX(a) - footX(b));
        tzoom = Math.min(1.7f, Math.min(ink.W, 1300) / (d + 420));
        tax = 0.5f; tay = 0.56f; tfx = x; tfy = (footY(a) + (b == null ? footY(a) : footY(b))) / 2 - 210;
        tfx = Math.max(ink.W * 0.5f / tzoom - 0.1f * ink.W, Math.min(ink.W * 1.1f - ink.W * 0.5f / tzoom, tfx));
    }

    // ---- Pictures ----------------------------------------------------------------------------------------------------------------------------------------

    void camera0() { camera(); }
    private void camera() { ink.zoom = zoom; ink.ox = camX(); ink.oy = camY(); }
    public void flat() { ink.zoom = 1; ink.ox = ink.oy = 0; }

    private void scene(int l, boolean withSet) {
        Scenery s = land2;
        s.x0 = inX(0) - 4; s.x1 = inX(ink.W) + 4; s.y0 = inY(0) - 4; s.y1 = inY(ink.H) + 4; s.road = road; s.way = travelled + pan; s.up = climb; s.home = homeward;
        s.behind(l, this);
        if (withSet) { float x = setAt - travelled - pan; if (x < s.x1 && x > s.x0 - 2200) s.set(l, x, road, this); }
        float bx = barnAt - travelled - pan; boolean shed = l == 0 && bx > s.x0 - 2600 && bx < s.x1 && !homeward;
        if (shed) s.barn(bx, road, barn, false);
        s.poles(this);
        way(l, s);
    }
    /** The road itself: a bundle that goes on under everything. Each of its stripes is somebody who was helped. */
    private void way(int l, Scenery s) {
        int g = s.ground(l), g2 = s.ground2(l), n = Math.max(slots, stripes.length); float w = 23, deep = n * w + 13;
        // The ground: its stripes follow the road's hills, the deeper the less.
        float step = 60, a = (float) Math.floor((s.x0 + s.way) / step) * step - s.way;
        for (float x = a; x < s.x1; x += step) for (float p = x, q; p < x + step; p = q) { q = lip(p, x + step); ink.patch(p, ground(p + 0.01f) + 8, q, ground(q - 0.01f) + 8, q, Math.max(s.y1, road + 700), p, Math.max(s.y1, road + 700), g, 1); }
        ink.gloss = 0.35f;
        for (int i = 0; i < 9; i++) { ink.line(); float k = Math.max(0, 0.80f - i * 0.11f), y = road + deep + 62 + i * 118; if (y - 60 > s.y1) break; for (float x = a; x < s.x1 + step; x += step) ink.to(x, y - (soft(x) - 0) * k); ink.ready(); ink.band(0, 46, g2, 1); }
        ink.gloss = 1;
        // The road, cut where a ramp ends in the air.
        step = 34; a = (float) Math.floor((s.x0 + s.way) / step) * step - s.way - step;
        ink.line(); ink.to(a, ground(a));
        for (float x = a; x < s.x1 + step; ) {
            float q = lip(x, x + step); boolean cut = q < x + step - 0.01f;
            ink.to(q - (cut ? 0.5f : 0), ground(q - (cut ? 0.5f : 0)));
            if (cut) { road(n, w); ink.line(); ink.to(q + 0.5f, ground(q + 0.5f)); }
            x = cut ? q + 0.02f : q; if (cut) { float z = (float) (Math.floor((x + s.way) / step) + 1) * step - s.way; if (z > x) { ink.to(z, ground(z)); x = z; } }
        }
        road(n, w);
        // Dashes tell the speed.
        for (int k = (int) Math.floor((s.x0 + s.way) / 340); k <= (s.x1 + s.way) / 340; k++) { float x = k * 340 - s.way; if (lip(x - 20, x + 160) < x + 160) continue; ink.line(); for (int i = 0; i <= 4; i++) ink.to(x + i * 34, ground(x + i * 34)); ink.ready(); ink.band(deep + 13, 10, Scenery.Y, 1); }
    }
    private void road(int n, float w) {
        ink.ready(); ink.band(6, 12, Folk.WHITE, 1); float d = 13;
        for (int i = 0; i < n; i++, d += w) ink.band(d + w / 2, w - 1.8f, i < stripes.length ? stripes[i] : i % 2 == 0 ? 0x2c2548 : 0x362e56, 1);
    }
    /** The edge of a ramp between two places in the picture, or the second of them. */
    private float lip(float x, float to) { for (int i = 0; i < bumps.size(); i++) { Bump b = bumps.get(i); if (b.kind == RAMP) { float e = b.x + b.len * 0.72f - travelled - pan; if (e > x + 0.02f && e < to) to = e; } } return to; }
    /** The hills without the sharp edges of ramps. */
    private float soft(float x) { float h = 0; for (int i = -4; i <= 4; i++) h += rise(x + travelled + pan + i * 130); return h / 9; }

    public void draw(Gl gl) {
        ink.shineBy = Math.max(0, ink.shineBy);
        if (inCave) { drawCave(); return; }
        if (wipe >= 0 && next != null) {
            if (canvas == null || cw != ink.pw() || ch != ink.ph()) { if (canvas != null) gl.delete(canvas); cw = ink.pw(); ch = ink.ph(); canvas = gl.target(cw, ch); }
            ink.into(canvas[0], 0, 0, 0);
            camera(); scene(next.n, false);
            ink.into(-1, 0.1f, 0.1f, 0.15f);
            camera(); scene(land.n, true); flat();
            // The next country comes in strips.
            int n = 18; for (int i = 0; i < n; i++) { float u = ease(wipe * 1.9f - (i * 7 % n) / (float) n * 0.9f), y0 = ink.H * i / n, y1 = ink.H * (i + 1) / n; if (u > 0) ink.show(canvas[1], ink.W * (1 - u), y0, ink.W, y1, 0, i / (float) n, u, (i + 1f) / n); }
            camera();
        } else { ink.into(-1, 0.1f, 0.1f, 0.15f); camera(); scene(land.n, true); }
        weather();
        for (int i = 0; i < bumps.size(); i++) if (bumps.get(i).kind >= SPRING) extra(bumps.get(i));
        for (Motor.Beast b : herd) beast(b);
        if (showBus) drawBus();
        for (int i = 0; i < reels.size(); i++) { Motor.Reel r = reels.get(i); if (!r.got) reel(r.x - travelled - pan, road - r.y + 14 * (float) Math.sin(time * 3 + r.x), 1, REEL[r.hue], time * 2.5f + r.x); }
        if (land.n == 0 && !homeward && wipe < 0) { float bx = barnAt - travelled - pan; if (bx > inX(0) - 4800) { land2.x0 = inX(0) - 4; land2.x1 = inX(ink.W) + 4; land2.barn(bx, road, barn, true); } }
        for (Body b : bodies) if (b.out && !b.held) person(b);
    }

    private void drawCave() {
        ink.into(-1, 0.06f, 0.05f, 0.12f); camera();
        float x0 = inX(0) - 4, x1 = inX(ink.W) + 4, y0 = inY(0) - 4, y1 = inY(ink.H) + 4, o = travelled * 0.8f, P = 520;
        ink.fill(x0, y0, x1, y1, 0x3a3168, 1);
        for (int k = (int) Math.floor((x0 + o) / P) - 1; k <= (x1 + o) / P + 1; k++) for (int j = 0; j < 9; j++) { float x = k * P - o + (j % 2) * P / 2, y = road - 90 - j * 190; ink.bar(x, y, P - 14, 176, 20, 0, (j + k) % 3 == 0 ? 0x4b3f86 : 0x43387a, 1); ink.bar(x, y + 40, P - 80, 12, 4, 0, 0x574a98, 1); ink.bar(x, y - 20, P - 130, 12, 4, 0, 0x574a98, 1); }
        land2.x0 = x0; land2.x1 = x1; land2.way = travelled + pan; way(9, land2);
    }

    public int light() { return inCave ? 0xb0a8e0 : LIGHT[land.n]; }

    static final int DARK = 0x1c1732;
    public void drawBus() {
        float x = busX(), y = busY(), a = loose;
        ink.turn(-tilt, x + 600, y + 960);
        wings(x, y);
        int red = tint(0xf0302f), deep = tint(0xb51d2c), orange = tint(0xff7a1a), cream = tint(0xfbf7ea), yellow = tint(0xffc21a), dark = tint(DARK);
        // Behind everybody: the dark inside, the seats, the rails.
        ink.bar(x + 520, y + 250, 1000, 470, 30, 0, dark, 1); ink.bar(x + 535, y + 690, 1030, 420, 20, 0, dark, 1);
        for (int d = 0; d < 2; d++) for (int i = 0; i < 4; i++) ink.bar(x + 520, y + (d == 0 ? 96 : 544) + i * 9, 960, 3, 1, 0, 0x2d2650, 1);
        for (int i = 0; i < 7; i++) if (!(i == 0 && !bench)) seat(x + App.SX[i], y + App.seatY(i), i);
        seat(x + 134, y + 868, 7); seat(x + 906, y + 868, 8);
        ink.undo();
        person(emilShown ? emil : null); person(driver);
        for (Body b : bodies) if (!b.out && !b.held) person(b);
        ink.turn(-tilt, x + 600, y + 960);
        // The shell: strips that come apart in the air, the roof most of all.
        float r1 = 30 * a, r2 = 15 * a, k = 5 * a;
        shell(x, y - r1 - r2 - k * 3, new int[]{red, orange, yellow, cream}, k);
        ink.bar(x + 1030, y + 262 - r2, 20, 330, 4, 0, red, 1); ink.bar(x + 10, y + 262 - r2, 20, 330, 4, 0, red, 1);
        int[] mid = {cream, yellow, orange, red, deep}; for (int i = 0; i < 5; i++) ink.bar(x + 520 + i * 6, y + 466 + i * (13.5f + k * 0.4f) - r2 * 0.6f, 1050 + i * 14, 12, 4, 0, mid[i], 1);
        ink.bar(x + 12, y + 700, 22, 350, 4, 0, red, 1); ink.bar(x + 1064, y + 590, 18, 130, 4, 0.10f, cream, 1); ink.bar(x + 1076, y + 740, 20, 190, 4, 0, red, 1);
        int[] low = {cream, yellow, orange, red, deep}; for (int i = 0; i < 5; i++) ink.bar(x + 542, y + 876 + i * (13.5f + k * 0.5f) + r2 * 0.3f, 1090 - i * 8, 12, 4, 0, low[i], 1);
        // Steering wheel, sign, lamps.
        ink.line(); ink.arc(x + 1006, y + 752, 40, 0, (float) Math.PI * 2); ink.closed(); ink.band(0, 9, cream, 1); ink.bar(x + 1022, y + 810, 9, 110, 3, -0.3f, cream, 1);
        ink.bar(x + 540, y + 502, 470, 62, 8, 0, 0x17132a, 1); ink.middle(Ink.TITLE, 46, homeward ? "7  GOING HOME" : "7  TO THE SEA", x + 540, y + 518, 0xffc21a, 1);
        ink.disc(x + 1068, y + 866, 24, yellow, 1); ink.disc(x + 1070, y + 866, 14, cream, 1); ink.bar(x + 2, y + 850, 12, 34, 4, 0, 0xff74b1, 1);
        for (int i = 0; i < 2; i++) wheel(x + (i == 0 ? 300 : 900), y + 940 + a * 26, travelled / 72);
        if (cover != null) drawCover(x, y);
        ink.undo();
    }
    public boolean bench = true;

    /** Rolls of tape in the air, and how far the roof is spread to glide, 0 to 1; how strongly tapes fly behind the bus. */
    List<Motor.Reel> reels = new ArrayList<Motor.Reel>();
    public float spread, trail;
    static final int[] REEL = {0xff3f8e, 0xffc21a, 0x1fc7be, 0xff7a1a, 0x9a5cf0};
    /** A roll, with its loose end in the wind. */
    void reel(float x, float y, float s, int c, float turn) {
        ink.line(); for (int i = 0; i <= 8; i++) ink.to(x - i * 17 * s, y + 46 * s + (float) Math.sin(time * 9 - i * 0.8f) * i * 2.2f * s); ink.ready(); ink.band(0, 25 * s, 0x17132a, 1); ink.band(0, 18 * s, c, 1);
        ink.disc(x, y, 62 * s, 0x17132a, 1); ink.disc(x, y, 56 * s, c, 1); ink.disc(x, y, 45 * s, Folk.mix(c, 0x17132a, 0.30f), 1); ink.disc(x, y, 41 * s, c, 1); ink.disc(x, y, 28 * s, 0xfbf7ea, 1); ink.disc(x, y, 19 * s, 0x17132a, 1);
        for (int i = 0; i < 3; i++) ink.bar(x + 23.5f * s * (float) Math.cos(turn + i * 2.09f), y + 23.5f * s * (float) Math.sin(turn + i * 2.09f), 9 * s, 7 * s, 2 * s, turn + i * 2.09f, 0xd8b98a, 1);
    }
    /** A small still roll, for counting. */
    void reel2(float x, float y, float s, int c) { ink.disc(x, y, 62 * s, 0x17132a, 1); ink.disc(x, y, 53 * s, c, 1); ink.disc(x, y, 27 * s, 0xfbf7ea, 1); ink.disc(x, y, 18 * s, 0x17132a, 1); }
    /** Springs, water and wind on the road. */
    private void extra(Bump b) {
        float x = b.x - travelled - pan; if (x > inX(ink.W) + 100 || x + b.len < inX(0) - 100) return;
        if (b.kind == SPRING) {
            // A coil under a plate; it is long after it has thrown somebody.
            float q = b.told ? 1 : 0.32f + 0.04f * (float) Math.sin(time * 9), h = 210 * q, y = ground(x + 100);
            for (int i = 0; i < 6; i++) ink.bar(x + 100, y - 8 - i * h / 6, 180 - i * 6, 15, 7, i % 2 == 0 ? 0.10f : -0.10f, i % 2 == 0 ? 0xff7a1a : 0xffc21a, 1);
            ink.bar(x + 100, y - h - 12, 250, 26, 8, 0, 0x17132a, 1); ink.bar(x + 100, y - h - 14, 238, 16, 6, 0, 0xff3f8e, 1);
        } else if (b.kind == WATER) {
            for (int j = 0; j < 4; j++) { ink.line(); int n = (int) (b.len / 45); for (int i = 0; i <= n; i++) { float e = Math.min(1, Math.min(i, n - i) / 3f), X = x + i * b.len / n; ink.to(X, ground(X) - 34 * e + j * 20 * e + 9 * e * (float) Math.sin(time * (4 + j) + X * 0.012f + travelled * 0.012f + j)); } ink.ready(); ink.band(0, 21, j == 0 ? 0xfbf7ea : j == 1 ? 0x57c8ff : j == 2 ? 0x2a8df0 : 0x1f63c9, 1); }
        } else for (int i = 0; i < 15; i++) {
            // The wind: strips that rise and wave.
            float X = x + b.len * ((i * 0.618f) % 1), u = (time * (0.55f + i % 4 * 0.09f) + i * 0.37f) % 1, Y = ground(X) - 60 - u * 1750, a = Math.min(1, Math.min(u * 5, (1 - u) * 5)) * 0.8f;
            ink.line(); for (int j = 0; j <= 6; j++) ink.to(X + 60 * (float) Math.sin(time * 2 + j * 0.7f + i), Y - j * 34); ink.ready(); ink.band(0, 15, i % 3 == 0 ? 0xfbf7ea : i % 3 == 1 ? 0xbfe9ff : 0xffe98a, a);
        }
    }
    /** What the bus lets fly: her roof spread out to glide, and tapes behind her when she rushes. */
    private void wings(float x, float y) {
        int[] c = {0xf0302f, 0xff7a1a, 0xffc21a, 0xfbf7ea, 0x1fc7be, 0xff3f8e};
        if (spread > 0.02f) for (int i = 5; i >= 0; i--) for (int d = 0; d < 2; d++) {
            float a = spread * (0.10f + i * 0.145f) + 0.03f * (float) Math.sin(time * 17 + i), l = 520 * spread + 60, sx = x + (d == 0 ? 250 : 790), sy = y + 24;
            ink.line(); for (int j = 0; j <= 7; j++) { float r = l * j / 7, k = a + 0.055f * j; ink.to(sx + (d == 0 ? -1 : 1) * r * (float) Math.cos(k), sy - r * (float) Math.sin(k) * 0.95f + r * r * 0.00055f); } ink.ready(); ink.band(0, 40, 0x17132a, 1); ink.band(0, 32, c[i], 1);
        }
        if (trail > 0.02f) for (int i = 0; i < 6; i++) {
            float l = 190 + 420 * trail + 60 * (float) Math.sin(i * 2.3f), Y = y + 60 + i * 150;
            ink.line(); for (int j = 0; j <= 9; j++) ink.to(x + 16 - l * j / 9, Y + (float) Math.sin(time * 16 - j * 0.9f + i) * j * 4); ink.ready(); ink.band(0, 24, c[i], Math.min(1, trail * 3));
        }
    }
    private int tint(int c) { return Folk.tint(c, light()); }
    private void seat(float x, float y, int i) { int c = tint(i % 2 == 0 ? 0x1fa79f : 0xd0206f), d = Folk.mix(c, DARK, 0.45f); for (int j = 0; j < 9; j++) ink.bar(x - 76, y - 122 - j * 13.5f, 15, 12, 3, 0, j % 2 == 0 ? c : d, 1); for (int j = 0; j < 2; j++) ink.bar(x - 26, y - 92 + j * 13.5f, 112, 12, 3, 0, j == 0 ? c : d, 1); ink.bar(x - 26, y - 38, 14, 74, 3, 0, d, 1); }
    /** The roof: bands round the top corners, one above the other. */
    private void shell(float x, float y, int[] c, float gap) { for (int i = 0; i < c.length; i++) { float o = i * (15 + gap), r = 90 - i * 15; ink.line(); ink.to(x + 10 + i * 15, y + 130 + o * 0.4f); ink.arc(x + 10 + i * 15 + r, y + 12 + o + r, r, (float) Math.PI, (float) Math.PI * 1.5f); ink.arc(x + 1030 - i * 15 - r, y + 12 + o + r, r, (float) -Math.PI / 2, 0); ink.to(x + 1030 - i * 15, y + 130 + o * 0.4f); ink.ready(); ink.band(0, 13.4f, c[i], 1); } }
    private void wheel(float x, float y, float a) {
        ink.disc(x, y, 76, 0x17132a, 1); ink.disc(x, y, 56, tint(0xfbf7ea), 1); ink.disc(x, y, 43, 0x17132a, 1);
        for (int i = 0; i < 3; i++) ink.bar(x, y, 78, 13, 3, a + i * (float) Math.PI / 3, tint(0xff7a1a), 1); ink.disc(x, y, 15, tint(0xffc21a), 1);
    }
    /** Sheep, geese and cows: small piles that stand in the way until they are asked. */
    private void beast(Motor.Beast b) {
        float x = b.x - travelled - pan; if (x < inX(0) - 300 || x > inX(ink.W) + 300) return;
        float u = b.aside, up = (float) Math.sin(Math.min(1, u * 1.05f) * Math.PI) * 300, t = time * 5 + b.x, y = ground(x) - up - u * 95, s = 1 - 0.22f * u, open = b.off && b.hop < 1.2f ? 0.5f + 0.5f * (float) Math.sin(time * 26) : 0, f = b.off ? 1 : -1; x += u * 130;
        ink.turn((float) Math.sin(u * Math.PI) * 0.25f, x, y - 70);
        int[] body = b.kind == 0 ? new int[]{0xd3c9ee, 0xfbf7ea, 0xfbf7ea, 0xd3c9ee, 0xfbf7ea} : b.kind == 1 ? new int[]{0xfbf7ea, 0xfbf7ea, 0xd3c9ee} : new int[]{0xb06a34, 0xfbf7ea, 0xb06a34, 0x7d4420, 0xfbf7ea, 0xb06a34};
        float w = b.kind == 0 ? 150 : b.kind == 1 ? 96 : 210, leg = b.kind == 1 ? 34 : 48, gap = 16 + 9 * (float) Math.sin(u * Math.PI);
        for (int i = 0; i < (b.kind == 1 ? 2 : 4); i++) ink.bar(x - w * 0.36f * s + i * w * (b.kind == 1 ? 0.5f : 0.24f) * s, y - leg / 2, 12, leg + 8, 3, u > 0 && u < 1 ? 0.5f * (float) Math.sin(t * 3 + i * 2) : 0, b.kind == 1 ? 0xff7a1a : 0x4b3a80, 1);
        for (int i = 0; i < body.length; i++) ink.bar(x + 3 * (float) Math.sin(t * 0.6f + i), y - leg - 4 - i * gap, (w - Math.abs(i - body.length / 2f + 0.5f) * 14) * s, 15, 6, 0, body[i], 1);
        float hx = x + f * w * 0.52f * s, hy = y - leg - body.length * gap - (b.kind == 1 ? 62 : 6);
        if (b.kind == 1) for (int i = 0; i < 5; i++) ink.bar(x + f * (w * 0.3f + i * 3) * s, y - leg - 44 - i * gap, 24, 14, 4, 0, 0xfbf7ea, 1);
        int face = b.kind == 0 ? 0x4b3a80 : b.kind == 1 ? 0xfbf7ea : 0xb06a34;
        for (int i = 0; i < 4; i++) ink.bar(hx + f * (i == 1 ? 9 : 0), hy - i * 15 + (i == 0 ? open * 9 : 0), (b.kind == 1 ? 46 : 64) - i * 6, 14, 4, 0, i == 0 && b.kind != 0 ? b.kind == 1 ? 0xff7a1a : 0xff74b1 : b.kind == 0 && i == 3 ? 0xfbf7ea : face, 1);
        ink.disc(hx + f * 8, hy - 31, 7, b.kind == 0 ? 0xfbf7ea : 0x17132a, 1); ink.disc(hx + f * 9, hy - 31, 3.5f, b.kind == 0 ? 0x17132a : 0xfbf7ea, 1);
        ink.undo();
    }
    public boolean emilShown = true;
    /** The second chapter: the bus drives the other way. */
    public boolean homeward;

    /** Snow lies in strips; rubbing makes them thinner until they are gone. */
    private void drawCover(float x, float y) {
        for (int j = 0; j < CY; j++) for (int i = 0; i < CX; i++) {
            float a = (cover[j * (CX + 1) + i] + cover[j * (CX + 1) + i + 1] + cover[(j + 1) * (CX + 1) + i + 1] + cover[(j + 1) * (CX + 1) + i]) / 4;
            if (a <= 0.03f) continue;
            float cx = x - 20 + 1120f * (i + 0.5f) / CX, cy = y + 330 + 700f * (j + 0.5f) / CY, top = 330 + 60 * (float) Math.sin(i * 0.5f) + 40 * (float) Math.sin(i * 1.3f);
            if (cy - y < top + 20) continue;
            ink.bar(cx, cy, 1120f / CX + 3, (700f / CY - 2) * Math.min(1, a * 1.1f), 5, 0, j % 3 == 0 ? 0xd8ecff : 0xfbf7ea, 1);
        }
    }

    public void person(Body b) {
        if (b == null) return;
        float x = footX(b) + (b.dance ? b.dx : 0), y = footY(b) + (b.dance ? b.dy : 0);
        if (!b.out) ink.turn(-tilt, busX() + 600, busY() + 960);
        person(b, x, y, b.size, light());
        if (!b.out) ink.undo();
    }
    public void person(Body b, float x, float y, float size, int light) {
        String n = name(b.who);
        float s = size * BIG;
        b.beat = time / 0.44f + (b.who % 4) * 0.25f;
        float swing = b.dance ? (float) Math.abs(Math.sin(b.beat * Math.PI)) : 0, hopping = !b.dance ? 0 : swing * (b.role == COUPLE ? 10 : b.role == SIDE || b.role == HORN ? 5 : b.role == STIFF || b.role == WATCH ? 0 : b.role == JUMP ? 60 : 12 + b.who * 7 % 5 * 6);
        float jump = b.lift + (b.hop > 0 ? (float) Math.abs(Math.sin(b.hop * Math.PI)) * (b.sit && !b.held ? 14 : 40) : 0) + hopping;
        if (b.out && !b.held) for (int i = 0; i < 2; i++) ink.bar(x, y + 6 + i * 11, (150 - i * 44) * s * (b.cycles ? 1.8f : 1), 8, 4, 0, 0x17132a, 0.35f * b.shown);
        if (b.cycles) { cyclist(b, n, x, y, s, light); return; }
        boolean float2 = b.air > 0.05f && !b.held;
        if (float2) ink.turn(b.air * 0.10f * (float) Math.sin(time * 1.1f + b.phase * 3), x, y - 200 * s);
        folk.draw(ink, b, n, x, y - jump, s, time, light);
        if (float2) ink.undo();
        // What is held out, and what is sung.
        if (b.act != null && !b.dance && !b.act.equals("cheer") && !b.act.equals("read") && !b.act.equals("play") && !b.act.equals("notes")) {
            float hx = x + ((b.sit ? -30 : 0) + b.bend + b.hand[0]) * s, hy = y - jump - ((b.sit ? 212 : 232) - b.hand[1]) * s; float big = (b.act.startsWith("i_") ? 0.62f : 0.52f) * s / 0.82f * Math.min(1, b.acted * 6), sway = 0.06f * (float) Math.sin(time * 3);
            // The bell of the trumpet points away from whoever holds it.
            if (b.act.equals("trumpet") && b.face < 0 && parts.ready()) { float[] f = parts.part(b.act); ink.part(parts, b.act, hx, hy - 34 * s, f[6] / 2, f[7] / 2, -big, big, sway); } else ink.mid(parts, b.act, hx, hy - 34 * s, big, sway);
        }
        if (b.act != null && (b.act.equals("notes") || b.act.equals("play"))) for (int i = 0; i < 3; i++) {
            float u = (time * 0.7f + i / 3f) % 1, q = Math.min(1, Math.min(u * 6, (1 - u) * 3)), nx = x + (60 + 60 * u + 14 * (float) Math.sin(u * 9 + i * 2)) * s, ny = y - (400 + 170 * u) * s; int c = i == 0 ? 0xffc21a : i == 1 ? 0xff74b1 : 0x1fc7be;
            ink.bar(nx, ny, 30 * s, 20 * s, 9 * s, -0.3f, c, q); ink.bar(nx + 13 * s, ny - 30 * s, 6 * s, 62 * s, 2, 0, c, q); ink.bar(nx + 24 * s, ny - 56 * s, 28 * s, 11 * s, 2, 0.3f, c, q);
        }
    }
    /** Felix on his bicycle: hips on the saddle, feet on the pedals, the wheels as fast as the bus. */
    private void cyclist(Body b, String n, float x, float y, float s, int light) {
        ink.turn(0, 0, 0, x, y);
        float t = time * 5, q = s / 0.82f; int[] ring = {0x17132a, 0xffc21a, 0x17132a};
        for (int i = 0; i < 2; i++) { float wx = (i == 0 ? -110 : 120) * q; for (int j = 0; j < 3; j++) { ink.line(); ink.arc(wx, -72 * q, (68 - j * 9) * q, 0, (float) Math.PI * 2); ink.closed(); ink.band(0, 8 * q, ring[j], 1); } for (int j = 0; j < 3; j++) ink.bar(wx, -72 * q, 96 * q, 4 * q, 1, t + j * 1.05f, 0xfbf7ea, 1); }
        float px = 0, py = -72 * q, hx = -58 * q, hy = -196 * q;
        for (int i = 0; i < 2; i++) {
            float a = t * 0.6f + i * (float) Math.PI, fx = px + 28 * q * (float) Math.cos(a), fy = py + 28 * q * (float) Math.sin(a), kx = (hx + fx) / 2 + 46 * q, ky = (hy + fy) / 2 - 8 * q;
            if (i == 1) { ink.bent(new float[]{-110 * q, -72 * q, -50 * q, -170 * q, 90 * q, -176 * q, 120 * q, -72 * q}, 4, 10); ink.band(0, 13 * q, 0xf0302f, 1); ink.bent(new float[]{-50 * q, -170 * q, px, py, 90 * q, -176 * q}, 3, 6); ink.band(0, 13 * q, 0xf0302f, 1); ink.bent(new float[]{90 * q, -176 * q, 84 * q, -216 * q, 116 * q, -226 * q}, 3, 8); ink.band(0, 10 * q, 0xfbf7ea, 1); ink.bar(-56 * q, -184 * q, 74 * q, 13 * q, 5, 0, 0x7d4420, 1); }
            ink.bent(new float[]{hx, hy, kx, ky, fx, fy}, 3, 20 * q); ink.ribbon(new int[]{0x6d7196, i == 0 ? 0x3a3266 : 0x4b3a80}, 13 * q, 1, 1); ink.bar(fx + 9 * q, fy + 6 * q, 44 * q, 13 * q, 3, 0, 0xfbf7ea, 1);
        }
        ink.undo();
        // The upper half of him, leaning on the handlebars.
        boolean was = b.sit; float bend = b.bend; b.sit = true; b.bend = 34 + 3 * (float) Math.sin(t * 1.2f); b.hand[0] = 74; b.hand[1] = 34; b.hand[2] = 70; b.hand[3] = 38;
        folk.half = true; folk.draw(ink, b, n, x - 34 * q, y - 74 * q, s, time, light); folk.half = false; b.sit = was; b.bend = bend;
    }

    /** Little things in the air: seeds, fireflies, snow. Their paths are fixed curves, so nothing is random. */
    private void weather() {
        flat();
        int l = land.n, n = l == 7 ? 70 : l == 5 ? 24 : l == 1 || l == 10 || l == 0 ? 14 : 0;
        for (int i = 0; i < n; i++) {
            float a = i * 0.618f % 1, d = i * 0.381f % 1, t = time * (l == 7 ? 0.20f : 0.03f) * (0.7f + d), y = l == 7 ? (a + t) % 1 : 0.30f + 0.4f * a + 0.03f * (float) Math.sin(time * 0.9f + i);
            float x = (d * 3.1f + (float) Math.sin(time * 0.5f + i) * 0.03f + time * 0.01f - travelled * 0.0005f) % 1;
            if (x < 0) x += 1;
            float len = 12 + Math.min(120, speed * 0.03f) * (0.5f + d), X = x * ink.W * 1.2f - ink.W * 0.1f, Y = y * ink.H * 0.8f;
            if (l == 5) { float g = 0.4f + 0.6f * Math.abs((float) Math.sin(time * 1.3f + i * 2)); ink.disc(X, Y, 20, 0xffc21a, g * 0.25f); ink.disc(X, Y, 7, 0xffe98a, g); }
            else ink.bar(X, Y, len, l == 7 ? 9 : 6, 3, 0, l == 7 ? 0xfbf7ea : homeward ? 0xff7a1a : 0xfbf7ea, 0.85f);
        }
        camera();
    }
}
