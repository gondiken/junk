package gilt.game;
import gilt.sim.*;
/** Every style of play against every other at three skills, in a plain bowl with equal tops: a better skill should win more. */
public final class Duel {
    public static void main(String[] a) throws Exception {
        final int games = a.length > 0 ? Integer.parseInt(a[0]) : 12; final double[] skill = {.2, .5, .85}; final int n = 15; final double[][] w = new double[n][n]; final double[] stat = new double[5];
        java.util.concurrent.ExecutorService ex = java.util.concurrent.Executors.newFixedThreadPool(4);
        for (int i = 0; i < n; i++) for (int j = i; j < n; j++) { final int p = i, q = j; ex.submit(new Runnable() { public void run() { try {
            for (int g = 0; g < games; g++) {
                Dish d = new Dish(); d.radius = .168; d.depth = .037; d.even = .35; d.tall = 1.18; d.build(); Top x = Design.ALL[g % 6].top(), y = Design.ALL[g % 6].top(); World wd = new World(d, x, y);
                java.util.Random r = new java.util.Random(g * 31 + p * 7 + q); x.place(0, -.13, d.height(0, -.13), r.nextGaussian() * .2, .4, 290); y.place(0, .13, d.height(0, .13), r.nextGaussian() * .2, -.4, 290);
                Brain bx = new Brain(p / 3, skill[p % 3], g * 5 + 1), by = new Brain(q / 3, skill[q % 3], g * 5 + 2); double t = 0; final int[] h = {0};
                wd.ear = new World.Listener() { public void hit(Top a, Top b, double px, double py, double z, double n, double k) { if (n > .012) h[0]++; } public void scrape(Top t, double x, double y, double z, double s) {} public void gone(Top t) {} public void fell(Top t) {} };
                while (!x.out && !x.down && !y.out && !y.down && t < 90) { bx.run(wd, 0, 1 / 60.0); by.run(wd, 1, 1 / 60.0); wd.run(1 / 60.0); t += 1 / 60.0; }
                double s = x.out || x.down ? 0 : 1; synchronized (w) { w[p][q] += s / games; w[q][p] += (1 - s) / games; stat[0]++; stat[1] += t; if (x.out || y.out) stat[2]++; stat[3] += h[0]; if (t >= 90) stat[4]++; }
            } } catch (Throwable t) { t.printStackTrace(); } } }); }
        ex.shutdown(); ex.awaitTermination(1, java.util.concurrent.TimeUnit.HOURS);
        String[] s = {"drift", "hunt", "hold", "ring", "sly"};
        for (int i = 0; i < n; i++) { double all = 0; StringBuilder b = new StringBuilder(); for (int j = 0; j < n; j++) { if (i != j) all += w[i][j] / (n - 1); b.append(String.format("%4.0f", 100 * w[i][j])); } System.out.printf("%5s %.2f  all %3.0f%% |%s%n", s[i / 3], skill[i % 3], 100 * all, b); }
        System.out.printf("mean %.1f s, by the rim %.0f%%, real hits %.1f, endless %.0f%n", stat[1] / stat[0], 100 * stat[2] / stat[0], stat[3] / stat[0], stat[4]);
    }
}
