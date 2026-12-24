package wort.game;

import wort.gfx.Painter;
import wort.gfx.Sheet;
import wort.rules.Garden;
import wort.rules.Plot;
import wort.rules.Seed;

/**
 * Draws a garden and lets it grow. It is told what the garden should look like and moves every tile and plant there at
 * its own pace, so moves, previews and taking back all look like growth.
 */
public final class BoardView {
    private static final float TAU = (float) (Math.PI * 2);

    public Plot plot;
    public float x, y, size;
    /** What is really planted, and what is shown as a try-out on top of it. */
    private final Garden now;
    private Garden trial;
    private long trialPlanted;

    private final int[] from, to;
    private final float[] flow, fx, fy, wait;
    private final int[] who;
    private final float[] grown, pop, push;
    private final float[] ghost;
    private final float[] shake;
    private final int[] ghostSize;
    private final int[] ghostGround = new int[64];
    private final float[] turn;
    /** Stems that are running over the tiles: start, end, time, side. */
    private final float[][] stems = new float[12][];
    private int stemAt;
    /** Share of the bloom wave after the end, and which side it is for. */
    public float party;
    public int partySide = -1;
    /** Plants that could be lost in the next move; they shiver now and then. */
    public long nervous;
    private float time;
    public Listener listener;

    /** Hears about things that happen while growing. */
    interface Listener {
        void sprouted(int tile, int side);
        void turned(int tile, int side);
        void bloomed(int tile, int side);
    }

    public BoardView(Garden g) {
        plot = g.plot;
        now = new Garden(g);
        int n = plot.n;
        from = new int[n];
        to = new int[n];
        who = new int[n];
        ghostSize = new int[n];
        flow = new float[n];
        fx = new float[n];
        fy = new float[n];
        wait = new float[n];
        grown = new float[n];
        pop = new float[n];
        push = new float[n];
        ghost = new float[n];
        shake = new float[n];
        turn = new float[n];
        for (int i = 0; i < n; i++) {
            who[i] = -1;
            turn[i] = (i * 2.399f) % TAU;
        }
        settle();
    }

    /** Fits the board into a box and centres it there. */
    public void fit(float cx, float cy, float w, float h, float most) {
        size = Math.min(most, Math.min(w / (plot.right - plot.left + 1.16f), h / (plot.bottom - plot.top + 1.32f)));
        x = cx - size * (plot.left + plot.right) / 2;
        y = cy - size * (plot.top + plot.bottom) / 2;
    }

    public float tileX(int t) {
        return x + plot.x[t] * size;
    }

    public float tileY(int t) {
        return y + plot.y[t] * size;
    }

    private int ground(Garden g, int t) {
        int o = g.owner(t);
        return o >= 0 ? Painter.MINE + o : (plot.water >> t & 1) != 0 ? Painter.POND : Painter.BARE;
    }

    /** Shows the present garden at once, fully grown. */
    public void settle() {
        for (int i = 0; i < plot.n; i++) {
            from[i] = to[i] = ground(now, i);
            flow[i] = 1;
            who[i] = now.owner(i);
            grown[i] = who[i] < 0 ? 0 : 1 + now.size(i);
            wait[i] = 0;
            push[i] = 0;
        }
    }

    /** Lets everything grow from nothing, tile after tile. */
    public void sow() {
        for (int i = 0; i < plot.n; i++) {
            grown[i] = 0;
            who[i] = -1;
            to[i] = from[i] = (plot.water >> i & 1) != 0 ? Painter.POND : Painter.BARE;
            flow[i] = 1;
            wait[i] = .25f;
        }
    }

