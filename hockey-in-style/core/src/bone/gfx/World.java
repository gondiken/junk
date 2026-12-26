package bone.gfx;

import java.util.ArrayList;
import bone.sim.*;

/** Draws one sheet of ice, what stands on it and what lies round it. */
public final class World {
    private static final class Program {
        final int id;
        final Gl gl;
        final java.util.HashMap<String, Integer> at = new java.util.HashMap<String, Integer>();

        Program(Gl gl, String v, String f, String... attributes) {
            this.gl = gl;
            id = gl.program(v, f, attributes);
        }

        int u(String n) {
            Integer i = at.get(n);
            if (i == null) at.put(n, i = gl.uniform(id, n));
            return i;
        }

        void set(String n, float[] v) { gl.set4(u(n), v[0], v[1], v[2], v[3]); }
    }

    public final Gl gl;
    public final Carving carving;
    private final Program carved, shadow, iceP, snowP, plankP, backP, mark;
    private final int ice, grain, frieze;
    private int back = -1, wornT = -1, iceB = -1, snowB = -1, snowN, plankB = -1, plankN, backB = -1, backN, markB = -1;
    private String backName;
    private int[] mirror;
    private int w, h, mw, mh;

    // The camera.
    /** Seconds, for what moves by itself. */
    public float clock;
    public float camX, camY = 14, camZ = 14, yaw, pitch = -0.9f, tan = 0.6f;
    /** Moves the picture up or down on the glass without turning the camera: -1..1. */
    public float shift;
    private final float[] view = new float[16], proj = new float[16], eyes = new float[16], flip = new float[16], tmp = new float[16];

    public Light light;
    public Rink rink;
    public final Worn worn = new Worn();
    /** The people, the goals, the crowd: everything carved. */
    public final ArrayList<Actor> actors = new ArrayList<Actor>();
    public final ArrayList<Thing> things = new ArrayList<Thing>();
    /** How strongly the rink's painted lines show; none on ice nobody plays on. */
    public float lines = 1;
    private boolean fresh;

    /** Something carved that does not move: a goal, a tree, a house. */
    public static final class Thing {
        public final String name;
        public final Coat coat;
        final float[] m = new float[16];
        public final float[] glow = new float[4];
        public final float x, z, size;
        public boolean shade = true;

        public Thing(String name, Coat coat, float x, float y, float z, float face, float size) {
            this.name = name;
            this.coat = coat;
            this.x = x;
            this.z = z;
            this.size = size;
            Actor.turn(m, face, 0, 0);
            for (int i = 0; i < 12; i++) m[i] *= size;
            m[12] = x;
            m[13] = y;
            m[14] = z;
        }
    }

    public World(Gl gl) {
        this.gl = gl;
        carving = new Carving(gl);
        carved = new Program(gl, Shaders.CARVED_V, Shaders.CARVED_F, "p", "n", "k", "c");
        shadow = new Program(gl, Shaders.SHADOW_V, Shaders.SHADOW_F, "p");
        iceP = new Program(gl, Shaders.ICE_V, Shaders.ICE_F, "p");
        snowP = new Program(gl, Shaders.SNOW_V, Shaders.SNOW_F, "p", "n", "t");
        plankP = new Program(gl, Shaders.SNOW_V, Shaders.PLANK_F, "p", "n", "t");
        backP = new Program(gl, Shaders.SNOW_V, Shaders.BACK_F, "p", "n", "t");
        mark = new Program(gl, Shaders.MARK_V, Shaders.MARK_F, "p", "t", "c", "k");
        ice = Assets.texture(gl, "ice.png", true);
        grain = Assets.texture(gl, "grain.png", true);
        frieze = Assets.texture(gl, "frieze.png", true);
    }

    public void size(int w, int h) {
        this.w = w;
        this.h = h;
        if (mirror != null) gl.dropTarget(mirror);
        mw = Math.max(1, w / 2);
        mh = Math.max(1, h / 2);
        mirror = gl.target(mw, mh);
    }

