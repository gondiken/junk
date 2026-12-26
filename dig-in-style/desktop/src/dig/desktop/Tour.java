package dig.desktop;

import dig.audio.Sound;
import dig.game.App;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.File;
import java.util.ArrayList;
import java.util.List;
import javax.imageio.ImageIO;

/**
 * Runs the real game and takes pictures: Tour out.png WIDTH HEIGHT SCALE [save=TEXT] words...
 * title, shelf N, play N, wait SECONDS, tap X Y, press NAME, answer (plays the bottle's answer), drag X Y X Y, shot.
 */
public final class Tour {
    static App app;
    static DesktopGl gl;
    static final float DT = 1 / 60f;

    public static void main(String[] a) throws Exception {
        int w = Integer.parseInt(a[1]), h = Integer.parseInt(a[2]);
        float k = Float.parseFloat(a[3]);
        gl = new DesktopGl(w, h);
        String saved = null;
        int i = 4;
        if (a[i].startsWith("save=")) saved = a[i++].substring(5).replace('/', '\n');
        app = new App(new Box(saved), new Sound());
        app.insets(h > w * 2 ? 90 : 40, 30);
        app.resized(w, h);
        app.created(gl);
        List<BufferedImage> shots = new ArrayList<BufferedImage>();
        for (; i < a.length; i++) {
            String c = a[i];
            if (c.equals("title")) app.go(App.TITLE, 0);
            else if (c.equals("shelf")) app.go(App.SHELF, Integer.parseInt(a[++i]) - 1);
            else if (c.equals("play")) app.go(App.PLAY, Integer.parseInt(a[++i]) - 1);
            else if (c.equals("wait")) run(Float.parseFloat(a[++i]));
            else if (c.equals("tap")) { tap(Float.parseFloat(a[++i]), Float.parseFloat(a[++i])); }
            else if (c.equals("press")) { run(0.1f); float[] p = app.button(a[++i]); if (p == null) throw new Exception("no button " + a[i]); tap(p[0], p[1]); }
            else if (c.equals("answer")) new Finger(app).play(0, 1, Float.parseFloat(a[++i]));
            else if (c.equals("drag")) { float x = f(a[++i]), y = f(a[++i]), x1 = f(a[++i]), y1 = f(a[++i]); app.touch(App.DOWN, 0, x, y); for (int n = 1; n <= 20; n++) { app.touch(App.MOVE, 0, x + (x1 - x) * n / 20, y + (y1 - y) * n / 20); app.frame(DT); } app.touch(App.UP, 0, x1, y1); run(0.05f); }
            else if (c.equals("shot")) shots.add(gl.image());
            else throw new Exception("What is " + c);
        }
        int sw = Math.round(w * k), sh = Math.round(h * k);
        BufferedImage o = new BufferedImage(sw * shots.size(), sh, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = o.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        for (int n = 0; n < shots.size(); n++) g.drawImage(shots.get(n), n * sw, 0, sw, sh, null);
        ImageIO.write(o, "png", new File(a[0]));
    }
    static float f(String s) { return Float.parseFloat(s); }
    /** Only the last frame before a picture is painted. */
    static void run(float secs) { int n = Math.max(1, Math.round(secs / DT)); for (int i = 0; i < n; i++) { gl.skip = i < n - 1; app.frame(DT); } gl.skip = false; }
    static void tapAt(float x, float y, float after) { app.touch(App.DOWN, 0, x, y); run(DT); app.touch(App.UP, 0, x, y); run(after); }
    static void tap(float x, float y) { app.touch(App.DOWN, 0, x, y); run(DT * 3); app.touch(App.UP, 0, x, y); run(0.05f); }
}
