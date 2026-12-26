package knot.gfx;

import knot.game.Platform;
import knot.sim.Hole;
import knot.sim.Land;

/** Draws a hole: sky, land, things standing on it, and whatever moves. */
public final class World {
    private static final int SHADOW = 2048, NEAR = 1024;
    /** The carved players, in the order of Rival's faces, and the recorded movements. */
    public final Figure[] cast;
    public final Pose.Clip[] moves;
    final Gl gl;
    public final Camera cam = new Camera();
    public float time;
    final int wood, shadow, near, land, thing, dark, fig, figDark, wareDark, sky, quad;
    public final Marks marks;
    private int landMesh = -1, landCount, farMesh = -1, farCount, thingMesh = -1, thingCount, area = -1;
    private Hole hole;
    Look look = Look.ALL[0];
    private final float[] sunVP = new float[16], sunDir = new float[3], plates = new float[24];
    static final float[] ONE = {1, 0, 0, 0, 0, 1, 0, 0, 0, 0, 1, 0, 0, 0, 0, 1};

    public World(Gl gl, Platform p) {
        this.gl = gl;
        wood = gl.stack(1024, 8);
        for (int i = 0; i < 8; i++) {
            int[] s = new int[2];
            gl.layer(wood, i, 1024, p.picture("wood" + i + ".jpg", s));
        }
        shadow = gl.shadowMap(SHADOW);
        near = gl.shadowMap(NEAR);
        cast = Figure.read(gl, p.asset("figures.bin"));
        moves = Pose.read(p.asset("moves.bin"));
        String[] joints = {"aPos", "aNor", "aCol", "aMat", "aBone"};
        fig = gl.program(Shaders.FIG_V, Shaders.FIG_F, joints);
        figDark = gl.program(Shaders.FIG_SHADOW_V, Shaders.SHADOW_F, joints);
        wareDark = gl.program(Shaders.WARE_SHADOW_V, Shaders.SHADOW_F, new String[]{"aPos"});
        land = gl.program(Shaders.LAND_V, Shaders.LAND_F, new String[]{"aPos", "aNor"});
        thing = gl.program(Shaders.THING_V, Shaders.THING_F, new String[]{"aPos", "aNor", "aUv", "aCol", "aMat"});
        dark = gl.program(Shaders.SHADOW_V, Shaders.SHADOW_F, new String[]{"aPos"});
        sky = gl.program(Shaders.SKY_V, Shaders.SKY_F, new String[]{"aPos"});
        marks = new Marks(gl, this);
        cloth = gl.mesh(new float[Shapes.STRIDE * 3], Shapes.STRIDE * 3, Shapes.SIZES, null);
        Shapes pole = Wares.flag(null);
        this.pole = new Ware(gl, pole);
        quad = gl.mesh(new float[]{-1, -1, 3, -1, -1, 3}, 6, new int[]{2}, null);
    }

    public Hole hole() { return hole; }

    // ---- Setting up a hole -----------------------------------------------------------------------------------

    /** The heavy part, which may run on any thread. */
    public static final class Built {
        Hole hole;
        float[] land, far;
        int[] landIx, farIx;
        float[] area;
        Shapes things;
    }

