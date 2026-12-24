package cut.gfx;

/** A string of points that hang on to each other: kite tails and cut lines. */
public final class Rope {
    public final int n;
    public final float[] x, y;
    private final float[] ox, oy;
    public float link;

    public Rope(int n, float link) {
        this.n = n;
        this.link = link;
        x = new float[n]; y = new float[n]; ox = new float[n]; oy = new float[n];
    }

    public void put(float px, float py, float dx, float dy) {
        for (int i = 0; i < n; i++) {
            x[i] = ox[i] = px + dx * link * i;
            y[i] = oy[i] = py + dy * link * i;
        }
    }

    /** Takes over a line that was already lying somewhere. */
    public void take(float[] lx, float[] ly, int from, int to) {
        float l = 0;
        for (int i = 0; i < n; i++) {
            float f = from + (to - from) * i / (n - 1f);
            int a = Math.max(0, Math.min(lx.length - 2, (int) f));
            f -= a;
            x[i] = ox[i] = lx[a] + (lx[a + 1] - lx[a]) * f;
            y[i] = oy[i] = ly[a] + (ly[a + 1] - ly[a]) * f;
            if (i > 0) l += Math.sqrt((x[i] - x[i - 1]) * (x[i] - x[i - 1]) + (y[i] - y[i - 1]) * (y[i] - y[i - 1]));
        }
        link = l / (n - 1);
    }

    /** Pulls the end along to x, y; the rest follows, slowed by the air and drawn by ax, ay. */
    public void step(float px, float py, float ax, float ay, float air, float dt, boolean held) {
        float k = (float) Math.exp(-air * dt), m = 1.2f * dt * 60 * link + 0.4f;
        for (int i = 0; i < n; i++) {
            float vx = Math.max(-m, Math.min(m, (x[i] - ox[i]) * k)), vy = Math.max(-m, Math.min(m, (y[i] - oy[i]) * k));
            ox[i] = x[i];
            oy[i] = y[i];
            x[i] += vx + ax * dt * dt;
            y[i] += vy + ay * dt * dt;
        }
        for (int q = 0; q < 6; q++) {
            if (held) { x[0] = px; y[0] = py; }
            for (int i = 1; i < n; i++) {
                float dx = x[i] - x[i - 1], dy = y[i] - y[i - 1], d = (float) Math.sqrt(dx * dx + dy * dy);
                if (d < 1e-5f) continue;
                float f = (d - link) / d, a = i == 1 && held ? 0 : 0.35f;
                x[i - 1] += dx * f * a;
                y[i - 1] += dy * f * a;
                x[i] -= dx * f * (1 - a);
                y[i] -= dy * f * (1 - a);
            }
        }
    }
}
