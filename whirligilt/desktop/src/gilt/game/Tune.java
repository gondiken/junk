package gilt.game;

import gilt.sim.*;
import java.util.*;
import java.util.concurrent.*;

/**
 * Finds how much to add to the skill and spin of each bowl's rivals (in Match.ROAD) so that a player who does what the coach teaches wins a share
 * that sinks evenly from bowl to bowl, both with the top just won and with any recent one, while those who strike without a plan stay behind. Tune [bowls, all without].
 */
public final class Tune {
    /** The share of matches a player of this kind wins; newest: always with the top just won. */
    static double share(Match m, int kind, int games, boolean newest, double ease) {
        double wins = 0;
        for (int g = 0; g < games; g++) {
            Random r = new Random(g * 7919 + m.id * 31 + kind); int top = newest || m.id == 0 ? m.id : m.id - r.nextInt(Math.min(m.id, 7));
            Bout b = new Bout(m, Design.ALL[top], g * 13 + 5, ease); Robot.Finger f = new Robot.Finger(kind, r);
            while (!b.finished()) { b.ready(); b.launch((r.nextDouble() - .5) * .4, 1, .5 + .5 * r.nextDouble()); f.fresh(); double t = 0; while (b.state == Bout.RUN && t < 60) { f.run(b, 1 / 60.0); b.run(1 / 60.0); t += 1 / 60.0; } if (t >= 60) break; }
            if (b.won > b.lost) wins++;
        }
        return wins / games;
    }
    static String tune(Match m) {
        double[] skill = m.skill.clone(), spin = m.spin.clone(); double best = 9, want = .98 - .33 * m.id / 29; String s = "nothing fits";
        for (double dk : new double[]{0, -.1, .1, -.2, .2, -.3, .3}) for (double ds : new double[]{0, -.06, .06, -.12, .12}) {
            if (skill[0] + dk < -.05) continue;
            for (int i = 0; i < skill.length; i++) { m.skill[i] = Math.max(0, skill[i] + dk); m.spin[i] = spin[i] + ds; }
            double now = share(m, 8, 12, true, 0); if (Math.abs(now - want) > .28) continue;
            double any = share(m, 8, 12, false, 0); if (Math.abs(any - want) > .35) continue;
            double thumb = share(m, 6, 10, true, 0), lazy = 0; for (int k : new int[]{0, 1, 2, 7}) lazy = Math.max(lazy, share(m, k, 10, false, 0));
            double cost = Math.abs(now - want) + .7 * Math.abs(any - want) + .6 * Math.max(0, Math.abs(thumb - want + .40) - .15) + 1.5 * Math.max(0, lazy - .3) + .1 * (Math.abs(dk) + Math.abs(ds));
            if (cost < best) { best = cost; s = String.format("skill %+.2f spin %+.2f: newest top %.2f, any %.2f, thumb %.2f, lazy %.2f", dk, ds, now, any, thumb, lazy); }
        }
        return String.format("bowl %d, wanted %.2f: %s", m.id + 1, want, s);
    }
    public static void main(String[] a) throws Exception {
        ExecutorService ex = Executors.newFixedThreadPool(4); List<Future<String>> all = new ArrayList<Future<String>>();
        for (int i = 3; i < 30; i++) { if (a.length > 0 && !Arrays.asList(a).contains("" + (i + 1))) continue; final Match m = Match.ROAD[i]; all.add(ex.submit(new Callable<String>() { public String call() { return tune(m); } })); }
        for (Future<String> f : all) System.out.println(f.get()); ex.shutdown();
    }
}
