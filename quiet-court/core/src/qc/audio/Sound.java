package qc.audio;

import java.util.Random;

/**
 * All sound, made from scratch while the game runs: short synthesized effects, a living ambience for each venue and
 * slow generative music. render is called from the audio thread; everything else may be called from the game.
 */
public final class Sound {
    public static final int RATE = 48000;
    public static final int HIT = 0, HIT_SOFT = 1, HIT_HARD = 2, BOUNCE = 3, BOUNCE_CLAY = 4, BOUNCE_WOOD = 5, NET = 6,
            CORD = 7, TAP = 8, POINT = 9, REST = 10, WIN = 11, STEP = 12, TARGET = 13, READY = 14, COUNT = 15;

    private final float[][] fx = new float[COUNT][];
    private static final int VOICES = 24;
    private final float[][] vData = new float[VOICES][];
    private final double[] vPos = new double[VOICES], vRate = new double[VOICES];
    private final float[] vL = new float[VOICES], vR = new float[VOICES];
    // Requests cross threads through a small ring.
    private final int[] qId = new int[64];
    private final float[] qGain = new float[64], qPan = new float[64], qRate = new float[64];
    private volatile int qHead;
    private int qTail;

    public volatile float effects = 1, ambience = 0.7f, music = 0.5f;
    /** Set while another app is playing music; the game's own music then stays silent. */
    public volatile boolean otherMusic;
    public volatile int place = -1;
    /** Fades everything out while the app is in the background or paused. */
    public volatile float master = 1;
    private float masterNow, ambNow, musNow;
    private int placeNow = -1;

    private final Random rnd = new Random(9);
    private int seed = 12345;
    private float lp1, lp2, lp3, br, bl2;
    private double t;
    // Occasional calls: birds, gulls, crickets, chimes.
    private float callT = 1.5f;
    private final Tone[] tones = new Tone[20];
    private double beat;
    private int step;
    private float[] echoL = new float[21600], echoR = new float[27200];
    private int eL, eR;

    private static final class Tone {
        double ph, ph2, f, slide, vib;
        float a, dec, att, env, pan, fm;
        double left;
        boolean on;
    }

    public Sound() {
        for (int i = 0; i < tones.length; i++) tones[i] = new Tone();
        fx[HIT] = hit(0.9f, 430, 0.075f, 0.55f);
        fx[HIT_SOFT] = hit(0.55f, 360, 0.09f, 0.35f);
        fx[HIT_HARD] = hit(1.0f, 520, 0.085f, 0.8f);
        fx[BOUNCE] = thud(0.6f, 190, 0.05f, 0.25f);
        fx[BOUNCE_CLAY] = thud(0.55f, 150, 0.055f, 0.5f);
        fx[BOUNCE_WOOD] = thud(0.65f, 240, 0.07f, 0.12f);
        fx[NET] = brush(0.30f, 0.16f, 900);
        fx[CORD] = thud(0.4f, 320, 0.04f, 0.4f);
        fx[TAP] = bell(0.18f, new float[]{660, 1320}, 0.07f, 0);
        fx[POINT] = bell(0.26f, new float[]{523.25f, 783.99f}, 0.5f, 0.09f);
        fx[REST] = bell(0.17f, new float[]{392, 329.63f}, 0.5f, 0.12f);
        fx[WIN] = bell(0.26f, new float[]{392, 523.25f, 659.25f, 783.99f}, 1.0f, 0.16f);
        fx[STEP] = brush(0.10f, 0.05f, 1500);
        fx[TARGET] = bell(0.24f, new float[]{659.25f, 987.77f}, 0.4f, 0.06f);
        fx[READY] = bell(0.10f, new float[]{440}, 0.5f, 0);
    }

    private float noise() {
        seed = seed * 1103515245 + 12345;
        return seed * 4.6566129e-10f;
    }

    /** A racket strike: a short felt thump over the ring of the strings. */
    private float[] hit(float gain, float f, float dec, float bright) {
        float[] o = new float[RATE / 3];
        float l = 0, l2 = 0;
        for (int i = 0; i < o.length; i++) {
            float s = i / (float) RATE;
            float n = noise();
            l += (n - l) * (0.12f + 0.35f * bright);
            l2 += (l - l2) * 0.6f;
            float body = (float) Math.sin(2 * Math.PI * (f * 0.42 * s + 14 * (1 - Math.exp(-s * 60)) / 6)) * (float) Math.exp(-s / 0.035);
            float ring = (float) (Math.sin(2 * Math.PI * f * s) + 0.5 * Math.sin(2 * Math.PI * f * 2.31 * s)) * (float) Math.exp(-s / dec) * 0.28f;
            float snap = l2 * (float) Math.exp(-s / 0.012) * (0.9f + bright);
            o[i] = gain * (0.75f * body + ring + snap) * Math.min(1, s * 1800);
        }
        return tail(o);
    }

