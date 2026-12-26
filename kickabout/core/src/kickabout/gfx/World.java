package kickabout.gfx;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;

import kickabout.Rng;
import kickabout.U;
import kickabout.data.Gear;
import kickabout.sim.Match;
import kickabout.sim.Pitch;
import kickabout.sim.Player;

/** Draws the 3D scene: stadium, pitch, players, ball, nets, markers. */
public final class World {
    private static final class Prog {
        final int id;
        final java.util.HashMap<String, Integer> u = new java.util.HashMap<String, Integer>();
        final Gl gl;
        Prog(Gl gl, String v, String f) { this.gl = gl; id = gl.program(v, f, null); }
        int u(String n) { Integer i = u.get(n); if (i == null) { i = gl.uniform(id, n); u.put(n, i); } return i; }
    }

    private final Gl gl;
    final Font font;
    private final Prog world, body, grass, ballP, fxP, netP, signP;
    private final Body figure = new Body();
    private final Animator anim = new Animator();
    private final Fx fx;
    private final int noise;
    private int[] signs;
    private int[] ground, ballMesh, goals, net;
    private Stadium stadium;
    private Look[] looks;
    public final float[] view = new float[16], proj = new float[16], vp = new float[16];
    public final Camera cam = new Camera();
    private final float[] rot = {1, 0, 0, 0, 0, 1, 0, 0, 0, 0, 1, 0};
    private float lastBx, lastBz, lastBy;
    private final float[] netHit = {0, 0, 0, 0};
    private float netV;
    public float cheer;
    private float clock;
    // Ball trail.
    private final float[] trail = new float[16 * 3];
    private int trailN;
    // Dust puffs: x y z age size.
    private final float[] dust = new float[24 * 5];
    private int dustAt;
    /** Triangles sent last frame, for the performance test. */
    public int drawCalls;

    // Confetti: x y z vx vy vz age colour.
    private final float[] paper = new float[110 * 8];
    private final Rng paperR = new Rng(5);

    public World(Gl gl, Font font) {
        this.gl = gl; this.font = font;
        world = new Prog(gl, Shaders.WORLD_V, Shaders.WORLD_F);
        body = new Prog(gl, Shaders.BODY_V, Shaders.BODY_F);
        grass = new Prog(gl, Shaders.GRASS_V, Shaders.GRASS_F);
        ballP = new Prog(gl, Shaders.BALL_V, Shaders.BALL_F);
        fxP = new Prog(gl, Shaders.FX_V, Shaders.FX_F);
        netP = new Prog(gl, Shaders.NET_V, Shaders.NET_F);
        signP = new Prog(gl, Shaders.SIGN_V, Shaders.SIGN_F);
        figure.build(gl);
        gl.use(body.id);
        for (int i = 0; i < Body.BONES; i++) { gl.u1f(body.u("uGirth[" + i + "]"), Body.GIRTH[i]); gl.u1f(body.u("uLength[" + i + "]"), Body.LENGTH[i]); }
        fx = new Fx(gl);
        noise = noiseTexture();
        Mesher m = new Mesher();
        float s = 230;
        m.quad(-s, 0, s, s, 0, s, s, 0, -s, -s, 0, -s, 0xFFFFFF, 0xFFFFFF);
        ground = m.build(gl);
        m = new Mesher();
        float[] rings = new float[42];
        for (int i = 0; i < 21; i++) { float a = -U.PI / 2 + U.PI * i / 20; rings[i * 2] = U.sin(a); rings[i * 2 + 1] = Math.max(0, U.cos(a)); }
        m.lathe(0, 0, 0, 34, 0xFFFFFF, 0xFFFFFF, rings);
        ballMesh = m.build(gl);
        goalMeshes();
        for (int i = 0; i < dust.length; i += 5) dust[i + 3] = 9;
        for (int i = 0; i < paper.length; i += 8) paper[i + 6] = 99;
    }

    private int noiseTexture() {
        int n = 256;
        ByteBuffer b = ByteBuffer.allocateDirect(n * n * 4);
        float[][] ch = new float[3][n * n];
        Rng r = new Rng(77);
        for (int c = 0; c < 3; c++) for (int oct = 0; oct < 5; oct++) {
            int g = 8 << oct;
            float[] v = new float[g * g];
            for (int i = 0; i < v.length; i++) v[i] = r.f();
            float w = c == 0 ? 0.5f / (1 + oct * 0.6f) : 0.18f + oct * 0.05f;
            for (int y = 0; y < n; y++) for (int x = 0; x < n; x++) {
                float fx = x * g / (float) n, fy = y * g / (float) n;
                int x0 = (int) fx, y0 = (int) fy, x1 = (x0 + 1) % g, y1 = (y0 + 1) % g;
                float tx = U.smooth(0, 1, fx - x0), ty = U.smooth(0, 1, fy - y0);
                ch[c][y * n + x] += w * U.lerp(U.lerp(v[y0 * g + x0], v[y0 * g + x1], tx), U.lerp(v[y1 * g + x0], v[y1 * g + x1], tx), ty);
            }
        }
        for (int c = 0; c < 3; c++) {
            float lo = 9, hi = -9;
            for (float f : ch[c]) { lo = Math.min(lo, f); hi = Math.max(hi, f); }
            for (int i = 0; i < n * n; i++) ch[c][i] = (ch[c][i] - lo) / (hi - lo);
        }
        for (int i = 0; i < n * n; i++) b.put((byte) (ch[0][i] * 255)).put((byte) (ch[1][i] * 255)).put((byte) (ch[2][i] * 255)).put((byte) 255);
        b.flip();
        return gl.texture(n, n, 4, b, true, true);
    }

