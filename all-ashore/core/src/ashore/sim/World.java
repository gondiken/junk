package ashore.sim;

import ashore.gfx.V;
import java.util.ArrayList;
import java.util.List;

/** Everything that happens on one stretch: she runs, hooks, swings and throws; the water comes and goes; things live there. Sixty steps a second, no chance in it. */
public final class World {
    public static final float DT = 1 / 60f, G = 17;
    // what she is doing
    public static final int GROUND = 0, AIR = 1, ROPE = 2, HAUL = 3, CLIMB = 4, SWEPT = 5, PULL = 6, TOW = 7, DONE = 8;
    // what can be heard and seen: kind, place, strength
    public static final int THROW = 1, CATCH_GRIP = 2, GRAB = 3, LETGO = 4, LAND = 5, STEP = 6, HURT = 7, TOSS = 8, BUMP = 9, BREAK = 10, SIGN = 11, WAVE = 12, EBB = 13, FLIP = 14, SNAP = 15, FOUND = 16, LIT = 17, BELL = 18, LOST = 19, SAVED = 20, PLATE_ON = 21, DOOR = 22, BOUNCE = 23, ROAR = 24, TEAR = 25, FREE = 26, SLAM = 27, JUMP = 28, CREAK = 29, WASHED = 30, HEAL = 31, IRON_GIVES = 32, NO = 33, GLIDE = 34, INK = 35, SPARK = 36;
    public interface Ear { void on(int event, float x, float y, float z, float how); }

    public final Level L; public Ear ear; public final Kit kit; public float time;
    /** What her friends give her. */
    public static final class Kit { public float reach = 11, breath = 4.5f, early; public boolean strong, glide, calm; public int hearts = 3;
        /** Parts torn from great ones: the claw breaks boards and rips, the spark strikes everything near what it hits, ink hides her when she is hurt, the light blinds, the feather holds her up. */ public boolean claw, spark, ink, light, feather;
        /** Great ones set free, by kind: crabs leave people alone, eels take their time, an arm catches her once, the light shows water sooner, the bird fetches her out of the water once. */ public final boolean[] kin = new boolean[7]; }
    /** Help that comes once in a stretch. */ private boolean armUsed, birdUsed; public String helped = ""; public float helpedT; private float pace = 1;

    // ---- her
    public float x, y, z, vx, vy, vz, face; public int state = AIR; public float stateT, safeX, safeY, safeZ, hurtT, breath; public int hearts; public float runs, sinceGround, throwT = 9, tossT = 9, landT = 9; public Level.Solid under;
    private float stickX, stickZ; private float cx0, cy0, cz0, cx1, cy1, cz1, climbT, climbFor;
    // the rope
    public Object tied; public float hx, hy, hz, rope, hookT, flight; public boolean out, braced; private boolean wantGo; private float latched;
    public Thing held;
    // the water
    public float water = -3, sign, tideT; public int tide; public static final int DRY = 0, SIGNS = 1, IN = 2, OUT = 3; public int floods;
    public final boolean[] signal; public final List<Thing> things = new ArrayList<Thing>(); public final List<Beast> beasts = new ArrayList<Beast>(); public final List<Folk> folk = new ArrayList<Folk>();
    public Great great; public boolean won, lost; public int found, folkLost, folkSafe; public float slow = 1; public int refuge; public boolean lampLit; public float aliveT;
    /** Friends pulled out of danger here, and those the water took, by number. */ public final List<Integer> saved = new ArrayList<Integer>(), taken = new ArrayList<Integer>();
    /** Counts for tests and reasons. */ public int hurts, washes, falls; public String lastHurt = "";

    /** Something light enough to come to her. */
    public static final class Thing { public int kind, extra, home; public float x, y, z, vx, vy, vz, turn, spin, hx, hy, hz; public boolean flying, coming, held, gone, thrown, resting; public float t, back; public Folk man; }
    public static final class Beast { public Level.Put p; public int kind; public float x, y, z, vx, vy, vz, face, t, act, hx, hy, hz, size = 1; public int mode; public boolean gone, tame; }
    /** Somebody who follows from refuge to refuge. */
    public static final class Folk { public int id, look; public float x, y, z, vx, vz, face, wait, phase, speed; public int at, to, goal; public boolean lost, safe, moving, carried; public float fear, drown; public String name; }

    public World(Level l, Kit k) {
        L = l; kit = k; home.kind = Level.CLEAT; home.x = home.lx = l.sx; home.ly = l.sy; home.y = l.sy + .12f; home.z = home.lz = l.sz; x = safeX = l.sx; y = safeY = l.sy; z = safeZ = l.sz; hearts = k.hearts; breath = k.breath; signal = new boolean[Math.max(1, l.signals + 1)]; if (k.kin[4]) k.early += 2; tideT = l.first * (l.folk > 0 || l.great > 0 || l.land == 0 || l.first > 1e8f ? 1 : .82f) - k.early; pace = 1 + .1f * l.land;
        for (Level.Solid s : l.solids) { s.dx = s.dy = s.dz = s.vx = s.vy = s.vz = s.act = 0; s.shut = 0; s.gone = s.on = s.open = false; } for (Level.Grip g : l.grips) { g.used = false; g.pull = 0; }
        for (Level.Put p : l.things) { Thing t = new Thing(); t.kind = p.kind; t.extra = p.extra; t.x = t.hx = p.x; t.y = t.hy = p.y; t.z = t.hz = p.z; t.home = things.size(); t.resting = p.kind == Level.FIND || p.kind == Level.MAN; things.add(t); }
        for (Level.Put p : l.beasts) { Beast b = new Beast(); b.p = p; b.kind = p.kind; b.x = b.hx = p.x; b.y = b.hy = p.y; b.z = b.hz = p.z; b.t = p.phase; b.face = p.kind == Level.EEL ? p.a : (float) Math.PI; beasts.add(b); }
        if (l.refuge.size() > 1) for (int i = 0; i < l.folk; i++) { Folk f = new Folk(); f.id = i; f.look = i; float[] r = l.refuge.get(0); f.x = r[0] + (i % 4 - 1.5f) * .9f; f.z = r[2] + (i / 4) * .9f - .8f; f.y = r[1]; f.speed = 3.5f + .7f * V.hash(i * 3.3 + 1); f.phase = V.hash(i * 1.7); f.face = 0; folk.add(f); }
        if (l.great > 0) great = Great.make(this, l.great);
    }
    void tell(int e, float x, float y, float z, float how) { if (ear != null) ear.on(e, x, y, z, how); }

    // ---- ground ------------------------------------------------------------------------------------------------------
    /** Highest place to stand at x, z not above limit; -99 over nothing. */
    public float floor(float px, float pz, float limit, float r) {
        float best = L.inHole(px, pz) ? -99 : 0; if (best > limit) best = -99; onto = null;
        for (Level.Solid s : L.solids) { if (s.gone) continue; if (px < s.x0 + s.dx - r || px > s.x1 + s.dx + r || pz < s.z0 + s.dz - r || pz > s.z1 + s.dz + r) continue; float t = s.topAt(pz); if (t <= limit && t > best) { best = t; onto = s; } } return best;
    }
    public Level.Solid onto;
    public float stickX() { return stickX; } public float stickZ() { return stickZ; }
    /** On a rope: is it still too early to let go? */ public boolean wantsHold() { if (tied instanceof Beast) return ((Beast) tied).act < 2.2f; return !(z > hz + .5f && vz > 1.2f); }
    /** What stops somebody at this height; null if free. */
    public Level.Solid blocked(float px, float py, float pz, float r, float h, float step) { for (Level.Solid s : L.solids) { if (s.gone) continue; if (px <= s.x0 + s.dx - r || px >= s.x1 + s.dx + r || pz <= s.z0 + s.dz - r || pz >= s.z1 + s.dz + r) continue; if (s.topAt(pz) <= py + step || s.y0 + s.dy >= py + h) continue; return s; } return null; }
    /** Is the straight way between two points free of solid things? */
    public boolean clear(float ax, float ay, float az, float bx, float by, float bz) { return clear(ax, ay, az, bx, by, bz, null); }
    private boolean clear(float ax, float ay, float az, float bx, float by, float bz, Object but) {
        for (Level.Solid s : L.solids) { if (s.gone || s == but || s.look == Level.PLATE) continue; float t0 = .02f, t1 = .96f; float[] a = {ax, ay, az}, d = {bx - ax, by - ay, bz - az}, lo = {s.x0 + s.dx + .05f, s.y0 + s.dy + .05f, s.z0 + s.dz + .05f}, hi = {s.x1 + s.dx - .05f, s.topAt(az) - .08f, s.z1 + s.dz - .05f}; if (s.ramp != 0) hi[1] = Math.min(s.y1, s.y1 + s.ramp) + s.dy - .1f; boolean hit = true; for (int i = 0; i < 3 && hit; i++) { if (Math.abs(d[i]) < 1e-5f) { if (a[i] < lo[i] || a[i] > hi[i]) hit = false; } else { float u = (lo[i] - a[i]) / d[i], v = (hi[i] - a[i]) / d[i]; if (u > v) { float w = u; u = v; v = w; } t0 = Math.max(t0, u); t1 = Math.min(t1, v); if (t0 > t1) hit = false; } } if (hit) return false; }
        return true;
    }

