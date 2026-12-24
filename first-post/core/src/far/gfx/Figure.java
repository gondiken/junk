package far.gfx;

import far.sim.Man;

/**
 * The people: one smooth body over thirteen bones, sculpted in code, in a full and a light version. Colours, faces, shirts and numbers
 * are painted on by the shader, so everybody shares the same few shapes. Stands at the origin facing -z.
 */
public final class Figure {
    static final int PELVIS = 0, CHEST = 1, HEAD = 2, UARM = 3, LARM = 5, THIGH = 7, SHIN = 9, FOOT = 11, BONES = 13;
    /** What each piece is painted with; see the shader. */
    static final int SKIN = 0, HAIR = 1, SHIRT = 2, TRIM = 3, SHORTS = 4, SOCKS = 5, BOOTS = 6, SOLE = 7, EYE = 8, EXTRA = 9, FACE = 10, SLEEVE = 11, GLOVE = 12, LACE = 13, METAL = 14, PEAK = 15, ARM = 16, SLOTS = 17;
    static final int[] LAYOUT = {3, 3, 4, 3};
    static final int STRIDE = 13;
    private static final float HIP = 0.92f, HIPX = 0.105f, THL = 0.43f, SHL = 0.42f, SHOULDER = 0.44f, SHX = 0.225f, UAL = 0.27f, NECK = 0.52f;
    public static final float SCALE = 1.03f, BIG = 1.18f;
    /** Where each bone's joint is while standing at attention. */
    private static final float[][] BIND = {{0, HIP + .05f, 0}, {0, HIP + .15f, 0}, {0, HIP + .67f, 0}, {-SHX, HIP + .15f + SHOULDER, 0}, {SHX, HIP + .15f + SHOULDER, 0},
        {-SHX, HIP + .15f + SHOULDER - UAL, 0}, {SHX, HIP + .15f + SHOULDER - UAL, 0}, {-HIPX, HIP + .05f, 0}, {HIPX, HIP + .05f, 0}, {-HIPX, HIP + .05f - THL, 0}, {HIPX, HIP + .05f - THL, 0},
        {-HIPX, HIP + .05f - THL - SHL, 0}, {HIPX, HIP + .05f - THL - SHL, 0}};

    private float[] v;
    private int n;
    private int slot;
    private boolean fine;
    /** Buffers and ranges: 0 the full version, 1 the light one. */
    final int[] buf = new int[2], bodyN = new int[2];
    final int[][] hairAt = new int[2][Look.HAIRS], hairN = new int[2][Look.HAIRS];

    // ---- Building blocks ---------------------------------------------------------------------------------------

    /** A point of the skin: place, texture place, shading in the hollows, and up to two bones sharing it. */
    private static float[] pt(float x, float y, float z, float u, float v, float ao, int b1, int b2, float w) { return new float[]{x, y, z, u, v, ao, b1, b2, w}; }

    /** A sheet of points; wrap says the last column lies on the first. Normals follow the shape. */
    private void sheet(float[][][] p, boolean wrap) {
        int r = p.length, c = p[0].length;
        float[][][] q = new float[r][c][];
        for (int i = 0; i < r; i++) for (int j = 0; j < c; j++) {
            float[] a = p[Math.max(0, i - 1)][j], b = p[Math.min(r - 1, i + 1)][j], d = p[i][wrap ? (j == 0 ? c - 2 : j - 1) : Math.max(0, j - 1)], e = p[i][wrap ? (j == c - 1 ? 1 : j + 1) : Math.min(c - 1, j + 1)];
            float ux = b[0] - a[0], uy = b[1] - a[1], uz = b[2] - a[2], wx = e[0] - d[0], wy = e[1] - d[1], wz = e[2] - d[2];
            if (wx * wx + wy * wy + wz * wz < 1e-10f) {
                // The very tip: borrow the direction from the next row.
                float[] o = p[i == 0 ? 1 : i - 1][j], z = p[i][j], m = p[i == 0 ? 1 : i - 1][(j + (c - 1) / 2) % (c - 1)];
                float mx = z[0] - (o[0] + m[0]) / 2, my = z[1] - (o[1] + m[1]) / 2, mz = z[2] - (o[2] + m[2]) / 2, l = (float) Math.sqrt(mx * mx + my * my + mz * mz) + 1e-9f;
                q[i][j] = new float[]{mx / l, my / l, mz / l};
                continue;
            }
            float nx = uy * wz - uz * wy, ny = uz * wx - ux * wz, nz = ux * wy - uy * wx, l = (float) Math.sqrt(nx * nx + ny * ny + nz * nz) + 1e-9f;
            q[i][j] = new float[]{nx / l, ny / l, nz / l};
        }
        // Outward is away from the middle of each ring; an open sheet faces up unless it is shaded as an underside.
        float out = 0;
        for (int i = 0; i < r; i++) {
            float mx = 0, my = 0, mz = 0;
            for (int j = 0; j + 1 < c; j++) { mx += p[i][j][0] / (c - 1); my += p[i][j][1] / (c - 1); mz += p[i][j][2] / (c - 1); }
            for (int j = 0; j + 1 < c; j++) out += wrap ? q[i][j][0] * (p[i][j][0] - mx) + q[i][j][1] * (p[i][j][1] - my) + q[i][j][2] * (p[i][j][2] - mz) : q[i][j][1] * (p[0][0][5] > 0.5f ? 1 : -1);
        }
        boolean flip = out < 0;
        if (flip) for (float[][] a : q) for (float[] b : a) { b[0] = -b[0]; b[1] = -b[1]; b[2] = -b[2]; }
        for (int i = 0; i + 1 < r; i++) for (int j = 0; j + 1 < c; j++) {
            if (flip) {
                put(p[i][j], q[i][j]); put(p[i + 1][j + 1], q[i + 1][j + 1]); put(p[i + 1][j], q[i + 1][j]);
                put(p[i][j], q[i][j]); put(p[i][j + 1], q[i][j + 1]); put(p[i + 1][j + 1], q[i + 1][j + 1]);
                continue;
            }
            put(p[i][j], q[i][j]); put(p[i + 1][j], q[i + 1][j]); put(p[i + 1][j + 1], q[i + 1][j + 1]);
            put(p[i][j], q[i][j]); put(p[i + 1][j + 1], q[i + 1][j + 1]); put(p[i][j + 1], q[i][j + 1]);
        }
    }

    private void put(float[] p, float[] q) {
        if (n + STRIDE > v.length) v = java.util.Arrays.copyOf(v, v.length * 2);
        v[n++] = p[0]; v[n++] = p[1]; v[n++] = p[2]; v[n++] = q[0]; v[n++] = q[1]; v[n++] = q[2];
        v[n++] = p[6]; v[n++] = p[7]; v[n++] = p[8]; v[n++] = slot; v[n++] = p[3]; v[n++] = p[4]; v[n++] = p[5];
    }

    /** One ring of a limb or the trunk. */
    private static final class Ring {
        final float y, w, d, x, z, k, ao; final int a, b; float sq = 2;
        /** Front and back can bulge differently: extra depth in front (toward -z). */
        float front;
        Ring(float y, float w, float d, float x, float z, int a, int b, float k, float ao) { this.y = y; this.w = w; this.d = d; this.x = x; this.z = z; this.a = a; this.b = b; this.k = k; this.ao = ao; }
        Ring sq(float s) { sq = s; return this; }
        Ring front(float f) { front = f; return this; }
    }

    /** Rounded rings from top to bottom, joined smoothly. */
    private void tube(int seg, Ring... r) {
        if (!fine) seg = Math.max(6, seg / 2);
        float[][][] p = new float[r.length][seg + 1][];
        for (int i = 0; i < r.length; i++) for (int k = 0; k <= seg; k++) {
            double t = 2 * Math.PI * (k % seg) / seg;
            float c = (float) Math.cos(t), s = (float) Math.sin(t), e = 2 / r[i].sq;
            float cx = Math.signum(c) * (float) Math.pow(Math.abs(c), e), sx = Math.signum(s) * (float) Math.pow(Math.abs(s), e);
            p[i][k] = pt(r[i].x + cx * r[i].w, r[i].y, r[i].z + sx * r[i].d - (s < 0 ? r[i].front * s * s : 0), k / (float) seg, r[i].y, r[i].ao, r[i].a, r[i].b, r[i].k);
        }
        sheet(p, true);
    }

    /** An egg fixed to one bone, uv running from -1 to 1 across its front. */
    private void egg(int bone, float cx, float cy, float cz, float rx, float ry, float rz, int seg, int rows, float ao) {
        if (!fine) { seg = Math.max(5, seg * 2 / 3); rows = Math.max(3, rows * 2 / 3); }
        float[][][] p = new float[rows + 1][seg + 1][];
        for (int i = 0; i <= rows; i++) for (int k = 0; k <= seg; k++) {
            double u = Math.PI * i / rows, t = 2 * Math.PI * (k % seg) / seg;
            float x = (float) (Math.sin(u) * Math.cos(t)), y = (float) Math.cos(u), z = (float) (Math.sin(u) * Math.sin(t));
            p[i][k] = pt(cx + x * rx, cy + y * ry, cz + z * rz, x + (z > 0.2f ? 5 : 0), y, ao, bone, bone, 1);
        }
        sheet(p, true);
    }

