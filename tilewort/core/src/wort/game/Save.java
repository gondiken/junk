package wort.game;

import java.util.HashMap;
import java.util.Map;

/** Everything that is remembered, kept as short lines of text. */
public final class Save {
    public long won, solved;
    /** Tiny first gardens won, one bit for each. */
    public int sprouts;
    /** The match lost last and how often in a row: early rivals go easier on you after that. */
    public int lost = -1, losses;
    public int flower, glaze, tile, chosen;
    /** Whether the coach helps, and the lessons already offered and those played to the end, one bit for each. */
    public boolean coach = true;
    public int lessons, learnt;
    public boolean music = true, sound = true, buzz = true;
    /** 0 gentle, 1 even, 2 keen. */
    public int keen = 1;
    /** An unfinished match: its number, or -1, both sides' seeds at the start, and the moves so far. */
    public int match = -1, mine, theirs;
    public String moves = "";
    /** The place on the map. */
    public int garden;

    public static Save read(String text) {
        Save s = new Save();
        if (text == null) return s;
        Map<String, String> m = new HashMap<String, String>();
        for (String line : text.split("\n")) {
            int i = line.indexOf('=');
            if (i > 0) m.put(line.substring(0, i), line.substring(i + 1).trim());
        }
        try {
            s.won = number(m, "won", 0);
            s.solved = number(m, "solved", 0);
            s.sprouts = (int) number(m, "sprouts", 0);
            s.lost = (int) number(m, "lost", -1);
            s.losses = (int) number(m, "losses", 0);
            s.flower = (int) number(m, "flower", 0);
            s.glaze = (int) number(m, "glaze", 0);
            s.tile = (int) number(m, "tile", 0);
            s.chosen = (int) number(m, "seeds", 0);
            s.music = number(m, "music", 1) != 0;
            s.sound = number(m, "sound", 1) != 0;
            s.buzz = number(m, "buzz", 1) != 0;
            s.keen = (int) number(m, "keen", 1);
            s.coach = number(m, "coach", 1) != 0;
            s.lessons = (int) number(m, "lessons", 0);
            s.learnt = (int) number(m, "learnt", 0);
            s.match = (int) number(m, "match", -1);
            s.mine = (int) number(m, "mine", 0);
            s.theirs = (int) number(m, "theirs", 0);
            s.garden = (int) number(m, "garden", 0);
            s.moves = m.containsKey("moves") ? m.get("moves") : "";
        } catch (NumberFormatException e) {
            // A damaged line: what was read so far is kept.
            s.match = -1;
        }
        return s;
    }

    private static long number(Map<String, String> m, String key, long other) {
        return m.containsKey(key) ? Long.parseLong(m.get(key)) : other;
    }

    public String write() {
        return "won=" + won + "\nsolved=" + solved + "\nsprouts=" + sprouts + "\nlost=" + lost + "\nlosses=" + losses + "\nflower=" + flower + "\nglaze=" + glaze + "\ntile=" + tile + "\nseeds=" + chosen
            + "\nmusic=" + (music ? 1 : 0) + "\nsound=" + (sound ? 1 : 0) + "\nbuzz=" + (buzz ? 1 : 0) + "\nkeen=" + keen + "\ncoach=" + (coach ? 1 : 0) + "\nlessons=" + lessons + "\nlearnt=" + learnt + "\nmatch=" + match
            + "\nmine=" + mine + "\ntheirs=" + theirs + "\ngarden=" + garden + "\nmoves=" + moves + "\n";
    }

    public boolean won(int match) {
        return (won >> match & 1) != 0;
    }

    public boolean solved(int puzzle) {
        return (solved >> puzzle & 1) != 0;
    }
}
