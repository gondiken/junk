package nose.audio;

import nose.gfx.Files;
import nose.gfx.V;

/** All sound: effects from assets/sounds.bin and the songs from assets/songs.bin. render runs on the audio thread, a helper reads the songs ahead, the rest is called by the game. */
public final class Sound {
    public static final int RATE = 48000, FROM = 32000;
    /** The songs of each place, as numbers of songs.bin: the pages, the four places of the road, the endless row. */
    static final int[][] LIST = {{0, 1}, {2, 3, 1}, {4, 3, 2}, {5, 6, 3}, {7, 6, 4}, {4, 5, 7, 2, 6, 3}};
    private String[] names; private volatile short[][] rec; private byte[] songs; private int[] start;
    private static final int Q = 128; private final int[] qId = new int[Q]; private final float[] qGain = new float[Q], qPan = new float[Q], qRate = new float[Q], qIn = new float[Q]; private volatile int qHead, qTail;
    private static final int N = 32; private final short[][] vd = new short[N][]; private final double[] vp = new double[N], vs = new double[N]; private final float[] vl = new float[N], vr = new float[N], vt = new float[N];
    private volatile boolean fxOn = true, musicOn = true, quiet; /** Another app plays music; ours then keeps silent. */ public volatile boolean otherMusic;
    private volatile int scene; private volatile float low = 1;

    public void load(Files f) {
        if (rec != null) return; byte[] b = f.file("sounds.bin"); int o = 4, n = big(b, 0); names = new String[n]; int[] len = new int[n]; for (int i = 0; i < n; i++) { int l = big(b, o); names[i] = new String(b, o + 4, l); o += 4 + l; len[i] = big(b, o); o += 4; }
        short[][] r = new short[n][]; for (int i = 0; i < n; i++) { short[] a = new short[len[i] + 2]; for (int k = 0; k < len[i]; k++, o += 2) a[k] = (short) (b[o] & 255 | b[o + 1] << 8); r[i] = a; } songs = f.file("songs.bin"); start = Song.starts(songs); rec = r;
        Thread t = new Thread("songs") { public void run() { while (true) { try { read(); Thread.sleep(25); } catch (InterruptedException e) { return; } } } }; t.setDaemon(true); t.setPriority(Thread.NORM_PRIORITY + 1); t.start();
    }
    private static int big(byte[] b, int o) { return (b[o] & 255) << 24 | (b[o + 1] & 255) << 16 | (b[o + 2] & 255) << 8 | b[o + 3] & 255; }
    private int id(String s) { for (int i = 0; i < names.length; i++) if (names[i].equals(s)) return i; throw new IllegalArgumentException("no sound " + s); }
    public void on(boolean sound, boolean music) { fxOn = sound; musicOn = music; }
    public void quiet(boolean q) { quiet = q; }
    /** 0 the pages, 1 to 4 the places of the road, 5 the endless row; loud: how loud the music is, 0 to 1. */
    public void scene(int s, float loud) { scene = s; low = loud; }
    public void play(String s, float gain, float pan, float rate, float in) { if (rec == null || !fxOn) return; int h = qHead, n = (h + 1) % Q; if (n == qTail) return; qId[h] = id(s); qGain[h] = gain; qPan[h] = pan; qRate[h] = rate; qIn[h] = in; qHead = n; }

    // ---- the songs: one plays, one may wait for it to fade ------------------------------------------------------------
    private volatile Song now, next; private int at = -1; private final int[] turn = new int[LIST.length]; private int last = -1;
    private Song open(int s) { int[] l = LIST[s]; int k = l[turn[s]++ % l.length]; if (k == last) k = l[turn[s]++ % l.length]; last = k; Song q = new Song(songs, start[k % start.length]); q.fill(9600); return q; }
    private void read() {
        if (start == null || start.length == 0) return; int s = scene; Song a = now, b = next; if (a == null) { at = s; now = open(s); return; }
        if (s != at) { at = s; next = open(s); } else if (a.over() && b == null) next = open(s); a.fill(24000); if (b != null) b.fill(24000);
    }

    // ---- mixing ------------------------------------------------------------------------------------------------------------
    private float gain, mus, duck = 1, loud = 1, fade = 1;
    private static float to(float x, float g, float s) { return x < g ? Math.min(g, x + s) : Math.max(g, x - s); }
    public void render(short[] out, int n) {
        short[][] r = rec; if (r == null) { java.util.Arrays.fill(out, 0, n * 2, (short) 0); return; }
        while (qTail != qHead) { int i = qTail; int v = 0; double best = -1; for (int k = 0; k < N; k++) { if (vd[k] == null) { v = k; break; } double u = vp[k] / vd[k].length; if (u > best) { best = u; v = k; } } vd[v] = r[qId[i]]; vp[v] = 0; vs[v] = qRate[i] * FROM / (double) RATE; float g = qGain[i] / 32768f; vl[v] = g * V.cos((qPan[i] + 1) * .7854f) * 1.3f; vr[v] = g * V.sin((qPan[i] + 1) * .7854f) * 1.3f; vt[v] = qIn[i] * RATE; if (qGain[i] > .6f) duck = Math.min(duck, .68f); qTail = (i + 1) % Q; }
        boolean wish = musicOn && !otherMusic; float awake = quiet ? 0 : 1, want = low; Song a = now, b = next; boolean can = a != null && a.can(n); duck = Math.min(1, duck + n / (float) RATE * .8f);
        for (int f = 0; f < n; f++) {
            float l = 0, rr = 0; for (int v = 0; v < N; v++) { short[] d = vd[v]; if (d == null) continue; if (vt[v] > 0) { vt[v]--; continue; } int i = (int) vp[v]; if (i + 1 >= d.length) { vd[v] = null; continue; } float x = (float) (vp[v] - i), s = d[i] + (d[i + 1] - d[i]) * x; vp[v] += vs[v]; l += s * vl[v]; rr += s * vr[v]; }
            mus = to(mus, wish ? 1 : 0, 1f / (.5f * RATE)); loud = to(loud, want, 1f / (.4f * RATE)); fade = to(fade, b == null ? 1 : 0, 1f / (.45f * RATE)); if (can && !a.over() && mus > 0) { float g = fade * mus * loud * duck * .62f; l += a.side(0) * g; rr += a.side(1) * g; a.step(); }
            gain += (awake - gain) * .0008f; out[f * 2] = (short) (soft(l * gain) * 32000); out[f * 2 + 1] = (short) (soft(rr * gain) * 32000);
        }
        if (b != null && (fade <= 0 || a.over())) { now = b; next = null; fade = 1; }
    }
    /** Loud moments are rounded off, not cut off. */
    private static float soft(float x) { float a = Math.abs(x); return a < .6f ? x : Math.signum(x) * (.6f + .4f * (1 - (float) Math.exp(-(a - .6f) / .4f))); }
}
