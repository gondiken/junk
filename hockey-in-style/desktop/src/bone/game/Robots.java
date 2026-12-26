package bone.game;

import bone.sim.*;

/** People made of numbers, playing every match of the road: Robots [matches each] [robot]. */
public final class Robots {
    static final float F = Float.parseFloat(System.getProperty("f", "0.25"));
    static final int DEF = Integer.getInteger("def", 1);
    static final String[] WHO = {"idle", "masher", "shooter", "runner", "learner", "planner", "tapper", "swiper", "watcher"};

    /** What this one does with its finger, called every 1/60 s. */
    static class Hand {
        final Match m;
        final int who;
        float wait, react, sx, sz;
        int n;
        Skater had;
        float with, seen;
        private float lift, wait2;

        Hand(Match m, int who, int seed) { this.m = m; this.who = who; n = seed * 1000; react = who == 5 ? 0.16f : 0.38f; }

        float r() { return U.hash(n++ * 7 + 3); }

        void run(float dt) {
            wait -= dt;
            if (m.state == Match.DRAW) {
                if (who == 0 || who > 6) return;
                if (who == 1 || who == 6) { if (wait < 0) { wait = 0.4f; flick(r() - 0.5f, r() - 0.5f, r()); } return; }
                if (m.dropped() > react * (0.8f + 0.5f * r())) flick(r() < 0.5f ? 1 : -1, -0.4f, 0.4f);
                return;
            }
            if (m.state != Match.PLAY || m.me == null) return;
            m.holding = U.len(m.steerX, m.steerZ) > 0.05f;
            float g = -m.rink.goal;
            Skater me = m.me;
            boolean mine = m.carrier == me;
            if (had != m.carrier) { had = m.carrier; with = 0; }
            with += dt;
            switch (who) {
                case 0: return;
                case 7:
                    // Never steers, never looks: swipes at either side of the goal whenever it has the puck near it.
                    if (mine && me.z - g < 9 && wait < 0) { wait = 1; flick((r() < 0.5f ? -0.95f : 0.95f) - m.px, g - m.pz, 0.8f); }
                    return;
                case 8:
                    // Never steers, but swipes as soon as it has seen gold.
                    if (mine && Math.max(m.open(0, -1), m.open(0, 1)) > 0.5f) seen += dt; else seen = 0;
                    if (seen > 0.25f && wait < 0) { wait = 0.5f; seen = 0; flick((m.open(0, -1) > m.open(0, 1) ? -0.95f : 0.95f) - m.px, g - m.pz, 0.7f); }
                    return;
                case 6:
                    // Never steers: only taps and swipes about, mostly up the screen.
                    if (wait > 0) return;
                    wait = 0.4f + 0.8f * r();
                    if (r() < 0.5f) flick(r() - 0.5f, -0.2f - 0.8f * r(), r()); else tap(12 * r() - 6, me.z + 16 * r() - 10);
                    return;
                case 1:
                    if (wait > 0) return;
                    wait = 0.25f + 0.5f * r();
                    m.steerX = 2 * r() - 1;
                    m.steerZ = 2 * r() - 1.4f;
                    if (r() < 0.45f) flick(r() - 0.5f, -0.2f - 0.8f * r(), r());
                    else tap(12 * r() - 6, me.z + 16 * r() - 10);
                    return;
                case 2: case 3: {
                    // Straight at goal and a hard shot as soon as it is near and a person could have seen it; without the puck, straight at it.
                    if (mine) {
                        steer(-me.x * 0.15f, g - me.z);
                        float from = who == 2 ? 11 : 5.5f;
                        if (U.len(me.x, me.z - g) < from && wait < 0 && with > 0.3f) { wait = 0.4f; flick((r() < 0.5f ? -0.9f : 0.9f) - m.px, g - m.pz, 0.9f); }
                    } else chase();
                    return;
                }
                default: plan(g, me, mine, dt);
            }
        }

        /** What reaches the rules; a hand with fingers does it on the glass. */
        void flick(float dx, float dz, float hard) { m.flick(dx, dz, hard); }

        void tap(float x, float z) { m.tap(x, z); }

        void steer(float x, float z) { float l = Math.max(1e-3f, U.len(x, z)); m.steerX = x / l; m.steerZ = z / l; }

        /** Two of them against this one: no team-mate is between the puck and our goal. */
        boolean alone() {
            for (Skater s : m.all) if (s.side == 0 && s != m.me && s.out <= 0 && s.z > m.pz + 0.5f) return false;
            return m.pz > -1;
        }

