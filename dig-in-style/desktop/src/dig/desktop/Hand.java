package dig.desktop;

import dig.sim.Sim;
import java.util.List;
import java.util.Random;

/** Plays an answer the way a finger would; wobble is how far, in cells, it strays. */
public final class Hand {
    static final float R = 6;
    final Sim s;
    final List<String[]> plan;
    final float wobble;
    final Random r;
    int at, leg, wait;
    float x, y, ox, oy, px, py, speed = 0.6f, radius = R;
    boolean down;

    public Hand(Sim s, List<String[]> plan, float wobble, long seed) {
        this.s = s; this.plan = plan; this.wobble = wobble; r = new Random(seed);
        ox = shift(); oy = shift();
        if (wobble > 0) speed *= 0.6f + r.nextFloat() * 1.2f;
    }
    private float shift() { return (float) r.nextGaussian() * wobble; }
    public boolean done() { return at >= plan.size(); }

    public void act() {
        if (done()) return;
        String[] w = plan.get(at);
        if (w[0].equals("turn")) { s.turnOver(); at++; return; }
        if (w[0].equals("wait")) { if (++wait >= Integer.parseInt(w[1])) { wait = 0; at++; } return; }
        if (w[0].equals("settle")) { if (++wait > 4000 || s.still > 40) { wait = 0; at++; } return; }
        if (!down) { x = n(w, 0); y = n(w, 1); px = x + ox; py = y + oy; leg = 1; down = true; s.rub(px, py, px, py, radius, null); if (w.length <= 3) { up(); } return; }
        float tx = n(w, leg * 2), ty = n(w, leg * 2 + 1), dx = tx - x, dy = ty - y, d = (float) Math.sqrt(dx * dx + dy * dy);
        if (d <= speed) { x = tx; y = ty; leg++; } else { x += dx / d * speed; y += dy / d * speed; }
        ox += (shift() - ox) * 0.03f; oy += (shift() - oy) * 0.03f;
        s.rub(px, py, x + ox, y + oy, radius, null);
        px = x + ox; py = y + oy;
        if (leg * 2 + 2 >= w.length) up();
    }
    private void up() { down = false; at++; ox = shift(); oy = shift(); }
    private static float n(String[] w, int i) { return Float.parseFloat(w[i + 1]); }
}
