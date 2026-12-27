package nose.gfx;

/** Reads the files packed with the game. */
public interface Files {
    byte[] file(String name);
    /** A picture as red, green, blue, 255 for each dot, from the top; its width and height go into size. */
    byte[] picture(String name, int[] size);
}
