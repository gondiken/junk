package far.audio;

/**
 * All sound. Ball, net, post, whistle and crowd are recordings (assets/sounds); the air of each island, the paper and stamp noises
 * and a slow plucked waltz written for the game are made while it runs. render is called from the audio thread; everything else may be called from the game.
 */
public final class Sound {
    public static final int RATE = 48000;
    public static final int KICK = 0, SHOT = 1, TOUCH = 2, BOUNCE = 3, POST = 4, NET = 5, SAVE = 6, CHEER = 7, SIGH = 8, WHISTLE = 9, TAP = 10, GOAL = 11, STAMP = 12, REWIND = 13, PAGE = 14, COUNT = 15;

    private final float[][] fx = new float[COUNT][];
    private final float[][] other = new float[COUNT][];
    private final float[] level = new float[COUNT];
    private int turn;
    private static final int VOICES = 28;
    private final float[][] vData = new float[VOICES][];
    private final double[] vPos = new double[VOICES], vRate = new double[VOICES];
    private final float[] vL = new float[VOICES], vR = new float[VOICES];
    private final boolean[] vMusic = new boolean[VOICES];
    // Requests cross threads through a small ring.
    private final int[] qId = new int[64];
    private final float[] qGain = new float[64], qPan = new float[64], qRate = new float[64];
    private volatile int qHead;
    private int qTail;

    public volatile float effects = 1, ambience = 0.7f, music = 0.6f, master = 1;
    /** Set while another app is playing music; the game's own music then stays silent. */
    public volatile boolean otherMusic;
    public volatile int place = -1;
    private float masterNow, ambNow, musNow;
    private int placeNow = -1, seed = 12345;
    private float lp1, lp2, lp3, br1, br2;
    private double t, wait;
    private int step;
    private final float[] echoL = new float[17280], echoR = new float[23040];
    private int eL, eR;
    private final float[] pluck;
    private static final float PLUCK = 220;
    private final double[] padF = new double[3], padP = new double[3];
    private float padA, padWant;

    public Sound() {
        fx[KICK] = thump(0.85f, 150, 0.055f, 0.55f);
        fx[SHOT] = thump(1.0f, 120, 0.085f, 0.85f);
        fx[TOUCH] = thump(0.6f, 190, 0.035f, 0.35f);
        fx[BOUNCE] = thump(0.6f, 130, 0.05f, 0.25f);
        fx[POST] = bell(0.34f, new float[]{612, 1507, 2380}, 0.35f, 0);
        fx[NET] = brush(0.6f, 0.17f, 2600);
        fx[SAVE] = thump(0.9f, 105, 0.06f, 1.1f);
        fx[CHEER] = crowd(2.8f, true);
        fx[SIGH] = crowd(1.3f, false);
        fx[WHISTLE] = whistle();
        fx[TAP] = bell(0.17f, new float[]{587, 1174}, 0.05f, 0);
        fx[GOAL] = bell(0.24f, new float[]{440, 554.37f, 659.26f, 880}, 0.7f, 0.10f);
        fx[STAMP] = thump(1.1f, 88, 0.075f, 0.7f);
        fx[REWIND] = reel();
        fx[PAGE] = brush(0.35f, 0.07f, 3200);
        pluck = string();
        java.util.Arrays.fill(level, 1);
    }

    /** File names of the recordings and what they are for: effect, loudness. A second take of the same effect is used in turn. */
    public static final String[] FILES = {"kick", "kick_b", "shot", "shot_b", "kick_c", "bounce", "post", "net", "save", "cheer", "aww", "whistle"};
    private static final int[] USE = {KICK, KICK, SHOT, SHOT, TOUCH, BOUNCE, POST, NET, SAVE, CHEER, SIGH, WHISTLE};
    private static final float[] LEVEL = {1.0f, 1.0f, 1.05f, 1.05f, 0.9f, 1.0f, 0.75f, 0.9f, 0.95f, 0.55f, 0.6f, 0.45f};

