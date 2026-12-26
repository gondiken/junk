package tide.game;

import java.nio.file.*;
import tide.desktop.DesktopGl;
import tide.sim.Board;

/**
 * Plays whole matches through the real screens, using nothing but touches, and stops at the first thing that does not
 * go as expected. Usage: Robot first last [picture prefix]
 */
public final class Robot {
    static String saved;
    static App app;
    static DesktopGl gl;
    static int w = 540, h = 1170;
    static float k = w / 400f, hh = h / k;

    static void run(float s) { for (int i = 0, n = Math.max(1, Math.round(s * 60)); i < n; i++) app.frame(1 / 60f, 0); }

    static void tap(float x, float y) {
        app.touch(App.DOWN, 0, x * k, y * k, 0);
        run(0.03f);
        app.touch(App.UP, 0, x * k, y * k, 0);
        run(0.03f);
    }

    static void drag(float x, float y, float x2, float y2) {
        app.touch(App.DOWN, 0, x * k, y * k, 0);
        for (int i = 1; i <= 6; i++) { app.touch(App.MOVE, 0, (x + (x2 - x) * i / 6) * k, (y + (y2 - y) * i / 6) * k, 0); run(0.017f); }
        app.touch(App.UP, 0, x2 * k, y2 * k, 0);
        run(0.03f);
    }

    /** After losing twice a person would try someone else. */
    static void otherCrew(int seed) {
        java.util.ArrayList<Integer> l = new java.util.ArrayList<Integer>();
        for (int c = 0; c < tide.sim.Kind.COUNT; c++) if (app.save.owns(Shore.CREATURE, c)) l.add(c);
        java.util.Collections.shuffle(l, new java.util.Random(seed));
        for (int c = 0; c < 6; c++) app.save.line[c] = l.get(c);
    }

    static void need(boolean ok, String what) { if (!ok) throw new RuntimeException(what); }

    static void shot(String f) throws Exception {
        gl.skip = false;
        app.frame(0.001f, 0);
        gl.skip = true;
        javax.imageio.ImageIO.write(gl.image(), "png", new java.io.File(f));
    }

    public static void main(String[] a) throws Exception {
        Play.inline = true;
        gl = new DesktopGl(w, h);
        gl.skip = true;
        app = new App(new Platform() {
            public String load() { return saved; }
            public void save(String t) { saved = t; }
            public void tick(float s) { }
            public void exit() { }
        }, Files.readAllBytes(Paths.get("assets/font.bin")), Files.readAllBytes(Paths.get("assets/paper.bin")));
        app.created(gl);
        app.resized(w, h);
        app.insets(24 * k, 12 * k);
        app.save.speed = 2;
        app.save.coach = a.length > 3;
        app.save.takeBack = true;
        if (a[0].equals("lessons")) { lessons(); return; }
        int from = Integer.parseInt(a[0]), to = Integer.parseInt(a[1]);
        String pics = a.length > 2 && !a[2].isEmpty() ? a[2] : null;
        for (int i = 0; i < from; i++) app.save.beaten[i] = true;
        if (from > 10) app.save.line = new int[]{0, 2, 11, 5, 9, 4};
        int losses = 0, picks = 0;
        for (int i = from; i < to; i++) {
            Shore.Keeper q = Shore.ALL[i];
            for (int tries = 0; ; tries++) {
                need(tries < 25, "cannot beat " + q.name);
                if (tries > 1) otherCrew(i * 31 + tries);
                app.chosen = q;
                java.util.Arrays.fill(app.save.taught, true);
                app.go(App.KEEPER);
                run(0.3f);
                if (pics != null && tries == 0) shot(pics + i + "k.png");
                tap(200, hh - app.bottom - 40);
                need(app.screen == App.PLAY, "match did not start");
                Match m = app.play.m;
                while (m.phase != Match.DONE) {
                    int wait = 0;
                    while (m.phase == Match.PICK) {
                        if (m.turn == 1) { run(0.1f); need(++wait < 80, "keeper never picks"); continue; }
                        run(0.4f);
                        int[] c = Mind.choose(m, 0, 2 + tries % 3, m.hand[0]);
                        Board b = m.board[0].copy();
                        // By turns: drag to a place, or tap and let it find its own.
                        boolean drag = picks++ % 3 > 0;
                        if (!drag) c[1] = b.natural(m.hand[0][c[0]]);
                        b.place(c[1], m.hand[0][c[0]]);
                        app.world.cam.project(Board.x(c[1]), 0.15f, Board.z(c[1]), xy);
                        float x = (xy[0] + 1) * 200, y = (1 - xy[1]) * hh / 2;
                        int n = m.hand[0].length;
                        float cw = Math.min(116, (388 - 7 * (n - 1)) / (float) n) + 7, cx = 200 + (c[0] - (n - 1) / 2f) * cw;
                        if (drag) drag(cx, hh - app.bottom - 60, x, y + 34);
                        else tap(cx, hh - app.bottom - 60);
                        need(java.util.Arrays.equals(b.kind, m.board[0].kind) && java.util.Arrays.equals(b.rank, m.board[0].rank), "pick went wrong: " + q.name + " round " + m.round + " slot " + c[1]);
                        // Leaving and coming back has to bring back the very same match.
                        if (picks % 9 == 0 && m.phase == Match.PICK) {
                            String s = m.write();
                            app.play.back(); run(0.1f);
                            app.background();
                            app = again();
                            need(!app.save.resume.isEmpty(), "nothing kept");
                            tap(200, hh - app.bottom - 263);
                            need(app.screen == App.PLAY && app.play.m.write().equals(s), "came back different");
                            m = app.play.m;
                        }
                    }
                    run(1.2f);
                    if (pics != null && m.round == 3) shot(pics + i + "d.png");
                    int round = m.round;
                    tap(200, hh - app.bottom - 66);
                    need(app.play.fighting(), "the battle did not begin");
                    run(1.2f);
                    if (pics != null && round == 3) shot(pics + i + "b.png");
                    for (int s = 0; m.phase == Match.READY && s < 90; s++) run(0.5f);
                    need(m.phase != Match.READY, "battle never ended");
                    if (m.phase != Match.DONE) run(app.save.coach ? 4.7f : 2.8f);
                }
                run(2.6f);
                if (pics != null && tries == 0) shot(pics + i + "o.png");
                boolean won = m.winner() == 0;
                need(app.save.resume.isEmpty(), "a finished match was kept");
                app.back(); run(0.3f);
                need(app.screen == App.JOURNEY, "did not leave the match");
                if (won) { need(app.save.beaten[i], "win not noted"); break; }
                losses++;
            }
        }
        System.out.println("keepers " + from + ".." + (to - 1) + " beaten by touch, " + picks + " picks, " + losses + " matches lost on the way");
    }

