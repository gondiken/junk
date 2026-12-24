package kickabout.ui;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;

import kickabout.U;
import kickabout.gfx.Font;
import kickabout.gfx.Gl;
import kickabout.gfx.UiDraw;

/** Immediate-mode interface: draw a control and learn in the same call whether it was tapped. Units are 720 to the screen height. */
public final class Ui {
    /** Inks for lettering and marks over the match. */
    public static final int INK = 0x1F2A36, PANEL = 0x1F2A36, CREAM = 0xFDF0D2, MINT = 0x9CCFA8, SKY = 0x7DB7C9, SOFT = 0xCBBF9F, CORAL = 0xE5633F, GOLD = 0xEDB44A;
    /** Inks for everything printed on paper. */
    public static final int PAPER = 0xF5E7C6, CARD = 0xFCF2D9, TINT = 0xE3D0A3, TEXT = 0x1F2A36, DIM = 0x6E6552, RED = 0xC2422A, GREEN = 0x2C6E55, BLUE = 0x2C6480, OCHRE = 0xB9771C;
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

    /** A sheet of paper with a printed border. */
    public void panel(float x, float y, float pw, float ph) {
        d.rect(x, y, pw, ph, 2, 0, 0, k(CARD, 1));
        d.rect(x, y, pw, ph, 2, 3, 0, k(TEXT, 1)); d.rect(x + 7, y + 7, pw - 14, ph - 14, 0, 1.4f, 0, k(TEXT, 0.55f));
    }

    /** align: 0 left, 1 centre, 2 right. y is the middle of the line. Large sizes come out in the headline face. */
    public void text(String s, float x, float y, float size, int rgb, float a, int align) { text(s, x, y, size, size >= Font.HEAD, rgb, a, align); }
    private void text(String s, float x, float y, float size, boolean big, int rgb, float a, int align) {
        float tw = font.width(s, size, big);
        d.text(s, align == 0 ? x : align == 1 ? x - tw / 2 : x - tw, y, size, big, k(rgb, a));
    }

    public void fit(String s, float x, float y, float size, float max, int rgb, float a, int align) {
        boolean big = size >= Font.HEAD;
        float tw = font.width(s, size, big);
        text(s, x, y, tw > max ? size * max / tw : size, big, rgb, a, align);
    }

    /** Printer's dots leading the eye from a name to what belongs to it. */
    public void leader(float x0, float x1, float y, int rgb, float a) { for (float x = (float) Math.ceil(x0 / 10) * 10; x < x1; x += 10) d.rect(x - 1.7f, y - 1.7f, 3.4f, 3.4f, 1.7f, 0, 0, k(rgb, a)); }
    public void stamp(float x, float y, float sw, float sh, float hole, int rgb, float a) { d.stamp(x, y, sw, sh, hole, k(rgb, a)); }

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

    /** The mark that hangs over a player: a solid pointer with an ink edge. */
    public void pointer(float x, float y, float size, int rgb, float a) { icon("tri", x, y + size * 0.04f, size * 1.5f, INK, a); icon("tri", x, y, size, rgb, a); }

    /** The mark for where something is about to go: a ring and its centre. */
    public void target(float x, float y, float r, int rgb, float a) {
        ring(x, y, r + 2.5f, r * 0.30f + 5, INK, 0.9f * a); ring(x, y, r, r * 0.30f, rgb, a); circle(x, y, r * 0.30f + 2, INK, 0.9f * a); circle(x, y, r * 0.30f, rgb, a);
    }

    public boolean button(String label, float x, float y, float bw, float bh, boolean primary) { return button(label, x, y, bw, bh, primary ? RED : CARD, primary ? CARD : TEXT); }

    /** A block of solid ink with the word left bare, or on plain paper a ruled box. */
    public boolean button(String label, float x, float y, float bw, float bh, int bg, int fg) {
        boolean hd = held(x, y, bw, bh), open = bg == CARD;
        float a = enabled ? 1 : 0.35f;
        d.rect(x, y, bw, bh, 2, 0, 0, k(hd ? U.mix(bg, TEXT, open ? 0.14f : 0.35f) : bg, a));
        if (open) d.rect(x, y, bw, bh, 2, 3, 0, k(TEXT, a));
        else d.rect(x + 6, y + 6, bw - 12, bh - 12, 0, 1.6f, 0, k(fg, 0.55f * a));
        fit(label, x + bw / 2, y + bh / 2, Math.max(Font.HEAD, Math.min(46, bh * 0.50f)), bw - 28, fg, a, 1);
        return hit(x, y, bw, bh);
    }

    public boolean round(String icon, float x, float y, float r, int bg, float ba, int fg) {
        boolean hd = held(x - r, y - r, r * 2, r * 2);
        circle(x, y, r, hd ? U.mix(bg, 0x808080, 0.35f) : bg, ba);
        icon(icon, x, y, r * 1.1f, fg, 1);
        return hit(x - r - 6, y - r - 6, r * 2 + 12, r * 2 + 12);
    }

    /** A programme line: name, dots, then a value between two pointers. Returns -1, 0 or 1. */
    public int stepper(String label, String value, float x, float y, float sw, float lw) {
        float bh = 56, my = y + bh / 2, bx = x + lw, vw = sw - lw, l = font.width(label, 23);
        text(label, x, my, 23, TEXT, 1, 0);
        float size = 29, tw = Math.min(font.width(value, size), vw - 104), vx = x + sw - 46 - Math.max(tw, Math.min(150, vw - 104)) / 2, half = Math.max(tw, Math.min(150, vw - 104)) / 2;
        leader(x + l + 12, vx - half - 48, my + 6, TEXT, 0.55f);
        fit(value, vx, my, size, vw - 104, TEXT, 1, 1);
        pointer(vx - half - 26, my, -1, held(bx, y, sw - lw - half - 46, bh)); pointer(x + sw - 20, my, 1, held(vx, y, x + sw - vx, bh));
        if (hit(bx, y, vx - half - bx, bh)) return -1;
        return hit(vx - half, y, x + sw - vx + half, bh) ? 1 : 0;
    }

    private void pointer(float x, float y, int dir, boolean hd) { icon(dir < 0 ? "left" : "right", x, y, 34, hd ? TEXT : RED, 1); }

    /** A line with a box to tick. */
    public boolean toggle(String label, boolean on, float x, float y, float tw) {
        float my = y + 28, l = Math.min(font.width(label, 23), tw - 70);
        fit(label, x, my, 23, tw - 70, TEXT, 1, 0);
        leader(x + l + 12, x + tw - 50, my + 6, TEXT, 0.55f);
        frame(x + tw - 38, my - 17, 34, 34, 1, 3, TEXT, 1);
        if (on) icon("check", x + tw - 18, my - 4, 50, RED, 1);
        return hit(x, y, tw, 56);
    }
}
