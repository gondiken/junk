package heist.desktop;

import heist.gfx.Files;
import java.nio.file.Paths;

/** What the desktop checks share. */
public final class Desk {
    public static final Files FILES = new Files() { public byte[] file(String n) { try { return java.nio.file.Files.readAllBytes(Paths.get("assets", n)); } catch (java.io.IOException e) { throw new RuntimeException(e); } } };
}
