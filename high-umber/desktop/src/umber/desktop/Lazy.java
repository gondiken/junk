package umber.desktop;

import java.nio.file.*;
import java.util.*;
import umber.sim.*;

/**
 * Climbs without thinking: always the highest hold a hand can get, by a leap when it is out of reach, feet only when nothing else goes.
 * If this gets up a climb, the climb is easy. With care it brings the feet up after every hand move and rests when its arms burn: a
 * sensible beginner. Lazy [gear bonus 0..1] [patience: seconds waited between moves] [tell]
 */
public final class Lazy {
    static final int FALLS = 5;

    /** Tops, falls, leaps, hand moves, foot moves, height reached. */
    static float[] climb(Route r, float gear, float patience, boolean care, boolean tell) {
        final int[] n = new int[4];
        Climber c = new Climber();
        c.handBonus = 0.15f * gear;
        c.footBonus = 0.18f * gear;
        c.listener = new Climber.Listener() {
            public void grabbed(Climber.Limb l, float s) { }
            public void slipped(Climber.Limb l) { }
            public void caught(float s) { n[0]++; }
            public void leapt() { n[1]++; }
            public void crumbled(Hold h) { }
        };
        int ring = 0;
        c.gusts = r.wind;
        float high = 0, time = 0;
        start(c, r, 0);
        int still = 0;
        while (time < 600 && n[0] < FALLS) {
            if (c.hanging || c.hands() + c.feet() == 0 && c.leaper == null) {
                if (tell) System.out.printf("   fell at %.1f%n", high);
                if (!c.hanging) n[0]++;
                start(c, r, ring);
                continue;
            }
            high = Math.max(high, c.cy);
            while (ring + 1 < r.rings.size() && c.cy > r.rings.get(ring + 1)[1] - 1.5f) ring++;
            if (c.limbs[0].on() && c.limbs[1].on() && c.limbs[0].hold == r.top && c.limbs[1].hold == r.top) return new float[]{1, n[0], n[1], n[2], n[3], high, time};
            if (care) {
                for (int i = 2; i < 4; i++) {
                    Climber.Limb l = c.limbs[i];
                    Hold to = null;
                    float best = l.on() ? l.y + 0.12f : -1e9f;
                    for (Hold h : r.holds) {
                        if (h == c.limbs[5 - i].hold && h.type < Hold.LEDGE || h.y > c.cy - 0.35f || h.y < c.cy - 1.1f || Math.abs(h.at(c.cx) - c.cx) > 0.6f) continue;
                        if (h.y > best && c.reaches(l, h) && c.strainThen < 1) { best = h.y; to = h; }
                    }
                    if (to == null) continue;
                    n[3]++;
                    c.drag(l);
                    l.wantX = to.x;
                    l.wantY = to.y;
                    for (int k = 0; k < 10; k++) { c.step(1 / 60f, r.holds); time += 1 / 60f; }
                    c.release(l, to);
                    for (int k = 0; k < 60 && !l.on() && !c.hanging; k++) { c.step(1 / 60f, r.holds); time += 1 / 60f; }
                }
                if (c.feet() > 0 && !Lab.crusty(c) && Math.max(c.limbs[0].tired, c.limbs[1].tired) > 0.65f)
                    for (int k = 0; k < 240 && !c.hanging && Math.max(c.limbs[0].tired, c.limbs[1].tired) > 0.35f; k++) { c.step(1 / 60f, r.holds); time += 1 / 60f; }
                if (c.hanging || c.hands() + c.feet() == 0) continue;
            }
            Climber.Limb limb = null;
            Hold to = null;
            boolean leap = false;
            float best = -1e9f;
            for (int i = 0; i < 2; i++) {
                Climber.Limb l = c.limbs[i];
                if (!c.limbs[1 - i].on() || l.state == Climber.REACH) continue;
                for (Hold h : r.holds) {
                    if (h.type == Hold.CHIP || h == l.hold && l.on() || Math.abs(h.y - c.cy) > 2.2f || Math.abs(h.x - c.cx) > 1.6f) continue;
                    if (h == c.limbs[1 - i].hold && h.type != Hold.TOP && h.type != Hold.LEDGE) continue;
                    if (h.y < (l.on() ? l.y + 0.08f : c.cy + 0.2f) && h != r.top) continue;
                    int was = l.state;
                    Hold had = l.hold;
                    boolean can = c.reaches(l, h), jump = !can && c.leapable(l, h);
                    if (!can && !jump) continue;
                    float v = h.y - 0.15f * Math.abs(h.x - c.cx) - (l.on() ? 0.3f * (l.y - c.cy) : 0);
                    // Someone who looks would rather take a good hold nearby than a poor one or a leap.
                    if (care) v = 0.6f * h.y - 0.2f * Math.abs(h.x - c.cx) - (l.on() ? 0.5f * (l.y - c.cy) : 0) - (jump ? 0.8f : 0.5f * Math.max(0, c.strainThen - 0.3f)) + (h.type == Hold.JUG || h.type >= Hold.ROOT ? 0.12f : 0);
                    if (v > best) { best = v; limb = l; to = h; leap = jump; }
                }
            }
            if (limb == null) {
                // Nothing for the hands: a foot goes up to anything it finds.
                best = -1e9f;
                for (int i = 2; i < 4; i++) {
                    Climber.Limb l = c.limbs[i];
                    for (Hold h : r.holds) {
                        if (h == l.hold && l.on() || h == c.limbs[5 - i].hold || h.y > c.cy - 0.15f || h.y < c.cy - 1.1f) continue;
                        if (l.on() && h.y < l.y + 0.08f) continue;
                        if (!c.reaches(l, h)) continue;
                        if (h.y > best) { best = h.y; limb = l; to = h; }
                    }
                }
                if (limb == null || ++still > 6) return new float[]{0, n[0], n[1], n[2], n[3], high, time};
                n[3]++;
            } else { still = 0; n[2]++; }
            Climber.Limb other = c.limbs[limb.index ^ 1];
            if (tell) System.out.printf("   %s %d to %.2f,%.2f type %d from %.2f; other at %.2f,%.2f type %d; body %.2f turn %.2f feet %d tired %.2f %.2f%n", leap ? "LEAP" : "reach", limb.index, to.x, to.y, to.type, limb.y, other.x, other.y, other.on() ? other.hold.type : -1, c.cy, c.turn, c.feet(), c.limbs[0].tired, c.limbs[1].tired);
            c.drag(limb);
            limb.wantX = to.x;
            limb.wantY = to.y;
            for (int i = 0; i < 12; i++) { c.step(1 / 60f, r.holds); time += 1 / 60f; }
            c.release(limb, to);
            for (int i = 0; i < 90 && !(limb.on() && i > 5) && !c.hanging; i++) { c.step(1 / 60f, r.holds); time += 1 / 60f; }
            for (float t = 0; t < patience; t += 1 / 60f) { c.step(1 / 60f, r.holds); time += 1 / 60f; }
        }
        return new float[]{0, n[0], n[1], n[2], n[3], high, time};
    }

