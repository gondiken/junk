package tide.game;

import java.util.ArrayList;
import tide.audio.Sound;
import tide.gfx.*;
import tide.sim.*;

/** A match on the screen: picking and placing by touch, the battles, and what follows them. */
final class Play {
    private static final int DRAFT = 0, BATTLE = 1, AFTER = 2, OVER = 3;
    private static final int INK = App.INK, SOFT = App.SOFT, PAPER = App.PAPER, SAND = App.SAND, TEAL = App.TEAL, CORAL = App.CORAL, GOLD = App.GOLD, MIST = App.MIST;
    private static final float[] GROWN = {1, 1.2f, 1.4f, 1.62f};
    private static final float[] RATE = {1, 2, 4};

    private final App a;
    private final Ui ui;
    final Match m;
    private final Shore.Keeper keeper;
    private final int puzzle, level, shore;
    private final boolean friendly;
    private final int[] startLine;

    private int state = DRAFT;
    private float stateT;
    private Battle battle;
    private float acc;
    private boolean paused;
    private boolean gift, solvedNow;
    private final ArrayList<Match> history = new ArrayList<Match>();
    private float shake;

    // Where things are on the screen, in interface points.
    private float cardY, infoY, fieldTop, fieldBottom;
    private static final float CARD_W = 85, CARD_H = 116;

