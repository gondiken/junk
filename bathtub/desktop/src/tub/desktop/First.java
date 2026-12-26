package tub.desktop;

import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.File;
import javax.imageio.ImageIO;
import tub.game.App;
import tub.sim.House;
import tub.sim.Night;
import tub.sim.Solver;
import tub.sim.Who;

/** What somebody sees who plays for the first time, one picture a second, twelve on a sheet: First FOLDER NIGHTS. They look around, tap what glows, and are wrong now and then. */
public final class First {
    private static String out, doing = "opens the game"; private static float clock, next; private static int sheet, on; private static BufferedImage page;
    private static final int W = 270, H = 600, ACROSS = 6, DOWN = 2;
    private static void run(float secs) throws Exception {
        for (float end = clock + secs; clock < end; clock += Tour.DT) { boolean shot = clock >= next; Tour.gl.skip = !shot; Tour.frame(); if (shot) { next += 1; add(); } }
        Tour.gl.skip = false;
    }
    private static void add() throws Exception {
        if (page == null) { page = new BufferedImage(W * ACROSS, (H + 26) * DOWN, BufferedImage.TYPE_INT_RGB); on = 0; }
        Graphics2D g = page.createGraphics(); int x = on % ACROSS * W, y = on / ACROSS * (H + 26); g.drawImage(Tour.gl.image().getScaledInstance(W, H, java.awt.Image.SCALE_AREA_AVERAGING), x, y + 26, null);
        g.setColor(Color.WHITE); g.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 14)); g.drawString((int) clock + " s: " + doing, x + 6, y + 18); if (++on == ACROSS * DOWN) flush();
    }
    private static void flush() throws Exception { if (page != null) ImageIO.write(page, "jpg", new File(out, String.format("sheet%02d.jpg", sheet++))); page = null; }
    private static void tap(float x, float y, String what) throws Exception { doing = what; Tour.app.touch(App.DOWN, 0, x, y); run(0.1f); Tour.app.touch(App.UP, 0, x, y); run(0.6f); }
    private static void press(String n) throws Exception { float[] p = Tour.app.button(n); if (p != null) tap(p[0], p[1], "presses " + n); }
    private static void lead(Who w, int[] path) throws Exception {
        doing = "drags " + w.name; float[] p = Tour.app.play().bedAt(w); Tour.app.touch(App.DOWN, 0, p[0], p[1]); run(0.2f);
        for (int i = 1; i < path.length; i++) { float[] q = Tour.app.play().roomAt(path[i]); for (int s = 1; s <= 18; s++) { Tour.app.touch(App.MOVE, 0, p[0] + (q[0] - p[0]) * s / 18, p[1] + (q[1] - p[1]) * s / 18); run(Tour.DT); } p = q; }
        Tour.app.touch(App.UP, 0, p[0], p[1]); doing = "watches"; run(0.3f);
    }
    public static void main(String[] a) throws Exception {
        out = a[0]; int nights = Integer.parseInt(a[1]); Tour.make(1080, 2400, null); run(9); press("play"); int tried = -1;
        while (Tour.app.saved().next(43) < nights && clock < 320) {
            int s = Tour.app.screen();
            if (s == App.STORY) { doing = "reads"; run(3); tap(540, 1500, "turns the page"); }
            else if (s == App.CAUGHT) { doing = "watches"; run(2.5f); press("on"); }
            else if (s == App.PLAY && Tour.app.noteUp()) { doing = "reads"; run(3); tap(540, 1000, "closes the note"); }
            else if (s == App.PLAY && Tour.app.play().phase() != 1 && Tour.app.play().phase() != 3) {
                Night n = Tour.app.play().night(); doing = "looks"; run(1.5f); boolean wrong = n.number % 2 == 1 && tried != n.number && n.number > 0;
                if (tried != n.number) for (int t : n.number > 1 && n.number < 5 ? n.found : n.key) { float[] p = Tour.app.play().clueAt(t); tap(p[0], p[1], "taps what glows"); run(1.6f); }
                tried = n.number; doing = "thinks"; run(2); Night.Walk w = n.truth.get(0);
                if (wrong) for (Who o : Who.NOW) if (o != w.who && Tour.app.play().up(o)) { int[] best = null; for (int[] q : Solver.ways(n, o, w.path[w.path.length - 1], House.ROOMS).values()) if (best == null || q.length < best.length) best = q; if (best != null && best.length > 1) { w = new Night.Walk(o, best); break; } }
                lead(w.who, w.path); run(1);
            } else run(0.5f);
        }
        run(2); flush(); System.out.println("After " + clock + " s: " + Tour.app.saved().next(43) + " nights"); System.exit(0);
    }
}
