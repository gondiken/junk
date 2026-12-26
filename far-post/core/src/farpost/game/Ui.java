package farpost.game;

import farpost.U;
import farpost.gfx.Font;
import farpost.gfx.Gl;
import farpost.gfx.UiDraw;

/** Immediate-mode interface: draw a control and learn in the same call whether it was tapped. A phone is 720 units wide. */
public final class Ui {
    /** Writing is warm light on the darkened picture; what can be pressed next is a small sun; cool sky blue marks what is done. */
    public static final int LIGHT = 0xFFF6E8, DIM = 0xC3C9CE, SUN = 0xFFB84D, LAMP = 0xF7D9A0, SKY = 0xA9D4EA, NIGHT = 0x0D141C, FAINT = 0x6F7A84;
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

    /** Dusk falling over the bottom of the picture, for lists and controls to sit in; or a soft pool of shade for something small. */
    public void panel(float x, float y, float pw, float ph) {
        if (pw > 600) { d.rect(-4, y - 130, w + 8, 170, 0, 0, 0, k(NIGHT, 0.80f), UiDraw.DUSK); d.rect(-4, y + 40, w + 8, h - y - 36, 0, 0, 0, k(NIGHT, 0.80f), UiDraw.DIM); }
        else pool(x, y, pw, ph);
    }
    private void pool(float x, float y, float pw, float ph) { d.rect(x + 6, y + 6, pw - 6, ph - 12, Math.min(40, ph / 3), 0, 30, k(NIGHT, 0.62f)); }
    /** Darkness at the head of the picture, for titles. */
    public void lid(float height, float a) { d.rect(-4, -4, w + 8, height, 0, 0, 0, k(NIGHT, a), UiDraw.LID); }
    /** The darker corners of a lens. */
    public void lens(float a) { d.rect(0, 0, w, h, 0, 0, 0, k(0x05080C, a), UiDraw.LENS); }
    /** A short line of writing over grass, net or crowd. */
    public void note(String s, float x, float y, float size, float a) {
        float tw = font.width(s, size), al = alpha;
        alpha *= a;
        d.rect(x - tw / 2 - 8, y - size * 0.55f, tw + 16, size * 1.1f, size / 2, 0, size * 0.8f, k(NIGHT, 0.55f));
        text(s, x, y, size, LIGHT, 1, 1);
        alpha = al;
    }
    /** A hair of light under something. */
    public void hair(float x, float y, float hw, float a) { d.rect(x, y, hw, 1.6f, 0, 0, 0, k(LIGHT, a)); }
    /** The one thing to press: a low sun with its glow. */
    public void sun(float x, float y, float r, boolean hd) {
        d.rect(x - r, y - r, r * 2, r * 2, r, 0, r * (hd ? 0.75f : 0.5f), k(0xFF8A2A, 0.55f));
        circle(x, y, r, SUN, 1);
        d.rect(x - r * 0.72f, y - r * 0.86f, r * 1.3f, r * 1.2f, r * 0.6f, 0, r * 0.42f, k(0xFFE9B8, hd ? 0.9f : 0.62f));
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
        d.text(s, l, y + size * 0.03f, size, k(0x05090F, 0.60f * a), 0.20f, 0.24f);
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

    /** A line of a list, or with main the one to press first: a sun on the left and room for the caller to fill in. */
    public boolean card(float x, float y, float bw, float bh, boolean main) {
        boolean hd = held(x, y, bw, bh);
        if (hd) d.rect(x - 20, y, bw + 20, bh, 0, 0, 0, k(main ? SUN : LIGHT, 0.26f), UiDraw.WASH);
        if (main) sun(x + 46, y + bh / 2, Math.min(46, bh * 0.40f), hd);
        hair(x, y + bh, bw, 0.20f);
        return hit(x, y, bw, bh);
    }
    /** A disc with the word beside it. */
    /** Buttons under one another start here when it is above zero, so their icons stand in one line. */
    public float column;
    public boolean button(String label, String icon, float x, float y, float bw, float bh, boolean main) {
        boolean hd = held(x, y, bw, bh);
        float r = Math.min(40, bh * 0.44f), s = 34, tw = Math.min(font.width(label, s), bw - r * 2 - 18), l = column > 0 ? column + 38 - r : x + bw / 2 - (r * 2 + 18 + tw) / 2, my = y + bh / 2;
        d.rect(l + r, my - r * 0.7f, r + 18 + tw, r * 1.4f, r * 0.7f, 0, r * 0.8f, k(NIGHT, 0.45f));
        if (main) sun(l + r, my, r, hd); else { circle(l + r, my, r, hd ? LIGHT : NIGHT, hd ? 0.35f : 0.45f); ring(l + r, my, r, 2.4f, LIGHT, 0.9f); }
        icon(icon, l + r, my, r * 1.05f, main ? NIGHT : LIGHT, 1);
        fit(label, l + r * 2 + 18, my, s, tw + 1, LIGHT, 1, 0);
        return hit(x, y, bw, bh);
    }
    public boolean round(String icon, float x, float y, float r) {
        boolean hd = held(x - r - 8, y - r - 8, r * 2 + 16, r * 2 + 16);
        d.rect(x - r, y - r, r * 2, r * 2, r, 0, 8, k(hd ? LIGHT : NIGHT, 0.40f)); ring(x, y, r, 2.2f, LIGHT, 0.85f);
        icon(icon, x, y, r * 1.0f, LIGHT, 1);
        return hit(x - r - 8, y - r - 8, r * 2 + 16, r * 2 + 16);
    }

    /** Label with a value between two arrows. Returns -1, 0 or 1. */
    public int stepper(String label, String value, float x, float y, float sw, float lw) {
        float bh = 72;
        fit(label, x, y + bh / 2, 30, lw - 12, DIM, 1, 0);
        float bx = x + lw, vw = sw - lw;
        boolean l = held(bx, y, 76, bh), r = held(bx + 76, y, vw - 76, bh);
        if (l) circle(bx + 38, y + bh / 2, 32, LIGHT, 0.25f);
        if (r) circle(bx + vw - 38, y + bh / 2, 32, LIGHT, 0.25f);
        icon("back", bx + 38, y + bh / 2, 30, SUN, 1); icon("fwd", bx + vw - 38, y + bh / 2, 30, SUN, 1);
        fit(value, bx + vw / 2, y + bh / 2, 30, vw - 150, LIGHT, 1, 1);
        hair(x, y + bh, sw, 0.14f);
        return hit(bx, y, 76, bh) ? -1 : hit(bx + 76, y, vw - 76, bh) ? 1 : 0;
    }
    public boolean toggle(String label, boolean on, float x, float y, float tw) {
        float bh = 72, sx = x + tw - 40, my = y + bh / 2;
        fit(label, x, my, 30, tw - 100, DIM, 1, 0);
        // Sun up, or gone down.
        if (on) sun(sx, my, 20, held(x, y, tw, bh)); else ring(sx, my, 20, 2.6f, LIGHT, 0.65f);
        hair(x, y + bh, tw, 0.14f);
        return hit(x, y, tw, bh);
    }
    /** How good something is, 0 to 5. */
    public void dots(int n, float x, float y, int rgb) { for (int i = 0; i < 5; i++) if (i < n) circle(x + i * 22, y, 7, rgb, 1); else ring(x + i * 22, y, 7, 1.8f, LIGHT, 0.45f); }
}
