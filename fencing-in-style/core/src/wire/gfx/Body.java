package wire.gfx;

import wire.sim.*;

/**
 * A fencer bent from wire. It follows a Fencer: feet are planted and step when the body leaves them behind, knees and elbows are found
 * from hands and feet, and springs carry everything else. Lengths in metres, in the fencer's own frame: x towards the rival, z to the viewer.
 */
public final class Body implements Wire.Warp {
    public static final float FLOOR = 0.012f, MID = 0.52f;
    private static final float THIGH = 0.45f, SHIN = 0.45f, UPPER = 0.29f, FORE = 0.29f;
    public final Look look; public final int dir; private final float phase;
    /** Feet: where they are, where the step began, how far through it they are. The front foot is first. */
    private final float[] foot = new float[2], from = new float[2], to = new float[2], swing = {1, 1}, dur = {0.16f, 0.16f}; private final float[] lift = new float[2];
    private float bodyX, clock; private boolean fresh = true;
    // Springs: value and speed.
    private final float[] s = new float[32], sv = new float[32];
    private static final int HIPX = 0, HIPY = 1, LEAN = 2, HANDX = 3, HANDY = 4, TIPA = 5, BACKX = 6, BACKY = 7, HEAD = 8, HANDZ = 9, TWIST = 10, NOD = 11, MASK = 12, BROW = 13, MOUTH = 14, TIPZ = 15;
    /** The quiver of the whole figure after a hit, and of the blade. */
    private static final float CLIMB = 0.72f; private float climb, tell; private float shake, shakeT, whip, whipV, bend;
    /** The tail of the sash and the plume, as chains. */
    private final float[] tx = new float[9], ty = new float[9], ox = new float[9], oy = new float[9];
    /** Where the point of the blade and the hand are now, in the world. */
    public float tipX, tipY, tipZ = MID, handX, handY, headX, headY;
    public float roll, dropY, dropX; private float pivotX, pivotY; private float fallV;
    /** Mood: -1 crushed, 0 calm, 1 delighted; masked while fencing. */
    public float mood; public boolean masked = true; public float party; public boolean sad;
    /** When both are touched, one feels it later and takes it in another way: seconds. */
    public float late;
    /** Looks away from the rival, to the viewer: 0 to 1. */
    public float facing;
    /** At ease with the blade held low, where something hangs above. */
    public boolean rest;
    private float wx, walkGoal; private boolean struckBefore; private float jump;

    public Body(Look l, int dir, float phase) { look = l; this.dir = dir; this.phase = phase; }

    private void spring(int i, float goal, float stiff, float damp, float dt) { if (fresh) { s[i] = goal; sv[i] = 0; return; } sv[i] += ((goal - s[i]) * stiff - sv[i] * damp) * dt; s[i] += sv[i] * dt; }
    private static float mix(float a, float b, float t) { return a + (b - a) * t; }
    private static float clamp(float a) { return a < 0 ? 0 : a > 1 ? 1 : a; }
    private static float ease(float a) { a = clamp(a); return a * a * (3 - 2 * a); }
    private static float sin(float a) { return (float) Math.sin(a); }
    private static float cos(float a) { return (float) Math.cos(a); }
    public void quiver(float much) { shake = Math.max(shake, much); shakeT = 0; }
    public void ring(float much) { whipV += much; }
    public void restart() { fresh = true; roll = dropY = dropX = fallV = climb = 0; shake = 0; tx[0] = ty[0] = 0; party = 0; sad = false; late = 0; }

