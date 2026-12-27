package tub.game;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeSet;
import tub.gfx.Art;
import tub.sim.House;
import tub.sim.Night;
import tub.sim.Trace;
import tub.sim.Who;

/** One night: looking round in the morning, leading people through the house, and watching what they would have left. */
public final class Play {
    static final int LOOK = 0, NIGHT = 1, VERDICT = 2, SOLVED = 3;
    /** Where each bed stands in its room. */
    private static final float[] BED = new float[House.ROOMS];
    static { BED[3] = 24; BED[5] = 194; BED[6] = 0; BED[8] = 196; BED[9] = 8; BED[11] = 194; BED[12] = 8; BED[14] = 200; }

    static final class Route { Who who; final List<Integer> path = new ArrayList<Integer>(); int thing = -1; }

    final Night night;
    private final App app;
    private final Save save;
    final List<Route> routes = new ArrayList<Route>();
    final TreeSet<Integer> noticed = new TreeSet<Integer>();
    private final Map<Integer, Float> when = new HashMap<Integer, Float>();
    /** Which way each print points. */
    private final Map<Integer, Boolean> flips = new HashMap<Integer, Boolean>(), mineFlips = new HashMap<Integer, Boolean>();
    int phase, tries;
    boolean helped;
    float time, since, dark;
    private float zoom = 1, panX, panY;
    // The night being played.
    private List<Walker> walkers = new ArrayList<Walker>();
    private int going;
    private float rest;
    private TreeSet<Integer> mine = new TreeSet<Integer>();
    private final Map<Integer, Float> mineWhen = new HashMap<Integer, Float>();
    List<Integer> extra = new ArrayList<Integer>(), missing = new ArrayList<Integer>();
    String word = "";
    // Fingers.
    private int finger = -1, second = -1;
    private float downX, downY, atX, atY, s0, sx, sy, hold;
    private boolean moved, panning;
    private Route drag;
    private Who shown;
    private float shownFor, nudge, nudgeRoom = -1;
    private final List<Who> cleared = new ArrayList<Who>();
    private int hinted = -1;

    Play(App app, Night n) {
        this.app = app; night = n; save = app.save;
        n.away.clear(); directions(n.truth, flips); if (n.kind == Night.FIND) begins();
        // In the first nights everybody who is up shows what they are fond of, so that nobody has to guess.
        if (n.number <= 3 && !n.past) { boolean more = false; for (Who w : n.suspects) for (int c = 0; c < 9; c++) if (w.does(c)) more |= save.learn(false, index(w), c); if (more) app.keep(); }
    }
    private void directions(List<Night.Walk> walks, Map<Integer, Boolean> to) {
        for (Night.Walk w : walks) for (int i = 1; i < w.path.length; i++) {
            int r = w.path[i], c = r % 3, from = w.path[i - 1], next = i + 1 < w.path.length ? w.path[i + 1] : -1; boolean left;
            if (from % 3 != c) left = from % 3 > c; else if (next >= 0 && next % 3 != c) left = next % 3 < c; else left = c == 1 ? from > r : c == 2;
            for (int soot = 0; soot < 2; soot++) for (int f = 0; f < 2; f++) to.put(Trace.print(r, w.who.shoe, soot == 1, f == 1), left);
        }
    }

    // ---- Places ------------------------------------------------------------------------------------------------
    private float top, bottom, k0, left0, top0;
    private void lay() {
        float u = app.u; top = app.insetTop + 128 * u; bottom = app.h - app.insetBottom - 210 * u;
        k0 = Math.min(app.w / House.WIDE, (bottom - top) / (House.HIGH - 8)); left0 = (app.w - House.WIDE * k0) / 2; top0 = top + (bottom - top - House.HIGH * k0) / 2;
    }
    float zoom() { return zoom; }
    float k() { return k0 * zoom; }
    float px(float x) { return app.w / 2 + (left0 + x * k0 - app.w / 2 - panX) * zoom; }
    float py(float y) { float m = (top + bottom) / 2; return m + (top0 + y * k0 - m - panY) * zoom; }
    float hx(float x) { return ((x - app.w / 2) / zoom + panX + app.w / 2 - left0) / k0; }
    float hy(float y) { float m = (top + bottom) / 2; return ((y - m) / zoom + panY + m - top0) / k0; }
    private void bound() {
        zoom = Math.max(1, Math.min(2.6f, zoom)); float w = app.w * (1 - 1 / zoom) / 2, h = (bottom - top) * (1 - 1 / zoom) / 2;
        panX = Math.max(-w, Math.min(w, panX)); panY = Math.max(-h, Math.min(h, panY));
    }
    private static float traceX(int t) { int r = Trace.room(t); if (Trace.isPrint(t)) return r % 3 == 1 ? 515 : (House.LEFT[r % 3] + House.RIGHT[r % 3]) / 2; int c = Trace.what(t); return House.clueX(r, c == Trace.SMOKE ? House.LANTERN : c); }
    private static float traceY(int t) { int r = Trace.room(t); return Trace.isPrint(t) ? House.floor(r) - 6 : House.clueY(r, Trace.what(t) == Trace.SMOKE ? House.LANTERN : Trace.what(t)); }
    /** The middle of what can be seen of it. */
    private static float midY(int t) {
        if (Trace.isPrint(t)) return traceY(t); int c = Trace.what(t); float[] d = {40, -14, 38, -66, -48, -16, -42, 50, 28, 24}; return traceY(t) + d[c];
    }
    private boolean suspect(Who w) { return night.suspects.contains(w) && !cleared.contains(w); }
    private Who sleeperAt(float x, float y) {
        int r = House.at(x, y); if (r < 0) return null;
        for (Who w : people()) if (w.home == r && Math.abs(x - bedX(w)) < 105 && y > House.floor(r) - 210) return w;
        return null;
    }
    private Who[] people() { return night.past ? Who.THEN : Who.NOW; }
    private static float bedX(Who w) { return w.home == 17 ? 850 : House.LEFT[w.home % 3] + BED[w.home] + 62; }
    private Route routeOf(Who w) { for (Route r : routes) if (r.who == w) return r; return null; }
    private static int last(Route r) { return r.path.get(r.path.size() - 1); }
    /** Which rooms the missing things are in, moved on by whoever has already carried them. */
    private int thingRoom(int i, Route but) { int at = night.rooms.get(i); if (night.kind == Night.QUIET) for (Route r : routes) if (r != but && r.thing == i) at = last(r); return at; }

    /** Whether the night can be played. */
    boolean ready() {
        if (night.kind == Night.RELAY) return routes.size() == night.truth.size();
        if (night.kind == Night.QUIET) { for (int i = 0; i < night.things.size(); i++) if (thingRoom(i, null) != House.ORGAN) return false; return true; }
        for (int i = 0; i < night.things.size(); i++) { boolean ok = false; for (Route r : routes) if (r.thing == i) ok = true; if (!ok) return false; }
        return true;
    }

