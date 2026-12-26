package knot.desktop;

import java.awt.image.BufferedImage;
import java.io.File;
import javax.imageio.ImageIO;
import knot.gfx.*;
import knot.sim.Courses;

/** The carved players for a look from close by: Cast out.jpg size turn clip frame who... shows each; a comma list of frames shows one of them moving. */
public final class Cast {
    public static void main(String[] a) throws Exception {
        int w = Integer.parseInt(a[1]), h = w * 5 / 4;
        DesktopGl gl = new DesktopGl(w, h);
        World o = new World(gl, new Desk());
        o.show(World.build(Courses.make(0, 0)));
        float turn = Float.parseFloat(a[2]);
        int clip = Integer.parseInt(a[3]);
        String[] f = a[4].split(",");
        int n = f.length * (a.length - 5), cols = Math.min(n, 6), k = 0;
        BufferedImage im = new BufferedImage(w * cols, h * ((n + cols - 1) / cols), 1);
        float[] p = new float[Pose.N];
        float x = o.hole().teeX, z = o.hole().teeZ, y = o.hole().teeY;
        for (int i = 5; i < a.length; i++) for (String s : f) {
            o.moves[clip].at(p, Float.parseFloat(s), false);
            Figure.Stand st = new Figure.Stand();
            st.set(p, x, y, z, turn, Figure.TALL, clip < 2 ? 1 : 0, 0, 0, false);
            o.begin();
            o.figure(o.cast[Integer.parseInt(a[i])], st);
            o.castNear(x, y, z, 4);
            o.cam.aspect = w / (float) h; o.cam.tan = 0.30f;
            o.cam.x = x; o.cam.z = z + 5.6f; o.cam.y = y + 1.9f;
            o.cam.lookAt(x, y + 1.32f, z);
            o.cam.update();
            gl.viewport(0, 0, w, h);
            gl.clear(0, 0, 0);
            o.scene();
            im.createGraphics().drawImage(gl.image(), k % cols * w, k / cols * h, null);
            k++;
        }
        ImageIO.write(im, "jpg", new File(a[0]));
    }
}