    // ---- what the fingers ask -----------------------------------------------------------------------------------------
    /** The way she should run, in the world; length up to 1. */
    public void stick(float ax, float az) { stickX = ax; stickZ = az; }
    public boolean canReach(Object o) { float[] p = place(o); if (p == null) return false; float d = V.len(p[0] - x, p[1] - y - 1.2f, p[2] - z); return d < (o == home ? 24 : grand(o) ? 40 : kit.reach) && free(o); }
    /** The last one is so big that her rope always gets there once it is close. */
    private static boolean grand(Object o) { return o instanceof Great.Spot && ((Great.Spot) o).owner().kind == Great.SEA; }
    /** Is it something the hook can take now? */
    public boolean free(Object o) {
        if (o instanceof Level.Grip) { Level.Grip g = (Level.Grip) o; if (g == home) return y < g.y - 1.7f && state == GROUND; if (g.kind == Level.CLEAT && y > g.y - .7f && state != HAUL) return false; return !g.hidden && !(g.used && (g.kind == Level.CHAIN || g.kind == Level.LAMP || g.kind == Level.LADDER)) && (g.kind != Level.LAMP || great == null || great.over); }
        if (o instanceof Thing) { Thing t = (Thing) o; return !t.gone && !t.held && !t.coming && !t.thrown; } if (o instanceof Beast) { Beast b = (Beast) o; return !b.gone && (b.kind != Level.EEL || b.mode == 1) && (b.kind != Level.RAY || tide == IN) && (b.kind != Level.GULL || b.mode != 3) && b.kind != Level.ANGLER; }
        if (o instanceof Level.Solid) { Level.Solid s = (Level.Solid) o; return !s.gone && under != s && (s.look == Level.FLOAT || kit.claw && s.look == Level.BOARDS); } if (o instanceof Folk) { Folk f = (Folk) o; return !f.lost && !f.safe && !f.carried && f.moving; } if (o instanceof Great.Spot) return ((Great.Spot) o).open; return false;
    }
    public float[] place(Object o) {
        if (o instanceof Level.Grip) { Level.Grip g = (Level.Grip) o; return g.on != null ? new float[]{g.x + g.on.dx, g.y + g.on.dy, g.z + g.on.dz} : new float[]{g.x, g.y, g.z}; }
        if (o instanceof Thing) { Thing t = (Thing) o; return new float[]{t.x, t.y + .25f, t.z}; } if (o instanceof Beast) { Beast b = (Beast) o; return new float[]{b.x, b.y + (b.kind == Level.JELLY ? 0 : .3f), b.z}; } if (o instanceof Folk) { Folk f = (Folk) o; return new float[]{f.x, f.y + 1, f.z}; }
        if (o instanceof Level.Solid) { Level.Solid s = (Level.Solid) o; return new float[]{V.clamp(x, s.x0 + s.dx + .2f, s.x1 + s.dx - .2f), s.top() - .15f, V.clamp(z, s.z0 + s.dz + .1f, s.z1 + s.dz - .1f)}; } if (o instanceof Great.Spot) { Great.Spot s = (Great.Spot) o; return new float[]{s.x, s.y, s.z}; } return null;
    }
    /** Everything the hook could take, for aiming. */
    public List<Object> targets() { List<Object> o = new ArrayList<Object>(); if (great != null) o.addAll(great.spots); o.addAll(L.grips); if (free(home)) o.add(home); o.addAll(things); o.addAll(beasts); for (Folk f : folk) if (f.moving) o.add(f); for (Level.Solid s : L.solids) if (s.look == Level.FLOAT || kit.claw && s.look == Level.BOARDS && !s.gone) o.add(s); return o; }

    /** The line she left tied at the last safe place: from the sand it always leads back up. */
    public final Level.Grip home = new Level.Grip();
    public boolean busy() { return state == HAUL || state == CLIMB || state == SWEPT || state == DONE; }
    /** Throws the hook at something, or what she carries at it. */
    public boolean hook(Object o) {
        if (busy() || lost || won) return false; float[] p = place(o); if (p == null || !free(o)) return false;
        if (held != null) { boolean way = o instanceof Level.Grip || o instanceof Level.Solid; if (!way) { toss(p[0], p[1], p[2], o); return true; } drop(); }
        if (state == ROPE || state == TOW || state == PULL) release(false); if (!canReach(o)) { tell(NO, x, y, z, 0); return false; }
        tied = o; out = true; flight = 0; hookT = 0; latched = 0; wantGo = false; throwT = 0; hx = x; hy = y + 1.3f; hz = z; if (state == GROUND) face = (float) Math.atan2(p[0] - x, p[2] - z); tell(THROW, x, y + 1.3f, z, 0); return true;
    }
    /** Throws what she carries to a place. */
    public boolean toss(float tx, float ty, float tz, Object at) {
        if (held == null || busy()) return false; Thing t = held; held = null; t.held = false; t.thrown = true; t.t = 0; float dx = tx - x, dy = ty - y - 1.6f, dz = tz - z, d = Math.max(.5f, V.hyp(dx, dz)); if (d > 16) { dx *= 16 / d; dz *= 16 / d; d = 16; } float T = Math.max(.18f, d / 17); t.x = x; t.y = y + 1.6f; t.z = z; t.vx = dx / T; t.vz = dz / T; t.vy = dy / T + .5f * G * T; t.spin = 9; tossT = 0; face = (float) Math.atan2(dx, dz); tell(TOSS, x, y + 1.5f, z, 0); return true;
    }
    public void drop() { if (held == null) return; Thing t = held; held = null; t.held = false; t.flying = true; t.x = x + V.cos(face) * .85f; t.y = y + 1.5f; t.z = z - V.sin(face) * .85f; t.vx = V.cos(face) * 1.6f + vx * .5f; t.vz = -V.sin(face) * 1.6f + vz * .5f; t.vy = 1; if (t.man != null) t.man = null; }
    /** The finger has gone up: a long touch lets go, a short tap stays tied until the next touch. */
    public void lift() { if (tied == null) return; if (hookT < .28f && (tied instanceof Level.Grip && ((Level.Grip) tied).kind == Level.RING || tied instanceof Beast)) { latched = 1; return; } wantGo = true; }
    /** A touch on nothing: lets go of what she is tied to. */
    public boolean letGo() { if (tied == null || state != ROPE && state != TOW && state != PULL) return false; release(true); return true; }

    /** A swing left at the right moment gets over a gap that it would only just miss: much help in the first part, a little later. */
    private void carry() {
        float help = L.land == 0 ? 1.8f : 1.3f; Level.Solid to = null; for (Level.Solid q : L.solids) if (!q.gone && q.look != Level.WALL && q.z0 + q.dz > z + .5f && x > q.x0 + q.dx - .3f && x < q.x1 + q.dx + .3f && q.topAt(q.z0 + q.dz) < y + 1 && q.topAt(q.z0 + q.dz) > y - 7 && (to == null || q.z0 + q.dz < to.z0 + to.dz)) to = q;
        if (to == null) return; float h = y - to.topAt(to.z0 + to.dz), in = vy * vy + 2 * G * h; if (in < 0) return; float T = (vy + (float) Math.sqrt(in)) / G, need = (to.z0 + to.dz + .7f - z) / Math.max(.2f, T); if (need > vz && need < vz * help) vz = need;
    }
    /** How the last swing was left: 1 too early, 2 too late, 3 well. */ public int letWhy;
    /** The touch was the start of a slide: the hook stays with her. */ public void unhook() { if (state == GROUND && out && (tied instanceof Thing || tied instanceof Beast)) { tied = null; out = false; } }
    private void release(boolean jump) {
        boolean flying = state == ROPE || state == TOW; if (jump && state == ROPE) letWhy = !wantsHold() || justLate() ? 3 : wasGood || z > hz + .5f ? 2 : 1; if (flying) { state = AIR; stateT = 0; sinceGround = .3f; if (jump) { vy += 2.4f; float s = V.hyp(vx, vz); if (s > .5f && s < 6) { vx *= 6 / s; vz *= 6 / s; } } if (jump && letWhy == 3 && !(tied instanceof Beast)) { if (justLate() && lateT > 0) { vz = Math.max(vz, 4.5f); vy = Math.max(vy, 3); } carry(); } tell(LETGO, x, y, z, V.len(vx, vy, vz)); } else if (state == PULL) { state = GROUND; stateT = 0; }
        if (tied instanceof Beast && ((Beast) tied).kind == Level.RAY) ((Beast) tied).act = 0; tied = null; out = false; wantGo = false; braced = false;
    }

