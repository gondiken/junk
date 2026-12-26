package hoop.game;

/** What the game needs from the device it runs on. */
public interface Platform {
    /** The stored progress, or null. */
    String load();
    void save(String text);
    /** A short buzz, 0..1. */
    void tick(float strength);
    void exit();
}
