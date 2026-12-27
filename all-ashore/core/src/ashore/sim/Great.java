package ashore.sim;

import ashore.gfx.V;
import java.util.ArrayList;
import java.util.List;

/** A great creature with ship's iron stuck in it. Its soft places can be torn after it has missed; its irons come out only if she braces at a post, for then she is the heavier one. */
public class Great {
    public static final int CRAB = 1, EEL = 2, OCTOPUS = 3, ANGLER = 4, SKUA = 5, SEA = 6;
    public static final int IRON = 0, SOFT = 1;
    public final class Spot { public int kind, n; public float x, y, z, pull; public boolean open, done; public Great owner() { return Great.this; } }
    // what it is doing
    public static final int WAIT = 0, TELL = 1, STRIKE = 2, STUCK = 3, REEL = 4, HURT = 5, GO = 6, RUSH = 7, SPIT = 8, LEAVE = 9;
    final World w; public final int kind; public final List<Spot> spots = new ArrayList<Spot>(); public float x, y, z, face, t, tx, tz, cx, cz; public int mode, tears, frees, attack, turn; public boolean over; /** 1 torn, 2 freed. */ public int result; public float glow, wake, act; private boolean hit; private float vx, vz;
    /** Where the striking part is going, and how far along. */ public float ax, ay, az; public int hole;
    static Great make(World w, int kind) { return new Great(w, kind); }

    Great(World w, int kind) {
        this.w = w; this.kind = kind; x = cx = w.L.gx; y = w.L.gy; z = cz = w.L.gz; face = (float) Math.PI; int irons = kind == SEA ? 1 : 3; for (int i = 0; i < irons; i++) { Spot s = new Spot(); s.kind = IRON; s.n = i; s.open = kind != SEA; spots.add(s); } Spot s = new Spot(); s.kind = SOFT; spots.add(s); placeSpots();
    }
    private float reach() { return kind == CRAB ? 9.5f : kind == EEL ? 11 : kind == OCTOPUS ? 11 : kind == ANGLER ? 9 : 14; }
    private float quick() { float q = 1 + .10f * (tears + frees); return (w.kit.calm ? q * .88f : q) / gentle; }
    /** Above 1 it takes its time, in the lesson. */ public float gentle = 1;

