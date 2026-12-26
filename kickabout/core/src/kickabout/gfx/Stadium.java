package kickabout.gfx;

import kickabout.Rng;
import kickabout.U;
import kickabout.sim.Pitch;

/** Six invented grounds, built from code. Everything the camera can see beyond the touchline. */
public final class Stadium {
    public static final String[] NAMES = {"Village Green", "Harbour Park", "Pine Valley", "Desert Bowl", "City Lights", "Grand Arena"};
    public static final String[] MOODS = {"Sunny morning", "Sea breeze", "Fresh snow on the hills", "Warm evening", "Rooftops at night", "The big one"};

    public final int id;
    // Light and air.
    final float[] sun = {0.45f, 0.8f, 0.35f};
    int sunCol = 0xFFFFFF, fog = 0xCFE4F2, skyTop = 0x5AA6E0, skyLow = 0xCFE8F7, grassA = 0x5FAE49, grassB = 0x54A041, outer = 0x5AA045, line = 0xFFFFFF;
    /** Strength of the cross-wise mowing pattern. */
    float cross = 0.05f;
    /** Lettering places: centre x y z, direction x z, widest text, board colour. */
    final java.util.List<float[]> signs = new java.util.ArrayList<float[]>();
    /** The dark ink printed over every colour in the shade, and the bare paper that shows where the light is strongest. */
    int ink = 0x5C7683, paper = 0xFFF4D6;
    float fogFar = 190, crowd = 0.6f;
    int[] mesh;
    private final Mesher m = new Mesher();
    private final Rng r;
    private final int c0, c1;

    Stadium(int id, int homeColor, int awayColor) {
        this.id = id;
        c0 = homeColor; c1 = awayColor;
        r = new Rng(900 + id);
        switch (id) {
            case 0: village(); break;
            case 1: harbour(); break;
            case 2: pines(); break;
            case 3: desert(); break;
            case 4: city(); break;
            default: arena();
        }
        sky();
        float l = 1f / U.sqrt(sun[0] * sun[0] + sun[1] * sun[1] + sun[2] * sun[2]);
        for (int i = 0; i < 3; i++) sun[i] *= l;
    }

    void upload(Gl gl) { mesh = m.build(gl); }
    int triangles() { return m.ni / 3; }

    private void sky() {
        m.kind = 185;
        int seg = 24;
        float R = 260;
        float[] y = {-30, 8, 40, 110, 240}, rad = {1, 1, 0.97f, 0.85f, 0.02f}, t = {0, 0.04f, 0.4f, 0.8f, 1};
        for (int i = 0; i < 4; i++) for (int k = 0; k < seg; k++) {
            float a = k * U.TAU / seg, b = (k + 1) * U.TAU / seg;
            int lo = U.mix(skyLow, skyTop, t[i]), hi = U.mix(skyLow, skyTop, t[i + 1]);
            m.quad(U.cos(a) * R * rad[i], y[i], U.sin(a) * R * rad[i], U.cos(b) * R * rad[i], y[i], U.sin(b) * R * rad[i],
                U.cos(b) * R * rad[i + 1], y[i + 1], U.sin(b) * R * rad[i + 1], U.cos(a) * R * rad[i + 1], y[i + 1], U.sin(a) * R * rad[i + 1], lo, hi);
        }
        m.kind = 255;
    }

    /** The big flat sun or moon of the poster, low behind the far side. */
    private void disc(float x, float y, float rad, int rgb) {
        m.kind = 200;
        for (int k = 0; k < 48; k++) {
            float a = k * U.TAU / 48, b = (k + 1) * U.TAU / 48;
            m.quad(x + U.cos(a) * rad, y + U.sin(a) * rad, -205, x + U.cos(b) * rad, y + U.sin(b) * rad, -205, x, y, -205, x, y, -205, rgb, rgb);
        }
        m.kind = 255;
    }

    private void clouds(int n, int rgb) {
        m.kind = 200;
        for (int i = 0; i < n; i++) {
            float x = r.range(-150, 150), z = r.range(-210, -150), y = r.range(38, 85), s = r.range(4, 8);
            for (int k = 0; k < 4; k++) m.blob(x + (k - 1.5f) * s * 1.2f, y + r.range(-1, 1), z, s * r.range(0.7f, 1.2f), 0.42f, 10, U.mix(rgb, skyLow, 0.3f), rgb);
        }
        m.kind = 255;
    }

    // ------------------------------------------------------------ building blocks

    /** Materials, drawn with their own grain by the world shader. */
    private static final int LEAF = 100, WOOD = 130, WALL = 135, TILE = 140, CONCRETE = 145, ROCK = 150, PLAIN = 255;

    private int person() {
        float f = r.f();
        if (f < 0.34f) return U.mix(c0, 0xFFFFFF, r.range(0, 0.2f));
        if (f < 0.5f) return U.mix(c1, 0xFFFFFF, r.range(0, 0.2f));
        // The rest wear what the poster has ink for, so the crowd reads as one mass behind the play.
        int[] c = {paper, U.mix(ink, 0, 0.35f), ink, U.mix(paper, skyTop, 0.5f), U.mix(skyLow, 0xC2422A, 0.5f), U.mix(paper, ink, 0.4f)};
        return c[r.i(c.length)];
    }

    private static final int[] SKINS = {0xF6D2B4, 0xEDBE98, 0xD9A077, 0xB47B52, 0x8C5A3A, 0x5F3C28};

    /** Someone in the stand facing (fx, fz): shoulders, arms, scarf, head and hair, all rounded. */
    private void fan(float x, float y, float z, float fx, float fz) { fan(x, y, z, fx, fz, false); }

