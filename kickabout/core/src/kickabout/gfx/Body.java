package kickabout.gfx;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;

import kickabout.U;

/** The player figure: one mesh, thirteen bones, colour slots filled per player. Faces +x, right hand is +z. */
final class Body {
    static final int PELVIS = 0, TORSO = 1, HEAD = 2, UARM_L = 3, LARM_L = 4, UARM_R = 5, LARM_R = 6, THIGH_L = 7, SHIN_L = 8, FOOT_L = 9,
        THIGH_R = 10, SHIN_R = 11, FOOT_R = 12, BONES = 13;
    static final int SKIN = 0, HAIR = 1, SHIRT = 2, SHIRT2 = 3, SHORTS = 4, SOCKS = 5, BOOTS = 6, WHITE = 7, DARK = 8, SLEEVE = 9, HANDS = 10, SOLE = 11, SLOTS = 12;
    static final int HAIRS = 8;
    static final int STRIDE = 20;
    /** Joint offsets from the parent. */
    static final float HIP_Y = 0.60f, HIP_Z = 0.115f, THIGH = 0.27f, SHIN = 0.25f, CHEST = 0.08f, NECK = 0.45f, SHOULDER_Y = 0.36f, SHOULDER_Z = 0.235f, UARM = 0.21f;

    private float[] v = new float[1 << 15];
    private int nv, ni;
    private int[] ix = new int[1 << 15];
    int[] mesh;
    int bodyCount;
    final int[] hairFirst = new int[HAIRS], hairCount = new int[HAIRS];

    private int bone, slot;

    private int vert(float x, float y, float z, float nx, float ny, float nz) {
        int o = nv * 8;
        if (o + 8 > v.length) v = java.util.Arrays.copyOf(v, v.length * 2);
        float l = 1f / Math.max(1e-6f, U.sqrt(nx * nx + ny * ny + nz * nz));
        v[o] = x; v[o + 1] = y; v[o + 2] = z; v[o + 3] = nx * l; v[o + 4] = ny * l; v[o + 5] = nz * l; v[o + 6] = bone; v[o + 7] = slot;
        return nv++;
    }

    private void tri(int a, int b, int c) {
        if (ni + 3 > ix.length) ix = java.util.Arrays.copyOf(ix, ix.length * 2);
        ix[ni++] = a; ix[ni++] = b; ix[ni++] = c;
    }

    /** Rings of {y, radiusX, radiusZ, centreX, centreZ}, going up. */
    private void loft(int seg, float power, float[]... r) {
        int base = nv, n = r.length;
        for (int i = 0; i < n; i++) {
            float[] a = r[Math.max(0, i - 1)], b = r[Math.min(n - 1, i + 1)], c = r[i];
            float dy = b[0] - a[0], dx = b[1] - a[1], dz = b[2] - a[2];
            for (int k = 0; k <= seg; k++) {
                float t = k * U.TAU / seg, cs = U.cos(t), sn = U.sin(t);
                float px = Math.signum(cs) * (float) Math.pow(Math.abs(cs), power), pz = Math.signum(sn) * (float) Math.pow(Math.abs(sn), power);
                float slope = -(dx * Math.abs(cs) + dz * Math.abs(sn));
                float s = Math.max(0.0001f, Math.abs(dy));
                vert(c[3] + px * c[1], c[0], c[4] + pz * c[2], cs * s / Math.max(0.3f, c[1] / Math.max(c[1], c[2])), slope, sn * s / Math.max(0.3f, c[2] / Math.max(c[1], c[2])));
            }
        }
        for (int i = 0; i < n - 1; i++) for (int k = 0; k < seg; k++) {
            int a = base + i * (seg + 1) + k, b = a + seg + 1;
            tri(a, b, a + 1); tri(b, b + 1, a + 1);
        }
    }

    private static float[] ring(float y, float rx, float rz, float cx, float cz) { return new float[]{y, rx, rz, cx, cz}; }

