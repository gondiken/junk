package sis.game;

import java.util.ArrayList;
import java.util.HashSet;
import sis.audio.Sound;
import sis.gfx.*;
import sis.sim.*;

/** The whole game as the device sees it: frames, fingers, scenes and what is saved. */
public final class App {
    public static final int DOWN = 0, MOVE = 1, UP = 2, CANCEL = 3;
    public final Platform device;
    public final Sound sound = new Sound();
    public final Save save;
    public final Draw d;
    public final Art art;
    float w = 1, h = 1, top, bottom, u = 1, dt;
    Scene scene, next;
    /** The new place comes down like stage scenery: 0 at the top, 1 all the way down. */
    private float fall = -1;
    private int lastPlace = -1;
    private Gl gl;
    private boolean started, loaded;
    private final ArrayList<float[]> touches = new ArrayList<float[]>();
    private Thread soundReader;

    public App(Platform p) {
        device = p;
        save = new Save(p);
        art = new Art(p);
        d = new Draw(art);
        scene = new Home(this, -1);
        sound.on(save.get("sound", 1) == 1, save.get("music", 1) == 1);
        soundReader = new Thread(new Runnable() { public void run() { for (int i = 0; i < Sound.FILES.length; i++) sound.recording(i, device.file("sounds/" + Sound.FILES[i] + ".wav")); } }, "sounds");
        soundReader.start();
    }

    public void waitForSound() throws InterruptedException { soundReader.join(); }

    public void created(Gl g) { gl = g; d.created(g); loaded = false; ask(scene); if (next != null) ask(next); }

    public void resized(int w, int h) { this.w = w; this.h = h; measure(); }
    public void insets(float t, float b) { top = t; bottom = b; measure(); }
    private void measure() {
        // The stage is 6.7 measures wide; short, wide screens show more at the sides.
        u = Math.min(w / 6.7f, (h - top - bottom) / 12.4f);
        scene.layout();
        if (next != null) next.layout();
    }

    private HashSet<String> keys(Scene s) {
        HashSet<String> k = new HashSet<String>();
        s.wants(k);
        k.add("place" + s.place()); k.add("table" + s.place());
        return k;
    }

    /** Backdrops first, so that the change can begin. */
    void ask(Scene s) { ask(s, true); }
    private void ask(Scene s, boolean animals) {
        art.wantPlain("place" + s.place()); art.wantPlain("table" + s.place());
        for (String k : keys(s)) {
            if (k.startsWith("place") || k.startsWith("table")) { art.wantPlain(k); continue; }
            int i = k.lastIndexOf('_');
            Kind m = art.kind(k.substring(0, i));
            if (!animals && m.id >= 0) continue;
            boolean head = m.coats == 4;
            art.want(m.name, Integer.parseInt(k.substring(i + 1)), head && w < 1300 || m.w == 512 && m.id >= 0 && !(s instanceof Play) && w < 1300);
        }
    }

    public void go(Scene s) {
        if (next != null) return;
        next = s;
        s.layout();
        // Home reads animals small and a match reads them large, so those are read again.
        HashSet<String> k = keys(s), stay = keys(scene);
        if (scene instanceof Play != s instanceof Play) for (int i = 0; i <= Kind.COUNT; i++) for (int c = 0; c < 2; c++) stay.remove(art.kinds[i].name + "_" + c);
        fall = -1; waited = 0;
        ask(s, scene instanceof Play == s instanceof Play);
        art.wantPlain("place" + s.place()); art.wantPlain("table" + s.place());
        sound.sheet();
    }

