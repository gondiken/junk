package tub.desktop;

import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.File;
import java.util.ArrayList;
import java.util.List;
import javax.imageio.ImageIO;
import tub.audio.Sound;
import tub.game.App;
import tub.sim.Night;
import tub.sim.Who;

/**
 * Runs the real game and takes pictures: Tour out.png WIDTH HEIGHT SCALE [save=TEXT] words...
 * SAVE may be done=N for N nights solved. title, night N, nights, book, wait SECONDS, tap X Y, drag X,Y,X,Y..., press NAME, ask N (taps the Nth trace), lead WHO ROOMS, answer, shot. Rooms are written as in nights.txt.
 */
public final class Tour {
    /** Play without painting, which is much faster. */
    static boolean blind;
    static App app; static DesktopGl gl; static final float DT = 1 / 60f;
    static void make(int w, int h, String saved) {
        if (gl == null) gl = new DesktopGl(w, h); Box.drawing = true; app = new App(new Box(saved), new Sound()); app.insets(h > w * 2 ? 90 : 40, 30); app.resized(w, h); app.created(gl); Box.drawing = false;
    }
    public static void main(String[] a) throws Exception {
        int w = Integer.parseInt(a[1]), h = Integer.parseInt(a[2]), i = 4; float k = Float.parseFloat(a[3]); String saved = null;
        if (a[i].startsWith("save=")) { saved = a[i++].substring(5).replace('/', '\n'); if (saved.startsWith("done=")) saved = done(Integer.parseInt(saved.substring(5))); }
        make(w, h, saved); List<BufferedImage> shots = new ArrayList<BufferedImage>();
        for (; i < a.length; i++) {
            String c = a[i];
            if (c.equals("title")) app.show(App.TITLE); else if (c.equals("nights")) app.show(App.NIGHTS); else if (c.equals("book")) app.show(App.BOOK);
            else if (c.equals("notes")) app.show(App.NOTES); else if (c.equals("set")) app.show(App.SET);
            else if (c.equals("night")) app.night(Integer.parseInt(a[++i]) - 1);
            else if (c.equals("wait")) run(Float.parseFloat(a[++i]));
            else if (c.equals("tap")) tap(Float.parseFloat(a[++i]), Float.parseFloat(a[++i]));
            else if (c.equals("ask")) { int n = Integer.parseInt(a[++i]); for (int t : app.play().night().found) if (n-- == 0) { float[] p = app.play().clueAt(t); tap(p[0], p[1]); } }
            else if (c.equals("drag")) { String[] q = a[++i].split(","); float x = Float.parseFloat(q[0]), y = Float.parseFloat(q[1]); app.touch(App.DOWN, 0, x, y); run(0.15f); for (int j = 2; j + 1 < q.length; j += 2) { float x1 = Float.parseFloat(q[j]), y1 = Float.parseFloat(q[j + 1]); for (int s = 1; s <= 18; s++) { app.touch(App.MOVE, 0, x + (x1 - x) * s / 18, y + (y1 - y) * s / 18); run(DT); } x = x1; y = y1; } app.touch(App.UP, 0, x, y); run(DT * 2); }
            else if (c.equals("press")) press(a[++i]);
            else if (c.equals("lead")) lead(a[++i], a[++i], true); else if (c.equals("hold")) lead(a[++i], a[++i], false);
            else if (c.equals("answer")) answer();
            else if (c.equals("shot")) shots.add(gl.image());
            else throw new Exception("What is " + c);
        }
        int sw = Math.round(w * k), sh = Math.round(h * k); BufferedImage o = new BufferedImage(sw * shots.size(), sh, BufferedImage.TYPE_INT_RGB); Graphics2D g = o.createGraphics(); g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
        for (int n = 0; n < shots.size(); n++) { BufferedImage s = shots.get(n); if (k <= 0.5f) { BufferedImage m = new BufferedImage(w / 2, h / 2, BufferedImage.TYPE_INT_RGB); Graphics2D q = m.createGraphics(); q.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR); q.drawImage(s, 0, 0, w / 2, h / 2, null); s = m; } g.drawImage(s, n * sw, 0, sw, sh, null); }
        ImageIO.write(o, "png", new File(a[0]));
    }
    /** A game in which so many nights are solved and everything before has been read. */
    static String done(int n) { StringBuilder b = new StringBuilder(); for (int i = 0; i < 80; i++) b.append(i < n ? i % 3 == 0 ? 1 : 2 : 0); return b + "\n1 1 1 " + 99 + " 99 0 0\n511 511 511 511 511 511 511 511 511\n511 511 511 511 511 511 511 511\n"; }
    static void frame() { Box.drawing = true; app.frame(DT); Box.drawing = false; }
    /** Only the last frame before a picture is painted. */
    static void run(float secs) { int n = Math.max(1, Math.round(secs / DT)); for (int i = 0; i < n; i++) { gl.skip = blind || i < n - 1; frame(); } gl.skip = blind; }
    static void tap(float x, float y) { app.touch(App.DOWN, 0, x, y); run(DT * 3); app.touch(App.UP, 0, x, y); run(0.05f); }
    static void press(String n) { run(0.05f); float[] p = app.button(n); if (p == null) throw new RuntimeException("no button " + n); tap(p[0], p[1]); }
    static void lead(String who, String rooms, boolean drop) {
        Who w = Who.find(app.play().night().past, who); float[] p = app.play().bedAt(w); app.touch(App.DOWN, 0, p[0], p[1]); run(DT);
        for (int i = 0; i + 1 < rooms.length(); i += 2) { float[] q = app.play().roomAt((rooms.charAt(i) - '0') * 3 + rooms.charAt(i + 1) - '0'); for (int s = 1; s <= 8; s++) { app.touch(App.MOVE, 0, p[0] + (q[0] - p[0]) * s / 8, p[1] + (q[1] - p[1]) * s / 8); run(DT); } p = q; }
        if (drop) { app.touch(App.UP, 0, p[0], p[1]); run(DT * 2); }
    }
    static void answer() { for (int t : app.play().night().key) { float[] p = app.play().clueAt(t); tap(p[0], p[1]); } for (Night.Walk w : app.play().night().truth) { StringBuilder b = new StringBuilder(); for (int r : w.path) b.append(r / 3).append(r % 3); lead(w.who.id, b.toString(), true); } }
}
