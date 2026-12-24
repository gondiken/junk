package farpost.gfx;

import farpost.U;

import static farpost.gfx.Pose.*;

/** What people do when they are not kicking or diving: wait, and answer to what just happened. Written over standing, walking or running. */
final class Acts {
    private Acts() {}
    static final int NONE = 0, HIPS = 1, HEAD = 2, WIDE = 3, UP = 4, PUMP = 5, CLAP = 6, POINT = 7, BENT = 8, ROAR = 9, THROW = 10, FACE = 11, SHRUG = 12, HANG = 13;

    /** Slow wandering between -1 and 1, different for everyone and everything. */
    static float drift(float t, int seed, int what, float pace) {
        float a = seed * 2.399f + what * 1.713f; t *= pace;
        return 0.5f * U.sin(t + a * 3) + 0.32f * U.sin(t * 1.618f + a * 5 + 1) + 0.18f * U.sin(t * 2.71f + a * 7 + 2);
    }

    /** Standing with nothing to do: the weight on one leg and now and then on the other, a look around, breath. */
    static void idle(float[] o, float clock, int seed) {
        System.arraycopy(stand(), 0, o, 0, N);
        float w = U.clamp(drift(clock, seed, 1, 0.55f) * 3.4f, -1, 1), b = U.sin(clock * 1.75f + seed), s = drift(clock, seed, 2, 0.8f), l = Math.abs(w);
        o[PX] = 0.055f * w + 0.006f * s; o[PZ] = 0.012f * drift(clock, seed, 3, 0.9f); o[PY] = 0.930f - 0.008f * (1 - l) + b * 0.002f;
        o[ROLL] = 0.075f * w; o[YAW] = -0.09f * w; o[PITCH] = -0.03f; o[CROLL] = -0.115f * w; o[CYAW] = 0.06f * w + 0.05f * s; o[CPITCH] = 0.07f + b * 0.010f;
        o[HYAW] = 0.35f * drift(clock, seed, 4, 0.7f); o[HPITCH] = 0.02f + 0.06f * drift(clock, seed, 5, 0.6f); o[HROLL] = 0.05f * w + 0.04f * drift(clock, seed, 6, 0.6f);
        // The idle leg rests ahead and turned out.
        o[LF] = 0.125f + 0.03f * U.clamp(-w, 0, 1); o[RF] = -0.125f - 0.03f * U.clamp(w, 0, 1); o[LF + 2] = 0.10f * U.clamp(-w, 0, 1) - 0.02f; o[RF + 2] = 0.10f * U.clamp(w, 0, 1) - 0.02f;
        o[LTOE] = 0.20f + 0.20f * U.clamp(-w, 0, 1); o[RTOE] = -0.20f - 0.20f * U.clamp(w, 0, 1);
        own(o, 1);
        arm(o, 1, 0.085f + 0.012f * s, -0.474f, 0.085f + 0.035f * drift(clock, seed, 7, 0.9f), 0.45f, -0.2f, -0.9f, 1); arm(o, -1, 0.080f - 0.012f * s, -0.470f, 0.100f + 0.035f * drift(clock, seed, 8, 0.9f), 0.45f, -0.2f, -0.9f, 1);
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
                o[CPITCH] += 0.05f * in; o[HPITCH] += (0.16f + 0.10f * m) * in; o[HYAW] += 0.10f * n * in;
                break;
            case HEAD: {
                // Up they go, on to the hair, and the whole back sags.
                float sag = U.smooth(0.7f, 1.8f, t);
                arm(o, 1, -0.075f, 0.300f - 0.02f * sag, 0.00f, 1f, 0.15f, 0.55f - 0.2f * n, in); arm(o, -1, -0.060f, 0.315f - 0.02f * sag, -0.03f, 1f, 0.12f, 0.45f + 0.2f * n, in);
                o[CPITCH] += (-0.12f + 0.30f * sag) * in; o[HPITCH] += (-0.10f + 0.32f * sag + 0.04f * m) * in; o[PY] -= 0.02f * sag * in; o[CROLL] += 0.05f * m * in;
                break;
            }
            case WIDE: {
                float sway = U.sin(t * 2.6f + seed);
                arm(o, 1, 0.480f, 0.09f + 0.10f * sway, -0.05f, 0.2f, -1, -0.5f, in); arm(o, -1, 0.480f, 0.09f - 0.10f * sway, -0.05f, 0.2f, -1, -0.5f, in);
                o[CROLL] += 0.13f * sway * in; o[CPITCH] -= 0.10f * in; o[HPITCH] -= 0.10f * in;
                break;
            }
            case UP: {
                float a = Math.max(0, U.sin(t * 8.4f + seed)), b = Math.max(0, U.sin(t * 8.1f + seed + 1.1f)), hold = 1 - 0.7f * U.smooth(1.4f, 2.4f, t);
                arm(o, 1, 0.17f + 0.03f * n, 0.455f - 0.10f * a * hold, 0.03f + 0.06f * a * hold, 0.9f, 0.05f, -0.5f, in); arm(o, -1, 0.15f - 0.03f * n, 0.465f - 0.10f * b * hold, 0.02f + 0.06f * b * hold, 0.9f, 0.05f, -0.5f, in);
                o[CPITCH] -= 0.13f * in; o[HPITCH] -= (0.20f + 0.06f * m) * in; o[CYAW] += 0.12f * n * in;
                break;
            }
            case PUMP: {
                float q = t / 0.66f, u = q - (float) Math.floor(q), p = t > 2.05f ? 0.6f : u < 0.50f ? 1 - U.smooth(0, 0.48f, u) : U.smooth(0.50f, 0.66f, u), fade = t > 2.05f ? 1 - U.smooth(2.4f, 3.2f, t) : 1; in *= fade;
                arm(o, main, U.lerp(0.02f, 0.03f, p), U.lerp(0.10f, -0.27f, p), U.lerp(0.25f, 0.20f, p), 0.55f, -0.7f, -0.7f, in); arm(o, -main, U.lerp(0.06f, 0.05f, p), U.lerp(-0.22f, -0.30f, p), U.lerp(0.20f, 0.10f, p), 0.6f, -0.3f, -0.9f, in);
                o[PY] -= (0.02f + 0.045f * p) * in; o[PITCH] += 0.09f * p * in; o[CPITCH] += (0.12f * p - 0.05f) * in; o[CYAW] += main * (0.18f - 0.36f * p) * -in; o[HPITCH] += (0.10f * p - 0.10f) * in;
                break;
            }
            case CLAP: {
                float beat = 3.3f + 0.5f * drift(clock, seed, 9, 0.4f), c = Math.abs(U.sin(t * beat * U.PI)), rest = U.smooth(-0.55f, -0.25f, drift(clock, seed, 10, 0.9f)); c = (float) Math.pow(c, 0.7f) * rest;
                arm(o, 1, -0.115f + 0.15f * c, -0.09f + 0.03f * c, 0.36f - 0.04f * c, 0.75f, -0.75f, -0.35f, in); arm(o, -1, -0.095f + 0.12f * c, -0.115f - 0.02f * c, 0.34f - 0.03f * c, 0.75f, -0.75f, -0.35f, in);
                o[HPITCH] -= 0.04f * in; o[CPITCH] += 0.02f * c * in;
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
                float shake = U.sin(t * 23) * 0.012f * U.smooth(1.8f, 0.8f, t);
                arm(o, 1, 0.13f, -0.36f + shake, 0.10f, 0.8f, -0.2f, -0.8f, in); arm(o, -1, 0.13f, -0.36f - shake, 0.10f, 0.8f, -0.2f, -0.8f, in);
                o[PY] -= 0.055f * in; o[PITCH] += 0.10f * in; o[CPITCH] -= 0.20f * in; o[HPITCH] -= (0.22f + shake * 2) * in; o[CYAW] += 0.25f * U.sin(t * 2.1f) * in;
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
            default:
                o[CPITCH] += (0.13f + 0.02f * n) * in; o[HPITCH] += (0.26f + 0.05f * m) * in; o[LH + 2] += 0.03f * in; o[RH + 2] += 0.03f * in;
        }
    }

