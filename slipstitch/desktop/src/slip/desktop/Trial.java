package slip.desktop;

import slip.sim.*;

/** Runs races without a picture and prints how they go. */
public final class Trial {
    public static void main(String[] a) {
        Course.Spec[] sp = new Course.Spec[5];
        for (int i = 0; i < sp.length; i++) sp[i] = new Course.Spec();
        sp[1].jumps = 3; sp[1].rollers = 1; sp[1].gully = 1;
        sp[2].twin = true; sp[2].gateEvery = 34; sp[2].swing = 5; sp[2].gateWide = 5; sp[2].width = 22; sp[2].bend = 10; sp[2].length = 900;
        sp[3].slope = 19; sp[3].ice = 1; sp[3].gateEvery = 52; sp[3].swing = 11;
        sp[4].islands = 1; sp[4].powder = 0.4f; sp[4].gateEvery = 0; sp[4].trees = 1;
        for (int c = 0; c < sp.length; c++) {
            long t = System.nanoTime();
            sp[c].seed = 3 + c;
            Course co = new Course(sp[c]);
            float ms = (System.nanoTime() - t) / 1e6f;
            Race r = new Race(co, sp[c].twin ? new Rival[]{new Rival(1, 5)} : new Rival[]{new Rival(0, 1), new Rival(0.25f, 2), new Rival(0.5f, 3), new Rival(0.75f, 4), new Rival(1, 5)});
            r.go();
            r.skiers[0].steering = false;
            int n = r.skiers.length;
            float[] top = new float[n], air = new float[n], skid = new float[n], lean = new float[n]; int[] tum = new int[n]; float[] sum = new float[n], big = new float[n];
            int steps = 0;
            while (r.done < n && r.clock < 200) {
                r.step(); steps++;
                for (int i = 0; i < n; i++) { Skier s = r.skiers[i]; if (s.finished) continue; top[i] = Math.max(top[i], s.speed()); sum[i] += s.speed(); if (s.air) air[i] += Race.DT; skid[i] += s.skid; lean[i] += Math.abs(s.lean); if (s.eTumble) tum[i]++; if (s.eLand) big[i] = Math.max(big[i], s.lastAir); }
            }
            System.out.printf("course %d (%.0f ms) gates %d things %d%n", c, ms, co.gates.size(), co.things.size());
            for (int i = 0; i < n; i++) { Skier s = r.skiers[i]; float k = s.finishTime / Race.DT;
                System.out.printf("  %d skill %s time %.1f mean %.1f top %.1f m/s gates %d/%d air %.1f longest %.2f skid %.2f lean %.0f tumbles %d%n", i, i == 0 ? "none" : "" + r.rivals[i - 1].skill, s.finishTime, sum[i] / k, top[i], s.gatesHit, s.gatesHit + s.gatesMissed, air[i], big[i], skid[i] / k, Math.toDegrees(lean[i] / k), tum[i]); }
        }
    }
}
