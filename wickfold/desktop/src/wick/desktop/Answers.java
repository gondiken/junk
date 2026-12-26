package wick.desktop;

import java.util.Random;
import wick.sim.*;

/**
 * Every press must move the dog, unless it is as near as it can get; no rival may stand about while there is work;
 * and no valley may win itself. Words: the first valley, and the one after the last.
 */
public final class Answers {
    public static void main(String[] a) throws Exception {
        String text = Season.text();
        int from = a.length > 0 ? Integer.parseInt(a[0]) : 0, to = a.length > 1 ? Integer.parseInt(a[1]) : Land.read(text).length;
        for (int v = from; v < to; v++) {
            World w = new World(Land.read(text)[v], 3);
            Random r = new Random(v);
            Dog d = w.dogs.get(0);
            int none = 0, over = 0, taps = 600;
            for (int i = 0; i < taps; i++) {
                w.send(d, r.nextFloat() * w.land.w, r.nextFloat() * w.land.h);
                if (d.points() == 0) none++;
                for (int k = r.nextInt(200); k > 0; k--) step(w);
                w.over = 0;
                if (w.land.at(w.land.gorge, d.x, d.y) < 0 && w.land.shutToDog(d.x, d.y)) over++;
            }
            World idle = new World(Land.read(text)[v], 1);
            for (int i = 0; i < 60 * 120 && idle.over == 0; i++) step(idle);
            String said = String.format("%2d: %d of %d presses without an answer, %d times over the edge, untouched it %s",
                v + 1, none, taps, over, idle.over > 0 ? "WINS ITSELF" : "is not won");
            if (w.land.duel) said += String.format(", rival stood %.0f s at most", longestStop(text, v));
            System.out.println(said);
        }
    }

    private static void step(World w) {
        w.step();
        w.told = 0;
    }

    private static float longestStop(String text, int v) {
        float worst = 0;
        for (int q = 0; q < 10; q++) {
            Land l = Land.read(text)[v];
            World z = new World(l, q);
            Herder h = new Herder(z, z.rival, 1, l.rivalSkill);
            float still = 0, x = z.rival.x, y = z.rival.y;
            for (int i = 0; i < 60 * 150 && z.over == 0; i++) {
                if (i > q * 9) h.step();
                step(z);
                still += World.DT;
                if (Math.hypot(z.rival.x - x, z.rival.y - y) > 0.3) {
                    x = z.rival.x;
                    y = z.rival.y;
                    still = 0;
                }
                worst = Math.max(worst, still);
            }
        }
        return worst;
    }
}
