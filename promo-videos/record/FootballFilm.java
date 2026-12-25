package far.game;

import far.audio.Sound;
import far.desktop.DesktopGl;
import far.gfx.Camera;
import far.sim.*;
import java.nio.file.*;
import promo.Film;

/** Football by Mail: a finger draws the stored way of one move. FootballFilm out w h level (-1: the first page) save(;) maxsecs ; or FootballFilm bed out island secs */
public final class FootballFilm {
    static void records(Sound s) throws Exception {
        for (int i = 0; i < Sound.FILES.length; i++) s.recording(i, Files.readAllBytes(Paths.get("assets/sounds", Sound.FILES[i] + ".wav")));
    }

    public static void main(String[] a) throws Exception {
        if (a[0].equals("bed")) {
            final Sound s = new Sound();
            records(s);
            Thread.sleep(2000);
            s.place = Integer.parseInt(a[2]);
            s.ambience = 0;
            s.scene = Sound.MENU;
            s.heat = 1;
            Film.bed(a[1], Float.parseFloat(a[3]), Sound.RATE, new Film.Mixer() { public void render(short[] o, int n) { s.render(o, n); } });
            System.exit(0);
        }
        final int w = Integer.parseInt(a[1]), h = Integer.parseInt(a[2]);
        final String[] save = {a[4].replace(';', '\n')};
        final DesktopGl gl = new DesktopGl(w, h);
        final App app = new App(new Platform() {
            public String load() { return save[0]; }
            public void save(String s) { save[0] = s; }
            public void tick(float s) { }
            public void exit() { }
            public void width(int n) { }
        }, Files.readAllBytes(Paths.get("assets/font.bin")), Files.readAllBytes(Paths.get("assets/moves.txt")));
        app.created(gl);
        app.resized(w, h);
        app.insets(h * (a[3].equals("-1") ? Film.CLEAR : 0.035f), h * 0.012f);
        records(app.sound);
        Thread.sleep(2000);
        app.sound.music = 0;
        app.sound.ambience = 0.3f;
        final double[] t = {0};
        gl.skip = true;
        for (int i = 0; i < 60; i++) { app.frame(1 / 60f, t[0]); t[0] += 1 / 60.0; }
        java.lang.reflect.Method m = App.class.getDeclaredMethod("startLevel", int.class, String.class);
        m.setAccessible(true);
        boolean home = a[3].equals("-1");
        if (!home) m.invoke(app, Integer.parseInt(a[3]), null);
        for (int i = 0; i < 40; i++) { app.frame(1 / 60f, t[0]); t[0] += 1 / 60.0; }
        final Film f = new Film(a[0], w, h, Sound.RATE, new Film.Mixer() { public void render(short[] q, int n) { app.sound.render(q, n); } });
        final byte[] px = new byte[w * h * 4];
        Runnable frame = new Runnable() { public void run() {
            gl.skip = !f.wants();
            app.frame(1 / 60f, t[0]);
            t[0] += 1 / 60.0;
            try { if (!gl.skip) READ.invoke(null, (Object) px); f.frame(px); if (f.done()) { f.close(); System.exit(0); } } catch (Exception e) { throw new RuntimeException(e); }
        } };
        READ = DesktopGl.class.getDeclaredMethod("read", byte[].class);
        READ.setAccessible(true);
        while (home) frame.run();
        Play p = app.play;
        int part = -1, at = 0, was = -1, most = (int) (Float.parseFloat(a[5]) * 60), end = 0;
        while (f.n < most && end < 200) {
            frame.run();
            if (p.state != was) { was = p.state; f.mark("state " + was); }
            if (p.state == Play.DONE || p.state == Play.LOST) end++;
            if (part != p.part) { part = p.part; at = 0; }
            if (p.state == Play.AIM && p.t > 0.75f && at < p.parts[part].way.length) {
                float[] l = find(p, p.parts[part].way[at++], app.world.cam);
                p.cancel();
                // The line drawn at the pace of a hand: quick in the middle, careful at the end.
                p.down(0, l[0], l[1]);
                f.down = true;
                int n = 38;
                for (int i = 0; i <= n; i++) {
                    float u = i / (float) n;
                    u = u * u * (3 - 2 * u);
                    float q = 4 * u * (1 - u) * l[5], dx = l[2] - l[0], dy = l[3] - l[1];
                    f.x = l[0] + dx * u - dy / l[4] * q;
                    f.y = l[1] + dy * u + dx / l[4] * q;
                    p.move(0, f.x, f.y);
                    frame.run();
                }
                for (int i = 0; i < 8; i++) frame.run();
                p.up(0, l[2], l[3]);
                f.down = false;
                f.mark("kick");
            }
        }
        f.close();
        System.exit(0);
    }

    static java.lang.reflect.Method READ;

    /** As Checks.draw: the finger path whose touch matches the wanted one. Start, end, length and bow. */
    static float[] find(Play p, Kick k, Camera c) {
        float[] s = c.project(p.ballX(), p.pre.ballY, p.ballZ());
        float bx = s[0], by = s[1];
        s = c.project(k.tx, k.shot ? k.ty : 0, k.shot ? 0 : k.tz);
        float ex = s[0], ey = s[1], dx = ex - bx, dy = ey - by, len = (float) Math.hypot(dx, dy), bow = 0, lastBow = 0, lastBend = 0;
        for (int tries = 0; tries < 24; tries++) {
            p.cancel();
            p.down(0, bx, by);
            for (int i = 1; i <= 30; i++) { float u = i / 30f, q = 4 * u * (1 - u) * bow; p.move(0, bx + dx * u - dy / len * q, by + dy * u + dx / len * q); }
            p.shape();
            if (p.kick == null) break;
            float got = p.kick.bend, miss = k.bend - got;
            if (Math.abs(miss) < 0.06f) break;
            float next = tries == 0 || Math.abs(got - lastBend) < 0.02f ? bow + Math.signum(miss) * len * 0.05f : bow + miss * (bow - lastBow) / (got - lastBend);
            lastBow = bow; lastBend = got;
            bow = next;
        }
        return new float[]{bx, by, ex, ey, len, bow};
    }
}
