package farpost.gfx;

import farpost.U;

import static farpost.gfx.Pose.*;

/** What people do when they are not kicking or diving: wait, and answer to what just happened. Written over standing, walking or running. */
final class Acts {
    private Acts() {}
    static final int NONE = 0, HIPS = 1, HEAD = 2, WIDE = 3, UP = 4, PUMP = 5, CLAP = 6, POINT = 7, BENT = 8, ROAR = 9, THROW = 10, FACE = 11, SHRUG = 12, HANG = 13, EARS = 14, HOP = 15, WIPE = 16, QUAD = 17, TUG = 18, CROSS = 19, LOOSE = 20, ONE = 21, WAVE = 22, SHOUT = 23;

    /** The face that goes with it. */
    static int mood(int act, float t) {
        switch (act) {
            case HEAD: return t < 0.9f ? Face.SHOCK : Face.SAD;
            case WIDE: case UP: case POINT: case EARS: case WAVE: return Face.GLAD;
            case PUMP: case ROAR: case HOP: case SHOUT: return Face.SHOUT;
            case CLAP: return Face.SMILE;
            case THROW: return Face.CROSS;
            case HIPS: case BENT: case FACE: case HANG: return Face.SAD;
            default: return Face.CALM;
        }
    }

    /** Slow wandering between -1 and 1, different for everyone and everything. */
    static float drift(float t, int seed, int what, float pace) {
        float a = seed * 2.399f + what * 1.713f; t *= pace;
        return 0.5f * U.sin(t + a * 3) + 0.32f * U.sin(t * 1.618f + a * 5 + 1) + 0.18f * U.sin(t * 2.71f + a * 7 + 2);
    }

    /** Standing with nothing to do: the weight on one leg and now and then on the other, a look around, breath. */
    static void idle(float[] o, float clock, int seed) {
        System.arraycopy(stand(), 0, o, 0, N);
        float w = U.clamp(drift(clock, seed, 1, 0.75f) * 4.2f, -1, 1), b = U.sin(clock * 1.75f + seed), s = drift(clock, seed, 2, 1.1f), l = Math.abs(w);
        o[PX] = 0.078f * w + 0.010f * s; o[PZ] = 0.018f * drift(clock, seed, 3, 1.1f); o[PY] = 0.930f - 0.010f * (1 - l) + b * 0.003f;
        o[ROLL] = 0.115f * w; o[YAW] = -0.16f * w; o[PITCH] = -0.03f; o[CROLL] = -0.175f * w; o[CYAW] = 0.13f * w + 0.08f * s; o[CPITCH] = 0.07f + b * 0.014f;
        o[HYAW] = 0.42f * drift(clock, seed, 4, 0.8f); o[HPITCH] = 0.02f + 0.08f * drift(clock, seed, 5, 0.8f); o[HROLL] = 0.09f * w + 0.06f * drift(clock, seed, 6, 0.8f);
        // The idle leg rests ahead, turned out, its knee soft.
        float lf = U.clamp(-w, 0, 1), rf = U.clamp(w, 0, 1);
        o[LF] = 0.125f + 0.055f * lf; o[RF] = -0.125f - 0.055f * rf; o[LF + 2] = 0.15f * lf - 0.02f; o[RF + 2] = 0.15f * rf - 0.02f;
        o[LTOE] = 0.20f + 0.26f * lf; o[RTOE] = -0.20f - 0.26f * rf;
        own(o, 1);
        arm(o, 1, 0.075f + 0.02f * s + 0.03f * lf, -0.470f, 0.075f + 0.05f * drift(clock, seed, 7, 1.1f), 0.45f, -0.2f, -0.9f, 1); arm(o, -1, 0.070f - 0.02f * s + 0.03f * rf, -0.465f, 0.095f + 0.05f * drift(clock, seed, 8, 1.1f), 0.45f, -0.2f, -0.9f, 1);
    }

    private static final int[] FIDGETS = {ONE, LOOSE, WIPE, TUG, HIPS, QUAD, LOOSE, CROSS, ONE, SHRUG};

