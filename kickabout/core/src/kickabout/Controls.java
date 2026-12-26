package kickabout;

import kickabout.sim.Pad;
import kickabout.ui.Ui;

/** Thumb controls: a stick that appears where the thumb lands, and three buttons that change with the play. */
public final class Controls {
    static final int NONE = 0, STICK = 1, PASS = 2, SHOOT = 3, SPRINT = 4, OTHER = 5;
    private final int[] role = new int[10];
    private final float[] ox = new float[10], oy = new float[10];
    public float stickX, stickY, knobX, knobY;
    public boolean stickOn;
    private float mx, mz;
    private boolean edge;
    // Taps shorter than a frame must still count.
    private boolean passTap, shootTap;
    public final float[] bx = new float[3], by = new float[3], br = new float[3];
    private float w;
    private boolean left;
    private boolean edgeSprint;

    public void layout(float width, float safeL, float safeR, int size, boolean leftHanded, boolean edgeSprint) {
        w = width; left = leftHanded; this.edgeSprint = edgeSprint;
        float k = size == 0 ? 0.86f : size == 1 ? 1f : 1.16f;
        float cx = width - safeR - 128 * k;
        // Shoot sits under the thumb, pass beside it, sprint above.
        set(1, cx, 720 - 128 * k, 82 * k); set(0, cx - 172 * k, 720 - 96 * k, 70 * k); set(2, cx - 22 * k, 720 - 296 * k, 64 * k);
        if (left) for (int i = 0; i < 3; i++) bx[i] = width - bx[i] + safeL - safeR;
    }

    private void set(int i, float x, float y, float r) { bx[i] = x; by[i] = y; br[i] = r; }

    /** Returns false when the touch belongs to something else on screen. */
    public boolean down(int id, float x, float y) {
        if (id < 0 || id >= 10) return true;
        int best = -1;
        float bd = 1e9f;
        for (int i = 0; i < 3; i++) { float d = U.dist(x, y, bx[i], by[i]) - br[i]; if (d < bd) { bd = d; best = i; } }
        boolean stickSide = left ? x > w * 0.5f : x < w * 0.5f;
        if (bd < 38 || !stickSide && y > 250 && bd < 110) {
            role[id] = PASS + best;
            if (best == 0) passTap = true; else if (best == 1) shootTap = true;
            return true;
        }
        if (stickSide && y > 110) {
            for (int i = 0; i < 10; i++) if (role[i] == STICK) { role[id] = OTHER; return true; }
            role[id] = STICK;
            ox[id] = x; oy[id] = y;
            stickOn = true; stickX = knobX = x; stickY = knobY = y;
            mx = mz = 0; edge = false;
            return true;
        }
        role[id] = OTHER;
        return false;
    }

    public void move(int id, float x, float y) {
        if (id < 0 || id >= 10 || role[id] != STICK) return;
        float dx = x - ox[id], dy = y - oy[id], d = U.len(dx, dy), max = 78;
        // The base follows a thumb that wanders, so direction changes are always short.
        if (d > max) { ox[id] = x - dx / d * max; oy[id] = y - dy / d * max; dx = dx / d * max; dy = dy / d * max; }
        stickX = ox[id]; stickY = oy[id]; knobX = x; knobY = y;
        float dead = 9, m = Math.max(0, d - dead) / (max * 0.62f - dead);
        if (d < 1e-3f) { mx = mz = 0; } else { m = Math.min(1, m); mx = (x - stickX) / Math.min(d, max) * m; mz = (y - stickY) / Math.min(d, max) * m; }
        edge = d > max * 0.96f;
    }

    public void up(int id) {
        if (id < 0 || id >= 10) return;
        if (role[id] == STICK) { stickOn = false; mx = mz = 0; edge = false; }
        role[id] = NONE;
    }

    public void reset() { for (int i = 0; i < 10; i++) role[i] = NONE; stickOn = false; mx = mz = 0; edge = passTap = shootTap = false; }

    boolean left() { return left; }

    public boolean held(int button) { for (int r : role) if (r == PASS + button) return true; return false; }

    /** Copies the current state into the pad. Called right before each frame's simulation steps. */
    public void fill(Pad p) {
        p.mx = mx; p.mz = mz;
        p.pass = held(0) || passTap; p.shoot = held(1) || shootTap;
        p.sprint = held(2) || edgeSprint && edge;
    }

