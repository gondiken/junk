package cut.game;

import cut.sim.Kite;
import cut.sim.Pilot;

/** A thumb on the glass: it thinks like a Pilot but can only drag, at a person's speed. */
public final class Thumb {
    public final Pilot p;
    private boolean down;
    private float x = 5, y = 4;
    private final Kite want = new Kite();
    private int id = 1;
    public Thumb(int kites, int seed, float think, float ahead, float shaky, float idle) { p = new Pilot(kites, seed); p.think = think; p.ahead = ahead; p.shaky = shaky; p.idle = idle; }

    public void step(App a, float dt, float unit, int w, int h) {
        Match m = a.match();
        if (m == null || a.state() != 1) { if (down) { a.touch(App.UP, id, sx(unit, w), sy(unit, h)); down = false; } return; }
        Kite k = m.d.kites[0];
        // Think with the kite's own controls, then turn the wish into a drag.
        boolean hold = k.hold; float cx = k.cx, cy = k.cy;
        k.hold = want.hold; k.cx = want.cx; k.cy = want.cy;
        if (m.state == Match.FIGHT) p.fly(m.d, 0, dt); else { k.hold = true; k.cx = 0; k.cy = k.y < 9 ? .5f : 0; }
        want.hold = k.hold; want.cx = k.cx; want.cy = k.cy;
        k.hold = hold; k.cx = cx; k.cy = cy;
        if (!want.hold) { if (down) { a.touch(App.UP, id, sx(unit, w), sy(unit, h)); down = false; } return; }
        if (!down) { x = 5; y = 4.5f; a.touch(App.DOWN, ++id, sx(unit, w), sy(unit, h)); down = true; return; }
        // Fingers move at up to about 14 units (10 cm) a second and stay on the lower half.
        x += want.cx * 14 * dt; y += want.cy * 14 * dt;
        if (x < 0.5f || x > 9.5f || y < 1 || y > 11) { a.touch(App.UP, id, sx(unit, w), sy(unit, h)); x = 5; y = 4.5f; a.touch(App.DOWN, ++id, sx(unit, w), sy(unit, h)); return; }
        a.touch(App.MOVE, id, sx(unit, w), sy(unit, h));
    }
    private float sx(float u, int w) { return (x - 5) * u + w / 2f; }
    private float sy(float u, int h) { return h - y * u; }
}