    public static Built build(Hole h) {
        Built b = new Built();
        b.hole = h;
        int nx = h.nx - 2, nd = h.nd - 2;
        b.land = new float[nx * nd * 6];
        float[] g = new float[3];
        for (int j = 0, n = 0; j < nd; j++) for (int i = 0; i < nx; i++, n += 6) {
            float x = i + 1 - h.half, z = Hole.BACK - 1 - j;
            h.ground(x, z, g);
            put(b.land, n, x, g[0], z, g[1], g[2]);
        }
        b.landIx = net(nx, nd);
        // Beyond the hole the same wild land goes on, in bigger steps and tucked just under the edge.
        int fx = 91, fd = 105;
        float step = 12;
        b.far = new float[fx * fd * 6];
        int seed = b.hole.seed;
        for (int j = 0, n = 0; j < fd; j++) for (int i = 0; i < fx; i++, n += 6) {
            float x = (i - fx / 2) * step, d = -330 + j * step;
            boolean in = x > -h.half - 3 && x < h.half + 3 && d > -Hole.BACK - 3 && d < h.length + 3;
            float y = Land.base(h.world, x, d, seed);
            float e = 4, dx = (Land.base(h.world, x + e, d, seed) - Land.base(h.world, x - e, d, seed)) / (2 * e), dz = -(Land.base(h.world, x, d + e, seed) - Land.base(h.world, x, d - e, seed)) / (2 * e);
            if (!in && (h.world == 0 || h.world == 2 || h.world == 5)) y = Math.max(y, h.water + 0.8f);
            if (in) y = Math.min(y, h.height(x, -d)) - 9;
            put(b.far, n, x, y - 0.3f, -d, dx, dz);
        }
        b.farIx = net(fx, fd);
        b.area = new float[h.ax * h.ad * 4];
        for (int k = 0; k < h.ax * h.ad; k++) for (int c = 0; c < 4; c++)
            b.area[k * 4 + c] = Math.max(-4, Math.min(4, h.area[c][k]));
        trim(b.area, h);
        b.things = new Shapes();
        Turnery.all(b.things, h);
        return b;
    }

    private static void put(float[] v, int n, float x, float y, float z, float dx, float dz) {
        float l = (float) Math.sqrt(dx * dx + 1 + dz * dz);
        v[n] = x; v[n + 1] = y; v[n + 2] = z; v[n + 3] = -dx / l; v[n + 4] = 1 / l; v[n + 5] = -dz / l;
    }

    private static int[] net(int w, int h) {
        int[] ix = new int[(w - 1) * (h - 1) * 6];
        int n = 0;
        for (int j = 0; j < h - 1; j++) for (int i = 0; i < w - 1; i++) {
            int a = j * w + i;
            ix[n++] = a; ix[n++] = a + 1; ix[n++] = a + w + 1;
            ix[n++] = a; ix[n++] = a + w + 1; ix[n++] = a + w;
        }
        return ix;
    }

    /** Fairway and green stop where the ground turns into a wall. */
    private static void trim(float[] a, Hole h) {
        int w = h.ax, d = h.ad;
        float[] rim = new float[w * d], soft = new float[w * d], g = new float[3];
        for (int j = 0, k = 0; j < d; j++) for (int i = 0; i < w; i++, k++) {
            rim[k] = 4;
            if (Math.max(a[k * 4], a[k * 4 + 1]) < -3) continue;
            h.ground(i * 0.5f - h.half, Hole.BACK - j * 0.5f, g);
            rim[k] = Math.max(-4, Math.min(4, (0.62f - (float) Math.hypot(g[1], g[2])) * 5));
        }
        for (int pass = 0; pass < 2; pass++) {
            for (int j = 1; j < d - 1; j++) for (int i = 1; i < w - 1; i++) {
                int k = j * w + i;
                soft[k] = (rim[k] * 2 + rim[k - 1] + rim[k + 1] + rim[k - w] + rim[k + w]) / 6;
            }
            float[] t = rim; rim = soft; soft = t;
        }
        for (int j = 1; j < d - 1; j++) for (int i = 1; i < w - 1; i++) { int k = j * w + i; for (int c = 0; c < 2; c++) a[k * 4 + c] = Math.min(a[k * 4 + c], rim[k]); }
    }

    public void show(Built b) {
        clear();
        hole = b.hole;
        look = Look.ALL[hole.world % Look.ALL.length];
        landMesh = gl.mesh(b.land, b.land.length, new int[]{3, 3}, b.landIx);
        landCount = b.landIx.length;
        farMesh = gl.mesh(b.far, b.far.length, new int[]{3, 3}, b.farIx);
        farCount = b.farIx.length;
        thingMesh = gl.mesh(b.things.data(), b.things.n, Shapes.SIZES, null);
        thingCount = b.things.n / Shapes.STRIDE;
        area = gl.field(hole.ax, hole.ad, b.area);
        sunDir[0] = (float) (Math.sin(look.sunTurn) * Math.cos(look.sunHigh));
        sunDir[1] = (float) Math.sin(look.sunHigh);
        sunDir[2] = (float) (-Math.cos(look.sunTurn) * Math.cos(look.sunHigh));
        castShadows();
    }

