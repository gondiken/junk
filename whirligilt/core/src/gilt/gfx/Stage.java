package gilt.gfx;

import gilt.game.Platform;
import gilt.sim.Design;
import gilt.sim.Dish;
import gilt.sim.Top;

/** Draws the table, the bowls, the tops and the loose gold. */
public final class Stage {
    public static final float TRAIL = 0.24f;
    public final Platform files;
    private Gl gl;
    private int setting, top, loose;
    private int sVp, sAt, sEye, sGlow, sBase, sTops, sLamp, sAt2, sMine, sTheirs, sPatch, sBox;
    private int tVp, tTurn, tTeeth, tEye, tGlow, tBase, tCrown, tWhirl, tFade, tSecond;
    private int lVp, lEye, lGlow, lKind;
    private int light, grain, crowns, rings, signs, print, owl, blank;
    private final int[] bowlArt = new int[5], tableArt = new int[5];
    private final int[][] tops = new int[Design.ALL.length * 2][];
    private int soup, sheet, flat;
    public final Camera cam = new Camera();
    public final Camera screen = new Camera();
    private final float[] ortho = new float[16];
    public int w, h;
    public float glow = 1;
    /** Shadows: x, y, z of the edge and radius of up to six tops, in the room. */
    public final float[] shade = new float[24];
    private final float[] patch = new float[24];
    /** Mine and theirs, for lines in the bowl. */
    public final float[] mine = {1.0f, 0.72f, 0.30f, 1}, theirs = {0.62f, 0.90f, 0.86f, 0.9f};

    /** Lacquer grounds: yours is always the first. */
    public static final float[][] GROUND = {{0.62f, 0.045f, 0.03f}, {0.86f, 0.82f, 0.70f}, {0.03f, 0.26f, 0.27f}, {0.16f, 0.13f, 0.34f}, {0.10f, 0.25f, 0.12f}, {0.07f, 0.075f, 0.09f}};
    /** The second colour on the body: red gold on most, dark on the vermilion ones. */
    public static final float[][] SECOND = {{0.10f, 0.035f, 0.03f}, {0.70f, 0.20f, 0.09f}, {0.80f, 0.30f, 0.14f}, {0.80f, 0.34f, 0.16f}, {0.80f, 0.32f, 0.14f}, {0.84f, 0.30f, 0.13f}};
    public static final float[][] BOWL = {{0.030f, 0.020f, 0.017f}, {0.010f, 0.026f, 0.034f}, {0.045f, 0.014f, 0.016f}, {0.014f, 0.030f, 0.020f}, {0.024f, 0.017f, 0.040f}};
    public static final float[][] TABLE = {{0.040f, 0.027f, 0.022f}, {0.014f, 0.034f, 0.042f}, {0.060f, 0.018f, 0.020f}, {0.020f, 0.038f, 0.026f}, {0.030f, 0.022f, 0.050f}};

    public Stage(Platform p) { files = p; }

