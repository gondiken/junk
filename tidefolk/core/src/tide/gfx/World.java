package tide.gfx;

import tide.sim.Kind;

/** Draws the pool, creatures, marks on the sand and floating particles. */
public final class World {
    private final Gl gl;
    public final Shaders sh;
    private final int[][] mesh = new int[Kind.COUNT][2], count = new int[Kind.COUNT][2];
    private int ground, back, sceneShore = -1, sceneBuf = -1, sceneCount, backTex = -1;
    public final Camera cam = new Camera();
    public final Rig rig = new Rig();
    public int shore;
    public float time;
    private Ui.Font font;

    /** Your ink and theirs. */
    public static final int[] PENNANT = {0xCB3A1E, 0x2E7D4F, 0x8A3F8F};
    public static final String[] PENNANT_NAME = {"Vermilion ink", "Pine ink", "Plum ink"};
    public static final int THEIRS = 0x23477A;

    /** An ink as it looks on the paper of a shore: paler and brighter on dark paper. */
    public int ink(int c) { return Look.ALL[shore].night ? Ui.mix(c == THEIRS ? 0x8CC4EC : Ui.mix(c, 0xFFB090, 0.35f), 0xFFF0D8, 0.18f) : c; }

    /** Pixels per interface point, and the height of the page in points. */
    public float point = 3, height = 860;
    /** Changes a few times a second, so that brush lines seem drawn anew. */
    private float boil() { return (float) Math.floor(time * 3.5f) % 5 * 0.21f; }

    public World(Gl gl, Ui.Font font, byte[] sea) {
        try {
            java.io.InputStream z = new java.io.BufferedInputStream(new java.util.zip.InflaterInputStream(new java.io.ByteArrayInputStream(sea)), 65536);
            int size = new java.io.DataInputStream(z).readInt();
            byte[] row = new byte[size * size];
            for (int u = 1; u < 3; u++) {
                byte[] p = new byte[size * size * 4];
                for (int c = 0; c < 4; c++) {
                    new java.io.DataInputStream(z).readFully(row);
                    int was = 0;
                    for (int i = 0; i < row.length; i++) p[i * 4 + c] = (byte) (was += row[i]);
                }
                gl.detail(u, size, p);
            }
        } catch (java.io.IOException e) {
            throw new RuntimeException(e);
        }
        for (int i = 0; i < Rig.BONES; i++) for (int r = 0; r < 3; r++) same[i * 12 + r * 5] = 1;
        this.gl = gl;
        this.font = font;
        sh = new Shaders(gl);
        float[] g = new float[6 * 3 * 1];
        float e = 34;
        float[] q = {-e, 0, e, e, 0, e, e, 0, -e, -e, 0, e, e, 0, -e, -e, 0, -e};
        System.arraycopy(q, 0, g, 0, 18);
        ground = gl.buffer(g, 18, false);
        back = gl.buffer(new float[]{-1, -1, 0, 3, -1, 0, -1, 3, 0}, 9, false);
    }

    private final float[] same = new float[Rig.BONES * 12];
    private final float[][] box = new float[Kind.COUNT][];
    private final Camera photo = new Camera();
    private final Creatures.State still = new Creatures.State();

    private int mesh(int k, int coat) {
        if (count[k][coat] == 0) {
            Sculpt s = Creatures.build(k, coat);
            mesh[k][coat] = gl.buffer(s.v, s.n, false);
            count[k][coat] = s.n / Sculpt.STRIDE;
            float lo = 9, hi = -9, w = 0;
            for (int i = 0; i < s.n; i += Sculpt.STRIDE) {
                lo = Math.min(lo, s.v[i + 1]);
                hi = Math.max(hi, s.v[i + 1]);
                w = Math.max(w, (float) Math.hypot(s.v[i], s.v[i + 2]) * 1.04f);
            }
            box[k] = new float[]{(lo + hi) / 2, Math.max((hi - lo) / 2 * 1.16f, w)};
        }
        return mesh[k][coat];
    }

    public int triangles(int k) { mesh(k, 0); return count[k][0] / 3; }

    /** Prepares for drawing single creatures over the interface. */
    public void beginPortraits() {
        gl.clearDepth();
        gl.depth(true, true);
        gl.blend(Gl.BLEND_OFF);
        gl.cull(false);
    }

