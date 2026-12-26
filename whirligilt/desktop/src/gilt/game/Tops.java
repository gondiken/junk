package gilt.game;
import gilt.sim.*;
/** How strong each top is in the hands of four kinds of player, over five bowls. No top should be useless, and none should win everywhere. */
public final class Tops {
    public static void main(String[] a) throws Exception {
        final int games = a.length > 0 ? Integer.parseInt(a[0]) : 6; final int[] bowls = {8, 14, 19, 24, 28}, style = {Brain.HUNT, Brain.HOLD, Brain.SLY, Brain.RING}; final int n = Design.ALL.length; final double[][] w = new double[n][style.length];
        java.util.concurrent.ExecutorService ex = java.util.concurrent.Executors.newFixedThreadPool(4);
        for (int i = 0; i < n; i++) for (int k = 0; k < style.length; k++) { final int p = i, q = k; ex.submit(new Runnable() { public void run() { try {
            for (int m : bowls) for (int g = 0; g < games; g++) { Bout b = new Bout(Match.ROAD[m], Design.ALL[p], g + 1, 0); b.launch(0.1 * (g % 3 - 1), 1, 0.9); Brain h = new Brain(style[q], 0.65, g * 7 + p); double t = 0; while (b.state == Bout.RUN && t < 90) { h.run(b.world, 0, 1 / 60.0); b.run(1 / 60.0); t += 1 / 60.0; } if (b.lastWon) w[p][q] += 1.0 / games / bowls.length; }
        } catch (Throwable t) { t.printStackTrace(); } } }); }
        ex.shutdown(); ex.awaitTermination(1, java.util.concurrent.TimeUnit.HOURS);
        System.out.println("top  hunt hold  sly ring"); for (int i = 0; i < n; i++) { System.out.printf("%3d ", i); double s = 0; for (double x : w[i]) { System.out.printf("%4.0f ", 100 * x); s += x / 4; } Design d = Design.ALL[i]; System.out.printf("= %3.0f   shape %d mass %.0f foot %.1f bite %.2f%n", 100 * s, d.shape, d.mass, d.foot, d.bite); }
    }
}
