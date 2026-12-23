package kickabout.gfx;

import kickabout.U;
import kickabout.sim.Player;

import static kickabout.gfx.Scene.*;

/** Turns what a figure is doing into joint angles, then into bone matrices. All movement is procedural. */
final class Animator {
    private static final int RY = 0, RP = 1, RR = 2, TP = 3, TW = 4, HP = 5, HW = 6, ALP = 7, ALS = 8, ALE = 9, ARP = 10, ARS = 11, ARE = 12,
        LLP = 13, LLS = 14, LLK = 15, LRP = 16, LRS = 17, LRK = 18, N = 19;
    private final float[][] pose = new float[22][N];
    private final float[] g = new float[N];
    private final float[][] local = new float[Body.BONES][16];
    private final float[] root = new float[16];
    /** Rows of 3x4 bone matrices, ready for the shader. */
    final float[] out = new float[Body.BONES * 12];
    /** Extra wind-up for a player holding the shoot button. */
    int windFig = -1;
    float wind;

    void reset() { for (float[] p : pose) java.util.Arrays.fill(p, 0); }

    void figure(int i, Scene s, float dt, float clock) {
        int o = i * F;
        float[] f = s.fig;
        java.util.Arrays.fill(g, 0);
        int st = (int) f[o + STATE];
        float sp = f[o + SP], t = f[o + T], rate = 16;
        boolean keeper = i % 11 == 0;
        float amp = U.clamp(sp / 5.2f, 0, 1.15f);
        float ph = f[o + ST] * U.TAU / (1.45f + 0.09f * Math.min(sp, 9)) + i * 1.7f;
        float br = U.sin(clock * 2.1f + i * 1.3f);
        // Standing, blending into running.
        float sn = U.sin(ph), cs = U.cos(ph), idle = 1 - Math.min(1, amp * 2);
        g[RY] = -0.015f + br * 0.006f * idle + Math.abs(cs) * 0.055f * amp - 0.02f * amp;
        g[TP] = -0.05f - 0.24f * amp;
        g[TW] = sn * 0.24f * amp;
        g[HP] = 0.04f + 0.17f * amp;
        g[LLP] = 0.10f * amp + sn * 0.95f * amp; g[LLK] = -0.10f - Math.max(0, cs) * 1.45f * amp;
        g[LRP] = 0.10f * amp - sn * 0.95f * amp; g[LRK] = -0.10f - Math.max(0, -cs) * 1.45f * amp;
        g[LLS] = g[LRS] = 0.07f;
        g[ALP] = -sn * 0.95f * amp + 0.05f; g[ARP] = sn * 0.95f * amp + 0.05f;
        g[ALS] = g[ARS] = 0.24f + 0.03f * br * idle;
        g[ALE] = g[ARE] = 0.30f + 1.05f * amp;
        if (keeper && sp < 3 && st == Player.NORMAL) {
            // Ready stance.
            g[RY] = -0.075f; g[TP] = -0.24f; g[HP] = 0.2f;
            g[LLP] = g[LRP] = 0.42f; g[LLK] = g[LRK] = -0.72f; g[LLS] = g[LRS] = 0.24f;
            g[ALP] = g[ARP] = 0.35f; g[ALS] = g[ARS] = 0.55f; g[ALE] = g[ARE] = 0.9f;
        }
        if (i == windFig && st == Player.NORMAL) {
            g[LRP] = U.lerp(g[LRP], -0.9f, wind * 0.7f); g[LRK] = U.lerp(g[LRK], -1.3f, wind * 0.7f); g[ALP] += wind * 0.5f; g[ALS] += wind * 0.4f;
        }
        switch (st) {
            case Player.KICK: {
                float pw = 0.55f + 0.6f * f[o + POW];
                float k = t < 0.09f ? 1 : U.smooth(0.34f, 0.09f, t);
                g[LRP] = 1.45f * pw * k; g[LRK] = -0.12f; g[LLP] = -0.18f * pw * k; g[LLK] = -0.25f;
                g[TP] = 0.12f * k; g[TW] = 0.45f * k * pw; g[ALP] = 0.95f * k * pw; g[ALS] = 0.75f; g[ARP] = -0.9f * k * pw; g[ARS] = 0.6f; g[ALE] = g[ARE] = 0.45f;
                rate = 38;
                break;
            }
            case Player.SLIDE: {
                float up = U.smooth(0.60f, 0.85f, t);
                g[RY] = U.lerp(-0.40f, -0.05f, up); g[RP] = U.lerp(1.0f, 0, up); g[TP] = -0.35f; g[HP] = -0.5f * (1 - up);
                g[LRP] = 0.62f * (1 - up); g[LRK] = -0.05f; g[LLP] = 0.95f * (1 - up); g[LLK] = -1.5f * (1 - up);
                g[ALP] = -1.1f; g[ALS] = 0.7f; g[ARP] = 0.3f; g[ARS] = 0.9f; g[ALE] = g[ARE] = 0.3f;
                rate = 26;
                break;
            }
            case Player.FALL: {
                float up = U.smooth(0.62f, 0.98f, t), d = 1 - up;
                g[RY] = -0.44f * d; g[RP] = -1.45f * d; g[TP] = 0.12f * d; g[HP] = 0.5f * d;
                g[ALP] = g[ARP] = 1.9f * d; g[ALS] = g[ARS] = 0.6f; g[ALE] = g[ARE] = 0.5f; g[LLP] = -0.1f; g[LLK] = -0.6f * d; g[LRK] = -0.2f * d;
                rate = 20;
                break;
            }
            case Player.DIVE: {
                float up = U.smooth(0.72f, 0.98f, t), d = 1 - up, dy = f[o + DY];
                // The figure faces upfield; world z becomes left or right depending on which goal it is.
                float right = Math.cos(f[o + H]) >= 0 ? 1 : -1, side = f[o + DD] * right;
                g[RY] = -0.40f * d; g[RR] = side * U.lerp(1.45f, 1.1f, dy) * d;
                g[ALP] = g[ARP] = 0.25f; g[ALS] = side < 0 ? 2.75f : 2.45f; g[ARS] = side < 0 ? 2.45f : 2.75f; g[ALS] *= d; g[ARS] *= d; g[ALE] = g[ARE] = 0.1f;
                g[LLP] = side < 0 ? 0.1f : 0.5f; g[LRP] = side < 0 ? 0.5f : 0.1f; g[LLK] = side < 0 ? -0.2f : -0.9f; g[LRK] = side < 0 ? -0.9f : -0.2f; g[LLS] = g[LRS] = 0.15f;
                rate = 24;
                break;
            }
            case Player.HOLD:
                g[ALP] = g[ARP] = 1.05f; g[ALS] = g[ARS] = -0.12f; g[ALE] = g[ARE] = 0.65f;
                break;
            case Player.HEADER: {
                float a = t < 0.16f ? 0.35f : -0.35f;
                g[TP] = a; g[HP] = a * 0.8f; g[LLP] = -0.3f; g[LRP] = -0.2f; g[LLK] = -0.9f; g[LRK] = -1.1f; g[ALP] = g[ARP] = 0.5f; g[ALS] = g[ARS] = 0.95f; g[ALE] = g[ARE] = 0.8f;
                rate = 24;
                break;
            }
            case Player.THROW_READY:
                g[ALP] = g[ARP] = 2.95f; g[ALS] = g[ARS] = -0.05f; g[ALE] = g[ARE] = 0.5f; g[TP] = 0.18f;
                break;
            case Player.THROW:
                g[ALP] = g[ARP] = 1.2f; g[ALS] = g[ARS] = 0.05f; g[ALE] = g[ARE] = 0.1f; g[TP] = -0.35f; g[LLP] = 0.4f; g[LRP] = -0.3f;
                rate = 26;
                break;
            case Player.CELEBRATE: {
                int k = (i * 7) % 3;
                float b = Math.abs(U.sin(clock * 5.2f + i));
                if (sp > 2.5f && k != 0) { g[ALP] = g[ARP] = 0.2f; g[ALS] = g[ARS] = 1.5f; g[ALE] = g[ARE] = 0.1f; }
                else if (k == 0 || k == 1) { g[ALP] = g[ARP] = 2.7f; g[ALS] = g[ARS] = 0.42f + 0.15f * b; g[ALE] = g[ARE] = 0.15f; g[HP] = 0.2f; if (sp < 2.5f) { g[RY] = b * 0.20f; g[LLK] = g[LRK] = -0.2f - 0.5f * b; g[LLP] = g[LRP] = 0.1f + 0.2f * b; } }
                else { g[ARP] = 2.6f + 0.3f * b; g[ARE] = 0.5f; g[ARS] = 0.25f; g[ALE] = 1.1f; g[ALP] = 0.3f; if (sp < 2.5f) g[RY] = b * 0.12f; }
                break;
            }
            case Player.SAD:
                g[HP] = -0.42f; g[TP] = -0.14f; g[ALS] = g[ARS] = 0.42f; g[ALE] = g[ARE] = 1.35f; g[ALP] = g[ARP] = -0.35f;
                break;
            default:
        }
        float e = U.ease(rate, dt);
        float[] p = pose[i];
        for (int k = 0; k < N; k++) p[k] += (g[k] - p[k]) * e;
        bones(p, f[o + X], f[o + Y], f[o + Z], f[o + H]);
    }

