package farpost.gfx;

import farpost.Rng;
import farpost.U;
import farpost.sim.Goal;

/** The eight grounds: light, colours and everything around the pitch, built from code. */
public final class Place {
    public static final int COUNT = 8;
    public static final String[] NAMES = {"Lantern Bay", "Orchard Lane", "Kite Hill", "Old Foundry", "Saffron Fort", "Rooftop Nine", "Pine Lake", "The Crescent"};
    public static final String[] LINES = {
        "Boats, gulls and a lighthouse keeping watch.", "A village pitch between apple trees and stone walls.", "High, green and breezy, with the valley far below.",
        "Red brick and tall chimneys in late autumn light.", "Warm walls, tall palms and a low golden sun.", "Nine floors up, with the whole city switching on.",
        "Snow on the pines and colours in the sky.", "A great bowl of light. Everyone stayed for this."};
    static final int LEAF = 100, WATER = 150, GLOW = 200, GLASS = 210, PLAIN = 255;
    private static final int PLASTER = 1, BRICK = 2, TILES = 3, STONE = 4, PLANKS = 5, CONCRETE = 6, LAND = 7, PAINT = 8, BARK = 9, CLOTH = 10;

    public final int id;
    int skyTop, skyMid, skyLow, glow, sunCol, amb, ground, cloudCol = 0xFFFFFF, grassA, grassB, outer, line = 0xF7F6F0;
    float sunPow = 1, ambPow = 1, night, cloud = 0.45f, haze = 0.004f, aurora, snow;
    float[] sun = new float[3];
    /** Sound: crowd, birds, waves and wind, 0..1. */
    public float crowd = 0.3f, birds = 0.5f, waves;
    /** Drifting specks: 0 none, 1 petals, 2 leaves, 3 snow, 4 dust, 5 fireflies. */
    public int drift;
    /** Something flying or turning overhead: gulls, kites. */
    public int birdsCount;
    final Mesher near = new Mesher(), far = new Mesher();
    private Mesher m;
    private Rng r;
    /** Shirts in the crowd. */
    private int[] folk = {0xE8E2D4, 0xD9694A, 0x3E6FA3, 0xE8B04A, 0x5C8F6B, 0x7A5C8E, 0x31405C, 0xC9CED6, 0xB9483F};

    private final Crowd people;
    private int houseWall = PLASTER;

    private void of(int mat) { near.mat = far.mat = mat; }

    public Place(int id, Crowd people) {
        this.id = id; this.people = people;
        r = new Rng(900 + id * 17);
        m = far;
        switch (id) {
            case 0: bay(); break;
            case 1: orchard(); break;
            case 2: kite(); break;
            case 3: foundry(); break;
            case 4: fort(); break;
            case 5: rooftop(); break;
            case 6: lake(); break;
            default: crescent();
        }
        near.mat = 0; near.kind = 0;
        for (float i = -1.5f; i < 2; i++) near.pole(i * 11, 0, Goal.CATCH_Z - 0.05f, i * 11, Goal.CATCH_H, Goal.CATCH_Z - 0.05f, 0.04f, 6, 0x46505A);
    }

    private void light(float az, float el, int col, float pow, int amb, float ambPow, int ground) {
        sun[0] = U.sin(az) * U.cos(el); sun[1] = U.sin(el); sun[2] = -U.cos(az) * U.cos(el);
        sunCol = col; sunPow = pow; this.amb = amb; this.ambPow = ambPow; this.ground = ground;
    }
    /** The last minutes of sun, low in the given direction: the light of the icon and the title. */
    public void sunset(float az, float el) {
        light(az, el, 0xFF9E4A, 1.5f, 0x9FA9CC, 1.05f, 0xC08A60);
        sky(0x23437E, 0xE08A5E, 0xFFC36B, 0xFFD27A);
        cloud = 0.34f; cloudCol = 0xFFC9A0; night = 0; aurora = 0; birdsCount = 0; drift = 0;
    }
    private void sky(int top, int mid, int low, int glow) { skyTop = top; skyMid = mid; skyLow = low; this.glow = glow; }
    private void grass(int a, int b, int out) { grassA = a; grassB = b; outer = out; }

    private int vary(int c, float k) { float f = 1 + r.range(-k, k); return rgb((c >> 16 & 255) * f, (c >> 8 & 255) * f, (c & 255) * f); }
    private static int rgb(float a, float b, float c) { return U.clampi((int) a, 0, 255) << 16 | U.clampi((int) b, 0, 255) << 8 | U.clampi((int) c, 0, 255); }
    private static int dark(int c, float k) { return U.mix(c, 0x10141E, k); }

    // ------------------------------------------------------------------ pieces

    /** Far-off faces in a big stand: a rounded body and a head, forty triangles. */
    private void fan(float x, float y, float z) {
        int k = m.kind, c = vary(folk[r.i(folk.length)], 0.1f), skin = Look.SKIN[r.i(6)];
        m.kind = r.i(63);
        m.lathe(x, y + 0.36f, z, 5, dark(c, 0.2f), c, 0, 0.19f, 0.36f, 0.20f, 0.54f, 0.06f);
        m.lathe(x, y + 1.0f, z, 5, skin, Look.HAIR[r.i(6)], -0.12f, 0.05f, 0.02f, 0.125f, 0.13f, 0.04f);
        m.kind = k;
    }

    /** Someone near enough to have arms: pose 0 to 2 standing, 3 to 5 sitting. turn 0 looks along +z. */
    private void person(float x, float y, float z, boolean seated, float turn, int lod) {
        int k = m.kind;
        m.kind = r.i(63); m.mat = CLOTH;
        int top = vary(folk[r.i(folk.length)], 0.12f), legs = new int[]{0x2B3040, 0x3A4356, 0x6A5B4A, 0x4A4F58, 0x24304E}[r.i(5)];
        people.add(m, (seated ? 3 : 0) + r.i(3), lod, x, y, z, turn + r.range(-0.35f, 0.35f), r.range(0.92f, 1.05f), Look.SKIN[r.i(6)], Look.HAIR[r.i(6)], top, legs, r.chance(0.5f) ? 0xEDE8DC : 0x2A2C34, r.chance(0.35f) ? folk[r.i(folk.length)] : top);
        m.kind = k; m.mat = 0;
    }

    /** People along a line, with gaps. */
    private void folkLine(float x0, float z0, float x1, float z1, float density) {
        float l = U.dist(x0, z0, x1, z1);
        for (float d = 0; d < l; d += r.range(0.55f, 0.95f)) if (r.chance(density)) { float t = d / l, px = U.lerp(x0, x1, t), pz = U.lerp(z0, z1, t) + r.range(-0.25f, 0.25f); person(px, 0, pz, false, (float) Math.atan2(-px * 0.7f, 8 - pz), 0); }
    }

    /** A stepped stand. (cx, cz) is the middle of its front, (fx, fz) points at the pitch. */
    private void stand(float cx, float cz, float fx, float fz, float width, int rows, float fill, int concrete, int seat, int seat2, int roof) {
        float sx = -fz, sz = fx, step = 0.82f, rise = 0.46f, base = 0.9f;
        m.mat = CONCRETE;
        block(cx, cz, fx, fz, width, -0.15f, 0, 0, base + 0.55f, dark(concrete, 0.12f), concrete);
        for (int i = 0; i < rows; i++) {
            float d0 = i * step, y = base + i * rise;
            m.mat = CONCRETE;
            block(cx, cz, fx, fz, width, d0, d0 + step, 0, y, vary(concrete, 0.03f), concrete);
            m.mat = 0;
            int n = (int) (width / 0.62f);
            for (int k = 0; k < n; k++) {
                float s = (k - (n - 1) / 2f) * 0.62f;
                if (Math.abs(((s + width / 2) % 11.5f) - 5.75f) < 0.5f && width > 14) continue; // stairs
                float x = cx + sx * s - fx * (d0 + 0.45f), z = cz + sz * s - fz * (d0 + 0.45f);
                int sc = ((k / 7 + i / 3) & 1) == 0 ? seat : seat2;
                if (rows > 8) { m.quad(x - sx * 0.22f - fx * 0.1f, y + 0.02f, z - sz * 0.22f - fz * 0.1f, x + sx * 0.22f - fx * 0.1f, y + 0.02f, z + sz * 0.22f - fz * 0.1f, x + sx * 0.22f - fx * 0.2f, y + 0.6f, z + sz * 0.22f - fz * 0.2f, x - sx * 0.22f - fx * 0.2f, y + 0.6f, z - sz * 0.22f - fz * 0.2f, sc, sc); }
                else m.box(x - 0.21f, y, z - 0.16f, x + 0.21f, y + 0.36f, z + 0.16f, sc);
                if (r.chance(fill)) { if (rows > 8 && (i > 2 || cz > 10)) fan(x + fx * 0.05f, y + 0.02f, z + fz * 0.05f); else person(x - fx * 0.02f, y + 0.36f, z - fz * 0.02f, true, (float) Math.atan2(fx, fz), rows > 6 || cz > 20 || i > 1 ? 1 : 0); }
            }
        }
        if (roof != 0) {
            float back = rows * step + 0.4f, top = base + rows * rise + 3.4f, front = top + 1.5f;
            float[] a = at(cx, cz, fx, fz, -width / 2 - 0.6f, back), b = at(cx, cz, fx, fz, width / 2 + 0.6f, back), c = at(cx, cz, fx, fz, width / 2 + 0.6f, -1.6f), d = at(cx, cz, fx, fz, -width / 2 - 0.6f, -1.6f);
            m.quad(a[0], top, a[1], b[0], top, b[1], c[0], front, c[1], d[0], front, d[1], roof, U.mix(roof, 0xFFFFFF, 0.12f));
            m.quad(a[0], top - 0.22f, a[1], b[0], top - 0.22f, b[1], c[0], front - 0.22f, c[1], d[0], front - 0.22f, d[1], dark(roof, 0.45f), dark(roof, 0.3f));
            m.quad(d[0], front - 0.22f, d[1], c[0], front - 0.22f, c[1], c[0], front, c[1], d[0], front, d[1], U.mix(roof, 0xFFFFFF, 0.4f), U.mix(roof, 0xFFFFFF, 0.4f));
            int n = Math.max(2, (int) (width / 9));
            for (int i = 0; i <= n; i++) { float[] q = at(cx, cz, fx, fz, U.lerp(-width / 2, width / 2, i / (float) n), back - 0.2f); m.pole(q[0], 0, q[1], q[0], top, q[1], 0.12f, 6, dark(concrete, 0.3f)); float[] e = at(cx, cz, fx, fz, U.lerp(-width / 2, width / 2, i / (float) n), 1.2f); m.pole(q[0], top - 1.4f, q[1], e[0], front - 0.6f, e[1], 0.07f, 5, dark(concrete, 0.3f)); }
            m.quad(a[0], 0, a[1], b[0], 0, b[1], b[0], top, b[1], a[0], top, a[1], dark(concrete, 0.25f), dark(concrete, 0.1f));
        }
    }