    /** Another place. Safe to call from anywhere: the drawing is made ready with the next picture. */
    public void set(Rink r, Light l) {
        rink = r;
        light = l;
        worn.start(r);
        fresh = true;
    }

    // ---- Building the surroundings ----

    private float[] v = new float[9000];
    private int n;

    private void put(float... a) {
        if (n + a.length > v.length) v = java.util.Arrays.copyOf(v, v.length * 2);
        for (float f : a) v[n++] = f;
    }

    /** The outline of the rink, going round once; t is metres along it. */
    private void outline(float t, float[] o) {
        float c = rink.corner, sx = 2 * (rink.w - c), sz = 2 * (rink.l - c), q = U.PI / 2 * c;
        float[] len = {sz, q, sx, q, sz, q, sx, q};
        int k = 0;
        while (k < 7 && t > len[k]) t -= len[k++];
        int turn = k / 2;
        float x, z, nx, nz;
        if (k % 2 == 0) {
            float half = len[k] / 2;
            x = turn % 2 == 0 ? rink.w : rink.l;
            z = t - half;
            nx = 1;
            nz = 0;
        } else {
            float a = t / c, w0 = turn % 2 == 0 ? rink.w : rink.l, l0 = turn % 2 == 0 ? rink.l : rink.w;
            nx = U.cos(a);
            nz = U.sin(a);
            x = w0 - c + c * nx;
            z = l0 - c + c * nz;
        }
        for (int i = 0; i < turn; i++) {
            float a = x, b = nx;
            x = -z;
            z = a;
            nx = -nz;
            nz = b;
        }
        o[0] = x;
        o[1] = z;
        o[2] = nx;
        o[3] = nz;
    }

    private float round() { return 4 * (rink.w + rink.l - 2 * rink.corner) + 2 * U.PI * rink.corner; }

    private float bump(float x, float z) {
        return 0.5f + 0.22f * U.sin(x * 0.9f + 1.3f * U.sin(z * 0.41f)) + 0.18f * U.sin(z * 1.1f + 1.7f * U.sin(x * 0.53f + 1)) + 0.10f * U.sin(x * 2.3f - z * 1.7f);
    }

    /** Height of the snow, out metres beyond the edge of the ice. */
    private float snow(float x, float z, float out) {
        boolean planks = rink.bounce > 0.5f;
        float b = bump(x, z), rise = planks ? 0.25f + 0.25f * b : 0.62f * U.step(0, 0.55f, out) * (0.65f + 0.6f * b);
        return rise + U.step(1.0f, 7, out) * (0.35f + 0.9f * b) * 0.8f - (planks ? 0 : 0.35f * U.step(0.7f, 1.8f, out) * b);
    }

