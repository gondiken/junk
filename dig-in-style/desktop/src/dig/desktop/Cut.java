package dig.desktop;

import dig.sim.Level;
import dig.sim.Sim;
import java.io.File;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

/**
 * Looks for short cuts: three flowers won with fewer rubs than the answer, by leaving rubs of it out or by putting one straight rub
 * from a pool in place of them. A bottle that falls to one doesn't need its ideas.
 */
public final class Cut {
    public static void main(String[] a) throws Exception {
        List<Level> all = Level.read(new String(Files.readAllBytes(new File(a[0]).toPath()), "UTF-8"));
        ExecutorService pool = Executors.newFixedThreadPool(Math.max(1, Runtime.getRuntime().availableProcessors() / 2));
        List<Future<String>> lines = new ArrayList<>();
        for (int n = Integer.parseInt(a[1]); n <= Math.min(all.size(), Integer.parseInt(a[2])); n++) {
            final int bottle = n;
            lines.add(pool.submit(() -> bottle + ": " + look(all.get(bottle - 1))));
        }
        for (Future<String> l : lines) System.out.println(l.get());
        pool.shutdown();
        pool.awaitTermination(1, TimeUnit.MINUTES);
    }

    private static String look(Level l) {
        List<Integer> rubs = new ArrayList<>();
        for (int i = 0; i < l.answer.size(); i++) if (l.answer.get(i)[0].equals("rub")) rubs.add(i);
        int count = Math.min(rubs.size(), 8), whole = play(l, l.answer), found = whole, kept = 0;
        String extra = "";
        // The fewest rubs first. A stone's shaft takes several, so what counts is sand: a fifth less is a short cut.
        for (int m = 0; m < 1 << count; m++) {
            List<String[]> some = some(l, rubs, m);
            if (Integer.bitCount(m) < count && m > 0) {
                int dug = play(l, some);
                if (dug < found) { found = dug; kept = m; extra = ""; }
            }
            if (Integer.bitCount(m) > Math.min(2, count - 1)) continue;
            for (String[] rub : straight(l)) {
                List<String[]> one = new ArrayList<>(some);
                one.add(rub);
                int dug = play(l, one);
                if (dug < found) { found = dug; kept = m; extra = " and " + String.join(" ", rub); }
            }
        }
        String way = "answer " + whole + ", three flowers up to " + l.best;
        return found < whole * 0.8f ? way + ", SHORT CUT " + found + ": rubs" + names(kept, count) + extra : way + ", none";
    }

    private static String names(int kept, int count) {
        StringBuilder s = new StringBuilder();
        for (int i = 0; i < count; i++) if ((kept >> i & 1) == 1) s.append(' ').append(i + 1);
        return s.toString();
    }

    private static List<String[]> some(Level l, List<Integer> rubs, int kept) {
        List<String[]> p = new ArrayList<>();
        for (int i = 0; i < l.answer.size(); i++) {
            int r = rubs.indexOf(i);
            if (r < 0 || r >= 8 || (kept >> r & 1) == 1) p.add(l.answer.get(i));
        }
        return p;
    }

    /** From every pool to places along the first stone shelf. */
    private static List<String[]> straight(Level l) {
        List<String[]> out = new ArrayList<>();
        float y = 0;
        for (String[] w : l.put) if (y == 0 && w[0].equals("slab") && w[1].equals("c") && w[3].equals(w[5])) y = Float.parseFloat(w[3]) - 4;
        if (y == 0) return out;
        for (String[] w : l.put) {
            if (!w[0].equals("pool")) continue;
            float px = Float.parseFloat(w[1]), py = Float.parseFloat(w[2]), rx = Float.parseFloat(w[3]), ry = Float.parseFloat(w[4]);
            for (int x = 14; x <= 130; x += 8) {
                double dx = x - px, dy = y - py, k = 0.85 / Math.sqrt(dx * dx / rx / rx + dy * dy / ry / ry);
                if (k < 1) out.add(new String[]{"rub", "" + (int) (px + dx * k), "" + (int) (py + dy * k), "" + x, "" + (int) y});
            }
        }
        return out;
    }

    /** The grains dug for three flowers, or a great many. */
    private static int play(Level l, List<String[]> plan) {
        Sim s = l.build();
        Hand h = new Hand(s, plan, 0, 1);
        for (int t = 0; t < 7000 && !s.bloomed() && !s.woken() && !(h.done() && s.still > 120) && s.dug <= l.best; t++) { h.act(); s.step(); }
        return s.bloomed() && !s.woken() && s.dug <= l.best ? s.dug : 99999;
    }
}
