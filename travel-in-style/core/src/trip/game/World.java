package trip.game;

import java.util.ArrayList;
import java.util.List;
import trip.gfx.Gl;
import trip.gfx.Ink;
import trip.gfx.Pic;
import trip.story.Story;

/** What is seen out of doors: the land sliding by, the bus, and everybody on it or beside it. */
public final class World {
    /** One country: its pictures. */
    public static final class Land {
        public final String name;
        final Pic sky, far, mid, near, set;
        Land(String n) { name = n; sky = new Pic("sky_" + n, false, false, false, false); far = new Pic("far_" + n, true, true, false, true); mid = new Pic("mid_" + n, true, true, false, true); near = new Pic("near_" + n, true, true, false, true); set = new Pic("set_" + n, true, false, false, true); }
        Pic[] all() { return new Pic[]{sky, far, mid, near, set}; }
        boolean ready() { for (Pic p : all()) if (!p.ready()) return false; return true; }
    }

    /** Somebody in the picture. x and y are where the feet are, on the bus or on the road. */
    public static final class Body {
        public final int who;
        public final Pic pic;
        public float x, y, tx, ty, size = 0.54f, tsize = 0.54f, face = 1, tface = 1, turn, hop, lift, sway, shown;
        public String mood = "calm", act;
        public boolean sit = true, up, held, talking, side, out, dance, cycles;
        float blink = 2, flap, phase;
        Body(int who, Pic p) { this.who = who; pic = p; phase = who * 1.7f; blink = 1 + who * 0.37f; }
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
        public void calm() { mood = "calm"; up = talking = false; tlean = 0; }
    }

    static final int FREE = 0, COUPLE = 1, SIDE = 2, HORN = 3, STIFF = 4, JUMP = 5, CLAP = 6, WATCH = 7;
    static float ease(float u) { u = Math.max(0, Math.min(1, u)); return u * u * (3 - 2 * u); }
    void sortByDepth() { java.util.Collections.sort(bodies, new java.util.Comparator<Body>() { public int compare(Body a, Body b) { return Float.compare(a.y + a.dy, b.y + b.dy); } }); }

    final Platform platform;
    final Story story;
    public final Ink ink;
    public final Pic parts = new Pic("parts", true, false, true, true), bus = new Pic("bus", true, false, true, true), lens = new Pic("lens", true, false, false, false), grain = new Pic("grain", true, true, false, false), cave = new Pic("cave", false, true, false, true);
    private final Pic[] who = new Pic[32];
    public final Pic[] thumb = new Pic[13];
    public static final String[] LANDS = {"village", "mill", "lake", "houses", "town", "forest", "hut", "snow", "gorge", "tunnel", "lemon", "harbour", "sea"};
    /** Family of light in each land: a tint for the bus and those on it. */
    private static final int[] LIGHT = {0xffffff, 0xfff6e4, 0xffffff, 0xffffff, 0xb9b4e0, 0x9fc0d0, 0xf4f6ff, 0xeef4ff, 0xfff0e2, 0xc4c2dc, 0xfffbee, 0xffffff, 0xfff0de};

    public Land land, next;
    /** How far the bus has come, its speed, and where along the way the present set stands. */
    public float travelled, speed, setAt = -9999, time, shake;
    /** 0 to 1 while the next country is painted over this one. */
    public float wipe = -1;
    private int[] canvas;
    private int cw, ch;
    /** The road's line on the screen. */
    public float road;
    public float zoom = 1, fx = 540, fy = 1000, tzoom = 1, tfx = 540, tfy = 1000, pan, tpan;
    public final List<Body> bodies = new ArrayList<Body>();
    public final Body driver, emil;
    public boolean seaHall, inCave, showBus = true, bench = true;
    /** Dust or snow on the bus: how much is left on each point of a grid. */
    public float[] cover;
    public String coverName;
    public static final int CX = 20, CY = 20;

    World(Platform p, Story s, Ink ink) {
        platform = p; story = s; this.ink = ink;
        for (int i = 0; i < s.id.size(); i++) who[i] = new Pic("who_" + s.id.get(i), true, false, true, true);
        who[31] = new Pic("who_you", true, false, true, true);
        for (int i = 0; i < 13; i++) thumb[i] = new Pic("thumb_" + LANDS[i], false, false, false, true);
        driver = new Body(31, who[31]); driver.x = driver.tx = 906; driver.y = driver.ty = 868; driver.look(1);
        emil = new Body(s.who("emil"), who[s.who("emil")]); emil.x = emil.tx = 134; emil.y = emil.ty = 868;
    }

