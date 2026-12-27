package nose.desktop;

import nose.game.*;
import nose.sim.*;

/** Hands that play the real game through touches, without pictures. Pupil lessons: a pupil that only copies the shown hand. Pupil road from to [folder from to every: pictures of one duel, in its seconds]: ordinary hands that saw the lessons; reports stuck duels. */
public final class Pupil {
    static App app; static double t; static final int W = 540, H = 1170; static DesktopGl g; static java.util.Random q = new java.util.Random(4);
    static double filmFrom = -1, filmTo, every; static int shots; static String folder;
    static void step() {
        t += 1 / 60.0; app.clock(t); double c = app.page == App.PLAY ? app.show.duel.time : -1; boolean film = filmFrom >= 0 && c >= filmFrom + shots * every && c < filmTo; g.skip = !film; app.frame(1 / 60f, t); if (film) try { javax.imageio.ImageIO.write(g.image(), "jpg", new java.io.File(folder, String.format("%03d.jpg", shots++))); } catch (java.io.IOException e) { throw new RuntimeException(e); }
    }
    static void swipe(float a, float b, float c, float d) { app.touch(App.DOWN, 0, a, b, t); for (int i = 1; i <= 7; i++) { step(); app.touch(App.MOVE, 0, a + (c - a) * i / 7, b + (d - b) * i / 7, t); } app.touch(App.UP, 0, c, d, t); step(); }
    static void tap(float x, float y) { app.touch(App.DOWN, 0, x, y, t); for (int i = 0; i < 4; i++) step(); app.touch(App.UP, 0, x, y, t); step(); }
    static void press(String id) { step(); for (String s : app.buttons()) { String[] c = s.split(" "); if (c[0].equals(id)) { tap(Float.parseFloat(c[1]) * W / 1000, Float.parseFloat(c[2]) * W / 1000); return; } } throw new RuntimeException("no button " + id + " on page " + app.page); }
    static void open(String save) { Disk d = new Disk(); d.saved = save; app = new App(d); app.resized(W, H); app.created(g); app.resized(W, H); t = 5; for (int i = 0; i < 20; i++) step(); }
    public static void main(String[] a) {
        g = new DesktopGl(W, H); g.skip = true; if (a.length > 3) { folder = a[3]; new java.io.File(folder).mkdirs(); filmFrom = Double.parseDouble(a[4]); filmTo = Double.parseDouble(a[5]); every = Double.parseDouble(a[6]); }
        if (a[0].equals("lessons")) for (int l = 0; l < Coach.COUNT; l++) for (int late = 0; late < 3; late++) {
            open(null); app.go(App.LESSONS); press("lesson" + l); double t0 = t; Coach c = app.coach; int beat = c.beat; int wrong = 0; while (app.page == App.PLAY && t - t0 < 120 && !c.gaveUp) { if (c.beat != beat && c.hand != 0) { beat = c.beat; int hand = c.hand; for (int i = 0; i < late * 3; i++) step(); float n = late * 14; if (hand == 1) swipe(c.hx0, c.hy0, c.hx1 + (float) q.nextGaussian() * n, c.hy1 + (float) q.nextGaussian() * n); else tap(c.hx1, c.hy1); } else step(); }
            System.out.printf("lesson %d %-18s hand late by %3d ms: %s in %.0f s%n", l + 1, Coach.TITLE[l], late * 50, c.gaveUp ? "NOT PASSED" : app.page == App.PLAY ? "STUCK" : "passed", t - t0); }
        else for (int n = Integer.parseInt(a[1]); n <= Integer.parseInt(a[2]); n++) {
            int won = 0, runs = folder != null ? 1 : 4; float time = 0; String extra = ""; for (int k = 0; k < runs; k++) {
                open("stop=" + n + "\nlearnt=0,1,2,3,4,5,6,7\n"); press("play"); if (n > 0) press("fight"); Duel d = app.show.duel; int seen = -1; double when = 0, next = t + 1; boolean will = false; while (app.page == App.PLAY && d.time < 400) {
                    Shot c = d.coming(.6f); if (c != null && c.number != seen) { seen = c.number; will = c.part != null || !(c.hot || d.you.full()); when = t + c.left() - .13 + q.nextGaussian() * .07; } if (will && t >= when) { will = false; tap(200, 900); continue; }
                    if (t > next && d.over < 0 && (d.coming(.5f) == null || d.you.full()) && (d.golden() || d.you.full() || q.nextFloat() < .02f)) { int s = -1; for (int i = 0; i < 7; i++) { int z = (i + (int) (t * .2)) % 7; if (d.foe.worn[z] != null) s = z; } if (s < 0) s = 6; float[] o = new float[3]; float x0 = d.foe.x(); step(); float lead = d.rival.twist == Duel.SWING ? (d.foe.x() - x0) * 60 * .45f : -d.gust() * .42f; app.stage().screen(d.foe.x() + d.foe.slotX(s) + lead, d.foe.y() + d.foe.slotY(s), -.85f, o); swipe(160, 850, o[0] + (float) q.nextGaussian() * 22, o[1] + (float) q.nextGaussian() * 22); next = t + .35; continue; } step(); }
                if (d.time >= 400) extra += " STUCK"; if (d.over == 0) won++; time += d.time; } System.out.printf("%2d %-18s won %d of %d, %.0f s%s%n", n, Rivals.road(n).name, won, runs, time / runs, extra); }
    }
}