    /** far: fewer sides for the rows that are never seen close up, which keeps the big arena light on the phone. */
    private void fan(float x, float y, float z, float fx, float fz, boolean far) {
        m.kind = r.i(60);
        int c = person(), skin = SKINS[r.i(6)], hair = new int[]{0x2A2320, 0x5A3B26, 0xC9A05A, 0x8A8A8A, 0x3A2A22}[r.i(5)];
        float sx = -fz, sz = fx, s = r.range(0.92f, 1.08f);
        // Torso: rings that are wider across than deep.
        float[] ty = {0, 0.30f, 0.50f, 0.60f, 0.64f}, tw = {0.20f, 0.225f, 0.245f, 0.15f, 0.06f}, td = {0.15f, 0.15f, 0.14f, 0.09f, 0.05f};
        rings(x, y, z, sx, sz, fx, fz, far ? 6 : 8, s, ty, tw, td, U.mix(c, 0, 0.22f), c);
        int pose = r.i(5);
        for (int k = -1; k <= 1; k += 2) {
            float ax = x + sx * k * 0.23f * s, az = z + sz * k * 0.23f * s, ay = y + 0.50f * s;
            boolean up = pose == 0 || pose == 1 && k > 0;
            float ex = ax + sx * k * (up ? 0.14f : 0.05f) + fx * (up ? 0.05f : 0.10f), ez = az + sz * k * (up ? 0.14f : 0.05f) + fz * (up ? 0.05f : 0.10f), ey = ay + (up ? 0.17f : -0.24f);
            if (far && !up) { m.pole(ax, ay, az, ax + fx * 0.22f, ay - 0.25f, az + fz * 0.22f, 0.055f * s, 3, U.mix(c, 0, 0.10f)); continue; }
            m.pole(ax, ay, az, ex, ey, ez, 0.055f * s, far ? 3 : 5, U.mix(c, 0, 0.10f));
            float hx = up ? ex + sx * k * 0.02f : ex - sx * k * 0.10f + fx * 0.20f, hz = up ? ez + sz * k * 0.02f : ez - sz * k * 0.10f + fz * 0.20f, hy = up ? ey + 0.24f : ey + 0.02f;
            m.pole(ex, ey, ez, hx, hy, hz, 0.045f * s, far ? 3 : 5, skin);
        }
        if (r.chance(0.3f)) { int sc = r.chance(0.7f) ? c0 : c1; rings(x, y + 0.56f * s, z, sx, sz, fx, fz, 7, s, new float[]{0, 0.05f, 0.10f}, new float[]{0.13f, 0.15f, 0.10f}, new float[]{0.12f, 0.14f, 0.09f}, sc, U.mix(sc, 0xFFFFFF, 0.25f)); }
        float hy = y + 0.80f * s;
        if (far) m.lathe(x + fx * 0.02f, hy, z + fz * 0.02f, 6, skin, skin, -0.16f, 0.05f, 0, 0.165f, 0.12f, 0.12f);
        else m.lathe(x + fx * 0.02f, hy, z + fz * 0.02f, 9, skin, skin, -0.16f, 0.03f, -0.12f, 0.115f, 0, 0.160f, 0.10f, 0.135f, 0.15f, 0.04f);
        int top = r.chance(0.2f) ? c : hair;
        m.lathe(x - fx * 0.025f, hy + 0.02f, z - fz * 0.025f, far ? 6 : 9, top, U.mix(top, 0xFFFFFF, 0.10f), -0.05f, 0.168f, 0.04f, 0.176f, 0.12f, 0.135f, 0.165f, 0.01f);
        m.kind = PLAIN;
    }

    /** Stacked ovals: heights, half widths across (sx, sz) and half depths along (fx, fz). */
    private void rings(float x, float y, float z, float sx, float sz, float fx, float fz, int seg, float s, float[] h, float[] w, float[] d, int lo, int hi) {
        int base = m.nv, n = h.length;
        for (int i = 0; i < n; i++) for (int k = 0; k <= seg; k++) {
            float a = k * U.TAU / seg, c = U.cos(a), q = U.sin(a);
            int p = Math.max(0, i - 1), t = Math.min(n - 1, i + 1);
            float ny = (w[p] - w[t]) / Math.max(0.01f, h[t] - h[p]), nw = c / w[i] * 0.2f, nd = q / d[i] * 0.2f, l = 1 / U.sqrt(nw * nw + nd * nd + ny * ny);
            m.vert(x + (sx * c * w[i] + fx * q * d[i]) * s, y + h[i] * s, z + (sz * c * w[i] + fz * q * d[i]) * s, (sx * nw + fx * nd) * l, ny * l, (sz * nw + fz * nd) * l, U.mix(lo, hi, i / (n - 1f)));
        }
        for (int i = 0; i < n - 1; i++) for (int k = 0; k < seg; k++) { int a = base + i * (seg + 1) + k, b = a + seg + 1; m.tri(a, b, a + 1); m.tri(b, b + 1, a + 1); }
    }

