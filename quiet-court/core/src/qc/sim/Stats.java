package qc.sim;

/** Playing attributes, each 0..1. */
public final class Stats {
    public static final int AGILITY = 0, STAMINA = 1, SERVE = 2, FOREHAND = 3, BACKHAND = 4, VOLLEY = 5, N = 6;
    public static final String[] NAMES = {"Footwork", "Stamina", "Serve", "Forehand", "Backhand", "Net play"};
    public final float[] v = new float[N];

    public Stats() {}

    public Stats(float a, float st, float se, float f, float b, float vo) {
        v[0] = a; v[1] = st; v[2] = se; v[3] = f; v[4] = b; v[5] = vo;
    }

    public Stats plus(float d) {
        Stats s = new Stats();
        for (int i = 0; i < N; i++) s.v[i] = Math.max(0.02f, Math.min(1f, v[i] + d));
        return s;
    }
}
