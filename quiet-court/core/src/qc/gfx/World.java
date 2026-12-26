package qc.gfx;

import java.util.Random;
import qc.sim.*;

/** Draws a venue, two characters and the ball. */
public final class World {
    private static final int[] SOFT = {3, 3, 4};
    private final Gl gl;
    private final Shaders s;
    public final Camera cam = new Camera();
    public Venue venue;
    public Figure near, far;
    /** Seconds since start; drives water, leaves and particles. */
    public float time;
    /** Reduces drifting particles and swaying when false. */
    public boolean motion = true;
    public boolean trail = true;
    /** Lights the characters from the camera's side, for menus. */
    public boolean portrait;

    private int sceneBuf = -1, sceneN, waterBuf = -1, waterN, sailBuf = -1, quadBuf;
    private int softBuf = -1;
    private final Mesh sails = new Mesh(1), sailsBase = new Mesh(1);
    private float[] soft = new float[10 * 4000];
    private int softN;
    private final float[][] part = new float[90][7];
    private final Random rnd = new Random(5);
    private final float[] tx = new float[14], ty = new float[14], tz = new float[14];
    private int trailN;

    private int groundBuf = -1, groundN, noiseTex, grainTex, decalBuf = -1, decalN;
    private Ui.Font font;
    private int fontTex;
    // Puffs, marks and flashes
    private final float[][] puff = new float[72][9];
    private int puffAt;
    private final float[][] mark = new float[18][5];
    private int markAt;
    private float flashX, flashY, flashZ, flash;
    /** The ball is drawn pressed flat for a moment after it is struck or lands. */
    private float squash;

    /** Fine even speckle, for grit, felt and blades of grass. */
    private static byte[] grain(int n) {
        Random r = new Random(9);
        float[] a = new float[n * n];
        for (int i = 0; i < a.length; i++) a[i] = r.nextFloat() - 0.5f;
        byte[] o = new byte[n * n];
        for (int y = 0; y < n; y++) for (int x = 0; x < n; x++) {
            int u = (y + n - 1) % n * n, d = (y + 1) % n * n, c = y * n, e = (x + 1) % n, w = (x + n - 1) % n;
            float v = a[c + x] * 0.36f + (a[u + x] + a[d + x] + a[c + e] + a[c + w]) * 0.20f + (a[u + e] + a[u + w] + a[d + e] + a[d + w]) * 0.08f;
            o[c + x] = (byte) Math.max(0, Math.min(255, Math.round(127.5f + 330 * v)));
        }
        return o;
    }

    public World(Gl gl, Shaders s, Ui.Font font) {
        this.gl = gl;
        this.s = s;
        quadBuf = gl.buffer(new float[]{-1, -1, 3, -1, -1, 3}, 6, false);
        glow = new Glow(gl, quadBuf);
        Venue.sails(sailsBase);
        this.font = font;
        fontTex = gl.alphaTexture(font.tw, font.th, font.pixels);
        noiseTex = gl.tileTexture(256, 256, noise(256));
        grainTex = gl.tileTexture(512, 512, grain(512));
        for (int i = 0; i < 3; i++) {
            int n = i == 0 ? 1024 : 256;
            shade[i] = gl.target(n, n, false);
        }
        leafTex = gl.colorTexture(1024, 1024, leaves(), true);
        rough = gl.target(256, 256, false);
        roughWide = gl.target(1024, 1024, false);
        faceBig = gl.target(768, 768, true);
        faces = gl.target(1536, 1536, false);
        sphere();
    }

    private int leafTex;

    /** Unpacks the leaf pictures: colours at half size as differences along each row, then the full-size mask. */
    private static byte[] leaves() {
        byte[] f = Assets.get("leaves.bin"), o = new byte[1024 * 1024 * 4];
        for (int c = 0; c < 3; c++) for (int y = 0; y < 512; y++) {
            int v = 0;
            for (int x = 0; x < 512; x++) {
                v = v + f[c * 262144 + y * 512 + x] & 255;
                byte q = (byte) (v << 2 | v >> 4);
                int at = (y * 2 * 1024 + x * 2) * 4 + c;
                o[at] = o[at + 4] = o[at + 4096] = o[at + 4100] = q;
            }
        }
        for (int i = 0; i < 1024 * 1024; i++) {
            int v = f[786432 + i] & 31;
            o[i * 4 + 3] = (byte) (v << 3 | v >> 2);
        }
        return o;
    }

    /** Tiling noise with detail from coarse to fine, spread over the full range of brightness. */
    private static byte[] noise(int n) {
        Random r = new Random(11);
        float[] v = new float[n * n];
        float amp = 1;
        for (int cells = 8; cells <= n; cells *= 2) {
            float[] g = new float[cells * cells];
            for (int i = 0; i < g.length; i++) g[i] = r.nextFloat();
            for (int y = 0; y < n; y++) for (int x = 0; x < n; x++) {
                float fx = x * cells / (float) n, fy = y * cells / (float) n;
                int ix = (int) fx, iy = (int) fy;
                fx -= ix; fy -= iy;
                fx = fx * fx * (3 - 2 * fx); fy = fy * fy * (3 - 2 * fy);
                int jx = (ix + 1) % cells, jy = (iy + 1) % cells;
                float a = g[iy * cells + ix] * (1 - fx) + g[iy * cells + jx] * fx, b = g[jy * cells + ix] * (1 - fx) + g[jy * cells + jx] * fx;
                v[y * n + x] += amp * (a * (1 - fy) + b * fy);
            }
            amp *= 0.62f;
        }
        float lo = 1e9f, hi = -1e9f;
        for (float q : v) { lo = Math.min(lo, q); hi = Math.max(hi, q); }
        byte[] o = new byte[n * n];
        for (int i = 0; i < o.length; i++) o[i] = (byte) (int) (255 * (v[i] - lo) / (hi - lo));
        return o;
    }

    /** The venue's name painted on the ground behind the near baseline. */
    private void lettering(String text) {
        String t = text.toUpperCase(java.util.Locale.ROOT);
        float size = 0.52f, k = size / font.size, gap = 0.09f, w = -gap;
        for (int i = 0; i < t.length(); i++) w += font.g[1][Ui.slot(t.charAt(i))][6] * k + gap;
        if (w > 3.8f) {
            k *= 3.8f / w; gap *= 3.8f / w; w = 3.8f;
        }
        float x = -w / 2, z = 15.75f;
        float[] d = new float[t.length() * 30];
        int n = 0;
        for (int i = 0; i < t.length(); i++) {
            float[] q = font.g[1][Ui.slot(t.charAt(i))];
            float x0 = x + q[4] * k, x1 = x0 + q[2] * k, z0 = z + q[5] * k * 1.45f, z1 = z0 + q[3] * k * 1.45f;
            float u0 = q[0] / font.tw, v0 = q[1] / font.th, u1 = (q[0] + q[2]) / font.tw, v1 = (q[1] + q[3]) / font.th;
            float[] f = {x0, .01f, z1, u0, v1, x1, .01f, z1, u1, v1, x1, .01f, z0, u1, v0, x0, .01f, z1, u0, v1, x1, .01f, z0, u1, v0, x0, .01f, z0, u0, v0};
            System.arraycopy(f, 0, d, n, 30);
            n += 30;
            x += q[6] * k + gap;
        }
        decalBuf = gl.buffer(d, n, false);
        decalN = n / 5;
    }

