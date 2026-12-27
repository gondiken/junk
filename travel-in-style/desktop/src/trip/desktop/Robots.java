package trip.desktop;

import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.TreeMap;
import trip.story.Story;
import trip.story.Trip;

/**
 * Plays whole journeys without pictures: Robots N. Three players: one seats people anywhere, one is a beginner who reads the pictures but
 * moves few people, one finds the best seating for every stretch. Shows tickets, words read and endings.
 */
public final class Robots {
    static Story s;
    static Random r = new Random(1);

    static int words(List<Story.Line> l) { int n = 0; for (Story.Line x : l) if (x.text != null) n += x.text.split(" ").length; return n; }

    /** What a seating is worth. eye: 1 for somebody who knows every rule, 0 for somebody who only goes by the pictures. */
    static float value(Trip t, float eye) {
        float v = 0;
        int[][] d = {{t.seat[0], t.seat[1], t.seat[2], t.seat[3]}, {t.emilAboard ? t.EMIL : -1, t.seat[4], t.seat[5], t.seat[6]}};
        if (eye >= 1) { for (Trip.Event e : t.plan()) v += e.kind == Trip.HELP ? 10 * e.help.size() : e.kind == Trip.BETWEEN || e.kind == Trip.BROTHERS ? 20 : e.kind == Trip.PASS || e.kind == Trip.REST ? 10 : e.kind == Trip.LETTER ? 10 : e.kind == Trip.QUARREL ? -5 : 1; return v; }
        for (int[] p : d) for (int i = 0; i + 1 < p.length; i++) for (int k = 0; k < 2; k++) {
            int a = p[i + k], b = p[i + 1 - k];
            if (a < 0 || b < 0 || t.mind(a) == null) continue;
            int n = s.knows.get(b).indexOf(t.mind(a).icon);
            if (n >= 0) v += 10;
            if (t.mind(a).icon.equals("ear") && i + 2 < p.length && k == 0 && b >= 0 && p[i + 2] == t.TILDA) v += 6;
            if (t.mind(a).icon.equals("brother") && (b == t.IVO || b == t.MILAN)) v += 5;
        }
        return v;
    }

    static void arrange(Trip t, String who) {
        if (who.equals("random")) { for (int i = 0; i < 7; i++) swap(t, i, r.nextInt(7)); return; }
        // Tries swaps; the beginner stops after a few.
        float eye = who.equals("best") ? 1 : 0;
        int tries = who.equals("best") ? 1500 : 14;
        int[] top = t.seat.clone();
        float v = value(t, eye);
        for (int n = 0; n < tries; n++) {
            int[] old = t.seat.clone();
            for (int k = 0; k < 1 + r.nextInt(3); k++) swap(t, r.nextInt(7), r.nextInt(7));
            float w = value(t, eye);
            if (w >= v) { v = w; top = t.seat.clone(); } else System.arraycopy(old, 0, t.seat, 0, 7);
        }
        System.arraycopy(top, 0, t.seat, 0, 7);
    }
    static void swap(Trip t, int a, int b) { if (t.gone(a) || t.gone(b)) return; int x = t.seat[a]; t.seat[a] = t.seat[b]; t.seat[b] = x; }

    public static void arrangeFor(Trip t, String who) { s = t.s; arrange(t, who); }

    /** How often there is tape for one more talk on a stretch: about 0.1 for somebody who never drives fast, 0.8 for a good driver. */
    static float tape;
    static int read;
    static void bonus(Trip t, String who) {
        List<Integer> p = new ArrayList<Integer>();
        for (int x : t.seat) if (x >= 0) p.add(x);
        if (t.emilAboard) p.add(t.EMIL);
        Trip.Event best = null; int bv = -1;
        for (int n = 0; n < (who.equals("random") ? 1 : who.equals("best") ? 200 : 12); n++) {
            int a = p.get(r.nextInt(p.size())), b = p.get(r.nextInt(p.size()));
            if (a == b) continue;
            Trip.Event e = t.together(a, b);
            if (e == null) continue;
            int v = e.kind == Trip.HELP ? 10 * e.help.size() : e.kind == Trip.BROTHERS ? 20 : e.kind == Trip.LETTER ? 9 : 1;
            if (v > bv) { bv = v; best = e; }
        }
        if (best != null) { read += words(best.lines); t.apply(best); }
    }

