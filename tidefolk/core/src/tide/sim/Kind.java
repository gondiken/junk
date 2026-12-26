package tide.sim;

/** Every creature and shore feature that can be drafted, with its numbers. All values are per single creature. */
public final class Kind {
    public static final int CRAB = 0, MINNOW = 1, SHRIMP = 2, URCHIN = 3, HERMIT = 4, JELLY = 5, PUFFER = 6, ARCHER = 7,
            WHELK = 8, EEL = 9, STAR = 10, OCTOPUS = 11, MANTIS = 12, FLYER = 13, TURTLE = 14, CUTTLE = 15, SLUG = 16,
            SEAHORSE = 17, DRIFTWOOD = 18, KELP = 19, ANEMONE = 20, COUNT = 21;
    public static final int FRONT = 0, MIDDLE = 1, BACK = 2;

    public final int id, count, home;
    public final String name, about;
    public final float hp, damage, period, range, speed, radius;

    private Kind(int id, String name, int count, float hp, float damage, float period, float range, float speed,
                 float radius, int home, String about) {
        this.id = id; this.name = name; this.count = count; this.hp = hp; this.damage = damage;
        this.period = period; this.range = range; this.speed = speed; this.radius = radius; this.home = home;
        this.about = about;
    }

    public boolean ranged() { return range > 2; }
    public boolean still() { return speed == 0; }

    public static final Kind[] ALL = {
        new Kind(CRAB, "Shore Crab", 1, 800, 68, 1.2f, 0.5f, 1.4f, 0.62f, FRONT,
            "Big claws. Shots hardly hurt it."),
        new Kind(MINNOW, "Minnows", 7, 90, 17, 0.7f, 0.35f, 2.5f, 0.24f, FRONT,
            "Seven quick little fish."),
        new Kind(SHRIMP, "Snapping Shrimp", 3, 120, 30, 1.1f, 4.8f, 1.4f, 0.34f, MIDDLE,
            "Three shooters. They snap bubbles."),
        new Kind(URCHIN, "Sea Urchin", 1, 820, 50, 1.0f, 0.45f, 1.1f, 0.55f, FRONT,
            "Prickly! Whoever bites it gets hurt."),
        new Kind(HERMIT, "Hermit Crabs", 2, 205, 40, 1.0f, 0.4f, 1.6f, 0.42f, FRONT,
            "Tough shells. Without them they hurry."),
        new Kind(JELLY, "Moon Jelly", 1, 400, 26, 1.0f, 4.2f, 1.1f, 0.5f, BACK,
            "Makes hurt friends well again."),
        new Kind(PUFFER, "Pufferfish", 1, 520, 48, 0.8f, 0.45f, 1.7f, 0.46f, FRONT,
            "When badly hurt, it goes BANG!"),
        new Kind(ARCHER, "Archerfish", 1, 255, 200, 2.5f, 9.5f, 1.2f, 0.42f, BACK,
            "Shoots whoever is farthest away."),
        new Kind(WHELK, "Whelk", 1, 310, 95, 2.3f, 6.5f, 0.9f, 0.5f, BACK,
            "Throws pebbles at a whole group."),
        new Kind(EEL, "Ribbon Eel", 1, 440, 45, 1.2f, 2.8f, 1.6f, 0.44f, MIDDLE,
            "Its spark jumps from one to the next."),
        new Kind(STAR, "Starfish", 1, 510, 66, 1.0f, 0.45f, 1.4f, 0.55f, FRONT,
            "Gets up again, once."),
        new Kind(OCTOPUS, "Octopus", 1, 580, 38, 0.9f, 1.2f, 1.3f, 0.6f, FRONT,
            "Pulls enemies in with its long arms."),
        new Kind(MANTIS, "Mantis Shrimp", 1, 480, 310, 2.2f, 0.5f, 1.8f, 0.48f, FRONT,
            "One enormous punch at a time."),
        new Kind(FLYER, "Flying Fish", 3, 152, 38, 0.8f, 0.35f, 2.2f, 0.32f, MIDDLE,
            "They leap right over the front row."),
        new Kind(TURTLE, "Sea Turtle", 1, 1080, 54, 1.5f, 0.55f, 0.95f, 0.8f, FRONT,
            "Shelters the friends beside it."),
        new Kind(CUTTLE, "Cuttlefish", 1, 510, 52, 1.1f, 4.4f, 1.3f, 0.46f, MIDDLE,
            "Its ink makes enemies slow."),
        new Kind(SLUG, "Sea Slugs", 2, 210, 16, 1.3f, 3.6f, 1.1f, 0.38f, MIDDLE,
            "Their poison keeps on working."),
        new Kind(SEAHORSE, "Seahorse", 1, 500, 52, 1.0f, 3.8f, 1.4f, 0.4f, MIDDLE,
            "Makes the friends beside it faster."),
        new Kind(DRIFTWOOD, "Driftwood", 1, 3100, 0, 1, 0, 0, 0.75f, FRONT,
            "Just stays in the way."),
        new Kind(KELP, "Kelp Bed", 1, 1450, 0, 1, 0, 0, 0.55f, MIDDLE,
            "Friends beside it slowly get well."),
        new Kind(ANEMONE, "Anemone", 1, 660, 43, 0.7f, 2.6f, 0, 0.6f, FRONT,
            "Stings everyone who comes near."),
    };
}
