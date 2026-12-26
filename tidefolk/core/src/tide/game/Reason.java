package tide.game;

import tide.sim.Battle;
import tide.sim.Board;
import tide.sim.Kind;

/** What decided a battle, in a picture and a few words. Every reason is checked by fighting the battle once more without it. */
public final class Reason {
    /** Why: one beat another, somebody had grown, a helper stood by, or simply all of them together. */
    public static final int BEAT = 0, GROWN = 1, HELP = 2, ALL = 3;
    public int type, side, hero, heroSlot, victim = -1, victimSlot = -1;
    public String words;

    private Reason() {}

    static final String[] SHORT = {"Crab", "Minnows", "Shrimp", "Urchin", "Hermits", "Jelly", "Puffer", "Archer", "Whelk", "Eel",
        "Starfish", "Octopus", "Mantis", "Flying Fish", "Turtle", "Cuttlefish", "Slugs", "Seahorse", "Driftwood", "Kelp", "Anemone"};

    /** b has to be over. Returns null after a draw. */
    public static Reason of(Board mine, Board theirs, int[] myCharms, int[] theirCharms, Battle b) {
        if (b.winner < 0) return null;
        int w = b.winner;
        Board[] all = {mine, theirs};
        Board won = all[w], lost = all[1 - w];
        Reason best = new Reason();
        best.side = w;
        float top = 0;
        boolean[] needed = new boolean[Board.SLOTS];
        for (int h = 0; h < Board.SLOTS; h++) {
            if (won.kind[h] < 0) continue;
            needed[h] = without(all, w, h, 0, myCharms, theirCharms) != w;
        }
        for (int h = 0; h < Board.SLOTS; h++) {
            if (won.kind[h] < 0) continue;
            for (int v = 0; v < Board.SLOTS; v++) {
                if (lost.kind[v] < 0 || lost.kind[v] == Kind.DRIFTWOOD) continue;
                float share = b.by[w][h][v] / Math.max(1, b.taken[1 - w][v]);
                if (share < 0.5f || Duel.margin(won.kind[h], won.rank[h], lost.kind[v], lost.rank[v]) < Duel.CLEAR) continue;
                float score = (needed[h] ? 2 : 1) * share * (0.5f + lost.rank[v]) * (0.6f + b.dealt[1 - w][v] / 1500);
                if (!needed[h] || score <= top) continue;
                top = score;
                best.type = BEAT;
                best.hero = won.kind[h]; best.heroSlot = h;
                best.victim = lost.kind[v]; best.victimSlot = v;
                int twins = 0;
                for (int k : lost.kind) if (k == lost.kind[v]) twins++;
                best.words = words(won.kind[h], won.rank[h], lost.kind[v], v, twins, b.by[w][h][v], b.by[1 - w][v][h]);
            }
        }
        if (top > 0) return best;
        for (int h = 0; h < Board.SLOTS; h++) {
            if (won.kind[h] < 0 || won.rank[h] < 2 || without(all, w, h, won.rank[h] - 1, myCharms, theirCharms) == w) continue;
            best.type = GROWN;
            best.hero = won.kind[h]; best.heroSlot = h;
            best.words = "Growing " + SHORT[best.hero] + " paid off";
            return best;
        }
        for (int h = 0; h < Board.SLOTS; h++) {
            int k = won.kind[h];
            if (k != Kind.JELLY && k != Kind.KELP && k != Kind.TURTLE && k != Kind.SEAHORSE || !needed[h]) continue;
            best.type = HELP;
            best.hero = k; best.heroSlot = h;
            best.words = k == Kind.TURTLE ? "Turtle kept its friends safe" : k == Kind.SEAHORSE ? "Seahorse made its friends fast" : SHORT[k] + " healed its friends";
            if (k == Kind.TURTLE || k == Kind.SEAHORSE) {
                boolean near = false;
                for (int f = 0; f < Board.SLOTS; f++) near |= f != h && won.kind[f] >= 0 && Math.hypot(Board.x(f) - Board.x(h), Board.z(f) - Board.z(h)) <= Battle.NEAR;
                if (!near) continue;
            } else if (b.mended[w][h] < 100) continue;
            return best;
        }
        best.type = ALL;
        float most = -1;
        for (int h = 0; h < Board.SLOTS; h++) if (won.kind[h] >= 0 && b.dealt[w][h] > most) { most = b.dealt[w][h]; best.hero = won.kind[h]; best.heroSlot = h; }
        best.words = SHORT[best.hero] + " did the most";
        return best;
    }

    /** Who wins when one place holds less than it did. */
    private static int without(Board[] all, int side, int slot, int rank, int[] myCharms, int[] theirCharms) {
        Board[] l = {all[0].copy(), all[1].copy()};
        if (rank > 0) l[side].rank[slot] = rank;
        else l[side].put(slot, -1, 0);
        if (l[side].groups() == 0) return 1 - side;
        return new Battle(l[0], l[1], myCharms, theirCharms).finishNow().winner;
    }

    /** gave and got: what the one did to the other, and the other way round. */
    private static String words(int h, int rank, int v, int at, int twins, float gave, float got) {
        int hn = Kind.ALL[h].count, vn = Kind.ALL[v].count;
        if (h == Kind.CRAB && Kind.ALL[v].ranged() && got > 120) return "Shots bounce off Crab";
        if ((h == Kind.WHELK || h == Kind.EEL || h == Kind.OCTOPUS || h == Kind.ANEMONE) && vn > 1) return SHORT[h] + " hits them all at once";
        if (h == Kind.URCHIN && !Kind.ALL[v].ranged() && got * 0.4f > gave * 0.25f) return "Urchin's spikes hurt " + SHORT[v];
        if (h == Kind.MINNOW && vn == 1 && twins == 1) return "Too many Minnows for one " + SHORT[v];
        if ((h == Kind.ARCHER || h == Kind.FLYER) && at >= Board.COLS) return SHORT[h] + " reached the back";
        if (h == Kind.MANTIS && vn == 1) return "Mantis punches hard";
        return (rank > 1 ? "Big " : "") + SHORT[h] + " beat " + SHORT[v];
    }
}
