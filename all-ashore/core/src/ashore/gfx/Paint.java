package ashore.gfx;

import java.util.ArrayList;
import java.util.List;

/** Paints a picture: hidden plain shapes hold the masses, tens of thousands of loose strokes over them are the picture, and rough lines are drawn round it all. */
public final class Paint {
    /** How a place looks: sky, sun, air and ground. */
    public static final class Look {
        /** Seven rows: six colours from the sun outwards; then where the sun stands (turn, height), how much height darkens, how fast it goes. */
        public final float[] sky = new float[28];
        public float sunTurn = 2.4f, sunHigh = .5f, sun = 1; public float[] air = {.55f, .3f, .4f, .012f}; public float dunes = 1.2f, patch = .16f, wet; public int sand = Mat.SAND; public float bright = 1;
        public Look sky(float turn, float high, float up, float fast, int... rgb) { for (int i = 0; i < 6; i++) { int c = rgb[Math.min(i, rgb.length - 1)]; sky[i * 4] = (c >> 16 & 255) / 255f; sky[i * 4 + 1] = (c >> 8 & 255) / 255f; sky[i * 4 + 2] = (c & 255) / 255f; sky[i * 4 + 3] = 1; } sky[24] = turn; sky[25] = high; sky[26] = up; sky[27] = fast; return this; }
        public Look sun(float turn, float high, float strong) { sunTurn = turn; sunHigh = high; sun = strong; return this; }
        public Look air(int rgb, float thick) { air = new float[]{(rgb >> 16 & 255) / 255f, (rgb >> 8 & 255) / 255f, (rgb & 255) / 255f, thick}; return this; }
        public Look bed(int m, float d, float p, float w) { sand = m; dunes = d; patch = p; wet = w; return this; }
    }
    /** Something drawn this frame. */
    static final class Item { Body b; float[] bones; float[] map; float x, y, z, live, loose, line, wob, share, hue, spread, far; boolean shadow; int seed; }

    public Look look = new Look();
    /** The water's height, how strongly it shows, and the time; glitch 0 to 1 loosens everything; duo 1 or 2 shows two colours only. */
    public float sea = -99, seaShow, time, glitch, bright = 1, grey; public int duo; /** Is there sand, or only depth? */ public boolean ground = true;
    /** Fewer strokes on a slow phone: 1 is all. */
    /** A gap in what stands before her: middle, size (0 is none) how far she is, and how high her feet are. */
    public final float[] gap = new float[5];
    public float detail = 1;
    public final float[] eye = new float[3], vp = new float[16]; private final float[] view = new float[16], inv = new float[16], sm = new float[16], sunDir = new float[3];
    private float B2, sx, sy, fwdx, fwdz; public int w, h; private float midX, midZ;
    private Gl g; private boolean up; private int spr, pal, font; private int[] shadow; private int quad, bed, bedB, dot, dome; private static final int SM = 1024, BED = 72, DOME = 5200;
    private P wash, washB, washG, washH, shade, shadeB, stroke, strokeB, edge, edgeB, skyW, skyS, bedW, bedS, line, text;
    private final List<Item> items = new ArrayList<Item>(); private int used; private final ArrayList<Item> list = new ArrayList<Item>();
    /** Lines in the world, hidden by what stands before them; lines over everything; letters. */
    public final Lines world = new Lines(), over = new Lines(), letters = new Lines(), top = new Lines(), topLetters = new Lines();
    public final Letters type;
    private final byte[] sprites;

