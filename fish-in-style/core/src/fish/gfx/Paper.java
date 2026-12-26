package fish.gfx;

import fish.sim.U;

/** The paper itself: a first wash of water and sky, then, once everything lies on it, the light and the developing. */
public final class Paper {
    private static final String FULL = "#version 300 es\nin vec2 a; out highp vec2 q; void main(){ q = a * 0.5 + 0.5; gl_Position = vec4(a, 0.0, 1.0); }";
    // x, y: units, y down from the surface.
    private static final String WASH = "#version 300 es\nprecision highp float; in vec2 q; out vec4 o; uniform sampler2D t; uniform vec4 cam; uniform vec4 w; uniform vec4 m; uniform vec4 lamp; uniform vec4 ice;"
        + "float bed(float x){ float u = x / w.x; return w.y - 0.62 - 0.26 * (1.0 + sin(u * 5.1 + w.w)) - 0.11 * (1.0 + sin(u * 11.0 + w.w * 2.0)); }"
        + "void main(){ vec2 p = cam.xy + (q - 0.5) * vec2(cam.z, -cam.w); float T = w.z; float d;"
        + "float s = -m.x + 0.045 * sin(p.x * 1.9 + T * 1.1) + 0.03 * sin(p.x * 4.3 - T * 0.8) + 0.10 * m.y * sin(p.x * 0.9 - T * 1.25);"
        + "vec3 g = texture(t, p * 0.11).rgb; float cloud = texture(t, vec2(p.x * 0.021 + T * 0.0012, p.y * 0.05)).b;"
        + "float sky = 0.27 + 0.16 * exp(min(p.y, 0.0) * 0.55) + 0.17 * smoothstep(0.35, 0.85, cloud) * (1.0 - smoothstep(-1.6, -0.2, p.y)) + 0.10 * (g.r - 0.5);"
        + "float y = p.y - s; float deep = y / min(w.y, 34.0);"
        + "float ca = texture(t, vec2(p.x * 0.10 + T * 0.012, p.y * 0.16 - T * 0.008)).b * texture(t, vec2(p.x * 0.083 - T * 0.010, p.y * 0.13 + 0.37)).b;"
        + "float ray = texture(t, vec2((p.x + p.y * 0.35) * 0.045 + T * 0.002, 0.3 + T * 0.001)).b;"
        + "float sea = 0.085 + 0.235 * exp(-deep * 2.6) + 0.85 * ca * exp(-deep * 5.0) + 0.085 * ray * exp(-deep * 1.8) * (1.0 - m.z);"
        + "sea += 0.05 * (texture(t, vec2(p.x * 0.05 + T * m.w * 0.03, p.y * 0.42)).g - 0.5);"
        // The bed.
        + "float b = p.y - bed(p.x); float sand = 0.20 + 0.55 * (texture(t, p * 0.33).r - 0.42) + 0.12 * texture(t, vec2(p.x * 0.06, p.y * 0.5)).g - 0.05 * b;"
        + "sea = mix(sea, max(0.05, sand), smoothstep(-0.05, 0.05, b)); sea += 0.20 * exp(-abs(b) * 26.0) * (0.5 + g.g);"
        + "d = mix(sky, sea, smoothstep(-0.02, 0.02, y));"
        // The surface, a few strands of light.
        + "for (int i = 0; i < 4; i++) { float f = float(i); float yy = p.y - s - 0.085 * f * (1.0 + 0.5 * sin(p.x * (1.1 + 0.4 * f) + T * 0.7 + f)); d += (0.62 - 0.15 * f) * exp(-yy * yy / ((0.030 - 0.004 * f) * (0.030 - 0.004 * f))); }"
        // Ice with a hole.
        + "if (ice.w > 0.0) { float e = texture(t, vec2(p.x * 0.2, 0.7)).g * 0.10; float hole = smoothstep(-0.03, 0.03, min(p.x - ice.x - e, ice.y - e - p.x)); float top = -0.16 - 0.05 * sin(p.x * 1.7), bot = 0.42 + 0.10 * sin(p.x * 2.3 + 1.0) + 0.05 * sin(p.x * 6.1);"
        + "float in1 = smoothstep(-0.02, 0.02, p.y - top) * (1.0 - smoothstep(-0.03, 0.03, p.y - bot)) * (1.0 - hole); float crack = texture(t, p * vec2(0.13, 0.30)).b;"
        + "d = mix(d, 0.66 + 0.30 * crack * crack + 0.35 * (g.r - 0.5) - 0.25 * smoothstep(-0.1, 0.5, p.y), in1); d += 0.35 * exp(-(p.y - top) * (p.y - top) / 0.001225) * (1.0 - hole);"
        + "float open = smoothstep(-0.5 - p.y * 0.35, 0.5 + p.y * 0.35, min(p.x - ice.x, ice.y - p.x)); d -= 0.11 * smoothstep(0.0, 0.4, p.y - bot) * exp(-p.y * 0.2) * (1.0 - open); }"
        // Night: only the lamp lights the water.
        + "float r = length((p - lamp.xy) * vec2(1.0, 0.9)); d *= mix(1.0, 0.34, m.z); d += lamp.z * (0.20 * exp(-r * r * 0.18) + 0.10 * exp(-r * r * 1.4));"
        + "o = vec4(clamp(d, 0.0, 1.0), 0.0, 0.0, 1.0); }";
    private static final String PRINT = "#version 300 es\nprecision highp float; in vec2 q; out vec4 o; uniform sampler2D s; uniform sampler2D t; uniform vec4 z; uniform vec4 k; uniform vec4 tint;"
        + "void main(){ vec2 px = q * z.xy; float u = z.z; vec4 g = texture(t, px / (u * 430.0)); float d = texture(s, q).r;"
        // Grain of the paper, more in the middle tones.
        + "float fine = texture(t, px / (u * 170.0) + 0.3).r - 0.5; d += (g.r - 0.5) * 0.16 * (0.35 + d) + fine * 0.10; d += (g.g - 0.5) * 0.045;"
        // The coat ends in brush strokes a little inside the paper.
        + "vec2 far = min(px, z.xy - px) / u; float hx = texture(t, vec2(0.11, px.y / (u * 300.0))).g, hy = texture(t, vec2(px.x / (u * 260.0), 0.63)).r * 0.6 + texture(t, vec2(0.4, px.x / (u * 420.0))).g * 0.4;"
        + "float rag = texture(t, px / (u * vec2(700.0, 60.0))).g; float ex = far.x - k.x * (0.55 + 0.9 * hx) - 3.5 * (rag - 0.5), ey = far.y - k.y * (0.7 + 0.6 * hy) - 8.0 * (g.r - 0.5);"
        + "float coat = smoothstep(-0.8, 1.6, ex) * smoothstep(-0.8, 1.6, ey); float rim = exp(-max(0.0, min(ex, ey)) * 0.16) * 0.10; d -= rim * coat;"
        // Developing: bare paper turns blue from the middle outwards, unevenly.
        + "float dev = clamp((k.z * 1.7 - 0.35 * length((q - 0.5) * vec2(1.0, 1.4)) - 0.75 * g.g + 0.25) * 2.2, 0.0, 1.0); if (k.z >= 1.0) dev = 1.0;"
        + "d = mix(1.0, d, coat * dev); d = clamp(d, 0.0, 1.0);"
        + "vec3 deep = tint.rgb, mid = mix(vec3(0.160, 0.375, 0.660), tint.rgb * 2.2, 0.30), pale = vec3(0.660, 0.785, 0.880), white = vec3(0.962, 0.946, 0.898);"
        + "vec3 c = d < 0.42 ? mix(deep, mid, smoothstep(0.0, 1.0, d / 0.42) * 0.5 + d / 0.84) : d < 0.74 ? mix(mid, pale, (d - 0.42) / 0.32) : mix(pale, white, (d - 0.74) / 0.26);"
        + "o = vec4(c * k.w, 1.0); }";