        void chase() {
            Skater me = m.me, near = m.nearest(0, null);
            // Lifts the finger for a moment when another one is much nearer.
            if (lift > 0) { lift -= 1 / 60f; m.steerX = m.steerZ = 0; m.holding = false; return; }
            if (near != me && near != null && U.len(near.x - m.px, near.z - m.pz) < U.len(me.x - m.px, me.z - m.pz) - 2.5f && wait2 < 0) { lift = 0.3f; wait2 = 1.2f; }
            wait2 -= 1 / 60f;
            float d = U.len(m.px - me.x, m.pz - me.z), t = Math.min(0.7f, d / 9);
            steer(m.px + m.pvx * t - me.x, m.pz + m.pvz * t - me.z);
            if (m.carrier != null && m.carrier.side == 1 && d < 2.2f && wait < 0) { wait = 0.9f; flick(m.px - me.x, m.pz - me.z, 0.5f); }
        }

        void plan(float g, Skater me, boolean mine, float dt) {
            boolean good = who == 5;
            if (mine) {
                float in = me.z - g, best = -9;
                int to = -1;
                float ol = m.open(0, -1), or = m.open(0, 1);
                if (with > react * 0.5f && Math.max(ol, or) > (good ? 0.5f : 0.7f) && in < 12) { flickAt(ol > or ? -0.95f : 0.95f, g, good ? 0.8f : 0.6f); return; }
                float close = 9;
                for (Skater o : m.all) if (o.side == 1 && o.free()) close = Math.min(close, U.len(o.x - m.px, o.z - m.pz));
                if (with > react) for (Skater s : m.all) {
                    if (s.side != 0 || s == me || s.out > 0) continue;
                    float lane = m.room(s) - Match.FREE, across = Math.abs(s.x - me.x), v = -m.rink.white(m.px, m.pz, s.x, s.z) * 0.4f;
                    if (lane < 0) continue;
                    if (in < 9 && s.z > g + 1.8f && s.z < g + 8) v += 0.25f * across - 0.03f * (s.z - g);
                    v += (me.z - s.z) * 0.06f;
                    if (close < 1.9f) v += 0.6f;
                    if (v > best) { best = v; to = s.number; }
                }
                if (to >= 0 && best > (good ? 0.55f : 0.75f)) { Skater s = m.all[to]; tap(s.x, s.z); return; }
                if (in < 4.5f && with > 0.8f) { flickAt(me.x > 0 ? -0.95f : 0.95f, g, 0.8f); return; }
                // Forward, away from whoever is in the way.
                float x = -me.x * 0.05f + (me.x < 0 ? -0.25f : 0.25f), z = -1;
                for (Skater o : m.all) if (o.side == 1 && o.free()) {
                    float dx = me.x - o.x, dz = me.z - o.z, d = U.len(dx, dz);
                    if (d < 3.4f && dz > -0.8f) { x += (dx >= 0 ? 1 : -1) * (3.4f - d) * 0.8f; }
                }
                if (Math.abs(me.x) > m.rink.w - 1.6f) x = -Math.signum(me.x);
                if (in < 4) z = -0.1f;
                steer(x, z);
            } else if (m.coming()) {
                m.steerX = m.steerZ = 0;
                float in = m.goingTo.z - g;
                if (m.ready <= 0 && in < 9 && m.flying > react * 0.6f && m.crossed > 0) {
                    // Played on at first touch, to the side it came from is where the keeper leaves; the far side is where it goes.
                    float side = m.pvx > 0 ? 0.95f : -0.95f;
                    flick(side - me.x, g - me.z, 0.8f);
                }
            } else if (m.carrier != null && m.carrier.side == 1 && DEF == 1) chase();
            else if (m.carrier != null && m.carrier.side == 1 && DEF == 5 && !alone()) chase();
            else if (m.carrier != null && m.carrier.side == 1 && DEF == 6) {
                // Rushes at the puck and lunges from anywhere.
                steer(m.px - me.x, m.pz - me.z);
                if (U.len(m.px - me.x, m.pz - me.z) < 3.6f && wait < 0) { wait = 0.9f; flick(m.px - me.x, m.pz - me.z, 0.5f); }
            }
            else if (m.carrier != null && m.carrier.side == 1 && DEF == 2) { m.steerX = m.steerZ = 0; }
            else if (m.carrier != null && m.carrier.side == 1 && DEF == 3) {
                // On the line to our goal, a stick's length away, and a lunge when he is close.
                Skater c = m.carrier;
                float gx = -m.px, gz = m.rink.goal - m.pz, l = Math.max(0.1f, U.len(gx, gz)), d = U.len(m.px - me.x, m.pz - me.z);
                float ex = m.px + gx / l * 1.5f + c.vx * 0.25f - me.x, ez = m.pz + gz / l * 1.5f + c.vz * 0.25f - me.z;
                if (d < 1.9f && wait < 0 && U.len(gx, gz) < 12) { wait = 1.4f; flick(m.px + c.vx * 0.15f - me.x, m.pz + c.vz * 0.15f - me.z, 0.5f); return; }
                if (U.len(ex, ez) < 0.3f) m.steerX = m.steerZ = 0; else steer(ex, ez);
            } else if (m.carrier != null && m.carrier.side == 1 && DEF == 7) {
                // Comes at him from the side of our goal, and lunges as soon as he is close.
                Skater c = m.carrier;
                float gx = -m.px, gz = m.rink.goal - m.pz, l = Math.max(0.1f, U.len(gx, gz)), d = U.len(m.px - me.x, m.pz - me.z), t = Math.min(0.7f, d / 9), k = Math.min(1.0f, d * 0.4f);
                steer(m.px + gx / l * k + c.vx * t - me.x, m.pz + gz / l * k + c.vz * t - me.z);
                if (d < 2.2f && wait < 0) { wait = 0.9f; flick(m.px - me.x, m.pz - me.z, 0.5f); }
            } else if (m.carrier != null && m.carrier.side == 1 && m.carrier.z > -2) {
                // Between the two, or out to the one with the puck when nobody else is near it.
                Skater c = m.carrier, o = null;
                float home = m.rink.goal, bd = 99;
                for (Skater s : m.all) if (s.side == 1 && s != c && s.out <= 0 && U.len(s.x, s.z - home) < bd) { bd = U.len(s.x, s.z - home); o = s; }
                float d = U.len(m.px - me.x, m.pz - me.z);
                if (d < 2.2f && wait < 0) { wait = good ? 1.2f : 0.9f; flick(m.px + c.vx * 0.15f - me.x, m.pz + c.vz * 0.15f - me.z, 0.5f); return; }
                float x = o == null ? c.x : U.mix(c.x, o.x, F), z = o == null ? c.z : U.mix(c.z, o.z, F) + 0.7f;
                float ex = x - me.x, ez = z - me.z;
                if (U.len(ex, ez) < 0.3f) m.steerX = m.steerZ = 0; else steer(ex, ez);
            } else chase();
        }

