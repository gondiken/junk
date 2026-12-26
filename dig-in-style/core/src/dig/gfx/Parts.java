package dig.gfx;

import java.util.HashMap;
import java.util.Map;

/** The sheet of painted parts: where each lies. */
public final class Parts {
    public final int texture;
    private final Map<String, float[]> at = new HashMap<String, float[]>();

    public Parts(Gl gl, byte[] rgba, int[] size, String list) {
        texture = gl.texture(size[0], size[1], rgba, true);
        for (String l : list.split("\n")) {
            String[] w = l.trim().split(" ");
            if (w.length < 5) continue;
            float x = Float.parseFloat(w[1]), y = Float.parseFloat(w[2]), a = Float.parseFloat(w[3]), b = Float.parseFloat(w[4]);
            at.put(w[0], new float[]{x / size[0], y / size[1], (x + a) / size[0], (y + b) / size[1], a, b});
        }
    }
    public float[] get(String n) {
        float[] f = at.get(n);
        if (f == null) throw new IllegalArgumentException(n);
        return f;
    }
    public boolean has(String n) { return at.containsKey(n); }

    /** A part with its middle at x, y, k screen points to a point of the sheet. */
    public void put(Batch b, String n, float x, float y, float k, float a) { put(b, n, x, y, k, k, a); }
    public void put(Batch b, String n, float x, float y, float kx, float ky, float a) {
        float[] f = get(n);
        b.spun(x, y, f[4] / 2 * kx, f[5] / 2 * ky, a, f[0], f[1], f[2], f[3]);
    }
}
