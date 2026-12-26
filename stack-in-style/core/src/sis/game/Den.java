package sis.game;

import java.util.HashSet;
import sis.gfx.Draw;
import sis.sim.*;

/** All your animals and heads: press an animal with a pot of paint to change its coat, press a head to wear it. What is still to be won stands in the dark. */
final class Den extends Scene {
    /** Yours and the six to be won, one in each place. */
    private static final int HEADS = 7;
    private final App app;
    private final Draw d;
    private final int page;
    private final Bits bits = new Bits();
    private final float[] hop = new float[Kind.COUNT], nod = new float[HEADS];
    private float u, cx, t;
    private int finger = -1, target = -1;

    Den(App a, int page) { app = a; d = a.d; this.page = page; java.util.Arrays.fill(hop, 9); layout(); }

    void wants(HashSet<String> k) {
        for (int i = 0; i < Kind.COUNT; i++) { k.add(app.art.kinds[i].name + "_0"); if (app.save.ownsCoat(i)) k.add(app.art.kinds[i].name + "_1"); }
        for (int i = 0; i < HEADS; i++) k.add(Road.HEAD_NAME[i] + "_0");
        for (String s : new String[]{"w_mine_0", "w_head2_0", "back_0", "pot_0", "egg_0", "seat_0", "saw_0", "step_2"}) k.add(s);
        for (int i = 0; i < 10; i++) k.add("n_" + i + "_0");
    }
    int place() { return page; }
    void layout() { u = app.u; cx = app.w / 2; }

    private float top() { return app.h - app.top; }
    private float animalX(int i) { return cx + (i % 4 - (i >= 16 ? 0.5f : 1.5f)) * 1.56f * u; }
    private float gap() { return Math.min(1.62f * u, (top() - 1.3f * u - (app.bottom + 4.1f * u)) / 5); }
    private float animalY(int i) { return top() - 1.35f * u - (i / 4 + 1) * gap() + 0.1f * u; }
    private float headX(int i) { return cx + (i - 3) * 0.93f * u; }
    private float headY(int i) { return app.bottom + 1.15f * u; }

    /** 0 on: animals, 30 on: heads, 60: back. */
    private int at(float x, float y) {
        if (Math.hypot(x - 0.62f * u, y - (top() - 0.62f * u)) < 0.6f * u) return 60;
        for (int i = 0; i < Kind.COUNT; i++) if (Math.abs(x - animalX(i)) < 0.76f * u && y > animalY(i) - 0.15f * u && y < animalY(i) + gap() - 0.15f * u) return i;
        for (int i = 0; i < HEADS; i++) if (Math.abs(x - headX(i)) < 0.46f * u && y > headY(i) - 0.15f * u && y < headY(i) + 1.15f * u) return 30 + i;
        return -1;
    }
    void down(int id, float x, float y) { if (finger >= 0) return; finger = id; target = at(x, y); if (target >= 0) app.sound.touch(); }
    void move(int id, float x, float y) { }
    void up(int id, float x, float y, boolean lost) {
        if (id != finger) return;
        finger = -1; int w = target; target = -1;
        if (lost || w < 0 || at(x, y) != w) return;
        if (w == 60) { back(); return; }
        if (w >= 30) {
            w -= 30; nod[w] = 1;
            if (!app.save.ownsHead(w)) { app.sound.no(); return; }
            app.save.set("head", w); app.sound.hop(0); bits.burst(headX(w), headY(w) + 0.5f * u, u, 14, 2.4f, false);
            return;
        }
        if (!app.save.owns(w)) { app.sound.no(); hop[w] = 0.6f; return; }
        hop[w] = 0; app.sound.call(w, 0, 0.6f); Home.habitSound(app, app.art.kinds[w]);
        if (app.save.ownsCoat(w)) { app.save.set("coat" + w, 1 - app.save.coat(w)); app.sound.paint(); bits.burst(animalX(w), animalY(w) + 0.6f * u, u, 16, 2.6f, false); }
    }
    void back() { app.sound.tap(); app.home(-1); }

    void frame(float dt) {
        t += dt;
        for (int i = 0; i < hop.length; i++) hop[i] += dt * 2.2f;
        for (int i = 0; i < nod.length; i++) nod[i] = Math.max(0, nod[i] - dt * 3);
        d.plainLook();
        d.cast(); all(true); d.endCast();
        app.backdrop(page, 0, 0.24f, 0.18f, 1);
        all(false);
        d.prop("w_mine", 0, cx + 0.3f * u, top() - 0.72f * u, 3.7f * u, 0.01f);
        d.prop("w_head2", 0, cx, app.bottom + 3.18f * u, 2.6f * u, -0.01f);
        d.prop("back", 0, 0.62f * u, top() - 0.62f * u, 0.92f * u * (target == 60 ? 0.88f : 1), 0);
        bits.draw(d, dt, u);
    }

