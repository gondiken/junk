package fish.desktop;

import fish.game.*;
import fish.sim.*;

/** Prints what happens in one try: Trace water robot seed seconds */
public final class Trace {
    static final String[] EV = {"splash", "nibble", "bite", "hook", "miss", "SNAP", "slip", "leap", "fall", "LAND", "startle", "run", "throw", "tangle", "STOLEN", "WIN", "LOSE", "notice", "plop", "SNIP", "tired", "sting", "TURN", "missed"};

    public static void main(String[] a) {
        int water = Integer.parseInt(a[0]) - 1, type = Integer.parseInt(a[1]), seed = Integer.parseInt(a[2]);
        Pond p = new Pond(Journey.water(water, 0), 6.8f);
        float[] g = Season.gear(water);
        p.you.power = g[0];
        p.you.line = g[1];
        Rival v = p.tackle.length > 1 ? new Rival(p.tackle[1], p.water.rival, p.W) : null;
        Robot r = type < 0 ? null : new Robot(type, seed);
        float late = (seed * 0.37f) % 2;
        for (Fish f : p.fish) System.out.printf("%d %s %.1f at %.1f %.1f%n", f.id, f.kind.name, f.size(), f.x, f.y);
        while (p.over == 0 && p.time < Float.parseFloat(a[3])) {
            if (r != null && p.time > late) r.play(p, 1 / 60f);
            if (v != null) v.play(p, 1 / 60f);
            p.step(1 / 60f);
            for (int i = 0; i < p.events; i++) {
                if (p.event[i] == Pond.RUN) continue;
                Tackle t = p.tackle[p.eventWho[i]];
                System.out.printf("%6.2f %d %-7s %.1f %.1f  lure %d at %.1f %.1f %s v%.2f strain %.2f streak %d why %d hooks %d%n", p.time, p.eventWho[i], EV[p.event[i]], p.eventX[i], p.eventY[i], t.lure, t.x, t.y,
                    t.fish == null ? "-" : t.fish.kind.name + t.fish.id, t.fish == null ? 0 : t.fish.vigour, t.strain, t.streak, t.why, t.lures);
            }
            p.events = 0;
            if (a.length > 4 && p.time % 5 < 1 / 60f) for (Tackle t : p.tackle) System.out.printf("%6.1f %d state %d for %.1f side %.1f tip %.1f %.1f pull %.2f %.2f hooks %d %s%n", p.time, t.who, t.state, t.t, t.side, t.tipX, t.tipY, t.px, t.py, t.lures, t.fish == null ? "-" : t.fish.kind.name + " at " + t.fish.x + " " + t.fish.y + " strength " + t.fish.vigour + " roll " + t.fish.pitch);
        }
    }
}
