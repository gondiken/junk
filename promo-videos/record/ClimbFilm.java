package umber.desktop;

import promo.Film;
import umber.audio.Sound;
import umber.game.*;

/** Climb in Style: a steady finger climbs one route. ClimbFilm out w h place climb seed miss save(; for new lines) from to [after] ; or ClimbFilm bed out place secs */
public final class ClimbFilm {
    /** Notes with a clear licence in place of the harp, guitar and cello, and no birds or water, whose origin is not certain. */
    static void clear(Sound s) throws Exception {
        s.load(java.nio.file.Files.readAllBytes(java.nio.file.Paths.get("assets/sounds.bin")));
        short[][] d = (short[][]) Film.get(s, "data");
        int[] rate = (int[]) Film.get(s, "rate"), note = (int[]) Film.get(s, "note");
        float[] even = (float[]) Film.get(s, "even");
        short[] harp = Film.note("harp.raw"), nylon = Film.note("nylon_guitar.raw");
        for (int i = 10; i < 30; i++) {
            boolean h = i < 17;
            d[i] = i >= 24 ? new short[64000] : h ? harp : nylon;
            rate[i] = 32000;
            note[i] = i >= 24 ? note[i] : h ? 72 : 57;
            double sum = 0;
            for (int k = 0; k < 24000; k++) sum += d[i][k] * (double) d[i][k];
            even[i] = sum == 0 ? 0 : (float) Math.min(4, 0.17 * 32768 / Math.sqrt(sum / 24000));
        }
        for (int i = 30; i < d.length; i++) d[i] = new short[192000];
    }

    public static void main(String[] a) throws Exception {
        if (a[0].equals("bed")) {
            final Sound s = new Sound();
            clear(s);
            final int p = Integer.parseInt(a[2]);
            // From the second verse on, where the guitar sings.
            Film.bed(a[1], Float.parseFloat(a[3]), Sound.RATE, new Film.Mixer() { public void render(short[] o, int n) { s.place(p, 0.8f, true); s.render(o, n); } });
            return;
        }
        final int w = Integer.parseInt(a[1]), h = Integer.parseInt(a[2]), from = Integer.parseInt(a[8]), to = Integer.parseInt(a[9]);
        final Tour o = new Tour(w, h, a[7].equals("-") ? null : a[7].replace(';', '\n'));
        final Sound s = o.app.sound;
        clear(s);
        s.music = false;
        final Film f = new Film(a[0], w, h, Sound.RATE, new Film.Mixer() { public void render(short[] q, int n) { s.render(q, n); } });
        final byte[] px = new byte[w * h * 4];
        final int[] n = {0};
        final short[] idle = new short[1600];
        // The test finger draws every step; this stands between and lets only the wanted ones through.
        o.app.created((umber.gfx.Gl) java.lang.reflect.Proxy.newProxyInstance(ClimbFilm.class.getClassLoader(), new Class<?>[]{umber.gfx.Gl.class}, new java.lang.reflect.InvocationHandler() {
            boolean screen = true;
            public Object invoke(Object self, java.lang.reflect.Method m, Object[] q) throws Throwable {
                String s = m.getName();
                if (s.equals("into")) screen = (Integer) q[0] < 0;
                if (screen && (s.equals("quads") || s.equals("clear")) && !(n[0] + 1 >= from && f.wants())) return null;
                return m.invoke(o.gl, q);
            }
        }));
        o.app.tilt(0.05f, 0.04f);
        Finger.watch = new Runnable() { public void run() {
            n[0]++;
            if (n[0] < from || n[0] > to) { s.render(idle, 800); return; }
            Object p = Film.get(o.app, "play");
            if (p != null && Hand.climbing(o.app)) {
                f.down = (Integer) Film.get(p, "finger") >= 0;
                if (f.down) { f.x = ((Float) Film.get(p, "sx") + 1) / 2 * w; f.y = (1 - (Float) Film.get(p, "sy")) / 2 * h; }
                if (Hand.topped(o.app) >= 0) o.app.insets(h * Film.CLEAR, 0);
                if (Hand.topped(o.app) >= 0 && Hand.topped(o.app) < 1 / 50f) f.mark("top");
            } else f.down = false;
            try { if (f.wants()) DesktopGl.read(px); f.frame(px); if (f.done()) { f.close(); System.exit(0); } } catch (Exception e) { throw new RuntimeException(e); }
        } };
        Finger.most = to;
        Finger.climb(o, Integer.parseInt(a[3]), Integer.parseInt(a[4]), Long.parseLong(a[5]), Float.parseFloat(a[6]), new java.util.ArrayList<java.awt.image.BufferedImage>(), 1 << 29, 1, 0);
        f.close();
        System.exit(0);
    }
}