    private void goalMeshes() {
        Mesher m = new Mesher();
        float w = Pitch.GW + Pitch.POST_R, h = Pitch.GH + Pitch.POST_R, r = 0.095f, d = Pitch.GD;
        m.kind = 200;
        for (int s = -1; s <= 1; s += 2) {
            float x = s * Pitch.HL, b = s * (Pitch.HL + d), t = s * (Pitch.HL + d - 0.6f);
            m.pole(x, 0, -w, x, h, -w, r, 10, 0xFFFFFF); m.pole(x, 0, w, x, h, w, r, 10, 0xF7F8FA); m.pole(x, h, -w - r, x, h, w + r, r, 10, 0xFFFFFF);
            for (int k = -1; k <= 1; k += 2) { m.pole(x, h, k * w, t, h, k * w, 0.04f, 6, 0xDDE2E8); m.pole(t, h, k * w, b, 0, k * w, 0.04f, 6, 0xDDE2E8); m.pole(x, 0.04f, k * w, b, 0.04f, k * w, 0.04f, 6, 0xDDE2E8); }
            m.pole(b, 0.04f, -w, b, 0.04f, w, 0.04f, 6, 0xDDE2E8);
            // Corner flags.
            for (int k = -1; k <= 1; k += 2) {
                float cz = k * Pitch.HW;
                m.pole(x, 0, cz, x, 1.5f, cz, 0.035f, 6, 0xF6E27A);
                m.quad(x, 1.05f, cz, x - s * 0.5f, 1.2f, cz, x - s * 0.5f, 1.25f, cz, x, 1.48f, cz, 0xF2643C, 0xF2643C);
            }
        }
        goals = m.build(gl);
        m = new Mesher();
        int nz = 14, ny = 7;
        for (int s = -1; s <= 1; s += 2) {
            for (int i = 0; i < nz; i++) for (int j = 0; j < ny; j++) {
                float z0 = U.lerp(-w, w, i / (float) nz), z1 = U.lerp(-w, w, (i + 1f) / nz), v0 = j / (float) ny, v1 = (j + 1f) / ny;
                netQuad(m, s * (Pitch.HL + d - 0.6f * v0), h * v0, z0, s * (Pitch.HL + d - 0.6f * v0), h * v0, z1, s * (Pitch.HL + d - 0.6f * v1), h * v1, z1, s * (Pitch.HL + d - 0.6f * v1), h * v1, z0,
                    z0 + w, h * v0, z1 + w, h * v1, 1);
            }
            netQuad(m, s * Pitch.HL, h, -w, s * Pitch.HL, h, w, s * (Pitch.HL + d - 0.6f), h, w, s * (Pitch.HL + d - 0.6f), h, -w, 0, 0, 2 * w, d - 0.6f, 0);
            for (int k = -1; k <= 1; k += 2)
                netQuad(m, s * Pitch.HL, 0, k * w, s * (Pitch.HL + d), 0, k * w, s * (Pitch.HL + d - 0.6f), h, k * w, s * Pitch.HL, h, k * w, 0, 0, d, h, 0);
        }
        net = m.build(gl);
    }

    /** Net vertices keep their mesh coordinates in the colour channels (16 = one unit). */
    private static void netQuad(Mesher m, float ax, float ay, float az, float bx, float by, float bz, float cx, float cy, float cz, float dx, float dy, float dz,
                                float u0, float v0, float u1, float v1, int flex) {
        int a = m.vert(ax, ay, az, 0, 0, 1, uv(u0, v0, flex * (ay < 0.01f ? 0 : 1))), b = m.vert(bx, by, bz, 0, 0, 1, uv(u1, v0, flex * (by < 0.01f ? 0 : 1)));
        int c = m.vert(cx, cy, cz, 0, 0, 1, uv(u1, v1, flex)), d = m.vert(dx, dy, dz, 0, 0, 1, uv(u0, v1, flex));
        m.tri(a, b, c); m.tri(a, c, d);
    }

    private static int uv(float u, float v, int flex) { return ((flex * 255) << 16) | (U.clampi(Math.round(u * 16), 0, 255) << 8) | U.clampi(Math.round(v * 16), 0, 255); }

    /** Prepare a ground and two teams. */
    public void setMatch(Match m, int ground) {
        int h = m.teams[0].club.shirt, a = m.teams[1].club.shirt;
        // The old mesh is replaced in place; a match change is a natural pause.
        Stadium s = new Stadium(ground, h, a);
        if (stadium != null) gl.upload(stadium.mesh, null, -1, null, -1, false);
        s.upload(gl);
        stadium = s;
        letter(m);
        relook(m);
        for (int i = 0; i < paper.length; i += 8) paper[i + 6] = 99;
        anim.reset();
        trailN = 0;
        cheer = 0;
    }

