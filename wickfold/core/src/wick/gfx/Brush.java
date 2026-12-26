package wick.gfx;

/** Holds pieces in front of the lamp: collects them as quads, all from one sheet, and draws them in one go. */
public final class Brush {
    private static final String VERTEX = "attribute vec2 aAt; attribute vec2 aUv; attribute vec2 aTurn; attribute vec4 aOne; attribute vec4 aTwo;\n"
        + "varying vec2 vUv; varying vec2 vTurn; varying vec4 vOne; varying vec4 vTwo; varying vec2 vS; uniform vec4 uSize;\n"
        + "void main() { vUv = aUv; vTurn = aTurn; vOne = aOne; vTwo = aTwo; vS = aAt; gl_Position = vec4(aAt.x * uSize.x - 1.0, 1.0 - aAt.y * uSize.y, 0.0, 1.0); }";
    /** The lamp behind the screen: brightest at uLamp, and the weave of the cloth in front of everything. */
    static final String LAMP = "uniform vec4 uLamp; uniform vec4 uGlow; uniform sampler2D uTile;\n"
        + "vec3 lamp(vec2 s) { vec2 d = (s - uLamp.xy) * uLamp.z; float q = dot(d, d); float l = mix(0.70 + 0.42 / (1.0 + q * 1.7), 0.17 + 0.93 / (1.0 + q * q * 1.3), uLamp.w);\n"
        + " float w = texture2D(uTile, s * 0.0014).a; return uGlow.rgb * l * uGlow.a * (0.90 + 0.20 * w); }\n";
    private static final String FRAGMENT = "#ifdef GL_FRAGMENT_PRECISION_HIGH\nprecision highp float;\n#else\nprecision mediump float;\n#endif\n"
        + "varying vec2 vUv; varying vec2 vTurn; varying vec4 vOne; varying vec4 vTwo; varying vec2 vS; uniform sampler2D uSheet;\n" + LAMP
        + "void main() { vec4 t = texture2D(uSheet, vUv, vTurn.x); t.rgb = mix(t.rgb * vOne.rgb, vTwo.rgb * t.a, vTwo.a);\n"
        + " vec3 l = mix(lamp(vS), vec3(1.0), vTurn.y); gl_FragColor = vec4(t.rgb * l, t.a) * vOne.a; }";

    private final Gl gl;
    private final int program, uSize, uLamp, uGlow;
    private final int sheet, tile;
    private int[] data = new int[32 * 1200];
    private int n;
    private int w, h;
    float lampX, lampY, lampK, red = 1, green = 1, blue = 1, bright = 1;
    /** Out of focus: 0 pressed on the screen, 4 far from it. */
    public float blur;
    /** Does not dim with the lamp, 0 to 1. */
    public float own;
    public float alpha = 1;
    private float night;

    public Brush(Gl gl, int sheet, int tile) {
        this.gl = gl;
        this.sheet = sheet;
        this.tile = tile;
        program = gl.program(VERTEX, FRAGMENT);
        gl.use(program);
        gl.setSampler(gl.uniform(program, "uSheet"), 0);
        gl.setSampler(gl.uniform(program, "uTile"), 1);
        uSize = gl.uniform(program, "uSize");
        uLamp = gl.uniform(program, "uLamp");
        uGlow = gl.uniform(program, "uGlow");
    }

    public void size(int w, int h) {
        this.w = w;
        this.h = h;
    }

    public void lamp(float x, float y, float reach, int colour, float bright) {
        lampX = x;
        lampY = y;
        lampK = 1 / reach;
        night = 0;
        red = (colour >> 16 & 255) / 255f;
        green = (colour >> 8 & 255) / 255f;
        blue = (colour & 255) / 255f;
        this.bright = bright;
    }

    /** How far the lamp just set reaches, and how dark it is beyond, 0 to 1. */
    public void reach(float reach, float night) {
        lampK = 1 / reach;
        this.night = night;
    }

    void lampTo(int uLamp, int uGlow) {
        gl.set4(uLamp, lampX, lampY, lampK, night);
        gl.set4(uGlow, red, green, blue, bright);
    }

    public void flush() {
        if (n == 0) return;
        gl.use(program);
        gl.bind(1, tile);
        gl.bind(0, sheet);
        gl.set4(uSize, 2f / w, 2f / h, 0, 0);
        lampTo(uLamp, uGlow);
        gl.quads(data, n / 8);
        n = 0;
    }

    private void corner(float x, float y, float u, float v, int one, int two) {
        data[n] = Float.floatToRawIntBits(x);
        data[n + 1] = Float.floatToRawIntBits(y);
        data[n + 2] = Float.floatToRawIntBits(u);
        data[n + 3] = Float.floatToRawIntBits(v);
        data[n + 4] = Float.floatToRawIntBits(blur);
        data[n + 5] = Float.floatToRawIntBits(own);
        data[n + 6] = one;
        data[n + 7] = two;
        n += 8;
    }

    static int abgr(int argb) { return argb & 0xFF00FF00 | (argb & 255) << 16 | argb >> 16 & 255; }

    /** A colour laid over the piece, with its strength in the top byte. */
    public int wash;

    /** x' = a x + c y + e, y' = b x + d y + f, from units to the screen. */
    public void piece(Art.Piece p, float a, float b, float c, float d, float e, float f, int tint) {
        if (n + 32 > data.length) data = java.util.Arrays.copyOf(data, data.length * 2);
        int t = abgr(tint & 0xFFFFFF | Math.max(0, Math.min(255, (int) ((tint >>> 24) * alpha))) << 24), z = abgr(wash);
        if (t >>> 24 == 0) return;
        corner(a * p.x0 + c * p.y0 + e, b * p.x0 + d * p.y0 + f, p.u0, p.v0, t, z);
        corner(a * p.x1 + c * p.y0 + e, b * p.x1 + d * p.y0 + f, p.u1, p.v0, t, z);
        corner(a * p.x1 + c * p.y1 + e, b * p.x1 + d * p.y1 + f, p.u1, p.v1, t, z);
        corner(a * p.x0 + c * p.y1 + e, b * p.x0 + d * p.y1 + f, p.u0, p.v1, t, z);
    }

    /** At a place on the screen, turned clockwise, `s` pixels to a unit; flip -1 to look the other way. */
    public void put(Art.Piece p, float x, float y, float turn, float s, float flip, int tint) {
        float c = (float) Math.cos(turn) * s, q = (float) Math.sin(turn) * s;
        piece(p, c * flip, q * flip, -q, c, x, y, tint);
    }

    public void put(Art.Piece p, float x, float y, float s) { put(p, x, y, 0, s, 1, -1); }
}