    // Touch: a chosen card, a card in the air, or a group being moved.
    private int chosen = -1, card = -1, group = -1, over = -1, shown = -1;
    private float fx, fy, sx, sy;
    private boolean moved, onButton;
    private final float[] cardX = new float[Kind.COUNT], cardS = new float[Kind.COUNT];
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
        this(app, k, -1, level, shore, friendly, new Match(app.save.line, k.line, charms, k.charms));
    }

    Play(App app, int puzzle) {
        this(app, null, puzzle, 0, puzzle * 5 % 8, false, new Puzzle(puzzle).match());
    }

    private Play(App app, Shore.Keeper k, int puzzle, int level, int shore, boolean friendly, Match m) {
        a = app;
        ui = app.ui;
        keeper = k;
        this.puzzle = puzzle;
        this.level = level;
        this.shore = shore;
        this.friendly = friendly;
        this.m = m;
        startLine = m.line[0].clone();
        a.world.shore = shore;
        a.sound.place = shore;
        for (int i = 0; i < cardX.length; i++) cardX[i] = -200;
        for (int i = 0; i < pop.length; i++) pop[i] = 1;
        layout();
    }

    void resumed() {
        if (m.phase == Match.DONE) throw new IllegalStateException();
    }

    /** Remembers an unfinished match. */
    void keep() {
        if (puzzle >= 0) return;
        a.save.resume = state == OVER || m.phase == Match.DONE ? "" : keeper.index + "," + level + "," + shore + "," + (friendly ? 1 : 0) + "|" + Save.ints(m.charms[0]) + "|" + m.write();
    }

    /** Finds a camera distance at which the whole field fits between the two card rows. */
    void layout() {
        ui.begin(a.pw, a.ph);
        float h = ui.h;
        cardY = h - a.bottom - CARD_H - 4;
        infoY = cardY - 66;
        fieldTop = a.top + 98;
        fieldBottom = infoY - 2;
        Camera c = a.world.cam;
        float aspect = a.pw / (float) a.ph;
        for (float d = 16; d < 60; d += 0.25f) {
            c.shift = 0;
            aim(c, d, aspect);
            c.project(5.55f, 0, 6.4f, p2);
            float wide = p2[0];
            c.project(0, 0, 6.75f, p2);
            float low = p2[1];
            c.project(0, 1.0f, -6.5f, p2);
            float high = p2[1];
            dist = d;
            float want = (fieldBottom - fieldTop) / h * 2, centre = 1 - (fieldTop + fieldBottom) / h;
            shift = centre - (low + high) / 2;
            if (wide <= 1 && high - low <= want) break;
        }
    }

    private float dist, shift;

    private void aim(Camera c, float d, float aspect) { c.look(0, 0, 0, d, 1.0f, 0, 0.36f, aspect); }

    private void camera() {
        Camera c = a.world.cam;
        c.shift = shift + (shake > 0 ? (float) Math.sin(a.time * 60) * shake * 0.006f : 0);
        aim(c, dist, a.pw / (float) a.ph);
    }

    // ---- Touch -------------------------------------------------------------------------------------------------------------

    private boolean mayPick() { return state == DRAFT && m.phase == Match.PICK && m.turn == 0 && !paused && a.detail < 0; }

    private boolean mayMove() { return state == DRAFT && !paused && a.detail < 0; }

    void down(float x, float y) {
        sx = fx = x; sy = fy = y;
        moved = false;
        over = -1;
        if (!mayMove()) return;
        if (y > cardY - 8) {
            int i = cardAt(x);
            if (i >= 0 && mayPick()) {
                card = i;
                a.hear(Sound.LIFT);
                a.tick(0.2f);
            }
        } else if (y > fieldTop && y < infoY) {
            int s = slotAt(x, y, 34);
            if (s >= 0 && m.board[0].kind[s] >= 0 && chosen < 0) {
                group = s;
                a.tick(0.2f);
            }
        }
    }

    void move(float x, float y) {
        fx = x; fy = y;
        if (Math.abs(x - sx) + Math.abs(y - sy) > 9) moved = true;
        if (moved && (card >= 0 || group >= 0)) aimAt();
    }

    /** The place under what is being carried. It floats above the finger, so that the finger does not hide it. */
    private void aimAt() {
        int was = over;
        over = -1;
        int k = card >= 0 ? m.line[0][card] : m.board[0].kind[group];
        if (fy < infoY + 26) {
            int s = slotAt(fx, fy - LIFT, 80);
            if (s >= 0 && (group >= 0 ? s != group && !(m.board[0].kind[s] == k && m.board[0].rank[s] == m.board[0].rank[group]) : m.board[0].canPlace(s, k))) over = s;
        }
        if (over >= 0 && over != was) a.tick(0.12f);
    }

    private static final float LIFT = 34;

    void up(float x, float y, boolean real) {
        fx = x; fy = y;
        int c = card, g = group, o = over;
        card = group = over = -1;
        if (!real || !mayMove()) return;
        if (c >= 0) {
            if (moved && o >= 0) { pick(c, o); return; }
            if (!moved) {
                chosen = chosen == c ? -1 : c;
                shown = -1;
                a.hear(Sound.TAP);
            } else a.hear(Sound.BACK);
            return;
        }
        if (g >= 0) {
            if (moved && o >= 0) {
                m.board[0].swap(g, o);
                pop[g] = m.board[0].kind[g] >= 0 ? 0.4f : 1;
                pop[o] = 0.4f;
                a.hear(Sound.PLACE);
                a.tick(0.4f);
                shown = -1;
            } else if (!moved) {
                shown = shown == g ? -1 : g;
                a.hear(Sound.TAP);
            }
            return;
        }
        if (moved || y < fieldTop || y > infoY) return;
        int s = slotAt(x, y, 44);
        if (chosen >= 0 && mayPick()) {
            if (s >= 0 && m.board[0].canPlace(s, m.line[0][chosen])) { pick(chosen, s); return; }
            chosen = -1;
        }
        // Tapping one of theirs tells about it.
        int t = farAt(x, y);
        if (t >= 0) { shown = Board.SLOTS + t; a.hear(Sound.TAP); }
        else if (s < 0 || m.board[0].kind[s] < 0) shown = -1;
    }

    private int cardAt(float x) {
        int n = m.window(0);
        for (int i = 0; i < n; i++) if (Math.abs(x - homeX(i)) < CARD_W * scaleOf(i) / 2 + 2) return i;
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
        float w = 36;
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

    private void pick(int c, int slot) {
        history.add(m.copy());
        boolean grow = m.board[0].kind[slot] >= 0;
        m.pick(0, c, slot);
        chosen = -1;
        shown = -1;
        pop[slot] = 0;
        a.hear(grow ? Sound.GROW : Sound.PLACE);
        a.tick(0.6f);
        puff(Board.x(slot), Board.z(slot), grow ? 0xFFE08A : 0xFFFFFF);
        if (a.save.hints < 40) a.save.hints++;
        keep();
        a.store();
    }

    private void takeBack() {
        m.set(history.remove(history.size() - 1));
        chosen = shown = -1;
        thinking = false;
        thought = null;
        a.hear(Sound.BACK);
        keep();
        a.store();
    }

    private void opponent(float dt) {
        if (state != DRAFT || m.phase == Match.PICK && m.turn != 1) return;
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
                        int[] r = Mind.choose(c, 1, level, keeper.line);
                        if (thought == c) answer = r;
                    }
                });
            }
            thinkT += dt;
            int[] r = answer;
            if (r == null || thinkT < 0.75f) return;
            thinking = false;
            thought = null;
            m.pick(1, r[0], r[1]);
            pop[Board.SLOTS + r[1]] = 0;
            a.sound.play(Sound.PLACE, 0.6f, 0, 0.85f);
            puff(Board.x(r[1]), -Board.z(r[1]), 0xFFFFFF);
            settled = false;
            keep();
        } else if (!settled) {
            // The strongest keepers have one last look at how everyone stands.
            if (level < 5 || puzzle >= 0) { settled = true; return; }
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
        chosen = shown = card = group = -1;
        history.clear();
        battle = m.battle();
        battle.watcher = watcher;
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
                        spray(x, 0.4f, z, v > 100 ? 6 : 2, 0xFFFFFF, 0.05f, 1.4f, 0.35f, 2);
                        if (v > 230) shake = Math.max(shake, 0.6f);
                    }
                    break;
                case Battle.FALL:
                    hear(Sound.REST, x, 0.45f, low);
                    for (int i = 0; i < (u.k.count > 3 ? 4 : 9); i++) bubble(x, z, u.k.radius);
                    break;
                case Battle.PUFF:
                    hear(Sound.PUFF, x, 0.8f, 1);
                    ring(x, z, v, 0.5f, 0xFFFFFF);
                    spray(x, 0.4f, z, 18, 0xF7E9C8, 0.12f, 3.4f, 0.6f, 0);
                    shake = Math.max(shake, 1);
                    a.tick(0.6f);
                    break;
                case Battle.SPARK: {
                    hear(Sound.SPARK, x, 0.5f, 1);
                    float dx = x - u.x, dz = z - u.z;
                    for (int i = 0; i <= 9; i++) {
                        float t = i / 9f, j = i == 0 || i == 9 ? 0 : 0.14f;
                        add(u.x + dx * t + r(j), 0.45f + r(j), u.z + dz * t + r(j), 0, 0, 0, 0.2f, 0.09f, i % 2 == 0 ? 0xFFF7B0 : 0xFFFFFF, 0, 0);
                    }
                    break;
                }
                case Battle.MEND:
                    hear(Sound.MEND, x, 0.4f, 1);
                    for (int i = 0; i < 4; i++) add(x + r(0.35f), 0.3f, z + r(0.35f), 0, 0.9f, 0, 0.7f, 0.07f, 0x9CF5C0, 0, 0);
                    break;
                case Battle.SHELL:
                    hear(Sound.SHELL, x, 0.5f, 1);
                    spray(x, 0.4f, z, 7, 0xC9A27A, 0.07f, 2, 0.5f, 2);
                    break;
                case Battle.BACK_UP:
                    hear(Sound.RISE, x, 0.6f, 1);
                    ring(x, z, 0.9f, 0.5f, 0xFFE08A);
                    break;
                case Battle.SPLASH:
                    hear(Sound.PLOP, x, 0.55f, 0.9f + r(0.08f));
                    ring(x, z, v, 0.35f, 0xFFFFFF);
                    spray(x, 0.1f, z, 8, 0xE9D9BE, 0.09f, 2, 0.5f, 0);
                    break;
                case Battle.INK:
                    hear(Sound.INK, x, 0.55f, 1);
                    for (int i = 0; i < 12; i++) add(x + r(1.1f), 0.25f + r(0.2f), z + r(1.1f), r(0.3f), 0.1f, r(0.3f), 2.1f, 0.62f, 0x3A2A55, 0, 0);
                    break;
                case Battle.PULL:
                    hear(Sound.SWISH, x, 0.7f, 1.2f);
                    for (int i = 0; i < 14; i++) { float t = i / 14f; add(x + (u.x - x) * t, 0.35f, z + (u.z - z) * t, 0, 0, 0, 0.35f, 0.1f, 0xF7A8C4, 0, 0); }
                    break;
                case Battle.LAND:
                    hear(Sound.PLOP, x, 0.35f, 1.3f);
                    ring(x, z, 0.5f, 0.3f, 0xFFFFFF);
                    break;
                case Battle.SHOOT:
                    if (v == Shot.BUBBLE) hear(Sound.SNAP, x, 0.24f, 1);
                    else if (v == Shot.JET) hear(Sound.SPIT, x, 0.55f, 1);
                    else if (v != Shot.PEBBLE) hear(Sound.POP, x, 0.16f, 1.1f);
                    break;
                case Battle.STING:
                    hear(Sound.POP, x, 0.22f, 0.8f);
                    ring(x, z, v + 0.6f, 0.25f, 0xF6A9CB);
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
        if (battle.over && ended > 1.5f) {
            ended = 0;
            acc = 0;
            state = AFTER;
            stateT = 0;
            a.sound.battle = false;
            int w = battle.winner;
            if (puzzle >= 0) {
                m.pearls[0] = w == 0 ? 1 : 0;
                state = OVER;
                solvedNow = w == 0;
                if (w == 0) a.save.solved[puzzle] = true;
                a.hear(w == 0 ? Sound.WIN : Sound.LOSE);
                a.store();
                return;
            }
            m.finish(w);
            if (m.phase == Match.DONE) {
                state = OVER;
                boolean won = m.winner() == 0;
                if (won && !friendly && !a.save.beaten[keeper.index]) { a.save.beaten[keeper.index] = true; gift = true; }
                a.hear(won ? Sound.WIN : Sound.LOSE);
                if (won) a.tick(0.8f);
            } else a.hear(w == 0 ? Sound.GIFT : w < 0 ? Sound.RISE : Sound.LOSE);
            keep();
            a.store();
        }
    }

    private float ended;

    // ---- Particles ----------------------------------------------------------------------------------------------------------------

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
        add(x + r(w), 0.2f + rnd.nextFloat() * 0.3f, z + r(w), r(0.15f), 1.1f + rnd.nextFloat(), r(0.15f), 1.1f + rnd.nextFloat() * 0.6f, 0.07f + rnd.nextFloat() * 0.1f, 0xFFFFFF, 1, 0);
    }

    private void puff(float x, float z, int c) {
        spray(x, 0.08f, z, 10, c, 0.12f, 1.6f, 0.55f, 0);
        ring(x, z, 0.95f, 0.4f, c);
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
            w.sprite(d[0], d[1], d[2], d[8] * (d[10] == 0 ? 1.35f - 0.35f * k : 1), (int) d[9], Math.min(1, k * 1.8f) * (d[9] == 0x3A2A55 ? 0.42f : 0.85f), (int) d[10]);
        }
    }

    // ---- Drawing the field ------------------------------------------------------------------------------------------------------------

    private int crewOf(int side) { return side == 0 ? a.crewColor() : World.THEIRS; }

    private int coatOf(int side, int k) { return side == 0 && puzzle < 0 ? a.save.coat[k] : 0; }

    /** Puts one creature on the field. */
    private void creature(int side, int k, float x, float y, float z, float yaw, float size, int flash, float flashK, float shadow) {
        float s = Creatures.SIZE[k] * size;
        a.world.rig.begin(x, y + Creatures.HOVER[k] * size, z, yaw, s, s, s);
        Creatures.pose(a.world.rig, k, st);
        a.world.add(k, coatOf(side, k), crewOf(side), flash, flashK, shadow);
    }

    private final float[] off = new float[2];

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
            float yaw = 0.22f * (float) Math.sin(a.time * 0.5f + slot * 2 + i) + (side == 0 ? 0.3f : 0);
            creature(side, k, x + off[0], y + (1 - Math.min(1, grow)) * 0.7f, z + (side == 0 ? off[1] : -off[1]), yaw, size, 0xFFFFFF, ghost, 1 - ghost);
        }
    }

    private void field(float dt) {
        World w = a.world;
        camera();
        w.floor();
        w.pad(0, 0, 5.2f, 0.035f, 0.035f, 0xFFFFFF, 0.28f, 0.05f);
        if (state == DRAFT) draftField(dt);
        else battleField(dt);
        for (float[] q : ring) {
            if (q[3] <= 0) continue;
            q[3] -= dt;
            float t = 1 - q[3] / q[4], e = 1 - (1 - t) * (1 - t);
            w.ring(q[0], q[1], q[2] * (0.3f + 0.7f * e), 0.12f * (1 - t) + 0.02f, (int) q[5], 0.7f * (1 - t));
        }
        w.marks(true);
        w.shadows();
        w.bodies();
        if (state == DRAFT) draftSigns();
        else battleSigns();
        w.marks(false);
        particles(dt, state == BATTLE && !paused ? RATE[a.save.speed] : 1);
        w.sprites();
    }

    private void draftField(float dt) {
        World w = a.world;
        int held = card >= 0 && moved ? m.line[0][card] : chosen >= 0 ? m.line[0][chosen] : -1;
        boolean moving = group >= 0 && moved;
        for (int s = 0; s < Board.SLOTS; s++) {
            float x = Board.x(s), z = Board.z(s);
            int k = m.board[0].kind[s];
            boolean free = held >= 0 ? m.board[0].canPlace(s, held) : moving;
            float al = free ? 0.26f + 0.06f * (float) Math.sin(a.time * 4 + s * 0.4f) : 0.12f;
            boolean grows = held >= 0 && k == held && free;
            if (s == over) w.pad(x, z, 0.92f, 0.84f, 0.32f, grows ? 0xFFD35C : 0xFFFFFF, 0.55f, 0.06f);
            else w.pad(x, z, 0.88f, 0.8f, 0.3f, grows ? 0xFFD35C : 0xFFFFFF, grows ? 0.5f : al, 0.04f);
            if (k >= 0 && !(moving && s == group)) w.disc(x, z, 0.72f, a.crewColor(), 0.24f, 0.18f);
            if (m.board[1].kind[s] >= 0) w.disc(x, -z, 0.72f, World.THEIRS, 0.24f, 0.18f);
        }
        // Show how far the helpers reach.
        for (int s = 0; s < Board.SLOTS; s++) {
            int k = m.board[0].kind[s];
            if ((shown == s || held >= 0 || moving) && (k == Kind.TURTLE || k == Kind.SEAHORSE || k == Kind.KELP) && !(moving && s == group)) aura(k, Board.x(s), Board.z(s), 0.5f);
        }
        int reach = held >= 0 ? held : moving ? m.board[0].kind[group] : -1;
        if (over >= 0 && (reach == Kind.TURTLE || reach == Kind.SEAHORSE || reach == Kind.KELP)) aura(reach, Board.x(over), Board.z(over), 0.9f);
        for (int side = 0; side < 2; side++)
            for (int s = 0; s < Board.SLOTS; s++) {
                int i = side * Board.SLOTS + s, k = m.board[side].kind[s];
                pop[i] = Math.min(1, pop[i] + dt * 3.2f);
                if (k < 0 || side == 0 && moving && s == group) continue;
                float lift = shown == i ? 0.12f + 0.05f * (float) Math.sin(a.time * 5) : 0;
                standing(side, s, k, m.board[side].rank[s], Board.x(s), lift, side == 0 ? Board.z(s) : -Board.z(s), pop[i], 0);
            }
        // Whatever is in the air follows the finger exactly.
        if ((card >= 0 || moving) && moved && fy < cardY + 20) {
            int k = card >= 0 ? m.line[0][card] : m.board[0].kind[group], rank = card >= 0 ? 1 : m.board[0].rank[group];
            w.cam.ground(fx / 200 - 1, 1 - (fy - LIFT) / ui.h * 2, 0.6f, p2);
            standing(0, 0, k, rank, p2[0], 0.6f, p2[1], 1, over >= 0 ? 0 : 0.25f);
        }
    }

    private void aura(int k, float x, float z, float al) {
        int c = k == Kind.TURTLE ? 0x9BD0F5 : k == Kind.SEAHORSE ? 0xFFD98A : 0xA9F0A6;
        a.world.disc(x, z, 2.55f, c, 0.13f * al, 0.25f);
        a.world.ring(x, z, 2.7f, 0.05f, c, 0.6f * al);
    }

    private void pips(float x, float z, int rank, float lift) {
        for (int i = 0; i < rank - 1; i++) {
            float dx = (i - (rank - 2) / 2f) * 0.3f;
            a.world.bar(x, lift, z, dx, 0, 0.12f, 0.12f, 0x7A5520, 0.9f);
            a.world.bar(x, lift, z, dx, 0, 0.09f, 0.09f, 0xFFD35C, 1);
        }
    }

    private void draftSigns() {
        for (int side = 0; side < 2; side++)
            for (int s = 0; s < Board.SLOTS; s++)
                if (m.board[side].kind[s] >= 0 && m.board[side].rank[s] > 1 && !(side == 0 && group == s && moved)) pips(Board.x(s), (side == 0 ? Board.z(s) : -Board.z(s)) + 0.78f, m.board[side].rank[s], 0.05f);
    }

    private float mixed(float from, float to) { return from + (to - from) * Math.min(1, acc / Battle.DT); }

    private void battleField(float dt) {
        World w = a.world;
        float run = paused || state != BATTLE ? 0 : dt * RATE[a.save.speed];
        // The tide creeping in towards the end of a long battle.
        if (battle.time > Battle.TIDE - 3) w.pad(0, 0, 6.5f, 9, 0.5f, 0x2C7FA8, Math.min(0.22f, (battle.time - Battle.TIDE + 3) * 0.02f), 1);
        for (int side = 0; side < 2; side++)
            for (Unit u : battle.team[side]) {
                if (!u.alive && u.sinceFall > 0.8f) continue;
                float x = mixed(u.px, u.x), z = mixed(u.pz, u.z), fall = u.alive ? 0 : Math.min(1, u.sinceFall / 0.8f);
                boolean first = u.yaw > 8;
                if (first) u.yaw = side == 0 ? 0.3f : 0;
                float want = side == 0 ? (float) Math.PI : 0;
                Unit look = u.aim != null && u.aim.alive ? u.aim : null;
                if (look != null && (look.x - u.x) * (look.x - u.x) + (look.z - u.z) * (look.z - u.z) > 0.01f) want = (float) Math.atan2(look.x - u.x, look.z - u.z);
                if (u.leap >= 0) want = (float) Math.atan2(u.leapX1 - u.leapX0, u.leapZ1 - u.leapZ0);
                if (battle.over) want = 0.3f;
                if (!u.k.still() || u.k.id == Kind.ANEMONE) {
                    float d = want - u.yaw;
                    while (d > Math.PI) d -= 2 * Math.PI;
                    while (d < -Math.PI) d += 2 * Math.PI;
                    u.yaw += d * (1 - (float) Math.exp(-run * 9));
                }
                u.stride += (u.moving - u.stride) * (1 - (float) Math.exp(-run * 8));
                st.t = a.time * 1.15f + u.slot * 1.37f + u.index * 0.61f + side * 0.5f;
                st.walk = u.walked + (float) Math.sqrt((x - u.px) * (x - u.px) + (z - u.pz) * (z - u.pz));
                st.move = u.stride;
                st.attack = u.sinceAttack + (acc < Battle.DT ? acc : Battle.DT);
                st.hit = u.sinceHit + (acc < Battle.DT ? acc : Battle.DT);
                if (battle.over && side == battle.winner) st.attack = (a.time + u.slot * 0.17f) % 0.9f;
                st.leap = u.leap;
                st.bare = u.maxShell > 0 && u.shell <= 0;
                st.puffed = u.puffed;
                st.down = u.down;
                float y = u.leap >= 0 ? (float) Math.sin(Math.min(1, u.leap) * Math.PI) * 2.3f : 0;
                float size = GROWN[u.rank] * (1 - fall * fall);
                float red = u.sinceHit < 0.12f ? 0.38f * (1 - u.sinceHit / 0.12f) : 0;
                int c = 0xFFFFFF;
                if (u.slow > 0) { c = 0x3A2A55; red = 0.4f; }
                else if (u.venomTime > 0 && red < 0.2f) { c = 0x7ED957; red = 0.22f + 0.08f * (float) Math.sin(a.time * 8); }
                if (u.alive) w.disc(x, z, u.k.radius * GROWN[u.rank] * 0.95f, crewOf(side), 0.34f, 0.12f);
                creature(side, u.k.id, x, y + fall * 0.5f, z, u.yaw + fall * 3, size, c, red, 1 - fall);
                if (u.up() && (u.k.id == Kind.TURTLE || u.k.id == Kind.SEAHORSE || u.k.id == Kind.KELP)) aura(u.k.id, x, z, 0.35f);
            }
        float f = Math.min(1, acc / Battle.DT) * Battle.DT;
        for (Shot s : battle.shots) {
            float t = Math.min(1, (s.t + f) / s.time), x = s.x0 + (s.x1 - s.x0) * t, z = s.z0 + (s.z1 - s.z0) * t;
            switch (s.type) {
                case Shot.BUBBLE: w.sprite(x, 0.42f, z, 0.17f, 0xFFFFFF, 1, 1); w.sprite(x, 0.42f, z, 0.1f, 0xFFD5C4, 0.8f, 0); break;
                case Shot.JET:
                    for (int i = 0; i < 7; i++) {
                        float q = Math.max(0, t - i * 0.035f), h = 0.7f + (float) Math.sin(q * Math.PI) * 0.7f;
                        w.sprite(s.x0 + (s.x1 - s.x0) * q, h, s.z0 + (s.z1 - s.z0) * q, 0.15f - i * 0.015f, i < 2 ? 0xFFFFFF : 0x9FE0F5, 0.95f - i * 0.1f, 2);
                    }
                    break;
                case Shot.PEBBLE:
                    w.disc(s.x1, s.z1, 1.1f, 0x17343F, 0.07f + 0.1f * t, 0.15f);
                    w.sprite(x, 0.7f + (float) Math.sin(t * Math.PI) * 2.6f, z, 0.17f, 0x8B7768, 1, 2);
                    w.sprite(x - 0.04f, 0.76f + (float) Math.sin(t * Math.PI) * 2.6f, z, 0.07f, 0xD9C9BC, 0.9f, 0);
                    break;
                case Shot.INK: w.sprite(x, 0.5f + (float) Math.sin(t * Math.PI) * 0.8f, z, 0.26f, 0x3A2A55, 0.9f, 0); break;
                case Shot.VENOM: w.sprite(x, 0.35f, z, 0.13f, 0x86E05A, 1, 2); w.sprite(x, 0.35f, z, 0.24f, 0xC5F79A, 0.5f, 0); break;
                default: w.sprite(x, 0.55f, z, 0.1f, 0xFFF1C9, 1, 2);
            }
        }
        // Discs under pebbles were added after the marks list began, so they are drawn with it.
    }

    private void battleSigns() {
        for (int side = 0; side < 2; side++)
            for (Unit u : battle.team[side]) {
                if (!u.up()) continue;
                boolean small = u.k.count > 3;
                float share = u.hp / u.maxHp, w = small ? 0.2f : 0.3f + u.k.radius * 0.35f;
                if (small && share > 0.99f || battle.over) continue;
                float x = mixed(u.px, u.x), z = mixed(u.pz, u.z), y = (Creatures.HOVER[u.k.id] + 0.75f + u.k.radius * 0.7f) * GROWN[u.rank];
                if (small) y = 0.95f;
                World o = a.world;
                float h = small ? 0.035f : 0.06f;
                o.bar(x, y, z, 0, 0, w + 0.04f, h + 0.04f, 0x12303A, 0.6f);
                float full = Math.max(0.02f, w * share);
                o.bar(x, y, z, full - w, 0, full, h, crewOf(side), 1);
                if (u.shell > 0) { float q = w * u.shell / u.maxShell; o.bar(x, y, z, q - w, h * 1.9f, q, h * 0.6f, 0xFFF3DC, 1); }
                if (u.rank > 1 && u.index == 0) pips(x, z, u.rank, y + 0.24f);
            }
    }

    // ---- Frame ---------------------------------------------------------------------------------------------------------------------------

    void frame(float dt) {
        a.world.shore = shore;
        for (int i = 0; i < quiet.length; i++) quiet[i] -= dt;
        shake = Math.max(0, shake - dt * 3.5f);
        stateT += dt;
        if (!paused) opponent(dt);
        battle(dt);
        field(dt);
        boolean sheet = paused || state == AFTER || state == OVER || a.detail >= 0;
        a.live = !sheet;
        header();
        if (state == DRAFT) tray(dt);
        if (state == BATTLE) battleBar();
        a.live = a.detail < 0;
        if (paused) pause();
        else if (state == AFTER) after();
        else if (state == OVER) over();
        a.details();
    }

    void back() {
        if (state == OVER) leave();
        else if (state == AFTER) next();
        else paused = !paused;
    }

    private void leave() {
        keep();
        a.store();
        a.go(puzzle >= 0 ? App.PUZZLES : friendly ? App.FREE : App.JOURNEY);
    }

    private void header() {
        float y = a.top;
        ui.shadow(12, y, 40, 40, 20, 0.15f);
        ui.circle(32, y + 20, 20, PAPER, 1);
        ui.rect(26, y + 13, 4, 14, 2, INK, 1);
        ui.rect(34, y + 13, 4, 14, 2, INK, 1);
        if (a.tap(2, y - 8, 60, 58)) { paused = true; a.hear(Sound.TAP); }
        ui.shadow(62, y, 276, 40, 20, 0.15f);
        ui.rect(62, y, 276, 40, 20, PAPER, 1);
        if (puzzle >= 0) ui.text("Puzzle " + (puzzle + 1), 200, y + 20, 17, 0.5f, INK, 1, true);
        else {
            for (int i = 0; i < Match.PEARLS; i++) {
                a.pearl(84 + i * 21, y + 20, 8, i < m.pearls[0]);
                a.pearl(316 - i * 21, y + 20, 8, i < m.pearls[1]);
            }
            ui.rect(75, y + 33, 60, 3, 1.5f, a.crewColor(), 1);
            ui.rect(265, y + 33, 60, 3, 1.5f, World.THEIRS, 1);
            String n = keeper.name;
            float size = ui.width(n, 15, true) > 116 ? 12 : 15;
            ui.text(n, 200, y + 14, size, 0.5f, INK, 1, true);
            ui.text("Round " + m.round, 200, y + 29, 10.5f, 0.5f, SOFT, 1, false);
        }
        if (puzzle >= 0) return;
        // Their line, always in view.
        int w = m.window(1);
        float ly = y + 68;
        ui.rect(26, ly - 21, 58 * w - 2, 42, 21, World.THEIRS, m.phase == Match.PICK && m.turn == 1 && state == DRAFT ? 0.75f : 0.45f);
        for (int i = 0; i < 6; i++) {
            float x = 26 + 58 * (i + 0.5f) + (i < w ? -1 : 2), r = i < w ? 18 : 15;
            ui.circle(x, ly, r, PAPER, i < w ? 1 : 0.75f);
            a.pic(m.line[1][i], World.THEIRS, x, ly - 1, r * 2.1f);
            if (state == DRAFT && a.tap(x - 28, ly - 22, 56, 44)) { a.detail = m.line[1][i]; a.hear(Sound.TAP); }
        }
        if (state == DRAFT && m.phase == Match.PICK && m.turn == 1) for (int i = 0; i < 3; i++) ui.circle(380, ly - 8 + i * 8, 2.6f, 0xFFFFFF, 0.4f + 0.6f * Math.max(0, (float) Math.sin(a.time * 6 - i)));
    }

    private float homeX(int i) {
        int n = m.window(0);
        if (i < n) { float w = CARD_W * scaleOf(0) + 6; return 10 + w * (i + 0.5f); }
        float left = 10 + (CARD_W * scaleOf(0) + 6) * n + 4;
        return left + (394 - left) * (i - n + 0.5f) / (6 - n);
    }

    private float scaleOf(int i) { return m.window(0) == 4 ? 0.83f : 1; }

    private void tray(float dt) {
        ui.soft(-40, infoY + 20, 480, ui.h - infoY + 60, 30, Look.ALL[shore].low, 0.62f, 26);
        boolean ready = m.phase == Match.READY;
        int n = m.window(0);
        float ease = 1 - (float) Math.exp(-dt * 13);
        // The waiting cards first, so that the ones on offer lie above them.
        for (int i = 5; i >= 0; i--) {
            int k = m.line[0][i];
            boolean front = i < n;
            float to = homeX(i), s = front ? scaleOf(i) : 0.44f;
            if (cardX[k] < -100) { cardX[k] = to + 200; cardS[k] = s; }
            cardX[k] += (to - cardX[k]) * ease;
            cardS[k] += (s - cardS[k]) * ease;
            if (card == i && moved && fy < cardY + 6) continue;
            float w = CARD_W * cardS[k], h = CARD_H * cardS[k], cy = cardY + CARD_H - h / 2 - (chosen == i ? 9 : 0), x = cardX[k];
            if (!front) cy = cardY + CARD_H - 40;
            if (card == i && moved) { x += fx - sx; cy += Math.min(0, fy - sy); }
            boolean on = front && m.phase == Match.PICK && m.turn == 0;
            if (front) {
                ui.shadow(x - w / 2, cy - h / 2, w, h, 16, 0.22f);
                ui.rect(x - w / 2, cy - h / 2, w, h, 16, PAPER, 1);
                if (chosen == i) ui.ring2(x - w / 2, cy - h / 2, w, h, 16, 3, CORAL);
                ui.circle(x, cy - h * 0.13f, w * 0.38f, on ? 0xFBDDCF : MIST, 1);
                a.pic(k, coatOf(0, k), a.crewColor(), x, cy - h * 0.13f, w * 0.86f, 0.45f + (chosen == i ? (float) Math.sin(a.time * 2) * 0.4f : 0), PAPER, on ? 0 : 0.35f);
                String nm = Kind.ALL[k].name;
                float size = Math.min(12.5f, 12.5f * (w - 8) / Math.max(1, ui.width(nm, 12.5f, true)));
                ui.text(nm, x, cy + h * 0.29f, size, 0.5f, INK, 1, true);
                ui.text(Kind.ALL[k].role, x, cy + h * 0.41f, 10.5f, 0.5f, SOFT, 1, false);
            } else {
                ui.circle(x, cy, 18, PAPER, 0.8f);
                a.pic(k, coatOf(0, k), a.crewColor(), x, cy - 1, 37, 0.45f, PAPER, 0.25f);
                if (a.tap(x - 21, cy - 24, 42, 48)) { a.detail = k; a.hear(Sound.TAP); }
            }
        }
        float left = homeX(n) - 16;
        ui.text("then", left + 2, cardY + 40, 11, 0, 0xFFFFFF, 0.85f, false);
        a.pictures();

        // What is chosen, or whose turn it is.
        int info = chosen >= 0 ? m.line[0][chosen] : card >= 0 && moved ? m.line[0][card] : shown >= 0 ? m.board[shown / Board.SLOTS].kind[shown % Board.SLOTS] : -1;
        if (info >= 0) {
            ui.rect(10, infoY + 2, 380, 56, 18, PAPER, 0.97f);
            Kind k = Kind.ALL[info];
            int rank = shown >= 0 && chosen < 0 && card < 0 ? m.board[shown / Board.SLOTS].rank[shown % Board.SLOTS] : 1;
            ui.text(k.name + (rank > 1 ? "  \u00b7  grown " + (rank == 2 ? "once" : "twice") : ""), 24, infoY + 17, 15, 0, INK, 1, true);
            ui.text(k.about, 24, infoY + 40, Math.min(12.5f, 12.5f * 352 / ui.width(k.about, 12.5f, false)), 0, SOFT, 1, false);
            ui.text("More", 376, infoY + 17, 13, 1, TEAL, 1, true);
            if (a.tap(310, infoY, 90, 40)) { a.detail = info; a.hear(Sound.TAP); }
        } else if (ready) {
            boolean set = settled || puzzle >= 0;
            if (a.button(set ? "Begin" : "They are having one last look", 96, infoY + 3, 208, 54, set ? CORAL : 0x8FA7A8, 0xFFFFFF) && set) { begin(); return; }
        } else {
            boolean me = m.turn == 0;
            String s = me ? "Your pick" : keeper.name + (keeper.name.endsWith("s") ? "\u2019" : "\u2019s") + " pick";
            String t = me ? hint() : "Your creatures can still be moved.";
            float w = Math.max(ui.width(s, 16, true), ui.width(t, 12, false)) + 36, cx = Math.min(200, 304 - w / 2);
            if (!canTakeBack()) cx = 200;
            ui.rect(cx - w / 2, infoY + 6, w, 48, 24, 0x0E2D38, 0.5f);
            ui.text(s, cx, infoY + 21, 16, 0.5f, 0xFFFFFF, 1, true);
            ui.text(t, cx, infoY + 40, 12, 0.5f, 0xFFFFFF, 0.9f, false);
        }
        if (canTakeBack() && info < 0) {
            float x = 350, y = infoY + 30;
            ui.shadow(x - 38, y - 20, 80, 40, 20, 0.15f);
            ui.rect(x - 38, y - 20, 80, 40, 20, PAPER, 1);
            ui.text("Take back", x + 2, y, 13.5f, 0.5f, INK, 1, true);
            if (a.tap(x - 44, y - 26, 94, 52)) takeBack();
        }
    }

    private boolean canTakeBack() { return a.save.takeBack && !history.isEmpty() && state == DRAFT; }

    private String hint() {
        int h = a.save.hints, l = m.left[0];
        if (h == 0) return "Drag a creature onto the sand.";
        if (h == 1) return "A picked card goes to the back of your line.";
        if (h == 2) return "Big ones in front, shooters behind.";
        if (h == 3) return "On the same creature, a card makes it grow.";
        if (h == 4) return "Tap anyone to read what they do.";
        return l + (l == 1 ? " pick left" : " picks left") + " this round";
    }

    private void battleBar() {
        float y = ui.h - a.bottom - 56;
        for (int s = 0; s < 2; s++) {
            float h = battle.health(s), yy = y - 26 + s * -14;
            ui.rect(60, yy, 280, 8, 4, 0x0E2D38, 0.45f);
            ui.rect(60, yy, Math.max(8, 280 * h), 8, 4, crewOf(s), 1);
        }
        for (int i = 0; i < 3; i++) {
            float x = 118 + i * 56;
            boolean on = a.save.speed == i;
            ui.rect(x, y, 52, 40, 20, on ? PAPER : 0x0E2D38, on ? 1 : 0.4f);
            for (int j = 0; j <= i; j++) {
                float cx = x + 26 + (j - i / 2f) * 9;
                ui.line(cx - 2.5f, y + 14, cx + 3, y + 20, 2.8f, on ? INK : 0xFFFFFF, 1);
                ui.line(cx + 3, y + 20, cx - 2.5f, y + 26, 2.8f, on ? INK : 0xFFFFFF, 1);
            }
            if (a.tap(x - 2, y - 6, 56, 52)) { a.save.speed = i; a.hear(Sound.TAP); }
        }
    }

    // ---- Sheets ------------------------------------------------------------------------------------------------------------------------------

    private float sheet(float h) {
        a.pictures();
        float t = Math.min(1, stateT * 3.5f), e = 1 - (1 - t) * (1 - t) * (1 - t);
        ui.rect(-10, -10, 420, ui.h + 20, 0, 0x0E2D38, 0.32f * e);
        float y = ui.h - (h + a.bottom + 8) * e;
        a.panel(8, y, 384, h, 30);
        return y;
    }

    /** The two who did most on each side: what they dealt, held off and mended. */
    private void doers(float y) {
        for (int s = 0; s < 2; s++) {
            float x = s == 0 ? 22 : 206;
            ui.rect(x, y, 172, 104, 20, s == 0 ? 0xFBDDCF : 0xD5E0F7, 1);
            ui.text(s == 0 ? "Your best" : "Their best", x + 14, y + 15, 12, 0, SOFT, 1, true);
            int first = -1;
            for (int j = 0; j < 2; j++) {
                int b = -1;
                for (int i = 0; i < Board.SLOTS; i++) if (m2.kind[s][i] >= 0 && i != first && (b < 0 || score(s, i) > score(s, b))) b = i;
                if (b < 0) break;
                if (j == 0) first = b;
                float yy = y + 43 + j * 38;
                a.pic(m2.kind[s][b], coatOf(s, m2.kind[s][b]), crewOf(s), x + 28, yy, 40, 0.45f, 0, 0);
                ui.text(Kind.ALL[m2.kind[s][b]].name, x + 52, yy - 8, 12.5f, 0, INK, 1, true);
                float d = battle.dealt[s][b], h = battle.mended[s][b], t = battle.taken[s][b];
                ui.text(h > d ? Math.round(h) + " mended" : t > d * 1.5f ? Math.round(t) + " held off" : Math.round(d) + " damage", x + 52, yy + 8, 11.5f, 0, SOFT, 1, false);
            }
        }
    }

    private float score(int s, int i) { return battle.dealt[s][i] + battle.mended[s][i] + battle.taken[s][i] * 0.6f; }

    /** The boards as they were in the battle that has just ended. */
    private static final class Kinds { int[][] kind = new int[2][]; }
    private final Kinds m2 = new Kinds();

    private void remember() {
        for (int s = 0; s < 2; s++) {
            m2.kind[s] = new int[Board.SLOTS];
            java.util.Arrays.fill(m2.kind[s], -1);
            for (Unit u : battle.team[s]) m2.kind[s][u.slot] = u.k.id;
        }
    }

    private void after() {
        remember();
        float y = sheet(298);
        int w = m.lastWinner;
        ui.text(w == 0 ? "The round is yours" : w == 1 ? "This round goes to " + keeper.name : "A draw. No pearl for anyone.", 200, y + 32, w == 1 && keeper.name.length() > 10 ? 18 : 22, 0.5f, INK, 1, true);
        for (int i = 0; i < 3; i++) {
            float grow = w == 0 && i == m.pearls[0] - 1 || w == 1 && i == m.pearls[1] - 1 ? Math.min(1, Math.max(0, stateT * 2.2f - 0.5f)) : 1;
            a.pearl(78 + i * 32, y + 66, 12 * (w == 0 && i == m.pearls[0] - 1 ? 0.5f + 0.5f * grow : 1), i < m.pearls[0]);
            a.pearl(322 - i * 32, y + 66, 12 * (w == 1 && i == m.pearls[1] - 1 ? 0.5f + 0.5f * grow : 1), i < m.pearls[1]);
        }
        ui.text(w == 0 ? "They pick last now" : w == 1 ? "You pick last now" : "Same order as before", 200, y + 90, 12.5f, 0.5f, SOFT, 1, false);
        doers(y + 106);
        if (a.button("Round " + m.round, 60, y + 224, 280, 58, CORAL, 0xFFFFFF)) next();
    }

    private void next() {
        state = DRAFT;
        stateT = 0;
        settled = false;
        thinking = false;
        history.clear();
        for (int i = 0; i < pop.length; i++) pop[i] = 0.55f;
        a.hear(Sound.SWISH);
    }

    private void over() {
        remember();
        if (puzzle >= 0) {
            float y = sheet(218);
            ui.text(solvedNow ? "Solved" : "Not quite", 200, y + 36, 26, 0.5f, INK, 1, true);
            ui.text(solvedNow ? "That was one way. There may be others." : "Everything is still where you put it.", 200, y + 66, 14, 0.5f, SOFT, 1, false);
            if (solvedNow) {
                boolean more = puzzle + 1 < Puzzle.COUNT;
                if (a.button(more ? "Next puzzle" : "Done", 60, y + 90, 280, 56, CORAL, 0xFFFFFF)) { if (more) a.startPuzzle(puzzle + 1); else leave(); return; }
            } else if (a.button("Change something", 60, y + 90, 280, 56, CORAL, 0xFFFFFF)) { next(); m.phase = Match.READY; return; }
            if (a.button(solvedNow ? "All puzzles" : "Start over", 60, y + 156, 280, 46, SAND, INK)) { if (solvedNow) leave(); else a.startPuzzle(puzzle); }
            return;
        }
        int w = m.winner();
        boolean won = w == 0;
        float y = sheet(gift ? 372 : 296);
        ui.text(won ? "The shore is yours" : w < 0 ? "The tide calls it even" : "Their tide, this time", 200, y + 34, 24, 0.5f, INK, 1, true);
        ui.text(won ? keeper.name + " waves you on." : "Nothing is lost. The same match is waiting for you.", 200, y + 62, 13.5f, 0.5f, SOFT, 1, false);
        float yy = y + 82;
        if (gift) {
            float t = Math.min(1, Math.max(0, stateT * 1.6f - 0.5f)), pop = t < 1 ? t * (1 + 0.5f * (float) Math.sin(t * Math.PI)) : 1;
            ui.rect(22, yy, 356, 176, 24, 0xFCEBC4, 1);
            ui.soft(140, yy + 8, 120, 120, 60, 0xFFFFFF, 0.8f, 20);
            if (pop > 0.05f) a.giftPic(keeper.gift, keeper.giftId, 200, yy + 66, 112 * pop);
            ui.text(App.giftName(keeper.gift, keeper.giftId), 200, yy + 138, 18, 0.5f, INK, 1, true);
            ui.text(App.giftAbout(keeper.gift, keeper.giftId), 200, yy + 160, Math.min(12, 12 * 340 / ui.width(App.giftAbout(keeper.gift, keeper.giftId), 12, false)), 0.5f, SOFT, 1, false);
            if (a.button("Take it along", 60, yy + 190, 280, 56, CORAL, 0xFFFFFF)) { a.chosen = keeper; leave(); }
            if (a.tap(100, yy + 248, 200, 40)) { leave(); a.openCrew(App.JOURNEY); }
            ui.text("Open crew", 200, yy + 266, 14, 0.5f, TEAL, 1, true);
            return;
        }
        doers(yy);
        if (a.button(won ? "Done" : "Try again", 60, y + 200, 280, 50, CORAL, 0xFFFFFF)) {
            if (won) leave();
            else again();
            return;
        }
        if (a.tap(40, y + 254, 150, 40)) { if (won) again(); else leave(); return; }
        ui.text(won ? "Play again" : "Leave", 122, y + 272, 14, 0.5f, TEAL, 1, true);
        if (a.tap(210, y + 254, 150, 40)) { leave(); a.chosen = keeper; a.openCrew(friendly ? App.FREE : App.KEEPER); return; }
        ui.text("Change crew", 278, y + 272, 14, 0.5f, TEAL, 1, true);
    }

    private void again() {
        a.save.resume = "";
        a.start(keeper, level, shore, friendly);
    }

    private void pause() {
        a.pictures();
        ui.rect(-10, -10, 420, ui.h + 20, 0, 0x0E2D38, 0.45f);
        float y = ui.h / 2 - 170;
        a.panel(50, y, 300, 330, 30);
        ui.text("Paused", 200, y + 38, 24, 0.5f, INK, 1, true);
        ui.text(puzzle >= 0 ? "Puzzle " + (puzzle + 1) : keeper.name + ", " + Shore.NAME[shore], 200, y + 64, 13.5f, 0.5f, SOFT, 1, false);
        if (a.button("Go on", 74, y + 86, 252, 54, CORAL, 0xFFFFFF)) paused = false;
        if (a.button("Start over", 74, y + 152, 252, 46, SAND, INK)) {
            if (puzzle >= 0) a.startPuzzle(puzzle);
            else again();
            return;
        }
        if (a.button("Leave", 74, y + 208, 252, 46, SAND, INK)) { state = state == BATTLE ? AFTER : state; stop(); return; }
        ui.text(puzzle >= 0 ? "" : "You can carry on from the first screen.", 200, y + 284, 12.5f, 0.5f, SOFT, 1, false);
        boolean on = a.save.effects + a.save.ambience + a.save.music > 0;
        ui.text(on ? "" : "Sound is off", 200, y + 304, 12, 0.5f, SOFT, 1, false);
    }

    /** Leaves in the middle; a running battle is fought again on return. */
    private void stop() {
        a.sound.battle = false;
        keep();
        a.store();
        a.go(App.HOME);
    }
}
