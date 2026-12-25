package wort.game;

import java.util.List;
import promo.Film;
import wort.audio.Sound;
import wort.desktop.DesktopGl;
import wort.desktop.FileAssets;
import wort.desktop.Tour;
import wort.rules.*;

/** Garden Rivals: one match, or a puzzle from 100 on. GardenFilm out w h match (-1: the first page, -2 to -6: the tiny gardens) save(;) strength maxsecs ; or GardenFilm bed out garden secs */
public final class GardenFilm {
    /** Notes with a clear licence in place of the harp and guitar, and no birds or water, whose origin is not certain. */
    static void clear(Sound s) throws Exception {
        s.render(new short[2], 1);
        short[] harp = Film.note("harp.raw"), nylon = Film.note("nylon_guitar.raw");
        for (Object c : (List<?>) Film.get(s, "clips")) {
            String n = (String) Film.get(c, "name");
            if (n.startsWith("place")) Film.set(c, "data", new short[22050]);
            if (n.equals("harp")) { Film.set(c, "data", harp); Film.set(c, "note", 72); Film.set(c, "rate", 32000); }
            if (n.equals("guitar")) { Film.set(c, "data", nylon); Film.set(c, "note", 57); Film.set(c, "rate", 32000); }
        }
    }

    static Tour t;
    static Film f;
    static byte[] px;
    static java.lang.reflect.Method read;

    static void run(double s) throws Exception {
        for (int i = 0, n = Math.max(1, (int) Math.round(s * 60)); i < n; i++) {
            t.gl.skip = !f.wants();
            t.app.frame(1 / 60f);
            if (!t.gl.skip) read.invoke(null, (Object) px);
            f.frame(px);
            if (f.done()) { f.close(); System.exit(0); }
        }
    }

    static void at(float x, float y) { float k = Math.min(t.w / 1080f, t.h / 1800f); f.x = x * k + (t.w - 1080 * k) / 2; f.y = y * k; }

    public static void main(String[] a) throws Exception {
        if (a[0].equals("bed")) {
            final Sound s = new Sound(new FileAssets("assets"));
            clear(s);
            s.place(Integer.parseInt(a[2]));
            Film.bed(a[1], Float.parseFloat(a[3]), Sound.RATE, new Film.Mixer() { public void render(short[] o, int n) { s.render(o, n); } });
            System.exit(0);
        }
        int w = Integer.parseInt(a[1]), h = Integer.parseInt(a[2]), id = Integer.parseInt(a[3]), strength = Integer.parseInt(a[5]);
        t = new Tour(w, h, a[4].replace(';', '\n'));
        read = DesktopGl.class.getDeclaredMethod("read", byte[].class);
        read.setAccessible(true);
        final Sound s = t.app.sound;
        clear(s);
        px = new byte[w * h * 4];
        t.pass(.5);
        if (id == -1) { s.music = false; t.app.insets(h * Film.CLEAR, 0); }
        else if (id < -1) t.app.go(new MatchScreen(t.app, t.app.journey.sprouts.get(-2 - id), 0, 0, ""));
        else if (id >= 100) t.app.go(MatchScreen.puzzle(t.app, id - 100));
        else {
            t.app.go(new GateScreen(t.app, t.app.journey.matches.get(id), false));
            t.pass(.8);
            t.tap(540, ((GateScreen) t.app.screen).play.y);
        }
        s.music = false;
        t.pass(.7);
        f = new Film(a[0], w, h, Sound.RATE, new Film.Mixer() { public void render(short[] q, int n) { s.render(q, n); } });
        while (id == -1) run(1);
        MatchScreen m = (MatchScreen) t.app.screen;
        int most = (int) (Double.parseDouble(a[6]) * 60);
        run(.5);
        while (m.winner == -2 && f.n < most) {
            Garden g = m.now();
            boolean mine = !g.over() && g.turn == 0;
            if (!mine || m.view.busy()) {
                // The rival thinks on a thread of its own; it gets its time without the film getting longer.
                if (!mine && !g.over()) Thread.sleep(60);
                run(.017);
                continue;
            }
            if (!g.canMove(1 - g.turn) && g.seeds[g.turn] == 0) { run(.05); continue; }
            Mind mind = new Mind();
            mind.limit = m.puzzle >= 0 ? 4000000 : 60000;
            int move = mind.choose(g, m.puzzle >= 0 ? 40 : strength), tile = Garden.tile(move), seed = Garden.seed(move);
            float x = m.view.tileX(tile), y = m.view.tileY(tile);
            f.mark("mine " + tile + " seed " + seed);
            f.down = true;
            if (seed == Seed.PLAIN) {
                // Held for a moment, so that what it will do can be seen.
                at(x, y);
                t.touch(App.DOWN, x, y);
                run(.38);
                t.touch(App.UP, x, y);
            } else {
                int i = 0, n = Integer.bitCount(m.startSeeds(0));
                for (int k = 1; k < seed; k++) i += m.startSeeds(0) >> k & 1;
                float sx = m.seedX(0, i, n), sy = m.bottomY, ty = y + 96;
                at(sx, sy);
                t.touch(App.DOWN, sx, sy);
                for (int j = 1; j <= 28; j++) {
                    float u = j / 28f;
                    u = u * u * (3 - 2 * u);
                    at(sx + (x - sx) * u, sy + (ty - sy) * u);
                    t.touch(App.MOVE, sx + (x - sx) * u, sy + (ty - sy) * u);
                    run(.016);
                }
                run(.3);
                t.touch(App.UP, x, ty);
            }
            f.down = false;
            run(.25);
        }
        f.mark("winner " + m.winner);
        run(4);
        f.close();
        System.exit(0);
    }
}
