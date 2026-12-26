package far.gfx;

import java.util.Random;

/** The game's surfaces, made by code when it starts: grain, grass, laid rows, stone, leaves, cloth and hair. */
final class Tex {
    private Tex() {}

    static final int N = 512;

    /** Repeating soft noise, 0 to 1. */
    static float[] noise(int n, int cell, int octaves, long seed, float stretch) {
        float[] o = new float[n * n];
        float amp = 1, sum = 0;
        int cx = cell, cy = Math.max(1, Math.round(cell * stretch));
        Random r = new Random(seed);
        for (int k = 0; k < octaves && Math.max(cx, cy) <= n / 2; k++) {
            float[] g = new float[cx * cy];
            for (int i = 0; i < g.length; i++) g[i] = r.nextFloat();
            for (int y = 0; y < n; y++) {
                float v = y * cy / (float) n;
                int b = (int) v;
                float fv = v - b;
                fv = fv * fv * (3 - 2 * fv);
                for (int x = 0; x < n; x++) {
                    float u = x * cx / (float) n;
                    int a = (int) u;
                    float fu = u - a;
                    fu = fu * fu * (3 - 2 * fu);
                    int a1 = (a + 1) % cx, b1 = (b + 1) % cy;
                    float p = g[b * cx + a] * (1 - fu) + g[b * cx + a1] * fu, q = g[b1 * cx + a] * (1 - fu) + g[b1 * cx + a1] * fu;
                    o[y * n + x] += amp * (p * (1 - fv) + q * fv);
                }
            }
            sum += amp;
            amp *= 0.55f; cx *= 2; cy *= 2;
        }
        float lo = 9, hi = -9;
        for (int i = 0; i < o.length; i++) { o[i] /= sum; lo = Math.min(lo, o[i]); hi = Math.max(hi, o[i]); }
        for (int i = 0; i < o.length; i++) o[i] = (o[i] - lo) / (hi - lo);
        return o;
    }

    private static void line(float[] o, int n, float x0, float y0, float x1, float y1, float w, float a, float b) {
        float dx = x1 - x0, dy = y1 - y0, l2 = dx * dx + dy * dy;
        int r = (int) (w + 2);
        for (int y = (int) (Math.min(y0, y1) - r); y <= Math.max(y0, y1) + r; y++) for (int x = (int) (Math.min(x0, x1) - r); x <= Math.max(x0, x1) + r; x++) {
            float t = Math.max(0, Math.min(1, ((x - x0) * dx + (y - y0) * dy) / l2)), ex = x - x0 - dx * t, ey = y - y0 - dy * t;
            float c = Math.max(0, Math.min(1, w * (1 - t * 0.8f) + 0.5f - (float) Math.sqrt(ex * ex + ey * ey)));
            int i = (y % n + n) % n * n + (x % n + n) % n;
            o[i] += (a + (b - a) * t - o[i]) * c;
        }
    }

    static byte[] ground() {
        int n = N;
        float[] grain = noise(n, 8, 6, 1, 1), soft = noise(n, 4, 3, 2, 1), big = noise(n, 6, 5, 3, 1), big2 = noise(n, 10, 4, 7, 1);
        float[] grass = new float[n * n], rows = new float[n * n];
        java.util.Arrays.fill(grass, 0.18f);
        Random r = new Random(5);
        // Blades lying every which way, the later ones on top and lighter.
        for (int i = 0; i < 9000; i++) {
            float x = r.nextFloat() * n, y = r.nextFloat() * n, l = 9 + r.nextFloat() * 14, h = i / 9000f, v = 0.16f + 0.62f * h + r.nextFloat() * 0.24f;
            double t = -Math.PI / 2 + (r.nextFloat() - 0.5f) * 2.0f;
            line(grass, n, x, y, x + (float) Math.cos(t) * l, y + (float) Math.sin(t) * l, 1.0f, v * 0.62f, Math.min(1, v));
        }
        // Rows of tiles: each a little different, dark under the edge, light on it.
        int rn = 16, cn = 8;
        float[] tone = new float[rn * cn];
        for (int i = 0; i < tone.length; i++) tone[i] = r.nextFloat();
        for (int y = 0; y < n; y++) for (int x = 0; x < n; x++) {
            int j = y * rn / n;
            float fy = y * rn / (float) n - j, u = x * cn / (float) n + (j % 2) * 0.5f;
            int i = (int) u;
            float fx = u - i, t = 0.36f + 0.30f * tone[j * cn + i % cn];
            t += 0.14f * (fy - 0.5f) + (fy > 0.86f ? 0.12f : 0) - (fy < 0.12f ? 0.34f * (1 - fy / 0.12f) : 0);
            if (fx < 0.035f || fx > 0.965f) t -= 0.22f;
            rows[y * n + x] = Math.max(0, Math.min(1, t + (grain[y * n + x] - 0.5f) * 0.25f));
        }
        byte[] o = new byte[n * n * 4];
        for (int i = 0; i < n * n; i++) {
            float ridge = 1 - Math.abs(big[i] * 2 - 1), ridge2 = 1 - Math.abs(big2[i] * 2 - 1);
            float stone = 0.62f + 0.25f * (soft[i] - 0.5f) - 0.55f * (float) Math.pow(ridge, 9) - 0.30f * (float) Math.pow(ridge2, 11) + 0.45f * (grain[i] - 0.5f);
            o[i * 4] = b(grain[i]); o[i * 4 + 1] = b(grass[i]); o[i * 4 + 2] = b(rows[i]); o[i * 4 + 3] = b(stone);
        }
        return o;
    }

