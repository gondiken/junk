package shine.sim;

import shine.gfx.Light;

/** One room as written in assets/rooms.txt. Rows run from the top; places here count from the bottom left. */
public final class Room implements Light.Walls {
    public final int id, w, h; public final String theme, name, opts; public final char[] c;
    /** Rooms 45 to 51 are lessons, those from here on are memories. */
    public static final int MEMORY = 52;
    /** The first of the people met here. */
    public int folk;
    private Room(int id, String theme, String opts, String name, java.util.List<String> m) {
        this.id = id; this.theme = theme; this.opts = opts; this.name = name; int ww = 0; for (String s : m) ww = Math.max(ww, s.length()); w = ww; h = m.size(); c = new char[w * h];
        for (int y = 0; y < h; y++) { String s = m.get(h - 1 - y); for (int x = 0; x < w; x++) c[y * w + x] = x < s.length() ? s.charAt(x) : ' '; }
    }
    public static Room[] read(String text) {
        java.util.List<Room> out = new java.util.ArrayList<Room>(); java.util.List<String> m = null; String[] head = null; int folk = 0;
        for (String l : (text + "\nroom end").split("\n")) {
            if (l.startsWith("room")) {
                if (head != null) { StringBuilder n = new StringBuilder(); for (int i = 4; i < head.length; i++) n.append(i > 4 ? " " : "").append(head[i]); Room r = new Room(out.size(), head[2], head[3], n.toString(), m); r.folk = folk; folk += r.people(); out.add(r); }
                head = l.split(" "); m = new java.util.ArrayList<String>();
            } else if (l.startsWith("|")) { String s = l.substring(1); if (s.endsWith("|")) s = s.substring(0, s.length() - 1); m.add(s); }
        }
        return out.toArray(new Room[0]);
    }
    /** A number from the room's options, such as waves:3; 0 when it isn't there. */
    public float opt(String k) { for (String s : opts.split(",")) if (s.startsWith(k + ":")) return Float.parseFloat(s.substring(k.length() + 1)); return 0; }
    /** People who rise from the floor later on, one word for each lot. */
    public String[] more() { for (String s : opts.split(",")) if (s.startsWith("more:")) return s.substring(5).split("\\."); return new String[0]; }
    /** How many there are to bring back here. */
    public int people() { int n = count("aschwrtpm"); for (String s : more()) n += s.length(); return n; }
    public int count(String kinds) { int n = 0; for (char k : c) if (kinds.indexOf(k) >= 0) n++; return n; }
    public char at(int x, int y) { return x < 0 || y < 0 || x >= w || y >= h ? '#' : c[y * w + x]; }
    public static boolean solid(char k) { return k == '#' || k == ' ' || k == 'G' || k == '/' || k == '\\'; }
    /** Which half of a slanting cell is filled: true when it is the upper one. The same rule as slant() in art/rooms.py. */
    public boolean upper(int x, int y) {
        int up = s(x, y + 1), down = s(x, y - 1), left = s(x - 1, y), right = s(x + 1, y);
        return at(x, y) == '/' ? left + up >= right + down : right + up >= left + down;
    }
    private int s(int x, int y) { return solid(at(x, y)) ? 1 : 0; }
    /** Is this spot inside a wall, seen exactly? */
    public boolean inWall(float x, float y) {
        int cx = (int) Math.floor(x), cy = (int) Math.floor(y); char k = at(cx, cy); if (k != '/' && k != '\\') return solid(k);
        float u = x - cx, v = y - cy; return k == '/' ? (v > u) == upper(cx, cy) : (v > 1 - u) == upper(cx, cy);
    }
    @Override public boolean wall(int x, int y) { return solid(at(x, y)) && at(x, y) != '/' && at(x, y) != '\\'; }
}