    private static float[] at(float cx, float cz, float fx, float fz, float s, float d) { return new float[]{cx - fz * s - fx * d, cz + fx * s - fz * d}; }

    /** A box in the frame of a stand: across width, from depth d0 to d1 behind the front, y0 to y1. */
    private void block(float cx, float cz, float fx, float fz, float w, float d0, float d1, float y0, float y1, int side, int top) {
        float[] a = at(cx, cz, fx, fz, -w / 2, d0), b = at(cx, cz, fx, fz, w / 2, d0), c = at(cx, cz, fx, fz, w / 2, d1), d = at(cx, cz, fx, fz, -w / 2, d1);
        m.quad(b[0], y0, b[1], a[0], y0, a[1], a[0], y1, a[1], b[0], y1, b[1], dark(side, 0.12f), side);
        m.quad(a[0], y1, a[1], d[0], y1, d[1], c[0], y1, c[1], b[0], y1, b[1], top, top);
        m.quad(a[0], y0, a[1], d[0], y0, d[1], d[0], y1, d[1], a[0], y1, a[1], dark(side, 0.2f), side);
        m.quad(b[0], y0, b[1], c[0], y0, c[1], c[0], y1, c[1], b[0], y1, b[1], dark(side, 0.2f), side);
    }

    private void boards(int a, int b, int edge) {
        m.mat = PAINT;
        for (int i = -7; i < 7; i++) {
            float x0 = i * 3.4f, z = Goal.BOARDS_Z;
            int c = (i & 1) == 0 ? a : b;
            m.box(x0 + 0.02f, 0.06f, z - 0.10f, x0 + 3.38f, Goal.BOARDS_H, z, c, edge);
            // A plain woven motif instead of adverts.
            int k = U.mix(c, 0xFFFFFF, 0.28f);
            for (int q = 0; q < 4; q++) { float x = x0 + 0.55f + q * 0.76f, y = 0.5f; m.quad(x - 0.2f, y, z + 0.012f, x, y - 0.2f, z + 0.012f, x + 0.2f, y, z + 0.012f, x, y + 0.2f, z + 0.012f, k, k); }
        }
        for (int s = -1; s <= 1; s += 2) for (int i = 0; i < 11; i++) { float z = 1 + i * 3.8f, x = s * 29.5f; m.box(x - 0.05f, 0.06f, z, x + 0.05f, 0.85f, z + 3.7f, (i & 1) == 0 ? a : b, edge); }
        m.mat = 0;
    }

    private void fence(float x0, float z0, float x1, float z1, float h, int c, int rails) {
        float l = U.dist(x0, z0, x1, z1);
        int n = Math.max(1, Math.round(l / 2.6f));
        m.mat = PLANKS;
        for (int i = 0; i <= n; i++) { float t = i / (float) n, x = U.lerp(x0, x1, t), z = U.lerp(z0, z1, t); m.box(x - 0.07f, 0, z - 0.07f, x + 0.07f, h, z + 0.07f, vary(c, 0.06f)); }
        for (int k = 0; k < rails; k++) { float y = h * (0.9f - k * 0.38f); m.pole(x0, y, z0, x1, y, z1, 0.045f, 5, c); }
        m.mat = 0;
    }

    private void stoneWall(float x0, float z0, float x1, float z1, float h, int c) {
        float l = U.dist(x0, z0, x1, z1), dx = (x1 - x0) / l, dz = (z1 - z0) / l;
        m.mat = STONE;
        for (float d = 0; d < l; ) { float w = r.range(0.5f, 1.1f), q = Math.min(w, l - d), hh = h * r.range(0.9f, 1.08f); float mx = x0 + dx * (d + q / 2), mz = z0 + dz * (d + q / 2), hx = Math.abs(dx) * q / 2 + 0.22f * Math.abs(dz), hz = Math.abs(dz) * q / 2 + 0.22f * Math.abs(dx); int cc = vary(c, 0.10f); m.box(mx - hx, 0, mz - hz, mx + hx, hh, mz + hz, dark(cc, 0.1f), U.mix(cc, 0xFFFFFF, 0.1f)); d += w; }
        m.mat = 0;
    }

    /** Leaves over a rounded clump: many small folded blades that catch the light like the clump they sit on. */
    private void leaves(float x, float y, float z, float rad, float squash, int n, float size, int low, int high) {
        for (int i = 0; i < n; i++) {
            float ny = r.range(-0.75f, 1), a = r.range(0, U.TAU), h = U.sqrt(1 - ny * ny), nx = U.cos(a) * h, nz = U.sin(a) * h, d = rad * r.range(0.80f, 1.10f);
            float cx = x + nx * d, cy = y + ny * d * squash, cz = z + nz * d;
            // Two directions across the leaf, tipped at random.
            float tx = r.range(-1, 1), ty = r.range(-1, 0.4f), tz = r.range(-1, 1), dot = (tx * nx + ty * ny + tz * nz) * 0.7f;
            tx -= nx * dot; ty -= ny * dot; tz -= nz * dot;
            float l = size * r.range(0.7f, 1.3f) / Math.max(0.2f, U.sqrt(tx * tx + ty * ty + tz * tz)); tx *= l; ty *= l; tz *= l;
            float ux = ny * tz - nz * ty, uy = nz * tx - nx * tz, uz = nx * ty - ny * tx, w = 0.42f;
            int c = U.mix(low, high, U.clamp(0.5f + 0.5f * ny + r.range(-0.28f, 0.28f), 0, 1));
            int p = m.vert(cx - tx, cy - ty, cz - tz, nx, ny, nz, c), q = m.vert(cx + ux * w, cy + uy * w, cz + uz * w, nx, ny, nz, c), e = m.vert(cx + tx, cy + ty, cz + tz, nx, ny, nz, U.mix(c, high, 0.3f)), f = m.vert(cx - ux * w, cy - uy * w, cz - uz * w, nx, ny, nz, c);
            m.tri(p, q, e); m.tri(p, e, f);
        }
    }

    private void tree(float x, float z, float s, int leaf, int trunk, int fruit) {
        boolean close = z > -36 && z < 56;
        float lean = r.range(-0.2f, 0.2f) * s;
        m.mat = BARK;
        m.lathe(x, 0, z, 9, dark(trunk, 0.15f), trunk, 0, 0.32f * s, 0.12f * s, 0.24f * s, 0.5f * s, 0.18f * s, 1.5f * s, 0.15f * s);
        m.pole(x, 1.4f * s, z, x + lean, 3.0f * s, z, 0.14f * s, 8, trunk);
        for (int i = 0; i < 5; i++) { float a = i * 1.26f + 0.4f, y = (1.3f + 0.12f * i) * s; m.pole(x, y, z, x + U.cos(a) * 0.95f * s, y + 1.25f * s, z + U.sin(a) * 0.95f * s, 0.07f * s, 6, trunk); }
        m.mat = 0;
        int k = m.kind; m.kind = LEAF;
        for (int i = 0; i < 11; i++) {
            float a = i * 2.4f, d = i == 0 ? 0 : (0.75f + 0.55f * r.f()) * s, y = (3.3f + (i == 0 ? 0.8f : r.range(-0.55f, 0.75f))) * s, q = r.range(0.70f, 1.05f) * s, bx = x + U.cos(a) * d, bz = z + U.sin(a) * d;
            int c = vary(leaf, 0.10f), low = dark(c, 0.42f), high = U.mix(c, 0xFFF3A0, 0.24f);
            m.blob(bx, y, bz, q * 0.86f, 0.82f, 8, dark(c, 0.58f), dark(c, 0.18f));
            leaves(bx, y, bz, q, 0.84f, close ? 95 : 48, (close ? 0.135f : 0.19f) * (0.6f + 0.4f * s), low, high);
        }
        m.kind = k;
        if (fruit != 0) for (int i = 0; i < 26; i++) { float a = r.range(0, U.TAU), d = r.range(1.25f, 1.85f) * s; m.blob(x + U.cos(a) * d, r.range(2.6f, 4.0f) * s, z + U.sin(a) * d, 0.07f * s + 0.025f, 1, 7, dark(fruit, 0.3f), U.mix(fruit, 0xFFFFFF, 0.12f)); }
    }

    private void pine(float x, float z, float s, int leaf, float snowy) {
        m.mat = BARK; m.pole(x, 0, z, x, 1.2f * s, z, 0.16f * s, 7, 0x5A4334); m.mat = 0;
        int k = m.kind; m.kind = LEAF;
        int c = vary(leaf, 0.10f), c2 = U.mix(c, 0xF4F8FF, snowy);
        m.lathe(x, 0.9f * s, z, 8, dark(c, 0.62f), dark(c, 0.35f), 0, 1.0f * s, 5.2f * s, 0.03f);
        // Boughs in rings, drooping, each a pointed fan with snow lying along it.
        int rings = 13;
        for (int i = 0; i < rings; i++) {
            float t = i / (float) (rings - 1), y = (0.75f + 5.0f * t) * s, w = (1.85f * (1 - t) + 0.10f) * s * r.range(0.9f, 1.1f);
            int n = 6 + (int) (7 * (1 - t));
            float turn = r.range(0, U.TAU);
            for (int j = 0; j < n; j++) {
                float a = turn + j * U.TAU / n + r.range(-0.12f, 0.12f), cs = U.cos(a), sn = U.sin(a), l = w * r.range(0.82f, 1.12f), half = l * 0.30f + 0.05f * s, dr = l * r.range(0.30f, 0.44f);
                int g = vary(c, 0.09f), lit = snowy > 0.3f && r.chance(0.45f + snowy * 0.5f) ? U.mix(c2, 0xFFFFFF, 0.35f) : U.mix(g, 0xE8F4C8, 0.12f);
                int p = m.vert(x, y + 0.34f * s, z, cs * 0.3f, 0.95f, sn * 0.3f, dark(g, 0.35f));
                int q = m.vert(x + cs * l * 0.62f - sn * half, y - dr * 0.45f, z + sn * l * 0.62f + cs * half, cs * 0.5f - sn * 0.5f, 0.7f, sn * 0.5f + cs * 0.5f, g);
                int e = m.vert(x + cs * l, y - dr, z + sn * l, cs * 0.75f, 0.65f, sn * 0.75f, lit);
                int f = m.vert(x + cs * l * 0.62f + sn * half, y - dr * 0.45f, z + sn * l * 0.62f - cs * half, cs * 0.5f + sn * 0.5f, 0.7f, sn * 0.5f - cs * 0.5f, g);
                int o = m.vert(x + cs * l * 0.66f, y - dr * 0.10f, z + sn * l * 0.66f, cs * 0.35f, 0.93f, sn * 0.35f, lit);
                m.tri(p, q, o); m.tri(q, e, o); m.tri(e, f, o); m.tri(f, p, o);
            }
        }
        m.kind = k;
    }

