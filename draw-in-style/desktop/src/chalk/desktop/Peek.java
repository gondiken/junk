package chalk.desktop;

import chalk.game.Stage;
import chalk.game.Text;
import chalk.gfx.Chalk;
import chalk.sim.Bones;
import chalk.sim.Foe;
import chalk.sim.Level;
import chalk.sim.World;

/** What goes on in a level while a test finger plays it: Peek level from till step. */
public final class Peek {
    public static void main(String[] a) throws Exception {
        Desk d = new Desk();
        Chalk c = new Chalk(new DesktopGl(200, 90));
        byte[] beasts = d.file("beasts.bin");
        Bones bones = new Bones(beasts);
        World w = null;
        for (Level l : Level.read(new String(d.file("levels.txt"), "UTF-8"))) if (l.id.equals(a[0])) w = new World(l, bones, 0);
        Stage s = new Stage(c, d, bones, beasts, new Text(c, d), new Stage.Host() {
            public void heard(int k, float x, float v) { }
            public void buzz(float v) { }
        });
        s.size(1000, 450);
        s.open(w);
        Bot bot = new Bot(w, s, 0, 1);
        float from = Float.parseFloat(a[1]), till = Float.parseFloat(a[2]), step = Float.parseFloat(a[3]), next = from;
        while (bot.real < till && bot.frame(1 / 60f)) {
            if (bot.real < next) continue;
            next += step;
            StringBuilder o = new StringBuilder(String.format("%.2f %s | girl %.2f %.2f v %.1f %s%s wipe %.1f hair", bot.real, bot.now, w.girl.x, w.girl.y, w.girl.vy, w.girl.path == null ? "air " : "", w.girl.going ? "going" : "", w.wipe));
            for (float h : w.hair) o.append(String.format(" %.1f", h));
            if (Boolean.getBoolean("way")) {
                o.append(" at ").append(w.paths.indexOf(w.girl.path)).append(" way");
                for (chalk.sim.Nav.Go q : w.girl.way) o.append(String.format(" %d>%d@%.1f(%.1f %.1f)", q.how, w.paths.indexOf(q.path), q.s, q.path.px(q.s), q.path.py(q.s)));
            }
            for (Foe f : w.foes) if (Math.abs(f.x - w.girl.x) < 12) o.append(String.format(" [%s %.1f %.1f mode %d]", f.kind, f.x, f.y, f.mode));
            for (World.Dots t : w.dots) o.append(t.done ? " dots+" : " dots-");
            System.out.println(o);
        }
        System.out.println(bot.fail + " " + bot.outside);
    }
}