    // ---- What happened ----------------------------------------------------------------------------------------
    /**
     * Every night begins with what really happened, so that the morning needs no explaining. The first night shows all of it; the second a glow
     * that nobody can name, and so do the first with a ladder and with soot; all others only what was touched, from the attic down, and how the thing vanished.
     */
    boolean scene; private boolean opened; private final List<Integer> pops = new ArrayList<Integer>(); private float popIn, taken = -1;
    private boolean unknown() { return scene && night.number != 1 && walked(); }
    /** Shown with somebody walking: the first two nights, the first with the ladder and rain, and the first with soot. */
    private boolean walked() { return night.number <= 2 || night.number == 8 || night.number == 9; }
    private void begins() { scene = true; phase = NIGHT; dark = 1; mineFlips.putAll(flips); if (!walked()) pops.addAll(night.found); popIn = 0.75f; }
    private void show(float dt) {
        if (!opened) { opened = true; app.sound.play("night", 0.8f, 0, 1); if (walked()) app.sound.mood(2); }
        if (walked()) {
            if (rest <= 0 && walkers.isEmpty()) walkers.add(new Walker(night, night.truth.get(0), mine, night.things.get(0), night.rooms.get(0)));
            if ((popIn -= dt) > 0 || walkers.isEmpty()) return;
            Walker a = walkers.get(0); boolean out = !home(a); a.step(dt);
            if (out && a.stepped && !a.inLift()) { leaveWarmth(a.x, a.y - 4, 0.42f, 40); app.sound.play(a.climbs() ? "stair" : "step", 0.45f, (a.x - 540) / 700, 1); }
            if (a.leaves >= 0) appear(a.leaves);
            if (a.carries && taken < 0) vanish();
            if (a.done && time - taken > 1.0f) morning();
            return;
        }
        if ((popIn -= dt) > 0) return;
        if (!pops.isEmpty()) { appear(pops.remove(0)); popIn = pops.isEmpty() ? 0.45f : Math.min(0.30f, 1.6f / night.found.size()); }
        else if (taken < 0) { vanish(); popIn = 0.75f; } else morning();
    }
    private boolean home(Walker w) { return unknown() && w.room == w.walk.path[0]; }
    private void appear(int t) {
        if (Trace.isPrint(t)) { mine.add(t); app.sound.play("step", 0.5f, 0, 0.9f); } else { Night.apply(mine, t); int c = Trace.what(t); app.sound.play(c == Trace.SMOKE ? "puff" : House.CLUE[c], 0.7f, (traceX(t) - 540) / 700, 1); app.box.tick(0.4f); }
        mineWhen.put(t, time);
    }
    private void vanish() { taken = time; app.sound.play("pop", 0.9f, 0, 1); app.box.tick(0.6f); }
    private void morning() {
        if (!scene) return; scene = false; phase = LOOK; since = 0; rest = 0; walkers.clear(); mine.clear(); mineWhen.clear(); mineFlips.clear(); pops.clear(); taken = -1; follow = true; app.sound.mood(1);
        if (night.number == 1) { refuse = "You saw it! Who was it?"; refuseFor = 3; told = true; }
    }
    /** What somebody wants to know: who in this house does such a thing? The neighbours answer themselves. */
    private int asked = -1; private float askedFor;
    private void ask(int t) {
        asked = t; askedFor = 4.5f; shown = null; hinted = -1; if (phase == VERDICT) verdictOff();
        refuse = Trace.isPrint(t) ? "Whose feet are these?" : new String[]{"Who bumps lamps?", "Who breaks loose floors?", "Who straightens pictures?", "Who winds clocks?", "Who waters flowers?", "Who eats biscuits?", "Who wakes cats?", "Who sings with birds?", "Who lights lanterns?", "Who blows lanterns out?"}[Trace.what(t)];
        boolean yes = false, may = false; for (Who w : night.suspects) if (suspect(w) && !w.id.equals("bell")) { yes |= says(w) == YES; may |= says(w) == MAYBE; } if (!yes && may) refuse += " Somebody with a “?”.";
        refuseFor = askedFor; told = true; when.put(t, time);
    }
    private static final int NO = 0, YES = 1, MAYBE = 2;
    /** What a neighbour says to that, as far as it is known. */
    private int says(Who w) {
        if (!Trace.isPrint(asked) && w.home == Trace.room(asked)) return NO; // At home nobody touches anything on the way out.
        if (Trace.isPrint(asked)) return w.shoe == Trace.shoe(asked) ? YES : NO; int c = Trace.what(asked), i = index(w); if (c == Trace.SMOKE) return NO;
        if (save.knows(night.past, i, c)) return w.does(c) ? YES : NO;
        for (int q = 0; q < 9; q++) if (w.does(q) && !save.knows(night.past, i, q)) return MAYBE; return NO;
    }