    /** Terraced stand along a line. (x, z) is the front centre, (fx, fz) points at the pitch. */
    private void stand(float cx, float cz, float fx, float fz, float width, int rows, float fill, int concrete, int seat, boolean roof, int roofCol) {
        float sx = -fz, sz = fx, dep = 1.05f, rise = 0.62f, base = 0.9f;
        for (int i = 0; i < rows; i++) {
            float y0 = i == 0 ? 0 : base + (i - 1) * rise, y1 = base + i * rise;
            float bx = cx - fx * i * dep, bz = cz - fz * i * dep;
            float ax = bx + sx * width / 2, az = bz + sz * width / 2, ex = bx - sx * width / 2, ez = bz - sz * width / 2;
            m.kind = CONCRETE;
            int face = i == 0 ? U.mix(concrete, 0x20304A, 0.25f) : U.mix(concrete, 0, 0.18f);
            m.quad(ax, y0, az, ex, y0, ez, ex, y1, ez, ax, y1, az, face, face);
            m.quad(ax, y1, az, ex, y1, ez, ex - fx * dep, y1, ez - fz * dep, ax - fx * dep, y1, az - fz * dep, concrete, concrete);
            m.kind = PLAIN;
            if (i == 0) continue;
            int n = (int) (width / 0.72f);
            for (int k = 0; k < n; k++) {
                float u = (k + 0.5f) / n * width - width / 2;
                if (Math.abs(U.abs(u) - width * 0.25f) < 0.55f) continue; // Aisles.
                float px = bx + sx * u - fx * 0.55f, pz = bz + sz * u - fz * 0.55f;
                if (r.chance(fill)) fan(px + r.range(-0.06f, 0.06f), y1 + 0.05f, pz, fx, fz, i > 2 && rows > 5);
                else {
                    float w = 0.27f;
                    // A moulded seat: pan, back and the shadow line between them.
                    m.quad(px + sx * w + fx * 0.30f, y1 + 0.20f, pz + sz * w + fz * 0.30f, px - sx * w + fx * 0.30f, y1 + 0.20f, pz - sz * w + fz * 0.30f, px - sx * w, y1 + 0.17f, pz - sz * w, px + sx * w, y1 + 0.17f, pz + sz * w, U.mix(seat, 0xFFFFFF, 0.10f), U.mix(seat, 0, 0.25f));
                    m.quad(px + sx * w + fx * 0.30f, y1 + 0.13f, pz + sz * w + fz * 0.30f, px - sx * w + fx * 0.30f, y1 + 0.13f, pz - sz * w + fz * 0.30f, px - sx * w + fx * 0.30f, y1 + 0.20f, pz - sz * w + fz * 0.30f, px + sx * w + fx * 0.30f, y1 + 0.20f, pz + sz * w + fz * 0.30f, U.mix(seat, 0, 0.35f), U.mix(seat, 0, 0.2f));
                    m.quad(px + sx * w, y1 + 0.17f, pz + sz * w, px - sx * w, y1 + 0.17f, pz - sz * w, px - sx * w - fx * 0.12f, y1 + 0.52f, pz - sz * w - fz * 0.12f, px + sx * w - fx * 0.12f, y1 + 0.52f, pz + sz * w - fz * 0.12f, U.mix(seat, 0, 0.22f), U.mix(seat, 0xFFFFFF, 0.08f));
                }
            }
        }
        float top = base + rows * rise, bk = rows * dep;
        // Steps down the aisles, a rail along the front.
        m.kind = CONCRETE;
        for (int i = 1; i < rows; i++) for (int k = -1; k <= 1; k += 2) {
            float px = cx - fx * (i * dep - 0.22f) + sx * k * width * 0.25f, pz = cz - fz * (i * dep - 0.22f) + sz * k * width * 0.25f, yy = base + (i - 1) * rise;
            float hx = Math.abs(sx) * 0.5f + Math.abs(fx) * 0.24f, hz = Math.abs(sz) * 0.5f + Math.abs(fz) * 0.24f;
            m.box(px - hx, yy, pz - hz, px + hx, yy + rise / 2, pz + hz, U.mix(concrete, 0xFFFFFF, 0.10f), U.mix(concrete, 0xFFFFFF, 0.35f));
        }
        m.kind = PLAIN;
        float ry = base + 0.55f;
        m.pole(cx + sx * width / 2 + fx * 0.02f, ry, cz + sz * width / 2 + fz * 0.02f, cx - sx * width / 2 + fx * 0.02f, ry, cz - sz * width / 2 + fz * 0.02f, 0.035f, 6, 0xDDE2E8);
        for (int k = 0; k <= (int) (width / 2.6f); k++) { float u = -width / 2 + k * 2.6f; m.pole(cx + sx * u + fx * 0.02f, base, cz + sz * u + fz * 0.02f, cx + sx * u + fx * 0.02f, ry, cz + sz * u + fz * 0.02f, 0.03f, 5, 0xC4CBD4); }
        m.kind = WALL;
        float ax = cx - fx * bk + sx * width / 2, az = cz - fz * bk + sz * width / 2, ex = cx - fx * bk - sx * width / 2, ez = cz - fz * bk - sz * width / 2;
        m.quad(ax, 0, az, ex, 0, ez, ex, top + (roof ? 1.6f : 0.3f), ez, ax, top + (roof ? 1.6f : 0.3f), az, U.mix(concrete, 0, 0.25f), U.mix(concrete, 0, 0.1f));
        for (int s = -1; s <= 1; s += 2) {
            float wx = cx + sx * s * width / 2, wz = cz + sz * s * width / 2;
            float qx = wx - fx * bk, qz = wz - fz * bk;
            if (s > 0) m.quad(qx, 0, qz, wx, 0, wz, wx, base, wz, qx, top, qz, concrete, U.mix(concrete, 0, 0.1f));
            else m.quad(wx, 0, wz, qx, 0, qz, qx, top, qz, wx, base, wz, concrete, U.mix(concrete, 0, 0.1f));
        }
        m.kind = PLAIN;
        if (roof) {
            float h = top + 4.2f, reach = bk * 0.62f;
            float bx = cx - fx * (bk + 0.3f), bz = cz - fz * (bk + 0.3f), gx = bx + fx * reach, gz = bz + fz * reach;
            float hw = width / 2 + 0.6f;
            m.quad(gx + sx * hw, h + 0.9f, gz + sz * hw, gx - sx * hw, h + 0.9f, gz - sz * hw, bx - sx * hw, h, bz - sz * hw, bx + sx * hw, h, bz + sz * hw, roofCol, U.mix(roofCol, 0, 0.12f));
            m.quad(gx + sx * hw, h + 0.35f, gz + sz * hw, gx - sx * hw, h + 0.35f, gz - sz * hw, gx - sx * hw, h + 0.9f, gz - sz * hw, gx + sx * hw, h + 0.9f, gz + sz * hw, 0xFFFFFF, 0xFFFFFF);
            for (int k = 0; k <= 6; k++) {
                float u = (k / 6f - 0.5f) * (width - 1);
                m.pole(bx + sx * u, top, bz + sz * u, bx + sx * u, h, bz + sz * u, 0.12f, 6, 0xE8E8EC);
            }
        }
    }

    /** Low boards around the pitch in soft stripes. Club names only, no adverts here. */
    private void boards(int a, int b) {
        float x = Pitch.HL + 3.4f, z = Pitch.HW + 2.9f, h = 0.75f;
        for (int i = 0; i < 20; i++) {
            float u0 = -x + i * x / 10, u1 = u0 + x / 10;
            int c = i % 2 == 0 ? a : b;
            m.box(u0, 0, -z - 0.12f, u1, h, -z, c, U.mix(c, 0xFFFFFF, 0.3f));
            signs.add(new float[]{(u0 + u1) / 2, h / 2, -z + 0.02f, 1, 0, x / 10 - 0.5f, c});
        }
        for (int s = -1; s <= 1; s += 2) for (int i = 0; i < 12; i++) {
            float u0 = -z + i * z / 6, u1 = u0 + z / 6;
            int c = i % 2 == 0 ? a : b;
            m.box(s * x - 0.06f, 0, u0, s * x + 0.06f, h, u1, c, U.mix(c, 0xFFFFFF, 0.3f));
            signs.add(new float[]{s * (x - 0.08f), h / 2, (u0 + u1) / 2, 0, s, z / 6 - 0.5f, c});
        }
    }

