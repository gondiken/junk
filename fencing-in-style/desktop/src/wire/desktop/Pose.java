package wire.desktop;

import java.io.File;
import javax.imageio.ImageIO;
import wire.gfx.*;
import wire.sim.*;

/** Draws a duel between two robots at chosen seconds: Pose out.png w h place rival second [second ...] */
public final class Pose {
    public static void main(String[] v) throws Exception {
        int W = Integer.parseInt(v[1]), H = Integer.parseInt(v[2]); DesktopGl gl = new DesktopGl(W, H); Stage s = new Stage(new Desk()); s.created(gl); s.size(W, H); s.place(Integer.parseInt(v[3]));
        Rival r = Rival.ALL[Integer.parseInt(v[4]) - 1]; final Duel d = new Duel(new Kit(), r.kit); r.shelf(d); d.start(); s.left = d.left; s.right = d.right; Brain a = new Brain(d, 0, Rival.ALL[14].habit, 3), b = new Brain(d, 1, r.habit, 5);
        Look l0 = new Look(), l1 = new Look(); l1.color = 0x1f7a86; l1.metal = 0x5b3420; l1.polish = .7f; l1.nose = 3; l1.hair = 1; l1.beard = 1; l1.cheer = 1; final Body p = new Body(l0, 1, 0), q = new Body(l1, -1, 2);
        d.watch = new Duel.Watcher() { public void event(int k, int w) { if (k == Duel.E_HIT) (w == 0 ? q : p).quiver(1); if (k == Duel.E_PARRY) { p.ring(9); q.ring(9); } } };
        int at = 2; float mood = 0; int n = 0; double t = 0; for (int i = 5; i < v.length; i++) {
            if (v[i].equals("title")) { s.begin(); s.letters.write(s.live, "Fencing in Style", -2.2f, 1.7f, 0.12f, 0.55f, 0.02f, 1); s.end(); ImageIO.write(gl.image(), "png", new File(v[0].replace(".png", "t.png"))); continue; }
            if (v[i].startsWith("zoom")) { String[] z = v[i].split(","); s.wide = Float.parseFloat(z[1]); s.cy = Float.parseFloat(z[2]); at = Integer.parseInt(z[3]); p.masked = q.masked = z[4].equals("m"); p.mood = Float.parseFloat(z[5]); q.mood = -p.mood; mood = p.mood; continue; }
            double to = Double.parseDouble(v[i]); while (t < to) { a.step(Duel.DT); b.step(Duel.DT); d.step(); p.mood = mood; q.mood = -mood; p.follow(d.f[0], d.f[1].body(), Duel.DT, 0); q.follow(d.f[1], d.f[0].body(), Duel.DT, 0); t += Duel.DT; }
            s.cx = at == 2 ? (d.f[0].x + d.f[1].x) / 2 : d.f[at].x; s.begin(); p.bend(s.live); q.bend(s.live); s.end(); ImageIO.write(gl.image(), "png", new File(v[0].replace(".png", n++ + ".png")));
            System.out.println(to + " " + d.f[0].act + " " + d.f[1].act + " verts " + s.live.verts + " idx " + s.live.count);
        }
    }
}
