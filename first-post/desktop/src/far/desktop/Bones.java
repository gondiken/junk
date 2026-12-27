package far.desktop;

import far.game.Moves;
import far.gfx.*;
import far.sim.*;
import java.nio.file.*;
import java.util.*;

/**
 * Plays attacks the way all sorts of people would, good balls and bad ones, and looks at everybody as they are drawn, with the physics:
 * whether every joint stays within what a body can do, and whether whatever changes the way of the ball is really touched by somebody.
 * Counts a fault once however long it lasts. Usage: Bones part of times [list]
 */
final class Bones {
    static final int[] faults = new int[Limits.KINDS];
    static final float[] worst = new float[Limits.KINDS];
    static final Map<String, Integer> where = new TreeMap<String, Integer>();
    static final Map<String, float[]> touches = new TreeMap<String, float[]>();
    static final int PER = Integer.getInteger("per", 4);
    static long steps;
    static int through;
    static float deepest;
    static int attacks, ghosts;
    static People people;
    static final long[][] seen = new long[2][3];
    static final Map<String, float[]> unlike = new TreeMap<String, float[]>();
    static int list;

    /** Something somebody would do from here: a shot, or a ball to a team-mate, more or less well aimed. */
    static Kick any(Field f, Random r) {
        Field pre = f.ready();
        float d = (float) Math.hypot(pre.ballX, pre.ballZ);
        Kick k;
        if (d < 32 && r.nextFloat() < 0.45f) k = new Kick((r.nextFloat() * 2 - 1) * 4.3f, 0.12f + r.nextFloat() * 2.6f, 0, (float) r.nextGaussian() * 0.6f, false, true).snap();
        else {
            List<Man> to = new ArrayList<Man>();
            for (int j = 0; j < f.men.length; j++) if (f.men[j].ours && j != f.holder) to.add(f.men[j]);
            if (to.isEmpty()) return new Kick(0, 1, 0, 0, false, true).snap();
            Man m = to.get(r.nextInt(to.size()));
            float lead = r.nextFloat() * 1.4f;
            k = new Kick(m.x + m.vx * lead + (float) r.nextGaussian() * 0.9f, 0, Math.max(1, m.z + m.vz * lead + (float) r.nextGaussian() * 0.9f), (float) r.nextGaussian() * 0.5f, false, false).snap();
        }
        if (r.nextFloat() < 0.35f) { k.lift = true; } else pre.choose(k);
        return k;
    }

    static List<Move> moves() throws Exception {
        Moves m = new Moves(Files.readAllBytes(Paths.get("assets/moves.txt")));
        List<Move> all = new ArrayList<Move>();
        for (Move[] s : m.story) all.addAll(Arrays.asList(s));
        for (List<Move> e : m.extra) all.addAll(e);
        return all;
    }

    /** One attack played by somebody, always the same for the same number. */
    static Reel attack(List<Move> all, int n, StringBuilder way) {
        Random r = new Random(n * 7919L + 5);
        Reel q = new Reel();
        q.open(all.get(n % all.size()), Boots.PLAIN);
        for (int t = 0; t < 5 && q.over < 0; t++) { Kick k = any(q.field, r); if (way != null) way.append(k).append(' '); q.strike(k); }
        if (q.over >= 0) q.after(q.n + 260);
        return q;
    }