    public void relook(Match m) { looks = Look.forMatch(m); }
    /** Height of the ball while it is being kept up, k running 0..1 between touches. */
    public static float keepUp(float k, float every) { return 0.40f + 0.30f * Pitch.GRAVITY * every * every * k * (1 - k); }
    public int grain() { return noise; }
    public int stadiumTriangles() { return stadium.triangles(); }

    public void netHit(float x, float y, float z, float speed) { netHit[0] = x; netHit[1] = y; netHit[2] = z; netV = Math.min(9, speed * 0.45f); netHit[3] = 0.05f; }
    /** Paper thrown from behind the goal at x sign end, in two colours. */
    public void confetti(float end, int a, int b) {
        for (int i = 0; i < paper.length; i += 8) {
            paper[i] = end * (Pitch.HL + paperR.range(-3, 3)); paper[i + 1] = paperR.range(3, 7); paper[i + 2] = paperR.range(-13, 13);
            paper[i + 3] = -end * paperR.range(2, 10); paper[i + 4] = paperR.range(3, 8); paper[i + 5] = paperR.range(-2, 5);
            paper[i + 6] = -paperR.range(0, 0.5f); paper[i + 7] = i / 8 % 3 == 0 ? 0xFFF6E3 : i / 8 % 3 == 1 ? a : b;
        }
    }

    /** Club names and the ground's name on the boards. */
    private void letter(Match m) {
        String[] t = {m.teams[0].club.name, "Road to Cup", m.teams[1].club.name, Stadium.NAMES[stadium.id]};
        int max = 4000;
        ByteBuffer vb = ByteBuffer.allocateDirect(max * 4 * 28).order(ByteOrder.nativeOrder()), ib = ByteBuffer.allocateDirect(max * 24).order(ByteOrder.nativeOrder());
        int n = 0, k = 0;
        for (float[] s : stadium.signs) {
            String str = t[k++ % 4];
            float size = 0.62f, w = font.width(str, size);
            if (w > s[5]) { size *= s[5] / w; w = s[5]; }
            float q = size / font.size, u = -w / 2;
            int ink = U.luma((int) s[6]) > 0.6f ? 0x1C2C44 : 0xFFFFFF;
            for (int i = 0; i < str.length() && n < max; i++) {
                Font.Glyph g = font.glyph(str.charAt(i));
                if (g.w > 0) {
                    float u0 = u + g.ox * q, u1 = u0 + g.w * q, y1 = s[1] - size * 0.355f - g.oy * q, y0 = y1 - g.h * q;
                    corner(vb, s, u0, y0, g.u0, g.v1, ink); corner(vb, s, u1, y0, g.u1, g.v1, ink); corner(vb, s, u1, y1, g.u1, g.v0, ink); corner(vb, s, u0, y1, g.u0, g.v0, ink);
                    int b = n * 4;
                    ib.putInt(b).putInt(b + 1).putInt(b + 2).putInt(b).putInt(b + 2).putInt(b + 3);
                    n++;
                }
                u += g.adv * q;
            }
        }
        vb.flip(); ib.flip();
        if (signs == null) signs = new int[4];
        int[] o = signs[0] != 0 ? signs : gl.mesh(28, new int[][]{{3, 0, 0}, {3, 0, 12}, {4, 1, 24}});
        gl.upload(o, vb, n * 4 * 28, ib, n * 24, false);
        signs = new int[]{o[0], o[1], o[2], n * 6};
    }

    private static void corner(ByteBuffer b, float[] s, float u, float y, float tu, float tv, int rgb) {
        b.putFloat(s[0] + s[3] * u).putFloat(y).putFloat(s[2] + s[4] * u).putFloat(tu).putFloat(tv).putFloat(0);
        b.put((byte) (rgb >> 16)).put((byte) (rgb >> 8)).put((byte) rgb).put((byte) 255);
    }

    public void clearTrail() { trailN = 0; }
    public void clearPaper() { for (int i = 0; i < paper.length; i += 8) paper[i + 6] = 99; }

    public void puff(float x, float z, float size) {
        int o = dustAt * 5;
        dust[o] = x; dust[o + 1] = 0.1f; dust[o + 2] = z; dust[o + 3] = 0; dust[o + 4] = size;
        dustAt = (dustAt + 1) % 24;
    }

    private void light(Prog p) {
        Stadium s = stadium;
        gl.u3f(p.u("uSun"), s.sun[0], s.sun[1], s.sun[2]);
col(p.u("uSunCol"), s.sunCol, 1); col(p.u("uInk"), s.ink, 1); col(p.u("uPaper"), s.paper, 1); col(p.u("uFog"), s.fog, 1);
        gl.bind(1, noise); gl.u1i(p.u("uGrain"), 1);
        gl.u3f(p.u("uEye"), cam.x, cam.y, cam.z);
        gl.u1f(p.u("uFogFar"), s.fogFar);
    }

    private void col(int loc, int rgb, float k) { gl.u3f(loc, ((rgb >> 16) & 255) / 255f * k, ((rgb >> 8) & 255) / 255f * k, (rgb & 255) / 255f * k); }

    private void shadow(Prog p, boolean on) {
        Stadium s = stadium;
        gl.u4f(p.u("uShadow"), s.sun[0] / s.sun[1], 0, s.sun[2] / s.sun[1], on ? 0.30f : 0);
    }

