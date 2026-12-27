package ashore.gfx;

/** One person's bones: takes a pose, a place and a heading, keeps joints within what a body can do, and lets cloth swing after. */
public final class Rig {
    public final People.Shape shape;
    /** Bones as three rows of four, for the graphics. */
    public final float[] bones = new float[People.N * 12];
    /** Where each joint is in the world. */
    public final float[] at = new float[People.N * 3];
    public float x, y, z, yaw, lean, tilt;
    public final float[][] R = new float[People.N][9]; private final float[] J;
    private final float[] restA = new float[36], flap = new float[10], flapV = new float[10];
    private float px, py, pz, vx, vy, vz; private boolean first = true;
    /** Hands or feet held at a place in the world: weight, then x, y, z. Order: hand at plus x, the other hand, foot at plus x, the other foot. */
    public final float[] hold = new float[16];
    public float legs, drag;
    private final float[] h1 = new float[3], h2 = new float[3], h3 = new float[3], h4 = new float[3], ax = new float[3], m1 = new float[9], m2 = new float[9], base = new float[9];
    private final float[][] rest = new float[14][9];

    public Rig(People.Shape s) {
        shape = s; J = s.joint; legs = J[People.THIGH_L * 3 + 1] - J[People.FOOT_L * 3 + 1];
        // how each limb stands in the plain body: along itself, and the axis it bends about
        for (int k = 0; k < 2; k++) {
            int a = k == 0 ? People.ARM_L : People.ARM_R, l = k == 0 ? People.THIGH_L : People.THIGH_R;
            sub(a + 1, a, h1); sub(a + 2, a + 1, h2); V.cross(h1, 0, h2, 0, ax, 0); V.unit(ax, 0); frame(h1, ax, rest[k * 7]); frame(h2, ax, rest[k * 7 + 1]); sub(a + 3, a + 2, h3); frame(h3, ax, rest[k * 7 + 2]);
            sub(l + 1, l, h1); sub(l + 2, l + 1, h2); h3[0] = 0; h3[1] = 0; h3[2] = 1; V.cross(h1, 0, h3, 0, ax, 0); V.unit(ax, 0); frame(h1, ax, rest[k * 7 + 3]); V.cross(h2, 0, h3, 0, ax, 0); V.unit(ax, 0); frame(h2, ax, rest[k * 7 + 4]); h3[0] = 0; h3[1] = -.42f; h3[2] = .9f; V.unit(h3, 0); h4[0] = -1; h4[1] = 0; h4[2] = 0; frame(h3, h4, rest[k * 7 + 5]);
        }
    }
    private void sub(int a, int b, float[] o) { for (int i = 0; i < 3; i++) o[i] = J[a * 3 + i] - J[b * 3 + i]; V.unit(o, 0); }
    /** Columns: along, across, and the hinge; written so that rows are x, y, z. */
    private static void frame(float[] a, float[] hinge, float[] o) {
        float d = V.dot(a, 0, hinge, 0); float x = hinge[0] - a[0] * d, y = hinge[1] - a[1] * d, z = hinge[2] - a[2] * d, l = V.len(x, y, z); if (l < 1e-5f) { x = a[1]; y = -a[0]; z = 0; l = Math.max(1e-5f, V.len(x, y, z)); } x /= l; y /= l; z /= l;
        o[0] = a[0]; o[3] = a[1]; o[6] = a[2]; o[2] = x; o[5] = y; o[8] = z; o[1] = y * a[2] - z * a[1]; o[4] = z * a[0] - x * a[2]; o[7] = x * a[1] - y * a[0];
    }
    /** m = now * then turned back */
    private void from(float[] now, float[] then, float[] o) { for (int i = 0; i < 3; i++) for (int j = 0; j < 3; j++) m2[i * 3 + j] = now[i * 3] * then[j * 3] + now[i * 3 + 1] * then[j * 3 + 1] + now[i * 3 + 2] * then[j * 3 + 2]; System.arraycopy(m2, 0, o, 0, 9); }

    private void place(int b, int parent) { float[] r = R[parent]; float dx = J[b * 3] - J[parent * 3], dy = J[b * 3 + 1] - J[parent * 3 + 1], dz = J[b * 3 + 2] - J[parent * 3 + 2]; V.app(r, dx, dy, dz, h4, 0); for (int i = 0; i < 3; i++) at[b * 3 + i] = at[parent * 3 + i] + h4[i]; }
    private void half(float[] a, float[] b, float t, float[] o) { float[] q = new float[4], p = new float[4]; V.toQuat(a, q, 0); V.toQuat(b, p, 0); float d = q[0] * p[0] + q[1] * p[1] + q[2] * p[2] + q[3] * p[3], s = d < 0 ? -1 : 1; for (int i = 0; i < 4; i++) q[i] += (p[i] * s - q[i]) * t; V.fromQuat(q, 0, o); }

