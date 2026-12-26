package knot.game;

import knot.gfx.*;
import knot.sim.Hole;

/** One player on the course: walks up, stands to the ball, swings, watches, and takes it well or badly. */
final class Golfer {
    private static final int IDLE = 0, READY = 1, DOWN = 2, THROUGH = 3, WALK = 4, ACT = 5;
    static final float TALL = Figure.TALL;

    private final World world;
    private final Hole hole;
    private final int who;
    private final Figure.Stand stand = new Figure.Stand();
    private final float[] now = new float[Pose.N], from = new float[Pose.N], goal = new float[Pose.N], top = new float[Pose.N];
    private int state = IDLE, act = Pose.WAIT;
    private float x, z, yaw, t, fade = 1, fadeFor = 0.3f, actAt, sway, stride;
    /** Left-handers stand on the other side of the ball. */
    boolean lefty;
    private boolean putter, left;
    private float power, bx, bz, dir, hitIn, wx, wz, wyaw;
    private float eyeX, eyeY, eyeZ, eyes;
    float shown = 1;

    Golfer(World world, Hole hole, int who) {
        this.world = world; this.hole = hole; this.who = who;
        actAt = who * 37 % 200;
        target();
        System.arraycopy(goal, 0, now, 0, Pose.N);
    }

    private static float clamp(float v, float a, float b) { return v < a ? a : v > b ? b : v; }
    private static float smooth(float t) { t = clamp(t, 0, 1); return t * t * (3 - 2 * t); }
    private static float turn(float a) { while (a > Math.PI) a -= 6.2832f; while (a < -Math.PI) a += 6.2832f; return a; }

    private void become(int s, float over) {
        System.arraycopy(now, 0, from, 0, Pose.N);
        fade = 0; fadeFor = over; state = s; t = 0;
    }

    /** Where the feet go for a ball and a line of play. */
    private float feetX(float d, boolean l) { return bx - (l ? -1 : 1) * (float) Math.cos(d) * Figure.BALL * TALL; }
    private float feetZ(float d, boolean l) { return bz - (l ? -1 : 1) * (float) Math.sin(d) * Figure.BALL * TALL; }
    private float facing(float d) { return (float) Math.PI / 2 - d + (lefty ? (float) Math.PI : 0); }

    /** Takes a stance at a ball; walks the last steps when it has just come into the picture. */
    void ready(float ballX, float ballZ, float d, boolean putt, boolean walk) {
        bx = ballX; bz = ballZ; dir = d; putter = putt; power = 0;
        float fx = feetX(d, lefty), fz = feetZ(d, lefty);
        if (walk) {
            // From behind and a little outside, as one does after reading the shot.
            float s = (float) Math.sin(d), c = (float) Math.cos(d), out = lefty ? 1 : -1;
            x = fx - s * 1.5f + c * out * 0.9f; z = fz + c * 1.5f + s * out * 0.9f;
            wx = fx; wz = fz; wyaw = facing(d);
            yaw = (float) Math.atan2(wx - x, wz - z);
            stride = 0;
            state = WALK; t = 0; fade = 1;
            target();
            System.arraycopy(goal, 0, now, 0, Pose.N);
        } else {
            boolean far = Math.abs(fx - x) + Math.abs(fz - z) > 0.4f;
            x = fx; z = fz; yaw = facing(d);
            if (far || state != READY) become(READY, far ? 0.01f : 0.25f);
        }
    }

    /** The aim and the pull, as the finger moves. */
    void aim(float d, float p, boolean putt) {
        if (state == WALK) {
            if (p <= 0) { dir = d; wx = feetX(d, lefty); wz = feetZ(d, lefty); wyaw = facing(d); putter = putt; return; }
            // The finger will not wait: be there at once.
            become(READY, 0.18f);
        } else if (state != READY) become(READY, 0.18f);
        if (putt != putter) become(READY, 0.2f);
        dir = d; power = p; putter = putt;
        x = feetX(d, lefty); z = feetZ(d, lefty); yaw = facing(d);
    }

    /** Lets go: the club meets the ball after the given time. */
    void swing(float seconds) {
        System.arraycopy(now, 0, top, 0, Pose.N);
        hitIn = seconds; state = DOWN; t = 0; fade = 1;
    }

    /** Waits somewhere, looking about. */
    void rest(float px, float pz, float turn) {
        if (state == IDLE && Math.abs(px - x) + Math.abs(pz - z) < 0.05f) { yaw = turn; return; }
        x = px; z = pz; yaw = turn;
        act = who % 2 == 0 ? Pose.WAIT : Pose.CALM;
        become(IDLE, 0.01f);
    }