    static Trip play(String who, int ways) {
        Trip t = new Trip(s);
        read = 260;
        for (int k = 0; k < 4; k++) t.way[1 + k * 2] = ways >> k & 1;
        for (t.place = 0; t.place < t.road.length; ) {
            String p = t.here();
            for (int w : t.waiting(p)) {
                if (t.room() == 0) for (int i = 0; i < 7; i++) if (t.seat[i] >= 0 && t.seat[i] != t.BRUNO && t.seat[i] != t.SAMI && !(t.seat[i] == t.PIA && !t.done(t.VIKTOR)) && t.done(t.seat[i]) && (who.equals("random") || r.nextInt(3) > 0)) { t.seat[i] = -1; break; }
                t.met[w] = true;
                for (int i = 0; i < 7; i++) if (t.seat[i] < 0 && !t.gone(i)) { t.seat[i] = w; break; }
            }
            if (p.equals("houses") && t.BRUNO < 0) { t.things.add("blanket"); t.things.add("parcel"); }
            if (p.equals("town") || p.equals("forest") || (t.BRUNO < 0 ? p.equals("lemon") || p.equals("harbour") : p.equals("mill") || p.equals("lake"))) bonus(t, who);
            if ((p.equals("snow") || p.equals("gorge")) && t.BRUNO >= 0) t.does(r.nextInt(2) == 0 ? "long" : "cap");
            else if (p.equals("snow") || p.equals("gorge")) if (r.nextInt(2) == 0) t.does(p.equals("snow") ? "page" : "left"); else if (t.spare()) t.does("bench");
            if (p.equals("tunnel") && t.BRUNO < 0 && !t.done(t.EMIL)) {
                for (int x : t.seat) if (x >= 0 && !who.equals("random") && !t.done(t.EMIL)) { Trip.Event e = t.together(t.EMIL, x); if (e != null && e.kind == Trip.HELP) for (Story.Talk k : e.help) if (k.who == t.EMIL) { t.apply(e); break; } }
                if (!t.done(t.EMIL)) t.emilAboard = false;
            }
            if (t.place + 1 >= t.road.length) break;
            for (t.driven = 0; t.driven < t.stretches(t.place + 1); t.driven++) {
                for (String g : new ArrayList<String>(t.things)) for (int x : t.seat.clone()) if (x >= 0 && (who.equals("best") || r.nextInt(who.equals("random") ? 14 : 5) == 0)) { Trip.Event e = t.give(g, x); if (e != null) { read += words(e.lines); t.apply(e); } }
                arrange(t, who);
                for (Trip.Event e : t.plan()) { read += words(e.lines); t.apply(e); }
                if (r.nextFloat() < tape) { Trip.Event e = t.tied(true); if (e != null) { read += words(e.lines); t.apply(e); } }
            }
            t.driven = 0; t.place++;
            Trip back = Trip.read(s, t.write());
            if (back == null || !back.write().equals(t.write())) throw new IllegalStateException("not kept: " + t.write());
        }
        return t;
    }