    public static void main(String[] a) throws Exception {
        int part = Integer.parseInt(a[0]), of = Integer.parseInt(a[1]), times = Integer.parseInt(a[2]);
        list = a.length > 3 ? Integer.parseInt(a[3]) : 0;
        people = new People();
        List<Move> all = moves();
        for (int n = part; n < all.size() * times; n += of) {
            StringBuilder way = new StringBuilder();
            Reel q = attack(all, n, way);
            attacks++;
            look(q, "attack " + n + " move " + n % all.size() + " way " + way);
        }
        System.out.println(attacks + " attacks, " + steps + " bodies' steps");
        for (int i = 0; i < Limits.KINDS; i++) System.out.printf("%s: %d, worst by %.0f%n", Limits.NAMES[i], faults[i], worst[i]);
        System.out.printf("a limb in the body: %d, worst by %.0f%n", through, deepest);
        System.out.println("balls played by nobody: " + ghosts);
        for (Map.Entry<String, Integer> e : where.entrySet()) if (e.getValue() > 1) System.out.println("  " + e.getKey() + ": " + e.getValue());
        for (Map.Entry<String, float[]> e : touches.entrySet()) { float[] v = e.getValue(); System.out.printf("  %s: %.0f touches, %.0f more than 15 cm away, worst %.2f m%n", e.getKey(), v[0], v[1], v[2]); }
        System.out.println("thighs wrung, in tens of degrees: " + java.util.Arrays.toString(wring));
        for (int k = 0; k < 2; k++) System.out.printf("%s held as nobody does: %.3f%% of the time, %.3f%% badly%n", k == 0 ? "legs" : "arms", 100f * seen[k][1] / seen[k][0], 100f * seen[k][2] / seen[k][0]);
        for (Map.Entry<String, float[]> e : unlike.entrySet()) if (e.getValue()[0] > 8) System.out.printf("  UNLIKE %.0f, badly %.0f, worst %.2f: %s%n", e.getValue()[0], e.getValue()[1], e.getValue()[2], e.getKey());
        // Once in a few hundred attacks somebody lands awkwardly for a step or two; anything more is a fault.
        int bad = 0;
        for (int i = 0; i < Limits.KINDS; i++) bad += faults[i];
        boolean ok = bad <= 2 + attacks / 100 && ghosts <= 3 + attacks / 10 && through <= 20 + attacks;
        // Real people themselves are outside their own habits now and then, but hardly ever by much.
        for (long[] s : seen) ok &= s[1] <= s[0] * 0.008 && s[2] <= s[0] * 0.0006;
        System.out.println(ok ? "bodies: OK" : "bodies: not as people move");
        if (!ok) System.exit(1);
    }

    private static final boolean dbg = System.getProperty("dbg") != null;

