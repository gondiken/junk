package gh.gfx;

import gh.game.Platform;
import gh.sim.Ice;
import java.util.Random;

/** Draws the hall, the ice, the stones and the light that lies on the ice. */
public final class World {
    /** How a stone looks: pattern on top, glass colours, handle colour. */
    public static final class Cut {
        public final int pattern, main, second, handle;
        public Cut(int pattern, int main, int second, int handle) { this.pattern = pattern; this.main = main; this.second = second; this.handle = handle; }
    }

    /** Triangles gathered for one blend mode. */
    private static final class Batch {
        float[] v = new float[11 * 3000];
        int n, buf = -1;
        void put(float a) { if (n == v.length) v = java.util.Arrays.copyOf(v, n * 2); v[n++] = a; }
    }

    private static final int[] DECAL = {3, 2, 4, 2}, CAST = {3, 2, 4}, POS = {3}, WALL = {3, 2}, MESH = {3, 3};
    public static final float END = 17.6f, WIDE = 5f, NEAR = -9.8f;

    private final Platform files;
    private Gl gl;
    public Shaders sh;
    private int ground = -1, rose, end, bay, tops, noise, parts;
    private int loaded = -1;
    private int bIce, bWall, nWall, bBody, nBody, bHandle, nHandle, neck, bBand, nBand;
    private final Batch dark = new Batch(), light = new Batch(), over = new Batch(), cast = new Batch();
    private Batch into = dark;
    public final Camera cam = new Camera();
    /** The circle that counts: radius, colour, strength. */
    public float leadR, leadA;
    public int leadC;
    /** Overall light, 0 dark to 1. */
    public float glow = 1;
    public float time;
    public float reflect = 1;

    public World(Platform files) { this.files = files; }

    public void created(Gl g) {
        gl = g;
        sh = new Shaders(g);
        loaded = -1;
        dark.buf = light.buf = over.buf = cast.buf = -1;
        tops = tex("stones.jpg", false);
        parts = tex("parts.png", false);
        noise = noiseTex();
        float z0 = NEAR, z1 = END, x = WIDE;
        bIce = gl.buffer(new float[]{-x, 0, z0, x, 0, z0, x, 0, z1, -x, 0, z0, x, 0, z1, -x, 0, z1}, 18, false);
        walls();
        body();
    }

    public int noise() { return noise; }
    public int partsTexture() { return parts; }
    public int topsTexture() { return tops; }

    public int tex(String name, boolean repeat) {
        Pic p = files.picture(name);
        return gl.texture(p.w, p.h, p.rgba, repeat);
    }

    private int noiseTex() {
        int n = 256;
        byte[] o = new byte[n * n * 4];
        for (int c = 0; c < 4; c++) {
            float[] f = new float[n * n];
            Random r = new Random(7 + c);
            float amp = 1, sum = 0;
            for (int g = c == 0 ? 32 : 8; g <= 128; g *= 2) {
                float[] q = new float[g * g];
                for (int i = 0; i < q.length; i++) q[i] = r.nextFloat();
                for (int y = 0; y < n; y++) for (int x = 0; x < n; x++) {
                    float u = x * g / (float) n, v = y * g / (float) n;
                    int i = (int) u, j = (int) v;
                    float a = u - i, b = v - j;
                    a = a * a * (3 - 2 * a); b = b * b * (3 - 2 * b);
                    int i1 = (i + 1) % g, j1 = (j + 1) % g;
                    f[y * n + x] += amp * ((q[j * g + i] * (1 - a) + q[j * g + i1] * a) * (1 - b) + (q[j1 * g + i] * (1 - a) + q[j1 * g + i1] * a) * b);
                }
                sum += amp;
                amp *= 0.55f;
            }
            for (int i = 0; i < f.length; i++) o[i * 4 + c] = (byte) Math.max(0, Math.min(255, (int) ((((f[i] / sum) - 0.5f) * 1.7f + 0.5f) * 255)));
        }
        return gl.texture(n, n, o, true);
    }

