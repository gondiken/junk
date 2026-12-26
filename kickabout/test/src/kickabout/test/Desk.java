package kickabout.test;

import java.nio.file.*;
import java.util.*;
import kickabout.Platform;

/** Platform stand-in for tests: files from assets/, saves in memory, sounds only logged. */
public class Desk implements Platform {
    public final Map<String, String> saves = new HashMap<String, String>();
    public final List<String> log = new ArrayList<String>();
    public String asked;
    public boolean quit;
    public Desk(Map<String, String> s) { if (s != null) saves.putAll(s); }
    public byte[] asset(String n) { try { return Files.readAllBytes(Paths.get(System.getProperty("assets", "assets"), n)); } catch (Exception e) { throw new RuntimeException(e); } }
    public String load(String k) { return saves.get(k); }
    public void save(String k, String v) { saves.put(k, v); }
    public void sound(int id, float v, float p) { if (log.size() < 100000) log.add("s" + id); }
    public void loop(int l, float v) {}
    public void vibrate(int ms, int s) {}
    public void askText(String t, String v, int max) { asked = t; }
    public void quit() { quit = true; }
}
