package shine.sim;

import shine.gfx.Light;
import shine.gfx.Rig;
import java.util.ArrayList;
import java.util.List;

/** What happens in one room. The rule of it all: light makes a picture stand still, and what is hollow only moves in the dark. */
public final class World {
    public interface Ear { void on(int what, float x, float y, float k); }
    public static final int THROW = 1, BOUNCE = 2, HIT = 3, FREE = 4, BACK = 5, HURT = 6, LAMP = 7, GATE = 8, DAY = 9, CLANG = 10, STEAL = 11, HOP = 12, SHARD = 13, DOOR = 14, FALL = 15, STEP = 16, PASS = 17, RING = 18, SLAM = 19, GUARD = 20, CALL = 21, OUT = 22, TURN = 23, SECRET = 24, KNEEL = 25, BREAK = 26, HOVER = 27, PLATE = 28, MANY = 29, HEAL = 30, RISE = 31, NET = 32, TOLL = 33, DASH = 34, DARK = 35, HANDHIT = 36, DRY = 37, AWAY = 38;
    public static final float TICK = 1 / 120f;

    public static final class Lamp { public float x, y; public boolean lit; public int group; public float glow; }
    public static final class Mirror { public float x, y; public int turn; public float a, wait; }
    public static final class Door { public int x, y, group; public boolean open; public float k; }
    public static final class Plate { public float x, y; public int group; public boolean down; int[] way; int wayN = -1; }
    public static final class Bar { public float x, y, x0, x1, v = 1; public boolean lit; }
    public static final class Shard { public float x, y, vx, vy, t; }
    public static final class Block { public int x, y; public boolean broken; public float k; }

    public final Room r; public final Light light; public final List<Body> all = new ArrayList<Body>(); public final List<Body> friends = new ArrayList<Body>();
    public final List<Lamp> lamps = new ArrayList<Lamp>(); public final List<Mirror> mirrors = new ArrayList<Mirror>(); public final List<Door> doors = new ArrayList<Door>(); public final List<Plate> plates = new ArrayList<Plate>();
    public final List<Bar> bars = new ArrayList<Bar>(); public final List<Shard> shards = new ArrayList<Shard>(); public final List<Block> blocks = new ArrayList<Block>();
    public final Body hero; public Body great, last; public final Kit kit; public final Ear ear;
    public int extra, hurts; public int life, falls, taken; public float safe, time, gateK; public float gateX, gateY; public boolean open, done, fallen; public float dayT = -1, dayX, dayY, fallT;
    /** Set pieces: dark that climbs after the child, and people who rise from the floor in waves. */
    public float chase, dark = -3; public int waves = 1, wave; public int inThrow; private float waveWait; private boolean stand; /** In a memory every wall throws the light on. */ public final boolean memory;
    public int handNeed, handGot; public float slow; public float netX, netY, netT = -1;
    /** Rings of sound from the fourth great one: middle and size. */
    public float ringX, ringY, ringR = -1; private boolean ringHit;
    /** Counts for the words after a fall. */
    public int hitsWake, hitsFar, hitsNear, hitsShard, hitsHand, hitsHop, hitsStolen, hitsDark, hitsRing, hitsGreat;
    // the flame
    public static final int HELD = 0, OUT_ = 1, HOME = 2, TAKEN = 3;
    public int flame; public float fx, fy, fdx, fdy, run, away; public int power, bounces, chain; private final List<Body> touched = new ArrayList<Body>(); private final List<Body> passed = new ArrayList<Body>(); private float mirrorWait; private Body thief; public float sinceHeld = 9;
    public final float[] trail = new float[48]; public int trailN; private float trailAt;
    public float steerX, steerY;
    // the great hand
    public boolean hand; public float handX, handY, handT; public int handState;
    /** People who are awake but only dare to walk in the light, and how many of them are at the gate. */
    public int shy, home;
    public final int land; private final int[] flow; private float flowT; private int flowAt = -1;

    /** What the child has: pieces kept, given or undecided, the flame chosen. */
    public static final class Kit {
        /** 0 undecided, 1 kept, 2 given back. In order: arm, shoes, eye, bell, cloak. */
        public final int[] piece = new int[5]; public int flame; public int[] with = {-1, -1};
        public float speed() { return piece[1] == 1 ? 6.2f : piece[1] == 2 ? 4.5f : 5.0f; }
        public float glow() { return piece[2] == 1 ? 3.9f : piece[2] == 2 ? 2.7f : 3.2f; }
        public float range() { return piece[0] == 2 ? 7f : 9.5f; }
        public boolean pierce() { return piece[0] == 1; }
        public boolean call() { return piece[3] != 2; }
        public boolean ring() { return piece[3] == 1; }
        public int life() { return piece[4] == 1 ? 8 : piece[4] == 2 ? 4 : 5; }
    }

    public World(Room room, Kit kit, Ear ear) {
        r = room; memory = room.id >= Room.MEMORY; this.kit = kit; this.ear = ear; light = new Light(r.w, r.h, r); land = room.id >= Room.MEMORY ? Math.min(5, (room.id - Room.MEMORY) / 2) : room.id >= 45 ? 0 : room.id / 8; int hard = new int[]{2, 3, 3, 4, 4, 4}[Math.min(5, land)]; flow = new int[r.w * r.h]; int who = 15 + r.folk; float sx = 2, sy = 2; Body lastTwin = null; float gx = 0; int gn = 0;
        for (int y = r.h - 1; y >= 0; y--) for (int x = 0; x < r.w; x++) {
            char c = r.at(x, y); float px = x + 0.5f, py = y + 0.15f; int k = "aschwrt".indexOf(c);
            if (k >= 0) { Body b = new Body(k, who++, px, py); all.add(b); b.need = hard; if (k == Body.WAKE) b.need = hard + 1; if (k == Body.HOP || k == Body.SHIELD) b.need = Math.max(2, hard - 1); if (k == Body.TWIN) { if (lastTwin == null) lastTwin = b; else { b.twin = lastTwin; lastTwin.twin = b; lastTwin = null; } b.need = 1; } if (k == Body.ARCHER) b.need = Math.max(1, hard - 2); }
            else if (c == 'm') { Body b = new Body(Body.SHY, who++, px, py); b.free = b.seen = true; b.fill[0] = 1; b.shown = 1; shy++; all.add(b); }
            else if (c == 'p') { Body b = new Body(Body.SECRET, who++, px, py); b.need = 1; all.add(b); }
            else if (c >= 'P' && c <= 'T') { Body b = new Body(Body.SECRET, 10 + c - 'P', px, py); b.need = 1; all.add(b); }
            else if (c == 'k') { Body b = new Body(Body.COPY, 7 + (x + y) % 3, px, py); b.need = 4; b.hold = true; all.add(b); }
            else if (c == 'B') { great = new Body(Body.GREAT, 1, px, py); all.add(great); }
            else if (c == '@') { sx = px; sy = py; }
            else if (c == 'L' || c == 'l' || c >= 'x' && c <= 'z') { Lamp l = new Lamp(); l.x = px; l.y = py; l.lit = c == 'l'; l.group = c >= 'x' ? c - 'w' : 0; lamps.add(l); }
            else if (c == 'M' || c == 'W') { Mirror m = new Mirror(); m.x = px; m.y = y + 0.5f; m.turn = c == 'M' ? 1 : 3; m.a = m.turn * 0.7854f; mirrors.add(m); }
            else if (c >= 'd' && c <= 'f') { Door d = new Door(); d.x = x; d.y = y; d.group = c - 'c'; doors.add(d); }
            else if (c >= '1' && c <= '3') { Plate p = new Plate(); p.x = px; p.y = y + 0.4f; p.group = c - '0'; plates.add(p); }
            else if (c == '=') { Bar b = new Bar(); b.x = px; b.y = y + 0.5f; int a = x, e = x; while (free(a - 1, y)) a--; while (free(e + 1, y)) e++; b.x0 = a + 0.9f; b.x1 = e + 0.1f; bars.add(b); }
            else if (c == 'K') { Block b = new Block(); b.x = x; b.y = y; blocks.add(b); }
            else if (c == 'H') hand = true;
            else if (c == '^') { gx += px; gn++; gateY = y; }
        }
        gateX = gn > 0 ? gx / gn : -9; hero = new Body(Body.HERO, 0, sx, sy); hero.size = 1; hero.hold = true; hero.fill[0] = 1; for (int i = 0; i < 5; i++) hero.fill[i + 1] = kit.piece[i] == 2 ? 0 : 1;
        chase = r.opt("chase") * (.35f + .65f * kit.speed() / 5); waves = Math.max(1, (int) r.opt("waves")); handNeed = (int) r.opt("hand"); if (handNeed > 0) hand = true;
        if (waves > 1) { int n = 0, f = 0; for (Body b : all) if (b.foe()) f++; for (Body b : all) if (b.foe()) { b.wave = n++ * waves / f; b.under = b.wave > 0; } }
        for (String m : r.more()) { Body pair = null; for (int i = 0; i < m.length(); i++) { int k = "aschwrt".indexOf(m.charAt(i)); Body b = new Body(k, who++, -9, -9); b.need = k == Body.WAKE ? hard + 1 : k == Body.HOP || k == Body.SHIELD ? Math.max(2, hard - 1) : k == Body.ARCHER ? Math.max(1, hard - 2) : k == Body.TWIN ? 1 : hard; if (k == Body.TWIN) { if (pair == null) pair = b; else { b.twin = pair; pair.twin = b; pair = null; } } b.under = true; b.wave = waves; all.add(b); } waves++; }
        if (chase > 0) for (Body b : all) b.need = Math.min(b.need, land > 2 ? 3 : 2); // nobody has time for long fights on the run
        life = kit.life(); fx = sx; fy = hero.mid(); handX = sx; handY = sy + 4;
        for (int f : kit.with) if (f >= 0) { Body b = new Body(Body.FRIEND, 1 + f, sx + (friends.size() == 0 ? -.8f : .8f), sy - .1f); b.piece = f; b.free = true; b.fill[0] = 1; friends.add(b); }
        if (great != null) Great.set(this);
        lampsChanged(); see();
    }
    /** One more friend. */
    public void ally(int f, int i) { Body b = new Body(Body.FRIEND, 1 + f, hero.x + (i - 2) * .8f, hero.y - .1f); b.piece = f; b.free = true; b.fill[0] = 1; friends.add(b); }
    /** Somebody whose piece was kept comes for it. */
    public void grudge(int f) { Body b = new Body(Body.WAKE, 1 + f, 3 + f * 2.6f, r.h - 9 - f % 2); b.need = 6; b.size = 1.15f; b.fill[f + 1] = 0; b.seen = true; b.piece = f; all.add(b); }
    /** The great one has had an answer; the way is open. */
    public void finishGreat() { great.state = 10; }
    private boolean free(int x, int y) { char c = r.at(x, y); return !Room.solid(c) && c != '~'; }

