package sis.game;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Random;
import sis.gfx.Draw;
import sis.sim.*;

/** A match or a solo task: the pile on the stage, the players in front, three animals to choose from below. */
public final class Play extends Scene implements Pile.Listener {
    private static final float NO = Float.NaN;
    private static final float TRAY = 0.74f, SEAT = 0.50f;
    private final App app;
    private final Draw d;
    final Road.Stop stop;
    public Pile pile;
    /** A lesson, and the match it comes before, if any. */
    final Drill drill;
    private final Road.Stop then;
    private final Face[] face;
    private final Bits bits = new Bits();
    private final Random rnd;
    private final boolean solo;
    private float u, cx, gy, zoom = 1.2f, t, acc, ribbonSwing;
    private int bestBefore;

    // The three animals on offer.
    private final int[] tray = {-1, -1, -1};
    private final float[] trayTurn = new float[3], trayShown = new float[3], trayPop = new float[3];
    private final ArrayList<Integer> bag = new ArrayList<Integer>();
    private float trayUp;

    // The one in the air: place in the stage's measure.
    private int held = -1, heldSlot, finger = -1, second = -1;
    private float hx, hy, ha, haWant, grown, fx, fy, startX, startY, sx, sy, spinFrom, spinMoved, spinTime, sixth, ghost = -99, liftNow;
    private boolean lifted, over, reach;
    /** How far the animal has come from its stool to the finger, and whether all three should nod. */
    private float fly = 1, nod = 9;
    private int pressed = -1;
    private float pressTime;

    // A rival's move.
    private Brain.Plan plan;
    private volatile Brain.Plan thought;
    private Thread thinker;
    private Brain brain;
    private float think, act;
    private boolean hurry;
    private float fromX, fromY;

    /** Animals on their way to a seat or sitting there: kind, x, y, turn, progress, whose, which seat, start x and y. */
    private static final class Fallen { int kind, side, seat; float x0, y0, a, k, wait; }
    private final ArrayList<Fallen> lost = new ArrayList<Fallen>();

    /** 0 while playing, then 1 won, 2 lost, 3 simply over. */
    public int result;
    private float since;
    private int score, turnsTaken;
    private boolean paid, turned, record;
    private float hint;
    private int knocks;

    Play(App a, Road.Stop s) { this(a, s, null, null); }
    Play(App a, int lesson, Road.Stop then, int place) { this(a, Road.lesson(lesson, place), new Drill(lesson), then); }
    private Play(App a, Road.Stop s, Drill drill, Road.Stop then) {
        app = a; d = a.d; stop = s; this.drill = drill; this.then = then;
        solo = s.kind != Road.DUEL && s.kind != Road.TWO && drill == null;
        int n = s.kind == Road.TWO ? 2 : 1 + s.rivals.length;
        rnd = new Random(s.index < 0 ? System.nanoTime() : s.index * 977L + a.save.get("tries" + s.index, 0) * 31L);
        pile = new Pile(a.art.kinds, s.base, n);
        pile.seats = Math.min(3, s.seats + a.save.get("tries" + s.index, 0) / 2);
        ribbonAt = s.ribbon - 0.07f * Math.min(4, a.save.get("tries" + s.index, 0));
        // Losing makes the rivals a little less steady the next time, up to a point.
        soften = Math.min(4, a.save.get("tries" + s.index, 0));
        bell = s.bells.clone();
        for (int i = 1; i < bell.length; i += 2) bell[i] -= 0.12f * Math.min(4, a.save.get("tries" + s.index, 0));
        face = new Face[n];
        face[0] = new Face(a.art.kind(Road.HEAD_NAME[a.save.head()]), 0);
        face[0].crowned = a.save.won() == Road.STOPS;
        for (int i = 1; i < n; i++) {
            int h = s.kind == Road.TWO ? (a.save.head() == Road.TOMATO ? Road.SUN : Road.TOMATO) : s.rivals[i - 1];
            // Your own head never sits opposite itself.
            if (h == a.save.head()) h = Road.SUN;
            face[i] = new Face(a.art.kind(Road.HEAD_NAME[h]), i);
        }
        for (int i = 0; i + 2 < s.ready.length; i += 3) pile.place((int) s.ready[i], s.ready[i + 1], s.ready[i + 2], -1);
        if (s.ready.length > 0) for (int i = 0; i < 240; i++) pile.world.step();
        pile.lull(); pile.hush = s.kind == Road.SAVE; pile.deep = pile.hush ? 1.2f + 0.12f * Math.min(4, a.save.get("tries" + s.index, 0)) : 1;
        pile.listener = this;
        if (s.kind == Road.BELL || s.kind == Road.ALL || s.kind == Road.SAVE) for (int k : s.set) bag.add(k);
        pile.turn = s.kind == Road.DUEL && s.index > 0 ? Math.abs(rnd.nextInt()) % n : 0;
        if (s.kind == Road.TALL) bestBefore = a.save.get("tall" + s.place, 0);
        if (drill != null) round(); else fill();
        layout();
    }

    /** Both of these give a little more room after each loss. */
    private final int soften;
    private final float ribbonAt;
    /** Place and height of each bell, and how long ago it rang. */
    private final float[] bell;
    private final float[] rung = new float[3];

    private boolean listed() { return stop.kind == Road.BELL || stop.kind == Road.ALL || stop.kind == Road.SAVE; }

    private void fill() {
        if (drill != null) return;
        for (int i = 0; i < 3; i++) if (tray[i] < 0) {
            if (bag.isEmpty() && !listed()) {
                for (int k : stop.set) bag.add(k);
                java.util.Collections.shuffle(bag, rnd);
            }
            if (bag.isEmpty()) continue;
            tray[i] = bag.remove(0);
            trayTurn[i] = trayShown[i] = 0; trayPop[i] = -0.12f * i;
        }
    }
    private int left() { int n = bag.size(); for (int k : tray) if (k >= 0) n++; return n; }

    void wants(HashSet<String> k) {
        for (int a : stop.set) k.add(app.art.kinds[a].name + "_" + app.save.coat(a));
        for (int i = 0; i + 2 < stop.ready.length; i += 3) k.add(app.art.kinds[(int) stop.ready[i]].name + "_" + app.save.coat((int) stop.ready[i]));
        for (int a : stop.set) if (a == 15) k.add("egg_0");
        for (Face f : face) for (int i = 0; i < 4; i++) k.add(f.kind.name + "_" + i);
        String[] base = {"melon", "boat", "plank", "saw", "sled", "crescent"};
        k.add(base[drill != null ? drill.pose().base : stop.base] + "_0");
        for (int i = 0; i < face.length; i++) { k.add("bow_" + i); k.add("seat_" + i); }
        for (String s : new String[]{"drum_0", "stool_0", "crown_0", "saw_0", "egg_0", "rabbit_" + app.save.coat(4), "back_0", "again_0", "next_0", "w_win_0", "w_lose_0"}) k.add(s);
        if (coached()) for (int i = 0; i < 4; i++) k.add("owl_" + i);
        if (drill != null) { k.add("star_0"); for (Drill.Pose p : Drill.POSE[drill.kind]) k.add(base[p.base] + "_0"); }
        if (stop.kind == Road.BELL) { k.add("bell_0"); }
        k.add("t_Z_0");
        if (stop.kind == Road.TALL) { k.add("w_record_0"); for (int i = 0; i < 10; i++) k.add("n_" + i + "_0"); }
        if (stop.prize == Road.ANIMAL) { k.add(app.art.kinds[stop.prizeId].name + "_0"); k.add("w_new_0"); }
        if (stop.prize == Road.COAT) { k.add(app.art.kinds[stop.prizeId].name + "_1"); k.add(app.art.kinds[stop.prizeId].name + "_0"); k.add("pot_0"); k.add("w_coat_0"); }
        if (stop.prize == Road.HEAD) { k.add(Road.HEAD_NAME[stop.prizeId] + "_1"); k.add("w_head_0"); }
    }
    int place() { return stop.place; }

    void layout() { u = app.u; cx = app.w / 2; gy = app.ground(); }

    // ---- Places --------------------------------------------------------------------------------------------------

    private float px(float x) { return cx + x * u * zoom; }
    private float py(float y) { return gy + y * u * zoom; }
    private float wx(float x) { return (x - cx) / (u * zoom); }
    private float wy(float y) { return (y - gy) / (u * zoom); }
    private float slotX(int i) { return cx + (i - 1) * 2.12f * u; }
    private float slotY() { return app.bottom + 0.55f * u - (1 - trayUp) * 0.18f * u; }
    private float seatRow() { return gy - (face.length > 2 ? 1.74f : 1.36f) * u; }
    private float faceX(int i) { float s = face.length > 2 ? 2.32f : 2.68f; return solo ? cx - s * u : face.length == 2 ? cx + (i == 0 ? -s : s) * u : cx + (i - 1) * s * u; }
    private float faceY() { return gy - 1.34f * u; }
    /** The three cushions lie between a player and the middle, or in front when three play. */
    private float seatX(int side, int seat) { if (face.length < 3) return faceX(side) + (side == 0 ? 1 : -1) * (0.98f + 0.67f * Math.min(seat, 2)) * u; return faceX(side) + (Math.min(seat, 3) - 1) * 0.58f * u; }

    private boolean mine() { return pile.phase == Pile.READY && result == 0 && pause <= 0 && again == null && pending == null && ending == 0 && (pile.turn == 0 || stop.kind == Road.TWO); }
    private float baseTop() { return pile.world.base.body.y; }

