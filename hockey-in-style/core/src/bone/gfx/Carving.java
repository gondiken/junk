package bone.gfx;

import java.util.HashMap;

/** All carved solids, read from one file. Colours are laid on per team. */
public final class Carving {
    /** What a place on a carving is made of. */
    public static final int ROBE = 0, SKIN = 1, GILT = 2, INK = 3, STEEL = 4, STICK = 5, TRIM = 6, PLAIN = 7;

    static final class Solid {
        int points, corners, shape = -1, index = -1;
        float[] data;
        int[] order;
        byte[] made;
    }

    private final HashMap<String, Solid> solids = new HashMap<String, Solid>();
    private final HashMap<String, Integer> coats = new HashMap<String, Integer>();
    private final Gl gl;

    public Carving(Gl gl) {
        this.gl = gl;
        byte[] f = Assets.source.read("pieces.bin");
        for (int o = 0; o < f.length; ) {
            int k = f[o];
            String name = new String(f, o + 1, k);
            o += 1 + k;
            Solid s = new Solid();
            s.points = Assets.le(f, o);
            s.corners = Assets.le(f, o + 4) * 3;
            o += 8;
            int n = s.points, a = o + n * 6, b = a + n * 3, c = b + n * 2, d = c + n;
            s.data = new float[n * 8];
            s.made = new byte[n];
            for (int i = 0; i < n; i++) {
                for (int j = 0; j < 3; j++) {
                    s.data[i * 8 + j] = (short) Assets.le2(f, o + i * 6 + j * 2) / 8000f;
                    s.data[i * 8 + 3 + j] = f[a + i * 3 + j] / 127f;
                }
                s.data[i * 8 + 6] = (f[b + i * 2] & 255) / 255f;
                s.data[i * 8 + 7] = (f[b + i * 2 + 1] & 255) / 255f;
                s.made[i] = f[c + i];
            }
            s.order = new int[s.corners];
            for (int i = 0; i < s.corners; i++) s.order[i] = Assets.le2(f, d + i * 2);
            o = d + s.corners * 2;
            solids.put(name, s);
        }
    }

    private static final int[] SHAPE = {3, 3, 2}, COAT = {4};

    /** Draws a carving in the colours of a coat. The program must be in use and its place set. */
    void draw(String name, Coat coat) {
        Solid s = solids.get(name);
        if (s == null) throw new RuntimeException("No carving " + name);
        if (s.shape < 0) {
            s.shape = gl.buffer(s.data, s.data.length, false);
            s.index = gl.indices(s.order);
            s.data = null;
            s.order = null;
        }
        String key = name + "/" + coat.name;
        Integer c = coats.get(key);
        if (c == null) {
            float[] v = new float[s.points * 4];
            float[] horse = name.startsWith("knight.body") ? coat.horse() : coat.colour;
            for (int i = 0; i < s.points; i++) System.arraycopy(horse, s.made[i] * 4, v, i * 4, 4);
            c = gl.buffer(v, v.length, false);
            coats.put(key, c);
        }
        gl.bind(s.shape, 0, SHAPE, false);
        gl.bind(c, 3, COAT, false);
        gl.unbind(4);
        gl.indexed(s.index, s.corners, 0);
    }

    /** Forgets the colours nobody wears any more. */
    void undress() {
        for (Integer b : coats.values()) gl.delete(b);
        coats.clear();
    }
}
