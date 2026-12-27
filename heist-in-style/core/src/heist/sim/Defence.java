package heist.sim;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/** A museum without guards, what one may put into it, and the gang that tries to rob it. */
public final class Defence {
    public static final int WALKER = 0, DOG = 1, CAMERA = 2, DETECTOR = 3, LASER = 4, KINDS = 5;
    /** Tries of the gang before they give up. */ public static final int TRIES = 110;
    public static final class Item { public int kind, a = -1, b = -1, dir = 1; public Item(int k) { kind = k; } public boolean set() { return a >= 0; } Item copy() { Item i = new Item(kind); i.a = a; i.b = b; i.dir = dir; return i; } }

    public final String[] base; public final Job empty; public final List<Item> items = new ArrayList<Item>(); /** With so many it can be done. */ public int few;
    public Defence(String[] lines) { List<String> l = new ArrayList<String>(); for (String s : lines) { String[] t = s.split(" "); if (t[0].equals("have")) for (int i = 1; i < t.length; i++) items.add(new Item(Integer.parseInt(t[i]))); else if (t[0].equals("few")) few = Integer.parseInt(t[1]); else if (!t[0].equals("answer")) l.add(s); } base = l.toArray(new String[0]); empty = Job.read(base); }

    private boolean carpet(int n) { for (Job.Loot l : empty.loots) if (l.node / empty.w == n / empty.w && Math.abs(l.node - n) <= 1) return true; return false; }
    /** Whether a thing may stand in a room; for detectors and lasers the place is the opening to the right of a room. */
    public boolean may(Item i, int n) {
        Job j = empty; if (n < 0 || n >= j.cells || !j.floor[n]) return false; for (Item o : items) if (o != i && o.set() && (o.kind >= DETECTOR) == (i.kind >= DETECTOR) && o.a == n && (o.kind == CAMERA) == (i.kind == CAMERA)) return false;
        if (i.kind >= DETECTOR) return j.x(n) < j.w - 1 && j.edge[n] == Job.OPEN && j.floor[n + 1]; if (i.kind == CAMERA) return !j.exit[n]; return !j.exit[n] && !carpet(n) && !near(n) && plain(n);
    }
    private boolean near(int n) { for (int e = 0; e < empty.cells; e++) if (empty.exit[e] && e / empty.w == n / empty.w && Math.abs(e - n) <= 1) return true; return false; }
    private boolean plain(int n) { return empty.up[n] == 0 && !(n >= empty.w && empty.up[n - empty.w] == Job.STAIRS); }
    /** Whether a guard may walk from a to b: at least two rooms, so that they always have to turn their back on something. */
    public boolean walk(int a, int b) { if (a < 0 || b < 0 || b >= empty.cells || !empty.floor[b] || empty.exit[b] || carpet(b) || near(b) || !plain(b)) return false; if (a / empty.w == b / empty.w ? Math.abs(a - b) < 2 : false) return false; return empty.canReach(a, b); }
    /** Some place for the far end of a guard's round, or -1. */
    public int far(int a) { for (int d = 2; d < empty.w; d++) for (int s = -1; s < 2; s += 2) { int b = a + s * d; if (b >= 0 && b / empty.w == a / empty.w && walk(a, b)) return b; } for (int b = 0; b < empty.cells; b++) if (walk(a, b)) return b; return -1; }

    public int used() { int n = 0; for (Item i : items) if (i.set()) n++; return n; }
    /** The building with everything in it. */
    public Job job() {
        String[] l = base.clone(); List<String> more = new ArrayList<String>(); Job j = empty;
        for (Item i : items) { if (!i.set()) continue; int f = j.fl(i.a), x = j.x(i.a); if (i.kind >= DETECTOR) { int r = j.f - 1 - f, c = 2 + x * 2; l[r] = l[r].substring(0, c) + (i.kind == DETECTOR ? 'm' : '!') + l[r].substring(c + 1); }
            else if (i.kind == CAMERA) more.add("cam " + f + " " + x + " " + i.dir + " 4 -1 12"); else if (i.kind == DOG) more.add("dog " + f + "," + x + "," + i.dir + ",0"); else { int d = way(i.a, i.b), e = way(i.b, i.a); more.add("guard " + f + "," + x + "," + -d + ",9 " + j.fl(i.b) + "," + j.x(i.b) + "," + -e + ",9"); } }
        for (String s : l) more.add(s); List<String> q = new ArrayList<String>(); for (String s : l) q.add(s); for (String s : more) if (s.startsWith("cam ") || s.startsWith("dog ") || s.startsWith("guard ")) q.add(s); return Job.read(q.toArray(new String[0]));
    }
    private int way(int a, int b) { int h = empty.hop(a, b); if (h == a + 1) return 1; if (h == a - 1) return -1; return empty.x(b) >= empty.x(a) ? 1 : -1; }

