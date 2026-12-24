package penny.desktop;

import java.util.Random;
import penny.sim.Layout;

/** Proves that every layout has an answer and shows how hard it is: ./run.sh Proof [first last] or endless. */
final class Proof {
    public static void main(String[] a) {
        if (a.length > 1 && a[0].equals("boards")) {
            boards(a[1]);
            return;
        }
        if (a.length > 0 && a[0].equals("endless")) {
            endless();
            return;
        }
        String[] all = new Files().text("layouts.txt").trim().split("\n\n");
        int from = a.length > 1 ? Integer.parseInt(a[0]) : 0, to = a.length > 1 ? Integer.parseInt(a[1]) : all.length, bad = 0;
        System.out.println("layout  seconds taps  shortest-way  random%  careful player: wound back per win (average of 40), gave up%, gap between trains at the start");
        for (int i = from; i < to; i++) {
            Mind m = new Mind(new Layout(all[i]));
            Mind.Answer s = m.solve(400000, 4000);
            if (s == null) {
                bad++;
                System.out.println((i / 8 + 1) + "." + (i % 8 + 1) + "  NO ANSWER");
                continue;
            }
            Random r = new Random(i);
            int luck = 0, wound = 0, lost = 0;
            for (int k = 0; k < 200; k++) if (m.random(r, 3000)) luck++;
            for (int k = 0; k < 40; k++) {
                int c = m.careful(r, .08f, 200, 40);
                if (c < 0) lost++;
                else wound += c;
            }
            System.out.printf("%d.%d     %5.1f  %3d   %-10s   %3d      %5.1f   %3d   %.2f%n", i / 8 + 1, i % 8 + 1, s.ticks / 23f, s.taps, m.lazy() ? "wins" : "fails", luck / 2, wound / (float) Math.max(1, 40 - lost), lost * 100 / 40, gap(new Layout(all[i])));
        }
        System.out.println(bad == 0 ? "all have answers" : bad + " WITHOUT ANSWERS");
        System.exit(bad);
    }

    /** How many trains come home on the endless boards, sending all the shortest way and thinking ahead. */
    private static void endless() {
        String[] all = new Files().text("endless.txt").trim().split("\n\n");
        for (int i = 0; i < all.length; i++) {
            Mind m = new Mind(new Layout(all[i]));
            Random r = new Random(i);
            float careless = 0, careful = 0;
            for (int k = 0; k < 20; k++) careless += m.endless(r, .08f, 1) / 20f;
            for (int k = 0; k < 6; k++) careful += m.endless(r, .04f, 110) / 6f;
            System.out.printf("board %d: shortest way %.1f trains, thinking ahead %.1f%n", i + 1, careless, careful);
        }
    }

    /** The smallest distance in cells between two trains that wait to start. */
    private static float gap(Layout l) {
        penny.sim.Sim s = new penny.sim.Sim(l);
        float best = 99;
        float[] p = new float[3], q = new float[3];
        for (int i = 0; i < s.trains.length; i++)
            for (int k = 0; k < i; k++)
                for (float d = 0; d <= s.trains[i].len; d += 6) {
                    s.at(s.trains[i], d, p);
                    for (float e = 0; e <= s.trains[k].len; e += 6) {
                        s.at(s.trains[k], e, q);
                        best = Math.min(best, (float) Math.hypot(p[0] - q[0], p[2] - q[2]));
                    }
                }
        return best;
    }

    /** Measures every generated endless board of a file: how far doing the obvious gets, and thinking ahead. */
    private static void boards(String file) {
        String[] all;
        try {
            all = new String(java.nio.file.Files.readAllBytes(new java.io.File(file).toPath()), "UTF-8").split("## ");
        } catch (java.io.IOException e) {
            throw new RuntimeException(e);
        }
        for (int i = 1; i < all.length; i++) {
            if (!all[i].contains("parade")) continue;
            Mind m = new Mind(new Layout(all[i].substring(all[i].indexOf('\n') + 1).trim() + "\nworld 0"));
            Random r = new Random(i);
            float careful = 0;
            for (int k = 0; k < 4; k++) careful += m.endless(r, .04f, 110) / 4f;
            System.out.printf("%d %d %.1f%n", i, m.endless(r, 0, 1), careful);
        }
    }
}
