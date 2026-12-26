package gh.gfx;

/** Batches flat shapes and text for the interface. Coordinates are in "points", 400 across the screen. */
public final class Ui {
    private static final int STRIDE = 12;
    private static final int[] LAYOUT = {2, 2, 4, 4};
    public float w = 400, h = 860;
    public float alpha = 1;
    /** Offset added to everything drawn, used for sliding and scrolling. */
    public float dx, dy;
    private float px; // pixels per point
    private float[] v = new float[STRIDE * 6 * 3000];
    private int n;
    private int vbo = -1, tex = -1;
    private final Font font;
    private float clipTop = -1e9f, clipBottom = 1e9f;

    /** Distance-field glyph atlas in four faces: plain, bold, numbers, and clear print for the coach's words. */
    public static final class Font {
        public int size, tw, th;
        public byte[] pixels;
        /** Per weight and character: u, v, width, height, offset x, offset y, advance (in atlas pixels). */
        public final float[][][] g = new float[4][256][];
        public float spread;

        public Font(byte[] file) {
            try {
                java.io.DataInputStream in = new java.io.DataInputStream(new java.util.zip.InflaterInputStream(new java.io.ByteArrayInputStream(file)));
                size = in.readInt();
                spread = in.readFloat();
                tw = in.readInt();
                th = in.readInt();
                for (int w = 0; w < 4; w++) {
                    int c = in.readInt();
                    for (int i = 0; i < c; i++) {
                        int ch = in.readInt();
                        float[] q = new float[7];
                        for (int k = 0; k < 7; k++) q[k] = in.readFloat();
                        g[w][ch] = q;
                    }
                }
                pixels = new byte[tw * th];
                in.readFully(pixels);
            } catch (java.io.IOException e) {
                throw new RuntimeException(e);
            }
        }
    }

    /** Characters outside Latin-1 are stored in unused slots below 32. */
    public static int slot(char c) {
        switch (c) {
            case '\u2013': return 1;
            case '\u2019': return 2;
            case '\u2026': return 3;
            default: return c < 256 ? c : '?';
        }
    }

    public Ui(Font f) {
        font = f;
    }

    public void lost() {
        vbo = tex = -1;
    }

    public void begin(int pw, int ph) {
        px = pw / 400f;
        w = 400;
        h = ph / px;
        n = 0;
        begin0();
        alpha = 1;
        dx = dy = 0;
        noClip();
    }

    public float scale() {
        return px;
    }

    /** Skips whole items outside the band; enough for scrolling lists. */
    public void clip(float top, float bottom) {
        clipTop = top;
        clipBottom = bottom;
    }

    public void noClip() {
        clipTop = -1e9f;
        clipBottom = 1e9f;
    }

    private float sc = 1, ss, sx, sy;

    /** Turns what follows about a point; 0 ends it. */
    public void spin(float t, float x, float y) { sc = (float) Math.cos(t); ss = (float) Math.sin(t); sx = x + dx; sy = y + dy; }

    private void v(float x, float y, float lx, float ly, int c, float a, float s0, float s1, float s2, float s3) {
        if (n + STRIDE > v.length) v = java.util.Arrays.copyOf(v, v.length * 2);
        if (ss != 0) { float a0 = x - sx, b0 = y - sy; x = sx + a0 * sc - b0 * ss; y = sy + a0 * ss + b0 * sc; }
        v[n++] = x; v[n++] = y; v[n++] = lx; v[n++] = ly;
        v[n++] = (c >> 16 & 255) / 255f; v[n++] = (c >> 8 & 255) / 255f; v[n++] = (c & 255) / 255f; v[n++] = a * alpha;
        v[n++] = s0; v[n++] = s1; v[n++] = s2; v[n++] = s3;
    }