    private void dark() { d.mix = 0.80f; d.mixR = 0.10f; d.mixG = 0.08f; d.mixB = 0.10f; }
    private void all(boolean casting) {
        // Shelves, hung on two cords.
        for (int r = 0; r < 5; r++) {
            float y = animalY(r * 4);
            if (!casting) for (int s = -1; s <= 1; s += 2) d.cord(cx + s * 3.05f * u, y - 0.05f * u, cx + s * 3.05f * u, r == 0 ? app.h + u : animalY(r * 4 - 4) - 0.18f * u, 0.07f * u, 0xb98a55, 1);
            d.figure(app.art.kind("saw"), 0, cx, y - 0.02f * u, 1.50f * u, 0, false, 0, 0, 1, 0.6f);
        }
        for (int i = 0; i < Kind.COUNT; i++) {
            Kind k = app.art.kinds[i]; boolean mine = app.save.owns(i);
            float x = animalX(i), y = animalY(i), s = 0.60f * u / Math.max(0.62f, k.shape.reach) * (target == i ? 0.94f : 1), low = 9, q = hop[i], up = q < 1 && !mine ? 4 * q * (1 - q) * 0.3f * u : 0;
            float[] m = App.act(k, mine ? q / 2.2f : 9);
            x += m[0] * s; up += m[1] * s;
            for (float[] p : k.shape.piece) for (int j = 1; j < p.length; j += 2) low = Math.min(low, p[j]);
            if (!casting) d.smudge(x, y, 0.52f * u, 0.07f * u, 0.4f);
            if (!mine) { dark(); d.figure(k, 0, x, y - low * s + up, s * k.scale, 0, false, k.shape.cx / k.scale, k.shape.cy / k.scale, 1, 1); d.plainLook(); if (!casting) from(Road.ANIMAL, i, x + 0.42f * u, y); continue; }
            app.animal(i, x, y - low * s + up, s, m[2], Float.NaN, 0, (t * 0.8f + i * 1.3f) % 3.6f < 0.13f ? -1 : 0.62f, q > 1 && q < 1.3f ? 0.12f * (float) Math.sin((q - 1) / 0.3f * Math.PI) : 0);
            if (casting) continue;
            app.actMore(k, q / 2.2f, x, y - low * s, s);
            if (app.save.ownsCoat(i)) d.prop("pot", 0, x + 0.50f * u, y + 0.17f * u, 0.38f * u, 0);
        }
        for (int i = 0; i < HEADS; i++) {
            Kind k = app.art.kind(Road.HEAD_NAME[i]); boolean mine = app.save.ownsHead(i), on = app.save.head() == i;
            float x = headX(i), y = headY(i) + (on ? 0.20f * u : 0), s = (on ? 0.88f : 0.76f) * u * (target == 30 + i ? 0.94f : 1), a = 0.2f * (float) Math.sin(nod[i] * 12) * nod[i];
            // The one you wear sits on a red cushion.
            if (on) d.figure(app.art.kind("seat"), 0, x, y - 0.24f * u, 0.98f * u, 0); else if (!casting) d.smudge(x, y, 0.42f * u, 0.06f * u, 0.4f);
            if (!mine) dark();
            d.figure(k, 0, x, y, s, a);
            d.plainLook();
            if (mine && !casting) eyes(d, k, x, y, s, a, t + i);
            if (!mine && !casting) from(Road.HEAD, i, x + 0.22f * u, y - 0.12f * u);
        }
    }

    /** The number of the stop that gives this one. */
    private void from(int prize, int id, float x, float y) {
        for (int i = 0; i < Road.STOPS; i++) if (Road.stop(i).prize == prize && Road.stop(i).prizeId == id) { d.figure(app.art.kind("step"), 2, x, y, 0.56f * u, 0); Home.number(d, i + 1, x, y + 0.14f * u, 0.27f * u); return; }
    }

    /** What a stop gives, standing in its box. */
    static void prize(App app, Road.Stop s, float x, float y, float size, float t) {
        Draw d = app.d; float keep = d.alpha;
        if (s.prize == Road.HEAD) { Kind h = app.art.kind(Road.HEAD_NAME[s.prizeId]); d.figure(h, 0, x, y, 0.62f * size, 0); eyes(d, h, x, y, 0.62f * size, 0, t); return; }
        Kind k = app.art.kinds[s.prizeId];
        float z = 0.44f * size / k.shape.reach, low = 9;
        for (float[] p : k.shape.piece) for (int q = 1; q < p.length; q += 2) low = Math.min(low, p[q]);
        int coat = s.prize == Road.COAT ? 1 : 0;
        d.figure(k, coat, x, y - low * z, z * k.scale, 0, false, k.shape.cx / k.scale, k.shape.cy / k.scale, 1, 1);
        float shown = d.shown(k, coat);
        if (shown > 0) for (int e = 0; e < k.lid.length; e++) d.eye(x + (k.eye[3 * e] - k.shape.cx / k.scale) * z * k.scale, y - low * z + (k.eye[3 * e + 1] - k.shape.cy / k.scale) * z * k.scale, k.eye[3 * e + 2] * z * k.scale, 0, 0, 0.7f, App.lidOf(k, coat, e), 0, keep * shown);
        if (coat == 1) d.prop("pot", 0, x + 0.36f * size, y + 0.24f * size, 0.38f * size, 0);
    }

    static void eyes(Draw d, Kind k, float x, float y, float s, float a, float t) {
        float c = (float) Math.cos(a), i = (float) Math.sin(a);
        float shown = d.shown(k, 0);
        if (shown > 0) for (int e = 0; e < k.lid.length; e++) { float ex = k.eye[3 * e] * s, ey = k.eye[3 * e + 1] * s; d.eye(x + c * ex - i * ey, y + i * ex + c * ey, k.eye[3 * e + 2] * s, -0.2f, 0, t % 3.4f < 0.13f ? -1 : 0.55f, k.lid[e], a, d.alpha * shown); }
    }

    String where() { return "den"; }
}
