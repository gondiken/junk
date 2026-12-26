package trip.story;

import java.util.ArrayList;
import java.util.List;
import java.util.TreeSet;

/** One journey: who sits where, who has been helped by whom, and which way was taken. No drawing here, and nothing is left to chance. */
public final class Trip {
    public static final int UP = 4, SEATS = 7, GOAL = 8;
    /** The road: a slash is a fork. */
    public static final String[] ROAD = {"village", "mill/lake", "houses", "town/forest", "hut", "snow/gorge", "tunnel", "lemon/harbour", "sea"};
    /** Stretches driven before each of these places. */
    public static final int[] STRETCHES = {0, 1, 2, 2, 2, 1, 1, 1, 1};

    public final Story s;
    /** Who sits on each seat, 0 to 3 on top and 4 to 6 below, -1 for nobody. */
    public final int[] seat = {-1, -1, -1, -1, -1, -1, -1};
    /** Steps done by each rider, how the last one ended, and who helped. */
    public final int[] step = new int[32];
    public final char[] ending = new char[32];
    public final int[] helper = new int[32];
    /** Riders met at all, and what is known about them: a bit for each thing they know. */
    public final boolean[] met = new boolean[32];
    public final int[] known = new int[32];
    public final List<Integer> punched = new ArrayList<Integer>();
    public final List<String> things = new ArrayList<String>();
    public final TreeSet<String> flags = new TreeSet<String>();
    public final TreeSet<Integer> said = new TreeSet<Integer>();
    /** Answers Sami has collected. */
    public final List<Integer> answers = new ArrayList<Integer>();
    /** Place number on the road, which branch was taken at each, and stretches driven since the last place. */
    public int place, driven;
    public final int[] way = new int[ROAD.length];
    public boolean emilAboard = true;
    private int replies;

    public final int EMIL, RUTH, SAMI, HANA, NADIA, IVO, MILAN, GOAT, LUKAS;

    public Trip(Story s) {
        this.s = s;
        EMIL = s.who("emil"); RUTH = s.who("ruth"); SAMI = s.who("sami"); HANA = s.who("hana"); NADIA = s.who("nadia"); IVO = s.who("ivo"); MILAN = s.who("milan"); GOAT = s.who("goat"); LUKAS = s.who("lukas");
        for (int i = 0; i < s.id.size(); i++) { known[i] = 1; helper[i] = -1; }
        met[EMIL] = true;
        things.add("shoe"); things.add("trumpet"); things.add("postbag"); things.add("suitcase");
    }

    public String here() { String[] w = ROAD[place].split("/"); return w[Math.min(w.length - 1, way[place])]; }
    public String at(int p, int w) { String[] k = ROAD[p].split("/"); return k[Math.min(k.length - 1, w)]; }
    public boolean fork() { return place + 1 < ROAD.length && ROAD[place + 1].indexOf('/') > 0; }
    public int needs(int r) { if (r >= 32) return 0; int n = 0; while (n < 3 && s.want[r][n] != null) n++; return n; }
    public boolean done(int r) { return needs(r) > 0 && step[r] >= needs(r); }
    public Story.Want mind(int r) { return done(r) ? null : s.want[r][step[r]]; }
    public int seatOf(int r) { for (int i = 0; i < SEATS; i++) if (seat[i] == r) return i; return -1; }
    public boolean aboard(int r) { return r == EMIL ? emilAboard : r == Story.YOU || seatOf(r) >= 0; }
    /** Seat 1 on top is taken out when it was burnt or given away. */
    public boolean gone(int i) { return i == 0 && flags.contains("bench"); }
    public int room() { int n = 0; for (int i = 0; i < SEATS; i++) if (seat[i] < 0 && !gone(i)) n++; return n; }

    /** Who waits at a place. */
    public int[] waiting(String p) {
        String w = p.equals("village") ? "ruth sami" : p.equals("mill") ? "otto ida" : p.equals("lake") ? "hana kaspar" : p.equals("houses") ? "nadia ivo milan"
            : p.equals("town") ? "leopold vera" : p.equals("forest") ? "petra goat" : p.equals("hut") ? "lukas" : "";
        if (w.isEmpty()) return new int[0];
        String[] k = w.split(" ");
        int[] o = new int[k.length];
        for (int i = 0; i < k.length; i++) o[i] = s.who(k[i]);
        return o;
    }

