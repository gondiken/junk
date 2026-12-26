package bone.game;

import bone.sim.*;

/** Does turning away when a rival leans back really help, for someone who needs a quarter of a second to see it? Also counts how the puck is lost. */
public final class Dodge {
    static final String[] WAY = {"carry on", "turn to the side", "turn to the other side", "turn round"};

    public static void main(String[] a) {
        java.util.stream.IntStream.range(0, 4).parallel().mapToObj(Dodge::lean).forEachOrdered(System.out::println);
        java.util.stream.IntStream.of(2, 4, 5).parallel().mapToObj(Dodge::lost).forEachOrdered(System.out::println);
    }

    static Match match(int i, int s) { return new Match(Places.rink(i / 6, i % 6), Robots.three(i), Rivals.ALL[i].kinds, App.home(), Rivals.ALL[i].style, App.PERIOD, s * 131 + i); }

    static String lean(int way) {
        int leans = 0, lost = 0, hit = 0;
        for (int i = 3; i < 36; i++) for (int s = 1; s < 4; s++) {
            Match m = match(i, s);
            Robots.Hand h = new Robots.Hand(m, 4, s + i);
            float since = -1, x = 0, z = 0;
            while (m.state != Match.OVER && m.tick < 120 * 700) {
                Skater w = m.brain[1].winder, me = m.me;
                if (since < 0 && m.state == Match.PLAY && w != null && m.carrier != null && m.carrier == me) {
                    since = 0;
                    leans++;
                    float ex = me.x - w.x, ez = me.z - w.z, l = Math.max(0.1f, U.len(ex, ez)), to = me.vx * -ez + me.vz * ex >= 0 ? 1 : -1;
                    if (way == 2) to = -to;
                    x = way == 0 ? m.steerX : way == 3 ? ex / l : -ez / l * to;
                    z = way == 0 ? m.steerZ : way == 3 ? ez / l : ex / l * to;
                }
                if (since >= 0) {
                    since += 1 / 60f;
                    m.holding = true;
                    if (way == 0 || since > 0.25f) { m.steerX = x; m.steerZ = z; }
                    if (m.carrier != null && m.carrier.side == 1) { lost++; since = -1; }
                    if (since > 1 || m.state != Match.PLAY) since = -1;
                } else h.run(1 / 60f);
                m.run(1 / 60f);
                for (Match.Event e : m.events) if (e.what == Match.STEAL && e.side == 1 && e.force > 0.9f && since >= 0) hit++;
                m.events.clear();
                if (m.state == Match.BREAK) m.next();
            }
        }
        return String.format("he leans back, %-22s: %d times, puck lost within a second %d%%, by his lunge %d%%", WAY[way], leans, lost * 100 / Math.max(1, leans), hit * 100 / Math.max(1, leans));
    }

    static String lost(int who) {
        int[] c = new int[4];
        int n = 0;
        for (int i = 0; i < 36; i++) for (int s = 1; s < 4; s++, n++) {
            Match m = match(i, s);
            Robots.Hand h = new Robots.Hand(m, who, s + i);
            while (m.state != Match.OVER && m.tick < 120 * 700) {
                h.run(1 / 60f);
                m.run(1 / 60f);
                for (Match.Event e : m.events) if (e.what == Match.STEAL) c[e.side * 2 + (e.force > 0.9f ? 0 : 1)]++;
                m.events.clear();
                if (m.state == Match.BREAK) m.next();
            }
        }
        return String.format("%-8s a match: we win it by a lunge %.1f, by the stick %.1f; they by a lunge %.1f, by the stick %.1f", Robots.WHO[who], c[0] / (float) n, c[1] / (float) n, c[2] / (float) n, c[3] / (float) n);
    }
}
