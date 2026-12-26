package trip.story;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Reads assets/story.txt. A line of a scene is "who+mood: words"; "[a] [!b]" in front are conditions, "who? other:" lets somebody else
 * speak if the first is not on board, "? One / Two" asks the player and lines with "1 " or "2 " in front follow that answer.
 * Behind a bar on the first line of a talk stands what comes of it, in words anybody can follow.
 */
public final class Story {
    public static final class Line {
        public int who, instead = -1, branch;
        public String mood = "talk", text;
        /** What the speaker does meanwhile: cheer (dance), read, play, notes (sing), or the name of a thing held out. */
        public String act;
        /** Conditions, with ! in front where they must not hold. */
        public String[] when = {};
        /** A question to the player: two answers. */
        public String[] ask;
        /** Something that happens: a flag to set, or help:WHO. */
        public String does;
    }
    /** What somebody asks for: a picture, a word or two for it, what would help, and how they say it. */
    public static final class Want { public String icon, tag, help, words; }
    /** Somebody's job, and what they are after, for the strip that shows who they are. */
    public static final class Role { public String job, wish; }
    public static final class Talk { public int who, step, partner; public char ending = 'A'; public String result; public List<Line> lines = new ArrayList<Line>(); }
    public static final class Card { public String words, because; }
    public static final class Gift { public String thing; public int who; public List<Line> lines = new ArrayList<Line>(); }

    public static final int YOU = 99, X = 98, Y = 97;
    /** The road: a slash is a fork. Stretches driven before each place, tickets that decide the ending, things on the rack, who waits where. */
    public String[] road = {};
    public int[] drive = {};
    public int goal;
    public final List<String> things = new ArrayList<String>();
    public final Map<String, int[]> waiting = new LinkedHashMap<String, int[]>();
    public final List<String> id = new ArrayList<String>(), name = new ArrayList<String>();
    public final List<List<String>> knows = new ArrayList<List<String>>();
    public final List<Integer> band = new ArrayList<Integer>();
    public final Want[][] want = new Want[32][3];
    public final List<Talk> talks = new ArrayList<Talk>();
    public final Role[] role = new Role[32];
    /** What comes of a step where it isn't a talk: by name and step, or name and ending. */
    public final Map<String, String> results = new LinkedHashMap<String, String>();
    /** What somebody says to a neighbour whom they can't help. */
    public final Map<String, String> cant = new LinkedHashMap<String, String>();
    public final List<Gift> gifts = new ArrayList<Gift>();
    public final Map<String, String> no = new LinkedHashMap<String, String>();
    public final Map<String, Card> cards = new LinkedHashMap<String, Card>();
    public final Map<String, List<Line>> scenes = new LinkedHashMap<String, List<Line>>();

    public int who(String n) {
        if (n.equals("you")) return YOU;
        if (n.equals("X")) return X;
        if (n.equals("Y")) return Y;
        int i = id.indexOf(n);
        if (i < 0) throw new IllegalArgumentException("nobody is called " + n);
        return i;
    }
    public Talk talk(int who, int step, int partner) {
        for (Talk t : talks) if (t.who == who && t.step == step && t.partner == partner) return t;
        return null;
    }
    public Gift gift(String thing) { for (Gift g : gifts) if (g.thing.equals(thing)) return g; return null; }
    public List<Line> scene(String n) { List<Line> l = scenes.get(n); if (l == null) throw new IllegalArgumentException("no scene " + n); return l; }

    private static String after(String l) { return l.substring(l.indexOf('|') + 1).trim(); }

