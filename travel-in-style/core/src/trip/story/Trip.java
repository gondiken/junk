package trip.story;

import java.util.ArrayList;
import java.util.List;
import java.util.TreeSet;

/** One journey: who sits where, who has been helped by whom, and which way was taken. No drawing here, and nothing is left to chance. */
public final class Trip {
    public static final int UP = 4, SEATS = 7;
    public final String[] road;
    public final int goal;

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
    public final int[] way = new int[16];
    public boolean emilAboard = true;
    private int replies;

    public final int EMIL, RUTH, SAMI, HANA, NADIA, IVO, MILAN, GOAT, LUKAS;
    /** People of the second chapter, -1 in the first. */
    public final int BRUNO, PIA, VIKTOR, RICO, TILDA, YRSA;
    /** How everybody's story ended on the journey before: the letters of their postcards. */
    public String past = "";

    public Trip(Story s) {
        this.s = s; road = s.road; goal = s.goal;
        BRUNO = s.id.indexOf("bruno"); PIA = s.id.indexOf("pia"); VIKTOR = s.id.indexOf("viktor"); RICO = s.id.indexOf("rico"); TILDA = s.id.indexOf("tilda"); YRSA = s.id.indexOf("yrsa");
        EMIL = s.who("emil"); RUTH = s.who("ruth"); SAMI = s.who("sami"); HANA = s.who("hana"); NADIA = s.who("nadia"); IVO = s.who("ivo"); MILAN = s.who("milan"); GOAT = s.who("goat"); LUKAS = s.who("lukas");
        for (int i = 0; i < s.id.size(); i++) { known[i] = 1; helper[i] = -1; }
        met[EMIL] = true;
        things.addAll(s.things);
    }

    public String here() { String[] w = road[place].split("/"); return w[Math.min(w.length - 1, way[place])]; }
    public String at(int p, int w) { String[] k = road[p].split("/"); return k[Math.min(k.length - 1, w)]; }
    public boolean fork() { return place + 1 < road.length && road[place + 1].indexOf('/') > 0; }
    public int needs(int r) { if (r >= 32) return 0; int n = 0; while (n < 3 && s.want[r][n] != null) n++; return n; }
    public boolean done(int r) { return needs(r) > 0 && step[r] >= needs(r); }
    public Story.Want mind(int r) { return done(r) ? null : s.want[r][step[r]]; }
    public int seatOf(int r) { for (int i = 0; i < SEATS; i++) if (seat[i] == r) return i; return -1; }
    public boolean aboard(int r) { return r == EMIL ? emilAboard : r == Story.YOU || seatOf(r) >= 0; }
    /** Seat 1 on top is taken out when it was burnt or given away. */
    public boolean gone(int i) { return i == 0 && flags.contains("bench"); }
    /** Stretches driven before a place; the long way round has one more. */
    public int stretches(int p) { return s.drive[p] + (p == 4 && flags.contains("long") ? 1 : 0); }
    public int room() { int n = 0; for (int i = 0; i < SEATS; i++) if (seat[i] < 0 && !gone(i)) n++; return n; }

    /** Who waits at a place. */
    public int[] waiting(String p) { int[] o = s.waiting.get(p); return o == null ? new int[0] : o; }

    public boolean holds(String c) {
        if (c.startsWith("!")) return !holds(c.substring(1));
        if (c.endsWith("*")) { int r = s.who(c.substring(0, c.length() - 1)); return done(r); }
        int q = c.indexOf('=');
        if (q > 0) { int k = past.indexOf(c.substring(0, q) + " "); return k >= 0 && c.indexOf(past.charAt(k + q + 1), q) > 0; }
        if (c.equals("emil1")) return done(EMIL);
        if (c.equals("nadia2")) return aboard(NADIA) && done(NADIA);
        int i = s.id.indexOf(c);
        return i >= 0 && aboard(i) || flags.contains(c);
    }
    public boolean holds(String[] all) { for (String c : all) if (!holds(c)) return false; return true; }

    // ---- What happens on a stretch of road ----------------------------------------------------------------------------------------------------

    public static final int HELP = 0, BETWEEN = 1, QUARREL = 2, BROTHERS = 3, LETTER = 4, SMALL = 5, SEA = 6, TELL = 7, GIFT = 8, PASS = 9, REST = 10, WAKE = 11;

