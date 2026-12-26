package gilt.game;

/** What the game remembers. */
final class Save {
    /** Bowls won so far; the tops 0 to won are yours. */
    int won, top, best;
    boolean sound = true, music = true, thrown;
    /** Whether the coach helps; the lessons it has given and those that went well, one bit each; how often you have struck at the right moment; how often each reason has been shown again slowly; the last advice given. */
    boolean coach = true; int seen, done, golds, tip = -1; final int[] told = new int[12];
    /** Losses in a row on the newest bowl. */
    int lost;
    /** For each bowl won, the line your top drew in it: x and y by turns, 0 to 255. */
    final byte[][] line = new byte[30][];

    static Save read(String t) {
        Save s = new Save();
        if (t == null) return s;
        for (String l : t.split("\n")) {
            int e = l.indexOf('='); if (e < 0) continue; String k = l.substring(0, e), v = l.substring(e + 1).trim();
            try {
                if (k.equals("won")) s.won = Math.max(0, Math.min(30, Integer.parseInt(v))); else if (k.equals("top")) s.top = Integer.parseInt(v); else if (k.equals("best")) s.best = Integer.parseInt(v); else if (k.equals("lost")) s.lost = Integer.parseInt(v);
                else if (k.equals("coach")) s.coach = v.equals("1"); else if (k.equals("seen")) s.seen = Integer.parseInt(v); else if (k.equals("done")) s.done = Integer.parseInt(v); else if (k.equals("golds")) s.golds = Integer.parseInt(v); else if (k.equals("tip")) s.tip = Integer.parseInt(v);
                else if (k.equals("told")) { String[] q = v.split(","); for (int i = 0; i < Math.min(q.length, s.told.length); i++) s.told[i] = Integer.parseInt(q[i]); }
                else if (k.equals("sound")) s.sound = v.equals("1"); else if (k.equals("music")) s.music = v.equals("1"); else if (k.equals("thrown")) s.thrown = v.equals("1");
                else if (k.startsWith("line")) { byte[] b = new byte[v.length() / 2]; for (int i = 0; i < b.length; i++) b[i] = (byte) Integer.parseInt(v.substring(i * 2, i * 2 + 2), 16); s.line[Integer.parseInt(k.substring(4))] = b; }
            } catch (RuntimeException x) { /* A damaged line is left out. */ }
        }
        s.top = Math.max(0, Math.min(s.owned() - 1, s.top));
        return s;
    }

    /** How many tops are yours; the last one is won in the long bowl. */
    int owned() { return won + 1 + (won == 30 && best >= LONG ? 1 : 0); }
    /** How many must fall in the long bowl, in one go, for its top. */
    static final int LONG = 8;

    String write() {
        StringBuilder b = new StringBuilder();
        b.append("won=").append(won).append("\ntop=").append(top).append("\nbest=").append(best).append("\nlost=").append(lost).append("\nsound=").append(sound ? 1 : 0).append("\nmusic=").append(music ? 1 : 0).append("\nthrown=").append(thrown ? 1 : 0).append('\n');
        b.append("coach=").append(coach ? 1 : 0).append("\nseen=").append(seen).append("\ndone=").append(done).append("\ngolds=").append(golds).append("\ntip=").append(tip).append("\ntold="); for (int t : told) b.append(t).append(','); b.append('\n');
        String h = "0123456789abcdef";
        for (int i = 0; i < line.length; i++) if (line[i] != null) { b.append("line").append(i).append('='); for (byte x : line[i]) b.append(h.charAt(x >> 4 & 15)).append(h.charAt(x & 15)); b.append('\n'); }
        return b.toString();
    }
}