    // ---- Walls ---------------------------------------------------------------------------------------------------------
    boolean blocked(int x, int y, boolean gate) {
        char c = r.at(x, y); if (Room.solid(c) || c == '~') return true; if (c == '^') return !gate || !open;
        if (c >= 'd' && c <= 'f') for (Door d : doors) if (d.x == x && d.y == y) return !d.open;
        if (c == 'K') for (Block b : blocks) if (b.x == x && b.y == y) return !b.broken;
        return false;
    }
    /** Can somebody stand here? The whole figure keeps to the open floor. */
    public boolean stands(float x, float y, boolean gate) {
        float hw = 0.26f, up = 0.95f; int x0 = (int) Math.floor(x - hw), x1 = (int) Math.floor(x + hw), y0 = (int) Math.floor(y), y1 = (int) Math.floor(y + up);
        for (int b = y0; b <= y1; b++) for (int a = x0; a <= x1; a++) if (blocked(a, b, gate)) return false;
        for (Lamp l : lamps) if (Math.abs(l.x - x) < 0.42f && Math.abs(l.y - y) < 0.26f) return false;
        for (Mirror m : mirrors) if (Math.hypot(m.x - x, m.y - y - .2f) < 0.6f) return false;
        for (Bar b : bars) if (Math.abs(b.x - x) < 0.9f + hw && y < b.y + .25f && y + up > b.y - .25f) return false;
        return true;
    }
    void go(Body b, float dx, float dy) {
        boolean g = b.kind == Body.HERO || b.free; float d = (float) Math.hypot(dx, dy); if (d < 1e-5f) return; int n = 1 + (int) (d / 0.08f); dx /= n; dy /= n;
        for (int i = 0; i < n; i++) {
            if (stands(b.x + dx, b.y + dy, g)) { b.x += dx; b.y += dy; continue; }
            if (Math.abs(dx) > 1e-5 && stands(b.x + dx, b.y, g)) { b.x += dx; if (Math.abs(dx) > Math.abs(dy) * .4f || !slip(b, 0, dy, g)) continue; }
            else if (Math.abs(dy) > 1e-5 && stands(b.x, b.y + dy, g)) { b.y += dy; if (Math.abs(dy) > Math.abs(dx) * .4f || !slip(b, dx, 0, g)) continue; }
            else { if (Math.abs(dx) > Math.abs(dy)) slip(b, dx, 0, g); else slip(b, 0, dy, g); }
        }
    }
    /** Slides round a corner that is only just in the way. */
    private boolean slip(Body b, float dx, float dy, boolean g) {
        float s = (Math.abs(dx) + Math.abs(dy)) * 0.8f; if (s < 1e-5f) return false;
        for (float o = 0.1f; o <= 0.45f; o += 0.07f) for (int k = -1; k <= 1; k += 2) {
            float ox = dx == 0 ? o * k : 0, oy = dy == 0 ? o * k : 0;
            if (stands(b.x + ox + Math.signum(dx) * .1f, b.y + oy + Math.signum(dy) * .1f, g)) { float mx = Math.signum(ox) * s, my = Math.signum(oy) * s; if (stands(b.x + mx, b.y + my, g)) { b.x += mx; b.y += my; return true; } }
        }
        return false;
    }

    // ---- Light ---------------------------------------------------------------------------------------------------------
    public boolean held() { return flame == HELD; }
    /** A flame that is only held burns low; each throw fans it, and gold makes it flare. */
    public float glow() { return kit.glow() * (1 - (thrown ? .75f : 0) * Math.max(0, Math.min(1, (sinceHeld - 3f) / 11f)) + flare); }
    public float flare; private boolean thrown; void lampsChanged() { light.clearStanding(); for (Lamp l : lamps) if (l.lit) light.standing(l.x, l.y + 1.0f, 4.2f, 1.0f); }
    /** Does light rest on this body? */
    boolean isLit(Body b) {
        float bx = b.x, by = b.mid(); if (light.standAt(bx, by) > 0.12f) return true;
        if (flame == HELD && Math.hypot(bx - hero.x, by - hero.mid()) < glow() && light.sees(hero.x, hero.mid(), bx, by)) return true;
        if (flame != HELD && flame != TAKEN && Math.hypot(bx - fx, by - fy) < 1.15f) return true;
        for (Body f : friends) if (Math.hypot(bx - f.x, by - f.mid()) < (f.piece == 2 ? 1.9f : 1.05f)) return true;
        return false;
    }
    private void see() { for (Body b : all) b.lit = isLit(b); }

