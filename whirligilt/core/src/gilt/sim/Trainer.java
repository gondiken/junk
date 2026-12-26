package gilt.sim;

/** The coach's own top in a lesson: it does one thing only, so that one idea can be practised on it. */
public final class Trainer extends Brain {
    /** STROLL wanders between the middle and the edge, STALK strikes only while the other has the edge behind it, ROUND leans all the time along a circle and never strikes. */
    public static final int STROLL = 0, STALK = 1, ROUND = 2;
    private final int kind; private double time, red; private final double start;
    /** How long STALK waits before it strikes, in seconds. */
    public double patience = 2;
    /** How far inside the other STALK keeps, in metres. */
    public double arm = 0.05;
    /** STROLL keeps about this direction from the middle when it is set. */
    public double around = Double.NaN;

    public Trainer(int kind, long seed) { super(DRIFT, 0.3, seed); this.kind = kind; start = seed % 7 * 0.9; }

    @Override public void run(World w, int me, double dt) {
        Top t = w.tops[me], foe = w.tops[0]; if (t.out || t.down) { t.steer = false; return; }
        time += dt; lean = false; double a = Math.atan2(t.p[1], t.p[0]);
        if (kind == STROLL) {
            // Out towards the edge, along it for a while, and back.
            double b = Double.isNaN(around) ? start + me * 2.4 + time * 0.55 * t.hand : around + 0.45 * Math.sin(time * 0.9 + start), k = 0.42 + 0.30 * Math.sin(time * 1.15 - 0.6 + me); go(Math.cos(b) * w.dish.rim(b) * k, Math.sin(b) * w.dish.rim(b) * k);
        } else if (kind == ROUND) { double b = a + t.hand * 0.6, k = w.dish.rim(b) * 0.55; go(Math.cos(b) * k, Math.sin(b) * k); }
        else {
            double dx = foe.p[0] - t.p[0], dy = foe.p[1] - t.p[1], d = Math.hypot(dx, dy) + 1e-9;
            if (w.open(t, foe, null) > 0) { red += dt; if (red > patience && d < 0.13) { red = 0; thrust(t, dx, dy, 1); return; } } else red = Math.max(0, red - dt * 0.5);
            // Shoves it outwards from the side of the middle.
            double f = Math.hypot(foe.p[0], foe.p[1]) + 1e-9, near = Math.max(0, f - arm); go(foe.p[0] / f * near, foe.p[1] / f * near);
        }
        t.steer = lean; t.tx = aimX; t.ty = aimY;
    }
}
