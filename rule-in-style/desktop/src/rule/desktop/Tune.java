package rule.desktop;

import java.util.concurrent.atomic.AtomicInteger;
import rule.game.Worlds;
import rule.sim.Mind;
import rule.sim.World;

/** Finds how strong the rivals of each world should be, so that good and middling players win as often as the journey wants: Tune FROM TO PEOPLES.
 *  With a fourth number, tries so many lands for each world and names the ones where rivals of the wished strength are beaten as often as wished. */
public final class Tune {
    /** Rivals from weakest to strongest: skill in hundredths, then what they gather beyond the rules. */
    static final int[][] RUNG = {{0, -4}, {0, -3}, {5, -3}, {10, -2}, {20, -2}, {30, -1}, {40, -1}, {50, -1}, {50, 0}, {60, 0}, {70, 0}, {80, 0}, {90, 0}, {100, 0}, {100, 1}, {100, 2}};

    static float want(int n) { return n < 2 ? 1 : n < 4 ? 0.92f : n < 8 ? 0.83f : n < 12 ? 0.75f : n < 16 ? 0.67f : n < 20 ? 0.58f : 0.5f; }

    /** The strength each world should have: a steady climb. */
    static int rung(int n) { return n < 2 ? n : Math.min(10, 2 + Math.round(n * 0.34f)); }

    static float wins(int n, int rung, int peoples) {
        Worlds.Plan q = Worlds.ALL[n];
        q.skill = RUNG[rung][0] / 100f; q.extra = RUNG[rung][1];
        int won = 0;
        for (int g = 0; g < peoples; g++) for (int k = 0; k < 2; k++) {
            World w = Worlds.make(q, (g * 2 + n) % 6 + (peoples > 3 && g > 2 ? 1 : 0) - ((g * 2 + n) % 6 == 5 && g > 2 ? 6 : 0));
            Mind[] m = Worlds.minds(q, w);
            m[0] = new Mind(0, Mind.even(), k == 0 ? 1 : 0.5f, g * 13 + n);
            while (w.winner < 0) {
                for (int i = 0; i < 400 && w.winner < 0 && m[w.now].step(w); i++) { }
                if (w.winner < 0) w.end();
            }
            if (w.winner == 0) won++;
        }
        return won / (2f * peoples);
    }

    public static void main(String[] a) throws Exception {
        final int from = Integer.parseInt(a[0]) - 1, to = Integer.parseInt(a[1]), peoples = Integer.parseInt(a[2]);
        final int lands = a.length > 3 ? Integer.parseInt(a[3]) : 0;
        final AtomicInteger next = new AtomicInteger(from);
        Thread[] ts = new Thread[4];
        for (int c = 0; c < ts.length; c++) {
            ts[c] = new Thread() { public void run() {
                for (int n = next.getAndIncrement(); n < to; n = next.getAndIncrement()) {
                    Worlds.Plan q = Worlds.ALL[n];
                    if (lands > 0) {
                        long[] seed = new long[lands];
                        final float[] off = new float[lands];
                        long first = q.seed;
                        for (int i = 0; i < lands; i++) { q.seed = seed[i] = i == 0 ? first : 1000 + n * 100 + i; off[i] = Math.abs(wins(n, rung(n), peoples) - want(n)); }
                        StringBuilder b = new StringBuilder();
                        for (int k = 0; k < 3; k++) {
                            int best = 0;
                            for (int i = 1; i < lands; i++) if (off[i] < off[best]) best = i;
                            off[best] = 9;
                            q.seed = seed[best];
                            b.append("  ").append(seed[best]).append(": ").append(Math.round(wins(n, rung(n), 6) * 100)).append('%');
                        }
                        System.out.println((n + 1) + " " + q.name + " at " + RUNG[rung(n)][0] + "/" + RUNG[rung(n)][1] + " wants " + Math.round(want(n) * 100) + "%:" + b);
                        continue;
                    }
                    // Halving: the more the rivals can, the fewer games are won.
                    int low = 0, high = RUNG.length - 1;
                    StringBuilder b = new StringBuilder();
                    while (low < high) {
                        int mid = (low + high + 1) / 2;
                        float v = wins(n, mid, peoples);
                        b.append("  ").append(RUNG[mid][0]).append('/').append(RUNG[mid][1]).append(": ").append(Math.round(v * 100)).append('%');
                        if (v >= want(n) - 0.01f) low = mid; else high = mid - 1;
                    }
                    System.out.println((n + 1) + " " + q.name + " wants " + Math.round(want(n) * 100) + "%: " + RUNG[low][0] + "/" + RUNG[low][1] + "  (" + b.toString().trim() + ")");
                }
            } };
            ts[c].start();
        }
        for (Thread t : ts) t.join();
    }
}