    public boolean holds(String c) {
        if (c.startsWith("!")) return !holds(c.substring(1));
        if (c.equals("emil1")) return done(EMIL);
        if (c.equals("nadia2")) return aboard(NADIA) && done(NADIA);
        int i = s.id.indexOf(c);
        return i >= 0 ? aboard(i) : flags.contains(c);
    }
    public boolean holds(String[] all) { for (String c : all) if (!holds(c)) return false; return true; }

    // ---- What happens on a stretch of road ----------------------------------------------------------------------------------------------------

    public static final int HELP = 0, BETWEEN = 1, QUARREL = 2, BROTHERS = 3, LETTER = 4, SMALL = 5, SEA = 6, TELL = 7, GIFT = 8;

    /** A conversation: what is said, and what it changes. */
    public static final class Event {
        public int kind, a, b, c = -1;
        public List<Story.Line> lines = new ArrayList<Story.Line>();
        public List<Story.Talk> help = new ArrayList<Story.Talk>();
        public Story.Quip quip;
        public String thing;
    }

    /** What two neighbours would do for each other: every step either can take with the other. */
    private Event pair(int a, int b) {
        if (a < 0 || b < 0) return null;
        Event e = new Event();
        e.a = a; e.b = b;
        if (a == IVO && b == MILAN || a == MILAN && b == IVO) {
            if (step[IVO] == 0 || step[MILAN] == 0) { if (flags.contains("quarrel" + place + driven)) return null; e.kind = QUARREL; e.lines = s.scene("quarrel"); return e; }
            if (done(IVO)) return null;
            e.kind = BROTHERS; e.lines = s.scene("brothers " + (flags.contains("parcel") ? "A" : "B"));
            return e;
        }
        if ((a == GOAT && b == RUTH || a == RUTH && b == GOAT) && step[RUTH] == 1) { e.kind = LETTER; e.lines = s.scene("letter goat"); return e; }
        for (int k = 0; k < 2; k++) {
            int x = k == 0 ? a : b, y = k == 0 ? b : a;
            if (done(x) || x == Story.YOU) continue;
            Story.Talk t = s.talk(x, step[x], y);
            if (t == null) continue;
            // Emil and Nadia have the same truth to tell; one telling is enough for both.
            if (x == EMIL && y == NADIA && (step[NADIA] < 1 || !e.help.isEmpty())) { if (!e.help.isEmpty()) e.help.add(t); continue; }
            if (x == NADIA && y == EMIL && !e.help.isEmpty()) { e.help.add(t); continue; }
            e.help.add(t);
            e.lines.addAll(t.lines);
        }
        if (!e.help.isEmpty()) { e.kind = HELP; return e; }
        return null;
    }

    private Event small(int a, int b) {
        if (a < 0 || b < 0 || a == Story.YOU || b == Story.YOU) return null;
        Event e = new Event();
        if (b == SAMI) { int t = a; a = b; b = t; }
        e.a = a; e.b = b;
        if (a == SAMI && !answers.contains(b) && s.sea.containsKey(s.id.get(b))) {
            e.kind = SEA; e.c = -1;
            e.lines.add(say(SAMI, "talk", "How big is the sea?")); e.lines.add(say(b, b == GOAT ? "talk" : "glad", s.sea.get(s.id.get(b))));
            return e;
        }
        for (int k = 0; k < 2; k++) {
            int x = k == 0 ? a : b, y = k == 0 ? b : a;
            for (Story.Quip q : s.quips) if (q.who == x && !said.contains(q.id)) {
                e.kind = SMALL; e.a = x; e.b = y; e.quip = q;
                e.lines.add(say(x, "talk", q.words));
                List<String> r = s.replies.get(y);
                if (!r.isEmpty()) e.lines.add(say(y, "glad", r.get((replies + y) % r.size())));
                return e;
            }
        }
        return null;
    }

    public static Story.Line say(int who, String mood, String text) { Story.Line l = new Story.Line(); l.who = who; l.mood = mood; l.text = text; return l; }

    /** The people of one deck from left to right; -1 where nobody sits. */
    private int[] deck(int d) {
        if (d == 0) return new int[]{seat[0], seat[1], seat[2], seat[3]};
        return new int[]{emilAboard ? EMIL : -1, seat[4], seat[5], seat[6], Story.YOU};
    }

