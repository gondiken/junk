package slip.gfx;

import slip.sim.Course;
import slip.sim.Race;
import slip.sim.Skier;
import slip.sim.U;

/** Draws a mountain and everyone on it. */
public final class World {
    private static final int GROUND = 0, PROP = 1, SKIER = 2, TRAIL = 3, PUFF = 4, SKY = 5;
    private static final String[][] ATTR = {
        {"aPos", "aNrm", "aG"}, {"aPos", "aNrm", "aTan", "aUv", "aCol", "aAt", "aHow"}, {"aPos", "aNrm", "aTan", "aUv", "aInfo", "aW"},
        {"aPos", "aInfo", "aCol"}, {"aPos", "aInfo", "aCol"}, {"aPos"}};
    private static final int[] GROUND_S = {3, 3, 2}, SKIER_S = {3, 3, 3, 2, 2, 2}, COPY_S = {4, 4}, TRAIL_S = {3, 4, 3}, PUFF_S = {3, 4, 4}, SKY_S = {2};
    public final Gl gl;
    private final int[] prog = new int[6];
    private final java.util.HashMap<String, Integer>[] at;
    private int now;
    public Look look;
    public final Cam cam = new Cam();
    public float time;
    private final int stitch, cloth;
    private int quilt = -1, sky = -1;
    private String skyName, quiltName;
    private final float[] sun = {0, 1, 0};

    // ---- Skier mesh
    private final int skierV, skierI;
    private final java.util.HashMap<String, int[]> parts = new java.util.HashMap<String, int[]>();
    private int[] skierIx;
    private final int[] bodyIx = new int[5];
    private final int[] bodyN = new int[5];

    // ---- Props
    private final Mesh[] kinds;
    private static final int FIR = 0, FIRS = 3, FAR = 3, ROCK = 6, SNOWMAN = 7, HUT = 8, GATEP = 9, BUNT = 10, ARCH = 11, START = 12, BUTTON = 13, WOOL = 14, PENGUIN = 15, GALLOWS = 16, POM = 17, BEAD = 18, KINDS = 19;
    private final float[][] copies = new float[KINDS][8 * 1100];
    private final int[] copyN = new int[KINDS], copyB = new int[KINDS];

    @SuppressWarnings("unchecked")
    public World(Gl gl) {
        this.gl = gl;
        String[] src = {Shaders.GROUND_V, Shaders.GROUND_F, Shaders.PROP_V, Shaders.PROP_F, Shaders.SKIER_V, Shaders.SKIER_F,
            Shaders.TRAIL_V, Shaders.TRAIL_F, Shaders.PUFF_V, Shaders.PUFF_F, Shaders.SKY_V, Shaders.SKY_F};
        at = new java.util.HashMap[6];
        for (int i = 0; i < 6; i++) {
            prog[i] = gl.program(src[i * 2], src[i * 2 + 1], ATTR[i]);
            at[i] = new java.util.HashMap<String, Integer>();
        }
        int[] h = new int[3];
        byte[] b = Assets.tile("ground.bin", h);
        stitch = gl.texture(h[0], h[1], h[2], b, true, true);
        b = Assets.tile("cloth.bin", h);
        cloth = gl.texture(h[0], h[1], h[2], b, true, true);

        kinds = new Mesh[KINDS];
        for (int i = 0; i < 3; i++) { kinds[FIR + i] = Props.fir(11 + i * 5, false); kinds[FAR + i] = Props.fir(11 + i * 5, true); }
        kinds[ROCK] = Props.rock(4);
        kinds[SNOWMAN] = Props.snowman();
        kinds[HUT] = Props.hut();
        kinds[GATEP] = Props.gate();
        kinds[BUNT] = Props.bunting();
        kinds[ARCH] = Props.arch(11, true);
        kinds[START] = Props.arch(9, false);
        kinds[BUTTON] = Props.button();
        kinds[WOOL] = Props.wool();
        kinds[PENGUIN] = Props.penguin();
        kinds[GALLOWS] = Props.gallows();
        kinds[POM] = Props.pom();
        kinds[BEAD] = Props.bead();
        for (int i = 0; i < KINDS; i++) {
            kinds[i].upload(gl);
            copyB[i] = gl.buffer(copies[i], 8, true);
        }

        // The figure: sewn in art/skier.py, plus skis and poles made here.
        byte[] f = Assets.source.read("skier.bin");
        int nv = Assets.le(f, 0), ni = Assets.le(f, 4), nt = Assets.le(f, 8);
        byte[] raw = new byte[Assets.le(f, 12)];
        Assets.inflate(f, 16 + nt, raw);
        Mesh kit = kit();
        float[] v = java.util.Arrays.copyOf(new float[0], (nv + kit.n) * 15);
        int o = 15 * 12;
        for (int i = 0; i < nv * 15; i++, o += 4) v[i] = Float.intBitsToFloat(Assets.le(raw, o));
        System.arraycopy(kit.v, 0, v, nv * 15, kit.n * 15);
        skierIx = new int[ni + kit.m];
        for (int i = 0; i < ni; i++, o += 4) skierIx[i] = Assets.le(raw, o);
        for (int i = 0; i < kit.m; i++) skierIx[ni + i] = kit.ix[i] + nv;
        for (String s : new String(f, 16, nt).split(";")) {
            String[] q = s.split(",");
            parts.put(q[0], new int[]{Integer.parseInt(q[1]), Integer.parseInt(q[2])});
        }
        parts.put("kit", new int[]{ni, kit.m});
        skierV = gl.buffer(v, v.length, false);
        String[][] hats = {{"beanie", "pompom"}, {"flaps"}, {"helmet"}, {"tassel"}, {}};
        String[] body = {"jacket", "collar", "trousers", "boots", "mitts", "head", "lens", "strap", "kit"};
        for (int i = 0; i < 5; i++) {
            int n = 0;
            for (String s : body) n += parts.get(s)[1];
            for (String s : hats[i]) n += parts.get(s)[1];
            int[] ix = new int[n];
            n = 0;
            for (String[] set : new String[][]{body, hats[i]}) for (String s : set) {
                int[] r = parts.get(s);
                System.arraycopy(skierIx, r[0], ix, n, r[1]);
                n += r[1];
            }
            bodyIx[i] = gl.indices(ix);
            bodyN[i] = n;
        }
        skierI = 0;
        skyQuad = gl.buffer(new float[]{-1, -1, 3, -1, -1, 3}, 6, false);
        trailB = gl.buffer(trail, 40, true);
        puffB = gl.buffer(puffs, 44, true);
        scarfB = gl.buffer(scarfV, 60, true);
    }

