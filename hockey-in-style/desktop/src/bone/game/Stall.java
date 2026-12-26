package bone.game;

import bone.sim.Match;

/**
 * Does play ever get stuck, or a match never end? Counts matches in which the puck stays within 1.2 m of one place for
 * more than 6 seconds, and those of more than five minutes, also with players who only tap or swipe about.
 */
public final class Stall {
    private static final int HZ = 60;

    public static void main(String[] a) {
        int tries = a.length > 0 ? Integer.parseInt(a[0]) : 4, from = a.length > 1 ? Integer.parseInt(a[1]) : 0, all = 0, stuck = 0, endless = 0;
        float longest = 0, length = 0;
        for (int who : new int[]{4, 5, 1, 6, 8}) for (int i = from; i < 36; i++) for (int s = 0; s < tries; s++) {
            Rivals.Team t = Rivals.ALL[i];
            Match m = new Match(Places.rink(i / 6, i % 6), Robots.three(i), t.kinds, App.home(), t.style, 45, (s + 9) * 77 + i);
            Robots.Hand h = new Robots.Hand(m, who, s + i);
            float x = 0, z = 0, still = 0, most = 0;
            for (int k = 0; k < HZ * 400 && m.state != Match.OVER; k++) {
                h.run(1f / HZ);
                m.run(1f / HZ);
                m.events.clear();
                if (m.state == Match.BREAK && m.time > 0.5f) m.next();
                still = m.state == Match.PLAY ? still + 1f / HZ : 0;
                if (still == 0 || Math.hypot(m.px - x, m.pz - z) > 1.2) { x = m.px; z = m.pz; still = 0; }
                most = Math.max(most, still);
            }
            all++;
            length = Math.max(length, m.tick / 120f);
            if (m.tick > 120 * 300) endless++;
            longest = Math.max(longest, most);
            if (most > 6) {
                stuck++;
                System.out.printf("match %d %s, try %d, robot %d: %.0f s%n", i + 1, t.name, s, who, most);
            }
        }
        boolean bad = stuck * 100 > all * 2 || longest > 12 || endless > 0;
        System.out.printf("%s: stuck in %d of %d matches, longest %.1f s; longest match %.0f s%n", bad ? "FAILED" : "fine", stuck, all, longest, length);
        if (bad) System.exit(1);
    }
}
