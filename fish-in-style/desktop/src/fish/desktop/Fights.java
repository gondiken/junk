package fish.desktop;

import fish.game.Journey;
import fish.sim.*;

/** How lively fights are: Fights FROM TO [WIDTH] counts leaps, time at the surface and how long a hooked fish hardly moves. */
public final class Fights {
    private Fights() { }

    public static void main(String[] a) {
        float width = a.length > 2 ? Float.parseFloat(a[2]) : 6.8f;
        for (int w = Integer.parseInt(a[0]); w <= Integer.parseInt(a[1]); w++) for (int type : new int[]{Robot.NOVICE, Robot.GOOD, Robot.CLUMSY}) {
            int leaps = 0, fights = 0, frames = 0, top = 0, longest = 0;
            for (int seed = 0; seed < 8; seed++) {
                Pond p = new Pond(Journey.water(w - 1, 0), width);
                float[] g = Season.gear(w - 1);
                p.you.power = g[0];
                p.you.line = g[1];
                Rival v = p.tackle.length > 1 ? new Rival(p.tackle[1], p.water.rival, p.W) : null;
                Robot r = new Robot(type, seed);
                boolean air = false, on = false;
                float x = 0, y = 0;
                int since = 0;
                while (p.over == 0 && p.time < 400) {
                    r.play(p, 1 / 60f);
                    if (v != null) v.play(p, 1 / 60f);
                    p.step(1 / 60f);
                    p.events = 0;
                    Fish f = p.you.state == Tackle.FIGHT ? p.you.fish : null;
                    if (f == null) { on = false; continue; }
                    if (!on) { on = true; fights++; x = f.x; y = f.y; since = 0; }
                    if (f.airborne && !air) leaps++;
                    air = f.airborne;
                    frames++;
                    if (f.y < 0.8f) top++;
                    since++;
                    if (U.len(f.x - x, f.y - y) > 0.5f) { x = f.x; y = f.y; since = 0; }
                    longest = Math.max(longest, since);
                }
            }
            System.out.printf("water %d player %d: %d fights, %d leaps, %.1f s each, %d%% at the surface, still for %.1f s at most%n", w, type, fights, leaps, frames / 60f / Math.max(1, fights), 100 * top / Math.max(1, frames), longest / 60f);
        }
    }
}