    /** One creature in a square of the screen, measured in pixels from the top left. shade darkens it towards a colour. */
    public void portrait(int k, int coat, int crewColor, float cx, float cy, float size, int screenH, float yaw, float t, float attack, int shadeColor, float shade, boolean sheet) {
        int buf = mesh(k, coat);
        float e = box[k][1];
        photo.look(0, box[k][0], 0, e / 0.2f * 1.04f, k == Kind.STAR ? 0.95f : k == Kind.TURTLE || k == Kind.SLUG ? 0.5f : 0.32f, 0, 0.2f, 1);
        int s = Math.round(size);
        gl.viewport(Math.round(cx - size / 2), Math.round(screenH - cy - size / 2), s, s);
        still.t = t; still.attack = attack; still.move = 0;
        rig.begin(0, 0, 0, yaw, 1, 1, 1);
        Creatures.pose(rig, k, still);
        Look l = sheet ? Look.SHEET : Look.ALL[shore];
        gl.use(sh.line);
        gl.setMatrix(sh.lineVp, photo.vp);
        gl.set4(sh.lineSize, 2.2f * point / size, 1, 6.5f, 0.012f);
        Shaders.rgb(gl, sh.lineCol, Ui.mix(l.ink, shadeColor, shade), 1, 0.35f);
        gl.set4v(sh.lineBones, 36, rig.b);
        gl.bind(buf, Sculpt.LAYOUT);
        gl.drawTriangles(0, count[k][coat]);
        gl.use(sh.body);
        gl.setMatrix(sh.bodyVp, photo.vp);
        sh.page(gl, 0, l, 1 / point, height, t);
        gl.set4(sh.bodyCrew, coat, 0, 0, 0);
        Shaders.rgb(gl, sh.bodyInk, sheet ? crewColor : ink(crewColor), 1, 1);
        Shaders.rgb(gl, sh.bodyFlash, shadeColor, 1, shade);
        gl.set4v(sh.bodyBones, 36, rig.b);
        gl.drawTriangles(0, count[k][coat]);
    }

    public void endPortraits(int w, int h) { gl.viewport(0, 0, w, h); }

    /** The page behind the menus. */
    public void backdrop() {
        gl.use(sh.back);
        gl.depth(false, false);
        gl.cull(false);
        gl.blend(Gl.BLEND_OFF);
        sh.page(gl, 3, Look.ALL[shore], 1 / point, height, time);
        gl.bind(back, new int[]{3});
        gl.drawTriangles(0, 3);
    }

    public void floor() {
        Look l = Look.ALL[shore];
        gl.depth(true, true);
        gl.blend(Gl.BLEND_OFF);
        gl.cull(false);
        if (sceneShore != shore) {
            if (sceneBuf >= 0) gl.delete(sceneBuf);
            Sculpt s = Scenery.build(shore);
            sceneBuf = gl.buffer(s.v, s.n, false);
            sceneCount = s.n / Sculpt.STRIDE;
            sceneShore = shore;
        }
        gl.use(sh.line);
        gl.setMatrix(sh.lineVp, cam.vp);
        gl.set4(sh.lineSize, 3.4f * point / (height * point), cam.aspect, 2.1f, 0.0012f);
        Shaders.rgb(gl, sh.lineCol, l.ink, 1, 0.16f);
        gl.set4v(sh.lineBones, 36, same);
        gl.bind(sceneBuf, Sculpt.LAYOUT);
        gl.drawTriangles(0, sceneCount);
        gl.use(sh.scene);
        gl.setMatrix(sh.sceneVp, cam.vp);
        sh.page(gl, 2, l, 1 / point, height, time);
        gl.drawTriangles(0, sceneCount);
        gl.use(sh.ground);
        gl.setMatrix(sh.groundVp, cam.vp);
        sh.page(gl, 1, l, 1 / point, height, time);
        gl.bind(ground, new int[]{3});
        gl.drawTriangles(0, 6);
    }

    // ---- Creatures: collected first, then drawn as shadows and bodies ------------------------------------------------

    private static final int MAX = 260;
    private final float[][] bones = new float[MAX][];
    private final int[] kind = new int[MAX], coat = new int[MAX], crew = new int[MAX], flash = new int[MAX];
    private final float[] flashK = new float[MAX], shade = new float[MAX], fresh = new float[MAX];
    private int n;

    /** Adds the creature whose pose is now in the rig. */
    public void add(int k, int c, int crewColor, int flashColor, float flashAmount, float shadow) { add(k, c, crewColor, flashColor, flashAmount, shadow, 1); }

    /** print below 1 is a fading mark on the paper, without an outline. */
    public void add(int k, int c, int crewColor, int flashColor, float flashAmount, float shadow, float print) {
        if (n == MAX) return;
        if (bones[n] == null) bones[n] = new float[Rig.BONES * 12];
        System.arraycopy(rig.b, 0, bones[n], 0, rig.b.length);
        kind[n] = k; coat[n] = c; crew[n] = crewColor; flash[n] = flashColor; flashK[n] = flashAmount; shade[n] = shadow; fresh[n] = print;
        n++;
    }

