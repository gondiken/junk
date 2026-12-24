package far.desktop;

import far.sim.*;
import java.io.*;
import java.util.*;

/**
 * Designs moves: arranges players in a familiar football pattern, then keeps only arrangements the solver finds fair, that need
 * the intended number of touches, and that sit at the wanted difficulty. Usage: Maker out.txt
 */
final class Maker {
    static final int OPEN = 0, SQUARE = 1, GIVE = 2, THROUGH = 3, CROSS = 4, SWITCH = 5, COUNTER = 6, FREE = 7, CORNER = 8, CUTBACK = 9, WEAVE = 10;
    static final String[] NAMES = {"open", "square", "give", "through", "cross", "switch", "counter", "free", "corner", "cutback", "weave"};
    /** Fewest touches the pattern is about. */
    static final int[] NEED = {1, 2, 2, 2, 2, 2, 2, 1, 2, 2, 3};

    private final Random r;
    private final List<Man> men = new ArrayList<Man>();

    Maker(long seed) { r = new Random(seed); }

    float u(float a, float b) { return a + (b - a) * r.nextFloat(); }

    int a(float x, float z, int from, float... route) {
        Man m = new Man();
        m.ours = true; m.x = x; m.z = z; m.from = from; m.route = route;
        men.add(m);
        return men.size() - 1;
    }

    Man d(float x, float z, int mark) {
        Man m = new Man();
        m.x = x; m.z = z; m.mark = mark;
        men.add(m);
        return m;
    }