    private float waited;
    public void frame(float step, double now) {
        dt = Math.min(step, 0.05f);
        while (art.tend(dt)) { if (!art.wait) break; }
        ArrayList<float[]> t;
        synchronized (touches) { t = new ArrayList<float[]>(touches); touches.clear(); }
        for (float[] e : t) {
            if (next != null) { if (e[0] == UP || e[0] == CANCEL) scene.up((int) e[1], e[2], e[3], true); continue; }
            if (e[0] == 9) scene.back();
            else if (e[0] == DOWN) scene.down((int) e[1], e[2], e[3]);
            else if (e[0] == MOVE) scene.move((int) e[1], e[2], e[3]);
            else scene.up((int) e[1], e[2], e[3], e[0] == CANCEL);
        }
        d.begin(w, h);
        if (!started) { if (!art.ready()) { gl.clear(0.93f, 0.87f, 0.74f); return; } started = true; }
        if (next != null) waited += dt;
        if (next != null && (fall >= 0 || (waited > 0.5f || art.ready()) && art.ready("place" + next.place()) && art.ready("table" + next.place()))) {
            fall = Math.max(0, fall) + dt / 0.42f;
            if (fall >= 1) {
                Scene old = scene;
                scene = next; next = null; fall = -1;
                HashSet<String> k = keys(scene);
                if (old instanceof Play != scene instanceof Play) for (int i = 0; i <= Kind.COUNT; i++) for (int c = 0; c < 2; c++) k.remove(art.kinds[i].name + "_" + c);
                art.keep(k);
                ask(scene);
                sound.place(scene.place()); sound.playing(scene instanceof Play);
            }
        }
        gl.clear(0.93f, 0.87f, 0.74f);
        scene.frame(dt);
        d.plainLook();
        if (next != null && fall >= 0) {
            float e = fall * fall * (3 - 2 * fall), y = h * (1 - e);
            d.four(0, y - u * 0.5f, w, y - u * 0.5f, w, y, 0, y, 0x20140f, 1, 0.16f); d.flush();
            // The next scene is painted on the sheet that comes down.
            d.lift = y; d.begin(w, h);
            float real = dt; dt = 0;
            next.frame(0);
            d.plainLook(); d.flush(); dt = real;
            d.lift = 0; d.begin(w, h);
        }
        d.flush();
    }

    /** Where the ground of the stage lies. */
    float ground() { return bottom + 3.95f * u; }

    /** Sky, land and table, lifted by some pixels. */
    void backdrop(int place, float lift, float shadow, float touch, float near) { land(place, lift, shadow, near, 1); table(place, lift, shadow, touch, 1); }
    void land(int place, float lift, float shadow, float near, float alpha) {
        float g = ground(), edge = g + 0.42f * u, bw = Math.max(w, (h - edge) / 0.84f / 2) * near, bh = 2 * bw;
        d.scenery("place" + place, (w - bw) / 2, lift + edge - 0.16f * bh, bw, bh, 0, 0, 1, 1, shadow, 0, 1, alpha);
    }
    void table(int place, float lift, float shadow, float touch, float alpha) {
        float edge = ground() + 0.42f * u;
        float tw = Math.max(w, 6.4f * u), th = 3.2f * u;
        d.scenery("table" + place, (w - tw) / 2, lift + edge - th, tw, th, 0, 0.004f, 1, 0.996f, shadow * 0.7f, touch, 1, alpha);
        // On tall screens the cloth goes on as its own mirror picture, so that no seam shows.
        if (edge - th > 0) d.scenery("table" + place, (w - tw) / 2, lift, tw, edge - th, 0, 0.996f, 1, -0.992f * (edge - th) / th, 0, 0, 1, alpha);
    }