    // ---- one step -----------------------------------------------------------------------------------------------------
    public void step() {
        if (won || lost) { aliveT += DT; if (state == DONE || lost) return; } time += DT; stateT += DT; throwT += DT; tossT += DT; landT += DT; if (hurtT > 0) hurtT -= DT; if (helpedT > 0) helpedT -= DT; if (inked > 0) inked -= DT;
        solids(); tide(); her(); arrive(); hook(); things(); beasts(); folk(); if (great != null) { great.step(); if (great.over && !signal[0]) signal[0] = true; if (great.over && great.kind == Great.SEA && great.t > 4.6f) { won = true; state = DONE; stateT = 0; aliveT = 0; } } says();
    }
    /** Whoever comes to the lamp lights it, also from beside it; and in the last fight she does not leave the wall. */
    private void arrive() { if (great != null && great.kind == Great.SEA && z < -7.2f) z = -7.2f; if (state != GROUND || out || tied != null || great != null) return; for (Level.Grip g : L.grips) if (g.kind == Level.LAMP && !g.used && z > g.z - 1 && z < g.z + 3 && Math.abs(x - g.x) < 3.6f && Math.abs(y - g.y) < 4 && canReach(g)) { if (held != null) drop(); hook(g); return; } }
    public String speaker, words; public float wordsT; private int said;
    private void says() { if (wordsT > 0) wordsT -= DT; if (said < L.says.size() && z > (Float) L.says.get(said)[0]) { speaker = (String) L.says.get(said)[1]; words = (String) L.says.get(said)[2]; wordsT = 1.8f + words.length() * .045f; said++; } }

    private void solids() {
        for (Level.Solid s : L.solids) {
            if (s.gone) continue; if (s.shake > 0) s.shake -= DT; float ox = s.dx, oy = s.dy, oz = s.dz;
            if (s.period > 0 && s.signal < 0 || s.period > 0 && s.signal >= 0 && signal[s.signal]) { s.shut += DT; float u = ((s.shut) / s.period + s.phase) % 1f, w = u < .5f ? V.step(.06f, .44f, u) : 1 - V.step(.56f, .94f, u); s.dx = s.mx * w; s.dy = s.my * w; s.dz = s.mz * w; }
            else if (s.signal >= 0 && s.look != Level.PLATE && s.look != Level.BOARDS && s.period == 0) { boolean on = signal[s.signal]; if (on != s.open) { s.open = on; tell(DOOR, s.cx(), s.y0, s.cz(), on ? 1 : 0); } float k = s.on ? 1 : 0, len = V.len(s.mx, s.my, s.mz); s.act += DT * (on ? 1 : -1) * 3.2f / Math.max(.1f, len); s.act = V.clamp(s.act, 0, 1); k = V.step(0, 1, s.act); s.dx = s.mx * k; s.dy = s.my * k; s.dz = s.mz * k; }
            if (s.look == Level.FLOAT) floating(s); if (s.look == Level.PLATE) plate(s);
            s.vx = (s.dx - ox) / DT; s.vy = (s.dy - oy) / DT; s.vz = (s.dz - oz) / DT;
        }
    }
    private void plate(Level.Solid s) {
        boolean big = s.x1 - s.x0 > 2.5f, on = false; if (!big && state == GROUND && in(s, x, z, .1f) && y < s.top() + .5f && y > s.top() - .3f) on = true; if (!big) for (Thing t : things) if (!t.gone && !t.held && !t.coming && in(s, t.x, t.z, .1f) && t.y < s.y1 + .8f && t.y > s.y1 - .5f && Math.abs(t.vy) < 2) on = true; for (Level.Solid f : L.solids) if (f.look == Level.FLOAT && !f.gone && f.x0 + f.dx < s.x1 && f.x1 + f.dx > s.x0 && f.z0 + f.dz < s.z1 && f.z1 + f.dz > s.z0 && f.y0 + f.dy < s.y1 + .4f && f.y0 + f.dy > s.y1 - 1) on = true;
        if (on != s.on) { s.on = on; tell(PLATE_ON, s.cx(), s.y1, s.cz(), on ? 1 : 0); } if (s.signal >= 0) signal[s.signal] = on; s.dy += ((on ? -.12f : 0) - s.dy) * .3f;
    }
    private boolean in(Level.Solid s, float px, float pz, float r) { return px > s.x0 + s.dx - r && px < s.x1 + s.dx + r && pz > s.z0 + s.dz - r && pz < s.z1 + s.dz + r; }
    /** Big wooden things: too heavy to move on the sand, light when the water carries them. */
    private void floating(Level.Solid s) {
        float h = s.y1 - s.y0, bottom = s.y0 + s.dy, want = water - h * .62f; boolean afloat = water > .25f && want > restOn(s) - .02f; s.on = afloat;
        if (afloat) { s.act += (want - bottom) * 30 * DT - s.act * 5 * DT; s.dy += s.act * DT; if (s.y0 + s.dy < restOn(s)) { s.dy = restOn(s) - s.y0; s.act = 0; } }
        else { float r = restOn(s); if (bottom > r + .01f) { s.act -= G * DT; s.dy += s.act * DT; if (s.y0 + s.dy <= r) { s.dy = r - s.y0; if (s.act < -2) { tell(BUMP, s.cx(), r, s.cz(), 1); s.shake = .3f; } s.act = 0; } } else s.act = 0; }
        if (tied == s && !out && (afloat || kit.strong && state == PULL)) { float dx = x - s.cx(), dz = z - s.cz(), d = V.hyp(dx, dz), near = Math.min(s.x1 - s.x0, s.z1 - s.z0) / 2 + 1.0f; if (d > near) { float v = (afloat ? 4.2f : 1.7f) * Math.min(1, hookT); slide(s, dx / d * v * DT, dz / d * v * DT); } }
    }
    private void slide(Level.Solid s, float ax, float az) { s.dx += ax; if (hits(s)) s.dx -= ax; s.dz += az; if (hits(s)) s.dz -= az; }
    private boolean hits(Level.Solid s) { for (Level.Solid o : L.solids) if (o != s && !o.gone && o.look != Level.PLATE && s.x0 + s.dx < o.x1 + o.dx && s.x1 + s.dx > o.x0 + o.dx && s.z0 + s.dz < o.z1 + o.dz && s.z1 + s.dz > o.z0 + o.dz && s.y0 + s.dy < o.top() - .05f && s.y1 + s.dy > o.y0 + o.dy + .05f) return true; return false; }
    private float restOn(Level.Solid s) { float r = L.inHole(s.cx(), s.cz()) ? -30 : 0; for (Level.Solid o : L.solids) if (o != s && !o.gone && o.look != Level.HID && s.x0 + s.dx < o.x1 + o.dx - .02f && s.x1 + s.dx > o.x0 + o.dx + .02f && s.z0 + s.dz < o.z1 + o.dz - .02f && s.z1 + s.dz > o.z0 + o.dz + .02f && o.top() <= s.y0 + s.dy + .3f && o.top() > r) r = o.top(); return r; }

    private void tide() {
        tideT -= DT; float u;
        switch (tide) {
            case DRY: sign = 0; if (tideT <= 0) { tide = SIGNS; tideT = L.signs + kit.early; tell(SIGN, x, y, z, 0); } break;
            case SIGNS: sign = 1 - tideT / (L.signs + kit.early); if (tideT <= 0) { tide = IN; tideT = L.stay; floods++; tell(WAVE, x, y, z, 1); } break;
            case IN: sign = 1; u = L.stay - tideT; water = -1 + (L.high + 1) * V.step(0, 2.0f, u); if (tideT <= 0) { tide = OUT; tideT = 3; tell(EBB, x, y, z, 1); } break;
            default: sign = tideT / 3; water = -1 + (L.high + 1) * V.step(0, 3, tideT); if (tideT <= 0) { tide = DRY; tideT = L.dry * (L.folk > 0 || L.great > 0 || L.land == 0 ? 1 : .8f - .02f * L.land); water = -3; washUp(); }
        }
    }
    /** What the water leaves behind. */
    private void washUp() { for (Thing t : things) { if (t.resting && t.kind == Level.FIND && !t.gone) { t.resting = false; t.y = Math.max(0, floor(t.hx, t.hz, 50, 0)); } if (t.gone && t.kind != Level.FIND && t.kind != Level.HEART && t.kind != Level.MAN || !t.gone && !t.held && t.y < -5) { t.gone = false; t.thrown = t.flying = t.coming = false; t.x = t.hx; t.y = t.hy; t.z = t.hz; t.vx = t.vy = t.vz = 0; } } for (Beast b : beasts) if (b.gone && b.kind != Level.GULL && b.kind != Level.POT && b.act != 99) { b.gone = false; b.x = b.hx; b.y = b.hy; b.z = b.hz; b.mode = 0; b.t = 0; } }

    /** Brings the water at once, for stories and lessons. */
    public void call(float in) { if (tide == DRY) tideT = Math.min(tideT, in); }

