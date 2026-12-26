package cut.game;

import cut.sim.Duel;
import cut.sim.Kite;

/** Watches one kite's life and says in a few words why it, or the rival's, was cut; only what was really so. */
final class Why {
    static final int NONE = 0, OVER = 1, LOW = 2, HELD = 3, THEY_ABOVE = 4, READ = 5, THEY_LOW = 6, ALL = 7;
    static final String[] WORDS = {null, "You came from above", "You cut them low down", "You held on too long", "They were above you", "They knew your moves", "They cut you low down"};
    /** For each reason a kite was lost: the lesson that helps, and what the coach says. */
    static final int[] LESSON = {0, 0, 0, Drill.LETGO, Drill.WHEN, Drill.READ, Drill.LETGO};
    static final String[][] TIP = {null, null, null, {"When they cut you,", "let go for a moment."}, {"They are above you?", "Climb before you touch."}, {"Eyes shut means:", "change your moves!"}, {"They cut you low down?", "Let go, then fly away."}};

    private float all, held, above, low, danger, life, read, mine, over, under, seen;

    void fresh() { all = held = above = low = danger = life = read = mine = over = under = 0; }

    /** After the kites moved; sure: how well the rival reads the player; dt in seconds of the match. */
    void step(Duel d, boolean finger, float sure, float dt) {
        Kite me = d.kites[0];
        life += dt;
        if (sure > 0.5f) { read += dt; seen = 1; } else seen -= dt;
        boolean cut = false;
        for (int j = 1; j < d.kites.length; j++) if (d.cross[j]) {
            Kite o = d.kites[j];
            float a = d.hurtA[j] * dt, b = d.hurtB[j] * dt;
            if (d.hurtA[j] > 0.12f) cut = true;
            all += a;
            if (danger > 0.4f && finger) held += a;
            if (d.fromA[j] < me.glassTop() + 0.3f) { if (o.y > me.y + 0.4f) above += a; } else low += a;
            mine += b;
            if (d.fromB[j] < o.glassTop() + 0.3f) { if (me.y > o.y + 0.4f) over += b; } else under += b;
        }
        danger = cut && finger ? danger + dt : Math.max(0, danger - dt * 3);
    }

    /** Why the player's kite is gone. */
    int lost() {
        if (read > 0.4f * life && life > 4 && seen > 0.5f) return READ;
        if (held > 0.45f * all) return HELD;
        if (above > 0.72f * all) return THEY_ABOVE;
        return low > 0.6f * all ? THEY_LOW : NONE;
    }

    /** Why the rival's is. */
    int won() { return over > 0.72f * mine ? OVER : under > 0.6f * mine ? LOW : NONE; }
}
