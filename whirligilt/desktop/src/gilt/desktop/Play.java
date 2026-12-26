package gilt.desktop;

import gilt.game.App;
import gilt.sim.*;
import java.util.Random;

/**
 * Plays the whole game through the touch screen, without pictures.
 * Play through seed [won]: a steady finger plays from the first bowl to the last. Play monkey seed minutes: fingers all over the place; nothing may break, and what was won must be there after a restart.
 */
public final class Play {
    public static void main(String[] a) throws Exception {
        long seed = Long.parseLong(a[1]); boolean monkey = a[0].equals("monkey"); Random r = new Random(seed); int[][] size = {{540, 1170}, {720, 1280}, {600, 960}, {540, 1290}};
        int[] wh = size[(int) (seed % size.length)]; Desk d = new Desk(); Tour.s = wh[0] / 400f; Tour.gl = new DesktopGl(wh[0], wh[1]); Tour.gl.skip = true; Tour.rnd.setSeed(seed);
        if (a.length > 2 && a[0].equals("through")) d.saved = "won=" + a[2] + "\ntop=" + a[2] + "\nthrown=1"; if (monkey) d.saved = "won=" + r.nextInt(31) + "\nthrown=1\nbest=" + r.nextInt(14);
        App app = start(d, wh); double t0 = Tour.clock; int won = won(d), losses = 0; double at = Tour.clock; boolean lost = false;
        if (monkey) {
            double end = t0 + 60 * Double.parseDouble(a[2]); boolean[] down = new boolean[3]; float[] x = new float[3], y = new float[3]; int frames = 0; String seen = "";
            while (Tour.clock < end) {
                int i = r.nextInt(3); if (r.nextInt(4) == 0) { x[i] = r.nextFloat() * wh[0]; y[i] = r.nextFloat() * wh[1]; } else { x[i] += (r.nextFloat() - .5f) * wh[0] * .5f; y[i] += (r.nextFloat() - .5f) * wh[0] * .5f; }
                int k = r.nextInt(60) == 0 ? App.CANCEL : down[i] ? r.nextInt(3) == 0 ? App.UP : App.MOVE : App.DOWN; if (k == App.CANCEL) down = new boolean[3]; else down[i] = k != App.UP;
                app.touch(k, i, x[i], y[i], Tour.clock); int n = r.nextInt(8); for (int q = 0; q < n; q++) { Tour.step(); frames++; check(app); }
                if (r.nextInt(900) == 0) app.back(); if (r.nextInt(1500) == 0) { app.background(); app.foreground(); app.created(Tour.gl); }
                if (r.nextInt(4000) == 0) { int w = won(d); app = start(d, wh); down = new boolean[3]; if (won(d) != w) throw new Error("lost what was won"); }
                String s = app.where().split(" ")[0]; if (!seen.contains(s)) seen += s + " ";
            }
            System.out.printf("monkey %d: %d frames at %dx%d, seen %s, won %d, fine%n", seed, frames, wh[0], wh[1], seen, won(d)); return;
        }
        if (a[0].equals("each")) {
            // Play each seed first last matches: how often the finger wins each bowl.
            for (int m = Integer.parseInt(a[2]); m <= Integer.parseInt(a[3]); m++) {
                d.saved = "won=" + m + "\ntop=" + m + "\nthrown=1"; int n = Integer.parseInt(a[4]), wins = 0, rim = 0, fell = 0; double s0 = Tour.clock;
                app = start(d, wh);
                for (int g = 0; g < n; g++) {
                    app.go(m); Tour.run(1); int was = Bout.READY;
                    while (!app.fight().finished()) { Tour.finger(1); Tour.step(); Bout b = app.fight(); if (b.state == Bout.OVER && was == Bout.RUN && !b.lastWon) { if (b.world.tops[0].out) rim++; else fell++; } was = b.state; }
                    if (app.fight().lastWon) wins++;
                }
                System.out.printf("bowl %d: wins %d of %d, %.1f min a match, falls lost by the rim %d, by spin %d%n", m + 1, wins, n, (Tour.clock - s0) / 60 / n, rim, fell);
            }
            return;
        }
        while (won < 30 && Tour.clock - t0 < 3600 * 4) {
            Bout b = app.fight(); String w = app.where(); if (w.startsWith("table")) { Tour.run(1.2f); app.go(won); Tour.run(1); }
            Tour.finger(1); Tour.step(); check(app); if (b != null && b.finished() && !b.lastWon) { if (!lost) losses++; lost = true; } else lost = false;
            int n = won(d); if (n != won) { System.out.printf("bowl %d: %.1f min, lost %d%n", won + 1, (Tour.clock - at) / 60, losses); won = n; losses = 0; at = Tour.clock; }
        }
        System.out.printf("through %d: %d bowls in %.0f minutes%n", seed, won, (Tour.clock - t0) / 60);
    }
    static App start(Desk d, int[] wh) { App a = new App(d); Tour.app = a; a.created(Tour.gl); a.resized(wh[0], wh[1]); a.insets(30, 12); Tour.held = false; return a; }
    static int won(Desk d) { if (d.saved == null) return 0; int i = d.saved.indexOf("won="); return Integer.parseInt(d.saved.substring(i + 4).split("\n")[0].trim()); }
    static void check(App a) { Bout b = a.fight(); if (b == null) return; for (Top t : b.world.tops) for (int i = 0; i < 3; i++) if (!(Math.abs(t.p[i]) < 3) || !(Math.abs(t.v[i]) < 9)) throw new Error("a top flew off: " + a.where() + " " + t.p[i] + " " + t.v[i]); }
}