    private void clear() {
        if (landMesh < 0) return;
        gl.deleteMesh(landMesh);
        gl.deleteMesh(farMesh);
        gl.deleteMesh(thingMesh);
        gl.deleteTexture(area);
        landMesh = -1;
    }

    private void castShadows() {
        float cz = -(hole.length - Hole.BACK) / 2f, far = 700, yaw = (float) Math.atan2(sunDir[0], sunDir[2]), pitch = -(float) Math.asin(sunDir[1]);
        float[] v = new float[16], p = new float[16];
        M4.view(v, sunDir[0] * 350, sunDir[1] * 350, cz + sunDir[2] * 350, yaw, pitch);
        // Fit the picture round the corners of the hole.
        float mx = 0, my = 0;
        for (int i = 0; i < 8; i++) {
            float x = (i & 1) == 0 ? -hole.half : hole.half, y = (i & 2) == 0 ? -6 : 18, z = (i & 4) == 0 ? Hole.BACK : -hole.length;
            mx = Math.max(mx, Math.abs(v[0] * x + v[4] * y + v[8] * z + v[12]));
            my = Math.max(my, Math.abs(v[1] * x + v[5] * y + v[9] * z + v[13]));
        }
        M4.ortho(p, mx, my, 1, far);
        M4.mul(sunVP, p, v);
        gl.shadowBegin(shadow, SHADOW);
        gl.cull(false);
        gl.blend(Gl.BLEND_OFF);
        gl.use(dark);
        gl.setMatrix(gl.uniform(dark, "uVP"), sunVP);
        gl.draw(landMesh, 0, landCount);
        gl.draw(thingMesh, 0, thingCount);
        gl.shadowEnd();
    }

    // ---- Every frame -----------------------------------------------------------------------------------------

    private void common(int p) {
        gl.use(p);
        gl.sampler(gl.uniform(p, "uWood"), 0);
        gl.sampler(gl.uniform(p, "uShade"), 1);
        gl.sampler(gl.uniform(p, "uArea"), 2);
        gl.sampler(gl.uniform(p, "uNear"), 3);
        gl.setMatrix(gl.uniform(p, "uNearVP"), nearVP);
        gl.setMatrix(gl.uniform(p, "uVP"), cam.vp);
        gl.setMatrix(gl.uniform(p, "uSunVP"), sunVP);
        gl.set4(gl.uniform(p, "uEye"), cam.x, cam.y, cam.z, 1);
        gl.set4(gl.uniform(p, "uSun"), sunDir[0], sunDir[1], sunDir[2], 0);
        gl.set4v(gl.uniform(p, "uSunCol"), 1, look.sun);
        gl.set4v(gl.uniform(p, "uAmb"), 1, look.amb);
        gl.set4v(gl.uniform(p, "uHaze"), 1, look.haze);
        gl.set1(gl.uniform(p, "uTime"), time);
    }

    // What moves is first noted down, then drawn twice: once as the sun sees it, once as we do.
    private static final class Item { int mesh, count; boolean carved; final float[] m = new float[16], bones = new float[Figure.BONES * 12]; }
    private final Item[] items = new Item[24];
    private int itemCount;
    private final float[] nearVP = new float[16];

    /** Starts noting down what moves in the next picture. */
    public void begin() { itemCount = 0; }

    private Item item(int mesh, int count) {
        if (itemCount == items.length) itemCount--;
        Item i = items[itemCount] == null ? items[itemCount] = new Item() : items[itemCount];
        itemCount++;
        i.mesh = mesh; i.count = count; i.carved = false;
        return i;
    }