    void step() {
        t += World.DT; wake = Math.min(1, wake + World.DT * .5f); if (glow > 0) glow -= World.DT; for (Spot s : spots) if (s != w.tied && s.pull > 0) s.pull = Math.max(0, s.pull - World.DT * (kind == EEL ? .01f : .09f)); if (kind == SEA) { sea(); return; }
        float dx = w.x - x, dz = w.z - z, d = Math.max(.1f, V.hyp(dx, dz)), q = quick(); boolean wet = w.water > 1.5f && kind != EEL && kind != ANGLER;
        switch (mode) {
            case WAIT: {
                face += V.turn((float) Math.atan2(dx, dz) - face) * 2.4f * World.DT; roam(dx, dz, d); if (wake >= 1 && t > (1.7f / q) && w.state != World.SWEPT && !wet && (d < 26)) choose(d); break; }
            case GO: if (t > .8f) { mode = WAIT; t = .6f; } break;
            case TELL: {
                float len = (attack == RUSH ? 1.05f : 1.0f) / q; if (t < len * .68f) { tx = w.x; tz = w.z; float m = reach(); if (attack == STRIKE && V.hyp(tx - x, tz - z) > m) { tx = x + dx / d * m; tz = z + dz / d * m; } face += V.turn((float) Math.atan2(tx - x, tz - z) - face) * 6 * World.DT; } if (t > len) { mode = attack; t = 0; hit = false; act = 0; if (attack == SPIT) spit(); if (attack == RUSH) { float ex = tx - x, ez = tz - z, e = Math.max(.1f, V.hyp(ex, ez)); vx = ex / e * 13; vz = ez / e * 13; w.tell(World.ROAR, x, y, z, .5f); } } break; }
            case STRIKE: act = Math.min(1, t / .16f); if (t > .16f && !hit) { hit = true; w.tell(World.SLAM, tx, 0, tz, 1); if (V.hyp(w.x - tx, w.z - tz) < 2.25f && w.y < 2.6f && w.state != World.HAUL) w.hurt("great", w.x - tx + .01f, w.z - tz, false); } if (t > .3f) { t = 0; if (chain > 0) { chain--; if (kind == EEL && tears > 0) dive(); mode = TELL; t = kind == EEL && tears > 0 ? .1f : .3f; w.tell(World.ROAR, x, y + 2, z, .2f); } else mode = wary() && turn % 5 != 0 ? REEL : STUCK; } break;
            case STUCK: if (t > (guards() ? 4.4f : 2.9f) / (float) Math.sqrt(q)) { mode = REEL; t = 0; } break;
            case REEL: act = Math.max(0, 1 - t / .5f); if (t > .6f) { mode = WAIT; t = 0; act = 0; } break;
            case SPIT: if (t > .7f) { mode = WAIT; t = .2f; } break;
            case RUSH: { x += vx * World.DT; z += vz * World.DT; if (!hit && V.hyp(w.x - x, w.z - z) < 2.5f && w.y < 1.6f) { hit = true; w.hurt("great", w.x - x, w.z - z, false); } float r = V.hyp(x - cx, z - cz); if (t > .95f || r > 11 && t > .3f) { if (chain > 0) { chain--; mode = TELL; } else mode = STUCK; t = 0; tx = x; tz = z; w.tell(World.SLAM, x, 0, z, .7f); } break; }
            case HURT: if (t > 1.2f) { mode = tears >= need() ? LEAVE : WAIT; t = 0; act = 0; if (mode == LEAVE) end(1); } break;
            default: if (result == 2) { x += V.sin(face) * 5 * World.DT * Math.min(1, t); z += V.cos(face) * 5 * World.DT * Math.min(1, t); }
        }
        float r = kind == ANGLER ? 2.2f : kind == SKUA ? 1.1f : 1.7f; dx = w.x - x; dz = w.z - z; d = Math.max(.1f, V.hyp(dx, dz)); // nobody stands inside it
        if (d < r && w.y < y + 2.4f && (w.state == World.GROUND || w.state == World.AIR)) { w.x += dx / d * (r - d); w.z += dz / d * (r - d); if (mode == WAIT || mode == TELL || mode == RUSH) w.hurt("great", dx, dz, false); }
        placeSpots();
    }
    private void end(int r) { result = r; over = true; for (Spot s : spots) s.open = false; w.tell(r == 1 ? World.TEAR : World.FREE, x, y + 2, z, 2); mode = LEAVE; t = 0; if (r == 2) face = z > w.z ? 0 : (float) Math.PI; }
    private void roam(float dx, float dz, float d) {
        if (kind == EEL) return; float want = kind == SKUA ? 0 : kind == OCTOPUS ? 0 : kind == ANGLER ? 6 : 7.2f; if (want == 0) { if (kind == SKUA) { float a = w.time * .55f; x += (cx + V.sin(a) * 8 - x) * 1.2f * World.DT; z += (cz + V.cos(a) * 8 - z) * 1.2f * World.DT; } return; }
        float s = turn % 2 == 0 ? 1 : -1, ax = -dz / d * s, az = dx / d * s, k = (d - want) * .8f; float mx = ax * 2.3f + dx / d * V.clamp(k, -2.5f, 2.5f), mz = az * 2.3f + dz / d * V.clamp(k, -2.5f, 2.5f); float nx = x + mx * World.DT, nz = z + mz * World.DT; if (V.hyp(nx - cx, nz - cz) < 9.5f) { x = nx; z = nz; } else { x += (cx - x) * .4f * World.DT; z += (cz - z) * .4f * World.DT; turn++; }
    }
    /** The attacks follow each other in a fixed order one can learn; it gets longer as the fight goes on. */
    private static final int[][] PLAN = {{}, {STRIKE, STRIKE, RUSH, STRIKE, SPIT}, {STRIKE, STRIKE, SPIT}, {STRIKE, STRIKE, STRIKE, SPIT}, {RUSH, STRIKE, RUSH}, {STRIKE, RUSH, SPIT, STRIKE}, {}};
    /** Blows that follow at once. */ private int chain;
    /** Tears it takes. */ public int need() { return kind == CRAB ? 3 : kind == SKUA || kind == ANGLER ? 5 : 4; }
    private void choose(float d) {
        attack = PLAN[kind][turn % PLAN[kind].length]; turn++; mode = TELL; t = 0; chain = attack == STRIKE ? Math.min(2, tears + frees) : attack == RUSH && (kind == ANGLER || kind == SKUA) ? Math.min(2, tears / 2) : 0; if (gentle > 1) chain = 0; if (kind == EEL) dive(); if (attack == STRIKE && d > reach() + 1.2f && kind != EEL) attack = RUSH == PLAN[kind][0] || kind == CRAB || kind == SKUA ? RUSH : SPIT; if (w.y > 2.6f) { attack = SPIT; chain = 0; } w.tell(World.ROAR, x, y + 2, z, .3f);
    }
    /** Hurt once, each kind learns. The crab covers its front, so one has to run round it; the eel strikes from another hole every time; the octopus keeps its arms back, so something must be thrown at it; the others come several times in a row. */
    public boolean guards() { return kind == CRAB && tears > 0 && attack != RUSH; }
    public boolean wary() { return kind == OCTOPUS && tears > 1; }
    /** Is she beside or behind it? */
    private boolean behind() { float dx = w.x - x, dz = w.z - z; return (dx * V.sin(face) + dz * V.cos(face)) / Math.max(.1f, V.hyp(dx, dz)) < .45f; }
    private void dive() { hole = (hole + 1 + turn % 3) % 4; turn++; float[] h = HOLES[hole]; x = cx + h[0]; z = cz + h[1]; }
    public static final float[][] HOLES = {{-7, 2}, {0, 7}, {7, 2}, {0, -1}};
    private void spit() { World.Thing old = null; int left = 0; for (World.Thing q : w.things) if (q.hx > 1e5f && !q.gone && !q.held && !q.flying && !q.thrown && !q.coming) { left++; if (old == null) old = q; } if (left > 2) old.gone = true; World.Thing b = new World.Thing(); b.kind = kind == CRAB || kind == SKUA || kind == SEA ? Level.STONE_ : Level.SPIKY; b.x = x; b.y = y + 4; b.z = z; b.hx = 1e6f; float dx = w.x - x, dz = w.z - z, d = Math.max(1, V.hyp(dx, dz)), T = .55f + d / 14; b.vx = dx / T; b.vz = dz / T; b.vy = (w.y + .6f - 4 - y) / T + .5f * World.G * T; b.spin = 5; b.extra = 7; b.flying = true; w.things.add(b); w.tell(World.TOSS, x, y + 3, z, 1); }

