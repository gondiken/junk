package far.desktop;

import far.sim.*;
import java.io.*;
import java.util.*;

/**
 * Designs moves: arranges players in a familiar football pattern, then keeps only arrangements the solver finds fair, that need
 * the intended number of touches, and that sit at the wanted difficulty. Usage: Maker out.txt [from to]
 */
final class Maker {
    static final int OPEN = 0, SQUARE = 1, GIVE = 2, THROUGH = 3, CROSS = 4, SWITCH = 5, COUNTER = 6, FREE = 7, CORNER = 8, CUTBACK = 9, WEAVE = 10, OVERLAP = 11, LAYOFF = 12, DECOY = 13, THIRD = 14, BREAK = 15;
    static final String[] NAMES = {"open", "square", "give", "through", "cross", "switch", "counter", "free", "corner", "cutback", "weave", "overlap", "layoff", "decoy", "third", "break"};
    /** Fewest touches the pattern is about. */
    static final int[] NEED = {1, 2, 2, 2, 2, 2, 2, 1, 2, 2, 3, 3, 2, 2, 3, 3};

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

    /** Somebody of ours who waits to be useful: runs once a number of touches have been made. */
    private Man last() { return men.get(men.size() - 1); }

    /** hard: 0..1 through the game. Our side first, in the shape of the attack; the defence then forms up against it. */
    Move arrange(int kind, float hard) {
        men.clear();
        passes = 0;
        boolean dead = kind == FREE || kind == CORNER;
        float s = r.nextBoolean() ? 1 : -1;
        // The shape: whoever is to decide first is first.
        switch (kind) {
            case OPEN:
                a(s * u(0, 10 + 4 * hard), u(14, 20 + 5 * hard), 1);
                a(-s * u(5, 11), u(12, 18), 1, -s * u(2, 6), u(6, 9));
                if (hard > 0.2f) a(s * u(12, 18), u(16, 22), 1, s * u(10, 16), u(8, 12));
                break;
            case SQUARE:
                a(s * u(3, 10), u(15, 22), 1);
                a(-s * u(3, 10), u(14, 21), 1, -s * u(1, 6), u(8, 12));
                a(s * u(15, 23), u(20, 26), 1, s * u(17, 24), u(9, 14));
                break;
            case GIVE:
                // Lay it off, go past, get it back.
                a(s * u(1, 9), u(24, 31), 99, s * u(-3, 6), u(9, 14));
                a(-s * u(3, 9), u(18, 23), 1);
                if (r.nextFloat() < 0.75f) last().give = 0;
                a(s * u(14, 22), u(20, 27), 1, s * u(17, 23), u(10, 15));
                break;
            case THROUGH:
                // One comes short and drags somebody along, another goes in behind.
                a(s * u(0, 9), u(27, 35), 1);
                a(-s * u(3, 10), u(20, 26), 1, -s * u(4, 9), u(15, 18), -s * u(0, 5), u(7, 11));
                a(s * u(2, 7), u(16, 20), 1, s * u(5, 9), u(21, 24));
                a(-s * u(16, 23), u(26, 32), 1, -s * u(18, 24), u(12, 17));
                break;
            case CROSS:
                // Near post, far post, and somebody waiting at the edge.
                a(s * u(17, 25), u(8, 17), 1);
                a(-s * u(0, 5), u(15, 20), 1, s * u(0, 4), u(5, 8));
                a(-s * u(6, 12), u(16, 21), 1, -s * u(3, 7), u(6, 9));
                a(s * u(2, 8), u(21, 26), 1, s * u(0, 5), u(15, 18));
                break;
            case SWITCH:
                a(s * u(14, 22), u(23, 31), 1);
                a(s * u(-3, 4), u(25, 32), 1, s * u(-4, 2), u(19, 24));
                a(-s * u(14, 22), u(20, 28), 1, -s * u(12, 17), u(12, 15), -s * u(7, 12), u(8, 11));
                a(s * u(2, 7), u(15, 19), 2, s * u(-1, 4), u(6, 9));
                break;
            case COUNTER:
                a(s * u(2, 10), u(38, 45), 1);
                a(-s * u(4, 13), u(33, 39), 1, -s * u(5, 12), u(22, 26), -s * u(1, 6), u(11, 15));
                a(s * u(3, 12), u(28, 35), 1, s * u(6, 12), u(18, 22), s * u(0, 4), u(8, 11));
                break;
            case FREE: {
                float x = s * u(1, 12), z = u(18, 25);
                a(x, z, 1);
                int n = 3 + Math.round(hard * 2);
                float l = (float) Math.hypot(x, z), gx = s * u(1, 2.8f), wx = x + (gx - x) * 9.15f / l, wz = z - z * 9.15f / l;
                for (int i = 0; i < n; i++) d(wx + (i - (n - 1) / 2f) * 0.72f * z / l, wz - (i - (n - 1) / 2f) * 0.72f * (x - gx) / l, -1).wall = true;
                a(-s * u(5, 10), u(14, 18), 1, -s * u(3, 7), u(7, 10));
                if (hard > 0.35f) a(s * u(8, 13), u(15, 20), 1, s * u(5, 9), u(7, 10));
                break;
            }
            case CORNER:
                a(s * 29.4f, 0.6f, 1);
                a(s * u(0, 5), u(12, 16), 1, s * u(1, 4), u(4.5f, 7));
                a(-s * u(0, 6), u(13, 18), 1, -s * u(1, 5), u(5, 8));
                a(-s * u(5, 9), u(12, 16), 1, -s * u(4, 7), u(4, 6));
                a(s * u(6, 13), u(18, 23), 1, s * u(5, 10), u(16, 18));
                break;
            case CUTBACK:
                a(s * u(11, 18), u(3.5f, 9), 1);
                a(-s * u(-3, 4), u(19, 24), 1, -s * u(-3, 3), u(11, 14));
                a(-s * u(5, 10), u(10, 15), 1, -s * u(2, 5), u(4.5f, 7));
                a(s * u(2, 6), u(10, 14), 1, s * u(1, 4), u(5, 7));
                break;
            case OVERLAP:
                // The one outside goes round the one with the ball and crosses.
                a(s * u(8, 14), u(23, 30), 1, s * u(6, 10), u(14, 18));
                a(s * u(15, 22), u(29, 35), 0, s * u(19, 25), u(18, 22), s * u(17, 23), u(8, 12));
                a(-s * u(0, 6), u(17, 22), 2, -s * u(-2, 3), u(6, 9));
                a(-s * u(7, 13), u(18, 24), 2, -s * u(3, 7), u(7, 10));
                break;
            case LAYOFF:
                // Up to the one with their back to goal, who sets it for somebody arriving.
                a(s * u(2, 10), u(29, 36), 1);
                a(-s * u(-3, 4), u(15, 19), 1);
                last().give = 2;
                a(-s * u(4, 11), u(27, 33), 1, -s * u(0, 6), u(16, 20));
                a(s * u(16, 23), u(20, 26), 1, s * u(18, 24), u(9, 14));
                break;
            case DECOY:
                // Two cross over: one takes the defender away from where the other is going.
                a(s * u(4, 12), u(24, 31), 1);
                a(s * u(1, 5), u(17, 21), 1, -s * u(4, 8), u(12, 15), -s * u(7, 10), u(8, 11));
                a(-s * u(5, 10), u(20, 25), 1, -s * u(1, 4), u(15, 18), s * u(1, 5), u(7, 10));
                if (hard > 0.15f) a(s * u(17, 24), u(26, 33), 1, s * u(19, 25), u(12, 17));
                break;
            case THIRD:
                // The first pass is for the second, the second for the one nobody watches.
                a(s * u(4, 12), u(30, 37), 1);
                a(-s * u(-2, 5), u(20, 24), 1, -s * u(0, 5), u(23, 27));
                a(-s * u(8, 15), u(28, 34), 1, -s * u(8, 13), u(20, 23), -s * u(3, 8), u(10, 13));
                a(s * u(5, 10), u(17, 21), 1, s * u(6, 11), u(9, 12));
                break;
            case BREAK:
                a(s * u(3, 10), u(42, 47), 1, s * u(2, 8), u(28, 33), s * u(0, 6), u(18, 21));
                a(-s * u(8, 15), u(38, 44), 1, -s * u(10, 16), u(24, 28), -s * u(5, 9), u(12, 15));
                a(s * u(12, 18), u(36, 42), 1, s * u(13, 18), u(22, 26), s * u(4, 9), u(9, 12));
                break;
            default:
                a(s * u(6, 14), u(33, 41), 99, s * u(5, 11), u(24, 28), s * u(3, 9), u(18, 22));
                a(-s * u(2, 8), u(27, 34), 99, -s * u(5, 11), u(18, 22), -s * u(3, 8), u(10, 13));
                a(s * u(10, 18), u(20, 27), 2, s * u(10, 16), u(11, 15));
                a(-s * u(-2, 5), u(16, 21), 2, -s * u(-1, 4), u(7, 10));
        }
        // Somebody sent away down the side keeps going for a while before looking up.
        if ((kind == COUNTER || kind == SWITCH || kind == WEAVE || kind == BREAK || kind == OVERLAP) && r.nextFloat() < 0.6f) { Man m = men.get(kind == SWITCH ? 2 : 1); float ex = m.route[m.route.length - 2], ez = m.route[m.route.length - 1]; m.carry = new float[]{ex * u(0.55f, 0.9f), Math.max(8, ez - u(4, 8))}; }
        if (!dead) story(hard);
        defend(kind, hard, dead);
        Man k = new Man();
        k.keeper = true;
        men.add(k);
        Field g = new Field();
        g.dead = dead;
        if (dead) { g.ballX = men.get(0).x; g.ballZ = men.get(0).z; }
        g.men = men.toArray(new Man[0]);
        for (Man m : g.men) { m.hx = m.x; m.hz = m.z; }
        g.dSpeed = 5.4f + 1.6f * hard; g.dDelay = 0.42f - 0.14f * hard;
        g.kSpeed = 5.4f + 2.3f * hard - 1.8f * Math.max(0, 1 - hard / 0.06f); g.kDelay = 0.27f - 0.10f * hard;
        Man h = g.men[0];
        float dist = (float) Math.hypot(h.x, h.z), off = Math.max(0.7f, Math.min(3.2f, 0.6f + (dist - 7) * 0.12f));
        k.x = k.hx = Math.max(-3, Math.min(3, h.x / dist * off * 1.25f)); k.z = k.hz = Math.max(0.5f, h.z / dist * off);
        // Nobody may start on top of anybody else.
        for (int i = 0; i < g.men.length; i++) for (int j = 0; j < i; j++)
            if (!(g.men[i].wall && g.men[j].wall) && Math.hypot(g.men[i].x - g.men[j].x, g.men[i].z - g.men[j].z) < 1.4f) return null;
        // Through the text form, so the solver sees exactly what the game will load.
        Move m = new Move(Move.text(g));
        // The build-up has to come off, all of it.
        return m.opens && m.ready.touches == passes && m.ready.holder == decider && (dead || m.ready.clock > 50) ? m : null;
    }

