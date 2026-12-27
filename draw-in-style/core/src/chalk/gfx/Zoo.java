package chalk.gfx;

import chalk.sim.*;
import java.io.*;

/** Every creature's pieces, drawn once in this screen's own size onto one sheet, and then put together again as cut-outs. */
public final class Zoo {
    private final Chalk ch; private final Drawing[] all; private final Bones bones; private int[] sheet; private float[] uv; private final java.util.Map<String, float[]> places = new java.util.HashMap<String, float[]>(); private int size = 2048; private float ppu; private int sx, sy, row;
    /** Where a finger has rubbed: one small square for every piece now in the world. */
    public final byte[] mask = new byte[256 * 256 * 4]; private int maskTex = -1; private boolean fresh = true; private int cells = 1;
    public final float[] d = new float[600 * 48]; public int n;
    public Zoo(Chalk c, Bones b, byte[] file) { ch = c; bones = b; all = new Drawing[b.count]; try { DataInputStream in = new DataInputStream(new ByteArrayInputStream(file)); int k = in.readUnsignedShort(); for (int i = 0; i < k; i++) { Bones.word(in); Bones.word(in); in.readLong(); in.readInt(); all[i] = Drawing.read(in); } } catch (IOException e) { throw new RuntimeException(e); } }
    public void drop() { if (sheet != null) { ch.gl.freeTexture(sheet[1]); sheet = null; } if (maskTex >= 0) ch.gl.freeTexture(maskTex); maskTex = -1; places.clear(); }
    /** Draws the pieces of these creatures onto a new sheet. */
    public void sheet(java.util.Collection<String> kinds, float ppu, int size) {
        this.size = size; this.ppu = ppu; if (sheet == null) sheet = ch.gl.target(size, size, true); places.clear(); java.util.Arrays.fill(mask, (byte) 0); fresh = true; cells = 1; sx = sy = row = 2; Gl gl = ch.gl; gl.into(sheet[0]); gl.viewport(size, size); gl.clear(0, 0, 0, 0); float keep = ch.ppu;
        for (String k : kinds) { float s = scale(k); ch.ppu = ppu * s; float[] pl = new float[bones.of(k).length * 4]; int i = 0; for (Bones.Piece p : bones.of(k)) { int w = (int) Math.ceil((p.x1 - p.x0) * ppu * s) + 4, h = (int) Math.ceil((p.y1 - p.y0) * ppu * s) + 4; if (sx + w > size - 2) { sx = 2; sy += row + 2; row = 0; } if (sy + h > size) throw new IllegalStateException("The sheet is full at " + k); gl.viewport(sx, sy, w, h); float hw = w / ppu / s / 2, hh = h / ppu / s / 2, cx = (p.x0 + p.x1) / 2, cy = (p.y0 + p.y1) / 2; ch.view(cx, cy, hw, hh); Drawing r = all[p.id]; Ink o = new Ink(r.marks * 3 + 64); r.powder(o, 0, 0, 1, false); r.marks(o, 0, r.marks, 0, 0, 1, false, -99, 99); ch.ink(o, p.id * .37f, p.id * .61f, 1, 1);
                pl[i++] = (float) sx / size; pl[i++] = (float) sy / size; pl[i++] = (float) (sx + w) / size; pl[i++] = (float) (sy + h) / size; sx += w + 2; row = Math.max(row, h); } places.put(k, pl); }
        gl.into(-1); ch.ppu = keep;
    }
    /** Big ones are drawn larger than life on the sheet only as far as needed. */
    public static float scale(String k) { return k.equals("hound") || k.equals("ptero") || k.equals("sponge") ? 1.12f : 1; }
    public boolean has(String k) { return places.containsKey(k); }
    /** A run of mask squares for a creature with this many pieces. */
    public int cells(int k) { if (cells + k > 256) cells = 1; int c = cells; cells += k; return c; }
    /** Rubs round a place given in the piece's own measure. */
    public void rub(int cell, Bones.Piece p, float x, float y, float r, float much) { int cx = cell % 16 * 16, cy = cell / 16 * 16; float w = p.x1 - p.x0, h = p.y1 - p.y0; for (int j = 0; j < 16; j++) for (int i = 0; i < 16; i++) { float X = p.x0 + (i + .5f) / 16 * w, Y = p.y0 + (j + .5f) / 16 * h, d = (float) Math.hypot(X - x, Y - y) / r; if (d >= 1.2f) continue; int o = ((cy + j) * 256 + cx + i) * 4, v = mask[o] & 255; v = Math.min(255, v + (int) (much * 255 * Math.min(1, (1.2f - d) * 1.6f))); mask[o] = (byte) v; } fresh = true; }
    public void stale() { fresh = true; }
    public void begin() { n = 0; }
    /** How strongly each piece of the next creature shines, or null. */
    public float[] shine;
    /** Adds a posed creature. first: its first mask square; dim: a tint for all of it. */
    public void add(String kind, Rig r, int first, float cr, float cg, float cb, float solid) {
        float[] pl = places.get(kind); if (pl == null) return; for (int q = 0; q < r.p.length; q++) { if (r.left[q] <= 0) continue; Bones.Piece b = r.p[q]; float k = b.far ? .58f : 1, al = solid * Math.min(1, r.left[q]); int cell = first + q; float mx = (cell % 16 * 16 + .5f) / 256, my = (cell / 16 * 16 + .5f) / 256, mw = 15 / 256f; float ex = 2 / ppu / scale(kind), red = cr * k, green = cg * k, blue = cb * (b.far ? .66f : 1); if (shine != null && shine[q] > 0) { float h = shine[q]; red += (2.4f - red) * h; green += (1.7f - green) * h; blue += (.35f - blue) * h; }
            corner(r, q, b.x0 - ex, b.y0 - ex, pl[q * 4], pl[q * 4 + 1], mx, my, red, green, blue, al); corner(r, q, b.x1 + ex, b.y0 - ex, pl[q * 4 + 2], pl[q * 4 + 1], mx + mw, my, red, green, blue, al); corner(r, q, b.x1 + ex, b.y1 + ex, pl[q * 4 + 2], pl[q * 4 + 3], mx + mw, my + mw, red, green, blue, al); corner(r, q, b.x0 - ex, b.y1 + ex, pl[q * 4], pl[q * 4 + 3], mx, my + mw, red, green, blue, al); n++; if (n >= 600) flush(1); }
    }
    private int vert; private void corner(Rig r, int q, float x, float y, float u, float v, float mu, float mv, float cr, float cg, float cb, float al) { int o = n * 48 + vert * 12; vert = (vert + 1) % 4; d[o] = r.wx(q, x, y); d[o + 1] = r.wy(q, x, y); d[o + 2] = u; d[o + 3] = v; d[o + 4] = mu; d[o + 5] = mv; d[o + 6] = size / 512f; d[o + 7] = 0; d[o + 8] = cr; d[o + 9] = cg; d[o + 10] = cb; d[o + 11] = al; }
    public void flush(float solid) { if (n == 0 || sheet == null) return; if (fresh) { maskTex = ch.gl.live(maskTex, 256, 256, mask); fresh = false; } ch.cuts(d, n, sheet[1], maskTex, solid); n = 0; }
}
