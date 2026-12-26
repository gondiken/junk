package tide.game;

import java.util.ArrayList;
import tide.audio.Sound;
import tide.gfx.*;
import tide.sim.*;

/** A match on the screen: picking and placing by touch, the battles, and what follows them. */
final class Play {
    private static final int DRAFT = 0, BATTLE = 1, AFTER = 2, OVER = 3;
    private static final int INK = App.INK, SOFT = App.SOFT, PAPER = App.PAPER, RED = App.RED, GOLD = App.GOLD, DARK = App.DARK;
    private static final float[] GROWN = {1, 1.17f, 1.5f, 1.8f};
    private static final float[] RATE = {1.35f, 2.6f, 4.8f};

    private final App a;
    private final Ui ui;
    final Match m;
    private final Shore.Keeper keeper;
    private final int puzzle, level, shore;
    private final boolean friendly;
    /** A lesson of the coach and which of its positions this is, or a round of an own match to be tried once more. */
    private Lesson lesson;
    private int step, misses;
    private Lesson.Step task;
    /** After a lesson: the match it was offered before, or null when it was opened from the list. */
    private Shore.Keeper then;
    private int thenLevel;

    private int state = DRAFT;
    private float stateT;
    private Battle battle;
    private float acc;
    private boolean paused;
    private boolean gift, solvedNow;
    private final ArrayList<Match> history = new ArrayList<Match>();
    private float shake;

    // Where things are on the screen, in interface points.
    private float cardY, trayY, fieldTop, fieldBottom;
    private static final float CARD_H = 108, GAP = 7, FOE_W = 54, FOE_H = 62;

    // Touch: a card or a group under the finger, and the place below it.
    private int card = -1, group = -1, over = -1;
    private float fx, fy, sx, sy, pressT;
    private int pressed = -1, pressedCoat;
    private boolean moved;
    /** How far each hand is raised: 1 while it is that side's turn. The near one also sinks away before a battle. */
    private final float[] up = {0, 0};
    private float sunk = 1, slim;
    private final float[] pop = new float[Board.SLOTS * 2];

    private volatile Match thought;
    private volatile int[] answer;
    private volatile boolean arranged;
    private boolean thinking;
    private float thinkT;
    /** Lets checks run without a second thread. */
    static boolean inline;

    private final Creatures.State st = new Creatures.State();
    private final float[] p2 = new float[2];

    Play(App app, Shore.Keeper k, int level, int shore, boolean friendly, int[] charms) {
        this(app, k, -1, level, shore, friendly, new Match(app.save.line, k.line, charms, k.charms, friendly ? Shore.HAND : k.size()));
    }

    Play(App app, int puzzle) {
        this(app, null, puzzle, 0, puzzle * 5 % 8, false, new Puzzle(puzzle).match());
    }

    /** One position of a lesson. */
    Play(App app, Lesson l, int step, int misses, Shore.Keeper then, int thenLevel) {
        this(app, null, -1, 2, (l.from + step) % 8, false, l.steps[step].match());
        lesson = l;
        task = l.steps[step];
        this.step = step;
        this.misses = misses;
        this.then = then;
        this.thenLevel = thenLevel;
        layout();
    }

    /** A lost round once more, against everything the other side had in it, with only the last card still to play. */
    private Play(App app, Match m, Lesson.Step t, int misses, Shore.Keeper then, int thenLevel, int shore) {
        this(app, null, -1, 2, shore, false, m);
        task = t;
        this.misses = misses;
        this.then = then;
        this.thenLevel = thenLevel;
        layout();
    }

    /** Anything that is not a match with a keeper: a puzzle, a lesson, a round once more. */
    private boolean set() { return puzzle >= 0 || task != null; }

    private Play(App app, Shore.Keeper k, int puzzle, int level, int shore, boolean friendly, Match m) {
        a = app;
        ui = app.ui;
        keeper = k;
        this.puzzle = puzzle;
        this.level = level;
        this.shore = shore;
        this.friendly = friendly;
        this.m = m;
        a.world.shore = shore;
        a.sound.place = shore;
        for (int i = 0; i < pop.length; i++) pop[i] = 1;
        layout();
    }

    void resumed() {
        if (m.phase == Match.DONE) throw new IllegalStateException();
    }

    /** Remembers an unfinished match. */
    void keep() {
        if (set()) return;
        a.save.resume = state == OVER || m.phase == Match.DONE ? "" : keeper.index + "," + level + "," + shore + "," + (friendly ? 1 : 0) + "|" + Save.ints(m.charms[0]) + "|" + m.write();
    }

    /** Finds a camera distance at which the whole field fits between the two card rows. */
    void layout() {
        ui.begin(a.pw, a.ph);
        float h = ui.h;
        cardY = h - a.bottom - CARD_H - 4;
        trayY = cardY - 14;
        fieldTop = a.top + (task != null ? theirsAt() + 38 : 112);
        fieldBottom = trayY - 2;
        Camera c = a.world.cam;
        float aspect = a.pw / (float) a.ph;
        for (float d = 16; d < 60; d += 0.25f) {
            c.shift = 0;
            aim(c, d, aspect);
            c.project(5.0f, 0, 4.4f, p2);
            float wide = p2[0];
            c.project(0, 0, 5.6f, p2);
            float low = p2[1];
            c.project(0, 1.0f, -5.5f, p2);
            float high = p2[1];
            dist = d;
            float want = (fieldBottom - fieldTop) / h * 2, centre = 1 - (fieldTop + fieldBottom) / h;
            shift = centre - (low + high) / 2;
            if (wide <= 1 && high - low <= want) break;
        }
    }

    private float dist, shift;
    private static final float PITCH = 0.82f;

    private void aim(Camera c, float d, float aspect) { c.look(0, 0, 0, d, PITCH, 0, 0.36f, aspect); }

    private void camera() {
        Camera c = a.world.cam;
        c.shift = shift + (shake > 0 ? (float) Math.sin(a.time * 60) * shake * 0.006f : 0);
        c.look(closeX, 0, closeZ, dist * close, PITCH, 0, 0.36f, a.pw / (float) a.ph);
    }

    /** Where the view rests and how near it is: during a battle it draws in, without haste, on those who still stand. */
    private float close = 1, closeX, closeZ;

    private void follow(float dt) {
        float k = 1, x = 0, z = 0;
        if (state == BATTLE && !battle.over) {
            float x0 = 9, x1 = -9, z0 = 9, z1 = -9;
            for (Unit[] t : battle.team)
                for (Unit u : t) {
                    if (!u.alive) continue;
                    x0 = Math.min(x0, u.x); x1 = Math.max(x1, u.x); z0 = Math.min(z0, u.z); z1 = Math.max(z1, u.z);
                }
            k = Math.max(0.7f, Math.min(1, Math.max((x1 - x0) / 2 + 2.3f, (z1 - z0) * 0.42f + 1.5f) / 4.9f));
            // Never so far to a side that the edge of the shore comes in.
            float free = 4.9f * (1 - k);
            x = Math.max(-free, Math.min(free, (x0 + x1) / 2));
            z = Math.max(-free, Math.min(free, (z0 + z1) / 2));
        } else if (state == BATTLE || state == OVER || state == AFTER && stateT < HOMING + (explains() ? 1.8f : 0)) return;
        float e = 1 - (float) Math.exp(-dt * (state == BATTLE ? 1.1f : 5));
        close += (k - close) * e;
        closeX += (x - closeX) * e;
        closeZ += (z - closeZ) * e;
    }

    // ---- Touch -------------------------------------------------------------------------------------------------------------

    private boolean mayPick() { return state == DRAFT && m.phase == Match.PICK && m.turn == 0 && !paused && a.detail < 0; }

    private boolean mayMove() { return state == DRAFT && !paused && a.detail < 0; }

    void down(float x, float y) {
        sx = fx = x; sy = fy = y;
        moved = false;
        over = pressed = -1;
        pressT = 0;
        if (!mayMove()) return;
        if (y > trayY && m.phase == Match.PICK) {
            int i = cardAt(x);
            if (i >= 0) {
                pressed = m.hand[0][i];
                pressedCoat = coatOf(0, pressed);
                if (mayPick() && m.canPlay(0, i)) {
                    card = i;
                    a.hear(Sound.LIFT);
                    a.tick(0.2f);
                }
            }
        } else if (y < fieldTop && y > a.top + 44 && puzzle < 0) {
            for (int i = 0; i < m.hand[1].length; i++) if (Math.abs(x - foeX(i)) < FOE_W / 2 + 2) { pressed = m.hand[1][i]; pressedCoat = 0; }
        } else if (y > fieldTop && y < trayY) {
            int s = slotAt(x, y, 46), t = farAt(x, y);
            if (s >= 0 && m.board[0].kind[s] >= 0) {
                group = s;
                pressed = m.board[0].kind[s];
                pressedCoat = coatOf(0, pressed);
                a.tick(0.2f);
            } else if (t >= 0) { pressed = m.board[1].kind[t]; pressedCoat = 0; }
        }
    }

    void move(float x, float y) {
        fx = x; fy = y;
        if (Math.abs(x - sx) + Math.abs(y - sy) > 9) { moved = true; pressed = -1; }
        if (moved && (card >= 0 || group >= 0)) aimAt();
    }

    /** Resting a finger on anyone tells everything about them. */
    private void press(float dt) {
        if (pressed < 0) return;
        pressT += dt;
        if (pressT < 0.45f) return;
        a.show(pressed, pressedCoat);
        a.tick(0.4f);
        pressed = card = group = over = -1;
        moved = true;
    }

    /** The place under what is being carried. It floats above the finger, so that the finger does not hide it. */
    private void aimAt() {
        int was = over;
        over = -1;
        int k = card >= 0 ? m.hand[0][card] : m.board[0].kind[group];
        if (fy < trayY + 30) {
            int s = slotAt(fx, fy - LIFT, 95);
            if (s >= 0 && (group >= 0 ? s != group && !(m.board[0].kind[s] == k && m.board[0].rank[s] == m.board[0].rank[group]) : m.board[0].canPlace(s, k))) over = s;
        }
        if (over >= 0 && over != was) a.tick(0.12f);
    }

    private static final float LIFT = 34;