    /** A rounded stick from one place to another, on one bone. */
    private void stick(int bone, int seg, float ao, float[]... q) {
        float[][][] p = new float[q.length][seg + 1][];
        for (int i = 0; i < q.length; i++) {
            float[] a = q[Math.max(0, i - 1)], b = q[Math.min(q.length - 1, i + 1)];
            float dx = b[0] - a[0], dy = b[1] - a[1], dz = b[2] - a[2], l = (float) Math.sqrt(dx * dx + dy * dy + dz * dz) + 1e-9f;
            dx /= l; dy /= l; dz /= l;
            float hx = Math.abs(dx) < 0.7f ? 1 : 0, hz = 1 - hx;
            float px = -dy * hz, py = dx * hz - dz * hx, pz = dy * hx;
            l = (float) Math.sqrt(px * px + py * py + pz * pz); px /= l; py /= l; pz /= l;
            float ox = dy * pz - dz * py, oy = dz * px - dx * pz, oz = dx * py - dy * px;
            for (int k = 0; k <= seg; k++) {
                double t = -2 * Math.PI * (k % seg) / seg;
                float c = (float) Math.cos(t) * q[i][3], s = (float) Math.sin(t) * q[i][3];
                p[i][k] = pt(q[i][0] + px * c + ox * s, q[i][1] + py * c + oy * s, q[i][2] + pz * c + oz * s, k / (float) seg, i / (float) q.length, ao, bone, bone, 1);
            }
        }
        sheet(p, true);
    }

    private static float bump(float x, float y, float cx, float cy, float sx, float sy) { float a = (x - cx) / sx, b = (y - cy) / sy; return (float) Math.exp(-a * a - b * b); }

    static final float HY = HIP + .67f + .172f;

    /** The surface of the head in a direction: down from the crown, and round from the face. grow lifts off the skin. */
    private float[] skull(double down, double round, float grow) {
        float x = (float) (Math.sin(down) * Math.sin(round)), y = (float) Math.cos(down), z = -(float) (Math.sin(down) * Math.cos(round));
        float ax = Math.abs(x), low = Math.max(0, -y), f = Math.max(0, -z);
        float w = 0.115f * (1 - 0.17f * low * low - 0.05f * Math.max(0, y)), h = 0.150f, d = z < 0 ? 0.121f * (1 - 0.05f * low) : 0.132f * (1 - 0.34f * low * low);
        float out = 0;
        if (f > 0) {
            out += 0.0065f * bump(ax, y, 0.62f, -0.16f, 0.24f, 0.22f) - 0.0125f * bump(ax, y, 0.37f, 0.10f, 0.19f, 0.14f) + 0.006f * bump(ax, y, 0.30f, 0.36f, 0.34f, 0.12f);
            out += 0.008f * bump(ax, y, 0, -0.80f, 0.34f, 0.17f) + 0.006f * bump(ax, y, 0.62f, -0.62f, 0.22f, 0.16f) - 0.004f * bump(ax, y, 0, -0.60f, 0.3f, 0.07f);
            out += 0.006f * bump(ax, y, 0, -0.42f, 0.27f, 0.10f);
            out += 0.0155f * bump(ax, y, 0, 0.0f, 0.10f, 0.22f) + 0.024f * bump(ax, y, 0, -0.17f, 0.115f, 0.105f) + 0.009f * bump(ax, y, 0.13f, -0.20f, 0.07f, 0.06f);
            out *= Math.min(1, f * 1.6f);
        }
        float r = 1 + (out + grow) / 0.13f;
        return new float[]{x * w * r, HY + y * h * r, z * d * r};
    }

    private void head() {
        slot = FACE;
        int rows = fine ? 34 : 14, cols = fine ? 44 : 18;
        float[][][] p = new float[rows + 1][cols + 1][];
        for (int i = 0; i <= rows; i++) for (int k = 0; k <= cols; k++) {
            // More points toward the face than the back of the head.
            double a = Math.PI * i / rows, t = 2 * Math.PI * (k % cols) / cols - Math.PI, b = -(t - 0.42 * Math.sin(t));
            float[] q = skull(a, b, 0);
            float ao = 1 - 0.55f * smooth(-0.35f, -0.95f, (float) Math.cos(a)) * (Math.cos(b) > 0 ? 0.6f : 1) - 0.30f * bump(Math.abs(q[0]), q[1] - HY, 0.043f, 0.016f, 0.022f, 0.014f);
            p[i][k] = pt(q[0], q[1], q[2], k == cols ? (float) Math.PI : k == 0 ? (float) -Math.PI : (float) -b, q[1] - HY, ao, HEAD, HEAD, 1);
            if (Math.cos(b) > 0) p[i][k][3] = q[0]; else p[i][k][3] = Math.signum(q[0] == 0 ? (k == 0 ? 1 : -1) : q[0]) * (0.24f - Math.abs(q[0]));
        }
        sheet(p, true);
        for (int s = -1; s <= 1; s += 2) {
            slot = EYE;
            egg(HEAD, s * 0.0425f, HY + 0.016f, -0.0915f, 0.0245f, 0.0245f, 0.0235f, 14, 10, 1);
            slot = SKIN;
            // Ears: a rim round a hollow.
            egg(HEAD, s * 0.114f, HY - 0.002f, 0.012f, 0.012f, 0.033f, 0.021f, 10, 8, 0.8f);
            if (fine) stick(HEAD, 6, 0.95f, e(s * 0.115f, HY - 0.032f, 0.000f, 0.004f), e(s * 0.123f, HY - 0.012f, 0.020f, 0.0055f), e(s * 0.127f, HY + 0.014f, 0.024f, 0.006f), e(s * 0.123f, HY + 0.030f, 0.008f, 0.0058f), e(s * 0.115f, HY + 0.022f, -0.008f, 0.004f));
        }
    }

    private static float[] e(float x, float y, float z, float r) { return new float[]{x, y, z, r}; }
    private static float smooth(float a, float b, float x) { float t = Math.max(0, Math.min(1, (x - a) / (b - a))); return t * t * (3 - 2 * t); }

    private static Ring r(float y, float w, float d, float x, float z, int a, int b, float k, float ao) { return new Ring(y, w, d, x, z, a, b, k, ao); }

    // ---- The body ----------------------------------------------------------------------------------------------

    private void body() {
        // Shirt, loose at the hem.
        slot = SHIRT;
        tube(28, r(1.583f, .068f, .062f, 0, .006f, CHEST, CHEST, 1, .75f), r(1.572f, .088f, .074f, 0, .006f, CHEST, CHEST, 1, .85f), r(1.558f, .140f, .088f, 0, .006f, CHEST, CHEST, 1, 1), r(1.534f, .186f, .100f, 0, .002f, CHEST, CHEST, 1, 1).sq(2.2f), r(1.505f, .204f, .114f, 0, 0, CHEST, CHEST, 1, 1).sq(2.3f),
            r(1.470f, .208f, .122f, 0, -.004f, CHEST, CHEST, 1, 1).sq(2.4f), r(1.400f, .206f, .134f, 0, -.007f, CHEST, CHEST, 1, .95f).sq(2.4f), r(1.310f, .194f, .134f, 0, -.006f, CHEST, CHEST, 1, .92f).sq(2.3f), r(1.210f, .181f, .127f, 0, -.002f, CHEST, CHEST, 1, .95f).sq(2.3f),
            r(1.110f, .176f, .127f, 0, 0, CHEST, PELVIS, .75f, 1).sq(2.3f), r(1.020f, .182f, .135f, 0, 0, CHEST, PELVIS, .4f, 1).sq(2.3f), r(.940f, .192f, .146f, 0, 0, PELVIS, PELVIS, 1, 1).sq(2.3f), r(.893f, .198f, .152f, 0, 0, PELVIS, PELVIS, 1, 1).sq(2.3f), r(.884f, .195f, .149f, 0, 0, PELVIS, PELVIS, 1, .7f).sq(2.3f), r(.900f, .180f, .135f, 0, 0, PELVIS, PELVIS, 1, .3f).sq(2.3f));
        slot = TRIM;
        // Collar, with a dip in front.
        tube(22, r(1.585f, .058f, .054f, 0, .012f, CHEST, CHEST, 1, .6f), r(1.594f, .064f, .062f, 0, .012f, CHEST, CHEST, 1, 1), r(1.590f, .071f, .068f, 0, .009f, CHEST, CHEST, 1, 1), r(1.572f, .090f, .077f, 0, .005f, CHEST, CHEST, 1, 1), r(1.564f, .098f, .078f, 0, .004f, CHEST, CHEST, 1, .8f), r(1.556f, .090f, .070f, 0, .004f, CHEST, CHEST, 1, .6f));
        slot = SKIN;
        tube(16, r(1.690f, .046f, .050f, 0, .022f, HEAD, HEAD, 1, .55f), r(1.650f, .050f, .054f, 0, .018f, HEAD, CHEST, .6f, .62f), r(1.610f, .054f, .056f, 0, .013f, CHEST, CHEST, 1, .72f), r(1.560f, .070f, .060f, 0, .008f, CHEST, CHEST, 1, .6f));
        slot = SHORTS;
        tube(20, r(1.020f, .150f, .108f, 0, 0, PELVIS, PELVIS, 1, .5f), r(.930f, .176f, .130f, 0, 0, PELVIS, PELVIS, 1, .6f), r(.850f, .172f, .128f, 0, 0, PELVIS, PELVIS, 1, .7f), r(.800f, .10f, .090f, 0, 0, PELVIS, PELVIS, 1, .4f));
        for (int s = 0; s < 2; s++) limbs(s, s == 0 ? -1 : 1);
    }

