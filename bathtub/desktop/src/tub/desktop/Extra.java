package tub.desktop;

import java.util.Set;
import tub.sim.House;
import tub.sim.Maker;
import tub.sim.Night;
import tub.sim.Solver;

/** Makes the first extra nights and says how long that takes: Extra COUNT. */
public final class Extra {
    public static void main(String[] a) {
        long worst = 0, sum = 0; int n = Integer.parseInt(a[0]), three = 0, sleeper = 0; for (int i = 0; i < n; i++) {
            long t = System.nanoTime(); Night x = Maker.night(i); t = (System.nanoTime() - t) / 1000000; worst = Math.max(worst, t); sum += t; if (x.sleeper) sleeper++; if (x.things.size() == 3) three++;
            Set<String> s = Solver.answers(x, House.ROOMS); if (s.size() != 1) throw new RuntimeException("not fair " + i);
        }
        System.out.println(n + " extra nights, " + sum / n + " ms each, slowest " + worst + " ms, " + sleeper + " with bare feet, " + three + " with three things");
    }
}
