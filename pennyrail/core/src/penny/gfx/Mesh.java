package penny.gfx;

/** Bends sheet metal: collects triangles with normals, tangents and places on the printed sheet. */
public final class Mesh {
    public static final int STRIDE = 11;
    public float[] d = new float[4096];
    public int n;
    private int buffer, vertices;

    private void put(float x, float y, float z, float nx, float ny, float nz, float tx, float ty, float tz, float u, float v) {
        if (n + STRIDE > d.length) d = java.util.Arrays.copyOf(d, d.length * 2);
        d[n++] = x;
        d[n++] = y;
        d[n++] = z;
        d[n++] = nx;
        d[n++] = ny;
        d[n++] = nz;
        d[n++] = tx;
        d[n++] = ty;
        d[n++] = tz;
        d[n++] = u;
        d[n++] = v;
    }

    public void draw(Gl g) {
        if (buffer == 0) {
            vertices = n / STRIDE;
            buffer = g.buffer(java.util.Arrays.copyOf(d, n));
        }
        if (vertices > 0) g.draw(buffer, vertices);
    }

    public void free(Gl g) {
        if (buffer != 0) g.deleteBuffer(buffer);
        buffer = 0;
    }

    public void lost() {
        buffer = 0;
    }

    /** A grid of points as a smooth surface: p[row][col] = x y z, uv[row][col] = u v. The outside is where rows x cols turn. */
    public Mesh grid(float[][][] p, float[][][] uv, boolean flip) {
        int h = p.length, w = p[0].length;
        float[][][] nn = new float[h][w][], tt = new float[h][w][];
        for (int j = 0; j < h; j++)
            for (int i = 0; i < w; i++) {
                float[] a = p[j][Math.max(0, i - 1)], b = p[j][Math.min(w - 1, i + 1)], c = p[Math.max(0, j - 1)][i], e = p[Math.min(h - 1, j + 1)][i];
                float ax = b[0] - a[0], ay = b[1] - a[1], az = b[2] - a[2], bx = e[0] - c[0], by = e[1] - c[1], bz = e[2] - c[2];
                float x = ay * bz - az * by, y = az * bx - ax * bz, z = ax * by - ay * bx, l = (float) Math.sqrt(x * x + y * y + z * z);
                if (l < 1e-9f) l = 1;
                if (flip) l = -l;
                nn[j][i] = new float[] {x / l, y / l, z / l};
                float tl = (float) Math.sqrt(ax * ax + ay * ay + az * az);
                float s = uv[j][Math.min(w - 1, i + 1)][0] < uv[j][Math.max(0, i - 1)][0] ? -1 : 1;
                if (tl < 1e-9f) tl = 1;
                tt[j][i] = new float[] {ax / tl * s, ay / tl * s, az / tl * s};
            }
        int[][] o = flip ? new int[][] {{0, 0}, {0, 1}, {1, 1}, {0, 0}, {1, 1}, {1, 0}} : new int[][] {{0, 0}, {1, 1}, {0, 1}, {0, 0}, {1, 0}, {1, 1}};
        for (int j = 0; j + 1 < h; j++)
            for (int i = 0; i + 1 < w; i++)
                for (int[] k : o) {
                    float[] q = p[j + k[0]][i + k[1]], m = nn[j + k[0]][i + k[1]], t = tt[j + k[0]][i + k[1]], c = uv[j + k[0]][i + k[1]];
                    put(q[0], q[1], q[2], m[0], m[1], m[2], t[0], t[1], t[2], c[0], c[1]);
                }
        return this;
    }

    /** A flat piece with four corners, going round; the first edge runs along u. */
    public Mesh quad(float[] a, float[] b, float[] c, float[] e, float[] r) {
        float ax = b[0] - a[0], ay = b[1] - a[1], az = b[2] - a[2], bx = e[0] - a[0], by = e[1] - a[1], bz = e[2] - a[2];
        if (Math.abs(bx) + Math.abs(by) + Math.abs(bz) < 1e-6f) {
            bx = c[0] - a[0];
            by = c[1] - a[1];
            bz = c[2] - a[2];
        }
        float x = ay * bz - az * by, y = az * bx - ax * bz, z = ax * by - ay * bx, l = -(float) Math.sqrt(x * x + y * y + z * z);
        float t = (float) Math.sqrt(ax * ax + ay * ay + az * az);
        float[][] p = {a, b, c, a, c, e}, w = {{r[0], r[1]}, {r[2], r[1]}, {r[2], r[3]}, {r[0], r[1]}, {r[2], r[3]}, {r[0], r[3]}};
        for (int i = 0; i < 6; i++) put(p[i][0], p[i][1], p[i][2], x / l, y / l, z / l, ax / t, ay / t, az / t, w[i][0], w[i][1]);
        return this;
    }

