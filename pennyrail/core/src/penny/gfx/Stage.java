package penny.gfx;

/** Light, camera and the list of parts to draw. Everything is gathered first, then drawn for the shadows and for the eye. */
public final class Stage {
    public static final int PARTS = 0, BOARD = 1, BED = 2, TABLE = 3, TITLE = 4, WORDS = 6;
    private static final int SHADOW = 1024;
    public final Assets assets;
    public final Gl g;
    private final int tin, depth, spot;
    private final int[] at = new int[16], dat = new int[5], sat = new int[4];
    private final int[] ink = new int[7], press = new int[7];
    private int room;
    private final int[] shade;
    public int w, h;
    public final M4 view = new M4(), sun = new M4();
    private final M4 ui = new M4(), tmp = new M4();
    public float eyeX, eyeY, eyeZ, leanX, leanY;
    /** Laid over everything in the world: colour and strength. */
    public final float[] fade = {0, 0, 0, 0};
    private static final float[] LAMP = {-.52f, .81f, .27f};

    public Stage(Gl g, Assets a) {
        this.g = g;
        assets = a;
        tin = g.program(Shaders.TIN_V, Shaders.TIN_F, Shaders.ATTRIBUTES);
        String[] n = {"uView", "uModel", "uSun", "tInk", "tPress", "tRoom", "tShade", "uEye", "uTint", "uLamp", "uLook", "uLean", "uFade", "uSoft"};
        for (int i = 0; i < n.length; i++) at[i] = g.uniform(tin, n[i]);
        depth = g.program(Shaders.DEPTH_V, Shaders.DEPTH_F, Shaders.ATTRIBUTES);
        n = new String[] {"uSun", "uModel", "tInk", "uLook"};
        for (int i = 0; i < n.length; i++) dat[i] = g.uniform(depth, n[i]);
        spot = g.program(Shaders.SPOT_V, Shaders.SPOT_F, Shaders.ATTRIBUTES);
        n = new String[] {"uView", "uModel", "uTone", "uShape"};
        for (int i = 0; i < n.length; i++) sat[i] = g.uniform(spot, n[i]);
        ink[PARTS] = g.texture(a.picture("parts.jpg").with(a.picture("parts_mask.jpg"), 0), false);
        // Cut-outs use the other mask, so the same print is loaded once more with its outline.
        ink[5] = g.texture(cut(a.picture("parts.jpg").with(a.picture("parts_mask.jpg"), 1), 0, 1824, 768, 224), false);
        press[PARTS] = g.texture(a.picture("parts_press.jpg"), false);
        ink[BED] = g.texture(solid(a.picture("bed.jpg")), true);
        press[BED] = g.texture(a.picture("bed_press.jpg"), true);
        ink[TABLE] = g.texture(solid(a.picture("table.jpg")), true);
        press[TABLE] = g.texture(a.picture("table_press.jpg"), true);
        ink[TITLE] = g.texture(a.picture("title.jpg").with(a.picture("title_mask.jpg"), 0), false);
        press[TITLE] = g.texture(a.picture("title_press.jpg"), false);
        ink[WORDS] = g.texture(a.picture("words.jpg").with(a.picture("words_mask.jpg"), 0), false);
        press[WORDS] = g.texture(a.picture("words_press.jpg"), false);
        room = g.texture(a.picture("room.jpg"), true);
        shade = g.target(SHADOW);
    }

    private static Picture cut(Picture p, int x, int y, int w, int h) {
        byte[] d = new byte[w * h * 4];
        for (int j = 0; j < h; j++) System.arraycopy(p.data, ((y + j) * p.w + x) * 4, d, j * w * 4, w * 4);
        return new Picture(w, h, 4, d);
    }

    /** Without any part that takes a train's colour. */
    public static Picture solid(Picture p) {
        byte[] d = new byte[p.w * p.h * 4];
        for (int i = 0; i < p.w * p.h; i++) for (int k = 0; k < 3; k++) d[i * 4 + k] = p.data[i * p.channels + k];
        return new Picture(p.w, p.h, 4, d);
    }