    // ---- she moves ----------------------------------------------------------------------------------------------------
    private void her() {
        float sl = V.hyp(stickX, stickZ); if (sl > 1) { stickX /= sl; stickZ /= sl; sl = 1; } boolean deep = water > -2.5f && water > 0 && water > y + 1.15f && state != DONE;
        if (deep && state != SWEPT) { breath -= DT * (state == ROPE || state == PULL || state == HAUL ? .6f : 1); if (breath <= 0) { state = SWEPT; stateT = 0; tied = null; out = false; if (held != null) { held.held = false; held.gone = true; held = null; } tell(WASHED, x, y, z, 1); } } else if (!deep) breath = Math.min(kit.breath, breath + DT * 3);
        if (under != null && state == GROUND) { if (under.gone) under = null; else { x += under.vx * DT; z += under.vz * DT; if (under.vy != 0) y += under.vy * DT; } }
        switch (state) {
            case GROUND: ground(sl); break; case AIR: air(sl); break; case ROPE: swing(sl); break; case HAUL: haul(); break; case CLIMB: climb(); break; case PULL: pull(); break; case TOW: tow(); break;
            case SWEPT: x += V.sin(time * 2) * DT * 2; z -= 5 * DT; y += ((water - 1.2f) - y) * DT * 2; if (stateT > 1.5f) { washes++; if (kit.kin[5] && !birdUsed) { birdUsed = true; help("bird"); hearts++; } back("water"); } break; default:
        }
        if (state != DONE && state != SWEPT && y < Math.max(L.pit, safeY - (falling() ? 6.5f : 14))) { falls++; if (kit.kin[3] && !armUsed) { armUsed = true; help("arm"); hearts++; } back("fall"); }
    }
    private void help(String who) { helped = who; helpedT = 2.5f; }
    /** She gets up first, so that a finger still running does not send her over the same edge again. */ private float upT;
    private void back(String why) { hurt(why, 0, 0, true); upT = 1.1f; x = safeX; y = safeY + .1f; z = safeZ; vx = vy = vz = 0; state = AIR; stateT = 0; under = null; breath = kit.breath; tied = null; out = false; if (tide == IN || tide == SIGNS) hurtT = 2.5f; }
    /** Nothing below but the deep. */
    public boolean falling() { return state == AIR && vy < -5 && y < safeY - 1.2f && floor(x, z, y + .3f, .3f) < L.pit; }
    /** Something hits her. */
    public void hurt(String why, float px, float pz, boolean always) {
        if (hurtT > 0 && !always || state == DONE || won) return; hurts++; lastHurt = why; hearts -= why.equals("water") && bites() ? 2 : 1; hurtT = 1.6f; if (kit.ink) { inked = 6; hurtT = 3; tell(INK, x, y + 1, z, 1); } tell(HURT, x, y + 1, z, 1); if (!always) { if (state == ROPE || state == PULL || state == TOW) release(false); float d = Math.max(.1f, V.hyp(px, pz)); float kn = why.equals("thrown") && y > 2.6f ? 1.2f : 5; vx = px / d * kn; vz = pz / d * kn; vy = kn < 5 ? 2.5f : 4.5f; if (state != HAUL && state != CLIMB) { state = AIR; stateT = 0; sinceGround = .3f; } } if (hearts <= 0) { lost = true; aliveT = 0; }
    }
    void slip() { tell(NO, x, y, z, .7f); release(false); }
    /** From the second land on the water takes two hearts at once, but never the last one with it. */
    public boolean bites() { return L.land > 0 && L.great == 0 && hearts > 2; }
    private void move(float dx, float dz, float step) {
        float nx = x + dx, nz = z + dz; Level.Solid s = blocked(nx, y, z, .32f, 1.6f, step); if (s == null) x = nx; else { wall = s; } s = blocked(x, y, nz, .32f, 1.6f, step); if (s == null) z = nz; else { wall = s; }
        s = blocked(x, y, z, .3f, 1.6f, step); if (s != null) { float a = x - (s.x0 + s.dx - .32f), b = (s.x1 + s.dx + .32f) - x, c = z - (s.z0 + s.dz - .32f), d = (s.z1 + s.dz + .32f) - z, m = Math.min(Math.min(a, b), Math.min(c, d)); if (m < .8f) { if (m == a) x -= a; else if (m == b) x += b; else if (m == c) z -= c; else z += d; } }
    }
    private Level.Solid wall; private float edgeT;
    private void ground(float sl) {
        if (upT > 0) { upT -= DT; stickX *= 0; stickZ *= 0; sl = 0; }
        float top = held != null ? 5.4f : 6.2f, slow = water > y + .3f ? .55f : 1; if (out || tied != null) slow *= .5f; float k = 1 - (float) Math.exp(-14 * DT); vx += (stickX * top * slow - vx) * k; vz += (stickZ * top * slow - vz) * k; if (L.wind) { x += L.windX * DT * gust(); z += L.windZ * DT * gust(); }
        if (sl > .15f) face += V.turn((float) Math.atan2(stickX, stickZ) - face) * (1 - (float) Math.exp(-13 * DT)); wall = null; float ox = x, oz = z, oy = y; move(vx * DT, vz * DT, .48f); runs += V.hyp(vx, vz) * DT; vy = 0;
        float f = floor(x, z, y + .5f, .12f); Level.Solid on = onto; if (f > y - 1.7f && sl < .1f) edgeT = 0; if (f < y - 1.7f && sl < .5f && !L.wind && (sl < .15f || (edgeT += DT) < .4f) && floor(ox, oz, y + .5f, .12f) > y - .32f) { x = ox; z = oz; vx = vz = 0; f = floor(x, z, y + .5f, .12f); on = onto; } // a gentle finger stops at a high edge first, and goes over only if it keeps on
        if (f > y - .32f) { if (f < y - .02f || f > y + .02f) y += (f - y) * .45f; else y = f; under = on; sinceGround = 0; if (y > L.high + .1f || L.first > 1e8f) if (on == null ? f == 0 : on.period == 0 && on.look != Level.DOOR && on.look != Level.FLOAT && in(on, x, z, -Math.min(.7f, Math.min(on.x1 - on.x0, on.z1 - on.z0) * .3f)) || on.period == 0 && on.look != Level.FLOAT && on.look != Level.DOOR && Math.min(on.x1 - on.x0, on.z1 - on.z0) < .6f) { safeX = home.x = home.lx = x; safeY = home.ly = y; home.y = y + .12f; safeZ = home.z = home.lz = z; } }
        else {   // over an edge: she jumps if she is running, or steps off
            state = AIR; stateT = 0; under = null; float v = V.hyp(vx, vz); if (sl > .5f && v > 2.6f) { float near = ahead(vx / v, vz / v); vy = near < 2.6f ? 3.2f + near * .6f : 6.3f; float w = near < 2.6f ? Math.min(v, (near + .45f) / (2 * vy / G)) : Math.max(v, 5.9f); vx = vx / v * w; vz = vz / v * w; if (kit.feather && near > 90) vy += .9f; tell(JUMP, x, y, z, 0); } else vy = 0; if (on != null) { vx += on.vx * .5f; vz += on.vz * .5f; }
        }
        if (wall != null && sl > .4f) { float t = wall.topAt(z) - y; if (t > .4f && t < 1.75f && wall.look != Level.WALL) mount(wall, t); }
    }
    /** How far to the next thing to stand on at about this height; 99 if it is far. */
    private float ahead(float ux, float uz) { for (float q = .5f; q < 2.7f; q += .3f) if (floor(x + ux * q, z + uz * q, y + .6f, 0) > y - 1) return q; return 99; }
    float gust() { float u = (time * .22f) % 1; return u < .5f ? 0 : V.step(.5f, .6f, u) * (1 - V.step(.9f, 1, u)); }
    /** Up over an edge with both hands. */
    private void mount(Level.Solid s, float t) {
        float dx = stickX, dz = stickZ; if (V.hyp(dx, dz) < .1f) { dx = V.sin(face); dz = V.cos(face); } float ex = x < s.x0 + s.dx ? 1 : x > s.x1 + s.dx ? -1 : 0, ez = z < s.z0 + s.dz ? 1 : z > s.z1 + s.dz ? -1 : 0; if (ex != 0 && ez != 0) { if (Math.abs(dx) > Math.abs(dz)) ez = 0; else ex = 0; } if (ex == 0 && ez == 0) return; if (ex * dx + ez * dz < .2f) return; float tx = x + ex * .75f, tz = z + ez * .75f, ty = s.topAt(tz); if (blocked(tx, ty + .05f, tz, .25f, 1.5f, .1f) != null) return; climbTo(tx, ty, tz, .28f + t * .14f); face = (float) Math.atan2(ex, ez); climbOn = s;
    }
    private Level.Solid climbOn;
    private void climbTo(float tx, float ty, float tz, float secs) { state = CLIMB; stateT = 0; cx0 = x; cy0 = y; cz0 = z; cx1 = tx; cy1 = ty; cz1 = tz; climbFor = secs; vx = vy = vz = 0; if (tied != null) { tied = null; out = false; } climbOn = null; tell(GRAB, x, ty, z, 0); }
    private void climb() { if (climbOn != null) { cx0 += climbOn.vx * DT; cx1 += climbOn.vx * DT; cy0 += climbOn.vy * DT; cy1 += climbOn.vy * DT; cz0 += climbOn.vz * DT; cz1 += climbOn.vz * DT; } float u = Math.min(1, stateT / climbFor); y = cy0 + (cy1 - cy0) * V.step(0, .7f, u); float w = V.step(.45f, 1, u); x = cx0 + (cx1 - cx0) * w; z = cz0 + (cz1 - cz0) * w; if (u >= 1) { state = GROUND; stateT = 0; under = climbOn; } }
    public float climbPart() { return Math.min(1, stateT / Math.max(.01f, climbFor)); } public float climbTop() { return cy1; } public float climbX() { return cx1; } public float climbZ() { return cz1; }