    private void quad(float x0, float y0, float x1, float y1, float u0, float v0, float u1, float v1, int c, float a, float s0, float s1, float s2, float s3) {
        v(x0, y0, u0, v0, c, a, s0, s1, s2, s3);
        v(x1, y0, u1, v0, c, a, s0, s1, s2, s3);
        v(x1, y1, u1, v1, c, a, s0, s1, s2, s3);
        v(x0, y0, u0, v0, c, a, s0, s1, s2, s3);
        v(x1, y1, u1, v1, c, a, s0, s1, s2, s3);
        v(x0, y1, u0, v1, c, a, s0, s1, s2, s3);
    }

    public void rect(float x, float y, float ww, float hh, float r, int c, float a) {
        soft(x, y, ww, hh, r, c, a, 0.7f / px);
    }

    public void soft(float x, float y, float ww, float hh, float r, int c, float a, float blur) {
        x += dx; y += dy;
        if (y + hh < clipTop || y > clipBottom) return;
        float e = blur + 0.5f, cx = x + ww / 2, cy = y + hh / 2, hw = ww / 2, hh2 = hh / 2;
        r = Math.min(r, Math.min(hw, hh2));
        quad(cx - hw - e, cy - hh2 - e, cx + hw + e, cy + hh2 + e, -hw - e, -hh2 - e, hw + e, hh2 + e, c, a, hw, hh2, r, blur);
    }

    public void circle(float cx, float cy, float r, int c, float a) {
        rect(cx - r, cy - r, 2 * r, 2 * r, r, c, a);
    }

    public void ring(float cx, float cy, float r, float stroke, int c, float a) {
        cx += dx; cy += dy;
        if (cy + r < clipTop || cy - r > clipBottom) return;
        float e = 0.7f / px + 0.5f;
        quad(cx - r - e, cy - r - e, cx + r + e, cy + r + e, -r - e, -r - e, r + e, r + e, c, a, -r, stroke, r, 0.7f / px);
    }

    /** Flat triangle and convex shape. */
    public void tri(float ax, float ay, float bx, float by, float cx, float cy, int c, float a) {
        if (Math.max(ay, Math.max(by, cy)) + dy < clipTop || Math.min(ay, Math.min(by, cy)) + dy > clipBottom) return;
        v(ax + dx, ay + dy, 0, 0, c, a, 50, 50, 0, 1);
        v(bx + dx, by + dy, 0, 0, c, a, 50, 50, 0, 1);
        v(cx + dx, cy + dy, 0, 0, c, a, 50, 50, 0, 1);
    }

    public void poly(int c, float a, float... p) {
        for (int i = 2; i + 3 < p.length; i += 2) tri(p[0], p[1], p[i], p[i + 1], p[i + 2], p[i + 3], c, a);
    }

    /** Straight stroke with round ends. */
    public void line(float ax, float ay, float bx, float by, float width, int c, float a) {
        ax += dx; bx += dx; ay += dy; by += dy;
        float ex = bx - ax, ey = by - ay, l = (float) Math.sqrt(ex * ex + ey * ey);
        if (l < 0.01f || Math.max(ay, by) < clipTop || Math.min(ay, by) > clipBottom) return;
        ex /= l; ey /= l;
        float hw = l / 2 + width / 2, hh = width / 2, e = 1, cx = (ax + bx) / 2, cy = (ay + by) / 2, s = 0.7f / px;
        float ux = ex * (hw + e), uy = ey * (hw + e), qx = -ey * (hh + e), qy = ex * (hh + e);
        v(cx - ux - qx, cy - uy - qy, -hw - e, -hh - e, c, a, hw, hh, hh, s);
        v(cx + ux - qx, cy + uy - qy, hw + e, -hh - e, c, a, hw, hh, hh, s);
        v(cx + ux + qx, cy + uy + qy, hw + e, hh + e, c, a, hw, hh, hh, s);
        v(cx - ux - qx, cy - uy - qy, -hw - e, -hh - e, c, a, hw, hh, hh, s);
        v(cx + ux + qx, cy + uy + qy, hw + e, hh + e, c, a, hw, hh, hh, s);
        v(cx - ux + qx, cy - uy + qy, -hw - e, hh + e, c, a, hw, hh, hh, s);
    }

