package far.desktop;

import far.game.Moves;
import far.sim.*;
import java.nio.file.*;
import java.util.*;

/**
 * Plays thousands of ordinary passes and shots and counts what a football watcher would find odd: balls that go past the feet or through
 * the body of somebody without being touched, who wins the headers, and from how far headers go in. Duel [part of]
 */
final class Duel {
    static final int[] near = new int[8];
    static int passes, duels, won, free, asked;
    static final int[][] head = new int[6][2], foot = new int[6][2], clear = new int[6][2], blocked = new int[6][2];

    static int band(float d) { return d < 6 ? 0 : d < 11 ? 1 : d < 16.5f ? 2 : d < 20 ? 3 : d < 25 ? 4 : 5; }

    /** Plays one touch to its end, watching the ball go by. */
    static Field watch(Field s, Kick k, String name) {
        Field f = s.copy();
        f.strike(k);
        int from = f.clock + f.lead();
        boolean[] by = new boolean[f.men.length];
        passes++;
        boolean judged = false;
        while (!f.tick()) {
            int t = f.clock - from;
            if (t < 1 || f.step >= f.when || f.step == 0) continue;
            for (int i = 0; i < f.men.length; i++) {
                Man m = f.men[i];
                if (by[i] || i == f.striker() || i == f.who && f.step > f.when - 6) continue;
                float d = (float) Math.hypot(m.x - f.ballX, m.z - f.ballZ);
                // Past the head there is less to pass by than past the shoulders: a ball and half a head.
                boolean low = f.ballY < 0.6f;
                if (f.ballY > 1.85f || d > (low ? t < 14 || m.beaten() || m.ours ? 0.33f : 0.42f : f.ballY > 1.6f ? 0.24f : 0.30f) || m.keeper) continue;
                by[i] = true;
                int c = m.ours ? low ? 6 : 7 : m.beaten() ? 4 : low ? t < 12 ? 0 : 1 : t < 12 ? 2 : 3;
                near[c]++;
                if ((c < 4 || c == 7) && System.getProperty("say") != null) System.out.printf("past %s: c" + c + " man %d at step %d of %d, %.2f m, height %.2f, kick %s, result %d%n", name, i, t, f.when, d, f.ballY, k, f.result);
            }
            // A ball met in the air with somebody from the other side close by.
            if (!judged && f.step == f.when - 1 && f.who >= 0 && f.flight.y[Math.min(f.when, f.flight.n - 1)] > 1.42f && !f.men[f.who].keeper && !k.shot) {
                judged = true;
                Man w = f.men[f.who];
                float d = 9;
                for (Man m : f.men) if (m.ours != w.ours && !m.keeper) d = Math.min(d, (float) Math.hypot(m.x - f.ballX, m.z - f.ballZ));
                if (d < 1.5f) { duels++; if (w.ours) won++; } else { free++; if (w.ours) asked++; }
            }
        }
        return f;
    }

    public static void main(String[] a) throws Exception {
        int part = a.length > 1 ? Integer.parseInt(a[0]) : 0, of = a.length > 1 ? Integer.parseInt(a[1]) : 1;
        Moves m = new Moves(Files.readAllBytes(Paths.get("assets/moves.txt")));
        List<Move> all = new ArrayList<Move>();
        for (Move[] s : m.story) all.addAll(Arrays.asList(s));
        for (List<Move> e : m.extra) all.addAll(e);
        for (int i = part; i < all.size(); i += of) {
            Random r = new Random(i);
            for (int go = 0; go < 12; go++) {
                Field f = all.get(i).ready;
                for (int t = 0; t < 4; t++) {
                    Field pre = f.ready();
                    float d = (float) Math.hypot(pre.ballX, pre.ballZ);
                    boolean high = f.ballY > 0.9f && !f.coming();
                    // From here at goal, as a careful finger would: near a corner, a little off.
                    if (d < 32) for (int g = 0; g < 4; g++) {
                        Kick k = new Kick((r.nextBoolean() ? 1 : -1) * 2.75f + (float) r.nextGaussian() * 0.012f * d * 1.4f, Math.max(0.15f, (g < 2 ? 1.9f : 0.5f) + (float) r.nextGaussian() * 0.012f * d * 1.4f), 0, 0, false, true).snap();
                        pre.choose(k);
                        Field e = watch(f, k, "move " + i);
                        boolean in = e.result == Field.GOAL;
                        int b = band(d);
                        float close = 9;
                        for (Man o : pre.men) if (!o.ours && !o.keeper) close = Math.min(close, (float) Math.hypot(o.x - pre.ballX, o.z - pre.ballZ));
                        int[][] to = high ? head : foot;
                        to[b][0]++; if (in) to[b][1]++;
                    }
                    // And on to somebody, along the ground or through the air.
                    List<Integer> mates = new ArrayList<Integer>();
                    for (int j = 0; j < f.men.length; j++) if (f.men[j].ours && j != f.holder) mates.add(j);
                    Field best = null;
                    for (int tries = 0; tries < 5 && best == null; tries++) {
                        Man to = f.men[mates.get(r.nextInt(mates.size()))];
                        float lead = r.nextFloat() * 1.2f;
                        Kick k = new Kick(to.x + to.vx * lead + (float) r.nextGaussian() * 0.7f, 0, Math.max(1, to.z + to.vz * lead + (float) r.nextGaussian() * 0.7f), 0, r.nextBoolean(), false).snap();
                        if (!k.lift) pre.choose(k);
                        Field e = watch(f, k, "move " + i);
                        if (e.result == Field.RECEIVED && !e.astray) best = e;
                    }
                    if (best == null) break;
                    f = best;
                }
            }
        }
        System.out.println("touches " + passes + "; past feet at once " + near[0] + ", past feet " + near[1] + ", through a body at once " + near[2] + ", through a body " + near[3] + ", past somebody beaten " + near[4] + ", past feet of ours " + near[6] + ", through a body of ours " + near[7]);
        System.out.println("headers with a rival close: " + duels + ", won " + won + "; without: " + free + ", ours " + asked);
        String[] n = {"under 6 m", "6-11", "11-16.5", "16.5-20", "20-25", "over 25"};
        for (int i = 0; i < 6; i++) System.out.println(n[i] + ": headers in " + head[i][1] + " of " + head[i][0] + ", shots in " + foot[i][1] + " of " + foot[i][0]);
        boolean ok = near[0] + near[1] + near[2] + near[3] < passes / 300 && won < duels * 0.55f && won > duels * 0.25f && head[3][1] + head[4][1] + head[5][1] <= (head[3][0] + head[4][0] + head[5][0]) / 50;
        System.out.println(ok ? "duels: OK" : "duels: not as in football");
        if (!ok) System.exit(1);
    }
}
