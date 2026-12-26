package sis.game;

import java.util.HashSet;
import sis.gfx.Draw;
import sis.sim.*;

/** The first screen: the title, one place of the road on hanging shelves, the two other ways to play and your animals along the table. */
final class Home extends Scene {
    private static final String[] LINE = {"STACK", "in Style"};
    private final App app;
    private final Draw d;
    final int page;
    private final int fresh;
    private Face me;
    private final Face[] rival = new Face[6];
    private final Bits bits = new Bits();
    private float u, cx, t, scroll, pull, coast;
    private final float[] hop = new float[Kind.COUNT], letter = new float[16];
    private int finger = -1, target = -1;
    private float x0, y0, lx, moved, held;
    private boolean cheered;

    /** Opens at the place of the next stop; won is the stop just passed, or -1. */
    Home(App a, int won) { this(a, won, Math.min(Road.PLACES - 1, a.save.won() / 6)); }
    Home(App a, int won, int page) {
        app = a; d = a.d; fresh = won; this.page = page;
        me = new Face(a.art.kind(Road.HEAD_NAME[a.save.head()]), 0); me.crowned = a.save.won() == Road.STOPS;
        for (int i = 0; i < 6; i++) { Road.Stop s = Road.stop(page * 6 + i); if (s.kind == Road.DUEL) rival[i] = new Face(a.art.kind(Road.HEAD_NAME[s.rivals[0]]), i + 1); }
        for (int i = 0; i < letter.length; i++) letter[i] = i < 5 ? -0.75f - 0.09f * i : 0.30f - 0.09f * i;
        java.util.Arrays.fill(hop, 9);
        layout();
    }

    void wants(HashSet<String> k) {
        for (int i = 0; i < 6; i++) {
            Road.Stop s = Road.stop(page * 6 + i);
            if (rival[i] != null) { k.add(rival[i].kind.name + "_0"); k.add(rival[i].kind.name + "_1"); }
            if (s.rivals.length > 1) k.add(Road.HEAD_NAME[s.rivals[1]] + "_0");
            if (s.prize == Road.COAT) k.add(app.art.kinds[s.prizeId].name + "_1");
            if (s.prize == Road.HEAD) k.add(Road.HEAD_NAME[s.prizeId] + "_0");
        }
        for (int i = 0; i < Kind.COUNT; i++) { k.add(app.art.kinds[i].name + "_0"); if (app.save.ownsCoat(i)) k.add(app.art.kinds[i].name + "_1"); }
        k.add(me.kind.name + "_0"); k.add(me.kind.name + "_1");
        for (String s : new String[]{"saw_0", "stool_0", "stool_1", "stool_2", "next_0", "back_0", "bell_0", "crown_0", "pot_0", "w_two_0", "egg_0", "w_tall_0", "sound_0", "sound_1", "music_0", "music_1"}) k.add(s);
        for (String l : LINE) for (char c : l.toCharArray()) if (c != ' ') k.add("t_" + c + "_0");
    }
    int place() { return page; }
    void layout() { u = app.u; cx = app.w / 2; }

    // ---- Places --------------------------------------------------------------------------------------------------

    private float shelfY(int row) { float hi = app.h - app.top - 3.45f * u, lo = app.ground() + 1.15f * u, gap = Math.min(3.1f * u, (hi - lo) / 2.05f); return (hi + lo) / 2 + (row == 0 ? 0.02f : -1) * gap; }
    private float stopX(int i) { return cx + ((i % 3 - 1) * 2.12f - 0.24f) * u; }
    private float stopY(int i) { return shelfY(i / 3) + 0.02f * u; }
    private float rowY() { return app.bottom + 0.42f * u; }
    private float animalX(int i) { return cx + (i * 1.32f - 2.65f) * u + scroll; }
    private float least() { return -(Kind.COUNT * 1.32f - 5.3f - 0.65f) * u; }
    private float bandY() { return app.ground() - 1.15f * u; }
    private float meX() { return cx - 2.55f * u; }
    private float soundX(int i) { return app.w - (0.52f + 0.86f * i) * u; }
    private float soundY() { return app.h - app.top - 0.48f * u; }
    private float beadsY() { return app.ground() + 0.62f * u; }

    // ---- Fingers -------------------------------------------------------------------------------------------------

