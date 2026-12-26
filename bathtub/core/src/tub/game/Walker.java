package tub.game;

import java.util.ArrayList;
import java.util.List;
import java.util.TreeSet;
import tub.sim.House;
import tub.sim.Night;
import tub.sim.Trace;
import tub.sim.Who;

/** Somebody on their way through the house, habits and all. Places are in house units. */
final class Walker {
    static final int GO = 0, CLIMB = 1, LIFT = 2, ACT = 3, TAKE = 4, WAIT = 5;
    private static final class Move { int kind, trace = -1, room; float x0, y0, x1, y1, time; }
    private final List<Move> moves = new ArrayList<Move>();
    final Who who;
    final Night.Walk walk;
    private int at;
    private float t, stride;
    float x, y;
    boolean left, carries, done;
    int room;
    /** What was just left behind, or -1. */
    int leaves;
    String thing;

    static float homeX(Who w) { return w.home == 17 ? 850 : House.LEFT[w.home % 3] + (w.home % 3 == 0 ? 90 : 260); }
    static float foot(int room) { return House.floor(room) - 3; }
    /** Where one comes into b from a. */
    private static float in(int a, int b) {
        switch (House.way(a, b)) {
            case House.DOOR: return a % 3 < b % 3 ? House.LEFT[b % 3] : House.RIGHT[b % 3];
            case House.STAIRS: return a > b ? 640 : 514;
            case House.LADDER: return 78;
            default: return 1000;
        }
    }
    private static float out(int a, int b) {
        switch (House.way(a, b)) {
            case House.DOOR: return a % 3 < b % 3 ? House.RIGHT[a % 3] : House.LEFT[a % 3];
            case House.STAIRS: return a > b ? 514 : 640;
            case House.LADDER: return 78;
            default: return 1000;
        }
    }
    /** Where a missing thing stood in its room, from the left edge and up from the floor. */
    private static final float[][] SPOT = {{305, 0}, {130, 0}, {165, 0}, {318, 0}, {214, 0}, {92, 0}, {110, 0}, {214, 0}, {180, 0}, {168, -59}, {30, 0}, {76, 0}, {252, 0}, {214, 0}, {104, 0}, {200, 0}, {196, 0}, {90, 0}, {252, 0}, {214, 0}, {160, 0}};
    static float thingX(int room) { return House.LEFT[room % 3] + SPOT[room][0]; }
    static float thingY(int room) { return House.floor(room) - 4 + SPOT[room][1]; }

    /** Takes the thing in room pick; -1 for somebody who only comes to stand in a room. */
    Walker(Night n, Night.Walk w, TreeSet<Integer> before, String thing, int pick) {
        walk = w; who = w.who; this.thing = thing; int[] p = w.path; float cx = homeX(who); List<Night.Event> ev = n.kind == Night.RELAY ? n.stand(w.who, w.path[w.path.length - 1]) : n.walk(w, before);
        x = cx; y = foot(p[0]); room = p[0]; leaves = -1;
        if (n.kind == Night.RELAY) { // Already at their place when the tub comes by.
            int r = room = p[p.length - 1]; float fy = foot(r); cx = x = r % 3 == 1 ? 470 : House.LEFT[r % 3] + 110; y = fy; add(WAIT, r, cx, fy, cx, fy, 0.01f);
            for (Night.Event e : ev) if (Trace.isPrint(e.trace)) add(WAIT, r, cx, fy, cx, fy, 0.05f).trace = e.trace; else { float s = spot(r, e.trace, cx); go(r, cx, fy, s, fy); cx = s; add(ACT, r, House.clueX(r, clue(e.trace)), fy, cx, fy, 0.50f).trace = e.trace; }
            return;
        }
        for (int i = 0; i < p.length; i++) {
            int r = p[i]; float fy = foot(r);
            if (i > 0) {
                int a = p[i - 1]; float fa = foot(a), ox = out(a, r), ix = in(a, r);
                go(a, cx, fa, ox, fa);
                switch (House.way(a, r)) {
                    case House.DOOR: go(r, ox, fa, ix, fy); break;
                    case House.STAIRS: add(CLIMB, r, ox, fa, ix, fy, Math.abs(fa - fy) / speed() * 1.15f); break;
                    case House.LADDER: go(a, ox, fa, 45, fa); add(CLIMB, r, 45, fa, 45, fy, Math.abs(fa - fy) / speed() * 1.1f); go(r, 45, fy, ix, fy); break;
                    default: add(LIFT, r, 1037, fa, 1037, fy, 0.8f);
                }
                cx = ix;
                // Prints first: they are made by walking in. Then every habit, nearest first.
                List<Night.Event> here = new ArrayList<Night.Event>();
                for (Night.Event e : ev) if (e.step == i) { if (Trace.isPrint(e.trace)) add(WAIT, r, cx, fy, cx, fy, 0.05f).trace = e.trace; else here.add(e); }
                while (!here.isEmpty()) {
                    Night.Event best = null; float bd = 9999;
                    for (Night.Event e : here) { float d = Math.abs(spot(r, e.trace, cx) - cx); if (d < bd) { bd = d; best = e; } }
                    here.remove(best); float s = spot(r, best.trace, cx);
                    go(r, cx, fy, s, fy); cx = s; add(ACT, r, House.clueX(r, clue(best.trace)), fy, cx, fy, 0.50f).trace = best.trace;
                }
            }
            if (r == pick) { float tx = thingX(r) - 34 * (cx < thingX(r) ? 1 : -1); go(r, cx, fy, tx, fy); add(TAKE, r, thingX(r), fy, tx, fy, 0.62f); cx = tx; }
            else if (i == p.length - 1) { float mid = (House.LEFT[r % 3] + House.RIGHT[r % 3]) / 2; go(r, cx, fy, r % 3 == 1 ? 480 : mid, fy); }
        }
        // Nobody wants to watch a long walk: the longer the way, the more they hurry. What they touch keeps its time.
        float way = 0; for (Move m : moves) if (m.kind <= LIFT) way += m.time; float hurry = Math.max(0.36f, Math.min(1, 2.0f / way)); for (Move m : moves) if (m.kind <= LIFT) m.time *= hurry;
    }
    private static int clue(int trace) { return Trace.what(trace) == Trace.SMOKE ? House.LANTERN : Trace.what(trace); }
    /** Where one stands to do it: under the lamp, on the board, else a little to the side one comes from. */
    private float spot(int r, int trace, float from) {
        int c = clue(trace); float x = House.clueX(r, c); if (c <= 1) return x;
        float s = from < x ? x - 36 : x + 36; return Math.max(House.LEFT[r % 3] + 16, Math.min(House.RIGHT[r % 3] - 16, s));
    }
    private float speed() { return who.id.equals("dot") ? 480 : who.id.equals("pickle") ? 380 : who.id.equals("bell") ? 300 : who.id.equals("stork") ? 510 : 470; }
    private Move add(int kind, int room, float x0, float y0, float x1, float y1, float time) {
        Move m = new Move(); m.kind = kind; m.room = room; m.x0 = x0; m.y0 = y0; m.x1 = x1; m.y1 = y1; m.time = time; moves.add(m); return m;
    }
    private void go(int room, float x0, float y0, float x1, float y1) { if (Math.abs(x1 - x0) > 1) add(GO, room, x0, y0, x1, y1, Math.abs(x1 - x0) / speed()); }

