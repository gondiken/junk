package shine.gfx;

/** Where light reaches: one small picture of the room, a colour channel for each carried light and one for lamps that stand. */
public final class Light {
    public static final int S = 4;
    public final int w, h, tw, th;
    final byte[] px; private final boolean[] solid; private final float[] stand;
    int tex = -1;

    public interface Walls { boolean wall(int x, int y); }

    public Light(int cw, int ch, Walls r) {
        w = cw * S; h = ch * S; int a = 1, b = 1; while (a < w) a *= 2; while (b < h) b *= 2; tw = a; th = b;
        px = new byte[tw * th * 4]; solid = new boolean[w * h]; stand = new float[w * h];
        for (int y = 0; y < h; y++) for (int x = 0; x < w; x++) solid[y * w + x] = r.wall(x / S, y / S);
    }
    public void walls(Walls r) { for (int y = 0; y < h; y++) for (int x = 0; x < w; x++) solid[y * w + x] = r.wall(x / S, y / S); }

    /** How much of a light at (lx, ly) gets to this spot: walls let the nearest rim through, so that they are seen. */
    private float reach(float lx, float ly, float x, float y) {
        float dx = x - lx, dy = y - ly, d = (float) Math.sqrt(dx * dx + dy * dy); int n = (int) (d * S * 1.0f); if (n < 1) return 1;
        float in = 0; dx /= n; dy /= n;
        for (int i = 1; i <= n; i++) { int cx = (int) ((lx + dx * i) * S), cy = (int) ((ly + dy * i) * S); if (cx < 0 || cy < 0 || cx >= w || cy >= h) return 0; if (solid[cy * w + cx]) { in += 1f / S; if (in > 1.3f) return 0; } else if (in > 0) return 0; }
        return in > 0.8f ? (1.3f - in) * 2 : 1;
    }
    /** Marks what one carried light reaches. */
    public void carry(int channel, float lx, float ly, float r, boolean on) {
        for (int y = 0; y < h; y++) for (int x = 0; x < w; x++) {
            float wx = (x + 0.5f) / S, wy = (y + 0.5f) / S, dx = wx - lx, dy = wy - ly; int o = (y * tw + x) * 4 + channel;
            px[o] = !on || dx * dx + dy * dy > r * r ? 0 : (byte) (int) (255 * reach(lx, ly, wx, wy));
        }
    }
    public void clearStanding() { java.util.Arrays.fill(stand, 0); }
    public void standing(float lx, float ly, float r, float power) {
        int x0 = Math.max(0, (int) ((lx - r) * S)), x1 = Math.min(w - 1, (int) ((lx + r) * S)), y0 = Math.max(0, (int) ((ly - r) * S)), y1 = Math.min(h - 1, (int) ((ly + r) * S));
        for (int y = y0; y <= y1; y++) for (int x = x0; x <= x1; x++) {
            float wx = (x + 0.5f) / S, wy = (y + 0.5f) / S, d = ((wx - lx) * (wx - lx) + (wy - ly) * (wy - ly)) / (r * r); if (d >= 1) continue;
            stand[y * w + x] += power * (1 - d) * (1 - d) * reach(lx, ly, wx, wy);
        }
    }
    public void finish() { for (int y = 0; y < h; y++) for (int x = 0; x < w; x++) { px[(y * tw + x) * 4 + 2] = (byte) (int) (255 * Math.min(1, stand[y * w + x])); px[(y * tw + x) * 4 + 3] = (byte) 255; } }
    /** Is this spot lit by lamps that stand? */
    public float standAt(float x, float y) { int cx = (int) (x * S), cy = (int) (y * S); return cx < 0 || cy < 0 || cx >= w || cy >= h ? 0 : stand[cy * w + cx]; }
    /** Free line between two spots. */
    public boolean sees(float ax, float ay, float bx, float by) {
        float dx = bx - ax, dy = by - ay; int n = (int) (Math.sqrt(dx * dx + dy * dy) * S * 1.5f) + 1;
        for (int i = 1; i < n; i++) { int cx = (int) ((ax + dx * i / n) * S), cy = (int) ((ay + dy * i / n) * S); if (cx < 0 || cy < 0 || cx >= w || cy >= h || solid[cy * w + cx]) return false; }
        return true;
    }
}
