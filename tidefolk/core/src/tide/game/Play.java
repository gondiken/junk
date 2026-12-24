package tide.game;

import java.util.ArrayList;
import tide.audio.Sound;
import tide.gfx.*;
import tide.sim.*;

/** A match on the screen: picking and placing by touch, the battles, and what follows them. */
final class Play {
    private static final int DRAFT = 0, BATTLE = 1, AFTER = 2, OVER = 3;
    private static final int INK = App.INK, SOFT = App.SOFT, PAPER = App.PAPER, RED = App.RED, GOLD = App.GOLD, DARK = App.DARK;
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
    private static final float CARD_W = 88, CARD_H = 122;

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
        fieldTop = a.top + 108;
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
        puff(Board.x(slot), Board.z(slot), grow ? GOLD : a.crewColor());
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
            puff(Board.x(r[1]), -Board.z(r[1]), World.THEIRS);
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
        if (battle.over && ended > 1.5f) {
            ended = 0;
            acc = 0;
            state = AFTER;
            stateT = 0;
            a.since = 0;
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
        if (state == DRAFT) draftSigns();
        else battleSigns();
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
        int held = card >= 0 && moved ? m.line[0][card] : chosen >= 0 ? m.line[0][chosen] : -1;
        boolean moving = group >= 0 && moved;
        for (int s = 0; s < Board.SLOTS; s++) {
            float x = Board.x(s), z = Board.z(s);
            int k = m.board[0].kind[s];
            boolean free = held >= 0 ? m.board[0].canPlace(s, held) : moving;
            boolean grows = held >= 0 && k == held && free;
            int crew = w.ink(a.crewColor());
            // Every place is a ring in thin ink; the ones that are open fill with a wash.
            if (s == over) { w.blot(x, z, 0.86f, grows ? GOLD : crew, 0.55f, s); w.ring(x, z, 0.92f, 0.2f, grows ? GOLD : crew, 1, s, 1); }
            else if (free) { w.blot(x, z, 0.74f, grows ? GOLD : crew, 0.2f + 0.05f * (float) Math.sin(a.time * 4 + s * 0.4f), s); w.ring(x, z, 0.8f, 0.11f, grows ? GOLD : crew, 0.85f, s, 1); }
            else w.ring(x, z, 0.78f, 0.07f, ink(), 0.34f, s * 0.7f, 1);
            if (k >= 0 && !(moving && s == group)) w.blot(x, z, 0.76f, crew, 0.24f, s + 0.3f);
            if (m.board[1].kind[s] >= 0) w.blot(x, -z, 0.76f, w.ink(World.THEIRS), 0.24f, s + 0.6f);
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
        int c = k == Kind.TURTLE ? ink() : k == Kind.SEAHORSE ? GOLD : Look.ALL[shore].pigment;
        a.world.ring(x, z, 2.7f, 0.16f, c, 0.7f * al, k + x, 1);
        a.world.blot(x, z, 2.5f, c, 0.10f * al, k);
    }

    /** How often a creature has grown: gold seals. */
    private void pips(float x, float z, int rank, float lift) {
        for (int i = 0; i < rank - 1; i++) {
            float dx = (i - (rank - 2) / 2f) * 0.36f;
            a.world.seal(x, lift, z, dx, 0.17f, INK, 1);
            a.world.seal(x, lift, z, dx, 0.13f, 0xE6B23C, 1);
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
        if (battle.time > Battle.TIDE - 3) w.blot(0, 0, 11, Look.ALL[shore].pigment, Math.min(0.45f, (battle.time - Battle.TIDE + 3) * 0.04f), 0.4f);
        for (int side = 0; side < 2; side++)
            for (Unit u : battle.team[side]) {
                float x = mixed(u.px, u.x), z = mixed(u.pz, u.z), fall = u.alive ? 0 : Math.min(1, u.sinceFall / 0.3f);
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
                float size = GROWN[u.rank];
                float red = u.sinceHit < 0.12f ? 0.38f * (1 - u.sinceHit / 0.12f) : 0;
                int c = PAPER;
                if (u.slow > 0) { c = ink(); red = 0.5f; }
                else if (u.venomTime > 0 && red < 0.2f) { c = 0x7FA03A; red = 0.34f + 0.08f * (float) Math.sin(a.time * 8); }
                if (u.alive) w.blot(x, z, u.k.radius * GROWN[u.rank] * 1.15f, w.ink(crewOf(side)), 0.26f, u.slot + u.index);
                if (fall == 0) creature(side, u.k.id, x, y, z, u.yaw, size, c, red, 1);
                else {
                    // Whoever falls is pressed flat, and leaves a print on the paper until the round is over.
                    float s = Creatures.SIZE[u.k.id] * size;
                    st.attack = st.hit = 9;
                    st.move = 0;
                    st.t = u.slot + u.index;
                    w.rig.begin(x, 0.03f + Creatures.HOVER[u.k.id] * size * (1 - fall), z, u.yaw, s * (1 + 0.06f * fall), s * Math.max(0.015f, 1 - fall), s * (1 + 0.06f * fall));
                    Creatures.pose(w.rig, u.k.id, st);
                    w.add(u.k.id, coatOf(side, u.k.id), crewOf(side), c, 0, 0, Math.min(0.99f, Math.max(0.34f, 1.25f - u.sinceFall * 0.55f)));
                }
                if (u.up() && (u.k.id == Kind.TURTLE || u.k.id == Kind.SEAHORSE || u.k.id == Kind.KELP)) aura(u.k.id, x, z, 0.35f);
            }
        float f = Math.min(1, acc / Battle.DT) * Battle.DT;
        for (Shot s : battle.shots) {
            float t = Math.min(1, (s.t + f) / s.time), x = s.x0 + (s.x1 - s.x0) * t, z = s.z0 + (s.z1 - s.z0) * t;
            int ink = ink(), crew = w.ink(crewOf(s.from.side));
            switch (s.type) {
                case Shot.BUBBLE: w.sprite(x, 0.42f, z, 0.24f, ink, 1, 1); w.sprite(x, 0.42f, z, 0.12f, crew, 1, 2); break;
                case Shot.JET: {
                    float q = Math.max(0, t - 0.22f), h0 = 0.7f + (float) Math.sin(q * Math.PI) * 0.7f, h1 = 0.7f + (float) Math.sin(t * Math.PI) * 0.7f, bx = s.x0 + (s.x1 - s.x0) * q, bz = s.z0 + (s.z1 - s.z0) * q;
                    w.streak(x, h1, z, bx, h0, bz, 0.15f, crew, 1, s.x0);
                    w.sprite(x, h1, z, 0.15f, crew, 1, 2);
                    break;
                }
                case Shot.PEBBLE:
                    w.blot(s.x1, s.z1, 1.1f, ink, 0.08f + 0.14f * t, 0.3f);
                    w.sprite(x, 0.7f + (float) Math.sin(t * Math.PI) * 2.6f, z, 0.24f, ink, 1, 2);
                    break;
                case Shot.INK: w.sprite(x, 0.5f + (float) Math.sin(t * Math.PI) * 0.8f, z, 0.3f, ink, 1, 2); break;
                case Shot.VENOM: w.sprite(x, 0.35f, z, 0.17f, 0x7FA03A, 1, 2); break;
                default: w.sprite(x, 0.55f, z, 0.13f, crew, 1, 2);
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
                float h = small ? 0.06f : 0.10f;
                // The health left is a loaded stroke over a dry one.
                float full = Math.max(0.05f, w * share);
                o.bar(x, y, z, 0, 0, w + 0.07f, h + 0.05f, Look.ALL[shore].paper, 0.8f, 0.2f);
                o.bar(x, y, z, 0, 0, w, h * 0.4f, ink(), 0.45f, 0.4f);
                o.bar(x, y, z, full - w, 0, full + 0.02f, h, o.ink(crewOf(side)), 1, 0.9f);
                if (u.shell > 0) { float q = w * u.shell / u.maxShell; o.bar(x, y, z, q - w, h * 2f, q, h * 0.8f, ink(), 1, 0.6f); }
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
        else { paused = !paused; a.since = 0; }
    }

    private void leave() {
        keep();
        a.store();
        a.go(puzzle >= 0 ? App.PUZZLES : friendly ? App.FREE : App.JOURNEY);
    }

    /** A strip of paper across the top: who plays, the score, and their line or how both sides are doing. */
    private void header() {
        float y = a.top;
        ui.sheet(-14, -30, 428, y + 132, PAPER, 1, 5);
        boolean p = a.pressing(0, y - 8, 62, 58);
        ui.dab(25, y + 9, 25, y + 32, p ? 9 : 6.5f, INK, 1, 0.3f, 1);
        ui.dab(37, y + 9, 37, y + 32, p ? 9 : 6.5f, INK, 1, 0.8f, 1);
        if (a.tap(0, y - 8, 62, 58)) { paused = true; a.since = 0; a.hear(Sound.TAP); }
        if (puzzle >= 0) ui.text("Puzzle " + (puzzle + 1), 200, y + 20, 22, 0.5f, INK, 1, true);
        else {
            for (int i = 0; i < Match.PEARLS; i++) {
                a.pearl(80 + i * 25, y + 20, 10.5f, a.crewColor(), i < m.pearls[0], 1);
                a.pearl(378 - i * 25, y + 20, 10.5f, World.THEIRS, i < m.pearls[1], 1);
            }
            a.say(keeper.name, 229, y + 13, 18, 0.5f, INK, 152, true);
            ui.text("Round " + m.round, 229, y + 32, 13, 0.5f, SOFT, 1, false);
        }
        if (state != DRAFT && battle != null) {
            // Both crews as strokes that run dry from the middle outwards.
            for (int s = 0; s < 2; s++) {
                float h = battle.health(s), l = 176 * h, x = s == 0 ? 196 : 204, d = s == 0 ? -1 : 1;
                ui.dab(x, y + 68, x + 178 * d, y + 69, 2, INK, 0.4f, s + 0.2f, 1);
                if (h > 0.01f) ui.dab(x, y + 68, x + l * d, y + 68, 19, crewOf(s), 1, s * 0.5f + 0.1f, 1);
            }
            return;
        }
        if (puzzle >= 0) { ui.text("Arrange your crew so that it wins.", 200, y + 66, 15, 0.5f, SOFT, 1, false); return; }
        // Their line, always in view.
        int w = m.window(1);
        float ly = y + 69;
        boolean now = m.phase == Match.PICK && m.turn == 1 && state == DRAFT;
        ui.stroke(10, ly - 25, 63 * w + 6, 50, Ui.mix(PAPER, World.THEIRS, now ? 0.44f : 0.24f), 1, 0.6f, 1);
        for (int i = 0; i < 6; i++) {
            float x = 14 + 62 * (i + 0.5f);
            a.pic(m.line[1][i], World.THEIRS, x, ly, i < w ? 57 : 45);
            if (state == DRAFT && a.tap(x - 31, ly - 26, 62, 52)) a.show(m.line[1][i], 0);
        }
    }

    private float homeX(int i) {
        int n = m.window(0);
        if (i < n) { float w = CARD_W * scaleOf(0) + 6; return 10 + w * (i + 0.5f); }
        float left = 10 + (CARD_W * scaleOf(0) + 6) * n + 2;
        return left + (394 - left) * (i - n + 0.5f) / (6 - n);
    }

    private float scaleOf(int i) { return m.window(0) == 4 ? 0.83f : 1; }

    private void tray(float dt) {
        // Everything of yours lies on a sheet that has been inked black.
        ui.sheet(-14, infoY - 6, 428, ui.h - infoY + 40, DARK, 1, 0);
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
                ui.sheet(x - w / 2, cy - h / 2, w, h, chosen == i ? 0xF6D6BE : on ? PAPER : 0xD9CFBC, 1, 0);
                if (on) ui.stroke(x - w * 0.46f, cy - h * 0.36f, w * 0.94f, h * 0.5f, Ui.mix(PAPER, a.crewColor(), chosen == i ? 0.45f : 0.2f), 1, k * 0.37f, 1);
                a.pic(k, coatOf(0, k), a.crewColor(), x - w * 0.03f, cy - h * 0.14f, w * 1.0f, 0.45f + (chosen == i ? (float) Math.sin(a.time * 2) * 0.4f : 0), 0xD9CFBC, on ? 0 : 0.35f);
                ui.column(App.OLD[k], x + w * 0.39f, cy - h * 0.39f, 12.5f * cardS[k], INK, 0.85f);
                String nm = Kind.ALL[k].name;
                int cut = nm.indexOf(' ');
                if (cut > 0 && ui.width(nm, 13.2f, true) > w - 8) {
                    a.say(nm.substring(0, cut), x, cy + h * 0.21f, 13.2f, 0.5f, INK, w - 8, true);
                    a.say(nm.substring(cut + 1), x, cy + h * 0.315f, 13.2f, 0.5f, INK, w - 8, true);
                } else a.say(nm, x, cy + h * 0.28f, 14.5f, 0.5f, INK, w - 8, true);
                a.say(Kind.ALL[k].role, x, cy + h * 0.42f, 12.5f, 0.5f, on ? RED : SOFT, w - 8, false);
            } else {
                ui.sheet(x - 15.5f, cy - 27, 31, 54, 0xB9AE9B, 1, 0);
                a.pic(k, coatOf(0, k), a.crewColor(), x, cy, 38, 0.45f, 0xB9AE9B, 0.3f);
                if (a.tap(x - 16, cy - 32, 32, 64)) a.show(k, coatOf(0, k));
            }
        }
        ui.text("then", (homeX(n) + homeX(5)) / 2, cardY + 34, 13.5f, 0.5f, 0xCFC4B0, 1, false);
        a.pictures();

        // What is chosen, or whose turn it is.
        int info = chosen >= 0 ? m.line[0][chosen] : card >= 0 && moved ? m.line[0][card] : shown >= 0 ? m.board[shown / Board.SLOTS].kind[shown % Board.SLOTS] : -1;
        if (info >= 0) {
            ui.sheet(4, infoY - 8, 392, 66, PAPER, 1, 3);
            Kind k = Kind.ALL[info];
            int rank = shown >= 0 && chosen < 0 && card < 0 ? m.board[shown / Board.SLOTS].rank[shown % Board.SLOTS] : 1;
            ui.text(k.name + (rank > 1 ? ", grown " + (rank == 2 ? "once" : "twice") : ""), 20, infoY + 12, 18, 0, INK, 1, true);
            a.say(k.about, 20, infoY + 37, 14.5f, 0, INK, 362, false);
            ui.text("More", 378, infoY + 12, 15, 1, RED, 1, true);
            ui.dab(378 - ui.width("More", 15, true), infoY + 22, 380, infoY + 22, 3, RED, 1, 0.4f, 1);
            if (a.tap(300, infoY - 8, 100, 66)) a.show(info, shown >= Board.SLOTS && chosen < 0 && card < 0 ? 0 : coatOf(0, info));
        } else if (ready) {
            boolean set = settled || puzzle >= 0;
            if (!set) ui.text("They are having one last look.", 200, infoY + 28, 16, 0.5f, PAPER, 1, false);
            else if (a.act("Begin", canTakeBack() ? 28 : 70, infoY + 1, 260, 52, RED)) { begin(); return; }
        } else {
            boolean me = m.turn == 0;
            String s = me ? "Your pick" : keeper.name + (keeper.name.endsWith("s") ? "\u2019" : "\u2019s") + " pick";
            String t = me ? hint() : "Your creatures can still be moved.";
            float left = 20, room = canTakeBack() ? 262 : 360;
            ui.dab(left, infoY + 4, left, infoY + 46, 7, me ? RED : 0x6F9BD0, 1, me ? 0.2f : 0.7f, 1);
            a.say(s, left + 16, infoY + 14, 20, 0, PAPER, room - 16, true);
            a.say(t, left + 16, infoY + 38, 14, 0, 0xCFC4B0, room - 16, false);
        }
        if (canTakeBack() && info < 0) {
            if (a.word("Take back", 382, infoY + 24, 15.5f, 1, PAPER, RED)) takeBack();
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

    // ---- Sheets ------------------------------------------------------------------------------------------------------------------------------

    private float sheet(float h) {
        a.pictures();
        float t = Math.min(1, stateT * 3.5f), e = 1 - (1 - t) * (1 - t) * (1 - t);
        ui.rect(-10, -10, 420, ui.h + 20, 0, DARK, 0.42f * e);
        float y = ui.h - (h + a.bottom + 8) * e;
        ui.sheet(6, y, 388, h + 2, PAPER, 1, 7);
        return y;
    }

    /** The two who did most on each side: what they dealt, held off and mended. */
    private void doers(float y) {
        for (int s = 0; s < 2; s++) {
            float x = s == 0 ? 22 : 206;
            ui.text(s == 0 ? "Your best" : "Their best", x + 6, y + 12, 14, 0, crewOf(s), 1, true);
            ui.dab(x + 4, y + 24, x + 166, y + 24, 2.4f, crewOf(s), 0.8f, s + 0.3f, a.drawn(0.2f));
            int first = -1;
            for (int j = 0; j < 2; j++) {
                int b = -1;
                for (int i = 0; i < Board.SLOTS; i++) if (m2.kind[s][i] >= 0 && i != first && (b < 0 || score(s, i) > score(s, b))) b = i;
                if (b < 0) break;
                if (j == 0) first = b;
                float yy = y + 46 + j * 38;
                a.pic(m2.kind[s][b], coatOf(s, m2.kind[s][b]), crewOf(s), x + 26, yy, 48, 0.45f, 0, 0);
                a.say(Kind.ALL[m2.kind[s][b]].name, x + 56, yy - 8, 14.5f, 0, INK, 116, true);
                float d = battle.dealt[s][b], h = battle.mended[s][b], t = battle.taken[s][b];
                ui.text(h > d ? Math.round(h) + " mended" : t > d * 1.5f ? Math.round(t) + " held off" : Math.round(d) + " damage", x + 56, yy + 9, 13, 0, SOFT, 1, false);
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
        String title = w == 0 ? "The round is yours" : w == 1 ? "This round goes to " + keeper.name : "A draw. No seal for anyone.";
        ui.text(title, 200, y + 32, a.fit(title, 25, 350, true), 0.5f, INK, 1, true);
        for (int i = 0; i < 3; i++) {
            float grow = Math.min(1, Math.max(0, stateT * 3.6f - 1.6f));
            a.pearl(66 + i * 38, y + 66, 14, a.crewColor(), i < m.pearls[0], w == 0 && i == m.pearls[0] - 1 ? grow : 1);
            a.pearl(334 - i * 38, y + 66, 14, World.THEIRS, i < m.pearls[1], w == 1 && i == m.pearls[1] - 1 ? grow : 1);
        }
        ui.text(w == 0 ? "They pick last now" : w == 1 ? "You pick last now" : "Same order as before", 200, y + 92, 13.5f, 0.5f, SOFT, 1, false);
        doers(y + 106);
        if (a.act("Round " + m.round, 60, y + 224, 280, 58, RED)) next();
    }

    private void next() {
        state = DRAFT;
        stateT = 0;
        a.since = 0;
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
            ui.text(solvedNow ? "Solved" : "Not quite", 200, y + 34, 30, 0.5f, INK, 1, true);
            ui.text(solvedNow ? "That was one way. There may be others." : "Everything is still where you put it.", 200, y + 66, 15, 0.5f, SOFT, 1, false);
            if (solvedNow) {
                boolean more = puzzle + 1 < Puzzle.COUNT;
                if (a.act(more ? "Next puzzle" : "Done", 60, y + 90, 280, 56, RED)) { if (more) a.startPuzzle(puzzle + 1); else leave(); return; }
            } else if (a.act("Change something", 60, y + 90, 280, 56, RED)) { next(); m.phase = Match.READY; return; }
            if (a.word(solvedNow ? "All puzzles" : "Start over", 200, y + 180, 18, 0.5f, INK, RED)) { if (solvedNow) leave(); else a.startPuzzle(puzzle); }
            return;
        }
        int w = m.winner();
        boolean won = w == 0;
        float y = sheet(gift ? 372 : 296);
        ui.text(won ? "The shore is yours" : w < 0 ? "The tide calls it even" : "Their tide, this time", 200, y + 34, 27, 0.5f, INK, 1, true);
        ui.text(won ? keeper.name + " waves you on." : "Nothing is lost. The same match is waiting for you.", 200, y + 64, 14.5f, 0.5f, SOFT, 1, false);
        float yy = y + 82;
        if (gift) {
            float t = Math.min(1, Math.max(0, stateT * 1.6f - 0.5f)), pop = t < 1 ? t * (1 + 0.5f * (float) Math.sin(t * Math.PI)) : 1;
            ui.enso(200, yy + 62, 64, 9, GOLD, 1, 1.1f, Math.max(0, stateT * 1.3f - 0.2f));
            if (pop > 0.05f) a.giftPic(keeper.gift, keeper.giftId, 200, yy + 62, 132 * pop);
            ui.text(App.giftName(keeper.gift, keeper.giftId), 200, yy + 143, 21, 0.5f, INK, 1, true);
            ui.text(App.giftAbout(keeper.gift, keeper.giftId), 200, yy + 168, a.fit(App.giftAbout(keeper.gift, keeper.giftId), 14, 350, false), 0.5f, SOFT, 1, false);
            if (a.act("Take it along", 60, yy + 190, 280, 56, RED)) { a.chosen = keeper; leave(); }
            if (a.word("Open crew", 200, yy + 266, 16, 0.5f, INK, RED)) { leave(); a.openCrew(App.JOURNEY); }
            return;
        }
        doers(yy);
        if (a.act(won ? "Done" : "Try again", 60, y + 200, 280, 50, RED)) {
            if (won) leave();
            else again();
            return;
        }
        if (a.word(won ? "Play again" : "Leave", 122, y + 270, 16, 0.5f, INK, RED)) { if (won) again(); else leave(); return; }
        if (a.word("Change crew", 278, y + 270, 16, 0.5f, INK, RED)) { leave(); a.chosen = keeper; a.openCrew(friendly ? App.FREE : App.KEEPER); return; }
    }

    private void again() {
        a.save.resume = "";
        a.start(keeper, level, shore, friendly);
    }

    private void pause() {
        a.pictures();
        ui.rect(-10, -10, 420, ui.h + 20, 0, DARK, 0.5f);
        float y = ui.h / 2 - 170;
        ui.sheet(46, y, 308, 318, PAPER, 1, 8);
        ui.text("Paused", 200, y + 42, 30, 0.5f, INK, 1, true);
        a.say(puzzle >= 0 ? "Puzzle " + (puzzle + 1) : keeper.name + ", " + Shore.NAME[shore], 200, y + 72, 15, 0.5f, SOFT, 280, false);
        if (a.act("Go on", 74, y + 96, 252, 58, RED)) paused = false;
        if (a.word("Start over", 200, y + 194, 19, 0.5f, INK, RED)) {
            if (puzzle >= 0) a.startPuzzle(puzzle);
            else again();
            return;
        }
        if (a.word("Leave", 200, y + 242, 19, 0.5f, INK, RED)) { state = state == BATTLE ? AFTER : state; stop(); return; }
        String note = a.save.effects + a.save.ambience + a.save.music > 0 ? puzzle >= 0 ? "" : "You can carry on from the first page." : "Sound is off.";
        ui.text(note, 200, y + 284, 14, 0.5f, SOFT, 1, false);
    }

    /** Leaves in the middle; a running battle is fought again on return. */
    private void stop() {
        a.sound.battle = false;
        keep();
        a.store();
        a.go(App.HOME);
    }
}