    private final int skyQuad;

    /** Skis, bindings and poles, tied to one bone each. */
    private static Mesh kit() {
        Mesh m = new Mesh();
        // m.col holds part + cloth * 16, m.dark the bone; put() below turns them into the figure's own layout.
        int[] feet = {7, 13}, hands = {8, 14};
        for (int i = 0; i < 2; i++) {
            float s = i == 0 ? 1 : -1, cx = s * 0.105f;
            int first = m.n, rows = 18;
            for (int k = 0; k <= rows; k++) {
                float t = k / (float) rows, z = U.mix(-0.80f, 0.98f, t);
                float w = 0.042f + 0.012f * (2 * t - 1) * (2 * t - 1);
                if (t > 0.92f) w *= U.sqrt(Math.max(0.02f, 1 - (t - 0.92f) * (t - 0.92f) / 0.0066f));
                float up = t > 0.84f ? (t - 0.84f) * (t - 0.84f) * 5.0f : t < 0.03f ? 0.01f : 0;
                float sl = t > 0.84f ? (t - 0.84f) * 10f / 1.78f : 0;
                part(m, 10, feet[i]);
                m.point(cx - w, up, z, -0.9f, 0.45f, 0, 1, 0, 0, 0, z * 5.5f);
                m.point(cx - w * 0.72f, up + 0.022f, z, -0.25f, 1, -sl, 1, 0, 0, 0.12f, z * 5.5f);
                m.point(cx + w * 0.72f, up + 0.022f, z, 0.25f, 1, -sl, 1, 0, 0, 0.88f, z * 5.5f);
                m.point(cx + w, up, z, 0.9f, 0.45f, 0, 1, 0, 0, 1, z * 5.5f);
            }
            for (int k = 0; k < rows; k++) for (int j = 0; j < 3; j++) {
                int o = first + k * 4 + j;
                m.quad(o, o + 1, o + 5, o + 4);
            }
            for (int k = 0; k < rows; k++) { int o = first + k * 4; m.quad(o + 3, o, o + 4, o + 7); }
            // Pole: grip, shaft, basket. It hangs straight down from the hand at rest.
            float hx = (0.185f + U.sin(0.62f) * 0.575f) * s, hy = 1.335f - U.cos(0.62f) * 0.575f, hz = -0.01f;
            part(m, 11, hands[i]);
            m.rod(hx, hy + 0.09f, hz, hx, hy - 0.06f, hz, 0.021f, 0.018f, 7);
            m.rod(hx, hy - 0.06f, hz, hx, hy - 0.98f, hz, 0.012f, 0.009f, 6);
            m.rod(hx, hy - 0.90f, hz, hx, hy - 0.875f, hz, 0.052f, 0.045f, 9);
        }
        for (int i = 0; i < m.n; i++) {
            int o = i * 15;
            float p = m.v[o + 11], b = m.v[o + 12];
            m.v[o + 11] = p;
            m.v[o + 12] = b + b * 16 + b * 256;
            m.v[o + 13] = 1;
            m.v[o + 14] = 0;
        }
        return m;
    }

    private static void part(Mesh m, int part, int bone) { m.col = part; m.dark = bone; }

    // ---- Shader values ---------------------------------------------------------------------------------------------

    private int u(String n) {
        Integer i = at[now].get(n);
        if (i == null) { i = gl.uniform(prog[now], n); at[now].put(n, i); }
        return i;
    }

    private void use(int p) {
        now = p;
        gl.use(prog[p]);
        if (p == SKY) return;
        gl.setMatrix(u("uVP"), cam.vp);
        float[] c = Look.rgb(look.sun);
        gl.set4(u("uSun"), sun[0], sun[1], sun[2], look.sheen);
        gl.set4(u("uSunCol"), c[0], c[1], c[2], 1);
        c = Look.rgb(look.shade);
        gl.set4(u("uShade"), c[0], c[1], c[2], 1);
        c = Look.rgb(look.fog);
        gl.set4(u("uFog"), c[0], c[1], c[2], look.haze * U.mix(1, 0.22f, up));
        gl.set4(u("uEye"), cam.eye[0], cam.eye[1], cam.eye[2], 0.0016f * (1 - U.sat(up * 4)));
        if (p != GROUND) { gl.sampler(u("uCloth"), 1); gl.bindTexture(1, cloth, true); }
    }

    // ---- The snow ----------------------------------------------------------------------------------------------------

    private static final float LONG = 90;
    private static final int ROWS = 60, WIDE = 6;
    private Course course;
    private int[] chunkV = new int[0], chunkMap = new int[0];
    private float[] chunkZ = new float[0];
    private Mesh[] worksOf = new Mesh[0];
    private int oneCopy = -1;
    private final float[] blobs = new float[6 * 4];
    private int chunkI = -1, chunkN;
    private static final float[] D = across();

    /** Where the snow's corners lie across the run: close together in the middle, then out to the far woods. */
    private static float[] across() {
        float[] d = new float[Course.COLS + 2 * WIDE];
        for (int i = 0; i < Course.COLS; i++) d[WIDE + i] = (i - Course.HALF) * Course.CELL;
        float[] far = {74, 86, 104, 130, 170, 240};
        for (int i = 0; i < WIDE; i++) { d[WIDE - 1 - i] = -far[i]; d[WIDE + Course.COLS + i] = far[i]; }
        return d;
    }

    /** The slow part of getting a run ready, safe to do on another thread. */
    public static final class Baked {
        final Course course;
        float[][] corners;
        byte[][] maps;
        float[] z;
        Mesh[] works;
        private final Look look;

        public Look look() { return look; }

