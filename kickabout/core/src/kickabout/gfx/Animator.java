package kickabout.gfx;

import kickabout.U;
import kickabout.sim.Player;

import static kickabout.gfx.Scene.*;

/** Turns what a figure is doing into joint angles, then into bone matrices. All movement is procedural. */
final class Animator {
    private static final int RY = 0, RP = 1, RR = 2, TP = 3, TW = 4, HP = 5, HW = 6, ALP = 7, ALS = 8, ALE = 9, ARP = 10, ARS = 11, ARE = 12,
        LLP = 13, LLS = 14, LLK = 15, LRP = 16, LRS = 17, LRK = 18, N = 19;
    /** Only used by the figure on the home screen. */
    static final int JUGGLE = 40;
    /** A celebration won on the Road, and who performs it. */
    int partyFig = -1, party;
    private final float[][] pose = new float[22][N];
    private final float[] g = new float[N], c = new float[N], q = new float[N];
    /** Per figure: last velocity, smoothed acceleration, how much of the running cycle shows. */
    private final float[][] body = new float[22][5];
    private final float[][] local = new float[Body.BONES][16];
    private final float[] root = new float[16];
    /** Rows of 3x4 bone matrices, ready for the shader. */
    final float[] out = new float[Body.BONES * 12];
    /** Extra wind-up for a player holding the shoot button. */
    int windFig = -1;
    float wind;

    void reset() { for (float[] p : pose) java.util.Arrays.fill(p, 0); for (float[] p : body) java.util.Arrays.fill(p, 0); }

