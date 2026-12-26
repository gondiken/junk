package wort.gfx;

/** Collects quads and draws them in order. Blending expects premultiplied colours. */
public final class Painter {
    /** Glazes by number: light and deep tone. The last two rows hold everything that can be earned. */
    public static final int BARE = 0, MINE = 1, THEIRS = 2, DARK = 3, POND = 4, STONE = 5, MINE_ALL = 6, BARE_ALL = 14;
    private static final int TABLE = 0, TILE = 1, MOTIF = 2, TEXT = 3, SOFT = 4;
    private static final int[][] SIZES = {{2, 2}, {2, 2, 4, 4}, {2, 2, 4, 4}, {2, 2, 4, 2}, {2, 2, 4}};
    private static final float SHEET_SPAN = 1.25f;

    public final Gl gl;
    private final int[] program = new int[5], view = new int[5], tilt = new int[5];
    private final int tone, glazes, bed, buffer;
    private final int shape, crackle, clay, letters, printed;
    /** The ornate lettering for names, and a plain one, easy to read, for sentences. */
    public final Font font, print;
    private int lettering;
    private final float[] data = new float[1 << 16];
    private int length, kind = -1;
    private Sheet sheet;
    /** The page is always 1080 units wide; h is its height in the same units. */
    public static final float W = 1080;
    private float w, k, ox;
    public float h, time, tiltX, tiltY;
    /** Brightness of everything drawn from now on. */
    private float dim = 1;
    public final float[] glaze = new float[48 * 3];
    private final float[] table = {.2f, .17f, .16f}, mortar = {.75f, .7f, .62f};
    /** A shift applied to everything, for sliding pages. */
    public float dx, dy;
    /** How far the cracks of the winner's tiles have filled with gold. */
    public float gilding;

    public Painter(Gl gl, Assets assets) {
        this.gl = gl;
        program[TABLE] = gl.program(Shaders.TABLE_V, Shaders.TABLE_F, new String[]{"aPos", "aUv"});
        program[TILE] = gl.program(Shaders.TILE_V, Shaders.tile(), new String[]{"aPos", "aUv", "aState", "aFlow"});
        program[MOTIF] = gl.program(Shaders.MOTIF_V, Shaders.MOTIF_F, new String[]{"aPos", "aUv", "aTint", "aMore"});
        program[TEXT] = gl.program(Shaders.TEXT_V, Shaders.TEXT_F, new String[]{"aPos", "aUv", "aTint", "aMore"});
        program[SOFT] = gl.program(Shaders.SOFT_V, Shaders.SOFT_F, new String[]{"aPos", "aUv", "aTint"});
        for (int i = 0; i < 5; i++) {
            view[i] = gl.uniform(program[i], "uView");
            tilt[i] = gl.uniform(program[i], "uTilt");
        }
        tone = gl.uniform(program[TABLE], "uTone");
        glazes = gl.uniform(program[TILE], "uGlaze");
        bed = gl.uniform(program[TILE], "uBed");
        gl.use(program[TABLE]);
        gl.sampler(gl.uniform(program[TABLE], "uClay"), 4);
        gl.use(program[TILE]);
        gl.sampler(gl.uniform(program[TILE], "uShape"), 2);
        gl.sampler(gl.uniform(program[TILE], "uCrackle"), 3);
        gl.use(program[MOTIF]);
        gl.sampler(gl.uniform(program[MOTIF], "uPaint"), 0);
        gl.sampler(gl.uniform(program[MOTIF], "uSlope"), 1);
        gl.use(program[TEXT]);
        gl.sampler(gl.uniform(program[TEXT], "uField"), 5);
        shape = gl.texture(assets.picture("tile.png"), false);
        crackle = gl.texture(assets.picture("crackle.png"), true);
        clay = gl.texture(assets.picture("clay.png"), true);
        Picture field = assets.picture("font.png");
        letters = gl.texture(field, false);
        font = new Font(assets.text("font.txt"), field);
        field = assets.picture("print.png");
        printed = gl.texture(field, false);
        print = new Font(assets.text("print.txt"), field);
        buffer = gl.buffer();
        set(BARE, 0xf3ead6, 0xcdb890);
        set(MINE, 0xc23a22, 0x6d130e);
        set(THEIRS, 0x1f63a8, 0x0b2350);
        set(DARK, 0x4a3b36, 0x201715);
        set(POND, 0x3aa79a, 0x0b4a52);
        set(STONE, 0xb9b0a0, 0x7b7060);
    }

    public void set(int glazeIndex, int light, int deep) {
        flush();
        rgb(light, glaze, glazeIndex * 6);
        rgb(deep, glaze, glazeIndex * 6 + 3);
    }

    private static void rgb(int c, float[] out, int at) {
        out[at] = (c >> 16 & 255) / 255f;
        out[at + 1] = (c >> 8 & 255) / 255f;
        out[at + 2] = (c & 255) / 255f;
    }