    // ---- Fingers -----------------------------------------------------------------------------------------------
    void touch(int what, int id, float x, float y) {
        if (what == App.DOWN) {
            if (finger < 0) { finger = id; downX = atX = x; downY = atY = y; moved = false; panning = false; hold = 0; if (phase == LOOK || phase == VERDICT) pick(x, y); }
            else if (second < 0) { second = id; if (phase != NIGHT) follow = false; sx = x; sy = y; s0 = (float) Math.hypot(sx - atX, sy - atY) / zoom; if (drag != null && !moved) { routes.remove(drag); drag = null; } panning = drag == null; }
        } else if (what == App.MOVE) {
            if (id == second) { sx = x; sy = y; }
            if (id == finger) {
                float dx = x - atX, dy = y - atY; atX = x; atY = y;
                if (Math.hypot(x - downX, y - downY) > 14 * app.u) moved = true;
                if (moved && drag != null) lead(hx(x), hy(y));
                else if (moved && drag == null && zoom > 1.01f) { panX -= dx / zoom; panY -= dy / zoom; bound(); }
            }
            if (second >= 0 && finger >= 0 && drag == null) {
                float mx = (atX + sx) / 2, my = (atY + sy) / 2, wx = hx(mx), wy = hy(my); zoom = (float) Math.hypot(sx - atX, sy - atY) / Math.max(1, s0); zoom = Math.max(1, Math.min(2.6f, zoom));
                float m = (top + bottom) / 2; panX = left0 + wx * k0 - app.w / 2 - (mx - app.w / 2) / zoom; panY = top0 + wy * k0 - m - (my - m) / zoom; bound(); moved = true;
            }
        } else if (id == second) second = -1;
        else if (id == finger) {
            finger = second = -1;
            if (scene) { if (!moved) morning(); return; }
            if (phase == NIGHT) { if (!moved) quick = !quick; return; }
            if (drag != null) { drop(); if (what != App.UP) away = 0; return; }
            if (what == App.UP && !moved && (phase == LOOK || phase == VERDICT)) tap(x, y);
        }
    }
    private void pick(float x, float y) {
        away = 0;
        float a = hx(x), b = hy(y); if (y > bottom || y < top) return;
        // The end of a route that is still open can be taken up again.
        for (Route r : routes) if (r.path.size() > 1) {
            float ex = endX(r), ey = House.floor(last(r)) - 60;
            if (Math.abs(a - ex) < 70 && Math.abs(b - ey) < 95) { drag = r; again = true; shown = r.who; shownFor = 4; return; }
        }
        Who w = sleeperAt(a, b); if (w == null) return;
        shown = w; shownFor = 4;
        if (!suspect(w) || w.id.equals("bell") && !night.sleeper) { app.sound.play("snore", 0.7f, 0, 1); return; }
        // Not begun until the finger leaves the bed, so a tap only shows who it is.
        drag = new Route(); drag.who = w; drag.path.add(w.home); again = false; app.sound.play("boing", 0.7f, 0, w.shoe == Who.SMALL ? 1.35f : w.shoe == Who.BIG ? 0.8f : w.shoe == Who.HEEL ? 1.15f : 1); app.box.tick(0.4f);
    }
    private boolean again;
    private float endX(Route r) { int e = last(r); float s = 0; for (Route q : routes) { if (q == r) break; if (last(q) == e) s += 72; } return (r.thing >= 0 && night.kind == Night.FIND ? Walker.thingX(e) : (House.LEFT[e % 3] + House.RIGHT[e % 3]) / 2 - (e % 3 == 1 ? 45 : 0)) + s; }
    private void begin() {
        away = 0;
        verdictOff(); if (routes.contains(drag)) return;
        Route old = routeOf(drag.who); if (old != null) drop(old);
        routes.add(drag);
    }
    /** Takes a route away, and in a carrying night those that came after it. */
    private void drop(Route r) {
        int i = routes.indexOf(r); if (i < 0) return; routes.remove(i);
        if (night.kind == Night.QUIET && r.thing >= 0) for (int j = routes.size() - 1; j >= i; j--) if (routes.get(j).thing == r.thing) routes.remove(j);
    }
    private void lead(float x, float y) {
        int r = House.at(x, y); List<Integer> p = drag.path; int e = last(drag);
        if (r < 0 || r == e) { if (r == e) nudgeRoom = -1; return; }
        if (night.kind == Night.RELAY) { if (night.wants(r) || r == drag.who.home) { begin(); while (p.size() > 1) p.remove(1); if (r != drag.who.home || night.wants(r)) p.add(r); app.sound.play("step", 0.5f, 0, 1); app.box.tick(0.3f); } return; }
        int i = p.indexOf(r);
        if (i >= 0) { if (last(drag) != r) verdictOff(); refuse = "Going back rubs out the way."; refuseFor = 1.8f; told = false; while (p.size() > i + 1) p.remove(p.size() - 1); app.sound.play("step", 0.35f, 0, 0.9f); thing(drag); return; }
        int[] way = bridge(drag.who, e, r, p);
        if (way == null) {
            if (nudgeRoom != r) { nudgeRoom = r; nudge = 0.5f; app.sound.play("no", 0.5f, 0, 1); why(drag.who, e, r); }
            return;
        }
        nudgeRoom = -1; if (!told) refuseFor = 0; begin();
        for (int q : way) {
            thing(drag);
            if (carried(drag) >= night.arms) { if (nudgeRoom != q) { nudgeRoom = q; nudge = 0.5f; app.sound.play("no", 0.5f, 0, 1); refuse = "Too heavy! Only " + (night.arms == 2 ? "two" : "three") + " rooms each."; refuseFor = 1.8f; } return; }
            p.add(q); app.sound.play("step", 0.5f, 0, 1 + p.size() * 0.03f);
        }
        app.box.tick(0.3f); thing(drag);
    }
    private String refuse = ""; private float refuseFor; private boolean told;
    private void why(Who w, int a, int b) {
        int k = House.way(a, b); refuse = "";
        if (night.shut.contains(b)) refuse = night.kind == Night.QUIET ? "Mr. Bell sits here." : night.past ? "The dog lay here. Nobody passed." : "You sat here. Nobody passed.";
        else if (b == House.LODGE) refuse = "That is your room.";
        else if (b == House.ORGAN) refuse = "Locked.";
        else if (k == House.LADDER && !w.ladder) refuse = w.name + " can’t climb.";
        else if (k == House.LIFT && !w.lift) refuse = w.name + " is too big for the lift.";
        else if (k == House.NO && a / 3 != b / 3) refuse = "Not through the floor! Take the stairs.";
        if (!refuse.isEmpty()) refuseFor = 1.8f;
    }
    /** The rooms from a to b when the finger was quicker than the rooms: at most three, and only if there is one shortest way. */
    private int[] bridge(Who w, int a, int b, List<Integer> used) {
        if (night.can(w, a, b)) return new int[]{b};
        int[] found = null; int many = 0;
        for (int q = 0; q < House.ROOMS; q++) if (!used.contains(q) && easy(a, q) && easy(q, b) && night.can(w, a, q) && night.can(w, q, b)) { found = new int[]{q, b}; many++; }
        return many == 1 ? found : null;
    }
    /** Ladder and lift are only taken when the finger goes there. */
    private static boolean easy(int a, int b) { int k = House.way(a, b); return k == House.DOOR || k == House.STAIRS; }
    /** Through how many rooms this person has carried a thing. */
    private int carried(Route r) { if (night.kind != Night.QUIET || r.thing < 0) return 0; int i = r.path.indexOf(thingRoom(r.thing, r, true)); return i < 0 ? 0 : r.path.size() - 1 - i; }
    int carriedNow() { return drag == null || !routes.contains(drag) ? 0 : carried(drag); }
    /** The thing that is on its way: the first one that is not up yet. */
    int onItsWay() { for (int i = 0; i < night.things.size(); i++) if (thingRoom(i, null) != House.ORGAN) return i; return -1; }
    private void thing(Route r) {
        r.thing = -1;
        if (night.kind == Night.QUIET) { for (int q : r.path) for (int i = 0; i < night.things.size(); i++) if (q != House.ORGAN && thingRoom(i, r) == q) { r.thing = i; return; } return; }
        for (int i = 0; i < night.things.size(); i++) if (last(r) == night.rooms.get(i)) r.thing = i;
    }
    private void drop() {
        Route r = drag; drag = null; nudgeRoom = -1;
        if (!routes.contains(r)) { // Let go in their own room, on the thing itself.
            if (r != null && moved && night.kind == Night.FIND && night.rooms.contains(r.who.home) && House.at(hx(atX), hy(atY)) == r.who.home) { refuse = "Nobody steals from their own room."; refuseFor = 2.5f; app.sound.play("no", 0.5f, 0, 1); }
            return;
        }
        if (r.path.size() < 2) { drop(r); return; }
        thing(r);
        if (r.thing >= 0 && night.kind == Night.FIND) {
            // One route to each thing.
            for (int i = routes.size() - 1; i >= 0; i--) if (routes.get(i) != r && routes.get(i).thing == r.thing) routes.remove(i);
            app.sound.play("pop", 1, 0, 1); app.sound.play("chime", 0.5f, 0, 1); app.box.tick(0.6f);
            // Once everything has its thief, off they go: no other button to look for.
            if (ready() && moved && !wary) away = wait = night.things.size() > 1 ? 1.4f : 0.55f;
        }
        else if (night.kind == Night.FIND && moved) { refuse = "Lead " + r.who.name + " to the " + App.called(open()) + "."; refuseFor = 2.2f; wanting = 1.6f; app.sound.play("no", 0.6f, 0, 1); }
        if (night.kind == Night.RELAY) { for (int i = routes.size() - 1; i >= 0; i--) if (routes.get(i) != r && last(routes.get(i)) == last(r)) routes.remove(i); app.sound.play("chime", 0.6f, 0, 1); }
        shownFor = r.thing >= 0 || night.kind != Night.FIND ? 0 : 1;
    }
    /** On quiet nights a few things can be put out of the way, so that nobody touches them. */
    int handsLeft() { return night.hands - night.away.size(); }
    /** After a wrong guess with several thieves the night waits for the moon: more than one of them may have to change. */
    private boolean wary, quick;
    /** Says something for a while in place of the question. */
    void tell(String s) { later = s; laterIn = 2.6f; }
    private String later = ""; private float laterIn, wait = 1;
    /** How much is left of the moment before the night begins by itself, 1 to 0. */
    float soon() { return away > 0 && phase == LOOK ? away / wait : 0; }
    boolean fast() { return app.fast; }
    void hurry() { app.fast = !app.fast; }
    /** Whether the walk just shown has already explained this trace. */
    boolean done(int t) { return (phase == NIGHT || phase == SOLVED) && mine.contains(t); }
    private boolean putAway(float a, float b, float bd) {
        int best = -1;
        for (int r = 0; r < House.ROOMS; r++) for (int i = 0; i < House.clues(r); i++) { int t = Trace.clue(r, House.clue(r, i)); float d = (float) Math.hypot(a - traceX(t), b - midY(t)); if (d < bd) { bd = d; best = t; } }
        if (best < 0) return false; verdictOff();
        if (night.away.remove(best)) app.sound.play("no", 0.6f, 0, 1.3f);
        else if (handsLeft() > 0) { night.away.add(best); app.sound.play("find", 0.7f, 0, 1); } else { refuse = "Only " + night.hands + (night.hands == 1 ? " thing." : " things."); refuseFor = 1.8f; app.sound.play("no", 0.5f, 0, 1); }
        when.put(best, time); app.box.tick(0.4f); return true;
    }
    private void tap(float x, float y) {
        float a = hx(x), b = hy(y); if (y > bottom || y < top) return;
        if (night.kind == Night.QUIET && night.hands > 0 && putAway(a, b, sleeperAt(a, b) == null ? 70 : 48)) return;
        int best = -1; float bd = 62;
        for (int t : night.found) if (!noticed.contains(t)) { float dx = a - traceX(t), dy = b - midY(t), d = (float) Math.hypot(Trace.isPrint(t) ? Math.max(0, Math.abs(dx) - 70) : dx, dy); if (d < bd) { bd = d; best = t; } }
        if (best >= 0) notice(best);
        if (night.kind == Night.FIND) {
            if (best < 0) {
                bd = sleeperAt(a, b) == null ? 62 : 34;
                for (int t : night.found) if (Trace.isPrint(t)) { float d = (float) Math.hypot(Math.max(0, Math.abs(a - traceX(t)) - 70), b - midY(t)); if (d < bd) { bd = d; best = t; } }
                for (int q = 0; q < House.ROOMS; q++) for (int i = 0; i < House.clues(q); i++) { int t = Trace.clue(q, House.clue(q, i)), s = Trace.clue(q, Trace.SMOKE); if (night.found.contains(s) && House.clue(q, i) == House.LANTERN) t = s; float d = (float) Math.hypot(a - traceX(t), b - midY(t)); if (d < bd) { bd = d; best = t; } }
                if (best >= 0) app.sound.play("tap", 0.6f, 0, 1.2f);
            }
            if (best >= 0) { ask(best); return; }
        }
        if (best < 0) { ripple = 1; ripX = a; ripY = b; app.sound.play("tap", 0.35f, 0, 1); }
    }
    private float ripple, ripX, ripY, lastWarm, away; private boolean hanging;
    private void notice(int t) { noticed.add(t); when.put(t, time); app.sound.play("find", 0.8f, 0, 1 + noticed.size() * 0.06f); app.box.tick(0.5f); }

    // ---- The night ---------------------------------------------------------------------------------------------
    void start() {
        if (phase == NIGHT) return;
        if (!ready()) { refuse = night.kind == Night.QUIET ? "It is not up here yet." : night.kind == Night.RELAY ? "Nine rooms, nine people." : "Lead somebody to the " + App.called(open()) + "."; refuseFor = 2.2f; wanting = 1.6f; app.sound.play("no", 0.6f, 0, 1); app.box.tick(0.3f); return; }
        away = 0; quick = false; phase = NIGHT; since = 0; verdictClear(); walkers.clear(); going = 0; rest = 0.65f; mine.clear(); mineWhen.clear(); mineFlips.clear(); tries++; follow = true; shown = null; finger = -1; drag = null;
        List<Night.Walk> w = walks(); directions(w, mineFlips); app.sound.play("night", 0.8f, 0, 1); app.sound.mood(2);
    }
    /** The first missing thing that nobody has been led to. */
    private String open() { for (int i = 0; i < night.things.size(); i++) { boolean ok = false; for (Route r : routes) ok |= r.thing == i; if (!ok) return night.things.get(i); } return night.things.get(0); }
    private float wanting;
    /** The porter goes to the title in the middle of a night; what was drawn stays for later. */
    void leave() { away = 0; if (scene) { morning(); refuseFor = 0; } if (phase == NIGHT) { phase = LOOK; tries--; walkers.clear(); mine.clear(); mineWhen.clear(); dark = 0; } finger = second = -1; drag = null; }
    /** The routes in the order in which they would have to happen; whoever sleeps while walking comes last. */
    private List<Night.Walk> walks() {
        List<Night.Walk> o = new ArrayList<Night.Walk>(); List<Route> l = new ArrayList<Route>(routes);
        for (Route r : routes) if (r.who.id.equals("bell")) { l.remove(r); l.add(r); }
        for (Route r : l) { int[] p = new int[r.path.size()]; for (int i = 0; i < p.length; i++) p[i] = r.path.get(i); o.add(new Night.Walk(r.who, p)); }
        return o;
    }
    private Walker walker(Night.Walk w) {
        Route r = routeOf(w.who); String thing = r.thing >= 0 ? night.things.get(r.thing) : "";
        return new Walker(night, w, mine, thing, night.kind == Night.RELAY ? -1 : r.thing >= 0 ? thingRoom(r.thing, r, true) : -1);
    }
    private int thingRoom(int i, Route r, boolean before) { int at = night.rooms.get(i); if (night.kind == Night.QUIET) for (Route q : routes) { if (q == r) break; if (q.thing == i) at = last(q); } return at; }