    /** Takes the recording FILES[i]: a mono 16-bit WAV with a plain 44-byte header, at 44.1 kHz. */
    public void recording(int i, byte[] wav) {
        int n = (wav.length - 44) / 2;
        float[] d = new float[(int) (n * (RATE / 44100.0)) - 1];
        for (int k = 0; k < d.length; k++) {
            double at = k * (44100.0 / RATE);
            int j = Math.min(n - 2, (int) at);
            float a = (short) (wav[44 + j * 2] & 255 | wav[45 + j * 2] << 8), b = (short) (wav[46 + j * 2] & 255 | wav[47 + j * 2] << 8);
            d[k] = (a + (b - a) * (float) (at - j)) / 32768;
        }
        int id = USE[i];
        level[id] = LEVEL[i];
        if (i > 0 && USE[i - 1] == id) other[id] = tail(d); else fx[id] = tail(d);
    }

    private float noise() {
        seed = seed * 1103515245 + 12345;
        return seed * 4.6566129e-10f;
    }

    /** Boot on leather, or a palm, or turf: a falling low note with a short burst of grit. */
    private float[] thump(float gain, float f, float dec, float grit) {
        float[] o = new float[RATE / 3];
        float l = 0, l2 = 0;
        for (int i = 0; i < o.length; i++) {
            float s = i / (float) RATE;
            l += (noise() - l) * 0.30f; l2 += (l - l2) * 0.4f;
            o[i] = gain * Math.min(1, s * 1500) * ((float) Math.sin(2 * Math.PI * (f * s + 2.1 * (1 - Math.exp(-s * 55)))) * (float) Math.exp(-s / dec) + l2 * grit * 1.5f * (float) Math.exp(-s / 0.016));
        }
        return tail(o);
    }

    private float[] brush(float gain, float dec, float f) {
        float[] o = new float[(int) (RATE * dec * 5)];
        float l = 0, h = 0, k = (float) (1 - Math.exp(-2 * Math.PI * f / RATE));
        for (int i = 0; i < o.length; i++) {
            float s = i / (float) RATE;
            l += (noise() - l) * k; h += (l - h) * 0.03f;
            o[i] = gain * (l - h) * (float) Math.exp(-s / dec) * Math.min(1, s * 220) * (0.75f + 0.25f * (float) Math.sin(s * 170));
        }
        return tail(o);
    }

    private float[] bell(float gain, float[] f, float dec, float gap) {
        float[] o = new float[(int) (RATE * (dec * 4.5f + gap * f.length))];
        for (int k = 0; k < f.length; k++) for (int i = (int) (k * gap * RATE), a = i; i < o.length; i++) {
            float s = (i - a) / (float) RATE;
            o[i] += gain * Math.min(1, s * 300) * (float) (Math.sin(2 * Math.PI * f[k] * s) * Math.exp(-s / dec) + 0.2 * Math.sin(2 * Math.PI * f[k] * 2.76 * s) * Math.exp(-s / (dec * 0.2)));
        }
        return tail(o);
    }

    /** A few dozen voices by the rail, not a stadium. */
    private float[] crowd(float secs, boolean glad) {
        float[] o = new float[(int) (RATE * secs)];
        for (int v = 0; v < 16; v++) {
            double f = (v % 2 == 0 ? 150 : 235) * (1 + 0.05 * noise() + 0.03 * v / 16), p = 0;
            float a = 0, b = 0, c = 0, d = 0, start = Math.abs(noise()) * 0.16f, vib = 4 + 2 * noise();
            for (int i = 0; i < o.length; i++) {
                float s = i / (float) RATE - start;
                if (s < 0) continue;
                double bend = glad ? 1 + 0.32 * (1 - Math.exp(-s * 5)) - 0.10 * s : 1.12 - 0.26 * Math.min(1, s);
                p += f * bend * (1 + 0.012 * Math.sin(s * vib * 6)) / RATE;
                float src = (float) ((p % 1) * 2 - 1) * 0.6f + noise() * 0.30f;
                float w = glad ? 0.105f : 0.062f;
                a += w * (src - a - b * 0.35f); b += w * a;
                c += w * 2.1f * (src - c - d * 0.3f); d += w * 2.1f * c;
                float env = Math.min(1, s * (glad ? 9 : 6)) * (float) Math.exp(-Math.max(0, s - (glad ? 0.9f : 0.15f)) * (glad ? 1.9f : 4));
                o[i] += (a * 0.7f + c * 0.35f) * env * 0.14f;
            }
        }
        return tail(o);
    }