    /** Fits the page into a screen of this many pixels; a very wide screen gets margins at the sides. */
    public void size(float wide, float high) {
        w = wide;
        k = Math.min(wide / W, high / 1800);
        ox = (wide - W * k) / 2;
        h = high / k;
    }

    public float pageX(float px) {
        return (px - ox) / k;
    }

    public float pageY(float py) {
        return py / k;
    }

    public void begin(float time) {
        this.time = time;
        dim = 1;
        dx = dy = 0;
        length = 0;
        kind = -1;
        gl.viewport(Math.round(w), Math.round(h * k));
        gl.bind(2, shape);
        gl.bind(3, crackle);
        gl.bind(4, clay);
        gl.bind(5, letters);
        gl.clear(0, 0, 0);
    }

    public void end() {
        flush();
    }

    public void dim(float d) {
        if (d == dim) return;
        flush();
        dim = d;
    }

    /** Limits drawing to a band from y0 to y1; equal values lift the limit. */
    public void band(float y0, float y1) {
        flush();
        gl.band(Math.round((h - y1) * k), Math.round((y1 - y0) * k));
    }

    private void flush() {
        if (length == 0) return;
        int[] sizes = SIZES[kind];
        int stride = 0;
        for (int s : sizes) stride += s;
        gl.use(program[kind]);
        gl.set4(view[kind], w, h * k, time, dim);
        if (tilt[kind] >= 0) gl.set4(tilt[kind], tiltX, tiltY, 0, 0);
        if (kind == TABLE) gl.set4(tone, table[0], table[1], table[2], 1);
        if (kind == TILE) {
            gl.set3v(glazes, 48, glaze);
            gl.set4(bed, mortar[0], mortar[1], mortar[2], gilding);
        }
        if (kind == MOTIF) {
            gl.bind(0, sheet.paint);
            gl.bind(1, sheet.slope);
        }
        if (kind == TEXT) gl.bind(5, lettering);
        gl.stream(buffer, data, length, sizes);
        gl.drawTriangles(length / stride);
        length = 0;
    }

    private void want(int k, Sheet s) {
        if (k != kind || s != sheet || length + 540 > data.length) {
            flush();
            kind = k;
            sheet = s;
        }
    }

    private void put(float x, float y, float u, float v) {
        data[length++] = (x + dx) * k + ox;
        data[length++] = (y + dy) * k;
        data[length++] = u;
        data[length++] = v;
    }

    private void four(float a, float b, float c, float d) {
        data[length++] = a;
        data[length++] = b;
        data[length++] = c;
        data[length++] = d;
    }

    /** Raw clay from one height to another; slide moves its grain along. */
    public void table(int colour, float y0, float y1, float slide) {
        flush();
        want(TABLE, null);
        rgb(colour, table, 0);
        float s = 1 / (W * .62f), a = -ox / k, b = W + ox / k, v0 = (y0 + slide) * s, v1 = (y1 + slide) * s;
        put(a, y0, a * s, v0); put(b, y0, b * s, v0); put(b, y1, b * s, v1);
        put(a, y0, a * s, v0); put(b, y1, b * s, v1); put(a, y1, a * s, v1);
        flush();
    }

    public void mortar(int colour) {
        flush();
        rgb(colour, mortar, 0);
    }

    /** The mortar bed around one tile. */
    public void bed(float x, float y, float size) {
        tileQuad(x, y, size, 0, 0, 0, 1, 0, 0, 0, 0);
    }

    /**
     * A tile. flow runs from 0 to 1 while the glaze changes from one number to another, coming from direction (fx, fy);
     * sunk darkens it, 0 to 1.
     */
    public void tile(float x, float y, float size, int from, int to, float flow, float fx, float fy, int seed, boolean gilded, float sunk, boolean winner) {
        tileQuad(x, y, size, from, to, seed + 1, (gilded ? 2 : 0) + (winner ? 4 : 0), fx, fy, flow, sunk);
    }

    private void tileQuad(float x, float y, float size, int from, int to, int seed, int look, float fx, float fy, float flow, float sunk) {
        want(TILE, null);
        float u = look == 1 ? .82f : SHEET_SPAN / 2, r = size * u;
        for (int i = 0; i < 6; i++) {
            int c = i < 3 ? i : i == 3 ? 0 : i - 2;   // corners 0 1 2, 0 2 3
            float sx = c == 0 || c == 3 ? -1 : 1, sy = c < 2 ? -1 : 1;
            put(x + sx * r, y + sy * r, sx * u, sy * u);
            four(from, to, seed, look);
            four(fx, fy, flow, sunk);
        }
    }

    /** A motif from a sheet: size is the side of its square, shown how much of it has grown. */
    public void motif(Sheet s, int cell, float x, float y, float size, float angle, float shown, float alpha, float shine) {
        motif(s, cell, x, y, size, size, angle, shown, alpha, shine, 1, 1, 1);
    }