    private void build() {
        fresh = false;
        if (iceB >= 0) for (int b : new int[]{iceB, snowB, plankB, backB}) if (b >= 0) gl.delete(b);
        plankB = backB = -1;
        float a = rink.w + 0.4f, b = rink.l + 0.4f;
        iceB = gl.buffer(new float[]{-a, 0, -b, a, 0, -b, -a, 0, b, -a, 0, b, a, 0, -b, a, 0, b}, 18, false);
        // Snow in rings round the ice.
        float[] rings = {-0.12f, 0.08f, 0.22f, 0.42f, 0.7f, 1.1f, 1.7f, 2.6f, 4, 6.5f, 11, 20, 45, 90}, o = new float[4];
        float all = round();
        int around = 220;
        float[][] x = new float[rings.length][around + 1], y = new float[rings.length][around + 1], z = new float[rings.length][around + 1];
        for (int i = 0; i < rings.length; i++) for (int j = 0; j <= around; j++) {
            outline((j % around) * all / around, o);
            float r = rings[i] + (i > 0 && i < 6 && rink.bounce < 0.5f ? 0.10f * U.sin(j * 1.7f) * U.sin(j * 0.63f) : 0);
            x[i][j] = o[0] + o[2] * r;
            z[i][j] = o[1] + o[3] * r;
            y[i][j] = i == 0 ? -0.05f : snow(x[i][j], z[i][j], r);
        }
        n = 0;
        for (int i = 0; i + 1 < rings.length; i++) for (int j = 0; j < around; j++) {
            int[][] q = {{i, j}, {i, j + 1}, {i + 1, j}, {i + 1, j}, {i, j + 1}, {i + 1, j + 1}};
            for (int[] c : q) {
                int e = c[0], f = c[1], e0 = Math.max(0, e - 1), e1 = Math.min(rings.length - 1, e + 1), f0 = (f + around - 1) % around, f1 = (f + 1) % around;
                float ax = x[e1][f] - x[e0][f], ay = y[e1][f] - y[e0][f], az = z[e1][f] - z[e0][f], bx = x[e][f1] - x[e][f0], by = y[e][f1] - y[e][f0], bz = z[e][f1] - z[e][f0];
                float nx = ay * bz - az * by, ny = az * bx - ax * bz, nz = ax * by - ay * bx, l = (float) Math.sqrt(nx * nx + ny * ny + nz * nz);
                if (ny < 0) l = -l;
                put(x[e][f], y[e][f], z[e][f], nx / l, ny / l, nz / l, U.sat(0.25f + e * 0.25f), 0);
            }
        }
        snowN = n / 8;
        snowB = gl.buffer(v, n, false);
        if (rink.bounce > 0.5f) {
            n = 0;
            float high = 0.95f, thick = 0.22f, v0 = (light.band + 0.99f) / 4, v1 = (light.band + 0.01f) / 4;
            float[] p = new float[4];
            for (int j = 0; j < 240; j++) {
                float t0 = j * all / 240, t1 = (j + 1) * all / 240, u0 = t0 / all * Math.round(all / 7.6f), u1 = t1 / all * Math.round(all / 7.6f);
                outline(t0, o);
                outline(t1 % all, p);
                wall(o, p, 0, -0.05f, 0, high, u0, u1, v0, v1, -1, 0);
                wall(o, p, 0, high, thick, high, u0, u1, v0, v0, 0, 1);
                wall(o, p, thick, high, thick, 0, u0, u1, v1, v0, 1, 0);
            }
            plankN = n / 8;
            plankB = gl.buffer(v, n, false);
        }
        // The engraved sheet bends round the far side.
        n = 0;
        float r = 34, zc = -4;
        for (int j = 0; j < 40; j++) {
            float a0 = -2.2f + 4.4f * j / 40, a1 = -2.2f + 4.4f * (j + 1) / 40;
            float x0 = U.sin(a0) * r, z0 = zc - U.cos(a0) * r, x1 = U.sin(a1) * r, z1 = zc - U.cos(a1) * r, u0 = j / 40f * 2, u1 = (j + 1) / 40f * 2, lo = 0.2f, hi = 24;
            float[][] q = {{x0, lo, z0, u0, 1}, {x1, lo, z1, u1, 1}, {x0, hi, z0, u0, 0}, {x0, hi, z0, u0, 0}, {x1, lo, z1, u1, 1}, {x1, hi, z1, u1, 0}};
            for (float[] c : q) put(c[0], c[1], c[2], 0, 0, 1, c[3], c[4]);
        }
        backN = n / 8;
        backB = gl.buffer(v, n, false);
        if (!light.view.equals(backName)) {
            if (back >= 0) gl.deleteTexture(back);
            back = Assets.texture(gl, light.view, true);
            backName = light.view;
        }
        if (wornT >= 0) gl.deleteTexture(wornT);
        wornT = worn.make(gl);
    }

    private void wall(float[] a, float[] b, float r0, float y0, float r1, float y1, float u0, float u1, float v0, float v1, float out, float up) {
        float[][] q = {{0, 0}, {1, 0}, {0, 1}, {0, 1}, {1, 0}, {1, 1}};
        for (float[] c : q) {
            float[] o = c[0] == 0 ? a : b;
            float r = c[1] == 0 ? r0 : r1;
            put(o[0] + o[2] * r, c[1] == 0 ? y0 : y1, o[1] + o[3] * r, o[2] * out, up, o[3] * out, c[0] == 0 ? u0 : u1, c[1] == 0 ? v0 : v1);
        }
    }

    // ---- Marks on the ice ----