    // ---- Fingers -------------------------------------------------------------------------------------------------

    void down(int id, float x, float y) {
        if (Math.hypot(x - backX(), y - backY()) < 0.62f * u) { pressed = 0; app.sound.tap(); return; }
        if (coached() && result == 0 && Math.hypot(x - app.w + backX(), y - backY()) < 0.62f * u) { pressed = drill != null ? 3 : 2; app.sound.tap(); return; }
        if (again != null) { endLook(); app.sound.tap(); return; }
        if (ending != 0 && said != null) { said = null; app.sound.tap(); return; }
        if (result != 0) {
            if (since > goTime() && Math.abs(x - goX()) < 1.1f * u && Math.abs(y - goY()) < 0.95f * u) { pressed = 1; app.sound.tap(); }
            else if (advice != null && adviceFor >= 0 && since > goTime() && x < goX() - 1.1f * u && Math.abs(y - goY()) < 1.0f * u) { pressed = 4; app.sound.tap(); }
            return;
        }
        if (held >= 0 && finger >= 0 && id != finger && second < 0) { second = id; sx = x; sy = y; spinFrom = (float) Math.atan2(y - fy, x - fx); spinMoved = 0; spinTime = 0; return; }
        if (!mine()) { hurry = true; return; }
        if (finger >= 0) return;
        for (int i = 0; i < 3; i++) if (tray[i] >= 0 && Math.abs(x - slotX(i)) < 1.06f * u && y < app.bottom + 2.25f * u) {
            finger = id; heldSlot = i; fx = startX = x; fy = startY = y; lifted = false; pressTime = 0; trayPop[i] = Math.max(trayPop[i], 1);
            app.sound.touch();
            heldBefore = i; reach = false;
            return;
        }
        // Held on the stage, the animal touched last comes to the finger; a mere tap only makes the three nod.
        if (y > gy - 1.0f * u) {
            int i = heldBefore;
            if (tray[i] < 0) i = tray[1] >= 0 ? 1 : tray[0] >= 0 ? 0 : 2;
            if (tray[i] < 0) return;
            finger = id; heldSlot = i; fx = startX = x; fy = startY = y; lifted = false; reach = true; pressTime = 0; app.sound.touch();
        }
    }
    private int heldBefore = 1;

    private void lift() {
        lifted = true; held = tray[heldSlot]; ha = haWant = trayTurn[heldSlot]; grown = 0; liftNow = reach ? 1 : 0; fly = reach ? 0 : 1;
        hx = wx(slotX(heldSlot)); hy = wy(slotY() + 0.6f * u); fromX = hx; fromY = hy;
        app.sound.pick();
    }

    void move(int id, float x, float y) {
        if (id == second) {
            float a = (float) Math.atan2(y - fy, x - fx), da = a - spinFrom;
            while (da > Math.PI) da -= 2 * Math.PI;
            while (da < -Math.PI) da += 2 * Math.PI;
            spinMoved += Math.abs(x - sx) + Math.abs(y - sy);
            spinFrom = a; sx = x; sy = y;
            if (spinMoved > 0.16f * u) { haWant += da; ha += da; turned = true; }
            return;
        }
        if (id != finger) return;
        fx = x; fy = y;
        if (!lifted && Math.hypot(x - startX, y - startY) > 0.16f * u) {
            lift();
        }
    }

    void up(int id, float x, float y, boolean cancel) {
        if (pressed >= 0) {
            int p = pressed; pressed = -1;
            if (cancel) return;
            if (p == 0 && Math.hypot(x - backX(), y - backY()) < 0.8f * u) back();
            if (p == 2 && Math.hypot(x - app.w + backX(), y - backY()) < 0.8f * u) { endLook(); app.save.set("coach", app.save.coach() ? 0 : 1); coachSays(app.save.coach() ? "I will help you." : "I will be quiet. Tap me to wake me.", 2.4f); }
            if (p == 3 && Math.hypot(x - app.w + backX(), y - backY()) < 0.8f * u) leave();
            if (p == 4 && x < goX() - 0.8f * u && Math.abs(y - goY()) < 1.2f * u) { Play l = new Play(app, adviceFor, result == 2 ? stop : null, stop.place); if (result == 1) { l.homeward = true; l.homeTo = paid ? stop.index : -1; } app.go(l); }
            if (p == 1 && Math.abs(x - goX()) < 1.3f * u && Math.abs(y - goY()) < 1.2f * u) { if (result == 2 || stop.kind >= Road.TALL) app.play(stop); else app.home(paid ? stop.index : -1); }
            return;
        }
        if (id == second) { second = -1; if (!cancel && spinTime < 0.3f && spinMoved < 0.16f * u) { haWant -= (float) Math.PI / 4; turned = true; app.sound.turn(); } return; }
        if (id != finger) return;
        finger = -1; second = -1;
        if (!lifted) {
            if (reach) { nod = 0; return; }
            if (!cancel && tray[heldSlot] >= 0) { trayTurn[heldSlot] -= (float) Math.PI / 4; turned = true; app.sound.turn(); }
            return;
        }
        lifted = false;
        steer(0);
        // Over nothing but the table, or still down by the others: it goes back.
        if (cancel || !mine() || !over || fly < 0.6f || ghost < baseTop() - 0.4f) { trayTurn[heldSlot] = haWant; trayShown[heldSlot] = ha; trayPop[heldSlot] = 0.4f; held = -1; app.sound.no(); blind(); return; }
        release();
    }

    private float reachOut;
    private void release() {
        if (coached() && drill == null) study(new Why(pile.copy(), held, hx, hy, ha, tray.clone()));
        dropX = hx; dropA = ha; dropLow = hy - pile.world.landing(app.art.kinds[held].shape, hx, pile.top() + app.art.kinds[held].shape.reach + 0.3f, ha) < 0.2f; tilt = pile.world.base.body.a; fellBefore = pile.fallen[pile.turn]; calmedNow = leaptNow = wokeNow = 0; mover = pile.turn;
        Body b = pile.drop(held, hx, hy, ha);
        b.ox = hx; b.oy = hy; b.oa = ha;
        tray[heldSlot] = -1; held = -1; finger = -1; second = -1; blind();
        turnsTaken++;
        app.sound.letGo();
    }

    /** Moves the animal in hand to the finger, a little above it so that it can be seen, and never into the pile. */
    private void steer(float dt) {
        liftNow += (1 - liftNow) * Math.min(1, dt * 11);
        Kind k = app.art.kinds[held];
        float ty = wy(fy) + 1.25f * liftNow / zoom, tx = wx(fx);
        over = fy > gy - 2.0f * u;
        ha += (haWant - ha) * Math.min(1, dt * 16);
        // No part of it leaves the screen; the picture widens for long ones held far out.
        float c = (float) Math.cos(ha), s = (float) Math.sin(ha), left = 0, right = 0, edge = 3.3f / zoom;
        for (float[] p : k.shape.piece) for (int i = 0; i < p.length; i += 2) { float v = c * p[i] - s * p[i + 1]; left = Math.min(left, v); right = Math.max(right, v); }
        reachOut = tx > 0 ? Math.min(2.0f, tx) + right : Math.min(2.0f, -tx) - left;
        tx = Math.max(-edge - left, Math.min(edge - right, tx));
        hx = tx; hy = ty;
        if (!over) { ghost = -99; blind(); return; }
        ty = Math.max(ty, 0.75f);
        hy = ty;
        if (pile.world.clearance(k.shape, hx, hy, ha, 0.05f) < 0.02f) {
            float up = pile.top() + k.shape.reach + 0.2f;
            hy = pile.world.landing(k.shape, hx, up, ha) + 0.03f;
        }
        ghost = pile.world.landing(k.shape, hx, hy, ha);
        foresee(); if (hy - ghost > 0.4f && !peekers.isEmpty() && !peeking) gentle++;
        peeking = !peekers.isEmpty();
        if (fly < 1) { fly = Math.min(1, fly + dt * 5); float e = ease(fly); hx = fromX + (hx - fromX) * e; hy = fromY + (hy - fromY) * e; if (e < 0.9f) ghost = -99; }
    }

    void back() { if (drill != null) { seen(); if (then == null && !homeward) app.school(stop.place); else app.home(-1); } else app.home(-1); }
    private float backX() { return 0.62f * u; }
    private float backY() { return app.h - app.top - 0.62f * u; }
    private float goX() { return advice != null ? app.w - 1.05f * u : cx; }
    private float goY() { return app.bottom + 1.15f * u; }

    // ---- Every frame ---------------------------------------------------------------------------------------------