    /** Dust, clippings or snow kicked up at a spot; also leaves a mark where the ball landed. */
    public void bounceAt(float x, float z, float dx, float dz, float strength) {
        squash = 1;
        float[] m = mark[markAt++ % mark.length];
        m[0] = x; m[1] = z; m[2] = (float) Math.atan2(dx, dz); m[3] = 1; m[4] = Math.min(1, strength);
        int n = venue.kind() == 1 ? 9 : venue.kind() == 2 ? 7 : 4;
        for (int i = 0; i < n; i++) dust(x, z, dx * 0.05f, dz * 0.05f, 0.5f + 0.5f * strength);
    }

    /** A little dust from a planted foot. */
    public void stepAt(float x, float z) {
        if (venue.kind() == 1 || venue.theme == 7) for (int i = 0; i < 3; i++) dust(x, z, 0, 0, 0.45f);
    }

    private void dust(float x, float z, float vx, float vz, float k) {
        float[] p = puff[puffAt++ % puff.length];
        float a = rnd.nextFloat() * 6.28f, s = (0.25f + 0.65f * rnd.nextFloat()) * k;
        p[0] = x; p[1] = 0.04f; p[2] = z;
        p[3] = vx + (float) Math.cos(a) * s; p[4] = (0.5f + rnd.nextFloat()) * k; p[5] = vz + (float) Math.sin(a) * s;
        p[6] = 1; p[7] = 0.05f + 0.08f * rnd.nextFloat(); p[8] = k;
    }

    public void strikeAt(float x, float y, float z, float strength) {
        flashX = x; flashY = y; flashZ = z;
        flash = 0.5f + 0.5f * strength;
        squash = 1;
    }

    public void clearMarks() {
        for (float[] m : mark) m[3] = 0;
        for (float[] p : puff) p[6] = 0;
        trailN = 0;
    }

    private void marks(float dt) {
        int c = venue.kind() == 1 ? 0x5A2C1E : venue.kind() == 2 ? 0x3C5A2C : 0x1A2A3A;
        float a = venue.kind() == 1 ? 0.30f : 0.13f;
        for (float[] m : mark) {
            if (m[3] <= 0) continue;
            m[3] -= dt / 22;
            float ca = (float) Math.cos(m[2]), sa = (float) Math.sin(m[2]);
            for (int i = 0; i < 14; i++) {
                double t = 2 * Math.PI * i / 14, u = 2 * Math.PI * (i + 1) / 14;
                float k = Math.min(1, m[3] * 3) * a * (0.5f + 0.5f * m[4]);
                sv(m[0], 0.013f, m[1], 0, 0, 0, c, k);
                oval(m, t, ca, sa, c, k);
                oval(m, u, ca, sa, c, k);
            }
        }
    }

    private void oval(float[] m, double t, float ca, float sa, int c, float k) {
        float px = (float) Math.cos(t) * 0.075f, pz = (float) Math.sin(t) * 0.17f;
        sv(m[0] + px * ca + pz * sa, 0.013f, m[1] - px * sa + pz * ca, 0.86f, 0, 0, c, k);
    }

    private void puffs(float dt) {
        int k = venue.kind();
        int c = k == 1 ? Mesh.mix(venue.court, 0xFFE8D0, 0.45f) : k == 2 ? 0xA9C27A : venue.theme == 7 ? 0xEAF2FF : 0xF3EEDF;
        for (float[] p : puff) {
            if (p[6] <= 0) continue;
            p[6] -= dt * (k == 1 ? 1.5f : 2.4f);
            p[0] += p[3] * dt; p[1] = Math.max(0.03f, p[1] + p[4] * dt); p[2] += p[5] * dt;
            p[3] *= 1 - 2.5f * dt; p[5] *= 1 - 2.5f * dt; p[4] -= (k == 2 ? 5 : 1.6f) * dt;
            float grow = k == 2 ? 0.4f : 1 + 2.2f * (1 - p[6]);
            sprite(p[0], p[1], p[2], p[7] * grow, c, (k == 1 ? 0.34f : k == 2 ? 0.7f : 0.20f) * Math.max(0, p[6]) * p[8]);
        }
        if (flash > 0) {
            flash -= dt * 5.5f;
            sprite(flashX, flashY, flashZ, 0.16f + 0.55f * (1 - Math.max(0, flash)), 0xFFFBE6, 0.42f * Math.max(0, flash));
        }
    }

    public void setVenue(Venue v) {
        if (v == venue) return;
        venue = v;
        for (int b : new int[]{sceneBuf, waterBuf}) if (b >= 0) gl.delete(b);
        waterBuf = -1;
        Mesh m = new Mesh(77 + v.theme), wa = new Mesh(1);
        v.build(m, wa);
        Mesh gr = new Mesh(1);
        v.ground(gr);
        if (groundBuf >= 0) gl.delete(groundBuf);
        if (decalBuf >= 0) gl.delete(decalBuf);
        groundBuf = gl.buffer(gr.v, gr.n, false);
        groundN = gr.count();
        lettering(v.name);
        clearMarks();
        sceneBuf = gl.buffer(m.v, m.n, false);
        sceneN = m.count();
        shadeStale = true;
        if (v.water) {
            waterBuf = gl.buffer(wa.v, wa.n, false);
            waterN = wa.count();
        }
        for (float[] p : part) spawn(p, true);
    }

    public int triangles() {
        return sceneN / 3;
    }

    private void spawn(float[] p, boolean first) {
        p[0] = (rnd.nextFloat() - 0.5f) * 26;
        p[1] = first ? rnd.nextFloat() * 9 : 9;
        p[2] = -26 + rnd.nextFloat() * 42;
        p[3] = rnd.nextFloat() * 6.28f;
        p[4] = 0.6f + rnd.nextFloat() * 0.8f;
        p[5] = rnd.nextFloat();
        p[6] = rnd.nextFloat();
    }

    public void clearTrail() {
        trailN = 0;
    }

    /** Starts a frame's list of soft marks. Add marks with disc, ring and box, then call draw. */
    public void begin() {
        softN = 0;
    }

    private void sv(float x, float y, float z, float lx, float ly, float size, int c, float a) {
        if (softN + 10 > soft.length) soft = java.util.Arrays.copyOf(soft, soft.length * 2);
        soft[softN++] = x; soft[softN++] = y; soft[softN++] = z;
        soft[softN++] = lx; soft[softN++] = ly; soft[softN++] = size;
        soft[softN++] = (c >> 16 & 255) / 255f; soft[softN++] = (c >> 8 & 255) / 255f; soft[softN++] = (c & 255) / 255f; soft[softN++] = a;
    }