    /** Waits beside a ball of its own. */
    void beside(float ballX, float ballZ, float d) {
        bx = ballX; bz = ballZ; dir = d;
        rest(feetX(d, lefty) - 0.35f * (float) Math.sin(d), feetZ(d, lefty) + 0.35f * (float) Math.cos(d), facing(d));
    }

    float x() { return x; }
    float z() { return z; }

    /** Shows a feeling, at a place, turned a way. */
    void feel(int clip, float px, float pz, float turn) {
        act = clip; actAt = clip == Pose.PROUD ? who * 23 % 40 : 0; wyaw = turn;
        if (Math.abs(px - x) + Math.abs(pz - z) < 0.05f) { become(ACT, 0.4f); return; }
        x = px; z = pz; yaw = turn; shown = 0;
        become(ACT, 0.01f);
    }

    /** Follows something with its eyes. */
    void watch(float px, float py, float pz) { eyeX = px; eyeY = py; eyeZ = pz; left = true; }

    private void target() {
        Pose.Clip s = world.moves[Pose.SWING], q = world.moves[Pose.PUTT];
        switch (state) {
            case READY:
                if (putter) { q.at(goal, 0, false); rock(goal, -power); }
                else s.at(goal, s.address + (s.top - s.address) * (float) Math.pow(power, 0.75), false);
                break;
            case DOWN: {
                float u = clamp(t / hitIn, 0, 1);
                if (putter) { q.at(goal, 0, false); rock(goal, -power * (1 - u * u)); }
                else {
                    s.at(goal, s.hit - (s.hit - s.top) * (float) Math.pow(power, 0.6) * (1 - u) * (1 + u * 0.4f), false);
                    Pose.mix(goal, top, goal, smooth(u * 1.7f));
                }
                break;
            }
            case THROUGH: {
                if (putter) { q.at(goal, 0, false); rock(goal, power * 0.9f * smooth(t * 2.6f)); }
                else {
                    // Runs out of speed towards a finish that suits the shot, and holds it.
                    float far = (s.n - 2 - s.hit) * clamp(0.30f + 0.8f * power, 0, 1), run = (0.55f + 0.45f * power) * 60;
                    s.at(goal, s.hit + far * (1 - (float) Math.exp(-t * run / far * 1.5f)), false);
                }
                break;
            }
            case WALK: { Pose.Clip w = world.moves[Pose.WALK]; w.at(goal, stride / (w.speed * TALL) * w.fps, true); break; }
            default: {
                Pose.Clip w = world.moves[act];
                // Back and forth, so that it never jumps.
                float n = w.n - 2, k = actAt % (2 * n);
                w.at(goal, k > n ? 2 * n - k : k, false);
            }
        }
    }

    /** A putt: shoulders, arms and club swing as one. */
    private static void rock(float[] p, float a) {
        a *= 0.55f;
        Pose.turn(p, Pose.CHESTQ, 0, 0.55f, 0.83f, a * 0.62f);
        float c = (float) Math.cos(a), s = (float) Math.sin(a), u = p[Pose.CLUB], v = p[Pose.CLUB + 1];
        p[Pose.CLUB] = u * c - v * s; p[Pose.CLUB + 1] = u * s + v * c;
    }

    void step(float dt) {
        t += dt;
        sway += dt;
        shown = Math.min(1, shown + dt * 3);
        if (state == IDLE || state == ACT) actAt += dt * world.moves[act].fps * (state == IDLE ? 0.8f : 1);
        if (state == ACT) yaw = turnTo(yaw, wyaw, Math.min(1, dt * 5));
        if (state == DOWN && t >= hitIn) { state = THROUGH; t = 0; }
        if (state == WALK) {
            float dx = wx - x, dz = wz - z, l = (float) Math.sqrt(dx * dx + dz * dz), go = Math.min(l, dt * 1.75f * Math.min(1, 0.45f + l));
            if (l < 0.04f) { yaw = turnTo(yaw, wyaw, 1); x = wx; z = wz; become(READY, 0.35f); }
            else {
                x += dx / l * go; z += dz / l * go; stride += go;
                yaw = turnTo(yaw, l > 0.55f ? (float) Math.atan2(dx, dz) : wyaw, Math.min(1, dt * 9));
            }
        }
        target();
        if (fade < 1) { fade = Math.min(1, fade + dt / fadeFor); Pose.mix(now, from, goal, smooth(fade)); } else System.arraycopy(goal, 0, now, 0, Pose.N);
        float want = left ? 1 : 0;
        eyes += (want - eyes) * Math.min(1, dt * 5);
    }