    void frame(float dt) {
        t += dt; dt0 = dt; if (result != 0) since += dt; pressTime += dt; spinTime += dt;
        for (int i = 0; i < 3; i++) { trayPop[i] = Math.min(1, trayPop[i] + dt * 4.5f); trayShown[i] += (trayTurn[i] - trayShown[i]) * Math.min(1, dt * 15); }
        trayUp += ((mine() ? 1 : 0) - trayUp) * Math.min(1, dt * 9);
        grown = Math.min(1, grown + dt * 6);
        // The pile and room for the next animal always fit under the top edge.
        float room = (app.h - app.top - gy) / u, need = pile.top() + 2.7f;
        if (stop.kind == Road.BELL) { need = Math.max(need, ribbonAt + 2.4f); for (int i = 1; i < bell.length; i += 2) need = Math.max(need, bell[i] + 1.6f); }
        // What leans out over the side stays in the picture too.
        float wide = held >= 0 && lifted ? Math.max(2.7f, reachOut) : 2.7f;
        for (Body b : pile.world.bodies) if (!b.touchedGround && b.y > baseTop() - 0.6f) for (float[] p : b.shape.piece) for (int i = 0; i < p.length; i += 2) wide = Math.max(wide, Math.abs(b.worldX(p[i], p[i + 1])));
        float goal = Math.min(Math.min(1.2f, room / need), 3.3f / Math.min(3.9f, wide));
        // While looking back, all that is dropped stays below the coach's words.
        if (again != null) goal = Math.max(0.35f, Math.min(goal, (room - 2.6f) / (Math.max(pile.top(), Math.max(again.w.y, again.w.betterY)) + 1.1f)));
        // Room for the prize above the pile.
        if (since > 0.9f && (paid || stop.kind == Road.TWO)) goal = Math.max(0.35f, Math.min(goal, (room - 6.2f) / (pile.top() + 0.2f)));
        zoom += (goal - zoom) * Math.min(1, dt * (goal < zoom ? 4 : 1.2f));
        if (said != null && again == null && (sayFor -= dt) <= 0) said = null;
        sayIn = Math.min(1, sayIn + dt * 4);
        if (drill != null) lesson(dt);
        if (again != null) lookAgain(dt); else run(dt);
        if (result == 0) reasons();
        if (result == 0 && ending != 0 && pending == null && again == null && said == null) end(ending);
        nod += dt;
        if (reach && finger >= 0 && !lifted && held < 0 && mine() && pressTime > 0.2f) lift();
        if (held >= 0 && finger >= 0 && lifted) steer(dt);
        if (result == 0 && pile.phase == Pile.READY && pause <= 0 && again == null && pending == null) ready(dt);
        app.sound.heat(result != 0 ? 0 : Math.max(0, Math.min(1, (pile.top() - 3.2f) / 4f + (Math.abs(pile.world.base.body.a) / pile.world.base.most - 0.5f) * 0.5f)));
        for (Face f : face) f.tick(dt);
        for (int i = lost.size() - 1; i >= 0; i--) { Fallen f = lost.get(i); if ((f.wait -= dt) < 0 && f.k < 1) { f.k = Math.min(1, f.k + dt * 2.1f); if (f.k >= 1) app.sound.sit(f.seat); } }
        Pile real = pile; float keep = acc;
        if (again != null) { pile = again.p; acc = again.acc; }
        draw(dt);
        pile = real; acc = keep;
    }

    private void run(float dt) {
        acc += dt;
        int guard = 0;
        while (acc >= World.STEP && guard++ < 4) {
            acc -= World.STEP;
            for (Body b : pile.world.bodies) { b.ox = b.x; b.oy = b.y; b.oa = b.a; b.giveSpeed += (-b.give * 420 - b.giveSpeed * 16) * World.STEP; b.give += b.giveSpeed * World.STEP; }
            int was = pile.phase;
            knocks = 0;
            pile.step();
            for (Body b : pile.down) seat(b);
            pile.down.clear();
            if (was != Pile.READY && pile.phase == Pile.READY) { leaps.clear(); settled(); }
            if (pile.loser >= 0 && result == 0 && ending == 0) over(solo ? stop.kind == Road.TALL ? 3 : 2 : stop.kind == Road.TWO ? 3 : pile.loser == 0 ? 2 : 1);
        }
        if (guard >= 4) acc = 0;
    }

    /** One more animal beside a player. */
    private void seat(Body b) {
        if (b.kind == Kind.EGG_KIND) { bits.burst(px(b.x), py(b.y), u, 8, 2, true); return; }
        if (drill != null) { gone.add(new float[]{b.kind, px(b.x), py(b.y), b.a, b.x * 0.9f, 3.2f, 2.4f}); face[b.side].feel(Face.SULK, 1.6f); return; }
        Fallen f = new Fallen();
        f.kind = b.kind; f.side = b.side; f.x0 = px(b.x); f.y0 = py(b.y); f.a = b.a;
        int n = 0;
        for (Fallen o : lost) if (o.side == b.side) n++;
        // Beyond the last cushion they tumble off the table.
        if (n >= pile.seats) { gone.add(new float[]{b.kind, px(b.x), py(b.y), b.a, b.x * 0.9f + 0.4f * (n % 3 - 1), 3.2f + 0.5f * (n % 2), 2.4f * (n % 2 * 2 - 1)}); return; }
        f.seat = n; f.wait = 0.10f * Math.min(n, 6);
        lost.add(f);
        if (result == 0) {
            face[b.side].feel(Face.SULK, 2.6f);
            for (int i = 0; i < face.length; i++) if (i != b.side) face[i].feel(Face.GLAD, 1.5f + 0.5f * i, 0.15f + 0.22f * i);
        }
    }

    /** Animals tumbling off: kind, place, turn and their speeds. */
    private final ArrayList<float[]> gone = new ArrayList<float[]>();

    private void settled() {
        if (drill != null) { judged(); return; }
        if (why != null) { all.add(why); really.add(pile.fallen[mover] - fellBefore); pending = why; why = null; }
        fill();
        if (stop.kind == Road.TALL) score = Math.max(score, pile.height());
        boolean all = bell.length > 0;
        for (int i = 0; i < bell.length; i += 2) {
            if (rung[i / 2] == 0 && pile.topAt(bell[i], 0.3f) >= bell[i + 1] - 0.02f) { rung[i / 2] = 0.001f; app.sound.bell(); bits.burst(px(bell[i]), py(bell[i + 1]), u, 14, 2.4f, false); }
            all &= rung[i / 2] > 0;
        }
        if (all) end(1);
        else if (stop.kind == Road.BELL && bell.length == 0 && pile.top() >= ribbonAt) { ribbonSwing = 1; app.sound.bell(); end(1); }
        else if (listed() && left() == 0) end(stop.kind == Road.BELL ? 2 : 1);
        think = 0; plan = null; thought = null; act = 0; hurry = false;
    }

    private void ready(float dt) {
        for (int i = 0; i < face.length; i++) face[i].turn = pile.turn == i;
        if (mine()) return;
        think += dt;
        if (thinker == null && thought == null && plan == null) {
            final Pile copy = pile.copy(); final int[] offer = tray.clone(); final long seed = rnd.nextLong();
            Brain b = stop.brains[pile.turn - 1];
            brain = new Brain(b.style, b.tries, b.shake * (1 + 0.22f * soften), Math.min(1, b.careless + 0.1f * soften));
            final Brain br = brain;
            thinker = new Thread(new Runnable() { public void run() { thought = drill != null ? Drill.careless(copy, offer, new Random(seed)) : br.think(copy, offer, new Random(seed)); } }, "rival");
            thinker.setDaemon(true);
            thinker.start();
        }
        if (app.art.wait && thinker != null) try { thinker.join(); } catch (InterruptedException e) { return; }
        if (plan == null && thought != null && think > 0.45f) {
            plan = thought; thinker = null;
            plan.a -= 6.2832f * Math.round(plan.a / 6.2832f); heldSlot = plan.slot; held = tray[heldSlot];
            // It comes to rest a good way above the pile first.
            fromX = wx(slotX(heldSlot)); fromY = wy(slotY() + 0.6f * u); ha = 0; act = 0; grown = 0;
            app.sound.pick();
        }
        if (plan == null) return;
        act += dt * (hurry ? 2.4f : 1.15f);
        Kind k = app.art.kinds[held];
        float high = Math.max(pile.top(), 1.2f) + k.shape.reach + 0.35f, land = pile.world.landing(k.shape, plan.x, high, plan.a) + plan.lift;
        float swing = 0.32f * (plan.x > 0 ? -1 : 1);
        if (act < 0.55f) { float e = ease(act / 0.55f); hx = fromX + (plan.x + swing - fromX) * e; hy = fromY + (high - fromY) * ease(Math.min(1, act / 0.45f)); }
        else if (act < 1.05f) { float e = ease((act - 0.55f) / 0.5f); hx = plan.x + swing * (1 - e); hy = high + 0.04f * (float) Math.sin(act * 9); ha = plan.a * e; }
        else if (act < 1.55f) { float e = ease((act - 1.05f) / 0.5f); hx = plan.x; ha = plan.a; hy = high + (land - high) * e; }
        else { hx = plan.x; hy = land; ha = plan.a; plan = null; thought = null; release(); }
        ghost = -99;
    }
    private static float ease(float x) { x = Math.max(0, Math.min(1, x)); return x * x * (3 - 2 * x); }

    /** Decided. With the coach awake it is first said, and perhaps shown, why the last one fell. */
    private void over(int r) {
        if (!coached() || drill != null || !app.save.coach() || why == null) { end(r); return; }
        keep(r); ending = r; pending = why; why = null; pendingFor = 0; held = -1; finger = second = -1; blind();
    }
    private int ending;
    private boolean kept;
    /** Books the win or the loss, once, as soon as it is decided: whoever leaves during the coach's last words keeps it. */
    private void keep(int r) {
        if (kept) return;
        kept = true;
        if (r == 1 && stop.index >= 0) {
            app.save.set("tries" + stop.index, 0);
            if (app.save.won() == stop.index) { paid = true; app.save.set("won", stop.index + 1); }
        }
        if (r == 2 && stop.index >= 0) app.save.set("tries" + stop.index, app.save.get("tries" + stop.index, 0) + 1);
    }
    private void end(int r) {
        ending = 0;
        result = r; since = 0; held = -1; finger = -1;
        if (brain != null) brain.stop = true;
        int glad = r == 1 ? 0 : r == 2 ? solo ? -1 : 1 : stop.kind == Road.TWO ? 1 - pile.loser : 0;
        for (int i = 0; i < face.length; i++) {
            boolean won = r == 1 ? i == 0 : r == 2 && solo ? false : i != pile.loser;
            if (stop.kind == Road.TALL) { record = score > bestBefore; won = record; }
            face[i].turn = false; face[i].jumping = won && (i == glad || r != 1); face[i].feel(won ? Face.GLAD : Face.SULK, 60);
        }
        if (stop.kind == Road.TALL && score > bestBefore) app.save.set("tall" + stop.place, score);
        keep(r);
        if (r == 2) app.sound.lose(); else { app.sound.win(); }
        again = null; said = null; summed = false;
    }