    /** 0 to 5 stops, 10 two players, 11 how high, 12 your head, 13 sound, 14 music, 15 and 16 the places before and after, 20 on the animals. */
    private int at(float x, float y) {
        for (int i = 0; i < 2; i++) if (Math.hypot(x - soundX(i), y - soundY()) < 0.46f * u) return 13 + i;
        for (int i = 0; i < 6; i++) if (Math.abs(x - stopX(i)) < 1.02f * u && y > stopY(i) - 0.25f * u && y < stopY(i) + 2.3f * u) return i;
        if (Math.hypot(x - (cx - 2.75f * u), y - beadsY()) < 0.5f * u) return 15;
        if (Math.hypot(x - (cx + 2.75f * u), y - beadsY()) < 0.5f * u) return 16;
        if (Math.abs(x - meX()) < 0.75f * u && y > bandY() - 0.4f * u && y < bandY() + 1.35f * u) return 12;
        if (y > bandY() - 0.35f * u && y < bandY() + 0.95f * u) return x < cx + 0.72f * u ? 10 : 11;
        if (y < rowY() + 1.6f * u) for (int i = 0; i < Kind.COUNT; i++) if (Math.abs(x - animalX(i)) < 0.66f * u) return 20 + i;
        return -1;
    }

    void down(int id, float x, float y) {
        if (finger >= 0) return;
        finger = id; x0 = lx = x; y0 = y; moved = 0; target = at(x, y); held = 0; coast = 0;
        if (target >= 0) app.sound.touch();
    }
    void move(int id, float x, float y) {
        if (id != finger) return;
        moved = Math.max(moved, (float) Math.hypot(x - x0, y - y0));
        if (y0 < rowY() + 1.6f * u) { scroll += x - lx; coast = 0.6f * coast + 0.4f * (x - lx) / Math.max(0.004f, app.dt); }
        else pull = Math.abs(x - x0) > 0.2f * u ? x - x0 : 0;
        lx = x;
    }
    void up(int id, float x, float y, boolean lost) {
        if (id != finger) return;
        finger = -1;
        int was = target; target = -1;
        float dx = pull; pull = 0;
        if (lost) return;
        if (Math.abs(dx) > 0.9f * u) { turn(dx < 0 ? 1 : -1); return; }
        if (was < 0 || moved > 0.3f * u || at(x, y) != was) return;
        press(was);
    }

    private void turn(int by) {
        int p = page + by;
        if (p < 0 || p >= Road.PLACES) { app.sound.no(); return; }
        app.go(new Home(app, -1, p));
    }

    private void press(int w) {
        if (w < 6) {
            if (page * 6 + w > app.save.won()) { app.sound.no(); shake[w] = 1; return; }
            app.sound.tap(); app.play(Road.stop(page * 6 + w));
        } else if (w == 10) { app.sound.tap(); app.play(Road.two(page, app.save.owned())); }
        else if (w == 11) { app.sound.tap(); app.play(Road.tall(page, app.save.owned())); }
        else if (w == 12) nextHead();
        else if (w == 13) app.toggle("sound");
        else if (w == 14) app.toggle("music");
        else if (w == 15) turn(-1);
        else if (w == 16) turn(1);
        else {
            int a = w - 20;
            if (!app.save.owns(a)) { app.sound.no(); hop[a] = 0.6f; return; }
            hop[a] = 0; app.sound.call(a, 0, 0.6f); habitSound(app, app.art.kinds[a]);
            if (app.save.ownsCoat(a)) { app.save.set("coat" + a, 1 - app.save.coat(a)); app.sound.paint(); bits.burst(animalX(a), rowY() + 0.6f * u, u, 16, 2.6f, false); }
        }
    }
    static void habitSound(App app, Kind k) {
        if (k.habit == Kind.HOP || k.habit == Kind.UPRIGHT || k.habit == Kind.EGG) app.sound.hop(0); else if (k.habit == Kind.STICK) app.sound.stick(0); else if (k.habit == Kind.PRICK) app.sound.prick(0); else if (k.habit == Kind.WALK) app.sound.walk(0);
    }
    private final float[] shake = new float[6];

    /** Puts on the next head you have won. */
    private void nextHead() {
        int h = app.save.head(), n = h;
        do n = (n + 1) % Road.HEAD_NAME.length; while (!app.save.ownsHead(n));
        app.sound.hop(0);
        if (n == h) { me.feel(Face.GLAD, 1.5f); return; }
        app.save.set("head", n);
        me = new Face(app.art.kind(Road.HEAD_NAME[n]), 0); me.crowned = app.save.won() == Road.STOPS; me.feel(Face.GLAD, 1.2f);
        app.ask(this);
        bits.burst(meX(), bandY() + 0.5f * u, u, 14, 2.4f, false);
    }

