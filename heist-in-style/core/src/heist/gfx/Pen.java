package heist.gfx;

import java.util.Arrays;

/** A felt pen on the film: strokes, letters and soft light, all in screen pixels, drawn in one go. */
public final class Pen {
    public static final int RED = 0xE2181E, INK = 0x16234F, PALE = 0xEAF3F1, SUN = 0xF6C22A, GREEN = 0x1E8E4A;
    private static final String VS = "#version 300 es\nin vec2 p;in vec2 u;in vec4 c;uniform vec4 size;out vec2 v;out vec4 k;void main(){v=u;k=c;gl_Position=vec4(p.x*size.x-1.,1.-p.y*size.y,0.,1.);}";
    private static final String FS = "#version 300 es\nprecision mediump float;in vec2 v;in vec4 k;uniform sampler2D t;out vec4 o;void main(){float a=texture(t,v).r*k.a;o=vec4(k.rgb*a,a);}";
    private final Gl gl; private final int prog, uSize, uTex, tex; private int buf = -1; private float[] v = new float[8 * 6 * 2048]; private int n; private float w = 1, h = 1;
    private final int[] at = new int[256]; private final float[] g; private final float tw, th, penY, penH; private float r, gr, b, a = 1; private final int[] extra = new int[64]; private int extras;

    public Pen(Gl gl, Files f) {
        this.gl = gl; prog = gl.program(VS, FS, new String[]{"p", "u", "c"}); uSize = gl.uniform(prog, "size"); uTex = gl.uniform(prog, "t"); byte[] d = f.file("letters.bin"); tw = u(d, 0); th = u(d, 2); int m = u(d, 4); penY = u(d, 6); penH = u(d, 8); g = new float[m * 8]; Arrays.fill(at, -1);
        for (int i = 0; i < m; i++) { int o = 10 + i * 16, c = u(d, o); if (c < 256) at[c] = i; else { extra[extras++] = c; extra[extras++] = i; } for (int k = 0; k < 4; k++) g[i * 8 + k] = u(d, o + 2 + k * 2); g[i * 8 + 4] = (short) u(d, o + 10); g[i * 8 + 5] = (short) u(d, o + 12); g[i * 8 + 6] = u(d, o + 14) / 64f; }
        byte[] px = new byte[(int) (tw * th)]; java.util.zip.Inflater z = new java.util.zip.Inflater(); z.setInput(d, 10 + m * 16, d.length - 10 - m * 16); try { int q = 0; while (q < px.length) { int e = z.inflate(px, q, px.length - q); if (e <= 0) break; q += e; } } catch (java.util.zip.DataFormatException e) { throw new IllegalStateException(e); } z.end();
        tex = gl.texture((int) tw, (int) th, 1, px, true);
    }
    private static int u(byte[] d, int o) { return (d[o] & 255) << 8 | d[o + 1] & 255; }
    public void size(int w, int h) { this.w = w; this.h = h; }
    public Pen ink(int rgb, float alpha) { r = (rgb >> 16 & 255) / 255f; gr = (rgb >> 8 & 255) / 255f; b = (rgb & 255) / 255f; a = Math.max(0, Math.min(1, alpha)); return this; }

    private void corner(float x, float y, float s, float t) { if (n + 8 > v.length) v = Arrays.copyOf(v, v.length * 2); v[n] = x; v[n + 1] = y; v[n + 2] = s / tw; v[n + 3] = t / th; v[n + 4] = r; v[n + 5] = gr; v[n + 6] = b; v[n + 7] = a; n += 8; }
    private void four(float x0, float y0, float x1, float y1, float x2, float y2, float x3, float y3, float s0, float t0, float s1, float t1) { corner(x0, y0, s0, t0); corner(x1, y1, s1, t0); corner(x2, y2, s1, t1); corner(x0, y0, s0, t0); corner(x2, y2, s1, t1); corner(x3, y3, s0, t1); }

    /** A plain filled shape, for light and paper. */
    public Pen quad(float x0, float y0, float x1, float y1, float x2, float y2, float x3, float y3) { float s = 296, t = penY - 24; four(x0, y0, x1, y1, x2, y2, x3, y3, s, t, s, t); return this; }
    /** The same, fading from one end (first and last corner) to the other. */
    public Pen fade(float x0, float y0, float x1, float y1, float x2, float y2, float x3, float y3, float a0, float a1) { float s = 296, t = penY - 24; a = a0; corner(x0, y0, s, t); a = a1; corner(x1, y1, s, t); corner(x2, y2, s, t); a = a0; corner(x0, y0, s, t); a = a1; corner(x2, y2, s, t); a = a0; corner(x3, y3, s, t); return this; }
    public Pen box(float x, float y, float w, float h) { return quad(x, y, x + w, y, x + w, y + h, x, y + h); }
    public Pen spot(float x, float y, float r) { four(x - r, y - r, x + r, y - r, x + r, y + r, x - r, y + r, 8, penY - 136, 136, penY - 8); return this; }
    public Pen dot(float x, float y, float r) { four(x - r, y - r, x + r, y - r, x + r, y + r, x - r, y + r, 144, penY - 136, 272, penY - 8); return this; }

