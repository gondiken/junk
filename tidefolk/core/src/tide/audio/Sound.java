package tide.audio;

import java.util.Random;

/**
 * All sound, made while the game runs. Effects are paper, wood, water, shells and plucked strings; each shore has its
 * own murmur and its own old five-note scale, on which slow phrases for a plucked string are played. render is called from the audio thread; everything else may be called from the game.
 */
public final class Sound {
    public static final int RATE = 48000;
    public static final int TAP = 0, LIFT = 1, PLACE = 2, GROW = 3, POP = 4, SNAP = 5, SPIT = 6, PLOP = 7, THUMP = 8, PUNCH = 9,
            PUFF = 10, SPARK = 11, MEND = 12, REST = 13, SHELL = 14, INK = 15, SWISH = 16, WIN = 17, LOSE = 18, GIFT = 19,
            START = 20, BACK = 21, RISE = 22, COUNT = 23;

    /** Every effect in a few takes, played in turn, so that nothing sounds copied. */
    private static final int TAKES = 3;
    private final float[][][] fx = new float[COUNT][TAKES][];
    private final int[] take = new int[COUNT];
    private volatile float[] string;
    private static final int VOICES = 28;
    private final float[][] vData = new float[VOICES][];
    // The strings of the music: how far each has sounded, how fast, how loud and where.
    private static final int STRINGS = 9;
    private final double[] sPos = new double[STRINGS], sRate = new double[STRINGS];
    private final float[] sGain = new float[STRINGS], sPan = new float[STRINGS];
    private int sNext;
    private final double[] vPos = new double[VOICES], vRate = new double[VOICES];
    private final float[] vL = new float[VOICES], vR = new float[VOICES];
    // Requests cross threads through a small ring.
    private final int[] qId = new int[64];
    private final float[] qGain = new float[64], qPan = new float[64], qRate = new float[64];
    private volatile int qHead;
    private int qTail;

    public volatile float effects = 0.9f, ambience = 0.7f, music = 0.6f;
    /** Set while another app is playing music; the game's own music then stays silent. */
    public volatile boolean otherMusic;
    /** The shore whose murmur and scale are heard, or -1. */
    public volatile int place = -1;
    /** The music thins out a little while creatures are busy. */
    public volatile boolean battle;
    /** Fades everything out while the app is in the background. */
    public volatile float master = 1;
    private float masterNow, ambNow, musNow;
    private int placeNow = -1;

    private final Random rnd = new Random(11);
    private int seed = 777;
    private float a1, a2, b1, b2, c1, c2;
    private double t;
    private float callT = 1;
    private final Tone[] tones = new Tone[26];
    private double beat;
    private int step, phrase;
    private final float[] echoL = new float[19200], echoR = new float[25100];
    private int eL, eR;
    private float dampL, dampR;

    private static final class Tone {
        double ph, f, slide;
        float a, att, dec, env, pan, fm, fmEnv, fmDec, ratio;
        double left;
        boolean on;
    }

    public Sound() {
        for (int i = 0; i < tones.length; i++) tones[i] = new Tone();
        // Making the takes needs a moment, and nothing should have to wait for them.
        Thread t = new Thread(new Runnable() {
            @Override
            public void run() { make(); }
        }, "sounds");
        t.setPriority(Thread.NORM_PRIORITY - 1);
        t.start();
    }

