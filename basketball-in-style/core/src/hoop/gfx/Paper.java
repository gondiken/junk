package hoop.gfx;

import hoop.M;

/** Lays painted, cut paper on the screen, sheet over sheet. Everything in the game is drawn with it. */
public final class Paper {
    private static final int FLOATS = 14;
    private static final int[] SIZES = {3, 2, 4, 4, 1};
    /** What a corner belongs to. */
    private static final float SHEET = 0, FLOOR = 1, SHADE = 2;

    private static final String VERTEX = "attribute vec3 p; attribute vec2 u; attribute vec4 c; attribute vec4 e; attribute float k;"
        + "varying vec2 vu; varying vec4 vc; varying vec4 ve; varying float vk;"
        + "void main() { gl_Position = vec4(p.xy, 0.0, p.z); vu = u; vc = c; ve = e; vk = k; }";
    // ve: distance in from the cut in pixels, the way the cut faces, and how soft or how thick it is.
    private static final String FRAGMENT = "precision highp float; varying vec2 vu; varying vec4 vc; varying vec4 ve; varying float vk;"
        + "uniform sampler2D paper; uniform sampler2D shade; uniform vec2 screen; uniform vec4 light;"
        + "void main() {"
        + " if (vk > 1.5) { float s = smoothstep(-ve.w, ve.w, ve.x) * vc.a; gl_FragColor = vec4(vc.rgb * s, s); return; }"
        + " vec4 t = texture2D(paper, vu); vec4 t2 = texture2D(paper, vu * 0.23 + 0.37);"
        + " float a = clamp(ve.x + 0.5, 0.0, 1.0) * vc.a;"
        + " vec3 c = vc.rgb; float stroke = t.g - 0.5, slow = t2.b - 0.5, tooth = t.r - 0.5;"
        + " c *= 1.0 + stroke * 0.30 + slow * 0.20; c += tooth * 0.10 + stroke * 0.035;"
        + " c = mix(c, c * c * (3.0 - 2.0 * c), 0.10);"
        + " float rim = 1.0 - smoothstep(ve.w * 0.45, ve.w, ve.x); float lit = dot(ve.yz, vec2(-0.55, -0.83));"
        + " c = mix(c, vec3(1.0, 0.985, 0.95), rim * max(lit, 0.0) * 0.62); c *= 1.0 - rim * max(-lit, 0.0) * 0.30;"
        + " if (vk > 0.5) { float s = texture2D(shade, gl_FragCoord.xy / screen).r; c = mix(c, c * light.rgb, s * light.a); }"
        + " gl_FragColor = vec4(clamp(c, 0.0, 1.0) * a, a); }";

    public final Gl gl;
    private final int program, uPaper, uShade, uScreen, uLight, buffer, sheet;
    private float[] v = new float[FLOATS * 12000];
    private short[] ix = new short[60000];
    /** Floats and corner numbers waiting to be drawn. */
    private int n, m;
    private int[] shadeTarget;
    public int w = 1, h = 1;
    /** For flat things, such as signs and words: pixels to a unit, and the thickness of a cut edge in pixels. */
    public float edge = 2.2f;
    /** Colour of shadows on the floor, and how deep they are. */
    public float shadeR = 0.35f, shadeG = 0.33f, shadeB = 0.62f, shadeA = 0.75f;
    /** Everything drawn is this see-through. */
    public float alpha = 1;
    private float kind = SHEET;
    public int corners;

    public Paper(Gl gl) {
        this.gl = gl;
        program = gl.program(VERTEX, FRAGMENT, new String[]{"p", "u", "c", "e", "k"});
        uPaper = gl.uniform(program, "paper");
        uShade = gl.uniform(program, "shade");
        uScreen = gl.uniform(program, "screen");
        uLight = gl.uniform(program, "light");
        buffer = gl.buffer();
        int[] s = new int[2];
        byte[] b = Assets.source.picture("paper.png", s);
        sheet = gl.texture(s[0], s[1], b, true);
    }

    public void size(int w, int h) {
        if (shadeTarget != null) gl.dropTarget(shadeTarget);
        this.w = w;
        this.h = h;
        shadeTarget = gl.target(w / 2, h / 2);
        edge = Math.max(1.2f, h / 1080f * 2.2f);
    }

