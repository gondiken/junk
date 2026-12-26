package gilt.game;

import gilt.gfx.Pic;

/** What the game needs from the device. */
public interface Platform {
    String load();
    void save(String text);
    /** A light tick; strength 0..1. */
    void tick(float strength);
    /** Leaves the app. */
    void exit();
    byte[] file(String name);
    Pic picture(String name);
}