    void up(float x, float y, boolean real) {
        fx = x; fy = y;
        int c = card, g = group, o = over;
        card = group = over = pressed = -1;
        if (!real || !mayMove() && state != AFTER || paused) return;
        if (state == AFTER) {
            // A tap goes on without waiting for the reason to be read.
            if (explains() && stateT > AWARD * 0.6f && stateT < HOMING + 1.8f) stateT = HOMING + 1.8f;
            return;
        }
        if (c >= 0) {
            if (moved && o >= 0) pick(c, o, false);
            else if (!moved) pick(c, m.board[0].natural(m.hand[0][c]), true);
            else a.hear(Sound.BACK);
            return;
        }
        if (g >= 0 && moved) {
            if (o < 0) return;
            m.board[0].swap(g, o);
            pop[g] = m.board[0].kind[g] >= 0 ? 0.4f : 1;
            pop[o] = 0.4f;
            a.hear(Sound.PLACE);
            a.tick(0.4f);
            tell(0, o);
            keep();
            return;
        }
        if (moved || y < fieldTop || y > trayY) return;
        int t = g >= 0 ? g : farAt(x, y) >= 0 ? Board.SLOTS + farAt(x, y) : -1;
        // Whoever is tapped does what they do.
        if (t >= Board.SLOTS) newest = t - Board.SLOTS;
        if (t >= 0) { a.hear(Sound.LIFT); a.tick(0.3f); tell(t / Board.SLOTS, t % Board.SLOTS); }
    }

    private float cardW() {
        int n = Math.max(1, m.hand[0].length);
        return Math.min(116, (388 - GAP * (n - 1)) / n);
    }

    private float cardX(int i) { return 200 + (i - (m.hand[0].length - 1) / 2f) * (cardW() + GAP); }

    private float foeX(int i) { return 200 + (i - (m.hand[1].length - 1) / 2f) * (FOE_W + 6); }

    private float foeY() { return a.top + (task != null ? theirsAt() : 80) + 7 * up[1]; }

    private int cardAt(float x) {
        for (int i = 0; i < m.hand[0].length; i++) if (!m.played[0][i] && Math.abs(x - cardX(i)) < (cardW() + GAP) / 2) return i;
        return -1;
    }

    /** Your nearest place to a point on the screen, or -1 when none is within this many points. */
    private int slotAt(float x, float y, float within) {
        int best = -1;
        for (int s = 0; s < Board.SLOTS; s++) {
            screen(Board.x(s), 0.15f, Board.z(s));
            float d = (float) Math.hypot(p2[0] - x, p2[1] - y);
            if (d < within) { within = d; best = s; }
        }
        return best;
    }

    private int farAt(float x, float y) {
        int best = -1;
        float w = 46;
        for (int s = 0; s < Board.SLOTS; s++) {
            if (m.board[1].kind[s] < 0) continue;
            screen(Board.x(s), 0.3f, -Board.z(s));
            float d = (float) Math.hypot(p2[0] - x, p2[1] - y);
            if (d < w) { w = d; best = s; }
        }
        return best;
    }

    private void screen(float x, float y, float z) {
        a.world.cam.project(x, y, z, p2);
        p2[0] = (p2[0] + 1) * 200;
        p2[1] = (1 - p2[1]) * ui.h / 2;
    }

    // ---- Picking -------------------------------------------------------------------------------------------------------------

    private void pick(int c, int slot, boolean fly) {
        int k = m.hand[0][c];
        history.add(m.copy());
        before = m.copy();
        m.pick(0, c, slot);
        if (fly) launch(0, slot, k, cardX(c), cardY + CARD_H * 0.5f, cardW());
        else arrive(0, slot);
        keep();
        a.store();
    }

    /** Cards on their way from a hand to the sand: kind, start, size, time; one for each place. */
    private final float[][] flight = new float[Board.SLOTS * 2][];

    private void launch(int side, int slot, int k, float x, float y, float size) {
        flight[side * Board.SLOTS + slot] = new float[]{k, x, y, size, 0};
        a.hear(Sound.SWISH);
    }

    private void arrive(int side, int slot) {
        int i = side * Board.SLOTS + slot;
        flight[i] = null;
        pop[i] = 0;
        boolean grow = m.board[side].rank[slot] > 1;
        if (side == 0) { a.hear(grow ? Sound.GROW : Sound.PLACE); a.tick(0.6f); }
        else a.sound.play(grow ? Sound.GROW : Sound.PLACE, 0.6f, 0, 0.85f);
        puff(Board.x(slot), side == 0 ? Board.z(slot) : -Board.z(slot), grow ? GOLD : crewOf(side));
        tell(side, slot);
    }

    private boolean flying() {
        for (float[] q : flight) if (q != null) return true;
        return false;
    }

    private void flights(float dt) {
        for (int i = 0; i < flight.length; i++) {
            float[] q = flight[i];
            if (q == null) continue;
            q[4] += dt / 0.34f;
            int side = i / Board.SLOTS, s = i % Board.SLOTS, k = (int) q[0];
            if (q[4] >= 1) { arrive(side, s); continue; }
            float t = q[4] * q[4] * (3 - 2 * q[4]);
            screen(Board.x(s), 0.4f, side == 0 ? Board.z(s) : -Board.z(s));
            float x = q[1] + (p2[0] - q[1]) * t, y = q[2] + (p2[1] - q[2]) * t - 26 * (float) Math.sin(t * Math.PI);
            a.troupe(k, coatOf(side, k), crewOf(side), x, y, q[3] + (72 - q[3]) * t, 0, 0, 9);
        }
    }

    private void takeBack() {
        m.set(history.remove(history.size() - 1));
        if (newest >= 0 && m.board[1].kind[newest] < 0) newest = -1;
        told = -1;
        thinking = false;
        thought = null;
        java.util.Arrays.fill(flight, null);
        a.hear(Sound.BACK);
        keep();
        a.store();
    }

    private void opponent(float dt) {
        if (state != DRAFT || flying() || m.phase == Match.PICK && m.turn != 1) return;
        if (m.phase == Match.PICK) {
            if (!thinking) {
                thinking = true;
                thinkT = 0;
                answer = null;
                final Match c = m.copy();
                thought = c;
                run(new Runnable() {
                    @Override
                    public void run() {
                        int[] r = Mind.choose(c, 1, level, keeper == null ? c.hand[1] : keeper.line);
                        if (thought == c) answer = r;
                    }
                });
            }
            thinkT += dt;
            int[] r = answer;
            if (r == null || thinkT < 1.0f) return;
            thinking = false;
            thought = null;
            int k = m.hand[1][r[0]];
            m.pick(1, r[0], r[1]);
            newest = r[1];
            launch(1, r[1], k, foeX(r[0]), foeY(), FOE_W);
            settled = false;
            keep();
        } else if (!settled) {
            // The strongest keepers have one last look at how everyone stands.
            if (level < 5 || set()) { settled = true; return; }
            if (!thinking) {
                thinking = true;
                arranged = false;
                final Match c = m.copy();
                thought = c;
                run(new Runnable() {
                    @Override
                    public void run() {
                        Mind.arrange(c, 1, 1);
                        if (thought == c) arranged = true;
                    }
                });
            }
            if (arranged) {
                for (int s = 0; s < Board.SLOTS; s++) if (thought.board[1].kind[s] >= 0 && thought.board[1].kind[s] != m.board[1].kind[s]) pop[Board.SLOTS + s] = 0.2f;
                m.board[1].set(thought.board[1]);
                thinking = false;
                thought = null;
                settled = true;
            }
        }
    }

    private boolean settled;

    private static void run(Runnable r) {
        if (inline) { r.run(); return; }
        Thread t = new Thread(r, "keeper");
        t.setPriority(Thread.NORM_PRIORITY - 1);
        t.start();
    }

    // ---- Battle ---------------------------------------------------------------------------------------------------------------

    private void begin() {
        state = BATTLE;
        stateT = 0;
        card = group = told = -1;
        history.clear();
        battle = m.battle();
        battle.watcher = watcher;
        for (float[] b : splat) b[4] = 0;
        acc = 0;
        a.sound.battle = true;
        a.hear(Sound.START);
        a.tick(0.6f);
    }

    private final float[] quiet = new float[Sound.COUNT];

    /** Plays an effect at a place, but never the same one twice at once. */
    private void hear(int id, float x, float gain, float rate) {
        if (quiet[id] > 0) return;
        quiet[id] = 0.045f;
        a.sound.play(id, gain, x / 5.5f, rate);
    }

