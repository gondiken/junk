package farpost.gfx;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;

import farpost.Platform;
import farpost.Rng;
import farpost.U;
import farpost.sim.Ball;
import farpost.sim.Goal;
import farpost.sim.Keeper;
import farpost.sim.Kick;
import farpost.sim.NetCloth;
import farpost.sim.Thing;

/** Draws the ground, everyone on it, the ball and the net. */
public final class World {
    /** Someone to draw: a pose already turned into bones. */
    public static final class Actor {
        final Body body = new Body();
        final Face face = new Face();
        boolean fists, portrait;
        /** The way the body is turned; 0 looks along +z. */
        public float facing() { return body.h; }
        /** A mood that goes before what the arms are saying, or -1. */
        int mood = -1;
        public Look look = new Look();
        final float[] slots = new float[Figure.SLOTS * 4];
        public boolean on;
        public float x, z; float r = 0.45f;
        /** Where every bone was a moment ago, and in the picture before. */
        final float[] was = new float[Figure.BONES * 12], prev = new float[Figure.BONES * 12];
        private Look last;
        private int lastHash;

        void colours() {
            int h = look.skin + look.hair * 7 + look.hairColor * 57 + look.boots2 * 31 + look.shirt * 3 + look.trim * 5 + look.shorts * 11 + look.socks * 13 + look.boots * 17 + look.gloves * 19 + look.gloves2 * 23 + look.pattern * 101 + look.shirt2 * 29;
            if (look == last && h == lastHash) return;
            last = look; lastHash = h; look.slots(slots);
        }

        /** How far loose cloth hangs behind the body, and how fast it is catching up; where the hips were and how fast they went. */
        final float[] sway = new float[3]; private final float[] swayV = new float[3], hipAt = new float[3], hipV = new float[3];
        private void cloth(boolean snap, float dt) {
            float[] m = body.pose.out; float y = Figure.PELVIS_Y;
            for (int i = 0; i < 3; i++) {
                float at = m[i * 4 + 1] * y + m[i * 4 + 3];
                if (snap) { sway[i] = swayV[i] = hipV[i] = 0; hipAt[i] = at; continue; }
                if (dt < 1e-4f) continue;
                float w = U.clamp((at - hipAt[i]) / dt, -9, 9), left = Math.min(dt, 0.05f); swayV[i] -= (w - hipV[i]) * 0.35f; hipV[i] = w; hipAt[i] = at;
                while (left > 0) { float s = Math.min(left, 0.008f); swayV[i] -= (sway[i] * 150 + swayV[i] * 13 + w * 1.5f) * s; sway[i] += swayV[i] * s; left -= s; }
                sway[i] = U.clamp(sway[i], -0.042f, 0.042f);
            }
        }

        /** From the pose wanted to bones, standing at the body's own root. */
        void finish(boolean snap, float dt) {
            body.finish(snap, dt); cloth(snap, dt);
            float lag = snap ? 1 : U.ease(13, dt);
            for (int i = 0; i < was.length; i++) was[i] += (body.pose.out[i] - was[i]) * lag;
            if (snap) System.arraycopy(was, 0, prev, 0, was.length);
            float[] v = body.pose.v, w = body.want;
            if (body.free >= 0) fists = body.act == Acts.PUMP || body.act == Acts.HOP || body.act == Acts.ROAR || body.act == Acts.THROW; else if (!portrait) fists = false;
            face.mood = mood >= 0 ? mood : body.free < 0 ? Face.CALM : body.playing >= 0 && Clip.all[body.playing].kind == Clip.CHEER ? (body.playT % 2.4f < 1.3f ? Face.SHOUT : Face.GLAD) : body.playing >= 0 && Clip.all[body.playing].kind == Clip.SULK ? (body.playT < 1.2f ? Face.CROSS : Face.SAD) : Acts.mood(body.act, body.actT);
            // Eyes get there before the head does, and wander when nothing is going on.
            float idle = 0.35f * Acts.drift(body.lookT += dt, body.seed, 34, 1.9f);
            face.lookX = (w[Pose.HYAW] + w[Pose.CYAW] - v[Pose.HYAW] - v[Pose.CYAW]) * 3 + idle; face.lookY = -(w[Pose.HPITCH] - v[Pose.HPITCH]) * 3;
            face.step(dt, body.seed + look.number, snap);
 float c = U.cos(body.h), s = U.sin(body.h);
            x = body.x + v[Pose.PX] * c + v[Pose.PZ] * s; z = body.z - v[Pose.PX] * s + v[Pose.PZ] * c;
        }
        /** Fifteen joints, three numbers each: see Pose.joints. For tests. */
        public void joints(float[] o) { body.pose.joints(o); }
    }

    private static final float FINE = 3.6f;
    public static final int SHADOW = 2048, WALL = 6;
    private final Gl gl;
    final Font font;
    private final Prog sky, world, body, grass, ballP, fxP, netP, powderP, finalP, shWorld, shBody, shBall;
    /** Loose pigment in the air and on the ground. */
    public final Powder powder;
    /** What the ground is made of. */
    public Tone tone = Tone.ALL[0];
    /** The picture everything is drawn into before its edges crumble, and how fine it is. */
    private int[] pic; public float fine = 1;
    private final Figure figure = new Figure();
    private final Fx fx;
    /** Grain, shared with the interface. */
    public final int noise;
    private int alone;
    private final int[] shadow, screenQuad, ground, ballMesh, frame, netMesh, unitBox, ring, dummy;
    private int[] near, far;
    public Place place;
    public final Camera cam = new Camera();
    /** Only the goal under an open sky, for the icon. */
    public boolean skyOnly;
    public final float[] view = new float[16], proj = new float[16], vp = new float[16];
    private final float[] shV = new float[16], shP = new float[16], shVP = new float[16], one = M4.id(), model = M4.id();
    public float cheer;
    private float clock;

    public final Actor kicker = new Actor(), keeper = new Actor();
    public final Actor[] wall = new Actor[WALL];
    public boolean showBall = true, showNet = true;
    /** Ball design. */
    public int ballStyle, ballA = 0xFBF8F0, ballB = 0x1F2A44, ballC = 0xF0A53A;
    /** Colours for rings and targets. */
    public int accent = 0xF0A53A, trail = 0xFFC21E, trail2 = 0xFF8A1E;
    private final float[] rot = {1, 0, 0, 0, 0, 1, 0, 0, 0, 0, 1, 0};
    private final float[] spots = new float[32];
    private final float[] tr = new float[72 * 3];
    private int trn;
    private float trailFade;
    private final float[] drift = new float[70 * 4];
    private final Rng rng = new Rng(4);
    private final ByteBuffer netB = ByteBuffer.allocateDirect(NetCloth.N * 20).order(ByteOrder.nativeOrder());

    public World(Gl gl, Font font, Platform files) {
        this.gl = gl; this.font = font;
        sky = new Prog(gl, Shaders.SKY_V, Shaders.SKY_F);
        world = new Prog(gl, Shaders.WORLD_V, Shaders.WORLD_F);
        body = new Prog(gl, Shaders.BODY_V, Shaders.BODY_F);
        grass = new Prog(gl, Shaders.GRASS_V, Shaders.GRASS_F);
        ballP = new Prog(gl, Shaders.BALL_V, Shaders.BALL_F);
        fxP = new Prog(gl, Shaders.FX_V, Shaders.FX_F);
        netP = new Prog(gl, Shaders.NET_V, Shaders.NET_F);
        powderP = new Prog(gl, Shaders.POWDER_V, Shaders.POWDER_F);
        finalP = new Prog(gl, Shaders.SKY_V, Shaders.FINAL_F);
        shWorld = new Prog(gl, Shaders.WORLD_V, Shaders.SHADOW_CUT_F);
        shBody = new Prog(gl, Shaders.BODY_V, Shaders.SHADOW_F);
        shBall = new Prog(gl, Shaders.BALL_V, Shaders.SHADOW_F);
        figure.build(gl, files); Clip.load(files);
        fx = new Fx(gl);
        noise = noiseTexture();
        powder = new Powder(gl);
        shadow = gl.shadowMap(SHADOW);
        Mesher m = new Mesher();
        m.quad(-1, -1, 0, 1, -1, 0, 1, 1, 0, -1, 1, 0, 0, 0);
        screenQuad = m.build(gl);
        m = new Mesher();
        for (int i = 0; i < 8; i++) for (int j = 0; j < 8; j++) m.quad(-70 + i * 17.5f, 0, -31 + (j + 1) * 12.5f, -52.5f + i * 17.5f, 0, -31 + (j + 1) * 12.5f, -52.5f + i * 17.5f, 0, -31 + j * 12.5f, -70 + i * 17.5f, 0, -31 + j * 12.5f, 0, 0);
        ground = m.build(gl);
        m = new Mesher();
        float[] rings = new float[34];
        for (int i = 0; i < 17; i++) { float a = -U.PI / 2 + U.PI * i / 16; rings[i * 2] = U.sin(a); rings[i * 2 + 1] = Math.max(0, U.cos(a)); }
        m.lathe(0, 0, 0, 28, 0xFFFFFF, 0xFFFFFF, rings);
        ballMesh = m.build(gl);
        frame = frameMesh();
        netMesh = netMesh();
        catchMesh = catchMesh();
        unitBox = boxMesh();
        ring = torus(0xF0A53A);
        dummy = dummyMesh();
        for (int i = 0; i < WALL; i++) wall[i] = new Actor();
        for (int i = 0; i < drift.length; i += 4) { drift[i] = rng.range(-7, 7); drift[i + 1] = rng.range(0, 6); drift[i + 2] = rng.range(-10, 10); drift[i + 3] = rng.range(0, 9); }
    }

    // ------------------------------------------------------------------ shapes made once

