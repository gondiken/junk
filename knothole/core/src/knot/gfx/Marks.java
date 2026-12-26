package knot.gfx;

import knot.sim.Hole;

/** Things without weight: wood shavings that trail the ball, the ring where it will land, puffs of air, flying chips. */
public final class Marks {
    private static final int F = 9, MAX = 9000;
    private final Gl gl;
    private final World w;
    private final int prog, mesh;
    private final float[] v = new float[MAX * F];
    private int n;

    Marks(Gl gl, World w) {
        this.gl = gl;
        this.w = w;
        prog = gl.program(Shaders.HEAD + "in vec3 aPos; in vec4 aCol; in vec2 aUv;\nuniform mat4 uVP;\nout vec4 vC; out vec2 vUv;\nvoid main() { vC = aCol; vUv = aUv; gl_Position = uVP * vec4(aPos, 1); }\n",
            Shaders.HEAD + "precision mediump sampler2DArray;\nin vec4 vC; in vec2 vUv;\nuniform sampler2DArray uWood;\nout vec4 oC;\n"
                + "void main() { float e = 1. - abs(vUv.x), a = clamp(e / max(fwidth(vUv.x), 1e-4), 0., 1.); vec3 t = texture(uWood, vec3(vUv.y, vUv.x * .06, 1.)).rgb;\n"
                + "  oC = vec4(vC.rgb * (.74 + .4 * t.r) * (.75 + .25 * smoothstep(0., .5, e)), vC.a * a); }\n", new String[]{"aPos", "aCol", "aUv"});
        mesh = gl.mesh(v, 3 * F, new int[]{3, 4, 2}, null);
    }

    private void put(float x, float y, float z, float[] c, float a, float u, float t) {
        if (n + F > v.length) return;
        v[n++] = x; v[n++] = y; v[n++] = z; v[n++] = c[0]; v[n++] = c[1]; v[n++] = c[2]; v[n++] = a; v[n++] = u; v[n++] = t;
    }

    /** A strip of shaving from one point to the next, turned to face the camera. */
    public void strip(float x0, float y0, float z0, float x1, float y1, float z1, float w0, float w1, float[] c, float a0, float a1, float t0, float t1) {
        float dx = x1 - x0, dy = y1 - y0, dz = z1 - z0, ex = x0 - w.cam.x, ey = y0 - w.cam.y, ez = z0 - w.cam.z;
        float sx = dy * ez - dz * ey, sy = dz * ex - dx * ez, sz = dx * ey - dy * ex, l = (float) Math.sqrt(sx * sx + sy * sy + sz * sz);
        if (l < 1e-6f || n + 6 * F > v.length) return;
        sx /= l; sy /= l; sz /= l;
        put(x0 - sx * w0, y0 - sy * w0, z0 - sz * w0, c, a0, -1, t0); put(x0 + sx * w0, y0 + sy * w0, z0 + sz * w0, c, a0, 1, t0); put(x1 + sx * w1, y1 + sy * w1, z1 + sz * w1, c, a1, 1, t1);
        put(x0 - sx * w0, y0 - sy * w0, z0 - sz * w0, c, a0, -1, t0); put(x1 + sx * w1, y1 + sy * w1, z1 + sz * w1, c, a1, 1, t1); put(x1 - sx * w1, y1 - sy * w1, z1 - sz * w1, c, a1, -1, t1);
    }

    private final float[] g = new float[3];
    private float lift(Hole h, float x, float z) {
        h.ground(x, z, g);
        float y = Math.max(g[0], h.water);
        return y + 0.025f + 0.0016f * w.cam.distance(x, y, z);
    }