    /** What someone does while they wait: every few seconds something small, never the same thing as the person beside them. */
    static void fidget(float[] o, float clock, int seed, float k, boolean feet) {
        float every = 5.2f + seed % 4 * 0.55f, q = (clock + seed * 2.3f) / every; int n = (int) Math.floor(q); float t = (q - n) * every, last = every - 1.1f;
        int act = FIDGETS[Math.abs(n * 7 + seed * 3) % FIDGETS.length]; if (act == QUAD && !feet) act = LOOSE;
        play(o, act, t, clock, seed + n, k * U.smooth(0, 0.45f, t) * U.smooth(last, last - 0.6f, t));
    }

    /** From here on the elbows of o point where they are told. */
    static void own(float[] o, float k) {
        float e = 1 - U.clamp(o[EW], 0, 1);
        if (e <= 0) return;
        for (int i = 0; i < 2; i++) { int p = i == 0 ? LE : RE, h = i == 0 ? LH : RH; float up = U.clamp(o[h + 1] / 0.4f, 0, 1); o[p] += (i == 0 ? 1 : -1) * (0.35f + 0.6f * up) * e; o[p + 1] -= 0.55f * e; o[p + 2] += (-0.8f + 0.3f * up) * e; }
        o[EW] = 1;
    }

    /** One hand a way out, up and ahead of its shoulder, and where its elbow points. side: 1 left, -1 right. */
    static void arm(float[] o, int side, float x, float y, float z, float px, float py, float pz, float k) {
        int h = side > 0 ? LH : RH, p = side > 0 ? LE : RE;
        o[h] += (side * x - o[h]) * k; o[h + 1] += (y - o[h + 1]) * k; o[h + 2] += (z - o[h + 2]) * k;
        o[p] += (side * px - o[p]) * k; o[p + 1] += (py - o[p + 1]) * k; o[p + 2] += (pz - o[p + 2]) * k;
    }

