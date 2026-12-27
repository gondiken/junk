package far.gfx;

import far.sim.*;
import java.util.Random;

/** Draws an island, the players, the ball, the net, and the marks on the grass. */
public final class World {
    private static final int[] SCENE = Mesh.LAYOUT, SOFT = {3, 3, 4};
    /** Sizes of the shadow pictures: the island, taken once, and the players, taken every frame. */
    private static final int STILL = 2048, MOVING = 1024;
    private final Gl gl;
    private final Shaders s;
    public final Camera cam = new Camera();
    public Island island;
    public float time;
    public boolean calm;
    /** 2 is everything; 1 drops the softer edges of shadows and the full bodies far away. */
    public int quality = 2;

    private int sceneBuf = -1, sceneN, leafBuf = -1, leafN, groundBuf = -1, groundN, quad, seaBuf, goalBuf, goalN, netBuf = -1, ballBuf = -1, softBuf = -1, ribBuf = -1;
    private final int detail, leaves, cloth, digits;
    private final int[] still, moving;
    private final float[] mStill = new float[16], mMove = new float[16], mStillT = new float[16], mMoveT = new float[16];
    private boolean stillFresh, movingFresh;
    private final Mesh ball0 = new Mesh(1), ball = new Mesh(1), net = new Mesh(1);
    private float[] soft = new float[10 * 3000], rib = new float[10 * 6000];
    private int softN, ribN;
    private final float[][] air = new float[70][6];
    private final float[] bits = new float[90 * 9];
    private final Random rnd = new Random(4);
    private final float[] spin = {1, 0, 0, 0, 1, 0, 0, 0, 1};
    private float bx, by, bz, netX, netY, netPush, netV;
    private boolean netFresh;
    private int ballSkin = -1, ballBase, ballMark, ballKind;

    /** People to be drawn this frame, gathered first because their shadows come before everything else. */
    private final float[][] bones = new float[48][];
    private final Look[] looks = new Look[48];
    private final float[] manX = new float[48], manZ = new float[48], mood = new float[48 * 4];
    private final int[] seat = new int[48];
    private int manN;
    private boolean near;

    public World(Gl gl, Shaders s, Ui.Font font) {
        this.gl = gl;
        this.s = s;
        detail = gl.texture(Tex.N, Tex.N, Tex.ground(), true);
        leaves = gl.texture(512, 512, Tex.leaves(), false);
        cloth = gl.texture(256, 256, Tex.cloth(), true);
        digits = gl.texture(256, 256, Tex.digits(font), false);
        still = gl.target(STILL, false);
        moving = gl.target(MOVING, false);
        quad = gl.buffer(new float[]{-1, -1, 3, -1, -1, 3}, 6, false);
        float e = 900, y = -4.2f;
        seaBuf = gl.buffer(new float[]{-e, y, e, e, y, e, e, y, -e, -e, y, e, e, y, -e, -e, y, -e}, 18, false);
        Mesh g = new Mesh(1);
        g.color(0xF6F6F2).surface(Mesh.GRAIN, 0.12f, 0.8f);
        float w = Flight.GW + Flight.POST, h = Flight.GH + Flight.POST;
        float r = 0.08f;
        g.tube(12, r, -w, 0, 0, -w, h, 0); g.tube(12, r, w, 0, 0, w, h, 0); g.tube(12, r, -w - r, h, 0, w + r, h, 0);
        for (int k = -1; k <= 1; k += 2) g.tube(7, 0.035f, k * w, h, 0, k * w, h - 0.06f, -0.6f, k * w, h - 0.22f, -1.0f, k * w, 1.2f, -1.6f, k * w, 0.05f, -1.9f, k * w, 0.03f, -1.7f, k * w, 0.03f, 0);
        g.tube(7, 0.035f, -w, 0.03f, -1.9f, w, 0.03f, -1.9f);
        // A dark line round posts and bar, as the printer would cut it: white wood on pale ground is hard to find. It stands just behind them.
        g.color(0x2A2C3E); r = 0.115f;
        g.tube(12, r, -w, 0, -0.07f, -w, h, -0.07f); g.tube(12, r, w, 0, -0.07f, w, h, -0.07f); g.tube(12, r, -w - r, h, -0.07f, w + r, h, -0.07f);
        goalN = g.count();
        goalFar = turned(g);
        goalBuf = gl.buffer(g.v, g.n, false);
        for (float[] a : air) drift(a, true);
    }

    /** The same things at the other end of the pitch. */
    private int turned(Mesh a) {
        float[] v = java.util.Arrays.copyOf(a.v, a.n);
        for (int i = 0; i < v.length; i += Mesh.STRIDE) { v[i] = -v[i]; v[i + 2] = Island.LONG - v[i + 2]; v[i + 3] = -v[i + 3]; v[i + 5] = -v[i + 5]; }
        return gl.buffer(v, v.length, false);
    }

    /** Whether any of the other end is in the picture. */
    private boolean behind() {
        // Eight corners of the box it stands in: all of them outside the same edge of the picture means none of it is seen.
        int all = 31;
        for (int k = 0; k < 8; k++) {
            float[] q = cam.project((k & 1) == 0 ? -56 : 56, (k & 2) == 0 ? -1 : 22, (k & 4) == 0 ? 52 : 142);
            float w = q[2];
            // The place on the screen is only turned round for a point behind the camera; then nothing but that is known.
            int out = w < 0.6f ? 1 : (q[0] < 0 ? 2 : 0) | (q[0] > cam.w ? 4 : 0) | (q[1] < 0 ? 8 : 0) | (q[1] > cam.h ? 16 : 0);
            if (w >= 0.6f && k >= 0) front = true;
            all &= out;
        }
        boolean f = front; front = false;
        return f && all == 0 || f && cam.z > 40;
    }
    private boolean front;

    private int goalFar, netFar = -1, farBuf = -1, farN, farLeafBuf = -1, farLeafN;
    private boolean farSeen;
    /** Whether the other end was in the last picture, so that whoever stands there need not move when nobody looks. */
    public boolean farSeen() { return farSeen; }