    /** What is shown must hold: whoever is seen to know about something has a talk with everybody who asks for it, if the two can ever meet. */
    static void rules(Story before) {
        for (int x = 0; x < s.id.size(); x++) {
            String n = s.id.get(x);
            if (s.want[x][0] == null) continue;
            if (s.role[x] == null) System.out.println("nobody says who this is: " + n);
            if (!s.cant.containsKey(n)) System.out.println("no answer for a neighbour: " + n);
            for (int k = 0; k < 3 && s.want[x][k] != null; k++) for (int y = 0; y < s.id.size(); y++) {
                if (x == y || !s.knows.get(y).contains(s.want[x][k].icon) || s.talk(x, k, y) != null || apart(x, y) || n.equals("nadia") && k == 0 && s.id.get(y).equals("emil")) continue;
                System.out.println("looks as if they could help, but has no talk: " + s.id.get(y) + " for " + n + " " + (k + 1) + " " + s.want[x][k].icon);
            }
        }
        for (Story.Talk t : s.talks) { if (t.result == null || t.result.isEmpty()) System.out.println("nothing comes of " + s.id.get(t.who) + " " + t.step); long_(t.lines, s.id.get(t.who) + " " + (t.step + 1) + " " + s.id.get(t.partner)); }
        for (String k : s.scenes.keySet()) long_(s.scenes.get(k), k);
    }
    static void long_(List<Story.Line> l, String where) { for (Story.Line q : l) if (q.text != null && q.text.length() > 105) System.out.println("long line in " + where + ": " + q.text.length()); }
    /** Two who wait on different arms of the same fork. */
    static boolean apart(int x, int y) {
        for (String w : s.road) { String[] k = w.split("/"); if (k.length == 2 && (in(k[0], x) && in(k[1], y) || in(k[0], y) && in(k[1], x))) return true; }
        return false;
    }
    static boolean in(String place, int x) { int[] o = s.waiting.get(place); if (o != null) for (int q : o) if (q == x) return true; return false; }

    public static void main(String[] a) throws Exception {
        Story one = new Story(new String(Files.readAllBytes(Paths.get("assets/story.txt")), "UTF-8"), null);
        s = a.length > 1 && a[1].startsWith("2") ? new Story(new String(Files.readAllBytes(Paths.get("assets/story2.txt")), "UTF-8"), one) : one;
        for (Story.Talk t : s.talks) { String i = s.want[t.who][t.step].icon; if (!s.knows.get(t.partner).contains(i)) System.out.println("RULE BROKEN: " + s.id.get(t.partner) + " does not know " + i + " for " + s.id.get(t.who)); }
        for (int x = 0; x < s.id.size(); x++) for (String k : s.knows.get(x)) { boolean used = false; for (Story.Talk t : s.talks) used |= t.partner == x && s.want[t.who][t.step].icon.equals(k); if (!used) System.out.println("never needed: " + s.id.get(x) + " " + k); }
        rules(one);
        int n = Integer.parseInt(a[0]);
        if (a.length > 2) tape = Float.parseFloat(a[2]);
        for (String who : new String[]{"random", "beginner", "best"}) {
            StringBuilder b = new StringBuilder();
            int sum = 0, open = 0, rd = 0, emil = 0;
            TreeMap<String, Integer> ends = new TreeMap<String, Integer>();
            int[] byWay = new int[16];
            for (int w = 0; w < 16; w++) for (int i = 0; i < n; i++) {
                Trip t = play(who, w);
                int c = t.punched.size();
                sum += c; byWay[w] += c; rd += read; if (c >= s.goal) open++; if (t.done(t.EMIL)) emil++;
                for (int x = 0; x < s.id.size(); x++) if (t.met[x]) { String k = s.id.get(x) + " " + t.card(x); Integer q = ends.get(k); ends.put(k, q == null ? 1 : q + 1); if (!s.cards.containsKey(k)) throw new IllegalStateException("no card " + k); }
            }
            float m = n * 16f;
            for (int w = 0; w < 16; w++) b.append(String.format(" %.1f", byWay[w] / (float) n));
            System.out.println(String.format("%-9s tickets %.1f, road open %.0f%%, Emil through %.0f%%, words %.0f, by way%s", who, sum / m, open * 100 / m, emil * 100 / m, rd / m, b));
            if (a.length > 1 && a[1].endsWith("ends")) System.out.println("  " + ends);
        }
    }
}
