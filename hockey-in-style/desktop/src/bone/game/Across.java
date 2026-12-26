package bone.game;

import bone.sim.*;

/** Do rivals play the game's main idea too? Their shots and goals a match, and how many of them after a pass across: Across [matches] [robot]. */
public final class Across {
    public static void main(String[] a) {
        int n = a.length > 0 ? Integer.parseInt(a[0]) : 6, who = a.length > 1 ? Integer.parseInt(a[1]) : 4;
        int[][] c = new int[36][4];
        java.util.stream.IntStream.range(0, 36).parallel().forEach(i -> {
            for (int s = 1; s <= n; s++) {
                Rivals.Team t = Rivals.ALL[i];
                Match m = new Match(Places.rink(i / 6, i % 6), Robots.three(i), t.kinds, App.home(), t.style, App.PERIOD, s * 131 + i);
                Robots.Hand h = new Robots.Hand(m, who, s + i);
                while (m.state != Match.OVER && m.tick < 120 * 700) {
                    h.run(1 / 60f);
                    m.run(1 / 60f);
                    for (Match.Event e : m.events) if (e.what == Match.SHOT && e.side == 1) {
                        c[i][0]++;
                        if (m.crossed < 1.3f) c[i][1]++;
                    }
                    m.events.clear();
                    if (m.state == Match.BREAK && m.time > 0.5f) m.next();
                }
                for (int[] g : m.goals) if (g[0] == 1) { c[i][2]++; if (g[4] == 1) c[i][3]++; }
            }
        });
        float k = n;
        for (int i = 0; i < 36; i++) System.out.printf("%2d %-15s %-36s shots %.1f, after a pass across %.1f; goals %.1f and %.1f%n", i + 1, Rivals.ALL[i].name, Rivals.ALL[i].way, c[i][0] / k, c[i][1] / k, c[i][2] / k, c[i][3] / k);
    }
}