    void lost() { for (Pic m : memories.values()) m.lost(); for (Pic p : pics()) p.lost(); if (land != null) for (Pic p : land.all()) p.lost(); if (next != null) for (Pic p : next.all()) p.lost(); canvas = null; }
    private List<Pic> pics() { List<Pic> l = new ArrayList<Pic>(); l.add(parts); l.add(bus); l.add(lens); l.add(grain); l.add(cave); for (Pic p : who) if (p != null) l.add(p); for (Pic p : thumb) l.add(p); return l; }

    /** Everybody in the picture, a bit each. */
    int mask() { int m = 0; for (Body b : bodies) if (b.who < 29) m |= 1 << b.who; if (emilShown) m |= 1; return m; }
    public Pic picture(int w) { return who[w == Story.YOU ? 31 : w]; }
    public Body body(int w) { if (w == Story.YOU) return driver; for (Body b : bodies) if (b.who == w) return b; return w == emil.who ? emil : null; }
    public Body add(int w) { Body b = body(w); if (b == null) { b = new Body(w, picture(w)); b.pic.ask(platform); bodies.add(b); } return b; }
    public static int landOf(String n) { for (int i = 0; i < 13; i++) if (LANDS[i].equals(n)) return i; return 0; }

    /** Shows a land at once. */
    public void put(String n) { if (land != null && land.name.equals(n)) return; if (land != null) drop(land); if (next != null && next.name.equals(n)) { land = next; next = null; } else land = new Land(n); wipe = -1; for (Pic p : land.all()) p.ask(platform); }
    public void prepare(String n) { if (next != null && next.name.equals(n)) return; if (next != null) drop(next); next = new Land(n); for (Pic p : next.all()) p.ask(platform); }
    private void drop(Land l) { for (Pic p : l.all()) dead.add(p); }
    private final List<Pic> dead = new ArrayList<Pic>();
    public void change() { if (next != null && wipe < 0) wipe = 0; }

    /** Hands pictures over, one a frame; all of them when there is nothing to look at yet. */
    boolean load(Gl gl, boolean all) {
        for (Pic p : dead) if (!needed(p)) p.drop(gl);
        dead.clear();
        List<Pic> l = new ArrayList<Pic>();
        l.add(parts); l.add(bus); l.add(grain); l.add(lens); l.add(driver.pic); l.add(emil.pic);
        if (land != null) for (Pic p : land.all()) l.add(p);
        for (Body b : bodies) l.add(b.pic);
        if (next != null) for (Pic p : next.all()) l.add(p);
        for (Pic p : thumb) l.add(p);
        l.addAll(wanted);
        l.add(cave);
        boolean ok = true;
        for (int i = wanted.size() - 1; i >= 0; i--) if (wanted.get(i).ready()) wanted.remove(i);
        for (Pic p : l) { if (all && p != cave) { if (!p.ready()) p.now(platform, gl); } else if (p.hand(gl)) return false; if (!p.ready()) ok = false; }
        return ok;
    }
    private final java.util.Map<String, Pic> memories = new java.util.HashMap<String, Pic>();
    /** A picture of the night forty years ago. */
    Pic memory(String n) { Pic p = memories.get(n); if (p == null) { p = new Pic("mem_" + n, false, false, false, true); memories.put(n, p); } return p; }
    /** Somebody may have come back since they were let go. */
    private boolean needed(Pic p) { if (p == driver.pic || p == emil.pic || wanted.contains(p)) return true; for (Body b : bodies) if (b.pic == p) return true; return false; }
    /** Lets go of people who are not needed any more. */
    public void tidy(boolean[] keep) { for (Pic m : memories.values()) if (m.ready()) dead.add(m); for (int i = 0; i < 31; i++) if (who[i] != null && who[i].ready() && body(i) == null && !keep[i]) dead.add(who[i]); }
    public boolean seen() { return parts.ready() && bus.ready() && land != null && land.ready(); }

    // ---- Time -------------------------------------------------------------------------------------------------------------------------------------------

    private static float to(float a, float b, float q) { return a + (b - a) * Math.min(1, q); }

