package ashore.game;

import ashore.gfx.Files;

/** What the game needs from the device. */
public interface Platform extends Files {
    String load();
    void save(String text);
    /** A light tick; strength 0 to 1. */
    void tick(float strength);
    /** Leaves the app. */
    void exit();
}
