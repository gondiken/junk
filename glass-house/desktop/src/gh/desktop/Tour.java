package gh.desktop;

import gh.game.App;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.util.*;

/**
 * Plays the game from a list of steps and puts the stills side by side: Tour out.png width height step...
 * save=text  go=n  wait=s  tap=x,y  drag=x0,y0,x1,y1,s  down=x0,y0,x1,y1,s (stays down)  up  rub=s  until=word  shot  film=count,seconds  win=1|0 (last end, a made up position)  back
 */
public final class Tour {
    static double clock = 100;
    static App app;
    static DesktopGl gl;

    static void run(float s) {
        gl.skip = true;
        for (float k = 0; k < s - 1e-4; k += 1 / 60f) step();
    }
    static void step() { clock += 1 / 60.0; app.frame(1 / 60f, clock); }

    public static void main(String[] a) throws Exception {
        int w = Integer.parseInt(a[1]), h = Integer.parseInt(a[2]);
        float s = w / 400f;
        gl = new DesktopGl(w, h);
        Desk d = new Desk();
        List<BufferedImage> out = new ArrayList<BufferedImage>();
        int i = 3;
        if (a.length > 3 && a[3].startsWith("save=")) { d.saved = a[3].substring(5).replace(';', '\n'); i++; }
        app = new App(d);
        app.wait = true;
        app.created(gl);
        app.resized(w, h);
        app.insets(30 * s, 12 * s);
        for (; i < a.length; i++) {
            String[] p = a[i].split("=");
            float[] v = new float[0];
            if (p.length > 1 && !p[0].equals("until")) { String[] q = p[1].split(","); v = new float[q.length]; for (int k = 0; k < q.length; k++) v[k] = Float.parseFloat(q[k]); }
            if (p[0].equals("wait")) run(v[0]);
            else if (p[0].equals("go")) app.show((int) v[0]);
            else if (p[0].equals("back")) { app.back(); run(0.6f); }
            else if (p[0].equals("tap")) { app.touch(App.DOWN, 0, v[0] * s, v[1] * s, clock); run(0.07f); app.touch(App.UP, 0, v[0] * s, v[1] * s, clock); run(0.05f); }
            else if (p[0].equals("drag") || p[0].equals("down")) {
                app.touch(App.DOWN, 0, v[0] * s, v[1] * s, clock);
                int n = Math.max(2, (int) (v[4] * 60));
                gl.skip = true;
                for (int k = 1; k <= n; k++) { float t = k / (float) n; t = t * t * (3 - 2 * t); step(); app.touch(App.MOVE, 0, (v[0] + (v[2] - v[0]) * t) * s, (v[1] + (v[3] - v[1]) * t) * s, clock); }
                run(0.25f);
                if (p[0].equals("drag")) { app.touch(App.UP, 0, v[2] * s, v[3] * s, clock); run(0.05f); } else { lastX = v[2]; lastY = v[3]; }
            }
            else if (p[0].equals("up")) { app.touch(App.UP, 0, lastX * s, lastY * s, clock); run(0.05f); }
            else if (p[0].equals("rub")) {
                app.touch(App.DOWN, 0, 200 * s, 600 * s, clock);
                gl.skip = true;
                for (int k = 0; k < v[0] * 60; k++) { app.touch(App.MOVE, 0, (200 + 60 * (float) Math.sin(k * 0.35)) * s, 600 * s, clock); step(); }
                app.touch(App.UP, 0, 200 * s, 600 * s, clock);
            }
            else if (p[0].equals("until")) { gl.skip = true; for (int k = 0; k < 60 * 90 && !app.where().contains(p[1]); k++) step(); }
            else if (p[0].equals("film")) { for (int k = 0; k < v[0]; k++) { run(v[1] - 1 / 60f); gl.skip = false; step(); out.add(gl.image()); } System.out.println(app.where()); }
            else if (p[0].equals("win")) { app.demo(v[0] > 0); }
            else if (p[0].equals("shot")) { gl.skip = false; step(); out.add(gl.image()); System.out.println(out.size() + ": " + app.where()); }
        }
        int cols = Math.min(out.size(), 6), rows = (out.size() + cols - 1) / cols;
        BufferedImage im = new BufferedImage(cols * w + (cols - 1) * 8, rows * h + (rows - 1) * 8, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = im.createGraphics();
        for (int k = 0; k < out.size(); k++) g.drawImage(out.get(k), k % cols * (w + 8), k / cols * (h + 8), null);
        javax.imageio.ImageIO.write(im, "png", new java.io.File(a[0]));
    }
    static float lastX, lastY;
}