    void back() { app.device.exit(); }

    // ---- The picture ---------------------------------------------------------------------------------------------

    void frame(float dt) {
        t += dt; held += dt;
        for (int i = 0; i < hop.length; i++) hop[i] += dt * 2.2f;
        for (int i = 0; i < letter.length; i++) letter[i] += dt * 1.9f;
        for (int i = 0; i < 6; i++) shake[i] = Math.max(0, shake[i] - dt * 2.5f);
        if (finger < 0) { scroll += coast * dt; coast *= Math.max(0, 1 - 4 * dt); if (scroll > 0) scroll += -scroll * Math.min(1, dt * 12); if (scroll < least()) scroll += (least() - scroll) * Math.min(1, dt * 12); }
        me.tick(dt);
        int next = app.save.won() - page * 6;
        for (int i = 0; i < 6; i++) if (rival[i] != null) { rival[i].turn = i == next; rival[i].mood = i == next ? Face.CALM : i < next ? Face.GLAD : Face.CALM; rival[i].tick(dt); }
        d.plainLook();
        d.cast(); shelves(true); title(true); d.endCast();
        app.backdrop(page, 0, 0.24f, 0.18f, 1);
        shelves(false);
        title(false);
        band();
        row();
        if (fresh >= 0 && t > 0.5f && !cheered) { cheered = true; int i = Math.min(fresh, Road.STOPS - 1); if (i / 6 == page) bits.burst(stopX(i % 6), stopY(i % 6) + u, u, 40, 4, false); app.sound.prize(); }
        bits.draw(d, dt, u);
    }

    private void title(boolean casting) {
        float y = app.h - app.top - 2.02f * u; int n = 0;
        for (int l = 0; l < 2; l++) {
            float size = l == 0 ? 1.46f * u : 1.04f * u, wide = 0;
            // The same air between all letters, measured from their own widths.
            for (char c : LINE[l].toCharArray()) wide += width(c) * size;
            float x = cx - wide / 2;
            for (char c : LINE[l].toCharArray()) {
                float w = width(c) * size;
                if (c != ' ') {
                    float q = Math.max(0, letter[n]), land = q < 0.5f ? 1 - 4 * q * q : q < 0.8f ? 0.10f * (float) Math.sin((q - 0.5f) / 0.3f * Math.PI) : 0;
                    float a = 0.05f * (float) Math.sin(n * 2.4f) + 0.02f * (float) Math.sin(t * 1.4f + n), press = q > 0.5f && q < 0.62f ? 0.12f * (float) Math.sin((q - 0.5f) / 0.12f * Math.PI) : 0;
                    Kind k = app.art.kind("t_" + c);
                    d.figure(k, 0, x + w / 2, y + land * 5.5f * u + (n % 2 == 0 ? 0.05f : -0.03f) * size, size, a, false, k.x0 + k.size / 2, 0, 1 + press, 1 - press);
                    n++;
                }
                x += w;
            }
            y -= 1.10f * u;
        }
    }
    private static float width(char c) {
        switch (c) { case ' ': return 0.30f; case 'S': return 0.76f; case 'T': return 0.76f; case 'i': return 0.44f; case 'l': return 0.42f; case 't': return 0.58f; case 'a': return 0.74f; case 'c': return 0.68f; case 'k': return 0.80f; case 'n': return 0.78f; case 'y': return 0.74f; default: return 0.72f; }
    }

