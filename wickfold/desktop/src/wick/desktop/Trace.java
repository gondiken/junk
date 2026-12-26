package wick.desktop;
import wick.sim.*;
/** Prints what the good shepherd sees, once a second: Trace valley from to. */
public final class Trace {
    public static void main(String[] a) throws Exception {
        Land l = Land.read(Season.text())[Integer.parseInt(a[0]) - 1];
        World w = new World(l, 1);
        Herder h = new Herder(w, w.dogs.get(0), l.duel ? 0 : -1, 1);
        for (int i = 0; i < Integer.parseInt(a[2]) * 60; i++) {
            h.step(); w.step(); w.told = 0;
            if (i % 60 == 0 && i / 60 >= Integer.parseInt(a[1])) {
                Dog d = w.dogs.get(0);
                StringBuilder s = new StringBuilder(String.format("%3d dog %.1f,%.1f v%.1f goal %.1f,%.1f left %.1f |", i / 60, d.x, d.y, d.speed(), h.goalX, h.goalY, d.left()));
                for (Beast b : w.flock) if (b.free()) s.append(String.format(" %.1f,%.1f f%.2f", b.x, b.y, b.fear));
                System.out.println(s);
            }
        }
    }
}