    private final Battle.Watcher watcher = new Battle.Watcher() {
        @Override
        public void on(int e, Unit u, float x, float z, float v) {
            float low = 1 - 0.12f * (u.rank - 1) - (u.k.radius - 0.45f) * 0.35f;
            switch (e) {
                case Battle.HIT:
                    if (v > 3) {
                        hear(v > 150 ? Sound.PUNCH : Sound.THUMP, x, v > 150 ? 0.75f : Math.min(0.5f, 0.16f + v / 160), low);
                        spray(x, 0.4f, z, v > 100 ? 8 : 3, crewOf(u.side), v > 100 ? 0.09f : 0.06f, 1.9f, 0.4f, 2);
                        if (v > 45) splat(x + r(0.4f), z + r(0.4f), Math.min(0.4f, 0.07f + v / 900), crewOf(u.side));
                        if (v > 230) shake = Math.max(shake, 0.6f);
                    }
                    break;
                case Battle.FALL:
                    hear(Sound.REST, x, 0.45f, low);
                    spray(x, 0.3f, z, u.k.count > 3 ? 4 : 14, crewOf(u.side), 0.09f, 2.4f, 0.5f, 2);
                    splat(x, z, u.k.radius * 0.8f * GROWN[u.rank], crewOf(u.side));
                    break;
                case Battle.PUFF:
                    hear(Sound.PUFF, x, 0.8f, 1);
                    ring(x, z, v, 0.55f, ink());
                    spray(x, 0.4f, z, 26, ink(), 0.11f, 4.2f, 0.6f, 2);
                    for (int i = 0; i < 7; i++) splat(x + (float) Math.cos(i * 0.9) * v * 0.7f, z + (float) Math.sin(i * 0.9) * v * 0.7f, 0.12f + i % 3 * 0.06f, ink());
                    shake = Math.max(shake, 1);
                    a.tick(0.6f);
                    break;
                case Battle.SPARK: {
                    hear(Sound.SPARK, x, 0.5f, 1);
                    float dx = x - u.x, dz = z - u.z, ax = u.x, az = u.z, ay = 0.5f;
                    // A zigzag in five quick strokes.
                    for (int i = 1; i <= 5; i++) {
                        float t = i / 5f, j = i == 5 ? 0 : (i % 2 == 0 ? 0.3f : -0.3f), bx = u.x + dx * t - dz * j * 0.35f, bz = u.z + dz * t + dx * j * 0.35f;
                        line(ax, ay, az, bx, 0.5f, bz, 0.10f, GOLD, 0.26f);
                        ax = bx; az = bz;
                    }
                    break;
                }
                case Battle.MEND:
                    hear(Sound.MEND, x, 0.4f, 1);
                    for (int i = 0; i < 4; i++) add(x + r(0.35f), 0.3f, z + r(0.35f), 0, 0.9f, 0, 0.8f, 0.07f, GOLD, 2, 0);
                    break;
                case Battle.SHELL:
                    hear(Sound.SHELL, x, 0.5f, 1);
                    spray(x, 0.4f, z, 9, ink(), 0.08f, 2.4f, 0.5f, 2);
                    break;
                case Battle.BACK_UP:
                    hear(Sound.RISE, x, 0.6f, 1);
                    ring(x, z, 1.1f, 0.6f, GOLD);
                    break;
                case Battle.SPLASH:
                    hear(Sound.PLOP, x, 0.55f, 0.9f + r(0.08f));
                    ring(x, z, v, 0.4f, ink());
                    splat(x, z, 0.24f, ink());
                    spray(x, 0.1f, z, 9, ink(), 0.07f, 2.4f, 0.5f, 2);
                    break;
                case Battle.INK:
                    hear(Sound.INK, x, 0.55f, 1);
                    for (int i = 0; i < 12; i++) add(x + r(1.1f), 0.25f + r(0.2f), z + r(1.1f), r(0.3f), 0.1f, r(0.3f), 2.3f, 0.68f, CLOUD, 0, 0);
                    break;
                case Battle.PULL:
                    hear(Sound.SWISH, x, 0.7f, 1.2f);
                    line(u.x, 0.5f, u.z, x, 0.4f, z, 0.17f, crewOf(u.side), 0.4f);
                    break;
                case Battle.LAND:
                    hear(Sound.PLOP, x, 0.35f, 1.3f);
                    ring(x, z, 0.7f, 0.35f, ink());
                    break;
                case Battle.SHOOT:
                    if (v == Shot.BUBBLE) hear(Sound.SNAP, x, 0.24f, 1);
                    else if (v == Shot.JET) hear(Sound.SPIT, x, 0.55f, 1);
                    else if (v != Shot.PEBBLE) hear(Sound.POP, x, 0.16f, 1.1f);
                    break;
                case Battle.BLOCK:
                    // The shot glances off the raised claws.
                    hear(Sound.SNAP, x, 0.2f, 0.7f);
                    ring(x, z, u.k.radius * GROWN[u.rank] + 0.35f, 0.25f, ink());
                    for (int i = 0; i < 3; i++) add(x + r(0.4f), 0.7f, z + (u.side == 0 ? -0.5f : 0.5f), r(2.2f), 1.6f, (u.side == 0 ? -1 : 1) * 1.6f, 0.4f, 0.1f, crewOf(1 - u.side), 2, 3);
                    break;
                case Battle.PRICK:
                    line(u.x + (x - u.x) * 0.3f, 0.5f, u.z + (z - u.z) * 0.3f, x, 0.5f, z, 0.07f, ink(), 0.22f);
                    break;
                case Battle.STING:
                    hear(Sound.POP, x, 0.22f, 0.8f);
                    ring(x, z, v + 0.6f, 0.3f, crewOf(u.side));
                    break;
                default:
            }
        }
    };

    private void battle(float dt) {
        if (state != BATTLE || paused) return;
        acc += dt * RATE[a.save.speed];
        int guard = 0;
        while (acc >= Battle.DT && guard++ < 14) {
            acc -= Battle.DT;
            if (!battle.over) battle.step();
            else ended += Battle.DT;
        }
        if (battle.over && ended > 0.9f) {
            ended = 0;
            acc = 0;
            stateT = 0;
            a.since = 0;
            a.sound.battle = false;
            int w = battle.winner;
            reason = Reason.of(m.board[0], m.board[1], m.charms[0], m.charms[1], battle);
            if (set()) {
                m.pearls[0] = w == 0 ? 1 : 0;
                state = OVER;
                solvedNow = w == 0;
                if (w == 0 && puzzle >= 0) a.save.solved[puzzle] = true;
                a.hear(w == 0 ? Sound.WIN : Sound.LOSE);
                a.store();
                return;
            }
            if (w == 1) lost.add(new Match[]{before, m.copy()});
            rounds.add(reason);
            winners.add(w);
            newest = -1;
            m.finish(w);
            state = m.phase == Match.DONE ? OVER : AFTER;
            if (state == OVER && m.winner() == 0 && !friendly && !a.save.beaten[keeper.index]) {
                a.save.won(keeper);
                gift = true;
            }
            if (state == OVER && m.winner() != 0) advise();
            a.hear(w == 0 ? Sound.GIFT : w < 0 ? Sound.RISE : Sound.LOSE);
            keep();
            a.store();
        }
    }

    private float ended;

    boolean fighting() { return state == BATTLE; }

    // ---- Particles ----------------------------------------------------------------------------------------------------------------

    /** Stands for the ink of the shore, whatever its colour is there. */
    private static final int CLOUD = 0x100F16;

    private int ink() { return Look.ALL[shore].ink; }

    /** Ink that stays on the paper for a while: x, z, size, colour, time left. */
    private final float[][] splat = new float[70][6];
    private int splatAt;

    private void splat(float x, float z, float size, int c) {
        float[] q = splat[splatAt];
        splatAt = (splatAt + 1) % splat.length;
        q[0] = x; q[1] = z; q[2] = size; q[3] = c; q[4] = 11; q[5] = rnd.nextFloat() * 6;
    }

    /** Quick strokes through the water: both ends, width, colour, time left and in all. */
    private final float[][] lines = new float[40][10];
    private int lineAt;

    private void line(float x0, float y0, float z0, float x1, float y1, float z1, float w, int c, float life) {
        float[] q = lines[lineAt];
        lineAt = (lineAt + 1) % lines.length;
        q[0] = x0; q[1] = y0; q[2] = z0; q[3] = x1; q[4] = y1; q[5] = z1; q[6] = w; q[7] = c; q[8] = q[9] = life;
    }

    private static final int DOTS = 420;
    private final float[][] dot = new float[DOTS][12];
    private int dotAt;
    private final java.util.Random rnd = new java.util.Random(3);

    /** Only for looks; nothing in the rules uses it. */
    private float r(float v) { return (rnd.nextFloat() * 2 - 1) * v; }

    private void add(float x, float y, float z, float vx, float vy, float vz, float life, float size, int color, int style, float fall) {
        float[] d = dot[dotAt];
        dotAt = (dotAt + 1) % DOTS;
        d[0] = x; d[1] = y; d[2] = z; d[3] = vx; d[4] = vy; d[5] = vz; d[6] = d[7] = life; d[8] = size; d[9] = color; d[10] = style; d[11] = fall;
    }

    private void spray(float x, float y, float z, int n, int c, float size, float v, float life, int style) {
        for (int i = 0; i < n; i++) {
            float t = rnd.nextFloat() * 6.283f, s = v * (0.4f + 0.6f * rnd.nextFloat());
            add(x, y, z, (float) Math.cos(t) * s, 0.6f + rnd.nextFloat() * v * 0.5f, (float) Math.sin(t) * s, life * (0.6f + 0.4f * rnd.nextFloat()), size * (0.6f + 0.6f * rnd.nextFloat()), c, style, 3);
        }
    }

    private void bubble(float x, float z, float w) {
        add(x + r(w), 0.2f + rnd.nextFloat() * 0.3f, z + r(w), r(0.15f), 1.1f + rnd.nextFloat(), r(0.15f), 1.1f + rnd.nextFloat() * 0.6f, 0.09f + rnd.nextFloat() * 0.1f, ink(), 1, 0);
    }

    private void puff(float x, float z, int c) {
        spray(x, 0.08f, z, 12, c, 0.08f, 2.4f, 0.5f, 2);
        ring(x, z, 1.05f, 0.5f, c);
        for (int i = 0; i < 4; i++) bubble(x, z, 0.4f);
    }

    private final float[][] ring = new float[24][6];
    private int ringAt;

    private void ring(float x, float z, float size, float life, int c) {
        float[] q = ring[ringAt];
        ringAt = (ringAt + 1) % ring.length;
        q[0] = x; q[1] = z; q[2] = size; q[3] = q[4] = life; q[5] = c;
    }

    private void particles(float dt, float rate) {
        World w = a.world;
        dt *= rate;
        for (float[] d : dot) {
            if (d[6] <= 0) continue;
            d[6] -= dt;
            d[4] -= d[11] * dt;
            d[0] += d[3] * dt; d[1] = Math.max(0.03f, d[1] + d[4] * dt); d[2] += d[5] * dt;
            float k = Math.max(0, d[6] / d[7]);
            w.sprite(d[0], d[1], d[2], d[8] * (d[10] == 0 ? 1.35f - 0.35f * k : 1), w.ink((int) d[9]), Math.min(1, k * 1.8f) * (d[9] == CLOUD ? 0.34f : d[10] == 1 ? 0.5f : 0.9f), (int) d[10]);
        }
    }

    // ---- Drawing the field ------------------------------------------------------------------------------------------------------------

    private int crewOf(int side) { return side == 0 ? a.crewColor() : World.THEIRS; }

    private int coatOf(int side, int k) { return side == 0 && !set() ? a.save.coat[k] : 0; }

    /** Puts one creature on the field. */
    private void creature(int side, int k, float x, float y, float z, float yaw, float size, int flash, float flashK, float shadow) {
        float s = Creatures.SIZE[k] * size;
        a.world.rig.begin(x, y + Creatures.HOVER[k] * size, z, yaw, s, s, s);
        Creatures.pose(a.world.rig, k, st);
        a.world.add(k, coatOf(side, k), crewOf(side), flash, flashK, shadow);
    }

    private final float[] off = new float[2];

    /** How somebody stands while nothing is going on: turned the way they are on their card. */
    private float rest(int side, int k, int slot, int i) {
        return (App.TURN[k] * 0.8f + 0.25f) * (side == 0 ? 1 : -1) + 0.14f * (float) Math.sin(a.time * 0.5f + slot * 2 + i);
    }

