package wax.sim;

/**
 * The wind over one cloth of sea. It comes from the top of the screen and swings slowly; gusts and lulls are patches that
 * travel down with it, and sails and islands leave a lee behind them. Nothing in it is left to chance.
 * North is +y, angles run clockwise from north.
 */
public final class Wind {
    /** One travelling patch: strength is a share of the base wind, negative for a lull. */
    public static final class Gust {
        public float x, y, rx, ry, strength;
        float x0, phase;
        int id;
    }

    /** A lee: a cone of slowed air from (x, y) along the unit vector (ax, ay). */
    public static final class Lee {
        public float x, y, ax, ay = -1, length, width, spread, strength;
        public Object owner;
    }

    public final float base, swing, period;
    public final Gust[] gusts;
    public final Lee[] lees;
    public int leeCount;
    private final float top, span, side;
    private float time;
    /** On open water without a course the gusts are spread round this place, however far it goes. */
    public boolean open;
    public float eyeX, eyeY;

    /** Result of the last call to at(): the air's velocity, its speed and how much of it a lee takes. */
    public float vx, vy, speed, lee;

    public Wind(float base, float swingDegrees, float period, int gustCount, float gustStrength, Course c, int seed) {
        this.base = base;
        this.swing = swingDegrees * U.PI / 180;
        this.period = period;
        top = c.top + 34;
        span = c.top - c.bottom + 68;
        side = c.side;
        gusts = new Gust[gustCount];
        for (int i = 0; i < gustCount; i++) {
            Gust g = gusts[i] = new Gust();
            g.id = seed * 31 + i;
            // Lanes are shared out so that both sides of the course get their gusts.
            g.x0 = (((i * 0.618f + U.hash(seed)) % 1) * 2 - 1) * side * 0.80f;
            g.phase = (i + 0.35f * U.hash(g.id + 7)) / gustCount * span;
            boolean lull = i % 4 == 3;
            g.rx = 13 + 9 * U.hash(g.id + 1);
            g.ry = 16 + 10 * U.hash(g.id + 2);
            g.strength = lull ? -0.55f * gustStrength : gustStrength * (0.8f + 0.4f * U.hash(g.id + 3));
        }
        lees = new Lee[12];
        for (int i = 0; i < lees.length; i++) lees[i] = new Lee();
        for (Course.Island l : c.islands) {
            Lee e = lees[leeCount++];
            e.x = l.x;
            e.y = l.y;
            e.length = l.r * 7;
            e.width = l.r * 0.95f;
            e.spread = 0.05f;
            e.strength = 0.75f;
            e.owner = l;
        }
        set(0);
    }

    public void set(float t) {
        time = t;
        for (Gust g : gusts) {
            if (open) {
                float wide = 110, tall = 170, x = g.x0 / 0.8f / side * 55 - eyeX, y = g.phase / span * tall - t * base * 0.62f - eyeY;
                g.x = eyeX + x - (float) Math.floor(x / wide + 0.5f) * wide;
                g.y = eyeY + y - (float) Math.floor(y / tall + 0.5f) * tall;
                continue;
            }
            float d = g.phase + t * base * 0.62f;
            int lap = (int) Math.floor(d / span);
            g.y = top - (d - lap * span);
            g.x = U.clamp(g.x0 + (U.hash(g.id + lap * 17) - 0.5f) * 30, -side, side) + U.sin(angle()) * 0;
        }
    }

    /** Where the wind comes from, before gusts bend it. */
    public float angle() { return swing * U.sin(time * 2 * U.PI / period + 0.6f); }

    public Lee add(Object owner) {
        Lee e = lees[leeCount++];
        e.owner = owner;
        e.strength = 0;
        return e;
    }

    public void at(float x, float y, Object self) {
        float s = 1, a = angle();
        for (Gust g : gusts) {
            float dx = (x - g.x) / g.rx, dy = (y - g.y) / g.ry, r = dx * dx + dy * dy;
            if (r >= 1) continue;
            float f = (1 - r) * (1 - r);
            s += g.strength * f;
            // A gust fans out where it lands on the water.
            a -= dx * f * g.strength * 1.1f;
        }
        float keep = 1;
        for (int i = 0; i < leeCount; i++) {
            Lee e = lees[i];
            if (e.owner == self || e.strength <= 0) continue;
            float dx = x - e.x, dy = y - e.y, d = dx * e.ax + dy * e.ay;
            if (d < -1 || d > e.length) continue;
            float w = e.width + e.spread * d, q = (dx * e.ay - dy * e.ax) / w;
            float f = e.strength * U.exp(-q * q) * (1 - d / e.length) * U.sat((d + 1) / 2);
            keep *= 1 - f;
        }
        s = Math.max(0.12f, s) * keep;
        lee = 1 - keep;
        speed = base * s;
        vx = -U.sin(a) * speed;
        vy = -U.cos(a) * speed;
    }
}