    /** Everything that will be said on the next stretch. Everybody talks with one neighbour at most, and picks the talk that helps most. */
    public List<Event> plan() {
        List<Event> out = new ArrayList<Event>();
        Event best = null;
        for (int d = 0; d < 2; d++) {
            int[] p = deck(d);
            int n = p.length;
            Event[] one = new Event[n], two = new Event[n];
            boolean noise = false;
            for (int i = 0; i + 1 < n; i++) { one[i] = pair(p[i], p[i + 1]); if (one[i] != null && one[i].kind == QUARREL) { out.add(one[i]); noise = true; } }
            if (noise) continue;
            for (int i = 0; i + 2 < n; i++) {
                int a = p[i], x = p[i + 1], b = p[i + 2];
                if (x < 0 || x == Story.YOU || !(a == IVO && b == MILAN || a == MILAN && b == IVO) || step[IVO] > 0) continue;
                Event e = new Event();
                e.kind = BETWEEN; e.a = a; e.b = b; e.c = x;
                e.lines = s.scenes.containsKey("between " + s.id.get(x)) ? s.scene("between " + s.id.get(x)) : s.scene("between *");
                two[i] = e;
            }
            // Best choice along the row, from the right.
            float[] v = new float[n + 3];
            int[] take = new int[n];
            for (int i = n - 1; i >= 0; i--) {
                v[i] = v[i + 1];
                if (i + 1 < n && one[i] != null) { float w = v[i + 2] + weight(one[i]); if (w > v[i]) { v[i] = w; take[i] = 1; } }
                if (i + 2 < n && two[i] != null) { float w = v[i + 3] + 25; if (w > v[i]) { v[i] = w; take[i] = 2; } }
            }
            boolean[] busy = new boolean[n];
            for (int i = 0; i < n; ) {
                if (take[i] == 1) { out.add(one[i]); busy[i] = busy[i + 1] = true; i += 2; }
                else if (take[i] == 2) { out.add(two[i]); busy[i] = busy[i + 1] = busy[i + 2] = true; i += 3; }
                else i++;
            }
            // Behind the driver: they say what is on their mind, and what they are good at.
            if (d == 1 && !busy[3] && p[3] >= 0 && !done(p[3]) && !flags.contains("told" + p[3] + step[p[3]])) {
                Event e = new Event(); e.kind = TELL; e.a = p[3]; e.b = Story.YOU; e.lines.add(say(p[3], "talk", s.want[p[3]][step[p[3]]].words)); out.add(e); busy[3] = true;
            }
            for (int i = 0; i + 1 < n; i++) if (!busy[i] && !busy[i + 1]) {
                Event e = small(p[i], p[i + 1]);
                if (e != null && (best == null || e.kind == SEA && best.kind != SEA)) best = e;
            }
        }
        int helps = 0;
        for (Event e : out) if (e.kind != TELL) helps++;
        if (best != null && helps < 3) out.add(0, best);
        return out;
    }
    private static float weight(Event e) { return e.kind == LETTER || e.kind == BROTHERS ? 24 : 10 * e.help.size() + (e.help.size() > 1 ? 1 : 0); }

    /** A step taken; true if it was the last one. */
    private boolean advance(int r, int by, char how) {
        if (done(r)) return false;
        step[r]++;
        if (by >= 0 && by < 32) helper[r] = by;
        if (!done(r)) return false;
        ending[r] = how;
        punched.add(r);
        return true;
    }

    /** Makes an event true. Returns those whose ticket is punched now. */
    public List<Integer> apply(Event e) {
        int before = punched.size();
        switch (e.kind) {
            case HELP: for (Story.Talk t : e.help) { advance(t.who, t.partner, t.ending); learn(t.partner, t.step < 3 && s.want[t.who][t.step] != null ? s.want[t.who][t.step].icon : ""); } break;
            case BETWEEN: advance(IVO, e.c, 'B'); advance(MILAN, e.c, 'B'); break;
            case QUARREL: flags.add("quarrel" + place + driven); break;
            case BROTHERS: { char k = flags.contains("parcel") ? 'A' : 'B'; advance(IVO, MILAN, k); advance(MILAN, IVO, k); break; }
            case LETTER: advance(RUTH, GOAT, 'G'); break;
            case SMALL: said.add(e.quip.id); replies++; learn(e.quip.who, e.quip.icon); break;
            case SEA: answers.add(e.b); learn(e.b, "sea"); break;
            case TELL: known[e.a] = 255; flags.add("told" + e.a + step[e.a]); break;
            case GIFT: things.remove(e.thing); if (e.thing.equals("parcel")) flags.add("parcel"); else if (step[e.a] == 0) advance(e.a, -1, 'A'); break;
            default:
        }
        return new ArrayList<Integer>(punched.subList(before, punched.size()));
    }
    private void learn(int r, String icon) { if (r < 0 || r >= s.id.size()) return; int i = s.knows.get(r).indexOf(icon); if (i >= 0) known[r] |= 1 << i; }

