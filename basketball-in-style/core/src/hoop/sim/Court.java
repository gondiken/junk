package hoop.sim;

import hoop.M;
import java.util.ArrayList;

/**
 * Half a street court, in metres: x to the right, z from the baseline under the hoop towards the players. The floor is covered with
 * painted sheets. Each shows what a basket scored from it is worth; the sheet that was scored from comes off and leaves a smaller number.
 */
public final class Court {
    public static final float HOOP_Z = 1.575f, RIM = 3.05f, RING = .225f, ARC = 6.25f, CORNER = 6.05f, WIDE = 7.7f, DEEP = 11f, BOARD_Z = 1.2f, BOARD_LOW = 2.90f, BOARD_HIGH = 3.95f, BOARD_HALF = .90f;

    public static final class Sheet {
        public int id, value, first;
        /** Outline on the floor: x, z, x, z... */
        public float[] line;
        /** Where its number stands, and how tall it is. */
        public float x, z, tall;
        /** From the hoop: nearest, farthest, and the angles between which it lies, 0 straight out and growing to the right. */
        public float r0, r1, a0, a1;
        /** Grows back: how many baskets elsewhere until it is worth its first number again; 0 never. */
        public int back, waiting;
        public boolean outside() { return r0 >= CORNER - .5f; }
    }

    /** A sheet that is scored from drops to 1 at once. */
    public boolean straight;
    public final ArrayList<Sheet> sheets = new ArrayList<Sheet>();

    /** How far the three-point line is from the hoop at an angle. */
    public static float arc(float a) {
        float s = Math.abs(M.sin(a));
        return Math.abs(a) > 1.62f ? CORNER / Math.max(.2f, s) : Math.min(ARC, CORNER / Math.max(.01f, s));
    }

    /** How far the edge of the court is from the hoop at an angle. */
    static float edge(float a) {
        float s = Math.abs(M.sin(a)), c = M.cos(a), r = WIDE / Math.max(1e-4f, s);
        return c > 0 ? Math.min(r, (DEEP - HOOP_Z) / Math.max(1e-4f, c)) : Math.min(r, HOOP_Z / Math.max(1e-4f, -c));
    }

    /**
     * Lays out a court. Each ring: inner radius, outer radius, then value for each sheet from left to right. A radius of 0 for the
     * outer means the three-point line, 99 the edge of the court.
     */
    public Court(float[][] rings, int growBack) {
        for (float[] r : rings) {
            int n = r.length - 2;
            for (int i = 0; i < n; i++) {
                Sheet s = new Sheet();
                s.id = sheets.size();
                s.value = s.first = Math.round(r[i + 2]);
                s.back = growBack;
                s.r0 = r[0] < 0 ? ARC : r[0];
                s.r1 = r[1] == 0 ? ARC : r[1];
                // Corners on the outside get less of the turn, because the court is long there.
                float cut = n == 1 ? M.PI : r[0] < 0 || r[0] >= ARC ? 1.30f : 1.25f;
                s.a0 = i == 0 ? -M.PI : M.lerp(-cut, cut, i / (float) n) * (n > 3 ? .98f : .72f);
                s.a1 = i == n - 1 ? M.PI : M.lerp(-cut, cut, (i + 1) / (float) n) * (n > 3 ? .98f : .72f);
                shape(s, r[0] < 0, r[1] == 0);
                sheets.add(s);
            }
        }
    }

    private static float bound(float r, boolean line, float a) { return Math.min(edge(a), line ? arc(a) : r); }

