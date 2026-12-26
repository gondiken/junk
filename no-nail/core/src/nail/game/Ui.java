package nail.game;

import java.util.ArrayList;
import nail.gfx.Draw;

/** Enamel signs, words and what can be pressed. Measured in points: the screen is 360 wide, or more on a tablet. */
public final class Ui {
    public final Draw d;
    private final int letters; private final float lettersW, lettersH;
    private final int[][] glyph = new int[0x2100][];
    /** Pixels a point; the size in points; how far a 360 wide page is from the left; room for the camera and the lower edge. */
    public float s, w, h, x0, top, bottom;
    public static final int CREAM = 0xF3EDDC, COBALT = 0x1F3F87, INK = 0x1B1E28, RED = 0xB4481C, GREEN = 0x2C6B5A, YELLOW = 0xF0C653, GREY = 0xC9C6BC;
    public static final class Hit { public String id; public float x, y, w, h; }
    public final ArrayList<Hit> hits = new ArrayList<Hit>();
    public String pressed;
    /** For checks: every word drawn, and every sign it should fit on. */
    public ArrayList<Object[]> said; private final ArrayList<float[]> signs = new ArrayList<float[]>();

    public Ui(Draw d, Platform p) {
        this.d = d;
        int[] size = new int[2]; byte[] b = p.picture("letters.png", size); pixels = new byte[size[0] * size[1]]; sheet = size[0]; for (int i = 0; i < pixels.length; i++) pixels[i] = b[i * 4];
        lettersW = size[0]; lettersH = size[1]; letters = d.gl.texture(size[0], size[1], b, true);
        for (String l : new String(p.asset("letters.txt")).split("\n")) { String[] q = l.trim().split(" "); int[] v = new int[8]; for (int i = 0; i < 8; i++) v[i] = Integer.parseInt(q[i]); if (v[0] < glyph.length) glyph[v[0]] = v; }
    }
    private final byte[] pixels; private final int sheet;
    int[] letter(char c) { return c < glyph.length ? glyph[c] : null; }
    /** How much ink a letter has at one of its own pixels, 0 to 255. */
    int ink(int[] g, float a, float b) { int i = (int) a, j = (int) b; return i < 0 || j < 0 || i >= g[3] || j >= g[4] ? 0 : pixels[(g[2] + j) * sheet + g[1] + i] & 255; }
    public void size(int pw, int ph, float insetTop, float insetBottom) { s = Math.min(pw / 360f, ph / 640f); w = pw / s; h = ph / s; x0 = (w - 360) / 2; top = insetTop / s; bottom = insetBottom / s; }
    public void begin() { hits.clear(); signs.clear(); if (said != null) said.clear(); }

    public float wide(String t, float size) { float n = 0; for (int i = 0; i < t.length(); i++) { int[] g = t.charAt(i) < glyph.length ? glyph[t.charAt(i)] : null; if (g != null) n += g[7] / 16f; } return n * size / 64; }
    /** align 0: begins at x; 1: around x; 2: ends at x. y: upper edge. */
    public void text(String t, float x, float y, float size, int rgb, int align, float alpha) {
        if (alpha <= 0.01f) return;
        float wd = wide(t, size); if (align > 0) x -= wd / (align == 1 ? 2 : 1);
        if (said != null) said.add(new Object[]{t, x, y, wd, size, alpha});
        d.beginWords(letters); float k = size / 64; int one = Draw.rgba(rgb, alpha);
        for (int i = 0; i < t.length(); i++) { int[] g = t.charAt(i) < glyph.length ? glyph[t.charAt(i)] : null; if (g == null) continue;
            float a = x + g[5] * k, b = y + g[6] * k; d.letter(a * s, b * s, (a + g[3] * k) * s, (b + g[4] * k) * s, g[1] / lettersW, g[2] / lettersH, (g[1] + g[3]) / lettersW, (g[2] + g[4]) / lettersH, one); x += g[7] / 16f * k; }
        d.flush();
    }
    public void text(String t, float x, float y, float size, int rgb, int align) { text(t, x, y, size, rgb, align, 1); }
    public ArrayList<String> broken(String t, float width, float size) {
        ArrayList<String> l = new ArrayList<String>(); StringBuilder b = new StringBuilder();
        for (String q : t.split(" ")) { if (b.length() > 0 && wide(b + " " + q, size) > width) { l.add(b.toString()); b.setLength(0); } if (b.length() > 0) b.append(' '); b.append(q); }
        if (b.length() > 0) l.add(b.toString()); return l;
    }
    public float lines(String t, float x, float y, float width, float size, int rgb, int align, float alpha) { float at = y; for (String q : broken(t, width, size)) { text(q, x, at, size, rgb, align, alpha); at += size * 1.24f; } return at - y; }