    /** Steps that have landed since this was last looked at. */
    public int landed;
    /** Moves the figure to follow a fencer; other is where the rival's body is, ahead the time since the last step of the duel. */
    public void follow(Fencer f, float other, float dt, float ahead) { int n = Math.max(1, (int) Math.ceil(dt * 125)); for (int i = 0; i < n; i++) move(f, other, dt / n, ahead - dt + dt * (i + 1) / n); }
    private void move(Fencer f, float other, float dt, float ahead) {
        float t = f.t + ahead, x = f.x * dir + (f.act == Fencer.HOP || f.act == Fencer.FALL ? 0 : f.v * dir * ahead), out = f.out, goalFeet = 0.31f; clock += dt; float br = sin(clock * 2.1f + phase) * 0.006f, gap = other * dir - x - out; int a = f.act;
        // The pose each act asks for: hip forward and up, lean, hand, blade angle, hand behind.
        float hipX = 0, hipY = 0.80f - 0.05f * look.low, lean = 0.05f, hx = 0.50f, hy = 1.08f, ta = 0.16f, bx = -0.47f, by = 1.47f, head = 0, stiff = 240, damp = 24, hz = 0.02f, armStiff = 420, armDamp = 32, tz = 0; float k = 0; boolean lunging = false; float bob = sin(clock * 5.2f + phase) * 0.012f * look.bob * (1 - Math.min(1, Math.abs(f.v)));
        hipY += bob + br; hy += bob * 1.6f; ta += sin(clock * 3.3f + phase * 2) * 0.03f; hx += cos(clock * 2.6f + phase) * 0.012f; float kick = 0;
        if (f.line == Fencer.LOW && (a == Fencer.WIND || a == Fencer.THRUST || a == Fencer.RECOVER)) { hipY -= 0.05f; }
        boolean low = f.line == Fencer.LOW;
        switch (a) {
            case Fencer.WIND: k = ease(t / Math.max(0.05f, f.wind) * 1.25f);
                // Coils back like a spring: the elbow draws in, the body sinks, the blade levels at its mark.
                hipX = -0.13f * k; hipY -= 0.10f * k; lean = 0.05f - 0.16f * k; hx = mix(0.50f, f.riposte ? 0.34f : 0.20f, k); hy = low ? mix(1.05f, 0.84f, k) : mix(1.08f, 1.20f, k); ta = low ? mix(0.16f, -0.24f, k) : mix(0.16f, -0.05f, k); bx = -0.47f; by = mix(1.47f, 1.53f, k); stiff = 420; damp = 34; armStiff = 620; armDamp = 40;
                if (f.running) { hipX = 0.10f * k; lean = 0.22f * k; } break;
            case Fencer.THRUST: case Fencer.RECOVER: lunging = true; break;
            case Fencer.PARRY: k = clamp(t / 0.05f); if (f.covers()) { if (low) { hx = 0.44f; hy = 0.90f; ta = -0.62f; } else { hx = 0.46f; hy = 1.10f; ta = 1.02f; } tz = 0.10f; armStiff = 1500; armDamp = 62; lean = -0.03f; } else { k = clamp((t - f.kit.cover) / f.kit.stray); if (low) { hx = mix(0.34f, 0.50f, k); hy = mix(0.80f, 1.08f, k); ta = mix(-1.1f, 0.16f, k); } else { hx = mix(0.30f, 0.50f, k); hy = mix(1.18f, 1.08f, k); ta = mix(1.75f, 0.16f, k * k); } hz = 0.10f * (1 - k); } break;
            case Fencer.OPEN: k = 1 - clamp((t - 0.30f) / 0.32f); lunging = f.out > 0.15f; hx = 0.42f; hy = mix(1.08f, 1.52f, k); ta = mix(0.16f, 2.1f, k); lean = -0.12f * k; hz = 0.12f * k; armStiff = 700; armDamp = 30; break;
            case Fencer.HOP: k = sin(clamp(t / 0.30f) * 3.1416f); hipX = 0.10f * k; hipY += 0.02f - (t > 0.30f ? 0.14f * (1 - clamp((t - 0.3f) / 0.14f)) : 0); lean = 0.18f * k; hx = 0.56f; bx = -0.48f; by = 1.40f + 0.10f * k; break;
            case Fencer.STRUCK: k = t < late ? 0 : 1 - clamp((t - late) / 0.7f); lean = -0.34f * k; hipX = -0.12f * k; hipY -= 0.05f * k; hx = 0.40f; hy = mix(1.0f, 1.30f, k); ta = mix(-0.5f, 1.3f, k); bx = -0.42f; by = mix(1.05f, 1.5f, k); head = -0.35f * k; if (late > 0) { hx = 0.44f; hy = mix(0.86f, 1.02f, k); ta = mix(-0.9f, 0.2f, k); bx = -0.20f; by = mix(0.86f, 1.05f, k); lean *= 0.55f; head = 0.12f * sin(t * 9) * (1 - k); } stiff = 170; damp = 13; armStiff = 170; armDamp = 11; break;
            case Fencer.FALL: k = clamp(t / 0.35f); lean = -0.5f * k; hx = 0.30f; hy = 1.45f + 0.12f * sin(t * 21); ta = 1.5f + sin(t * 17) * 0.7f; bx = -0.30f; by = 1.45f + 0.12f * sin(t * 21 + 2); break;
            default: // On guard: weight follows the steps.
                lean += Math.max(-0.10f, Math.min(0.10f, f.v * dir * 0.05f)); hipX = f.v * dir * 0.02f; if (f.chance > 0) { hx = 0.40f; hy = 1.14f; ta = 0.0f; }
                // Close to the rival the hand comes back and the point goes up, clear of the other's body.
                { float near = clamp((1.95f - gap) / 0.8f); hx -= 0.14f * near; hy += 0.10f * near; ta += 1.0f * near; }
        }
        float hipOut = out;
        if (lunging) {
            float far = Math.max(0.3f, f.far); k = clamp(out / 0.75f); float g = f.running ? 1 : k; hipOut = out * (f.running ? 0.95f : 0.74f); hipY = mix(0.76f, f.running ? 0.74f : 0.565f, g); lean = mix(0.05f, f.running ? 0.42f : 0.30f, g); head = -0.06f * g;
            if (a != Fencer.OPEN) { float ext = clamp(k * 1.6f + (a == Fencer.THRUST ? t / 0.05f : 0)); hx = mix(0.35f, 0.72f, ext); hy = low ? mix(1.0f, 0.80f, ext) : mix(1.1f, 1.10f, ext); ta = low ? -0.10f : 0.0f; stiff = 700; damp = 46; armStiff = 1500; armDamp = 66; }
            hx -= Math.max(0, Math.min(0.50f, 1.45f - gap)); /* No room to stretch when the rival is this close. */ bx = mix(-0.47f, -0.62f, g); by = mix(1.47f, 0.86f, g); if (a == Fencer.RECOVER) { stiff = 330; damp = 32; armStiff = 330; armDamp = 32; }
        }
        if (party > 0) { // Won: a leap or two, a flourish, or a deep bow, each at its own beat.
            float q = clock * (5.2f + 0.7f * look.cheer) + phase; lean = -0.02f; hipY = 0.86f; head = -0.12f; bx = -0.28f; by = 1.20f; hx = 0.47f; hy = 1.74f; ta = 1.30f + 0.18f * sin(q * 1.3f);
            if (look.cheer == 1) { hy = 1.40f + 0.12f * sin(q); ta = 1.1f + 0.8f * sin(q); bx = -0.30f; by = 1.62f + 0.05f * cos(q); } else if (look.cheer == 2) { float b = ease(sin(clock * 1.7f + phase) * 0.9f + 0.35f); lean = 0.55f * b; hx = mix(0.42f, 0.10f, b); hy = mix(1.45f, 0.92f, b); ta = mix(1.5f, 2.6f, b); bx = mix(-0.25f, -0.55f, b); by = mix(1.1f, 1.30f, b); head = 0.25f * b; }
            armStiff = 190; armDamp = 17; stiff = 170; damp = 17;
        } else if (sad) { float q = clock * 2.2f + phase; hipY = 0.82f; lean = 0.20f; head = 0.42f + 0.05f * sin(q); hx = 0.30f; hy = 0.78f; ta = -1.15f; bx = look.cheer == 1 ? 0.04f : -0.12f; by = look.cheer == 1 ? 1.40f : 0.72f; armStiff = 130; armDamp = 17; stiff = 120; damp = 18; }
        else if (!masked && a == Fencer.GUARD) { hipY = 0.87f; lean = 0; hx = 0.26f; hy = 1.28f; ta = 1.42f; bx = -0.16f; by = 0.82f; armStiff = 160; armDamp = 20; goalFeet = 0.20f; if (rest) hy = 1.02f; }
        if (climb > 0) { hx = 0.34f; hy = 1.66f; ta = 1.2f; bx = 0.10f; by = 1.62f; lean = 0.16f; hipY = 0.70f; fresh = climb > 0.70f; }
        spring(HIPX, hipX, stiff, damp, dt); spring(HIPY, hipY, stiff, damp, dt); spring(LEAN, lean, stiff * 0.8f, damp, dt); spring(HANDX, hx, armStiff, armDamp, dt); spring(HANDY, hy, armStiff, armDamp, dt); spring(TIPA, ta, armStiff * 0.8f, armDamp * 0.85f, dt);
        spring(BACKX, bx, 150, 15, dt); spring(BACKY, by, 150, 15, dt); spring(HEAD, head, 160, 16, dt); spring(HANDZ, hz, 300, 26, dt); spring(TIPZ, tz, 500, 34, dt); spring(MASK, masked ? 0 : 1, 90, 14, dt); spring(BROW, mood, 60, 12, dt); spring(NOD, facing, 50, 12, dt);
        bodyX = x + hipOut; feet(f, x, out, goalFeet, dt, lunging);
        // The fall from the shelf: over the back foot, then down.
        if (a == Fencer.FALL) { fallV += 7.5f * dt; roll -= dt * (2.2f + 4 * t); dropY -= fallV * dt; dropX -= 0.9f * dt; } else {
            // Back from below: a jump up on to the shelf.
            if (dropY < -0.6f && climb <= 0) { climb = CLIMB; roll = 0; fallV = 0; fresh = true; }
            // Up beside the end of the shelf, with the knees drawn in, and only then forward on to it.
            if (climb > 0) { climb = Math.max(0, climb - dt); float q = 1 - climb / CLIMB, up = clamp(q / 0.62f), on = ease((q - 0.45f) / 0.55f); dropX = -0.85f * (1 - on); dropY = q < 0.62f ? -1.9f + 2.25f * (1 - (1 - up) * (1 - up)) : 0.35f * (1 - (q - 0.62f) / 0.38f * (q - 0.62f) / 0.38f); if (climb == 0) { dropY = 0; dropX = 0; landed++; } }
            else if (dropY != 0) { dropY = 0; dropX = 0; fallV = 0; } roll *= Math.max(0, 1 - 9 * dt); }
        // Blade: how far the target pushes the point back, and its after-swing.
        float push = 0; if (f.stopped && f.act == Fencer.THRUST || f.sinceHit < 0.4f && f.act != Fencer.GUARD) push = 1; float goal = push * clamp(1.4f - f.sinceHit * 2.0f); bend += (goal - bend) * Math.min(1, dt * (goal > bend ? 60 : 9));
        whipV += (-whip * 2600 - whipV * 9) * dt; whip += whipV * dt; if (a == Fencer.THRUST && !f.stopped) whipV += 2.4f * dt * 60 * 0.02f;
        tell += ((a == Fencer.WIND ? 1 : a == Fencer.THRUST ? 0.6f : 0) - tell) * Math.min(1, dt * 22); shakeT += dt; shake *= Math.max(0, 1 - 3.4f * dt); jump = party > 0 && look.cheer != 2 ? Math.max(0, sin(clock * (4.6f + 0.6f * look.cheer) + phase)) * 0.14f * party : 0; party = party > 0 ? Math.max(0.02f, party - dt * 0.12f) : 0;
        surface = f.x * dir + f.out + gap - 0.10f; act = f; fresh = false; away += ((shows && f.exposed() ? 1 : 0) - away) * Math.min(1, dt * 30); chain(dt);
    }
    private float surface = 99; private Fencer act;
    /** The blade turns golden while it is away and can't parry: now is the time to strike. */
    public boolean shows; private float away;
    private static final int KEPT = 112;
    /** Everything about how the figure stands now, to come back to. */
    public float[] keep(float[] o) { if (o == null) o = new float[KEPT]; o[0] = 0; pass(o, null, 0, true); return o; }
    /** Stands as it did between two kept moments. */
    public void set(float[] a, float[] b, float t) { pass(a, b, t, false); bent = clock; }
    private int kp; private float[] ka, kb; private float kt; private boolean out;
    private float f(float v) { int i = kp++; if (out) { ka[i] = v; return v; } return ka[i] + (kb[i] - ka[i]) * kt; }
    private boolean f(boolean v) { int i = kp++; if (out) { ka[i] = v ? 1 : 0; return v; } return (kt < 0.5f ? ka[i] : kb[i]) > 0.5f; }
    private void f(float[] v) { for (int i = 0; i < v.length; i++) v[i] = f(v[i]); }
    private void pass(float[] a, float[] b, float t, boolean keep) {
        kp = 0; ka = a; kb = b; kt = t; out = keep; f(foot); f(from); f(to); f(swing); f(dur); f(lift); for (int i = 0; i < 16; i++) { s[i] = f(s[i]); } for (int i = 0; i < 16; i++) sv[i] = f(sv[i]); f(tx); f(ty); f(ox); f(oy);
        bodyX = f(bodyX); clock = f(clock); climb = f(climb); tell = f(tell); shake = f(shake); shakeT = f(shakeT); whip = f(whip); whipV = f(whipV); bend = f(bend); roll = f(roll); dropY = f(dropY); dropX = f(dropX); fallV = f(fallV); mood = f(mood); party = f(party); facing = f(facing); jump = f(jump); backTurn = f(backTurn); armTurn = f(armTurn); surface = f(surface); away = f(away); late = f(late); fresh = f(fresh); masked = f(masked); sad = f(sad); over = f(over);
    }

