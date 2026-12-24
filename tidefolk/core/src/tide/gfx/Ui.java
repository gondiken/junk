package tide.gfx;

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

    /** Distance-field glyph atlas with two weights. */
    public static final class Font {
        public int size, tw, th;
        public byte[] pixels;
        /** Per weight and character: u, v, width, height, offset x, offset y, advance (in atlas pixels). */
        public final float[][][] g = new float[3][256 + KANJI.length()][];
        public float spread;

        public Font(byte[] file) {
            try {
                java.io.DataInputStream in = new java.io.DataInputStream(new java.util.zip.InflaterInputStream(new java.io.ByteArrayInputStream(file)));
                size = in.readInt();
                spread = in.readFloat();
                tw = in.readInt();
                th = in.readInt();
                for (int w = 0; w < 3; w++) {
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

    /** The old names of the creatures, written beside their prints, and the seal of the game. */
    public static final String KANJI = "\u87f9\u5c0f\u9b5a\u6d77\u8001\u80c6\u5bbf\u501f\u6708\u6cb3\u8c5a\u9244\u7832\u87ba\u9c3b\u661f\u86f8\u8766\u86c4\u98db\u4e80\u70cf\u8cca\u725b\u99ac\u6d41\u6728\u6606\u5e03\u78ef\u5dfe\u7740\u6c50";

    /** Characters outside Latin-1 are stored in unused slots below 32. */
    public static int slot(char c) {
        switch (c) {
            case '\u2013': return 1;
            case '\u2019': return 2;
            case '\u2026': return 3;
            case '\u201c': return 4;
            case '\u201d': return 5;
            default:
                if (c > 255 && KANJI.indexOf(c) >= 0) return 256 + KANJI.indexOf(c);
                return c < 256 ? c : '?';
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

    private void v(float x, float y, float lx, float ly, int c, float a, float s0, float s1, float s2, float s3) {
        if (n + STRIDE > v.length) v = java.util.Arrays.copyOf(v, v.length * 2);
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

    public static int mix(int a, int b, float t) {
        int o = 0;
        for (int i = 0; i < 24; i += 8) o |= (int) ((a >> i & 255) + ((b >> i & 255) - (a >> i & 255)) * t) << i;
        return o;
    }

    private void brushed(float cx, float cy, float w, float h, float room, int c, float a, float seed, float kind) {
        cx += dx; cy += dy;
        if (cy + h * room < clipTop || cy - h * room > clipBottom) return;
        quad(cx - w - (room - 1) * h, cy - h * room, cx + w + (room - 1) * h, cy + h * room, -w - (room - 1) * h, -h * room, w + (room - 1) * h, h * room, c, a, w, h, seed, kind);
    }

    /** One pull of the brush from a to b. */
    public void dab(float ax, float ay, float bx, float by, float width, int c, float a, float seed, float drawn) {
        ax += dx; bx += dx; ay += dy; by += dy;
        float ex = bx - ax, ey = by - ay, l = (float) Math.sqrt(ex * ex + ey * ey);
        if (l < 0.01f || Math.max(ay, by) + width < clipTop || Math.min(ay, by) - width > clipBottom) return;
        ex /= l; ey /= l;
        float hw = l / 2 + width * 0.35f, hh = width / 2, cx = (ax + bx) / 2, cy = (ay + by) / 2, k = 10 + part(drawn);
        float ux = ex * hw, uy = ey * hw, qx = -ey * hh, qy = ex * hh;
        v(cx - ux - qx, cy - uy - qy, -hw, -hh, c, a, hw, hh, seed, k);
        v(cx + ux - qx, cy + uy - qy, hw, -hh, c, a, hw, hh, seed, k);
        v(cx + ux + qx, cy + uy + qy, hw, hh, c, a, hw, hh, seed, k);
        v(cx - ux - qx, cy - uy - qy, -hw, -hh, c, a, hw, hh, seed, k);
        v(cx + ux + qx, cy + uy + qy, hw, hh, c, a, hw, hh, seed, k);
        v(cx - ux + qx, cy - uy + qy, -hw, hh, c, a, hw, hh, seed, k);
    }

    private static float part(float t) { return Math.max(0, Math.min(0.999f, t)); }

    /** One pull of the brush from left to right. drawn goes from 0 to 1. */
    public void stroke(float x, float y, float ww, float hh, int c, float a, float seed, float drawn) {
        brushed(x + ww / 2, y + hh / 2, ww / 2, hh / 2, 1, c, a, seed, 10 + part(drawn));
    }

    /** A sheet with torn edges and the faint shade under it. */
    public void sheet(float x, float y, float ww, float hh, int c, float a, float lift) {
        if (lift > 0) soft(x + 2, y + lift, ww - 4, hh, 3, 0x120C10, 0.26f * a, 3 + lift * 1.4f);
        brushed(x + ww / 2, y + hh / 2, ww / 2, hh / 2, 1, c, a, 2, 20);
    }

    /** A ring in one turn of the brush. */
    public void enso(float cx, float cy, float r, float stroke, int c, float a, float seed, float drawn) {
        cx += dx; cy += dy;
        if (cy + r < clipTop || cy - r > clipBottom) return;
        float e = r + stroke;
        quad(cx - e, cy - e, cx + e, cy + e, -e, -e, e, e, c, a, r, stroke, seed, 30 + part(drawn));
    }

    /** A stamped seal. */
    public void seal(float cx, float cy, float w, float h, int c, float a, float seed) { brushed(cx, cy, w, h, 1.12f, c, a, seed, 40); }

    /** A drop of ink that has spread. */
    public void blot(float cx, float cy, float r, int c, float a, float seed) { brushed(cx, cy, r, r, 1.45f, c, a, seed, 50); }

    /** Ink over the whole page; amount 1 covers it, 0 leaves it clear. */
    public void flood(int c, float amount, float seed) {
        quad(0, 0, w, h, 0, 0, w, h, c, 1, 1, 1, seed, 60 + part(amount));
    }

    /** Letters under each other, as an inscription beside a print. */
    public void column(String s, float x, float y, float size, int c, float a) {
        for (int i = 0; i < s.length(); i++) brush(s.substring(i, i + 1), x, y + i * size * 1.02f, size, 0.5f, c, a, 0.04f, 0);
    }

    /** Lettering written with the brush. heavy presses it down harder, tight moves the letters together. */
    public void brush(String s, float x, float y, float size, float align, int c, float a, float heavy, float tight) {
        float k = size / font.size, w = 0;
        for (int i = 0; i < s.length(); i++) w += font.g[2][slot(s.charAt(i))][6] * k + (i > 0 ? tight * size : 0);
        x += dx - w * align;
        y += dy;
        if (y + size < clipTop || y - size > clipBottom) return;
        float edge = Math.min(0.45f, 0.5f / (font.spread * 2 * k * px) + 0.02f);
        for (int i = 0; i < s.length(); i++) {
            float[] q = font.g[2][slot(s.charAt(i))];
            if (q[2] > 0) {
                float x0 = x + q[4] * k, y0 = y + size * 0.35f + q[5] * k;
                quad(x0, y0, x0 + q[2] * k, y0 + q[3] * k, q[0] / font.tw, q[1] / font.th, (q[0] + q[2]) / font.tw, (q[1] + q[3]) / font.th, c, a, edge, heavy, 0, -1);
            }
            x += q[6] * k + tight * size;
        }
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
            t += q[6] * k;
        }
        return t;
    }

    private float[] glyph(char c, boolean bold) {
        float[] q = font.g[bold ? 1 : 0][slot(c)];
        return q != null ? q : font.g[bold ? 1 : 0]['?'];
    }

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
                quad(x0, y0, x0 + q[2] * k, y0 + q[3] * k, q[0] / font.tw, q[1] / font.th, (q[0] + q[2]) / font.tw, (q[1] + q[3]) / font.th, c, a, edge, 0, 0, -1);
            }
            x += q[6] * k;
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

    public void flush(Gl gl, Shaders s) {
        if (n == 0) return;
        if (tex < 0) tex = gl.alphaTexture(font.tw, font.th, font.pixels);
        if (vbo < 0) vbo = gl.buffer(v, n, true);
        else gl.update(vbo, v, n);
        gl.use(s.ui);
        gl.depth(false, false);
        gl.cull(false);
        gl.blend(Gl.BLEND_ALPHA);
        gl.set4(s.uiScreen, 2 / w, 2 / h, 0, 0);
        gl.set4(s.uiUnit, 1, 0, 0, 0);
        gl.bindTexture(tex);
        gl.bind(vbo, LAYOUT);
        gl.drawTriangles(0, n / STRIDE);
        n = 0;
    }
}
