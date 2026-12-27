package far.desktop;

import far.sim.*;
import java.util.*;

/**
 * Whether both sides move as real teams do. The numbers beside ours come from two real matches, every player followed 25 times a second
 * (github.com/metrica-sports/sample-data, measured by art/play/matches.py): forwards wait a step or two on their own side of the last
 * defender but one, somebody is beyond that line one moment in nine and back within a few seconds, and the line goes up and down with the ball.
 * Usage: Teams part of [list]
 */
final class Teams {
    /** From the ball to the goal line, and how far from it the last defender but one then is in real matches: median, and a tenth of the time less and more. */
    private static final float[][] REAL = {{0, 12, 6.3f, 2.9f, 9.5f}, {12, 20, 11.4f, 7.9f, 15.1f}, {20, 30, 15.5f, 11.2f, 21}, {30, 40, 20.6f, 16, 27.2f}, {40, 53, 27.1f, 20.5f, 34.5f}};

    private static float of(List<Float> l, double p) { if (l.isEmpty()) return Float.NaN; Collections.sort(l); return l.get((int) Math.min(l.size() - 1, l.size() * p)); }
    private static String some(List<Float> l) { return String.format("10%% %.1f, half %.1f, 90%% %.1f (%d)", of(l, .1), of(l, .5), of(l, .9), l.size()); }

