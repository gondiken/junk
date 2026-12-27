package chalk.desktop;

import chalk.sim.Bones;
import chalk.sim.Level;
import chalk.sim.World;
import java.util.Random;
import java.util.TreeMap;

/**
 * Somebody clumsy, dropped anywhere in every level, who taps ahead and now and then draws a short line.
 * Tells where she kept running on the spot, sat below the picture, or stood on something that sinks and could neither get away nor fall.
 */
public final class Stuck {
    public static void main(String[] a) throws Exception {
        Desk d = new Desk();
        Bones bones = new Bones(d.file("beasts.bin"));
        int all = 0;
        for (Level l : Level.read(new String(d.file("levels.txt"), "UTF-8"))) {
            TreeMap<String, Integer> found = new TreeMap<String, Integer>();
            for (int seed = 0; seed < 40; seed++) {
                Random r = new Random(seed);
                World w = new World(l, bones, 6);
                w.lv.chase = 0;
                w.girl.x = l.len * r.nextFloat();
                w.girl.y = 9;
                w.girl.path = null;
                w.girl.moved = true;
                float still = 0, low = 0, ox = 0, oy = 0;
                boolean ran = false, sank = false;
                for (int i = 0; i < 120 * 40 && !w.done; i++) {
                    if (i % 90 == 0 && w.girl.dead <= 0) {
                        float gx = w.girl.x + (r.nextInt(4) == 0 ? -1 : 1) * 9 * r.nextFloat(), gy = Math.max(-1.5f, w.girl.y - 2 + 6 * r.nextFloat());
                        if (r.nextInt(6) == 0) {
                            w.drawStart(w.girl.x + .5f, w.girl.y + .3f);
                            w.drawTo(w.girl.x + (gx - w.girl.x) * .5f, gy);
                            w.drawEnd();
                        } else w.go(gx, gy);
                    }
                    w.step();
                    w.news.clear();
                    w.scrubs.clear();
                    boolean here = w.girl.dead <= 0 && w.girl.path != null && w.girl.stun <= 0;
                    if (here && w.girl.run > .6f && Math.hypot(w.girl.x - ox, w.girl.y - oy) < .002f) still += World.DT; else still = 0;
                    if (here && w.girl.y < -1.95f) low += World.DT; else low = 0;
                    ox = w.girl.x;
                    oy = w.girl.y;
                    String at = " at " + Math.round(ox) + " " + Math.round(oy);
                    if (still > .4f && !ran) { ran = true; put(found, "runs on the spot" + at); }
                    if (low > 2.5f && !sank) { sank = true; put(found, "stays below the picture" + at); }
                }
            }
            all += found.size();
            System.out.println(l.id + " " + l.name + " " + (found.isEmpty() ? "fine" : "FAIL " + found));
        }
        System.out.println(all + " places");
    }
    private static void put(TreeMap<String, Integer> m, String k) { m.put(k, m.containsKey(k) ? m.get(k) + 1 : 1); }
}