    /** Moves on to a garden in which something was planted or taken. */
    public void advance(Garden g) {
        int cause = -1, side = 1 - g.turn;
        long planted = g.planted;
        if (planted != 0) {
            int last = -1;
            // The first planted tile is the one that touches the garden it came from.
            for (int i = 0; i < plot.n; i++) if ((planted >> i & 1) != 0 && (last < 0 || nearest(i, now.own[g.owner(i)]) < nearest(last, now.own[g.owner(i)]))) last = i;
            cause = last;
            side = g.owner(last);
        }
        long taken = g.taken;
        for (int i = 0; i < plot.n; i++) {
            wait[i] = 0;
            if ((planted >> i & 1) != 0) {
                int root = closest(i, now.own[side] | (i == cause ? 0 : 1L << cause));
                float far = root < 0 ? 0 : distance(root, i);
                if (root >= 0 && far < 2.2f) {
                    aim(i, root);
                    stems[stemAt++ % stems.length] = new float[]{root, i, 0, side, i == cause ? 0 : .16f};
                } else {
                    fx[i] = 0;
                    fy[i] = 1;
                }
                wait[i] = (i == cause ? .10f : .26f) + (far > 1.2f ? .10f : 0);
            } else if ((taken >> i & 1) != 0) {
                int root = planted != 0 ? closest(i, planted) : closest(i, now.own[1 - now.owner(i)]);
                if (root >= 0) aim(i, root);
                wait[i] = planted != 0 ? .42f : .08f;
            }
        }
        now.set(g);
        now.planted = planted;
        now.taken = taken;
        trial = null;
    }

    /** Goes to any other garden, as when a move is taken back. */
    public void show(Garden g) {
        now.set(g);
        trial = null;
        for (int i = 0; i < plot.n; i++) wait[i] = 0;
    }

    /** Shows what a move would do, without doing it; null ends the try-out. */
    public void tryOut(Garden g) {
        trial = g;
        trialPlanted = g == null ? 0 : g.planted;
        if (g == null) return;
        for (int i = 0; i < plot.n; i++) {
            if ((g.planted >> i & 1) != 0) {
                int root = closest(i, now.own[now.turn]);
                if (root >= 0) aim(i, root);
            } else if ((g.taken >> i & 1) != 0) {
                int root = g.planted != 0 ? closest(i, g.planted) : closest(i, now.own[now.turn]);
                if (root >= 0) aim(i, root);
            }
        }
    }

    private void aim(int t, int root) {
        float dx = plot.x[t] - plot.x[root], dy = plot.y[t] - plot.y[root], d = (float) Math.sqrt(dx * dx + dy * dy) + 1e-4f;
        fx[t] = dx / d;
        fy[t] = dy / d;
    }

    private float distance(int a, int b) {
        float dx = plot.x[a] - plot.x[b], dy = plot.y[a] - plot.y[b];
        return (float) Math.sqrt(dx * dx + dy * dy);
    }

    private int closest(int t, long set) {
        int best = -1;
        for (int i = 0; i < plot.n; i++) if ((set >> i & 1) != 0 && i != t && (best < 0 || distance(i, t) < distance(best, t) - .01f)) best = i;
        return best;
    }

    private float nearest(int t, long set) {
        int c = closest(t, set);
        return c < 0 ? 99 : distance(c, t);
    }

    /** Whether something large is still growing. */
    public boolean busy() {
        for (int i = 0; i < plot.n; i++) {
            if (wait[i] > 0 || flow[i] < .8f) return true;
            int o = now.owner(i);
            if (who[i] != o && (o >= 0 || grown[i] > .3f)) return true;
        }
        return false;
    }

