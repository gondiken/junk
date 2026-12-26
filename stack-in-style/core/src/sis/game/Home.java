package sis.game;

import java.util.HashSet;
import sis.gfx.Draw;
import sis.sim.*;

/** The first screen: the road with its numbered stops, which you climb with your own head on, one big board to play on, and three small ones for the rest. */
final class Home extends Scene {
    private static final String[] LINE = {"STACK", "in Style"};
    /** Heights along the road, in measures: from stop to stop, and the room for the name of a place. */
    private static final float STEP = 1.62f, GATE = 2.0f;
    /** The road never rolls so fast that its pictures can't be read in time. */
    private static final float FAST = 20;
    private static final int PLAY = 40, TWO = 41, TALL = 42, DEN = 43, SOUND = 44, MUSIC = 45, OWL = 46;
    private final App app;
    private final Draw d;
    private final int fresh, now;
    private final Face me;
    private final Face[] rival = new Face[Road.STOPS];
    private final Bits bits = new Bits();
    private float u, cx, t, roll, coast, aim = Float.NaN;
    private final float[] letter = new float[16], shake = new float[Road.STOPS];
    private int finger = -1, target = -1, page;
    /** The last place whose pictures were there: it stays in view until those of the next have been read. */
    private int seen = -1;
    private float x0, y0, ly, moved;
    /** How far along the road your head stands, in stops. */
    private float at;
    private boolean cheered;

    /** Opens at the next stop; won is the stop just passed, or -1: then your head walks on from it. */
    Home(App a, int won) {
        app = a; d = a.d; now = a.save.won(); fresh = won >= 0 && won == now - 1 ? won : -1;
        me = new Face(a.art.kind(Road.HEAD_NAME[a.save.head()]), 0); me.crowned = now == Road.STOPS;
        for (int i = 0; i < Road.STOPS; i++) { Road.Stop s = Road.stop(i); if (s.kind == Road.DUEL) rival[i] = new Face(a.art.kind(Road.HEAD_NAME[s.rivals[0]]), i + 1); }
        for (int i = 0; i < letter.length; i++) letter[i] = i < 5 ? -0.55f - 0.09f * i : 0.10f - 0.09f * i;
        at = fresh >= 0 ? fresh : Math.min(now, Road.STOPS - 1); roll = camera(at); page = place(roll);
        layout();
    }

    void wants(HashSet<String> k) {
        k.add(me.kind.name + "_0"); k.add(me.kind.name + "_1");
        if (seen >= 0) { k.add("place" + seen); k.add("table" + seen); }
        for (int p = Math.max(0, page - 1); p <= Math.min(Road.PLACES - 1, page + 1); p++) {
            k.add("place" + p); k.add("table" + p); k.add("w_p" + p + "_0");
            for (int i = p * 6; i < p * 6 + 6; i++) {
                Road.Stop s = Road.stop(i);
                for (int r : s.rivals) k.add(Road.HEAD_NAME[r] + "_0");
                if (s.kind != Road.DUEL) for (int a : s.set) { k.add(app.art.kinds[a].name + "_0"); if (app.save.coat(a) > 0) k.add(app.art.kinds[a].name + "_1"); }
                if (s.prize == Road.HEAD) k.add(Road.HEAD_NAME[s.prizeId] + "_0"); else k.add(app.art.kinds[s.prizeId].name + "_" + (s.prize == Road.COAT ? 1 : 0));
            }
        }
        for (int a : BOARD) { k.add(app.art.kinds[a].name + "_0"); if (app.save.coat(a) > 0) k.add(app.art.kinds[a].name + "_1"); }
        for (String s : new String[]{"sun_0", "tomato_0", "step_0", "step_1", "step_2", "star_0", "gift_0", "pebble_0", "pebble_1", "card_0", "card_1", "card_2", "owl_0", "w_play_0", "w_two_0", "w_tall_0", "w_mine_0", "bell_0", "crown_0", "pot_0", "t_Z_0", "sound_0", "sound_1", "music_0", "music_1"}) k.add(s);
        for (String l : LINE) for (char c : l.toCharArray()) if (c != ' ') k.add("t_" + c + "_0");
        for (int i = 0; i < 10; i++) k.add("n_" + i + "_0");
    }
    int place() { return page; }
    void layout() { u = app.u; cx = app.w / 2; }