    public void sign(float cx, float cy, float hw, float hh, float corner, float border, int base, int rim, float chips, float alpha) { signs.add(new float[]{cx, cy, hw, hh}); d.sign(cx * s, cy * s, hw * s, hh * s, corner * s, border * s, base, rim, chips, alpha); }
    /** A piece of enamel with cut corners. */
    public void plate(float cx, float cy, float hw, float hh, float corner, float border, int base, int rim, float alpha) { signs.add(new float[]{cx, cy, hw, hh}); d.sign(cx * s, cy * s, hw * s, hh * s, corner * s, border * s, base, rim, 0, alpha, 1); }
    public void shadow(float cx, float cy, float hw, float hh, float corner, float alpha) { for (int i = 0; i < 3; i++) d.sign((cx + 1.2f) * s, (cy + 1.8f) * s, (hw + 1.5f - i * 1.5f) * s, (hh + 1.5f - i * 1.5f) * s, (corner + 1) * s, 0.01f, 0x0C0A12, 0x0C0A12, 0, 0.13f * alpha); }
    public void hit(String id, float cx, float cy, float hw, float hh) { Hit q = new Hit(); q.id = id; q.x = cx - hw; q.y = cy - hh; q.w = hw * 2; q.h = hh * 2; hits.add(q); }
    public String at(float px, float py) { float x = px / s, y = py / s; for (int i = hits.size() - 1; i >= 0; i--) { Hit q = hits.get(i); if (x >= q.x && y >= q.y && x < q.x + q.w && y < q.y + q.h) return q.id; } return null; }
    /** A sign to press; returns how far it is pushed in. */
    public float button(String id, float cx, float cy, float hw, float hh, int base, int rim, float alpha) {
        boolean down = id != null && id.equals(pressed); float in = down ? 1.6f : 0;
        if (!down) shadow(cx, cy, hw, hh, Math.min(12, hh), alpha);
        plate(cx, cy + in, hw - in * 0.5f, hh - in * 0.5f, Math.min(9, hh * 0.42f), 3.0f, down ? mix(base, 0, 0.10f) : base, rim, alpha);
        if (id != null) hit(id, cx, cy, hw + 4, hh + 4);
        return in;
    }
    public void wordButton(String id, String t, float cx, float cy, float hw, float hh, int base, int rim, int ink) {
        float in = button(id, cx, cy, hw, hh, base, rim, 1), size = Math.min(hh * 0.95f, 22); while (wide(t, size) > hw * 2 - 18) size -= 0.5f;
        text(t, cx, cy + in - size * 0.62f, size, ink, 1);
    }
    /** An iron thing on a page; r: half its size in points. */
    public void thing(int id, float cx, float cy, float r, float turn, float rust, float light, float alpha) {
        d.things(); d.thingShadow(id, (cx + r * 0.10f) * s, (cy + r * 0.13f) * s, r * s, turn, 1, 1, Math.max(1.4f, 4.6f - r * 0.02f), 0.8f * alpha); d.thing(id, cx * s, cy * s, r * s, turn, 1, 1, rust, light, 0, alpha); d.flush();
    }
    public static int mix(int a, int b, float k) { int r = 0; for (int q = 0; q < 24; q += 8) r |= Math.max(0, Math.min(255, Math.round((a >> q & 255) * (1 - k) + (b >> q & 255) * k))) << q; return r; }
    /** For checks: words off the screen, over the edge of their sign or into each other. */
    public ArrayList<String> faults() {
        ArrayList<String> l = new ArrayList<String>(); if (said == null) return l;
        for (int i = 0; i < said.size(); i++) { Object[] a = said.get(i); float x = (Float) a[1], y = (Float) a[2], wd = (Float) a[3], z = (Float) a[4], y0 = y + z * 0.25f, y1 = y + z * 1.02f;
            if (x < 2 || x + wd > w - 2 || y0 < 0 || y1 > h) l.add("off the screen: " + a[0]);
            float[] in = null; for (float[] q : signs) if (Math.abs(x + wd / 2 - q[0]) < q[2] && Math.abs((y0 + y1) / 2 - q[1]) < q[3]) in = q;
            if (in != null && (x < in[0] - in[2] + 2 || x + wd > in[0] + in[2] - 2 || y0 < in[1] - in[3] + 1 || y1 > in[1] + in[3] - 1)) l.add("over the edge: " + a[0]);
            for (int j = 0; j < i; j++) { Object[] b = said.get(j); float bx = (Float) b[1], by = (Float) b[2], bw = (Float) b[3], bz = (Float) b[4]; if (bx < x + wd - 1 && bx + bw > x + 1 && by + bz * 0.25f < y1 - 1 && by + bz * 1.02f > y0 + 1 && ((String) a[0]).trim().length() > 0) l.add("into each other: " + b[0] + " / " + a[0]); } }
        return l;
    }
}