    public void update(float dt) {
        time += dt;
        for (int i = 0; i < plot.n; i++) {
            boolean planted = (trialPlanted >> i & 1) != 0 && trial != null;
            boolean change = trial != null && ground(trial, i) != ground(now, i);
            push[i] += ((change ? 1 : 0) - push[i]) * Math.min(1, dt * (change ? 11 : 9));
            shake[i] += ((trial != null && who[i] >= 0 && trial.owner(i) != who[i] ? 1 : 0) - shake[i]) * Math.min(1, dt * 10);
            float fear = (nervous >> i & 1) != 0 && trial == null ? (float) Math.max(0, Math.sin(time * 2.4f) - .55) * 1.5f : 0;
            shake[i] = Math.max(shake[i], fear);
            if (planted) ghostSize[i] = trial.size(i);
            ghost[i] += ((planted ? 1 : 0) - ghost[i]) * Math.min(1, dt * (planted ? 13 : 16));
            pop[i] = Math.max(0, pop[i] - dt * 2.6f);

            if (wait[i] > 0) {
                wait[i] -= dt;
                continue;
            }
            int g = ground(now, i);
            if (g != to[i]) {
                from[i] = to[i];
                to[i] = g;
                flow[i] = Math.min(.36f, push[i] * .36f);
                push[i] = 0;
                ghost[i] = 0;
                if (now.owner(i) >= 0 && from[i] != Painter.BARE && from[i] != Painter.POND && listener != null) listener.turned(i, now.owner(i));
            }
            if (flow[i] < 1) flow[i] = Math.min(1, flow[i] + dt * 2.1f);

            int o = now.owner(i);
            if (who[i] != o) {
                grown[i] -= dt * 9;
                if (grown[i] <= 0) {
                    grown[i] = 0;
                    who[i] = o;
                    if (o >= 0 && listener != null) listener.sprouted(i, o);
                }
            } else if (o >= 0 && flow[i] > .32f) {
                float goal = 1 + (trial != null && trial.owner(i) == o ? trial : now).size(i);
                float was = grown[i];
                if (was < goal) grown[i] = Math.min(goal, was + dt * (was < 1 ? 5.5f : 4.2f));
                else grown[i] = Math.max(goal, was - dt * 5);
                if (was < 4 && grown[i] >= 4 && trial == null) {
                    pop[i] = 1;
                    if (listener != null) listener.bloomed(i, o);
                }
            }
        }
        for (int i = 0; i < stems.length; i++) if (stems[i] != null) {
            stems[i][2] += dt;
            if (stems[i][2] > 1.5f) stems[i] = null;
        }
    }

    public void draw(Painter p) {
        for (int i = 0; i < plot.n; i++) p.bed(tileX(i), tileY(i), size);
        for (int i = 0; i < plot.n; i++) {
            int a = from[i], b = to[i];
            float f = flow[i];
            if (f >= 1 && push[i] > .01f && trial != null) {
                a = to[i];
                b = ground(trial, i);
                f = push[i] * (.36f + .035f * (float) Math.sin(time * 5));
            } else if (f >= 1 && push[i] > .01f) {
                a = to[i];
                b = ghostGround[i];
                f = push[i] * .36f;
            }
            if (trial != null) ghostGround[i] = ground(trial, i);
            p.tile(tileX(i), tileY(i), size, a, b, f, fx[i], fy[i], i, (plot.gold >> i & 1) != 0,
                partySide >= 0 && to[i] == Painter.THEIRS - partySide ? .38f * ease((party - .5f) / 1.6f) : 0, partySide >= 0 && to[i] == Painter.MINE + partySide);
        }
    }

    /** Three gold beads on each gilded tile: it counts as three on the rail above. */
    public void drawWorth(Painter p, Sheet signs) {
        for (int i = 0; i < plot.n; i++) if ((plot.gold >> i & 1) != 0) for (int k = -1; k <= 1; k++) {
            float bx = tileX(i) + k * size * .15f, by = tileY(i) + size * (.375f - Math.abs(k) * .035f), q = size * .19f;
            p.soft(bx + q * .08f, by + q * .14f, q * .62f, q * .58f, 0x000000, .5f);
            p.motif(signs, App.BEAD, bx, by, q, q, 0, 1, 1, .5f, 1.05f, .74f, .24f);
        }
    }