    /** High places she passes over keep her line too, so that a fall never leaves her below with no way up. */
    private void leaveLine() { Level.Solid o = L.first < 1e8f && floor(x, z, y, 0) > L.high ? onto : null; if (o != null && y - o.top() < 6 && o.period == 0 && o.look != Level.FLOAT && o.look != Level.DOOR && o.look != Level.WALL && in(o, x, z, -.25f)) { home.x = home.lx = x; home.ly = o.top(); home.y = home.ly + .12f; home.z = home.lz = z; } }
    private void air(float sl) {
        leaveLine();
        sinceGround += DT; float k = 5.5f * DT; if (sl > .15f) { float wx = stickX * 6.4f - vx, wz = stickZ * 6.4f - vz, w = V.hyp(wx, wz), a = (wx * vx + wz * vz < 0 ? 17 : 9) * DT; if (w > .01f) { a = Math.min(a, w) / w; vx += wx * a; vz += wz * a; } } float v = V.hyp(vx, vz), cap = Math.max(6.4f, v - 1.2f * DT); if (v > cap) { vx *= cap / v; vz *= cap / v; } vy -= G * DT; if (kit.feather && !kit.glide && vy < -5.5f) vy += (-5.5f - vy) * 9 * DT; if (kit.glide && vy < -2.6f && sl > .3f) { vy += (-2.6f - vy) * 9 * DT; if (stateT % .5f < DT) tell(GLIDE, x, y, z, 0); } if (vy < -24) vy = -24; if (water > -2.5f && water > y + .9f) { vy += (V.clamp((water - 1.0f - y) * 3, -2, 3) - vy) * 5 * DT; vx *= 1 - 1.5f * DT; vz *= 1 - 1.5f * DT; } if (L.wind) { vx += L.windX * 2.2f * DT * gust(); vz += L.windZ * 2.2f * DT * gust(); }
        if (sl > .3f) face += V.turn((float) Math.atan2(stickX, stickZ) - face) * (1 - (float) Math.exp(-6 * DT)); wall = null; float py = y; y += vy * DT; if (vy > 0) { Level.Solid s = blocked(x, y, z, .28f, 1.65f, .3f); if (s != null && s.y0 + s.dy > py + 1.4f) { y = py; vy = 0; } } move(vx * DT, vz * DT, .25f);
        float f = floor(x, z, py + .35f, .1f); Level.Solid on = onto; if (vy <= 0 && y <= f) { landT = 0; float hard = -vy; y = f; vy = 0; state = GROUND; stateT = 0; under = on; if (on != null) on.shake = Math.max(on.shake, Math.min(.3f, hard * .02f)); tell(LAND, x, y, z, hard); if (hard > 17) { vx *= .2f; vz *= .2f; } return; }
        if (wall != null && vy < 3.5f && wall.look != Level.WALL) { float t = wall.topAt(z) - y; if (t > .2f && t < 2.15f) mount(wall, t); }
    }

    private boolean wasGood; private float lateT; private boolean justLate() { return wasGood && lateT < (L.land < 2 ? .34f : .2f) && z > hz - .2f; }
    private void swing(float sl) {
        if (stateT < .05f) wasGood = false; else if (!wantsHold()) { wasGood = true; lateT = 0; } else lateT += DT;
        leaveLine();
        float[] a = place(tied); if (a == null || !free(tied)) { release(false); return; } hx = a[0]; hy = a[1]; hz = a[2]; if (tied instanceof Level.Grip) ((Level.Grip) tied).swing = 1; vy -= G * DT; float ax = stickX, az = stickZ; if (sl < .2f) { ax = 0; az = Math.abs(vz) > .3f ? Math.signum(vz) * .8f : .8f; } if (Math.abs(stickX) < .25f) vx -= ((x - hx) * 4 + vx * 2) * DT; vx += ax * 6.0f * DT; vz += az * 6.0f * DT; if (L.wind) { vx += L.windX * 1.6f * DT * gust(); vz += L.windZ * 1.6f * DT * gust(); }
        x += vx * DT; y += vy * DT; z += vz * DT; if (rope > want) rope = Math.max(want, rope - 7 * DT); float dx = x - hx, dy = y + 1.75f - hy, dz = z - hz, d = V.len(dx, dy, dz); if (d > rope) { dx /= d; dy /= d; dz /= d; x = hx + dx * rope; y = hy + dy * rope - 1.75f; z = hz + dz * rope; float r = vx * dx + vy * dy + vz * dz; if (r > 0) { vx -= dx * r; vy -= dy * r; vz -= dz * r; } }
        float sp = V.len(vx, vy, vz); if (sp > 11.5f) { vx *= 11.5f / sp; vy *= 11.5f / sp; vz *= 11.5f / sp; } Level.Solid s = blocked(x, y, z, .3f, 1.6f, .3f); if (s != null) { wall = s; x -= vx * DT; z -= vz * DT; float t = s.topAt(z) - y; if (t < 2 && t > .2f && s.look != Level.WALL) { float ox = stickX, oz = stickZ; if (sl < .2f) { stickX = V.sin(face); stickZ = V.cos(face); } mount(s, t); stickX = ox; stickZ = oz; if (state == CLIMB) return; } vx *= -.3f; vz *= -.3f; }
        float f = floor(x, z, y + .4f, .1f); if (y < f) { y = f; if (vy < 0) vy = 0; if (stateT > .35f && hy - f < rope + .3f) { state = GROUND; release(false); state = GROUND; return; } } float h = V.hyp(vx, vz); if (h > 1.2f && (sl < .2f || true)) { float w = (float) Math.atan2(vx, vz); if (Math.abs(V.turn(w - face)) < 1.75f) face += V.turn(w - face) * 5 * DT; else if (sl > .3f) face += V.turn((float) Math.atan2(stickX, stickZ) - face) * 6 * DT; } if (wantGo) release(true);
    }
    private float want;
    private void haul() {
        float[] a = place(tied); if (a == null) { state = AIR; return; } hx = a[0]; hy = a[1]; hz = a[2]; float dx = hx - x, dy = hy - y - 1.5f, dz = hz - z, d = V.len(dx, dy, dz), v = Math.min(15, 4 + stateT * 30); vx = dx / d * v; vy = dy / d * v; vz = dz / d * v; x += vx * DT; y += vy * DT; z += vz * DT; float w = (float) Math.atan2(dx, dz); if (V.hyp(dx, dz) > .5f) face += V.turn(w - face) * 12 * DT;
        if (d < .75f || stateT > 1.6f) { float lx, ly, lz; Level.Solid s = null; if (tied instanceof Level.Grip) { Level.Grip g = (Level.Grip) tied; lx = g.lx; ly = g.ly; lz = g.lz; if (g.on != null) { lx += g.on.dx; ly += g.on.dy; lz += g.on.dz; s = g.on; } } else { s = (Level.Solid) tied; lx = V.clamp(x, s.x0 + s.dx + .4f, s.x1 + s.dx - .4f); lz = V.clamp(z, s.z0 + s.dz + .4f, s.z1 + s.dz - .4f); ly = s.top(); } climbTo(lx, ly, lz, .34f); climbOn = s; face = Math.abs(lx - cx0) + Math.abs(lz - cz0) > .2f ? (float) Math.atan2(lx - cx0, lz - cz0) : face; }
    }
    /** Feet planted, rope tight. */
    private void pull() {
        float[] a = place(tied); if (a == null || !free(tied) && !(tied instanceof Level.Grip)) { release(false); return; } hx = a[0]; hy = a[1]; hz = a[2]; vx *= .8f; vz *= .8f; float f = floor(x, z, y + .5f, .12f); if (f < y - .4f) { release(false); state = AIR; return; } y = f; under = onto; face += V.turn((float) Math.atan2(hx - x, hz - z) - face) * 10 * DT; braced = post() != null; float d = V.len(hx - x, hy - y - 1.2f, hz - z);
        if (tied instanceof Level.Grip) { Level.Grip g = (Level.Grip) tied; g.pull += DT / .8f; if (g.pull >= 1 && !g.used) { g.used = true; if (g.kind == Level.CHAIN || g.kind == Level.LADDER) { if (g.signal >= 0) signal[g.signal] = true; tell(CREAK, hx, hy, hz, 1); release(false); state = GROUND; return; } } }
        if (tied instanceof Great.Spot) great.pulled((Great.Spot) tied, DT); if (wantGo || d > kit.reach + 3 && !grand(tied)) { release(false); state = GROUND; }
        if (tied instanceof Level.Solid) { float sl = V.hyp(stickX, stickZ); if (sl > .2f) { wall = null; move(stickX * 2.6f * DT, stickZ * 2.6f * DT, .4f); vx = stickX * 2.6f; vz = stickZ * 2.6f; } }
    }
    /** The post beside her, if she stands at one. */
    void hook2() { tied = null; out = false; wantGo = false; braced = false; if (state == PULL) { state = GROUND; stateT = 0; } }
    public float[] post() { for (float[] p : L.posts) if (V.hyp(p[0] - x, p[2] - z) < 1.7f && Math.abs(p[1] - y) < 1.5f) return p; return null; }
    private void tow() {
        Beast b = (Beast) tied; if (b.gone || b.kind == Level.RAY && tide != IN || b.kind == Level.GULL && b.act > 3.2f) { release(true); return; } hx = b.x; hy = b.y; hz = b.z; float dx = b.x - x, dy = b.y - 1.9f - y, dz = b.z - z; if (b.kind == Level.RAY) dy = water + .45f - y; float k = 7 * DT; vx += (b.vx + dx * 2.2f - vx) * k; vy += (b.vy + dy * 4 - vy) * k; vz += (b.vz + dz * 2.2f - vz) * k; x += vx * DT; y += vy * DT; z += vz * DT; breath = Math.max(breath, 1); float h = V.hyp(vx, vz); if (h > 1) face += V.turn((float) Math.atan2(vx, vz) - face) * 6 * DT; if (blocked(x, y, z, .25f, 1.4f, .5f) != null) { x -= vx * DT; z -= vz * DT; Level.Solid s = blocked(x + V.sin(face) * .4f, y, z + V.cos(face) * .4f, .3f, 1.4f, .5f); if (s != null) { float t = s.topAt(z) - y; if (t < 2.6f && s.look != Level.WALL) { float ox = stickX, oz = stickZ; stickX = V.sin(face); stickZ = V.cos(face); mount(s, t); stickX = ox; stickZ = oz; if (state == CLIMB) return; } } release(false); return; } if (wantGo) release(true);
    }

