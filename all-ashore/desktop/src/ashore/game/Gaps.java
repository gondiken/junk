package ashore.game;

import ashore.sim.*;
import java.io.*;

/** Stands her at the foot of each deck, where the eye has the least room, and takes pictures: Gaps folder stretch... */
public final class Gaps {
    public static void main(String[] q) throws Exception {
        final File dir = new File(q[0]); dir.mkdirs(); ashore.desktop.DesktopGl g = new ashore.desktop.DesktopGl(300, 630); final ashore.gfx.Files f = ashore.desktop.Zoo.files();
        App a = new App(new Platform() { public byte[] file(String m) { return f.file(m); } public String load() { return null; } public void save(String t) { } public void tick(float s) { } public void exit() { } }); a.resized(300, 630); a.created(g); a.resized(300, 630); int k = 0;
        for (int i = 1; i < q.length; i++) { int n = Integer.parseInt(q[i]); a.stretch = -1; a.play(n); while (a.busy()) a.frame(1 / 30f, 0); World w = a.world; int done = 0; for (Level.Solid s : Levels.make(n).solids) { if (s.y1 < 2.5f || s.x1 - s.x0 < 3 || s.z1 - s.z0 < 1.5f || done > 2) continue; for (float d : new float[]{.5f, 2.2f}) { float x = (s.x0 + s.x1) / 2, z = s.z1 + d; if (w.floor(x, z, 9, .2f) > .3f || w.floor(x, z, 9, .2f) < -1) continue; w.home.x = w.safeX = x; w.home.z = w.safeZ = s.z1 - 1; w.home.y = s.y1 + .1f; w.safeY = s.y1; w.x = x; w.y = 0; w.z = z; w.vx = w.vy = w.vz = 0; w.state = World.GROUND; w.tide = World.DRY; w.tideT = 20; w.hearts = 9; for (int u = 0; u < 45; u++) { a.dry(u < 44); a.frame(1 / 30f, 0); } javax.imageio.ImageIO.write(g.image(), "jpg", new File(dir, String.format("%02d_%02d.jpg", n, k++))); done++; } } }
    }
}
