package dive.gfx;

/** Fires the painting: lays it round a turned pot of clay, with raised black gloss, fine cracks and the light of a window. */
public final class Pot {
    private static final String VERTEX = "attribute vec2 aAt; attribute vec2 aTwo; attribute vec3 aThree; attribute vec2 aMore; varying vec2 vUv; varying vec3 vN; varying vec2 vS; varying vec2 vMore; uniform vec4 uSize;\n"
        + "void main() { vUv = aTwo; vN = aThree; vMore = aMore; vS = aAt * uSize.xy; gl_Position = vec4(aAt.x * uSize.x - 1.0, 1.0 - aAt.y * uSize.y, 0.0, 1.0); }";
    private static final String FRAGMENT = "#ifdef GL_FRAGMENT_PRECISION_HIGH\nprecision highp float;\n#else\nprecision mediump float;\n#endif\n"
        + "varying vec2 vUv; varying vec3 vN; varying vec2 vS; varying vec2 vMore; uniform sampler2D uPaint; uniform sampler2D uClay;\n"
        // uDot: size of one dot of the painting, and of the clay's pattern. uSlide: how far the painting has moved. uLight: where the window is, how bright, dim.
        + "uniform vec4 uDot; uniform vec4 uSlide; uniform vec4 uLight;\n"
        + "float gloss(vec3 c) { return 1.0 - smoothstep(0.13, 0.30, dot(c, vec3(0.35, 0.5, 0.15))); }\n"
        + "void main() { vec2 q = (vUv / uDot.xy) * uDot.z + uSlide.xy; vec4 a = texture2D(uClay, q), b = texture2D(uClay, q * 0.23 + 0.37);\n"
        + " vec2 uv = vUv + (a.rg - 0.5) * uDot.xy * uDot.w;\n"
        + " vec3 c = texture2D(uPaint, uv).rgb; float g = gloss(c);\n"
        + " vec2 e = uDot.xy * uSlide.z; float gx = gloss(texture2D(uPaint, uv + vec2(e.x, 0.0)).rgb), gy = gloss(texture2D(uPaint, uv + vec2(0.0, e.y)).rgb);\n"
        + " vec3 n = normalize(vN); n.xy += vec2(g - gx, gy - g) * 0.20 + (b.rg - 0.5) * 0.016;\n"
        // Clay: warm, a little uneven, speckled. Gloss: nearly black, brown where the brush was thin.
        + " vec3 clay = c * (0.93 + 0.14 * b.b) * (0.95 + 0.10 * a.b); clay = mix(clay, clay * vec3(0.72, 0.62, 0.56), smoothstep(0.86, 1.0, a.a) * 0.22);\n"
        + " vec3 black = c * 0.75 + vec3(0.055, 0.028, 0.014) * 0.8 * smoothstep(0.3, 1.0, b.b) + vec3(0.012);\n"
        + " vec3 o = mix(clay, black, g);\n"
        + " float lx = n.x - uLight.x, d = clamp(0.62 + 0.46 * n.z - 0.30 * abs(lx) * abs(lx) - 0.10 * n.y, 0.0, 1.2); o *= mix(d, 1.0, 0.18);\n"
        // The window: a tall pane with a bar across, and a thin light from behind on the other side.
        + " float hx = lx * 7.0, pane = smoothstep(1.0, 0.55, abs(hx)) * (1.0 - 0.75 * smoothstep(0.16, 0.05, abs(hx + 0.12)));\n"
        + " pane *= smoothstep(-0.55, -0.35, n.y + vMore.x) * smoothstep(0.62, 0.42, n.y + vMore.x) * (1.0 - 0.7 * smoothstep(0.035, 0.015, abs(n.y + vMore.x - 0.06)));\n"
        + " float back = smoothstep(0.70, 0.93, n.x) * 0.5; float fine = 0.9 + 0.2 * (b.b - 0.5);\n"
        + " o += (vec3(1.0, 0.93, 0.82) * pane * uLight.y + vec3(0.55, 0.62, 0.75) * back * uLight.y * 0.7) * mix(0.16, 0.62, g) * fine;\n"
        + " o *= 1.0 - smoothstep(0.55, 1.0, abs(vN.x)) * 0.45; gl_FragColor = vec4(o * uLight.z, 1.0) * vMore.y; }";

