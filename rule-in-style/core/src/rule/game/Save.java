package rule.game;

import java.util.ArrayList;

/** What is kept between games. */
public final class Save {
    /** For each world of the journey: turns needed to win it; not yet won, how often it was lost, as 0 to -3. */
    public final int[] won = new int[Worlds.ALL.length];
    /** Peoples and borders that have been won, and the ones in use. */
    public int peoples = 1, borders = 1, people, border;
    public boolean sound = true, music = true, coach = true;
    public int lessons;
    /** The last free game's choices. */
    public int[] free = {1, 0, 1, 1};
    /** An unfinished game: which world, its people and state. */
    public String game;
    public int number = -9;
    /** Finished carpets, newest first: "world|state". */
    public final ArrayList<String> carpets = new ArrayList<String>();
    private final Platform p;

    public Save(Platform p) {
        this.p = p;
        String t = null;
        try { t = p.load(); } catch (RuntimeException e) { /* Starts afresh. */ }
        if (t == null) return;
        for (String l : t.split("\n")) {
            int i = l.indexOf('=');
            if (i < 0) continue;
            String k = l.substring(0, i), v = l.substring(i + 1);
            try {
                if (k.equals("won")) { String[] q = v.split(","); for (int n = 0; n < Math.min(q.length, won.length); n++) won[n] = Integer.parseInt(q[n]); }
                else if (k.equals("peoples")) peoples = Integer.parseInt(v);
                else if (k.equals("borders")) borders = Integer.parseInt(v);
                else if (k.equals("people")) people = Integer.parseInt(v);
                else if (k.equals("border")) border = Integer.parseInt(v);
                else if (k.equals("sound")) sound = v.equals("1");
                else if (k.equals("music")) music = v.equals("1");
                else if (k.equals("coach")) coach = v.equals("1");
                else if (k.equals("lessons")) lessons = Integer.parseInt(v);
                else if (k.equals("free")) { String[] q = v.split(","); for (int n = 0; n < Math.min(q.length, free.length); n++) free[n] = Integer.parseInt(q[n]); }
                else if (k.equals("number")) number = Integer.parseInt(v);
                else if (k.equals("game")) game = v;
                else if (k.equals("carpet")) carpets.add(v);
            } catch (NumberFormatException e) { /* One bad line does not lose the rest. */ }
        }
    }

    public void write() {
        StringBuilder b = new StringBuilder("won=");
        for (int i = 0; i < won.length; i++) b.append(i > 0 ? "," : "").append(won[i]);
        b.append("\npeoples=").append(peoples).append("\nborders=").append(borders).append("\npeople=").append(people).append("\nborder=").append(border);
        b.append("\nsound=").append(sound ? 1 : 0).append("\nmusic=").append(music ? 1 : 0).append("\ncoach=").append(coach ? 1 : 0).append("\nlessons=").append(lessons);
        b.append("\nfree=").append(free[0]).append(',').append(free[1]).append(',').append(free[2]).append(',').append(free[3]);
        if (game != null) b.append("\nnumber=").append(number).append("\ngame=").append(game);
        for (String c : carpets) b.append("\ncarpet=").append(c);
        p.save(b.append('\n').toString());
    }

    /** The next world of the journey that is not won yet. */
    public int next() {
        for (int i = 0; i < won.length; i++) if (won[i] <= 0 && won[i] > -3) return i;
        for (int i = 0; i < won.length; i++) if (won[i] <= 0) return i;
        return won.length - 1;
    }
    /** The last world that may be played: after three losses the next one opens too, so that nobody gets stuck. */
    public int open() { int n = 0; while (n < won.length - 1 && (won[n] > 0 || won[n] <= -3)) n++; return n; }
    public int count() { int n = 0; for (int v : won) if (v > 0) n++; return n; }
}