    private void bones(float[] p, float x, float y, float z, float heading) {
        // Root: position, facing, then body roll and pitch around the hips.
        ident(root);
        root[12] = x; root[13] = y + Body.HIP_Y + 0.02f + p[RY]; root[14] = z;
        rotY(root, -heading);
        rotX(root, p[RR]);
        rotZ(root, p[RP]);
        copy(Body.PELVIS, root);
        child(Body.TORSO, Body.PELVIS, 0, Body.CHEST, 0);
        rotZ(local[Body.TORSO], p[TP]); rotY(local[Body.TORSO], p[TW]);
        child(Body.HEAD, Body.TORSO, 0.005f, Body.NECK, 0);
        rotY(local[Body.HEAD], -p[TW] * 0.8f + p[HW]); rotZ(local[Body.HEAD], p[HP]);
        limb(Body.UARM_L, Body.LARM_L, Body.TORSO, -1, 0, Body.SHOULDER_Y, Body.SHOULDER_Z, Body.UARM, p[ALP], p[ALS], p[ALE]);
        limb(Body.UARM_R, Body.LARM_R, Body.TORSO, 1, 0, Body.SHOULDER_Y, Body.SHOULDER_Z, Body.UARM, p[ARP], p[ARS], p[ARE]);
        limb(Body.THIGH_L, Body.SHIN_L, Body.PELVIS, -1, 0, 0, Body.HIP_Z, Body.THIGH, p[LLP], p[LLS], p[LLK]);
        limb(Body.THIGH_R, Body.SHIN_R, Body.PELVIS, 1, 0, 0, Body.HIP_Z, Body.THIGH, p[LRP], p[LRS], p[LRK]);
        child(Body.FOOT_L, Body.SHIN_L, 0, -Body.SHIN, 0);
        rotZ(local[Body.FOOT_L], -0.35f * (p[LLP] + p[LLK]));
        child(Body.FOOT_R, Body.SHIN_R, 0, -Body.SHIN, 0);
        rotZ(local[Body.FOOT_R], -0.35f * (p[LRP] + p[LRK]));
        for (int b = 0; b < Body.BONES; b++) {
            float[] m = local[b];
            int o = b * 12;
            for (int r = 0; r < 3; r++) { out[o + r * 4] = m[r]; out[o + r * 4 + 1] = m[4 + r]; out[o + r * 4 + 2] = m[8 + r]; out[o + r * 4 + 3] = m[12 + r]; }
        }
    }