    // ---- the hook -----------------------------------------------------------------------------------------------------
    private void hook() {
        for (Level.Grip g : L.grips) if (g.swing > 0) g.swing -= DT; if (tied == null) return; hookT += DT; if (!out) return; float[] p = place(tied); if (p == null || !free(tied)) { tied = null; out = false; return; }
        flight += DT * 34 / Math.max(3, V.len(p[0] - x, p[1] - y - 1.3f, p[2] - z)); float u = Math.min(1, flight); hx = x + (p[0] - x) * u; hy = y + 1.3f + (p[1] - y - 1.3f) * u + V.sin(u * Math.PI) * .5f; hz = z + (p[2] - z) * u; if (u < 1) return;
        out = false; Object o = tied; tell(CATCH_GRIP, p[0], p[1], p[2], 0);
        if (o instanceof Level.Grip) {
            Level.Grip g = (Level.Grip) o;
            if (g.kind == Level.RING) { state = ROPE; stateT = 0; float d = V.len(x - p[0], y + 1.75f - p[1], z - p[2]); rope = d; float f = floor(x, z, y + .4f, .1f); want = Math.min(d, Math.max(2.6f, Math.min(6.5f, p[1] - Math.max(f, floor(p[0], p[2], p[1], 0)) - 1.75f - .9f))); if (V.hyp(vx, vz) < 3) { float ax = p[0] - x, az = p[2] - z, h = Math.max(.2f, V.hyp(ax, az)); vx += ax / h * 3.4f; vz += az / h * 3.4f; } vy = Math.max(vy, 1.5f); }
            else if (g.kind == Level.CLEAT) { state = HAUL; stateT = 0; } else if (g.kind == Level.LAMP && behind() > 0) { tied = null; tell(NO, behind(), 0, 0, .5f); } else if (g.kind == Level.LAMP) { g.used = true; lampLit = true; won = true; state = DONE; stateT = 0; aliveT = 0; tell(LIT, g.x, g.y, g.z, 1); tied = null; } else if (g.kind == Level.BELL) { ring(g); tied = null; } else { state = state == GROUND ? PULL : state; if (state != PULL) { tied = null; return; } stateT = 0; }
        } else if (o instanceof Level.Solid) { Level.Solid s = (Level.Solid) o; if (s.look == Level.BOARDS) { s.gone = true; tied = null; tell(BREAK, s.cx(), s.y0 + 1, s.cz(), 1); if (s.signal >= 0) signal[s.signal] = true; return; } if (s.on || kit.strong && state == GROUND && under != s) { if (state == GROUND) { state = PULL; stateT = 0; } else { state = HAUL; stateT = 0; } } else { state = HAUL; stateT = 0; } }
        else if (o instanceof Thing) { Thing t = (Thing) o; t.coming = true; t.t = 0; t.resting = false; tied = null; }
        else if (o instanceof Folk) { Folk f = (Folk) o; f.carried = true; Thing t = new Thing(); t.kind = Level.MAN; t.man = f; t.x = f.x; t.y = f.y; t.z = f.z; t.coming = true; things.add(t); tied = null; }
        else if (o instanceof Beast) { hooked((Beast) o); if (kit.spark) spark((Beast) o); } else if (o instanceof Great.Spot) { if (state != GROUND) { if (great.ride((Great.Spot) o)) return; tied = null; return; } state = PULL; stateT = 0; }
    }
    /** The spark jumps from one to everything near it. */
    private void spark(Beast a) { int n = 0; for (Beast b : beasts) if (b != a && !b.gone && (b.kind == Level.CRAB || b.kind == Level.URCHIN || b.kind == Level.ANGLER || b.kind == Level.GULL && b.mode == 1) && V.len(b.x - a.x, b.y - a.y, b.z - a.z) < 6) { n++; if (b.kind == Level.ANGLER) { b.mode = 4; b.t = 0; } else if (b.kind == Level.GULL) { b.mode = 3; b.t = 0; } else { b.gone = true; tell(FLIP, b.x, b.y, b.z, 0); } tell(SPARK, b.x, b.y + .4f, b.z, 1); } if (n > 0) tell(SPARK, a.x, a.y + .4f, a.z, 1); }
    private void hooked(Beast b) {
        switch (b.kind) {
            case Level.CRAB: case Level.URCHIN: { b.gone = true; Thing t = new Thing(); t.kind = b.kind == Level.CRAB ? Level.SHELL : Level.SPIKY; t.x = b.x; t.y = b.y; t.z = b.z; t.hx = 1e6f; t.coming = true; things.add(t); tied = null; tell(FLIP, b.x, b.y, b.z, 0); break; }
            case Level.POT: if (b.mode < 2) { b.mode = 2; b.t = 0; b.kind = Level.CRAB; b.mode = 0; Thing t = new Thing(); t.kind = Level.STONE_; t.extra = 1; t.x = b.x; t.y = b.y + .5f; t.z = b.z; t.hx = 1e6f; t.coming = true; things.add(t); tell(FLIP, b.x, b.y, b.z, 1); } tied = null; break;
            case Level.EEL: b.mode = 3; b.t = 0; b.act = 99; tied = null; tell(FLIP, b.x, b.y, b.z, 1); break;
            case Level.JELLY: b.mode = 1; b.t = 0; tied = b; state = state == GROUND ? PULL : state; if (state != PULL) tied = null; break;
            default: state = TOW; stateT = 0; b.act = .01f; b.mode = 2; tell(FLIP, b.x, b.y, b.z, 1);
        }
    }