    private int boardInk, boardPress;

    public void board(Picture i, Picture p) {
        if (boardInk != 0) {
            g.delete(boardInk);
            g.delete(boardPress);
        }
        ink[BOARD] = boardInk = g.texture(i, false);
        press[BOARD] = boardPress = g.texture(p, false);
    }

    public void size(int w, int h) {
        this.w = w;
        this.h = h;
    }

    // ---- The list ----------------------------------------------------------------------------------------------------

    private static final class Item {
        Mesh mesh;
        final float[] m = new float[16], tint = new float[3];
        int kind, print;
        float metal, gloss, bump, cut;
        boolean casts;
        final float[] tone = new float[4], shape = new float[3];
    }

    private Item[] items = new Item[256];
    private int count;

    private Item next(Mesh mesh, M4 m) {
        if (count == items.length) items = java.util.Arrays.copyOf(items, count * 2);
        if (items[count] == null) items[count] = new Item();
        Item i = items[count++];
        i.mesh = mesh;
        System.arraycopy(m.m, 0, i.m, 0, 16);
        i.kind = 0;
        i.print = PARTS;
        i.metal = 0;
        i.gloss = 1;
        i.bump = 1.1f;
        i.cut = 0;
        i.casts = true;
        i.tint[0] = i.tint[1] = i.tint[2] = 1;
        return i;
    }

    public void part(Mesh mesh, M4 m, float[] tint) {
        Item i = next(mesh, m);
        if (tint != null) System.arraycopy(tint, 0, i.tint, 0, 3);
    }

    public void part(Mesh mesh, M4 m, float[] tint, int print, float metal, float gloss, boolean casts) {
        Item i = next(mesh, m);
        if (tint != null) System.arraycopy(tint, 0, i.tint, 0, 3);
        i.print = print;
        i.metal = metal;
        i.gloss = gloss;
        i.casts = casts;
    }

    /** A cut-out: printed people, the name plate. */
    public void cut(Mesh mesh, M4 m, int print) {
        Item i = next(mesh, m);
        i.print = print;
        i.cut = 1;
    }

    /** Soft spot lying in its own x z plane. shape 0 is a filled blob that starts to fade at y; 1 a ring of radius y and width z; 2 flat. */
    public void spot(Mesh flat, M4 m, float r, float gr, float b, float a, float shape, float y, float z) {
        Item i = next(flat, m);
        i.kind = 1;
        i.casts = false;
        i.tone[0] = r;
        i.tone[1] = gr;
        i.tone[2] = b;
        i.tone[3] = a;
        i.shape[0] = shape;
        i.shape[1] = y;
        i.shape[2] = z;
    }

    /** Sets the light's own view for a stretch of table. */
    public void light(float x, float z, float half) {
        sun.box(-half, half, -half, half, -half * 2, half * 2);
        // Looking along the lamp's rays.
        float lx = LAMP[0], ly = LAMP[1], lz = LAMP[2], l = (float) Math.sqrt(lx * lx + ly * ly + lz * lz);
        lx /= l;
        ly /= l;
        lz /= l;
        float rx = lz, rz = -lx, rl = (float) Math.sqrt(rx * rx + rz * rz);
        rx /= rl;
        rz /= rl;
        float ux = ly * rz, uy = lz * rx - lx * rz, uz = -ly * rx;
        sun.mul(new float[] {rx, ux, lx, 0, 0, uy, ly, 0, rz, uz, lz, 0, 0, 0, 0, 1}).move(-x, 0, -z);
    }

