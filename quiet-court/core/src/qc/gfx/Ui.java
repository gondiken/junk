package qc.gfx;

/** Batches flat shapes and text for the interface. Coordinates are in "points", 400 across the screen. */
public final class Ui {
    private static final int STRIDE = 12;
    private static final int[] LAYOUT = {2, 2, 4, 4};
    public float w = 400, h = 860;
    public float alpha = 1;
    /** Offset added to everything drawn, used for sliding and scrolling. */
    public float dx, dy;
    /** While true, shapes and text are lamps: they light up what is just around them. */
    public boolean lit;
    /** Moves everything drawn from now on in this frame; for panels that ease into place. */
    public float slide;
    private float px; // pixels per point
    private float[] v = new float[STRIDE * 6 * 3000];
    private int n;
    private int vbo = -1, tex = -1;
    /** Textures lent by the world: noise and portraits. */
    public int noise, faces;
    private final Font font;
    private float clipTop = -1e9f, clipBottom = 1e9f;

    /** Distance-field glyph atlas with three fonts: text, lettering, bold text. */
    public static final class Font {
        public int size, tw, th;
        public byte[] pixels;
        /** Per font and character: u, v, width, height, offset x, offset y, advance (in atlas pixels). */
        public final float[][][] g = new float[3][256][];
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
        alpha = 1;
        lit = false;
        dx = dy = slide = 0;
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
        v[n++] = x; v[n++] = y + slide; v[n++] = lx; v[n++] = ly;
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
        if (lit) soft(x - 1, y - 1, ww + 2, hh + 2, r + 1, c, a * 0.30f, 6.5f);
        soft(x, y, ww, hh, r, c, a, 0.7f / px);
    }

    public void soft(float x, float y, float ww, float hh, float r, int c, float a, float blur) {
        x += dx; y += dy;
        if (y + hh < clipTop || y > clipBottom) return;
        float e = blur + 0.5f, cx = x + ww / 2, cy = y + hh / 2, hw = ww / 2, hh2 = hh / 2;
        r = Math.min(r, Math.min(hw, hh2));
        quad(cx - hw - e, cy - hh2 - e, cx + hw + e, cy + hh2 + e, -hw - e, -hh2 - e, hw + e, hh2 + e, c, a, hw, hh2, r, blur);
    }

    /** Evening air with lights out of focus, far away. off moves the lights a little. */
    public void surface(float x, float y, float ww, float hh, int c, float off) {
        x += dx; y += dy;
        quad(x, y, x + ww, y + hh, x, y + slide, x + ww, y + hh + slide, c, 1, off, h, flashes ? 1 : 0, -2);
    }

    /** A broad stroke of light, as a lamp swept sideways leaves on a photograph: solid, with streaks at both ends. */
    public void sweep(float x, float y, float ww, float hh, int c, float a) {
        x += dx; y += dy;
        if (y + hh < clipTop || y > clipBottom) return;
        float e = 22;
        quad(x - e, y - e, x + ww + e, y + hh + e, -ww / 2 - e, -hh / 2 - e, ww / 2 + e, hh / 2 + e, c, a, ww / 2, hh / 2, (x * 0.37f + 5.3f) % 7, -4);
    }

    /** One of the small portraits in the picture the world keeps; u and v give its place, size its width there. */
    public void portrait(float x, float y, float ww, float hh, float u, float vv, float uw, float vh, float a) {
        x += dx; y += dy;
        if (y + hh >= clipTop && y <= clipBottom) quad(x, y, x + ww, y + hh, u, vv + vh, u + uw, vv, 0xFFFFFF, a, 0, 0, 0, -3);
    }

    /** Draw a bouncing ball's path in the evening air; only where no words or marks could be confused with it. */
    public boolean flashes;
    /** Seconds, for the slow drift of the lights. */
    public float time;

