package tub.desktop;

import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import tub.sim.House;
import tub.sim.Night;
import tub.sim.Solver;
import tub.sim.Trace;
import tub.sim.Who;

/**
 * Chooses the nights of the last two chapters, which compose.py leaves too easy, and writes them into the file: Later nights.txt SEED
 * Eleven years ago: two people a night. Without a trace: things too heavy for one, with only just enough hands to put things away.
 */
public final class Later {
    private static Random r;
    public static void main(String[] a) throws Exception {
        r = new Random(Integer.parseInt(a[1]));
        List<String> l = new ArrayList<String>(Files.readAllLines(Paths.get(a[0])));
        String[] out = new String[13];
        out[0] = past("cake@12", "crumb", "drum@32 book@30 key@51", 4, 6, "", "Fresh rolls for the music man. ~ Who left the cake, who borrowed the %s?");
        out[1] = past("jar@01", "rosa", "skates@40 suitcase@00 key@51 globe@30", 5, 7, "", "I sing along every night. ~ Who left the jam, who borrowed the %s?");
        out[2] = past("trumpet@11", "otto", "scarf@22 flute@31 suitcase@51", 5, 8, "rain", "I always listen on the stairs. ~ Who played along, who borrowed the %s?");
        out[3] = past("fish@12", "finn", "colander@52 fan@61 alarm@42", 6, 8, "rain", "He plays so well! I brought a present. ~ Who left the fish, who borrowed the %s?");
        out[4] = past("bone@62", "pickle", "book@21 globe@30 barrel@20", 6, 9, "soot", "My dog loves the high notes. ~ Who hid the bone, who borrowed the %s?");
        out[5] = past("note@22", "ruler", "barrel@61 fan@61 drum@40 alarm@12", 6, 9, "soot rain", "The music is lovely. But that dog! ~ Who wrote the note, who borrowed the %s?");
        out[6] = past("note@12", "stork", "colander@52 suitcase@51 flute@10", 6, 10, "soot rain", "It was so dark. I never bring a letter to the wrong door… ~ Who brought the note, who borrowed the %s?");
        out[7] = quiet("metronome@22", 99, 1, 1, "", 5, "Not a creak!", "finn", "dot");
        out[8] = quiet("kite@41", 3, 2, 1, "", 5, "He turned over once. Only once.");
        out[9] = quiet("candlestick@52", 3, 3, 1, "", 6, "Three pairs of hands. No sound.", "finn");
        out[10] = quiet("horn@42", 2, 3, 2, "rain", 6, "We are getting good at this.", "pickle");
        out[11] = quiet("dumbbell@32", 2, 3, 2, "soot", 7, "One more night. Then the big one.", "finn");
        out[12] = quiet("bottle@21 can@10", 2, 4, 3, "", 7, "Everything is up there now. Almost.");
        int n = 0;
        for (int i = 0; i < l.size(); i++) {
            if (l.get(i).startsWith("#") || l.get(i).trim().isEmpty()) continue;
            n++;
            if (n >= 30 && n <= 42) l.set(i, out[n - 30]);
        }
        Files.write(Paths.get(a[0]), l);
    }
    private static String show(int q) { return "" + q / 3 + q % 3; }
    private static String show(int[] p) { StringBuilder b = new StringBuilder(); for (int q : p) b.append(show(q)); return b.toString(); }
    private static int room(String s) { return (s.charAt(0) - '0') * 3 + s.charAt(1) - '0'; }

