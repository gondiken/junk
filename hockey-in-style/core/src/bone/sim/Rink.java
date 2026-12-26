package bone.sim;

/** One sheet of ice: its shape, what stands on it, how it slopes, and how white the skates have cut it. */
public final class Rink {
    /** Half width, half length, distance of the goal lines from the middle, corner radius. All in metres. */
    public final float w, l, goal, corner;
    public static final float MOUTH = 1.22f, DEEP = 1.05f, HIGH = 1.35f, POST = 0.07f;
    /** How lively the sides are: snow swallows a puck, planks send it back. */
    public final float bounce;
    /** Rocks and reeds: x, z, radius. */
    public final float[][] rocks;
    /** Wet places where a puck always runs slowly: x, z, radius. */
    public final float[][] pools;
    /** The pull of sloping ice on a puck. */
    public final float slopeX, slopeZ;
    /** How fast this ice turns white. */
    public final float soft;

    /** Squares of worn ice, 0 black to 1 white. */
    public static final int GW = 36, GL = 72;
    public final float[] worn = new float[GW * GL];

    public Rink(float w, float l, float bounce, float soft, float slopeX, float slopeZ, float[][] rocks, float[][] pools) {
        this.w = w;
        this.l = l;
        this.goal = l - 3.1f;
        this.corner = Math.min(4.2f, w * 0.5f);
        this.bounce = bounce;
        this.soft = soft;
        this.slopeX = slopeX;
        this.slopeZ = slopeZ;
        this.rocks = rocks;
        this.pools = pools;
    }

    public void sweep() { java.util.Arrays.fill(worn, 0); }

    /** Swept as far as z, coming from the far end. */
    public void sweep(float z) {
        int to = Math.max(0, Math.min(GL, (int) ((z + l) / (2 * l) * GL)));
        java.util.Arrays.fill(worn, 0, to * GW, 0);
    }

    private int cell(float x, float z) {
        int i = (int) ((x + w) / (2 * w) * GW), j = (int) ((z + l) / (2 * l) * GL);
        return Math.max(0, Math.min(GL - 1, j)) * GW + Math.max(0, Math.min(GW - 1, i));
    }

    /** Between goals and face-offs everybody goes gently and leaves the ice alone. */
    public boolean gentle;
    static final float LO = 0.10f, HI = 0.40f;
    static final float WEAR = 0.42f;

    /** A skate has passed over here. */
    public void cut(float x, float z, float amount) {
        if (gentle) return;
        float a = amount * soft * WEAR;
        spread(x, z, a);
        spread(x + 0.45f, z, a * 0.45f);
        spread(x - 0.45f, z, a * 0.45f);
        spread(x, z + 0.45f, a * 0.45f);
        spread(x, z - 0.45f, a * 0.45f);
    }

    private void spread(float x, float z, float a) {
        int c = cell(x, z);
        worn[c] += (1 - worn[c]) * a;
    }

    /** How white the ice is here, smooth between squares; pools count as white. */
    public float white(float x, float z) {
        float u = U.clamp((x + w) / (2 * w) * GW - 0.5f, 0, GW - 1.001f), v = U.clamp((z + l) / (2 * l) * GL - 0.5f, 0, GL - 1.001f);
        int i = (int) u, j = (int) v, c = j * GW + i;
        float a = u - i, b = v - j;
        float r = (worn[c] * (1 - a) + worn[c + 1] * a) * (1 - b) + (worn[c + GW] * (1 - a) + worn[c + GW + 1] * a) * b;
        // A few cuts do nothing; where several have skated the ice is white, and there is an edge between the two.
        r = U.step(LO, HI, r);
        for (float[] p : pools) {
            float d = U.len(x - p[0], z - p[1]);
            if (d < p[2]) r = Math.max(r, U.sat((p[2] - d) * 2.5f));
        }
        return r;
    }

    /** One half at the edge of a pool, 1 a metre inside, 0 a metre outside. */
    public float pool(float x, float z) {
        float r = 0;
        for (float[] p : pools) r = Math.max(r, U.sat(0.5f + 0.5f * (p[2] - U.len(x - p[0], z - p[1]))));
        return r;
    }

    /** The mean whiteness of the way from a to b. */
    public float white(float ax, float az, float bx, float bz) {
        float s = 0;
        for (int i = 0; i <= 8; i++) s += white(U.mix(ax, bx, i / 8f), U.mix(az, bz, i / 8f));
        return s / 9;
    }

    /** How far a point lies inside the edge; below 0 outside. The way back in goes to n. */
    public float edge(float x, float z, float[] n) {
        float ax = U.abs(x), az = U.abs(z), cx = w - corner, cz = l - corner;
        float sx = x < 0 ? -1 : 1, sz = z < 0 ? -1 : 1;
        if (ax > cx && az > cz) {
            float dx = ax - cx, dz = az - cz, d = U.len(dx, dz);
            n[0] = -sx * dx / Math.max(d, 1e-4f);
            n[1] = -sz * dz / Math.max(d, 1e-4f);
            return corner - d;
        }
        if (w - ax < l - az) {
            n[0] = -sx;
            n[1] = 0;
            return w - ax;
        }
        n[0] = 0;
        n[1] = -sz;
        return l - az;
    }
}