    public void shadow(float x, float y, float ww, float hh, float r, float a) {
        soft(x, y + 3, ww, hh, r, 0x14323A, a, 9);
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

    /** Outline of a rounded box, drawn as four strokes and four corner arcs would look at this size. */
    public void ring2(float x, float y, float ww, float hh, float r, float stroke, int c) {
        line(x + r, y, x + ww - r, y, stroke, c, 1);
        line(x + r, y + hh, x + ww - r, y + hh, stroke, c, 1);
        line(x, y + r, x, y + hh - r, stroke, c, 1);
        line(x + ww, y + r, x + ww, y + hh - r, stroke, c, 1);
        for (int k = 0; k < 4; k++) {
            float cx = k == 0 || k == 3 ? x + r : x + ww - r, cy = k < 2 ? y + r : y + hh - r;
            double a0 = Math.PI + k * Math.PI / 2;
            for (int i = 0; i < 5; i++) {
                double a = a0 + Math.PI / 2 * i / 5, b = a0 + Math.PI / 2 * (i + 1) / 5;
                line(cx + (float) Math.cos(a) * r, cy + (float) Math.sin(a) * r, cx + (float) Math.cos(b) * r, cy + (float) Math.sin(b) * r, stroke, c, 1);
            }
        }
    }

    /** Straight stroke with round ends. */
    public void line(float ax, float ay, float bx, float by, float width, int c, float a) {
        if (lit) {
            lit = false;
            line(ax, ay, bx, by, width + 5, c, a * 0.13f);
            line(ax, ay, bx, by, width + 2.4f, c, a * 0.22f);
            lit = true;
        }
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
        int f = !bold ? 0 : size >= LETTERING ? 1 : 2;
        for (int i = 0; i < s.length(); i++) {
            float[] q = glyph(s.charAt(i), f);
            t += q[6] * k;
        }
        return t;
    }

    /** Bold text from this size up is set in the lettering. */
    private static final float LETTERING = 17;

    private float[] glyph(char c, int f) {
        float[] q = font.g[f][slot(c)];
        return q != null ? q : font.g[f]['?'];
    }

    /** align: 0 left, 0.5 centre, 1 right. y is the middle of the capital letters. */
    public void text(String s, float x, float y, float size, float align, int c, float a, boolean bold) {
        float k = size / font.size;
        int f = !bold ? 0 : size >= LETTERING ? 1 : 2;
        x += dx - width(s, size, bold) * align;
        y += dy;
        if (y + size < clipTop || y - size > clipBottom) return;
        if (lit && size > 26) letters(s, x, y, k, f, c, a * 0.22f, 0.22f, 0.22f);
        letters(s, x, y, k, f, c, a, Math.min(0.45f, 0.5f / (font.spread * 2 * k * px) + (size > 100 ? 0.004f : 0.02f)), 0);
    }

    /** Sets the letters of one line; grow makes them fatter and edge softer. */
    private void letters(String s, float x, float y, float k, int f, int c, float a, float edge, float grow) {
        float base = y + font.size * k * 0.35f;
        for (int i = 0; i < s.length(); i++) {
            float[] q = glyph(s.charAt(i), f);
            if (q[2] > 0) {
                float x0 = x + q[4] * k, y0 = base + q[5] * k;
                quad(x0, y0, x0 + q[2] * k, y0 + q[3] * k, q[0] / font.tw, q[1] / font.th, (q[0] + q[2]) / font.tw, (q[1] + q[3]) / font.th, c, a, edge, grow, 0, -1);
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
        gl.set4(s.uiTime, time, 0, 1 / px, 0);
        gl.sampler(s.uiNoise, 1);
        gl.bindTexture(1, noise);
        gl.sampler(s.uiFaces, 3);
        gl.bindTexture(3, faces);
        gl.bindTexture(tex);
        gl.bind(vbo, LAYOUT);
        gl.drawTriangles(0, n / STRIDE);
        n = 0;
    }
}
