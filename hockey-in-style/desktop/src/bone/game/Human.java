package bone.game;

import bone.sim.*;
import java.util.ArrayDeque;

/**
 * How hard are the teams for somebody with ordinary hands? The learner, but everything it does comes a quarter of a second late and its
 * swipes go up to eight degrees astray. Human matches: wins against every team. Human matches from to: also with these teams made better or worse.
 * -Dlate=0.5 -Dastray=22 are the hands of a small child, -Dgentle=true is the switch for gentle rivals.
 */
public final class Human {
    static final float LATE = Float.parseFloat(System.getProperty("late", "0.25")), ASTRAY = Float.parseFloat(System.getProperty("astray", "8")), REST = 0.25f;
    static final boolean GENTLE = Boolean.getBoolean("gentle");

    static final class Hands extends Robots.Hand {
        private static final class Plan { float when, x, z, hard; int state; Skater mate; boolean right; }

        private final ArrayDeque<float[]> steps = new ArrayDeque<>();
        private Plan plan;
        private float now, rest, sx, sz;
        private int dice;

        Hands(Match m, int seed) { super(m, 4, seed); dice = seed * 77; }

        private int state() { return m.carrier == m.me ? 0 : m.coming() ? 1 : 2; }

        private void think(Skater mate, float x, float z, float hard) {
            if (plan != null || now < rest) return;
            plan = new Plan();
            plan.when = now + LATE;
            plan.x = x;
            plan.z = z;
            plan.hard = hard;
            plan.mate = mate;
            plan.state = state();
            plan.right = (m.carrier == m.me ? m.px : m.me.x) + x > 0;
        }

        @Override void flick(float x, float z, float hard) {
            if (m.state == Match.DRAW) super.flick(x, z, hard);
            else think(null, x, z, hard);
        }

        @Override void tap(float x, float z) {
            Skater best = null;
            for (Skater s : m.all) if (s.side == 0 && s != m.me && (best == null || U.len(s.x - x, s.z - z) < U.len(best.x - x, best.z - z))) best = s;
            think(best, 0, 0, 0);
        }

        @Override void run(float dt) {
            now += dt;
            super.run(dt);
            steps.add(new float[]{now + LATE * 0.7f, m.steerX, m.steerZ});
            while (!steps.isEmpty() && steps.peek()[0] <= now) { float[] s = steps.poll(); sx = s[1]; sz = s[2]; }
            m.steerX = sx;
            m.steerZ = sz;
            m.holding = U.len(sx, sz) > 0.05f;
            if (plan == null || plan.when > now) return;
            Plan p = plan;
            plan = null;
            rest = now + REST;
            if (m.me == null || m.state != Match.PLAY) return;
            // The puck has changed hands meanwhile: too late for this one.
            int state = state();
            if (state != p.state && !(p.state == 1 && state == 0)) return;
            if (p.mate != null) { super.tap(p.mate.x, p.mate.z); return; }
            float x, z;
            if (state == 2) {
                if (m.carrier == null || m.carrier.side != 1 || U.len(m.px - m.me.x, m.pz - m.me.z) > 2.8f) return;
                x = m.px + m.carrier.vx * 0.15f - m.me.x;
                z = m.pz + m.carrier.vz * 0.15f - m.me.z;
            } else {
                x = (p.right ? 0.95f : -0.95f) - (state == 0 ? m.px : m.me.x);
                z = -m.rink.goal - (state == 0 ? m.pz : m.me.z);
            }
            float to = U.atan2(x, z) + (U.hash(dice++ * 3) - 0.5f) * 2 * ASTRAY * U.PI / 180;
            super.flick(U.sin(to), U.cos(to), p.hard);
        }
    }

    static int wins(Rivals.Team t, int i, int n) {
        int won = 0;
        for (int s = 1; s <= n; s++) {
            Match m = new Match(Places.rink(i / 6, i % 6), Robots.three(i), t.kinds, App.home(), GENTLE ? t.style.gentle() : t.style, App.PERIOD, s * 131 + i);
            Hands h = new Hands(m, s + i);
            while (m.state != Match.OVER && m.tick < 84000) {
                h.run(1 / 60f);
                m.run(1 / 60f);
                m.events.clear();
                if (m.state == Match.BREAK && m.time > 0.5f) m.next();
            }
            if (m.score[0] > m.score[1]) won++;
        }
        return won * 100 / n;
    }

    public static void main(String[] a) {
        int n = Integer.parseInt(a[0]), from = a.length > 1 ? Integer.parseInt(a[1]) : 0, to = a.length > 2 ? Integer.parseInt(a[2]) : 36;
        float[] by = a.length > 1 ? new float[]{-0.6f, -0.45f, -0.3f, -0.15f, 0} : new float[]{0};
        Rivals.Team[][] t = new Rivals.Team[by.length][];
        for (int j = 0; j < by.length; j++) t[j] = Rivals.make(by[j]);
        int[][] won = new int[36][by.length];
        java.util.stream.IntStream.range(from * by.length, to * by.length).parallel().forEach(k -> won[k / by.length][k % by.length] = wins(t[k % by.length][k / by.length], k / by.length, n));
        for (int i = from; i < to; i++) System.out.printf("%2d %-15s %s%n", i + 1, t[0][i].name, java.util.Arrays.toString(won[i]));
    }
}
