package knot.game;

/** What the game needs from the device. */
public interface Platform {
    String load();
    void save(String text);
    byte[] asset(String name);
    /** A picture's pixels, red green blue, with its width and height in size. */
    byte[] picture(String name, int[] size);
    /** A light tick; strength 0..1. */
    void tick(float strength);
    /** Leaves the app. */
    void exit();
}
