package bone.game;

import bone.sim.*;

/** Does the red mark on a pass tell the truth, and does looking at it pay? Two hands that only pass across and shoot at once: one looks, one doesn't. */
public final class Passes {
    static final class Passer extends Robots.Hand {
        final boolean looks;
        /** For each tenth of a metre of room: passes, and those a rival cut out. */
        final int[][] bin;
        Skater to;
        int at = -1, flips;
        float carried, open;
        boolean was;

        Passer(Match m, boolean looks, int seed, int[][] bin) { super(m, 4, seed); this.looks = looks; this.bin = bin; }

        void run(float dt) {
            wait -= dt;
            for (Match.Event e : m.events) {
                if (at < 0) break;
                if ((e.what == Match.CATCH || e.what == Match.STEAL) && m.carrier != null) { bin[at][0]++; if (m.carrier.side == 1) bin[at][1]++; at = -1; }
                else if (e.what == Match.SHOT) { bin[at][0]++; at = -1; }
            }
            m.events.clear();
            if (m.state != Match.PLAY || m.me == null) { at = -1; super.run(dt); return; }
            m.holding = U.len(m.steerX, m.steerZ) > 0.05f;
            float g = -m.rink.goal;
            Skater me = m.me;
            if (had != m.carrier) { had = m.carrier; with = 0; }
            with += dt;
            if (m.carrier == me) {
                boolean now = false;
                for (Skater s : m.all) if (s.side == 0 && s != me && s.out <= 0 && m.free(s)) now = true;
                carried += dt;
                if (now) open += dt;
                if (now != was) flips++;
                was = now;
                float in = me.z - g;
                if (in < 9 && with > 0.45f && wait < 0) {
                    Skater b = null;
                    for (Skater s : m.all) if (s.side == 0 && s != me && s.out <= 0 && (!looks || m.free(s)) && (b == null || Math.abs(s.x - me.x) > Math.abs(b.x - me.x))) b = s;
                    if (b != null) {
                        at = (int) U.clamp(10 + 10 * m.room(b), 0, 39);
                        tap(b.x, b.z);
                        wait = 0.3f;
                        return;
                    }
                    if (in < 4) { flick(0.9f - m.px, g - m.pz, 0.8f); wait = 0.4f; return; }
                }
                steer(-me.x * 0.1f + (me.x < 0 ? -0.3f : 0.3f), in < 4 ? -0.1f : -1);
            } else if (m.coming()) {
                m.steerX = m.steerZ = 0;
                if (m.ready <= 0 && m.goingTo.z - g < 10 && m.flying > 0.25f) flick((m.pvx > 0 ? 0.95f : -0.95f) - me.x, g - me.z, 0.8f);
            } else chase();
        }
    }

    public static void main(String[] a) {
        final int n = Integer.parseInt(a[0]);
        for (final boolean looks : new boolean[]{false, true}) {
            final int[] won = new int[3];
            final float[] time = new float[3];
            final int[][][] bins = new int[36][40][2];
            java.util.stream.IntStream.range(0, 36).parallel().forEach(i -> {
                Rivals.Team t = Rivals.ALL[i];
                int w = 0;
                for (int s = 0; s < n; s++) {
                    Match m = new Match(Places.rink(i / 6, i % 6), Robots.three(i), t.kinds, App.home(), t.style, App.PERIOD, s * 131 + i);
                    Passer h = new Passer(m, looks, s + i, bins[i]);
                    while (m.state != Match.OVER && m.tick < 120 * 700) {
                        h.run(1 / 60f);
                        m.run(1 / 60f);
                        if (m.state == Match.BREAK && m.time > 0.5f) m.next();
                    }
                    if (m.score[0] > m.score[1]) w++;
                    synchronized (time) { time[0] += h.carried; time[1] += h.open; time[2] += h.flips; }
                }
                synchronized (won) { won[i / 12] += w; }
            });
            System.out.printf("%s wins %d%% %d%% %d%%%n", looks ? "looks first" : "blind", won[0] * 100 / 12 / n, won[1] * 100 / 12 / n, won[2] * 100 / 12 / n);
            System.out.printf("  a way is free %.0f%% of the time with the puck, changing every %.1f s%n", 100 * time[1] / time[0], time[0] / time[2]);
            StringBuilder b = new StringBuilder("  room in metres, passes, cut out:");
            int[] red = new int[2], free = new int[2];
            for (int k = 0; k < 40; k += 3) {
                int p = 0, c = 0;
                for (int j = k; j < Math.min(40, k + 3); j++) for (int[][] q : bins) { p += q[j][0]; c += q[j][1]; int[] r = j < 10 + 10 * Match.FREE ? red : free; r[0] += q[j][0]; r[1] += q[j][1]; }
                if (p > 0) b.append(String.format("  %.1f %d %d%%", k / 10f - 1, p, 100 * c / p));
            }
            System.out.println(b);
            System.out.printf("  marked red: %d%% of %d cut out; marked free: %d%% of %d%n", 100 * red[1] / Math.max(1, red[0]), red[0], 100 * free[1] / Math.max(1, free[0]), free[0]);
        }
    }
}
