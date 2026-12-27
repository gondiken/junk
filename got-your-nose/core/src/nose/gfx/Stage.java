package nose.gfx;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Draws the scene: a list of things with their places, lit by one big window, with shadows. */
public final class Stage {
    /** A shape as it lies in the graphics memory, or waits to. */
    public static final class Shape {
        final String name; float[] v; short[] f; int buf = -1, ind = -1, count; final int page;
        Shape(String name, float[] v, short[] f, int page) { this.name = name; this.v = v; this.f = f; this.count = f.length; this.page = page; }
        public boolean loose;       // changes from picture to picture
        public float[] v() { return v; }
    }
    /** Something to draw. */
    public static final class Item {
        public Shape shape; public final float[] m = new float[16]; public float r = 1, g = 1, b = 1, a = 1, white, sx, sy, sz, sw; public Bend bend; public boolean shade = true; float flat;
    }
    /** How a head is bent, and where its mouth opens. */
    public static final class Bend { public final float[] bulge = new float[12]; public float mx, my, mw, mh, pucker; }

    private static final int F = 13, SHADE = 1536;
    private final Files files; private final Map<String, Shape> shapes = new HashMap<String, Shape>();
    private final Map<Integer, int[]> pages = new HashMap<Integer, int[]>(); private final List<String> pageNames = new ArrayList<String>();
    private Gl gl; private int prog, progS, progW, wall; private int[] shade; private final Map<String, Integer> u = new HashMap<String, Integer>();
    private int w = 1080, h = 2160;
    private final List<Item> items = new ArrayList<Item>(); private int n;
    /** x, y, z and radius of round things that darken what is near. */
    private final float[] round = new float[40]; private int rounds;
    public final float[] view = new float[16], light = new float[16]; private final float[] eye = {0, .35f, -13.2f}, aim = {0, .2f, 0};
    public float shakeX, shakeY, zoom = 1, panX, panY, clock;
    /** The colours of the wall: corners, ring, middle (as shown), and of the air (as light). */
    public final float[] dark = {.54f, 0, .21f, .05f}, mid = {.74f, .17f, .37f, 0}, bright = {.87f, .38f, .55f, 0}, air = {.26f, .10f, .13f, 0}, side = {.95f, .36f, .55f, 0}; public int pattern = 0;
    public float key = 3.5f;

    public Stage(Files f) {
        files = f; ByteBuffer b = ByteBuffer.wrap(f.file("fruit.bin")).order(ByteOrder.LITTLE_ENDIAN); int c = b.getInt(); pageNames.add("parts");
        for (int i = 0; i < c; i++) {
            byte[] s = new byte[b.get()]; b.get(s); String name = new String(s); int nv = b.getInt(), nf = b.getInt(); float big = b.getFloat() / 32767; float[] v = new float[nv * F]; short[] t = new short[nf];
            for (int k = 0; k < v.length; k += F) {
                for (int j = 0; j < 3; j++) v[k + j] = b.getShort() * big; for (int j = 3; j < 9; j++) v[k + j] = b.get() / 127f; for (int j = 9; j < 11; j++) v[k + j] = (b.getShort() & 0xffff) / 65535f;
                int g = b.get() & 255; v[k + 11] = (g & 127) / 127f; if (g > 127) for (int j = 6; j < 9; j++) v[k + j] *= 2; v[k + 12] = (b.get() & 255) / 127f;
            }
            b.asShortBuffer().get(t); b.position(b.position() + nf * 2);
            int page = 0; if (name.startsWith("head-")) { page = pageNames.size(); pageNames.add(name); } shapes.put(name, new Shape(name, v, t, page));
        }
    }
    public Shape shape(String n) { Shape s = shapes.get(n); if (s == null) throw new IllegalArgumentException("no shape " + n); return s; }
    public boolean has(String n) { return shapes.containsKey(n); }
    /** The corners of a shape, thirteen numbers each, the first three its place. */
    public float[] corners(String n) { return shape(n).v; }
    /** A shape that is made anew all the time, coloured like one of the packed ones. */
    public Shape loose(int corners, short[] f) { Shape s = new Shape("loose", new float[corners * F], f, 0); s.loose = true; return s; }