    private void ball(float cx, float cy, float cz, float rx, float ry, float rz, int seg, int rings) {
        float[][] r = new float[rings + 1][];
        for (int i = 0; i <= rings; i++) {
            float a = -U.PI / 2 + U.PI * i / rings;
            r[i] = ring(cy + U.sin(a) * ry, U.cos(a) * rx, U.cos(a) * rz, cx, cz);
        }
        int first = nv;
        loft(seg, 1, r);
        for (int i = first; i < nv; i++) {
            int o = i * 8;
            float nx = (v[o] - cx) / (rx * rx), ny = (v[o + 1] - cy) / (ry * ry), nz = (v[o + 2] - cz) / (rz * rz);
            float l = 1f / Math.max(1e-6f, U.sqrt(nx * nx + ny * ny + nz * nz));
            v[o + 3] = nx * l; v[o + 4] = ny * l; v[o + 5] = nz * l;
        }
    }

    /** Half width of the head at a height: a ball, a little fuller at the cheeks. */
    private static float headR(float y) {
        float q = (y - 0.235f) / 0.262f, k = (y - 0.145f) / 0.085f;
        return 0.262f * U.sqrt(Math.max(0, 1 - q * q)) * (1 + 0.07f * (float) Math.exp(-k * k));
    }

    /** A small dab on the front of the head, seated on its surface. */
    private void face(float z, float y, float ry, float rz) {
        float r = headR(y);
        ball(0.02f + U.sqrt(Math.max(0, r * r - z * z)), y, z, 0.012f, ry, rz, 6, 3);
    }

    private void part(int b, int s) { bone = b; slot = s; }

