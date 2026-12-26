package nail.game;

import nail.audio.Sound;
import nail.gfx.Draw;
import nail.gfx.Gl;

/** The game: pages, fingers, what is kept. */
public final class App {
    public static final int DOWN = 0, MOVE = 1, UP = 2, CANCEL = 3;
    private final Platform dev; private final Sound snd;
    public Ui ui; public View v; private Draw d; public Battle b; public Story st = new Story();
    private int w, h; private float top, bottom;
    public App(Platform dev, Sound snd) { this.dev = dev; this.snd = snd; }
    public void insets(float t, float bt) { top = t; bottom = bt; }
    public void created(Gl gl, int w, int h) {
        d = new Draw(gl); int[] z = new int[2]; byte[] n = dev.picture("things_n.png", z), c = dev.picture("things_c.png", z); d.things(n, c, z[0], z[1]); ui = new Ui(d, dev); v = new View(d); resized(w, h);
        b = new Battle(Levels.get(st), st, ui, v, snd, dev);
    }
    public void begin(Story t) { st = t; b = new Battle(Levels.get(st), st, ui, v, snd, dev); }
    public void resized(int w, int h) { this.w = w; this.h = h; d.size(w, h); ui.size(w, h, top, bottom); if (b != null) b.layout(); }
    public void frame(float dt) { d.gl.clear(0.10f, 0.09f, 0.10f, 1); b.frame(dt); }
    public void touch(int what, int id, float x, float y) {
        if (what == DOWN) { String q = ui.at(x, y); if (q != null) { ui.pressed = q; return; } b.touch(what, id, x, y); }
        else { if (ui.pressed != null) { if (what == UP) { if (ui.pressed.equals(ui.at(x, y))) b.press(ui.pressed); ui.pressed = null; } return; } b.touch(what, id, x, y); }
    }
    public void back() { } public void away() { } public boolean covered() { return false; }
}