    void frame(float dt) {
        time += dt; since += dt; ripple = Math.max(0, ripple - dt * 2.5f); nudge = Math.max(0, nudge - dt); wanting = Math.max(0, wanting - dt); refuseFor = Math.max(0, refuseFor - dt);
        askedFor = phase != LOOK ? 0 : Math.max(0, askedFor - dt);
        if (!later.isEmpty() && phase == LOOK && askedFor <= 0 && (laterIn -= dt) <= 0 && phase == LOOK && routes.isEmpty() && drag == null) { refuse = later; refuseFor = 6; told = true; later = ""; }
        if (told && drag != null && moved) { told = false; refuseFor = 0; }
        if (night.number == 2 && asked >= 0) later = "";
        if (drag != null && moved && askedFor > 0) { askedFor = 0; refuseFor = 0; }
        if (drag != null && finger >= 0) {
            float tx = hx(atX), ty = hy(atY) + 34, was = hangX; if (!hanging) { hangX = tx; hangY = ty; hangV = 0; hanging = true; } float f = Math.min(1, dt * 20); hangX += (tx - hangX) * f; hangY += (ty - hangY) * f;
            hangV += ((hangX - was) / Math.max(dt, 0.001f) - hangV) * Math.min(1, dt * 9); if (moved && time - lastWarm > 0.05f) { lastWarm = time; leaveWarmth(hx(atX), hy(atY), 0.28f, 52); }
        } else hanging = false;
        app.sound.near = Math.min(1, 0.35f + 0.5f * noticed.size() / Math.max(1, night.found.size()) + (routes.isEmpty() ? 0 : 0.35f));
        if (away > 0 && (away -= dt) <= 0 && phase == LOOK && ready()) start();
        if (finger < 0) shownFor -= dt; else hold += dt;
        if (shownFor <= 0) shown = null;
        float want = phase == NIGHT ? 1 : 0; dark += Math.max(-dt * 1.4f, Math.min(dt * 1.8f, want - dark));
        // At night the eye goes along with whoever sneaks around; afterwards it steps back.
        if (phase == NIGHT && night.kind != Night.RELAY && !walkers.isEmpty() && finger < 0 && !home(walkers.get(0))) { Walker w = walkers.get(walkers.size() - 1); see(1.5f, w.x, w.y - 90, dt * (app.fast || quick ? 5 : 3)); follow = true; }
        else if (follow && drag == null && (phase != NIGHT || night.kind == Night.RELAY)) { if (finger >= 0 && zoom < 1.02f || zoom < 1.005f) { zoom = 1; panX = panY = 0; follow = false; } else see(1, 540, House.HIGH / 2f, dt * 7); }
        if (scene) show(dt * (app.fast ? 2 : night.number > 2 && walked() ? 0.8f : 1)); else if (phase == NIGHT) play(dt * (app.fast || quick ? 2.6f : tries > 1 || night.number == 1 ? 1.35f : 1));
        if (phase == SOLVED && since > 1.0f) app.caught();
    }
    private boolean follow;
    private void see(float z, float x, float y, float f) { f = Math.min(1, f); zoom += (z - zoom) * f; panX += (left0 + x * k0 - app.w / 2 - panX) * f; panY += (top0 + y * k0 - (top + bottom) / 2 - panY) * f; bound(); }
    private void play(float dt) {
        List<Night.Walk> w = walks();
        if (rest > 0) { rest -= dt; return; }
        if (night.kind == Night.RELAY && walkers.size() < w.size()) { // Everybody at once.
            for (Night.Walk q : w) walkers.add(walker(q));
            for (Walker q : walkers) q.delay(night.rooms.indexOf(q.room));
        }
        if (walkers.size() <= going) walkers.add(walker(w.get(going)));
        boolean all = true;
        for (int i = going; i < walkers.size(); i++) {
            Walker a = walkers.get(i); a.step(dt);
            if (a.stepped && !a.inLift()) leaveWarmth(a.x, a.y - 4, a.who.shoe == Who.BARE ? 0.62f : 0.42f, 40);
            if (a.stepped && !a.inLift()) app.sound.play(a.who.shoe == Who.BARE ? "bare" : a.climbs() ? "stair" : "step", a.who.id.equals("otto") || a.who.id.equals("crumb") ? 0.6f : 0.35f, (a.x - 540) / 700, a.who.shoe == Who.SMALL ? 1.4f : a.who.shoe == Who.HEEL ? 1.2f : a.who.shoe == Who.BIG ? 0.8f : 1);
            if (a.leaves >= 0) leave(a, a.leaves);
            all &= a.done;
        }
        if (!all) return;
        going = walkers.size(); rest = 0.25f;
        if (going >= w.size()) judge();
    }
    private void leave(Walker a, int t) {
        Night.apply(mine, t); mineWhen.put(t, time); boolean real = night.found.contains(t) || pending(t);
        int c = Trace.what(t); if (!Trace.isPrint(t)) {
            app.sound.play(c == Trace.SMOKE ? "puff" : House.CLUE[c], 0.8f, (a.x - 540) / 700, 1);
            if (c != Trace.SMOKE && save.learn(night.past, index(a.who), c)) app.keep();
        }
        if (night.kind != Night.QUIET) app.sound.play(real ? "find" : "wrong", 0.5f, 0, 1 + mine.size() * 0.05f); else app.sound.play("wrong", 0.6f, 0, 1);
        by.put(t, a.who); if (!real) app.box.tick(0.8f);
    }
    /** A lantern that burns now, but was found blown out: whoever walks later may still do that. */
    private boolean pending(int t) {
        if (phase != NIGHT || Trace.isPrint(t) || Trace.what(t) != House.LANTERN || !night.found.contains(Trace.clue(Trace.room(t), Trace.SMOKE))) return false;
        for (Route r : routes) if (r.who.id.equals("bell")) { for (Walker w : walkers) if (w.who == r.who && w.done) return false; return true; }
        return false;
    }
    /** Who left what in the night just played. */
    private final Map<Integer, Who> by = new HashMap<Integer, Who>();
    private int index(Who w) { Who[] p = people(); for (int i = 0; i < p.length; i++) if (p[i] == w) return i; return 0; }
    private void judge() {
        extra.clear(); missing.clear(); since = 0;
        for (int t : mine) if (!night.found.contains(t)) extra.add(t);
        for (int t : night.found) if (!mine.contains(t)) missing.add(t);
        if (extra.isEmpty() && missing.isEmpty()) { phase = SOLVED; for (int t : night.found) if (!noticed.contains(t)) noticed.add(t); app.sound.play("solved", 1, 0, 1); app.sound.mood(3); app.solved(this); return; }
        focus = extra.isEmpty() ? missing.get(0) : extra.get(0);
        if (nearly() && extra.isEmpty()) { boolean dry = true; for (int m : mine) dry &= !Trace.isPrint(m); if (dry) for (int m : missing) if (Trace.isPrint(m) && !Trace.isPrint(focus)) focus = m; }
        phase = VERDICT; wary = night.things.size() > 1; word = nearly() ? "Yes, " + night.truth.get(0).who.name + "! " + way(focus) : extra.isEmpty() ? then(missing.get(0)) : but(extra.get(0)); app.sound.play("fail", 0.8f, 0, 1); app.sound.mood(1);
        for (int t : missing) if (!noticed.contains(t)) { noticed.add(t); when.put(t, time); }
    }
    /** The trace that the sentence is about. */
    private int focus;
    /** What is wrong with the way, by the trace that stands out. */
    private String way(int t) {
        if (night.number <= 12) for (int k : new int[]{House.LADDER, House.LIFT}) if (uses(night.truth.get(0).path, k) && !uses(walks().get(0).path, k)) return "By way of the " + (k == House.LADDER ? "ladder." : "lift.");
        boolean more = !extra.isEmpty(), wet = !more && Trace.isPrint(t); if (wet) for (int m : mine) if (Trace.isPrint(m) && Trace.soot(m) == Trace.soot(t)) wet = false;
        if (Trace.isPrint(t)) return more ? "But no prints were here." : !wet ? "But the prints are here." : Trace.soot(t) ? "By way of the cellar." : "By way of the ladder.";
        return (more ? "But not past this " : "Past this ") + new String[]{"lamp", "loose floor", "picture", "clock", "flower", "biscuit tin", "cat", "bird", "lantern", "lantern"}[Trace.what(t)] + (more ? "." : ", too.");
    }
    private static boolean uses(int[] path, int k) { for (int i = 1; i < path.length; i++) if (House.way(path[i - 1], path[i]) == k) return true; return false; }
    /** The right one, led the wrong way: that has to be said, or they would be let go. */
    private boolean nearly() { return night.kind == Night.FIND && night.truth.size() == 1 && routes.size() == 1 && routes.get(0).who == night.truth.get(0).who; }
    /** Why it cannot have been so: who would have left something that is not there. */
    private String but(int t) {
        String w = by.containsKey(t) ? by.get(t).name : "Somebody", end = night.kind == Night.QUIET ? "" : " Nobody did.";
        if (Trace.isPrint(t)) return w + " would leave " + (by.get(t).shoe == Who.BARE ? "bare" : Trace.soot(t) ? "sooty" : "wet") + " prints here. There are none.";
        return w + " would " + new String[]{"bump this lamp.", "break this loose floor.", "straighten this picture.", "wind this clock.", "water this flower.", "empty this biscuit tin.", "wake this cat.", "wake this bird.", "light this lantern.", "blow out this lantern."}[Trace.what(t)] + end;
    }
    private static String then(int t) {
        if (Trace.isPrint(t)) return "Then whose footprints are these?";
        return new String[]{"Then who bumped this lamp?", "Then who broke this floor?", "Then who straightened this picture?", "Then who wound this clock?", "Then who watered this flower?", "Then who ate the biscuits?", "Then who woke this cat?", "Then who sang with this bird?", "Then who lit this lantern?", "Then who put this lantern out?"}[Trace.what(t)];
    }
    private void verdictClear() { extra.clear(); missing.clear(); word = ""; }
    private void verdictOff() { if (phase == VERDICT) { phase = LOOK; verdictClear(); } }