    public void step(float dt) {
        time += dt;
        travelled += speed * dt;
        if (wipe >= 0 && next != null) {
            if (next.ready()) wipe += dt / 1.5f;
            if (wipe >= 1) { drop(land); land = next; next = null; wipe = -1; setAt = -9999; }
        }
        float q = dt * 3.6f;
        zoom = to(zoom, tzoom, q); fx = to(fx, tfx, q); fy = to(fy, tfy, q); pan = to(pan, tpan, dt * 3);
        step(driver, dt); step(emil, dt);
        for (int i = bodies.size() - 1; i >= 0; i--) step(bodies.get(i), dt);
    }
    private void step(Body b, float dt) {
        if (b.pic.ready()) b.shown = Math.min(1, b.shown + dt * 6);
        if (!b.held) { float d = Math.abs(b.tx - b.x) + Math.abs(b.ty - b.y); b.x = to(b.x, b.tx, dt * 9); b.y = to(b.y, b.ty, dt * 9); if (d > 40) b.lift = Math.min(26, d * 0.12f); }
        b.lift = to(b.lift, b.held ? 14 : 0, dt * 8);
        b.size = to(b.size, b.tsize, dt * 9);
        b.sway = to(b.sway, 0, dt * 5); b.lean = to(b.lean, b.tlean, dt * 5);
        if (b.hop > 0) b.hop = Math.max(0, b.hop - dt * 2.4f);
        // Turning is a flip of the paper, quick enough to feel like a turn of the head.
        float f = b.tface - b.face; b.face += Math.signum(f) * Math.min(Math.abs(f), dt * 11);
        b.blink -= dt; b.acted = b.act == null ? 0 : b.acted + dt;
        if (b.blink < -0.12f) b.blink = 2.2f + (float) (Math.sin(time * 7 + b.phase) + 1) * 1.6f;
        if (b.talking) b.flap += dt; else b.flap = 0;
    }

    /** The bus lies this far down; people on it are placed from here. */
    public float busX() { return -pan; }
    public float busY() { return road - 1012 + bob(); }
    private float bob() { return speed < 5 ? (float) Math.sin(time * 30) * 0.5f : ((float) Math.sin(time * 9.1f) * 2.4f + (float) Math.sin(time * 5.3f) * 1.8f) * Math.min(1, speed / 500) + shake * (float) Math.sin(time * 60); }

    /** Where a body's feet are in design points before the camera. */
    public float footX(Body b) { return b.out ? b.x - pan : b.x + busX(); }
    public float footY(Body b) { return b.out ? b.y + road : b.y + busY(); }
    /** The middle of a head, seen through the camera. */
    public float[] head(Body b) {
        float s = b.size, h = b.sit ? 524 : 664;
        if (b.cycles) return new float[]{(footX(b) + 24 * s) * zoom + camX(), (footY(b) - 440 * s) * zoom + camY(), 100 * s * zoom};
        boolean goat = goat(b);
        float x = footX(b) + (goat && !b.sit ? 112 * s * b.face : 0), y = footY(b) - (h - (goat && !b.sit ? 210 : goat ? 40 : small(b))) * s - b.lift;
        return new float[]{x * zoom + camX(), y * zoom + camY(), 100 * s * zoom};
    }
    /** How far the soles of somebody short lie above those of the others in their picture. */
    private float small(Body b) { if (b.sit || !b.pic.ready()) return 0; float[] f = b.pic.part("stand"); return 664 - Math.min(664, f[5] + f[3] - 5); }
    private boolean goat(Body b) { return b.who == story.who("goat"); }
    public float camX() { return zoom <= 1.001f ? 0 : Math.max(ink.W - 1.55f * ink.W * zoom, Math.min(0.55f * ink.W * zoom, ink.W / 2 - fx * zoom)); }
    public float camY() { return zoom <= 1.001f ? 0 : Math.max(ink.H - ink.H * zoom, Math.min(0, ink.H * 0.52f - fy * zoom)); }
    /** Back from the screen to design points. */
    public float inX(float x) { return (x - camX()) / zoom; }
    public float inY(float y) { return (y - camY()) / zoom; }
    public void wide() { tzoom = 1; tfx = ink.W / 2; tfy = road - 500; }
    public void close(Body a, Body b) {
        float x = b == null ? footX(a) : (footX(a) + footX(b)) / 2, d = b == null ? 0 : Math.abs(footX(a) - footX(b));
        tzoom = Math.min(1.9f, Math.min(ink.W, 1300) / (d + 390));
        tfx = x; tfy = (footY(a) + (b == null ? footY(a) : footY(b))) / 2 - 190;
    }

