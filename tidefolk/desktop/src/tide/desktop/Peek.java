package tide.desktop;

import java.io.File;
import javax.imageio.ImageIO;
import tide.gfx.*;
import tide.sim.*;

/** Draws a sheet of all creatures, or one shore, for a visual check. */
public final class Peek {
    public static void main(String[] a) throws Exception {
        boolean sheet = a[0].equals("sheet");
        int w = sheet ? 1400 : 540, h = sheet ? 1500 : 1170;
        DesktopGl gl = new DesktopGl(w, h);
        World o = new World(gl, null);
        o.time = 3.3f;
        gl.viewport(0, 0, w, h);
        gl.clear(0, 0, 0);
        if (sheet) {
            int coat = Integer.parseInt(a[2]);
            float yaw = Float.parseFloat(a[3]);
            o.cam.look(0, 0.35f, 0, 26, 0.55f, 0, 0.18f, w / (float) h);
            o.floor();
            for (int k = 0; k < Kind.COUNT; k++) {
                Creatures.State s = new Creatures.State();
                s.t = 1.3f + k; s.move = a.length > 4 ? 1 : 0; s.walk = k; s.attack = a.length > 5 ? 0.16f : 9;
                float z = Creatures.SIZE[k] * 0.95f;
                o.rig.begin((k % 5 - 2) * 1.65f, Creatures.HOVER[k], (k / 5 - 2) * 1.95f, yaw, z, z, z);
                Creatures.pose(o.rig, k, s);
                o.add(k, coat, World.PENNANT[0], 0, 0, 1);
            }
        } else {
            o.shore = Integer.parseInt(a[2]);
            o.cam.shift = 0.12f;
            o.cam.look(0, 0, 0, 34, 0.95f, 0, 0.31f, w / (float) h);
            o.floor();
        }
        o.shadows();
        o.bodies();
        ImageIO.write(gl.image(), "png", new File(a[1]));
        if (sheet) for (int k = 0; k < Kind.COUNT; k++) System.out.print(Kind.ALL[k].name + " " + o.triangles(k) + "; ");
        System.out.println();
    }
}