    public float width(String s, float size, boolean bold) {
        float k = size / font.size, t = 0;
        for (int i = 0; i < s.length(); i++) {
            float[] q = glyph(s.charAt(i), bold);
            t += q[6] * k + track;
        }
        return t - track;
    }

    private float[] glyph(char c, boolean bold) {
        int f = print ? 3 : bold ? 1 : italic ? 2 : 0;
        float[] q = font.g[f][slot(c)];
        return q != null ? q : font.g[f]['?'];
    }

    /** Plain text turns to the sloping face while this is set. */
    public boolean italic;
    /** All text turns to clear print while this is set. */
    public boolean print;
    /** Swells the letters for outlines and shadows, as a share of the field around them. */
    public float weightUp;
    /** Extra room between letters, in points. */
    public float track;

    /** align: 0 left, 0.5 centre, 1 right. y is the middle of the capital letters. */
    public void text(String s, float x, float y, float size, float align, int c, float a, boolean bold) {
        float k = size / font.size;
        x += dx - width(s, size, bold) * align;
        y += dy;
        if (y + size < clipTop || y - size > clipBottom) return;
        float base = y + size * 0.35f;
        float edge = Math.min(0.45f, 0.5f / (font.spread * 2 * k * px) + 0.02f);
        for (int i = 0; i < s.length(); i++) {
            float[] q = glyph(s.charAt(i), bold);
            if (q[2] > 0) {
                float x0 = x + q[4] * k, y0 = base + q[5] * k;
                quad(x0, y0, x0 + q[2] * k, y0 + q[3] * k, q[0] / font.tw, q[1] / font.th, (q[0] + q[2]) / font.tw, (q[1] + q[3]) / font.th, c, a, edge, Math.max(0, weightUp), 0, -1);
            }
            x += q[6] * k + track;
        }
    }

    /** Text broken into lines of at most maxW; returns the height used. */
    public float wrap(String s, float x, float y, float size, float align, float maxW, int c, float a, boolean bold) {
        float yy = y, lh = size * 1.38f;
        String line = "";
        for (String word : s.split(" ")) {
            String t = line.isEmpty() ? word : line + " " + word;
            if (width(t, size, bold) > maxW && !line.isEmpty()) {
                text(line, x, yy, size, align, c, a, bold);
                yy += lh;
                line = word;
            } else line = t;
        }
        text(line, x, yy, size, align, c, a, bold);
        return yy - y + lh;
    }

    /** A thin frame. */
    public void rule(float x, float y, float ww, float hh, float width, int c, float a) {
        rect(x, y, ww, width, 0, c, a); rect(x, y + hh - width, ww, width, 0, c, a); rect(x, y, width, hh, 0, c, a); rect(x + ww - width, y, width, hh, 0, c, a);
    }

    /** Room to keep clear at the top and bottom of the screen, in points. */
    public float top, bottom;

    /** Where the texture changes: first float, texture. */
    private int[] at = new int[128];
    private int marks;

    private void on(int texture) {
        if (marks > 0 && at[marks * 2 - 1] == texture) return;
        if (marks * 2 + 2 > at.length) at = java.util.Arrays.copyOf(at, at.length * 2);
        at[marks * 2] = n; at[marks * 2 + 1] = texture;
        marks++;
    }

    /** A piece of a picture sheet; u, v, uw, vh are shares of the sheet; lit 0 is a dark window, 1 one with the sun behind it. */
    public void picture(int sheet, float x, float y, float ww, float hh, float u, float vv, float uw, float vh, int c, float a, float lit) {
        x += dx; y += dy;
        if (y + hh < clipTop || y > clipBottom) return;
        on(sheet);
        quad(x, y, x + ww, y + hh, u, vv, u + uw, vv + vh, c, a, lit, 0, 0, 1009);
        on(0);
    }

