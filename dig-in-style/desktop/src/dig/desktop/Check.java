package dig.desktop;

import dig.sim.Level;
import dig.sim.Sim;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.File;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.*;

/**
 * Plays every bottle: its answer exactly, the answer with a shaky hand (20 times), and the lazy way, a straight line from the nearest
 * water to each plant. Check FILE PICTURE.png [first last]. The picture shows start, middle and end of the exact answer.
 */
public final class Check {
    private static boolean turns(List<String[]> plan) { for (String[] w : plan) if (w[0].equals("turn")) return true; return false; }
    static final class Run { boolean won; int dug, steps, bloom = -1; Sim s; ArrayList<BufferedImage> shots = new ArrayList<BufferedImage>(); }

    static Run play(Level l, List<String[]> plan, float wobble, long seed, boolean shots) {
        Run r = new Run();
        Sim s = r.s = l.build();
        Hand h = new Hand(s, plan, wobble, seed);
        if (shots) r.shots.add(Lab.show(s));
        while (r.steps < 14000 && !(h.done() && (s.still > 60 || r.steps > 6000)) && r.bloom < 0) {
            h.act(); s.step(); r.steps++;
            if (s.bloomed() && !s.woken()) r.bloom = r.steps;
            if (s.woken()) break;
            // The game may never call a bottle lost that is about to be won.
            if (shots && r.bloom < 0 && r.steps % 120 == 0 && s.dry(turns(plan))) System.out.println("called lost at step " + r.steps + " <<<<");
            if (shots && r.steps % 40 == 0) r.shots.add(Lab.show(s));
        }
        for (int i = 0; i < 300 && r.bloom > 0; i++) s.step();
        if (shots) r.shots.add(Lab.show(s));
        r.dug = s.dug;
        r.won = r.bloom >= 0;
        return r;
    }

    static List<String[]> lazy(Level l) {
        Sim s = l.build();
        List<String[]> plan = new ArrayList<String[]>();
        for (Sim.Plant p : s.plants) {
            float best = 1e9f; int bx = 0, by = 0;
            for (int i = 0; i < Sim.N; i++) {
                if (s.mat[i] != Sim.WATER && s.mat[i] != Sim.ICE || p.hue != Sim.MIX && s.hue[i] != p.hue) continue;
                int x = i % Sim.W, y = i / Sim.W;
                float d = (float) Math.hypot(x - p.x, y - p.y + 6);
                if (d < best) { best = d; bx = x; by = y; }
            }
            // From well inside the water.
            float k = 5 / Math.max(1, best);
            plan.add(new String[]{"rub", "" + (bx + (bx - p.x) * k), "" + (by + (by - p.y + 6) * k), "" + p.x, "" + (p.y - 6 * p.up)});
            if (p.up < 0) plan.add(plan.size() - 1, new String[]{"turn"});
            plan.add(new String[]{"settle"});
        }
        return plan;
    }

    public static void main(String[] a) throws Exception {
        final List<Level> all = Level.read(new String(Files.readAllBytes(new File(a[0]).toPath()), "UTF-8"));
        int f = a.length > 2 ? Integer.parseInt(a[2]) - 1 : 0, e = a.length > 3 ? Integer.parseInt(a[3]) - 1 : all.size() - 1;
        ExecutorService ex = Executors.newFixedThreadPool(4);
        int cols = 5;
        BufferedImage o = new BufferedImage(Sim.W * cols * 2 + 8, ((e - f) / 2 + 1) * (Sim.H + 4), BufferedImage.TYPE_INT_RGB);
        Graphics2D g = o.createGraphics();
        int bad = 0;
        for (int n = f; n <= e; n++) {
            final Level l = all.get(n);
            boolean showLazy = Boolean.getBoolean("lazy");
            Run r = play(l, showLazy ? lazy(l) : l.answer, 0, 1, true);
            List<Future<Run>> fs = new ArrayList<Future<Run>>();
            for (int k = 0; k < 20; k++) { final int q = k; fs.add(ex.submit(new Callable<Run>() { public Run call() { return play(l, l.answer, q < 10 ? 1.2f : 2.2f, q + 5, false); } })); }
            Future<Run> zf = ex.submit(new Callable<Run>() { public Run call() { return play(l, lazy(l), 0, 1, false); } });
            Run z = zf.get();
            int ok = 0, rough = 0;
            int fine = 0;
            java.util.TreeSet<Integer> used = new java.util.TreeSet<Integer>();
            for (int k = 0; k < 20; k++) if (fs.get(k).get().won) { if (k < 10) { ok++; used.add(fs.get(k).get().dug * 20 + k); if (l.stars(fs.get(k).get().dug) == 3) fine++; } else rough++; }
            int most = 0, at = 0;
            for (int q : used) if (at++ < 8) most = q / 20;
            StringBuilder p = new StringBuilder();
            for (Sim.Plant q : r.s.plants) p.append(' ').append(q.had).append('/').append(q.need);
            boolean good = r.won && ok >= 8;
            if (!good) bad++;
            java.util.TreeMap<String, Integer> why = new java.util.TreeMap<String, Integer>();
            for (int k = 0; k < 10; k++) { Run q = fs.get(k).get(); if (!q.won) { String t = q.s.burnt ? "burnt" : q.s.woken() ? "fox" : q.s.dry(l.turns) ? "dry" : "stuck"; why.put(t, why.containsKey(t) ? why.get(t) + 1 : 1); } }
            if (!r.won) why.put(r.s.burnt ? "itself burnt" : r.s.woken() ? "itself fox" : r.s.dry(l.turns) ? "itself dry" : "itself stuck", 1);
            System.out.printf("%2d %s dug %4d best %4d  %4.1fs  shaky %d/10 %d/10 3* %d digs %d  lazy %s  water %d %s%s%n", n + 1, r.won ? "ok " : "NO ", r.dug, l.best, r.steps / 240f, ok, rough, fine, most, z.won ? "WINS" : "fails", r.s.water(), p, (good ? "" : "   <<<<") + (why.isEmpty() ? "" : " " + why));
            int cx = (n - f) % 2 * (Sim.W * cols + 8), cy = (n - f) / 2 * (Sim.H + 4);
            for (int k = 0; k < cols; k++) g.drawImage(r.shots.get(k * (r.shots.size() - 1) / (cols - 1)), cx + k * Sim.W, cy, Sim.W, Sim.H, null);
            g.setColor(java.awt.Color.WHITE); g.drawString("" + (n + 1), cx + 4, cy + 28);
        }
        ex.shutdown();
        System.out.println(bad + " bad");
        ImageIO(o, a[1]);
    }
    static void ImageIO(BufferedImage o, String f) throws Exception { javax.imageio.ImageIO.write(o, "png", new File(f)); }
}
