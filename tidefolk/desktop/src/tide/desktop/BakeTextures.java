package tide.desktop;

import java.awt.image.BufferedImage;
import java.io.*;
import java.util.Random;
import java.util.zip.*;

/**
 * Makes the two repeating pictures everything is printed with, and writes them into assets/paper.bin.
 * Brush: bristle streaks, blots, cracks, pits. Paper: fibres, broad unevenness, raked lines, grain.
 */
public final class BakeTextures {
    static final int N = 512;

    static float[] noise(int seed, int cells) { return noise(seed, cells, cells); }

    static float[] noise(int seed, int cx, int cy) {
        // Gradient noise that repeats at the edges.
        Random r = new Random(seed);
        float[] gx = new float[cx * cy], gy = new float[cx * cy], o = new float[N * N];
        for (int i = 0; i < gx.length; i++) { double a = r.nextDouble() * Math.PI * 2; gx[i] = (float) Math.cos(a); gy[i] = (float) Math.sin(a); }
        for (int y = 0; y < N; y++) for (int x = 0; x < N; x++) {
            float fx = x * cx / (float) N, fy = y * cy / (float) N;
            int ix = (int) fx, iy = (int) fy;
            fx -= ix; fy -= iy;
            float u = fx * fx * fx * (fx * (fx * 6 - 15) + 10), v = fy * fy * fy * (fy * (fy * 6 - 15) + 10), s = 0;
            for (int k = 0; k < 4; k++) {
                int a = k & 1, b = k >> 1, g = (iy + b) % cy * cx + (ix + a) % cx;
                s += (gx[g] * (fx - a) + gy[g] * (fy - b)) * (a == 0 ? 1 - u : u) * (b == 0 ? 1 - v : v);
            }
            o[y * N + x] = s * 1.5f;
        }
        return o;
    }

    static float[] fbm(int seed, int cells, int octaves, float keep) {
        float[] o = new float[N * N];
        float a = 1;
        for (int i = 0; i < octaves; i++, a *= keep) { float[] n = noise(seed + i, cells << i); for (int k = 0; k < o.length; k++) o[k] += n[k] * a; }
        return o;
    }

    static float at(float[] f, int x, int y) { return f[(y & N - 1) * N + (x & N - 1)]; }

    static float smooth(float[] f, float x, float y) {
        int ix = (int) Math.floor(x), iy = (int) Math.floor(y);
        x -= ix; y -= iy;
        return (at(f, ix, iy) * (1 - x) + at(f, ix + 1, iy) * x) * (1 - y) + (at(f, ix, iy + 1) * (1 - x) + at(f, ix + 1, iy + 1) * x) * y;
    }

    /** Distance to the nearest and second nearest of scattered points. */
    static float[][] cells(int seed, int n) {
        Random r = new Random(seed);
        float[] px = new float[n * n], py = new float[n * n], a = new float[N * N], b = new float[N * N];
        for (int i = 0; i < px.length; i++) { px[i] = r.nextFloat(); py[i] = r.nextFloat(); }
        for (int y = 0; y < N; y++) for (int x = 0; x < N; x++) {
            float fx = x * n / (float) N, fy = y * n / (float) N, d0 = 9, d1 = 9;
            int ix = (int) fx, iy = (int) fy;
            for (int j = -1; j <= 1; j++) for (int i = -1; i <= 1; i++) {
                int k = (iy + j + n) % n * n + (ix + i + n) % n;
                float dx = ix + i + px[k] - fx, dy = iy + j + py[k] - fy, d = (float) Math.sqrt(dx * dx + dy * dy);
                if (d < d0) { d1 = d0; d0 = d; } else if (d < d1) d1 = d;
            }
            a[y * N + x] = d0; b[y * N + x] = d1;
        }
        return new float[][]{a, b};
    }