    private void fence(int c) {
        m.kind = WOOD;
        float x = Pitch.HL + 3.4f, z = Pitch.HW + 2.9f;
        // A few painted banners tied to the rail.
        for (int i = 0; i < 8; i++) {
            float cx = -35 + i * 10;
            int b = i % 4 == 0 ? c0 : i % 4 == 2 ? c1 : i % 4 == 1 ? 0xF4EBD6 : 0x2F6B57;
            m.kind = PLAIN;
            m.box(cx - 2.3f, 0.12f, -z + 0.05f, cx + 2.3f, 0.95f, -z + 0.10f, b);
            m.kind = WOOD;
            signs.add(new float[]{cx, 0.53f, -z + 0.13f, 1, 0, 4.1f, b});
        }
        for (float u = -x; u <= x; u += 2.05f) m.box(u - 0.07f, 0, -z - 0.07f, u + 0.07f, 1.0f, -z + 0.07f, c);
        m.box(-x, 0.42f, -z - 0.04f, x, 0.54f, -z + 0.04f, c); m.box(-x, 0.8f, -z - 0.04f, x, 0.92f, -z + 0.04f, c);
        for (int s = -1; s <= 1; s += 2) {
            for (float u = -z; u <= z; u += 2.05f) m.box(s * x - 0.07f, 0, u - 0.07f, s * x + 0.07f, 1.0f, u + 0.07f, c);
            m.box(s * x - 0.04f, 0.42f, -z, s * x + 0.04f, 0.54f, z, c); m.box(s * x - 0.04f, 0.8f, -z, s * x + 0.04f, 0.92f, z, c);
        }
        m.kind = PLAIN;
    }

    private void tree(float x, float z, float s, int leaf, int trunk) {
        m.kind = WOOD;
        m.lathe(x, 0, z, 9, U.mix(trunk, 0, 0.25f), trunk, 0, 0.42f * s, 0.25f * s, 0.29f * s, 1.6f * s, 0.21f * s, 3f * s, 0.16f * s);
        for (int k = 0; k < 3; k++) { float a = k * 2.1f + x; m.pole(x, 2.1f * s, z, x + U.cos(a) * 1.1f * s, 3.3f * s, z + U.sin(a) * 1.1f * s, 0.08f * s, 5, trunk); }
        m.kind = LEAF;
        int hi = U.mix(leaf, 0xFFF6B0, 0.30f), lo = U.mix(leaf, 0x0E2A1A, 0.45f);
        // Clumps of leaves round a crown; the shader frays their edges.
        m.blob(x, 4.2f * s, z, 1.75f * s, 0.88f, 12, lo, hi);
        for (int k = 0; k < 6; k++) {
            float a = k * U.TAU / 6 + x * 1.3f, rr = r.range(1.05f, 1.45f) * s;
            m.blob(x + U.cos(a) * rr, (3.45f + 0.5f * U.sin(k * 2.4f + z)) * s, z + U.sin(a) * rr, r.range(0.95f, 1.25f) * s, 0.86f, 10, lo, U.mix(leaf, hi, 0.7f));
        }
        m.blob(x + 0.4f * s, 5.2f * s, z + 0.2f * s, 1.0f * s, 0.9f, 10, leaf, hi);
        m.kind = PLAIN;
    }

    private void pine(float x, float z, float s, int leaf, int snow) {
        m.kind = WOOD;
        m.lathe(x, 0, z, 7, 0x5B3E2B, 0x6B4A34, 0, 0.28f * s, 1.2f * s, 0.2f * s);
        m.kind = LEAF;
        for (int i = 0; i < 6; i++) {
            float y = (0.8f + i * 0.80f) * s, rr = (1.80f - i * 0.27f) * s;
            // Each tier droops at the rim and carries snow on its shoulders.
            m.lathe(x, y, z, 11, U.mix(leaf, 0, 0.42f), U.mix(leaf, 0, 0.18f), 0.16f * s, rr * 0.35f, 0, rr, 0.10f * s, rr * 0.97f);
            m.lathe(x, y, z, 11, U.mix(leaf, 0, 0.10f), U.mix(leaf, snow, 0.35f + i * 0.11f), 0.10f * s, rr * 0.97f, 0.42f * s, rr * 0.62f, 1.15f * s, 0.05f);
        }
        m.kind = PLAIN;
    }

    private void hill(float x, float z, float rad, float h, int lo, int hi) {
        m.kind = ROCK;
        m.lathe(x, -1, z, 40, lo, hi, 0, rad, h * 0.3f, rad * 0.86f, h * 0.62f, rad * 0.62f, h * 0.88f, rad * 0.32f, h, 0.01f);
        m.kind = PLAIN;
    }

    private void mountain(float x, float z, float rad, float h, int rock, int snow) {
        m.kind = ROCK;
        int seg = 17;
        float[][] ring = new float[4][seg + 1];
        float[] ry = {0, 0.42f, 0.70f, 1}, rr = {1, 0.52f, 0.25f, 0};
        for (int i = 0; i < 4; i++) for (int k = 0; k < seg; k++) ring[i][k] = rr[i] * rad * r.range(0.78f, 1.15f);
        for (int i = 0; i < 4; i++) ring[i][seg] = ring[i][0];
        for (int i = 0; i < 3; i++) for (int k = 0; k < seg; k++) {
            float a = k * U.TAU / seg, b = (k + 1) * U.TAU / seg;
            int c = i == 0 ? rock : i == 1 ? U.mix(rock, snow, 0.55f) : snow;
            c = U.mix(c, 0, r.range(0, 0.07f));
            m.quad(x + U.cos(b) * ring[i][k + 1], ry[i] * h - 1, z + U.sin(b) * ring[i][k + 1], x + U.cos(a) * ring[i][k], ry[i] * h - 1, z + U.sin(a) * ring[i][k],
                x + U.cos(a) * ring[i + 1][k], ry[i + 1] * h - 1, z + U.sin(a) * ring[i + 1][k], x + U.cos(b) * ring[i + 1][k + 1], ry[i + 1] * h - 1, z + U.sin(b) * ring[i + 1][k + 1], c, c);
        }
        m.kind = PLAIN;
    }

