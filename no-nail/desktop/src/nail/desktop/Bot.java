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
        if (kind == LAZY || kind == ONE) { for (Pole p : me) { float[] t = nearest(f, p.x, p.y); if (t == null) t = goal(b, p); if (t != null) f.mind.go(p, t[0] + off(), t[1] + off()); if (kind == LAZY && r.nextInt(8) == 0) b.trick(p.who); if (kind == ONE) break; } if (b.level.name.equals("The stove")) spots(b, me); return; }
        plan(b, me);
    }
    void bridge(Battle b, List<Pole> me) { for (Pole p : me) { if (p.who == holder) p.go(1.9f, 11); else if (p.y > 5.2f) { p.go(5, 10.3f); if (Math.abs(p.x - 5) < 0.9f && p.y < 11.2f || p.y < 9.8f) { p.go(5 + (p.who - 1.5f) * 0.3f, 7.5f); p.add(3.2f + p.who * 1.2f, 3.4f); } } } }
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
        if (most > 5) { form(f, me, bx, by, 1.6f); }
        else {
            // Loose iron and tins when weak, else the nearest nest or captain.
            Pole t = null; float bd = 1e9f; boolean weak = all < 26 * me.size();
            for (Pole p : f.poles) { boolean want = weak ? p.kind == Pole.TIN && (p.side == 2 || p.side == 0 && p.count > 12) : p.side == 1 && (p.kind == Pole.NEST || p.captain()); if (want) { float d = Field.dist(p.x, p.y, cx, cy) - (p.captain() ? 1 : 0); if (d < bd) { bd = d; t = p; } } }
            if (t == null) for (Pole p : f.poles) if (p.side == 1 && p.kind != Pole.TACK) { float d = Field.dist(p.x, p.y, cx, cy); if (d < bd) { bd = d; t = p; } }
            if (t == null) { float[] q = nearest(f, cx, cy); if (q != null) form(f, me, q[0], q[1], 1.5f); else for (Pole p : me) { float[] g = goal(b, p); f.mind.go(p, g[0], g[1]); } return; }
            if (t.side != 1) { int i = 0; for (Pole p : me) f.mind.go(p, t.x + (i++ - 1) * 1.0f, t.y + 1.1f); return; }
            form(f, me, t.x, t.y, 1.75f);
        }
        for (Pole p : me) { int n = f.near(p.x, p.y, 2.2f, 1); if (n > 14 && p.who != Who.NAIL && r.nextInt(3) == 0) b.trick(p.who); if (p.count + p.lent / 2 < 7) { Pole t = null; float bd = 1e9f; for (Pole q : f.poles) if (q.kind == Pole.TIN && q.side == 0) { float d = Field.dist(p, q); if (d < bd) { bd = d; t = q; } } if (t != null) f.mind.go(p, t.x + 0.8f, t.y + 0.5f); } }
        if (me.size() == 2 && b.mine(0) != null && f.canTrick(b.mine(0)) && b.mine(0).count > 24 && f.count(Pole.TACK, 0) < 3 && most <= 5 && danger > 3 && b.tricks) b.trick(0);
    }
    float base, lx = -9, ly;
    void form(Field f, List<Pole> me, float x, float y, float R) {
        int n = me.size(); if (n == 1) { f.mind.go(me.get(0), x + off(), y + 0.8f + off()); return; }
        float cx = 0, cy = 0; for (Pole p : me) { cx += p.x / n; cy += p.y / n; } if (Field.dist(x, y, lx, ly) > 1) { base = (float) Math.atan2(cy - y, cx - x) + (n == 2 ? 1.57f : 0); lx = x; ly = y; } if (n > 3) R += 0.25f;
        boolean[] used = new boolean[n]; for (int k = 0; k < n; k++) { float a = base + k * 6.2832f / n, tx = x + R * (float) Math.cos(a) + off(), ty = y + R * (float) Math.sin(a) + off(); int best = -1; float bd = 1e9f; for (int i = 0; i < n; i++) if (!used[i]) { float d = Field.dist(me.get(i).x, me.get(i).y, tx, ty); if (d < bd) { bd = d; best = i; } } used[best] = true; Pole p = me.get(best); if (Field.dist(p.x, p.y, tx, ty) > 0.25f) { float d = Field.dist(p.x, p.y, x, y); if (d < R * 0.7f || Field.dist(tx, ty, p.x, p.y) < R * 1.2f) f.mind.go(p, tx, ty); else around(f, p, x, y, R + 0.3f, tx, ty); } }
    }
    /** Round the outside rather than through the middle. */
    static void around(Field f, Pole p, float x, float y, float R, float tx, float ty) { float a0 = (float) Math.atan2(p.y - y, p.x - x), a1 = (float) Math.atan2(ty - y, tx - x), d = a1 - a0; while (d > Math.PI) d -= 6.2832f; while (d < -Math.PI) d += 6.2832f; p.stop(); if (Math.abs(d) > 0.9f) { int n = (int) (Math.abs(d) / 0.7f); for (int i = 1; i <= n; i++) { float a = a0 + d * i / (n + 1); p.add(c(x + R * (float) Math.cos(a), Field.W), c(y + R * (float) Math.sin(a), f.h)); } } p.add(c(tx, Field.W), c(ty, f.h)); }
    static float c(float v, float m) { return Math.max(0.8f, Math.min(m - 0.8f, v)); }
}
