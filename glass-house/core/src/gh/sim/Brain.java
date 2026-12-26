package gh.sim;

import java.util.Random;

/** Chooses the rival's throws by trying many of them on a copy of the ice. The same position always gets the same answer. */
public final class Brain {
    /** What a rival likes. Each is a weight round 1. */
    public static final class Style {
        /** 0..1: how true their throws run and how far they think. */
        public final float skill;
        public final float hit, guard;
        public Style(float skill, float hit, float guard) { this.skill = skill; this.hit = hit; this.guard = guard; }
    }

    private final Sheet t = new Sheet(), u = new Sheet();
    private static final float[] SAMPLE = {0, 0, 1, 0.35f, -1, 0.3f, 0.35f, 1, -0.3f, -1};

    /** The stone as this style means to throw it. left: throws still to come after this one. */
    public Shot plan(Sheet s, int side, int left, Style y, float grip) {
        // Those who like guards begin with one, when the last stone is not theirs, and hide the next stone behind it.
        if (s.stones.isEmpty() && left % 2 == 1 && left > 2 && y.guard >= 1 && y.skill > 0.3f) return new Shot(0, 10.7f, y.hit > 1.2f ? -1 : 1);
        Shot[] best = new Shot[6];
        float[] score = new float[6];
        java.util.Arrays.fill(score, -1e9f);
        float er = 0.18f + (1 - y.skill) * 0.75f, ex = 0.035f + (1 - y.skill) * 0.17f;
        java.util.ArrayList<Shot> all = new java.util.ArrayList<Shot>();
        float[] dx = {0, 0.32f, -0.32f, 0.7f, -0.7f, 1.05f, -1.05f};
        for (int c = -1; c <= 1; c += 2) {
            for (float x : dx) {
                all.add(new Shot(x, 13, c));
                if (Math.abs(x) < 0.9f) { all.add(new Shot(x, 12.45f, c)); all.add(new Shot(x, 13.5f, c)); all.add(new Shot(x, 10.6f, c)); }
                if (Math.abs(x) < 0.5f) all.add(new Shot(x, 9.6f, c));
            }
            for (int i = 0; i < s.stones.size(); i++) {
                Stone k = s.stones.get(i);
                if (!k.in) continue;
                boolean foe = k.side != side;
                for (float o = -0.24f; o <= 0.25f; o += 0.08f) {
                    if (foe || k.z < 12) all.add(new Shot(k.x + o + slope(s, 19, k.z, c, grip), 19, c));
                    if (foe) all.add(new Shot(k.x + o + slope(s, 30, k.z, c, grip), 30, c));
                    if (Math.abs(o) < 0.17f) all.add(new Shot(k.x + o, Math.min(15.4f, k.z + 0.9f), c));
                }
                // Come to rest against it, in front.
                all.add(new Shot(k.x, k.z - 2 * Ice.R - 0.03f, c));
            }
        }
        for (int i = 0; i < all.size(); i++) {
            Shot h = all.get(i);
            float v = 0;
            int m = y.skill > 0.45f ? 5 : 3;
            float w = 0;
            for (int k = 0; k < m; k++) {
                float ww = k == 0 ? 2 : 1;
                t.copy(s);
                t.sweep = 0;
                t.launch(new Shot(h.x + SAMPLE[k * 2 + 1] * ex, h.reach + SAMPLE[k * 2] * er * (h.reach > 16 ? 2 : 1), h.curl), side, grip);
                t.settle();
                t.clear();
                v += ww * value(t, side, left, y);
                w += ww;
                if (k == 0 && v / w < score[5] - 9) break;
            }
            v /= w;
            if (h.reach > 16) v += (y.hit - 1) * 1.6f;
            else if (h.reach < 11.2f) v += (y.guard - 1) * 1.6f;
            for (int k = 0; k < 6; k++) if (v > score[k]) {
                for (int q = 5; q > k; q--) { score[q] = score[q - 1]; best[q] = best[q - 1]; }
                score[k] = v; best[k] = h;
                break;
            }
        }
        if (y.skill < 0.5f || left == 0) return best[0].copy();
        // Better players also ask what the other side would do next.
        int pick = 0;
        float top = -1e9f;
        for (int i = 0; i < 6 && best[i] != null; i++) {
            t.copy(s);
            t.launch(best[i], side, grip);
            t.settle();
            t.clear();
            float r = reply(t, 1 - side, left - 1, y);
            float v = score[i] * 0.55f - r * 0.6f;
            if (v > top) { top = v; pick = i; }
        }
        return best[pick].copy();
    }

