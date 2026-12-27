package chalk.desktop;

import chalk.game.App;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.File;
import java.util.*;
import java.util.List;

/** Uses the whole game as a finger would: Pages out.jpg columns save-file|- "wait 1; tap 10 2.3; shot; ..." [width]. Places in page units, 0..20 across at 20:9 and 0..9 up. */
public final class Pages {
    public static void main(String[] a) throws Exception {
        int W = a.length > 4 ? Integer.parseInt(a[4]) : 1000, H = W * 9 / 20, cols = Integer.parseInt(a[1]); DesktopGl gl = new DesktopGl(W, H); Desk d = new Desk(); if (!a[2].equals("-")) d.saved = new String(java.nio.file.Files.readAllBytes(new File(a[2]).toPath()), "UTF-8");
        App app = new App(d); app.created(gl); app.resized(W, H); List<BufferedImage> pics = new ArrayList<BufferedImage>(); for (String c : System.getProperty("book", "").split(",")) if (!c.isEmpty()) app.tell(Integer.parseInt(c)); float dt = 1 / 60f; double now = 0;
        for (String c : a[3].split(";")) { String[] w = c.trim().split("\\s+"); if (w[0].isEmpty()) continue;
            if (w[0].equals("wait")) { int n = Math.round(Float.parseFloat(w[1]) * 20); for (int i = 0; i < n; i++) { now += .05f; app.clock(now); app.frame(.05f, now); } }
            else if (w[0].equals("tap")) { float x = Float.parseFloat(w[1]) / 20 * W, y = (1 - Float.parseFloat(w[2]) / 9) * H; app.touch(App.DOWN, 1, x, y, now); app.frame(dt, now); app.touch(App.UP, 1, x, y, now); app.frame(dt, now); }
            else if (w[0].equals("drag")) { float[] p = new float[w.length - 1]; for (int i = 0; i < p.length; i++) p[i] = Float.parseFloat(w[i + 1]); for (int i = 0; i + 3 < p.length; i += 2) for (int k = 0; k <= 15; k++) { float u = k / 15f, x = (p[i] + (p[i + 2] - p[i]) * u) / 20 * W, y = (1 - (p[i + 1] + (p[i + 3] - p[i + 1]) * u) / 9) * H; app.touch(i == 0 && k == 0 ? App.DOWN : App.MOVE, 1, x, y, now); now += dt; app.frame(dt, now); } app.touch(App.UP, 1, p[p.length - 2] / 20 * W, (1 - p[p.length - 1] / 9) * H, now); }
            else if (w[0].equals("back")) app.back(); else if (w[0].equals("save")) System.out.println(d.saved); else if (w[0].equals("shot")) { app.frame(dt, now); pics.add(gl.image()); } else throw new IllegalArgumentException(c); }
        BufferedImage out = new BufferedImage(W * cols, H * ((pics.size() + cols - 1) / cols), BufferedImage.TYPE_INT_RGB); Graphics2D g = out.createGraphics(); for (int i = 0; i < pics.size(); i++) g.drawImage(pics.get(i), i % cols * W, i / cols * H, null);
        javax.imageio.ImageIO.write(out, "jpg", new File(a[0]));
    }
}
