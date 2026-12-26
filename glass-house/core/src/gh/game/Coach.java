package gh.game;

import gh.sim.*;
import java.util.List;

/**
 * What the coach knows: the one good idea for a position, and why an end went the way it did. Everything said about an end is checked
 * by playing the throw again on a copy of the ice. Side 0 is the player.
 */
final class Coach {
    static final int MIDDLE = 0, HIT = 1, ROUND = 2, GUARD = 3, SECOND = 4, NEARER = 5, KINDS = 6;
    static final String[] TIP = {"Put one in the middle.", "Theirs is nearest. Knock it out!", "It hides behind a guard. Bend round it.", "Yours is in the middle. Guard it!",
        "Yours is nearest. Add one more!", "Get closer to the middle."};
    static final String[] PRAISE = {"Good! Yours is nearest.", "Good hit! Theirs is out of the way.", "Good! You went round the guard.", "Good guard! Now yours is harder to hit.",
        "Good! One more that counts.", "Good! Closer to the middle."};

    static final class Advice {
        final int kind; final Shot shot;
        /** The spot or the stone it is about. */
        final float x, z;
        Advice(int kind, Shot shot, float x, float z) { this.kind = kind; this.shot = shot; this.x = x; this.z = z; }
    }

    /** One throw of an end, kept for looking back. */
    static final class Throw {
        final Sheet before = new Sheet(), after = new Sheet();
        Shot shot; int side; float grip, broom; Advice advice;
        /** Positions while it ran: time, then x, z, turn, gone for each stone. */
        final List<float[]> film = new java.util.ArrayList<float[]>();
        float firstKnock = -1;
    }

    static final class Reason {
        /** Which throw decided, -1 for none; what to say; the lesson it belongs to, 0 for none; and the place to ring. */
        int at = -1, lesson; String text; float x, z = -1; boolean good;
        /** The ring marks a place where a guard was missing. */
        boolean missing;
        Reason ring(float x, float z) { this.x = x; this.z = z; return this; }
        Reason(int at, boolean good, int lesson, String text) { this.at = at; this.good = good; this.lesson = lesson; this.text = text; }
    }

    private final Sheet t = new Sheet();

    /** The ice after a throw by a side. The result is overwritten by the next call. */
    Sheet after(Sheet s, Shot h, int side, float grip) {
        t.copy(s);
        t.sweep = 0;
        t.launch(h, side, grip);
        t.settle();
        t.clear();
        return t;
    }

    static Stone best(Sheet s, int side) {
        Stone b = null;
        for (Stone k : s.stones) if (k.in && k.side == side && (b == null || k.far() < b.far())) b = k;
        return b;
    }

    /** Whether something lies in front of a stone, on the way to it. */
    static boolean covered(Sheet s, Stone k) {
        for (Stone o : s.stones) if (o != k && o.in && o.z < k.z - 0.45f && Math.abs(o.x - k.x * o.z / k.z) < 0.30f) return true;
        return false;
    }

    /** A soft throw to a place, bending from the side that gets nearest to it. */
    Shot draw(Sheet s, float x, float z, int side, float grip) {
        Shot b = null;
        float v = 1e9f;
        int n = s.stones.size();
        for (int c = -1; c <= 1; c += 2) for (float d = 0; d < 0.5f; d += 0.2f) for (float o = -0.2f; o <= 0.21f; o += 0.2f) {
            float m = d * 0.3f + Math.abs(o) * 0.3f;
            for (int j = 0; j < 3; j++) {
                Sheet a = after(s, new Shot(x + o + (j == 1 ? 0.07f : j == 2 ? -0.07f : 0), z + d, c), side, grip);
                Stone k = a.stones.size() > n ? a.stones.get(n) : null;
                m += (k == null ? 4 : Math.min(4, (float) Math.hypot(k.x - x, k.z - z))) * (j == 0 ? 1 : 0.6f);
            }
            if (m < v) { v = m; b = new Shot(x + o, z + d, c); }
        }
        return b;
    }

    private float hitLeft;