    // ---- The road ------------------------------------------------------------------------------------------------

    /** Heights are in measures from the start of the road; the road goes from side to side. */
    private static float high(float i) { float p = Math.max(0, Math.min(Road.PLACES - 1, (float) Math.floor(i / 6 + 1e-4f))), in = i - 6 * p; return GATE + p * (6 * STEP + GATE) + in * STEP + (in > 5 ? (in - 5) * (p < Road.PLACES - 1 ? GATE : 0) : 0); }
    private static float side(float i) { return 1.22f * (float) Math.cos(i * Math.PI); }
    private static float gate(int p) { return high(6 * p) - 1.42f; }
    private float camera(float i) { return Math.max(0, high(i) - 2.35f); }
    private static float last() { return high(Road.STOPS - 1) - 2.35f; }
    /** Which place fills the picture when the road is rolled so far. */
    private int place(float r) { int p = 0; while (p < Road.PLACES - 1 && gate(p + 1) < r + 2.4f) p++; return p; }

    private float edge() { return app.ground() + 0.42f * u; }
    private float roadY(float high) { return edge() + (high - roll) * u; }
    private float stopX(float i) { return cx + side(i) * u; }
    private float stopY(float i) { return roadY(high(i)); }
    /** Things leave the picture behind the title. */
    private float shown(float y) { return Math.max(0, Math.min(1, (app.h - app.top - 3.05f * u - y) / (0.9f * u))); }

    // ---- The boards ----------------------------------------------------------------------------------------------

    private static final int[] BOARD = {0, 6, 3, 4};
    private float playX() { return cx + 0.62f * u; }
    private float owlX() { return cx - 2.55f * u; }
    private float playY() { return app.bottom + 2.72f * u; }
    private float cardX(int i) { return cx + (i - 1) * 2.14f * u; }
    private float cardY() { return app.bottom + 0.98f * u; }
    private float soundX(int i) { return i == 0 ? app.w - 0.52f * u : 0.52f * u; }
    private float soundY() { return app.h - app.top - 0.48f * u; }

    private int at(float x, float y) {
        for (int i = 0; i < 2; i++) if (Math.hypot(x - soundX(i), y - soundY()) < 0.5f * u) return SOUND + i;
        if (Math.abs(x - owlX()) < 0.72f * u && Math.abs(y - playY()) < 0.85f * u) return OWL;
        if (Math.abs(x - playX()) < 2.3f * u && Math.abs(y - playY()) < 0.72f * u) return PLAY;
        for (int i = 0; i < 3; i++) if (Math.abs(x - cardX(i)) < 1.05f * u && Math.abs(y - cardY()) < 0.85f * u) return TWO + i;
        if (y > edge()) for (int i = 0; i < Road.STOPS; i++) if (Math.abs(x - stopX(i)) < 0.8f * u && y > stopY(i) - 0.2f * u && y < stopY(i) + 1.4f * u && shown(stopY(i) + 0.4f * u) > 0.4f) return i;
        return -1;
    }

