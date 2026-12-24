package far.sim;

/**
 * One move to finish, stored as a line of text:
 *   speeds | player ; player ; ... | known solution
 * A player is kind:x,z[:touch:x,z,x,z...] in decimetres. Kinds: a (team-mate, the first has the ball), d (guards a place),
 * mN (follows team-mate N), w (free kick wall), k (keeper). "touch" is when the run starts; 99 means after their own pass.
 */
public final class Move {
    public final Field start = new Field();
    public Kick[] way = new Kick[0];

    public Move(String line) {
        String[] p = line.split("\\|");
        String[] s = p[0].trim().split(",");
        start.dSpeed = Integer.parseInt(s[0]) / 100f; start.dDelay = Integer.parseInt(s[1]) / 100f;
        start.kSpeed = Integer.parseInt(s[2]) / 100f; start.kDelay = Integer.parseInt(s[3]) / 100f;
        String[] m = p[1].trim().split(";");
        start.men = new Man[m.length];
        for (int i = 0; i < m.length; i++) {
            String[] q = m[i].trim().split(":"), at = q[1].split(",");
            Man a = start.men[i] = new Man();
            a.x = a.hx = Integer.parseInt(at[0]) / 10f; a.z = a.hz = Integer.parseInt(at[1]) / 10f;
            char c = q[0].charAt(0);
            a.ours = c == 'a'; a.keeper = c == 'k'; a.wall = c == 'w';
            if (c == 'm') a.mark = Integer.parseInt(q[0].substring(1));
            if (q.length > 3) {
                a.from = Integer.parseInt(q[2]);
                String[] r = q[3].split(",");
                a.route = new float[r.length];
                for (int k = 0; k < r.length; k++) a.route[k] = Integer.parseInt(r[k]) / 10f;
            }
        }
        start.place();
        for (Man a : start.men) if (a != start.men[0]) a.face = (float) Math.atan2(start.ballX - a.x, -(start.ballZ - a.z));
        if (p.length > 2 && !p[2].trim().isEmpty()) way = kicks(p[2].trim());
    }

    public static Kick[] kicks(String s) {
        String[] k = s.trim().split(" ");
        Kick[] out = new Kick[k.length];
        for (int i = 0; i < k.length; i++) out[i] = Kick.parse(k[i]);
        return out;
    }

    public static String text(Field f) {
        StringBuilder b = new StringBuilder();
        b.append(Math.round(f.dSpeed * 100)).append(',').append(Math.round(f.dDelay * 100)).append(',').append(Math.round(f.kSpeed * 100)).append(',').append(Math.round(f.kDelay * 100)).append('|');
        for (int i = 0; i < f.men.length; i++) {
            Man m = f.men[i];
            if (i > 0) b.append(';');
            b.append(m.ours ? "a" : m.keeper ? "k" : m.wall ? "w" : m.mark >= 0 ? "m" + m.mark : "d").append(':').append(Math.round(m.x * 10)).append(',').append(Math.round(m.z * 10));
            if (m.route.length > 0) {
                b.append(':').append(m.from).append(':');
                for (int k = 0; k < m.route.length; k++) b.append(k > 0 ? "," : "").append(Math.round(m.route[k] * 10));
            }
        }
        return b.toString();
    }
}