    public void created(Gl g) {
        gl = g;
        setting = g.program(Shade.SETTING_V, Shade.SETTING_F, new String[]{"aPos", "aNor", "aMore"});
        top = g.program(Shade.TOP_V, Shade.TOP_F, new String[]{"aPos", "aNor", "aMore"});
        loose = g.program(Shade.LOOSE_V, Shade.LOOSE_F, new String[]{"aPos", "aUv", "aCol"});
        sVp = g.uniform(setting, "uVp"); sAt = g.uniform(setting, "uAt"); sEye = g.uniform(setting, "uEye"); sGlow = g.uniform(setting, "uGlow"); sBase = g.uniform(setting, "uBase"); sTops = g.uniform(setting, "uTops");
        sLamp = g.uniform(setting, "uLamp"); sAt2 = g.uniform(setting, "uAt2"); sMine = g.uniform(setting, "uMine"); sTheirs = g.uniform(setting, "uTheirs"); sPatch = g.uniform(setting, "uPatch"); sBox = g.uniform(setting, "uArtBox");
        tVp = g.uniform(top, "uVp"); tTurn = g.uniform(top, "uTurn"); tTeeth = g.uniform(top, "uTeeth"); tEye = g.uniform(top, "uEye"); tGlow = g.uniform(top, "uGlow"); tBase = g.uniform(top, "uBase"); tCrown = g.uniform(top, "uCrown");
        tWhirl = g.uniform(top, "uWhirl"); tFade = g.uniform(top, "uFade"); tSecond = g.uniform(top, "uSecond");
        lVp = g.uniform(loose, "uVp"); lEye = g.uniform(loose, "uEye"); lGlow = g.uniform(loose, "uGlow"); lKind = g.uniform(loose, "uKind");
        for (int p : new int[]{setting, top, loose}) { g.use(p); g.sampler(g.uniform(p, "uLight"), 0); g.sampler(g.uniform(p, "uGrain"), 1); g.sampler(g.uniform(p, "uArt"), 2); if (p == setting) g.sampler(g.uniform(p, "uTrail"), 3); if (p == top) g.sampler(g.uniform(p, "uRings"), 3); }
        light = load("light.png", false); grain = load("grain.png", true);
        Pic c = files.picture("crowns.jpg");
        crowns = g.texture(c.w, c.h, c.rgba, false); rings = whirled(c);
        signs = load("signs.png", false); print = load("print.png", false); owl = load("owl.png", false);
        for (int i = 0; i < 5; i++) { bowlArt[i] = load("bowl" + i + ".jpg", false); tableArt[i] = load("table" + i + ".jpg", false); }
        blank = g.texture(1, 1, new byte[]{0, 0, 0, -1}, true);
        java.util.Arrays.fill(tops, null);
        soup = g.buffer(new float[9], 9, true);
        Mesh m = Mesh.sheet(0, 0, 1, 1, 0); flat = g.buffer(m.d, m.n, false);
    }

    private int load(String n, boolean repeat) { Pic p = files.picture(n); return gl.texture(p.w, p.h, p.rgba, repeat); }

    /** What each crown looks like when it whirls too fast to see: its average all the way round, one row each. */
    private int whirled(Pic c) {
        int n = 32, wide = 128; byte[] o = new byte[n * wide * 4];
        for (int k = 0; k < n; k++) for (int i = 0; i < wide; i++) {
            float r = (i + 0.5f) / wide * 0.47f * 340; int sr = 0, sg = 0, sb = 0, m = 180;
            for (int a = 0; a < m; a++) {
                int x = (int) (k % 6 * 340 + 170 + r * Math.cos(a * 2 * Math.PI / m)), y = (int) (k / 6 * 340 + 170 + r * Math.sin(a * 2 * Math.PI / m)), q = (y * c.w + x) * 4;
                sr += c.rgba[q] & 255; sg += c.rgba[q + 1] & 255; sb += c.rgba[q + 2] & 255;
            }
            int q = (k * wide + i) * 4; o[q] = (byte) (sr / m); o[q + 1] = (byte) (sg / m); o[q + 2] = (byte) (sb / m); o[q + 3] = -1;
        }
        int t = gl.texture(wide, n, o, false);
        return t;
    }

    public void begin(int w, int h, float r, float g, float b) {
        this.w = w; this.h = h;
        gl.into(-1); gl.viewport(w, h); gl.clear(r, g, b);
        cam.update(w, h);
        gl.bindTexture(0, light); gl.bindTexture(1, grain);
    }

    // ---- Table and bowls ----
    private void setting(float light2) {
        gl.use(setting); gl.setMatrix(sVp, cam.vp); gl.set4(sEye, cam.ex, cam.ey, cam.ez, 0); gl.set4(sGlow, glow, 0, 0, 0);
        gl.set4(sLamp, 0.55f, -0.45f, 0, 0); gl.set4v(sTops, 4, shade);
        gl.set4(sMine, mine[0], mine[1], mine[2], mine[3]); gl.set4(sTheirs, theirs[0], theirs[1], theirs[2], theirs[3]);
        gl.blend(Gl.BLEND_OFF); gl.cull(false); gl.stencil(Gl.STENCIL_OFF);
    }

