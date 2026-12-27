package rule.game;

import java.util.ArrayList;
import rule.gfx.Look;
import rule.gfx.Loom;

/** Buttons, labels and words: mats of cord laid over the world. The screen is always 240 units wide or more. */
public final class Ui {
    private final Loom loom;
    private final int letters, lettersW, lettersH;
    private final int[][] glyph = new int[0x2100][];
    /** Pixels a unit, the size in units, how far a 240 wide page is from the left, and what the camera cut-out and the lower edge take. */
    public float s;
    public int w, h, x0, top, bottom;

    private static final int MAT = 0, SIGN = 1, WORD = 2, CORD = 3, BEAD = 4;
    private static final class Op { int kind, layer, a, b, rows, align; float x, y, w, h, alpha = 1, washed; String t; int[] team; float[] px, py; boolean soft; }
    private final ArrayList<Op> ops = new ArrayList<Op>();
    private int layer, layers;
    public static final class Hit { public String id; public float x, y, w, h; }
    public final ArrayList<Hit> hits = new ArrayList<Hit>();
    public String pressed;
    /** Buttons outside this band are left out, for pages that scroll under their title. */
    public float from = -9999, to = 9999;

    public Ui(Loom loom, Platform p) {
        this.loom = loom;
        int[] size = new int[2];
        byte[] b = p.picture("letters.png", size);
        lettersW = size[0]; lettersH = size[1];
        letters = loom.gl.texture(size[0], size[1], b, true);
        for (String l : new String(p.asset("letters.txt")).split("\n")) {
            String[] q = l.trim().split(" ");
            int[] v = new int[8];
            for (int i = 0; i < 8; i++) v[i] = Integer.parseInt(q[i]);
            if (v[0] < glyph.length) glyph[v[0]] = v;
        }
    }

    public void size(int pw, int ph, float insetTop, float insetBottom) {
        s = Math.min(pw / 240f, ph / 470f);
        w = (int) Math.ceil(pw / s); h = (int) Math.ceil(ph / s);
        x0 = (w - 240) / 2;
        top = Math.round(insetTop / s); bottom = Math.round(insetBottom / s);
    }

    public void begin() { ops.clear(); hits.clear(); layer = layers = 0; from = -9999; to = 9999; }
    /** What follows lies over everything so far. */
    public void over() { layer = ++layers; }
    public void band(float a, float b) { from = a; to = b; }
    public void unband() { from = -9999; to = 9999; }
    private boolean out(float y, float oh) { return y + oh < from - 8 || y > to + 8; }

    public void draw(float dy, float alpha) {
        loom.view(s, 0, dy * s);
        for (int l = 0; l <= layers; l++) for (int k = 0; k < 3; k++) for (int i = 0; i < ops.size(); i++) {
            Op o = ops.get(i);
            if (o.layer != l || (o.kind >= CORD ? SIGN : o.kind) != k) continue;
            float a = alpha * o.alpha;
            switch (o.kind) {
                case MAT: loom.mat(o.x, o.y, o.w, o.h, o.a, o.b, o.rows, a); break;
                case SIGN: loom.sign(o.t, o.team, o.x, o.y, o.w, a, o.a, o.washed); break;
                case CORD: loom.cord(o.px, o.py, o.px.length, o.w, o.a, o.b, a, 0.3f); break;
                case BEAD: loom.bead(o.x, o.y, o.w, o.a, a, 0.35f); break;
                default: write(o.t, o.x, o.y, o.h, o.a, a);
            }
        }
        loom.flush();
    }
    private Op op(int kind) { Op o = new Op(); o.kind = kind; o.layer = layer; ops.add(o); return o; }

    // ---- Words --------------------------------------------------------------------------------------------------------------------------

