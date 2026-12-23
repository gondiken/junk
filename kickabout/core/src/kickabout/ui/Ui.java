package kickabout.ui;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;

import kickabout.U;
import kickabout.gfx.Font;
import kickabout.gfx.Gl;
import kickabout.gfx.UiDraw;

/** Immediate-mode interface: draw a control and learn in the same call whether it was tapped. Units are 720 to the screen height. */
public final class Ui {
    public static final int INK = 0x14283B, PANEL = 0x18344B, CREAM = 0xFFF6E3, MINT = 0x86D8B8, SKY = 0x8CC8F0, SOFT = 0xB9CCD9, CORAL = 0xF59A7F, GOLD = 0xF4CF7A;
    public final UiDraw d;
    public final Font font;
    public float w, h = 720, safeL, safeR;
    // Pointer state for menus.
    private float px, py, cx, cy, drag;
    private boolean down, released, moved;
    public boolean enabled = true, tapped;
    /** Vertical drag since last frame, for lists. */
    public float dy;
    private float lastY, clipT = -1e6f, clipB = 1e6f;
    public float alpha = 1;

    public Ui(Gl gl, Font font) { d = new UiDraw(gl, font); this.font = font; }

    public void press(float x, float y) { px = cx = x; py = cy = lastY = y; down = true; moved = false; released = false; }
    public void move(float x, float y) { cx = x; cy = y; if (Math.abs(x - px) + Math.abs(y - py) > 22) moved = true; }
    public void release(float x, float y) { cx = x; cy = y; released = down; down = false; }
    public void cancel() { down = released = false; }
    /** A screen change must not let one tap press two things. */
    public void consume() { released = false; down = false; }

    public void begin(float width, float left, float right) {
        w = width; safeL = left; safeR = right;
        dy = down && moved ? cy - lastY : 0;
        lastY = cy;
        tapped = false; alpha = 1; enabled = true;
        d.begin(w, h);
    }
    public void end() { d.end(); released = false; }

    public void clip(float top, float bottom) { clipT = top; clipB = bottom; }
    public void unclip() { clipT = -1e6f; clipB = 1e6f; }

    private boolean in(float x, float y, float a, float b, float c, float e) { return x >= a && y >= b && x <= a + c && y <= b + e; }

    public boolean held(float x, float y, float bw, float bh) { return enabled && down && !moved && in(px, py, x, y, bw, bh) && in(cx, cy, x, y, bw, bh) && py > clipT && py < clipB; }

    public boolean hit(float x, float y, float bw, float bh) {
        if (!enabled || !released || moved || !in(px, py, x, y, bw, bh) || !in(cx, cy, x, y, bw, bh) || py < clipT || py > clipB) return false;
        released = false;
        tapped = true;
        return true;
    }

    public static int c(int rgb, float a) { return ((int) (U.clamp(a, 0, 1) * 255) << 24) | (rgb & 0xFFFFFF); }
    private int k(int rgb, float a) { return c(rgb, a * alpha); }

    public void rect(float x, float y, float rw, float rh, float r, int rgb, float a) { d.rect(x, y, rw, rh, r, 0, 0, k(rgb, a)); }
    public void frame(float x, float y, float rw, float rh, float r, float t, int rgb, float a) { d.rect(x, y, rw, rh, r, t, 0, k(rgb, a)); }
    public void glow(float x, float y, float rw, float rh, float r, float soft, int rgb, float a) { d.rect(x, y, rw, rh, r, 0, soft, k(rgb, a)); }
    public void circle(float x, float y, float r, int rgb, float a) { d.rect(x - r, y - r, r * 2, r * 2, r, 0, 0, k(rgb, a)); }
    public void ring(float x, float y, float r, float t, int rgb, float a) { d.rect(x - r, y - r, r * 2, r * 2, r, t, 0, k(rgb, a)); }

    public void panel(float x, float y, float pw, float ph) {
        d.rect(x - 6, y + 2, pw + 12, ph + 12, 30, 0, 14, k(0x061018, 0.28f));
        d.rect(x, y, pw, ph, 24, 0, 0, k(PANEL, 0.86f));
    }

    /** align: 0 left, 1 centre, 2 right. y is the middle of the line. */
    public void text(String s, float x, float y, float size, int rgb, float a, int align) {
        float tw = font.width(s, size);
        d.text(s, align == 0 ? x : align == 1 ? x - tw / 2 : x - tw, y, size, k(rgb, a));
    }