    /** t: seconds since it began; k: how much of it. */
    static void play(float[] o, int act, float t, float clock, int seed, float k) {
        if (act == NONE || k <= 0) return;
        own(o, 1);
        int main = seed % 3 == 0 ? 1 : -1; float in = k * U.smooth(0, 0.22f, t), n = drift(clock, seed, 11, 1.3f), m = drift(clock, seed, 12, 1.1f);
        switch (act) {
            case HIPS:
                arm(o, 1, 0.060f, -0.350f, 0.015f + 0.01f * n, 1f, 0.05f, -0.45f, in); arm(o, -1, 0.055f, -0.365f, 0.03f - 0.01f * n, 1f, 0.05f, -0.40f, in);
                o[CROLL] += 0.10f * n * in; o[CPITCH] += (0.05f + 0.03f * U.sin(t * 2.6f)) * in; o[HPITCH] += (0.16f + 0.10f * m) * in; o[HYAW] += 0.10f * n * in;
                break;
            case HEAD: {
                // Up they go, on to the hair, and the whole back sags.
                float sag = U.smooth(0.7f, 1.8f, t);
                arm(o, 1, -0.075f, 0.300f - 0.02f * sag, 0.00f, 1f, 0.15f, 0.55f - 0.2f * n, in); arm(o, -1, -0.060f, 0.315f - 0.02f * sag, -0.03f, 1f, 0.12f, 0.45f + 0.2f * n, in);
                o[CPITCH] += (-0.12f + 0.30f * sag) * in; o[HPITCH] += (-0.10f + 0.32f * sag + 0.04f * m) * in; o[PY] -= 0.02f * sag * in; o[CROLL] += 0.05f * m * in;
                break;
            }
            case WIDE: {
                float sway = U.sin(t * 3.4f + seed);
                arm(o, 1, 0.470f, 0.10f + 0.17f * sway, -0.06f, 0.2f, -1, -0.5f, in); arm(o, -1, 0.470f, 0.10f - 0.17f * sway, -0.06f, 0.2f, -1, -0.5f, in);
                o[CROLL] += 0.24f * sway * in; o[CPITCH] -= 0.12f * in; o[HPITCH] -= 0.12f * in; o[HROLL] -= 0.14f * sway * in;
                break;
            }
            case UP: {
                // Shaken at the sky, one arm after the other, the whole body going with them.
                float q = t * 6.2f + seed, a = 0.5f + 0.5f * U.sin(q), b = 0.5f + 0.5f * U.sin(q + 1.9f), bob = 0.5f + 0.5f * U.sin(q * 2 + 0.6f);
                arm(o, 1, 0.16f + 0.05f * n, 0.47f - 0.20f * a, 0.02f + 0.12f * a, 0.9f, 0.05f, -0.5f, in); arm(o, -1, 0.15f - 0.05f * n, 0.47f - 0.20f * b, 0.02f + 0.12f * b, 0.9f, 0.05f, -0.5f, in);
                o[PY] -= 0.035f * bob * in; o[CPITCH] -= (0.16f - 0.06f * bob) * in; o[HPITCH] -= (0.16f + 0.10f * m) * in; o[CYAW] += 0.22f * (a - b) * in; o[CROLL] += 0.13f * (b - a) * in; o[HROLL] += 0.10f * (a - b) * in;
                break;
            }
            case PUMP: {
                // Fists driven down from the knees up; each a little smaller than the last.
                float every = 0.58f, q = t / every, u = q - (float) Math.floor(q), p = u < 0.55f ? 1 - U.smooth(0, 0.5f, u) : U.smooth(0.55f, 0.72f, u), big = 1 / (1 + 0.16f * (float) Math.floor(q)); in *= U.lerp(0.55f, 1, big);
                arm(o, main, U.lerp(0.10f, 0.02f, p), U.lerp(0.26f, -0.25f, p), U.lerp(0.16f, 0.26f, p), 0.75f, -0.6f, -0.5f, in); arm(o, -main, U.lerp(0.12f, 0.06f, p), U.lerp(-0.10f, -0.30f, p), U.lerp(0.24f, 0.06f, p), 0.7f, -0.3f, -0.8f, in);
                o[PY] -= (0.02f + 0.10f * p) * in; o[PITCH] += 0.16f * p * in; o[CPITCH] += (0.24f * p - 0.12f) * in; o[CYAW] -= main * (0.30f - 0.62f * p) * in; o[CROLL] += main * 0.10f * (1 - p) * in; o[HPITCH] += (0.16f * p - 0.20f) * in;
                break;
            }
            case CLAP: {
                // Hands meet in front of the chest, one a little above the other, thrown apart between.
                float beat = 2.5f + 0.35f * drift(clock, seed, 9, 0.4f), q = t * beat, u = q - (float) Math.floor(q), c = u < 0.62f ? U.sin(u / 0.62f * U.PI * 0.5f) : (float) Math.pow(1 - (u - 0.62f) / 0.38f, 1.6f), high = 0.06f + 0.10f * drift(clock, seed, 10, 0.5f);
                arm(o, 1, -0.125f + 0.27f * c, -0.05f + high + 0.02f * c, 0.36f - 0.07f * c, 0.85f, -0.65f, -0.2f, in); arm(o, -1, -0.125f + 0.23f * c, -0.09f + high - 0.03f * c, 0.35f - 0.06f * c, 0.85f, -0.65f, -0.2f, in);
                o[HPITCH] -= 0.04f * in; o[CPITCH] += (0.03f - 0.05f * c) * in; o[CYAW] += 0.10f * n * in; o[PY] -= 0.012f * (1 - c) * in;
                break;
            }
            case POINT:
                arm(o, main, 0.03f + 0.02f * n, 0.50f, 0.08f, 0.8f, 0, -0.6f, in); arm(o, -main, 0.03f - 0.02f * n, 0.485f, 0.10f, 0.8f, 0, -0.6f, in * U.smooth(0.35f, 0.6f, t));
                o[CPITCH] -= 0.12f * in; o[HPITCH] -= 0.42f * in;
                break;
            case BENT: {
                // Bent over, hands on the knees, breathing hard.
                float b = U.sin(t * 4.2f) * U.smooth(6, 2, t);
                o[PITCH] += 0.62f * in; o[CPITCH] += (0.34f + 0.03f * b) * in; o[HPITCH] += (0.02f + 0.25f * n) * in; o[PY] -= 0.095f * in; o[PZ] -= 0.17f * in; o[LF] += 0.06f * in; o[RF] -= 0.06f * in;
                o[LW] = 0.185f; o[LW + 1] = 0.56f; o[LW + 2] = 0.13f; o[RW] = -0.185f; o[RW + 1] = 0.55f; o[RW + 2] = 0.13f; o[REACH] = in; arm(o, 1, 0.02f, -0.45f, 0.2f, 0.9f, 0.1f, -0.3f, in); arm(o, -1, 0.02f, -0.45f, 0.2f, 0.9f, 0.1f, -0.3f, in);
                break;
            }
            case ROAR: {
                float b = U.sin(t * 3.4f), shake = U.sin(t * 27) * 0.014f * U.smooth(2.2f, 0.9f, t), open = U.smooth(0, 0.35f, t);
                arm(o, 1, 0.13f + 0.13f * open, -0.32f + shake + 0.05f * b, 0.14f - 0.05f * b, 0.8f, -0.2f, -0.8f, in); arm(o, -1, 0.13f + 0.13f * open, -0.32f - shake + 0.05f * b, 0.14f - 0.05f * b, 0.8f, -0.2f, -0.8f, in);
                o[PY] -= (0.085f + 0.030f * b) * in; o[PITCH] += 0.14f * in; o[CPITCH] -= (0.26f + 0.07f * b) * in; o[HPITCH] -= (0.20f + shake * 2) * in; o[CYAW] += 0.45f * U.sin(t * 2.3f) * in; o[HYAW] += 0.35f * U.sin(t * 2.3f + 0.7f) * in; o[LF] += 0.07f * in; o[RF] -= 0.07f * in;
                break;
            }
            case THROW: {
                // One arm thrown down at the injustice of it.
                float a = U.smooth(0, 0.26f, t), b = U.smooth(0.28f, 0.43f, t), c = U.smooth(0.7f, 1.2f, t);
                arm(o, main, 0.12f, 0.18f, 0.12f, 0.8f, -0.3f, -0.4f, k * a * (1 - b)); arm(o, main, 0.12f, -0.45f, 0.24f, 0.5f, -0.2f, -0.9f, k * b * (1 - c));
                o[CYAW] += main * (0.18f * a - 0.42f * b) * (1 - c) * k; o[CPITCH] += (0.22f * b * (1 - c) + 0.10f * c) * k; o[HPITCH] += (0.14f * b + 0.10f * c) * k; o[PY] -= 0.03f * b * (1 - c) * k;
                break;
            }
            case FACE:
                arm(o, main, -0.120f, 0.185f, 0.150f, 0.55f, -0.85f, 0.1f, in); arm(o, -main, 0.060f, -0.355f, 0.02f, 1f, 0.05f, -0.45f, in);
                o[CPITCH] += 0.14f * in; o[HPITCH] += (0.26f + 0.04f * n) * in; o[HROLL] += main * -0.08f * in;
                break;
            case SHRUG: {
                float a = U.smooth(0, 0.25f, t) * U.smooth(1.5f, 1.0f, t) * k;
                arm(o, 1, 0.20f, -0.20f, 0.26f, 0.35f, -1, -0.5f, a); arm(o, -1, 0.21f, -0.21f, 0.25f, 0.35f, -1, -0.5f, a);
                o[HROLL] += 0.10f * a * main; o[HPITCH] += 0.04f * a;
                break;
            }
            case EARS: {
                // A hand behind one ear, then the other: louder, please.
                int e = (int) (t / 1.15f) % 2 == 0 ? main : -main; float u = t % 1.15f, a = U.smooth(0, 0.25f, u) * U.smooth(1.15f, 0.9f, u);
                arm(o, e, -0.005f, 0.255f, 0.075f, 1, 0.1f, 0.15f, in * a); arm(o, -e, 0.30f, -0.26f, 0.05f, 0.6f, -0.4f, -0.7f, in * a);
                o[CYAW] -= e * 0.22f * a * in; o[CROLL] -= e * 0.20f * a * in; o[HYAW] -= e * 0.45f * a * in; o[HROLL] -= e * 0.14f * a * in;
                break;
            }
            case HOP: {
                // Up and down on the spot, fists over the head.
                float q = t / 0.56f, u = q - (float) Math.floor(q), up = u < 0.62f ? 4 * u / 0.62f * (1 - u / 0.62f) : 0, dip = u >= 0.62f ? U.sin((u - 0.62f) / 0.38f * U.PI) : 0;
                arm(o, 1, 0.15f, 0.44f - 0.20f * dip, 0.05f + 0.10f * dip, 0.9f, 0, -0.5f, in); arm(o, -1, 0.17f, 0.42f - 0.24f * dip, 0.05f + 0.12f * dip, 0.9f, 0, -0.5f, in);
                float h = 0.17f * up * in; o[PY] += h - 0.13f * dip * in; o[LF + 1] += h; o[RF + 1] += h; o[LFP] += 0.7f * U.smooth(0, 0.3f, up) * in; o[RFP] += 0.7f * U.smooth(0, 0.3f, up) * in; o[LF + 2] -= 0.10f * up * in; o[RF + 2] -= 0.16f * up * in;
                o[PITCH] += 0.15f * dip * in; o[CPITCH] += (0.14f * dip - 0.14f) * in; o[HPITCH] -= 0.15f * in; o[CYAW] += 0.16f * U.sin(q * 1.7f) * in;
                break;
            }
            case WIPE: {
                float u = U.smooth(0.5f, 1.2f, t) * U.smooth(2.6f, 1.6f, t);
                arm(o, main, U.lerp(-0.16f, -0.02f, u), 0.250f, 0.150f, 0.9f, -0.45f, 0.2f, in); o[HPITCH] += 0.14f * in; o[HROLL] += main * 0.10f * (u - 0.5f) * in; o[CPITCH] += 0.05f * in;
                break;
            }
            case QUAD: {
                // Heel to the seat, held behind, the other arm out for balance.
                int f = main > 0 ? LF : RF, r = main > 0 ? LW : RW; float w = 0.012f * U.sin(t * 5);
                o[PX] += (-main * 0.085f + w - o[PX]) * in; o[ROLL] += (-main * 0.03f - o[ROLL]) * in; o[CROLL] += main * 0.05f * in;
                o[f] += (main * 0.105f - o[f]) * in; o[f + 1] += (0.66f - o[f + 1]) * in; o[f + 2] += (-0.29f - o[f + 2]) * in; o[main > 0 ? LFP : RFP] += 2.1f * in;
                arm(o, main, 0.02f, -0.46f, -0.24f, 0.5f, 0.1f, -0.9f, in); arm(o, -main, 0.33f, -0.20f + w * 3, 0.10f, 0.4f, -0.8f, -0.4f, in); o[CPITCH] += 0.05f * in;
                break;
            }
            case TUG: {
                // The shirt pulled away from the chest to let some air in.
                float u = 0.5f + 0.5f * U.sin(t * 5.5f) * U.smooth(2.2f, 1.2f, t);
                arm(o, main, -0.030f, -0.250f - 0.05f * u, 0.215f + 0.03f * u, 0.9f, -0.3f, -0.4f, in); o[HPITCH] += 0.34f * in; o[CPITCH] += 0.08f * in; o[CROLL] += 0.05f * U.sin(t * 2.7f) * in;
                break;
            }
            case CROSS:
                arm(o, 1, -0.200f, -0.190f, 0.200f, 0.9f, -0.7f, 0, in); arm(o, -1, -0.190f, -0.225f, 0.165f, 0.9f, -0.7f, 0, in); o[CPITCH] -= 0.03f * in; o[HROLL] += 0.07f * n * in;
                break;
            case LOOSE: {
                // Shoulders rolled, arms shaken out, up on the toes and down again.
                float q = t * 9, b = Math.max(0, U.sin(q)), e = U.smooth(3.2f, 2.2f, t);
                arm(o, 1, 0.13f, -0.455f + 0.018f * U.sin(q * 2), 0.06f + 0.07f * U.sin(q), 0.5f, -0.2f, -0.9f, in); arm(o, -1, 0.13f, -0.455f - 0.018f * U.sin(q * 2), 0.06f - 0.07f * U.sin(q), 0.5f, -0.2f, -0.9f, in);
                o[PY] += 0.020f * b * e * in; o[LFP] += 0.24f * b * e * in; o[RFP] += 0.24f * b * e * in; o[LF + 1] += 0.022f * b * e * in; o[RF + 1] += 0.022f * b * e * in; o[HROLL] += 0.22f * U.sin(t * 2.6f) * in; o[HPITCH] += 0.10f * in; o[CROLL] += 0.05f * U.sin(q * 0.5f) * in;
                break;
            }
            case ONE:
                arm(o, main, 0.060f, -0.355f, 0.015f + 0.01f * n, 1f, 0.05f, -0.45f, in); o[CROLL] += main * 0.05f * in;
                break;
            case WAVE: {
                float b = U.sin(t * 7.5f);
                arm(o, main, 0.18f + 0.10f * b, 0.40f - 0.03f * Math.abs(b), 0.06f, 0.9f, -0.2f, -0.4f, in); o[CROLL] -= main * (0.10f + 0.03f * b) * in; o[HROLL] += main * 0.10f * in; o[CYAW] += main * 0.10f * in;
                break;
            }
            case SHOUT: {
                // Hands round the mouth, or an arm flung at someone out of place.
                if (seed % 2 == 0) { arm(o, 1, -0.090f, 0.165f, 0.205f, 0.8f, -0.8f, 0, in); arm(o, -1, -0.090f, 0.165f, 0.205f, 0.8f, -0.8f, 0, in); o[CPITCH] += 0.10f * in; o[HPITCH] -= 0.10f * in; }
                else { float b = Math.max(0, U.sin(t * 6)); arm(o, main, 0.30f + 0.06f * b, 0.03f - 0.05f * b, 0.36f, 0.4f, -0.8f, -0.3f, in); o[CYAW] += main * -0.12f * in; o[HYAW] += main * 0.40f * in; }
                break;
            }
            default:
                o[CPITCH] += (0.13f + 0.02f * n) * in; o[HPITCH] += (0.26f + 0.05f * m) * in; o[LH + 2] += 0.03f * in; o[RH + 2] += 0.03f * in;
        }
    }