    private void standing(int side, int slot, int k, int rank, float x, float y, float z, float grow, float ghost) {
        Kind q = Kind.ALL[k];
        for (int i = 0; i < q.count; i++) {
            Battle.spot(q.count, i, off);
            st.t = a.time + slot * 1.37f + i * 0.61f + side * 0.5f;
            st.walk = st.move = 0;
            st.attack = st.hit = 9;
            st.leap = -1;
            st.bare = st.puffed = false;
            st.down = 0;
            float b = grow < 1 ? 1 + (float) Math.sin(grow * Math.PI) * 0.25f : 1;
            float size = GROWN[rank] * Math.min(1, 0.25f + grow) * b;
            // Everyone does what they do once, as they arrive.
            if (side * Board.SLOTS + slot == told && tellT > 0.35f + i * 0.08f) st.attack = tellT - 0.35f - i * 0.08f;
            creature(side, k, x + off[0], y + (1 - Math.min(1, grow)) * 0.7f, z + (side == 0 ? off[1] : -off[1]), rest(side, k, slot, i), size, 0xFFFFFF, ghost, 1 - ghost);
        }
    }

    private void field(float dt) {
        World w = a.world;
        camera();
        w.floor();
        float rate = state == BATTLE && !paused ? RATE[a.save.speed] : 1;
        w.stroke(0.1f, 0, 5.3f, 0.09f, ink(), 0.42f, 0.7f, Math.min(1, stateT * 1.5f + (m.round > 1 || state != DRAFT ? 1 : 0)));
        for (float[] q : splat) {
            if (q[4] <= 0) continue;
            q[4] -= dt * rate;
            float age = 11 - q[4];
            w.blot(q[0], q[1], q[2] * Math.min(1, 0.4f + age * 5), w.ink((int) q[3]), Math.min(0.5f, q[4] * 0.12f), q[5]);
        }
        if (state == DRAFT) draftField(dt);
        else battleField(dt);
        for (float[] q : ring) {
            if (q[3] <= 0) continue;
            q[3] -= dt;
            float t = 1 - q[3] / q[4], e = 1 - (1 - t) * (1 - t);
            w.ring(q[0], q[1], q[2] * (0.45f + 0.55f * e), 0.2f * (1 - t) + 0.05f, w.ink((int) q[5]), 0.85f * (1 - t * t), q[0] * 3 + q[1], Math.min(1, t * 3));
        }
        w.marks(true);
        w.shadows();
        w.bodies();
        if (state != DRAFT) battleSigns();
        for (float[] q : lines) {
            if (q[8] <= 0) continue;
            q[8] -= dt * rate;
            float k = Math.max(0, q[8] / q[9]);
            w.streak(q[0], q[1], q[2], q[3], q[4], q[5], q[6] * 1.7f, ink(), k, q[0]);
            w.streak(q[0], q[1], q[2], q[3], q[4], q[5], q[6], w.ink((int) q[7]), k, q[0]);
        }
        w.marks(false);
        particles(dt, rate);
        w.sprites();
    }

    private void draftField(float dt) {
        World w = a.world;
        int held = card >= 0 && moved ? m.hand[0][card] : -1;
        boolean moving = group >= 0 && moved;
        for (int s = 0; s < Board.SLOTS; s++) {
            float x = Board.x(s), z = Board.z(s);
            int k = m.board[0].kind[s];
            boolean free = held >= 0 ? m.board[0].canPlace(s, held) : moving;
            boolean grows = held >= 0 && k == held && free;
            int crew = w.ink(a.crewColor());
            // Every place is a ring in thin ink; the ones that are open fill with a wash.
            if (s == over) { w.blot(x, z, 1.0f, grows ? GOLD : crew, 0.55f, s); w.ring(x, z, 1.04f, 0.2f, grows ? GOLD : crew, 1, s, 1); }
            else if (free) { w.blot(x, z, 0.86f, grows ? GOLD : crew, 0.2f + 0.05f * (float) Math.sin(a.time * 4 + s * 0.4f), s); w.ring(x, z, 0.92f, 0.11f, grows ? GOLD : crew, 0.85f, s, 1); }
            else if (k < 0 && m.phase == Match.PICK) w.ring(x, z, 0.9f, 0.07f, ink(), 0.16f + 0.14f * up[0], s * 0.7f, 1);
            if (k >= 0 && !(moving && s == group)) w.blot(x, z, 0.76f, crew, 0.24f, s + 0.3f);
            if (m.board[1].kind[s] >= 0) w.blot(x, -z, 0.76f, w.ink(World.THEIRS), 0.24f, s + 0.6f);
        }
        // What somebody would do from here: shown while they are carried, and once they arrive or are tapped.
        if (tellT > 2.4f) told = -1;
        tellT += dt;
        int at = -1, side0 = 0;
        float strong = 1;
        Board mine = m.board[0];
        if (over >= 0) {
            at = over;
            mine = m.board[0].copy();
            if (held >= 0) mine.place(over, held);
            else mine.swap(group, over);
        } else if (told >= 0 && !(moving || held >= 0)) { at = told % Board.SLOTS; side0 = told / Board.SLOTS; strong = Math.min(1, Math.min(tellT * 4, (2.4f - tellT) * 2)); }
        if (at >= 0) foresee(side0, at, mine, m.board[1], strong);
        // The one that the gold cards beat, and in a lesson the place that helps.
        int t = target();
        if (t >= 0) w.ring(Board.x(t), -Board.z(t), 1.22f + 0.04f * (float) Math.sin(a.time * 3), 0.17f, GOLD, 1, 0.8f, 1);
        if (helping() && task.place >= 0 && !(m.board[0].kind[task.place] == task.hint && m.board[0].rank[task.place] > (task.hand.length > 1 ? 1 : 0)))
            w.ring(Board.x(task.place), Board.z(task.place), 1.1f + 0.08f * (float) Math.sin(a.time * 5), 0.2f, GOLD, 1, 0.3f, 1);
        for (int side = 0; side < 2; side++)
            for (int s = 0; s < Board.SLOTS; s++) {
                int i = side * Board.SLOTS + s, k = m.board[side].kind[s];
                pop[i] = Math.min(1, pop[i] + dt * 3.2f);
                if (k < 0 || side == 0 && moving && s == group) continue;
                float lift = told == i && tellT < 0.35f && pop[i] >= 1 ? 0.6f * (float) Math.sin(tellT / 0.35f * Math.PI) : 0;
                int rank = m.board[side].rank[s] - (flight[i] != null ? 1 : 0);
                if (rank == 0) continue;
                if (side == 0 && s == over && held == k) rank++;
                crown(Board.x(s), side == 0 ? Board.z(s) : -Board.z(s), 0.85f, rank, s);
                standing(side, s, k, rank, Board.x(s), lift, side == 0 ? Board.z(s) : -Board.z(s), pop[i], 0);
            }
        // Whatever is in the air follows the finger exactly.
        if ((card >= 0 || moving) && moved && fy < trayY + 26 && !(over >= 0 && held == m.board[0].kind[over])) {
            int k = card >= 0 ? m.hand[0][card] : m.board[0].kind[group], rank = card >= 0 ? 1 : m.board[0].rank[group];
            w.cam.ground(fx / 200 - 1, 1 - (fy - LIFT) / ui.h * 2, 0.6f, p2);
            standing(0, 0, k, rank, p2[0], 0.6f, p2[1], 1, over >= 0 ? 0 : 0.25f);
        }
    }

    /** Whoever a helper reaches is tied to it by a stroke: ink for shelter, gold for haste, green for mending. */
    private static int tie(int k) { return k == Kind.TURTLE ? 0x3A3540 : k == Kind.SEAHORSE ? GOLD : 0x5E9A5A; }

    private static boolean ties(int k) { return k == Kind.TURTLE || k == Kind.SEAHORSE || k == Kind.KELP; }

    private void tied(int k, float x, float z, float x1, float z1, float al, float seed) {
        float dx = x1 - x, dz = z1 - z, l = (float) Math.sqrt(dx * dx + dz * dz) + 0.01f;
        World w = a.world;
        int c = k == Kind.TURTLE ? ink() : tie(k);
        w.streak(x, 0.06f, z, x1, 0.06f, z1, 0.10f, c, 0.75f * al, seed);
        w.ring(x1, z1, 0.72f, 0.1f, c, 0.8f * al, seed, 1);
        // Something keeps running along the tie, from the one who gives to the one who gets.
        float t = (a.time * 0.8f + seed) % 1;
        w.blot(x + dx * t, z + dz * t, 0.16f, c, al * (float) Math.sin(t * Math.PI), seed);
    }

    /** The place whose creature has just arrived and is showing what it does. */
    private int told = -1;
    private float tellT;

    private void tell(int side, int slot) { told = side * Board.SLOTS + slot; tellT = 0; }

    private String visionOf = "";

    /** Plays the battle ahead in thought, only until whoever stands here first does something, and draws what that is. */
    private void foresee(int side, int slot, Board mine, Board theirs, float al) {
        World w = a.world;
        int k = (side == 0 ? mine : theirs).kind[slot];
        if (k < 0) return;
        float z0 = side == 0 ? Board.z(slot) : -Board.z(slot), x0 = Board.x(slot);
        if (ties(k)) {
            Board b = side == 0 ? mine : theirs;
            for (int s = 0; s < Board.SLOTS; s++) {
                if (s == slot || b.kind[s] < 0) continue;
                float x = Board.x(s), z = side == 0 ? Board.z(s) : -Board.z(s);
                if (Math.hypot(x - x0, z - z0) <= Battle.NEAR) tied(k, x0, z0, x, z, al, s * 0.3f);
            }
        }
        if (Kind.ALL[k].damage == 0) return;
        String key = side + "," + slot + java.util.Arrays.toString(mine.kind) + java.util.Arrays.toString(mine.rank) + java.util.Arrays.toString(theirs.kind);
        if (!key.equals(visionOf)) {
            visionOf = key;
            aims.clear();
            if (mine.groups() > 0 && theirs.groups() > 0) look(new Battle(mine, theirs, m.charms[0], m.charms[1]), side, slot, k == Kind.JELLY);
        }
        int crew = crewOf(side);
        boolean far = Kind.ALL[k].ranged();
        if (aims.isEmpty()) {
            // Nobody to aim at yet: straight ahead.
            float z1 = z0 + (side == 0 ? -1 : 1) * (far ? Math.min(6, Kind.ALL[k].range) : 1.9f);
            if (k != Kind.JELLY && k != Kind.ANEMONE) path(k, x0, z0, x0, z1, crew, al * 0.8f, far);
        }
        for (int[] t : aims) {
            float x1 = Board.x(t[1]), z1 = t[0] == 0 ? Board.z(t[1]) : -Board.z(t[1]);
            boolean friend = t[0] == side;
            w.ring(x1, z1, 1.0f, 0.13f, w.ink(friend ? GOLD : crew), 0.9f * al, t[1] * 0.4f, 1);
            path(k, x0, z0, x1, z1, friend ? GOLD : crew, al, far);
        }
    }

