package rule.desktop;

import rule.audio.Sound;
import rule.game.App;
import rule.game.Table;
import rule.sim.Mind;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.File;
import java.util.ArrayList;
import java.util.List;
import javax.imageio.ImageIO;

/**
 * Runs the real game and takes pictures: Tour out.png WIDTH HEIGHT SCALE [save=TEXT] words...
 * wait SECONDS, tap X Y, tile X Y, press NAME, drag X Y X Y, auto TURNS (a computer plays for you), acts (it plays, but does not end the turn), end (until the carpet is finished), shot, map.
 */
public final class Tour {
    static App app;
    static DesktopGl gl;
    static final float DT = 1 / 60f;

    static void open(int w, int h, String saved) {
        gl = new DesktopGl(w, h);
        app = new App(new Box(saved), new Sound());
        app.insets(h > w * 2 ? 90 : 40, 30);
        app.resized(w, h);
        app.created(gl);
    }

    public static void main(String[] a) throws Exception {
        int w = Integer.parseInt(a[1]), h = Integer.parseInt(a[2]);
        float k = Float.parseFloat(a[3]);
        String saved = null;
        int i = 4;
        if (a[i].startsWith("save=")) saved = a[i++].substring(5).replace('/', '\n');
        open(w, h, saved);
        List<BufferedImage> shots = new ArrayList<BufferedImage>();
        for (; i < a.length; i++) {
            String c = a[i];
            Table t = app.table;
            if (c.equals("wait")) run(f(a[++i]));
            else if (c.equals("tap")) tap(f(a[++i]), f(a[++i]));
            else if (c.equals("tile")) { ready(); float[] p = app.tileAt(Integer.parseInt(a[++i]) + Integer.parseInt(a[++i]) * t.w.w); tap(p[0], p[1]); }
            else if (c.equals("press")) press(a[++i]);
            else if (c.equals("open")) { app.open(Integer.parseInt(a[++i])); run(0.1f); }
            else if (c.equals("begin")) { app.begin(Integer.parseInt(a[++i]) - 1); run(0.5f); }
            else if (c.equals("drag")) { float x = f(a[++i]), y = f(a[++i]), x1 = f(a[++i]), y1 = f(a[++i]); app.touch(App.DOWN, 0, x, y); for (int n = 1; n <= 20; n++) { app.touch(App.MOVE, 0, x + (x1 - x) * n / 20, y + (y1 - y) * n / 20); app.frame(DT); } app.touch(App.UP, 0, x1, y1); run(0.05f); }
            else if (c.equals("auto")) for (int n = Integer.parseInt(a[++i]); n > 0 && t.w.winner < 0; n--) { ready(); t.robot(me(t), true); ready(); }
            else if (c.equals("acts")) { ready(); t.robot(me(t), false); run(1); }
            else if (c.equals("end")) { for (int n = 0; n < 60 && t.w.winner < 0; n++) { ready(); if (t.w.winner < 0) t.robot(me(t), true); } for (int n = 0; n < 1200 && t.phase != Table.OVER; n++) run(DT); run(2); }
            else if (c.equals("shot")) { run(0.05f); shots.add(gl.image()); }
            else if (c.equals("map")) { for (int y = 0; y < t.w.h; y++) { StringBuilder b = new StringBuilder(); for (int x = 0; x < t.w.w; x++) { int q = y * t.w.w + x; b.append(".TM~".charAt(t.w.land[q])).append(t.w.townAt(q) >= 0 ? "@" : t.w.unit(q) != null ? "u" : t.w.item[q] > 0 ? Integer.toHexString(t.w.item[q]) : " ").append(' '); } System.out.println(b); } }
            else throw new Exception("What is " + c);
        }
        int sw = Math.round(w * k), sh = Math.round(h * k);
        BufferedImage o = new BufferedImage(sw * shots.size(), sh, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = o.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        for (int n = 0; n < shots.size(); n++) g.drawImage(shots.get(n), n * sw, 0, sw, sh, null);
        ImageIO.write(o, "png", new File(a[0]));
    }
    static Mind me(Table t) { return new Mind(0, Mind.even(), 1, 7 + t.w.turn); }
    static float f(String s) { return Float.parseFloat(s); }
    static void press(String b) throws Exception { run(0.1f); float[] p = app.button(b); if (p == null) throw new Exception("no button " + b); tap(p[0], p[1]); run(0.6f); }
    /** Waits until the person may act, or everything is over. */
    static void ready() { for (int n = 0; n < 3600 && !app.table.mine() && app.table.phase != Table.OVER; n++) run(DT); run(0.3f); }
    /** Only the last frame before a picture is painted. */
    static void run(float secs) { int n = Math.max(1, Math.round(secs / DT)); for (int i = 0; i < n; i++) { gl.skip = i < n - 1; app.frame(DT); } gl.skip = false; }
    static void tap(float x, float y) { app.touch(App.DOWN, 0, x, y); run(DT * 3); app.touch(App.UP, 0, x, y); run(0.05f); }
}