    /** The top of a stone. */
    public void gem(int sheet, float cx, float cy, float r, World.Cut c, float turn, float a) {
        cx += dx; cy += dy;
        if (cy + r < clipTop || cy - r > clipBottom) return;
        on(sheet);
        int col = c.pattern % 4, row = c.pattern / 4, m = 28;
        float s0 = (c.second >> 16 & 255) / 255f, s1 = (c.second >> 8 & 255) / 255f, s2 = (c.second & 255) / 255f;
        for (int i = 0; i < m; i++) {
            double p = i * 2 * Math.PI / m, q = (i + 1) * 2 * Math.PI / m;
            tip(cx, cy, r, 0, 0, col, row, turn, c.main, a, s0, s1, s2);
            tip(cx, cy, r, (float) Math.cos(p), (float) Math.sin(p), col, row, turn, c.main, a, s0, s1, s2);
            tip(cx, cy, r, (float) Math.cos(q), (float) Math.sin(q), col, row, turn, c.main, a, s0, s1, s2);
        }
        on(0);
    }

    private void tip(float cx, float cy, float r, float x, float y, int col, int row, float turn, int c, float a, float s0, float s1, float s2) {
        float cs = (float) Math.cos(turn), sn = (float) Math.sin(turn);
        v(cx + x * r, cy + y * r, (col + 0.5f + (x * cs - y * sn) * 0.485f) / 4, (row + 0.5f + (x * sn + y * cs) * 0.485f) / 3, c, a, s0, s1, s2, 1010);
    }

    /** Leaded panes: 20 round, 21 with a pointed arch, 22 straight. (x, y) is the middle; lit from 0 to 1. */
    public void pane(int kind, float cx, float cy, float hw, float hh, int c, float lit, float a) {
        cx += dx; cy += dy;
        if (cy + hh < clipTop || cy - hh > clipBottom) return;
        quad(cx - hw - 1, cy - hh - 1, cx + hw + 1, cy + hh + 1, -hw - 1, -hh - 1, hw + 1, hh + 1, c, a, hw, hh, lit, 1000 + kind);
    }

    /** A strip of lead between two points. */
    public void lead(float ax, float ay, float bx, float by, float w) {
        line(ax, ay, bx, by, w, 0x1E222B, 1);
        line(ax - 0.3f, ay - 0.3f, bx - 0.3f, by - 0.3f, w * 0.35f, 0x7C8596, 0.8f);
    }

    public void flush(Gl gl, Shaders s, int noise) {
        if (n == 0) return;
        if (tex < 0) tex = gl.alphaTexture(font.tw, font.th, font.pixels);
        if (vbo < 0) vbo = gl.buffer(v, n, true);
        else gl.update(vbo, v, n);
        gl.use(s.ui.id);
        gl.depth(false, false);
        gl.cull(false);
        gl.blend(Gl.BLEND_ALPHA);
        gl.set4(s.ui.u("uScr"), 2 / w, 2 / h, 0, 0);
        gl.sampler(s.ui.u("uTex"), 0);
        gl.sampler(s.ui.u("uNoise"), 2);
        gl.bindTexture(2, noise);
        gl.bind(vbo, LAYOUT);
        for (int i = 0; i < marks; i++) {
            int from = at[i * 2], to = i + 1 < marks ? at[i * 2 + 2] : n;
            if (to <= from) continue;
            gl.bindTexture(0, at[i * 2 + 1] == 0 ? tex : at[i * 2 + 1]);
            gl.drawTriangles(from / STRIDE, (to - from) / STRIDE);
        }
        n = 0;
        begin0();
    }

    private void begin0() { marks = 0; at[0] = 0; at[1] = 0; marks = 1; }
}