    /** A flat ring lying on the land. */
    public void ring(Hole h, float x, float z, float r0, float r1, float[] c, float a) {
        int m = Math.max(40, Math.min(120, (int) (r1 * 9)));
        for (int i = 0; i < m; i++) {
            double t0 = i * Math.PI * 2 / m, t1 = (i + 1) * Math.PI * 2 / m;
            float c0 = (float) Math.cos(t0), s0 = (float) Math.sin(t0), c1 = (float) Math.cos(t1), s1 = (float) Math.sin(t1);
            float ax = x + c0 * r0, az = z + s0 * r0, bx = x + c0 * r1, bz = z + s0 * r1, cx = x + c1 * r1, cz = z + s1 * r1, dx = x + c1 * r0, dz = z + s1 * r0;
            float ay = lift(h, ax, az), by = lift(h, bx, bz), cy = lift(h, cx, cz), dy = lift(h, dx, dz);
            put(ax, ay, az, c, a, -1, i * 0.1f); put(bx, by, bz, c, a, 1, i * 0.1f); put(cx, cy, cz, c, a, 1, i * 0.1f + 0.1f);
            put(ax, ay, az, c, a, -1, i * 0.1f); put(cx, cy, cz, c, a, 1, i * 0.1f + 0.1f); put(dx, dy, dz, c, a, -1, i * 0.1f + 0.1f);
        }
    }

    public void disc(Hole h, float x, float z, float r, float[] c, float a) {
        int m = 24;
        float y = lift(h, x, z);
        for (int i = 0; i < m; i++) {
            double t0 = i * Math.PI * 2 / m, t1 = (i + 1) * Math.PI * 2 / m;
            float ax = x + (float) Math.cos(t0) * r, az = z + (float) Math.sin(t0) * r, bx = x + (float) Math.cos(t1) * r, bz = z + (float) Math.sin(t1) * r;
            put(x, y, z, c, a, 0, 0); put(ax, lift(h, ax, az), az, c, a, 0.96f, 0); put(bx, lift(h, bx, bz), bz, c, a, 0.96f, 0);
        }
    }

    /** A line on the land. */
    public void trace(Hole h, float x0, float z0, float x1, float z1, float wide, float[] c, float a0, float a1) {
        float dx = x1 - x0, dz = z1 - z0, l = (float) Math.sqrt(dx * dx + dz * dz) + 1e-5f, sx = -dz / l * wide, sz = dx / l * wide, y0 = lift(h, x0, z0), y1 = lift(h, x1, z1);
        put(x0 - sx, y0, z0 - sz, c, a0, -1, 0); put(x0 + sx, y0, z0 + sz, c, a0, 1, 0); put(x1 + sx, y1, z1 + sz, c, a1, 1, 1);
        put(x0 - sx, y0, z0 - sz, c, a0, -1, 0); put(x1 + sx, y1, z1 + sz, c, a1, 1, 1); put(x1 - sx, y1, z1 - sz, c, a1, -1, 1);
    }

    /** A small tumbling chip. */
    public void chip(float x, float y, float z, float r, float spin, float[] c, float a) {
        float s = (float) Math.sin(spin), k = (float) Math.cos(spin), q = (float) Math.sin(spin * 1.7f);
        float ax = r * k, ay = r * s, az = r * q * 0.6f, bx = -r * s * 0.45f, by = r * k * 0.45f, bz = r * s * q * 0.4f;
        put(x - ax - bx, y - ay - by, z - az - bz, c, a, -0.8f, 0); put(x + ax - bx, y + ay - by, z + az - bz, c, a, 0.8f, 0); put(x + ax + bx, y + ay + by, z + az + bz, c, a, 0.8f, 0.2f);
        put(x - ax - bx, y - ay - by, z - az - bz, c, a, -0.8f, 0); put(x + ax + bx, y + ay + by, z + az + bz, c, a, 0.8f, 0.2f); put(x - ax + bx, y - ay + by, z - az + bz, c, a, -0.8f, 0.2f);
    }

    /** Draws what has been gathered. Nothing here hides anything else. */
    public void flush() { flush(true); }
    /** With hidden false it shows through whatever stands in front. */
    public void flush(boolean hidden) {
        if (n == 0) return;
        gl.use(prog);
        gl.bind(0, w.wood, true);
        gl.sampler(gl.uniform(prog, "uWood"), 0);
        gl.setMatrix(gl.uniform(prog, "uVP"), w.cam.vp);
        gl.cull(false);
        gl.depth(hidden, false);
        gl.blend(Gl.BLEND_ALPHA);
        gl.update(mesh, v, n);
        gl.draw(mesh, 0, n / F);
        n = 0;
    }
}