    /** One place's sheet of table, its lower left corner at x, y. */
    public void table(int place, float x, float y, float wide, float gain, float bright) { table(place, x, y, wide, gain, bright, 0); }
    public void table(int place, float x, float y, float wide, float gain, float bright, float gold) {
        setting(1);
        gl.depth(true, true);
        float[] b = TABLE[place];
        gl.set4(sAt, x, y, Dish.TABLE_F, wide); gl.set4(sAt2, 0, 0, 1, 0); gl.set4(sBase, b[0], b[1], b[2], bright); gl.set4(sBox, 1 / 1024f, 9.0f, gain, -gold);
        java.util.Arrays.fill(patch, 0); gl.set4v(sPatch, 6, patch);
        gl.bindTexture(2, tableArt[place]); gl.bindTexture(3, blank);
        if (sheet == 0) { Mesh m = Mesh.sheet(0, 0, 1, 2, 0); sheet = gl.buffer(m.d, m.n, false); }
        gl.bind(sheet, Mesh.PARTS); gl.drawTriangles(0, 6);
    }

    /** A bowl's shape on the graphics side. */
    public static final class Bowl { public Dish dish; public int place; int buffer, corners; }
    public Bowl bowl(Dish d, int place, boolean fine) {
        Mesh m = Mesh.dish(d, fine ? 160 : 72, fine ? 44 : 18);
        Bowl b = new Bowl(); b.dish = d; b.place = place; b.corners = m.corners(); b.buffer = gl.buffer(m.d, m.n, false);
        return b;
    }
    public void free(Bowl b) { if (b != null) gl.delete(b.buffer); }

    /** How clearly the next bowl shows its lines. */
    public float lines = 1;
    public void dish(Bowl b, float x, float y, int[] trail, float gain, float bright) {
        setting(1);
        gl.depth(true, true);
        float[] c = BOWL[b.place]; Dish d = b.dish; float seen = lines; lines = 1;
        gl.set4(sAt, x, y, 0, 1); gl.set4(sAt2, x, y, TRAIL, trail == null ? 0 : seen); gl.set4(sBase, c[0], c[1], c[2], bright); gl.set4(sBox, 1 / 1024f, 9.0f, gain, d.patches);
        java.util.Arrays.fill(patch, 0);
        for (int i = 0; i < d.patches && i < 6; i++) { double a = d.patchTurn + i * 2 * Math.PI / d.patches; patch[i * 4] = (float) (d.patchAt * Math.cos(a)); patch[i * 4 + 1] = (float) (d.patchAt * Math.sin(a)); patch[i * 4 + 2] = (float) d.patchSize; patch[i * 4 + 3] = d.patchGrip < 1 ? 1 : 0; }
        gl.set4v(sPatch, 6, patch);
        gl.bindTexture(2, bowlArt[b.place]); gl.bindTexture(3, trail == null ? blank : trail[1]);
        gl.bind(b.buffer, Mesh.PARTS); gl.drawTriangles(0, b.corners);
    }

    public void noShade() { java.util.Arrays.fill(shade, 0); }
    public void shadow(int i, Top t, float x, float y) {
        shade[i * 4] = (float) (t.p[0] + t.a[0] * (t.edge - t.low)) + x; shade[i * 4 + 1] = (float) (t.p[1] + t.a[1] * (t.edge - t.low)) + y; shade[i * 4 + 2] = (float) (t.p[2] + t.a[2] * (t.edge - t.low)); shade[i * 4 + 3] = (float) t.radius;
    }

    // ---- Tops ----
    private final float[] m = new float[16];
    private int[] mesh(Design g, boolean fine) {
        int k = g.id * 2 + (fine ? 1 : 0);
        if (tops[k] == null) { Mesh q = Mesh.top(g, fine ? 72 : 32); tops[k] = new int[]{gl.buffer(q.d, q.n, false), q.corners()}; }
        return tops[k];
    }