    private void walls() {
        Batch b = new Batch();
        // End wall, then the bays of both sides, then the wall behind.
        quad5(b, -WIDE, 10, END, 0, 0, WIDE, 10, END, 1, 0, WIDE, 0, END, 1, 1, -WIDE, 0, END, 0, 1);
        for (int s = -1; s <= 1; s += 2)
            for (int i = 0; i < 6; i++) {
                float z1 = END - i * 4.6f, z0 = z1 - 4.6f;
                quad5(b, s * WIDE, 10, z0, 0, 0, s * WIDE, 10, z1, 1, 0, s * WIDE, 0, z1, 1, 1, s * WIDE, 0, z0, 0, 1);
            }
        nWall = b.n / 5;
        bWall = gl.buffer(b.v, b.n, false);
    }

    private static void quad5(Batch b, float... p) {
        int[] o = {0, 1, 2, 0, 2, 3};
        for (int i : o) for (int k = 0; k < 5; k++) b.put(p[i * 5 + k]);
    }

    /** The stone: a turned shape, its lead band, and the handle. */
    private void body() {
        float[][] prof = {{0.52f, 0.0f}, {0.66f, 0.015f}, {0.82f, 0.09f}, {0.94f, 0.20f}, {0.99f, 0.32f}, {1.0f, 0.38f}, {0.985f, 0.46f}, {0.93f, 0.57f}, {0.84f, 0.65f}, {0.72f, 0.70f}, {0.5f, 0.735f}, {0.25f, 0.75f}, {0.0f, 0.755f}};
        Batch b = new Batch();
        lathe(b, prof, 56);
        nBody = b.n / 6;
        bBody = gl.buffer(b.v, b.n, false);
        b = new Batch();
        float[][] band = {{0.985f, 0.33f}, {1.012f, 0.345f}, {1.02f, 0.375f}, {1.012f, 0.405f}, {0.98f, 0.42f}};
        lathe(b, band, 56);
        nBand = b.n / 6;
        bBand = gl.buffer(b.v, b.n, false);
        b = new Batch();
        float[][] c = {{0, 0.74f, 0, 0.17f}, {0, 0.80f, 0, 0.15f}, {0, 0.88f, 0, 0.105f}, {0.015f, 0.98f, 0, 0.095f}, {0.06f, 1.07f, 0, 0.095f}, {0.15f, 1.13f, 0, 0.098f}, {0.28f, 1.14f, 0, 0.105f},
            {0.45f, 1.12f, 0, 0.115f}, {0.60f, 1.11f, 0, 0.118f}, {0.72f, 1.11f, 0, 0.105f}, {0.79f, 1.11f, 0, 0.065f}, {0.81f, 1.11f, 0, 0.0f}};
        int m = 14;
        float[][][] ring = new float[c.length][m + 1][];
        for (int i = 0; i < c.length; i++) {
            float[] p = c[Math.max(0, i - 1)], q = c[Math.min(c.length - 1, i + 1)];
            float dx = q[0] - p[0], dy = q[1] - p[1], l = (float) Math.sqrt(dx * dx + dy * dy);
            dx /= l; dy /= l;
            float dr = (q[3] - p[3]) / l;
            for (int k = 0; k <= m; k++) {
                double a = k * 2 * Math.PI / m;
                float ca = (float) Math.cos(a), sa = (float) Math.sin(a);
                float nx = -dy * ca, ny = dx * ca, nz = sa;
                float ox = nx - dx * dr, oy = ny - dy * dr, ol = (float) Math.sqrt(ox * ox + oy * oy + nz * nz);
                ring[i][k] = new float[]{c[i][0] + nx * c[i][3], c[i][1] + ny * c[i][3], nz * c[i][3], ox / ol, oy / ol, nz / ol};
            }
        }
        for (int i = 0; i + 1 < c.length; i++) for (int k = 0; k < m; k++) face(b, ring[i][k], ring[i][k + 1], ring[i + 1][k + 1], ring[i + 1][k]);
        nHandle = b.n / 6;
        neck = 6 * m * 6;
        bHandle = gl.buffer(b.v, b.n, false);
    }

