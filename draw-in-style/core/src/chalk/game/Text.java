package chalk.game;

import chalk.gfx.*;

/** Lettering in chalk. Sizes and places are in units of the present view. */
public final class Text {
    private final Chalk ch; private int tex = -1, blank = -1; private final Pic pic; private final float[][] g = new float[400][]; private final float size, asc, space; private final float[] d = new float[300 * 48]; private int n;
    public Text(Chalk c, Files f) { ch = c; pic = f.picture("letters.png"); String[] r = new String(f.file("letters.txt"), java.nio.charset.Charset.forName("UTF-8")).split("\n"); String[] h = r[0].split(" "); size = Float.parseFloat(h[0]); asc = Float.parseFloat(h[1]); space = Float.parseFloat(h[2]); for (int i = 1; i < r.length; i++) { String[] q = r[i].trim().split(" "); int k = Integer.parseInt(q[0]); if (k == 0x2019) k = 1; if (k == 0x2026) k = 2; if (k >= g.length) continue; float[] m = new float[7]; for (int j = 0; j < 7; j++) m[j] = Float.parseFloat(q[j + 1]); g[k] = m; } tex = c.gl.texture(pic.w, pic.h, pic.rgba, false); blank = c.gl.texture(1, 1, new byte[]{0, 0, 0, 0}, false); }
    public int blank() { return blank; }
    private float[] of(char c) { int k = c == '’' || c == '\'' ? 1 : c == '…' ? 2 : c; return k < g.length ? g[k] : null; }
    public float wide(String s, float h) { float w = 0; for (int i = 0; i < s.length(); i++) { float[] q = of(s.charAt(i)); w += q == null ? space : q[6]; } return w * h / size; }
    public void put(String s, float x, float y, float h, int rgb, float a, int align) { put(s, x, y, h, rgb, a, align, 0); }
    /** align: -1 from x on, 0 centred, 1 ends at x. y is the line the letters stand on; h their full size. wave lifts every other letter a little. */
    public void put(String s, float x, float y, float h, int rgb, float a, int align, float wave) {
        float k = h / size, w = wide(s, h); if (align == 0) x -= w / 2; if (align > 0) x -= w; float r = (rgb >> 16 & 255) / 255f, gr = (rgb >> 8 & 255) / 255f, b = (rgb & 255) / 255f;
        for (int i = 0; i < s.length(); i++) { float[] q = of(s.charAt(i)); if (q == null) { x += space * k; continue; } float up = wave * (float) Math.sin(i * 1.9f), p = 1, x0 = x + (q[4] - p) * k, y1 = y + (asc - q[5] + p) * k + up, x1 = x0 + (q[2] + 2 * p) * k, y0 = y1 - (q[3] + 2 * p) * k, u0 = (q[0] - p) / pic.w, v0 = (q[1] - p) / pic.h, u1 = (q[0] + q[2] + p) / pic.w, v1 = (q[1] + q[3] + p) / pic.h; int o = n * 48; float[] X = {x0, x1, x1, x0}, Y = {y0, y0, y1, y1}, U = {u0, u1, u1, u0}, V = {v1, v1, v0, v0}; for (int c = 0; c < 4; c++) { d[o] = X[c]; d[o + 1] = Y[c]; d[o + 2] = U[c]; d[o + 3] = V[c]; d[o + 4] = d[o + 5] = .5f; d[o + 6] = 0; d[o + 7] = 1; d[o + 8] = r; d[o + 9] = gr; d[o + 10] = b; d[o + 11] = a; o += 12; } n++; x += q[6] * k; if (n == 300) flush(); } }
    public void flush() { ch.cuts(d, n, tex, blank, 1); n = 0; }
}