    private void limb(int up, int low, int parent, int side, float x, float y, float z, float len, float pitch, float spread, float bend) {
        child(up, parent, x, y, side * z);
        rotX(local[up], -side * spread);
        rotZ(local[up], pitch);
        child(low, up, 0, -len, 0);
        rotZ(local[low], bend);
    }

    private static void ident(float[] m) { java.util.Arrays.fill(m, 0); m[0] = m[5] = m[10] = m[15] = 1; }
    private void copy(int b, float[] m) { System.arraycopy(m, 0, local[b], 0, 16); }

    private void child(int b, int parent, float x, float y, float z) {
        float[] m = local[b];
        System.arraycopy(local[parent], 0, m, 0, 16);
        for (int r = 0; r < 3; r++) m[12 + r] += m[r] * x + m[4 + r] * y + m[8 + r] * z;
    }

    private static void rot(float[] m, int a, int b, float ang) {
        if (ang == 0) return;
        float c = U.cos(ang), s = U.sin(ang);
        for (int r = 0; r < 3; r++) {
            float u = m[a + r], v = m[b + r];
            m[a + r] = u * c + v * s; m[b + r] = v * c - u * s;
        }
    }
    static void rotX(float[] m, float a) { rot(m, 4, 8, a); }
    static void rotY(float[] m, float a) { rot(m, 8, 0, a); }
    static void rotZ(float[] m, float a) { rot(m, 0, 4, a); }
}