    private int passes, decider;

    /** The other side: a back line across the way to goal, somebody on every runner they can see, and a few in front of them. */
    private void defend(int kind, float hard, boolean dead) {
        Man h = men.get(decider), b = men.get(0);
        int ours = 0, back = Math.max(2, (hard < 0.10f ? 2 : hard < 0.35f ? 3 : 4) + (kind == COUNTER || kind == BREAK ? -1 : 0)), front = Math.round(0.4f + hard * 2.4f + u(-0.4f, 0.4f));
        for (Man m : men) if (m.ours) ours++;
        if (kind == FREE) front = 0;
        // Where a real back line stands with the ball there, and nobody of ours waits behind it.
        float line = dead ? Math.max(5, Math.min(19, h.z * 0.40f + u(1, 4))) : Field.stands(b.z) + u(-1, 1);
        if (!dead) for (Man m : men) if (m.ours && m != b && m.z < line + 0.6f) m.z = line + u(0.6f, 2.2f);
        List<Man> free = new ArrayList<Man>();
        for (int i = 0; i < men.size(); i++) if (men.get(i).ours && i != decider && i != 0 && men.get(i).z < h.z + 6) free.add(men.get(i));
        for (int i = 0; i < Math.max(1, back); i++) {
            float x = (back < 2 ? u(-3, 3) : (i / (back - 1f) - 0.5f) * (9 + 5 * back)) + h.x * (kind == CORNER ? 0.06f : 0.2f) + u(-1.2f, 1.2f), z = line + u(-0.6f, 0.6f);
            Man take = null;
            float near = 9.5f;
            for (Man m : free) { float e = (float) Math.hypot(m.x - x, (m.z - z) * 0.6f); if (e < near) { near = e; take = m; } }
            if (take == null || r.nextFloat() > 0.55f + 0.4f * hard) { d(x, z, -1); continue; }
            free.remove(take);
            float l = (float) Math.hypot(take.x, take.z), gap = u(1.8f, 3.6f);
            d(take.x * (1 - gap / l), dead ? take.z * (1 - gap / l) : Math.max(line - 0.5f, take.z * (1 - gap / l)), men.indexOf(take));
        }
        // Somebody goes to whoever starts it, the others sit in between.
        for (int i = 0; i < front; i++) {
            float t = i == 0 ? u(0.68f, 0.84f) : u(0.45f, 0.7f);
            Man to = i == 0 ? b : h;
            d(to.x * t + u(-4, 4), Math.max(line + 2, to.z * t + u(-2, 2)), -1);
        }
    }

