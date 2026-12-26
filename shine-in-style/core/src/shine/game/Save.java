package shine.game;

/** What is kept between plays. Places are never moved: only add at the end. */
public final class Save {
    public static final int ROOMS = 45;
    public boolean sound = true, music = true, coach = true; public final int[] marks = new int[ROOMS]; public int open; // rooms open: 0 .. open
    public final int[] piece = new int[5]; public int flames = 1, flame, taught, tales, falls, ended; public final int[] with = {-1, -1}; public final java.util.BitSet folk = new java.util.BitSet(); public int endings, memory;
    public static Save read(String t) {
        Save s = new Save(); if (t == null) return s;
        for (String l : t.split("\n")) { int i = l.indexOf('='); if (i < 0) continue; String k = l.substring(0, i), v = l.substring(i + 1).trim(); try {
            if (k.equals("sound")) s.sound = v.equals("1"); else if (k.equals("music")) s.music = v.equals("1"); else if (k.equals("coach")) s.coach = v.equals("1"); else if (k.equals("marks")) list(v, s.marks); else if (k.equals("open")) s.open = Math.max(0, Math.min(ROOMS, Integer.parseInt(v))); else if (k.equals("piece")) list(v, s.piece); else if (k.equals("flames")) s.flames = Integer.parseInt(v) | 1; else if (k.equals("flame")) s.flame = Math.max(0, Math.min(5, Integer.parseInt(v)));
            else if (k.equals("taught")) s.taught = Integer.parseInt(v); else if (k.equals("tales")) s.tales = Integer.parseInt(v); else if (k.equals("ended")) s.ended = Integer.parseInt(v); else if (k.equals("endings")) s.endings = Integer.parseInt(v); else if (k.equals("memory")) s.memory = Integer.parseInt(v); else if (k.equals("with")) list(v, s.with); else if (k.equals("folk")) for (String q : v.split(",")) if (q.length() > 0) s.folk.set(Integer.parseInt(q)); } catch (NumberFormatException e) { /* A damaged line costs only itself. */ } }
        for (int i = 0; i < 2; i++) if (s.with[i] < 0 || s.with[i] > 4 || s.piece[s.with[i]] != 2) s.with[i] = -1; if ((s.flames >> s.flame & 1) == 0) s.flame = 0; return s;
    }
    private static void list(String v, int[] o) { String[] q = v.split(","); for (int i = 0; i < q.length && i < o.length; i++) o[i] = Integer.parseInt(q[i].trim()); }
    private static String join(int[] a) { StringBuilder b = new StringBuilder(); for (int i = 0; i < a.length; i++) b.append(i > 0 ? "," : "").append(a[i]); return b.toString(); }
    public String write() {
        StringBuilder f = new StringBuilder(); for (int i = folk.nextSetBit(0); i >= 0; i = folk.nextSetBit(i + 1)) f.append(f.length() > 0 ? "," : "").append(i);
        return "sound=" + (sound ? 1 : 0) + "\nmusic=" + (music ? 1 : 0) + "\ncoach=" + (coach ? 1 : 0) + "\nmarks=" + join(marks) + "\nopen=" + open + "\npiece=" + join(piece) + "\nflames=" + flames + "\nflame=" + flame + "\ntaught=" + taught + "\ntales=" + tales + "\nended=" + ended + "\nendings=" + endings + "\nmemory=" + memory + "\nwith=" + join(with) + "\nfolk=" + f + "\n";
    }
    public shine.sim.World.Kit kit() { shine.sim.World.Kit k = new shine.sim.World.Kit(); System.arraycopy(piece, 0, k.piece, 0, 5); k.flame = flame; k.with[0] = with[0]; k.with[1] = with[1]; return k; }
    public int given() { int n = 0; for (int p : piece) if (p == 2) n++; return n; }
}