    private void make() {
        string = pluck(1, 3.8f, 0.17f);
        float[] low = {220, 330, 440}, up = {293.66f, 440, 587.33f, 659.25f, 880}, down = {440, 392, 293.66f, 220}, gift = {440, 587.33f, 880, 1174.66f};
        for (int k = 0; k < TAKES; k++) {
            // Takes differ a little in pitch and in every grain of noise.
            float p = 1 + (k - 1) * 0.045f;
            fx[TAP][k] = mix(struck(0.30f, 0.022f, 0.2f, 820 * p, 1, 1690 * p, 0.5f, 2900 * p, 0.2f), paper(0.10f, 0.05f, 0.3f));
            fx[BACK][k] = mix(struck(0.30f, 0.030f, 0.2f, 560 * p, 1, 1180 * p, 0.45f, 2100 * p, 0.15f), paper(0.10f, 0.05f, 0.3f));
            fx[LIFT][k] = paper(0.34f, 0.16f, 0.75f);
            fx[PLACE][k] = mix(mix(struck(0.55f, 0.05f, 0.5f, 118 * p, 1, 236 * p, 0.5f, 610 * p, 0.25f), paper(0.34f, 0.12f, 0.1f)), drop(0.12f, 430 * p, 0.05f));
            fx[GROW][k] = mix(strings(0.32f, low, 0.09f, 0.9f), struck(0.4f, 0.06f, 0.4f, 110 * p, 1, 230 * p, 0.5f, 640, 0.2f));
            fx[POP][k] = drop(0.34f, 700 * p, 0.035f);
            fx[SNAP][k] = mix(struck(0.5f, 0.007f, 1.1f, 1900 * p, 1, 3100 * p, 0.7f, 760 * p, 0.6f), drop(0.12f, 1150 * p, 0.022f));
            fx[SPIT][k] = mix(brush(0.42f, 0.07f, 2600 * p, 0.004f), drop(0.14f, 900 * p, 0.03f));
            fx[PLOP][k] = mix(mix(drop(0.42f, 290 * p, 0.07f), later(drop(0.2f, 620 * p, 0.04f), 0.05f)), brush(0.18f, 0.08f, 1400, 0.004f));
            fx[THUMP][k] = struck(0.5f, 0.03f, 0.7f, 176 * p, 1, 371 * p, 0.6f, 790 * p, 0.35f);
            fx[PUNCH][k] = mix(drum(0.72f, 74 * p, 0.16f), struck(0.35f, 0.02f, 0.9f, 640 * p, 1, 1240 * p, 0.6f, 2300, 0.4f));
            fx[PUFF][k] = mix(drum(0.62f, 66 * p, 0.2f), mix(brush(0.5f, 0.16f, 1000, 0.006f), paper(0.4f, 0.2f, 0.05f)));
            fx[SPARK][k] = spark();
            fx[MEND][k] = bowl(0.09f, 1174.66f * (k == 1 ? 1 : k == 0 ? 0.8909f : 1.1225f), 0.6f);
            fx[REST][k] = mix(paper(0.30f, 0.2f, 0.12f), struck(0.34f, 0.07f, 0.3f, 96 * p, 1, 188 * p, 0.4f, 402 * p, 0.15f));
            fx[SHELL][k] = mix(struck(0.5f, 0.02f, 0.8f, 930 * p, 1, 1480 * p, 0.8f, 2350 * p, 0.6f), later(struck(0.26f, 0.016f, 0.6f, 1120 * p, 1, 1790 * p, 0.7f, 2700, 0.5f), 0.055f));
            fx[INK][k] = mix(sweep(0.42f, 0.42f, 900 * p), drop(0.2f, 240 * p, 0.08f));
            fx[SWISH][k] = sweep(0.34f, 0.34f, 2300 * p);
            fx[WIN][k] = mix(strings(0.36f, up, 0.13f, 1.6f), later(bowl(0.12f, 880, 1.4f), 0.52f));
            fx[LOSE][k] = strings(0.30f, down, 0.24f, 1.4f);
            fx[GIFT][k] = mix(strings(0.32f, gift, 0.1f, 1.4f), later(bowl(0.10f, 1174.66f, 1.3f), 0.3f));
            fx[START][k] = mix(clap(0.6f, 1), mix(later(clap(0.7f, 1.02f), 0.19f), later(drum(0.5f, 70, 0.22f), 0.19f)));
            fx[RISE][k] = strings(0.26f, new float[]{329.63f, 493.88f}, 0.11f, 1.0f);
        }
    }

    /** One turn of the string in samples, and the pitch that makes, with the small delay its softening adds. */
    private static final int TURN = 218;
    private static final double BASE = RATE / (TURN + 0.28);

