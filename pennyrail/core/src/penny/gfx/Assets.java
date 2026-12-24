package penny.gfx;

public interface Assets {
    byte[] bytes(String name);

    String text(String name);

    Picture picture(String name);
}