    /** A program with the places of what it needs. */
    private final class P {
        final int p, vp, sm, eye, sun, air, sea, duo, look, land, sky, b, map, str, ln, lc, ld, hue, mid, grid, iv, scr, hole, low; final int[] at;
        P(String v, String f, String... a) {
            p = g.program(v, f, a); vp = g.uniform(p, "VP"); sm = g.uniform(p, "SM"); eye = g.uniform(p, "Eye"); sun = g.uniform(p, "Sun"); air = g.uniform(p, "Air"); sea = g.uniform(p, "Sea"); duo = g.uniform(p, "Duo"); look = g.uniform(p, "Look"); land = g.uniform(p, "Land"); sky = g.uniform(p, "Sky"); b = g.uniform(p, "B"); map = g.uniform(p, "Map");
            str = g.uniform(p, "Str"); ln = g.uniform(p, "Ln"); lc = g.uniform(p, "Lc"); ld = g.uniform(p, "Ld"); hue = g.uniform(p, "Hue"); mid = g.uniform(p, "Mid"); grid = g.uniform(p, "Grid"); iv = g.uniform(p, "IV"); scr = g.uniform(p, "Scr"); hole = g.uniform(p, "Hole"); low = g.uniform(p, "Low"); at = new int[0];
            g.use(p); g.sampler(g.uniform(p, "Sh"), 1); g.sampler(g.uniform(p, "Pal"), 2); g.sampler(g.uniform(p, "Spr"), 0);
        }
        void on() {
            g.use(p); g.set4(hole, gap[0], gap[1], gap[2], gap[3]); g.set4(low, gap[4], 0, 0, 0); g.setMatrix(vp, Paint.this.vp); g.setMatrix(sm, Paint.this.sm); g.set4(eye, Paint.this.eye[0], Paint.this.eye[1], Paint.this.eye[2], h); g.set4(sun, sunDir[0], sunDir[1], sunDir[2], Paint.this.look.sun); float[] a = Paint.this.look.air; g.set4(air, a[0], a[1], a[2], a[3]); g.set4(sea, Paint.this.sea, seaShow, time, glitch);
            g.set4(duo, Paint.this.duo, 0, bright * Paint.this.look.bright, grey); g.set4(look, B2, sy, (float) Math.floor(time * 12), w); g.set4(land, Paint.this.look.dunes, Paint.this.look.sand, Paint.this.look.patch, Paint.this.look.wet); g.set4v(sky, 7, Paint.this.look.sky); g.set4(mid, midX, midZ, 300, 0);
        }
    }

    public Paint(Files f) { sprites = brush(); type = new Letters(f); }

    /** The graphics are new: everything is made again. */
    public void created(Gl gl) {
        g = gl; g.depth(true, true); spr = g.texture(256, 768, 2, sprites, true); pal = g.texture(4, 128, 4, Mat.table(), false); font = g.texture(type.w, type.h, 1, type.pic, true); shadow = g.depthTarget(SM);
        String[] v = {"p", "n", "m"}, vb = {"p", "n", "m", "bi", "bw"}, s = {"p", "n", "t", "a"}, sb = {"p", "n", "t", "a", "bi", "bw"}, e = {"p", "q", "fa", "fb", "s"}, eb = {"p", "q", "fa", "fb", "s", "bi", "bw"};
        wash = new P(Shaders.wash(false), Shaders.WASH_F, v); washB = new P(Shaders.wash(true), Shaders.WASH_F, vb); washG = new P(Shaders.wash(false), Shaders.WASH_GAP_F, v); washH = new P(Shaders.wash(true), Shaders.WASH_GAP_F, vb); shade = new P(Shaders.shade(false), Shaders.NOTHING_F, v); shadeB = new P(Shaders.shade(true), Shaders.NOTHING_F, vb);
        stroke = new P(Shaders.strokes(false), Shaders.STROKE_F, s); strokeB = new P(Shaders.strokes(true), Shaders.STROKE_F, sb); edge = new P(Shaders.edges(false), Shaders.EDGE_F, e); edgeB = new P(Shaders.edges(true), Shaders.EDGE_F, eb);
        skyW = new P(Shaders.SKYW, Shaders.SKYW_F, "p"); skyS = new P(Shaders.SKY, Shaders.STROKE_F, "a"); bedW = new P(Shaders.BED, Shaders.BED_F, "p"); bedS = new P(Shaders.BEDS, Shaders.STROKE_F, "a"); line = new P(Shaders.LINE, Shaders.LINE_F, "p", "u", "c"); text = new P(Shaders.LINE, Shaders.TEXT_F, "p", "u", "c");
        quad = g.buffer(new float[]{-1, -1, 3, -1, -1, 3}, 6, false); dot = g.buffer(new float[4096], 4096, false);
        float[] q = new float[(BED + 1) * (BED + 1) * 2]; for (int i = 0; i <= BED; i++) for (int j = 0; j <= BED; j++) { q[(i * (BED + 1) + j) * 2] = j * 2f / BED - 1; q[(i * (BED + 1) + j) * 2 + 1] = i * 2f / BED - 1; } bed = g.buffer(q, q.length, false);
        short[] t = new short[BED * BED * 6]; int k = 0; for (int i = 0; i < BED; i++) for (int j = 0; j < BED; j++) { int o = i * (BED + 1) + j; t[k++] = (short) o; t[k++] = (short) (o + 1); t[k++] = (short) (o + BED + 2); t[k++] = (short) o; t[k++] = (short) (o + BED + 2); t[k++] = (short) (o + BED + 1); } bedB = g.places(t, t.length);
        float[] d = new float[DOME * 4]; for (int i = 0; i < DOME; i++) { float y = -.8f + 1.8f * V.hash(i * 1.31 + 5), a = i * 2.399963f, r = (float) Math.sqrt(Math.max(0, 1 - y * y)); d[i * 4] = V.sin(a) * r; d[i * 4 + 1] = y; d[i * 4 + 2] = V.cos(a) * r; d[i * 4 + 3] = (i + .5f) / DOME; } dome = g.buffer(d, d.length, false); up = true;
    }
    public Gl gl() { return g; }
    public void size(int w, int h) { this.w = w; this.h = h; }