    private int noiseTexture() {
        int n = 256;
        ByteBuffer b = ByteBuffer.allocateDirect(n * n * 4);
        float[][] ch = new float[3][n * n];
        Rng r = new Rng(77);
        for (int c = 0; c < 3; c++) for (int oct = 0; oct < 5; oct++) {
            int g = 6 << oct;
            float[] v = new float[g * g];
            for (int i = 0; i < v.length; i++) v[i] = r.f();
            float w = c == 0 ? 0.55f / (1 + oct * 0.9f) : 0.18f + oct * 0.06f;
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
        // The grains themselves: random specks, a little rounded.
        float[] raw = new float[n * n], fine = new float[n * n];
        for (int i = 0; i < raw.length; i++) raw[i] = r.f() + r.f() + r.f() - 1.5f;
        for (int y = 0; y < n; y++) for (int x = 0; x < n; x++) { float v = 0; for (int j = -1; j < 2; j++) for (int i = -1; i < 2; i++) v += raw[(y + j + n) % n * n + (x + i + n) % n] * (i == 0 ? 1 : 0.42f) * (j == 0 ? 1 : 0.42f); fine[y * n + x] = v * 1.75f; }
        for (int i = 0; i < n * n; i++) b.put((byte) (ch[0][i] * 255)).put((byte) (ch[1][i] * 255)).put((byte) (ch[2][i] * 255)).put((byte) U.clamp(127 + fine[i] * 46, 0, 255));
        b.flip();
        return gl.texture(n, n, 4, b, true, true);
    }

    private int[] frameMesh() {
        Mesher m = new Mesher();
        float w = Goal.HW + Goal.POST, h = Goal.H + Goal.POST, r = Goal.POST;
        int c = 0xFBFBF8;
        for (int s = -1; s <= 1; s += 2) {
            m.pole(s * w, 0, 0, s * w, h, 0, r, 16, c); m.blob(s * w, h, 0, r, 1, 12, c, c);
            m.pole(s * w, h, 0, s * w, h, -Goal.ROOF, 0.03f, 8, 0xD5DAE0); m.pole(s * w, h, -Goal.ROOF, s * w, 0, -Goal.DEPTH, 0.03f, 8, 0xD5DAE0); m.pole(s * w, 0.03f, 0, s * w, 0.03f, -Goal.DEPTH, 0.03f, 8, 0xD5DAE0);
        }
        m.pole(-w, h, 0, w, h, 0, r, 16, c);
        m.pole(-w, 0.03f, -Goal.DEPTH, w, 0.03f, -Goal.DEPTH, 0.03f, 8, 0xD5DAE0);
        m.pole(-w, h, -Goal.ROOF, w, h, -Goal.ROOF, 0.014f, 6, 0xD5DAE0);
        for (int s = -1; s <= 1; s += 2) { m.pole(s * 27, 0, 0, s * 27, 1.5f, 0, 0.03f, 6, 0xF6E9C8); m.kind = Place.LEAF; m.quad(s * 27, 1.1f, 0, s * 27 + 0.5f, 1.15f, 0, s * 27 + 0.5f, 1.45f, 0, s * 27, 1.5f, 0, 0xF0A53A, 0xF0A53A); m.kind = Place.PLAIN; }
        return m.build(gl);
    }

    private int[] netMesh() {
        ByteBuffer ib = ByteBuffer.allocateDirect(NetCloth.N * 24 * 4).order(ByteOrder.nativeOrder());
        int n = 0;
        for (int j = 0; j + 1 < NetCloth.CY; j++) for (int i = 0; i + 1 < NetCloth.CX; i++) { int a = j * NetCloth.CX + i, b = a + NetCloth.CX; ib.putInt(a).putInt(b).putInt(a + 1).putInt(b).putInt(b + 1).putInt(a + 1); n += 6; }
        for (int s = 0; s < 2; s++) for (int j = 0; j + 1 < NetCloth.SY; j++) for (int i = 0; i + 1 < NetCloth.SX; i++) { int a = NetCloth.side(s, i, j), b = a + NetCloth.SX; ib.putInt(a).putInt(b).putInt(a + 1).putInt(b).putInt(b + 1).putInt(a + 1); n += 6; }
        ib.flip();
        int[] m = gl.mesh(20, new int[][]{{3, 0, 0}, {2, 0, 12}});
        gl.upload(m, null, NetCloth.N * 20, ib, n * 4, true);
        return new int[]{m[0], m[1], m[2], n};
    }

    private static final int KX = 45, KY = 10;
    private final ByteBuffer catchB = ByteBuffer.allocateDirect(KX * KY * 20).order(ByteOrder.nativeOrder());
    private int[] catchMesh;
    private float sag, sagX, sagY;
    private boolean hung;

    private int[] catchMesh() {
        ByteBuffer ib = ByteBuffer.allocateDirect(KX * KY * 24).order(ByteOrder.nativeOrder());
        int n = 0;
        for (int j = 0; j + 1 < KY; j++) for (int i = 0; i + 1 < KX; i++) { int a = j * KX + i, b = a + KX; ib.putInt(a).putInt(b).putInt(a + 1).putInt(b).putInt(b + 1).putInt(a + 1); n += 6; }
        ib.flip();
        int[] m = gl.mesh(20, new int[][]{{3, 0, 0}, {2, 0, 12}});
        gl.upload(m, null, KX * KY * 20, ib, n * 4, true);
        return new int[]{m[0], m[1], m[2], n};
    }
    private void fillCatch() {
        catchB.clear();
        for (int j = 0; j < KY; j++) for (int i = 0; i < KX; i++) {
            float x = (i / (KX - 1f) * 2 - 1) * 22, v = j / (KY - 1f), y = 0.9f + (Goal.CATCH_H - 0.9f) * v, d = (x - sagX) * (x - sagX) + (y - sagY) * (y - sagY);
            float slack = U.sin(v * U.PI), near = Math.abs(((x + 27.5f) % 11) - 5.5f) / 5.5f;
            catchB.putFloat(x).putFloat(y - 0.22f * (1 - near * near) * v).putFloat(Goal.CATCH_Z - 0.18f * slack - sag * (float) Math.exp(-d / 1.6f)).putFloat(x * 0.46f).putFloat(y * 0.46f);
        }
        catchB.flip();
    }

    private void fillNet(NetCloth c) {
        netB.clear();
        for (int j = 0; j < NetCloth.CY; j++) for (int i = 0; i < NetCloth.CX; i++) {
            float v = j < NetCloth.ROOF_ROWS ? Goal.ROOF * j / (NetCloth.ROOF_ROWS - 1f) : Goal.ROOF + 2.7f * (j - NetCloth.ROOF_ROWS + 1f) / (NetCloth.CY - NetCloth.ROOF_ROWS);
            netPoint(c, j * NetCloth.CX + i, 2 * Goal.HW * i / (NetCloth.CX - 1f), v);
        }
        for (int s = 0; s < 2; s++) for (int j = 0; j < NetCloth.SY; j++) for (int i = 0; i < NetCloth.SX; i++) netPoint(c, NetCloth.side(s, i, j), 1.45f * i / (NetCloth.SX - 1f), Goal.H * j / (NetCloth.SY - 1f));
        netB.flip();
    }

    private void netPoint(NetCloth c, int n, float u, float v) { netB.putFloat(c.p[n * 3]).putFloat(c.p[n * 3 + 1]).putFloat(c.p[n * 3 + 2]).putFloat(u).putFloat(v); }

    private int[] torus(int col) {
        Mesher m = new Mesher();
        int a = 40, b = 10;
        float t = 0.05f;
        for (int i = 0; i <= a; i++) for (int k = 0; k <= b; k++) {
            float u = i * U.TAU / a, v = k * U.TAU / b, c = U.cos(u), s = U.sin(u);
            m.vert(c * (1 + t * U.cos(v)), s * (1 + t * U.cos(v)), t * U.sin(v), c * U.cos(v), s * U.cos(v), U.sin(v), (i / 5 & 1) == 0 ? col : 0xFBF6EA);
        }
        for (int i = 0; i < a; i++) for (int k = 0; k < b; k++) { int p = i * (b + 1) + k, q = p + b + 1; m.tri(p, q, p + 1); m.tri(q, q + 1, p + 1); }
        return m.build(gl);
    }

    /** A panelled board: a darker rim, a pale panel and two bands, so a plain obstacle does not look like a hole. */
    private int[] boxMesh() {
        Mesher m = new Mesher();
        m.box(-1, -1, -1, 1, 1, 1, 0xB4B4B4, 0xC8C8C8);
        for (int s = -1; s <= 1; s += 2) for (int i = 0; i < 3; i++) {
            float x0 = -0.93f, x1 = 0.93f, y0 = i == 0 ? -0.90f : i == 1 ? -0.55f : 0.35f, y1 = i == 0 ? 0.90f : i == 1 ? -0.35f : 0.55f, z = s * (i == 0 ? 1.01f : 1.03f);
            int c = i == 0 ? 0xF4F4F4 : 0xD6D6D6;
            if (s > 0) m.quad(x0, y0, z, x1, y0, z, x1, y1, z, x0, y1, z, c, c); else m.quad(x1, y0, z, x0, y0, z, x0, y1, z, x1, y1, z, c, c);
        }
        return m.build(gl);
    }

    private int[] dummyMesh() {
        // A practice mannequin: flat, rounded, on a sprung foot.
        Mesher m = new Mesher();
        m.lathe(0, 0, 0, 16, 0x2B3348, 0x3C4662, 0, 0.26f, 0.06f, 0.26f, 0.09f, 0.10f, 0.2f, 0.05f, 0.34f, 0.05f);
        float[][] p = {{0.30f, 0.10f}, {0.34f, 0.17f}, {0.80f, 0.20f}, {1.20f, 0.245f}, {1.38f, 0.235f}, {1.46f, 0.10f}, {1.50f, 0.075f}, {1.56f, 0.115f}, {1.68f, 0.12f}, {1.77f, 0.07f}, {1.79f, 0}};
        for (int i = 0; i + 1 < p.length; i++) {
            float y0 = p[i][0], y1 = p[i + 1][0], w0 = p[i][1], w1 = p[i + 1][1], d = 0.055f;
            int c = (y0 > 0.95f && y0 < 1.3f) ? 0xFBF6EA : 0xE4683F;
            m.quad(-w0, y0, d, w0, y0, d, w1, y1, d, -w1, y1, d, c, c); m.quad(w0, y0, -d, -w0, y0, -d, -w1, y1, -d, w1, y1, -d, c, c);
            m.quad(w0, y0, d, w0, y0, -d, w1, y1, -d, w1, y1, d, 0xB94E2E, 0xB94E2E); m.quad(-w0, y0, -d, -w0, y0, d, -w1, y1, d, -w1, y1, -d, 0xB94E2E, 0xB94E2E);
        }
        return m.build(gl);
    }

    public void visit(int id) {
        if (place != null && place.id == id) return;
        if (near != null) { gl.upload(near, null, -1, null, -1, false); gl.upload(far, null, -1, null, -1, false); }
        place = new Place(id, figure.crowd); tone = Tone.ALL[id]; trail = tone.dark ? 0xFFC21E : 0xFF7A14; trail2 = tone.dark ? 0xFF8A1E : 0xFFC21E;
        powder.clear(true);
        near = place.near.build(gl); far = place.far.build(gl);
        cheer = 0;
    }
    public int triangles() { return (near[3] + far[3]) / 3; }

    // ------------------------------------------------------------------ posing

    /** Everyone in a kick. right: the kicker's stronger foot. */
    public void pose(Kick k, boolean computerKicks, boolean right, float dt, boolean snap) {
        kicker.portrait = false;
        if (snap) { kicker.body.reset(); keeper.body.reset(); for (Actor a : wall) a.body.reset(); }
        poseKicker(k, right, dt, snap);
        keeper.on = k.hasKeeper;
        if (k.hasKeeper) poseKeeper(k, dt, snap);
        for (int i = 0; i < WALL; i++) { wall[i].on = i < k.wallX.length; if (wall[i].on) poseWall(k, i, dt, snap); }
    }

    /** No two kicks end alike, but the same kick always ends the same way. */
    private static int fate(Kick k, int who) { return Math.abs(Float.floatToIntBits(k.bx * 31.7f + k.ball.x * 0f + (k.strike == null ? 0 : k.strike.aimX * 7.3f + k.strike.aimY * 3.1f + k.strike.speed)) / 8191 + who * 7919) % 9973; }

    private void poseKicker(Kick k, boolean right, float dt, boolean snap) {
        Body d = kicker.body; float[] g = d.want; Ball b = k.ball;
        // The kicker's frame: origin at the ball, facing where the ball is meant to go.
        float dir = U.atan2(-k.bx, k.bz) * 0.8f;
        if (k.strike != null) dir = U.lerp(dir, k.strike.yaw, 0.6f);
        facing = snap ? dir : facing + (dir - facing) * U.ease(9, dt);
        boolean over = k.phase == Kick.OVER;
        kicker.mood = d.free >= 0 ? over ? -1 : Face.KEEN : k.phase == Kick.FLIGHT || k.phase == Kick.RUN ? Face.STRAIN : Face.KEEN;
        if (d.free < 0) {
            d.x = k.bx; d.z = k.bz; d.h = U.PI - facing; d.loose = 0.55f; d.slack = 0.5f; d.down[0] = d.down[1] = false;
            Clip c = Clip.all[Clip.pick(Clip.KICK, Math.abs(Float.floatToIntBits(k.bx * 3.7f + k.bz)) / 8191)];
            if (k.phase <= Kick.RUN) {
                // Standing until the run begins, and again if the finger takes its time.
                float left = k.runUp() - k.gone; boolean waits = k.phase == Kick.WAIT || k.strike == null && (waiting ? k.pace < 0.25f : k.pace < 0.6f && k.gone > 0.5f);
                if (waits != waiting) { waiting = waits; d.join(); }
                if (waits) { Moves.await(g, c, left, k.runUp(), clock, 5); d.down[0] = d.down[1] = true; d.slack = 0.14f; d.stepTime = 0.24f; d.loose = 1; }
                else Moves.runUp(g, c, left, k.runUp());
            } else { waiting = false; Moves.swing(g, c, k.since); }
            if (!right) Pose.mirror(g);
            if (k.phase >= Kick.FLIGHT) Moves.watch(g, k.bx, k.bz, d.h, b.x, b.y, b.z, U.smooth(0.12f, 0.5f, k.since));
            if (k.phase >= Kick.FLIGHT && k.since > 0.85f) { d.finish(snap, dt); d.roam(fate(k, 0)); }
            else { kicker.finish(snap, dt); return; }
        }
        // After the kick: a few steps on to see where it goes, then whatever it deserves.
        d.loose = 1;
        float away = U.PI - facing, sx = U.sin(away), sz = U.cos(away), t = over ? k.t : -1, side = d.seed % 2 == 0 ? 1 : -1;
        if (t < 0.18f) d.roam(k.bx + sx * 2.2f + sz * 0.8f, k.bz + sz * 2.2f, 1.1f, clock, dt);
        else if (k.result == Kick.GOAL) joy(d, k.bx, k.bz, away, side, t - 0.18f, dt, d.seed % 4);
        else {
            t -= 0.18f;
            boolean near = k.result == Kick.SAVED || k.result == Kick.FRAME;
            int how = (near ? 0 : 1) + d.seed / 5 % 3; boolean busy = false;
            if (t > (how == 0 ? 1.3f : how == 1 ? 0.9f : 0.5f)) busy = d.once(1, Clip.pick(Clip.SULK, how == 0 ? 1 : how == 1 ? 0 : 2), how == 0 ? 0.6f : 0.2f, 1);
            if (!busy) d.act(d.played > 0 ? Acts.HANG : t < 0.12f ? Acts.NONE : how == 0 ? Acts.HEAD : how == 1 ? Acts.THROW : Acts.HANG);
            // Turning away and walking it off.
            if (d.played > 0) d.roam(k.bx + sz * side * 5 - sx * 4, k.bz - sx * side * 5 - sz * 4, 0.95f, clock, dt); else d.roam(b.x, b.z, 0, clock, dt);
        }
        if (!(over && k.t > 1.4f)) Moves.watch(d.want, d.x, d.z, d.h, b.x, b.y, b.z, 0.9f);
        if (d.act == Acts.HOP && d.playing < 0) d.down[0] = d.down[1] = false;
        kicker.finish(snap, dt);
    }

    /** Four ways to be glad. away: the way the kick went; side: which way to run. */
    private void joy(Body d, float ox, float oz, float away, float side, float t, float dt, int how) {
        float sx = U.sin(away), sz = U.cos(away), rx = sz * side, rz = -sx * side;
        switch (how) {
            case 0:
                // Off towards the corner, arms out, a leap, and it all comes out.
                if (t < 1.7f) { d.act(t < 0.25f ? Acts.ROAR : Acts.WIDE); d.roam(ox + rx * 9 - sx * 1.5f, oz + rz * 9 - sz * 1.5f, 4.4f, clock, dt); return; }
                if (d.once(1, Clip.JUMP, 0.45f, 1.15f)) d.act(Acts.UP); else d.once(2, Clip.pick(Clip.CHEER, 1), 0, 1);
                break;
            case 1:
                // Round towards the people behind, and down on the knees.
                if (t < 1.75f) { d.act(t < 0.3f ? Acts.PUMP : Acts.WIDE); d.roam(ox + rx * 7 - sx * 5, oz + rz * 7 - sz * 5, 4.4f, clock, dt); return; }
                if (t < 4.6f) { d.slide(); d.act(t < 2.9f ? Acts.WIDE : t < 3.6f ? Acts.PUMP : Acts.UP); d.roam(0, 0, 0, clock, dt); return; }
                d.rise(); if (t > 5.2f) d.once(1, Clip.pick(Clip.CHEER, 2), 0, 1);
                break;
            case 2:
                // Turns round on the spot and lets it out.
                if (t < 0.7f) { d.act(Acts.PUMP); d.roam(ox - sx * 9 + rx * 4, oz - sz * 9 + rz * 4, 0, clock, dt); return; }
                if (!d.once(1, Clip.pick(Clip.CHEER, 1), 0, 1)) d.once(2, Clip.pick(Clip.CHEER, 5), 0, 1);
                break;
            default:
                // An aeroplane, then a leap.
                if (t < 0.5f) { d.act(Acts.WIDE); d.roam(ox + rx * 6 + sx * 3, oz + rz * 6 + sz * 3, 2.5f, clock, dt); return; }
                if (!d.once(1, Clip.pick(Clip.CHEER, 7), 0, 1.1f)) d.once(2, Clip.pick(Clip.CHEER, 6), 0, 1);
        }
        // Then a walk back, with thanks to everyone.
        if (d.playing < 0) { if (d.act != Acts.WAVE && d.act != Acts.CLAP) d.act(Acts.WAVE); else if (d.act == Acts.WAVE && d.actT > 2.2f) d.act(Acts.CLAP); }
        d.roam(ox - sx * 8 - rx * 2, oz - sz * 8 - rz * 2, 1.2f, clock, dt);
    }

    private void poseKeeper(Kick k, float dt, boolean snap) {
        Keeper q = k.keeper; Body d = keeper.body; float[] g = d.want; Ball b = k.ball;
        keeper.mood = d.free >= 0 && (k.phase == Kick.OVER) && d.playing < 0 ? -1 : k.result == Kick.GOAL ? Face.CROSS : q.state == Keeper.DIVE ? k.result == Kick.SAVED && k.t > 0.5f ? Face.GLAD : Face.STRAIN : Face.KEEN;
        boolean over = k.phase == Kick.OVER;
        float idle = over ? k.t : 0;
        boolean dived = q.state == Keeper.DIVE && !q.standing;
        if (d.free < 0) {
            d.x = q.x; d.z = Keeper.Z - 0.12f; d.h = 0; d.slack = 0.10f; d.stepTime = 0.17f; d.down[0] = d.down[1] = true; d.loose = 0.8f;
            if (q.state == Keeper.READY) {
                was = -1;
                boolean soon = k.phase >= Kick.RUN;
                crouch += ((soon ? 1 : 0.35f + 0.35f * U.smooth(-0.3f, 0.4f, Acts.drift(clock, 3, 31, 0.5f))) - crouch) * (snap ? 1 : U.ease(soon ? 7 : 1.6f, dt));
                Moves.keeperReady(g, clock, crouch, q.drift, k.phase >= Kick.FLIGHT ? k.since : -1, 3);
                if (k.phase >= Kick.FLIGHT && k.since < 0.22f) d.down[0] = d.down[1] = false;
            } else {
                // A new idea of where to go is run into, not jumped to.
                if (was != q.plans || wasOn != q.standing) { was = q.plans; wasOn = q.standing; d.join(); }
                if (q.standing) { Moves.keeperStop(g, q, clock, 3); d.stepTime = 0.13f; d.loose = 0.5f; if (q.y > Keeper.HIPS + 0.18f) d.down[0] = d.down[1] = false; }
                else { Moves.keeperDive(g, q, clock, 3); d.loose = 0; d.down[0] = d.down[1] = false; }
            }
            if (k.phase >= Kick.FLIGHT) Moves.watch(g, q.x, Keeper.Z, 0, b.x, b.y, q.holding ? 5 : b.z, q.holding ? 0.4f : U.smooth(0, 0.2f, k.since) * (dived ? 0.5f : 1));
            boolean done = !dived && !q.holding && k.phase >= Kick.FLIGHT && b.z < -0.6f || over && (dived ? q.t > q.land + (q.holding ? 0.75f : k.result == Kick.GOAL ? 0.60f : 0.30f) : idle > (q.state == Keeper.DIVE ? 0.45f : 0.30f));
            keeper.finish(snap, dt);
            if (!done) return;
            d.roam(fate(k, 1)); d.carrying = q.holding; roamed = 0;
            if (dived) {
                // Rolls on to the front, hands under the shoulders, and up: a recording, laid the way the body lies.
                float way = Math.signum(q.tx - q.startX + 1e-5f); float[] j = new float[45]; keeper.joints(j);
                d.h = way * U.PI / 2; d.x = j[0] - way * 0.24f; d.z = j[2]; d.play(Clip.RISE, q.holding ? 1.15f : 0.55f, k.result == Kick.GOAL ? 1.15f : 1.6f);
            }
            return;
        }
        roamed += dt; d.loose = 1; float t = roamed - (dived ? (k.result == Kick.GOAL ? 2.0f : 1.4f) : 0), side = Math.signum(b.x - q.x + 0.01f);
        if (d.playing >= 0) { d.act(Acts.NONE); d.roam(0, 9, 0, clock, dt); }
        else if (d.carrying) { d.act(Acts.NONE); d.roam(d.x * 0.6f, 5, t < 0.6f ? 0 : 1.2f, clock, dt); }
        else if (!over) { roamed = 0; d.act(Acts.NONE); d.roam(b.x, b.z, 0, clock, dt); }
        else if (k.result == Kick.GOAL) {
            int how = d.seed % 3;
            d.act(t < 0.15f ? Acts.NONE : how == 0 ? (t < 1.1f ? Acts.THROW : Acts.HIPS) : how == 1 ? (t < 2.0f ? Acts.HEAD : Acts.HANG) : Acts.HIPS);
            if (t > 1.3f && how != 2) d.once(dived ? 2 : 1, Clip.pick(Clip.SULK, how), 0.4f, 1.1f);
            // Looks at it lying there, then goes to fetch it.
            if (t < 1.6f) d.roam(b.x, b.z, 0, clock, dt); else d.roam(U.clamp(b.x, -3, 3), Math.max(-1.2f, b.z + 0.5f), 1.0f, clock, dt);
        } else if (k.result == Kick.SAVED) { d.act(t < 0.1f ? Acts.NONE : t < 1.1f ? (d.seed % 2 == 0 ? Acts.PUMP : Acts.ROAR) : Acts.CLAP); if (t > 1.1f) d.once(dived ? 2 : 1, Clip.pick(Clip.CHEER, d.seed % 2 == 0 ? 6 : 5), 0, 1); d.roam(side, 9, t < 2 ? 0 : 0.9f, clock, dt); }
        else { d.act(t < 0.3f ? Acts.NONE : t < 1.9f && k.result != Kick.BLOCKED ? Acts.SHRUG : Acts.CLAP); d.roam(t < 0.9f ? b.x : 0, t < 0.9f ? b.z : 9, 0, clock, dt); }
        if (d.playing < 0 && t < 1.5f) Moves.watch(d.want, d.x, d.z, d.h, b.x, b.y, b.z, 0.8f);
        keeper.finish(snap, dt);
    }
    private float crouch, was, roamed; private boolean wasOn;
    private final float[] heldAt = new float[3];

    private void poseWall(Kick k, int i, float dt, boolean snap) {
        Body d = wall[i].body; Ball b = k.ball; boolean over = k.phase == Kick.OVER, flying = k.phase >= Kick.FLIGHT;
        d.pose.size = 0.95f + 0.10f * ((i * 37 + wall[i].look.number * 13) % 11) / 10f;
        wall[i].mood = d.free >= 0 ? -1 : flying ? Face.STRAIN : k.phase >= Kick.RUN ? i % 2 == 0 ? Face.STRAIN : Face.SHOCK : Face.KEEN;
        float air = U.sqrt(8 * k.wallJump / Ball.G), up = k.up(i), go = Kick.leaves(i), j = k.since - go, lands = k.wallJumps ? air : 0;
        if (d.free < 0) {
            float load = !k.wallJumps || !flying ? 0 : j < 0 ? U.smooth(-go, -0.03f, j) : j > air ? U.smooth(0, 0.07f, j - air) * U.smooth(0.42f, 0.10f, j - air) : U.smooth(0.09f, 0, j);
            brace += ((k.phase >= Kick.RUN ? 1 : 0) - brace) * (snap ? 1 : U.ease(5, dt) / Math.max(1, k.wallX.length));
            d.x = k.wallX[i]; d.z = k.wallZ[i]; d.h = U.atan2(k.bx - k.wallX[i], k.bz - k.wallZ[i]); d.slack = 0.10f; d.down[0] = d.down[1] = up <= 0; d.loose = up > 0 || load > 0 ? 0.5f : 1;
            Acts.wall(d.want, up, load, brace, clock, i);
            boolean past = flying && b.z < k.wallZ[i];
            if (flying) Moves.watch(d.want, d.x, d.z, d.h, b.x, b.y, b.z, past ? 1 : 0.7f); else Moves.watch(d.want, d.x, d.z, d.h, kicker.x, 1.5f, kicker.z, 0.5f);
            wall[i].finish(snap, dt);
            if (flying && j > lands + 0.20f + 0.09f * (i * 5 % 4) && (past || over)) d.roam(fate(k, i + 2));
            return;
        }
        d.loose = 1;
        float t = over ? k.t - 0.25f - 0.17f * (i * 3 % 5) : -1, side = i * 2 < k.wallX.length ? -1 : 1;
        // Round to see where it went; then each to their own.
        if (t < 0) { d.act(Acts.NONE); d.roam(b.x, b.z, 0, clock, dt); }
        else if (k.result == Kick.GOAL) {
            int how = (d.seed + i * 2) % 5;
            float leave = how == 4 ? 2.8f : 0.7f + 0.35f * how; boolean busy = how < 4 && t > leave && d.once(1, Clip.pick(Clip.SULK, 1 + how % 2), 0.1f * i, 1);
            if (!busy) d.act(how == 0 ? (t < 2.2f ? Acts.HEAD : Acts.HANG) : how == 1 ? (t < 1.0f ? Acts.THROW : Acts.HIPS) : how == 2 ? Acts.HIPS : how == 3 ? Acts.HANG : t < 2.6f ? Acts.BENT : Acts.HANG);
            if (t < leave) d.roam(b.x, b.z, 0, clock, dt); else d.roam(k.wallX[i] + side * (3 + i), k.wallZ[i] + (how % 2 == 0 ? 6 : -3), 0.9f, clock, dt);
        } else if (k.result == Kick.SAVED || k.result == Kick.BLOCKED) {
            int how = (d.seed + i) % 3;
            d.act(how == 0 ? Acts.CLAP : how == 1 ? (t < 0.8f ? Acts.PUMP : Acts.NONE) : Acts.NONE); if (how == 1 && t > 0.8f) d.once(1, Clip.pick(Clip.CHEER, i % 2 == 0 ? 5 : 0), 0, 1);
            if (k.result == Kick.SAVED && how != 1) d.roam(keeper.x + side * 1.4f, 2.6f + 0.6f * i, t < 0.3f ? 0 : how == 2 ? 2.6f : 1.5f, clock, dt); else d.roam(b.x, b.z, 0, clock, dt);
        } else {
            d.act((d.seed + i) % 3 == 0 ? Acts.CLAP : (d.seed + i) % 3 == 1 ? Acts.HIPS : Acts.NONE);
            if (t < 1.0f) d.roam(b.x, b.z, 0, clock, dt); else d.roam(k.wallX[i] + side * (2 + i), k.wallZ[i] + 3 * side, i % 2 == 0 ? 1.1f : 0, clock, dt);
        }
        if (!(over && k.t > 1.8f)) Moves.watch(d.want, d.x, d.z, d.h, b.x, b.y, b.z, 0.9f);
        wall[i].finish(snap, dt);
    }
    private boolean waiting = true;
    private float facing, brace; private boolean carried;

    /** One person at ease for the menus; mood 1 is glad, 2 keeps goal. */
    public void portrait(Actor a, float x, float z, float heading, float dt, int mood, Ball ball) {
        boolean first = !a.on || a.body.free >= 0; a.on = true;
        Body d = a.body; d.free = -1; d.x = x; d.z = z; d.h = heading; d.loose = 1; d.slack = 0.10f; d.stepTime = 0.30f; d.down[0] = d.down[1] = true; a.mood = Face.SMILE;
        if (first) shown = 0;
        a.portrait = true; a.fists = false; if (mood == 3) a.face.awake();
        shown += dt;
        if (a.look.keeper && mood == 2) { Moves.keeperReady(d.want, clock, 0.85f, 0, -1, 3); a.mood = Face.SMILE; }
        else if (mood == 0 && ball != null) {
            float t = (shown + 3.5f) % Acts.ROUND, h0 = shown < dt * 1.5f ? 1 : 0;
            Acts.juggle(d.want, toy, t, clock, 4, d.down);
            float c = U.cos(heading), s = U.sin(heading), bx = x + toy[0] * c + toy[2] * s, bz = z - toy[0] * s + toy[2] * c;
            if (h0 == 0 && dt > 0) { float r = toy[1] < 0.13f ? 1 / 0.11f : 5; spin((bz - ball.z) / dt * r, 0, -(bx - ball.x) / dt * r, dt); if (toy[1] > 0.13f) spin(-6, 0, 0, dt); }
            ball.x = bx; ball.y = toy[1]; ball.z = bz;
            a.mood = Acts.drift(clock, 4, 41, 0.7f) > -0.1f ? Face.SMILE : Face.CALM;
        } else Acts.idle(d.want, clock, 4);
        // Sitting for a picture: straight at the camera.
        if (mood == 3) for (int i : new int[]{Pose.YAW, Pose.ROLL, Pose.CYAW, Pose.CROLL, Pose.HYAW, Pose.HPITCH, Pose.HROLL, Pose.PX}) d.want[i] = 0;
        if (mood == 1) {
            // One recording of joy after another.
            int i = 0; float t = shown; Clip c;
            while (true) { c = Clip.all[Clip.pick(Clip.CHEER, GLAD[i % GLAD.length])]; if (t < c.seconds()) break; t -= c.seconds(); i++; }
            if (i != glad) { glad = i; d.join(); }
            c.at(d.want, t, null); Pose.shift(d.want, 0, 0, -0.6f * d.want[Pose.YAW]); d.down[0] = c.down(t, 0); d.down[1] = c.down(t, 1); d.slack = 0.4f; a.mood = t % 2.6f < 1.1f ? Face.SHOUT : Face.GLAD;
        }
        if (mood == 4) {
            // A defeat: whatever the recordings of people who have just lost do.
            int i = 0; float t = shown; Clip c;
            while (true) { c = Clip.all[Clip.pick(Clip.SULK, i)]; if (t < c.seconds()) break; t -= c.seconds(); i++; }
            if (i != glad) { glad = i; d.join(); }
            c.at(d.want, t, null); Pose.shift(d.want, 0, 0, -0.6f * d.want[Pose.YAW]); d.down[0] = c.down(t, 0); d.down[1] = c.down(t, 1); d.slack = 0.4f; a.mood = t % 5 < 1.2f ? Face.CROSS : Face.SAD;
        }
        a.finish(first, dt);
        a.mood = -1;
    }
    private static final int[] GLAD = {1, 2, 0, 5};
    private float shown; private int glad; private final float[] toy = new float[3];
    /** A recording just as it is, t seconds in. For tests. */
    public float recorded(Actor a, int clip, float t, float x, float z, float dt, boolean snap) {
        Body d = a.body; Clip c = Clip.all[clip]; a.on = true; d.x = x; d.z = z; d.h = 0; d.loose = 0; c.at(d.want, c.speed > 0 ? t / c.seconds() : t, new Turn()); d.down[0] = d.down[1] = false; if (snap) d.reset(); a.finish(snap, dt); return c.seconds();
    }
    /** Time passes without a picture. For tests. */
    public void tick(float dt) { clock += dt; }
    public void hideAll() { kicker.on = keeper.on = false; for (Actor a : wall) a.on = false; }

    /** From behind the kicker's shoulder: near enough to feel the run-up, wide enough for the goal to look as far off as it is. side: which way the kicker stands. */
    public void frameShot(float bx, float bz, float aspect, float side) {
        float d = U.len(bx, bz), ux = bx / d, uz = bz / d, back = 7.4f, h = 2.35f, all = d + back, off = 0.14f * side;
        // A goal seen from the side looks narrower, so it can come closer; tall screens decide by width, wide ones by height.
        float half = Math.max(Goal.HW * (0.35f + 0.65f * uz) / all / 0.57f, 0.40f * aspect), v = half / aspect;
        float ball = (h - 0.1f) / back, middle = ball - 0.52f * v;
        cam.want(bx + ux * back + uz * off, h, bz + uz * back - ux * off, uz * off * 0.25f, h - middle * all, 0, half);
    }

    /** Behind the goal, looking out past the keeper. */
    public void frameSave(float bx, float bz, float aspect) {
        // High enough to look over the bar at the kicker, close enough for the goal to fill the width.
        float half = Math.max(0.40f, 0.55f * aspect), v = half / aspect, h = 5.9f, back = 8.2f;
        float far = (h - 1.0f) / (back + 20), mid = far + Math.min(0.32f, 0.36f * v);
        cam.want(-bx * 0.04f, h, -back, bx * 0.06f, h - mid * (back + 4), 4, half);
        cam.wCut = -2.6f;
    }

    // ------------------------------------------------------------------ effects

    public void clearTrail() { trn = 0; trailFade = 0; }

    /** Pitch thrown up by a foot or the ball; k: how hard. */
    public void turfBits(float x, float z, float k) { powder.toss(x, 0.04f, z, 0, 2.4f * k + 0.4f, 0, 0.9f + 1.2f * k, (int) (30 + 170 * k), 0.10f + 0.14f * k, 0.8f, tone.grassA, tone.grassB, tone.grassB); }

    private final int[] mine = new int[3];
    /** What someone's clothes are made of. */
    public int[] colours(Look l) { mine[0] = l.shirt; mine[1] = l.shorts; mine[2] = l.pattern == 0 ? l.shirt : l.shirt2; return mine; }

    private final float[] pt = new float[3], pw = new float[3];
    /** Powder comes off whatever part of a body moves fast, in its own colour, from just where that part is. */
    private void shed(Actor a, float dt) {
        if (!a.on || dt < 1e-4f) return;
        float tries = 9000 * dt * powder.plenty; int n = (int) tries + (rng.chance(tries - (int) tries) ? 1 : 0);
        float[] m = a.body.pose.out; boolean any = false;
        // Nobody who stands still is looked at closely.
        for (int b = 0; b < Figure.BONES && !any; b++) { float dx = m[b * 12 + 3] - a.prev[b * 12 + 3] + (m[b * 12 + 1] - a.prev[b * 12 + 1]), dz = m[b * 12 + 11] - a.prev[b * 12 + 11] + (m[b * 12 + 9] - a.prev[b * 12 + 9]); any = U.len(dx, dz) > 0.8f * dt || Math.abs(m[b * 12 + 7] - a.prev[b * 12 + 7]) > 0.8f * dt; }
        if (any) for (int i = 0; i < n; i++) {
            int slot = figure.point(rng.i(1 << 20), m, a.prev, pt, pw);
            if (slot == Figure.GLOVE && !a.look.keeper) continue;
            float vx = (pt[0] - pw[0]) / dt, vy = (pt[1] - pw[1]) / dt, vz = (pt[2] - pw[2]) / dt, v = U.sqrt(vx * vx + vy * vy + vz * vz);
            if (v > 40 || !rng.chance(U.clamp((v - 1.6f) / 7.5f, 0, 1) * 0.62f)) continue;
            int c = a.look.of(slot, rng.f());
            if (rng.chance(0.09f)) powder.puff(pt[0], pt[1], pt[2], vx * 0.20f, vy * 0.18f, vz * 0.20f, rng.range(0.04f, 0.10f), rng.range(0.5f, 1.0f), c);
            else powder.grain(pt[0], pt[1], pt[2], vx * rng.range(0.05f, 0.42f) + rng.range(-0.3f, 0.3f), vy * rng.range(0.05f, 0.4f) + rng.range(-0.2f, 0.3f), vz * rng.range(0.05f, 0.42f) + rng.range(-0.3f, 0.3f), rng.range(0.8f, 2.2f), c);
        }
        // Even at rest a little runs off, from hems and sleeves, and gathers at the feet.
        float idle = (a.portrait ? 210 : 70) * dt * powder.plenty; int k = (int) idle + (rng.chance(idle - (int) idle) ? 1 : 0);
        for (int i = 0; i < k; i++) { int slot = figure.point(rng.i(1 << 20), m, a.prev, pt, pw); if (slot == Figure.SKIN || slot == Figure.HAIR || slot == Figure.GLOVE && !a.look.keeper) continue; powder.grain(pt[0], pt[1], pt[2], rng.range(-0.12f, 0.12f), rng.range(-0.1f, 0.1f), rng.range(-0.12f, 0.12f), rng.range(2, 5), a.look.of(slot, rng.f())); }
        System.arraycopy(m, 0, a.prev, 0, m.length);
    }

    /** A little heap at the feet of everyone who has been standing there. */
    public void heaps() {
        for (int i = -2; i < WALL; i++) {
            Actor a = i == -2 ? kicker : i == -1 ? keeper : wall[i];
            if (!a.on) continue;
            float[] j = new float[45]; a.joints(j); colours(a.look);
            for (int f = 0; f < 2; f++) for (int q = 0; q < 46; q++) { float d = rng.f() * rng.f() * 0.42f, t = rng.range(0, U.TAU); powder.grain(j[(f == 0 ? 8 : 14) * 3] + U.cos(t) * d, 0.012f, j[(f == 0 ? 8 : 14) * 3 + 2] + U.sin(t) * d * 0.8f, 0, 0, 0, 7, mine[q % 3 == 0 ? 1 : 0]); }
        }
    }

    /** The people in the stands throw what they brought. */
    private float thrown;
    private void crowdThrows(float dt) {
        if (cheer < 0.25f || dt <= 0 || skyOnly) return;
        thrown += dt * cheer * 26 * powder.plenty;
        while (thrown > 1) {
            thrown--;
            float[] s = place.seat(rng.f(), rng.f(), cam.cut > -100); int c = tone.pigment[rng.i(tone.pigment.length)];
            powder.puff(s[0], s[1], s[2], rng.range(-1, 1), rng.range(2.5f, 5.5f), s[3] * rng.range(0, 1.5f), rng.range(0.4f, 1.0f), rng.range(1.2f, 2.4f), c);
            for (int i = 0; i < 7; i++) powder.put(s[0], s[1], s[2], rng.range(-1.6f, 1.6f), rng.range(2, 6), rng.range(-1.6f, 1.6f), rng.range(0.03f, 0.06f), rng.range(1, 2), c);
        }
    }

    private void specks(float dt) {
        int kind = place.drift;
        if (kind == 0) return;
        float fall = kind == 3 ? 0.75f : kind == 1 ? 0.35f : kind == 2 ? 0.6f : 0.03f;
        int n = kind == 4 ? 26 : kind == 3 ? 70 : 24;
        for (int i = 0; i < n; i++) {
            int o = i * 4;
            float ph = drift[o + 3];
            drift[o] += (0.35f + 0.3f * U.sin(clock * 0.7f + ph)) * dt; drift[o + 1] -= fall * (0.7f + 0.3f * U.sin(ph * 5)) * dt;
            if (drift[o + 1] < 0) drift[o + 1] += 6;
            float cx = U.lerp(cam.x, cam.tx, 0.35f), cz = U.lerp(cam.z, cam.tz, 0.35f);
            float x = cx + wrap(drift[o] - cx, 7), z = cz + wrap(drift[o + 2] - cz, 10), y = drift[o + 1], s = kind == 3 ? 0.022f : kind == 4 ? 0.012f : 0.035f;
            int c = kind == 1 ? 0xFBE3E4 : kind == 2 ? ((i & 1) == 0 ? 0xD98A34 : 0xC4602E) : kind == 3 ? 0xFFFFFF : 0xFFE9BC;
            float d = U.sqrt((x - cam.x) * (x - cam.x) + (y - cam.y) * (y - cam.y) + (z - cam.z) * (z - cam.z)), a = U.smooth(2.2f, 4.5f, d) * U.smooth(0, 0.4f, y) * U.smooth(6, 5.3f, y);
            if (kind == 1 || kind == 2) s *= 0.65f + 0.35f * U.sin(clock * 3 + ph * 7);
            fx.sprite(this, x, y, z, s, Fx.DISC, kind == 1 || kind == 2 ? 0.7f : 0.1f, Fx.a(c, a * (kind == 4 ? 0.55f : 0.85f)));
        }
    }
    private static float wrap(float v, float half) { v = (v + half) % (2 * half); if (v < 0) v += 2 * half; return v - half; }

    private void gulls() {
        for (int i = 0; i < place.birdsCount; i++) {
            float a = clock * (0.07f + 0.012f * i) + i * 1.9f, r = 26 + i * 5, x = U.cos(a) * r, z = -46 + U.sin(a) * r * 0.5f, y = 13 + i * 1.9f + U.sin(clock * 0.5f + i) * 0.8f;
            float dx = -U.sin(a), dz = U.cos(a) * 0.5f, f = U.sin(clock * 6 + i * 2) * U.smooth(-0.2f, 0.7f, U.sin(clock * 0.6f + i * 1.3f)), w = 0.75f;
            int c = Fx.a(tone.ink, 0.85f);
            float l = U.len(dx, dz); dx /= l; dz /= l;
            for (int s = -1; s <= 1; s += 2) {
                float mx = x - dz * s * w * 0.5f, mz = z + dx * s * w * 0.5f, my = y + (0.16f + 0.18f * f), tx = x - dz * s * w - dx * 0.25f, tz = z + dx * s * w - dz * 0.25f, ty = y + 0.10f + 0.5f * f;
                fx.strip(x, y, z, mx, my, mz, 0.07f, c, c); fx.strip(mx, my, mz, tx, ty, tz, 0.045f, c, c);
            }
        }
    }

    /** Spins the drawn ball. */
    public void spin(float wx, float wy, float wz, float dt) {
        float w = U.sqrt(wx * wx + wy * wy + wz * wz);
        if (w < 0.02f || dt <= 0) return;
        float a = Math.min(w, 60) * dt, c = U.cos(a), s = U.sin(a), t = 1 - c, x = wx / w, y = wy / w, z = wz / w;
        float[] r = {t * x * x + c, t * x * y - s * z, t * x * z + s * y, t * x * y + s * z, t * y * y + c, t * y * z - s * x, t * x * z - s * y, t * y * z + s * x, t * z * z + c};
        float[] o = new float[9];
        for (int i = 0; i < 3; i++) for (int j = 0; j < 3; j++) o[i * 3 + j] = r[i * 3] * rot[j] + r[i * 3 + 1] * rot[4 + j] + r[i * 3 + 2] * rot[8 + j];
        for (int i = 0; i < 3; i++) { float l = 1 / U.sqrt(o[i * 3] * o[i * 3] + o[i * 3 + 1] * o[i * 3 + 1] + o[i * 3 + 2] * o[i * 3 + 2]); for (int j = 0; j < 3; j++) rot[i * 4 + j] = o[i * 3 + j] * l; }
    }

    // ------------------------------------------------------------------ drawing

    private void col(int loc, int rgb, float k) { gl.u3f(loc, ((rgb >> 16) & 255) / 255f * k, ((rgb >> 8) & 255) / 255f * k, (rgb & 255) / 255f * k); }

    /** What every surface needs to know. */
    private void light(Prog p) {
        gl.use(p.id);
        gl.m4(p.u("uVP"), vp);
        Place s = place;
        gl.bind(0, noise); gl.u1i(p.u("uTex"), 0);
        col(p.u("uPaper"), tone.paper, 1); col(p.u("uInk"), tone.dark ? 0x17132E : tone.ink, 1); gl.u1f(p.u("uDark"), tone.dark ? 1 : 0);
        gl.u3f(p.u("uSun"), s.sun[0], s.sun[1], s.sun[2]);
        gl.u3f(p.u("uEye"), cam.x, cam.y, cam.z); gl.u1f(p.u("uHaze"), s.haze);
        gl.m4(p.u("uShVP"), shVP);
        gl.u1i(p.u("uShade"), 2);
        gl.u1f(p.u("uTime"), clock % 1000);
    }

    private void mesh(int[] m) { gl.draw(m, 0, m[3]); }

    private void actors(Prog p, boolean colour) {
        for (int i = -2; i < WALL; i++) {
            Actor a = i == -2 ? kicker : i == -1 ? keeper : wall[i];
            if (!a.on) continue;
            gl.v4(p.u("uBone[0]"), Figure.BONES * 3, a.body.pose.out); gl.v4(p.u("uWas[0]"), Figure.BONES * 3, a.was); gl.u1f(p.u("uShed"), alone > 0 || a.portrait ? 0 : 1); gl.u4f(p.u("uSway"), a.sway[0], a.sway[1], a.sway[2], clock + a.look.number);
            Look l = a.look;
            gl.u1f(p.u("uPull"), colour ? 0.035f : 0);
            if (colour) {
                a.colours();
                gl.v4(p.u("uSlot[0]"), Figure.SLOTS, a.slots);
                float[] f = a.face.out; gl.u4f(p.u("uFace"), f[0], f[1], f[2], f[3]); gl.u4f(p.u("uFace2"), f[4], f[5], f[6], f[7]);
                col(p.u("uAlt"), l.shirt2, 1); col(p.u("uHair"), Look.HAIR[l.hairColor % Look.HAIR.length], 1); col(p.u("uTrim"), l.trim, 1); col(p.u("uBoot2"), l.boots2, 1); col(p.u("uIris"), l.eyes(), 1); gl.u1f(p.u("uCurl"), l.hair == 0 || l.hair == 2 || l.hair == 3 || l.hair == 7 ? 1 : l.hair == 10 ? -1 : 0); gl.u1f(p.u("uStubble"), l.face == 1 ? 0 : l.beard ? 0.55f : l.face == 2 ? 0.34f : 0.12f); gl.u1i(p.u("uPattern"), l.pattern); col(p.u("uNum"), l.numberColor(), 1);
                int n = l.number;
                digit(p.u("uD0"), n >= 10 ? n / 10 % 10 : n); digit(p.u("uD1"), n % 10); gl.u1f(p.u("uDigits"), n >= 10 ? 2 : 1);
            }
            // Nearer people get the finer model; what matters is how large they are on screen.
            float far = U.sqrt((a.x - cam.x) * (a.x - cam.x) + (a.z - cam.z) * (a.z - cam.z)) * cam.half;
            figure.draw(gl, l, colour && far < FINE ? 0 : 1, alone, a.fists);
        }
    }

    private void digit(int loc, int d) { Font.Glyph g = font.glyph((char) ('0' + d)); gl.u4f(loc, g.u0, g.v0, g.u1, g.v1); }

    private void things(Prog p, Kick k, boolean colour) {
        for (int i = 0; i < k.things.size(); i++) {
            Thing t = k.things.get(i);
            if (t.kind == Thing.DISC) continue;
            float f = t.flash;
            java.util.Arrays.fill(model, 0);
            model[15] = 1; model[12] = t.x; model[13] = t.kind == Thing.DUMMY ? 0 : t.y; model[14] = t.z;
            if (t.kind == Thing.BOX) { model[0] = t.w; model[5] = t.h; model[10] = t.d; }
            else { float s = t.kind == Thing.RING ? t.r + 0.05f : 1; if (t.kind == Thing.RING && t.done) s *= 1 + 0.12f * f; model[0] = model[5] = model[10] = s; }
            gl.m4(p.u("uM"), model);
            if (colour) { int c = t.kind == Thing.BOX ? tone.pigment[t.look % 4] : t.done ? tone.pigment[4] : 0xFFFFFF; gl.u4f(p.u("uTint"), (c >> 16 & 255) / 255f, (c >> 8 & 255) / 255f, (c & 255) / 255f, t.kind == Thing.BOX ? 0.75f : t.done && t.kind == Thing.RING ? 0.75f : 0); }
            mesh(t.kind == Thing.RING ? ring : t.kind == Thing.BOX ? unitBox : dummy);
        }
        gl.m4(p.u("uM"), one);
        if (colour) gl.u4f(p.u("uTint"), 0, 0, 0, 0);
    }

    /** Something the interface wants marked in the scene. */
    public float markX, markY, markA, markR = 0.3f;
    /** Free kick spot ring. */
    public float spotX, spotZ, spotA;
    /** How hard the goal frame was just hit; it dies away. */
    public float rang;
    private final float[] moved = new float[16];

    /** w and h are the pixels of the screen. dt 0 redraws a still scene. */
    public void draw(Kick k, float dt, int w, int h) {
        clock += dt;
        cheer = Math.max(0, cheer - dt * 0.30f);
        cam.matrices(view, proj, w / (float) h);
        M4.mul(vp, proj, view);
        Ball b = k.ball;
        boolean ball = showBall; carried = k.hasKeeper && k.keeper.holding;
        spin(b.wx, b.wy, b.wz, dt);

        // Light's view of the middle of things.
        Place s = place;
        float cx = 0, cz = 13, span = 20f;
        M4.lookAt(shV, cx + s.sun[0] * 60, s.sun[1] * 60, cz + s.sun[2] * 60, cx, 0, cz);
        java.util.Arrays.fill(shP, 0);
        shP[0] = 1 / span; shP[5] = 1 / span; shP[10] = -2 / 90f; shP[14] = -(60 - 45) * 2 / 90f - 1; shP[15] = 1;
        M4.mul(shVP, shP, shV);
        gl.blend(0); gl.depth(true, true);
        gl.beginShadow(shadow, SHADOW);
        gl.use(shWorld.id);
        gl.m4(shWorld.u("uVP"), shVP); gl.m4(shWorld.u("uM"), one); gl.u1f(shWorld.u("uTime"), clock % 1000); gl.u1f(shWorld.u("uCheer"), Math.min(1, cheer));
        gl.u1f(shWorld.u("uCut"), cam.cut);
        mesh(near); mesh(frame);
        things(shWorld, k, false);
        gl.use(shBody.id);
        gl.m4(shBody.u("uVP"), shVP);
        actors(shBody, false);
        if (ball) { gl.use(shBall.id); gl.m4(shBall.u("uVP"), shVP); ballAt(shBall, b); mesh(ballMesh); }
        gl.endShadow(w, h);
        gl.bind(2, shadow[1]);

        for (int i = -2; i < WALL; i++) shed(i == -2 ? kicker : i == -1 ? keeper : wall[i], dt);
        crowdThrows(dt); ballTrail(k, dt);
        powder.settle(clock, powderP, noise);

        int tw = Math.max(1, Math.round(w * fine)), th = Math.max(1, Math.round(h * fine));
        if (pic == null || pic[3] != tw || pic[4] != th) { if (pic != null) gl.freeTarget(pic); pic = gl.target(tw, th, true); }
        gl.bind(1, 0);
        gl.beginTarget(pic);
        gl.clear(0, 0, 0); gl.blend(0); gl.depth(true, true);
        gl.bind(2, shadow[1]);

        light(grass);
        gl.bind(1, powder.stain[1]); gl.u1i(grass.u("uStain"), 1); gl.u4f(grass.u("uMap"), Powder.X0, Powder.Z0, 1 / Powder.W, 1 / Powder.D);
        col(grass.u("uA"), tone.grassA, 1); col(grass.u("uB"), tone.grassB, 1);
        col(grass.u("uOut"), U.mix(tone.paper, tone.sky2, 0.25f), 1); col(grass.u("uLine"), tone.line, 1); gl.u4f(grass.u("uField"), 27, 45, cam.cut > -100 ? 9 : 3.4f, 1);
        contact(b, ball);
        gl.v4(grass.u("uSpots[0]"), 8, spots);
        mesh(ground);

        light(world);
        gl.m4(world.u("uM"), one); gl.u1f(world.u("uCheer"), Math.min(1, cheer)); gl.u4f(world.u("uTint"), 0, 0, 0, 0);
        gl.u1f(world.u("uCut"), cam.cut); gl.u1f(world.u("uRim"), 0);
        if (!skyOnly) { mesh(near); mesh(far); }
        if (cam.cut > -100) gl.u1f(world.u("uCut"), -3);
        // Struck, the frame trembles for a moment.
        float shiver = rang * rang * 0.016f;
        if (shiver > 1e-5f) { M4.shift(moved, U.sin(clock * 97) * shiver * 0.5f, U.sin(clock * 83) * shiver * 0.6f, U.sin(clock * 88) * shiver); gl.m4(world.u("uM"), moved); }
        // Far off the posts are laid on a little thicker, or the crowd would swallow them. The ink round them keeps its width however far away they are.
        float fat = 0.0010f * Math.max(0, U.len(cam.x, cam.z) - 4), post = 2 * (Goal.POST + fat) * proj[5] * h / 2 / Math.max(1, U.len(cam.x, cam.z)), in1 = 1 - U.clamp(2 * 2.0f * w / 1080f / post, 0.08f, 0.34f);
        gl.u1f(world.u("uFat"), fat); gl.u1f(world.u("uRim"), U.sqrt(1 - in1 * in1)); mesh(frame); gl.u1f(world.u("uRim"), 0); gl.u1f(world.u("uFat"), 0);
        if (shiver > 1e-5f) gl.m4(world.u("uM"), one);
        rang = Math.max(0, rang - dt * 1.7f);
        things(world, k, true);

        light(body);
        gl.bind(1, font.tex); gl.u1i(body.u("uFont"), 1); gl.u1f(body.u("uFade"), 1);
        actors(body, true);

        if (ball) ball(b);

        // Sky last: only where nothing else was drawn.
        light(sky);
        float hx = 1 / proj[0], hy = 1 / proj[5], sh = proj[9] / proj[5];
        gl.u3f(sky.u("uRight"), view[0] * hx, view[4] * hx, view[8] * hx); gl.u3f(sky.u("uUp"), view[1] * hy, view[5] * hy, view[9] * hy);
        gl.u3f(sky.u("uFwd"), -view[2] + view[1] * sh, -view[6] + view[5] * sh, -view[10] + view[9] * sh);
        gl.u2f(sky.u("uPix"), 1 / 700f, 1 / 700f); gl.u1f(sky.u("uAurora"), s.aurora);
        col(sky.u("uSky"), tone.sky, 1); col(sky.u("uSky2"), tone.sky2, 1); col(sky.u("uGlow"), tone.dark ? 0xFFF3D0 : U.mix(0xFFC22E, tone.pigment[1], 0.25f), 1);
        mesh(screenQuad);

        gl.blend(1); gl.depth(true, false);
        gl.use(netP.id); gl.m4(netP.u("uVP"), vp); gl.u1i(netP.u("uTex"), 0);
        int nc = tone.dark ? 0xDCE2FF : 0x6A6684;
        if (showNet) {
            fillNet(k.net);
            gl.upload(netMesh, netB, NetCloth.N * 20, null, 0, true);
            gl.u4f(netP.u("uTint"), (nc >> 16 & 255) / 255f, (nc >> 8 & 255) / 255f, (nc & 255) / 255f, 0.85f); gl.u1f(netP.u("uVeil"), cam.cut > -100 ? 0 : 0.66f); col(netP.u("uPaper"), U.mix(tone.paper, tone.dark ? 0x10142E : 0xFFFFFF, 0.35f), 1);
            mesh(netMesh); gl.u1f(netP.u("uVeil"), 0);
        }
        if (cam.cut < -100 && !skyOnly) {
            // The tall netting behind the goal gives where the ball runs into it.
            float in = Math.max(0, Goal.CATCH_Z - b.z);
            if (in > 0 && in < 3) { sagX = b.x; sagY = b.y; }
            float now = in < 3 ? in : 0, was = sag; sag = dt > 0 ? Math.max(now, sag - dt * 1.6f) : sag;
            if (sag != was || !hung) { fillCatch(); gl.upload(catchMesh, catchB, catchB.remaining(), null, 0, true); hung = true; }
            gl.u4f(netP.u("uTint"), (nc >> 16 & 255) / 255f, (nc >> 8 & 255) / 255f, (nc & 255) / 255f, 0.16f);
            mesh(catchMesh);
        }
        powder.draw(powderP, noise, vp, cam, proj[5] * th / 2);
        gl.use(fxP.id);
        gl.m4(fxP.u("uVP"), vp); gl.u1i(fxP.u("uTex"), 0);
        fx.begin();
        if (spotA > 0) fx.ground(spotX, spotZ, 0.34f + 0.03f * U.sin(clock * 3), 0, Fx.RING, 0.15f, Fx.a(0xFFFFFF, spotA));
        for (int i = 0; i < k.things.size(); i++) { Thing t = k.things.get(i); if (t.kind == Thing.DISC) disc(t); }
        gulls();
        specks(dt);
        ribbon();
        if (markA > 0) { int mc = tone.dark ? 0xFFF8EA : 0x2A2433; fx.upright(markX, markY, Keeper.Z, markR, Fx.RING, 0.45f, Fx.a(mc, markA)); fx.upright(markX, markY, Keeper.Z, markR * 0.18f, Fx.DISC, 0.8f, Fx.a(mc, markA)); }
        fx.flush(gl);
        gl.depth(false, false); gl.blend(0);
        gl.endTarget(pic, w, h);

        gl.use(finalP.id);
        gl.bind(0, noise); gl.u1i(finalP.u("uTex"), 0); gl.bind(1, pic[1]); gl.u1i(finalP.u("uPic"), 1);
        gl.u2f(finalP.u("uOne"), 1f / w, 1f / h); gl.u1f(finalP.u("uRough"), Math.max(0.8f, w / 1080f));
        mesh(screenQuad);
        gl.bind(1, 0);
    }

    private void ball(Ball b) {
        light(ballP); ballAt(ballP, b);
        // An ink rim as wide as on the posts, so that the ball stands out from whatever is behind it.
        float r = Goal.BALL * seen(b) * proj[5] * 900 / Math.max(0.5f, U.len(U.len(b.x - cam.x, b.y - cam.y), b.z - cam.z)), in = 1 - U.clamp((cam.cut > -100 ? 3.6f : 3.2f) / r, 0.04f, 0.34f); gl.u1f(ballP.u("uRim"), U.sqrt(1 - in * in));
        gl.u1i(ballP.u("uStyle"), ballStyle); col(ballP.u("uC0"), ballA, 1); col(ballP.u("uC1"), ballB, 1); col(ballP.u("uC2"), ballC, 1);
        mesh(ballMesh);
    }

    /** Just the kicker or the ball, nothing behind: for the pictures in lists. what: 0 person, 1 kit, 2 boots, 3 gloves, 4 ball. */
    public void still(Kick k, int what, int w, int h) {
        cam.matrices(view, proj, w / (float) h);
        M4.mul(vp, proj, view);
        java.util.Arrays.fill(shVP, 0); shVP[12] = 9; shVP[15] = 1; // nothing casts shadows
        gl.blend(0); gl.depth(true, true); gl.bind(2, shadow[1]);
        if (what == 4) { ball(k.ball); return; }
        alone = what;
        light(body); gl.bind(1, font.tex); gl.u1i(body.u("uFont"), 1); gl.u1f(body.u("uFade"), 1); actors(body, true);
        alone = 0;
    }

    private void ballAt(Prog p, Ball b) { gl.v4(p.u("uRot[0]"), 3, rot); // Seen from the goal, a distant ball is drawn a little larger so it can be followed.
        boolean up = carried && keeper.body.free >= 0; if (up) keeper.body.held(heldAt);
        gl.u4f(p.u("uAt"), up ? heldAt[0] : b.x, up ? heldAt[1] : b.y, up ? heldAt[2] : b.z, Goal.BALL * seen(b)); }
    /** How much larger than life a distant ball is drawn, so that it can be followed. */
    private float seen(Ball b) { return cam.cut > -100 ? 1 + 1.1f * U.smooth(3, 18, b.z) : 1 + 0.85f * U.smooth(9, 26, U.len(b.x - cam.x, b.z - cam.z)); }

    /** Soft darkening where feet and ball meet the grass, on top of the cast shadows. */
    private void contact(Ball b, boolean ball) {
        java.util.Arrays.fill(spots, 0);
        int n = 0;
        if (ball) { spots[0] = b.x; spots[1] = b.z; spots[2] = 0.17f + b.y * 0.35f; spots[3] = 0.62f * U.smooth(1.6f, 0.1f, b.y); n = 1; }
        for (int i = -2; i < WALL && n < 8; i++) { Actor a = i == -2 ? kicker : i == -1 ? keeper : wall[i]; if (a.on) { spots[n * 4] = a.x; spots[n * 4 + 1] = a.z; spots[n * 4 + 2] = 0.55f; spots[n * 4 + 3] = 0.34f; n++; } }
    }

    private void disc(Thing t) {
        float f = t.flash, s = t.r * (t.done ? 1 + 0.15f * f : 1);
        int c = t.done ? 0x35B568 : t.points >= 3 ? 0xE81E5F : t.points == 2 ? 0xFF8A1E : 0x2B6FE8;
        fx.upright(t.x, t.y, 0.02f, s, Fx.TARGET, 0, Fx.a(c, t.done ? 0.35f + 0.5f * f : 0.95f));
        if (f > 0) fx.upright(t.x, t.y, 0.03f, s * (1.1f + 1.2f * (1 - f)), Fx.RING, 0.2f, Fx.a(0xFFFFFF, f));
    }

    private int laid;
    private void ballTrail(Kick k, float dt) {
        Ball b = k.ball;
        boolean live = k.phase == Kick.FLIGHT && b.speed() > 7;
        if (live && dt > 0) {
            if (trn == 0) trailFade = 1;
            if (trn < 72) trn++;
            laid++;
            for (int i = trn - 1; i > 0; i--) { tr[i * 3] = tr[i * 3 - 3]; tr[i * 3 + 1] = tr[i * 3 - 2]; tr[i * 3 + 2] = tr[i * 3 - 1]; }
            tr[0] = b.x; tr[1] = b.y; tr[2] = b.z;
            // It drags a ribbon of powder, which hangs a moment and then comes down.
            float l = b.speed() * dt * 26 * powder.plenty; int n = (int) l + (rng.chance(l - (int) l) ? 1 : 0);
            for (int i = 0; i < n; i++) { float q = rng.f() * dt; powder.grain(b.x - b.vx * q + rng.range(-0.06f, 0.06f), b.y - b.vy * q + rng.range(-0.06f, 0.06f), b.z - b.vz * q, b.vx * 0.06f + rng.range(-0.35f, 0.35f), b.vy * 0.06f + rng.range(-0.25f, 0.35f), b.vz * 0.06f, rng.range(1.0f, 2.4f), rng.chance(0.55f) ? trail : trail2); }
        } else trailFade = Math.max(0, trailFade - dt * 0.9f);
        if (trn < 2 || trailFade <= 0) { if (trailFade <= 0 && !live) trn = 0; }
    }
    private void ribbon() {
        if (trn < 2 || trailFade <= 0) return;
        for (int i = 0; i + 1 < trn; i++) {
            float t = i / (trn - 1f), u = (i + 1) / (trn - 1f), a = 0.95f * trailFade * (1 - t * t) * U.smooth(-1, 5, i), c = 0.95f * trailFade * (1 - u * u) * U.smooth(-1, 5, i + 1);
            fx.ribbon(tr[i * 3], tr[i * 3 + 1], tr[i * 3 + 2], tr[i * 3 + 3], tr[i * 3 + 4], tr[i * 3 + 5], 0.045f + 0.095f * U.smooth(0, 0.35f, t), 0.045f + 0.095f * U.smooth(0, 0.35f, u), laid - i, laid - i - 1, cam.x, cam.y, cam.z, Fx.a(trail, a), Fx.a(trail, c));
        }
    }

    // ------------------------------------------------------------------ between the screen and the pitch

    /** Projects a point to 0..1 across and down the screen. */
    public boolean project(float x, float y, float z, float[] o) {
        float w = vp[3] * x + vp[7] * y + vp[11] * z + vp[15];
        if (w < 0.05f) return false;
        o[0] = 0.5f + 0.5f * (vp[0] * x + vp[4] * y + vp[8] * z + vp[12]) / w; o[1] = 0.5f - 0.5f * (vp[1] * x + vp[5] * y + vp[9] * z + vp[13]) / w;
        return true;
    }

    /** The direction under a point of the screen (0..1), into o; the ray starts at the camera. */
    public void ray(float sx, float sy, float[] o) {
        float nx = sx * 2 - 1, ny = 1 - sy * 2, a = nx / proj[0], b = (ny + proj[9]) / proj[5];
        for (int i = 0; i < 3; i++) o[i] = view[i * 4] * a + view[i * 4 + 1] * b - view[i * 4 + 2];
    }

    private final float[] aimView = new float[16], aimProj = new float[16];
    private float aimX, aimY, aimZ;
    /** Keeps the present view for reading a finger, so that a camera on the move doesn't move what the finger points at. */
    public void keepAim() { System.arraycopy(view, 0, aimView, 0, 16); System.arraycopy(proj, 0, aimProj, 0, 16); aimX = cam.x; aimY = cam.y; aimZ = cam.z; }
    /** As onPlane, through the view that was kept. */
    public void aimPlane(float sx, float sy, float z, float[] o) {
        float a = (sx * 2 - 1) / aimProj[0], b = (1 - sy * 2 + aimProj[9]) / aimProj[5];
        for (int i = 0; i < 3; i++) o[i] = aimView[i * 4] * a + aimView[i * 4 + 1] * b - aimView[i * 4 + 2];
        float t = Math.abs(o[2]) < 1e-5f ? 0 : (z - aimZ) / o[2];
        o[0] = aimX + o[0] * t; o[1] = aimY + o[1] * t; o[2] = t;
    }

    /** Where that ray meets the upright plane at z. */
    public void onPlane(float sx, float sy, float z, float[] o) {
        ray(sx, sy, o);
        float t = Math.abs(o[2]) < 1e-5f ? 0 : (z - cam.z) / o[2];
        o[0] = cam.x + o[0] * t; o[1] = cam.y + o[1] * t; o[2] = t;
    }
}