    private void limbs(int s, int m) {
        int ua = UARM + s, la = LARM + s, th = THIGH + s, sh = SHIN + s, ft = FOOT + s;
        float ax = m * SHX, lx = m * HIPX;
        slot = SLEEVE;
        tube(18, r(1.5605f, .001f, .001f, m * .165f, .004f, CHEST, CHEST, 1, 1), r(1.558f, .028f, .038f, m * .172f, .004f, CHEST, CHEST, 1, 1), r(1.549f, .046f, .062f, m * .182f, .003f, CHEST, ua, .8f, 1), r(1.528f, .062f, .080f, m * .197f, .002f, CHEST, ua, .55f, 1), r(1.488f, .072f, .088f, m * .213f, 0, CHEST, ua, .3f, 1), r(1.430f, .074f, .086f, m * .226f, 0, ua, ua, 1, .95f),
            r(1.360f, .074f, .084f, m * .230f, 0, ua, ua, 1, .95f), r(1.300f, .077f, .087f, m * .232f, 0, ua, ua, 1, 1));
        slot = TRIM;
        tube(18, r(1.302f, .0775f, .0875f, m * .232f, 0, ua, ua, 1, 1), r(1.300f, .080f, .090f, m * .232f, 0, ua, ua, 1, 1), r(1.279f, .081f, .091f, m * .232f, 0, ua, ua, 1, 1), r(1.276f, .078f, .088f, m * .232f, 0, ua, ua, 1, .7f), r(1.295f, .064f, .072f, m * .232f, 0, ua, ua, 1, .25f));
        // Bare arm, or a long sleeve when the colours say so.
        slot = ARM;
        tube(16, r(1.390f, .048f, .052f, ax, 0, ua, ua, 1, .35f), r(1.300f, .046f, .051f, ax, .002f, ua, ua, 1, .6f), r(1.262f, .042f, .045f, ax, .003f, ua, la, .75f, 1), r(1.240f, .041f, .043f, ax, .004f, ua, la, .5f, 1), r(1.215f, .043f, .044f, ax, .002f, ua, la, .25f, 1), r(1.175f, .045f, .046f, ax, 0, la, la, 1, 1),
            r(1.120f, .040f, .041f, ax, 0, la, la, 1, 1), r(1.055f, .031f, .034f, ax, 0, la, la, 1, 1), r(1.010f, .025f, .030f, ax, 0, la, la, 1, 1));
        hand(la, ax, m);
        slot = SHORTS;
        tube(20, r(.985f, .070f, .100f, lx * .8f, 0, PELVIS, PELVIS, 1, .5f), r(.930f, .098f, .122f, lx * .92f, 0, PELVIS, th, .6f, .75f), r(.860f, .108f, .127f, lx, 0, PELVIS, th, .2f, .85f), r(.780f, .110f, .126f, lx * 1.03f, 0, th, th, 1, 1), r(.700f, .115f, .129f, lx * 1.06f, 0, th, th, 1, 1),
            r(.672f, .117f, .131f, lx * 1.06f, 0, th, th, 1, 1), r(.665f, .114f, .128f, lx * 1.06f, 0, th, th, 1, .7f), r(.690f, .098f, .110f, lx * 1.06f, 0, th, th, 1, .2f));
        slot = SKIN;
        tube(18, r(.800f, .078f, .086f, lx, 0, th, th, 1, .2f), r(.690f, .074f, .083f, lx, 0, th, th, 1, .45f), r(.640f, .069f, .077f, lx, -.001f, th, th, 1, .8f), r(.590f, .060f, .066f, lx, -.002f, th, sh, .8f, 1), r(.560f, .057f, .063f, lx, -.004f, th, sh, .62f, 1).front(.006f),
            r(.535f, .056f, .060f, lx, -.004f, th, sh, .45f, 1).front(.010f), r(.505f, .053f, .058f, lx, -.001f, th, sh, .2f, .95f).front(.006f), r(.470f, .054f, .059f, lx, .004f, sh, sh, 1, .8f), r(.420f, .050f, .056f, lx, .004f, sh, sh, 1, .4f));
        slot = SOCKS;
        tube(18, r(.448f, .054f, .060f, lx, .005f, sh, sh, 1, .4f), r(.470f, .058f, .064f, lx, .005f, sh, sh, 1, .8f), r(.468f, .062f, .068f, lx, .005f, sh, sh, 1, 1), r(.428f, .064f, .071f, lx, .007f, sh, sh, 1, 1), r(.420f, .060f, .068f, lx, .008f, sh, sh, 1, .7f), r(.375f, .061f, .073f, lx, .014f, sh, sh, 1, 1).front(.004f),
            r(.315f, .057f, .068f, lx, .014f, sh, sh, 1, 1).front(.007f), r(.245f, .046f, .054f, lx, .009f, sh, sh, 1, 1).front(.005f), r(.180f, .039f, .045f, lx, .005f, sh, sh, 1, 1), r(.135f, .041f, .047f, lx, .003f, sh, ft, .6f, .9f), r(.095f, .043f, .050f, lx, .002f, ft, ft, 1, .7f));
        boot(ft, lx, m);
    }

    private void hand(int la, float ax, int m) {
        slot = GLOVE;
        // Palm turned to the thigh, thumb forward, fingers a little curled.
        tube(12, r(1.022f, .023f, .027f, ax, 0, la, la, 1, 1), r(.995f, .022f, .033f, ax, -.001f, la, la, 1, 1).sq(2.4f), r(.960f, .020f, .040f, ax, -.002f, la, la, 1, 1).sq(2.8f), r(.925f, .018f, .041f, ax - m * .002f, -.002f, la, la, 1, 1).sq(3), r(.912f, .012f, .034f, ax - m * .003f, -.002f, la, la, 1, .9f).sq(3));
        if (fine) {
            for (int k = 0; k < 4; k++) {
                float z = -.033f + k * .0205f, l = k == 0 ? .92f : k == 3 ? .78f : 1;
                stick(la, 7, .95f, e(ax, .935f, z, .0085f), e(ax - m * .001f, .915f, z, .0105f), e(ax - m * .007f, .915f - .030f * l, z, .0100f), e(ax - m * .019f, .915f - .055f * l, z, .0090f), e(ax - m * .032f, .915f - .068f * l, z + .001f, .0065f), e(ax - m * .036f, .915f - .070f * l, z + .001f, .001f));
            }
            stick(la, 7, .95f, e(ax, .990f, -.024f, .010f), e(ax - m * .006f, .968f, -.044f, .0125f), e(ax - m * .014f, .942f, -.054f, .0110f), e(ax - m * .021f, .920f, -.054f, .0085f), e(ax - m * .024f, .913f, -.053f, .001f));
        } else tube(12, r(.920f, .017f, .040f, ax, -.002f, la, la, 1, 1), r(.880f, .015f, .036f, ax - m * .010f, -.002f, la, la, 1, 1), r(.850f, .008f, .026f, ax - m * .024f, -.002f, la, la, 1, 1));
    }