    void build(Gl gl) {
        // Shorts.
        part(PELVIS, SHORTS);
        loft(14, 0.9f, ring(-0.09f, 0.135f, 0.20f, 0, 0), ring(-0.03f, 0.165f, 0.225f, 0, 0), ring(0.06f, 0.165f, 0.215f, 0, 0), ring(0.13f, 0.15f, 0.20f, 0, 0));
        for (int s = -1; s <= 1; s += 2) {
            part(s < 0 ? THIGH_L : THIGH_R, SHORTS);
            loft(10, 1, ring(-0.19f, 0.128f, 0.122f, 0, s * 0.006f), ring(-0.185f, 0.135f, 0.128f, 0, s * 0.006f), ring(-0.05f, 0.122f, 0.114f, 0, 0), ring(0.03f, 0.07f, 0.07f, 0, 0));
            part(s < 0 ? THIGH_L : THIGH_R, SKIN);
            loft(10, 1, ring(-THIGH - 0.03f, 0.060f, 0.060f, 0, 0), ring(-THIGH + 0.03f, 0.078f, 0.076f, 0, 0), ring(-0.14f, 0.088f, 0.086f, 0, 0));
            part(s < 0 ? SHIN_L : SHIN_R, SKIN);
            loft(10, 1, ring(-0.08f, 0.076f, 0.074f, 0, 0), ring(0.0f, 0.079f, 0.077f, 0, 0), ring(0.05f, 0.05f, 0.05f, 0, 0));
            part(s < 0 ? SHIN_L : SHIN_R, SOCKS);
            loft(10, 1, ring(-SHIN - 0.02f, 0.062f, 0.060f, 0, 0), ring(-0.17f, 0.078f, 0.074f, -0.006f, 0), ring(-0.09f, 0.092f, 0.088f, -0.008f, 0), ring(-0.055f, 0.094f, 0.09f, -0.004f, 0), ring(-0.045f, 0.075f, 0.072f, 0, 0));
            part(s < 0 ? FOOT_L : FOOT_R, BOOTS);
            ball(0.055f, -0.032f, 0, 0.150f, 0.062f, 0.078f, 12, 7);
            ball(-0.02f, 0.0f, 0, 0.085f, 0.07f, 0.072f, 10, 6);
            part(s < 0 ? FOOT_L : FOOT_R, SOLE);
            loft(12, 1, ring(-0.083f, 0.125f, 0.062f, 0.045f, 0), ring(-0.062f, 0.146f, 0.075f, 0.05f, 0));
            // A flash of the second colour over the laces.
            ball(0.085f, 0.002f, 0, 0.062f, 0.036f, 0.045f, 8, 5);
        }
        // Shirt.
        part(TORSO, SHIRT);
        loft(18, 0.88f, ring(-0.055f, 0.165f, 0.222f, 0, 0), ring(-0.05f, 0.182f, 0.242f, 0, 0), ring(-0.02f, 0.180f, 0.238f, 0, 0), ring(0.08f, 0.162f, 0.215f, 0.004f, 0), ring(0.20f, 0.168f, 0.225f, 0.006f, 0),
            ring(0.30f, 0.160f, 0.232f, 0.002f, 0), ring(0.37f, 0.135f, 0.205f, -0.004f, 0), ring(0.41f, 0.095f, 0.13f, -0.004f, 0), ring(0.425f, 0.07f, 0.085f, 0, 0));
        part(TORSO, SHIRT2);
        loft(12, 1, ring(0.40f, 0.092f, 0.10f, 0, 0), ring(0.428f, 0.088f, 0.094f, 0, 0), ring(0.435f, 0.07f, 0.07f, 0, 0));
        part(TORSO, SKIN);
        loft(10, 1, ring(0.38f, 0.072f, 0.074f, 0, 0), ring(0.50f, 0.068f, 0.070f, 0.005f, 0));
        for (int s = -1; s <= 1; s += 2) {
            int u = s < 0 ? UARM_L : UARM_R, l = s < 0 ? LARM_L : LARM_R;
            part(u, SLEEVE);
            loft(10, 1, ring(-0.165f, 0.074f, 0.074f, 0, 0), ring(-0.155f, 0.082f, 0.082f, 0, 0), ring(-0.05f, 0.083f, 0.083f, 0, 0), ring(0.02f, 0.078f, 0.075f, 0, 0), ring(0.055f, 0.055f, 0.055f, 0, 0), ring(0.075f, 0.028f, 0.028f, 0, 0), ring(0.080f, 0, 0, 0, 0));
            part(u, SKIN);
            loft(8, 1, ring(-UARM - 0.03f, 0.045f, 0.045f, 0, 0), ring(-UARM + 0.02f, 0.054f, 0.054f, 0, 0), ring(-0.13f, 0.058f, 0.058f, 0, 0));
            part(l, SKIN);
            loft(8, 1, ring(-0.17f, 0.040f, 0.040f, 0, 0), ring(-0.06f, 0.052f, 0.052f, 0, 0), ring(0.03f, 0.045f, 0.045f, 0, 0));
            part(l, HANDS);
            ball(0.005f, -0.205f, 0, 0.060f, 0.066f, 0.055f, 9, 6);
        }
        // Head: large and round, the friendliest part.
        part(HEAD, SKIN);
        float[][] skull = new float[19][];
        for (int i = 0; i < skull.length; i++) { float y = 0.235f - 0.262f * U.cos(U.PI * i / (skull.length - 1)); skull[i] = ring(y, headR(y), headR(y), 0.02f, 0); }
        loft(28, 1, skull);
        ball(0.0f, 0.20f, -0.262f, 0.045f, 0.062f, 0.032f, 8, 6);
        ball(0.0f, 0.20f, 0.262f, 0.045f, 0.062f, 0.032f, 8, 6);
        ball(0.285f, 0.175f, 0, 0.034f, 0.030f, 0.034f, 8, 6);
        for (int s = -1; s <= 1; s += 2) {
            part(HEAD, DARK);
            ball(0.252f, 0.232f, s * 0.093f, 0.026f, 0.047f, 0.032f, 10, 8);
            part(HEAD, WHITE);
            ball(0.276f, 0.250f, s * 0.088f, 0.008f, 0.012f, 0.010f, 6, 4);
            part(HEAD, HAIR);
            // Raised brows that follow the curve of the head.
            for (int i = 0; i < 7; i++) { float z = 0.055f + i * 0.014f, q = (i - 3) / 3f; face(z * s, 0.322f - 0.010f * q * q, 0.013f, 0.016f); }
        }
        part(HEAD, DARK);
        for (int i = 0; i < 15; i++) { float q = (i - 7) / 7f; face(q * 0.064f, 0.094f + 0.028f * q * q, 0.0085f, 0.0085f); }
        bodyCount = ni;
        for (int h = 0; h < HAIRS; h++) {
            hairFirst[h] = ni;
            part(HEAD, HAIR);
            hair(h);
            hairCount[h] = ni - hairFirst[h];
        }
        ByteBuffer b = ByteBuffer.allocateDirect(nv * STRIDE).order(ByteOrder.nativeOrder());
        for (int i = 0; i < nv; i++) {
            int o = i * 8;
            b.putFloat(v[o]).putFloat(v[o + 1]).putFloat(v[o + 2]);
            b.put((byte) (v[o + 3] * 127)).put((byte) (v[o + 4] * 127)).put((byte) (v[o + 5] * 127)).put((byte) 0);
            b.put((byte) v[o + 6]).put((byte) v[o + 7]).put((byte) 0).put((byte) 0);
        }
        b.flip();
        ByteBuffer ib = ByteBuffer.allocateDirect(ni * 4).order(ByteOrder.nativeOrder());
        for (int i = 0; i < ni; i++) ib.putInt(ix[i]);
        ib.flip();
        mesh = gl.mesh(STRIDE, new int[][]{{3, 0, 0}, {4, 2, 12}, {4, 3, 16}});
        gl.upload(mesh, b, nv * STRIDE, ib, ni * 4, false);
        v = null; ix = null;
    }

