package kickabout;

/** Everything the game needs from the device it runs on. */
public interface Platform {
    byte[] asset(String name);
    String load(String key);
    void save(String key, String value);
    /** Fire-and-forget sound effect. */
    void sound(int id, float volume, float pitch);
    /** Looping layers: 0 crowd, 1 music, 2 birds and breeze. Volume 0 pauses the layer. */
    void loop(int layer, float volume);
    void vibrate(int millis, int strength);
    /** Ask for a line of text; the answer comes back through Game.textEntered on the game thread. */
    void askText(String title, String value, int max);
    void quit();
}