    /** A football boot, laid out from heel to toe: half width, top and bottom at each place. */
    private void boot(int ft, float lx, int m) {
        float[][] q = {{.078f, .012f, .080f, .040f}, {.072f, .030f, .112f, .018f}, {.050f, .043f, .134f, .013f}, {.015f, .046f, .138f, .012f}, {-.020f, .044f, .128f, .012f}, {-.050f, .044f, .106f, .012f}, {-.085f, .049f, .086f, .012f}, {-.125f, .053f, .070f, .013f}, {-.160f, .050f, .058f, .015f}, {-.188f, .038f, .049f, .019f}, {-.203f, .022f, .042f, .023f}, {-.209f, .004f, .034f, .030f}};
        int seg = fine ? 18 : 10;
        slot = BOOTS;
        float[][][] p = new float[q.length][seg + 1][];
        for (int i = 0; i < q.length; i++) for (int k = 0; k <= seg; k++) {
            double t = -2 * Math.PI * (k % seg) / seg;
            float c = (float) Math.cos(t), s = (float) Math.sin(t), mid = q[i][3] + (q[i][2] - q[i][3]) * .36f;
            // The inside runs straighter than the outside.
            float in = m * lx > 0 && m * c < 0 || m * lx < 0 && m * c > 0 ? 1 : 1;
            float x = lx + c * (s < 0 ? (float) Math.pow(Math.abs(c), -.35) : 1) * q[i][1] * in + m * .006f * smooth(0, -.2f, q[i][0]), y = mid + (s > 0 ? s * (q[i][2] - mid) : s * (mid - q[i][3]));
            p[i][k] = pt(x, y, q[i][0], q[i][0] * 5, y * 8, y < .03f ? .75f : 1, ft, ft, 1);
        }
        sheet(p, true);
        slot = SOLE;
        int ns = fine ? 12 : 6;
        float[][][] o = new float[4][ns * 2 + 1][];
        for (int k = 0; k <= ns * 2; k++) {
            float u = k <= ns ? k / (float) ns : 2 - k / (float) ns, side = k <= ns ? 1 : -1;
            float f = u * (q.length - 1);
            int i = Math.min(q.length - 2, (int) f);
            f -= i;
            float w = (q[i][1] + (q[i + 1][1] - q[i][1]) * f + .003f) * (k == 0 || k == ns || k == 2 * ns ? .0f : 1), z = q[i][0] + (q[i + 1][0] - q[i][0]) * f, up = q[i][3] + (q[i + 1][3] - q[i][3]) * f - .012f;
            float x = lx + side * -w + m * .006f * smooth(0, -.2f, z);
            for (int r = 0; r < 4; r++) { float g = r == 0 ? .96f : r == 3 ? 0 : 1; o[r][k] = pt(lx + (x - lx) * g, up + (r == 0 ? .026f : r == 1 ? .022f : .008f), z, u, r / 3f, r > 1 ? .6f : 1, ft, ft, 1); }
        }
        sheet(o, true);
        if (!fine) return;
        for (int k = 0; k < 7; k++) { float z = k < 4 ? -.150f + (k / 2) * .055f : .045f, x = (k % 2 == 0 ? 1 : -1) * (k < 4 ? .030f : .024f); if (k == 6) { x = 0; z = -.180f; } stick(ft, 6, .8f, e(lx + x, .010f, z, .009f), e(lx + x, .001f, z, .0065f), e(lx + x, -.002f, z, .001f)); }
        slot = LACE;
        for (int k = 0; k < 5; k++) {
            float z = -.030f - k * .0185f, y = .1235f - k * .0128f;
            stick(ft, 5, 1, e(lx - .026f, y - .012f, z + .004f, .0030f), e(lx - .012f, y + .001f, z, .0036f), e(lx + .012f, y + .001f, z - .001f, .0036f), e(lx + .026f, y - .012f, z + .004f, .0030f));
        }
        // The bow.
        stick(ft, 5, 1, e(lx, .128f, -.030f, .003f), e(lx + .018f, .133f, -.036f, .003f), e(lx + .026f, .126f, -.046f, .003f), e(lx + .012f, .125f, -.040f, .003f), e(lx, .127f, -.032f, .003f));
        stick(ft, 5, 1, e(lx, .128f, -.030f, .003f), e(lx - .018f, .133f, -.036f, .003f), e(lx - .026f, .126f, -.046f, .003f), e(lx - .012f, .125f, -.040f, .003f), e(lx, .127f, -.032f, .003f));
    }

    /** pieces: 0 the full version, 1 the light one. */
    void build(Gl gl) {
        for (int d = 0; d < 2; d++) {
            fine = d == 0;
            v = new float[STRIDE * 40000];
            n = 0;
            body();
            head();
            bodyN[d] = n / STRIDE;
            for (int h = 0; h < Look.HAIRS; h++) {
                hairAt[d][h] = n / STRIDE;
                hair(h);
                hairN[d][h] = n / STRIDE - hairAt[d][h];
            }
            buf[d] = gl.buffer(v, n, false);
            v = null;
        }
    }

    // ---- Hair --------------------------------------------------------------------------------------------------

    /** How far down the hair reaches at each side: high over the forehead, low on the neck. */
    private static double line(double round, double front, double side, double back) {
        double c = Math.cos(round);
        return c > 0 ? side + (front - side) * Math.pow(c, 1.6) : side + (back - side) * Math.pow(-c, 0.8);
    }

    /** Close-lying hair over the scalp; ruffled by a slow wave. */
    private void scalp(float thick, double front, double side, double back, float ruffle, int waves) {
        slot = HAIR;
        int rows = fine ? 14 : 7, cols = fine ? 40 : 16;
        float[][][] p = new float[rows + 1][cols + 1][];
        for (int i = 0; i <= rows; i++) for (int k = 0; k <= cols; k++) {
            double t = -(2 * Math.PI * (k % cols) / cols - Math.PI), u = i / (double) rows, a = line(t, front, side, back) * u;
            float edge = 1 - smooth(0.80f, 1f, (float) u), rf = ruffle * (float) (Math.sin(t * waves) * 0.6 + Math.sin(t * (waves * 2 + 3) + 1) * 0.4) * smooth(0.1f, 0.4f, (float) u);
            float[] q = skull(a, t, -0.004f + (thick + 0.004f) * (0.15f + 0.85f * edge) + rf * edge);
            p[i][k] = pt(q[0], q[1], q[2], k / (float) cols * 4, (float) u, 0.72f + 0.28f * edge, HEAD, HEAD, 1);
        }
        sheet(p, true);
    }

    /** One lock of hair lying along the head from (down, round), turning by (dd, dr), thickest in the middle. */
    private void lock(double down, double round, double dd, double dr, float base, float lift, float width, float tone) {
        int k = fine ? 6 : 4, seg = fine ? 6 : 4;
        float[][] c = new float[k + 1][];
        for (int i = 0; i <= k; i++) { double u = i / (double) k; c[i] = skull(down + dd * u, round + dr * u, base + lift * (float) Math.sin(Math.PI * Math.min(1, u * 0.85 + 0.12))); }
        float[][][] p = new float[k + 1][seg + 1][];
        for (int i = 0; i <= k; i++) {
            float[] a = c[Math.max(0, i - 1)], b = c[Math.min(k, i + 1)], o = c[i];
            float dx = b[0] - a[0], dy = b[1] - a[1], dz = b[2] - a[2], nx = o[0], ny = (o[1] - HY) * .75f, nz = o[2];
            float l = (float) Math.sqrt(nx * nx + ny * ny + nz * nz) + 1e-9f;
            nx /= l; ny /= l; nz /= l;
            float sx = dy * nz - dz * ny, sy = dz * nx - dx * nz, sz = dx * ny - dy * nx;
            l = (float) Math.sqrt(sx * sx + sy * sy + sz * sz) + 1e-9f;
            sx /= l; sy /= l; sz /= l;
            float u = i / (float) k, w = width * (float) Math.pow(Math.sin(Math.PI * (0.18 + 0.80 * u)), 0.7), t = w * 0.45f;
            if (i == k) w = t = 0.0008f;
            for (int j = 0; j <= seg; j++) {
                double g = -2 * Math.PI * (j % seg) / seg;
                float cs = (float) Math.cos(g) * w, sn = (float) Math.sin(g) * t;
                p[i][j] = pt(o[0] + sx * cs + nx * sn, o[1] + sy * cs + ny * sn, o[2] + sz * cs + nz * sn, j / (float) seg * .5f + tone, u, tone * (sn < 0 ? .55f : 1) * (0.80f + .20f * u), HEAD, HEAD, 1);
            }
        }
        sheet(p, true);
    }