    private void feet(Fencer f, float x, float out, float spread, float dt, boolean lunging) {
        float v = f.v * dir; float[] goal = {x + spread + v * 0.09f, x - spread - 0.01f + v * 0.09f}; boolean air = f.act == Fencer.HOP && f.t < 0.30f || f.act == Fencer.FALL;
        if (fresh) { foot[0] = goal[0]; foot[1] = goal[1]; swing[0] = swing[1] = 1; }
        if (climb > 0) { float k = Math.min(1, climb * 4); foot[0] = x + spread * 0.8f; foot[1] = x - spread * 0.8f; lift[0] = 0.24f * k; lift[1] = 0.16f * k; swing[0] = swing[1] = 1; return; }
        if (jump > 0.001f) { lift[0] = lift[1] = jump; foot[0] += (goal[0] - foot[0]) * Math.min(1, dt * 9); foot[1] += (goal[1] - foot[1]) * Math.min(1, dt * 9); return; }
        if (air) { float k = sin(clamp(f.t / 0.30f) * 3.1416f); foot[0] += (x + 0.36f - foot[0]) * Math.min(1, dt * 26); foot[1] += (x - 0.38f - foot[1]) * Math.min(1, dt * 40); lift[0] = 0.10f * k + 0.05f * k * k; lift[1] = 0.13f * k; swing[0] = swing[1] = 1; if (f.act == Fencer.FALL) lift[0] = Math.min(0.5f, f.t * 1.6f); return; }
        if (f.act == Fencer.WIND) { // The toes come up: the leap is near.
            float k = clamp(f.t / f.wind); lift[0] = Math.max(lift[0] - dt, 0.05f * k); foot[0] += (x + spread - foot[0]) * Math.min(1, dt * 12); land(1, goal[1], dt, v); return; }
        if (lunging) {
            float far = x + (f.running ? out * 0.95f + spread : out * 0.74f + 0.40f + 0.12f * clamp(out / 0.5f));
            if (f.running) { // Running: the feet pass each other.
                float c = out * 4.2f; foot[0] = x + out * 0.95f + 0.42f * cos(c); foot[1] = x + out * 0.95f - 0.42f * cos(c); lift[0] = Math.max(0, -sin(c)) * 0.16f; lift[1] = Math.max(0, sin(c)) * 0.16f; swing[0] = swing[1] = 1; return; }
            foot[0] += (far - foot[0]) * Math.min(1, dt * 30); float k = clamp(f.t / Math.max(0.08f, f.fast)); lift[0] = f.act == Fencer.THRUST ? 0.10f * sin(k * 3.1416f) : Math.max(0, lift[0] - dt * 1.2f); lift[1] = 0; swing[0] = 1; swing[1] = 1;
            float least = x + out * 0.74f - 0.90f; if (foot[1] < least) foot[1] = least; return;
        }
        // Steps: the foot on the side of the movement goes first, the other follows; never both in the air.
        float e0 = Math.abs(goal[0] - foot[0]), e1 = Math.abs(goal[1] - foot[1]); boolean free = swing[0] >= 1 && swing[1] >= 1 || Math.min(swing[0], swing[1]) > 0.72f && swing[0] + swing[1] > 1.72f;
        if (free) { float least = Math.abs(v) > 0.3f ? 0.10f : 0.05f; int first = v >= 0 ? 0 : 1; float a = first == 0 ? e0 : e1, b = first == 0 ? e1 : e0; int go = a > least && a >= b * 0.92f ? first : b > least ? 1 - first : -1; if (go >= 0 && swing[go] >= 1) { swing[go] = 0; from[go] = foot[go]; dur[go] = Math.max(0.095f, 0.19f - 0.045f * Math.abs(v)); } }
        for (int i = 0; i < 2; i++) land(i, goal[i] + v * 0.05f, dt, v);
    }
    private void land(int i, float goal, float dt, float v) {
        if (swing[i] >= 1) { lift[i] = Math.max(0, lift[i] - dt * 1.5f); return; }
        swing[i] = Math.min(1, swing[i] + dt / dur[i]); if (swing[i] >= 1) landed++; float k = ease(swing[i]); foot[i] = mix(from[i], goal, k); lift[i] = sin(swing[i] * 3.1416f) * (0.035f + 0.012f * Math.min(2, Math.abs(v)));
    }
    /** The sash's loose end hangs and trails. */
    private void chain(float dt) {
        float ax = dir * (bodyX + s[HIPX] - 0.13f) + dropX * dir, ay = s[HIPY] + 0.15f + jump + dropY; int n = tx.length;
        if (tx[0] == 0 && ty[0] == 0 || Math.abs(tx[0] - ax) > 1.2f) for (int i = 0; i < n; i++) { tx[i] = ox[i] = ax - dir * i * 0.03f; ty[i] = oy[i] = ay - i * 0.045f; }
        float h = Math.min(dt, 0.02f);
        for (int i = 1; i < n; i++) { float vx = (tx[i] - ox[i]) * 0.93f, vy = (ty[i] - oy[i]) * 0.93f; ox[i] = tx[i]; oy[i] = ty[i]; tx[i] += vx - dir * 0.9f * h * h * (1 + 2 * i / (float) n) * (1.2f + sin(clock * 2 + i)); ty[i] += vy - 5.5f * h * h; }
        for (int q = 0; q < 6; q++) { tx[0] = ax; ty[0] = ay; for (int i = 1; i < n; i++) { float dx = tx[i] - tx[i - 1], dy = ty[i] - ty[i - 1], l = (float) Math.sqrt(dx * dx + dy * dy) + 1e-6f, e = (l - 0.048f) / l * (i == 1 ? 1 : 0.5f); if (i > 1) { tx[i - 1] += dx * e; ty[i - 1] += dy * e; } tx[i] -= dx * e; ty[i] -= dy * e; if (ty[i] < 0.03f + Math.min(0, dropY * 9)) ty[i] = 0.03f + Math.min(0, dropY * 9);
                // It is wire, so it won't fold sharply.
                if (i > 1) { float mx = tx[i - 2] + (tx[i - 1] - tx[i - 2]) * 2, my = ty[i - 2] + (ty[i - 1] - ty[i - 2]) * 2; tx[i] += (mx - tx[i]) * 0.06f; ty[i] += (my - ty[i]) * 0.06f; } } }
    }