    private final Gl gl;
    private final int wash, print, square, paper;
    private int[] target;
    private int w, h;
    public float unit = 1;
    /** Width of the bare rim at the sides and at top and bottom, in small steps of the screen. */
    public float rimX = 7, rimY = 9;
    private final java.util.HashMap<String, Integer> at = new java.util.HashMap<String, Integer>();
    /** The darkest blue of each region. */
    public static final float[][] TINT = {{0.040f, 0.135f, 0.340f}, {0.030f, 0.165f, 0.330f}, {0.075f, 0.185f, 0.400f}, {0.030f, 0.075f, 0.215f}, {0.025f, 0.130f, 0.400f}, {0.025f, 0.060f, 0.240f}};

    public Paper(Gl gl) {
        this.gl = gl;
        wash = gl.program(FULL, WASH, new String[]{"a"});
        print = gl.program(FULL, PRINT, new String[]{"a"});
        square = gl.buffer(new float[]{-1, -1, 1, -1, -1, 1, 1, 1}, 8, false);
        int[] z = new int[2];
        byte[] d = Assets.source.picture("paper.png", z);
        paper = gl.texture(z[0], z[1], 1, d, true, true);
    }

    public void size(int w, int h) {
        if (target != null) gl.dropTarget(target);
        target = gl.target(w, h);
        this.w = w;
        this.h = h;
        unit = w / 400f;
        if (w > h * 0.62f) unit = h * 0.62f / 400f;
    }

