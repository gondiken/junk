package nail.desktop;
import nail.game.*; import nail.sim.*; import java.util.*;
/** Players made of rules: LAZY runs at the nearest rust, WILD goes anywhere, PLAN gathers, sweeps and closes rings. sloppy: how far off it aims, how seldom it thinks. */
final class Bot {
    static final int LAZY = 0, WILD = 1, PLAN = 2, ONE = 3; final int kind; final float sloppy; final Random r; float think; int holder = Who.SHOE;
    Bot(int kind, float sloppy, long seed) { this.kind = kind; this.sloppy = sloppy; r = new Random(seed); }
    float off() { return (float) r.nextGaussian() * sloppy; }
    void act(Battle b, float dt) {
        if (b.holds()) { b.hush(); return; } think -= dt; if (think > 0) return; think = 0.5f + sloppy * 1.2f; Field f = b.f; List<Pole> me = new ArrayList<Pole>(); for (Pole p : f.poles) if (p.captain() && p.side == 0 && !p.fixed) me.add(p); if (me.isEmpty()) return;
        if (b.level.name.equals("The bridge") && kind != WILD) { bridge(b, me); return; }
        if (kind == WILD) { Pole p = me.get(r.nextInt(me.size())); f.mind.go(p, 1 + 8 * r.nextFloat(), 1 + (f.h - 2) * r.nextFloat()); if (r.nextInt(6) == 0) b.trick(p.who); return; }
        if (kind == ONE && sloppy > 0.05f && b.clock < 1) think = 0.5f; if (kind == LAZY || kind == ONE) { for (Pole p : me) { float[] t = nearest(f, p.x, p.y); if (t == null) t = goal(b, p); if (t != null) f.mind.go(p, t[0] + off(), t[1] + off()); if (kind == LAZY && r.nextInt(8) == 0) b.trick(p.who); if (kind == ONE) break; } if (b.level.name.equals("The stove")) spots(b, me); return; }
        if (sloppy < 0.25f) { plan(b, me); return; }
        // One finger: of all it would like to do, one order at a time.
        think = 1.3f; float[][] was = new float[me.size()][]; for (int i = 0; i < was.length; i++) was[i] = way(me.get(i)); plan(b, me); int best = -1; float most = 0.3f;
        for (int i = 0; i < was.length; i++) { Pole p = me.get(i); float[] w = was[i]; float ex = p.busy() ? p.px[p.path - 1] : p.x, ey = p.busy() ? p.py[p.path - 1] : p.y, d = Field.dist(ex, ey, w[0], w[1]); if (d > most) { most = d; best = i; } }
        for (int i = 0; i < was.length; i++) if (i != best) { Pole p = me.get(i); p.stop(); for (int k = 2; k < was[i].length; k += 2) p.add(was[i][k], was[i][k + 1]); }
    }
    private static float[] way(Pole p) { int k = p.path - p.at; float[] w = new float[2 + 2 * Math.max(0, k)]; w[0] = p.busy() ? p.px[p.path - 1] : p.x; w[1] = p.busy() ? p.py[p.path - 1] : p.y; for (int i = 0; i < k; i++) { w[2 + 2 * i] = p.px[p.at + i]; w[3 + 2 * i] = p.py[p.at + i]; } return w; }
    boolean onto; 
    /** Clean the near side together, then one on the pedal and the rest across. */
    void bridge(Battle b, List<Pole> me) {
        Field f = b.f; Pole t = null; boolean all = true; for (Pole p : me) if (p.who != holder && p.y > 7) all = false;
        if (all) { List<Pole> go = new ArrayList<Pole>(); for (Pole p : me) if (p.who != holder) go.add(p); for (Pole p : f.poles) if (p.kind == Pole.NEST && p.y < 8 && (t == null || p.x < t.x)) t = p; if (t != null) { form(f, go, t.x, t.y, 1.5f); return; } }
        for (Pole p : f.poles) if (p.kind == Pole.NEST && p.y > 8 && (t == null || p.y > t.y)) t = p;
        if (t != null && b.clock < 100) { form(f, me, t.x, t.y, 1.5f); return; }
        for (Pole p : me) { if (p.who == holder) f.mind.go(p, 1.9f, 17.2f); else if (p.y > 7) { p.stop(); if (p.y > 15) p.add(5, 15.6f); p.add(5, 6.4f); p.add(3.2f + p.who * 1.2f, 4.6f); } }
    }
    /** One holds a pedal, the others clean behind the bars it opens. */
    boolean traps(Battle b, List<Pole> me) {
        if (!b.level.name.equals("The mousetraps")) return false; Field f = b.f; float[][] ped = {{2, 17.0f}, {8, 10.4f}, {2, 4.4f}}; float[] low = {14.4f, 8.2f, 0};
        int room = 3; for (int i = 2; i >= 0; i--) for (Pole p : f.poles) if (p.kind == Pole.NEST && p.y > low[i] && (i == 0 || p.y < low[i - 1])) room = i; if (room == 3) return false;
        int back = 0; for (Pole p : me) if (p.y > low[room]) back++; Pole t = null; for (Pole p : f.poles) if (p.kind == Pole.NEST && p.y > low[room] && (t == null || Field.dist(p, me.get(0)) < Field.dist(t, me.get(0)))) t = p;
        if (room == 0) { form(f, me, t.x, t.y, 1.5f); return true; }
        // Those behind: one on the pedal, the rest through; the last comes when the next pedal is held.
        float door = room == 1 ? 13.6f : 7.4f, dx = room == 1 ? 7.5f : 2.5f; List<Pole> in = new ArrayList<Pole>(), out = new ArrayList<Pole>(); for (Pole p : me) (p.y < door ? in : out).add(p);
        Pole near = null; for (Pole p : out) if (near == null || Field.dist(p.x, p.y, ped[room - 1][0], ped[room - 1][1]) + (room == 2 && p.y > 13.6f ? 50 : 0) < Field.dist(near.x, near.y, ped[room - 1][0], ped[room - 1][1]) + (room == 2 && near.y > 13.6f ? 50 : 0)) near = p;
        for (Pole p : out) { if (p == near && in.size() < me.size() - 1) f.mind.go(p, ped[room - 1][0], ped[room - 1][1]); else { p.stop(); if (Math.abs(p.x - dx) > 1.5f && p.y > door + 1.6f) p.add(dx, door + 1.6f); p.add(dx, door - 1.6f); } }
        if (in.size() >= me.size() - 1 || in.size() == me.size()) form(f, in, t.x, t.y, 1.5f); else if (!in.isEmpty()) form(f, in, t.x, t.y, 1.5f); return true;
    }
    /** Where tins or time have to be held: a ring around the tin that is in most danger. */
    boolean defend(Battle b, List<Pole> me, int all, float cx, float cy) {
        String g = b.goal; if (!g.startsWith("Save") && !g.startsWith("Hold the") && !g.startsWith("Keep") && !g.startsWith("Stand tog") && !g.startsWith("Hold out")) return false; Field f = b.f;
        Pole t = null; int most = -1; float ax = 0, ay = 0; int k = 0; for (Pole p : f.poles) if (p.kind == Pole.TIN && p.side == 0) { ax += p.x; ay += p.y; k++; int n = f.near(p.x, p.y, 3.2f, 1); if (n > most) { most = n; t = p; } } if (t == null) return false; ax /= k; ay /= k;
        Pole roll = null; for (Pole p : f.poles) if ((p.kind == Pole.LUMP || p.kind == Pole.HOPPER || p.kind == Pole.MAGNET && p.side == 1) && Field.dist(p, t) < 7 && (roll == null || Field.dist(p, t) < Field.dist(roll, t))) roll = p; if (roll != null) { form(f, me, roll.x + roll.vx * 0.5f, roll.y + roll.vy * 0.5f, 1.5f); return true; }
        if (most < 4) { if (b.nests() > 0 && all > 20 * me.size()) return false; form(f, me, ax, ay, 1.8f); return true; }
        // Let them in, then shut.
        int at = f.near(t.x, t.y, 1.3f, 1), round = f.near(t.x, t.y, 4.0f, 1); if (trap && me.size() > 2) { if (at < 9 && round > 12 && !shut) { form(f, me, t.x, t.y, 2.9f); return true; } shut = at > 1; form(f, me, t.x, t.y, 1.75f); return true; }
        form(f, me, t.x, t.y, 1.4f); return true;
    }
    boolean trap = !Boolean.getBoolean("notrap"), shut;
    /** Captains and tacks on a line from floor to shelf. */
    boolean climb(Battle b, List<Pole> me) {
        Field f = b.f; if (!b.level.name.equals("The long chain") || b.nests() > 1) return false; float[] y = {18.2f, 15.0f, 11.8f, 8.6f, 5.6f}; List<Float> open = new ArrayList<Float>(); for (float v : y) { boolean has = false; for (Pole p : f.poles) if (p.kind == Pole.TACK && Field.dist(p.x, p.y, 5, v) < 0.6f) has = true; if (!has) open.add(v); }
        for (Pole p : me) if (p.who == Who.NAIL && open.size() > me.size() - 1 && f.canTrick(p) && open.size() > 0 && Field.dist(p.x, p.y, 5, open.get(0)) < 0.35f) { b.trick(0); return true; }
        int i = 0; for (Pole p : me) { if (p.who == Who.NAIL) { if (open.size() > 0) p.go(5, open.get(0)); i = 1; } else if (i < open.size()) p.go(5, open.get(i++)); } return true;
    }
    boolean spots(Battle b, List<Pole> me) { if (!b.goal.startsWith("Stand") && !b.goal.startsWith("Hold them")) return false; int i = 0; for (Pole p : me) if (i < 3) { float[] q = b.spots.get(i++); p.go(q[0], q[1]); } return true; }
    static float[] nearest(Field f, float x, float y) { float[] b = null; float bd = 1e9f; for (int i = 0; i < f.n; i++) if (f.side[i] == 1) { float d = Field.dist(x, y, f.x[i], f.y[i]); if (d < bd) { bd = d; b = new float[]{f.x[i], f.y[i]}; } } for (Pole p : f.poles) if (p.side == 1) { float d = Field.dist(x, y, p.x, p.y); if (d < bd) { bd = d; b = new float[]{p.x, p.y}; } } return b; }
    static float[] goal(Battle b, Pole p) { for (int i = 0; i < b.f.n; i++) if (b.f.side[i] == 2) return new float[]{b.f.x[i], b.f.y[i]}; return new float[]{5, 8}; }
    void plan(Battle b, List<Pole> me) {
        Field f = b.f; float cx = 0, cy = 0; int all = 0; for (Pole p : me) { cx += p.x; cy += p.y; all += p.count + p.lent / 2; } cx /= me.size(); cy /= me.size();
        // The thickest free rust that is near.
        float bx = 0, by = 0; int most = 5; for (int i = 0; i < f.n; i += 3) if (f.side[i] == 1 && f.home[i] < 0 && f.link[i] < 0 && Field.dist(f.x[i], f.y[i], cx, cy) < 7) { int k = f.near(f.x[i], f.y[i], 1.2f, 1); if (k > most) { most = k; bx = f.x[i]; by = f.y[i]; } }
        int danger = 0; for (int i = 0; i < f.n; i++) if (f.side[i] == 1 && Field.dist(f.x[i], f.y[i], cx, cy) < 4) danger++;
        if (b.level.name.equals("The stove") && all > 40 && spots(b, me)) return;
        Pole key = b.mine(Who.KEY), lock = f.captain(Who.LOCK); if (b.level.name.equals("The gate") && key != null && lock != null && lock.side == 1) { if (f.count(Pole.TACK, 1) > 0) { Pole t = null; for (Pole q : f.poles) if (q.kind == Pole.TACK && q.side == 1 && (t == null || Math.abs(q.x - 5) < Math.abs(t.x - 5))) t = q; if (t != null && Field.dist(key, lock) > 3.1f) { for (Pole p : me) p.go(t.x + off() + (p.who - 1) * 0.5f, t.y + 0.9f); return; } } key.go(lock.x, lock.y + 1.5f); return; }
        if (climb(b, me) || traps(b, me) || defend(b, me, all, cx, cy)) return;
        if (most > 5) { form(f, me, bx, by, 1.6f); }
        else {
            // Loose iron and tins when weak, else the nearest nest or captain.
            Pole t = null; float bd = 1e9f; boolean weak = all < 26 * me.size();
            for (Pole p : f.poles) { if (p.side == 1 && (p.kind == Pole.HOPPER || p.kind == Pole.MAGNET || p.kind == Pole.LUMP) && Field.dist(p.x, p.y, cx, cy) < 5) { t = p; bd = -9; continue; } boolean want = weak ? p.kind == Pole.TIN && (p.side == 2 || p.side == 0 && p.count > 12) : p.side == 1 && (p.kind == Pole.NEST || p.captain()); if (want) { float d = Field.dist(p.x, p.y, cx, cy) - (p.captain() ? 1 : 0); if (d < bd) { bd = d; t = p; } } }
            if (t == null) for (Pole p : f.poles) if (p.side == 1 && p.kind != Pole.TACK) { float d = Field.dist(p.x, p.y, cx, cy); if (d < bd) { bd = d; t = p; } }
            if (t == null) { float[] q = nearest(f, cx, cy); if (q != null) form(f, me, q[0], q[1], 1.5f); else for (Pole p : me) { float[] g = goal(b, p); f.mind.go(p, g[0], g[1]); } return; }
            if (t.side != 1) { int i = 0; for (Pole p : me) f.mind.go(p, t.x + (i++ - 1) * 1.0f, t.y + 1.1f); return; }
            form(f, me, t.x, t.y, 1.75f);
        }
        for (Pole p : me) { int n = f.near(p.x, p.y, 2.2f, 1); if (n > 14 && p.who != Who.NAIL && r.nextInt(3) == 0) b.trick(p.who); if (p.count + p.lent / 2 < 7) { Pole t = null; float bd = 1e9f; for (Pole q : f.poles) if (q.kind == Pole.TIN && q.side == 0) { float d = Field.dist(p, q); if (d < bd) { bd = d; t = q; } } if (t != null) f.mind.go(p, t.x + 0.8f, t.y + 0.5f); } }
        if (me.size() == 2 && b.mine(0) != null && f.canTrick(b.mine(0)) && b.mine(0).count > 24 && f.count(Pole.TACK, 0) < 3 && most <= 5 && danger > 3 && b.tricks) b.trick(0);
    }
    float base, lx = -9, ly, open; Pole gate;
    void form(Field f, List<Pole> me, float x, float y, float R) {
        // A ring that stands while a crowd presses against it: open it, let them in, shut it.
        if (me.size() > 2 && f.time > open + 3.2f) { int in = f.near(x, y, R + 1.3f, 1); boolean shut = false; for (int c = 0; c < f.inside.length; c++) if (f.inside[c] == 1) { shut = true; break; } if (shut && in > 13 && f.ringNow(0) == 0) { gate = me.get(0); for (Pole p : me) if (p.count > gate.count) gate = p; open = f.time; float d = Math.max(0.1f, Field.dist(gate.x, gate.y, x, y)); f.mind.go(gate, gate.x + (gate.x - x) / d * 2.2f, gate.y + (gate.y - y) / d * 2.2f); } }
        if (f.time < open + 1.2f && open > 0) return;
        int n = me.size(); if (n == 1) { f.mind.go(me.get(0), x + off(), y + 0.8f + off()); return; }
        float cx = 0, cy = 0; for (Pole p : me) { cx += p.x / n; cy += p.y / n; } if (Field.dist(x, y, lx, ly) > 1) { base = (float) Math.atan2(cy - y, cx - x) + (n == 2 ? 1.57f : 0); lx = x; ly = y; } if (n > 3) R += 0.25f;
        boolean[] used = new boolean[n]; for (int k = 0; k < n; k++) { float a = base + k * 6.2832f / n, tx = x + R * (float) Math.cos(a) + off(), ty = y + R * (float) Math.sin(a) + off(); int best = -1; float bd = 1e9f; for (int i = 0; i < n; i++) if (!used[i]) { float d = Field.dist(me.get(i).x, me.get(i).y, tx, ty); if (d < bd) { bd = d; best = i; } } used[best] = true; Pole p = me.get(best); if (Field.dist(p.x, p.y, tx, ty) > 0.25f) { float d = Field.dist(p.x, p.y, x, y); if (d < R * 0.7f || Field.dist(tx, ty, p.x, p.y) < R * 1.2f) f.mind.go(p, tx, ty); else around(f, p, x, y, R + 0.3f, tx, ty); } }
    }
    /** Round the outside rather than through the middle. */
    static void around(Field f, Pole p, float x, float y, float R, float tx, float ty) { float a0 = (float) Math.atan2(p.y - y, p.x - x), a1 = (float) Math.atan2(ty - y, tx - x), d = a1 - a0; while (d > Math.PI) d -= 6.2832f; while (d < -Math.PI) d += 6.2832f; p.stop(); if (Math.abs(d) > 0.9f) { int n = (int) (Math.abs(d) / 0.7f); for (int i = 1; i <= n; i++) { float a = a0 + d * i / (n + 1); p.add(c(x + R * (float) Math.cos(a), Field.W), c(y + R * (float) Math.sin(a), f.h)); } } p.add(c(tx, Field.W), c(ty, f.h)); }
    static float c(float v, float m) { return Math.max(0.8f, Math.min(m - 0.8f, v)); }
}
