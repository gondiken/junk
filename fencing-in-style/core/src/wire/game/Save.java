package wire.game;

/** What the game remembers. */
final class Save {
    static final int ROAD = 30;
    /** Rivals beaten so far; losses in a row against the next one; the longest run of the long line. */
    int won, lost, best;
    final int[] wear = new int[Gear.KINDS];
    boolean sound = true, music = true;
    /** Which lessons have been done, one bit each. */
    int taught; boolean seen;
    /** Lessons of the coach that were begun and that were finished, one bit each, and how often each reason has been shown again, for touches made and suffered. */
    int offered, known; /** Whether the coach speaks: lessons on the road, reasons, looks back and advice. */ boolean coach = true; final int[] shown = new int[2 * wire.sim.Duel.WHYS];

    static Save read(String t) {
        Save s = new Save(); if (t == null) return s;
        for (String l : t.split("\n")) {
            int e = l.indexOf('='); if (e < 0) continue; String k = l.substring(0, e), v = l.substring(e + 1).trim();
            try {
                int n = Integer.parseInt(v);
                if (k.equals("won")) s.won = Math.max(0, Math.min(ROAD, n)); else if (k.equals("lost")) s.lost = Math.max(0, n); else if (k.equals("best")) s.best = Math.max(0, n); else if (k.equals("taught")) s.taught = n; else if (k.equals("offered")) s.offered = n; else if (k.equals("known")) s.known = n; else if (k.startsWith("shown")) s.shown[Integer.parseInt(k.substring(5))] = n; else if (k.equals("sound")) s.sound = n == 1; else if (k.equals("music")) s.music = n == 1; else if (k.equals("coach")) s.coach = n == 1; else if (k.equals("seen")) s.seen = n == 1;
                else if (k.startsWith("wear")) s.wear[Integer.parseInt(k.substring(4))] = n;
            } catch (RuntimeException x) { /* A damaged line is left out. */ }
        }
        for (int i = 0; i < s.wear.length; i++) if (s.wear[i] < 0 || s.wear[i] >= Gear.owned(i, s.won)) s.wear[i] = 0;
        return s;
    }
    String write() {
        StringBuilder b = new StringBuilder(); b.append("won=").append(won).append("\nlost=").append(lost).append("\nbest=").append(best).append("\ntaught=").append(taught).append("\nsound=").append(sound ? 1 : 0).append("\nmusic=").append(music ? 1 : 0).append("\nseen=").append(seen ? 1 : 0).append('\n');
        for (int i = 0; i < wear.length; i++) b.append("wear").append(i).append('=').append(wear[i]).append('\n'); b.append("coach=").append(coach ? 1 : 0).append('\n'); b.append("offered=").append(offered).append("\nknown=").append(known).append('\n'); for (int i = 0; i < shown.length; i++) if (shown[i] > 0) b.append("shown").append(i).append('=').append(shown[i]).append('\n'); return b.toString();
    }
}
