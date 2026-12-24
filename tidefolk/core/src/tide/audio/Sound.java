package tide.audio;

import java.util.Random;

/**
 * All sound, made while the game runs: short effects, the murmur of each shore, and slow music that never repeats
 * exactly. render is called from the audio thread; everything else may be called from the game.
 */
public final class Sound {
    public static final int RATE = 48000;
    public static final int TAP = 0, LIFT = 1, PLACE = 2, GROW = 3, POP = 4, SNAP = 5, SPIT = 6, PLOP = 7, THUMP = 8, PUNCH = 9,
            PUFF = 10, SPARK = 11, MEND = 12, REST = 13, SHELL = 14, INK = 15, SWISH = 16, WIN = 17, LOSE = 18, GIFT = 19,
            START = 20, BACK = 21, RISE = 22, COUNT = 23;

    private final float[][] fx = new float[COUNT][];
    private static final int VOICES = 28;
    private final float[][] vData = new float[VOICES][];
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
    private int step, phrase, last = 4;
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
        fx[TAP] = bubble(0.22f, 620, 900, 0.03f);
        fx[LIFT] = bubble(0.24f, 420, 760, 0.05f);
        fx[PLACE] = mix(thud(0.5f, 120, 0.07f, 0.55f), bubble(0.16f, 300, 420, 0.05f));
        fx[GROW] = bells(0.2f, new float[]{523.25f, 659.25f, 783.99f}, 0.35f, 0.07f);
        fx[POP] = bubble(0.3f, 500, 1300, 0.03f);
        fx[SNAP] = mix(thud(0.35f, 420, 0.018f, 1.2f), bubble(0.12f, 900, 1500, 0.02f));
        fx[SPIT] = brush(0.3f, 0.06f, 2600, 0.004f);
        fx[PLOP] = mix(bubble(0.42f, 210, 460, 0.06f), brush(0.16f, 0.07f, 1200, 0.004f));
        fx[THUMP] = thud(0.42f, 135, 0.05f, 0.5f);
        fx[PUNCH] = mix(thud(0.9f, 78, 0.1f, 0.9f), bubble(0.2f, 180, 90, 0.08f));
        fx[PUFF] = mix(thud(0.8f, 70, 0.16f, 0.8f), brush(0.5f, 0.16f, 900, 0.006f));
        fx[SPARK] = spark();
        fx[MEND] = bells(0.08f, new float[]{1046.5f, 1318.5f}, 0.25f, 0.06f);
        fx[REST] = bubble(0.2f, 520, 210, 0.13f);
        fx[SHELL] = thud(0.5f, 640, 0.03f, 1.4f);
        fx[INK] = brush(0.4f, 0.2f, 500, 0.03f);
        fx[SWISH] = brush(0.2f, 0.12f, 1500, 0.05f);
        fx[WIN] = bells(0.2f, new float[]{392, 523.25f, 659.25f, 783.99f, 1046.5f}, 0.9f, 0.12f);
        fx[LOSE] = bells(0.17f, new float[]{392, 349.23f, 293.66f, 261.63f}, 0.8f, 0.2f);
        fx[GIFT] = bells(0.17f, new float[]{659.25f, 783.99f, 987.77f, 1318.5f}, 0.8f, 0.09f);
        fx[START] = mix(bells(0.14f, new float[]{261.63f, 392, 523.25f}, 0.6f, 0.1f), brush(0.3f, 0.35f, 700, 0.15f));
        fx[BACK] = bubble(0.2f, 760, 480, 0.04f);
        fx[RISE] = bells(0.13f, new float[]{440, 659.25f}, 0.5f, 0.1f);
    }

    private float noise() {
        seed = seed * 1103515245 + 12345;
        return seed * 4.6566129e-10f;
    }

    /** A bubble: one tone gliding to another. */
    private static float[] bubble(float g, float f0, float f1, float dec) {
        float[] o = new float[(int) (RATE * dec * 6)];
        double ph = 0;
        for (int i = 0; i < o.length; i++) {
            float s = i / (float) RATE;
            double f = f1 + (f0 - f1) * Math.exp(-s / (dec * 0.8));
            ph += 2 * Math.PI * f / RATE;
            o[i] = g * (float) ((Math.sin(ph) + 0.18 * Math.sin(2 * ph)) * Math.exp(-s / dec)) * Math.min(1, s * 500);
        }
        return tail(o);
    }

    private float[] thud(float g, float f, float dec, float grit) {
        float[] o = new float[(int) (RATE * (dec * 6 + 0.05f))];
        float l = 0;
        for (int i = 0; i < o.length; i++) {
            float s = i / (float) RATE;
            l += (noise() - l) * 0.2f;
            o[i] = g * ((float) (Math.sin(2 * Math.PI * (f * s + 1.3 * (1 - Math.exp(-s * 45)))) * Math.exp(-s / dec)) + l * grit * 1.3f * (float) Math.exp(-s / 0.016)) * Math.min(1, s * 1200);
        }
        return tail(o);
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

    /** Struck glass, one note after another. */
    private static float[] bells(float g, float[] f, float dec, float gap) {
        float[] o = new float[(int) (RATE * (dec * 4.5f + gap * f.length))];
        for (int k = 0; k < f.length; k++)
            for (int i = (int) (k * gap * RATE), at = i; i < o.length; i++) {
                float s = (i - at) / (float) RATE;
                o[i] += g * Math.min(1, s * 200) * (float) (Math.sin(2 * Math.PI * f[k] * s + 0.9 * Math.exp(-s / (dec * 0.2)) * Math.sin(2 * Math.PI * f[k] * 4.01 * s)) * Math.exp(-s / dec));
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
            vData[slot] = fx[qId[k]];
            vPos[slot] = 0;
            vRate[slot] = qRate[k];
            float p = Math.max(-1, Math.min(1, qPan[k])) * 0.7f;
            vL[slot] = qGain[k] * (float) Math.sqrt((1 - p) / 2) * 1.25f;
            vR[slot] = qGain[k] * (float) Math.sqrt((1 + p) / 2) * 1.25f;
        }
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

    /** Five-note scales and home notes, one pair for each shore. */
    private static final int[][] SCALE = {{0, 2, 4, 7, 9}, {0, 2, 5, 7, 9}, {0, 3, 5, 7, 10}, {0, 2, 3, 7, 9}, {0, 2, 5, 7, 10}, {0, 3, 5, 8, 10}, {0, 2, 6, 7, 11}, {0, 4, 7, 9, 11}};
    private static final double[] HOME = {174.61, 196, 164.81, 146.83, 174.61, 155.56, 146.83, 185};
    private static final int[] ROOTS = {0, 3, 1, 4, 0, 2, 3, 1};

    private double note(int d) {
        int p = placeNow < 0 ? 0 : placeNow, o = (d + 100) / 5 - 20;
        return HOME[p] * Math.pow(2, o + SCALE[p][(d + 100) % 5] / 12.0);
    }

    private void schedule(float dt) {
        musNow += ((otherMusic ? 0 : music) - musNow) * 0.004f;
        if (musNow > 0.02f) {
            beat -= dt;
            if (beat <= 0) {
                beat += 0.46;
                int bar = step / 16;
                if (step % 16 == 0) {
                    // A low, slow chord under every bar.
                    phrase = ROOTS[bar % ROOTS.length];
                    tone(note(phrase - 5), 0, 0.055f * musNow, 0.00003f, 0.99996f, 6.2, 0, 0.15f, 1, 1);
                    tone(note(phrase + 2), 0, 0.028f * musNow, 0.00002f, 0.99996f, 6.2, -0.5f, 0.1f, 1, 2);
                    tone(note(phrase + 4), 0, 0.026f * musNow, 0.00002f, 0.99996f, 6.2, 0.5f, 0.1f, 1, 2);
                }
                // Plucked notes wander around the chord in small steps, with room to breathe.
                float chance = step % 4 == 0 ? 0.62f : step % 2 == 0 ? 0.36f : 0.12f;
                if (bar % 4 == 3) chance *= 0.4f;
                if (battle) chance *= 0.65f;
                if (rnd.nextFloat() < chance) {
                    last += rnd.nextInt(5) - 2;
                    if (last < 3 || last > 13) last = phrase + 5;
                    if (step % 16 == 0) last = phrase + 5;
                    tone(note(last), 0, (0.05f + 0.025f * rnd.nextFloat()) * musNow, 0.02f, 0.99991f, 0.012, rnd.nextFloat() * 0.8f - 0.4f, 1.1f, 0.9993f, 3.01f);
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
