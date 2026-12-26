package farpost.game;

import farpost.Rng;
import farpost.U;
import farpost.gfx.Font;
import farpost.gfx.Gl;
import farpost.gfx.Tone;
import farpost.gfx.UiDraw;

/** Immediate-mode interface: draw a control and learn in the same call whether it was tapped. A phone is 720 units wide. */
public final class Ui {
    /** Writing (LIGHT), quieter writing (DIM), the pile of yellow to press (SUN), what matters in writing (HOT), what is done (SKY), the dust panels are swept from (NIGHT) and what is not yet (FAINT). Set by the ground: dark writing on pale floors, pale on dark ones. */
    private static boolean night; private static int dust;
    public static int LIGHT, DIM, SUN = 0xFFC01E, HOT, SKY, NIGHT, FAINT;
    /** Always dark: for pictures lying on the yellow. */
    public static final int INK = 0x2A2433;
    public static void tone(Tone t) {
        LIGHT = t.ink; NIGHT = t.paper;
        DIM = U.mix(t.ink, t.paper, 0.17f); FAINT = U.mix(t.ink, t.paper, 0.52f); night = t.dark; dust = t.dark ? 0x5C8CF0 : 0x26B0C2;
        HOT = t.dark ? 0xFFCB4A : 0xD2341E; SKY = t.dark ? 0x7FE0E8 : 0x0B7F92;
    }
    /** The first of a team's colours that can be read on the floor of this ground and is not like the other side's (not, or null), or the first made strong enough. */
    public static int legible(Integer not, int... team) {
        for (int c : team) if ((not == null || U.colorDist(c, not) > 130) && Math.abs(U.luma(c) - U.luma(NIGHT)) > 0.34f) return c;
        int c = team[0];
        for (int i = 0; i < 12 && Math.abs(U.luma(c) - U.luma(NIGHT)) < 0.34f; i++) c = U.mix(c, LIGHT, 0.12f);
        return c;
    }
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
        this.dt = dt;
        drag = down && moved ? cy - lastY : 0;
        lastY = cy;
        if (down) fling = dt > 0 ? U.lerp(fling, U.clamp(drag / dt, -5000, 5000), 0.5f) : 0;
        else { drag = fling * dt; fling *= (float) Math.exp(-4.5f * dt); }
        tapped = false; alpha = 1; enabled = true;
        d.begin(w, h);
    }
    public void end() { grains(); d.end(); released = false; }

    // Loose grains on the glass: every press knocks some off.
    private static final int GRAINS = 420;
    private final float[] gr = new float[GRAINS * 6];
    private final int[] gc = new int[GRAINS];
    private final Rng rng = new Rng(5);
    private int gn;
    private float dt;
    public void puff(float x, float y, int a, int b, int n, float power) {
        for (int i = 0; i < n; i++) {
            int o = gn * 6; float t = rng.f() * 6.283f, v = (60 + 420 * rng.f() * rng.f()) * power;
            gr[o] = x + U.cos(t) * 10; gr[o + 1] = y + U.sin(t) * 10; gr[o + 2] = U.cos(t) * v; gr[o + 3] = U.sin(t) * v - 90 * power; gr[o + 4] = 0.35f + 0.4f * rng.f(); gr[o + 5] = 2 + 5 * rng.f() * rng.f();
            gc[gn] = rng.f() < 0.65f ? a : b; gn = (gn + 1) % GRAINS;
        }
    }
    private void grains() {
        alpha = 1;
        for (int i = 0; i < GRAINS; i++) {
            int o = i * 6; if (gr[o + 4] <= 0) continue;
            gr[o + 4] -= dt; float k = (float) Math.exp(-4 * dt);
            gr[o + 2] *= k; gr[o + 3] = gr[o + 3] * k + 520 * dt; gr[o] += gr[o + 2] * dt; gr[o + 1] += gr[o + 3] * dt;
            circle(gr[o], gr[o + 1], gr[o + 5] * Math.min(1, gr[o + 4] * 6), gc[i], 1);
        }
    }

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
        released = false; tapped = true; puff(cx, cy, SUN, 0xFF7A2A, 46, 1);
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

    /** Pale dust swept over the whole picture from y down, for the lists and controls of a menu to sit in. Never during play: it hides the pitch. */
    public void panel(float y) { d.rect(-4, y - 130, w + 8, 170, 0, 0, 0, k(NIGHT, 0.93f), UiDraw.DUSK); d.rect(-4, y + 40, w + 8, h - y - 36, 0, 0, 0, k(NIGHT, 0.93f), UiDraw.DIM); }
    /** A patch of it, only as large as it says, for something small over the pitch. */
    public void patch(float x, float y, float pw, float ph) { d.rect(x + 6, y + 6, pw - 6, ph - 12, Math.min(40, ph / 3), 0, 34, k(NIGHT, 0.80f)); }
    /** The same dust at the head of the picture, for titles. */
    public void lid(float height, float a) { d.rect(-4, -4, w + 8, height, 0, 0, 0, k(NIGHT, a), UiDraw.LID); }
    /** Powder over the whole picture, blown off grain by grain as a goes to 0. */
    public void veil(int rgb, float a) { d.rect(-4, -4, w + 8, h + 8, 0, 0, 0, c(rgb, a), UiDraw.VEIL); }
    /** A short line of writing over grass, net or crowd. */
    public void note(String s, float x, float y, float size, float a) {
        float tw = font.width(s, size), al = alpha;
        alpha *= a;
        d.rect(x - tw / 2 - 8, y - size * 0.55f, tw + 16, size * 1.1f, size / 2, 0, size * 0.8f, k(NIGHT, 0.80f));
        text(s, x, y, size, LIGHT, 1, 1);
        alpha = al;
    }
    /** A hair line under something. */
    public void hair(float x, float y, float hw, float a) { d.rect(x, y - 1, hw, 3.4f, 1.7f, 0, 0, k(LIGHT, a * 1.3f)); }
    /** The one thing to press: a pile of yellow powder, spilling where a finger rests on it. */
    public void sun(float x, float y, float r, boolean hd) { heap(x, y, r, SUN, 0xF58A12, hd); }
    /** A pile of pigment: denser underneath, thin at the rim, with what has rolled off lying round it. */
    private void heap(float x, float y, float r, int top, int low, boolean hd) {
        float s = hd ? 1.10f : 1;
        d.rect(x - r * 1.06f * s, y - r * 0.90f * s, r * 2.12f * s, r * 2.02f * s, r, 0, r * 0.20f, k(low, 0.96f));
        d.rect(x - r * 0.90f, y - r * 0.92f, r * 1.80f, r * 1.62f, r * 0.8f, 0, r * 0.24f, k(top, 1));
        if (r > 24) for (int i = 0; i < 26; i++) { float t = i * 2.4f, q = r * (1.06f + 0.42f * (i * 7 % 13) / 13f) * s; circle(x + U.cos(t) * q * 1.05f, y + U.sin(t) * q * 0.96f + r * 0.06f, 1.2f + 2.4f * (i * 5 % 11) / 11f, i % 3 == 0 ? low : top, 1); }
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
    private static final int[] RUN = {0x2B62EC, 0x7A3FD6, 0xE01E7F, 0xE83A30, 0xF0640C}, RUN_NIGHT = {0x5CC8FF, 0xB69AFF, 0xFF7AB8, 0xFF8A6A, 0xFFC23A};
    /** Text over the scene, in a dusting of the floor's colour so that it reads on grass, sky or crowd. */
    public void over(String s, float x, float y, float size, int rgb, float a, int align) {
        float tw = font.width(s, size), l = align == 0 ? x : align == 1 ? x - tw / 2 : x - tw;
        d.rect(l - size * 0.2f, y - size * 0.5f, tw + size * 0.4f, size, size * 0.5f, 0, size * 0.55f, k(NIGHT, 0.80f * a));
        if (rgb == HOT && size > 40) bold(s, l, y, size, a); else d.text(s, l, y, size, k(rgb, a));
    }
    /** The lettering of the title: pressed pigment, one colour running into the next, blowing away on the side it came from. */
    private void bold(String s, float l, float y, float size, float a) {
        float all = Math.max(1, font.width(s, size)), x = 0; int[] run = night ? RUN_NIGHT : RUN;
        for (int pass = 0; pass < 2; pass++) for (int i = 0; i < s.length(); i++) {
            String c = s.substring(i, i + 1); x = font.width(s.substring(0, i), size);
            float t = U.clamp((x + size * 0.2f) / Math.max(all, size * 3) * 4, 0, 3.999f); int col = U.mix(run[(int) t], run[(int) t + 1], t - (int) t);
            if (pass == 0) for (int j = 3; j > 0; j--) d.text(c, l + x - size * 0.032f * j, y - size * 0.006f * j, size, k(col, a), 0.06f, 0, 0.9f - 0.45f * j);
            else d.text(c, l + x, y, size, k(col, a), 0.045f, 0, 0);
        }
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

    /** A line of a list, or with main the one to press first: a pile of yellow on the left and room for the caller to fill in. */
    public boolean card(float x, float y, float bw, float bh, boolean main) {
        boolean hd = held(x, y, bw, bh);
        if (hd) d.rect(x - 20, y, bw + 20, bh, 0, 0, 0, k(SUN, main ? 0.5f : 0.7f), UiDraw.WASH);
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
        d.rect(l + r, my - r * 0.7f, r + 18 + tw, r * 1.4f, r * 0.7f, 0, r * 0.8f, k(NIGHT, 0.72f));
        if (main) sun(l + r, my, r, hd); else quiet(l + r, my, r, hd);
        icon(icon, l + r, my, r * 1.05f, main || !night ? INK : LIGHT, 1);
        fit(label, l + r * 2 + 18, my, s, tw + 1, LIGHT, 1, 0);
        return hit(x, y, bw, bh);
    }
    /** Other buttons are smaller, paler heaps, in the colour of the ground. */
    private void quiet(float x, float y, float r, boolean hd) { int c = U.mix(dust, night ? NIGHT : 0xFFFFFF, 0.42f); heap(x, y, r * 0.92f, hd ? SUN : c, hd ? 0xF58A12 : U.mix(dust, night ? NIGHT : 0xFFFFFF, 0.12f), hd); }
    public boolean round(String icon, float x, float y, float r) {
        boolean hd = held(x - r - 8, y - r - 8, r * 2 + 16, r * 2 + 16);
        quiet(x, y, r, hd);
        icon(icon, x, y, r * 1.0f, night ? LIGHT : INK, 1);
        return hit(x - r - 8, y - r - 8, r * 2 + 16, r * 2 + 16);
    }

    /** Label with a value between two arrows. Returns -1, 0 or 1. */
    public int stepper(String label, String value, float x, float y, float sw, float lw) {
        float bh = 72;
        fit(label, x, y + bh / 2, 30, lw - 12, DIM, 1, 0);
        float bx = x + lw, vw = sw - lw;
        boolean l = held(bx, y, 76, bh), r = held(bx + 76, y, vw - 76, bh);
        if (l) circle(bx + 38, y + bh / 2, 32, SUN, 0.8f);
        if (r) circle(bx + vw - 38, y + bh / 2, 32, SUN, 0.8f);
        icon("back", bx + 38, y + bh / 2, 30, HOT, 1); icon("fwd", bx + vw - 38, y + bh / 2, 30, HOT, 1);
        fit(value, bx + vw / 2, y + bh / 2, 30, vw - 150, LIGHT, 1, 1);
        hair(x, y + bh, sw, 0.14f);
        return hit(bx, y, 76, bh) ? -1 : hit(bx + 76, y, vw - 76, bh) ? 1 : 0;
    }
    public boolean toggle(String label, boolean on, float x, float y, float tw) {
        float bh = 72, sx = x + tw - 40, my = y + bh / 2;
        fit(label, x, my, 30, tw - 100, DIM, 1, 0);
        // A pile of colour, or none.
        if (on) sun(sx, my, 20, held(x, y, tw, bh)); else ring(sx, my, 20, 2.6f, LIGHT, 0.65f);
        hair(x, y + bh, tw, 0.14f);
        return hit(x, y, tw, bh);
    }
    /** How good something is, 0 to 5. */
    public void dots(int n, float x, float y, int rgb) { for (int i = 0; i < 5; i++) if (i < n) circle(x + i * 24, y, 9, rgb, 1); else circle(x + i * 24, y, 6, FAINT, 0.6f); }
}