    public void created(Gl g) {
        gl = g; u.clear(); pages.clear(); for (Shape s : shapes.values()) s.buf = s.ind = -1;
        prog = g.program(Look.VS, Look.FS, Look.ATTR); progS = g.program(Look.VS_SHADE, Look.FS_SHADE, Look.ATTR); progW = g.program(Look.VS_WALL, Look.FS_WALL, new String[]{"aP"});
        wall = g.buffer(new float[]{-1, -1, 3, -1, -1, 3}, 6, false); shade = g.depthTarget(SHADE); page(0);
    }
    public void size(int w, int h) { this.w = w; this.h = h; }
    public float aspect() { return w / (float) h; }

    private int[] page(int i) {
        int[] p = pages.get(i); if (p != null) return p;
        if (i > 0 && pages.size() > 4) for (Integer k : new ArrayList<Integer>(pages.keySet())) if (k > 0 && !used(k)) { int[] q = pages.remove(k); gl.freeTexture(q[0]); gl.freeTexture(q[1]); }
        p = new int[2]; int[] s = new int[2]; byte[] d = files.picture(pageNames.get(i) + "-c.jpg", s); p[0] = gl.texture(s[0], s[1], 4, d, true); d = files.picture(pageNames.get(i) + "-n.jpg", s); p[1] = gl.texture(s[0], s[1], 4, d, true); pages.put(i, p); return p;
    }
    private boolean used(int page) { for (int i = 0; i < n; i++) if (items.get(i).shape.page == page) return true; return false; }
    /** Reads a head's pictures now, so that the first picture with it doesn't stutter. */
    public void ready(String name) { if (gl != null) page(shape(name).page); }

    public void clear() { n = 0; rounds = 0; }
    public Item add(Shape s, float[] m) {
        if (n == items.size()) items.add(new Item()); Item i = items.get(n++); i.shape = s; System.arraycopy(m, 0, i.m, 0, 16); i.r = i.g = i.b = i.a = 1; i.white = i.sx = i.sy = i.sz = i.sw = 0; i.bend = null; i.shade = true; i.flat = 0; return i;
    }
    public Item add(String s, float[] m) { return add(shape(s), m); }
    public void round(float x, float y, float z, float r) { if (rounds < 10) { round[rounds * 4] = x; round[rounds * 4 + 1] = y; round[rounds * 4 + 2] = z; round[rounds * 4 + 3] = r; rounds++; } }

    private int loc(int p, String name) { String k = p + name; Integer i = u.get(k); if (i == null) u.put(k, i = gl.uniform(p, name)); return i; }
    private void four(int p, String name, float[] v) { gl.set4(loc(p, name), v[0], v[1], v[2], v[3]); }

    /** Works out where things land on the screen; called before anything is placed by it. */
    public void camera() {
        // the same width of the scene is seen on every phone
        float wide = 4.5f / zoom, dist = 13.2f, a = aspect(), tall = Math.max(8.3f / zoom, wide / a);
        float[] e = {eye[0] + panX + shakeX, eye[1] + panY + shakeY, eye[2]}, t = {aim[0] + panX + shakeX, aim[1] + panY + shakeY, aim[2]};
        V.mul4(V.eyes(2 * (float) Math.atan(tall / 2 / dist), a, 5, 40), V.look(e, t, 0), view);
        float d = 12; V.mul4(V.flat(4.4f, 2, 24), V.look(new float[]{-.462f * d, .606f * d, -.647f * d - 1}, new float[]{0, 0, -1}, 0), light);
    }
    /** Where a place in the scene is on the screen, in pixels from the top left. */
    public void screen(float x, float y, float z, float[] o) { float a = view[3] * x + view[7] * y + view[11] * z + view[15]; o[0] = ((view[0] * x + view[4] * y + view[8] * z + view[12]) / a * .5f + .5f) * w; o[1] = (.5f - (view[1] * x + view[5] * y + view[9] * z + view[13]) / a * .5f) * h; }

    /** The place in the scene under a point of the screen, on the upright sheet at depth z. */
    public void sheet(float px, float py, float z, float[] o) {
        float a = aspect(), tall = Math.max(8.3f / zoom, 4.5f / zoom / a), nx = (px / w * 2 - 1) * tall * a / 2 / 13.2f, ny = (1 - py / h * 2) * tall / 2 / 13.2f, ex = eye[0] + panX + shakeX, ey = eye[1] + panY + shakeY, d = z - eye[2];
        float s = (aim[1] - eye[1]) / 13.2f, k = d / (1 - s * ny); o[0] = ex + nx * k; o[1] = ey + (ny + s) * k;      // the view looks down a little
    }