        public Baked(Course c, Look look) {
            course = c;
            this.look = look;
            int n = (int) Math.ceil((Course.BEFORE + c.length + Course.AFTER) / LONG);
            corners = new float[n][];
            maps = new byte[n][];
            z = new float[n];
            works = new Mesh[n];
            final float[] sun = look.sunDir();
            final java.util.concurrent.atomic.AtomicInteger next = new java.util.concurrent.atomic.AtomicInteger();
            Thread[] hands = new Thread[4];
            for (int k = 0; k < hands.length; k++) {
                hands[k] = new Thread() {
                    @Override
                    public void run() {
                        for (int i; (i = next.getAndIncrement()) < z.length; ) {
                            z[i] = -Course.BEFORE + i * LONG;
                            corners[i] = corners(course, z[i]);
                            maps[i] = map(course, z[i], sun);
                            works[i] = Props.works(course, z[i], z[i] + LONG);
                        }
                    }
                };
                hands[k].start();
            }
            try {
                for (Thread t : hands) t.join();
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }

        private static float[] corners(Course c, float z0) {
            int w = D.length;
            float[] v = new float[(ROWS + 1) * w * 8], g = new float[3];
            int o = 0;
            float inner = Course.HALF * Course.CELL - 0.8f;
            for (int r = 0; r <= ROWS; r++) {
                float z = z0 + r * LONG / ROWS, m = c.mid(z);
                for (int i = 0; i < w; i++) {
                    float d = D[i], e = U.clamp(d, -inner, inner), x = m + e;
                    float y = c.height(x, z, g), more = d - e;
                    if (more != 0) {
                        // Hills beyond the woods.
                        y += U.abs(more) * (0.24f + 0.16f * U.noise(z / 60, d > 0 ? 5 : 6)) + 4 * U.noise(z / 34, d / 30, 8) * U.sat(U.abs(more) / 40);
                        x = m + d;
                    }
                    v[o] = x; v[o + 1] = y; v[o + 2] = z;
                    float l = 1 / U.sqrt(1 + g[1] * g[1] + g[2] * g[2]);
                    v[o + 3] = -g[1] * l; v[o + 4] = l; v[o + 5] = -g[2] * l;
                    v[o + 6] = d; v[o + 7] = z;
                    o += 8;
                }
            }
            return v;
        }

        private static final int SIZE = 512;

        /** Shade, deep snow and marks of one stretch, seen from above: 92 m square. */
        private static byte[] map(Course c, float z0, float[] sun) {
            float per = 92f / SIZE;
            float[] sh = new float[SIZE * SIZE];
            float sx = -sun[0] / sun[1], sz = -sun[2] / sun[1];
            for (Course.Thing t : c.things) {
                if (t.kind == Course.POST) continue;
                float h = t.kind == Course.TREE ? t.size : t.kind == Course.SNOWMAN ? 1.8f * t.size : t.kind == Course.HOUSE ? t.size * 1.0f : t.size * 0.8f;
                if (t.z + h * 2.5f < z0 || t.z - h * 2.5f > z0 + 92) continue;
                float tx = t.x - c.mid(t.z) + 46, tz = t.z - z0;
                float foot = t.kind == Course.TREE ? 0.24f * t.size : t.kind == Course.HOUSE ? 0.62f * t.size : t.kind == Course.SNOWMAN ? 0.5f : 0.85f * t.size;
                // The shadow of a cone or a block, laid along the ground.
                float len = h * U.sqrt(sx * sx + sz * sz), ux = sx / U.sqrt(sx * sx + sz * sz), uz = sz / U.sqrt(sx * sx + sz * sz);
                float reach = len + foot;
                int a0 = Math.max(0, (int) ((tx - reach) / per)), a1 = Math.min(SIZE - 1, (int) ((tx + reach) / per));
                int b0 = Math.max(0, (int) ((tz - reach) / per)), b1 = Math.min(SIZE - 1, (int) ((tz + reach) / per));
                for (int b = b0; b <= b1; b++) for (int a = a0; a <= a1; a++) {
                    float px = (a + 0.5f) * per - tx, pz = (b + 0.5f) * per - tz;
                    float al = px * ux + pz * uz, ac = U.abs(-px * uz + pz * ux);
                    float q = al / len;
                    float w;
                    if (t.kind == Course.TREE) {
                        if (q < 0.1f) w = U.sqrt(Math.max(0, foot * foot - Math.min(0, al) * Math.min(0, al)));
                        else w = foot * 1.05f * (1 - q) * (0.80f + 0.26f * U.abs(U.sin(q * 15)));
                    } else w = q < 0 ? U.sqrt(Math.max(0, foot * foot - al * al)) : q < 0.75f ? foot : foot * U.sqrt(Math.max(0, 1 - (q - 0.75f) * (q - 0.75f) / 0.07f));
                    float soft = 0.10f + 0.35f * U.sat(q);
                    float s = U.sat((w - ac) / soft + 0.5f) * (1 - 0.35f * U.sat(q));
                    if (q > 1.02f) s = 0;
                    int o = b * SIZE + a;
                    if (s > sh[o]) sh[o] = s;
                }
            }
            // Things to do throw theirs too: a block as long, wide and high as they are.
            for (Course.Thing t : c.works) {
                float h = t.kind == Course.RAIL ? 0.5f : t.high;
                if (h <= 0 || t.sway > 0 || t.z + 24 < z0 || t.z - 24 > z0 + 92) continue;
                float tx = t.x - c.mid(t.z) + 46, tz = t.z - z0, reach = Math.max(t.len, t.wide) / 2 + 2.5f * h;
                float wide = t.kind == Course.RAIL ? 0.22f : t.kind == Course.BUTTON ? 1.35f : t.wide / 2, len = t.kind == Course.BUTTON ? 1.35f : t.kind == Course.LOG ? 0.28f : t.len / 2;
                float sn = U.sin(t.dir), cs = U.cos(t.dir);
                int a0 = Math.max(0, (int) ((tx - reach) / per)), a1 = Math.min(SIZE - 1, (int) ((tx + reach) / per));
                int b0 = Math.max(0, (int) ((tz - reach) / per)), b1 = Math.min(SIZE - 1, (int) ((tz + reach) / per));
                for (int b = b0; b <= b1; b++) for (int a = a0; a <= a1; a++) {
                    float most = 0, bend = c.mid(z0 + (b + 0.5f) * per) - c.mid(t.z);
                    for (int k = 0; k < 6; k++) {
                        float up = h * k / 5, px = (a + 0.5f) * per - tx + bend - sx * up, pz = (b + 0.5f) * per - tz - sz * up;
                        float al = px * sn + pz * cs, ac = U.abs(px * cs - pz * sn);
                        if (t.kind == Course.RAMP && up > Course.rise(t, U.clamp(al + len, 0, t.len)) + 0.05f) continue;
                        most = Math.max(most, U.sat((len - U.abs(al)) / 0.12f + 0.5f) * U.sat((wide - ac) / 0.12f + 0.5f));
                    }
                    int o = b * SIZE + a;
                    if (most > sh[o]) sh[o] = most;
                }
            }
            byte[] m = new byte[SIZE * SIZE * 4];
            for (int b = 0; b < SIZE; b++) {
                float z = z0 + (b + 0.5f) * per, half = c.half(z), pw = c.spec.powder;
                float wob = 1.1f * U.noise(z / 5.5f, 3), wob2 = 1.1f * U.noise(z / 5.5f, 4);
                float tr = c.tracked(z);
                float start = U.sat((0.5f - U.abs(z)) * 3), end = z > c.length - 0.9f && z < c.length + 0.9f ? 1 : 0;
                for (int a = 0; a < SIZE; a++) {
                    float d = (a + 0.5f) * per - 46, o = U.abs(d) - half - (d > 0 ? wob : wob2);
                    int k = (b * SIZE + a) * 4;
                    m[k] = (byte) (int) (sh[b * SIZE + a] * 235);
                    m[k + 1] = (byte) (int) (255 * Math.max(pw * 0.75f, U.step(-0.2f, 0.5f, o)));
                    float mark = 0;
                    if (U.abs(d) < 11) mark = Math.max(start, end * ((((int) Math.floor(d) + (z > c.length ? 1 : 0)) & 1) == 0 ? 1 : 0));
                    m[k + 2] = (byte) (int) (mark * 255);
                    // How far from the middle of the track, half of the range being its edge; and the loose snow beside it.
                    float to = tr > 0 ? U.mix(9, c.beside(d + c.mid(z), z), tr) / (2 * c.track()) : 1;
                    m[k + 3] = (byte) (int) (255 * U.sat(to));
                    if (to > 0.5f && tr > 0) m[k + 1] = (byte) (int) Math.max(m[k + 1] & 255, 255 * 0.7f * tr * U.step(0.5f, 0.62f, to));
                }
            }
            return m;
        }
    }