    // ---- Pictures ----------------------------------------------------------------------------------------------------------------------------------------

    void camera0() { camera(); }
    /** Pictures that a page asks for. */
    public final List<Pic> wanted = new ArrayList<Pic>();
    /** Like add, also for the conductor on foot. */
    Body add2(int w) { for (Body b : bodies) if (b.who == w) return b; Body b = new Body(w, picture(w)); b.pic.ask(platform); bodies.add(b); return b; }
    private void camera() { ink.zoom = zoom; ink.ox = camX(); ink.oy = camY(); }
    public void flat() { ink.zoom = 1; ink.ox = ink.oy = 0; }

    private void band(Pic p, float w, float h, float y, float speed) {
        float u = (travelled * speed + pan * Math.max(0.12f, speed)) / w, x0 = -ink.W * 0.6f, x1 = ink.W * 1.6f, e = 0.8f / Math.max(1, p.h);
        u -= Math.floor(u);
        ink.box(p, true, x0, y, x1, y + h, u + x0 / w, e, u + x1 / w, 1 - e);
    }
    private void scene(Land l, boolean withSet) {
        float r = road;
        float up = Math.min(0, r - 1845);     // on short screens the sky is cut, not squeezed
        ink.box(l.sky, true, -ink.W * 0.6f, up, ink.W * 1.6f, Math.max(r - 300, up + 1500), -0.0f, 0, 1, 1);
        band(l.far, 2160, 720, r - 1225, 0.12f);
        band(l.mid, 2520, 800, r - 1005, 0.36f);
        band(l.near, 2160, 900, r - 405, 1);
        if (withSet) {
            float x = setAt - travelled - pan;
            if (x < ink.W * 1.6f && x > -1500 - ink.W * 0.6f) {
                ink.box(l.set, true, x, r - 1169, x + 1500, r - 19, 0, 0.001f, 1, 0.999f);
                if (l.name.equals("mill")) ink.part(bus, "sails", x + 470, r - 1169 + 470, 288, 288, 1.05f, 1.05f, time * 0.35f);
            }
        }
    }

    public void draw(Gl gl) {
        if (inCave) { drawCave(); return; }
        if (wipe >= 0 && next != null && next.ready()) {
            if (canvas == null || cw != ink.pw() || ch != ink.ph()) { if (canvas != null) gl.delete(canvas); cw = ink.pw(); ch = ink.ph(); canvas = gl.target(cw, ch); }
            ink.into(canvas[0], 0, 0, 0);
            camera(); scene(next, false);
            ink.into(-1, 0.1f, 0.1f, 0.15f);
            camera(); scene(land, true);
            ink.wipe(canvas[1], grain, wipe);
        } else { ink.into(-1, 0.1f, 0.1f, 0.15f); camera(); scene(land, true); }
        // The last stop of the way home lies in the dusk.
        float dusk = !homeward ? 0 : wipe >= 0 && next != null ? (next.name.equals("village") ? Math.min(1, wipe) : land.name.equals("village") ? 1 - Math.min(1, wipe) : 0) : land.name.equals("village") ? 1 : 0;
        if (dusk > 0) { ink.ink(0x2a2658, 0.27f * dusk); ink.fill(parts, 0, 0, ink.W, ink.H); ink.clean(); }
        weather(false);
        if (showBus) drawBus();
        for (Body b : bodies) if (b.out && !b.held) person(b);
    }

    private void drawCave() {
        ink.into(-1, 0.06f, 0.05f, 0.12f);
        camera();
        float u = travelled * 0.8f / 2160;
        u -= Math.floor(u);
        ink.box(cave, false, -ink.W * 0.6f, Math.min(-10, road - 1500), ink.W * 1.6f, Math.max(ink.H + 10, road + 200), u - 0.3f * ink.W / 1080, 0, u - 0.3f * ink.W / 1080 + ink.W * 2.2f / 2160, 1);
    }

    public int light() { int a = LIGHT[landOf(land.name)]; if (inCave) return 0x8a86b0; if (wipe < 0 || next == null) return a; int b = LIGHT[landOf(next.name)], o = 0; for (int s = 0; s <= 16; s += 8) o |= Math.round((a >> s & 255) + ((b >> s & 255) - (a >> s & 255)) * wipe) << s; return o; }

