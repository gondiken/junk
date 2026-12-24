package far.game;

/** What the game needs from the device. */
public interface Platform {
    String load();
    void save(String text);
    /** A light tick; strength 0..1. */
    void tick(float strength);
    /** The most pixels across that the picture should have; the screen stretches it to fit. */
    void width(int pixels);
    /** Leaves the app. */
    void exit();
}