    /** A chapter; after may be the one before it, whose people keep their numbers here. */
    public Story(String text, Story after) {
        if (after != null) for (int i = 0; i < after.id.size(); i++) { id.add(after.id.get(i)); name.add(after.name.get(i)); band.add(after.band.get(i)); knows.add(new ArrayList<String>()); }
        List<Line> into = null;
        for (String raw : text.split("\n")) {
            String l = raw.trim();
            if (l.isEmpty()) { into = null; continue; }
            if (l.startsWith("#")) continue;
            if (into == null || starts(l)) {
                String[] w = l.split("\\s+");
                into = null;
                if (w[0].equals("rider")) {
                    int r = id.indexOf(w[1]);
                    if (r < 0) { r = id.size(); id.add(w[1]); name.add(w[2]); band.add(0); knows.add(new ArrayList<String>()); }
                    band.set(r, Integer.parseInt(w[3]));
                    for (int i = 4; i < w.length; i++) knows.get(r).add(w[i]);
                } else if (w[0].equals("way")) {
                    road = java.util.Arrays.copyOfRange(w, 1, w.length);
                } else if (w[0].equals("drive")) {
                    drive = new int[w.length - 1]; for (int i = 0; i < drive.length; i++) drive[i] = Integer.parseInt(w[i + 1]);
                } else if (w[0].equals("goal")) goal = Integer.parseInt(w[1]);
                else if (w[0].equals("thing")) things.add(w[1]);
                else if (w[0].equals("wait")) {
                    int[] o = new int[w.length - 2]; for (int i = 0; i < o.length; i++) o[i] = who(w[i + 2]);
                    waiting.put(w[1], o);
                } else if (w[0].equals("want")) {
                    Want a = new Want(); a.icon = w[3]; String[] p = l.split("\\|"); a.tag = p[1].trim(); a.help = p[2].trim(); a.words = p[3].trim(); want[who(w[1])][Integer.parseInt(w[2]) - 1] = a;
                } else if (w[0].equals("talk")) {
                    Talk t = new Talk(); t.who = who(w[1]); t.step = Integer.parseInt(w[2]) - 1; t.partner = who(w[3]);
                    if (w[4].length() == 1 && w[4].charAt(0) != '|') t.ending = w[4].charAt(0);
                    t.result = after(l);
                    talks.add(t); into = t.lines;
                } else if (w[0].equals("gift")) {
                    Gift g = new Gift(); g.thing = w[1]; g.who = who(w[2]); gifts.add(g); into = g.lines;
                } else if (w[0].equals("is")) {
                    Role q = new Role(); q.job = l.substring(l.indexOf(w[1]) + w[1].length(), l.indexOf('|')).trim(); q.wish = after(l); role[who(w[1])] = q;
                } else if (w[0].equals("result")) results.put(w[1] + " " + w[2], after(l));
                else if (w[0].equals("cant")) cant.put(l.substring(5, l.indexOf('|')).trim(), after(l));
                else if (w[0].equals("no")) no.put(w[1], after(l));
                else if (w[0].equals("card")) {
                    String[] p = l.split("\\|"); Card c = new Card(); c.words = p[1].trim(); c.because = p[2].trim(); cards.put(w[1] + " " + w[2], c);
                } else {
                    // scene NAME, between WHO, quarrel ivo milan, brothers A, letter goat
                    String n = w[0].equals("scene") ? w[1] : w[0] + (w.length > 1 && !w[0].equals("quarrel") ? " " + w[1] : "");
                    into = new ArrayList<Line>(); scenes.put(n, into);
                }
            } else into.add(line(l));
        }
    }

    private static final String[] WORDS = {"rider", "want", "talk", "gift", "is", "result", "cant", "no", "card", "scene", "between", "quarrel", "brothers", "letter", "way", "drive", "goal", "thing", "wait", "pass", "hide", "rest", "wake"};
    private static boolean starts(String l) {
        int s = l.indexOf(' ');
        String w = s < 0 ? l : l.substring(0, s);
        for (String k : WORDS) if (k.equals(w)) return true;
        return false;
    }

    private Line line(String l) {
        Line o = new Line();
        List<String> when = new ArrayList<String>();
        while (l.startsWith("[")) { int e = l.indexOf(']'); when.add(l.substring(1, e)); l = l.substring(e + 1).trim(); }
        if (l.startsWith("1 ") || l.startsWith("2 ")) { o.branch = l.charAt(0) - '0'; l = l.substring(2).trim(); }
        o.when = when.toArray(new String[0]);
        if (l.startsWith("?")) {
            o.ask = l.substring(1).split("/");
            for (int i = 0; i < o.ask.length; i++) o.ask[i] = o.ask[i].trim();
            return o;
        }
        if (l.startsWith("!")) {
            String[] d = l.substring(1).trim().split("\\s+!?");
            o.does = d[0] + (d.length > 1 ? " " + d[1] : "");
            return o;
        }
        int c = l.indexOf(": ");
        String who = l.substring(0, c);
        o.text = l.substring(c + 2).trim();
        int q = who.indexOf('?');
        if (q > 0) { o.instead = who(who.substring(q + 1).trim()); who = who.substring(0, q); }
        int k = who.indexOf('*');
        if (k > 0) { o.act = who.substring(k + 1); who = who.substring(0, k); }
        int p = who.indexOf('+');
        if (p > 0) { o.mood = who.substring(p + 1); who = who.substring(0, p); }
        o.who = who(who);
        return o;
    }
}