    /** Draws what was gathered as the world. */
    public void world(boolean shadows) {
        if (shadows) {
            g.into(shade[0], SHADOW, SHADOW);
            g.mode(Gl.OPAQUE, true, true);
            g.clear(1, 1, 1);
            g.use(depth);
            g.matrix(dat[0], sun.m);
            g.sampler(dat[2], 0);
            for (int i = 0; i < count; i++) {
                Item t = items[i];
                if (!t.casts || t.kind == 1) continue;
                g.matrix(dat[1], t.m);
                g.set4(dat[3], 0, 0, 0, t.cut);
                if (t.cut > 0) g.bind(0, ink[t.print]);
                t.mesh.draw(g);
            }
        }
        g.into(0, w, h);
        g.clear(.05f, .035f, .03f);
        paint(view, eyeX, eyeY, eyeZ, 1);
        count = 0;
    }

    /** Draws what was gathered over the picture, seen from straight above: x right, z down, in pixels. */
    public void over() {
        g.clearDepth();
        ui.id();
        ui.m[0] = 2f / w;
        ui.m[5] = 0;
        ui.m[9] = -2f / h;
        ui.m[6] = -1f / 4000;
        ui.m[10] = 0;
        ui.m[12] = -1;
        ui.m[13] = 1;
        float a = fade[3];
        fade[3] = 0;
        paint(ui, w * .5f, 6000, h * .5f, 0);
        fade[3] = a;
        count = 0;
    }

    private void paint(M4 v, float ex, float ey, float ez, float soft) {
        int prog = -1, print = -1;
        for (int i = 0; i < count; i++) {
            Item t = items[i];
            if (t.kind == 1) {
                if (prog != 1) {
                    g.use(spot);
                    g.matrix(sat[0], v.m);
                    g.mode(Gl.BLEND, true, false);
                    prog = 1;
                }
                g.matrix(sat[1], t.m);
                g.set4(sat[2], t.tone[0], t.tone[1], t.tone[2], t.tone[3] * (1 - (soft > 0 ? fade[3] : 0)));
                g.set4(sat[3], t.shape[0], t.shape[1], t.shape[2], 0);
                t.mesh.draw(g);
                continue;
            }
            if (prog != 0) {
                g.use(tin);
                g.mode(Gl.OPAQUE, true, true);
                g.matrix(at[0], v.m);
                g.matrix(at[2], sun.m);
                for (int k = 0; k < 4; k++) g.sampler(at[3 + k], k);
                g.set3(at[7], ex, ey, ez);
                g.set3(at[9], LAMP[0], LAMP[1], LAMP[2]);
                g.set4(at[11], leanX, leanY, 0, 0);
                g.set4(at[12], fade[0], fade[1], fade[2], soft > 0 ? fade[3] : 0);
                g.set1(at[13], soft);
                g.bind(2, room);
                g.bind(3, shade[1]);
                prog = 0;
                print = -1;
            }
            int p = t.cut > 0 && t.print == PARTS ? 5 : t.print;
            if (p != print) {
                g.bind(0, ink[p]);
                g.bind(1, press[p == 5 ? PARTS : p]);
                print = p;
            }
            g.matrix(at[1], t.m);
            g.set3(at[8], t.tint[0], t.tint[1], t.tint[2]);
            g.set4(at[10], t.metal, t.gloss, t.cut > 0 && t.print == PARTS ? 0 : t.bump, t.cut);
            t.mesh.draw(g);
        }
    }

    /** Remaps a place on the full sheet to the smaller one that holds the cut-out people. */
    public static float[] people(float[] r) {
        float w = 768f, h = 224f;
        return new float[] {r[0] * 2048 / w, (r[1] * 2048 - 1824) / h, r[2] * 2048 / w, (r[3] * 2048 - 1824) / h};
    }

    private final float[] o = new float[4];

    /** Screen place of a point in the world. */
    public float[] screen(float x, float y, float z) {
        view.project(x, y, z, o);
        return new float[] {(o[0] * .5f + .5f) * w, (.5f - o[1] * .5f) * h, o[3]};
    }
}
