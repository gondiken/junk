package dig.gfx;

import java.util.Random;

/** Two small patterns that repeat: one where every point is its own grain, one soft and cloudy. */
public final class Noise {
    private Noise() {}
    public static byte[] grains() {
        byte[] b = new byte[256 * 256 * 4];
        new Random(3).nextBytes(b);
        return b;
    }
    public static byte[] soft() {
        byte[] b = new byte[256 * 256 * 4];
        for (int c = 0; c < 4; c++) {
            float[] v = new float[65536];
            float amp = 1;
            for (int n = c == 0 ? 16 : 6; n <= 128; n *= 2, amp *= c == 0 ? 0.6f : 0.38f) {
                Random r = new Random(77 * c + n);
                float[] k = new float[n * n];
                for (int i = 0; i < k.length; i++) k[i] = r.nextFloat();
                for (int y = 0; y < 256; y++) for (int x = 0; x < 256; x++) {
                    float fx = x * n / 256f, fy = y * n / 256f;
                    int ix = (int) fx, iy = (int) fy;
                    fx -= ix; fy -= iy;
                    fx = fx * fx * (3 - 2 * fx); fy = fy * fy * (3 - 2 * fy);
                    float a = k[iy * n + ix], d = k[iy * n + (ix + 1) % n], e = k[(iy + 1) % n * n + ix], f = k[(iy + 1) % n * n + (ix + 1) % n];
                    v[y * 256 + x] += amp * ((a + (d - a) * fx) * (1 - fy) + (e + (f - e) * fx) * fy);
                }
            }
            float lo = 9, hi = -9;
            for (float q : v) { lo = Math.min(lo, q); hi = Math.max(hi, q); }
            for (int i = 0; i < v.length; i++) b[i * 4 + c] = (byte) ((v[i] - lo) / (hi - lo) * 255);
        }
        return b;
    }
}
