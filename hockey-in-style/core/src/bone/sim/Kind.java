package bone.sim;

/** What each piece is good at. One thing each, and one thing it pays with. */
public enum Kind {
    PAGE("Page", "Quick to start and stop", 7.0f, 17f, 1.0f, 1.0f, 1.0f, 1, 1.0f),
    KNIGHT("Knight", "Fastest, but turns wide", 9.0f, 10.5f, 1.05f, 1.0f, 1.0f, 1, 1.25f),
    BISHOP("Bishop", "Long stick reaches passes", 6.7f, 13.5f, 1.65f, 1.0f, 1.0f, 1, 1.0f),
    ROOK("Rook", "Hard to knock off the puck", 6.4f, 12.5f, 1.05f, 1.0f, 1.0f, 2, 1.5f),
    QUEEN("Queen", "Her passes fly over white ice", 7.0f, 14f, 1.1f, 1.05f, 1.12f, 1, 1.0f),
    KING("King", "Hardest shot, slow feet", 5.9f, 11f, 1.05f, 1.28f, 1.0f, 1, 1.35f);

    public final String title, trait;
    public final float speed, push, reach, shot, pass, weight;
    public final int stands;

    Kind(String title, String trait, float speed, float push, float reach, float shot, float pass, int stands, float weight) {
        this.title = title;
        this.trait = trait;
        this.speed = speed;
        this.push = push;
        this.reach = reach;
        this.shot = shot;
        this.pass = pass;
        this.stands = stands;
        this.weight = weight;
    }

    public String id() { return name().toLowerCase(java.util.Locale.ROOT); }
}
