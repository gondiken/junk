package kickabout.data;

import java.util.ArrayList;
import java.util.List;

import kickabout.Rng;

/** Three divisions of ten, home and away. Two up, two down. No deadlines: the next match waits for as long as you like. */
public final class League {
    public static final int ROUNDS = 18, SIZE = 10;
    public int season = 1, user, round;
    public final int[][] div = new int[3][SIZE];
    /** Played matches in the person's division: round, home, away, home goals, away goals. */
    public final List<int[]> results = new ArrayList<int[]>();
    /** Past seasons: season, division, position. */
    public final List<int[]> history = new ArrayList<int[]>();
    private int seed;

    public static League start(int user, int division, int seed) {
        League l = new League();
        l.user = user; l.seed = seed;
        for (int d = 0; d < 3; d++) for (int i = 0; i < SIZE; i++) l.div[d][i] = d * SIZE + i;
        if (user == Book.OWN) l.div[division][SIZE - 1] = Book.OWN;
        return l;
    }

    public int userDiv() { for (int d = 0; d < 3; d++) for (int i : div[d]) if (i == user) return d; return 2; }
    public boolean finished() { return round >= ROUNDS; }

    /** Pairs {home, away} for a round of the person's division. */
    public List<int[]> fixtures(int r) {
        int[] t = div[userDiv()];
        int n = SIZE, k = r % (n - 1);
        List<int[]> l = new ArrayList<int[]>();
        for (int i = 0; i < n / 2; i++) {
            int a = (k + i) % (n - 1), b = (n - 1 - i + k) % (n - 1);
            if (i == 0) b = n - 1;
            boolean flip = (i == 0 ? k % 2 == 1 : i % 2 == 1) ^ r >= n - 1;
            l.add(flip ? new int[]{t[b], t[a]} : new int[]{t[a], t[b]});
        }
        return l;
    }

    /** The person's next match, or null at the end of the season. */
    public int[] next() {
        if (finished()) return null;
        for (int[] f : fixtures(round)) if (f[0] == user || f[1] == user) return f;
        return null;
    }

    /** Record the person's score and play the rest of the round. */
    public void play(int mine, int theirs, Book book) {
        if (finished()) return;
        Rng r = new Rng(seed * 31L + season * 1009L + round);
        for (int[] f : fixtures(round)) {
            if (f[0] == user) results.add(new int[]{round, f[0], f[1], mine, theirs});
            else if (f[1] == user) results.add(new int[]{round, f[0], f[1], theirs, mine});
            else { int[] s = book.simulate(f[0], f[1], r, false); results.add(new int[]{round, f[0], f[1], s[0], s[1]}); }
        }
        round++;
    }

    public List<Row> table() {
        List<Row> l = new ArrayList<Row>();
        for (int id : div[userDiv()]) {
            Row w = new Row();
            w.id = id;
            for (int[] m : results) { if (m[1] == id) w.add(m[3], m[4]); else if (m[2] == id) w.add(m[4], m[3]); }
            l.add(w);
        }
        Row.sort(l);
        return l;
    }

    public int position() { List<Row> t = table(); for (int i = 0; i < t.size(); i++) if (t.get(i).id == user) return i + 1; return 0; }

    public void nextSeason(Book book) {
        int ud = userDiv();
        history.add(new int[]{season, ud, position()});
        int[][] order = new int[3][SIZE];
        for (int d = 0; d < 3; d++) {
            if (d == ud) { List<Row> t = table(); for (int i = 0; i < SIZE; i++) order[d][i] = t.get(i).id; continue; }
            // The other divisions finish roughly by strength with some surprises.
            final float[] s = new float[SIZE];
            Rng r = new Rng(seed * 17L + season * 71L + d);
            int[] o = div[d].clone();
            for (int i = 0; i < SIZE; i++) s[i] = book.get(o[i]).rating() + r.gauss() * 4;
            for (int i = 0; i < SIZE; i++) for (int j = i + 1; j < SIZE; j++) if (s[j] > s[i]) { float f = s[i]; s[i] = s[j]; s[j] = f; int k = o[i]; o[i] = o[j]; o[j] = k; }
            order[d] = o;
        }
        for (int d = 0; d < 2; d++) for (int k = 0; k < 2; k++) {
            int up = order[d + 1][k];
            order[d + 1][k] = order[d][SIZE - 1 - k];
            order[d][SIZE - 1 - k] = up;
        }
        for (int d = 0; d < 3; d++) System.arraycopy(order[d], 0, div[d], 0, SIZE);
        // The fixture list depends on order, so shuffle for variety.
        Rng r = new Rng(seed + season * 13L);
        for (int d = 0; d < 3; d++) for (int i = SIZE - 1; i > 0; i--) { int j = r.i(i + 1), x = div[d][i]; div[d][i] = div[d][j]; div[d][j] = x; }
        results.clear();
        round = 0;
        season++;
    }

    public String save() {
        StringBuilder b = new StringBuilder("L1\n");
        b.append(Store.ints(new int[]{season, user, round, seed, history.size()})).append('\n');
        for (int[] d : div) b.append(Store.ints(d)).append('\n');
        for (int[] h : history) b.append(Store.ints(h)).append('\n');
        for (int[] m : results) b.append(Store.ints(m)).append('\n');
        return b.toString();
    }

    public static League load(String s) {
        if (s == null || !s.startsWith("L1\n")) return null;
        try {
            String[] l = s.split("\n");
            League g = new League();
            int[] h = Store.ints(l[1]);
            g.season = h[0]; g.user = h[1]; g.round = h[2]; g.seed = h[3];
            for (int d = 0; d < 3; d++) System.arraycopy(Store.ints(l[2 + d]), 0, g.div[d], 0, SIZE);
            List<int[]> r = Store.rows(l, 5);
            for (int i = 0; i < r.size(); i++) (i < h[4] ? g.history : g.results).add(r.get(i));
            return g;
        } catch (RuntimeException e) { return null; }
    }
}
