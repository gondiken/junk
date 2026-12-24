package farpost.game;

import farpost.U;
import farpost.gfx.Font;
import farpost.gfx.Gl;
import farpost.gfx.UiDraw;

/** Immediate-mode interface: draw a control and learn in the same call whether it was tapped. A phone is 720 units wide. */
public final class Ui {
    public static final int PAPER = 0xF0E7D2, INK = 0x1C2340, SAFFRON = 0xDFA23C, LEAF = 0x2B5C78, SEAL = 0xBF3B27, STONE = 0xDCD3BC, GREY = 0x5C6078, WHITE = 0xFBF5E6;
    public final UiDraw d;
    public final Font font;
    /** Size of the screen in units, the left edge of the 720-wide column everything sits in, and what the system's bars and camera hole cover. */
    public float w = 720, h = 1560, x0, top, bottom;
    private float px, py, cx, cy, lastY;
    private boolean down, released, moved;
    public boolean enabled = true, tapped;
    private float clipT = -1e6f, clipB = 1e6f;
    public float alpha = 1;
    // One scrolling list at a time.
    public float scroll;
    private float fling, drag;

    public Ui(Gl gl, Font font) { d = new UiDraw(gl, font); this.font = font; }

    public void size(int pw, int ph, float cutTop, float cutBottom) {
        float aspect = pw / (float) ph;
        h = Math.max(1180, 720 / aspect); w = h * aspect; x0 = (w - 720) / 2;
        top = Math.max(18, cutTop * h / ph + 8); bottom = Math.max(18, cutBottom * h / ph + 8);
        d.screenH = ph;
    }

    public void press(float x, float y) { px = cx = x; py = cy = lastY = y; down = true; moved = false; released = false; fling = 0; }
    public void move(float x, float y) { cx = x; cy = y; if (Math.abs(x - px) + Math.abs(y - py) > 20) moved = true; }
    public void release(float x, float y) { cx = x; cy = y; released = down; down = false; }
    public void cancel() { down = released = false; }
    /** One tap must not press two things when the screen changes under it. */
    public void consume() { released = down = false; }

    public void begin(float dt) {
        drag = down && moved ? cy - lastY : 0;
        lastY = cy;
        if (down) fling = dt > 0 ? U.lerp(fling, U.clamp(drag / dt, -5000, 5000), 0.5f) : 0;
        else { drag = fling * dt; fling *= (float) Math.exp(-4.5f * dt); }
        tapped = false; alpha = 1; enabled = true;
        d.begin(w, h);
    }
    public void end() { d.end(); released = false; }

    /** Starts a list between two heights holding this much; returns where its first line goes. */
    public float list(float t, float b, float content) {
        scroll = U.clamp(scroll - drag, 0, Math.max(0, content - (b - t)));
        clipT = t; clipB = b;
        return t - scroll;
    }
    public void unclip() { clipT = -1e6f; clipB = 1e6f; }
    /** Fades list lines out at the ends of the list. */
    public float edge(float y, float lh) { return U.clamp((y + lh * 0.8f - clipT) / (lh * 0.6f), 0, 1) * U.clamp((clipB - y - lh * 0.2f) / (lh * 0.6f), 0, 1); }

    private static boolean in(float x, float y, float a, float b, float c, float e) { return x >= a && y >= b && x <= a + c && y <= b + e; }
    public boolean held(float x, float y, float bw, float bh) { return enabled && down && !moved && in(px, py, x, y, bw, bh) && in(cx, cy, x, y, bw, bh) && py > clipT && py < clipB; }
    public boolean hit(float x, float y, float bw, float bh) {
        if (!enabled || !released || moved || !in(px, py, x, y, bw, bh) || !in(cx, cy, x, y, bw, bh) || py < clipT || py > clipB) return false;
        released = false; tapped = true;
        return true;
    }
    /** Where the finger is on a little map, or null. */
    public float[] dragIn(float x, float y, float bw, float bh) { return enabled && down && in(px, py, x, y, bw, bh) ? new float[]{U.clamp((cx - x) / bw, 0, 1), U.clamp((cy - y) / bh, 0, 1)} : null; }

    public static int c(int rgb, float a) { return ((int) (U.clamp(a, 0, 1) * 255) << 24) | (rgb & 0xFFFFFF); }
    private int k(int rgb, float a) { return c(rgb, a * alpha); }

