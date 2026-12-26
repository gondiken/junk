package knot.desktop;

import java.awt.image.BufferedImage;
import java.io.File;
import java.nio.file.*;
import java.util.ArrayList;
import javax.imageio.ImageIO;
import knot.audio.Sound;
import knot.game.App;

/**
 * Plays through a script with real touches and draws what a phone would show: Tour out.jpg w h "commands" [save].
 * Commands: wait S, tap X Y, drag X Y X2 Y2, hold X Y X2 Y2 (stays down), release X Y, back, shot, film N S (N shots, S seconds
 * apart), save file, play N E (N shots by the robot whose finger errs
 * by E units; a third number also takes pictures). Points are 400 wide; a negative y counts from the bottom.
 */
public final class Tour {
    public static void main(String[] a) throws Exception {
        int w = Integer.parseInt(a[1]), h = Integer.parseInt(a[2]);
        Desk desk = new Desk();
        if (a.length > 4) desk.saved = new String(Files.readAllBytes(Paths.get(a[4])), "UTF-8");
        DesktopGl gl = new DesktopGl(w, h);
        App app = new App(desk, new Sound(desk.asset("sounds.bin")));
        app.created(gl);
        app.resized(w, h);
        app.insets(26, 14);
        float hh = h * 400f / w, k = w / 400f;
        Robot robot = new Robot(3);
        ArrayList<BufferedImage> shots = new ArrayList<BufferedImage>();
        for (String c : a[3].split(";")) {
            String[] p = c.trim().split(" +");
            float[] v = new float[p.length];
            if (!p[0].equals("save")) for (int i = 1; i < p.length; i++) { v[i] = Float.parseFloat(p[i]); if (i % 2 == 0 && v[i] < 0) v[i] += hh; }
            if (p[0].equals("wait")) run(app, gl, v[1]);
            else if (p[0].equals("tap")) {
                app.touch(App.DOWN, 0, v[1] * k, v[2] * k);
                run(app, gl, 0.05f);
                app.touch(App.UP, 0, v[1] * k, v[2] * k);
                run(app, gl, 0.05f);
            } else if (p[0].equals("drag") || p[0].equals("hold")) {
                app.touch(App.DOWN, 0, v[1] * k, v[2] * k);
                for (int i = 1; i <= 12; i++) { app.touch(App.MOVE, 0, (v[1] + (v[3] - v[1]) * i / 12) * k, (v[2] + (v[4] - v[2]) * i / 12) * k); run(app, gl, 0.017f); }
                if (p[0].equals("drag")) app.touch(App.UP, 0, v[3] * k, v[4] * k);
            } else if (p[0].equals("release")) app.touch(App.UP, 0, v[1] * k, v[2] * k);
            else if (p[0].equals("back")) { app.back(); run(app, gl, 0.3f); }
            else if (p[0].equals("save")) Files.write(Paths.get(p[1]), desk.saved.getBytes("UTF-8"));
            else if (p[0].equals("shot")) shots.add(shot(app, gl));
            else if (p[0].equals("film")) for (int i = 0; i < v[1]; i++) { shots.add(shot(app, gl)); run(app, gl, v[2]); }
            else if (p[0].equals("play")) robot.shots(app, gl, k, (int) v[1], v[2], p.length > 3 ? shots : null);
            else throw new RuntimeException(c);
        }
        int cols = Math.min(shots.size(), 6), rows = (shots.size() + cols - 1) / cols;
        BufferedImage o = new BufferedImage(w * cols, h * rows, BufferedImage.TYPE_INT_RGB);
        for (int i = 0; i < shots.size(); i++) o.createGraphics().drawImage(shots.get(i), i % cols * w, i / cols * h, null);
        ImageIO.write(o, a[0].substring(a[0].length() - 3), new File(a[0]));
    }

    static BufferedImage shot(App app, DesktopGl gl) { gl.skip = false; app.frame(0.0001f); return gl.image(); }

    static void run(App app, DesktopGl gl, float s) throws InterruptedException {
        gl.skip = true;
        int n = Math.max(1, Math.round(s * 60));
        for (int i = 0; i < n; i++) {
            app.frame(1 / 60f);
            // Holes are shaped on another thread in real time.
            if (app.shut() >= 1) Thread.sleep(12);
        }
    }
}
