package dive.desktop;

import dive.audio.Sound;
import dive.game.*;
import dive.gfx.*;
import dive.sim.*;

/** Dives beside a partner with every strength and start: how near the two come, how the partner goes in, and whether the bonus is true. */
public final class Pair {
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
                for (int i = 0; i < 400 && p.me.state != Dive.UP; i++) {
                    if (p.me.state == Dive.AIR) {
                        ghost.copy(p.me);
                        boolean was = ghost.hold;
                        f.step(0.62f / 60);
                        if (ghost.hold != was) { if (ghost.hold) p.down(200, 400); else p.up(); }
                    }
                    p.step(1 / 60f);
                    near = Math.min(near, p.across() - p.mate.x - p.me.x);
                }
                o.append(String.format("  %.1f near %.1f you %d partner %d %d", q / 5f, near, p.me.entry, p.mate.entry, p.score));
            }
            System.out.println(o);
        }
    }
}
