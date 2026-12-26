package dive.desktop;

import dive.game.Level;
import dive.sim.*;

/** Leaps in every level from every start with every strength and curl, and measures how far any joint goes into the rock or the platform. */
public final class Clip {
    /** How far the joints are behind the edge and below it, near the top; 0 when clear. */
    static float in(Dive d, float edge) {
        float worst = 0;
        for (int j = 0; j < Body.J; j++) {
            float x = Pair.at(d, j, 0), y = Pair.at(d, j, 1);
            if (y > d.spot.high - 2.5f) worst = Math.max(worst, Math.min(edge - x, d.spot.high - y));
        }
        return worst;
    }

    public static void main(String[] a) {
        float most = 0;
        for (int l = 0; l < Level.COUNT; l++) {
            Spot s = Level.of(l).spot;
            // A mast swings away; a plank bends and is another shape.
            if (s.swing > 0 || s.plank) continue;
            for (int start = 0; start < 3; start++) {
                if ((s.starts >> start & 1) == 0) continue;
                for (int q = 0; q <= 5; q++) for (int h = 0; h < 6; h++) {
                    Dive d = new Dive(s);
                    d.begin(start);
                    d.press();
                    while (d.power < q / 5f * 0.98f - 0.02f || d.t < 0.05f) d.step(1 / 120f);
                    d.release();
                    float worst = 0;
                    for (float t = 0; d.state == Dive.AIR; t += 1 / 120f) {
                        if (t > h * 0.1f + 0.05f) d.press();
                        if (t > h * 0.1f + 0.6f) d.release();
                        d.step(1 / 120f);
                        worst = Math.max(worst, in(d, 0));
                    }
                    most = Math.max(most, worst);
                    if (worst > 0.15f) System.out.printf("dive %d start %d power %.1f curl %d: %.2f m into the rock%n", l + 1, start, q / 5f, h, worst);
                }
            }
        }
        System.out.printf("Clip: at most %.2f m%n", most);
    }
}