    public void island(Island i) {
        if (island == i) return;
        island = i;
        if (sceneBuf >= 0) { gl.delete(sceneBuf); gl.delete(leafBuf); gl.delete(groundBuf); gl.delete(farBuf); gl.delete(farLeafBuf); }
        Mesh m = new Mesh(40 + i.id), l = new Mesh(80 + i.id), g = new Mesh(1);
        i.build(m, l, g);
        sceneBuf = gl.buffer(m.v, m.n, false);
        sceneN = m.count();
        leafBuf = gl.buffer(l.v, l.n, false);
        leafN = l.count();
        Mesh m2 = new Mesh(140 + i.id), l2 = new Mesh(180 + i.id);
        i.build2(m2, l2);
        farBuf = gl.buffer(m2.v, m2.n, false); farN = m2.count();
        farLeafBuf = gl.buffer(l2.v, l2.n, false); farLeafN = l2.count();
        float[] flat = new float[g.count() * 3];
        for (int k = 0; k < g.count(); k++) System.arraycopy(g.v, k * Mesh.STRIDE, flat, k * 3, 3);
        groundBuf = gl.buffer(flat, flat.length, false);
        groundN = g.count();
        for (float[] a : air) drift(a, true);
        netFresh = false;
        stillFresh = false;
    }

    public int triangles() { return (sceneN + leafN) / 3; }

    public void ballLook(int skin, int base, int mark, int kind) {
        if (skin == ballSkin) return;
        ballSkin = skin;
        ballBase = base; ballMark = mark; ballKind = kind;
        if (ball0.n > 0) return;
        int rows = 16, cols = 26;
        for (int i = 0; i < rows; i++) for (int j = 0; j < cols; j++) {
            float[][] q = new float[4][];
            for (int k = 0; k < 4; k++) {
                double a = Math.PI * (i + (k == 2 || k == 3 ? 1 : 0)) / rows, d = 2 * Math.PI * (j + (k == 1 || k == 2 ? 1 : 0)) / cols;
                q[k] = new float[]{(float) (Math.sin(a) * Math.cos(d)), (float) Math.cos(a), (float) (Math.sin(a) * Math.sin(d))};
            }
            ball0.quad(q[0][0], q[0][1], q[0][2], q[1][0], q[1][1], q[1][2], q[2][0], q[2][1], q[2][2], q[3][0], q[3][1], q[3][2]);
        }
        // Smooth normals, and the direction itself in place of a colour, for the shader to lay the panels by.
        for (int i = 0; i < ball0.n; i += Mesh.STRIDE) for (int k = 0; k < 3; k++) { ball0.v[i + 3 + k] = ball0.v[i + k]; ball0.v[i + 6 + k] = ball0.v[i + k] * 0.5f + 0.5f; }
    }

    // ---- Every frame -------------------------------------------------------------------------------------------

    public void begin(float dt) {
        time += dt;
        softN = ribN = 0;
        netV += (-netPush * 190 - netV * 9) * dt;
        netPush += netV * dt;
        for (float[] a : air) {
            a[0] += a[3] * dt; a[1] += a[4] * dt; a[2] += a[5] * dt;
            if (island != null && (island.air == 5 || island.air == 1)) a[0] += (float) Math.sin(time * 0.9f + a[2]) * dt * 0.6f;
            if (a[1] < 0 || a[1] > 16 || Math.abs(a[0]) > 30) drift(a, false);
        }
        for (int i = 0; i < bits.length; i += 9) if (bits[i + 6] > 0) {
            bits[i + 6] -= dt;
            float drag = (float) Math.exp(-1.6 * dt);
            bits[i + 3] *= drag; bits[i + 5] *= drag; bits[i + 4] = bits[i + 4] * drag - 3.2f * dt;
            for (int k = 0; k < 3; k++) bits[i + k] += bits[i + 3 + k] * dt;
        }
    }

    private void drift(float[] a, boolean any) {
        int k = island == null ? 0 : island.air;
        a[0] = rnd.nextFloat() * 50 - 25; a[2] = rnd.nextFloat() * 48 - 10; a[1] = any ? rnd.nextFloat() * 14 : k == 2 || k == 5 ? 0.1f : 14;
        a[3] = rnd.nextFloat() - 0.4f; a[5] = rnd.nextFloat() * 0.6f - 0.3f;
        a[4] = k == 1 ? -0.6f - rnd.nextFloat() * 0.4f : k == 2 ? 0.7f + rnd.nextFloat() : k == 3 ? -13 : k == 4 ? -0.9f - rnd.nextFloat() * 0.6f : 0.12f + rnd.nextFloat() * 0.15f;
    }

    /** Paper confetti: airmail colours over the goal. */
    public void confetti(float x, float y, float z, int a, int b) {
        for (int i = 0; i < bits.length; i += 9) {
            double t = rnd.nextDouble() * Math.PI * 2;
            float sp = 2 + rnd.nextFloat() * 6;
            bits[i] = x; bits[i + 1] = y; bits[i + 2] = z;
            bits[i + 3] = (float) Math.cos(t) * sp; bits[i + 4] = 3 + rnd.nextFloat() * 6; bits[i + 5] = (float) Math.sin(t) * sp * 0.6f + 1.5f;
            bits[i + 6] = 1.6f + rnd.nextFloat() * 1.6f; bits[i + 7] = i / 9 % 3 == 0 ? 0xFFFBF0 : i / 9 % 3 == 1 ? a : b; bits[i + 8] = 0.06f + rnd.nextFloat() * 0.07f;
        }
    }

    /** Blades and crumbs of earth thrown up by a boot, the way it went. */
    public void turf(float x, float z, float dx, float dz, float power) {
        int left = 5 + (int) (power * 12);
        for (int i = 0; i < bits.length && left > 0; i += 9) if (bits[i + 6] <= 0) {
            left--;
            float sp = (0.8f + rnd.nextFloat() * 2.6f) * (0.5f + power), side = (rnd.nextFloat() - 0.5f) * 1.6f;
            bits[i] = x + (rnd.nextFloat() - 0.5f) * 0.2f; bits[i + 1] = 0.03f; bits[i + 2] = z + (rnd.nextFloat() - 0.5f) * 0.2f;
            bits[i + 3] = dx * sp - dz * side; bits[i + 4] = 1.0f + rnd.nextFloat() * 1.8f * (0.5f + power); bits[i + 5] = dz * sp + dx * side;
            bits[i + 6] = 0.35f + rnd.nextFloat() * 0.35f; bits[i + 7] = Island.mix(island.ink, island.tint, i / 9 % 3 * 0.3f); bits[i + 8] = 0.018f + rnd.nextFloat() * 0.026f;
        }
    }

    /** The net gives as far as the ball has pushed it, then springs back by itself. */
    public void netPress(float x, float y, float z) {
        float in = Flight.R - (z + Ball.DEEP - (Ball.DEEP - Ball.DEEP_TOP) * Math.min(1, y / Flight.GH)) + 0.02f;
        if (in > netPush) { netX = x; netY = y; netPush = in; netV = 0; }
    }
    public void netRest() { netPush = netV = 0; netFresh = false; }