    /** The ball is weak: it is drawn golden. */
    public boolean weak;
    // Where the ball has been, at even moments, like a lamp that flashes
    private final float[][] shot = new float[40][6];
    private int shotAt;
    private float flashIn;

    private void strobe(float x, float y, float z, float r, float dt) {
        flashIn -= dt;
        if (flashIn <= 0 && trail && dt > 0) {
            flashIn += 1 / 24f;
            if (flashIn < 0) flashIn = 0;
            float[] q = shot[shotAt++ % shot.length];
            q[0] = x; q[1] = y; q[2] = z; q[3] = 1; q[4] = r; q[5] = weak ? 1 : 0;
        }
        for (float[] q : shot) {
            if (q[3] <= 0) continue;
            q[3] -= dt / 0.42f;
            float a = Math.max(0, q[3]);
            sprite(q[0], q[1], q[2], q[4] * 0.95f, q[5] > 0 ? 0xFFA010 : 0xF6FFC8, 0.55f * a * a);
        }
        // Dark air around a golden ball keeps it apart from orange skies and wooden floors
        if (weak) sprite(x, y, z, r * 4.6f, 0x0A0814, 0.40f);
        // A halo keeps the ball itself the brightest thing there is
        // (held a little nearer than the ball, so that the ground does not cut it)
        float ux = cam.x - x, uy = cam.y - y, uz = cam.z - z, ul = 2.6f * r / (float) Math.sqrt(ux * ux + uy * uy + uz * uz);
        x += ux * ul; y += uy * ul; z += uz * ul;
        sprite(x, y, z, r * 2.6f, weak ? 0xFF9A00 : 0xE9FF7A, weak ? 0.50f : 0.22f);
    }

    // Fine lines that a fast racket draws in the air
    private static final int H = 170;
    private final float[][][] last = new float[2][4][6];
    private final Figure[] lastOf = new Figure[2];
    private final int[] settled = new int[2];
    private final float[][][] fan = new float[2][H][8];
    private final int[] fanAt = new int[2];
    private final float[] hardT = {9, 9};

    /** A hard stroke has just been hit by 0 (near) or 1 (far). */
    public void hard(int who) {
        hardT[who] = 0;
    }

    /** A smooth curve through b and c. */
    private static float cat(float a, float b, float c, float d, float t) {
        return 0.5f * (2 * b + (c - a) * t + (2 * a - 5 * b + 4 * c - d) * t * t + (3 * b - a - 3 * c + d) * t * t * t);
    }

    /** A fine line in the air, px thick, that fades towards its sides. */
    private void line(float ax, float ay, float az, float bx, float by, float bz, float px, int c, float a0, float a1) {
        float dx = bx - ax, dy = by - ay, dz = bz - az, ex = cam.x - ax, ey = cam.y - ay, ez = cam.z - az;
        float cx = dy * ez - dz * ey, cy = dz * ex - dx * ez, cz = dx * ey - dy * ex, l = (float) Math.sqrt(cx * cx + cy * cy + cz * cz);
        if (l < 1e-6f) return;
        float far = (float) Math.sqrt(ex * ex + ey * ey + ez * ez), k = px * cam.w / 720f * far * 2 * cam.tanV / cam.h / l;
        cx *= k; cy *= k; cz *= k;
        for (int s = -1; s <= 1; s += 2) {
            sv(ax, ay, az, 0, 0, 0, c, a0); sv(ax + s * cx, ay + s * cy, az + s * cz, 1, 0, 0, c, a0); sv(bx + s * cx, by + s * cy, bz + s * cz, 1, 0, 0, c, a1);
            sv(ax, ay, az, 0, 0, 0, c, a0); sv(bx + s * cx, by + s * cy, bz + s * cz, 1, 0, 0, c, a1); sv(bx, by, bz, 0, 0, 0, c, a1);
        }
    }

    private void fans(float dt) {
        for (int i = 0; i < 2; i++) {
            Figure f = i == 0 ? near : far;
            if (f == null) continue;
            float[][] h = last[i];
            if (lastOf[i] != f) {
                lastOf[i] = f;
                settled[i] = 0;
            }
            if (dt > 0) {
                float[] n = h[3];
                h[3] = h[2]; h[2] = h[1]; h[1] = h[0]; h[0] = n;
                int o = Figure.RACKET * 12;
                for (int k = 0; k < 3; k++) {
                    n[k] = f.bones[o + k * 4 + 1] * 0.12f + f.bones[o + k * 4 + 3];
                    n[3 + k] = f.bones[o + k * 4 + 1] * 0.66f + f.bones[o + k * 4 + 3];
                }
                float d = 0;
                for (int k = 3; k < 6; k++) d += (h[1][k] - h[2][k]) * (h[1][k] - h[2][k]);
                float speed = (float) Math.sqrt(d) / dt, show = Math.max(0, Math.min(1, (speed - 7) / 9));
                // Someone who has just been put in another place has not swung the racket there.
                if (++settled[i] > 4 && speed < 60) for (int j = 0; j < 4; j++) {
                    float[] q = fan[i][fanAt[i]];
                    fanAt[i] = (fanAt[i] + 1) % H;
                    for (int k = 0; k < 6; k++) q[k] = cat(h[3][k], h[2][k], h[1][k], h[0][k], j / 4f);
                    q[6] = 1;
                    q[7] = show;
                }
            }
            int c = 0xFFF4DC;
            for (int j = 1; j < H; j++) {
                float[] q = fan[i][(fanAt[i] + j) % H], p = fan[i][(fanAt[i] + j - 1) % H];
                if (q[6] <= 0) continue;
                float a = q[6] * q[6] * q[7], b = p[6] * p[6] * p[7];
                if (a + b < 0.01f) continue;
                line(p[3], p[4], p[5], q[3], q[4], q[5], 1.5f, c, 0.9f * b, 0.9f * a);
                line(p[0], p[1], p[2], q[0], q[1], q[2], 1.0f, c, 0.35f * b, 0.35f * a);
                line(q[0], q[1], q[2], q[3], q[4], q[5], 0.9f, c, 0.10f * a, 0.55f * a);
            }
            for (float[] q : fan[i]) q[6] -= dt / 0.42f;
        }
    }

    // After a hard stroke the player is seen again where they were 0.1 and 0.2 seconds before
    private final float[][][] was = new float[2][16][Figure.BONES * 12];
    private final float[][][] held = new float[2][2][];
    private int wasAt;
    private float wasIn;

