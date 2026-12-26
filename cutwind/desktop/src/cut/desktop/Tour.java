package cut.desktop;

import cut.audio.Sound;
import cut.game.*;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.File;
import java.util.ArrayList;
import javax.imageio.ImageIO;

/**
 * Plays through a script and puts pictures side by side: Tour out.png width height words...
 * new | done:N (a save with N rivals beaten) | set:TEXT (a line of the save) | page:P | fly:R | shed | wait:S | play:S (a thumb plays) | tap:X,Y | drag:X1,Y1,X2,Y2,S
 * | lesson:K,HOW (the coach's lesson K with a pupil, see Pupil) | look (until a look back)
 * | award (waits for the end of the match) | cut (until a kite is cut) | cross (until lines saw) | shot | film:N,GAP (N pictures, GAP seconds apart)
 */
public final class Tour {
    static App app; static DesktopGl gl; static int W, H; static float unit; static Thumb thumb; static Pupil pupil; static final float DT = 1 / 60f;
    static ArrayList<BufferedImage> shots = new ArrayList<BufferedImage>();

    static void step(float secs, boolean play) {
        int n = Math.max(1, Math.round(secs / DT));
        for (int i = 0; i < n; i++) { if (play) { if (pupil != null && Peek.lesson(app)) pupil.step(app, DT, unit, W, H); else thumb.step(app, DT, unit, W, H); } gl.skip = quiet || i < n - 1; app.frame(DT); }
        gl.skip = false;
    }
    static boolean quiet;
    static float px(String s) { return (Float.parseFloat(s) - 5) * unit + W / 2f; }
    static float py(String s) { return H - Float.parseFloat(s) * unit; }

    public static void main(String[] v) throws Exception {
        W = Integer.parseInt(v[1]); H = Integer.parseInt(v[2]);
        unit = Math.min(W / 10f, H / 15f);
        String save = null; int i = 3;
        for (; i < v.length; i++) {
            if (v[i].startsWith("done:")) { int d = Integer.parseInt(v[i].substring(5)); StringBuilder b = new StringBuilder("done " + d + "\nset 1,1,1,1\n"); save = b.toString(); }
            else if (v[i].startsWith("set:")) save = save.replaceAll("(?m)^" + v[i].substring(4).split(" ")[0] + " .*\n", "") + v[i].substring(4) + "\n";
            else if (!v[i].equals("new")) break;
        }
        gl = new DesktopGl(W, H);
        Box box = new Box(save);
        app = new App(box, new Sound()); app.patient = true;
        app.insets(0.35f * unit, 0.2f * unit); app.resized(W, H); app.created(gl);
        thumb = new Thumb(2, 5, .3f, .6f, .3f, .1f);
        step(1, false);
        for (; i < v.length; i++) {
            String c = v[i], a = c.contains(":") ? c.substring(c.indexOf(':') + 1) : ""; String[] f = a.split(",");
            if (c.startsWith("page")) app.go(0, Integer.parseInt(a), Integer.parseInt(a) * 5);
            else if (c.startsWith("fly")) { int r = Integer.parseInt(a); app.go(1, r / 5, r); thumb = new Thumb(Peek.kites(app), 5, .3f, .6f, .3f, .1f); }
            else if (c.startsWith("lesson")) { app.lesson(Integer.parseInt(f[0])); pupil = new Pupil(f[1]); }
            else if (c.equals("look")) { quiet = true; for (int k = 0; k < 60 * 240 && Peek.state(app) != 4; k++) step(DT, true); quiet = false; step(DT, true); }
            else if (c.equals("two")) { app.go(0, 0, 0); app.pair(); }
            else if (c.equals("shed")) app.go(4, app.done() / 5 % 6, 0);
            else if (c.startsWith("win")) { Peek.win(app, Integer.parseInt(f[0]), f.length > 1 ? Integer.parseInt(f[1]) : 0); step(DT, false); }
            else if (c.startsWith("wait")) step(Float.parseFloat(a), false);
            else if (c.startsWith("play")) step(Float.parseFloat(a), true);
            else if (c.startsWith("tap")) { app.touch(0, 9, px(f[0]), py(f[1])); step(DT, false); app.touch(2, 9, px(f[0]), py(f[1])); step(DT, false); }
            else if (c.startsWith("press")) { app.touch(0, 9, px(f[0]), py(f[1])); step(.1f, false); }
            else if (c.startsWith("drag")) {
                float x1 = px(f[0]), y1 = py(f[1]), x2 = px(f[2]), y2 = py(f[3]); int n = Math.max(1, Math.round(Float.parseFloat(f[4]) / DT));
                app.touch(0, 9, x1, y1);
                for (int k = 1; k <= n; k++) { app.touch(1, 9, x1 + (x2 - x1) * k / n, y1 + (y2 - y1) * k / n); step(DT, false); }
                app.touch(2, 9, x2, y2);
            } else if (c.equals("award")) { quiet = true; for (int k = 0; k < 60 * 240 && app.state() == 1; k++) step(DT, true); quiet = false; System.out.println("state " + app.state() + " done " + app.done()); }
            else if (c.equals("cut")) { quiet = true; for (int k = 0; k < 60 * 240 && Peek.state(app) != 2; k++) step(DT, true); quiet = false; step(DT, true); }
            else if (c.equals("cross")) { quiet = true; for (int k = 0; k < 60 * 60 && Peek.duel(app).hurtA[1] + Peek.duel(app).hurtB[1] < 1; k++) step(DT, true); quiet = false; step(DT, true); }
            else if (c.equals("shot")) shots.add(gl.image());
            else if (c.startsWith("film")) for (int k = 0; k < Integer.parseInt(f[0]); k++) { step(Float.parseFloat(f[1]), true); shots.add(gl.image()); }
            else throw new RuntimeException(c);
        }
        int across = Math.min(shots.size(), Integer.getInteger("across", 6)), down = (shots.size() + across - 1) / across;
        BufferedImage o = new BufferedImage(across * (W + 6), down * (H + 6), BufferedImage.TYPE_INT_RGB);
        Graphics2D g = o.createGraphics();
        for (int k = 0; k < shots.size(); k++) g.drawImage(shots.get(k), k % across * (W + 6), k / across * (H + 6), null);
        ImageIO.write(o, "png", new File(v[0]));
    }
}
