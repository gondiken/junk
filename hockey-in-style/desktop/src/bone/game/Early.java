package bone.game;

import bone.sim.*;

/** How long after a face-off goals fall, how many shots both sides have, and how often a crown is won: Early [robot] [from] [to]. */
public final class Early {
    public static void main(String[] a) {
        int who = a.length > 0 ? Integer.parseInt(a[0]) : 4, from = a.length > 1 ? Integer.parseInt(a[1]) : 0, to = a.length > 2 ? Integer.parseInt(a[2]) : 12;
        for (int i = from; i < to; i++) {
            int[] after = new int[4];
            int crowns = 0, ours = 0, theirs = 0, shots = 0, their = 0;
            float secs = 0;
            for (int seed = 1; seed <= 8; seed++) {
                Rivals.Team t = Rivals.ALL[i];
                Match m = new Match(Places.rink(i / 6, i % 6), Robots.three(i), t.kinds, App.home(), t.style, App.PERIOD, seed * 131 + i);
                Robots.Hand h = new Robots.Hand(m, who, seed);
                float play = 0;
                while (m.state != Match.OVER && m.tick < 120 * 900) {
                    h.run(1 / 60f);
                    m.run(1 / 60f);
                    if (m.state == Match.PLAY) { play += 1 / 60f; secs += 1 / 60f; }
                    for (Match.Event e : m.events) {
                        if (e.what == Match.SCORED) after[play < 3 ? 0 : play < 5 ? 1 : play < 10 ? 2 : 3]++;
                        if (e.what == Match.SHOT) if (e.side == 0) shots++; else their++;
                    }
                    if (m.state == Match.DRAW) play = 0;
                    m.events.clear();
                    if (m.state == Match.BREAK) m.next();
                }
                ours += m.score[0];
                theirs += m.score[1];
                if (m.score[0] - m.score[1] >= 3) crowns++;
            }
            System.out.printf("%2d %-14s goals %.1f-%.1f shots %.1f-%.1f crowns %d of 8, in play %.0f s; after the face-off under 3 s %d, 5 s %d, 10 s %d, later %d%n", i + 1, Rivals.ALL[i].name, ours / 8f, theirs / 8f, shots / 8f, their / 8f, crowns, secs / 8, after[0], after[1], after[2], after[3]);
        }
    }
}
