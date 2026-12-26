package slip.desktop;

import java.awt.image.BufferedImage;
import java.io.File;
import slip.game.Gear;
import slip.game.Save;
import slip.gfx.Figure;
import slip.gfx.Look;
import slip.gfx.Outfit;
import slip.gfx.World;
import slip.sim.Course;
import slip.sim.Skier;
import slip.sim.U;

/** The game's own skier in a turn, cut out, for the icon. art/icon.py sews the rest. */
public final class IconArt {
    public static void main(String[] a) throws Exception {
        int n = 1024;
        Files.use();
        DesktopGl gl = new DesktopGl(n, n);
        World w = new World(gl);
        Course.Spec sp = new Course.Spec();
        sp.slope = 0;
        sp.steep = 0;
        Course c = new Course(sp);
        w.show(new World.Baked(c, Look.ALL[0]));
        w.sky("sky0.webp");
        Outfit o = new Outfit();
        for (int g : new Save().worn) Gear.wear(o, Gear.ALL[g]);
        Figure f = new Figure(o);
        Skier s = new Skier();
        s.state = Skier.RIDE;
        s.z = 60;
        s.y = 0;
        s.ground[1] = s.ground[2] = 0;
        float dt = 1 / 120f, v = 13, h = Float.parseFloat(a[1]);
        s.heading = h;
        s.vx = U.sin(h) * v;
        s.vz = U.cos(h) * v;
        for (int i = 0; i < 200; i++) {
            s.lean = Float.parseFloat(a[2]);
            s.load = 1.3f;
            s.squat = 0.35f;
            s.x += s.vx * dt;
            s.z += s.vz * dt;
            s.y = c.height(s.x, s.z, null);
            f.step(s, c, dt);
        }
        BufferedImage[] p = new BufferedImage[2];
        for (int k = 0; k < 2; k++) {
            w.begin(n, n, 0);
            gl.viewport(n, n);
            gl.clear(k, k, k);
            float d = 6, up = 1.7f;
            w.cam.eye[0] = s.x;
            w.cam.eye[1] = s.y + 0.8f + up;
            w.cam.eye[2] = s.z + d;
            w.cam.dir[0] = 0;
            w.cam.dir[1] = -up;
            w.cam.dir[2] = -d;
            w.cam.fov = 22;
            w.cam.near = 1;
            w.cam.far = 30;
            w.over(n, n);
            w.figure(f);
            p[k] = gl.image();
        }
        BufferedImage out = new BufferedImage(n, n, BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < n; y++) for (int x = 0; x < n; x++) {
            int b = p[0].getRGB(x, y), q = p[1].getRGB(x, y), al = 255 - ((q >> 8 & 255) - (b >> 8 & 255));
            al = Math.max(0, Math.min(255, al));
            out.setRGB(x, y, al << 24 | b & 0xFFFFFF);
        }
        javax.imageio.ImageIO.write(out, "png", new File(a[0]));
        System.exit(0);
    }
}
