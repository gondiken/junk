package slip.desktop;

import java.io.File;
import slip.game.App;
import slip.game.Platform;

/**
 * Plays the real game by touch and takes pictures. Arguments: folder, width, height, then steps:
 * wait:secs  tap:x,y  down:x,y  move:x,y  up  shot:name  fall  ride:secs (steers by itself)  film:name,secs,every (a fourth word: does not steer)
 * till:what,secs steers on until flip, rail, jump, bounce, splash or trip happens, or a thing (a letter of Spec.plan) is near, then secs more.
 * Places are parts of the screen, 0..1.
 */
public final class Tour {
    static App app;
    static DesktopGl gl;
    static int w, h;
    static final float DT = 1 / 60f;
    static String dir;

    static void frames(float secs, boolean draw) {
        int n = Math.round(secs / DT);
        for (int i = 0; i < n; i++) {
            gl.skip = !(draw && i == n - 1);
            app.frame(DT);
        }
    }

    static void ready() throws Exception {
        // The run is made on another thread; give it time.
        for (int i = 0; i < 400 && !app.idle(); i++) { gl.skip = true; Thread.sleep(10); app.frame(0.0001f); }
    }

    static void shot(String n) throws Exception {
        gl.skip = false;
        app.frame(0.0001f);
        javax.imageio.ImageIO.write(gl.image(), "png", new File(dir, n + ".png"));
    }

    public static void main(String[] a) throws Exception {
        dir = a[0];
        w = Integer.parseInt(a[1]);
        h = Integer.parseInt(a[2]);
        Files.use();
        gl = new DesktopGl(w, h);
        final String saved = System.getProperty("save");
        app = new App(new Platform() {
            public String load() { try { return saved == null ? null : new String(java.nio.file.Files.readAllBytes(new File(saved).toPath())); } catch (java.io.IOException e) { return null; } }
            public void save(String t) { }
            public void tick(float s) { }
            public void exit() { System.out.println("exit"); }
        });
        app.created(gl);
        app.insets(w * 0.08f, w * 0.03f);
        app.resized(w, h);
        ready();
        float x = 0, y = 0;
        for (int i = 3; i < a.length; i++) {
            String[] q = a[i].split(":"), v = q.length > 1 ? q[1].split(",") : new String[0];
            if (q[0].equals("wait")) { ready(); frames(Float.parseFloat(v[0]), false); }
            else if (q[0].equals("tap") || q[0].equals("down") || q[0].equals("move")) {
                x = Float.parseFloat(v[0]) * w;
                y = Float.parseFloat(v[1]) * h;
                app.touch(q[0].equals("move") ? App.MOVE : App.DOWN, 0, x, y);
                frames(0.06f, false);
                if (q[0].equals("tap")) { app.touch(App.UP, 0, x, y); frames(0.05f, false); ready(); }
            } else if (q[0].equals("up")) { app.touch(App.UP, 0, x, y); frames(0.05f, false); }
            else if (q[0].equals("shot")) shot(v[0]);
            else if (q[0].equals("fall")) {
                // Waits for the next tumble.
                for (int j = 0; j < 3600 && app.run.you().state != slip.sim.Skier.TUMBLE; j++) { gl.skip = true; app.frame(DT); }
            }
            else if (q[0].equals("till")) {
                Hand hand = new Hand(app, w, h, 1, 0.09f, 5);
                for (int j = 0; j < 5400 && !app.run.over; j++) {
                    hand.step(DT);
                    gl.skip = true;
                    app.frame(DT);
                    slip.sim.Skier s = app.run.you();
                    boolean yes = v[0].equals("flip") ? s.trick != 0 : v[0].equals("rail") ? s.grind > 0.3f : v[0].equals("jump") ? s.air && s.airTime > 0.1f : v[0].equals("bounce") ? s.eBounce : v[0].equals("splash") ? s.eSplash : v[0].equals("trip") && s.eTrip;
                    int k = "......LRPBISOGM".indexOf(v[0]);
                    if (k >= 0) for (slip.sim.Course.Thing t : app.run.course.works) if (t.kind == k && t.z > s.z + 2 && t.z < s.z + 15) yes = true;
                    if (yes) break;
                }
                int n = Math.round(Float.parseFloat(v[1]) / DT);
                for (int j = 0; j < n; j++) { hand.step(DT); gl.skip = j < n - 1; app.frame(DT); }
                hand.off();
            }
            else if (q[0].equals("ride") || q[0].equals("film")) {
                boolean film = q[0].equals("film");
                float secs = Float.parseFloat(v[film ? 1 : 0]);
                int every = film ? Integer.parseInt(v[2]) : 0, n = Math.round(secs / DT), k = 0;
                Hand hand = new Hand(app, w, h, 1, 0.09f, 5);
                for (int j = 0; j < n; j++) {
                    if (v.length < 4) hand.step(DT);
                    boolean pic = film && j % every == 0;
                    gl.skip = !pic;
                    app.frame(DT);
                    if (pic) javax.imageio.ImageIO.write(gl.image(), "jpg", new File(dir, String.format("%s%03d.jpg", v[0], k++)));
                }
                if (v.length < 4) hand.off();
            }
        }
        System.out.printf("draws %d corners %d%n", gl.draws, gl.corners);
        System.exit(0);
    }
}