    public void shadows() {
        Look l = Look.ALL[shore];
        gl.use(sh.shadow);
        gl.depth(true, false);
        gl.cull(false);
        gl.blend(Gl.BLEND_ALPHA);
        gl.stencil(Gl.STENCIL_ONCE);
        gl.setMatrix(sh.shadowVp, cam.vp);
        gl.set4(sh.shadowSun, l.sx, l.sy, l.sz, 0);
        // Rocks and plants first; they stand still.
        Shaders.rgb(gl, sh.shadowCol, l.night ? 0x060B1C : l.ink, 1, l.night ? 0.42f : 0.15f);
        gl.set4v(sh.shadowBones, 36, same);
        gl.bind(sceneBuf, Sculpt.LAYOUT);
        gl.drawTriangles(0, sceneCount);
        for (int i = 0; i < n; i++) {
            if (shade[i] <= 0) continue;
            Shaders.rgb(gl, sh.shadowCol, l.night ? 0x060B1C : l.ink, 1, (l.night ? 0.45f : 0.17f) * shade[i]);
            gl.set4v(sh.shadowBones, 36, bones[i]);
            gl.bind(mesh(kind[i], coat[i]), Sculpt.LAYOUT);
            gl.drawTriangles(0, count[kind[i]][coat[i]]);
        }
        gl.stencil(Gl.STENCIL_OFF);
    }

    public void bodies() {
        Look l = Look.ALL[shore];
        gl.depth(true, true);
        gl.blend(Gl.BLEND_OFF);
        gl.cull(false);
        gl.use(sh.line);
        gl.setMatrix(sh.lineVp, cam.vp);
        gl.set4(sh.lineSize, 3.0f / height, cam.aspect, 6.5f + boil(), 0.0024f);
        Shaders.rgb(gl, sh.lineCol, l.ink, 1, 0.35f);
        for (int i = 0; i < n; i++) {
            if (fresh[i] < 1) continue;
            gl.set4v(sh.lineBones, 36, bones[i]);
            gl.bind(mesh(kind[i], coat[i]), Sculpt.LAYOUT);
            gl.drawTriangles(0, count[kind[i]][coat[i]]);
        }
        gl.use(sh.body);
        gl.setMatrix(sh.bodyVp, cam.vp);
        sh.page(gl, 0, l, 1 / point, height, time);
        for (int i = 0; i < n; i++) {
            gl.set4(sh.bodyCrew, coat[i], 0, 0, 0);
            Shaders.rgb(gl, sh.bodyInk, ink(crew[i]), 1, fresh[i]);
            Shaders.rgb(gl, sh.bodyFlash, flash[i], 1, flashK[i]);
            gl.set4v(sh.bodyBones, 36, bones[i]);
            gl.bind(mesh(kind[i], coat[i]), Sculpt.LAYOUT);
            gl.drawTriangles(0, count[kind[i]][coat[i]]);
        }
        n = 0;
    }

    // ---- Marks: rounded shapes and text in the world -----------------------------------------------------------------

    private static final int[] MARK = {3, 2, 4, 4};
    private float[] mv = new float[13 * 6 * 400];
    private int mn, mb = -1;

    private void m(float x, float y, float z, float lx, float ly, int c, float a, float s0, float s1, float s2, float s3) {
        if (mn + 13 > mv.length) mv = java.util.Arrays.copyOf(mv, mv.length * 2);
        mv[mn++] = x; mv[mn++] = y; mv[mn++] = z; mv[mn++] = lx; mv[mn++] = ly;
        mv[mn++] = (c >> 16 & 255) / 255f; mv[mn++] = (c >> 8 & 255) / 255f; mv[mn++] = (c & 255) / 255f; mv[mn++] = a;
        mv[mn++] = s0; mv[mn++] = s1; mv[mn++] = s2; mv[mn++] = s3;
    }

    private void quad(float cx, float cy, float cz, float w, float h, boolean flat, int c, float a, float s0, float s1, float s2, float s3) {
        float[] r = cam.right, u = cam.up;
        for (int i = 0; i < 6; i++) {
            float x = i == 0 || i == 3 || i == 5 ? -w : w, y = i < 2 || i == 3 ? -h : h;
            if (flat) m(cx + x, cy, cz - y, x, y, c, a, s0, s1, s2, s3);
            else m(cx + r[0] * x + u[0] * y, cy + r[1] * x + u[1] * y, cz + r[2] * x + u[2] * y, x, y, c, a, s0, s1, s2, s3);
        }
    }

    /** A drop of ink that has spread on the paper. */
    public void blot(float x, float z, float r, int c, float a, float seed) { quad(x, 0.02f, z, r * 1.45f, r * 1.45f, true, c, a, r, r, seed, 50); }

    /** A ring in one turn of the brush; drawn goes from 0 to 1. */
    public void ring(float x, float z, float r, float stroke, int c, float a, float seed, float drawn) {
        quad(x, 0.025f, z, r + stroke, r + stroke, true, c, a, r, stroke, seed, 30 + Math.max(0, Math.min(0.999f, drawn)));
    }