    public float wide(String t, float size) {
        float n = 0;
        for (int i = 0; i < t.length(); i++) { int[] g = t.charAt(i) < glyph.length ? glyph[t.charAt(i)] : null; if (g != null) n += g[7] / 16f; }
        return n * size / 64;
    }
    private void write(String t, float x, float y, float size, int colour, float alpha) {
        float k = size / 64;
        int one = Look.abgr(colour, alpha);
        for (int i = 0; i < t.length(); i++) {
            int[] g = t.charAt(i) < glyph.length ? glyph[t.charAt(i)] : null;
            if (g == null) continue;
            float a = x + g[5] * k, b = y + g[6] * k;
            loom.letter(letters, a, b, a + g[3] * k, b + g[4] * k, g[1] / (float) lettersW, g[2] / (float) lettersH, (g[1] + g[3]) / (float) lettersW, (g[2] + g[4]) / (float) lettersH, one);
            x += g[7] / 16f * k;
        }
    }
    /** Words drawn at once. */
    void words(String t, float x, float y, float size, int colour) { write(t, x, y, size, colour, 1); }
    /** Words begin at x (align 0), are centred on it (1) or end there (2); y is their upper edge. */
    public void text(String t, float x, float y, float size, int colour, int align) { text(t, x, y, size, colour, align, 1); }
    public void text(String t, float x, float y, float size, int colour, int align, float alpha) {
        if (out(y, size)) return;
        Op q = op(WORD);
        q.t = t; q.h = size; q.a = colour; q.alpha = alpha; q.w = wide(t, size);
        q.x = align == 0 ? x : x - q.w / (align == 1 ? 2 : 1);
        q.y = y;
    }
    /** One line, made smaller if it would not fit. */
    public void fit(String t, float x, float y, float width, float size, int colour, int align) { while (size > 6 && wide(t, size) > width) { size -= 0.5f; y += 0.3f; } text(t, x, y, size, colour, align); }
    /** Breaks a text into lines and returns the height it took. */
    public float lines(String t, float x, float y, float width, float size, int colour, int align) {
        float at = y;
        StringBuilder b = new StringBuilder();
        for (String q : t.split(" ")) {
            if (b.length() > 0 && wide(b + " " + q, size) > width) { text(b.toString(), x, at, size, colour, align); at += size * 1.22f; b.setLength(0); }
            if (b.length() > 0) b.append(' ');
            b.append(q);
        }
        if (b.length() > 0) { text(b.toString(), x, at, size, colour, align); at += size * 1.22f; }
        return at - y;
    }
    public float tall(String t, float width, float size) {
        int n = 1;
        StringBuilder b = new StringBuilder();
        for (String q : t.split(" ")) {
            if (b.length() > 0 && wide(b + " " + q, size) > width) { n++; b.setLength(0); }
            if (b.length() > 0) b.append(' ');
            b.append(q);
        }
        return n * size * 1.22f;
    }

    /** Words with a dark edge and a small picture, anywhere over the world, drawn at once; the loom's view must be in units. */
    public void floating(String t, String icon, float x, float y, float size, int colour, float alpha) {
        if (alpha <= 0) return;
        float wd = wide(t, size), full = wd + (icon != null ? size * 1.15f : 0), a = Math.max(4, Math.min(w - 4 - full, x - full / 2));
        for (int k = 0; k < 8; k++) write(t, a + (float) Math.cos(k * 0.785f) * size * 0.085f, y + (float) Math.sin(k * 0.785f) * size * 0.085f, size, Look.INK, alpha);
        write(t, a, y, size, colour, alpha);
        if (icon != null) loom.sign(icon, null, a + wd + size * 0.62f, y + size * 0.62f, size * 1.1f, alpha, 0, 0);
    }

    // ---- Mats -----------------------------------------------------------------------------------------------------------------------

    /** For checks: words that run off the screen, over the edge of their label or into each other. */
    public ArrayList<String> faults() {
        ArrayList<String> l = new ArrayList<String>();
        for (int i = 0; i < ops.size(); i++) {
            Op a = ops.get(i);
            if (a.kind != WORD || a.y < from || a.y > to) continue;
            float ax = a.x, bx = a.x + a.w, ay = a.y + a.h * 0.2f, by = a.y + a.h * 1.02f;
            if (ax < 1 || bx > w - 1 || (ay < 0 || by > h) && from < 0) l.add("off the screen: " + a.t);
            Op in = null;
            for (int j = 0; j < i; j++) { Op q = ops.get(j); if (q.kind == MAT && q.layer <= a.layer && (ax + bx) / 2 >= q.x && (ax + bx) / 2 <= q.x + q.w && (ay + by) / 2 >= q.y && (ay + by) / 2 <= q.y + q.h) in = q; }
            if (in != null && (ax < in.x + 1.5f || bx > in.x + in.w - 1.5f || ay < in.y + 0.5f || by > in.y + in.h - 0.5f)) l.add("over the edge: " + a.t);
            for (int j = 0; j < i; j++) {
                Op b = ops.get(j);
                if (b.kind == WORD && b.layer == a.layer && a.t.trim().length() > 0 && b.t.trim().length() > 0 && b.x < bx - 0.5f && b.x + b.w > ax + 0.5f && b.y + b.h * 0.2f < by - 0.5f && b.y + b.h * 1.02f > ay + 0.5f) l.add("into each other: " + b.t + " / " + a.t);
            }
        }
        return l;
    }
    public void mat(float x, float y, float mw, float mh, int cord, int middle, int rows) {
        if (out(y, mh)) return;
        Op o = op(MAT);
        o.x = x; o.y = y; o.w = mw; o.h = mh; o.a = cord; o.b = middle; o.rows = rows;
    }
    /** A pale label with a rope around it. */
    public void label(float x, float y, float lw, float lh, int edge) { mat(x, y, lw, lh, edge, Look.PAPER, 2); }