    private void ghosts(float dt) {
        wasIn -= dt;
        boolean keep = wasIn <= 0 && dt > 0;
        if (keep) {
            wasIn = Math.max(0, wasIn + 1 / 60f);
            wasAt++;
        }
        for (int i = 0; i < 2; i++) {
            Figure f = i == 0 ? near : far;
            if (f == null) continue;
            if (keep) System.arraycopy(f.bones, 0, was[i][wasAt & 15], 0, f.bones.length);
            if (hardT[i] == 0) for (int k = 0; k < 2; k++) held[i][k] = was[i][wasAt - 6 - 7 * k & 15].clone();
            hardT[i] += dt;
            float a = 1 - hardT[i] / 0.55f;
            if (a <= 0 || held[i][0] == null) continue;
            gl.blend(Gl.BLEND_ALPHA);
            gl.depth(true, true);
            paint(f.look);
            s.layer(gl, 0.35f, 0.9f, 0);
            for (int k = 0; k < 2; k++) {
                s.fade(gl, a * (k == 0 ? 0.42f : 0.24f));
                gl.set4v(s.skinBones, Figure.BONES * 3, held[i][k]);
                f.draw(gl, false);
            }
            s.fade(gl, 1);
            gl.blend(Gl.BLEND_OFF);
            gl.depth(true, true);
        }
    }

    /** Round sprite facing the camera. */
    public void sprite(float x, float y, float z, float size, int c, float a) {
        sv(x, y, z, -1, -1, size, c, a); sv(x, y, z, 1, -1, size, c, a); sv(x, y, z, 1, 1, size, c, a);
        sv(x, y, z, -1, -1, size, c, a); sv(x, y, z, 1, 1, size, c, a); sv(x, y, z, -1, 1, size, c, a);
    }

    /** Ring lying on the court. */
    public void ring(float x, float z, float r, float width, int c, float a) {
        int k = 36;
        float in = Math.max(0, r - width), mid = r - width * 0.5f;
        for (int i = 0; i < k; i++) {
            double t = 2 * Math.PI * i / k, u = 2 * Math.PI * (i + 1) / k;
            float ca = (float) Math.cos(t), sa = (float) Math.sin(t), cb = (float) Math.cos(u), sb = (float) Math.sin(u);
            strip(x, z, ca, sa, cb, sb, in, mid, 1, 0, c, a);
            strip(x, z, ca, sa, cb, sb, mid, r, 0, 1, c, a);
        }
    }

    private void strip(float x, float z, float ca, float sa, float cb, float sb, float r0, float r1, float e0, float e1, int c, float a) {
        float y = 0.02f;
        sv(x + ca * r0, y, z + sa * r0, e0, 0, 0, c, a); sv(x + ca * r1, y, z + sa * r1, e1, 0, 0, c, a); sv(x + cb * r1, y, z + sb * r1, e1, 0, 0, c, a);
        sv(x + ca * r0, y, z + sa * r0, e0, 0, 0, c, a); sv(x + cb * r1, y, z + sb * r1, e1, 0, 0, c, a); sv(x + cb * r0, y, z + sb * r0, e0, 0, 0, c, a);
    }

    public void disc(float x, float z, float r, int c, float a) {
        int k = 28;
        for (int i = 0; i < k; i++) {
            double t = 2 * Math.PI * i / k, u = 2 * Math.PI * (i + 1) / k;
            sv(x, 0.018f, z, 0, 0, 0, c, a);
            sv(x + (float) Math.cos(t) * r, 0.018f, z + (float) Math.sin(t) * r, 1, 0, 0, c, a);
            sv(x + (float) Math.cos(u) * r, 0.018f, z + (float) Math.sin(u) * r, 1, 0, 0, c, a);
        }
    }

    /** Filled rectangle on the court. */
    public void box(float x, float z, float hw, float hl, int c, float a) {
        float y = 0.016f;
        sv(x - hw, y, z + hl, 0, 0, 0, c, a); sv(x + hw, y, z + hl, 0, 0, 0, c, a); sv(x + hw, y, z - hl, 0, 0, 0, c, a);
        sv(x - hw, y, z + hl, 0, 0, 0, c, a); sv(x + hw, y, z - hl, 0, 0, 0, c, a); sv(x - hw, y, z - hl, 0, 0, 0, c, a);
    }


    // ---- Things on the menus -----------------------------------------------------------------------------------

    private int[] faceBig, faces;
    private final Look[] faceOf = new Look[64];
    private final java.util.Map<String, int[]> things = new java.util.HashMap<String, int[]>();

    /** Lends the interface the textures it shares with the world. */
    public void lend(Ui ui) {
        ui.noise = noiseTex;
        ui.faces = faces[1];
    }

    /** Whether a place in the portrait sheet (8 by 8) already shows this look. */
    public boolean hasFace(int slot, Look l) {
        return faceOf[slot] != null && faceOf[slot].same(l);
    }

    /** Takes someone's portrait. Costs a moment, so the caller asks for one per frame at most. */
    public void takeFace(int slot, Look l, int background) {
        Figure f = new Figure(l, 1);
        f.x = f.z = 0;
        f.lookX = 0.15f; f.lookY = 1.62f; f.lookZ = 6;
        f.pose(null, 3.14159f - 0.42f, 0.016f, 0);
        gl.into(faceBig);
        gl.viewport(768, 768);
        gl.clearDepth();
        gl.clearTo((background >> 16 & 255) / 255f, (background >> 8 & 255) / 255f, (background & 255) / 255f, 1);
        float cy = l.female() ? 1.555f : 1.615f, r = 0.19f;
        float[] vp = {1 / r, 0, 0, 0, 0, 1 / r, 0, 0, 0, 0, -0.2f, 0, 0, -cy / r, 0, 1};
        gl.blend(Gl.BLEND_OFF);
        gl.depth(true, true);
        gl.cull(false);
        studio(vp, 0.0004f);
        colours(l);
        gl.set4v(s.skinBones, Figure.BONES * 3, f.bones);
        f.draw(gl, false);
        f.free(gl);
        // A quarter of the size into its place on the sheet, which smooths the edges
        gl.into(faces);
        gl.viewport(slot % 8 * 192, slot / 8 * 192, 192, 192);
        gl.depth(false, false);
        gl.use(s.blur);
        gl.bindTexture(faceBig[1]);
        gl.set4(s.blurSet, 1 / 768f, 0, 0, 1);
        gl.bind(quadBuf, new int[]{2});
        gl.drawTriangles(0, 3);
        gl.into(null);
        gl.viewport(cam.w, cam.h);
        faceOf[slot] = l;
    }

    /** Light for things shown on their own: sun from the upper left, as on the menus. */
    private void studio(float[] vp, float metresPerPixel) {
        gl.use(s.skin);
        gl.setMatrix(s.skinVp, vp);
        gl.bindTexture(noiseTex);
        gl.set1(s.skinSun, 1);
        s.studio(gl);
        thingPixel = metresPerPixel / 100;
    }

    private float thingPixel;

    private int[] thing(String name) {
        int[] t = things.get(name);
        if (t != null) return t;
        Models.load();
        Models.Builder b = new Models.Builder();
        boolean she = name.startsWith("f ");
        Models.Body body = she ? Models.female : Models.male;
        int solid;
        if (name.equals("racket")) {
            b.add(Models.racket, null);
            solid = b.faces;
            b.add(Models.strings, null);
        } else {
            for (String p : name.substring(2).split(" ")) b.add(body.pieces.get(p), null);
            solid = b.faces;
        }
        t = new int[]{gl.buffer(b.v, b.n * Models.Builder.STRIDE, false), gl.indices(b.f, b.faces), solid, b.faces};
        things.put(name, t);
        return t;
    }