    /** Sideways correction so that a hard throw aimed at the tee line crosses the stone's own depth at the stone. */
    private static float slope(Sheet s, float reach, float z, int c, float grip) {
        float a = s.drift(reach, Ice.TEE, grip), b = s.drift(reach, z, grip);
        return c * (a * z / Ice.TEE - b);
    }

    private float reply(Sheet s, int side, int left, Style y) {
        float best = value(s, side, left, y);
        Stone near = null;
        for (int i = 0; i < s.stones.size(); i++) {
            Stone k = s.stones.get(i);
            if (k.side != side && k.in && (near == null || k.far() < near.far())) near = k;
        }
        for (int c = -1; c <= 1; c += 2) {
            for (int k = 0; k < (near == null ? 1 : 4); k++) {
                u.copy(s);
                Shot h = k == 0 ? new Shot(0, 13, c) : new Shot(near.x + (k - 2) * 0.12f + slope(s, 24, near.z, c, 1), 24, c);
                u.launch(h, side, 1);
                u.settle();
                u.clear();
                best = Math.max(best, value(u, side, left, y));
            }
        }
        return best;
    }

    /** How good a resting position is for a side. */
    static float value(Sheet s, int side, int left, Style y) {
        int n = side == 0 ? s.count() : -s.count();
        if (left == 0) return n * 10 + (n > 0 ? 6 : n < 0 ? -6 : 0) + 0.2f * near(s, side);
        float hold = left > 4 ? 1.6f : left > 2 ? 2.6f : 4f;
        float v = n * hold + (n > 0 ? 1 : n < 0 ? -1 : 0) * 1.5f;
        float mine = s.nearest(side), theirs = s.nearest(1 - side);
        for (int i = 0; i < s.stones.size(); i++) {
            Stone k = s.stones.get(i);
            float sg = k.side == side ? 1 : -1, f = k.far();
            if (f < Ice.HOUSE + Ice.R) v += sg * (1.3f - 0.55f * f);
            else if (k.z < 11.5f && Math.abs(k.x) < 1.1f) v += sg * 0.35f * y.guard;
            // A stone that counts is worth more with something in front of it.
            if (k.side == side && f <= mine + 0.01f && mine < theirs && f < Ice.HOUSE)
                for (int j = 0; j < s.stones.size(); j++) {
                    Stone g = s.stones.get(j);
                    if (g != k && g.z < k.z - 0.5f && Math.abs(g.x - k.x * 0.9f) < 0.26f) { v += 1.5f; break; }
                }
        }
        return v;
    }

    private static float near(Sheet s, int side) { return Math.max(-5, Math.min(5, s.nearest(1 - side) - s.nearest(side))); }

    /** The throw as it really leaves the hand: a little off, less so for good players. */
    public static Shot throwIt(Shot p, float skill, long seed) {
        Random r = new Random(seed * 7919 + 17);
        r.nextFloat();
        float k = 1 - skill;
        float a = clip((float) r.nextGaussian()), b = clip((float) r.nextGaussian());
        return new Shot(p.x + a * (0.02f + 0.24f * k), p.reach + b * (0.10f + 0.95f * k) * (p.reach > 16 ? 1.6f : 1) - 0.25f * k, p.curl);
    }

    private static float clip(float v) { return Math.max(-1.7f, Math.min(1.7f, v)); }
}