    void figure(int i, Scene s, float dt, float clock) {
        int o = i * F;
        float[] f = s.fig;
        java.util.Arrays.fill(g, 0); java.util.Arrays.fill(c, 0);
        int st = (int) f[o + STATE];
        float sp = f[o + SP], t = f[o + T], rate = 14, h = f[o + H];
        boolean keeper = i % 11 == 0, owner = ((int) f[o + FL] & 2) != 0;
        float amp = U.clamp(sp / 5.6f, 0, 1.12f), idle = 1 - Math.min(1, amp * 2.5f), run = U.smooth(5.5f, 8.5f, sp);
        float ch = U.cos(h), sh = U.sin(h);
        // Which way the feet travel compared with where the body faces: forwards, backwards or sideways.
        float fwd = sp < 0.05f ? 1 : (f[o + VX] * ch + f[o + VZ] * sh) / sp, across = sp < 0.05f ? 0 : (-f[o + VX] * sh + f[o + VZ] * ch) / sp;
        float ph = f[o + ST] * U.TAU / (1.35f + 0.13f * Math.min(sp, 9)) + i * 1.7f;
        float br = U.sin(clock * 2.1f + i * 1.3f), sway = U.sin(clock * 0.9f + i * 2.3f);
        float sn = U.sin(ph), cs = U.cos(ph);

        // The running cycle is added after smoothing, so quick feet keep their full reach.
        c[RY] = Math.abs(cs) * (0.060f + 0.025f * run) * amp;
        c[TW] = sn * (0.20f + 0.10f * run) * amp * fwd;
        c[RR] = cs * 0.045f * amp;
        c[LLP] = sn * (0.70f + 0.22f * run) * amp * fwd; c[LRP] = -c[LLP];
        c[LLK] = -Math.max(0, cs * (fwd < 0 ? -1 : 1)) * (1.10f + 0.45f * run) * amp; c[LRK] = -Math.max(0, -cs * (fwd < 0 ? -1 : 1)) * (1.10f + 0.45f * run) * amp;
        c[LLS] = c[LRS] = Math.abs(across) * (0.5f + 0.5f * sn) * 0.42f * amp;
        c[ALP] = -sn * (0.62f + 0.38f * run) * amp * fwd; c[ARP] = -c[ALP];
        c[HP] = -Math.abs(cs) * 0.03f * amp;

        // Leaning: into a burst of pace, back when stopping, and over when turning.
        float[] w = body[i];
        if (dt > 0) {
            float e = U.ease(9, dt), ax = (f[o + VX] - w[0]) / dt, az = (f[o + VZ] - w[1]) / dt;
            if (Math.abs(ax) + Math.abs(az) > 150) ax = az = 0; // Moved by a camera cut.
            w[0] = f[o + VX]; w[1] = f[o + VZ];
            w[2] += (ax - w[2]) * e; w[3] += (az - w[3]) * e;
        }
        g[RP] = -U.clamp((w[2] * ch + w[3] * sh) * 0.011f, -0.20f, 0.20f);
        g[RR] = U.clamp((-w[2] * sh + w[3] * ch) * 0.013f, -0.26f, 0.26f) + sway * 0.022f * idle;

        g[RY] = -0.012f + br * 0.006f * idle - 0.045f * amp;
        g[TP] = -0.04f - (0.13f + 0.15f * run) * amp * fwd;
        g[HP] = 0.03f + 0.13f * amp * fwd;
        g[LLP] = 0.12f * amp + 0.05f * idle; g[LRP] = 0.12f * amp + 0.05f * idle;
        g[LLK] = -0.14f - 0.18f * amp - Math.max(0, sway) * 0.12f * idle; g[LRK] = -0.14f - 0.18f * amp - Math.max(0, -sway) * 0.12f * idle;
        g[LLS] = g[LRS] = 0.07f + 0.05f * idle;
        g[ALP] = g[ARP] = 0.05f + 0.10f * amp;
        g[ALS] = g[ARS] = 0.24f + 0.03f * br * idle + (owner ? 0.16f : 0);
        g[ALE] = g[ARE] = 0.34f + (0.85f + 0.35f * run) * amp;

        // Eyes on the ball.
        float bx = s.bx - f[o], bz = s.bz - f[o + Z], bd = U.len(bx, bz), look = U.wrap(U.atan2(bz, bx) - h);
        if (bd > 0.8f && !owner) {
            g[HW] = -U.clamp(look, -1.15f, 1.15f) * 0.85f * (1 - U.smooth(2.2f, 2.9f, Math.abs(look)));
            g[HP] += U.clamp((s.by - 1.3f) / (bd + 1), -0.12f, 0.55f);
        }
        if (idle > 0.8f && bd > 17 && i % 3 == 1 && st == Player.NORMAL && !keeper) {
            // Play is far away: hands on hips.
            g[ALS] = g[ARS] = 0.62f; g[ALE] = g[ARE] = 1.75f; g[ALP] = g[ARP] = -0.45f;
        } else if (idle > 0.5f && bd < 14 && st == Player.NORMAL && !owner) {
            // Play is near: on the toes, knees bent, ready to go.
            float b = Math.abs(U.sin(clock * 5.4f + i * 0.9f)) * idle;
            g[RY] += -0.035f + b * 0.022f; g[TP] -= 0.12f; g[HP] += 0.08f; g[LLP] += 0.24f; g[LRP] += 0.24f; g[LLK] -= 0.36f; g[LRK] -= 0.36f; g[LLS] += 0.08f; g[LRS] += 0.08f;
            g[ALS] += 0.14f; g[ARS] += 0.14f; g[ALE] += 0.55f; g[ARE] += 0.55f; g[ALP] += 0.18f; g[ARP] += 0.18f;
        }
        float gait = 1;
        if (keeper && sp < 3 && st == Player.NORMAL) {
            // Ready stance.
            g[RY] = -0.075f; g[TP] = -0.24f; g[HP] += 0.14f;
            g[LLP] = g[LRP] = 0.42f; g[LLK] = g[LRK] = -0.72f; g[LLS] = g[LRS] = 0.24f;
            g[ALP] = g[ARP] = 0.35f; g[ALS] = g[ARS] = 0.55f; g[ALE] = g[ARE] = 0.9f;
        }
        if (i == windFig && st == Player.NORMAL) {
            g[LRP] = U.lerp(g[LRP], -0.9f, wind * 0.7f); g[LRK] = U.lerp(g[LRK], -1.3f, wind * 0.7f); g[ALP] += wind * 0.5f; g[ALS] += wind * 0.4f;
        }
        switch (st) {
            case Player.KICK: {
                gait = 0; g[RP] *= 0.4f; g[HW] *= 0.4f;
                float pw = 0.55f + 0.6f * f[o + POW];
                float k = t < 0.09f ? 1 : U.smooth(0.34f, 0.09f, t);
                g[RY] = 0.03f * k * pw; g[HP] = -0.12f * k;
                g[LRP] = 1.45f * pw * k; g[LRK] = -0.12f; g[LLP] = -0.18f * pw * k; g[LLK] = -0.25f;
                g[TP] = 0.12f * k; g[TW] = 0.45f * k * pw; g[ALP] = 0.95f * k * pw; g[ALS] = 0.75f; g[ARP] = -0.9f * k * pw; g[ARS] = 0.6f; g[ALE] = g[ARE] = 0.45f;
                rate = 38;
                break;
            }
            case Player.SLIDE: {
                gait = 0; g[RP] = g[RR] = g[HW] = 0;
                float up = U.smooth(0.60f, 0.85f, t);
                g[RY] = U.lerp(-0.40f, -0.05f, up); g[RP] = U.lerp(1.0f, 0, up); g[TP] = -0.35f; g[HP] = -0.5f * (1 - up);
                g[LRP] = 0.62f * (1 - up); g[LRK] = -0.05f; g[LLP] = 0.95f * (1 - up); g[LLK] = -1.5f * (1 - up);
                g[ALP] = -1.1f; g[ALS] = 0.7f; g[ARP] = 0.3f; g[ARS] = 0.9f; g[ALE] = g[ARE] = 0.3f;
                rate = 26;
                break;
            }
            case Player.FALL: {
                gait = 0; g[RP] = g[RR] = g[HW] = 0;
                float up = U.smooth(0.62f, 0.98f, t), d = 1 - up;
                g[RY] = -0.44f * d; g[RP] = -1.45f * d; g[TP] = 0.12f * d; g[HP] = 0.5f * d;
                g[ALP] = g[ARP] = 1.9f * d; g[ALS] = g[ARS] = 0.6f; g[ALE] = g[ARE] = 0.5f; g[LLP] = -0.1f; g[LLK] = -0.6f * d; g[LRK] = -0.2f * d;
                rate = 20;
                break;
            }
            case Player.DIVE: {
                gait = 0; g[RP] = g[RR] = g[HW] = 0;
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
                gait = 0; g[RP] = g[RR] = g[HW] = 0;
                float a = t < 0.16f ? 0.35f : -0.35f;
                g[TP] = a; g[HP] = a * 0.8f; g[LLP] = -0.3f; g[LRP] = -0.2f; g[LLK] = -0.9f; g[LRK] = -1.1f; g[ALP] = g[ARP] = 0.5f; g[ALS] = g[ARS] = 0.95f; g[ALE] = g[ARE] = 0.8f;
                rate = 24;
                break;
            }
            case Player.THROW_READY:
                g[ALP] = g[ARP] = 2.95f; g[ALS] = g[ARS] = -0.05f; g[ALE] = g[ARE] = 0.5f; g[TP] = 0.18f;
                break;
            case Player.THROW:
                gait = 0;
                g[ALP] = g[ARP] = 1.2f; g[ALS] = g[ARS] = 0.05f; g[ALE] = g[ARE] = 0.1f; g[TP] = -0.35f; g[LLP] = 0.4f; g[LRP] = -0.3f;
                rate = 26;
                break;
            case Player.CELEBRATE: {
                if (i == partyFig && party > 0) { party(t, clock, sp); if (party != 1) gait = party == 5 || party == 3 ? 1 : 0; break; }
                if (i == partyFig) { float w0 = Math.abs(U.sin(clock * 3.4f)); g[ALP] = g[ARP] = 0.25f; g[ALS] = g[ARS] = 1.62f + 0.18f * w0; g[ALE] = g[ARE] = 0.10f; g[HP] = 0.28f; g[TP] = 0.08f; g[RY] = w0 * 0.05f; break; }
                int k = (i * 7) % 3;
                float b = Math.abs(U.sin(clock * 5.2f + i));
                if (sp > 2.5f && k != 0) { g[ALP] = g[ARP] = 0.2f; g[ALS] = g[ARS] = 1.5f; g[ALE] = g[ARE] = 0.1f; }
                else if (k == 0 || k == 1) { g[ALP] = g[ARP] = 2.9f; g[ALS] = g[ARS] = 0.72f + 0.15f * b; g[ALE] = g[ARE] = 0.15f; g[HP] = 0.2f; if (sp < 2.5f) { g[RY] = b * 0.20f; g[LLK] = g[LRK] = -0.2f - 0.5f * b; g[LLP] = g[LRP] = 0.1f + 0.2f * b; } }
                else { g[ARP] = 2.6f + 0.3f * b; g[ARE] = 0.5f; g[ARS] = 0.25f; g[ALE] = 1.1f; g[ALP] = 0.3f; if (sp < 2.5f) g[RY] = b * 0.12f; }
                break;
            }
            case Player.SAD:
                g[HP] = -0.42f; g[TP] = -0.14f; g[ALS] = g[ARS] = 0.42f; g[ALE] = g[ARE] = 1.35f; g[ALP] = g[ARP] = -0.35f;
                break;
            case JUGGLE: {
                // Keeping the ball up on the right foot; t runs 0..1 from touch to touch.
                float b = U.smooth(0.30f, 0, Math.min(t, 1 - t));
                g[LRP] = 0.45f + 0.42f * b; g[LRK] = -0.75f + 0.35f * b; g[LLK] = -0.20f - 0.12f * b; g[LLP] = 0.08f;
                g[TP] = -0.08f; g[HP] = -0.18f + 0.22f * (1 - b); g[HW] = 0; g[ALS] = g[ARS] = 0.75f; g[ALE] = g[ARE] = 0.55f; g[ALP] = 0.25f * b; g[ARP] = -0.15f * b; g[RY] = 0.01f;
                rate = 30;
                break;
            }
            default:
        }
        float e = U.ease(rate, dt);
        float[] p = pose[i];
        w[4] += (gait - w[4]) * U.ease(16, dt);
        for (int k = 0; k < N; k++) { p[k] += (g[k] - p[k]) * e; q[k] = p[k] + c[k] * w[4]; }
        bones(q, f[o + X], f[o + Y], f[o + Z], f[o + H]);
    }