    public void show(Baked b) {
        for (int i : chunkV) gl.delete(i);
        for (int i : chunkMap) gl.deleteTexture(i);
        course = b.course;
        look = b.look;
        int n = b.corners.length, w = D.length;
        for (Mesh m : worksOf) if (m != null) { gl.delete(m.vbo); gl.delete(m.ibo); }
        worksOf = b.works;
        for (Mesh m : worksOf) if (m != null) m.upload(gl);
        chunkV = new int[n];
        chunkMap = new int[n];
        chunkZ = b.z;
        for (int i = 0; i < n; i++) {
            chunkV[i] = gl.buffer(b.corners[i], b.corners[i].length, false);
            chunkMap[i] = gl.texture(Baked.SIZE, Baked.SIZE, 1, b.maps[i], false, true);
        }
        if (chunkI < 0) {
            int[] ix = new int[ROWS * (w - 1) * 6];
            int k = 0;
            for (int r = 0; r < ROWS; r++) for (int i = 0; i < w - 1; i++) {
                int o = r * w + i;
                ix[k++] = o; ix[k++] = o + w; ix[k++] = o + 1;
                ix[k++] = o + 1; ix[k++] = o + w; ix[k++] = o + w + 1;
            }
            chunkI = gl.indices(ix);
            chunkN = k;
        }
        String q = "quilt" + look.quilt + ".bin";
        if (!q.equals(quiltName)) {
            if (quilt >= 0) gl.deleteTexture(quilt);
            int[] h = new int[3];
            byte[] t = Assets.tile(q, h);
            quilt = gl.texture(h[0], h[1], 1, t, true, true);
            quiltName = q;
        }
        System.arraycopy(look.sunDir(), 0, sun, 0, 3);
        for (int i = 0; i < 20; i++) {
            float[] c = Look.rgb(look.things[i]);
            pal[i * 4] = c[0]; pal[i * 4 + 1] = c[1]; pal[i * 4 + 2] = c[2]; pal[i * 4 + 3] = look.glow[i];
        }
    }

    /** Seen from far above: everything is drawn, and the haze is thin. */
    public boolean high;
    /** How far the change to that has come, 0..1. */
    public float up;
    /** Who must stay in sight (x, y, z), and how wide a gap is made in what stands before them; 0 for none. */
    public final float[] clear = new float[4];
    /** The eye is turning round the skier: the land shows on all sides. */
    public boolean round;
    private final float[] pal = new float[80];

    public void sky(String name) {
        if (name.equals(skyName)) return;
        int[] s = new int[2];
        byte[] b = Assets.source.picture(name, s);
        if (sky >= 0) gl.deleteTexture(sky);
        sky = gl.texture(s[0], s[1], 1, b, false, true);
        skyName = name;
    }

    // ---- One picture -------------------------------------------------------------------------------------------------

    public void begin(int w, int h, float dt) {
        time += dt;
        gl.viewport(w, h);
        cam.ready(w, h);
        float[] f = Look.rgb(look.fog);
        gl.clear(f[0], f[1], f[2]);
        gl.depth(false, false);
        gl.cull(false);
        gl.blend(Gl.OFF);
        if (sky >= 0) {
            use(SKY);
            gl.bindTexture(0, sky, false);
            gl.sampler(u("uSky"), 0);
            gl.set4v(u("uRay"), 4, cam.rays);
            gl.set4(u("uSpan"), 2.618f, 0.62f, 0.654f, 0);
            gl.set4(u("uAir"), f[0], f[1], f[2], 0.42f);
            gl.bind(skyQuad, 0, SKY_S, false);
            gl.unbind(1);
            gl.triangles(0, 3);
        }
        gl.depth(true, true);
    }

