package penny.game;

/** What the game asks of the device. */
public interface Platform {
    String load();

    void save(String text);

    void tick(float strength);

    void exit();
}
