package bone.game;

import bone.desktop.*;
import bone.sim.*;
import java.io.File;
import javax.imageio.ImageIO;

/** Plays through the app by touch alone, from the first page on: Hands [matches] [robot] [folder for pictures] [w h]. */
public final class Hands {
    static App app;
    static DesktopGl gl;
    static float t;
    static String folder;
    static int shots, tick;
    /** Look backs picture by picture. */
    static final boolean close = Boolean.getBoolean("close");

    /** A hand that turns what a robot wants into drags and swipes on the glass. */
    static final class Fingers extends Robots.Hand {
        final Play p;
        private final float[] a = new float[2], b = new float[2];
        private boolean down;
        private float fx, fy;
        private float[] swipe;
        private int at;

        Fingers(Play p, int who, int seed) { super(p.m, who, seed); this.p = p; }

        private void way(float x, float z, float dx, float dz, float[] o) {
            p.w.spot(x, 0, z, a);
            float l = Math.max(1e-3f, U.len(dx, dz));
            p.w.spot(x + dx / l, 0, z + dz / l, b);
            float gx = (b[0] - a[0]) * app.ui.wide, gy = (b[1] - a[1]) * app.ui.tall, g = Math.max(1e-3f, U.len(gx, gy));
            o[0] = gx / g;
            o[1] = gy / g;
        }

        @Override void steer(float x, float z) { sx = x; sz = z; }

        @Override void flick(float dx, float dz, float hard) {
            if (swipe != null) return;
            float[] o = new float[2];
            Skater me = m.me != null ? m.me : m.all[0];
            boolean mine = m.carrier == me;
            way(mine ? m.px : me.x, mine ? m.pz : me.z, dx, dz, o);
            swipe = new float[]{520, app.ui.tall * 0.62f, o[0], o[1], 160 + 120 * hard};
            at = 0;
        }

        @Override void tap(float x, float z) {
            p.w.spot(x, 0, z, a);
            float gx = a[0] * app.ui.wide * app.ui.unit, gy = a[1] * app.ui.tall * app.ui.unit;
            app.touch(App.DOWN, 7, gx, gy);
            app.robotTime += 0.03f;
            app.touch(App.UP, 7, gx, gy);
        }

        void move(float dt) {
            sx = sz = 0;
            run(dt);
            float u = app.ui.unit, x0 = (330 + app.ui.left) * u, y0 = app.ui.tall * 0.8f * u;
            if (U.len(sx, sz) > 0.05f && m.me != null) {
                float[] o = new float[2];
                way(m.me.x, m.me.z, sx, sz, o);
                fx += (o[0] * 95 * u - fx) * 0.5f;
                fy += (o[1] * 95 * u - fy) * 0.5f;
                if (!down) { app.touch(App.DOWN, 3, x0, y0); down = true; fx = fy = 0; }
                app.touch(App.MOVE, 3, x0 + fx, y0 + fy);
            } else if (down) { app.touch(App.CANCEL, 3, 0, 0); down = false; }
            if (swipe != null) {
                float q = at / 5f * swipe[4], x = (swipe[0] + app.ui.left + swipe[2] * q) * u, y = (swipe[1] + swipe[3] * q) * u;
                app.touch(at == 0 ? App.DOWN : at == 5 ? App.UP : App.MOVE, 5, x, y);
                if (++at > 5) swipe = null;
            }
        }
    }

    static void frame() {
        gl.skip = true;
        app.robotTime = t += 1 / 60f;
        app.frame(1 / 60f);
    }

    static void rest(float s) { for (int i = 0; i < s * 60; i++) frame(); }

    static void shot(String n) {
        if (folder == null) return;
        gl.skip = false;
        app.robotTime = t += 1 / 60f;
        app.frame(1 / 60f);
        try {
            ImageIO.write(gl.image(), "png", new File(folder, String.format("%03d-%s.png", ++shots, n)));
        } catch (java.io.IOException e) {
            throw new RuntimeException(e);
        }
    }

    static void press(String id) {
        float[] p = app.middle(id);
        if (p == null) throw new RuntimeException("No button " + id + " among " + java.util.Arrays.toString(app.buttons()));
        app.touch(App.DOWN, 1, p[0], p[1]);
        rest(0.06f);
        app.touch(App.UP, 1, p[0], p[1]);
        rest(0.7f);
    }

    static boolean has(String id) { return app.middle(id) != null; }

