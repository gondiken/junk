package hoop.desktop;

import hoop.M;
import hoop.sim.*;

/** Computer players against each other, many games at once, to see how the game behaves: Robots [a side] [games]. */
public final class Robots {
    static Court court() { return new Court(new float[][]{{0, 2.3f, 2}, {2.3f, 0, 2, 2, 2, 2}, {-1, 99, 3, 3, 3, 3, 3}}, 0); }

    static Man man(int team, int id, float shaky, float lag) {
        Man m = new Man(team, id);
        m.shaky = shaky;
        m.lag = lag;
        return m;
    }

    public static void main(String[] a) {
        int side = a.length > 0 ? Integer.parseInt(a[0]) : 1, games = a.length > 1 ? Integer.parseInt(a[1]) : 200;
        int[] what = new int[40], why = new int[20], whyMiss = new int[20], wins = new int[2];
        float time = 0;
        int baskets = 0, points = 0, stuck = 0;
        int[] kinds = new int[8], made = new int[8];
        long start = System.nanoTime();
        for (int i = 0; i < games; i++) {
            Man[] x = new Man[side], y = new Man[side];
            for (int k = 0; k < side; k++) {
                x[k] = man(0, i * 6 + k, .045f, .22f);
                y[k] = man(1, i * 6 + 3 + k, .045f, .22f);
                x[k].far = M.hash(i, k); x[k].drive = M.hash(i, k + 9); x[k].trick = M.hash(i, k + 19) * .6f;
                y[k].far = M.hash(i, k + 3); y[k].drive = M.hash(i, k + 13); y[k].trick = M.hash(i, k + 23) * .6f;
                x[k].jumpy = M.hash(i, k + 33); y[k].jumpy = M.hash(i, k + 43);
            }
            Match g = new Match(court(), x, y, 11, i & 1);
            while (g.phase != Match.OVER && g.clock < 900) {
                g.step();
                for (Event e : g.events) {
                    what[e.what]++;
                    if (e.what == Event.SCORE) { why[e.why]++; baskets++; points += e.value; made[g.shotKind]++; }
                    if (e.what == Event.MISS) whyMiss[e.why]++;
                    if (e.what == Event.SHOT) kinds[g.shotKind]++;
                }
                g.events.clear();
                if (Float.isNaN(g.ball.x + g.men[0].x)) throw new IllegalStateException("NaN");
            }
            if (g.clock >= 900) stuck++;
            time += g.clock;
            wins[g.score[0] >= g.target ? 0 : 1]++;
        }
        System.out.printf("%d games, %.0f s each, %.1f baskets, %.2f points a basket, wins %d:%d, stuck %d, %.1f s of computing%n", games, time / games, baskets / (float) games, points / (float) baskets, wins[0], wins[1], stuck, (System.nanoTime() - start) / 1e9);
        String[] n = {"", "SCORE", "MISS", "BLOCK", "STEAL", "SHOT", "REBOUND", "CROSS", "STUMBLE", "FAKED", "PASS", "CATCH", "CLEARED", "MUST_CLEAR", "OUT", "CHECK", "START", "END", "JUMP", "LAND", "BOUNCE", "SQUEAK", "REACHED", "WHIFF", "CUT_OFF"};
        for (int i = 1; i < n.length; i++) System.out.printf("%s %.1f  ", n[i], what[i] / (float) games);
        System.out.println();
        for (int i = 0; i < Why.COUNT; i++) System.out.printf("%s: in %.1f miss %.1f%n", Why.OURS[i], why[i] / (float) games, whyMiss[i] / (float) games);
        System.out.printf("jump shots %d of %d, layups %d of %d, dunks %d of %d%n", made[1], kinds[1], made[2], kinds[2], made[3], kinds[3]);
    }
}
