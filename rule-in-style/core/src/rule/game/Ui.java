package rule.game;

import java.util.ArrayList;
import java.util.HashMap;
import rule.gfx.Cloth;
import rule.gfx.Loom;
import rule.gfx.Look;
import rule.gfx.Motifs;

/** Buttons, labels and words: pieces of cloth sewn over the carpet. Everything is measured in knots; the screen is always 240 wide or more. */
public final class Ui {
    public final Motifs m;
    private final Loom loom;
    private final int letters, lettersW, lettersH;
    private final int[][] glyph = new int[0x2100][];
    public Cloth c;
    private int texture = -1;
    /** Pixels a knot, the size in knots, how far a 240 wide page is from the left, and what the camera cut-out and the lower edge take. */
    public float s;
    public int w, h, x0, top, bottom;
    private boolean fresh;

    private static final class Word { String t; float x, y, size; int colour; float alpha; }
    private final ArrayList<Word> words = new ArrayList<Word>();
    public static final class Hit { public String id; public int x, y, w, h; }
    public final ArrayList<Hit> hits = new ArrayList<Hit>();
    public String pressed;
    /** Words and buttons outside this band are left out, for pages that scroll. */
    public int from = -9999, to = 9999;

    public Ui(Loom loom, Motifs m, Platform p) {
        this.loom = loom;
        this.m = m;
        int[] size = new int[2];
        byte[] b = p.picture("letters.png", size);
        lettersW = size[0]; lettersH = size[1];
        letters = loom.gl().texture(size[0], size[1], b, true);
        for (String l : new String(p.asset("letters.txt")).split("\n")) {
            String[] q = l.trim().split(" ");
            int[] v = new int[8];
            for (int i = 0; i < 8; i++) v[i] = Integer.parseInt(q[i]);
            if (v[0] < glyph.length) glyph[v[0]] = v;
        }
    }

    public void size(int pw, int ph, float insetTop, float insetBottom) {
        s = Math.min(pw / 240f, ph / 400f);
        w = (int) Math.ceil(pw / s); h = (int) Math.ceil(ph / s);
        x0 = (w - 240) / 2;
        top = Math.round(insetTop / s); bottom = Math.round(insetBottom / s);
        if (texture >= 0) loom.gl().deleteTexture(texture);
        c = new Cloth(w, h);
        texture = loom.gl().texture(w, h, null, false);
    }

    public void begin() { c.all(); c.clear(); words.clear(); hits.clear(); labels.clear(); from = -9999; to = 9999; fresh = true; m.plain(); }
    public void band(int a, int b) { from = a; to = b; c.clip(0, a, w, b - a); }
    public void unband() { from = -9999; to = 9999; c.all(); }

    public void draw(float dy, float alpha) {
        if (fresh) { loom.gl().renew(texture, w, 0, h, c.a); fresh = false; }
        loom.cloth(texture, w, h, 0, dy * s, s, 1.04f, alpha, 0, true);
        loom.beginWords(letters);
        for (int i = 0; i < words.size(); i++) {
            Word t = words.get(i);
            write(t.t, t.x * s, (t.y + dy) * s, t.size * s, t.colour, alpha * t.alpha);
        }
        loom.endWords();
    }

    // ---- Words --------------------------------------------------------------------------------------------------------------------------

    public float wide(String t, float size) {
        float n = 0;
        for (int i = 0; i < t.length(); i++) { int[] g = t.charAt(i) < glyph.length ? glyph[t.charAt(i)] : null; if (g != null) n += g[7] / 16f; }
        return n * size / 64;
    }
    private void write(String t, float x, float y, float size, int colour, float alpha) {
        float k = size / 64;
        int one = Look.abgr(colour, Math.max(0, Math.min(1, alpha)));
        for (int i = 0; i < t.length(); i++) {
            int[] g = t.charAt(i) < glyph.length ? glyph[t.charAt(i)] : null;
            if (g == null) continue;
            float a = x + g[5] * k, b = y + g[6] * k;
            loom.quad(a, b, a + g[3] * k, b + g[4] * k, g[1] / (float) lettersW, g[2] / (float) lettersH, (g[1] + g[3]) / (float) lettersW, (g[2] + g[4]) / (float) lettersH, one, one);
            x += g[7] / 16f * k;
        }
    }
    /** Words begin at x (align 0), are centred on it (1) or end there (2); y is their upper edge. */
    public void text(String t, float x, float y, float size, int colour, int align) { text(t, x, y, size, colour, align, 1); }
    public void text(String t, float x, float y, float size, int colour, int align, float alpha) {
        if (y < from - 1 || y + size > to + 2) return;
        Word q = new Word();
        q.t = t; q.size = size; q.colour = colour; q.alpha = alpha;
        q.x = align == 0 ? x : x - wide(t, size) / (align == 1 ? 2 : 1);
        q.y = y;
        words.add(q);
    }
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