    /** markers: who to highlight; may be null for menus and replays. */
    public void draw(Scene s, Markers mk, float dt, float aspect) {
        clock += dt;
        drawCalls = 0;
        cheer = Math.max(0, cheer - dt * 0.28f);
        netV += (-netHit[3] * 90 - netV * 7) * dt; netHit[3] += netV * dt;
        cam.matrices(view, proj, aspect, dt);
        M4.mul(vp, proj, view);
        gl.blend(0); gl.depth(true, true); gl.cull(false);

        if (bare) { players(s, dt); gl.depth(false, false); return; }
        gl.use(grass.id);
        gl.m4(grass.u("uVP"), vp);
        light(grass);
        col(grass.u("uA"), stadium.grassA, 1); col(grass.u("uB"), stadium.grassB, 1); col(grass.u("uOut"), stadium.outer, 1); col(grass.u("uLine"), stadium.line, 0.95f);
        gl.u1f(grass.u("uCross"), stadium.cross);
        gl.bind(0, noise); gl.u1i(grass.u("uTex"), 0);
        gl.offset(true);
        mesh(ground);
        gl.offset(false);

        gl.use(world.id);
        gl.m4(world.u("uVP"), vp);
        light(world);
        col(world.u("uSkyLow"), stadium.skyLow, 1); col(world.u("uSkyTop"), stadium.skyTop, 1);
        gl.u1f(world.u("uTime"), clock % 1000); gl.u1f(world.u("uCheer"), Math.min(1, stadium.crowd * 0.0f + cheer));
        gl.u4f(world.u("uShadow"), 0, 0, 0, 0);
        gl.bind(0, noise); gl.u1i(world.u("uTex"), 0);
        mesh(stadium.mesh);
        mesh(goals);

        // Shadows, each pixel darkened once however many overlap.
        gl.blend(1); gl.depth(true, false); gl.once(true);
        shadow(world, true);
        mesh(goals);
        gl.use(body.id);
        gl.m4(body.u("uVP"), vp);
        light(body);
        shadow(body, true);
        for (int i = 0; i < 22; i++) if (visible(s, i)) { pose(s, i, dt); drawFigure(i, true); }
        gl.use(ballP.id);
        gl.m4(ballP.u("uVP"), vp);
        shadow(ballP, true);
        ballAt(s);
        mesh(ballMesh);
        gl.once(false);

        // Ground markers go under the players.
        gl.use(fxP.id);
        gl.m4(fxP.u("uVP"), vp);
        fx.begin();
        // A soft pool of shade under every pair of feet keeps them planted.
        for (int i = 0; i < 22; i++) if (visible(s, i)) { float up = Math.min(1, s.fig[i * Scene.F + 1]); fx.ground(s.fig[i * Scene.F], s.fig[i * Scene.F + 2], 0.62f, 0, Fx.DISC, 0, Fx.a(0x06140C, 0.42f * (1 - 0.6f * up))); }
        fx.ground(s.bx, s.bz, 0.30f + 0.10f * Math.min(3, s.by), 0, Fx.DISC, 0, Fx.a(0x06140C, 0.45f / (1 + s.by)));
        if (mk != null) markers(s, mk);
        fx.flush(gl);
        gl.blend(0); gl.depth(true, true);
        players(s, 0);

        gl.blend(1); gl.depth(true, false);
        if (signs[3] > 0) {
            gl.use(signP.id);
            gl.m4(signP.u("uVP"), vp);
            gl.bind(0, font.tex); gl.u1i(signP.u("uTex"), 0);
            float dim = 0.96f;
            gl.u3f(signP.u("uTint"), dim, dim, dim);
            mesh(signs);
        }
        gl.use(netP.id);
        gl.m4(netP.u("uVP"), vp);
        gl.u4f(netP.u("uHit"), netHit[0], netHit[1], netHit[2], netHit[3]);
        gl.u1f(netP.u("uTime"), clock % 1000);
        gl.u4f(netP.u("uTint"), 1, 1, 1, 0.75f);
        mesh(net);

        gl.use(fxP.id);
        fx.begin();
        sprites(s, dt);
        papers(dt);
        fx.flush(gl);
        gl.depth(false, false); gl.blend(0);
    }

    /** Draws the figures and the ball alone, with no ground around them. Used for the app icon. */
    public boolean bare;

    private void players(Scene s, float dt) {
        gl.use(body.id);
        gl.m4(body.u("uVP"), vp);
        light(body);
        shadow(body, false);
        gl.u1f(body.u("uFade"), 1);
        gl.bind(0, font.tex); gl.u1i(body.u("uTex"), 0);
        gl.u1f(body.u("uGroundShade"), 1);
        for (int i = 0; i < 22; i++) if (visible(s, i)) { pose(s, i, dt); if (looks[i] != null) { outline(line, 0.3f); drawFigure(i, true); outline(0, 0); } drawFigure(i, false); }
        gl.use(ballP.id);
        gl.m4(ballP.u("uVP"), vp);
        if (bare) ballAt(s);
        light(ballP);
        gl.u4f(ballP.u("uShadow"), 0, 0, 0, 0);
        ballStyle(ballGear);
        gl.u1f(ballP.u("uLine"), line * 1.3f * U.sqrt((s.bx - cam.x) * (s.bx - cam.x) + (s.by - cam.y) * (s.by - cam.y) + (s.bz - cam.z) * (s.bz - cam.z))); mesh(ballMesh);
        gl.u1f(ballP.u("uLine"), 0);
        mesh(ballMesh);
    }

