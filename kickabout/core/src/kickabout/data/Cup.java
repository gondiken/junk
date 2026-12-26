package kickabout.data;

import java.util.ArrayList;
import java.util.List;

import kickabout.Rng;

/** Knockout cup for 16 clubs, or a nations cup: eight groups of four, then a 16-team knockout. */
public final class Cup {
    public static final String[] ROUNDS = {"Round of 16", "Quarter-final", "Semi-final", "Final"};
    public boolean nations;
    public int user;
    /** Group matches played (0-3), then knockout round (0-4, where 4 means over). */
    public int groupRound, ko;
    public int[] entrants;
    /** Bracket order for the current knockout round. */
    public int[] alive = new int[0];
    /** stage (0-2 group rounds, 10+ knockout), home, away, goals, goals, shootout winner 0/1/2. */
    public final List<int[]> results = new ArrayList<int[]>();
    private int seed;

    public static Cup start(boolean nations, int user, int seed) {
        Cup c = new Cup();
        c.nations = nations; c.user = user; c.seed = seed;
        Rng r = new Rng(seed);
        int n = nations ? 32 : 16;
        List<Integer> pool = new ArrayList<Integer>();
        if (nations) for (int i = 0; i < 32; i++) pool.add(Book.NATION + i);
        else {
            // The person's club plus 15 others, leaning towards the stronger ones.
            pool.add(user);
            for (int i = 0; pool.size() < 16; i++) { int id = i < 60 ? (int) (r.f() * r.f() * 30) : i - 60; if (id < 30 && !pool.contains(id)) pool.add(id); }
        }
        c.entrants = new int[n];
        if (nations) {
            // One team from each strength band per group.
            for (int band = 0; band < 4; band++) {
                List<Integer> b = new ArrayList<Integer>(pool.subList(band * 8, band * 8 + 8));
                for (int g = 0; g < 8; g++) c.entrants[g * 4 + band] = b.remove(r.i(b.size()));
            }
        } else {
            for (int i = 0; i < n; i++) c.entrants[i] = pool.remove(r.i(pool.size()));
            c.alive = c.entrants.clone();
            c.groupRound = 3;
        }
        return c;
    }

    public boolean inGroups() { return groupRound < 3; }
    public int group(int id) { for (int i = 0; i < entrants.length; i++) if (entrants[i] == id) return i / 4; return -1; }
    public boolean out() { return !inGroups() && !contains(alive, user); }
    public boolean won() { return ko == 4 && alive.length == 1 && alive[0] == user; }
    public boolean over() { return ko == 4 || out(); }

    static boolean contains(int[] a, int v) { for (int i : a) if (i == v) return true; return false; }

    private static final int[][][] PAIRS = {{{0, 1}, {2, 3}}, {{0, 2}, {3, 1}}, {{3, 0}, {1, 2}}};

    public List<int[]> fixtures() {
        List<int[]> l = new ArrayList<int[]>();
        if (inGroups()) { for (int g = 0; g < 8; g++) for (int[] p : PAIRS[groupRound]) l.add(new int[]{entrants[g * 4 + p[0]], entrants[g * 4 + p[1]]}); }
        else for (int i = 0; i + 1 < alive.length; i += 2) l.add(new int[]{alive[i], alive[i + 1]});
        return l;
    }

    public int[] next() {
        if (over()) return null;
        for (int[] f : fixtures()) if (f[0] == user || f[1] == user) return f;
        return null;
    }

    public String stageName() { return inGroups() ? "Group " + (char) ('A' + group(user)) + ", match " + (groupRound + 1) : ROUNDS[Math.min(ko, 3)]; }

    /** pens: 0 not needed, 1 the person won the shootout, 2 lost it. */
    public void play(int mine, int theirs, int pens, Book book) {
        Rng r = new Rng(seed * 37L + groupRound * 5 + ko * 101);
        int stage = inGroups() ? groupRound : 10 + ko;
        List<Integer> through = new ArrayList<Integer>();
        for (int[] f : fixtures()) {
            int[] s;
            if (f[0] == user) s = new int[]{mine, theirs, pens};
            else if (f[1] == user) s = new int[]{theirs, mine, pens == 0 ? 0 : 3 - pens};
            else s = book.simulate(f[0], f[1], r, !inGroups());
            results.add(new int[]{stage, f[0], f[1], s[0], s[1], s[2]});
            through.add(s[0] > s[1] || s[0] == s[1] && s[2] == 1 ? f[0] : f[1]);
        }
        if (inGroups()) {
            groupRound++;
            if (groupRound == 3) {
                // Winners meet runners-up from the neighbouring group.
                alive = new int[16];
                for (int g = 0; g < 8; g += 2) {
                    List<Row> a = table(g), b = table(g + 1);
                    alive[g] = a.get(0).id; alive[g + 1] = b.get(1).id;
                    alive[8 + g] = b.get(0).id; alive[9 + g] = a.get(1).id;
                }
            }
        } else {
            alive = new int[through.size()];
            for (int i = 0; i < alive.length; i++) alive[i] = through.get(i);
            ko++;
        }
    }

    public List<Row> table(int g) {
        List<Row> l = new ArrayList<Row>();
        for (int i = 0; i < 4; i++) {
            Row w = new Row();
            w.id = entrants[g * 4 + i];
            for (int[] m : results) if (m[0] < 3) { if (m[1] == w.id) w.add(m[3], m[4]); else if (m[2] == w.id) w.add(m[4], m[3]); }
            l.add(w);
        }
        Row.sort(l);
        return l;
    }

    public String save() {
        StringBuilder b = new StringBuilder("C1\n");
        b.append(Store.ints(new int[]{nations ? 1 : 0, user, groupRound, ko, seed})).append('\n').append(Store.ints(entrants)).append('\n');
        b.append(alive.length == 0 ? "-1" : Store.ints(alive)).append('\n');
        for (int[] m : results) b.append(Store.ints(m)).append('\n');
        return b.toString();
    }

    public static Cup load(String s) {
        if (s == null || !s.startsWith("C1\n")) return null;
        try {
            String[] l = s.split("\n");
            int[] h = Store.ints(l[1]);
            Cup c = new Cup();
            c.nations = h[0] == 1; c.user = h[1]; c.groupRound = h[2]; c.ko = h[3]; c.seed = h[4];
            c.entrants = Store.ints(l[2]);
            c.alive = l[3].equals("-1") ? new int[0] : Store.ints(l[3]);
            c.results.addAll(Store.rows(l, 4));
            return c;
        } catch (RuntimeException e) { return null; }
    }
}
