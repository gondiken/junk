package sis.gfx;

import java.util.ArrayList;
import java.util.HashMap;
import sis.game.Platform;
import sis.sim.Kind;

/** The pictures: read on a thread of their own, handed to the graphics chip a few a frame, and let go when a scene no longer needs them. */
public final class Art {
    static final class Skin { int colour, slope; float since; boolean asked, ready; }

    public final Kind[] kinds;
    private final HashMap<String, Kind> byName = new HashMap<String, Kind>();
    private final HashMap<String, Skin> skins = new HashMap<String, Skin>();
    private final Platform device;
    private Gl gl;
    private static final class Job { String key, file; int w, h, half; byte[] a, b; boolean plain; }
    private final ArrayList<Job> todo = new ArrayList<Job>(), done = new ArrayList<Job>();
    private Thread reader;
    /** Read everything at once, for checks. */
    public boolean wait;

    public Art(Platform p) {
        device = p;
        try { kinds = Kind.all(new String(p.file("art/models.txt"), "UTF-8").trim()); } catch (java.io.UnsupportedEncodingException e) { throw new RuntimeException(e); }
        for (Kind k : kinds) byName.put(k.name, k);
    }

    /** A new drawing surface has none of the old pictures. */
    public void created(Gl g) {
        gl = g;
        synchronized (todo) { todo.clear(); done.clear(); }
        skins.clear();
    }

    public Kind kind(String name) { Kind k = byName.get(name); if (k == null) throw new IllegalArgumentException(name); return k; }

    private static String key(String name, int coat) { return name + "_" + coat; }

    /** Asks for a picture; small ones are read at half size on narrow screens. */
    public void want(String name, int coat, boolean half) {
        String key = key(name, coat);
        if (skins.containsKey(key)) return;
        skins.put(key, new Skin());
        Job j = new Job();
        j.key = key; j.file = "art/" + key + ".jpg"; j.half = half ? 2 : 1;
        push(j);
    }

    /** Asks for a backdrop or a table. */
    public void wantPlain(String name) {
        if (skins.containsKey(name)) return;
        skins.put(name, new Skin());
        Job j = new Job();
        j.key = name; j.file = "art/" + name + ".jpg"; j.plain = true; j.half = 1;
        push(j);
    }

    private void push(Job j) {
        if (wait) { read(j); done.add(j); while (tend(0)) { } return; }
        synchronized (todo) {
            todo.add(j);
            if (reader == null) {
                reader = new Thread(new Runnable() { public void run() { work(); } }, "pictures");
                reader.setDaemon(true);
                reader.start();
            }
            todo.notify();
        }
    }

    private void work() {
        while (true) {
            Job j;
            synchronized (todo) {
                while (todo.isEmpty()) try { todo.wait(); } catch (InterruptedException e) { return; }
                j = todo.remove(0);
            }
            read(j);
            synchronized (todo) { done.add(j); }
        }
    }

    private void read(Job j) {
        Pic p = device.picture(j.file);
        byte[] s = p.rgba;
        if (j.plain) { j.w = p.w; j.h = p.h; j.a = s; return; }
        int w = p.w / 3, h = p.h, q = j.half, nw = w / q, nh = h / q;
        byte[] a = new byte[nw * nh * 4], b = new byte[nw * nh * 4];
        for (int y = 0; y < nh; y++) for (int x = 0; x < nw; x++) {
            int r = 0, g = 0, bl = 0, nx = 0, ny = 0, ao = 0, al = 0, sh = 0;
            for (int v = 0; v < q; v++) for (int u = 0; u < q; u++) {
                int o = ((y * q + v) * p.w + x * q + u) * 4, o2 = o + w * 4, o3 = o2 + w * 4;
                r += s[o] & 255; g += s[o + 1] & 255; bl += s[o + 2] & 255;
                nx += s[o2] & 255; ny += s[o2 + 1] & 255; ao += s[o2 + 2] & 255;
                al += s[o3] & 255; sh += s[o3 + 1] & 255;
            }
            int n = q * q, o = (y * nw + x) * 4;
            // Squeezing the picture file leaves a haze where nothing is; the edge itself is cut clean here.
            int c = Math.max(0, Math.min(255, (al / n - 20) * 255 / 215));
            a[o] = (byte) (r / n); a[o + 1] = (byte) (g / n); a[o + 2] = (byte) (bl / n); a[o + 3] = (byte) c;
            b[o] = (byte) (nx / n); b[o + 1] = (byte) (ny / n); b[o + 2] = (byte) (ao / n); b[o + 3] = (byte) (sh / n);
        }
        j.w = nw; j.h = nh; j.a = a; j.b = b;
    }

    /** Hands one waiting picture to the graphics chip. */
    public boolean tend(float dt) {
        for (Skin k : skins.values()) if (k.ready) k.since += dt;
        Job j;
        synchronized (todo) { if (done.isEmpty()) return false; j = done.remove(0); }
        Skin k = skins.get(j.key);
        if (k == null) return true;
        k.colour = gl.texture(j.w, j.h, j.a, false);
        if (!j.plain) k.slope = gl.texture(j.w, j.h, j.b, false);
        k.ready = true;
        if (wait) k.since = 9;
        return true;
    }

    public boolean ready() { for (Skin k : skins.values()) if (!k.ready) return false; return true; }
    public boolean ready(String key) { Skin k = skins.get(key); return k != null && k.ready; }

    Skin skin(String name, int coat) { Skin k = skins.get(key(name, coat)); return k != null && k.ready ? k : null; }
    Skin plain(String name) { Skin k = skins.get(name); return k != null && k.ready ? k : null; }

    /** Lets go of everything whose key is not in the list. */
    public void keep(java.util.HashSet<String> keys) {
        for (String k : new ArrayList<String>(skins.keySet())) {
            if (keys.contains(k)) continue;
            Skin s = skins.get(k);
            if (!s.ready) continue;
            gl.freeTexture(s.colour);
            if (s.slope != 0) gl.freeTexture(s.slope);
            skins.remove(k);
        }
    }
}
