package kickabout.gfx;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;

/** Batches rounded rectangles, text and icons into a single draw. */
public final class UiDraw {
    private static final int MAX = 4000, STRIDE = 44;
    private final Gl gl;
    private final Font font;
    private final ByteBuffer vb = ByteBuffer.allocateDirect(MAX * 4 * STRIDE).order(ByteOrder.nativeOrder());
    private final int[] mesh;
    private final int prog, uScale, uTex, uPx, uGrain;
    private int n;
    /** The grain that every ink in the game shares. */
    public int grain;
    private float w, h, px = 1;
    public int screenH = 720;

    public UiDraw(Gl gl, Font font) {
        this.gl = gl; this.font = font;
        prog = gl.program(Shaders.UI_V, Shaders.UI_F, null);
        uScale = gl.uniform(prog, "uScale"); uTex = gl.uniform(prog, "uTex"); uPx = gl.uniform(prog, "uPx"); uGrain = gl.uniform(prog, "uGrain");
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

    public void rect(float x, float y, float rw, float rh, float r, float border, float soft, int argb) {
        if (n >= MAX || (argb >>> 24) == 0 || rw <= 0 || rh <= 0) return;
        float hw = rw / 2, hh = rh / 2, e = Math.max(soft, px) + px, cx = x + hw, cy = y + hh;
        r = Math.min(r, Math.min(hw, hh));
        v(cx - hw - e, cy - hh - e, -hw - e, -hh - e, hw, hh, r, border, soft, 0, argb); v(cx + hw + e, cy - hh - e, hw + e, -hh - e, hw, hh, r, border, soft, 0, argb);
        v(cx + hw + e, cy + hh + e, hw + e, hh + e, hw, hh, r, border, soft, 0, argb); v(cx - hw - e, cy + hh + e, -hw - e, hh + e, hw, hh, r, border, soft, 0, argb);
        n++;
    }

    private void glyph(Font.Glyph g, float x, float y, float s, int argb) {
        if (n >= MAX || g.w == 0) return;
        float x1 = x + g.w * s, y1 = y + g.h * s;
        v(x, y, g.u0, g.v0, 0, 0, 0, 0, 0, 1, argb); v(x1, y, g.u1, g.v0, 0, 0, 0, 0, 0, 1, argb);
        v(x1, y1, g.u1, g.v1, 0, 0, 0, 0, 0, 1, argb); v(x, y1, g.u0, g.v1, 0, 0, 0, 0, 0, 1, argb);
        n++;
    }

    public void text(String str, float x, float y, float size, boolean big, int argb) {
        float s = size * (big ? Font.TALL : 1) / font.size, base = y + size * (big ? 0.475f : 0.35f);
        for (int i = 0; i < str.length(); i++) {
            Font.Glyph g = big ? font.headline(str.charAt(i)) : font.glyph(str.charAt(i));
            glyph(g, x + g.ox * s, base + g.oy * s, s, argb);
            x += g.adv * s;
        }
    }

    /** A sheet with a perforated edge, like a postage stamp. */
    public void stamp(float x, float y, float rw, float rh, float hole, int argb) {
        if (n >= MAX || (argb >>> 24) == 0) return;
        float hw = rw / 2, hh = rh / 2, cx = x + hw, cy = y + hh;
        v(x, y, -hw, -hh, hw, hh, hole, 0, 0, 2, argb); v(x + rw, y, hw, -hh, hw, hh, hole, 0, 0, 2, argb);
        v(x + rw, y + rh, hw, hh, hw, hh, hole, 0, 0, 2, argb); v(x, y + rh, -hw, hh, hw, hh, hole, 0, 0, 2, argb);
        n++;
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
        gl.blend(1); gl.depth(false, false); gl.cull(false);
        gl.u4f(uScale, 2 / w, -2 / h, -1, 1);
        gl.u1f(uPx, px);
        gl.bind(0, font.tex); gl.u1i(uTex, 0); gl.bind(1, grain); gl.u1i(uGrain, 1);
        gl.upload(mesh, vb, n * 4 * STRIDE, null, 0, true);
        gl.draw(mesh, 0, n * 6);
        gl.blend(0);
        n = 0; vb.clear();
    }
}