    /** Whom a group turns to first, as {side, place}. */
    private final ArrayList<int[]> aims = new ArrayList<int[]>();

    private void look(Battle b, int side, int slot, boolean healer) {
        boolean[] done = new boolean[8];
        while (!b.over && b.time < (healer ? 14 : 8)) {
            b.step();
            boolean all = true;
            for (Unit u : b.team[side]) {
                if (u.slot != slot || done[u.index]) continue;
                if (!u.alive) { done[u.index] = true; continue; }
                Unit t = u.aim;
                if (u.sinceAttack > 0 || t == null || healer && t.side != side) { all = false; continue; }
                done[u.index] = true;
                boolean have = false;
                for (int[] q : aims) have |= q[0] == t.side && q[1] == t.slot;
                if (!have) aims.add(new int[]{t.side, t.slot});
            }
            if (all) return;
        }
    }

    /** Those who shoot send drops across; those who bite go there themselves, as one stroke with a point. */
    private void path(int k, float x0, float z0, float x1, float z1, int c, float al, boolean far) {
        World w = a.world;
        float dx = x1 - x0, dz = z1 - z0, l = (float) Math.sqrt(dx * dx + dz * dz) + 0.01f, ux = dx / l, uz = dz / l;
        int ink = w.ink(c);
        if (far || k == Kind.JELLY) {
            float high = k == Kind.WHELK ? 2.4f : k == Kind.ARCHER ? 1.1f : 0.5f;
            int n = Math.max(3, Math.round(l / 1.1f));
            for (int i = 0; i < n; i++) {
                float t = (i + (a.time * 1.3f) % 1) / n, e = (float) Math.sin(t * Math.PI);
                w.sprite(x0 + dx * t, 0.5f + high * e, z0 + dz * t, 0.19f, ink(), al * Math.min(1, e * 3), 2);
                w.sprite(x0 + dx * t, 0.5f + high * e, z0 + dz * t, 0.145f, ink, al * Math.min(1, e * 3), 2);
            }
            return;
        }
        float a0 = 0.95f, grown = Math.min(1, (a.time * 0.9f) % 1.5f / 0.8f), end = a0 + (l - a0 - 0.8f) * grown;
        if (end <= a0 + 0.1f) return;
        float px = x0 + ux * end, pz = z0 + uz * end;
        w.streak(x0 + ux * a0, 0.07f, z0 + uz * a0, px, 0.07f, pz, 0.2f, ink, 0.85f * al, 0.4f);
        w.streak(px, 0.08f, pz, px - ux * 0.55f - uz * 0.45f, 0.08f, pz - uz * 0.55f + ux * 0.45f, 0.15f, ink, 0.9f * al, 0.2f);
        w.streak(px, 0.08f, pz, px - ux * 0.55f + uz * 0.45f, 0.08f, pz - uz * 0.55f - ux * 0.45f, 0.15f, ink, 0.9f * al, 0.7f);
    }

    /** How often a creature has grown: it stands in gold, inside one ring or two. */
    private void crown(float x, float z, float r, int rank, float seed) {
        if (rank < 2) return;
        a.world.blot(x, z, r * 1.1f, GOLD, 0.45f, seed);
        for (int i = 1; i < rank; i++) a.world.ring(x, z, r * (0.95f + 0.27f * i), 0.12f, GOLD, 1, seed + i, 1);
    }

    /** Seconds after a battle at which everyone sets off home, and at which the next round begins. */
    private static final float HOMING = 1.5f, AGAIN = 2.5f;

    /** Which way to turn towards something. Never straight away from us: side on, a creature is easiest to know. */
    private static float facing(Unit u, float dx, float dz) {
        float side = Math.abs(dx) > 0.15f ? Math.signum(dx) : (u.index + u.slot) % 2 == 0 ? 1 : -1;
        return (float) Math.atan2(dx + side * 0.75f * Math.abs(dz), dz);
    }

    private float mixed(float from, float to) { return from + (to - from) * Math.min(1, acc / Battle.DT); }

    private void battleField(float dt) {
        World w = a.world;
        float run = paused || state != BATTLE ? 0 : dt * RATE[a.save.speed];
        // After a round everyone, the fallen too, gets up and goes back to where they stood.
        float home = state != AFTER ? 0 : Math.max(0, Math.min(1, (stateT - HOMING - (explains() ? 1.8f : 0)) / 0.9f));
        home = home * home * (3 - 2 * home);
        // The tide creeping in towards the end of a long battle.
        if (battle.time > Battle.TIDE - 3) w.blot(0, 0, 11, Look.ALL[shore].pigment, Math.min(0.45f, (battle.time - Battle.TIDE + 3) * 0.04f), 0.4f);
        for (int side = 0; side < 2; side++)
            for (Unit u : battle.team[side]) {
                float x = mixed(u.px, u.x), z = mixed(u.pz, u.z), fall = u.alive ? 0 : Math.min(1, u.sinceFall / 0.3f) * (1 - home);
                boolean first = u.yaw > 8;
                if (first) u.yaw = rest(side, u.k.id, u.slot, u.index);
                float want = u.yaw;
                Unit look = u.aim != null && u.aim.alive ? u.aim : null;
                if (look != null && (look.x - u.x) * (look.x - u.x) + (look.z - u.z) * (look.z - u.z) > 0.01f) want = facing(u, look.x - u.x, look.z - u.z);
                if (u.leap >= 0) want = (float) Math.atan2(u.leapX1 - u.leapX0, u.leapZ1 - u.leapZ0);
                if (battle.over) want = rest(side, u.k.id, u.slot, u.index);
                if (!u.k.still() || u.k.id == Kind.ANEMONE) {
                    float d = want - u.yaw;
                    while (d > Math.PI) d -= 2 * Math.PI;
                    while (d < -Math.PI) d += 2 * Math.PI;
                    u.yaw += d * (1 - (float) Math.exp(-run * 9));
                }
                if (home > 0) {
                    Battle.spot(u.k.count, u.index, off);
                    x += (Board.x(u.slot) + off[0] - x) * home;
                    z += ((side == 0 ? Board.z(u.slot) + off[1] : -Board.z(u.slot) - off[1]) - z) * home;
                    u.yaw += (rest(side, u.k.id, u.slot, u.index) - u.yaw) * home;
                }
                u.stride += (u.moving - u.stride) * (1 - (float) Math.exp(-run * 8));
                st.t = a.time * 1.15f + u.slot * 1.37f + u.index * 0.61f + side * 0.5f;
                st.walk = u.walked + (float) Math.sqrt((x - u.px) * (x - u.px) + (z - u.pz) * (z - u.pz));
                st.move = u.stride;
                st.attack = u.sinceAttack + (acc < Battle.DT ? acc : Battle.DT);
                st.hit = u.sinceHit + (acc < Battle.DT ? acc : Battle.DT);
                if (battle.over && side == battle.winner && (state != AFTER || stateT < 1.2f)) st.attack = (a.time + u.slot * 0.17f) % 0.9f;
                st.leap = u.leap;
                st.bare = u.maxShell > 0 && u.shell <= 0 && home < 0.5f;
                st.puffed = u.puffed && home < 0.5f;
                st.down = home > 0 ? 0 : u.down;
                float y = u.leap >= 0 ? (float) Math.sin(Math.min(1, u.leap) * Math.PI) * 2.3f : 0;
                // The winners jump for joy.
                if (battle.over && side == battle.winner && u.alive && home == 0) y += 0.55f * Math.abs((float) Math.sin(a.time * 6 + u.slot + u.index * 0.7f));
                float size = GROWN[u.rank];
                float red = u.sinceHit < 0.12f ? 0.38f * (1 - u.sinceHit / 0.12f) : 0;
                int c = PAPER;
                if (home > 0) red = 0;
                else if (u.slow > 0) { c = ink(); red = 0.5f; }
                else if (u.venomTime > 0 && red < 0.2f) { c = 0x7FA03A; red = 0.34f + 0.08f * (float) Math.sin(a.time * 8); }
                if (reason != null && a.save.coach && battle.over && state != BATTLE && home == 0 && side == reason.side && u.slot == reason.heroSlot && u.alive) w.ring(x, z, u.k.radius * GROWN[u.rank] * 1.05f + 0.5f, 0.16f, GOLD, 1, 0.4f, Math.min(1, stateT * 2));
                if (u.alive || home > 0.2f) crown(x, z, u.k.radius * GROWN[u.rank] * 1.05f, u.rank, u.slot + u.index);
                if (u.alive || home > 0.2f) w.blot(x, z, u.k.radius * GROWN[u.rank] * 1.15f, w.ink(crewOf(side)), 0.26f, u.slot + u.index);
                if (fall == 0) creature(side, u.k.id, x, y, z, u.yaw, size, c, red, 1);
                else {
                    // Whoever falls is pressed flat, and leaves a print on the paper until the round is over.
                    float s = Creatures.SIZE[u.k.id] * size;
                    st.attack = st.hit = 9;
                    st.move = 0;
                    st.t = u.slot + u.index;
                    w.rig.begin(x, 0.03f + Creatures.HOVER[u.k.id] * size * (1 - fall), z, u.yaw, s * (1 + 0.06f * fall), s * Math.max(0.015f, 1 - fall), s * (1 + 0.06f * fall));
                    Creatures.pose(w.rig, u.k.id, st);
                    w.add(u.k.id, coatOf(side, u.k.id), crewOf(side), c, 0, 0, home > 0 ? 1 : Math.min(0.99f, Math.max(0.34f, 1.25f - u.sinceFall * 0.55f)));
                }
                if (!battle.over && u.up() && ties(u.k.id)) {
                    // One tie to each group, not to each of its members.
                    int last = -1;
                    for (Unit f : battle.team[side]) {
                        if (f == u || !f.up() || f.slot == last || Math.hypot(f.x - u.x, f.z - u.z) > Battle.NEAR) continue;
                        last = f.slot;
                        tied(u.k.id, x, z, mixed(f.px, f.x), mixed(f.pz, f.z), 0.5f, f.slot * 0.3f);
                    }
                }
            }
        float f = Math.min(1, acc / Battle.DT) * Battle.DT;
        if (!battle.over) for (Shot s : battle.shots) {
            float t = Math.min(1, (s.t + f) / s.time), x = s.x0 + (s.x1 - s.x0) * t, z = s.z0 + (s.z1 - s.z0) * t;
            int ink = ink(), crew = w.ink(crewOf(s.from.side));
            switch (s.type) {
                case Shot.BUBBLE: drop(s, t, 0.42f, 0.2f, crew); break;
                case Shot.JET: {
                    float q = Math.max(0, t - 0.22f), h0 = 0.7f + (float) Math.sin(q * Math.PI) * 0.7f, h1 = 0.7f + (float) Math.sin(t * Math.PI) * 0.7f, bx = s.x0 + (s.x1 - s.x0) * q, bz = s.z0 + (s.z1 - s.z0) * q;
                    w.streak(x, h1, z, bx, h0, bz, 0.15f, crew, 1, s.x0);
                    w.sprite(x, h1, z, 0.15f, crew, 1, 2);
                    break;
                }
                case Shot.PEBBLE:
                    w.blot(s.x1, s.z1, 1.1f, ink, 0.08f + 0.14f * t, 0.3f);
                    w.sprite(x, 0.7f + (float) Math.sin(t * Math.PI) * 2.6f, z, 0.27f, ink, 1, 2);
                    w.sprite(x, 0.7f + (float) Math.sin(t * Math.PI) * 2.6f, z, 0.19f, crew, 1, 2);
                    break;
                case Shot.INK: w.sprite(x, 0.5f + (float) Math.sin(t * Math.PI) * 0.8f, z, 0.3f, ink, 1, 2); break;
                case Shot.VENOM: drop(s, t, 0.35f, 0.18f, 0x7FA03A); break;
                default: drop(s, t, 0.55f, 0.15f, crew);
            }
        }
    }