    private void cypress(float x, float z, float s, int leaf) {
        m.mat = BARK; m.pole(x, 0, z, x, 0.8f * s, z, 0.12f * s, 6, 0x5E4632); m.mat = 0;
        int k = m.kind; m.kind = LEAF;
        m.lathe(x, 0.4f * s, z, 9, dark(leaf, 0.55f), dark(leaf, 0.2f), 0, 0.1f * s, 0.6f * s, 0.54f * s, 2.2f * s, 0.64f * s, 4.2f * s, 0.42f * s, 5.8f * s, 0.13f * s, 6.2f * s, 0);
        for (int i = 0; i < 9; i++) { float t = i / 8f, w = (0.30f + 0.42f * U.sin(0.5f + t * 2.3f)) * s; leaves(x, (0.8f + 5.3f * t) * s, z, w, 1.1f, 60, 0.12f * s, dark(leaf, 0.35f), U.mix(leaf, 0xFFF0B0, 0.2f)); }
        m.kind = k;
    }

    private void palm(float x, float z, float s, float lean) {
        float px = x, py = 0;
        int n = 9;
        for (int i = 1; i <= n; i++) { float t = i / (float) n, nx = x + lean * t * t * s, ny = 6.2f * t * s; m.mat = BARK; m.pole(px, py, z, nx, ny, z, (0.20f - 0.08f * t) * s, 7, (i & 1) == 0 ? 0xA47B52 : 0x8F6844); px = nx; py = ny; }
        m.mat = 0;
        int k = m.kind; m.kind = LEAF;
        for (int i = 0; i < 13; i++) {
            float a = i * U.TAU / 13 + r.range(-0.1f, 0.1f), c = U.cos(a), d = U.sin(a), len = r.range(2.3f, 2.9f) * s, up = r.range(0.2f, 0.75f);
            int g = vary(0x4E8B46, 0.12f);
            float lx = px, ly = py, lz = z;
            // A curving rib with separate leaflets hanging either side.
            int rib = 17;
            for (int j = 1; j <= rib; j++) {
                float t = j / (float) rib, nx = px + c * len * t, ny = py + (up * t * 1.6f - 2.1f * t * t) * s, nz = z + d * len * t, w = (0.62f * U.sin(Math.min(1, t * 0.90f + 0.14f) * U.PI) + 0.10f) * s;
                for (int side = -1; side <= 1; side += 2) {
                    float ox = -d * side, oz = c * side, tipx = nx + ox * w + c * w * 0.55f, tipy = ny - w * r.range(0.35f, 0.65f), tipz = nz + oz * w + d * w * 0.55f;
                    float hx = c * len / rib * 0.46f, hz = d * len / rib * 0.46f;
                    int g2 = vary(g, 0.10f), v0 = m.vert(nx - hx, ny, nz - hz, ox * 0.4f, 0.9f, oz * 0.4f, dark(g2, 0.25f)), v1 = m.vert(nx + hx, ny, nz + hz, ox * 0.4f, 0.9f, oz * 0.4f, g2), v2 = m.vert(tipx, tipy, tipz, ox * 0.6f, 0.75f, oz * 0.6f, U.mix(g2, 0xF6F0A0, 0.20f));
                    m.tri(v0, v1, v2);
                }
                m.pole(lx, ly, lz, nx, ny, nz, 0.022f * s, 3, 0x9AA85A);
                lx = nx; ly = ny; lz = nz;
            }
        }
        m.kind = k;
        for (int i = 0; i < 5; i++) m.blob(px + r.range(-0.25f, 0.25f), py - 0.15f, z + r.range(-0.25f, 0.25f), 0.15f * s, 1, 6, 0x9A5A2E, 0xC98544);
    }

    /** Four walls and a pitched roof along x or z, with windows and a door. */
    private void house(float x, float z, float w, float d, float h, int wall, int roof, boolean alongX, int glass) {
        m.mat = houseWall;
        m.box(x - w / 2, 0, z - d / 2, x + w / 2, h, z + d / 2, vary(wall, 0.03f), wall);
        m.mat = STONE; m.box(x - w / 2 - 0.06f, 0, z - d / 2 - 0.06f, x + w / 2 + 0.06f, 0.45f, z + d / 2 + 0.06f, dark(wall, 0.35f)); m.mat = TILES;
        float o = 0.35f, p = (alongX ? d : w) * 0.42f, t = h + p;
        int r2 = dark(roof, 0.12f);
        if (alongX) {
            m.quad(x - w / 2 - o, h - 0.1f, z + d / 2 + o, x + w / 2 + o, h - 0.1f, z + d / 2 + o, x + w / 2 + o, t, z, x - w / 2 - o, t, z, r2, roof);
            m.quad(x + w / 2 + o, h - 0.1f, z - d / 2 - o, x - w / 2 - o, h - 0.1f, z - d / 2 - o, x - w / 2 - o, t, z, x + w / 2 + o, t, z, r2, roof); m.mat = houseWall;
            for (int s = -1; s <= 1; s += 2) m.quad(x + s * w / 2, h, z + d / 2, x + s * w / 2, h, z - d / 2, x + s * w / 2, t - 0.05f, z, x + s * w / 2, t - 0.05f, z, wall, wall);
        } else {
            m.quad(x - w / 2 - o, h - 0.1f, z - d / 2 - o, x - w / 2 - o, h - 0.1f, z + d / 2 + o, x, t, z + d / 2 + o, x, t, z - d / 2 - o, r2, roof);
            m.quad(x + w / 2 + o, h - 0.1f, z + d / 2 + o, x + w / 2 + o, h - 0.1f, z - d / 2 - o, x, t, z - d / 2 - o, x, t, z + d / 2 + o, r2, roof);
            m.mat = houseWall;
            for (int s = -1; s <= 1; s += 2) m.quad(x - w / 2, h, z + s * d / 2, x + w / 2, h, z + s * d / 2, x, t - 0.05f, z + s * d / 2, x, t - 0.05f, z + s * d / 2, wall, wall);
        }
        m.mat = BRICK; m.box(x + w * 0.22f, h, z - 0.25f, x + w * 0.22f + 0.6f, t + 0.7f, z + 0.35f, 0xA0604A, 0x7A4A3C); m.box(x + w * 0.22f - 0.08f, t + 0.7f, z - 0.33f, x + w * 0.22f + 0.68f, t + 0.84f, z + 0.43f, 0x8A8478); m.mat = 0;
        int n = Math.max(2, (int) (w / 1.9f)), floors = Math.max(1, (int) (h / 2.6f));
        for (int s = -1; s <= 1; s += 2) for (int f = 0; f < floors; f++) for (int i = 0; i < n; i++) {
            float wx = x - w / 2 + (i + 0.5f) * w / n, wy = 1.0f + f * 2.6f, wz = z + s * (d / 2 + 0.03f);
            boolean door = f == 0 && i == n / 2;
            if (door) { m.mat = PLANKS; m.box(wx - 0.5f, 0, wz - 0.05f, wx + 0.5f, 2.05f, wz + 0.05f, dark(roof, 0.25f)); m.mat = 0; m.box(wx - 0.75f, 0, wz + s * 0.05f - 0.25f, wx + 0.75f, 0.16f, wz + s * 0.05f + 0.25f, 0xB8AE9C); m.box(wx - 0.62f, 2.05f, wz - 0.08f, wx + 0.62f, 2.22f, wz + 0.08f, 0xEFE8D8); continue; }
            m.box(wx - 0.52f, wy - 0.08f, wz - 0.05f, wx + 0.52f, wy + 1.2f, wz + 0.05f, 0xF3EEE2);
            int k = m.kind; m.kind = glass > 0 ? GLOW : GLASS;
            m.box(wx - 0.42f, wy, wz - 0.07f, wx + 0.42f, wy + 1.1f, wz + 0.07f, glass > 0 ? vary(glass, 0.08f) : 0x33485A);
            m.kind = k;
            // Glazing bars, sill and shutters.
            m.box(wx - 0.03f, wy, wz - 0.09f, wx + 0.03f, wy + 1.1f, wz + 0.09f, 0xF3EEE2); m.box(wx - 0.42f, wy + 0.62f, wz - 0.09f, wx + 0.42f, wy + 0.67f, wz + 0.09f, 0xF3EEE2); m.box(wx - 0.62f, wy - 0.16f, wz - 0.16f, wx + 0.62f, wy - 0.06f, wz + 0.16f, 0xDAD2C2);
            if (houseWall == PLASTER && w / n > 1.75f) { m.mat = PLANKS; int sh = U.mix(roof, 0x2F6E72, 0.75f); for (int q = -1; q <= 1; q += 2) m.box(wx + q * 0.74f - 0.20f, wy - 0.06f, wz - 0.07f, wx + q * 0.74f + 0.20f, wy + 1.18f, wz + 0.07f, sh); m.mat = 0; }
        }
    }

    /** A ridge of hills around part of the horizon. Angles from straight ahead (-z), clockwise. */
    private void ridge(float dist, float a0, float a1, float h, float rough, long seed, int low, int high, float base) {
        int n = (int) Math.max(8, (a1 - a0) * dist / 7), rows = 5;
        Rng q = new Rng(seed);
        float[] ph = new float[6];
        for (int i = 0; i < 6; i++) ph[i] = q.range(0, U.TAU);
        float[][][] g = new float[n + 1][rows + 1][3];
        for (int i = 0; i <= n; i++) {
            float a = U.lerp(a0, a1, i / (float) n), y = 0;
            // A ridge that goes all the way round runs into its own beginning.
            float join = a1 - a0 > 6.2f ? U.smooth(a1 - 1.1f, a1 - 0.15f, a) : 0;
            for (int k = 0; k < 6; k++) y += U.lerp(U.sin(a * (3 + k * 4.3f) + ph[k]), U.sin((a - U.TAU) * (3 + k * 4.3f) + ph[k]), join) / (1 + k * (1.6f - rough));
            y = h * (0.62f + 0.38f * U.clamp(y / 1.8f, -1, 1));
            float edge = a1 - a0 > 6.2f ? 1 : U.smooth(0, 0.12f, (a - a0) / (a1 - a0)) * U.smooth(1, 0.88f, (a - a0) / (a1 - a0));
            for (int j = 0; j <= rows; j++) { float t = j / (float) rows, d = dist + h * 1.3f * t + U.sin(a * 23 + j * 1.7f) * h * 0.16f * t * (1 - t) * 4 * rough; g[i][j][0] = U.sin(a) * d; g[i][j][1] = base + y * edge * (t * (1.55f - 0.55f * t)); g[i][j][2] = -U.cos(a) * d; }
        }
        // Smooth shading: the slope at each point comes from its neighbours.
        int first = m.nv;
        m.mat = LAND;
        for (int i = 0; i <= n; i++) for (int j = 0; j <= rows; j++) {
            float[] p0 = g[Math.max(0, i - 1)][j], p1 = g[Math.min(n, i + 1)][j], q0 = g[i][Math.max(0, j - 1)], q1 = g[i][Math.min(rows, j + 1)];
            float ax = p1[0] - p0[0], ay = p1[1] - p0[1], az = p1[2] - p0[2], bx = q1[0] - q0[0], by = q1[1] - q0[1], bz = q1[2] - q0[2];
            float nx = ay * bz - az * by, ny = az * bx - ax * bz, nz = ax * by - ay * bx, l = Math.max(1e-6f, U.sqrt(nx * nx + ny * ny + nz * nz)) * (ny < 0 ? -1 : 1);
            m.vert(g[i][j][0], g[i][j][1], g[i][j][2], nx / l, ny / l, nz / l, U.mix(low, high, j / (float) rows));
        }
        for (int i = 0; i < n; i++) for (int j = 0; j < rows; j++) { int a = first + i * (rows + 1) + j, b = a + rows + 1; m.tri(a, b, a + 1); m.tri(b, b + 1, a + 1); }
        m.mat = 0;
    }