    /** An animal by its centre of mass. */
    void animal(int kind, float x, float y, float scale, float a, float lookX, float lookY, float open, float squeeze) {
        Kind k = art.kinds[kind];
        float ax = k.shape.cx / k.scale, ay = k.shape.cy / k.scale, sx = 1 + squeeze * 0.7f, sy = 1 - squeeze, z = scale * k.scale;
        d.figure(k, save.coat(kind), x, y, z, a, false, ax, ay, sx, sy);
        float c = (float) Math.cos(a), s = (float) Math.sin(a);
        float shown = d.shown(k, save.coat(kind));
        if (shown > 0) for (int i = 0; i < k.lid.length; i++) {
            float ex = (k.eye[3 * i] - ax) * sx * z, ey = (k.eye[3 * i + 1] - ay) * sy * z, px = x + c * ex - s * ey, py = y + s * ex + c * ey, gx = 0, gy = 0;
            if (!Float.isNaN(lookX)) { float dx = lookX - px, dy = lookY - py, l = (float) Math.sqrt(dx * dx + dy * dy) + 1; gx = dx / l * 0.38f; gy = dy / l * 0.38f; }
            d.eye(px, py, k.eye[3 * i + 2] * z, gx, gy, open, lidOf(k, save.coat(kind), i), a, d.alpha * shown);
        }
    }
    /** What an animal with a habit does to show it, some seconds in: aside, up and turned. */
    static float[] act(Kind k, float t) {
        float[] m = new float[3];
        if (t < 0 || t > 1.8f) return m;
        float calm = Math.min(1, (1.8f - t) * 3) * Math.min(1, t * 4);
        if (k.habit == Kind.WALK) { m[0] = 0.55f * (float) Math.sin(t * 6.98f) * calm; m[2] = 0.07f * (float) Math.sin(t * 19) * calm; }
        else if (k.habit == Kind.UPRIGHT) { float q = Math.min(1, t / 0.75f); m[1] = 4 * q * (1 - q) * 0.8f; m[2] = -6.2832f * q + (t > 0.75f ? 6.2832f + 0.22f * (float) Math.sin((t - 0.75f) * 16) * (float) Math.exp(-(t - 0.75f) * 4) : 0); }
        else if (k.habit == Kind.STICK) m[2] = 3.1416f * Math.min(1, Math.min(t, 1.8f - t) * 3.4f);
        else if (k.habit == Kind.SLIP) { m[0] = 0.75f * (float) Math.sin(t * 6.98f) * calm; m[2] = -0.16f * (float) Math.cos(t * 6.98f) * calm; }
        else if (k.habit == Kind.HOP) { float q = t / 0.6f % 1; m[1] = 4 * q * (1 - q) * 0.95f; m[2] = 0.25f * (q - 0.5f) * calm; }
        else { float q = t / 0.45f; if (q < 1) m[1] = 4 * q * (1 - q) * 0.45f; }
        return m;
    }
    /** The rabbit that bounces off the hedgehog, the egg the hen leaves; size is that of the animal itself. */
    void actMore(Kind k, float t, float x, float y, float size) {
        if (t < 0 || t > 1.8f) return;
        float top = k.shape.reach * size;
        if (k.habit == Kind.PRICK) { float q = t / 0.6f % 1; animal(4, x + 0.1f * size, y + top * 0.55f + 0.42f * size + 4 * q * (1 - q) * 0.8f * size, size * 0.6f, 0.3f * (float) Math.sin(t * 9), Float.NaN, 0, 1.2f, 0); }
        if (k.habit == Kind.EGG && t > 0.3f) { Kind e = art.kinds[Kind.EGG_KIND]; float q = Math.min(1, (t - 0.3f) * 3), b = Math.abs((float) Math.cos(q * 4.7f)) * (1 - q); d.figure(e, 0, x - top * 1.15f, y - top * 0.55f + b * size * 0.6f, size * e.scale * 1.2f, 0.3f * (1 - q), false, e.shape.cx / e.scale, e.shape.cy / e.scale, 1, 1); }
    }
    /** The lids of animals whose second coat changes the colour round the eye. */
    private static final String[] RECOAT = {"elephant", "croc", "cat", "bear", "whale", "rabbit", "frog", "hen", "puffer", "monkey", "dachs", "giraffe"};
    private static final int[] LID = {0x8c5bb5, 0x3f63c4, 0xe98a2b, 0xe7dcc8, 0x1d6f6a, 0xf5c0b0, 0xe5533d, 0xf0b04a, 0x2a9d8f, 0xf0c08c, 0x44464f, 0xf7d9a8};
    static int lidOf(Kind k, int coat, int eye) { if (coat == 0) return k.lid[eye]; for (int i = 0; i < RECOAT.length; i++) if (RECOAT[i].equals(k.name)) return LID[i]; return k.lid[eye]; }

