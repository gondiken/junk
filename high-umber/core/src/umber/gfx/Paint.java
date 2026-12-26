package umber.gfx;

/** The palette knife: collects strokes and lays them down as thick, lit oil paint. */
public final class Paint {
    /** First cell of each kind of stroke in the sheet, and how many there are. */
    public static final int KNIFE = 0, KNIVES = 8, RIDGED = 8, RIDGEDS = 6, DRY = 14, DRIES = 6, DAB = 20, DABS = 6, EDGE = 26, EDGES = 4, RIBBON = 30, SOFT = 31;

    private static final String VERTEX =
        "attribute vec2 aAt; attribute vec2 aUv; attribute vec2 aTurn; attribute vec4 aOne; attribute vec4 aTwo;\n"
        + "uniform vec4 uView; varying vec2 vUv; varying vec2 vTurn; varying vec4 vOne; varying vec4 vTwo;\n"
        + "void main() { vUv = aUv; vTurn = aTurn; vOne = aOne; vTwo = aTwo; gl_Position = vec4(aAt * uView.xy + uView.zw, 0.0, 1.0); }";
    private static final String HEAD =
        "#ifdef GL_FRAGMENT_PRECISION_HIGH\nprecision highp float;\n#else\nprecision mediump float;\n#endif\n"
        + "varying vec2 vUv; varying vec2 vTurn; varying vec4 vOne; varying vec4 vTwo; uniform sampler2D uSheet;\n"
        + "vec3 slope(vec4 t) { vec2 n = t.rg * 2.0 - 1.0; return vec3(n.x * vTurn.x - n.y * vTurn.y, n.x * vTurn.y + n.y * vTurn.x, 0.0) * (vTwo.a * 2.0); }\n"
        + "vec3 paint(vec4 t) { return mix(vTwo.rgb, vOne.rgb, smoothstep(0.32, 0.68, t.b)); }\n";
    /** How light falls on paint: a lamp from the side for the ridges, a wet gleam on their crests. */
    static final String LIGHT =
        "uniform vec4 uLamp; uniform vec4 uWarm; uniform vec4 uCool;\n"
        + "vec3 lit(vec3 c, vec2 n, float gloss) {\n"
        + "  vec3 m = normalize(vec3(n, 0.78)); float d = dot(m, uLamp.xyz) - uLamp.z;\n"
        + "  vec3 o = c * (1.0 + (d > 0.0 ? uWarm.rgb * d * 1.15 : uCool.rgb * d * 1.25));\n"
        + "  float s = max(dot(m, normalize(uLamp.xyz + vec3(0.0, 0.0, 1.0))), 0.0); s = pow(s, 42.0) - 0.32;\n"
        + "  return o + uWarm.rgb * max(s, 0.0) * gloss * uLamp.w; }\n";
    private static final String STROKE = HEAD + LIGHT
        + "void main() { vec4 t = texture2D(uSheet, vUv); float a = t.a * vOne.a; gl_FragColor = vec4(lit(paint(t), slope(t).xy, 0.5) * a, a); }";
    private static final String COLOUR = HEAD
        + "void main() { vec4 t = texture2D(uSheet, vUv); float a = t.a * vOne.a; gl_FragColor = vec4(paint(t) * a, a); }";
    private static final String RELIEF = HEAD
        + "void main() { vec4 t = texture2D(uSheet, vUv); float a = t.a * vOne.a; gl_FragColor = vec4((slope(t).xy * 0.5 + 0.5) * a, 0.0, a); }";
    /** A finished piece of canvas: its colours and its relief, lit now. */
    private static final String CANVAS =
        "#ifdef GL_FRAGMENT_PRECISION_HIGH\nprecision highp float;\n#else\nprecision mediump float;\n#endif\n"
        + "varying vec2 vUv; varying vec4 vOne; varying vec4 vTwo; uniform sampler2D uSheet; uniform sampler2D uRelief;\n" + LIGHT
        + "void main() { vec4 c = texture2D(uSheet, vUv); vec4 r = texture2D(uRelief, vUv); float a = max(c.a, 0.004);\n"
        + "  vec2 n = r.rg / max(r.a, 0.004) * 2.0 - 1.0; vec3 o = lit(c.rgb / a, n, 0.42);\n"
        + "  gl_FragColor = vec4(mix(o, vTwo.rgb, vTwo.a) * c.a, c.a) * vOne.a; }";