    // ---- Bending ------------------------------------------------------------------------------------------------------
    private boolean world; private float hb;
    /** From the fencer's frame to the room, with its hand-made unevenness, its quiver and its fall. */
    public void at(float[] p) {
        if (world) return; float x = p[0], y = p[1], z = p[2];
        x += 0.0035f * sin(y * 31 + phase * 9 + z * 11); y += 0.0035f * sin(x * 0 + z * 40 + phase * 5 + y * 23);
        if (shake > 0.002f) { float w = shake * sin(shakeT * 62 - y * 5) * (0.25f + y * 0.6f); x += w * 0.075f; z += shake * cos(shakeT * 51 + y * 4) * 0.05f * y; y += shake * sin(shakeT * 74 + x * 6) * 0.012f; }
        y = y * look.tall;
        if (roll != 0) { float px = bodyX - 0.34f, dx = x - px, dy = y; float c = cos(-roll), sn = sin(-roll); x = px + dx * c - dy * sn; y = dx * sn + dy * c; }
        p[0] = dir * (x + dropX); p[1] = y + dropY + FLOOR; p[2] = z + MID;
    }
    private final float[] j = new float[2];
    /** The joint between two bones that go from (ax, ay) to (bx, by); side picks which way it folds. */
    private void joint(float ax, float ay, float bx, float by, float l1, float l2, float side) {
        float dx = bx - ax, dy = by - ay, d = (float) Math.sqrt(dx * dx + dy * dy) + 1e-5f, m = Math.min(d, (l1 + l2) * 0.998f), a = (l1 * l1 - l2 * l2 + m * m) / (2 * m), h = (float) Math.sqrt(Math.max(0, l1 * l1 - a * a)); j[0] = ax + dx / d * a - dy / d * h * side; j[1] = ay + dy / d * a + dx / d * h * side;
    }
    private float R;
    private void ink(Wire w, int rgb, float polish) { w.color(rgb, polish); }