    /** Everything placed so far becomes a dark outline of itself. */
    public void dim(float k) { for (int i = 0; i < n; i++) { Item t = items.get(i); t.r *= k; t.g *= k; t.b *= k; t.a = 1; t.flat = 1; } }

    public int triangles;
    /** Draws on top of what is there already. */
    public boolean over;
    public void draw(int target) {
        for (int i = 0; i < n; i++) { Shape s = items.get(i).shape; if (s.buf < 0) { s.buf = gl.buffer(s.v, s.v.length, s.loose); s.ind = gl.places(s.f, s.f.length); if (!s.loose && s.page > 0) { /* kept: heads are asked for their surface */ } } else if (s.loose) gl.update(s.buf, s.v, s.v.length); }
        gl.into(shade[0]); gl.viewport(SHADE, SHADE); gl.depth(true, true); gl.blend(Gl.OFF); gl.clear(0, 0, 0); gl.use(progS); gl.setMatrix(loc(progS, "uV"), light); pass(progS, true);
        gl.into(target); gl.viewport(w, h); if (!over) { gl.clear(0, 0, 0); gl.depth(false, false); gl.use(progW); four(progW, "uA", dark); four(progW, "uB", mid); four(progW, "uC", bright); gl.set4(loc(progW, "uF"), aspect(), .12f, pattern, clock); gl.bind(wall, new int[]{2}, 0, false); gl.triangles(0, 3); }
        gl.depth(true, true); gl.use(prog); gl.setMatrix(loc(prog, "uV"), view); gl.setMatrix(loc(prog, "uL"), light); gl.set4(loc(prog, "uE"), eye[0] + panX, eye[1] + panY, eye[2], 1); four(prog, "uAir", air); four(prog, "uAir2", side); gl.set4(loc(prog, "uKey"), 1, .93f, .84f, key);
        gl.set4v(loc(prog, "uO[0]"), 10, round); gl.set1(loc(prog, "uCount"), rounds); gl.sampler(loc(prog, "uC"), 0); gl.sampler(loc(prog, "uN"), 1); gl.sampler(loc(prog, "uD"), 2); gl.bindTexture(2, shade[1]); triangles = 0; pass(prog, false);
        gl.depth(false, false);
    }
    private static final float[] NONE = new float[12];
    private void pass(int p, boolean shadow) {
        int page = -1; boolean bent = true; gl.set4(loc(p, "uK"), 0, 0, 0, 0); gl.set4(loc(p, "uH"), 0, 0, 0, 0); gl.set4v(loc(p, "uB[0]"), 3, NONE);
        for (int i = 0; i < n; i++) {
            Item it = items.get(i); if (shadow && !it.shade) continue; Shape s = it.shape;
            if (!shadow && s.page != page) { int[] t = page(s.page); gl.bindTexture(0, t[0]); gl.bindTexture(1, t[1]); page = s.page; }
            if (it.bend != null) { Bend b = it.bend; gl.set4(loc(p, "uK"), b.pucker, 0, 0, 1); gl.set4(loc(p, "uH"), b.mx, b.my, b.mw, b.mh); gl.set4v(loc(p, "uB[0]"), 3, b.bulge); bent = true; }
            else if (bent) { gl.set4(loc(p, "uK"), 0, 0, 0, 0); gl.set4(loc(p, "uH"), 0, 0, 0, 0); bent = false; }
            gl.set4(loc(p, "uS"), it.sx, it.sy, it.sz, it.sw); gl.setMatrix(loc(p, "uM"), it.m);
            if (!shadow) { gl.set4(loc(p, "uTint"), it.r, it.g, it.b, it.a); gl.set4(loc(p, "uFx"), it.white, 0, 6, it.flat); triangles += s.count / 3; }
            gl.bind(s.buf, Look.SIZES, 0, false); gl.triangles(s.ind, 0, s.count);
        }
    }
    public Gl gl() { return gl; }
    public int width() { return w; }
    public int height() { return h; }
}