    private void set(int program, String name, float a, float b, float c, float d) {
        String key = program + name;
        Integer i = at.get(key);
        if (i == null) at.put(key, i = gl.uniform(program, name));
        gl.set4(i, a, b, c, d);
    }

    private void sample(int program, String name, int unit) {
        String key = program + name;
        Integer i = at.get(key);
        if (i == null) at.put(key, i = gl.uniform(program, name));
        gl.sampler(i, unit);
    }

    /** What the wash needs to know about a place. */
    public static final class Place {
        public float width, deep, time, seed, swell, rough, night, flow, lampX, lampY, lamp, holeA, holeB;
        public boolean ice;
    }

    /** Starts a new sheet with water and sky; zoom and offset as in Brush. */
    public void begin(Place p, float zoom, float ox, float oy) {
        gl.into(target);
        gl.viewport(w, h);
        gl.depth(false, false);
        gl.blend(Gl.OFF);
        gl.use(wash);
        gl.bindTexture(0, paper, false);
        sample(wash, "t", 0);
        set(wash, "cam", (w * 0.5f - ox) / zoom, (h * 0.5f - oy) / zoom, w / zoom, h / zoom);
        set(wash, "w", p.width, p.deep, p.time, p.seed);
        set(wash, "m", p.swell, p.rough, p.night, p.flow);
        set(wash, "lamp", p.lampX, p.lampY, p.lamp, 0);
        set(wash, "ice", p.holeA, p.holeB, 0, p.ice ? 1 : 0);
        full();
    }

    /** Starts an empty, evenly blue sheet. */
    public void begin(float density) {
        gl.into(target);
        gl.viewport(w, h);
        gl.depth(false, false);
        gl.clear(density, 0, 0);
    }

    private void full() {
        gl.unbind(1);
        gl.bind(square, 0, new int[]{2}, false);
        gl.strip(0, 4);
    }

    /** Brings it out into the light. develop 0 is bare paper, 1 the finished print; tint by region. */
    public void show(float develop, float[] tint, float light) {
        gl.into(null);
        gl.viewport(w, h);
        gl.blend(Gl.OFF);
        gl.use(print);
        gl.bindTexture(0, target[1], false);
        gl.bindTexture(1, paper, false);
        sample(print, "s", 0);
        sample(print, "t", 1);
        set(print, "z", w, h, unit, 0);
        set(print, "k", rimX, rimY, U.sat(develop), light);
        set(print, "tint", tint[0], tint[1], tint[2], 1);
        full();
    }
}
