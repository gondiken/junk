package ashore.game;

import ashore.sim.*;
import java.io.File;

/** Pictures of a fight as the test player plays it: Duel folder stretch free|tear seconds-between-pictures. */
public final class Duel {
    public static void main(String[] q) throws Exception {
        final File dir = new File(q[0]); dir.mkdirs(); ashore.desktop.DesktopGl g = new ashore.desktop.DesktopGl(330, 693); final ashore.gfx.Files f = ashore.desktop.Zoo.files();
        App a = new App(new Platform() { public byte[] file(String m) { return f.file(m); } public String load() { return null; } public void save(String t) { } public void tick(float s) { } public void exit() { } }); a.resized(330, 693); a.created(g); a.resized(330, 693); int n = Integer.parseInt(q[1]); a.play(n); while (a.busy()) a.frame(1 / 30f, 0);
        World w = a.world; w.hearts = 20; Bot b = new Bot(w, .2f, 6, 3); b.frees = q[2].equals("free"); int every = (int) (Float.parseFloat(q[3]) * 30), k = 0; for (int i = 0; i < 30 * 150 && !w.won; i++) { b.step(); b.step(); boolean pic = i % every == every - 1; a.dry(!pic); a.frame(1 / 30f, 0); if (pic) javax.imageio.ImageIO.write(g.image(), "jpg", new File(dir, String.format("%02d_%03d.jpg", n, k++))); }
        System.out.println(n + " " + w.won + " " + w.time);
    }
}
