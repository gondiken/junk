package tub.game;

import tub.sim.Who;

/** What is kept: how each night went, which habits were seen, and the switches. */
public final class Save {
    public static final int MOST = 80;
    /** For each night: 0 not yet, 1 solved, 2 solved at the first try. */
    public final int[] nights = new int[MOST];
    /** Seen habits of each person now and eleven years ago, one bit for each clue. */
    public final int[] seen = new int[Who.NOW.length], seenThen = new int[Who.THEN.length];
    public boolean sound = true, music = true, tips = true;
    /** How many story pages have been read. */
    public int story;
    /** How many notes were shown, how many extra nights were solved, and at the first try. */
    public int notes, extra, extraStars;

    public static Save read(String t) {
        Save s = new Save(); if (t == null) return s;
        try {
            String[] l = t.trim().split("\n");
            for (int i = 0; i < MOST && i < l[0].length(); i++) s.nights[i] = Math.max(0, Math.min(2, l[0].charAt(i) - '0'));
            String[] w = l[1].split(" "); s.sound = w[0].equals("1"); s.music = w[1].equals("1"); s.tips = w[2].equals("1"); s.story = Integer.parseInt(w[3]); if (w.length > 6) { s.notes = Integer.parseInt(w[4]); s.extra = Integer.parseInt(w[5]); s.extraStars = Integer.parseInt(w[6]); }
            String[] a = l[2].split(" "), b = l[3].split(" ");
            for (int i = 0; i < a.length && i < s.seen.length; i++) s.seen[i] = Integer.parseInt(a[i]);
            for (int i = 0; i < b.length && i < s.seenThen.length; i++) s.seenThen[i] = Integer.parseInt(b[i]);
        } catch (RuntimeException e) {
            // A damaged line costs what it held, not the game.
        }
        return s;
    }
    public String write() {
        StringBuilder b = new StringBuilder(); for (int n : nights) b.append(n);
        b.append('\n').append(sound ? 1 : 0).append(' ').append(music ? 1 : 0).append(' ').append(tips ? 1 : 0).append(' ').append(story).append(' ').append(notes).append(' ').append(extra).append(' ').append(extraStars).append('\n');
        for (int v : seen) b.append(v).append(' '); b.append('\n'); for (int v : seenThen) b.append(v).append(' ');
        return b.append('\n').toString();
    }
    public boolean knows(boolean then, int who, int clue) { return ((then ? seenThen : seen)[who] >> clue & 1) != 0; }
    /** True if this was new. */
    public boolean learn(boolean then, int who, int clue) { int[] a = then ? seenThen : seen; if ((a[who] >> clue & 1) != 0) return false; a[who] |= 1 << clue; return true; }
    /** The first night not solved yet. */
    public int next(int all) { for (int i = 0; i < all; i++) if (nights[i] == 0) return i; return all; }
    public int stars() { int n = 0; for (int v : nights) if (v == 2) n++; return n + extraStars; }
}