    /** Does every step wrong until the coach helps, then does what is shown. */
    private static void lessons() {
        run(0.1f);
        int steps = 0, wrong = 0;
        for (int l = 0; l < Lesson.ALL.length; l++) {
            app.teach(Lesson.ALL[l], 0, 0, l % 2 == 0 ? Shore.ALL[Lesson.ALL[l].from] : null, 1);
            for (int s = 0; s < Lesson.ALL[l].steps.length; s++) {
                Lesson.Step q = Lesson.ALL[l].steps[s];
                for (int tries = 0; ; tries++) {
                    need(tries < 5, "stuck in " + q.ask);
                    run(0.5f);
                    Play was = app.play;
                    Match m = was.m;
                    boolean right = tries >= 2;
                    if (q.mine == 0) {
                        if (right) {
                            float x0 = place(q.place + Board.COLS), y0 = xy[1], x1 = place(q.place);
                            drag(x0, y0, x1, xy[1] + 34);
                            need(m.board[0].kind[q.place] == q.hint, "could not drag in " + q.ask);
                        }
                    } else for (int left = 0; m.phase == Match.PICK; left++) {
                        need(left < 200, "nothing happens in " + q.ask);
                        run(0.3f);
                        if (m.turn != 0 || m.phase != Match.PICK) continue;
                        int n = q.hand.length, c = -1;
                        for (int i = 0; i < n; i++) if (m.canPlay(0, i) && (n == 1 || q.hand[i] == q.hint == right || m.left[0] < q.mine)) c = i;
                        if (right && m.left[0] < q.mine) c = Mind.choose(m, 0, 2, m.hand[0])[0];
                        float cx = 200 + (c - (n - 1) / 2f) * (Math.min(116, (388 - 7 * (n - 1)) / (float) n) + 7);
                        if (right && q.place >= 0) { float x = place(q.place); drag(cx, hh - app.bottom - 60, x, xy[1] + 34); }
                        else tap(cx, hh - app.bottom - 60);
                    }
                    run(1);
                    tap(200, hh - app.bottom - 66);
                    need(was.fighting(), "no battle in " + q.ask);
                    for (int w = 0; w < 80 && was.fighting(); w++) run(0.5f);
                    run(1.6f);
                    boolean ok = m.pearls[0] > 0;
                    need(ok == right, "the wrong end on try " + tries + ": " + q.ask + " " + java.util.Arrays.toString(m.board[0].kind));
                    tap(200, hh - app.bottom - 8 - 268 + 167);
                    need(app.play != was || app.screen != App.PLAY, "cannot go on after " + q.ask);
                    if (ok) break;
                    wrong++;
                }
                steps++;
            }
            need(app.save.taught[l], "lesson not noted");
            need(app.screen == (l % 2 == 0 ? App.PLAY : App.LESSONS), "lesson " + l + " leads elsewhere");
        }
        System.out.println(steps + " lesson steps done by touch, " + wrong + " wrong tries on the way");
    }

    private static float place(int slot) {
        app.world.cam.project(Board.x(slot), 0.15f, Board.z(slot), xy);
        xy[1] = (1 - xy[1]) * hh / 2;
        return (xy[0] + 1) * 200;
    }

    static final float[] xy = new float[2];

    static App again() throws Exception {
        App b = new App(app.os, Files.readAllBytes(Paths.get("assets/font.bin")), Files.readAllBytes(Paths.get("assets/paper.bin")));
        b.created(gl);
        b.resized(w, h);
        b.insets(24 * k, 12 * k);
        b.frame(0.01f, 0);
        return b;
    }
}
