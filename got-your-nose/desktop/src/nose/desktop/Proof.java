package nose.desktop;

import nose.game.Face;
import nose.gfx.*;
import java.io.File;

/** The approved picture, drawn by the game: Proof out.jpg [width height]. */
public final class Proof {
    public static void main(String[] a) throws Exception {
        int w = a.length > 1 ? Integer.parseInt(a[1]) : 540, h = a.length > 2 ? Integer.parseInt(a[2]) : 1080; DesktopGl g = new DesktopGl(w, h); Stage s = new Stage(new Disk()); s.created(g); s.size(w, h);
        Face p = new Face(s, "pineapple"), l = new Face(s, "lemon"); dress(p, "hair-pineapple", "eye-kiwi", "nose-strawberry", "cheek-apple", "teeth-corn"); dress(l, "hair-leaves", "eye-plain", "nose-pear", "cheek-apple", "teeth-corn"); l.worn[4] = l.worn[5] = null;
        p.x = 0; p.y = .62f; p.z = .35f; p.open = 1; p.gazeX = -.35f; p.gazeY = -.45f; p.browL = .2f; p.browR = .1f; l.head.neck = null; l.x = -.72f; l.y = -1.98f; l.z = -3.3f; l.size = .66f; l.pucker = 1; l.gazeX = .25f; l.gazeY = .45f; l.lidL = .05f; l.slantL = .6f; l.pitch = -.1f;
        if (a.length > 3) { l.pucker = 0; l.open = 1; l.lidL = .8f; l.worn[4] = l.worn[5] = "cheek-apple"; p.bulgeL = p.bulgeR = 1; p.open = 0; p.smile = 1; p.lidL = p.lidR = .5f; p.slantL = p.slantR = .8f; }
        for (int i = 0; i < 90; i++) { p.step(1 / 60f); l.step(1 / 60f); } long t = 0;
        for (int k = 0; k < 2; k++) {
            t = System.nanoTime(); s.clear(); s.camera(); p.draw(); l.draw(); java.util.Random r = new java.util.Random(8);
            for (int i = 0; i < 60; i++) { double q = Math.pow(r.nextDouble(), .8), an = r.nextDouble() * 6.28, d = .15 + 2 * q; float px = (float) (d * Math.cos(an) * .88), py = (float) (-.37 + d * Math.sin(an) * .85 + .25 * q), pz = (float) (-.8 - 4.6 * q * (.5 + .6 * r.nextDouble())); if (Math.abs(px) < .95 && py > 0 && py < 1.75 || Math.abs(px + .35) < .75 && py > -2.9 && py < -1) continue; float[] m = M.id(); M.move(m, px, py, pz); M.yaw(m, r.nextFloat() * 6); M.pitch(m, r.nextFloat() * 6); M.size(m, .075f + .075f * r.nextFloat()); s.add("popcorn" + i % 3, m); }
            s.draw(-1); javax.imageio.ImageIO.write(g.image(), "jpg", new File(a[0]));
        }
        System.out.println(s.triangles + " triangles, " + (System.nanoTime() - t) / 1000000 + " ms");
    }
    static void dress(Face f, String hair, String eye, String nose, String cheek, String teeth) { f.worn[0] = hair; f.worn[1] = f.worn[2] = eye; f.worn[3] = nose; f.worn[4] = f.worn[5] = cheek; f.worn[6] = teeth; }
}
