package nail.game;

import java.util.ArrayList;
import nail.sim.Who;

/** What happens between battles, as pictures that filings form around the iron things themselves, with one line each. */
public final class Tale {
    private static final int W = Swarm.WATER, R = Swarm.RUST, I = Swarm.IRON, L = Swarm.LIGHT;
    /** One picture. Things: {id, x, y, half size, turn, rust, outline only}. */
    static final class Scene { String words; final ArrayList<float[]> things = new ArrayList<float[]>(); final ArrayList<float[]> lines = new ArrayList<float[]>(); boolean dark; int sound = -1;
        Scene thing(int id, float x, float y, float r, float turn, float rust) { things.add(new float[]{id, x, y, r, turn, rust, 0}); return this; }
        /** A place that stays empty. */
        Scene gap(int id, float x, float y, float r, float turn) { things.add(new float[]{id, x, y, r, turn, 0, 1}); return this; }
        Scene line(float x0, float y0, float x1, float y1, float t, int k) { lines.add(new float[]{0, x0, y0, x1, y1, t, k}); return this; }
        Scene ring(float x, float y, float rx, float ry, float a, float b, float t, int k) { lines.add(new float[]{1, x, y, rx, ry, a, b, t, k}); return this; }
        Scene tuft(float x, float y, float r, int m, int k) { lines.add(new float[]{2, x, y, r, m, k}); return this; }
        Scene drop(float x, float y, float r) { tuft(x, y, r * 0.45f, 16, W); ring(x, y, r * 0.62f, r * 0.62f, 0.1f, 3.04f, 3, W); line(x - r * 0.6f, y, x, y - r * 1.3f, 2.5f, W); return line(x + r * 0.6f, y, x, y - r * 1.3f, 2.5f, W); }
        Scene waves(float y, int rows) { for (int i = 0; i < rows; i++) for (int k = 0; k < 6; k++) ring(30 + k * 60 + (i % 2) * 26, y + i * 24, 30, 9, 3.3f, 6.1f, 3, W); return this; }
        Scene sound(int s) { sound = s; return this; }
    }
    private static Scene scene(boolean dark, String words) { Scene s = new Scene(); s.dark = dark; s.words = words; return s; }

    final ArrayList<Scene> scenes = new ArrayList<Scene>(); private int at = -1; private float t; private final Swarm swarm = new Swarm();
    private final float[][] pose = new float[16][]; private final float[][] from = new float[16][]; private float drawn;
    public boolean empty() { return scenes.isEmpty(); }
    public boolean dark() { return scenes.get(Math.max(0, at)).dark; }