    private void water(float x0, float z0, float x1, float z1, float y, int c) {
        int k = m.kind; m.kind = WATER;
        int n = 6;
        for (int i = 0; i < n; i++) for (int j = 0; j < n; j++) m.quad(U.lerp(x0, x1, i / (float) n), y, U.lerp(z1, z0, j / (float) n), U.lerp(x0, x1, (i + 1f) / n), y, U.lerp(z1, z0, j / (float) n), U.lerp(x0, x1, (i + 1f) / n), y, U.lerp(z1, z0, (j + 1f) / n), U.lerp(x0, x1, i / (float) n), y, U.lerp(z1, z0, (j + 1f) / n), c, c);
        m.kind = k;
    }

    private void boat(float x, float z, float s, int hull, int sail, float turn) {
        float c = U.cos(turn), d = U.sin(turn);
        for (int k = -1; k <= 1; k += 2) {
            float[][] p = {{-2.2f, 0.95f, 0.75f * k}, {1.2f, 0.85f, 0.85f * k}, {2.9f, 1.25f, 0}, {2.3f, 0, 0}, {1.0f, 0, 0.45f * k}, {-2.0f, 0, 0.45f * k}};
            for (int i = 0; i < 2; i++) { int a = i, b = i + 1, e = i == 0 ? 4 : 3, f = i == 0 ? 5 : 4; q4(x, z, s, c, d, p[a], p[b], p[e], p[f], hull); }
        }
        q4(x, z, s, c, d, new float[]{-2.2f, 0.95f, -0.75f}, new float[]{-2.2f, 0.95f, 0.75f}, new float[]{-2f, 0, 0.45f}, new float[]{-2f, 0, -0.45f}, dark(hull, 0.1f));
        q4(x, z, s, c, d, new float[]{-2.2f, 0.85f, -0.75f}, new float[]{-2.2f, 0.85f, 0.75f}, new float[]{1.2f, 0.8f, 0.85f}, new float[]{1.2f, 0.8f, -0.85f}, 0xC79B6A);
        if (sail != 0) {
            m.pole(x + 0.4f * s * c, 0.8f * s, z + 0.4f * s * d, x + 0.4f * s * c, 6.6f * s, z + 0.4f * s * d, 0.05f * s, 5, 0x8A6A4A);
            q4(x, z, s, c, d, new float[]{0.3f, 1.5f, 0}, new float[]{-2.3f, 1.6f, 0.35f}, new float[]{0.3f, 6.4f, 0}, new float[]{0.3f, 6.4f, 0}, sail);
            q4(x, z, s, c, d, new float[]{0.55f, 1.6f, 0}, new float[]{2.6f, 1.6f, 0.2f}, new float[]{0.5f, 5.6f, 0}, new float[]{0.5f, 5.6f, 0}, U.mix(sail, 0xFFFFFF, 0.4f));
        } else { m.box(x - 0.9f * s, 0.8f * s, z - 0.45f * s, x + 0.1f * s, 1.9f * s, z + 0.45f * s, 0xF2EDE0, 0xD9694A); }
    }

    private void q4(float x, float z, float s, float c, float d, float[] a, float[] b, float[] e, float[] f, int col) {
        m.quad(x + (a[0] * c - a[2] * d) * s, a[1] * s, z + (a[0] * d + a[2] * c) * s, x + (b[0] * c - b[2] * d) * s, b[1] * s, z + (b[0] * d + b[2] * c) * s,
            x + (e[0] * c - e[2] * d) * s, e[1] * s, z + (e[0] * d + e[2] * c) * s, x + (f[0] * c - f[2] * d) * s, f[1] * s, z + (f[0] * d + f[2] * c) * s, col, col);
    }

    private void floodlight(float x, float z, float h, int pole, boolean on) {
        m.pole(x, 0, z, x, h, z, 0.22f, 8, pole);
        float dx = -x, dz = 16 - z, l = U.len(dx, dz); dx /= l; dz /= l;
        int k = m.kind;
        for (int i = 0; i < 3; i++) for (int j = -2; j <= 2; j++) {
            float cx = x - dz * j * 0.72f + dx * 0.25f, cz = z + dx * j * 0.72f + dz * 0.25f, cy = h - 0.3f + i * 0.62f;
            m.kind = PLAIN; m.blob(cx - dx * 0.1f, cy, cz - dz * 0.1f, 0.33f, 0.85f, 7, dark(pole, 0.2f), pole);
            m.kind = on ? GLOW : PLAIN; m.blob(cx + dx * 0.08f, cy - 0.03f, cz + dz * 0.08f, 0.27f, 0.85f, 7, on ? 0xFFF6DC : 0xD5DCE2, on ? 0xFFFDF2 : 0xE8EDF0);
        }
        m.kind = k;
    }

    /** A string of flags or lights between two points. */
    private void string(float x0, float y0, float z0, float x1, float y1, float z1, int n, int[] cols, boolean lamps) {
        float px = x0, py = y0, pz = z0, sag = U.dist(x0, z0, x1, z1) * 0.06f;
        for (int i = 1; i <= n; i++) {
            float t = i / (float) n, x = U.lerp(x0, x1, t), y = U.lerp(y0, y1, t) - sag * 4 * t * (1 - t), z = U.lerp(z0, z1, t);
            m.pole(px, py, pz, x, y, z, 0.012f, 3, 0x4A4640);
            if (i < n) {
                if (lamps) { int k = m.kind; m.kind = GLOW; m.blob(x, y - 0.12f, z, 0.11f, 1.1f, 7, 0xFFD489, 0xFFEBC0); m.kind = k; }
                else { int k = m.kind; m.kind = LEAF; int c = cols[i % cols.length]; m.quad(x - 0.17f, y, z, x + 0.17f, y, z, x, y - 0.42f, z, x, y - 0.42f, z, c, dark(c, 0.1f)); m.kind = k; }
            }
            px = x; py = y; pz = z;
        }
    }

    private void bush(float x, float z, float s, int c) {
        int k = m.kind; m.kind = LEAF;
        for (int i = 0; i < 4; i++) { int q = vary(c, 0.1f); m.blob(x + r.range(-0.6f, 0.6f) * s, 0.4f * s, z + r.range(-0.4f, 0.4f) * s, 0.5f * s, 0.85f, 8, dark(q, 0.55f), dark(q, 0.2f)); leaves(x + r.range(-0.6f, 0.6f) * s, 0.42f * s, z + r.range(-0.4f, 0.4f) * s, r.range(0.5f, 0.68f) * s, 0.85f, 70, 0.10f, dark(q, 0.35f), U.mix(q, 0xFFF3B0, 0.22f)); }
        m.kind = k;
    }

    private void bench(float x, float z, int c) { m.mat = PLANKS; m.box(x - 1.3f, 0.42f, z - 0.2f, x + 1.3f, 0.5f, z + 0.2f, c); m.box(x - 1.2f, 0, z - 0.15f, x - 1.05f, 0.42f, z + 0.15f, dark(c, 0.3f)); m.box(x + 1.05f, 0, z - 0.15f, x + 1.2f, 0.42f, z + 0.15f, dark(c, 0.3f)); m.mat = 0; }

    // ------------------------------------------------------------------ grounds