    private static byte b(float v) { return (byte) Math.max(0, Math.min(255, Math.round(v * 255))); }

    /** Four cut-outs: a spray of leaves, a tuft of grass, blossom, a needled branch. Red is brightness, green marks petals, alpha is the cut. */
    static byte[] leaves() {
        int n = 512, h = n / 2;
        float[] lum = new float[n * n], pet = new float[n * n], al = new float[n * n];
        Random r = new Random(9);
        java.util.Arrays.fill(lum, 0.5f);
        for (int i = 0; i < 95; i++) {
            double t = r.nextDouble() * Math.PI * 2;
            float d = (float) Math.sqrt(r.nextFloat()) * 88, x = h / 2f + (float) Math.cos(t) * d, y = h / 2f + (float) Math.sin(t) * d;
            leaf(lum, al, n, x, y, t + (r.nextFloat() - .5f) * 1.6, 26 + r.nextFloat() * 14, 8.5f + r.nextFloat() * 3, 0.32f + 0.55f * i / 95f, h, 0);
        }
        for (int i = 0; i < 46; i++) {
            float x = h + h * (0.18f + 0.64f * r.nextFloat()), lean = (x - h * 1.5f) * 0.55f + (r.nextFloat() - .5f) * 60, l = h * (0.45f + 0.5f * r.nextFloat());
            blade(lum, al, n, x, h - 1, x + lean, h - l, 5.5f, 0.35f + 0.5f * r.nextFloat(), h);
        }
        for (int i = 0; i < 40; i++) {
            double t = r.nextDouble() * Math.PI * 2;
            float d = (float) Math.sqrt(r.nextFloat()) * 92, x = h / 2f + (float) Math.cos(t) * d, y = h * 1.5f + (float) Math.sin(t) * d;
            leaf(lum, al, n, x, y, t, 24, 7, 0.3f + 0.3f * i / 40f, h, h);
        }
        for (int i = 0; i < 34; i++) {
            double t = r.nextDouble() * Math.PI * 2;
            float d = (float) Math.sqrt(r.nextFloat()) * 88, x = h / 2f + (float) Math.cos(t) * d, y = h * 1.5f + (float) Math.sin(t) * d, s = 11 + r.nextFloat() * 6;
            for (int k = 0; k < 5; k++) { double a = t + k * Math.PI * 2 / 5; dot(lum, pet, al, n, x + (float) Math.cos(a) * s * .62f, y + (float) Math.sin(a) * s * .62f, s * .56f, 0.62f + 0.35f * i / 34f, 1); }
            dot(lum, pet, al, n, x, y, s * .30f, 1f, 0.5f);
        }
        // A branch hanging down: needles off a middle stem.
        for (int s = 0; s < 7; s++) {
            float len = h * (0.92f - Math.abs(s - 3) * 0.13f), ex = h * 1.5f + (s - 3) * 34;
            for (int i = 0; i < 58; i++) {
                float u = i / 58f, x = h * 1.5f + (ex - h * 1.5f) * u, y = h + 6 + len * u * 0.94f, k = i % 2 == 0 ? 1 : -1;
                blade(lum, al, n, x, y, x + k * (16 - 8 * u) + (r.nextFloat() - .5f) * 5, y + 17, 2.3f, 0.30f + 0.45f * r.nextFloat() + 0.2f * u, n);
            }
        }
        byte[] o = new byte[n * n * 4];
        for (int i = 0; i < n * n; i++) { o[i * 4] = b(lum[i]); o[i * 4 + 1] = b(pet[i]); o[i * 4 + 2] = 0; o[i * 4 + 3] = b(al[i]); }
        return o;
    }

    private static void leaf(float[] lum, float[] al, int n, float x, float y, double t, float l, float w, float v, int h, int y0) {
        float c = (float) Math.cos(t), s = (float) Math.sin(t);
        for (int j = (int) (y - l); j <= y + l; j++) for (int i = (int) (x - l); i <= x + l; i++) {
            if (i < 2 || i >= h - 2 || j < y0 + 2 || j >= y0 + h - 2) continue;
            float u = ((i - x) * c + (j - y) * s) / l * 2, q = (-(i - x) * s + (j - y) * c) / w * 2;
            if (Math.abs(u) > 1) continue;
            float e = (float) Math.pow(1 - u * u, 0.75) * (1 - 0.25f * u) - Math.abs(q), a = Math.max(0, Math.min(1, e * w * 0.5f + 0.5f));
            float z = v + 0.10f * u + (q > 0 ? 0.07f : -0.05f) - (Math.abs(q) < 0.10f ? 0.10f : 0);
            int k = j * n + i;
            lum[k] += (z - lum[k]) * a; al[k] = Math.max(al[k], a);
        }
    }