    /** A plucked string with a wooden body: a burst of noise going round and round, losing its edge. */
    private float[] pluck(float g, float secs, float where) {
        int n = TURN, at = Math.max(1, (int) (n * where));
        float[] d = new float[n], o = new float[(int) (RATE * secs)];
        float l = 0;
        for (int i = 0; i < n; i++) { l += (noise() - l) * 0.55f; d[i] = l; }
        float[] e = d.clone();
        // Plucked near one end: overtones with a rest at that point go missing.
        for (int i = 0; i < n; i++) d[i] = (e[i] - e[(i + n - at) % n]) * 0.8f;
        float loss = (float) Math.pow(0.001, 1 / (BASE * Math.min(secs, 3.4f))), b1 = 0, b2 = 0, was = 0;
        double w = 2 * Math.PI * 245 / RATE, r = 0.992;
        for (int i = 0; i < o.length; i++) {
            int k = i % n;
            float v = d[k], next = d[(k + 1) % n];
            d[k] = loss * (0.72f * v + 0.28f * next);
            float body = (float) (2 * r * Math.cos(w)) * b1 - (float) (r * r) * b2 + v * 0.02f;
            b2 = b1; b1 = body;
            was += (v - was) * 0.7f;
            o[i] = g * (was + body * 0.7f) * Math.min(1, i / 40f);
        }
        return tail(o);
    }

    /** The one string, played at another pitch. */
    private float[] plucked(float g, double f, float secs) {
        double r = f / BASE;
        float[] o = new float[(int) Math.min(secs * RATE, (string.length - 2) / r)];
        for (int i = 0; i < o.length; i++) {
            double p = i * r;
            int k = (int) p;
            o[i] = g * (float) (string[k] + (string[k + 1] - string[k]) * (p - k)) * Math.min(1, 3f * (o.length - i) / o.length);
        }
        return tail(o);
    }

    private float[] strings(float g, float[] f, float gap, float secs) {
        float[] o = new float[0];
        for (int i = 0; i < f.length; i++) o = mix(o, later(plucked(g * (0.8f + 0.2f * (i + 1f) / f.length), f[i], secs), i * gap));
        return o;
    }

    /** Something hard that rings with three tones: wood, shell, stone. grit is the noise of the first touch. */
    private float[] struck(float g, float dec, float grit, float... m) {
        float[] o = new float[(int) (RATE * (dec * 7 + 0.02f))];
        float l = 0;
        for (int i = 0; i < o.length; i++) {
            float s = i / (float) RATE, v = 0;
            for (int k = 0; k < m.length; k += 2) v += m[k + 1] * (float) (Math.sin(2 * Math.PI * m[k] * s) * Math.exp(-s / dec * (1 + k * 0.35f)));
            l += (noise() - l) * 0.45f;
            o[i] = g * (v * 0.6f + l * grit * (float) Math.exp(-s / 0.004)) * Math.min(1, s * 2500);
        }
        return tail(o);
    }

    /** Two blocks of hard wood clapped together, as before a play. */
    private float[] clap(float g, float p) { return struck(g, 0.035f, 0.9f, 1120 * p, 1, 1870 * p, 0.8f, 3240 * p, 0.45f); }

    /** A large drum: the skin is tight for a moment and then sinks. */
    private float[] drum(float g, float f, float dec) {
        float[] o = new float[(int) (RATE * dec * 6)];
        float l = 0;
        double ph = 0, ph2 = 0;
        for (int i = 0; i < o.length; i++) {
            float s = i / (float) RATE;
            double q = f * (1 + 0.55 * Math.exp(-s / 0.028));
            ph += 2 * Math.PI * q / RATE;
            ph2 += 2 * Math.PI * q * 1.59 / RATE;
            l += (noise() - l) * 0.12f;
            o[i] = g * (float) (Math.sin(ph) * Math.exp(-s / dec) + 0.35 * Math.sin(ph2) * Math.exp(-s / (dec * 0.45)) + l * 1.6 * Math.exp(-s / 0.012)) * Math.min(1, s * 900);
        }
        return tail(o);
    }

