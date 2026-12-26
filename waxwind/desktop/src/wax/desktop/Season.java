package wax.desktop;

import java.util.Random;
import wax.game.Journey;
import wax.sim.*;

/** Robot thumbs sail every race: what a tapper, a lazy pointer, a thoughtful beginner and a sharp sailor would get. */
public final class Season {
    static final int TAPPER = 0, LAZY = 1, STEADY = 2, SHARP = 3, LEARNT = 4;

    static Race sail(int race, int ease, int who, long seed, float[] out) {
        Race r = Journey.make(race, ease);
        Random n = new Random(seed);
        Boat b = r.boats[0];
        Rival mind = new Rival(b, who == SHARP ? 0.95f : who == LEARNT ? 0.6f : 0.35f, false, 0);
        b.skill = 1;
        final int[] c = new int[12];
        r.listener = new Race.Listener() {
            public void event(int k, Boat x, float ex, float ey) { if (x == r.boats[0]) c[k]++; }
        };
        float next = 0, wrong = 0, idle = 0;
        r.begin();
        float dt = 1 / 60f;
        while (r.place[0] == 0 && r.time < 420) {
            if (who == TAPPER) {
                next -= dt;
                if (next <= 0) {
                    // A finger landing anywhere on the glass, with the boat a third of the way from the end it sails away from.
                    Course.Gate g = r.next(b);
                    boolean up = g != null && g.y > b.y;
                    float fx = n.nextFloat() - 0.5f, fy = (n.nextFloat() - (up ? 0.33f : 0.67f)) * 2.1f;
                    Helm.point(b, Helm.into(r, b, (float) Math.atan2(fx, fy), Journey.reach(race)));
                    next = 0.7f + n.nextFloat() * 3.5f;
                    idle = 0;
                }
                if ((idle += dt) > Journey.patience(race)) Helm.alone(r, b);
            } else if (who == LAZY) {
                Course.Gate g = r.next(b);
                if (g != null) Helm.point(b, Helm.into(r, b, (float) Math.atan2(g.x - b.x, g.y - b.y), Journey.reach(race)));
            } else {
                // Decides like a rival, one that does not read the water unless the turtle's lessons were learnt; a beginner looks away now and then and points a little off.
                if (who != SHARP && n.nextFloat() < dt / 9) wrong = 1.5f;
                wrong -= dt;
                if (wrong <= 0) {
                    mind.think(r, dt);
                    if (who != SHARP && b.hug == 0) b.aim += 0.10f * U.sin(r.time * 0.9f + seed);
                }
            }
            r.step(dt);
        }
        out[0] = r.place[0] == 0 ? 99 : r.place[0];
        out[1] = r.time;
        for (int i = 0; i < c.length; i++) out[2 + i] = c[i];
        return r;
    }

    public static void main(String[] a) {
        final int ease = Integer.parseInt(a[0]), tries = Integer.parseInt(a[1]);
        String[] names = {"tapper", "lazy", "steady", "sharp"};
        System.out.println("race  | mean place, share of wins, seconds for: tapper, lazy, steady, sharp | tacks bumps fouls ground (steady)");
        final String[] rows = new String[Journey.RACES];
        java.util.stream.IntStream.range(0, Journey.RACES).parallel().forEach(race -> {
            StringBuilder s = new StringBuilder(String.format("%2d x%d |", race + 1, Journey.rivals(race)));
            float[] o = new float[14];
            String extra = "";
            for (int who = 0; who < 4; who++) {
                float p = 0, w = 0, t = 0;
                float[] sum = new float[14];
                for (int k = 0; k < tries; k++) {
                    sail(race, ease, who, k * 77 + 5, o);
                    p += Math.min(o[0], Journey.rivals(race) + 1);
                    w += o[0] == 1 ? 1 : 0;
                    t += o[1];
                    for (int i = 0; i < 14; i++) sum[i] += o[i] / tries;
                }
                s.append(String.format("  %.1f %3.0f%% %3.0fs", p / tries, 100 * w / tries, t / tries));
                if (who == 2) extra = String.format(" | %.1f %.1f %.1f %.1f", sum[2 + Race.TACK], sum[2 + Race.BUMP], sum[2 + Race.FOUL], sum[2 + Race.GROUND]);
            }
            rows[race] = s + extra;
        });
        for (String r : rows) System.out.println(r);
    }
}
