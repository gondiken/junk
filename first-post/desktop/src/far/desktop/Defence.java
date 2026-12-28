package far.desktop;

import far.sim.*;
import java.util.*;

/**
 * Whether attackers near goal play on at once and defenders do what defenders do. The numbers beside ours come from two real matches
 * (github.com/metrica-sports/sample-data, measured by art/play/touches.py). Nothing here asks the rules why: it only looks at who
 * touched the ball, when and where, and at who stood where.
 * Usage: Defence part of [times]
 */
final class Defence {
    private static final String[] WHERE = {"under 18 m from goal, rival under 2 m", "under 18 m, rival 2 to 4 m", "under 18 m, nobody within 4 m", "18 to 30 m, rival under 2 m", "18 to 30 m, rival 2 to 4 m", "18 to 30 m, nobody within 4 m"};
    /** How many in a hundred real players had passed or shot within 0.4 seconds of getting the ball. */
    private static final int[] REAL = {93, 82, 100, 64, 35, 28};

    private static float half(List<Float> l) { if (l.isEmpty()) return Float.NaN; Collections.sort(l); return l.get(l.size() / 2); }
    private static double goal(Act c) { return Math.hypot(c.x, c.z); }

    public static void main(String[] a) throws Exception {
        int part = Integer.parseInt(a[0]), parts = Integer.parseInt(a[1]), times = a.length > 2 ? Integer.parseInt(a[2]) : 6;
        List<Move> all = Bones.moves();
        int[] got = new int[6], once = new int[6];
        int away = 0, gifts = 0;
        List<Float> free = new ArrayList<Float>(), far = new ArrayList<Float>();
        for (int n = part; n < all.size() * times; n += parts) {
            Reel r = Bones.attack(all, n, null);
            Man[] men = r.field.men;
            int end = r.over >= 0 ? r.over : r.n;
            // Everybody who really touched the ball, in order.
            List<Act> t = new ArrayList<Act>();
            for (Act c : r.acts) if (c.man >= 0 && c.kind != Act.DIVE && c.at >= 0 && c.at < r.n && c.off > c.at && Math.hypot(c.x - r.ball(c.at, 0), c.z - r.ball(c.at, 2)) < 0.6 && turned(r, c.at)) t.add(c);
            Collections.sort(t, new Comparator<Act>() { public int compare(Act x, Act y) { return x.at - y.at; } });
            for (int j = 1; j < t.size(); j++) {
                Act c = t.get(j), p = t.get(j - 1);
                if (men[c.man].ours && p.man != c.man && c.at <= end && goal(c) < 30) {
                    double near = 99;
                    for (int k = 0; k < men.length; k++) if (!men[k].ours && !men[k].keeper) near = Math.min(near, Math.hypot(r.who[k].x(c.at) - c.x, r.who[k].z(c.at) - c.z));
                    int q = (goal(c) < 18 ? 0 : 3) + (near < 2 ? 0 : near < 4 ? 1 : 2);
                    Act k = null;
                    for (int i = j; i < t.size() && t.get(i).man == c.man && k == null; i++) if (t.get(i).kind == Act.KICK || t.get(i).kind == Act.HEAD) k = t.get(i);
                    if (k != null) { got[q]++; if (k.at - c.at < 24) once[q]++; }
                }
                // What a rival did with the ball in front of their own goal, by who has it next.
                if (!men[p.man].ours && !men[p.man].keeper && goal(p) < 25) {
                    away++;
                    if (men[c.man].ours) { float l = (float) Math.hypot(c.x - p.x, c.z - p.z); far.add(l); if (l < 5) gifts++; }
                }
            }
            if (r.field.dead) continue;
            // How near the nearest rival is to each of ours in front of goal, the one with the ball aside.
            for (int i = 0; i < end; i += 12) for (int k = 0; k < men.length; k++) if (men[k].ours) {
                float x = r.who[k].x(i), z = r.who[k].z(i), d = 99;
                if (Math.hypot(x, z) > 20 || Math.hypot(x - r.ball(i, 0), z - r.ball(i, 2)) < 4 || Math.hypot(r.ball(i, 0), r.ball(i, 2)) > 20) continue;
                for (int o = 0; o < men.length; o++) if (!men[o].ours && !men[o].keeper) d = Math.min(d, (float) Math.hypot(r.who[o].x(i) - x, r.who[o].z(i) - z));
                free.add(d);
            }
        }
        for (int i = 0; i < 6; i++) System.out.printf("%s: %d%% of %d played on at once; real %d%%%n", WHERE[i], got[i] == 0 ? 0 : 100 * once[i] / got[i], got[i], REAL[i]);
        System.out.printf("rivals' touches near their goal: %d, straight to one of ours within 5 m: %d; when ours get it back, half the time over %.1f m away%n", away, gifts, half(far));
        System.out.printf("nearest rival to each of ours in front of goal: half the time under %.1f m; real 2.4%n", half(free));
        int near = got[0] + got[1] + got[2], fast = once[0] + once[1] + once[2];
        boolean ok = fast > near * 0.75f && gifts < away * 0.10f && half(free) < 3.0f;
        System.out.println(ok ? "defence: OK" : "defence: not as in football");
        if (!ok) System.exit(1);
    }

    /** Whether the ball really changed its way about then: a leg stuck out in vain is no touch. */
    private static boolean turned(Reel r, int at) {
        int b = Math.max(3, Math.min(at, r.n - 4));
        double ax = r.ball(b, 0) - r.ball(b - 3, 0), ay = r.ball(b, 1) - r.ball(b - 3, 1), az = r.ball(b, 2) - r.ball(b - 3, 2), cx = r.ball(b + 3, 0) - r.ball(b, 0), cy = r.ball(b + 3, 1) - r.ball(b, 1), cz = r.ball(b + 3, 2) - r.ball(b, 2);
        return Math.hypot(Math.hypot(cx - ax, cz - az), cy - ay) > 0.04;
    }
}