    /** hard: 0..1 through the game. */
    Move arrange(int kind, float hard) {
        men.clear();
        passes = 0;
        boolean dead = kind == FREE || kind == CORNER;
        float s = r.nextBoolean() ? 1 : -1, f = r.nextFloat();
        int extra = Math.round(hard * 2.4f + u(-0.4f, 0.4f));
        switch (kind) {
            case OPEN:
                a(s * u(0, 9 + 4 * hard), u(13, 19 + 5 * hard), 1);
                if (hard > 0.1f) d(u(-3, 3), u(7, 11), -1);
                if (hard > 0.5f) d(u(-4, 4), u(8, 13), -1);
                break;
            case SQUARE:
                a(s * u(2, 8), u(16, 22), 1);
                a(-s * u(3, 9), u(12, 18), 1, -s * u(1, 5), u(8, 12));
                d(s * u(1, 5), u(9, 13), -1);
                break;
            case GIVE:
                a(s * u(1, 7), u(24, 30), 99, s * u(-2, 6), u(9, 13));
                a(-s * u(3, 9), u(17, 22), 1);
                d(s * u(0, 5), u(17, 21), -1);
                d(-s * u(1, 5), u(11, 15), 1);
                break;
            case THROUGH:
                a(s * u(0, 8), u(26, 33), 1);
                a(-s * u(2, 8), u(20, 24), 1, -s * u(0, 6), u(8, 12));
                d(-s * u(1, 7), u(16, 19), 1);
                d(s * u(1, 7), u(16, 20), -1);
                break;
            case CROSS:
                a(s * u(17, 25), u(8, 17), 1);
                a(-s * u(0, 5), u(14, 18), 1, -s * u(0, 4), u(6, 9));
                a(-s * u(6, 12), u(15, 20), 1, -s * u(3, 7), u(7, 10));
                d(s * u(8, 13), u(7, 12), -1);
                d(-s * u(-1, 3), u(8, 11), 1);
                break;
            case SWITCH:
                a(s * u(14, 21), u(23, 30), 1);
                a(s * u(-3, 4), u(24, 30), 1);
                a(-s * u(13, 21), u(18, 25), 1, -s * u(9, 15), u(9, 13));
                a(s * u(2, 7), u(14, 18), 2, s * u(-1, 4), u(6, 9));
                d(s * u(8, 14), u(16, 21), -1);
                d(s * u(0, 6), u(12, 16), 3);
                d(-s * u(2, 7), u(13, 17), -1);
                break;
            case COUNTER:
                a(s * u(2, 10), u(38, 44), 1);
                a(-s * u(4, 12), u(32, 37), 1, -s * u(4, 11), u(17, 22));
                a(s * u(3, 11), u(27, 33), 1, s * u(5, 10), u(16, 20), s * u(0, 4), u(8, 11));
                d(s * u(0, 6), u(24, 29), 2);
                d(-s * u(0, 6), u(18, 24), -1);
                break;
            case FREE: {
                float x = s * u(1, 12), z = u(18, 25);
                a(x, z, 1);
                int n = 3 + Math.round(hard * 2);
                float l = (float) Math.hypot(x, z), gx = s * u(1, 2.8f), wx = x + (gx - x) * 9.15f / l, wz = z - z * 9.15f / l;
                for (int i = 0; i < n; i++) d(wx + (i - (n - 1) / 2f) * 0.72f * z / l, wz - (i - (n - 1) / 2f) * 0.72f * (x - gx) / l, -1).wall = true;
                if (hard > 0.35f) { a(-s * u(4, 9), u(13, 17), 1, -s * u(3, 7), u(8, 10)); d(-s * u(2, 6), u(9, 12), men.size() - 1); }
                extra = 0;
                break;
            }
            case CORNER:
                a(s * 28.6f, 0.6f, 1);
                a(s * u(0, 5), u(11, 15), 1, s * u(1, 4), u(5, 7.5f));
                a(-s * u(0, 6), u(12, 17), 1, -s * u(1, 5), u(5, 8));
                a(s * u(6, 13), u(17, 21), 1);
                d(s * u(2, 6), u(5, 8), -1);
                d(s * u(-1, 3), u(8, 10), 1);
                d(-s * u(0, 4), u(7, 10), 2);
                break;
            case CUTBACK:
                a(s * u(10, 17), u(3.5f, 8), 1);
                a(-s * u(-3, 4), u(18, 22), 1, -s * u(-3, 3), u(10, 13));
                a(-s * u(5, 10), u(9, 14), 1, -s * u(2, 5), u(4.5f, 7));
                d(s * u(4, 8), u(4, 7), -1);
                d(-s * u(-2, 3), u(6, 9), 2);
                break;
            default:
                a(s * u(6, 14), u(32, 40), 99, s * u(4, 10), u(18, 24));
                a(-s * u(2, 8), u(27, 33), 99, -s * u(4, 10), u(14, 18));
                a(s * u(10, 18), u(20, 26), 2, s * u(10, 16), u(10, 14));
                a(-s * u(-2, 5), u(15, 20), 2, -s * u(-1, 4), u(8, 10));
                d(s * u(1, 7), u(24, 29), -1);
                d(-s * u(0, 6), u(19, 23), 1);
                d(s * u(6, 12), u(14, 18), 2);
        }
        if (kind == GIVE && r.nextFloat() < 0.6f) men.get(1).give = 0;
        // Somebody sent away down the side keeps going for a while before looking up.
        if ((kind == COUNTER || kind == SWITCH || kind == WEAVE) && r.nextFloat() < 0.5f) { Man m = men.get(kind == SWITCH ? 2 : 1); float ex = m.route[m.route.length - 2], ez = m.route[m.route.length - 1]; m.carry = new float[]{ex * u(0.55f, 0.9f), Math.max(8, ez - u(4, 8))}; }
        for (int i = 0; i < extra; i++) {
            Man h = men.get(0);
            float t = u(0.25f, 0.75f);
            d(h.x * t + u(-6, 6), Math.max(5, h.z * t + u(-3, 3)), -1);
        }
        if (!dead) story(hard);
        Man k = new Man();
        k.keeper = true;
        men.add(k);
        Field g = new Field();
        g.dead = dead;
        if (dead) { g.ballX = men.get(0).x; g.ballZ = men.get(0).z; }
        g.men = men.toArray(new Man[0]);
        for (Man m : g.men) { m.hx = m.x; m.hz = m.z; }
        g.dSpeed = 4.7f + 1.5f * hard; g.dDelay = 0.42f - 0.14f * hard;
        g.kSpeed = 4.2f + 2.6f * hard - 1.5f * Math.max(0, 1 - hard / 0.13f); g.kDelay = 0.34f - 0.12f * hard;
        Man h = g.men[0];
        float dist = (float) Math.hypot(h.x, h.z), off = Math.max(0.7f, Math.min(3.2f, 0.6f + (dist - 7) * 0.12f));
        k.x = k.hx = Math.max(-3, Math.min(3, h.x / dist * off * 1.25f)); k.z = k.hz = Math.max(0.5f, h.z / dist * off);
        // Nobody may start on top of anybody else.
        for (int i = 0; i < g.men.length; i++) for (int j = 0; j < i; j++)
            if (!(g.men[i].wall && g.men[j].wall) && Math.hypot(g.men[i].x - g.men[j].x, g.men[i].z - g.men[j].z) < 1.7f) return null;
        // Through the text form, so the solver sees exactly what the game will load.
        Move m = new Move(Move.text(g));
        // The build-up has to come off, all of it.
        return m.ready.touches == passes && (dead || m.ready.clock > 50) ? m : null;
    }