    private void set(Spot s, float a, float b, float c) { float cs = V.cos(face), sn = V.sin(face); s.x = x + a * cs + c * sn; s.y = y + b; s.z = z - a * sn + c * cs; }
    private void placeSpots() {
        if (kind == SEA) return; boolean stuck = mode == STUCK; int i = 0; for (Spot s : spots) { if (s.kind == SOFT) { s.open = stuck && !over; if (!s.open) s.pull = 0; if (guards()) { set(s, 0, 1.9f, -1.7f); s.open &= behind() || s == w.tied; } else if (attack == RUSH) set(s, 0, 1.6f, 1.4f); else { s.x = x + (tx - x) * .72f; s.z = z + (tz - z) * .72f; s.y = 1.5f; } } else { s.open = !s.done && !over && (kind != EEL || mode != WAIT); float a = i - 1; if (kind == CRAB) set(s, a * 2.35f, 3.1f + (i == 1 ? 2.5f : 0), .2f); else if (kind == EEL) set(s, (i % 2 - .5f) * .9f, 1.9f + i * .7f, .5f); else if (kind == OCTOPUS) set(s, a * 2.2f, 3.0f + (i == 1 ? 1.4f : 0), 1.5f); else if (kind == ANGLER) set(s, a * 3.1f, 2.7f + (i == 1 ? 2.3f : 0), i == 1 ? -.5f : .3f); else set(s, a * 1.8f, 2.2f + (i == 1 ? .8f : 0), -.3f); i++; } }
    }
    /** She has the rope tight on a place. */
    void pulled(Spot s, float dt) {
        if (kind == SEA) { s.pull += dt / 1.7f; glow = .3f; if (s.pull < 1 || over) return; if (s.kind == SOFT) tears++; else frees++; if (tears + frees >= 3) { end(s.kind == SOFT ? 1 : 2); return; } s.pull = 0; part++; turn = 0; mode = HURT; t = 0; act = 0; for (Spot q : spots) { q.open = false; q.pull = 0; } w.tell(World.IRON_GIVES, s.x, s.y, s.z, 1); w.hook2(); return; }
        if (s.kind == SOFT) { s.pull += dt / (w.kit.claw ? 1.0f : 1.4f); glow = .2f; if (s.pull >= 1) { s.pull = 0; tears++; mode = HURT; t = 0; w.tell(World.TEAR, s.x, s.y, s.z, 1); w.hook2(); } }
        else if (w.braced) { s.pull += dt / ((w.kit.strong ? 1.9f : 2.5f) * (kind == EEL ? .55f : 1)); glow = .2f; if (mode == WAIT && t < 1.1f) t = 1.1f; if (s.pull >= 1) { s.done = true; frees++; w.tell(World.IRON_GIVES, s.x, s.y, s.z, 1); w.hook2(); World.Thing i = new World.Thing(); i.kind = Level.STONE_; i.extra = 2; i.x = s.x; i.y = s.y; i.z = s.z; i.hx = 1e6f; i.vy = 5; i.vx = (w.x - s.x) * .5f; i.vz = (w.z - s.z) * .5f; i.spin = 7; w.things.add(i); mode = REEL; t = 0; if (frees >= 3) end(2); } }
        else { s.pull += dt; if (s.pull > .45f) { s.pull = 0; float dx = x - w.x, dz = z - w.z, d = Math.max(.1f, V.hyp(dx, dz)); w.hook2(); if (d > 6) { w.vx = dx / d * 4; w.vz = dz / d * 4; w.vy = 3; w.state = World.AIR; w.stateT = 0; } w.tell(World.NO, w.x, w.y, w.z, 2); } }
    }
    boolean ride(Spot s) { return false; }
    /** Something thrown hits it: it is dazed, and its soft place lies open. */
    boolean hitBy(World.Thing th) { if (over || kind == SEA || mode == LEAVE || V.len(th.x - x, (th.y - y - 1.8f) * .7f, th.z - z) > 2.6f) return false; if (th.extra == 7 && th.t < .8f && !th.thrown) return false; w.tell(World.BUMP, th.x, th.y, th.z, 2); if (mode == STUCK || mode == HURT) return true; attack = RUSH; mode = STUCK; t = .2f; tx = x; tz = z; return true; }