    /** A drop falling into water: the bubble it takes down rings, rising as it shrinks. */
    private static float[] drop(float g, float f, float dec) {
        float[] o = new float[(int) (RATE * dec * 6)];
        double ph = 0;
        for (int i = 0; i < o.length; i++) {
            float s = i / (float) RATE;
            ph += 2 * Math.PI * f * (1 + 1.1 * s / dec * 0.35) / RATE;
            o[i] = g * (float) (Math.sin(ph) * Math.exp(-s / dec)) * Math.min(1, s * 700);
        }
        return tail(o);
    }

    /** Handmade paper moving: many tiny folds. rise is the part of the time in which it grows louder. */
    private float[] paper(float g, float secs, float rise) {
        float[] o = new float[(int) (RATE * secs)];
        float l = 0, h = 0, fold = 0;
        for (int i = 0; i < o.length; i++) {
            float t = i / (float) o.length, env = t < rise ? t / rise : 1 - (t - rise) / (1 - rise);
            if ((seed >>> 8 & 1023) < 9) fold = 0.4f + 0.6f * Math.abs(noise());
            fold *= 0.991f;
            l += (noise() * (0.22f + fold) - l) * 0.5f;
            h += (l - h) * 0.12f;
            o[i] = g * (l - h) * env * env * 1.5f;
        }
        return tail(o);
    }

    /** One pull of a wide brush over paper. */
    private float[] sweep(float g, float secs, float f) {
        float[] o = new float[(int) (RATE * secs)];
        float l = 0, h = 0, grain = 0, x = 0;
        for (int i = 0; i < o.length; i++) {
            float t = i / (float) o.length, k = (float) (1 - Math.exp(-2 * Math.PI * f * (0.7f + 0.9f * t) / RATE));
            if (i % 180 == 0) grain = 0.6f + 0.4f * noise();
            x += (grain - x) * 0.02f;
            l += (noise() - l) * k;
            h += (l - h) * k * 0.25f;
            o[i] = g * (l - h) * 1.7f * x * (float) (Math.pow(Math.sin(Math.PI * Math.pow(t, 0.6)), 1.4));
        }
        return tail(o);
    }

    /** A small singing bowl. */
    private static float[] bowl(float g, float f, float dec) {
        float[] o = new float[(int) (RATE * dec * 4.5f)];
        for (int i = 0; i < o.length; i++) {
            float s = i / (float) RATE;
            o[i] = g * Math.min(1, s * 300) * (float) (Math.sin(2 * Math.PI * f * s) * Math.exp(-s / dec) * (1 + 0.15 * Math.sin(s * 28)) + 0.4 * Math.sin(2 * Math.PI * f * 2.76 * s) * Math.exp(-s / (dec * 0.4)) + 0.15 * Math.sin(2 * Math.PI * f * 5.4 * s) * Math.exp(-s / (dec * 0.15)));
        }
        return tail(o);
    }

    private static float[] later(float[] a, float secs) {
        int n = (int) (secs * RATE);
        float[] o = new float[a.length + n];
        System.arraycopy(a, 0, o, n, a.length);
        return o;
    }

    private float noise() {
        seed = seed * 1103515245 + 12345;
        return seed * 4.6566129e-10f;
    }

    private float[] brush(float g, float dec, float f, float rise) {
        float[] o = new float[(int) (RATE * (dec * 5 + rise * 3))];
        float l = 0, h = 0, k = (float) (1 - Math.exp(-2 * Math.PI * f / RATE));
        for (int i = 0; i < o.length; i++) {
            float s = i / (float) RATE;
            l += (noise() - l) * k;
            h += (l - h) * 0.03f;
            o[i] = g * (l - h) * 2 * (float) (Math.exp(-s / dec) * (1 - Math.exp(-s / rise)));
        }
        return tail(o);
    }

