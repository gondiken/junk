package bone.game;

import bone.sim.*;

/** Does the gold keep its word? A robot with the puck shoots at every gold it has seen for a quarter of a second: goals by how far to the side it stood. */
public final class Gold {
    private static final int BANDS = 5;

    public static void main(String[] a) {
        int n = a.length > 0 ? Integer.parseInt(a[0]) : 6;
        int[][] count = new int[BANDS][3];
        int[] spells = new int[BANDS];
        java.util.stream.IntStream.range(0, 36 * n).parallel().forEach(i -> play(i % 36, i, count, spells));
        int goals = 0, not = 0;
        for (int b = 0; b < BANDS; b++) {
            System.out.printf("sideways %.1f times the way ahead or more: %d goals, %d saved, %d blocked or wide; shown %.1f times a match%n", b * 0.4f, count[b][0], count[b][1], count[b][2], spells[b] / (36f * n));
            goals += count[b][0];
            not += count[b][1] + count[b][2];
        }
        int keeps = goals * 100 / Math.max(1, goals + not);
        System.out.println("the gold keeps its word " + keeps + "% of the time");
        if (keeps < 75) System.exit(1);
    }

    private static int band(float x, float ahead) { return (int) Math.min(BANDS - 1, Math.abs(x) / Math.max(0.3f, ahead) / 0.4f); }

    private static void play(int team, int seed, int[][] count, int[] spells) {
        Rivals.Team t = Rivals.ALL[team];
        Match m = new Match(Places.rink(team / 6, team % 6), Robots.three(team), t.kinds, App.home(), t.style, App.PERIOD, seed * 77 + 9);
        Robots.Hand h = new Robots.Hand(m, 4, seed) {
            void flick(float x, float z, float p) { if (m.carrier == null || m.carrier != m.me) super.flick(x, z, p); }
        };
        float seen = 0, dt = 1 / 60f;
        int band = -1;
        while (m.state != Match.OVER && m.tick < 84000) {
            h.run(dt);
            float l = m.open(0, -1), r = m.open(0, 1);
            if (m.state == Match.PLAY && m.carrier != null && m.carrier == m.me && !m.empty && Math.max(l, r) > 0.5f) {
                if (seen == 0) synchronized (count) { spells[band(m.px, m.pz + m.rink.goal)]++; }
                seen += dt;
                if (seen > 0.25f) { m.flick((l > r ? -0.95f : 0.95f) - m.px, -m.rink.goal - m.pz, 0.6f); seen = 0; }
            } else seen = 0;
            m.run(dt);
            for (Match.Event e : m.events) {
                if (e.what == Match.SHOT && e.side == 0) band = m.shotFirst || m.empty ? -1 : band(m.shotFromX, m.shotFromZ + m.rink.goal);
                int o = e.what == Match.SCORED ? 0 : e.what == Match.SAVE && e.side == 1 ? 1 : e.what == Match.BLOCK || e.what == Match.MISS || e.what == Match.POST ? 2 : -1;
                if (o >= 0 && band >= 0) { synchronized (count) { count[band][o]++; } band = -1; }
            }
            m.events.clear();
            if (m.state == Match.BREAK && m.time > 0.5f) m.next();
        }
    }
}