    private void hair(int h) {
        java.util.Random r = new java.util.Random(31 + h);
        slot = HAIR;
        switch (h) {
            case Look.SHORT:
                scalp(0.010f, 0.98, 1.52, 1.98, 0.0015f, 9);
                for (int i = 0; i < (fine ? 64 : 22); i++) {
                    double t = i * 2.399, d = 0.10 + 1.15 * Math.sqrt((i + .5) / (fine ? 64 : 22));
                    double lim = line(t, 0.95, 1.5, 1.95);
                    // Brushed forward and to one side.
                    lock(d * lim / 1.25 * 0.86, t, 0.34 + r.nextFloat() * .12, 0.30 + r.nextFloat() * .2, 0.007f, 0.010f, 0.021f, 0.84f + r.nextFloat() * .16f);
                }
                break;
            case Look.CURLS:
                scalp(0.018f, 0.92, 1.50, 1.98, 0.003f, 11);
                for (int i = 0; i < (fine ? 120 : 34); i++) {
                    double t = i * 2.399, d = Math.sqrt((i + .5) / (fine ? 120 : 34)) * line(t, 0.98, 1.50, 1.95);
                    float[] q = skull(d, t, 0.026f + r.nextFloat() * .012f);
                    float s = (fine ? .0205f : .036f) + r.nextFloat() * .006f;
                    egg(HEAD, q[0], q[1], q[2], s, s * .92f, s, 8, 6, 0.80f + r.nextFloat() * .2f);
                }
                break;
            case Look.BUN:
                scalp(0.009f, 0.98, 1.50, 1.95, 0.0012f, 14);
                for (int i = 0; i < (fine ? 40 : 14); i++) { double t = 2 * Math.PI * (i + .5) / (fine ? 40 : 14), l = line(t, 0.96, 1.46, 1.9); lock(l, t, -l * 0.86, Math.sin(t) * 0.25, 0.006f, 0.006f, 0.019f, 0.86f + r.nextFloat() * .14f); }
                egg(HEAD, 0, HY + .172f, .050f, .050f, .042f, .050f, 16, 10, .95f);
                if (fine) for (int i = 0; i < 9; i++) { double a = i * Math.PI * 2 / 9; stick(HEAD, 6, .9f, e((float) Math.cos(a) * .046f, HY + .150f, .050f + (float) Math.sin(a) * .046f, .008f), e((float) Math.cos(a + .5) * .050f, HY + .175f, .050f + (float) Math.sin(a + .5) * .050f, .013f), e((float) Math.cos(a + 1.1) * .030f, HY + .205f, .050f + (float) Math.sin(a + 1.1) * .030f, .012f), e((float) Math.cos(a + 1.8) * .006f, HY + .212f, .050f + (float) Math.sin(a + 1.8) * .006f, .004f)); }
                slot = EXTRA;
                stick(HEAD, 7, 1, ring(16, 0, HY + .138f, .042f, .036f, .008f));
                break;
            case Look.LONG:
                scalp(0.012f, 0.94, 1.55, 2.0, 0.0015f, 8);
                for (int i = 0; i < (fine ? 46 : 16); i++) {
                    double t = 0.16 + (2 * Math.PI - .32) * (i + .5) / (fine ? 46 : 16), l = line(t, .90, 1.4, 1.7);
                    lock(.10, t, l * 0.92, 0.10 * Math.sin(t), 0.009f, 0.007f, 0.022f, 0.84f + r.nextFloat() * .16f);
                }
                // Falls straight from behind the ears to the shoulders.
                for (int i = 0; i < (fine ? 22 : 9); i++) {
                    double t = Math.PI * (0.44 + 1.12 * i / (fine ? 21 : 8)), l = 1.30;
                    float[] a = skull(l, t, .008f), b = skull(1.70, t, .012f);
                    float s = .016f, k = .94f + r.nextFloat() * .1f, dn = .075f + .02f * r.nextFloat() - .02f * (float) Math.abs(Math.sin(t));
                    stick(HEAD, 6, .84f + r.nextFloat() * .16f, e(a[0], a[1], a[2], s * .8f), e(b[0], b[1], b[2], s * 1.2f), e(b[0] * k, b[1] - .055f, b[2] * k + .004f, s * 1.25f), e(b[0] * k * .97f, b[1] - .055f - dn * .6f, b[2] * .96f + .004f, s), e(b[0] * k * .90f, b[1] - .055f - dn, b[2] * .92f, .001f));
                }
                break;
            case Look.CROP: scalp(0.0045f, 0.98, 1.50, 1.95, 0, 1); break;
            case Look.QUIFF:
                scalp(0.007f, 0.96, 1.50, 1.95, 0.001f, 9);
                for (int i = 0; i < (fine ? 30 : 12); i++) { double t = Math.PI * (0.45 + 1.10 * (i + .5) / (fine ? 30 : 12)); lock(.55 + .3 * (i % 3), t, .55, 0, .005f, .006f, .018f, .85f + r.nextFloat() * .15f); }
                for (int row = 0; row < 3; row++) for (int i = 0; i < (fine ? 9 : 5); i++) {
                    float x = (i / (fine ? 8f : 4f) - .5f) * .135f;
                    float[] a = skull(.98 - row * .26, x * 7, 0);
                    float up = .050f - row * .008f - Math.abs(x) * .25f + r.nextFloat() * .006f, bk = .055f + row * .012f, s = .017f;
                    stick(HEAD, 6, .84f + r.nextFloat() * .16f, e(a[0], a[1] - .004f, a[2] + .004f, s * .7f), e(a[0], a[1] + up * .62f, a[2] - .006f, s * 1.1f), e(a[0] * .96f, a[1] + up, a[2] + bk * .35f, s), e(a[0] * .92f, a[1] + up * .92f, a[2] + bk, s * .7f), e(a[0] * .9f, a[1] + up * .70f, a[2] + bk * 1.3f, .001f));
                }
                break;
            case Look.CAP: scalp(0.009f, 0.98, 1.54, 2.0, 0.001f, 9); for (int i = 0; i < (fine ? 22 : 8); i++) { double t = Math.PI * (.42 + 1.16 * (i + .5) / (fine ? 22 : 8)); lock(1.30, t, .55 * (t > 2 && t < 4.3 ? 1 : .55), 0, .006f, .006f, .017f, .85f + r.nextFloat() * .15f); } cap(); break;
            default:
                scalp(0.010f, 0.94, 1.52, 1.98, 0.0012f, 9);
                for (int i = 0; i < (fine ? 50 : 18); i++) { double t = i * 2.399, d = .15 + .75 * Math.sqrt((i + .5) / (fine ? 50 : 18)); lock(d, t, .42, .22, .007f, .011f, .020f, .84f + r.nextFloat() * .16f); }
                slot = EXTRA;
                band(.0135f, 1.10, 1.16, 1.30, .16);
        }
    }

    private static float[][] ring(int k, float x, float y, float z, float r, float t) {
        float[][] o = new float[k + 1][];
        for (int i = 0; i <= k; i++) { double a = 2 * Math.PI * i / k; o[i] = e(x + (float) Math.cos(a) * r, y, z + (float) Math.sin(a) * r, t); }
        return o;
    }

    /** A strip of cloth round the head. */
    private void band(float out, double front, double side, double back, double wide) {
        int c = fine ? 36 : 16;
        float[][][] p = new float[5][c + 1][];
        for (int i = 0; i < 5; i++) for (int k = 0; k <= c; k++) {
            double t = -(2 * Math.PI * (k % c) / c - Math.PI), l = line(t, front, side, back) + wide * (i < 1 ? -.02 : i > 3 ? 1.02 : (i - 1) / 2.0);
            float[] q = skull(l, t, i == 0 || i == 4 ? out - .008f : out + (i == 2 ? .002f : 0));
            p[i][k] = pt(q[0], q[1], q[2], k / (float) c * 6, i / 4f, i == 0 || i == 4 ? .6f : 1, HEAD, HEAD, 1);
        }
        sheet(p, true);
    }

    /** The mail carrier's cap: soft crown, piped band, shiny peak and a brass horn badge. */
    private void cap() {
        int c = fine ? 40 : 16;
        // Rings from the button on top down to the brow: height, radius, how far forward, how far the top tips.
        float[][] g = {{.205f, .002f, .006f}, {.206f, .060f, .006f}, {.203f, .108f, .006f}, {.192f, .143f, .004f}, {.176f, .154f, .002f}, {.158f, .150f, .002f}, {.138f, .134f, .002f}, {.128f, .127f, .002f}};
        slot = EXTRA;
        crown(g, c, 1);
        slot = TRIM;
        crown(new float[][]{{.131f, .124f, .002f}, {.131f, .1295f, .002f}, {.126f, .1305f, .002f}, {.121f, .1295f, .002f}, {.121f, .124f, .002f}}, c, 1);
        slot = PEAK;
        crown(new float[][]{{.124f, .1255f, .002f}, {.123f, .1275f, .002f}, {.088f, .1265f, .002f}, {.086f, .122f, .002f}}, c, .9f);
        // Peak.
        int w = fine ? 20 : 10, d = 5;
        for (int side = 0; side < 2; side++) {
            float[][][] p = new float[d + 1][w + 1][];
            for (int i = 0; i <= d; i++) for (int k = 0; k <= w; k++) {
                float a = (k / (float) w - .5f) * 2.25f, u = i / (float) d;
                if (side == 1) a = -a;
                float len = .072f * (float) Math.pow(Math.cos(a / 2.25f * Math.PI * .97), .6) * u, rr = .124f + len;
                p[i][k] = pt((float) Math.sin(a) * rr, HY + .094f - .34f * len - 2.2f * len * len - (1 - (float) Math.cos(a)) * .012f - side * (.0035f + (i == d ? -.003f : 0)), .002f - (float) Math.cos(a) * rr * 1.07f, k * .1f, u, side == 1 ? .35f : 1, HEAD, HEAD, 1);
            }
            sheet(p, false);
        }
        slot = METAL;
        egg(HEAD, 0, HY + .133f, -.140f, .017f, .017f, .006f, 12, 8, 1);
        if (fine) { stick(HEAD, 6, 1, ring2(0, HY + .133f, -.147f, .010f)); egg(HEAD, -.098f, HY + .105f, -.090f, .006f, .006f, .006f, 8, 6, 1); egg(HEAD, .098f, HY + .105f, -.090f, .006f, .006f, .006f, 8, 6, 1); }
        else egg(HEAD, 0, HY + .133f, -.146f, .008f, .008f, .004f, 6, 5, 1);
    }

