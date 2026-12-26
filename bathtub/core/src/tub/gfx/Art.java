package tub.gfx;

import java.util.HashMap;
import java.util.Map;
import tub.game.Platform;

/** Loads the drawn sheets and puts pieces of them on the screen. Everything is in pixels from the top left. */
public final class Art {
    /** One piece of a sheet: where it lies there, its size, and where its top left is from its anchor, both in house units. */
    private static final class Piece { int sheet; float u0, v0, u1, v1, w, h, ox, oy; }
    private static final String[] SHEETS = {"parts", "people", "font", "past", "big"};
    /** These two are only loaded when first needed. */
    private static final int LATE = 3;
    /** Words have a warmth too, in hundredths: hot ones on cold ground, cold ones on hot. */
    public static final int INK = 98, GREY = 60, COLD = 2, OWN = -1;

    private final Gl gl;
    private final Platform box;
    private final Batch b = new Batch();
    private final Map<String, Piece> pieces = new HashMap<String, Piece>();
    private final int[] textures = new int[SHEETS.length];
    private final Map<String, int[]> pictures = new HashMap<String, int[]>();
    private final int program, uSize, uNight, look, uLook, uFrom, uSize2; private int canvas;
    private final int[] uLamp = new int[3];
    private final int noise;
    private int now = -1;
    private float w, h;
    /** For the next pieces: strength, how much warmer, how far it has come in, untouched by night, faded to a cold shape. */
    public float alpha = 1, mark, come = 1, lit, ghost;
    public int tint = OWN;
    /** The next pieces only add their warmth to what is there. */
    public boolean add;

    public Art(Gl gl, Platform box, int w, int h) {
        this.gl = gl; this.box = box; this.w = w; this.h = h;
        program = gl.program(Shaders.VERTEX, Shaders.HEAT); gl.use(program);
        uSize = gl.uniform(program, "uSize"); uNight = gl.uniform(program, "uNight");
        for (int i = 0; i < 3; i++) uLamp[i] = gl.uniform(program, "uLamp" + i);
        gl.setSampler(gl.uniform(program, "uPic"), 0); gl.setSampler(gl.uniform(program, "uNoise"), 1);
        look = gl.program(Shaders.VERTEX, Shaders.LOOK); gl.use(look); uLook = gl.uniform(look, "uLook"); uFrom = gl.uniform(look, "uFrom"); uSize2 = gl.uniform(look, "uSize"); gl.setSampler(gl.uniform(look, "uPic"), 0); gl.setSampler(gl.uniform(look, "uNoise"), 1); gl.use(program);
        int[] s = new int[2]; noise = gl.texture(s(box.picture("noise.webp", s), s)[0], s[1], last, false); gl.repeat(noise);
        for (int i = 0; i < LATE; i++) sheet(i);
        canvas = gl.canvas(w, h); picture("house"); gl.repeat(picture("paper")[0]);
    }
    /** The screen has another size; what is loaded stays. */
    public void size(int w, int h) { this.w = w; this.h = h; canvas = 0; }
    /** Everything after this is drawn as warmth. */
    public void open() { if (canvas == 0) canvas = gl.canvas((int) w, (int) h); gl.into(true); gl.clear(0.1f, 0, 0, 1); now = -1; }
    /** Gives the screen its colours. cover: how far the change to the next screen has spread from x, y. */
    /** How bright the front of a change is: 1 for a solved night, little between lists. */
    public float flare = 0.35f;
    public void close(float time, float cover, float x, float y, boolean then) {
        flush(); gl.into(false); gl.use(look); gl.set4(uSize2, 2 / w, 2 / h, 0, 0); gl.set4(uLook, time % 1000, cover, then ? 1 : 0, w); gl.set4(uFrom, x, y, h, flare); gl.bind(1, noise); gl.bind(0, canvas);
        b.box(0, 0, w, h, 0, 1, 1, 0); b.draw(gl); now = -1;
    }
    private byte[] last;
    private int[] s(byte[] p, int[] size) { last = p; return size; }

