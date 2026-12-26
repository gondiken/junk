package knot.desktop;

import java.awt.image.BufferedImage;
import java.io.File;
import javax.imageio.ImageIO;
import knot.gfx.World;
import knot.sim.*;

/** One world on a sheet: each hole from above its tee, and from near its green. */
public final class Sheet {
    public static void main(String[] a) throws Exception {
        int w = 300, h = 520;
        DesktopGl gl = new DesktopGl(w, h);
        World o = new World(gl, new Desk());
        for (int i = 1; i < a.length; i++) {
            int world = Integer.parseInt(a[i]);
            BufferedImage im = new BufferedImage(w * 6, h * 2, 1);
            for (int n = 0; n < 6; n++) {
                Hole q = Courses.make(world, n);
                o.show(World.build(q));
                o.time = 3.3f;
                for (int k = 0; k < 2; k++) {
                    float dx = q.cupX - q.teeX, dz = q.cupZ - q.teeZ, d = (float) Math.hypot(dx, dz);
                    dx /= d; dz /= d;
                    o.cam.aspect = w / (float) h;
                    o.cam.tan = 0.5f;
                    if (k == 0) {
                        o.cam.x = q.teeX - dx * 26; o.cam.z = q.teeZ - dz * 26; o.cam.y = q.teeY + 14 + d * 0.13f;
                        o.cam.lookAt(q.teeX + dx * d * 0.45f, (q.teeY + q.cupY) / 2, q.teeZ + dz * d * 0.45f);
                    } else {
                        o.cam.x = q.cupX - dx * 34; o.cam.z = q.cupZ - dz * 34; o.cam.y = Math.max(q.cupY + 9, q.height(o.cam.x, o.cam.z) + 4);
                        o.cam.lookAt(q.cupX, q.cupY + 2, q.cupZ);
                    }
                    o.cam.update();
                    gl.viewport(0, 0, w, h);
                    gl.clear(0, 0, 0);
                    o.scene();
                    im.createGraphics().drawImage(gl.image(), n * w, k * h, null);
                }
            }
            ImageIO.write(im, "jpg", new File(a[0] + world + ".jpg"));
        }
    }
}
