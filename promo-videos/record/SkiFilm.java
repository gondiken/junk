package slip.desktop;

import promo.Film;
import slip.audio.Sound;
import slip.game.App;
import slip.game.Platform;
import slip.sim.Skier;

/** Ski in Style: a thumb skis one race. SkiFilm out w h race (-1: the first page) seed save(;) secs drawFrom ; or SkiFilm bed out tune secs */
public final class SkiFilm {
    public static void main(String[] a) throws Exception {
        Files.use();
        if (a[0].equals("bed")) {
            final Sound s = new Sound();
            s.music(Integer.parseInt(a[2]));
            Film.bed(a[1], Float.parseFloat(a[3]), Sound.RATE, new Film.Mixer() { public void render(short[] o, int n) { s.lively(1); s.render(o, n); } });
            System.exit(0);
        }
        int w = Integer.parseInt(a[1]), h = Integer.parseInt(a[2]);
        final int race = Integer.parseInt(a[3]);
        final String save = a[5].replace(';', '\n');
        DesktopGl gl = new DesktopGl(w, h);
        final App app = new App(new Platform() {
            public String load() { return save; }
            public void save(String t) { }
            public void tick(float s) { }
            public void exit() { }
        });
        app.created(gl);
        app.insets(a[3].equals("-1") ? h * Film.CLEAR : w * 0.08f, w * 0.03f);
        app.resized(w, h);
        gl.skip = true;
        java.lang.reflect.Method m = App.class.getDeclaredMethod("start", int.class);
        m.setAccessible(true);
        final boolean home = race < 0;
        if (!home) m.invoke(app, race);
        for (int i = 0; i < 900 && !app.idle(); i++) { Thread.sleep(10); app.frame(0.0001f); }
        for (int i = 0; i < 60; i++) app.frame(1 / 60f);
        app.sound.musicOn = false;
        final Film f = new Film(a[0], w, h, Sound.RATE, new Film.Mixer() { public void render(short[] q, int n) { app.sound.render(q, n); } });
        byte[] px = new byte[w * h * 4];
        Hand hand = new Hand(app, w, h, 1, 0.03f, Integer.parseInt(a[4]));
        int n = Math.round(Float.parseFloat(a[6]) * 60), from = Math.round(Float.parseFloat(a[7]) * 60), after = 0;
        short[] idle = new short[4000];
        boolean flip = false, rail = false, air = false;
        while (home) { gl.skip = !f.wants(); app.frame(1 / 60f); if (!gl.skip) DesktopGl.read(px); f.frame(px); if (f.done()) { f.close(); System.exit(0); } }
        app.touch(App.DOWN, 0, w / 2f, h * 0.8f); app.frame(1 / 60f); app.touch(App.UP, 0, w / 2f, h * 0.8f);
        for (int i = 0; i < n && after < 240; i++) {
            hand.step(1 / 60f);
            gl.skip = i < from || !f.wants();
            app.frame(1 / 60f);
            if (app.run.over || app.run.you().finished) after++;
            if (i < from) { app.sound.render(idle, Sound.RATE / 60); continue; }
            Skier s = app.run.you();
            if (s.trick != 0 && !flip) f.mark("trick");
            if (s.grind > 0.1f && !rail) f.mark("rail");
            if (s.air && s.airTime > 0.3f && !air) f.mark("air");
            if (s.eBounce) f.mark("bounce");
            if (s.eSplash) f.mark("splash");
            if (s.eTrip) f.mark("trip");
            if (after == 1) f.mark("finish");
            flip = s.trick != 0; rail = s.grind > 0.1f; air = s.air && s.airTime > 0.3f;
            f.down = (Boolean) Film.get(hand, "down");
            f.x = (Float) Film.get(hand, "x");
            f.y = h * (0.82f - 0.075f * (Float) Film.get(hand, "press"));
            if (f.wants()) DesktopGl.read(px);
            f.frame(px);
            if (f.done()) break;
        }
        f.close();
        System.exit(0);
    }
}