    /** How long the tub takes from one room to the next, and how long this walk has gone on. */
    static final float PASS = 0.95f;
    float clock;
    /** Waits for the tub to come to this place on its way. */
    void delay(int place) { moves.get(0).time = 0.01f + (place + 0.75f) * PASS; }
    /** Moves on; what was left behind in this step is in leaves. */
    void step(float dt) {
        clock += dt; leaves = -1; stepped = false; if (done) return;
        Move m = moves.get(at); float was = t; t += dt; room = m.room; float u = Math.min(1, t / m.time);
        if (m.kind == GO || m.kind == CLIMB) {
            float nx = m.x0 + (m.x1 - m.x0) * u, ny = m.y0 + (m.y1 - m.y0) * u; float d = (float) Math.hypot(nx - x, ny - y);
            if (Math.abs(m.x1 - m.x0) > 1) left = m.x1 < m.x0; float s = stride; stride += d / length(); if (Math.floor(s * 2) != Math.floor(stride * 2)) stepped = true; x = nx; y = ny;
        } else if (m.kind == LIFT) { x = m.x0; y = m.y0 + (m.y1 - m.y0) * u; }
        else { x = m.x1; y = m.y1; if (Math.abs(m.x0 - m.x1) > 1) left = m.x0 < m.x1; }
        float hit = m.kind == ACT ? 0.24f : 0;
        if (m.trace >= 0 && was <= hit && t > hit) leaves = m.trace;
        if (m.kind == TAKE && t > 0.3f) carries = true;
        if (t >= m.time) { if (m.kind == LIFT) x = 1000; t = 0; at++; if (at >= moves.size()) { done = true; at--; t = m.time; } }
    }
    boolean stepped;
    private float length() { return who.id.equals("dot") ? 72 : who.id.equals("pickle") ? 50 : who.id.equals("stork") ? 144 : who.id.equals("ruler") ? 70 : 104; }
    boolean inLift() { return !done && moves.get(at).kind == LIFT; }
    boolean climbs() { return !done && moves.get(at).kind == CLIMB; }
    /** Which drawing shows it. */
    String pose() {
        Move m = moves.get(at);
        if (done) return carries ? "hold" : "stand";
        if (m.kind == GO) return "walk" + ((int) (stride * 8) & 7);
        if (m.kind == CLIMB) return who.ladder && m.x0 < 60 ? "climb" + ((int) (stride * 4) & 3) : "walk" + ((int) (stride * 8) & 7);
        if (m.kind == TAKE) return t > 0.3f ? "hold" : "give";
        if (m.kind == ACT) {
            String[] by = {"ouch", "ouch", "reach", "give", "give", "eat", "pet", "sing", "reach", "give"};
            return by[Trace.what(m.trace)];
        }
        return "stand";
    }
    /** How long the whole walk takes. */
    float total() { float s = 0; for (Move m : moves) s += m.time; return s; }
}