    /** Plays the lesson or match on the glass to its end. */
    static void play(int who, int seed) {
        Fingers f = null;
        Play p = null;
        int lesson = -1, goals = 0;
        float since = 0, start = t;
        boolean looked = false;
        while (app.screen == App.MATCH || app.screen == App.LESSON) {
            if (app.play != p) { p = app.play; f = p == null ? null : new Fingers(p, who, seed); goals = 0; since = 0; }
            since += 1 / 60f;
            if (app.coach != null) {
                if (app.coach.which != lesson) { lesson = app.coach.which; shot("lesson" + lesson); }
                // Its own idea, straight to the rules: that the finger gets there is checked in matches.
                Pupils.hand(0, lesson, app.play.m, 1 / 60f);
                if (Math.abs(since - 2.2f) < 0.01f) shot("lesson" + lesson + "b");
            } else if (p != null) {
                if (p.lookingBack()) {
                    if (!looked) { looked = true; }
                    if (close && p.back > p.shotFrame + 1 && p.back < p.shotFrame + 34 ? ++tick % 8 == 0 : Math.abs(since % 1f) < 0.017f) shot("lookback");
                } else looked = false;
                if (p.sweep >= 0) { if (p.sweep > 2f && p.sweep < 2.02f) shot("sweep"); if (p.swept) { shot("break"); press("next"); } }
                else if (!p.lookingBack()) f.move(1 / 60f);
                if (p.m.goals.size() > goals) { goals = p.m.goals.size(); rest(0.9f); shot("goal"); }
                if (since > 20 && since < 20.017f) shot("play");
                if (Boolean.getBoolean("dip") && (p.m.state == Match.GOAL && p.m.time > 2.2f || p.m.state == Match.DRAW && p.m.time < 0.5f) && ++tick % 5 == 0) shot("dip");
                if (Boolean.getBoolean("film") && since > 12 && since < 14.4f && Math.round(since * 60) % 6 == 0) shot("film");
                if (since > 25 && since < 25.017f && has("pause")) { press("pause"); shot("pause"); press("goon"); }
            }
            frame();
            if (t - start > 900) throw new RuntimeException("The match never ends");
        }
    }

    public static void main(String[] a) {
        int n = a.length > 0 ? Integer.parseInt(a[0]) : 3, who = a.length > 1 ? Integer.parseInt(a[1]) : 5;
        folder = a.length > 2 && !a[2].equals("-") ? a[2] : null;
        int w = a.length > 3 ? Integer.parseInt(a[3]) : 540, h = a.length > 4 ? Integer.parseInt(a[4]) : 1200;
        Desk.assets();
        gl = new DesktopGl(w, h);
        gl.skip = true;
        Pupils.Quiet box = new Pupils.Quiet();
        app = new App(box);
        app.robotTime = 0;
        app.insets(w * 0.03f, w * 0.02f);
        app.created(gl);
        app.resized(w, h);
        rest(0.5f);
        shot("home");
        int from = Integer.getInteger("from", 0);
        if (from > 0) {
            for (int i = 0; i < from; i++) { app.save.won[i] = true; app.save.crown[i] = i % 3 != 0; if (Gear.PRIZE[i] >= 0) app.save.owned[Gear.PRIZE[i]] = true; }
            app.open(App.RIVAL, from);
            rest(0.5f);
        } else press("play");
        for (int i = 0; i < n; i++) {
            int match = app.match;
            shot("rival" + match);
            press("face");
            float begun = t;
            play(who, i + 1);
            rest(0.8f);
            shot("result" + match);
            Match m = app.done();
            System.out.printf("match %d %s: %d-%d in %.0f s%s; coach: %s%n", match + 1, Rivals.ALL[match].name, m.score[0], m.score[1], t - begun, m.sudden ? " (next goal)" : "", app.remark());
            boolean won = m.score[0] > m.score[1];
            if (!won) { press("again"); play(who, i + 40); rest(0.8f); }
            if (!has("on")) throw new RuntimeException("Where am I? " + app.screen);
            if (app.done().score[0] <= app.done().score[1]) { app.open(App.RIVAL, match); rest(0.5f); continue; }
            press("on");
            if (app.screen == App.PRIZE) {
                shot("prize" + match);
                press("use");
                if (app.screen == App.TEAM) { shot("team" + match); press("back"); }
            }
        }
        App again = new App(box);
        int c = 0;
        for (boolean q : again.save.won) if (q) c++;
        System.out.println("after a restart: " + c + " won, next match " + (again.save.next() + 1));
    }
}
