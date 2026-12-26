package far.desktop;

import far.gfx.*;
import far.sim.*;
import java.awt.image.BufferedImage;
import java.io.File;
import java.nio.file.*;

/** Close pictures of people, every hair style from the front and behind. Usage: Portrait out.png island distance */
final class Portrait {
    public static void main(String[] a) throws Exception {
        int w = 480, h = 820;
        DesktopGl gl = new DesktopGl(w, h);
        World o = new World(gl, new Shaders(gl), new Ui.Font(Files.readAllBytes(Paths.get("assets/font.bin"))));
        o.ballLook(0, 0xFFFBF0, 0x1E3444, 0);
        o.island(new Island(Integer.parseInt(a[1])));
        float far = Float.parseFloat(a[2]);
        int n = a.length > 3 ? a.length - 3 : 8;
        int[] skin = {0xF2C7A6, 0x69422D, 0xD49B6E, 0xEBB992, 0x472C20, 0xB57A50, 0xD49B6E, 0x8C5B3C}, hair = {0xB1452C, 0x1F1A1E, 0x4A2F22, 0xE2BC6A, 0x1F1A1E, 0x7B4B2A, 0x4A2F22, 0x1F1A1E}, shirt = {0xD9483B, 0x2F7F86, 0x7E4F92, 0xFFF8EA, 0x33262F, 0x1F2C55, 0xD9483B, 0xF2BE38}, two = {0xFFF6E3, 0xF7E9C6, 0xF4D9E6, 0xD5495A, 0xF0772E, 0x8FB3E0, 0xFFF6E3, 0x6A3F23}, pat = {5, 1, 3, 7, 2, 8, 5, 5};
        BufferedImage all = new BufferedImage(w * n / 2 * 2, h * (n > 4 ? 2 : 1), BufferedImage.TYPE_INT_RGB);
        all = new BufferedImage(w * Math.min(4, n), h * ((n + 3) / 4), BufferedImage.TYPE_INT_RGB);
        for (int q = 0; q < n; q++) {
            int i = a.length > 3 ? Integer.parseInt(a[3 + q]) : q;
            Man m = new Man();
            m.x = 0; m.z = 14; m.face = (float) Math.PI + (i >= 8 ? 2.7f : i % 2 == 0 ? 0.35f : -0.5f);
            int k = i % 8;
            Look l = new Look(skin[k], hair[k], k, shirt[k], two[k], pat[k], two[k], shirt[k], 0x3A2F33, 0x22385A).number(k + 7).who(i * 3 + 1, k == 2 || k == 3 || i == 8);
            if (k == 5) l.beard = true;
            Track t = new Track();
            m.mood = Man.POSE;
            t.add(m);
            Motion p = new Motion(Body.of(l.her), l.tall, k);
            for (int f = 0; f < 60; f++) { o.begin(1 / 60f); p.step(t, f, new java.util.ArrayList<Act>(), 0, 0, 1.6f, 20); }
            o.close(true);
            float[] g = q < 0 || a.length < 4 ? new float[]{0.5f, 0, 0, 0} : new float[][]{{0, 0, 0, 0}, {0.42f, 0, 0, 0}, {0, 0.85f, 0, 0}, {0, 0, 0.7f, 0}, {0, 0, 0, 1}, {0.4f, 0, 0, 0}, {0, 1, 0, 0}, {1, 0, 0, 0}}[q % 8];
            o.person(p.out, l, m.x, m.z, 39, g[0], g[1], g[2], g[3]);
            o.cam.size(w, h); o.cam.tanV = 0.36f; float[] hd = p.joint(Body.HEAD); boolean close = far < 3; o.cam.x = close ? hd[0] : 0; o.cam.z = (close ? hd[2] : 14) + far; o.cam.y = close ? hd[1] + 0.02f : 1.35f; o.cam.yaw = 0; o.cam.pitch = -0.03f; o.cam.update();
            o.ballAt(0.55f, 0.11f, 14.3f);
            o.scenery(); o.ballShade(); o.marks(0, 0, 0, false); o.people(); o.drawBall();
            all.getRaster().setRect(q % 4 * w, q / 4 * h, gl.image().getRaster());
        }
        javax.imageio.ImageIO.write(all, "png", new File(a[0]));
    }
}