    /** Both arms round the ball at the chest. */
    static void carry(float[] o, float k) { own(o, 1); arm(o, 1, -0.075f, -0.225f, 0.245f, 0.75f, -0.6f, -0.25f, k); arm(o, -1, -0.065f, -0.260f, 0.250f, 0.75f, -0.6f, -0.25f, k); o[REACH] *= 1 - k; }

    // ---------------------------------------------------------------- the ball at their feet, for the menus

    private static final float TOUCH = 0.50f, REST = 7.5f, FLICK = 0.62f, DROP = 0.62f; private static final int TOUCHES = 7;
    /** How long resting on the ball and one go at keeping it up take together. */
    static final float ROUND = REST + FLICK + TOUCH * (TOUCHES - 1) + DROP;

    /** Where touch i meets the ball: right, left, right... never quite the same. */
    private static void touch(float[] b, int i) { b[0] = (i % 2 == 0 ? -1 : 1) * 0.115f + 0.02f * U.sin(i * 5.1f); b[1] = 0.47f + 0.05f * U.sin(i * 2.7f); b[2] = 0.40f + 0.03f * U.sin(i * 3.3f); }

    /** Resting a foot on the ball, then keeping it up. t: seconds into the round; ball: its middle in the figure's frame, filled in. down: which feet carry weight. */
    static void juggle(float[] o, float[] ball, float t, float clock, int seed, boolean[] down) {
        float play = t - REST; float[] a = new float[3], c = new float[3];
        float roll = 0.035f * U.sin(t * 1.9f) * U.smooth(0.3f, 1.2f, t) * U.smooth(REST - 0.1f, REST - 0.9f, t), on = play < 0 ? U.smooth(-0.02f, 0.10f, t) : U.smooth(0.06f, 0, play);
        float bx = -0.135f, bz = 0.31f;
        idle(o, clock, seed);
        if (play < 0) {
            // Weight on the left, the right sole on top of the ball, rolling it a little.
            o[PX] = 0.070f + 0.008f * drift(clock, seed, 2, 1.1f); o[ROLL] = 0.09f; o[CROLL] = -0.13f; o[YAW] = -0.10f; o[CYAW] = 0.10f + 0.08f * drift(clock, seed, 2, 1.0f); o[PY] = 0.925f + 0.003f * U.sin(clock * 1.75f);
            o[LF] = 0.115f; o[LF + 2] = -0.03f; o[LTOE] = 0.26f;
            o[RF] = bx; o[RF + 1] = 0.300f; o[RF + 2] = bz - 0.07f + roll; o[RFP] = -0.06f + roll * 2; o[RTOE] = -0.12f; down[0] = true; down[1] = false;
            fidget(o, clock, seed, U.smooth(0.8f, 1.6f, t) * U.smooth(REST, REST - 0.8f, t), false);
            // Fidgets may lift the heels; not this one.
            o[RF] = bx; o[RF + 1] = 0.300f; o[RF + 2] = bz - 0.07f + roll; o[RFP] = -0.06f + roll * 2; o[LF + 1] = 0.085f; o[LFP] = 0;
            ball[0] = bx; ball[1] = 0.11f; ball[2] = bz + roll;
            return;
        }
        int n = play < FLICK ? -1 : Math.min(TOUCHES - 1, (int) ((play - FLICK) / TOUCH)); float s, len;
        if (n < 0) { a[0] = bx; a[1] = 0.11f; a[2] = bz; touch(c, 0); s = play; len = FLICK; }
        else { touch(a, n); s = play - FLICK - n * TOUCH; if (n < TOUCHES - 1) { touch(c, n + 1); len = TOUCH; } else { c[0] = bx; c[1] = 0.11f; c[2] = bz; len = DROP; } }
        float u = U.clamp(s / len, 0, 1);
        for (int i = 0; i < 3; i++) ball[i] = U.lerp(a[i], c[i], u);
        ball[1] += 4.9f * s * (len - s);
        // Each foot rises to meet its touches and is down again in between.
        float lift = 0;
        for (int f = 0; f < 2; f++) {
            float best = 0, x = 0, y = 0, z = 0;
            for (int i = -1; i < TOUCHES; i++) {
                if ((i + 2) % 2 != (f == 1 ? 0 : 1) && i >= 0 || i < 0 && f == 0) continue;
                float at = i < 0 ? 0 : FLICK + i * TOUCH, d = play - at, w = d < 0 ? U.smooth(-0.26f, 0, d) : U.smooth(0.26f, 0, d);
                if (i < 0) { a[0] = bx; a[1] = 0.16f; a[2] = bz + 0.02f; w = U.smooth(0.30f, 0.05f, d); } else touch(a, i);
                if (w > best) { best = w; x = a[0]; y = a[1]; z = a[2]; }
            }
            int k = f == 0 ? LF : RF, p = f == 0 ? LFP : RFP;
            o[k] = (f == 0 ? 1 : -1) * 0.115f; o[k + 1] = 0.085f; o[k + 2] = 0;
            // The last touch dropped: the sole comes down on top of the ball.
            float end = f == 1 && n == TOUCHES - 1 ? U.smooth(len - 0.34f, len - 0.02f, s) : 0;
            o[k] = U.lerp(o[k], x, best); o[k + 1] = U.lerp(0.085f, y - 0.115f, best); o[k + 2] = U.lerp(0, z - 0.135f, best); o[p] = U.lerp(0, i(play) ? 0.35f : -0.12f, best) + 0.35f * best * (1 - best);
            if (end > 0) { o[k] = U.lerp(o[k], bx, end); o[k + 1] = Math.max(U.lerp(o[k + 1], 0.300f, end), 0.300f * end + 0.10f * U.sin(end * U.PI)); o[k + 2] = U.lerp(o[k + 2], bz - 0.07f, end); o[p] = U.lerp(o[p], -0.06f, end); best = Math.max(best, end); }
            o[f == 0 ? LTOE : RTOE] = (f == 0 ? 1 : -1) * 0.12f; down[f] = best < 0.02f; lift += (f == 0 ? -1 : 1) * best;
        }
        // The body over the standing leg, a little back, arms out and low, eyes on the ball.
        float b = Math.abs(lift);
        o[PX] = 0.070f * lift; o[PZ] = -0.02f - 0.03f * b; o[PY] = 0.905f - 0.02f * b; o[ROLL] = 0.07f * lift; o[CROLL] = -0.12f * lift; o[PITCH] = -0.10f * b; o[CPITCH] = 0.16f + 0.06f * b; o[YAW] = -0.12f * lift; o[CYAW] = 0.18f * lift;
        arm(o, 1, 0.27f + 0.05f * lift, -0.32f + 0.07f * lift, 0.10f - 0.08f * lift, 0.5f, -0.4f, -0.7f, 1); arm(o, -1, 0.27f - 0.05f * lift, -0.32f - 0.07f * lift, 0.10f + 0.08f * lift, 0.5f, -0.4f, -0.7f, 1);
        o[HYAW] = U.clamp(ball[0] * 0.8f, -0.3f, 0.3f); o[HPITCH] = U.clamp(0.62f - 0.45f * ball[1], 0.1f, 0.6f); o[HROLL] = 0;
    }
    /** The scoop at the start is made with the toes down. */
    private static boolean i(float play) { return play < 0.2f; }

