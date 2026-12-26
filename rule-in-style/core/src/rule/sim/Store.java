package rule.sim;

/** A world as one line of text and back, for the save file. */
public final class Store {
    private Store() { }
    private static final String DIGITS = "0123456789abcdefghijklmnopqrstuvwxyzABCDEFGHIJKLMNOPQRSTUVWXYZ-_";

    private static final class Out {
        final StringBuilder b = new StringBuilder();
        void n(int v) { b.append(v).append(' '); }
        void ns(int[] a) { n(a.length); for (int v : a) n(v); }
        void bits(boolean[] a) { n(a.length); if (a.length == 0) return; for (int i = 0; i < a.length; i += 6) { int v = 0; for (int k = 0; k < 6 && i + k < a.length; k++) if (a[i + k]) v |= 1 << k; b.append(DIGITS.charAt(v)); } b.append(' '); }
        void list(java.util.ArrayList<int[]> l) { n(l.size()); for (int[] a : l) ns(a); }
    }
    private static final class In {
        final String[] s;
        int i;
        In(String t) { s = t.split(" "); }
        int n() { return Integer.parseInt(s[i++]); }
        int[] ns() { int[] a = new int[n()]; for (int k = 0; k < a.length; k++) a[k] = n(); return a; }
        boolean[] bits() { boolean[] a = new boolean[n()]; String t = s[i++]; for (int k = 0; k < a.length; k++) a[k] = (DIGITS.indexOf(t.charAt(k / 6)) >> k % 6 & 1) != 0; return a; }
        void list(java.util.ArrayList<int[]> l) { l.clear(); for (int k = n(); k > 0; k--) l.add(ns()); }
    }
    private static int flags(boolean... f) { int v = 0; for (int i = 0; i < f.length; i++) if (f[i]) v |= 1 << i; return v; }

    /** Saved games of version 1 had other rules; they are not read any more. */
    private static final int FORMAT = 202;

    private static int[] whole(short[] a) { int[] b = new int[a.length]; for (int i = 0; i < a.length; i++) b[i] = a[i]; return b; }
    /** Runs of the same number, for maps that are mostly alike. */
    private static int[] runs(int[] a) {
        int n = 0;
        int[] o = new int[a.length * 2];
        for (int i = 0; i < a.length; ) { int k = i; while (k < a.length && a[k] == a[i]) k++; o[n++] = k - i; o[n++] = a[i]; i = k; }
        return java.util.Arrays.copyOf(o, n);
    }
    private static int[] unrun(int[] r, int n) { int[] a = new int[n]; for (int i = 0, k = 0; i < r.length; i += 2) for (int j = 0; j < r[i]; j++) a[k++] = r[i + 1]; return a; }
    private static int[] wide(byte[] a) { int[] b = new int[a.length]; for (int i = 0; i < a.length; i++) b[i] = a[i]; return b; }
    private static void into(byte[] to, int[] r) { int[] a = unrun(r, to.length); for (int i = 0; i < to.length; i++) to[i] = (byte) a[i]; }

    public static String write(World w) {
        Out o = new Out();
        for (int v : new int[]{FORMAT, w.w, w.h, w.players, w.turn, w.rows, w.goal, w.now, w.winner, w.nextUnit, w.rule, w.human ? 1 : 0, w.stop, w.pace}) o.n(v);
        o.ns(w.wonders); o.ns(w.wonderBy); o.ns(w.wonderAt); o.ns(w.honour); o.ns(w.fairs);
        for (byte[] b : new byte[][]{w.land, w.item, w.work, w.plan, w.planBy}) o.ns(runs(wide(b)));
        o.ns(runs(whole(w.done)));
        o.ns(runs(whole(w.of)));
        o.bits(w.road); o.bits(w.rich); o.bits(w.grand);
        o.n(w.towns.size());
        for (World.Town t : w.towns) for (int v : new int[]{t.at, t.owner, t.size, t.food, t.name, t.craft, t.stars, t.first, t.shop, t.taker, t.siege, t.mend, flags(t.capital, t.wall, t.joined, t.fed, t.held)}) o.n(v);
        o.n(w.units.size());
        for (World.Unit u : w.units) for (int v : new int[]{u.kind, u.owner, u.at, u.hearts, u.id, u.extra, u.wins, u.goal, u.duty, flags(u.moved, u.acted)}) o.n(v);
        o.n(w.folk.size());
        for (World.Folk f : w.folk) for (int v : new int[]{f.at, f.unit, f.wish, f.arg, f.brings, f.friend, f.name}) o.n(v);
        for (int k = 0; k < w.players; k++) {
            World.Player p = w.p[k];
            for (int v : new int[]{p.people, p.threads, p.beaten, p.beatenBefore, p.stars, p.seenCount, p.study, p.loose, p.prize, p.beastMade, p.extra, p.festivals, p.alive ? 1 : 0, (int) (p.known & 0x3FFFFFFF), (int) (p.known >> 30)}) o.n(v);
            o.ns(p.learn); o.ns(p.mood); o.ns(p.why); o.ns(p.asked); o.ns(p.since); o.ns(p.swap);
            o.bits(p.seen); o.bits(p.gave); o.bits(p.met); o.bits(p.struck); o.bits(p.ally); o.bits(p.way);
            o.list(p.gifts); o.list(p.offers);
            int[] a = new int[p.ages.size()];
            for (int i = 0; i < a.length; i++) a[i] = p.ages.get(i);
            o.ns(a);
        }
        o.list(w.story); o.list(w.deeds);
        return o.b.toString().trim();
    }

