package heist.game;

/** What is kept between plays. Places never move: only add at the end. */
public final class Save {
    public boolean sound = true, music = true, coach = true;
    /** For each job of the story: 0 not done, else 1 done, 2 all the gold, 4 in time, added up. */ public final int[] marks = new int[96]; /** Best times in quarter seconds. */ public final int[] best = new int[96];
    /** The endless job to do next, and stars gathered there. */ public int endless, stars; /** The museum one guards next. */ public int guard, guardStars; /** Story cards seen, tricks met. */ public int cards, met; public int last; /** Endless jobs made on this phone: number, then lines, tabs between. */ public final java.util.ArrayList<String> own = new java.util.ArrayList<String>();
    static Save read(String t) {
        Save s = new Save(); if (t == null) return s; for (String l : t.split("\n")) { int i = l.indexOf('='); if (i < 0) continue; String k = l.substring(0, i), v = l.substring(i + 1); try {
            if (k.equals("sound")) s.sound = v.trim().equals("1"); else if (k.equals("music")) s.music = v.trim().equals("1"); else if (k.equals("coach")) s.coach = v.trim().equals("1"); else if (k.equals("own")) s.own.add(v); else if (k.equals("marks")) list(v, s.marks); else if (k.equals("best")) list(v, s.best); else { int n = Integer.parseInt(v.trim()); if (k.equals("endless")) s.endless = Math.max(0, n); else if (k.equals("stars")) s.stars = n; else if (k.equals("guard")) s.guard = Math.max(0, n); else if (k.equals("guardstars")) s.guardStars = n; else if (k.equals("cards")) s.cards = n; else if (k.equals("met")) s.met = n; else if (k.equals("last")) s.last = n; }
        } catch (NumberFormatException e) { /* A damaged line costs only itself. */ } } return s;
    }
    private static void list(String v, int[] o) { String[] q = v.split(","); for (int i = 0; i < q.length && i < o.length; i++) o[i] = Integer.parseInt(q[i].trim()); }
    private static String join(int[] a) { StringBuilder b = new StringBuilder(); for (int i = 0; i < a.length; i++) b.append(i > 0 ? "," : "").append(a[i]); return b.toString(); }
    String write() { StringBuilder b = new StringBuilder(); for (String o : own) b.append("own=").append(o).append('\n'); return "sound=" + (sound ? 1 : 0) + "\nmusic=" + (music ? 1 : 0) + "\ncoach=" + (coach ? 1 : 0) + "\nmarks=" + join(marks) + "\nbest=" + join(best) + "\nendless=" + endless + "\nstars=" + stars + "\nguard=" + guard + "\nguardstars=" + guardStars + "\ncards=" + cards + "\nmet=" + met + "\nlast=" + last + "\n" + b; }
    int done(int from, int count) { int n = 0; for (int i = from; i < from + count; i++) if (marks[i] > 0) n++; return n; }
    int stars(int from, int count) { int n = 0; for (int i = from; i < from + count; i++) n += Integer.bitCount(marks[i]); return n; }
    /** One may always be stuck on two and go on with a third. */
    boolean open(int n) { return n <= done(0, n) + 2; }
    int next(int all) { for (int i = 0; i < all; i++) if (marks[i] == 0 && open(i)) { if (i < last && marks[last] == 0 && open(last)) return last; return i; } return Math.max(0, Math.min(all - 1, last)); }
}