    /** The help button: first something not noticed, then somebody who cannot have been it, then the way out of bed. */
    void hint() {
        away = 0; if (phase != LOOK && phase != VERDICT) return;
        if (!nearly()) for (int t : night.found) if (!noticed.contains(t)) { notice(t); if (night.kind == Night.FIND) ask(t); else hinted = t; return; }
        helped = true; app.sound.play("chime", 0.6f, 0, 0.8f); List<Who> guilty = new ArrayList<Who>(); for (Night.Walk w : night.truth) guilty.add(w.who);
        if (night.kind == Night.FIND && !nearly()) {
            int left = 0; Who out = null; for (Who w : night.suspects) if (suspect(w)) { left++; if (!guilty.contains(w) && out == null) out = w; }
            if (out != null && left > guilty.size() + 1) { cleared.add(out); Route r = routeOf(out); if (r != null) drop(r); shown = out; shownFor = 2.2f; word = ""; refuse = out.name + " was asleep."; refuseFor = 3; phase = LOOK; extra.clear(); missing.clear(); return; }
        }
        // Lays the first half of what really happened, or the next true step.
        verdictOff();
        if (night.kind == Night.QUIET && !night.away.equals(night.key)) { night.away.clear(); night.away.addAll(night.key); return; }
        if (night.kind == Night.QUIET) { quietHint(); return; }
        for (Night.Walk w : night.truth) {
            Route r = routeOf(w.who); boolean same = r != null && r.path.size() == w.path.length; if (same) for (int i = 0; i < w.path.length; i++) same &= r.path.get(i) == w.path[i];
            if (same) continue;
            int good = 0; if (r != null) { while (good < r.path.size() && good < w.path.length && r.path.get(good) == w.path[good]) good++; if (night.kind != Night.QUIET || r.path.size() != good) { int i = routes.indexOf(r); routes.remove(i); } else routes.remove(r); }
            Route q = new Route(); q.who = w.who; int n = night.kind == Night.RELAY ? w.path.length : Math.min(w.path.length, Math.max(2, good + 1)); for (int i = 0; i < n; i++) q.path.add(w.path[i]);
            routes.add(q); thing(q); if (q.thing >= 0 && night.kind == Night.FIND) for (int i = routes.size() - 1; i >= 0; i--) if (routes.get(i) != q && routes.get(i).thing == q.thing) routes.remove(i);
            return;
        }
    }

    /** The next true step of a chain; whatever was drawn from the first wrong one on is taken back. */
    private void quietHint() {
        for (int k = 0; k < night.truth.size(); k++) {
            Night.Walk w = night.truth.get(k); Route r = k < routes.size() ? routes.get(k) : null; int good = 0;
            if (r != null && r.who == w.who) while (good < r.path.size() && good < w.path.length && r.path.get(good) == w.path[good]) good++;
            if (good == w.path.length && r.path.size() == good) continue;
            while (routes.size() > k) routes.remove(routes.size() - 1);
            Route q = new Route(); q.who = w.who; int n = Math.min(w.path.length, Math.max(2, good + 1)); for (int i = 0; i < n; i++) q.path.add(w.path[i]);
            routes.add(q); thing(q); shown = null; return;
        }
    }