    // ---- What the fingers ask for --------------------------------------------------------------------------------------
    public boolean canThrow() { return flame == HELD && !fallen && hero.stun <= 0; }
    /** Throws the flame towards a spot; a spot near somebody hollow means that person. */
    public boolean toss(float tx, float ty) {
        if (!canThrow()) return false; float[] d = aim(tx, ty); fdx = d[0]; fdy = d[1]; fx = hero.x; fy = hero.mid(); run = kit.range(); thrown = true; flame = OUT_; away = 0; power = 1; bounces = 0; chain = 0; inThrow = 0; touched.clear(); passed.clear(); trailN = 0; trailAt = 0; mirrorWait = 0;
        hero.play(Rig.THROW, 0.34f); if (Math.abs(fdx) > .15f) hero.flip = fdx < 0; ear.on(THROW, fx, fy, 1); for (Body b : all) if (b.kind == Body.HOP && b.foe() && b.stun <= 0 && b.cool <= 0) b.state = 1; return true;
    }
    public float[] aim(float tx, float ty) {
        Body best = null; float bd = 0.85f; for (Body b : all) { if (b.free || b.under) continue; float d = (float) Math.hypot(tx - b.x, (ty - b.mid()) * .7f); if (d < bd) { bd = d; best = b; } } if (best != null) { tx = best.x; ty = best.mid(); }
        else for (Lamp l : lamps) if (!l.lit && Math.hypot(tx - l.x, ty - l.y - 1) < .8f) { tx = l.x; ty = l.y + 1; }
        float dx = tx - hero.x, dy = ty - hero.mid(), n = (float) Math.hypot(dx, dy); if (n < .05f) return new float[]{hero.flip ? -1 : 1, 0}; return new float[]{dx / n, dy / n};
    }
    /** The way the flame would go: spots along it, for the dotted line. */
    public int path(float tx, float ty, float[] out) {
        float[] d = aim(tx, ty); float x = hero.x, y = hero.mid(), dx = d[0], dy = d[1], left = kit.range(); int n = 0, bn = 0; float since = 0, mw = 0; float[] q = new float[4];
        while (left > 0 && n < out.length / 2) {
            float s = .05f; int k = fly(x, y, dx, dy, s, q, mw <= 0 && bn < 6, bn); mw -= s; if (k == 0) break; if (k == 2) { bn++; left = after(bn); mw = .15f; } x = q[0]; y = q[1]; dx = q[2]; dy = q[3]; left -= s; since += s; if (since >= .42f) { since = 0; out[n * 2] = x; out[n * 2 + 1] = y; n++; }
            for (Body b : all) if (!b.free && !b.under && hits(b, x, y) && !kit.pierce()) return n;
        }
        return n;
    }
    /** Gold sends the flame on with new force, a little less each time. */
    static float after(int bounce) { return Math.max(0, 18 - 2 * bounce); }
    /** Moves a point by s. 0: stopped by a dark wall, 1: free, 2: thrown back by gold. */
    int step(float x, float y, float dx, float dy, float s, float[] q, boolean may) {
        float nx = x + dx * s, ny = y + dy * s; q[0] = nx; q[1] = ny; q[2] = dx; q[3] = dy;
        for (Mirror m : mirrors) { float a = m.turn * 0.7854f, c = (float) Math.cos(a), sn = (float) Math.sin(a), ox = x - m.x, oy = y - m.y, u0 = -ox * sn + oy * c, px = nx - m.x, py = ny - m.y, u1 = -px * sn + py * c, v = px * c + py * sn; if (Math.abs(v) < .66f && u0 * u1 <= 0 && u0 != 0) { float dn = -dx * sn + dy * c; q[0] = x; q[1] = y; q[2] = dx + 2 * dn * sn; q[3] = dy - 2 * dn * c; return 2; } }
        for (Bar b : bars) if (Math.abs(nx - b.x) < .92f && Math.abs(ny - b.y) < .22f) { q[0] = x; q[1] = y; if (Math.abs(y - b.y) >= .22f) q[3] = -dy; else q[2] = -dx; return 2; }
        if (!stops(nx, ny)) return 1; if (!may) { if (r.inWall(x, y)) return 1; }
        int cx = (int) Math.floor(nx), cy = (int) Math.floor(ny); char c = r.at(cx, cy); q[0] = x; q[1] = y; if (c != 'G' && c != '/' && c != '\\') return 0;
        if (c == '/' || c == '\\') { int ox = (int) Math.floor(x), oy = (int) Math.floor(y); boolean flat = ox != cx && fullSide(cx, cy, ox - cx, 0) || oy != cy && fullSide(cx, cy, 0, oy - cy); if (!flat) { if (c == '/') { q[2] = dy; q[3] = dx; } else { q[2] = -dy; q[3] = -dx; } return 2; } }
        boolean sx = stops(nx, y), sy = stops(x, ny); if (sx && !sy) q[2] = -dx; else if (sy && !sx) q[3] = -dy; else { q[2] = -dx; q[3] = -dy; } return 2;
    }
    private boolean fullSide(int cx, int cy, int sx, int sy) { boolean up = r.upper(cx, cy); if (sy != 0) return sy > 0 == up; boolean leftFull = r.at(cx, cy) == '/' ? up : !up; return sx < 0 == leftFull; }
    private boolean stops(float x, float y) { if (r.inWall(x, y)) return true; int cx = (int) Math.floor(x), cy = (int) Math.floor(y); char c = r.at(cx, cy); if (c == '^') return !open; return c != '~' && blocked(cx, cy, true); }
    private static boolean hits(Body b, float x, float y) { float s = b.size, dy = y - b.y; dy = dy < .3f * s ? .3f * s - dy : dy > 1.55f * s ? dy - 1.55f * s : 0; return Math.hypot(x - b.x, dy) < .46f * s; }
    /** Calls the flame home. */
    public boolean call() {
        if (flame != OUT_ && flame != TAKEN || !kit.call()) return false; if (flame == TAKEN) { if (thief.t < .8f) return false; thief.stun = 1.2f; thief.state = 0; thief = null; }
        flame = HOME; ear.on(CALL, hero.x, hero.y, 1); if (kit.ring()) ring(hero.x, hero.mid(), 5); return true;
    }
    void ring(float x, float y, float rad) { ear.on(RING, x, y, rad); for (Body b : all) if (b.foe() && !b.under && Math.hypot(b.x - x, b.mid() - y) < rad) b.still = Math.max(b.still, 1.6f); }

    // ---- Time ---------------------------------------------------------------------------------------------------------
    private float left;
    public void run(float dt) { left += Math.min(dt, .1f); while (left >= TICK) { left -= TICK; tick(TICK); } }
    private void tick(float dt) {
        time += dt; safe -= dt; sinceHeld = flame == HELD ? sinceHeld + dt : 0; flare = Math.max(0, flare - dt * .06f); if (fallen) { fallT += dt; for (Body b : all) anim(b, dt, 0); anim(hero, dt, 0); return; }
        // the child
        hero.stun -= dt; float m = (float) Math.hypot(steerX, steerY), ox = hero.x, oy = hero.y; if (m > 1) { steerX /= m; steerY /= m; m = 1; }
        if (m > .08f && hero.stun <= 0) { float s = kit.speed() * (slow > 0 ? .42f : 1); go(hero, steerX * s * dt, steerY * s * dt); if (Math.abs(steerX) > .25f && (hero.act != Rig.THROW || hero.actT > .25f)) hero.flip = steerX < 0; hero.faceX = steerX / m; hero.faceY = steerY / m; } else m = 0;
        float moved = (float) Math.hypot(hero.x - ox, hero.y - oy); hero.walk += ((m > 0 ? Math.min(1, moved / dt / 3f) : 0) - hero.walk) * dt * 14; float was = hero.phase; hero.phase += moved * 3.3f; if ((int) (was / 3.1416f) != (int) (hero.phase / 3.1416f)) ear.on(STEP, hero.x, hero.y, 1);
        flameTick(dt); flowT -= dt; if (flowT <= 0) { flowT = .22f; map(); }
        see(); waveTick(dt); for (Body b : all) if (!b.gone && !b.under) foe(b, dt); for (Body f : friends) friend(f, dt);
        apart(dt); things(dt); if (hand) handTick(dt); anim(hero, dt, hero.walk); for (Body b : all) if (!b.gone) anim(b, dt, b.walk); for (Body b : friends) anim(b, dt, b.walk);
        if (!done && ready()) { done = open = true; dayT = 0; dayX = hero.x; dayY = hero.mid(); ear.on(DAY, hero.x, hero.y, 1); }
        if (dayT >= 0) dayT += dt; if (open) gateK = Math.min(1, gateK + dt * 1.6f);
    }
    /** Everybody freed and every lamp lit. */
    public boolean ready() { if (home < shy) return false; if (great != null && great.state != 10) return false; if (chase > 0) return hero.y > gateY - 2.6f && freed() >= quota(); if (handNeed > 0 && handGot < handNeed) return false; for (Body b : all) if (b.foe()) return false; for (Lamp l : lamps) if (!l.lit && l.group == 0) return false; return gateDoors(); }
    private boolean gateDoors() { if (all.isEmpty() || !anyFoe()) for (Lamp l : lamps) if (l.group > 0 && !l.lit) { boolean door = false; for (Door d : doors) door |= d.group == l.group; if (!door) return false; } return true; }
    private boolean anyFoe() { for (Body b : all) if (b.kind != Body.SECRET) return true; return false; }
    public int needed() { if (chase > 0) return shy > 0 ? shy : quota(); int n = 0; for (Body b : all) if (b.kind != Body.SECRET && b.kind < Body.FRIEND) n++; for (Lamp l : lamps) if (l.group == 0) n++; return n; }
    public int have() { if (chase > 0) return shy > 0 ? home : Math.min(quota(), freed()); int n = 0; for (Body b : all) if (b.kind != Body.SECRET && b.free) n++; for (Lamp l : lamps) if (l.group == 0 && l.lit) n++; return n; }
    private int freed() { int n = 0; for (Body b : all) if (b.free && b.kind != Body.SECRET && b.kind != Body.SHY) n++; return n; }
    /** How many have to be freed on the run before the gate opens. */
    public int quota() { return shy > 0 ? 0 : land > 2 ? 5 : land > 1 ? 4 : 3; }
    public boolean outside() { return open && hero.y > gateY - .3f && Math.abs(hero.x - gateX) < 1.6f; }