    void down(int id, float x, float y) {
        if (finger >= 0) return;
        finger = id; x0 = x; y0 = ly = y; moved = 0; target = at(x, y); coast = 0; aim = Float.NaN;
        if (target >= 0) app.sound.touch();
    }
    void move(int id, float x, float y) {
        if (id != finger) return;
        moved = Math.max(moved, (float) Math.hypot(x - x0, y - y0));
        if (y0 > edge() && moved > 0.15f * u) { roll -= (y - ly) / u; coast = 0.6f * coast - 0.4f * (y - ly) / u / Math.max(0.004f, app.dt); }
        ly = y;
    }
    void up(int id, float x, float y, boolean lost) {
        if (id != finger) return;
        finger = -1;
        int was = target; target = -1;
        if (lost || was < 0 || moved > 0.3f * u || at(x, y) != was) return;
        if (was == PLAY) { app.sound.tap(); app.playNext(Math.min(now, Road.STOPS - 1)); }
        else if (was == OWL) { app.sound.tap(); app.school(page); }
        else if (was == TWO) { app.sound.tap(); app.play(Road.two(Math.min(now / 6, page), app.save.owned())); }
        else if (was == TALL) { app.sound.tap(); app.play(Road.tall(Math.min(now / 6, page), app.save.owned())); }
        else if (was == DEN) { app.sound.tap(); app.go(new Den(app, page)); }
        else if (was == SOUND) app.toggle("sound");
        else if (was == MUSIC) app.toggle("music");
        else if (was <= now) { app.sound.tap(); if (was == now) app.playNext(was); else app.play(Road.stop(was)); }
        // A stop that waits sends the look back to where you stand.
        else { app.sound.no(); shake[was] = 1; aim = camera(now); }
    }
    static void habitSound(App app, Kind k) {
        if (k.habit == Kind.HOP || k.habit == Kind.UPRIGHT || k.habit == Kind.EGG) app.sound.hop(0); else if (k.habit == Kind.STICK) app.sound.stick(0); else if (k.habit == Kind.PRICK) app.sound.prick(0); else if (k.habit == Kind.WALK) app.sound.walk(0);
    }
    void look(int p) { aim = high(6 * p) - 1.9f; }
    void back() { app.device.exit(); }

    // ---- The picture ---------------------------------------------------------------------------------------------

    void frame(float dt) {
        t += dt;
        for (int i = 0; i < letter.length; i++) letter[i] += dt * 1.9f;
        for (int i = 0; i < shake.length; i++) shake[i] = Math.max(0, shake[i] - dt * 2.5f);
        if (fresh >= 0 && t > 0.9f && at < now && now < Road.STOPS) { float was = at; at = Math.min(now, at + dt * 0.95f); aim = camera(at); if ((int) (was * 4) != (int) (at * 4)) app.sound.hop(0); if (at >= now) me.feel(Face.GLAD, 1.2f); }
        if (finger < 0) {
            if (aim == aim) { roll += Math.max(-FAST * dt, Math.min(FAST * dt, (aim - roll) * Math.min(1, dt * 5))); if (Math.abs(aim - roll) < 0.01f && (fresh < 0 || at >= now)) aim = Float.NaN; }
            coast = Math.max(-FAST, Math.min(FAST, coast)); roll += coast * dt; coast *= Math.max(0, 1 - 3 * dt);
            if (roll < 0) roll += -roll * Math.min(1, dt * 12);
            if (roll > last()) roll += (last() - roll) * Math.min(1, dt * 12);
        }
        int p = place(roll);
        if (p != page) { page = p; app.change(this); }
        me.tick(dt);
        for (int i = 0; i < Road.STOPS; i++) if (rival[i] != null) { rival[i].turn = false; rival[i].mood = Face.CALM; rival[i].tick(dt); }
        d.plainLook();
        d.cast(); road(true); title(true); boards(true); d.endCast();
        // One place turns into the next while the road rolls past its name.
        int q = Math.min(p + 1, Road.PLACES - 1); float mix = q == p ? 0 : Math.max(0, Math.min(1, (roll + 4.2f - gate(q)) / 1.8f));
        if (read(p)) seen = p; else if (seen >= 0) { p = seen; mix = 0; }
        if (!read(q)) mix = 0;
        app.land(p, 0, 0.24f, 1, 1); if (mix > 0) app.land(q, 0, 0.24f, 1, mix);
        road(false);
        app.table(p, 0, 0.24f, 0.18f, 1); if (mix > 0) app.table(q, 0, 0.24f, 0.18f, mix);
        title(false);
        boards(false);
        if (fresh >= 0 && t > 0.5f && !cheered) { cheered = true; bits.burst(stopX(fresh), stopY(fresh) + 0.8f * u, u, 40, 4, false); app.sound.prize(); }
        bits.draw(d, dt, u);
    }