    public void fit(String s, float x, float y, float size, float max, int rgb, float a, int align) {
        float tw = font.width(s, size);
        text(s, x, y, tw > max ? size * max / tw : size, rgb, a, align);
    }

    public void para(String s, float x, float y, float size, float max, float lead, int rgb, float a) {
        StringBuilder line = new StringBuilder();
        for (String word : s.split(" ")) {
            if (line.length() > 0 && font.width(line + " " + word, size) > max) { text(line.toString(), x, y, size, rgb, a, 0); y += lead; line.setLength(0); }
            if (line.length() > 0) line.append(' ');
            line.append(word);
        }
        text(line.toString(), x, y, size, rgb, a, 0);
    }

    public void icon(String n, float x, float y, float size, int rgb, float a) { d.icon(n, x, y, size, k(rgb, a)); }

    public boolean button(String label, float x, float y, float bw, float bh, boolean primary) { return button(label, null, x, y, bw, bh, primary ? CREAM : 0x2B4E69, primary ? INK : CREAM); }

    public boolean button(String label, String icon, float x, float y, float bw, float bh, int bg, int fg) {
        boolean hd = held(x, y, bw, bh);
        float g = hd ? 2 : 0, a = enabled ? 1 : 0.4f;
        d.rect(x + g, y + 4, bw - 2 * g, bh, bh * 0.36f, 0, 0, k(0x0A1A28, 0.35f * a));
        d.rect(x + g, y + g, bw - 2 * g, bh - 2 * g, bh * 0.36f, 0, 0, k(hd ? U.mix(bg, 0, 0.12f) : bg, a));
        float s = Math.min(30, bh * 0.44f), tw = label == null ? 0 : Math.min(font.width(label, s), bw - (icon == null ? 28 : 40 + bh * 0.5f));
        if (icon != null) {
            float is = bh * 0.52f, total = is + (label == null ? 0 : tw + 12);
            icon(icon, x + bw / 2 - total / 2 + is / 2, y + bh / 2 + g, is, fg, a);
            if (label != null) fit(label, x + bw / 2 - total / 2 + is + 12, y + bh / 2 + g, s, tw, fg, a, 0);
        } else if (label != null) fit(label, x + bw / 2, y + bh / 2 + g, s, tw, fg, a, 1);
        return hit(x, y, bw, bh);
    }

    public boolean round(String icon, float x, float y, float r, int bg, float ba, int fg) {
        boolean hd = held(x - r, y - r, r * 2, r * 2);
        circle(x, y, hd ? r - 2 : r, bg, hd ? Math.min(1, ba + 0.2f) : ba);
        icon(icon, x, y, r * 1.1f, fg, 1);
        return hit(x - r - 6, y - r - 6, r * 2 + 12, r * 2 + 12);
    }

    /** Label with a value between two arrows. Returns -1, 0 or 1. */
    public int stepper(String label, String value, float x, float y, float sw, float lw) {
        float bh = 56;
        text(label, x, y + bh / 2, 25, CREAM, 0.92f, 0);
        float bx = x + lw, vw = sw - lw;
        rect(bx, y, vw, bh, 20, 0x0E2435, 0.75f);
        int r = 0;
        if (held(bx, y, 62, bh)) rect(bx, y, 62, bh, 20, 0xFFFFFF, 0.12f);
        if (held(bx + vw - 62, y, 62, bh)) rect(bx + vw - 62, y, 62, bh, 20, 0xFFFFFF, 0.12f);
        icon("back", bx + 32, y + bh / 2, 30, MINT, 1); icon("fwd", bx + vw - 32, y + bh / 2, 30, MINT, 1);
        fit(value, bx + vw / 2, y + bh / 2, 25, vw - 130, CREAM, 1, 1);
        if (hit(bx, y, 62, bh)) r = -1;
        else if (hit(bx + 62, y, vw - 62, bh)) r = 1;
        return r;
    }

    public boolean toggle(String label, boolean on, float x, float y, float tw) {
        float bh = 56;
        fit(label, x, y + bh / 2, 25, tw - 100, CREAM, 0.92f, 0);
        float sw = 84, sx = x + tw - sw;
        rect(sx, y + 8, sw, 40, 20, on ? MINT : 0x0E2435, on ? 1 : 0.8f);
        circle(on ? sx + sw - 20 : sx + 20, y + 28, 15, on ? 0xFFFFFF : SOFT, 1);
        return hit(x, y, tw, bh);
    }
}