    private final HashMap<String, int[]> small = new HashMap<String, int[]>();
    /** Words with a dark edge and a small picture, anywhere over the carpet, drawn at once. */
    public void floating(String t, String icon, float x, float y, float size, int colour, float alpha) {
        if (alpha <= 0) return;
        float wd = wide(t, size), full = wd + (icon != null ? 13 : 0), a = x - full / 2;
        loom.beginWords(letters);
        for (int k = 0; k < 8; k++) write(t, (a + (float) Math.cos(k * 0.785f) * 1.1f) * s, (y + (float) Math.sin(k * 0.785f) * 1.1f) * s, size * s, Look.WALNUT, alpha);
        write(t, a * s, y * s, size * s, colour, alpha);
        loom.endWords();
        if (icon == null) return;
        int[] i = small.get(icon);
        if (i == null) {
            int[] r = m.size(icon);
            Cloth b = new Cloth(r[2], r[3]);
            m.plain();
            m.draw(b, icon, 0, 0, null);
            i = new int[]{loom.gl().texture(b.w, b.h, null, false), b.w, b.h};
            loom.gl().renew(i[0], b.w, 0, b.h, b.a);
            small.put(icon, i);
        }
        loom.cloth(i[0], i[1], i[2], (a + wd + 1) * s, (y + size * 0.62f - i[2] / 2f) * s, s, 1.05f, alpha, 0, false);
    }

    // ---- Cloth pieces -----------------------------------------------------------------------------------------------------------------------

    /** A cotton label with a woven edge in one colour and corners cut in steps. */
    private final ArrayList<int[]> labels = new ArrayList<int[]>();
    /** For checks: words that run off the screen, over the edge of their label or into each other. */
    public ArrayList<String> faults() {
        ArrayList<String> l = new ArrayList<String>();
        for (int i = 0; i < words.size(); i++) {
            Word a = words.get(i);
            float ax = a.x, bx = a.x + wide(a.t, a.size), ay = a.y + a.size * 0.2f, by = a.y + a.size * 1.02f;
            if (ax < 1 || bx > w - 1 || ay < 0 || by > h) l.add("off the screen: " + a.t);
            int[] in = null;
            for (int[] q : labels) if ((ax + bx) / 2 >= q[0] && (ax + bx) / 2 <= q[0] + q[2] && (ay + by) / 2 >= q[1] && (ay + by) / 2 <= q[1] + q[3]) in = q;
            if (in != null && (ax < in[0] + 2 || bx > in[0] + in[2] - 2 || ay < in[1] + 1 || by > in[1] + in[3] - 2)) l.add("over the edge: " + a.t);
            for (int j = 0; j < i; j++) {
                Word b = words.get(j);
                if (a.t.trim().length() > 0 && b.t.trim().length() > 0 && b.x < bx - 0.5f && b.x + wide(b.t, b.size) > ax + 0.5f && b.y + b.size * 0.2f < by - 0.5f && b.y + b.size * 1.02f > ay + 0.5f) l.add("into each other: " + b.t + " / " + a.t);
            }
        }
        return l;
    }
    public void label(int x, int y, int lw, int lh, int edge) {
        labels.add(new int[]{x, y, lw, lh});
        int e = Cloth.wool(edge), d = Cloth.wool(Cloth.mix(edge, 0, 0.35f)), l = Cloth.wool(Cloth.mix(edge, 0xFFF4DC, 0.55f));
        for (int j = 0; j < lh; j++) {
            int cut = Math.max(0, 3 - Math.min(j, lh - 1 - j));
            c.rect(x + cut, y + j, lw - 2 * cut, 1, e);
        }
        c.rect(x + 3, y + 3, lw - 6, lh - 6, Cloth.flat(Look.COTTON));
        for (int i = 4; i < lw - 4; i += 4) { c.rect(x + i, y + 1, 2, 1, l); c.rect(x + i, y + lh - 2, 2, 1, l); }
        for (int j = 4; j < lh - 4; j += 4) { c.rect(x + 1, y + j, 1, 2, l); c.rect(x + lw - 2, y + j, 1, 2, l); }
        c.rect(x + 3, y + lh - 1, lw - 6, 1, d);
    }

