package knot.desktop;

import java.awt.image.BufferedImage;
import java.io.File;
import javax.imageio.ImageIO;
import knot.gfx.*;
import knot.sim.Courses;

/** Takes the pictures of all heads for the badges, with nothing behind them: Heads out.png */
public final class Heads {
    public static void main(String[] a) throws Exception {
        int w = 768, cell = 256;
        DesktopGl gl = new DesktopGl(w, w);
        World o = new World(gl, new Desk());
        o.show(World.build(Courses.make(0, 0)));
        BufferedImage out = new BufferedImage(cell * o.cast.length, cell, BufferedImage.TYPE_INT_ARGB_PRE);
        float[] p = new float[Pose.N];
        float x = o.hole().teeX, z = o.hole().teeZ, y = o.hole().teeY + 90;
        // The sun of the first world stands at -0.75 from -z; look from a little beside it.
        float cam = (float) Math.PI + 0.75f + 0.65f;
        o.moves[Pose.CALM].at(p, 20, false);
        System.arraycopy(new float[]{1, 0, 0, 0}, 0, p, Pose.HEADQ, 4);
        for (int i = 0; i < o.cast.length; i++) {
            Figure.Stand st = new Figure.Stand();
            st.set(p, x, y, z, cam - 0.32f, 4, 0, 0, 0, false);
            o.begin();
            o.figure(o.cast[i], st);
            o.castNear(x, y + 2, z, 5);
            float[] m = {0, 0, 0};
            st.head(m, 0, 0.80f, 0);
            o.cam.aspect = 1; o.cam.tan = 0.084f;
            o.cam.x = m[0] + 10.6f * (float) Math.sin(cam); o.cam.y = m[1] + 0.6f; o.cam.z = m[2] + 10.6f * (float) Math.cos(cam);
            o.cam.lookAt(m[0], m[1] + 0.04f, m[2]);
            o.cam.update();
            BufferedImage[] two = new BufferedImage[2];
            for (int k = 0; k < 2; k++) {
                gl.viewport(0, 0, w, w);
                gl.clear(k, k, k);
                o.alone();
                two[k] = gl.image();
            }
            int f = w / cell;
            for (int v = 0; v < cell; v++) for (int u = 0; u < cell; u++) {
                int[] s = new int[4];
                for (int e = 0; e < f * f; e++) {
                    int b = two[0].getRGB(u * f + e % f, v * f + e / f), l = two[1].getRGB(u * f + e % f, v * f + e / f);
                    s[0] += b >> 16 & 255; s[1] += b >> 8 & 255; s[2] += b & 255; s[3] += 255 - Math.max(0, (l >> 8 & 255) - (b >> 8 & 255));
                }
                for (int e = 0; e < 4; e++) s[e] = s[e] / (f * f);
                // Colours stay multiplied by how much of the point is covered.
                out.getRaster().setPixel(i * cell + u, v, s);
            }
        }
        BufferedImage plain = new BufferedImage(out.getWidth(), cell, BufferedImage.TYPE_INT_ARGB);
        for (int v = 0; v < cell; v++) for (int u = 0; u < out.getWidth(); u++) plain.getRaster().setPixel(u, v, out.getRaster().getPixel(u, v, new int[4]));
        ImageIO.write(plain, "png", new File(a[0]));
    }
}