    public static final int RACKET = 0, STRING = 1, SHOE = 2, KIT = 3, BALL = 4;

    /** Shows a thing lying on the page. x, y are its middle in points, size its height in points; turn leans it over. */
    public void item(Ui ui, int kind, Look l, float x, float y, float size, float turn, float a) {
        float px = ui.scale(), k, mx = 0, my, mz = 0, tilt = 0, yaw = 0, thick = 0.02f;
        int[] t;
        if (kind == BALL) {
            t = new int[]{ballBuf, ballIndex, ballFaces, ballFaces};
            k = size / 2.0f; my = 0; thick = 1;
            tilt = 0.5f; yaw = 0.7f;
        } else if (kind == SHOE) {
            t = thing("m shoes");
            k = size / 0.30f; my = 0.06f; mz = -0.08f; yaw = 1.95f; tilt = 0.55f; thick = 0.07f;
        } else if (kind == KIT) {
            t = thing(l.female() ? l.skirt ? "f shirt skirt" : "f shirt shorts" : l.skirt ? "m shirt skirt" : "m shirt shorts");
            k = size / 1.0f; my = l.female() ? 1.06f : 1.12f; yaw = 3.14159f; thick = 0.14f;
        } else {
            t = thing("racket");
            k = size / 0.74f; my = 0.265f;
            if (kind == STRING) { k = size / 0.15f; my = 0.50f; }
            thick = 0.012f;
        }
        // Turn about the upright axis, tip towards the eye, then lean on the page
        float cy = (float) Math.cos(yaw), sy = (float) Math.sin(yaw), ct = (float) Math.cos(tilt), st = (float) Math.sin(tilt), cr = (float) Math.cos(turn), sr = (float) Math.sin(turn);
        float[] m = {cy, 0, sy, sy * st, ct, -cy * st, -sy * ct, st, cy * ct};
        float[] bone = new float[Figure.BONES * 12];
        for (int b = 0; b < Figure.BONES; b++) {
            float sx = 0, sz = 0;
            if (kind == SHOE) {
                // The pair stands side by side
                sx = b == Figure.FOOT2 ? 0.20f - 0.045f : -0.20f + 0.045f;
                sz = b == Figure.FOOT2 ? 0.03f : -0.03f;
            }
            for (int r = 0; r < 3; r++) {
                int o = b * 12 + r * 4;
                for (int c = 0; c < 3; c++) {
                    if (r == 2) bone[o + c] = m[6 + c];
                    else if (r == 0) bone[o + c] = m[c] * cr + m[3 + c] * sr;
                    else bone[o + c] = m[3 + c] * cr - m[c] * sr;
                }
                bone[o + 3] = bone[o] * (sx - mx) - bone[o + 1] * my + bone[o + 2] * (sz - mz);
            }
        }
        float sx = 2 * k / 400, sq = 2 * k / ui.h, ox = 2 * (x + ui.dx) / 400 - 1, oy = 1 - 2 * (y + ui.dy + ui.slide) / ui.h;
        float[] vp = {sx, 0, 0, 0, 0, sq, 0, 0, 0, 0, -0.3f / Math.max(1, thick), 0, ox, oy, 0, 1};
        if (kind == STRING) {
            // A close look at the strings, cut to a square: the edges of the view do the cutting
            float side = size;
            vp[0] = 2 * k / side; vp[5] = 2 * k / side;
            vp[12] = vp[13] = 0;
            gl.viewport(Math.round((x + ui.dx - side / 2) * px), Math.round((ui.h - y - ui.dy - ui.slide - side / 2) * px), Math.round(side * px), Math.round(side * px));
        }
        gl.cull(false);
        gl.clearDepth();
        // Its shadow, each spot darkened once
        gl.blend(Gl.BLEND_ALPHA);
        gl.depth(false, false);
        gl.stencilClear();
        gl.stencil(Gl.STENCIL_ONCE);
        gl.use(s.flat);
        gl.setMatrix(s.flatVp, vp);
        gl.set4v(s.flatBones, Figure.BONES * 3, bone);
        gl.set4(s.flatDrop, 0.42f, -0.50f, -thick, 0);
        gl.set4(s.flatCol, 0.02f, 0.05f, 0.09f, 0.42f * a);
        gl.bind(t[0], Models.Builder.LAYOUT);
        gl.drawIndexed(t[1], 0, t[2]);
        gl.stencil(Gl.STENCIL_OFF);
        gl.blend(a < 0.99f ? Gl.BLEND_ALPHA : Gl.BLEND_OFF);
        gl.depth(true, true);
        studio(vp, 1 / (k * px));
        s.fade(gl, a);
        if (kind == BALL) {
            int ka = feltA, kb = feltB, ks = seam;
            feltA = itemA; feltB = itemB; seam = itemSeam;
            paintBall();
            feltA = ka; feltB = kb; seam = ks;
        } else colours(l);
        at(sets, 4, l == null ? 0 : l.eyes(), thingPixel);
        gl.set4v(s.skinSet, 5, sets);
        gl.set4v(s.skinBones, Figure.BONES * 3, bone);
        gl.drawIndexed(t[1], 0, t[2]);
        if (t[3] > t[2]) {
            gl.blend(Gl.BLEND_ALPHA);
            gl.depth(true, false);
            gl.drawIndexed(t[1], t[2], t[3] - t[2]);
        }
        s.fade(gl, 1);
        if (kind == STRING) gl.viewport(cam.w, cam.h);
    }

    /** Colours of the next ball shown with item. */
    public void itemBall(int a, int b, int line) {
        itemA = a; itemB = b; itemSeam = line;
    }

    private int itemA, itemB, itemSeam;

    private void colours(Look l) {
        paint(l);
        at(sets, 4, l.eyes(), thingPixel);
        gl.set4v(s.skinSet, 5, sets);
    }

