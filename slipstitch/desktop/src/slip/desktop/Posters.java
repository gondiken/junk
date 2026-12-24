package slip.desktop;

import java.awt.image.BufferedImage;
import java.io.File;
import java.io.FileOutputStream;
import java.io.FileWriter;
import java.util.ArrayList;
import java.util.List;
import javax.imageio.IIOImage;
import javax.imageio.ImageIO;
import javax.imageio.ImageWriteParam;
import javax.imageio.ImageWriter;
import slip.game.Eye;
import slip.gfx.Look;
import slip.gfx.Trail;
import slip.gfx.World;
import slip.sim.Course;
import slip.sim.Skier;
import slip.sim.U;

/** Takes the picture of each mountain for the journey, and notes where its six races lie. */
public final class Posters {
    public static void main(String[] a) throws Exception {
        int w = 1080, h = 2160;
        Files.use();
        DesktopGl gl = new DesktopGl(w, h);
        World world = new World(gl);
        StringBuilder t = new StringBuilder();
        for (int m = 0; m < 6; m++) {
            Course.Spec s = new Course.Spec();
            s.seed = 61 + m * 17;
            s.length = 820;
            s.bend = 62;
            s.bendLength = 560;
            s.width = 15;
            s.slope = 19;
            s.steep = 3;
            s.gateEvery = 0;
            s.islands = 0.3f;
            s.trees = m == 4 ? 0.45f : 0.75f;
            Course c = new Course(s);
            world.show(new World.Baked(c, Look.ALL[m]));
            world.sky("sky" + m + ".jpg");
            Trail line = new Trail();
            Skier k = new Skier();
            k.state = Skier.RIDE;
            for (float z = 40; z < c.length + 20; z += 1) {
                k.x = c.mid(z) + 5 * U.sin(z / 26);
                k.z = z;
                k.y = c.height(k.x, z, null);
                line.step(k);
            }
            Eye eye = new Eye();
            k.place(c, c.mid(0), 0);
            eye.swing = 1;
            eye.step(k, c, 0.01f);
            eye.rise = 1;
            eye.apply(world.cam, c);
            world.high = world.back = true;
            world.begin(w, h, 0);
            world.ground();
            world.embroider(line, new float[]{1, 0.97f, 0.9f}, 3.4f, 1.5f, 1, c.length + 20);
            world.things(0, 0);
            float[] p = new float[3];
            for (int i = 0; i < 6; i++) {
                // Evenly up the picture, clear of the title and of the foot of the page.
                float to = new float[]{0.725f, 0.62f, 0.52f, 0.42f, 0.325f, 0.232f}[i], lo = 0, hi = c.length, z = 0;
                for (int q = 0; q < 24; q++) {
                    z = (lo + hi) / 2;
                    float x = c.mid(z) + 5 * U.sin(z / 26);
                    world.cam.project(x, c.height(x, z, null), z, p);
                    if (p[1] < to) lo = z; else hi = z;
                }
                t.append(String.format(java.util.Locale.ROOT, "%.4f %.4f\n", p[0], p[1]));
            }
            BufferedImage im = gl.image();
            ImageWriter iw = ImageIO.getImageWritersByFormatName("jpg").next();
            ImageWriteParam q = iw.getDefaultWriteParam();
            q.setCompressionMode(ImageWriteParam.MODE_EXPLICIT);
            q.setCompressionQuality(0.88f);
            try (javax.imageio.stream.ImageOutputStream o = ImageIO.createImageOutputStream(new FileOutputStream(new File("assets/map" + m + ".jpg")))) {
                iw.setOutput(o);
                iw.write(null, new IIOImage(im, null, null), q);
            }
        }
        try (FileWriter f = new FileWriter("assets/maps.txt")) { f.write(t.toString()); }
    }
}
