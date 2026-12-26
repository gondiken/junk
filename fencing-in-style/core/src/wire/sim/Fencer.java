package wire.sim;

/** One fencer in a duel. Everything here follows from the orders it is given; nothing is left to chance. */
public final class Fencer {
    public static final int GUARD = 0, WIND = 1, THRUST = 2, RECOVER = 3, PARRY = 4, OPEN = 5, HOP = 6, FALL = 7, STRUCK = 8;
    public static final int HIGH = 0, LOW = 1;

    public final int side;
    /** 1 looks to the right, -1 to the left. */
    public final int dir;
    public Kit kit;
    /** Where the body is on guard, and how far a lunge has carried it forward from there. */
    public float x, v, out;
    public int act; public float t;
    public int line;
    /** The length and the time of the lunge now going on. */
    public float far, fast, wind;
    public boolean running, riposte, stopped;
    /** Seconds left in which the next lunge starts at once, after a parry that met a blade. */
    public float chance;
    /** The place this fencer steps towards, and its pace, 0 to 1. */
    public float want; public float pace = 1;
    /** Time since the point of this blade last touched the rival's body or blade, for the drawing. */
    public float sinceHit = 9, sinceClash = 9, sinceFeint = 9;
    /** This lunge reached nothing: getting back from it takes longer, and the other may use that. */
    public boolean missed; private static final float LONG = 1.45f;
    /** How far this lunge got when it met something. */
    public float met;
    public int score;
    float hopFrom;

    Fencer(int side) { this.side = side; dir = side == 0 ? 1 : -1; }

    public float body() { return x + dir * out; }
    public boolean covers() { return act == PARRY && t < kit.cover || touched && free(); }
    /** A finger has just come down and may turn out to be a parry; it counts as one already. */
    public boolean touched;
    /** The blade is somewhere useless: a lunge can come in now. */
    public boolean exposed() { return act == OPEN || act == RECOVER && t < back() * 0.85f || act == PARRY && t >= kit.cover || act == HOP; }
    /** Seconds it takes to get back on guard after a lunge. */
    public float back() { return kit.recover * (running ? 1.35f : missed ? LONG : 1); }
    public boolean free() { return act == GUARD || act == PARRY && t >= kit.cover + kit.stray; }

    void go(int a) { act = a; t = 0; }
    void place(float at) { x = want = at; v = out = 0; go(GUARD); chance = 0; running = riposte = stopped = false; line = HIGH; pace = 1; }

    // ---- Orders -------------------------------------------------------------------------------------------------------
    /** Begins a lunge. Says whether it could. */
    public boolean lunge(int l, boolean run) {
        boolean quick = chance > 0 && (act == GUARD || act == PARRY);
        if (!quick && !free()) return false;
        riposte = quick; running = run && !quick; line = l; stopped = false; met = -1;
        wind = quick ? 0.12f : run ? kit.wind + 0.10f : kit.wind;
        // Steps already going forward carry into the lunge.
        float carry = Math.max(0, v * dir) * 0.09f;
        far = run ? 1.75f : kit.leap + carry; fast = run ? 0.42f : 0.15f + carry * 0.1f;
        chance = 0; go(WIND); return true;
    }
    /** The answer after a parry begins at the first touch; the way the finger then goes chooses its line. */
    public void aim(int l) { if (riposte && act == WIND) line = l; }
    /** Takes a lunge back before the leap. */
    public boolean feint() {
        if (act != WIND || riposte) return false;
        go(GUARD); sinceFeint = 0; return true;
    }
    /** A parry whose finger came down some time ago. */
    public boolean parry(int l, float ago) { if (!parry(l)) return false; t = Math.min(0.12f, ago); return true; }
    public boolean parry(int l) {
        boolean late = act == OPEN && t > 0.24f || act == RECOVER && t > back() * 0.80f;
        if (!free() && !late) return false;
        line = l; go(PARRY); return true;
    }
    /** Turns a parry that has just begun to the other line. */
    public void turn(int l) { if (act == PARRY && t < 0.16f) line = l; }
    /** Withdraws a parry that turned out to be the start of another movement of the finger. */
    public void unparry() { if (act == PARRY && t < 0.13f) go(GUARD); }
    public boolean hop() {
        if (!free()) return false;
        hopFrom = x; go(HOP); chance = 0; return true;
    }

    static float ease(float a) { a = Math.max(0, Math.min(1, a)); return a * a * (3 - 2 * a); }

    void step(float dt, Duel d) {
        t += dt; sinceHit += dt; sinceClash += dt; sinceFeint += dt; chance = Math.max(0, chance - dt);
        float limit = 0;
        switch (act) {
            case GUARD: limit = 1; out = Math.max(0, out - dt * 3); break;
            case WIND: limit = running ? 0 : 0.35f; if (t >= wind) { go(THRUST); v = 0; } break;
            case THRUST:
                if (!stopped) out = far * ease2(t / fast);
                if (t >= fast + 0.05f) { missed = !stopped; go(RECOVER); }
                break;
            case RECOVER: case OPEN: {
                float n = act == OPEN ? 0.62f : back();
                if (running) { x += dir * out; out = 0; running = false; missed = true; }
                if (t > n * 0.42f) out = Math.max(0, out - dt * (0.3f + out * 8));
                limit = t > n * 0.7f ? 0.5f : 0;
                if (t >= n) { go(GUARD); }
                break;
            }
            case PARRY: limit = t < kit.cover ? 0.55f : 0.75f; out = Math.max(0, out - dt * 2.5f); if (t >= kit.cover + kit.stray) go(GUARD); break;
            case HOP: {
                float a = Math.min(1, t / 0.30f); x = hopFrom - dir * 1.05f * (1 - (1 - a) * (1 - a)); want = x; v = 0; out = 0;
                if (t >= 0.44f) go(GUARD); break;
            }
            default: v *= 1 - Math.min(1, dt * 8);
        }
        if (act == HOP || act == FALL || act == STRUCK) return;
        float top = kit.speed * limit * pace, need = (want - x) * 9; if (dir * need < 0) top *= 1.08f;
        need = Math.max(-top, Math.min(top, need)); float a = 15 * dt; v += Math.max(-a, Math.min(a, need - v)); x += v * dt; if (d.slope != 0) { float s = d.slope * dt * 4.5f; x += s; want += s; }
    }
    /** Fast at once and stopping late, as a leg that straightens. */
    static float ease2(float a) { a = Math.max(0, Math.min(1, a)); return 1 - (1 - a) * (1 - a) * (1 - 0.35f * a); }
}