    /** On both knees. t: seconds since going down; v: how fast they still slide. */
    static void knees(float[] o, float t, float v, float clock, int seed) {
        System.arraycopy(stand(), 0, o, 0, N);
        float go = U.clamp(v / 3, 0, 1), b = U.sin(clock * 2.6f) * 0.012f;
        o[PY] = 0.468f + b * 0.3f; o[PZ] = -0.02f - 0.05f * go; o[PITCH] = -0.10f - 0.24f * go; o[CPITCH] = -0.06f + b; o[HPITCH] = -0.08f;
        o[LF] = 0.17f; o[LF + 1] = 0.072f; o[LF + 2] = -0.42f; o[RF] = -0.15f; o[RF + 1] = 0.072f; o[RF + 2] = -0.39f; o[LFP] = o[RFP] = 1.45f; o[LTOE] = o[RTOE] = 0; o[LK] = 0.22f; o[RK] = -0.18f;
        own(o, 1);
    }

    /** Shoulder to shoulder in front of a free kick. up: metres off the ground; load: 0..1 sinking before the jump or taking the landing; brace: 0..1 the kick is coming. */
    static void wall(float[] o, float up, float load, float brace, float clock, int who) {
        System.arraycopy(stand(), 0, o, 0, N);
        float n = drift(clock, who, 1, 1.0f), m = drift(clock, who, 2, 1.4f), one = (who * 37 % 10) / 10f - 0.45f, calm = 1 - brace, tuck = U.smooth(0, 0.25f, up);
        o[PX] = 0.035f * n * calm; o[PZ] = -0.03f - 0.05f * load; o[PY] = 0.915f - 0.025f * brace - 0.012f * Math.abs(one) - 0.17f * load + up;
        o[ROLL] = 0.05f * n * calm; o[CROLL] = -0.06f * n * calm + one * 0.10f; o[YAW] = one * 0.22f + 0.04f * m * calm; o[CYAW] = -one * 0.10f;
        o[PITCH] = 0.05f + 0.07f * brace + 0.24f * load - 0.10f * tuck; o[CPITCH] = 0.13f + 0.05f * brace + 0.12f * load - 0.06f * tuck;
        o[HYAW] = -one * 0.12f + 0.18f * m * calm; o[HPITCH] = -0.10f - 0.24f * load + 0.06f * brace; o[HROLL] = 0.06f * n + one * 0.14f * tuck;
        o[LF] = 0.135f + 0.02f * one; o[RF] = -0.135f; o[LF + 2] = 0.06f * one; o[RF + 2] = -0.06f * one; o[LTOE] = 0.16f; o[RTOE] = -0.16f;
        own(o, 1);
        // One hand over the other, low; some keep an arm across the chest.
        boolean chest = who % 4 == 2;
        float busy = calm * U.smooth(0.05f, 0, load);
        arm(o, 1, -0.150f, -0.455f + 0.01f * n, 0.165f, 0.8f, 0, -0.65f, 1);
        if (chest) arm(o, -1, -0.17f, -0.17f + 0.01f * m, 0.20f, 0.6f, -0.9f, 0, 1); else arm(o, -1, -0.150f, -0.475f + 0.01f * n, 0.190f, 0.8f, 0, -0.65f, 1);
        // Until the run-up there is talk, a point, a tug at the shirt.
        if (busy > 0.02f && up <= 0) { float every = 4.6f + 0.7f * (who % 3), q = (clock + who * 1.9f) / every; int k = (int) Math.floor(q); float t = (q - k) * every; int act = new int[]{SHOUT, NONE, TUG, LOOSE, NONE, WIPE, SHOUT, ONE}[Math.abs(k * 5 + who * 3) % 8]; play(o, act, t, clock, who + k, busy * U.smooth(0, 0.4f, t) * U.smooth(2.9f, 2.3f, t)); }
        if (up > 0) {
            // The toes leave last; then the shins drift back a little, no two alike, and the arms float.
            float point = U.smooth(0, 0.05f, up);
            o[LF + 1] += up + (0.02f + 0.06f * Math.max(0, one)) * tuck; o[RF + 1] += up + (0.03f + 0.08f * Math.max(0, -one)) * tuck; o[LF + 2] -= (0.09f + 0.10f * one) * tuck; o[RF + 2] -= (0.15f - 0.12f * one) * tuck;
            o[LFP] = 0.75f * point; o[RFP] = 0.90f * point; o[LH + 1] += 0.05f * tuck; o[RH + 1] += 0.05f * tuck; o[LH] += 0.03f * tuck; o[RH] -= 0.03f * tuck;
        }
    }
}
