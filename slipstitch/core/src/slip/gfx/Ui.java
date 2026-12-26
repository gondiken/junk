package slip.gfx;

import java.util.HashMap;
import slip.sim.U;

/** Lays patches, labels and stitched words over the picture. Lengths are in units of 1/360 of the screen's width. */
public final class Ui {
    private static final int[] SIZES = {2, 2, 4};
    private final Gl gl;
    private final int prog, sheet, vbo, uScreen, uSheet;
    private final HashMap<String, float[]> bits = new HashMap<String, float[]>();
    private float[] v = new float[8 * 6 * 900];
    private int n;
    private final float sw, sh, size;
    public float unit = 1, wide = 360, tall = 800, top = 12, bottom = 10;
    /** Everything drawn is faded and shifted by these. */
    public float alpha = 1, dx, dy;

    public Ui(Gl gl) {
        this.gl = gl;
        prog = gl.program(Shaders.UI_V, Shaders.UI_F, new String[]{"aPos", "aUv", "aCol"});
        uScreen = gl.uniform(prog, "uScreen");
        uSheet = gl.uniform(prog, "uSheet");
        int[] s = new int[2];
        byte[] p = Assets.source.picture("sheet.webp", s);
        sheet = gl.texture(s[0], s[1], 1, p, false, true);
        String[] l = new String(Assets.source.read("sheet.txt")).split("\n");
        String[] h = l[0].split(" ");
        sw = Integer.parseInt(h[0]);
        sh = Integer.parseInt(h[1]);
        size = Integer.parseInt(h[2]);
        for (int i = 1; i < l.length; i++) {
            String[] q = l[i].split(" ");
            float[] f = new float[7];
            for (int k = 1; k < q.length; k++) f[k - 1] = Float.parseFloat(q[k]);
            bits.put(q[0], f);
        }
        vbo = gl.buffer(v, 8, true);
    }

    public void screen(int w, int h, float topPx, float bottomPx) {
        unit = w / 360f;
        // On a wide screen keep the parts a sensible size.
        if (h / (float) w < 1.5f) unit = h / 1.5f / 360f;
        wide = w / unit;
        tall = h / unit;
        top = Math.max(10, topPx / unit);
        bottom = Math.max(8, bottomPx / unit);
        pw = w;
        ph = h;
    }

    private float pw = 1, ph = 1;

    private void corner(float x, float y, float u, float w, float r, float g, float b, float a) {
        if (n + 8 > v.length) v = java.util.Arrays.copyOf(v, v.length * 2);
        v[n++] = (x + dx) * unit; v[n++] = (y + dy) * unit; v[n++] = u; v[n++] = w;
        v[n++] = r; v[n++] = g; v[n++] = b; v[n++] = a * alpha;
    }

    /** One bit of the sheet, centred at x, y, w wide, turned. */
    public void bit(String name, float x, float y, float w, float turn, int col, float a) {
        float[] f = bits.get(name);
        stretch(f, x, y, w, w * f[3] / f[2], turn, col, a, 0, 1);
    }

    private void stretch(float[] f, float x, float y, float w, float h, float turn, int col, float a, float u0, float u1) {
        float c = U.cos(turn), s = U.sin(turn), r = (col >> 16 & 255) / 255f, g = (col >> 8 & 255) / 255f, b = (col & 255) / 255f;
        float hx = w / 2, hy = h / 2;
        float l = (f[0] + f[2] * u0) / sw, t = f[1] / sh, rr = (f[0] + f[2] * u1) / sw, bb = (f[1] + f[3]) / sh;
        float ax = x - hx * c + hy * s, ay = y - hx * s - hy * c, bx = x + hx * c + hy * s, by = y + hx * s - hy * c;
        float cx = x + hx * c - hy * s, cy = y + hx * s + hy * c, ex = x - hx * c - hy * s, ey = y - hx * s + hy * c;
        corner(ax, ay, l, t, r, g, b, a); corner(bx, by, rr, t, r, g, b, a); corner(cx, cy, rr, bb, r, g, b, a);
        corner(ax, ay, l, t, r, g, b, a); corner(cx, cy, rr, bb, r, g, b, a); corner(ex, ey, l, bb, r, g, b, a);
    }

    /** A patch lying on the picture, with the soft shade it throws. press 0..1 pushes it down. */
    public void patch(String name, float x, float y, float w, float press, float a) {
        float k = 1 - 0.07f * press;
        bit("soft", x + 2, y + 5 - 3 * press, w * 1.30f, 0, 0x1A2030, 0.62f * a);
        bit(name, x + 0.8f, y + 1.8f - press, w * k, 0, 0x232838, 0.75f * a);
        bit(name, x, y + press, w * k, 0, 0xFFFFFF, a);
    }

    public void box(float x, float y, float w, float h, int col, float a) {
        stretch(bits.get("white"), x + w / 2, y + h / 2, w, h, 0, col, a, 0.25f, 0.75f);
    }

    /** A soft-edged dark or light patch, to lift words off a busy picture. */
    public void glow(float x, float y, float w, float h, int col, float a) { stretch(bits.get("soft"), x, y, w, h, 0, col, a, 0, 1); }

    /** A linen card, w wide. */
    public void card(float x, float y, float w, int col, float a) {
        float[] f = bits.get("card");
        float h = w * f[3] / f[2];
        stretch(f, x + 1, y + 2.6f, w, h, 0, 0x232838, 0.45f * a, 0, 1);
        stretch(f, x, y, w, h, 0, col, a, 0, 1);
    }