    private void party(float t, float clock, float sp) {
        g[HW] = 0;
        switch (party) {
            case 1: // Aeroplane.
                g[ALS] = g[ARS] = 1.5f; g[ALE] = g[ARE] = 0.05f; g[ALP] = g[ARP] = 0.05f; g[RR] = U.sin(clock * 3.2f) * 0.34f; g[TP] = -0.35f; g[HP] = 0.3f;
                break;
            case 2: { // Knee slide.
                float k = U.smooth(0.7f, 1.0f, t);
                g[RY] = -0.30f * k; g[RP] = 0.30f * k; g[LLP] = g[LRP] = 0.10f; g[LLK] = g[LRK] = -1.75f * k; g[LLS] = g[LRS] = 0.22f;
                g[ALP] = g[ARP] = 0.9f; g[ALS] = g[ARS] = 1.2f; g[ALE] = g[ARE] = 0.5f; g[HP] = 0.25f * k; g[TP] = 0.05f;
                break;
            }
            case 3: // Big wave.
                g[ALP] = g[ARP] = 2.8f; g[ALS] = 0.35f + 0.5f * U.sin(clock * 5); g[ARS] = 0.35f - 0.5f * U.sin(clock * 5); g[ALE] = g[ARE] = 0.1f; g[RR] = U.sin(clock * 5) * 0.10f; g[HP] = 0.15f;
                break;
            case 4: { // Robot: held poses, changed on the beat.
                int b = (int) (clock * 2.6f) % 4;
                g[ALS] = g[ARS] = 0.12f; g[ALP] = b == 0 || b == 3 ? 1.5f : 0.1f; g[ARP] = b == 1 || b == 3 ? 1.5f : 0.1f; g[ALE] = b == 2 ? 1.55f : 0.02f; g[ARE] = b == 0 ? 1.55f : 0.02f;
                g[TW] = b == 1 ? 0.5f : b == 2 ? -0.5f : 0; g[HW] = b == 0 ? 0.6f : b == 3 ? -0.6f : 0; g[LLP] = b % 2 == 0 ? 0.5f : 0; g[LLK] = b % 2 == 0 ? -0.8f : 0; g[LRP] = b % 2 == 1 ? 0.5f : 0; g[LRK] = b % 2 == 1 ? -0.8f : 0;
                break;
            }
            default: { // Somersault, again and again.
                float k = U.clamp((t % 1.7f - 0.7f) / 0.62f, 0, 1), up = 4 * k * (1 - k);
                c[RP] = -U.TAU * U.smooth(0, 1, k); c[RY] += up * 0.85f;
                g[LLP] = g[LRP] = 0.2f + up * 1.3f; g[LLK] = g[LRK] = -0.3f - up * 1.7f; g[ALP] = g[ARP] = 2.4f - up * 1.3f; g[ALE] = g[ARE] = 0.2f + up; g[HP] = -0.3f * up;
            }
        }
    }

    private void bones(float[] p, float x, float y, float z, float heading) {
        // Root: position, facing, then body roll and pitch around the hips.
        ident(root);
        root[12] = x; root[13] = y + Body.HIP_Y + 0.02f + p[RY] * 1.32f; root[14] = z;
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
