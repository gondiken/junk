package shine.desktop;

import shine.game.*;
import java.io.File;

/** Opens the game on a page and takes pictures: Pages out save page|room seconds... */
public final class Pages {
    public static void main(String[] a) throws Exception {
        int w = 540, h = Integer.getInteger("h", 1170); DesktopGl gl = new DesktopGl(w, h); Desk d = new Desk(); d.saved = a[1].equals("-") ? null : a[1].equals("mid") ? Peek.mid() : a[1].equals("end") ? Peek.end() : a[1].matches("g[0-5]") ? Peek.save(45, a[1].charAt(1) - 48) : a[1]; App app = new App(d); app.created(gl); app.resized(w, h);
        Peek.open(app, a[2]); float t = 0; int n = 0; for (int i = 3; i < a.length; i++) { float to = Float.parseFloat(a[i]); if (to < 0) { double now = System.nanoTime() / 1e9; app.touch(App.DOWN, 0, w * .92f, h * .955f, now); app.frame(1 / 30f, t); app.touch(App.UP, 0, w * .92f, h * .955f, now + .05); to = t - to; } while (t < to) { app.frame(1 / 30f, t); t += 1 / 30f; } javax.imageio.ImageIO.write(gl.image(), "png", new File(a[0] + n++ + ".png")); }
    }
}
