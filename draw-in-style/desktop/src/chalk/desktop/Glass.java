package chalk.desktop;

import chalk.game.Stage;
import chalk.game.Text;
import chalk.gfx.Chalk;
import chalk.sim.Bones;
import chalk.sim.Level;
import chalk.sim.World;
import java.util.Arrays;

/** Walks the written way of each level through real touches on the glass, and tells which ones fell outside it: Glass 11 12 ... With -Dless=2 she starts with less chalk, to see how much is to spare. */
public final class Glass {
    public static void main(String[] a) throws Exception {
        DesktopGl gl = new DesktopGl(200, 90);
        Desk d = new Desk();
        Chalk c = new Chalk(gl);
        byte[] beasts = d.file("beasts.bin");
        Bones bones = new Bones(beasts);
        for (Level l : Level.read(new String(d.file("levels.txt"), "UTF-8"))) {
            if (a.length > 0 && !Arrays.asList(a).contains(l.id) || l.boss) continue;
            World w = new World(l, bones, -Math.min(l.hair, Float.parseFloat(System.getProperty("less", "0"))));
            Stage s = new Stage(c, d, bones, beasts, new Text(c, d), new Stage.Host() {
                public void heard(int k, float x, float v) { }
                public void buzz(float v) { }
            });
            s.size(1000, 450);
            s.open(w);
            Bot bot = new Bot(w, s, Float.parseFloat(System.getProperty("jitter", "0")), 1);
            boolean log = Boolean.getBoolean("log");
            String was = "";
            while (bot.frame(1 / 60f) && bot.real < 150) {
                if (!log || bot.now.equals(was)) continue;
                was = bot.now;
                System.out.printf("  %5.1f %-34s at %.1f %.1f hair %s hits %d falls %d%n", bot.real, was, w.girl.x, w.girl.y, Arrays.toString(w.hair), w.hits, w.falls);
            }
            System.out.println(l.id + " " + (w.done ? "ok" : "FAIL " + bot.fail) + " " + Math.round(bot.real) + "s used " + Math.round(w.used * 10) / 10f + " " + bot.outside);
        }
    }
}
