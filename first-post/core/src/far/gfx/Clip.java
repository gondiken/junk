package far.gfx;

import java.io.*;
import java.util.ArrayList;
import java.util.List;

/**
 * A few seconds of somebody who was recorded doing something: waiting, being pleased, sulking, kicking a football. Made by
 * art/motion/clips.py. Each moment is W numbers: hips (x, y, z in legs), turns of pelvis, chest and head as quaternions, for either arm
 * the ways the upper arm, the forearm and the bend of the elbow point as seen from the chest, for either foot place, turn and toes.
 */
final class Clip {
    static final int IDLE = 0, READY = 1, CHEER = 2, RUNJOY = 3, SULK = 4, TRUDGE = 5, KICK = 6, LAUGH = 7, KINDS = 8;
    static final int ROOT = 0, PELVIS = 3, CHEST = 7, HEAD = 11, ARM = 15, FOOT = 33, W = 43;
    /** Moments a second. */
    static final float RATE = 30;
    /** How many moments, and at which one a boot meets the ball. */
    int n, hit;
    private short[] v;

    /** The packed file; read from the folder of assets when nobody has set it. */
    public static byte[] file;
    private static Clip[][] all;

    static synchronized Clip[] of(int kind) {
        if (all == null) try {
            InputStream s = file != null ? new ByteArrayInputStream(file) : new BufferedInputStream(new FileInputStream("assets/clips.bin"));
            DataInputStream in = new DataInputStream(s);
            List<List<Clip>> l = new ArrayList<List<Clip>>();
            for (int i = 0; i < KINDS; i++) l.add(new ArrayList<Clip>());
            for (int i = in.readUnsignedShort(); i > 0; i--) {
                Clip c = new Clip();
                List<Clip> to = l.get(in.readUnsignedByte());
                c.n = in.readUnsignedShort(); c.hit = in.readUnsignedByte();
                byte[] b = new byte[c.n * W * 2];
                in.readFully(b);
                c.v = new short[c.n * W];
                for (int j = 0; j < c.v.length; j++) c.v[j] = (short) (b[j * 2] << 8 | b[j * 2 + 1] & 255);
                to.add(c);
            }
            in.close();
            all = new Clip[KINDS][];
            for (int i = 0; i < KINDS; i++) all[i] = l.get(i).toArray(new Clip[0]);
            file = null;
        } catch (IOException e) { throw new RuntimeException(e); }
        return all[kind];
    }

    /** The moment at a place between two of them, the other way round for a left-footed player. */
    void at(float t, boolean mirror, float[] o) {
        t = Math.max(0, Math.min(n - 1.001f, t));
        int i = (int) t * W;
        float q = t - (int) t;
        for (int j = 0; j < W; j++) o[j] = (v[i + j] + (v[i + W + j] - v[i + j]) * q) / 8000f;
        if (!mirror) return;
        o[ROOT] = -o[ROOT];
        for (int j = PELVIS; j < ARM; j += 4) { o[j + 2] = -o[j + 2]; o[j + 3] = -o[j + 3]; }
        for (int j = 0; j < 9; j++) { float a = o[ARM + j], s = j % 3 == 0 ? -1 : 1; o[ARM + j] = o[ARM + 9 + j] * s; o[ARM + 9 + j] = a * s; }
        for (int j = 0; j < 5; j++) { float a = o[FOOT + j], s = j == 0 || j == 3 ? -1 : 1; o[FOOT + j] = o[FOOT + 5 + j] * s; o[FOOT + 5 + j] = a * s; }
    }

    /** From one moment towards another. */
    static void mix(float[] a, float[] b, float q) {
        for (int j = PELVIS; j < ARM; j += 4) if (a[j] * b[j] + a[j + 1] * b[j + 1] + a[j + 2] * b[j + 2] + a[j + 3] * b[j + 3] < 0) for (int c = 0; c < 4; c++) a[j + c] = -a[j + c];
        for (int j = 0; j < W; j++) a[j] += (b[j] - a[j]) * q;
    }

    /** The turning a quaternion stands for, row by row. */
    static void matrix(float[] v, int at, float[] m) {
        float w = v[at], x = v[at + 1], y = v[at + 2], z = v[at + 3], l = 1 / (float) Math.sqrt(w * w + x * x + y * y + z * z + 1e-9f);
        w *= l; x *= l; y *= l; z *= l;
        m[0] = 1 - 2 * (y * y + z * z); m[1] = 2 * (x * y - w * z); m[2] = 2 * (x * z + w * y);
        m[3] = 2 * (x * y + w * z); m[4] = 1 - 2 * (x * x + z * z); m[5] = 2 * (y * z - w * x);
        m[6] = 2 * (x * z - w * y); m[7] = 2 * (y * z + w * x); m[8] = 1 - 2 * (x * x + y * y);
    }

    private static final float[] QA = new float[4], QB = new float[4];

    private static void quat(float[] m, float[] q) {
        float t = m[0] + m[4] + m[8];
        if (t > 0) { float s = (float) Math.sqrt(t + 1) * 2; q[0] = s / 4; q[1] = (m[7] - m[5]) / s; q[2] = (m[2] - m[6]) / s; q[3] = (m[3] - m[1]) / s; }
        else if (m[0] > m[4] && m[0] > m[8]) { float s = (float) Math.sqrt(1 + m[0] - m[4] - m[8]) * 2; q[0] = (m[7] - m[5]) / s; q[1] = s / 4; q[2] = (m[1] + m[3]) / s; q[3] = (m[2] + m[6]) / s; }
        else if (m[4] > m[8]) { float s = (float) Math.sqrt(1 + m[4] - m[0] - m[8]) * 2; q[0] = (m[2] - m[6]) / s; q[1] = (m[1] + m[3]) / s; q[2] = s / 4; q[3] = (m[5] + m[7]) / s; }
        else { float s = (float) Math.sqrt(1 + m[8] - m[0] - m[4]) * 2; q[0] = (m[3] - m[1]) / s; q[1] = (m[2] + m[6]) / s; q[2] = (m[5] + m[7]) / s; q[3] = s / 4; }
    }

    /** Turns a towards b, the shortest way. */
    static synchronized void towards(float[] a, float[] b, float w) {
        if (w <= 0) return;
        if (w >= 1) { System.arraycopy(b, 0, a, 0, 9); return; }
        quat(a, QA); quat(b, QB);
        float s = QA[0] * QB[0] + QA[1] * QB[1] + QA[2] * QB[2] + QA[3] * QB[3] < 0 ? -1 : 1;
        for (int c = 0; c < 4; c++) QA[c] += (QB[c] * s - QA[c]) * w;
        matrix(QA, 0, a);
    }
}
