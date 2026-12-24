package cut.game;

import cut.sim.Duel;
import cut.sim.Kite;

/**
 * Two or three words at a time, only when they help: each waits for its moment, goes once it has been followed, and stays away for good.
 */
final class Coach {
    static final int FLY = 0, CROSS = 1, PULL = 2, BARE = 3, BELOW = 4, LOW = 5, SLACK = 6, ALL = 7, TIMES = 4;
    private static final String[] WORD = {"fly", "cross", "pull", "bare", "below", "low", "slack"};
    /** Longest and shortest time a word stays, and the rest before the next one. */
    private static final float LONG = 9, SHORT = 1.7f, REST = 0.9f;

    private final int[] left;
    private int now = -1;
    private float shown, rest = 0.4f, way, low, high, below, hurt;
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
            case CROSS: return known(FLY);
            case PULL: return known(CROSS);
            case BARE: return known(PULL) && cuts > 0;
            case LOW: return known(PULL) && low > 1.6f;
            case SLACK: return known(BARE) && hurt > 0.45f;
            default: return known(BARE) && high > 2.5f;
        }
    }

    /** Watches player 0 against kite o. parted: strands their line has lost; cuts: kites cut so far by either side. */
    void step(Duel d, Kite me, Kite o, boolean finger, float parted, int cuts, float dt) {
        boolean on = o != null && !me.cut;
        in += ((now >= 0 ? 1 : 0) - in) * Math.min(1, dt * 11);
        if (!on) { if (now >= 0 && shown > SHORT) hide(); return; }
        way = finger ? way + me.speed() * dt : way;
        low = me.lift < 0.56f ? low + dt : 0;
        high = me.y > o.y + 1 ? high + dt : 0;
        float under = o.y - me.y;
        below = under > 0.6f && under < 4.5f ? below + dt : 0;
        boolean cross = false, bare = false;
        float mine = 0, theirs = 0;
        for (int j = 1; j < d.kites.length; j++) if (d.cross[j]) {
            cross = true;
            bare |= d.fromB[j] > d.kites[j].glass();
            mine += d.hurtA[j];
            theirs += d.hurtB[j];
        }
        hurt = mine > theirs * 1.4f && mine > 0.25f ? hurt + dt : 0;
        if (now < 0) {
            rest -= dt;
            if (rest > 0) return;
            for (int i : new int[]{LOW, SLACK, FLY, CROSS, PULL, BARE, BELOW}) if (left[i] > 0 && time(i, cuts)) {
                now = i;
                word = "say." + WORD[i];
                shown = way = below = 0;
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
            case BELOW: followed |= below > 0.8f; break;
            case LOW: followed |= me.lift > 0.68f; break;
            default: followed |= !me.hold || !cross;
        }
        if (followed && shown > SHORT) {
            // Following a warning once is not yet knowing it.
            if (now < LOW) left[now] = 0;
            hide();
        } else if (shown > LONG) hide();
    }

    private void hide() {
        now = -1;
        rest = REST;
    }
}