    public void figure(Figure f, Figure.Stand s) {
        Item i = item(f.mesh, f.count);
        i.carved = true;
        System.arraycopy(s.bones, 0, i.bones, 0, s.bones.length);
    }

    /** Fine shadows for a stretch of ground of the given half width round a point. */
    public void castNear(float x, float y, float z, float half) {
        float yaw = (float) Math.atan2(sunDir[0], sunDir[2]), pitch = -(float) Math.asin(sunDir[1]);
        float[] v = new float[16], p = new float[16];
        M4.view(v, x + sunDir[0] * 40, y + sunDir[1] * 40, z + sunDir[2] * 40, yaw, pitch);
        // Whole steps, so that edges do not swim as the middle moves.
        float step = 2 * half / NEAR;
        v[12] = Math.round(v[12] / step) * step; v[13] = Math.round(v[13] / step) * step;
        M4.ortho(p, half, half, 1, 90);
        M4.mul(nearVP, p, v);
        gl.shadowBegin(near, NEAR);
        gl.cull(false);
        gl.blend(Gl.BLEND_OFF);
        for (int k = 0; k < 2; k++) {
            int q = k == 0 ? figDark : wareDark;
            gl.use(q);
            gl.setMatrix(gl.uniform(q, "uVP"), nearVP);
            for (int i = 0; i < itemCount; i++) if (items[i].carved == (k == 0)) {
                if (k == 0) gl.set4v(gl.uniform(q, "uB"), Figure.BONES * 3, items[i].bones); else gl.setMatrix(gl.uniform(q, "uM"), items[i].m);
                gl.draw(items[i].mesh, 0, items[i].count);
            }
        }
        gl.shadowEnd();
    }

    private void drawItems(float glow) {
        for (int k = 0; k < 2; k++) {
            int q = k == 0 ? fig : thing;
            common(q);
            gl.set4(gl.uniform(q, "uGlow"), 0, 0, 0, k == 0 ? glow : 1);
            for (int i = 0; i < itemCount; i++) if (items[i].carved == (k == 0)) {
                if (k == 0) gl.set4v(gl.uniform(q, "uB"), Figure.BONES * 3, items[i].bones); else gl.setMatrix(gl.uniform(q, "uM"), items[i].m);
                gl.draw(items[i].mesh, 0, items[i].count);
            }
        }
    }

    /** Only what was noted down, for a picture of it alone. */
    public void alone() {
        gl.bind(0, wood, true);
        gl.bind(1, shadow, false);
        gl.bind(3, near, false);
        gl.blend(Gl.BLEND_OFF);
        gl.cull(false);
        gl.depth(true, true);
        drawItems(0);
    }

    /** Sky, land, everything that stands on it and all that was noted down. */
    public void scene() {
        gl.bind(0, wood, true);
        gl.bind(1, shadow, false);
        gl.bind(3, near, false);
        gl.bind(2, area, false);
        gl.blend(Gl.BLEND_OFF);
        gl.cull(false);
        gl.depth(true, true);

        common(thing);
        gl.setMatrix(gl.uniform(thing, "uM"), ONE);
        gl.set4(gl.uniform(thing, "uGlow"), 0, 0, 0, 0);
        gl.draw(thingMesh, 0, thingCount);

        common(land);
        gl.set1(gl.uniform(land, "uWater"), hole.water);
        gl.set4v(gl.uniform(land, "uPal"), 13, look.pal);
        gl.set4(gl.uniform(land, "uStyle"), look.style[0], look.style[1], look.style[2], 0);
        // z runs against d, so the map is turned over that way.
        gl.set4(gl.uniform(land, "uAreaMap"), -hole.half - 0.25f, Hole.BACK + 0.25f, 2f / hole.ax, -2f / hole.ad);
        java.util.Arrays.fill(plates, 0);
        for (int i = 0; i < hole.discs.size() && i < 6; i++) {
            float[] q = hole.discs.get(i);
            plates[i * 4] = q[0]; plates[i * 4 + 1] = q[1]; plates[i * 4 + 2] = q[2]; plates[i * 4 + 3] = q[3] * time % 6.2832f;
        }
        gl.set4v(gl.uniform(land, "uDisc"), 6, plates);
        gl.draw(landMesh, 0, landCount);
        gl.draw(farMesh, 0, farCount);

        common(sky);
        float t = cam.tan;
        gl.set4(gl.uniform(sky, "uR"), cam.right[0] * t * cam.aspect, cam.right[1] * t * cam.aspect, cam.right[2] * t * cam.aspect, 0);
        gl.set4(gl.uniform(sky, "uU"), cam.up[0] * t, cam.up[1] * t, cam.up[2] * t, 0);
        gl.set4(gl.uniform(sky, "uF"), cam.fwd[0], cam.fwd[1], cam.fwd[2], 0);
        gl.set4v(gl.uniform(sky, "uSky"), 8, look.sky);
        gl.set4(gl.uniform(sky, "uKind"), (float) Math.tan(look.sunTurn), Math.min(look.sunHigh, 0.36f), 44, look.night ? 1 : 0);
        gl.draw(quad, 0, 3);
        drawItems(0);
    }

