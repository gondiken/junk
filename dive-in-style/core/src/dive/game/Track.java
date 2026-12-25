package dive.game;

import dive.sim.*;

/** A dive kept as a few moments, to be painted on a trophy. */
public final class Track {
    public static final int MOST = 40, FIELDS = 4 + Body.N;
    public final float[][] at = new float[MOST][FIELDS];
    public int n, points;
    public float high;
    private float next;

    public void clear() {
        n = 0;
        next = 0;
        points = 0;
    }

    /** Called through the flight; keeps a moment every fifteenth of a second. */
    public void see(Dive d) {
        high = d.spot.high;
        if (d.state != Dive.AIR && n == 0 || d.state == Dive.UP || n >= MOST) return;
        if (d.state == Dive.AIR && d.t < next) return;
        if (d.state == Dive.UNDER && d.t > 0.05f) return;
        next = d.t + 0.066f;
        float[] o = at[n++];
        o[0] = d.x;
        o[1] = d.y;
        o[2] = d.roll;
        o[3] = d.yaw;
        System.arraycopy(d.body.now, 0, o, 4, Body.N);
    }

    public void copy(Track t) {
        n = t.n;
        points = t.points;
        high = t.high;
        for (int i = 0; i < n; i++) System.arraycopy(t.at[i], 0, at[i], 0, FIELDS);
    }

    /** Keeps at most eight moments, evenly spread. */
    public String write() {
        StringBuilder b = new StringBuilder();
        int m = Math.min(8, n);
        b.append(m).append(' ').append(points).append(' ').append(Math.round(high * 100));
        for (int i = 0; i < m; i++) for (float v : at[m < 2 ? 0 : i * (n - 1) / (m - 1)]) b.append(' ').append(Math.round(v * 100));
        return b.toString();
    }

    public void read(String s) {
        String[] p = s.trim().split(" ");
        int m = Math.min(8, Integer.parseInt(p[0]));
        if (p.length < 3 + m * FIELDS) return;
        points = Integer.parseInt(p[1]);
        high = Integer.parseInt(p[2]) / 100f;
        for (int i = 0; i < m; i++) for (int k = 0; k < FIELDS; k++) at[i][k] = Integer.parseInt(p[3 + i * FIELDS + k]) / 100f;
        n = m;
    }
}
