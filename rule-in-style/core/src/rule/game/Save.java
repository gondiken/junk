package rule.game;

import java.util.ArrayList;
import java.util.Map;
import java.util.TreeMap;

/** What is kept between games. */
public final class Save {
    /** For each world of the journey: turns needed to win it; not yet won, how often it was lost, as 0 to -3. */
    public final int[] won = new int[Worlds.ALL.length];
    /** Peoples and looms that have been won, and the ones in use. */
    public int peoples = 1, borders = 1, people, border;
    public boolean sound = true, music = true, coach = true;
    public int lessons;
    /** Rivals' turns go by at double speed. */
    public boolean fast;
    /** The last free game's choices: size, country, rivals, strength, length. */
    public int[] free = {1, 0, 1, 1, 1};
    private int version = 1;
    /** Unfinished games, one for each world (-1 is the free game): "turn|settings|table|state". */
    public final TreeMap<Integer, String> games = new TreeMap<Integer, String>();
    /** The one played last, if it is unfinished. */
    public int number = -9;
    /** Finished worlds, newest first: "number|country|loom|state". */
    public final ArrayList<String> kept = new ArrayList<String>();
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
                if (k.equals("version")) version = Integer.parseInt(v);
                else if (k.equals("won")) { String[] q = v.split(","); for (int n = 0; n < Math.min(q.length, won.length); n++) won[n] = Integer.parseInt(q[n]); }
                else if (k.equals("peoples")) peoples = Integer.parseInt(v);
                else if (k.equals("borders")) borders = Integer.parseInt(v);
                else if (k.equals("people")) people = Integer.parseInt(v);
                else if (k.equals("border")) border = Integer.parseInt(v);
                else if (k.equals("sound")) sound = v.equals("1");
                else if (k.equals("music")) music = v.equals("1");
                else if (k.equals("coach")) coach = v.equals("1");
                else if (k.equals("fast")) fast = v.equals("1");
                else if (k.equals("lessons")) lessons = Integer.parseInt(v);
                else if (k.equals("free")) { String[] q = v.split(","); for (int n = 0; n < Math.min(q.length, free.length); n++) free[n] = Integer.parseInt(q[n]); }
                else if (k.equals("number")) number = Integer.parseInt(v);
                else if (k.equals("game") && version > 1) { int n = v.indexOf('|'); games.put(Integer.parseInt(v.substring(0, n)), v.substring(n + 1)); }
                else if (k.equals("carpet")) { if (version > 1) kept.add(v); }
            } catch (RuntimeException e) { /* One bad line does not lose the rest. */ }
        }
        if (version < 2) {
            // Version 1 counted peacocks and cranes the other way round; its unfinished game had other rules.
            peoples = peoples & ~36 | (peoples & 4) << 3 | (peoples & 32) >> 3;
            people = people == 2 ? 5 : people == 5 ? 2 : people;
            lessons = 0;
            number = -9;
        }
    }

    public void write() {
        StringBuilder b = new StringBuilder("version=2\nwon=");
        for (int i = 0; i < won.length; i++) b.append(i > 0 ? "," : "").append(won[i]);
        b.append("\npeoples=").append(peoples).append("\nborders=").append(borders).append("\npeople=").append(people).append("\nborder=").append(border);
        b.append("\nsound=").append(sound ? 1 : 0).append("\nmusic=").append(music ? 1 : 0).append("\ncoach=").append(coach ? 1 : 0).append("\nfast=").append(fast ? 1 : 0).append("\nlessons=").append(lessons);
        b.append("\nfree=");
        for (int i = 0; i < free.length; i++) b.append(i > 0 ? "," : "").append(free[i]);
        b.append("\nnumber=").append(number);
        for (Map.Entry<Integer, String> g : games.entrySet()) b.append("\ngame=").append(g.getKey()).append('|').append(g.getValue());
        for (String c : kept) b.append("\ncarpet=").append(c);
        p.save(b.append('\n').toString());
    }

    /** Whether the game played last can be gone on with. */
    public boolean going() { return games.containsKey(number); }
    /** The turn an unfinished game has reached, or 0. */
    public int turn(int n) { String g = games.get(n); return g == null ? 0 : Integer.parseInt(g.substring(0, g.indexOf('|'))); }

    /** The next world of the journey that is not won yet. */
    public int next() {
        for (int i = 0; i < won.length; i++) if (won[i] <= 0 && won[i] > -3) return i;
        for (int i = 0; i < won.length; i++) if (won[i] <= 0) return i;
        return won.length - 1;
    }
    /** How far the journey is open: the first three worlds at once, then one more with every win, or with three losses in a world. */
    public int open() { int n = 0; while (n < won.length - 1 && (won[n] > 0 || won[n] <= -3)) n++; return Math.max(2, n); }
    public int count() { int n = 0; for (int v : won) if (v > 0) n++; return n; }
}
