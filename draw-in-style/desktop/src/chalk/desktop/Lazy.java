package chalk.desktop;

import chalk.sim.Bones;
import chalk.sim.Level;
import chalk.sim.World;

/** Somebody who only taps where the way out is and never draws: how far does that go, and does she ever walk through a wall? */
public final class Lazy {
    public static void main(String[] a) throws Exception {
        Desk d = new Desk();
        Bones bones = new Bones(d.file("beasts.bin"));
        for (Level l : Level.read(new String(d.file("levels.txt"), "UTF-8"))) {
            if (l.boss) continue;
            World w = new World(l, bones, 0);
            float far = 0, t = 0;
            String inside = "";
            for (int i = 0; !w.done && t < 60; i++, t += World.DT) {
                if (i % 30 == 0 && !w.girl.going) w.go(Math.min(l.ex, w.girl.x + 9), Math.abs(l.ex - w.girl.x) < 9 ? l.ey : w.girl.y);
                w.step();
                w.news.clear();
                w.scrubs.clear();
                far = Math.max(far, w.girl.x);
                if (w.girl.dead <= 0 && w.solid(w.girl.x, w.girl.y + .5f) && inside.isEmpty()) inside = String.format(" INSIDE A WALL at %.1f %.1f", w.girl.x, w.girl.y);
            }
            System.out.printf("%s %-24s %s got to %.0f of %.0f, falls %d hits %d%s%n", l.id, l.name, w.done ? "DONE" : "no  ", far, l.ex, w.falls, w.hits, inside);
        }
    }
}
