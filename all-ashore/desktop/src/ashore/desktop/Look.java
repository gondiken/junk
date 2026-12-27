package ashore.desktop;

import ashore.gfx.*;
import java.io.File;
import java.nio.file.Files;

/** First pictures of the painter: the hero on the sand. Usage: Look out.png clip seconds yaw distance [w h] */
public final class Look {
    public static void main(String[] a) throws Exception {
        int w = a.length > 5 ? Integer.parseInt(a[5]) : 540, h = a.length > 6 ? Integer.parseInt(a[6]) : 960; ashore.gfx.Files f = new ashore.gfx.Files() { public byte[] file(String n) { try { return Files.readAllBytes(new File("assets", n).toPath()); } catch (Exception e) { throw new RuntimeException(e); } } };
        DesktopGl g = new DesktopGl(w, h); People p = new People(f); Paint pt = new Paint(f); pt.created(g); pt.size(w, h);
        pt.look = new Paint.Look().sky(-.5f, .06f, .35f, 1f, 0xfff0b0, 0xffb43a, 0xe8542c, 0xa03a68, 0x4a2468, 0x181c44).sun(-2.2f, .5f, 1.1f).air(0xa04868, .012f);
        float t = Float.parseFloat(a[2]), yaw = Float.parseFloat(a[3]), dist = Float.parseFloat(a[4]);
        Mesh m = new Mesh(); m.of(Mat.PLANK).at(-6, 1, 14, .3f, .1f, .2f).box(0, 0, 0, 5, 4, 12); m.at(0, 0, 0).of(Mat.RUST).rod(5, -1, 9, 6, 7, 10, .3f, .15f, 8); m.of(Mat.ROCK).ball(4, 0, 6, 1.2f, .7f, .9f, 8); java.util.List<Body> sc = m.chunks(12, .12f, 2.2f);
        String[] who = a.length > 7 ? a[7].split(",") : new String[]{"hero"}; Rig[] r = new Rig[who.length]; for (int i = 0; i < r.length; i++) { r[i] = new Rig(p.shape(who[i])); r[i].x = (i - (r.length - 1) / 2f) * 1.1f; r[i].yaw = yaw; }
        Pose o = new Pose(); People.Clip c = p.clip(a[1]); for (int k = 20; k >= 0; k--) { o.read(c, c.way > 0 ? t : t - k / 30f, c.way > 0); for (Rig q : r) q.solve(o, 1 / 30f); }
        pt.time = t + 3; float ty = dist < 1.5f ? p.shape(a.length > 7 ? a[7].split(",")[0] : "hero").joint[13] + .06f : 1; float[] e = {0, ty + .1f + dist * .12f, -dist}, to = {0, ty, 0}; pt.camera(e, to, .72f, 0); pt.shadows(0, 0, 4, 14); for (Body b : sc) pt.add(b, true);
        ashore.game.Actor[] ac = new ashore.game.Actor[who.length]; int[] ids = {ashore.sim.Levels.NETWIFE, ashore.sim.Levels.STOKER, ashore.sim.Levels.DIVER, ashore.sim.Levels.BELLGIRL, ashore.sim.Levels.FIDDLER, ashore.sim.Levels.SAILMAKER, ashore.sim.Levels.KEEPER, 20, 21, 30, 31, 33}; for (int i = 0; i < ac.length; i++) { for (int q : ids) { ashore.game.Actor x = ashore.game.Actor.friend(p, q); if (x.shape.name.equals(who[i])) ac[i] = x; } if (ac[i] == null) ac[i] = ashore.game.Actor.hero(p); }
        float[] fw = new float[6]; if (a.length > 8) for (int i = 0; i < 6; i++) fw[i] = Float.parseFloat(a[8].split(",")[i]); for (int i = 0; i < r.length; i++) { Body bd = People.own(p.shape(who[i])); People.face(p.shape(who[i]), bd, fw); pt.as(Paint.HER).add(bd, r[i].bones, ac[i].map, r[i].x, 1, 0, 0); } long n = System.nanoTime(); pt.frame(); javax.imageio.ImageIO.write(g.image(), "png", new File(a[0])); System.out.println((System.nanoTime() - n) / 1000000 + " ms, strokes " + pt.drawnStrokes + ", triangles " + pt.drawnTris);
    }
}