    /** Width of the dark contour round players and the ball, as a share of their distance. */
    public float line = 0.0010f;

    /** Switches to drawing contours: the same mesh swollen a little and pushed back, so only its rim shows. */
    private void outline(float width, float push) { gl.u1f(body.u("uLine"), width); gl.u1f(body.u("uPush"), push); }

    private void mesh(int[] m) { gl.draw(m, 0, m[3]); drawCalls++; }

    private boolean visible(Scene s, int i) {
        int o = i * Scene.F;
        if (((int) s.fig[o + Scene.FL] & 1) != 0) return false;
        float x = s.fig[o], y = 0.9f, z = s.fig[o + 2];
        if (U.dist(x, z, cam.x, cam.z) < cam.clear) return false;
        float w = vp[3] * x + vp[7] * y + vp[11] * z + vp[15];
        if (w < 0.5f) return false;
        float cx = (vp[0] * x + vp[4] * y + vp[8] * z + vp[12]) / w, m = 1 + 3.2f * proj[0] / w;
        float cy = (vp[1] * x + vp[5] * y + vp[9] * z + vp[13]) / w, n = 1 + 3.2f * proj[5] / w;
        return Math.abs(cx) < m && Math.abs(cy) < n;
    }

    private void pose(Scene s, int i, float dt) { anim.figure(i, s, dt, clock); }
    public void wind(int fig, float w) { anim.windFig = fig; anim.wind = w; }

    private void drawFigure(int i, boolean shadow) {
        Look l = looks[i];
        gl.v4(body.u("uBone[0]"), 39, anim.out);
        if (!shadow) {
            dress(l, l.shirtNumber);
        }
        gl.draw(figure.mesh, 0, figure.bodyCount);
        gl.draw(figure.mesh, figure.hairFirst[l.hair], figure.hairCount[l.hair]);
        if (i % 11 == 0) gl.draw(figure.mesh, figure.keeperFirst, figure.keeperCount); else gl.draw(figure.mesh, figure.bareFirst, figure.bareCount);
        float dx = anim.out[3] - cam.x, dz = anim.out[11] - cam.z;
        if (!shadow && dx * dx + dz * dz < 18 * 18 * 0.25f / (cam.fov * cam.fov)) gl.draw(figure.mesh, figure.fineFirst, figure.fineCount);
        drawCalls += 3;
    }

    /** Colours, pattern and number for the next draw; number 0 leaves the back plain. */
    private void dress(Look l, int n) {
        gl.v4(body.u("uSlot[0]"), Body.SLOTS, l.slots);
        gl.u4f(body.u("uAlt"), l.slots[Body.SHIRT2 * 4], l.slots[Body.SHIRT2 * 4 + 1], l.slots[Body.SHIRT2 * 4 + 2], 1);
        gl.u1i(body.u("uPattern"), l.pattern);
        gl.u3f(body.u("uNum"), l.numberColor[0], l.numberColor[1], l.numberColor[2]);
        digit("uD0", n >= 10 ? n / 10 % 10 : n);
        digit("uD1", n % 10);
        gl.u1f(body.u("uDigits"), n >= 10 ? 2 : 1);
    }

    private void digit(String u, int d) {
        Font.Glyph g = font.glyph((char) ('0' + d));
        gl.u4f(body.u(u), g.u0, g.v0, g.u1, g.v1);
    }

    /** The ball and trail in use. */
    public Gear ballGear = Gear.ALL[Gear.BALL][0], trailGear = Gear.ALL[Gear.TRAIL][0];
    /** How the person's scorer celebrates: figure index (-1 for nobody) and which celebration. */
    public void party(int fig, int kind) { anim.partyFig = fig; anim.party = kind; }

    private void ballStyle(Gear g) {
        col(ballP.u("uBase"), g.a, 1); col(ballP.u("uDark"), g.b, 1); col(ballP.u("uAcc"), g.c, 1); gl.u1i(ballP.u("uStyle"), g.style);
    }

    private final float[] flat = new float[16], turn = new float[12];

    /** Balls drawn over the menus. at holds x, y, radius, shade for each, in units where the screen is w by h. */
    public void ballIcons(Gear[] g, float[] at, int n, float w, float h) {
        if (n == 0) return;
        java.util.Arrays.fill(flat, 0);
        flat[0] = 2 / w; flat[5] = 2 / h; flat[10] = -0.0005f; flat[12] = -1; flat[13] = -1; flat[14] = -0.9f; flat[15] = 1;
        gl.use(ballP.id); gl.blend(0); gl.depth(true, true);
        gl.m4(ballP.u("uVP"), flat);
        gl.u3f(ballP.u("uSun"), -0.42f, 0.62f, 0.66f); menuInk(ballP);
        gl.u4f(ballP.u("uShadow"), 0, 0, 0, 0);
        float a = clock * 0.5f, c = U.cos(a), s = U.sin(a), ct = 0.93f, st = 0.36f;
        turn[0] = c; turn[2] = s; turn[4] = st * s; turn[5] = ct; turn[6] = -st * c; turn[8] = -ct * s; turn[9] = st; turn[10] = ct * c;
        gl.v4(ballP.u("uRot[0]"), 3, turn);
        for (int i = 0; i < n; i++) {
            float x = at[i * 4], y = h - at[i * 4 + 1];
            gl.u3f(ballP.u("uEye"), x, y, 900);
            gl.u4f(ballP.u("uAt"), x, y, 0, at[i * 4 + 2]);
            ballStyle(g[i]);
            mesh(ballMesh);
        }
        gl.depth(false, false);
    }

