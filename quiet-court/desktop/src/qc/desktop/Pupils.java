package qc.desktop;

import java.nio.file.*;
import java.util.*;
import qc.game.*;
import qc.sim.*;

/** Sends all kinds of pupils through every lesson by touch: none may get stuck, and only the idea may work. */
public final class Pupils {
    static final String[] WHO = {"good", "late", "middling", "opposite", "random", "idle", "copier", "resting"};

    /** Draws a swipe that asks for this shot. */
    static double swipe(App app, Match m, Shot s, double now, double rest) {
        float depth = Math.abs(s.z), len = Math.max(30, 36 + 135 * (depth - 2.6f) / 8);
        float tan = (s.x - m.p[0].x) / (9.5f * (0.55f + 0.45f * (depth + 11) / 21.5f)), a = (float) Math.atan(tan);
        double secs = (s.pace < 0 ? -s.pace : len / (0.3 + 2.9 * s.pace) / 1000);
        int n = Math.max(2, (int) Math.round(secs * 60));
        app.touch(App.DOWN, 0, 200, 740, now);
        for (double t = 0; t < rest; t += 1 / 60.0) {
            now += 1 / 60.0;
            app.frame(1 / 60f, now);
        }
        for (int i = 1; i <= n; i++) {
            now += 1 / 60.0;
            app.touch(i == n ? App.UP : App.MOVE, 0, 200 + (float) Math.sin(a) * len * i / n, 740 - (float) Math.cos(a) * len * i / n, now);
            app.frame(1 / 60f, now);
        }
        return now;
    }

    public static void main(String[] a) throws Exception {
        boolean fine = true;
        for (int who = 0; who < WHO.length; who++) for (int k = 0; k < Lesson.COUNT; k++) {
            final String[] store = {"steps=1\n"};
            App app = new App(new Platform() {
                public String load() { return store[0]; }
                public void save(String s) { store[0] = s; }
                public void tick(float s) {}
                public void exit() {}
            }, Files.readAllBytes(Paths.get("assets/font.bin")));
            app.unit = 1;
            app.created(Career.nullGl());
            app.resized(400, 867);
            app.show("LESSON", k, 0);
            Random r = new Random(k * 7 + who);
            double now = 10, start = now;
            Lesson l = app.play().lesson;
            Match m = app.play().m;
            int seen = -1;
            double at = 0;
            Shot s = new Shot();
            while (app.play() != null && now - start < 200) {
                now += 1 / 60.0;
                app.frame(1 / 60f, now);
                if (who == 5 || app.play() == null) continue;
                if (k == Lesson.COME && m.phase == Match.READY && m.p[0].tz > 7 && m.phaseT > 1.2f) {
                    float[] o = app.world.cam.project(0, 0, 4.2f);
                    app.touch(App.DOWN, 0, o[0], o[1], now);
                    app.touch(App.UP, 0, o[0], o[1], now + 0.02);
                }
                if (m.phase != Match.RALLY || m.receiver != 0) { seen = -1; continue; }
                if (seen != l.tries) { seen = l.tries; at = now + (who == 1 ? 1.6 : who > 5 ? 4.5 : 0.5) + 0.2 * r.nextFloat(); }
                else if (at > 0 && now > at) {
                    at = 0;
                    l.answer(s, m);
                    if (who == 2) s.set(s.x * 0.8f + (float) r.nextGaussian() * 0.4f, s.z * (0.92f + 0.16f * r.nextFloat()), Math.min(1, s.pace * (0.75f + 0.5f * r.nextFloat())), 0, false);
                    if (who == 3) s.set(m.p[1].x, s.z < -5 ? -8.5f : -9, s.pace > 0.5f ? 0.3f : 0.75f, 0, false);
                    // Waits for the finger, then draws just what it drew
                    if (who > 5) s.pace = s.pace > 0.5f ? -0.07f : s.pace < 0.2f ? -0.8f : -0.17f;
                    if (who == 4) s.set(r.nextFloat() * 7 - 3.5f, -3 - 7 * r.nextFloat(), r.nextFloat(), 0, false);
                    now = swipe(app, m, s, now, who == 7 ? 0.35 : 0); // the last one rests the finger first
                }
            }
            boolean ok = now - start < 128 && (who > 2 && who < 6 || l.got >= l.need);
            fine &= ok;
            System.out.printf("%-9s %-24s %d of %d in %2d balls, %3.0f s %s%n", WHO[who], app.lessonName(k), l.got, l.need, l.tries, now - start, ok ? "" : "  <-- look");
        }
        System.out.println(fine ? "All pupils came through" : "Some did not");
    }
}
