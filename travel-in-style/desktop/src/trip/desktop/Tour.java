package trip.desktop;

import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.File;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import javax.imageio.ImageIO;
import trip.audio.Sound;
import trip.game.App;
import trip.game.Auto;

/**
 * Runs the real game and takes pictures: Tour out WIDTH HEIGHT SCALE [save=TEXT] [who=best] [ways=5] words...
 * start PART, wait SECONDS, tap X Y, press NAME, until NAME (plays on until that beat), end, menu/album/tips, shot, hold SECONDS (the gas), film N GAP (N pictures while it plays on); journey N: plays it all with a picture of every
 * N-th thing that happens. Pictures go side by side, eight to a file: out_0.jpg and so on.
 */
public final class Tour {
    static App app; static DesktopGl gl; static Auto auto;
    static float played;
    static List<BufferedImage> shots = new ArrayList<BufferedImage>();
    static int w, h, files; static float k; static String out;

    static void frame() { gl.skip = true; app.frame(1 / 60f); played += 1 / 60f; gl.skip = false; }
    static void run(float s) { int n = Math.max(1, Math.round(s * 60)); for (int i = 0; i < n; i++) frame(); }
    static void shot() throws Exception { gl.skip = false; app.frame(1 / 60f); BufferedImage im = gl.image(), o = new BufferedImage(Math.round(w * k), Math.round(h * k), BufferedImage.TYPE_INT_RGB); Graphics2D g = o.createGraphics(); g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR); BufferedImage half = im; if (k <= 0.5f) { half = new BufferedImage(w / 2, h / 2, BufferedImage.TYPE_INT_RGB); Graphics2D q = half.createGraphics(); q.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR); q.drawImage(im, 0, 0, w / 2, h / 2, null); } g.drawImage(half, 0, 0, o.getWidth(), o.getHeight(), null); shots.add(o); if (shots.size() == 8) save(); }
    static void save() throws Exception { if (shots.isEmpty()) return; int sw = Math.round(w * k), sh = Math.round(h * k); BufferedImage o = new BufferedImage(sw * shots.size(), sh, BufferedImage.TYPE_INT_RGB); for (int i = 0; i < shots.size(); i++) o.createGraphics().drawImage(shots.get(i), i * sw, 0, null); ImageIO.write(o, "jpg", new File(out + "_" + files++ + ".jpg")); shots.clear(); }

    public static void main(String[] a) throws Exception {
        out = a[0]; w = Integer.parseInt(a[1]); h = Integer.parseInt(a[2]); k = Float.parseFloat(a[3]);
        gl = new DesktopGl(w, h);
        int i = 4; String saved = null;
        if (i < a.length && a[i].startsWith("save=")) saved = a[i++].substring(5).replace("/", "\n");
        Box box = new Box(saved);
        app = new App(box, new Sound());
        app.insets(h > w * 2 ? 70 * w / 1080f : 30, 30); app.resized(w, h); app.created(gl);
        auto = new Auto(app, new Runnable() { public void run() { frame(); } });
        for (int n = 0; n < 400 && app.covered(); n++) { Thread.sleep(10); frame(); }
        for (; i < a.length; i++) {
            String c = a[i];
            if (c.startsWith("who=")) auto.who = c.substring(4);
            else if (c.startsWith("foot=")) auto.foot = Integer.parseInt(c.substring(5));
            else if (c.startsWith("ways=")) auto.ways = Integer.parseInt(c.substring(5));
            else if (c.equals("start")) auto.start(Integer.parseInt(a[++i]));
            else if (c.equals("wait")) run(Float.parseFloat(a[++i]));
            else if (c.equals("tap")) auto.tap(Float.parseFloat(a[++i]), Float.parseFloat(a[++i]));
            else if (c.equals("hold")) { int q = Math.round(Float.parseFloat(a[++i]) * 60); app.touch(App.DOWN, 0, w * 0.4f, h * 0.55f); for (int j = 0; j < q; j++) frame(); app.touch(App.UP, 0, w * 0.4f, h * 0.55f); }
            else if (c.equals("film")) { int m = Integer.parseInt(a[++i]); float gap = Float.parseFloat(a[++i]); for (int j = 0; j < m; j++) { float t = played; while (played - t < gap) auto.act(); shot(); } }
            else if (c.equals("press")) { run(0.05f); if (!auto.press(a[++i])) throw new Exception("no button " + a[i] + " but " + app.buttonNames()); }
            else if (c.equals("menu") || c.equals("album") || c.equals("tips") || c.equals("play")) { auto.go(c); run(0.6f); }
            else if (c.equals("until")) { String n = a[++i]; int g = 0; while (!(auto.at() + "/" + (auto.trip() == null ? "" : auto.trip().here())).contains(n) && !auto.ended()) { auto.act(); if (g++ > 4000) throw new Exception("never " + n + ", at " + auto.at()); } }
            else if (c.equals("says")) { String n = a[++i]; int g = 0; while (!app.words().contains(n)) { if (auto.ended() || g++ > 6000) { System.out.println("nobody says " + n); break; } auto.act(); } }
            else if (c.equals("tie")) { int g = auto.a.ties; while (auto.a.ties == g && !auto.ended()) auto.act(); }
            else if (c.equals("memory")) { int g = 0; while (!app.remembering()) { if (auto.ended() || g++ > 6000) { System.out.println("no memory"); break; } auto.act(); } }
            else if (c.equals("shot")) { Thread.sleep(150); run(0.05f); shot(); }
            else if (c.equals("journey")) {
                int every = Integer.parseInt(a[++i]), n = 0, stuck = 0; HashMap<String, Float> spent = new HashMap<String, Float>(); Object last = null; int acts = 0; float t0 = played;
                while (!auto.ended()) {
                    String kind = auto.kind(); float b = played; Object now = auto.beat();
                    if (now != last) { last = now; stuck = 0; if (every > 0 && !kind.equals("wait") && n++ % every == 0) { run(0.5f); Thread.sleep(20); shot(); } } else if (stuck++ > 900) { shot(); save(); throw new Exception("stuck at " + auto.at() + ": " + auto.why()); }
                    auto.act(); acts++;
                    Float f = spent.get(kind); spent.put(kind, (f == null ? 0 : f) + played - b);
                }
                System.out.println(String.format("journey %.1f min, %d touches", (played - t0) / 60, acts)); System.out.println(spent); System.out.println(auto.drove());
                run(1.2f); shot();
            } else throw new Exception("What is " + c);
        }
        save();
        if (System.getProperty("keep") != null) java.nio.file.Files.write(new File(System.getProperty("keep")).toPath(), box.saved == null ? new byte[0] : box.saved.getBytes("UTF-8"));
    }
}