    public void rect(float x, float y, float rw, float rh, float r, int rgb, float a) { d.rect(x, y, rw, rh, r, 0, 0, k(rgb, a)); }
    public void frame(float x, float y, float rw, float rh, float r, float t, int rgb, float a) { d.rect(x, y, rw, rh, r, t, 0, k(rgb, a)); }
    public void glow(float x, float y, float rw, float rh, float r, float soft, int rgb, float a) { d.rect(x, y, rw, rh, r, 0, soft, k(rgb, a)); }
    public void circle(float x, float y, float r, int rgb, float a) { d.rect(x - r, y - r, r * 2, r * 2, r, 0, 0, k(rgb, a)); }
    public void ring(float x, float y, float r, float t, int rgb, float a) { d.rect(x - r, y - r, r * 2, r * 2, r, t, 0, k(rgb, a)); }
    public void line(float ax, float ay, float bx, float by, float t, int rgb, float a) { d.line(ax, ay, bx, by, t, k(rgb, a)); }
    public void icon(String n, float x, float y, float size, int rgb, float a) { d.icon(n, x, y, size, k(rgb, a)); }

    /** A sheet of paper with an ink line round the inside, like the margin of a print. */
    public void panel(float x, float y, float pw, float ph) {
        d.rect(x - 2, y + 5, pw + 6, ph + 4, 6, 0, 14, k(0x0B1226, 0.34f));
        d.rect(x, y, pw, ph, 3, 0, 0, k(PAPER, 1), UiDraw.PAPER);
        if (ph > 120) keyline(x + 9, y + 9, pw - 18, ph - 18, 0.85f);
    }
    /** A slip of paper pasted on the print, for a title. */
    public void slip(float x, float y, float w, float h) {
        d.rect(x + 3, y + 4, w, h, 2, 0, 6, k(0x0B1226, 0.30f));
        d.rect(x, y, w, h, 2, 0, 0, k(PAPER, 1), UiDraw.PAPER);
        keyline(x + 5, y + 5, w - 10, h - 10, 0.85f);
    }
    /** A short line on its own slip of paper, centred, for hints over grass, net or crowd. */
    public void note(String s, float x, float y, float size, float a) {
        float w = font.width(s, size) + size * 1.5f, h = size * 1.75f, al = alpha;
        alpha *= a;
        d.rect(x - w / 2 + 2, y - h / 2 + 3, w, h, 2, 0, 5, k(0x0B1226, 0.30f));
        d.rect(x - w / 2, y - h / 2, w, h, 2, 0, 0, k(PAPER, 1), UiDraw.PAPER);
        text(s, x, y, size, INK, 1, 1);
        alpha = al;
    }
    private void keyline(float x, float y, float w, float h, float a) { d.rect(x, y, w, h, 1, 2.2f, 0, k(INK, a)); }
    /** A colour block printed very slightly off its outline. */
    private void block(float x, float y, float w, float h, int bg, boolean hd) {
        float o = hd ? 0 : 4;
        d.rect(x + o, y + o, w - 4, h - 4, 3, 0, 0, k(hd ? U.mix(bg, INK, 0.18f) : bg, 1));
        d.rect(x, y, w - 4, h - 4, 2, 2.6f, 0, k(INK, 1));
    }

    /** align: 0 left, 1 centre, 2 right. y is the middle of the line. */
    public void text(String s, float x, float y, float size, int rgb, float a, int align) {
        float tw = align == 0 ? 0 : font.width(s, size);
        d.text(s, align == 0 ? x : align == 1 ? x - tw / 2 : x - tw, y, size, k(rgb, a));
    }
    public void fit(String s, float x, float y, float size, float max, int rgb, float a, int align) {
        float tw = font.width(s, size);
        text(s, x, y, tw > max ? size * max / tw : size, rgb, a, align);
    }
    /** Text over the scene, with a soft shadow so it reads on grass, sky or snow. */
    public void over(String s, float x, float y, float size, int rgb, float a, int align) {
        float tw = font.width(s, size), l = align == 0 ? x : align == 1 ? x - tw / 2 : x - tw;
        d.text(s, l, y + size * 0.045f, size, k(0x14203A, 0.55f * a), 0.24f, 0.22f);
        d.text(s, l, y + size * 0.015f, size, k(INK, 0.95f * a), size < 34 ? 0.21f : 0.17f, 0.015f);
        d.text(s, l, y, size, k(rgb, a));
    }
    /** Wraps; returns the height used. */
    public float para(String s, float x, float y, float size, float max, float lead, int rgb, float a, int align) {
        StringBuilder l = new StringBuilder();
        float y0 = y;
        for (String word : s.split(" ")) {
            if (l.length() > 0 && font.width(l + " " + word, size) > max) { text(l.toString(), x, y, size, rgb, a, align); y += lead; l.setLength(0); }
            if (l.length() > 0) l.append(' ');
            l.append(word);
        }
        text(l.toString(), x, y, size, rgb, a, align);
        return y - y0 + lead;
    }