    private float[] marks = new float[6 * 11 * 64];
    private int markN;

    /** Lays a mark: kind as in the shader, centre, half length and half width, angle, edge or phase, colour. */
    public void mark(int kind, float x, float z, float a, float b, float turn, float extra, int rgb, float alpha) {
        if (alpha <= 0.003f) return;
        if (markN + 66 > marks.length) marks = java.util.Arrays.copyOf(marks, marks.length * 2);
        float c = U.cos(turn), s = U.sin(turn);
        float r = (rgb >> 16 & 255) / 255f, g = (rgb >> 8 & 255) / 255f, bl = (rgb & 255) / 255f;
        float long_ = kind == 2 ? a / 0.45f : 1;
        for (int i = 0; i < 6; i++) {
            float u = i == 1 || i == 3 || i == 4 ? 1 : -1, w = i == 2 || i == 4 || i == 5 ? 1 : -1;
            if (i == 5) { u = -1; w = 1; }
            if (i == 3) { u = 1; w = -1; }
            float px = u * a, pz = w * b;
            float[] q = {x + px * c - pz * s, 0.03f, z + px * s + pz * c, u * long_, w, r, g, bl, alpha, kind, extra};
            System.arraycopy(q, 0, marks, markN, 11);
            markN += 11;
        }
    }

    /** A sheet of light standing in the mouth of a goal, from x0 to x1. */
    public void pane(float x0, float x1, float z, float high, int rgb, float alpha) {
        if (alpha <= 0.003f) return;
        if (markN + 66 > marks.length) marks = java.util.Arrays.copyOf(marks, marks.length * 2);
        float r = (rgb >> 16 & 255) / 255f, g = (rgb >> 8 & 255) / 255f, b = (rgb & 255) / 255f;
        float[][] q = {{-1, -1}, {1, -1}, {-1, 1}, {-1, 1}, {1, -1}, {1, 1}};
        for (float[] c : q) {
            float[] e = {c[0] < 0 ? x0 : x1, c[1] < 0 ? 0.02f : high, z, c[0], c[1], r, g, b, alpha, 4, 0};
            System.arraycopy(e, 0, marks, markN, 11);
            markN += 11;
        }
    }

    /** A row of dashes from a to b. */
    public void path(float ax, float az, float bx, float bz, float wide, float phase, int rgb, float alpha) {
        float l = U.len(bx - ax, bz - az);
        if (l < 0.1f) return;
        mark(2, (ax + bx) / 2, (az + bz) / 2, l / 2, wide, U.atan2(bz - az, bx - ax), phase, rgb, alpha);
    }

    // ---- Drawing ----

    public void look() {
        M4.view(view, camX, camY, camZ, yaw, pitch);
        M4.perspective(proj, tan, w / (float) h, 0.5f, 160);
        proj[9] = shift;
        M4.mul(eyes, proj, view);
    }

    private final float[] pt = new float[4];

    /** Where a point is on the glass, 0..1 across and down. */
    public float[] spot(float x, float y, float z, float[] o) {
        float q = eyes[3] * x + eyes[7] * y + eyes[11] * z + eyes[15];
        o[0] = 0.5f + 0.5f * (eyes[0] * x + eyes[4] * y + eyes[8] * z + eyes[12]) / q;
        o[1] = 0.5f - 0.5f * (eyes[1] * x + eyes[5] * y + eyes[9] * z + eyes[13]) / q;
        return o;
    }

    /** The point of the ice under a point of the glass. */
    public float[] under(float sx, float sy, float[] o) {
        float nx = sx * 2 - 1, ny = 1 - sy * 2, vx = nx * tan * w / h, vy = (ny + shift) * tan;
        float cp = U.cos(pitch), sp = U.sin(pitch), cy = U.cos(yaw), s = U.sin(yaw);
        float dy = vy * cp + sp, f = cp - vy * sp;
        float dx = vx * cy - s * f, dz = -vx * s - cy * f;
        float t = dy < -0.02f ? camY / -dy : 200;
        o[0] = camX + dx * t;
        o[1] = camZ + dz * t;
        return o;
    }