    /** Draws what follows over the picture so far, seen from cam. */
    public void over(int w, int h) {
        cam.ready(w, h);
        gl.clearDepth();
        gl.depth(true, true);
        gl.blend(Gl.OFF);
        high = false;
        up = 0;
    }

    /** A figure by itself, without a shadow. */
    public void figure(Figure f) {
        use(SKIER);
        gl.set4(u("uFog"), 0, 0, 0, 0);
        gl.set1(u("uShadow"), 0);
        gl.set4(u("uFlat"), 0, 0, 0, 0);
        gl.set4(u("uClear"), 0, 0, 0, 0);
        body(f);
    }

    private boolean seen(float z, float far) {
        if (high) return true;
        float dz = z - cam.eye[2];
        return dz > (round ? -far : -14) && dz < far;
    }

    public void ground() {
        use(GROUND);
        gl.sampler(u("uStitch"), 0); gl.sampler(u("uQuilt"), 2); gl.sampler(u("uMap"), 3);
        gl.bindTexture(0, stitch, true); gl.bindTexture(2, quilt, false);
        float[] c = Look.rgb(look.snow);
        gl.set4(u("uSnow"), c[0], c[1], c[2], look.patch);
        c = Look.rgb(look.snow2);
        gl.set4(u("uSnow2"), c[0], c[1], c[2], look.thread);
        c = Look.rgb(look.deep);
        gl.set4(u("uDeep"), c[0], c[1], c[2], 1);
        c = Look.rgb(look.seam);
        gl.set4(u("uSeam"), c[0], c[1], c[2], look.seams);
        c = Look.rgb(look.track);
        gl.set4(u("uTrack"), c[0], c[1], c[2], 0.85f);
        gl.set4(u("uCord"), pal[24], pal[25], pal[26], 1 - up);
        gl.set4(u("uSize"), 1 + up, 0, 0, 0);
        // Whatever moves carries its shadow with it.
        java.util.Arrays.fill(blobs, 0);
        int nb = 0;
        if (!high) for (Course.Thing t : course.works) {
            float dz = t.z - cam.eye[2];
            if (t.sway == 0 || dz < -2 || dz > 170 || nb == 6) continue;
            boolean pom = t.kind == Course.POM;
            float up = pom ? t.y - t.high + 0.85f : t.size;
            blobs[nb * 4] = t.x - sun[0] / sun[1] * up;
            blobs[nb * 4 + 1] = t.z - sun[2] / sun[1] * up;
            blobs[nb * 4 + 2] = pom ? 0.85f : t.size * 1.05f;
            blobs[nb * 4 + 3] = pom ? 0.85f : 0.9f;
            nb++;
        }
        gl.set4v(u("uBlob"), 6, blobs);
        gl.unbind(3);
        for (int i = 0; i < chunkV.length; i++) {
            if (!high && chunkZ[i] + LONG < cam.eye[2] - (round ? 640 : 12) || chunkZ[i] > cam.eye[2] + (high ? 4000 : 640)) continue;
            gl.bindTexture(3, chunkMap[i], false);
            gl.set4(u("uChunk"), chunkZ[i], 0, 0, 0);
            gl.bind(chunkV[i], 0, GROUND_S, false);
            gl.indexed(chunkI, chunkN, 0);
        }
    }

    private void copy(int kind, float x, float y, float z, float turn, float size, float tint, float bx, float bz) {
        float[] c = copies[kind];
        int o = copyN[kind] * 8;
        if (o + 8 > c.length) return;
        c[o] = x; c[o + 1] = y; c[o + 2] = z; c[o + 3] = turn;
        c[o + 4] = size; c[o + 5] = tint; c[o + 6] = bx; c[o + 7] = bz;
        copyN[kind]++;
    }