    /** Gives the attack a beginning that plays itself: a run past somebody, or a chain of passes that ends with whoever decides. */
    private void story(float hard) {
        Man h = men.get(0);
        float how = r.nextFloat(), side = h.x > 0 ? 1 : -1, x = h.x, z = h.z;
        decider = 0;
        if (z > 40 || how < 0.18f) {
            // Runs with it, and round somebody who comes across.
            float dx = side * u(-3, 7), dz = Math.min(47 - z, u(9, 15)), swerve = u(1.6f, 3.0f) * (r.nextBoolean() ? 1 : -1);
            h.x = Math.max(-28, Math.min(28, x + dx)); h.z = z + dz;
            h.carry = new float[]{(h.x + x) / 2 + swerve, z + dz * 0.45f, x, z};
            if (dz > 7) d((h.x + x) / 2 - swerve * 0.35f, z + dz * 0.35f, -1);
            wait(1.5f, 0);
            return;
        }
        int n = how < 0.42f ? 1 : how < 0.68f ? 2 : how < 0.88f ? 3 : 4;
        // Who plays it, each number a player: 0 decides in the end, 1 to 3 are further back.
        int[][][] ways = {{{1, 0}}, {{1, 2, 0}, {1, 2, 0}}, {{1, 2, 1, 0}, {1, 0, 2, 0}, {1, 2, 3, 0}, {1, 0, 1, 0}}, {{1, 2, 1, 3, 0}, {1, 0, 2, 1, 0}, {1, 2, 3, 2, 0}}};
        int[] w = ways[n - 1][r.nextInt(ways[n - 1].length)];
        int more = 0;
        for (int q : w) more = Math.max(more, q);
        // Where each of them has it, from the last place back to the first.
        float[] px = new float[n + 1], pz = new float[n + 1];
        px[n] = x; pz[n] = z;
        float turn = r.nextBoolean() ? 1 : -1;
        for (int i = n - 1; i >= 0; i--) {
            px[i] = px[i + 1] + turn * u(7, 14); pz[i] = Math.min(47, pz[i + 1] + u(1, 7));
            if (Math.abs(px[i]) > 26) px[i] = px[i + 1] - turn * u(7, 14);
            if (r.nextFloat() < 0.75f) turn = -turn;
        }
        // Often by way of the wing: somebody hugging the touchline is part of most real attacks.
        if (r.nextFloat() < 0.6f) {
            int i = n > 1 ? n - 1 : 0;
            float out = x > 6 ? 1 : x < -6 ? -1 : r.nextBoolean() ? 1 : -1;
            if (Math.abs(x) > 14) out = -out;
            px[i] = out * u(19, 26);
            pz[i] = Math.min(46, z + u(0, 6));
        }
        Man[] who = new Man[more + 1];
        who[0] = h;
        boolean goes = h.from == 99;
        float[] own = h.route;
        for (int i = 1; i <= more; i++) { who[i] = new Man(); who[i].ours = true; }
        boolean[] seen = new boolean[more + 1];
        for (int i = 0; i <= n; i++) {
            Man m = who[w[i]];
            if (!seen[w[i]]) {
                seen[w[i]] = true;
                float back = i == 0 ? 0 : u(4, 8);
                m.x = Math.max(-28, Math.min(28, px[i] + (i == 0 ? 0 : u(-3, 3)))); m.z = Math.min(48, pz[i] + back);
                m.route = i == 0 ? new float[0] : new float[]{px[i], pz[i]};
                m.from = i == 0 ? 99 : Math.max(0, i - 1);
                if (i == 0) { float cx = px[0] + u(-2, 2), cz = pz[0]; m.z = Math.min(49, m.z + u(3, 6)); m.carry = new float[]{cx, cz}; }
            } else run(m, new float[]{px[i], pz[i]});
            if (i < n) { int to = w[i + 1] == 0 ? more : w[i + 1] - 1; if (m.give < 0) m.give = to; else { m.gives = Arrays.copyOf(m.gives, m.gives.length + 1); m.gives[m.gives.length - 1] = to; } }
        }
        // Those further back keep up with play afterwards; whoever decides has their own run still to come.
        for (int i = 1; i <= more; i++) run(who[i], new float[]{Math.max(-27, Math.min(27, who[i].x * 0.8f + u(-5, 5))), Math.max(12, z + u(-6, 3))});
        if (goes) run(h, own);
        passes = n;
        decider = more;
        shift(more);
        for (int i = more; i >= 1; i--) men.add(0, who[i]);
        wait(0.6f + 1.25f * n, n);
    }

