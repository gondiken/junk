package qc.desktop;

import java.util.*;
import java.util.concurrent.*;
import qc.game.Data;
import qc.sim.*;

/**
 * Plays every rival with one fixed plan at a time, to see which ideas about tennis are really true in this game.
 * Usage: Plans [matches per rival] [plan...]
 */
public final class Plans {
    static final String[] NAMES = {"middle", "random", "at them", "open", "open hard", "open, finish", "short", "lob", "same side", "hard middle", "all moves"};

    /** The player's stats when they meet this rival, having trained as they went. */
    static Stats me(int rival) {
        return Balance.flat(0.32f + 0.05f * Math.min(10, rival * 2 / 6));
    }

    static void swipe(Match m, int plan, Shot s, Random r) {
        Athlete o = m.p[1];
        float open = o.x > 0.2f ? -1 : o.x < -0.2f ? 1 : r.nextBoolean() ? 1 : -1;
        float x = 0, z = -8.6f, pace = 0.38f;
        switch (plan) {
            case 1: x = (r.nextFloat() - 0.5f) * 7; pace = r.nextFloat(); z = -3 - 7 * r.nextFloat(); break;
            case 2: x = o.x; break;
            case 3: x = open * 2.9f; break;
            case 4: x = open * 2.9f; pace = 0.85f; break;
            case 5: x = open * 2.9f; pace = Reason.weak(m) ? 0.85f : 0.38f; break;
            case 6: x = open * 2; z = -3; pace = 0.12f; break;
            case 7: z = -10; pace = 0.08f; break;
            case 8: x = 2.9f; break;
            case 9: pace = 0.85f; break;
            case 10:
                x = open * 2.9f;
                float far = Math.abs(x - o.x), run = (float) Math.hypot(m.p[0].tx - m.p[0].x, m.p[0].tz - m.p[0].z);
                if (m.weak) pace = 0.85f;
                else if (run > 2.8f || o.z > -5 && r.nextInt(3) == 0) { x = 0; z = -10; pace = 0.08f; }
                else if (far > 4.2f && o.z < -11) { x = open * 2; z = -3; pace = 0.15f; }
                break;
            default:
        }
        s.set(x + (float) r.nextGaussian() * 0.5f, z + (float) r.nextGaussian() * 0.5f, pace, 0, false);
    }

    static final class Reason { static boolean weak(Match m) { return m.weak; } }

    static Match.Listener watch;

    static double[] play(int plan, int id, int n) {
        double won = 0, pts = 0, mine = 0, hits = 0, longest = 0;
        Data.Rival rv = Data.ALL[id];
        for (int i = 0; i < n; i++) {
            Random r = new Random(i * 77 + id);
            Match m = new Match(Match.PLAY, qc.gfx.Venue.ALL[rv.venue].surface, new Athlete(1, 1, me(id)), new Athlete(-1, rv.hand, rv.stats), new Score(true, 7, i & 1), null, 500 + i);
            m.style[1] = rv.style;
            m.listener = watch;
            int seen = -1;
            float at = 0;
            Shot s = new Shot();
            int guard = 0;
            while (m.phase != Match.FINISHED && guard++ < 3000000) {
                m.step();
                if (m.serveWaiting(0) && m.phaseT > 1 && m.breath() > 0.9f) {
                    s.set(m.boxSign() * (r.nextBoolean() ? 3.1f : 1f), -5.2f, 0.45f, 0, false);
                    m.serve(s);
                }
                if (m.phase != Match.RALLY) seen = -1;
                else if (m.receiver == 0) {
                    if (seen != m.rallyHits) { seen = m.rallyHits; at = m.time + (m.p[0].z < 7 ? 0.2f : 0.45f) + 0.3f * r.nextFloat(); }
                    else if (at > 0 && m.time > at) { at = -1; swipe(m, plan, s, r); m.arm(s); }
                }
            }
            won += m.score.winner == 0 ? 1 : 0;
            pts += m.pointsPlayed;
            mine += m.pointsWon[0];
            hits += m.strokes;
            longest = Math.max(longest, m.longestRally);
        }
        return new double[]{won / n, mine / pts, hits / pts, longest};
    }

    public static void main(String[] a) throws Exception {
        final int n = a.length > 0 ? Integer.parseInt(a[0]) : 20;
        ExecutorService ex = Executors.newFixedThreadPool(Runtime.getRuntime().availableProcessors());
        System.out.println("matches won (points won) in %, by place");
        for (int p = 0; p < 11; p++) {
            if (a.length > 1 && !Arrays.asList(a).subList(1, a.length).contains("" + p)) continue;
            final int plan = p;
            List<Future<double[]>> f = new ArrayList<>();
            for (int id = 0; id < 40; id++) { final int k = id; f.add(ex.submit(() -> play(plan, k, n))); }
            StringBuilder each = new StringBuilder();
            StringBuilder b = new StringBuilder(String.format("%-14s", NAMES[p]));
            double h = 0, most = 0;
            for (int v = 0; v < 8; v++) {
                double w = 0, q = 0;
                for (int i = 0; i < 5; i++) { double[] d = f.get(v * 5 + i).get(); each.append(Math.round(d[0] * 100)).append(i == 4 ? " | " : " "); w += d[0] / 5; q += d[1] / 5; h += d[2] / 40; most = Math.max(most, d[3]); }
                b.append(String.format("%4.0f(%2.0f)", w * 100, q * 100));
            }
            System.out.println(b + String.format("  hits %.1f, longest %.0f", h, most));
            if (a.length > 1) System.out.println("   " + each);
        }
        ex.shutdown();
    }
}
