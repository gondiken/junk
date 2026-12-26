package cut.desktop;

import cut.audio.Sound;
import cut.game.*;

/** Random fingers everywhere, for crashes and dead ends: Monkey width height seed seconds [done] */
public final class Monkey {
    public static void main(String[] v) {
        int w = Integer.parseInt(v[0]), h = Integer.parseInt(v[1]), odd = Integer.parseInt(v[2]); float secs = Float.parseFloat(v[3]);
        java.util.Random r = new java.util.Random(odd);
        DesktopGl gl = new DesktopGl(w, h); Box box = new Box(v.length > 4 ? "done " + v[4] + "\nset 1,1,1,1\n" : null);
        Sound s = new Sound(); s.load(box.asset("sounds.bin")); short[] b = new short[384];
        App app = new App(box, s); app.patient = true; app.resized(w, h); app.created(gl);
        boolean[] down = new boolean[3]; int[] seen = new int[7]; long worst = 0, sum = 0; int n = 0;
        for (float t = 0; t < secs; t += 1 / 60f, n++) {
            for (int f = 0; f < 3; f++) if (r.nextFloat() < 0.12f) { int what = !down[f] ? 0 : r.nextInt(6) == 0 ? 3 : r.nextInt(3) == 0 ? 2 : 1; down[f] = what < 2; app.touch(what, f, r.nextFloat() * w, r.nextFloat() * h); }
            if (r.nextInt(900) == 0) app.back();
            if (r.nextInt(4000) == 0) { app = new App(box, s); app.patient = true; app.resized(w, h); app.created(gl); down = new boolean[3]; }
            // Now and then straight to the coach, a lesson, the shed or the end of a match, which random fingers seldom reach.
            if (r.nextInt(500) == 0) { int q = r.nextInt(13); if (q < 5) app.lesson(q); else if (q == 5) app.go(5, 0, 0); else if (q == 6) app.go(4, 0, 0); else if (app.state() == 1 && !Peek.lesson(app) && Peek.state(app) == 1) Peek.win(app, q % 2, 1 + r.nextInt(6)); }
            gl.skip = n % 30 != 0; app.blind = false;
            long a = System.nanoTime(); app.frame(r.nextInt(50) == 0 ? 0.1f : 1 / 60f); a = System.nanoTime() - a;
            if (gl.skip) { worst = Math.max(worst, n > 300 ? a : 0); sum += a; }
            for (int k = 0; k < 4; k++) s.render(b, 192);
            seen[app.state()]++;
        }
        System.out.printf("%dx%d frames %d page %d fly %d award %d lost %d shed %d coach %d lesson ends %d, rivals beaten %d, game's own work %.2f ms a frame%n", w, h, n, seen[0], seen[1], seen[2], seen[3], seen[4], seen[5], seen[6], app.done(), sum / 1e6 / n);
    }
}
