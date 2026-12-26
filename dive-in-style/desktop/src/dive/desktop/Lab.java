package dive.desktop;

import dive.sim.*;

/** Numbers of the dive itself: flight times, turns, and how a finger that is a little off lands. */
public final class Lab {
    public static void main(String[] a) {
        java.util.Random r = new java.util.Random(4);
        for (float h : new float[]{3, 4, 5, 6.5f, 8, 10}) for (int start = 0; start < 3; start++) {
            Spot s = new Spot();
            s.high = h;
            Dive d = new Dive(s);
            d.begin(start);
            Pilot p = new Pilot(d);
            p.want = 0;
            p.power = 0.8f;
            float air = 0;
            while (d.entry < 0) { p.step(1 / 120f); d.step(1 / 120f); if (d.state == Dive.AIR) air += 1 / 120f; }
            System.out.printf("%.1f m start %d: %.2f s, x %.1f, open turn %.2f rev, most halves %d (easy %d)", h, start, air, d.entryX, (d.roll - d.from) / 6.283, Pilot.most(s, start, 1, 1, 0.12f), Pilot.most(s, start, 0.8f, 1, 0.35f));
            for (float sd : new float[]{0.03f, 0.06f, 0.1f}) {
                int[] n = new int[4];
                for (int i = 0; i < 200; i++) {
                    d = new Dive(s);
                    d.begin(start);
                    p = new Pilot(d);
                    p.power = 0.8f;
                    p.want = start == 2 ? 2 : 3;
                    p.late = (float) r.nextGaussian() * sd;
                    while (d.entry < 0) { p.step(1 / 120f); d.step(1 / 120f); }
                    n[d.entry]++;
                }
                System.out.printf(" | %.2f: %d %d %d %d", sd, n[0] / 2, n[1] / 2, n[2] / 2, n[3] / 2);
            }
            System.out.println();
        }
    }
}