    /** Sets the eye. fov is the angle across the narrower side. */
    public void camera(float[] e, float[] t, float fov, float roll) {
        System.arraycopy(e, 0, eye, 0, 3); float asp = w / (float) h, fy = asp < 1 ? 2 * (float) Math.atan(Math.tan(fov / 2) / asp) : fov; if (fy > 1.45f) fy = 1.45f; float n = .15f, f = 600; float[] m = V.look(e, t, roll), p = V.eyes(fy, asp, n, f); System.arraycopy(m, 0, view, 0, 16); V.mul4(p, m, vp); V.invert(vp, inv); B2 = 2 * n * f / (f - n); sx = p[0]; sy = p[5];
        float fx = t[0] - e[0], fz = t[2] - e[2], l = Math.max(.01f, V.hyp(fx, fz)); fwdx = fx / l; fwdz = fz / l; midX = t[0]; midZ = t[2];
        float a = look.sunTurn, y = look.sunHigh; sunDir[0] = V.sin(a) * V.cos(y); sunDir[1] = V.sin(y); sunDir[2] = V.cos(a) * V.cos(y); used = 0; list.clear();
    }
    /** Middle of the shadows: near the hero. */
    public void shadows(float x, float y, float z, float r) { float[] c = {x, y, z}, e = {x + sunDir[0] * 60, y + sunDir[1] * 60, z + sunDir[2] * 60}; V.mul4(V.flat(r, 1, 140), V.look(e, c, 0), sm); }
    /** A place in the world to pixels: x, y, depth and how many pixels a metre takes there. False behind the eye. */
    public boolean spot(float x, float y, float z, float[] o) { float cw = vp[3] * x + vp[7] * y + vp[11] * z + vp[15]; if (cw < .1f) return false; o[0] = ((vp[0] * x + vp[4] * y + vp[8] * z + vp[12]) / cw * .5f + .5f) * w; o[1] = (.5f - (vp[1] * x + vp[5] * y + vp[9] * z + vp[13]) / cw * .5f) * h; o[2] = (vp[2] * x + vp[6] * y + vp[10] * z + vp[14]) / cw - .02f * B2 / (cw * Math.max(.1f, cw - .02f)); o[3] = h * .5f * sy / cw; return true; }
    /** How far in front of the eye a place is. */
    public float away(float x, float y, float z) { return vp[3] * x + vp[7] * y + vp[11] * z + vp[15]; }
    /** The way from the eye through a point of the picture. */
    public void ray(float px, float py, float[] o) { float a = px / w * 2 - 1, b = 1 - py / h * 2; float[] q = new float[4]; for (int r = 0; r < 4; r++) q[r] = inv[r] * a + inv[4 + r] * b + inv[8 + r] + inv[12 + r]; for (int i = 0; i < 3; i++) o[i] = q[i] / q[3] - eye[i]; V.unit(o, 0); }

