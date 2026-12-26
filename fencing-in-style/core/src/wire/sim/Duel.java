package wire.sim;

/** The rules: two fencers on a shelf, first to so many touches. */
public final class Duel {
    public static final float BODY = 0.13f, NEAR = 1.02f, DT = 1 / 120f;
    public static final int READY = 0, FIGHT = 1, POINT = 2, OVER = 3;
    /** What just happened, for sounds, pictures and rivals that watch. */
    public static final int E_WIND = 1, E_LEAP = 2, E_HIT = 3, E_BOTH = 4, E_PARRY = 5, E_SHORT = 6, E_FEINT = 7, E_HOP = 8, E_FALL = 9, E_SWISH = 10, E_FIGHT = 11, E_RESET = 12, E_OVER = 13;

    public interface Watcher { void event(int kind, int who); }

    public final Fencer[] f = {new Fencer(0), new Fencer(1)};
    public int phase = READY; public float t;
    public int goal = 5;
    /** The shelf reaches from left to right; it can be cut shorter on either side. */
    public float left = -3.4f, right = 3.4f;
    /** Who scored last: 0, 1, or 2 for both. */
    public int last = -1; public boolean fell;
    public double clock;
    /** A shelf that rocks: how far it leans now (in radians), and how far it can. Everything on it slides a little downhill. */
    public float slope, rocks;
    /** The score is only for practice, or a game of single touches. */
    public float startGap = 1.75f;
    /** Seconds without a touch. */
    public float quiet;
    /** How often each has tried a parry, or, twice at most, taken a lunge back: signs of thought. */
    public final int[] thought = {0, 0}; private final int[] fakes = {0, 0};
    /** Why the last touch landed, seen from the one who was touched, and since when that was so. */
    public int why = -1; public double whyAt;
    public static final int PARRIED = 0, MISSED = 1, FOOLED = 2, EARLY = 3, LINE = 4, LATE = 5, CORNERED = 6, HOPPED = 7, STOOD = 8, BOTH = 9, EDGE = 10, WALKED = 11, BACKED = 12, DOWN = 13, TARDY = 14, WHYS = 15;
    private final double[] sinceAct = {0, 0}, feinted = {-9, -9}, came = {-9, -9}, went = {-9, -9}, moved = {-9, -9};
    public Watcher watch;
    private final int[] was = {0, 0};
    private float pending = -1; private int pendingBy;

    public Duel(Kit a, Kit b) { f[0].kit = a; f[1].kit = b; start(); }
    public float gap() { return f[1].body() - f[0].body(); }
    public void start() {
        float m = (left + right) / 2, h = Math.min(startGap, (right - left) / 2 - 0.35f); f[0].place(m - h); f[1].place(m + h);
        phase = READY; t = 0; pending = -1; was[0] = was[1] = 0; quiet = 0;
    }
    private void say(int k, int who) { if (watch != null) watch.event(k, who); }

    public void step() {
        t += DT; clock += DT;
        if (phase == READY) { if (t > 0.7f) { phase = FIGHT; t = 0; say(E_FIGHT, 0); } return; }
        if (rocks > 0) slope = rocks * (float) Math.sin(clock * 0.95);
        if (phase == POINT) { settle(); if (over() ? t > 1.5f : t > (fell ? 0.9f : 1.3f) && home()) { if (over()) { phase = OVER; t = 0; say(E_OVER, winner()); } else { start(); say(E_RESET, 0); } } return; }
        if (phase == OVER) { settle(); return; }
        quiet += DT;
        for (Fencer a : f) a.step(DT, this);
        for (int i = 0; i < 2; i++) {
            Fencer a = f[i];
            if (a.act == Fencer.GUARD && a.v * a.dir > 0.4f) came[i] = clock; if (a.act == Fencer.GUARD && a.v * a.dir < -0.25f) went[i] = clock;
            if (a.act != was[i]) {
                sinceAct[i] = clock;
                if (a.act == Fencer.WIND) say(E_WIND, i); else if (a.act == Fencer.THRUST) say(E_LEAP, i); else if (a.act == Fencer.RECOVER && !a.stopped) say(E_SHORT, i);
                else if (a.act == Fencer.PARRY) { moved[i] = clock; thought[i]++; say(E_SWISH, i); } else if (a.act == Fencer.HOP) { moved[i] = clock; say(E_HOP, i); } else if (was[i] == Fencer.WIND && a.act == Fencer.GUARD) { if (fakes[i]++ < 2) thought[i]++; feinted[i] = clock; say(E_FEINT, i); }
                was[i] = a.act;
            }
        }
        // Blades first: at close quarters the point is there before the bodies touch.
        for (int i = 0; i < 2 && phase == FIGHT; i++) meet(i);
        if (phase != FIGHT) return;
        bump(); edges();
        if (phase != FIGHT) return;
        if (pending >= 0) { pending += DT; if (pending > 0.05f) touch(pendingBy); }
    }

    /** Two bodies can't be in one place, and a step stops at the end of the shelf. */
    private void bump() {
        float over = NEAR - gap();
        if (over > 0) {
            Fencer a = f[0], b = f[1]; float pa = 0.5f, pb = 0.5f;
            if (a.v > 0 && b.v >= 0) { pa = 1; pb = 0; } else if (b.v < 0 && a.v <= 0) { pa = 0; pb = 1; }
            a.x -= over * pa; b.x += over * pb; if (a.v > 0) a.v = 0; if (b.v < 0) b.v = 0;
        }
        for (Fencer a : f) if (a.act != Fencer.HOP && a.act != Fencer.FALL) {
            if (a.x < left) { a.x = left; if (a.v < 0) a.v = 0; } if (a.x > right) { a.x = right; if (a.v > 0) a.v = 0; }
        }
    }
    private void edges() {
        for (int i = 0; i < 2; i++) { Fencer a = f[i]; if (a.act == Fencer.HOP && (a.x < left - 0.12f || a.x > right + 0.12f)) { a.go(Fencer.FALL); fell = true; why = EDGE; whyAt = clock; point(1 - i); say(E_FALL, i); return; } }
    }