    /** Offers a lost thing. Null if it is not theirs. */
    public Event give(String thing, int r) {
        Story.Gift g = s.gift(thing);
        if (g == null || !things.contains(thing)) return null;
        if (thing.equals("parcel") ? !(r == IVO || r == MILAN) || !aboard(IVO) || !aboard(MILAN) : g.who != r) return null;
        Event e = new Event(); e.kind = GIFT; e.thing = thing; e.a = r; e.b = -1;
        for (Story.Line l : g.lines) if (l.who == Story.X || aboard(l.who) || l.who == r) e.lines.add(l);
        return e;
    }

    /** Two who share a bench for an evening or a table for lunch. */
    public Event together(int a, int b) {
        Event e = pair(a, b);
        if (e == null) e = small(a, b);
        return e;
    }

    public void does(String d) {
        for (String w : d.split(" ")) {
            if (w.startsWith("help:")) { int r = s.who(w.substring(5)); if (step[r] == 0) advance(r, -1, 'A'); }
            else {
                flags.add(w);
                if (w.equals("left")) things.remove("suitcase");
                if (w.equals("bench") && seat[0] >= 0) {
                    int r = seat[0]; seat[0] = -1;
                    for (int i = 1; i < SEATS; i++) if (seat[i] < 0) { seat[i] = r; break; }
                    if (seatOf(r) < 0) { flags.add("squeeze"); seat[0] = r; }
                }
            }
        }
    }
    /** The bench can only go when somebody can move. */
    public boolean spare() { return room() > 0; }

    /** The letter of the postcard they send. */
    public char card(int r) { if (r == EMIL) return done(r) ? 'A' : 'B'; if (done(r)) return ending[r]; return r == GOAT ? 'D' : 'C'; }

    // ---- Keeping -----------------------------------------------------------------------------------------------------------------------------------

    public String write() {
        StringBuilder b = new StringBuilder();
        b.append(place).append(' ').append(driven).append(' ').append(emilAboard ? 1 : 0).append(' ').append(replies);
        for (int w : way) b.append(' ').append(w);
        b.append(';');
        for (int v : seat) b.append(v).append(' ');
        b.append(';');
        for (int i = 0; i < s.id.size(); i++) b.append(step[i]).append(',').append(ending[i] == 0 ? '-' : ending[i]).append(',').append(helper[i]).append(',').append(met[i] ? 1 : 0).append(',').append(known[i]).append(' ');
        b.append(';');
        for (int v : punched) b.append(v).append(' ');
        b.append(';');
        for (String v : things) b.append(v).append(' ');
        b.append(';');
        for (String v : flags) b.append(v).append(' ');
        b.append(';');
        for (int v : said) b.append(v).append(' ');
        b.append(';');
        for (int v : answers) b.append(v).append(' ');
        return b.append(";.").toString();
    }
    private static String[] words(String t) { t = t.trim(); return t.isEmpty() ? new String[0] : t.split(" "); }
    public static Trip read(Story s, String t) {
        try {
            String[] p = t.split(";");
            Trip o = new Trip(s);
            String[] w = words(p[0]);
            o.place = Integer.parseInt(w[0]); o.driven = Integer.parseInt(w[1]); o.emilAboard = w[2].equals("1"); o.replies = Integer.parseInt(w[3]);
            for (int i = 0; i < o.way.length; i++) o.way[i] = Integer.parseInt(w[4 + i]);
            w = words(p[1]); for (int i = 0; i < SEATS; i++) o.seat[i] = Integer.parseInt(w[i]);
            w = words(p[2]);
            for (int i = 0; i < w.length && i < s.id.size(); i++) { String[] v = w[i].split(","); o.step[i] = Integer.parseInt(v[0]); o.ending[i] = v[1].charAt(0) == '-' ? 0 : v[1].charAt(0); o.helper[i] = Integer.parseInt(v[2]); o.met[i] = v[3].equals("1"); o.known[i] = Integer.parseInt(v[4]); }
            for (String v : words(p[3])) o.punched.add(Integer.parseInt(v));
            o.things.clear(); for (String v : words(p[4])) o.things.add(v);
            for (String v : words(p[5])) o.flags.add(v);
            for (String v : words(p[6])) o.said.add(Integer.parseInt(v));
            for (String v : words(p[7])) o.answers.add(Integer.parseInt(v));
            if (o.place < 0 || o.place >= ROAD.length) return null;
            return o;
        } catch (RuntimeException e) {
            return null;    // A damaged journey starts again; the postcards are kept elsewhere.
        }
    }
}