    private Item item() { if (used == items.size()) items.add(new Item()); Item i = items.get(used++); list.add(i); return i; }
    /** Adds something that stands still. line: how thick it is outlined, in thousandths of the picture's height. */
    public void add(Body b, float line, boolean shadow) { Item i = item(); i.b = b; i.bones = null; i.map = null; i.x = b.cx; i.y = b.cy; i.z = b.cz; i.live = 0; i.loose = 0; i.line = line; i.wob = 2.6f; i.share = .34f; i.spread = 0; i.hue = 0; i.shadow = shadow; i.seed = 0; }
    /** Adds something with bones; x, y, z is its middle. live: share of strokes laid anew twelve times a second; hue 0 quiet lines, 1 loud ones. */
    public void add(Body b, float[] bones, float[] map, float x, float y, float z, float live, float loose, float line, float hue, float spread, int seed) { Item i = item(); i.b = b; i.bones = bones; i.map = map; i.x = x; i.y = y; i.z = z; i.live = live; i.loose = loose; i.line = line; i.wob = 1.5f; i.share = .55f; i.hue = hue; i.spread = spread; i.shadow = true; i.seed = seed; }

    private boolean seen(Item i, float grow) { float r = i.b.reach * grow, cw = vp[3] * i.x + vp[7] * i.y + vp[11] * i.z + vp[15]; if (cw < -r) return false; float cx = vp[0] * i.x + vp[4] * i.y + vp[8] * i.z + vp[12], cy = vp[1] * i.x + vp[5] * i.y + vp[9] * i.z + vp[13]; float q = Math.max(cw, 0); return Math.abs(cx) < q + r * (sx + 1) && Math.abs(cy) < q + r * (sy + 1); }
    private static final float[] NOMAP = new float[16];
    private void bones(P p, Item i) { if (i.bones == null) return; g.set4v(p.b, i.bones.length / 4, i.bones); g.set4v(p.map, 4, i.map == null ? NOMAP : i.map); }

    private static float[] hue(int... c) { float[] o = new float[16]; for (int i = 0; i < 4; i++) { o[i * 4] = (c[i] >> 16 & 255) / 255f; o[i * 4 + 1] = (c[i] >> 8 & 255) / 255f; o[i * 4 + 2] = (c[i] & 255) / 255f; o[i * 4 + 3] = .95f; } return o; }
    private static final float[] QUIET = hue(0x0d0f1c, 0x0d0f1c, 0xf3e9d2, 0xffa060), WARM = hue(0x0d0f1c, 0xf3e9d2, 0xffa060, 0xff3b2e), LOUD = hue(0xf3e9d2, 0xff3b2e, 0xd7f23a, 0x35e0d2), SHIP = hue(0x0d0f1c, 0x0d0f1c, 0x1a1030, 0xffb070);
    /** Counts for checks. */
    public int drawnStrokes, drawnTris;