    /** The menus are printed on cream paper in daylight, wherever the match is played. */
    private void menuInk(Prog p) {
        col(p.u("uSunCol"), 0xFFFFFF, 1); col(p.u("uInk"), 0x5E7383, 1); col(p.u("uPaper"), 0xFFF4D6, 1);
        gl.bind(1, noise); gl.u1i(p.u("uGrain"), 1);
    }

    private final Look itemLook = new Look();
    private final float[] itemBones = new float[Body.BONES * 12];
    private float itemX, itemY, itemS;

    /** Bone matrix for a menu item: turned about y by one angle, tipped by another, then put at its place on screen. */
    private void itemBone(int b, float ox, float oy, float oz, float roll, float yaw, float tip) {
        float cr = U.cos(roll), sr = U.sin(roll), cy = U.cos(yaw), sy = U.sin(yaw), ct = U.cos(tip), st = U.sin(tip);
        // Local axes: x forwards, y up, z to the right hand. roll turns about x, for sleeves.
        float[][] c = {{1, 0, 0}, {0, cr, sr}, {0, -sr, cr}};
        float[] off = {ox, oy, oz};
        int o = b * 12;
        for (int k = 0; k < 4; k++) {
            float x = k < 3 ? c[k][0] : off[0], y = k < 3 ? c[k][1] : off[1], z = k < 3 ? c[k][2] : off[2];
            float px = x * cy + z * sy, pz = -x * sy + z * cy, py = y * ct - pz * st, qz = y * st + pz * ct;
            itemBones[o + k] = px * itemS + (k == 3 ? itemX : 0); itemBones[o + 4 + k] = py * itemS + (k == 3 ? itemY : 0); itemBones[o + 8 + k] = qz * itemS;
        }
    }

    /** Boots, gloves and shirts drawn over the menus as solid things. Gear alone, a club alone for its shirt, or both for a whole figure in that kit. at is as for ballIcons, with how solid it is last. */
    public void itemIcons(Gear[] g, kickabout.data.Club[] c, float[] at, int n, float w, float h) {
        if (n == 0) return;
        java.util.Arrays.fill(flat, 0);
        flat[0] = 2 / w; flat[5] = 2 / h; flat[10] = -0.0005f; flat[12] = -1; flat[13] = -1; flat[14] = -0.5f; flat[15] = 1;
        gl.use(body.id); gl.blend(1); gl.depth(true, true);
        gl.m4(body.u("uVP"), flat);
        gl.u3f(body.u("uSun"), -0.42f, 0.62f, 0.66f); menuInk(body);
        gl.u4f(body.u("uShadow"), 0, 0, 0, 0);
        gl.bind(0, font.tex); gl.u1i(body.u("uTex"), 0);
        for (int i = 0; i < n; i++) {
            float x = at[i * 4], y = h - at[i * 4 + 1], r = at[i * 4 + 2], sway = U.sin(clock * 0.9f + i * 0.7f) * 0.16f;
            gl.u3f(body.u("uEye"), x, y, 900);
            gl.u1f(body.u("uFade"), at[i * 4 + 3]);
            java.util.Arrays.fill(itemBones, 0);
            itemX = x; itemY = y;
            int first, count;
            if (c[i] != null && (g[i] != null || c[i].suit)) { wholeFigure(g[i], c[i], x, y, r, i); continue; }
            if (c[i] != null) {
                itemS = r * 3.1f; itemY = y - itemS * 0.18f;
                itemLook.fill(c[i], PLAIN, 0);
                itemBone(Body.TORSO, 0, 0, 0, 0, -U.PI / 2 + sway, 0.10f);
                for (int k = -1; k <= 1; k += 2) itemBone(k < 0 ? Body.UARM_L : Body.UARM_R, 0, Body.SHOULDER_Y - 0.012f, k * (Body.SHOULDER_Z - 0.02f), k * -0.80f, -U.PI / 2 + sway, 0.10f);
                first = figure.kitFirst; count = figure.kitCount;
            } else if (g[i].kind == Gear.BOOTS) {
                itemS = r * 8.0f; itemX = x - itemS * 0.045f; itemY = y + itemS * 0.02f;
                itemLook.item(g[i]);
                itemBone(Body.PELVIS, 0, 0, 0, 0, -0.42f + sway, 0.30f);
                first = figure.bootFirst; count = figure.bootCount;
            } else {
                itemS = -r * 9.5f; itemY = y + itemS * 0.205f;
                itemLook.item(g[i]);
                itemBone(Body.PELVIS, 0, 0, 0, 0, U.PI / 2 + sway, 0.06f);
                first = figure.gloveFirst; count = figure.gloveCount;
            }
            gl.v4(body.u("uBone[0]"), 39, itemBones);
            dress(itemLook, 0);
            gl.draw(figure.mesh, first, count);
        }
        gl.u1f(body.u("uFade"), 1);
        gl.depth(false, false); gl.blend(0);
    }