    private final Gl gl;
    private final int sheet;
    private final int[] programs = new int[4], view = new int[4], lamp = new int[4], warm = new int[4], cool = new int[4];
    public static final int LIT = 0, FLAT = 1, SLOPES = 2;
    private static final int PIECE = 3;
    private int[] data = new int[8 * 4 * 1024];
    private int n;
    private float vx, vy, vz, vw;
    /** The light: towards it (x, y, z) and its gleam; its colour; and the colour that shade takes away. */
    public float lampX = -0.52f, lampY = 0.60f, gleam = 0.55f;
    public final float[] warmth = {1f, 0.95f, 0.82f}, coolth = {1.0f, 0.95f, 0.8f};

    public Paint(Gl gl, byte[] strokes) {
        this.gl = gl;
        sheet = gl.texture(1024, 1024, strokes, true);
        String[] f = {STROKE, COLOUR, RELIEF, CANVAS};
        for (int i = 0; i < 4; i++) {
            int p = programs[i] = gl.program(VERTEX, f[i]);
            gl.use(p);
            view[i] = gl.uniform(p, "uView");
            lamp[i] = gl.uniform(p, "uLamp");
            warm[i] = gl.uniform(p, "uWarm");
            cool[i] = gl.uniform(p, "uCool");
            gl.setSampler(gl.uniform(p, "uSheet"), 0);
            if (i == PIECE) gl.setSampler(gl.uniform(p, "uRelief"), 1);
        }
    }

    /** Shows the part of the world around (x, y): half its width and half its height. */
    public void look(float x, float y, float halfW, float halfH) {
        vx = 1 / halfW;
        vy = 1 / halfH;
        vz = -x / halfW;
        vw = -y / halfH;
    }

    private void corner(float x, float y, float u, float v, float c, float s, int one, int two) {
        if (n + 8 > data.length) data = java.util.Arrays.copyOf(data, data.length * 2);
        int[] d = data;
        d[n++] = Float.floatToRawIntBits(x);
        d[n++] = Float.floatToRawIntBits(y);
        d[n++] = Float.floatToRawIntBits(u);
        d[n++] = Float.floatToRawIntBits(v);
        d[n++] = Float.floatToRawIntBits(c);
        d[n++] = Float.floatToRawIntBits(s);
        d[n++] = one;
        d[n++] = two;
    }

    private static int bytes(int rgb, float a) {
        int k = a <= 0 ? 0 : a >= 1 ? 255 : (int) (a * 255 + 0.5f);
        return k << 24 | (rgb & 255) << 16 | (rgb & 0xFF00) | rgb >> 16 & 255;
    }

    /**
     * One stroke, centred on (x, y) and pulled in the direction of the angle. Its paint is one, streaked with two.
     * Relief is how thick the paint stands: 0 flat, 0.5 usual, 1 heavy.
     */
    public void stroke(int cell, float x, float y, float angle, float length, float width, int one, int two, float alpha, float relief) {
        float c = (float) Math.cos(angle), s = (float) Math.sin(angle);
        stroke(cell, x, y, c, s, length, width, one, two, alpha, relief);
    }

    public void stroke(int cell, float x, float y, float c, float s, float length, float width, int one, int two, float alpha, float relief) {
        float a = length * 0.56f, b = width * 0.6f;
        float u0 = (cell & 3) * 0.25f + 0.002f, u1 = u0 + 0.246f, v0 = (cell >> 2) * 0.125f + 0.002f, v1 = v0 + 0.121f;
        int o = bytes(one, alpha), t = bytes(two, relief);
        float ax = c * a, ay = s * a, bx = -s * b, by = c * b;
        corner(x - ax - bx, y - ay - by, u0, v0, c, s, o, t);
        corner(x + ax - bx, y + ay - by, u1, v0, c, s, o, t);
        corner(x + ax + bx, y + ay + by, u1, v1, c, s, o, t);
        corner(x - ax + bx, y - ay + by, u0, v1, c, s, o, t);
    }