    /** Turns the ball by the way it has moved. */
    public void ballAt(float x, float y, float z) {
        float dx = x - bx, dz = z - bz, d = (float) Math.sqrt(dx * dx + dz * dz);
        if (d > 0.0005f && d < 3) {
            float t = d / 0.13f * 0.6f, ax = dz / d, az = -dx / d, c = (float) Math.cos(t), n = (float) Math.sin(t), k = 1 - c;
            float[] r = {c + ax * ax * k, -az * n, ax * az * k, az * n, c, -ax * n, ax * az * k, ax * n, c + az * az * k}, o = new float[9];
            for (int i = 0; i < 3; i++) for (int j = 0; j < 3; j++) o[i * 3 + j] = r[i * 3] * spin[j] + r[i * 3 + 1] * spin[3 + j] + r[i * 3 + 2] * spin[6 + j];
            System.arraycopy(o, 0, spin, 0, 9);
        }
        bx = x; by = y; bz = z;
    }

    /** The sun's own view of a square of ground, as a matrix; t also maps it to 0..1 for reading the picture back. */
    private void sunView(float[] m, float[] t, float cx, float cz, float half, float deep) {
        Island i = island;
        float fx = -i.sunX, fy = -i.sunY, fz = -i.sunZ, l = (float) Math.sqrt(fx * fx + fz * fz), rx = -fz / l, rz = fx / l, ux = -rz * fy, uy = rz * fx - rx * fz, uz = rx * fy;
        float k = 1 / half, d = 1 / deep;
        m[0] = rx * k; m[4] = 0; m[8] = rz * k; m[12] = -(rx * cx + rz * cz) * k;
        m[1] = ux * k; m[5] = uy * k; m[9] = uz * k; m[13] = -(ux * cx + uz * cz) * k;
        m[2] = fx * d; m[6] = fy * d; m[10] = fz * d; m[14] = -(fx * cx + fz * cz) * d;
        m[3] = m[7] = m[11] = 0; m[15] = 1;
        for (int c = 0; c < 4; c++) { for (int r = 0; r < 3; r++) t[c * 4 + r] = m[c * 4 + r] * 0.5f; t[c * 4 + 3] = m[c * 4 + 3]; }
        t[12] += 0.5f; t[13] += 0.5f; t[14] += 0.5f;
    }

    private void light(Shaders.Prog p, float sunK) {
        Island i = island;
        gl.set4(p.u("uSun"), i.sunX, i.sunY, i.sunZ, 0);
        p.light("uLit", i.lit, i.sun * sunK, 1); p.light("uSky", i.shade, i.ambient, 1); p.light("uGnd", i.grassA, i.ambient * 0.42f, 1); p.light("uFog", i.fog, i.fogK, i.haze);
        gl.set4(p.u("uEye"), cam.x, cam.y, cam.z, 0);
        gl.setMatrix(p.u("uM0"), mStillT); gl.setMatrix(p.u("uM1"), mMoveT);
        gl.set4(p.u("uQ"), quality > 1 ? 1 : 0, STILL, movingFresh ? MOVING : 0, i.exposure);
        gl.sampler(p.u("uD"), 0); gl.sampler(p.u("uS0"), 1); gl.sampler(p.u("uS1"), 2);
        ink(p);
    }

    private void ink(Shaders.Prog p) {
        p.rgb("uInk", island.ink, Math.max(3.2f, cam.w / 185f) * (p == s.grass ? 1.7f : 1));
        // The ground takes a second pass of the tint, so that chalk, net and ball stay the palest things on it.
        p.rgb("uPaper", p == s.grass ? Island.mix(island.sheet, island.tint, island.id == 7 ? 0.2f : island.id == 6 ? 0.45f : 0.58f) : island.sheet, 0.10f);
        // People and the ball keep all their colours, so they stand out from the printed ground.
        p.rgb("uTint", island.tint, p == s.figure || p == s.ball ? 0 : 0.88f);
        p.rgb("uSpot", island.spot, 1);
    }

    /** Somebody to be drawn this frame, by the bones of their body. Call before scenery(). seat keeps everybody's blinking apart. */
    public void person(float[] body, Look l, float x, float z, int seat, float smile) { person(body, l, x, z, seat, smile, 0, 0, 0); }

    /** The same with a face to go with it: a smile, a cheer, sadness, effort, each from 0 to 1. */
    public void person(float[] body, Look l, float x, float z, int seat, float smile, float cheer, float sad, float effort) {
        if (manN >= looks.length) return;
        bones[manN] = body; looks[manN] = l; manX[manN] = x; manZ[manN] = z; mood[manN * 4] = smile; mood[manN * 4 + 1] = cheer; mood[manN * 4 + 2] = sad; mood[manN * 4 + 3] = effort; this.seat[manN++] = seat;
    }

    /** Full detail and a close shadow, for one person near the camera. */
    public void close(boolean on) { near = on; }

    /** Forgets the people gathered so far, when only their movement was wanted. */
    public void drop() { manN = 0; }

    private void shadows() {
        gl.blend(Gl.BLEND_OFF); gl.stencil(Gl.STENCIL_OFF); gl.cull(false); gl.depth(true, true);
        if (!stillFresh) {
            stillFresh = true;
            sunView(mStill, mStillT, 0, 6, 62, 150);
            gl.into(still[0]); gl.viewport(STILL, STILL); gl.clear(1, 1, 1, 1);
            gl.use(s.cast.id); gl.setMatrix(s.cast.u("uVp"), mStill);
            gl.bind(sceneBuf, SCENE); gl.drawTriangles(0, sceneN);
            gl.bind(goalBuf, SCENE); gl.drawTriangles(0, goalN);
            gl.use(s.castLeaf.id); gl.setMatrix(s.castLeaf.u("uVp"), mStill); gl.sampler(s.castLeaf.u("uD"), 0); gl.bindTexture(0, leaves);
            gl.bind(leafBuf, SCENE); gl.drawTriangles(0, leafN);
        }
        movingFresh = manN > 0;
        if (movingFresh) {
            float x0 = bx, x1 = bx, z0 = bz, z1 = bz;
            for (int i = 0; i < manN; i++) if (near || manZ[i] > -3) { x0 = Math.min(x0, manX[i]); x1 = Math.max(x1, manX[i]); z0 = Math.min(z0, manZ[i]); z1 = Math.max(z1, manZ[i]); }
            // Steps of a few metres, so the picture does not swim as people run.
            float half = near ? 9 : 6 + 4 * (float) Math.ceil(Math.max(x1 - x0, z1 - z0) * 0.62f / 4), cx = Math.round((x0 + x1) / 4) * 2, cz = Math.round((z0 + z1) / 4) * 2;
            // Close up, only what the camera has right in front of it.
            if (near) { float[] g = cam.right(); cx = Math.round((cam.x + g[2] * 6.5f) * 2) * 0.5f; cz = Math.round((cam.z - g[0] * 6.5f) * 2) * 0.5f; }
            sunView(mMove, mMoveT, cx, cz, half, near ? 24 : 70);
            gl.into(moving[0]); gl.viewport(MOVING, MOVING); gl.clear(1, 1, 1, 1);
            gl.use(s.castMan.id); gl.setMatrix(s.castMan.u("uVp"), mMove);
            for (int i = 0; i < manN; i++) {
                gl.set4v(s.castMan.u("uB"), Body.BONES * 3, bones[i]);
                parts(looks[i], near ? 0 : 1, false);
            }
            turnBall();
            gl.use(s.cast.id); gl.setMatrix(s.cast.u("uVp"), mMove);
        }
        gl.into(-1);
    }