    public static void main(String[] a) throws Exception {
        int part = Integer.parseInt(a[0]), parts = Integer.parseInt(a[1]), list = a.length > 2 ? Integer.parseInt(a[2]) : 0;
        List<Move> all = Bones.moves();
        List<Float> lead = new ArrayList<Float>(), last = new ArrayList<Float>(), run = new ArrayList<Float>(), at = new ArrayList<Float>(), near = new ArrayList<Float>(), flat = new ArrayList<Float>(), press = new ArrayList<Float>(), tight = new ArrayList<Float>();
        List<List<Float>> high = new ArrayList<List<Float>>();
        for (float[] r : REAL) high.add(new ArrayList<Float>());
        int time = 0, beyond = 0, asked = 0, caught = 0, men = 0, calls = 0, attacks = 0;
        for (int n = part; n < all.size(); n += parts) {
            Reel r = Bones.attack(all, n, null);
            attacks++;
            if (r.field.dead) continue;
            int m = r.who.length;
            int[] off = new int[m];
            Set<Integer> marks = new HashSet<Integer>();
            for (int i = 0; i < r.marks(); i++) marks.add(r.mark(i));
            for (Act c : r.acts) if (c.kind == Act.KICK && c.man >= 0 && r.field.men[c.man].ours && c.at > 0 && c.at < r.n && (r.over < 0 || c.at < r.over)) for (Act d : r.acts) if (d.man >= 0 && d != c && r.field.men[d.man].ours && d.at > c.at && d.at < c.at + 240 && (d.kind == Act.TRAP || d.kind == Act.CHEST)) {
                Track q = r.who[d.man];
                float l = line(r, c.at);
                if (q.z(Math.min(d.at, r.n - 1)) < l - 1) { run.add((float) Math.hypot(q.vx(c.at), q.vz(c.at))); at.add(q.z(c.at) - l); }
                break;
            }
            int stop = r.over >= 0 ? r.over : r.n;
            if (r.spilt >= 0) stop = Math.min(stop, r.spilt);
            for (int i = 0; i < stop; i++) {
                float l = line(r, i), b = r.ball(i, 2), first = 99;
                boolean any = false;
                int have = -1; float close = 9;
                for (int k = 0; k < m; k++) if (r.field.men[k].ours) { float e = (float) Math.hypot(r.who[k].x(i) - r.ball(i, 0), r.who[k].z(i) - b); if (e < close) { close = e; have = k; } }
                List<Float> theirs = new ArrayList<Float>();
                for (int k = 0; k < m; k++) if (!r.field.men[k].ours && !r.field.men[k].keeper) theirs.add(r.who[k].z(i));
                for (int k = 0; k < m; k++) if (r.field.men[k].ours) {
                    float z = r.who[k].z(i);
                    if (k == have && close < 1.6f) { if (off[k] > 0) { last.add(off[k] / 60f); off[k] = 0; } continue; }
                    first = Math.min(first, z - l);
                    if (z < l - 0.3f) { any = true; men++; off[k]++; if (off[k] == 200 && list-- > 0) System.out.println("waits offside: man " + k + " step " + i + " attack " + n); }
                    else if (off[k] > 0) { last.add(off[k] / 60f); off[k] = 0; }
                }
                time++;
                if (any) beyond++;
                if (marks.contains(i)) { asked++; if (any) caught++; }
                if (i % 6 == 0) {
                    float p = 99;
                    for (int j = 0; j < m; j++) if (!r.field.men[j].ours) p = Math.min(p, (float) Math.hypot(r.who[j].x(i) - r.ball(i, 0), r.who[j].z(i) - b));
                    if (b < 35) press.add(p);
                    for (int k = 0; k < m; k++) if (r.field.men[k].ours && r.who[k].z(i) < 27.5f) {
                        p = 99;
                        for (int j = 0; j < m; j++) if (!r.field.men[j].ours) p = Math.min(p, (float) Math.hypot(r.who[j].x(i) - r.who[k].x(i), r.who[j].z(i) - r.who[k].z(i)));
                        tight.add(p);
                    }
                    lead.add(-first);
                    for (int q = 0; q < REAL.length; q++) if (b >= REAL[q][0] && b < REAL[q][1]) high.get(q).add(last2(r, i));
                    if (theirs.size() > 2 && b > 12) { Collections.sort(theirs); int q = Math.min(4, theirs.size()); flat.add(theirs.get(q - 1) - theirs.get(0)); }
                }
            }
            for (int k = 0; k < m; k++) if (off[k] > 0) last.add(off[k] / 60f);
            if (r.field.result == Field.OFFSIDE) calls++;
        }
        System.out.println("foremost to the line, + is beyond:       " + some(lead) + "; real -4.3, -1.7, 0.4");
        System.out.printf("somebody beyond it:                      %.1f%% of the time, %.2f men; real 11%%%n", 100f * beyond / time, men / (float) time);
        System.out.println("how long they stay there, seconds:       " + some(last) + "; real 0.2, 1.3, 3.5");
        System.out.printf("somebody beyond it when a pass is asked: %.1f%% of %d; given offside: %d of %d attacks%n", 100f * caught / Math.max(1, asked), asked, calls, attacks);
        System.out.println("sent in behind, metres to the line:      " + some(at) + "; real 0.5, 3.0, 6.8");
        System.out.println("sent in behind, speed at the kick:       " + some(run) + "; real 2.5, 5.0, 6.7");
        for (int q = 0; q < REAL.length; q++) System.out.printf("ball %.0f to %.0f m out, their line at:     %s; real %.1f, %.1f, %.1f%n", REAL[q][0], REAL[q][1], some(high.get(q)), REAL[q][3], REAL[q][2], REAL[q][4]);
        System.out.println("nearest rival to the ball:               " + some(press) + "; real 1.7, 4.1, 8.3");
        System.out.println("nearest rival to each of ours near goal: " + some(tight) + "; real 1.3, 3.8, 10.2");
        System.out.println("last four apart in depth:                " + some(flat) + "; real 1.4, 3.3, 7.5");
        boolean ok = beyond <= time * 0.16 && of(last, .9) <= 3.5f && of(lead, .5) <= -1 && of(lead, .5) >= -5 && caught <= asked * 0.17 && calls <= 2 + attacks * 0.06;
        for (int q = 0; q < REAL.length; q++) if (high.get(q).size() > 300) ok &= Math.abs(of(high.get(q), .5) - REAL[q][2]) < 4.5f;
        System.out.println(ok ? "teams: OK" : "teams: not as real ones play");
        if (!ok) System.exit(1);
    }

    private static float last2(Reel r, int i) {
        float a = 1e9f, b = 1e9f;
        for (int k = 0; k < r.who.length; k++) if (!r.field.men[k].ours) { float z = r.who[k].z(i); if (z < a) { b = a; a = z; } else if (z < b) b = z; }
        return b;
    }
    private static float line(Reel r, int i) { return Math.min(Math.min(last2(r, i), r.ball(i, 2)), 47); }
}