    private void waveTick(float dt) {
        if (slow > 0) slow -= dt; if (netT >= 0) { netT += dt; if (netT > .55f && netT < 4.2f && Math.hypot(hero.x - netX, hero.y + .2f - netY) < 1.45f) slow = .12f; if (netT > 4.5f) netT = -1; }
        if (ringR >= 0) { float was = ringR; ringR += dt * 6.5f; float d = (float) Math.hypot(hero.x - ringX, hero.mid() - ringY); if (!ringHit && d > was && d <= ringR && light.sees(ringX, ringY, hero.x, hero.mid())) { ringHit = true; grab(null, 4); } if (flame == OUT_ && Math.abs(Math.hypot(fx - ringX, fy - ringY) - ringR) < .4f && light.sees(ringX, ringY, fx, fy)) { flame = HOME; touched.clear(); ear.on(CLANG, fx, fy, .6f); } if (ringR > 13) ringR = -1; }
        if (chase > 0 && !stand && hero.y > gateY - 7.5f) { stand = true; for (Body b : all) if (b.under) rise(b); } if (stand && !done && freed() < quota()) { int up = 0; for (Body b : all) if (b.foe() && !b.gone && !b.under && b.y > hero.y - 4) up++; if (up == 0) for (Body b : all) if ((b.gone || b.y < hero.y - 4) && !b.under && !b.free && b.kind != Body.SECRET) { b.gone = false; b.y = -9; rise(b); break; } } // whom the dark took on the way steps out of it here, so the gate can always open
        if (waves > 1 && chase == 0 && wave < waves - 1 && great == null && !(handNeed > 0 && time < 6)) { int up = 0; for (Body b : all) if (b.foe() && !b.under) up++; waveWait += up == 0 ? dt * 20 : up <= 1 + land / 2 && time > 4 ? dt * 3 : wave > 0 || time > 9 ? dt * (.5f + .1f * land) : 0; if (waveWait > 10) { waveWait = 0; wave++; for (Body b : all) if (b.under && b.wave == wave) rise(b); } }
        if (chase > 0 && !done) { if (dark > -3 || hero.y > hero.homeY + 1.5f) { dark = Math.max(dark, -2.9f); float gap = hero.y - dark; dark += dt * (gap > 9 ? chase * 1.7f : stand ? chase * .3f : chase); if (hero.y < dark - .1f) { int l = life; safe = Math.min(safe, 0); grab(null, 3); if (life < l || life == kit.life()) dark -= 3.2f; } for (Body b : all) if (b.foe() && b.y < dark - 1) b.gone = true; } }
    }
    /** The best spot to rise at: some steps from the child, away from the others. */
    private void place(Body b) {
        map(); float best = -1e9f; for (int i = 0; i < flow.length; i++) { int f = flow[i]; if (f < 4 || f > 12) continue; float x = i % r.w + .5f, y = i / r.w + .1f; if (y > gateY - 1 && gateX > 0 || !stands(x, y, false)) continue; float d = (float) Math.hypot(x - hero.x, y - hero.y); if (d < 3.6f) continue; float v = -Math.abs(d - 6) * .5f + ((i * 7 + b.who * 13) % 11) * .12f; for (Body o : all) if (o != b && o.foe() && !o.under) v -= Math.max(0, 3 - (float) Math.hypot(o.x - x, o.y - y)); if (v > best) { best = v; b.x = x; b.y = y; } }
        if (best < -1e8f) { b.x = hero.x; b.y = hero.y + .01f; } b.homeX = b.x; b.homeY = b.y;
    }
    void rise(Body b) { if (b.x < -5) place(b); if (chase > 0 && b.y < hero.y) { b.x = gateX + (b.who % 3 - 1) * 1.3f; b.y = gateY - 2.4f - b.who % 2; } b.under = false; b.seen = true; b.stun = .75f; b.shown = -.15f; ear.on(RISE, b.x, b.y, 1); }
    void ringOut(float x, float y) { ringX = x; ringY = y; ringR = .5f; ringHit = false; ear.on(TOLL, x, y, 1); }
    void castNet(float x, float y) { netX = x; netY = y; netT = 0; ear.on(NET, x, y, 1); }

    private void anim(Body b, float dt, float walk) {
        b.actT += dt; if (b.act != 0 && b.actLen > 0 && b.actT > b.actLen) b.act = 0; float k = b.actLen <= 0 ? Math.min(1, b.actT * 3) : b.actT / b.actLen;
        float goal = b.kind == Body.HERO || b.kind == Body.FRIEND ? 1 : b.free ? 1.12f : .13f + .97f * b.got / b.need; b.shown += (goal - b.shown) * dt * (b.free ? 3 : 5); if (b.kind != Body.HERO) b.fill[0] = b.kind == Body.FRIEND ? 1.2f : b.shown; else b.fill[0] = 1.2f;
        boolean frozen = b.kind < Body.FRIEND && !b.free && b.kind != Body.SECRET && (b.lit || b.still > 0) && b.kind != Body.WAKE && b.kind != Body.COPY && b.stun <= 0 && b.state != 9;
        b.rig.move(dt, b.x, b.y, walk, b.phase, b.act, Math.min(1, k), b.hold, frozen);
    }