    private boolean read(int p) { return app.art.ready("place" + p) && app.art.ready("table" + p); }

    private void title(boolean casting) {
        float y = app.h - app.top - 1.50f * u; int n = 0;
        for (int l = 0; l < 2; l++) {
            float size = l == 0 ? 1.18f * u : 0.80f * u, wide = 0;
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
            y -= 0.86f * u;
        }
        if (casting) return;
        for (int i = 0; i < 2; i++) d.prop(i == 0 ? "sound" : "music", app.save.get(i == 0 ? "sound" : "music", 1) == 1 ? 0 : 1, soundX(i), soundY(), 0.74f * u * (target == SOUND + i ? 0.88f : 1), 0);
    }
    private static float width(char c) {
        switch (c) { case ' ': return 0.30f; case 'S': return 0.76f; case 'T': return 0.76f; case 'i': return 0.44f; case 'l': return 0.42f; case 't': return 0.58f; case 'a': return 0.74f; case 'c': return 0.68f; case 'k': return 0.80f; case 'n': return 0.78f; case 'y': return 0.74f; default: return 0.72f; }
    }

    private void road(boolean casting) {
        float low = edge() - 1.6f * u, top = app.h - app.top - 2.1f * u;
        // Paving first: golden as far as you have come.
        for (int i = 0; i < Road.STOPS - 1; i++) {
            if (stopY(i + 1) < low || stopY(i) > top) continue;
            int n = i % 6 == 5 ? 10 : 6;
            for (int j = 0; j < n; j++) {
                float f = i + (j + 0.5f) / n, y = stopY(f) + 0.06f * u, a = shown(y);
                if (a <= 0 || y < low || casting && y < edge()) continue;
                d.alpha = a;
                d.prop("pebble", f <= at ? 1 : 0, stopX(f), y, 0.36f * u, 0.5f * (float) Math.sin(i * 7 + j * 5));
            }
        }
        for (int p = Road.PLACES - 1; p >= 0; p--) {
            float y = roadY(gate(p)), a = shown(y);
            if (a <= 0 || y < low || casting && y < edge() + 0.3f * u) continue;
            d.alpha = a; d.prop("w_p" + p, 0, cx, y, 3.3f * u, 0.02f * (p % 2 == 0 ? 1 : -1));
        }
        d.plainLook();
        for (int i = Road.STOPS - 1; i >= 0; i--) {
            float y = stopY(i); if (y > low && y < top) stop(i, y, casting);
        }
        float to = Math.min(now, Road.STOPS - 1), hop = at < to ? Math.abs((float) Math.sin(at * 4 * Math.PI)) * 0.28f * u : 0;
        // Your head stands on the road just before the stop to play.
        // On a walk it steps off beside one and arrives beside the next.
        float x = stopX(at) + 1.18f * u * ((fresh == to ? 0 : beside(fresh, 1 - (at - fresh) / 0.35f)) + beside(to, 1 - (to - at) / 0.35f)), y = stopY(at) + hop, a = shown(y);
        if (a <= 0 || y < low || casting && (y < edge() || a < 0.4f)) return;
        d.alpha = a;
        if (casting) d.figure(me.kind, 0, x, y, 0.92f * u, 0); else me.draw(d, x, y, 0.92f * u, Float.NaN, 0);
        d.plainLook();
    }

