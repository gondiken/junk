package tide.sim;

/** Every creature and shore feature that can be drafted, with its numbers. All values are per single creature. */
public final class Kind {
    public static final int CRAB = 0, MINNOW = 1, SHRIMP = 2, URCHIN = 3, HERMIT = 4, JELLY = 5, PUFFER = 6, ARCHER = 7,
            WHELK = 8, EEL = 9, STAR = 10, OCTOPUS = 11, MANTIS = 12, FLYER = 13, TURTLE = 14, CUTTLE = 15, SLUG = 16,
            SEAHORSE = 17, DRIFTWOOD = 18, KELP = 19, ANEMONE = 20, COUNT = 21;
    public static final int FRONT = 0, MIDDLE = 1, BACK = 2;

    public final int id, count, home;
    public final String name, role, about, tip;
    public final float hp, damage, period, range, speed, radius;

    private Kind(int id, String name, String role, int count, float hp, float damage, float period, float range, float speed,
                 float radius, int home, String about, String tip) {
        this.id = id; this.name = name; this.role = role; this.count = count; this.hp = hp; this.damage = damage;
        this.period = period; this.range = range; this.speed = speed; this.radius = radius; this.home = home;
        this.about = about; this.tip = tip;
    }

    public boolean ranged() { return range > 2; }
    public boolean still() { return speed == 0; }

    public static final Kind[] ALL = {
        new Kind(CRAB, "Shore Crab", "Guard", 1, 800, 68, 1.2f, 0.5f, 1.4f, 0.62f, FRONT,
            "Holds up its claws, so shots do 40% less to it.", "Stand it in front of anything fragile."),
        new Kind(MINNOW, "Minnows", "Swarm", 7, 88, 16, 0.7f, 0.35f, 2.5f, 0.24f, FRONT,
            "Seven quick little fish that surround one target.", "Lost against anything that hits an area."),
        new Kind(SHRIMP, "Snapping Shrimp", "Shooter", 3, 122, 32, 1.1f, 4.8f, 1.4f, 0.34f, MIDDLE,
            "Three shooters that snap bubbles from a distance.", "Strong for as long as nobody reaches them."),
        new Kind(URCHIN, "Sea Urchin", "Guard", 1, 820, 50, 1.0f, 0.45f, 1.1f, 0.55f, FRONT,
            "Spines return 40% of every close hit.", "Made for swarms and quick biters."),
        new Kind(HERMIT, "Hermit Crabs", "Fighter", 2, 205, 40, 1.0f, 0.4f, 1.6f, 0.42f, FRONT,
            "The shell takes the first 220 damage. Without it they hurry.", "Slow to open, quick to finish."),
        new Kind(JELLY, "Moon Jelly", "Healer", 1, 400, 26, 1.0f, 4.2f, 1.1f, 0.5f, BACK,
            "Mends the most hurt friend nearby, 70 a second.", "Best behind one big, sturdy friend."),
        new Kind(PUFFER, "Pufferfish", "Burst", 1, 520, 48, 0.8f, 0.45f, 1.7f, 0.46f, FRONT,
            "When badly hurt it puffs up: 190 damage around it and a push.", "Send it into a crowd."),
        new Kind(ARCHER, "Archerfish", "Shooter", 1, 255, 200, 2.5f, 9.5f, 1.2f, 0.42f, BACK,
            "Spits water at whoever stands farthest away.", "Finds healers and shooters at the back."),
        new Kind(WHELK, "Whelk", "Lobber", 1, 310, 95, 2.3f, 6.5f, 0.9f, 0.5f, BACK,
            "Lobs pebbles that land on a whole group.", "Wasted on a single big target."),
        new Kind(EEL, "Ribbon Eel", "Spark", 1, 450, 48, 1.2f, 2.8f, 1.6f, 0.44f, MIDDLE,
            "Its spark jumps on to two more enemies.", "Likes enemies that stand together."),
        new Kind(STAR, "Starfish", "Fighter", 1, 510, 66, 1.0f, 0.45f, 1.4f, 0.55f, FRONT,
            "Once a battle it grows back with half its health.", "Two fights for the price of one."),
        new Kind(OCTOPUS, "Octopus", "Fighter", 1, 580, 38, 0.9f, 1.2f, 1.3f, 0.6f, FRONT,
            "Pulls a distant enemy close, and hits three at once.", "Drags shooters out of hiding."),
        new Kind(MANTIS, "Mantis Shrimp", "Fighter", 1, 480, 310, 2.2f, 0.5f, 1.8f, 0.48f, FRONT,
            "One tremendous punch at a time. Shells do not help.", "Point it at guards, not at swarms."),
        new Kind(FLYER, "Flying Fish", "Leaper", 3, 152, 38, 0.8f, 0.35f, 2.2f, 0.32f, MIDDLE,
            "Three fish that leap over the front line to the back.", "Troubles anyone without cover at the back."),
        new Kind(TURTLE, "Sea Turtle", "Guard", 1, 1080, 54, 1.5f, 0.55f, 0.95f, 0.8f, FRONT,
            "Friends close to it take 20% less damage.", "Keep the others gathered around it."),
        new Kind(CUTTLE, "Cuttlefish", "Helper", 1, 510, 52, 1.1f, 4.4f, 1.3f, 0.46f, MIDDLE,
            "Its ink makes a group act 35% slower for 3 seconds.", "Good against a few strong enemies."),
        new Kind(SLUG, "Sea Slugs", "Venom", 2, 210, 16, 1.3f, 3.6f, 1.1f, 0.38f, MIDDLE,
            "Venom does 72 more over 4 seconds, past any guard.", "Patient, and very good against big enemies."),
        new Kind(SEAHORSE, "Seahorse", "Helper", 1, 500, 52, 1.0f, 3.8f, 1.4f, 0.4f, MIDDLE,
            "Friends close to it act 25% faster.", "Worth more the more friends stand near."),
        new Kind(DRIFTWOOD, "Driftwood", "Shore", 1, 2500, 0, 1, 0, 0, 0.75f, FRONT,
            "Does nothing but stay in the way. Enemies go for it first.", "Buys time for shooters behind it."),
        new Kind(KELP, "Kelp Bed", "Shore", 1, 1100, 0, 1, 0, 0, 0.55f, MIDDLE,
            "Friends close to it recover 45 health a second.", "Keeps a steady group going."),
        new Kind(ANEMONE, "Anemone", "Shore", 1, 660, 43, 0.7f, 2.6f, 0, 0.6f, FRONT,
            "Rooted in place. Stings every enemy that comes near.", "Swarms and leapers hate it."),
    };
}