    private static void face(Batch b, float[] p, float[] q, float[] r, float[] s) {
        for (float[] v : new float[][]{p, q, r, p, r, s}) for (float a : v) b.put(a);
    }

    private static void lathe(Batch b, float[][] p, int m) {
        float[][][] g = new float[p.length][m + 1][];
        for (int i = 0; i < p.length; i++) {
            float[] a = p[Math.max(0, i - 1)], c = p[Math.min(p.length - 1, i + 1)];
            float dr = c[0] - a[0], dy = c[1] - a[1], l = (float) Math.sqrt(dr * dr + dy * dy), nr = dy / l, ny = -dr / l;
            for (int k = 0; k <= m; k++) {
                double t = k * 2 * Math.PI / m;
                float x = (float) Math.cos(t), z = (float) Math.sin(t);
                g[i][k] = new float[]{x * p[i][0], p[i][1], z * p[i][0], x * nr, ny, z * nr};
            }
        }
        for (int i = 0; i + 1 < p.length; i++) for (int k = 0; k < m; k++) face(b, g[i][k], g[i][k + 1], g[i + 1][k + 1], g[i + 1][k]);
    }

    // ---- Light and shadow on the ice ---------------------------------------------------------------------------

    public void onDark() { into = dark; }
    public void onLight() { into = light; }
    public void onTop() { into = over; }

    private void vert(float x, float z, float u, float v, int c, float a, float k, float q) {
        Batch b = into;
        b.put(x); b.put(0); b.put(z); b.put(u); b.put(v);
        b.put((c >> 16 & 255) / 255f); b.put((c >> 8 & 255) / 255f); b.put((c & 255) / 255f); b.put(a);
        b.put(k); b.put(q);
    }

    /** A flat shape: kind 1 ring (p width), 2 soft disc (p falloff), 4 dashed ring (p dashes). */
    public void disc(int kind, float x, float z, float rx, float rz, float turn, int c, float a, float p) {
        float cs = (float) Math.cos(turn), sn = (float) Math.sin(turn);
        float[] ux = {-1, 1, 1, -1, 1, -1}, uz = {-1, -1, 1, -1, 1, 1};
        for (int i = 0; i < 6; i++) {
            float px = ux[i] * rx, pz = uz[i] * rz;
            vert(x + px * cs - pz * sn, z + px * sn + pz * cs, ux[i], uz[i], c, a, kind, p);
        }
    }

    /** A line of light through points (x, z pairs), its width going from w0 to w1 and strength from a0 to a1. kind 0 runs, 3 is still. */
    public void ribbon(int kind, float[] p, int n, float w0, float w1, int c, float a0, float a1, float per, float soft) {
        float run = 0;
        float px = 0, pz = 0, pu = 0, pa = 0, qx = 0, qz = 0;
        float total = 0;
        for (int i = 1; i < n; i++) total += Math.hypot(p[i * 2] - p[i * 2 - 2], p[i * 2 + 1] - p[i * 2 - 1]);
        for (int i = 0; i < n; i++) {
            int a = Math.max(0, i - 1), b = Math.min(n - 1, i + 1);
            float dx = p[b * 2] - p[a * 2], dz = p[b * 2 + 1] - p[a * 2 + 1], l = (float) Math.sqrt(dx * dx + dz * dz) + 1e-6f;
            if (i > 0) run += Math.hypot(p[i * 2] - p[i * 2 - 2], p[i * 2 + 1] - p[i * 2 - 1]);
            float t = total > 0 ? run / total : 0, w = w0 + (w1 - w0) * t, al = a0 + (a1 - a0) * t, u = kind == 0 ? run / per : t;
            float lx = p[i * 2] - dz / l * w, lz = p[i * 2 + 1] + dx / l * w, rx = p[i * 2] + dz / l * w, rz = p[i * 2 + 1] - dx / l * w;
            if (i > 0) {
                vert(px, pz, -1, pu, c, pa, kind, soft); vert(qx, qz, 1, pu, c, pa, kind, soft); vert(rx, rz, 1, u, c, al, kind, soft);
                vert(px, pz, -1, pu, c, pa, kind, soft); vert(rx, rz, 1, u, c, al, kind, soft); vert(lx, lz, -1, u, c, al, kind, soft);
            }
            px = lx; pz = lz; qx = rx; qz = rz; pu = u; pa = al;
        }
    }