    private void bay() {
        light(0.62f, 0.30f, 0xFFDDAE, 2.7f, 0x9FBBD6, 0.62f, 0x6F6A48);
        sky(0x4C86B4, 0x9CC3D2, 0xFBE3BC, 0xFFCF8E); cloud = 0.44f; haze = 0.0062f;
        grass(0x56743A, 0x64833F, 0xC2A878); waves = 0.7f; birds = 0.25f; crowd = 0.25f; birdsCount = 7;
        water(-420, -460, 420, -34, -0.35f, 0x1F7E98);
        ridge(330, -1.5f, -0.25f, 34, 0.5f, 4, 0x5F8F84, 0x8FB49A, -1); ridge(380, 0.35f, 1.5f, 46, 0.4f, 9, 0x6E9A95, 0xA3BFB0, -1);
        // Quay, lighthouse and its rock.
        m.box(-90, -0.6f, -34.6f, 90, 0.12f, -33.2f, 0xB9AE98, 0xCFC5AE);
        m.blob(15.5f, -0.5f, -72, 12, 0.32f, 12, 0x6E6A62, 0x9A9484);
        of(PLASTER); m.lathe(15.5f, 2.8f, -72, 18, 0xF6F1E6, 0xF6F1E6, 0, 2.7f, 5, 2.35f); m.lathe(15.5f, 7.8f, -72, 18, 0xD9573F, 0xD9573F, 0, 2.35f, 4.4f, 2.05f); m.lathe(15.5f, 12.2f, -72, 18, 0xF6F1E6, 0xF6F1E6, 0, 2.05f, 4.4f, 1.75f);
        m.lathe(15.5f, 16.6f, -72, 18, 0x3A4454, 0x3A4454, 0, 1.75f, 0.1f, 2.5f, 0.45f, 2.5f, 0.46f, 1.4f); m.kind = GLOW; m.lathe(15.5f, 17.1f, -72, 14, 0xFFF0B8, 0xFFF7DA, 0, 1.25f, 2, 1.25f); m.kind = PLAIN;
        m.lathe(15.5f, 19.1f, -72, 18, 0xD9573F, 0xB9452F, 0, 1.75f, 0.9f, 1.0f, 1.5f, 0.1f, 2.2f, 0.05f, 2.2f, 0); of(0);
        boat(-13, -52, 1.25f, 0xF2EDE0, 0xE8B04A, 0.4f); boat(-30, -80, 1.8f, 0x2F6E8E, 0xF6F1E6, 2.7f); boat(3, -118, 2.2f, 0xD9694A, 0xF6F1E6, 0.2f); boat(36, -58, 1.3f, 0x3E6FA3, 0, 0.9f); boat(-52, -60, 1.5f, 0xD9694A, 0, -0.5f); boat(52, -96, 2f, 0xF2EDE0, 0xD9694A, 2.4f);
        for (int i = 0; i < 9; i++) { float x = -36 + i * 9; m.pole(x, -1, -34.8f, x, 0.75f, -34.8f, 0.17f, 7, 0x7A5C42); }
        for (int s = -1; s <= 1; s += 2) palm(s * 11.2f, -14.5f, 1.05f, s * 1.0f);
        palm(-22, -17, 1.2f, 1.2f); palm(24, -18, 1.15f, -1.4f); palm(-34, -13, 1, 0.8f); palm(36, -12, 1.1f, -0.7f);
        houseWall = PLANKS;
        // Beach huts.
        int[] hut = {0xF2A24B, 0x3F8FA8, 0xE86F53, 0xF3E4C2, 0x5DA58C};
        for (int i = 0; i < 9; i++) { float x = -36 + i * 9 + (i > 3 ? 4.5f : 0); if (Math.abs(x) < 7) continue; house(x, -25, 3, 3, 2.4f, hut[i % 5], U.mix(hut[(i + 2) % 5], 0xFFFFFF, 0.25f), false, 0); }
        m = near; boards(0x2C7F93, 0xF3E7CE, 0xFBF6EA); folkLine(-14, -7.2f, 14, -7.2f, 0.55f); folkLine(-30.8f, 4, -30.8f, 38, 0.35f); folkLine(30.8f, 4, 30.8f, 38, 0.35f);
        m = far; string(-11, 6.0f, -14, 11, 6.0f, -14, 26, new int[]{0xE86F53, 0xF6E3B4, 0x3F8FA8, 0xF2A24B}, false);
        houseWall = PLASTER;
        // The far end, seen when keeping goal: old town over the water.
        for (int i = 0; i < 13; i++) house(-48 + i * 8, 62 + r.range(-3, 5), r.range(5.5f, 7.5f), 6, r.range(4.5f, 9.5f), new int[]{0xF6E9CF, 0xF1C99A, 0xF7F2E8, 0xE9B09A, 0xBFD8D2}[i % 5], new int[]{0xC8643F, 0xB9573A, 0xD07A4C}[i % 3], (i & 1) == 0, 0);
        house(9, 72, 5, 5, 15, 0xF7F2E8, 0x3F8FA8, false, 0);
        for (int i = 0; i < 8; i++) palm(-38 + i * 11, 50, r.range(0.9f, 1.2f), r.range(-1, 1));
        ridge(150, 2.0f, 4.3f, 30, 0.4f, 21, 0x6F9E6C, 0x9CBF86, 0);
        folkLine(-20, 47, 20, 47, 0.4f);
    }

    private void orchard() {
        light(-1.45f, 0.52f, 0xFFEBC8, 2.6f, 0xA6C4E4, 0.62f, 0x6E7444);
        sky(0x3F7DBA, 0x92BEDD, 0xE6EBDD, 0xFFE3B0); cloud = 0.50f; haze = 0.004f;
        grass(0x567A34, 0x66893C, 0x6E8C42); birds = 1; crowd = 0.2f; drift = 1; birdsCount = 4;
        ridge(240, -1.8f, 1.8f, 34, 0.25f, 5, 0x7DAE62, 0xA9CB85, 0); ridge(130, -1.4f, -0.1f, 15, 0.2f, 12, 0x6FA553, 0x93C06C, 0); ridge(140, 0.15f, 1.5f, 17, 0.2f, 15, 0x78AC58, 0x9CC574, 0);
        // Church.
        of(STONE); houseWall = STONE;
        m.box(-12.5f, 0, -58, -4.5f, 6, -46, 0xD8CDB4, 0xD8CDB4); house(-8.5f, -52, 8, 12, 6, 0xDDD2BA, 0x7A6A62, false, 0); houseWall = PLASTER; of(STONE);
        m.box(-10.4f, 0, -47, -6.6f, 13, -43.2f, 0xD8CDB4, 0xCFC3A8); of(TILES); m.lathe(-8.5f, 13, -45.1f, 4, 0x6E6058, 0x857468, 0, 3.1f, 7.5f, 0.05f); of(0); m.box(-9.3f, 9.6f, -43.15f, -7.7f, 11.4f, -43.05f, 0xF5F0E2); 
        m.box(-8.55f, 10.5f, -43.05f, -8.45f, 11.15f, -43, 0x23283C); m.box(-8.5f, 10.45f, -43.05f, -8.05f, 10.56f, -43, 0x23283C);
        for (int i = 0; i < 12; i++) { float a = i * U.TAU / 12, x = -8.5f + U.cos(a) * 0.70f, y = 10.5f + U.sin(a) * 0.70f, q = i % 3 == 0 ? 0.09f : 0.05f; m.box(x - q, y - q, -43.05f, x + q, y + q, -43, 0x23283C); }
        for (int i = 0; i < 24; i++) { float a = i * U.TAU / 24, b = (i + 1) * U.TAU / 24; m.pole(-8.5f + U.cos(a) * 0.95f, 10.5f + U.sin(a) * 0.95f, -43, -8.5f + U.cos(b) * 0.95f, 10.5f + U.sin(b) * 0.95f, -43, 0.06f, 4, 0x23283C); }
        m.mat = LAND; m.quad(-190, -0.03f, -31, 190, -0.03f, -31, 190, -0.03f, -190, -190, -0.03f, -190, 0x7DB55A, 0x7DB55A); m.mat = 0;

        int[] walls = {0xF3E9D2, 0xE6D3AE, 0xF0DDC8};
        house(8, -46, 9, 6.5f, 5.2f, walls[0], 0xB5643F, true, 0); house(21, -50, 8, 7, 5.4f, walls[1], 0x9C5A44, true, 0); house(-25, -48, 9, 7, 5.2f, walls[2], 0xA8694A, true, 0); house(36, -44, 8, 6, 3, walls[0], 0xB5643F, true, 0); house(-39, -42, 8, 6, 5.2f, walls[1], 0x8F5A48, true, 0);
        for (int i = 0; i < 9; i++) { float x = -40 + i * 10 + r.range(-1, 1); tree(x, -19 + r.range(-1, 1), r.range(0.95f, 1.2f), 0x5E9E42, 0x6E5138, (i & 1) == 0 ? 0xD8412F : 0xE8B23F); }
        for (int i = 0; i < 9; i++) tree(-36 + i * 10 + r.range(-1.5f, 1.5f), -29 + r.range(-1.5f, 1.5f), r.range(1.0f, 1.35f), 0x6BA84B, 0x6E5138, (i & 1) == 0 ? 0xE8B23F : 0xD8412F);
        m = near; stoneWall(-31, -10.6f, 31, -10.6f, 1.0f, 0xB4A992); boards(0x3F7D4E, 0xF3EAD3, 0xFBF6EA); folkLine(-13, -8.2f, 13, -8.2f, 0.5f); bench(-9, -7.0f, 0x8B6A48); bench(9, -7.0f, 0x8B6A48);
        stoneWall(-33, -10, -33, 46, 1, 0xB4A992); stoneWall(33, -10, 33, 46, 1, 0xB4A992); folkLine(-31, 4, -31, 38, 0.25f); folkLine(31, 4, 31, 38, 0.25f);
        m = far; stoneWall(-33, 47, 33, 47, 1, 0xB4A992);
        for (int i = 0; i < 10; i++) tree(-42 + i * 9.3f, 54 + r.range(-2, 3), r.range(1, 1.4f), i % 3 == 0 ? 0xE9A9B5 : 0x64A447, 0x6E5138, 0);
        house(-14, 66, 10, 7, 5.4f, walls[0], 0xB5643F, true, 0); house(12, 70, 12, 8, 4.2f, 0xA84F3C, 0x6E5A50, true, 0); m.lathe(25, 0, 68, 14, 0xC9B79A, 0xB9A586, 0, 3, 10, 2.6f, 10.1f, 3, 13, 0.1f);
        ridge(170, 1.9f, 4.4f, 30, 0.25f, 31, 0x79AC5C, 0xA5C983, 0);
        for (int s = -1; s <= 1; s += 2) for (int i = 0; i < 5; i++) tree(s * (40 + r.range(0, 6)), 2 + i * 10, r.range(1, 1.3f), 0x5E9E42, 0x6E5138, 0xD8412F);
    }

