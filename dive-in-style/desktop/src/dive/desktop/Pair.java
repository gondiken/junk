package dive.desktop;

import dive.audio.Sound;
import dive.game.*;
import dive.gfx.*;
import dive.sim.*;

/** Dives beside a partner with every strength and start: how near the two come, how the partner goes in, and whether the bonus is true. */
public final class Pair {
    /** The least room between any two joints, one of each. */
    static float gap(Play p) {
        float least = 9;
        for (int i = 0; i < Body.J; i++) for (int j = 0; j < Body.J; j++) {
            float dx = at(p.me, i, 0) - (p.across() - at(p.mate, j, 0)), dy = at(p.me, i, 1) - at(p.mate, j, 1);
            least = Math.min(least, (float) Math.sqrt(dx * dx + dy * dy));
        }
        return least;
    }

    static float at(Dive d, int j, int way) {
        float c = (float) Math.cos(d.roll), s = (float) Math.sin(d.roll), bx = (d.body.x[j] - d.body.cx) * (float) Math.cos(d.yaw), by = d.body.y[j] - d.body.cy;
        return way == 0 ? d.x + bx * c + by * s : d.y - bx * s + by * c;
    }

    public static void main(String[] a) {
        for (int level : new int[]{25, 27, 36}) for (int start = 0; start < 3; start++) {
            StringBuilder o = new StringBuilder("dive " + (level + 1) + " start " + start + ":");
            for (int q = 1; q <= 5; q++) {
                Play p = new Play(Season.nogl, new Pen(Season.nogl), new Sound(), new Desk(null), new Save());
                p.size(432, 936);
                p.begin(level);
                while (p.me.t < 0.5f) p.step(1 / 60f);
                p.me.begin(start);
                p.mate.begin(start);
                p.down(200, 400);
                while (p.me.power < q / 5f - 0.03f) p.step(1 / 60f);
                p.up();
                Dive ghost = new Dive(p.spot);
                Pilot f = new Pilot(ghost);
                f.want = p.spot.partner - (start == Spot.HANDS ? 1 : 0);
                float near = 9;
                for (int i = 0; i < 500 && !(p.me.state == Dive.UP && p.me.t > 0.9f); i++) {
                    if (p.me.state == Dive.AIR) {
                        ghost.copy(p.me);
                        boolean was = ghost.hold;
                        f.step(0.62f / 60);
                        if (ghost.hold != was) { if (ghost.hold) p.down(200, 400); else p.up(); }
                    }
                    p.step(1 / 60f);
                    near = Math.min(near, gap(p));
                }
                o.append(String.format("  %.1f near %.1f you %d partner %d %d", q / 5f, near, p.me.entry, p.mate.entry, p.score));
            }
            System.out.println(o);
        }
    }
}