    /** Colours: 0 gold, 1 red, 2 blue, 3 green, 4 pale, 5 dark. */
    public static final int[] ROPE = {0xC97F12, 0x9C2A1E, 0x1F4F92, 0x37702F, 0xB79C78, 0x2C4550}, FELT = {0xFFCB45, 0xE0503A, 0x3F82D6, 0x6DB04E, 0xFFF7E4, 0x456672}, WRITE = {Look.INK, 0xFFFFFF, 0xFFFFFF, 0xFFFFFF, Look.INK, 0xFFFFFF};
    public boolean button(String id, float x, float y, float bw, float bh, int colour, boolean live) {
        boolean down = live && id.equals(pressed);
        int e = ROPE[colour], f = FELT[colour];
        if (!live) { e = Look.mix(e, 0xBDB2A2, 0.75f); f = Look.mix(f, 0xD8CDBA, 0.75f); }
        if (down) { f = Look.mix(f, 0, 0.12f); x += 0.7f; y += 1; bw -= 1.4f; bh -= 1.4f; }
        mat(x, y, bw, bh, e, f, 1);
        if (live) hit(id, x - 2, y - 2, bw + 4, bh + 4);
        return down;
    }
    public void hit(String id, float x, float y, float hw, float hh) {
        if (y + hh < from || y > to) return;
        Hit q = new Hit();
        q.id = id; q.x = x; q.y = Math.max(y, from); q.w = hw; q.h = Math.min(y + hh, to) - q.y;
        hits.add(q);
    }
    /** Everything pressed so far lies under a page and does not answer any more. */
    public void cover() { hits.clear(); over(); }
    public String at(float px, float py) {
        float x = px / s, y = py / s;
        for (int i = hits.size() - 1; i >= 0; i--) { Hit q = hits.get(i); if (x >= q.x && y >= q.y && x < q.x + q.w && y < q.y + q.h) return q.id; }
        return null;
    }

    public void wordButton(String id, String t, float x, float y, float bw, float bh, int colour, boolean live) {
        boolean d = button(id, x, y, bw, bh, colour, live);
        float size = Math.min(bh * 0.52f, 15);
        while (wide(t, size) > bw - 9) size -= 0.5f;
        text(t, x + bw / 2f, y + (bh - size * 1.22f) / 2 + (d ? 1 : 0), size, live ? WRITE[colour] : 0x7A6E64, 1);
    }
    public void iconButton(String id, String icon, float x, float y, float bw, float bh, int colour, boolean live) { iconButton(id, icon, null, x, y, bw, bh, colour, live); }
    public void iconButton(String id, String icon, int[] team, float x, float y, float bw, float bh, int colour, boolean live) {
        boolean d = button(id, x, y, bw, bh, colour, live);
        icon(icon, x + bw / 2f, y + bh / 2f + (d ? 1 : 0), Math.min(bw, bh) - 7, team, live ? 0 : 0.6f);
    }
    /** A picture with a word below it. */
    public void iconWord(String id, String icon, int[] team, String t, float x, float y, float bw, float bh, int colour, boolean live) {
        boolean d = button(id, x, y, bw, bh, colour, live);
        icon(icon, x + bw / 2f, y + (bh - 9) / 2f + (d ? 1 : 0), Math.min(bw, bh - 9) - 5, team, live ? 0 : 0.6f);
        fit(t, x + bw / 2f, y + bh - 12.5f + (d ? 1 : 0), bw - 6, 8.5f, live ? WRITE[colour] : 0x7A6E64, 1);
    }
    /** A picture by its middle. */
    public void icon(String n, float cx, float cy, float size, int[] team) { icon(n, cx, cy, size, team, 0); }
    public void icon(String n, float cx, float cy, float size, int[] team, float faded) {
        if (out(cy - size / 2, size)) return;
        Op o = op(SIGN);
        o.t = n; o.x = cx; o.y = cy; o.w = size; o.team = team; o.a = 0xCFC3B0; o.washed = faded;
    }
    public void bead(float x, float y, float r, int c) { if (out(y, r)) return; Op o = op(BEAD); o.x = x; o.y = y; o.w = r; o.a = c; }
    public void cord(float[] x, float[] y, float thick, int a, int b) { Op o = op(CORD); o.px = x; o.py = y; o.w = thick; o.a = a; o.b = b; }
    public void line(float x0, float y0, float x1, float y1, float thick, int a, int b) { if (out(Math.min(y0, y1), Math.abs(y1 - y0))) return; cord(new float[]{x0, x1}, new float[]{y0, y1}, thick, a, b); }
    /** How full something is, and what will be added next: a cord laid along a groove. */
    public void bar(float x, float y, float bw, float thick, float full, float more, int a, int b) {
        float t = thick;
        line(x, y, x + bw, y, t, 0xC9BB9E, 0xC9BB9E);
        full = Math.max(0, Math.min(1, full));
        float to = Math.min(1, full + more);
        if (more > 0 && to > 0.02f) line(x, y, x + Math.max(0.5f, bw * to), y, t * 0.8f, Look.mix(a, Look.PAPER, 0.55f), Look.mix(b, Look.PAPER, 0.55f));
        if (full > 0.02f) line(x, y, x + Math.max(0.5f, bw * full), y, t, a, b);
    }
}
