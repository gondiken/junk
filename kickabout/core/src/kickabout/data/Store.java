package kickabout.data;

import java.util.ArrayList;
import java.util.List;

/** Plain-text saving for clubs and competitions: one record per line, fields split by tabs or commas. */
public final class Store {
    private Store() {}

    static String clean(String s) { return s.replace('\t', ' ').replace('\n', ' ').trim(); }

    public static String club(Club c) {
        StringBuilder b = new StringBuilder();
        b.append(clean(c.name)).append('\t').append(clean(c.code));
        int[] v = {c.shirt, c.shirt2, c.shorts, c.socks, c.pattern, c.formation, c.tactic};
        for (int i : v) b.append('\t').append(i);
        for (PlayerInfo p : c.squad) {
            b.append('\n').append(clean(p.name));
            int[] w = {p.number, p.role, p.pace, p.shooting, p.passing, p.tackling, p.skin, p.hair, p.hairColor, p.boots};
            for (int i : w) b.append('\t').append(i);
        }
        return b.toString();
    }

    /** Returns null when the text is missing or damaged, so the caller can fall back. */
    public static Club club(String s) {
        if (s == null) return null;
        try {
            String[] l = s.split("\n"), h = l[0].split("\t");
            Club c = new Club();
            c.name = h[0]; c.code = h[1];
            c.shirt = num(h[2]); c.shirt2 = num(h[3]); c.shorts = num(h[4]); c.socks = num(h[5]);
            c.pattern = Math.abs(num(h[6])) % Club.PATTERNS; c.formation = num(h[7]) % Formation.ALL.length; c.tactic = num(h[8]) % 3;
            for (int i = 1; i < l.length; i++) {
                String[] f = l[i].split("\t");
                PlayerInfo p = new PlayerInfo();
                p.name = f[0]; p.number = num(f[1]); p.role = num(f[2]) % 4;
                p.pace = num(f[3]); p.shooting = num(f[4]); p.passing = num(f[5]); p.tackling = num(f[6]);
                p.skin = num(f[7]); p.hair = num(f[8]); p.hairColor = num(f[9]); p.boots = num(f[10]);
                c.squad.add(p);
            }
            return c.squad.size() == Club.SQUAD ? c : null;
        } catch (RuntimeException e) { return null; }
    }

    static int num(String s) { return Integer.parseInt(s.trim()); }

    static String ints(int[] a) {
        StringBuilder b = new StringBuilder();
        for (int i = 0; i < a.length; i++) { if (i > 0) b.append(','); b.append(a[i]); }
        return b.toString();
    }

    static int[] ints(String s) {
        if (s.length() == 0) return new int[0];
        String[] p = s.split(",");
        int[] a = new int[p.length];
        for (int i = 0; i < a.length; i++) a[i] = num(p[i]);
        return a;
    }

    static List<int[]> rows(String[] l, int from) {
        List<int[]> r = new ArrayList<int[]>();
        for (int i = from; i < l.length; i++) if (l[i].length() > 0) r.add(ints(l[i]));
        return r;
    }
}