    /** Bends the whole figure. */
    public void bend(Wire w) {
        w.warp = this; world = false; R = 0.0125f * look.thick; w.sides = 6; w.sub = 3; w.rough = 0.8f; int kinks = dir > 0 ? 100 : 500;
        float hx = bodyX + s[HIPX], hy = s[HIPY] + jump, lean = s[LEAN], st = look.stout, sl = sin(lean), cl = cos(lean); // hips and the line of the back
        float nx = hx + sl * 0.52f, ny = hy + cl * 0.52f; // base of the neck
        float shx = hx + sl * 0.45f + 0.05f, shy = hy + cl * 0.45f; int m = look.metal; float po = look.polish;
        // ---- Legs, the far one first. Each is one wire round thigh, calf and foot.
        for (int i = 1; i >= 0; i--) { w.seed = kinks + 20 * i;
            float ax = foot[i], ay = 0.075f + lift[i] + (jump > 0 ? 0 : 0), z = i == 0 ? 0.075f : -0.085f, px = hx + (i == 0 ? 0.035f : -0.035f); boolean back = i == 1; float ex = ax - px, ey = ay - hy, l = (float) Math.sqrt(ex * ex + ey * ey), most = THIGH + SHIN - 0.004f; if (l > most) { ax = px + ex / l * most; ay = hy + ey / l * most; if (ay < 0.075f) ay = 0.075f; }
            joint(px, hy, ax, ay, THIGH, SHIN, back ? -1 : 1); if (back && l > 0.80f) { /* nearly straight */ } leg(w, px, hy, j[0], j[1], ax, ay, z, back, lift[i], m, po, st);
        }
        // ---- Trunk: an outline of chest and back, with rings round it that show its depth.
        w.seed = kinks + 40; ink(w, m, po); float b = st; w.begin(R);
        trunk(w, hx, hy, sl, cl, -0.085f * b, -0.03f, 0.02f); trunk(w, hx, hy, sl, cl, -0.075f * b, 0.13f, 0.02f); trunk(w, hx, hy, sl, cl, -0.105f * b, 0.30f, 0.01f); trunk(w, hx, hy, sl, cl, -0.095f, 0.43f, 0); trunk(w, hx, hy, sl, cl, -0.03f, 0.505f, -0.01f); trunk(w, hx, hy, sl, cl, 0.05f, 0.49f, -0.01f); trunk(w, hx, hy, sl, cl, 0.115f * b, 0.40f, 0); trunk(w, hx, hy, sl, cl, 0.135f * b, 0.28f, 0.01f); trunk(w, hx, hy, sl, cl, 0.085f * b + 0.06f * (b - 1), 0.13f, 0.02f); trunk(w, hx, hy, sl, cl, 0.095f * b, -0.01f, 0.02f); trunk(w, hx, hy, sl, cl, 0.01f, -0.055f, 0.02f); w.end(true);
        // The jacket: coloured wire wound round and round, from the waist to the collar.
        w.color(look.color, 0.5f); w.rough = 0.35f; w.sides = 5; w.sub = 2; w.begin(R * 0.80f); int rounds = 13; for (int i = 0; i <= rounds * 8; i++) { float g = i / (rounds * 8f), h = 0.150f + 0.318f * g, a = i * 0.7854f, r = (0.083f + 0.040f * sin(Math.min(1, g * 1.35f) * 1.9f) - 0.055f * Math.max(0, g - 0.80f) / 0.2f) * b; trunk(w, hx, hy, sl, cl, 0.010f + cos(a) * r, h, sin(a) * 0.98f * r); } w.end(false); w.sides = 6; w.sub = 3;
        sash(w, hx, hy, sl, cl, b); w.rough = 0.8f; w.seed = kinks + 60;
        // ---- The arm behind.
        float bsx = shx - 0.10f, bsy = shy - 0.01f, bhx = hx + s[BACKX] + sl * 0.3f, bhy = s[BACKY] + jump + (hy - 0.80f) * 0.5f; float d = (float) Math.hypot(bhx - bsx, bhy - bsy), mx = UPPER + FORE - 0.01f; if (d > mx) { bhx = bsx + (bhx - bsx) / d * mx; bhy = bsy + (bhy - bsy) / d * mx; }
        float ez = -0.13f;
        // With the hand raised behind, the elbow hangs back and low, clear of the head; on its way there it swings out to the side.
        float pass = (float) Math.max(0, Math.min(0.05, clock - bent)) * 26; bent = clock;
        float goal = by() ? 3.1416f : ease((bhy - bsy + 0.12f) / 0.24f) * 3.1416f; backTurn += Math.max(-pass, Math.min(pass, goal - backTurn)); ez -= elbow(bsx, bsy, bhx, bhy, -1, backTurn);
        seen[0] = j[0] - bsx; seen[1] = j[1] - bsy; seen[2] = bsy; arm(w, bsx, bsy, -0.09f, j[0], j[1], ez, bhx, bhy, -0.12f, m, po); hand(w, j[0], j[1], bhx, bhy, -0.12f);
        // ---- The head on its neck.
        w.seed = kinks + 90; w.rough = 0.4f; head(w, nx, ny, lean); w.rough = 0.8f; w.seed = kinks + 200;
        // ---- The arm with the blade.
        float hax = hx + s[HANDX] + sl * 0.25f, hay = s[HANDY] + jump + (hy - 0.80f) * 0.55f, hz = 0.12f + s[HANDZ]; d = (float) Math.hypot(hax - shx, hay - shy); if (d > mx) { hax = shx + (hax - shx) / d * mx; hay = shy + (hay - shy) / d * mx; }
        joint(shx, shy, hax, hay, UPPER, FORE, 1); float above = j[1] - Math.max(shy, hay); if (above > 0.05f) over = true; else if (above < -0.03f) over = false; armTurn += Math.max(-pass, Math.min(pass, (over ? 3.1416f : 0) - armTurn)); float az = 0.13f + elbow(shx, shy, hax, hay, 1, armTurn); seen[3] = j[0] - shx; seen[4] = j[1] - shy; arm(w, shx, shy, 0.09f, j[0], j[1], az, hax, hay, hz, m, po);
        w.rough = 0; blade(w, hax, hay, hz); w.warp = null;
    }
    /** An elbow swings from one side of the arm to the other over time, never at once. */
    private float bent, backTurn, armTurn; private boolean over;
    /** The elbow turned by an angle round the line from shoulder to hand; returns how far it stands out to the side. */
    private float elbow(float sx, float sy, float hx, float hy, int side, float angle) {
        joint(sx, sy, hx, hy, UPPER, FORE, side); float ux = j[0], uy = j[1]; joint(sx, sy, hx, hy, UPPER, FORE, -side); float mx = (ux + j[0]) / 2, my = (uy + j[1]) / 2, ox = ux - mx, oy = uy - my, c = cos(angle); j[0] = mx + ox * c; j[1] = my + oy * c; return (float) Math.hypot(ox, oy) * Math.abs(sin(angle));
    }
    /** For the checks: where the elbows are, seen from their shoulders. */
    public final float[] seen = new float[5];
    private boolean by() { return s[BACKX] > -0.05f; }
    private void trunk(Wire w, float hx, float hy, float sl, float cl, float x, float h, float z) { float k = clamp(h / 0.5f); /* the back curves a little */ float c = 0.02f * sin(k * 3.14f); w.p(hx + sl * h + cl * (x - c), hy + cl * h - sl * (x - c), z); }

