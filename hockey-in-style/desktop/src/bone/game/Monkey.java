package bone.game;

import bone.desktop.*;
import java.util.Random;

/** Presses anywhere with several fingers, turns back, resizes, leaves and returns: Monkey [seed] [minutes]. */
public final class Monkey {
    public static void main(String[] a) {
        int seed = a.length > 0 ? Integer.parseInt(a[0]) : 1, most = a.length > 1 ? Integer.parseInt(a[1]) : 20;
        Desk.assets();
        int[][] sizes = {{540, 1200}, {800, 1280}, {720, 1280}, {540, 1260}, {1000, 1000}};
        DesktopGl gl = new DesktopGl(540, 1200);
        gl.skip = true;
        Pupils.Quiet box = new Pupils.Quiet();
        App app = new App(box);
        app.created(gl);
        app.resized(540, 1200);
        // The team page opens on its first shelf, wherever it was left.
        for (int i = 0; i < 5; i++) {
            app.openShelf(i);
            app.open(App.TEAM, 0);
            if (app.shelf != 0) throw new AssertionError("the team page opens on shelf " + app.shelf);
        }
        app.open(App.HOME, 0);
        Random r = new Random(seed);
        int w = 540, h = 1200;
        float t = 0;
        int[] seen = new int[12];
        boolean[] down = new boolean[4];
        float[] x = new float[4], y = new float[4];
        String last = "";
        try {
            for (int f = 0; f < most * 3600; f++) {
                app.robotTime = t += 1 / 60f;
                for (int k = 0; k < 4; k++) {
                    if (!down[k] && r.nextInt(40 * (k + 1)) == 0) {
                        down[k] = true;
                        x[k] = r.nextFloat() * w;
                        y[k] = r.nextFloat() * h;
                        String[] b = app.buttons();
                        if (b.length > 0 && r.nextInt(3) > 0) {
                            float[] p = app.middle(b[r.nextInt(b.length)]);
                            if (p != null) { x[k] = p[0]; y[k] = p[1]; }
                        }
                        app.touch(App.DOWN, k, x[k], y[k]);
                        last = app.screen + " " + x[k] + " " + y[k];
                    } else if (down[k]) {
                        if (r.nextInt(3) == 0) { x[k] += r.nextGaussian() * 40; y[k] += r.nextGaussian() * 40; app.touch(App.MOVE, k, x[k], y[k]); }
                        if (r.nextInt(12) == 0) { down[k] = false; app.touch(r.nextInt(12) == 0 ? App.CANCEL : App.UP, k, x[k], y[k]); }
                    }
                }
                if (r.nextInt(4000) == 0) app.back();
                if (r.nextInt(6000) == 0) { int[] s = sizes[r.nextInt(sizes.length)]; app.resized(w = s[0], h = s[1]); }
                if (r.nextInt(9000) == 0) { app = new App(box); app.created(gl); app.resized(w, h); app.robotTime = t; java.util.Arrays.fill(down, false); }
                gl.skip = true;
                app.frame(r.nextInt(300) == 0 ? 0.4f : 1 / 60f);
                seen[app.screen]++;
                if (app.play != null && (Float.isNaN(app.play.m.px) || Float.isNaN(app.play.w.camX))) throw new RuntimeException("Lost the puck");
            }
        } catch (RuntimeException e) {
            System.out.println("seed " + seed + " after " + t + " s, last press " + last);
            throw e;
        }
        int c = 0;
        for (boolean q : app.save.won) if (q) c++;
        System.out.println("seed " + seed + " fine; seconds on each page " + java.util.Arrays.toString(java.util.Arrays.stream(seen).map(v -> v / 60).toArray()) + ", won " + c);
    }
}