    private void kite() {
        light(2.05f, 0.70f, 0xFFF3DC, 2.5f, 0x9CC2EE, 0.62f, 0x6C7A48);
        sky(0x2A6DB4, 0x79B0DE, 0xD3E4EA, 0xFFF0D0); cloud = 0.56f; haze = 0.0030f;
        grass(0x527636, 0x60863E, 0x67863F); birds = 0.6f; crowd = 0.15f; drift = 1;
        ridge(420, -3.2f, 3.2f, 150, 0.9f, 8, 0x6F8FA8, 0xEEF4F8, -30); ridge(250, -2f, 2f, 62, 0.6f, 3, 0x5E9468, 0x86AE86, -20); ridge(130, -1.6f, 1.6f, 20, 0.25f, 14, 0x63A552, 0x8CC26C, -7);
        // Terraces stepping away below, a windmill on the next rise.
        for (int i = 0; i < 7; i++) { float z = -26 - i * 7; int c = (i & 1) == 0 ? 0x7DBB5C : 0x92C766; m.box(-70, -2 - i * 1.3f, z - 7, 70, -0.6f - i * 1.3f, z, 0x8F7F5E, c); }
        m.lathe(-10.5f, -3, -48, 14, 0xF4EDDC, 0xF4EDDC, 0, 3.5f, 11, 2.4f, 11.3f, 2.7f, 13.6f, 1.2f, 14, 0); m.box(-11.2f, -3, -44.8f, -9.8f, 1, -44.4f, 0x7A5238);
        for (int i = 0; i < 4; i++) { float a = 0.5f + i * U.PI / 2, c = U.cos(a), s = U.sin(a); m.pole(-10.5f, 8.6f, -44.4f, -10.5f + c * 8, 8.6f + s * 8, -44.4f, 0.13f, 5, 0x7A5238); m.quad(-10.5f + c * 1.6f, 8.6f + s * 1.6f, -44.3f, -10.5f + c * 8, 8.6f + s * 8, -44.3f, -10.5f + c * 8 - s * 1.7f, 8.6f + s * 8 + c * 1.7f, -44.3f, -10.5f + c * 1.6f - s * 1.7f, 8.6f + s * 1.6f + c * 1.7f, -44.3f, 0xE86F53, 0xF6E3B4); }
        // Kites.
        int[] kc = {0xE4573D, 0xF2B441, 0x3E7FC0, 0x8E5FB0, 0xF4EDE0, 0x3FA08A};
        for (int i = 0; i < 9; i++) {
            float x = -34 + i * 8.6f + r.range(-2, 2), y = r.range(11, 24), z = r.range(-52, -30), s = r.range(1.0f, 1.7f); int c = kc[i % 6], d = kc[(i + 2) % 6];
            m.kind = LEAF;
            m.quad(x, y + 1.5f * s, z, x - s, y + 0.3f * s, z + 0.2f, x, y - 1.6f * s, z, x, y - 1.6f * s, z, c, c); m.quad(x, y + 1.5f * s, z, x + s, y + 0.3f * s, z + 0.2f, x, y - 1.6f * s, z, x, y - 1.6f * s, z, d, d);
            float tx = x, ty = y - 1.6f * s; for (int j = 0; j < 7; j++) { float nx = tx + U.sin(j * 1.1f + i) * 0.35f, ny = ty - 0.55f; m.pole(tx, ty, z, nx, ny, z, 0.03f, 3, 0xFFFFFF); m.quad(nx - 0.28f, ny + 0.1f, z, nx + 0.28f, ny - 0.1f, z, nx + 0.28f, ny + 0.12f, z, nx - 0.28f, ny - 0.12f, z, kc[(i + j) % 6], kc[(i + j) % 6]); tx = nx; ty = ny; }
            m.kind = PLAIN; m.pole(x, y, z, x * 0.8f, 1, z + 14, 0.008f, 3, 0xFFFFFF);
        }
        for (int i = 0; i < 18; i++) bush(-40 + i * 4.7f, -14 + r.range(-2, 2), r.range(0.8f, 1.3f), 0x5D9E48);
        for (int s = -1; s <= 1; s += 2) { cypress(s * 12, -17, 1.1f, 0x4C8A4C); cypress(s * 14.5f, -18, 0.9f, 0x4C8A4C); tree(s * 26, -18, 1.3f, 0x6BAA4C, 0x6E5138, 0); }
        m = near; fence(-32, -9.5f, 32, -9.5f, 1.1f, 0xF1E9D8, 2); boards(0xE4A63C, 0xF6F0E0, 0xFFFFFF); folkLine(-12, -8, 12, -8, 0.42f); fence(-33, -9, -33, 46, 1.1f, 0xF1E9D8, 2); fence(33, -9, 33, 46, 1.1f, 0xF1E9D8, 2); folkLine(-31.5f, 4, -31.5f, 38, 0.2f);
        m = far; fence(-33, 46, 33, 46, 1.1f, 0xF1E9D8, 2);
        for (int i = 0; i < 8; i++) tree(-42 + i * 12, 58 + r.range(-3, 4), r.range(1, 1.5f), 0x62A548, 0x6E5138, 0);
        house(-7, 64, 9, 6, 3.2f, 0xF4EDDC, 0xB5643F, true, 0); house(16, 68, 7, 6, 3.0f, 0xF4EDDC, 0x7E8E9E, true, 0);
        ridge(120, 1.9f, 4.4f, 22, 0.25f, 31, 0x63A552, 0x92C66E, -2); for (int i = 0; i < 12; i++) bush(-34 + i * 6, 48.5f, 1, 0x5D9E48);
    }

    private void foundry() {
        light(1.05f, 0.27f, 0xFFB673, 2.7f, 0x8F9FBE, 0.60f, 0x6A5538);
        sky(0x4E6F98, 0xA3A9AE, 0xF7CB94, 0xFFAE60); cloud = 0.52f; cloudCol = 0xFFEBD4; haze = 0.0105f;
        grass(0x5A7238, 0x687F40, 0x7D6B4C); crowd = 0.4f; birds = 0.3f; drift = 2; birdsCount = 5;
        int brick = 0xA5533C, b2 = 0x8E4634;
        of(BRICK);
        // The works: saw-tooth sheds, chimneys, a water tower.
        for (int i = 0; i < 9; i++) {
            float x = -45 + i * 10, z = -34, h = 7.5f; int c = (i & 1) == 0 ? brick : b2;
            m.box(x, 0, z - 14, x + 10, h, z, c, c);
            m.quad(x, h, z, x + 10, h, z, x + 10, h + 4, z, x + 10, h + 4, z, c, c); m.quad(x, h, z, x + 10, h + 4, z, x + 10, h + 4, z - 14, x, h, z - 14, 0x5E6A74, 0x76838C); m.quad(x + 10, h, z, x + 10, h, z - 14, x + 10, h + 4, z - 14, x + 10, h + 4, z, 0xB9D0D8, 0xDCEAEC);
            for (int k = 0; k < 3; k++) { float wx = x + 1.2f + k * 2.9f; m.box(wx, 2, z - 0.05f, wx + 2, 5.6f, z + 0.08f, 0xE2D6C0); m.kind = GLOW; m.box(wx + 0.15f, 2.15f, z - 0.02f, wx + 1.85f, 5.45f, z + 0.12f, (k + i) % 3 == 0 ? 0xFFC876 : 0x8FA9B4); m.kind = PLAIN; for (int q = 1; q < 4; q++) m.box(wx + 0.15f + q * 0.425f - 0.03f, 2.15f, z, wx + 0.15f + q * 0.425f + 0.03f, 5.45f, z + 0.15f, 0x4A4A50); m.box(wx, 3.75f, z, wx + 2, 3.85f, z + 0.15f, 0x4A4A50); }
        }
        float[][] ch = {{-9, -54, 27}, {13, -58, 32}, {-33, -52, 24}, {40, -56, 28}, {25, -70, 22}};
        for (float[] c : ch) { m.lathe(c[0], 0, c[1], 14, dark(brick, 0.1f), brick, 0, 1.9f, c[2], 1.15f); m.lathe(c[0], c[2] - 3, c[1], 14, 0xE9DFC8, 0xE9DFC8, 0, 1.34f, 1.1f, 1.30f); m.lathe(c[0], c[2], c[1], 14, 0x5A3A30, 0x4A302A, 0, 1.45f, 0.8f, 1.45f, 0.8f, 0.8f); }
        of(0);
        for (int i = 0; i < 4; i++) m.pole(3 + (i & 1) * 3.4f, 0, -49 - (i >> 1) * 3.4f, 3.3f + (i & 1) * 2.8f, 15, -49.3f - (i >> 1) * 2.8f, 0.14f, 5, 0x4D5560);
        m.lathe(4.7f, 15, -50.7f, 20, 0x4F7F86, 0x7FA9A8, 0, 0.4f, 0.9f, 2.3f, 1.2f, 2.45f, 4.6f, 2.45f, 4.7f, 2.6f, 6.0f, 0.2f);
        for (int i = 0; i < 8; i++) { float x = -38 + i * 11 + r.range(-1, 1); if (Math.abs(x) < 4) x += 6; tree(x, -17 + r.range(-2, 1), r.range(1.0f, 1.35f), new int[]{0xD98A34, 0xC4602E, 0xE0B040}[i % 3], 0x5A4334, 0); }
        ridge(260, -1.7f, 1.7f, 26, 0.3f, 6, 0x7F8C82, 0xA9ACA0, 0);
        m = near; boards(0x31485E, 0xC4602E, 0xE9DFC8); stand(-17, -8.5f, 0, 1, 15, 4, 0.6f, 0x9A9084, 0x31485E, 0xC4602E, 0); stand(17, -8.5f, 0, 1, 15, 4, 0.6f, 0x9A9084, 0xC4602E, 0x31485E, 0); folkLine(-8, -7.6f, 8, -7.6f, 0.75f);
        folkLine(-31, 4, -31, 38, 0.5f); folkLine(31, 4, 31, 38, 0.5f);
        m = far; for (int s = -1; s <= 1; s += 2) { floodlight(s * 24, -13, 15, 0x4D5560, true); floodlight(s * 31, 47, 15, 0x4D5560, true); m.mat = BRICK; for (int i = 0; i < 5; i++) { m.box(s * 40 - 5, 0, i * 10, s * 40 + 5, 7 + (i % 3) * 1.6f, i * 10 + 9.4f, (i & 1) == 0 ? brick : b2, 0x6E6A66); } m.mat = 0; }
        stand(0, 48, 0, -1, 44, 6, 0.6f, 0x9A9084, 0x31485E, 0xC4602E, 0x4D5A66);
        m.mat = BRICK;
        for (int i = 0; i < 10; i++) { float x = -50 + i * 11, h = r.range(9, 16); m.box(x, 0, 64, x + 9.5f, h, 76, (i & 1) == 0 ? b2 : brick, 0x6E6A66); for (int f = 0; f < (int) (h / 3) - 1; f++) for (int k = 0; k < 3; k++) { m.kind = GLOW; m.box(x + 1.2f + k * 2.8f, 2 + f * 3, 63.9f, x + 2.7f + k * 2.8f, 4 + f * 3, 64, r.chance(0.35f) ? 0xFFC876 : 0x7E939C); m.kind = PLAIN; } }
        m.lathe(-16, 0, 84, 14, dark(brick, 0.1f), brick, 0, 2, 30, 1.2f); m.lathe(18, 0, 88, 14, dark(brick, 0.1f), brick, 0, 2, 34, 1.2f); m.mat = 0;
    }