    private void house(float x, float z, float w, float d, float h, int wall, int roof) {
        m.kind = WALL;
        m.box(x - w / 2, 0, z - d / 2, x + w / 2, h, z + d / 2, wall);
        m.box(x - w / 2 - 0.06f, 0, z - d / 2 - 0.06f, x + w / 2 + 0.06f, 0.55f, z + d / 2 + 0.06f, U.mix(wall, 0x4A4A4A, 0.45f));
        float o = 0.45f, rh = w * 0.42f;
        // Gable towards the pitch.
        m.quad(x - w / 2, h, z + d / 2, x + w / 2, h, z + d / 2, x, h + rh, z + d / 2, x, h + rh, z + d / 2, wall, wall);
        m.box(x + w * 0.20f, h + rh * 0.3f, z - 0.45f, x + w * 0.20f + 0.8f, h + rh + 0.9f, z + 0.35f, 0xA96A50); m.box(x + w * 0.20f - 0.1f, h + rh + 0.9f, z - 0.55f, x + w * 0.20f + 0.9f, h + rh + 1.1f, z + 0.45f, 0x8A8078);
        m.kind = TILE;
        m.quad(x + w / 2 + o, h - o * 0.8f, z + d / 2 + o, x + w / 2 + o, h - o * 0.8f, z - d / 2 - o, x, h + rh + 0.05f, z - d / 2 - o, x, h + rh + 0.05f, z + d / 2 + o, roof, U.mix(roof, 0xFFFFFF, 0.12f));
        m.quad(x - w / 2 - o, h - o * 0.8f, z - d / 2 - o, x - w / 2 - o, h - o * 0.8f, z + d / 2 + o, x, h + rh + 0.05f, z + d / 2 + o, x, h + rh + 0.05f, z - d / 2 - o, U.mix(roof, 0, 0.12f), roof);
        m.kind = WOOD;
        float f = z + d / 2, e = f + o;
        // Barge boards along the gable give the roof some thickness.
        for (int s = -1; s <= 1; s += 2) m.pole(x + s * (w / 2 + o), h - o * 0.8f - 0.05f, e, x, h + rh, e, 0.13f, 4, 0xF2EBDD);
        m.box(x - 0.62f, 0, f, x + 0.62f, 1.95f, f + 0.08f, 0xF2EBDD); m.box(x - 0.46f, 0, f + 0.05f, x + 0.46f, 1.78f, f + 0.12f, new int[]{0x7A3F34, 0x3E5C74, 0x3F6B4E}[(int) Math.abs(x) % 3]);
        for (int s = -1; s <= 1; s += 2) window(x + s * w * 0.31f, h * 0.48f, f, 0.55f, 0.62f);
        window(x, h + rh * 0.34f, f, 0.36f, 0.42f);
        m.kind = PLAIN;
    }

    /** Framed window with four panes and a sill, on a wall facing the pitch. */
    private void window(float x, float y, float f, float w, float h) {
        m.kind = PLAIN;
        m.box(x - w - 0.1f, y - 0.1f, f, x + w + 0.1f, y + 2 * h + 0.1f, f + 0.07f, 0xF7F2E6);
        for (int i = 0; i < 2; i++) for (int k = 0; k < 2; k++) {
            float x0 = x - w + i * (w + 0.04f), y0 = y + k * (h + 0.04f);
            m.quad(x0, y0, f + 0.08f, x0 + w - 0.04f, y0, f + 0.08f, x0 + w - 0.04f, y0 + h - 0.04f, f + 0.08f, x0, y0 + h - 0.04f, f + 0.08f, 0x5F7F96, 0xBFE0EE);
        }
        m.box(x - w - 0.18f, y - 0.2f, f, x + w + 0.18f, y - 0.1f, f + 0.2f, 0xEDE6D6);
    }

    private void floodlight(float x, float z, boolean on) {
        float h = 21, fx = -Math.signum(x) * 0.6f, fz = -Math.signum(z) * 0.8f;
        m.pole(x, 0, z, x, h, z, 0.28f, 8, 0xB9C0CA);
        float sx = -fz, sz = fx;
        m.kind = on ? 200 : 255;
        for (int i = 0; i < 3; i++) for (int k = 0; k < 4; k++) {
            float u = (k - 1.5f) * 1.15f, y = h + i * 1.05f;
            float a = 0.46f;
            m.quad(x + sx * (u + a) + fx * 0.3f, y, z + sz * (u + a) + fz * 0.3f, x + sx * (u - a) + fx * 0.3f, y, z + sz * (u - a) + fz * 0.3f,
                x + sx * (u - a), y + 0.85f, z + sz * (u - a), x + sx * (u + a), y + 0.85f, z + sz * (u + a), on ? 0xFFFBEA : 0xDDE6EE, on ? 0xFFF3CF : 0xF4F8FB);
        }
        m.kind = 255;
    }

    /** People standing along a rail. */
    private void onlookers(float z, float x0, float x1, float density) {
        for (float x = x0; x < x1; x += 0.8f) if (r.chance(density)) {
            float zz = z + r.range(-0.5f, 0.2f);
            int jeans = new int[]{0x3E4A60, 0x2D3442, 0x6B5B4A, 0x4F6180}[r.i(4)];
            for (int k = -1; k <= 1; k += 2) { m.pole(x + k * 0.09f, 0.05f, zz, x + k * 0.08f, 0.74f, zz, 0.085f, 6, jeans); m.box(x + k * 0.09f - 0.06f, 0, zz - 0.08f, x + k * 0.09f + 0.06f, 0.09f, zz + 0.17f, 0x2A2A30); }
            fan(x, 0.68f, zz, 0, 1);
        }
    }

    // ------------------------------------------------------------ the grounds

