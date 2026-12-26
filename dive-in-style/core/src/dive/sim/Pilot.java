package dive.sim;

/** Plays a dive by the same finger as a person: rivals, partners and the test players. */
public final class Pilot {
    public final Dive dive;
    private final Dive ahead;
    /** The half turns wanted, how strong a leap, and how wrong the moment of opening is, in seconds of the finger. */
    public int want;
    public float power, late;
    public int twists;
    private int phase;
    private float lastPower;
    /** Waits this long before the leap. */
    public float wait = 0.5f;
    private float due = -1, over;
    private int looks;

    public Pilot(Dive dive) {
        this.dive = dive;
        ahead = new Dive(dive.spot);
    }

    /** The most half turns that can be finished with some time to spare. */
    public static int most(Spot s, int start, float power, float whirl, float spare) {
        int best = 0;
        for (int k = 0; k < 12 && k < best + 3; k++) {
            Dive d = new Dive(s);
            d.whirl = whirl;
            d.begin(start);
            Pilot p = new Pilot(d);
            p.want = k;
            p.power = power;
            p.wait = 0;
            float open = 0;
            for (int i = 0; i < 1200 && d.entry < 0; i++) {
                p.step(1 / 60f);
                d.step(1 / 60f);
                if (d.state == Dive.AIR) open = d.hold ? 0 : open + 1 / 60f;
            }
            if (d.entry >= Dive.CLEAN && open >= spare && Math.round((d.roll - d.from) / Math.PI) >= k) best = k;
        }
        return best;
    }

    public void step(float dt) {
        Dive d = dive;
        if (d.state == Dive.READY) {
            if (d.t > wait) d.press();
            lastPower = 0;
            return;
        }
        if (d.state == Dive.LOAD) {
            if (d.power >= power - 0.01f || d.power < lastPower && d.t > 0.8f) d.release();
            lastPower = d.power;
            return;
        }
        if (d.state != Dive.AIR) return;
        if (phase == 0 && d.t > 0.20f) {
            phase = 1;
            d.foresee(ahead);
            // Nothing to add: stays open.
            if (Math.round((ahead.roll - d.from) / Math.PI) >= want && Math.abs(Dive.crooked(ahead.roll)) < 0.5f) phase = 3;
            else d.press();
        }
        if (phase == 1) {
            float rate = d.push / 0.052f - d.push / 0.21f;
            // Looks again every few steps; between, the turn goes on as it did.
            if (looks++ % 4 == 0) {
                d.foresee(ahead);
                over = ahead.roll - (d.from + want * (float) Math.PI);
            } else over += rate * dt;
            if (due < 0 && over + rate * Math.max(0, -late) >= 0) due = Math.max(0, late);
            if (due >= 0) {
                due -= dt;
                if (due <= 0) {
                    d.release();
                    phase = 2;
                }
            }
        }
        if ((phase == 2 || phase == 3) && twists > 0 && d.body.inertia > 0.15f && d.twistLeft <= 0 && d.left() > 0.55f) {
            if (d.twist()) twists--;
        }
    }
}
