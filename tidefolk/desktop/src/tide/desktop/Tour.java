package tide.desktop;

import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.*;
import java.nio.file.*;
import javax.imageio.ImageIO;
import tide.game.App;
import tide.game.Platform;

/**
 * Plays through a script with real touches and draws what a phone would show. Commands: wait S, tap X Y, drag X Y X2 Y2,
 * hold X Y X2 Y2 (stays down), release, back, shot. Points are 400 wide; a negative y counts from the bottom.
 */
public final class Tour {
    static String saved;

    public static void main(String[] a) throws Exception {
        int w = Integer.parseInt(a[1]), h = Integer.parseInt(a[2]);
        if (a.length > 4) saved = new String(Files.readAllBytes(Paths.get(a[4])), "UTF-8");
        java.lang.reflect.Field f = Class.forName("tide.game.Play").getDeclaredField("inline");
        f.setAccessible(true);
        f.setBoolean(null, true);
        DesktopGl gl = new DesktopGl(w, h);
        App app = new App(new Platform() {
            public String load() { return saved; }
            public void save(String t) { saved = t; }
            public void tick(float s) { }
            public void exit() { System.out.println("exit"); }
        }, Files.readAllBytes(Paths.get("assets/font.bin")), Files.readAllBytes(Paths.get("assets/paper.bin")));
        app.created(gl);
        app.resized(w, h);
        app.insets(24 * w / 400f, 12 * w / 400f);
        float hh = h * 400f / w, k = w / 400f;
        java.util.ArrayList<BufferedImage> shots = new java.util.ArrayList<BufferedImage>();
        for (String c : a[3].split(";")) {
            String[] p = c.trim().split(" +");
            float[] v = new float[p.length];
            for (int i = 1; i < p.length; i++) { v[i] = Float.parseFloat(p[i]); if (i % 2 == 0 && v[i] < 0) v[i] += hh; }
            if (p[0].equals("wait")) run(app, gl, v[1]);
            else if (p[0].equals("tap")) {
                app.touch(App.DOWN, 0, v[1] * k, v[2] * k, 0);
                run(app, gl, 0.05f);
                app.touch(App.UP, 0, v[1] * k, v[2] * k, 0);
                run(app, gl, 0.05f);
            } else if (p[0].equals("drag") || p[0].equals("hold")) {
                app.touch(App.DOWN, 0, v[1] * k, v[2] * k, 0);
                for (int i = 1; i <= 10; i++) { app.touch(App.MOVE, 0, (v[1] + (v[3] - v[1]) * i / 10) * k, (v[2] + (v[4] - v[2]) * i / 10) * k, 0); run(app, gl, 0.017f); }
                if (p[0].equals("drag")) { app.touch(App.UP, 0, v[3] * k, v[4] * k, 0); run(app, gl, 0.05f); }
            } else if (p[0].equals("release")) { app.touch(App.UP, 0, 0, 0, 0); run(app, gl, 0.05f); }
            else if (p[0].equals("back")) { app.back(); run(app, gl, 0.3f); }
            else if (p[0].equals("save")) Files.write(Paths.get("/tmp/pic/save.txt"), saved.getBytes("UTF-8"));
            else if (p[0].equals("shot")) { gl.skip = false; app.frame(0.001f, 0); shots.add(gl.image()); }
            else throw new RuntimeException(c);
        }
        BufferedImage o = new BufferedImage(w * shots.size(), h, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = o.createGraphics();
        for (int i = 0; i < shots.size(); i++) g.drawImage(shots.get(i), i * w, 0, null);
        ImageIO.write(o, "png", new File(a[0]));
    }

    static void run(App app, DesktopGl gl, float s) {
        gl.skip = true;
        int n = Math.max(1, Math.round(s * 60));
        for (int i = 0; i < n; i++) app.frame(1 / 60f, 0);
    }
}