    public void event(int what, Body b, float s) {
        float pan = b.x / 3.4f;
        if (what == Pile.KNOCK) {
            if (s > 1.0f && b != pile.world.base.body) { b.giveSpeed = Math.min(2.6f, Math.max(b.giveSpeed, s * 0.42f)); }
            if (knocks++ > 1) return;
            app.sound.knock(s, pan, b == pile.world.base.body ? 3 : b.mass);
            if (s > 2.6f) { bits.burst(px(b.x), py(b.y) - 0.3f * u, u, (int) Math.min(7, s), 1.6f, true); app.device.tick(Math.min(1, s / 9)); }
        } else if (what == Pile.FELL) { bits.burst(px(b.x), py(0.1f), u, 12, 2.6f, true); app.sound.fell(pan); app.sound.call(b.kind, pan, 0.5f); app.device.tick(0.8f); if (result == 0 && b.side >= 0) face[b.side].feel(Face.SHOCK, 1.1f); }
        else if (what == Pile.WOKE) { wokeNow++; b.giveSpeed = 2; wokeAt(b); app.sound.wake(b.kind, pan); app.device.tick(0.4f); }
        else if (what == Pile.CALMED) { calmedNow++; app.sound.snore(pan); bits.burst(px(b.x), py(b.y) + 0.4f * u, u, 7, 1.5f, false); }
        else if (what == Pile.LEAPT) { leaptNow++; b.giveSpeed = 3; app.sound.hop(pan); bits.burst(px(b.x), py(b.y) - 0.3f * u, u, 5, 1.4f, true); }
        else if (what == Pile.HOPPED) { b.giveSpeed = 3; app.sound.hop(pan); }
        else if (what == Pile.PRICKED) { b.giveSpeed = 3; app.sound.prick(pan); }
        else if (what == Pile.STUCK) app.sound.stick(pan);
        else if (what == Pile.LAID) { app.sound.hop(pan); bits.burst(px(b.x), py(b.y), u, 8, 1.4f, false); }
        else if (what == Pile.WALKED) app.sound.walk(pan);
    }

    // ---- The picture ---------------------------------------------------------------------------------------------

    private void stage(float f, float lookX, float lookY, boolean casting) {
        Base g = pile.world.base; Body b = g.body;
        float s = u * zoom, x = b.ox + (b.x - b.ox) * f, y = b.oy + (b.y - b.oy) * f, a = b.oa + (b.a - b.oa) * f;
        if (b.oy == 0) { x = b.x; y = b.y; a = b.a; }
        float c = (float) Math.cos(a), i = (float) Math.sin(a);
        if (g.type == Base.HANG && !casting) for (int k = -1; k <= 1; k += 2) {
            float ex = 2.02f * k;
            d.cord(px(x + c * ex), py(y + i * ex), px(g.px + 0.10f * k), py(g.py), 0.085f * s, 0xb98a55, 1);
        }
        // Where both meet, one rope goes on up.
        if (g.type == Base.HANG && !casting && py(g.py) < app.h + u) { d.cord(px(g.px), py(g.py) - 0.05f * s, px(g.px), app.h + u, 0.13f * s, 0xb98a55, 1); d.cord(px(g.px - 0.2f), py(g.py), px(g.px + 0.2f), py(g.py), 0.20f * s, 0xa87848, 1); }
        if (g.type == Base.TIP) { if (!casting) d.smudge(cx, py(0), 0.72f * s, 0.12f * s, 0.5f); d.figure(app.art.kind("drum"), 0, cx, py(0) - 0.02f * s, s * 1.03f, 0); }
        else if (!casting) d.smudge(px(x), py(0.0f), (g.type == Base.HANG ? 2.0f : 1.5f) * s, 0.13f * s, g.type == Base.HANG ? 0.25f : 0.5f);
        Kind k = app.art.kind(new String[]{"melon", "boat", "plank", "saw", "sled", "crescent"}[drill != null ? drill.pose().base : stop.base]);
        d.near = 0.9f;
        d.figure(k, 0, px(x), py(y), s, a, false, k.shape.cx, k.shape.cy, 1, 1);
        float worry = Math.abs(b.a) / g.most;
        for (int n = 0; n < pile.world.bodies.size(); n++) {
            Body o = pile.world.bodies.get(n);
            if (o == b) continue;
            boolean fresh = o.ox == 0 && o.oy == 0;
            float ox = fresh ? o.x : o.ox + (o.x - o.ox) * f, oy = fresh ? o.y : o.oy + (o.y - o.oy) * f, oa = fresh ? o.a : o.oa + (o.a - o.oa) * f;
            float bl = (t * 0.9f + o.order * 1.37f) % 3.7f, open = bl < 0.14f ? -1 : o.speed() > 1.6f || worry > 0.85f ? 1.2f : 0.62f, gx = lookX, gy = lookY, breath = 0;
            boolean up = o.woken >= 0 && !o.touchedGround;
            if (o.asleep) {
                // Fast asleep, breathing; one that is about to be woken blinks up at what comes.
                boolean peek = held >= 0 && peekers.contains(o);
                open = peek ? 0.75f : -1; breath = 0.022f * (float) Math.sin(t * 1.9f + o.order * 2.1f);
            } else if (up && held >= 0 && soothed.contains(o)) { open = 0.2f; breath = 0.022f * (float) Math.sin(t * 1.9f + o.order); up = false;
            } else if (up) { open = 1.3f; gx = px(ox + o.leap * 9); gy = py(oy + 5); float itch = (float) Math.sin(t * 7 + o.order); breath = 0.05f * itch * Math.abs(itch); }
            if (o.touchedGround) open = 1.2f;
            float shiver = up ? 0.012f * (float) Math.sin(t * 46 + o.order) : worry > 0.8f && pile.phase == Pile.READY ? 0.006f * (float) Math.sin(t * 38 + o.order) : 0;
            app.animal(o.kind, px(ox + shiver), py(oy), s, oa, gx, gy, open, breath + Math.max(-0.07f, Math.min(0.12f, o.give)));
        }
        d.near = 0; traced = false;
        if (!casting && (result == 0 || pile.hush && result == 2 && since < 2)) for (int n = 0; n < pile.world.bodies.size(); n++) { Body o = pile.world.bodies.get(n); if (o.kind < 0 || o.touchedGround) continue; if (o.woken >= 0 && held >= 0 && soothed.contains(o)) dream(o); else if (o.woken >= 0) path(o, o.leap, 1); else if (held >= 0 && peekers.contains(o)) path(o, ways.get(peekers.indexOf(o)), 0.6f); else if (o.asleep) dream(o); }
    }

    /** The sleepers that the animal in hand would wake if let go here, the way each would go, and what is being worked out. */
    private boolean peeking;
    private ArrayList<Body> peekers = new ArrayList<Body>();
    private ArrayList<Integer> ways = new ArrayList<Integer>();
    private Pile.Forecast forecast;
    private float castX, castY, castA, restX = 99, restY, restA;
    /** A few steps in each frame, so that the finger is never held up. */
    private void foresee() {
        if (forecast == null) { forecast = new Pile.Forecast(pile, held, hx, hy, ha); castX = hx; castY = hy; castA = ha; }
        if (!forecast.run(20)) return;
        ArrayList<Integer> w = new ArrayList<Integer>(); ArrayList<Body> who = forecast.woken(w), calm = forecast.calmed(); forecast = null;
        // The pile sways a little by itself: while the finger rests, one that may wake stays warned, so that nothing blinks.
        if (Math.abs(castX - restX) + Math.abs(castY - restY) + Math.abs(castA - restA) > 0.06f) { restX = castX; restY = castY; restA = castA; peekers.clear(); ways.clear(); soothed.clear(); }
        for (Body b : calm) if (!soothed.contains(b)) soothed.add(b);
        for (int i = 0; i < who.size(); i++) if (!peekers.contains(who.get(i))) { peekers.add(who.get(i)); ways.add(w.get(i)); }
    }
    /** Those awake that the animal in hand would calm if let go here. */
    private final ArrayList<Body> soothed = new ArrayList<Body>();
    private void blind() { soothed.clear(); peeking = false; peekers.clear(); ways.clear(); forecast = null; restX = 99; }
    /** Where those awake would go if they jumped now: worked out once a turn, for each by its place in line. */
    private boolean traced;
    private float tracedAt;
    private final HashMap<Integer, float[]> leaps = new HashMap<Integer, float[]>();
    private int gentle;
    private float dt0;
    private void wokeAt(Body b) { for (int i = 0; i < 5; i++) bits.burst(px(b.x), py(b.y) + 0.4f * u, u, 2, 1.8f, false); }