    private void leg(Wire w, float hx, float hy, float kx, float ky, float ax, float ay, float z, boolean back, float up, int m, float po, float st) {
        ink(w, m, po); float t1x = kx - hx, t1y = ky - hy, l1 = (float) Math.hypot(t1x, t1y) + 1e-5f, t2x = ax - kx, t2y = ay - ky, l2 = (float) Math.hypot(t2x, t2y) + 1e-5f; t1x /= l1; t1y /= l1; t2x /= l2; t2y /= l2;
        // Across the bone, towards the front of the leg.
        float n1x = -t1y, n1y = t1x, n2x = -t2y, n2y = t2x, nkx = n1x + n2x, nky = n1y + n2y, nl = (float) Math.hypot(nkx, nky) + 1e-5f; nkx /= nl; nky /= nl; float b = 0.85f + 0.15f * st;
        // The foot points at the rival in front, and a little aside behind; its heel stays down while the toes lift.
        float toe = back ? 0.135f : 0.185f, pitch = back ? -Math.min(0.5f, Math.max(0, (hx - ax) - 0.55f) * 1.1f) - up * 2.0f : up * 2.6f, cp = cos(pitch), sp = sin(pitch); float fz = back ? 0.06f : 0;
        w.begin(R); w.p(hx + n1x * 0.075f * b, hy + n1y * 0.075f * b, z, 1.16f); w.p(hx + t1x * l1 * 0.40f + n1x * 0.082f * b, hy + t1y * l1 * 0.40f + n1y * 0.082f * b, z + 0.02f, 1.14f); w.p(hx + t1x * l1 * 0.82f + n1x * 0.055f, hy + t1y * l1 * 0.82f + n1y * 0.055f, z + 0.02f); w.p(kx + nkx * 0.056f, ky + nky * 0.056f, z + 0.02f, 1.02f);
        w.p(kx + t2x * l2 * 0.20f + n2x * 0.040f, ky + t2y * l2 * 0.20f + n2y * 0.040f, z + 0.02f); w.p(kx + t2x * l2 * 0.62f + n2x * 0.036f, ky + t2y * l2 * 0.62f + n2y * 0.036f, z + 0.02f); w.p(ax + n2x * 0.030f, ay + n2y * 0.030f + 0.012f, z + 0.02f, 0.84f);
        w.end(false); w.begin(R); w.p(hx - n1x * 0.075f * b, hy - n1y * 0.075f * b - 0.01f, z); w.p(hx + t1x * l1 * 0.30f - n1x * 0.078f * b, hy + t1y * l1 * 0.30f - n1y * 0.078f * b, z - 0.02f); w.p(hx + t1x * l1 * 0.75f - n1x * 0.050f, hy + t1y * l1 * 0.75f - n1y * 0.050f, z - 0.02f); w.p(kx - nkx * 0.036f, ky - nky * 0.036f, z - 0.02f);
        w.p(kx + t2x * l2 * 0.28f - n2x * 0.066f, ky + t2y * l2 * 0.28f - n2y * 0.066f, z - 0.02f); w.p(kx + t2x * l2 * 0.48f - n2x * 0.058f, ky + t2y * l2 * 0.48f - n2y * 0.058f, z - 0.02f); w.p(kx + t2x * l2 * 0.82f - n2x * 0.030f, ky + t2y * l2 * 0.82f - n2y * 0.030f, z - 0.02f); w.p(ax - n2x * 0.030f, ay - n2y * 0.030f, z - 0.02f, 0.84f); w.end(false);
        // Knee: a short bow; ankle: wire wound round.
        w.begin(R * 0.7f); w.p(kx + nkx * 0.050f - t1x * 0.03f, ky + nky * 0.050f - t1y * 0.03f, z + 0.035f); w.p(kx + nkx * 0.012f, ky + nky * 0.012f, z + 0.055f); w.p(kx + nkx * 0.040f + t2x * 0.04f, ky + nky * 0.040f + t2y * 0.04f, z + 0.035f); w.end(false);
        // The shin is a second length of wire, spliced on below the knee.
        ink(w, bare(m), 0.9f); w.splice(kx + t2x * l2 * 0.05f + n2x * 0.050f, ky + t2y * l2 * 0.05f + n2y * 0.050f, z + 0.02f, kx + t2x * l2 * 0.19f + n2x * 0.041f, ky + t2y * l2 * 0.19f + n2y * 0.041f, z + 0.02f, R);
        w.color(look.color, 0.5f); float gx = ax - 0.045f, gy = ay - 0.062f; float[][] f = {{0.012f, 0.085f}, {0.075f, 0.052f}, {toe * 0.85f, 0.030f}, {toe + 0.035f, 0.016f}, {toe * 0.8f, 0.0f}, {0.06f, 0.004f}, {-0.012f, 0.0f}, {-0.030f, 0.030f}, {-0.022f, 0.085f}}; float hxp = back ? toe * 0.75f : -0.01f; // turns over the ball of the foot behind, over the heel in front
        w.begin(R * 1.08f); for (float[] q : f) { float px = q[0] - hxp, py = q[1]; w.p(gx + hxp + px * cp - py * sp, gy + px * sp + py * cp, z + fz * q[0] * 6 + (q == f[1] || q == f[5] ? 0.028f : 0)); } w.end(true);
        w.color(look.color, 0.5f); w.wrap(ax - t2x * 0.012f, ay - t2y * 0.012f + 0.006f, z, ax - t2x * 0.040f, ay - t2y * 0.040f + 0.006f, z, 0.036f, R * 0.6f, 2.2f);
    }
    private static int blend(int a, int b, float t) { int o = 0; for (int i = 16; i >= 0; i -= 8) o = o << 8 | Math.round((a >> i & 255) + ((b >> i & 255) - (a >> i & 255)) * t); return o; }
    /** The same metal where it has been handled most. */
    private static int bare(int c) { return ((c >> 16 & 255) * 2 + 0x9c) / 3 << 16 | ((c >> 8 & 255) * 2 + 0x94) / 3 << 8 | ((c & 255) * 2 + 0x88) / 3; }
    private void arm(Wire w, float ax, float ay, float az, float ex, float ey, float ez, float hx, float hy, float hz, int m, float po) {
        ink(w, m, po); float t1x = ex - ax, t1y = ey - ay, l1 = (float) Math.hypot(t1x, t1y) + 1e-5f, t2x = hx - ex, t2y = hy - ey, l2 = (float) Math.hypot(t2x, t2y) + 1e-5f; t1x /= l1; t1y /= l1; t2x /= l2; t2y /= l2; float n1x = -t1y, n1y = t1x, n2x = -t2y, n2y = t2x, kx = n1x + n2x, ky = n1y + n2y, nl = (float) Math.hypot(kx, ky) + 1e-5f; kx /= nl; ky /= nl;
        for (int i = 0; i < 2; i++) { float g = i == 0 ? 1 : -1, o = i == 0 ? 0.012f : -0.012f; w.begin(R * 0.95f); w.p(ax + n1x * 0.048f * g, ay + n1y * 0.048f * g, az + o); w.p(ax + t1x * l1 * 0.45f + n1x * 0.050f * g, ay + t1y * l1 * 0.45f + n1y * 0.050f * g, (az + ez) / 2 + o); w.p(ex + kx * 0.036f * g, ey + ky * 0.036f * g, ez + o); w.p(ex + t2x * l2 * 0.35f + n2x * 0.042f * g, ey + t2y * l2 * 0.35f + n2y * 0.042f * g, ez + (hz - ez) * 0.35f + o); w.p(hx + n2x * 0.022f * g, hy + n2y * 0.022f * g, hz + o); w.end(false); }
        ink(w, bare(m), 0.9f); w.splice(ex + t2x * l2 * 0.07f + n2x * 0.037f, ey + t2y * l2 * 0.07f + n2y * 0.037f, ez + (hz - ez) * 0.07f + 0.012f, ex + t2x * l2 * 0.24f + n2x * 0.041f, ey + t2y * l2 * 0.24f + n2y * 0.041f, ez + (hz - ez) * 0.24f + 0.012f, R * 0.95f); ink(w, m, po);
        // The shoulder: a loop that ties the arm to the trunk.
        w.begin(R * 0.8f); for (int i = 0; i < 8; i++) { float a = i * 0.7854f; w.p(ax + cos(a) * 0.052f, ay + sin(a) * 0.052f, az * (0.80f + 0.25f * cos(a * 2))); } w.sub = 3; w.end(true); w.sub = 3;
        w.wrap(hx - t2x * 0.045f, hy - t2y * 0.045f, hz, hx - t2x * 0.012f, hy - t2y * 0.012f, hz, 0.028f, R * 0.55f, 2.2f);
    }
    /** An open, easy hand: thumb and three loops of fingers. */
    private void hand(Wire w, float ex, float ey, float hx, float hy, float z) {
        float ux = hx - ex, uy = hy - ey, l = (float) Math.hypot(ux, uy) + 1e-5f; ux /= l; uy /= l; float g = 0.25f * sin(clock * 1.9f + phase), droop = 0.55f + g * 0.3f; float nx = -uy, ny = ux; if (ny > 0) { nx = -nx; ny = -ny; }
        for (int i = 0; i < 3; i++) { float a = -0.30f + i * 0.34f, fx = ux * cos(a) + nx * sin(a), fy = uy * cos(a) + ny * sin(a), len = i == 1 ? 0.105f : 0.092f, sx = -fy * 0.011f, sy = fx * 0.011f, dx = nx * droop * 0.05f, dy = ny * droop * 0.05f; w.begin(R * 0.62f); w.p(hx + sx, hy + sy, z + i * 0.012f); w.p(hx + fx * len * 0.6f + sx, hy + fy * len * 0.6f + sy, z + i * 0.014f); w.p(hx + fx * len + dx, hy + fy * len + dy, z + i * 0.014f); w.p(hx + fx * len * 0.55f - sx, hy + fy * len * 0.55f - sy, z + i * 0.014f); w.p(hx - sx, hy - sy, z + i * 0.012f); w.sub = 3; w.end(false); }
        w.begin(R * 0.62f); w.p(hx, hy, z); w.p(hx - nx * 0.035f + ux * 0.02f, hy - ny * 0.035f + uy * 0.02f, z + 0.02f); w.p(hx - nx * 0.050f + ux * 0.060f, hy - ny * 0.050f + uy * 0.060f, z + 0.03f); w.end(false); w.sub = 3;
    }
    public static final int[] SASH = {0xe9dcc0, 0xe0a92e, 0x2f8f83, 0x7a4fa0, 0xc8502e, 0x4b8f3a, 0x3f7fb5, 0xd9628a};
    private void sash(Wire w, float hx, float hy, float sl, float cl, float b) {
        w.color(look.sash == 0 ? 0xe9dcc0 : SASH[look.sash % SASH.length], 0.45f); int turns = look.sash % 4 == 1 ? 4 : look.sash % 4 == 2 ? 2 : 3; float th = look.sash >= 4 ? 1.25f : 1.05f;
        w.begin(R * th); for (int i = 0; i <= turns * 9; i++) { float a = i * 0.698f - 1.57f, h = 0.085f + 0.022f * i / 9f - 0.01f * turns; trunk(w, hx, hy, sl, cl, 0.006f + cos(a) * 0.104f * b, h, sin(a) * 0.098f * b); } w.sub = 3; w.end(false);
        world = true; int tails = look.sash == 3 || look.sash >= 6 ? 2 : 1; for (int k = 0; k < tails; k++) { w.begin(R * th); for (int i = 0; i < tx.length; i++) { float q = i / (float) (tx.length - 1), curl = 0.020f * sin(i * 1.25f + clock * 1.5f) * q * 1.6f + look.sash == 2 || look.sash == 5 ? sin(i * 1.9f) * 0.022f : 0; w.p(tx[i] + (k == 1 ? -dir * 0.03f * i * q : 0) + curl, ty[i] + FLOOR + (k == 1 ? 0.05f * q : 0), MID + 0.02f + 0.05f * sin(q * 5 + k * 2 + phase) * q, i == tx.length - 1 ? 0.7f : 1); } w.end(false); }
        if (look.sash >= 5) w.bead(tx[tx.length - 1], ty[tx.length - 1] + FLOOR - 0.015f, MID + 0.03f, 0.022f); world = false; w.sub = 3;
    }