    private float[] spark() {
        float[] o = new float[RATE / 5];
        float l = 0;
        for (int i = 0; i < o.length; i++) {
            float s = i / (float) RATE;
            l += (noise() * (float) (0.5 + 0.5 * Math.signum(Math.sin(s * 520 + 5 * Math.sin(s * 90)))) - l) * 0.4f;
            o[i] = (l * 0.22f + 0.07f * (float) Math.sin(2 * Math.PI * 1250 * s + 4 * Math.sin(s * 700))) * (float) Math.exp(-s / 0.045) * Math.min(1, s * 900);
        }
        return tail(o);
    }

    private static float[] mix(float[] a, float[] b) {
        float[] o = java.util.Arrays.copyOf(a, Math.max(a.length, b.length));
        for (int i = 0; i < b.length; i++) o[i] += b[i];
        return o;
    }

    private static float[] tail(float[] o) {
        int n = Math.min(700, o.length);
        for (int i = 0; i < n; i++) o[o.length - 1 - i] *= i / (float) n;
        return o;
    }

    public void play(int id, float gain, float pan, float rate) {
        int h = qHead;
        qId[h & 63] = id;
        qGain[h & 63] = gain;
        qPan[h & 63] = pan;
        qRate[h & 63] = rate;
        qHead = h + 1;
    }

    private void take() {
        int h = qHead;
        if (h - qTail > 60) qTail = h - 60;
        while (qTail < h) {
            int k = qTail++ & 63, slot = 0;
            double far = -1;
            for (int i = 0; i < VOICES; i++) {
                if (vData[i] == null) { slot = i; break; }
                if (vPos[i] > far) { far = vPos[i]; slot = i; }
            }
            int id = qId[k];
            if (fx[id][TAKES - 1] == null) continue;
            take[id] = (take[id] + 1) % TAKES;
            vData[slot] = fx[id][take[id]];
            vPos[slot] = 0;
            vRate[slot] = qRate[k];
            float p = Math.max(-1, Math.min(1, qPan[k])) * 0.7f;
            vL[slot] = qGain[k] * (float) Math.sqrt((1 - p) / 2) * 1.25f;
            vR[slot] = qGain[k] * (float) Math.sqrt((1 + p) / 2) * 1.25f;
        }
    }

    private void string(double f, float gain, float pan) {
        sPos[sNext] = 1;
        sRate[sNext] = f / BASE;
        sGain[sNext] = gain;
        sPan[sNext] = pan;
        sNext = (sNext + 1) % STRINGS;
    }

    private void tone(double f, double slide, float a, float att, float dec, double secs, float pan, float fm, float fmDec, float ratio) {
        for (Tone q : tones) {
            if (q.on) continue;
            q.on = true;
            q.ph = 0;
            q.f = f; q.slide = slide; q.a = a; q.att = att; q.dec = dec; q.left = secs; q.pan = pan;
            q.fm = fm; q.fmEnv = 1; q.fmDec = fmDec; q.ratio = ratio; q.env = 0;
            return;
        }
    }