    private void air(Shaders.Prog p) {
        Island i = island;
        p.light("uTop", i.top, i.skyK, 1); p.light("uLow", i.low, i.skyK, 1); p.light("uDisc", i.disc, 1, i.discR);
        float l = (float) Math.sqrt(1 - i.discY * i.discY);
        gl.set4(p.u("uGlow"), (float) Math.sin(i.discX) * l, i.discY, -(float) Math.cos(i.discX) * l, i.glow);
        p.light("uCl", i.cloud, i.skyK * 1.15f, i.cloudy);
        gl.set1(p.u("uTime"), calm ? 0 : time);
        gl.set4(p.u("uQ"), 1, 1, 1, i.exposure);
        gl.sampler(p.u("uD"), 0);
        ink(p);
    }

    public void scenery() {
        Island i = island;
        shadows();
        gl.viewport(cam.w, cam.h);
        gl.clear(0, 0, 0);
        gl.blend(Gl.BLEND_OFF); gl.stencil(Gl.STENCIL_OFF); gl.cull(false);
        gl.bindTexture(1, still[1]); gl.bindTexture(2, moving[1]); gl.bindTexture(0, detail);
        gl.depth(true, true);
        gl.use(s.scene.id);
        gl.setMatrix(s.scene.u("uVp"), cam.vp);
        gl.set1(s.scene.u("uTime"), calm ? 0 : time);
        light(s.scene, 1);
        gl.bind(sceneBuf, SCENE);
        gl.drawTriangles(0, sceneN);
        farSeen = behind();
        if (farSeen) { gl.bind(farBuf, SCENE); gl.drawTriangles(0, farN); }
        // Posts and net only take the players' shadows; their own would speckle them.
        gl.set4(s.scene.u("uQ"), quality > 1 ? 1 : 0, 0, movingFresh ? MOVING : 0, i.exposure);
        gl.bind(goalBuf, SCENE);
        gl.drawTriangles(0, goalN);
        if (farSeen) { gl.bind(goalFar, SCENE); gl.drawTriangles(0, goalN); }
        gl.use(s.grass.id);
        gl.setMatrix(s.grass.u("uVp"), cam.vp);
        light(s.grass, i.pitch);
        s.grass.light("uA", i.grassA, 1, 1); s.grass.light("uBb", i.grassB, 1, 1); s.grass.light("uR", i.rough, 1, 1); s.grass.light("uDirt", i.dirt, 1, i.worn);
        gl.set4(s.grass.u("uK"), i.smooth, i.dry, 0.17f, 0);
        gl.bind(groundBuf, new int[]{3});
        gl.drawTriangles(0, groundN);
        gl.use(s.sea.id);
        gl.setMatrix(s.sea.u("uVp"), cam.vp);
        air(s.sea);
        s.sea.light("uA", i.sea, i.skyK, 1); s.sea.light("uBb", i.sea2, i.skyK, 1); s.sea.light("uC2", i.foam, 1, 1); s.sea.light("uFog", i.fog, i.fogK, i.haze);
        gl.set4(s.sea.u("uEye"), cam.x, cam.y, cam.z, 0);
        gl.bind(seaBuf, new int[]{3});
        gl.drawTriangles(0, 6);
        // The sky last, only where nothing stands before it.
        gl.depth(true, false);
        gl.use(s.sky.id);
        air(s.sky);
        gl.set4(s.sky.u("uRay"), cam.tanV * cam.aspect(), cam.tanV, cam.pitch, cam.yaw);
        gl.set4(s.sky.u("uAt"), 0, 0, 0, i.stars);
        gl.bind(quad, new int[]{2});
        gl.drawTriangles(0, 3);
        gl.depth(true, true);
        gl.use(s.leaf.id);
        gl.bindTexture(0, leaves);
        gl.setMatrix(s.leaf.u("uVp"), cam.vp);
        gl.set1(s.leaf.u("uTime"), calm ? 0 : time);
        light(s.leaf, 1);
        gl.bind(leafBuf, SCENE);
        gl.drawTriangles(0, leafN);
        if (farSeen) { gl.bind(farLeafBuf, SCENE); gl.drawTriangles(0, farLeafN); }
        gl.bindTexture(0, detail);
        gl.use(s.scene.id);
        net();
        gl.bind(netBuf, SCENE);
        gl.drawTriangles(0, net.count());
        if (netFar < 0 && netFresh) netFar = turned(net);
        if (farSeen && netFar >= 0) { gl.bind(netFar, SCENE); gl.drawTriangles(0, net.count()); }
    }

    /** The net as thin strips, pushed out of shape where the ball meets it. */
    private void net() {
        if (netFresh && Math.abs(netPush) < 0.004f && Math.abs(netV) < 0.05f) return;
        netFresh = Math.abs(netPush) < 0.004f;
        net.n = 0;
        net.sway(0).surface(Mesh.GRAIN, 0, 1).color(0xFFFFFF);
        int nx = 24, ny = 9, nz = 5;
        float w = Flight.GW + 0.05f, r = 0.016f;
        float[] a = new float[3], b = new float[3];
        for (int i = 0; i <= nx; i++) for (int j = 0; j < ny; j++) strip(back(a, i / (float) nx, j / (float) ny, w), back(b, i / (float) nx, (j + 1f) / ny, w), r, 0);
        for (int j = 0; j <= ny; j++) for (int i = 0; i < nx; i++) strip(back(a, i / (float) nx, j / (float) ny, w), back(b, (i + 1f) / nx, j / (float) ny, w), 0, r);
        float h = Flight.GH;
        for (int k = -1; k <= 1; k += 2) {
            for (int j = 0; j <= ny; j++) { float y = h * j / ny, z = -1.9f + 0.9f * y / h; net.quad(k * w, y - r, 0, k * w, y - r, z, k * w, y + r, z, k * w, y + r, 0); }
            for (int i = 1; i <= nz; i++) { float z = -1.0f * i / nz; net.quad(k * w, 0, z - r, k * w, 0, z + r, k * w, h, z + r, k * w, h, z - r); }
        }
        for (int i = 0; i <= nx; i++) { float x = -w + 2 * w * i / nx; net.quad(x - r, h, 0, x + r, h, 0, x + r, h - 0.1f, -1, x - r, h - 0.1f, -1); }
        for (int i = 1; i < 4; i++) net.quad(-w, h - 0.03f * i, -0.25f * i - r, w, h - 0.03f * i, -0.25f * i - r, w, h - 0.03f * i, -0.25f * i + r, -w, h - 0.03f * i, -0.25f * i + r);
        if (netBuf < 0) netBuf = gl.buffer(net.v, net.n, true); else gl.update(netBuf, net.v, net.n);
    }

