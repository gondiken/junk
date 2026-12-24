package gilt.game;
import gilt.sim.*;
/** Finds how much to add to each bowl's rivals so that three robot players together win a share that sinks evenly from bowl to bowl, and lazy ones do not get far. Prints the list for Match.TUNE, to be added to what is there. */
public final class Tune {
    public static void main(String[] a) throws Exception {
        final int games = a.length > 0 ? Integer.parseInt(a[0]) : 20; final int n = Match.ROAD.length; final double[] out = new double[n], got = new double[n];
        java.util.concurrent.ExecutorService ex = java.util.concurrent.Executors.newFixedThreadPool(4);
        for (int m = 0; m < n; m++) { final int mm = m; ex.submit(new Runnable() { public void run() {
            double want = mm < 2 ? 0.95 : 0.92 - 0.44 * mm / 29, lo = -0.30, hi = 0.34;
            for (int i = 0; i < 4; i++) { double k = (lo + hi) / 2; Match.ROAD[mm].tune(k); double s = (Robot.play(mm, 4, games)[0] + Robot.play(mm, 5, games)[0] + Robot.play(mm, 6, games)[0]) / 3; got[mm] = s; boolean lazy = mm > 4 && s > 0.35 && Math.max(Robot.play(mm, 2, games)[0], Robot.play(mm, 0, games)[0]) > 0.45; if (s > want || lazy) lo = k; else hi = k; out[mm] = k; }
        } }); }
        ex.shutdown(); ex.awaitTermination(1, java.util.concurrent.TimeUnit.HOURS);
        StringBuilder s = new StringBuilder(); for (int m = 0; m < n; m++) s.append(String.format("%.2f, ", out[m] + Match.TUNE[m])); System.out.println(s);
        for (double g : got) System.out.printf("%.0f ", 100 * g); System.out.println();
    }
}
