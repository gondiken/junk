package kickabout.test;

import java.nio.file.*;
import kickabout.*;
import kickabout.data.*;
import kickabout.gfx.*;
import kickabout.sim.*;

/** Quick stills of the 3D world. */
public final class Look3D {
    public static void main(String[] a) throws Exception {
        final String out = a[0];
        DeskGl gl = new DeskGl(1200, 540, 4);
        Font f = new Font(gl, new Desk(null));
        World w = new World(gl, f);
        for (int g = 0; g < 6; g++) {
            if (a.length > 1 && a[1].indexOf('0' + g) < 0) continue;
            MatchConfig c = new MatchConfig();
            c.home = Clubs.clubs().get(g * 3); c.away = Clubs.clubs().get(g * 3 + 1); c.human = -1; c.seed = g + 2; c.level = 3;
            Match m = new Match(c);
            for (int i = 0; i < 120 * 9; i++) { m.step(null); }
            m.events.clear();
            w.setMatch(m, g);
            Scene s = new Scene();
            w.cam.cut();
            for (int i = 0; i < 40; i++) {
                m.step(null); m.step(null); s.capture(m);
                w.cam.follow(m.ball.x, m.ball.z, 0, 1200f / 540, 1 / 60f);
                if (i < 39) { w.draw(s, null, 1 / 60f, 1200f / 540); }
            }
            gl.clear(0, 0, 0);
            World.Markers k = new World.Markers(); k.controlled = 9; k.aim = true; k.aimX = 1; k.aimZ = 0.3f; k.target = 10;
            w.draw(s, k, 1 / 60f, 1200f / 540);
            gl.check("draw");
            gl.save(out + "/w" + g + ".png");
            for (int v = 0; v < 3; v++) {
                w.cam.cut();
                if (v == 0) w.cam.menu(g * 20, 1 / 60f);
                else if (v == 1) { Player p = m.teams[0].p[9]; w.cam.hero(p.x, p.z, 0, 1 / 60f); }
                else w.cam.penalty(1, 1 / 60f);
                gl.clear(0, 0, 0); w.draw(s, null, 1 / 60f, 1200f / 540); gl.save(out + "/w" + g + "v" + v + ".png");
            }
            System.out.println("stadium " + g + " tris " + w.stadiumTriangles() + " draws " + w.drawCalls);
        }
    }
}
