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

    public World(Gl gl, Shaders s) {
        this.gl = gl;
        this.s = s;
        quadBuf = gl.buffer(new float[]{-1, -1, 3, -1, -1, 3}, 6, false);
        Venue.sails(sailsBase);
    }

    public void setVenue(Venue v) {
        if (v == venue) return;
        venue = v;
        for (int b : new int[]{sceneBuf, shadowBuf, waterBuf}) if (b >= 0) gl.delete(b);
        waterBuf = -1;
        Mesh m = new Mesh(77 + v.theme), sh = new Mesh(1), wa = new Mesh(1);
        v.build(m, sh, wa);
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
            gl.setMatrix(s.waterVp, cam.vp);
            gl.set1(s.waterTime, motion ? time : time * 0.3f);
            Shaders.rgb(gl, s.waterCol, w.waterCol, 1);
            Shaders.rgb(gl, s.waterDeep, w.waterDeep, 1);
            s.light(gl, 2, w, cam, false);
            gl.bind(waterBuf, Mesh.LAYOUT);
            gl.drawTriangles(0, waterN);
        }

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
            dyn.origin().color(0xE9F27A).blob(bx, by, bz, br, br, br, 7, 12, 0);
            gl.use(s.scene);
            dynBuf = send(dynBuf, dyn.v, dyn.n);
            gl.bind(dynBuf, Mesh.LAYOUT);
            gl.drawTriangles(0, dyn.count());
            softN = 0;
            if (trail && dt > 0) {
                float sp = ball.speed();
                for (int i = tx.length - 1; i > 0; i--) {
                    tx[i] = tx[i - 1]; ty[i] = ty[i - 1]; tz[i] = tz[i - 1];
                }
                tx[0] = bx; ty[0] = by; tz[0] = bz;
                trailN = Math.min(tx.length, trailN + 1);
                float a = Math.min(1, Math.max(0, (sp - 9) / 18)) * 0.30f;
                for (int i = 1; i < trailN; i++) {
                    float k = 1 - i / (float) tx.length;
                    sprite(tx[i], ty[i], tz[i], br * (0.35f + 0.65f * k), 0xF7F9D8, a * k);
                }
            }
        } else trailN = 0;
        flyers();
        flushSoft(false);
    }

    private int send(int buf, float[] d, int n) {
        if (buf < 0) return gl.buffer(d, n, true);
        gl.update(buf, d, n);
        return buf;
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