    private void fort() {
        light(-0.72f, 0.24f, 0xFFAE62, 2.8f, 0xA79CB4, 0.60f, 0x8A6236);
        sky(0x4C78A8, 0xDDB488, 0xFFD08A, 0xFFAA50); cloud = 0.36f; cloudCol = 0xFFE6CC; haze = 0.0090f;
        grass(0x5E783C, 0x6C8544, 0xC49A62); crowd = 0.45f; birds = 0.25f; drift = 4; birdsCount = 6;
        int wall = 0xE2AE6E, w2 = 0xD09A5C;
        ridge(300, -3.2f, 3.2f, 46, 0.5f, 7, 0xC89260, 0xE8BE8C, -4); ridge(180, -1.4f, 1.4f, 20, 0.3f, 17, 0xD6A468, 0xF0CC96, -2);
        of(STONE);
        // Fort wall with towers and a gate.
        for (int s = -1; s <= 1; s += 2) {
            float x0 = s > 0 ? 6 : -46, x1 = s > 0 ? 46 : -6;
            m.box(x0, 0, -31, x1, 7.5f, -28, w2, wall);
            for (float x = x0 + 0.3f; x < x1 - 1; x += 1.9f) m.box(x, 7.5f, -28.5f, x + 1.1f, 8.5f, -28, wall, wall);
            for (int i = 0; i < 7; i++) { float x = x0 + 3 + i * 5.6f; m.box(x - 0.35f, 3.2f, -28.05f, x + 0.35f, 5.2f, -27.95f, 0x6A4630); m.lathe(x, 5.2f, -28, 8, 0x6A4630, 0x6A4630, 0, 0.35f, 0.3f, 0.2f, 0.36f, 0); }
            tower(s * 7.6f, -28, 3.0f, 13.5f, wall, 0xC8643F); tower(s * 28, -29, 3.4f, 11, w2, 0x3E8C93); tower(s * 47, -29, 3.6f, 14, wall, 0xC8643F);
        }
        m.box(-5, 6.2f, -31, 5, 9.6f, -28, wall, wall); for (float x = -4.8f; x < 4; x += 1.9f) m.box(x, 9.6f, -28.6f, x + 1.1f, 10.6f, -28, wall, wall);
        for (int i = 0; i < 9; i++) { float a = U.PI * i / 8, x = U.cos(a) * 2.9f, y = 4.2f + U.sin(a) * 1.9f; m.box(x - 0.5f, y - 0.5f, -28.2f, x + 0.5f, y + 0.5f, -27.7f, (i & 1) == 0 ? 0x3E8C93 : 0xF3E3C2); }
        m.box(-5, 0, -30, -2.9f, 6.3f, -28, w2, wall); m.box(2.9f, 0, -30, 5, 6.3f, -28, w2, wall); m.box(-3, 0, -30.6f, 3, 6.3f, -30.2f, 0x7A4E34);
        of(PLASTER);
        // Domes behind.
        dome(-17, -48, 6, 9, 0xF3E3C2, 0x3E8C93); dome(16, -52, 7.5f, 11, 0xF3E3C2, 0xD9A23E); m.lathe(27, 0, -50, 12, 0xF0D9AE, 0xF3E3C2, 0, 1.5f, 19, 1.1f, 19.2f, 1.8f, 20, 1.8f, 20.1f, 0.9f, 22.5f, 0.9f, 25, 0.05f); m.lathe(-29, 0, -50, 12, 0xF0D9AE, 0xF3E3C2, 0, 1.5f, 16, 1.1f, 16.2f, 1.8f, 17, 1.8f, 17.1f, 0.9f, 19.5f, 0.9f, 22, 0.05f); of(0);
        for (int s = -1; s <= 1; s += 2) { palm(s * 11, -17, 1.25f, s * 0.8f); palm(s * 14.5f, -20, 1.0f, -s * 0.6f); palm(s * 23, -18, 1.3f, s); palm(s * 34, -16, 1.1f, -s); }
        m = near; boards(0x2F7F86, 0xF3E3C2, 0xD9A23E);
        for (int i = 0; i < 8; i++) { float x = -26.5f + i * 7.2f; if (Math.abs(x + 1.2f) < 4) continue; int c = new int[]{0xD9573F, 0xF3E3C2, 0x2F7F86, 0xE8A93A}[i % 4]; for (int k = 0; k < 4; k++) m.pole(x + (k & 1) * 4, 0, -12.5f + (k >> 1) * 2.6f, x + (k & 1) * 4, 2.6f, -12.5f + (k >> 1) * 2.6f, 0.05f, 5, 0x8A6242); for (int k = 0; k < 8; k++) m.quad(x - 0.3f + k * 0.575f, 2.5f, -9.4f, x + 0.275f + k * 0.575f, 2.5f, -9.4f, x + 0.275f + k * 0.575f, 3.3f, -12.8f, x - 0.3f + k * 0.575f, 3.3f, -12.8f, (k & 1) == 0 ? c : 0xFBF4E4, (k & 1) == 0 ? c : 0xFBF4E4); m.box(x, 0, -10.6f, x + 4, 0.9f, -10, 0xA87848, 0xC89A62); }
        folkLine(-15, -7.4f, 15, -7.4f, 0.7f); folkLine(-31, 4, -31, 38, 0.45f); folkLine(31, 4, 31, 38, 0.45f);
        m = far; for (int s = -1; s <= 1; s += 2) { m.mat = STONE; m.box(s * 37 - 1.5f, 0, -28, s * 37 + 1.5f, 6.5f, 56, w2, wall); m.mat = 0; for (int i = 0; i < 4; i++) palm(s * 33.5f, 4 + i * 12, r.range(1, 1.2f), -s * 0.7f); }
        m.mat = STONE; m.box(-38, 0, 54, 38, 7, 57, w2, wall); for (float x = -37.6f; x < 37; x += 1.9f) m.box(x, 7, 54, x + 1.1f, 8, 54.5f, wall, wall); tower(-20, 55, 3.4f, 13, wall, 0xC8643F); tower(20, 55, 3.4f, 13, wall, 0x3E8C93); m.mat = PLASTER; dome(0, 72, 8, 12, 0xF3E3C2, 0x3E8C93); m.mat = 0;
        for (int i = 0; i < 6; i++) palm(-27 + i * 11, 49, r.range(1, 1.3f), r.range(-1, 1)); folkLine(-24, 47, 24, 47, 0.5f);
    }

    private void tower(float x, float z, float rad, float h, int c, int roof) {
        m.lathe(x, 0, z, 16, dark(c, 0.12f), c, 0, rad * 1.12f, h * 0.2f, rad, h, rad * 0.94f, h + 0.05f, rad * 1.14f, h + 0.9f, rad * 1.14f, h + 0.92f, rad * 0.8f);
        for (int i = 0; i < 9; i++) { float a = i * U.TAU / 9; m.blob(x + U.cos(a) * rad * 1.05f, h + 1.25f, z + U.sin(a) * rad * 1.05f, 0.42f, 1.1f, 6, c, c); }
        m.lathe(x, h + 0.9f, z, 14, dark(roof, 0.1f), roof, 0, rad * 0.8f, 1.4f, rad * 0.74f, 2.4f, rad * 0.45f, 3.0f, 0.1f, 4.2f, 0.04f);
        for (int i = 0; i < 6; i++) { float a = i * U.TAU / 6 + 0.3f; m.box(x + U.cos(a) * rad * 0.97f - 0.25f, h * 0.6f, z + U.sin(a) * rad * 0.97f - 0.25f, x + U.cos(a) * rad * 0.97f + 0.25f, h * 0.6f + 1.2f, z + U.sin(a) * rad * 0.97f + 0.25f, 0x6A4630); }
    }

    private void dome(float x, float z, float rad, float h, int wall, int c) {
        m.box(x - rad, 0, z - rad, x + rad, h, z + rad, dark(wall, 0.1f), wall);
        m.lathe(x, h, z, 20, wall, wall, 0, rad * 0.86f, 1.4f, rad * 0.86f);
        m.lathe(x, h + 1.4f, z, 20, dark(c, 0.15f), U.mix(c, 0xFFFFFF, 0.15f), 0, rad * 0.88f, rad * 0.25f, rad * 0.93f, rad * 0.55f, rad * 0.82f, rad * 0.85f, rad * 0.5f, rad * 1.08f, rad * 0.14f, rad * 1.3f, 0.06f, rad * 1.5f, 0.02f);
    }

    private void rooftop() {
        light(-0.55f, 0.20f, 0xFF9A76, 1.9f, 0x7C82BE, 0.75f, 0x4A4668);
        sky(0x1E2A5E, 0x6E4F8A, 0xF59468, 0xFF9E62); cloud = 0.48f; cloudCol = 0xFFB59E; haze = 0.0042f; night = 0.18f;
        grass(0x39704C, 0x437C54, 0x3C4460); crowd = 0.35f; birds = 0; drift = 0;
        folk = new int[]{0xE8E2D4, 0xE86F53, 0x4A66B0, 0xE8B04A, 0x35A095, 0x9A5CA8, 0x2B3350, 0xC9CED6};
        of(CONCRETE);
        // The city, near blocks to far silhouettes.
        for (int ring = 0; ring < 3; ring++) for (int i = 0; i < 26; i++) {
            float a = (i + (ring & 1) * 0.5f) * U.TAU / 26, d = 62 + ring * 48 + r.range(-6, 10), x = U.sin(a) * d, z = 14 - U.cos(a) * d, w = r.range(6, 11) * (1 + ring * 0.3f), h = r.range(-6, 24 + ring * 17);
            int c = U.mix(new int[]{0x3C4470, 0x4C4A78, 0x59527E, 0x364066}[r.i(4)], 0x9A6E90, ring * 0.22f);
            m.box(x - w / 2, -40, z - w / 2, x + w / 2, h, z + w / 2, dark(c, 0.15f), U.mix(c, 0xFFB08A, 0.18f));
            if (r.chance(0.4f)) { m.pole(x, h, z, x, h + r.range(3, 8), z, 0.12f, 4, c); }
            else if (r.chance(0.5f)) m.box(x - w / 4, h, z - w / 4, x + w / 4, h + 2.5f, z + w / 4, dark(c, 0.1f), c);
            float ax = Math.abs(x), az = Math.abs(z - 14); boolean faceZ = az > ax * 0.6f, faceX = ax > az * 0.6f;
            float ws = ring == 0 ? 1.5f : 2.3f; int n = (int) (w / ws);
            m.kind = GLOW;
            for (float y = h - 2; y > Math.max(-14, h - 46); y -= ws * 1.35f) for (int k = 0; k < n; k++) {
                float o = -w / 2 + (k + 0.5f) * w / n, q = ws * 0.27f;
                if (faceZ && r.chance(0.42f)) { float zz = z + (z < 14 ? 1 : -1) * (w / 2 + 0.05f); int g = r.chance(0.8f) ? vary(0xFFCB83, 0.12f) : 0xA9D3F0; m.quad(x + o - q, y - q * 1.3f, zz, x + o + q, y - q * 1.3f, zz, x + o + q, y + q * 1.3f, zz, x + o - q, y + q * 1.3f, zz, g, g); }
                if (faceX && r.chance(0.42f)) { float xx = x + (x < 0 ? 1 : -1) * (w / 2 + 0.05f); int g = r.chance(0.8f) ? vary(0xFFCB83, 0.12f) : 0xA9D3F0; m.quad(xx, y - q * 1.3f, z + o - q, xx, y - q * 1.3f, z + o + q, xx, y + q * 1.3f, z + o + q, xx, y + q * 1.3f, z + o - q, g, g); }
            }
            m.kind = PLAIN;
        }
        // Our roof: parapet, tall net posts, water tank, planters, strings of lamps.
        int p = 0x5E6488;
        for (int s = -1; s <= 1; s += 2) { m.box(s * 36 - 0.4f, -1, -17, s * 36 + 0.4f, 1.2f, 52, p, 0x7C82A6); }
        m.box(-36, -1, -17.4f, 36, 1.2f, -16.6f, p, 0x7C82A6); m.box(-36, -1, 51.6f, 36, 1.2f, 52.4f, p, 0x7C82A6);
        for (int i = 0; i < 4; i++) m.pole(-15.4f + (i & 1) * 3, 0, -14.6f + (i >> 1) * 2.4f, -15.4f + (i & 1) * 3, 3, -14.6f + (i >> 1) * 2.4f, 0.12f, 5, 0x3A3F5C);
        of(0);
        m.lathe(-13.9f, 3, -13.4f, 16, 0x8A5A48, 0xA06A52, 0, 2.1f, 4, 2.05f, 4.05f, 2.35f, 5.8f, 0.1f);
        m.box(11, 0, -15.8f, 18, 3.6f, -12, 0x6A6E92, 0x8488AA); m.box(13, 0, -12.02f, 14.4f, 2.2f, -11.9f, 0xE86F53); m.kind = GLOW; m.box(15.4f, 1.3f, -12.02f, 17, 2.4f, -11.9f, 0xFFD489); m.kind = PLAIN; m.pole(17, 3.6f, -14, 17, 9, -14, 0.07f, 5, 0x3A3F5C); m.blob(16, 4.4f, -14, 0.9f, 0.8f, 10, 0xC9CED6, 0xE6E9EE);
        for (int i = 0; i < 8; i++) { float x = -29 + i * 8.2f; m.box(x - 1.2f, 0, -16, x + 1.2f, 0.7f, -14.9f, 0x8A5A48, 0x4A3A34); bush(x, -15.4f, 0.85f, 0x3F8A5E); }
        m = near; boards(0x3D4A86, 0xE86F53, 0xF6E3C4); folkLine(-10, -8.2f, 10, -8.2f, 0.7f); folkLine(-31, 4, -31, 38, 0.45f); folkLine(31, 4, 31, 38, 0.45f);
        for (int i = 0; i <= 10; i++) { float x = -20 + i * 4; m.pole(x, 0, -10.4f, x, 6.5f, -10.4f, 0.06f, 5, 0x2C3150); }
        for (int k = 1; k <= 3; k++) m.pole(-20, k * 2.15f, -10.4f, 20, k * 2.15f, -10.4f, 0.035f, 4, 0x2C3150);
        m = far; string(-20, 6.5f, -10.4f, 0, 6.5f, -10.4f, 16, null, true); string(0, 6.5f, -10.4f, 20, 6.5f, -10.4f, 16, null, true);
        for (int s = -1; s <= 1; s += 2) { floodlight(s * 21, -11, 9, 0x2C3150, true); floodlight(s * 30, 48, 9, 0x2C3150, true); }
        string(-30, 8, 48, 30, 8, 48, 34, null, true); folkLine(-22, 47, 22, 47, 0.5f); for (int i = 0; i < 7; i++) { float x = -27 + i * 9; m.box(x - 1.2f, 0, 49, x + 1.2f, 0.7f, 50, 0x8A5A48, 0x4A3A34); bush(x, 49.5f, 0.85f, 0x3F8A5E); }
    }