    /** A conversation: what is said, and what it changes. */
    public static final class Event {
        public int kind, a, b, c = -1, d = -1;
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
            // Before Rico has told Tilda about the lamps he dares not say a word to her.
            if (x == TILDA && y == RICO && step[RICO] == 0) continue;
            // Emil and Nadia have the same truth to tell; one telling is enough for both.
            if (x == EMIL && y == NADIA && (step[NADIA] < 1 || !e.help.isEmpty())) { if (!e.help.isEmpty()) e.help.add(t); continue; }
            if (x == NADIA && y == EMIL && !e.help.isEmpty()) { e.help.add(t); continue; }
            e.help.add(t);
            e.lines.addAll(t.lines);
        }
        if (!e.help.isEmpty()) { e.kind = HELP; return e; }
        return null;
    }

    /** The lines with real people where the script says X and Y. */
    private static List<Story.Line> cast(List<Story.Line> l, int x, int y) {
        List<Story.Line> o = new ArrayList<Story.Line>();
        for (Story.Line q : l) { if (q.who != Story.X && q.who != Story.Y) o.add(q); else o.add(say(q.who == Story.X ? x : y, q.mood, q.text)); }
        return o;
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
            int[] wide = new int[n];
            boolean noise = false;
            for (int i = 0; i + 1 < n; i++) { one[i] = pair(p[i], p[i + 1]); if (one[i] != null && one[i].kind == QUARREL) { out.add(one[i]); noise = true; } }
            // Pia hides from her grandfather until both are ready, and then nobody on that deck can talk.
            if (PIA >= 0) { boolean p1 = false, v1 = false; for (int q : p) { p1 |= q == PIA; v1 |= q == VIKTOR; } if (p1 && v1 && (step[PIA] < 1 || step[VIKTOR] < 1)) { Event e = new Event(); e.kind = QUARREL; e.a = VIKTOR; e.b = PIA; e.lines = s.scene("hide"); out.add(e); noise = true; } }
            if (noise) continue;
            for (int i = 0; i + 2 < n; i++) {
                int a = p[i], x = p[i + 1], b = p[i + 2];
                if (x < 0 || x == Story.YOU || !(a == IVO && b == MILAN || a == MILAN && b == IVO) || step[IVO] > 0) continue;
                Event e = new Event();
                e.kind = BETWEEN; e.a = a; e.b = b; e.c = x;
                e.lines = s.scenes.containsKey("between " + s.id.get(x)) ? s.scene("between " + s.id.get(x)) : cast(s.scene("between *"), x, x);
                two[i] = e; wide[i] = 3;
            }
            // What Rico has to say goes from mouth to mouth, so somebody must sit on every seat between him and Tilda.
            if (RICO >= 0 && step[RICO] == 0) for (int i = 0; i < n; i++) for (int j = i + 2; j < n; j++) if (p[i] == RICO && p[j] == TILDA || p[i] == TILDA && p[j] == RICO) {
                boolean full = true; for (int k = i + 1; k < j; k++) full &= p[k] >= 0 && p[k] != Story.YOU;
                if (!full) continue;
                boolean right = p[i] == RICO;
                Event e = new Event(); e.kind = PASS; e.a = RICO; e.b = TILDA; e.c = right ? p[i + 1] : p[j - 1]; e.d = right ? p[j - 1] : p[i + 1];
                e.lines = cast(s.scene(e.c == e.d ? "pass 1" : "pass 2"), e.c, e.d); two[i] = e; wide[i] = j - i + 1;
            }
            // Best choice along the row, from the right.
            float[] v = new float[n + 3];
            int[] take = new int[n];
            for (int i = n - 1; i >= 0; i--) {
                v[i] = v[i + 1];
                if (i + 1 < n && one[i] != null) { float w = v[i + 2] + weight(one[i]); if (w > v[i]) { v[i] = w; take[i] = 1; } }
                if (two[i] != null) { float w = v[i + wide[i]] + 25; if (w > v[i]) { v[i] = w; take[i] = 2; } }
            }
            boolean[] busy = new boolean[n];
            for (int i = 0; i < n; ) {
                if (take[i] == 1) { out.add(one[i]); busy[i] = busy[i + 1] = true; i += 2; }
                else if (take[i] == 2) { out.add(two[i]); for (int k = 0; k < wide[i]; k++) busy[i + k] = true; i += wide[i]; }
                else i++;
            }
            // Behind the driver: they say what is on their mind, and what they are good at.
            if (d == 1 && !busy[3] && p[3] >= 0 && !done(p[3]) && !flags.contains("told" + p[3] + step[p[3]])) {
                Event e = new Event(); e.kind = TELL; e.a = p[3]; e.b = Story.YOU; e.lines.add(say(p[3], "talk", s.want[p[3]][step[p[3]]].words)); out.add(e); busy[3] = true;
            }
            // Yrsa falls asleep if nobody next to her talks. Nobody makes small talk beside her then.
            for (int i = 0; i < n; i++) if (YRSA >= 0 && p[i] == YRSA && step[YRSA] == 0 && !busy[i]) {
                boolean loud = i > 0 && busy[i - 1] || i + 1 < n && busy[i + 1];
                Event e = new Event(); e.a = YRSA; e.b = -1;
                if (!loud) { e.kind = REST; e.lines = s.scene("rest"); out.add(e); if (i > 0) busy[i - 1] = true; if (i + 1 < n) busy[i + 1] = true; busy[i] = true; }
                else if (!flags.contains("woke")) { e.kind = WAKE; e.lines = s.scene("wake"); out.add(e); busy[i] = true; }
            }
            for (int i = 0; i + 1 < n; i++) if (!busy[i] && !busy[i + 1]) {
                Event e = small(p[i], p[i + 1]);
                if (e != null && (best == null || e.kind == SEA && best.kind != SEA)) best = e;
            }
        }
        int helps = 0;
        for (Event e : out) if (e.kind != TELL) helps++;
        if (best != null && helps < (best.kind == SEA ? 2 : 1)) out.add(0, best);
        return out;
    }
    /** Whom a tie of tape brings to talk now: first two side by side who had to wait their turn, then, if it may, two with one seat between them. */
    public Event tied(boolean over) {
        for (Event q : plan()) if (q.b >= 0 && (q.kind == HELP || q.kind == BETWEEN || q.kind == BROTHERS || q.kind == LETTER || q.kind == PASS)) return q;
        Event best = null;
        if (over) for (int d = 0; d < 2; d++) { int[] l = deck(d); for (int i = 0; i + 2 < l.length; i++) { if (l[i] < 0 || l[i + 2] < 0 || l[i] == Story.YOU || l[i + 2] == Story.YOU) continue; Event q = pair(l[i], l[i + 2]); if (q != null && q.kind == HELP && (best == null || q.help.size() > best.help.size())) best = q; } }
        return best;
    }
    public boolean beside(int a, int b) { for (int d = 0; d < 2; d++) { int[] l = deck(d); for (int i = 0; i + 1 < l.length; i++) if (l[i] == a && l[i + 1] == b || l[i] == b && l[i + 1] == a) return true; } return false; }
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
            case PASS: advance(RICO, e.c, 'A'); break;
            case REST: advance(YRSA, -1, 'A'); break;
            case WAKE: flags.add("woke"); break;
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
                if (w.equals("cap")) things.add("nightcap");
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
            for (int i = 0; i < o.way.length && 4 + i < w.length; i++) o.way[i] = Integer.parseInt(w[4 + i]);
            w = words(p[1]); for (int i = 0; i < SEATS; i++) o.seat[i] = Integer.parseInt(w[i]);
            w = words(p[2]);
            for (int i = 0; i < w.length && i < s.id.size(); i++) { String[] v = w[i].split(","); o.step[i] = Integer.parseInt(v[0]); o.ending[i] = v[1].charAt(0) == '-' ? 0 : v[1].charAt(0); o.helper[i] = Integer.parseInt(v[2]); o.met[i] = v[3].equals("1"); o.known[i] = Integer.parseInt(v[4]); }
            for (String v : words(p[3])) o.punched.add(Integer.parseInt(v));
            o.things.clear(); for (String v : words(p[4])) o.things.add(v);
            for (String v : words(p[5])) o.flags.add(v);
            for (String v : words(p[6])) o.said.add(Integer.parseInt(v));
            for (String v : words(p[7])) o.answers.add(Integer.parseInt(v));
            if (o.place < 0 || o.place >= o.road.length) return null;
            return o;
        } catch (RuntimeException e) {
            return null;    // A damaged journey starts again; the postcards are kept elsewhere.
        }
    }
}