    /** Only what has been drawn by hand, on a dark ground. */
    public void frameFlat() { if (!up) return; g.into(-1); g.viewport(w, h); g.clear(.05f, .06f, .11f); g.blend(Gl.OVER); lines(over, line, spr, false); lines(letters, text, font, false); lines(top, line, spr, false); lines(topLetters, text, font, false); }
    public void frame() {
        if (!up) return; drawnStrokes = drawnTris = 0; java.util.ArrayList<Item> see = new ArrayList<Item>();
        for (Item i : list) { i.b.ready(g); i.far = V.len(i.x - eye[0], i.y - eye[1], i.z - eye[2]); }
        // shadows
        g.blend(Gl.OFF); g.into(shadow[0]); g.viewport(SM, SM); g.clear(0, 0, 0); g.depth(true, true); for (int k = 0; k < 2; k++) { P p = k == 0 ? shade : shadeB; p.on(); for (Item i : list) if (i.shadow && (i.bones != null) == (k == 1)) { float x = sm[0] * i.x + sm[4] * i.y + sm[8] * i.z + sm[12], y = sm[1] * i.x + sm[5] * i.y + sm[9] * i.z + sm[13], r = i.b.reach * Math.abs(sm[0]) * 1.8f + i.b.reach * .03f; if (Math.abs(x) > 1 + r || Math.abs(y) > 1 + r) continue; bones(p, i); i.b.wash(g); } }
        g.into(-1); g.viewport(w, h); g.clear(.05f, .06f, .11f); g.bindTexture(0, spr); g.bindTexture(1, shadow[1]); g.bindTexture(2, pal);
        for (Item i : list) if (seen(i, i.bones == null ? 1.05f : 1.3f)) see.add(i);
        java.util.Collections.sort(see, new java.util.Comparator<Item>() { public int compare(Item a, Item b) { boolean p = a.bones != null, q = b.bones != null; return p != q ? (p ? 1 : -1) : Float.compare(b.far, a.far); } });
        // plain masses
        skyW.on(); g.setMatrix(skyW.iv, inv); g.depth(false, false); g.bind(quad, new int[]{2}, 0, false); g.triangles(0, 3);
        P wa = gap[2] > 0 ? washG : wash, wb = gap[2] > 0 ? washH : washB; g.depth(true, true); wa.on(); for (int k = see.size() - 1; k >= 0; k--) if (see.get(k).bones == null) { see.get(k).b.wash(g); drawnTris += see.get(k).b.nTris; } wb.on(); for (Item i : see) if (i.bones != null) { bones(wb, i); i.b.wash(g); drawnTris += i.b.nTris; }
        if (ground) { bedW.on(); g.bind(bed, new int[]{2}, 0, false); g.triangles(bedB, 0, BED * BED * 6); }
        // strokes, from far to near
        g.blend(Gl.OVER); g.depth(true, false); skyS.on(); g.bind(dome, new int[]{4}, 0, true); g.strips(8, DOME);
        if (ground) { bedS.on(); g.bind(dot, new int[]{1}, 0, true); float[][] G = {{9f, 3.6f}, {3.2f, 1.35f}, {1.15f, .52f}, {.44f, .20f}, {.17f, .085f}}; for (int k = 0; k < 5; k++) { int m = 44; g.set4(bedS.grid, G[k][0], m, 4 - k, G[k][1]); g.strips(8, m * m); drawnStrokes += m * m; } }
        float mn = h * .0050f / Math.max(.3f, detail);
        for (int k = 0; k < see.size(); ) {     // a run of still things: all strokes, then their edges
            Item i = see.get(k); P p = i.bones == null ? stroke : strokeB; p.on(); int to = k; while (to < see.size() && (i.bones == null ? see.get(to).bones == null : to == k)) to++;
            for (int j = k; j < to; j++) { Item a = see.get(j); float ppm = h * .5f * sy / Math.max(.6f, a.far - a.b.reach * (a.bones == null ? 1 : .6f)), wp = a.b.width * ppm; float keep = V.clamp(wp * wp * 1.02f / (mn * mn), .045f, 1); if (a.bones != null) keep = V.clamp(wp * wp * 6f / (mn * mn), .06f, 1); bones(p, a); float gl = Math.max(glitch, a.loose); g.set4(p.str, a.b.width, Math.min(1, a.live + gl * .9f), a.bones == null ? mn : mn * .55f, gl); int c = (int) Math.ceil(a.b.nStrokes * keep); a.b.strokes(g, c); drawnStrokes += c; }
            P e = i.bones == null ? edge : edgeB; e.on();
            for (int j = k; j < to; j++) { Item a = see.get(j); if (a.line <= 0 || a.b.nEdges == 0) continue; bones(e, a); float gl = Math.max(glitch, a.loose), px = h / 1000f; int tick = (int) (time * 12); float hot = Math.max(a.hue, gl);
                int passes = a.bones == null ? 1 : hot > .35f ? 3 : 2;
                for (int q = 0; q < passes; q++) { float sd = a.bones == null && gl < .1f ? a.seed + .5f : a.seed + q * 3.7f + (q == 0 && hot < .3f ? tick / 6 : tick / 2) % 97; g.set4(e.ln, a.line * px * (q == 0 ? 1 : .8f + hot * .6f), px * (a.wob + 5 * gl), V.clamp(a.share + gl * .3f - q * .12f, .1f, .9f), a.bones == null ? .9f : 3.1f); g.set4(e.lc, sd, .06f + a.b.width * .6f, 0, 0); g.set4(e.ld, a.x, a.y, a.z, px * (a.spread + gl * 14) * (q == 0 ? .3f : 1)); g.set4v(e.hue, 4, a.bones == null ? (gl > .4f ? LOUD : SHIP) : q == 0 && hot < .5f ? QUIET : hot > .35f ? LOUD : WARM); a.b.edges(g); } }
            k = to;
        }
        lines(world, line, spr, true); lines(over, line, spr, false); lines(letters, text, font, false); lines(top, line, spr, false); lines(topLetters, text, font, false);
    }
    private void lines(Lines l, P p, int tex, boolean depth) { if (l.n == 0) return; int b = l.send(g); g.depth(depth, false); g.use(p.p); g.set4(p.scr, 2f / w, 2f / h, 0, 0); g.bindTexture(0, tex); g.bind(b, Lines.KIND, 0, false); g.triangles(0, l.n / Lines.F); g.bindTexture(0, spr); }
    /** Height of the bed of the sea; the same sum as in the shader. */
    public static float dune(float x, float z, float d) { float s = V.step(13, 42, Math.abs(x)); return d * s * (V.sin(x * .11 + 1.3 * Math.sin(z * .05)) + .7f * V.sin(z * .08 + x * .03) + 1.2f); }
    // letters and lines on top of everything
    public void topWrite(String q, float x, float y, float px, float where, int rgb) { topLetters.ink(rgb, 1); type.write(topLetters, q, x, y, px, where); }
    public void write(String q, float x, float y, float px, float where, int rgb, float a) { letters.ink(rgb, a); type.write(letters, q, x, y, px, where); }
    public void topLine(float x0, float y0, float x1, float y1, float width, int rgb) { top.ink(rgb, 1).seed(x0 + y1); top.straight(x0, y0, x1, y1, width, 0); }
    public void clearLines() { world.clear(); over.clear(); letters.clear(); top.clear(); topLetters.clear(); }

