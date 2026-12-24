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

    /** Your colour and theirs; pennants change the first. */
    public static final int[] PENNANT = {0xFF7A59, 0x3CC9A7, 0x9A7BF0};
    public static final String[] PENNANT_NAME = {"Coral pennant", "Seafoam pennant", "Violet pennant"};
    public static final int THEIRS = 0x4A78E0;

    public World(Gl gl, Ui.Font font) {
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
                w = Math.max(w, Math.max(Math.abs(s.v[i]), Math.abs(s.v[i + 2]) * 0.8f) * 1.12f);
            }
            box[k] = new float[]{(lo + hi) / 2, Math.max((hi - lo) / 2 * 1.16f, w)};
        }
        return mesh[k][coat];
    }

    public int triangles(int k) { mesh(k, 0); return count[k][0] / 3; }

    /** Prepares for drawing single creatures over the interface. */
    public void beginPortraits() {
        gl.clearDepth();
        gl.use(sh.body);
        gl.depth(true, true);
        gl.blend(Gl.BLEND_OFF);
        gl.cull(false);
    }

    /** One creature in a square of the screen, measured in pixels from the top left. shade darkens it towards a colour. */
    public void portrait(int k, int coat, int crewColor, float cx, float cy, float size, int screenH, float yaw, float t, float attack, int shadeColor, float shade) {
        int buf = mesh(k, coat);
        float e = box[k][1];
        photo.look(0, box[k][0], 0, e / 0.2f * 1.04f, 0.32f, 0, 0.2f, 1);
        int s = Math.round(size);
        gl.viewport(Math.round(cx - size / 2), Math.round(screenH - cy - size / 2), s, s);
        gl.setMatrix(sh.bodyVp, photo.vp);
        sh.light(gl, 0, Look.STUDIO, photo, t);
        still.t = t; still.attack = attack; still.move = 0;
        rig.begin(0, 0, 0, yaw, 1, 1, 1);
        Creatures.pose(rig, k, still);
        Shaders.rgb(gl, sh.bodyCrew, crewColor, 1, 1);
        Shaders.rgb(gl, sh.bodyFlash, shadeColor, 1, shade);
        gl.set4v(sh.bodyBones, 36, rig.b);
        gl.bind(buf, Sculpt.LAYOUT);
        gl.drawTriangles(0, count[k][coat]);
    }

    public void endPortraits(int w, int h) { gl.viewport(0, 0, w, h); }

    /** Water behind the menus. */
    public void backdrop(int a, int b, float aspect) {
        gl.use(sh.back);
        gl.depth(false, false);
        gl.cull(false);
        gl.blend(Gl.BLEND_OFF);
        Shaders.rgb(gl, sh.backA, a, 1, 1);
        Shaders.rgb(gl, sh.backB, b, 1, 1);
        gl.set4(sh.backT, time, 1 / aspect, 0, 0);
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
        gl.use(sh.scene);
        gl.setMatrix(sh.sceneVp, cam.vp);
        sh.light(gl, 2, l, cam, time);
        gl.bind(sceneBuf, Sculpt.LAYOUT);
        gl.drawTriangles(0, sceneCount);
        gl.use(sh.ground);
        gl.setMatrix(sh.groundVp, cam.vp);
        sh.light(gl, 1, l, cam, time);
        Shaders.rgb(gl, sh.groundA, l.sandA, 1, 1);
        Shaders.rgb(gl, sh.groundB, l.sandB, 1, l.ripple);
        gl.bind(ground, new int[]{3});
        gl.drawTriangles(0, 6);
    }

    // ---- Creatures: collected first, then drawn as shadows and bodies ------------------------------------------------

    private static final int MAX = 260;
    private final float[][] bones = new float[MAX][];
    private final int[] kind = new int[MAX], coat = new int[MAX], crew = new int[MAX], flash = new int[MAX];
    private final float[] flashK = new float[MAX], shade = new float[MAX];
    private int n;

    /** Adds the creature whose pose is now in the rig. */
    public void add(int k, int c, int crewColor, int flashColor, float flashAmount, float shadow) {
        if (n == MAX) return;
        if (bones[n] == null) bones[n] = new float[Rig.BONES * 12];
        System.arraycopy(rig.b, 0, bones[n], 0, rig.b.length);
        kind[n] = k; coat[n] = c; crew[n] = crewColor; flash[n] = flashColor; flashK[n] = flashAmount; shade[n] = shadow;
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
        for (int i = 0; i < n; i++) {
            if (shade[i] <= 0) continue;
            Shaders.rgb(gl, sh.shadowCol, l.deep, 0.45f, 0.34f * shade[i]);
            gl.set4v(sh.shadowBones, 36, bones[i]);
            gl.bind(mesh(kind[i], coat[i]), Sculpt.LAYOUT);
            gl.drawTriangles(0, count[kind[i]][coat[i]]);
        }
        gl.stencil(Gl.STENCIL_OFF);
    }

    public void bodies() {
        gl.use(sh.body);
        gl.depth(true, true);
        gl.blend(Gl.BLEND_OFF);
        gl.cull(false);
        gl.setMatrix(sh.bodyVp, cam.vp);
        sh.light(gl, 0, Look.ALL[shore], cam, time);
        for (int i = 0; i < n; i++) {
            Shaders.rgb(gl, sh.bodyCrew, crew[i], 1, 1);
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

    /** A disc on the sand; blur softens its edge. */
    public void disc(float x, float z, float r, int c, float a, float blur) {
        quad(x, 0.02f, z, r + blur, r + blur, true, c, a, r, r, r, blur);
    }

    public void ring(float x, float z, float r, float stroke, int c, float a) {
        quad(x, 0.025f, z, r + 0.05f, r + 0.05f, true, c, a, -r, stroke, r, 0.02f);
    }

    /** A rounded box on the sand. */
    public void pad(float x, float z, float w, float h, float round, int c, float a, float blur) {
        quad(x, 0.02f, z, w + blur, h + blur, true, c, a, w, h, round, blur);
    }

    /** A rounded box facing the camera. dx moves it sideways in the picture. */
    public void bar(float x, float y, float z, float dx, float dy, float w, float h, int c, float a) {
        float[] r = cam.right, u = cam.up;
        quad(x + r[0] * dx + u[0] * dy, y + r[1] * dx + u[1] * dy, z + r[2] * dx + u[2] * dy, w + 0.02f, h + 0.02f, false, c, a, w, h, h, 0.012f);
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