    /** A pulled line through points x, y, x, y...; wob is how much the hand shakes, in pixels. */
    public Pen line(float width, float wob, float... p) { return line(p, p.length / 2, width, wob, 0); }
    public Pen line(float[] p, int m, float width, float wob, double seed) {
        if (m < 2) return this; float s = (float) (V.hash(seed + 3) * tw), ax = 0, ay = 0, bx = 0, by = 0, ps = 0, len = 0; width *= 1.25f;
        for (int i = 0; i < m; i++) {
            int q = Math.max(0, i - 1), e = Math.min(m - 1, i + 1); float dx = p[e * 2] - p[q * 2], dy = p[e * 2 + 1] - p[q * 2 + 1], l = Math.max(1e-3f, V.hyp(dx, dy)); dx /= l; dy /= l; float x = p[i * 2], y = p[i * 2 + 1];
            if (i > 0) len += V.hyp(x - p[i * 2 - 2], y - p[i * 2 - 1]); if (wob > 0) { x += wob * V.sin(len * .021 / wob * 2 + seed * 7); y += wob * V.sin(len * .017 / wob * 2 + seed * 3 + 1); }
            float hw = width / 2 * (.92f + .12f * V.sin(len * .02 + seed)), cx = x - dy * hw, cy = y + dx * hw, fx = x + dy * hw, fy = y - dx * hw, t = s + len / width * penH;
            if (i == 0) { ax = cx - dx * hw * .5f; ay = cy - dy * hw * .5f; bx = fx - dx * hw * .5f; by = fy - dy * hw * .5f; ps = t; cap(x, y, hw); continue; }
            float over = (float) Math.floor(ps / tw) * tw, s0 = ps - over, s1 = t - over; if (s1 > tw) { s0 = 0; s1 = Math.min(tw, t - ps); }
            four(bx, by, fx, fy, cx, cy, ax, ay, s0, penY + 1, s1, penY + penH - 1); ax = cx; ay = cy; bx = fx; by = fy; ps = t; if (i == m - 1) cap(x, y, hw);
        }
        return this;
    }
    private void cap(float x, float y, float hw) { if (a > .9f) dot(x, y, hw * .8f); }
    /** A ring drawn by hand that does not quite close; share: how much of it is drawn yet. */
    public Pen ring(float x, float y, float rx, float ry, float width, float share, double seed) {
        int m = Math.max(2, (int) (34 * share)); float[] p = new float[m * 2]; for (int i = 0; i < m; i++) { float t = -.6f + 6.8f * i / 33f, q = 1 + .05f * i / 33f; p[i * 2] = x + rx * q * V.cos(t); p[i * 2 + 1] = y + ry * q * V.sin(t); } return line(p, m, width, width * .25f, seed);
    }
    /** An arrow's head at the end of a line that came from (fx, fy). */
    public Pen head(float fx, float fy, float x, float y, float size, float width) { float dx = x - fx, dy = y - fy, l = Math.max(1e-3f, V.hyp(dx, dy)); dx /= l; dy /= l; return line(width, 0, x - dx * size - dy * size * .7f, y - dy * size + dx * size * .7f, x, y, x - dx * size + dy * size * .7f, y - dy * size - dx * size * .7f); }

    private int glyph(char c) { if (c < 256) return at[c]; for (int i = 0; i < extras; i += 2) if (extra[i] == c) return extra[i + 1]; return -1; }
    public float wide(String s, float size) { float x = 0; for (int i = 0; i < s.length(); i++) { int q = glyph(s.charAt(i)); x += q < 0 ? size * .26f : g[q * 8 + 6] * size / 64; } return x; }
    /** Letters by hand: align 0 from the left, .5 in the middle, 1 to the right; y is the middle of small letters; tilt in radians. */
    public Pen text(String s, float x, float y, float size, float align, float tilt) {
        float k = size / 64, c = V.cos(tilt), q = V.sin(tilt), px = -wide(s, size) * align, base = -size * .62f;
        for (int i = 0; i < s.length(); i++) {
            int o = glyph(s.charAt(i)); if (o < 0) { px += size * .26f; continue; } o *= 8; float l = px + g[o + 4] * k, t = base + g[o + 5] * k, r = l + g[o + 2] * k, m = t + g[o + 3] * k;
            four(x + l * c + t * q, y - l * q + t * c, x + r * c + t * q, y - r * q + t * c, x + r * c + m * q, y - r * q + m * c, x + l * c + m * q, y - l * q + m * c, g[o], g[o + 1], g[o] + g[o + 2], g[o + 1] + g[o + 3]); px += g[o + 6] * k;
        }
        return this;
    }
    public Pen text(String s, float x, float y, float size, float align) { return text(s, x, y, size, align, 0); }
    /** Several lines, broken where they get too wide; returns the height used. */
    public float lines(String s, float x, float y, float size, float width, float align) {
        float y0 = y; for (String part : s.split("\n")) { StringBuilder l = new StringBuilder(); for (String word : part.split(" ")) { if (l.length() > 0 && wide(l + " " + word, size) > width) { text(l.toString(), x, y, size, align); y += size * 1.12f; l.setLength(0); } if (l.length() > 0) l.append(' '); l.append(word); } text(l.toString(), x, y, size, align); y += size * 1.12f; } return y - y0;
    }

    public void flush() {
        if (n == 0) return; if (buf < 0) buf = gl.buffer(v, n, true); else gl.update(buf, v, n); gl.blend(Gl.OVER); gl.use(prog); gl.set4(uSize, 2 / w, 2 / h, 0, 0); gl.bindTexture(0, tex); gl.sampler(uTex, 0); gl.bind(buf, new int[]{2, 2, 4}); gl.triangles(0, n / 8); n = 0;
    }
}