    /** One stop: its number on a drum, on it who or what waits there, or a star once it is won, and beside it what there is to win. */
    private void stop(int i, float y, boolean casting) {
        Road.Stop s = Road.stop(i);
        boolean past = i < now, open = i == now;
        float a = shown(y + 0.5f * u); if (a <= 0) return;
        if (casting && (y < edge() || a < 0.4f)) return;
        float x = stopX(i) + 0.20f * u * (float) Math.sin(shake[i] * 24) * shake[i], z = u * (open ? 1.18f + 0.03f * (float) Math.sin(t * 4) : 1) * (target == i ? 0.94f : 1), top = y + 0.49f * z;
        if (!casting) d.smudge(x, y + 0.02f * u, 0.7f * z, 0.09f * u, 0.45f * a);
        d.alpha = a;
        d.figure(app.art.kind("step"), past ? 1 : open ? 0 : 2, x, y, z, 0);
        if (!casting) number(i + 1, x, y + 0.245f * z, 0.40f * z);
        if (past) {
            float q = i == fresh ? Math.max(0, Math.min(1, (t - 0.5f) * 4)) : 1, pop = q < 1 ? q * (1.6f - 0.6f * q) : 1;
            d.prop("star", 0, x, top + 0.30f * u, 0.66f * u * pop, 0.05f * (float) Math.sin(t * 1.3f + i));
        } else {
            if (!open) d.dim(0.80f);
            if (rival[i] != null) {
                float r = (s.rivals.length > 1 ? 0.74f : 0.82f) * z;
                if (s.rivals.length > 1 && !casting) { Kind o = app.art.kind(Road.HEAD_NAME[s.rivals[1]]); d.figure(o, 0, x + 0.36f * u, top + 0.16f * u, r, 0.06f); Den.eyes(d, o, x + 0.36f * u, top + 0.16f * u, r, 0.06f, t); }
                float rx = x - (s.rivals.length > 1 ? 0.18f * u : 0);
                if (casting) d.figure(rival[i].kind, 0, rx, top, r, 0); else rival[i].draw(d, rx, top, r, Float.NaN, 0);
            } else little(s, x, top, casting);
            d.plainLook(); d.alpha = a;
            float gx = x + (side(i) > 0 ? 1.06f : -1.06f) * u;
            if (!casting) d.smudge(gx, y + 0.02f * u, 0.36f * u, 0.05f * u, 0.4f * a);
            if (!casting) Den.prize(app, s, gx, y + 0.27f * u, 0.80f * u, t);
            d.figure(app.art.kind("gift"), 0, gx, y, 0.72f * u, 0);
        }
        d.plainLook();
    }

    private float beside(float stop, float near) { near = Math.max(0, Math.min(1, near)); return stop < 0 ? 0 : (side(stop) > 0 ? -1 : 1) * near * near * (3 - 2 * near); }

    private void number(int n, float x, float y, float size) { number(d, n, x, y, size); }
    static void number(Draw d, int n, float x, float y, float size) {
        String s = "" + n;
        for (int i = 0; i < s.length(); i++) d.prop("n_" + s.charAt(i), 0, x + (i - (s.length() - 1) / 2f) * size * 0.62f, y, size, 0);
    }

    /** A solo stop shows what it asks: animals under the bell, animals one on another, or a pile fast asleep. */
    private void little(Road.Stop s, float x, float y, boolean casting) {
        float z = 0.46f * u, keep = d.alpha;
        int n = s.kind == Road.BELL ? 2 : 3;
        for (int i = 0; i < n; i++) {
            Kind k = app.art.kinds[s.set[(i * 2 + (s.kind == Road.SAVE ? 1 : 0)) % s.set.length]];
            float low = 9, high = -9;
            for (float[] p : k.shape.piece) for (int q = 1; q < p.length; q += 2) { low = Math.min(low, p[q]); high = Math.max(high, p[q]); }
            float f = Math.min(1, 0.80f / (high - low)) * z; boolean asleep = s.kind == Road.SAVE;
            app.animal(k.id, x + (i % 2 == 0 ? -0.03f : 0.05f) * u, y - low * f, f, 0, Float.NaN, 0, asleep || (t * 0.9f + i) % 3.3f < 0.13f ? -1 : 0.62f, asleep ? 0.03f * (float) Math.sin(t * 1.9f + i * 2) : 0);
            y += (high - low) * f * 0.93f;
        }
        // The sleeping ones breathe out a letter now and then.
        float q = t * 0.4f % 1.4f;
        if (s.kind == Road.SAVE && q < 1 && !casting) { d.alpha = keep * Math.min(1, 5 * q) * Math.min(1, 3 * (1 - q)); d.prop("t_Z", 0, x + (0.30f + 0.12f * q) * u, y + (0.45f * q - 0.05f) * u, 0.42f * u, 0.2f * (float) Math.sin(q * 7)); d.alpha = keep; }
        if (s.kind == Road.BELL) d.figure(app.art.kind("bell"), 0, x, y + 0.56f * u, 0.50f * u, 0.12f * (float) Math.sin(t * 2.2f), false, 0, 0.92f, 1, 1);
    }