    // ---- Things that move ------------------------------------------------------------------------------------

    /** A finished thing kept on the graphics side. */
    public static final class Ware {
        final int mesh, count;
        Ware(Gl gl, Shapes s) { mesh = gl.mesh(s.data(), s.n, Shapes.SIZES, null); count = s.n / Shapes.STRIDE; }
    }
    private final int cloth;
    private final Ware pole;
    private final float[] m = new float[16];
    private final Shapes sail = new Shapes();

    public Ware ball(knot.game.Gear.Piece p) { return new Ware(gl, Wares.ball(p)); }
    public Ware club(knot.game.Gear.Piece p, int kind) { return new Ware(gl, Wares.club(p, kind, Wares.TALL)); }
    /** A club cut short, so that its head can be seen in a small frame. */
    public Ware stub(knot.game.Gear.Piece p, int kind) { return new Ware(gl, Wares.club(p, kind, 0.42f)); }
    public Ware feather(knot.game.Gear.Piece p) { return new Ware(gl, Wares.feather(p)); }
    public void drop(Ware w) { gl.deleteMesh(w.mesh); }

    /** Gets ready to draw wares into the scene. */
    public void wares() {
        gl.bind(0, wood, true);
        gl.bind(1, shadow, false);
        gl.bind(3, near, false);
        gl.blend(Gl.BLEND_OFF);
        gl.cull(false);
        gl.depth(true, true);
        common(thing);
        gl.set4(gl.uniform(thing, "uGlow"), 0, 0, 0, 1);
    }

    private void matrix(float[] a) { gl.setMatrix(gl.uniform(thing, "uM"), a); }

    /** A ball at a place, turned by a 3 by 3 rotation (rows), at a size. */
    public void ball(Ware b, float x, float y, float z, float r, float[] rot) {
        for (int c = 0; c < 3; c++) { for (int i = 0; i < 3; i++) m[c * 4 + i] = rot[i * 3 + c] * r; m[c * 4 + 3] = 0; }
        m[12] = x; m[13] = y; m[14] = z; m[15] = 1;
        System.arraycopy(m, 0, item(b.mesh, b.count).m, 0, 16);
    }

