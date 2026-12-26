package bone.game;

import bone.sim.*;

/** Can the gold be played by? Skates and passes like the learner, but shoots only 0.3 s after it sees gold, as slowly as a person: Reader [matches]. */
public final class Reader {
    private static final float LATE = 0.3f;

    static final class Eyes extends Robots.Hand {
        private float seenFor = -1, rest;
        private int part;
        int held, first;

        Eyes(Match m, int seed) { super(m, 4, seed); }

        @Override void run(float dt) {
            rest -= dt;
            boolean ours = m.state == Match.PLAY && m.me != null && (m.carrier == m.me || m.coming());
            if (!ours) seenFor = -1;
            else if (seenFor >= 0) {
                seenFor += dt;
                if (seenFor >= LATE) shoot();
            } else if (rest <= 0) {
                float l = m.open(0, -1), r = m.open(0, 1);
                if (Math.max(l, r) > 0.7f) { seenFor = 0; part = l > r ? -1 : 1; }
            }
            super.run(dt);
        }

        private void shoot() {
            Skater to = m.carrier == null ? m.goingTo : null;
            if (to == null) held++; else first++;
            seenFor = -1;
            rest = 1;
            m.flick(part * 0.95f - (to == null ? m.px : to.x) + (r() - 0.5f) * 0.6f, -m.rink.goal - (to == null ? m.pz : to.z), 0.7f);
        }

        /** Its own quick shots are left out; lunges stay. */
        @Override void flick(float dx, float dz, float hard) { if (m.carrier != m.me && !m.coming()) super.flick(dx, dz, hard); }
    }

    public static void main(String[] a) {
        int n = a.length > 0 ? Integer.parseInt(a[0]) : 4;
        int[] won = new int[6], goals = new int[6], shots = new int[6];
        java.util.stream.IntStream.range(0, 36).parallel().forEach(i -> {
            for (int s = 1; s <= n; s++) {
                Match m = new Match(Places.rink(i / 6, i % 6), Robots.three(i), Rivals.ALL[i].kinds, App.home(), Rivals.ALL[i].style, App.PERIOD, s * 131 + i);
                Eyes h = new Eyes(m, s + i);
                while (m.state != Match.OVER && m.tick < 120 * 700) {
                    h.run(1 / 60f);
                    m.run(1 / 60f);
                    m.events.clear();
                    if (m.state == Match.BREAK && m.time > 0.5f) m.next();
                }
                synchronized (won) {
                    if (m.score[0] > m.score[1]) won[i / 6]++;
                    goals[i / 6] += m.score[0];
                    shots[i / 6] += h.held + h.first;
                }
            }
        });
        for (int p = 0; p < 6; p++) System.out.printf("%s: wins %d%%, %.1f swipes at gold a match, %.1f goals%n", Places.NAME[p], won[p] * 100 / 6 / n, shots[p] / 6f / n, goals[p] / 6f / n);
    }
}