    public void begin(int background) {
        n = m = 0;
        corners = 0;
        gl.into(null);
        gl.viewport(w, h);
        gl.sheet(0);
        gl.window(0, 0, 0, 0);
        gl.blend(Gl.ALPHA);
        gl.clear((background >> 16 & 255) / 255f, (background >> 8 & 255) / 255f, (background & 255) / 255f, 1);
    }

    /** From here to {@link #shadowsDone} shapes are shadows, kept aside until the floor is laid. */
    public void shadows() {
        flush();
        gl.into(shadeTarget);
        gl.viewport(w / 2, h / 2);
        gl.clear(0, 0, 0, 0);
        gl.blend(Gl.MOST);
    }

    public void shadowsDone() {
        flush();
        gl.into(null);
        gl.viewport(w, h);
        gl.blend(Gl.ALPHA);
    }

    public void flush() {
        if (n == 0) return;
        gl.use(program);
        gl.sampler(uPaper, 0);
        gl.sampler(uShade, 1);
        gl.set2(uScreen, w, h);
        gl.set4(uLight, shadeR, shadeG, shadeB, shadeA);
        gl.bindTexture(0, sheet);
        gl.bindTexture(1, kind == SHADE ? sheet : shadeTarget[1]);
        gl.draw(buffer, v, n, SIZES, ix, m);
        corners += n / FLOATS;
        n = m = 0;
    }

    /** See {@link Gl#sheet}. */
    public void sheet(int mark) {
        flush();
        gl.sheet(mark);
    }

    public void window(float x, float y, float ww, float hh) {
        flush();
        gl.window(Math.round(x), Math.round(h - y - hh), Math.round(ww), Math.round(hh));
    }

    public void floor(boolean on) {
        float k = on ? FLOOR : SHEET;
        if (k != kind) flush();
        kind = k;
    }

    // ---- One shape: corners placed first, then laid down --------------------------------------------------------

    private float[] sx = new float[256], sy = new float[256], sw = new float[256], tu = new float[256], tv = new float[256], nx = new float[256], ny = new float[256];

    private void room(int k) {
        if (k <= sx.length) return;
        int m = k + 64;
        sx = new float[m];
        sy = new float[m];
        sw = new float[m];
        tu = new float[m];
        tv = new float[m];
        nx = new float[m];
        ny = new float[m];
    }

    /** Sets corner i: pixels from the top left, how far away, and its place on the painted sheet. */
    public void put(int i, float x, float y, float d, float u, float vv) {
        room(i + 1);
        sx[i] = x;
        sy[i] = y;
        sw[i] = d;
        tu[i] = u;
        tv[i] = vv;
    }

    private void out(float x, float y, float d, float u, float t, float r, float g, float b, float a, float e, float mx, float my, float soft, float k) {
        if (n + FLOATS > v.length) v = java.util.Arrays.copyOf(v, v.length * 2);
        float[] q = v;
        int i = n;
        q[i] = (x / w * 2 - 1) * d;
        q[i + 1] = (1 - y / h * 2) * d;
        q[i + 2] = d;
        q[i + 3] = u;
        q[i + 4] = t;
        q[i + 5] = r;
        q[i + 6] = g;
        q[i + 7] = b;
        q[i + 8] = a;
        q[i + 9] = e;
        q[i + 10] = mx;
        q[i + 11] = my;
        q[i + 12] = soft;
        q[i + 13] = k;
        n += FLOATS;
    }

    private void normals(Cut c) {
        int start = 0;
        for (int end : c.end) {
            float area = 0;
            for (int i = start, j = end - 1; i < end; j = i++) area += sx[j] * sy[i] - sx[i] * sy[j];
            // Outlines run the other way on a screen that counts downwards; a mirrored shape runs back again.
            float s = area > 0 ? 1 : -1;
            if (start > 0) s = first;
            else first = s;
            for (int i = start; i < end; i++) {
                int a = i == start ? end - 1 : i - 1, b = i == end - 1 ? start : i + 1;
                float ax = sx[i] - sx[a], ay = sy[i] - sy[a], bx = sx[b] - sx[i], by = sy[b] - sy[i], la = M.len(ax, ay), lb = M.len(bx, by);
                if (la < 1e-4f) la = 1;
                if (lb < 1e-4f) lb = 1;
                float mx = (ay / la + by / lb) * s, my = (-ax / la - bx / lb) * s, m = M.len(mx, my);
                if (m < 1e-4f) { mx = 0; my = -1; m = 1; }
                nx[i] = mx / m;
                ny[i] = my / m;
            }
            start = end;
        }
    }
    private float first;