    // ---- light things -------------------------------------------------------------------------------------------------
    private void things() {
        if (held != null) { held.x = x + V.sin(face) * .2f; held.y = y + 1.75f; held.z = z + V.cos(face) * .2f; }
        for (int i = 0; i < things.size(); i++) {
            Thing t = things.get(i); if (t.kind <= Level.SPIKY && t.hx < 1e5f && !t.held && !t.coming && (t.gone || t.y < t.hy - 2 || V.hyp(t.x - t.hx, t.z - t.hz) > 14)) { t.back += DT; if (t.back > 7) { t.back = 0; t.gone = t.thrown = t.flying = false; t.x = t.hx; t.y = t.hy + 2; t.z = t.hz; t.vx = t.vy = t.vz = 0; } } else t.back = 0; if (t.gone || t.held) continue; t.t += DT; t.turn += t.spin * DT; if (t.kind == Level.MAN && t.man == null && !t.coming && water > t.y + .5f) { t.gone = true; taken.add(t.extra); tell(LOST, t.x, t.y, t.z, 2); continue; } if (t.kind == Level.FIND && t.resting && state != SWEPT && V.len(t.x - x, (t.y - y - .5f) * .8f, t.z - z) < 1) { got(t); continue; } if (t.resting) continue;
            if (t.coming) { float dx = x - t.x, dy = y + (t.kind == Level.MAN ? 1.3f : 2.0f) - t.y, dz = z - t.z, d = V.len(dx, dy, dz), v = Math.min(22, 6 + t.t * 50); if (d < Math.max(.5f, v * DT)) { t.coming = false; got(t); } else { t.x += dx / d * v * DT; t.y += dy / d * v * DT + V.sin(Math.min(1, t.t * 3) * Math.PI) * .03f; t.z += dz / d * v * DT; t.spin = 6; } if (t.man != null) { t.man.x = t.x; t.man.y = t.y - 1; t.man.z = t.z; } continue; }
            boolean wet = water > t.y + .1f; float ox = t.x, oy = t.y, oz = t.z; if (wet && !t.thrown) { t.vy += ((water - .15f - t.y) * 6 - t.vy) * 4 * DT; t.vx *= 1 - DT; t.vz *= 1 - DT; if (t.kind == Level.STONE_ || t.kind == Level.SPIKY) t.vy = -.2f; } else t.vy -= G * DT;
            t.x += t.vx * DT; t.y += t.vy * DT; t.z += t.vz * DT; if (t.thrown && strike(t)) continue; if (t.flying && t.extra == 7) { if (V.len(t.x - x, t.y - y - .8f, t.z - z) < .85f) { hurt("thrown", t.vx, t.vz, false); t.flying = false; t.extra = 0; t.vx *= -.2f; t.vz *= -.2f; } } Level.Solid s = blocked(t.x, t.y, t.z, .15f, .4f, .12f);
            if (s != null) { if (t.thrown && s.look == Level.BOARDS && t.kind != Level.FIND) { s.gone = true; tell(BREAK, s.cx(), s.y0 + 1, s.cz(), 1); t.vx *= .4f; t.vz *= .4f; if (s.signal >= 0) signal[s.signal] = true; } else { t.x = ox; t.z = oz; t.vx *= -.25f; t.vz *= -.25f; if (t.thrown) tell(BUMP, t.x, t.y, t.z, .5f); } t.thrown = false; }
            float f = floor(t.x, t.z, Math.max(oy, t.y) + .3f, .05f); if (t.y <= f) { t.y = f; if (t.vy < -3 || t.thrown) { tell(BUMP, t.x, t.y, t.z, .4f); t.vy *= -.22f; t.vx *= .25f; t.vz *= .25f; if (t.extra == 7) { t.extra = 0; t.flying = false; } } else t.vy = 0; t.vx *= .7f; t.vz *= .7f; t.spin *= .8f; if (t.thrown && (t.kind == Level.SHELL || t.kind == Level.SPIKY)) { t.gone = true; tell(BREAK, t.x, t.y, t.z, .4f); } t.thrown = false; if (onto != null) { if (onto.look == Level.PLATE) t.vx = t.vz = 0; t.x += onto.vx * DT; t.y += onto.vy * DT; t.z += onto.vz * DT; } }
            if ((t.kind <= Level.SPIKY || t.kind == Level.SHELL || t.kind == Level.BUOY) && !t.thrown && !(t.y <= f && onto != null && onto.look == Level.PLATE) && t.y < y + 1.7f && t.y + .8f > y) { // she shoves what stands in her way aside
                float dx = t.x - x, dz = t.z - z, d = V.hyp(dx, dz); if (d < .68f) { if (d < .05f) { dx = V.cos(face); dz = -V.sin(face); d = 1; } float side = dx * V.cos(face) - dz * V.sin(face) < 0 ? -1 : 1, k = Math.min(.68f - Math.min(d, .68f) + .02f, 7 * DT), px = dx / d + side * V.cos(face), pz = dz / d - side * V.sin(face), l = Math.max(.2f, V.hyp(px, pz)), nx = t.x + px / l * k, nz = t.z + pz / l * k; if (blocked(nx, t.y, nz, .15f, .4f, .12f) == null && floor(nx, nz, t.y + .3f, .05f) > t.y - .5f) { t.x = nx; t.z = nz; } }
            }
            if (t.y < L.pit - 6) { t.gone = true; }
            if (t.kind == Level.HEART && V.len(t.x - x, t.y - y - .8f, t.z - z) < 1.1f || t.kind == Level.FIND && V.len(t.x - x, t.y - y - .6f, t.z - z) < 1) got(t);
        }
    }
    private void got(Thing t) {
        if (t.kind == Level.FIND) { t.gone = true; found++; tell(FOUND, x, y + 1.4f, z, 1); return; } if (t.kind == Level.HEART) { t.gone = true; hearts = Math.min(kit.hearts, hearts + 1); tell(HEAL, x, y + 1, z, 1); return; }
        if (t.kind == Level.MAN && t.man == null) { t.gone = true; saved.add(t.extra); tell(SAVED, x, y + 1, z, 2); return; } if (t.man != null) { Folk f = t.man; t.gone = true; f.carried = false; f.x = x + .6f; f.y = y; f.z = z + .3f; if (y > L.high || tide == DRY) { f.moving = f.at < f.to && y <= L.high; if (y > L.high) { f.at = nearRefuge(); f.to = f.at; f.moving = false; } } tell(SAVED, x, y + 1, z, 1); return; }
        if (held != null) drop(); held = t; t.held = true; t.spin = 0; tell(GRAB, x, y + 1.4f, z, 0);
    }
    private int nearRefuge() { int b = 0; float d = 1e9f; for (int i = 0; i < L.refuge.size(); i++) { float[] r = L.refuge.get(i); float q = V.hyp(r[0] - x, r[2] - z); if (q < d) { d = q; b = i; } } return b; }
    /** Does a thrown thing hit something alive, a bell or a chain? */
    private boolean strike(Thing t) {
        for (Beast b : beasts) if (!b.gone && b.kind != Level.JELLY && b.kind != Level.RAY && V.len(b.x - t.x, b.y + .4f - t.y, b.z - t.z) < (b.kind == Level.ANGLER ? 1.4f : .95f)) { if (b.kind == Level.POT) { tell(BUMP, t.x, t.y, t.z, 1); t.vx *= -.4f; t.vz *= -.4f; t.thrown = false; b.mode = 0; b.t = 0; b.vx = t.vx; return false; } if (b.kind == Level.ANGLER) { b.mode = 4; b.t = 0; } else { b.gone = true; } tell(BREAK, b.x, b.y, b.z, .7f); if (t.kind == Level.SHELL || t.kind == Level.SPIKY) t.gone = true; t.thrown = false; t.vx *= .3f; t.vz *= .3f; return t.gone; }
        for (Level.Grip g : L.grips) if (g.kind == Level.BELL && V.len(g.x - t.x, g.y - t.y, g.z - t.z) < .9f) { ring(g); t.thrown = false; } if (great != null && great.hitBy(t)) { t.gone = true; t.thrown = false; return true; } return false;
    }

