package fish.sim;

/** Someone else fishing, by the same rules and with the same finger as yours, only later and less steady. */
public final class Rival {
    private final Tackle t;
    private final float skill;
    private float wait = 0.8f, fx, fy, wantX, wantY;
    private boolean down, tease;
    private int turn;
    private Fish goal;
    // What it saw a moment ago.
    private static final int SEE = 9, KEEP = 64;
    private final float[] seen = new float[SEE * KEEP];
    private int head;

    /** skill 0..1. In wide water the big fish are further from your side, so there a strong one is a little less able. */
    public Rival(Tackle t, float skill, float wide) {
        if (skill > 0.3f) skill *= 1 - 0.07f * U.clamp(wide - 7.8f, 0, 1.5f);
        this.t = t;
        this.skill = skill;
        // Better anglers bring better rods and lines.
        t.power = 1 + 0.26f * skill;
        t.line = 1 + 0.36f * skill + 0.22f * skill * skill;
        turn = t.who * 57 + (int) (skill * 100);
    }

    private float any() { return U.hash(turn++); }

    private void to(float x, float y, float dt) {
        float dx = x - fx, dy = y - fy, l = U.len(dx, dy), m = Math.min(l, 9 * dt);
        if (l < 0.0001f) return;
        dx *= m / l;
        dy *= m / l;
        t.drag(dx, dy);
        fx += dx;
        fy += dy;
    }

    private void press() {
        if (down) return;
        t.press();
        fx = fy = 0;
        down = true;
    }

    private void lift() {
        if (!down) return;
        t.release();
        fx = fy = 0;
        down = false;
    }

    private Fish choose(Pond p) {
        Fish best = null;
        float score = 0;
        for (Fish f : p.fish) {
            if (!f.free() || f.state == Fish.CURIOUS && f.by != t.who) continue;
            boolean can = false;
            for (int l : p.water.box) can |= p.likes(f, l);
            if (!can) continue;
            // The better ones go for the big fish, and nobody likes to cast across the other boat.
            float s = 1 + (skill < 0.1f ? -0.5f + 8 * skill : 0.2f + skill) * f.weight() * 0.5f + 0.8f * any() - 0.10f * U.abs(f.x - t.seatX);
            if (f == goal) s -= 1.5f;
            for (int i = 0; t.who == 0 && i < p.left.length; i++) if (p.left[i] > 0 && Kind.ALL[p.water.want[i][0]] == f.kind) s += 50;
            if (s > score) { score = s; best = f; }
        }
        return best;
    }

    private void cast(Pond p) {
        goal = choose(p);
        if (goal == null) return;
        if (!p.likes(goal, t.lure)) for (int l : p.water.box) if (p.likes(goal, l)) { p.choose(t, l); break; }
        float off = goal.kind.temper == Kind.SHY ? 1.5f : 0.9f;
        if (goal.x + off > p.W - 0.5f || goal.x - off > 0.5f && any() < 0.5f) off = -off;
        p.castTo(t, goal.x + off + (any() - 0.5f) * (1.2f - skill));
        wait = 0.7f;
    }

    public void play(Pond p, float dt) {
        wait -= dt;
        float late = 0.52f - 0.28f * skill;
        switch (t.state) {
            case Tackle.READY:
                lift();
                if (wait <= 0 && t.lures > 0) {
                    cast(p);
                    if (t.state == Tackle.READY) wait = 0.5f;
                }
                return;
            case Tackle.WATER: {
                float close = 99;
                boolean chase = false;
                for (Fish f : p.fish) if (f.by == t.who && (f.state == Fish.CURIOUS || f.state == Fish.LUNGE)) {
                    float d = U.len(f.noseX() - t.x, f.noseY() - t.y);
                    if (d < close) { close = d; chase = f.kind.temper == Kind.CHASER; }
                }
                if (close > 90 && t.t > 5.5f || goal == null) {
                    lift();
                    cast(p);
                    return;
                }
                boolean near = close < 1.4f;
                if (near && !chase) { lift(); wait = 0.4f; return; }
                if (wait <= 0) {
                    lift();
                    if (near && skill < 0.4f) { wait = 0.3f; return; }
                    press();
                    wantX = 0;
                    wantY = near ? -0.35f : t.y > goal.y + 0.4f ? -1.1f : t.y > goal.y - 0.5f ? -0.5f : Math.min(2.2f, goal.y - t.y);
                    wait = 0.55f + 0.5f * (1 - skill);
                }
                if (down) to(wantX, wantY, dt);
                return;
            }
            case Tackle.BITE:
                if (t.t < 0.03f) lift();
                if (t.t > late + 0.12f + (t.lure == Lure.STRING ? 1.2f : 0)) { press(); to(0, -1.3f, dt); }
                return;
            case Tackle.FIGHT:
                fight(p, dt, late);
                return;
            default:
                lift();
                wait = 0.6f + 3 * (1 - skill) * (1 - skill);
        }
    }

    private void fight(Pond p, float dt, float late) {
        Fish f = t.fish;
        int o = head * SEE;
        head = (head + 1) % KEEP;
        seen[o] = p.time;
        seen[o + 1] = f.runX;
        seen[o + 2] = f.runY;
        seen[o + 3] = f.move;
        seen[o + 4] = t.tension;
        seen[o + 5] = t.strain;
        seen[o + 6] = f.airborne ? 1 : 0;
        seen[o + 7] = f.vigour;
        int back = 0;
        for (int i = 1; i < KEEP; i++) {
            back = ((head - i + KEEP) % KEEP) * SEE;
            if (seen[back] < p.time - late || seen[back] > p.time) break;
        }
        if (skill < 0.1f && t.lures % 2 == 1 && t.t > 5 && t.t < 14) {
            // Granny nods off, and the fish knows it.
            lift();
            return;
        }
        press();
        float m = 0.70f + 0.16f * skill, x = 0, y = -1;
        char move = (char) seen[back + 3];
        if (move != 'r') { x = -seen[back + 1]; y = Math.min(-0.15f, -seen[back + 2]); }
        if (move == 'H') { x = f.x < p.W / 2 ? 1 : -1; y = -0.3f; }
        if (move == 'Z') { x = 0; y = -1; m *= 0.8f; }
        float l = U.len(x, y);
        if (seen[back + 4] > 1.02f) m *= 0.58f;
        if (seen[back + 5] > 0.30f + 0.2f * skill) m *= 0.6f;
        if (seen[back + 7] <= 0) { x = 0; y = -1; l = 1; m = 0.95f; }
        if (seen[back + 6] > 0) { to(0, 0.3f, dt); return; }
        x += (1.1f - skill) * 0.35f * U.drift(p.time * 2.3f, t.who + 9);
        to(x / l * m * Tackle.REACH, y / l * m * Tackle.REACH, dt);
    }
}
