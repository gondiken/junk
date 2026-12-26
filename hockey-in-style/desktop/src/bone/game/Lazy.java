package bone.game;

import bone.sim.*;

/** Do lazy tricks beat the game? The learner as it is, the learner that never passes, and a clumsy hand that skates straight up and shoots blindly from afar, or always across the goal and then ahead. */
public final class Lazy {
    static final String[] WHO = {"learner", "no pass", "far shot", "crosser"};

    static final class Trick extends Robots.Hand {
        final int kind;
        float dir = 1, cut, lim;

        Trick(Match m, int kind, int seed) { super(m, 4, seed); this.kind = kind; }

        void tap(float x, float z) { if (kind != 1) super.tap(x, z); }

        void run(float dt) {
            if (kind < 2 || m.state != Match.PLAY || m.me == null) { super.run(dt); return; }
            wait -= dt;
            m.holding = true;
            float g = -m.rink.goal;
            Skater me = m.me;
            if (had != m.carrier) { had = m.carrier; with = cut = 0; lim = 0.3f + 0.5f * r(); }
            with += dt;
            if (m.carrier == me && kind == 3) {
                if (with < 0.35f) return;
                if (me.z - g > 5.2f && cut == 0) { dir = me.x > 0 ? -1 : 1; steer(-2.6f * dir - me.x, g + 4.5f - me.z); return; }
                cut += dt;
                steer(dir, (g + 3.6f - me.z) * 0.5f);
                if (cut > lim) { cut = 0; flick(dir * 0.95f - m.px + r() - 0.5f, g - m.pz, 0.3f + 0.6f * r()); }
                return;
            }
            if (kind == 3) {
                if (m.coming()) { m.steerX = m.steerZ = 0; m.holding = false; } else chase();
                return;
            }
            if (m.carrier == me) {
                steer(0, -1);
                if (me.z - g < 17 && with > 0.3f) flick((r() < 0.5f ? -0.95f : 0.95f) - m.px + (r() - 0.5f) * 1.2f, g - m.pz, 1);
                return;
            }
            steer(m.px - me.x, m.pz - me.z);
            if (m.carrier != null && U.len(m.px - me.x, m.pz - me.z) < 2.6f && wait < 0) { wait = 0.9f + 0.5f * r(); flick(m.px - me.x + r() - 0.5f, m.pz - me.z + r() - 0.5f, 0.5f); }
        }
    }

    public static void main(String[] a) {
        final int n = Integer.parseInt(a[0]);
        for (int k = 0; k < WHO.length; k++) {
            final int kind = k;
            final int[] won = new int[6], us = new int[6], them = new int[6], how = new int[6], shots = new int[2], their = new int[6];
            java.util.stream.IntStream.range(0, 36).parallel().forEach(i -> {
                for (int s = 0; s < n; s++) {
                    Rivals.Team t = Rivals.ALL[i];
                    Match m = new Match(Places.rink(i / 6, i % 6), Robots.three(i), t.kinds, App.home(), t.style, App.PERIOD, (s + 5) * 131 + i);
                    Robots.Hand h = new Trick(m, kind, s + i);
                    int sh = 0, st = 0;
                    while (m.state != Match.OVER && m.tick < 120 * 700) {
                        h.run(1 / 60f);
                        m.run(1 / 60f);
                        for (Match.Event e : m.events) { if (e.what == Match.SHOT && e.side == 1) sh++; if (e.what == Match.STEAL && e.side == 0) st++; }
                        m.events.clear();
                        if (m.state == Match.BREAK && m.time > 0.5f) m.next();
                    }
                    synchronized (won) {
                        if (m.score[0] > m.score[1]) won[i / 6]++;
                        us[i / 6] += m.score[0];
                        them[i / 6] += m.score[1];
                        shots[0] += sh;
                        their[i / 6] += sh;
                        shots[1] += st;
                        for (int[] g : m.goals) if (g[0] == 0) how[g[1] != Match.SLID ? g[1] == Match.EDGE ? 5 : 0 : g[4] == 1 ? 4 : g[5] == 0 ? 0 : g[5]]++;
                    }
                }
            });
            StringBuilder o = new StringBuilder(String.format("%-9s", WHO[k]));
            for (int i = 0; i < 6; i++) o.append(String.format(" %4d%% %.1f-%.1f (%.0f)", won[i] * 100 / 6 / n, us[i] / 6f / n, them[i] / 6f / n, their[i] / 6f / n));
            int all = Math.max(1, java.util.Arrays.stream(how).sum());
            o.append(String.format("  goals: across %d%%, after a pass %d%%, won the puck %d%%, round him %d%%, corner %d%%, other %d%%; a match: rival shots %.1f, pucks won %.1f", how[4] * 100 / all, how[1] * 100 / all, how[2] * 100 / all, how[3] * 100 / all, how[5] * 100 / all, how[0] * 100 / all, shots[0] / 36f / n, shots[1] / 36f / n));
            System.out.println(o);
        }
    }
}
