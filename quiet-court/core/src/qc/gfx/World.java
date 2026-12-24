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

    private int sceneBuf = -1, sceneN, shadowBuf = -1, shadowN, waterBuf = -1, waterN, sailBuf = -1, quadBuf;
    private int dynBuf = -1, softBuf = -1;
    private final Mesh dyn = new Mesh(1), sails = new Mesh(1), sailsBase = new Mesh(1);
    private float[] soft = new float[10 * 4000];
    private int softN;
    private final float[][] part = new float[90][7];
    private final Random rnd = new Random(5);
    private final float[] tx = new float[14], ty = new float[14], tz = new float[14];
    private int trailN;

    private int groundBuf = -1, groundN, noiseTex, decalBuf = -1, decalN;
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

    public World(Gl gl, Shaders s, Ui.Font font) {
        this.gl = gl;
        this.s = s;
        quadBuf = gl.buffer(new float[]{-1, -1, 3, -1, -1, 3}, 6, false);
        Venue.sails(sailsBase);
        this.font = font;
        fontTex = gl.alphaTexture(font.tw, font.th, font.pixels);
        noiseTex = gl.tileTexture(256, 256, noise(256));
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
        for (int b : new int[]{sceneBuf, shadowBuf, waterBuf}) if (b >= 0) gl.delete(b);
        waterBuf = -1;
        Mesh m = new Mesh(77 + v.theme), sh = new Mesh(1), wa = new Mesh(1);
        v.build(m, sh, wa);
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
        shadowBuf = gl.buffer(sh.v, sh.n, false);
        shadowN = sh.count();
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


    /** Draws everything. Pass a null ball to leave it out; ahead is the time since the last simulation step. */
    public void draw(Ball ball, float ahead, float dt) {
        time += dt;
        cam.update();
        Venue w = venue;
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
        gl.bindTexture(noiseTex);
        color(s.courtA, w.court, w.kind());
        color(s.courtB, w.apron, w.theme);
        color(s.courtC, w.ground, 2 * cam.tanV / cam.h);
        color(s.courtD, w.lineCol, motion ? time : 0);
        color(s.courtE, w.wear(), w.theme == 4 || w.theme == 6 || w.theme == 7 ? 0 : 0.30f);
        s.light(gl, 3, w, cam, false);
        gl.bind(groundBuf, Mesh.LAYOUT);
        gl.drawTriangles(0, groundN);

        // Scenery
        gl.depth(true, true);
        gl.cull(true);
        gl.use(s.scene);
        gl.setMatrix(s.sceneVp, cam.vp);
        gl.set1(s.sceneTime, motion ? time : 0);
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
        color(s.decalCol, w.lineCol, 0.42f);
        gl.bindTexture(fontTex);
        gl.bind(decalBuf, new int[]{3, 2});
        gl.drawTriangles(0, decalN);

        // Shadows on the ground, each spot darkened once.
        gl.cull(false);
        gl.depth(true, false);
        gl.blend(Gl.BLEND_ALPHA);
        gl.stencil(Gl.STENCIL_ONCE);
        gl.use(s.shadow);
        gl.setMatrix(s.shadowVp, cam.vp);
        gl.set4(s.shadowSun, w.sunX, w.sunY, w.sunZ, 0.012f);
        gl.set4(s.shadowCol, 0.10f, 0.12f, 0.20f, w.shadow);
        float[] id = new float[Figure.BONES * 12];
        for (int i = 0; i < Figure.BONES; i++) id[i * 12] = id[i * 12 + 5] = id[i * 12 + 10] = 1;
        gl.set4v(s.shadowBones, Figure.BONES * 3, id);
        gl.bind(shadowBuf, new int[]{3, 3, 3, 1});
        gl.drawTriangles(0, shadowN);
        for (int i = 0; i < 2; i++) {
            Figure f = i == 0 ? near : far;
            if (f == null) continue;
            gl.set4v(s.shadowBones, Figure.BONES * 3, f.bones);
            gl.bind(f.vbo(gl), Figure.LAYOUT);
            gl.drawTriangles(0, f.count());
        }
        gl.stencil(Gl.STENCIL_OFF);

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
        s.light(gl, 1, w, cam, portrait);
        for (int i = 0; i < 2; i++) {
            Figure f = i == 0 ? near : far;
            if (f == null) continue;
            gl.set4v(s.skinBones, Figure.BONES * 3, f.bones);
            gl.bind(f.vbo(gl), Figure.LAYOUT);
            gl.drawTriangles(0, f.count());
        }
        if (ball != null) {
            dyn.n = 0;
            squash = Math.max(0, squash - dt * 9);
            float flat = 1 - 0.34f * squash, wide = 1 + 0.16f * squash;
            paintBall(ball, bx, by, bz, br * wide, br * flat, dt);
            gl.use(s.scene);
            dynBuf = send(dynBuf, dyn.v, dyn.n);
            gl.bind(dynBuf, Mesh.LAYOUT);
            gl.drawTriangles(0, dyn.count());
            softN = 0;
            if (dt > 0) {
                for (int i = tx.length - 1; i > 0; i--) {
                    tx[i] = tx[i - 1]; ty[i] = ty[i - 1]; tz[i] = tz[i - 1];
                }
                tx[0] = bx; ty[0] = by; tz[0] = bz;
                trailN = Math.min(tx.length, trailN + 1);
            }
            if (trail) ribbon(br, Math.min(1, Math.max(0, (ball.speed() - 7) / 20)) * 0.42f);
        } else trailN = 0;
        puffs(dt);
        flyers();
        flushSoft(false);
    }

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

    /** A felt ball with its curved seam, rolling in the direction it flies. */
    private void paintBall(Ball b, float x, float y, float z, float wide, float high, float dt) {
        dyn.origin().color(feltA).blob(x, y, z, wide, high, wide, 14, 20, 0);
        float flat = (float) Math.sqrt(b.vx * b.vx + b.vz * b.vz) + 1e-3f, dx = b.vx / flat, dz = b.vz / flat;
        if (flat < 0.05f) { dx = 0; dz = 1; }
        roll = (roll + dt * Math.min(9, 1.5f + flat * 0.35f)) % 6.2831853f;
        float c = (float) Math.cos(roll), s = (float) Math.sin(roll);
        for (int i = 0; i < dyn.n; i += Mesh.STRIDE * 3) {
            float nx = 0, ny = 0, nz = 0;
            for (int k = 0; k < 3; k++) {
                int o = i + k * Mesh.STRIDE;
                nx += dyn.v[o + 3]; ny += dyn.v[o + 4]; nz += dyn.v[o + 5];
            }
            float along = (nx * dx + nz * dz) / 3, side = (nx * dz - nz * dx) / 3, up = ny / 3;
            float f = along * c - up * s, u = along * s + up * c;
            float q = side - 1.75f * f * u;
            int col = Math.abs(q) < 0.13f ? seam : q > 0 ? feltA : feltB;
            for (int k = 0; k < 3; k++) {
                int o = i + k * Mesh.STRIDE;
                dyn.v[o + 6] = (col >> 16 & 255) / 255f; dyn.v[o + 7] = (col >> 8 & 255) / 255f; dyn.v[o + 8] = (col & 255) / 255f;
            }
        }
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
                float x = (float) Math.cos(a) * r - 4, z = -70 + (float) Math.sin(a) * r * 0.5f, y = 13 + i * 1.6f + (float) Math.sin(a * 3);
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
            if (k == Venue.P_PETALS) sprite(p[0], p[1], p[2], 0.045f + 0.03f * p[5], p[6] < 0.5f ? 0xF8CBD0 : 0xFCE6E2, 0.85f);
            else if (k == Venue.P_SNOW) sprite(p[0], p[1], p[2], 0.03f + 0.03f * p[5], 0xF4F8FF, 0.75f);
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
