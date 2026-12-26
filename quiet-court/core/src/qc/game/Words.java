package qc.game;

import qc.sim.Why;

/** What the coach says about points and matches. Every line has to be true whenever it is shown. */
final class Words {
    private Words() {}

    private static final String[] MINE = {"They could not reach it", "They missed two serves", "Gold ball, hit hard", "Into the open court", "Too far for them to run", "Over their head",
        "Past them at the net", "Hit in the air: no time for them", "They could not reach it", "They did not swing", "You got them off balance", "They hit too hard", "They aimed too near the line", "They missed a gold ball", "They made a small mistake"};
    private static final String[] THEIRS = {"You could not reach it", "You missed two serves", "They hit your weak ball hard", "Into your open court", "Too far for you to run", "Over your head",
        "Past you at the net", "Hit in the air: no time for you", "You could not reach it", "No swipe in time", "You hit it off balance", "Too hard without gold", "You aimed too near the line", "You missed a gold ball", "You made a small mistake"};
    /** For the count at the end, read as "won by". */
    static final String[] SUM = {"Ace", "Missed serves", "Gold ball, hit hard", "Open court", "Drop shot", "Over the head", "Past the net player", "Hit in the air",
        "Out of reach", "No swipe in time", "Got them off balance", "Hit too hard", "Too near the line", "Missed gold ball", "Small mistake"};

    /** A mistake counts for the other side, so it is told apart whose it was. */
    static boolean mistake(int why) {
        return why == Why.DOUBLE || why == Why.IDLE || why == Why.HARD || why == Why.LINE || why == Why.MISSED || why == Why.SLIP;
    }

    static String sum(int why, int winner) {
        return !mistake(why) ? SUM[why] : why == Why.HARD && winner == 1 ? "You hit too hard" : point(why, winner);
    }

    static String point(int why, int winner) {
        return (winner == 0 ? MINE : THEIRS)[why];
    }

    /** The lesson that helps against losing points in this way, or -1. */
    static int lesson(int why) {
        switch (why) {
            case Why.GOLD: case Why.OPEN: case Why.TROUBLE: case Why.DROP: return Lesson.HIGH;
            case Why.HARD: case Why.MISSED: return Lesson.GOLD;
            case Why.AIR: return Lesson.NET;
            case Why.PAST: case Why.OVER: return Lesson.COME;
            default: return -1;
        }
    }

    static String advice(int lesson) {
        switch (lesson) {
            case Lesson.OPEN: return "Hit away from them, so they must run";
            case Lesson.GOLD: return "Hit hard only when the ball is gold";
            case Lesson.HIGH: return "Stretched? Swipe long and slow, high";
            case Lesson.DROP: return "Drop it short when they are far away";
            case Lesson.NET: return "They come to the net: go past or over";
            default: return "Go to the net only when they are far wide";
        }
    }
}