    private float[] back(float[] o, float u, float v, float w) {
        float x = -w + 2 * w * u, y = Flight.GH * v, dx = x - netX, dy = y - netY, d = (dx * dx + dy * dy) / 1.6f;
        float p = netPush * (float) Math.exp(-d) * Math.min(1, 4 * Math.min(u, 1 - u) + 0.1f) * (v > 0.97f ? 0.2f : 1);
        o[0] = x; o[1] = y; o[2] = -1.9f + 0.9f * v - p;
        return o;
    }

    private void strip(float[] a, float[] b, float rx, float ry) {
        net.quad(a[0] - rx, a[1] - ry, a[2], b[0] + (ry > 0 ? 0 : -rx), b[1] - ry, b[2], b[0] + rx, b[1] + ry, b[2], a[0] + (ry > 0 ? 0 : rx), a[1] + ry, a[2]);
    }

    // ---- People ------------------------------------------------------------------------------------------------

    private final float[] pal = new float[4 * Body.MATERIALS];

    private void colour(int slot, int c) { pal[slot * 4] = (c >> 16 & 255) / 255f; pal[slot * 4 + 1] = (c >> 8 & 255) / 255f; pal[slot * 4 + 2] = (c & 255) / 255f; }

    private static int lum(int c) { return ((c >> 16 & 255) * 3 + (c >> 8 & 255) * 6 + (c & 255)) / 10; }

    private void parts(Look l, int lod, boolean face) {
        Body b = Body.of(l.her);
        for (int j = 0; j < (face ? Body.PARTS - (lod == 1 ? 2 : 0) : Body.PARTS - 4); j++) { Body.Piece p = b.part(j, lod, l); if (p != null) p.draw(gl); }
    }

    /** Draws the people gathered by person(). */
    public void people() {
        gl.stencil(Gl.STENCIL_OFF); gl.blend(Gl.BLEND_OFF); gl.depth(true, true); gl.cull(false);
        gl.use(s.figure.id);
        gl.setMatrix(s.figure.u("uVp"), cam.vp);
        light(s.figure, island.folk);
        gl.bindTexture(0, cloth); gl.bindTexture(3, digits); gl.sampler(s.figure.u("uF"), 3); gl.bindTexture(4, detail); gl.sampler(s.figure.u("uG"), 4);
        for (int i = 0; i < manN; i++) if (cam.project(manX[i], 1, manZ[i])[2] > -1) {
            float dx = manX[i] - cam.x, dz = manZ[i] - cam.z, d = dx * dx + dz * dz;
            wear(looks[i], seat[i], 0);
            gl.set4(s.figure.u("uMood"), mood[i * 4], mood[i * 4 + 1], mood[i * 4 + 2], mood[i * 4 + 3]);
            gl.set4v(s.figure.u("uB"), Body.BONES * 3, bones[i]);
            parts(looks[i], near || quality > 1 && d < 19 * 19 ? 0 : 1, d < 30 * 30);
        }
        gl.bindTexture(0, detail);
        manN = 0;
    }

    /** Sets the shader up for one person's clothes and face. only: 0 everything, 1 the shirt alone, 2 the boots alone. */
    private void wear(Look l, int k, int only) {
        int skin = l.skin, glove = l.keeper ? 0xF4F1E8 : skin;
        colour(Body.SKIN, skin); colour(Body.ARM, l.keeper ? l.shirt : skin); colour(Body.HANDS, glove); colour(Body.SHIRT, l.shirt); colour(Body.SHORTS, l.shorts); colour(Body.SOCK, l.socks);
        colour(Body.BOOT, l.boots); colour(Body.SOLE, lum(l.boots) > 90 ? 0x2A2A32 : 0xE9E2D2); colour(Body.STUD, 0xD8D2C4); colour(Body.ACCENT, l.extra); colour(Body.LACE, 0xF4F1E8); colour(Body.HAIR, l.hair); colour(Body.EYE, 0xFFFFFF);
        colour(Body.BROW, lum(l.hair) > 170 ? Island.mix(l.hair, 0x6A5A50, 0.5f) : l.hair); colour(Body.CLOTH, l.style == Look.CAP ? 0x22385A : l.shirt2); colour(Body.PEAK, 0x1A1A22);
        gl.set4v(s.figure.u("uC"), Body.MATERIALS, pal);
        gl.set4(s.figure.u("uWear"), only, only == 0 && !near ? 1 : only == 0 ? 0.6f : 0, l.keeper ? 1 : 0, 0);
        s.figure.rgb("uKit", l.shirt2, l.pattern);
        s.figure.light("uTrim", l.trim(), 1, 1);
        s.figure.rgb("uTone", l.skin, 1);
        // Numbers in whichever of the kit's colours stands out most, else ink or paper.
        int a = l.shirt, n = Math.abs(lum(l.shorts) - lum(a)) > 95 && l.pattern == 0 ? l.shorts : lum(a) > 130 ? 0x1C2233 : 0xFFF8E8;
        s.figure.light("uInk2", n, 1, 1);
        int no = l.number;
        gl.set4(s.figure.u("uNum"), no > 9 ? no / 10 : no, no % 10, no <= 0 ? 0 : no > 9 ? 2 : 1, 0);
        float bl = (time * 0.27f + k * 0.37f) % 1f, blink = calm ? 0 : Math.max(0, 1 - Math.abs(bl - 0.03f) / 0.018f);
        // Eyes are never quite still.
        float look = calm ? 0 : 0.10f * (float) Math.sin(Math.floor(time * 0.9f + k * 0.61f) * 12.9f + k);
        gl.set4(s.figure.u("uFace"), look, blink, Body.of(l.her).eye[1], 0);
        s.figure.light("uIris", l.iris(), 1.3f, 1);
        s.figure.light("uBrow", lum(l.hair) > 170 ? Island.mix(l.hair, 0x6A5A50, 0.5f) : l.hair, 0.8f, l.beard ? 1 : 0);
    }