    // ---- The flame ----------------------------------------------------------------------------------------------------
    private final float[] q = new float[4];
    private void flameTick(float dt) {
        if (flame == HELD) { fx = hero.x + (hero.flip ? -.5f : .5f); fy = hero.y + 1.9f; return; } away += dt; mirrorWait -= dt;
        trailAt -= dt; if (trailAt <= 0) { trailAt = .018f; System.arraycopy(trail, 0, trail, 2, trail.length - 2); trail[0] = fx; trail[1] = fy; trailN = Math.min(trail.length / 2, trailN + 1); }
        if (flame == TAKEN) { fx = thief.x; fy = thief.y + 1.7f; return; }
        float sp = flame == OUT_ ? (kit.flame == 3 ? 12 : 16f) : (friendHas(1) ? 30 : kit.pierce() ? 25 : 19), left = sp * dt;
        while (left > 0) {
            float s = Math.min(.05f, left); left -= s;
            if (flame == OUT_) {
                if (kit.flame == 5) seek(s); int k = fly(fx, fy, fdx, fdy, s, q, true, bounces);
                if (k == 0) { ear.on(CLANG, fx, fy, .4f); flame = HOME; touched.clear(); break; }
                fx = q[0]; fy = q[1]; fdx = q[2]; fdy = q[3]; run -= s;
                if (k == 2) { bounces++; power = Math.min(4, power + 1); run = after(bounces); ear.on(BOUNCE, fx, fy, bounces); for (Mirror m : mirrors) if (Math.hypot(m.x - fx, m.y - fy) < .8f) m.wait = .25f; touched.clear(); if (bounces > 7) run = 0; }
                if (run <= 0) { flame = HOME; touched.clear(); break; }
            } else {
                float dx = hero.x - fx, dy = hero.mid() - fy, d = (float) Math.hypot(dx, dy); if (d < .35f) { flame = HELD; flare = .11f * Math.min(4, bounces); sinceHeld = 0; if (hero.act != Rig.THROW) hero.play(Rig.CATCH, .22f); ear.on(BACK, hero.x, hero.y, 1); lampsBack(); return; } fx += dx / d * s; fy += dy / d * s; fdx = dx / d; fdy = dy / d;
            }
            if (meet()) break;
        }
    }
    /** Like step, but dark walls throw the light back, too, for the green flame once and in a memory four times. */
    int fly(float x, float y, float dx, float dy, float s, float[] q, boolean may, int turns) {
        int k = step(x, y, dx, dy, s, q, may); if (k != 0 || !(kit.flame == 2 && turns == 0 || memory && turns < 4)) return k;
        boolean sx = stops(x + dx * .06f, y), sy = stops(x, y + dy * .06f); q[0] = x; q[1] = y; q[2] = sx || !sy ? -dx : dx; q[3] = sy || !sx ? -dy : dy; return 2;
    }
    private void seek(float s) { Body best = null; float bd = 4; for (Body b : all) { if (!b.foe() || b.under || touched.contains(b)) continue; float d = (float) Math.hypot(b.x - fx, b.mid() - fy); if (d < bd && ((b.x - fx) * fdx + (b.mid() - fy) * fdy) > 0) { bd = d; best = b; } } if (best == null) return; float ux = (best.x - fx) / bd, uy = (best.mid() - fy) / bd, k = s * .55f; fdx += ux * k; fdy += uy * k; float n = (float) Math.hypot(fdx, fdy); fdx /= n; fdy /= n; }
    private boolean friendHas(int p) { for (Body f : friends) if (f.piece == p) return true; return false; }
    /** What the flame touches where it is now. True when it has turned round. */
    private boolean meet() {
        if (handNeed > 0 && handState == 2 && !handTouched && Math.hypot(handX - fx, handY + .9f - fy) < 1.15f) { handTouched = true; handGot = Math.min(handNeed, handGot + power); ear.on(HANDHIT, fx, fy, power); if (handGot >= handNeed) { handState = 3; handT = 0; } else handT = Math.max(handT, .8f); if (flame == OUT_ && !kit.pierce()) { flame = HOME; touched.clear(); return true; } }
        for (Lamp l : lamps) if (!l.lit && Math.hypot(l.x - fx, l.y + .95f - fy) < .78f) { l.lit = true; ear.on(LAMP, l.x, l.y + 1, l.group); lampsChanged(); }
        if (flame == OUT_) for (Body f : friends) if (!passed.contains(f) && f.gift <= 0 && Math.hypot(f.x - fx, f.mid() - fy) < .75f) { passed.add(f); Body b = nearest(f, 8); if (b != null) { pass(f, b); return false; } }
        for (Body b : all) {
            if (b.free || b.gone || b.under || touched.contains(b) || !hits(b, fx, fy)) continue; touched.add(b);
            if (b.kind == Body.GREAT) { if (Great.hit(this, b)) { flame = HOME; return true; } continue; }
            if (b.kind == Body.CARRY && flame == OUT_ && !kit.pierce() && b.stun <= 0 && b.cool <= 0 && !b.lit0()) { thief = b; flame = TAKEN; b.state = 1; b.t = 0; ear.on(STEAL, b.x, b.y, 1); return true; }
            if (b.kind == Body.SHIELD && b.stun <= 0) { float fr = -(fdx * b.faceX + fdy * b.faceY); if (fr > .2f) { ear.on(CLANG, fx, fy, 1); if (flame == OUT_) { float n = 2 * (fdx * b.faceX + fdy * b.faceY); fdx -= n * b.faceX; fdy -= n * b.faceY; run = Math.min(run, 5); b.rest = .2f; touched.clear(); touched.add(b); } continue; } }
            strike(b, kit.flame == 3 ? power + 1 : power); if (kit.flame == 1) b.still = 2.4f;
            if (kit.flame == 4 && chain < 1) { Body n = nearestTo(b, 3.6f); if (n != null) { chain++; float dx = n.x - fx, dy = n.mid() - fy, d = (float) Math.hypot(dx, dy); fdx = dx / d; fdy = dy / d; flame = OUT_; run = d + .5f; ear.on(PASS, fx, fy, 1); return false; } }
            if (flame == OUT_ && kit.pierce()) run = Math.min(run, 2.4f); // through, round and back through again
            else if (flame == OUT_ && !pierced) { flame = HOME; touched.clear(); touched.add(b); return true; }
        }
        return false;
    }
    boolean pierced, handTouched;
    private void pass(Body f, Body b) { fx = f.x; fy = f.mid(); float dx = b.x - fx, dy = b.mid() - fy, d = Math.max(.01f, (float) Math.hypot(dx, dy)); fdx = dx / d; fdy = dy / d; run = Math.max(run, d + 1.5f); pierced = f.piece == 0; touched.clear(); f.gift = 1.5f; f.play(Rig.THROW, .34f); if (Math.abs(dx) > .1f) f.flip = dx < 0; ear.on(PASS, fx, fy, power); }
    private Body nearest(Body f, float far) { Body best = null; for (Body b : all) { if (!b.foe() || b.under) continue; float d = (float) Math.hypot(b.x - f.x, b.y - f.y); if (d < far && light.sees(f.x, f.mid(), b.x, b.mid())) { far = d; best = b; } } return best; }
    private Body nearestTo(Body f, float far) { Body best = null; for (Body b : all) { if (b == f || !b.foe() || b.under || touched.contains(b)) continue; float d = (float) Math.hypot(b.x - f.x, b.y - f.y); if (d < far) { far = d; best = b; } } return best; }
    void strike(Body b, int k) {
        b.got += k; b.dry = 0; b.stun = .55f; b.cool = .8f; b.play(Rig.HURT, .4f); if (b.kind == Body.TWIN && !b.free) { b.twinT = 1.6f; if (b.twin != null && !b.twin.free && b.twin.twinT <= 0) { b.got = b.need; ear.on(HIT, b.x, b.mid(), k); b.state = 3; return; } if (b.twin != null && !b.twin.free) { setFree(b.twin); } }
        if (b.got >= b.need) setFree(b); else ear.on(HIT, b.x, b.mid(), k);
    }
    void setFree(Body b) { b.got = b.need; b.free = true; b.state = 0; b.t = b.who * 7 % 5 * -.13f; int joy = (b.who * 5 + b.who / 3) % 5; b.play(joy < 2 ? Rig.CHEER : joy == 2 ? Rig.WAVE : joy == 3 ? Rig.LOOK : Rig.GIVE, 1.1f + joy * .15f); last = b; ear.on(b.kind == Body.SECRET ? SECRET : FREE, b.x, b.mid(), 1); if (b.kind != Body.SECRET && b.kind != Body.GREAT) taken++;
        if (chase > 0 && dark > -3) dark = Math.max(-2.9f, dark - 1.7f); if (b.kind != Body.SECRET && (great == null || !great.free)) { inThrow++; if (inThrow > 1) ear.on(MANY, b.x, b.mid(), inThrow); if (inThrow == 3 && life < kit.life()) { life++; ear.on(HEAL, hero.x, hero.mid(), life); } } }
    /** Linked lamps only stay if all of them were lit by one throw. */
    private void lampsBack() {
        pierced = false; boolean ch = false; for (int g = 1; g <= 3; g++) { boolean any = false, allLit = true; for (Lamp l : lamps) if (l.group == g) { any |= l.lit; allLit &= l.lit; } if (any && !allLit) { for (Lamp l : lamps) if (l.group == g && l.lit) { l.lit = false; ch = true; ear.on(OUT, l.x, l.y + 1, 1); } } }
        if (ch) lampsChanged(); doorsCheck();
    }
    private void doorsCheck() {
        for (Door d : doors) { if (d.open) continue; boolean ok = true, any = false; for (Lamp l : lamps) if (l.group == d.group) { any = true; ok &= l.lit; } for (Plate p : plates) if (p.group == d.group) { any = true; ok &= p.down; } if (any && ok) { d.open = true; ear.on(DOOR, d.x + .5f, d.y, 1); changedWalls(); } }
    }
    public void changedWalls() { light.walls(new Light.Walls() { @Override public boolean wall(int x, int y) { if (r.wall(x, y)) return true; char c = r.at(x, y); return (c >= 'd' && c <= 'f' || c == 'K') && blocked(x, y, true); } }); lampsChanged(); }