    private void meet(int i) {
        Fencer a = f[i], b = f[1 - i];
        if (a.act != Fencer.THRUST || a.stopped) return;
        float tip = gap() - a.kit.arm - BODY; if (tip > 0) return;
        a.stopped = true; a.met = a.out;
        if (b.covers() && b.line == a.line) {
            a.go(Fencer.OPEN); a.sinceClash = b.sinceClash = 0; b.go(Fencer.GUARD); b.chance = 0.55f; was[i] = Fencer.OPEN; was[1 - i] = Fencer.GUARD; sinceAct[i] = clock; say(E_PARRY, 1 - i); return;
        }
        a.sinceHit = 0;
        if (pending >= 0) { touch(2); return; }
        pending = 0; pendingBy = i;
    }
    private void touch(int who) {
        pending = -1; fell = false;
        // At the last point for both, a touch on both sides counts for nobody, as in real epee.
        if (who == 2 && f[0].score == goal - 1 && f[1].score == goal - 1) { last = 3; why = BOTH; whyAt = clock; phase = POINT; t = 0; f[0].go(Fencer.STRUCK); f[1].go(Fencer.STRUCK); say(E_BOTH, 1); return; }
        reason(who); point(who); if (who == 2) { f[0].go(Fencer.STRUCK); f[1].go(Fencer.STRUCK); } else f[1 - who].go(Fencer.STRUCK);
        say(who == 2 ? E_BOTH : E_HIT, who == 2 ? 0 : who);
    }
    /** What the one who was touched was doing decides the reason. */
    private void reason(int who) {
        if (who == 2) { why = BOTH; whyAt = clock; return; }
        Fencer a = f[who], b = f[1 - who]; int i = 1 - who; whyAt = sinceAct[i]; float room = i == 0 ? b.x - left : right - b.x;
        switch (b.act) {
            case Fencer.OPEN: why = PARRIED; break;
            case Fencer.RECOVER: why = MISSED; break;
            case Fencer.PARRY: if (b.covers() && b.line == a.line) why = TARDY; else if (b.covers()) { why = b.line == Fencer.LOW ? DOWN : LINE; whyAt = clock; } else why = feinted[who] > sinceAct[i] - 0.45 && feinted[who] - sinceAct[i] < 0.6 ? FOOLED : EARLY; break;
            case Fencer.HOP: why = HOPPED; break;
            case Fencer.WIND: case Fencer.THRUST: why = LATE; whyAt = Math.max(whyAt, sinceAct[who]); break;
            default: why = a.riposte ? PARRIED : room < 0.30f ? CORNERED : clock - feinted[who] < 1.1 && moved[i] > feinted[who] - 0.45 ? FOOLED : b.v * b.dir > 0.25f ? WALKED : went[i] > clock - 0.45 && went[i] >= came[i] ? BACKED : came[i] > clock - 0.30 ? WALKED : STOOD; whyAt = why == FOOLED ? feinted[who] : sinceAct[who];
        }
    }
    private void point(int who) { last = who; if (who != 1) f[0].score++; if (who != 0) f[1].score++; phase = POINT; t = 0; pending = -1; quiet = 0; }
    private void settle() {
        for (int i = 0; i < 2; i++) { Fencer a = f[i]; a.t += DT; a.sinceHit += DT; a.sinceClash += DT; if (t < (fell ? 0.9f : 1.3f) || over()) a.v = 0; if (a.act == Fencer.THRUST || a.act == Fencer.WIND || a.act == Fencer.RECOVER || a.act == Fencer.OPEN) { if (t > 0.35f) a.out = Math.max(0, a.out - DT * (0.2f + a.out * 5)); } }
    }
    /** After a touch both walk back to where they began. */
    private boolean home() {
        float m = (left + right) / 2, h = Math.min(startGap, (right - left) / 2 - 0.35f); boolean there = true;
        for (int i = 0; i < 2; i++) { Fencer a = f[i]; float goal = i == 0 ? m - h : m + h, d = goal - a.x; if (a.act != Fencer.GUARD) { if (a.act == Fencer.FALL) a.x = i == 0 ? left + 0.1f : right - 0.1f; a.go(Fencer.GUARD); a.running = false; } if (fell && i == 1 - last && t < 1.65f) { a.v = 0; there = false; continue; } a.out = Math.max(0, a.out - DT * 3); float v = Math.max(-2.3f, Math.min(2.3f, d * 6)); a.v += Math.max(-14 * DT, Math.min(14 * DT, v - a.v)); a.x += a.v * DT; if (Math.abs(d) > 0.03f) there = false; }
        return there || t > 4;
    }
    /** Cuts the pause after a touch short. */
    public void hurry() { if (phase == POINT && t < 1.0f && !over()) t = 1.0f; }
    public boolean over() { int a = f[0].score, b = f[1].score; return Math.max(a, b) >= goal && a != b; }
    /** Ends it here, when a lesson is learnt. */
    public void stop() { phase = OVER; t = 0; say(E_OVER, 0); }
    public int winner() { return f[0].score > f[1].score ? 0 : 1; }
}
