package far.desktop;

import far.game.Moves;
import far.sim.*;
import java.nio.file.*;
import java.util.*;

/**
 * Plays passes the way a finger draws them, to somebody or into their way, and counts whether that somebody goes for the ball, and which
 * foot and which part of it sends the ball round which way. Passes [part of]
 */
final class Passes {
    public static void main(String[] a) throws Exception {
        int part = a.length > 1 ? Integer.parseInt(a[0]) : 0, of = a.length > 1 ? Integer.parseInt(a[1]) : 1;
        boolean say = System.getProperty("say") != null;
        Moves m = new Moves(Files.readAllBytes(Paths.get("assets/moves.txt")));
        List<Move> all = new ArrayList<Move>();
        for (Move[] s : m.story) all.addAll(Arrays.asList(s));
        for (List<Move> e : m.extra) all.addAll(e);
        long spent = 0; int n = 0, got = 0, other = 0, cut = 0, off = 0, shun = 0, left = 0, wrong = 0, broken = 0, lost = 0, behind = 0, outside = 0, bent = 0, kicks = 0, out = 0;
        for (int i = part; i < all.size(); i += of) {
            Random r = new Random(i);
            for (int go = 0; go < 10; go++) {
                Field f = all.get(i).ready;
                for (int t = 0; t < 4; t++) {
                    Field pre = f.ready(), next = null;
                    List<Integer> mates = new ArrayList<Integer>();
                    for (int j = 0; j < pre.men.length; j++) if (pre.men[j].ours && j != f.holder && !pre.offside(j)) mates.add(j);
                    if (mates.isEmpty()) break;
                    int who = mates.get(r.nextInt(mates.size()));
                    Man to = pre.men[who];
                    float lead = r.nextFloat() * 1.0f, tx = to.x + to.vx * lead + (float) r.nextGaussian() * 0.8f, tz = Math.max(1, to.z + to.vz * lead + (float) r.nextGaussian() * 0.8f), len = (float) Math.hypot(tx - pre.ballX, tz - pre.ballZ);
                    Kick k = new Kick(tx, 0, tz, r.nextInt(3) == 0 ? 0 : (float) r.nextGaussian() * 0.10f * len, false, false).snap();
                    long tick = System.nanoTime(); pre.choose(k); spent += System.nanoTime() - tick;
                    int promised = pre.result == Field.RECEIVED ? pre.who : -1;
                    Field e = f.copy();
                    e.strike(k);
                    n++;
                    Act kick = null;
                    for (Act q : e.acts) if (q.kind == Act.KICK) kick = q;
                    if (kick != null && kick.touch != null) {
                        kicks++;
                        if (kick.touch.foot < 0) left++;
                        float share = k.bend / Math.max(0.1f, Flight.maxBend(len, k, false, Boots.PLAIN));
                        if (Math.abs(share) > 0.3f) {
                            bent++;
                            float at = kick.touch.at; boolean flat = Math.abs(at) > 120 || Math.abs(at) < 10;
                            if (at < -10 && at > -120) outside++;
                            // Bent the way neither the inside nor the outside in use can bend it.
                            if (flat || (at > 0 ? 1 : -1) * kick.touch.foot * share < 0) wrong++;
                        }
                    }
                    int from = e.clock + e.lead(); float close = 9; int at = 0, trace = 0; boolean had = false; StringBuilder way = new StringBuilder();
                    boolean done = false;
                    while (!e.tick()) {
                        if (say && e.clock > from && e.clock % 6 == 0) { Man w = e.men[who]; way.append(String.format("      step %d/%d who %d settle %d ball %.1f,%.2f,%.1f man %.1f,%.1f v %.1f,%.1f%n", e.step, e.when, e.who, e.settle, e.ballX, e.ballY, e.ballZ, w.x, w.z, w.vx, w.vz)); }
                        if (e.scrambling()) { done = true; break; }
                        if (e.clock <= from || e.step == 0) continue;
                        Man w = e.men[who];
                        float d = (float) Math.hypot(w.x - e.ballX, w.z - e.ballZ);
                        if (e.ballY < 1.9f && d < close) { close = d; at = e.step; }
                    }
                    for (Act q : e.acts) if (q.man == who && q.at > from && q.at <= e.clock) had = true;
                    if (e.result == Field.RECEIVED && !done) { if (e.who == who || e.holder == who) got++; else other++; next = e; }
                    else if (e.result == Field.CUT || e.result == Field.SAVED) cut++; else if (e.result == Field.OFFSIDE) off++; else if (e.result == Field.OUT) out++;
                    // The one the line said would have it did not play it; or did, and it was gone again at once; or it lies behind them when it is their turn.
                    boolean kept = false;
                    if (e.result == Field.RECEIVED && e.holder == promised) kept = true;
                    if (promised >= 0) for (Act q : e.acts) if (q.man == promised && q.at > from && q.at <= e.clock) kept = true;
                    if (promised >= 0 && !kept) { broken++; if (say) System.out.printf("broken move %d go %d t %d man %d: promised %d, result %d who %d astray %b ball %.1f %.1f step %d of %d%n", i, go, t, who, promised, e.result, e.who, done, e.ballX, e.ballZ, e.step, e.when); }
                    if (kept && e.result != Field.RECEIVED || kept && done) { lost++; if (say) System.out.printf("lost move %d go %d t %d man %d: promised %d, result %d who %d astray %b ball %.1f %.1f step %d of %d%n", i, go, t, who, promised, e.result, e.who, done, e.ballX, e.ballZ, e.step, e.when); }
                    if (e.result == Field.RECEIVED && !done && !e.coming() && e.ballY < 0.5f) {
                        Man h = e.men[e.holder]; float bx = e.ballX - h.x, bz = e.ballZ - h.z, bd = (float) Math.hypot(bx, bz), v = (float) Math.hypot(h.vx, h.vz);
                        if (bd > 0.7f && (v > 1.5f && (bx * h.vx + bz * h.vz) / (bd * v) < 0.2f || bd > 2.2f)) { behind++; if (say) System.out.printf("behind move %d go %d t %d: ball %.1f,%.1f man %.1f,%.1f v %.1f,%.1f%n", i, go, t, e.ballX, e.ballZ, h.x, h.z, h.vx, h.vz); }
                    }
                    // Meant for them, nobody else of ours had it, and it came within a stride or two.
                    boolean bad = !had && !(e.result == Field.RECEIVED && !done && (e.who == who || e.holder == who)) && close < 2.2f && e.result != Field.OFFSIDE;
                    if (bad) { shun++; if (say) System.out.printf("move %d go %d t %d man %d: result %d who %d promised %d closest %.2f at %d of %d, len %.1f lift %b bend %.2f%n", i, go, t, who, e.result, e.who, promised, close, at, e.when, len, k.lift, k.bend); if (e.result != Field.CUT) System.out.print(way); }
                    if (next == null) break;
                    f = next;
                }
            }
        }
        System.out.println("passes " + n + ": to the one meant " + got + ", another " + other + ", cut out " + cut + ", offside " + off + ", out " + out + "; came near the one meant, who did not have it " + shun + "; promised and not kept " + broken + ", taken and lost again " + lost + ", behind them " + behind);
        System.out.println("one choice takes " + spent / Math.max(1, n) / 1000 + " us"); System.out.println("kicks " + kicks + ", left foot " + left + "; bent " + bent + ", with the outside " + outside + ", against the foot " + wrong);
        if (broken + wrong > 0) { System.out.println("FAILED"); System.exit(1); }
    }
}
