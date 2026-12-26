package wort.game;

/** What the game needs from the device. */
public interface Platform {
    String load();
    void save(String text);
    /** A light tick; strength 0 to 1. */
    void tick(float strength);
    /** Leaves the app. */
    void exit();
}