    // ---- The hollow people --------------------------------------------------------------------------------------------
    private static final int FAR = 9999;
    /** Steps to the child from everywhere. */
    private void map() {
        int hx = (int) Math.floor(hero.x), hy = (int) Math.floor(hero.y); java.util.Arrays.fill(flow, FAR); int[] qu = new int[flow.length]; int a = 0, b = 0; if (hx < 0 || hy < 0 || hx >= r.w || hy >= r.h) return; flow[hy * r.w + hx] = 0; qu[b++] = hy * r.w + hx;
        while (a < b) { int c = qu[a++], x = c % r.w, y = c / r.w; for (int i = 0; i < 4; i++) { int nx = x + (i == 0 ? 1 : i == 1 ? -1 : 0), ny = y + (i == 2 ? 1 : i == 3 ? -1 : 0); if (nx < 0 || ny < 0 || nx >= r.w || ny >= r.h || flow[ny * r.w + nx] != FAR || !fits(nx, ny)) continue; flow[ny * r.w + nx] = flow[c] + 1; qu[b++] = ny * r.w + nx; } }
    }
    private boolean fits(int x, int y) { return !blocked(x, y, false) && !blocked(x, y + 1, false); }
    /** The direction towards the child, round the walls. */
    void toward(Body b, float[] d) {
        float dx = hero.x - b.x, dy = hero.y - b.y, n = (float) Math.hypot(dx, dy); if (n < 1.6f || light.sees(b.x, b.y + .3f, hero.x, hero.y + .3f) && light.sees(b.x, b.y + .9f, hero.x, hero.y + .9f) && dry(b.x, b.y, hero.x, hero.y)) { d[0] = dx / Math.max(n, .01f); d[1] = dy / Math.max(n, .01f); return; }
        int cx = (int) Math.floor(b.x), cy = (int) Math.floor(b.y), best = at(cx, cy), bx = cx, by = cy; for (int i = 0; i < 4; i++) { int nx = cx + (i == 0 ? 1 : i == 1 ? -1 : 0), ny = cy + (i == 2 ? 1 : i == 3 ? -1 : 0), v = at(nx, ny); if (v < best) { best = v; bx = nx; by = ny; } }
        if (best >= FAR) { d[0] = d[1] = 0; return; } dx = bx + .5f - b.x; dy = by + .15f - b.y; if (bx != cx && Math.abs(cy + .15f - b.y) > .25f) { dx = 0; dy = cy + .15f - b.y; } else if (by != cy && Math.abs(cx + .5f - b.x) > .25f) { dy = 0; dx = cx + .5f - b.x; } n = Math.max(.01f, (float) Math.hypot(dx, dy)); d[0] = dx / n; d[1] = dy / n;
    }
    private boolean dry(float ax, float ay, float bx, float by) { int n = (int) (Math.hypot(bx - ax, by - ay) * 3) + 1; for (int i = 1; i < n; i++) { float x = ax + (bx - ax) * i / n, y = ay + (by - ay) * i / n; if (blocked((int) Math.floor(x), (int) Math.floor(y), false) || blocked((int) Math.floor(x), (int) Math.floor(y + .9f), false)) return false; } return true; }
    /** Whether somebody freed has a reason to stand here: at the gate, on a plate, or no gate at all. */
    public boolean atGate(Body b) { return gateX < 0 || b.goal != null || Math.hypot(b.x - gateX, b.y - gateY + 2) < 3; }
    /** Whether a whole body gets there in a straight line. */
    private boolean roomy(float ax, float ay, float bx, float by) { int n = (int) (Math.hypot(bx - ax, by - ay) * 5) + 1; for (int i = 1; i < n; i++) if (!stands(ax + (bx - ax) * i / n, ay + (by - ay) * i / n, true)) return false; return true; }
    private int at(int x, int y) { return x < 0 || y < 0 || x >= r.w || y >= r.h ? FAR : flow[y * r.w + x]; }
    final float[] dir = new float[2];
    void walk(Body b, float dx, float dy, float speed, float dt) {
        float ox = b.x, oy = b.y; go(b, dx * speed * dt, dy * speed * dt); float m = (float) Math.hypot(b.x - ox, b.y - oy); b.phase += m * 3.2f; b.walk += (Math.min(1, m / dt / 2f) - b.walk) * dt * 10; if (Math.abs(dx) > .2f) b.flip = dx < 0;
        if (b.kind == Body.SHIELD || b.kind == Body.GREAT) { b.faceX += (dx - b.faceX) * dt * 5; b.faceY += (dy - b.faceY) * dt * 5; float n = Math.max(.01f, (float) Math.hypot(b.faceX, b.faceY)); b.faceX /= n; b.faceY /= n; }
    }
    /** Walks to the gate as long as light falls on them; in the dark, or when a hollow hand touches them, they crouch. */
    private void shy(Body b, float dt) {
        if (chase > 0 && b.y < dark + .1f && !done) { int l = life; safe = Math.min(safe, 0); grab(null, 3); dark -= 4; }
        for (Body o : all) if (o.foe() && !o.under && !o.gone && !o.lit && o.stun <= 0 && Math.hypot(o.x - b.x, o.y - b.y) < .75f && b.cool <= 0) { b.cool = 4; b.still = 1.6f; b.play(Rig.HURT, .4f); ear.on(HIT, b.x, b.mid(), 1); }
        if (b.y > gateY - 2.4f && Math.abs(b.x - gateX) < 2) { b.state = 5; b.t = 0; home++; last = b; b.play(Rig.CHEER, 1.4f); ear.on(FREE, b.x, b.mid(), 1); return; }
        if (!b.lit || b.still > 0) { if (b.act == 0) b.play(Rig.KNEEL, 0); return; } if (b.act == Rig.KNEEL) b.act = 0;
        for (Body o : all) if (o != b && o.kind == Body.SHY && o.state < 5 && o.y < b.y - 1.8f) { if (b.act == 0) b.play(Rig.WAVE, 1.2f); return; } // nobody is left behind
        float d = (float) Math.hypot(hero.x - b.x, hero.y - b.y); path(b, gateX, gateY - 1.5f, dir); walk(b, dir[0], dir[1], (d < 4 ? 3.0f : 2.3f) - b.who % 2 * .3f, dt);
    }
    private void foe(Body b, float dt) {
        b.stun -= dt; b.still -= dt; b.cool -= dt; b.rest -= dt; b.t += dt; b.walk *= 1 - Math.min(1, dt * 8) * (b.lit && b.kind != Body.WAKE ? 0 : 1);
        if (b.kind == Body.SHY && b.state < 5) { shy(b, dt); return; } if (b.free) { leave(b, dt); return; } if (b.kind == Body.SECRET) { b.act = Rig.SIT; b.actLen = 0; return; } if (b.kind == Body.GREAT) { Great.tick(this, b, dt); return; }
        if (b.kind == Body.TWIN) { b.twinT -= dt; if (b.state == 3 && b.twinT <= 0) { b.state = 0; b.got = 0; ear.on(OUT, b.x, b.mid(), 1); } if (b.state == 3) return; }
        if (b.kind == Body.CARRY && b.state == 1) { carry(b, dt); return; } if (b.kind == Body.HOP && b.state == 2) { hop(b, dt); return; } if (b.kind == Body.COPY) { copy(b, dt); return; }
        b.dry += dt; if (b.dry > 3.2f && b.got > 0) { b.got--; b.dry = 1.6f; ear.on(DRY, b.x, b.mid(), 1); }
        if (b.stun > 0 || b.still > 0) return; float d = (float) Math.hypot(hero.x - b.x, hero.y - b.y);
        if (b.kind == Body.HOP && b.state == 1) { if (d < 6 && !b.lit0() && light.sees(b.x, b.mid(), hero.x, hero.mid())) { b.state = 2; b.t = 0; toward(b, dir); b.vx = dir[0]; b.vy = dir[1]; ear.on(HOP, b.x, b.y, 1); return; } b.state = 0; }
        boolean still = b.lit && b.kind != Body.WAKE; if (still) { if (b.act == Rig.REACH) b.act = 0; return; }
        if (!b.seen) { if (d < 9.5f || time > 30) b.seen = true; else return; }
        if (b.kind == Body.ARCHER) { if (Math.abs(hero.x - b.x) > .2f) b.flip = hero.x < b.x; if (d < 10 && light.sees(b.x, b.mid(), hero.x, hero.mid())) { if (b.act != Rig.STRIKE) { b.play(Rig.STRIKE, 1.5f); } else if (b.actT > 1.35f) { float n = Math.max(.1f, (float) Math.hypot(hero.x - b.x, hero.mid() - b.mid())); Shard s = new Shard(); s.x = b.x; s.y = b.mid(); s.vx = (hero.x - b.x) / n * 5.2f; s.vy = (hero.mid() - b.mid()) / n * 5.2f; shards.add(s); b.act = 0; b.still = .7f; ear.on(SHARD, b.x, b.y, 1); } } return; }
        float sp = (b.kind == Body.WAKE ? b.lit ? 1.7f : 3.1f : b.kind == Body.SHIELD ? 3.4f : b.kind == Body.HOP ? 3.0f : b.kind == Body.CARRY ? 3.7f : d < 4 ? 4.8f : 4.0f) * (.92f + .04f * land);
        if (b.rest > 0) sp *= .25f; toward(b, dir); if (b.kind == Body.CARRY && flame == OUT_) { float n = (float) Math.hypot(fx - b.x, fy - b.mid()); if (n < 6 && n > .1f) { dir[0] = (fx - b.x) / n; dir[1] = (fy - b.mid()) / n; sp = 4.4f; } }
        walk(b, dir[0], dir[1], sp, dt); if (d < 2.6f) { if (b.act != Rig.REACH) b.play(Rig.REACH, 0); } else if (b.act == Rig.REACH) b.act = 0;
        if (d < .66f) grab(b, 0);
    }
    /** Someone hollow takes a stone from the child, to fill a gap of their own. */
    void grab(Body b, int how) {
        if (safe > 0 || fallen || done) return; for (Body f : friends) if (f.piece == 4 && f.gift <= 0) { f.gift = 14; safe = 1.2f; f.play(Rig.SHIELD, .8f); ear.on(GUARD, hero.x, hero.mid(), 1); if (b != null) { b.stun = 1.2f; push(b, 1.4f); } return; }
        life--; hurts++; safe = 1.5f; hero.stun = .22f; hero.play(Rig.HURT, .4f); ear.on(HURT, hero.x, hero.mid(), life);
        if (b != null && (b.kind == Body.WAKE || b.kind == Body.COPY)) hitsWake++; if (how == 1) hitsShard++; else if (how == 2) hitsHand++; else if (how == 3) hitsDark++; else if (how == 4) hitsRing++; else if (b != null && b.kind == Body.GREAT) hitsGreat++; else if (b != null && b.kind == Body.HOP) hitsHop++; else if (flame == TAKEN) hitsStolen++; else if (away > .75f) hitsFar++; else hitsNear++;
        if (b != null && b.kind != Body.GREAT) { b.rest = 1.6f; b.still = 1.1f; push(b, .9f); if (b.got < b.need - 1) b.got++; }
        for (Body f : friends) if (f.piece == 3 && f.gift <= 0) { f.gift = 10; f.play(Rig.SING, 1.6f); ring(f.x, f.mid(), 5.5f); }
        if (life <= 0) { fallen = true; fallT = 0; ear.on(FALL, hero.x, hero.mid(), 1); }
    }
    private void push(Body b, float k) { float dx = b.x - hero.x, dy = b.y - hero.y, n = Math.max(.1f, (float) Math.hypot(dx, dy)); for (int i = 0; i < 8; i++) go(b, dx / n * k / 8, dy / n * k / 8); }
    private void carry(Body b, float dt) {
        if (flame != TAKEN || thief != b) { b.state = 0; return; } b.act = Rig.DRAG; b.actLen = 0; float dx = b.x - hero.x, dy = b.y - hero.y, n = Math.max(.1f, (float) Math.hypot(dx, dy));
        // away from the child, along whatever way is open
        float best = -9, bx = 0, by = 0; for (int i = 0; i < 12; i++) { float a = i * .5236f, ux = (float) Math.cos(a), uy = (float) Math.sin(a); float s = (ux * dx + uy * dy) / n + (ux * b.vx + uy * b.vy) * .55f; for (float f = .4f; f <= 1.6f; f += .4f) if (!stands(b.x + ux * f, b.y + uy * f, false)) { s -= 2.2f - f; break; } if (s > best) { best = s; bx = ux; by = uy; } }
        b.vx = bx; b.vy = by; walk(b, bx, by, 3.9f, dt); if (n < .75f || b.t > 7) { b.state = 0; b.act = 0; b.cool = 3; if (n < .75f) { strike(b, 2); } b.stun = 1; flame = HOME; thief = null; touched.clear(); touched.add(b); }
    }
    private void hop(Body b, float dt) {
        if (b.t < .28f) { b.act = Rig.KNEEL; b.actT = b.t * 2; b.actLen = 1; toward(b, dir); b.vx += (dir[0] - b.vx) * dt * 6; b.vy += (dir[1] - b.vy) * dt * 6; return; } b.play(Rig.REACH, 0); go(b, b.vx * 8.5f * dt, b.vy * 8.5f * dt); if (Math.hypot(hero.x - b.x, hero.y - b.y) < .7f) grab(b, 0);
        if (b.t > .74f) { b.state = 0; b.cool = 1.4f; b.still = .8f; b.act = 0; }
    }
    /** An earlier try at the child: does what the child does, the other way round, and throws back. */
    private void copy(Body b, float dt) {
        if (b.stun > 0) return; float sx = -steerX, sy = -steerY; if (Math.hypot(sx, sy) > .1f) walk(b, sx, sy, kit.speed() * .92f, dt); else if (!b.lit) { toward(b, dir); walk(b, dir[0], dir[1], 1.7f, dt); }
        float d = (float) Math.hypot(hero.x - b.x, hero.y - b.y); if (d < .66f) grab(b, 0); if (flame == OUT_ && away < .03f && b.cool <= 0) { b.cool = 1.2f; b.play(Rig.THROW, .34f); float n = Math.max(.1f, (float) Math.hypot(hero.x - b.x, hero.mid() - b.mid())); Shard s = new Shard(); s.x = b.x; s.y = b.mid(); s.vx = (hero.x - b.x) / n * 6; s.vy = (hero.mid() - b.mid()) / n * 6; shards.add(s); ear.on(SHARD, b.x, b.y, 1); }
    }
    /** Freed people cheer, go to the gate and out into the town. */
    private void leave(Body b, float dt) {
        if (b.kind == Body.GREAT) return; if (chase > 0 && b.t > 1.1f && !done && b.kind != Body.SHY) { b.gone = true; ear.on(AWAY, b.x, b.mid(), 1); return; } if (b.t < .8f + (b.who % 5) * .1f) return; 
        Plate p = plateFor(b); if (p != null) { float dx = p.x - b.x, dy = p.y - .1f - b.y, d = (float) Math.hypot(dx, dy); if (d < .12f) { if (b.act == 0 && (int) (b.t + b.who) % 4 == 0) b.play(Rig.WAVE, 1.4f); return; } if (d > .9f) follow(b, p); else { dir[0] = dx / d; dir[1] = dy / d; } walk(b, dir[0], dir[1], 4.2f, dt); return; }
        if (gateX < 0) { if (b.act == 0 && b.t > 3) b.play(Rig.WAVE, 1.6f); return; }
        float tx = gateX + ((b.who * 7 % 5) - 2) * .55f, ty = gateY - 1.5f - (b.who * 3 % 4) * .55f; if (open) { ty = gateY + .02f; tx = gateX + (b.who % 3 - 1) * .35f; }
        float dx = tx - b.x, dy = ty - b.y, d = (float) Math.hypot(dx, dy); if (d < .3f || !open && b.t > 5 && d < 1.5f) { b.cool += 0; if (open || b.t > 4.5f && b.who % 6 != 0) b.gone = true; else if (b.act == 0 && (int) (b.t * 2 + b.who) % 9 == 0) b.play(Rig.WAVE, 1.5f); return; }
        path(b, tx, ty, dir); float ox = b.x, oy = b.y; walk(b, dir[0], dir[1], 4.6f, dt); if (Math.hypot(b.x - ox, b.y - oy) < dt * .6f && open && b.t > 18 && Math.abs(b.y - hero.y) > 12) b.gone = true; if (open && b.y > gateY - .3f) b.gone = true;
    }
    /** Somebody freed steps on to a plate that nobody holds down yet. */
    private Plate plateFor(Body b) {
        if (plates.isEmpty()) return null; Plate best = null; float bd = 99; for (Plate p : plates) { boolean shut = false; for (Door d : doors) if (d.group == p.group && !d.open) shut = true; if (!shut) continue; boolean had = false; for (Body o : all) if (o != b && o.free && !o.gone && o.goal == p) had = true; if (had) continue; way(p); int cx = (int) b.x, cy = (int) Math.floor(b.y), v = p.way[cy * r.w + cx]; if (v < FAR && v < bd) { bd = v; best = p; } } b.goal = best; return best;
    }
    private void way(Plate p) { int k = doorCount(); if (p.wayN == k) return; p.wayN = k; p.way = new int[r.w * r.h]; java.util.Arrays.fill(p.way, FAR); int[] qu = new int[p.way.length]; int a = 0, e = 0; qu[e++] = (int) p.y * r.w + (int) p.x; p.way[qu[0]] = 0; while (a < e) { int c = qu[a++], x = c % r.w, y = c / r.w; for (int i = 0; i < 4; i++) { int nx = x + (i == 0 ? 1 : i == 1 ? -1 : 0), ny = y + (i == 2 ? 1 : i == 3 ? -1 : 0); if (nx < 0 || ny < 0 || nx >= r.w || ny >= r.h || p.way[ny * r.w + nx] != FAR || !fits(nx, ny)) continue; p.way[ny * r.w + nx] = p.way[c] + 1; qu[e++] = ny * r.w + nx; } } }
    private void follow(Body b, Plate p) { int cx = (int) b.x, cy = (int) Math.floor(b.y), best = p.way[cy * r.w + cx]; float dx = 0, dy = 0; for (int i = 0; i < 4; i++) { int nx = cx + (i == 0 ? 1 : i == 1 ? -1 : 0), ny = cy + (i == 2 ? 1 : i == 3 ? -1 : 0), v = nx < 0 || ny < 0 || nx >= r.w || ny >= r.h ? FAR : p.way[ny * r.w + nx]; if (v < best) { best = v; dx = nx + .5f - b.x; dy = ny + .15f - b.y; } } float n = Math.max(.01f, (float) Math.hypot(dx, dy)); dir[0] = dx / n; dir[1] = dy / n; }
    private int[] exit;
    private void path(Body b, float tx, float ty, float[] d) {
        if (exit == null || exitOpen != open || exitN != doorCount()) { exitOpen = open; exitN = doorCount(); exit = new int[r.w * r.h]; java.util.Arrays.fill(exit, FAR); int[] qu = new int[exit.length]; int a = 0, e = 0; int gx = (int) gateX, gy = (int) gateY - 2; exit[gy * r.w + gx] = 0; qu[e++] = gy * r.w + gx; while (a < e) { int c = qu[a++], x = c % r.w, y = c / r.w; for (int i = 0; i < 4; i++) { int nx = x + (i == 0 ? 1 : i == 1 ? -1 : 0), ny = y + (i == 2 ? 1 : i == 3 ? -1 : 0); if (nx < 0 || ny < 0 || nx >= r.w || ny >= r.h || exit[ny * r.w + nx] != FAR || !fits(nx, ny)) continue; exit[ny * r.w + nx] = exit[c] + 1; qu[e++] = ny * r.w + nx; } } }
        int cx = (int) Math.floor(b.x), cy = (int) Math.floor(b.y), v = cx < 0 || cy < 0 || cx >= r.w || cy >= r.h ? 0 : exit[cy * r.w + cx]; float dx = tx - b.x, dy = ty - b.y;
        if (v > 2 && !roomy(b.x, b.y, tx, Math.min(ty, gateY - 1.2f))) { int best = v; for (int i = 0; i < 4; i++) { int nx = cx + (i == 0 ? 1 : i == 1 ? -1 : 0), ny = cy + (i == 2 ? 1 : i == 3 ? -1 : 0); int w = nx < 0 || ny < 0 || nx >= r.w || ny >= r.h ? FAR : exit[ny * r.w + nx]; if (w < best) { best = w; dx = nx + .5f - b.x; dy = ny + .15f - b.y; } } }
        else if (open && b.y > gateY - 2.2f && Math.abs(dx) > .3f && b.y < gateY - .6f) dy = 0; float n = Math.max(.01f, (float) Math.hypot(dx, dy)); d[0] = dx / n; d[1] = dy / n;
    }
    private boolean exitOpen; private int exitN; private int doorCount() { int n = 0; for (Door d : doors) if (d.open) n++; for (Block b : blocks) if (b.broken) n++; return n; }

