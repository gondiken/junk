package penny.desktop;

import java.util.Random;
import penny.sim.Layout;

/** Proves that every layout has an answer and shows how hard it is: ./run.sh Proof [first last] or endless. */
final class Proof {
    public static void main(String[] a) {
        if (a.length > 0 && a[0].equals("endless")) {
            endless();
            return;
        }
        String[] all = new Files().text("layouts.txt").trim().split("\n\n");
        int from = a.length > 1 ? Integer.parseInt(a[0]) : 0, to = a.length > 1 ? Integer.parseInt(a[1]) : all.length, bad = 0;
        System.out.println("layout  seconds taps  shortest-way  random%  careful player: wound back per win (average of 40), gave up%");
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
            System.out.printf("%d.%d     %5.1f  %3d   %-10s   %3d      %5.1f   %3d%n", i / 8 + 1, i % 8 + 1, s.ticks / 23f, s.taps, m.lazy() ? "wins" : "fails", luck / 2, wound / (float) Math.max(1, 40 - lost), lost * 100 / 40);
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
}
