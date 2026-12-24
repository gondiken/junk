package farpost.test;

import java.io.IOException;
import java.nio.file.*;
import java.util.HashMap;
import java.util.Map;

import farpost.Platform;

/** A pretend phone: assets from disk, saves in memory, sounds counted. */
public final class Desk implements Platform {
    public final Map<String, String> saved = new HashMap<>();
    public final Map<Integer, Integer> played = new HashMap<>();
    public final float[] loops = new float[4];
    public int buzzes;
    public boolean quit;
    public byte[] asset(String n) { try { return Files.readAllBytes(Paths.get("assets", n)); } catch (IOException e) { throw new RuntimeException(e); } }
    public String load(String k) { return saved.get(k); }
    public void save(String k, String v) { saved.put(k, v); }
    public void sound(int id, float v, float p, float pan) { if (!(v >= 0 && v <= 1.001f && p > 0.4f && p < 2.1f && pan >= -1 && pan <= 1)) throw new RuntimeException("odd sound " + id + " " + v + " " + p + " " + pan); played.merge(id, 1, Integer::sum); }
    public void loop(int l, float v) { loops[l] = v; }
    public void vibrate(int ms, int s) { buzzes++; }
    public void quit() { quit = true; }
}