    private boolean seen(float x, float y, float z, float r) {
        float q = eyes[3] * x + eyes[7] * y + eyes[11] * z + eyes[15];
        if (q < -r) return false;
        float a = eyes[0] * x + eyes[4] * y + eyes[8] * z + eyes[12], b = eyes[1] * x + eyes[5] * y + eyes[9] * z + eyes[13];
        float m = r / tan + 0.5f;
        return Math.abs(a) < q + m * h / w && Math.abs(b) < q + m;
    }

    private void lit(Program p) {
        p.set("sun", light.sun);
        p.set("warm", light.warm);
        p.set("sky", light.sky);
        p.set("low", light.low);
        gl.set4(p.u("eye"), camX, camY, camZ, clock);
    }

    private void solids(boolean mirrored, float[] m) {
        gl.use(carved.id);
        gl.setMatrix(carved.u("eyes"), m);
        lit(carved);
        if (mirrored) gl.set4(carved.u("eye"), camX, -camY, camZ, 0);
        gl.set4(carved.u("clip"), mirrored ? 1 : 0, mirrored ? 0.02f : 1, 0, 0);
        gl.bindTexture(0, grain, false);
        gl.sampler(carved.u("grain"), 0);
        for (Actor a : actors) {
            if (!seen(a.x, a.y + 1, a.z, 2.6f * a.scale)) continue;
            String q = a.fine && !mirrored ? ".0" : ".1";
            carved.set("glow", a.glow);
            gl.setMatrix(carved.u("place"), a.body);
            if (a.whole) { carving.draw(a.kind + q, a.coat); continue; }
            carving.draw(a.kind + ".body" + q, a.coat);
            gl.setMatrix(carved.u("place"), a.head);
            carving.draw(a.kind + (a.mood > 0 ? ".glad" : a.mood < 0 ? ".glum" : ".calm") + q, a.coat);
            gl.setMatrix(carved.u("place"), a.arms);
            carving.draw(a.kind + ".arms" + q, a.coat);
        }
        for (Thing t : things) {
            if (mirrored && Math.abs(t.x) > rink.w + 3) continue;
            if (!seen(t.x, 1.5f, t.z, 2 * t.size)) continue;
            carved.set("glow", t.glow);
            gl.setMatrix(carved.u("place"), t.m);
            carving.draw(t.name + (mirrored ? ".1" : ".0"), t.coat);
        }
        gl.unbind(0);
    }

    private void shadows() {
        gl.use(shadow.id);
        gl.setMatrix(shadow.u("eyes"), eyes);
        shadow.set("sun", light.sun);
        gl.set4(shadow.u("tint"), 0.40f, 0.50f, 0.62f, 1);
        gl.blend(Gl.MULTIPLY);
        gl.depth(true, false);
        gl.offset(-2);
        gl.once(true);
        Coat any = actors.isEmpty() ? null : actors.get(0).coat;
        for (Actor a : actors) {
            if (!seen(a.x, a.y + 1, a.z, 4)) continue;
            gl.setMatrix(shadow.u("place"), a.body);
            if (a.whole) { carving.draw(a.kind + ".1", a.coat); continue; }
            carving.draw(a.kind + ".body.1", a.coat);
            gl.setMatrix(shadow.u("place"), a.head);
            carving.draw(a.kind + ".calm.1", a.coat);
            gl.setMatrix(shadow.u("place"), a.arms);
            carving.draw(a.kind + ".arms.1", a.coat);
        }
        for (Thing t : things) {
            if (!t.shade || !seen(t.x, 0.5f, t.z, 2 * t.size)) continue;
            gl.setMatrix(shadow.u("place"), t.m);
            carving.draw(t.name + ".1", t.coat);
        }
        gl.unbind(0);
        gl.once(false);
        gl.offset(0);
        gl.blend(Gl.OFF);
    }

    private static final int[] PLAIN = {3, 3, 2}, POINT = {3}, MARK = {3, 2, 4, 2};