    /** Fills interleaved stereo samples. */
    public void render(short[] out, int frames) {
        take();
        float fxGain = effects;
        for (int i = 0; i < frames; i++) {
            masterNow += (master - masterNow) * 0.0003f;
            float l = 0, r = 0;
            for (int v = 0; v < VOICES; v++) {
                float[] d = vData[v];
                if (d == null) continue;
                int p = (int) vPos[v];
                if (p + 1 >= d.length) { vData[v] = null; continue; }
                float f = (float) (vPos[v] - p), s = (d[p] + (d[p + 1] - d[p]) * f) * fxGain;
                l += s * vL[v];
                r += s * vR[v];
                vPos[v] += vRate[v];
            }
            float wet = (l + r) * 0.12f;

            boolean same = placeNow == place;
            ambNow += ((same ? ambience : 0) - ambNow) * 0.00006f;
            if (!same && ambNow < 0.01f) placeNow = place;
            if (ambNow > 0.002f && placeNow >= 0) {
                // Slow swells of filtered noise; each shore has its own depth, brightness and pace.
                float n = noise(), m = noise(), deep = DEEP[placeNow], bright = BRIGHT[placeNow];
                a1 += (n - a1) * 0.012f; a2 += (m - a2) * 0.012f;
                b1 += (a1 - b1) * 0.05f; b2 += (a2 - b2) * 0.05f;
                c1 += (n - c1) * 0.13f; c2 += (m - c2) * 0.12f;
                double tt = t * PACE[placeNow];
                float w1 = 0.5f + 0.5f * (float) Math.sin(tt * 0.55 + Math.sin(tt * 0.13) * 1.6), w2 = 0.5f + 0.5f * (float) Math.sin(tt * 0.43 + 2.1);
                l += (b1 * deep * (0.7f + 0.8f * w1) + c1 * bright * w1 * w1 * w1) * ambNow;
                r += (b2 * deep * (0.7f + 0.8f * w2) + c2 * bright * w2 * w2 * w2) * ambNow;
            }

            if ((i & 63) == 0) schedule(64f / RATE);
            float tl = 0, tr = 0;
            for (Tone q : tones) {
                if (!q.on) continue;
                q.left -= 1.0 / RATE;
                if (q.left > 0) q.env += (1 - q.env) * q.att;
                else q.env *= q.dec;
                if (q.left <= 0 && q.env < 0.0004f) { q.on = false; continue; }
                q.f += q.slide / RATE;
                q.fmEnv *= q.fmDec;
                q.ph += 2 * Math.PI * q.f / RATE;
                float s = (float) Math.sin(q.ph + q.fm * q.fmEnv * Math.sin(q.ph * q.ratio)) * q.env * q.a;
                tl += s * (1 - q.pan);
                tr += s * (1 + q.pan);
            }
            for (int k = 0; k < STRINGS; k++) {
                if (sPos[k] <= 0 || string == null) continue;
                int p = (int) sPos[k];
                if (p + 1 >= string.length) { sPos[k] = 0; continue; }
                float f = (float) (sPos[k] - p), s = (string[p] + (string[p + 1] - string[p]) * f) * sGain[k];
                tl += s * (1 - sPan[k]);
                tr += s * (1 + sPan[k]);
                sPos[k] += sRate[k];
            }
            // Two soft crossing echoes that lose their edge, like sound under water.
            float el = echoL[eL], er = echoR[eR];
            dampL += (el - dampL) * 0.35f;
            dampR += (er - dampR) * 0.35f;
            l += tl + dampL * 0.8f;
            r += tr + dampR * 0.8f;
            echoL[eL] = (tl + wet) * 0.5f + dampR * 0.45f;
            echoR[eR] = (tr + wet) * 0.5f + dampL * 0.45f;
            if (++eL == echoL.length) eL = 0;
            if (++eR == echoR.length) eR = 0;
            t += 1.0 / RATE;
            out[i * 2] = clip(l * masterNow);
            out[i * 2 + 1] = clip(r * masterNow);
        }
    }

    private static final float[] DEEP = {2.2f, 1.8f, 3.0f, 2.8f, 2.6f, 2.9f, 3.2f, 2.0f}, BRIGHT = {0.10f, 0.14f, 0.03f, 0.06f, 0.03f, 0.07f, 0.02f, 0.05f},
            PACE = {1, 1.2f, 0.6f, 0.9f, 0.5f, 0.8f, 0.45f, 0.6f};

    private static short clip(float v) {
        v *= 0.85f;
        // Gentle rounding instead of a hard edge when many things sound at once.
        v = v / (1 + Math.abs(v) * 0.4f);
        return (short) (Math.max(-1, Math.min(1, v)) * 32000);
    }

