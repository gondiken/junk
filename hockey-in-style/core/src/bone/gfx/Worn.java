package bone.gfx;

import bone.sim.*;

/** The picture of what skates have done to the ice: fine cuts, and under them the powder the puck really feels. */
public final class Worn {
    static final int W = 384, H = 768;
    private final byte[] data = new byte[W * H * 4];
    private final float[] cuts = new float[W * H];
    private final byte[] part = new byte[W * H * 4];
    private int low = 0, high = H - 1, turn;
    private final float[] lx = new float[32], lz = new float[32];
    private final boolean[] on = new boolean[32];
    private Rink rink;

    public void start(Rink r) {
        rink = r;
        java.util.Arrays.fill(cuts, 0);
        java.util.Arrays.fill(on, false);
        low = 0;
        high = H - 1;
    }

    /** A new sheet: wipes the cuts nearer than z to the far end. Used while the ice is swept. */
    public void sweep(float z) {
        int to = Math.max(0, Math.min(H, (int) ((z / (2 * rink.l) + 0.5f) * H)));
        for (int i = 0; i < to * W; i++) cuts[i] = 0;
        low = 0;
        high = H - 1;
    }

    /** Skate number k is now here, cutting this deep. A jump starts a new cut. */
    public void skate(int k, float x, float z, float deep) {
        if (on[k] && deep > 0.01f && U.len(x - lx[k], z - lz[k]) < 1.2f) line(lx[k], lz[k], x, z, deep);
        on[k] = true;
        lx[k] = x;
        lz[k] = z;
    }

    private void line(float ax, float az, float bx, float bz, float deep) {
        float x0 = (ax / (2 * rink.w) + 0.5f) * W - 0.5f, y0 = (az / (2 * rink.l) + 0.5f) * H - 0.5f, x1 = (bx / (2 * rink.w) + 0.5f) * W - 0.5f, y1 = (bz / (2 * rink.l) + 0.5f) * H - 0.5f;
        float l = Math.max(Math.abs(x1 - x0), Math.abs(y1 - y0));
        int n = Math.max(1, (int) Math.ceil(l * 1.5f));
        for (int i = 0; i < n; i++) {
            float t = (i + 0.5f) / n, x = x0 + (x1 - x0) * t, y = y0 + (y1 - y0) * t, d = deep * Math.min(1, l / n * 1.2f + 0.1f);
            int ix = (int) Math.floor(x), iy = (int) Math.floor(y);
            float fx = x - ix, fy = y - iy;
            dot(ix, iy, d * (1 - fx) * (1 - fy));
            dot(ix + 1, iy, d * fx * (1 - fy));
            dot(ix, iy + 1, d * (1 - fx) * fy);
            dot(ix + 1, iy + 1, d * fx * fy);
        }
    }

    private void dot(int x, int y, float d) {
        if (x < 0 || y < 0 || x >= W || y >= H) return;
        int i = y * W + x;
        cuts[i] = Math.min(1, cuts[i] + d);
        if (y < low) low = y;
        if (y > high) high = y;
    }

    int make(Gl gl) {
        low = 0;
        high = H - 1;
        fill();
        return gl.texture(W, H, 1, data, false, false);
    }

    private void fill() {
        for (int y = low; y <= high; y++) {
            float z = ((y + 0.5f) / H - 0.5f) * 2 * rink.l;
            for (int x = 0; x < W; x++) {
                int i = y * W + x;
                data[i * 4] = (byte) (int) (cuts[i] * 255);
                if ((x & 1) == 0) {
                    float wx = ((x + 1f) / W - 0.5f) * 2 * rink.w, wet = rink.pools.length == 0 ? 0 : rink.pool(wx, z);
                    data[i * 4 + 1] = (byte) (int) (wet > 0.5f ? 0 : rink.white(wx, z) * 255);
                    data[i * 4 + 2] = (byte) (int) (wet * 255);
                } else {
                    data[i * 4 + 1] = data[i * 4 - 3];
                    data[i * 4 + 2] = data[i * 4 - 2];
                }
                data[i * 4 + 3] = (byte) 255;
            }
        }
    }

    /** Sends what has changed, a few times a second. */
    void send(Gl gl, int texture) {
        if (++turn % 5 != 0 || high < low) return;
        // The powder spreads a little further than the cuts.
        low = Math.max(0, low - 24);
        high = Math.min(H - 1, high + 24);
        fill();
        int rows = high - low + 1;
        System.arraycopy(data, low * W * 4, part, 0, rows * W * 4);
        gl.patch(texture, low, W, rows, part);
        low = H;
        high = -1;
    }
}
