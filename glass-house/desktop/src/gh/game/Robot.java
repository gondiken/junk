package gh.game;

import gh.desktop.Desk;
import gh.gfx.Gl;
import gh.sim.*;
import java.lang.reflect.*;
import java.util.Random;

/** Plays whole matches through the touch screen with an unsteady finger: Robot plan-skill finger-points tries [first last]. */
public final class Robot {
    static double clock = 100;
    static App app;
    static final float S = 2.7f;
    static long spent, frames;

    static void step() { clock += 1 / 60.0; long a = System.nanoTime(); app.frame(1 / 60f, clock); spent += System.nanoTime() - a; frames++; }
    static void run(float s) { for (float k = 0; k < s; k += 1 / 60f) step(); }
    static void touch(int kind, float x, float y) { app.touch(kind, 0, x * S, y * S, clock); }

    static void aim(Shot h, float jitter, Random r) {
        Play p = app.play;
        if (p.aim.curl != h.curl) { touch(App.DOWN, 210, 600); run(0.08f); touch(App.UP, 212, 603); run(0.2f); }
        float reach = h.reach;
        if (reach > 15.2f) reach = 15.2f + (float) (Math.pow((reach - 15.2f) * 0.42f * 2.05f + 1, 1 / 2.05) - 1) / 0.42f;
        float dx = (h.x - p.aim.x) / 0.0128f + jitter * (float) r.nextGaussian(), up = (reach - p.aim.reach) / 0.0345f + jitter * (float) r.nextGaussian();
        float x0 = 200, y0 = 740;
        touch(App.DOWN, x0, y0);
        int n = 14 + r.nextInt(20);
        for (int i = 1; i <= n; i++) { step(); float k = Play.smooth(i / (float) n); touch(App.MOVE, x0 + dx * k + (float) r.nextGaussian(), y0 - up * k + (float) r.nextGaussian()); }
        touch(App.MOVE, x0 + dx, y0 - up);
        run(0.1f);
        // The finger rolls off the glass.
        touch(App.MOVE, x0 + dx + 3, y0 - up - 5); step();
        touch(App.UP, x0 + dx + 3, y0 - up - 5);
        run(0.05f);
    }

    /** Plays one match; returns 1 won, 0 lost. */
    static int match(int which, float skill, float jitter, long seed) {
        Random r = new Random(seed);
        app.play(Play.MATCH, which);
        run(0.6f);
        Shot want = null;
        double from = clock, last = clock;
        while (true) {
            step();
            Play p = app.play;
            if (p == null) throw new RuntimeException("left the match " + which);
            String s = p.state();
            if (s.startsWith("over")) return p.won ? 1 : 0;
            if (clock - from > 1500 || clock - last > 60) throw new RuntimeException("stuck: " + which + " " + s);
            if (p.aiming()) {
                last = clock;
                run(0.4f);
                Sheet c = new Sheet(); c.copy(p.sheet);
                want = new Brain().plan(c, 0, p.left(), new Brain.Style(skill, 1, 1), p.grip[0]);
                aim(want, jitter, r);
            } else if (s.startsWith("run side 0") && want != null && want.reach < 15 && p.sheet.running != null && p.sheet.running.moving && p.sheet.knocks == 0) {
                float[] o = new float[2];
                p.sheet.rest(p.sheet.running, o);
                if (o[1] < want.reach - 0.15f && p.sheet.running.z > 1) {
                    touch(App.DOWN, 170, 600); step();
                    for (int i = 1; i < 12; i++) { touch(App.MOVE, 200 + 40 * (float) Math.sin(i), 600); step(); }
                    touch(App.UP, 200, 600);
                }
            }
        }
    }

    public static void main(String[] a) throws Exception {
        float skill = Float.parseFloat(a[0]), jitter = Float.parseFloat(a[1]);
        int tries = Integer.parseInt(a[2]), i0 = a.length > 3 ? Integer.parseInt(a[3]) : 0, i1 = a.length > 4 ? Integer.parseInt(a[4]) : 23;
        Gl none = (Gl) Proxy.newProxyInstance(Robot.class.getClassLoader(), new Class<?>[]{Gl.class}, new InvocationHandler() {
            public Object invoke(Object o, Method m, Object[] q) { Class<?> t = m.getReturnType(); return t == int.class ? (Object) 1 : t == boolean.class ? (Object) true : t == String.class ? "" : null; }
        });
        Desk d = new Desk();
        d.saved = "taught";
        app = new App(d);
        app.wait = true;
        app.created(none);
        app.resized((int) (400 * S), (int) (867 * S));
        app.insets(80, 30);
        for (int w = i0; w <= i1; w++) {
            int won = 0;
            double c = clock;
            for (int k = 0; k < tries; k++) {
                // Different finger, different match; the kit is what a player has by then.
                for (int i = 0; i < 24; i++) app.save.won[i] = i < w;
                won += match(w, skill, jitter, w * 100 + k);
            }
            System.out.println("rival " + w + " skill " + Data.RIVALS[w].style.skill + ": won " + won + "/" + tries + ", " + Math.round((clock - c) / tries) + " s a match");
        }
        System.out.println("frame without drawing: " + spent / Math.max(1, frames) / 1000 + " us");
    }
}