    /** Null for a game of an older version. */
    public static World read(String s) {
        In i = new In(s);
        if (i.n() != FORMAT) return null;
        World w = new World(i.n(), i.n(), i.n());
        w.turn = i.n(); w.rows = i.n(); w.goal = i.n(); w.now = i.n(); w.winner = i.n(); w.nextUnit = i.n(); w.rule = i.n(); w.human = i.n() == 1; w.stop = i.n(); w.pace = i.n();
        w.wonders = i.ns(); w.wonderBy = i.ns(); w.wonderAt = i.ns(); w.honour = i.ns(); w.fairs = i.ns();
        for (byte[] b : new byte[][]{w.land, w.item, w.work, w.plan, w.planBy}) into(b, i.ns());
        int[] in = unrun(i.ns(), w.done.length);
        for (int k = 0; k < in.length; k++) w.done[k] = (short) in[k];
        int[] of = unrun(i.ns(), w.of.length);
        for (int k = 0; k < of.length; k++) w.of[k] = (short) of[k];
        w.road = i.bits(); w.rich = i.bits(); w.grand = i.bits();
        for (int k = i.n(); k > 0; k--) {
            World.Town t = new World.Town();
            t.at = i.n(); t.owner = i.n(); t.size = i.n(); t.food = i.n(); t.name = i.n(); t.craft = i.n(); t.stars = i.n(); t.first = i.n(); t.shop = i.n(); t.taker = i.n(); t.siege = i.n(); t.mend = i.n();
            int f = i.n();
            t.capital = (f & 1) != 0; t.wall = (f & 2) != 0; t.joined = (f & 4) != 0; t.fed = (f & 8) != 0; t.held = (f & 16) != 0;
            w.towns.add(t);
        }
        for (int k = i.n(); k > 0; k--) {
            World.Unit u = new World.Unit();
            u.kind = i.n(); u.owner = i.n(); u.at = i.n(); u.hearts = i.n(); u.id = i.n(); u.extra = i.n(); u.wins = i.n(); u.goal = i.n(); u.duty = i.n();
            int f = i.n();
            u.moved = (f & 1) != 0; u.acted = (f & 2) != 0;
            w.units.add(u);
        }
        for (int k = i.n(); k > 0; k--) { World.Folk f = new World.Folk(); f.at = i.n(); f.unit = i.n(); f.wish = i.n(); f.arg = i.n(); f.brings = i.n(); f.friend = i.n(); f.name = i.n(); w.folk.add(f); }
        for (int k = 0; k < w.players; k++) {
            World.Player p = w.p[k];
            p.people = i.n(); p.threads = i.n(); p.beaten = i.n(); p.beatenBefore = i.n(); p.stars = i.n(); p.seenCount = i.n(); p.study = i.n(); p.loose = i.n(); p.prize = i.n(); p.beastMade = i.n(); p.extra = i.n(); p.festivals = i.n(); p.alive = i.n() == 1;
            p.known = i.n(); p.known |= (long) i.n() << 30;
            p.learn = i.ns(); p.mood = i.ns(); p.why = i.ns(); p.asked = i.ns(); p.since = i.ns(); p.swap = i.ns();
            p.seen = i.bits(); p.gave = i.bits(); p.met = i.bits(); p.struck = i.bits(); p.ally = i.bits(); p.way = i.bits();
            i.list(p.gifts); i.list(p.offers);
            for (int a : i.ns()) p.ages.add(a);
        }
        i.list(w.story); i.list(w.deeds);
        w.settle();
        return w;
    }
}