    private int passes;

    /** Gives the attack a beginning: a run past somebody, or passes that bring the ball to where the person takes over. */
    private void story(float hard) {
        Man h = men.get(0);
        float how = r.nextFloat(), side = h.x > 0 ? 1 : -1, x = h.x, z = h.z;
        if (z > 36) how = 0;
        if (how < 0.32f) {
            // Runs with it, and round somebody who comes across.
            float dx = side * u(-3, 7), dz = u(8, 13), swerve = u(1.6f, 3.0f) * (r.nextBoolean() ? 1 : -1);
            h.x = Math.max(-28, Math.min(28, x + dx)); h.z = z + dz;
            h.carry = new float[]{(h.x + x) / 2 + swerve, z + dz * 0.45f, x, z};
            if (r.nextFloat() < 0.7f) d((h.x + x) / 2 - swerve * 0.35f, z + dz * 0.40f, -1);
            wait(1.6f, 0);
            return;
        }
        // Somebody further back starts it; the one who takes over runs on to the pass.
        boolean two = how > 0.68f;
        Man b = new Man();
        b.ours = true; b.from = 99;
        b.x = Math.max(-27, Math.min(27, x + side * u(-16, -8))); b.z = Math.min(46, z + u(3, 10));
        float cx = b.x + u(-1, 3) * side, cz = b.z - u(3, 6);
        b.carry = new float[]{cx, cz};
        // After letting it go they keep up with play.
        b.route = new float[]{cx + side * u(-4, 4), Math.max(10, cz - u(8, 14))};
        float back = u(5, 8), over = u(-3, 3);
        h.route = h.from == 99 ? h.route : new float[]{x, z};
        boolean goes = h.from == 99;
        h.x = Math.max(-28, Math.min(28, x + over)); h.z = z + back;
        if (!goes) h.from = 1;
        b.give = 1;
        passes = 1;
        shift(1);
        men.add(0, b);
        if (two) {
            // One more on the way, who lays it off first time.
            Man c = new Man();
            c.ours = true; c.from = 0;
            c.x = b.x + side * u(6, 10); c.z = b.z - u(8, 12);
            c.route = new float[]{c.x + side * u(-1, 2), c.z + u(1, 3), c.x - side * u(2, 6), Math.max(9, c.z - 9)};
            c.give = 1;
            men.add(c);
            b.give = men.size() - 1;
            h.from = goes ? 99 : 1;
            passes = 2;
        }
        wait(two ? 3.0f : 1.8f, passes);
        if (goes) { h.x = x; h.z = z + 2; }
    }

    /** One more in front of the list: everybody who follows or finds somebody by number counts on. */
    private void shift(int by) { for (Man m : men) { if (m.mark >= 0) m.mark += by; if (m.give >= 0) m.give += by; } }

    /** Everybody else starts a little further back, and their runs wait for the build-up. */
    private void wait(float secs, int touches) {
        for (Man m : men) if (m != men.get(0) && m.ours && !(m.from == 1 && passes > 0 && m == men.get(1)) && m.give != 1) {
            if (m.z > 13) m.z += 1.2f * secs;
            if (m.from < 90) m.from += touches;
        }
    }


    static final class Made { String text; float p, less; int touches; }

    /** Looks at a handful of workable arrangements and keeps the one whose difficulty is closest to what is wanted. */
    static Made make(int kind, float hard, float want, long seed, float ease) {
        Maker m = new Maker(seed);
        Solver s = new Solver();
        int need = NEED[kind], seen = 0;
        Made best = null;
        for (int tries = 0; tries < 90 && seen < 6; tries++) {
            Move v = m.arrange(kind, hard);
            if (v == null) continue;
            Field f = v.ready;
            float[] sp = new float[1];
            float less = 0;
            if (need > 1) {
                s.shot(f, sp);
                less = sp[0];
                // A move about passing should not be solved by shooting at once.
                if (less > 0.78f - 0.3f * hard + ease) continue;
            }
            if (need > 2) {
                less = s.solve(f, need - 1, 2).p;
                if (less > 0.92f - 0.3f * hard) continue;
            }
            Solver.Best b = s.solve(f, need, need > 2 ? 3 : 4);
            if (b.p < 0.4f || b.way.size() != need || need > 1 && less > b.p - Math.max(0.02f, 0.12f - ease)) continue;
            StringBuilder w = new StringBuilder();
            for (Kick k : b.way) w.append(w.length() > 0 ? " " : "").append(k);
            Made o = new Made();
            o.text = Move.text(v.start) + "|" + w; o.p = b.p; o.less = less; o.touches = need;
            // The stored solution must really work from the stored start.
            Field c = new Move(o.text).ready;
            for (Kick k : new Move(o.text).way) c = s.play(c, k);
            if (c.result != Field.GOAL) continue;
            seen++;
            if (best == null || Math.abs(o.p - want) < Math.abs(best.p - want)) best = o;
            if (Math.abs(best.p - want) < 0.05f) break;
        }
        return best;
    }

