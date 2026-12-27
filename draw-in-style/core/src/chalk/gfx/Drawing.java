package chalk.gfx;

import java.io.DataInputStream;
import java.io.IOException;

/** A finished drawing: powder in coarse cells, then thousands of marks. Written by the programs in art/, measured in 120ths of a unit, y down. */
public final class Drawing {
    int[][] grid; byte[][] cells; short[] at; byte[] how; public int marks; /** Above this height the drawing fades out. */ public float top = 1e9f;
    private float left(float y) { return Math.max(0, Math.min(1, (top - y) / 2.4f)); }
    public static Drawing read(DataInputStream in) throws IOException {
        Drawing d = new Drawing(); int g = in.readUnsignedShort(); d.grid = new int[g][5]; d.cells = new byte[g][];
        for (int i = 0; i < g; i++) { for (int k = 0; k < 5; k++) d.grid[i][k] = in.readShort(); d.cells[i] = new byte[d.grid[i][3] * d.grid[i][4] * 4]; in.readFully(d.cells[i]); }
        d.marks = in.readInt(); byte[] b = new byte[d.marks * 20]; in.readFully(b); d.at = new short[d.marks * 6]; d.how = new byte[d.marks * 8];
        for (int i = 0; i < d.marks; i++) { for (int k = 0; k < 6; k++) d.at[i * 6 + k] = (short) (b[i * 20 + k * 2] << 8 | b[i * 20 + k * 2 + 1] & 255); System.arraycopy(b, i * 20 + 12, d.how, i * 8, 8); } return d;
    }
    /** Lays the powder down as marks. */
    public void powder(Ink o, float x, float y, float s, boolean flip) { float u = s / 120, f = flip ? -1 : 1; for (int i = 0; i < grid.length; i++) { int[] g = grid[i]; float[] c = new float[cells[i].length]; for (int k = 0; k < c.length; k++) c[k] = (cells[i][k] & 255) / 255f; for (int r = 0; r < g[4]; r++) { float v = left(y - (g[1] + r * g[2]) * u); if (v < 1) for (int k = r * g[3] * 4; k < (r + 1) * g[3] * 4; k++) c[k] *= v; } for (int r = 0; r + 1 < g[4]; r++) for (int q = 0; q + 1 < g[3]; q++) { int a = (r * g[3] + q) * 4, e = a + 4, w = a + g[3] * 4, t = w + 4; if (c[a + 3] + c[e + 3] + c[w + 3] + c[t + 3] < .01f) continue; o.patch(x + (g[0] + q * g[2]) * u * f, y - (g[1] + r * g[2]) * u, x + (g[0] + (q + 1) * g[2]) * u * f, y - (g[1] + (r + 1) * g[2]) * u, c, a, e, t, w); } } }
    /** Marks from .. to; low and high keep only those that touch that stretch across. Marks below floor are left out. */
    public void marks(Ink o, int from, int to, float x, float y, float s, boolean flip, float low, float high) {
        float u = s / 480, f = flip ? -u : u; for (int i = from; i < Math.min(to, marks); i++) { int a = i * 6, h = i * 8; float x0 = x + at[a] * f, y0 = y - at[a + 1] * u, x1 = x + at[a + 2] * f, y1 = y - at[a + 3] * u, x2 = x + at[a + 4] * f, y2 = y - at[a + 5] * u; if (Math.max(x0, x2) < low - .3f || Math.min(x0, x2) > high + .3f) continue;
            float w = (how[h] & 255) / 8f / 120 * s; int j = how[h + 7]; o.colour((how[h + 4] & 255) << 16 | (how[h + 5] & 255) << 8 | how[h + 6] & 255, (how[h + 3] & 255) / 255f * left(y1)).press((how[h + 1] & 255) / 255f, (how[h + 2] & 255) / 255f);
            float l = Math.abs(x2 - x0) + Math.abs(y2 - y0), dx = x1 - (x0 + x2) / 2, dy = y1 - (y0 + y2) / 2; int n = l + (Math.abs(dx) + Math.abs(dy)) * 2 < .12f * s ? 2 : 4; float w0 = (j & 1) != 0 ? w : w * .55f, w2 = (j & 2) != 0 ? w : w * .55f; o.start(x0, y0, w0, i * .37f % 97);
            for (int k = 1; k <= n; k++) { float t = k / (float) n, q = 1 - t; o.to(q * q * x0 + 2 * q * t * x1 + t * t * x2, q * q * y0 + 2 * q * t * y1 + t * t * y2, k == n ? w2 : w); } }
    }
}
