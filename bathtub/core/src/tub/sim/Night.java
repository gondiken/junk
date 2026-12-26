package tub.sim;

import java.util.ArrayList;
import java.util.List;
import java.util.TreeSet;

/** One night: what went missing, where people could not pass, and what was found in the morning. */
public final class Night {
    public static final int FIND = 0, QUIET = 1, RELAY = 2;
    public int number, chapter, kind;
    /** Things and the rooms they were taken from. */
    public final List<String> things = new ArrayList<String>();
    public final List<Integer> rooms = new ArrayList<Integer>();
    /** What really happened, in the order people went. */
    public final List<Walk> truth = new ArrayList<Walk>();
    public final List<Who> suspects = new ArrayList<Who>();
    public final List<Integer> shut = new ArrayList<Integer>();
    /** Clues that somebody has put out of the way, how many the porter may put away tonight, and which ones do. */
    public final TreeSet<Integer> away = new TreeSet<Integer>(), key = new TreeSet<Integer>();
    public int hands;
    /** Through how many rooms one person can carry a thing tonight. */
    public int arms = 99;
    public boolean rain, soot, past, sleeper;
    /** What the caught one says. */
    public String says = "";
    public TreeSet<Integer> found = new TreeSet<Integer>();

    public static final class Walk {
        public final Who who;
        public final int[] path;
        public Walk(Who who, int[] path) { this.who = who; this.path = path; }
    }
    /** Something that happens on the way: in step n of the path this trace is left, or a lantern put out. */
    public static final class Event {
        public final int step, trace;
        public Event(int step, int trace) { this.step = step; this.trace = trace; }
    }

    public boolean open(int room) { return room >= 0 && room != LODGE && !shut.contains(room) && (room != House.ORGAN || kind != FIND); }
    private static final int LODGE = House.LODGE;
    /** Whether this person can go from one room straight to the other tonight. */
    public boolean can(Who w, int a, int b) {
        if (a < 0 || b < 0 || !open(b)) return false;
        int k = House.way(a, b);
        return k == House.DOOR || k == House.STAIRS || k == House.LADDER && w.ladder || k == House.LIFT && w.lift;
    }
    /** What one walk leaves, given what others left before. */
    public List<Event> walk(Walk w, TreeSet<Integer> before) {
        List<Event> out = new ArrayList<Event>(); int wet = 0, dirt = 0;
        for (int i = 1; i < w.path.length; i++) {
            int a = w.path[i - 1], q = w.path[i];
            if (House.way(a, q) == House.LADDER && rain) { wet = 2; dirt = 0; }
            if (w.who.shoe == Who.BARE) out.add(new Event(i, Trace.print(q, Who.BARE, false, false)));
            else if (wet > 0) { out.add(new Event(i, Trace.print(q, w.who.shoe, false, wet == 1))); wet--; }
            else if (dirt > 0) { out.add(new Event(i, Trace.print(q, w.who.shoe, true, dirt == 1))); dirt--; }
            if (q == 19 && soot) dirt = 2;
            for (int k = 0; k < House.clues(q); k++) {
                int c = House.clue(q, k);
                if (away.contains(Trace.clue(q, c))) continue;
                if (w.who.does(c)) out.add(new Event(i, Trace.clue(q, c)));
                if (w.who.id.equals("bell") && c == House.LANTERN && before.contains(Trace.clue(q, c))) out.add(new Event(i, Trace.clue(q, Trace.SMOKE)));
            }
        }
        return out;
    }
    /** What somebody leaves who only stands and carries in one room. */
    public List<Event> stand(Who w, int room) {
        List<Event> out = new ArrayList<Event>();
        if (w.shoe == Who.BARE) out.add(new Event(1, Trace.print(room, Who.BARE, false, false)));
        else if (rain) out.add(new Event(1, Trace.print(room, w.shoe, false, false)));
        for (int k = 0; k < House.clues(room); k++) if (w.does(House.clue(room, k)) && !away.contains(Trace.clue(room, House.clue(room, k)))) out.add(new Event(1, Trace.clue(room, House.clue(room, k))));
        return out;
    }
    public static void apply(TreeSet<Integer> all, int trace) {
        if (Trace.what(trace) == Trace.SMOKE) all.remove(Trace.clue(Trace.room(trace), House.LANTERN));
        all.add(trace);
    }
    /** Everything left by these walks, one after the other. */
    public TreeSet<Integer> traces(List<Walk> walks) {
        TreeSet<Integer> all = new TreeSet<Integer>();
        for (Walk w : walks) for (Event e : kind == RELAY ? stand(w.who, w.path[w.path.length - 1]) : walk(w, all)) apply(all, e.trace);
        return all;
    }

    /** One line for each night, parts divided by bars: chapter kind | thing@room .. | who:path .. | suspects | shut rooms | rain soot past sleeper -clue put away .. | words. */
    public static List<Night> read(String text) {
        List<Night> all = new ArrayList<Night>();
        for (String l : text.split("\n")) {
            if (l.trim().isEmpty() || l.startsWith("#")) continue;
            String[] p = l.split("\\|", -1); Night n = new Night(); String[] h = p[0].trim().split(" ");
            n.number = all.size() + 1; n.chapter = Integer.parseInt(h[0]); n.kind = h[1].equals("find") ? FIND : h[1].equals("quiet") ? QUIET : RELAY;
            n.rain = p[5].contains("rain"); n.soot = p[5].contains("soot"); n.past = p[5].contains("past"); n.sleeper = p[5].contains("sleeper");
            for (String t : p[1].trim().split(" ")) { String[] a = t.split("@"); n.things.add(a[0]); n.rooms.add(room(a[1])); }
            for (String t : p[3].trim().split(" ")) n.suspects.add(Who.find(n.past, t));
            for (String t : p[4].trim().split(" ")) if (!t.isEmpty()) n.shut.add(room(t));
            for (String t : p[2].trim().split(" ")) if (!t.isEmpty()) { String[] a = t.split(":"); n.truth.add(new Walk(Who.find(n.past, a[0]), path(a[1]))); }
            for (String t : p[5].trim().split(" ")) if (t.startsWith("-")) n.key.add(Trace.read(t.substring(1))); else if (t.startsWith("arms")) n.arms = Integer.parseInt(t.substring(4));
            n.hands = n.key.size(); n.says = p[6].trim(); if (n.kind != QUIET) n.found = n.traces(n.truth); all.add(n);
        }
        return all;
    }
    private static int room(String s) { return (s.charAt(0) - '0') * 3 + s.charAt(1) - '0'; }
    private static int[] path(String s) { int[] o = new int[s.length() / 2]; for (int i = 0; i < o.length; i++) o[i] = room(s.substring(i * 2)); return o; }
    public boolean wants(int room) { return rooms.contains(room); }
}