    private void sheet(int i) {
        if (textures[i] != 0) return;
        int[] s = new int[2]; byte[] p = box.picture(SHEETS[i] + ".webp", s); textures[i] = gl.texture(s[0], s[1], p, true);
        String t; try { t = new String(box.asset(SHEETS[i] + ".txt"), "UTF-8"); } catch (java.io.UnsupportedEncodingException e) { throw new RuntimeException(e); }
        for (String l : t.split("\n")) {
            String[] a = l.trim().split(" "); if (a.length < 8) continue;
            Piece q = new Piece(); float x = f(a[1]), y = f(a[2]), pw = f(a[3]), ph = f(a[4]), k = f(a[7]);
            q.sheet = i; q.u0 = x / s[0]; q.v0 = y / s[1]; q.u1 = (x + pw) / s[0]; q.v1 = (y + ph) / s[1]; q.w = pw / k; q.h = ph / k; q.ox = f(a[5]); q.oy = f(a[6]);
            if (i == FONT) { q.w = pw; q.h = ph; }
            pieces.put(a[0], q);
        }
    }
    private static float f(String s) { return Float.parseFloat(s); }
    /** Loads a sheet that is not needed from the start. Only while drawing. */
    public void need(String sheet) { for (int i = LATE; i < SHEETS.length; i++) if (SHEETS[i].equals(sheet)) { flush(); sheet(i); now = -1; } }
    /** A whole picture of its own: {texture, width, height}. Only while drawing. */
    public int[] picture(String name) {
        int[] p = pictures.get(name);
        if (p == null) { flush(); int[] s = new int[2]; byte[] d = box.picture(name + ".webp", s); p = new int[]{gl.texture(s[0], s[1], d, !name.equals("paper")), s[0], s[1]}; pictures.put(name, p); now = -1; }
        return p;
    }
    public void forget(String name) { int[] p = pictures.remove(name); if (p != null) { flush(); gl.deleteTexture(p[0]); now = -1; } }

    public void begin(float night, boolean blue, float[] lamps) {
        flush(); gl.use(program); gl.set4(uSize, 2 / w, 2 / h, 0, 0); gl.set4(uNight, night, Math.max(w * 0.42f, 200), 0, blue ? 1 : 0); gl.bind(1, noise);
        for (int i = 0; i < 3; i++) gl.set4(uLamp[i], lamps == null ? 0 : lamps[i * 4], lamps == null ? 0 : lamps[i * 4 + 1], lamps == null ? 1 : lamps[i * 4 + 2], lamps == null ? 0 : lamps[i * 4 + 3]);
        now = -1;
    }
    public void flush() { b.draw(gl); }
    private void on(int texture) { if (now != texture) { flush(); gl.bind(0, texture); now = texture; } }
    private void ink() {
        b.one = c(tint / 100f) | (tint >= 0 ? 255 << 8 : 0) | (add ? 255 << 16 : 0) | c(alpha) << 24;
        b.two = (128 + Math.max(-127, Math.min(127, Math.round(mark * 127)))) | c(come) << 8 | c(lit) << 16 | c(ghost) << 24;
    }
    private static int c(float v) { return Math.max(0, Math.min(255, Math.round(v * 255))); }
    /** Back to nothing special. */
    public Art plain() { alpha = 1; mark = 0; come = 1; lit = 0; ghost = 0; tint = OWN; add = false; return this; }

