package gilt.game;
import gilt.sim.*;
import java.util.Random;
/** Sends tops at walls, rims and each other by the thousand and looks for what cannot be: energy from nowhere, flights too high, sinking in, falling through, passing through each other. */
public final class Wall {
    public static void main(String[] a) throws Exception {
        final int runs = a.length > 0 ? Integer.parseInt(a[0]) : 6000; final int[] n = new int[12]; final double[] most = new double[6]; final String[] where = {"", ""};
        java.util.concurrent.ExecutorService ex = java.util.concurrent.Executors.newFixedThreadPool(4);
        for (int g = 0; g < runs; g++) { final int q = g; ex.submit(new Runnable() { public void run() { try { one(q, n, most, where); pair(q, n, most); } catch (Throwable t) { t.printStackTrace(); } } }); }
        ex.shutdown(); ex.awaitTermination(1, java.util.concurrent.TimeUnit.HOURS);
        System.out.printf("alone at the wall, %d runs, %d over the rim: gained over 0.01 J %d, over 0.05 J %d, most %.3f J (%s); fell through %d; highest foot %.3f m (%s)%n", runs, n[0], n[1], n[2], most[0], where[0], n[3], most[1], where[1]);
        System.out.printf("real falls, %d: upright and over 5 cm up inside the bowl %d, fell through %d, upright and more than half into each other %d, fastest %.2f m/s%n", runs, n[4], n[5], n[6], most[2]);
    }
    static void one(int g, int[] n, double[] most, String[] where) {
        Random r = new Random(g * 77 + 9); int m = g % 30; Dish d = Match.ROAD[m].dish; Top t = Design.ALL[r.nextInt(30)].top(); World w = new World(d, t); double an = r.nextDouble() * 6.283, v = .6 + r.nextDouble();
        t.place(0, 0, d.height(0, 0) + .002, Math.cos(an) * v, Math.sin(an) * v, 80 + 200 * r.nextDouble()); double lo = World.energy(t), gain = 0, up = 0, at = 0; boolean through = false;
        for (int k = 0; k < 4800; k++) { w.step(); double e = World.energy(t); if (e - lo > gain) { gain = e - lo; at = k / 2400.0; } lo = Math.min(lo, e); if (t.p[2] < -.06) through = true; double f = t.p[2] - t.a[2] * t.low; up = Math.max(up, f - Math.max(Dish.TABLE, 0)); }
        synchronized (n) { if (t.out) n[0]++; if (gain > .01) n[1]++; if (gain > .05) n[2]++; if (through) n[3]++; String s = String.format("bowl %d, thrown at %.2f, after %.2f s, out %b", m + 1, v, at, t.out); if (gain > most[0]) { most[0] = gain; where[0] = s; } if (up > most[1]) { most[1] = up; where[1] = s; } }
    }
    static void pair(int g, int[] n, double[] most) {
        Random r = new Random(g * 31 + 5); int m = g % 30; Bout b = new Bout(Match.ROAD[m], Design.ALL[Math.max(0, m - r.nextInt(4))], g, 0); b.launch(r.nextDouble() - .5, 1, r.nextDouble()); Brain h = new Brain(r.nextInt(5), r.nextDouble(), g); boolean up = false, through = false, into = false; double fast = 0, rest = 1.5;
        for (int k = 0; k < 7200 && rest > 0; k++) {
            if (k % 40 == 0 && b.state == Bout.RUN) h.run(b.world, 0, 1 / 60.0); b.run(World.STEP); if (b.state == Bout.OVER) rest -= World.STEP; Top[] t = b.world.tops;
            for (int i = 0; i < t.length; i++) { Top x = t[i]; double fx = x.p[0] - x.a[0] * x.low, fy = x.p[1] - x.a[1] * x.low; if (!x.out && x.a[2] > .8 && k > 400 && x.p[2] - x.a[2] * x.low - b.world.dish.height(fx, fy) > .05 && b.world.dish.inside(fx, fy) > .01) up = true; if (x.p[2] < -.06) through = true; fast = Math.max(fast, Math.hypot(x.v[0], x.v[1])); for (int j = i + 1; j < t.length; j++) if (x.out == t[j].out && x.a[2] > .8 && t[j].a[2] > .8 && Math.hypot(x.p[0] - t[j].p[0], x.p[1] - t[j].p[1]) < (x.radius + t[j].radius) / 2) into = true; }
        }
        synchronized (n) { if (up) n[4]++; if (through) n[5]++; if (into) n[6]++; most[2] = Math.max(most[2], fast); }
    }
}