    public boolean button(String label, float x, float y, float bw, float bh, boolean main) { return button(label, null, x, y, bw, bh, main ? SEAL : PAPER, main ? WHITE : INK); }
    /** A bare card for the caller to fill in. */
    public boolean card(float x, float y, float bw, float bh, int bg) {
        boolean hd = held(x, y, bw, bh);
        if (bg == STONE) { // A line in a list: a wash of colour that fades out, over a ruled edge.
            d.rect(x, y, bw, bh, 2, 0, 0, k(hd ? 0x9DB2B8 : 0xC5CCC0, 0.95f), UiDraw.WASH);
            d.rect(x, y + bh - 2.4f, bw, 2.4f, 0, 0, 0, k(INK, 0.75f)); d.rect(x, y, 5, bh, 0, 0, 0, k(INK, hd ? 1 : 0.9f));
        } else block(x, y, bw, bh, bg, hd);
        return hit(x, y, bw, bh);
    }
    public boolean button(String label, String icon, float x, float y, float bw, float bh, int bg, int fg) {
        boolean hd = held(x, y, bw, bh);
        float g = hd ? 0 : 3;
        block(x, y, bw, bh, bg, hd);
        float s = Math.min(36, bh * 0.40f), my = y + bh / 2 + g / 2 - 1, tw = label == null ? 0 : Math.min(font.width(label, s), bw - (icon == null ? 32 : 48 + bh * 0.42f));
        if (icon != null) {
            float is = bh * 0.44f, total = is + (label == null ? 0 : tw + 14);
            icon(icon, x + bw / 2 - total / 2 + is / 2, my, is, fg, 1);
            if (label != null) fit(label, x + bw / 2 - total / 2 + is + 14, my, s, tw, fg, 1, 0);
        } else fit(label, x + bw / 2, my, s, tw, fg, 1, 1);
        return hit(x, y, bw, bh);
    }
    public boolean round(String icon, float x, float y, float r, int bg, float ba, int fg) {
        boolean hd = held(x - r - 8, y - r - 8, r * 2 + 16, r * 2 + 16);
        // A square seal.
        float q = r * 0.92f, o = hd ? 0 : 3;
        d.rect(x - q + o, y - q + o, q * 2, q * 2, 5, 0, 0, k(hd ? U.mix(bg, INK, 0.18f) : bg, ba)); d.rect(x - q, y - q, q * 2, q * 2, 4, 2.6f, 0, k(INK, 1));
        icon(icon, x + o / 2, y + o / 2, r * 1.02f, fg, 1);
        return hit(x - r - 8, y - r - 8, r * 2 + 16, r * 2 + 16);
    }

    /** Label with a value between two arrows. Returns -1, 0 or 1. */
    public int stepper(String label, String value, float x, float y, float sw, float lw) {
        float bh = 72;
        fit(label, x, y + bh / 2, 30, lw - 12, INK, 1, 0);
        float bx = x + lw, vw = sw - lw;
        d.rect(bx, y + 4, vw, bh - 8, 2, 0, 0, k(STONE, 1)); d.rect(bx, y + 4, vw, bh - 8, 1, 2.2f, 0, k(INK, 0.85f)); d.rect(bx + 74, y + 4, 2.2f, bh - 8, 0, 0, 0, k(INK, 0.85f)); d.rect(bx + vw - 76, y + 4, 2.2f, bh - 8, 0, 0, 0, k(INK, 0.85f));
        boolean l = held(bx, y, 76, bh), r = held(bx + 76, y, vw - 76, bh);
        if (l) rect(bx, y + 4, 76, bh - 8, 2, INK, 0.16f);
        if (r) rect(bx + vw - 76, y + 4, 76, bh - 8, 2, INK, 0.16f);
        icon("back", bx + 38, y + bh / 2, 32, LEAF, 1); icon("fwd", bx + vw - 38, y + bh / 2, 32, LEAF, 1);
        fit(value, bx + vw / 2, y + bh / 2, 29, vw - 156, INK, 1, 1);
        return hit(bx, y, 76, bh) ? -1 : hit(bx + 76, y, vw - 76, bh) ? 1 : 0;
    }
    public boolean toggle(String label, boolean on, float x, float y, float tw) {
        float bh = 72, sw = 104, sx = x + tw - sw;
        fit(label, x, y + bh / 2, 30, tw - sw - 20, INK, 1, 0);
        // Two printed squares, the chosen one inked.
        rect(on ? sx + sw / 2 : sx, y + 11, sw / 2, 50, 2, on ? SEAL : GREY, 1);
        d.rect(sx, y + 11, sw, 50, 2, 2.4f, 0, k(INK, 1)); d.rect(sx + sw / 2 - 1.2f, y + 11, 2.4f, 50, 0, 0, 0, k(INK, 1));
        icon(on ? "check" : "minus", on ? sx + sw * 0.75f : sx + sw * 0.25f, y + 36, 32, WHITE, 1);
        return hit(x, y, tw, bh);
    }
    /** How good something is, 0 to 5. */
    public void dots(int n, float x, float y, int rgb) { for (int i = 0; i < 5; i++) { rect(x + i * 21 - 7, y - 8, 14, 16, 2, i < n ? rgb : 0xCBC1A8, 1); } }
}
