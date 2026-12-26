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
    private float speed = 1, rest;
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
        n.away.clear(); directions(n.truth, flips);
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
        for (Who w : people()) if (w.home == r && Math.abs(x - bedX(w)) < 105 && y > House.floor(r) - (r == 17 ? 210 : 130)) return w;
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

    // ---- Fingers -----------------------------------------------------------------------------------------------
    void touch(int what, int id, float x, float y) {
        if (what == App.DOWN) {
            if (finger < 0) { finger = id; downX = atX = x; downY = atY = y; moved = false; panning = false; hold = 0; if (phase == LOOK || phase == VERDICT) pick(x, y); }
            else if (second < 0) { second = id; sx = x; sy = y; s0 = (float) Math.hypot(sx - atX, sy - atY) / zoom; if (drag != null && !moved) { routes.remove(drag); drag = null; } panning = drag == null; }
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
            if (phase == NIGHT) { speed = speed > 1.5f ? 1 : 3; return; }
            if (drag != null) { drop(); return; }
            if (what == App.UP && !moved && (phase == LOOK || phase == VERDICT)) tap(x, y);
        }
    }
    private void pick(float x, float y) {
        float a = hx(x), b = hy(y); if (y > bottom || y < top) return;
        // The end of a route that is still open can be taken up again.
        for (Route r : routes) if (r.path.size() > 1) {
            float ex = endX(r), ey = House.floor(last(r)) - 60;
            if (Math.abs(a - ex) < 70 && Math.abs(b - ey) < 95) { drag = r; again = true; shown = r.who; shownFor = 4; return; }
        }
        Who w = sleeperAt(a, b); if (w == null) return;
        shown = w; shownFor = 4;
        if (!suspect(w) || w.id.equals("bell") && !night.sleeper) { app.sound.play("snore", 0.7f, 0, 1); return; }
        Route r = routeOf(w);
        if (r != null && r.path.size() > 1) return;
        // Not begun until the finger leaves the bed, so a tap only shows who it is.
        drag = new Route(); drag.who = w; drag.path.add(w.home); again = false; app.sound.play("up", 0.6f, 0, 1);
    }
    private boolean again;
    private float endX(Route r) { int e = last(r); float s = 0; for (Route q : routes) { if (q == r) break; if (last(q) == e) s += 72; } return (r.thing >= 0 && night.kind == Night.FIND ? Walker.thingX(e) : (House.LEFT[e % 3] + House.RIGHT[e % 3]) / 2 - (e % 3 == 1 ? 45 : 0)) + s; }
    private void begin() {
        if (routes.contains(drag)) return;
        verdictOff(); Route old = routeOf(drag.who); if (old != null) drop(old);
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
        if (i >= 0) { while (p.size() > i + 1) p.remove(p.size() - 1); app.sound.play("step", 0.35f, 0, 0.9f); thing(drag); return; }
        int[] way = bridge(drag.who, e, r, p);
        if (way == null) {
            if (nudgeRoom != r) { nudgeRoom = r; nudge = 0.5f; app.sound.play("no", 0.5f, 0, 1); why(drag.who, e, r); }
            return;
        }
        nudgeRoom = -1; begin();
        for (int q : way) {
            thing(drag);
            if (carried(drag) >= night.arms) { if (nudgeRoom != q) { nudgeRoom = q; nudge = 0.5f; app.sound.play("no", 0.5f, 0, 1); refuse = "Too heavy! Only " + (night.arms == 2 ? "two" : "three") + " rooms each."; refuseFor = 1.8f; } return; }
            p.add(q); app.sound.play("step", 0.5f, 0, 1 + p.size() * 0.03f);
        }
        app.box.tick(0.3f); thing(drag);
    }
    private String refuse = ""; private float refuseFor;
    private void why(Who w, int a, int b) {
        int k = House.way(a, b); refuse = "";
        if (night.shut.contains(b)) refuse = night.kind == Night.QUIET ? "Mr. Bell sits here." : night.past ? "The dog lay here. Nobody passed." : "I sat here. Nobody passed.";
        else if (b == House.LODGE) refuse = "That is my room.";
        else if (b == House.ORGAN) refuse = "Locked.";
        else if (k == House.LADDER && !w.ladder) refuse = w.name + " can’t climb.";
        else if (k == House.LIFT && !w.lift) refuse = w.name + " is too big for the lift.";
        if (!refuse.isEmpty()) refuseFor = 1.8f;
    }
    /** The rooms from a to b when the finger was quicker than the rooms: at most three, and only if there is one shortest way. */
    private int[] bridge(Who w, int a, int b, List<Integer> used) {
        if (night.can(w, a, b)) return new int[]{b};
        int[] found = null; int many = 0;
        for (int q = 0; q < House.ROOMS; q++) if (!used.contains(q) && night.can(w, a, q) && night.can(w, q, b)) { found = new int[]{q, b}; many++; }
        return many == 1 ? found : null;
    }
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
        if (!routes.contains(r)) return;
        if (r.path.size() < 2) { drop(r); return; }
        thing(r);
        if (r.thing >= 0 && night.kind == Night.FIND) {
            // One route to each thing.
            for (int i = routes.size() - 1; i >= 0; i--) if (routes.get(i) != r && routes.get(i).thing == r.thing) routes.remove(i);
            app.sound.play("chime", 0.6f, 0, 1); app.box.tick(0.6f);
        }
        if (night.kind == Night.RELAY) { for (int i = routes.size() - 1; i >= 0; i--) if (routes.get(i) != r && last(routes.get(i)) == last(r)) routes.remove(i); app.sound.play("chime", 0.6f, 0, 1); }
        shownFor = r.thing >= 0 || night.kind != Night.FIND ? 0 : 1;
    }
    /** On quiet nights a few things can be put out of the way, so that nobody touches them. */
    int handsLeft() { return night.hands - night.away.size(); }
    private boolean putAway(float a, float b) {
        int best = -1; float bd = 70;
        for (int r = 0; r < House.ROOMS; r++) for (int i = 0; i < House.clues(r); i++) { int t = Trace.clue(r, House.clue(r, i)); float d = (float) Math.hypot(a - traceX(t), b - midY(t)); if (d < bd) { bd = d; best = t; } }
        if (best < 0) return false; verdictOff();
        if (night.away.remove(best)) app.sound.play("no", 0.6f, 0, 1.3f);
        else if (handsLeft() > 0) { night.away.add(best); app.sound.play("find", 0.7f, 0, 1); } else { refuse = "Only " + night.hands + (night.hands == 1 ? " thing." : " things."); refuseFor = 1.8f; app.sound.play("no", 0.5f, 0, 1); }
        when.put(best, time); app.box.tick(0.4f); return true;
    }
    private void tap(float x, float y) {
        float a = hx(x), b = hy(y); if (y > bottom || y < top) return;
        if (night.kind == Night.QUIET && night.hands > 0 && sleeperAt(a, b) == null && putAway(a, b)) return;
        int best = -1; float bd = 62;
        for (int t : night.found) if (!noticed.contains(t)) { float dx = a - traceX(t), dy = b - midY(t), d = (float) Math.hypot(Trace.isPrint(t) ? Math.max(0, Math.abs(dx) - 70) : dx, dy); if (d < bd) { bd = d; best = t; } }
        if (best >= 0) notice(best);
        else { ripple = 1; ripX = a; ripY = b; app.sound.play("tap", 0.35f, 0, 1); }
    }
    private float ripple, ripX, ripY;
    private void notice(int t) { noticed.add(t); when.put(t, time); app.sound.play("find", 0.8f, 0, 1 + noticed.size() * 0.06f); app.box.tick(0.5f); }

    // ---- The night ---------------------------------------------------------------------------------------------
    void start() {
        if (phase == NIGHT) return;
        if (!ready()) { refuse = night.kind == Night.QUIET ? "It is not up here yet." : night.kind == Night.RELAY ? "Nine rooms, nine people." : "Lead somebody to the " + App.called(open()) + "."; refuseFor = 2.2f; wanting = 1.6f; app.sound.play("no", 0.6f, 0, 1); app.box.tick(0.3f); return; }
        phase = NIGHT; since = 0; verdictClear(); walkers.clear(); going = 0; speed = 1; rest = 0.5f; mine.clear(); mineWhen.clear(); mineFlips.clear(); tries++; zoom = 1; panX = panY = 0; shown = null; finger = -1; drag = null;
        List<Night.Walk> w = walks(); directions(w, mineFlips); app.sound.play("night", 0.8f, 0, 1); app.sound.mood(2);
    }
    /** The first missing thing that nobody has been led to. */
    private String open() { for (int i = 0; i < night.things.size(); i++) { boolean ok = false; for (Route r : routes) ok |= r.thing == i; if (!ok) return night.things.get(i); } return night.things.get(0); }
    private float wanting;
    /** The porter goes to the title in the middle of a night; what was drawn stays for later. */
    void leave() { if (phase == NIGHT) { phase = LOOK; tries--; walkers.clear(); mine.clear(); mineWhen.clear(); dark = 0; } finger = second = -1; drag = null; }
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
        if (finger < 0) shownFor -= dt; else hold += dt;
        if (shownFor <= 0) shown = null;
        float want = phase == NIGHT ? 1 : 0; dark += Math.max(-dt * 1.4f, Math.min(dt * 1.8f, want - dark));
        if (phase == NIGHT) play(dt * speed);
        if (phase == SOLVED && since > 1.5f) app.caught();
    }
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
            if (a.stepped && !a.inLift()) app.sound.play(a.who.shoe == Who.BARE ? "bare" : a.climbs() ? "stair" : "step", a.who.id.equals("otto") || a.who.id.equals("crumb") ? 0.6f : 0.35f, (a.x - 540) / 700, a.who.shoe == Who.SMALL ? 1.4f : a.who.shoe == Who.HEEL ? 1.2f : a.who.shoe == Who.BIG ? 0.8f : 1);
            if (a.leaves >= 0) leave(a, a.leaves);
            all &= a.done;
        }
        if (!all) return;
        going = walkers.size(); rest = 0.45f;
        if (going >= w.size()) judge();
    }
    private void leave(Walker a, int t) {
        Night.apply(mine, t); mineWhen.put(t, time); boolean real = night.found.contains(t);
        int c = Trace.what(t); if (!Trace.isPrint(t)) {
            app.sound.play(c == Trace.SMOKE ? "puff" : House.CLUE[c], 0.8f, (a.x - 540) / 700, 1);
            if (c != Trace.SMOKE && save.learn(night.past, index(a.who), c)) app.keep();
        }
        if (night.kind != Night.QUIET) app.sound.play(real ? "find" : "wrong", 0.5f, 0, 1 + mine.size() * 0.05f); else app.sound.play("wrong", 0.6f, 0, 1);
        by.put(t, a.who); if (!real) app.box.tick(0.8f);
    }
    /** Who left what in the night just played. */
    private final Map<Integer, Who> by = new HashMap<Integer, Who>();
    private int index(Who w) { Who[] p = people(); for (int i = 0; i < p.length; i++) if (p[i] == w) return i; return 0; }
    private void judge() {
        extra.clear(); missing.clear(); since = 0;
        for (int t : mine) if (!night.found.contains(t)) extra.add(t);
        for (int t : night.found) if (!mine.contains(t)) missing.add(t);
        if (extra.isEmpty() && missing.isEmpty()) { phase = SOLVED; for (int t : night.found) if (!noticed.contains(t)) noticed.add(t); app.sound.play("solved", 1, 0, 1); app.sound.mood(3); app.solved(this); return; }
        phase = VERDICT; word = extra.isEmpty() ? then(missing.get(0)) : but(extra.get(0)); app.sound.play("fail", 0.8f, 0, 1); app.sound.mood(1);
        for (int t : missing) if (!noticed.contains(t)) { noticed.add(t); when.put(t, time); }
    }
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
        if (phase != LOOK && phase != VERDICT) return;
        for (int t : night.found) if (!noticed.contains(t)) { notice(t); hinted = t; return; }
        helped = true; app.sound.play("chime", 0.6f, 0, 0.8f); List<Who> guilty = new ArrayList<Who>(); for (Night.Walk w : night.truth) guilty.add(w.who);
        if (night.kind == Night.FIND) {
            int left = 0; Who out = null; for (Who w : night.suspects) if (suspect(w)) { left++; if (!guilty.contains(w) && out == null) out = w; }
            if (out != null && left > guilty.size() + 1) { cleared.add(out); Route r = routeOf(out); if (r != null) drop(r); shown = out; shownFor = 2.2f; word = out.name + " was asleep."; phase = LOOK; extra.clear(); missing.clear(); return; }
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
        a.tint = night.past ? 0xe8eef2 : 0xffffff; float sky = app.h / app.w * 0.4f; a.whole("sky", 0, 0, app.w, app.h, 0, 0, 1, Math.min(1, sky)); a.tint = 0xffffff;
        if (dark > 0.02f) { a.lit = 1; a.alpha = dark; a.put("moon", app.w * 0.86f, top + 78 * app.u, 1.3f * app.u); a.plain(); }
        if (night.rain) rain(a);
        a.whole("house", px(0), py(0), px(House.WIDE), py(House.HIGH), 0, 0, 1, 1);
        if (night.soot) a.put("spill", px(560), py(House.floor(19) - 2), k);
        for (int r = 0; r < House.ROOMS; r++) for (int i = 0; i < House.clues(r); i++) clue(a, r, House.clue(r, i), k);
        prints(a, k);
        for (int r : night.shut) { if (night.kind == Night.QUIET) { a.put("chair", px(House.LEFT[r % 3] + 112), py(House.floor(r) - 3), k); a.put("bell_stand", px(House.LEFT[r % 3] + 118), py(House.floor(r) - 3), k); } else if (night.past) { a.put(time % 6 < 0.3f ? "dog_bark" : "dog_sit", px(House.LEFT[r % 3] + 92), py(House.floor(r) - 3), k * 0.9f); } else a.put("porter", px(House.LEFT[r % 3] + 92), py(House.floor(r) - 3), k); }
        if (night.kind != Night.FIND) attic(a, k);
        things(a, k); sleepers(a, k);
        if (phase == LOOK || phase == VERDICT) { routes(a, k); }
        if (phase == NIGHT || phase == SOLVED) for (Walker w : walkers) person(a, w, k);
        if (phase == VERDICT) verdict(a, k);
        if (ripple > 0) { a.plain(); a.alpha = ripple * 0.5f; a.put("off", px(ripX), py(ripY), k * (3.4f - ripple * 2.2f)); a.plain(); }
        a.flush();
    }
    private void rain(Art a) {
        a.tint = Art.INK; a.alpha = 0.34f; float u = app.u;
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
        if (seen) blot(a, x, py(midY(id)), Trace.what(id), age, k);
        // What the one just picked would disturb, as far as it has been seen, on the nights when nothing may be.
        if (night.kind == Night.QUIET && phase != NIGHT && shown != null && shown.does(c) && save.knows(night.past, index(shown), c)) { a.plain(); a.alpha = 0.55f + 0.2f * (float) Math.sin(time * 4); a.lit = 0.4f; a.put("blot341", x, py(midY(t)), k * 0.8f); }
        a.plain(); if (seen) a.mark = Math.min(1, age * 4) * 0.55f; float turn = 0;
        if (on && c == 0) turn = (float) Math.sin(time * 5) * 0.12f * (age < 9 ? (float) Math.exp(-age * 0.6f) : 0.25f);
        if (on && age < 0.3f) kk *= 1 + 0.25f * (float) Math.sin(age / 0.3f * 3.14f);
        // What this theory left, but the morning did not show.
        if (live && on && !night.found.contains(id)) { a.mark = 0; a.lit = 0.5f; }
        a.put(n, x, y, kk, false, turn);
        a.plain();
        if (live && (on || out) && !night.found.contains(id) && age < 9) { a.lit = 1; a.tint = Art.INK; a.alpha = Math.min(1, age * 5); a.put("cross", x + 34 * k, py(midY(id)) - 30 * k, k * 0.62f); a.plain(); }
        if (hinted == id && age < 2.5f) ring(a, x, py(midY(id)), k, age);
    }
    private void ring(Art a, float x, float y, float k, float age) { a.plain(); a.alpha = 0.8f; a.mark = 1; float p = (age * 1.2f) % 1; a.alpha = 1 - p; a.put("off", x, y, k * (2 + p * 5)); a.plain(); }
    private void blot(Art a, float x, float y, int what, float age, float k) {
        a.plain(); a.come = Math.min(1, age * 2.6f); a.lit = 0.35f; if (night.past) { a.tint = 0x9fd0ff; a.ghost = 0; }
        String n = what == 3 || what == 4 ? "blot624" : what == 7 || what == 6 ? "blot463" : what % 2 == 0 ? "blot341" : "blot342"; blue(a, n, x, y, k); a.plain();
    }
    /** The one colour is yellow now and blue in the past. */
    private void blue(Art a, String n, float x, float y, float k) { if (night.past) { a.ghost = 1; a.mark = 1; } a.put(n, x, y, k); }
    private void prints(Art a, float k) {
        boolean live = phase == NIGHT || phase == SOLVED; TreeSet<Integer> now = live ? mine : night.found;
        for (int t : now) if (Trace.isPrint(t)) {
            Float s = (live ? mineWhen : when).get(t); float age = s == null ? 9 : time - s; boolean seen = live ? night.found.contains(t) : noticed.contains(t); Boolean f = (live ? mineFlips : flips).get(t); boolean flip = f != null && f;
            float x = px(traceX(t)), y = py(traceY(t)), kk = k * (Trace.room(t) % 3 == 1 ? 1.15f : 1.45f);
            a.plain(); a.alpha = 0.85f; a.lit = 0.3f; a.come = live ? Math.min(1, age * 1.6f) : 1; a.put("smear", x, y, kk * 0.95f); a.lit = 0; a.alpha = Trace.faint(t) ? 0.55f : 1;
            if (seen) { float al = a.alpha; a.plain(); a.come = live ? Math.min(1, age * 1.6f) : Math.min(1, age * 2.4f); a.alpha = 0.95f; for (int i = -2; i <= 2; i++) blue(a, "dab", x + i * 34 * k, y + 1 * k, k * 1.25f); a.plain(); a.alpha = al; }
            a.put("print_" + Who.SHOE[Trace.shoe(t)] + (Trace.soot(t) ? "_soot" : "_wet"), x, y, kk, flip, 0); a.plain();
            if (live && !seen) { a.lit = 1; a.tint = Art.INK; a.put("cross", x + 40 * k, y - 26 * k, k * 0.62f); a.plain(); }
            if (hinted == t && age < 2.5f) ring(a, x, y, k, age);
        }
    }
    private void things(Art a, float k) {
        for (int i = 0; i < night.things.size(); i++) {
if (night.kind == Night.RELAY) { if (i == 0) tub(a, k); continue; }
            int r = thingRoom(i, phase == NIGHT ? null : null); if (phase == NIGHT || phase == SOLVED) { r = night.rooms.get(i); boolean gone = false; for (Walker w : walkers) if (w.thing.equals(night.things.get(i))) { if (w.carries) { gone = true; r = w.done ? last(routeOf(w.who)) : -1; } } if (gone && (r < 0 || night.kind == Night.FIND)) continue; if (!gone && night.kind == Night.QUIET) for (Walker w : walkers) if (w.thing.equals(night.things.get(i)) && w.carries && w.done) r = last(routeOf(w.who)); }
            float x = px(Walker.thingX(r)), y = py(Walker.thingY(r)); a.plain(); boolean there = phase == NIGHT || phase == SOLVED || night.kind == Night.QUIET;
            if (night.kind == Night.QUIET && r == House.ORGAN) { x = px(House.LEFT[2] + 200 + i * 60); }
            if (!there) { a.come = 1; a.lit = 0.6f; blue(a, "blot463", x, y - 34 * k, k * (0.92f + 0.05f * (float) Math.sin(time * 2.6f) + 0.6f * wanting * Math.abs((float) Math.sin(wanting * 6)))); a.plain(); a.ghost = 0.75f; a.alpha = 0.75f; }
            else a.mark = 0.8f;
            a.put("thing_" + night.things.get(i), x, y, k * 0.72f); a.plain();
            if (!there) a.put("what", x, y - 40 * k, k * 0.8f);
        }
    }
    /** Where everything has to go on the last nights: the organ under the roof, without its bathtub. */
    private void attic(Art a, float k) {
        float x = px(House.LEFT[2] + 100), y = py(House.floor(House.ORGAN) - 3); a.plain(); a.come = 1; a.lit = 0.6f; a.alpha = 0.9f; a.put("blot463", x, y - 60 * k, k * (1.35f + 0.08f * (float) Math.sin(time * 2.6f) + 0.5f * Math.max(0, wanting) * Math.abs((float) Math.sin(wanting * 6)))); a.plain(); a.mark = 0.35f + 0.2f * (float) Math.sin(time * 2.6f); a.put("pipes", x, y, k * 0.82f);
    }
    /** The way of the bathtub, room by room, and the tub itself while the night is played. */
    private void tub(Art a, float k) {
        float x = 772, y = House.floor(5); int n = night.rooms.size(); boolean live = phase == NIGHT || phase == SOLVED; float at = live ? Math.max(0, Math.min(n, walkers.isEmpty() ? 0 : walkers.get(0).clock / Walker.PASS)) : 0;
        if (!live) for (int i = 0; i < n; i++) {
            int r = night.rooms.get(i); float x1 = mid(r), y1 = House.floor(r) - 40, d = (float) Math.hypot(x1 - x, y1 - y + 40);
            for (float q = 0; q < d; q += 17) { a.plain(); a.alpha = 0.55f; a.put("dab", px(x + (x1 - x) * q / d), py(y - 40 + (y1 - y + 40) * q / d), k * 0.6f); } x = x1; y = y1 + 40;
            boolean taken = false; for (Route o : routes) taken |= last(o) == r;
            if (!taken) { a.plain(); a.alpha = 0.6f + 0.25f * (float) Math.sin(time * 2.6f - i * 0.5f); a.mark = 1; a.put("blot463", px(x1), py(y1), k * 0.7f); a.plain(); a.put("what", px(x1), py(y1), k); }
        }
        x = 772; y = House.floor(5); int i = (int) at; float f = at - i; f = f * f * (3 - 2 * f);
        if (i > 0) { int r = night.rooms.get(Math.min(n, i) - 1); x = mid(r); y = House.floor(r); } if (i < n) { int r = night.rooms.get(i); x += (mid(r) - x) * f; y += (House.floor(r) - y) * f - 26 * (float) Math.sin(f * 3.14f); }
        a.plain(); a.mark = 0.9f; if (!live) { a.ghost = 0.6f; a.alpha = 0.7f; } a.put("thing_bathtub", px(x), py(y - 4), k * 0.86f); a.plain();
    }
    private void sleepers(Art a, float k) {
        if (night.past && night.shut.isEmpty()) a.put(time % 5 < 0.25f || time % 5 > 0.4f && time % 5 < 0.65f ? "dog_bark" : "dog_sit", px(845), py(House.floor(14) - 3), k * 0.8f);
        for (Who w : people()) {
            Route r = routeOf(w); boolean up = r != null || drag != null && drag.who == w && moved; if (up && (phase != NIGHT && phase != SOLVED || started(w))) continue;
            if (night.kind == Night.QUIET && w.id.equals("bell") && !night.shut.isEmpty()) continue;
            boolean s = suspect(w) && (night.sleeper || !w.id.equals("bell")); float x = px(House.LEFT[w.home % 3] + BED[w.home]), y = py(House.floor(w.home)); a.plain(); a.mark = 0;
            if (w.home == 17) a.put(w.look + (s ? "_stand" : "_doze"), px(850), py(Walker.foot(17)), k); else a.put(w.look + (s ? "_bedup" : "_bed"), x, y, k);
            if (!s && phase != NIGHT) { a.alpha = 0.55f + 0.35f * (float) Math.sin(time * 1.7f + w.home); a.put("zzz", (w.home == 17 ? px(905) : x + 62 * k), y - (w.home == 17 ? 180 : 105) * k, k * 0.6f); }
            a.plain();
        }
    }
    private boolean started(Who w) { for (Walker q : walkers) if (q.who == w) return true; return false; }
    private void person(Art a, Walker w, float k) {
        float x = px(w.x), y = py(w.y); a.plain();
        if (w.inLift()) { a.put("lantern1", x, y - 70 * k, k * 0.8f); return; }
        a.put(w.who.look + "_" + w.pose(), x, y, k, w.left, 0);
        if (w.carries && !w.thing.isEmpty() && !(w.done && night.kind == Night.QUIET)) { a.mark = 0.8f; a.put("thing_" + w.thing, x + (w.left ? -26 : 26) * k, y - (w.who.shoe == Who.SMALL ? 14 : 48) * k, k * (w.who.shoe == Who.SMALL ? 0.5f : 0.62f)); a.plain(); }
    }
    /** The way a finger drew, as wet yellow dabs from the bed to the walker. */
    private void routes(Art a, float k) {
        for (Route r : routes) {
            float x = bedX(r.who), y = House.floor(r.who.home) - 62; boolean faded = phase == VERDICT; int n = 0;
            if (night.kind != Night.RELAY) for (int i = 1; i < r.path.size(); i++) {
                int p = r.path.get(i - 1), q = r.path.get(i); float ty = House.floor(q) - 62, tx = i == r.path.size() - 1 ? endX(r) : mid(q);
                float[] xs, ys; int w = House.way(p, q); float py0 = House.floor(p) - 62;
                if (w == House.STAIRS) { float up = p > q ? 514 : 640, dn = p > q ? 640 : 514; xs = new float[]{x, up, dn, tx}; ys = new float[]{py0, py0, ty, ty}; }
                else if (w == House.LADDER) { xs = new float[]{x, 33, 33, tx}; ys = new float[]{py0, py0, ty, ty}; }
                else if (w == House.LIFT) { xs = new float[]{x, 1037, 1037, tx}; ys = new float[]{py0, py0, ty, ty}; }
                else { xs = new float[]{x, tx}; ys = new float[]{py0, ty}; }
                for (int j = 1; j < xs.length; j++) { float d = (float) Math.hypot(xs[j] - xs[j - 1], ys[j] - ys[j - 1]); for (float s = 0; s < d; s += 15) { float f = s / d; a.plain(); a.alpha = faded ? 0.4f : 0.85f; float z = 0.78f + 0.14f * (float) Math.sin(n++ * 1.7f); blue(a, "dab", px(xs[j - 1] + (xs[j] - xs[j - 1]) * f), py(ys[j - 1] + (ys[j] - ys[j - 1]) * f), k * z); } }
                x = tx;
            }
            a.plain(); int e = last(r); boolean held = r == drag; float ex = r.path.size() > 1 ? endX(r) : bedX(r.who), bob = held ? -6 * Math.abs((float) Math.sin(time * 9)) : 0;
            if (r.thing < 0 && !held && night.kind != Night.RELAY) { a.alpha = 0.7f; ring(a, px(ex), py(House.floor(e) - 60), k * 0.8f, time % 5); }
            a.put(r.who.look + (held ? "_walk" + ((int) (time * 9) & 7) : r.thing >= 0 && night.kind == Night.FIND ? "_give" : "_stand"), px(ex - (r.thing >= 0 && night.kind == Night.FIND ? 40 : 0)), py(Walker.foot(e) + bob), k);
            if (nudge > 0 && held && nudgeRoom >= 0) { a.tint = Art.INK; int q = (int) nudgeRoom; a.alpha = Math.min(1, nudge * 4); a.put("cross", px(mid(q)), py(House.floor(q) - 110), k * 1.3f); a.plain(); }
        }
    }
    private static float mid(int q) { return q % 3 == 1 ? 490 : (House.LEFT[q % 3] + House.RIGHT[q % 3]) / 2; }
    private void verdict(Art a, float k) {
        float p = 0.5f + 0.5f * (float) Math.sin(time * 4);
        for (int t : extra) { a.plain(); a.tint = Art.INK; float x = px(traceX(t)), y = py(midY(t)); a.alpha = 0.35f; if (!Trace.isPrint(t)) { a.tint = 0xffffff; a.ghost = 0.5f; a.put(Trace.what(t) == Trace.SMOKE ? "smoke" : House.CLUE[Trace.what(t)] + "1", x, py(traceY(t)), k); a.plain(); } a.plain(); a.tint = Art.INK; a.alpha = 0.95f; a.put("cross", x, y, k * (1.15f + 0.1f * p)); }
        for (int t : missing) { float x = px(traceX(t)), y = py(midY(t)); a.plain(); a.alpha = 0.5f + 0.5f * p; a.mark = 1; a.put("off", x, y, k * (3.6f + 0.4f * p)); a.plain(); a.put("disc", x + 38 * k, y - 38 * k, k * 0.42f); a.put("what", x + 38 * k, y - 38 * k, k * 0.62f); }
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
        for (int t : night.found) if (!noticed.contains(t)) { float x = px(traceX(t)), y = py(midY(t)); return new float[]{x, y, x, y}; }
        if (!routes.isEmpty()) return null;
        Night.Walk w = night.truth.get(0); int r = night.rooms.get(0); return new float[]{px(bedX(w.who)), py(House.floor(w.who.home) - 55), px(Walker.thingX(r)), py(House.floor(r) - 50)};
    }
    void outside() { finger = second = -1; if (drag != null) drop(); }
    // For checks: the middle of a room and of a bed, in pixels.
    public float[] roomAt(int r) { return new float[]{px(mid(r)), py(House.floor(r) - 100)}; }
    public float[] bedAt(Who w) { return new float[]{px(bedX(w)), py(House.floor(w.home) - 50)}; }
    public float[] clueAt(int t) { return new float[]{px(traceX(t)), py(midY(t))}; }
    public int phase() { return phase; }
    public Night night() { return night; }
}
