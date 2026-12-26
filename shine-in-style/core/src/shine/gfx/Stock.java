package shine.gfx;

/** All laid pictures: people, things and rooms, read when first needed. */
public final class Stock {
    private final Files files; private final byte[] people; private final int[] at, count; public final float[] size; private final Mesh[] man;
    public final int folk;
    private byte[] things; private String[] names; private int[] tAt, tCount; private Mesh[] thing;
    public Stock(Files f) {
        files = f; people = f.file("people.bin"); int n = Mesh.i32(people, 0), o = 4; folk = n; at = new int[n]; count = new int[n]; size = new float[MOST]; man = new Mesh[MOST]; whole = new Mesh[MOST];
        for (int i = 0; i < n; i++) { count[i] = Mesh.i32(people, o); size[i] = Float.intBitsToFloat(Mesh.i32(people, o + 4)); at[i] = o + 8; o += 8 + count[i] * 16; }
        for (int i = n; i < MOST; i++) size[i] = size[base(i)] * (i / 40 % 2 == 0 ? 1.03f : .96f);
        things = f.file("things.bin"); n = Mesh.i32(things, 0); o = 4; names = new String[n]; tAt = new int[n]; tCount = new int[n]; thing = new Mesh[n];
        for (int i = 0; i < n; i++) { int l = things[o++]; StringBuilder s = new StringBuilder(); for (int k = 0; k < l; k++) s.append((char) things[o++]); names[i] = s.toString(); tCount[i] = Mesh.i32(things, o); tAt[i] = o + 4; o += 4 + tCount[i] * 16; }
    }
    /** There are more people than there are drawings: later ones wear other colours. */
    public static final int MOST = 900; private static final int FIRST = 15;
    private int base(int i) { return i < folk ? i : FIRST + (i - FIRST) % (folk - FIRST); }
    private Mesh dress(Mesh m, int i) {
        if (i < folk) return m; float turn = i / folk % 2 == 1 ? .38f : .68f; for (int k = 0; k < m.n * 4; k++) { int o = k * Mesh.F + 8; float r = m.d[o], g = m.d[o + 1], b = m.d[o + 2], hi = Math.max(r, Math.max(g, b)), lo = Math.min(r, Math.min(g, b)), c = hi - lo; if (((int) m.d[k * Mesh.F + 3] & 15) >= Mesh.PLASTER || c < .12f * hi) continue;
            float h = hi == r ? (g - b) / c / 6 : hi == g ? (b - r) / c / 6 + .3333f : (r - g) / c / 6 + .6667f; if (h < 0) h++; if (h > .005f && h < .125f) continue; // skin, hair, leather and gold stay as they are
            h = (h + turn) % 1; if (h < .125f) h += .13f; float q = h * 6; int s = (int) q; float f = q - s, u = hi - c * f, v = hi - c * (1 - f); m.d[o] = s == 0 || s == 5 ? hi : s == 1 ? u : s == 4 ? v : lo; m.d[o + 1] = s == 1 || s == 2 ? hi : s == 0 ? v : s == 3 ? u : lo; m.d[o + 2] = s == 3 || s == 4 ? hi : s == 2 ? v : s == 5 ? u : lo; }
        return m;
    }
    private final Mesh[] whole;
    /** Somebody who has all stones needs no plaster and no lines under them. */
    public Mesh man(int i, boolean full) { if (!full) return man(i); if (whole[i] == null) { int q = base(i); byte[] b = new byte[count[q] * 16]; int n = 0; for (int k = 0; k < count[q]; k++) if ((people[at[q] + k * 16 + 11] & 15) < Mesh.PLASTER) System.arraycopy(people, at[q] + k * 16, b, n++ * 16, 16); whole[i] = dress(Mesh.read(b, 0, n, .97f), i); } return whole[i]; }
    /** A large picture, as wide as a page. */
    public Mesh wall(String name) { byte[] b = files.file(name + ".bin"); Mesh m = Mesh.read(b, 0, b.length / 16, .95f); for (int k = 0; k < m.n * 4; k++) { m.d[k * Mesh.F] *= 2; m.d[k * Mesh.F + 1] *= 2; } return m; }
    public Mesh man(int i) { if (man[i] == null) man[i] = dress(Mesh.read(people, at[base(i)], count[base(i)], .93f), i); return man[i]; }
    public int find(String s) { for (int i = 0; i < names.length; i++) if (names[i].equals(s)) return i; throw new IllegalArgumentException(s); }
    public boolean has(String s) { for (String n : names) if (n.equals(s)) return true; return false; }
    public Mesh thing(String s) { return thing(find(s)); }
    public Mesh thing(int i) { if (thing[i] == null) { thing[i] = Mesh.read(things, tAt[i], tCount[i], .93f); thing[i].keep = true; } return thing[i]; }
    /** The laid ground of a room, over a bed of mortar. */
    public Mesh room(int i, int w, int h) {
        byte[] b = files.file("room" + (i < 10 ? "0" : "") + i + ".bin"); int n = b.length / 16; Mesh s = Mesh.read(b, 0, n, .93f); for (int k = 0; k < n * 4; k++) { s.d[k * Mesh.F] *= 2; s.d[k * Mesh.F + 1] *= 2; }
        Mesh m = new Mesh(n + w * h * 4); for (int y = 0; y < h * 2; y++) for (int x = 0; x < w * 2; x++) m.add(x * .5f + .25f, y * .5f + .25f, 0, .5f, .5f, .12f, .10f, .085f, Mesh.MORTAR, 0, 0, 0, 0, 0, 0);
        // both in order of height, so that strips off the screen can be left out
        Mesh out = new Mesh(m.n + n); int a = 0, c = 0; out.seed(3);
        while (a < m.n || c < n) { boolean mortar = a < m.n && (c >= n || m.d[a * Mesh.V + 1] - .8f <= s.d[c * Mesh.V + 1]); Mesh q = mortar ? m : s; int k = mortar ? a++ : c++; System.arraycopy(q.d, k * Mesh.V, out.d, out.n++ * Mesh.V, Mesh.V); }
        return out;
    }
    /** The graphics memory is gone: everything has to be sent again. */
    public void lost() { java.util.Arrays.fill(man, null); java.util.Arrays.fill(whole, null); java.util.Arrays.fill(thing, null); }
}