    private static float[][] ring2(float x, float y, float z, float r) {
        float[][] o = new float[13][];
        for (int i = 0; i <= 12; i++) { double a = 2 * Math.PI * i / 12; o[i] = e(x + (float) Math.cos(a) * r, y + (float) Math.sin(a) * r, z, .0028f); }
        return o;
    }

    private void crown(float[][] g, int c, float ao) {
        float[][][] p = new float[g.length][c + 1][];
        for (int i = 0; i < g.length; i++) for (int k = 0; k <= c; k++) {
            double t = -2 * Math.PI * (k % c) / c;
            float x = (float) Math.sin(t) * g[i][1], z = -(float) Math.cos(t) * g[i][1] * 1.07f;
            // The top stands up in front and settles behind, with a few soft dents.
            float rise = g[i][0] > .14f ? -z * .16f * smooth(.14f, .19f, g[i][0]) + .003f * (float) Math.sin(t * 7) * smooth(.14f, .18f, g[i][0]) : 0;
            p[i][k] = pt(x, HY + g[i][0] + rise, z + g[i][2] + .002f, k / (float) c * 6, g[i][0] * 6, ao * (i == g.length - 1 ? .6f : 1), HEAD, HEAD, 1);
        }
        sheet(p, true);
    }

    // ---- Movement ----------------------------------------------------------------------------------------------

    /** Pose values: 0 lift, 1 lean forward, 2 roll sideways, 3 chest lean, 4 chest twist, 5 nod, then per side:
     *  6/7 arm swing, 8/9 arm spread, 10/11 elbow, 12/13 thigh swing, 14/15 thigh spread, 16/17 knee, 18 head turn, 19/20 toes down, 21 chest to the side. */
    public static final int P = 22;
    private final float[][] m = new float[BONES][12];
    public final float[] out = new float[BONES * 12];
    private final float[] g = new float[P];

    private static void copy(float[] a, float[] b) { System.arraycopy(b, 0, a, 0, 12); }

    private static void move(float[] a, float x, float y, float z) {
        for (int r = 0; r < 3; r++) a[r * 4 + 3] += a[r * 4] * x + a[r * 4 + 1] * y + a[r * 4 + 2] * z;
    }

    /** Turns about a local axis: 0 x, 1 y, 2 z. */
    private static void turn(float[] a, int axis, float t) {
        if (t == 0) return;
        int i = (axis + 1) % 3, j = (axis + 2) % 3;
        float c = (float) Math.cos(t), s = (float) Math.sin(t);
        for (int r = 0; r < 3; r++) {
            float p = a[r * 4 + i], q = a[r * 4 + j];
            a[r * 4 + i] = p * c + q * s; a[r * 4 + j] = q * c - p * s;
        }
    }

    /** One leg through a stride, from the foot landing round to landing again: part of the cycle, thigh, knee, toes. */
    private static final float[][] WALK = {{0, .42f, .08f, -.10f}, {.14f, .34f, .30f, .0f}, {.32f, .04f, .12f, -.08f}, {.50f, -.26f, .14f, -.05f}, {.62f, -.14f, .66f, .42f}, {.76f, .36f, .98f, .10f}, {.90f, .48f, .32f, -.05f}, {1, .42f, .08f, -.10f}};
    private static final float[][] SPRINT = {{0, .56f, .38f, -.02f}, {.09f, .36f, .62f, -.10f}, {.18f, -.06f, .46f, .02f}, {.28f, -.50f, .26f, .58f}, {.42f, -.36f, 1.35f, .55f}, {.56f, .28f, 1.98f, .30f}, {.72f, 1.05f, 1.62f, .10f}, {.88f, .92f, .70f, .0f}, {1, .56f, .38f, -.02f}};
    private final float[] legA = new float[3], legB = new float[3];

    /** Smooth values between the keys of a table, for a place in the cycle. */
    private static void leg(float[][] k, float p, float[] o) {
        p -= (float) Math.floor(p);
        int n = k.length - 1, i = 0;
        while (i < n - 1 && p >= k[i + 1][0]) i++;
        float[] a = k[i], b = k[i + 1], z = k[i == 0 ? n - 1 : i - 1], y = k[i == n - 1 ? 1 : i + 2];
        float d = b[0] - a[0], u = (p - a[0]) / d, dz = a[0] - z[0] + (i == 0 ? 1 : 0), dy = y[0] - b[0] + (i == n - 1 ? 1 : 0), u2 = u * u, u3 = u2 * u;
        for (int c = 1; c < 4; c++) {
            float m0 = (b[c] - z[c]) / (d + dz) * d, m1 = (y[c] - a[c]) / (d + dy) * d;
            o[c - 1] = (2 * u3 - 3 * u2 + 1) * a[c] + (u3 - 2 * u2 + u) * m0 + (3 * u2 - 2 * u3) * b[c] + (u3 - u2) * m1;
        }
    }

    /** How far below the hip the lowest part of a foot is. */
    private static float reach(float thigh, float knee, float toes) {
        float shin = thigh - knee, foot = shin + toes * -1;
        return THL * (float) Math.cos(thigh) + SHL * (float) Math.cos(shin) + Math.max(0.17f * (float) Math.sin(-foot), 0.08f * (float) Math.sin(foot)) + 0.03f;
    }

    private static float ease(float a, float b, float x) { float t = Math.max(0, Math.min(1, (x - a) / (b - a))); return t * t * (3 - 2 * t); }