    private void blade(Wire w, float x, float y, float z) {
        float a = s[TIPA], len = 0.90f + (act == null ? 0 : act.kit.arm - 1.5f), z1 = z - 0.12f + s[TIPZ]; float bow = whip * 0.05f, b = bend;
        float ux = cos(a), uy = sin(a);
        // Against a body the point stays where it touched and the blade bows upwards.
        float surface = bodyGap(), reach = x + len; if (b > 0.01f && surface < reach) { float chord = Math.max(0.35f, surface - x), cut = mix(len, Math.max(0.45f, chord), b); bow += (float) Math.sqrt(Math.max(0, len * len - cut * cut)) * 0.40f * b; len = cut; }
        // Handle, guard, blade and button.
        w.color(look.metal, look.polish); w.begin(R * 1.2f); w.p(x - ux * 0.075f, y - uy * 0.075f - 0.01f, z); w.p(x - ux * 0.02f, y - uy * 0.02f, z); w.p(x + ux * 0.035f, y + uy * 0.035f, z); w.end(false); w.wrap(x - ux * 0.05f, y - uy * 0.05f, z, x + ux * 0.02f, y + uy * 0.02f, z, 0.022f, R * 0.6f, 4);
        fingers(w, x, y, z, ux, uy); w.color(look.color, 0.6f); guard(w, x + ux * 0.045f, y + uy * 0.045f, z, ux, uy);
        w.color(blend(look.steel, 0xffb01e, away), 0.95f + 1.05f * away); int n = 9; int kind = look.blade; w.begin(R * (0.72f + 0.95f * away)); for (int i = 0; i <= n; i++) { float t = i / (float) n, up = bow * sin(t * 3.1416f) * (0.6f + 0.8f * t) + whip * 0.10f * t * t, q = 0; if (kind == 3) q = sin(t * 31) * 0.012f * (1 - t); else if (kind == 5) q = 0.05f * sin(t * 3.1416f); w.p(x + ux * (0.05f + (len - 0.05f) * t) - uy * (up + q), y + uy * (0.05f + (len - 0.05f) * t) + ux * (up + q), z + (z1 - z) * t, 1.25f - 0.55f * t); } w.sub = 3; w.end(false); w.sub = 3;
        if (kind == 2 || kind == 6) w.wrap(x + ux * 0.10f, y + uy * 0.10f, z, x + ux * 0.34f, y + uy * 0.34f, z + (z1 - z) * 0.35f, 0.012f, R * 0.4f, kind == 6 ? 12 : 7);
        if (kind == 4) { w.color(look.color, 0.6f); w.ring(x + ux * 0.22f, y + uy * 0.22f, z, 0.022f, R * 0.5f, 1.2f, 0); w.ring(x + ux * 0.27f, y + uy * 0.27f, z, 0.018f, R * 0.5f, 1.2f, 0); }
        float px = x + ux * len - uy * whip * 0.10f, py = y + uy * len + ux * whip * 0.10f; w.color(look.color, 0.6f); w.bead(px, py, z1, 0.021f + 0.017f * tell + 0.007f * away);
        float[] p = {px, py, z1}; at(p); tipX = p[0]; tipY = p[1]; tipZ = p[2]; p[0] = x; p[1] = y; p[2] = z; at(p); handX = p[0]; handY = p[1];
    }
    private float bodyGap() { return surface; }
    private void fingers(Wire w, float x, float y, float z, float ux, float uy) { w.color(look.metal, look.polish); for (int i = 0; i < 3; i++) { float d = -0.032f + i * 0.024f; w.begin(R * 0.6f); for (int q = 0; q < 7; q++) { float a = q * 0.8976f; w.p(x + ux * d - uy * sin(a) * 0.030f, y + uy * d + ux * sin(a) * 0.030f, z + cos(a) * 0.030f); } w.sub = 2; w.end(true); } w.sub = 3; }
    private void guard(Wire w, float x, float y, float z, float ux, float uy) {
        int g = look.guard; float r = 0.062f; w.sub = 3;
        if (g == 1 || g == 4) { for (int k = 0; k < (g == 4 ? 4 : 3); k++) ringAcross(w, x + ux * (0.012f * k), y + uy * (0.012f * k), z, ux, uy, r * (1 - 0.22f * k), R * 0.85f); }
        else if (g == 2) { ringAcross(w, x, y, z, ux, uy, 0.045f, R); w.begin(R * 0.95f); w.p(x + uy * 0.10f - ux * 0.02f, y - ux * 0.10f - uy * 0.02f, z); w.p(x, y, z); w.p(x - uy * 0.10f - ux * 0.02f, y + ux * 0.10f - uy * 0.02f, z); w.end(false); }
        else if (g == 3) { w.begin(R * 0.9f); for (int i = 0; i <= 26; i++) { float a = i * 0.55f, q = r * (0.35f + 0.65f * i / 26f); w.p(x + ux * 0.03f * (1 - i / 26f) - uy * sin(a) * q, y + uy * 0.03f * (1 - i / 26f) + ux * sin(a) * q, z + cos(a) * q); } w.end(false); }
        else if (g == 5) { ringAcross(w, x, y, z, ux, uy, r, R); w.begin(R * 0.9f); w.p(x + uy * r, y - ux * r, z); w.p(x - ux * 0.05f + uy * 0.085f, y - uy * 0.05f - ux * 0.085f, z); w.p(x - ux * 0.13f + uy * 0.035f, y - uy * 0.13f - ux * 0.035f, z); w.end(false); }
        else if (g == 6) { for (int k = 0; k < 6; k++) { float a = k * 1.0472f; w.ring(x - uy * sin(a) * 0.045f, y + ux * sin(a) * 0.045f, z + cos(a) * 0.045f, 0.026f, R * 0.7f, 1.3f, 0); } }
        else { ringAcross(w, x, y, z, ux, uy, r, R * 1.15f); ringAcross(w, x + ux * 0.02f, y + uy * 0.02f, z, ux, uy, r * 0.6f, R * 0.7f); }
        w.sub = 3;
    }
    private void ringAcross(Wire w, float x, float y, float z, float ux, float uy, float r, float th) { w.begin(th); for (int q = 0; q < 10; q++) { float a = q * 0.62831853f; w.p(x - uy * sin(a) * r, y + ux * sin(a) * r, z + cos(a) * r); } w.end(true); }