    private void lake() {
        light(-2.3f, 0.80f, 0xD4E2FF, 1.7f, 0x6E8CC8, 0.62f, 0x5C6E9C);
        sky(0x081230, 0x18305E, 0x3C6590, 0x9FC4F0); cloud = 0.22f; cloudCol = 0x6D86B4; haze = 0.0045f; night = 1; aurora = 1; snow = 1;
        grass(0x3E6E54, 0x487A5C, 0xCAD6EA); line = 0xFFD06A; crowd = 0.25f; birds = 0; waves = 0.3f; drift = 3; houseWall = PLANKS;
        folk = new int[]{0xD9573F, 0xE8B04A, 0x4A7FB0, 0xF2EDE0, 0x5C8F6B, 0xB05A7A};
        ridge(330, -3.2f, 3.2f, 105, 0.95f, 2, 0x4A6690, 0xDDE8F8, -10); ridge(190, -2.0f, 2.0f, 30, 0.4f, 11, 0x35557A, 0x86A2C4, -3);
        water(-160, -150, 160, -33, -0.15f, 0x274E7C);
        for (int i = 0; i < 34; i++) { float x = -62 + i * 3.8f; if (Math.abs(x) < 8.5f && i % 3 != 0) continue; pine(x + r.range(-1, 1), -19 + r.range(-6, 2) - (Math.abs(x) < 10 ? 6 : 0), r.range(1.0f, 1.9f), 0x2E6250, r.range(0.4f, 0.8f)); }
        // A cabin with lit windows, and a jetty.
        house(9.5f, -27, 7, 5, 3.4f, 0x7A5238, 0xEAF1FB, true, 0xFFCB83); m.box(-3.2f, 0, -46, -1.4f, 0.3f, -30, 0x6A4C38, 0x8A6A50);
        for (int i = 0; i < 24; i++) m.blob(r.range(-34, 34), -0.05f, r.range(-15, -11), r.range(0.8f, 2.0f), 0.32f, 9, 0xBFD0EA, 0xEEF4FD);
        m = near; boards(0x274E7C, 0xD9573F, 0xEAF1FB); folkLine(-12, -7.8f, 12, -7.8f, 0.5f); folkLine(-31, 4, -31, 38, 0.3f); folkLine(31, 4, 31, 38, 0.3f); fence(-32, -9.6f, 32, -9.6f, 1.1f, 0x7A5C48, 2);
        for (int i = 0; i < 13; i++) { float x = -30 + i * 5; m.blob(x, 1.15f, -9.6f, 0.13f, 0.6f, 6, 0xEEF4FD, 0xFFFFFF); }
        m = far; for (int s = -1; s <= 1; s += 2) { floodlight(s * 17, -12, 12, 0x3A4A66, true); floodlight(s * 30, 46, 12, 0x3A4A66, true); for (int i = 0; i < 14; i++) pine(s * (38 + r.range(0, 12)), -8 + i * 4.5f, r.range(1, 1.8f), 0x2E6250, r.range(0.4f, 0.8f)); }
        for (int i = 0; i < 26; i++) pine(-50 + i * 4 + r.range(-1, 1), 56 + r.range(0, 10), r.range(1.1f, 2f), 0x2E6250, r.range(0.4f, 0.8f));
        house(-12, 53, 8, 5, 3.4f, 0x7A5238, 0xEAF1FB, true, 0xFFCB83); house(14, 54, 7, 5, 3.2f, 0x8A5A40, 0xEAF1FB, true, 0xFFCB83); folkLine(-22, 47, 22, 47, 0.4f); string(-30, 7, 47.5f, 30, 7, 47.5f, 34, null, true);
        for (int i = 0; i < 20; i++) m.blob(r.range(-34, 34), -0.05f, r.range(48.5f, 52), r.range(0.8f, 2.0f), 0.32f, 9, 0xBFD0EA, 0xEEF4FD);
    }

    private void crescent() {
        light(2.6f, 1.0f, 0xFFF6E6, 2.3f, 0x8E9CD0, 0.62f, 0x586058);
        sky(0x090D26, 0x1A2450, 0x474680, 0xB9A6E0); cloud = 0.30f; cloudCol = 0x5C5F8E; haze = 0.0030f; night = 0.85f;
        grass(0x437A3A, 0x4F8843, 0x2C5A38); crowd = 1; birds = 0; drift = 0;
        folk = new int[]{0xF0A53A, 0xF6EEDC, 0x2B3A6B, 0xE86F53, 0x8FA6D8, 0xF0A53A, 0x2B3A6B};
        int con = 0x7E869E, a = 0x2B3A6B, b = 0xF0A53A, roof = 0xE9ECF4;
        m = near; boards(0x2B3A6B, 0xF0A53A, 0xF6EEDC);
        m = far;
        stand(0, -8.2f, 0, 1, 60, 15, 0.86f, con, a, b, 0);
        for (int s = -1; s <= 1; s += 2) { stand(s * 33, 19, -s, 0, 52, 11, 0.84f, con, a, b, 0); float k = 0.7071f; stand(s * 34.5f, -7, -s * k, k, 13, 12, 0.84f, con, b, a, 0); stand(s * 33.5f, 46.5f, -s * k, -k, 13, 12, 0.84f, con, b, a, 0); }
        stand(0, 49, 0, -1, 56, 13, 0.86f, con, b, a, 0);
        // A ring roof with a lit edge, and lights along it.
        int n = 56;
        float px = 0, pz = 0, qx = 0, qz = 0;
        for (int i = 0; i <= n; i++) {
            float t = i * U.TAU / n, c = U.cos(t), s = U.sin(t), ox = c * 51, oz = 20 + s * 49, ix = c * 38, iz = 20 + s * 35;
            if (i > 0) {
                m.quad(px, 11, pz, ox, 11, oz, ix, 15.2f, iz, qx, 15.2f, qz, 0x7E90D0, 0xB8C4F0); m.quad(px, 11.4f, pz, ox, 11.4f, oz, ix, 15.7f, iz, qx, 15.7f, qz, roof, roof);
                m.kind = GLOW; m.quad(qx, 15.2f, qz, ix, 15.2f, iz, ix, 15.55f, iz, qx, 15.55f, qz, 0xFFD79A, 0xFFE9C8); m.kind = PLAIN;
                m.quad(px, 0, pz, ox, 0, oz, ox, 11.4f, oz, px, 11.4f, pz, 0x2A3052, 0x3C4570);
            }
            px = ox; pz = oz; qx = ix; qz = iz;
            m.pole(ox, 11, oz, ix, 15.1f, iz, 0.14f, 4, 0x8088A6);
            if ((i & 1) == 0) { m.kind = GLOW; m.blob(ix * 1.01f, 14.9f, 20 + (iz - 20) * 1.01f, 0.42f, 0.8f, 8, 0xFFFDF2, 0xFFFFFF); m.kind = PLAIN; }
        }
        for (int s = -1; s <= 1; s += 2) { m.box(s * 15 - 4.5f, 10.2f, -21.5f, s * 15 + 4.5f, 14.6f, -21, 0x1A2040, 0x1A2040); m.kind = GLOW; m.box(s * 15 - 4.1f, 10.6f, -21.0f, s * 15 + 4.1f, 14.2f, -20.9f, 0x3B4F96, 0x5C74C8); m.kind = PLAIN; for (int i = 0; i < 5; i++) { m.kind = GLOW; m.box(s * 15 - 3.4f + i * 1.45f, 11.2f, -20.9f, s * 15 - 2.5f + i * 1.45f, 11.6f + (i * 7 % 5) * 0.45f, -20.8f, 0xF0A53A, 0xFFD79A); m.kind = PLAIN; } }
    }
}
