package gh.game;

import gh.sim.*;

/** How often a stone in the middle survives the rival's last throw, by where the guard lies: Guards tries */
public final class Guards {
    public static void main(String[] a) {
        int n = Integer.parseInt(a[0]);
        float off = a.length > 1 ? Float.parseFloat(a[1]) : 0;
        float[] zs = {0, 8.2f, 9, 9.8f, 10.4f, 11, 11.6f, 12.2f};
        float[] skills = {0.1f, 0.4f, 0.6f, 0.8f, 0.95f};
        for (float gx : new float[]{0, 0.2f}) for (float z : zs) {
            if (z == 0 && gx > 0) continue;
            StringBuilder b = new StringBuilder(String.format("stone x %.1f guard x %.1f z %4.1f:", off, gx, z));
            for (float sk : skills) {
                int ok = 0; float hard = 0;
                Brain.Style y = new Brain.Style(sk, 1, 1);
                Sheet s = new Sheet();
                s.stones.add(new Stone(0, off, 13)); if (z > 0) s.stones.add(new Stone(0, off * z / 13 + gx, z));
                Shot p = new Brain().plan(s, 1, 0, y, 1);
                for (int k = 0; k < n; k++) {
                    Sheet u = new Sheet(); u.copy(s);
                    Shot h = Brain.throwIt(p, sk, k * 37 + 3);
                    u.launch(h, 1, 1); u.settle(); u.clear();
                    if (u.count() > 0) ok++;
                }
                b.append(String.format("  %.2f: %3d%% (reach %.0f)", sk, ok * 100 / n, p.reach));
            }
            System.out.println(b);
        }
    }
}
