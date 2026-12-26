package gilt.sim;

import java.util.Random;

/** How a rival plays. It asks for the same things a finger can: a place to lean towards, and now and then a thrust. */
public class Brain {
    /** DRIFT hardly steers, HUNT chases, HOLD keeps the middle, RING circles the wall and dives, SLY waits for a mistake. */
    public static final int DRIFT = 0, HUNT = 1, HOLD = 2, RING = 3, SLY = 4;
    public final int style;
    /** 0 a beginner, 1 a master. */
    public final double skill;
    /** How well it saves its spin. Easier rivals must not wear themselves out, or a player who does nothing would win. */
    public double thrift;
    private final Random rnd;
    double aimX, aimY; private double think, wait, off, sinceDodge = 9, mood;
    boolean lean; private boolean rest;

    public Brain(int style, double skill, long seed) { this.style = style; this.skill = skill; thrift = skill; rnd = new Random(seed); wait = 1.6 + 1.5 * rnd.nextDouble() - skill; mood = rnd.nextDouble() * 6; }

    public void run(World w, int me, double dt) {
        Top t = w.tops[me];
        if (t.out || t.down) { t.steer = false; return; }
        think -= dt; wait -= dt; sinceDodge += dt; mood += dt;
        if (think <= 0) { think = 0.30 - 0.22 * skill + 0.05 * rnd.nextDouble(); decide(w, me, t); }
        t.steer = lean; t.tx = aimX; t.ty = aimY;
    }

    private void decide(World w, int me, Top t) {
        Top foe = null; double best = 9;
        for (int i = 0; i < w.tops.length; i++) {
            Top o = w.tops[i];
            if (i == me || o.out || o.down || friends(i, me)) continue;
            double d = Math.hypot(o.p[0] - t.p[0], o.p[1] - t.p[1]); if (d < best) { best = d; foe = o; }
        }
        lean = false;
        double x = t.p[0], y = t.p[1], a = Math.atan2(y, x), rim = w.dish.rim(a), r = Math.hypot(x, y), q = r / rim, out = (x * t.v[0] + y * t.v[1]) / (r + 1e-6);
        double safe = 0.80 - 0.35 * w.dish.gap(a);
        if (foe == null) { if (q > 0.5) go(0, 0); return; }
        // First, do not fall out.
        if (q > safe - 0.25 * Math.max(0, out) && out > 0.05 && rnd.nextDouble() < 0.35 + 0.65 * skill) {
            go(x * 0.2, y * 0.2);
            if (skill > 0.55 && q > 0.86 && out > 0.45 && wait < 0.4) thrust(t, -x, -y, 0.6);
            return;
        }
        double fx = foe.p[0], fy = foe.p[1], fr = Math.hypot(fx, fy), fq = fr / w.dish.rim(Math.atan2(fy, fx)), lead = Math.min(0.30, best * 0.55) * skill;
        double px = fx + foe.v[0] * lead, py = fy + foe.v[1] * lead, dx = px - x, dy = py - y, d = Math.hypot(dx, dy) + 1e-6;
        // Is it being thrust at?
        double cx = (foe.v[0] * -dx + foe.v[1] * -dy) / d;
        if (skill > 0.45 && cx > 0.75 && best < 0.14 && sinceDodge > 1.2 && rnd.nextDouble() < skill * (style == SLY ? 0.9 : style == HOLD ? 0.25 : 0.4)) {
            sinceDodge = 0; double side = (dx * y - dy * x) > 0 ? 1 : -1; double sx = -dy / d * side, sy = dx / d * side;
            go(x + sx * 0.09, y + sy * 0.09); if (wait < 0.8 && rnd.nextDouble() < 0.5) thrust(t, sx, sy, 0.45); return;
        }
        // How well a blow from here would carry the other over the rim.
        double push = (dx * fx + dy * fy) / (d * (fr + 0.01)), chance = push * fq + 0.5 * w.dish.gap(Math.atan2(py + dy, px + dx)) + (foe.life() < 0.3 ? 0.35 : 0);
        double rich = t.life() - foe.life();
        boolean strike = false;
        switch (style) {
            case DRIFT: if (rnd.nextDouble() < 0.15 + 0.3 * skill) go(px, py); else if (q > 0.6) go(0, 0); strike = rnd.nextDouble() < 0.05; break;
            case HUNT: go(px, py); strike = chance > 0.05 - 0.2 * rich || rnd.nextDouble() < 0.25; break;
            case HOLD: if (r > 0.035) go(0, 0); strike = best < 0.10 && chance > 0.0; break;
            case RING: {
                double hand = t.hand, b = a + hand * 0.75, k = w.dish.rim(b) * 0.50;
                if (best < 0.10 && push > 0.2) go(px, py); else go(Math.cos(b) * k, Math.sin(b) * k);
                strike = best < 0.17 && (push > 0.1 || q > 0.45 && rnd.nextDouble() < 0.4); break; }
            default: {
                boolean weak = rich > 0.12 || foe.life() < 0.35;
                if (weak || chance > 0.45) go(px, py); else if (best < 0.11) go(-dy / d * t.hand * 0.06, dx / d * t.hand * 0.06); else if (q > 0.5) go(x * 0.5, y * 0.5);
                strike = chance > (weak ? 0.1 : 0.42); }
        }
        // With the edge behind itself it makes for the middle, round the other.
        if (!strike && w.open(foe, t, null) > 0 && rnd.nextDouble() < 0.7 * skill) { double side = dx * y - dy * x > 0 ? 1 : -1; go(x * 0.3 - dy / d * side * 0.05, y * 0.3 + dx / d * side * 0.05); }
        // The better it plays, the more it keeps its strikes for a rival with the edge behind it.
        if (w.open(t, foe, null) > 0) strike |= rnd.nextDouble() < 0.4 + 0.6 * skill; else if (rnd.nextDouble() < 0.7 + 0.3 * skill) strike = false;
        // Leaning without a rest wears a top down, so a good player lets go whenever nothing is lost by it.
        if (t.strain > 1 - 0.75 * thrift && q < 0.6) rest = true; if (t.strain < 0.12 || q > safe) rest = false;
        if (rest) lean = false;
        if (strike && wait <= 0 && best < 0.08 + 0.10 * skill && t.life() > 0.10) {
            // No thrust that would carry itself over the edge as well.
            double after = q + 0.55 * (dx * x + dy * y) / (d * rim) * (w.dish.gap(Math.atan2(y + dy, x + dx)) > 0.3 ? 1.3 : 1);
            if (after > 1.0 && rnd.nextDouble() < skill) return;
            off = rnd.nextGaussian() * (0.42 - 0.36 * skill); double c = Math.cos(off), s = Math.sin(off);
            thrust(t, dx * c - dy * s, dx * s + dy * c, 0.45 + 0.55 * Math.min(1, skill * (0.8 + 0.4 * rnd.nextDouble()) + (chance > 0.4 ? 0.2 : 0)));
        }
    }

    /** Rivals leave each other alone; number 0 is always the player. */
    private static boolean friends(int a, int b) { return a > 0 && b > 0; }
    final void go(double x, double y) { lean = true; aimX = x; aimY = y; }
    final void thrust(Top t, double x, double y, double p) { double k = p / (Math.hypot(x, y) + 1e-9); t.thrust = true; t.thrustX = x * k; t.thrustY = y * k; wait = (2.6 - 1.5 * skill) * (0.8 + 0.5 * rnd.nextDouble()); }
}
