package qc.sim;

/** How a court surface treats the ball and the players' feet. */
public final class Surface {
    public final String name;
    public final float bounce;   // vertical restitution
    public final float friction; // share of horizontal speed lost at the bounce
    public final float footing;  // multiplier on player acceleration

    public Surface(String name, float bounce, float friction, float footing) {
        this.name = name;
        this.bounce = bounce;
        this.friction = friction;
        this.footing = footing;
    }

    public static final Surface HARD = new Surface("Hard", 0.76f, 0.30f, 1.0f);
    public static final Surface CLAY = new Surface("Clay", 0.80f, 0.38f, 0.92f);
    public static final Surface GRASS = new Surface("Grass", 0.69f, 0.23f, 0.95f);
    public static final Surface WOOD = new Surface("Wood", 0.73f, 0.20f, 1.0f);
    public static final Surface CARPET = new Surface("Carpet", 0.74f, 0.26f, 1.03f);
}