    // ---- Drawing -----------------------------------------------------------------------------------------------
    /** Lamps in pixels for the shader: whoever walks carries light with them. */
    private final float[] lamps = new float[12];
    private void lamps() {
        for (int i = 0; i < 12; i++) lamps[i] = i % 4 == 2 ? 1 : 0; if (dark <= 0) return;
        int n = 0;
        if (night.kind == Night.RELAY && phase == NIGHT) { lamps[0] = px(540); lamps[1] = py(1000); lamps[2] = 1100 * k(); lamps[3] = 0.55f; return; }
        for (int i = Math.max(0, walkers.size() - 2); i < walkers.size() && n < 2; i++) { Walker w = walkers.get(i); lamps[n * 4] = px(w.x); lamps[n * 4 + 1] = py(w.y - 80); lamps[n * 4 + 2] = 270 * k(); lamps[n * 4 + 3] = w.done && i < walkers.size() - 1 ? 0.5f : 1; n++; }
        if (!night.shut.isEmpty() && n < 3) { int r = night.shut.get(0); lamps[n * 4] = px(House.LEFT[r % 3] + 140); lamps[n * 4 + 1] = py(House.floor(r) - 40); lamps[n * 4 + 2] = 120 * k(); lamps[n * 4 + 3] = 0.8f; }
    }
    void draw(Art a) {
        if (night.past) a.need("past"); lay(); lamps(); float k = k(); a.begin(dark, night.past, lamps); a.plain();
        a.sky(app.w, app.h);
        if (dark > 0.02f) { a.lit = 1; a.alpha = dark; a.put("moon", app.w * 0.86f, top + 78 * app.u, 1.3f * app.u); a.warm(app.w * 0.86f, top + 78 * app.u, 130 * app.u, 0.3f * dark); a.plain(); }
        if (night.rain) rain(a);
        a.whole("house", px(0), py(0), px(House.WIDE), py(House.HIGH), 0, 0, 1, 1);
        if (night.soot) a.put("spill", px(560), py(House.floor(19) - 2), k);
        for (int r = 0; r < House.ROOMS; r++) for (int i = 0; i < House.clues(r); i++) clue(a, r, House.clue(r, i), k);
        prints(a, k);
        for (int r : night.shut) { if (night.kind == Night.QUIET) { a.put("chair", px(House.LEFT[r % 3] + 112), py(House.floor(r) - 3), k); a.put("bell_stand", px(House.LEFT[r % 3] + 118), py(House.floor(r) - 3), k); } else if (night.past) { a.put(time % 6 < 0.3f ? "dog_bark" : "dog_sit", px(House.LEFT[r % 3] + 92), py(House.floor(r) - 3), k * 0.9f); } else a.put("porter", px(House.LEFT[r % 3] + 92), py(House.floor(r) - 3), k); }
        if (night.kind != Night.FIND) attic(a, k);
        trails(a, k); things(a, k); sleepers(a, k);
        if (phase == LOOK || phase == VERDICT) { routes(a, k); }
        if (phase == NIGHT || phase == SOLVED) for (Walker w : walkers) person(a, w, k);
        if (phase == VERDICT) verdict(a, k);
        if (ripple > 0) a.warm(px(ripX), py(ripY), (150 - 70 * ripple) * k, ripple * 0.5f);
        a.flush();
    }
    private void rain(Art a) {
        a.tint = 30; a.alpha = 0.5f; float u = app.u;
        for (int i = 0; i < 70; i++) { float x = ((i * 7919) % 1000) / 1000f * app.w * 1.1f, s = 900 + (i * 131) % 500, y = ((i * 6151) % 1000) / 1000f * app.h + time * s * u; y = y % (app.h * 1.1f) - 40 * u; a.line(x, y, x - 7 * u, y + 36 * u, 2.2f * u); }
        a.plain();
    }
    /** How one clue looks now: as the morning shows it, or as the night has left it so far. */
    private void clue(Art a, int r, int c, float k) {
        int t = Trace.clue(r, c), smoke = Trace.clue(r, Trace.SMOKE); boolean live = phase == NIGHT || phase == SOLVED; TreeSet<Integer> now = live ? mine : night.found;
        boolean on = now.contains(t), out = c == House.LANTERN && now.contains(smoke); int id = out ? smoke : t; float x = px(House.clueX(r, c)), y = py(House.clueY(r, c)), kk = k;
        if (night.away.contains(t)) { a.plain(); a.alpha = 0.13f; a.put(House.CLUE[c] + "0", x, y, k); a.plain(); a.put("disc", x, py(midY(t)), k * 0.44f); a.put("basket", x, py(midY(t)), k * 0.62f); return; }
        String n = out ? "smoke" : House.CLUE[c] + (on ? 1 : 0); boolean seen = (on || out) && (live ? night.found.contains(id) : noticed.contains(id));
        Float since0 = (live ? mineWhen : when).get(id); float age = since0 == null ? 9 : time - since0;
        // Hands leave warmth: what somebody touched glows, brightly once it has been noticed.
        if (on || out) a.warm(x, py(midY(id)), (seen ? 92 : 62) * k, (phase == VERDICT ? 0.18f : seen ? 0.46f : 0.36f) * Math.min(1, age * 5) + 0.05f * (float) Math.sin(time * 3 + x));
        a.plain(); a.lit = on || out ? 1 : 0; a.mark = phase == VERDICT && (on || out) ? 0.30f : seen ? 0.62f * Math.min(1, age * 5) : on || out ? 0.42f : -0.34f; float turn = 0;
        // The one just being led would touch this, as far as their habits are known: it trembles.
        if (phase != NIGHT && phase != SOLVED && night.kind != Night.RELAY) for (Route q : routes) if ((q == drag || night.kind == Night.QUIET) && q.path.size() > 1 && q.path.lastIndexOf(r) > 0 && q.who.does(c) && save.knows(night.past, index(q.who), c)) { turn = 0.09f * (float) Math.sin(time * 26 + c); a.lit = 1; if (night.kind == Night.QUIET) { a.warm(x, py(midY(t)), 80 * k, 0.45f); a.mark = 0.5f; } }
        if (night.kind == Night.QUIET && phase != NIGHT && shown != null && shown.does(c) && save.knows(night.past, index(shown), c)) a.warm(x, py(midY(t)), 80 * k, 0.35f + 0.12f * (float) Math.sin(time * 5));
        if (on && c == 0) turn = (float) Math.sin(time * 7) * 0.30f * (age < 9 ? (float) Math.exp(-age * 0.6f) : 0.2f);
        if (on && age < 0.4f) kk *= 1 + 0.45f * (float) Math.sin(age / 0.4f * 3.14f);
        if (on && (c == 6 || c == 7) && age > 0.4f) kk *= 1 + 0.03f * (float) Math.sin(time * 6);
        a.put(n, x, y, kk, false, turn); a.plain();
        // What this theory left, but the morning did not show.
        if (live && (on || out) && !night.found.contains(id) && !pending(id) && age < 9) { a.lit = 1; a.alpha = Math.min(1, age * 5); a.put("cross", x + 34 * k, py(midY(id)) - 30 * k, k * (0.95f + 0.8f * Math.max(0, 1 - age * 4))); a.plain(); }
        if (live && !scene && (on || out) && night.found.contains(id) && age < 1.2f && night.kind == Night.FIND) { a.lit = 1; a.alpha = Math.min(1, (1.2f - age) * 3); a.put("tick", x, py(midY(id)) - (46 + 40 * age) * k, k * 1.1f); a.plain(); }
        if (hinted == id && age < 2.5f || askedFor > 0 && (asked == t || asked == smoke)) ring(a, x, py(midY(id)), k, askedFor > 0 ? time % 5 : age);
    }
    private void ring(Art a, float x, float y, float k, float age) { a.plain(); float p = (age * 1.2f) % 1; a.lit = 1; a.alpha = 1 - p; a.put("off", x, y, k * (2 + p * 5)); a.plain(); }
    private void prints(Art a, float k) {
        boolean live = phase == NIGHT || phase == SOLVED; TreeSet<Integer> now = live ? mine : night.found;
        for (int t : now) if (Trace.isPrint(t)) {
            Float s = (live ? mineWhen : when).get(t); float age = s == null ? 9 : time - s; boolean seen = live ? night.found.contains(t) : noticed.contains(t); Boolean f = (live ? mineFlips : flips).get(t); boolean flip = f != null && f;
            float x = px(traceX(t)), y = py(traceY(t)), kk = k * (Trace.room(t) % 3 == 1 ? 1.15f : 1.45f);
            if (seen) for (int i = -1; i <= 1; i++) a.warm(x + i * 58 * k, y, 46 * k, 0.24f * Math.min(1, age * 4));
            a.plain(); a.lit = 1; a.alpha = Trace.faint(t) ? 0.62f : 1; a.come = live ? Math.min(1, age * 2.4f) : 1; a.mark = seen ? 0.25f : 0;
            a.put("print_" + Who.SHOE[Trace.shoe(t)] + (Trace.soot(t) ? "_soot" : "_wet"), x, y, kk, flip, 0); a.plain();
            if (live && !seen) { a.lit = 1; a.put("cross", x + 40 * k, y - 26 * k, k * 0.8f); a.plain(); }
            if (hinted == t && age < 2.5f || askedFor > 0 && asked == t) ring(a, x, y, k, age);
        }
    }
    /** Warmth that feet and fingers left a moment ago: x, y in house units, when, how much, how wide. */
    private final java.util.ArrayDeque<float[]> warmth = new java.util.ArrayDeque<float[]>();
    private void leaveWarmth(float x, float y, float much, float wide) { warmth.add(new float[]{x, y, time, much, wide}); if (warmth.size() > 90) warmth.poll(); }
    private void trails(Art a, float k) {
        while (!warmth.isEmpty() && time - warmth.peek()[2] > 3.6f) warmth.poll();
        a.plain(); for (float[] w : warmth) { float age = (time - w[2]) / 3.6f; if (age < 1) a.warm(px(w[0]), py(w[1]), w[4] * k * (1 + 0.5f * age), w[3] * (1 - age) * (1 - age)); }
    }
    private void things(Art a, float k) {
        for (int i = 0; i < night.things.size(); i++) {
if (night.kind == Night.RELAY) { if (i == 0) tub(a, k); continue; }
            int r = thingRoom(i, null); if (scene && taken >= 0) { float p = Math.min(1, (time - taken) * 1.8f); if (p < 1) { float tx = px(Walker.thingX(r)), ty = py(Walker.thingY(r) - 40); a.warm(tx, ty, (90 + 150 * p) * k, 0.8f * (1 - p)); a.plain(); a.lit = 1; a.alpha = 1 - p; a.put("off", tx, ty, k * (1 + p * 5)); a.plain(); } continue; } if (phase == NIGHT || phase == SOLVED) { r = night.rooms.get(i); boolean gone = false; for (Walker w : walkers) if (w.thing.equals(night.things.get(i))) { if (w.carries) { gone = true; r = w.done && !scene ? last(routeOf(w.who)) : -1; } } if (gone && (r < 0 || night.kind == Night.FIND)) continue; if (!gone && night.kind == Night.QUIET) for (Walker w : walkers) if (w.thing.equals(night.things.get(i)) && w.carries && w.done) r = last(routeOf(w.who)); }
            float x = px(Walker.thingX(r)), y = py(Walker.thingY(r)); a.plain(); boolean there = phase == NIGHT || phase == SOLVED || night.kind == Night.QUIET;
            if (night.kind == Night.QUIET && r == House.ORGAN) { x = px(House.LEFT[2] + 200 + i * 60); }
            a.lit = 1;
            if (!there) { float q = 0.5f + 0.5f * (float) Math.sin(time * 4), big = 1 + 0.6f * wanting * Math.abs((float) Math.sin(wanting * 6)); boolean near = false; for (int t : night.found) near |= !Trace.isPrint(t) && Math.hypot(px(traceX(t)) - x, py(midY(t)) - y + 34 * k) < 190 * k; a.warm(x, y - 34 * k, (near ? 66 + 8 * q : 92 + 16 * q) * k * big, near ? 0.24f + 0.06f * q : 0.42f + 0.10f * q); a.ghost = 1; }
            else { a.mark = 0.3f; a.warm(x, y - 30 * k, 70 * k, 0.2f); }
            a.put("thing_" + night.things.get(i), x, y, k * 0.72f); a.plain();
            if (!there && phase != VERDICT) { a.lit = 1; a.put("what", x, y - (40 + 5 * (float) Math.sin(time * 4)) * k, k * 0.92f); a.plain(); }
        }
    }
    /** Where everything has to go on the last nights: the organ under the roof, without its bathtub. */
    private void attic(Art a, float k) {
        float x = px(House.LEFT[2] + 100), y = py(House.floor(House.ORGAN) - 3); a.plain(); a.lit = 1; a.warm(x, y - 100 * k, (170 + 10 * (float) Math.sin(time * 3)) * k * (1 + 0.4f * Math.max(0, wanting) * Math.abs((float) Math.sin(wanting * 6))), 0.36f); a.put("pipes", x, y, k * 0.82f); a.plain();
    }
    /** The way of the bathtub, room by room, and the tub itself while the night is played. */
    private void tub(Art a, float k) {
        float x = 772, y = House.floor(5); int n = night.rooms.size(); boolean live = phase == NIGHT || phase == SOLVED; float at = live ? Math.max(0, Math.min(n, walkers.isEmpty() ? 0 : walkers.get(0).clock / Walker.PASS)) : 0;
        if (!live) for (int i = 0; i < n; i++) {
            int r = night.rooms.get(i); float x1 = mid(r), y1 = House.floor(r) - 40, d = (float) Math.hypot(x1 - x, y1 - y + 40);
            for (float q = 0; q < d; q += 17) { a.plain(); a.alpha = 0.55f; a.put("dab", px(x + (x1 - x) * q / d), py(y - 40 + (y1 - y + 40) * q / d), k * 0.6f); } x = x1; y = y1 + 40;
            boolean taken = false; for (Route o : routes) taken |= last(o) == r;
            if (!taken) { a.plain(); a.warm(px(x1), py(y1), 78 * k, 0.45f + 0.15f * (float) Math.sin(time * 4 - i * 0.7f)); a.put("what", px(x1), py(y1), k); }
        }
        x = 772; y = House.floor(5); int i = (int) at; float f = at - i; f = f * f * (3 - 2 * f);
        if (i > 0) { int r = night.rooms.get(Math.min(n, i) - 1); x = mid(r); y = House.floor(r); } if (i < n) { int r = night.rooms.get(i); x += (mid(r) - x) * f; y += (House.floor(r) - y) * f - 26 * (float) Math.sin(f * 3.14f); }
        a.plain(); a.lit = 1; a.mark = 0.4f; a.warm(px(x), py(y - 40), 130 * k, 0.4f); a.put("thing_bathtub", px(x), py(y - 4), k * 0.86f); a.plain();
    }
    private void sleepers(Art a, float k) {
        if (night.past && night.shut.isEmpty()) a.put(time % 5 < 0.25f || time % 5 > 0.4f && time % 5 < 0.65f ? "dog_bark" : "dog_sit", px(845), py(House.floor(14) - 3), k * 0.8f);
        for (Who w : people()) {
            Route r = routeOf(w); boolean up = r != null || drag != null && drag.who == w && moved; up |= scene && !unknown() && started(w); if (up && (phase != NIGHT && phase != SOLVED || started(w))) continue;
            if (night.kind == Night.QUIET && w.id.equals("bell") && !night.shut.isEmpty()) continue;
            boolean s = !unknown() && suspect(w) && (night.sleeper || !w.id.equals("bell")); float x = px(House.LEFT[w.home % 3] + BED[w.home]), y = py(House.floor(w.home)); a.plain(); a.lit = 1; a.mark = s ? warmer(w) : -0.20f; float bump = startled(w);
            // By day whoever was up at night is wide awake and busy, each at their own pace. At night everybody lies down.
            boolean up2 = s && !w.id.equals("bell") && phase != NIGHT && phase != SOLVED;
            if (up2) { float fx = px(w.home == 17 ? 850 : bedX(w)); if (askedFor > 0 && says(w) == YES) { a.warm(fx, py(House.floor(w.home) - 80), 190 * k, 0.55f + 0.12f * (float) Math.sin(time * 9)); a.plain(); a.lit = 1; a.mark = 0.35f; } a.warm(fx, py(House.floor(w.home) - 70), 105 * k, 0.12f); a.put(w.look + "_bop" + bop(w), fx, py(Walker.foot(w.home)), k, w.home % 3 == 2 && (int) (time / 7 + w.home) % 2 == 0, (w.shoe == Who.LONG || w.id.equals("ruler") ? 0.07f : 0.025f) * (float) Math.sin(time * PACE[index(w) % PACE.length] * 0.8f + index(w))); }
            else if (w.home == 17) a.put(w.look + (bump > 0 ? "_ouch" : phase != NIGHT && s ? "_stand" : "_doze"), px(850), py(Walker.foot(17)) - 26 * bump * k, k); else a.put(w.look + (bump > 0 || s && phase != NIGHT ? "_bedup" : "_bed"), x, y - 30 * bump * k, k);
            if (!s && phase != NIGHT) { float z = (time * 0.5f + w.home * 0.37f) % 1; a.alpha = Math.min(1, 3 * z) * (1 - z); a.put("zzz", (w.home == 17 ? px(905) : x + 62 * k) + 12 * z * k, y - ((w.home == 17 ? 180 : 95) + 40 * z) * k, k * (0.5f + 0.35f * z)); }
            a.plain(); if (up2) fond(a, w, px(w.home == 17 ? 850 : bedX(w)), k);
        }
    }
    /** Some neighbours are cooler than others; in the small rooms they get a little more warmth. */
    private static float warmer(Who w) { return w.id.equals("ruler") || w.id.equals("pickle") ? 0.26f : w.id.equals("finn") || w.id.equals("stork") ? 0.16f : 0; }
    /** Whoever sleeps close by jumps when a lamp is bumped or a board breaks: how high, 0 to 1. */
    private float startled(Who w) {
        if (phase != NIGHT) return 0; float o = 0;
        for (Map.Entry<Integer, Float> e : mineWhen.entrySet()) { int c = Trace.what(e.getKey()), f = Trace.room(e.getKey()) / 3 - w.home / 3; if (Trace.isPrint(e.getKey()) || c == Trace.SMOKE || c > 1 && Trace.room(e.getKey()) != w.home || f > 0 || f < -1) continue; float g = time - e.getValue() - 0.08f * (w.home % 3); if (g > 0 && g < 0.9f) o = Math.max(o, Math.max(0.01f, (float) Math.abs(Math.sin(g * 7)) * (1 - g / 0.9f))); }
        return o;
    }
    /** What they are fond of comes to their mind, one thing after the other, as far as it is known. */
    private void fond(Art a, Who w, float x, float k) {
        if (phase != LOOK && phase != VERDICT || drag != null && drag.who == w) return; int n = 0, i = index(w); for (int c = 0; c < 9; c++) if (w.does(c)) n++; if (n == 0) return;
        float beat = time * 0.62f + i * 0.37f; int turn = (int) beat % n, c = 0; float q = beat % 1, pop = Math.min(1, Math.min(q, 1 - q) * 9); for (int m = 0; ; c++) if (w.does(c) && m++ == turn) break;
        // Asked about a trace: whoever does that thinks of it, whoever might, wonders, everybody else keeps quiet.
        int say = askedFor > 0 ? says(w) : -1; if (say == NO) return; if (say >= 0) { pop = 1.25f * Math.min(1, Math.min(askedFor, 4.5f - askedFor) * 8); c = Trace.isPrint(asked) ? -1 : Trace.what(asked); }
        // Never in front of anything that was touched or taken.
        float side = w.home % 3 == 0 ? 1 : -1, hx = w.home == 17 ? 850 : bedX(w), hy = House.floor(w.home) - 138; if (!room(w, hx + side * 82) || !free(hx + side * 82, hy)) { side = -side; if (!room(w, hx + side * 82) || !free(hx + side * 82, hy)) { if (say != YES) return; side = 0; hy -= 95; } }
        float bx = x + side * 82 * k, by = py(hy), s = 74 * k * pop; if (s < 1) return;
        a.plain(); a.lit = 1; a.tint = 46; a.put("dab", x + side * 36 * k, by + 40 * k, 0.7f * k * pop); a.put("disc", bx, by, 0.90f * k * pop); a.plain(); a.lit = 1; a.ghost = 1;
        if (c < 0) a.fit("foot_" + Who.SHOE[w.shoe] + "_wet", bx, by, s, s * 0.62f); else if (say != MAYBE && save.knows(night.past, i, c)) a.fit(c == House.LANTERN ? "lit" : House.CLUE[c] + "1", bx, by, s, s); else a.put("what", bx, by, 1.1f * k * pop); a.plain();
    }
    private static boolean room(Who w, float x) { int c = w.home % 3; return x - 40 > House.LEFT[c] && x + 40 < House.RIGHT[c]; }
    private boolean free(float x, float y) {
        for (int t : night.found) if (Math.hypot(traceX(t) - x, midY(t) - y) < 105) return false;
        for (int r : night.rooms) if (Math.hypot(Walker.thingX(r) - x, House.floor(r) - 50 - y) < 105) return false; return true;
    }
    private static final float[] PACE = {5.2f, 1, 4.4f, 3.4f, 6.4f, 4.0f, 8.0f, 3.0f, 5.6f};
    /** Which of the four beats somebody's little dance is at. */
    private int bop(Who w) { int i = index(w); return (int) (time * PACE[i % PACE.length] + i * 1.3f) & 3; }
    private boolean started(Who w) { for (Walker q : walkers) if (q.who == w) return true; return false; }
    private void person(Art a, Walker w, float k) {
        float x = px(w.x), y = py(w.y); a.plain(); a.lit = 1;
        if (unknown()) { // Somebody warm; who, the player has to find out.
            if (home(w)) return; float beat = 1 + 0.06f * (float) Math.sin(time * 11); a.warm(x, y - 70 * k, 150 * k * beat, 0.75f); a.warm(x, y - 80 * k, 80 * k * beat, 0.6f); a.plain(); a.lit = 1; a.put("what", x, y - (84 + 6 * Math.abs((float) Math.sin(time * 9))) * k, 1.9f * k); a.plain(); return;
        }
        if (w.inLift()) { a.warm(x, y - 70 * k, 70 * k, 0.7f); a.plain(); return; }
        a.warm(x, y - 80 * k, 120 * k, 0.14f);
        a.mark = warmer(w.who); a.put(w.who.look + "_" + w.pose(), x, y, k, w.left, 0); a.mark = 0;
        if (w.carries && !w.thing.isEmpty() && !(w.done && night.kind == Night.QUIET)) { a.mark = 0.25f; a.put("thing_" + w.thing, x + (w.left ? -34 : 34) * k, y - ((w.who.shoe == Who.SMALL ? 14 : 50) + 5 * Math.abs((float) Math.sin(time * 9))) * k, k * (w.who.shoe == Who.SMALL ? 0.5f : 0.62f)); a.plain(); }
    }
    /** The way a finger drew, as wet yellow dabs from the bed to the walker. */
    private void routes(Art a, float k) {
        // Ladder and lift light up for whoever can use them.
        Who by = drag != null && finger >= 0 ? drag.who : shown;
        if (by != null && awake(by) && night.kind != Night.RELAY) for (int s = 0; s < 2; s++) if (s == 0 ? by.ladder : by.lift) {
            float x = s == 0 ? 33 : 1037, y0 = House.floor(s == 0 ? 3 : 5) - 62, y1 = House.floor(s == 0 ? 12 : 20) - 20; int n = 0;
            for (float y = y0; y < y1; y += 30) { float p = 0.5f + 0.5f * (float) Math.sin(n * 0.5f - time * 5); if (n++ % 3 == 0) a.warm(px(x), py(y), 62 * k, 0.16f); a.plain(); a.lit = 1; a.alpha = 0.35f + 0.45f * p; a.put("dab", px(x), py(y), k * (0.45f + 0.15f * p)); }
            a.plain();
        }
        for (Route r : routes) {
            float x = bedX(r.who), y = House.floor(r.who.home) - 62; boolean faded = phase == VERDICT; int n = 0;
            if (night.kind != Night.RELAY) for (int i = 1; i < r.path.size(); i++) {
                int p = r.path.get(i - 1), q = r.path.get(i); float ty = House.floor(q) - 62, tx = i == r.path.size() - 1 ? endX(r) : mid(q);
                float[] xs, ys; int w = House.way(p, q); float py0 = House.floor(p) - 62;
                if (w == House.STAIRS) { float up = p > q ? 514 : 640, dn = p > q ? 640 : 514; xs = new float[]{x, up, dn, tx}; ys = new float[]{py0, py0, ty, ty}; }
                else if (w == House.LADDER) { xs = new float[]{x, 33, 33, tx}; ys = new float[]{py0, py0, ty, ty}; }
                else if (w == House.LIFT) { xs = new float[]{x, 1037, 1037, tx}; ys = new float[]{py0, py0, ty, ty}; }
                else { xs = new float[]{x, tx}; ys = new float[]{py0, ty}; }
                for (int j = 1; j < xs.length; j++) { float d = (float) Math.hypot(xs[j] - xs[j - 1], ys[j] - ys[j - 1]); for (float s = 0; s < d; s += 19) { float f = s / d; a.plain(); a.lit = 1; a.alpha = faded ? 0.4f : 1; float z = 0.52f + 0.20f * (float) Math.max(0, Math.sin(n++ * 0.42f - time * 9)); a.put("dab", px(xs[j - 1] + (xs[j] - xs[j - 1]) * f), py(ys[j - 1] + (ys[j] - ys[j - 1]) * f), k * z); } }
                x = tx;
            }
            a.plain(); a.lit = 1; int e = last(r); boolean held = r == drag; a.mark = warmer(r.who); float ex = r.path.size() > 1 ? endX(r) : bedX(r.who);
            if (r.thing < 0 && !held && night.kind != Night.RELAY) ring(a, px(ex), py(House.floor(e) - 60), k * 0.8f, time % 5);
            a.lit = 1;
            if (held && finger >= 0) { // Hanging from the finger, kicking.
                float hx = px(hangX), hy = py(hangY); a.warm(hx, hy - 90 * k, 130 * k, 0.2f); a.put(r.who.look + "_drag" + ((int) (time * 11) & 1), hx, hy, k * 1.08f, hangV < -40, Math.max(-0.5f, Math.min(0.5f, hangV * 0.0006f)));
            } else a.put(r.who.look + (r.thing >= 0 && night.kind == Night.FIND ? "_give" : "_bop" + bop(r.who)), px(ex - (r.thing >= 0 && night.kind == Night.FIND ? 40 : 0)), py(Walker.foot(e)), k);
            a.plain(); if (nudge > 0 && held && nudgeRoom >= 0) { int q = (int) nudgeRoom; a.lit = 1; a.alpha = Math.min(1, nudge * 4); a.put("cross", px(mid(q)), py(House.floor(q) - 110), k * 1.5f); a.plain(); }
        }
        // Somebody just picked up, not yet out of their room.
        if (drag != null && !routes.contains(drag) && moved && finger >= 0) { a.plain(); a.lit = 1; a.put(drag.who.look + "_drag" + ((int) (time * 11) & 1), px(hangX), py(hangY), k * 1.08f); a.plain(); }
    }
    /** Where the one being carried hangs, trailing a little behind the finger, and how fast they swing. */
    private float hangX, hangY, hangV;
    private static float mid(int q) { return q % 3 == 1 ? 490 : (House.LEFT[q % 3] + House.RIGHT[q % 3]) / 2; }
    private void verdict(Art a, float k) {
        // The one thing the sentence is about stands out; the others only carry their small mark.
        float p = 0.5f + 0.5f * (float) Math.sin(time * 4); int first = focus;
        for (int t : extra) {
            boolean me = t == first; float x = px(traceX(t)), y = py(midY(t)); a.plain(); if (me) { a.warm(x, y, 105 * k, 0.30f); a.lit = 1; a.tint = Art.INK; a.ring(x, y, (56 + 4 * p) * k, 5 * k); a.plain(); }
            if (!Trace.isPrint(t)) { a.lit = 1; a.mark = me ? 0.35f : 0; a.alpha = me ? 1 : 0.6f; a.put(Trace.what(t) == Trace.SMOKE ? "smoke" : House.CLUE[Trace.what(t)] + "1", x, py(traceY(t)), k); a.plain(); }
            a.lit = 1; a.put("cross", x + (me ? 46 : 26) * k, y + (me ? 40 : 24) * k, k * (me ? 1.35f : 0.9f)); a.plain();
        }
        for (int t : missing) {
            boolean me = t == first; float x = px(traceX(t)), y = py(midY(t)); a.plain(); a.lit = 1; a.tint = me ? Art.INK : 70; float wide = Trace.isPrint(t) ? 1.25f : 1; a.ring(x, y, (50 + (me ? 5 * p : 0)) * wide * k, (me ? 5 : 3) * k); a.plain();
            a.lit = 1; a.put("what", x + 44 * wide * k, y - 40 * k, k * (me ? 1.15f : 0.8f)); a.plain();
        }
        a.plain();
    }