    private void shelves(boolean casting) {
        for (int r = 0; r < 2; r++) {
            float y = shelfY(r);
            if (!casting) for (int s = -1; s <= 1; s += 2) d.cord(cx + s * 3.05f * u, y - 0.05f * u, cx + s * 3.05f * u, r == 0 ? app.h + u : shelfY(0) - 0.2f * u, 0.07f * u, 0xb98a55, 1);
            Kind k = app.art.kind("saw");
            d.figure(k, 0, cx, y, 1.50f * u, 0, false, 0, 0, 1, 0.9f);
        }
        int next = app.save.won() - page * 6;
        for (int i = 0; i < 6; i++) {
            Road.Stop s = Road.stop(page * 6 + i);
            boolean open = i <= next, past = i < next;
            float x = stopX(i) + 0.09f * u * (float) Math.sin(shake[i] * 20) * shake[i], y = stopY(i), grow = target == i ? 0.95f : i == next ? 1 + 0.02f * (float) Math.sin(t * 4) : 1;
            if (!casting) d.smudge(x, y + 0.03f * u, 0.8f * u, 0.10f * u, 0.45f);
            d.dim(open ? 1 : 0.62f);
            d.figure(app.art.kind("stool"), past ? 1 : open ? 0 : 2, x, y, 1.42f * u * grow, 0, false, 0, 0, 1, 0.75f);
            float top = y + 0.39f * u;
            if (rival[i] != null) {
                if (s.rivals.length > 1 && !casting) { Kind o = app.art.kind(Road.HEAD_NAME[s.rivals[1]]); d.figure(o, 0, x + 0.42f * u, top + 0.30f * u, 0.80f * u, 0.06f); beadEyes(o, x + 0.42f * u, top + 0.30f * u, 0.80f * u, 0.06f); }
                if (casting) d.figure(rival[i].kind, 0, x, top, 1.02f * u, 0); else rival[i].draw(d, x - (s.rivals.length > 1 ? 0.2f * u : 0), top, (s.rivals.length > 1 ? 0.92f : 1.02f) * u * grow, Float.NaN, 0);
            } else little(s, x, top, casting);
            if (!casting && !past) prize(s, x + 0.98f * u, y + 0.02f * u, open);
            d.plainLook();
            if (!casting && i == next) d.prop("next", 0, x, y + 0.13f * u, (0.74f + 0.05f * (float) Math.sin(t * 5)) * u * (target == i ? 0.88f : 1), 0);
        }
        if (casting) return;
        // Beads for the six places, the one on show the largest.
        for (int i = 0; i < Road.PLACES; i++) d.bead(cx + (i - 2.5f) * 0.52f * u, beadsY(), (i == page ? 0.19f : 0.12f) * u, i * 6 <= app.save.won() ? new int[]{0xe0412f, 0x2f9fb5, 0x4fa055, 0xe88a3a, 0x5b7fc7, 0x7a4fb0}[i] : 0xa89c8a, 1);
        if (page > 0) d.prop("back", 0, cx - 2.75f * u, beadsY(), 0.72f * u * (target == 15 ? 0.88f : 1), 0);
        if (page < Road.PLACES - 1) { Kind k = app.art.kind("back"); d.figure(k, 0, cx + 2.75f * u, beadsY(), 0.72f * u / k.size * (target == 16 ? 0.88f : 1), 0, true, 0, 0, 1, 1); }
        for (int i = 0; i < 2; i++) d.prop(i == 0 ? "sound" : "music", app.save.get(i == 0 ? "sound" : "music", 1) == 1 ? 0 : 1, soundX(i), soundY(), 0.74f * u * (target == 13 + i ? 0.88f : 1), 0);
    }

    /** A solo stop shows what it asks: animals under the bell, animals one on another, or a pile fast asleep. */
    private void little(Road.Stop s, float x, float y, boolean casting) {
        float z = 0.50f * u;
        int n = s.kind == Road.BELL ? 2 : 3;
        for (int i = 0; i < n; i++) {
            Kind k = app.art.kinds[s.set[(i * 2 + (s.kind == Road.SAVE ? 1 : 0)) % s.set.length]];
            float low = 9, high = -9;
            for (float[] p : k.shape.piece) for (int q = 1; q < p.length; q += 2) { low = Math.min(low, p[q]); high = Math.max(high, p[q]); }
            float f = Math.min(1, 0.80f / (high - low)) * z, a = 0; boolean asleep = s.kind == Road.SAVE;
            app.animal(k.id, x + (i % 2 == 0 ? -0.03f : 0.05f) * u, y - low * f, f, a, Float.NaN, 0, asleep || (t * 0.9f + i) % 3.3f < 0.13f ? -1 : 0.62f, asleep ? 0.03f * (float) Math.sin(t * 1.9f + i * 2) : 0);
            y += (high - low) * f * 0.93f;
        }
        // The sleeping ones breathe out a letter now and then.
        float q = t * 0.4f % 1.4f;
        if (s.kind == Road.SAVE && q < 1 && !casting) { d.alpha = Math.min(1, 5 * q) * Math.min(1, 3 * (1 - q)); d.prop("t_Z", 0, x + (0.30f + 0.12f * q) * u, y + (0.45f * q - 0.05f) * u, 0.42f * u, 0.2f * (float) Math.sin(q * 7)); d.plainLook(); }
        if (s.kind == Road.BELL) d.figure(app.art.kind("bell"), 0, x, y + 0.60f * u, 0.55f * u, 0.12f * (float) Math.sin(t * 2.2f), false, 0, 0.92f, 1, 1);
    }

