package qc.sim;

/** Tiebreak or short-set scoring. Player 0 is the near player. */
public final class Score {
    public final boolean tiebreakOnly;
    public final int target;      // points in a tiebreak, or games in a set
    public final int[] points = new int[2], games = new int[2];
    public boolean inTiebreak;
    public int winner = -1;
    public boolean gameJustWon;
    private final int firstServer;
    private int gamesPlayed;

    public Score(boolean tiebreakOnly, int target, int firstServer) {
        this.tiebreakOnly = tiebreakOnly;
        this.target = target;
        this.firstServer = firstServer;
        inTiebreak = tiebreakOnly;
    }

    public int server() {
        int base = (firstServer + gamesPlayed) & 1;
        if (!inTiebreak) return base;
        int p = points[0] + points[1];
        return ((p + 1) / 2 & 1) == 0 ? base : 1 - base;
    }

    /** True when serving from the right-hand (deuce) side. */
    public boolean deuceSide() {
        return ((points[0] + points[1]) & 1) == 0;
    }

    public void award(int p) {
        gameJustWon = false;
        if (winner >= 0) return;
        points[p]++;
        int goal = inTiebreak ? (tiebreakOnly ? target : 7) : 4;
        if (points[p] >= goal && points[p] - points[1 - p] >= 2) {
            if (tiebreakOnly) {
                winner = p;
                return;
            }
            games[p]++;
            gamesPlayed++;
            gameJustWon = true;
            boolean decided = inTiebreak || (games[p] >= target && games[p] - games[1 - p] >= 2);
            points[0] = points[1] = 0;
            if (decided) winner = p;
            inTiebreak = games[0] == target && games[1] == target;
        }
    }

    public String pointText(int p) {
        if (inTiebreak) return Integer.toString(points[p]);
        int a = points[p], b = points[1 - p];
        if (a >= 3 && b >= 3) return a > b ? "Ad" : "40";
        return a == 0 ? "0" : a == 1 ? "15" : a == 2 ? "30" : "40";
    }
}