    /** After the first simulation step has seen a tap, drop it. */
    public void seen(Pad p) { passTap = shootTap = false; p.pass = held(0); p.shoot = held(1); }

    /** Seconds since the stick was last touched, and whether it has been used at all in this match. */
    private float idle;
    private boolean known;
    /** Something else is showing what the stick is for. */
    boolean still;
    private final float[] warm = new float[3], turn = new float[3];
    private final String[] was = new String[3];

    public void begin() { known = still = false; idle = 0; }

    /**
     * hot: how much each button would do now, 0 to 1. waiting: the match stands still until the person does something.
     * Each button carries the mark it puts on the pitch: a blue pointer for a team-mate, a red target for the goal or a tackle.
     */
    public void draw(Ui ui, String[] labels, float[] hot, boolean waiting, float time, float dt) {
        idle = stickOn ? 0 : idle + dt;
        if (stickOn && U.len(mx, mz) > 0.3f) known = true;
        if (stickOn) {
            ui.circle(stickX, stickY, 86, Ui.INK, 0.24f); ui.ring(stickX, stickY, 86, 4, 0xFFFFFF, 0.55f);
            float dx = knobX - stickX, dy = knobY - stickY, d = U.len(dx, dy);
            if (d > 78) { dx *= 78 / d; dy *= 78 / d; }
            ui.circle(stickX + dx, stickY + dy + 3, 41, Ui.INK, 0.30f); ui.circle(stickX + dx, stickY + dy, 39, Ui.CREAM, 0.92f);
        } else {
            // Until it has been used, the stick plays itself: a push, a sweep round, and back.
            float x = left ? w - 190 : 190, a = still ? 0 : known ? U.smooth(4, 5, idle) : 1, t = time * 0.42f % 1, out = 52 * a * U.smooth(0, 0.14f, t) * (1 - U.smooth(0.82f, 0.95f, t)), ang = -1.1f * U.sin(U.smooth(0.2f, 0.8f, t) * U.TAU);
            ui.circle(x, 540, 80, Ui.INK, 0.10f + 0.16f * a); ui.ring(x, 540, 80, 4, 0xFFFFFF, 0.28f + 0.42f * a);
            ui.circle(x + U.cos(ang) * out, 540 + U.sin(ang) * out, 37, Ui.CREAM, 0.28f + 0.6f * a);
        }
        int[] col = {Ui.BLUE, Ui.RED, Ui.OCHRE};
        for (int i = 0; i < 3; i++) {
            if (labels[i] == null) continue;
            // A new job turns the button over like a disc of card.
            if (!labels[i].equals(was[i])) { turn[i] = was[i] == null ? 0 : 1; was[i] = labels[i]; }
            turn[i] = Math.max(0, turn[i] - dt * 5);
            warm[i] += (hot[i] - warm[i]) * U.ease(10, dt);
            boolean h = held(i);
            float breath = waiting && hot[i] > 0.5f ? 0.05f * (0.5f + 0.5f * U.sin(time * 5)) : 0, r = br[i] * (0.93f + 0.09f * warm[i] + breath) * (1 - 0.5f * U.sin(turn[i] * U.PI));
            int c = U.mix(U.mix(col[i], Ui.INK, 0.45f), col[i], warm[i]);
            ui.circle(bx[i], by[i], r, h ? U.mix(c, Ui.CREAM, 0.35f) : c, 0.94f);
            ui.ring(bx[i], by[i], r, 4, Ui.INK, 0.95f); ui.ring(bx[i], by[i], r - (h ? 12 : 9), 2, Ui.CREAM, 0.35f + 0.5f * warm[i]);
            float lit = 0.6f + 0.4f * warm[i], down = i == 2 ? 0 : r * 0.17f;
            if (i == 0) ui.pointer(bx[i], by[i] - r * 0.42f, r * 0.42f, Ui.SKY, lit); else if (i == 1) ui.target(bx[i], by[i] - r * 0.40f, r * 0.22f, Ui.CREAM, lit);
            ui.fit(labels[i], bx[i], by[i] + down, r * 0.50f, r * 1.5f, Ui.CREAM, lit, 1);
        }
    }
}
