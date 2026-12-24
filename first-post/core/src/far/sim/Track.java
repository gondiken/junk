package far.sim;

/** Where somebody was and will be, step by step, so that feet can be put where the body is going. */
public final class Track {
    private static final int W = 13;
    private float[] v = new float[W * 256];
    public int n;

    public void add(Man m) {
        if ((n + 1) * W > v.length) v = java.util.Arrays.copyOf(v, v.length * 2);
        int o = n++ * W;
        v[o] = m.x; v[o + 1] = m.z; v[o + 2] = m.face; v[o + 3] = m.hip; v[o + 4] = m.roll; v[o + 5] = m.hand; v[o + 6] = m.handX; v[o + 7] = m.handY; v[o + 8] = m.handZ; v[o + 9] = m.mood; v[o + 10] = m.vx; v[o + 11] = m.vz; v[o + 12] = m.loose;
        // Turning on the spot goes the short way round.
        if (n > 1) { float d = v[o + 2] - v[o + 2 - W]; v[o + 2] -= Math.round(d / (2 * Math.PI)) * (float) (2 * Math.PI); }
    }

    /** Forgets everything from a step on. */
    public void cut(int from) { n = Math.min(n, from); }

    private float at(int i, int c) { return v[Math.max(0, Math.min(n - 1, i)) * W + c]; }
    /** Past the last known step people are taken to run on a little and slow down. */
    private float on(int i, int c, int d) {
        if (i < n) return at(i, c);
        float t = (i - n + 1) * Flight.DT;
        return at(n - 1, c) + at(n - 1, d) * Math.min(t, 0.5f);
    }
    public float x(int i) { return on(i, 0, 10); }
    public float z(int i) { return on(i, 1, 11); }
    public float face(int i) { return at(i, 2); }
    public float hip(int i) { return at(i, 3); }
    public float roll(int i) { return at(i, 4); }
    public float hand(int i) { return at(i, 5); }
    public float handX(int i) { return at(i, 6); }
    public float handY(int i) { return at(i, 7); }
    public float handZ(int i) { return at(i, 8); }
    /** How far a body has been let go to fall as it will. */
    public float loose(int i) { return at(i, 12); }
    public int mood(int i) { return (int) at(i, 9); }
    public float vx(int i) { return i >= n ? 0 : at(i, 10); }
    public float vz(int i) { return i >= n ? 0 : at(i, 11); }
}