    /** The club in a figure's hands. line is where the face looks at the ball (the line of play), lie the way the shaft hangs there. */
    public void club(Ware c, float[] grip, float[] shaft, float size) {
        // The mesh leans from its head at the origin up to HANDS and faces -z.
        float[] h = Wares.HANDS, u = {-h[0], -h[1], -h[2]}, f = {0, 0, -1};
        float l = len(u);
        for (int k = 0; k < 3; k++) u[k] /= l;
        square(f, u);
        float[] w = cross(u, f), d = shaft, e = new float[]{line[0], line[1], line[2]}, n = cross(lie, line);
        // The face turns with the club about the plane it swings in.
        float[] q = cross(n, d);
        if (len(q) > 0.05f) { l = len(q); for (int k = 0; k < 3; k++) e[k] = q[k] / l; }
        square(e, d);
        float[] v = cross(d, e);
        float s = size * CLUB;
        for (int a = 0; a < 3; a++) for (int b = 0; b < 3; b++) m[b * 4 + a] = (d[a] * u[b] + e[a] * f[b] + v[a] * w[b]) * s;
        m[3] = m[7] = m[11] = 0; m[15] = 1;
        for (int a = 0; a < 3; a++) m[12 + a] = grip[a] - (m[a] * h[0] + m[4 + a] * h[1] + m[8 + a] * h[2]) * Wares.TALL;
        System.arraycopy(m, 0, item(c.mesh, c.count).m, 0, 16);
    }
    /** The line of play and the shaft's way down to the ball, as the figure addresses it. */
    public final float[] line = {0, 0, -1}, lie = {0.7f, -0.7f, 0};
    static final float CLUB = 0.5f;
    private static float len(float[] a) { return (float) Math.sqrt(a[0] * a[0] + a[1] * a[1] + a[2] * a[2]) + 1e-9f; }
    private static float[] cross(float[] a, float[] b) { return new float[]{a[1] * b[2] - a[2] * b[1], a[2] * b[0] - a[0] * b[2], a[0] * b[1] - a[1] * b[0]}; }
    private static void square(float[] a, float[] to) {
        float e = a[0] * to[0] + a[1] * to[1] + a[2] * to[2];
        for (int k = 0; k < 3; k++) a[k] -= to[k] * e;
        float l = len(a);
        for (int k = 0; k < 3; k++) a[k] /= l;
    }

    private int flagSide = 1;

    /** Pole and pennant, which streams with the wind. */
    public void flag(float x, float y, float z, float size, float wx, float wz, float[] col, float lean) {
        float s = size;
        for (int i = 0; i < 16; i++) m[i] = ONE[i];
        m[0] = m[5] = m[10] = s;
        m[4] = lean * s; m[12] = x; m[13] = y; m[14] = z;
        System.arraycopy(m, 0, item(pole.mesh, pole.count).m, 0, 16);
        float w = (float) Math.hypot(wx, wz), dx = w < 0.2f ? 0.8f : wx / w, dz = w < 0.2f ? 0.6f : wz / w, sag = 0.75f / (1 + w * 0.6f);
        // Never seen edge on: the cloth keeps some of its width towards the eye.
        float vx = x - cam.x, vz = z - cam.z, vl = (float) Math.hypot(vx, vz) + 1e-5f, out = (dz * vx - dx * vz) / vl, in = (dx * vx + dz * vz) / vl;
        if (Math.abs(out) > 0.55f) flagSide = out > 0 ? 1 : -1;
        else {
            out = 0.55f * flagSide; in = in < 0 ? -0.835f : 0.835f;
            dx = (vx * in - vz * out) / vl; dz = (vz * in + vx * out) / vl;
        }
        sail.n = 0;
        int k = 7;
        for (int i = 0; i < k; i++) {
            float t0 = i / (float) k, t1 = (i + 1) / (float) k;
            for (int e : new int[]{0, 1, 2, 0, 2, 3}) {
                float t = e == 0 || e == 1 ? t0 : t1, half = 0.46f * (1 - t * 0.92f), v = e == 1 || e == 2 ? 1 : -1;
                float wave = (float) Math.sin(t * 6 - time * (2.5f + w * 1.1f)) * 0.17f * t, slope = (float) Math.cos(t * 6 - time * (2.5f + w * 1.1f)) * 0.7f * t;
                float reach = t * 1.55f * (1 - sag * 0.3f);
                float[] c = i % 2 == 0 ? col : new float[]{col[0] * 0.82f, col[1] * 0.8f, col[2] * 0.8f};
                sail.paint(c, 1);
                float nx = -dz - dx * slope, nz = dx - dz * slope, l = (float) Math.hypot(nx, nz);
                sail.vertex(dx * reach - dz * wave, 2.86f + half * v - sag * t * t * 1.1f, dz * reach + dx * wave, nx / l, 0.1f, nz / l, i + (t == t0 ? 0.01f : 0.99f), v * 0.49f + 0.5f, 0.25f, 0.9f);
            }
        }
        gl.update(cloth, sail.data(), sail.n);
        System.arraycopy(m, 0, item(cloth, sail.n / Shapes.STRIDE).m, 0, 16);
    }

