package kickabout.sim;

import kickabout.data.Club;

public final class MatchConfig {
    public Club home, away;
    /** Which side the person controls, or -1 to watch. */
    public int human = 0;
    public int level = 2;
    /** Finer strength between the levels (0..4), or below zero to use the level itself. */
    public float grade = -1;
    /** Real seconds of play for 90 minutes. */
    public float length = 150;
    /** Knockout ties go to golden goal, then penalties. */
    public boolean knockout;
    public boolean fouls = true, autoSwitch = true;
    /** Straight to penalties, or a kickabout with no opposition and no clock. */
    public boolean shootoutOnly, practice;
    /** Which of the coach's lessons this is, or -1 for a match. */
    public int drill = -1;
    /** Overall pace of play: 0.85 relaxed, 1 normal, 1.12 quick. */
    public float tempo = 1;
    public long seed = 1;
}