    /** A second gate colour, for the other lane. */
    public void things(int nextGate, int lane) {
        java.util.Arrays.fill(copyN, 0);
        float fx = cam.dir[0], fz = cam.dir[2], l = 1 / U.sqrt(fx * fx + fz * fz + 1e-6f);
        fx *= l; fz *= l;
        float spread = (float) Math.tan(cam.fov * U.PI / 360) * cam.aspect * 1.12f + 0.06f;
        for (Course.Thing t : course.things) {
            float dx = t.x - cam.eye[0], dz = t.z - cam.eye[2];
            float ahead = dx * fx + dz * fz, side = U.abs(dx * fz - dz * fx);
            if (ahead < -6 || !high && ahead > 430 || side > ahead * spread + 9) continue;
            float tint = U.hash(t.id * 31) * 0.98f + 0.01f, k = t.hit < 1.6f ? U.exp(-t.hit * 3.2f) * U.sin(t.hit * 17) : 0;
            float v = Math.max(4, U.sqrt(t.hitX * t.hitX + t.hitZ * t.hitZ)), bx = t.hitX / v * k, bz = t.hitZ / v * k;
            switch (t.kind) {
                case Course.TREE: copy((ahead < 62 ? FIR : FAR) + t.id % 3, t.x, t.y - 0.1f, t.z, t.turn, t.size * (1 + 0.8f * up), tint, bx, bz); break;
                case Course.ROCK: copy(ROCK, t.x, t.y, t.z, t.turn, t.size, 0.1f, 0, 0); break;
                case Course.SNOWMAN: copy(SNOWMAN, t.x, t.y - 0.05f, t.z, t.turn, t.size, -0.01f, bx * 4, bz * 4); break;
                case Course.HOUSE: copy(HUT, t.x, t.y - 0.25f, t.z, t.turn, t.size, -0.01f, 0, 0); break;
                default:
            }
        }
        for (Course.Thing t : course.works) {
            if (t.sway == 0 && t.kind != Course.BUTTON || !seen(t.z, 260)) continue;
            float k = t.hit < 1.6f ? U.exp(-t.hit * 3.2f) * U.sin(t.hit * 17) : 0;
            switch (t.kind) {
                case Course.BUTTON: copy(BUTTON, t.x, t.y - 0.10f * k, t.z, t.dir, 1 + 0.14f * k, -0.01f, 0, 0); break;
                case Course.BALL: copy(WOOL, t.x, t.y + t.size * 0.94f, t.z, t.dir, t.size, 100 - t.roll, 0, 0); break;
                case Course.PENGUIN: {
                    // Waddling: from foot to foot with a hop in it; a knock sends them up.
                    float w = time * 9 + t.phase * 5, hop = 0.05f * U.abs(U.sin(w)) + (t.hit < 0.9f ? 1.6f * U.sin(t.hit / 0.9f * U.PI) : 0);
                    copy(PENGUIN, t.x, t.y + hop, t.z, t.dir + t.side * (U.PI / 2 + 0.6f) + 0.10f * U.sin(w) + (t.hit < 0.9f ? t.hit * 7 : 0), 0.80f, 100 + 0.13f * U.sin(w), 0, 0);
                    break;
                }
                case Course.POM: {
                    float top = t.high - 0.85f + 7.65f, cy = t.y;
                    copy(GALLOWS, t.x0, t.high - 0.85f, t.z, t.dir, 1, -0.01f, 0, 0);
                    copy(POM, t.x, cy, t.z, t.dir, t.size, 100 + 0.7f * k, 0, 0);
                    for (int i = 1; i <= 14; i++) { float q = i / 15f; copy(BEAD, U.mix(t.x, t.x0, q), U.mix(cy, top, q), t.z, 0, 0.075f, -0.01f, 0, 0); }
                    break;
                }
                default:
            }
        }
        for (Course.Gate g : course.gates) {
            if (!seen(g.z, 330)) continue;
            float cs = U.cos(g.dir), sn = U.sin(g.dir), w = g.wide * 0.5f;
            boolean mine = g.lane == 0 || g.lane == lane;
            for (int s = -1; s <= 1; s += 2) {
                float x = g.x + s * cs * w, z = g.z - s * sn * w;
                copy(GATEP, x, course.height(x, z, null), z, g.dir + (s > 0 ? U.PI : 0), 1, mine ? 0.01f : -0.9f, 0, 0);
            }
        }
        float fin = course.length, m = course.mid(fin);
        if (seen(fin, 460)) copy(ARCH, m, course.height(m, fin, null), fin, 0, 1, -0.01f, 0, 0);
        if (seen(-13, 60)) copy(START, course.mid(-13), course.height(course.mid(-13), -13, null), -13, 0, 1, -0.01f, 0, 0);
        for (int i = 0; i < 9; i++) for (int s = -1; s <= 1; s += 2) {
            float z = fin + 3 + i * 6, x = course.mid(z) + s * (course.half(z) - 1);
            if (seen(z, 200)) copy(BUNT, x, course.height(x, z, null), z, 0, 1, -0.01f, 0, 0);
        }
        use(PROP);
        gl.set4v(u("uPal"), 20, pal);
        gl.set1(u("uTime"), time);
        gl.set4(u("uClear"), clear[0], clear[1], clear[2], clear[3]);
        for (int k = 0; k < KINDS; k++) {
            if (copyN[k] == 0) continue;
            gl.update(copyB[k], copies[k], copyN[k] * 8);
            gl.bind(kinds[k].vbo, 0, Mesh.SIZES, false);
            gl.bind(copyB[k], 5, COPY_S, true);
            gl.indexed(kinds[k].ibo, kinds[k].m, copyN[k]);
        }
        if (oneCopy < 0) oneCopy = gl.buffer(new float[]{0, 0, 0, 0, 1, -0.01f, 0, 0}, 8, false);
        for (int i = 0; i < worksOf.length; i++) {
            if (worksOf[i] == null || !high && (chunkZ[i] + LONG < cam.eye[2] - (round ? 200 : 8) || chunkZ[i] > cam.eye[2] + 300)) continue;
            gl.bind(worksOf[i].vbo, 0, Mesh.SIZES, false);
            gl.bind(oneCopy, 5, COPY_S, true);
            gl.indexed(worksOf[i].ibo, worksOf[i].m, 1);
        }
        gl.unbind(5);
    }

    // ---- Lines of thread ---------------------------------------------------------------------------------------------

    private final float[] trail = new float[10 * 2 * 1400];
    private final int trailB;

    /** The last stretch of a line, or all of it when back is large. */
    public void trail(Trail t, float[] col, float back, float wide, float strength) {
        if (t.n < 2) return;
        int step = 1;
        float upto = t.p[(t.n - 1) * Trail.F + 5];
        int first = 0;
        if (back < upto) for (first = t.n - 1; first > 0 && t.p[first * Trail.F + 5] > upto - back; first--) { }
        while ((t.n - first) / step > 1380) step++;
        int o = 0;
        for (int i = first; i < t.n; i += step) {
            int k = i * Trail.F;
            float[] p = t.p;
            float px = p[k + 4], pz = -p[k + 3], fade = back < upto ? U.sat((p[k + 5] - upto + back) / 12) : 1;
            for (int s = -1; s <= 1; s += 2) {
                float x = p[k] + px * Trail.HALF * s, z = p[k + 2] + pz * Trail.HALF * s;
                o = put(o, x, p[k + (s < 0 ? 8 : 9)] + 0.02f, z, s, p[k + 5], p[k + 6], p[k + 7] * fade * strength, col);
                // Where they flew along the thread turns to gold.
                float gold = p[k + 10];
                if (gold > 0) { trail[o - 3] = U.mix(col[0], 1.0f, gold); trail[o - 2] = U.mix(col[1], 0.76f, gold); trail[o - 1] = U.mix(col[2], 0.16f, gold); }
            }
        }
        strip(o, wide);
    }

    /** The whole of a line, broad enough to be seen from far above; part 0..1 of it, from the top. */
    public void embroider(Trail t, float[] col, float half, float wide, float part, float end) {
        int n = (int) (t.n * part), step = 1 + n / 1300, o = 0;
        for (int i = 0; i < n; i += step) {
            int a = Math.max(0, i - 6) * Trail.F, b = Math.min(t.n - 1, i + 6) * Trail.F, k = i * Trail.F;
            float[] p = t.p;
            if (p[k + 2] > end) break;
            float dx = p[b] - p[a], dz = p[b + 2] - p[a + 2], l = half / Math.max(1e-3f, U.sqrt(dx * dx + dz * dz));
            for (int s = -1; s <= 1; s += 2) {
                float x = p[k] + dz * l * s, z = p[k + 2] - dx * l * s;
                o = put(o, x, Math.max(p[k + 1], course.height(x, z, null)) + 0.6f * up, z, s, p[k + 5] * 0.46f / half, 0, 1, col);
            }
        }
        if (o > 20) strip(o, wide);
    }

