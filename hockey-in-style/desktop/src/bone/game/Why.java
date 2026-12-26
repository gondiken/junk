package bone.game;

import bone.sim.*;

/** Lists how goals of one robot come about: Why robot match seeds. */
public final class Why {
    public static void main(String[] a) {
        int who = Integer.parseInt(a[0]), match = Integer.parseInt(a[1]);
        for (int seed = 1; seed <= Integer.parseInt(a[2]); seed++) {
            Rivals.Team t = Rivals.ALL[match];
            Match m = new Match(Places.rink(match / 6, match % 6), Robots.three(match), t.kinds, App.home(), t.style, App.PERIOD, seed * 131 + match);
            Robots.Hand h = new Robots.Hand(m, who, seed + match);
            float got = 0;
            while (m.state != Match.OVER) {
                h.run(1 / 60f);
                m.run(1 / 60f);
                for (Match.Event e : m.events) {
                    if (e.what == Match.CATCH || e.what == Match.STEAL) got = m.clock;
                    if (e.what == Match.SCORED && e.side == 0) System.out.printf("%s by %s from %.1f %.1f to %.2f at %.1f m/s keeper %.2f v %.2f crossed %.1f first %b held %.1f%n", Lab.WHY[m.why], m.shooter.kind, m.shotFromX, -m.rink.goal - m.shotFromZ, m.shotTo, m.shotSpeed, m.keeperX, m.keeperV, m.crossed, m.shotFirst, got - m.clock);
                }
                m.events.clear();
                if (m.state == Match.BREAK && m.time > 0.5f) m.next();
            }
        }
    }
}
