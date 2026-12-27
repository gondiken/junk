package far.gfx;

/** Lets whoever starts the game hand over the recordings of people. */
public final class Clips {
    private Clips() {}
    public static void load(byte[] file) { Clip.file = file; }
    public static void habits(byte[] file) { Habit.file = file; }
    public static void stunts(byte[] file) { Stunt.file = file; }
}