    private void boards(boolean casting) {
        if (!casting) { App.owl(app, owlX(), playY() - 0.52f * u, 1.12f * u * (target == OWL ? 0.92f : 1), app.save.coach(), 1, t); Say.card(d, "Lessons", owlX() + 0.02f * u, playY() - 0.66f * u, 0.27f * u, 3 * u, 1, Say.PAPER); }
        else d.figure(app.art.kind("owl"), 0, owlX(), playY() - 0.52f * u, 1.12f * u, 0);
        d.prop("w_play", 0, playX(), playY(), 4.15f * u * (target == PLAY ? 0.94f : 1 + 0.018f * (float) Math.sin(t * 3.4f)), 0);
        // The number of the stop it opens.
        { float x = playX() + 1.86f * u, y = playY() + 0.30f * u; d.figure(app.art.kind("step"), 0, x, y, 0.92f * u, 0.06f); if (!casting) number(Math.min(now + 1, Road.STOPS), x, y + 0.23f * u, 0.38f * u); }
        for (int i = 0; i < 3; i++) {
            float x = cardX(i), y = cardY(), z = target == TWO + i ? 0.93f : 1, s = u * z;
            d.prop("card", i, x, y, 2.14f * s, 0);
            if (casting) continue;
            float base = y - 0.26f * s;
            if (i == 0) for (int j = 0; j < 2; j++) { Kind k = app.art.kind(j == 0 ? "sun" : "tomato"); float hx = x + (j == 0 ? -0.42f : 0.42f) * s; d.figure(k, 0, hx, base, 0.66f * s, 0); Den.eyes(d, k, hx, base, 0.66f * s, 0, t + j); }
            else if (i == 1) { float up = base; for (int j = 0; j < 3; j++) up += animal(BOARD[new int[]{0, 2, 3}[j]], x + (j % 2 == 0 ? -0.04f : 0.05f) * s, up, 0.37f * s, j); }
            else { animal(BOARD[1], x - 0.45f * s, base, 0.50f * s, 1); animal(BOARD[2], x + 0.12f * s, base, 0.50f * s, 2); animal(BOARD[3], x + 0.60f * s, base, 0.42f * s, 3); }
            d.prop(i == 0 ? "w_two" : i == 1 ? "w_tall" : "w_mine", 0, x, y - 0.44f * s, 1.84f * s, 0);
        }
    }
    /** A small animal standing at y; says how tall it is. */
    private float animal(int a, float x, float y, float z, int beat) {
        Kind k = app.art.kinds[a]; float low = 9, high = -9;
        for (float[] p : k.shape.piece) for (int q = 1; q < p.length; q += 2) { low = Math.min(low, p[q]); high = Math.max(high, p[q]); }
        app.animal(a, x, y - low * z, z, 0, Float.NaN, 0, (t * 0.8f + beat * 1.3f) % 3.6f < 0.13f ? -1 : 0.62f, 0);
        return (high - low) * z * 0.95f;
    }

    String where() { return "home " + page + " won " + now + " roll " + roll; }
    public float[] spot(int i) { return new float[]{stopX(i), app.h - stopY(i) - u}; }
}