    /** The plants, drawn after anything that should lie under them. Evergreens keep the shape they have among the seeds. */
    public void drawPlants(Painter p, Sheet[] flowers, Sheet seeds) {
        for (int i = 0; i < plot.n; i++) for (int d = 0; d < 3; d++) {
            int j = plot.neighbour(i, d);
            if (j < 0 || who[i] < 0 || who[i] != who[j]) continue;
            float a = Math.min(1, Math.min(grown[i], grown[j]));
            if (a < .5f) continue;
            float ang = (float) Math.atan2(plot.y[j] - plot.y[i], plot.x[j] - plot.x[i]);
            p.motif(flowers[who[i]], 6, (tileX(i) + tileX(j)) / 2, (tileY(i) + tileY(j)) / 2, size * .92f, size * .62f, ang, a * 2 - 1, 1, .4f, 1, 1, 1);
        }
        for (float[] s : stems) if (s != null && s[2] > s[4]) {
            int a = (int) s[0], b = (int) s[1];
            float t = s[2] - s[4], gone = Math.max(0, (t - .75f) / .5f);
            if (gone >= 1) continue;
            float d = distance(a, b) * size, ang = (float) Math.atan2(plot.y[b] - plot.y[a], plot.x[b] - plot.x[a]);
            p.motif(flowers[(int) s[3]], 6, (tileX(a) + tileX(b)) / 2, (tileY(a) + tileY(b)) / 2, d, size * .8f, ang, ease(t / .32f), 1 - gone, .4f, 1, 1, 1);
        }
        for (int i = 0; i < plot.n; i++) {
            if (who[i] >= 0 && grown[i] > 0) {
                float wave = 0, open = grown[i];
                if (partySide == who[i]) {
                    float far = party * 9 - (plot.bottom - plot.y[i]) - Math.abs(plot.x[i] - (plot.left + plot.right) / 2) * .4f;
                    if (far > 0 && far < 3) wave = (float) Math.sin(far / 3 * Math.PI);
                    // The winner's whole garden comes into bloom from the bottom up.
                    open += (4 - open) * ease(far / 4);
                } else if (partySide >= 0) open -= Math.max(0, open - 1.4f) * .75f * ease((party - .5f) / 1.6f);
                float jump = (float) Math.sin(pop[i] * Math.PI) * .10f + wave * .20f;
                float sway = (float) Math.sin(time * .8f + i * 1.7f) * .025f + (float) Math.sin(time * 34 + i) * .05f * shake[i];
                if ((now.evergreen >> i & 1) != 0) tree(p, seeds, tileX(i), tileY(i), size * (1 + jump), sway, grown[i], 1);
                else plant(p, flowers[who[i]], tileX(i), tileY(i), size * (1 + jump - .10f * shake[i]), turn[i] + sway + wave * .5f, open, 1);
            }
            if (ghost[i] > .02f && who[i] < 0) {
                float beat = 1 + .03f * (float) Math.sin(time * 5);
                if (trial != null && (trial.evergreen >> i & 1) != 0) tree(p, seeds, tileX(i), tileY(i), size * beat, 0, ghost[i], .82f * ghost[i]);
                else plant(p, flowers[now.turn], tileX(i), tileY(i), size * beat * (.6f + .4f * ghost[i]), turn[i], ghost[i] * (1 + ghostSize[i]), .82f * Math.min(1, ghost[i] * 1.4f));
            }
        }
    }

    private static float ease(float t) {
        t = Math.max(0, Math.min(1, t));
        return t * (2 - t);
    }

    /** One plant; grown runs from 0 over 1 (a lone sprout) to 4 (full bloom). */
    static void plant(Painter p, Sheet s, float x, float y, float size, float angle, float grown, float alpha) {
        float q = size * .985f, full = Math.max(0, grown - 3);
        // A ring that opens starts small and folded, a little turned.
        for (int ring = 2; ring >= 0; ring--) {
            float g = Math.max(0, Math.min(1, grown - 1 - ring));
            if (g <= 0) continue;
            float e = ease(g);
            p.motif(s, 2 + ring, x, y, q * (.55f + .45f * e), angle + (1 - e) * .7f, .25f + .75f * e, alpha, .5f);
        }
        float lone = Math.max(0, Math.min(1, grown)) * Math.max(0, Math.min(1, 2 - grown));
        if (lone > 0) p.motif(s, 1, x, y, q * 1.25f * (.4f + .6f * lone), angle, lone, alpha, .5f);
        float h = Math.max(0, Math.min(1, grown));
        float spring = h < 1 ? ease(h) * (1 + .35f * (float) Math.sin(h * Math.PI)) : 1;
        if (full < 1) p.motif(s, 0, x, y, q * spring * 1.05f, angle, 1, alpha, .7f);
        if (full > 0) p.motif(s, 5, x, y, q, angle, 1, alpha * full, 1.1f);
    }

    /** An evergreen: it stands upright and never changes, whatever grows beside it. */
    private static void tree(Painter p, Sheet seeds, float x, float y, float size, float lean, float grown, float alpha) {
        float h = Math.max(0, Math.min(1, grown)), q = size * .86f * ease(h) * (1 + .35f * (float) Math.sin(h * Math.PI));
        p.soft(x + size * .05f, y + size * .10f, q * .42f, q * .46f, 0x000000, .45f * alpha * h);
        p.motif(seeds, Seed.EVERGREEN - 1, x, y, q, lean, 1, alpha, .7f);
    }
}