    private final Animator itemAnim = new Animator();
    private final Scene itemScene = new Scene();

    /** Someone in the club's kit from head to toe: performing a celebration, or just standing there. */
    private void wholeFigure(Gear g, kickabout.data.Club c, float x, float y, float r, int slot) {
        int f = 1 + slot % 9, o = f * Scene.F;
        boolean party = g != null && g.kind == Gear.PARTY;
        float[] a = itemScene.fig;
        a[o + Scene.H] = U.PI / 2 + (party ? c.suit ? 0 : g.index == 5 ? -1.1f : g.index == 2 ? -0.5f : 0 : U.sin(clock * 0.7f) * 0.35f); a[o + Scene.STATE] = party ? kickabout.sim.Player.CELEBRATE : kickabout.sim.Player.NORMAL; a[o + Scene.T] = clock;
        itemScene.bx = 0; itemScene.by = 1; itemScene.bz = 20;
        itemAnim.partyFig = party ? f : -1; itemAnim.party = party ? g.index : 0;
        itemAnim.figure(f, itemScene, 1 / 60f, clock);
        float s = r * (party ? 0.98f : 1.08f);
        for (int b = 0; b < Body.BONES * 3; b++) {
            float at = b % 3 == 0 ? x : b % 3 == 1 ? y - r * (!party ? 0.92f : g.index == 2 ? 0.55f : g.index == 5 ? 0.98f : 0.90f) : 0;
            for (int k = 0; k < 4; k++) itemBones[b * 4 + k] = itemAnim.out[b * 4 + k] * s + (k == 3 ? at : 0);
        }
        gl.v4(body.u("uBone[0]"), 39, itemBones);
        itemLook.fill(c, c.squad.size() > 9 ? c.squad.get(9) : PLAIN, 0);
        dress(itemLook, c.suit ? 0 : itemLook.shirtNumber);
        gl.draw(figure.mesh, 0, figure.bodyCount);
        gl.draw(figure.mesh, figure.hairFirst[itemLook.hair], figure.hairCount[itemLook.hair]);
        gl.draw(figure.mesh, figure.bareFirst, figure.bareCount);
        if (c.suit) gl.draw(figure.mesh, figure.suitFirst, figure.suitCount);
        if (r > 80) gl.draw(figure.mesh, figure.fineFirst, figure.fineCount);
    }

    private static final kickabout.data.PlayerInfo PLAIN = new kickabout.data.PlayerInfo();

    private void ballAt(Scene s) {
        float dx = s.bx - lastBx, dz = s.bz - lastBz, d = U.len(dx, dz);
        if (d > 1e-5f && d < 3) {
            // Roll about the axis across the direction of travel.
            float ang = d / Pitch.BALL_R * (s.by > 0.5f ? 0.45f : 1), ax = dz / d, az = -dx / d, c = U.cos(ang), n = U.sin(ang), t = 1 - c;
            float[] r = {t * ax * ax + c, -n * az, t * ax * az, n * az, c, -n * ax, t * ax * az, n * ax, t * az * az + c};
            float[] o = new float[9];
            for (int i = 0; i < 3; i++) for (int j = 0; j < 3; j++) o[i * 3 + j] = r[i * 3] * rot[j] + r[i * 3 + 1] * rot[4 + j] + r[i * 3 + 2] * rot[8 + j];
            for (int i = 0; i < 3; i++) {
                float l = 1f / U.sqrt(o[i * 3] * o[i * 3] + o[i * 3 + 1] * o[i * 3 + 1] + o[i * 3 + 2] * o[i * 3 + 2]);
                for (int j = 0; j < 3; j++) rot[i * 4 + j] = o[i * 3 + j] * l;
            }
        }
        lastBx = s.bx; lastBy = s.by; lastBz = s.bz;
        gl.v4(ballP.u("uRot[0]"), 3, rot);
        gl.u4f(ballP.u("uAt"), s.bx, s.by, s.bz, Pitch.BALL_R * 1.12f);
    }

    /** What to point out on the pitch this frame. Figure indices, -1 for none. */
    public static final class Markers {
        public int controlled = -1, target = -1, carrier = -1;
        /** The opponent who would cut out the pass being aimed. */
        public int cutter = -1;
        /** A place to go to, or something to look at. */
        public boolean place;
        public float placeX, placeZ;
        public int placeColor;
        public int color = 0xFFFFFF;
        public float aimX, aimZ;
        public boolean aim;
        public float ballX, ballZ, ballY;
        public boolean landing;
        public float landX, landZ;
    }

