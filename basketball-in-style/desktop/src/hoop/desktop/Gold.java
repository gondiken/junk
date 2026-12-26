package hoop.desktop;

import hoop.M;
import hoop.game.Road;
import hoop.sim.*;

/** Throws from everywhere, let go inside the gold and just outside it: how many go in, and how? */
public final class Gold {
    public static void main(String[] a) {
        Desk.files();
        System.out.println("metres   gold  clean   half a window off   0.05 s off");
        for (float d = .8f; d < 9.6f; d += .5f) {
            int[] in = new int[4], all = new int[4];
            for (int k = 0; k < 3; k++)
                for (int n = 0; n < 60; n++) {
                    float ang = -1.1f + 2.2f * (n % 12) / 11, part = -.95f + 1.9f * (n / 12) / 4f;
                    Match g = new Match(new Court(Road.STOPS[4].court, 0), new Man[]{new Man(0, n % 2)}, new Man[]{new Man(1, 3)}, 99, 0);
                    Man m = g.men[0];
                    m.person = true;
                    g.lesson = true;
                    g.men[1].brain.order = Brain.STILL;
                    float x = M.sin(ang) * d, z = Court.HOOP_Z + M.cos(ang) * d;
                    if (Math.abs(x) > 7.3f || z < .3f) continue;
                    g.stage(0, false, x, z, x > 0 ? -7 : 7, 11);
                    for (int i = 0; i < 60; i++) g.step(1 / 120f);
                    m.press = true;
                    m.hold = true;
                    boolean gone = false, done = false;
                    float when = 9;
                    for (int i = 0; i < 480 && !done; i++) {
                        if (!gone && m.raising()) {
                            float w = g.window(m, g.room(m), m.state == Man.LAYUP), off = k == 0 ? part * w : k == 1 ? Math.signum(part + .01f) * w * 1.5f : Math.signum(part + .01f) * (w + .05f);
                            if (m.t >= m.ideal + off || m.state == Man.DUNK) { m.hold = false; m.letGo = true; gone = true; }
                        }
                        g.step(1 / 120f);
                        for (Event e : g.events) { if (e.what == Event.SCORE) { in[k]++; if (k == 0 && !g.ball.touchedRim && !g.ball.touchedBoard) in[3]++; done = true; } if (e.what == Event.MISS) done = true; }
                        g.events.clear();
                    }
                    all[k]++;
                    if (k == 0 && in[0] < all[0] && a.length > 0) { all[0]--; System.out.printf("  missed from %.1f at angle %.2f, off %.2f, let go %.2f of %.2f, window %.3f, ball %.2f %.2f %.2f why %d%n", d, ang, part, m.let, m.ideal, g.shotWindow, g.ball.x, g.ball.y, g.ball.z, g.shotWhy); }
                }
            System.out.printf("%4.1f   %4d%%  %4d%%   %4d%%   %4d%%%n", d, in[0] * 100 / Math.max(1, all[0]), in[3] * 100 / Math.max(1, all[0]), in[1] * 100 / Math.max(1, all[1]), in[2] * 100 / Math.max(1, all[2]));
        }
    }
}