    // ---- Eleven years ago --------------------------------------------------------------------------------------
    private static final Set<String> had = new HashSet<String>();
    private static final TreeMap<String, Integer> second = new TreeMap<String, Integer>();
    private static String past(String first, String who, String others, int least, int most, String weather, String words) {
        String[] more = others.split(" ");
        for (int turn = 0; turn < 60000; turn++) {
            String other = more[r.nextInt(more.length)], name = other.split("@")[0];
            if (had.contains(name)) continue;
            List<Who> all = new ArrayList<Who>(Arrays.asList(Who.THEN));
            all.remove(Who.find(true, "bell"));
            Who w = Who.find(true, who), v = all.get(r.nextInt(all.size()));
            if (v == w || second.containsKey(v.id) && second.get(v.id) > turn / 20000) continue;
            java.util.Collections.shuffle(all, r);
            Night n = new Night();
            n.past = true;
            n.kind = Night.FIND;
            n.rain = weather.contains("rain");
            n.soot = weather.contains("soot");
            int t1 = room(first.split("@")[1]), t2 = room(other.split("@")[1]);
            n.rooms.add(t1);
            n.rooms.add(t2);
            n.suspects.addAll(all);
            String shut = "";
            if (r.nextInt(3) > 0) {
                int b = r.nextInt(6) * 3 + 1;
                if (b == t1 || b == t2) continue;
                n.shut.add(b);
                shut = show(b);
            }
            int[] p = any(n, w, t1), q = any(n, v, t2);
            if (p == null || q == null || p.length < 3 || q.length < 4) continue;
            n.truth.add(new Night.Walk(w, p));
            n.truth.add(new Night.Walk(v, q));
            n.found = n.traces(n.truth);
            Set<Integer> mine = new HashSet<Integer>(), his = new HashSet<Integer>();
            for (Night.Event e : n.walk(n.truth.get(0), new TreeSet<Integer>())) mine.add(e.trace);
            for (Night.Event e : n.walk(n.truth.get(1), new TreeSet<Integer>())) his.add(e.trace);
            if (mine.isEmpty() || his.size() < 2 || n.found.size() < least || n.found.size() > most) continue;
            if (Solver.answers(n, 9).size() != 1) continue;
            had.add(name);
            second.put(v.id, 1 + (second.containsKey(v.id) ? second.get(v.id) : 0));
            StringBuilder s = new StringBuilder();
            for (Who x : all) s.append(x.id).append(' ');
            return "5 find | " + first + " " + other + " | " + who + ":" + show(p) + " " + v.id + ":" + show(q) + " | " + s.toString().trim() + " | " + shut + " | " + (weather + " past").trim() + " | " + String.format(words, name);
        }
        throw new RuntimeException("No past night for " + first);
    }
    private static int[] any(Night n, Who w, int to) {
        List<int[]> l = new ArrayList<int[]>(Solver.ways(n, w, to, 9).values());
        return l.isEmpty() ? null : l.get(r.nextInt(l.size()));
    }

    // ---- Without a trace ---------------------------------------------------------------------------------------
    private static String quiet(String things, int arms, int people, int hands, String weather, int awake, String words, String... asleep) {
        String best = null;
        double most = -1e9;
        for (int turn = 0; most < -1 && (best == null ? turn < 1500 : turn < 300); turn++) {
            Night n = new Night();
            n.kind = Night.QUIET;
            n.arms = arms;
            n.rain = weather.contains("rain");
            n.soot = weather.contains("soot");
            List<Who> all = new ArrayList<Who>(Arrays.asList(Who.NOW));
            all.remove(Who.find(false, "bell"));
            for (String x : asleep) all.remove(Who.find(false, x));
            java.util.Collections.shuffle(all, r);
            n.suspects.addAll(all.subList(0, Math.min(all.size(), awake)));
            for (String t : things.split(" ")) { n.things.add(t.split("@")[0]); n.rooms.add(room(t.split("@")[1])); }
            String shut = "";
            if (r.nextInt(2) == 0) {
                int b = (1 + r.nextInt(5)) * 3 + r.nextInt(3);
                if (n.rooms.contains(b) || b == 5 || b == House.LODGE) continue;
                boolean home = false;
                for (Who w : n.suspects) home |= w.home == b;
                if (home) continue;
                n.shut.add(b);
                shut = show(b);
            }
            if (!Quiet.solve(n, hands - 1, 1).isEmpty()) continue;
            List<Quiet.Way> l = Quiet.solve(n, hands, 40);
            if (l.isEmpty() || l.size() >= 40) continue;
            Quiet.Way least = l.get(0);
            Set<String> crews = new HashSet<String>();
            for (Quiet.Way w : l) { if (w.walks.size() < least.walks.size()) least = w; crews.add(w.crew()); }
            if (least.walks.size() < people || least.walks.size() > people + 1) continue;
            double score = -crews.size() - 0.3 * l.size() + r.nextDouble();
            if (score <= most) continue;
            most = score;
            StringBuilder s = new StringBuilder("6 quiet | " + things + " |");
            for (Night.Walk w : least.walks) s.append(' ').append(w.who.id).append(':').append(show(w.path));
            s.append(" |");
            for (Who w : n.suspects) s.append(' ').append(w.id);
            s.append(" | ").append(shut).append(" |").append(weather.isEmpty() ? "" : " " + weather);
            if (arms < 99) s.append(" arms").append(arms);
            for (int t : least.away) s.append(" -").append(show(Trace.room(t))).append(House.LETTERS.charAt(Trace.what(t)));
            best = s + " | " + words;
        }
        if (best == null && hands < 4) return quiet(things, arms, people, hands + 1, weather, Math.min(8, awake + 1), words, asleep);
        if (best == null) throw new RuntimeException("No quiet night for " + things);
        System.out.println(things + ": hands " + hands + ", " + -Math.round(most) + " ways");
        return best;
    }
}