    /** Twelve dry brush strokes: how much paint, and how light it is along each bristle. */
    private static byte[] brush() {
        int W = 256, H = 64, n = 12; byte[] o = new byte[W * H * n * 2]; java.util.Random r = new java.util.Random(3);
        for (int k = 0; k < n; k++) {
            float[] b = ramp(r, 26, H, 0, 1), end = ramp(r, 20, H, .60f, 1), st = ramp(r, 16, H, 0, .10f); float[][] g = new float[33][15]; for (float[] a : g) for (int i = 0; i < 15; i++) a[i] = r.nextFloat();
            for (int y = 0; y < H; y++) for (int x = 0; x < W; x++) {
                float u = x / (W - 1f), v = y / (H - 1f) * 2 - 1, gx = u * 13.99f, gy = y / 2f; int i = (int) gx, j = Math.min(31, (int) gy); float a = V.mix(V.mix(g[j][i], g[j][i + 1], gx - i), V.mix(g[j + 1][i], g[j + 1][i + 1], gx - i), gy - j), dry = b[y] * .75f + .25f * a;
                float al = V.step(0, .03f, u - st[y]) * V.step(0, .05f, end[y] - u) * V.step(0, .28f, dry + 1.05f - 1.15f * u * (.55f + .6f * (k % 3) / 2)); float e = 1 - (float) Math.pow(Math.abs(v + .10f * V.sin(u * 5 + k) * (k % 2)), 6); al *= V.step(0, .35f, e); int q = ((k * H + y) * W + x) * 2; o[q] = (byte) Math.round(al * 255); o[q + 1] = (byte) Math.round((.91f + .18f * b[y]) / 1.18f * 255);
            }
        }
        return o;
    }
    private static float[] ramp(java.util.Random r, int m, int n, float lo, float hi) { float[] a = new float[m + 1], o = new float[n]; for (int i = 0; i <= m; i++) a[i] = lo + (hi - lo) * r.nextFloat(); for (int i = 0; i < n; i++) { float x = i / (n - 1f) * (m - 1); int k = (int) x; o[i] = V.mix(a[k], a[k + 1], x - k); } return o; }
}
