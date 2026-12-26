package farpost.gfx;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;

/** Batches rounded rectangles, text and icons into a single draw. */
public final class UiDraw {
    private static final int MAX = 4000, STRIDE = 44;
    private final Gl gl;
    private final Font font;
    private final ByteBuffer vb = ByteBuffer.allocateDirect(MAX * 4 * STRIDE).order(ByteOrder.nativeOrder());
    private final int[] mesh;
    private final int prog, uScale, uTex, uImg, uPx, uGrain;
    private int n;
    private float w, h, px = 1;
    public int screenH = 720;

    public UiDraw(Gl gl, Font font) {
        this.gl = gl; this.font = font;
        prog = gl.program(Shaders.UI_V, Shaders.UI_F);
        uScale = gl.uniform(prog, "uScale"); uTex = gl.uniform(prog, "uTex"); uImg = gl.uniform(prog, "uImg"); uPx = gl.uniform(prog, "uPx"); uGrain = gl.uniform(prog, "uGrain");
        mesh = gl.mesh(STRIDE, new int[][]{{2, 0, 0}, {4, 0, 8}, {4, 0, 24}, {4, 1, 40}});
        ByteBuffer ib = ByteBuffer.allocateDirect(MAX * 24).order(ByteOrder.nativeOrder());
        for (int i = 0; i < MAX; i++) { int b = i * 4; ib.putInt(b).putInt(b + 1).putInt(b + 2).putInt(b).putInt(b + 2).putInt(b + 3); }
        ib.flip();
        gl.upload(mesh, null, vb.capacity(), ib, MAX * 24, true);
    }

    public void begin(float w, float h) { this.w = w; this.h = h; n = 0; vb.clear(); px = h / screenH; }

    private void v(float x, float y, float u, float t, float hw, float hh, float a, float b, float c, float d, int argb) {
        vb.putFloat(x).putFloat(y).putFloat(u).putFloat(t).putFloat(hw).putFloat(hh).putFloat(a).putFloat(b).putFloat(c).putFloat(d);
        vb.put((byte) (argb >> 16)).put((byte) (argb >> 8)).put((byte) argb).put((byte) (argb >>> 24));
    }

    public static final int DUSK = -1, WASH = -2, DIM = -3, LID = -5, VEIL = -6;
    /** The grains every edge crumbles by, shared with the world. */
    public int noise;

    public void rect(float x, float y, float rw, float rh, float r, float border, float soft, int argb) { rect(x, y, rw, rh, r, border, soft, argb, 0); }
    public void rect(float x, float y, float rw, float rh, float r, float border, float soft, int argb, int kind) {
        if (n >= MAX || (argb >>> 24) == 0 || rw <= 0 || rh <= 0) return;
        float hw = rw / 2, hh = rh / 2, e = Math.max(soft, px) + px, cx = x + hw, cy = y + hh;
        r = Math.min(r, Math.min(hw, hh));
        v(cx - hw - e, cy - hh - e, -hw - e, -hh - e, hw, hh, r, border, soft, kind, argb); v(cx + hw + e, cy - hh - e, hw + e, -hh - e, hw, hh, r, border, soft, kind, argb);
        v(cx + hw + e, cy + hh + e, hw + e, hh + e, hw, hh, r, border, soft, kind, argb); v(cx - hw - e, cy + hh + e, -hw - e, hh + e, hw, hh, r, border, soft, kind, argb);
        n++;
    }

    /** A line with round ends. */
    public void line(float x0, float y0, float x1, float y1, float w, int argb) {
        float dx = x1 - x0, dy = y1 - y0, l = (float) Math.sqrt(dx * dx + dy * dy);
        if (n >= MAX || (argb >>> 24) == 0) return;
        if (l < 0.01f) { dx = 1; dy = 0; l = 0.01f; } else { dx /= l; dy /= l; }
        float r = w / 2, hw = l / 2 + r, hh = r, e = 2 * px, cx = (x0 + x1) / 2, cy = (y0 + y1) / 2, a = hw + e, b = hh + e;
        v(cx - dx * a + dy * b, cy - dy * a - dx * b, -a, -b, hw, hh, r, 0, 0, 0, argb); v(cx + dx * a + dy * b, cy + dy * a - dx * b, a, -b, hw, hh, r, 0, 0, 0, argb);
        v(cx + dx * a - dy * b, cy + dy * a + dx * b, a, b, hw, hh, r, 0, 0, 0, argb); v(cx - dx * a - dy * b, cy - dy * a + dx * b, -a, b, hw, hh, r, 0, 0, 0, argb);
        n++;
    }