    private void village() {
        skyTop = 0x86B9B0; skyLow = 0xF7E2AE; fog = 0xEBDCAE; ink = 0x5E7A78; grassA = 0x7FA653; grassB = 0x6F9A4C; outer = 0x7A9C4F; line = 0xFFF4DC;
        disc(-62, 52, 24, 0xF2A65A);
        fence(0xF7F4EA);
        cross = 0;
        float z = -Pitch.HW - 4.2f;
        onlookers(z, -34, -9, 0.42f); onlookers(z, 12, 34, 0.42f);
        stand(0, -Pitch.HW - 5, 0, 1, 18, 4, 0.7f, 0xE7DCC4, 0x3F7F5A, false, 0);
        // Pavilion with a clock and a veranda.
        m.kind = WALL;
        m.box(-9, 0, -42, 9, 4.2f, -36.5f, 0xF6EEDC, 0xF6EEDC);
        m.kind = TILE;
        m.quad(-10.4f, 3.9f, -34.4f, 10.4f, 3.9f, -34.4f, 7.6f, 7.2f, -39.2f, -7.6f, 7.2f, -39.2f, 0xB5553F, 0xC76A52);
        m.quad(10.4f, 3.9f, -34.4f, 10.4f, 3.9f, -43, 7.6f, 7.2f, -39.2f, 7.6f, 7.2f, -39.2f, 0xA54B38, 0xA54B38);
        m.quad(-10.4f, 3.9f, -43, -10.4f, 3.9f, -34.4f, -7.6f, 7.2f, -39.2f, -7.6f, 7.2f, -39.2f, 0xA54B38, 0xA54B38);
        m.kind = WOOD;
        m.box(-10.4f, 3.66f, -34.5f, 10.4f, 3.92f, -34.3f, 0xFBF6EA);
        for (int i = 0; i <= 8; i++) m.box(-10 + i * 2.5f - 0.08f, 0, -34.6f, -10 + i * 2.5f + 0.08f, 3.7f, -34.45f, 0xFBF6EA);
        for (int i = 0; i < 6; i++) window(-7.5f + i * 3, 1.5f, -36.5f, 0.6f, 0.75f);
        m.kind = WALL;
        m.box(-1.35f, 5.4f, -39.5f, 1.35f, 9, -37.0f, 0xF6EEDC);
        m.kind = WOOD;
        m.box(-1.55f, 8.9f, -39.7f, 1.55f, 9.15f, -36.8f, 0xFBF6EA); m.box(-1.5f, 6.2f, -37.05f, 1.5f, 6.35f, -36.85f, 0xFBF6EA);
        m.kind = TILE;
        for (int k = 0; k < 4; k++) {
            float[] px = {-1.75f, 1.75f, 1.75f, -1.75f}, pz = {-36.6f, -36.6f, -39.9f, -39.9f};
            int q = (k + 1) % 4;
            m.quad(px[k], 9.1f, pz[k], px[q], 9.1f, pz[q], 0, 11.6f, -38.25f, 0, 11.6f, -38.25f, 0xB5553F, 0xC76A52);
        }
        m.kind = PLAIN;
        m.pole(0, 11.5f, -38.25f, 0, 12.8f, -38.25f, 0.05f, 5, 0x3A3A3A);
        clock(0, 7.65f, -36.96f, 0.92f);
        int[] walls = {0xF2E3C6, 0xEFD0B0, 0xE6E9E4, 0xD9C7B2}, roofs = {0xB5553F, 0x7D5A48, 0x8C6B55};
        for (int i = 0; i < 9; i++) {
            float x = -88 + i * 22 + r.range(-3, 3);
            if (Math.abs(x) < 14) continue;
            house(x, r.range(-60, -50), r.range(6, 8), 6, r.range(3, 4.2f), walls[r.i(4)], roofs[r.i(3)]);
        }
        for (int i = 0; i < 46; i++) {
            float x = r.range(-95, 95), zz = r.range(-72, -38);
            if (Math.abs(x) < 13 && zz > -47) continue;
            tree(x, zz, r.range(0.9f, 1.5f), new int[]{0x4E9A45, 0x5FAA4B, 0x3F8A48, 0x86B24C}[r.i(4)], 0x7A5840);
        }
        for (int s = -1; s <= 1; s += 2) for (int i = 0; i < 10; i++) tree(s * r.range(50, 70), r.range(-35, 34), r.range(0.9f, 1.4f), 0x559F47, 0x7A5840);
        hill(-70, -140, 70, 22, 0x6FAF58, 0x8CC46A); hill(30, -150, 90, 28, 0x68A857, 0x86BF68); hill(120, -130, 60, 18, 0x74B25A, 0x93C870);
        clouds(9, 0xFFFFFF);
    }

    /** Round clock face with hour marks, showing ten past ten. */
    private void clock(float x, float y, float z, float rad) {
        for (int k = 0; k < 28; k++) {
            float a = k * U.TAU / 28, b = (k + 1) * U.TAU / 28;
            m.quad(x + U.cos(a) * rad, y + U.sin(a) * rad, z + 0.02f, x + U.cos(b) * rad, y + U.sin(b) * rad, z + 0.02f, x, y, z + 0.02f, x, y, z + 0.02f, 0x4A3A30, 0x4A3A30);
            m.quad(x + U.cos(a) * rad * 0.88f, y + U.sin(a) * rad * 0.88f, z + 0.04f, x + U.cos(b) * rad * 0.88f, y + U.sin(b) * rad * 0.88f, z + 0.04f, x, y, z + 0.04f, x, y, z + 0.04f, 0xFFFDF4, 0xFFFDF4);
        }
        for (int k = 0; k < 12; k++) hand(x, y, z + 0.05f, k * U.TAU / 12, rad * 0.68f, rad * 0.82f, 0.03f);
        hand(x, y, z + 0.06f, U.PI / 6, 0, rad * 0.62f, 0.035f); hand(x, y, z + 0.07f, U.PI - U.PI / 5.4f, 0, rad * 0.45f, 0.05f);
    }

    private void hand(float x, float y, float z, float a, float from, float to, float w) {
        float c = U.cos(a), s = U.sin(a);
        m.quad(x + c * from + s * w, y + s * from - c * w, z, x + c * to + s * w, y + s * to - c * w, z, x + c * to - s * w, y + s * to + c * w, z, x + c * from - s * w, y + s * from + c * w, z, 0x2A2622, 0x2A2622);
    }

    private void harbour() {
        skyTop = 0x3E8FA6; skyLow = 0xF9E6BE; fog = 0xCFE0D2; ink = 0x4F7391; grassA = 0x7DAA62; grassB = 0x6C9D5A; outer = 0xE0C793; line = 0xFFF6E2;
        disc(70, 46, 26, 0xF4D27A);
        sun[0] = -0.5f; sun[1] = 0.75f; sun[2] = 0.3f;
        boards(0x2F7FB8, 0xF5F5F0);
        stand(-19, -Pitch.HW - 4.6f, 0, 1, 26, 6, 0.72f, 0xE6E2D8, 0x2F7FB8, true, 0x3E93C6);
        stand(19, -Pitch.HW - 4.6f, 0, 1, 26, 6, 0.72f, 0xE6E2D8, 0xE8A13A, true, 0xE8A13A);
        for (int s = -1; s <= 1; s += 2) stand(s * (Pitch.HL + 5), 0, -s, 0, 30, 4, 0.6f, 0xE6E2D8, 0x2F7FB8, false, 0);
        // Sea and quay.
        m.box(-240, -0.4f, -240, 240, 0.12f, -47, 0x3E9CC4, 0x4BB0D2);
        m.kind = CONCRETE;
        m.box(-110, 0, -47.5f, 110, 0.6f, -45, 0xBDB3A0, 0xD6CCB8);
        m.kind = PLAIN;
        for (int i = 0; i < 12; i++) boat(r.range(-90, 90), r.range(-120, -56), r.range(0.8f, 1.5f), i % 3 != 0);
        // Lighthouse on its rock.
        hill(66, -95, 14, 5, 0x8C8578, 0xA9A294);
        m.lathe(66, 3, -95, 14, 0xFFFFFF, 0xF2F2F2, 0, 2.6f, 5, 2.3f); m.lathe(66, 8, -95, 14, 0xD8473F, 0xD8473F, 0, 2.3f, 5, 2.0f); m.lathe(66, 13, -95, 14, 0xFFFFFF, 0xF2F2F2, 0, 2.0f, 5, 1.8f);
        m.lathe(66, 18, -95, 12, 0x3A4656, 0x3A4656, 0, 2.6f, 0.5f, 2.6f, 0.5f, 1.3f); m.kind = 200; m.lathe(66, 18.5f, -95, 12, 0xFFF2C0, 0xFFF2C0, 0, 1.2f, 1.8f, 1.2f); m.kind = 255; m.lathe(66, 20.3f, -95, 12, 0xD8473F, 0xD8473F, 0, 1.7f, 1.6f, 0.01f);
        int[] walls = {0xF08A6A, 0xF6D06A, 0x7FC4C0, 0xF2E9DA, 0xE27C8C, 0x9CB8DC};
        for (int s = -1; s <= 1; s += 2) for (int i = 0; i < 7; i++) house(s * (62 + i % 2 * 9), -40 + i * 11, 7, 7, r.range(4, 7), walls[r.i(6)], 0xB65A44);
        hill(-120, -190, 60, 17, 0x8FB6B0, 0xA9CCC2); hill(-40, -215, 70, 13, 0x9CC0C4, 0xB2D2D2);
        clouds(7, 0xFFFFFF);
    }