    /** Works out all bones. dt lets coat and scarf swing. */
    public void solve(Pose p, float dt) {
        float[] v = p.v; float[] w = V.euler(yaw, lean, tilt);
        V.fromQuat(v, 3, m1); V.mul3(w, m1, R[0]); V.fromQuat(v, 7, m1); float[] ch = R[People.CHEST]; V.mul3(w, m1, ch); V.fromQuat(v, 11, m1); V.mul3(w, m1, base);
        // the head stays within what a neck allows
        float c = 0; for (int i = 0; i < 3; i++) c += base[i * 3 + 2] * ch[i * 3 + 2]; if (c < .35f) half(ch, base, .5f, base); System.arraycopy(base, 0, R[People.HEAD], 0, 9);
        half(R[0], ch, .5f, R[People.SPINE]); half(ch, base, .5f, R[People.NECK]); System.arraycopy(ch, 0, R[People.CLAV_L], 0, 9); System.arraycopy(ch, 0, R[People.CLAV_R], 0, 9);
        V.app(w, v[0] * legs, 0, v[2] * legs, h1, 0); at[0] = x + h1[0]; at[1] = y + (J[1] + v[1] * legs) * 1 + h1[1]; at[2] = z + h1[2];
        if (lean != 0 || tilt != 0) { V.app(w, v[0] * legs, J[1] + v[1] * legs, v[2] * legs, h1, 0); at[0] = x + h1[0]; at[1] = y + h1[1]; at[2] = z + h1[2]; }
        place(People.SPINE, 0); place(People.CHEST, People.SPINE); place(People.NECK, People.CHEST); place(People.HEAD, People.NECK); place(People.CLAV_L, People.CHEST); place(People.CLAV_R, People.CHEST);
        for (int s = 0; s < 2; s++) {
            int a = s == 0 ? People.ARM_L : People.ARM_R, cl = a - 1, o = 15 + s * 9;
            // the shoulder comes up when the arm goes above it
            V.app(w, v[o], v[o + 1], v[o + 2], h1, 0); V.unit(h1, 0); float up = V.clamp((h1[1] + .1f) * .5f, 0, .42f); if (up > 0) { float[] z1 = V.euler(0, 0, s == 0 ? -up : up); V.mul3(ch, z1, R[cl]); } place(a, cl);
            V.app(w, v[o + 3], v[o + 4], v[o + 5], h2, 0); V.unit(h2, 0); V.app(w, v[o + 6], v[o + 7], v[o + 8], h3, 0); limb(a, s * 7, 0, s, h1, h2, h3, false);
            float g = s == 0 ? p.gripL : p.gripR; int hd = a + 2; System.arraycopy(R[a + 1], 0, R[hd], 0, 9); place(hd, a + 1); place(hd + 1, hd);
            // fingers curl about the way the hand is broad
            V.app(R[hd], J[(hd + 1) * 3] - J[hd * 3], J[(hd + 1) * 3 + 1] - J[hd * 3 + 1], J[(hd + 1) * 3 + 2] - J[hd * 3 + 2], h1, 0); V.unit(h1, 0); V.app(R[hd], s == 0 ? -.75f : .75f, .15f, .6f, h2, 0); axis(h2, (s == 0 ? -1 : 1) * g * 1.5f, m1); V.mul3(m1, R[hd], R[hd + 1]);
        }
        for (int s = 0; s < 2; s++) {
            int l = s == 0 ? People.THIGH_L : People.THIGH_R, o = 33 + s * 12; place(l, 0); V.app(w, v[o], v[o + 1], v[o + 2], h1, 0); V.unit(h1, 0); V.app(w, v[o + 3], v[o + 4], v[o + 5], h2, 0); V.unit(h2, 0); V.app(w, v[o + 6], v[o + 7], v[o + 8], h3, 0); limb(l, s * 7 + 3, 1, s, h1, h2, h3, true);
            V.app(w, v[o + 9], v[o + 10], v[o + 11], h1, 0); V.unit(h1, 0); place(l + 2, l + 1); float[] f = R[l + 2]; h2[0] = -h1[2]; h2[1] = 0; h2[2] = h1[0]; float hl = V.hyp(h2[0], h2[2]); if (hl < .15f) { V.app(w, -1, 0, 0, h2, 0); } frame(h1, h2, m1); from(m1, rest[s * 7 + 5], f);
        }
        cloth(dt, w);
        for (int b = 0; b < People.N; b++) { float[] r = R[b]; float jx = J[b * 3], jy = J[b * 3 + 1], jz = J[b * 3 + 2]; for (int i = 0; i < 3; i++) { int k = b * 12 + i * 4; bones[k] = r[i * 3]; bones[k + 1] = r[i * 3 + 1]; bones[k + 2] = r[i * 3 + 2]; bones[k + 3] = at[b * 3 + i] - (r[i * 3] * jx + r[i * 3 + 1] * jy + r[i * 3 + 2] * jz); } }
    }
    private void axis(float[] a, float an, float[] o) { float l = V.len(a[0], a[1], a[2]), x = a[0] / l, y = a[1] / l, z = a[2] / l, c = V.cos(an), s = V.sin(an), t = 1 - c; o[0] = t * x * x + c; o[1] = t * x * y - s * z; o[2] = t * x * z + s * y; o[3] = t * x * y + s * z; o[4] = t * y * y + c; o[5] = t * y * z - s * x; o[6] = t * x * z - s * y; o[7] = t * y * z + s * x; o[8] = t * z * z + c; }

