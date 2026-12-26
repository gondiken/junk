package bone.game;

import bone.audio.Sound;
import bone.desktop.*;
import bone.sim.*;

/** Hears a whole robot match through the real mixer and looks for cracks, silence and music that drowns the game. */
public final class Listen {
    public static void main(String[] a) {
        Desk.assets();
        DesktopGl gl = new DesktopGl(180, 400);
        gl.skip = true;
        App app = new App(new Pupils.Quiet());
        app.save.coach = false;
        app.robotTime = 0;
        app.created(gl);
        app.resized(180, 400);
        short[] out = new short[Sound.RATE / 60 * 2];
        float low = 1;
        double all = 0;
        long n = 0;
        int hard = 0, jumps = 0, before = 0;
        java.util.TreeSet<Integer> tunes = new java.util.TreeSet<Integer>();
        StringBuilder order = new StringBuilder();
        int was = -1;
        app.open(App.RIVAL, 8);
        app.startMatch();
        Robots.Hand h = null;
        float[] loud = new float[300];
        int most = a.length > 0 ? Integer.parseInt(a[0]) : 240;
        for (int f = 0; f < most * 60; f++) {
            app.robotTime = f / 60f;
            app.frame(1 / 60f);
            if (app.screen == App.MATCH && app.play != null) {
                if (h == null) h = new Robots.Hand(app.play.m, 5, 3);
                if (app.play.swept || app.play.lookingBack()) app.skip(); else h.run(1 / 60f);
            }
            app.sound.render(out, out.length / 2);
            if (app.sound.playing() != was) { was = app.sound.playing(); order.append(' ').append(was).append('@').append(f / 60); tunes.add(was); }
            low = Math.min(low, app.sound.limit);
            for (int i = 0; i < out.length; i += 2) {
                int v = out[i];
                if (Math.abs(v) > 32000) hard++;
                if (Math.abs(v - before) > 24000) jumps++;
                before = v;
                all += v * (double) v;
                n++;
            }
        }
        System.out.printf("loudness %.1f dB, pressed down at most to %.2f, samples at the top %d, jumps %d, tunes%s, page %d%n", 10 * Math.log10(all / n / 32767 / 32767), low, hard, jumps, order, app.screen);
        // Every tune alone.
        for (int k = 0; k < 3; k++) for (int t = 0; t < 3; t++) {
            Sound s = new Sound();
            s.music(k);
            s.lively(1);
            for (int i = 0; i < t; i++) s.another();
            double e = 0;
            int top = 0;
            for (int f = 0; f < 60 * 20; f++) {
                s.render(out, out.length / 2);
                if (f > 300) for (short v : out) { e += v * (double) v; top = Math.max(top, Math.abs(v)); }
            }
            System.out.printf("tune %d: %.1f dB, peak %d%n", s.playing(), 10 * Math.log10(e / (900.0 * out.length) / 32767 / 32767), top);
        }
    }
}
