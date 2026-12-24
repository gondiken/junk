package knot.gfx;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.zip.Inflater;

/**
 * How a figure holds itself, in units of its height: hips (place and turn), chest and head (turn), wrists and the way the elbows
 * point (seen from the chest), ankles, feet, the way the knees point (seen from the hips), and which way the club hangs.
 */
public final class Pose {
    private Pose() {}
    public static final int N = 50, HIP = 0, HIPQ = 3, CHESTQ = 7, HEADQ = 11, HAND = 15, ELBOW = 21, FOOT = 27, FOOTQ = 33, KNEE = 41, CLUB = 47;

    public static final int SWING = 0, PUTT = 1, WALK = 2, WAIT = 3, CALM = 4, GLAD = 5, PROUD = 6, SAD = 7, UPSET = 8, LAUGH = 9;

    /** One recorded movement (art/moves.py). */
    public static final class Clip {
        public int n, address, top, hit;
        public float fps, speed;
        float[][] f;
        public float seconds() { return n / fps; }
        /** The pose at frame q, between recorded ones; round starts over at the end. */
        public void at(float[] o, float q, boolean round) {
            if (round) q -= (float) Math.floor(q / n) * n; else q = Math.max(0, Math.min(n - 1.001f, q));
            int i = Math.min(n - 1, (int) q), j = i + 1 < n ? i + 1 : round ? 0 : i;
            mix(o, f[i], f[j], q - i);
        }
    }

    /** All movements; read once and shared. */
    public static Clip[] read(byte[] file) {
        ByteBuffer b = ByteBuffer.wrap(inflate(file)).order(ByteOrder.LITTLE_ENDIAN);
        Clip[] c = new Clip[b.getInt()];
        for (int i = 0; i < c.length; i++) {
            Clip a = c[i] = new Clip();
            a.n = b.getInt(); a.fps = b.getFloat(); a.speed = b.getFloat(); a.address = b.getInt(); a.top = b.getInt(); a.hit = b.getInt(); b.getInt();
            a.f = new float[a.n][N];
            for (float[] v : a.f) for (int k = 0; k < N; k++) v[k] = b.getShort() / 10000f;
        }
        return c;
    }

    static byte[] inflate(byte[] file) {
        int n = ByteBuffer.wrap(file).order(ByteOrder.LITTLE_ENDIAN).getInt();
        byte[] o = new byte[n];
        Inflater z = new Inflater();
        z.setInput(file, 4, file.length - 4);
        try {
            int at = 0;
            while (at < n) { int k = z.inflate(o, at, n - at); if (k <= 0) throw new RuntimeException("short file"); at += k; }
        } catch (java.util.zip.DataFormatException e) { throw new RuntimeException(e); }
        z.end();
        return o;
    }

    /** o becomes a turned t of the way to b. o may be a. */
    public static void mix(float[] o, float[] a, float[] b, float t) {
        for (int k = 0; k < N; ) {
            if (k >= HIPQ && k < HAND || k >= FOOTQ && k < KNEE) {
                float s = a[k] * b[k] + a[k + 1] * b[k + 1] + a[k + 2] * b[k + 2] + a[k + 3] * b[k + 3] < 0 ? -t : t, l = 0;
                for (int i = k; i < k + 4; i++) { o[i] = a[i] * (1 - t) + b[i] * s; l += o[i] * o[i]; }
                l = (float) Math.sqrt(l) + 1e-9f;
                for (int i = k; i < k + 4; i++) o[i] /= l;
                k += 4;
            } else { o[k] = a[k] + (b[k] - a[k]) * t; k++; }
        }
    }

    /** Turns part q (a place of four numbers) by a degrees-free angle about an axis, seen from the figure. */
    public static void turn(float[] p, int q, float x, float y, float z, float a) {
        float s = (float) Math.sin(a / 2), w = (float) Math.cos(a / 2), bw = p[q], bx = p[q + 1], by = p[q + 2], bz = p[q + 3];
        x *= s; y *= s; z *= s;
        p[q] = w * bw - x * bx - y * by - z * bz;
        p[q + 1] = w * bx + x * bw + y * bz - z * by;
        p[q + 2] = w * by - x * bz + y * bw + z * bx;
        p[q + 3] = w * bz + x * by - y * bx + z * bw;
    }
}
