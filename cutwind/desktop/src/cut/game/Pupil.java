package cut.game;

import cut.audio.Sound;
import cut.desktop.Box;
import cut.desktop.DesktopGl;
import cut.sim.Duel;
import cut.sim.Kite;

/**
 * Takes the coach's lessons as different pupils: idea (does what is taught), slow (a second late), wrong (does the opposite), idle (never touches),
 * edge (holds the kite in a corner), taps. Pupil [height [names,with,commas]] prints how long each lesson took and how often it went well; none may stall.
 * In a match (see Career) the pupil does nothing but the first idea: up, past the rival's kite, and across.
 */
public final class Pupil {
    private final String how;
    private boolean down;
    private float x = 5, y = 4, wx, wy, late, t, gone;
    private boolean lift;
    private int id = 1;
    public Pupil(String how) { this.how = how; }

    public void step(App a, float dt, float unit, int w, int h) {
        Match m = a.match();
        if (m == null || a.state() != 1 || m.state != Match.FIGHT) { let(a, unit, w, h); return; }
        Duel d = m.d;
        Kite me = d.kites[0], it;
        int r = m.n > 2 && d.kites[1].cut ? 2 : 1;
        it = d.kites[r];
        t += dt;
        if (how.equals("idle")) return;
        if (how.equals("taps")) {
            if (t > 0.6f) { t = 0; float px = (0.5f + 0.4f * (float) Math.sin(m.drill.time * 7.7f)) * w, py = h * (0.5f + 0.3f * (float) Math.sin(m.drill.time * 5.1f)); a.touch(App.DOWN, 1, px, py); a.touch(App.UP, 1, px, py); }
            return;
        }
        // What to do is only looked at now and then: every fifth of a second, or every second.
        late -= dt;
        if (late <= 0) {
            late = how.equals("slow") ? 1 : how.equals("human") ? 0.4f : 0.2f;
            boolean mine = d.cross[r] && Duel.colour(me, d.fromA[r]) > 0.5f, danger = d.cross[r] && !mine && Duel.colour(it, d.fromB[r]) > 0.5f;
            int kind = m.drill == null ? Drill.ABOVE : m.drill.kind;
            float tx = it.x + 1.8f, ty = it.y + 3.2f;
            lift = false;
            boolean wrong = how.equals("wrong");
            if (how.equals("edge")) { tx = 0.5f; ty = 99; }
            else if (kind == Drill.LETGO || kind == Drill.WHEN) {
                tx = 5; ty = 9 + (float) Math.sin(t);
                if (m.drill.aimX > 0 && !wrong) { tx = m.drill.aimX; ty = m.drill.aimY; }
                if (danger && !wrong) lift = true;
                if (kind == Drill.WHEN && !d.cross[r] && it.x < 7.5f) { if (wrong) lift = true; else ty = it.y + 3; }
            } else if (kind == Drill.READ && (m.drill.good == 0 || wrong)) { tx = Math.sin(t * 6) > 0 ? 9 : 1; ty = 9; late = Math.min(late, 0.05f); }
            else if (wrong) { tx = it.x + 1; ty = it.y - 3; }
            else if (d.cross[r]) { tx += 2.2f * (float) Math.sin(t * 4); }
            else if (me.y < it.y + 1.2f) tx = me.x;
            float dx = tx - me.x, dy = ty - me.y, l = (float) Math.sqrt(dx * dx + dy * dy) + 1e-3f, p = Math.min(1, l);
            wx = dx / l * p; wy = dy / l * p;
        }
        if (lift) { let(a, unit, w, h); return; }
        if (!down) { x = 5; y = 5; a.touch(App.DOWN, ++id, sx(unit, w), sy(unit, h)); down = true; return; }
        x += wx * 12 * dt; y += wy * 12 * dt;
        if (x < 0.4f || x > 9.6f || y < 1 || y > 13) { let(a, unit, w, h); return; }
        a.touch(App.MOVE, id, sx(unit, w), sy(unit, h));
    }
    private void let(App a, float u, int w, int h) { if (down) a.touch(App.UP, id, sx(u, w), sy(u, h)); down = false; }
    private float sx(float u, int w) { return (x - 5) * u + w / 2f; }
    private float sy(float u, int h) { return h - y * u; }

    public static void main(String[] v) {
        int H = v.length > 0 ? Integer.parseInt(v[0]) : 1170;
        final float U = Math.min(54, H / 17.5f);
        DesktopGl gl = new DesktopGl(540, H);
        for (String how : (v.length > 1 ? v[1] : "idea,human,slow,wrong,idle,edge,taps").split(",")) {
            StringBuilder o = new StringBuilder(how + ":");
            for (int k = 0; k < Drill.COUNT; k++) {
                App a = new App(new Box("done 6\nset 1,1,1,1\n"), new Sound());
                a.patient = true;
                a.resized(540, H);
                a.created(gl);
                a.blind = true;
                a.lesson(k);
                Pupil p = new Pupil(how);
                float s = 0;
                while (a.state() == 1 && s < 100) { p.step(a, 1 / 60f, U, 540, H); a.frame(1 / 60f); s += 1 / 60f; }
                o.append(String.format("  %s %d/%d in %.0f s, lost %d", Drill.NAME[k], a.match().drill.good, a.match().drill.need, s, a.match().won[1]));
            }
            System.out.println(o);
        }
    }
}
