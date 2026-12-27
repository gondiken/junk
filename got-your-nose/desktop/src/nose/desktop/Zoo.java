package nose.desktop;

import nose.game.Face;
import nose.gfx.*;
import nose.sim.*;
import java.io.File;

/** Portraits of the rivals: Zoo folder from to [width height] [open]. */
public final class Zoo {
    static void wall(Stage s, Rival r) { for (int i = 0; i < 3; i++) { s.dark[i] = r.wall[i]; s.mid[i] = r.wall[3 + i]; s.bright[i] = r.wall[6 + i]; } s.pattern = r.pattern; }
    public static void main(String[] a) throws Exception {
        int w = a.length > 3 ? Integer.parseInt(a[3]) : 300, h = a.length > 4 ? Integer.parseInt(a[4]) : 600; DesktopGl g = new DesktopGl(w, h); Stage s = new Stage(new Disk()); s.created(g); s.size(w, h); new File(a[0]).mkdirs();
        for (int n = Integer.parseInt(a[1]); n <= Integer.parseInt(a[2]); n++) {
            Rival r = Rivals.road(n); wall(s, r); Face p = new Face(s, r.head), l = new Face(s, "lemon"); for (int i = 0; i < 7; i++) p.worn[i] = Part.KINDS[r.wears[i]].shape; Proof.dress(l, "hair-leaves", "eye-plain", "nose-pear", "cheek-apple", "teeth-corn"); p.y = .62f; p.z = .35f; p.open = n % 2 == 0 ? .8f : 0; p.smile = .6f; p.gazeX = -.2f; p.gazeY = -.3f; l.head.neck = null; l.x = -.72f; l.y = -1.98f; l.z = -3.3f; l.size = .66f; l.gazeX = .2f; l.gazeY = .4f; l.smile = .5f;
            for (int i = 0; i < 60; i++) { p.step(1 / 60f); l.step(1 / 60f); } s.clear(); s.camera(); p.draw(); l.draw();
            for (int i = 0; i < 12; i++) { float[] m = M.id(); M.move(m, .35f + (i % 4) * .42f, -3.0f + (i / 4) * .5f, -2.5f); M.pitch(m, -.4f); M.size(m, Food.SIZE[i] * (Food.SHAPE[i].equals("chili") ? 1.4f : 1)); s.add(Food.SHAPE[i], m); }
            s.draw(-1); javax.imageio.ImageIO.write(g.image(), "jpg", new File(a[0], String.format("%02d.jpg", n)));
        }
    }
}
