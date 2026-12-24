package cut.sim;

/**
 * Flies a kite for a rival. It uses the same finger a person has: it imagines a few drags, plays each one forward in a copy of the
 * sky, and takes the one that ends best. Its character says what "best" means and how far ahead and how carefully it looks.
 */
public final class Pilot {
    /** Seconds between two thoughts, seconds looked ahead, how shaky its aim is, and how often it just idles, 0 to 1. */
    public float think = 0.25f, ahead = 0.7f, shaky = 0.1f, idle;
    /** 1 when the other side repeats itself: then even a dozing pilot looks sharp. */
    public float awake;
    /** What it wants: to hurt, not to be hurt, to be high (or low when negative), to get close. */
    public float bold = 1, wary = 1, high, near = 0.05f, strong = 1;
    /** How firmly it keeps to a plan: just below a kite that flies high, far above one that hides low. */
    public float plan;

    private static final int WAYS = 12;
    /** Below this the wind is too weak to follow anyone. */
    private static final float LOW = 7.5f;
    private final Duel copy;
    private float wait, rest, swap;
    private float nextX, nextY;
    private int seed;
    /** How fast each other kite's pull turns, as seen lately: someone who flies circles is easy to read. */
    private final float[] swing = new float[3], pulled = new float[3];

    public Pilot(int kites, int seed) {
        copy = new Duel(kites);
        this.seed = seed * 7919 + 17;
    }

    private float roll() {
        seed = seed * 1103515245 + 12345;
        return (seed >>> 8 & 0xffff) / 65536f;
    }

    public void fly(Duel d, int me, float dt) {
        Kite k = d.kites[me];
        for (int i = 0; i < d.kites.length; i++) {
            Kite o = d.kites[i];
            float to = o.hold && o.cx * o.cx + o.cy * o.cy > 0.02f ? (float) Math.atan2(o.cy, o.cx) : pulled[i];
            float by = dt > 0 ? Kite.clamp(Kite.wrap(to - pulled[i]) / dt, -9, 9) : 0;
            swing[i] += (by - swing[i]) * Math.min(1, dt * 1.6f);
            pulled[i] = to;
        }
        wait -= dt;
        rest -= dt;
        if (swap > 0 && (swap -= dt) <= 0) {
            k.cx = nextX;
            k.cy = nextY;
        }
        if (rest > 0) return;
        if (wait > 0) return;
        wait = (think + (Math.min(think, 0.25f) - think) * awake) * (0.8f + 0.4f * roll());
        if (roll() < idle * (1 - awake)) {
            // Looks at the clouds for a while.
            rest = 0.5f + roll();
            k.hold = false;
            return;
        }
        float best = -1e9f;
        int pick = -1;
        for (int c = 0; c <= WAYS * 2; c++) {
            float s = imagine(d, me, c);
            if (s > best) { best = s; pick = c; }
        }
        swap = 0;
        if (pick == WAYS * 2) {
            k.hold = false;
            return;
        }
        float a = (float) (Math.PI * 2 * (pick % WAYS) / WAYS) + (roll() - 0.5f) * 2 * shaky * (1 - 0.7f * awake);
        k.hold = true;
        k.cx = (float) Math.cos(a) * strong;
        k.cy = (float) Math.sin(a) * strong;
        if (pick >= WAYS) {
            nextX = -k.cx;
            nextY = -k.cy;
            swap = ahead * 0.4f;
        }
    }

    private float imagine(Duel d, int me, int c) {
        copy.set(d);
        Kite k = copy.kites[me];
        float a = (float) (Math.PI * 2 * (c % WAYS) / WAYS);
        k.hold = c < WAYS * 2;
        k.cx = k.hold ? (float) Math.cos(a) * strong : 0;
        k.cy = k.hold ? (float) Math.sin(a) * strong : 0;
        float mine = k.strands, theirs = 0;
        for (Kite o : copy.kites) if (o.team != k.team && !o.cut) theirs += o.strands;
        float h = 1 / 30f, close = 0;
        int steps = Math.round(ahead / h);
        for (int i = 0; i < steps; i++) {
            if (c >= WAYS && c < WAYS * 2 && i == (int) (steps * 0.4f)) { k.cx = -k.cx; k.cy = -k.cy; }
            for (int o = 0; o < copy.kites.length; o++) {
                Kite q = copy.kites[o];
                if (o == me || !q.hold) continue;
                float w = swing[o] * h, cw = (float) Math.cos(w), sw = (float) Math.sin(w), cx = q.cx;
                q.cx = cx * cw - q.cy * sw;
                q.cy = cx * sw + q.cy * cw;
            }
            copy.step(h);
        }
        float left = 0, s = 0, reach = 99, aim = 0, gap = 99;
        for (Kite o : copy.kites) {
            if (o.team == k.team || o.cut) continue;
            left += o.strands;
            float off = Math.abs(o.x - k.x) + Math.abs(o.y - k.y);
            if (off < gap) { gap = off; aim = o.y > LOW ? Math.max(LOW - 0.5f, o.y - 2.2f) : 13; }
            // How far my kite is from the bare part of their line.
            for (int i = 2; i < Kite.N; i++) {
                float from = o.ll[Kite.N - 1] - o.ll[i], dx = k.x - o.lx[i], dy = k.y - o.ly[i];
                float r = (float) Math.sqrt(dx * dx + dy * dy) + (from < o.glass() ? 1.5f : 0);
                if (r < reach) reach = r;
            }
        }
        s += bold * (theirs - left) * 4 - wary * (mine - k.strands) * 4;
        if (k.cut) s -= 4 * wary;
        s -= near * reach;
        s += high * (k.y - 10) * 0.05f;
        s -= plan * Math.abs(k.y - aim) * 0.05f;
        if (k.stun > 0) s -= 1.5f;
        if (k.y < d.ground + 1.6f) s -= 0.3f;
        return s;
    }
}
