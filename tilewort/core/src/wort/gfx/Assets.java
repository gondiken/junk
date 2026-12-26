package wort.gfx;

/** Files that come with the game. */
public interface Assets {
    Picture picture(String name);
    String text(String name);
    byte[] bytes(String name);
}