    /** Lays the shape whose corners were put, in a colour, 0xRRGGBB. */
    public void lay(Cut c, int color, float a) { lay(c, color, a, edge); }

    public void lay(Cut c, int color, float a, float thick) {
        a *= alpha;
        if (a <= 0.003f) return;
        normals(c);
        float r = (color >> 16 & 255) / 255f, g = (color >> 8 & 255) / 255f, b = (color & 255) / 255f, in = thick;
        join(c);
        for (int i = 0; i < c.x.length; i++) {
            out(sx[i] - nx[i] * in, sy[i] - ny[i] * in, sw[i], tu[i], tv[i], r, g, b, a, in, nx[i], ny[i], thick, kind);
            out(sx[i] + nx[i], sy[i] + ny[i], sw[i], tu[i], tv[i], r, g, b, a, -1, nx[i], ny[i], thick, kind);
        }
    }

    /** Numbers the corners of a shape: even ones lie inside the cut, odd ones outside; between them runs the edge. */
    private void join(Cut c) {
        int k = c.x.length;
        if (n / FLOATS + 2 * k > 65000) flush();
        int need = m + c.tri.length + k * 6, at = n / FLOATS;
        if (need > ix.length) ix = java.util.Arrays.copyOf(ix, need * 2);
        for (int i : c.tri) ix[m++] = (short) (at + 2 * i);
        int start = 0;
        for (int end : c.end) {
            for (int i = start, j = end - 1; i < end; j = i++) {
                int a = at + 2 * j, b = at + 2 * i;
                ix[m++] = (short) a;
                ix[m++] = (short) b;
                ix[m++] = (short) (b + 1);
                ix[m++] = (short) a;
                ix[m++] = (short) (b + 1);
                ix[m++] = (short) (a + 1);
            }
            start = end;
        }
    }

    /** The shadow of the shape whose corners were put, moved by (dx, dy) pixels and soft for this many pixels to each side. */
    public void shade(Cut c, float dx, float dy, float soft, int color, float a) {
        a *= alpha;
        if (a <= 0.003f) return;
        normals(c);
        soft = Math.max(0.6f, soft);
        float r = (color >> 16 & 255) / 255f, g = (color >> 8 & 255) / 255f, b = (color & 255) / 255f, in = soft * 0.6f;
        join(c);
        for (int i = 0; i < c.x.length; i++) {
            out(sx[i] + dx - nx[i] * in, sy[i] + dy - ny[i] * in, sw[i], 0, 0, r, g, b, a, in, 0, 0, soft, SHADE);
            out(sx[i] + dx + nx[i] * soft, sy[i] + dy + ny[i] * soft, sw[i], 0, 0, r, g, b, a, -soft, 0, 0, soft, SHADE);
        }
    }

    // ---- Ways to place a shape ----------------------------------------------------------------------------------

    /** How much of the painted sheet a metre covers. */
    private static final float GRAIN = 0.42f;

    /** Places a shape flat on the screen: centre and size in pixels, turned by a. The paint keeps its size whatever the shape's. */
    public void flat(Cut c, float x, float y, float size, float turn, int seed) { flat(c, x, y, size, size, turn, seed); }

    public void flat(Cut c, float x, float y, float sizeX, float sizeY, float turn, int seed) {
        float cs = M.cos(turn), sn = M.sin(turn), k = 1.15f / h, ou = M.hash(seed, 3), ov = M.hash(seed, 4);
        room(c.x.length);
        for (int i = 0; i < c.x.length; i++) {
            float a = c.x[i] * sizeX, b = -c.y[i] * sizeY;
            put(i, x + a * cs - b * sn, y + a * sn + b * cs, 1, a * k + ou, b * k + ov);
        }
    }

