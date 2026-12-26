package trip.gfx;

import java.util.HashMap;
import java.util.Map;
import trip.game.Platform;

/** A painted picture, or a sheet of cut-out ones: a jpg with its colours and a png with its cover. Read off the drawing thread. */
public final class Pic {
    public final String name;
    private final boolean cover, repeat, mips;
    public int w, h, texture;
    private volatile byte[] rgba;
    private volatile boolean asked;
    /** name -> x y w h, offset in the picture it was cut from, and that picture's size. */
    private final Map<String, float[]> at = new HashMap<String, float[]>();
    private final boolean sheet;

    public Pic(String name, boolean cover, boolean repeat, boolean sheet, boolean mips) { this.name = name; this.cover = cover; this.repeat = repeat; this.sheet = sheet; this.mips = mips; }

    private void read(Platform p) {
        int[] s = new int[2];
        byte[] c = p.picture(name + ".jpg", s);
        if (cover) { byte[] a = p.picture(name + ".png", new int[2]); for (int i = 3; i < c.length; i += 4) c[i] = a[i - 3]; }
        if (sheet) {
            String t;
            try { t = new String(p.asset(name + ".txt"), "UTF-8"); } catch (java.io.UnsupportedEncodingException e) { throw new RuntimeException(e); }
            for (String l : t.split("\n")) {
                String[] k = l.trim().split(" ");
                if (k.length < 9) continue;
                float[] f = new float[8];
                for (int i = 0; i < 8; i++) f[i] = Float.parseFloat(k[i + 1]);
                at.put(k[0], f);
            }
        }
        w = s[0]; h = s[1];
        rgba = c;
    }
    /** Starts reading in the background. */
    public void ask(final Platform p) {
        if (asked) return;
        asked = true;
        Thread t = new Thread(new Runnable() { public void run() { read(p); } }, name);
        t.setPriority(Thread.MIN_PRIORITY + 1);
        t.start();
    }
    public boolean ready() { return texture != 0; }
    /** In the drawing thread: true if it did the work of handing a picture over. */
    public boolean hand(Gl gl) {
        if (texture != 0 || rgba == null) return false;
        texture = gl.texture(w, h, rgba, mips);
        if (repeat) gl.repeat(texture);
        rgba = null;
        return true;
    }
    /** Now, whatever it costs. */
    public void now(Platform p, Gl gl) {
        if (texture != 0) return;
        if (!asked) { asked = true; read(p); }
        while (rgba == null) { try { Thread.sleep(2); } catch (InterruptedException e) { Thread.currentThread().interrupt(); return; } }
        hand(gl);
    }
    public void drop(Gl gl) { if (texture != 0) gl.deleteTexture(texture); texture = 0; asked = false; rgba = null; }
    /** After the phone has thrown its pictures away. */
    public void lost() { texture = 0; asked = false; rgba = null; }
    public float[] part(String n) { float[] f = at.get(n); if (f == null) throw new IllegalArgumentException(name + " has no " + n); return f; }
    public boolean has(String n) { return at.containsKey(n); }
}