    /** One more run for somebody, straight after they have passed it on. */
    private static void run(Man m, float[] to) {
        if (m.route.length == 0) { m.route = to; m.from = 99; return; }
        m.runs = Arrays.copyOf(m.runs, m.runs.length + 1); m.runs[m.runs.length - 1] = to;
        m.froms = Arrays.copyOf(m.froms, m.froms.length + 1); m.froms[m.froms.length - 1] = 99;
    }

    /** More in front of the list: everybody who follows or finds somebody by number counts on. */
    private void shift(int by) { for (int i = 1; i < men.size(); i++) { Man m = men.get(i); if (m.mark >= 0) m.mark += by; if (m.give >= 0) m.give += by; } }

    /** Everybody not in the build-up starts a little further back, and their runs wait for it. */
    private void wait(float secs, int touches) {
        for (int i = decider + 1; i < men.size(); i++) {
            Man m = men.get(i);
            if (!m.ours) continue;
            if (m.z > 12) m.z = Math.min(48, m.z + Math.min(5, 1.3f * secs));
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
        for (int tries = 0; tries < 160 && seen < 5; tries++) {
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
            if (b.p < 0.35f || b.way.size() != need || need > 1 && less > b.p - Math.max(0.02f, 0.12f - ease)) continue;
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
        {OPEN, SQUARE, THROUGH, CROSS, GIVE, SQUARE, FREE, CUTBACK, CROSS, SQUARE, GIVE, CROSS},
        {THROUGH, LAYOFF, CUTBACK, CROSS, DECOY, FREE, SWITCH, CORNER, OVERLAP, FREE, CUTBACK, CROSS},
        {CROSS, GIVE, THIRD, CORNER, LAYOFF, CUTBACK, FREE, DECOY, COUNTER, CORNER, THROUGH, OVERLAP},
        {COUNTER, THIRD, CROSS, FREE, SWITCH, OVERLAP, CORNER, LAYOFF, BREAK, FREE, CROSS, COUNTER},
        {SWITCH, OVERLAP, THROUGH, CROSS, COUNTER, CORNER, THIRD, FREE, WEAVE, CUTBACK, LAYOFF, SWITCH},
        {WEAVE, CUTBACK, FREE, DECOY, CORNER, SWITCH, OVERLAP, CROSS, BREAK, WEAVE, FREE, THIRD},
        {CORNER, BREAK, THROUGH, WEAVE, CROSS, FREE, SWITCH, THIRD, OVERLAP, CORNER, COUNTER, LAYOFF},
        {THIRD, WEAVE, FREE, SWITCH, CORNER, BREAK, CROSS, OVERLAP, WEAVE, FREE, CROSS, WEAVE},
        {CROSS, COUNTER, OVERLAP, CORNER, THROUGH, SWITCH, CUTBACK, FREE, LAYOFF, CROSS, OVERLAP, BREAK},
        {SWITCH, CROSS, THIRD, FREE, CUTBACK, WEAVE, CORNER, DECOY, CROSS, SWITCH, CORNER, THIRD},
        {OVERLAP, BREAK, CROSS, LAYOFF, CORNER, THROUGH, SWITCH, WEAVE, FREE, CUTBACK, CROSS, WEAVE},
        {CROSS, THIRD, CORNER, SWITCH, WEAVE, FREE, OVERLAP, CROSS, BREAK, CORNER, OVERLAP, CROSS}};

    /** What the last third of the extra moves is about: the wings, mostly. */
    static final int[] MORE = {CROSS, SWITCH, GIVE, CUTBACK, CORNER, OVERLAP, CROSS, FREE, COUNTER, CROSS, THROUGH, SWITCH, CORNER, OVERLAP, CROSS, CUTBACK};

    public static void main(String[] a) throws Exception {
        final List<Object[]> jobs = new ArrayList<Object[]>();
        for (int i = 0; i < PLAN.length; i++) for (int l = 0; l < 12; l++) {
            // The second round of the post begins gently again, and ends as hard as the first.
            float at = i < 8 ? (i * 10 + Math.min(l, 9)) / 79f : 0.5f + 0.5f * ((i - 8) * 10 + Math.min(l, 9)) / 39f, hard = at * (0.9f + (l % 3 == 1 ? -0.12f : 0.1f));
            jobs.add(new Object[]{"I " + i + " " + Math.min(l, 9) + " " + Math.max(0, l - 9), PLAN[i][l], Math.min(1, hard), 0.98f - 0.46f * at, 1000L + i * 100 + l});
        }
        for (int t = 0; t < 3; t++) for (int i = 0; i < 48; i++)
            jobs.add(new Object[]{"E " + t, i < 32 ? i % 16 : MORE[i - 32], 0.12f + 0.36f * t, 0.97f - 0.14f * t, 90000L + t * 1000 + i});
        final String[] out = new String[jobs.size()];
        // The work can be split over several runs, and an attack that is too narrow for a finger given another start: Maker out from to [other]
        final long other = a.length > 3 ? 104729L * Integer.parseInt(a[3]) : 0;
        final int to = a.length > 2 ? Math.min(out.length, Integer.parseInt(a[2])) : out.length;
        final java.util.concurrent.atomic.AtomicInteger next = new java.util.concurrent.atomic.AtomicInteger(a.length > 1 ? Integer.parseInt(a[1]) : 0);
        Thread[] th = new Thread[4];
        for (int t = 0; t < th.length; t++) (th[t] = new Thread() { public void run() {
            for (int i; (i = next.getAndIncrement()) < to; ) {
                Object[] j = jobs.get(i);
                Made m = null;
                // An arrangement that is hard to place gets other starts, each a little less strict about the early shot.
                for (int again = 0; m == null && again < 9; again++) m = make((Integer) j[1], (Float) j[2], (Float) j[3], (Long) j[4] + other + again * 7919L, again * 0.05f);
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
