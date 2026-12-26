package nail.desktop;

import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.File;
import java.util.ArrayList;
import java.util.List;
import javax.imageio.ImageIO;
import nail.audio.Sound;
import nail.game.App;
import nail.sim.Field;
import nail.sim.Pole;
import nail.sim.Who;

/**
 * Runs the real game and takes pictures: Tour out.png WIDTH HEIGHT SCALE words...
 * wait SECONDS, tap X Y, press NAME, drag WHO X Y [X Y ...] (field units, along a line), trick WHO, shot, state, story "...", level N.
 */
public final class Tour {
    static App app; static DesktopGl gl; static final float DT = 1 / 60f;
    static void open(int w, int h, String saved) { gl = new DesktopGl(w, h); app = new App(new Box(saved), new Sound()); app.insets(h > w * 2 ? 90 : 40, 30); app.created(gl, w, h); }
    public static void main(String[] a) throws Exception {
        int w = Integer.parseInt(a[1]), h = Integer.parseInt(a[2]); float k = Float.parseFloat(a[3]); int i = 4; String saved = null; if (a[i].startsWith("save=")) saved = a[i++].substring(5).replace('/', '\n');
        open(w, h, saved); List<BufferedImage> shots = new ArrayList<BufferedImage>();
        try { for (; i < a.length; i++) i = go(a, i, shots); } catch (Exception e) { e.printStackTrace(System.out); run(0.02f); shots.add(gl.image()); }
        if (!shots.isEmpty()) save(shots, a[0], w, h, k);
    }
    static int go(String[] a, int i, List<BufferedImage> shots) throws Exception {
        String c = a[i];
        if (c.equals("wait")) run(f(a[++i]));
        else if (c.equals("tap")) tap(f(a[++i]), f(a[++i]));
        else if (c.equals("press")) press(a[++i]);
        else if (c.equals("trick")) press("trick" + who(a[++i]));
        else if (c.equals("shot")) { run(0.02f); shots.add(gl.image()); }
        else if (c.equals("film")) { int n = Integer.parseInt(a[++i]); float gap = f(a[++i]); for (int q = 0; q < n; q++) { run(gap); shots.add(gl.image()); } }
        else if (c.equals("win")) { app.b.win(); run(3); }
        else if (c.equals("lose")) { app.b.lose("Rust got everyone.", "Close the ring sooner."); run(3); }
        else if (c.equals("add")) { String q = a[++i]; float x = f(a[++i]), y = f(a[++i]); if (q.equals("magnet")) app.b.f.magnet(x, y); else if (q.equals("hopper")) app.b.f.hopper(x, y); else if (q.equals("lid")) app.b.nest(x, y, 20, 1, 16).roams = true; else app.b.f.lump(x, y); }
        else if (c.equals("open")) app.open(Integer.parseInt(a[++i]));
        else if (c.equals("state")) state();
        else if (c.equals("at") || c.equals("map")) { int n = Integer.parseInt(a[++i]); nail.game.Story t = new nail.game.Story(); t.first = Integer.parseInt(a[++i]); t.second = Integer.parseInt(a[++i]); for (int q = 0; q < n; q++) { t.at = q; nail.game.Levels.skip(t, q); } t.at = n; if (c.equals("map")) app.visit(t); else app.begin(t); }
        else if (c.equals("bot")) { float secs = f(a[++i]); Bot bot = new Bot(Bot.PLAN, 0.05f, 3); for (float q = 0; q < secs && app.b.result == 0; q += DT) { gl.skip = true; bot.act(app.b, DT); app.frame(DT); } gl.skip = false; }
        else if (c.equals("drag")) { int p = who(a[++i]); List<Float> l = new ArrayList<Float>(); while (i + 1 < a.length && a[i + 1].matches("-?[0-9.]+")) l.add(f(a[++i])); drag(p, l); }
        else throw new Exception("What is " + c);
        return i;
    }
    static int who(String s) { for (int i = 0; i < Who.COUNT; i++) if (Who.NAME[i].toLowerCase().startsWith(s)) return i; return Integer.parseInt(s); }
    static void state() { Field f = app.b.f; System.out.printf("%.0f s stage %d goal %s %d | iron %d rust %d loose %d | says %s | result %d%n", app.b.clock, app.b.stage, app.b.goal, app.b.goalLeft, f.filings(0), f.filings(1), f.filings(2), app.b.saying(), app.b.result); for (Pole p : f.poles) System.out.printf("   %s side %d at %.1f %.1f has %d lent %d cover %.2f health %.2f%n", p.captain() ? Who.NAME[p.who] : "kind" + p.kind, p.side, p.x, p.y, p.count, p.lent, p.cover, p.health); }
    static void drag(int who, List<Float> l) {
        Pole p = app.b.mine(who); if (p == null) { System.out.println("no " + who); return; } float x = p.x, y = p.y; app.touch(App.DOWN, who, app.v.sx(x), app.v.sy(y)); run(DT);
        for (int j = 0; j < l.size(); j += 2) { float tx = l.get(j), ty = l.get(j + 1); int n = 8; for (int q = 1; q <= n; q++) { app.touch(App.MOVE, who, app.v.sx(x + (tx - x) * q / n), app.v.sy(y + (ty - y) * q / n)); run(DT); } x = tx; y = ty; }
        app.touch(App.UP, who, app.v.sx(x), app.v.sy(y)); run(DT);
    }
    static float f(String s) { return Float.parseFloat(s); }
    static void press(String b) throws Exception { run(0.02f); for (nail.game.Ui.Hit q : app.ui.hits) if (q.id.equals(b)) { tap((q.x + q.w / 2) * app.ui.s, (q.y + q.h / 2) * app.ui.s); return; } throw new Exception("no button " + b); }
    static void run(float secs) { int n = Math.max(1, Math.round(secs / DT)); for (int i = 0; i < n; i++) { gl.skip = i < n - 1; app.frame(DT); } gl.skip = false; }
    static void tap(float x, float y) { app.touch(App.DOWN, 9, x, y); run(0.05f); app.touch(App.UP, 9, x, y); run(0.03f); }
    static void save(List<BufferedImage> shots, String name, int w, int h, float k) throws Exception {
        int sw = Math.round(w * k), sh = Math.round(h * k); BufferedImage o = new BufferedImage(sw * shots.size(), sh, BufferedImage.TYPE_INT_RGB); Graphics2D g = o.createGraphics(); g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
        for (int n = 0; n < shots.size(); n++) g.drawImage(shots.get(n), n * sw, 0, sw, sh, null); ImageIO.write(o, "png", new File(name));
    }
}