        void flickAt(float x, float z, float hard) { flick(x - m.px + (r() - 0.5f) * (who == 5 ? 0.3f : 0.9f), z - m.pz, hard); }
    }

    /** The three that a person has by then: the newest pieces, one page. */
    static Kind[] three(int match) {
        Kind[] k = {Kind.PAGE, Kind.PAGE, Kind.PAGE};
        int n = 0;
        for (int i = match - 1; i >= 0 && n < 2; i--) if (Gear.PRIZE[i] >= 5 && Gear.PRIZE[i] <= 9) k[n++] = Gear.kind(Gear.PRIZE[i]);
        return k;
    }

    static Match play(int match, int who, int seed, Kind[] mine, int[] sum) {
        Rivals.Team t = Rivals.ALL[match];
        Match m = new Match(Places.rink(match / 6, match % 6), mine, t.kinds, App.home(), t.style, App.PERIOD, seed * 131 + match);
        Hand h = new Hand(m, who, seed + match);
        while (m.state != Match.OVER && m.tick < 120 * 700) {
            h.run(1 / 60f);
            m.run(1 / 60f);
            m.events.clear();
            if (m.state == Match.BREAK && m.time > 0.5f) m.next();
        }
        if (sum != null) for (int[] g : m.goals) sum[g[0] * Lab.WHY.length + g[1]]++;
        return m;
    }

    public static void main(String[] a) {
        final int n = a.length > 0 ? Integer.parseInt(a[0]) : 6;
        for (int w = 0; w < WHO.length; w++) {
            if (a.length > 1 && !a[1].equals(WHO[w])) continue;
            final int who = w;
            final int[] won = new int[36], us = new int[36], them = new int[36], secs = new int[36];
            final int[][] sums = new int[36][2 * Lab.WHY.length];
            java.util.stream.IntStream.range(Integer.getInteger("from", 0), Integer.getInteger("to", 36)).parallel().forEach(i -> {
                for (int s = 0; s < n; s++) {
                    Match m = play(i, who, s + 1, three(i), sums[i]);
                    if (m.score[0] > m.score[1]) won[i]++;
                    us[i] += m.score[0];
                    them[i] += m.score[1];
                    secs[i] += m.tick / 120;
                }
            });
            StringBuilder o = new StringBuilder(String.format("%-8s", WHO[w]));
            for (int i = 0; i < 36; i++) o.append(i % 6 == 0 ? " |" : "").append(String.format("%4d", won[i] * 100 / n));
            o.append("\n   goals");
            for (int i = 0; i < 36; i++) o.append(i % 6 == 0 ? " |" : "").append(String.format("%2d-%1d", Math.round(us[i] / (float) n), Math.round(them[i] / (float) n)));
            int[] t = new int[2 * Lab.WHY.length];
            for (int[] s : sums) for (int i = 0; i < 2 * Lab.WHY.length; i++) t[i] += s[i];
            o.append("\n   why ");
            for (int i = 0; i < 2 * Lab.WHY.length; i++) o.append(i == Lab.WHY.length ? " | them " : "").append(Lab.WHY[i % Lab.WHY.length]).append(' ').append(t[i]).append(' ');
            int q = 0;
            for (int s : secs) q += s;
            o.append(" seconds ").append(q / 36 / n);
            System.out.println(o);
        }
    }
}
