package knot.audio;

import java.io.ByteArrayInputStream;
import java.io.DataInputStream;
import java.io.IOException;

/** Mixes the game's sound: short recordings, a small tune for each landscape and, now and then, something alive in the distance. */
public final class Sound {
    public static final int RATE = 44100;
    private static final int VOICES = 28;
    private static final int KALIMBA = 0, MARIMBA = 1, GUITAR = 2, HARP = 3, CELESTA = 4, BASS = 5, VIBES = 6, KOTO = 7, HANDPAN = 8, DULCIMER = 9;
    /** Each instrument's own pitch in half steps above C two octaves below middle C, and how loud it plays. */
    private static final int[] ROOT = {36, 36, 21, 36, 36, 2, 29, 26, 21, 33};
    private static final float[] LEVEL = {0.50f, 0.42f, 0.55f, 0.55f, 0.34f, 0.75f, 0.16f, 0.60f, 0.42f, 0.42f};

    /** A tune: key, scale, eighth notes a minute, eighths in a bar, chord of each bar, melody, lead, second voice and the picking pattern. */
    private static final class Tune {
        final int key, pace, bar, lead, pick;
        final int[] scale, chords, pattern;
        final String[] tune;
        Tune(int key, int[] scale, int pace, int bar, int lead, int pick, int[] chords, int[] pattern, String tune) {
            this.key = key; this.scale = scale; this.pace = pace; this.bar = bar; this.lead = lead; this.pick = pick; this.chords = chords; this.pattern = pattern; this.tune = tune.split(" ");
        }
    }
    private static final int[] MAJOR = {0, 2, 4, 5, 7, 9, 11}, DORIAN = {0, 2, 3, 5, 7, 9, 10}, MINOR = {0, 2, 3, 5, 7, 8, 10}, LYDIAN = {0, 2, 4, 6, 7, 9, 11}, HIJAZ = {0, 1, 4, 5, 7, 8, 10};
    /** Letters are steps of the scale with h the key note; a dash holds, a dot rests. A picking pattern counts chord steps, -9 rests. */
    private static final Tune[] TUNES = {
        new Tune(7, MAJOR, 152, 8, MARIMBA, GUITAR, new int[]{0, 5, 3, 4, 0, 2, 3, 0}, new int[]{0, 4, 7, 9, 7, 4, 9, 7}, "j-kl--o- m-lj---- k-ml--k- i------- j-kl--o- q-pn---- m-ok-m-l h-------"),
        new Tune(2, DORIAN, 138, 8, DULCIMER, GUITAR, new int[]{0, 6, 0, 3, 0, 6, 4, 0}, new int[]{0, -9, 7, 4, -9, 7, 9, -9}, "h--lk-j- i-gi---- h--lk-l- m------- o--nm-l- k-ik---- l-jig-i- h-------"),
        new Tune(9, MINOR, 164, 6, CELESTA, MARIMBA, new int[]{0, 3, 0, 4, 0, 3, 4, 0}, new int[]{0, -9, 7, -9, 9, -9}, "h.j.l. k.m.k. j.l.j. i---.. h.j.o. n.m.k. l.i.g. h-----"),
        new Tune(3, LYDIAN, 104, 8, VIBES, HARP, new int[]{0, 1, 0, 1, 5, 1, 4, 0}, new int[]{0, 4, 7, 9, 11, 9, 7, 4}, "l------- m---k--- l------- i------- l---o--- p---m--- n---l-k- j-------"),
        new Tune(2, HIJAZ, 144, 8, KOTO, HANDPAN, new int[]{0, 1, 0, 6, 0, 3, 1, 0}, new int[]{0, -9, -9, 7, -9, 4, 7, -9}, "h-ijk-j- ij-ih--- h-ijl-k- g------- l-mlk-j- k-ml---- k-j-i-j- h-------"),
        new Tune(0, MAJOR, 176, 6, KALIMBA, MARIMBA, new int[]{0, 4, 5, 3, 0, 3, 4, 0}, new int[]{0, -9, 4, -9, 7, -9}, "l.o.q. p.n.l. o.m.j. m---k. l.o.q. r-q.o. n.p.n. o-----"),
        new Tune(5, MAJOR, 120, 8, HARP, VIBES, new int[]{0, 5, 3, 4, 2, 5, 3, 0}, new int[]{0, -9, -9, -9, 4, -9, 9, -9}, "l-o-p-q- s---q--- p-o-m--- l------- q-p-n-l- o---m--- k-l-m-o- l-------"),
        new Tune(10, LYDIAN, 96, 8, CELESTA, HARP, new int[]{0, 1, 5, 1, 0, 1, 4, 0}, new int[]{0, 4, 9, -9, 11, -9, 9, -9}, "q---p-o- p------- o---n-l- m------- o---p-q- s---r--- p-n-l-n- o-------")
    };
    private static final int[][] ALIVE = {{0, 1, 0}, {7}, {2, 3, 2}, {4, 5, 4}, {}, {6, 0}, {}, {}};

    private short[][] clips;
    private final short[][] data = new short[VOICES][];
    private final float[] at = new float[VOICES], rate = new float[VOICES], left = new float[VOICES], right = new float[VOICES], wet = new float[VOICES];
    private volatile boolean sound = true, music = true;
    /** The person is listening to something of their own. */
    public volatile boolean otherMusic;
    private int place = -1, want = 0, bar, step, passes, seed = 7;
    private double next, clock, alive;
    private final float[][] comb = {new float[1687], new float[1951], new float[2269], new float[2503]};
    private final int[] combAt = new int[4];
    private final float[] damp = new float[4], mix = new float[2048 * 2], send = new float[2048];

