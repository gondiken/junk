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

    public boolean held(int button) { for (int r : role) if (r == PASS + button) return true; return false; }

    /** Copies the current state into the pad. Called right before each frame's simulation steps. */
    public void fill(Pad p) {
        p.mx = mx; p.mz = mz;
        p.pass = held(0) || passTap; p.shoot = held(1) || shootTap;
        p.sprint = held(2) || edgeSprint && edge;
    }

    /** After the first simulation step has seen a tap, drop it. */
    public void seen(Pad p) { passTap = shootTap = false; p.pass = held(0); p.shoot = held(1); }

    public void draw(Ui ui, String[] icons, String[] labels, boolean penalty) {
        if (stickOn) {
            ui.circle(stickX, stickY, 86, Ui.INK, 0.24f); ui.ring(stickX, stickY, 86, 4, 0xFFFFFF, 0.55f);
            float dx = knobX - stickX, dy = knobY - stickY, d = U.len(dx, dy);
            if (d > 78) { dx *= 78 / d; dy *= 78 / d; }
            ui.circle(stickX + dx, stickY + dy + 3, 41, Ui.INK, 0.30f); ui.circle(stickX + dx, stickY + dy, 39, Ui.CREAM, 0.92f);
        } else {
            float x = left ? w - 190 : 190;
            ui.ring(x, 540, 70, 3, 0xFFFFFF, 0.20f); ui.circle(x, 540, 30, 0xFFFFFF, 0.16f);
        }
        int[] col = {Ui.MINT, Ui.CORAL, Ui.SKY};
        for (int i = 0; i < 3; i++) {
            if (icons[i] == null) continue;
            boolean h = held(i);
            float r = h ? br[i] - 3 : br[i];
            // A dark rim first, so the colour stays true over bright grass.
            ui.circle(bx[i], by[i] + 3, br[i] + 5, Ui.INK, h ? 0.30f : 0.34f);
            ui.circle(bx[i], by[i], r, U.mix(col[i], 0, 0.22f), 0.92f);
            ui.circle(bx[i], by[i] - r * 0.05f, r * 0.93f, h ? U.mix(col[i], 0xFFFFFF, 0.35f) : col[i], 0.95f);
            if (h) ui.ring(bx[i], by[i], r + 7, 4, 0xFFFFFF, 0.75f);
            ui.icon(icons[i], bx[i], by[i] - r * 0.12f, r * 0.92f, Ui.INK, 0.92f);
            ui.text(labels[i], bx[i], by[i] + r * 0.56f, r * 0.27f, Ui.INK, 0.9f, 1);
        }
    }
}