    public boolean has(String n) { return pieces.containsKey(n); }
    private Piece piece(String n) { Piece p = pieces.get(n); if (p == null) throw new IllegalArgumentException("No drawing " + n); return p; }
    /** A piece with its anchor at x, y; k pixels to a house unit. */
    public void put(String n, float x, float y, float k) { put(n, x, y, k, false, 0); }
    public void put(String n, float x, float y, float k, boolean flip, float turn) {
        Piece p = piece(n); on(textures[p.sheet]); ink();
        float g = flip ? -1 : 1, x0 = p.ox * k * g, y0 = p.oy * k, x1 = (p.ox + p.w) * k * g, y1 = (p.oy + p.h) * k, c = 1, s = 0;
        if (turn != 0) { c = (float) Math.cos(turn); s = (float) Math.sin(turn); }
        b.corner(x + x0 * c - y0 * s, y + x0 * s + y0 * c, p.u0, p.v0); b.corner(x + x1 * c - y0 * s, y + x1 * s + y0 * c, p.u1, p.v0);
        b.corner(x + x1 * c - y1 * s, y + x1 * s + y1 * c, p.u1, p.v1); b.corner(x + x0 * c - y1 * s, y + x0 * s + y1 * c, p.u0, p.v1);
    }
    /** A piece drawn as large as fits a box around x, y. */
    public void fit(String n, float x, float y, float bw, float bh) { Piece p = piece(n); float k = Math.min(bw / p.w, bh / p.h); put(n, x - (p.ox + p.w / 2) * k, y - (p.oy + p.h / 2) * k, k); }
    public float wide(String n) { return piece(n).w; }
    public float top(String n) { return piece(n).oy; }
    /** A cold plate with a warmer rim, stretched without bending the edge. */
    public void panel(float x0, float y0, float x1, float y1) {
        Piece p = piece("panel"); on(textures[p.sheet]); ink(); float e = Math.min(26 * w / 1080, Math.min(x1 - x0, y1 - y0) / 2), q = 26;
        float[] X = {x0, x0 + e, x1 - e, x1}, Y = {y0, y0 + e, y1 - e, y1}, U = {0, q / p.w, 1 - q / p.w, 1}, V = {0, q / p.h, 1 - q / p.h, 1};
        for (int i = 0; i < 3; i++) for (int j = 0; j < 3; j++)
            b.box(X[i], Y[j], X[i + 1], Y[j + 1], p.u0 + (p.u1 - p.u0) * U[i], p.v0 + (p.v1 - p.v0) * V[j], p.u0 + (p.u1 - p.u0) * U[i + 1], p.v0 + (p.v1 - p.v0) * V[j + 1]);
    }
    /** Warmth in the air: r is how far it reaches, in pixels. */
    public void warm(float x, float y, float r, float strength) { float a = alpha; boolean d = add; add = true; alpha = strength; on(textures[piece("dot").sheet]); ink(); b.box(x - r, y - r, x + r, y + r, -1, -1, 1, 1); add = d; alpha = a; }
    /** The night outside: the higher, the colder. */
    public void sky(float w, float h) { int t = tint; tint = 1; box(0, 0, w, h); tint = t; warm(w * 0.5f, h * 1.05f, h * 1.12f, 0.115f); }
    /** A straight mark from one point to another. */
    public void ring(float x, float y, float r, float thick) { for (int i = 0; i < 40; i++) { double a = i * Math.PI / 20, c = a + Math.PI / 19; line(x + r * (float) Math.cos(a), y + r * (float) Math.sin(a), x + r * (float) Math.cos(c), y + r * (float) Math.sin(c), thick); } }
    public void line(float x0, float y0, float x1, float y1, float thick) {
        Piece p = piece("dot"); on(textures[p.sheet]); ink(); float dx = x1 - x0, dy = y1 - y0, l = (float) Math.hypot(dx, dy); if (l < 0.01f) return;
        float nx = -dy / l * thick / 2, ny = dx / l * thick / 2, u = (p.u0 + p.u1) / 2, v = (p.v0 + p.v1) / 2;
        b.corner(x0 + nx, y0 + ny, u, v); b.corner(x1 + nx, y1 + ny, u, v); b.corner(x1 - nx, y1 - ny, u, v); b.corner(x0 - nx, y0 - ny, u, v);
    }
    public void box(float x0, float y0, float x1, float y1) { line(x0, (y0 + y1) / 2, x1, (y0 + y1) / 2, y1 - y0); }
    /** A whole picture into a box; u and v say which part. */
    public void whole(String name, float x0, float y0, float x1, float y1, float u0, float v0, float u1, float v1) { on(picture(name)[0]); ink(); b.box(x0, y0, x1, y1, u0, v0, u1, v1); }

    // ---- Words
    private static final int FONT = 2;
    private static final float SIZE = 88, LINE = 1.08f;
    private float glyph(char c, float x, float y, float k, boolean draw) {
        if (c == ' ' || c == '\u00a0') return SIZE * 0.27f * k;
        Piece p = pieces.get("g" + (int) c); if (p == null) p = piece("g63");
        // In the letter sheet, oy is how far the pen moves on and ox where the letter starts.
        if (draw) { on(textures[FONT]); ink(); float x0 = x - p.ox * k; b.box(x0, y, x0 + p.w * k, y + p.h * k, p.u0, p.v0, p.u1, p.v1); }
        return p.oy * k;
    }
    public float measure(String t, float size) { float x = 0; for (int i = 0; i < t.length(); i++) x += glyph(t.charAt(i), 0, 0, size / SIZE, false); return x; }
    /** One line; along: 0 starts at x, 0.5 is centred, 1 ends there. y is the middle of the line. */
    public void word(String t, float x, float y, float size, float along, int colour) {
        int was = tint; tint = colour; float k = size / SIZE; x -= measure(t, size) * along; y -= size * 0.72f;
        for (int i = 0; i < t.length(); i++) x += glyph(t.charAt(i), x, y, k, true);
        tint = was;
    }
    /** Words broken into lines and centred on x; y is the middle of them all. Gives the height. */
    public float words(String t, float x, float y, float size, float wide, int colour, boolean draw) {
        java.util.List<String> l = lines(t, size, wide);
        // No single word on the last line: as narrow as the same number of lines allows.
        if (l.size() > 1) for (float n = wide * 0.95f; n > wide * 0.5f; n -= wide * 0.05f) { java.util.List<String> m = lines(t, size, n); if (m.size() > l.size()) break; l = m; }
        float at = y - (l.size() - 1) * size * LINE / 2;
        if (draw) for (String q : l) { word(q, x, at, size, 0.5f, colour); at += size * LINE; }
        return l.size() * size * LINE;
    }
    private java.util.List<String> lines(String t, float size, float wide) {
        java.util.List<String> l = new java.util.ArrayList<String>(); String line = "";
        for (String q : t.split(" ")) { String n = line.isEmpty() ? q : line + " " + q; if (measure(n, size) > wide && !line.isEmpty()) { l.add(line); line = q; } else line = n; }
        l.add(line); return l;
    }
}
