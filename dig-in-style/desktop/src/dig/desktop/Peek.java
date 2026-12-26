package dig.desktop;

import dig.gfx.*;
import dig.sim.*;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.File;
import java.nio.file.Files;
import java.util.List;
import javax.imageio.ImageIO;

/** The true look of a bottle while an answer is played: Peek bottles.txt out.png N PICTURE time time time (steps). */
public final class Peek {
    public static void main(String[] a) throws Exception {
        List<Level> all = Level.read(new String(Files.readAllBytes(new File(a[0]).toPath()), "UTF-8"));
        int W = 1080, H = 2100, n = Integer.parseInt(a[2]) - 1, k = a.length - 4;
        Level l = all.get(n);
        DesktopGl gl = new DesktopGl(W, H);
        Sim s = l.build();
        Bottle b = Tools.bottle(gl);
        b.load(s, l.kind, new Box(null).picture(String.format("pic%02d.png", Integer.parseInt(a[3])), new int[2]));
        b.cx = W / 2f; b.cy = H / 2f; b.cell = 7.4f;
        int[] z = new int[2]; Box box = new Box(null); byte[] pp = box.picture("parts.png", z);
        Garden garden = new Garden(gl, new Parts(gl, pp, z, new String(box.asset("parts.txt"))));
        float[] life = new float[s.plants.length], open = new float[life.length];
        Hand h = new Hand(s, l.answer, 0, 1);
        BufferedImage o = new BufferedImage(W * k, H, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = o.createGraphics();
        int t = 0;
        for (int i = 0; i < k; i++) {
            int to = Integer.parseInt(a[4 + i]);
            while (t < to) { h.act(); s.step(); if (++t % 4 == 0) { b.feed(s); for (int q = 0; q < life.length; q++) { life[q] += (s.plants[q].share() - life[q]) * 0.1f; if (s.plants[q].full()) open[q] = Math.min(1, open[q] + 0.02f); } } }
            float[] up = new float[s.foxes.length]; for (int q = 0; q < up.length; q++) up[q] = s.foxes[q].awake() ? 0.7f : 0;
            garden.paint(b.paint, s, t / 240f, life, open, Integer.parseInt(a[3]), up, new boolean[life.length], new float[s.gates.length]);
            gl.clear(0.45f, 0.55f, 0.52f, 1);
            b.draw(s, t / 240f, W, H);
            g.drawImage(gl.image(), i * W, 0, null);
        }
        ImageIO.write(o, "png", new File(a[1]));
    }
}
