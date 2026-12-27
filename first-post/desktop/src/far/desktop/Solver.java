package far.desktop;

import far.sim.*;
import java.util.*;

/** Looks for ways through a move and measures how forgiving they are to an imperfect hand. */
final class Solver {
    static final class Best { float p; List<Kick> way = new ArrayList<Kick>(); }
    /** Spread of a careful human: metres on the ground per metre of distance, metres at the goal. */
    float hand = 1.4f;
    long strikes;

    Field play(Field s, Kick k) {
        Field f = s.copy();
        f.strike(k);
        while (!f.tick()) { }
        return f;
    }

    /** What a touch comes to, from a field made by ready(); fills in the lift the game would choose. */
    private int outcome(Field pre, Kick k, int[] who) {
        pre.quick = true;
        pre.choose(k);
        strikes++;
        if (who != null) who[0] = pre.who;
        return pre.result;
    }

    private static final float[][] WOB = {{0, 0, 0}, {1, 0, .5f}, {-1, 0, -.5f}, {0, 1, .5f}, {0, -1, -.5f}, {.7f, .7f, -1}, {-.7f, -.7f, 1}, {.7f, -.7f, 0}, {-.7f, .7f, 0}};

    /** Share of wobbly versions of this touch that end the same way. */
    float robust(Field s, Kick k, int want, int whom) {
        float len = (float) Math.hypot(k.tx - s.ballX, k.tz - s.ballZ);
        float sp = (k.shot ? 0.12f + 0.012f * len : 0.3f + 0.028f * len) * hand, sb = 0.02f * len * hand;
        int ok = 0, n = 0;
        int[] w = new int[1];
        for (float sc = 1; sc <= 2; sc++) for (float[] q : WOB) {
            if (sc == 2 && q[0] == 0 && q[1] == 0) continue;
            Kick j = new Kick(k.tx + q[0] * sp * sc, k.shot ? Math.max(0.15f, k.ty + q[1] * sp * sc) : 0, k.shot ? 0 : k.tz + q[1] * sp * sc, k.bend + q[2] * sb * sc, k.lift, k.shot);
            int r = outcome(s, j, w);
            int weight = sc == 1 ? 2 : 1;
            n += weight;
            if (r == want && (whom < 0 || w[0] == whom)) ok += weight;
        }
        return ok / (float) n;
    }

    private static final float[] SX = {-3.2f, -2.4f, -1.4f, 0, 1.4f, 2.4f, 3.2f}, SY = {0.3f, 1.2f, 2.0f}, BB = {0, -0.06f, 0.06f};

    Kick shot(Field now, float[] p) {
        float len = (float) Math.hypot(now.ballX, now.ballZ);
        Kick best = null;
        p[0] = 0;
        if (len > 34) return null;
        Field s = now.ready();
        for (float b : BB) for (float x : SX) for (float y : SY) {
            if (p[0] > 0.99f) return best;
            Kick k = new Kick(x, y, 0, b * len, false, true);
            if (outcome(s, k, null) != Field.GOAL) continue;
            float r = robust(s, k, Field.GOAL, -1);
            if (r > p[0] + (b != 0 ? 0.03f : 0)) { p[0] = r; best = k.snap(); outcome(s, best, null); }
        }
        return best;
    }

    /** Best chance of scoring with at most this many touches. */
    Best solve(Field s, int depth, int wide) {
        Best b = new Best();
        float[] p = new float[1];
        Kick k = shot(s, p);
        if (k != null) { b.p = p[0]; b.way.add(k); }
        if (depth <= 1 || b.p > 0.98f) return b;
        List<Object[]> cand = new ArrayList<Object[]>();
        Field pre = s.ready();
        for (int i = 0; i < s.men.length; i++) {
            Man m = s.men[i];
            if (!m.ours || i == s.holder) continue;
            Object[] top = null;
            for (float t : new float[]{0, 0.7f, 1.3f, 2.0f}) {
                float gx = m.x, gz = m.z, left = t * m.speed;
                if (s.touches + 1 >= m.from || m.from == 99) for (int r = m.at; r * 2 < m.route.length && left > 0; r++) {
                    float dx = m.route[r * 2] - gx, dz = m.route[r * 2 + 1] - gz, d = (float) Math.hypot(dx, dz), q = Math.min(1, left / Math.max(d, .01f));
                    gx += dx * q; gz += dz * q; left -= d;
                }
                for (int o = 0; o < 4; o++) {
                    float ox = o == 1 ? 2 : o == 2 ? -2 : 0, oz = o == 3 ? -2.5f : 0;
                    if (gz + oz < 1.5f) oz = 0;
                    float len = (float) Math.hypot(gx + ox - s.ballX, gz + oz - s.ballZ);
                    if (len < 3 || len > 45) continue;
                    // A cross is best swung in.
                    boolean wing = Math.abs(s.ballX) > 12 && s.ballZ < 27 && Math.abs(gx) < 10 && gz < 16;
                    for (int c = 0; c < 3; c++) {
                        Kick q = new Kick(gx + ox, 0, gz + oz, BB[c] * len, false, false);
                        int[] w = new int[1];
                        if (outcome(pre, q, w) != Field.RECEIVED || w[0] != i) continue;
                        float r = robust(pre, q, Field.RECEIVED, i);
                        if (r < 0.3f) continue;
                        q.snap();
                        float goal = (float) Math.hypot(q.tx, q.tz);
                        cand.add(new Object[]{r * (1 + 0.6f * Math.max(0, 30 - goal) / 30) - ((c > 0) != wing ? 0.05f : 0), q, null, r});
                    }
                }
            }
        }
        Comparator<Object[]> order = new Comparator<Object[]>() { public int compare(Object[] a, Object[] c) { return Float.compare((Float) c[0], (Float) a[0]); } };
        Collections.sort(cand, order);
        // Only the most promising few are followed any further.
        List<Object[]> good = new ArrayList<Object[]>();
        for (Object[] c : cand) {
            if (good.size() >= 7) break;
            Field f = play(s, outcomeOf(pre, (Kick) c[1]));
            if (f.result != Field.RECEIVED) continue;
            float[] sp = new float[1];
            shot(f, sp);
            c[0] = (Float) c[3] * (0.03f + sp[0]) + 0.02f * (Float) c[3] * Math.max(0, 30 - (float) Math.hypot(f.ballX, f.ballZ)) / 30;
            c[2] = f;
            good.add(c);
        }
        Collections.sort(good, order);
        for (int i = 0; i < Math.min(wide, good.size()); i++) {
            Object[] c = good.get(i);
            Best n = solve((Field) c[2], depth - 1, wide);
            float v = n.p * (Float) c[3];
            if (v > b.p + 0.02f) { b.p = v; b.way = new ArrayList<Kick>(); b.way.add((Kick) c[1]); b.way.addAll(n.way); }
        }
        return b;
    }

    private Kick outcomeOf(Field pre, Kick k) { outcome(pre, k, null); return k; }
}
