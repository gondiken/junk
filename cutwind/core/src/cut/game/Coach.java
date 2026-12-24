package cut.game;

import cut.sim.Duel;
import cut.sim.Kite;

/**
 * Two or three words at a time, only when they help: each waits for its moment, goes once it has been followed, and stays away for good.
 */
final class Coach {
    static final int FLY = 0, CROSS = 1, PULL = 2, BARE = 3, LOW = 4, ALL = 5, TIMES = 4;
    private static final String[] WORD = {"fly", "cross", "pull", "bare", "low"};
    /** Longest and shortest time a word stays, and the rest before the next one. */
    private static final float LONG = 5, SHORT = 1.7f, REST = 0.9f, AGAIN = 4;

    private final int[] left;
    private int now = -1;
    private float shown, rest = 0.4f, way, low, glass, apart;
    private boolean followed;
    /** How far the word has come in, 0 to 1. */
    float in;
    private String word;

    Coach(int[] left) { this.left = left; }

    static String text(int[] t) {
        StringBuilder s = new StringBuilder();
        for (int x : t) s.append(x);
        return s.toString();
    }

    static void read(String s, int[] t) { for (int i = 0; i < t.length && i < s.length(); i++) t[i] = Math.max(0, Math.min(TIMES, s.charAt(i) - '0')); }

    String word() { return word; }
    /** The bare part of their line glows while it is the thing to aim for. */
    boolean aim() { return now == CROSS || now == PULL || now == BARE; }

    private boolean known(int what) { return left[what] == 0; }

    /** Has the moment come for this word? */
    private boolean time(int what, int cuts) {
        switch (what) {
            case FLY: return true;
            case CROSS: return known(FLY) && apart > 0.5f;
            case PULL: return known(FLY) && apart == 0;
            case BARE: return known(PULL) && (cuts > 0 || glass > 1.5f);
            case LOW: return known(PULL) && low > 1.6f;
            default: return false;
        }
    }

    /** Watches player 0 against kite o. parted: strands their line has lost; cuts: kites cut so far by either side. */
    void step(Duel d, Kite me, Kite o, boolean finger, float parted, int cuts, float dt) {
        boolean on = o != null && !me.cut;
        in += ((now >= 0 ? 1 : 0) - in) * Math.min(1, dt * 11);
        if (!on) { if (now >= 0) hide(); return; }
        way = finger ? way + me.speed() * dt : way;
        low = me.lift < 0.56f && o.lift > me.lift + 0.12f ? low + dt : 0;
        boolean cross = false, bare = false;
        float theirs = 0;
        for (int j = 1; j < d.kites.length; j++) if (d.cross[j]) {
            cross = true;
            bare |= d.fromB[j] > d.kites[j].glass();
            theirs += d.hurtB[j];
        }
        apart = cross ? 0 : apart + dt;
        // Sawing at the glass itself gets nowhere.
        if (cross) glass = bare ? 0 : glass + dt;
        if (now < 0) {
            rest -= dt;
            if (rest > 0) return;
            for (int i : new int[]{LOW, FLY, CROSS, PULL, BARE}) if (left[i] > 0 && time(i, cuts)) {
                now = i;
                word = "say." + WORD[i];
                shown = way = glass = 0;
                followed = false;
                left[i]--;
                break;
            }
            return;
        }
        shown += dt;
        switch (now) {
            case FLY: followed |= way > 5; break;
            case CROSS: followed |= cross; break;
            case PULL: followed |= parted > 0.6f; break;
            case BARE: followed |= bare && theirs > 0.5f; break;
            default: followed |= me.lift > 0.68f;
        }
        if (followed && shown > SHORT) {
            // These two come back once more: following them once is not yet knowing them.
            left[now] = now < BARE ? 0 : Math.min(left[now], 1);
            // Who pulls has crossed.
            if (now == PULL) left[CROSS] = 0;
            hide();
        } else if (shown > LONG || now == LOW && o.lift < me.lift + 0.04f) hide(); else if (now == PULL && apart > 0.6f) {
            // Nothing to pull on: it waits for the next crossing.
            left[PULL]++;
            hide();
        }
    }

    private void hide() {
        rest = now < BARE ? REST : AGAIN;
        now = -1;
    }
}