    /** Long thin fibres lying every which way. */
    static float[] fibres() {
        float[] o = new float[N * N];
        Random r = new Random(8);
        for (int i = 0; i < 1500; i++) {
            double x = r.nextDouble() * N, y = r.nextDouble() * N, a = r.nextDouble() * 6.283, bend = (r.nextDouble() - 0.5) * 0.05;
            int l = 25 + r.nextInt(110);
            float k = (r.nextInt(3) == 0 ? -0.55f : 0.6f) * (0.3f + 0.7f * r.nextFloat());
            for (int j = 0; j < l * 2; j++) {
                float e = k * (float) Math.sin(Math.PI * j / (l * 2));
                int ix = (int) Math.floor(x), iy = (int) Math.floor(y);
                float fx = (float) (x - ix), fy = (float) (y - iy);
                for (int q = 0; q < 4; q++) o[(iy + (q >> 1) & N - 1) * N + (ix + (q & 1) & N - 1)] += e * 0.5f * ((q & 1) == 0 ? 1 - fx : fx) * ((q >> 1) == 0 ? 1 - fy : fy);
                x += Math.cos(a) * 0.5; y += Math.sin(a) * 0.5; a += bend * 0.5 + (r.nextDouble() - 0.5) * 0.04;
            }
        }
        return o;
    }

    static byte b(float v) { return (byte) Math.max(0, Math.min(255, Math.round(v * 255))); }

    static void see(byte[] p, String f) throws IOException {
        BufferedImage im = new BufferedImage(N * 2, N * 2, BufferedImage.TYPE_INT_RGB);
        for (int c = 0; c < 4; c++) for (int i = 0; i < N * N; i++) im.setRGB(i % N + (c & 1) * N, i / N + (c >> 1) * N, (p[i * 4 + c] & 255) * 0x10101);
        javax.imageio.ImageIO.write(im, "png", new File(f));
    }

    public static void main(String[] a) throws Exception {
        byte[] brush = new byte[N * N * 4], paper = new byte[N * N * 4];
        float[] f = fbm(40, 4, 5, 0.52f), warp = fbm(60, 3, 3, 0.5f), warp2 = fbm(70, 3, 2, 0.5f), hair = fibres(), soft = fbm(300, 8, 5, 0.6f);
        float[] b0 = noise(200, 2, 24), b1 = noise(201, 3, 60), b2 = noise(202, 5, 128), b3 = noise(203, 24, 128);
        float[][] big = cells(3, 6), small = cells(4, 22);
        float[] rough = fbm(130, 5, 6, 0.5f), blot = fbm(500, 5, 6, 0.55f);
        Random r = new Random(5);
        for (int y = 0; y < N; y++) for (int x = 0; x < N; x++) {
            int i = y * N + x;
            brush[i * 4] = b(0.5f + b0[i] * 0.3f + b1[i] * 0.34f + b2[i] * 0.3f + b3[i] * 0.16f);
            brush[i * 4 + 1] = b(0.5f + blot[i] * 0.55f);
            float edge = Math.min(1, (big[1][i] - big[0][i]) * 5);
            brush[i * 4 + 2] = b(0.5f + rough[i] * 0.42f + (edge - 0.8f) * 0.3f);
            brush[i * 4 + 3] = b(1 - Math.min(1, small[0][i] * 1.35f));
            // Raked lines that bend, split and join.
            double p = y * 2 * Math.PI * 11 / N + warp[i] * 7.5 + 0.9 * Math.sin(x * 2 * Math.PI * 2 / N + warp2[i] * 4);
            paper[i * 4] = b(0.5f + hair[i] * 0.42f + soft[i] * 0.13f);
            paper[i * 4 + 1] = b(0.5f + f[i] * 0.55f);
            paper[i * 4 + 2] = b((float) (0.5 + 0.5 * Math.sin(p)));
            paper[i * 4 + 3] = b(0.5f + (r.nextFloat() + r.nextFloat() - 1) * 0.5f);
        }
        if (a.length > 1) { see(brush, a[1] + "/brush.png"); see(paper, a[1] + "/paper.png"); }
        try (DataOutputStream d = new DataOutputStream(new DeflaterOutputStream(new FileOutputStream(a[0]), new Deflater(9)))) {
            d.writeInt(N);
            // Neighbouring pixels are alike, so their differences pack much smaller.
            for (byte[] t : new byte[][]{brush, paper}) for (int ch = 0; ch < 4; ch++) { int was = 0; for (int i = 0; i < N * N; i++) { int v = t[i * 4 + ch] & 255; d.writeByte(v - was); was = v; } }
        }
    }
}