    // ---- the last one: the sea itself --------------------------------------------------------------------------------
    /** Stands up before the harbour wall and breaks over it, in three parts. Rings keep her out of it. After its blows it comes close for a while, and the old hook in its eye can be reached, or the rope that hangs from it; each pull moves the hook a third of the way, and the last one decides. Then it rears back and comes again, in new ways: it throws what it has carried off, and at last it hardly pauses. */
    public int part; private int thrown; private static final int DOWN = 0, WIDE = 1, THROWS = 2; private static final int[][] SEA_PLAN = {{DOWN, WIDE, DOWN}, {THROWS, DOWN, WIDE, THROWS}, {DOWN, DOWN, WIDE, THROWS, WIDE}};
    private int blow() { int[] q = SEA_PLAN[Math.min(2, part)]; return q[Math.min(turn, q.length - 1)]; }
    /** It is close enough to be reached. */ public boolean near() { return kind == SEA && turn >= SEA_PLAN[Math.min(2, part)].length; }
    public boolean wide() { return blow() == WIDE; }
    public boolean throwing() { return kind == SEA && !near() && blow() == THROWS; }
    /** How long it warns. */ public float warns() { return part < 2 ? 2.1f : wide() ? 1.8f : 1.35f; }
    /** Whoever only hangs there and waits, slips off. */ private float hang;
    private void sea() {
        if (over) return; hang = w.state == World.ROPE ? hang + World.DT : 0; if (hang > 4.5f) { hang = 0; w.slip(); }
        float rest = part == 0 ? 2.6f : part == 1 ? 1.8f : 1.1f, q = w.kit.calm ? 1.12f : 1;
        if (mode == HURT) { if (t > 2.2f) { mode = WAIT; t = 0; } return; }
        if (near()) { mode = STUCK; act = Math.min(1, act + World.DT * .7f); boolean held = false; for (Spot s : spots) { s.open = act >= 1; if (s == w.tied) held = true; } Spot a = spots.get(0), b = spots.get(1); a.x = x + 1.1f; a.y = w.L.gy + 4.2f; a.z = z - 3.4f; b.x = x - 2.1f; b.y = w.L.gy + 1.1f; b.z = z - 4.6f; if (t > 9 && !held) { for (Spot s : spots) s.open = false; mode = WAIT; t = 0; act = 0; turn = SEA_PLAN[Math.min(2, part)].length - 2; } return; }
        if (mode == WAIT) { if (t > rest * q) { mode = TELL; t = 0; tx = w.x; thrown = 0; w.tell(World.SIGN, x, y, z, 1); } return; }
        if (mode == TELL) { float len = warns() * q; if (t < len - .6f) tx += (w.x - tx) * 3 * World.DT; if (throwing()) { if (thrown < 3 && t > .7f + thrown * .75f) { thrown++; spit(); } if (t > 3.4f) { mode = WAIT; t = 0; turn++; } } else if (t > len) { mode = STRIKE; t = 0; hit = false; w.tell(World.WAVE, tx, 0, z, 1); } return; }
        act = Math.min(1, t / .5f); if (!hit && t > .35f && t < 1.1f && (wide() ? w.y < w.L.gy + 1.3f : Math.abs(w.x - tx) < 2.4f) && w.state != World.ROPE && w.state != World.HAUL) { hit = true; w.hurt("sea", 0, -1, false); } if (t > (part < 2 ? 1.5f : 1.2f)) { mode = WAIT; t = 0; act = 0; turn++; if (near()) t = 0; }
    }
}