    public static float[] v(float... a) {
        return a;
    }

    /** A box from corner to corner; every face shows the same bit of the sheet. */
    public Mesh box(float x0, float y0, float z0, float x1, float y1, float z1, float[] r) {
        quad(v(x0, y1, z0), v(x1, y1, z0), v(x1, y1, z1), v(x0, y1, z1), r);
        quad(v(x0, y1, z1), v(x1, y1, z1), v(x1, y0, z1), v(x0, y0, z1), r);
        quad(v(x1, y1, z0), v(x0, y1, z0), v(x0, y0, z0), v(x1, y0, z0), r);
        quad(v(x1, y1, z1), v(x1, y1, z0), v(x1, y0, z0), v(x1, y0, z1), r);
        return quad(v(x0, y1, z0), v(x0, y1, z1), v(x0, y0, z1), v(x0, y0, z0), r);
    }

    /**
     * A turned part. profile holds pairs of radius and height; the axis is y (0), x (1) or z (2) through a point. The print
     * runs round the part.
     */
    public Mesh turned(float cx, float cy, float cz, int axis, float[] profile, int sides, float[] r) {
        int h = profile.length / 2;
        float[][][] p = new float[h][sides + 1][], uv = new float[h][sides + 1][];
        for (int j = 0; j < h; j++)
            for (int i = 0; i <= sides; i++) {
                double a = 2 * Math.PI * i / sides;
                float s = (float) Math.sin(a) * profile[j * 2], c = (float) Math.cos(a) * profile[j * 2], y = profile[j * 2 + 1];
                p[j][i] = axis == 0 ? v(cx + c, cy + y, cz - s) : axis == 1 ? v(cx + y, cy + c, cz + s) : v(cx + c, cy + s, cz + y);
                uv[j][i] = v(r[0] + (r[2] - r[0]) * i / sides, r[1] + (r[3] - r[1]) * j / Math.max(1, h - 1));
            }
        return grid(p, uv, axis != 0);
    }

    /** A flat round plate facing up, printed with a whole region. */
    public Mesh plate(float cx, float y, float cz, float rad, int sides, float[] r, boolean up) {
        float mu = (r[0] + r[2]) / 2, mv = (r[1] + r[3]) / 2, ru = (r[2] - r[0]) / 2 * .985f, rv = (r[3] - r[1]) / 2 * .985f, ny = up ? 1 : -1;
        for (int i = 0; i < sides; i++) {
            double a = 2 * Math.PI * i / sides, b = 2 * Math.PI * (i + 1) / sides;
            float c0 = (float) Math.cos(a), s0 = (float) Math.sin(a), c1 = (float) Math.cos(b), s1 = (float) Math.sin(b);
            put(cx, y, cz, 0, ny, 0, 1, 0, 0, mu, mv);
            put(cx + c0 * rad, y, cz + s0 * rad, 0, ny, 0, 1, 0, 0, mu + c0 * ru, mv + s0 * rv);
            put(cx + c1 * rad, y, cz + s1 * rad, 0, ny, 0, 1, 0, 0, mu + c1 * ru, mv + s1 * rv);
        }
        return this;
    }

    /** One cross-section of a car body: where it stands, half width, floor, height, how square it is, and u on the print. */
    public static final class Rib {
        final float x, half, low, high, square, u;

        public Rib(float x, float half, float low, float high, float square, float u) {
            this.x = x;
            this.half = half;
            this.low = low;
            this.high = high;
            this.square = square;
            this.u = u;
        }
    }

    private static final int ARCH = 20;

    private static float[][] arch(Rib r) {
        float[][] o = new float[ARCH + 1][];
        for (int i = 0; i <= ARCH; i++) {
            double a = Math.PI * i / ARCH, c = Math.cos(a), s = Math.sin(a), e = 1 - r.square * .82;
            float z = (float) (Math.signum(c) * Math.pow(Math.abs(c), e)) * r.half, y = (float) Math.pow(s, e);
            o[i] = v(r.x, r.low + (r.high - r.low) * y, z);
        }
        return o;
    }

