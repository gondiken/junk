package slip.desktop;

import slip.game.App;
import slip.game.Platform;
import slip.sim.Course;
import slip.sim.Skier;

/** Touches the real game in the ways hands do, and checks what comes of it. */
public final class Fingers {
    static App app;
    static DesktopGl gl;
    static final float DT = 1 / 60f, W = 480, H = 1040;
    static int wrong;

    static void run(float secs) { for (int i = Math.round(secs / DT); i > 0; i--) app.frame(DT); }

    static void ok(String what, boolean good) {
        System.out.println((good ? "ok     " : "WRONG  ") + what);
        if (!good) wrong++;
    }

    static void touch(int kind, int id, float x, float y) { app.touch(kind, id, x * W, y * H); }

    static void idle() throws Exception { for (int i = 0; i < 600 && !app.idle(); i++) { Thread.sleep(10); app.frame(0.0001f); } }

    /** Begins the race once more, just after the start. */
    static Skier start(int knows, float secs) throws Exception {
        app.save.knows = knows;
        app.page = App.RIDE;
        java.lang.reflect.Method m = App.class.getDeclaredMethod("again");
        m.setAccessible(true);
        m.invoke(app);
        run(0.6f);
        touch(App.DOWN, 0, 0.5f, 0.8f);
        run(0.05f);
        touch(App.UP, 0, 0.5f, 0.8f);
        run(secs);
        return app.run.you();
    }

    static void frame(int kind, int id, float x, float y) { touch(kind, id, x, y); app.frame(DT); }

    public static void main(String[] a) throws Exception {
        Files.use();
        gl = new DesktopGl((int) W, (int) H);
        gl.skip = true;
        final String save = "slipstitch 1\nbest 1\nbegun 1\n";
        app = new App(new Platform() {
            public String load() { return save; }
            public void save(String t) { }
            public void tick(float s) { }
            public void exit() { }
        });
        app.created(gl);
        app.resized((int) W, (int) H);
        idle();
        Skier s = start(31, 1.5f);
        ok("racing", app.run.going && s.speed() > 5);
        frame(App.DOWN, 0, 0.5f, 0.8f); run(0.05f); frame(App.UP, 0, 0.5f, 0.8f);
        run(0.1f);
        ok("a tap jumps", s.air && s.vy > -4);
        s = start(31, 1.5f);
        frame(App.DOWN, 0, 0.5f, 0.85f); run(0.5f);
        for (int i = 1; i <= 11; i++) frame(App.MOVE, 0, 0.5f, 0.85f - i * 0.0138f);
        run(0.1f);
        ok("a brisk push up does not jump", !s.eJump && !s.air);
        run(0.3f);
        ok("a brisk push up crouches " + app.run.pace, app.run.pace > 0.6f);
        frame(App.UP, 0, 0.5f, 0.7f);
        s = start(31, 1.5f);
        frame(App.DOWN, 0, 0.5f, 0.85f); run(0.5f);
        for (int i = 1; i <= 3; i++) frame(App.MOVE, 0, 0.5f, 0.85f - i * 0.03f);
        frame(App.UP, 0, 0.5f, 0.76f);
        run(0.1f);
        ok("a flick up that lifts jumps", s.air);
        frame(App.DOWN, 0, 0.5f, 0.8f); app.frame(DT);
        touch(App.MOVE, 0, 0.68f, 0.8f); touch(App.UP, 0, 0.7f, 0.8f);
        app.frame(DT); app.frame(DT);
        ok("a two-frame swipe in the air turns", s.trick != 0);
        s = start(31, 1.5f);
        frame(App.DOWN, 0, 0.3f, 0.8f); run(0.4f);
        frame(App.DOWN, 1, 0.8f, 0.8f); run(0.05f);
        frame(App.UP, 0, 0.3f, 0.8f); run(0.25f);
        float before = app.run.aim;
        frame(App.MOVE, 1, 0.95f, 0.8f); run(0.25f);
        ok("the other thumb takes over " + before + " " + app.run.aim, app.run.held && app.run.aim > before + 0.1f);
        frame(App.UP, 1, 0.95f, 0.8f); run(0.05f);
        ok("and lets go", !app.run.held);
        // Someone who only holds: how long do the lessons slow the world, and do they end?
        s = start(0, 0.5f);
        frame(App.DOWN, 0, 0.5f, 0.8f);
        float real = 0, slow = 0;
        int brakes = 0;
        for (; real < 90 && !app.run.over; real += DT) {
            float z = app.run.race.clock;
            app.frame(DT);
            if (app.run.race.clock - z < DT * 0.5f && app.run.going && !app.run.you().finished) slow += DT;
        }
        ok("only holding: slowed for " + slow + " s of " + real, slow < 6 && real < 85);
        System.exit(wrong > 0 ? 1 : 0);
    }
}