    /** A hard throw that takes a stone away and stays itself, if there is one that forgives a little error. */
    Shot hit(Sheet s, Stone at, int side, float grip) {
        Shot b = null;
        float v = 1e9f;
        int n = 25;
        float[] m = new float[n];
        for (int c = -1; c <= 1; c += 2) for (float r : new float[]{20, 26}) {
            for (int i = 0; i < n; i++) {
                Sheet a = after(s, new Shot(at.x + (i - n / 2) * 0.05f, r, c), side, grip);
                boolean there = false;
                for (Stone k : a.stones) if (k.side != side && Math.hypot(k.x - at.x, k.z - at.z) < 0.5) there = true;
                m[i] = (there ? 20 : 0) - 3 * (side == 0 ? a.count() : -a.count()) + Math.min(3, a.nearest(side)) * 0.5f;
            }
            for (int i = 1; i < n - 1; i++) {
                float q = m[i] + 0.6f * (m[i - 1] + m[i + 1]) + Math.abs(i - n / 2) * 0.005f;
                if (q < v) { v = q; b = new Shot(at.x + (i - n / 2) * 0.05f, r, c); hitLeft = m[i]; }
            }
        }
        return b;
    }

    /** Where a guard for a stone belongs: two metres before it, on the way in. */
    static float[] guard(Stone k) { float z = k.z - 2; return new float[]{k.x * z / k.z, z}; }

    /** The one idea for this position. left: throws to come after this one, so an odd number means the other side has the last. */
    Advice advise(Sheet s, int left, float grip) {
        int n = s.count();
        Stone foe = best(s, 1), me = best(s, 0);
        if (n < 0) {
            Shot h = hit(s, foe, 0, grip);
            if (hitLeft < 10 && after(s, h, 0, grip).count() >= 0) return new Advice(HIT, h, foe.x, foe.z);
            return new Advice(covered(s, foe) ? ROUND : NEARER, draw(s, 0, 13, 0, grip), 0, 13);
        }
        if (n == 0) return new Advice(MIDDLE, draw(s, 0, 13, 0, grip), 0, 13);
        if (left % 2 == 1) {
            if (me.far() < 0.5f && !covered(s, me)) { float[] g = guard(me); return new Advice(GUARD, draw(s, g[0], g[1], 0, grip), g[0], g[1]); }
            if (me.far() >= 0.5f) return new Advice(NEARER, draw(s, 0, 13, 0, grip), 0, 13);
        }
        float x = me.x > 0 ? -0.55f : 0.55f;
        return new Advice(SECOND, draw(s, x, 13, 0, grip), x, 13);
    }

    /** Whether a throw did what was advised. */
    static boolean did(Throw w) {
        if (w.advice == null) return false;
        int a = w.before.count(), b = w.after.count();
        Stone thrown = w.after.stones.size() > w.before.stones.size() ? w.after.stones.get(w.before.stones.size()) : null;
        boolean here = thrown != null && lies(thrown);
        switch (w.advice.kind) {
            case MIDDLE: return b > 0;
            case HIT: return b >= 0 && moved(w, best(w.before, 1));
            case ROUND: return b > 0 && here && w.shot.reach < 16;
            case GUARD: return b >= a && here && covered(w.after, best(w.after, 0));
            case SECOND: return b > a;
            default: return b > 0 && here && best(w.after, 0) == thrown;
        }
    }

    static boolean lies(Stone k) { return k.in && k.z >= Ice.HOG + Ice.R; }

    /** Whether a stone of the position before was taken out or pushed further from the middle. */
    private static boolean moved(Throw w, Stone k) {
        int i = w.before.stones.indexOf(k);
        if (i < 0 || i >= w.after.stones.size()) return false;
        Stone q = w.after.stones.get(i);
        return !lies(q) || q.far() > k.far() + 0.12f;
    }

    private static int sign(int v) { return v > 0 ? 1 : v < 0 ? -1 : 0; }