    private float[] whistle() {
        float[] o = new float[(int) (RATE * 0.42f)];
        float l = 0;
        for (int i = 0; i < o.length; i++) {
            float s = i / (float) RATE, env = Math.min(1, s * 60) * Math.min(1, (0.42f - s) * 18), trill = 0.65f + 0.35f * (float) Math.sin(s * 2 * Math.PI * 34);
            l += (noise() - l) * 0.35f;
            o[i] = env * trill * ((float) Math.sin(2 * Math.PI * 2350 * s) * 0.16f + (float) Math.sin(2 * Math.PI * 2790 * s) * 0.10f + l * 0.05f);
        }
        return o;
    }

    private float[] reel() {
        float[] o = new float[(int) (RATE * 0.5f)];
        float l = 0;
        double p = 0;
        for (int i = 0; i < o.length; i++) {
            float s = i / (float) RATE;
            p += (300 + 900 * s) / RATE;
            l += (noise() - l) * 0.2f;
            o[i] = (l * 0.35f + 0.12f * (float) Math.sin(2 * Math.PI * p)) * (0.5f + 0.5f * (float) Math.sin(2 * Math.PI * (18 * s + 22 * s * s))) * Math.min(1, s * 40) * Math.min(1, (0.5f - s) * 8);
        }
        return o;
    }

    /** One plucked gut string, three seconds long; other notes are this one played faster or slower. */
    private float[] string() {
        int n = Math.round(RATE / PLUCK);
        float[] d = new float[n], o = new float[RATE * 3];
        float l = 0;
        for (int i = 0; i < n; i++) { l += (noise() - l) * 0.38f; d[i] = l; }
        float mean = 0;
        for (float q : d) mean += q / n;
        for (int i = 0; i < n; i++) d[i] -= mean;
        for (int i = 0, k = 0; i < o.length; i++) {
            int j = k + 1 == n ? 0 : k + 1;
            o[i] = d[k];
            d[k] = 0.9968f * (d[k] * 0.56f + d[j] * 0.44f);
            k = j;
        }
        // A wooden box around it.
        float a = 0, b = 0, peak = 0;
        for (int i = 0; i < o.length; i++) { a += 0.028f * (o[i] - a - b * 0.25f); b += 0.028f * a; o[i] = o[i] * 0.75f + a * 0.9f; peak = Math.max(peak, Math.abs(o[i])); }
        for (int i = 0; i < o.length; i++) o[i] *= 0.8f / peak;
        return tail(o);
    }

    private static float[] tail(float[] o) {
        int n = Math.min(900, o.length);
        for (int i = 0; i < n; i++) o[o.length - 1 - i] *= i / (float) n;
        return o;
    }

    public void play(int id, float gain, float pan, float rate) {
        int h = qHead;
        qId[h & 63] = id; qGain[h & 63] = gain; qPan[h & 63] = pan; qRate[h & 63] = rate;
        qHead = h + 1;
    }

    private void voice(float[] d, float gain, float pan, double rate, boolean mus) {
        int slot = 0;
        double far = -1;
        for (int i = 0; i < VOICES; i++) {
            if (vData[i] == null) { slot = i; break; }
            if (vPos[i] > far) { far = vPos[i]; slot = i; }
        }
        vData[slot] = d; vPos[slot] = 0; vRate[slot] = rate; vMusic[slot] = mus;
        float p = Math.max(-1, Math.min(1, pan)) * 0.7f;
        vL[slot] = gain * (float) Math.sqrt((1 - p) / 2) * 1.25f;
        vR[slot] = gain * (float) Math.sqrt((1 + p) / 2) * 1.25f;
    }