    /** A linen label. */
    public void label(float x, float y, float w, float h, int col, float a) {
        float[] f = bits.get("label");
        float e = 0.16f, ew = h * f[2] / f[3] * e;
        for (int k = 0; k < 2; k++) {
            float ox = k == 0 ? 1 : 0, oy = k == 0 ? 2.4f : 0;
            int c = k == 0 ? 0x232838 : col;
            float al = k == 0 ? 0.42f * a : a;
            stretch(f, x - w / 2 + ew / 2 + ox, y + oy, ew, h, 0, c, al, 0, e);
            stretch(f, x + w / 2 - ew / 2 + ox, y + oy, ew, h, 0, c, al, 1 - e, 1);
            // The middle repeats, so that its tacking keeps its size.
            float left = x - w / 2 + ew, rest = w - ew * 2, whole = h * f[2] / f[3] * (1 - 2 * e);
            int m = Math.max(1, Math.round(rest / whole));
            for (int i = 0; i < m; i++) stretch(f, left + rest * (i + 0.5f) / m + ox, y + oy, rest / m + 0.2f, h, 0, c, al, e, 1 - e);
        }
    }

    /** A length of thread between two places. */
    public void cord(float x0, float y0, float x1, float y1, float w, int col, float a) {
        float[] f = bits.get("cord");
        float ex = x1 - x0, ey = y1 - y0, L = U.sqrt(ex * ex + ey * ey), turn = (float) Math.atan2(ey, ex), each = w * f[2] / f[3];
        int m = Math.max(1, Math.round(L / each));
        for (int i = 0; i < m; i++) {
            float t = (i + 0.5f) / m;
            stretch(f, x0 + ex * t, y0 + ey * t, L / m + 0.3f, w, turn, col, a, 0, 1);
        }
    }

    public float width(String s, float h) {
        float w = 0;
        for (int i = 0; i < s.length(); i++) {
            float[] f = bits.get("=" + s.charAt(i));
            w += (f == null ? size * 0.28f : f[6]) * h / size;
        }
        return w;
    }

    /** Stitched words, centred on x, with y at the foot of the letters. */
    public void words(String s, float x, float y, float h, int col, float a) {
        float k = h / size, at = x - width(s, h) / 2;
        for (int pass = 0; pass < 2; pass++) {
            float p = at;
            for (int i = 0; i < s.length(); i++) {
                float[] f = bits.get("=" + s.charAt(i));
                if (f == null) { p += size * 0.28f * k; continue; }
                float w = f[2] * k, hh = f[3] * k, cx = p + f[4] * k + w / 2, cy = y + f[5] * k + hh / 2;
                if (pass == 0) stretch(f, cx + h * 0.03f, cy + h * 0.065f, w, hh, 0, 0x1C2236, 0.55f * a, 0, 1);
                else stretch(f, cx, cy, w, hh, 0, col, a, 0, 1);
                p += f[6] * k;
            }
        }
    }

    public void flush() {
        if (n == 0) return;
        gl.depth(false, false);
        gl.blend(Gl.ALPHA);
        gl.use(prog);
        gl.set4(uScreen, 2 / pw, 2 / ph, 0, 0);
        gl.sampler(uSheet, 0);
        gl.bindTexture(0, sheet, false);
        gl.update(vbo, v, n);
        gl.bind(vbo, 0, SIZES, false);
        gl.unbind(3);
        gl.triangles(0, n / 8);
        gl.blend(Gl.OFF);
        gl.depth(true, true);
        n = 0;
    }

    /** A whole picture behind everything, cut to fill the screen. */
    public void picture(int tex, float pictureAspect, float slide, float bright) {
        flush();
        float want = pw / ph, u0 = 0, u1 = 1, t0 = 0, t1 = 1;
        if (want < pictureAspect) { float k = want / pictureAspect; u0 = 0.5f - k / 2; u1 = 0.5f + k / 2; }
        else { float k = pictureAspect / want; t0 = (1 - k) / 2; t1 = t0 + k; }
        float x0 = slide * wide, x1 = x0 + wide, a = alpha;
        float[][] q = {{x0, 0, u0, t0}, {x1, 0, u1, t0}, {x1, tall, u1, t1}, {x0, 0, u0, t0}, {x1, tall, u1, t1}, {x0, tall, u0, t1}};
        float ox = dx, oy = dy;
        dx = dy = 0;
        for (float[] c : q) corner(c[0], c[1], c[2], c[3], bright, bright, bright, 1);
        dx = ox; dy = oy;
        gl.depth(false, false);
        gl.blend(Gl.ALPHA);
        gl.use(prog);
        gl.set4(uScreen, 2 / pw, 2 / ph, 0, 0);
        gl.sampler(uSheet, 0);
        gl.bindTexture(0, tex, false);
        gl.update(vbo, v, n);
        gl.bind(vbo, 0, SIZES, false);
        gl.unbind(3);
        gl.triangles(0, 6);
        gl.blend(Gl.OFF);
        n = 0;
    }

    /** Where a point of such a picture (0..1) comes to lie on the screen. */
    public float[] place(float pictureAspect, float px, float py) {
        float want = pw / ph;
        if (want < pictureAspect) return new float[]{(0.5f + (px - 0.5f) * pictureAspect / want) * wide, py * tall};
        return new float[]{px * wide, (0.5f + (py - 0.5f) * want / pictureAspect) * tall};
    }
}