    static void start(Climber c, Route r, int ring) {
        Hold[] s = r.stances.get(ring);
        for (Hold h : r.holds) h.renew();
        c.place(s, s[0].x + 0.2f, s[0].y - 0.75f);
        c.roped = true;
        c.ringX = r.rings.get(ring)[0];
        c.ringY = r.rings.get(ring)[1];
        c.rope = 1.5f;
        for (int i = 0; i < 40; i++) c.step(1 / 60f, r.holds);
    }

    public static void main(String[] a) throws Exception {
        List<String> all = Files.readAllLines(Paths.get(System.getProperty("routes", "assets/routes.txt")));
        float gear = a.length > 0 ? Float.parseFloat(a[0]) : -1, wait = a.length > 1 ? Float.parseFloat(a[1]) : 0.2f;
        int tops = 0;
        for (int i = Integer.getInteger("from", 0); i < Integer.getInteger("to", 54); i++) {
            Route r = Route.read(all.get(i));
            // The gear a player would have by then, unless told otherwise.
            float[] q = climb(r, gear < 0 ? Math.min(1, i / 6 / 6f) : gear, wait, Boolean.getBoolean("care"), a.length > 2);
            tops += q[0];
            System.out.printf("%d.%d %s falls %.0f leaps %.0f hands %.0f feet %.0f, %.1f of %.1f m, %.0f s%n", i / 6, i % 6, q[0] > 0 ? "TOP " : "no  ", q[1], q[2], q[3], q[4], q[5], r.height, q[6]);
        }
        System.out.println("lazy tops " + tops + " of " + (Integer.getInteger("to", 54) - Integer.getInteger("from", 0)));
    }
}