    /** Fills interleaved stereo samples. */
    public void render(short[] out, int frames) {
        int h = qHead;
        if (h - qTail > 60) qTail = h - 60;
        while (qTail < h) { int k = qTail++ & 63; int id = qId[k]; voice(other[id] != null && (turn++ & 1) == 1 ? other[id] : fx[id], qGain[k] * level[id], qPan[k], qRate[k], false); }
        float fxGain = effects;
        for (int i = 0; i < frames; i++) {
            masterNow += (master - masterNow) * 0.0003f;
            float l = 0, r = 0, ml = 0, mr = 0;
            for (int v = 0; v < VOICES; v++) {
                float[] d = vData[v];
                if (d == null) continue;
                int p = (int) vPos[v];
                if (p + 1 >= d.length) { vData[v] = null; continue; }
                float f = (float) (vPos[v] - p), s = d[p] + (d[p + 1] - d[p]) * f;
                if (vMusic[v]) { s *= musNow; ml += s * vL[v]; mr += s * vR[v]; } else { s *= fxGain; l += s * vL[v]; r += s * vR[v]; }
                vPos[v] += vRate[v];
            }
            // Island air, cross-faded when the place changes.
            boolean same = placeNow == place;
            ambNow += ((same ? ambience : 0) - ambNow) * 0.00006f;
            if (!same && ambNow < 0.01f) placeNow = place;
            if (ambNow > 0.002f && placeNow >= 0) {
                float n = noise(), m = noise();
                lp1 += (n - lp1) * 0.020f; lp2 += (m - lp2) * 0.022f; lp3 += (lp1 - lp3) * 0.02f; br1 += (n - br1) * 0.16f; br2 += (m - br2) * 0.14f;
                // The sea is always somewhere near.
                float w1 = 0.5f + 0.5f * (float) Math.sin(t * 0.55 + Math.sin(t * 0.13) * 1.4), w2 = 0.5f + 0.5f * (float) Math.sin(t * 0.43 + 2);
                float sea = placeNow == 0 || placeNow == 5 || placeNow == 7 ? 1 : 0.45f, wind = placeNow == 1 || placeNow == 6 ? 1 : 0.35f;
                float al = lp1 * (0.3f + 1.3f * w1 * w1) * sea + br1 * 0.10f * w1 * w1 * w1 * sea, ar = lp2 * (0.3f + 1.3f * w2 * w2) * sea + br2 * 0.10f * w2 * w2 * w2 * sea;
                float g = 0.55f + 0.45f * (float) Math.sin(t * 0.31 + 2 * Math.sin(t * 0.17));
                al += lp1 * wind * g; ar += lp2 * wind * (1.1f - g);
                if (placeNow == 2) { al += lp3 * 3.2f; ar += lp3 * 3.2f; }
                if (placeNow == 4) { al += (br1 - lp1) * 0.16f; ar += (br2 - lp2) * 0.16f; }
                l += al * ambNow * 0.55f; r += ar * ambNow * 0.55f;
            }
            if ((i & 63) == 0) tune(64f / RATE);
            // A soft reed under the plucked notes.
            padA += (padWant - padA) * 0.00006f;
            float pad = 0;
            if (padA > 0.001f) for (int k = 0; k < 3; k++) {
                padP[k] += padF[k] / RATE;
                if (padP[k] > 1) padP[k] -= 1;
                double q = 2 * Math.PI * padP[k];
                pad += (float) (Math.sin(q) + 0.35 * Math.sin(2 * q + 0.4 * Math.sin(t * 5)) + 0.12 * Math.sin(3 * q));
            }
            pad *= padA * 0.020f * musNow;
            ml += pad; mr += pad;
            float wet = (l + r) * 0.08f, el = echoL[eL], er = echoR[eR];
            l += ml * 0.42f + el * 0.6f; r += mr * 0.42f + er * 0.6f;
            echoL[eL] = (ml * 0.24f + wet) * 0.6f + er * 0.38f;
            echoR[eR] = (mr * 0.24f + wet) * 0.6f + el * 0.38f;
            if (++eL == echoL.length) eL = 0;
            if (++eR == echoR.length) eR = 0;
            t += 1.0 / RATE;
            out[i * 2] = clip(l * masterNow);
            out[i * 2 + 1] = clip(r * masterNow);
        }
    }