    private static void blade(float[] lum, float[] al, int n, float x0, float y0, float x1, float y1, float w, float v, int lim) {
        float dx = x1 - x0, dy = y1 - y0, l2 = dx * dx + dy * dy;
        for (int y = (int) (Math.min(y0, y1) - w); y <= Math.max(y0, y1) + w; y++) for (int x = (int) (Math.min(x0, x1) - w - 14); x <= Math.max(x0, x1) + w + 14; x++) {
            if (x < n / 2 + 1 || x >= n - 1 || y < lim - n / 2 + 1 || y >= lim - 1 || y < 0) continue;
            float t = Math.max(0, Math.min(1, ((x - x0) * dx + (y - y0) * dy) / l2)), ex = x - x0 - dx * t - 9 * (float) Math.sin(t * 2.6) * Math.signum(dx) * (l2 > 3000 ? 1 : 0), ey = y - y0 - dy * t;
            float a = Math.max(0, Math.min(1, w * (1 - t * t) + 0.4f - (float) Math.sqrt(ex * ex + ey * ey)));
            int k = y * n + x;
            float z = v * (0.45f + 0.65f * t);
            lum[k] += (z - lum[k]) * a; al[k] = Math.max(al[k], a);
        }
    }

    private static void dot(float[] lum, float[] pet, float[] al, int n, float x, float y, float r, float v, float p) {
        for (int j = (int) (y - r - 1); j <= y + r + 1; j++) for (int i = (int) (x - r - 1); i <= x + r + 1; i++) {
            if (i < 1 || i >= n / 2 - 1 || j < n / 2 + 1 || j >= n - 1) continue;
            float d = (float) Math.hypot(i - x, j - y), a = Math.max(0, Math.min(1, r - d + 0.5f));
            int k = j * n + i;
            lum[k] += (v * (1.02f - 0.28f * d / r) - lum[k]) * a; pet[k] += (p - pet[k]) * a; al[k] = Math.max(al[k], a);
        }
    }

    /** Knitted weave, folds as a height, strands of hair, and the fine unevenness of skin. */
    static byte[] cloth() {
        int n = 256;
        float[] f = noise(n, 3, 3, 21, 1.6f), hair = noise(n, 40, 3, 22, 0.05f), pore = noise(n, 16, 4, 23, 1);
        byte[] o = new byte[n * n * 4];
        for (int y = 0; y < n; y++) for (int x = 0; x < n; x++) {
            int i = y * n + x;
            float a = (float) Math.abs(Math.sin(x * Math.PI * 32 / n)), c = (float) Math.abs(Math.sin((y + 4 * a) * Math.PI * 32 / n));
            // Folds are creases: a rounded top, a tight valley.
            float e = 1 - Math.abs(f[i] * 2 - 1);
            o[i * 4] = b(0.35f + 0.65f * a * c); o[i * 4 + 1] = b(0.35f * f[i] + 0.65f * (1 - e * e)); o[i * 4 + 2] = b(hair[i]); o[i * 4 + 3] = b(pore[i]);
        }
        return o;
    }

    /** The ten figures in even cells, five across, copied from the lettering so shirts can carry numbers. */
    static byte[] digits(Ui.Font f) {
        int n = 256;
        byte[] o = new byte[n * n * 4];
        float cw = n / 5f, ch = n / 2f;
        float wide = 1, tall = 1;
        for (int d = 0; d < 10; d++) if (f.g[1]['0' + d] != null) { wide = Math.max(wide, f.g[1]['0' + d][2]); tall = Math.max(tall, f.g[1]['0' + d][3]); }
        for (int d = 0; d < 10; d++) {
            float[] g = f.g[1]['0' + d];
            if (g == null) continue;
            float k = Math.min(cw * 1.02f / wide, ch / tall), x0 = d % 5 * cw + (cw - g[2] * k) / 2, y0 = d / 5 * ch + (ch - g[3] * k) / 2;
            for (int y = 0; y < g[3] * k; y++) for (int x = 0; x < g[2] * k; x++) {
                int sx = Math.min(f.tw - 1, (int) (g[0] + x / k)), sy = Math.min(f.th - 1, (int) (g[1] + y / k)), tx = Math.min(f.tw - 1, sx + 1), ty = Math.min(f.th - 1, sy + 1);
                float u = g[0] + x / k - sx, v = g[1] + y / k - sy;
                float a = (f.pixels[sy * f.tw + sx] & 255) * (1 - u) * (1 - v) + (f.pixels[sy * f.tw + tx] & 255) * u * (1 - v) + (f.pixels[ty * f.tw + sx] & 255) * (1 - u) * v + (f.pixels[ty * f.tw + tx] & 255) * u * v;
                int i = ((int) (y0 + y) * n + (int) (x0 + x)) * 4;
                if (i >= 0 && i + 3 < o.length) o[i] = o[i + 1] = o[i + 2] = o[i + 3] = (byte) (int) a;
            }
        }
        return o;
    }
}
