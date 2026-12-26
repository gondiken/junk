package nail.game;

import nail.sim.Who;

/** What has happened so far. Everybody who was met is a friend, has rusted or is broken for good. */
public final class Story {
    public static final int UNMET = 0, FRIEND = 1, RED = 2, BROKEN = 3, AWAY = 4;
    public final int[] is = new int[Who.COUNT];
    /** Who stayed behind at the bridge; -1 before. */
    public int left = -1;
    /** The place reached, and which of two calls was answered first (0 none, 1 or 2) in the first and the second fork. */
    public int at, first, second;
    /** Bottle caps brought over; filings that follow from battle to battle. */
    public int caps, follow = 14;
    public int broke; public boolean pins, scissorsRed;
    /** Who was won back from rust, one bit each: they hold more filings ever after. */
    public int rang;
    /** How often the player asked for less rust in the battle that waits. */
    public int thin;
    /** 0 dry, 1 damp, 2 wet. */
    public int hard = 1;
    public int tries;
    /** Battles each captain came along to, and what they chose to learn. */
    public final int[] fought = new int[Who.COUNT]; public final nail.sim.Perks perks = new nail.sim.Perks();
    /** Who comes along to the next battle, one bit for each; Nail always does. */
    public int team = 1; public static final int MOST = 4;

    /** Whether a captain may choose something new. */
    public boolean learns(int w) { int r = nail.sim.Perks.rank(fought[w]); for (int k = 0; k < r; k++) if (perks.has[w][k] == 0) return true; return false; }
    public boolean friend(int w) { return is[w] == FRIEND; }
    public int friends() { int k = 0; for (int i = 0; i < is.length; i++) if (is[i] == FRIEND) k++; return k; }

    public boolean comes(int w) { return friend(w) && (team >> w & 1) == 1; }
    public int coming() { int k = 0; for (int i = 0; i < is.length; i++) if (comes(i)) k++; return k; }
    public void join(int w) { is[w] = FRIEND; if (coming() < MOST) team |= 1 << w; }
    /** Sends one away or brings one along; when four already come, the last of them makes room. */
    public void swap(int w) { if (w == Who.NAIL || !friend(w)) return; if (comes(w)) team &= ~(1 << w); else { if (coming() >= MOST) for (int i = is.length - 1; i > 0; i--) if (comes(i)) { team &= ~(1 << i); break; } team |= 1 << w; } }
    /** Fills up the team when somebody has gone. */
    public void tidy() { team |= 1; for (int i = 0; i < is.length; i++) if (!friend(i)) team &= ~(1 << i); for (int i = 0; i < is.length && coming() < Math.min(MOST, friends()); i++) if (friend(i)) team |= 1 << i; }
    /** Filings a captain starts a battle with. */
    public int start(int w) { return Math.min(Who.HOLD[w], 20 + follow * Who.HOLD[w] / 90 + caps); }

    public String write() {
        StringBuilder b = new StringBuilder("1"); for (int v : is) b.append(' ').append(v);
        for (int v : new int[]{left, at, first, second, caps, follow, broke, rang, thin, pins ? 1 : 0, scissorsRed ? 1 : 0, hard, tries, team}) b.append(' ').append(v);
        for (int i = 0; i < is.length; i++) { b.append(' ').append(fought[i]); for (int v : perks.has[i]) b.append(' ').append(v); }
        return b.toString();
    }
    public static Story read(String t) {
        try {
            String[] q = t.trim().split(" "); Story s = new Story(); int i = 1; for (int k = 0; k < s.is.length; k++) s.is[k] = Integer.parseInt(q[i++]);
            s.left = n(q, i++); s.at = n(q, i++); s.first = n(q, i++); s.second = n(q, i++); s.caps = n(q, i++); s.follow = n(q, i++); s.broke = n(q, i++); s.rang = n(q, i++); s.thin = n(q, i++); s.pins = n(q, i++) == 1; s.scissorsRed = n(q, i++) == 1; s.hard = n(q, i++); s.tries = n(q, i++); s.team = n(q, i++);
            for (int k = 0; k < s.is.length; k++) { s.fought[k] = n(q, i++); for (int r = 0; r < 3; r++) s.perks.has[k][r] = n(q, i++); }
            return s;
        } catch (RuntimeException e) { return null; }
    }
    private static int n(String[] q, int i) { return Integer.parseInt(q[i]); }
    public Story copy() { return read(write()); }
}
