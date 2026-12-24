package gilt.game;
import gilt.sim.*;
/** Plain numbers from the physics: how long tops spin, how far they lean, how fast they steer. */
public final class Lab {
    public static void main(String[] a) {
        for (double foot : new double[]{0.0015, 0.004, 0.008}) for (int hand = -1; hand < 2; hand += 2) {
            Dish d = new Dish().build();
            Top t = new Top(); t.foot = foot; t.hand = hand; t.build();
            t.place(0.05, -0.10, d.height(0.05, -0.1), -0.3, 0.5, 300);
            World w = new World(d, t);
            StringBuilder s = new StringBuilder("idle foot " + foot + " hand " + hand + ": ");
            double time = 0;
            while (!t.down && !t.out && time < 200) { w.run(0.05); time += 0.05; if (Math.round(time * 20) % 100 == 0) s.append(String.format("%.0f/%.0f/%.0f ", t.spin(), Math.toDegrees(t.lean()), 1000 * Math.hypot(t.p[0], t.p[1]))); }
            System.out.println(s + " -> " + (t.down ? "fell " : "out ") + time);
            // Steer back and forth.
            t.place(-0.1, 0, d.height(-0.1, 0), 0, 0, 300);
            time = 0; double far = 0, vmax = 0, lean = 0; int turns = 0; double first = 0;
            double side = 1;
            while (!t.down && !t.out && time < 200) { t.steer = true; t.tx = 0.11 * side; t.ty = 0; w.run(1 / 60.0); time += 1 / 60.0; if (t.p[0] * side > 0.09) { side = -side; turns++; if (first == 0) first = time; } vmax = Math.max(vmax, Math.hypot(t.v[0], t.v[1])); lean = Math.max(lean, t.lean()); far = Math.max(far, Math.abs(t.p[1])); }
            System.out.printf("   shuttle: first cross %.2fs, %d crossings, vmax %.2f, lean %.0f, off line %.0f mm, %s at %.1f%n", first, turns, vmax, Math.toDegrees(lean), far * 1000, t.out ? "out" : "fell", time);
            t.place(0, 0, 0, 0, 0, 300); t.thrust = true; t.thrustX = 1; double s0 = t.spin(), reach = 0; w.run(0.1); double v = Math.hypot(t.v[0], t.v[1]), s1 = t.spin();
            for (int i = 0; i < 60; i++) { w.run(1 / 60.0); reach = Math.max(reach, t.p[0]); }
            System.out.printf("   thrust: v %.2f spin %.0f->%.0f reach %.0f mm %s%n", v, s0, s1, reach * 1000, t.out ? "OUT" : "");
        }
        // Hits: one thrusts into the other standing in the middle.
        for (int same = -1; same < 2; same += 2) for (double off : new double[]{0, 0.015, -0.015, 0.03}) {
            Dish d = new Dish().build();
            Top p = new Top().build(), r = new Top(); r.hand = same; r.build();
            World w = new World(d, p, r);
            p.place(-0.11, off, d.height(-0.11, off), 0, 0, 280); r.place(0, 0, 0, 0, 0, 280);
            p.thrust = true; p.thrustX = 1;
            final double[] big = new double[2]; final int[] cnt = {0};
            w.ear = new World.Listener() {
                public void hit(Top a, Top b, double x, double y, double z, double j, double rub) { cnt[0]++; big[0] = Math.max(big[0], j); big[1] = Math.max(big[1], rub); }
                public void scrape(Top a, double x, double y, double z, double s) {} public void gone(Top a) {} public void fell(Top a) {} };
            double reach = 0, lean = 0;
            for (int i = 0; i < 90; i++) { w.run(1 / 60.0); reach = Math.max(reach, Math.hypot(r.p[0], r.p[1])); lean = Math.max(lean, r.lean()); }
            System.out.printf("hit same=%d off=%.3f: hits %d J %.3f rub %.3f; spins %.0f %.0f; rival reached %.0f mm lean %.0f %s | me %s%n", same, off, cnt[0], big[0], big[1], p.spin(), r.spin(), reach * 1000, Math.toDegrees(lean), r.out ? "OUT" : "", p.out ? "OUT" : "in");
        }
    }
}