    private static float turnTo(float a, float b, float k) { return a + turn(b - a) * k; }

    private final float[] pose = new float[Pose.N], neck = new float[4], grip = new float[3], shaft = new float[3];

    /** Notes the figure and its club down for the picture. */
    void note(World.Ware club) {
        System.arraycopy(now, 0, pose, 0, Pose.N);
        float y = Math.max(hole.height(x, z), hole.water), breath = (float) Math.sin(sway * 1.9f + who);
        Pose.turn(pose, Pose.CHESTQ, 1, 0, 0, 0.012f * breath);
        if (eyes > 0.01f && state != DOWN) {
            // The head turns to what it watches, as far as a neck will go.
            float dx = eyeX - x, dz = eyeZ - z, a = turn((float) Math.atan2(dx, dz) - yaw), up = (float) Math.atan2(eyeY - y - 0.8f * TALL, Math.sqrt(dx * dx + dz * dz) + 0.3f);
            if (lefty) a = -a;
            a = clamp(a, -1.25f, 1.25f); up = clamp(up, -0.8f, 0.6f);
            float cy = (float) Math.cos(a / 2), sy = (float) Math.sin(a / 2), cp = (float) Math.cos(-up / 2), sp = (float) Math.sin(-up / 2);
            neck[0] = cy * cp; neck[1] = cy * sp; neck[2] = sy * cp; neck[3] = -sy * sp;
            float k = eyes * 0.85f, s = 0, l = 0;
            for (int i = 0; i < 4; i++) s += neck[i] * pose[Pose.HEADQ + i];
            for (int i = 0; i < 4; i++) { pose[Pose.HEADQ + i] = pose[Pose.HEADQ + i] * (1 - k) + neck[i] * (s < 0 ? -k : k); l += pose[Pose.HEADQ + i] * pose[Pose.HEADQ + i]; }
            for (int i = 0; i < 4; i++) pose[Pose.HEADQ + i] /= Math.sqrt(l);
        }
        boolean two = state == READY || state == DOWN || state == THROUGH;
        float hold = two ? fade < 1 && state == READY ? smooth(fade) : 1 : 0, ball = 0;
        if (state == READY) ball = clamp(1 - power * 7, 0, 1); else if (state == DOWN) ball = smooth((t / hitIn - 0.6f) / 0.4f); else if (state == THROUGH) ball = clamp(1 - t * 9, 0, 1);
        if (putter && state == READY) ball = clamp(1 - power * 20, 0, 1);
        float size = TALL * (0.75f + 0.25f * smooth(shown));
        stand.set(pose, x, y, z, yaw, size, hold, ball, 0.16f * (float) Math.sin(sway * 2.3f + who) + (state == WALK ? 0.3f * (float) Math.sin(sway * 7) : 0), lefty);
        world.figure(world.cast[who], stand);
        if (club == null || state == ACT) return;
        float cy = (float) Math.cos(yaw), sy = (float) Math.sin(yaw), sd = (float) Math.sin(dir), cd = (float) Math.cos(dir);
        world.line[0] = sd; world.line[1] = 0; world.line[2] = -cd;
        world.lie[0] = sy * 0.66f; world.lie[1] = -0.75f; world.lie[2] = cy * 0.66f;
        System.arraycopy(stand.grip, 0, grip, 0, 3);
        System.arraycopy(stand.club, 0, shaft, 0, 3);
        if (hold < 1) {
            // Carried in one hand, or leant on like a stick, with the head just touching the ground.
            float h = grip[1] - y - 0.04f, c = clamp(h / 1.17f, 0, 1), s = (float) Math.sqrt(1 - c * c), side = lefty ? 1 : -1;
            float ox = state == WALK ? -sy : sy * 0.7f + side * cy * 0.7f, oz = state == WALK ? -cy : cy * 0.7f - side * sy * 0.7f;
            float[] q = {ox * s, -c, oz * s};
            float l = 0;
            for (int i = 0; i < 3; i++) { shaft[i] = q[i] + (shaft[i] - q[i]) * hold; l += shaft[i] * shaft[i]; }
            for (int i = 0; i < 3; i++) shaft[i] /= Math.sqrt(l);
        }
        world.club(club, grip, shaft, size / TALL);
    }

    /** Once a picture, after noting: what is no longer pointed out is no longer watched. */
    void done() { left = false; }
}