    public void motif(Sheet s, int cell, float x, float y, float sizeX, float sizeY, float angle, float shown, float alpha,
            float shine, float r, float g, float b) {
        if (alpha <= 0 || shown <= 0) return;
        want(MOTIF, s);
        float cu = 1f / s.columns, cv = 1f / s.rows;
        float u0 = (cell % s.columns) * cu, v0 = (cell / s.columns) * cv;
        // Half a point inside, so that neighbours on the sheet do not bleed in.
        float iu = cu * .002f, iv = cv * .002f;
        float cs = (float) Math.cos(angle), sn = (float) Math.sin(angle);
        for (int i = 0; i < 6; i++) {
            int c = i < 3 ? i : i == 3 ? 0 : i - 2;
            float sx = c == 0 || c == 3 ? -1 : 1, sy = c < 2 ? -1 : 1;
            float px = sx * sizeX / 2, py = sy * sizeY / 2;
            put(x + px * cs - py * sn, y + px * sn + py * cs, sx < 0 ? u0 + iu : u0 + cu - iu, sy < 0 ? v0 + iv : v0 + cv - iv);
            four(r, g, b, alpha);
            four(shown, cs, sn, shine);
        }
    }

    /** A motif stretched over a box: its corners keep their shape, only the middle grows. */
    public void slab(Sheet s, int cell, float x0, float y0, float x1, float y1, float corner, float alpha) {
        if (alpha <= 0) return;
        want(MOTIF, s);
        float cu = 1f / s.columns, cv = 1f / s.rows, u = (cell % s.columns) * cu, v = (cell / s.columns) * cv;
        float[] xs = {x0, x0 + corner, x1 - corner, x1}, ys = {y0, y0 + corner, y1 - corner, y1}, at = {.012f, .24f, .76f, .988f};
        for (int r = 0; r < 3; r++) for (int c = 0; c < 3; c++) for (int i = 0; i < 6; i++) {
            int k = i < 3 ? i : i == 3 ? 0 : i - 2, a = c + (k == 0 || k == 3 ? 0 : 1), b = r + (k < 2 ? 0 : 1);
            put(xs[a], ys[b], u + at[a] * cu, v + at[b] * cv);
            four(1, 1, 1, alpha);
            four(1, 1, 0, .25f);
        }
    }

    public float text(String s, float x, float y, float size, float align, int colour, float alpha) {
        return text(s, x, y, size, align, colour, alpha, 1);
    }

    /** Writes a line with its base at y; align 0 left, .5 middle, 1 right. Returns its width. */
    public float text(String s, float x, float y, float size, float align, int colour, float alpha, float relief) {
        return write(font, letters, s, x, y, size, align, colour, alpha, relief);
    }

    /** Writes a line in the plain lettering. */
    public float print(String s, float x, float y, float size, float align, int colour, float alpha) {
        return write(print, printed, s, x, y, size, align, colour, alpha, 0);
    }

    private float write(Font font, int picture, String s, float x, float y, float size, float align, int colour, float alpha, float relief) {
        float width = font.width(s) * size;
        x -= width * align;
        if (kind == TEXT && lettering != picture) flush();
        lettering = picture;
        want(TEXT, null);
        float r = (colour >> 16 & 255) / 255f, g = (colour >> 8 & 255) / 255f, b = (colour & 255) / 255f;
        float sharp = size * k / 60 * 18;
        for (int i = 0; i < s.length(); i++) {
            float[] q = font.get(s.charAt(i));
            if (q == null) {
                x += font.space * size;
                continue;
            }
            if (length + 120 > data.length) want(TEXT, null);
            float x0 = x + q[4] * size, y0 = y + q[5] * size, x1 = x0 + q[2] / 60 * size, y1 = y0 + q[3] / 60 * size;
            float u0 = q[0] / font.w, v0 = q[1] / font.h, u1 = (q[0] + q[2]) / font.w, v1 = (q[1] + q[3]) / font.h;
            for (int k = 0; k < 6; k++) {
                int c = k < 3 ? k : k == 3 ? 0 : k - 2;
                boolean l = c == 0 || c == 3, t = c < 2;
                put(l ? x0 : x1, t ? y0 : y1, l ? u0 : u1, t ? v0 : v1);
                four(r, g, b, alpha);
                data[length++] = sharp;
                data[length++] = relief;
            }
            x += q[6] * size;
        }
        return width;
    }

    /** A soft round patch of light or shade. */
    public void soft(float x, float y, float rx, float ry, int colour, float alpha) {
        want(SOFT, null);
        float r = (colour >> 16 & 255) / 255f, g = (colour >> 8 & 255) / 255f, b = (colour & 255) / 255f;
        for (int i = 0; i < 6; i++) {
            int c = i < 3 ? i : i == 3 ? 0 : i - 2;
            float sx = c == 0 || c == 3 ? -1 : 1, sy = c < 2 ? -1 : 1;
            put(x + sx * rx, y + sy * ry, sx, sy);
            four(r, g, b, alpha);
        }
    }
}
