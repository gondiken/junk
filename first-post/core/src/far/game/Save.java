package far.game;

import java.util.Map;
import java.util.TreeMap;

/** Everything that is remembered, stored as plain "key=value" lines on the phone and nowhere else. */
public final class Save {
    private final Map<String, String> m = new TreeMap<String, String>();
    private final Platform os;
    private boolean dirty;

    public Save(Platform os) {
        this.os = os;
        String s = os.load();
        if (s != null) for (String line : s.split("\n")) {
            int i = line.indexOf('=');
            if (i > 0) m.put(line.substring(0, i), line.substring(i + 1).trim());
        }
    }

    public String text(String k) { return m.get(k); }
    public void text(String k, String v) { if (!v.equals(m.put(k, v))) dirty = true; }

    public int get(String k, int d) {
        try {
            String s = m.get(k);
            return s == null ? d : Integer.parseInt(s);
        } catch (NumberFormatException e) {
            return d;
        }
    }

    public void put(String k, int v) { text(k, Integer.toString(v)); }
    public void clear() { m.clear(); dirty = true; }

    /** Writes to storage if anything changed. */
    public void flush() {
        if (!dirty) return;
        dirty = false;
        StringBuilder b = new StringBuilder();
        for (Map.Entry<String, String> e : m.entrySet()) b.append(e.getKey()).append('=').append(e.getValue()).append('\n');
        os.save(b.toString());
    }

    // ---- Progress ----------------------------------------------------------------------------------------------

    public boolean solved(int level) { return m.containsKey("move" + level); }
    public boolean first(int level) { return get("first" + level, 0) == 1; }

    public int solvedAt(int island) {
        int n = 0;
        for (int i = 0; i < 10; i++) if (solved(island * 10 + i)) n++;
        return n;
    }

    public int solved() {
        int n = 0;
        for (int i = 0; i < Moves.ALL; i++) if (solved(i)) n++;
        return n;
    }

    /** The next island opens after six stamps on the one before, or at once when chosen in settings. */
    public boolean open(int island) { return island == 0 || get("openall", 0) == 1 || solvedAt(island - 1) >= 6; }

    /** The first unsolved move on the furthest open island, or -1 when all are done. */
    public int next() {
        for (int i = 0; i < Moves.ALL; i++) if (open(i / 10) && !solved(i)) return i;
        return -1;
    }
}
