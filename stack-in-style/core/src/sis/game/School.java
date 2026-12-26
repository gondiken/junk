package sis.game;

import java.util.HashSet;
import sis.gfx.Draw;

/** The coach's page: every lesson, to be played as often as you like, and the coach, who falls asleep when pressed and then keeps quiet. */
final class School extends Scene {
    private static final int BACK = 60, OWL = 61, ROWS = Drill.COUNT + 1;
    private final App app;
    private final Draw d;
    private final int page;
    private float u, cx, t;
    private int finger = -1, target = -1;

    School(App a, int page) { app = a; d = a.d; this.page = page; layout(); }

    void wants(HashSet<String> k) { for (String s : new String[]{"back_0", "owl_0", "star_0", "step_0", "step_1", "t_Z_0"}) k.add(s); for (int i = 0; i < 10; i++) k.add("n_" + i + "_0"); }
    int place() { return page; }
    void layout() { u = app.u; cx = app.w / 2; }
    private float top() { return app.h - app.top; }
    private float gap() { return Math.min(1.25f * u, (top() - 1.5f * u - (app.bottom + 3.0f * u)) / ROWS); }
    private float rowY(int i) { return top() - 1.55f * u - (i + 0.5f) * gap(); }

    private int at(float x, float y) {
        if (Math.hypot(x - 0.62f * u, y - (top() - 0.62f * u)) < 0.6f * u) return BACK;
        for (int i = 0; i < ROWS; i++) if (Math.abs(x - cx) < 3 * u && Math.abs(y - rowY(i)) < gap() / 2) return i;
        return y < app.bottom + 2.7f * u ? OWL : -1;
    }
    void down(int id, float x, float y) { if (finger >= 0) return; finger = id; target = at(x, y); if (target >= 0) app.sound.touch(); }
    void move(int id, float x, float y) { }
    void up(int id, float x, float y, boolean lost) {
        if (id != finger) return;
        finger = -1; int w = target; target = -1;
        if (lost || w < 0 || at(x, y) != w) return;
        if (w == BACK) { back(); return; }
        app.sound.tap();
        if (w == OWL) app.save.set("coach", app.save.coach() ? 0 : 1);
        else if (w == 0) app.play(Road.stop(0));
        else app.go(new Play(app, Drill.ORDER[w - 1], null, page));
    }
    void back() { app.sound.tap(); app.home(-1); }

    void frame(float dt) {
        t += dt;
        boolean on = app.save.coach();
        d.plainLook();
        d.cast(); d.endCast();
        app.backdrop(page, 0, 0.24f, 0.18f, 1);
        Say.card(d, "Lessons", cx, top() - 0.72f * u, 0.58f * u, 5 * u, 1, Say.PAPER);
        for (int i = 0; i < ROWS; i++) {
            float y = rowY(i), z = target == i ? 0.96f : 1;
            d.card(cx, y, 6.0f * u * z, 0.98f * u * z, Say.PAPER, i * 2.1f, 1);
            boolean done = i == 0 ? app.save.won() > 0 : app.save.taught(Drill.ORDER[i - 1]), star = i == 0 ? done : app.save.learnt(Drill.ORDER[i - 1]);
            d.figure(app.art.kind("step"), done ? 1 : 0, cx - 2.45f * u * z, y - 0.22f * u, 0.74f * u * z, 0); Home.number(d, i + 1, cx - 2.45f * u * z, y - 0.04f * u, 0.34f * u);
            String s = i == 0 ? "First moves" : Drill.TITLE[Drill.ORDER[i - 1]];
            d.text(s, cx - 1.9f * u + d.width(s) * 0.21f * u, y - 0.14f * u, 0.42f * u * z, Say.INK, 1);
            if (star) d.prop("star", 0, cx + 2.55f * u * z, y, 0.52f * u, 0.05f * (float) Math.sin(t * 1.5f + i));
        }
        App.owl(app, cx - 2.1f * u, app.bottom + 0.55f * u, 1.45f * u * (target == OWL ? 0.95f : 1), on, 1, t);
        Say.card(d, on ? "The coach helps you.\nTap the owl to turn it off." : "The coach is asleep.\nTap the owl to turn it on.", cx + 0.95f * u, app.bottom + 1.45f * u, 0.38f * u, 4.2f * u, 1, on ? Say.GREEN : Say.PAPER);
    }
    String where() { return "school"; }
}