    private void rest(boolean mirrored, float[] m) {
        gl.use(backP.id);
        gl.setMatrix(backP.u("eyes"), m);
        lit(backP);
        backP.set("stain", light.back);
        backP.set("inkc", light.ink);
        gl.set4(backP.u("fade"), light.sky[0] * 0.5f, light.sky[1] * 0.5f, light.sky[2] * 0.5f, mirrored ? 1 : 0);
        gl.bindTexture(0, back, false);
        gl.sampler(backP.u("view"), 0);
        gl.bindTexture(1, grain, false);
        gl.sampler(backP.u("grain"), 1);
        gl.bind(backB, 0, PLAIN, false);
        gl.unbind(3);
        gl.triangles(0, backN);
        if (plankB >= 0) {
            gl.use(plankP.id);
            gl.setMatrix(plankP.u("eyes"), m);
            lit(plankP);
            plankP.set("stain", light.stain);
            gl.bindTexture(0, frieze, false);
            gl.sampler(plankP.u("frieze"), 0);
            gl.sampler(plankP.u("grain"), 1);
            gl.bind(plankB, 0, PLAIN, false);
            gl.triangles(0, plankN);
        }
        gl.use(snowP.id);
        gl.setMatrix(snowP.u("eyes"), m);
        lit(snowP);
        gl.set4(snowP.u("far"), light.haze[0], light.haze[1], light.haze[2], 0.9f);
        gl.bindTexture(0, ice, false);
        gl.sampler(snowP.u("ice"), 0);
        gl.sampler(snowP.u("grain"), 1);
        gl.bind(snowB, 0, PLAIN, false);
        gl.triangles(0, snowN);
        gl.unbind(0);
    }

    public void draw() {
        if (fresh) build();
        worn.send(gl, wornT);
        look();
        for (Actor a : actors) a.pose();
        // First the world upside down, for the ice to throw back.
        System.arraycopy(eyes, 0, flip, 0, 16);
        for (int i = 4; i < 8; i++) flip[i] = -flip[i];
        gl.into(mirror);
        gl.viewport(mw, mh);
        gl.clear(light.sky[0] * 0.5f, light.sky[1] * 0.5f, light.sky[2] * 0.5f);
        gl.cull(false);
        gl.blend(Gl.OFF);
        gl.depth(true, true);
        rest(true, flip);
        solids(true, flip);
        gl.into(null);
        gl.viewport(w, h);
        gl.clear(light.haze[0], light.haze[1], light.haze[2]);
        gl.depth(true, true);
        solids(false, eyes);
        rest(false, eyes);
        gl.use(iceP.id);
        gl.setMatrix(iceP.u("eyes"), eyes);
        lit(iceP);
        gl.set4(iceP.u("rink"), rink.w, rink.l, 0.5f / rink.w, 0.5f / rink.l);
        gl.set4(iceP.u("size"), 1f / w, 1f / h, 0, 0);
        gl.set4(iceP.u("lines"), rink.goal, 0.9f, 0, lines);
        iceP.set("deep", light.deep);
        gl.bindTexture(0, ice, false);
        gl.sampler(iceP.u("ice"), 0);
        gl.bindTexture(1, grain, false);
        gl.sampler(iceP.u("grain"), 1);
        gl.bindTexture(2, wornT, false);
        gl.sampler(iceP.u("worn"), 2);
        gl.bindTexture(3, mirror[1], false);
        gl.sampler(iceP.u("mirror"), 3);
        gl.bind(iceB, 0, POINT, false);
        gl.unbind(1);
        gl.triangles(0, 6);
        shadows();
        if (markN > 0) {
            gl.use(mark.id);
            gl.setMatrix(mark.u("eyes"), eyes);
            if (markB < 0) markB = gl.buffer(marks, markN, true); else gl.update(markB, marks, markN);
            gl.bind(markB, 0, MARK, false);
            gl.unbind(4);
            gl.blend(Gl.ALPHA);
            gl.depth(true, false);
            gl.offset(-3);
            gl.triangles(0, markN / 11);
            gl.offset(0);
            gl.blend(Gl.OFF);
        }
        markN = 0;
        gl.unbind(0);
        gl.depth(false, false);
    }
}
