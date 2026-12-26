package rule.sim;

/** A world as one line of text and back, for the save file. */
public final class Store {
    private Store() { }
    private static final String DIGITS = "0123456789abcdefghijklmnopqrstuvwxyzABCDEFGHIJKLMNOPQRSTUVWXYZ-_";

    private static final class Out {
        final StringBuilder b = new StringBuilder();
        void n(int v) { b.append(v).append(' '); }
        void ns(int[] a) { n(a.length); for (int v : a) n(v); }
        void bytes(byte[] a) { for (byte v : a) b.append(DIGITS.charAt(v + 1)); b.append(' '); }
        void bits(boolean[] a) { n(a.length); for (int i = 0; i < a.length; i += 6) { int v = 0; for (int k = 0; k < 6 && i + k < a.length; k++) if (a[i + k]) v |= 1 << k; b.append(DIGITS.charAt(v)); } b.append(' '); }
        void list(java.util.ArrayList<int[]> l) { n(l.size()); for (int[] a : l) ns(a); }
    }
    private static final class In {
        final String[] s;
        int i;
        In(String t) { s = t.split(" "); }
        int n() { return Integer.parseInt(s[i++]); }
        int[] ns() { int[] a = new int[n()]; for (int k = 0; k < a.length; k++) a[k] = n(); return a; }
        byte[] bytes() { String t = s[i++]; byte[] a = new byte[t.length()]; for (int k = 0; k < a.length; k++) a[k] = (byte) (DIGITS.indexOf(t.charAt(k)) - 1); return a; }
        boolean[] bits() { boolean[] a = new boolean[n()]; String t = s[i++]; for (int k = 0; k < a.length; k++) a[k] = (DIGITS.indexOf(t.charAt(k / 6)) >> k % 6 & 1) != 0; return a; }
        void list(java.util.ArrayList<int[]> l) { l.clear(); for (int k = n(); k > 0; k--) l.add(ns()); }
    }
    private static int flags(boolean... f) { int v = 0; for (int i = 0; i < f.length; i++) if (f[i]) v |= 1 << i; return v; }

    public static String write(World w) {
        Out o = new Out();
        for (int v : new int[]{w.w, w.h, w.players, w.turn, w.rows, w.goal, w.now, w.winner, w.nextUnit, w.rule, w.human ? 1 : 0, w.stop}) o.n(v);
        o.ns(w.wonders); o.ns(w.wonderBy); o.ns(w.wonderAt); o.ns(w.honour); o.ns(w.extra);
        o.bytes(w.land); o.bytes(w.item); o.bytes(w.work); o.bytes(w.plan); o.bytes(w.done); o.bytes(w.of); o.bytes(w.planBy); o.bits(w.road);
        o.n(w.towns.size());
        for (World.Town t : w.towns) { for (int v : new int[]{t.at, t.owner, t.size, t.food, t.name, t.stars, t.first, t.taker, flags(t.capital, t.wall, t.shop, t.joined, t.fed, t.garden, t.held)}) o.n(v); }
        o.n(w.units.size());
        for (World.Unit u : w.units) for (int v : new int[]{u.kind, u.owner, u.at, u.hearts, u.id, flags(u.moved, u.acted)}) o.n(v);
        for (World.Player p : w.p) {
            for (int v : new int[]{p.people, p.threads, p.known, p.beaten, p.stars, p.income, p.seenCount, p.joined, p.alive ? 1 : 0}) o.n(v);
            o.ns(p.learn); o.ns(p.mood); o.ns(p.why); o.bits(p.seen); o.bits(p.trade); o.bits(p.gave); o.bits(p.met); o.bits(p.struck); o.list(p.gifts);
        }
        o.list(w.story); o.list(w.deeds);
        return o.b.toString().trim();
    }

    public static World read(String s) {
        In i = new In(s);
        World w = new World(i.n(), i.n(), i.n());
        w.turn = i.n(); w.rows = i.n(); w.goal = i.n(); w.now = i.n(); w.winner = i.n(); w.nextUnit = i.n(); w.rule = i.n(); w.human = i.n() == 1; w.stop = i.n();
        w.wonders = i.ns(); w.wonderBy = i.ns(); w.wonderAt = i.ns(); w.honour = i.ns(); w.extra = i.ns();
        w.land = i.bytes(); w.item = i.bytes(); w.work = i.bytes(); w.plan = i.bytes(); w.done = i.bytes(); w.of = i.bytes(); w.planBy = i.bytes(); w.road = i.bits();
        for (int k = i.n(); k > 0; k--) {
            World.Town t = new World.Town();
            t.at = i.n(); t.owner = i.n(); t.size = i.n(); t.food = i.n(); t.name = i.n(); t.stars = i.n(); t.first = i.n(); t.taker = i.n();
            int f = i.n();
            t.capital = (f & 1) != 0; t.wall = (f & 2) != 0; t.shop = (f & 4) != 0; t.joined = (f & 8) != 0; t.fed = (f & 16) != 0; t.garden = (f & 32) != 0; t.held = (f & 64) != 0;
            w.towns.add(t);
        }
        for (int k = i.n(); k > 0; k--) {
            World.Unit u = new World.Unit();
            u.kind = i.n(); u.owner = i.n(); u.at = i.n(); u.hearts = i.n(); u.id = i.n();
            int f = i.n();
            u.moved = (f & 1) != 0; u.acted = (f & 2) != 0;
            w.units.add(u);
        }
        for (World.Player p : w.p) {
            p.people = i.n(); p.threads = i.n(); p.known = i.n(); p.beaten = i.n(); p.stars = i.n(); p.income = i.n(); p.seenCount = i.n(); p.joined = i.n(); p.alive = i.n() == 1;
            p.learn = i.ns(); p.mood = i.ns(); p.why = i.ns(); p.seen = i.bits(); p.trade = i.bits(); p.gave = i.bits(); p.met = i.bits(); p.struck = i.bits(); i.list(p.gifts);
        }
        i.list(w.story); i.list(w.deeds);
        return w;
    }
}