    /** A piece of a glass figure as light on the ice. (x, z) is where (ax, ay) of the piece lies; corners given by two axes. */
    public void cast(float x, float z, float rx, float rz, float dx, float dz, float u0, float v0, float u1, float v1, int c, float a) {
        // r axis runs along the picture to the right, d axis down it.
        float[][] q = {{0, 0}, {1, 0}, {1, 1}, {0, 0}, {1, 1}, {0, 1}};
        for (float[] k : q) {
            Batch b = cast;
            b.put(x + rx * k[0] + dx * k[1]); b.put(0); b.put(z + rz * k[0] + dz * k[1]);
            b.put(u0 + (u1 - u0) * k[0]); b.put(v0 + (v1 - v0) * k[1]);
            b.put((c >> 16 & 255) / 255f); b.put((c >> 8 & 255) / 255f); b.put((c & 255) / 255f); b.put(a);
        }
    }

    // ---- Drawing -----------------------------------------------------------------------------------------------

    public void begin(int hall, int w, int h) {
        if (hall != loaded) {
            if (loaded >= 0) { gl.freeTexture(ground); gl.freeTexture(rose); gl.freeTexture(end); gl.freeTexture(bay); }
            ground = tex("ground" + hall + ".jpg", false);
            rose = tex("rose" + hall + ".jpg", false);
            end = tex("end" + hall + ".jpg", false);
            bay = tex("bay" + hall + ".jpg", false);
            loaded = hall;
        }
        cam.update(w, h);
        gl.viewport(w, h);
        gl.clear(0.008f, 0.010f, 0.018f);
        gl.cull(false);
        gl.blend(Gl.BLEND_OFF);
        gl.depth(true, true);

        Shaders.Prog p = sh.wall;
        gl.use(p.id);
        gl.setMatrix(p.u("uVP"), cam.vp);
        gl.sampler(p.u("uTex"), 0);
        gl.set4(p.u("uTone"), glow, glow, 0, 0);
        gl.bindTexture(0, end);
        gl.bind(bWall, WALL);
        gl.drawTriangles(0, 6);
        gl.bindTexture(0, bay);
        gl.drawTriangles(6, nWall - 6);

        p = sh.ice;
        gl.use(p.id);
        gl.setMatrix(p.u("uVP"), cam.vp);
        gl.set4(p.u("uEye"), cam.x, cam.y, cam.z, 0);
        gl.set1(p.u("uEndZ"), END);
        gl.set4(p.u("uLead"), leadR, 0, 0, 0);
        colour(p.u("uLeadC"), leadC, leadA);
        gl.set4(p.u("uLight"), 1.0f, 0.62f, reflect, glow);
        gl.set4(p.u("uKeep"), 0.35f, 0, 0, 0);
        gl.sampler(p.u("uGround"), 0); gl.sampler(p.u("uRose"), 1); gl.sampler(p.u("uNoise"), 2); gl.sampler(p.u("uEnd"), 3);
        gl.bindTexture(0, ground); gl.bindTexture(1, rose); gl.bindTexture(2, noise); gl.bindTexture(3, end);
        gl.bind(bIce, POS);
        gl.drawTriangles(0, 6);
        gl.bindTexture(0, 0);
    }

    private void colour(int u, int c, float a) {
        float r = (c >> 16 & 255) / 255f, g = (c >> 8 & 255) / 255f, b = (c & 255) / 255f;
        gl.set4(u, r * r, g * g, b * b, a);
    }