    /** An earlier line, tacked faintly: x every 8 m from the start. */
    public void ghost(float[] x, float[] col, float from, float to) {
        int o = 0;
        for (float z = Math.max(1, from); z < to && z < x.length * 8 - 10; z += 1.6f) {
            int i = (int) (z / 8);
            float t = z / 8 - i, px = U.mix(x[i], x[i + 1], t * t * (3 - 2 * t)), al = 0.40f * U.sat((z - from) / 14) * U.sat((to - z) / 30);
            for (int s = -1; s <= 1; s += 2) o = put(o, px + 0.46f * s, snow(course, px + 0.46f * s, z) + 0.02f, z, s, z * 0.8f, 0, 1.001f + al, col);
        }
        if (o > 20) strip(o, 1);
    }

    /** How high the snow is as drawn: flat between its corners, where the true slope is round. What lies on it needs this. */
    static float snow(Course c, float x, float z) {
        float step = LONG / ROWS, f = (z + Course.BEFORE) / step, r = (float) Math.floor(f), t = f - r;
        float z0 = r * step - Course.BEFORE, z1 = z0 + step, m0 = c.mid(z0), m1 = c.mid(z1);
        float g = (x - U.mix(m0, m1, t)) / Course.CELL, i = (float) Math.floor(g), s = g - i;
        if (U.abs(g) > Course.HALF - 2) return c.height(x, z, null);
        float a = c.height(m0 + (i + 1) * Course.CELL, z0, null), b = c.height(m1 + i * Course.CELL, z1, null);
        if (s + t < 1) return a * s + b * t + c.height(m0 + i * Course.CELL, z0, null) * (1 - s - t);
        return a * (1 - t) + b * (1 - s) + c.height(m1 + (i + 1) * Course.CELL, z1, null) * (s + t - 1);
    }

    private int put(int o, float x, float y, float z, float a, float b, float c, float d, float[] col) {
        trail[o] = x; trail[o + 1] = y; trail[o + 2] = z;
        trail[o + 3] = a; trail[o + 4] = b; trail[o + 5] = c; trail[o + 6] = d;
        trail[o + 7] = col[0]; trail[o + 8] = col[1]; trail[o + 9] = col[2];
        return o + 10;
    }

    private void strip(int o, float wide) {
        use(TRAIL);
        gl.set1(u("uWide"), wide);
        gl.blend(Gl.ALPHA);
        gl.depth(true, false);
        gl.offset(-3);
        gl.update(trailB, trail, o);
        gl.bind(trailB, 0, TRAIL_S, false);
        gl.unbind(3);
        gl.strip(0, o / 10);
        gl.offset(0);
        gl.depth(true, true);
        gl.blend(Gl.OFF);
    }

    /** The way ahead as a tacked line: points x, z. */
    public void tack(float[] xz, int n, float shift, float[] col, float strength) {
        int o = 0;
        float along = shift;
        for (int i = 0; i < n; i++) {
            int a = Math.max(0, i - 1) * 2, b = Math.min(n - 1, i + 1) * 2;
            float dx = xz[b] - xz[a], dz = xz[b + 1] - xz[a + 1], l = 1 / Math.max(1e-4f, U.sqrt(dx * dx + dz * dz));
            if (i > 0) { float ex = xz[i * 2] - xz[i * 2 - 2], ez = xz[i * 2 + 1] - xz[i * 2 - 1]; along += U.sqrt(ex * ex + ez * ez); }
            float s0 = strength * U.sat(i / 3f) * U.sat((n - 1 - i) / (n * 0.5f));
            for (int s = -1; s <= 1; s += 2) {
                float x = xz[i * 2] + dz * l * 0.46f * s, z = xz[i * 2 + 1] - dx * l * 0.46f * s;
                o = put(o, x, snow(course, x, z) + 0.02f, z, s, along, 0, 1.001f + s0, col);
            }
        }
        if (o > 0) strip(o, 1);
    }

    // ---- Skiers --------------------------------------------------------------------------------------------------------

    private void body(Figure f) {
        gl.set4v(u("uB"), 45, f.bones);
        gl.set1(u("uFlex"), f.flex);
        gl.set4(u("uFace"), f.goggles, f.lids, f.glanceX, f.glanceY);
        gl.set4(u("uMood"), f.glad, f.keen, f.mouth, 0);
        gl.set4v(u("uCol"), 16, f.outfit.a);
        gl.set4v(u("uCol2"), 16, f.outfit.b);
        gl.bind(skierV, 0, SKIER_S, false);
        gl.unbind(6);
        gl.indexed(bodyIx[f.outfit.hat], bodyN[f.outfit.hat], 0);
        if (f.outfit.scarf) scarf(f);
    }

    public void skier(Figure f, Skier s) {
        use(SKIER);
        // Shadow first: the same body pressed flat along the light.
        float inv = 1 / U.sqrt(1 + s.ground[1] * s.ground[1] + s.ground[2] * s.ground[2]);
        float nx = -s.ground[1] * inv, ny = inv, nz = -s.ground[2] * inv;
        gl.set4(u("uFlat"), sun[0], sun[1], sun[2], 1);
        gl.set4(u("uFlatN"), nx, ny, nz, nx * s.x + ny * s.ground[0] + nz * s.z);
        gl.set1(u("uShadow"), 0.62f);
        gl.blend(Gl.ALPHA);
        gl.depth(true, false);
        gl.offset(-4);
        gl.once(true);
        body(f);
        gl.once(false);
        gl.offset(0);
        gl.depth(true, true);
        gl.blend(Gl.OFF);
        gl.set1(u("uShadow"), 0);
        gl.set4(u("uFlat"), 0, 0, 0, 0);
        gl.set4(u("uClear"), clear[0], clear[1], clear[2], rivals ? clear[3] : 0);
        body(f);
    }

    /** Whether the skiers drawn next may fade when they come too near. */
    public boolean rivals;

    private final float[] scarfV = new float[15 * 6 * 2 * Figure.KNOTS];
    private final int scarfB;