    /** The nine moves and the three-part last match of each island, by pattern. */
    static final int[][] PLAN = {
        {OPEN, OPEN, SQUARE, OPEN, SQUARE, THROUGH, FREE, SQUARE, THROUGH, OPEN, SQUARE, THROUGH},
        {THROUGH, OPEN, CUTBACK, GIVE, THROUGH, FREE, SQUARE, CROSS, GIVE, FREE, CUTBACK, GIVE},
        {CROSS, GIVE, OPEN, CORNER, THROUGH, CUTBACK, FREE, CROSS, COUNTER, CORNER, THROUGH, CROSS},
        {COUNTER, SQUARE, CROSS, FREE, SWITCH, GIVE, CORNER, CUTBACK, COUNTER, FREE, SWITCH, COUNTER},
        {SWITCH, THROUGH, OPEN, CROSS, COUNTER, CORNER, GIVE, FREE, WEAVE, CUTBACK, CROSS, SWITCH},
        {WEAVE, CUTBACK, FREE, GIVE, CORNER, SWITCH, THROUGH, OPEN, COUNTER, WEAVE, FREE, GIVE},
        {CORNER, COUNTER, THROUGH, WEAVE, CROSS, FREE, SWITCH, GIVE, WEAVE, CORNER, COUNTER, THROUGH},
        {THROUGH, WEAVE, FREE, SWITCH, CORNER, COUNTER, OPEN, CROSS, WEAVE, FREE, COUNTER, WEAVE}};

    public static void main(String[] a) throws Exception {
        final List<Object[]> jobs = new ArrayList<Object[]>();
        for (int i = 0; i < 8; i++) for (int l = 0; l < 12; l++) {
            float at = (i * 10 + Math.min(l, 9)) / 79f, hard = at * (0.9f + (l % 3 == 1 ? -0.12f : 0.1f));
            jobs.add(new Object[]{"I " + i + " " + Math.min(l, 9) + " " + Math.max(0, l - 9), PLAN[i][l], Math.min(1, hard), 1 - 0.36f * at, 1000L + i * 100 + l});
        }
        for (int t = 0; t < 3; t++) for (int i = 0; i < 44; i++)
            jobs.add(new Object[]{"E " + t, i % 11, 0.12f + 0.36f * t, 0.97f - 0.14f * t, 90000L + t * 1000 + i});
        final String[] out = new String[jobs.size()];
        // The work can be split over several runs: Maker out from to
        final int to = a.length > 2 ? Math.min(out.length, Integer.parseInt(a[2])) : out.length;
        final java.util.concurrent.atomic.AtomicInteger next = new java.util.concurrent.atomic.AtomicInteger(a.length > 1 ? Integer.parseInt(a[1]) : 0);
        Thread[] th = new Thread[4];
        for (int t = 0; t < th.length; t++) (th[t] = new Thread() { public void run() {
            for (int i; (i = next.getAndIncrement()) < to; ) {
                Object[] j = jobs.get(i);
                Made m = null;
                // An arrangement that is hard to place gets other starts, each a little less strict about the early shot.
                for (int again = 0; m == null && again < 5; again++) m = make((Integer) j[1], (Float) j[2], (Float) j[3], (Long) j[4] + again * 7919L, again * 0.05f);
                out[i] = m == null ? null : j[0] + " " + NAMES[(Integer) j[1]] + " " + Math.round(m.p * 100) + "|" + m.text;
                if (m == null) System.out.println("no move for " + j[0] + " " + NAMES[(Integer) j[1]]);
            }
        } }).start();
        for (Thread t : th) t.join();
        PrintWriter w = new PrintWriter(a[0], "UTF-8");
        for (String s : out) if (s != null) w.println(s);
        w.close();
    }
}
