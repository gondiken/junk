package wick.game;

/** What the game needs from the device. */
public interface Platform {
    String load();
    void save(String text);
    /** A light tick; strength 0 to 1. */
    void tick(float strength);
    void exit();
    /** A picture as four bytes a pixel: "art" with alpha multiplied in, "tile" as it is. */
    byte[] picture(String name);
    String text(String name);
}
