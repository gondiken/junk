package far.sim;

/**
 * One move to finish, stored as a line of text:
 *   speeds | player ; player ; ... | known solution
 * A player is kind:x,z and then any of these, in decimetres: r&lt;touch&gt;,x,z,x,z... a run and the touch after which it begins (99 means
 * after their own pass); c,x,z... where they run with the ball when they get it; g&lt;n&gt; they pass on to player n without being asked.
 * Whoever is in the attack more than once has several of each, used in turn after each of their passes.
 * Kinds: a (team-mate, the first has the ball), d (guards a place), mN (follows team-mate N), w (free kick wall), k (keeper).
 * A fifth number after the speeds means a dead ball. start is the opening scene; ready is the first moment that is the person's.
 */
public final class Move {
    public final Field start = new Field(), ready;
    /** Whether the opening ever gets as far as something to decide. */
    public final boolean opens;
    public Kick[] way = new Kick[0];

    public Move(String line) {
        String[] p = line.split("\\|");
        String[] s = p[0].trim().split(",");
        start.dSpeed = Integer.parseInt(s[0]) / 100f; start.dDelay = Integer.parseInt(s[1]) / 100f;
        start.kSpeed = Integer.parseInt(s[2]) / 100f; start.kDelay = Integer.parseInt(s[3]) / 100f;
        start.dead = s.length > 4;
        String[] m = p[1].trim().split(";");
        start.men = new Man[m.length];
        for (int i = 0; i < m.length; i++) {
            String[] q = m[i].trim().split(":"), at = q[1].split(",");
            Man a = start.men[i] = new Man();
            a.x = a.hx = Integer.parseInt(at[0]) / 10f; a.z = a.hz = Integer.parseInt(at[1]) / 10f;
            char c = q[0].charAt(0);
            a.ours = c == 'a'; a.keeper = c == 'k'; a.wall = c == 'w';
            if (c == 'm') a.mark = Integer.parseInt(q[0].substring(1));
            for (int j = 2; j < q.length; j++) {
                String[] r = q[j].split(",");
                char t = r[0].charAt(0);
                if (t == 'g') { int g = Integer.parseInt(r[0].substring(1)); if (a.give < 0) a.give = g; else { a.gives = java.util.Arrays.copyOf(a.gives, a.gives.length + 1); a.gives[a.gives.length - 1] = g; } continue; }
                float[] v = new float[r.length - 1];
                for (int k = 0; k < v.length; k++) v[k] = Integer.parseInt(r[k + 1]) / 10f;
                if (t == 'c') { if (a.carry.length == 0) a.carry = v; else a.ways = add(a.ways, v); continue; }
                int from = Integer.parseInt(r[0].substring(1));
                if (a.route.length == 0) { a.route = v; a.from = from; }
                else { a.runs = add(a.runs, v); a.froms = java.util.Arrays.copyOf(a.froms, a.froms.length + 1); a.froms[a.froms.length - 1] = from; }
            }
        }
        start.place();
        for (Man a : start.men) if (a != start.men[0]) a.face = (float) Math.atan2(start.ballX - a.x, -(start.ballZ - a.z));
        Field f = start.copy();
        f.open();
        for (int i = 0; i < 1200 && !f.tick(); i++) { }
        ready = f.copy(); opens = f.result == Field.RECEIVED;
        if (p.length > 2 && !p[2].trim().isEmpty()) way = kicks(p[2].trim());
    }

    private static float[][] add(float[][] a, float[] v) { a = java.util.Arrays.copyOf(a, a.length + 1); a[a.length - 1] = v; return a; }

    public static Kick[] kicks(String s) {
        String[] k = s.trim().split(" ");
        Kick[] out = new Kick[k.length];
        for (int i = 0; i < k.length; i++) out[i] = Kick.parse(k[i]);
        return out;
    }

    public static String text(Field f) {
        StringBuilder b = new StringBuilder();
        b.append(Math.round(f.dSpeed * 100)).append(',').append(Math.round(f.dDelay * 100)).append(',').append(Math.round(f.kSpeed * 100)).append(',').append(Math.round(f.kDelay * 100)).append(f.dead ? ",1|" : "|");
        for (int i = 0; i < f.men.length; i++) {
            Man m = f.men[i];
            if (i > 0) b.append(';');
            b.append(m.ours ? "a" : m.keeper ? "k" : m.wall ? "w" : m.mark >= 0 ? "m" + m.mark : "d").append(':').append(Math.round((f.dead && i == f.holder ? f.ballX : m.x) * 10)).append(',').append(Math.round((f.dead && i == f.holder ? f.ballZ : m.z) * 10));
            if (m.route.length > 0) { b.append(":r").append(m.from); list(b, m.route); }
            for (int k = 0; k < m.runs.length; k++) { b.append(":r").append(m.froms[k]); list(b, m.runs[k]); }
            if (m.carry.length > 0) { b.append(":c"); list(b, m.carry); }
            for (float[] c : m.ways) { b.append(":c"); list(b, c); }
            if (m.give >= 0) b.append(":g").append(m.give);
            for (int g : m.gives) b.append(":g").append(g);
        }
        return b.toString();
    }

    private static void list(StringBuilder b, float[] v) { for (float x : v) b.append(',').append(Math.round(x * 10)); }
}