    public void drawBus() {
        float x = busX(), y = busY();
        ink.over(0x1a1530, 0.42f); ink.ink(0xffffff, 0.55f);
        ink.part(parts, "shadow", x + 540, road + 4, 128, 32, 5.4f, 1.5f, 0);
        ink.clean();
        ink.ink(light(), 1);
        ink.part(bus, "back", x, y, 0, 0, 1, 1, 0);
        ink.clean();
        person(emilShown ? emil : null); person(driver);
        for (Body b : bodies) if (!b.out && !b.held) person(b);
        ink.ink(light(), 1);
        for (int i = 0; i < 2; i++) ink.part(bus, "wheel", x + (i == 0 ? 300 : 900), road - 72, 80, 80, 1, 1, travelled / 72);
        ink.part(bus, "front", x, y, 0, 0, 1, 1, 0);
        if (homeward) ink.part(parts, "sign2", x, y + 464, 0, 0, 1, 1, 0);
        ink.clean();
        if (cover != null) drawCover(x, y);
    }
    public boolean emilShown = true;
    /** The second chapter: the bus drives the other way. */
    public boolean homeward;

    private void drawCover(float x, float y) {
        boolean snow = coverName.equals("drift");
        float[] f = bus.part(coverName);
        float w = 1080, h = snow ? 760 : 1020, y0 = snow ? y + 320 : y;
        ink.ink(0xffffff, 1);
        // The cut-out is a little smaller than the grid; cells outside it are empty anyway.
        float sx = f[2] / (snow ? 0.7f : 1), sy = f[3] / (snow ? 0.7f : 1), bx = f[4] / (snow ? 0.7f : 1), by = f[5] / (snow ? 0.7f : 1);
        for (int j = 0; j < CY; j++) for (int i = 0; i < CX; i++) {
            float a = cover[j * (CX + 1) + i], b = cover[j * (CX + 1) + i + 1], c = cover[(j + 1) * (CX + 1) + i + 1], d = cover[(j + 1) * (CX + 1) + i];
            if (a + b + c + d <= 0.01f) continue;
            float cx0 = x + bx + sx * i / CX, cx1 = x + bx + sx * (i + 1) / CX, cy0 = y0 + by + sy * j / CY, cy1 = y0 + by + sy * (j + 1) / CY;
            ink.cell(bus, cx0, cy0, cx1, cy1, (f[0] + f[2] * i / CX) / bus.w, (f[1] + f[3] * j / CY) / bus.h, (f[0] + f[2] * (i + 1) / CX) / bus.w, (f[1] + f[3] * (j + 1) / CY) / bus.h, a, b, c, d);
        }
        ink.clean();
    }

