package cut.sim;

/**
 * The fight. Where two lines cross they saw at each other. The glass-coated part of a line, the part near its kite, bites; the bare
 * thread below it bites half as well, and gives way sooner. A line only bites while it runs over the other one, so the faster kite wins
 * the touch, and a slack line gives instead of parting. So it pays to cross below the rival's glass; but the wind is weak low down, and
 * against a kite much lower than yours your own line is the stronger one.
 */
public final class Duel {
    public interface Ear {
        void crash(Kite k);
        /** One strand of k's line parted at this place, by the line of the other. */
        void strand(Kite k, Kite by, float x, float y, int left);
    }

    public static final float STEP = 1 / 120f;
    /** Strands lost each second to a full-speed line at its best. */
    public static final float BITE = 3.2f;

    /** Kites bump on the roofs at ground, and tire above top. */
    public float wide = 10, top = 19, ground = 3.4f;
    public final Kite[] kites;
    public Ear ear;
    /** A steady side wind and the gust that rolls through: strength, and the height it is at. */
    public float side, gust, gustY, gustTall = 2.2f, time;
    /** Strength of this place's gusts, and how long until the next. */
    public float gusts;
    /** A whirlwind: where it is, how wide, and how hard it turns; 0 for none. */
    public float whirl, whirlX, whirlY, whirlWide = 1.5f;

    /** For every pair i < j: do they cross, where, and how far from each kite. */
    public final boolean[] cross;
    public final float[] atX, atY, fromA, fromB, hurtA, hurtB;
    private final int n;

    public Duel(int n) {
        this.n = n;
        kites = new Kite[n];
        for (int i = 0; i < n; i++) kites[i] = new Kite();
        cross = new boolean[n * n];
        atX = new float[n * n];
        atY = new float[n * n];
        fromA = new float[n * n];
        fromB = new float[n * n];
        hurtA = new float[n * n];
        hurtB = new float[n * n];
    }

    public void set(Duel d) {
        wide = d.wide; top = d.top; ground = d.ground; side = d.side; gust = d.gust; gustY = d.gustY; gustTall = d.gustTall; time = d.time; gusts = d.gusts; whirl = d.whirl; whirlX = d.whirlX; whirlY = d.whirlY; whirlWide = d.whirlWide;
        for (int i = 0; i < n; i++) {
            kites[i].set(d.kites[i]);
            System.arraycopy(d.kites[i].ll, 0, kites[i].ll, 0, Kite.N);
        }
        System.arraycopy(d.cross, 0, cross, 0, n * n);
        System.arraycopy(d.fromA, 0, fromA, 0, n * n);
        System.arraycopy(d.fromB, 0, fromB, 0, n * n);
    }

    /** Gusts come at set times and heights, always the same way in the same place. */
    void blow(float dt) {
        time += dt;
        if (whirl != 0) {
            whirlX = wide * (0.5f + 0.27f * (float) Math.sin(time * 0.31f));
            whirlY = ground + 5 + (top - ground - 6) * (0.5f + 0.42f * (float) Math.sin(time * 0.47f + 1));
        }
        if (gusts == 0) return;
        float p = time / 7, i = (float) Math.floor(p), f = p - i;
        int k = (int) i;
        float s = (float) Math.sin(Math.PI * Math.min(1, f * 1.6f));
        gust = s * s * gusts * (k % 3 == 1 ? -1 : 1);
        gustY = ground + 4 + (top - ground - 5) * ((k * 5 % 7) / 6f);
    }

    private float turning(float x, float y) {
        float ax = x - whirlX, ay = y - whirlY, d = (ax * ax + ay * ay) / (whirlWide * whirlWide);
        return d > 6 ? 0 : whirl * (float) Math.exp(-d) * 1.6f / whirlWide;
    }

    public float windX(float x, float y) {
        float d = (y - gustY) / gustTall, w = side;
        if (gust != 0) w += gust * (float) Math.exp(-d * d);
        if (whirl != 0) w -= turning(x, y) * (y - whirlY);
        return w;
    }

    public float windY(float x, float y) { return whirl == 0 ? 0 : turning(x, y) * (x - whirlX); }
    void crashed(Kite k) { if (ear != null) ear.crash(k); }

