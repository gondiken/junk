package hoop.desktop;

import hoop.M;
import hoop.game.*;
import hoop.sim.*;

/** Plays the real game with two thumbs on the glass and films it: Hands dir stop kind seed from seconds every(s) [save]. From -1 films from the moment the result shows. Kind as in Pupils; -1 leaves the glass alone. */
public final class Hands {
    final App app;
    final float u, wide;
    Pupils.Hand hand;
    boolean stick, pad;

    Hands(App app, int kind, int seed, float u, float wide) { this.app = app; this.u = u; this.wide = wide; if (kind >= 0) hand = new Pupils.Hand(kind, seed); }

    void frame() {
        Play p = app.play;
        if (hand != null && p != null && (app.at == App.PLAY || app.at == App.LESSON)) {
            Man m = p.me;
            float mx = m.mx, mz = m.mz;
            m.mx = m.mz = 0;
            m.press = m.letGo = m.steal = m.pass = false;
            hand.step(p.g, m, 1 / 60f);
            float ox = 30 * u, oy = 72 * u + top;
            boolean go = M.len(m.mx, m.mz) > .1f;
            if (go && !stick) { app.touch(App.DOWN, 1, ox, oy); stick = true; }
            if (stick) app.touch(App.MOVE, 1, ox + m.mx * 8 * u, oy + m.mz * 8 * u);
            if (!go && stick) { app.touch(App.UP, 1, 0, 0); stick = false; }
            if (m.press && !pad) { app.touch(App.DOWN, 2, (wide - 19) * u, 76 * u + 1.8f * top); pad = true; }
            if (pad && !hand.down) { app.touch(App.UP, 2, 0, 0); pad = false; }
            if (m.steal || m.pass) { app.touch(App.DOWN, 3, (wide - 44) * u, 86 * u + 1.8f * top); app.touch(App.UP, 3, 0, 0); }
            m.mx = mx; m.mz = mz;
            m.press = m.letGo = m.steal = m.pass = false;
            if (!hand.down && p.g.phase != Match.LIVE && pad) { app.touch(App.UP, 2, 0, 0); pad = false; }
        } else { if (pad) app.touch(App.UP, 2, 0, 0); if (stick) app.touch(App.UP, 1, 0, 0); pad = stick = false; }
        app.frame(1 / 60f);
    }

    static String upTo(int stop) { StringBuilder b = new StringBuilder("stars="); for (int i = 0; i < 36; i++) b.append(i > 0 ? "," : "").append(i < stop - 1 ? i % 3 == 0 ? 7 : 1 : 0); return b + "\nyou=3,0,0,7,-1,9,0\ntaught=1,1,1,1,1,1,1,1,1,1\nset=1,1,1\n"; }

    public static void main(String[] a) {
        int W = Integer.getInteger("w", 1600), H = Integer.getInteger("h", 720), stop = Integer.parseInt(a[1]);
        Tour.text = stop > 0 ? upTo(stop) : null;
        DesktopGl gl = new DesktopGl(W, H);
        App app = Tour.app(gl, W, H);
        float u = Math.min(H / 100f, W / 196f), wide = W / u;
        top = (H / u - 100) / 2 * u;
        Hands h = new Hands(app, Integer.parseInt(a[2]), Integer.parseInt(a[3]), u, wide);
        gl.skip = true;
        for (int i = 0; i < 20; i++) app.frame(1 / 60f);
        if (stop > 0) { tap(app, (wide - 43) * u, 34 * u); for (int i = 0; i < 25; i++) app.frame(1 / 60f); tap(app, (wide - 32) * u, 87 * u); }
        else { int n = -stop; tap(app, (wide - 43) * u, 34 * u); }
        float from = Float.parseFloat(a[4]), end = from + Float.parseFloat(a[5]), every = Float.parseFloat(a[6]), next = from;
        int n = 0;
        if (from < 0) { for (int i = 0; i < 60 * 900 && app.at != App.RESULT; i++) h.frame(); next = 0; end = Float.parseFloat(a[5]); }
        for (float t = 0; t < end; t += 1 / 60f) {
            boolean shot = t >= next;
            gl.skip = !shot;
            h.frame();
            if (shot) { next += every; Desk.save(gl.image(), String.format("%s/%04d.jpg", a[0], n++)); }
            if (app.at == App.RESULT) { from = Math.min(from, t); }
        }
        System.out.println(n + " pictures, page " + app.at + (app.play != null ? " score " + app.play.g.score[0] + ":" + app.play.g.score[1] : ""));
    }

    /** Space above the pages on squarer screens, in pixels. */
    static float top;

    static void tap(App app, float x, float y) {
        y += top;
        app.touch(App.DOWN, 0, x, y); app.frame(1 / 60f); app.touch(App.UP, 0, x, y); app.frame(1 / 60f); }
}
