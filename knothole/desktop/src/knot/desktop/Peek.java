package knot.desktop;

import java.io.File;
import javax.imageio.ImageIO;
import knot.gfx.World;
import knot.sim.*;

/** Draws one hole from places along it, for a visual check: Peek out.png world hole w h  x,d,up,targetX,targetD,targetUp ... */
public final class Peek {
    public static void main(String[] a) throws Exception {
        int w = Integer.parseInt(a[3]), h = Integer.parseInt(a[4]);
        DesktopGl gl = new DesktopGl(w, h);
        World o = new World(gl, new Desk());
        Hole q = Courses.make(Integer.parseInt(a[1]), Integer.parseInt(a[2]));
        long t = System.nanoTime();
        o.show(World.build(q));
        System.out.println("build ms " + (System.nanoTime() - t) / 1000000);
        o.time = 3.3f;
        java.awt.image.BufferedImage im = new java.awt.image.BufferedImage(w * (a.length - 5), h, 1);
        for (int i = 5; i < a.length; i++) {
            String[] s = a[i].split(",");
            float[] v = new float[6];
            for (int k = 0; k < 6; k++) v[k] = Float.parseFloat(s[k]);
            o.cam.aspect = w / (float) h;
            o.cam.tan = 0.5f;
            o.cam.x = v[0]; o.cam.z = -v[1]; o.cam.y = Math.max(q.height(v[0], -v[1]), q.water) + v[2];
            o.cam.lookAt(v[3], q.height(v[3], -v[4]) + v[5], -v[4]);
            o.cam.update();
            gl.viewport(0, 0, w, h);
            gl.clear(0, 0, 0);
            o.scene();
            im.createGraphics().drawImage(gl.image(), (i - 5) * w, 0, null);
        }
        ImageIO.write(im, "png", new File(a[0]));
    }
}
