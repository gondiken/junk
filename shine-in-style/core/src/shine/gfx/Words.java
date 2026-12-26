package shine.gfx;

/** Lettering laid from stones. Sizes are the height of a line in units. */
public final class Words {
    private final Stock st; private final float[] adv = new float[0x3000];
    public Words(Stock st, Files f) { this.st = st; try { for (String l : new String(f.file("letters.txt"), "UTF-8").split("\n")) if (l.length() > 5) adv[Integer.parseInt(l.substring(0, 4), 16)] = Float.parseFloat(l.substring(5)); } catch (java.io.UnsupportedEncodingException e) { throw new RuntimeException(e); } }
    public float width(String s, float z) { float w = 0; for (int i = 0; i < s.length(); i++) w += s.charAt(i) == ' ' ? .24f : adv[s.charAt(i)]; return w * z; }
    /** align: -1 left, 0 middle, 1 right. Gives the width. */
    public float put(Mesh m, String s, float x, float y, float z, int align, int rgb, int mat) { return put(m, s, x, y, z, align, rgb, mat, 'c'); }
    public float put(Mesh m, String s, float x, float y, float z, int align, int rgb, int mat, char set) {
        float w = width(s, z), at = align < 0 ? x : align == 0 ? x - w / 2 : x - w; float r = Mesh.lin(rgb >> 16 & 255), g = Mesh.lin(rgb >> 8 & 255), b = Mesh.lin(rgb & 255);
        for (int i = 0; i < s.length(); i++) { char c = s.charAt(i); if (c == ' ') { at += .24f * z; continue; } int from = m.n; String nm = name(set, c); if (!st.has(nm)) continue; m.add(st.thing(nm), at, y, z); m.tint(from, r, g, b, mat); at += adv[c] * z; }
        return w;
    }
    private static String name(char set, char c) { String h = Integer.toHexString(c); while (h.length() < 4) h = "0" + h; return set + h; }
    /** Breaks a text into lines no wider than w. */
    public java.util.List<String> lines(String s, float z, float w) { java.util.List<String> o = new java.util.ArrayList<String>(); String l = ""; for (String q : s.split(" ")) { String t = l.length() == 0 ? q : l + " " + q; if (l.length() > 0 && width(t, z) > w) { o.add(l); l = q; } else l = t; } o.add(l); return o; }
}