    private void scarf(Figure f) {
        // The tails use the skiers' shader with bones that change nothing.
        gl.set4v(u("uB"), 45, STILL);
        gl.set1(u("uFlex"), 0);
        gl.set4(u("uFace"), 0, 0, 0, 0);
        int o = 0;
        float rx = f.bones[12], rz = f.bones[20];
        for (int t = 0; t < 2; t++) {
            float[] p = f.tail[t];
            for (int i = 0; i < Figure.KNOTS - 1; i++) {
                int[][] c = {{i, 0}, {i, 1}, {i + 1, 1}, {i, 0}, {i + 1, 1}, {i + 1, 0}};
                for (int[] q : c) {
                    int a = Math.max(0, q[0] - 1) * 3, b = Math.min(Figure.KNOTS - 1, q[0] + 1) * 3, k = q[0] * 3;
                    float dx = p[b] - p[a], dy = p[b + 1] - p[a + 1], dz = p[b + 2] - p[a + 2];
                    float[] w = {rx, 0.12f * (t == 0 ? 1 : -1), rz}, d = {dx, dy, dz};
                    M4.unit(d);
                    float e = w[0] * d[0] + w[1] * d[1] + w[2] * d[2];
                    for (int j = 0; j < 3; j++) w[j] -= d[j] * e;
                    M4.unit(w);
                    float[] n = M4.cross(d, w);
                    if (n[0] * f.rear[0] + (n[1] * (f.rear[1] + 0.6f)) + n[2] * f.rear[2] < 0) for (int j = 0; j < 3; j++) n[j] = -n[j];
                    float s = q[1] == 0 ? -0.047f : 0.047f, al = q[0] * 0.095f;
                    scarfV[o] = p[k] + w[0] * s; scarfV[o + 1] = p[k + 1] + w[1] * s; scarfV[o + 2] = p[k + 2] + w[2] * s;
                    scarfV[o + 3] = n[0] + w[0] * Math.signum(s) * 0.5f; scarfV[o + 4] = n[1] + w[1] * Math.signum(s) * 0.5f; scarfV[o + 5] = n[2] + w[2] * Math.signum(s) * 0.5f;
                    scarfV[o + 6] = w[0]; scarfV[o + 7] = w[1]; scarfV[o + 8] = w[2];
                    scarfV[o + 9] = q[1] * 0.62f; scarfV[o + 10] = al;
                    scarfV[o + 11] = 12 + 16; scarfV[o + 12] = 0; scarfV[o + 13] = 1; scarfV[o + 14] = 0;
                    o += 15;
                }
            }
        }
        gl.update(scarfB, scarfV, o);
        gl.bind(scarfB, 0, SKIER_S, false);
        gl.triangles(0, o / 15);
    }

    private static final float[] STILL = new float[180];
    static { for (int b = 0; b < 15; b++) for (int i = 0; i < 3; i++) STILL[b * 12 + i * 5] = 1; }

    // ---- Tufts ----------------------------------------------------------------------------------------------------------

    private static final int MOST = 260;
    /** x y z vx vy vz age life size turn r g b */
    private final float[] tuft = new float[MOST * 13];
    private int tuftAt;
    private final float[] puffs = new float[MOST * 6 * 11];
    private final int puffB;

    public void tuft(float x, float y, float z, float vx, float vy, float vz, float life, float size, float[] c) {
        int o = tuftAt * 13;
        tuftAt = (tuftAt + 1) % MOST;
        tuft[o] = x; tuft[o + 1] = y; tuft[o + 2] = z; tuft[o + 3] = vx; tuft[o + 4] = vy; tuft[o + 5] = vz;
        tuft[o + 6] = 0; tuft[o + 7] = life; tuft[o + 8] = size; tuft[o + 9] = (x * 7 + z * 13) % 6.28f;
        tuft[o + 10] = c[0]; tuft[o + 11] = c[1]; tuft[o + 12] = c[2];
    }

    public void stepTufts(float dt) {
        for (int i = 0; i < MOST; i++) {
            int o = i * 13;
            if (tuft[o + 7] <= 0) continue;
            tuft[o + 6] += dt;
            if (tuft[o + 6] > tuft[o + 7]) { tuft[o + 7] = 0; continue; }
            float k = U.exp(-dt * 1.9f);
            tuft[o + 3] *= k; tuft[o + 4] = tuft[o + 4] * k - 5.5f * dt; tuft[o + 5] *= k;
            tuft[o] += tuft[o + 3] * dt; tuft[o + 1] += tuft[o + 4] * dt; tuft[o + 2] += tuft[o + 5] * dt;
        }
    }

    public void tufts() {
        int o = 0;
        float[] r = {cam.rays[4], cam.rays[5], cam.rays[6]}, up = {cam.rays[8], cam.rays[9], cam.rays[10]};
        M4.unit(r);
        M4.unit(up);
        for (int i = 0; i < MOST; i++) {
            int t = i * 13;
            if (tuft[t + 7] <= 0) continue;
            float a = tuft[t + 6] / tuft[t + 7], s = tuft[t + 8] * (0.55f + 0.75f * U.sqrt(a)), al = 1 - U.step(0.55f, 1, a);
            float[][] q = {{-1, -1}, {1, -1}, {1, 1}, {-1, -1}, {1, 1}, {-1, 1}};
            for (float[] c : q) {
                for (int j = 0; j < 3; j++) puffs[o + j] = tuft[t + j] + (r[j] * c[0] + up[j] * c[1]) * s;
                puffs[o + 3] = c[0]; puffs[o + 4] = c[1]; puffs[o + 5] = tuft[t + 9] + a * 2; puffs[o + 6] = 0;
                puffs[o + 7] = tuft[t + 10]; puffs[o + 8] = tuft[t + 11]; puffs[o + 9] = tuft[t + 12]; puffs[o + 10] = al;
                o += 11;
            }
        }
        if (o == 0) return;
        use(PUFF);
        gl.blend(Gl.ALPHA);
        gl.depth(true, false);
        gl.update(puffB, puffs, o);
        gl.bind(puffB, 0, PUFF_S, false);
        gl.unbind(3);
        gl.triangles(0, o / 11);
        gl.depth(true, true);
        gl.blend(Gl.OFF);
    }
}
