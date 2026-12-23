package kickabout.data;

import java.util.List;

import kickabout.Rng;

/** Looks clubs up by number: 0-29 league clubs, 99 the player's own, 200+ national sides. */
public final class Book {
    public static final int OWN = 99, NATION = 200;
    public final List<Club> clubs = Clubs.clubs(), nations = Clubs.nations();
    public Club own;

    public Club get(int id) { return id == OWN ? own : id >= NATION ? nations.get(id - NATION) : clubs.get(id); }

    /** A result for a match nobody is playing. */
    int[] simulate(int h, int a, Rng r, boolean decide) {
        float d = (get(h).rating() - get(a).rating()) * 0.035f;
        int x = r.poisson(1.35f * (float) Math.exp(d)), y = r.poisson(1.15f * (float) Math.exp(-d));
        int pens = 0;
        if (decide && x == y) pens = r.chance(0.5f + d * 0.3f) ? 1 : 2;
        return new int[]{x, y, pens};
    }
}