    private final Gl gl;
    private final int program, uSize, uDot, uSlide, uLight, clay;
    private float[] data = new float[9 * 6 * 64];
    private int n;
    /** Sideways place of the window on the pot, -1 to 1, and its brightness. */
    public float window = -0.52f, shine = 0.8f, bright = 1;

    public Pot(Gl gl) {
        this.gl = gl;
        program = gl.program(VERTEX, FRAGMENT);
        gl.use(program);
        gl.setSampler(gl.uniform(program, "uPaint"), 0);
        gl.setSampler(gl.uniform(program, "uClay"), 1);
        uSize = gl.uniform(program, "uSize");
        uDot = gl.uniform(program, "uDot");
        uSlide = gl.uniform(program, "uSlide");
        uLight = gl.uniform(program, "uLight");
        clay = gl.texture(CLAY, CLAY, pattern());
    }

    private void corner(float x, float y, float u, float v, float nx, float ny, float nz, float tall, float alpha) {
        if (n + 9 > data.length) data = java.util.Arrays.copyOf(data, data.length * 2);
        float[] o = data;
        o[n] = x; o[n + 1] = y; o[n + 2] = u; o[n + 3] = v; o[n + 4] = nx; o[n + 5] = ny; o[n + 6] = nz; o[n + 7] = tall; o[n + 8] = alpha;
        n += 9;
    }

    private void draw(int[] sheet, int sw, int sh, int w, int h, float slideX, float slideY, float dot) {
        gl.use(program);
        gl.bind(1, clay);
        gl.bind(0, sheet[0]);
        gl.set4(uSize, 2f / w, 2f / h, 0, 0);
        gl.set4(uDot, 1f / sw, 1f / sh, 1 / (512f * dot), 1.7f * dot);
        gl.set4(uSlide, slideX / (512f * dot), -slideY / (512f * dot), Math.max(1, 1.3f * dot), 0);
        gl.set4(uLight, window, shine, bright, 0);
        gl.solid(data, n / 9);
        n = 0;
    }

    /** How much of the half round is in view when the pot fills the screen. */
    private static final float ROUND = 0.80f;
    private static final float ARC = (float) Math.asin(ROUND);

    /** The painting's place that shows at x, both from -1 to 1. */
    public static float unroll(float x) { return (float) Math.asin(x * ROUND) / ARC; }
    public static float roll(float u) { return (float) Math.sin(u * ARC) / ROUND; }

    /** The whole screen is one side of a big pot. dot: pixels to a point of the clay's pattern. */
    public void fill(int[] sheet, int w, int h, float slideX, float slideY, float dot) {
        int m = 28;
        for (int i = 0; i < m; i++) {
            float x0 = i * 2f / m - 1, x1 = (i + 1) * 2f / m - 1, u0 = unroll(x0) * 0.5f + 0.5f, u1 = unroll(x1) * 0.5f + 0.5f;
            float n0 = x0 * ROUND, n1 = x1 * ROUND, z0 = (float) Math.sqrt(1 - n0 * n0), z1 = (float) Math.sqrt(1 - n1 * n1);
            float p0 = (x0 + 1) * 0.5f * w, p1 = (x1 + 1) * 0.5f * w;
            corner(p0, 0, u0, 1, n0, 0, z0, 0.05f, 1); corner(p1, 0, u1, 1, n1, 0, z1, 0.05f, 1); corner(p1, h, u1, 0, n1, 0, z1, 0.05f, 1);
            corner(p0, 0, u0, 1, n0, 0, z0, 0.05f, 1); corner(p1, h, u1, 0, n1, 0, z1, 0.05f, 1); corner(p0, h, u0, 0, n0, 0, z0, 0.05f, 1);
        }
        draw(sheet, w, h, w, h, slideX, slideY, dot);
    }