    /** Puts things somewhere by chance: m of them. */
    private boolean scatter(Random r, int m) {
        for (Item i : items) i.a = i.b = -1; for (int q = 0, left = m; q < 40 && left > 0; q++) { Item i = items.get(r.nextInt(items.size())); if (i.set()) continue; if (place(r, i)) left--; } return used() == m;
    }
    private boolean place(Random r, Item i) { for (int t = 0; t < 30; t++) { int n = r.nextInt(empty.cells); if (!may(i, n)) continue; if (i.kind == WALKER) { int b = r.nextInt(empty.cells); if (!walk(n, b)) continue; i.b = b; } i.a = n; i.dir = r.nextBoolean() ? 1 : -1; return true; } return false; }
    public static boolean robbed(Job j, long seed, int tries) { Solver s = new Solver(j, seed); s.far = 180; for (int t = 0; t < tries; t++) if (s.solve(1, false)) return true; return false; }

    /** Night number n: a building, what one gets, and how few of it are enough. Null when this seed is no good. */
    public static Defence make(int n, int seed) {
        Random r = new Random(n * 1009L + seed); int[] gangs = {1, 3, 9, 11, 7, 13, 15}; int crew = n < 3 ? 1 : n < 6 ? 3 : n < 9 ? 9 : gangs[1 + r.nextInt(6)], w = 5 + r.nextInt(n < 5 ? 1 : 3), f = 2 + (n < 3 ? 0 : r.nextInt(n < 12 ? 2 : 3));
        Maker m = new Maker(n * 7001L + seed); String[] l = m.draw(w, f, Maker.DOORS | Maker.HIDE | Maker.DUCT | (n > 5 ? Maker.LIFT | Maker.PIPE : 0), 0, crew, n < 10 ? .1 : .3); if (l == null) return null; List<String> o = new ArrayList<String>(); for (String s : l) { String k = s.split(" ")[0]; if (s.startsWith("|")) o.add(s.replace('g', '.').replace('Z', '.').replace('t', '.').replace('T', '.').replace('a', '.')); else if (!k.equals("guard") && !k.equals("dog") && !k.equals("porter") && !k.equals("cam") && !k.equals("then") && !k.equals("key") && !k.equals("look")) o.add(s); }
        int[] k = n < 1 ? new int[]{0, 0, 0} : n < 2 ? new int[]{0, 0, 2} : n < 3 ? new int[]{0, 2, 4} : null; if (k == null) { k = new int[4 + (n > 8 ? r.nextInt(2) : 0) + (n > 25 ? r.nextInt(2) : 0)]; for (int i = 0; i < k.length; i++) { int q = r.nextInt(8); k[i] = q < 3 ? 0 : q < 5 ? 2 : q == 5 ? 1 : q == 6 ? n > 5 ? 3 : 0 : 4; if (k[i] == 1) for (int e = 0; e < i; e++) if (k[e] == 1) k[i] = 0; } java.util.Arrays.sort(k); }
        StringBuilder h = new StringBuilder("have"); for (int q : k) h.append(' ').append(q); o.add(h.toString()); o.add("look 0 " + r.nextInt(10)); Defence d = new Defence(o.toArray(new String[0])); if (d.empty.loots.size() != 1 || d.empty.loots.get(0).heavy) return null; if (!robbed(d.empty, 1, 6)) return null;
        for (int c = 1; c < k.length; c++) for (int t = 0; t < 60; t++) { if (!d.scatter(r, c)) continue; Job j = d.job(); if (robbed(j, 3, 12) || robbed(j, 1, TRIES)) continue; if (c < (n < 3 ? 1 : 2) || k.length - c < 1) return null; d.few = c; return d; } return null;
    }
    public String text() { StringBuilder b = new StringBuilder(); for (String s : base) b.append(s).append('\n'); b.append("have"); for (Item i : items) b.append(' ').append(i.kind); b.append("\nfew ").append(few).append("\nanswer"); for (Item i : items) b.append(' ').append(i.a).append(',').append(i.b).append(',').append(i.dir); return b.append('\n').toString(); }
}