    private void turnBall() {
        // Drawn a third larger than life, so it is easy to follow.
        float r = 0.145f, y = Math.max(r, by + 0.03f);
        if (ball.v.length < ball0.n) ball.v = new float[ball0.n];
        float[] a = ball0.v, o = ball.v;
        for (int i = 0; i < ball0.n; i += Mesh.STRIDE) {
            for (int q = 0; q < 6; q += 3) {
                float x = a[i + q], v = a[i + q + 1], z = a[i + q + 2], k = q == 0 ? r : 1;
                o[i + q] = (q == 0 ? bx : 0) + (spin[0] * x + spin[1] * v + spin[2] * z) * k; o[i + q + 1] = (q == 0 ? y : 0) + (spin[3] * x + spin[4] * v + spin[5] * z) * k; o[i + q + 2] = (q == 0 ? bz : 0) + (spin[6] * x + spin[7] * v + spin[8] * z) * k;
            }
            System.arraycopy(a, i + 6, o, i + 6, Mesh.STRIDE - 6);
        }
        ball.n = ball0.n;
        if (ballBuf < 0) ballBuf = gl.buffer(ball.v, ball.n, true); else gl.update(ballBuf, ball.v, ball.n);
    }

    /** The ball seen faintly through whoever stands before it. */
    public void ballThrough(float a) {
        gl.blend(Gl.BLEND_ALPHA); gl.depth(false, false);
        ball(a);
        gl.blend(Gl.BLEND_OFF); gl.depth(true, true);
    }

    public void drawBall() {
        turnBall();
        ball(1);
    }

    private void ball(float seen) {
        // A dark rim first, so the ball can always be found.
        gl.use(s.ball.id);
        light(s.ball, 1);
        gl.setMatrix(s.ball.u("uVp"), cam.vp);
        s.ball.light("uA", ballBase, 1, seen); s.ball.light("uBb", ballMark, 1, ballKind);
        gl.bind(ballBuf, SCENE);
        gl.drawTriangles(0, ball.count());
    }

    // ---- Things on their own -----------------------------------------------------------------------------------

    /** Pictures of the things in the kit bag, six by six on one sheet: shirts first, then boots, then balls. */
    private int[] ward;
    public static final int WARD = 8, WARD_SIZE = 2048;

    /** Takes the pictures the first time they are wanted; returns the texture. balls: base, mark and kind of each. */
    public int wardrobe(Look[] shirts, Look[] boots, int[][] balls) {
        if (ward != null) return ward[1];
        ward = gl.target(WARD_SIZE, true);
        int cell = WARD_SIZE / WARD, was = ballSkin, b0 = ballBase, b1 = ballMark, b2 = ballKind, k = 0;
        Camera old = new Camera();
        old.x = cam.x; old.y = cam.y; old.z = cam.z; old.yaw = cam.yaw; old.pitch = cam.pitch; old.tanV = cam.tanV; old.w = cam.w; old.h = cam.h;
        float ox = bx, oy = by, oz = bz;
        gl.into(ward[0]);
        gl.viewport(WARD_SIZE, WARD_SIZE);
        gl.clear(0.93f, 0.89f, 0.80f, 0);
        gl.stencil(Gl.STENCIL_OFF); gl.blend(Gl.BLEND_OFF); gl.depth(true, true);
        gl.bindTexture(1, still[1]); gl.bindTexture(2, moving[1]);
        cam.w = cam.h = cell;
        cam.pitch = -0.06f; cam.yaw = 0;
        Man m = new Man();
        for (int kind = 0; kind < 3; kind++) for (int i = 0; i < (kind == 0 ? shirts.length : kind == 1 ? boots.length : balls.length); i++, k++) {
            gl.viewport(k % WARD * cell, k / WARD * cell, cell, cell);
            cam.tanV = kind == 0 ? 0.140f : kind == 1 ? 0.070f : 0.064f; cam.x = kind == 1 ? -0.035f : 0; cam.y = kind == 0 ? 1.41f : kind == 1 ? 0.62f : 0.38f; cam.z = 3; cam.pitch = kind == 0 ? -0.06f : kind == 1 ? -0.175f : -0.07f;
            cam.update();
            if (kind == 2) {
                ballBase = balls[i][0]; ballMark = balls[i][1]; ballKind = balls[i][2];
                ballAt(0, 0.165f, 0.3f);
                gl.bindTexture(0, detail);
                turnBall();
                gl.use(s.ball.id); light(s.ball, 1); flat(s.ball, 1.05f);
                gl.setMatrix(s.ball.u("uVp"), cam.vp);
                s.ball.light("uA", ballBase, 1, 1); s.ball.light("uBb", ballMark, 1, ballKind);
                gl.bind(ballBuf, SCENE); gl.drawTriangles(0, ball.count());
                continue;
            }
            Track way = new Track();
            m.face = (float) Math.PI + (kind == 0 ? 0.25f : 0.95f); m.mood = Man.NONE;
            way.add(m);
            Motion q = new Motion(Body.of(false), 1, 3);
            q.step(way, 0, new java.util.ArrayList<Act>(), 0, 0, 1.6f, 9);
            gl.use(s.figure.id);
            gl.setMatrix(s.figure.u("uVp"), cam.vp);
            light(s.figure, island.folk); flat(s.figure, kind == 0 ? 1.05f : 2.6f);
            // Their lines are cut in a deeper shade of their own colour, or every pair would look navy at this size.
            if (kind == 1) s.figure.rgb("uInk", Island.mix(boots[i].boots, 0x22304A, 0.62f), 8);
            gl.bindTexture(0, cloth); gl.bindTexture(3, digits); gl.sampler(s.figure.u("uF"), 3); gl.bindTexture(4, detail); gl.sampler(s.figure.u("uG"), 4);
            Look l = kind == 0 ? shirts[i] : boots[i];
            wear(l, 47, kind + 1); gl.set4(s.figure.u("uMood"), 0, 0, 0, 0);
            gl.set4v(s.figure.u("uB"), Body.BONES * 3, q.out);
            Body.of(false).part(kind == 0 ? 1 : 3, 0, l).draw(gl);
        }
        gl.into(-1);
        gl.bindTexture(0, detail);
        cam.x = old.x; cam.y = old.y; cam.z = old.z; cam.yaw = old.yaw; cam.pitch = old.pitch; cam.tanV = old.tanV; cam.w = old.w; cam.h = old.h;
        cam.update();
        bx = ox; by = oy; bz = oz;
        ballSkin = was; ballBase = b0; ballMark = b1; ballKind = b2;
        gl.viewport(cam.w, cam.h);
        return ward[1];
    }

