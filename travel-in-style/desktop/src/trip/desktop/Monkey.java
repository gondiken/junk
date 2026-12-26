package trip.desktop;

import java.util.Random;
import trip.audio.Sound;
import trip.game.App;
import trip.game.Auto;

/** Random fingers everywhere, for crashes and dead ends; the app is also left and opened again in the middle of things: Monkey WIDTH HEIGHT SEED SECONDS [part] */
public final class Monkey {
    static DesktopGl gl; static Box box; static Sound s; static int w, h, opened; static App app;
    static void make() { gl.open = true; app = new App(box, s); app.insets(20, 10); app.resized(w, h); app.created(gl); gl.open = false; opened++; }
    public static void main(String[] v) throws Exception {
        w = Integer.parseInt(v[0]); h = Integer.parseInt(v[1]);
        Random r = new Random(Integer.parseInt(v[2]));
        gl = new DesktopGl(w, h); box = new Box(null); s = new Sound();
        s.load(box.asset("sounds.bin"));
        short[] b = new short[384];
        make();
        final int[] n = new int[4];
        Runnable one = new Runnable() { public void run() { gl.skip = n[0]++ % 30 != 0; gl.open = true; app.frame(1 / 60f); gl.open = false; } };
        Auto auto = new Auto(app, one); auto.hurry = true;
        if (v.length > 4) auto.start(Integer.parseInt(v[4]));
        boolean[] down = new boolean[3];
        float[] x = new float[3], y = new float[3];
        int frames = (int) (Float.parseFloat(v[3]) * 60);
        while (n[0] < frames) {
            // A stretch of sensible play, then a stretch of madness.
            int good = r.nextInt(40);
            for (int i = 0; i < good; i++) { if (app.page != null) { app.back(); one.run(); } if (auto.trip() == null) { auto.start(r.nextInt(2)); n[1]++; } auto.act(); }
            for (int i = 0; i < 200; i++) {
                for (int f = 0; f < 3; f++) if (r.nextFloat() < 0.25f) {
                    if (!down[f]) { x[f] = r.nextFloat() * w; y[f] = r.nextFloat() * h; app.touch(App.DOWN, f, x[f], y[f]); down[f] = true; }
                    else if (r.nextInt(5) == 0) { app.touch(r.nextInt(8) == 0 ? App.CANCEL : App.UP, f, x[f], y[f]); down[f] = false; }
                    else { x[f] += (r.nextFloat() - 0.5f) * w * 0.3f; y[f] += (r.nextFloat() - 0.5f) * w * 0.3f; app.touch(App.MOVE, f, x[f], y[f]); }
                }
                if (r.nextInt(700) == 0) app.back();
                one.run();
                for (int k = 0; k < 4; k++) s.render(b, 192);
            }
            for (int f = 0; f < 3; f++) if (down[f]) { app.touch(App.UP, f, x[f], y[f]); down[f] = false; }
            if (r.nextInt(6) == 0) { app.away(); String was = box.saved; make(); auto = new Auto(app, one); auto.hurry = true; auto.ways = r.nextInt(16); for (int i = 0; i < 200 && app.covered(); i++) { Thread.sleep(5); one.run(); } if (!was.equals(box.saved)) System.out.println("the save changed by opening"); if (auto.canResume()) auto.press("go"); }
        }
        System.out.println(String.format("%dx%d seed %s: %d frames, %d new journeys, opened %d times, %d postcards", w, h, v[2], n[0], n[1], opened, auto.cards()));
    }
}