    public void step(float dt) {
        blow(dt);
        for (int i = 0; i < n; i++) kites[i].step(this, dt);
        for (int i = 0; i < n; i++) for (int j = i + 1; j < n; j++) if (kites[i].team != kites[j].team) saw(i, j, dt);
    }

    private float hitX, hitY, hitA, hitB;

    /** Finds where two lines cross, nearest to the first one's kite. */
    private boolean meet(Kite a, Kite b) {
        for (int i = Kite.N - 1; i > 0; i--) {
            float x1 = a.lx[i - 1], y1 = a.ly[i - 1], x2 = a.lx[i], y2 = a.ly[i], rx = x2 - x1, ry = y2 - y1;
            for (int j = Kite.N - 1; j > 0; j--) {
                float x3 = b.lx[j - 1], y3 = b.ly[j - 1], sx = b.lx[j] - x3, sy = b.ly[j] - y3;
                float den = rx * sy - ry * sx;
                if (Math.abs(den) < 1e-7f) continue;
                float t = ((x3 - x1) * sy - (y3 - y1) * sx) / den, u = ((x3 - x1) * ry - (y3 - y1) * rx) / den;
                if (t < 0 || t > 1 || u < 0 || u > 1) continue;
                hitX = x1 + rx * t;
                hitY = y1 + ry * t;
                hitA = a.ll[Kite.N - 1] - (a.ll[i - 1] + (a.ll[i] - a.ll[i - 1]) * t);
                hitB = b.ll[Kite.N - 1] - (b.ll[j - 1] + (b.ll[j] - b.ll[j - 1]) * u);
                return true;
            }
        }
        return false;
    }

    /** How well a line bites this far from its kite. */
    public static float glass(Kite k, float from) { return Kite.clamp((k.glass() + 0.5f - from) * 2, 0.5f, 1); }
    /** How easily it parts there. */
    public static float bare(Kite k, float from) { return 1.15f - 0.55f * Kite.clamp((k.glass() + 0.5f - from) * 2, 0, 1); }

    /** A long pull one way cuts; rubbing to and fro on the spot hardly does. */
    private static void stroke(Kite k, float by) {
        if (k.run * by < 0) k.run = 0;
        k.run += by;
    }

    static float draw(Kite k) { return k.firm * (0.12f + 1.2f * Kite.clamp((Math.abs(k.run) - 0.9f) / 2.8f, 0, 1)); }

    private void saw(int i, int j, float dt) {
        int p = i * n + j;
        Kite a = kites[i], b = kites[j];
        hurtA[p] = hurtB[p] = 0;
        if (a.cut || b.cut || !meet(a, b)) {
            cross[p] = false;
            return;
        }
        if (!cross[p]) a.run = b.run = 0; else {
            float ra = Math.min(Math.abs(hitA - fromA[p]) / dt, a.speed() * 1.1f), rb = Math.min(Math.abs(hitB - fromB[p]) / dt, b.speed() * 1.1f);
            stroke(a, hitA - fromA[p]);
            stroke(b, hitB - fromB[p]);
            float over = a.lift / b.lift;
            hurtB[p] = BITE * over * draw(a) * ra / 12 * a.bite * glass(a, hitA) * bare(b, hitB) * (0.45f + 0.55f * b.taut) / b.tough;
            hurtA[p] = BITE / over * draw(b) * rb / 12 * b.bite * glass(b, hitB) * bare(a, hitA) * (0.45f + 0.55f * a.taut) / a.tough;
            hurt(b, a, hurtB[p] * dt);
            hurt(a, b, hurtA[p] * dt);
        }
        cross[p] = true;
        atX[p] = hitX;
        atY[p] = hitY;
        fromA[p] = hitA;
        fromB[p] = hitB;
    }

    private void hurt(Kite k, Kite by, float much) {
        int was = (int) Math.ceil(k.strands);
        k.strands -= much;
        int now = Math.max(0, (int) Math.ceil(k.strands));
        if (now < was) {
            if (now == 0) {
                k.cut = true;
                k.strands = 0;
            }
            if (ear != null) ear.strand(k, by, hitX, hitY, now);
        }
    }
}