    /** Places a shape on court: its middle, and where one unit to its right and one unit up lead. False if any of it is behind the eye. */
    public boolean stand(Cut c, Eye e, float x, float y, float z, float rx, float ry, float rz, float ux, float uy, float uz, int seed) {
        float ou = M.hash(seed, 3), ov = M.hash(seed, 4), lr = M.len(rx, ry, rz) * GRAIN, lu = M.len(ux, uy, uz) * GRAIN;
        room(c.x.length);
        for (int i = 0; i < c.x.length; i++) {
            float a = c.x[i], b = c.y[i];
            if (!e.see(x + rx * a + ux * b, y + ry * a + uy * b, z + rz * a + uz * b)) return false;
            put(i, e.px, e.py, e.depth, a * lr + ou, -b * lu + ov);
        }
        return true;
    }

    /** Lies on the floor, its top towards the hoop. */
    public boolean lie(Cut c, Eye e, float x, float z, float size, float turn, int seed) {
        float cs = M.cos(turn) * size, sn = M.sin(turn) * size;
        return stand(c, e, x, 0, z, cs, 0, sn, sn, 0, -cs, seed);
    }

    /** Stands upright facing the court, its foot at (x, y, z). */
    public boolean upright(Cut c, Eye e, float x, float y, float z, float sx, float sy, float lean, int seed) {
        float cs = M.cos(lean), sn = M.sin(lean);
        return stand(c, e, x, y, z, cs * sx, -sn * sx, 0, sn * sy, cs * sy, 0, seed);
    }

    /** Whether any of the first k corners put could be on the screen. */
    public boolean within(int k) {
        float x0 = 1e9f, x1 = -1e9f, y0 = 1e9f, y1 = -1e9f;
        for (int i = 0; i < k; i++) { x0 = Math.min(x0, sx[i]); x1 = Math.max(x1, sx[i]); y0 = Math.min(y0, sy[i]); y1 = Math.max(y1, sy[i]); }
        return x1 > -20 && x0 < w + 20 && y1 > -20 && y0 < h + 20;
    }

    private final java.util.HashMap<Integer, Cut> ribbons = new java.util.HashMap<Integer, Cut>();

    /** A strip cut along a line of n places on the screen: x, y, distance for each; wide in pixels at each end. */
    public void ribbon(float[] q, int n, float from, float to, int color, float a) {
        Cut c = ribbons.get(n);
        if (c == null) {
            int[] t = new int[(n - 1) * 6];
            for (int i = 0, k = 0; i < n - 1; i++) {
                int b = i + 1, d = 2 * n - 1 - i, e = d - 1;
                t[k++] = i; t[k++] = b; t[k++] = d;
                t[k++] = b; t[k++] = e; t[k++] = d;
            }
            c = new Cut(new float[2 * n], new float[2 * n], new int[]{2 * n}, t);
            ribbons.put(n, c);
        }
        for (int i = 0; i < n; i++) {
            int p0 = Math.max(0, i - 1) * 3, p1 = Math.min(n - 1, i + 1) * 3;
            float dx = q[p1] - q[p0], dy = q[p1 + 1] - q[p0 + 1], l = Math.max(1e-3f, M.len(dx, dy)), w2 = M.lerp(from, to, i / (float) (n - 1)) / 2;
            float mx = -dy / l * w2, my = dx / l * w2, u = i * .02f, x = q[i * 3], y = q[i * 3 + 1], d = q[i * 3 + 2];
            put(i, x + mx, y + my, d, u, .1f);
            put(2 * n - 1 - i, x - mx, y - my, d, u, .13f);
        }
        lay(c, color, a, Math.min(edge, Math.max(from, to) * .22f));
    }

    /** A flat sheet with its shadow on what lies below it. */
    public void sign(Cut c, float x, float y, float size, float turn, int color, float lift, int seed) {
        flat(c, x, y, size, turn, seed);
        shade(c, lift * 0.55f, lift, lift * 0.8f, 0x1a1330, 0.34f);
        lay(c, color, 1);
    }
}