    /** Where one that is awake will jump: an arc of dots running outwards; paler while it is only about to be woken. */
    private void path(Body o, int way, float strong) {
        int key = o.order * 2 + (way > 0 ? 1 : 0); float[] w = leaps.get(key);
        if (!traced && (w == null || Math.abs(w[0] - o.x) + Math.abs(w[1] - o.y) > 0.12f || pile.phase == Pile.MOVING && t - tracedAt > 0.2f)) { traced = true; tracedAt = t; w = pile.way(o, way); leaps.put(key, w); }
        if (w == null) return;
        float r = o.shape.reach, y0 = 0.55f * r + 0.15f;
        // One that is hemmed in gets a short trail of few dots.
        float far = 0;
        for (int i = 2; i < w.length; i += 2) far += Math.abs(w[i] - w[i - 2]) + Math.abs(w[i + 1] - w[i - 1]);
        int dots = Math.max(2, Math.min(6, Math.round(far / 0.28f)));
        for (int i = 0; i < dots; i++) {
            float q = (i + t * 1.5f % 1) / dots, at = q * (w.length / 2 - 1.01f); int n = (int) at; float f = at - n;
            float x = w[2 * n] + (w[2 * n + 2] - w[2 * n]) * f, y = w[2 * n + 1] + (w[2 * n + 3] - w[2 * n + 1]) * f + y0;
            float a = Math.min(1, 6 * q) * Math.min(1, 5 * (1 - q)) * strong, z = (0.07f + 0.055f * q) * u * Math.max(0.75f, zoom);
            d.bead(px(x), py(y), z * 1.38f, 0xfdf3dc, a);
            d.bead(px(x), py(y), z, 0x7a2f8f, a);
        }
    }
    /** Now and then a letter rises from a sleeper, each in its own time. */
    private void dream(Body o) {
        float q = (t * 0.42f + o.order * 0.37f) % 1.6f;
        if (q > 1) return;
        float a = Math.min(1, 5 * q) * Math.min(1, 3 * (1 - q)), z = (0.22f + 0.22f * q) * u;
        if (q < dt0 * 0.42f && (int) (t * 0.42f / 1.6f + o.order) % 3 == 0 && mine() && held < 0) app.sound.snore(Math.max(-1, Math.min(1, o.x / 3)));
        d.alpha = 0.9f * a;
        d.prop("t_Z", 0, px(o.x) + (0.25f + 0.28f * q + 0.06f * (float) Math.sin(q * 9)) * u, py(o.y + 0.55f * o.shape.reach) + (0.12f + 0.75f * q) * u, z * 1.6f, 0.2f * (float) Math.sin(q * 7));
        d.plainLook();
    }

    private void inHand(float lookX, float lookY, boolean casting) {
        if (held < 0) return;
        float s = u * (zoom + (TRAY - zoom) * (1 - ease(grown))), x = px(hx), y = py(hy);
        Kind k = app.art.kinds[held];
        // The string is tied above the middle of its weight, so that the face stays free.
        float c = (float) Math.cos(ha), i = (float) Math.sin(ha), best = 0, bx = 0;
        for (float[] p : k.shape.piece) for (int q = 0, o = p.length - 2; q < p.length; o = q, q += 2) {
            float x0 = c * p[o] - i * p[o + 1], y0 = i * p[o] + c * p[o + 1], x1 = c * p[q] - i * p[q + 1], y1 = i * p[q] + c * p[q + 1];
            if (x0 > 0 != x1 > 0) best = Math.max(best, y0 + (y1 - y0) * -x0 / (x1 - x0));
        }
        if (!casting) {
            // Hung on a string with a bow in the colour of the one who holds it.
            d.cord(x + bx * s, y + best * s, x + bx * s * 0.6f, app.h + u, 0.045f * u, 0xf3ead2, 1);
        }
        app.animal(held, x, y, s, ha, lookX, lookY, 0.9f, 0.025f * (float) Math.sin(t * 5));
        if (!casting) d.prop("bow", Math.min(2, pile.turn), x + bx * s, y + best * s + 0.10f * u, 0.52f * u, 0.12f * (float) Math.sin(t * 3));
    }

    private void draw(float dt) {
        float f = Math.min(1, acc / World.STEP), lookX = NO, lookY = NO;
        if (held >= 0) { lookX = px(hx); lookY = py(hy); }
        else if (pile.phase == Pile.MOVING && !pile.world.bodies.isEmpty()) { Body b = pile.world.bodies.get(pile.world.bodies.size() - 1); if (b.order == pile.last()) { lookX = px(b.x); lookY = py(b.y); } }
        d.plainLook();
        d.cast(); stage(f, NO, NO, true); inHand(NO, NO, true); d.endCast();
        d.gl.bindTexture(2, 0);
        app.backdrop(stop.place, 0, 0.42f, 0.35f, 1);
        if (stop.kind == Road.BELL) ribbon(dt);
        stage(f, lookX, lookY, false);
        if (held >= 0 && ghost > baseTop() - 0.4f && hy - ghost > 0.12f) {
            // Where it would come down.
            d.alpha = 0.62f; d.mix = 0.12f; d.mixR = d.mixG = d.mixB = 1;
            Kind k = app.art.kinds[held];
            d.figure(k, app.save.coat(held), px(hx), py(ghost), u * zoom * k.scale, ha, false, k.shape.cx / k.scale, k.shape.cy / k.scale, 1, 1);
            d.plainLook();
        }
        if (held >= 0) sayings();
        d.near = 0.7f; inHand(NO, NO, false); d.near = 0;
        people(lookX, lookY);
        if (result == 0) offer();
        if (held < 0) sayings();
        bits.draw(d, dt, u);
        if (result != 0) finale(dt);
        coach(dt);
        float p = pressed == 0 ? 0.88f : 1;
        d.prop("back", 0, backX(), backY(), 0.92f * u * p, 0);
    }

    private void ribbon(float dt) {
        for (int i = 0; i < bell.length; i += 2) {
            // Each hangs on its own cord; once rung it is pulled up and away.
            float r = rung[i / 2]; if (r > 0) rung[i / 2] = r += dt;
            float up = Math.max(0, r - 1.1f), x = px(bell[i]), y = py(bell[i + 1]) + 0.86f * 0.92f * u + up * up * 14 * u, sw = r > 0 ? 0.5f * (float) Math.sin(r * 15) * Math.max(0, 1 - r * 0.7f) : 0.05f * (float) Math.sin(t * 1.7f + i);
            if (y > app.h + 2 * u) continue;
            d.cord(x, y - 0.06f * u, x, app.h + u, 0.05f * u, 0xe0412f, 1);
            d.figure(app.art.kind("bell"), 0, x, y, 0.86f * u, sw, false, 0, 0.92f, 1, 1);
        }
        if (bell.length > 0) return;
        ribbonSwing = Math.max(0, ribbonSwing - dt * 0.3f);
        float y = py(ribbonAt), sag = 0.10f * u, ox = 0, oy = y;
        for (int i = 0; i <= 24; i++) { float q = i / 24f, x = app.w * q, yy = y + sag * (float) Math.cos(q * 6.283f) - sag + ribbonSwing * 0.12f * u * (float) Math.sin(q * 12.6f) * (float) Math.sin(t * 17); if (i > 0) d.cord(ox, oy, x, yy, 0.07f * u, 0xe0412f, 1); ox = x; oy = yy; }
        for (int i = -1; i <= 1; i += 2) {
            float sw = ribbonSwing * 0.5f * (float) Math.sin(t * 15 + i) + 0.03f * (float) Math.sin(t * 1.7f + i), x = cx + i * 2.75f * u;
            app.d.figure(app.art.kind("bell"), 0, x, y - 0.08f * u, 0.86f * u, sw, false, 0, 0.92f, 1, 1);
        }
    }