    static void look(Reel r, String name) {
        int n = r.who.length;
        Body[] shape = new Body[n];
        float[] tall = new float[n], fall = new float[n];
        Motion[] o = new Motion[n];
        Limits[] fit = new Limits[n];
        float[][] b = new float[n][];
        for (int w = 0; w < n; w++) { shape[w] = Body.of(w % 3 == 1); tall[w] = 1; o[w] = new Motion(shape[w], 1, w); b[w] = o[w].out; fit[w] = new Limits(shape[w], 1); }
        Flesh f = new Flesh(shape, tall);
        int[][] ill = new int[n][Limits.KINDS * 2];
        float[] arms = new float[3];
        int[] stuck = new int[n];
        // How near the ball has been to anybody in the last few steps.
        float[] near = new float[r.n];
        for (int i = 0; i < r.n; i++) {
            for (int w = 0; w < n; w++) { o[w].step(r.who[w], i, r.acts, w, r.ball(i, 0), r.ball(i, 1), r.ball(i, 2)); fall[w] = o[w].fall; }
            if (dbg) for (Act c : r.acts) if (c.kind == Act.KICK && c.touch != null && c.touch.form == 0 && Math.abs(c.at - i) <= 2 && c.man >= 0) System.out.printf("PRE step %d act %d man %d before %.2f", i, c.at, c.man, f.from(c.man, b[c.man], r.ball(i, 0), r.ball(i, 1), r.ball(i, 2)) - Flight.R);
            f.step(b, fall);
            if (dbg) for (Act c : r.acts) if (c.kind == Act.KICK && c.touch != null && c.touch.form == 0 && Math.abs(c.at - i) <= 2 && c.man >= 0) System.out.printf(" after %.2f; act ball %.2f %.2f ball %.2f %.2f%n", f.from(c.man, b[c.man], r.ball(i, 0), r.ball(i, 1), r.ball(i, 2)) - Flight.R, c.x, c.z, r.ball(i, 0), r.ball(i, 2));
            int has = r.held(i);
            if (has >= 0) { f.arms(has, b[has], arms); r.carried(i, arms[0], arms[1], arms[2]); }
            near[i] = 9;
            for (int w = 0; w < n; w++) {
                if (Math.hypot(r.who[w].x(i) - r.ball(i, 0), r.who[w].z(i) - r.ball(i, 2)) < 2.6) near[i] = Math.min(near[i], f.from(w, b[w], r.ball(i, 0), r.ball(i, 1), r.ball(i, 2)) - Flight.R);
                steps++;
                if (i % 2 == 0) human(f, b[w], r, w, i, name);
                float in = fit[w].inside(b[w]);
                deepest = Math.max(deepest, in);
                if (in > 3) {
                    if (stuck[w] == 0) { through++; String key = "through: " + (fit[w].at[0] < 3 ? "arm " : "leg ") + (int) fit[w].at[0] + "/" + (int) fit[w].at[1] + (r.who[w].loose(i) > 0 ? " loose " : " ") + doing(r, w, i); Integer old = where.get(key); where.put(key, old == null ? 1 : old + 1);
                        if (list > 0 && (old == null || old < list)) System.out.printf("inside man %d step %d of %d by %.0f cm (%.0f %.0f %.0f) %s; %s%n", w, i, r.over, in, fit[w].at[0], fit[w].at[1], fit[w].at[2], doing(r, w, i), name); }
                    stuck[w] = 20;
                } else if (stuck[w] > 0) stuck[w]--;
                for (int c = 0; c < Limits.KINDS; c++) for (int s = 0; s < (c == Limits.NECK || c == Limits.BACK ? 1 : 2); s++) {
                    float past = fit[w].past(b[w], c, s);
                    int e = c * 2 + s;
                    if (past <= 0) { if (ill[w][e] > 0) ill[w][e]--; continue; }
                    worst[c] = Math.max(worst[c], past);
                    if (ill[w][e] == 0 && past > PER) {
                        faults[c]++;
                        String key = Limits.NAMES[c] + (r.who[w].loose(i) > 0 ? " loose" : "") + " " + doing(r, w, i);
                        Integer old = where.get(key);
                        where.put(key, old == null ? 1 : old + 1);
                        if (list > 0 && (old == null || old < list)) System.out.printf("%s man %d side %d step %d of %d past by %.0f (%.0f %.0f %.0f) %s; %s%n", Limits.NAMES[c], w, s, i, r.over, past, fit[w].at[0], fit[w].at[1], fit[w].at[2], doing(r, w, i), name);
                    }
                    if (past > PER) ill[w][e] = 20;
                }
            }
        }
        f.free();
        int quiet = 0;
        for (int i = 2; i < r.n - 2; i++) {
            if (quiet > 0) { quiet--; continue; }
            if (r.held(i) >= 0 || r.held(i + 1) >= 0 || r.held(i - 1) >= 0) continue;
            double x = (r.ball(i + 1, 0) - 2 * r.ball(i, 0) + r.ball(i - 1, 0)) * 60, z = (r.ball(i + 1, 2) - 2 * r.ball(i, 2) + r.ball(i - 1, 2)) * 60, h = Math.hypot(x, z);
            if (h < 2.2) continue;
            float bx = r.ball(i, 0), by = r.ball(i, 1), bz = r.ball(i, 2);
            // The posts, the net and the turf do things to a ball as well.
            if (bz < 0.35f && Math.abs(bx) < 4.3f) continue;
            if (bz < -4 || Math.abs(bx) > 31.5f) continue;
            // A bounce takes some of the pace and leaves the rest going the same way.
            float ux = r.ball(i, 0) - r.ball(i - 1, 0), uz = r.ball(i, 2) - r.ball(i - 1, 2), wx = r.ball(i + 1, 0) - r.ball(i, 0), wz = r.ball(i + 1, 2) - r.ball(i, 2);
            double u = Math.hypot(ux, uz), v2 = Math.hypot(wx, wz);
            if (by < 0.22f && v2 < u && (ux * wx + uz * wz) > 0.95 * u * v2) continue;
            boolean wood = false;
            for (Act c : r.acts) if (c.kind == Act.POST && Math.abs(c.at - i) < 4) wood = true;
            if (wood || bz < 0.6f && (Math.abs(Math.abs(bx) - Flight.GW) < 0.4f && by < 2.8f || Math.abs(by - Flight.GH) < 0.4f && Math.abs(bx) < 4)) continue;
            quiet = 3;
            float d = 9;
            for (int j = i - 2; j <= i + 2; j++) d = Math.min(d, near[j]);
            Act mine = null;
            for (Act c : r.acts) if (Math.abs(c.at - i) < 4 && c.kind != Act.POST && (mine == null || Math.abs(c.at - i) < Math.abs(mine.at - i))) mine = c;
            String key = mine == null ? "no act" : "act " + mine.kind + (mine.touch != null ? " how " + mine.touch.how : "") + (mine.y > 0.9f ? " high" : mine.y > 0.35f ? " mid" : "");
            float[] v = touches.get(key);
            if (v == null) touches.put(key, v = new float[3]);
            v[0]++; v[2] = Math.max(v[2], d);
            if (System.getProperty("feet") != null && mine != null && mine.kind == Act.KICK && mine.touch != null && mine.touch.form == 0) {
                Track w = r.who[mine.man]; float face = mine.touch.face, rx = mine.x - w.x(mine.at), rz = mine.z - w.z(mine.at), s1 = (float) Math.sin(face), c1 = (float) -Math.cos(face);
                if (dbg) System.out.printf("FEET %.2f at %.0f out %.0f late %.0f ahead %.2f side %.2f%n", d, mine.touch.at, Math.toDegrees(wrap((float) Math.atan2(mine.dx, -mine.dz) - face)) * mine.touch.foot, Math.toDegrees(wrap(w.face(mine.at) - face)) * mine.touch.foot, rx * s1 + rz * c1, (rx * -c1 + rz * s1) * mine.touch.foot);
            }
            if (d > 0.15f) {
                v[1]++; ghosts++;
                if (list > 0 && (mine != null || v[1] <= 12 * list)) System.out.printf("nobody: %.2f m away, %s foot %d at %.0f turned %.0f man %d, step %d of %d, ball %.1f %.2f %.1f, by %.1f m/s; %s%n", d, key, mine == null || mine.touch == null ? 0 : mine.touch.foot, mine == null || mine.touch == null ? 0 : mine.touch.at, mine == null || mine.touch == null ? 0 : Math.toDegrees(wrap((float) Math.atan2(mine.dx, -mine.dz) - mine.touch.face)) * mine.touch.foot, mine == null ? -1 : mine.man, i, r.over, bx, by, bz, h, name);
            }
        }
    }