    private float[] thud(float gain, float f, float dec, float grit) {
        float[] o = new float[RATE / 4];
        float l = 0;
        for (int i = 0; i < o.length; i++) {
            float s = i / (float) RATE;
            l += (noise() - l) * 0.22f;
            o[i] = gain * ((float) Math.sin(2 * Math.PI * (f * s + 1.6 * (1 - Math.exp(-s * 50)))) * (float) Math.exp(-s / dec)
                    + l * grit * 1.6f * (float) Math.exp(-s / (0.018 + grit * 0.03))) * Math.min(1, s * 1200);
        }
        return tail(o);
    }

    private float[] brush(float gain, float dec, float f) {
        float[] o = new float[(int) (RATE * dec * 5)];
        float l = 0, h = 0, k = (float) (1 - Math.exp(-2 * Math.PI * f / RATE));
        for (int i = 0; i < o.length; i++) {
            float s = i / (float) RATE;
            l += (noise() - l) * k;
            h += (l - h) * 0.02f;
            o[i] = gain * (l - h) * 2.2f * (float) Math.exp(-s / dec) * Math.min(1, s * 300);
        }
        return tail(o);
    }

    private float[] bell(float gain, float[] f, float dec, float gap) {
        float[] o = new float[(int) (RATE * (dec * 4.5f + gap * f.length))];
        for (int k = 0; k < f.length; k++) {
            int at = (int) (k * gap * RATE);
            for (int i = at; i < o.length; i++) {
                float s = (i - at) / (float) RATE;
                o[i] += gain * Math.min(1, s * 160) * (float) (Math.sin(2 * Math.PI * f[k] * s) * Math.exp(-s / dec)
                        + 0.22 * Math.sin(2 * Math.PI * f[k] * 3.93 * s) * Math.exp(-s / (dec * 0.22)));
            }
        }
        return tail(o);
    }

    private static float[] tail(float[] o) {
        int n = Math.min(600, o.length);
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

    private void tone(double f, double slide, float a, float att, float dec, double secs, float pan, float fm, double vib) {
        for (Tone q : tones) {
            if (q.on) continue;
            q.on = true;
            q.ph = q.ph2 = 0;
            q.f = f; q.slide = slide; q.a = a; q.att = att; q.dec = dec; q.left = secs; q.pan = pan; q.fm = fm; q.vib = vib;
            q.env = 0;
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
                if (p + 1 >= d.length) {
                    vData[v] = null;
                    continue;
                }
                float f = (float) (vPos[v] - p), s = (d[p] + (d[p + 1] - d[p]) * f) * fxGain;
                l += s * vL[v];
                r += s * vR[v];
                vPos[v] += vRate[v];
            }
            float wet = (l + r) * 0.10f;

            // Venue ambience, cross-faded when the place changes.
            boolean same = placeNow == place;
            ambNow += ((same ? ambience : 0) - ambNow) * 0.00006f;
            if (!same && ambNow < 0.01f) placeNow = place;
            float al = 0, ar = 0;
            if (ambNow > 0.002f && placeNow >= 0) {
                float n = noise(), m = noise();
                lp1 += (n - lp1) * 0.020f;
                lp2 += (m - lp2) * 0.022f;
                br += (n - br) * 0.14f;
                bl2 += (m - bl2) * 0.12f;
                lp3 += (lp1 - lp3) * 0.02f;
                double tt = t;
                float w1, w2, hi;
                switch (placeNow) {
                    case 0: // waves folding on sand
                        w1 = 0.5f + 0.5f * (float) Math.sin(tt * 0.62 + Math.sin(tt * 0.13) * 1.5);
                        w2 = 0.5f + 0.5f * (float) Math.sin(tt * 0.49 + 2);
                        al = lp1 * (0.5f + 1.5f * w1 * w1) + br * 0.16f * w1 * w1 * w1;
                        ar = lp2 * (0.5f + 1.5f * w2 * w2) + bl2 * 0.16f * w2 * w2 * w2;
                        break;
                    case 4: // a city far below
                        w1 = 0.7f + 0.3f * (float) Math.sin(tt * 0.21);
                        al = lp3 * 4.2f * w1 + lp1 * 0.18f;
                        ar = lp3 * 4.2f * (1.4f - w1) + lp2 * 0.18f;
                        break;
                    case 6: // water trickling among the ferns
                        w1 = 0.7f + 0.3f * (float) Math.sin(tt * 2.1 + 2 * Math.sin(tt * 0.9));
                        al = lp1 * 0.35f + (br - lp1) * 0.10f * w1;
                        ar = lp2 * 0.35f + (bl2 - lp2) * 0.10f * (1.5f - w1);
                        break;
                    default: // wind in leaves, grass or over snow
                        hi = placeNow == 7 || placeNow == 5 ? 0.02f : 0.07f;
                        w1 = 0.55f + 0.45f * (float) Math.sin(tt * 0.33 + Math.sin(tt * 0.17) * 2);
                        w2 = 0.55f + 0.45f * (float) Math.sin(tt * 0.27 + 1.3);
                        al = lp1 * (0.35f + 0.9f * w1) + br * hi * w1;
                        ar = lp2 * (0.35f + 0.9f * w2) + bl2 * hi * w2;
                }
                l += al * ambNow * 0.62f;
                r += ar * ambNow * 0.62f;
            }

            if ((i & 63) == 0) schedule(64f / RATE);
            float tl = 0, tr = 0;
            for (Tone q : tones) {
                if (!q.on) continue;
                q.left -= 1.0 / RATE;
                if (q.left > 0) q.env += (1 - q.env) * q.att;
                else q.env *= q.dec;
                if (q.left <= 0 && q.env < 0.0004f) {
                    q.on = false;
                    continue;
                }
                q.f += q.slide / RATE;
                double f = q.f * (1 + q.vib * Math.sin(q.ph2 * 0.02));
                q.ph += 2 * Math.PI * f / RATE;
                q.ph2 += 2 * Math.PI * 25 * 2 / RATE * 6;
                float s = (float) Math.sin(q.ph + q.fm * Math.sin(q.ph * 2)) * q.env * q.a;
                tl += s * (1 - q.pan);
                tr += s * (1 + q.pan);
            }
            // A soft pair of echoes stands in for a room.
            float el = echoL[eL], er = echoR[eR];
            l += tl + el * 0.8f;
            r += tr + er * 0.8f;
            echoL[eL] = (tl + wet * 0.5f) * 0.55f + er * 0.36f;
            echoR[eR] = (tr + wet * 0.5f) * 0.55f + el * 0.36f;
            if (++eL == echoL.length) eL = 0;
            if (++eR == echoR.length) eR = 0;
            t += 1.0 / RATE;

            out[i * 2] = clip(l * masterNow);
            out[i * 2 + 1] = clip(r * masterNow);
        }
    }