    private static final float[][] SHELF = {{1, 78, 0.0f}, {2, 122, 0}, {3, 160, 0.2f}, {4, 200, 0}, {5, 238, 0}, {6, 274, 0.1f}, {7, 306, 0}};
    /** Everybody on the shelf, which hangs on Nail. gone: whose places stay empty. */
    private static Scene shelf(Scene s, float y, Story st) {
        s.line(48, y, 332, y, 9, I).line(52, y + 9, 328, y + 9, 4, I).line(180, y - 150, 62, y - 6, 3, I).line(180, y - 150, 298, y - 6, 3, I);
        for (float[] q : SHELF) { int w = (int) q[0]; if (st != null && st.is[w] != Story.FRIEND) s.gap(w, q[1], y - 28, 24, q[2]); else s.thing(w, q[1], y - 28, 24, q[2], 0); } return s;
    }
    /** The beginning. */
    public static Tale start() {
        Tale t = new Tale();
        t.scenes.add(shelf(scene(false, "They all hung on one nail."), 330, null).thing(0, 180, 172, 30, 0.1f, 0));
        Scene b = scene(false, "One night, it bent.").sound(Sfx.BROKEN); b.line(40, 300, 210, 420, 9, I).line(186, 170, 60, 306, 3, I).thing(0, 180, 172, 30, 1.0f, 0); float[][] f = {{92, 440, 1.2f}, {150, 474, 2.4f}, {196, 420, -0.8f}, {238, 470, 0.7f}, {282, 432, 2.0f}, {318, 480, -1.2f}, {58, 486, 0.4f}}; for (int i = 0; i < 7; i++) b.thing(i + 1, f[i][0], f[i][1], 24, f[i][2], 0); t.scenes.add(b);
        Scene c = scene(true, "Then the roof began to drip.").sound(Sfx.DROP); c.drop(120, 150, 20).drop(236, 210, 24).drop(170, 290, 28); c.ring(180, 470, 130, 26, 0, 6.28f, 6, W); float[][] g = {{70, 430, 1.2f}, {120, 480, 2.4f}, {176, 440, -0.8f}, {226, 486, 0.7f}, {276, 446, 2.0f}, {318, 490, -1.2f}, {46, 500, 0.4f}}; for (int i = 0; i < 7; i++) { c.thing(i + 1, g[i][0], g[i][1], 24, g[i][2], 0.35f); if (i % 2 == 0) c.tuft(g[i][0], g[i][1], 30, 26, R); } t.scenes.add(c);
        t.scenes.add(scene(false, "Nail had never told them why.").thing(0, 180, 330, 52, 0.5f, 0).tuft(180, 330, 78, 90, I)); return t;
    }
    /** What follows a battle that was won; empty if the way simply goes on. */
    public static Tale after(int at, Story was, Story s) {
        Tale t = new Tale(); int l = Math.max(0, s.left); String left = Who.NAME[l];
        if (at == Levels.BRIDGE) {
            Scene a = scene(true, left + " held the way open."); for (int i = 0; i < 9; i++) a.line(70 + i * 27, 160, 70 + i * 27, 250, 4, I); a.thing(l, 180, 400, 46, 0.1f, 0.1f).tuft(180, 400, 66, 60, I).waves(470, 3); int k = 0; for (int w = 0; w < 4; w++) if (w != l) a.thing(w, 120 + 60 * k++, 110, 24, 0.2f, 0); t.scenes.add(a);
            t.scenes.add(scene(true, "The water did not wait.").sound(Sfx.RUSTED).thing(l, 180, 340, 52, 0.4f, 0.75f).tuft(180, 340, 84, 130, R).waves(420, 5));
        } else if (at == Levels.CALL2 && was.first > 0 && s.is[was.first == 1 ? Who.BELL : Who.SPRING] == Story.FRIEND) {
            int late = was.first == 1 ? Who.BELL : Who.SPRING; t.scenes.add(scene(false, Who.NAME[late] + " never asked why they came second.").thing(late, 180, 320, 48, 0, 0).tuft(180, 320, 72, 70, I).thing(0, 88, 380, 30, 0.6f, 0));
        } else if (at == Levels.WINDOW) {
            Scene a = scene(false, "Somebody had climbed up here. In the dark. Rusty."); int c = l; for (int i = 0; i < 7; i++) a.ring(180 + (i % 2 == 0 ? -34 : 34), 440 - i * 48, 40, 26, i % 2 == 0 ? 1.2f : 1.9f, i % 2 == 0 ? 5.1f : -1.9f, 3, R); a.thing(c, 200, 96, 26, 0.3f, 0.9f).thing(0, 92, 470, 26, 0.5f, 0); t.scenes.add(a);
        } else if (at == Levels.NIGHT_) {
            int gone = -1; for (int w = 1; w < Who.COUNT; w++) if (s.is[w] == Story.AWAY && was.is[w] != Story.AWAY) gone = w;
            if (gone >= 0) { Scene a = scene(true, Who.NAME[gone] + " walked off without a word."); a.thing(gone, 300, 180, 26, 0.3f, 0).thing(0, 110, 400, 40, 0.8f, 0).tuft(110, 400, 58, 50, I); for (int i = 0; i < 6; i++) a.tuft(146 + i * 26, 372 - i * 32, 5, 5, I); t.scenes.add(a); }
            else { Scene a = scene(true, "They stayed. All night, in a ring."); int k = 0, n = s.friends(); for (int w = 0; w < Who.COUNT; w++) if (s.friend(w)) { float q = k++ * 6.2832f / n - 1.57f; a.thing(w, 180 + 96 * (float) Math.cos(q), 320 + 96 * (float) Math.sin(q), 28, 0.1f, 0); } a.ring(180, 320, 96, 96, 0, 6.2832f, 12, I).tuft(180, 320, 26, 40, L); t.scenes.add(a); }
        } else if (at == Levels.PIPE) t.scenes.add(scene(true, "Above the stove the roof begins.").line(60, 420, 180, 160, 8, I).line(180, 160, 300, 420, 8, I).drop(180, 250, 18).drop(180, 330, 24).thing(0, 180, 440, 30, 0.4f, 0));
        else if (at == Levels.STOVE) t.scenes.add(scene(false, "For one evening, nobody was damp.").ring(180, 350, 110, 40, 0, 6.2832f, 8, I).tuft(180, 310, 46, 120, L).thing(0, 96, 400, 28, 0.3f, 0).thing(first(s, 1), 150, 424, 28, 0, 0).thing(first(s, 2), 212, 424, 28, 0, 0).thing(first(s, 3), 266, 400, 28, 0, 0));
        else if (at == Levels.LAST) { Scene a = scene(true, left + " is just above. Listen."); a.line(50, 210, 310, 210, 9, I).thing(l, 180, 160, 36, 0.2f, 0.95f).tuft(180, 160, 60, 110, R); int k = 0, n = s.friends(); for (int w = 0; w < Who.COUNT; w++) if (s.friend(w)) a.thing(w, 180 + (k++ - (n - 1) / 2f) * 38, 420, 22, 0, 0); a.line(60, 446, 300, 446, 5, I); t.scenes.add(a); }
        return t;
    }
    private static int first(Story s, int k) { for (int w = 1; w < Who.COUNT; w++) if (s.friend(w) && --k == 0) return w; return 0; }
    /** The end, as it turned out. */
    public static Tale end(Story s) {
        Tale t = new Tale(); int l = Math.max(1, s.left), n = s.friends() - 1; boolean back = s.friend(l);
        t.scenes.add(back ? scene(false, Who.NAME[l] + " came back. Bent, but back.").thing(l, 214, 320, 44, 0.1f, 0.12f).thing(0, 142, 330, 42, 0.4f, 0).tuft(178, 326, 92, 150, I).sound(Sfx.CLEANED) : scene(true, Who.NAME[l] + " did not come back.").gap(l, 214, 320, 44, 0.1f).thing(0, 130, 350, 40, 0.9f, 0));
        t.scenes.add(scene(true, "But there was still the hole.").sound(Sfx.DROP).ring(180, 150, 46, 26, 0, 6.2832f, 9, I).drop(180, 230, 18).drop(180, 310, 22).drop(180, 400, 26).ring(180, 460, 110, 20, 0, 6.2832f, 5, W).thing(0, 70, 420, 34, 0.5f, 0));
        Scene c = scene(true, s.friends() == Who.COUNT ? "Nail went up. This time, they all held on." : n >= 5 ? "Nail went up. This time, they held on." : n >= 2 ? "Nail went up. They held on as well as they could." : n == 1 ? "Nail went up. One friend held on." : "Nail went up alone."); c.ring(180, 130, 46, 26, 0, 6.2832f, 9, I).thing(0, 180, 138, 38, 0.02f, 0); float y = 200; int k = 0; for (int w = 1; w < Who.COUNT; w++) if (s.friend(w)) { float x = 180 + (k % 2 == 0 ? -34 : 34); c.thing(w, x, y, 26, 0, 0).line(k == 0 ? 180 : 360 - x, k == 0 ? 170 : y - 40, x, y, 9, I); y += 40; k++; } t.scenes.add(c);
        t.scenes.add(shelf(scene(false, n >= 7 ? "It hasn't dripped since. Nobody is missing." : n >= 4 ? "It hasn't dripped since." : "It hasn't dripped since. It is quiet on the shelf."), 380, s).thing(0, 180, 222, 30, 0.02f, 0).tuft(180, 222, 44, 50, L).sound(Sfx.WIN)); return t;
    }

