package qc.sim;

/** The reason a point was won. The words are chosen elsewhere; here it is only decided which reason is true. */
public final class Why {
    public static final int ACE = 0, DOUBLE = 1, GOLD = 2, OPEN = 3, DROP = 4, OVER = 5, PAST = 6, AIR = 7, REACH = 8, IDLE = 9,
            TROUBLE = 10, HARD = 11, LINE = 12, MISSED = 13, SLIP = 14, COUNT = 15;

    private Why() {}

    /** Whether the winner of the point made it happen, rather than being given it. */
    public static boolean earned(int why) {
        return why == ACE || why >= GOLD && why <= AIR || why == TROUBLE;
    }

    static int of(Match m, int winner, int result) {
        if (result == Match.R_ACE) return ACE;
        if (result == Match.R_DOUBLE) return DOUBLE;
        Stroke s = m.last;
        if (result == Match.R_WINNER) {
            if (m.untouched) return IDLE;
            if (s.drop) return DROP;
            if (s.depth < 6.5f) return s.lob ? OVER : PAST;
            if (s.chance && s.hard()) return GOLD;
            if (s.stroke >= Athlete.FORE_VOLLEY && s.stroke <= Athlete.SMASH && Math.abs(s.z) < 7) return AIR;
            return s.run >= 2.6f && Math.abs(s.landX - s.ox) >= 1.8f ? OPEN : REACH;
        }
        if (s.chance && s.hard()) return MISSED;
        // An error has a cause only if the same ball, with the same luck, lands in without it
        if (s.trouble && m.wouldLand(s, 1, s.shot.pace, false)) return TROUBLE;
        if (s.hard() && m.wouldLand(s, s.quality, 0.35f, false)) return HARD;
        if (m.wouldLand(s, s.quality, s.shot.pace, true)) return LINE;
        return SLIP;
    }
}