    private static short clip(float v) {
        v *= 0.85f;
        // Gentle rounding instead of a hard edge when many things sound at once.
        v = v / (1 + Math.abs(v) * 0.35f);
        return (short) (Math.max(-1, Math.min(1, v)) * 32000);
    }

    private static final int[][] CHORDS = {{0, 7, 14, 16}, {-3, 4, 12, 19}, {-7, 5, 9, 16}, {-5, 2, 7, 14}, {-3, 4, 7, 12}, {-7, 0, 9, 12}};
    private static final int[] PENTA = {0, 2, 4, 7, 9, 12, 14, 16, 19, 21};

    private void schedule(float dt) {
        musNow += ((otherMusic ? 0 : music) - musNow) * 0.01f;
        if (musNow > 0.02f) {
            beat -= dt;
            if (beat <= 0) {
                beat = 1.15;
                double root = 196; // G
                if (step % 8 == 0) {
                    int[] c = CHORDS[(step / 8 + (step / 48)) % CHORDS.length];
                    for (int k = 0; k < c.length; k++)
                        tone(root * Math.pow(2, c[k] / 12.0), 0, 0.034f * musNow, 0.00002f, 0.99997f, 8.2, (k - 1.5f) * 0.35f, 0.12f, 0.0015);
                }
                if (rnd.nextFloat() < 0.42f) {
                    int n = PENTA[rnd.nextInt(PENTA.length)] + 12;
                    tone(root * Math.pow(2, n / 12.0), 0, 0.045f * musNow, 0.004f, 0.99994f, 0.05, rnd.nextFloat() - 0.5f, 0.35f, 0);
                }
                step++;
            }
        }
        if (ambNow < 0.05f || placeNow < 0) return;
        callT -= dt;
        if (callT > 0) return;
        float a = ambNow, pan = rnd.nextFloat() * 1.4f - 0.7f;
        callT = 2.5f + rnd.nextFloat() * 6;
        switch (placeNow) {
            case 0:
                if (rnd.nextFloat() < 0.4f) tone(1250 + rnd.nextInt(250), -900, 0.016f * a, 0.001f, 0.9996f, 0.28, pan, 0.8f, 0.02);
                break;
            case 1: case 2: case 3: case 6: {
                int n = 2 + rnd.nextInt(4);
                double f = placeNow == 2 ? 2100 : 2600 + rnd.nextInt(1300);
                tone(f, (rnd.nextFloat() - 0.3f) * 4500, 0.014f * a, 0.004f, 0.9990f, 0.07 + 0.03 * n, pan, 0.2f, 0.03);
                if (n > 3) callT = 0.18f + rnd.nextFloat() * 0.2f;
                break;
            }
            case 5: case 4:
                tone(3900 + rnd.nextInt(200), 0, 0.0045f * a, 0.002f, 0.9994f, 0.5, pan, 0.0f, 0.06);
                break;
            default:
                tone(PENTA[rnd.nextInt(5)] * 60 + 780, 0, 0.012f * a, 0.002f, 0.99993f, 0.03, pan, 0.6f, 0);
        }
    }
}