    /** Only the part of the filled screen between two places across. */
    public void part(int[] sheet, int w, int h, float x0, float x1, float dot) {
        int m = 24;
        if (x1 <= x0) return;
        for (int i = 0; i < m; i++) {
            float p0 = x0 + (x1 - x0) * i / m, p1 = x0 + (x1 - x0) * (i + 1) / m, a = p0 / w * 2 - 1, b = p1 / w * 2 - 1;
            float n0 = a * ROUND, n1 = b * ROUND, z0 = (float) Math.sqrt(1 - n0 * n0), z1 = (float) Math.sqrt(1 - n1 * n1), u0 = p0 / w, u1 = p1 / w;
            corner(p0, 0, u0, 1, n0, 0, z0, 0.05f, 1); corner(p1, 0, u1, 1, n1, 0, z1, 0.05f, 1); corner(p1, h, u1, 0, n1, 0, z1, 0.05f, 1);
            corner(p0, 0, u0, 1, n0, 0, z0, 0.05f, 1); corner(p1, h, u1, 0, n1, 0, z1, 0.05f, 1); corner(p0, h, u0, 0, n0, 0, z0, 0.05f, 1);
        }
        draw(sheet, w, h, w, h, 0, 0, dot);
    }

    /**
     * A pot standing in the room. Its side is given as radius and height pairs from the lip down, in units; the painting (part of a sheet,
     * u0 v0 to u1 v1 from the top) goes `wraps` times round, turned by `spin`.
     */
    public void stand(float[] side, float cx, float top, float s, float u0, float v0, float u1, float v1, float seen, float spin, float alpha) {
        int rows = side.length / 2, cols = 26;
        float tall = side[side.length - 1];
        for (int r = 0; r + 1 < rows; r++) {
            float ra = side[r * 2], ya = side[r * 2 + 1], rb = side[r * 2 + 2], yb = side[r * 2 + 3];
            float[] na = slope(side, r), nb = {slopeX, slopeY};
            float ax = slopeX, ay = slopeY;
            slope(side, r + 1);
            float bx = slopeX, by = slopeY;
            for (int i = 0; i < cols; i++) {
                double t0 = Math.PI * (i / (double) cols - 0.5), t1 = Math.PI * ((i + 1) / (double) cols - 0.5);
                float s0 = (float) Math.sin(t0), s1 = (float) Math.sin(t1), c0 = (float) Math.cos(t0), c1 = (float) Math.cos(t1);
                float p0 = u0 + (u1 - u0) * (0.5f + (float) (t0 / Math.PI) * seen + spin), p1 = u0 + (u1 - u0) * (0.5f + (float) (t1 / Math.PI) * seen + spin);
                float va = 1 - (v0 + (v1 - v0) * ya / tall), vb = 1 - (v0 + (v1 - v0) * yb / tall);
                float ya2 = top + ya * s, yb2 = top + yb * s, bend = 0.10f * s;
                corner(cx + ra * s * s0, ya2 + bend * ra * c0, p0, va, s0 * ax, ay, c0 * ax, 0, alpha);
                corner(cx + ra * s * s1, ya2 + bend * ra * c1, p1, va, s1 * ax, ay, c1 * ax, 0, alpha);
                corner(cx + rb * s * s1, yb2 + bend * rb * c1, p1, vb, s1 * bx, by, c1 * bx, 0, alpha);
                corner(cx + ra * s * s0, ya2 + bend * ra * c0, p0, va, s0 * ax, ay, c0 * ax, 0, alpha);
                corner(cx + rb * s * s1, yb2 + bend * rb * c1, p1, vb, s1 * bx, by, c1 * bx, 0, alpha);
                corner(cx + rb * s * s0, yb2 + bend * rb * c0, p0, vb, s0 * bx, by, c0 * bx, 0, alpha);
            }
        }
    }

    private float slopeX, slopeY;

    private float[] slope(float[] side, int r) {
        int p = Math.max(0, r - 1), q = Math.min(side.length / 2 - 1, r + 1);
        float dr = side[q * 2] - side[p * 2], dy = side[q * 2 + 1] - side[p * 2 + 1], l = (float) Math.sqrt(dr * dr + dy * dy);
        slopeX = dy / l;
        // Up is positive: a side that widens downwards looks up.
        slopeY = dr / l;
        return null;
    }