    /** Draws everything. Pass a null ball to leave it out; ahead is the time since the last simulation step. */
    public void draw(Ball ball, float ahead, float dt) {
        time += dt;
        cam.update();
        Venue w = venue;
        shadows();
        gl.viewport(cam.w, cam.h);
        gl.clear((w.fog >> 16 & 255) / 255f, (w.fog >> 8 & 255) / 255f, (w.fog & 255) / 255f);
        gl.blend(Gl.BLEND_OFF);
        gl.cull(false);

        // Sky
        gl.depth(false, false);
        gl.use(s.skyP);
        Shaders.rgb(gl, s.skyTop, w.skyTop, 1);
        Shaders.rgb(gl, s.skyHor, w.skyHor, 1);
        gl.set4(s.skySun, w.glowX, w.glowY, w.glowZ, w.sunGlow);
        gl.set4(s.skyRay, cam.tanV * cam.aspect(), cam.tanV, cam.pitch, cam.yaw);
        gl.set4(s.skyMisc, time, w.aurora, w.stars, w.clouds);
        gl.bind(quadBuf, new int[]{2});
        gl.drawTriangles(0, 3);

        // Ground
        gl.depth(true, true);
        gl.use(s.court);
        gl.setMatrix(s.courtVp, cam.vp);
        gl.sampler(s.courtGrain, 5);
        gl.bindTexture(5, grainTex);
        gl.bindTexture(noiseTex);
        color(s.courtA, w.court, w.kind());
        color(s.courtB, w.apron, w.theme);
        color(s.courtC, w.ground, 2 * cam.tanV / cam.h);
        color(s.courtD, w.lineCol, motion ? time : 0);
        color(s.courtE, w.wear(), w.theme == 4 || w.theme == 6 || w.theme == 7 ? 0 : 0.30f);
        s.light(gl, 3, w, cam, false);
        for (int i = 0; i < 3; i++) {
            gl.sampler(s.courtShade[i], i + 1);
            gl.bindTexture(i + 1, shade[i][1]);
            gl.set4v(s.courtMap[i], 1, map[i]);
        }
        gl.bind(groundBuf, Mesh.LAYOUT);
        gl.drawTriangles(0, groundN);

        // Scenery
        gl.depth(true, true);
        gl.use(s.scene);
        gl.setMatrix(s.sceneVp, cam.vp);
        gl.set1(s.sceneTime, motion ? time : 0);
        gl.bindTexture(leafTex);
        gl.sampler(s.sceneMap, 1);
        gl.bindTexture(1, noiseTex);
        s.light(gl, 0, w, cam, false);
        gl.bind(sceneBuf, Mesh.LAYOUT);
        gl.drawTriangles(0, sceneN);
        if (w.theme == 3) drawSails();
        if (w.water) {
            gl.use(s.water);
            gl.bindTexture(noiseTex);
            gl.setMatrix(s.waterVp, cam.vp);
            gl.set1(s.waterTime, motion ? time : time * 0.3f);
            Shaders.rgb(gl, s.waterCol, w.waterCol, 1);
            Shaders.rgb(gl, s.waterDeep, w.waterDeep, 1);
            s.light(gl, 2, w, cam, false);
            gl.bind(waterBuf, Mesh.LAYOUT);
            gl.drawTriangles(0, waterN);
        }

        gl.cull(false);
        gl.depth(true, false);
        gl.blend(Gl.BLEND_ALPHA);
        gl.use(s.decal);
        gl.setMatrix(s.decalVp, cam.vp);
        color(s.decalCol, w.lineCol, 0.16f);
        gl.bindTexture(fontTex);
        gl.bind(decalBuf, new int[]{3, 2});
        gl.drawTriangles(0, decalN);

        particles(dt);
        float bx = 0, by = 0, bz = 0, br = 0;
        if (ball != null) {
            bx = ball.x + ball.vx * ahead;
            by = Math.max(Court.BALL_R, ball.y + ball.vy * ahead);
            bz = ball.z + ball.vz * ahead;
            float d = (float) Math.sqrt((bx - cam.x) * (bx - cam.x) + (by - cam.y) * (by - cam.y) + (bz - cam.z) * (bz - cam.z));
            // Drawn larger than life, more so when far away, so it is easy to follow.
            br = 0.055f + 0.0037f * d;
            disc(bx - w.sunX / w.sunY * by * 0.25f, bz - w.sunZ / w.sunY * by * 0.25f, br * 1.7f + by * 0.02f, 0x101828, Math.max(0.12f, 0.5f - by * 0.07f));
        }
        marks(dt);
        // Marks on the court go under the players.
        flushSoft(true);

        // Characters
        gl.blend(Gl.BLEND_OFF);
        gl.depth(true, true);
        gl.use(s.skin);
        gl.setMatrix(s.skinVp, cam.vp);
        gl.bindTexture(noiseTex);
        s.light(gl, 1, w, cam, portrait);
        gl.set1(s.skinSun, 1);
        for (int pass = 0; pass < 2; pass++) {
            for (int i = 0; i < 2; i++) {
                Figure f = i == 0 ? near : far;
                if (f == null) continue;
                paint(f.look);
                s.layer(gl, i == 0 ? 0.30f : 1.25f, i == 0 ? 1.2f : 1.8f, 0);
                gl.set4v(s.skinBones, Figure.BONES * 3, f.bones);
                f.draw(gl, pass == 1);
            }
            if (pass == 0) ghosts(dt);
            if (pass == 0 && ball != null) {
                squash = Math.max(0, squash - dt * 9);
                drawBall(ball, bx, by, bz, br * (1 + 0.16f * squash), br * (1 - 0.34f * squash), dt);
            }
            gl.blend(Gl.BLEND_ALPHA);
            gl.depth(true, false);
        }
        if (ball != null) {
            softN = 0;
            if (dt > 0) {
                for (int i = tx.length - 1; i > 0; i--) {
                    tx[i] = tx[i - 1]; ty[i] = ty[i - 1]; tz[i] = tz[i - 1];
                }
                tx[0] = bx; ty[0] = by; tz[0] = bz;
                trailN = Math.min(tx.length, trailN + 1);
            }
            strobe(bx, by, bz, br, dt);
            if (trail) ribbon(br * 0.55f, Math.min(1, Math.max(0, (ball.speed() - 7) / 20)) * 0.42f);
        } else {
            trailN = softN = 0;
            for (float[] q : shot) q[3] = 0;
        }
        fans(dt);
        puffs(dt);
        flyers();
        flushSoft(false);
        if (finish > 0) glow.finish(cam.w, cam.h, w, finish > 1, portrait ? 0.35f : 0.5f);
    }

    /** 2: colours of dusk and glow, 1: the colours only, for slower phones, 0: neither. */
    public int finish = 2;
    private final Glow glow;

    private void color(int loc, int c, float a) {
        gl.set4(loc, (c >> 16 & 255) / 255f, (c >> 8 & 255) / 255f, (c & 255) / 255f, a);
    }

    private int send(int buf, float[] d, int n) {
        if (buf < 0) return gl.buffer(d, n, true);
        gl.update(buf, d, n);
        return buf;
    }

    /** Colours of the ball: felt, second half and seam. */
    public int feltA = 0xE6F06C, feltB = 0xE6F06C, seam = 0xFBFBEF;
    private float roll;
    private int ballBuf, ballIndex, ballFaces;
    private final float[] ballBones = new float[12];

    private void sphere() {
        int rows = 20, cols = 32;
        float[] v = new float[(rows + 1) * (cols + 1) * Models.Builder.STRIDE];
        short[] f = new short[rows * cols * 6];
        int n = 0;
        for (int i = 0; i <= rows; i++) for (int j = 0; j <= cols; j++) {
            double a = Math.PI * i / rows, b = 2 * Math.PI * j / cols;
            float x = (float) (Math.sin(a) * Math.cos(b)), y = (float) Math.cos(a), z = (float) (Math.sin(a) * Math.sin(b));
            float[] q = {x, y, z, x, y, z, Models.FELT, 1, 0, 0, 0, 0, 0.95f, 0, 0, 0};
            System.arraycopy(q, 0, v, n, q.length);
            n += q.length;
        }
        for (int i = 0; i < rows; i++) for (int j = 0; j < cols; j++) {
            int a = i * (cols + 1) + j, b = a + cols + 1;
            int[] q = {a, a + 1, b + 1, a, b + 1, b};
            for (int k : q) f[ballFaces++] = (short) k;
        }
        ballBuf = gl.buffer(v, n, false);
        ballIndex = gl.indices(f, ballFaces);
    }