    public void person(Body b) {
        if (b == null) return;
        person(b, footX(b) + (b.dance ? b.dx : 0), footY(b) + (b.dance ? b.dy : 0), b.size, inCave ? 0x8a86b0 : light());
    }
    public void person(Body b, float x, float y, float s, int light) {
        if (!b.pic.ready()) { b.pic.ask(platform); b.shown = 0; return; }
        if (b.cycles) { cyclist(b, x, y, s, light); return; }
        boolean goat = goat(b);
        float foot = b.sit ? 524 : 664;
        if (goat) foot = b.sit ? 474 : 648;
        if (!goat && !b.sit) foot -= small(b);
        // The last dance: everybody on the beat, nobody with the same step.
        float beat = time / 0.59f + (b.who % 4) * 0.25f;
        int move = b.dance ? ((int) beat * 3 + b.who * 5) % 7 : 0;
        float swing = b.dance ? (float) Math.sin(beat * Math.PI) : 0, hopping = b.dance ? Math.abs(swing) * (b.role == COUPLE ? 9 : b.role == SIDE || b.role == HORN ? 4 : b.role == STIFF || b.role == WATCH ? 0 : b.role == JUMP ? 46 : b.role == CLAP ? 6 : 8 + b.who * 7 % 5 * 5) : 0;
        float jump = b.lift + (b.hop > 0 ? (float) Math.abs(Math.sin(b.hop * Math.PI)) * (b.sit && !b.held ? 7 : 34) : 0) + hopping;
        if (b.out && !b.held) { ink.over(0x1a1530, 1); ink.ink(0xffffff, 0.34f * b.shown); ink.part(parts, "shadow", x, y + 2, 128, 32, 1.0f * s / 0.54f, 0.7f * s / 0.54f, 0); ink.clean(); }
        float seen = Math.max(0.05f, b.shown);
        ink.ink(light, seen);
        boolean seat = b.sit && !goat;
        float breath = 1 + 0.007f * (float) Math.sin(time * 1.9f + b.phase), tilt = b.sway + b.lean * (b.talking ? 0.10f + 0.02f * (float) Math.sin(b.flap * 5) : 0.055f) + swing * (0.03f + 0.02f * (b.who % 3)) + (b.held ? 0.05f * (float) Math.sin(time * 5) : 0);
        // The hands: at rest, held out, or in the air.
        int hand = 0;
        if (b.talking) { int g = ((int) (b.flap / 0.62f) * 3 + b.who + b.words * 2) % 6; hand = g == 0 ? 0 : g == 3 || g == 5 ? 2 : g == 1 && b.up ? 2 : 1; if (g == 2 && !b.up) hand = 0; } else if (b.up) hand = 1;
        float f = b.face < 0 ? -1 : 1;
        String pose = b.sit ? hand == 0 ? "sit" : hand == 1 ? "out" : "up" : hand == 0 ? "stand" : "sup";
        if (b.dance) { pose = move % 2 == 0 ? "dance" : "dance2"; f = move == 1 || move == 2 || move == 6 ? -1 : 1; }
        if (b.dance && b.role != FREE && !goat) {
            f = 1;
            if (b.role == COUPLE) { pose = "pair"; f = b.tface < 0 ? -1 : 1; tilt *= 0.8f; }
            else if (b.role == SIDE) { pose = b.up ? "sup" : "stand"; tilt = 0.05f * (float) Math.sin(time * 2.65f); }
            else if (b.role == HORN) { pose = b.pic.has("splay") ? "splay" : "sup"; tilt = -0.05f + 0.05f * (float) Math.sin(time * 5.3f); }
            else if (b.role == WATCH) { pose = "stand"; tilt = 0; }
            else if (b.role == STIFF) { pose = "stand"; tilt = 0.035f * (float) Math.signum(Math.sin(time * 5.3f)); }
            else if (b.role == JUMP) pose = swing * swing > 0.4f ? "dance" : "sup";
            else { pose = Math.sin(time * 10.6f) > 0 ? "pair" : "stand"; f = b.tface < 0 ? -1 : 1; }
        }
        if (goat) pose = b.sit ? "sit" : "stand";
        // What they do with their hands instead: dance on the seat, read, play, hold something out.
        String act = seat && !b.dance ? b.act : null;
        boolean sings = act != null && (act.equals("notes") || act.equals("play")), gives = false;
        // Left to themselves, people find something to do: one reads, one stretches an arm, one leans to look out.
        float idle = (time * 0.062f + b.who * 0.381f) % 1;
        if (seat && act == null && !b.talking && !b.held && b.up == false && hand == 0 && idle < 0.24f) {
            int kind = (int) (time * 0.062f + b.who * 0.381f + b.who) % 3;
            if (kind != 1 && b.pic.has("read") && b.who != story.who("ruth") && b.who != story.who("kaspar")) pose = "read";
            else if (kind == 1 && idle > 0.04f && idle < 0.13f) pose = "out";
            else tilt += 0.07f * (float) Math.sin(Math.min(1, idle / 0.24f) * Math.PI) * (b.who % 2 == 0 ? 1 : -1);
        }
        if (act != null && !act.equals("notes")) {
            if (b.pic.has(act)) pose = act; else if (act.equals("cheer") || act.equals("read") || act.equals("play")) pose = "up"; else { pose = "out"; gives = true; }
            if (act.equals("cheer")) tilt += 0.10f * (float) Math.sin(time * 5.3f + b.who);
        }
        if (sings) tilt += 0.03f * (float) Math.sin(time * 4.4f);
        // Whoever sits leans about the hips and keeps the feet where they are; the others lean about their feet.
        float ay = seat ? 318 : foot, px = x, py = y - jump - (foot - ay) * s, c = (float) Math.cos(tilt), q = (float) Math.sin(tilt);
        float bf = seat ? 1 : f;
        if (seat) for (int i = 0; i < 2; i++) {
            float kx = (i == 0 ? 62 : 78) * s, ky = (i == 0 ? -6 : 4) * s;
            if (i == 0) ink.ink(dim(light), seen); else ink.ink(light, seen);
            ink.part(b.pic, "shin", px + c * kx - q * ky, py + q * kx + c * ky, 60, 30, s, s, leg(b, i));
        }
        ink.part(b.pic, pose, px, py, 180, ay, s * bf, s * breath, tilt);
        String m = b.mood;
        if (b.talking && ((int) (b.flap / 0.13f) & 1) == 0) m = m.equals("talk") ? "calm" : "talk";
        else if (m.equals("talk") && !b.talking) m = "calm";
        // Now and then everybody looks somewhere else, each at a time of their own.
        boolean side = b.side; float turn = b.face;
        if (!side && !b.talking && !b.dance && b.who != 31) { float g = (float) Math.sin(time * (0.31f + b.who % 5 * 0.03f) + b.phase * 2.3f); if (g > 0.72f) { side = true; turn = 1; } else if (g < -0.80f) { side = true; turn = -1; } }
        if (b.blink < 0 && (m.equals("calm") || m.equals("sad"))) m = "blink";
        if (m.equals("sad") || m.equals("wow")) side = true;
        // Half-way round a head is seen from the front.
        else if (Math.abs(turn) < 0.6f) side = false;
        if (b.dance && b.role == HORN || act != null && act.equals("play")) { side = b.who == story.who("otto"); turn = 1; m = ((int) (time / 0.45f) & 3) == 0 ? "calm" : "blink"; }
        if (act != null && act.equals("read")) side = false;
        float hf = side ? turn < 0 ? -1 : 1 : 1;
        float nx = 0, ny = 62, hx = 120, hy = 214;
        if (goat && !b.sit) { nx = 112; ny = 290; hy = 236; hf = f; }
        float lx = nx * s * bf, ly = (ny - ay) * s * breath;
        float nod = (b.talking ? (float) Math.sin(b.flap * 11) * 0.035f : (float) Math.sin(time * 1.3f + b.phase) * 0.012f);
        ink.part(b.pic, m + (side ? "1" : "0"), px + c * lx - q * ly, py + q * lx + c * ly, hx, hy, s * hf, s, tilt * 1.4f + nod);
        if ((b.dance && b.role == HORN || act != null && act.equals("play")) && b.pic.has("over")) ink.part(b.pic, "over", px, py, 180, ay, s, s * breath, tilt);
        if (gives) {
            // The hand is where the picture with the arm held out ends.
            float[] o = b.pic.part("out"), r = b.pic.part("sit");
            boolean right = o[4] + o[2] - r[4] - r[2] > r[4] - o[4];
            float gx = (right ? o[4] + o[2] - 20 : o[4] + 20) - 180, gy = 128 - ay;
            ink.mid(parts, act, px + (c * gx - q * gy) * s, py + (q * gx + c * gy) * s, (act.startsWith("i_") ? 0.62f : 0.55f) * s / 0.54f * Math.min(1, b.acted * 6), tilt + 0.05f * (float) Math.sin(time * 3));
        }
        if (sings) for (int i = 0; i < 3; i++) {
            float u = (time * 0.55f + i / 3f) % 1, side2 = act.equals("play") ? 70 : 52;
            ink.ink(0xffffff, seen * Math.min(1, Math.min(u * 6, (1 - u) * 3)));
            ink.mid(parts, "i_music", x + (side2 + 34 * u + 12 * (float) Math.sin(u * 9 + i * 2)) * s / 0.54f, y - (270 + 120 * u) * s / 0.54f, (0.30f + 0.12f * u) * s / 0.54f, 0.2f * (float) Math.sin(u * 7 + i));
        }
        ink.clean();
    }
    /** Felix on his bicycle: hips on the saddle, feet on the pedals, the wheels as fast as the bus. Points are those of the picture "bike". */
    private void cyclist(Body b, float x, float y, float s, int light) {
        ink.over(0x1a1530, 1); ink.ink(0xffffff, 0.34f * b.shown); ink.part(parts, "shadow", x, y + 2, 128, 32, 1.7f * s / 0.54f, 0.7f * s / 0.54f, 0); ink.clean();
        float turn = time * 4.2f, push = 3 * (float) Math.sin(turn * 2), hx = 136, hy = 192 + push;
        x -= 206 * s; y -= 386 * s;
        for (int i = 0; i < 2; i++) {
            float a = turn + i * (float) Math.PI, px = 190 + 28 * (float) Math.cos(a), py = 312 + 28 * (float) Math.sin(a), fx = px - 10, fy = py - 14, dx = fx - hx, dy = fy - hy, d = (float) Math.hypot(dx, dy), l = 86;
            float up = (float) Math.sqrt(Math.max(0, l * l - d * d / 4)), kx = hx + dx / 2 + dy / d * up, ky = hy + dy / 2 - dx / d * up;
            ink.ink(i == 0 ? dim(light) : light, b.shown);
            if (i == 1) {
                ink.mid(parts, "wheel2", x + 96 * s, y + 312 * s, s, turn * 1.7f); ink.mid(parts, "wheel2", x + 316 * s, y + 312 * s, s, turn * 1.7f);
                ink.part(parts, "bike", x, y, 0, 0, s, s, 0);
            }
            ink.part(parts, "calf", x + kx * s, y + ky * s, 65, 24, s * 0.9f, s * l / 112, (float) Math.atan2(-(fx - kx), fy - ky));
            ink.part(parts, "thigh", x + hx * s, y + hy * s, 65, 24, s * 0.95f, s * l / 100, (float) Math.atan2(-(kx - hx), ky - hy));
        }
        ink.part(parts, "cyclist", x + hx * s, y + hy * s, 96, 200, s, s, 0.01f * push);
        String m = b.mood; if (b.talking && ((int) (b.flap / 0.13f) & 1) == 0) m = m.equals("talk") ? "calm" : "talk"; else if (m.equals("talk") && !b.talking) m = "calm";
        ink.part(b.pic, m + "1", x + (hx + 92) * s, y + (hy - 164) * s, 120, 214, s, s, 0.04f + (b.talking ? (float) Math.sin(b.flap * 11) * 0.035f : 0)); ink.clean();
    }
    private static int dim(int c) { return (int) ((c >> 16 & 255) * 0.80f) << 16 | (int) ((c >> 8 & 255) * 0.78f) << 8 | (int) ((c & 255) * 0.84f); }
    /** How a shin hangs from the knee: everybody has their own way of sitting. Children's feet don't reach the floor. */
    private float leg(Body b, int i) {
        float t = time + b.phase;
        if (b.act != null && b.act.equals("cheer")) return (i == 0 ? 0.22f : 0.02f) + 0.20f * (float) Math.sin(time * 10.6f + i * Math.PI);
        if (b.who == story.who("sami") || b.who == story.who("pia") || b.held) return 0.24f * (float) Math.sin(t * (b.held ? 6 : 3.1f) + i * 2.4f) - 0.05f;
        switch (b.who % 5) {
            case 1: return i == 0 ? 0.10f : -0.05f - 0.07f * Math.max(0, (float) Math.sin(t * 8)) * (Math.sin(t * 0.7f) > 0.2f ? 1 : 0);
            case 2: return i == 0 ? 0.26f : -0.02f;
            case 3: return i == 0 ? -0.12f : 0.16f;
            case 4: return i == 0 ? 0.02f : -0.16f + 0.03f * (float) Math.sin(t * 0.6f);
            default: return i == 0 ? 0.13f : 0.03f;
        }
    }