    /** A thick little rug to press. Colours: 0 gold, 1 red, 2 blue, 3 green, 4 cotton. */
    public static final int[] BUTTON = {0xF0B244, 0xB23A30, 0x2B4A74, 0x5F7A40, 0xF6EACD};
    public boolean button(String id, int x, int y, int bw, int bh, int colour, boolean live) {
        boolean down = live && id.equals(pressed);
        int b = BUTTON[colour];
        if (!live) b = Cloth.mix(b, 0xCDBE9F, 0.8f);
        if (down) { b = Cloth.mix(b, 0, 0.14f); y += 1; }
        int e = Cloth.wool(Look.WALNUT), f = Cloth.wool(b), l = Cloth.wool(Cloth.mix(b, 0xFFF0D0, 0.42f)), d = Cloth.wool(Cloth.mix(b, 0, 0.3f));
        for (int j = 0; j < bh; j++) {
            int cut = Math.max(0, 3 - Math.min(j, bh - 1 - j));
            c.rect(x + cut, y + j, bw - 2 * cut, 1, e);
            if (j > 0 && j < bh - 1) c.rect(x + cut + 1, y + j, bw - 2 * cut - 2, 1, f);
        }
        c.rect(x + 4, y + 2, bw - 8, 1, l);
        c.rect(x + 4, y + bh - 3, bw - 8, 1, d);
        // Short fringes at both ends show that it is a rug of its own.
        for (int j = 4; j < bh - 4; j += 2) { c.px(x - 1, y + j, Cloth.wool(0xE6D7B4)); c.px(x + bw, y + j, Cloth.wool(0xE6D7B4)); c.px(x - 2, y + j, Cloth.wool(0xCDBB94)); c.px(x + bw + 1, y + j, Cloth.wool(0xCDBB94)); }
        if (live) hit(id, x - 3, y - 3, bw + 6, bh + 6);
        return down;
    }
    public void hit(String id, int x, int y, int hw, int hh) {
        if (y + hh < from || y > to) return;
        Hit q = new Hit();
        q.id = id; q.x = x; q.y = Math.max(y, from); q.w = hw; q.h = Math.min(y + hh, to) - q.y;
        hits.add(q);
    }
    public String at(float px, float py) {
        float x = px / s, y = py / s;
        for (int i = hits.size() - 1; i >= 0; i--) { Hit q = hits.get(i); if (x >= q.x && y >= q.y && x < q.x + q.w && y < q.y + q.h) return q.id; }
        return null;
    }

    public void wordButton(String id, String t, int x, int y, int bw, int bh, int colour, boolean live) {
        boolean d = button(id, x, y, bw, bh, colour, live);
        float size = Math.min(bh * 0.52f, 15);
        while (wide(t, size) > bw - 10) size -= 0.5f;
        patch(x + bw / 2, y + (d ? 1 : 0) + Math.round((bh - size * 1.05f) / 2) - 1, Math.round(wide(t, size)) + 8, Math.round(size * 1.05f) + 2, live ? colour : 4);
        text(t, x + bw / 2f, y + (bh - size * 1.18f) / 2 + (d ? 1 : 0), size, colour == 4 || colour == 0 ? Look.INK : 0xFFF4DE, 1, live ? 1 : 0.75f);
    }
    /** A smooth patch sewn on a button, on which words are easy to read. */
    public void patch(int cx, int y, int pw, int ph, int colour) {
        int k = Cloth.flat(new int[]{0xFFCF6E, 0xA8342C, 0x2B4A74, 0x587238, 0xFBF1D8}[colour]);
        c.rect(cx - pw / 2, y + 1, pw, ph - 2, k);
        c.rect(cx - pw / 2 + 1, y, pw - 2, ph, k);
    }
    public void iconButton(String id, String icon, int x, int y, int bw, int bh, int colour, boolean live) {
        boolean d = button(id, x, y, bw, bh, colour, live);
        int[] r = m.size(icon);
        if (!live) { m.wash = 0xB6A58A; m.washed = 0.5f; }
        m.draw(c, icon, x + (bw - r[2]) / 2, y + (bh - r[3]) / 2 + (d ? 1 : 0), null);
        m.plain();
    }
    /** A picture by its middle. */
    public void icon(String n, int cx, int cy, int[] team) { int[] r = m.size(n); m.draw(c, n, cx - r[2] / 2, cy - r[3] / 2, team); }
    /** A row of threads: how many are in, how many are still to come. */
    public void pips(int x, int y, int full, int all, int room) {
        int step = Math.min(9, Math.max(2, (room + 1) / Math.max(1, all)));
        int wd = Math.max(1, step - 1);
        for (int i = 0; i < all; i++) { c.rect(x + i * step, y, wd, 5, Cloth.wool(i < full ? 0xD0622E : 0xB9A88A)); if (i < full && wd > 2) c.px(x + i * step + 1, y + 1, Cloth.wool(0xF2C060)); }
    }
}
