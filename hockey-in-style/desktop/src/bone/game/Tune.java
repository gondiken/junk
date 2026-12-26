package bone.game;

import bone.sim.*;

/** Plays the matches against better and worse versions of each team, to find how good each should be: Tune from to [matches]. */
public final class Tune {
    public static void main(String[] a) {
        int from = Integer.parseInt(a[0]), to = Integer.parseInt(a[1]), n = a.length > 2 ? Integer.parseInt(a[2]) : 12;
        float[] steps = {-0.24f, -0.12f, 0, 0.12f, 0.24f, 0.36f};
        Rivals.Team[][] t = new Rivals.Team[steps.length][];
        for (int j = 0; j < steps.length; j++) t[j] = Rivals.make(steps[j]);
        for (int i = from; i < to; i++) {
            StringBuilder o = new StringBuilder(String.format("%2d %-15s", i + 1, t[0][i].name));
            for (int who : new int[]{4, 2}) {
                o.append(who == 4 ? " learner" : " | shooter");
                for (Rivals.Team[] q : t) {
                    int won = 0, diff = 0;
                    for (int s = 1; s <= n; s++) {
                        Match m = new Match(Places.rink(i / 6, i % 6), Robots.three(i), q[i].kinds, App.home(), q[i].style, App.PERIOD, s * 131 + i);
                        Robots.Hand h = new Robots.Hand(m, who, s + i);
                        while (m.state != Match.OVER && m.tick < 120 * 700) {
                            h.run(1 / 60f);
                            m.run(1 / 60f);
                            m.events.clear();
                            if (m.state == Match.BREAK) m.next();
                        }
                        if (m.score[0] > m.score[1]) won++;
                        diff += m.score[0] - m.score[1];
                    }
                    o.append(String.format(" %3d(%+.1f)", won * 100 / n, diff / (float) n));
                }
            }
            System.out.println(o);
        }
    }
}