    /**
     * Draws a top whose foot is at x, y, z with its axis along a. angle is its own turning, speed how fast it turns (radians a second).
     * With a mirror normal it draws the reflection in the lacquer below it instead.
     */
    public void top(Design g, int ground, double x, double y, double z, double[] a, double angle, double speed, float size, boolean fine, double[] mirror, float bright, float alpha) {
        double ax = a[0], ay = a[1], az = a[2], ux, uy, uz, vx, vy, vz;
        // The shortest turn from upright to a.
        if (az > -0.9999) { double k = 1 / (1 + az); ux = 1 - ax * ax * k; uy = -ax * ay * k; uz = -ax; vx = -ax * ay * k; vy = 1 - ay * ay * k; vz = -ay; }
        else { ux = 1; uy = 0; uz = 0; vx = 0; vy = -1; vz = 0; }
        double[][] c = {{ux, uy, uz}, {vx, vy, vz}, {ax, ay, az}};
        double px = x, py = y, pz = z;
        if (mirror != null) for (double[] q : c) { double s = 2 * (q[0] * mirror[0] + q[1] * mirror[1] + q[2] * mirror[2]); for (int i = 0; i < 3; i++) q[i] -= s * mirror[i]; }
        for (int i = 0; i < 3; i++) for (int j = 0; j < 3; j++) m[i * 4 + j] = (float) c[i][j];
        m[3] = m[7] = m[11] = 0; m[12] = (float) px; m[13] = (float) py; m[14] = (float) pz; m[15] = 1;
        gl.use(top); gl.setMatrix(tVp, cam.vp); gl.setMatrix(tTurn, m); gl.set4(tEye, cam.ex, cam.ey, cam.ez, 0); gl.set4(tGlow, glow, 0, 0, 0);
        // Kept a little sharper than the eye would see it, so that the crown and its direction can be made out.
        float blur = (float) Math.min(1.1, Math.abs(speed) * 0.0042), solid = (float) Math.max(0, Math.min(0.36, (Math.abs(speed) - 90) / 420));
        float[] b = GROUND[ground], s = SECOND[ground];
        gl.set4(tBase, b[0], b[1], b[2], 1); gl.set4(tSecond, s[0], s[1], s[2], 1);
        gl.set4(tTeeth, g.teeth, g.teeth == 0 ? 0 : 0.10f * (1 - 0.8f * solid), (float) angle, size);
        gl.set4(tCrown, g.id % 6 * 340 / 2048f, g.id / 6 * 340 / 2048f, 340 / 2048f, 1 / Mesh.crownRadius(g));
        gl.set4(tWhirl, (float) angle, blur * (speed < 0 ? -1 : 1), solid, (g.id + 0.5f) / 32);
        gl.set4(tFade, bright, alpha, 0, 0);
        gl.bindTexture(2, crowns); gl.bindTexture(3, rings);
        if (mirror != null) { gl.depth(false, false); gl.cull(true); gl.front(false); gl.blend(Gl.BLEND_ADD); }
        else { gl.depth(true, true); gl.cull(true); gl.front(true); if (alpha < 1) gl.blend(Gl.BLEND_ALPHA); else gl.blend(Gl.BLEND_OFF); }
        int[] q = mesh(g, fine);
        gl.bind(q[0], Mesh.PARTS); gl.drawTriangles(0, q[1]);
        gl.front(true); gl.cull(false);
    }