    /** No shadows, and lines close enough together for a small picture. Boots are near the ground, where the shaders are darkest, so they get more light. */
    private void flat(Shaders.Prog p, float light) { gl.set4(p.u("uSun"), -0.42f, 0.62f, 0.66f, 0); gl.set4(p.u("uQ"), 1, 0, 0, island.exposure * light); p.rgb("uInk", 0x22304A, 5); p.rgb("uTint", 0, 0); }

    // ---- Marks and ribbons -------------------------------------------------------------------------------------

    private void rv(float x, float y, float z, float u, float v, float k, int c, float a) {
        if (ribN + 10 > rib.length) rib = java.util.Arrays.copyOf(rib, rib.length * 2);
        rib[ribN++] = x; rib[ribN++] = y; rib[ribN++] = z; rib[ribN++] = u; rib[ribN++] = v; rib[ribN++] = k;
        rib[ribN++] = (c >> 16 & 255) / 255f; rib[ribN++] = (c >> 8 & 255) / 255f; rib[ribN++] = (c & 255) / 255f; rib[ribN++] = a;
    }

    private void piece(float ax, float ay, float az, float bx, float by, float bz, float ox, float oy, float oz, float px, float py, float pz, float ua, float ub, float k, int c, float aa, float ab) {
        rv(ax - ox, ay - oy, az - oz, ua, -1, k, c, aa); rv(ax + ox, ay + oy, az + oz, ua, 1, k, c, aa); rv(bx + px, by + py, bz + pz, ub, 1, k, c, ab);
        rv(ax - ox, ay - oy, az - oz, ua, -1, k, c, aa); rv(bx + px, by + py, bz + pz, ub, 1, k, c, ab); rv(bx - px, by - py, bz - pz, ub, -1, k, c, ab);
    }

    /** A strip along a flight, facing the camera; kind 0 is the drawn ribbon. */
    public void ribbon(Flight f, int from, int to, float width, int c, float alpha, float fadeTail) { ribbon(f, from, to, width, c, alpha, fadeTail, false); }

    /** flat lays it on the grass below the flight, where the finger drew it. */
    public void ribbon(Flight f, int from, int to, float width, int c, float alpha, float fadeTail, boolean flat) {
        float u = 0;
        to = Math.min(to, f.n - 1);
        float lx = 0, ly = 0, lz = 0;
        for (int i = from; i < to; i++) {
            float ay = flat ? 0.07f : Math.max(0.07f, f.y[i] + 0.02f), by2 = flat ? 0.07f : Math.max(0.07f, f.y[i + 1] + 0.02f), dx = f.x[i + 1] - f.x[i], dy = by2 - ay, dz = f.z[i + 1] - f.z[i], d = (float) Math.sqrt(dx * dx + dy * dy + dz * dz);
            if (d < 1e-4f) continue;
            float ex = cam.x - f.x[i], ey = cam.y - ay, ez = cam.z - f.z[i];
            float ox = dy * ez - dz * ey, oy = dz * ex - dx * ez, oz = dx * ey - dy * ex, l = (float) Math.sqrt(ox * ox + oy * oy + oz * oz) + 1e-6f;
            // Keeps a steady width on screen however far away it is.
            float w = width * (0.55f + 0.022f * (float) Math.sqrt(ex * ex + ey * ey + ez * ez)) / l;
            ox *= w; oy *= w; oz *= w;
            if (i == from) { lx = ox; ly = oy; lz = oz; }
            float p = (i - from) / (float) Math.max(1, to - from), q = (i + 1 - from) / (float) Math.max(1, to - from);
            float aa = fadeTail > 0 ? Math.min(1, p / fadeTail) : 1, ab = fadeTail > 0 ? Math.min(1, q / fadeTail) : 1;
            piece(f.x[i], ay, f.z[i], f.x[i + 1], by2, f.z[i + 1], lx, ly, lz, ox, oy, oz, u, u + d, 0, c, alpha * aa, alpha * ab);
            lx = ox; ly = oy; lz = oz;
            u += d;
        }
    }

    /** Shade of the ribbon on the grass, so its height can be read. */
    public void ribbonShade(Flight f, int from, int to, float alpha) {
        for (int i = from; i < Math.min(to, f.n - 1); i++) {
            float dx = f.x[i + 1] - f.x[i], dz = f.z[i + 1] - f.z[i], d = (float) Math.sqrt(dx * dx + dz * dz);
            if (d < 1e-4f || f.y[i] < 0.3f) continue;
            float ox = -dz / d * 0.10f, oz = dx / d * 0.10f;
            piece(f.x[i], 0.03f, f.z[i], f.x[i + 1], 0.03f, f.z[i + 1], ox, 0, oz, ox, 0, oz, 0, 0.1f, 3, island.ink, alpha, alpha);
        }
    }

    public void dashes(float ax, float az, float bx, float bz, float from, int c, float a) {
        float dx = bx - ax, dz = bz - az, d = (float) Math.sqrt(dx * dx + dz * dz);
        if (d < 0.01f) return;
        float ox = -dz / d * 0.09f, oz = dx / d * 0.09f;
        piece(ax, 0.035f, az, bx, 0.035f, bz, ox, 0, oz, ox, 0, oz, from, from + d, 1, c, a, a);
    }

    public void head(float x, float z, float dx, float dz, float size, int c, float a) {
        float d = (float) Math.sqrt(dx * dx + dz * dz) + 1e-6f;
        dx = dx / d * size; dz = dz / d * size;
        rv(x + dx, 0.036f, z + dz, 0, 0, 3, c, a); rv(x - dz * 0.75f, 0.036f, z + dx * 0.75f, 0, 0, 3, c, a); rv(x + dz * 0.75f, 0.036f, z - dx * 0.75f, 0, 0, 3, c, a);
    }

