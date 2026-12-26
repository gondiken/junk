package umber.game;

import umber.gfx.Look;

/** Progress, kept as a few lines of text. */
public final class Save {
    public static final int ROUTES = 6;
    /** For each climb: 0 not yet, 1 climbed, 2 climbed without the rope taking a fall. */
    public final int[][] done = new int[Look.COUNT][ROUTES];
    public final int[] worn = new int[Gear.KINDS];
    public boolean sound = true, music = true;
    public int page;
    /** The big wall: the ring reached, and whether it has been topped. */
    public int wall, wallTops;
    /** Moves made so far, up to a few: the first ones are shown. */
    public int moves;

    public int count(int place) {
        int n = 0;
        for (int d : done[place]) if (d > 0) n++;
        return n;
    }

    public boolean open(int place) {
        if (place == 0) return true;
        if (place == Look.COUNT) return count(1) >= 3;
        return count(place - 1) >= 3;
    }

    public boolean open(int place, int route) { return open(place) && route <= count(place) + 1 && (route == 0 || done[place][route] > 0 || route <= firstLeft(place) + 1); }

    /** The first climb of a place still to do; ROUTES when all are done. */
    public int firstLeft(int place) {
        for (int i = 0; i < ROUTES; i++) if (done[place][i] == 0) return i;
        return ROUTES;
    }

    /** Climb k of place p gives thing p + 1 of kind k. */
    public boolean owns(int kind, int item) { return item == 0 || done[item - 1][kind] > 0; }

    public String write() {
        StringBuilder b = new StringBuilder("umber 1\n");
        for (int[] d : done) for (int v : d) b.append(v).append(' ');
        b.append('\n');
        for (int v : worn) b.append(v).append(' ');
        b.append('\n').append(sound ? 1 : 0).append(' ').append(music ? 1 : 0).append(' ').append(page).append(' ').append(wall).append(' ').append(wallTops).append(' ').append(moves).append('\n');
        return b.toString();
    }

    private static int bound(String s, int most) { return Math.max(0, Math.min(most, Integer.parseInt(s))); }

    public void read(String text) {
        if (text == null) return;
        try {
            String[] l = text.split("\n"), a = l[1].trim().split(" "), w = l[2].trim().split(" "), o = l[3].trim().split(" ");
            // Saves from before there were nine mountains are shorter; the big wall was then the seventh page.
            boolean old = a.length <= 36;
            for (int i = 0; i < Math.min(a.length, Look.COUNT * ROUTES); i++) done[i / ROUTES][i % ROUTES] = bound(a[i], 2);
            for (int i = 0; i < worn.length; i++) {
                worn[i] = bound(w[i], Gear.EACH - 1);
                if (!owns(i, worn[i])) worn[i] = 0;
            }
            sound = o[0].equals("1");
            music = o[1].equals("1");
            page = bound(o[2], Look.COUNT);
            if (old && page == 6) page = Look.COUNT;
            wall = bound(o[3], 999);
            wallTops = bound(o[4], 999);
            moves = bound(o[5], 999);
        } catch (RuntimeException e) {
            // A damaged save keeps what could be read.
        }
    }
}
