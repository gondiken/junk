package sis.game;

import sis.gfx.Draw;
import sis.sim.Kind;

/** One of the big carnival heads: its mood, its glance and its bounce. */
final class Face {
    static final int CALM = 0, GLAD = 1, SHOCK = 2, SULK = 3;
    final Kind kind;
    int mood;
    private float hold, swell, swellSpeed, blink = 1.5f, t, glanceX, glanceY, wander;
    /** Worn once the whole road is won. */
    boolean crowned;
    /** Raised when it is this one's turn. */
    float up;
    boolean turn, jumping;
    private final float beat;

    /** How tall each head is, for the crown. */
    private static final float[] TOP = {1.17f, 1.21f, 1.12f, 1.40f, 1.16f, 1.32f, 1.45f, 1.30f, 1.25f, 1.32f, 1.24f};
    static float top(Kind k) { for (int i = 0; i < TOP.length; i++) if (Road.HEAD_NAME[i].equals(k.name)) return TOP[i]; return 1.3f; }

    Face(Kind k, int seed) { kind = k; beat = 0.86f + 0.13f * (seed * 7 % 4); t = seed * 1.7f; blink = 1 + seed * 0.8f % 3; }

    /** Takes on a mood for some seconds, then calms down. */
    void feel(int m, float seconds) { if (m != mood) swellSpeed = m == SULK ? -2.2f : 3.2f; mood = m; hold = seconds; }

    private int soon = -1;
    private float wait, soonFor;
    /** Takes on a mood a moment later. */
    void feel(int m, float seconds, float after) { soon = m; soonFor = seconds; wait = after; }

    void tick(float dt) {
        if (soon >= 0 && (wait -= dt) < 0) { feel(soon, soonFor); soon = -1; }
        t += dt * beat;
        if (hold > 0 && (hold -= dt) <= 0 && mood != CALM) { mood = CALM; swellSpeed = 1.2f; }
        swellSpeed += (-190 * swell - 13 * swellSpeed) * dt; swell += swellSpeed * dt;
        up += ((turn ? 1 : 0) - up) * Math.min(1, dt * 9);
        if ((blink -= dt) < -0.16f) blink = 1.6f + 2.7f * Math.abs((float) Math.sin(t * 13.7f + beat * 40));
        if ((wander -= dt) < 0) { wander = 0.9f + 1.4f * Math.abs((float) Math.sin(t * 7.1f)); glanceX = 0.3f * (float) Math.sin(t * 31); glanceY = 0.16f * (float) Math.sin(t * 17); }
    }

    /** Feet at x, y; look is a point to watch, or not a number to glance about. */
    void draw(Draw d, float x, float y, float scale, float lookX, float lookY) {
        float tilt = 0.035f * (float) Math.sin(t * 1.9f) + (turn ? 0.03f * (float) Math.sin(t * 4.1f) : 0), hop = 0;
        if (jumping) { float q = t * 2.1f % 1; hop = Math.max(0, 4 * q * (1 - q)) * 0.17f; tilt *= 2.4f; }
        if (mood == SULK) { tilt = 0.07f + 0.012f * (float) Math.sin(t); }
        float k = scale * (1 + 0.22f * up), sy = 1 + swell + 0.012f * (float) Math.sin(t * 2.4f), sx = 1 - swell * 0.6f;
        d.smudge(x, y + 0.03f * scale, 0.62f * k, 0.12f * k, (hop > 0 ? 0.25f : 0.42f) * d.alpha);
        float py = y + (hop + 0.10f * up) * scale;
        // The dark volcano needs more light to stand out at night.
        boolean dark = kind.name.equals("volcano");
        if (dark) { d.red *= 1.45f; d.green *= 1.4f; d.blue *= 1.4f; }
        d.figure(kind, mood, x, py, k, tilt, false, 0, 0, sx, sy);
        if (dark) { d.red /= 1.45f; d.green /= 1.4f; d.blue /= 1.4f; }
        float c = (float) Math.cos(tilt), s = (float) Math.sin(tilt);
        float shown = d.shown(kind, mood) * d.alpha;
        if (shown > 0) for (int i = 0; i < kind.lid.length; i++) {
            float ex = kind.eye[3 * i] * sx * k, ey = kind.eye[3 * i + 1] * sy * k, r = kind.eye[3 * i + 2] * k;
            float px = x + c * ex - s * ey, qy = py + s * ex + c * ey, gx = glanceX, gy = glanceY;
            if (!Float.isNaN(lookX)) { float dx = lookX - px, dy = lookY - qy, l = (float) Math.sqrt(dx * dx + dy * dy) + 1; gx = dx / l * 0.40f; gy = dy / l * 0.40f; }
            float open = blink < 0 ? Math.abs(blink + 0.08f) / 0.08f * 2 - 1 : mood == SHOCK ? 1.2f : mood == SULK ? 0.18f : mood == GLAD ? 0.62f : 0.55f;
            d.eye(px, qy, r * (mood == SHOCK ? 1.16f : 1), gx, gy - (mood == SULK ? 0.2f : 0), Math.min(open, 1.2f), kind.lid[i], tilt, shown);
        }
        if (crowned) { float up = (top(kind) + 0.12f) * sy; d.prop("crown", 0, x - s * up * k, py + c * up * k, 0.46f * k, tilt); }
    }
}