    /** Lets the menus draw over everything drawn so far. */
    public void above() { gl.depth(true, true); gl.clearDepth(); }

    /** Shows a ware on a menu: centre and size in units of a 400-wide screen, slowly turning. */
    public void display(Ware w, float cx, float cy, float size, float yaw, float tilt, float roll, float ox, float oy, float oz, float height, float dark) {
        float[] was = cam.vp.clone();
        float[] v = new float[16];
        v[0] = 2 / 400f; v[5] = 2 / height; v[10] = -1 / 900f; v[15] = 1;
        v[12] = cx / 200f - 1; v[13] = 1 - cy * 2 / height;
        float cy1 = (float) Math.cos(yaw), sy = (float) Math.sin(yaw), ct = (float) Math.cos(tilt), st = (float) Math.sin(tilt), cr = (float) Math.cos(roll), sr = (float) Math.sin(roll);
        float[] a = {cy1, 0, -sy, 0, 0, 1, 0, 0, sy, 0, cy1, 0, 0, 0, 0, 1}, b = {1, 0, 0, 0, 0, ct, st, 0, 0, -st, ct, 0, 0, 0, 0, 1}, c = {cr, sr, 0, 0, -sr, cr, 0, 0, 0, 0, 1, 0, 0, 0, 0, 1};
        float[] ba = new float[16], cba = new float[16], o = {size, 0, 0, 0, 0, size, 0, 0, 0, 0, size, 0, -ox * size, -oy * size, -oz * size, 1};
        M4.mul(ba, b, a);
        M4.mul(cba, c, ba);
        M4.mul(m, cba, o);
        System.arraycopy(v, 0, cam.vp, 0, 16);
        float ex = cam.x, ey = cam.y, ez = cam.z;
        cam.x = 0; cam.y = 0; cam.z = 40;
        float[] nv = nearVP.clone(), sv = sunVP.clone(), sd = sunDir.clone(), hz = look.haze.clone();
        // Off the shadow picture, lit from the upper left like the menus.
        java.util.Arrays.fill(sunVP, 0);
        sunVP[12] = 5; sunVP[15] = 1;
        java.util.Arrays.fill(nearVP, 0);
        nearVP[12] = 5; nearVP[15] = 1;
        sunDir[0] = -0.45f; sunDir[1] = 0.62f; sunDir[2] = 0.64f;
        look.haze[3] = 0;
        wares();
        float q = -0.0f;
        gl.set4(gl.uniform(thing, "uGlow"), q, q, q, 1);
        gl.set4(gl.uniform(thing, "uSunCol"), 1.05f * (1 - dark), 0.98f * (1 - dark), 0.86f * (1 - dark), 0);
        gl.set4(gl.uniform(thing, "uAmb"), 0.6f * (1 - dark), 0.58f * (1 - dark), 0.58f * (1 - dark), 0);
        matrix(m);
        gl.draw(w.mesh, 0, w.count);
        System.arraycopy(sv, 0, sunVP, 0, 16);
        System.arraycopy(nv, 0, nearVP, 0, 16);
        System.arraycopy(sd, 0, sunDir, 0, 3);
        look.haze[3] = hz[3];
        System.arraycopy(was, 0, cam.vp, 0, 16);
        cam.x = ex; cam.y = ey; cam.z = ez;
    }

    public int woods() { return wood; }
    public float[] leafColour() { return new float[]{look.pal[16], look.pal[17], look.pal[18]}; }
}
