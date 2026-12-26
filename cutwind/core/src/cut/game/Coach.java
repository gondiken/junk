package cut.game;

import cut.sim.Duel;
import cut.sim.Kite;

/**
 * Two or three words at a time in the first matches, only when they help: each waits for its moment, goes once it has been followed, and
 * stays away for good. What to do with the movements is the matter of Drill.
 */
final class Coach {
    static final int FLY = 0, CROSS = 1, PULL = 2, BARE = 3, GUARD = 4, HIGH = 5, ALL = 6, TIMES = 4;
    private static final String[] WORD = {"Drag to fly", "Cross their line", "Pull fast!", "Color cuts pale", "Let go!", "Fly higher!"};
    /** Longest and shortest time a word stays, and the rest before the next one. */
    private static final float LONG = 5, SHORT = 1.7f, REST = 0.9f, AGAIN = 6;

    private final int[] left;
    private int now = -1;
    private float shown, rest = 0.4f, way, danger, glass, apart, idle, held, bite, under;
    private boolean followed;
    /** How far the word has come in, 0 to 1. */
    float in;
    private String word;

    Coach(int[] left) { this.left = left; }

    static String text(int[] t) {
        StringBuilder s = new StringBuilder();
        for (int x : t) s.append(Math.min(9, x));
        return s.toString();
    }

    static void read(String s, int[] t) { for (int i = 0; i < t.length && i < s.length(); i++) t[i] = Math.max(0, Math.min(TIMES, s.charAt(i) - '0')); }

    String word() { return word; }
    /** The bare part of their line glows while it is the thing to aim for. */
    boolean aim() { return now == CROSS || now == PULL || now == BARE; }

    private boolean known(int what) { return left[what] == 0; }

    /** Has the moment come for this word? */
    private boolean time(int what) {
        switch (what) {
            case FLY: return true;
            case CROSS: return known(FLY) && apart > 0.5f;
            case PULL: return left[BARE] < TIMES && held > 0.25f && bite < 0.5f;
            case BARE: return known(FLY) && (bite > 0.2f || glass > 0.5f);
            case HIGH: return known(FLY) && under > 2.5f;
            case GUARD: return left[BARE] < TIMES && danger > 0.25f;
            default: return false;
        }
    }

    /** Watches player 0 against kite o. */
    void step(Duel d, Kite me, Kite o, boolean finger, float dt) {
        boolean on = o != null && !me.cut;
        in += ((now >= 0 ? 1 : 0) - in) * Math.min(1, dt * 11);
        if (!on) {
            if (now >= 0) hide();
            idle = 1;
            apart = danger = glass = bite = held = under = 0;
            return;
        }
        way = finger ? way + me.speed() * dt : way;
        boolean cross = false, bare = false;
        float theirs = 0, mine = 0;
        boolean able = false;
        for (int j = 1; j < d.kites.length; j++) if (d.cross[j]) {
            cross = true;
            bare |= Duel.colour(d.kites[j], d.fromB[j]) < 0.5f && Duel.colour(me, d.fromA[j]) > 0.5f;
            if (Duel.colour(me, d.fromA[j]) < 0.5f) mine += d.hurtA[j];
            theirs += d.hurtB[j];
            able |= Duel.colour(me, d.fromA[j]) > 0.5f;
        }
        apart = cross ? 0 : apart + dt;
        idle = bare ? 0 : idle + dt;
        held = bare ? held + dt : 0;
        // Whoever got this far can fly.
        if (cross && finger && way > 2) left[FLY] = 0;
        // Their colour is on your pale.
        danger = mine > 0.15f && finger ? danger + dt : Math.max(0, danger - dt * 2);
        bite = bare ? theirs : 0;
        // Colour on colour gets nowhere.
        glass = able && !bare ? glass + dt : 0;
        // Stuck below their kite, where nothing is cut.
        under = o.y > me.y + 0.5f && theirs < 0.2f ? under + dt : Math.max(0, under - dt * 3);
        if (now < 0) {
            rest -= dt;
            if (rest > 0) return;
            for (int i : new int[]{GUARD, FLY, HIGH, CROSS, BARE, PULL}) if (left[i] > 0 && time(i)) {
                now = i;
                word = WORD[i];
                shown = way = glass = under = 0;
                followed = false;
                left[i]--;
                break;
            }
            return;
        }
        shown += dt;
        switch (now) {
            case FLY: followed |= way > 5 || known(FLY); break;
            case CROSS: followed |= cross; break;
            case PULL: followed |= theirs > 0.8f; break;
            case BARE: followed |= bare && theirs > 0.5f; break;
            case HIGH: followed |= me.y > o.y + 0.4f; break;
            default: followed |= danger == 0 || !finger;
        }
        if (followed && shown > (now <= CROSS ? 0.8f : SHORT)) {
            // These two come back once more: following them once is not yet knowing them.
            left[now] = now < BARE ? 0 : Math.min(left[now], 1);
            // Who cuts has crossed.
            if (now >= PULL) left[CROSS] = 0;
            hide();
        } else if (shown > LONG) hide(); else if (now == PULL && idle > 0.35f && shown > 1.1f) hide(); // Nothing left to pull on.
    }

    /** Between rounds: no word is carried over. */
    void clear() {
        if (now >= 0) hide();
        in = 0;
    }

    private void hide() {
        // Whoever is still stuck needs to hear it again.
        if (now == HIGH && !followed) left[HIGH]++;
        rest = now < BARE ? REST : AGAIN;
        now = -1;
    }
}