    private int image;
    private float imgW = 1, imgH = 1;
    /** The one sheet of pictures the interface has, logo and gear, plain RGBA squeezed with deflate. */
    public void picture(byte[] deflated, int pw, int ph) {
        imgW = pw; imgH = ph;
        ByteBuffer b = ByteBuffer.allocateDirect(pw * ph * 4);
        b.put(Font.inflate(deflated, pw * ph * 4)).flip();
        image = gl.texture(pw, ph, 4, b, true, false);
    }
    /** A piece of the sheet, given in its own pixels, shown at a place and size. */
    public void picture(float sx, float sy, float sw, float sh, float x, float y, float pw, float ph, float a) {
        if (n >= MAX) return;
        int c = (int) (a * 255) << 24 | 0xFFFFFF;
        float u0 = (sx + 0.5f) / imgW, v0 = (sy + 0.5f) / imgH, u1 = (sx + sw - 0.5f) / imgW, v1 = (sy + sh - 0.5f) / imgH;
        v(x, y, u0, v0, 0, 0, 0, 0, 0, 2, c); v(x + pw, y, u1, v0, 0, 0, 0, 0, 0, 2, c); v(x + pw, y + ph, u1, v1, 0, 0, 0, 0, 0, 2, c); v(x, y + ph, u0, v1, 0, 0, 0, 0, 0, 2, c);
        n++;
    }

    private void glyph(Font.Glyph g, float x, float y, float s, int argb) { glyph(g, x, y, s, argb, 0, 0); }
    private void glyph(Font.Glyph g, float x, float y, float s, int argb, float fat, float soft) {
        if (n >= MAX || g.w == 0) return;
        float x1 = x + g.w * s, y1 = y + g.h * s;
        v(x, y, g.u0, g.v0, 0, 0, fat, shed, soft, 1, argb); v(x1, y, g.u1, g.v0, 0, 0, fat, shed, soft, 1, argb);
        v(x1, y1, g.u1, g.v1, 0, 0, fat, shed, soft, 1, argb); v(x, y1, g.u0, g.v1, 0, 0, fat, shed, soft, 1, argb);
        n++;
    }

    public void text(String str, float x, float y, float size, int argb) { text(str, x, y, size, argb, 0, 0); }
    /** fat thickens the letters and soft blurs them, as fractions of the distance field: for shadows and outlines. */
    public void text(String str, float x, float y, float size, int argb, float fat, float soft) { text(str, x, y, size, argb, fat, soft, 0); }
    private float shed;
    /** loose: only grains of the letters, few when it is near -1 and more towards 1; 0 for whole ones. */
    public void text(String str, float x, float y, float size, int argb, float fat, float soft, float loose) {
        shed = loose == 0 ? 0 : loose + 2;
        float s = size / font.size, base = y + size * 0.355f;
        for (int i = 0; i < str.length(); i++) {
            Font.Glyph g = font.glyph(str.charAt(i));
            glyph(g, x + g.ox * s, base + g.oy * s, s, argb, fat, soft);
            x += g.adv * s;
        }
        shed = 0;
    }

    public void icon(String name, float x, float y, float size, int argb) {
        Font.Glyph g = font.icon(name);
        if (g == null) throw new IllegalArgumentException(name);
        float s = size / g.w;
        glyph(g, x - g.w * s / 2, y - g.h * s / 2, s, argb);
    }

    public void end() {
        if (n == 0) return;
        vb.flip();
        gl.use(prog);
        gl.blend(1); gl.depth(false, false);
        gl.u4f(uScale, 2 / w, -2 / h, -1, 1);
        gl.u1f(uPx, px);
        gl.bind(0, font.tex); gl.u1i(uTex, 0); gl.bind(1, image); gl.u1i(uImg, 1); gl.bind(2, noise); gl.u1i(uGrain, 2);
        gl.upload(mesh, vb, n * 4 * STRIDE, null, 0, true);
        gl.draw(mesh, 0, n * 6);
        gl.blend(0);
        n = 0; vb.clear();
    }
}