    private void boat(float x, float z, float s, boolean sail) {
        int hull = new int[]{0xFFFFFF, 0xD8473F, 0x2B5C8A, 0xF2B544}[r.i(4)];
        m.quad(x - 2.6f * s, 0.9f * s, z + 0.9f * s, x - 1.8f * s, 0, z + 0.5f * s, x + 1.8f * s, 0, z + 0.5f * s, x + 3 * s, 1.1f * s, z + 0.7f * s, hull, hull);
        m.quad(x - 2.6f * s, 0.9f * s, z + 0.9f * s, x + 3 * s, 1.1f * s, z + 0.7f * s, x + 3 * s, 1.1f * s, z - 0.7f * s, x - 2.6f * s, 0.9f * s, z - 0.9f * s, 0xC99C6A, 0xC99C6A);
        if (sail) {
            m.pole(x, 0.8f * s, z, x, 7 * s, z, 0.09f, 5, 0x8A6A4A);
            m.quad(x + 0.15f, 1.5f * s, z, x + 2.6f * s, 1.6f * s, z, x + 0.15f, 6.8f * s, z, x + 0.15f, 6.8f * s, z, 0xFFFDF4, 0xFFFFFF);
            m.quad(x - 1.9f * s, 1.5f * s, z, x - 0.15f, 1.5f * s, z, x - 0.15f, 5.8f * s, z, x - 0.15f, 5.8f * s, z, 0xF4E6CC, 0xFFF6E4);
        } else m.box(x - 0.8f * s, 1, z - 0.5f * s, x + 0.9f * s, 2.3f * s, z + 0.5f * s, 0xF4F4F0);
    }

    private void pines() {
        skyTop = 0x6FA3B5; skyLow = 0xF9DCC4; fog = 0xF3DCCB; ink = 0x5A6E93; grassA = 0x6E9F6C; grassB = 0x5F9264; outer = 0xF4ECE0; line = 0xFFF8EC; fogFar = 230;
        disc(24, 96, 24, 0xF08A6B);
        sun[0] = 0.55f; sun[1] = 0.62f; sun[2] = 0.42f;
        fence(0x8A6242);
        for (int s = -1; s <= 1; s += 2) stand(s * 21, -Pitch.HW - 4.6f, 0, 1, 24, 5, 0.6f, 0xA98660, 0xC24A3A, false, 0);
        // Chalet.
        house(0, -36.5f, 13, 8, 4.4f, 0xA9713F, 0xF7FAFC);
        m.kind = WOOD;
        m.box(-7.2f, 3.1f, -32.5f, 7.2f, 3.3f, -31, 0x7A5230); m.box(-7.2f, 3.9f, -31.1f, 7.2f, 4.05f, -31, 0x7A5230);
        m.kind = PLAIN;
        for (int i = 0; i < 95; i++) {
            float x = r.range(-110, 110), z = r.range(-88, -40);
            if (Math.abs(x) < 10 && z > -46) continue;
            pine(x, z, r.range(1.0f, 1.9f), new int[]{0x2F6B52, 0x3A7A58, 0x2A5F55}[r.i(3)], 0xF4F9FC);
        }
        for (int s = -1; s <= 1; s += 2) for (int i = 0; i < 16; i++) pine(s * r.range(49, 72), r.range(-38, 34), r.range(1.0f, 1.6f), 0x33705A, 0xF4F9FC);
        for (int i = 0; i < 9; i++) mountain(-190 + i * 48 + r.range(-8, 8), r.range(-215, -180), r.range(45, 62), r.range(52, 88), 0x5B7FA3, 0xFFF3E4);
        clouds(5, 0xFFFFFF);
    }

    private void desert() {
        skyTop = 0xD4603C; skyLow = 0xF9C66F; fog = 0xF0A862; ink = 0x8A4F63; paper = 0xFFE7B0; grassA = 0x9BA14B; grassB = 0x8B9444; outer = 0xDD9A58; line = 0xFFF0CC;
        disc(-20, 58, 40, 0xFBE3A4);
        sun[0] = -0.75f; sun[1] = 0.50f; sun[2] = 0.35f;
        boards(0xC8674A, 0xF3DDB8);
        stand(0, -Pitch.HW - 4.6f, 0, 1, 66, 8, 0.78f, 0xE6C08E, 0xB95D43, false, 0);
        for (int s = -1; s <= 1; s += 2) stand(s * (Pitch.HL + 5), 0, -s, 0, 40, 6, 0.7f, 0xE6C08E, 0xB95D43, false, 0);
        m.kind = WALL;
        for (int s = -1; s <= 1; s += 2) { m.box(s * 37 - 2.5f, 0, -44, s * 37 + 2.5f, 13, -39, 0xDDAE78, 0xEBC394); m.lathe(s * 37, 13, -41.5f, 14, 0x4AA39A, 0x6CC4B8, 0, 2.5f, 1.4f, 2.2f, 2.5f, 1.2f, 3.1f, 0.01f); }
        m.kind = PLAIN;
        for (int i = 0; i < 24; i++) palm(r.range(-85, 85), r.range(-66, -47), r.range(1, 1.5f));
        for (int s = -1; s <= 1; s += 2) for (int i = 0; i < 8; i++) palm(s * r.range(54, 72), r.range(-34, 34), r.range(1, 1.4f));
        for (int i = 0; i < 8; i++) {
            float x = -170 + i * 48 + r.range(-10, 10), z = r.range(-200, -140), w = r.range(16, 28), h = r.range(20, 38);
            m.kind = ROCK;
            m.lathe(x, -1, z, 15, 0xC4704C, 0xDB8C5E, 0, w * 1.25f, h * 0.4f, w * 0.95f, h * 0.45f, w * 0.85f, h * 0.95f, w * 0.78f, h, w * 0.7f, h, 0.01f);
        }
        for (int i = 0; i < 7; i++) hill(-150 + i * 50, -105, 46, 6, 0xE0A871, 0xECBB86);
    }