    /** Skull cap: a shell from a front hairline up and over to the nape. */
    private void cap(float r, float front, float back, float lift) {
        int seg = 20, rings = 9, base = nv;
        float cx = 0.005f, cy = 0.238f;
        for (int i = 0; i <= rings; i++) for (int k = 0; k <= seg; k++) {
            float a = k * U.TAU / seg;
            // Lowest angle depends on direction: high at the forehead, low behind.
            float f = 0.5f + 0.5f * U.cos(a);
            float low = U.lerp(back, front, U.smooth(0.25f, 0.85f, f));
            float e = U.lerp(low, U.PI / 2, i / (float) rings);
            float rr = r * (i == 0 ? 0.955f : 1) + lift * Math.max(0, U.sin(e));
            float ce = U.cos(e), se = U.sin(e);
            vert(cx + U.cos(a) * ce * rr, cy + se * rr, U.sin(a) * ce * rr, U.cos(a) * ce, se, U.sin(a) * ce);
        }
        for (int i = 0; i < rings; i++) for (int k = 0; k < seg; k++) {
            int a = base + i * (seg + 1) + k, b = a + seg + 1;
            tri(a, b, a + 1); tri(b, b + 1, a + 1);
        }
    }

    private void hair(int h) {
        switch (h) {
            case 0: cap(0.283f, 0.62f, -0.45f, 0.015f); break;
            case 1: // Side part with volume.
                cap(0.285f, 0.60f, -0.50f, 0.03f);
                ball(0.13f, 0.455f, 0.05f, 0.15f, 0.075f, 0.17f, 12, 7);
                ball(0.09f, 0.455f, -0.10f, 0.14f, 0.06f, 0.11f, 10, 6);
                break;
            case 2: // Curls.
                cap(0.29f, 0.62f, -0.40f, 0.02f);
                for (int i = 0; i < 26; i++) {
                    float e = U.lerp(0.25f, 1.45f, (i % 13) / 12f), a = i * 2.4f;
                    if (U.cos(a) > 0.55f && e < 0.75f) e = 0.85f;
                    ball(0.005f + U.cos(a) * U.cos(e) * 0.285f, 0.245f + U.sin(e) * 0.285f, U.sin(a) * U.cos(e) * 0.285f, 0.075f, 0.075f, 0.075f, 7, 5);
                }
                break;
            case 3: // Rounded afro.
                cap(0.31f, 0.56f, -0.35f, 0.075f);
                ball(-0.05f, 0.33f, 0, 0.325f, 0.285f, 0.345f, 18, 10);
                break;
            case 4: // Long, tied back.
                cap(0.285f, 0.66f, -0.55f, 0.015f);
                ball(-0.30f, 0.33f, 0, 0.075f, 0.075f, 0.075f, 8, 6);
                ball(-0.36f, 0.22f, 0, 0.06f, 0.13f, 0.065f, 8, 7);
                break;
            case 5: // Quiff.
                cap(0.282f, 0.62f, -0.40f, 0.01f);
                loft(14, 1, ring(0.40f, 0.17f, 0.15f, 0.06f, 0), ring(0.47f, 0.19f, 0.16f, 0.075f, 0), ring(0.545f, 0.14f, 0.125f, 0.11f, 0), ring(0.575f, 0.05f, 0.06f, 0.13f, 0), ring(0.578f, 0, 0, 0.13f, 0));
                break;
            case 6: // Shoulder length.
                cap(0.292f, 0.60f, -0.95f, 0.02f);
                ball(-0.10f, 0.05f, 0, 0.17f, 0.15f, 0.25f, 12, 8);
                break;
            default: // Close shave: just a shadow of hair.
                cap(0.268f, 0.66f, -0.35f, 0.002f);
        }
    }
}
