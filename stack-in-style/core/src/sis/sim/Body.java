package sis.sim;

/** A moving thing in the pile. */
public final class Body {
    public Shape shape;
    /** Which animal it is, who put it there (-1: nobody) and when. */
    public int kind = -1, side = -1, order;
    public float x, y, a, vx, vy, w;
    public float mass, im, ii, grip = 0.8f, bounce = 0f;
    /** Turning force of its own, towards upright (the cat), and walking speed (the tortoise). */
    public float upright, walk;
    public float lift;
    public boolean touchedGround;
    /** Drawn and shaped facing the other way. */
    public boolean flip;
    /** Steps since it came down on the table; turns on the pile; steps left of a habit; whose landing it last hopped for; steps to a hop; kicks taken. */
    public int down, turns, busy, hopped = -1, wait, kicks, sore;
    /** Hardest knock in the last step, for sounds. */
    public float knock;
    /** The same, counting only other animals and how heavy they are. */
    public float jolt;
    /** Asleep on the pile; or woken by the drop of this number, and the side it will jump to. */
    public boolean asleep;
    public int woken = -1, leap;
    /** Who woke it; -1: nobody who plays. */
    public int wokenBy = -1;
    /** Steps in which its legs still push. */
    public int push;
    /** For the picture only: where it was a step ago, and how far it is pressed together. */
    public float ox, oy, oa, give, giveSpeed;
    float c = 1, s, dx, dy, x0, y0, a0;
    /** Placement in the world's list. */
    int index;

    public Body(Shape shape, float density) {
        this.shape = shape;
        mass = shape.area * density;
        im = 1 / mass;
        ii = 1 / (mass * shape.inertia);
    }

    private Body() { }

    Body copy() {
        Body b = new Body();
        b.shape = shape; b.kind = kind; b.side = side; b.order = order;
        b.x = x; b.y = y; b.a = a; b.vx = vx; b.vy = vy; b.w = w;
        b.mass = mass; b.im = im; b.ii = ii; b.grip = grip; b.bounce = bounce;
        b.upright = upright; b.walk = walk; b.lift = lift; b.touchedGround = touchedGround; b.flip = flip;
        b.down = down; b.turns = turns; b.busy = busy; b.hopped = hopped; b.wait = wait; b.kicks = kicks; b.sore = sore;
        b.asleep = asleep; b.woken = woken; b.leap = leap; b.wokenBy = wokenBy; b.push = push;
        b.c = c; b.s = s; b.index = index;
        return b;
    }

    /** How much harder a heavy animal knocks. */
    float shove() { return 0.7f + 0.3f * Math.min(2, mass); }
    void a0() { a0 = a; }
    public void turn() { c = (float) Math.cos(a); s = (float) Math.sin(a); }
    public float worldX(float px, float py) { return x + c * px - s * py; }
    public float worldY(float px, float py) { return y + s * px + c * py; }
    public float speed() { return Shape.len(vx, vy) + Math.abs(w) * 0.5f; }
}