    // ---- creatures ----------------------------------------------------------------------------------------------------
    /** Crabs take turns: only one opens its claws at a time, and never one that she has already run past. */ private float snapAt;
    private void beasts() {
        float cm = (kit.calm ? .62f : 1) * pace; for (Beast b : beasts) {
            if (b.gone) continue; b.t += DT; float dx = x - b.x, dy = y - b.y, dz = z - b.z, d = V.hyp(dx, dz); if (inked > 0 && b.kind != Level.JELLY) d = Math.max(d, 30); float ox = b.x, oy = b.y, oz = b.z; boolean wet = water > b.y + .5f;
            switch (b.kind) {
                case Level.CRAB: case Level.POT: {
                    if (wet) { b.mode = 0; break; } Folk prey = null; float pd = 1e9f; if (!folk.isEmpty() && !kit.kin[1]) for (Folk f : folk) if (f.moving && !f.lost && !f.carried) { float q = V.hyp(f.x - b.x, f.z - b.z); if (q < pd && q < 7) { pd = q; prey = f; } } if (prey != null && pd < d) { dx = prey.x - b.x; dz = prey.z - b.z; dy = prey.y - b.y; d = pd; }
                    if (b.mode == 0) { float r = b.p.a > 0 ? b.p.a : 6; if (d < r && Math.abs(dy) < 1.6f) { b.face += V.turn((float) Math.atan2(dx, dz) - b.face) * 5 * DT; float v = (b.kind == Level.POT ? 1.6f : 2.7f) * cm; if (d > 1.25f) step(b, dx / d * v, dz / d * v); if (d < 1.7f && b.t > .5f && time > snapAt && (prey != null || z - b.z < 1.6f)) { b.mode = 1; b.t = 0; snapAt = time + 1.5f; } } else { float hx = b.hx - b.x, hz = b.hz - b.z, h = V.hyp(hx, hz); if (h > .4f) { step(b, hx / h * 1.4f, hz / h * 1.4f); b.face += V.turn((float) Math.atan2(hx, hz) - b.face) * 4 * DT; } } }
                    else if (b.mode == 1) { if (b.t > .74f / cm) { b.mode = 2; b.t = 0; tell(SNAP, b.x, b.y, b.z, 1); if (prey != null && pd < 1.9f) { prey.fear = 1; prey.wait = 1.2f; } else if (d < 1.95f && Math.abs(dy) < 1.4f) hurt("crab", dx, dz, false); } } else if (b.t > 1.1f) { b.mode = 0; b.t = 0; } break; }
                case Level.EEL: {     // lives in a hole at home; a, looks along it; comes out in a steady beat
                    float per = (b.p.period > 0 ? b.p.period : 3.2f) + (kit.kin[2] ? 1.3f : 0), u; if (b.mode == 3) { b.y += 5 * DT; b.x += V.sin(b.face) * 6 * DT; b.z += V.cos(b.face) * 6 * DT; if (b.t > .8f) b.gone = true; break; } u = (time + b.p.phase) % per; float reach = b.p.b > 0 ? b.p.b : 3.2f, e = u < .7f ? 0 : u < .95f ? V.step(.7f, .95f, u) : u < 1.9f ? 1 : 1 - V.step(1.9f, 2.4f, u); boolean was = b.mode == 1; b.mode = e > .5f ? 1 : 0; if (b.mode == 1 && !was) tell(SNAP, b.x, b.y, b.z, .7f); b.act = e; b.size = u < .7f && u > .1f ? 1 : 0; b.x = b.hx + V.sin(b.face) * reach * e; b.y = b.hy + .2f * V.sin(time * 9) * e; b.z = b.hz + V.cos(b.face) * reach * e;
                    if (e > .3f) for (float q = 0; q <= 1; q += .25f) { float ex = b.hx + (b.x - b.hx) * q, ez = b.hz + (b.z - b.hz) * q; if (V.hyp(ex - x, ez - z) < .75f && y < b.y + .6f && y + 1.6f > b.y - .3f) { hurt("eel", x - ex + V.sin(b.face), z - ez + V.cos(b.face), false); break; } } break; }
                case Level.URCHIN: if (V.len(dx, dy, dz) < .85f) hurt("urchin", dx, dz, false); break;
                case Level.JELLY: {
                    b.y = b.hy + .25f * V.sin(time * 1.6f + b.p.phase); if (b.mode == 1) { if (tied == b && state == PULL && d > 1.8f) { b.hx += dx / d * 3 * DT; b.hz += dz / d * 3 * DT; b.x = b.hx; b.z = b.hz; } else if (tied != b) b.mode = 0; } if (b.act > 0) b.act -= DT; float top = b.y + .55f; if (d < 1.25f && y < top + .25f && y > top - .9f && (state == AIR || state == GROUND) && vy <= .5f && y > b.y - .3f) { y = top; vy = 11.2f; state = AIR; stateT = 0; under = null; b.act = .4f; tell(BOUNCE, b.x, b.y, b.z, 1); } break; }
                case Level.GULL: gull(b, d, dx, dy, dz, cm); break;
                case Level.RAY: { float per = b.p.period, u = tide == IN ? (L.stay - tideT) / L.stay : 0; if (tide != IN) { b.mode = 0; break; } float k = ((time * .001f) + u * L.stay / per + b.p.phase) % 1; b.x = b.hx + b.p.a * k; b.z = b.hz + b.p.c * k; b.y = water - .55f + .15f * V.sin(time * 2); b.face = (float) Math.atan2(b.p.a, b.p.c); break; }
                case Level.ANGLER: angler(b, d, dx, dy, dz); break; default:
            }
            b.vx = (b.x - ox) / DT; b.vy = (b.y - oy) / DT; b.vz = (b.z - oz) / DT; if (Math.abs(b.vx) > 40 || Math.abs(b.vz) > 40) b.vx = b.vz = b.vy = 0;
        }
    }
    private void step(Beast b, float ax, float az) { float nx = b.x + ax * DT, nz = b.z + az * DT, f = floor(nx, nz, b.y + .4f, 0); if (Math.abs(f - b.y) < .45f && blocked(nx, b.y, nz, .35f, .6f, .4f) == null) { b.x = nx; b.z = nz; b.y = f; } }
    /** A big bird: circles over its home, dives when she stands in the open; hooked, it carries her up and ahead. */
    private void gull(Beast b, float d, float dx, float dy, float dz, float cm) {
        if (b.mode == 2) { b.act += DT; float w = (float) Math.atan2(b.p.a, b.p.c), up = b.p.b > 0 ? b.p.b : 2.6f; float v = b.act < .3f ? 2 : 6; b.x += V.sin(w) * v * DT; b.z += V.cos(w) * v * DT; b.y += up * DT * (b.act < 2.6f ? 1 : -.4f); b.face = w; if (tied != b) { b.mode = 3; b.t = 0; } return; }
        if (b.mode == 3) { float hx = b.hx - b.x, hy = b.hy - b.y, hz = b.hz - b.z, h = V.len(hx, hy, hz); if (h < 1 || b.t > 8) { b.mode = 0; b.t = 0; b.act = 0; return; } b.x += hx / h * 9 * DT; b.y += hy / h * 9 * DT; b.z += hz / h * 9 * DT; b.face = (float) Math.atan2(hx, hz); return; }
        if (b.mode == 0) { float a = time * .9f + b.p.phase; b.x = b.hx + V.cos(a) * 2.6f; b.z = b.hz + V.sin(a) * 2.6f; b.y = b.hy + .4f * V.sin(a * 2); b.face = -a; if (b.t > 3.5f / cm && d < 11 && b.p.extra == 0 && hurtT <= 0 && state != TOW) { b.mode = 1; b.t = 0; b.vx = x; b.vz = z; tell(SNAP, b.x, b.y, b.z, .3f); } return; }
        if (b.t < .7f) { b.face = (float) Math.atan2(dx, dz); aimX = x; aimZ = z; aimY = y + .9f; b.act = b.t; return; } float ax = x - b.x, ay = y + .9f - b.y, az = z - b.z, q = V.len(ax, ay, az); float v = 9 * cm; if (b.t < 1.7f) { b.x += ax / q * v * DT; b.y += ay / q * v * DT; b.z += az / q * v * DT; if (q < 1) { hurt("bird", ax, az, false); b.mode = 3; b.t = 0; } } else { b.mode = 3; b.t = 0; }
    }
    /** Hidden in ink for so long. */ public float inked;
    private float aimX, aimY, aimZ;
    /** Sits in the dark behind a light that looks like a lantern. Too close, and it bites; hit, it shuts its mouth for a while. */
    private void angler(Beast b, float d, float dx, float dy, float dz) { if (b.mode == 4) { if (b.t > 6) { b.mode = 0; b.t = 0; } return; } if (b.mode == 0 && d < (kit.light ? 2.2f : 3.4f) && Math.abs(dy) < 2.5f) { b.mode = 1; b.t = 0; } if (b.mode == 1) { b.face += V.turn((float) Math.atan2(dx, dz) - b.face) * 6 * DT; if (b.t > .55f) { b.mode = 2; b.t = 0; tell(SNAP, b.x, b.y, b.z, 1.5f); if (d < 3.1f && Math.abs(dy) < 2.2f) hurt("jaws", dx, dz, false); } } if (b.mode == 2 && b.t > 1) { b.mode = 0; b.t = 0; } }

    // ---- people who follow --------------------------------------------------------------------------------------------
    /** How many the last bell set going. */ public int called;
    /** How many are not over yet. */
    public int behind() { int n = 0, last = L.refuge.size() - 1; for (Folk f : folk) if (!f.lost && f.at < last) n++; return n; }
    /** The bell calls everybody up to it, all who are left. They go one refuge at a time and wait there if water is near. */
    private void ring(Level.Grip g) {
        g.swing = 1.5f; int r = g.signal; int n = 0; for (Folk f : folk) if (!f.lost && !f.safe && f.at < r) { f.goal = r; if (!f.moving) { f.to = f.at + 1; f.moving = true; f.wait = n++ * Math.min(.35f, 3.2f / L.folk); } } called = n; tell(BELL, g.x, g.y, g.z, 1);
    }
    private void folk() {
        if (folk.isEmpty()) return; int safe = 0, gone = 0, last = L.refuge.size() - 1; for (Folk f : folk) {
            if (f.lost) { gone++; continue; } if (f.carried) continue; if (f.fear > 0) f.fear -= DT * .5f; float[] a = L.refuge.get(f.at), b = L.refuge.get(Math.min(last, f.to));
            if (!f.moving) { f.safe = f.at == last; if (f.safe) safe++; float hx = b[0] + (f.id % 4 - 1.5f) * .9f, hz = b[2] + (f.id / 4) * .9f - .8f; go(f, hx, hz, 2, b[1]); f.y += (floorFor(f) - f.y) * .2f; continue; }
            if (f.wait > 0) { f.wait -= DT; f.vx = f.vz = 0; } else { float sp = f.speed * (sign > .3f ? 1.25f : 1); go(f, b[0], b[2], sp, 0); } float t = floorFor(f); f.y += V.clamp(t - f.y, -9 * DT, 4.5f * DT); if (V.hyp(b[0] - f.x, b[2] - f.z) < 1.6f && f.y > b[1] - .3f) { f.at = f.to; f.moving = f.goal > f.at && tide == DRY && tideT > V.hyp(L.refuge.get(f.at + 1)[0] - f.x, L.refuge.get(f.at + 1)[2] - f.z) / 3.3f + 3.5f; if (f.moving) f.to = f.at + 1; tell(SAVED, f.x, f.y, f.z, .5f); }
            if (water > f.y + 1.1f) { f.phase += DT * 3; f.fear = 1; f.wait = .1f; f.z -= DT * 1.5f; f.drown += DT; if (f.drown > 3.2f) { f.lost = true; f.moving = false; tell(LOST, f.x, f.y, f.z, 1); } } else f.drown = 0;
        }
        folkSafe = safe; folkLost = gone;
    }
    private float floorFor(Folk f) { return Math.max(0, floor(f.x, f.z, f.y + 1.2f, .1f)); }
    private void go(Folk f, float tx, float tz, float sp, float ty) { float dx = tx - f.x, dz = tz - f.z, d = V.hyp(dx, dz); if (d < .12f) { f.vx = f.vz = 0; f.face += V.turn(-f.face) * 2 * DT; return; } sp = Math.min(sp, d * 4); f.vx = dx / d * sp; f.vz = dz / d * sp; f.x += f.vx * DT; f.z += f.vz * DT; f.face += V.turn((float) Math.atan2(dx, dz) - f.face) * 8 * DT; }
}
