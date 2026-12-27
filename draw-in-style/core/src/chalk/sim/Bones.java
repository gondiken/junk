package chalk.sim;

import java.io.*;

/** How every creature is put together: its pieces in painting order, what each hangs on and where. Read from the head of each piece in beasts.bin. */
public final class Bones {
    public static final class Piece { public String name; public int parent, id; public float ax, ay; public float x0, y0, x1, y1; /** Behind the body: painted darker. */ public boolean far; }
    private final java.util.Map<String, Piece[]> kinds = new java.util.LinkedHashMap<String, Piece[]>(); public int count;
    public Bones(byte[] file) {
        try { DataInputStream in = new DataInputStream(new ByteArrayInputStream(file)); int n = count = in.readUnsignedShort(); java.util.Map<String, java.util.List<Piece>> all = new java.util.LinkedHashMap<String, java.util.List<Piece>>(); java.util.Map<Piece, String> up = new java.util.HashMap<Piece, String>();
            for (int i = 0; i < n; i++) { Piece p = new Piece(); String s = word(in), q = word(in); int dot = s.indexOf('.'); String kind = s.substring(0, dot); p.name = s.substring(dot + 1); p.id = i; p.ax = in.readShort() / 1000f; p.ay = in.readShort() / 1000f; p.x0 = in.readShort() / 120f; p.y1 = -in.readShort() / 120f; p.x1 = in.readShort() / 120f; p.y0 = -in.readShort() / 120f; p.far = p.name.matches("[hf]f[ul]|wf[io]|eyef|finf|tuskf|legf|pin"); up.put(p, q); if (!all.containsKey(kind)) all.put(kind, new java.util.ArrayList<Piece>()); all.get(kind).add(p);
                int g = in.readUnsignedShort(); for (int k = 0; k < g; k++) { in.readInt(); in.readShort(); int w = in.readShort(), h = in.readShort(); skip(in, w * h * 4); } skip(in, in.readInt() * 20); }
            for (String k : all.keySet()) { Piece[] a = all.get(k).toArray(new Piece[0]); for (Piece p : a) { p.parent = -1; for (int i = 0; i < a.length; i++) if (a[i].name.equals(up.get(p))) p.parent = i; if (p.parent < 0) { p.ax = 0; p.ay = 0; } } kinds.put(k, a); }
        } catch (IOException e) { throw new RuntimeException(e); }
    }
    private static void skip(DataInputStream in, int n) throws IOException { while (n > 0) { int k = in.skipBytes(n); if (k <= 0) throw new EOFException(); n -= k; } }
    public static String word(DataInputStream in) throws IOException { int n = in.readUnsignedShort(); byte[] b = new byte[n]; in.readFully(b); return new String(b, "UTF-8"); }
    public Piece[] of(String kind) { Piece[] p = kinds.get(kind); if (p == null) throw new IllegalArgumentException(kind); return p; }
}
