package sis.sim;

/** What the pile stands on: something that rocks, swings or tips. */
public final class Base {
    /** The body it is, and how it moves. */
    public Body body;
    /** ROCK rolls on a round belly, HANG swings from a point above, TIP turns about a point below. */
    public static final int ROCK = 0, HANG = 1, TIP = 2;
    public int type;
    /** Radius of the belly, or distance from the pivot to the centre of mass. */
    public float radius;
    /** Height of the belly's centre above the centre of mass (ROCK). */
    public float above;
    /** Furthest tilt, spring towards level and resistance to turning. */
    public float most = 0.25f, spring, drag = 1f;
    /** World place of the pivot or, for ROCK, of the ground point when level. */
    public float px, py;

    Base copy(Body b) {
        Base n = new Base();
        n.body = b; n.type = type; n.radius = radius; n.above = above; n.most = most; n.spring = spring; n.drag = drag; n.px = px; n.py = py;
        n.jx = jx; n.jy = jy; n.jl = jl;
        return n;
    }

    float jx, jy, jl;
}
