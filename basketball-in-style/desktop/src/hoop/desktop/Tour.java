package hoop.desktop;

import hoop.M;
import hoop.game.*;
import hoop.gfx.*;

/** Pictures of the pages: Tour dir [save text file or -] then steps: "wait s", "tap x y" (in hundredths of the height), "shot name", "down id x y", "move id x y", "up id". */
public final class Tour {
    static String text;

    static App app(DesktopGl gl, int w, int h) {
        Desk.files();
        App a = new App(new Platform() {
            public String load() { return text; }
            public void save(String t) { text = t; }
            public void tick(float s) {}
            public void exit() {}
        });
        a.created(gl);
        a.insets(h / 12f, 0);
        a.resized(w, h);
        return a;
    }

    public static void main(String[] a) throws Exception {
        int W = Integer.getInteger("w", 1600), H = Integer.getInteger("h", 720);
        if (!a[1].equals("-")) text = new String(java.nio.file.Files.readAllBytes(java.nio.file.Paths.get(a[1])), "UTF-8");
        DesktopGl gl = new DesktopGl(W, H);
        App app = app(gl, W, H);
        float u = H / 100f;
        for (int i = 2; i < a.length; i++) {
            String[] q = a[i].split(" ");
            if (q[0].equals("wait")) { gl.skip = true; for (float t = 0; t < Float.parseFloat(q[1]); t += 1 / 60f) app.frame(1 / 60f); gl.skip = false; }
            if (q[0].equals("tap")) { float x = Float.parseFloat(q[1]) * u, y = Float.parseFloat(q[2]) * u; app.touch(App.DOWN, 0, x, y); app.frame(1 / 60f); app.touch(App.UP, 0, x, y); app.frame(1 / 60f); }
            if (q[0].equals("down")) app.touch(App.DOWN, Integer.parseInt(q[1]), Float.parseFloat(q[2]) * u, Float.parseFloat(q[3]) * u);
            if (q[0].equals("move")) app.touch(App.MOVE, Integer.parseInt(q[1]), Float.parseFloat(q[2]) * u, Float.parseFloat(q[3]) * u);
            if (q[0].equals("up")) app.touch(App.UP, Integer.parseInt(q[1]), 0, 0);
            if (q[0].equals("shot")) { app.frame(1 / 60f); Desk.save(gl.image(), a[0] + "/" + q[1] + ".jpg"); }
        }
    }
}
