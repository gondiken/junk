package tide.game;

import java.nio.file.*;
import promo.Film;
import tide.audio.Sound;
import tide.desktop.DesktopGl;
import tide.sim.Board;

/** Rockpool Rumble: one match against a keeper. RockpoolFilm out w h keeper (-1: the first page) save(;) maxsecs mind ; or RockpoolFilm bed out shore secs */
public final class RockpoolFilm {
    static App app;
    static DesktopGl gl;
    static Film f;
    static byte[] px;
    static java.lang.reflect.Method read;

    static void run(float s) throws Exception {
        for (int i = 0, n = Math.max(1, Math.round(s * 60)); i < n; i++) {
            gl.skip = !f.wants();
            app.frame(1 / 60f, 0);
            if (!gl.skip) read.invoke(null, (Object) px);
            f.frame(px);
            if (f.done()) { f.close(); System.exit(0); }
        }
    }

    public static void main(String[] a) throws Exception {
        if (a[0].equals("bed")) {
            final Sound s = new Sound();
            Thread.sleep(6000);
            s.place = Integer.parseInt(a[2]);
            s.ambience = 0;
            s.music = 0.9f;
            Film.bed(a[1], Float.parseFloat(a[3]), Sound.RATE, new Film.Mixer() { public void render(short[] o, int n) { s.render(o, n); } });
            System.exit(0);
        }
        final int w = Integer.parseInt(a[1]), h = Integer.parseInt(a[2]);
        final String[] kept = {a[4].replace(';', '\n')};
        Play.inline = true;
        gl = new DesktopGl(w, h);
        read = DesktopGl.class.getDeclaredMethod("read", byte[].class);
        read.setAccessible(true);
        app = new App(new Platform() {
            public String load() { return kept[0]; }
            public void save(String t) { kept[0] = t; }
            public void tick(float s) { }
            public void exit() { }
        }, Files.readAllBytes(Paths.get("assets/font.bin")), Files.readAllBytes(Paths.get("assets/paper.bin")));
        app.created(gl);
        app.resized(w, h);
        float k = w / 400f, hh = h / k;
        app.insets(a[3].equals("-1") ? h * Film.CLEAR : 24 * k, 12 * k);
        Thread.sleep(6000);
        app.sound.music = 0;
        app.sound.ambience = 0.15f;
        px = new byte[w * h * 4];
        gl.skip = true;
        boolean home = a[3].equals("-1");
        if (home) {
            for (int i = 0; i < 60; i++) app.frame(1 / 60f, 0);
            f = new Film(a[0], w, h, Sound.RATE, new Film.Mixer() { public void render(short[] q, int n) { app.sound.render(q, n); } });
            while (true) run(1);
        }
        app.chosen = Shore.ALL[Integer.parseInt(a[3])];
        app.go(App.KEEPER);
        for (int i = 0; i < 20; i++) app.frame(1 / 60f, 0);
        app.touch(App.DOWN, 0, 200 * k, (hh - app.bottom - 40) * k, 0);
        for (int i = 0; i < 3; i++) app.frame(1 / 60f, 0);
        app.touch(App.UP, 0, 200 * k, (hh - app.bottom - 40) * k, 0);
        app.frame(1 / 60f, 0);
        if (app.screen != App.PLAY) throw new RuntimeException("no match");
        f = new Film(a[0], w, h, Sound.RATE, new Film.Mixer() { public void render(short[] q, int n) { app.sound.render(q, n); } });
        int most = (int) (Float.parseFloat(a[5]) * 60), mind = Integer.parseInt(a[6]);
        Match m = app.play.m;
        float[] xy = new float[2];
        while (m.phase != Match.DONE && f.n < most) {
            while (m.phase == Match.PICK) {
                if (m.turn == 1) { run(0.05f); continue; }
                run(0.25f);
                int[] c = Mind.choose(m, 0, mind, m.hand[0]);
                app.world.cam.project(Board.x(c[1]), 0.15f, Board.z(c[1]), xy);
                int n = m.hand[0].length;
                float cw = Math.min(116, (388 - 7 * (n - 1)) / (float) n) + 7, x0 = 200 + (c[0] - (n - 1) / 2f) * cw, y0 = hh - app.bottom - 60, x1 = (xy[0] + 1) * 200, y1 = (1 - xy[1]) * hh / 2 + 34;
                f.mark("pick " + m.hand[0][c[0]] + " to " + c[1]);
                app.touch(App.DOWN, 0, x0 * k, y0 * k, 0);
                f.down = true;
                for (int i = 0; i <= 26; i++) {
                    float u = i / 26f;
                    u = u * u * (3 - 2 * u);
                    f.x = (x0 + (x1 - x0) * u) * k; f.y = (y0 + (y1 - y0) * u) * k;
                    app.touch(App.MOVE, 0, f.x, f.y, 0);
                    run(0.016f);
                }
                run(0.12f);
                app.touch(App.UP, 0, f.x, f.y, 0);
                f.down = false;
                run(0.1f);
            }
            run(0.8f);
            f.mark("battle " + m.round);
            f.x = 200 * k; f.y = (hh - app.bottom - 66) * k;
            app.touch(App.DOWN, 0, f.x, f.y, 0); f.down = true;
            run(0.08f);
            app.touch(App.UP, 0, f.x, f.y, 0); f.down = false;
            run(0.1f);
            for (int s = 0; m.phase == Match.READY && s < 900; s++) run(0.1f);
            f.mark("result " + m.pearls[0] + ":" + m.pearls[1]);
            if (m.phase != Match.DONE) run(2.4f);
        }
        run(3.5f);
        f.close();
        System.exit(0);
    }
}