    // ---- The head -----------------------------------------------------------------------------------------------------
    private static final float HS = 1.14f; private float hX, hY, hC, hS;
    private void h(Wire w, float x, float y, float z) { h(w, x, y, z, 1); }
    private void h(Wire w, float x, float y, float z, float t) { w.p(hX + (x * hC - y * hS) * HS, hY + (x * hS + y * hC) * HS, z * HS, t); }
    private void head(Wire w, float nx, float ny, float lean) {
        float tilt = -(lean * 0.35f + s[HEAD]); hC = cos(tilt); hS = sin(tilt); hX = nx + 0.035f + lean * 0.10f; hY = ny + 0.185f; ink(w, look.metal, look.polish);
        w.begin(R * 0.9f); w.p(nx - 0.045f, ny - 0.03f, 0);  h(w, -0.075f, -0.07f, -0.01f); w.end(false); w.begin(R * 0.9f); w.p(nx + 0.035f, ny - 0.03f, 0.01f);  h(w, 0.035f, -0.115f, 0.01f); w.end(false);
        float[] p = {0, 0, 0}; p[0] = hX; p[1] = hY; at(p); headX = p[0]; headY = p[1];
        Face.bend(w, new Face.Put() { public void p(Wire w, float x, float y, float z) { h(w, x, y, z); } public void bead(Wire w, float x, float y, float z, float r) { w.bead(hX + (x * hC - y * hS) * HS, hY + (x * hS + y * hC) * HS, z * HS, r); } }, look, s[BROW], clock + phase, R);
        mask(w);
    }
    /** The mask: a frame with a net bulging in front of the face, that swings up over the brow. */
    private void mask(Wire w) {
        float up = s[MASK], ha = up * 2.05f, c = cos(ha), sn = sin(ha), px = -0.02f, py = 0.075f; int kind = look.mask; w.sub = 3; w.color(kind == 0 ? 0x34333a : look.color, 0.6f); float th = R * 0.75f;
        w.begin(R * 0.95f); for (int i = 0; i < 12; i++) { float a = i * 0.5236f; m(w, 0.045f + 0.012f * cos(a), 0.005f + sin(a) * 0.158f, cos(a) * 0.112f, px, py, c, sn); } w.end(true);
        w.color(kind == 0 ? 0x3c3b42 : 0x3c3b42, 0.6f); int nv = kind == 3 ? 2 : 3, nh = kind == 2 ? 5 : kind == 5 ? 3 : 4;
        for (int i = 0; i < nh; i++) { float y = -0.105f + 0.21f * (i + 0.5f) / nh * 1.12f, r = (float) Math.sqrt(Math.max(0.05f, 1 - (y / 0.165f) * (y / 0.165f))); w.begin(th * 0.62f); for (int k = 0; k <= 6; k++) { float b = -1.5f + 3.0f * k / 6; m(w, 0.045f + cos(b) * 0.128f * r, y, sin(b) * 0.112f * r, px, py, c, sn); } w.end(false); }
        for (int i = 0; i < nv; i++) { float b = nv == 2 ? (i - 0.5f) * 1.3f : (i - 1) * 0.72f; w.begin(th * 0.62f); for (int k = 0; k <= 8; k++) { float a = -1.45f + 2.9f * k / 8, r = cos(a); m(w, 0.045f + cos(b) * 0.128f * r, 0.005f + sin(a) * 0.158f, sin(b) * 0.112f * r, px, py, c, sn); } w.end(false); }
        w.color(look.color, 0.55f);
        if (kind == 1 || kind == 4) { w.begin(R * 0.9f); m(w, 0.02f, 0.17f, 0, px, py, c, sn); m(w, -0.03f, 0.25f, 0, px, py, c, sn); m(w, -0.12f, 0.27f + 0.01f * sin(clock * 4), 0, px, py, c, sn); m(w, -0.20f, 0.20f + 0.015f * sin(clock * 4 + 1), 0, px, py, c, sn); w.end(false); if (kind == 4) { w.begin(R * 0.9f); m(w, 0.0f, 0.17f, 0, px, py, c, sn); m(w, -0.05f, 0.21f, 0, px, py, c, sn); m(w, -0.13f, 0.20f, 0, px, py, c, sn); m(w, -0.19f, 0.12f, 0, px, py, c, sn); w.end(false); } }
        if (kind == 5) { w.begin(R); m(w, 0.05f, 0.16f, 0.05f, px, py, c, sn); m(w, 0.02f, 0.25f, 0.06f, px, py, c, sn); m(w, -0.03f, 0.17f, 0.05f, px, py, c, sn); w.end(false); w.begin(R); m(w, 0.05f, 0.16f, -0.05f, px, py, c, sn); m(w, 0.02f, 0.25f, -0.06f, px, py, c, sn); m(w, -0.03f, 0.17f, -0.05f, px, py, c, sn); w.end(false); }
        if (kind == 6) { w.begin(R); for (int i = 0; i <= 6; i++) m(w, 0.05f - 0.02f * i, 0.165f + (i % 2 == 1 ? 0.085f : 0), 0.03f, px, py, c, sn); w.sub = 1; w.end(false); }
        w.sub = 3;
    }
    private void m(Wire w, float x, float y, float z, float px, float py, float c, float sn) { float dx = x - px, dy = y - py; h(w, px + dx * c - dy * sn, py + dx * sn + dy * c, z); }
}
