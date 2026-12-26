package trip.game;

/** What the game needs from the device. */
public interface Platform {
    String load();
    void save(String text);
    /** A picture from the assets: {width, height} go into size, the colours come back as RGBA. */
    byte[] picture(String name, int[] size);
    byte[] asset(String name);
    /** A light tick; strength 0 to 1. */
    void tick(float strength);
    void exit();
}
