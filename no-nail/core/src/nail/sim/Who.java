package nail.sim;

/** The captains: what each one is like. Saved by number: only add at the end. */
public final class Who {
    public static final int NAIL = 0, KEY = 1, SHOE = 2, NEEDLE = 3, BELL = 4, SPRING = 5, SCISSORS = 6, LOCK = 7, COUNT = 8;
    public static final String[] NAME = {"Nail", "Key", "Horseshoe", "Needle", "Bell", "Spring", "Scissors", "Lock"};
    /** Steps a second, how far a chain reaches from them, how many filings they can hold, what their trick costs. */
    public static final float[] SPEED = {3.4f, 3.3f, 2.8f, 4.8f, 2.9f, 3.7f, 3.5f, 2.4f}, REACH = {3.5f, 3.5f, 3.5f, 5.0f, 3.5f, 3.5f, 3.5f, 3.9f};
    public static final int[] HOLD = {70, 70, 120, 50, 70, 60, 64, 90}, COST = {12, 12, 8, 6, 12, 8, 8, 10};
    /** What a tap on them does, in as few words as possible. */
    public static final String[] TRICK = {"Drop a tack", "Lock the chain", "Pull", "Dart", "Ring", "Jump", "Snip", "Shut tight"};
    /** Size of the picture, as half its width in field units. */
    public static final float[] SIZE = {0.98f, 1.02f, 0.92f, 1.02f, 0.92f, 0.86f, 1.02f, 0.84f};
    private Who() { }
}