    /** Makes the tops of a fight smaller while the eye leaves them. */
    public float size = 1;
    private final double[] mir = new double[3];
    public void top(Design g, int ground, Top t, float x, float y, double angle, boolean fine, Dish on) {
        double fx = t.p[0] - t.a[0] * t.low, fy = t.p[1] - t.a[1] * t.low, fz = t.p[2] - t.a[2] * t.low;
        if (on != null) {
            double gap; boolean table = t.out || on.inside(fx, fy) < 0;
            if (table) { mir[0] = mir[1] = 0; mir[2] = 1; gap = fz - Dish.TABLE; } else { on.normal(fx, fy, mir); gap = (fz - on.height(fx, fy)) * mir[2]; }
            if (gap < 0.06 && gap > -0.02) {
                float k = (float) (0.30 * (1 - Math.max(0, gap) / 0.06));
                top(g, ground, fx - 2 * gap * mir[0] + x, fy - 2 * gap * mir[1] + y, fz - 2 * gap * mir[2], t.a, angle, t.spin(), size, false, mir, 0.8f, k);
            }
        } else top(g, ground, fx + x, fy + y, fz, t.a, angle, t.spin(), size, fine, null, 1, 1);
    }

    // ---- Loose things ----
    public static final int GRAINS = 0, BANDS = 1, SIGNS = 2, CROWNS = 3, PRINT = 4, OWL = 5;
    /** Draws and empties the soup: in the room, or flat on the screen in pixels from the top left. */
    public void loose(Soup s, int kind, boolean flat, boolean add, float time) {
        if (s.empty()) return;
        gl.use(loose);
        if (flat) { java.util.Arrays.fill(ortho, 0); ortho[0] = 2f / w; ortho[5] = -2f / h; ortho[10] = 1; ortho[12] = -1; ortho[13] = 1; ortho[15] = 1; gl.setMatrix(lVp, ortho); gl.depth(false, false); }
        else { gl.setMatrix(lVp, cam.vp); gl.depth(true, false); }
        gl.set4(lEye, cam.ex, cam.ey, cam.ez, 0); gl.set4(lGlow, glow, 0, 0, 0); gl.set4(lKind, kind == PRINT ? 3 : Math.min(kind, 2), time, 0, 0);
        gl.bindTexture(2, kind == CROWNS ? crowns : kind == PRINT ? print : kind == OWL ? owl : signs);
        gl.cull(false); gl.blend(add ? Gl.BLEND_ADD : Gl.BLEND_ALPHA);
        gl.update(soup, s.d, s.n); gl.bind(soup, Soup.PARTS); gl.drawTriangles(0, s.n / 9);
        s.clear();
    }

    // ---- Lines in the bowl ----
    public int[] trail(int size) { int[] t = gl.target(size, true); wipe(t, size); return t; }
    public void wipe(int[] t, int size) { gl.into(t[0]); gl.viewport(0, 0, size, size); gl.clear(0, 0, 0, 1); gl.into(-1); gl.viewport(w, h); }
    /** Adds quads (in -1..1 of the bowl's square) to the picture of lines; fade above 0 first thins out what is there. */
    public void mark(int[] t, int size, Soup s, float fade) {
        if (fade <= 0 && s.empty()) return;
        gl.into(t[0]); gl.viewport(0, 0, size, size);
        gl.use(loose); java.util.Arrays.fill(ortho, 0); ortho[0] = ortho[5] = ortho[10] = ortho[15] = 1; gl.setMatrix(lVp, ortho); gl.set4(lKind, 0, 0, 0, 0);
        gl.bindTexture(0, light); gl.bindTexture(1, grain); gl.bindTexture(2, signs); gl.depth(false, false); gl.cull(false);
        if (fade > 0) { fader.color(0, 0, 0, fade).quad(-1, -1, 1, 1, 0.5f, 0.5f, 0.5f, 0.5f); gl.blend(Gl.BLEND_ALPHA); gl.update(soup, fader.d, fader.n); gl.bind(soup, Soup.PARTS); gl.drawTriangles(0, fader.n / 9); fader.clear(); }
        if (!s.empty()) { gl.blend(Gl.BLEND_ADD); gl.update(soup, s.d, s.n); gl.bind(soup, Soup.PARTS); gl.drawTriangles(0, s.n / 9); s.clear(); }
        gl.into(-1); gl.viewport(w, h);
    }
    private final Soup fader = new Soup();
}
