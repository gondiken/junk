package qc.desktop;

import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.File;
import java.nio.file.*;
import javax.imageio.ImageIO;
import qc.game.*;

/** Pictures of consecutive moments in a match. Usage: Film out.png W H rival from step count [cropX cropY cropW cropH] */
public final class Film {
    public static void main(String[] a) throws Exception {
        int w = Integer.parseInt(a[1]), h = Integer.parseInt(a[2]), n = Integer.parseInt(a[6]);
        float from = Float.parseFloat(a[4]), every = Float.parseFloat(a[5]);
        int[] c = a.length > 7 ? new int[]{Integer.parseInt(a[7]), Integer.parseInt(a[8]), Integer.parseInt(a[9]), Integer.parseInt(a[10])} : new int[]{0, 0, w, h};
        DesktopGl gl = new DesktopGl(w, h);
        final String[] s = {"steps=1\nmatches=9\n"};
        App app = new App(new Platform() {
            public String load() { return s[0]; }
            public void save(String t) { s[0] = t; }
            public void tick(float f) {}
            public void exit() {}
        }, Files.readAllBytes(Paths.get("assets/font.bin")));
        app.unit = w / 400f;
        app.created(gl);
        app.resized(w, h);
        app.insets(w * 0.07f, w * 0.05f);
        app.show("MATCH", Integer.parseInt(a[3]), 0);
        Bot bot = new Bot(app, w, h, 0.3f, 4);
        int cols = Math.min(n, 8), rows = (n + cols - 1) / cols;
        BufferedImage out = new BufferedImage(c[2] * cols, c[3] * rows, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = out.createGraphics();
        double now = 50, t = 0;
        for (int i = 0; i < n; i++) {
            double goal = from + i * every;
            while (t < goal) {
                t += 1 / 60.0;
                now += 1 / 60.0;
                bot.step(now);
                gl.skip = t < goal;
                app.frame(1 / 60f, now);
            }
            g.drawImage(gl.image().getSubimage(c[0], c[1], c[2], c[3]), i % cols * c[2], i / cols * c[3], null);
        }
        ImageIO.write(out, "png", new File(a[0]));
    }
}