    /** A shot: a drop of its crew's ink with a tail, so that it is plain where it comes from. */
    private void drop(Shot s, float t, float y, float size, int c) {
        World w = a.world;
        float q = Math.max(0, t - 0.7f / (0.7f + (float) Math.hypot(s.x1 - s.x0, s.z1 - s.z0))), x = s.x0 + (s.x1 - s.x0) * t, z = s.z0 + (s.z1 - s.z0) * t;
        w.streak(x, y, z, s.x0 + (s.x1 - s.x0) * q, y, s.z0 + (s.z1 - s.z0) * q, size * 0.55f, c, 0.7f, s.x0);
        w.sprite(x, y, z, size * 1.3f, ink(), 1, 2);
        w.sprite(x, y, z, size, c, 1, 2);
    }

    private void battleSigns() {
        for (int side = 0; side < 2; side++)
            for (Unit u : battle.team[side]) {
                if (!u.up()) continue;
                boolean small = u.k.count > 3;
                float share = u.hp / u.maxHp, w = small ? 0.2f : 0.3f + u.k.radius * 0.35f;
                if (battle.over) continue;
                float x = mixed(u.px, u.x), z = mixed(u.pz, u.z), y = (Creatures.HOVER[u.k.id] + 0.75f + u.k.radius * 0.7f) * GROWN[u.rank];
                if (small) y = 0.95f;
                World o = a.world;
                float h = small ? 0.06f : 0.10f;
                // The health left is a loaded stroke over a dry one.
                // Only the hurt carry one.
                if (share > 0.99f && u.shell == u.maxShell) continue;
                float full = Math.max(0.05f, w * share);
                o.bar(x, y, z, 0, 0, w + 0.07f, h + 0.05f, Look.ALL[shore].paper, 0.8f, 0.2f);
                o.bar(x, y, z, 0, 0, w, h * 0.4f, ink(), 0.45f, 0.4f);
                o.bar(x, y, z, full - w, 0, full + 0.02f, h, o.ink(crewOf(side)), 1, 0.9f);
                if (u.shell > 0) { float q = w * u.shell / u.maxShell; o.bar(x, y, z, q - w, h * 2f, q, h * 0.8f, ink(), 1, 0.6f); }
            }
    }

    // ---- Frame ---------------------------------------------------------------------------------------------------------------------------

    void frame(float dt) {
        a.world.shore = shore;
        for (int i = 0; i < quiet.length; i++) quiet[i] -= dt;
        shake = Math.max(0, shake - dt * 3.5f);
        if (!paused) {
            stateT += dt;
            opponent(dt);
            press(dt);
            if (state == AFTER && stateT > (explains() ? AGAIN + 1.8f : AGAIN)) next();
        }
        battle(dt);
        follow(paused ? 0 : dt);
        field(dt);
        boolean sheet = paused || state == OVER || a.detail >= 0;
        a.live = !sheet;
        float ease = 1 - (float) Math.exp(-dt * 11);
        boolean picking = state == DRAFT && m.phase == Match.PICK && !flying();
        up[0] += ((picking && m.turn == 0 ? 1 : 0) - up[0]) * ease;
        up[1] += ((picking && m.turn == 1 ? 1 : 0) - up[1]) * ease;
        sunk += ((state == DRAFT && (m.phase == Match.PICK || flying()) ? 0 : 1) - sunk) * ease;
        slim += ((state == DRAFT ? 0 : 1) - slim) * ease;
        header();
        if (state == DRAFT) tray();
        flights(paused ? 0 : dt);
        if (state == BATTLE) battleBar();
        if (state == AFTER && explains()) because();
        if (state == AFTER || state == OVER && !set()) award();
        a.live = a.detail < 0;
        if (paused) pause();
        else if (state == OVER && (set() ? stateT > (task != null ? 0.7f : 0) : stateT > AWARD)) over();
        a.details();
    }

    /** By when a seal has been stamped in the middle and has flown to its ring. */
    private static final float AWARD = 1.5f;

    private float sealX(int side, int i) { return side == 0 ? 78 + i * 27 : 322 - i * 27; }

    /** The round is worth a seal: it lands in the middle of the field and goes to its place in the score. */
    private void award() {
        int w = m.lastWinner;
        if (stateT > AWARD) return;
        a.pictures();
        if (w < 0) {
            // Even: two equal strokes, one of each side.
            float y = (fieldTop + fieldBottom) / 2;
            ui.alpha = Math.min(1, (AWARD - stateT) * 3);
            for (int s = 0; s < 2; s++) ui.stroke(135, y + (s == 0 ? 8 : -36), 130, 28, crewOf(s), 1, s * 0.4f, Math.min(1, stateT * 3 - s * 0.4f));
            ui.alpha = 1;
            return;
        }
        float in = Math.min(1, stateT * 4), go = Math.max(0, Math.min(1, (stateT - 0.95f) / 0.5f));
        go = go * go * (3 - 2 * go);
        float x = 200 + (sealX(w, m.pearls[w] - 1) - 200) * go, y0 = (fieldTop + fieldBottom) / 2, y = y0 + (a.top + 22 - y0) * go;
        a.pearl(x, y, 54 + (11.5f - 54) * go, crewOf(w), true, in);
    }

    void back() {
        if (task != null && state == OVER) { quit(); return; }
        if (state == OVER) leave();
        else { paused = !paused; a.since = 0; }
    }

    private void leave() {
        if (task != null) { quit(); return; }
        keep();
        a.store();
        a.go(puzzle >= 0 ? App.PUZZLES : friendly ? App.FREE : App.JOURNEY);
    }

    /** A strip of paper across the top: the score, and the hand of the other side, held towards us. */
    private void header() {
        float y = a.top;
        ui.sheet(-14, -30, 428, y + 30 + (task != null ? theirsAt() + 42 : puzzle >= 0 ? 48 : 48 + 72 * (1 - slim)), PAPER, 1, 5);
        boolean p = a.pressing(0, y - 8, 56, 58);
        ui.dab(23, y + 10, 23, y + 33, p ? 9 : 6.5f, INK, 1, 0.3f, 1);
        ui.dab(35, y + 10, 35, y + 33, p ? 9 : 6.5f, INK, 1, 0.8f, 1);
        if (a.tap(0, y - 8, 56, 52)) { paused = true; a.since = 0; a.hear(Sound.TAP); }
        if (task != null) { coaching(); return; }
        if (puzzle >= 0) { ui.text("Puzzle " + (puzzle + 1), 200, y + 22, 22, 0.5f, INK, 1, true); return; }
        for (int s = 0; s < 2; s++)
            for (int i = 0; i < Match.PEARLS; i++) {
                boolean landing = state >= AFTER && stateT < AWARD && s == m.lastWinner && i == m.pearls[s] - 1;
                a.pearl(sealX(s, i), y + 22, 11.5f, crewOf(s), i < m.pearls[s] && !landing, 1);
            }
        // Between the two scores lies what a win brings.
        if (!friendly && (gift || !a.save.beaten[keeper.index])) {
            ui.enso(200, y + 22, 21, 3.4f, GOLD, 1, 1.1f, 1);
            a.giftPic(keeper.gift, keeper.giftId, 200, y + 22, 42);
        }
        if (slim > 0.98f) return;
        theirs();
    }

    private void theirs() {
        for (int i = 0; i < m.hand[1].length; i++) {
            if (m.played[1][i]) continue;
            int[] r = answer;
            boolean out = thinking && r != null && r[0] == i && thinkT > 0.55f;
            float cy = foeY() + (out ? 9 : 0) - 90 * slim, x = foeX(i);
            ui.sheet(x - FOE_W / 2, cy - FOE_H / 2, FOE_W, FOE_H, out ? 0xD5DEEA : Ui.mix(0xE3D9C5, 0xFBF5E6, up[1]), 1, out ? 6 : 3);
            a.troupe(m.hand[1][i], 0, World.THEIRS, x, cy, 54, PAPER, 0.25f * (1 - up[1]), 9);
        }
    }