    /** One brush stroke on the ground. */
    public void stroke(float x, float z, float w, float h, int c, float a, float seed, float drawn) {
        quad(x, 0.02f, z, w, h, true, c, a, w, h, seed, 10 + Math.max(0, Math.min(0.999f, drawn)));
    }

    /** A stroke facing the camera. dx moves it sideways in the picture. */
    public void bar(float x, float y, float z, float dx, float dy, float w, float h, int c, float a, float seed) {
        float[] r = cam.right, u = cam.up;
        quad(x + r[0] * dx + u[0] * dy, y + r[1] * dx + u[1] * dy, z + r[2] * dx + u[2] * dy, w, h, false, c, a, w, h, seed, 10.999f);
    }

    /** A small stamped seal facing the camera. */
    public void seal(float x, float y, float z, float dx, float r, int c, float a) {
        float[] q = cam.right;
        quad(x + q[0] * dx, y + q[1] * dx, z + q[2] * dx, r * 1.1f, r * 1.1f, false, c, a, r, r, 0.3f, 40);
    }

    /** A brush line through the water from one point to another, turned towards the camera. */
    public void streak(float x0, float y0, float z0, float x1, float y1, float z1, float w, int c, float a, float seed) {
        float dx = x1 - x0, dy = y1 - y0, dz = z1 - z0, l = (float) Math.sqrt(dx * dx + dy * dy + dz * dz);
        if (l < 0.001f) return;
        float[] r = cam.right, u = cam.up;
        // Across the line, in the plane of the picture.
        float px = (dx * r[0] + dy * r[1] + dz * r[2]) / l, py = (dx * u[0] + dy * u[1] + dz * u[2]) / l, q = (float) Math.sqrt(px * px + py * py) + 0.0001f;
        float sx = (-py * r[0] + px * u[0]) / q * w, sy = (-py * r[1] + px * u[1]) / q * w, sz = (-py * r[2] + px * u[2]) / q * w;
        for (int i = 0; i < 6; i++) {
            boolean far = i == 1 || i == 2 || i == 4;
            float k = i < 2 || i == 3 ? -1 : 1;
            m((far ? x1 : x0) + sx * k, (far ? y1 : y0) + sy * k, (far ? z1 : z0) + sz * k, far ? l / 2 : -l / 2, w * k, c, a, l / 2, w, seed, 10.999f);
        }
    }

    public void marks(boolean onSand) {
        if (mn == 0) return;
        if (mb < 0) mb = gl.buffer(mv, mn, true);
        else gl.update(mb, mv, mn);
        gl.use(sh.decal);
        gl.depth(onSand, false);
        gl.cull(false);
        gl.blend(Gl.BLEND_ALPHA);
        gl.setMatrix(sh.decalVp, cam.vp);
        gl.set4(sh.decalUnit, 34, 0, 0, 0);
        gl.bind(mb, MARK);
        gl.drawTriangles(0, mn / 13);
        mn = 0;
    }

    // ---- Particles ------------------------------------------------------------------------------------------------------

    private static final int[] SOFT = {3, 4, 4};
    private float[] pv = new float[11 * 6 * 700];
    private int pn, pb = -1;

    /** style: 0 soft, 1 bubble, 2 drop. */
    public void sprite(float x, float y, float z, float size, int c, float a, int style) {
        if (pn + 66 > pv.length) pv = java.util.Arrays.copyOf(pv, pv.length * 2);
        for (int i = 0; i < 6; i++) {
            pv[pn++] = x; pv[pn++] = y; pv[pn++] = z;
            pv[pn++] = i == 0 || i == 3 || i == 5 ? -1 : 1; pv[pn++] = i < 2 || i == 3 ? -1 : 1; pv[pn++] = size; pv[pn++] = style;
            pv[pn++] = (c >> 16 & 255) / 255f; pv[pn++] = (c >> 8 & 255) / 255f; pv[pn++] = (c & 255) / 255f; pv[pn++] = a;
        }
    }

    public void sprites() {
        if (pn == 0) return;
        if (pb < 0) pb = gl.buffer(pv, pn, true);
        else gl.update(pb, pv, pn);
        gl.use(sh.soft);
        gl.depth(true, false);
        gl.cull(false);
        gl.blend(Gl.BLEND_ALPHA);
        gl.setMatrix(sh.softVp, cam.vp);
        gl.set4(sh.softRight, cam.right[0], cam.right[1], cam.right[2], 0);
        gl.set4(sh.softUp, cam.up[0], cam.up[1], cam.up[2], 0);
        gl.bind(pb, SOFT);
        gl.drawTriangles(0, pn / 11);
        pn = 0;
    }
}
