package qc.desktop;

import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.File;
import java.nio.file.*;
import java.util.*;
import javax.imageio.ImageIO;
import qc.game.*;
import qc.sim.*;

/** Runs the real app off screen and saves pictures of it. Usage: Tour out.png W H screen[:a[:b[:seconds[:scroll]]]]... */
public final class Tour {
    static String saved;

    public static void main(String[] a) throws Exception {
        int w = Integer.parseInt(a[1]), h = Integer.parseInt(a[2]);
        DesktopGl gl = new DesktopGl(w, h);
        saved = System.getProperty("qc.save", "steps=1\npoints=7\nmatches=12\nwon=8\nbeat0=1\nbeat1=1\nbeat2=1\nbeat3=1\nbeat5=1\nbeat6=1\nbeat7=1\nlv0=3\nlv3=5\nlv5=1\nlongest=31\nlongestFree=64\nstruck=2210\ncup0=1\ndrill0=8\n").replace(";", "\n");
        App app = new App(new Platform() {
            public String load() { return saved; }
            public void save(String s) { saved = s; }
            public void tick(float s) {}
            public void exit() {}
        }, Files.readAllBytes(Paths.get("assets/font.bin")));
        app.unit = w / 400f;
        app.created(gl);
        app.resized(w, h);
        app.insets(w * 0.07f, w * 0.05f);
        List<BufferedImage> shots = new ArrayList<>();
        double now = 100;
        for (int i = 3; i < a.length; i++) {
            String[] q = a[i].split(":");
            boolean pause = q[0].endsWith("!"); // with the pause screen open
            if (pause) q[0] = q[0].substring(0, q[0].length() - 1);
            boolean idle = q[0].startsWith("~"); // nobody touches the screen
            app.show(idle ? q[0].substring(1) : q[0], q.length > 1 ? Integer.parseInt(q[1]) : 0, q.length > 2 ? Integer.parseInt(q[2]) : 0);
            float secs = q.length > 3 ? Float.parseFloat(q[3]) : 0.6f;
            Bot bot = new Bot(app, w, h, 0.4f, 5 + i);
            for (double t = 0; t < secs; t += 1 / 60.0) {
                now += 1 / 60.0;
                if (!idle) bot.step(now);
                gl.skip = t > 0.15 && t + 9.5 / 60 < secs;
                app.frame(1 / 60f, now);
            }
            if (pause) {
                app.back();
                app.frame(1 / 60f, now);
            }
            if (q.length > 4) {
                float dy = Float.parseFloat(q[4]) * w / 400f;
                app.touch(App.DOWN, 0, w / 2f, h * 0.8f, now);
                app.touch(App.MOVE, 0, w / 2f, h * 0.8f - 12 * w / 400f, now);
                app.touch(App.MOVE, 0, w / 2f, h * 0.8f - dy, now);
                app.touch(App.CANCEL, 0, 0, 0, now);
                app.frame(0.001f, now);
            }
            shots.add(gl.image());
        }
        int cols = Math.min(5, shots.size()), rows = (shots.size() + cols - 1) / cols;
        BufferedImage out = new BufferedImage(w * cols, h * rows, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = out.createGraphics();
        for (int i = 0; i < shots.size(); i++) g.drawImage(shots.get(i), i % cols * w, i / cols * h, null);
        ImageIO.write(out, "png", new File(a[0]));
    }
}
