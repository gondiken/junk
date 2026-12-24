package cut.game;

/** What the game needs from the device. */
public interface Platform {
    String load();
    void save(String text);
    /** A picture from the assets, or one kept with keep: {width, height} go into size, the colours come back as RGBA. Null if none. */
    byte[] picture(String name, int[] size);
    /** Keeps a picture (RGBA, square) on the device. */
    void keep(String name, int side, byte[] rgba);
    byte[] asset(String name);
    /** A light tick; strength 0 to 1. */
    void tick(float strength);
    void exit();
}