    /** Works out what a player's body should be doing and eases the remembered pose towards it. */
    public void pose(Man k, float[] pose, float time, float dt, int seed, boolean cheer, boolean sad, boolean bored) {
        java.util.Arrays.fill(g, 0);
        float sp = (float) Math.sqrt(k.vx * k.vx + k.vz * k.vz), fx = (float) Math.sin(k.face), fz = -(float) Math.cos(k.face), rate = 17;
        // Speed ahead and to the right of where the body faces.
        float ahead = k.vx * fx + k.vz * fz, across = -k.vx * fz + k.vz * fx, br = (float) Math.sin(time * 1.9f + seed * 1.7f);
        float run = ease(1.7f, 5.2f, sp), go = ease(0.15f, 1.0f, sp), still = 1 - go, dir = ahead < -0.4f ? -1 : 1, along = sp > 0.1f ? Math.min(1, Math.abs(ahead) / sp) : 1;
        along = along * along;
        float lift = 0;
        float[] low = legA, high = legB;
        for (int s = 0; s < 2; s++) {
            float ph = k.stride * dir + s * 0.5f + seed * 0.13f;
            leg(WALK, ph, low); leg(SPRINT, ph, high);
            float amp = go * (0.25f + 0.75f * along), size = 0.62f + 0.38f * ease(3f, 7f, sp);
            float th = low[0] + (high[0] * size - low[0]) * run, kn = low[1] + (high[1] * (0.35f + 0.65f * size) - low[1]) * run, to = low[2] + (high[2] * size - low[2]) * run;
            g[12 + s] = th * amp * (dir < 0 ? 0.7f : 1) + still * 0.05f; g[16 + s] = kn * (go * (0.55f + 0.45f * along)) + still * 0.12f; g[19 + s] = to * amp;
            // Sideways steps open and close the legs.
            float c = (float) Math.cos(ph * 2 * Math.PI), d = s == 0 ? -1 : 1;
            g[14 + s] = 0.05f + 0.05f * still + go * (1 - along) * (0.20f + 0.24f * c * Math.signum(across) * d);
            // Arms answer the opposite leg.
            float sw = (float) Math.sin(ph * 2 * Math.PI + 0.5f);
            g[6 + s] = -go * along * (0.34f + 0.52f * run * size) * (float) Math.cos(ph * 2 * Math.PI - 0.35f) - 0.06f * run;
            g[8 + s] = 0.13f + 0.10f * run + go * (1 - along) * 0.25f; g[10 + s] = 0.22f + 0.18f * go + run * (1.05f + 0.35f * sw);
        }
        float w = (float) Math.cos((k.stride * dir + seed * 0.13f) * 2 * Math.PI);
        g[4] = w * (0.10f * go + 0.12f * run) * along; g[18] = -g[4] * 0.5f; g[21] = (float) Math.sin((k.stride + seed * 0.13f) * 2 * Math.PI) * 0.035f * go;
        // Leaning into a start, back against a stop, and over into a turn.
        float push = k.ax * fx + k.az * fz, turn = -k.ax * fz + k.az * fx;
        g[1] = 0.02f * go + 0.09f * run * dir + Math.max(-0.20f, Math.min(0.28f, push * 0.022f)); g[2] = -Math.max(-0.22f, Math.min(0.22f, turn * 0.020f));
        g[3] = 0.05f + 0.05f * run + br * 0.010f * still; g[5] = -0.04f - 0.10f * run - g[1] * 0.5f;
        g[2] += still * 0.03f * (float) Math.sin(time * 0.5f + seed * 2.1f);
        if (k.keeper && k.act != Man.CATCH && k.act != Man.DIVE) {
            // On the toes: knees bent, hands out in front.
            float q = 1 - 0.6f * run;
            for (int s = 0; s < 2; s++) { g[12 + s] = g[12 + s] * (0.4f + 0.6f * go) + 0.55f * q; g[16 + s] = Math.max(g[16 + s], 0.88f * q); g[14 + s] += 0.17f * q; g[6 + s] = 0.40f; g[8 + s] = 0.42f; g[10 + s] = 0.85f; }
            g[1] += 0.10f * q; g[3] = 0.24f; g[5] = -0.26f;
        }
        if (k.wall) { g[6] = g[7] = 0.38f; g[8] = g[9] = -0.16f; g[10] = g[11] = 0.75f; g[14] = g[15] = 0.02f; }
        if (bored) {
            // One foot on the ball, one hand on the hip, looking about.
            g[6] = -0.30f; g[8] = 0.62f; g[10] = 1.55f; g[7] = 0.10f + 0.03f * br; g[9] = 0.16f; g[11] = 0.30f;
            g[13] = 1.12f; g[15] = 0.10f; g[17] = 1.18f; g[12] = -0.03f; g[14] = 0.07f; g[16] = 0.03f; g[2] = 0.035f; g[3] = 0.03f + br * 0.012f; g[1] = -0.02f;
            g[18] = -0.16f + 0.22f * (float) Math.sin(time * 0.4f + seed); g[5] = -0.05f;
        }
        float t = k.actT;
        boolean loose = false;
        if (k.act == Man.KICK && t < 0.72f) {
            // Plant the left foot, draw the right one back, whip it through with the opposite arm thrown out, and let it carry on.
            float hit = 0.217f, e = 1 - ease(0.46f, 0.72f, t), power = 0.62f + 0.42f * Math.min(1, k.actX), back = ease(0, 0.12f, t) * (1 - ease(0.13f, hit, t)), on = ease(0.15f, hit + 0.10f, t);
            g[13] = lerp(g[13], (0.10f - 0.80f * back + (0.32f + 1.05f * (power - 0.3f)) * on - 0.10f) , e); g[17] = lerp(g[17], 0.12f + 1.55f * back * power + 0.42f * (1 - on) * ease(0.1f, 0.17f, t), e); g[20] = lerp(g[20], 0.45f * e, e);
            g[12] = lerp(g[12], 0.34f - 0.52f * ease(0.05f, 0.40f, t), e); g[16] = lerp(g[16], 0.42f - 0.22f * on, e); g[19] = lerp(g[19], 0.30f * on, e); g[15] = 0.10f; g[14] = 0.06f;
            g[4] = (-0.42f * back + 0.36f * on) * power * e; g[3] = lerp(g[3], 0.02f - 0.14f * back + 0.20f * on, e); g[1] = lerp(g[1], 0.10f * back - 0.10f * on, e); g[2] = 0.13f * e; g[5] = -0.30f * e * (1 - on * 0.6f);
            g[6] = lerp(g[6], -0.35f * back + 0.85f * on, e); g[8] = lerp(g[8], 0.95f * back + 0.60f, e); g[7] = lerp(g[7], 0.45f * back - 0.75f * on, e); g[9] = lerp(g[9], 0.55f, e); g[10] = lerp(g[10], 0.35f, e); g[11] = lerp(g[11], 0.45f, e);
            rate = 48;
        } else if (k.act == Man.HEAD && t < 0.62f) {
            // Up off one foot, arched, then the forehead through the ball.
            float up = (float) Math.sin(Math.min(1, t / 0.46f) * Math.PI), back = ease(0, 0.18f, t) * (1 - ease(0.20f, 0.27f, t)), on = ease(0.20f, 0.28f, t) * (1 - ease(0.36f, 0.6f, t));
            lift = 0.30f * Math.max(0, up); g[3] = -0.22f * back + 0.36f * on; g[1] = -0.10f * back + 0.14f * on; g[5] = 0.12f * back + 0.42f * on;
            g[6] = g[7] = 0.75f * back - 0.25f * on + 0.1f; g[8] = g[9] = 0.70f; g[10] = g[11] = 1.0f; g[12] = 0.35f - 0.5f * back; g[13] = -0.25f; g[16] = 0.9f; g[17] = 1.15f; g[19] = g[20] = 0.5f; rate = 30; loose = true;
        } else if (k.act == Man.TRAP && t < 0.42f) {
            float e = ease(0, 0.12f, t) * (1 - ease(0.24f, 0.42f, t)), h = Math.min(1, k.actX / 0.9f);
            g[13] = lerp(g[13], 0.34f + 0.95f * h, e); g[17] = lerp(g[17], 0.30f + 1.0f * h, e); g[15] = lerp(g[15], 0.16f, e); g[20] = lerp(g[20], -0.25f, e); g[3] = lerp(g[3], 0.12f - 0.22f * h, e);
            g[8] = lerp(g[8], 0.65f, e); g[9] = lerp(g[9], 0.55f, e); g[16] = lerp(g[16], 0.35f, e); g[5] = -0.35f * e; rate = 30;
        } else if (k.act == Man.BLOCK && t < 0.6f) {
            float e = ease(0, 0.10f, t) * (1 - ease(0.35f, 0.6f, t));
            g[13] = lerp(g[13], 0.55f, e); g[17] = lerp(g[17], 0.25f, e); g[15] = lerp(g[15], 0.42f, e); g[12] = lerp(g[12], -0.05f, e); g[16] = lerp(g[16], 0.65f, e); g[14] = lerp(g[14], 0.22f, e); g[6] = lerp(g[6], -0.5f, e); g[7] = lerp(g[7], -0.5f, e); g[8] = lerp(g[8], 0.25f, e); g[9] = lerp(g[9], 0.25f, e); rate = 30;
        } else if (k.act == Man.DIVE) {
            // The hips are placed by the leap itself; here only what the limbs do. The leg nearer the ball tucks, the far one drives.
            float face = Math.cos(k.face) >= 0 ? 1 : -1, side = k.actX * face, r = Math.min(1, k.roll / 1.3f), down = k.hip < -0.62f ? 1 : 0;
            int nearLeg = side > 0 ? 1 : 0, farLeg = 1 - nearLeg;
            g[2] = -side * k.roll; g[1] = 0.10f * (1 - r); g[3] = 0.18f * (1 - r) - 0.05f * r; g[21] = -side * 0.16f * r * (1 - down); g[5] = -0.2f;
            g[12 + nearLeg] = lerp(0.85f, 0.70f, r); g[16 + nearLeg] = lerp(1.15f, 1.25f, r); g[14 + nearLeg] = 0.20f;
            g[12 + farLeg] = lerp(0.45f, -0.12f, r); g[16 + farLeg] = lerp(0.95f, 0.16f, r) + 0.35f * down; g[14 + farLeg] = 0.12f + (0.20f - 0.34f * down) * r; g[19] = g[20] = 0.55f * r;
            g[6] = g[7] = 0.45f; g[8] = g[9] = 0.45f + 2.1f * r; g[10] = g[11] = 0.55f * (1 - r) + 0.12f;
            rate = 26;
        } else if (k.act == Man.CATCH && t < 1.9f) {
            float h = Math.min(1, k.actY / 1.6f), c = 1 - h;
            g[6] = g[7] = 0.7f + 1.3f * h; g[8] = g[9] = 0.05f; g[10] = g[11] = 0.55f; g[3] = 0.12f + 0.45f * c; g[1] = 0.22f * c; g[5] = -0.1f; g[12] = g[13] = 0.25f + 0.85f * c; g[16] = g[17] = 0.40f + 1.35f * c; g[14] = g[15] = 0.10f; rate = 18;
        } else if (k.act == Man.SLIDE && t < 1.1f) {
            float d = ease(0, 0.16f, t) * (1 - ease(0.62f, 1.1f, t));
            lift = -0.66f * d; g[1] = lerp(g[1], -0.80f, d); g[3] = lerp(g[3], 0.45f, d); g[5] = lerp(g[5], 0.25f, d); g[13] = lerp(g[13], 0.72f, d); g[17] = lerp(g[17], 0.10f, d); g[12] = lerp(g[12], 1.0f, d); g[16] = lerp(g[16], 1.75f, d); g[14] = lerp(g[14], 0.35f, d);
            g[6] = lerp(g[6], -0.85f, d); g[7] = lerp(g[7], -0.55f, d); g[8] = lerp(g[8], 0.55f, d); g[9] = lerp(g[9], 0.85f, d); rate = 26; loose = d > 0.02f;
        } else if (cheer) {
            float b = Math.abs((float) Math.sin(time * 5.2f + seed));
            int style = seed % 3;
            if (style == 0) { g[6] = g[7] = 2.55f; g[8] = g[9] = -0.62f + 0.12f * b; g[10] = 0.80f - 0.30f * b; g[11] = 0.55f + 0.30f * b; }
            else if (style == 1) { g[7] = 2.5f + 0.4f * b; g[9] = 0.2f; g[11] = 0.5f; g[6] = 0.2f; g[8] = 0.3f; g[10] = 1.2f; }
            else { g[6] = 0.75f + 0.25f * b; g[7] = 0.75f + 0.25f * b; g[8] = g[9] = 0.38f; g[10] = g[11] = 1.95f - 0.35f * b; g[2] = 0.12f * (float) Math.sin(time * 4 + seed); }
            if (sp < 1) { lift = 0.16f * b; g[16] = g[17] = 0.5f * (1 - b) + 0.1f; g[12] = g[13] = 0.25f * (1 - b); g[19] = g[20] = 0.5f * b; }
            g[5] = -0.2f; rate = 13;
        } else if (sad) {
            g[3] = 0.16f; g[5] = 0.42f; g[6] = g[7] = -0.22f; g[8] = g[9] = 0.52f; g[10] = g[11] = 1.5f; rate = 7;
        }
        float e = 1 - (float) Math.exp(-rate * dt);
        for (int i = 1; i < P; i++) pose[i] += (g[i] - pose[i]) * e;
        if (k.act == Man.DIVE) { pose[2] = g[2]; pose[0] = k.hip / SCALE; return; }
        // The hips ride on whichever leg is holding the body up; a runner is off the ground for a moment between steps.
        float stand = HIP + 0.05f, a = reach(pose[12] + pose[1], pose[16], pose[19]), b = reach(pose[13] + pose[1], pose[17], pose[20]), up = Math.max(a, b) - stand;
        if (k.act == Man.KICK && t < 0.6f) up = a - stand;
        if (loose) up = lift > 0 ? lift : lerp(up, lift, Math.min(1, -lift / 0.4f));
        else {
            float p = (k.stride + seed * 0.13f) * 2, q = p - (float) Math.floor(p);
            up += lift + run * 0.045f * Math.max(0, (float) Math.sin((q - 0.56f) / 0.44f * Math.PI)) * (q > 0.56f ? 1 : 0);
            if (k.hip != 0) up = Math.max(k.hip > 0 ? up + k.hip : up, -0.6f);
        }
        pose[0] += (up - pose[0]) * (1 - (float) Math.exp(-34 * dt));
    }

