package heist.game;

import heist.gfx.Files;
import heist.sim.*;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/** All jobs: those of the story by building, and the endless ones, which the phone goes on making when the ones found beforehand run out. */
public final class Levels {
    static final class House { String name; int first, count; }
    final List<House> houses = new ArrayList<House>(); private final List<String[]> jobs = new ArrayList<String[]>(), more = new ArrayList<String[]>(); private final List<String> names = new ArrayList<String>();
    public Levels(Files f) {
        String[] l; try { l = new String(f.file("jobs.txt"), "UTF-8").split("\n"); } catch (java.io.UnsupportedEncodingException e) { throw new IllegalStateException(e); } List<String> cur = new ArrayList<String>(); boolean endless = false; String name = "";
        for (String s : l) { if (s.startsWith("b ")) { House h = new House(); h.name = s.substring(2); h.first = jobs.size(); houses.add(h); } else if (s.equals("endless")) endless = true; else if (s.startsWith("name ")) name = s.substring(5); else if (s.length() > 0) cur.add(s); else if (!cur.isEmpty()) { String[] a = cur.toArray(new String[0]); cur.clear(); if (endless) more.add(a); else { jobs.add(a); names.add(name); houses.get(houses.size() - 1).count++; } } }
    }
    public int count() { return jobs.size(); }
    public int ready() { return more.size(); }
    public Job job(int n) { return Job.read(jobs.get(n)); }
    public String name(int n) { return names.get(n); }
    int house(int n) { int h = 0; while (h < houses.size() - 1 && n >= houses.get(h + 1).first) h++; return h; }
    /** The endless job of a number, or null when it still has to be made. */
    public Job endless(int n) { return n < more.size() ? Job.read(more.get(n)) : null; }
    /** Takes a while. */
    public Job make(int n) { Maker.Made m = Maker.endless(n); return m == null ? endless(n % more.size()) : m.job; }
    static String place(int n) {
        String[] a = {"Button", "Umbrella", "Cheese", "Clockwork", "Marble", "Velvet", "Lighthouse", "Pickle", "Harbour", "Copper", "Teapot", "Moonlight", "Feather", "Ginger", "Trombone", "Walnut", "Lemon", "Postcard", "Biscuit", "Thunder", "Mitten", "Parrot", "Domino"}, b = {"Bank", "Museum", "Hotel", "Palace", "Archive", "Gallery", "Tower", "Club", "Factory", "Villa", "Library", "Institute", "Theatre"}; return a[(n * 7 + 3) % a.length] + " " + b[(n * 5 + n / 13) % b.length];
    }
    /** Which trick somebody meets here, for the first time seen: bits as in Maker. */
    static int tricks(Job j) {
        int t = 0; for (int e = 0; e < j.cells; e++) { int k = j.x(e) == j.w - 1 ? Job.OPEN : j.edge[e]; if (k == Job.DETECTOR) t |= Maker.DETECT; else if (k >= Job.LASER) t |= Maker.LASER; else if (k >= Job.LOCK && k < Job.SHUTTER) t |= Maker.LOCKS; if (j.up[e] == Job.LIFT) t |= Maker.LIFT; if (j.duct[e]) t |= Maker.DUCT; if (j.dark[e]) t |= Maker.DARK; }
        for (Job.Thing q : j.things) t |= q.kind == Job.WARDROBE || q.kind == Job.VASE ? Maker.HIDE : q.kind == Job.KETTLE ? Maker.TEA : q.kind == Job.PHONE ? Maker.PHONE : q.kind == Job.CLOCK ? Maker.CLOCK : q.kind == Job.SWITCH ? Maker.SWITCH : q.kind == Job.PLATE ? Maker.PLATE : 0; for (Job.Guard g : j.guards) { if (g.kind == Job.DOG) t |= Maker.DOGS; if (g.kind == Job.PORTER) t |= Maker.TROLLEY; if (g.hip) t |= Maker.HIP; if (g.timid) t |= Maker.TIMID; if (g.deaf) t |= Maker.DEAF; if (g.sleeper) t |= Maker.SLEEP; if (g.key >= 0 && j.keys.get(g.key).belly) t |= Maker.BELLY; } if (j.cameras.size() > 0) t |= Maker.CAMS; for (int c : j.crew) if (c == Job.NANA) t |= Maker.NANA; for (Job.Loot l : j.loots) if (l.heavy) t |= Maker.HEAVY; return t;
    }
}
