package sis.game;

import java.util.HashMap;
import sis.sim.Kind;

/** What is remembered between games, as lines of name=value. */
public final class Save {
    private final Platform device;
    private final HashMap<String, Integer> v = new HashMap<String, Integer>();

    public Save(Platform d) {
        device = d;
        String t = d.load();
        if (t != null) for (String l : t.split("\n")) {
            int e = l.indexOf('=');
            if (e > 0) try { v.put(l.substring(0, e), Integer.parseInt(l.substring(e + 1).trim())); } catch (NumberFormatException x) { /* A damaged line is left out. */ }
        }
    }

    public int get(String k, int other) { Integer i = v.get(k); return i == null ? other : i; }
    public void set(String k, int i) {
        v.put(k, i);
        StringBuilder s = new StringBuilder();
        for (String q : new java.util.TreeSet<String>(v.keySet())) s.append(q).append('=').append(v.get(q)).append('\n');
        device.save(s.toString());
    }

    /** How many stops are behind you. */
    public int won() { return Math.max(0, Math.min(Road.STOPS, get("won", 0))); }

    public boolean owns(int animal) {
        if (animal < 6) return true;
        for (int i = 0; i < won(); i++) if (Road.stop(i).prize == Road.ANIMAL && Road.stop(i).prizeId == animal) return true;
        return false;
    }
    public boolean ownsCoat(int animal) {
        for (int i = 0; i < won(); i++) if (Road.stop(i).prize == Road.COAT && Road.stop(i).prizeId == animal) return true;
        return false;
    }
    public boolean ownsHead(int h) {
        if (h == 0) return true;
        for (int i = 0; i < won(); i++) if (Road.stop(i).prize == Road.HEAD && Road.stop(i).prizeId == h) return true;
        return false;
    }
    /** Whether the coach gives lessons and says why animals fell. */
    public boolean coach() { return get("coach", 1) == 1; }
    public boolean taught(int lesson) { return get("taught" + lesson, 0) >= 1; }
    /** Whether every pile of the lesson was solved. */
    public boolean learnt(int lesson) { return get("taught" + lesson, 0) == 2; }
    public int coat(int animal) { return animal < Kind.COUNT && ownsCoat(animal) ? get("coat" + animal, 1) : 0; }
    public int head() { int h = get("head", 0); return h < 0 || h > 10 || !ownsHead(h) ? 0 : h; }
    public int[] owned() {
        int n = 0;
        int[] o = new int[Kind.COUNT];
        for (int i = 0; i < Kind.COUNT; i++) if (owns(i)) o[n++] = i;
        return java.util.Arrays.copyOf(o, n);
    }
}