    private void markers(Scene s, Markers k) {
        if (k.controlled >= 0) {
            int o = k.controlled * Scene.F;
            float x = s.fig[o], z = s.fig[o + 2];
            fx.ground(x, z, 0.78f, 0, Fx.RING, 0.55f, Fx.a(k.color, 0.95f));
            if (k.aim) {
                float a = U.atan2(k.aimZ, k.aimX);
                fx.ground(x + U.cos(a) * 1.35f, z + U.sin(a) * 1.35f, 0.42f, a, Fx.ARROW, 0, Fx.a(k.color, 0.95f));
            }
        }
        if (k.target >= 0 && k.target != k.controlled) {
            int o = k.target * Scene.F;
            fx.ground(s.fig[o], s.fig[o + 2], 0.78f, 0, Fx.RING, 0.4f, Fx.a(0x8FD3EC, 0.95f));
        }
        if (k.carrier >= 0) {
            int o = k.carrier * Scene.F;
            fx.ground(s.fig[o], s.fig[o + 2], 0.95f + 0.06f * U.sin(clock * 6), 0, Fx.RING, 0.9f, Fx.a(0xE8502F, 1));
        }
        if (k.cutter >= 0) {
            int o = k.cutter * Scene.F;
            fx.ground(s.fig[o], s.fig[o + 2], 0.85f, 0, Fx.RING, 0.75f, Fx.a(0xE8502F, 0.95f));
        }
        if (k.place) {
            float p = 1.25f + 0.16f * U.sin(clock * 5);
            fx.ground(k.placeX, k.placeZ, p, 0, Fx.RING, 0.75f, Fx.a(k.placeColor, 0.95f)); fx.ground(k.placeX, k.placeZ, p * 0.45f, 0, Fx.RING, 0.75f, Fx.a(k.placeColor, 0.8f));
        }
        if (k.landing) {
            float p = 0.75f + 0.12f * U.sin(clock * 7);
            fx.ground(k.landX, k.landZ, p, 0, Fx.RING, 0.0f, Fx.a(0xFFF1A8, 0.7f));
        }
    }

    private static final int[] RAINBOW = {0xF0637A, 0xF79A4A, 0xF6DC4A, 0x6FD08A, 0x55B4EE, 0x9A7BEA};

    private int trailColor(int i) { return trailGear.style == 1 ? RAINBOW[Math.min(5, i * 6 / 15)] : U.mix(trailGear.a, trailGear.b, Math.min(1, i / 12f)); }

    private void sprites(Scene s, float dt) {
        // A soft streak behind a fast ball.
        if (dt > 0) {
            for (int i = 15; i > 0; i--) { trail[i * 3] = trail[i * 3 - 3]; trail[i * 3 + 1] = trail[i * 3 - 2]; trail[i * 3 + 2] = trail[i * 3 - 1]; }
            trail[0] = s.bx; trail[1] = s.by; trail[2] = s.bz;
            trailN = Math.min(16, trailN + 1);
        }
        float bright = trailGear.index == 0 ? 1 : 1.9f;
        for (int i = 0; i + 1 < trailN; i++) {
            float d = U.dist(trail[i * 3], trail[i * 3 + 2], trail[i * 3 + 3], trail[i * 3 + 5]);
            if (d > 2) { trailN = i + 1; break; }
            float sp = dt > 0 ? d / Math.max(dt, 0.004f) : 0;
            float a = U.clamp((sp - 13) / 14, 0, 1) * 0.42f * (1 - i / 15f);
            if (a > 0.01f) fx.strip(trail[i * 3], trail[i * 3 + 1], trail[i * 3 + 2], trail[i * 3 + 3], trail[i * 3 + 4], trail[i * 3 + 5], 0.19f * (1 - i / 16f), Fx.a(trailColor(i), a * bright), Fx.a(trailColor(i + 1), a * 0.9f * bright));
        }
        for (int i = 0; i < dust.length; i += 5) {
            if (dust[i + 3] > 0.6f) continue;
            dust[i + 3] += dt;
            float t = dust[i + 3] / 0.6f;
            fx.sprite(this, dust[i], dust[i + 1] + t * 0.25f, dust[i + 2], dust[i + 4] * (0.4f + t), Fx.DISC, 0.0f, Fx.a(stadium.id == 2 ? 0xFFFFFF : 0xE6E2C0, 0.32f * (1 - t)));
        }
    }

    private void papers(float dt) {
        for (int i = 0; i < paper.length; i += 8) {
            if (paper[i + 6] > 5) continue;
            paper[i + 6] += dt;
            float a = paper[i + 6];
            if (a < 0) continue;
            if (paper[i + 1] > 0.05f) {
                paper[i + 4] += (-1.7f - paper[i + 4]) * Math.min(1, dt * 1.6f);
                float drag = 1 - Math.min(1, dt * 0.9f);
                paper[i + 3] *= drag; paper[i + 5] *= drag;
                paper[i] += (paper[i + 3] + U.sin(a * 3 + i) * 0.7f) * dt; paper[i + 1] = Math.max(0.05f, paper[i + 1] + paper[i + 4] * dt); paper[i + 2] += (paper[i + 5] + U.cos(a * 2.6f + i) * 0.7f) * dt;
            }
            boolean down = paper[i + 1] <= 0.05f;
            fx.flake(paper[i], paper[i + 1], paper[i + 2], 0.13f, i + (down ? 0 : a * 3), down ? U.PI / 2 : a * (5 + i % 5), Fx.a((int) paper[i + 7], U.clamp(5 - a, 0, 1)));
        }
    }

    /** Projects a world point to 0..1 screen space; returns false when behind the camera. */
    public boolean project(float x, float y, float z, float[] out) {
        float w = vp[3] * x + vp[7] * y + vp[11] * z + vp[15];
        if (w < 0.1f) return false;
        out[0] = ((vp[0] * x + vp[4] * y + vp[8] * z + vp[12]) / w) * 0.5f + 0.5f;
        out[1] = 0.5f - ((vp[1] * x + vp[5] * y + vp[9] * z + vp[13]) / w) * 0.5f;
        return true;
    }
}
