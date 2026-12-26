package wort.desktop;

import java.io.File;
import java.io.IOException;
import javax.imageio.ImageIO;
import wort.game.App;
import wort.game.Platform;

/** Drives the real game without a window: a script of touches, waits and pictures. */
public final class Tour implements Platform {
    public String kept;
    public final DesktopGl gl;
    public final App app;
    public final int w, h;
    private double clock;

    public Tour(int w, int h, String save) {
        this.w = w;
        this.h = h;
        kept = save;
        gl = new DesktopGl(w, h);
        app = new App(this, new FileAssets("assets"));
        app.resized(w, h);
        app.created(gl);
        app.insets(60 * w / 1080f, 30 * w / 1080f);
    }

    public String load() { return kept; }
    public void save(String text) { kept = text; }
    public void tick(float strength) { }
    public void exit() { }

    /** Lets time pass without drawing. */
    public void pass(double seconds) {
        gl.skip = true;
        for (int i = 0; i < Math.max(1, Math.round(seconds * 60)); i++) app.frame(1 / 60f);
        gl.skip = false;
    }

    public void run(double seconds) {
        gl.skip = true;
        for (int i = 0; i < Math.round(seconds * 60) - 1; i++) app.frame(1 / 60f);
        gl.skip = false;
        app.frame(1 / 60f);
        clock += seconds;
    }

    public void touch(int kind, float x, float y) {
        // The same fitting of the page into the screen as in Painter.
        float k = Math.min(w / 1080f, h / 1800f);
        app.touch(kind, 0, x * k + (w - 1080 * k) / 2, y * k);
    }

    public void tap(float x, float y) {
        touch(App.DOWN, x, y);
        run(.08);
        touch(App.UP, x, y);
        run(.05);
    }

    public void picture(String name) throws IOException {
        ImageIO.write(gl.image(), "png", new File(name));
    }

    /** Steps, one for each argument: t x y tap, d/m/u x y down, move, up; w seconds; b back; p file picture. */
    public static void main(String[] a) throws IOException {
        String save = a[0].equals("-") ? null : a[0].replace(';', '\n');
        Tour t = new Tour(Integer.parseInt(a[1]), Integer.parseInt(a[2]), save);
        for (int i = 3; i < a.length; i++) {
            String[] f = a[i].split(" ");
            char c = f[0].charAt(0);
            if (c == 't') t.tap(Float.parseFloat(f[1]), Float.parseFloat(f[2]));
            if (c == 'd') t.touch(App.DOWN, Float.parseFloat(f[1]), Float.parseFloat(f[2]));
            if (c == 'm') t.touch(App.MOVE, Float.parseFloat(f[1]), Float.parseFloat(f[2]));
            if (c == 'u') t.touch(App.UP, Float.parseFloat(f[1]), Float.parseFloat(f[2]));
            if (c == 'w') t.run(Double.parseDouble(f[1]));
            if (c == 'b') t.app.back();
            if (c == 'p') t.picture(f[1]);
        }
    }
}