    private int replay(Throw w, Sheet from) {
        t.copy(from);
        t.sweep = 0; t.broom = 1;
        t.launch(w.shot, w.side, w.grip);
        t.settle();
        return sign(t.count());
    }

    /** Why an end was won: the throw after which the winner stayed in front, or the guard that kept it so. */
    Reason why(List<Throw> all) {
        int n = all.size();
        if (n == 0) return null;
        int w = sign(all.get(n - 1).after.count());
        if (w == 0) return new Reason(-1, false, 0, "No stone in the rings, so no point.");
        int at = n - 1;
        while (at > 0 && sign(all.get(at - 1).after.count()) == w) at--;
        // A guard that stopped a throw: without it, the same throw would have turned the end.
        for (int i = n - 1; i > at; i--) {
            Throw r = all.get(i);
            if (r.side == (w > 0 ? 0 : 1) || r.firstKnock < 0 || replay(r, r.before) != w) continue;
            Stone keep = best(r.before, 1 - r.side);
            for (int g = 0; g < r.before.stones.size(); g++) {
                Stone o = r.before.stones.get(g);
                if (o.side == r.side || o == keep || o.z > keep.z - 0.45f) continue;
                Sheet bare = new Sheet();
                bare.copy(r.before);
                bare.stones.remove(g);
                if (replay(r, bare) == -w) return (w > 0 ? new Reason(i, true, 3, "Your guard stopped them!") : new Reason(i, false, 4, "Their guard stopped you.")).ring(o.x, o.z);
            }
        }
        Throw d = all.get(at);
        boolean own = d.side == (w > 0 ? 0 : 1);
        int was = sign(d.before.count());
        if (!own) return w > 0 ? new Reason(at, true, 0, "Their own throw helped you.") : new Reason(at, false, 0, "Your own throw helped them.");
        if (was == -w && moved(d, best(d.before, 1 - d.side))) {
            Stone hit = best(d.before, 1 - d.side);
            if (w > 0) return new Reason(at, true, 2, "You knocked theirs away.").ring(hit.x, hit.z);
            Reason o = new Reason(at, false, 2, "They knocked yours away.").ring(hit.x, hit.z);
            if (at > 0) {
                Throw p = all.get(at - 1);
                Stone mine = best(p.before, 0);
                // Your throw before that could have been a guard: would it have held?
                if (p.side == 0 && p.before.count() > 0 && mine.far() < 0.6f && !covered(p.before, mine)) {
                    float[] g = guard(mine);
                    Sheet with = new Sheet();
                    with.copy(p.before);
                    with.stones.add(new Stone(0, g[0], g[1]));
                    if (replay(d, d.before) < 0 && replay(d, with) > 0) { o.text = "A guard here would have stopped it."; o.lesson = 3; o.missing = true; o.ring(g[0], g[1]); }
                }
            }
            return o;
        }
        return w > 0 ? new Reason(at, true, 1, "You got nearest the middle.") : new Reason(at, false, 1, "They got nearest the middle.");
    }

    // ---- After a match -------------------------------------------------------------------------------------------

    static final String[] RULE = {"Your hits just missed. Practise them?", "Only stones nearer than their best count.", "Theirs is nearest? Knock it out.", "Yours in the middle? Guard it.", "A guard in the way? Go round it.", "Last stone yours? Add one more."};

    /** Adds what went wrong in an end to a list by lesson. Only ends that were lost say anything. */
    static void faults(List<Throw> all, Reason r, int count, int[] sum) {
        if (count > 0) {
            Throw l = all.get(all.size() - 1);
            if (l.side == 0 && l.advice != null && l.advice.kind == SECOND && !did(l)) sum[5]++;
            return;
        }
        if (r != null && count < 0 && (r.lesson == 3 || r.lesson == 4)) sum[r.lesson] += 3;
        for (Throw w : all) if (w.side == 0 && w.advice != null && !did(w)) {
            // Not trying to hit is one thing, missing with it another.
            if (w.advice.kind == HIT) sum[w.shot.reach > 16 ? 0 : 2]++;
            if (w.advice.kind == ROUND) sum[4]++;
        }
    }
}