    public Sound(byte[] file) {
        try {
            DataInputStream d = new DataInputStream(new ByteArrayInputStream(file));
            clips = new short[d.readInt()][];
            int p = 4;
            for (int i = 0; i < clips.length; i++) {
                int n = (file[p] & 255) << 24 | (file[p + 1] & 255) << 16 | (file[p + 2] & 255) << 8 | file[p + 3] & 255;
                p += 4;
                short[] s = clips[i] = new short[n];
                for (int k = 0; k < n; k++, p += 2) s[k] = (short) (file[p] << 8 | file[p + 1] & 255);
            }
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }

    /** Plays one of the sounds of Sfx. */
    public void play(int id, float v, float pitch) { if (sound) start(clips[id], Math.min(1, v) * 0.8f, pitch, 0, 0.14f); }

    private synchronized void start(short[] c, float v, float pitch, float pan, float echo) {
        int best = 0;
        float far = -1;
        for (int i = 0; i < VOICES; i++) {
            if (data[i] == null) { best = i; break; }
            float f = at[i] / data[i].length;
            if (f > far) { far = f; best = i; }
        }
        at[best] = 0;
        rate[best] = pitch;
        left[best] = v * (1 - Math.max(0, pan)); right[best] = v * (1 + Math.min(0, pan));
        wet[best] = echo;
        data[best] = c;
    }

    public void set(boolean s, boolean m) { sound = s; music = m; }
    /** Which landscape is showing; -1 leaves things as they are. */
    public void place(int world) { if (world >= 0) want = world; }

    private float chance() { seed = seed * 1103515245 + 12345; return (seed >>> 16 & 32767) / 32768f; }

    private void note(Tune t, int ins, int degree, float v, float pan) {
        int o = (degree + 70) / 7 - 10, half = t.key + 24 + o * 12 + t.scale[degree - o * 7];
        float p = (float) Math.pow(2, (half - ROOT[ins]) / 12.0);
        start(clips[Sfx.COUNT + ins], v * LEVEL[ins] * (0.88f + 0.2f * chance()), p, pan, 0.38f);
    }

    /** One eighth note of the tune. Between two rounds there is a long rest. */
    private void beat() {
        Tune t = TUNES[place];
        int round = 9 * t.bar;
        if (bar < 8 && music && !otherMusic) {
            int chord = t.chords[bar];
            boolean lead = passes % 2 == 1 || bar >= 0 && passes % 4 == 2;
            if (step == 0) note(t, BASS, chord > 3 ? chord - 14 : chord - 7, 0.36f, 0);
            int q = t.pattern[step % t.pattern.length];
            if (q > -9 && (lead || (step & 1) == 0)) note(t, t.pick, chord + q - 7 - (chord > 4 ? 7 : 0), step == 0 ? 0.34f : 0.26f, -0.35f);
            if (lead) {
                char c = t.tune[bar].charAt(step);
                if (c >= 'a') note(t, t.lead, c - 'h' + 7, 0.52f, 0.25f);
            }
        }
        if (++step == t.bar) { step = 0; if (++bar == 8 + (passes % 4 == 3 ? 6 : 0)) { bar = 0; passes++; } }
    }

    /** Fills a stretch of stereo samples. */
    public synchronized void render(short[] out, int frames) {
        java.util.Arrays.fill(mix, 0, frames * 2, 0);
        java.util.Arrays.fill(send, 0, frames, 0);
        clock += frames;
        if (want != place) { place = want; bar = step = passes = 0; next = clock + RATE * 1.2; alive = clock + RATE * 7; }
        if (clock >= next) { beat(); next = Math.max(next, clock - RATE) + RATE * 60.0 / TUNES[place].pace * (1 + 0.02 * (chance() - 0.5)); }
        if (clock >= alive) {
            int[] a = ALIVE[place];
            if (a.length > 0 && sound) start(clips[Sfx.COUNT + 10 + a[(int) (chance() * a.length)]], 0.10f + 0.08f * chance(), 0.94f + 0.12f * chance(), chance() * 1.4f - 0.7f, 0.5f);
            alive = clock + RATE * (13 + 17 * chance());
        }
        for (int i = 0; i < VOICES; i++) {
            short[] d = data[i];
            if (d == null) continue;
            float p = at[i], r = rate[i], l = left[i] / 32768, q = right[i] / 32768, w = wet[i] / 32768 * (left[i] + right[i]) * 0.5f;
            int end = d.length - 1;
            for (int k = 0; k < frames; k++) {
                int n = (int) p;
                if (n >= end) { data[i] = null; break; }
                float s = d[n] + (d[n + 1] - d[n]) * (p - n);
                mix[k * 2] += s * l; mix[k * 2 + 1] += s * q; send[k] += s * w;
                p += r;
            }
            at[i] = p;
        }
        // A small wooden room.
        for (int c = 0; c < 4; c++) {
            float[] b = comb[c];
            int n = combAt[c];
            float z = damp[c];
            for (int k = 0; k < frames; k++) {
                float y = b[n];
                z += (y - z) * 0.45f;
                b[n] = send[k] + z * 0.80f + 1e-18f;
                if (++n == b.length) n = 0;
                mix[k * 2 + (c & 1)] += y * 0.42f; mix[k * 2 + 1 - (c & 1)] += y * 0.12f;
            }
            combAt[c] = n;
            damp[c] = z;
        }
        for (int k = 0; k < frames * 2; k++) {
            float s = mix[k];
            // Leans against loud peaks instead of clipping them.
            float a = Math.abs(s);
            if (a > 0.7f) s = Math.signum(s) * (0.7f + 0.3f * (1 - 1 / (1 + (a - 0.7f) / 0.3f)));
            out[k] = (short) (s * 32000);
        }
    }
}
