package chalk.desktop;

import chalk.sim.*;
import java.util.Random;

/** Taps from platform to platform where they sink or swing, now quickly, now dawdling. Counts how her jumps end: Dawdle 22 25 ... With -Dlog=true it tells about each miss. */
public final class Dawdle {
    public static void main(String[] a) throws Exception {
        Desk d = new Desk();
        Bones bones = new Bones(d.file("beasts.bin"));
        for (Level l : Level.read(new String(d.file("levels.txt"), "UTF-8"))) {
            if (!java.util.Arrays.asList(a).contains(l.id)) continue;
            int jumps = 0, missed = 0, let = 0;
            for (int seed = 0; seed < 60; seed++) {
                Random r = new Random(seed);
                World w = new World(l, bones, 6);
                w.lv.chase = 0;
                w.foes.clear();
                float wait = 0, x0 = 0, y0 = 0, deep = 0;
                Path from = null, was = null;
                for (int i = 0; i < 120 * 60 && !w.done; i++) {
                    Girl g = w.girl;
                    if (g.dead > 0) { was = null; from = null; w.step(); w.news.clear(); continue; }
                    if ((wait -= World.DT) < 0 && g.path != null) { w.go(g.x + 3 + 5 * r.nextFloat(), g.y + 3 * r.nextFloat()); wait = .2f + 1.6f * r.nextFloat() * r.nextFloat(); }
                    if (g.path != null) { if (from != null) { jumps++; from = null; } was = g.path; x0 = g.x; y0 = g.y; deep = g.path.kind == Path.NOTE ? g.path.hy - g.y : 0; }
                    w.step();
                    if (was != null && g.path == null && from == null) from = was;
                    for (float[] n : w.news) if (n[0] == World.FELL) { boolean bottom = from != null && from.kind == Path.NOTE && deep >= from.sink - .05f; if (bottom) let++; else { missed++; if (Boolean.getBoolean("log")) System.out.printf("  seed %d from %.1f %.1f (kind %d, %.1f down) wanted %.1f %.1f fell at %.1f%n", seed, x0, y0, from == null ? -1 : from.kind, deep, g.gx, g.gy, n[1]); } from = null; was = null; }
                    w.news.clear();
                }
            }
            System.out.println(l.id + " jumps that landed " + jumps + ", missed " + missed + ", stood until the platform let go " + let);
        }
    }
}
