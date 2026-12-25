package dive.desktop;

import dive.sim.*;

/** Leaps from every start with every strength and hold, and measures how far any joint goes into the rock or the platform. */
public final class Clip {
    public static void main(String[] a) {
        for (int start = 0; start < 3; start++) for (int plank = 0; plank < 2; plank++) {
            StringBuilder o = new StringBuilder("start " + start + (plank == 1 ? " plank" : "") + ":");
            for (int q = 0; q <= 5; q++) {
                float worst = 0, when = 0;
                for (int h = 0; h < 6; h++) {
                    Spot s = new Spot();
                    s.high = 6;
                    s.plank = plank == 1;
                    Dive d = new Dive(s);
                    d.begin(start);
                    d.press();
                    while (d.power < q / 5f * 0.98f - 0.02f || d.t < 0.05f) d.step(1 / 120f);
                    d.release();
                    float t = 0;
                    while (d.state == Dive.AIR) {
                        t += 1 / 120f;
                        if (t > h * 0.1f + 0.05f) d.press();
                        if (t > h * 0.1f + 0.6f) d.release();
                        d.step(1 / 120f);
                        float c = (float) Math.cos(d.roll), k = (float) Math.sin(d.roll), f = (float) Math.cos(d.yaw);
                        for (int j = 0; j < Body.J; j++) {
                            float bx = (d.body.x[j] - d.body.cx) * f, by = d.body.y[j] - d.body.cy, x = d.x + bx * c + by * k, y = d.y - bx * k + by * c;
                            float in = Math.min(-x, s.high - y);
                            if (y > s.high - 2.5f && in > worst) { worst = in; when = t; }
                        }
                    }
                }
                o.append(String.format("  %.1f %.2f m (%.2f s)", q / 5f, worst, when));
            }
            System.out.println(o);
        }
    }
}
