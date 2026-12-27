package ashore.desktop;

import ashore.game.*;
import ashore.gfx.*;
import ashore.sim.*;
import java.io.File;

/** Lets a test player play a stretch and saves pictures: Film folder level from to every [free] [w h]. */
public final class Film {
    public static void main(String[] a) throws Exception {
        int w = a.length > 6 ? Integer.parseInt(a[6]) : 360, h = a.length > 7 ? Integer.parseInt(a[7]) : 720; DesktopGl g = new DesktopGl(w, h); Paint pt = new Paint(Zoo.files()); pt.created(g); pt.size(w, h); final Scene s = new Scene(pt, new People(Zoo.files()), new Props()); int n = Integer.parseInt(a[1]); float from = Float.parseFloat(a[2]), to = Float.parseFloat(a[3]), every = Float.parseFloat(a[4]); int l = Levels.land(n);
        final World wd = new World(Levels.make(n), Robots.kit(l)); wd.ear = new World.Ear() { public void on(int e, float x, float y, float z, float how) { s.on(e, x, y, z, how); } }; Bot b = new Bot(wd, .15f, 4, 1); b.frees = a.length > 5 && a[5].equals("free"); s.enter(wd, Levels.within(n) / (float) Levels.COUNT[l]); new File(a[0]).mkdirs(); int k = 0; float next = from, dt = 1 / 30f; long q = 0; int m = 0;
        for (int f = 0; f * dt < to; f++) { if (!wd.won) { b.step(); } wd.step(); wd.step(); float t = f * dt; if (t < from - 1.5f) { s.time += dt; continue; } boolean shot = t >= next; long c = System.nanoTime(); s.pt.detail = 1; if (shot || t > from - .4f) s.frame(dt); else s.frame(dt); q += System.nanoTime() - c; m++; if (shot) { javax.imageio.ImageIO.write(g.image(), "jpg", new File(a[0], String.format("%03d.jpg", k++))); next += every; } }
        System.out.println(k + " pictures, " + q / Math.max(1, m) / 1000000 + " ms each, strokes " + pt.drawnStrokes + ", triangles " + pt.drawnTris);
    }
}
