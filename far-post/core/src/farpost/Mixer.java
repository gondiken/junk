package farpost;

/** Decodes the looping layers and mixes them into one stereo stream with smooth volume changes. */
public final class Mixer {
    public static final int RATE = 32000;
    private static final int N = 7;
    private final short[][][] pcm = new short[N][][];
    private final int[] at = new int[N];
    private final float[] vol = new float[N];
    private final float[] target = new float[N];

    public void load(int layer, byte[] ima) { pcm[layer] = decode(ima); }
    public synchronized void volume(int layer, float v) { target[layer] = v; }
    public synchronized boolean silent() { for (int i = 0; i < N; i++) if (target[i] > 0 || vol[i] > 0.0005f) return false; return true; }

    /** Fills interleaved stereo samples. */
    public synchronized void mix(short[] out) {
        int frames = out.length / 2;
        for (int f = 0; f < frames; f++) {
            float l = 0, r = 0;
            for (int i = 0; i < N; i++) {
                short[][] p = pcm[i];
                vol[i] += (target[i] - vol[i]) * 0.0004f;
                // A layer that has gone quiet begins again from its first bar.
                if (p == null || vol[i] < 0.0003f) { at[i] = 0; continue; }
                int k = at[i];
                l += p[0][k] * vol[i]; r += p[p.length - 1][k] * vol[i];
                at[i] = k + 1 == p[0].length ? 0 : k + 1;
            }
            out[f * 2] = clip(l); out[f * 2 + 1] = clip(r);
        }
    }

    private static short clip(float v) { return (short) (v > 32767 ? 32767 : v < -32768 ? -32768 : v); }

    private static final int[] INDEX = {-1, -1, -1, -1, 2, 4, 6, 8};
    private static final int[] STEP = {7, 8, 9, 10, 11, 12, 13, 14, 16, 17, 19, 21, 23, 25, 28, 31, 34, 37, 41, 45, 50, 55, 60, 66, 73, 80, 88, 97, 107, 118, 130, 143, 157,
        173, 190, 209, 230, 253, 279, 307, 337, 371, 408, 449, 494, 544, 598, 658, 724, 796, 876, 963, 1060, 1166, 1282, 1411, 1552, 1707, 1878, 2066, 2272, 2499, 2749,
        3024, 3327, 3660, 4026, 4428, 4871, 5358, 5894, 6484, 7132, 7845, 8630, 9493, 10442, 11487, 12635, 13899, 15289, 16818, 18500, 20350, 22385, 24623, 27086, 29794, 32767};

    private static int le(byte[] b, int o) { return b[o] & 255 | (b[o + 1] & 255) << 8 | (b[o + 2] & 255) << 16 | (b[o + 3] & 255) << 24; }

    /** Samples before the loop proper that only bring the decoder into step. */
    private static final int LEAD = 512;

    static short[][] decode(byte[] b) {
        int ch = le(b, 0), n = le(b, 4), o = 8;
        short[][] out = new short[ch][n];
        for (int c = 0; c < ch; c++) {
            int p = 0, ix = 0;
            for (int i = -LEAD; i < n; i++) {
                int v = (i & 1) == 0 ? b[o] & 15 : (b[o++] >> 4) & 15, st = STEP[ix], d = st >> 3;
                if ((v & 4) != 0) d += st;
                if ((v & 2) != 0) d += st >> 1;
                if ((v & 1) != 0) d += st >> 2;
                p = U.clampi((v & 8) != 0 ? p - d : p + d, -32768, 32767);
                ix = U.clampi(ix + INDEX[v & 7], 0, 88);
                if (i >= 0) out[c][i] = (short) p;
            }
        }
        return out;
    }
}