    private void friend(Body f, float dt) {
        f.gift -= dt; f.t += dt; int i = friends.indexOf(f); float side = i % 2 == 0 ? -1 : 1, back = 1.8f + i / 2 * .75f, wide = (friends.size() > 2 ? 2.1f : 1.6f) + i / 2 * .8f, tx = hero.x - hero.faceX * back + side * wide * .75f * Math.abs(hero.faceY), ty = hero.y - hero.faceY * .9f * back + side * wide * .5f * Math.abs(hero.faceX), dx = tx - f.x, dy = ty - f.y, d = (float) Math.hypot(dx, dy); f.walk *= 1 - Math.min(1, dt * 8);
        if (d > 9) { f.x = hero.x; f.y = hero.y; return; } if (d > (f.state == 1 ? .25f : .9f) && f.act != Rig.SING) { f.state = 1; if (!dry(f.x, f.y, tx, ty)) { dx = hero.x - f.x; dy = hero.y - f.y; } float n = Math.max(.05f, (float) Math.hypot(dx, dy)); float ox = f.x, oy = f.y; walk(f, dx / n, dy / n, Math.min(kit.speed() * 1.25f, 2 + d * 2), dt); if (Math.hypot(f.x - ox, f.y - oy) < dt * .4f) { f.cool += dt; if (f.cool > .8f) { f.x = hero.x; f.y = hero.y; f.cool = 0; } } else f.cool = 0; } else f.state = 0;
        float px = f.x - hero.x, py = f.y - hero.y, pd = (float) Math.hypot(px, py); if (pd < 1.15f) { if (pd < .01f) { px = side; pd = 1; } float k = Math.min(1, dt * 12) * (1.15f - Math.min(1.1f, pd)); go(f, px / pd * k, py / pd * k); } for (Body o : friends) if (o != f) { px = f.x - o.x; py = f.y - o.y; pd = (float) Math.hypot(px, py); if (pd < .9f) { if (pd < .01f) { px = side; pd = 1; } go(f, px / pd * (.9f - Math.min(.9f, pd) + .01f) * dt * 6, py / pd * (.9f - Math.min(.9f, pd)) * dt * 6); } }
    }
    private void apart(float dt) {
        for (int i = 0; i < all.size(); i++) { Body a = all.get(i); if (a.gone || a.under || a.kind == Body.SECRET || a.lit && !a.free && a.kind != Body.WAKE) continue; for (int j = 0; j < all.size(); j++) { Body b = all.get(j); if (i == j || b.gone || b.under || b.free != a.free) continue; float dx = a.x - b.x, dy = a.y - b.y, d = (float) Math.hypot(dx, dy), w = .72f * (a.size + b.size) / 2; if (d < w) { if (d < .01f) { dx = (i - j) * .01f; d = .01f; } go(a, dx / d * (w - d) * dt * 6, dy / d * (w - d) * dt * 6); } } }
        // the child can't walk through somebody who stands
        for (Body b : all) { if (b.free || b.gone || b.under || b.state == 2 && b.kind == Body.HOP) continue; float dx = hero.x - b.x, dy = hero.y - b.y, d = (float) Math.hypot(dx, dy), w = .55f * Math.max(1, b.size * .9f); if (d < w && d > .01f) { float k = (w - d) * .5f, along = steerX * dx + steerY * dy; go(hero, dx / d * k, dy / d * k); if (b.kind != Body.GREAT && along < 0) { go(b, -dx / d * k, -dy / d * k); float side = steerX * -dy + steerY * dx < 0 ? -1 : 1; go(hero, -dy / d * side * k, dx / d * side * k); } } } // one squeezes past

    }
    private void things(float dt) {
        for (Mirror m : mirrors) { if (m.wait > 0) { m.wait -= dt; if (m.wait <= 0) { m.turn++; ear.on(TURN, m.x, m.y, 1); } } m.a += (m.turn * .7854f - m.a) * Math.min(1, dt * 12); }
        for (Lamp l : lamps) l.glow += ((l.lit ? 1 : 0) - l.glow) * dt * 6; for (Door d : doors) if (d.open) d.k = Math.min(1, d.k + dt * 2); for (Block b : blocks) if (b.broken) b.k += dt;
        for (Bar b : bars) { b.lit = light.standAt(b.x, b.y) > .12f || flame == HELD && Math.hypot(b.x - hero.x, b.y - hero.mid()) < glow() && light.sees(hero.x, hero.mid(), b.x, b.y); if (b.lit) continue; float nx = b.x + b.v * 2.2f * dt; if (nx < b.x0 || nx > b.x1) b.v = -b.v; else { boolean on = false; for (Body o : all) if (!o.gone && !o.under && Math.abs(o.x - nx) < 1.15f && o.y < b.y + .25f && o.y + .95f > b.y - .25f) on = true; if (Math.abs(hero.x - nx) < 1.18f && hero.y < b.y + .25f && hero.y + .95f > b.y - .25f) on = true; if (on) b.v = -b.v; else b.x = nx; } }
        for (int i = shards.size() - 1; i >= 0; i--) { Shard s = shards.get(i); s.t += dt; s.x += s.vx * dt; s.y += s.vy * dt; if (s.t > 4 || stops(s.x, s.y)) { ear.on(CLANG, s.x, s.y, .15f); shards.remove(i); continue; } if (flame != HELD && flame != TAKEN && Math.hypot(s.x - fx, s.y - fy) < .5f) { ear.on(CLANG, s.x, s.y, .3f); shards.remove(i); continue; } if (Math.hypot(s.x - hero.x, (s.y - hero.mid()) * .7f) < .36f) { shards.remove(i); grab(null, 1); } }
        boolean ch = false; for (Plate p : plates) { boolean on = near(hero, p); for (Body b : all) if (!b.gone && !b.under && b.kind != Body.SECRET && near(b, p)) on = true; for (Body b : friends) if (near(b, p)) on = true; if (on != p.down) { p.down = on; ch = true; if (on) ear.on(PLATE, p.x, p.y, 1); } } if (ch) doorsCheck();
    }
    private static boolean near(Body b, Plate p) { return Math.hypot(b.x - p.x, b.y - p.y) < .62f; }

