package sis.sim;

import java.util.Random;

/** Chooses what to stack and where, by trying ideas out on copies of the pile. */
public final class Brain {
    public static final int STEADY = 0, LEANER = 1, TALL = 2, HEAVY = 3, HASTY = 4;
    public int style, tries = 20;
    /** How unsteady the hand is. */
    public float shake = .05f;
    /** Chance of not thinking a move through. */
    public float careless = .1f;
    /** How much it likes to leave others awake for the next player. */
    public float rascal;
    /** Seconds it looks ahead. */
    public float ahead = 1.8f;
    public volatile boolean stop;
    /** Bells it wants to reach: place and height by turns, for checks. */
    public float[] bells;

    public static final class Plan { public int slot; public float x, a, lift; public double score = -1e9; }

    public Brain(int style, int tries, double shake, double careless) { this.style = style; this.tries = tries; this.shake = (float) shake; this.careless = (float) careless; rascal = style == LEANER ? 4 : style == HASTY ? 3 : style == HEAVY ? 2 : 0; }

    public Plan think(Pile p, int[] tray, Random r) {
        Plan best = new Plan();
        boolean rash = r.nextFloat() < careless;
        World w = p.world;
        float top = p.top(), lean = w.base.body.a;
        for (int t = 0; t < tries && !stop; t++) {
            Plan c = new Plan();
            do c.slot = r.nextInt(tray.length); while (tray[c.slot] < 0);
            Kind k = p.kinds[tray[c.slot]];
            // Later ideas are often near the best one so far.
            if (t > tries * 2 / 3 && best.score > -50) { c.slot = best.slot; k = p.kinds[tray[c.slot]]; c.x = best.x + (float) r.nextGaussian() * .12f; c.a = best.a + (float) r.nextGaussian() * .12f; }
            else { c.x = (r.nextFloat() * 2 - 1) * 1.75f; c.a = r.nextInt(5) < 3 ? 0 : r.nextInt(8) * (float) Math.PI / 4; }
            if (k.habit == Kind.UPRIGHT) c.a = 0;
            float y = w.landing(k.shape, c.x, top + k.shape.reach + .3f, c.a);
            if (y < w.base.body.y) continue;
            c.score = -y * .8 - Math.abs(c.x + lean * 5) * .4 + r.nextDouble() * .4;
            if (!rash) {
                Pile q = p.copy();
                int f = q.fallen[q.turn], me = q.turn;
                if (rascal > 0 && r.nextInt(3) == 0) c.lift = .5f + r.nextFloat() * .9f;
                Body b = q.drop(tray[c.slot], c.x, y + .06f + c.lift, c.a);
                float ha = b.a;
                for (int i = 0; i < (q.awake() > 0 ? ahead + 1.2f : ahead) * 60 && q.phase != Pile.READY && q.phase != Pile.OVER && !stop; i++) q.step();
                int lost = q.fallen[me] - f + count(q);
                double move = Math.abs(b.a - ha) + Math.abs(b.x - c.x) + b.speed(), tilt = Math.abs(q.world.base.body.a);
                c.score = -lost * 60 - move * 1.5 - tilt * 7 - q.top() * .35;
                if (bells != null) for (int i = 0; i < bells.length; i += 2) c.score += 5 * Math.min(bells[i + 1], q.topAt(bells[i], .3f));
                if (q.hush) { int up = 0; for (int i = 0; i < 3; i++) up += q.woke[i] - p.woke[i]; c.score -= 60 * up; }
                c.score += rascal * q.awake();
                if (style == LEANER) c.score += tilt * 13;
                if (style == TALL) c.score += q.top() * .75;
                if (style == HEAVY) c.score += b.mass * 1.6;
            }
            if (c.score > best.score) best = c;
        }
        if (best.score <= -1e8) { best.slot = 0; while (tray[best.slot] < 0) best.slot++; best.x = 0; }
        best.x += (float) r.nextGaussian() * shake;
        best.a += (float) r.nextGaussian() * shake * .6f;
        best.lift += .05f + (float) Math.abs(r.nextGaussian()) * shake * (style == HASTY ? 6 : 1.5f);
        return best;
    }

    private static int count(Pile q) { int n = 0; for (int i = 0; i < q.world.bodies.size(); i++) if (q.world.bodies.get(i).touchedGround) n++; return n; }
}