    /** Two long bones and a hinge. If the end is held somewhere, the bones reach for it; the hinge never opens the wrong way. */
    private void limb(int a, int r, int kind, int side, float[] u, float[] f, float[] bend, boolean leg) {
        int hk = (kind * 2 + side) * 4; float w = hold[hk]; float la = dist(a, a + 1), lb = dist(a + 1, a + 2);
        if (w > 0) {
            float tx = hold[hk + 1] - at[a * 3], ty = hold[hk + 2] - at[a * 3 + 1], tz = hold[hk + 3] - at[a * 3 + 2], d = V.len(tx, ty, tz); if (d < 1e-4f) d = 1e-4f; float dd = V.clamp(d, Math.abs(la - lb) + .03f, (la + lb) * .998f); tx /= d; ty /= d; tz /= d;
            float ca = V.clamp((la * la + dd * dd - lb * lb) / (2 * la * dd), -1, 1), sa = (float) Math.sqrt(1 - ca * ca), g = bend[0] * tx + bend[1] * ty + bend[2] * tz, bx = bend[0] - tx * g, by = bend[1] - ty * g, bz = bend[2] - tz * g, bl = V.len(bx, by, bz); if (bl < 1e-3f) { bx = 0; by = -1; bz = 0; bl = 1; } float sg = leg ? 1 : -1; bx = bx / bl * sg; by = by / bl * sg; bz = bz / bl * sg;
            float ux = tx * ca + bx * sa, uy = ty * ca + by * sa, uz = tz * ca + bz * sa, fx = tx * dd - ux * la, fy = ty * dd - uy * la, fz = tz * dd - uz * la, fl = V.len(fx, fy, fz);
            u[0] += (ux - u[0]) * w; u[1] += (uy - u[1]) * w; u[2] += (uz - u[2]) * w; V.unit(u, 0); f[0] += (fx / fl - f[0]) * w; f[1] += (fy / fl - f[1]) * w; f[2] += (fz / fl - f[2]) * w; V.unit(f, 0);
        }
        // arms fold towards the bend side, legs away from it
        V.cross(u, 0, f, 0, ax, 0); float s = V.len(ax[0], ax[1], ax[2]); float[] n = {0, 0, 0}; V.cross(u, 0, bend, 0, n, 0); if (leg) { n[0] = -n[0]; n[1] = -n[1]; n[2] = -n[2]; } V.unit(n, 0); float side2 = ax[0] * n[0] + ax[1] * n[1] + ax[2] * n[2];
        if (side2 < -.02f && w <= 0) { float g = side2; for (int i = 0; i < 3; i++) f[i] += u[i] * .02f; if (s > .12f && g < -.12f) { for (int i = 0; i < 3; i++) f[i] = u[i] * .995f + f[i] * .005f; V.unit(f, 0); } }
        float t = V.clamp((s - .1f) / .3f, 0, 1); if (side2 < 0 && w <= 0) t = 0; float[] hinge = new float[3]; for (int i = 0; i < 3; i++) hinge[i] = n[i] * (1 - t) + (s > 1e-4f ? ax[i] / s : 0) * t; V.unit(hinge, 0); if (leg) { for (int i = 0; i < 3; i++) hinge[i] = -hinge[i]; }
        frame(u, hinge, m1); from(m1, rest[r], R[a]); place(a + 1, a); frame(f, hinge, m1); from(m1, rest[r + 1], R[a + 1]); place(a + 2, a + 1);
    }
    private float dist(int a, int b) { return V.len(J[a * 3] - J[b * 3], J[a * 3 + 1] - J[b * 3 + 1], J[a * 3 + 2] - J[b * 3 + 2]); }