    /** A line of paint through points x0, y0, x1, y1, ...; width may differ at its ends. */
    public void ribbon(float[] p, int points, float w0, float w1, int one, int two, float alpha, float relief) {
        float along = 0, pu = 0;
        float[] q = side;
        if (q.length < points * 4) q = side = new float[points * 4];
        for (int i = 0; i < points; i++) {
            int a = Math.max(0, i - 1), b = Math.min(points - 1, i + 1);
            float dx = p[2 * b] - p[2 * a], dy = p[2 * b + 1] - p[2 * a + 1], d = (float) Math.sqrt(dx * dx + dy * dy) + 1e-6f;
            float w = (w0 + (w1 - w0) * i / Math.max(1, points - 1)) * 0.6f;
            q[4 * i] = -dy / d * w;
            q[4 * i + 1] = dx / d * w;
            q[4 * i + 2] = dx / d;
            q[4 * i + 3] = dy / d;
        }
        int o = bytes(one, alpha), t = bytes(two, relief);
        float v0 = 7 * 0.125f + 0.002f, v1 = v0 + 0.121f;
        for (int i = 0; i + 1 < points; i++) {
            float dx = p[2 * i + 2] - p[2 * i], dy = p[2 * i + 3] - p[2 * i + 1], d = (float) Math.sqrt(dx * dx + dy * dy);
            // The cell repeats, but its neighbours do not: go back and forth inside it.
            float len = Math.min(0.24f, d / Math.max(1e-4f, w0) * 0.125f), u0 = pu, u1 = pu + len;
            if (u1 > 0.244f) {
                u0 = 0;
                u1 = len;
            }
            pu = u1;
            int a = 4 * i, b = a + 4;
            corner(p[2 * i] - q[a], p[2 * i + 1] - q[a + 1], 0.503f + u0, v0, q[a + 2], q[a + 3], o, t);
            corner(p[2 * i + 2] - q[b], p[2 * i + 3] - q[b + 1], 0.503f + u1, v0, q[b + 2], q[b + 3], o, t);
            corner(p[2 * i + 2] + q[b], p[2 * i + 3] + q[b + 1], 0.503f + u1, v1, q[b + 2], q[b + 3], o, t);
            corner(p[2 * i] + q[a], p[2 * i + 1] + q[a + 1], 0.503f + u0, v1, q[a + 2], q[a + 3], o, t);
            along += d;
        }
    }

    private float[] side = new float[256];

    /** Forgets the strokes collected. */
    public void drop() { n = 0; }

    public int waiting() { return n / 32; }

    private void flush(int way) {
        gl.use(programs[way]);
        gl.set4(view[way], vx, vy, vz, vw);
        if (way == LIT || way == PIECE) {
            float z = (float) Math.sqrt(Math.max(0.05f, 1 - lampX * lampX - lampY * lampY));
            gl.set4(lamp[way], lampX, lampY, z, gleam);
            gl.set4(warm[way], warmth[0], warmth[1], warmth[2], 1);
            gl.set4(cool[way], coolth[0], coolth[1], coolth[2], 1);
        }
        gl.quads(data, n / 8);
        n = 0;
    }

    /** Lays the collected strokes on the screen, lit. */
    public void lay() {
        if (n == 0) return;
        gl.bind(0, sheet);
        flush(LIT);
    }

    /** Lays them into a canvas: its colours and its relief. */
    public void lay(Canvas c) {
        if (n == 0) return;
        gl.bind(0, sheet);
        int k = n;
        gl.into(c.colour[0], c.w, c.h);
        flush(FLAT);
        n = k;
        gl.into(c.relief[0], c.w, c.h);
        flush(SLOPES);
        gl.into(-1, 0, 0);
    }

    public Canvas canvas(int w, int h) { return new Canvas(w, h); }

    /** Shows a canvas over a rectangle of the world, faded towards a haze colour. */
    public void show(Canvas c, float x0, float y0, float x1, float y1, float u0, float v0, float u1, float v1, float alpha, int haze, float hazy) {
        lay();
        gl.bind(1, c.relief[1]);
        gl.bind(0, c.colour[1]);
        int o = bytes(0xFFFFFF, alpha), t = bytes(haze, hazy);
        corner(x0, y0, u0, v0, 1, 0, o, t);
        corner(x1, y0, u1, v0, 1, 0, o, t);
        corner(x1, y1, u1, v1, 1, 0, o, t);
        corner(x0, y1, u0, v1, 1, 0, o, t);
        flush(PIECE);
    }

    /** Paint that has been laid down and stays: kept as colour and slope, lit when shown. */
    public final class Canvas {
        public final int w, h;
        final int[] colour, relief;

        Canvas(int w, int h) {
            this.w = w;
            this.h = h;
            colour = gl.target(w, h);
            relief = gl.target(w, h);
            wipe();
        }

        public void wipe() {
            gl.into(colour[0], w, h);
            gl.clear(0, 0, 0, 0);
            gl.into(relief[0], w, h);
            gl.clear(0, 0, 0, 0);
            gl.into(-1, 0, 0);
        }

        public void free() {
            gl.delete(colour);
            gl.delete(relief);
        }
    }
}