    /** Your hand, on a sheet that has been inked black. It rises when it is your turn and sinks when it is not. */
    private void tray() {
        ui.sheet(-14, trayY, 428, ui.h - trayY + 40, DARK, 1, 0);
        float w = cardW();
        int n = m.hand[0].length, turn = (int) (a.time / 1.5f) % Math.max(1, n);
        a.pictures();
        for (int pass = 0; pass < 2; pass++)
            for (int i = 0; i < n; i++) {
                boolean lifted = card == i && moved;
                if (m.played[0][i] && sunk < 0.5f || (card == i) != (pass == 1)) continue;
                if (lifted && fy < trayY + 26 || sunk > 0.97f || m.played[0][i]) continue;
                int k = m.hand[0][i];
                boolean fits = m.canPlay(0, i);
                float t = turn == i && fits && up[0] > 0.8f ? a.time % 1.5f : 9;
                float x = cardX(i), cy = cardY + CARD_H / 2 + 22 * (1 - up[0]) + 170 * sunk - (card == i ? 8 : 0);
                if (t < 0.5f && card < 0) cy -= 9 * (float) Math.sin(t / 0.5f * Math.PI);
                if (lifted) { x += fx - sx; cy += Math.min(0, fy - sy); }
                float dim = fits ? 1 - up[0] : 1;
                ui.sheet(x - w / 2, cy - CARD_H / 2, w, CARD_H, Ui.mix(PAPER, 0xB9AE9B, dim), 1, card == i ? 6 : 0);
                int tone = tone(i);
                ui.stroke(x - w * 0.46f, cy - CARD_H * 0.36f, w * 0.94f, CARD_H * 0.72f, Ui.mix(PAPER, tone > 0 ? App.GOLD : tone < 0 ? World.THEIRS : a.crewColor(), tone > 0 ? 0.85f : tone < 0 ? 0.5f : 0.2f), 1 - 0.7f * dim, k * 0.37f, 1);
                // One after another they show what they do.
                float size = Math.min(w * 1.08f, 104), py = cy;
                a.troupe(k, coatOf(0, k), a.crewColor(), x, py, size, 0xB9AE9B, 0.45f * dim, t);
                a.pictures();
                if (t < 1.2f) a.deed(k, x, py, size, t, a.crewColor());
            }

        if (m.phase == Match.READY && sunk > 0.6f && settled()) {
            if (a.act(App.GO, 60, cardY + 16, 280, 76, RED)) { begin(); return; }
        } else if ((m.phase != Match.READY || !settled()) && !paused && a.detail < 0) a.since = 0;
        if (a.save.takeBack && !history.isEmpty() && card < 0 && !(group >= 0 && moved)) {
            if (a.strip(6, trayY - 50, 56, 46, PAPER)) takeBack();
            a.mark(App.UNDO, 34, trayY - 27, 11, INK);
        }
    }

    private boolean settled() { return settled || set(); }

    private void battleBar() {
        float y = ui.h - a.bottom - 58;
        ui.sheet(88, y, 224, 54, PAPER, 1, 4);
        for (int i = 0; i < 3; i++) {
            float x = 132 + i * 68;
            boolean on = a.save.speed == i;
            if (on) ui.stroke(x - 32, y + 9, 66, 36, INK, 1, 0.4f + i, 1);
            for (int j = 0; j <= i; j++) {
                float cx = x + (j - i / 2f) * 11;
                ui.dab(cx - 4, y + 18, cx + 4, y + 27, 4, on ? PAPER : INK, 1, j * 0.3f, 1);
                ui.dab(cx + 4, y + 27, cx - 4, y + 36, 4, on ? PAPER : INK, 1, j * 0.3f + 0.5f, 1);
            }
            if (a.tap(x - 34, y - 6, 68, 66)) { a.save.speed = i; a.hear(Sound.TAP); }
        }
    }

    // ---- The coach -----------------------------------------------------------------------------------------------------------------------

    /** What decided the battle that has just ended, and what decided each round of this match. */
    private Reason reason;
    private final ArrayList<Reason> rounds = new ArrayList<Reason>();
    private final ArrayList<Integer> winners = new ArrayList<Integer>();
    /** For every round that was lost: the match before the last own card, and as it stood in the battle. */
    private final ArrayList<Match[]> lost = new ArrayList<Match[]>();
    private Match before;
    /** The place of whoever the other side has played last, or was tapped: the one to answer. */
    private int newest = -1, read = -1;

    private boolean explains() { return a.save.coach && reason != null && !set(); }

    /** In lessons the answer only shows after two tries. */
    private boolean helping() { return task != null && misses >= 2; }

    /** Whom the gold cards beat. */
    private int target() {
        if (task != null || puzzle >= 0 || state != DRAFT || m.phase != Match.PICK || !a.save.coach && told < Board.SLOTS) return -1;
        Board f = m.board[1];
        if (newest >= 0 && f.kind[newest] >= 0) return newest;
        int best = -1;
        for (int s = 0; s < Board.SLOTS; s++) if (f.kind[s] >= 0 && (best < 0 || f.rank[s] > f.rank[best])) best = s;
        return best;
    }

    /** 1 for a card that beats the one in the ring, grown as it would be; -1 for one that loses to it. */
    private int tone(int i) {
        int k = m.hand[0][i];
        if (task != null) return helping() && k == task.hint ? 1 : 0;
        int t = target();
        if (t < 0 || !m.canPlay(0, i)) return 0;
        Board b = m.board[0];
        int s = b.natural(k), rank = s >= 0 && b.kind[s] == k ? b.rank[s] + 1 : 1;
        return Duel.verdict(k, rank, m.board[1].kind[t], m.board[1].rank[t]);
    }

    private float theirsAt() { return task.other > 0 ? 182 : 104; }

    /** The top of a lesson: who speaks, and what there is to do. */
    private void coaching() {
        String s = task.ask;
        ui.text(lesson == null ? "Your round again" : lesson.name, 58, a.top + 21, 18, 0, SOFT, 1, true);
        if (lesson != null) for (int i = 0; i < lesson.steps.length; i++) a.pearl(382 - (lesson.steps.length - 1 - i) * 24, a.top + 21, 9, GOLD, i < step || i == step && state == OVER && solvedNow, 1);
        if (then != null && lesson != null && state == DRAFT && a.word("Skip", 288, a.top + 20, 16, 0.5f, INK, RED)) { onto(); return; }
        a.coach(44, a.top + 88, 78, state == DRAFT && a.since < 1.6f);
        ui.wrap(s, 90, a.top + 62, s.length() > 75 ? 17.5f : 19, 0, 300, INK, 1, true);
        if (task.other > 0 && slim < 0.05f) theirs();
    }

    /** After a lesson battle: right, or what went wrong. */
    private void judged() {
        float y = sheet(268);
        ui.enso(60, y + 62, 42, 5, solvedNow ? GOLD : INK, 1, 0.7f, a.drawn(0));
        a.coach(60, y + 60, 84, solvedNow);
        String s = solvedNow ? task.done : reason == null ? "So close! Nobody won. Try another way." : reason.words + ". Try another way!";
        ui.wrap(s, 116, y + 34, s.length() > 80 ? 17.5f : 19.5f, 0, 262, INK, 1, true);
        if (a.act(solvedNow ? App.GO : App.UNDO, 60, y + 136, 280, 62, RED)) {
            if (!solvedNow) once(misses + 1);
            else if (lesson != null && step + 1 < lesson.steps.length) a.teach(lesson, step + 1, 0, then, thenLevel);
            else onto();
            return;
        }
        if (a.word(then != null && !solvedNow ? "Skip" : "Stop here", 200, y + 238, 17, 0.5f, INK, RED)) { if (then != null && !solvedNow) onto(); else quit(); }
    }

    private void once(int tries) {
        if (lesson != null) a.teach(lesson, step, tries, then, thenLevel);
        else retry(tries);
    }

    /** Lesson over: to the match it was meant for, or back to the list. */
    private void onto() {
        if (lesson != null) { a.save.taught[index(lesson)] = true; a.store(); }
        if (then != null) a.start(then, thenLevel, then.shore(), false);
        else a.go(App.LESSONS);
    }

    static int index(Lesson l) {
        for (int i = 0; i < Lesson.ALL.length; i++) if (Lesson.ALL[i] == l) return i;
        return 0;
    }

    private void quit() {
        if (lesson != null) { a.save.taught[index(lesson)] = true; a.store(); }
        a.go(then != null ? App.HOME : App.LESSONS);
    }

    /** Between two rounds: who decided it, and why. */
    private void because() {
        float t = Math.min(1, stateT * 3), e = 1 - (1 - t) * (1 - t), y = ui.h - (a.bottom + 96) * e;
        float gone = Math.max(0, Math.min(1, (stateT - HOMING - 1.8f) * 3));
        y += 130 * gone;
        ui.sheet(10, y, 380, 88, PAPER, 1, 5);
        tale(reason, y + 44, 72, 20);
    }

    /** One reason in a row: the one who decided it, the words, and whom it was decided against. */
    private void tale(Reason r, float y, float size, float text) {
        boolean two = r.victim >= 0;
        int c = crewOf(r.side);
        ui.stroke(16, y - size * 0.42f, size * 1.05f, size * 0.84f, Ui.mix(PAPER, c, 0.3f), 1, 0.4f, 1);
        a.troupe(r.hero, coatOf(r.side, r.hero), c, 16 + size * 0.52f, y, size, 0, 0, a.time % 1.6f);
        if (two) a.troupe(r.victim, coatOf(1 - r.side, r.victim), crewOf(1 - r.side), 384 - size * 0.45f, y, size * 0.8f, PAPER, 0.35f, 9);
        float x0 = 26 + size, x1 = two ? 384 - size * 0.9f : 380, w = x1 - x0;
        if (ui.width(r.words, text, true) <= w) ui.text(r.words, (x0 + x1) / 2, y, text, 0.5f, INK, 1, true);
        else ui.wrap(r.words, (x0 + x1) / 2, y - text * 0.62f, text * 0.95f, 0.5f, w, INK, 1, true);
    }