    private void cloth(float dt, float[] w) {
        float nx = at[0], ny = at[1], nz = at[2]; if (first || V.len(nx - px, ny - py, nz - pz) > 2) { px = nx; py = ny; pz = nz; vx = vy = vz = 0; first = false; }
        float d = Math.max(dt, 1e-3f), k = 1 - (float) Math.exp(-10 * d); vx += ((nx - px) / d - vx) * k; vy += ((ny - py) / d - vy) * k; vz += ((nz - pz) / d - vz) * k; px = nx; py = ny; pz = nz;
        float cy = V.cos(yaw), sy = V.sin(yaw), f = vx * sy + vz * cy, side = vx * cy - vz * sy;
        for (int i = 0; i < 5; i++) {
            int b = People.FLAP + i, l = i % 2 == 0 ? People.THIGH_L : People.THIGH_R; float pitch, roll; if (i < 4) { place(b, 0); } else place(b, People.CHEST);
            if (i < 4) {
                float[] r = R[l]; float tx = 0, ty = 0, tz = 0; int th = l * 3, kn = (l + 1) * 3; tx = at[kn] - at[th]; ty = at[kn + 1] - at[th + 1]; tz = at[kn + 2] - at[th + 2]; float fw = tx * sy + tz * cy, an = (float) Math.atan2(fw, Math.max(.05f, -ty)), out = (float) Math.atan2(tx * cy - tz * sy, Math.max(.2f, -ty));
                boolean front = i < 2; pitch = front ? Math.max(-f * .05f, an + .10f) : Math.min(-f * .07f - .14f, an - .18f - .35f * Math.abs(out)); pitch = V.clamp(pitch + (front ? V.clamp(-vy * .05f, -.1f, .6f) : -V.clamp(-vy * .07f, -.1f, .9f)), -1.6f, 1.9f); roll = (i % 2 == 0 ? Math.max(out, .05f) : Math.min(out, -.05f)) - V.clamp(side * .04f, -.3f, .3f) + (i % 2 == 0 ? 1 : -1) * V.clamp(-vy * .05f, 0, .5f);
            } else { pitch = V.clamp(-f * .22f - .05f + vy * .12f * (vy < 0 ? 1 : .3f), -1.9f, .1f); roll = V.clamp(-side * .15f, -.8f, .8f) + .12f * V.sin(nx + nz * 2); }
            float st = i < 4 ? 190 : 60, da = i < 4 ? 17 : 6, h = Math.min(d, .034f); for (int n = 0; n < 2; n++) { float q = h / 2; flapV[i * 2] += ((pitch - flap[i * 2]) * st - flapV[i * 2] * da) * q; flapV[i * 2 + 1] += ((roll - flap[i * 2 + 1]) * st - flapV[i * 2 + 1] * da) * q; flap[i * 2] += flapV[i * 2] * q; flap[i * 2 + 1] += flapV[i * 2 + 1] * q; }
            // hangs from up and down in the world, turned with the body; ahead is negative pitch for something hanging
            float[] e = V.euler(yaw, 0, 0); axis(new float[]{cy, 0, -sy}, -flap[i * 2], m1); V.mul3(m1, e, e); axis(new float[]{sy, 0, cy}, -flap[i * 2 + 1] * -1, m1); V.mul3(m1, e, R[b]);
            if (i < 4 && (lean != 0 || tilt != 0)) half(R[0], R[b], .5f, R[b]);
        }
    }
    /** Middle of a hand, where a rope would run. */
    public void palm(int side, float[] o) { int h = (side == 0 ? People.HAND_L : People.HAND_R) * 3; for (int i = 0; i < 3; i++) o[i] = at[h + i] * .35f + at[h + 3 + i] * .65f; }
    public void still() { first = true; java.util.Arrays.fill(flapV, 0); }
}
