package dig.desktop;

import dig.sim.Level;
import dig.sim.Sim;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.File;
import java.nio.file.Files;
import java.util.List;

/** Plain pictures of bottles while an answer is played: Lab bottles.txt out.png [first] [last]. Prints what came of each. */
public final class Lab {
    static final int[] INK = {0xf3ead6, 0x5a4636, 0xd08a4a, 0xf2d060, 0x2d78d8, 0x4a4a52, 0x77777f, 0xbfeaf6, 0xe03a10, 0x1c5f8c, 0xffffff, 0xb04a20, 0x6a8a4a, 0x9a5ad0, 0xff7a00, 0x30b090};
    static BufferedImage show(Sim s) {
        BufferedImage b = new BufferedImage(Sim.W * 2, Sim.H * 2, BufferedImage.TYPE_INT_RGB);
        for (int i = 0; i < Sim.N; i++) {
            int c = INK[s.mat[i]], x = i % Sim.W, y = i / Sim.W;
            if (s.mat[i] == Sim.PACK && ((s.from[i] & 0xffff) / Sim.W / 9 & 1) == 0) c = 0xb86a3a;
            if (s.mat[i] == Sim.WATER || s.mat[i] == Sim.ICE) c = s.hue[i] == 1 ? 0xd02040 : s.hue[i] == 2 ? 0xe8c000 : s.hue[i] == 3 ? 0xf08020 : s.hue[i] == 4 ? 0x20a050 : s.hue[i] == 5 ? 0x8040c0 : c;
            for (int k = 0; k < 4; k++) b.setRGB(x * 2 + (k & 1), y * 2 + k / 2, c);
        }
        Graphics2D g = b.createGraphics();
        g.setColor(java.awt.Color.GREEN);
        for (Sim.Plant p : s.plants) { g.fillRect(p.x * 2 - 2, p.y * 2 - (p.up > 0 ? (int) (26 * p.share()) + 2 : 0), 5, (int) (26 * p.share()) + 2); }
        g.setColor(java.awt.Color.BLACK);
        for (Sim.Moss m : s.mosses) if (m.cells.length > 0) g.drawString(m.had + "/" + m.need, m.cells[0] % Sim.W * 2, m.cells[0] / Sim.W * 2 + 12);
        g.drawString("dug " + s.dug + " t" + s.tick, 4, 12);
        g.dispose();
        return b;
    }

    public static void main(String[] a) throws Exception {
        List<Level> all = Level.read(new String(Files.readAllBytes(new File(a[0]).toPath()), "UTF-8"));
        int f = a.length > 2 ? Integer.parseInt(a[2]) : 0, l = a.length > 3 ? Integer.parseInt(a[3]) : all.size() - 1;
        int cols = 6;
        BufferedImage o = new BufferedImage(Sim.W * 2 * cols, (l - f + 1) * Sim.H * 2, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = o.createGraphics();
        for (int n = f; n <= l; n++) {
            Sim s = all.get(n).build();
            Hand h = new Hand(s, all.get(n).answer, 0, 1);
            java.util.ArrayList<BufferedImage> shots = new java.util.ArrayList<BufferedImage>();
            shots.add(show(s));
            int t = 0, bloom = -1;
            long t0 = System.nanoTime();
            while (t < 9000 && !(h.done() && s.still > 200)) {
                h.act(); s.step(); t++;
                if (bloom < 0 && s.bloomed()) bloom = t;
                if (t % 60 == 0) shots.add(show(s));
            }
            shots.add(show(s));
            System.out.printf("%d: %s step %d end %d dug %d water left %d %s  %.2f ms/step", n + 1, bloom >= 0 && !s.woken() ? "BLOOM" : "no", bloom, t, s.dug, s.water(), s.woken() ? "FOX AWAKE" : "", (System.nanoTime() - t0) / 1e6 / t);
            for (Sim.Plant p : s.plants) System.out.print(" " + p.had + "/" + p.need);
            System.out.println();
            for (int k = 0; k < cols; k++) g.drawImage(shots.get(k * (shots.size() - 1) / (cols - 1)), k * Sim.W * 2, (n - f) * Sim.H * 2, null);
        }
        javax.imageio.ImageIO.write(o, "png", new File(a[1]));
    }
}
