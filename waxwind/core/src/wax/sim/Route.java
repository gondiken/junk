package wax.sim;

/**
 * Seconds to a gate from every place at sea, as the wind, the current and the islands lie now: what a good sailor sees when
 * looking over the water. It is worked out a little at a time and follows the patches as they move.
 */
public final class Route {
    private static final float CELL = 5;
    private static final int[] DX = {0, 1, 1, 2, 1, 2, 1, 1, 0, -1, -1, -2, -1, -2, -1, -1}, DY = {1, 2, 1, 1, 0, -1, -1, -2, -1, -2, -1, 1, 0, -1, 1, 2};
    private static final float FAR = 1e4f;
    /** What a turn through the wind costs, and one with the wind behind. */
    public static final float TACK = 2.2f, GYBE = 0.6f;
    private final Race race;
    private final int gate, nx, ny;
    /** For both sides of the wind: v[side][cell]. */
    private final float[][] v = new float[2][];
    /** Seconds along each of the sixteen ways out of a cell, whether the wind is then over the right side, and what waits beyond a gate crossed on it. */
    private final float[] cost, beyond;
    private final boolean[] right, close;
    private int row, turn;
    private final float[] len = new float[16], dir = new float[16];

    public Route(Race race, int gate) {
        this.race = race;
        this.gate = gate;
        Course c = race.course;
        nx = (int) Math.ceil(2 * c.side / CELL) + 1;
        ny = (int) Math.ceil((c.top - c.bottom) / CELL) + 1;
        v[0] = new float[nx * ny];
        v[1] = new float[nx * ny];
        java.util.Arrays.fill(v[0], FAR);
        java.util.Arrays.fill(v[1], FAR);
        cost = new float[nx * ny * 16];
        beyond = new float[nx * ny * 16];
        right = new boolean[nx * ny * 16];
        close = new boolean[nx * ny * 16];
        for (int d = 0; d < 16; d++) {
            len[d] = U.sqrt(DX[d] * DX[d] + DY[d] * DY[d]) * CELL;
            dir[d] = (float) Math.atan2(DX[d], DY[d]);
        }
        for (int j = 0; j < ny; j++) look(j);
        for (int i = 0; i < 14; i++) for (int j = 0; j < ny; j++) sweep(j, i);
    }

    private float px(int i) { return -race.course.side + i * CELL; }
    private float py(int j) { return race.course.bottom + j * CELL; }

    /** Reads wind and water along one row. */
    private void look(int j) {
        Wind w = race.wind;
        Course c = race.course;
        Course.Gate g = c.gates[gate];
        Course.Gate next = gate + 1 < c.gates.length ? c.gates[gate + 1] : null;
        for (int i = 0; i < nx; i++) {
            float x = px(i), y = py(j);
            w.at(x, y, null);
            // A turning wind swings back again, so the way beyond the next few seconds is reckoned with its middle.
            // The lees of boats are gone before one gets there; those of islands stay.
            float open = w.later(x, y, 5), lee = 0, from = (float) Math.atan2(-w.vx, -w.vy) - w.angle();
            for (int k = 0; k < w.leeCount; k++) if (w.lees[k].owner instanceof Course.Island) lee = Math.max(lee, w.lees[k].share(x, y));
            float air = w.base * open * (1 - lee), stream = c.tide(x);
            for (int d = 0; d < 16; d++) {
                int o = (j * nx + i) * 16 + d, a = i + DX[d], b = j + DY[d];
                cost[o] = FAR;
                beyond[o] = -1;
                if (a < 0 || b < 0 || a >= nx || b >= ny) continue;
                float tx = px(a), ty = py(b), rel = U.wrap(from - dir[d]);
                // The bow points a little nearer to the wind than the way made good.
                float s = Polar.speed(Math.max(0, U.abs(rel) - (U.abs(rel) < 1.2f ? Polar.LEEWAY : 0)), air) + stream * U.cos(dir[d]);
                if (s < 0.3f) continue;
                float t = len[d] / s;
                for (Course.Island l : c.islands) {
                    float mx = (x + tx) / 2 - l.x, my = (y + ty) / 2 - l.y, q = l.r + 3.4f;
                    if (mx * mx + my * my < q * q) t = FAR;
                }
                if (U.abs(tx) > c.side - 5 || ty > c.top - 5 || ty < c.bottom + 5) t += 4;
                right[o] = rel > 0;
                close[o] = U.abs(rel) < 1.4f;
                cost[o] = t;
                float ca = g.across(x, y), na = g.across(tx, ty);
                if (ca * na <= 0 && ca != na) {
                    float k = ca / (ca - na), qx = U.mix(x, tx, k), qy = U.mix(y, ty, k);
                    if (U.abs(g.along(qx, qy)) < g.half - 1.8f) {
                        cost[o] = t * k;
                        beyond[o] = next == null ? 0 : Polar.time(next.x - qx, next.y - qy, w.angle(), w.base);
                    }
                }
            }
        }
    }

    private void sweep(int j, int order) {
        if ((order & 1) == 1) j = ny - 1 - j;
        for (int k = 0; k < nx; k++) {
            int i = (order & 2) == 0 ? k : nx - 1 - k, c = j * nx + i;
            float a = FAR, b = FAR;
            for (int d = 0; d < 16; d++) {
                int o = c * 16 + d;
                float t = cost[o];
                if (t >= FAR) continue;
                int s = right[o] ? 1 : 0;
                t += beyond[o] >= 0 ? beyond[o] : v[s][c + DY[d] * nx + DX[d]];
                float other = t + (close[o] ? TACK : GYBE);
                a = Math.min(a, s == 0 ? t : other);
                b = Math.min(b, s == 1 ? t : other);
            }
            v[0][c] = a;
            v[1][c] = b;
        }
    }

    /** A few rows more; called many times a second. */
    public void work(int rows) {
        for (int r = 0; r < rows; r++) {
            if (turn % 6 == 0) look(row);
            sweep(row, turn);
            if (++row == ny) {
                row = 0;
                turn++;
            }
        }
    }

    /** Seconds left from a place, with the wind over the right side or the left. */
    public float from(float x, float y, boolean right) {
        float fx = U.clamp((x + race.course.side) / CELL, 0, nx - 1.001f), fy = U.clamp((y - race.course.bottom) / CELL, 0, ny - 1.001f);
        int i = (int) fx, j = (int) fy, c = j * nx + i;
        fx -= i;
        fy -= j;
        float[] q = v[right ? 1 : 0];
        // Cells beside the gate look from the wrong side of it; the nearest ones on this side count.
        Course.Gate g = race.course.gates[gate];
        boolean side = g.across(x, y) > 0;
        float sum = 0, all = 0;
        for (int k = 0; k < 4; k++) {
            int a = i + (k & 1), b = j + (k >> 1);
            float w = ((k & 1) == 0 ? 1 - fx : fx) * ((k >> 1) == 0 ? 1 - fy : fy) + 1e-4f, t = q[c + (k & 1) + (k >> 1) * nx];
            if (t >= FAR) continue;
            if (g.across(px(a), py(b)) > 0 != side) w *= 0.02f;
            sum += w * t;
            all += w;
        }
        return all < 1e-6f ? 200 : sum / all;
    }
}