    /** A bent rod of clay along points, for handles. */
    public void rod(float[] x, float[] y, float[] r, int m, float u, float v, float alpha) {
        for (int i = 0; i + 1 < m; i++) {
            for (int k = 0; k < 6; k++) {
                float a = k / 3f - 1, b = (k + 1) / 3f - 1;
                rodCorner(x, y, r, m, i, a, u, v, alpha); rodCorner(x, y, r, m, i, b, u, v, alpha); rodCorner(x, y, r, m, i + 1, b, u, v, alpha);
                rodCorner(x, y, r, m, i, a, u, v, alpha); rodCorner(x, y, r, m, i + 1, b, u, v, alpha); rodCorner(x, y, r, m, i + 1, a, u, v, alpha);
            }
        }
    }

    private void rodCorner(float[] x, float[] y, float[] r, int m, int i, float a, float u, float v, float alpha) {
        int p = Math.max(0, i - 1), q = Math.min(m - 1, i + 1);
        float dx = x[q] - x[p], dy = y[q] - y[p], l = (float) Math.sqrt(dx * dx + dy * dy);
        float nx = -dy / l * a, ny = dx / l * a;
        corner(x[i] + nx * r[i], y[i] + ny * r[i], u, 1 - v, nx * 0.95f, -ny * 0.95f, (float) Math.sqrt(Math.max(0.05, 1 - 0.9 * a * a)), 0, alpha);
    }

    /** Draws the pots and rods given since the last time. */
    public void fire(int[] sheet, int sw, int sh, int w, int h, float dot) {
        if (n > 0) draw(sheet, sw, sh, w, h, 0, 0, dot);
    }

    // ---- The clay ----------------------------------------------------------------------------------------------------------

    private static final int CLAY = 512;

    /** Two slow waves for the hand's unevenness, a fine grain, and in the last channel specks that turn to brush streaks when enlarged. */
    static byte[] pattern() {
        int n = CLAY;
        float[] a = soft(11, 32), b = soft(23, 32), c = soft(5, 128), d = soft(7, 256), e = soft(31, 16), f = soft(47, 64);
        byte[] o = new byte[n * n * 4];
        for (int i = 0; i < n * n; i++) {
            float fine = 0.5f * c[i] + 0.5f * d[i];
            o[i * 4] = level(0.6f * a[i] + 0.4f * f[i], 1.5f);
            o[i * 4 + 1] = level(0.6f * b[i] + 0.4f * f[(i + n * 37 + 11) % (n * n)], 1.5f);
            o[i * 4 + 2] = level(0.45f * e[i] + 0.55f * fine, 1.5f);
            o[i * 4 + 3] = level(0.35f * f[i] + 0.65f * d[(i + n * 91) % (n * n)], 1.7f);
        }
        return o;
    }

    private static byte level(float v, float k) { return (byte) Math.max(0, Math.min(255, Math.round((0.5f + (v - 0.5f) * k) * 255))); }

    /** Smooth hills, so many across, that meet at the edges. */
    private static float[] soft(int seed, int across) {
        float[] g = new float[across * across];
        java.util.Random r = new java.util.Random(seed);
        for (int i = 0; i < g.length; i++) g[i] = r.nextFloat();
        int n = CLAY;
        float[] o = new float[n * n];
        for (int y = 0; y < n; y++) {
            float v = y * across / (float) n;
            int j = (int) v, j1 = (j + 1) % across;
            v -= j;
            v = v * v * (3 - 2 * v);
            for (int x = 0; x < n; x++) {
                float u = x * across / (float) n;
                int i = (int) u, i1 = (i + 1) % across;
                u -= i;
                u = u * u * (3 - 2 * u);
                float p = g[j * across + i] * (1 - u) + g[j * across + i1] * u, q = g[j1 * across + i] * (1 - u) + g[j1 * across + i1] * u;
                o[y * n + x] = p * (1 - v) + q * v;
            }
        }
        return o;
    }
}
