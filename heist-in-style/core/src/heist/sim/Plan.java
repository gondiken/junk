package heist.sim;

import java.util.Arrays;

/** What one thief is told to do, one thing after the other. */
public final class Plan {
    public static final int GO = 0, WAIT = 1, USE = 2;
    /** Things to use beyond the ones in rooms: the key of a guard, a key lying about, bait put down. */
    public static final int KEY = 1000, BAIT = 2000, RIDE = 3000;
    public int n; public int[] op = new int[16], arg = new int[16];
    public Plan add(int o, int a) {
        if (o == WAIT && n > 0 && op[n - 1] == WAIT) { arg[n - 1] += a; return this; }
        if (n == op.length) { op = Arrays.copyOf(op, n * 2); arg = Arrays.copyOf(arg, n * 2); } op[n] = o; arg[n++] = a; return this;
    }
    public Plan copy() { Plan p = new Plan(); p.n = n; p.op = op.clone(); p.arg = arg.clone(); return p; }
    public void set(Plan o) { n = o.n; op = o.op.clone(); arg = o.arg.clone(); }
    public void clear() { n = 0; }
    public boolean same(Plan o) { if (o.n != n) return false; for (int i = 0; i < n; i++) if (op[i] != o.op[i] || arg[i] != o.arg[i]) return false; return true; }
    public String text() { StringBuilder b = new StringBuilder(); for (int i = 0; i < n; i++) b.append(i > 0 ? " " : "").append("gwu".charAt(op[i])).append(arg[i]); return b.toString(); }
    public static Plan read(String s) { Plan p = new Plan(); for (String t : s.trim().split("\\s+")) if (t.length() > 1) p.add("gwu".indexOf(t.charAt(0)), Integer.parseInt(t.substring(1))); return p; }
}