    private void prize(Road.Stop s, float x, float y, boolean open) {
        if (s.prize == Road.HEAD) { Kind h = app.art.kind(Road.HEAD_NAME[s.prizeId]); d.smudge(x, y, 0.32f * u, 0.05f * u, 0.4f); d.figure(h, 0, x, y, 0.62f * u, 0); beadEyes(h, x, y, 0.62f * u, 0); return; }
        Kind k = app.art.kinds[s.prizeId];
        float z = 0.44f * u / k.shape.reach, low = 9;
        for (float[] p : k.shape.piece) for (int q = 1; q < p.length; q += 2) low = Math.min(low, p[q]);
        int coat = s.prize == Road.COAT ? 1 : 0;
        d.smudge(x, y, 0.32f * u, 0.05f * u, 0.4f);
        d.figure(k, coat, x, y - low * z, z * k.scale, 0, false, k.shape.cx / k.scale, k.shape.cy / k.scale, 1, 1);
        for (int e = 0; e < k.lid.length; e++) d.eye(x + (k.eye[3 * e] - k.shape.cx / k.scale) * z * k.scale, y - low * z + (k.eye[3 * e + 1] - k.shape.cy / k.scale) * z * k.scale, k.eye[3 * e + 2] * z * k.scale, 0, 0, 0.7f, App.lidOf(k, coat, e), 0, 1);
        if (coat == 1) d.prop("pot", 0, x + 0.30f * u, y + 0.16f * u, 0.36f * u, 0);
    }

    private void beadEyes(Kind k, float x, float y, float s, float a) {
        float c = (float) Math.cos(a), i = (float) Math.sin(a);
        for (int e = 0; e < k.lid.length; e++) { float ex = k.eye[3 * e] * s, ey = k.eye[3 * e + 1] * s; d.eye(x + c * ex - i * ey, y + i * ex + c * ey, k.eye[3 * e + 2] * s, -0.2f, 0, t % 3.4f < 0.13f ? -1 : 0.55f, k.lid[e], a, 1); }
    }

    private void band() {
        me.draw(d, meX(), bandY() - 0.12f * u, 0.98f * u * (target == 12 ? 0.95f : 1), Float.NaN, 0);
        sign("w_two", cx - 0.42f * u, 10); sign("w_tall", cx + 2.05f * u, 11);
    }
    private void sign(String w, float x, int id) { d.prop(w, 0, x, bandY() + 0.28f * u, 2.42f * u * (target == id ? 0.92f : 1), id == 10 ? 0.025f : -0.03f); }

    private void row() {
        for (int i = 0; i < Kind.COUNT; i++) {
            float x = animalX(i);
            if (x < -u || x > app.w + u) continue;
            Kind k = app.art.kinds[i];
            float s = 0.62f * u / Math.max(0.62f, k.shape.reach), low = 9, q = hop[i], up = q < 1 && !app.save.owns(i) ? 4 * q * (1 - q) * 0.45f * u : 0;
            float[] m = App.act(k, app.save.owns(i) ? q / 2.2f : 9);
            x += m[0] * s; up += m[1] * s;
            for (float[] p : k.shape.piece) for (int j = 1; j < p.length; j += 2) low = Math.min(low, p[j]);
            d.smudge(x, rowY(), 0.52f * u, 0.07f * u, 0.4f);
            if (!app.save.owns(i)) { d.mix = 0.90f; d.mixR = 0.035f; d.mixG = 0.02f; d.mixB = 0.03f; d.figure(k, 0, x, rowY() - low * s + up, s * k.scale, 0, false, k.shape.cx / k.scale, k.shape.cy / k.scale, 1, 1); d.plainLook(); continue; }
            app.animal(i, x, rowY() - low * s + up, s, m[2], Float.NaN, 0, (t * 0.8f + i * 1.3f) % 3.6f < 0.13f ? -1 : 0.62f, q > 1 && q < 1.3f ? 0.12f * (float) Math.sin((q - 1) / 0.3f * Math.PI) : 0);
            app.actMore(k, q / 2.2f, x, rowY() - low * s, s);
            if (app.save.ownsCoat(i)) d.prop("pot", 0, x + 0.46f * u, rowY() + 0.17f * u, 0.36f * u, 0);
        }
    }

    String where() { return "home " + page + " won " + app.save.won(); }
    public float[] spot(int i) { return new float[]{stopX(i), app.h - stopY(i) - u}; }
}
