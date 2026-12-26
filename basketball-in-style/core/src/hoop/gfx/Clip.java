package hoop.gfx;

import java.io.DataInputStream;
import java.io.IOException;
import java.util.HashMap;

/** Movement recorded from people: joint places thirty times a second (art/moves.py). */
public final class Clip {
    /** Joints, three numbers each, in metres: left, up, ahead. */
    public static final int HIP = 0, CHEST = 1, NECK = 2, HEAD = 3, NOSE = 4, LSH = 5, LEL = 6, LWR = 7, LFI = 8, RSH = 9, REL = 10, RWR = 11, RFI = 12,
        LHI = 13, LKN = 14, LAN = 15, LTO = 16, RHI = 17, RKN = 18, RAN = 19, RTO = 20, JOINTS = 21, N = JOINTS * 3;
    private static HashMap<String, Clip> all;

    public int n;
    public boolean loop;
    public float left, ahead;
    private float[][] f;
    private byte[] down;

    public static void load() {
        if (all != null) return;
        HashMap<String, Clip> m = new HashMap<String, Clip>();
        try (DataInputStream in = Assets.open("moves.bin")) {
            for (int k = in.readInt(); k > 0; k--) {
                byte[] b = new byte[in.readByte()];
                in.readFully(b);
                Clip c = new Clip();
                c.loop = in.readByte() == 1;
                c.n = in.readShort();
                c.left = in.readFloat();
                c.ahead = in.readFloat();
                c.f = new float[c.n][N];
                for (float[] p : c.f) for (int i = 0; i < N; i++) p[i] = in.readShort() / 8000f;
                c.down = new byte[c.n * 2];
                in.readFully(c.down);
                m.put(new String(b, "UTF-8"), c);
            }
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
        all = m;
    }

    public static Clip get(String name) {
        Clip c = all.get(name);
        if (c == null) throw new IllegalArgumentException(name);
        return c;
    }

    public float seconds() { return loop ? n / 30f : (n - 1) / 30f; }

    /** Adds the pose at a time in seconds, times weight. */
    public void add(float[] o, float t, float weight) {
        float q = t * 30;
        int i, j;
        if (loop) {
            q = q % n;
            if (q < 0) q += n;
            i = Math.min(n - 1, (int) q);
            j = (i + 1) % n;
        } else {
            q = q < 0 ? 0 : q > n - 1 ? n - 1 : q;
            i = Math.min(n - 1, (int) q);
            j = Math.min(n - 1, i + 1);
        }
        float w = (q - i) * weight, v = weight - w;
        float[] a = f[i], b = f[j];
        for (int k = 0; k < N; k++) o[k] += a[k] * v + b[k] * w;
    }

    public boolean down(float t, int foot) {
        int i = (int) (t * 30);
        i = loop ? ((i % n) + n) % n : Math.max(0, Math.min(n - 1, i));
        return down[i * 2 + foot] != 0;
    }
}