    private static float lerp(float a, float b, float t) { return a + (b - a) * t; }

    /** Turns a pose into the matrices the shader needs. */
    public void bones(float[] q, float x, float y, float z, float face, float scale) { bones(q, x, y, z, face, scale, null); }

    /** The same, with the hands of somebody reaching for a point put where they should be. */
    public void bones(float[] q, float x, float y, float z, float face, float scale, Man k) {
        float[] a = m[PELVIS];
        java.util.Arrays.fill(a, 0);
        a[0] = a[5] = a[10] = scale; a[3] = x; a[7] = y; a[11] = z;
        turn(a, 1, -face);
        move(a, 0, HIP + 0.05f + q[0], 0);
        turn(a, 2, q[2]);
        turn(a, 0, -q[1]);
        float[] c = m[CHEST];
        copy(c, a);
        move(c, 0, 0.10f, 0);
        turn(c, 2, q[21]); turn(c, 0, -q[3]); turn(c, 1, q[4]);
        float[] h = m[HEAD];
        copy(h, c);
        move(h, 0, NECK, 0);
        turn(h, 1, -q[4] * 0.8f + q[18]); turn(h, 0, -q[5]);
        for (int s = 0; s < 2; s++) {
            int d = s == 0 ? -1 : 1;
            float[] u = m[UARM + s], l = m[LARM + s];
            copy(u, c);
            move(u, d * SHX, SHOULDER, 0);
            turn(u, 2, d * q[8 + s]); turn(u, 0, q[6 + s]);
            copy(l, u);
            move(l, 0, -UAL, 0);
            turn(l, 0, q[10 + s]);
            if (k != null && k.hand > 0.02f) reach(c, u, l, d, k, scale);
            u = m[THIGH + s]; l = m[SHIN + s];
            copy(u, a);
            move(u, d * HIPX, 0, 0);
            turn(u, 2, d * q[14 + s]); turn(u, 0, q[12 + s]);
            copy(l, u);
            move(l, 0, -THL, 0);
            turn(l, 0, -q[16 + s]);
            float[] f = m[FOOT + s];
            copy(f, l);
            move(f, 0, -SHL, 0);
            turn(f, 0, Math.max(-0.75f, Math.min(0.95f, q[16 + s] - q[12 + s] - q[1] - q[19 + s] * 1.0f)));
        }
        for (int b = 0; b < BONES; b++) {
            float[] t = m[b], j = BIND[b];
            for (int r = 0; r < 12; r += 4) { out[b * 12 + r] = t[r]; out[b * 12 + r + 1] = t[r + 1]; out[b * 12 + r + 2] = t[r + 2]; out[b * 12 + r + 3] = t[r + 3] - t[r] * j[0] - t[r + 1] * j[1] - t[r + 2] * j[2]; }
        }
    }

    private static final float FAL = 0.30f;
    private final float[] hd = new float[3], el = new float[3];

    /** Bends an arm so that its hand meets a point in the world: chest, upper arm, lower arm, side, and how firmly. */
    private void reach(float[] c, float[] u, float[] l, int d, Man k, float scale) {
        float w = Math.min(1, k.hand), sx = u[3], sy = u[7], sz = u[11], ua = UAL * scale, fa = FAL * scale, len = 0;
        float side = d * 0.075f;
        float[] t = {k.handX + c[0] / scale * side, k.handY + c[4] / scale * side, k.handZ + c[8] / scale * side};
        for (int i = 0; i < 3; i++) {
            // Where the hand is now, then part of the way to where it is wanted.
            hd[i] = l[i * 4 + 3] - l[i * 4 + 1] * FAL;
            hd[i] += (t[i] - hd[i]) * w - (i == 0 ? sx : i == 1 ? sy : sz);
            len += hd[i] * hd[i];
        }
        len = (float) Math.sqrt(len) + 1e-6f;
        for (int i = 0; i < 3; i++) hd[i] /= len;
        len = Math.min(len, (ua + fa) * 0.995f);
        float a = (ua * ua + len * len - fa * fa) / (2 * len), h = (float) Math.sqrt(Math.max(0, ua * ua - a * a)), dot = 0, n = 0;
        // Elbows point out and down from the body.
        for (int i = 0; i < 3; i++) { el[i] = c[i * 4] * d * 0.8f - c[i * 4 + 1] * 0.6f + c[i * 4 + 2] * 0.3f; dot += el[i] * hd[i]; }
        for (int i = 0; i < 3; i++) { el[i] -= hd[i] * dot; n += el[i] * el[i]; }
        n = (float) Math.sqrt(n) + 1e-6f;
        for (int i = 0; i < 3; i++) el[i] = hd[i] * a + el[i] / n * h;
        point(u, el[0], el[1], el[2], c, scale);
        l[3] = sx + el[0]; l[7] = sy + el[1]; l[11] = sz + el[2];
        point(l, hd[0] * len - el[0], hd[1] * len - el[1], hd[2] * len - el[2], c, scale);
    }

    /** Turns a limb so that it hangs along a direction, keeping its front towards the front of the chest. */
    private static void point(float[] m, float x, float y, float z, float[] c, float scale) {
        float l = -(float) Math.sqrt(x * x + y * y + z * z) - 1e-6f;
        x /= l; y /= l; z /= l;
        float fx = c[2], fy = c[6], fz = c[10], q = fx * x + fy * y + fz * z;
        if (Math.abs(q) > 0.93f * scale) { fx = -c[1]; fy = -c[5]; fz = -c[9]; q = fx * x + fy * y + fz * z; }
        fx -= x * q; fy -= y * q; fz -= z * q;
        l = (float) Math.sqrt(fx * fx + fy * fy + fz * fz) + 1e-6f;
        fx /= l; fy /= l; fz /= l;
        float rx = y * fz - z * fy, ry = z * fx - x * fz, rz = x * fy - y * fx;
        m[0] = rx * scale; m[4] = ry * scale; m[8] = rz * scale; m[1] = x * scale; m[5] = y * scale; m[9] = z * scale; m[2] = fx * scale; m[6] = fy * scale; m[10] = fz * scale;
    }
}
