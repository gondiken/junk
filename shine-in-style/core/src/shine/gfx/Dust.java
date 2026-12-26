package shine.gfx;

/** Loose stones: knocked off, flying in, settling. */
public final class Dust {
    private static final int N = 700; private final float[] x = new float[N], y = new float[N], vx = new float[N], vy = new float[N], a = new float[N], va = new float[N], t = new float[N], len = new float[N], s = new float[N], floor = new float[N], tx = new float[N], ty = new float[N]; private final int[] rgb = new int[N], mat = new int[N]; private final boolean[] home = new boolean[N]; private int at, seed = 5;
    private float r() { seed = seed * 1103515245 + 12345; return ((seed >>> 16) & 0x7fff) / 32767f; }
    private int put(float px, float py, float life, float size, int c, int m) { at = (at + 1) % N; x[at] = px; y[at] = py; t[at] = 0; len[at] = life; s[at] = size; rgb[at] = c; mat[at] = m; a[at] = r() * 6; va[at] = (r() - .5f) * 14; home[at] = false; floor[at] = -999; return at; }
    /** Stones thrown out from a spot. */
    public void burst(float px, float py, int n, float speed, int c, int m, float size) { for (int i = 0; i < n; i++) { float q = r() * 6.283f, v = speed * (.35f + r() * .9f); int k = put(px, py, .45f + r() * .5f, size * (.7f + r() * .6f), c, m); vx[k] = (float) Math.cos(q) * v; vy[k] = (float) Math.sin(q) * v + speed * .3f; floor[k] = py - .75f - r() * .3f; } }
    /** Stones that gather at a spot. */
    public void gather(float px, float py, int n, float from, int c, int m, float size) { for (int i = 0; i < n; i++) { float q = r() * 6.283f, d = from * (.6f + r() * .7f); int k = put(px + (float) Math.cos(q) * d, py + (float) Math.sin(q) * d, .35f + r() * .35f, size * (.7f + r() * .6f), c, m); home[k] = true; tx[k] = px + (r() - .5f) * .5f; ty[k] = py + (r() - .5f) * 1.2f; vx[k] = x[k]; vy[k] = y[k]; } }
    public void spark(float px, float py, int c, float size, float life) { int k = put(px, py, life, size, c, Mesh.FIRE); vx[k] = (r() - .5f) * 1.2f; vy[k] = (r() - .3f) * 1.2f; }
    public void move(float dt) {
        for (int i = 0; i < N; i++) { if (t[i] >= len[i]) continue; t[i] += dt; a[i] += va[i] * dt; if (home[i]) { float k = Math.min(1, t[i] / len[i]); k *= k; x[i] = vx[i] + (tx[i] - vx[i]) * k; y[i] = vy[i] + (ty[i] - vy[i]) * k; continue; }
            x[i] += vx[i] * dt; y[i] += vy[i] * dt; if (floor[i] > -900) { vy[i] -= 13 * dt; if (y[i] < floor[i]) { y[i] = floor[i]; vy[i] *= -.35f; vx[i] *= .5f; va[i] *= .4f; } } }
    }
    public void draw(Mesh m) { for (int i = 0; i < N; i++) { if (t[i] >= len[i]) continue; float k = t[i] / len[i], z = s[i] * (home[i] ? .6f + .4f * k : k > .7f ? (1 - k) / .3f : 1); m.add(x[i], y[i], a[i], z, z, rgb[i], mat[i]); } }
    public void clear() { java.util.Arrays.fill(t, 9); }
}