    private final float[] cols = new float[Models.MATERIALS * 4], sets = new float[20];

    private static void at(float[] o, int i, int c, float a) {
        o[i * 4] = (c >> 16 & 255) / 255f;
        o[i * 4 + 1] = (c >> 8 & 255) / 255f;
        o[i * 4 + 2] = (c & 255) / 255f;
        o[i * 4 + 3] = a;
    }

    /** Sends a look's colours to the character shader. */
    void paint(Look l) {
        int white = 0xF4F2EC;
        // Fair skin is toned down a little, or the sun washes the features out
        int skin = Mesh.mix(l.skin, 0xD08A62, Math.max(0, Math.min(0.36f, ((l.skin >> 8 & 255) - 150) / 170f)));
        int[] c = {skin, l.shirt, l.bottom, white, l.shoe, 0xF2F0EA, 0x7A4A34, l.shoeTrim(), white, l.hair, 0xFFFFFF, l.hair, l.cloth(), 0x15100E,
            l.racket, 0x2B2D31, 0x1C1D20, l.strings, 0xFFFFFF};
        for (int i = 0; i < c.length; i++) at(cols, i, c[i], 1);
        at(sets, 0, l.second, l.pattern);
        at(sets, 1, l.trim, 0);
        at(sets, 2, l.racketTip, 0);
        at(sets, 3, l.hair, 0);
        at(sets, 4, l.eyes(), 2 * cam.tanV / cam.h);
        gl.set4v(s.skinCol, Models.MATERIALS, cols);
        gl.set4v(s.skinSet, 5, sets);
    }

    void paintBall() {
        at(cols, Models.FELT, feltA, 1);
        at(sets, 0, feltB, 0);
        at(sets, 1, seam, 0);
        at(sets, 4, 0, 2 * cam.tanV / cam.h);
        gl.set4v(s.skinCol, Models.MATERIALS, cols);
        gl.set4v(s.skinSet, 5, sets);
    }

    /** A felt ball with its curved seam, rolling in the direction it flies. */
    private void drawBall(Ball b, float x, float y, float z, float wide, float high, float dt) {
        float flat = (float) Math.sqrt(b.vx * b.vx + b.vz * b.vz) + 1e-3f, dx = b.vx / flat, dz = b.vz / flat;
        if (flat < 0.05f) { dx = 0; dz = 1; }
        roll = (roll + dt * Math.min(9, 1.5f + flat * 0.35f)) % 6.2831853f;
        float c = (float) Math.cos(roll), s1 = (float) Math.sin(roll);
        // Columns: side, up and along, turned about the side axis
        float[] m = {dz * wide, s1 * dx * wide, c * dx * wide, x, 0, c * high, -s1 * high, y, -dx * wide, s1 * dz * wide, c * dz * wide, z};
        System.arraycopy(m, 0, ballBones, 0, 12);
        int fa = feltA, fb = feltB;
        if (weak) feltA = feltB = 0xFFB428;
        paintBall();
        feltA = fa; feltB = fb;
        s.layer(gl, weak ? 2.2f : 1.5f, 0, 0);
        gl.set4v(s.skinBones, 3, ballBones);
        gl.bind(ballBuf, Models.Builder.LAYOUT);
        gl.drawIndexed(ballIndex, 0, ballFaces);
    }

    /** For each shadow picture: middle x and z, one over half its width, strength. */
    private final float[][] map = new float[3][4];
    private final int[][] shade = new int[3][];
    private int[] rough, roughWide;
    private boolean shadeStale;

    private void soften(int[] from, int[] to, int size, float sharp, float wide, float grow) {
        gl.into(to);
        gl.viewport(size, size);
        gl.use(s.blur);
        gl.bindTexture(from[1]);
        gl.set4(s.blurSet, sharp, wide, grow, 0);
        gl.bind(quadBuf, new int[]{2});
        gl.drawTriangles(0, 3);
    }

    /** Draws what the sun sees onto pictures of the ground: the scenery once, the players every frame. */
    private void shadows() {
        Venue w = venue;
        float tilt = (float) Math.sqrt(w.sunX * w.sunX + w.sunZ * w.sunZ) / w.sunY;
        gl.blend(Gl.BLEND_OFF);
        gl.cull(false);
        gl.depth(false, false);
        if (shadeStale) {
            shadeStale = false;
            float[] q = map[0];
            q[0] = 0; q[1] = -1; q[2] = 1 / 25f; q[3] = w.shade;
            gl.into(roughWide);
            gl.viewport(1024, 1024);
            gl.clearTo(0, 0, 0, 0);
            gl.use(s.castScene);
            gl.set4v(s.castSceneMap, 1, q);
            gl.set4(s.castSceneSun, w.sunX, w.sunY, w.sunZ, 0);
            gl.set1(s.castSceneTime, 0);
            gl.bindTexture(leafTex);
            gl.bind(sceneBuf, Mesh.LAYOUT);
            gl.drawTriangles(0, sceneN);
            soften(roughWide, shade[0], 1024, 0.0008f, 0.0075f, 1);
        }
        for (int i = 0; i < 2; i++) {
            Figure f = i == 0 ? near : far;
            float[] q = map[i + 1];
            q[3] = 0;
            if (f == null) continue;
            float half = 1.35f + 1.05f * tilt, l = tilt * w.sunY;
            q[0] = f.x - (l < 1e-3f ? 0 : w.sunX / l) * tilt * 1.05f;
            q[1] = f.z - (l < 1e-3f ? 0 : w.sunZ / l) * tilt * 1.05f;
            q[2] = 1 / half;
            q[3] = w.shade;
            gl.blend(Gl.BLEND_OFF);
            gl.into(rough);
            gl.viewport(256, 256);
            gl.clearTo(0, 0, 0, 0);
            gl.use(s.cast);
            gl.set4v(s.castMap, 1, q);
            gl.set4(s.castSun, w.sunX, w.sunY, w.sunZ, 0);
            gl.set4v(s.castBones, Figure.BONES * 3, f.bones);
            f.draw(gl, false);
            soften(rough, shade[i + 1], 256, 0.004f, 0.034f * 1.6f / half, 1);
        }
        gl.into(null);
    }

