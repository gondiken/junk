package chalk.desktop;

import chalk.game.App;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.BufferedReader;
import java.io.File;
import java.io.InputStreamReader;
import java.util.ArrayList;
import java.util.List;

/**
 * The whole game for somebody who plays by touches and pictures only: Play picture.jpg [save file]. Reads a command a line: "tap x y", "drag x y x y ..." (one stroke through these places),
 * "press x y x y ..." (the same, but resting a moment before it moves), "hold x y seconds", "wait seconds", "back", in pixels of the picture it writes, whose big part is the screen. After each one the picture shows six moments: the last is how things stand. Time stops in between.
 */
public final class Play {
    private static final int W = 1000, H = 450, TOP = 304;
    private static double now = 1;
    private static App app;
    private static DesktopGl gl;
    private static final List<BufferedImage> seen = new ArrayList<BufferedImage>();

    public static void main(String[] a) throws Exception {
        gl = new DesktopGl(W, H);
        Desk d = new Desk();
        File save = a.length > 1 ? new File(a[1]) : null;
        if (save != null && save.exists()) d.saved = new String(java.nio.file.Files.readAllBytes(save.toPath()), "UTF-8");
        app = new App(d);
        app.created(gl);
        app.resized(W, H);
        pass(2);
        show(new File(a[0]));
        System.out.println("ready");
        BufferedReader in = new BufferedReader(new InputStreamReader(System.in));
        for (String line = in.readLine(); line != null; line = in.readLine()) {
            try {
                seen.clear();
                String[] w = line.trim().split("\\s+");
                if (w[0].equals("quit")) break;
                act(w);
                show(new File(a[0]));
                if (save != null && d.saved != null) java.nio.file.Files.write(save.toPath(), d.saved.getBytes("UTF-8"));
                System.out.println("done " + line);
            } catch (RuntimeException e) {
                System.out.println("not understood: " + line + " (" + e + ")");
            }
        }
    }

    private static void act(String[] w) {
        float[] p = new float[w.length - 1];
        for (int i = 0; i < p.length; i++) p[i] = Float.parseFloat(w[i + 1]) - (i % 2 == 1 ? TOP : 0);
        if (w[0].equals("tap")) {
            app.touch(App.DOWN, 1, p[0], p[1], now);
            pass(.05f);
            app.touch(App.UP, 1, p[0], p[1], now);
            pass(1.2f);
        } else if (w[0].equals("hold")) {
            app.touch(App.DOWN, 1, p[0], p[1], now);
            pass(p[2]);
            app.touch(App.UP, 1, p[0], p[1], now);
            pass(.3f);
        } else if (w[0].equals("drag") || w[0].equals("press")) {
            app.touch(App.DOWN, 1, p[0], p[1], now);
            if (w[0].equals("press")) pass(.35f);
            for (int i = 0; i + 3 < p.length; i += 2) {
                int n = Math.max(2, (int) (Math.hypot(p[i + 2] - p[i], p[i + 3] - p[i + 1]) / 12));
                for (int k = 1; k <= n; k++) {
                    app.touch(App.MOVE, 1, p[i] + (p[i + 2] - p[i]) * k / n, p[i + 1] + (p[i + 3] - p[i + 1]) * k / n, now);
                    pass(1 / 60f);
                }
            }
            app.touch(App.UP, 1, p[p.length - 2], p[p.length - 1], now);
            pass(.7f);
        } else if (w[0].equals("wait")) pass(p[0]);
        else if (w[0].equals("back")) {
            app.back();
            pass(.5f);
        } else throw new IllegalArgumentException("tap, drag, hold, wait or back");
    }

    /** Lets the game run and keeps a picture of every quarter of a second. */
    private static float since;
    private static void pass(float s) {
        for (float t = 0; t < s; t += 1 / 60f) {
            now += 1 / 60.0;
            app.clock(now);
            boolean keep = (since += 1 / 60f) >= .25f;
            app.frame(1 / 60f, now);
            if (keep) {
                since = 0;
                seen.add(gl.image());
            }
        }
    }

    private static void show(File f) throws Exception {
        app.frame(1 / 60f, now);
        seen.add(gl.image());
        BufferedImage out = new BufferedImage(W, H + TOP, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = out.createGraphics();
        g.setRenderingHint(java.awt.RenderingHints.KEY_INTERPOLATION, java.awt.RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        int before = Math.min(6, seen.size() - 1);
        for (int i = 0; i < before; i++) g.drawImage(seen.get(i * (seen.size() - 1) / before), i % 3 * 334, i / 3 * 152, 332, 149, null);
        g.drawImage(seen.get(seen.size() - 1), 0, TOP, null);
        File part = new File(f.getPath() + ".part");
        javax.imageio.ImageIO.write(out, "jpg", part);
        part.renameTo(f);
    }
}
