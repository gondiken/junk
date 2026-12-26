package wire.desktop;

import java.awt.image.BufferedImage;
import java.io.File;
import javax.imageio.ImageIO;
import wire.game.App;

/**
 * Plays the real game through its touch screen and keeps pictures: Tour out w h 'save;save' step ...
 * Steps: wait=S, tap=X,Y (parts of the screen), drag=X,Y,X,Y,S, down=X,Y, up, shot, strip=N,S (N pictures S apart), sheet (all pictures so far on one page), where.
 */
public final class Tour {
    static App app; static DesktopGl gl; static double clock = 10; static int W, H; static Runnable watch;
    static void step(double dt) { clock += dt; app.clock(clock); app.frame((float) dt, clock); if (watch != null) watch.run(); }
    static void run(double s) { int n = (int) Math.round(s * 60); for (int i = 0; i < n; i++) step(1 / 60.0); }
    static void drag(double x0, double y0, double x1, double y1, double s) { app.touch(App.DOWN, 0, (float) (x0 * W), (float) (y0 * H), clock); int n = Math.max(2, (int) Math.round(s * 120)); for (int i = 1; i <= n; i++) { if (i % 2 == 0) step(1 / 60.0); double k = i / (double) n; app.touch(App.MOVE, 0, (float) ((x0 + (x1 - x0) * k) * W), (float) ((y0 + (y1 - y0) * k) * H), clock + (i % 2) / 120.0); } app.touch(App.UP, 0, (float) (x1 * W), (float) (y1 * H), clock + 0.004); }
    static void open(String save, int w, int h) { W = w; H = h; if (gl == null) gl = new DesktopGl(w, h); Desk d = new Desk(); d.saved = save.isEmpty() ? null : save.replace(';', '\n'); app = new App(d); app.created(gl); app.density(h / 384f); app.resized(w, h); app.insets(w * 0.03f, 0); }
    public static void main(String[] v) throws Exception {
        open(v[3], Integer.parseInt(v[1]), Integer.parseInt(v[2])); java.util.List<BufferedImage> all = new java.util.ArrayList<BufferedImage>(); int n = 0;
        for (int i = 4; i < v.length; i++) {
            String k = v[i], a = ""; int e = k.indexOf('='); if (e > 0) { a = k.substring(e + 1); k = k.substring(0, e); } String[] q = a.split(","); double[] f = new double[q.length]; for (int j = 0; j < q.length; j++) try { f[j] = Double.parseDouble(q[j]); } catch (RuntimeException x) { }
            if (k.equals("wait")) { gl.skip = true; run(f[0]); gl.skip = false; } else if (k.equals("tap")) { app.touch(App.DOWN, 0, (float) f[0] * W, (float) f[1] * H, clock); step(1 / 60.0); step(1 / 60.0); step(1 / 60.0); app.touch(App.UP, 0, (float) f[0] * W, (float) f[1] * H, clock); }
            else if (k.equals("drag")) drag(f[0], f[1], f[2], f[3], f[4]); else if (k.equals("down")) app.touch(App.DOWN, 0, (float) f[0] * W, (float) f[1] * H, clock); else if (k.equals("up")) app.touch(App.UP, 0, 0, 0, clock);
            else if (k.equals("shot")) { step(1 / 60.0); BufferedImage im = gl.image(); all.add(im); ImageIO.write(im, "png", new File(v[0] + n++ + ".png")); } else if (k.equals("strip")) { for (int j = 0; j < f[0]; j++) { gl.skip = true; int m = Math.max(1, (int) Math.round(f[1] * 60)); for (int r = 1; r < m; r++) step(1 / 60.0); gl.skip = false; step(1 / 60.0); all.add(gl.image()); } }
            else if (k.equals("where")) System.out.println(app.where()); else if (k.equals("sheet")) { int c = f[0] > 0 ? (int) f[0] : 2, r = (all.size() + c - 1) / c; BufferedImage o = new BufferedImage(c * W, r * H, BufferedImage.TYPE_INT_RGB); for (int j = 0; j < all.size(); j++) o.getGraphics().drawImage(all.get(j), j % c * W, j / c * H, null); ImageIO.write(o, "png", new File(v[0] + "sheet.png")); all.clear(); }
            else throw new RuntimeException(k);
        }
    }
}