    private void people(float lookX, float lookY) {
        if (drill != null) for (int i = 0; i < drill.need; i++) {
            // One star for each time it worked.
            float x = cx + (i - (drill.need - 1) / 2f) * 0.62f * u, y = seatRow() + 0.32f * u;
            if (i >= drill.got) { d.mix = 0.78f; d.mixR = 0.16f; d.mixG = 0.10f; d.mixB = 0.12f; }
            d.prop("star", 0, x, y, 0.52f * u * (i == drill.got - 1 ? 1 + 0.35f * Math.max(0, Math.min(1, pause)) : 1), 0.05f * (float) Math.sin(t * 2 + i)); d.plainLook();
        }
        for (int i = 0; i < face.length && drill == null; i++) {
            float x = faceX(i);
            for (int n = 0; n < (again != null ? again.seats : pile.seats); n++) { d.smudge(seatX(i, n), seatRow() + 0.02f * u, 0.32f * u, 0.06f * u, 0.35f); float z = (face.length > 2 ? 0.60f : 0.70f) * u, y = seatRow() + 0.10f * u;
                // A pale rim, so that they show on a cloth of any colour.
                d.mix = 0.92f; d.mixR = 0.98f; d.mixG = 0.90f; d.mixB = 0.72f; d.prop("seat", Math.min(2, i), seatX(i, n), y, z * 1.10f, 0); d.plainLook();
                d.prop("seat", Math.min(2, i), seatX(i, n), y, z * 0.97f, 0); }
        }
        for (int i = 0; i < face.length; i++) face[i].draw(d, faceX(i), faceY(), (face.length > 2 ? 0.86f : 0.95f) * u, lookX, lookY);
        for (Fallen f : lost) {
            Kind k = app.art.kinds[f.kind];
            float e = ease(f.k), sz = u * (zoom + ((face.length > 2 ? 0.8f : 1) * SEAT / Math.max(0.9f, k.size * 0.42f) - zoom) * e), tx = seatX(f.side, f.seat) + (f.seat >= 3 ? (f.seat - 3) * 0.2f * u : 0), low = lowest(k, 0) * sz, ty = seatRow() + 0.15f * u - low + (f.seat >= 3 ? 0.22f * u : 0);
            float x = f.x0 + (tx - f.x0) * e, y = f.y0 + (ty - f.y0) * e + 2.0f * u * 4 * e * (1 - e) * 0.4f, a = f.a + (Math.round(f.a / 6.2832f) * 6.2832f - f.a) * e + 6.2832f * e;
            float dz = t * 3 + f.seat * 2;
            app.animal(f.kind, x, y, sz, a, f.k >= 1 ? x + (float) Math.cos(dz) * 50 : NO, y + (float) Math.sin(dz) * 50, f.k >= 1 ? 0.25f : 1.2f, 0);
        }
        for (int i = gone.size() - 1; i >= 0; i--) {
            float[] g = gone.get(i); float q = app.dt;
            g[5] -= 15 * q; g[1] += g[4] * u * q; g[2] += g[5] * u * q; g[3] += g[6] * q;
            app.animal((int) g[0], g[1], g[2], u * zoom, g[3], NO, NO, 1.2f, 0);
            if (g[2] < -2 * u) gone.remove(i);
        }
        // What is still to come, in line behind the player.
        if (listed()) for (int i = 0; i < bag.size(); i++) {
            Kind k = app.art.kinds[bag.get(i)]; float s = 0.36f * u, x = cx + (0.42f + i * Math.min(0.72f, 2.7f / Math.max(1, bag.size()))) * u, y = gy - 1.33f * u - lowest(k, 0) * s;
            d.smudge(x, gy - 1.32f * u, 0.3f * u, 0.05f * u, 0.3f); app.animal(bag.get(i), x, y, s, 0, NO, NO, 0.6f, 0);
        }
        if (stop.kind == Road.TALL) {
            number(score, cx + 0.95f * u, gy - 0.95f * u, 1.15f * u);
            if (bestBefore > 0) { d.prop("crown", 0, cx + 2.35f * u, gy - 0.52f * u, 0.5f * u, 0); number(Math.max(bestBefore, score), cx + 2.35f * u, gy - 1.12f * u, 0.7f * u); }
        }
    }

    private void number(int n, float x, float y, float size) {
        String s = Integer.toString(n);
        for (int i = 0; i < s.length(); i++) d.prop("n_" + s.charAt(i), 0, x + (i - (s.length() - 1) / 2f) * size * 0.66f, y, size, 0);
    }

    private static float highest(Kind k) { float y = -9; for (float[] p : k.shape.piece) for (int i = 1; i < p.length; i += 2) y = Math.max(y, p[i]); return y; }
    private static float lowest(Kind k, float a) {
        float c = (float) Math.cos(a), s = (float) Math.sin(a), y = 9;
        for (float[] p : k.shape.piece) for (int i = 0; i < p.length; i += 2) y = Math.min(y, s * p[i] + c * p[i + 1]);
        return y;
    }

    private void offer() {
        for (int i = 0; i < 3; i++) {
            float x = slotX(i), y = slotY();
            d.dim(0.72f + 0.28f * trayUp);
            d.smudge(x, y - 0.42f * u, 0.95f * u, 0.12f * u, 0.4f);
            d.figure(app.art.kind("stool"), 0, x, y - 0.50f * u, 1.62f * u, 0, false, 0, 0, 1, 0.8f);
            // The cushions take the colour of the one whose turn it is.
            d.prop("seat", Math.min(2, pile.turn), x, y + 0.03f * u, 1.36f * u, 0);
            y += 0.10f * u;
            if (tray[i] < 0 || held >= 0 && heldSlot == i) { d.plainLook(); continue; }
            Kind k = app.art.kinds[tray[i]];
            float p = Math.max(0, trayPop[i]), grow = p * (1 + 0.35f * (float) Math.sin(p * Math.PI)), s = TRAY * u * Math.max(0.01f, grow);
            // Turned, some would reach past their stool.
            s *= Math.min(1, 1.18f / k.shape.reach);
            float press = finger >= 0 && heldSlot == i && !lifted ? 0.05f : 0, hop = nod < 0.5f ? 0.35f * (float) Math.sin(nod * 6.283f) * (float) Math.sin(nod * 6.283f) : trayUp > 0.5f && finger < 0 ? Math.max(0, (float) Math.sin(t * 2.2f - i * 0.9f) - 0.86f) * 0.7f : 0;
            app.animal(tray[i], x, y + 0.02f * u - lowest(k, trayShown[i]) * s + hop * u * 0.6f, s, trayShown[i], NO, NO, (t * 0.8f + i * 1.3f) % 3.1f < 0.13f ? -1 : 0.62f, press - hop * 0.2f);
            d.plainLook();
        }
    }

    /** Two or three words, only while they are news, and a fingertip that shows the first move. */
    private void sayings() {
        if (result != 0 || drill != null || said != null || again != null) return;
        String w = null;
        if (stop.kind == Road.BELL && turnsTaken == 0) w = bell.length > 2 ? "Build up. Ring both bells." : bell.length == 0 ? "Build up to the ribbon." : "Build up to the bell.";
        if (stop.kind == Road.ALL && turnsTaken == 0) w = "Stack them all.";
        if (stop.kind == Road.SAVE && turnsTaken == 0) w = "Shh! Nobody may wake.";
        if (stop.index == 0 && mine()) w = held >= 0 && lifted && over ? turnsTaken < 3 ? "Let go!" : null : turnsTaken < 2 ? "Drag one up." : !turned && turnsTaken < 7 ? "Tap one to turn it." : null;
        if (stop.index == 1 && mine() && !turned && turnsTaken < 3 && held < 0) w = "Tap one to turn it.";
        if (peeking && held >= 0 && turnsTaken > 0 && gentle < 4 && stop.index >= 0 && stop.index < 5 && mine()) w = "Dots? One will wake. Lower it.";
        if (w == null) { hint = 0; return; }
        hint = Math.min(1, hint + app.dt * 4);
        Say.card(d, w, cx, app.h - app.top - 1.42f * u, 0.44f * u, 4.0f * u, ease(hint), Say.PAPER);
        if (stop.index == 0 && turnsTaken == 0 && held < 0 && finger < 0) {
            float q = t * 0.55f % 1, e = ease(Math.min(1, q * 1.5f)), a = q < 0.08f ? q / 0.08f : q > 0.8f ? (1 - q) / 0.2f : 1, y0 = slotY() + 0.5f * u, y1 = py(2.6f), side = Math.min(1, Math.max(0, e * 2.2f - 0.9f)), x = slotX(2) + (cx - slotX(2)) * side * side * (3 - 2 * side);
            d.bead(x, y0 + (y1 - y0) * e, 0.24f * u, 0xfff6df, 0.85f * a);
        }
    }