    private static void shape(Sheet s, boolean innerLine, boolean outerLine) {
        boolean whole = s.a1 - s.a0 > 6;
        // Behind the hoop there is nothing worth drawing in fine steps.
        int n = whole ? 28 : Math.max(5, Math.round((s.a1 - s.a0) / .11f));
        float[] p;
        if (s.r0 <= .01f) {
            p = new float[(n + (whole ? 0 : 2)) * 2];
            int k = 0;
            if (!whole) { p[k++] = 0; p[k++] = HOOP_Z; }
            for (int i = 0; i < (whole ? n : n + 1); i++) k = point(p, k, M.lerp(s.a0, s.a1, i / (float) n), bound(s.r1, outerLine, M.lerp(s.a0, s.a1, i / (float) n)));
        } else {
            ArrayList<Float> q = new ArrayList<Float>();
            for (int i = 0; i <= n; i++) { float a = M.lerp(s.a0, s.a1, i / (float) n), o = bound(s.r1, outerLine, a); add(q, a, o); corner(q, a, M.lerp(s.a0, s.a1, (i + 1) / (float) n), s.r1, outerLine, i < n); }
            for (int i = n; i >= 0; i--) { float a = M.lerp(s.a0, s.a1, i / (float) n), o = bound(s.r1, outerLine, a), in = bound(s.r0, innerLine, a); if (o - in > .02f) add(q, a, in); }
            // Leaves out points where the sheet has no width.
            ArrayList<Float> t = new ArrayList<Float>();
            for (int i = 0; i < q.size(); i += 2) {
                int m = t.size();
                if (m == 0 || M.len(t.get(m - 2) - q.get(i), t.get(m - 1) - q.get(i + 1)) > .04f) { t.add(q.get(i)); t.add(q.get(i + 1)); }
            }
            p = new float[t.size()];
            for (int i = 0; i < p.length; i++) p[i] = t.get(i);
        }
        s.line = p;
        float a = whole ? 0 : M.clamp((M.clamp(s.a0, -1.42f, 1.42f) + M.clamp(s.a1, -1.42f, 1.42f)) / 2, -1.30f, 1.30f), in = whole ? .4f : bound(s.r0, innerLine, a), out = bound(s.r1, outerLine, a), r = whole ? 1.45f : (in + Math.min(out, in + 3.2f)) / 2;
        s.x = M.sin(a) * r;
        s.z = HOOP_Z + M.cos(a) * r;
        s.tall = M.clamp((Math.min(out, in + 3.2f) - in) * .62f, .8f, 1.75f);
    }

    private static void add(ArrayList<Float> q, float a, float r) {
        q.add(M.sin(a) * r);
        q.add(HOOP_Z + M.cos(a) * r);
    }

    /** Puts in the court's own corner if the edge turns between two angles. */
    private static void corner(ArrayList<Float> q, float a, float b, float r, boolean line, boolean more) {
        if (!more || line || r < 20) return;
        for (int s = -1; s <= 1; s += 2)
            for (int d = 0; d < 2; d++) {
                float x = s * WIDE, z = d == 0 ? 0 : DEEP, c = M.atan2(x, z - HOOP_Z);
                if (c > a && c < b) { q.add(x); q.add(z); }
            }
    }

    private static int point(float[] p, int k, float a, float r) {
        p[k++] = M.sin(a) * r;
        p[k++] = HOOP_Z + M.cos(a) * r;
        return k;
    }

    public static float toHoop(float x, float z) { return M.len(x, z - HOOP_Z); }
    public static float angle(float x, float z) { return M.atan2(x, z - HOOP_Z); }
    public static boolean beyond(float x, float z) { return toHoop(x, z) >= Math.min(arc(angle(x, z)), 99); }

    /** The sheet under a place. */
    public Sheet at(float x, float z) {
        float r = toHoop(x, z), a = angle(x, z);
        Sheet best = null;
        for (Sheet s : sheets) {
            float in = s.r0 >= ARC ? arc(a) : s.r0, out = s.r1 == ARC ? arc(a) : s.r1;
            if (r >= in - .001f && r < out && a >= s.a0 && a <= s.a1) return s;
            if (best == null || Math.abs(s.r0 - r) < Math.abs(best.r0 - r)) best = s;
        }
        return best;
    }

    /** A basket was scored from this sheet. Its number goes down by one, but never to nothing. */
    public void take(Sheet s) {
        for (Sheet o : sheets)
            if (o != s && o.back > 0 && o.value < o.first && --o.waiting <= 0) o.value = o.first;
        s.value = straight ? 1 : Math.max(1, s.value - 1);
        s.waiting = s.back;
    }
}