    public void touch(int what, int id, float x, float y, double time) { synchronized (touches) { touches.add(new float[]{what, id, x, h - y}); } }
    public void back() { synchronized (touches) { touches.add(new float[]{9, 0, 0, 0}); } }
    public void foreground() { sound.quiet(false); }
    public void background() { sound.quiet(true); }
    public String where() { return scene.where() + (next != null ? " leaving" : ""); }

    void toggle(String what) {
        save.set(what, 1 - save.get(what, 1));
        sound.on(save.get("sound", 1) == 1, save.get("music", 1) == 1);
        sound.tap();
    }
    void play(Road.Stop s) { go(new Play(this, s)); }
    /** The stop to play next, and before it a lesson if one is due: one at a time. */
    void playNext(int stop) {
        if (save.coach()) for (int l : Drill.ORDER) if (Drill.BEFORE[l] <= stop && !save.taught(l)) { go(new Play(this, l, Road.stop(stop), stop / 6)); return; }
        play(Road.stop(stop));
    }
    void school(int place) { go(new School(this, place)); }
    /** The coach, awake or asleep. */
    static void owl(App a, float x, float y, float s, boolean awake, float alpha, float t) {
        Draw d = a.d; Kind k = a.art.kind("owl"); int mood = awake ? 0 : 0;
        d.alpha = alpha; d.smudge(x, y + 0.03f * s, 0.6f * s, 0.1f * s, 0.35f * alpha);
        float sy = awake ? 1 + 0.01f * (float) Math.sin(t * 2.4f) : 1 + 0.03f * (float) Math.sin(t * 1.6f);
        d.figure(k, mood, x, y, s, 0, false, 0, 0, 1, sy);
        float open = !awake || t % 3.7f < 0.13f ? -1 : 0.9f, shown = d.shown(k, 0) * alpha;
        for (int i = 0; i < k.lid.length; i++) d.eye(x + k.eye[3 * i] * s, y + k.eye[3 * i + 1] * s * sy, k.eye[3 * i + 2] * s, 0.2f * (float) Math.sin(t * 0.7f), -0.15f, open, k.lid[i], 0, shown);
        if (!awake) { float q = t * 0.42f % 1.4f; if (q < 1) { d.alpha = alpha * Math.min(1, 5 * q) * Math.min(1, 3 * (1 - q)); d.prop("t_Z", 0, x + (0.5f + 0.1f * q) * s, y + (0.95f + 0.5f * q) * s, 0.5f * s, 0.2f * (float) Math.sin(q * 7)); } }
        d.plainLook();
    }
    void home(int won) { go(new Home(this, won)); }
    /** Pictures a scene has come to need, and those it no longer does. */
    void change(Scene s) { if (next != null || s != scene) return; art.keep(keys(s)); ask(s); }
    /** For checks: a stop, or 100 and a place for as high as you can, 200 and a place for two players. */
    public void open(int i) { play(i >= 200 ? Road.two(i - 200, save.owned()) : i >= 100 ? Road.tall(i - 100, save.owned()) : Road.stop(i)); }
    public void openHome(int won) { home(won); }
    public void openSchool() { school(Math.min(Road.PLACES - 1, save.won() / 6)); }
    public void openLesson(int l) { go(new Play(this, l, null, Drill.BEFORE[l] / 6)); }
    public void openDen() { go(new Den(this, Math.min(Road.PLACES - 1, save.won() / 6))); }
    /** Rolls the road to a place. */
    public void openPage(int p) { if (scene instanceof Home) ((Home) scene).look(p); }
    /** For checks. */
    public Play match() { return scene instanceof Play && next == null ? (Play) scene : null; }
    public Scene scene() { return scene; }
    public float unit() { return u; }
}