    /** Both arms round the ball at the chest. */
    static void carry(float[] o, float k) { own(o, 1); arm(o, 1, -0.075f, -0.225f, 0.245f, 0.75f, -0.6f, -0.25f, k); arm(o, -1, -0.065f, -0.260f, 0.250f, 0.75f, -0.6f, -0.25f, k); o[REACH] *= 1 - k; }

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
        arm(o, 1, -0.150f, -0.455f + 0.01f * n, 0.165f, 0.8f, 0, -0.65f, 1);
        if (chest) arm(o, -1, -0.17f, -0.17f + 0.01f * m, 0.20f, 0.6f, -0.9f, 0, 1); else arm(o, -1, -0.150f, -0.475f + 0.01f * n, 0.190f, 0.8f, 0, -0.65f, 1);
        if (up > 0) {
            // The toes leave last; then the shins drift back a little, no two alike, and the arms float.
            float point = U.smooth(0, 0.05f, up);
            o[LF + 1] += up + (0.02f + 0.06f * Math.max(0, one)) * tuck; o[RF + 1] += up + (0.03f + 0.08f * Math.max(0, -one)) * tuck; o[LF + 2] -= (0.09f + 0.10f * one) * tuck; o[RF + 2] -= (0.15f - 0.12f * one) * tuck;
            o[LFP] = 0.75f * point; o[RFP] = 0.90f * point; o[LH + 1] += 0.05f * tuck; o[RH + 1] += 0.05f * tuck; o[LH] += 0.03f * tuck; o[RH] -= 0.03f * tuck;
        }
    }
}
