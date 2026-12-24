package cut.sim;

/**
 * Listens for a beat in what a finger does. Circles, strokes up and down, figures of eight: whatever comes round again and again can
 * be read, and a rival who has read it is ready each time. Someone who looks and answers never repeats for long.
 */
public final class Rhythm {
    private static final int N = 340, FEW = 7, MOST = 145;
    private static final float EACH = 0.1f;
    private final float[] x = new float[N], y = new float[N];
    private int n;
    private float wait;
    /** 0 for no pattern, 1 for a steady beat; it takes a few rounds to notice and as long to forget. */
    public float sure;
    /** How alike the last rounds were, and how long one takes, in seconds. */
    public float like, round;

    public void hear(float px, float py, float dt) {
        wait -= dt;
        if (wait > 0) return;
        wait += EACH;
        x[n % N] = px;
        y[n % N] = py;
        n++;
        if (n % 3 == 0) listen();
        float to = Kite.clamp((like - 0.62f) / 0.22f, 0, 1);
        sure += (to - sure) * EACH * (to > sure ? 0.7f : 0.35f);
    }

    private void listen() {
        like = 0;
        boolean fell = false;
        for (int lag = FEW; lag <= MOST; lag++) {
            int w = Math.max(30, Math.min(lag * 5 / 4, 60 + lag / 2));
            if (n < w + lag || w + lag > N) break;
            float ax = 0, ay = 0, bx = 0, by = 0;
            for (int i = 1; i <= w; i++) {
                int a = (n - i) % N, b = (n - i - lag) % N;
                ax += x[a]; ay += y[a]; bx += x[b]; by += y[b];
            }
            ax /= w; ay /= w; bx /= w; by /= w;
            float ab = 0, aa = 0, bb = 0;
            for (int i = 1; i <= w; i++) {
                int a = (n - i) % N, b = (n - i - lag) % N;
                float ux = x[a] - ax, uy = y[a] - ay, vx = x[b] - bx, vy = y[b] - by;
                ab += ux * vx + uy * vy;
                aa += ux * ux + uy * uy;
                bb += vx * vx + vy * vy;
            }
            float c = aa < w * 0.08f || bb < w * 0.08f ? 0 : 2 * ab / (aa + bb);
            // Anything smooth is like itself a moment ago: first it must have been somewhere else.
            if (c < 0.25f) fell = true;
            if (fell && c > like) { like = c; round = lag * EACH; }
        }
        // The same way back: circles left, then circles right, as if a film ran backwards.
        for (int c = 14; c <= 60 && 2 * c < Math.min(n, N); c += 2) {
            float mx = 0, my = 0;
            for (int j = -c + 1; j < c; j++) { mx += x[(n - c + j) % N]; my += y[(n - c + j) % N]; }
            mx /= 2 * c - 1; my /= 2 * c - 1;
            float ab = 0, aa = 0;
            for (int j = 1; j < c; j++) {
                int a = (n - c + j) % N, b = (n - c - j) % N;
                float ux = x[a] - mx, uy = y[a] - my, vx = x[b] - mx, vy = y[b] - my;
                ab += ux * vx + uy * vy;
                aa += (ux * ux + uy * uy + vx * vx + vy * vy) / 2;
            }
            float r = aa < c * 0.08f ? 0 : ab / aa;
            if (r > like) { like = r; round = 2 * c * EACH; }
        }
    }
}
