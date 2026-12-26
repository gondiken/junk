package sis.game;

import java.nio.file.*;
import java.util.Random;
import sis.sim.*;

/** Proves the piles of the lessons: drops every animal everywhere, softly and from high up, and counts how often the coach would call it right. Also whether the fingertip shows a drop that works, and what the coach's own answer costs. */
public final class Lessons {
    /** Whether it was right, and whether something fell. */
    static float turn;
    static boolean[] drop(Drill g, Pile p, int kind, float x, float lift) {
        final int[] n = new int[16]; p.listener = new Pile.Listener() { public void event(int w, Body b, float s) { n[w]++; } };
        float before = p.world.base.body.a, y = p.world.landing(p.kinds[kind].shape, x, p.top() + p.kinds[kind].shape.reach + .3f, turn); if (y < p.world.base.body.y - .1f) return null;
        p.drop(kind, x, y + lift, turn); int k = 0; do p.step(); while (p.phase != Pile.READY && k++ < 1500);
        int got = g.got, miss = g.misses; g.judge(p.fallen[0], n[Pile.CALMED], n[Pile.LEAPT], n[Pile.WOKE], p.awake(), x, turn, before, p.world.base.body.a, lift < .2f); g.got = got; g.misses = miss; return new boolean[]{g.good, p.fallen[0] > 0};
    }
    static float h1(Drill.Pose q) { return (float) (-q.taps * Math.PI / 4); }
    public static void main(String[] a) throws Exception {
        final Kind[] kinds = Kind.all(new String(Files.readAllBytes(Paths.get("assets/art/models.txt")), "UTF-8").trim());
        for (int l = 0; l < Drill.COUNT; l++) for (int r = 0; r < Drill.POSE[l].length; r++) {
            Drill g = new Drill(l); g.got = r; Drill.Pose q = g.pose(); Pile p = q.pile(kinds); turn = h1(q); StringBuilder o = new StringBuilder(String.format("%-22s %d tilt %.2f up %d ", Drill.TITLE[l], r + 1, p.world.base.body.a, p.height()));
            for (int h = 0; h < 2; h++) { float lift = h == 0 ? .08f : .95f; int all = 0, ok = 0, bad = 0; o.append(h == 0 ? "| soft " : "| high ");
                for (int s = 0; s < 3; s++) if (q.tray[s] >= 0) { int run = 0, best = 0; float at = 0; for (int i = -15; i <= 15; i++) { boolean[] v = drop(g, p.copy(), q.tray[s], i * .1f, lift); boolean good = v != null && v[0]; if (v != null) { all++; if (v[1]) bad++; if (good) ok++; } if (good) { run++; if (run > best) { best = run; at = (i - run / 2f + .5f) * .1f; } } else run = 0; } o.append(String.format("%d:%d@%.2f ", s, best, at)); }
                o.append(String.format("right %d%% fell %d%% ", 100 * ok / all, 100 * bad / all)); }
            int hint = 0; for (int i = -2; i <= 2; i++) { boolean[] v = drop(g, p.copy(), q.tray[q.slot], q.x + i * .06f, q.lift); if (v != null && v[0]) hint++; } o.append("| hint " + hint + "/5");
            if (q.want == Drill.WAKE) { Pile z = p.copy(); drop(g, z, q.tray[q.slot], q.x, q.lift); int[] tray = q.tray.clone(); tray[q.slot] = -1; Brain.Plan b = Drill.careless(z, tray, new Random(1)); Shape s = kinds[tray[b.slot]].shape; z.drop(tray[b.slot], b.x, z.world.landing(s, b.x, z.top() + s.reach + .3f, 0) + b.lift, 0); int k = 0; do z.step(); while (z.phase != Pile.READY && k++ < 1500); o.append(" coach loses " + z.fallen[1]); }
            System.out.println(o);
        }
    }
}
