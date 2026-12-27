package far.gfx;

import java.io.*;
import java.util.ArrayList;
import java.util.List;

/**
 * A whole movement of a footballer's body, of the kind nobody has been recorded doing: dives, slides, getting up again, stretching for a
 * high ball. Made by art/motion/stunts.py from the animations of Google Research Football. Every moment is W numbers: hips (x to the
 * right, y above standing, z backwards, in legs), turns of pelvis, chest on pelvis and head on chest as quaternions, for either arm the
 * ways of upper arm, forearm and bend seen from the chest, for either leg those of thigh, shin and kneecap seen from the pelvis, and the
 * turns of the feet.
 */
final class Stunt {
    static final int SAVE = 0, UP_FRONT = 1, UP_BACK = 2, UP_BALL = 3, SLIDE = 4, BLOCK = 5, KNEE = 6, CHEST = 7, OVERHEAD = 8, DIVE_HEAD = 9, VOLLEY = 10, TRIP = 11, KINDS = 12;
    static final int ROOT = 0, PELVIS = 3, TRUNK = 7, HEAD = 11, ARM = 15, LEG = 33, FOOT = 51, W = 59;
    int kind, n, hit, id;
    /** Where the ball is met, in metres, seen from where the hips stand at the start; y from the ground. */
    float x, y, z;
    /** Whether it ends on the ground. */
    boolean down;
    /** Whether it keeps the ball, in both hands. */
    boolean both;
    private short[] v;

    /** The packed file; read from the folder of assets when nobody has set it. */
    public static byte[] file;
    private static Stunt[][] all;

    static synchronized Stunt[] of(int kind) {
        if (all == null) try {
            InputStream s = file != null ? new ByteArrayInputStream(file) : new BufferedInputStream(new FileInputStream("assets/stunts.bin"));
            DataInputStream in = new DataInputStream(s);
            List<List<Stunt>> l = new ArrayList<List<Stunt>>();
            for (int i = 0; i < KINDS; i++) l.add(new ArrayList<Stunt>());
            int many = in.readUnsignedShort();
            for (int i = 0; i < many; i++) {
                Stunt c = new Stunt();
                c.id = i; c.kind = in.readUnsignedByte(); c.n = in.readUnsignedShort(); c.hit = in.readUnsignedByte();
                c.x = in.readFloat(); c.y = in.readFloat(); c.z = in.readFloat();
                byte[] b = new byte[c.n * W * 2];
                in.readFully(b);
                c.v = new short[c.n * W];
                for (int j = 0; j < c.v.length; j++) c.v[j] = (short) (b[j * 2] << 8 | b[j * 2 + 1] & 255);
                c.down = c.v[(c.n - 1) * W + 1] < -0.45f * 8000;
                c.both = i < 4 || i == 7 || i == 9;
                l.get(c.kind).add(c);
            }
            in.close();
            all = new Stunt[KINDS][];
            for (int i = 0; i < KINDS; i++) all[i] = l.get(i).toArray(new Stunt[0]);
            file = null;
        } catch (IOException e) { throw new RuntimeException(e); }
        return all[kind];
    }

    /** The moment at a place between two of them, the other way round if asked. */
    void at(float t, boolean mirror, float[] o) {
        t = Math.max(0, Math.min(n - 1.001f, t));
        int i = (int) t * W;
        float q = t - (int) t;
        for (int j = 0; j < W; j++) o[j] = (v[i + j] + (v[i + W + j] - v[i + j]) * q) / 8000f;
        if (!mirror) return;
        o[ROOT] = -o[ROOT];
        for (int j = PELVIS; j < ARM; j += 4) { o[j + 2] = -o[j + 2]; o[j + 3] = -o[j + 3]; }
        for (int f = ARM; f <= LEG; f += LEG - ARM) for (int j = 0; j < 9; j++) { float a = o[f + j], s = j % 3 == 0 ? -1 : 1; o[f + j] = o[f + 9 + j] * s; o[f + 9 + j] = a * s; }
        for (int j = 0; j < 4; j++) { float a = o[FOOT + j], s = j > 1 ? -1 : 1; o[FOOT + j] = o[FOOT + 4 + j] * s; o[FOOT + 4 + j] = a * s; }
    }
}
