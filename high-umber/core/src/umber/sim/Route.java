package umber.sim;

import java.util.ArrayList;
import java.util.List;

/** One climb: its holds from the ground up, the rings the rope runs through, and the outline of the rock. */
public final class Route {
    public final List<Hold> holds = new ArrayList<Hold>();
    /** Rings: x, y, and the four holds of the stance beside each (left hand, right hand, left foot, right foot). */
    public final List<float[]> rings = new ArrayList<float[]>();
    public final List<Hold[]> stances = new ArrayList<Hold[]>();
    public float height;
    public int seed;
    /** The middle of the rock at each metre, and half its width there. */
    public float[] middle = {0}, half = {2};
    public Hold top;
    /** The strongest gust, in metres a second each second; 0 where the air is still. */
    public float wind;
    /** Water running down the rock: half its width, then where it is at every half metre from the ground up. */
    public final List<float[]> streams = new ArrayList<float[]>();

    public static float stream(float[] s, float y) {
        float p = Math.max(0, Math.min(s.length - 2.001f, y * 2));
        int i = (int) p;
        float t = p - i;
        t = t * t * (3 - 2 * t);
        return s[1 + i] + (s[2 + i] - s[1 + i]) * t;
    }

    private static float at(float[] a, float y) {
        float p = Math.max(0, Math.min(a.length - 1.001f, y));
        int i = (int) p;
        float t = p - i;
        t = t * t * (3 - 2 * t);
        return a.length == 1 ? a[0] : a[i] + (a[i + 1] - a[i]) * t;
    }

    public float middle(float y) { return at(middle, y); }
    public float left(float y) { return at(middle, y) - at(half, y) - rough(y, 0.7f); }
    public float right(float y) { return at(middle, y) + at(half, y) + rough(y, 3.1f); }

    /** Small steps in the outline. */
    private float rough(float y, float p) {
        float a = y * 2.3f + p + seed, s = (float) Math.sin(a), t = (float) Math.sin(a * 2.7f + 1);
        return 0.09f * Math.signum(s) * (float) Math.sqrt(Math.abs(s)) + 0.05f * t;
    }

    public Hold[] start() { return stances.get(0); }

    /** The hold that a point belongs to, or null. */
    public Hold near(float x, float y, float within) {
        Hold best = null;
        float d = within;
        for (int i = 0; i < holds.size(); i++) {
            float q = holds.get(i).distance(x, y);
            if (q < d) {
                d = q;
                best = holds.get(i);
            }
        }
        return best;
    }

    // ---- As text: numbers are centimetres --------------------------------------------------------------------------

    private static int cm(float v) { return Math.round(v * 100); }

    public String write() {
        StringBuilder b = new StringBuilder();
        b.append(cm(height)).append(' ').append(seed);
        if (wind > 0) b.append(' ').append(cm(wind));
        b.append('|');
        for (int i = 0; i < middle.length; i++) b.append(i > 0 ? " " : "").append(cm(middle[i])).append(' ').append(cm(half[i]));
        b.append('|');
        for (int i = 0; i < holds.size(); i++) {
            Hold h = holds.get(i);
            if (i > 0) b.append(',');
            b.append(h.type).append(' ').append(cm(h.moves() ? h.px : h.x)).append(' ').append(cm(h.moves() ? h.py : h.y)).append(' ')
                .append(cm(h.moves() ? 0 : h.nx)).append(' ').append(cm(h.moves() ? 1 : h.ny)).append(' ').append(cm(h.moves() ? h.length : h.wide));
            if (h.trait != Hold.FIRM) b.append(' ').append(h.trait);
        }
        b.append('|');
        for (int i = 0; i < rings.size(); i++) {
            float[] r = rings.get(i);
            Hold[] s = stances.get(i);
            if (i > 0) b.append(',');
            b.append(cm(r[0])).append(' ').append(cm(r[1]));
            for (int k = 0; k < 4; k++) b.append(' ').append(s[k] == null ? -1 : holds.indexOf(s[k]));
        }
        if (!streams.isEmpty()) b.append('|');
        for (int i = 0; i < streams.size(); i++) {
            if (i > 0) b.append(',');
            for (int k = 0; k < streams.get(i).length; k++) b.append(k > 0 ? " " : "").append(cm(streams.get(i)[k]));
        }
        return b.toString();
    }

    private static float[] numbers(String s) {
        String[] p = s.trim().split(" ");
        float[] v = new float[p.length];
        for (int i = 0; i < v.length; i++) v[i] = Integer.parseInt(p[i]);
        return v;
    }

    public static Route read(String line) {
        Route r = new Route();
        String[] part = line.trim().split("\\|");
        float[] v = numbers(part[0]);
        r.height = v[0] / 100;
        r.seed = (int) v[1];
        if (v.length > 2) r.wind = v[2] / 100;
        v = numbers(part[1]);
        r.middle = new float[v.length / 2];
        r.half = new float[v.length / 2];
        for (int i = 0; i < r.middle.length; i++) {
            r.middle[i] = v[2 * i] / 100;
            r.half[i] = v[2 * i + 1] / 100;
        }
        int n = 0;
        for (String s : part[2].split(",")) {
            v = numbers(s);
            int seed = r.seed * 31 + n++;
            Hold h = v[0] == Hold.ROOT ? Hold.root(v[1] / 100, v[2] / 100, v[5] / 100, seed)
                : new Hold((int) v[0], v[1] / 100, v[2] / 100, v[3], v[4], v[5] / 100, seed);
            if (v.length > 6) h.trait = (int) v[6];
            r.holds.add(h);
            if (h.type == Hold.TOP) r.top = h;
        }
        for (String s : part[3].split(",")) {
            v = numbers(s);
            r.rings.add(new float[]{v[0] / 100, v[1] / 100});
            Hold[] st = new Hold[4];
            for (int k = 0; k < 4; k++) st[k] = v[2 + k] < 0 ? null : r.holds.get((int) v[2 + k]);
            r.stances.add(st);
        }
        if (part.length > 4) for (String s : part[4].split(",")) {
            v = numbers(s);
            for (int k = 0; k < v.length; k++) v[k] /= 100;
            r.streams.add(v);
        }
        return r;
    }
}
