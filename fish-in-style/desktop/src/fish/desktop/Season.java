package fish.desktop;

import fish.game.*;
import fish.sim.*;
import java.util.concurrent.*;

/** Test players fish every water: Season tries [from] [to] [width]. The gear is what somebody who won everything so far would have. */
public final class Season {
    static float[] gear(int water) {
        float p = 1, l = 1;
        for (int i = 0; i < water; i++) if (Journey.PRIZE[i] >= 0) {
            Gear g = Gear.ALL[Journey.PRIZE[i]];
            if (g.type == Gear.ROD) p = Math.max(p, g.worth);
            if (g.type == Gear.REEL) l = Math.max(l, g.worth);
        }
        return new float[]{p, l};
    }

    /** won, seconds, lures lost, what broke them, own and rival weight */
    static float[] play(int water, int type, int seed, float width) {
        // The same water, only a little later each time: that is what differs between two real tries.
        Pond p = new Pond(Journey.water(water, 0), width);
        float[] g = gear(water);
        p.you.power = g[0];
        p.you.line = g[1];
        Rival v = p.tackle.length > 1 ? new Rival(p.tackle[1], p.water.rival, p.W) : null;
        Robot r = type < 0 ? null : new Robot(type, seed);
        float late = (seed * 0.37f) % 2;
        int snaps = 0, slips = 0, stolen = 0, crab = 0;
        while (p.over == 0 && p.time < 400) {
            if (r != null && p.time > late) r.play(p, 1 / 60f);
            if (v != null) v.play(p, 1 / 60f);
            p.step(1 / 60f);
            for (int i = 0; i < p.events; i++) if (p.eventWho[i] == 0) {
                if (p.event[i] == Pond.SNAP) snaps++;
                if (p.event[i] == Pond.SLIP) slips++;
                if (p.event[i] == Pond.SNIP) crab++;
                if (p.event[i] == Pond.STOLEN) stolen++;
            }
            p.events = 0;
        }
        return new float[]{p.over == 1 ? 1 : 0, p.time, snaps, slips, crab, stolen, p.total(0), p.tackle.length > 1 ? p.total(1) : 0};
    }

    public static void main(String[] a) throws Exception {
        final int tries = Integer.parseInt(a[0]);
        int from = a.length > 1 ? Integer.parseInt(a[1]) : 0, to = Math.min(a.length > 2 ? Integer.parseInt(a[2]) : 99, Journey.COUNT - 1);
        final float width = a.length > 3 ? Float.parseFloat(a[3]) : 6.8f;
        int[] types = {Robot.LAZY, Robot.MASHER, Robot.CLUMSY, Robot.TIMER, Robot.NOVICE, Robot.GOOD};
        ExecutorService x = Executors.newFixedThreadPool(Runtime.getRuntime().availableProcessors());
        java.util.ArrayList<Future<String>> out = new java.util.ArrayList<Future<String>>();
        System.out.println("won%/seconds   snaps slips crabs stolen, contests: own - rival");
        for (int w = from; w <= to; w++) for (final int t : types) {
            final int water = w;
            out.add(x.submit(new Callable<String>() {
                public String call() {
                    float[] s = new float[8];
                    int n = t < 0 ? 1 : tries;
                    for (int i = 0; i < n; i++) {
                        float[] q = play(water, t, i, width);
                        for (int k = 0; k < 8; k++) s[k] += q[k] / n;
                    }
                    return String.format("%s %3.0f/%-3.0f %3.1f %3.1f %s%s", t < 0 ? "idle" : Robot.NAMES[t], s[0] * 100, s[1], s[2], s[3], s[4] + s[5] > 0 ? String.format("%3.1f %3.1f ", s[4], s[5]) : "", s[7] > 0 ? String.format("%2.0f-%-2.0f", s[6], s[7]) : "");
                }
            }));
        }
        int i = 0;
        for (Future<String> f : out) {
            if (i % types.length == 0) System.out.printf("%2d ", from + i / types.length + 1);
            System.out.printf("| %-28s", f.get());
            if (++i % types.length == 0) System.out.println();
        }
        x.shutdown();
    }
}