    private static short clip(float v) {
        v *= 0.9f;
        v = v / (1 + Math.abs(v) * 0.35f);
        return (short) (Math.max(-1, Math.min(1, v)) * 32000);
    }

    // ---- The tune ----------------------------------------------------------------------------------------------

    /** Chords as semitones over the key, one a bar, six quavers each. */
    private static final int[][] BARS = {{0, 7, 12, 16}, {-3, 4, 12, 16}, {-7, 5, 9, 12}, {-5, 2, 11, 14}, {0, 7, 12, 16}, {4, 7, 11, 16}, {-7, 5, 9, 16}, {-5, 2, 7, 14},
        {-3, 4, 9, 12}, {4, 7, 11, 14}, {-7, 5, 9, 12}, {0, 4, 7, 12}, {2, 5, 9, 14}, {-5, 7, 11, 14}, {0, 7, 12, 16}, {0, 7, 12, 14}};
    private static final int[] ROLL = {0, 2, 1, 3, 2, 1};
    /** The melody, written for First Post: semitones over the key, 99 for a rest, two quavers a figure. */
    private static final int[] SONG = {
        16, 99, 19, 16, 99, 14, 12, 99, 99, 17, 16, 12, 14, 99, 11, 16, 99, 99, 19, 99, 23, 24, 99, 21, 19, 99, 14,
        12, 99, 16, 11, 99, 14, 9, 12, 17, 16, 99, 99, 14, 17, 21, 19, 99, 17, 16, 14, 12, 12, 99, 99};
    /** Key in semitones from A, and quaver length, for each island. */
    private static final int[] KEY = {-2, 0, -5, 3, -4, 5, -7, -2};
    private static final float[] BEAT = {0.29f, 0.33f, 0.31f, 0.27f, 0.36f, 0.30f, 0.37f, 0.34f};

    private void tune(float dt) {
        musNow += ((otherMusic ? 0 : music) - musNow) * 0.008f;
        if (musNow < 0.02f) return;
        wait -= dt;
        if (wait > 0) return;
        int k = placeNow < 0 ? 0 : placeNow, quaver = step % 6, bar = step / 6 % 16, verse = step / 96 % 4;
        wait += BEAT[k];
        if (wait < 0) wait = 0;
        double key = 220 * Math.pow(2, KEY[k] / 12.0);
        int[] c = BARS[bar];
        // Verses take turns: strings alone, with the melody, with reeds, and one mostly silent.
        boolean thin = verse == 3;
        if (quaver == 0) for (int i = 0; i < 3; i++) padF[i] = key * Math.pow(2, c[i + 1] / 12.0) / 2;
        padWant = verse == 2 || verse == 1 && bar >= 8 ? 1 : 0;
        if (!thin || quaver == 0 || quaver == 3) {
            int n = c[ROLL[quaver]];
            note(key / 2 * Math.pow(2, n / 12.0), quaver == 0 ? 0.62f : 0.36f, (quaver - 2.5f) * 0.18f);
        }
        if (quaver % 2 == 0 && (verse == 1 || verse == 2)) {
            int n = SONG[(bar * 3 + quaver / 2) % SONG.length];
            if (n != 99) note(key * Math.pow(2, n / 12.0), 0.50f, 0.25f);
        }
        step++;
    }

    private void note(double f, float gain, float pan) { voice(pluck, gain, pan, f / PLUCK, true); }
}