    private void flush(Batch b, int blend) {
        if (b.n == 0) return;
        Shaders.Prog p = b == cast ? sh.cast : sh.decal;
        if (b.buf < 0) b.buf = gl.buffer(b.v, b.n, true); else gl.update(b.buf, b.v, b.n);
        gl.use(p.id);
        gl.setMatrix(p.u("uVP"), cam.vp);
        if (b == cast) {
            gl.sampler(p.u("uTex"), 0); gl.sampler(p.u("uNoise"), 2);
            gl.bindTexture(0, parts);
        } else { gl.set4(p.u("uTime"), time * 0.8f, time * 2, 0, 0); gl.sampler(p.u("uNoise"), 2); }
        gl.bindTexture(2, noise);
        gl.depth(false, false);
        gl.blend(blend);
        gl.bind(b.buf, b == cast ? CAST : DECAL);
        gl.drawTriangles(0, b.n / (b == cast ? 9 : 11));
        b.n = 0;
    }

    /** Everything that lies on the ice, before the stones. */
    public void floor() {
        flush(cast, Gl.BLEND_ALPHA);
        flush(dark, Gl.BLEND_ALPHA);
        flush(light, Gl.BLEND_ADD);
    }

    public void lights() { flush(over, Gl.BLEND_ADD); }

    /** A stone's shadow and the coloured light that falls through it; call before floor(). */
    public void shade(float x, float z, Cut c, float a, float lift) {
        float r = Ice.R;
        onDark();
        disc(2, x + 0.01f, z - 0.07f - lift * 0.4f, r * (1.75f + lift), r * (2.0f + lift), 0, 0x04070F, 0.85f * a, 0.8f);
        onLight();
        disc(2, x + 0.05f, z - 0.24f - lift * 0.3f, r * 1.5f, r * 2.1f, 0.22f, c.main, 0.75f * a, 1.3f);
        disc(2, x + 0.05f, z - 0.27f - lift * 0.3f, r * 0.8f, r * 1.05f, 0.22f, c.second, 0.35f * a, 1.0f);
    }

    /** Sets up for stones; mirrored draws what the ice reflects of them. */
    public void stones(boolean mirrored) {
        Shaders.Prog p = sh.stone;
        gl.use(p.id);
        gl.setMatrix(p.u("uVP"), cam.vp);
        gl.set4(p.u("uEye"), cam.x, cam.y, cam.z, 0);
        gl.set1(p.u("uEndZ"), END);
        gl.sampler(p.u("uTop"), 0); gl.sampler(p.u("uEnd"), 3);
        gl.bindTexture(0, tops); gl.bindTexture(3, end);
        gl.depth(!mirrored, !mirrored);
        gl.blend(Gl.BLEND_ALPHA);
        gl.cull(false);
    }

    private static int blend(int a, int b) { return (a >> 1 & 0x7F7F7F) + (b >> 1 & 0x7F7F7F); }

    public void stone(float x, float y, float z, float turn, float size, Cut c, float a, float bright, boolean mirrored) {
        Shaders.Prog p = sh.stone;
        gl.set4(p.u("uAt"), x, y, z, Ice.R * size);
        gl.set4(p.u("uTurn"), (float) Math.cos(turn), (float) Math.sin(turn), mirrored ? -1 : 1, 0);
        colour(p.u("uMain"), c.main, a);
        colour(p.u("uSecond"), c.second, a);
        gl.set4(p.u("uKind"), c.pattern, 0, 0, bright);
        gl.bind(bBody, MESH);
        gl.drawTriangles(0, nBody);
        colour(p.u("uMain"), blend(c.main, 0x59606E), a);
        gl.set4(p.u("uKind"), c.pattern, 1, 1, bright);
        gl.bind(bBand, MESH);
        gl.drawTriangles(0, nBand);
        if (mirrored) return;
        // A brass neck and a grip in the side's colour.
        gl.bind(bHandle, MESH);
        colour(p.u("uMain"), 0x59606E, a);
        gl.drawTriangles(0, neck);
        colour(p.u("uMain"), c.handle, a);
        gl.set4(p.u("uKind"), c.pattern, 1, 0, bright);
        gl.drawTriangles(neck, nHandle - neck);
    }
}
