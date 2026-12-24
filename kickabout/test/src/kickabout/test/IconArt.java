package kickabout.test;

import kickabout.*;
import kickabout.data.*;
import kickabout.gfx.*;
import kickabout.sim.*;

/** Renders the figure on the app icon with the game's own renderer, over black and over white so make_icon.py can cut it out. */
public final class IconArt {
    /** The kick, then the ball alone for the logo: kick time, eye x y z, target x y z, field of view, ball x y z, heading, hair. */
    static final float[][] VIEWS = {
        {0.05f, 0.35f, 0.60f, 2.4f, 0.12f, 0.85f, 0, 0.78f, 0.33f, 0.60f, 1.14f, 0.1f, 1},
        {0, 0, 0.2f, 1.5f, 0, 0.2f, 0, 0.35f, 0, 0.2f, 0, 0, 0},
    };

    public static void main(String[] a) throws Exception {
        int n = Integer.parseInt(a[1]);
        DeskGl gl = new DeskGl(n, n, 4);
        World w = new World(gl, new Font(gl, new Desk(null)));
        MatchConfig c = new MatchConfig();
        c.home = Clubs.clubs().get(1).copy(); c.away = Clubs.clubs().get(2); c.human = -1; c.seed = 4;
        c.home.shirt = 0xF2503B; c.home.shirt2 = 0xFFF4E0; c.home.pattern = 0; c.home.shorts = 0xFFF4E0; c.home.socks = 0xF2503B;
        w.setMatch(new Match(c), 0);
        w.bare = true;
        for (int v = 0; v < VIEWS.length; v++) {
            float[] k = VIEWS[v];
            c.home.squad.get(9).hair = (int) k[12];
            w.setMatch(new Match(c), 0);
            Scene s = new Scene();
            for (int i = 0; i < 40; i++) {
                s.pose(Scene.STAND, 9, new int[0], 1, 1);
                int o = 9 * Scene.F;
                if (v == 1) s.fig[o + Scene.FL] = 1;
                s.fig[o + Scene.STATE] = Player.KICK; s.fig[o + Scene.T] = k[0]; s.fig[o + Scene.POW] = 0.8f; s.fig[o + Scene.H] += k[11];
                s.bx = k[8]; s.by = k[9]; s.bz = k[10];
                w.cam.fixed(k[1], k[2], k[3], k[4], k[5], k[6], k[7]);
                float g = i == 39 ? 1 : 0;
                gl.clear(g, g, g);
                w.draw(s, null, 1 / 60f, 1);
                if (i >= 38) gl.save(a[0] + "/icon" + v + (i == 38 ? "_black" : "_white") + ".png");
            }
        }
    }
}