    private void palm(float x, float z, float s) {
        float lean = r.range(-1, 1), h = 6.2f * s;
        m.pole(x, 0, z, x + lean * 0.5f, h * 0.55f, z, 0.24f * s, 7, 0x9A7450); m.pole(x + lean * 0.5f, h * 0.55f, z, x + lean, h, z, 0.19f * s, 7, 0x9A7450);
        m.kind = 100;
        for (int i = 0; i < 8; i++) {
            float a = i * U.TAU / 8 + lean, c = U.cos(a), n = U.sin(a), w = 0.42f * s, tx = x + lean;
            float mx = tx + c * 1.7f * s, mz = z + n * 1.7f * s, ex = tx + c * 3.1f * s, ez = z + n * 3.1f * s;
            m.quad(tx, h, z, mx - n * w, h + 0.45f * s, mz + c * w, ex, h - 1.0f * s, ez, mx + n * w, h + 0.45f * s, mz - c * w, 0x3E8A48, 0x5FA850);
            m.quad(tx, h, z, mx + n * w, h + 0.44f * s, mz - c * w, ex, h - 1.01f * s, ez, mx - n * w, h + 0.44f * s, mz + c * w, 0x3E8A48, 0x5FA850);
        }
        m.kind = 255;
    }

    private void city() {
        sun[0] = 0.25f; sun[1] = 0.92f; sun[2] = 0.30f;
        skyTop = 0x1B2C4F; skyLow = 0xD8643F; fog = 0x6B4A63; ink = 0x4B5288; paper = 0xFFE3A8; grassA = 0x3F8C74; grassB = 0x357F6B; outer = 0x34405E; line = 0xFFF0D0; fogFar = 260;
        disc(60, 82, 20, 0xF7E3B0);
        boards(0x4C5BD0, 0xE05A8A);
        stand(0, -Pitch.HW - 4.6f, 0, 1, 58, 5, 0.75f, 0x6A7086, 0x4C5BD0, false, 0);
        for (int s = -1; s <= 1; s += 2) { stand(s * (Pitch.HL + 5), 0, -s, 0, 34, 4, 0.7f, 0x6A7086, 0xE05A8A, false, 0); floodlight(s * 44, -36, true); floodlight(s * 44, 36, true); }
        int[] wall = {0x39406A, 0x463E6C, 0x2F3B60, 0x52476F, 0x2C4668};
        for (int i = 0; i < 34; i++) {
            boolean back = i % 2 == 0;
            float x = -130 + (i / 2) * 16.2f + r.range(-2, 2), z = back ? r.range(-120, -95) : r.range(-68, -52), w = r.range(9, 14), h = back ? r.range(24, 52) : r.range(9, 22), d = 9;
            int c = wall[r.i(5)];
            m.kind = WALL;
            m.box(x - w / 2, 0, z - d, x + w / 2, h, z, c, U.mix(c, 0xFFFFFF, 0.12f));
            m.kind = 200;
            int lit = new int[]{0xFFD98A, 0xFFE9B8, 0xF7B26A, 0x9FD4F0}[r.i(4)];
            for (float yy = 2; yy < h - 1.5f; yy += 2.4f) for (float xx = x - w / 2 + 1.1f; xx < x + w / 2 - 0.8f; xx += 1.9f) if (r.chance(0.5f))
                m.quad(xx - 0.45f, yy, z + 0.04f, xx + 0.45f, yy, z + 0.04f, xx + 0.45f, yy + 1.2f, z + 0.04f, xx - 0.45f, yy + 1.2f, z + 0.04f, lit, lit);
            m.kind = 255;
            if (!back && r.chance(0.5f)) { m.lathe(x, h, z - 4, 9, 0x6A5A58, 0x7A6A66, 0, 1.5f, 2.6f, 1.5f); m.lathe(x, h + 2.6f, z - 4, 9, 0x4A4350, 0x4A4350, 0, 1.7f, 1.1f, 0.01f); }
        }
        // String lights along the far side.
        m.kind = 200;
        for (int i = 0; i < 60; i++) { float x = -36 + i * 72f / 59, sag = U.abs(U.sin(i * U.PI / 10)); m.blob(x, 7.2f - sag * 1.3f, -37.5f, 0.16f, 1, 6, 0xFFDFA0, 0xFFF4D8); }
        stars(140);
        m.kind = 255;
    }

    private void stars(int n) {
        m.kind = 200;
        for (int i = 0; i < n; i++) {
            float a = r.range(U.PI * 1.05f, U.PI * 1.95f), y = r.range(55, 190), rad = 245 - y * 0.35f, s = r.range(0.25f, 0.6f);
            float x = U.cos(a) * rad, z = U.sin(a) * rad;
            m.quad(x - s, y, z, x + s, y, z, x + s, y + 2 * s, z, x - s, y + 2 * s, z, 0xE6E9FF, 0xE6E9FF);
        }
        m.kind = 255;
    }

    private void arena() {
        sun[0] = 0.25f; sun[1] = 0.92f; sun[2] = 0.30f;
        skyTop = 0x142440; skyLow = 0x2E6C80; fog = 0x2F5F74; ink = 0x45609A; paper = 0xFFF0C0; grassA = 0x4F9C62; grassB = 0x428E58; outer = 0x3A8054; line = 0xFFF6E0; fogFar = 260;
        disc(-70, 84, 15, 0xF3E9C8);
        boards(U.mix(c0, 0xFFFFFF, 0.05f), 0xF5F5F0);
        stand(0, -Pitch.HW - 4.6f, 0, 1, 78, 13, 0.93f, 0x8F97A8, 0x30508C, true, 0xDDE3EC);
        for (int s = -1; s <= 1; s += 2) {
            stand(s * (Pitch.HL + 5), 0, -s, 0, 54, 11, 0.93f, 0x8F97A8, 0x30508C, true, 0xDDE3EC);
            floodlight(s * 47, -37, true); floodlight(s * 47, 37, true);
        }
        stars(90);
    }
}