    /** Little things in the air: seeds, fireflies, snow. Their paths are fixed curves, so nothing is random. */
    private void weather(boolean front) {
        int l = landOf(land.name);
        int n = l == 7 ? 60 : l == 5 ? 22 : l == 1 || l == 10 || l == 0 ? 14 : 0;
        for (int i = 0; i < n; i++) {
            float a = i * 0.618f % 1, d = i * 0.381f % 1, t = time * (l == 7 ? 0.16f : 0.03f) * (0.7f + d), y = l == 7 ? (a + t) % 1 : 0.35f + 0.4f * a + 0.03f * (float) Math.sin(time * 0.9f + i);
            float x = (d * 3.1f + (float) Math.sin(time * 0.5f + i) * 0.03f + time * 0.01f - travelled * 0.0004f) % 1;
            if (x < 0) x += 1;
            float s = l == 7 ? 0.25f + 0.4f * a : 0.24f;
            int c = l == 5 ? 0xffe98a : l == 10 ? 0xff9ac0 : 0xffffff;
            float al = l == 5 ? 0.4f + 0.6f * Math.abs((float) Math.sin(time * 1.3f + i * 2)) : 0.8f;
            if (l == 5) { ink.ink(c, al * 0.5f); ink.mid(parts, "glow", x * ink.W * 1.2f - ink.W * 0.1f, y * road, 0.22f, 0); }
            ink.ink(c, al); ink.mid(parts, "dot", x * ink.W * 1.2f - ink.W * 0.1f, y * (l == 7 ? road + 300 : road), s, 0);
        }
        ink.clean();
    }
}