    private float goTime() { return paid ? 2.3f : 1.3f; }
    private float shown = -1;
    private void finale(float dt) {
        if (since > 0.5f && since - dt <= 0.5f && result != 2) bits.shower(app.w, app.h, u, 130);
        boolean two = stop.kind == Road.TWO, win = result == 1 || two || record;
        // First the result; with something won it makes way, the prize comes down, and then it is named.
        float in = drop(since - (two ? 1.9f : 0.55f)), sy = app.h - app.top - 1.75f * u + (1 - in) * 3.5f * u;
        String w = record ? "w_record" : win ? "w_win" : "w_lose";
        if (paid && since > 1.35f) { float out = Math.min(1, (since - 1.35f) * 4); sy += out * out * 3.5f * u; }
        if (paid && since > 2.35f) { w = stop.prize == Road.COAT ? "w_coat" : stop.prize == Road.HEAD ? "w_head" : "w_new"; sy = app.h - app.top - 1.75f * u + (1 - drop(since - 2.35f)) * 3.5f * u; }
        float from = two ? 1.1f : 1.55f;
        if ((paid || two) && since > from) {
            // The prize, or the winner of two, comes down on a string of its own.
            float e = drop((since - from) * 0.55f), sw = 0.10f * (float) Math.sin(t * 2.4f) * (1.6f - e);
            if (shown < 0) { shown = 0; if (paid) app.sound.prize(); }
            shown += dt;
            // It stands on a little plank, and there is room above it up to the words.
            float shelf = app.h - app.top - (stop.prize == Road.ANIMAL && app.art.kinds[stop.prizeId].habit == Kind.STICK ? 4.4f : 5.45f) * u + (1 - e) * 6 * u, tall = 3.0f * u, tip = sw * 0.4f;
            Kind a = two || stop.prize == Road.HEAD ? null : app.art.kinds[stop.prizeId];
            int coat = stop.prize == Road.COAT ? 1 : 0;
            float turn = (shown - 1.0f) % 3.0f;
            float[] m = a == null || coat == 1 ? new float[3] : App.act(a, turn);
            boolean stuck = a != null && a.habit == Kind.STICK;
            if (stuck) tip += m[2];
            d.cord(cx, shelf, cx, app.h + u, 0.05f * u, 0xf3ead2, 1);
            d.figure(app.art.kind("saw"), 0, cx, shelf - 0.10f * u, 0.64f * u, tip, false, 0, 0, 1, 1.1f);
            if (a == null) {
                if (prizeFace == null) prizeFace = new Face(two ? face[1 - Math.max(0, pile.loser)].kind : app.art.kind(Road.HEAD_NAME[stop.prizeId]), 3);
                prizeFace.mood = Face.GLAD; prizeFace.crowned = two; prizeFace.tick(dt);
                prizeFace.draw(d, cx, shelf, (two ? 1.6f : 1.8f) * u, NO, NO);
            } else {
                float s = (a.habit == Kind.PRICK ? 0.72f : 1.12f) * u / a.shape.reach, foot = lowest(a, 0) * s, high = highest(a) * s - foot;
                if (coat == 0 && turn >= 0 && turn - dt < 0 && shown < 4.2f) Home.habitSound(app, a);
                // A leap never reaches the words.
                float leap = m[1] * s * Math.min(1, (tall - high) / (0.95f * s)), c = (float) Math.cos(tip), i = (float) Math.sin(tip), up = leap - foot;
                float ax = cx + m[0] * s * 0.8f - (stuck ? i * up : 0), ay = shelf + (stuck ? c * up : up), turned = stuck ? tip : tip + m[2];
                d.figure(a, coat, ax, ay, s * a.scale, turned, false, a.shape.cx / a.scale, a.shape.cy / a.scale, 1, 1);
                animalEyes(a, coat, ax, ay, s, turned);
                if (coat == 0) app.actMore(a, turn, cx, shelf - foot, s);
                if (coat == 1) d.prop("pot", 0, cx + 1.18f * u, shelf + 0.30f * u, 0.70f * u, 0);
            }
        }
        Kind k = app.art.kind(w);
        d.figure(k, 0, cx, sy, 4.3f * u / k.size, 0.025f * (float) Math.sin(t * 2.1f), false, k.x0 + k.size / 2, k.y0 + k.size * k.h / k.w / 2, 1, 1);
        if (since > goTime()) {
            float q = Math.min(1, (since - goTime()) * 4), z = q * (1 + 0.3f * (float) Math.sin(q * Math.PI)) * (pressed == 1 ? 0.9f : 1 + 0.03f * (float) Math.sin(t * 4));
            d.prop(result == 2 || stop.kind >= Road.TALL ? "again" : "next", 0, goX(), goY(), (advice != null ? 1.5f : 1.75f) * u * z, 0);
        }
    }
    /** Coming down fast and stopping softly, over a third of a second. */
    private static float drop(float s) { float q = Math.max(0, Math.min(1, s * 3.2f)); return 1 - (1 - q) * (1 - q); }
    private Face prizeFace;
    private void eyes(Kind k, float x, float y, float s, float a) {
        float c = (float) Math.cos(a), i = (float) Math.sin(a);
        for (int e = 0; e < k.lid.length; e++) { float ex = k.eye[3 * e] * s, ey = k.eye[3 * e + 1] * s; d.eye(x + c * ex - i * ey, y + i * ex + c * ey, k.eye[3 * e + 2] * s, 0, -0.1f, t % 2.9f < 0.13f ? -1 : 0.62f, k.lid[e], a, d.shown(k, 0)); }
    }
    private void animalEyes(Kind k, int coat, float x, float y, float s, float a) {
        float c = (float) Math.cos(a), i = (float) Math.sin(a), z = s * k.scale;
        for (int e = 0; e < k.lid.length; e++) { float ex = (k.eye[3 * e] - k.shape.cx / k.scale) * z, ey = (k.eye[3 * e + 1] - k.shape.cy / k.scale) * z; d.eye(x + c * ex - i * ey, y + i * ex + c * ey, k.eye[3 * e + 2] * z, 0.1f, 0, t % 2.9f < 0.13f ? -1 : 0.7f, App.lidOf(k, coat, e), a, d.shown(k, coat)); }
    }


    // ---- The coach -----------------------------------------------------------------------------------------------

    /** Where the coach has a say: lessons, matches against rivals and tasks. */
    private boolean coached() { return stop.kind != Road.TWO && stop.kind != Road.TALL; }
    private String said, advice, tally;
    private float sayFor, sayIn, pause, dropX, dropA, tilt, pop = 1;
    private int fellBefore, calmedNow, leaptNow, wokeNow, mover, adviceFor = -1, looks;
    private boolean summed;
    /** False when a sleeping pile was lost by waking one, not by a fall. */
    private boolean fellOnly = true;
    /** The drop on its way, one whose reason is about to be told, and all that let something fall. */
    private Why why, pending;
    private float pendingFor;
    private final ArrayList<Why> told = new ArrayList<Why>();

    private void coachSays(String s, float seconds) { said = s; sayFor = seconds; sayIn = 0; }

    private void study(final Why w) {
        why = w;
        Thread s = new Thread(new Runnable() { public void run() { w.study(); } }, "why"); s.setDaemon(true); s.start();
        if (app.art.wait) try { s.join(); } catch (InterruptedException e) { }
    }

    /** Tells why something fell, once it is known; a reason that is still new, or that keeps coming, is shown again slowly. */
    private void reasons() {
        if (pending == null || again != null) return;
        if (!pending.done && (pendingFor += app.dt) < 2.5f) return;
        Why w = pending; pending = null; pendingFor = 0;
        if (ending != 0 && stop.kind == Road.SAVE && wokeNow > 0) { fellOnly = false; coachSays("One woke up!", 2.2f); return; }
        if (!w.done || w.lost == 0) return;
        told.add(w);
        if (!app.save.coach()) return;
        // In the very first match there is enough to look at.
        if (stop.index == 0 && w.mover != 0 && ending == 0) return;
        String rival = w.mover == 0 || solo ? null : Why.name(stop, w.mover);
        coachSays(w.words(rival), 2.8f);
        if (w.mover != 0 || !w.known || w.reason == Why.LUCK || looks >= 2) return;
        int seen = app.save.get("why" + w.reason, 0), same = 0;
        for (Why o : told) if (o.mover == 0 && o.reason == w.reason) same++;
        if (seen >= (ending != 0 ? 4 : 2) && same < 2) return;
        app.save.set("why" + w.reason, seen + 1); looks++;
        again = new Again(w, pile.seats);
    }

    /** A drop shown again: slowly until the moment that decided it, then the same animal in a place where all would have stayed. */
    private static final class Again { final Why w; Pile p; int step; float t, acc, hold; boolean better; final int seats; Again(Why w, int seats) { this.w = w; this.seats = seats; p = w.before.copy(); p.seats = 99; p.hush = false; p.drop(w.kind, w.x, w.y, w.a); } }
    private Again again;
    private void endLook() { if (again == null) return; again = null; said = null; leaps.clear(); }
    private void lookAgain(float dt) {
        Again g = again; g.t += dt;
        if (g.t < 0.35f) return;
        if (g.hold > 0) { g.hold -= dt; return; }
        // Quickly through the waiting, slowly near the moment that counts.
        g.acc += dt * (g.better ? g.step > 60 ? 2 : 1 : g.step < 45 && g.step < g.w.key - 45 ? 1 : g.step < g.w.key - 45 ? 4 : 0.5f);
        while (g.acc >= World.STEP) {
            g.acc -= World.STEP; g.step++;
            for (Body b : g.p.world.bodies) { b.ox = b.x; b.oy = b.y; b.oa = b.a; }
            g.p.step(); g.p.down.clear();
            if (!g.better && g.step == g.w.key) { g.hold = 0.9f; g.acc = 0; return; }
            if (!g.better && (g.step > g.w.key + 60 || g.p.phase == Pile.READY)) {
                g.better = true; g.step = 0; g.t = 0; g.acc = 0; leaps.clear();
                g.p = g.w.before.copy(); g.p.seats = 99; g.p.drop(g.w.betterKind, g.w.betterX, g.w.betterY, g.w.betterA);
                coachSays(g.w.better(), 9); return;
            }
            if (g.better && (g.p.phase == Pile.READY || g.step > 200)) { if (g.step < 1000) { g.step = 1000; g.hold = 1.0f; return; } endLook(); return; }
        }
    }

