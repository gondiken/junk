package trip.game;

import java.util.ArrayList;
import java.util.List;
import java.util.TreeSet;

/** What is kept between visits: switches, lessons seen, postcards received, the journey under way and its earlier stops. */
public final class Save {
    public boolean sound = true, music = true, coach = true;
    /** Talk that takes its time, for those who read slowly. */
    public boolean slow;
    public final TreeSet<String> taught = new TreeSet<String>(), cards = new TreeSet<String>();
    /** The journey, and a copy for each stop so far; empty when none is under way. */
    public String trip = "";
    public final List<String> stops = new ArrayList<String>();
    public int journeys, best;
    /** Which chapter the journey belongs to, and how the last one to the sea ended for everybody. */
    public int part;
    public String past = "";

    public static Save read(String t) {
        Save s = new Save();
        if (t == null) return s;
        for (String l : t.split("\n")) {
            int c = l.indexOf('=');
            if (c < 0) continue;
            String k = l.substring(0, c), v = l.substring(c + 1);
            try {
                if (k.equals("sound")) s.sound = v.equals("1");
                else if (k.equals("music")) s.music = v.equals("1");
                else if (k.equals("coach")) s.coach = v.equals("1");
                else if (k.equals("slow")) s.slow = v.equals("1");
                else if (k.equals("journeys")) s.journeys = Integer.parseInt(v);
                else if (k.equals("best")) s.best = Integer.parseInt(v);
                else if (k.equals("taught")) { for (String w : v.split(",")) if (!w.isEmpty()) s.taught.add(w); }
                else if (k.equals("cards")) { for (String w : v.split(",")) if (!w.isEmpty()) s.cards.add(w); }
                else if (k.equals("part")) s.part = v.equals("1") ? 1 : 0;
                else if (k.equals("past")) s.past = v;
                else if (k.equals("trip")) s.trip = v;
                else if (k.equals("stop")) s.stops.add(v);
            } catch (NumberFormatException e) {
                // A damaged number costs only itself.
            }
        }
        return s;
    }
    private static String all(TreeSet<String> t) { StringBuilder b = new StringBuilder(); for (String w : t) b.append(b.length() > 0 ? "," : "").append(w); return b.toString(); }
    public String write() {
        StringBuilder b = new StringBuilder();
        b.append("sound=").append(sound ? 1 : 0).append("\nmusic=").append(music ? 1 : 0).append("\ncoach=").append(coach ? 1 : 0).append("\nslow=").append(slow ? 1 : 0).append("\njourneys=").append(journeys).append("\nbest=").append(best);
        b.append("\ntaught=").append(all(taught)).append("\ncards=").append(all(cards)).append("\npart=").append(part).append("\npast=").append(past).append("\ntrip=").append(trip).append('\n');
        for (String s : stops) b.append("stop=").append(s).append('\n');
        return b.toString();
    }
}