    /** A tapering streak through the ball's last positions, always turned towards the camera. */
    private void ribbon(float r, float a) {
        float lx = 0, ly = 0, lz = 0, lw = 0;
        int streak = Mesh.mix(feltA, 0xFFFFFF, 0.75f);
        for (int i = 0; i < trailN; i++) {
            int j = Math.min(trailN - 1, i + 1), h = Math.max(0, i - 1);
            float dx = tx[h] - tx[j], dy = ty[h] - ty[j], dz = tz[h] - tz[j];
            float ex = cam.x - tx[i], ey = cam.y - ty[i], ez = cam.z - tz[i];
            float cx = dy * ez - dz * ey, cy = dz * ex - dx * ez, cz = dx * ey - dy * ex;
            float l = (float) Math.sqrt(cx * cx + cy * cy + cz * cz);
            if (l < 1e-5f) continue;
            float k = 1 - i / (float) tx.length, w = r * (0.25f + 0.75f * k) / l;
            cx *= w; cy *= w; cz *= w;
            if (lw > 0) {
                float a0 = a * lw * lw, a1 = a * k * k;
                float ox = tx[i - 1], oy = ty[i - 1], oz = tz[i - 1], nx = tx[i], ny = ty[i], nz = tz[i];
                for (int s = -1; s <= 1; s += 2) {
                    sv(ox, oy, oz, 0, 0, 0, streak, a0); sv(ox + s * lx, oy + s * ly, oz + s * lz, 1, 0, 0, streak, a0); sv(nx + s * cx, ny + s * cy, nz + s * cz, 1, 0, 0, streak, a1);
                    sv(ox, oy, oz, 0, 0, 0, streak, a0); sv(nx + s * cx, ny + s * cy, nz + s * cz, 1, 0, 0, streak, a1); sv(nx, ny, nz, 0, 0, 0, streak, a1);
                }
            }
            lx = cx; ly = cy; lz = cz; lw = k;
        }
    }

    private void drawSails() {
        float a = motion ? time * 0.22f : 0.6f, c = (float) Math.cos(a), sn = (float) Math.sin(a);
        sails.n = 0;
        if (sails.v.length < sailsBase.n) sails.v = new float[sailsBase.n];
        for (int i = 0; i < sailsBase.n; i += Mesh.STRIDE) {
            float x = sailsBase.v[i], y = sailsBase.v[i + 1], nx = sailsBase.v[i + 3], ny = sailsBase.v[i + 4];
            System.arraycopy(sailsBase.v, i, sails.v, i, Mesh.STRIDE);
            sails.v[i] = x * c - y * sn + Venue.MILL_X;
            sails.v[i + 1] = x * sn + y * c + 8.0f;
            sails.v[i + 2] += Venue.MILL_Z + 3.1f;
            sails.v[i + 3] = nx * c - ny * sn;
            sails.v[i + 4] = nx * sn + ny * c;
        }
        sails.n = sailsBase.n;
        sailBuf = send(sailBuf, sails.v, sails.n);
        gl.bind(sailBuf, Mesh.LAYOUT);
        gl.drawTriangles(0, sails.count());
    }

    private void particles(float dt) {
        if (venue.particles == Venue.P_NONE || venue.particles == Venue.P_GULLS) return;
        float m = motion ? 1 : 0.25f;
        for (float[] p : part) {
            float a = p[3] + time * p[4];
            switch (venue.particles) {
                case Venue.P_PETALS:
                    p[0] += dt * m * (0.5f + 0.4f * (float) Math.sin(a));
                    p[1] -= dt * m * 0.45f * p[4];
                    p[2] += dt * m * 0.25f * (float) Math.cos(a);
                    break;
                case Venue.P_SNOW:
                    p[0] += dt * m * 0.25f * (float) Math.sin(a);
                    p[1] -= dt * m * 0.75f * p[4];
                    break;
                default:
                    p[0] += dt * m * 0.18f * (float) Math.sin(a * 0.7f);
                    p[1] += dt * m * 0.12f * (float) Math.cos(a * 0.9f);
                    p[2] += dt * m * 0.16f * (float) Math.cos(a * 0.6f);
            }
            if (p[1] < 0.05f || p[1] > 9.5f || Math.abs(p[0]) > 16) spawn(p, false);
            if (venue.particles == Venue.P_FIREFLIES || venue.particles == Venue.P_MOTES) p[1] = Math.min(p[1], 5);
        }
    }

    private void flyers() {
        int k = venue.particles;
        if (k == Venue.P_GULLS) {
            for (int i = 0; i < 5; i++) {
                float a = time * (0.10f + 0.013f * i) + i * 1.7f, r = 26 + i * 5;
                float x = (float) Math.cos(a) * r - 4, z = -70 + (float) Math.sin(a) * r * 0.5f, y = 7.5f + i * 0.7f + (float) Math.sin(a * 3);
                float f = 0.55f * (float) Math.sin(time * 3.2f + i * 2);
                gull(x, y, z, f, 1);
                gull(x, y, z, f, -1);
            }
            return;
        }
        if (k == Venue.P_NONE) return;
        for (float[] p : part) {
            if (p[2] > cam.z - 4) continue;
            float tw = 0.5f + 0.5f * (float) Math.sin(time * (0.8f + p[5]) + p[3]);
            if (k == Venue.P_PETALS) sprite(p[0], p[1], p[2], 0.026f + 0.016f * p[5], p[6] < 0.5f ? 0xE59AA6 : 0xEDB0AC, 0.6f);
            else if (k == Venue.P_SNOW) sprite(p[0], p[1], p[2], 0.020f + 0.018f * p[5], 0xC4D6F4, 0.55f);
            else if (k == Venue.P_FIREFLIES) sprite(p[0] * 1.2f, p[1] * 0.5f, p[2], 0.05f, 0xFFF1A8, 0.65f * tw);
            else sprite(p[0], p[1], p[2], 0.022f, 0xFFF4D6, 0.5f * tw);
        }
    }

    private void gull(float x, float y, float z, float f, int d) {
        float mx = x + d * 0.7f, ex = x + d * 1.5f;
        float my = y + 0.35f * f + 0.15f, ey = y + 0.25f * f;
        sv(x, y, z, 0, 0, 0, 0xFFFFFF, 0.9f); sv(mx, my, z, 0, 0, 0, 0xFFFFFF, 0.9f); sv(mx, my - 0.16f, z, 0, 0, 0, 0xFFFFFF, 0.9f);
        sv(mx, my, z, 0, 0, 0, 0xFFFFFF, 0.9f); sv(ex, ey, z, 0, 0, 0, 0xF0F4F4, 0.9f); sv(mx, my - 0.16f, z, 0, 0, 0, 0xFFFFFF, 0.9f);
    }

    private void flushSoft(boolean ground) {
        if (softN == 0) return;
        gl.blend(Gl.BLEND_ALPHA);
        gl.cull(false);
        gl.depth(true, false);
        gl.use(s.soft);
        gl.setMatrix(s.softVp, cam.vp);
        float[] r = cam.right();
        gl.set4(s.softRight, r[0], r[1], r[2], 0);
        r = cam.up();
        gl.set4(s.softUp, r[0], r[1], r[2], 0);
        softBuf = send(softBuf, soft, softN);
        gl.bind(softBuf, SOFT);
        gl.drawTriangles(0, softN / 10);
        softN = 0;
    }
}