    /** How often a thigh is wrung by that much, in steps of ten degrees. */
    private static final int[] wring = new int[19];
    private static final float[] at = new float[Body.BONES * 3];

    /** Whether somebody holds every limb as people do. */
    private static void human(Flesh f, float[] b, Reel r, int w, int i, String name) {
        f.joints(w, b, at);
        for (int k = 0; k < 2; k++) for (int s = 0; s < 2; s++) {
            float d = people.far(b, at, k == 0, s);
            if (k == 0) wring[(int) Math.min(18, People.wrung(b, shapeOf(w), s) / 10)]++;
            seen[k][0]++;
            if (d < People.FAR) continue;
            seen[k][1]++;
            if (d > People.ODD) seen[k][2]++;
            String key = (k == 0 ? "leg " : "arm ") + (r.who[w].loose(i) > 0 ? "loose " : "") + doing(r, w, i);
            float[] v = unlike.get(key);
            if (v == null) unlike.put(key, v = new float[3]);
            v[0]++;
            if (d > People.ODD) v[1]++;
            if (d > v[2]) { v[2] = d; if (list > 0) System.out.printf("unlike %.2f %s side %d man %d step %d of %d; %s%n", d, key, s, w, i, r.over, name); }
        }
    }

    private static float wrap(float a) { return a - Math.round(a / (2 * Math.PI)) * 2 * (float) Math.PI; }

    private static Body shapeOf(int w) { return Body.of(w % 3 == 1); }

    /** What somebody was in the middle of. */
    static String doing(Reel r, int man, int i) {
        int near = 99; Act k = null;
        for (Act c : r.acts) if (c.man == man && i - c.at > -30 && Math.abs(i - c.at) < Math.abs(near) && i - c.at < (c.kind == Act.DIVE || c.kind == Act.CATCH ? 330 : c.kind == Act.SLIDE ? 90 : 30)) { near = i - c.at; k = c; }
        if (k == null) return "mood " + r.who[man].mood(i);
        return "act " + k.kind + (k.touch != null ? " how " + k.touch.how : "") + " " + (near < -10 ? "before" : near < 12 ? "at" : near < 45 ? "after" : near < 150 ? "later" : "long after");
    }
}
