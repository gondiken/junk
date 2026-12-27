package ashore.gfx;

/** Lettering: Caveat Brush, kept as soft shapes in one picture. */
public final class Letters {
    public final int w, h; final byte[] pic; private final int size; private final float space; private final float[][] g = new float[0x2100][];

    Letters(Files f) {
        byte[] b = f.file("letters.bin"); java.nio.ByteBuffer d = java.nio.ByteBuffer.wrap(b); w = d.getShort(); h = d.getShort(); int n = d.getShort(); size = d.getShort(); space = d.getFloat();
        for (int i = 0; i < n; i++) { int c = d.getShort() & 0xffff; g[c] = new float[]{d.getShort(), d.getShort(), d.getShort(), d.getShort(), d.getFloat(), d.getFloat(), d.getFloat()}; } pic = new byte[w * h]; d.get(pic);
    }
    public float width(String s, float px) { float x = 0; for (int i = 0; i < s.length(); i++) { float[] a = at(s.charAt(i)); x += a == null ? space : a[6]; } return x * px / size; }
    private float[] at(char c) { return c < g.length ? g[c] : null; }
    /** Writes on one line; y is the line the letters stand on. where: 0 from x, .5 round x, 1 up to x. */
    public void write(Lines l, String s, float x, float y, float px, float where) {
        float k = px / size, at = x - width(s, px) * where;
        for (int i = 0; i < s.length(); i++) { float[] a = at(s.charAt(i)); if (a == null) { at += space * k; continue; } float x0 = at + a[4] * k, y0 = y + a[5] * k, x1 = x0 + a[2] * k, y1 = y0 + a[3] * k, d = l.depth, u0 = a[0] / w, u1 = (a[0] + a[2]) / w, v0 = a[1] / h, v1 = (a[1] + a[3]) / h; l.corner(x0, y0, d, u0, v0); l.corner(x1, y0, d, u1, v0); l.corner(x1, y1, d, u1, v1); l.corner(x0, y0, d, u0, v0); l.corner(x1, y1, d, u1, v1); l.corner(x0, y1, d, u0, v1); at += a[6] * k; }
    }
    /** Breaks text into lines no wider than wide. */
    public java.util.List<String> fold(String s, float px, float wide) { java.util.List<String> o = new java.util.ArrayList<String>(); for (String part : s.split("\n")) { String cur = ""; for (String q : part.split(" ")) { String t = cur.length() == 0 ? q : cur + " " + q; if (width(t, px) > wide && cur.length() > 0) { o.add(cur); cur = q; } else cur = t; } o.add(cur); } return o; }
}