    public void spot(float x, float z, float r, int c, float a, boolean ring) { disc(x, z, r, c, a, ring ? 2 : 4); }
    /** The dark there is under everybody: close round each foot, and faint below the body. Call between scenery() and the other marks. */
    public void treads() {
        for (int i = 0; i < manN; i++) {
            float dx = manX[i] - cam.x, dz = manZ[i] - cam.z;
            if (dx * dx + dz * dz > 45 * 45 || cam.project(manX[i], 0.5f, manZ[i])[2] < -1) continue;
            Body b = Body.of(looks[i].her);
            float[] m = bones[i], c = b.rest[0];
            float hx = at(m, 0, 0, c), hy = at(m, 0, 1, c), hz = at(m, 0, 2, c);
            shade(hx, hz, 1, 0, 0.62f, 0.62f, 0.34f * Math.max(0.2f, 1.25f - hy * 0.55f));
            for (int k = 0; k < 2; k++) {
                int f = k * Body.LEFT + Body.FOOT;
                c = b.rest[f];
                float x = at(m, f, 0, c), y = at(m, f, 1, c) - c[1], z = at(m, f, 2, c), fx = -m[f * 12 + 2], fz = -m[f * 12 + 10], l = (float) Math.sqrt(fx * fx + fz * fz) + 1e-4f, a = 0.80f * (1 - Math.max(0, Math.min(1, y / 0.30f)));
                if (a > 0.02f) shade(x + fx / l * 0.06f, z + fz / l * 0.06f, fx / l, fz / l, 0.24f + y * 0.3f, 0.13f + y * 0.3f, a);
            }
        }
    }
    private static float at(float[] m, int bone, int row, float[] p) { int o = bone * 12 + row * 4; return m[o] * p[0] + m[o + 1] * p[1] + m[o + 2] * p[2] + m[o + 3]; }
    private void shade(float x, float z, float ux, float uz, float l, float w, float a) {
        float y = 0.014f, ax = ux * l, az = uz * l, bx = -uz * w, bz = ux * w;
        int c = island.ink;
        rv(x - ax - bx, y, z - az - bz, -1, -1, 6, c, a); rv(x + ax - bx, y, z + az - bz, 1, -1, 6, c, a); rv(x + ax + bx, y, z + az + bz, 1, 1, 6, c, a);
        rv(x - ax - bx, y, z - az - bz, -1, -1, 6, c, a); rv(x + ax + bx, y, z + az + bz, 1, 1, 6, c, a); rv(x - ax + bx, y, z - az + bz, -1, 1, 6, c, a);
    }

    /** Hatched ground: somebody else's. */
    public void guard(float x, float z, float r, int c, float a) { disc(x, z, r, c, a, 5); }

    private void disc(float x, float z, float r, int c, float a, float k) {
        float y = 0.028f;
        rv(x - r, y, z - r, -1, -1, k, c, a); rv(x + r, y, z - r, 1, -1, k, c, a); rv(x + r, y, z + r, 1, 1, k, c, a);
        rv(x - r, y, z - r, -1, -1, k, c, a); rv(x + r, y, z + r, 1, 1, k, c, a); rv(x - r, y, z + r, -1, 1, k, c, a);
    }

    /** Sends the marks collected so far. style: ribbon pattern with its two colours. */
    public void marks(int style, int a, int b, boolean overPeople) {
        if (ribN == 0) return;
        if (ribBuf < 0) ribBuf = gl.buffer(rib, ribN, true); else gl.update(ribBuf, rib, ribN);
        gl.use(s.ribbon.id);
        gl.setMatrix(s.ribbon.u("uVp"), cam.vp);
        s.ribbon.rgb("uA", a, 1); s.ribbon.rgb("uBb", b, 1);
        gl.set4(s.ribbon.u("uT"), time, style, 0, 0);
        gl.blend(Gl.BLEND_ALPHA); gl.depth(!overPeople, false); gl.cull(false);
        gl.bind(ribBuf, SOFT);
        gl.drawTriangles(0, ribN / 10);
        gl.blend(Gl.BLEND_OFF); gl.depth(true, true);
        ribN = 0;
    }

    private void puff(float x, float y, float z, float r, int c, float a) {
        if (softN + 60 > soft.length) return;
        float[] l = {-1, -1, 1, -1, 1, 1, -1, -1, 1, 1, -1, 1};
        for (int k = 0; k < 6; k++) {
            soft[softN++] = x; soft[softN++] = y; soft[softN++] = z; soft[softN++] = l[k * 2]; soft[softN++] = l[k * 2 + 1]; soft[softN++] = r;
            soft[softN++] = (c >> 16 & 255) / 255f; soft[softN++] = (c >> 8 & 255) / 255f; soft[softN++] = (c & 255) / 255f; soft[softN++] = a;
        }
    }

    public void ballShade() {
        spot(bx, bz, 0.20f + by * 0.03f, island.ink, Math.max(0.08f, 0.30f - by * 0.04f), false);
    }

    public void particles() {
        int k = island.air;
        if (k > 0 && !calm) for (float[] a : air) {
            int c = k == 1 ? island.id == 1 ? 0xE7A9CF : 0xF9DC7A : k == 2 ? 0xFFB45E : k == 3 ? 0xE6EFEA : k == 4 ? 0xFFFFFF : 0xFFE08A;
            float al = k == 5 ? 0.35f + 0.55f * (float) Math.sin(time * 2 + a[2] * 5) : k == 3 ? 0.35f : 0.8f;
            // What drifts past right before the eye would be as big as the ball.
            al *= Math.max(0, Math.min(1, ((float) Math.sqrt((a[0] - cam.x) * (a[0] - cam.x) + (a[1] - cam.y) * (a[1] - cam.y) + (a[2] - cam.z) * (a[2] - cam.z)) - 9) / 5));
            if (al <= 0) continue;
            if (k == 3) { for (int j = 0; j < 4; j++) puff(a[0], a[1] + j * 0.09f, a[2], 0.022f, c, al); } else puff(a[0], a[1], a[2], k == 4 ? 0.06f : 0.05f, c, al);
        }
        for (int i = 0; i < bits.length; i += 9) if (bits[i + 6] > 0) puff(bits[i], bits[i + 1], bits[i + 2], bits[i + 8] * (0.6f + 0.4f * (float) Math.sin(time * 9 + i)), (int) bits[i + 7], Math.min(1, bits[i + 6] * 2));
        if (softN == 0) return;
        if (softBuf < 0) softBuf = gl.buffer(soft, softN, true); else gl.update(softBuf, soft, softN);
        gl.use(s.soft.id);
        gl.setMatrix(s.soft.u("uVp"), cam.vp);
        float[] r = cam.right();
        gl.set4(s.soft.u("uR"), r[0], r[1], r[2], 0);
        r = cam.up();
        gl.set4(s.soft.u("uU"), r[0], r[1], r[2], 0);
        gl.blend(Gl.BLEND_ALPHA); gl.depth(true, false);
        gl.bind(softBuf, SOFT);
        gl.drawTriangles(0, softN / 10);
        gl.blend(Gl.BLEND_OFF); gl.depth(true, true);
        softN = 0;
    }
}