    // ---- What the screen around it asks ------------------------------------------------------------------------
    Who shown() { return phase == NIGHT ? null : shown; }
    String refusing() { return refuseFor > 0 ? refuse : ""; }
    boolean awake(Who w) { return suspect(w) && (night.sleeper || !w.id.equals("bell")); }
    int who(Who w) { return index(w); }
    /** For the pointing hand of the first nights: {from x, y, to x, y} in pixels, or null. */
    float[] point() {
        if (phase != LOOK || finger >= 0) return null;
        if (night.number > 1) for (int t : night.found) if (!noticed.contains(t)) { float x = px(traceX(t)), y = py(midY(t)); return new float[]{x, y, x, y}; }
        if (!routes.isEmpty()) return null;
        Night.Walk w = night.truth.get(0); int r = night.rooms.get(0); return new float[]{px(bedX(w.who)), py(House.floor(w.who.home) - 55), px(Walker.thingX(r)), py(House.floor(r) - 50)};
    }
    void outside() { finger = second = -1; if (drag != null) drop(); away = 0; }
    // For checks: the middle of a room and of a bed, in pixels.
    public float[] roomAt(int r) { return new float[]{px(mid(r)), py(House.floor(r) - 100)}; }
    public float[] bedAt(Who w) { return new float[]{px(bedX(w)), py(House.floor(w.home) - 50)}; }
    public float[] clueAt(int t) { return new float[]{px(traceX(t)), py(midY(t))}; }
    /** For checks: whether somebody could have been the one tonight. */
    public boolean up(Who w) { return awake(w); }
    public int phase() { return phase; }
    public Night night() { return night; }
}