    // ---- The great hand -----------------------------------------------------------------------------------------------
    /** Follows the brightest light, then comes down on it. */
    private void handTick(float dt) {
        if (handState == 3) { handT += dt; handY += dt * 5; return; } if (done) { handState = 0; handT = 0; handY += dt * 4; return; } handT += dt; float tx = hero.x, ty = hero.y + .3f; if (flame == OUT_ || flame == HOME || flame == TAKEN) { tx = fx; ty = fy - .4f; }
        if (handState == 0) { float dx = tx - handX, dy = ty - handY, d = (float) Math.hypot(dx, dy), s = Math.min(d, (flame == HELD ? 3.6f : 9f) * dt); if (d > .01f) { handX += dx / d * s; handY += dy / d * s; } if (handT > (handNeed > 0 ? 1.5f : 2.4f) && (d < .8f || handT > 4)) { handState = 1; handT = 0; ear.on(HOVER, handX, handY, 1); } }
        else if (handState == 1) { if (handT > .62f) { handState = 2; handT = 0; handTouched = false; ear.on(SLAM, handX, handY, 1); slam(); } }
        else if (handT > (handNeed > 0 ? 1.7f : .9f)) { handState = 0; handT = 0; }
    }
    private void slam() {
        if (Math.hypot(hero.x - handX, hero.y + .3f - handY) < 1.05f) grab(null, 2); boolean ch = false; for (Block b : blocks) if (!b.broken && Math.hypot(b.x + .5f - handX, b.y + .5f - handY) < 2.1f) { b.broken = true; ch = true; ear.on(BREAK, b.x + .5f, b.y + .5f, 1); } if (ch) changedWalls();
        for (Body b : all) if (b.foe() && b.kind != Body.GREAT && Math.hypot(b.x - handX, b.y + .3f - handY) < 1.05f) { b.stun = 2; b.play(Rig.HURT, .5f); }
    }
}