    /** The match in one row, a card for every round; a tap tells about that round. */
    private void story(float y) {
        int n = rounds.size();
        if (read < 0 || read >= n) for (int i = 0; i < n; i++) if (winners.get(i) == m.winner() || read < 0 || read >= n) read = i;
        float w = 40;
        for (int i = 0; i < n; i++) {
            Reason r = rounds.get(i);
            float x = 200 + (i - (n - 1) / 2f) * (w + 8);
            int win = winners.get(i);
            ui.sheet(x - w / 2, y - 12 - (i == read ? 3 : 0), w, 40, win < 0 ? PAPER : Ui.mix(PAPER, crewOf(win), 0.45f), 1, i == read ? 6 : 2);
            if (r != null) a.troupe(r.hero, coatOf(r.side, r.hero), crewOf(r.side), x, y + 8 - (i == read ? 3 : 0), 38, 0, 0, 9);
            if (a.tap(x - w / 2 - 4, y - 16, w + 8, 48)) { read = i; a.hear(Sound.TAP); }
        }
        Reason r = rounds.get(read);
        a.say(r == null ? "Nobody won this round" : (r.side == 0 ? "" : "They won: ") + r.words, 200, y + 52, 18, 0.5f, INK, 360, true);
    }

    /** What the coach says after a match that was not won: 0 nothing, 1 a round to try once more, 2 somebody to bring along. */
    private volatile int tip;
    private Match again;
    private Lesson.Step puzzled;
    private int bring = -1, against = -1;
    /** Whom the coach has named last, so that the same advice never comes twice in a row. */
    private static int said = -1;

    /** Looks for a single card that would have won the last lost round, or else for somebody at home who beats one of theirs. */
    private void advise() {
        final ArrayList<Match[]> l = new ArrayList<Match[]>(lost);
        run(new Runnable() {
            @Override
            public void run() {
                for (int i = l.size() - 1; i >= 0; i--) {
                    Match b = l.get(i)[0], end = l.get(i)[1];
                    if (b == null || b.round != end.round) continue;
                    Match t = b.copy();
                    t.board[1].set(end.board[1]);
                    t.left[0] = 1;
                    t.left[1] = 0;
                    t.turn = 0;
                    t.phase = Match.PICK;
                    // The card has to win where a tap puts it, and it must not be what was played anyway.
                    for (int c = 0; c < t.hand[0].length; c++) {
                        if (!t.canPlay(0, c)) continue;
                        Board mine = t.board[0].copy();
                        int k = t.hand[0][c];
                        mine.place(mine.natural(k), k);
                        Battle f = new Battle(mine, t.board[1], t.charms[0], t.charms[1]).finishNow();
                        if (f.winner != 0 || f.margin() < 0.05f) continue;
                        again = t;
                        puzzled = new Lesson.Step(t.hand[0], 1, new int[0], 0, "", "", k, -1, "You lost this round. But one card wins it! Can you find it?", "Yes! " + Reason.SHORT[k] + (Kind.ALL[k].count > 1 || k == Kind.SLUG ? " win" : " wins") + " this round.");
                        tip = 1;
                        return;
                    }
                }
                float best = 0.5f;
                for (int k = 0; k < Kind.COUNT; k++) {
                    boolean in = false;
                    for (int h : m.hand[0]) in |= h == k;
                    if (in || k == said || !a.save.owns(Shore.CREATURE, k)) continue;
                    for (int h : m.hand[1]) if (Duel.margin(k, 1, h, 1) > best) { best = Duel.margin(k, 1, h, 1); bring = k; against = h; }
                }
                if (bring >= 0) { said = bring; tip = 2; }
            }
        });
    }

    private boolean advice(float y) {
        boolean p = a.strip(16, y - 14, 368, 78, 0xF1E2C2);
        a.coach(54, y + 24, 72, false);
        if (tip == 1) {
            ui.wrap("One other card wins a round you lost. Find it!", 96, y + 14, 18, 0, 236, INK, 1, true);
            a.mark(App.GO, 356, y + 25, 12, RED);
            if (p) { retry(0); return true; }
        } else {
            ui.wrap("Bring " + Reason.SHORT[bring] + "! Good against " + Reason.SHORT[against] + ".", 96, y + 14, 18, 0, 200, INK, 1, true);
            a.troupe(bring, a.save.coat[bring], a.crewColor(), 344, y + 25, 66, 0, 0, a.time % 1.6f);
            if (p) { leave(); a.chosen = keeper; a.openCrew(friendly ? App.FREE : App.KEEPER); a.pick(a.save.owns(Shore.CREATURE, bring) ? bring : -1); return true; }
        }
        return false;
    }

    private void retry(int tries) {
        Shore.Keeper k = task != null ? then : friendly ? null : keeper;
        Match from = task != null ? origin : again;
        Lesson.Step t = task != null ? task : puzzled;
        Play q = new Play(a, from.copy(), t, tries, k, task != null ? thenLevel : level, shore);
        q.origin = from;
        a.play = q;
        a.hear(Sound.START);
        a.go(App.PLAY);
    }

    private Match origin;

    // ---- Sheets ------------------------------------------------------------------------------------------------------------------------------

    private float sheet(float h) {
        a.pictures();
        float t = Math.min(1, (set() ? stateT - (task != null ? 0.7f : 0) : stateT - AWARD) * 3.5f), e = 1 - (1 - t) * (1 - t) * (1 - t);
        ui.rect(-10, -10, 420, ui.h + 20, 0, DARK, 0.42f * e);
        float y = ui.h - (h + a.bottom + 8) * e;
        ui.sheet(6, y, 388, h + 2, PAPER, 1, 7);
        return y;
    }

    private void next() {
        state = DRAFT;
        told = -1;
        stateT = 0;
        a.since = 0;
        settled = false;
        thinking = false;
        history.clear();
        for (int i = 0; i < pop.length; i++) pop[i] = 1;
        a.hear(Sound.SWISH);
    }

    private void over() {
        if (task != null) { judged(); return; }
        if (puzzle >= 0) {
            float y = sheet(212);
            ui.enso(200, y + 56, 34, 6, solvedNow ? GOLD : INK, 1, 0.7f, a.drawn(0));
            if (solvedNow) ui.circle(200, y + 56, 31, GOLD, a.drawn(0.4f));
            boolean more = puzzle + 1 < Puzzle.COUNT;
            if (a.act(solvedNow ? App.GO : App.UNDO, 60, y + 104, 280, 60, RED)) {
                if (!solvedNow) { next(); m.phase = Match.READY; } else if (more) a.startPuzzle(puzzle + 1); else leave();
                return;
            }
            if (a.button(App.LIST, 200, y + 190)) leave();
            return;
        }
        int w = m.winner();
        boolean won = w == 0;
        boolean creature = gift && keeper.gift == Shore.CREATURE;
        Shore.Keeper n = friendly ? null : a.save.next();
        float extra = (a.save.coach && !rounds.isEmpty() ? 100 : 0) + (tip != 0 && a.save.coach ? 84 : 0);
        float y = sheet((creature ? 392 : 316) + extra);
        float s = stateT - AWARD, t = Math.min(1, Math.max(0, s * 1.6f - 0.5f)), pop = t < 1 ? t * (1 + 0.5f * (float) Math.sin(t * Math.PI)) : 1, yy = y + 88;
        if (gift) {
            ui.enso(200, yy, 68, 9, GOLD, 1, 1.1f, Math.max(0, s * 1.3f - 0.2f));
            if (pop > 0.05f) a.giftPic(keeper.gift, keeper.giftId, 200, yy, 140 * pop);
            if (creature) {
                // The newcomer wants to come along: whichever card is tapped makes room for it.
                int size = Match.size(n == null ? Shore.HAND : n.size(), a.save.charms());
                boolean in = false;
                for (int i = 0; i < size; i++) in |= a.save.line[i] == keeper.giftId;
                int hit = a.cards(a.save.line, size, a.crewColor(), y + 204, 58, 66, in ? 0 : 3);
                if (hit >= 0) { a.save.bring(keeper.giftId, hit); a.hear(Sound.PLACE); a.tick(0.6f); a.store(); }
            }
        } else {
            // Whoever won jumps about among the filled rings.
            int side = w == 1 ? 1 : 0, k = m.hand[side][0];
            for (int i = 0; i < 3; i++) for (int q = 0; q < 2; q++) a.pearl(q == 0 ? 40 + i * 34 : 360 - i * 34, y + 100, 13, crewOf(q), i < m.pearls[q], 1);
            if (w >= 0) a.troupe(k, coatOf(side, k), crewOf(side), 200, y + 92 - 16 * Math.abs((float) Math.sin(a.time * 5)), 124, 0, 0, a.time % 1.1f);
        }
        float b = y + (creature ? 254 : 178);
        if (a.save.coach && !rounds.isEmpty()) { story(b + 8); b += 100; }
        if (tip != 0 && a.save.coach) { if (advice(b)) return; b += 84; }
        if (a.act(won ? App.GO : App.AGAIN, 60, b, 280, 62, RED)) {
            if (won) onwards();
            else again();
            return;
        }
        if (a.button(App.HOUSE, 90, b + 98)) { leave(); a.go(App.HOME); return; }
        if (won && a.button(App.AGAIN, 200, b + 98)) { again(); return; }
        if (a.button(App.CARDS, 310, b + 98)) { leave(); a.chosen = won && n != null ? n : keeper; a.openCrew(friendly ? App.FREE : App.KEEPER); }
    }

    /** On to whoever comes next. */
    private void onwards() {
        leave();
        Shore.Keeper n = friendly ? null : a.save.next();
        if (n != null) { a.chosen = n; a.begin(n); }
    }

    private void again() {
        a.save.resume = "";
        a.start(keeper, level, shore, friendly);
    }

    private void pause() {
        a.pictures();
        ui.rect(-10, -10, 420, ui.h + 20, 0, DARK, 0.5f);
        float y = ui.h / 2 - 140;
        ui.sheet(46, y, 308, puzzle >= 0 ? 208 : 268, PAPER, 1, 8);
        if (a.act(App.GO, 74, y + 28, 252, 74, RED)) paused = false;
        if (a.button(App.AGAIN, 130, y + 156)) {
            if (puzzle >= 0) a.startPuzzle(puzzle);
            else if (task != null) once(misses);
            else again();
            return;
        }
        if (puzzle < 0) a.save.coach = a.coachSwitch(66, y + 222, 268, a.save.coach);
        if (a.button(App.HOUSE, 270, y + 156)) { state = state == BATTLE ? AFTER : state; stop(); return; }
    }

    /** Leaves in the middle; a running battle is fought again on return. */
    private void stop() {
        a.sound.battle = false;
        keep();
        a.store();
        a.go(App.HOME);
    }
}