    /** Bends the print over a row of ribs. The region is a wrap: one flank, the roof, the other flank. */
    public Mesh body(Rib[] ribs, float[] r) {
        int h = ribs.length;
        float[][][] p = new float[h][][], uv = new float[h][ARCH + 1][];
        for (int j = 0; j < h; j++) {
            p[j] = arch(ribs[j]);
            float[] l = new float[ARCH + 1];
            for (int i = 1; i <= ARCH; i++) {
                float dy = p[j][i][1] - p[j][i - 1][1], dz = p[j][i][2] - p[j][i - 1][2];
                l[i] = l[i - 1] + (float) Math.sqrt(dy * dy + dz * dz);
            }
            int k = ARCH / 4;
            for (int i = 0; i <= ARCH; i++) {
                float t = i <= k ? .35f * l[i] / Math.max(1e-5f, l[k])
                    : i >= ARCH - k ? 1 - .35f * (l[ARCH] - l[i]) / Math.max(1e-5f, l[ARCH] - l[ARCH - k])
                    : .35f + .3f * (l[i] - l[k]) / Math.max(1e-5f, l[ARCH - k] - l[k]);
                uv[j][i] = v(r[0] + (r[2] - r[0]) * ribs[j].u, r[1] + (r[3] - r[1]) * (1 - t));
            }
        }
        // Shared edges between unlike ribs stay sharp because each span is bent on its own when asked for by a doubled rib.
        int from = 0;
        for (int j = 1; j <= h; j++)
            if (j == h || ribs[j].x == ribs[j - 1].x) {
                if (j - from > 1) grid(java.util.Arrays.copyOfRange(p, from, j), java.util.Arrays.copyOfRange(uv, from, j), ribs[from].x < ribs[j - 1].x);
                from = j;
            }
        return this;
    }

    /** Closes a body at a rib with a printed face looking forward (or back). */
    public Mesh cap(Rib b, float[] r, boolean front) {
        float[][] a = arch(b);
        float nx = front ? 1 : -1, my = (b.low + b.high) / 2;
        for (int i = 0; i < ARCH; i++) {
            float[][] t = front ? new float[][] {{b.x, my, 0}, a[i], a[i + 1]} : new float[][] {{b.x, my, 0}, a[i + 1], a[i]};
            for (float[] q : t) {
                float u = .5f - q[2] / b.half * .5f * nx, w = 1 - (q[1] - b.low) / (b.high - b.low);
                put(q[0], q[1], q[2], nx, 0, 0, 0, 0, -nx, r[0] + (r[2] - r[0]) * u, r[1] + (r[3] - r[1]) * w);
            }
        }
        // And the triangle between the two lower corners.
        for (float[] q : front ? new float[][] {{b.x, my, 0}, a[ARCH], a[0]} : new float[][] {{b.x, my, 0}, a[0], a[ARCH]})
            put(q[0], q[1], q[2], nx, 0, 0, 0, 0, -nx, r[0] + (r[2] - r[0]) * (.5f - q[2] / b.half * .5f * nx), r[1] + (r[3] - r[1]) * (1 - (q[1] - b.low) / (b.high - b.low)));
        return this;
    }

    /** Bent wire or pipe along points, thick by half. */
    public Mesh wire(float[][] pts, float half, int sides, float[] r, boolean closed) {
        int m = pts.length;
        float[][][] p = new float[closed ? m + 1 : m][sides + 1][], uv = new float[closed ? m + 1 : m][sides + 1][];
        for (int j = 0; j < p.length; j++) {
            float[] q = pts[j % m], a = pts[closed ? (j + m - 1) % m : Math.max(0, j - 1)], b = pts[closed ? (j + 1) % m : Math.min(m - 1, j + 1)];
            float tx = b[0] - a[0], ty = b[1] - a[1], tz = b[2] - a[2], tl = (float) Math.sqrt(tx * tx + ty * ty + tz * tz);
            tx /= tl;
            ty /= tl;
            tz /= tl;
            float ux = 0, uy = 1, uz = 0;
            if (Math.abs(ty) > .9f) {
                uy = 0;
                uz = 1;
            }
            float sx = ty * uz - tz * uy, sy = tz * ux - tx * uz, sz = tx * uy - ty * ux, sl = (float) Math.sqrt(sx * sx + sy * sy + sz * sz);
            sx /= sl;
            sy /= sl;
            sz /= sl;
            ux = sy * tz - sz * ty;
            uy = sz * tx - sx * tz;
            uz = sx * ty - sy * tx;
            for (int i = 0; i <= sides; i++) {
                double e = 2 * Math.PI * i / sides;
                float c = (float) Math.cos(e) * half, s = (float) Math.sin(e) * half;
                p[j][i] = v(q[0] + sx * c + ux * s, q[1] + sy * c + uy * s, q[2] + sz * c + uz * s);
                uv[j][i] = v(r[0] + (r[2] - r[0]) * ((j % 8) / 8f), r[1] + (r[3] - r[1]) * i / sides);
            }
        }
        return grid(p, uv, false);
    }
}
