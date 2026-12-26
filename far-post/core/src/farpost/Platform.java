package farpost;

/** Everything the game needs from the device it runs on. */
public interface Platform {
    byte[] asset(String name);
    String load(String key);
    void save(String key, String value);
    /** Fire-and-forget sound effect. pan is -1 (left) to 1 (right). */
    void sound(int id, float volume, float pitch, float pan);
    /** Looping layers: 0 crowd, 1 music, 2 outdoors, 3 waves and wind. Volume 0 rests the layer. */
    void loop(int layer, float volume);
    void vibrate(int millis, int strength);
    void quit();
}
