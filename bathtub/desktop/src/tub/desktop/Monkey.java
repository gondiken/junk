package tub.desktop;

import tub.audio.Sound;
import tub.game.App;
import tub.sim.Night;
import java.util.Random;

/** Random fingers everywhere, for crashes and dead ends: Monkey width height seed seconds [nights already solved] */
public final class Monkey {
    public static void main(String[] v) {
        int w = Integer.parseInt(v[0]), h = Integer.parseInt(v[1]);
        Random r = new Random(Integer.parseInt(v[2]));
        DesktopGl gl = new DesktopGl(w, h);
        Box box = new Box(v.length > 4 ? Tour.done(Integer.parseInt(v[4])) : null);
        Sound s = new Sound();
        s.load(box.asset("sounds.bin"));
        short[] b = new short[384];
        App app = make(box, s, w, h, gl);
        boolean[] down = new boolean[3];
        float[] x = new float[3], y = new float[3];
        int[] seen = new int[8];
        long worst = 0, sum = 0;
        int n = 0, frames = (int) (Float.parseFloat(v[3]) * 60);
        for (; n < frames; n++) {
            for (int f = 0; f < 3; f++) if (r.nextFloat() < 0.25f) {
                if (!down[f]) { x[f] = r.nextFloat() * w; y[f] = r.nextFloat() * h; app.touch(App.DOWN, f, x[f], y[f]); down[f] = true; }
                else if (r.nextInt(5) == 0) { app.touch(r.nextInt(8) == 0 ? App.CANCEL : App.UP, f, x[f], y[f]); down[f] = false; }
                else { x[f] += (r.nextFloat() - 0.5f) * w * 0.3f; y[f] += (r.nextFloat() - 0.5f) * w * 0.3f; app.touch(App.MOVE, f, x[f], y[f]); }
            }
            if (r.nextInt(1500) == 0) app.back();
            if (r.nextInt(200) == 0) solve(app);
            if (r.nextInt(120) == 0) for (String name : new String[]{"moon", "on", "play"}) press(app, app.button(name));
            if (r.nextInt(500) == 0) { int k = r.nextInt(8); if (k < 5) app.night(r.nextInt(44)); else app.show(k == 5 ? App.NIGHTS : k == 6 ? App.BOOK : App.NOTES); }
            if (r.nextInt(3000) == 0) { app.away(); app = make(box, s, w, h, gl); down = new boolean[3]; }
            gl.skip = n % 30 != 0;
            long a = System.nanoTime();
            Box.drawing = true;
            app.frame(r.nextInt(50) == 0 ? 0.1f : 1 / 60f);
            Box.drawing = false;
            a = System.nanoTime() - a;
            if (gl.skip) { sum += a; if (n > 600) worst = Math.max(worst, a); }
            for (int k = 0; k < 4; k++) s.render(b, 192);
            seen[app.screen()]++;
        }
        System.out.printf("%dx%d seed %s frames %d screens %s, solved %d, extra %d, own work %.2f ms a frame, worst %.0f%n", w, h, v[2], n, java.util.Arrays.toString(seen), app.saved().next(43), app.saved().extra, sum / 1e6 / n, worst / 1e6);
    }
    private static App make(Box box, Sound s, int w, int h, DesktopGl gl) {
        Box.drawing = true;
        App a = new App(box, s);
        a.insets(20, 10);
        a.resized(w, h);
        a.created(gl);
        Box.drawing = false;
        return a;
    }
    /** Draws the true answer of the night on the screen, so that the robot also gets to the pages behind it. */
    private static void solve(App app) {
        if (app.screen() != App.PLAY || app.play() == null || app.play().phase() != 0) return;
        for (Night.Walk q : app.play().night().truth) {
            float[] at = app.play().bedAt(q.who);
            app.touch(App.DOWN, 7, at[0], at[1]);
            for (int i : q.path) {
                at = app.play().roomAt(i);
                app.touch(App.MOVE, 7, at[0], at[1]);
            }
            app.touch(App.UP, 7, at[0], at[1]);
        }
        press(app, app.button("moon"));
    }
    private static void press(App app, float[] at) {
        if (at == null) return;
        app.touch(App.DOWN, 8, at[0], at[1]);
        app.touch(App.UP, 8, at[0], at[1]);
    }
}