    /** For checks: every drop whose reason was studied, with what really happened. */
    public final ArrayList<Why> all = new ArrayList<Why>(); public final ArrayList<Integer> really = new ArrayList<Integer>();
    /** What decided the match, and the one thing that would have helped most, with the lesson for it. Never the same twice running. */
    private void sum() {
        summed = true;
        if (why != null) { told.add(why); why = null; }
        if (pending != null && !told.contains(pending)) { told.add(pending); pending = null; }
        int[] mine = new int[Why.COUNT]; int lost = 0, woke = 0; String who = null;
        for (Why w : told) if (w.done && w.lost > 0) { if (w.mover == 0) { mine[w.reason] += w.lost; lost += w.lost; } else if (w.reason == Why.JUMP && w.waker == 0) { woke++; who = Why.name(stop, w.mover); } }
        // One can also slide off by itself, after its turn. More than there are cushions for are not counted, only named.
        int late = pile.fallen[0] - lost, all = pile.fallen[0]; boolean count = all > 1 && all <= pile.seats && late >= 0;
        StringBuilder s = new StringBuilder(); for (int i = 1; i < mine.length; i++) if (mine[i] > 0) s.append("\n").append(Why.count(i)).append(count ? ": " + mine[i] : "");
        if (late > 0) s.append("\nslid off later").append(count ? ": " + late : "");
        tally = s.length() > 0 ? "Why yours fell:" + s : null;
        if (!app.save.coach()) { tally = null; return; }
        if (result == 1) {
            if (solo) return;
            advice = woke > 0 ? "You woke " + (woke == 1 ? "one" : woke + "") + " up for " + who + ". That helped you win!" : all == 0 ? "You let nothing fall. Well built!" : Why.name(stop, Math.max(1, pile.loser)) + " fell apart first. Try waking one for them next time.";
            if (woke == 0 && all > 0) adviceFor = Drill.WAKE;
            return;
        }
        if (result != 2) return;
        if (stop.kind == Road.SAVE && !fellOnly) { advice = dropLow ? "Low, but one woke up. Try another spot." : "Lower it until no dots show. Then let go."; adviceFor = Drill.SOFT; return; }
        if (stop.kind == Road.BELL && all == 0) { advice = bell.length == 0 ? "Build higher, up to the ribbon." : "Build right under the bell."; return; }
        int most = Why.LUCK; for (int i = 1; i < Why.LUCK; i++) if (mine[i] > (most == Why.LUCK ? 0 : mine[most])) most = i;
        // Filling the high side is no help where the pile was level or it was done.
        boolean level = false; for (Why w : told) if (w.done && w.lost > 0 && w.mover == 0 && w.reason == Why.FALL && !w.wrongSide()) level = true;
        boolean turns = false; for (Why w : told) turns |= w.done && w.mover == 0 && w.reason == Why.SLID && w.turns;
        // The same thing may have to be said again, but in other words.
        int before = app.save.get("advised", -1), way = before == most * 2 ? 1 : 0;
        app.save.set("advised", most * 2 + way);
        advice = Why.advice(most, way, solo, level, turns); adviceFor = most == Why.FALL && level || most == Why.SLID && !turns ? -1 : most == Why.LUCK && !solo ? Drill.WAKE : Why.lesson(most);
    }

    /** A new pile of the lesson. */
    private void round() {
        Drill.Pose p = drill.pose(); pile = p.pile(app.art.kinds); pile.listener = this;
        for (int i = 0; i < 3; i++) { tray[i] = p.tray[i]; trayTurn[i] = trayShown[i] = 0; trayPop[i] = -0.12f * i; }
        leaps.clear(); blind(); pop = 0; held = -1; finger = second = -1; plan = null; thought = null; pause = 0;
    }
    private void judged() {
        if (mover == 0) {
            drill.judge(pile.fallen[0] - fellBefore, calmedNow, leaptNow, wokeNow, pile.awake(), dropX, dropA, tilt, pile.world.base.body.a, dropLow);
            coachSays(drill.word, 2.6f);
            face[0].feel(drill.good ? Face.GLAD : Face.SULK, 1.8f); if (drill.good) { face[1].feel(Face.GLAD, 2); app.sound.good(); } else app.sound.no();
            if (drill.reply) { think = -1.2f; plan = null; thought = null; act = 0; hurry = false; return; }
            pause = drill.good ? 2.0f : 2.3f;
        } else {
            boolean fell = pile.fallen[1] > fellBefore;
            coachSays(fell ? "I left it awake, so I lost one." : leaptNow > 0 ? "It jumped on my turn!" : "Lucky me, it stayed calm.", 2.6f); if (fell) face[1].feel(Face.SULK, 2);
            pause = 2.6f;
        }
    }
    private void lesson(float dt) {
        drill.spent += dt; pop = Math.min(1, pop + dt * 3.4f);
        if (pause <= 0) return;
        float was = pause; pause -= dt;
        if (pause > 0) return;
        if (drill.done()) leave();
        else if (drill.spent > 90 && !parting) { parting = true; pause = 2.6f; coachSays("Good try! Play it again when you like.", 2.6f); }
        else if (parting) leave(); else round();
    }
    /** On to the match this lesson came before, or back to the coach's page. */
    private boolean dropLow, parting, homeward; private int homeTo;
    private void seen() { app.save.set("taught" + drill.kind, drill.done() || app.save.learnt(drill.kind) ? 2 : 1); }
    private void leave() { seen(); pause = 9; if (homeward) app.home(homeTo); else if (then != null) app.play(then); else app.school(stop.place); }

    /** The coach's card, the coach in the corner, and in a lesson the fingertip that shows the way. */
    private void coach(float dt) {
        if (!coached()) return;
        float cy = app.h - app.top - 1.42f * u; boolean on = app.save.coach() || drill != null;
        if (result != 0) {
            if (since > 0.4f && !summed) sum();
            // Above the pile, below the banner: why the player's own animals fell.
            if (tally != null && since > goTime()) Say.card(d, tally, cx, app.h - app.top - 3.15f * u, 0.32f * u, 4.6f * u, Math.min(1, (since - goTime()) * 3), Say.PAPER);
            if (advice != null) { float in = Math.min(1, (since - goTime() + 0.3f) * 3), w = goX() - 1.0f * u; if (in > 0) {
                Say.card(d, advice, 1.05f * u + (w - 0.95f * u) / 2, goY() + (adviceFor >= 0 ? 0.28f * u : 0), 0.34f * u, w - 1.15f * u, in, Say.PAPER);
                if (adviceFor >= 0) Say.card(d, "Show me", 1.05f * u + (w - 0.95f * u) / 2, goY() - 0.72f * u, 0.36f * u * (pressed == 4 ? 0.93f : 1), 3 * u, in, Say.GREEN);
                owl(0.52f * u, goY() - 0.35f * u, 0.80f * u, on, in); } }
            return;
        }
        if (drill == null) owl(app.w - backX(), backY() - 0.36f * u, 0.62f * u * (pressed == 2 ? 0.88f : 1), on, 1);
        else d.prop("next", 0, app.w - backX(), backY(), 0.92f * u * (pressed == 3 ? 0.88f : 1), 0);
        String s = said; float in = sayIn;
        if (s == null && drill != null && again == null) { s = pause > 0 ? null : drill.task(pile.phase == Pile.READY && pile.turn == 0); if (s != null && !s.equals(lastTask)) { lastTask = s; taskIn = 0; } taskIn = Math.min(1, taskIn + dt * 4); in = taskIn; }
        if (s != null) Say.card(d, s, cx, cy, 0.42f * u, 4.0f * u, in, said != null && drill != null && drill.good && mover == 0 ? Say.GREEN : Say.PAPER);
        if (again != null) Say.card(d, again.better ? "Better. Tap to go on." : "Look again. Tap to go on.", cx, cy - 1.02f * u, 0.28f * u, 5 * u, Math.min(1, again.t * 4), again.better ? Say.GREEN : Say.PAPER);
        if (drill != null && drill.helped() && mine() && held < 0 && finger < 0 && pop >= 1) {
            Drill.Pose p = drill.pose(); float a = (float) (-p.taps * Math.PI / 4); Shape k = app.art.kinds[p.tray[p.slot]].shape; float y = pile.world.landing(k, p.x, pile.top() + k.reach + 0.3f, a) + p.lift;
            if (Math.abs(Math.IEEEremainder(trayTurn[p.slot] - a, 2 * Math.PI)) > 0.1) {
                // Tap, tap: that turns it.
                float q = t * 1.5f % 1, press = q < 0.35f ? (float) Math.sin(q / 0.35f * Math.PI) : 0;
                d.bead(slotX(p.slot) + 0.35f * u, slotY() + (0.25f - 0.14f * press) * u, (0.24f - 0.05f * press) * u, 0xfff6df, 0.55f + 0.35f * press); return;
            }
            fingertip(slotX(p.slot), slotY() + 0.5f * u, px(p.x), py(y));
        }
    }
    String advice() { return advice; }
    String tally() { return tally; }
    private String lastTask; private float taskIn;
    private void fingertip(float x0, float y0, float x1, float y1) {
        float q = t * 0.5f % 1, e = ease(Math.min(1, q * 1.5f)), a = q < 0.08f ? q / 0.08f : q > 0.8f ? (1 - q) / 0.2f : 1, side = Math.min(1, Math.max(0, e * 2.2f - 0.9f));
        for (int i = 0; i < 10; i++) { float f = i / 10f; if (f > e) break; float s = Math.min(1, Math.max(0, f * 2.2f - 0.9f)); d.bead(x0 + (x1 - x0) * s * s * (3 - 2 * s), y0 + (y1 - y0) * f, 0.06f * u, 0xfff6df, 0.55f * a); }
        d.bead(x0 + (x1 - x0) * side * side * (3 - 2 * side), y0 + (y1 - y0) * e, 0.24f * u, 0xfff6df, 0.9f * a);
    }
    /** The owl: awake it helps, asleep it is quiet. */
    private void owl(float x, float y, float s, boolean awake, float a) { App.owl(app, x, y, s, awake, a, t); }

    // ---- For checks ----------------------------------------------------------------------------------------------

    String where() { return "match " + stop.index + " turn " + pile.turn + " phase " + pile.phase + " up " + pile.height() + " fallen " + pile.fallen[0] + "," + pile.fallen[1] + "," + pile.fallen[2] + " result " + result + " held " + held; }
    public void win() { end(stop.kind == Road.TWO ? 3 : 1); }
    public boolean mayPlay() { return mine() && held < 0; }
    public int[] offered() { return tray.clone(); }
    public float turnOf(int slot) { return trayTurn[slot]; }
    /** The screen place (y down) of a slot, and the finger place that puts an animal at x, y on the stage. */
    public float[] slot(int i) { return new float[]{slotX(i), app.h - slotY() - 0.5f * u}; }
    public float[] aim(float x, float y) { return new float[]{px(x), app.h - (py(y) - 1.25f * u)}; }
    public float[] go() { return new float[]{goX(), app.h - goY()}; }
}