    /** Old five-note scales and home notes, one pair for each shore. */
    private static final int[][] SCALE = {{0, 2, 5, 7, 9}, {0, 4, 5, 7, 11}, {0, 2, 3, 7, 9}, {0, 2, 3, 7, 8}, {0, 2, 5, 7, 10}, {0, 3, 5, 7, 10}, {0, 1, 5, 7, 8}, {0, 4, 5, 7, 11}};
    private static final double[] HOME = {174.61, 196, 164.81, 146.83, 174.61, 155.56, 146.83, 185};
    private static final int[] ROOTS = {0, 3, 1, 4, 0, 2, 3, 1};
    /** Phrases of sixteen steps, as places on the scale. A dot is a rest: silence is half of this music. */
    private static final String[] PHRASE = {
        "7..5..4...2.....", "4.5.7.....9.7...", "9..7.5....4.....", "5...4.2...0.....", "2.4.5...7..5....", "............7.9.", "7.7.5.4.5.......", "0...2...4...5.7.",
        "9...............", "5..7..9..A..9...", "4...2...........", "A.9.7.5.7.......",
    };
    /** The order in which they are played, with quiet bars between them. */
    private static final int[] ORDER = {0, 3, 1, 2, -1, 4, 6, 10, 7, 9, 2, 8, -1, 1, 11, 3, 5, 0, 10, -1};

    private double note(int d) {
        int p = placeNow < 0 ? 0 : placeNow, o = (d + 100) / 5 - 20;
        return HOME[p] * Math.pow(2, o + SCALE[p][(d + 100) % 5] / 12.0);
    }

    private void schedule(float dt) {
        musNow += ((otherMusic ? 0 : music) - musNow) * 0.004f;
        if (musNow > 0.02f) {
            beat -= dt;
            if (beat <= 0) {
                beat += 0.44 + 0.03 * Math.sin(step * 0.39);
                int bar = step / 16;
                if (step % 16 == 0) {
                    // A low, slow chord under every bar.
                    phrase = ROOTS[bar % ROOTS.length];
                    tone(note(phrase - 5), 0, 0.055f * musNow, 0.00003f, 0.99996f, 6.2, 0, 0.15f, 1, 1);
                    tone(note(phrase + 2), 0, 0.028f * musNow, 0.00002f, 0.99996f, 6.2, -0.5f, 0.1f, 1, 2);
                    tone(note(phrase + 4), 0, 0.026f * musNow, 0.00002f, 0.99996f, 6.2, 0.5f, 0.1f, 1, 2);
                }
                // In a battle only every other phrase is played.
                int which = ORDER[(bar + placeNow * 3 + 20) % ORDER.length];
                char c = which < 0 || battle && bar % 2 == 1 ? '.' : PHRASE[which].charAt(step % 16);
                if (c != '.') {
                    int d = Character.digit(c, 16);
                    float loud = (step % 4 == 0 ? 0.135f : 0.10f) + 0.02f * rnd.nextFloat();
                    string(note(d + (which % 3 == 1 ? ROOTS[bar % ROOTS.length] % 2 : 0)), loud * musNow, d * 0.07f - 0.35f);
                    // The first note of a phrase is answered an octave below.
                    if (step % 16 == 0) string(note(d - 5), loud * 0.7f * musNow, -0.2f);
                }
                step++;
            }
        }
        if (ambNow < 0.05f || placeNow < 0) return;
        callT -= dt;
        if (callT > 0) return;
        callT = 1.2f + rnd.nextFloat() * 4.5f;
        float pan = rnd.nextFloat() * 1.4f - 0.7f;
        if (rnd.nextFloat() < 0.7f) {
            // A few bubbles rising past.
            float f = 380 + rnd.nextInt(500);
            tone(f, f * 5, 0.013f * ambNow, 0.01f, 0.9985f, 0.03, pan, 0, 1, 1);
            if (rnd.nextFloat() < 0.6f) callT = 0.09f + rnd.nextFloat() * 0.12f;
        } else if (placeNow == 6) tone(note(10 + rnd.nextInt(5)) * 2, 0, 0.008f * ambNow, 0.001f, 0.99996f, 0.1, pan, 0.4f, 1, 2);
        else if (placeNow == 5) tone(210 + rnd.nextInt(40), -25, 0.012f * ambNow, 0.0004f, 0.9998f, 0.35, pan, 1.4f, 1, 0.51f);
        else if (placeNow < 2) tone(1300 + rnd.nextInt(300), -900, 0.008f * ambNow, 0.001f, 0.9996f, 0.25, pan, 0.8f, 1, 2);
    }
}