    /** Draws and moves the picture that is showing. */
    void draw(Ui ui, float dt) {
        if (at < 0) { at = 0; set(); } t += dt; Scene s = scenes.get(at); float oy = (ui.h - 640) * 0.42f;
        if (drawn != ui.h) { drawn = ui.h; float keep = t; form(ui); t = keep; }
        swarm.step(dt); swarm.draw(ui, s.dark, 1);
        for (int id = 0; id < pose.length; id++) { float[] p = pose[id], f = from[id]; if (p == null) continue; float a = Math.min(1, t / 0.9f), k = a * a * (3 - 2 * a); if (f != null && p[2] > f[2] + 60) k = fall(Math.min(1, t / 0.75f - id * 0.04f)); float in = f == null ? a : 1; if (f == null) f = p;
            float x = f[1] + (p[1] - f[1]) * k + ui.x0, y = f[2] + (p[2] - f[2]) * k + oy, r = f[3] + (p[3] - f[3]) * k, turn = f[4] + (p[4] - f[4]) * k + 0.03f * (float) Math.sin(t * 1.7f + id * 2);
            if (p[6] > 0) { ui.d.things(); ui.d.thingShadow(id, x * ui.s, y * ui.s, r * ui.s, turn, 1, 1, 2, 0.42f * in); ui.d.flush(); } else ui.thing(id, x, y, r, turn, f[5] + (p[5] - f[5]) * k, s.dark ? 1.5f : 1.3f, in); }
        ui.lines(s.words, ui.w / 2, ui.h - 122 - ui.bottom - (ui.broken(s.words, 300, 23).size() - 1) * 14, 300, 23, s.dark ? Ui.CREAM : Ui.INK, 1, Math.min(1, t * 2));
        ui.hit("tale", ui.w / 2, ui.h / 2, ui.w / 2, ui.h / 2);
        if (t > 2.0f && at == 0) { ui.plate(ui.w / 2, ui.h - 28 - ui.bottom, 44, 13, 5, 2, Ui.CREAM, Ui.COBALT, Math.min(1, (t - 2) * 2)); ui.text("Tap", ui.w / 2, ui.h - 37.5f - ui.bottom, 15, Ui.INK, 1, Math.min(1, (t - 2) * 2)); }
        if (t > 1.2f) { float b = 0.6f + 0.4f * (float) Math.sin(t * 4); for (int i = 0; i < scenes.size(); i++) ui.sign(ui.w / 2 + (i - (scenes.size() - 1) / 2f) * 14, ui.h - 54 - ui.bottom, i == at ? 4 : 3, i == at ? 4 : 3, 4, 0.1f, i <= at ? Ui.YELLOW : Ui.GREY, 0, 0, i == at ? b : 0.6f); }
    }
    private static float fall(float a) { if (a <= 0) return 0; if (a < 0.7f) return a * a / 0.49f; float q = (a - 0.7f) / 0.3f; return 1 - 0.10f * (float) Math.sin(q * Math.PI) * (1 - q); }
    /** On to the next picture; false when that was the last. */
    boolean next(nail.audio.Sound snd) { if (t < 0.5f) return true; if (at + 1 >= scenes.size()) return false; at++; set(); if (scenes.get(at).sound >= 0) snd.play(scenes.get(at).sound, 0.8f, 1, 0); return true; }
    private void set() { t = 0; drawn = -1; float[][] old = pose.clone(); java.util.Arrays.fill(pose, null); for (float[] q : scenes.get(at).things) pose[(int) q[0]] = q; System.arraycopy(old, 0, from, 0, old.length); }
    private void form(Ui ui) {
        float ox = ui.x0, oy = (ui.h - 640) * 0.42f; swarm.begin();
        for (float[] q : scenes.get(at).lines) { if (q[0] == 0) swarm.line(q[1] + ox, q[2] + oy, q[3] + ox, q[4] + oy, q[5], (int) q[6]); else if (q[0] == 1) swarm.ring(q[1] + ox, q[2] + oy, q[3], q[4], q[5], q[6], q[7], (int) q[8]); else swarm.tuft(q[1] + ox, q[2] + oy, q[3], (int) q[4], (int) q[5]); }
    }
}
