package wort.desktop;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import wort.game.Journey;
import wort.rules.Garden;
import wort.rules.Mind;
import wort.rules.Seed;

/** How often four sorts of player win each of the forty matches. Arguments: games for each pair, keenness (0 to 2), first match, end. */
public final class Career {
    private static final String[] NAMES = {"new", "learning", "good", "strong"};

    private static int human(int level, Mind m, Garden g, Random r) {
        double u = r.nextDouble();
        if (level == 0) return u < .5 ? m.stroll(g, 1, 160) : m.choose(g, 1);
        if (level == 1) return u < .1 ? m.stroll(g, 1, 100) : m.choose(g, u < .5 ? 1 : 2);
        if (level == 2) return u < .1 ? m.stroll(g, 2, 60) : m.choose(g, u < .4 ? 2 : 3);
        return u < .1 ? m.stroll(g, 3, 40) : m.choose(g, u < .4 ? 3 : 4);
    }

    public static void main(String[] a) throws Exception {
        final int games = Integer.parseInt(a[0]), keen = Integer.parseInt(a[1]), from = Integer.parseInt(a[2]), to = Integer.parseInt(a[3]);
        FileAssets files = new FileAssets("assets");
        final Journey j = new Journey(files.text("sprouts.txt"), files.text("gardens.txt"), files.text("puzzles.txt"));
        ExecutorService pool = Executors.newFixedThreadPool(4);
        List<Future<double[]>> all = new ArrayList<Future<double[]>>();
        for (final Journey.Match q : j.matches.subList(from, to)) for (int l = 0; l < 4; l++) {
            final int level = l;
            all.add(pool.submit(new Callable<double[]>() {
                public double[] call() {
                    return run(j, q, level, games, keen);
                }
            }));
        }
        System.out.println("match   " + String.join("  ", NAMES) + "   moves  slowest rival move (positions)");
        for (Journey.Match q : j.matches.subList(from, to)) {
            StringBuilder b = new StringBuilder(String.format("%d.%d  ", q.garden + 1, q.index % 5 + 1));
            double moves = 0, slow = 0, wiped = 0, cleared = 0;
            for (int l = 0; l < 4; l++) {
                double[] r = all.get((q.index - from) * 4 + l).get();
                b.append(String.format("  %.2f", r[0]));
                moves += r[1] / 4;
                wiped += r[3] / 4;
                cleared += r[4] / 4;
                slow = Math.max(slow, r[2]);
            }
            System.out.println(b + String.format("   %.0f  %.0f ms  rival left with nothing %.2f, player %.2f", moves, slow, wiped, cleared));
        }
        pool.shutdown();
    }

    private static double[] run(Journey j, Journey.Match q, int level, int games, int keen) {
        Random r = new Random(q.index * 31 + level);
        double won = 0, moves = 0, slow = 0, wiped = 0, cleared = 0;
        int earned = 0;
        for (Journey.Match m : j.matches) if (m.index < q.index && m.kind == Journey.SEED) earned |= 1 << m.item;
        if (q.plot.water == 0) earned &= ~(1 << Seed.LILY);
        int slots = Math.min(Integer.bitCount(q.seeds), Integer.bitCount(earned));
        for (int k = 0; k < games; k++) {
            Garden g = new Garden(q.plot);
            while (Integer.bitCount(g.seeds[0]) < slots) g.seeds[0] |= earned & 1 << r.nextInt(8);
            for (int s = 1; s < 8 && Integer.bitCount(g.seeds[1]) < slots; s++) g.seeds[1] |= q.seeds & 1 << s;
            Mind me = new Mind(), he = new Mind();
            me.limit = 60000;
            while (!g.over()) {
                moves++;
                if (g.turn == 0) g.play(human(level, me, g, r));
                else {
                    long t = System.nanoTime();
                    g.play(he.answer(g, q.depth, q.slack, keen));
                    slow = Math.max(slow, (System.nanoTime() - t) / 1e6);
                }
            }
            int d = g.score(0) - g.score(1);
            won += d > 0 ? 1 : 0;
            if (g.own[1] == 0) wiped++;
            if (g.own[0] == 0) cleared++;
        }
        return new double[]{won / games, moves / games, slow, wiped / games, cleared / games};
    }
}
